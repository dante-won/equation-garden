#!/bin/sh
# Builds garden-server for iOS (simulator or device) from the C files Lean generates.
#
#   W      work directory (default ~/mylean-ios-build) with
#            lean4/                      Lean v4.33.0 source, patched (native/ios/lean-runtime-ios.patch)
#            lean4/build/release/stage1  host build of that source (gives the C files of Init, Std, Lean)
#            $SLICE/lean                 CMake build of the runtime for the slice (libleancpp.a, libleanrt.a)
#            $SLICE/prefix               GMP, libuv, OpenSSL (native/ios/build-deps.sh)
#   SLICE  sim (default) or ios
#
# Output in $W/$SLICE/out: libInit.a libStd.a libLean.a, garden objects, libgarden.a, garden-server (an executable
# for `simctl spawn`), and libgardenserver.a: the one archive an app links (entry point garden_main, Embedded.lean).
# `lake`/`lean` 4.33.0 for this Mac must be on PATH (the garden package is compiled to C here first).
set -eu
W=${W:-$HOME/mylean-ios-build}
SLICE=${SLICE:-sim}
MIN=${IOS_MIN:-16.0}
J=$(sysctl -n hw.ncpu)
HERE=$(cd "$(dirname "$0")/../.." && pwd)
G="$HERE/lean-exp2/garden"

case "$SLICE" in
  sim) SDK=iphonesimulator; TARGET="arm64-apple-ios$MIN-simulator" ;;
  ios) SDK=iphoneos;        TARGET="arm64-apple-ios$MIN" ;;
  *) echo "SLICE must be sim or ios" >&2; exit 1 ;;
esac
SYSROOT=$(xcrun --sdk "$SDK" --show-sdk-path)
CC=$(xcrun --sdk "$SDK" -f clang)
CXX=$(xcrun --sdk "$SDK" -f clang++)
AR=$(xcrun --sdk "$SDK" -f ar)
STAGE1="$W/lean4/build/release/stage1"
RT="$W/$SLICE/lean"
PREFIX="$W/$SLICE/prefix"
OUT="$W/$SLICE/out"
INC="-I $RT/include -I $W/lean4/src/include"
# The flags Lean uses for its own library (src/lean.mk.in and LEANC_EXTRA_CC_FLAGS), as on Android.
CFLAGS="-target $TARGET -isysroot $SYSROOT -O3 -DNDEBUG -DLEAN_EXPORTING -fPIC -fvisibility=hidden \
  -ffunction-sections -fdata-sections -ffp-contract=off $INC"
export CC CFLAGS

for f in "$RT/lib/lean/libleancpp.a" "$RT/lib/lean/libleanrt.a" "$RT/include/lean/config.h" \
         "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" "$PREFIX/lib/libssl.a" "$PREFIX/lib/libcrypto.a" \
         "$STAGE1/lib/temp/Init.c"; do
  [ -e "$f" ] || { echo "missing: $f" >&2; exit 1; }
done
if grep -q '^#define LEAN_MIMALLOC' "$RT/include/lean/config.h"; then
  echo "$RT/include/lean/config.h defines LEAN_MIMALLOC; the iOS runtime is built without mimalloc" >&2; exit 1
fi

# 1. Lean's own library: C -> objects -> archives. Only when the archive is missing.
compile_lib() {
  lib=$1; shift
  [ -e "$OUT/lib$lib.a" ] && return 0
  mkdir -p "$OUT/obj/$lib"
  (cd "$STAGE1/lib/temp" && find "$@" -name '*.c' 2>/dev/null) > "$OUT/obj/$lib.list"
  echo "$lib: $(wc -l < "$OUT/obj/$lib.list" | tr -d ' ') files"
  # shellcheck disable=SC2016
  (cd "$STAGE1/lib/temp" && xargs -P "$J" -I{} sh -c '
      o="$0/$(echo "$1" | tr / _).o"
      [ -e "$o" ] || $CC -c $CFLAGS -o "$o" "$1" || exit 255' "$OUT/obj/$lib" {} < "$OUT/obj/$lib.list")
  rm -f "$OUT/lib$lib.a"
  find "$OUT/obj/$lib" -name '*.o' > "$OUT/obj/$lib.objs"
  "$AR" -rcs "$OUT/lib$lib.a" $(cat "$OUT/obj/$lib.objs") 2>/dev/null || {
    # Too many arguments for one command line: add in pieces.
    rm -f "$OUT/lib$lib.a"; xargs -n 300 "$AR" -rcs "$OUT/lib$lib.a" < "$OUT/obj/$lib.objs"; }
}
mkdir -p "$OUT"
compile_lib Init Init Init.c
compile_lib Std Std Std.c
compile_lib Lean Lean Lean.c

# 2. The garden package: Lean -> C on this Mac, C -> objects for iOS.
#    Every module under Garden/ except Garden/Catalog (export-content only), as on Android.
(cd "$G" && lake build >/dev/null && lake build garden-embedded >/dev/null)
mkdir -p "$OUT/garden"
OBJS=""
MODULES="Main $(cd "$G" && find Garden -name '*.lean' ! -name Catalog.lean | sed 's/\.lean$//' | sort)"
for m in $MODULES; do
  o="$OUT/garden/$(echo "$m" | tr / _).o"
  # shellcheck disable=SC2086
  "$CC" -c $CFLAGS -o "$o" "$G/.lake/build/ir/$m.c"
  OBJS="$OBJS $o"
done
rm -f "$OUT/libgarden.a"
# shellcheck disable=SC2086
"$AR" -rcs "$OUT/libgarden.a" $OBJS

# 3. Link a plain executable. It runs in the simulator with `xcrun simctl spawn`.
#    -export_dynamic keeps the Lean symbols visible: the server finds compiled parsers and macros
#    by name at run time (dlsym).
# shellcheck disable=SC2086
"$CXX" -target "$TARGET" -isysroot "$SYSROOT" -o "$OUT/garden-server" $OBJS \
  "$RT/lib/lean/libleancpp.a" "$OUT/libLean.a" "$OUT/libStd.a" "$OUT/libInit.a" "$RT/lib/lean/libleanrt.a" \
  "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" "$PREFIX/lib/libssl.a" "$PREFIX/lib/libcrypto.a" \
  -Wl,-export_dynamic ${EXTRA_LDFLAGS:-}

# 4. What an app links: everything in one archive, with Embedded.lean as the entry point.
#    Its `main` is renamed garden_main so the app keeps its own `main` (Main.o stays out: it has one too).
# shellcheck disable=SC2086
"$CC" -c $CFLAGS -Dmain=garden_main -o "$OUT/garden/Embedded.o" "$G/.lake/build/ir/Embedded.c"
rm -f "$OUT/libgardenserver.a"
# shellcheck disable=SC2046
xcrun libtool -static -no_warning_for_no_symbols -o "$OUT/libgardenserver.a" \
  $(ls "$OUT"/garden/*.o | grep -v -E '/Main(_embedded)?\.o$') \
  "$RT/lib/lean/libleancpp.a" "$OUT/libLean.a" "$OUT/libStd.a" "$OUT/libInit.a" "$RT/lib/lean/libleanrt.a" \
  "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" "$PREFIX/lib/libssl.a" "$PREFIX/lib/libcrypto.a"

ls -l "$OUT/garden-server" "$OUT"/*.a
xcrun vtool -show-build "$OUT/garden-server" | grep -E 'platform|minos'
