# iOS 앱 (`:iosApp`)

등식 정원의 iOS 앱입니다. 화면은 안드로이드 앱과 같은 코드입니다. 화면 코드와 문구가 공용 모듈 `:shared` 에 있고, 두 앱이 그것을 띄웁니다.

## 어떻게 같은 코드를 쓰는가

| 곳 | 내용 |
| --- | --- |
| `shared/src/commonMain/kotlin` | 화면 코드 전부(`GardenApp` 과 그 아래)와 테마. 두 플랫폼에 다 있는 API(Kotlin, Compose Multiplatform)만 씁니다 |
| `shared/src/commonMain/composeResources` | 화면 문구(`values*/strings.xml`, 열 언어)와 그림(`drawable`). 코드에서는 `Res.string.이름`, `Res.drawable.이름` 으로 읽습니다 |
| `shared/src/androidMain`, `shared/src/iosMain` | 플랫폼마다 다른 것의 구현(`actual`) |
| `app/` | 안드로이드 앱. `MainActivity` 가 `GardenApp()` 을 올립니다 |
| `iosApp/` | iOS 앱. `Main.kt` 의 `AppDelegate` 가 `GardenApp()` 을 올립니다. 앱을 눌러 보는 테스트와 앱 묶음을 만드는 작업도 여기 있습니다 |

플랫폼마다 다른 것은 공통 코드에 이름만 적고(`expect`), 구현은 플랫폼 폴더에 둡니다(`actual`).

| 공통 코드의 이름 | 안드로이드 | iOS |
| --- | --- | --- |
| `platform/Platform.kt` 의 `PlatformContext`, `LocalPlatformContext` | `android.content.Context`, `LocalContext` | 뜻 없이 하나뿐인 값 `IosContext` |
| 같은 파일의 `loadWorlds`, `openGardenDatabase`, `createNativeEngine` | 에셋, Room, `:lean` 프로세스(`:engine:native`) | 앱 묶음의 폴더, Application Support 의 `garden.db`, 앱 안 스레드의 Lean(`:engine:ios`. `iosApp` 의 `installIosEngine` 이 만드는 법을 넣어 줍니다) |
| 같은 파일의 `BackHandler`, `isImeVisible`, `uptimeMillis`, `appVersionName`, `isDebuggable` | 안드로이드의 것 그대로 | 화면 왼쪽 가장자리에서 밀기, 키보드 높이, `Info.plist` 의 버전 |
| `audio/GardenAudio` | `MediaPlayer`, `SoundPool`. 파일은 `shared/src/androidMain/res/raw/*.ogg` | `AVAudioPlayer`. 빌드할 때 `.ogg` 를 `.m4a` 로 바꿔 앱 묶음에 넣습니다(`ffmpeg` 필요) |
| `AppLanguage` | 시스템의 "앱 언어"(13 이상), 그 아래는 고른 값을 적어 두고 Activity 에 입힙니다 | 고른 언어를 `NSUserDefaults` 에 두고 화면을 그 자리에서 다시 그립니다 |
| `review/ReviewPrompt` | Play 의 리뷰 창 | App Store 의 리뷰 창(`SKStoreReviewController`). 언제 청할지는 같은 규칙입니다 |
| `ui/garden/GardenSystem` 의 `deviceHour`, `rememberReduceMotion`, `LightIconsOnSky` | `Calendar`, 애니메이터 배율, `enableEdgeToEdge` | `NSCalendar`, 동작 줄이기, `StatusBar` |
| `ui/dev/DevScreens` 의 `DevMenuScreen`, `LeanCheckScreen` | 폰 안 lean 실행 파일을 직접 돌리는 실험 둘이 더 있습니다 | 그 둘을 뺀 나머지 |

iOS 에만 있는 것 가운데 화면이 쓰는 것은 `shared/src/iosMain/kotlin/org/comseung/mylean/ios` 에 있습니다: 앱 묶음에서 자원을 찾는 `IosBundle`, 상태 표시줄의 글자색 `StatusBar`.
Lean 엔진에 닿는 것은 `iosApp/src/iosMain/kotlin` 에 있습니다: 엔진 만드는 법을 넣는 `installIosEngine`(`Main.kt`), Lean 이 멈췄을 때의 안내 `EngineStuck.kt`.

`:shared` 는 `:engine:ios` 에 기대지 않습니다. `:engine:ios` 는 C 로 된 Lean 서버와 잇는 cinterop 이 있어 Mac 에서만 컴파일되는데, 거기에 기대면 `:shared` 의 iOS 쪽 코드도 Mac 에서만 컴파일됩니다. 떼어 둔 덕에 `:shared` 의 iOS 쪽은 Windows 와 Linux 에서도 컴파일됩니다.

화면 문구의 언어는 Compose 가 iOS 의 언어 목록(`NSLocale.preferredLanguages`)의 첫 언어를 보고 고릅니다. `AppLanguage.apply()` 가 앱이 쓸 언어를 이 앱의 `AppleLanguages` 설정에 적어 그 목록을 덮습니다. iOS 설정의 "앱 언어"도 같은 곳에 적으므로, 지난번에 적은 값(`app_language_applied`)과 견주어 설정에서 바꾼 것인지 가립니다. 설정에서 고른 언어는 앱 안에서 고른 것으로 삼습니다. 문구 파일은 앱 묶음의 `compose-resources` 폴더에 들어갑니다. Xcode 프로젝트 없이 Gradle 이 실행 파일을 바로 링크하므로 `iosApp/build.gradle.kts` 가 `:shared` 의 리소스를 앱 묶음과 테스트 실행 파일 옆에 손수 넣습니다.

## 화면 코드를 고칠 때 지킬 것

- 화면 코드(`shared/src/commonMain`)에는 안드로이드나 iOS 에만 있는 API 를 쓸 수 없습니다. 쓰면 Mac 이 아니어도 컴파일이 멈춥니다(안드로이드 빌드, 그리고 `./gradlew :shared:compileCommonMainKotlinMetadata`).
- 플랫폼에 물을 것이 새로 생기면 `platform/Platform.kt` 에 `expect` 로 이름을 적고, `src/androidMain` 과 `src/iosMain` 에 `actual` 을 둡니다. 한쪽에만 두면 다른 쪽 컴파일이 멈춥니다. iOS 쪽도 Windows 에서 `./gradlew :shared:compileKotlinIosSimulatorArm64` 로 컴파일해 볼 수 있습니다.
- `shared/src/iosMain` 에서 `:engine:ios` 의 것을 쓰지 않습니다. 엔진에 닿는 코드는 `iosApp` 에 둡니다.
- 문구는 `composeResources/values*/strings.xml` 에 더합니다. 서식은 `%1$s`, `%2$d` 처럼 번호를 붙인 것만 쓰고, 따옴표는 `\'` 없이 그대로 적습니다.
- 그림은 `composeResources/drawable` 에 안드로이드의 벡터 XML 로 넣습니다.
- 곡을 더하면 `audio/GardenTracks.kt` 의 목록에 파일 이름을 적고, 파일을 `shared/src/androidMain/res/raw` 에 넣고, `GardenAudio.android.kt` 맨 아래의 표(`RAW`)에 한 줄 더합니다.
- 언어를 더하면 `AppLanguage.kt` 의 `appLanguageChoices`, 안드로이드의 `locales_config.xml`, `Info.plist` 의 `CFBundleLocalizations` 에 더합니다(`docs/CONTENT.md` 의 "다른 언어 더하기").

## 빌드와 실행 (Mac, 시뮬레이터)

먼저 Lean 서버를 iOS 용으로 묶어 둡니다(`native/ios/README.md`. 한 번만 하고, Lean 쪽을 고친 뒤에 다시 합니다).
데이터 묶음(`lean-exp2/garden/build/gardendata`)도 있어야 합니다(`tools/make_data.py`).
저장소를 새로 받았으면 이 폴더가 없습니다. 없으면 앱 묶음을 만드는 작업이 실패합니다.

```sh
cd lean-exp2/garden
python3 tools/make_data.py --server .lake/build/bin/garden-server --root "$(lean --print-libdir)" --root .lake/build/lib/lean --out build --worlds export/worlds.json
```

```sh
./gradlew :iosApp:simulatorApp          # iosApp/build/simulator/EquationGarden.app
xcrun simctl boot "iPhone 16"           # 이미 떠 있으면 넘어갑니다
open -a Simulator
xcrun simctl install booted iosApp/build/simulator/EquationGarden.app
xcrun simctl launch booted org.comseung.mylean
```

Xcode 프로젝트는 아직 없습니다. Gradle 이 실행 파일을 링크하고, 자원(Lean 데이터, `worlds.json` 과 번역, 소리)과 `Info.plist` 를 모아 앱 묶음을 만듭니다.
실기기와 TestFlight 에는 서명이 필요해서 그때 Xcode 프로젝트를 더합니다(포팅 계획의 8단계).

## 확인

```sh
./gradlew :shared:compileKotlinIosSimulatorArm64    # 화면 코드와 그 iOS 쪽 구현이 iOS 로 컴파일되는지(Windows 에서도 돈다)
./gradlew :iosApp:compileKotlinIosSimulatorArm64    # 앱의 시작점까지(Mac 에서만)
./gradlew :iosApp:iosSimulatorArm64Test             # 앱을 처음부터 눌러 본다(AppWalkTest). 그림은 iosApp/build/shots
```

`AppWalkTest` 는 앱의 화면 전체(`IosRoot`)를 그대로 띄우고 진짜 Lean 으로 판을 풉니다.

- 게임 소개, 입문 월드 5판(카드 누르기), 그 뒤로는 정원의 "시작"이 권하는 판을 입력줄에 쳐서 풉니다. 기본은 5판(씨앗 월드)입니다.
- 월드 지도, 정원 지도, 아래 탭(인벤토리, 온실, 설정), 설정에서 언어 바꾸기.
- 열 언어로 정원과 설정을 찍습니다.
- 맨 끝에 Lean 이 멈춘 상태를 만들어 "앱을 다시 열어 주세요" 안내가 열 언어로 맞게 뜨는지, 그동안 아래 화면이 눌리지 않는지 봅니다.

| 붙이는 것 | 뜻 |
| --- | --- |
| `-Pgarden.ios.play=all` | 정원이 권하는 판을 끝까지 풉니다. 자연수 나무의 본판 151판, 20분쯤 걸립니다. 숫자를 주면 그만큼만 풉니다 |
| `-Pgarden.ios.language=en` | 그 언어로 시작합니다 |

도는 동안의 진행은 `iosApp/build/shots/progress.txt` 에 쌓입니다. 도전 판, 자연수+ 표, 대수 나무와 논리 나무의 판은 화면으로 풀지 않습니다. 그 판들은 `:engine:ios` 의 테스트가 화면 없이 모두 풉니다.

테스트 실행 파일은 앱이 아니어서 `UIApplication` 이 없습니다. iOS 전용 코드에서 `UIApplication.sharedApplication` 을 쓸 때는 없을 수 있다고 보고 씁니다(`ReviewPrompt.ios.kt`).

## 스토어에 올리기

실기기용 출시 묶음을 만들고, 배포 인증서로 서명해 `.ipa` 로 묶은 뒤 Transporter 로 올립니다. Xcode 프로젝트는 쓰지 않습니다.

```sh
SLICE=ios sh native/ios/build-garden.sh             # Lean 쪽을 고친 뒤. 실기기용 libgardenserver.a
./gradlew :iosApp:deviceApp                         # iosApp/build/device/EquationGarden.app (서명 전)
sh iosApp/package-ipa.sh ~/Downloads/<프로파일>.mobileprovision   # iosApp/build/device/EquationGarden.ipa
```

준비물은 한 번만 만듭니다(Apple Developer Program 에 가입한 계정).

1. 배포 인증서: Xcode → Settings → Accounts → 계정 고르기 → Manage Certificates → `+` → Apple Distribution. 키체인에 들어갑니다.
2. 프로비저닝 프로파일: developer.apple.com → Certificates, Identifiers & Profiles → Profiles → `+` → App Store Connect → App ID `org.comseung.mylean` → 위의 인증서 → 이름을 정하고 내려받기.
   서명할 때 "unable to build chain to self-signed root" 와 `errSecInternalComponent` 가 나오면 Apple 의 중간 인증서가 없는 것입니다.
   `https://www.apple.com/certificateauthority/AppleWWDRCAG3.cer` 를 받아 `security add-certificates -k ~/Library/Keychains/login.keychain-db AppleWWDRCAG3.cer` 로 넣습니다.
3. Transporter: Mac App Store 에서 받아 Apple 계정으로 로그인. `.ipa` 를 끌어다 놓고 전송.

버전은 안드로이드의 `versionName` 을 그대로 씁니다(`app/build.gradle.kts`). 빌드 번호는 `iosApp/build.gradle.kts` 의 `appVersionCode` 이고, 다시 올릴 때마다 1 씩 올립니다.
묶음에는 개인정보 선언(`PrivacyInfo.xcprivacy`)이 들어갑니다. 네트워크를 쓰거나 데이터를 모으게 되면 함께 고칩니다.

스토어 화면 그림은 `store/ios/<언어>/` 에 있습니다(1320x2868, 6.9인치). 다시 찍으려면 언어마다 이렇게 돌리고 `iosApp/build/shots` 에서 옮깁니다.

```sh
./gradlew :iosApp:iosSimulatorArm64Test --tests '*storeScreenshots*' -Pgarden.ios.store=1 -Pgarden.ios.language=ko
```

서명해 `.ipa` 로 묶는 데까지 해 보았습니다(2026-12-23). 전송과 실기기 실행은 아직 해 보지 못했습니다.

## 아직 안 된 것

- 실기기에서 돌려 보지 못했습니다(기기와 개발자 계정이 없습니다).
- 앱 아이콘은 스토어용 512 그림을 키운 것입니다. 스토어에 낼 때 1024 로 새로 그려야 합니다. 실행 화면은 빈 화면입니다.
- 화면은 세로로만 둡니다. iPad 는 아이폰 화면이 늘어난 채로 돕니다.
- Lean 서버가 답하지 않을 때(시간 한도를 넘긴 수) 안드로이드는 서버를 죽이고 다시 띄우지만 iOS 는 그럴 수 없습니다. 그때는 화면 전체를 덮는 "앱을 다시 열어 주세요" 안내가 뜹니다(`iosApp/src/iosMain/kotlin/EngineStuck.kt`, `docs/IOS-PORT-PLAN.md` 의 "3단계에서 한 것"). 멈춘 스레드를 버려두고 새 스레드에서 서버를 다시 띄우는 방법은 해 보지 않았습니다.
- 안내의 번역 아홉 언어는 원어민이 보지 않았습니다.
