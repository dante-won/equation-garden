#!/bin/sh
# Builds garden-server for Android arm64 and puts it where Gradle packages it.
#
# It reuses what experiment 1 already built (see lean-exp/HANDOFF.md), under the
# same variable names:
#   NDK     Android NDK 27.0.12077973 root
#   B       CMake build directory of the patched Lean v4.33.0 runtime for Android
#           (needs lib/lean/libleancpp.a and runtime/libleanrt_initial-exec.a)
#   ART     directory with libLean.a, libStd.a, libInit.a from the conda-forge
#           linux-aarch64 lean4 4.33.0 package
#   PREFIX  install prefix with the Android libuv.a and libgmp.a (in $PREFIX/lib)
#   SSL     OpenSSL 3.5.4 build directory with libssl.a and libcrypto.a
#   APP     MyLean project root (optional; when set the stripped binary is copied
#           to app/src/main/jniLibs/arm64-v8a/libgarden.so and the data bundle to
#           app/src/main/assets/gardendata.zip)
#
# Run it from anywhere. `lake`/`lean` 4.33.0 for this PC must be on PATH.
set -eu

HERE=$(cd "$(dirname "$0")/.." && pwd)
: "${NDK:?set NDK}" "${B:?set B}" "${ART:?set ART}" "${PREFIX:?set PREFIX}" "${SSL:?set SSL}"
case "$(uname -s)" in
  Darwin) HOST_TAG=darwin-x86_64 ;;
  *)      HOST_TAG=linux-x86_64 ;;
esac
TC="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/bin"
CC="$TC/aarch64-linux-android29-clang"
CXX="$TC/aarch64-linux-android29-clang++"
OUT="$HERE/build/android"
# Headers for the Android runtime. Do NOT use the desktop toolchain's include
# directory: its config.h defines LEAN_MIMALLOC and the Android runtime has no mimalloc.
INC="${LEAN_INCLUDE:-$HERE/android-include}"

for f in "$CC" "$B/lib/lean/libleancpp.a" "$B/runtime/libleanrt_initial-exec.a" \
         "$ART/libLean.a" "$ART/libStd.a" "$ART/libInit.a" \
         "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" "$SSL/libssl.a" "$SSL/libcrypto.a" \
         "$INC/lean/lean.h"; do
  [ -e "$f" ] || { echo "missing: $f" >&2; exit 1; }
done
if grep -q '^#define LEAN_MIMALLOC' "$INC/lean/config.h"; then
  echo "$INC/lean/config.h defines LEAN_MIMALLOC; use the Android headers" >&2; exit 1
fi
# Ask for the version from inside the project so that elan follows lean-toolchain.
LEAN_VERSION=$(cd "$HERE" && lean --version)
LEAN_LIBDIR=$(cd "$HERE" && lean --print-libdir)
case "$LEAN_VERSION" in
  *"version 4.33.0"*) ;;
  *) echo "lean for this project is not 4.33.0: $LEAN_VERSION" >&2; exit 1 ;;
esac

# 1. Lean -> C on this PC (also builds the PC server and the .olean files).
(cd "$HERE" && lake build)

# 2. C -> arm64 objects. LEAN_EXPORTING keeps the symbols visible so that Lean can
#    find compiled parsers and macros by name at run time.
#    Every module under Garden/ goes in, except Garden/Catalog (export-content only).
#    Garden/StageCmd is needed too: the world modules call its initializer.
mkdir -p "$OUT"
OBJS=""
MODULES="Main $(cd "$HERE" && find Garden -name '*.lean' ! -name Catalog.lean | sed 's/\.lean$//' | sort)"
for m in $MODULES; do
  o="$OUT/$(echo "$m" | tr / _).o"
  "$CC" -c -O3 -DNDEBUG -DLEAN_EXPORTING -fPIC -fvisibility=hidden \
    -ffunction-sections -fdata-sections -ffp-contract=off \
    -I "$INC" -o "$o" "$HERE/.lake/build/ir/$m.c"
  OBJS="$OBJS $o"
done

# 3. Link. Same libraries and flags as the experiment 1 `lean` binary, with our
#    objects in place of libleanmain.a and libleanshell.a.
# shellcheck disable=SC2086
"$CXX" -o "$OUT/garden-server.elf" $OBJS \
  -Wl,--start-group "$B/lib/lean/libleancpp.a" \
  "$ART/libLean.a" "$ART/libStd.a" "$ART/libInit.a" "$B/runtime/libleanrt_initial-exec.a" \
  -Wl,--end-group "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" \
  "$SSL/libssl.a" "$SSL/libcrypto.a" -static-libstdc++ -ldl -lm -llog \
  -Wl,--export-dynamic,-z,max-page-size=16384,-z,common-page-size=16384 -Wl,--build-id=sha1
"$TC/llvm-strip" --strip-all -o "$OUT/libgarden.so" "$OUT/garden-server.elf"
ls -l "$OUT/garden-server.elf" "$OUT/libgarden.so"

# 4. Data bundle from this PC's toolchain and build.
#    export-content first: it replays every stage and stops the build when one breaks a rule.
(cd "$HERE" && lake exe export-content)
python3 "$HERE/tools/make_data.py" --server "$HERE/.lake/build/bin/garden-server" \
  --root "$LEAN_LIBDIR" --root "$HERE/.lake/build/lib/lean" --out "$HERE/build" \
  --worlds "$HERE/export/worlds.json"

if [ -n "${APP:-}" ]; then
  mkdir -p "$APP/app/src/main/jniLibs/arm64-v8a" "$APP/app/src/main/assets"
  cp "$OUT/libgarden.so" "$APP/app/src/main/jniLibs/arm64-v8a/libgarden.so"
  cp "$HERE/build/gardendata.zip" "$APP/app/src/main/assets/gardendata.zip"
  echo "copied libgarden.so and gardendata.zip into $APP/app/src/main"
fi
