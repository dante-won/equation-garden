# 등식 정원 iOS 포팅 계획 (초안)

2026-12-22 · 초안. 1단계(Lean iOS 실험)는 시뮬레이터에서 통과했습니다. 결과는 [iOS 에서 Lean 돌리기 실험](IOS-LEAN-SPIKE.md)에 있습니다.

기준은 안드로이드 저장소 `dante-won/MyLean` 의 `master`(버전 1.25, #142)입니다. 목표는 지금 안드로이드에 있는 기능을 그대로 iOS 에 싣고, 앞으로의 수정이 두 플랫폼에 함께 들어가게 하는 것입니다.

## 1. 한 줄 요약

- 코드는 새로 쓰지 않고 나눠 씁니다. Kotlin Multiplatform(KMP, Kotlin 코드를 iOS 용으로도 컴파일하는 방식)으로 게임 규칙과 엔진 계층을 공유하고, 화면은 Compose Multiplatform(같은 Compose 화면을 iOS 에서 그리는 방식)으로 공유합니다.
- 가장 큰 불확실성은 화면이 아니라 Lean 입니다. 안드로이드는 Lean 서버를 별도 프로세스로 띄우는데 iOS 는 그럴 수 없습니다. 그래서 첫 단계는 "iOS 앱 안에서 Lean 서버가 돌고 녹화본을 모두 통과하는가"만 확인하는 실험입니다.
- 이 실험이 통과하기 전에는 화면 작업을 시작하지 않습니다.

## 2. 지금 코드에서 본 것

| 부분 | 크기 | iOS 에서 |
| --- | --- | --- |
| `core:model`, `core:game`, `engine:api`, `engine:fake` | 본문 약 10,200줄, 테스트 약 7,500줄 | 순수 Kotlin 입니다. JVM 전용 호출은 `Locale`, `String.format`, `.properties` 읽기, `synchronized`, `System.nanoTime` 정도라 그대로 공유할 수 있습니다 |
| `app` 의 화면 | 약 13,200줄 | import 의 대부분이 Compose(ui, foundation, runtime, material3, animation)입니다. 안드로이드 전용은 음악, 리뷰 창, 언어 설정, Activity 정도입니다 |
| `core:data` | 357줄 | Room 입니다. Room 2.8 은 KMP 를 지원하므로 저장 틀(버전 3)을 그대로 가져갈 수 있습니다 |
| `engine:native`, `engine:process` | 약 880줄 | 안드로이드와 PC 전용입니다. iOS 용은 새로 만듭니다 |
| `lean-exp2/garden`, `protocol/`, `content/` | Lean 약 12,500줄 | 플랫폼과 무관합니다. `.olean` 데이터 묶음(`gardendata.zip`)은 Lean 버전만 같으면 그대로 씁니다 |
| 문구 | `strings.xml` 426줄, 열 언어 | Compose Multiplatform 의 자원이 같은 형식을 받습니다 |
| 소리 | `.ogg` 20개 | iOS 기본 재생기는 Ogg 를 재생하지 못하므로 변환이 필요합니다 |

Swift 와 SwiftUI 로 새로 쓰는 길은 권하지 않습니다. 화면과 규칙을 합쳐 약 23,000줄과 테스트를 두 벌로 유지해야 하고, 판을 고칠 때마다 두 번 고쳐야 해서 "같이 수정"이라는 목표와 맞지 않습니다.

## 3. 가장 큰 위험: iOS 에서 Lean 돌리기

안드로이드는 이렇게 돕니다. `garden-server` 실행 파일(`libgarden.so`, 약 173 MB)을 `:lean` 프로세스의 서비스가 자식 프로세스로 띄우고, 표준 입출력으로 JSON 을 한 줄씩 주고받습니다. 답이 늦으면 프로세스를 죽이고 다시 띄웁니다(`RecoveringProofEngine`).

iOS 에서 달라지는 것은 네 가지입니다.

1. **프로세스를 띄울 수 없습니다.** 서버를 정적 라이브러리로 앱에 링크하고 전용 스레드에서 돌려야 합니다. 표준 입출력 대신 쓸 통로가 필요합니다. 후보는 요청 한 줄을 받아 답 한 줄을 돌려주는 함수를 Lean 에서 내보내는 것(`@[export]`)과 파이프 한 쌍을 쓰는 것입니다. 앞쪽이 깔끔하지만 `Server.lean` 의 입출력 고리를 함수 하나로 감싸는 수정이 필요합니다. JSON 약속(`PROTOCOL.md`)은 바꾸지 않습니다.
2. **죽이고 다시 띄울 수 없습니다.** 서버 안의 한도(하트비트, 벽시계 3초, 취소 토큰)로 멈추지 않는 수가 있으면 앱 전체가 멈추고, Lean 이 죽으면 앱이 죽습니다. 안드로이드에서 프로세스를 죽여 넘기던 경우가 실제로 얼마나 되는지, iOS 에서 서버 안의 한도만으로 충분한지 재야 합니다.
3. **런타임을 iOS 용으로 새로 빌드해야 합니다.** 안드로이드는 conda-forge 의 리눅스 arm64 용 `libLean.a`, `libStd.a`, `libInit.a` 를 가져다 썼는데, iOS 에는 가져다 쓸 묶음이 없습니다. Lean 4.33.0 을 Mac 에서 빌드해 나온 C 파일을 iOS 용으로 다시 컴파일하는 길을 먼저 시도합니다. GMP, libuv, OpenSSL 도 iOS 용 정적 라이브러리가 필요합니다(`.olean` 헤더가 GMP 를 요구하는 것은 안드로이드와 같습니다). 시뮬레이터용도 따로 빌드합니다.
4. **심볼을 이름으로 찾습니다.** 서버는 컴파일된 파서와 매크로를 실행 중에 심볼 이름으로 찾습니다(`supportInterpreter`). iOS 에서 정적으로 링크한 앱에서도 이 조회가 되는지, 출시 빌드의 심볼 제거를 거친 뒤에도 되는지 확인해야 합니다.

메모리는 걱정이 덜합니다. 안드로이드에서 Lean 프로세스가 130 MB 안팎이었고 iOS 에서는 이것이 앱 메모리에 더해집니다.

### 실험이 통과했다고 보는 기준

- 시뮬레이터와 실기기에서 `protocol/golden` 과 `protocol/recordings/stages` 의 녹화를 모두 다시 보내 문제 0건(안드로이드의 `NativeEngineDeviceTest` 와 같은 검사).
- 시작 시간, 한 수의 가운데값과 최댓값, 메모리를 안드로이드 측정값(`lean-exp2/HANDOFF.md`)과 나란히 적습니다.
- 한도를 넘는 수(귀납법을 거듭 거는 경우 등)에서 서버가 스스로 끊고 다음 요청을 받습니다.
- 출시 설정으로 빌드한 앱에서도 위가 같습니다. 앱 크기를 잽니다.

통과하지 못하면 화면을 옮기기 전에 멈추고 대안(서버 안의 한도 강화, 다른 통로)을 다시 정합니다.

## 4. 단계

| 단계 | 하는 일 | 끝났다고 보는 기준 |
| --- | --- | --- |
| 0 | 5절의 "정할 것"을 정합니다 | 공유 방식과 저장소 구성이 정해짐 |
| 1 (시뮬레이터 통과, 실기기 남음) | Lean iOS 실험. 런타임과 의존 라이브러리 빌드, 서버를 라이브러리로 링크, 빈 화면의 실험 앱에서 녹화 재생 | 3절의 기준 |
| 2 (끝남, 2026-12-22) | 순수 모듈 넷을 KMP 로 바꿉니다(JVM, 안드로이드, iOS 대상). JVM 전용 호출을 공통 코드로 바꿉니다 | 안드로이드 앱과 기존 JVM 테스트가 그대로 통과하고, iOS 대상으로 컴파일됨 |
| 3 (시뮬레이터에서 끝남, 2026-12-22) | iOS 용 엔진을 만듭니다. `EngineConnector` 의 iOS 구현이 1단계의 서버와 말합니다 | iOS 에서 `ProofSession` 으로 스테이지 녹화를 끝까지 풂 |
| 4 (시뮬레이터에서 끝남, 2026-12-22) | 저장과 자원을 옮깁니다. Room KMP, `worlds.json` 과 번역 읽기, 문구 열 언어, 그림 | iOS 에서 진행 기록이 저장되고 다시 열림 |
| 5 (iOS 쪽 끝남, 2026-12-22. 방식이 달라짐: 아래) | 화면을 공통 코드로 옮깁니다. 정원 지도, 증명 화면, 인벤토리, 온실, 설정 순서 | 안드로이드 화면이 전과 같고(계측 테스트 통과), iOS 에서 첫 월드를 끝까지 플레이 |
| 6 (대부분 끝남. 남은 것은 아래) | iOS 전용 부분. 소리(변환과 재생), 리뷰 창, 언어 고르기, 키보드와 안전 영역, 뒤로 가기 제스처 | 안드로이드의 기능 목록과 하나씩 견줘 빠진 것이 없음 |
| 7 | 검증. 모든 판의 녹화 재생, 열 언어 화면 캡처, 실기기 플레이 | 확인 기록을 `docs/` 에 남김 |
| 8 | 출시 준비. 번들 ID, 서명, TestFlight, 스토어 문구(`store/listing` 재사용)와 캡처, 개인정보 표시, 암호화 수출 신고(OpenSSL 을 링크할 경우) | TestFlight 로 배포 |

2단계는 1단계와 겹치지 않으므로 함께 진행할 수 있습니다. 다만 1단계가 실패하면 2단계의 결과는 안드로이드의 구조 정리로만 남습니다.

5단계의 위험은 글자 입력(온실의 식 편집기, 명령 줄, 카드 찾기)과 끌기 제스처(조립 칸)입니다. iOS 에서 Compose 의 입력과 제스처가 안드로이드와 다르게 느껴질 수 있어서 이 둘을 먼저 옮겨 봅니다.

### 2단계에서 한 것

`core:model`, `engine:api`, `engine:fake`, `core:game` 을 KMP 모듈로 바꿨습니다(대상: JVM, iOS 실기기, iOS 시뮬레이터). `engine:process` 는 JVM 그대로입니다.

- 파일을 옮기지 않았습니다. `src/main/kotlin` 을 공통 코드로, `src/test/kotlin` 을 JVM 테스트로 지정했습니다. `MyLean` 의 수정을 합칠 때 자리가 같아야 충돌이 적기 때문입니다. 옮긴 파일은 `GameText.kt` 하나입니다(`src/jvmMain` 으로).
- 플랫폼마다 다른 코드는 `src/jvmMain`, `src/iosMain` 에 두었습니다: 문장 읽기(`GameText`. iOS 는 빌드할 때 `game*.properties` 에서 만든 표를 씁니다), `IOException`, 녹화본 읽기, 지금 시각, `synchronized`.
- 고친 기존 줄은 열 줄 남짓입니다(`java.lang.Long.toUnsignedString`, `String(chars)`, `Math.round`, `System.nanoTime`, `System::currentTimeMillis`, import 몇 줄).
- 테스트 이름은 그대로 둡니다. `./gradlew :core:model:test` 는 `jvmTest` 를 부릅니다.

확인한 것: 바꾸기 전과 후의 JVM 테스트 수가 같고 모두 통과했습니다(`core:model` 96, `core:game` 193, `engine:api` 20, `engine:fake` 9, `engine:process` 13. 진짜 Lean 서버로 도는 테스트 포함). `:app:assembleDebug` 와 `:app:assembleDebugAndroidTest` 가 됩니다. 네 모듈이 iOS 실기기용과 시뮬레이터용으로 컴파일되고, `:core:model:iosSimulatorArm64Test`(문장 읽기와 서식, 메모리 저장소) 4개가 시뮬레이터에서 통과했습니다. 안드로이드의 계측 테스트와 화면 확인은 하지 않았습니다(Windows PC 의 에뮬레이터에서 합니다).

### 3단계에서 한 것

iOS 앱이 쓰는 엔진을 만들었습니다(`:engine:ios`. 안드로이드의 `:engine:native` 와 같은 자리입니다).

- **서버의 진입점** `lean-exp2/garden/Embedded.lean`. 표준 입출력 대신 앱이 만든 이름 있는 파이프로 말합니다. 앱이 연결을 닫으면 서버는 환경을 다시 읽고 상태 번호를 0부터 다시 세며 다음 연결을 받습니다. 프로세스를 새로 띄운 것과 같은 "방금 뜬 서버"가 되므로, 끊기면 다시 이어 같은 수를 다시 두는 `RecoveringProofEngine` 을 그대로 씁니다. 이를 위해 `Server.run` 의 몸통을 입출력을 받는 `Server.runOn` 으로 나눴습니다(JSON 약속과 `garden-server` 는 그대로입니다).
- **연결하는 쪽** `IosLeanConnector`. Lean 스레드를 한 번 띄우고(스택 8 MB) 파이프로 줄을 주고받습니다. 시간 한도는 안드로이드와 같습니다(`EngineTimeouts`).
- **링크** `native/ios/build-garden.sh` 가 서버와 런타임을 `libgardenserver.a` 하나로 묶습니다.

안드로이드와 다른 점 하나가 남습니다. 답이 오지 않는 서버를 죽일 수 없습니다. 그때 `IosLeanConnector` 는 `EngineTimeoutException` 을 던지고 `stuck` 이 되어 그 뒤의 연결을 모두 거절합니다. 그때 앱은 화면 전체를 덮는 "앱을 다시 열어 주세요" 안내를 띄웁니다(`IosLeanEngine.stuck` 을 `iosApp` 의 `EngineStuckGuard` 가 봅니다. 문구는 `engine_stuck_title`, `engine_stuck_body`, 열 언어). 풀던 수는 저장되어 있으므로 다시 열면 이어 할 수 있습니다.

확인한 것(iPhone 시뮬레이터, `./gradlew :engine:ios:iosSimulatorArm64Test`):

| 검사 | 결과 |
| --- | --- |
| 녹화를 `IosLeanConnector` 로 다시 보내 한 글자까지 견줌(`-Pgarden.ios.stages=all`. 세션마다 새로 연결) | 세션 535개, 주고받기 10,876번, 문제 0건(113초) |
| `ProofSession` 이 `RecoveringProofEngine` 과 진짜 Lean 으로 모든 판을 모범 풀이대로 끝냄 | 518판, 2,821수, 모두 별 하나로 끝남(18초) |
| 다시 연결하면 상태 번호가 0부터 | 통과 |
| 바꾼 뒤의 JVM 테스트(진짜 서버 포함)와 `record_golden.py --check`(golden) | 수가 전과 같고 모두 통과, problems: 0 |
| `:app:assembleDebug`, `:app:assembleDebugAndroidTest` | 됨 |

이 단계에서 찾은 것: iOS(Kotlin/Native)의 정규식 엔진은 `\p{N}` 을 모릅니다. 공통 코드의 다섯 파일에서 뜻이 같은 `\p{Nd}\p{Nl}\p{No}` 로 바꿨고, 정규식을 든 객체를 iOS 에서 건드려 보는 테스트를 두었습니다(`core/game/src/iosTest`). `MyLean` 에서 새 정규식이 들어오면 이 테스트가 잡습니다.

실기기에서는 확인하지 못했습니다. 파이프(`mkfifo`)를 앱의 임시 폴더에 만드는 것이 실기기의 샌드박스에서도 되는지는 실기기에서 봐야 합니다.

### 4단계에서 한 것

`:core:data` 를 KMP 모듈(안드로이드, iOS)로 바꿨습니다.

- `GardenDatabase`(Room)와 `RoomProgressStore` 는 공통 코드입니다. 데이터베이스 파일을 여는 함수만 플랫폼마다 있습니다. iOS 는 앱에 같이 넣은 SQLite 를 쓰고 파일은 Application Support 아래의 `garden.db` 입니다. 안드로이드는 전과 같이 폰의 SQLite 입니다.
- 저장 틀은 그대로입니다. Room 이 만드는 identityHash 가 바꾸기 전과 같고(`57215425…`), `schemas/3.json` 에 변화가 없습니다.
- `worlds.json` 과 번역을 읽는 `WorldsRepository` 는 플랫폼마다 있습니다(안드로이드는 에셋, iOS 는 앱 묶음의 폴더). 에셋을 넣는 설정은 `:core:data` 에서 `:app` 으로 옮겼고, APK 에 같은 파일이 들어가는 것을 확인했습니다.
- 시뮬레이터 테스트 4개(`:core:data:iosSimulatorArm64Test`): 풀던 수 저장, 기록 합치기, 파일을 닫았다 다시 열기, `worlds.json` 과 번역 읽기.

### 5단계에서 한 것: 화면을 옮기지 않고 같이 컴파일합니다

계획은 화면 코드를 공통 폴더로 옮기는 것이었는데, 옮기지 않는 방식으로 바꿨습니다. iOS 앱 모듈 `:iosApp` 이 안드로이드 앱의 화면 코드(`app/src/main/java`, `core/ui/src/main/java`)를 그 자리에서 iOS 용으로도 컴파일합니다. 방식과 지킬 것은 `iosApp/README.md` 에 있습니다.

이렇게 한 까닭:

- 안드로이드 앱의 빌드가 전혀 바뀌지 않습니다. 화면 코드는 안드로이드에서 전과 같은 컴파일러와 라이브러리로 빌드됩니다.
- `MyLean` 에서 화면 코드가 계속 바뀌는 동안에도 `git merge` 가 거의 부딪치지 않습니다. 파일의 자리와 내용이 그대로이기 때문입니다.
- 화면 코드 51개 파일(13,000여 줄) 가운데 고친 것은 셋뿐입니다. 플랫폼마다 다른 부분을 파일로 떼어 냈습니다: `audio/GardenAudio.kt` 에서 곡 목록을 `GardenTracks.kt` 로, `ui/garden/GardenRoute.kt` 와 `GardenMotion.kt` 에서 기기에 묻는 함수 셋을 `GardenSystem.kt` 로.

안드로이드 전용 이름(`R`, `stringResource`, `Context`, `BackHandler` 같은 것)은 `:iosApp` 에 같은 이름의 대역을 두어 받았습니다.

**2026-12-23 에 이 방식을 걷어 내고 진짜 공통 코드로 정리했습니다**(아래 "화면을 공용 모듈로 옮긴 것"). 위의 글은 그 전의 기록입니다.

확인한 것(iPhone 16 시뮬레이터, iOS 18):

| 검사 | 결과 |
| --- | --- |
| 앱을 시뮬레이터에 깔아 띄움(`simctl install`, `launch`) | 정원 화면과 게임 소개 창이 뜸 |
| `AppWalkTest`(`:iosApp:iosSimulatorArm64Test`): 앱의 화면과 진짜 Lean 으로 처음부터 눌러 봄 | 통과. 입문 5판을 카드로, 씨앗 5판을 입력줄로 풀고, 지도와 탭, 열 언어의 정원과 설정, 열 언어의 "앱을 다시 열어 주세요" 안내를 봄. `-Pgarden.ios.play=all` 로는 정원이 권하는 151판(자연수 나무의 본판 전부, 844수)을 화면으로 풀어 문제 0(21분) |
| 안드로이드 앱 빌드(`:app:assembleDebug`, `:app:assembleDebugAndroidTest`)와 JVM 테스트 | 통과, 테스트 수 그대로 |


### 화면을 공용 모듈로 옮긴 것(2026-12-23)

5단계의 "옮기지 않고 같이 컴파일" 방식은 `MyLean` 의 수정을 그대로 합치기 좋았지만 약점이 있었습니다. 화면 코드에 안드로이드 전용 API 를 새로 쓰면 iOS 만 깨지는데, iOS 컴파일은 Mac 에서만 되어 Windows 에서는 드러나지 않았습니다. 그래서 표준 KMP 배치로 정리했습니다.

- 새 모듈 `:shared`(안드로이드, iOS). `app/src/main/java` 의 화면 코드와 `core/ui` 를 `shared/src/commonMain/kotlin` 으로 옮겼습니다. 패키지 이름은 그대로입니다. `:core:ui` 모듈은 없어졌습니다.
- 공통 코드에 플랫폼 전용 API 를 쓰면 이제 어느 PC 에서든 컴파일이 멈춥니다. iOS 쪽 구현까지도 Windows 에서 컴파일해 볼 수 있습니다(`./gradlew :shared:compileKotlinIosSimulatorArm64`). `:shared` 가 Mac 에서만 컴파일되는 `:engine:ios`(cinterop)에 기대지 않게 하고, 엔진 만드는 법은 `:iosApp` 이 켜질 때 넣게 했기 때문입니다(`installIosEngine`).
- 문구와 그림은 Compose Multiplatform 리소스(`shared/src/commonMain/composeResources`)로 옮겼습니다. `R.string.이름` 대신 `Res.string.이름` 으로 읽습니다. 안드로이드 리소스에서 iOS 용 표를 만들던 작업(`generateIosResources`)은 없앴습니다.
- 플랫폼마다 다른 것은 `expect`/`actual` 입니다: `platform/Platform.kt`(`PlatformContext`, 콘텐츠와 데이터베이스 열기, 엔진 만들기, 뒤로 동작, 키보드), `audio/GardenAudio`, `AppLanguage`, `review/ReviewPrompt`, `ui/garden/GardenSystem`, `ui/dev/DevScreens`.
- `:iosApp` 의 `android.*`, `androidx.*` 대역은 모두 지웠습니다. `:iosApp` 에는 시작점(`Main.kt`), Lean 이 멈췄을 때의 안내(`EngineStuck.kt`), `AppWalkTest`, 앱 묶음을 만드는 작업만 남았습니다.
- 화면 문구 파일은 앱 묶음의 `compose-resources` 폴더에 들어갑니다. `iosApp/build.gradle.kts` 가 `:shared` 의 리소스를 앱 묶음과 테스트 실행 파일 옆에 넣습니다.
- 소리 파일은 `shared/src/androidMain/res/raw` 로 옮겼습니다. 곡은 번호(`R.raw`)가 아니라 파일 이름으로 가리킵니다. iOS 는 전처럼 빌드할 때 `.m4a` 로 바꿔 앱 묶음에 넣습니다.

안드로이드에서 달라진 것:

- 화면 문구의 언어는 안드로이드의 리소스가 아니라 프로세스의 기본 언어(`LocaleList.getDefault()`)를 보고 골라집니다. `MainActivity.onCreate` 가 Activity 의 언어를 기본 언어로 맞춥니다(`AppLanguage.settle`). 중국어 번체 기기가 전처럼 영어로 나오게 하는 일도 여기서 합니다.
- 인도네시아어는 안드로이드 14 까지 언어 코드가 `in` 이라, 빌드할 때 `values-id` 를 `values-in` 으로도 넣습니다(`shared/build.gradle.kts` 의 `gardenResources`).
- 대화상자의 확인, 취소 단추는 시스템의 문구(`android.R.string.ok`) 대신 앱의 문구(`common_ok`, `common_cancel`)입니다.
- 런처에 보이는 앱 이름(`app_name`)과 아이콘 그림(`ic_launcher_foreground.xml`)은 안드로이드 리소스여야 해서 `app` 에도 한 벌 있습니다.

`MyLean` 의 수정을 가져올 때: 화면 코드의 자리가 바뀌었지만 내용은 거의 같아서 `git merge upstream/master` 가 파일 이동을 따라옵니다. `strings.xml` 은 형식이 달라져(따옴표 표기) 따라오지 못하므로, `MyLean` 에서 문구가 바뀌면 `shared/src/commonMain/composeResources` 에 손으로 옮깁니다.

### 6단계에서 한 것과 남은 것

한 것: 소리(`.ogg` 를 빌드할 때 `.m4a` 로 바꿔 넣고 `AVAudioPlayer` 로 틉니다. 무엇을 틀지 정하는 규칙은 안드로이드와 같습니다), 리뷰 창(`SKStoreReviewController`), 앱 언어 고르기, "뒤로" 제스처, 동작 줄이기 설정, 상태 표시줄 글자색.

남은 것:

- 소리가 실제로 나는지는 귀로 확인하지 못했습니다(시뮬레이터 테스트는 소리를 듣지 못합니다). 파일이 열리고 재생 함수가 불리는 데까지만 확인했습니다.
- 키보드가 올라올 때의 화면 배치와 안전 영역(노치, 홈 막대)은 사람이 시뮬레이터에서 눌러 봐야 합니다. 자동 테스트의 화면에는 키보드와 안전 영역이 없습니다.
- 스토어용 1024 아이콘, 실행 화면, 가로 화면, iPad 배치.

## 5. 정한 것과 정할 것

정한 것(2026-12-22):

- **빌드하는 곳.** Mac 이 있습니다. iOS 빌드와 확인은 Mac 에서 합니다.
- **지원 범위.** 넓게 잡습니다. 아이폰을 먼저 맞추고 iPad 는 같은 화면이 늘어난 채로 돌게 둡니다. 최소 iOS 버전은 최근 네 버전 정도를 덮는 선에서 1단계 실험 때 정합니다. 언어는 열 언어 모두입니다.
- **출시 계정.** 아직 없습니다. 개발이 끝난 뒤 만듭니다. 그때까지 실기기 확인은 무료 서명으로 합니다.
- **공유 방식.** 규칙과 화면을 모두 공유합니다(KMP 와 Compose Multiplatform).

**저장소.** 새 저장소 `MyLean-KMP`(이 저장소)에서 전환하고, 다 되면 이쪽으로 옮깁니다. 2026-12-22 에 `MyLean` 의 `master` 77f0e9b9 를 기록째 복사해 만들었습니다. `MyLean` 의 수정은 `git fetch upstream && git merge upstream/master` 로 가져옵니다.

- `MyLean-KMP` 는 빈 프로젝트가 아니라 `MyLean` 을 기록째 복사해 시작합니다. 그래야 전환하는 동안 `MyLean` 에 쌓이는 수정을 `git merge` 로 가져올 수 있습니다.
- 전환이 끝날 때까지 안드로이드 출시는 `MyLean` 에서 그대로 합니다. `MyLean` 은 건드리지 않습니다.
- `MyLean` 은 두 주에 커밋 78개가 쌓일 만큼 빨리 바뀝니다(그중 `app/src` 가 가장 많이 바뀌는 코드입니다). 그래서 충돌이 적은 것부터 옮기고(Lean, 프로토콜, 문서는 자리가 그대로라 충돌이 없습니다), 화면을 공통 코드로 옮기는 일은 맨 뒤에 짧게 몰아서 합니다.
- 옮겨 가는 기준: `MyLean-KMP` 의 안드로이드 빌드가 기존 JVM 테스트, 계측 테스트, 녹화 검사, 덮어 깔기 검사(`upgrade-check.sh`)를 모두 통과합니다. 패키지 이름, 서명 열쇠, 저장 틀이 같아야 Play 의 기존 사용자가 진행 기록을 잃지 않고 업데이트를 받습니다.
- 옮겨 간 뒤에는 `MyLean` 을 보관 상태로 두고 모든 작업을 `MyLean-KMP` 에서 합니다.
- **2026-12-23 에 옮겼습니다.** 위 기준(JVM 테스트, 계측 테스트, 녹화 검사, 덮어 깔기)을 통과했고 `MyLean` 을 보관 상태로 바꿨습니다. 이 절에서 `MyLean` 의 수정을 가져온다고 적은 것은 옮기기 전의 이야기입니다. `MyLean-KMP` 에서 Play 에 처음 올리기 전에 할 것: 출시 열쇠로 서명한 빌드를 스토어판 위에 덮어 깔기, 월드를 화면에서 끝까지 푸는 검사, `tools/play` 스크립트 돌려 보기.

## 6. 같이 수정하는 방법(포팅 뒤)

- 판과 콘텐츠: 지금처럼 Lean 을 고치고 `export-content` 를 돌립니다. `worlds.json` 과 `gardendata.zip` 은 두 플랫폼이 같은 것을 씁니다. `contentVersion` 검사도 같습니다.
- 규칙과 화면: 공통 코드를 고치면 두 플랫폼에 함께 들어갑니다. 화면 코드와 문구는 `:shared` 의 `commonMain` 에 있습니다(`iosApp/README.md`). 플랫폼 전용 코드(엔진 연결, 소리, 리뷰 창)만 `src/androidMain`, `src/iosMain` 에서 따로 고칩니다.
- Lean 버전을 올릴 때: 안드로이드 런타임과 iOS 런타임을 함께 다시 빌드합니다.
- 출시: 버전을 올리는 절차에 iOS 빌드와 TestFlight 올리기를 더합니다.
