# Windows PC 에서 빌드하고 에뮬레이터로 확인하기

2026-11-27 부터 빌드와 화면 확인은 Windows PC 한 대에서 끝까지 한다. 맥과 실기기를 거치지 않는다.
빌드는 WSL2(Ubuntu 24.04)에서 하고, 화면은 Windows 의 Android 에뮬레이터에서 본다. 여기 적힌 스크립트는 `tools/windows/` 에 있다.

## 한 번만 해 두는 준비

| 무엇 | 어디에 | 어떻게 |
| --- | --- | --- |
| 빌드 도구, JDK 17 | WSL | `apt-get install build-essential cmake ninja-build pkg-config unzip zip zstd m4 autoconf libtool python3 openjdk-17-jdk-headless git curl file` |
| Lean 4.33.0 | WSL `~/.elan` | elan 설치. 쓰기 전에 `source ~/.elan/env`. JVM 테스트의 진짜 서버도 `lean` 이 PATH 에 있어야 뜬다 |
| Android SDK(Linux) | WSL `~/android-sdk` | commandline-tools 를 풀고, 저장소의 `local.properties` 에 `sdk.dir` 을 적는다. 플랫폼과 빌드 도구는 Gradle 이 받는다 |
| NDK r27, Lean 런타임 | WSL `~/mylean-build433` | `tools/windows/deps.sh`(libuv, GMP, OpenSSL)와 `tools/windows/rt.sh arm64`, `rt.sh x86_64`. `native/BUILD.md` 를 그대로 옮긴 것이다 |
| 저장소 | WSL `~/MyLean4` | Windows 쪽 클론을 `/mnt/c/...` 에서 `git clone` 한 것. `/mnt/c` 위에서 바로 빌드하면 느리다 |
| 에뮬레이터 | Windows | AVD `garden33`: API 33, google_apis x86_64, 1080x2400, 420dpi. `emulator -avd garden33 -no-snapshot -no-boot-anim` (소리를 끄려면 `-no-audio` 를 더한다) |

**에뮬레이터는 x86_64 이고 ARM 변환이 없다.** 그래서 arm64 `libgarden.so` 는 돌지 않는다. `tools/windows/android.sh` 가 저장소의 `build-android.sh` 로 arm64 를 만든 뒤
같은 스크립트를 x86_64 로 바꿔 한 번 더 돌리고, `app/build.gradle.kts` 의 `abiFilters` 에 `x86_64` 를 더한다. **이 `abiFilters` 변경은 커밋하지 않는다.**
arm64 묶음은 빌드와 링크까지만 확인되는 셈이다.
`android.sh` 는 자기가 든 작업 트리를 빌드한다(`git worktree` 로 따로 받은 곳에서도 그대로 돈다). 다른 작업 트리를 빌드하려면 `GARDEN_REPO=<경로>` 를 준다.

**에뮬레이터 `garden33` 은 Claude 전용이다(2026-11-29 에 정함).** 다른 에뮬레이터가 함께 켜져 있을 수 있으니 adb 를 부르는 셸마다 `ANDROID_SERIAL` 을 `garden33` 의 시리얼로 고정한다.
시리얼은 `adb devices` 로 보고 `adb -s <시리얼> emu avd name` 이 `garden33` 인지 확인한다(보통 `emulator-5554` 지만 켠 순서에 따라 달라지므로 에뮬레이터를 다시 켠 뒤에는 다시 본다).
`tools/windows` 의 스크립트는 `-s` 없이 adb 를 부르고 이 변수를 따른다. 변수 없이 기기가 둘이면 "more than one device/emulator" 로 멈춘다. WSL 쪽 빌드는 adb 를 부르지 않는다. 다른 기기는 건드리지 않는다.

**폰에 깔아 보기.** 폰은 무선 디버깅으로 붙인다(Android 11 이상: 설정의 개발자 옵션에서 무선 디버깅을 켜고, "페어링 코드로 기기 페어링"의 주소와 코드로 `adb pair`, 화면 맨 위의 주소로 `adb connect`).
디버그판은 Play 판과 패키지 이름이 같고 서명이 달라서 Play 판 위에 깔리지 않는다. Play 판을 지우면 그 폰의 진행 기록이 사라지므로 지우지 않는다.
`./gradlew :app:assembleDebug -Pgarden.side=true` 로 만들면 패키지 이름이 `org.comseung.mylean.dev`, 앱 이름이 "등식 정원 dev" 인 디버그판이 되어 Play 판 옆에 따로 깔린다.
폰에 보내는 명령은 언제나 `adb -s <폰 주소>` 로 기기를 적는다. 이 옵션 없이 만든 보통의 디버그판과 에뮬레이터 확인은 달라지지 않는다. 폰에 깐 뒤에는 옵션 없이 다시 `assembleDebug` 를 해서 에뮬레이터용 APK 를 되돌려 둔다.

## 확인 순서

```sh
source ~/.elan/env
cd ~/MyLean4/lean-exp2/garden
lake build && lake build garden-repl
lake exe export-content --out export      # 모든 판 ok. 끝난 뒤 git status 가 깨끗해야 한다(lake-manifest.json 은 지운다)
python3 ../../protocol/tools/record_golden.py --check --worlds export/worlds.json ../../protocol .lake/build/bin/garden-repl   # problems: 0
cd ~/MyLean4
bash tools/windows/android.sh             # libgarden.so 둘과 gardendata.zip
./gradlew :core:model:test :core:game:test :engine:api:test :engine:fake:test :engine:process:test \
  -Pgarden.server="$HOME/MyLean4/lean-exp2/garden/.lake/build/bin/garden-repl"
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
```

WSL 의 Gradle 은 Windows 의 에뮬레이터에 붙지 못한다. 그래서 `connectedDebugAndroidTest` 대신 APK 둘을 Windows 로 복사해 `adb` 로 돌린다(PowerShell 이나 Git Bash).

```sh
adb shell "input keyevent KEYCODE_WAKEUP; svc power stayon true; settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0"
adb install -r -t app-debug.apk
adb install -r -t app-debug-androidTest.apk
adb shell am instrument -w org.comseung.mylean.test/org.comseung.mylean.KoreanTestRunner
```

- 화면이 꺼져 있으면 테스트가 "No compose hierarchies found" 로 무더기로 실패한다. 먼저 깨운다.
- 테스트는 한국어 문구로 기대값을 적었다. 러너 `KoreanTestRunner`(`app/src/androidTest`)가 에뮬레이터의 언어와 상관없이 한국어로 돌게 한다:
  core 가 만드는 문장(`GameText`)과 콘텐츠 문구를 한국어로 못 박고, 앱 언어를 한국어로 바꿨다가 끝나면 되돌린다(안드로이드 13 이상. `garden33` 은 API 33 이다).
  러너 이름이 예전 것(`androidx.test.runner.AndroidJUnitRunner`)이면 "Unable to find instrumentation info" 로 바로 끝난다.
  테스트가 중간에 죽으면 앱 언어가 한국어로 남는다. `adb shell cmd locale set-app-locales org.comseung.mylean --locales ""` 로 푼다.
- 에뮬레이터를 몇 시간 켜 두면 느려져서 `FirstPlayableDeviceTest` 의 응답 시간 검사(500ms)가 실패한다. 에뮬레이터를 껐다 켜고 그 클래스만 다시 돌린다.
  세 시간 넘게 켜 두고 화면을 수백 번 캡처한 뒤에는 테스트 도중 "INSTRUMENTATION_ABORTED: System has crashed" 로 끝난 적도 있다(2026-11-28.
  `adb logcat` 에 system_server 의 Watchdog 이 `SurfaceControl.captureLayers` 에서 멈춘 것으로 나온다). 껐다 켜면 된다.

## 계측 테스트는 영향 받는 쪽만

전체 42개는 에뮬레이터에서 6분 반에서 8분쯤 걸린다. 그 대부분은 화면 변경과 상관없는 일곱 테스트다(2026-11-27 의 전체 실행 한 번, 463초).

| 클래스 | 수 | 시간 | 무엇을 보나 | 언제 돌리나 |
| --- | --- | --- | --- | --- |
| `engine.NativeEngineDeviceTest` | 3 | 173초 (측정 132, golden 35, 죽이기 6). 144판에서는 144초(golden 59. 측정은 열 바퀴에서 세 바퀴로 줄였다) | 폰 안 Lean 이 PC 의 녹화와 같은 답을 내는지, 응답 시간과 콜드 스타트, 죽여도 돌아오는지 | Lean, 콘텐츠, `engine/`, `protocol/`, `native/` 를 고쳤을 때 |
| `ui.proof.StagePlayDeviceTest` | 1 | 판마다 3–5초(144판 470초, 월드 하나 12판 55초). 인자가 없으면 건너뛴다 | 진짜 Lean 으로 고른 판을 카드만 눌러 풀고, 클리어와 별, 힌트, 판마다의 캡처 | 판이나 월드를 더하거나 고쳤을 때 그 판만. 전체는 버전을 내기 전에 한 번 |
| `ui.proof.FirstPlayableDeviceTest` | 3 | 142초 (입력 101, 카드 39) | 진짜 Lean 으로 입문, 씨앗, 덧셈 스무 판을 풀며 한 수 0.5초 | 위와 같을 때, 그리고 증명 화면의 수 두기(조립대, 입력줄, 손패)를 고쳤을 때 |
| `ui.proof.ProofScreenTest` | 18 | 121초 (열 판 풀기 둘 42초) | 가짜 엔진으로 증명 화면의 동작 | `ui/proof`, `core/game` 의 증명 쪽을 고쳤을 때 |
| `ui.garden.GardenScreenTest` | 10 | 16초 | 정원과 월드 지도 | `ui/garden`, `core/game` 의 정원 쪽을 고쳤을 때 |
| `ui.inventory.TidyLoadoutScreenTest` | 5 | 9초 | 인벤토리와 「정돈」 장착, 묶음 줄(한 개는 증명 화면) | `ui/inventory`, 「정돈」을 고쳤을 때 |
| `ui.proof.TidyPracticeCoachTest` | 2 | 3초 | 덧셈 보스 뒤 연습 판(`add.tidy`)의 안내: 장착 화면을 겹쳐 열고 묶음을 끼워 한 수에 끝내기 | `ui/proof/Coach.kt`, 「정돈」 장착 화면을 고쳤을 때 |
| `RoomProgressStoreTest`, `ExampleInstrumentedTest` | 4 | 1초 미만 | 저장 | `core/data` 를 고쳤을 때 |

고른 클래스만 돌릴 때는 `-e class` 에 쉼표로 잇는다.

```sh
adb shell am instrument -w -e class org.comseung.mylean.ui.proof.ProofScreenTest,org.comseung.mylean.ui.inventory.TidyLoadoutScreenTest \
  org.comseung.mylean.test/org.comseung.mylean.KoreanTestRunner
```

새 판은 화면에서 손으로 풀지 않고 `StagePlayDeviceTest` 로 푼다. `-e stages` 나 `-e worlds` 로 고르고, `-e pretty true` 를 더하면 예쁜 표기로 푼다.
캡처는 기기의 `/sdcard/Android/data/org.comseung.mylean/files/stage-play`(예쁜 표기는 `stage-play-pretty`)에 쌓이고, 판마다의 결과는 `adb logcat -d -s GardenStagePlay` 에 `GARDEN_STAGE_PLAY <판> {…}` 로 남는다. `"problems":[]` 이 아닌 판만 캡처를 열어 본다.

```sh
adb shell am instrument -w -e class org.comseung.mylean.ui.proof.StagePlayDeviceTest -e worlds canopy \
  org.comseung.mylean.test/org.comseung.mylean.KoreanTestRunner
```

판만 더하고 Kotlin 을 건드리지 않은 PR 은 `export-content`, `record_golden.py --check`, `UpgradeTest`, 그리고 계측의 `NativeEngineDeviceTest` 와 새 판의 `StagePlayDeviceTest` 면 된다(2026-11-29 에 정함).

무엇에 걸리는지 가리기 어려운 변경(Lean 런타임을 다시 빌드했을 때, 여러 모듈을 함께 고쳤을 때)은 전체를 돌린다. 기록에는 돌린 클래스와 돌리지 않은 클래스를 적는다.

병합할 때마다 전체를 돌리지는 않는다(2026-11-27 에 정함). 요청 하나에 병합 하나꼴이라 그때마다 돌리면 줄인 보람이 없다. 전체는 큰 수정(여러 화면이 걸린 변경, 길 찾기나 증명 세션 같은 공용 코드의 변경)이 있을 때와, 마지막으로 전체를 돌린 지 오래됐을 때(병합 다섯 번쯤) 한 번 돌린다. 받은 그대로와 고친 뒤로 나눠 두 번 돌리지 않고, 애니메이션을 켠 채로 돌리는 것은 움직임을 건드린 PR 에서만 한다. JVM 테스트도 바뀐 모듈만 돌리고 Kotlin 을 건드리지 않은 PR 은 건너뛴다. 출시 빌드 때는 전부 돌린다.

마지막으로 전체를 돌린 것:

| 날짜 | 커밋 | 결과 |
| --- | --- | --- |
| 2026-11-27 | `f8c8e41` (PR 14) | JVM 217, 계측 42, 실패 0 |
| 2026-11-28 | `f738d53` (PR 17, 출시 빌드) | JVM 218(`./gradlew cleanTest test`, 앱 모듈의 1개 포함), 계측 42(디버그판), 실패 0. 출시판은 손으로 19판 |
| 2026-11-28 | PR 18 (여러 언어, `b9d94ff` 를 고친 것) | JVM 222(PC 언어를 한국어와 영어로 한 번씩), 계측 42(기기 언어 영어, `KoreanTestRunner`), 실패 0. 화면은 다섯 언어로 손으로 |
| 2026-11-28 | PR 27 (버전 1.2, `055dcb6` 을 고친 것) | JVM 235(다섯 모듈), 계측 42, 실패 0. 받은 그대로는 계측 1개 실패(녹화 수 102→103). 1.1 에서 덮어 깔기 여섯 세이브 실패 0. |
| 2026-11-28 | `a269303` (PR 23, 버전 1.1) | JVM 220, 계측 42(디버그판), 실패 0. 정보 탭의 개인정보처리방침 줄은 다섯 언어로, 출시판은 손으로 |
| 2026-11-29 | `c76f677` (PR 32, 1.4 의 기반과 덧셈) | JVM 246(다섯 모듈), 계측 45, 실패 0. 1.1 과 1.3 에서 덮어 깔기 열두 세이브 실패 0. |
| 2026-11-29 | `8d2ab25` (PR 33, 1.4 의 곱셈) | JVM 248(다섯 모듈), 계측 45. 응답 시간 검사 1개가 한 번 실패했고 `FirstPlayableDeviceTest` 만 다시 돌려 통과. 1.1 과 1.3 에서 덮어 깔기 열두 세이브 실패 0. 같은 문서의 "곱셈 (PR 33)" |
| 2026-11-29 | `85494a1` (PR 35, 1.4 의 거듭제곱 도전 판) | JVM 248(다섯 모듈), 계측 45, 실패 0. 덮어 깔기는 버전을 내기 전에 한 번 하기로 해서 하다가 멈췄다. 같은 문서의 "거듭제곱 (PR 35)" |
| 2026-11-29 | `93bf727` (PR 38, 1.4 의 함의 숲) | 전체는 아니다. JVM 248(다섯 모듈), 계측은 `NativeEngineDeviceTest` 3개만, 실패 0. 진짜 1.3 진행에 한 번 덮어 깔아 기록 그대로. 같은 문서의 "함의 숲 (PR 38)" |
| 2026-11-29 | `57587e0` (PR 39, 1.4 의 소거) | 전체는 아니다. JVM 248(다섯 모듈), 계측은 `NativeEngineDeviceTest` 3개만, 실패 0. 덮어 깔기 없음. 같은 문서의 "소거 (PR 39)" |
| 2026-11-29 | `f76f81c`, `3cf480d` (PR 40, 1.4 의 부등식과 정수론) | 전체는 아니다. JVM 248(다섯 모듈), 계측은 `NativeEngineDeviceTest` 3개만, 실패 0. 새 판 열셋 가운데 열을 화면에서 풀고 범위를 줄여 멈췄다. `-Pgarden.side=true` 의 dev 판을 폰에 따로 깔아 봤다. 같은 문서의 "부등식과 정수론 (PR 40)" |
| 2026-11-29 | `25b4ba8` (PR 42, 1.4 의 우듬지) | 전체는 아니다. JVM 248(다섯 모듈), 계측은 `NativeEngineDeviceTest` 3개만, 실패 0. 새 판은 화면에서 풀지 않고 PR 41 의 `StagePlayDeviceTest` 초안을 얹어 풀었다(우듬지 12판 53초, 부등식과 정수론 36판 124초. 초안은 잘림 검사의 오탐으로 실패로 끝난다). 같은 문서의 "우듬지 (PR 42)" |
| 2026-11-29 | `cb73c78`, `8a761ae` (PR 43, 칠판 수식 예쁘게 보기. 1.4 의 마지막) | 전체. JVM 258(다섯 모듈), 계측 46, 실패 0. `StagePlayDeviceTest` 로 144판을 지금 표기와 예쁜 표기로 한 번씩(각 470초, 실패 0). 덮어 깔기는 1.3 세이브 여섯, 1.1 세이브 둘, 진짜 1.3 진행에서 실패 0. 같은 문서의 "칠판 수식 예쁘게 보기 (PR 43)" |
| 2026-11-29 | `61effe7` (PR 45, 카드의 식도 예쁜 표기로) | 전체. JVM 260(다섯 모듈), 계측 48(47 통과, `StagePlayDeviceTest` 는 인자가 없어 건너뜀), 실패 0. `StagePlayDeviceTest` 로 144판을 예쁜 표기로(470초, 실패 0). 덮어 깔기 묶음은 다시 하지 않았다. 화면을 조작해 보는 확인은 줄였다. 같은 문서의 "카드의 식도 예쁜 표기로 (PR 45)" |
| 2026-11-29 | `21710cb` (PR 47, 버전 1.4 출시판) | 전체는 아니다. JVM 260(다섯 모듈), 계측은 `NativeEngineDeviceTest` 3개만, 실패 0. 서명된 AAB(versionCode 4, arm64 만, 86.6MB)를 만들고, 출시판을 에뮬레이터에 새로 깔아 입문 1 을 깨고 1.3 출시판의 진짜 진행 위에 덮어 깔아 기록 그대로. Play 프로덕션에 4 (1.4) 를 전체 출시로 올렸다(01:19 UTC). |
| 2026-11-30 | `ccfe9e0` (PR 78, 1.12 집합 월드에 master 를 합친 것) | 전체. JVM 289(다섯 모듈), 계측 54(53 통과, `StagePlayDeviceTest` 는 인자가 없어 건너뜀), 실패 0. 집합 카드를 logic 묶음으로 고친 뒤 JVM 289 와 계측 셋(`NativeEngineDeviceTest`, `FirstPlayableDeviceTest`, `ProofScreenTest`) 27개, 새 판 18개 다시. |

## 출시판 만들기

출시판은 R8 을 켜고 arm64 만 담는다.

**열쇠.** 서명 열쇠와 비밀번호는 저장소에 두지 않는다. `app/build.gradle.kts` 가 저장소 맨 위의 `local.properties`(git 에 없다)를 먼저 보고, 없으면 환경 변수를 본다.
둘 다 없으면 서명 없는 `app-release-unsigned.apk` 가 나온다.

| `local.properties` | 환경 변수 | 값 |
| --- | --- | --- |
| `garden.release.storeFile` | `GARDEN_RELEASE_STORE_FILE` | 열쇠 파일의 경로. WSL 에서 빌드하므로 WSL 에서 보이는 경로를 적는다 |
| `garden.release.storePassword` | `GARDEN_RELEASE_STORE_PASSWORD` | 열쇠 파일의 비밀번호 |
| `garden.release.keyAlias` | `GARDEN_RELEASE_KEY_ALIAS` | 열쇠의 이름 |
| `garden.release.keyPassword` | `GARDEN_RELEASE_KEY_PASSWORD` | 열쇠의 비밀번호 |

열쇠는 사용자가 한 번 만들어 저장소 밖에 보관한다. 잃으면 같은 앱으로 업데이트를 낼 수 없다.

```sh
keytool -genkeypair -keystore ~/keys/garden-release.jks -storetype PKCS12 -alias garden -keyalg RSA -keysize 2048 -validity 10000
```

**빌드.** `tools/windows/android.sh` 가 에뮬레이터용으로 더해 둔 `x86_64` 를 먼저 뺀다. 내보내는 파일은 arm64 만 담는다.

```sh
cd ~/MyLean4
sed -i 's/abiFilters += listOf("arm64-v8a", "x86_64")/abiFilters += "arm64-v8a"/' app/build.gradle.kts
git status -s                              # app/build.gradle.kts 가 바뀐 것으로 나오면 안 된다
./gradlew :app:assembleRelease :app:bundleRelease
~/android-sdk/build-tools/36.0.0/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk   # Verifies, 서명자가 내 열쇠인지
jarsigner -verify app/build/outputs/bundle/release/app-release.aab                                                        # jar verified
```

**크기.** APK 와 AAB 는 `ls -l` 로, APK 안의 항목은 `unzip -lv app-release.apk | sort -k3 -n -r | head` 로 본다.
Play 가 재는 것은 폰 한 대가 받는 크기다. `bash tools/windows/aab-size.sh app/build/outputs/bundle/release/app-release.aab` 가 Gradle 이 받아 둔 bundletool 로 arm64 폰의 받는 크기를 바이트로 찍는다.
2026-11-28 의 값은 APK 61.9MB, AAB 61.6MB, 받는 크기 59.0MB 다.

**에뮬레이터에서 볼 때.** 에뮬레이터는 x86_64 라서 `abiFilters` 에 `x86_64` 를 더한 채로 `:app:assembleRelease` 를 한 번 더 한다(커밋하지 않고, 이 파일은 내보내지 않는다).
디버그판과 서명이 다르므로 `adb uninstall org.comseung.mylean` 뒤에 깐다. 앱 데이터가 지워진다.
출시판은 `run-as` 가 되지 않는다. 진행을 넣으려면 `su 0` 으로 넣는다(`garden33` 은 google_apis 이미지라 `su` 가 된다):
`adb shell "su 0 sh -c 'sqlite3 /data/data/org.comseung.mylean/databases/garden.db < /data/local/tmp/seed.sql'"`. 앱을 한 번 켜서 데이터베이스가 생긴 뒤에 한다.
계측 테스트는 출시판에 대고 돌리지 못한다(R8 이 테스트 러너가 쓰는 클래스를 지우거나 이름을 바꾼다. 까닭은 확인 기록에 있다). 계측 테스트는 디버그판으로 전부 돌리고, 출시판은 손으로 본다:
앱이 뜨는지, 폰 안 Lean 으로 판이 깨지는지, 껐다 켜도 진행과 두던 수가 남는지, 정보 탭에 개발자 메뉴가 없는지, `adb logcat` 에 `FATAL EXCEPTION` 이 없는지.

## Play 에 올리기

첫 출시(앱 만들기, 앱 콘텐츠 선언, 첫 AAB)는 2026-11-28 에 Play Console 화면에서 했다. 그 뒤의 업데이트는 `tools/play/publish.py` 로 WSL 에서 올린다(Play Developer API).

**열쇠.** Play Console 에 연결한 서비스 계정의 JSON 키를 쓴다. 저장소에 두지 않는다.
스크립트는 환경 변수 `GARDEN_PLAY_KEY` 를 먼저 보고, 없으면 `~/keys/play-publisher.json` 을 본다.
이 계정은 Play Console 의 "사용자 및 권한"에서 등식 정원 앱에만 권한을 받았다(앱 정보 보기, 프로덕션과 테스트 트랙 출시, 앱 정보 관리).

**준비(한 번).**

```sh
python3 -m venv ~/.venvs/play
~/.venvs/play/bin/pip install google-api-python-client google-auth
```

**쓰기.**

```sh
~/.venvs/play/bin/python tools/play/publish.py status          # 트랙과 버전을 읽기만 한다
~/.venvs/play/bin/python tools/play/publish.py upload --aab app/build/outputs/bundle/release/app-release.aab \
  --name "2 (1.1)" --notes-dir <언어별 txt 가 든 폴더>          # 연습: 올리고 검사만 받고 버린다
# 위에 --commit 을 더하면 프로덕션 트랙에 초안으로 저장한다. 검토 제출은 콘솔의 게시 개요에서 사람이 누른다
# --status completed --commit 은 저장과 함께 전체 출시로 검토에 들어간다. 사용자가 올리라고 했을 때만 쓴다
```

버전을 낼 때는 프로덕션과 내부 테스트에 같은 AAB 를 함께 올린다(2026-12-21 에 정함). `upload` 에 `--also-track internal` 을 더하면 한 제출 안에서 둘 다 올라간다.
올린 뒤 SeungJu 에게 알릴 때는 내부 테스트 공유 링크 <https://play.google.com/apps/internaltest/4701518642255755882> 도 함께 적는다(2026-12-22 에 정함. 내부 테스트는 검토를 기다리지 않고 바로 받을 수 있다).
프로덕션에만 올린 버전은 `publish.py track --code <versionCode> --track internal --name "<출시명>" --notes-dir <폴더> --commit` 으로 내부 테스트에도 놓는다(AAB 를 다시 올리지 않는다).

`versionCode` 는 올릴 때마다 커야 한다(`app/build.gradle.kts`). 검토 중인 제출이 있을 때는 `--commit` 을 쓰지 않는다.

## 업데이트 확인

예전 버전을 쓰던 사람이 새 버전을 받았을 때 진행이 그대로인지 본다. 버전을 내기 전에 한 번 한다(PR 마다 하지 않는다).
덮어 깔기는 바로 앞에 출시한 버전에서 세이브 여섯을 모두, 그보다 앞선 버전에서는 `all-stars` 와 `add-midway` 둘씩만 본다(2026-11-29 에 정함. JVM 테스트는 모든 버전의 여섯을 그대로 본다). 무엇을 지켜야 하는지는 `protocol/releases/README.md` 에 있다.

**1. JVM 테스트(WSL).** 출시한 버전마다 본보기 세이브 여섯을 지금 콘텐츠로 계산해 본다. 몇 초면 끝난다.

```sh
./gradlew :core:model:test --tests '*UpgradeTest*' -Pgarden.saves.out="$HOME/saves"    # ~/saves/1.1/<이름>.sql 도 함께 만든다
```

**2. 덮어 깔기(에뮬레이터).** 예전 버전의 APK 와 새 APK 를 같은 열쇠로 만든다. 디버그판 둘이면 된다(WSL 의 디버그 열쇠가 같다).
출시판끼리 보려면 둘 다 출시 열쇠로 서명하고 `abiFilters` 에 `x86_64` 를 더한 채로 만든다(위 "출시판 만들기"의 "에뮬레이터에서 볼 때").

```sh
git worktree add ~/MyLean-1.1 v1.1                       # 예전 버전은 따로 받은 작업 트리에서 만든다
cp ~/MyLean4/local.properties ~/MyLean-1.1/              # sdk.dir
(cd ~/MyLean-1.1/lean-exp2/garden && lake build && lake build garden-repl)
# 예전 버전의 android.sh 는 ~/MyLean4 만 본다. 지금 것을 쓰고 어느 작업 트리인지 GARDEN_REPO 로 알려 준다
GARDEN_REPO=~/MyLean-1.1 bash ~/MyLean4/tools/windows/android.sh
cd ~/MyLean-1.1 && ./gradlew :app:assembleDebug
cd ~/MyLean4 && ./gradlew :app:assembleDebug
```

APK 둘과 `~/saves/1.1` 을 Windows 로 복사한 뒤 Git Bash 에서 돌린다.

```sh
bash tools/windows/upgrade-check.sh app-1.4.apk app-new.apk saves/1.4                          # 바로 앞 버전: 여섯 모두. 세이브마다 "기록 N줄 그대로", 끝에 "실패: 0"
bash tools/windows/upgrade-check.sh app-1.3.apk app-new.apk saves/1.3 all-stars add-midway     # 더 앞선 버전(1.3, 1.1): 둘씩
```

기기가 둘 이상 붙어 있으면 `ANDROID_SERIAL` 이 있어야 시작한다. 세이브 하나에 20초쯤 걸린다(앱이 앞에 올 때까지만 기다린다. 2026-11-29 에 1.3 여섯 119초, 1.1 둘 36초).
캡처 때 앱이 앞에 없으면 실패로 센다.

세이브마다 앱을 지우고 예전 것을 깔아 세이브를 넣고, 새 것을 덮어 깐 뒤 기록 표(`stage_record`, `draft`, `loadout`)가 한 글자도 달라지지 않았는지와 앱이 죽지 않았는지를 본다.
캡처 `<이름>-1-old.png` 와 `<이름>-2-new.png` 가 `upgrade-shots/` 에 쌓인다. 정원의 나무와 꽃, 별이 같은지 눈으로 견준다.
그 뒤 `add-midway` 하나는 손으로 더 본다: "이어하기"로 들어가면 풀던 수가 칠판에 있는지, 인벤토리의 카드가 그대로인지.

## 화면을 손으로 볼 때

캡처를 보고 화면을 조작하며 확인하는 일은 되도록 하지 않는다(2026-11-29 에 정함). 느리고 에뮬레이터를 오래 붙잡는다.
동작은 계측 테스트로, 새 판은 `StagePlayDeviceTest` 로 본다. 되풀이해서 볼 것이면 테스트로 옮긴다.
손으로 보는 것은 테스트가 볼 수 없는 것만이다: 새 화면 요소의 생김새, 움직임, 스토어용 캡처. 그때도 테스트가 남긴 캡처로 볼 수 있으면 그것으로 본다.

- 진행 만들기: `python3 tools/windows/seed.py <worlds.json> seed.sql intro,seed,add,mul` 이 그 월드들을 깬 `stage_record` 를 만든다.
  `adb push seed.sql /data/local/tmp/` 뒤 `adb shell "run-as org.comseung.mylean sh -c 'sqlite3 databases/garden.db < /data/local/tmp/seed.sql'"` 로 넣는다(앱을 먼저 멈춘다).
- `tools/windows/ui.py` (Windows 의 Python): `dump` 는 화면의 글자와 자리를, `tap <글자>` 는 탭을, `shot <이름>` 은 캡처를,
  `play "rw [add_zero]" "rw [h] at h" "exact h" rfl` 은 카드만 눌러 그 수들을 두고, `nxt <이름>` 은 클리어 화면을 찍고 다음 판으로 간다.
  자리 탭은 `"rw [mul_comm]@a * b"` 처럼 적는다. 택틱 단추가 화면 밖이면 줄을 밀어 찾는다.
- 캡처는 확인한 일의 문서 옆에 둔다(`docs/<일>-verification/`. 저장소에는 넣지 않는다).
- 다른 크기의 화면으로 볼 때: 에뮬레이터를 따로 만들지 않고 `adb shell wm size` 와 `wm density` 로 창 크기를 바꾼다. 앱은 돌린 방향이나 기기 종류가 아니라
  창의 폭과 높이(dp)만 보고 배치를 고르므로(`shared` 의 `ui/WindowSize.kt`) 이것으로 눕힌 폰과 태블릿을 모두 본다.
  짧은 변이 480dp 를 넘는 창에서는 화면 전체가 커진다(960dp 에서 1.3배). 1280×800dp 의 태블릿은 1.2배로 그려져 1067×667dp 의 창처럼 배치된다.
  눕힌 폰은 `adb shell wm size 2400x1080`, 태블릿은 `adb shell wm size 2560x1600; adb shell wm density 320`(1280×800dp), 세운 태블릿은 `1600x2560`.
  끝나면 `adb shell wm size reset; adb shell wm density reset` 으로 되돌린다. 되돌리지 않으면 다음 계측 테스트가 그 크기에서 돈다.
  증명 화면이나 화면 배치를 고친 PR 은 세운 폰에 더해 눕힌 폰 크기에서 한 번 본다. 계측 테스트에서는 `ProofScreenTest` 의
  `lyingPhoneKeepsTheBoardBesideTheHand` 하나가 눕힌 크기(780×360dp)를 본다(가짜 엔진, 한 판). 테스트가 길어지지 않게 가로 쪽은 이것만 둔다.
- 다른 언어로 볼 때: `adb shell cmd locale set-app-locales org.comseung.mylean --locales en` (`ja`, `zh`, `es`, 한국어는 `ko`, 기기 언어로 되돌리려면 `""`).
  앱이 떠 있어도 바로 바뀐다. `ui.py` 는 한국어 글자로 단추를 찾으므로 다른 언어에서는 `dump` 와 `shot`, 좌표 탭(`xy`)만 쓴다.
  언어가 달라도 같은 흐름을 밟으려면 단추를 리소스 이름으로 찾아야 한다.

## 스토어용 캡처와 영상

스토어에 올릴 화면과 플레이 영상의 원본은 `tools/windows/store-shots.sh` 로 찍는다. 고른 판과 상태, 다시 찍는 순서는 `store/raw/README.md` 에 있다.

```sh
bash tools/windows/store-shots.sh shots ko en ja zh es    # store/raw/<언어>/ 에 일곱 장씩
bash tools/windows/store-shots.sh video ko en             # store/raw/video/ 에 네 편씩
bash tools/windows/store-shots.sh restore                 # 데모 모드, 터치 표시, 앱 언어, 시계를 원래대로
```

- 상태 표시줄은 데모 모드로 고정하고(9:41), 진행은 `seed.py` 로 심는다. `seed.py` 는 두던 수(`draft=<판>:<n>`)와 설정(`set=`, `clear=`)도 넣을 수 있다.
- 정원의 하늘은 폰의 시각을 따른다. 스크립트가 시각을 바꾸므로(`auto_time 0`) 끝나면 `restore` 로 되돌린다.
- 영상의 터치는 `tools/windows/touch.sh` 가 에뮬레이터의 터치 장치에 바로 적어 넣는다. `adb shell input tap` 으로 넣은 터치는 터치 표시(`show_touches`)에 그려지지 않는다.
- 스크립트가 도는 동안 `store-shots.sh` 와 `ui-lang.py` 를 고치지 않는다(bash 는 스크립트를 읽어 가며 돈다).

## 움직임을 볼 때

- `tools/windows/motion-rec.sh out.mp4 12 tap "다음:" sleep 3` 은 `ui.py` 가 누르는 동안 화면을 녹화하고 화면이 바뀐 시각을 적어 준다.
  `tools/windows/motion-sheet.sh out.mp4 3.6 4.4 sheet.png` 은 그 사이의 프레임을 모두 한 장에 늘어놓는다(PATH 의 ffmpeg).
- 220ms 짜리 움직임은 프레임이 여남은 장뿐이다. 무엇이 무엇 위에서 옅어지는지는 `adb shell settings put global animator_duration_scale 5` 로 다섯 배 느리게 찍어 보고, 길이는 1 로 본다.
  0 은 동작 줄이기다(계측 테스트를 돌릴 때의 값). 끝나면 계측 테스트 전에 0 으로 되돌린다.
- 에뮬레이터를 몇 시간 켜 두면 초당 7장쯤으로 느려져서 움직임이 모두 끊겨 보인다. `adb shell dumpsys gfxinfo org.comseung.mylean` 의 50% 프레임 시간이 20ms 안팎인지 보고, 아니면 껐다 켠다.

## Git Bash 에서 WSL 을 부를 때

`wsl -- bash -lc '…$VAR…'` 은 변수가 바깥에서 풀린다. 스크립트 파일로 쓰고 `MSYS_NO_PATHCONV=1 wsl -d Ubuntu -- bash /mnt/c/…/script.sh` 로 부른다.
