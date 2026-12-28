#!/bin/bash
# usage: rt.sh arm64|x86_64
set -eu
W=$HOME/mylean-build433; NDK=$W/android-ndk-r27; TC=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
SRC=$W/lean4-4.33.0
if [ ! -e $SRC/.patched ]; then (cd $SRC && patch -p1 < $HOME/MyLean4/native/lean-runtime-android.patch && touch .patched); fi
if [ "$1" = arm64 ]; then
  ABI=arm64-v8a; TRIPLE=aarch64-linux-android; PREFIX=$W/prefix; SSL=$W/openssl-openssl-3.5.4; B=$W/lean
else
  ABI=x86_64; TRIPLE=x86_64-linux-android; X=$W/x86_64; PREFIX=$X/prefix; SSL=$X/openssl-openssl-3.5.4; B=$X/lean
  mkdir -p $X/lib/lean $PREFIX
  if [ ! -e $X/lib/lean/libLean.a ]; then
    cd $W/dl; [ -e lean4-4.33.0-h6c1889d_0.conda ] || curl -sSfLO https://conda.anaconda.org/conda-forge/linux-64/lean4-4.33.0-h6c1889d_0.conda
    echo "cb623d648243b9668c8753fb2efd61a00163cf92eb133ccdfd51bc48c2023f29  lean4-4.33.0-h6c1889d_0.conda" | sha256sum -c
    rm -rf conda; mkdir conda; cd conda; unzip -q ../lean4-4.33.0-h6c1889d_0.conda
    tar --use-compress-program=unzstd -xf pkg-*.tar.zst lib/lean/libLean.a lib/lean/libStd.a lib/lean/libInit.a
    cp lib/lean/lib{Lean,Std,Init}.a $X/lib/lean/; cd ..; rm -rf conda
  fi
  if [ ! -e $PREFIX/lib/libuv.a ]; then
  ( cmake -S $W/libuv-1.48.0 -B $X/libuv-build -G Ninja -DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake \
    -DANDROID_ABI=$ABI -DANDROID_PLATFORM=android-29 -DCMAKE_BUILD_TYPE=Release -DLIBUV_BUILD_SHARED=OFF \
    -DLIBUV_BUILD_TESTS=OFF -DCMAKE_INSTALL_PREFIX=$PREFIX && cmake --build $X/libuv-build && cmake --install $X/libuv-build ) >$X/libuv.log 2>&1
  cp $PREFIX/lib/pkgconfig/libuv-static.pc $PREFIX/lib/pkgconfig/libuv.pc; fi
  if [ ! -e $PREFIX/lib/libgmp.a ]; then
  rm -rf $X/gmp-6.3.0; tar xJf $W/dl/gmp-6.3.0.tar.xz -C $X
  ( cd $X/gmp-6.3.0 && CC=$TC/$TRIPLE"29-clang" AR=$TC/llvm-ar RANLIB=$TC/llvm-ranlib ./configure \
    --host=$TRIPLE --prefix=$PREFIX --disable-shared --enable-static --with-pic --disable-assembly && make -j4 && make install ) >$X/gmp.log 2>&1; fi
  if [ ! -e $SSL/libssl.a ]; then
  rm -rf $SSL; tar xzf $W/dl/openssl.tgz -C $X
  ( cd $SSL && export ANDROID_NDK_ROOT=$NDK PATH=$TC:$PATH && ./Configure android-x86_64 -D__ANDROID_API__=29 no-shared no-tests no-apps && make -j4 build_libs ) >$X/openssl.log 2>&1; fi
  echo deps-x86_64 ok
fi
export PKG_CONFIG_LIBDIR="$PREFIX/lib/pkgconfig"
cmake -S "$SRC/src" -B "$B" -G "Unix Makefiles" \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=$ABI -DANDROID_PLATFORM=android-29 -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release -DSTAGE=1 -DUSE_LAKE=OFF -DUSE_GITHASH=OFF \
  -DLEAN_PLATFORM_TARGET=$TRIPLE -DUSE_MIMALLOC=OFF -DUSE_GMP=ON \
  -DGMP_INCLUDE_DIR="$PREFIX/include" -DGMP_LIBRARIES="$PREFIX/lib/libgmp.a" \
  -DOPENSSL_INCLUDE_DIR="$SSL/include" -DOPENSSL_SSL_LIBRARY="$SSL/libssl.a" \
  -DOPENSSL_CRYPTO_LIBRARY="$SSL/libcrypto.a" > $B.cmake.log 2>&1
cmake --build "$B" --target leancpp leanrt_initial-exec -j4 > $B.build.log 2>&1
ls -l $B/lib/lean/libleancpp.a $B/runtime/libleanrt_initial-exec.a
