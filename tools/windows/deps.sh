#!/bin/bash
set -eu
W=$HOME/mylean-build433; NDK=$W/android-ndk-r27; TC=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
PREFIX=$W/prefix; mkdir -p $PREFIX $W/lib/lean
# ART
cd $W/dl; rm -rf conda; mkdir conda; cd conda; unzip -q ../lean4-4.33.0-h81d9156_0.conda
tar --use-compress-program=unzstd -xf pkg-*.tar.zst lib/lean/libLean.a lib/lean/libStd.a lib/lean/libInit.a
cp lib/lean/lib{Lean,Std,Init}.a $W/lib/lean/; cd ..; rm -rf conda
# libuv
( cmake -S $W/libuv-1.48.0 -B $W/libuv-build -G Ninja -DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-29 -DCMAKE_BUILD_TYPE=Release -DLIBUV_BUILD_SHARED=OFF \
  -DLIBUV_BUILD_TESTS=OFF -DCMAKE_INSTALL_PREFIX=$PREFIX && cmake --build $W/libuv-build && cmake --install $W/libuv-build ) >$W/libuv.log 2>&1
cp $PREFIX/lib/pkgconfig/libuv-static.pc $PREFIX/lib/pkgconfig/libuv.pc; echo libuv ok
# gmp
( cd $W/gmp-6.3.0 && CC=$TC/aarch64-linux-android29-clang AR=$TC/llvm-ar RANLIB=$TC/llvm-ranlib ./configure \
  --host=aarch64-linux-android --prefix=$PREFIX --disable-shared --enable-static --with-pic --disable-assembly && make -j4 && make install ) >$W/gmp.log 2>&1
echo gmp ok
# openssl
( cd $W/openssl-openssl-3.5.4 && export ANDROID_NDK_ROOT=$NDK PATH=$TC:$PATH && ./Configure android-arm64 -D__ANDROID_API__=29 no-shared no-tests no-apps && make -j4 build_libs ) >$W/openssl.log 2>&1
echo openssl ok
ls -l $PREFIX/lib/*.a $W/openssl-openssl-3.5.4/lib*.a $W/lib/lean
