# 등식 정원 (MyLean)

Lean 4 증명을 카드 게임처럼 푸는 안드로이드 앱이다. 폰 안에 상주하는 Lean 서버가 모든 판정을 하고, 앱(Kotlin, Compose)은 서버가 준 것을 그린다.

## 꼭 지킬 것

- 이 저장소는 `dante-won/equation-garden` 이고 공개 저장소다(코드와 판은 Apache 2.0, 빼는 것은 `NOTICE`). 2026-12-28 에 비공개 저장소 `MyLean-KMP` 의 내용을 기록 없이 옮겨 만들었고, 버전 1.26 을 낸 뒤부터 안드로이드와 iOS 의 모든 작업과 출시를 여기서 한다.
- `MyLean-KMP` 와 그 전의 `MyLean` 은 보관 상태다. 거기에는 커밋하지 않고, 가져올 수정도 없다. 원격은 `origin` 하나면 된다.
- 공개 저장소이므로 키, 서명 파일, `local.properties`, 개인 이메일, 내 컴퓨터의 경로와 사용자 이름은 파일에도 커밋 글에도 PR 글에도 넣지 않는다. 문서에는 남이 열 수 없는 링크(claude.ai 문서 같은 것)를 넣지 않는다. 커밋 작성자 이메일은 GitHub 의 noreply 주소를 쓴다. 푸시와 PR 마다 비밀 검사(`.github/workflows/secrets.yml`)가 돈다.
- 확인 기록과 캡처는 저장소에 넣지 않는다. 남길 것은 PR 글에 적는다.
- 바깥 사람의 기여는 `CONTRIBUTING.md` 를 따른다.
- 푸시해도 된다. `origin` 의 `master` 로 바로 올려도 된다.
- iOS 빌드와 확인은 Mac 에서 한다(`native/ios/README.md`).
- 안드로이드의 빌드와 화면 확인은 Windows PC 에서 끝까지 한다(WSL 에서 빌드, Android 에뮬레이터에서 확인). 맥, Codex, 실기기를 거치는 예전 절차는 쓰지 않는다.
- 스테이지 id 는 바꾸지 않는다. 콘텐츠 규칙은 `docs/CONTENT.md` 에 있다.
- 스테이지를 고치면 `lake exe export-content` 를 다시 돌려 `export/worlds.json`, `export/REPORT.md` 를 함께 커밋한다.

## 저장소 구조

| 곳 | 내용 |
| --- | --- |
| `app/` | 안드로이드 앱 모듈. `MainActivity` 와 런처 아이콘, 계측 테스트(`src/androidTest`)가 있다. 화면은 `shared/` 의 것을 띄운다 |
| `shared/` | 두 플랫폼이 함께 쓰는 화면(KMP 모듈: 안드로이드, iOS). `src/commonMain/kotlin` 이 화면 코드와 테마, `src/commonMain/composeResources` 가 화면 문구와 그림, `src/androidMain` 과 `src/iosMain` 이 플랫폼마다 다른 것(소리, 앱 언어, 리뷰 창, 엔진 만들기)의 actual |
| `iosApp/` | iOS 앱 모듈. 앱의 시작점과 앱을 눌러 보는 테스트, 앱 묶음을 만드는 작업이 있다. 화면은 `shared/` 의 것을 띄운다(`iosApp/README.md`) |
| `core/` (`model`, `game`, `data`) | 모델과 게임 규칙, 저장. `model` 과 `game` 은 KMP 모듈이다(JVM, iOS): `src/main/kotlin` 이 공통 코드, `src/test/kotlin` 이 JVM 테스트, 플랫폼마다 다른 코드만 `src/jvmMain`, `src/iosMain`. `data` 도 KMP 모듈이다(안드로이드, iOS): `src/main/java` 가 공통 코드, 플랫폼마다 다른 코드는 `src/androidMain`, `src/iosMain` |
| `engine/` (`api`, `fake`, `process`, `native`, `ios`) | Lean 서버와 말하는 엔진 계층. `native` 가 안드로이드 폰에 싣는 쪽, `ios` 가 iOS 앱에 싣는 쪽(`Embedded.lean` 의 서버를 앱 안 스레드에서 돌린다). `api` 와 `fake` 는 KMP 모듈이다 |
| `lean-exp2/garden/` | Lean 패키지. 월드와 스테이지(`Garden/World/*.lean`), 게임 서버, 내보내기. Lean 4.33.0 고정, Mathlib 없음 |
| `protocol/` | Kotlin 과 Lean 사이의 JSON 약속(`PROTOCOL.md`, `WORLDS.md`), golden 파일과 녹화 |
| `native/` | Lean 런타임을 안드로이드용으로 빌드하는 방법(`BUILD.md`)과 패치. `native/ios/` 는 iOS 용 |
| `tools/windows/` | Windows PC 에서 빌드하고 에뮬레이터로 확인할 때 쓰는 스크립트 |
| `tools/play/` | Google Play 에 명령줄로 올리는 스크립트(`docs/WINDOWS-VERIFY.md` 의 "Play 에 올리기") |
| `store/` | 스토어 등록 자료. `listing/` 은 언어별 문구, `ads/` 는 Google Ads 용 이미지, `raw/` 는 캡처와 영상의 원본(`raw/README.md` 에 찍는 방법) |
| `docs/` | 설계 문서 |

## 먼저 읽을 문서

| 문서 | 내용 |
| --- | --- |
| `iosApp/README.md` | 두 플랫폼이 화면 코드(`shared/`)를 같이 쓰는 방식, 화면 코드를 고칠 때 지킬 것, 시뮬레이터에서 빌드하고 확인하는 법 |
| `docs/IOS-PORT-PLAN.md` | iOS 포팅 계획. 단계, 정한 것, 저장소를 옮겨 가는 기준 |
| `docs/IOS-LEAN-SPIKE.md` | iOS 에서 Lean 돌리기 실험(포팅 1단계)의 결과와 남은 것 |
| `docs/ROADMAP.md` | 개발 로드맵. 지금 위치, 앞으로 낼 버전과 월드, 두 번째 큰 확장, 나중에 할 것 |
| `docs/ROADMAP-HISTORY.md` | 로드맵에서 옮긴 지나온 기록. 13단계, 첫 출시까지의 계획, 1.2~1.4, Mathlib 실험 |
| `docs/WORLD-STAGE-DESIGN.md` | 첫 출시 월드의 스테이지 설계. 검증 파일은 `docs/world-stage-design/` |
| `docs/USE-INPUT-DESIGN.md` | `use` 의 값 입력 방식 설계 |
| `docs/HAVE-DESIGN.md` | `have` 와 "또는" 가정 가르기(`cases h`)의 입력 방식 설계. 1.5 의 순서, 뺄셈 월드에서 계획과 달라진 것 |
| `docs/AND-DESIGN.md` | "그리고" 만들고 가르기(`cases h`, `constructor`)의 입력 방식과 논리 나무 설계. 만든 월드 셋과 계획에서 달라진 것 |
| `docs/SET-DESIGN.md` | 치환(`set c := 식`) 설계: 긴 식에 한 글자 이름 붙이기. 버블로 고르는 화면, 가정만 생기는 규칙, 소거의 연습 판 |
| `docs/RESTRICTED-MODE-DESIGN.md` | 제한 모드 설계: 그 판의 원래 카드와 택틱만으로, 「정돈」과 온실 없이 기준 수에 도전하기. 스위치 자리, 화면, 표시, 진행과의 관계, 기록을 두는 방식 |
| `docs/GREENHOUSE-DESIGN.md` | 온실(내 정리 만들기) 설계: 식 적는 화면, 이름, 증명할 때와 판에서 쓸 때의 규칙, 저장, 프로토콜에 더한 것 |
| `docs/GREENHOUSE-TYPES-DESIGN.md` | 온실에서 글자마다 종류(자연수, 군, 환, 명제, 집합, 원소) 고르기(1.15): 식 앞의 묶음, 정리가 속하는 이름공간과 손패, 이름 규칙 |
| `docs/DOMAIN-TREES-DESIGN.md` | 자연수 다음의 분야: 분야마다 나무 한 그루인 맵 구성, 첫 분야 "군"의 판 목록. 1.8 에서 만들며 달라진 것은 8절. 풀어 본 소스는 `docs/algebra-spike/` |
| `docs/PRIME-TREE-DESIGN.md` | 소수 나무 설계: 자연수 나무와 손패를 함께 쓰는 나무(`hand`), `Prime` 을 `cases` 와 `constructor` 로 여닫기, 강한 귀납 대신 문장 넓히기, 판 목록 |
| `docs/LINEAR-TREE-DESIGN.md` | 선형대수 나무 설계: 환 위의 벡터 공간을 직접 정의하기, 대수 나무와 손패를 함께 쓰기, 스칼라배를 `a * v` 로 적기, 받는 카드 셋, 판 목록 |
| `docs/CALCULUS-TREE-DESIGN.md` | 미적분 나무 설계: 공리 없이 실수 나무의 미분계수 `Der` 위에서 계산하기, 함수와 도함수를 판의 글자와 가정으로 적기, 사인과 코사인과 지수함수를 "미분하면 이렇게 되는 함수"라는 가정으로 적기, 판 목록. 연쇄 법칙 묶음(월드 `chain`, `link`)은 5절, 삼각함수와 지수함수 묶음(월드 `angle`, `trig`)은 6절 |
| `docs/PROB-TREE-DESIGN.md` | 확률 나무 설계: 사건과 확률을 규칙 카드로만 알기, 나눗셈 없이 조건부 확률을 곱으로 적기, 독립을 가정으로 적기, 기댓값 `E` 와 분산, 뒤에 붙는 `ᶜ` 와 `∅` 칩, 판 목록 |
| `docs/REAL-TREE-DESIGN.md` | 실수 나무 설계: 대수 나무의 `R` 에 순서를 더하기, 규칙 카드는 순서의 공리 다섯, `≤` 와 `abs` 와 `half` 를 정의 카드로 여닫기, 부호도 되는 `-` 칩, 판 목록, 극한 묶음(함수를 판의 글자로, `Lim` 의 정의 카드), 곱의 극한과 연속 묶음(`Cont` 의 정의 카드, 합성), 미분의 정의 묶음(`Der` 의 정의 카드, 곱의 미분), 미적분을 다시 짜는 순서 |
| `docs/NAT-PLUS-DESIGN.md` | 자연수+ 설계: 자연수 월드의 보스를 다 깨면 열리는, 판을 표에서 골라 푸는 곳(표 월드 `board`, 129판). 의존과 보상 카드 없음. 만들며 달라진 것은 9절 |
| `docs/PRETTY-MATH-DESIGN.md` | 칠판 수식 예쁘게 보기: 표기 규칙, 자리를 `path` 로 들고 다니는 방식 |
| `docs/CONTENT.md` | 스테이지와 월드를 추가하는 규칙 |
| `docs/WINDOWS-VERIFY.md` | Windows PC 에서 빌드하고 에뮬레이터로 확인하는 방법 |
| `docs/level-audit/REPORT.md` | 레벨 점검 리포트. 가정을 다루는 판(함의 숲)은 `ENGINE-AUDIT.md` |

## 빌드와 검증

- 순서와 준비물: `docs/WINDOWS-VERIFY.md`.
- Lean 쪽 명령: `lean-exp2/garden/README.md` 의 "자주 쓰는 명령".
- Lean 런타임 재빌드: `native/BUILD.md`.

보통의 순서는 이렇다(WSL 에서).

```sh
source ~/.elan/env
cd lean-exp2/garden
lake build && lake build garden-repl
lake exe export-content --out export          # 모든 스테이지 검사. 끝난 뒤 git status 가 깨끗해야 한다
python3 ../../protocol/tools/record_golden.py --check   --worlds export/worlds.json ../../protocol .lake/build/bin/garden-repl   # problems: 0
cd ../..
bash tools/windows/android.sh                 # arm64 와 에뮬레이터용 x86_64 libgarden.so, gardendata.zip
./gradlew :core:model:test :core:game:test :engine:api:test :engine:fake:test :engine:process:test   -Pgarden.server="$PWD/lean-exp2/garden/.lake/build/bin/garden-repl"
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
```

계측 테스트와 화면 확인은 Windows 쪽 `adb` 로 에뮬레이터에서 한다(`docs/WINDOWS-VERIFY.md`).

iOS 쪽 확인은 Mac 에서 한다. 서버를 다시 묶고(`native/ios/README.md`) 시뮬레이터 테스트를 돌린다.

```sh
SLICE=sim sh native/ios/build-garden.sh       # Lean 쪽을 고친 뒤. libgardenserver.a
(cd lean-exp2/garden && python3 tools/make_data.py --server .lake/build/bin/garden-server --root "$(lean --print-libdir)" --root .lake/build/lib/lean --out build --worlds export/worlds.json)
./gradlew :core:model:iosSimulatorArm64Test :core:game:iosSimulatorArm64Test :core:data:iosSimulatorArm64Test :engine:ios:iosSimulatorArm64Test   # 녹화를 모두 보려면 -Pgarden.ios.stages=all
./gradlew :iosApp:iosSimulatorArm64Test       # 앱을 처음부터 눌러 본다. 화면 그림은 iosApp/build/shots
./gradlew :iosApp:simulatorApp                # 시뮬레이터에 깔 앱 묶음(iosApp/README.md)
```

화면 코드는 `shared/src/commonMain/kotlin` 에 있고 두 플랫폼이 같이 쓴다. 여기에는 안드로이드나 iOS 에만 있는 API 를 쓸 수 없다.
쓰면 안드로이드 빌드가 멈춘다. 플랫폼에 물을 것이 새로 생기면 `platform/Platform.kt` 에 `expect` 를 더하고 `src/androidMain`, `src/iosMain` 에 `actual` 을 둔다.
화면 코드나 `shared/src/iosMain` 을 고쳤으면 `./gradlew :shared:compileKotlinIosSimulatorArm64` 로 iOS 쪽도 컴파일되는지 본다. 이 명령은 Windows(WSL)에서도 돈다.
`:shared` 가 Mac 에서만 컴파일되는 `:engine:ios` 에 기대지 않게 해 두었기 때문이다(엔진은 `iosApp` 이 켜질 때 넣는다). `iosApp` 과 `engine/ios` 는 Mac 에서만 컴파일된다.
화면 문구는 `shared/src/commonMain/composeResources/values*/strings.xml` 에 넣고 `stringResource(Res.string.이름)` 으로 읽는다(`docs/CONTENT.md` 의 "문구 규칙").
화면의 색은 `GardenPalette` 의 이름으로 쓴다(`core/ui/GardenPalette.kt`). 밝은 테마와 어두운 테마의 값이 따로 있고, 설정 탭의 "화면 테마"가 고른다(기본은 기기의 다크 모드).
밝은 바탕이나 어두운 글자를 `Color(0xFF...)` 로 바로 적으면 어두운 테마에서 그 자리만 밝게 남는다. 종류의 색을 바탕 위의 글자로 쓸 때는 `LeafInk` 같은 `...Ink` 를 쓴다. 정원과 지도의 밤하늘 색은 테마를 따르지 않는다.

공통 코드(`src/main/kotlin`)에는 JVM 전용 호출을 쓰지 않는다. 정규식에는 `\p{N}` 대신 `\p{Nd}\p{Nl}\p{No}` 를 쓴다(iOS 의 정규식 엔진이 `\p{N}` 을 모른다).

`libgarden.so` 와 `gardendata.zip` 은 git 에 없다(`.gitignore`). 새로 받은 작업 트리나 Lean 쪽을 고친 뒤에는 다시 만든다. `worlds.json` 과 묶음의 `MANIFEST.json` 은 `contentVersion` 이 같아야 한다.
`tools/windows/android.sh` 가 `app/build.gradle.kts` 의 `abiFilters` 에 더하는 `x86_64` 는 에뮬레이터용이다. 커밋하지 않는다.

두 갈래가 각자 월드를 더했을 때는 생성 파일(`export/*`, `protocol/golden/recorded`, `protocol/recordings/stages`, `docs/level-audit/*`)을 손으로 합치지 않는다.
Lean 소스를 합친 뒤 `export-content` 와 `record_golden.py`(`--check` 없이)를 다시 돌려 만들고, 판 수와 녹화 수를 세는 테스트의 숫자를 맞춘다.
