# Contributing / 기여 안내

Thank you for helping. Issues and pull requests may be written in English or Korean.
의견과 기여를 환영합니다. 이슈와 PR 은 한국어나 영어로 적어 주세요. 한국어 안내는 아래쪽에 있습니다.

## Ways to help

- **Report a problem or share an idea.** Open an issue. For a bug, tell us the app version (Settings tab),
  the device, the level (its name or number) and what you did. A screenshot helps a lot.
- **Fix a translation.** UI text is in `shared/src/commonMain/composeResources/values-<lang>/strings.xml`,
  level text in `content/text/`. The text rules are in `docs/CONTENT.md` ("문구 규칙").
- **Add or improve a level.** Levels are Lean sources in `lean-exp2/garden/Garden/World/`. Read `docs/CONTENT.md` first.
- **Change the app.** Screens are in `shared/src/commonMain/kotlin`, shared by Android and iOS.

For anything larger than a small fix (a new world, a new tactic, a change to how a screen works),
please open an issue first so we can agree on the direction before you spend time on it.

## Rules that keep the game working

- **Never change a level id.** Players' saved progress points at it.
- After changing a level, run `lake exe export-content --out export` in `lean-exp2/garden` and commit
  `export/worlds.json` and `export/REPORT.md` together with your change.
- Do not edit generated files by hand (`export/*`, `protocol/golden/recorded`, `protocol/recordings/stages`,
  `docs/level-audit/*`). Regenerate them.
- Code in `shared/src/commonMain` and in the `src/main/kotlin` of the KMP modules must not use Android-only or
  JVM-only APIs. If you touch screen code, check that iOS still compiles:
  `./gradlew :shared:compileKotlinIosSimulatorArm64` (this runs on Linux and Windows too).
- Every user-facing string goes into `strings.xml` for all languages. If you cannot translate one, say so in the PR.
- Do not commit keys, signing files, `local.properties`, or paths and names from your own machine.

## Before you open a pull request

```sh
cd lean-exp2/garden
lake build && lake build garden-repl
lake exe export-content --out export      # git status must be clean afterwards
python3 ../../protocol/tools/record_golden.py --check --worlds export/worlds.json ../../protocol .lake/build/bin/garden-repl   # problems: 0
cd ../..
./gradlew :core:model:test :core:game:test :engine:api:test :engine:fake:test :engine:process:test \
  -Pgarden.server="$PWD/lean-exp2/garden/.lake/build/bin/garden-repl"
```

Run what applies to your change, and say in the PR what you ran and what you could not run.
If your change is visible on screen, add a screenshot. The full build order is in `CLAUDE.md` and `docs/WINDOWS-VERIFY.md`.

Keep a pull request to one topic, and describe what changed and why.

## License of contributions

By submitting a contribution you agree that it is licensed under the Apache License 2.0, the same as the project
(see `LICENSE`), and that you have the right to submit it. Do not add music, images or fonts unless their license
allows redistribution under these terms, and name the source in the PR.
The project name, icon, music and store materials are not open for reuse (see `NOTICE`).

## Conduct

Be kind and specific. Criticize the work, not the person.

---

## 한국어 안내

### 도울 수 있는 일

- **문제 알리기, 의견 주기.** 이슈를 열어 주세요. 버그라면 앱 버전(설정 탭), 기기, 판 이름이나 번호, 한 일을 적어 주세요. 화면 캡처가 있으면 좋습니다.
- **번역 고치기.** 화면 문구는 `shared/src/commonMain/composeResources/values-<언어>/strings.xml`, 판의 문구는 `content/text/` 에 있습니다. 문구 규칙은 `docs/CONTENT.md` 에 있습니다.
- **판 더하기, 고치기.** 판은 `lean-exp2/garden/Garden/World/` 의 Lean 소스입니다. 먼저 `docs/CONTENT.md` 를 읽어 주세요.
- **앱 고치기.** 화면 코드는 `shared/src/commonMain/kotlin` 에 있고 안드로이드와 iOS 가 같이 씁니다.

작은 수정보다 큰 일(새 월드, 새 택틱, 화면 동작 바꾸기)은 먼저 이슈로 방향을 맞춘 뒤 시작해 주세요.

### 꼭 지킬 것

- **판 id 는 바꾸지 않습니다.** 저장된 진행 기록이 id 를 가리킵니다.
- 판을 고치면 `lean-exp2/garden` 에서 `lake exe export-content --out export` 를 다시 돌려 `export/worlds.json`, `export/REPORT.md` 를 함께 커밋합니다.
- 생성 파일(`export/*`, `protocol/golden/recorded`, `protocol/recordings/stages`, `docs/level-audit/*`)은 손으로 고치지 않고 다시 만듭니다.
- 공통 코드에는 안드로이드나 JVM 에만 있는 API 를 쓰지 않습니다. 화면 코드를 고쳤으면 `./gradlew :shared:compileKotlinIosSimulatorArm64` 로 iOS 쪽도 컴파일되는지 봅니다.
- 화면에 보이는 문구는 모든 언어의 `strings.xml` 에 넣습니다. 번역하지 못한 것이 있으면 PR 에 적어 주세요.
- 키, 서명 파일, `local.properties`, 내 컴퓨터의 경로나 이름은 커밋하지 않습니다.

### PR 을 열기 전에

위의 "Before you open a pull request" 의 명령 가운데 바꾼 것에 해당하는 것을 돌리고, 무엇을 돌렸고 무엇을 못 돌렸는지 PR 에 적어 주세요. 화면이 바뀌면 캡처를 붙여 주세요. PR 하나에는 한 가지 주제만 담습니다.

### 기여의 라이선스

기여를 보내면 그 내용이 프로젝트와 같은 Apache License 2.0 으로 공개되는 데 동의하는 것입니다. 음악, 그림, 폰트는 이 조건으로 다시 배포할 수 있는 것만 넣고 출처를 PR 에 적어 주세요. 앱 이름, 아이콘, 배경음악, 스토어 자료는 다시 쓸 수 없습니다(`NOTICE`).
