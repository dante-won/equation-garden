# iOS 용 Lean 서버 빌드

Lean 게임 서버(`garden-server`)를 iOS 용으로 빌드하는 방법입니다. Mac 에서 합니다(Xcode, CMake, elan 의 Lean 4.33.0).
실험 결과는 `docs/IOS-LEAN-SPIKE.md` 에 있습니다.

안드로이드와 다른 점은 둘입니다.

- 안드로이드는 conda-forge 의 `libLean.a`, `libStd.a`, `libInit.a` 를 가져다 썼습니다. iOS 용은 없어서, Lean 을 Mac 에서 한 번 빌드해 나온 C 파일을 iOS 용으로 다시 컴파일합니다.
- 서버는 실행 파일이 아니라 앱에 링크하는 라이브러리(`libgardenserver.a`)입니다. 진입점은 `lean-exp2/garden/Embedded.lean` 이고, 그 C 파일을 `-Dmain=garden_main` 으로 컴파일해 앱이 스레드에서 부릅니다(`:engine:ios` 의 `IosLeanConnector`). 서버는 앱이 만든 이름 있는 파이프로 말합니다.

## 작업 폴더

`~/mylean-ios-build`(`W` 로 바꿀 수 있습니다). 저장소 밖에 둡니다.

| 곳 | 내용 |
| --- | --- |
| `src/` | `gmp-6.3.0.tar.xz`, `libuv-1.48.0.tar.gz`, `openssl-3.5.4.tar.gz` |
| `lean4/` | Lean v4.33.0 소스에 `lean-runtime-ios.patch` 를 적용한 것 |
| `mac/prefix` | Mac 용 GMP(Lean 호스트 빌드에 씁니다) |
| `sim/`, `ios/` | 시뮬레이터(arm64)와 실기기(arm64)용 산출물. `prefix`(의존 라이브러리), `lean`(런타임), `out`(서버) |

## 순서

```sh
W=~/mylean-ios-build; R=<저장소>/native/ios
mkdir -p $W/src && cd $W/src
curl -fLO https://ftp.gnu.org/gnu/gmp/gmp-6.3.0.tar.xz
curl -fL -o libuv-1.48.0.tar.gz https://github.com/libuv/libuv/archive/refs/tags/v1.48.0.tar.gz
curl -fLO https://github.com/openssl/openssl/releases/download/openssl-3.5.4/openssl-3.5.4.tar.gz

# 1. Lean 소스와 패치(디버거를 부르는 system() 한 곳을 iOS 에서 뺍니다)
cd $W && git clone --depth 1 --branch v4.33.0 https://github.com/leanprover/lean4
(cd lean4 && git apply $R/lean-runtime-ios.patch)

# 2. 의존 라이브러리
SLICE=mac sh $R/build-deps.sh
SLICE=sim sh $R/build-deps.sh        # 실기기용은 SLICE=ios

# 3. Mac 용 Lean(표준 라이브러리의 C 파일을 얻습니다. 14코어에서 10분쯤)
cd $W/lean4
export CMAKE_PREFIX_PATH="$W/mac/prefix:$(brew --prefix openssl@3):$(brew --prefix libuv)"
cmake --preset release -DCCACHE=OFF -DUSE_GITHASH=OFF
make -C build/release -j12 stage1

# 4. iOS 용 런타임(C++). 실기기용은 iphonesimulator 를 iphoneos 로, 대상에서 -simulator 를 빼고, sim 을 ios 로
P=$W/sim/prefix
cmake -S $W/lean4/src -B $W/sim/lean -G "Unix Makefiles" \
  -DCMAKE_SYSTEM_NAME=iOS -DCMAKE_OSX_SYSROOT=iphonesimulator -DCMAKE_OSX_ARCHITECTURES=arm64 \
  -DCMAKE_OSX_DEPLOYMENT_TARGET=16.0 -DCMAKE_BUILD_TYPE=Release -DSTAGE=1 -DUSE_LAKE=OFF \
  -DUSE_GITHASH=OFF -DCCACHE=OFF -DLEAN_PLATFORM_TARGET=arm64-apple-ios16.0-simulator \
  -DUSE_MIMALLOC=OFF -DUSE_GMP=ON -DGMP_INCLUDE_DIR=$P/include -DGMP_LIBRARIES=$P/lib/libgmp.a \
  -DLIBUV_INCLUDE_DIRS=$P/include -DLIBUV_LIBRARIES=$P/lib/libuv.a -DCMAKE_PREFIX_PATH=$P -DCMAKE_FIND_ROOT_PATH=$P \
  -DOPENSSL_ROOT_DIR=$P -DOPENSSL_INCLUDE_DIR=$P/include \
  -DOPENSSL_SSL_LIBRARY=$P/lib/libssl.a -DOPENSSL_CRYPTO_LIBRARY=$P/lib/libcrypto.a
cmake --build $W/sim/lean --target leancpp leanrt -j8

# 5. 서버(표준 라이브러리 2,322개 파일과 garden 을 컴파일하고 링크합니다. 1~2분). 앱이 링크할 libgardenserver.a 가 나옵니다
SLICE=sim sh $R/build-garden.sh
```

3번과 4번은 Lean 버전을 올릴 때만 다시 합니다. 콘텐츠나 서버를 고친 뒤에는 5번만 다시 합니다.

## 지킬 것

- 런타임은 mimalloc 없이 빌드합니다(안드로이드와 같습니다). 헤더는 `$W/<slice>/lean/include` 의 것을 씁니다.
- 링크할 때 `-Wl,-export_dynamic` 을 줍니다. 서버가 컴파일된 선언을 이름으로 찾기 때문입니다.
- 출시 빌드에서 심볼을 모두 지우면 서버가 뜨지 않습니다. 지역 심볼만 지웁니다(`strip -x`. Xcode 에서는 Strip Style 을 Non-Global Symbols 로).
- 데이터 묶음(`gardendata`)은 안드로이드와 같은 것입니다(`lean-exp2/garden/tools/make_data.py`).

## 실험용 파일 (`spike/`)

| 파일 | 내용 |
| --- | --- |
| `thread_host.c`, `build-thread-host.sh` | 서버를 프로세스 안의 두 번째 스레드에서 돌리고 파이프로 주고받는 실행 파일. 시뮬레이터에서 `simctl spawn` 으로 띄웁니다 |
| `garden-sim.sh` | `record_golden.py` 가 서버 명령으로 쓰는 감싸개. `GARDEN_DATA`, `GARDEN_CV`, `GARDEN_BIN` 을 받습니다 |
| `app_host.c`, `build-app.sh` | 화면 없는 앱 번들(`GardenSpike.app`). 번들 안의 녹화 하나를 다시 보내고 답을 Documents 에 씁니다 |
| `app-replay.py` | 녹화마다 앱을 한 번씩 띄워 답을 녹화와 견줍니다 |
