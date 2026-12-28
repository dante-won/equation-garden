# 실험 1 인수인계 — Android에서 Lean 4 실행

## 현재 상태

2026-11-25 기준 Pixel 8 API 35 arm64 에뮬레이터에서 앱의 네 예제를 확인했습니다. Android Studio에서 MyLean을 실행하거나 프로젝트 루트에서 `./gradlew :app:assembleDebug`로 APK를 빌드할 수 있습니다. Gradle은 `app/src/main/jniLibs/arm64-v8a/liblean.so`에 있는 Lean 4.33.0 실행 파일을 패키징합니다. 현재 실행 파일의 SHA-256은 `cf016374b349d1a5046e89e7aec721fe228ae0a4c98414cdcefdc7880c0a5ee9`입니다.

`LeanRunner.kt`는 `assets/leandata.zip`을 처음 한 번 `filesDir/lean`에 풀고, `setup.json.in`의 `@ROOT@`를 기기의 실제 경로로 바꿉니다. 검사 버튼을 누르면 입력에 `module` 헤더를 붙여 `cache/lean-work/Main.lean`에 쓰고, `liblean.so --setup setup.json Main.lean`을 별도 프로세스로 실행합니다. 데이터에는 Init의 `.olean`, `.ir`와 `import all`에 필요한 102개 모듈의 `.olean.server`, `.olean.private`가 들어 있습니다.

## 기기에서 확인한 결과

| 입력 | Pixel 8 API 35 앱 화면 |
| --- | --- |
| `example : 0 + 0 = 0 := rfl` | 첫 검사 546ms, exit 0. 다른 예제를 검사한 뒤 5회 연속 통과, 215~335ms |
| `example : 0 + 0 = 1 := rfl` | exit 1, `Type mismatch`와 기대했던 식 표시 |
| `n + 0 = n` 예제의 `simp` | exit 0 |
| `0 + n = n` 예제의 귀납법 | exit 0 |

같은 에뮬레이터에서 APK의 실행 파일에 `--stdin`으로 큰 정수 증명도 전달했습니다. `(2^64) × (2^64)`에 해당하는 십진 정수 리터럴의 곱을 `rfl`로 검사해 정확한 결과는 exit 0, 결과에 1을 더한 오답은 exit 1을 확인했습니다.

다시 검사하려면 앱을 열고 예제를 선택한 뒤 **Lean 으로 검사**를 누릅니다. `adb -e logcat -s LeanExp`로 각 검사의 종료 코드와 오류를 볼 수 있습니다. 현 버전에서 검사 시작은 버튼의 클릭 핸들러가 담당합니다.

## 기존 crash와 수정

1. 삼성 기기에서는 처음에 bionic의 `Pointer tag ... was truncated`로 exit 134가 발생했습니다. 이전 패치는 해제할 다음 포인터의 상위 바이트를 현재 객체에서 복원했습니다. 이후 삼성 로그와 Pixel 에뮬레이터 모두 `setup.json`을 읽는 중 exit 139, fault 주소 `0x8`을 기록했습니다. 기존 진단 바이너리에서 `+0xa02a1d0`은 `lean_del_core_other`의 `LeanRef` 해제 분기입니다.
2. 기존 `set_next`는 다음 포인터를 객체 헤더와 OR한 뒤 저장했습니다. Android 포인터의 상위 태그가 Lean 객체 종류를 나타내는 바이트를 바꿀 수 있었고, `get_next`에서 포인터를 복원해도 이미 손상된 객체 종류는 복구되지 않았습니다. 새 패치는 Android arm64에서 해제할 포인터를 Lean의 `buffer`에 온전히 보관합니다. 기본 빌드에서는 마지막 참조를 해제하는 호출마다 독립된 후입선출 목록을 씁니다. 이 수정 후 SIGSEGV를 지나 모듈 로드 단계까지 진행했습니다.
3. 그 단계에서 `Init.olean, incompatible header`가 드러났습니다. 번들에 있는 2,093개 모듈 데이터 파일은 모두 헤더의 GMP 비트가 1입니다. 런타임을 `USE_GMP=ON`으로 다시 빌드하고 Android용 정적 GMP를 링크해 검사에 성공했습니다.

`native/diag/crashdiag.c`는 과거 진단 빌드용입니다(진단 바이너리 자체는 저장소에 넣지 않았습니다). 과거 오프셋은 해당 심볼로 해석합니다. 현재 빌드는 Lean 기본 signal handler를 사용합니다.

## 네이티브 실행 파일 재빌드

macOS에서 Android NDK 27.0.12077973의 공식 CMake toolchain과 `aarch64-linux-android29-clang++`를 사용했습니다. 다음 경로 변수는 로컬 준비 위치에 맞게 지정합니다.

- `NDK`는 NDK 루트, `TC`는 그 아래 `toolchains/llvm/prebuilt/darwin-x86_64/bin`입니다.
- `SRC`는 공식 Lean v4.33.0 소스 루트입니다. 이 위치에서 `git apply /absolute/path/to/MyLean/native/lean-runtime-android.patch`를 적용합니다. `B`는 별도 CMake 빌드 디렉터리입니다.
- `ART`에는 conda-forge의 `linux-aarch64/lean4-4.33.0-h81d9156_0.conda`에서 꺼낸 `lib/lean/libLean.a`, `libStd.a`, `libInit.a` 세 파일을 둡니다. 원본 패키지 SHA-256은 `87cad093a8e5c35d33b90edf44050b048d005106712b09afa5024101d465019a`입니다.
- `PREFIX`는 Android arm64용 libuv 1.48.0과 GMP 6.3.0 설치 위치입니다. libuv는 NDK CMake toolchain으로 정적 빌드했습니다. `lib/pkgconfig/libuv-static.pc`를 같은 디렉터리에 `libuv.pc`로 복사하면 Lean의 패키지 탐색이 찾습니다. GMP는 NDK의 `CC`, `AR`, `RANLIB`를 지정하고 `--host=aarch64-linux-android --disable-shared --enable-static --with-pic --disable-assembly`로 빌드했습니다.
- `SSL`은 OpenSSL 3.5.4 소스 빌드 디렉터리입니다. `ANDROID_NDK_ROOT`에 NDK 경로를 지정하고 `TC`를 PATH에 추가한 뒤 `./Configure android-arm64 -D__ANDROID_API__=29 no-shared no-tests no-apps`, `make build_libs`를 실행했습니다.

```sh
export PKG_CONFIG_LIBDIR="$PREFIX/lib/pkgconfig"
cmake -S "$SRC/src" -B "$B" -G "Unix Makefiles" \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-29 -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release -DSTAGE=1 -DUSE_LAKE=OFF -DUSE_GITHASH=OFF \
  -DLEAN_PLATFORM_TARGET=aarch64-linux-android -DUSE_MIMALLOC=OFF -DUSE_GMP=ON \
  -DGMP_INCLUDE_DIR="$PREFIX/include" -DGMP_LIBRARIES="$PREFIX/lib/libgmp.a" \
  -DOPENSSL_INCLUDE_DIR="$SSL/include" -DOPENSSL_SSL_LIBRARY="$SSL/libssl.a" \
  -DOPENSSL_CRYPTO_LIBRARY="$SSL/libcrypto.a"
cmake --build "$B" --target leancpp leanshell leanmain leanrt_initial-exec -j8

"$TC/aarch64-linux-android29-clang++" -o "$B/lean.elf" "$B/lib/temp/libleanmain.a" \
  -Wl,--start-group "$B/lib/temp/libleanshell.a" "$B/lib/lean/libleancpp.a" \
  "$ART/libLean.a" "$ART/libStd.a" "$ART/libInit.a" "$B/runtime/libleanrt_initial-exec.a" \
  -Wl,--end-group "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" \
  "$SSL/libssl.a" "$SSL/libcrypto.a" -static-libstdc++ -ldl -lm -llog \
  -Wl,--export-dynamic,-z,max-page-size=16384,-z,common-page-size=16384 -Wl,--build-id=sha1
# MyLean 프로젝트 루트에서 실행
"$TC/llvm-strip" --strip-all -o app/src/main/jniLibs/arm64-v8a/liblean.so "$B/lean.elf"
./gradlew :app:assembleDebug
```

새 심볼은 strip 전의 `$B/lean.elf`에 있습니다. Init 데이터 묶음 생성에는 `native/mksetup2.py`를 사용합니다.
