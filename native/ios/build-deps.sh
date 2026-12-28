#!/bin/sh
# Builds the static libraries the Lean runtime needs (GMP, libuv, OpenSSL) for iOS.
#
#   W      work directory (default ~/mylean-ios-build). Sources are expected in $W/src:
#          gmp-6.3.0.tar.xz, libuv-1.48.0.tar.gz, openssl-3.5.4.tar.gz
#   SLICE  sim (arm64 simulator, default), ios (arm64 device) or mac (this Mac; GMP only,
#          for the host Lean build)
#
# Output: $W/$SLICE/prefix/{include,lib}
set -eu
W=${W:-$HOME/mylean-ios-build}
SLICE=${SLICE:-sim}
MIN=${IOS_MIN:-16.0}
J=$(sysctl -n hw.ncpu)

case "$SLICE" in
  sim) SDK=iphonesimulator; TARGET="arm64-apple-ios$MIN-simulator"; SSL_TARGET=iossimulator-arm64-xcrun; SSL_MIN="-mios-simulator-version-min=$MIN" ;;
  ios) SDK=iphoneos;        TARGET="arm64-apple-ios$MIN";           SSL_TARGET=ios64-xcrun;             SSL_MIN="-mios-version-min=$MIN" ;;
  mac) SDK=macosx;          TARGET="" ;;
  *) echo "SLICE must be sim, ios or mac" >&2; exit 1 ;;
esac
SYSROOT=$(xcrun --sdk "$SDK" --show-sdk-path)
CC=$(xcrun --sdk "$SDK" -f clang)
PREFIX="$W/$SLICE/prefix"
BUILD="$W/$SLICE/deps"
mkdir -p "$PREFIX" "$BUILD"

# GMP. No assembly: the same choice as the Android build.
if [ ! -e "$PREFIX/lib/libgmp.a" ]; then
  rm -rf "$BUILD/gmp-6.3.0"; tar -C "$BUILD" -xf "$W/src/gmp-6.3.0.tar.xz"
  cd "$BUILD/gmp-6.3.0"
  if [ "$SLICE" = mac ]; then
    ./configure --prefix="$PREFIX" --disable-shared --enable-static --with-pic >/dev/null
  else
    # A different --build triple makes configure cross-compile (it must not run iOS programs).
    ./configure --prefix="$PREFIX" --build=x86_64-apple-darwin --host=aarch64-apple-darwin \
      --disable-shared --enable-static --with-pic --disable-assembly \
      CC="$CC" CFLAGS="-target $TARGET -isysroot $SYSROOT -O2" \
      CC_FOR_BUILD="cc" >/dev/null
  fi
  make -j"$J" >/dev/null && make install >/dev/null
fi
[ "$SLICE" = mac ] && { ls -l "$PREFIX/lib/libgmp.a"; exit 0; }

# libuv
if [ ! -e "$PREFIX/lib/libuv.a" ]; then
  rm -rf "$BUILD/libuv-1.48.0"; tar -C "$BUILD" -xf "$W/src/libuv-1.48.0.tar.gz"
  cmake -S "$BUILD/libuv-1.48.0" -B "$BUILD/libuv-build" \
    -DCMAKE_SYSTEM_NAME=iOS -DCMAKE_OSX_SYSROOT="$SDK" -DCMAKE_OSX_ARCHITECTURES=arm64 \
    -DCMAKE_OSX_DEPLOYMENT_TARGET="$MIN" -DCMAKE_BUILD_TYPE=Release \
    -DLIBUV_BUILD_SHARED=OFF -DLIBUV_BUILD_TESTS=OFF -DLIBUV_BUILD_BENCH=OFF \
    -DCMAKE_INSTALL_PREFIX="$PREFIX" >/dev/null
  cmake --build "$BUILD/libuv-build" -j"$J" >/dev/null
  cmake --install "$BUILD/libuv-build" >/dev/null
  # Lean's CMake looks for the package name "libuv".
  [ -e "$PREFIX/lib/pkgconfig/libuv.pc" ] || cp "$PREFIX/lib/pkgconfig/libuv-static.pc" "$PREFIX/lib/pkgconfig/libuv.pc"
fi

# OpenSSL
if [ ! -e "$PREFIX/lib/libcrypto.a" ]; then
  rm -rf "$BUILD/openssl-3.5.4"; tar -C "$BUILD" -xf "$W/src/openssl-3.5.4.tar.gz"
  cd "$BUILD/openssl-3.5.4"
  ./Configure "$SSL_TARGET" "$SSL_MIN" no-shared no-tests no-apps no-dso no-engine \
    --prefix="$PREFIX" --libdir=lib >/dev/null
  make -j"$J" build_libs >/dev/null 2>&1
  make install_dev >/dev/null 2>&1
fi

ls -l "$PREFIX/lib/"*.a
for a in "$PREFIX/lib/"*.a; do
  xcrun vtool -show-build "$a" 2>/dev/null | grep -m1 platform | sed "s#^#$(basename "$a"):#"
done
