#!/bin/sh
# Links thread_host.c with the garden objects built by ../build-garden.sh (same W and SLICE).
set -eu
W=${W:-$HOME/mylean-ios-build}; SLICE=${SLICE:-sim}; MIN=${IOS_MIN:-16.0}
HERE=$(cd "$(dirname "$0")" && pwd); G="$HERE/../../../lean-exp2/garden"
case "$SLICE" in
  sim) SDK=iphonesimulator; TARGET="arm64-apple-ios$MIN-simulator" ;;
  ios) SDK=iphoneos;        TARGET="arm64-apple-ios$MIN" ;;
esac
SYSROOT=$(xcrun --sdk "$SDK" --show-sdk-path); CC=$(xcrun --sdk "$SDK" -f clang); CXX=$(xcrun --sdk "$SDK" -f clang++)
RT="$W/$SLICE/lean"; PREFIX="$W/$SLICE/prefix"; OUT="$W/$SLICE/out"
CF="-target $TARGET -isysroot $SYSROOT -O3 -DNDEBUG -DLEAN_EXPORTING -fPIC -fvisibility=hidden -ffp-contract=off -I $RT/include -I $W/lean4/src/include"
# Main.c again, with its `main` renamed so the host (or an app) can own `main`.
# shellcheck disable=SC2086
"$CC" -c $CF -Dmain=garden_main -o "$OUT/garden/Main_embedded.o" "$G/.lake/build/ir/Main.c"
"$CC" -c -target "$TARGET" -isysroot "$SYSROOT" -O2 -o "$OUT/thread_host.o" "$HERE/thread_host.c"
OBJS=$(ls "$OUT"/garden/*.o | grep -v '/Main\.o$')
# shellcheck disable=SC2086
"$CXX" -target "$TARGET" -isysroot "$SYSROOT" -o "$OUT/garden-thread-host" "$OUT/thread_host.o" $OBJS \
  "$RT/lib/lean/libleancpp.a" "$OUT/libLean.a" "$OUT/libStd.a" "$OUT/libInit.a" "$RT/lib/lean/libleanrt.a" \
  "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" "$PREFIX/lib/libssl.a" "$PREFIX/lib/libcrypto.a" \
  -Wl,-export_dynamic
ls -l "$OUT/garden-thread-host"
