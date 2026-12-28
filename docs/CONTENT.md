# 콘텐츠 늘리기: 스테이지·월드 추가 규칙

스테이지와 월드는 `lean-exp2/garden/Garden/World/*.lean` 에 쓰고, `lake exe export-content` 가
검사한 뒤 `worlds.json` 으로 내보낸다. 앱은 `worlds.json` 만 읽는다.

## 지켜야 할 규칙

1. **id 는 한 번 정하면 바꾸지 않는다.** 클리어 기록과 풀던 수는 스테이지 id(`add.4`)를 열쇠로 저장한다.
   id 를 바꾸거나 번호를 다시 매기면 그 판을 깬 기록이 조용히 사라진다(콘텐츠에 없는 id 의 기록은 무시된다).
2. **순서는 월드의 `stages` 목록이 정한다.** 잠금 해제, 손패에 들어가는 카드, 화면의 번호는 모두 이 목록의 자리에서 계산한다.
   id 의 숫자는 아무 뜻이 없다.
3. **화면에 id 를 잘라 쓰지 않는다.** 번호가 필요하면 `Worlds.stageNumber(id)` / `stageNumbers()` 를 쓴다
   (본줄기는 1, 2, …, 도전은 c1, c2, …).
4. **새 스테이지의 id 는 뜻이 담긴 이름으로 짓는다.** 예: 덧셈 3과 4 사이에 넣는 판은 `add.zero_add` 처럼.
   기존 판(`add.1` … `add.9`)은 그대로 둔다. 번호로 짓고 싶으면 아직 안 쓴 번호를 쓴다(화면 번호와 달라도 된다).
5. **월드 연결은 양쪽에 적는다.** 다음 월드의 `requires` 와 앞 월드 보스의 `unlocks` 가 같은 말을 한다.
   한쪽만 고치면 `export-content` 가 problems 로 막는다(`Catalog.checkLinks`). 아직 콘텐츠가 없는 월드(`pow`, `custom`)를
   `unlocks` 에 적는 것은 괜찮다.
6. **출시된 판의 문제 식과 모범 풀이에 필요한 카드는 바꾸지 않는다.** 고치고 싶으면 새 id 로 새 판을 만든다.
   이 규칙을 지키는 동안에는 옛 증명을 다시 검사하는 기능이 없어도 된다. 출시한 버전의 판은 `protocol/releases/` 에 고정해 두고,
   `UpgradeTest` 가 그때의 진행 기록이 지금 콘텐츠에서 손해를 보지 않는지 검사한다. `export-content` 를 돌린 뒤에는 그 테스트도 돌린다.

## 출시한 뒤에 판을 더할 때

저장된 진행은 "어느 판을 깼는가"뿐이라, 판을 더하면 이미 플레이하던 사람의 화면이 달라진다. 아래는 앱이 알아서 해 주는 것과 만드는 쪽이 지킬 것이다.

- **본줄기에 끼운 판은 길을 막지 않는다.** 스테이지는 바로 앞 판을 깼으면 열린다(`Progress.compute`). 그보다 앞쪽에 안 깬 판이 있어도 상관없다.
  이미 지나간 자리에 새 판이 끼어도 그 뒤의 판은 열린 채로 남고, 끼운 판은 열려 있는 안 깬 판이 되어 "이어 하기"가 그리로 간다.
  보스를 깬 사람에게는 도전 판도 그대로 열려 있다. 풀던 판(둔 수가 저장된 판)은 바로 앞에 새 판이 끼어도 닫히지 않는다.
- **보스 뒤에도 본줄기 판을 둘 수 있다.** 도전 판은 본줄기의 마지막 판이 아니라 보스가 연다(`Progress.gate`). 덧셈의 `add.tidy` 가 그런 판이다:
  보스를 깬 사람에게는 도전 판과 보스가 여는 월드가 그대로 열려 있고, 끼운 판은 "새 판 1"로 뜬다. 보스가 주는 것(「정돈」 슬롯)을 바로 써 보게 하는 판을 이렇게 둔다.
- **이어서 끼운 판들은 앞의 것부터 차례로 열린다.** 앞 판이 주는 카드를 뒤 판이 써도 된다(곱셈 월드의 `pow.10` → `pow.11` → `mul.vine`).
  새 판을 깨면 클리어 화면의 "다음"은 이미 깬 판을 건너뛰어 그 월드의 다음 새 판으로 가고, 더 없으면 정원으로 돌아간다.
- **끝냈던 월드는 "10 / 13"으로 돌아간다.** 보스까지 깬 월드에 안 깬 본줄기 판이 있으면 정원 나무의 등불 아래에 "새 판 3", 시트에 "새 판이 3개 생겼어요"가 나온다.
- **카드를 주는 판을 끼우면 그 뒤 모든 판의 손패가 는다.** 스테이지별 버전에는 손패가 들어 있어서 뒤 판들의 값이 바뀌지만, 손패가 늘기만 했으면
  예전 증명은 그대로 통한다. `core/model` 의 `ReleasedVersions` 가 출시 때의 값을 적어 두고 그런 기록을 최신으로 본다.
  표는 손으로 고치지 않는다. `ReleasedVersionsTest` 가 `protocol/releases/` 와 지금 콘텐츠로 계산해 보고, 다르면 붙여 넣을 표를 보여 주며 실패한다.
- **판을 앞쪽 월드로 옮기면 그 판의 손패는 줄어든다.** 옮긴 판(`pow.10`, `pow.11`)은 `ReleasedVersions` 의 `shrunk` 표에 빠진 카드의 이름이 적히고,
  저장된 증명이 그 카드를 쓰지 않았으면 최신으로 본다. 옮길 수 있는 것은 모범 풀이가 앞쪽 월드의 카드만 쓰는 판이다(테스트가 확인한다).
  옮긴 판이 주던 카드를 뒤 월드의 판이 쓰면, 그 사이까지만 깬 사람은 카드 없이 그 판에 들어간다. 그런 경우는 `UpgradeTest` 가 잡고, 받아들일지는 그때 정한다.
- **도전 판은 카드를 주지 않는 것이 기본이다.** 도전 판은 건너뛸 수 있어서, 거기서 받는 카드에 뒤 판의 모범 풀이가 기대면 안 된다. `export-content` 도 그렇게 검사한다: 도전 판이 주는 카드(`integer.c2` 의 `le_of_dvd_succ`)는 뒤 판을 검사하는 손패에 넣지 않는다.
- **가지 월드(함의 숲, 소거, 부등식)의 판은 곱셈과 거듭제곱 카드를 쓰지 않는다.** 그 월드들은 곱셈 월드 없이 열린다. 여러 월드의 카드를 섞는 판은
  그 월드들의 보스를 모두 여는 조건으로 둔 월드에 넣는다.
- 바꾼 뒤에는 `UpgradeTest` 를 돌린다(규칙 6).

## 가진 카드와 택틱은 모든 월드에서 쓴다 (1.20 부터)

플레이어가 얻은 카드와 푼 택틱은 깬 판이든 안 깬 판이든, 앞 월드의 판에서도 쓸 수 있다. 성장한 뒤 예전 판을 한 수에 푸는 것은 허용한다.

- **손패**: 같은 나무, 같은 수(이름공간)에 대해 가진 카드 전부. 빼는 것은 그 판이 증명하려는 정리 자신의 카드 하나다(`Progress.handFor`).
  그 정리로 증명한 내 정리도 그 판에서는 빠진다.
- **택틱**: 판의 `tactics` 에 지금까지 푼 택틱을 더한 것(`Progress.tacticsFor`). 자연수 밖의 나무에는 `induction` 이 따라가지 않는다.
- **판을 만들고 검사하는 기준은 그대로다.** `export-content` 는 판마다 "본줄기를 순서대로 깼을 때 확실히 가진 카드와 택틱"(`worlds.json` 의 `cards`, `tactics`)만으로
  모범 풀이를 검사한다. 판을 설계할 때도 이 기준으로 풀리는지를 본다. 뒤에서 얻는 카드에 기대는 풀이를 모범 풀이로 두지 않는다.
  `ProgressTest.handsMatchTheExportedCardsWhenPlayedInOrder` 가 순서대로 온 사람의 손패와 택틱이 그 기준을 모두 포함하는지 확인하고,
  `UpgradeTest` 는 출시한 버전의 진행으로 들어갈 수 있는 모든 판이 모범 풀이를 둘 수 있는지 확인한다.
- **기준 수(`par`)와 최소 수 기록은 그대로다.** 뒤의 카드로 기준보다 적은 수에 풀 수 있고, 그 기록은 그대로 남는다.
- **기록의 스테이지별 버전도 그대로다.** `stageVersion` 은 판의 `cards`, `tactics` 로 만들고 플레이어가 무엇을 가졌는지는 넣지 않는다.
- "이 월드" 탭은 전과 같이 그 월드의 카드와 그 월드의 풀이가 쓰는 카드만 보인다. 뒤에서 얻은 카드는 연산별 탭과 전체 탭에 있다.

## 제한 모드 (1.20 부터)

스위치를 켜면 어느 판이든 그 판의 `cards`, `tactics` 만으로 풀고 「정돈」과 내 정리는 쓰지 않는다(`docs/RESTRICTED-MODE-DESIGN.md`).
`export-content` 가 모범 풀이를 검사하는 조건과 같으므로 판을 만들 때 따로 할 일은 없다. 지킬 것은 셋이다.

- **모범 풀이는 그 판의 `cards`, `tactics` 만 쓴다.** 이미 있는 규칙이고 `export-content` 가 검사한다. 「정돈」(`simp only`)을 쓰는 모범 풀이는 두지 않는다.
- **`par` 가 곧 ◆ 의 기준이다.** 힌트 없이 `par` 수 이하로 풀면 ◆ 를 받는다. 모범 풀이는 아는 가장 짧은 풀이로 둔다. 더 짧은 풀이가 나중에 보이면 모범 풀이를 바꾼다(이미 받은 ◆ 는 남는다).
- **월드의 여는 조건과 상관없이 모든 판이 대상이다.** 다 깬 뒤에 열리는 월드의 판도 손패는 "가진 것 전부"가 아니라 그 판의 `cards` 다. 그런 월드는 `cards` 에 무엇이 드는지(월드 목록에서의 자리)를 보고 판을 만든다.


1. 월드 파일에 `Stage "add.zero_add" "이름" theorem par: N` 블록을 쓴다. 도전 판은 `challenge par: N difficulty: D`(D 는 1에서 3, 표 월드의 판은 5까지. 5는 이름난 정리를 증명하는 ☠ 판이다)로 쓴다.
2. 같은 파일 끝의 `World.add` 의 `stages` 목록에서 원하는 자리에 한 줄 넣는다.
3. `cd lean-exp2/garden && lake build && lake exe export-content --out export` 로 검사하고 `worlds.json` 을 다시 만든다.
   모범 풀이, par, 카드 사용 규칙이 여기서 모두 검사된다.
4. `python3 protocol/tools/record_golden.py protocol .lake/build/bin/garden-repl` 로 녹화(`protocol/recordings/stages/*.jsonl`)를 다시 뜬다.
5. `tools/make_data.py` 로 `gardendata.zip` 을 다시 만들어 앱 에셋에 넣는다.
6. 월드별 별 합처럼 콘텐츠의 모양을 일부러 적어 둔 테스트(`GardenTreeTest` 의 `"0 / 9"`, `"★ 10"` 등)를 고친다. 별은 판마다 하나다(힌트 없이 풀면 받는다).
   전체 판 수와 녹화 수는 테스트가 `worlds.json` 에서 세므로 고칠 것이 없다.
7. 새 판은 에뮬레이터에서 손으로 풀지 않는다. `StagePlayDeviceTest` 가 카드를 눌러 풀고 판마다 캡처를 남긴다(`docs/WINDOWS-VERIFY.md` 의 "계측 테스트는 영향 받는 쪽만").
   Kotlin 을 건드리지 않은 PR 이면 계측은 이것과 `NativeEngineDeviceTest` 면 된다. 화면에서 직접 보는 것은 새 화면 요소나 새 종류의 수가 생겼을 때만 한다.
8. 레벨 점검 리포트는 새 판만 다시 잰다: `python3 tools/level_audit.py --merge --stage <id> … -- .lake/build/bin/garden-repl`(`lean-exp2/garden/README.md`).

## 표 월드 (자연수+)

판을 차례로 걷지 않고 표에서 골라 푸는 월드다(`docs/NAT-PLUS-DESIGN.md`). `WorldData` 에 `board := true` 를 적는다. 지금은 `np1`(`Garden/World/NatPlus1.lean`) 하나다.

- 판은 모두 도전 판이고 아무것도 주지 않는다(`no_card`, `unlocks` 와 `given` 없음). `export-content` 의 `checkBoards` 가 검사한다.
- 도전 판이어도 힌트 셋을 적고, 앱이 보여 준다(월드에 딸린 도전 판은 힌트를 보여 주지 않는다).
- 난이도는 1에서 4. 넷은 표 월드에만 쓴다. 수의 길이가 아니라 필요한 아이디어로 매긴다(설계 5절).
- `requires` 에는 자연수 나무의 보스 열넷을 적고, 그 보스들의 `unlocks` 에는 적지 않는다(이음 확인이 표 월드를 건너뛴다).
- `stages` 목록은 난이도 순, 같은 난이도에서는 기준 수 순으로 둔다. 표가 이 차례로 보인다.
- 귀납 가정이 "모든 a, b 에 대해"여야 하는 판은 `use_ops:` 뒤에 `opens: 1` 을 적는다(`np.sqrt_two`). 판을 열 때 정리의 앞 글자 하나(`n`)만 화면에 올리고 나머지는 목표에 `∀` 로 남긴다.
  적지 않으면 지금까지처럼 이름 붙은 것을 모두 올린다. 남은 글자는 `intro` 로 꺼내고, 귀납 가정은 `have` 에 카드로 올려 쓴다.
- 판 id 는 `np.` 뒤에 정리 이름을 쓴다(`np.le_mul_self`). 이미 있는 정리와 이름이나 명제가 겹치지 않아야 한다.
- 모범 풀이의 `have` 이름은 앱이 붙이는 이름이어야 한다: 화면에 `h` 꼴 가정이 없으면 `h`, 있으면 가장 큰 번호의 다음(`h2`, `h3`). `ProofSessionTest` 가 본다.
- 판을 더하는 차례는 이 문서의 번호 붙은 차례(1에서 8)와 같다. 녹화는 `record_golden.py --only np.` 로 새 판만 뜰 수 있다.

## 월드 하나 추가하기

위 과정에 더해:

1. `Garden/World/<이름>.lean` 을 새로 만든다(`module`, `prelude` 로 시작, 기존 월드 파일을 본뜬다).
2. `Garden/Content.lean` 에 `public import` 한 줄과 `Garden.worlds` 목록에 한 칸.
3. 앞 월드 보스의 `unlocks` 와 새 월드의 `requires` 를 맞춘다(규칙 5).
4. 나무 위 자리: `core/game/.../garden/Garden.kt` 의 `TreeLayout.PLANNED` 에 id 가 있으면 그 자리에 걸린다.
   없으면 `SPARE` 의 빈 자리에 걸리니, 그림에 맞는 자리를 `PLANNED` 에 더한다.
   자연수 밖의 나무는 `TreeLayout.planned(tree)` 의 제 표에 더한다(대수 나무는 `ALGEBRA_PLANNED`).

자연수가 아닌 수로 적는 월드(1.8 의 군)는 `WorldData` 에 세 가지를 더 적는다. `Garden/World/Group.lean` 을 본뜬다.

| 필드 | 뜻 | 군 월드의 값 |
| --- | --- | --- |
| `tree` | 월드가 걸리는 나무. `Garden.trees`(`Garden/Content.lean`)에 있어야 한다 | `"algebra"` |
| `ns` | 판과 카드의 이름공간. 판을 열 때 이 이름공간을 열어 둔다 | `"Grp"` |
| `carrier` | 수의 형. `use` 와 `have` 의 값 칩, 식 트리가 이 형의 변수를 수로 본다 | `"Grp.G"` |

- 새 나무를 만들면 `Garden.trees` 에 한 칸, 모든 언어의 `content/text/worlds_text_<언어>.json` 의 `trees` 에 이름을 더한다.
- 수의 형이 화면에 보이는 이름(`G`)은 앱의 `NUMBER_TYPES`(`core/model/.../Content.kt`)와 `GoalPanel` 의 이름표에도 더한다.
- 카드 이름은 나무끼리 겹쳐도 된다(`MyNat.mul_one` 과 `Grp.mul_one`). 손패에는 제 나무의 카드만 든다.
- 한 나무 안에서도 수가 다른 월드는 이름공간(`ns`)을 달리 둔다(대수 나무의 `Grp` 와 `Rng`). 손패에는 그 판의 정리와 이름공간이 같은 카드만 든다. 택틱 카드는 나무 안에서 이어진다.
- 자연수 밖의 나무에서는 「정돈」이 잠기고(`tidyLocked`), 첫 월드의 택틱에서 `induction` 이 빠진다(`Garden/Catalog.lean` 의 `natOnlyTactics`).
- 교과서에 잘 나오지 않는 말(군, 닮은 꼴, 켤레, 교환자, 환)이 처음 나오는 판에는 개념 설명을 둔다. `core/game/.../Tips.kt` 의 `CONCEPT_LIST` 에 한 칸,
  모든 언어의 `game*.properties` 에 `tip.<key>.name`, `tip.<key>.about` 를 더한다. 월드에 드는 설명(`world`)은 첫 판에, 판에 드는 설명(`stages`)은 맨 앞에 적은 판에 들어올 때마다 뜬다. 그 밖의 판에서는 못 본 사람에게 한 번 뜬다.
  ∃ 는 목표나 가정에 처음 보이는 판에서 저절로 뜬다(`Tips.exists`).
- 모범 풀이의 줄은 카드 조작으로 만들 수 있는 꼴로 적는다: 맞는 자리가 여럿인 `rw` 는 인자를 다 적고(`rw [← mul_assoc b a b]`), 하나뿐이면 인자 없이 적는다.
  카드를 거꾸로 쓸 때 화면에 없는 수나 수 둘을 넣어야 하면 `rw` 로는 만들 수 없다. `have` 로 가정을 꺼내 푼다(군 3, 4번). `RecordedStagesTest` 가 판마다 확인한다.

## 기록이 낡았는지 판단하는 법

클리어 기록에는 그 증명을 검사한 **스테이지별 버전**(`Worlds.stageVersion(stage)`)을 적는다.
이 값은 Lean 버전, 정리와 명제, 허용 택틱, 손패 카드와 그 명제, 「정돈」 잠금으로만 만든다.
그래서 이름·힌트·카드 설명을 고치거나 번역을 더하거나 다른 스테이지를 더해도 기존 증명이 "다시 확인 필요"로 바뀌지 않는다.

게임 규칙(`Garden/Game.lean` 의 택틱 정의 등)을 바꿔 예전 증명이 통하지 않을 수 있으면
`core/model/.../Content.kt` 의 `STAGE_RULES_REVISION` 을 1 올린다.

전체 `contentVersion` 은 엔진과 데이터 묶음(`gardendata.zip`)이 같은 콘텐츠인지 확인하는 데만 쓴다.

스테이지별 버전을 쓰기 전의 기록에는 그때의 전체 `contentVersion`(`ee9df491cc7018bb`)이 적혀 있다. 그런 기록은
`core/model/.../LegacyVersions.kt` 의 표로 "그때 그 스테이지의 버전"을 찾아 지금 값과 견준다. 표에 줄을 더할 일은 없다.

## 정리 순서(로드맵)

| 순서 | 일 | 상태 |
| --- | --- | --- |
| 1 | 화면 번호를 id 대신 자리에서 계산, 월드 연결 검사, 이 문서 | 완료 |
| 2 | 스테이지별 검사 버전(문구를 고쳐도 기록이 낡지 않게) | 완료 |
| 3 | 앱 화면 문구를 `strings.xml` 로 옮기기(개발자 메뉴와 실험 화면은 한국어로 둔다) | 완료 |
| 4 | `core/game`·`core/model` 이 만드는 문장을 `game.properties` 로 옮기기 | 완료 |
| 5 | Lean 콘텐츠 문구(월드·판 이름, 배우는 것, 힌트, 카드 설명)를 언어별 번역 파일로 덮어쓰는 구조 | 완료 |

### 문구 규칙

- 화면 문구는 `shared/src/commonMain/composeResources/values/strings.xml` 에 영어로 넣고 `stringResource(Res.string.…)` 로 읽는다
  (Compose Multiplatform 리소스. 안드로이드와 iOS 가 같은 파일을 쓴다). 서식은 `%1$s`, `%2$d` 처럼 번호를 붙인 것만 쓰고,
  작은따옴표와 큰따옴표는 `\'` 로 쓰지 않고 그대로 적는다. 줄바꿈은 `\n` 이다.
  인도네시아어 폴더는 `values-id` 다(안드로이드 14 까지의 옛 코드 `in` 으로는 빌드할 때 한 벌 더 넣는다. `shared/build.gradle.kts`).
  런처에 보이는 앱 이름(`app_name`)만 `app/src/main/res/values*/strings.xml` 에도 있다. 앱 이름을 바꾸면 두 곳을 함께 고친다.
  한국어는 `values-ko/strings.xml` 에, 다른 번역도 언어별 폴더에 같은 이름으로 넣는다.
  `values/` 가 영어인 것은 앱이 지원하지 않는 언어의 기기가 이 파일을 쓰기 때문이다. `values-en/strings.xml` 은 같은 내용을 한 벌 더 둔 것이고
  둘을 함께 고친다(까닭은 `values/strings.xml` 머리에 있다).
- 문장을 이어 붙이지 않는다. 값이 들어가는 자리는 `%1$s`, `%2$d` 로 둔 한 문장으로 쓴다(언어마다 어순이 다르다).
- 개수가 들어가는 문장 중 영어에서 단수·복수가 갈리는 것은 `<plurals>` 로 둔다.
- `semantics { }`, `onClick` 같은 Composable 이 아닌 람다 안에서는 `stringResource` 를 부를 수 없으니 바깥에서 미리 읽어 둔다.
- 개발자 메뉴와 실험 화면은 번역하지 않는다.

### 말투 (2026-12-17 부터)

한국어 문구는 교과서의 설명문처럼 쓴다. 화면 문구, `game.properties`, 판 힌트, 카드 설명에 모두 해당한다.

- 서술은 합니다체("목표가 b = c 로 바뀌었습니다"), 지시는 "~하세요"("rw를 누르세요"). 해요체는 쓰지 않는다.
- 되묻기, 말 걸기, 감탄을 쓰지 않는다("~죠?", "~볼까요?", "~거든요", "~네요", 느낌표). 힌트의 물음은 "~인지 구하세요", "~을 보이세요" 같은 지시로 적는다.
- 달래거나 칭찬하는 말을 넣지 않고 사실만 적는다.
- 수학 용어를 쓴다: 양변, 일치한다, 성립한다, 모순. 조사는 글말로 쓴다("a와 b", "무엇이든", "것은").
- 오류 문구는 무엇이 맞지 않는지, 그 택틱이 통하는 조건이 무엇인지 순서로 적는다. 프로그램을 사람처럼 말하지 않는다("Lean 검사를 통과하지 못했습니다").
- 단추와 이름표는 명사나 명사형으로 끝낸다("확인", "불러오는 중").
- 월드와 판의 이름, 정해 둔 용어(택틱, 가정, 목표, 바꿔 쓰기, 조립대, 적용, 판, 월드, 「정돈」)는 그대로 둔다.

영어도 같은 기준이다. 부가 의문문("right?", "aren't they?")과 "Let's", 달래는 말을 쓰지 않고 "identical", "holds", "Find …", "Show that …" 처럼 적는다.
다른 여덟 언어의 힌트와 설명은 아직 예전 말투(아래의 친근한 반말)다.

## 다른 언어 더하기

지금 들어 있는 언어는 한국어(원문), 영어 `en`, 일본어 `ja`, 중국어 간체 `zh`, 스페인어 `es`(2026-11-27),
독일어 `de`, 프랑스어 `fr`, 포르투갈어(브라질) `pt`, 러시아어 `ru`, 인도네시아어 `id`(2026-12-14) 다.
언어를 더하면 `app/src/main/res/xml/locales_config.xml` 에도 한 줄 넣는다(안드로이드 13 부터 설정의 "앱 언어"에 보인다).
설정 탭의 언어 목록(`shared/src/commonMain/kotlin/org/comseung/mylean/AppLanguage.kt` 의 `appLanguageChoices`), iOS 의 `iosApp/Info.plist`(`CFBundleLocalizations`),
런처 이름(`app/src/main/res/values-<언어>/strings.xml` 의 `app_name`)에도 더한다.
앱이 떠 있는 동안 언어가 바뀌면 `loadContent` 가 콘텐츠 문구만 새로 읽는다.

용어는 언어마다 하나로 맞춘다.

| 한국어 | en | ja | zh | es |
| --- | --- | --- | --- | --- |
| 택틱 | tactic | タクティク | 策略 | táctica |
| 가정 | hypothesis | 仮定 | 假设 | hipótesis |
| 목표 | goal | ゴール | 目标 | objetivo |
| 정리 / 규칙 카드 | theorem / rule card | 定理 / ルールカード | 定理 / 规则卡 | teorema / carta de regla |
| 다음 수 (succ) | successor | 次の数 | 后继数 | sucesor |
| 귀납법 / 귀납 가정 | induction / induction hypothesis | 帰納法 / 帰納法の仮定 | 归纳法 / 归纳假设 | inducción / hipótesis de inducción |
| 바꿔 쓰기 | rewrite | 書き換え | 改写 | reescribir |
| 조립대 / 적용 | tray / Apply | 組み立て台 / 適用 | 组装台 / 应用 | bandeja / Aplicar |
| 판 / 월드 | level / world | ステージ / ワールド | 关卡 / 世界 | nivel / mundo |
| 「정돈」 | Tidy | 「整頓」 | “整理” | «Ordenar» |
| 지우개 카드 | eraser card | 消しゴムカード | 橡皮卡 | carta borrador |
| 내놓다 (use) / 꺼내다 (obtain) | provide / take out | 出す / 取り出す | 给出 / 取出 | dar / sacar |

| 한국어 | de | fr | pt | ru | id |
| --- | --- | --- | --- | --- | --- |
| 택틱 | Taktik | tactique | tática | тактика | taktik |
| 가정 | Annahme | hypothèse | hipótese | гипотеза | hipotesis |
| 목표 | Ziel | but | objetivo | цель | tujuan |
| 정리 / 규칙 카드 | Satz / Regelkarte | théorème / carte de règle | teorema / carta de regra | теорема / карта-правило | teorema / kartu aturan |
| 다음 수 (succ) | Nachfolger | successeur | sucessor | следующее число | penerus |
| 귀납법 / 귀납 가정 | Induktion / Induktionsannahme | récurrence / hypothèse de récurrence | indução / hipótese de indução | индукция / предположение индукции | induksi / hipotesis induksi |
| 바꿔 쓰기 | umschreiben | réécrire | reescrever | переписать | tulis ulang |
| 조립대 / 적용 | Ablage / Anwenden | plateau / Appliquer | bandeja / Aplicar | лоток / Применить | baki / Terapkan |
| 판 / 월드 | Level / Welt | niveau / monde | fase / mundo | уровень / мир | level / dunia |
| 「정돈」 | Aufräumen | Ranger | Arrumar | Уборка | Rapikan |
| 지우개 카드 | Radierer | carte gomme | borracha | ластик | penghapus |
| 내놓다 (use) / 꺼내다 (obtain) | angeben / herausholen | fournir / sortir | fornecer / tirar | предъявить / достать | berikan / keluarkan |

말투는 친근한 반말이다(de `du`, fr `tu`, ru `ты`, id `kamu`). 포르투갈어만 브라질에서 흔한 `você` 를 쓴다.

모범 풀이(힌트의 마지막 단계)는 택틱 줄이라 번역하지 않고, "두 번" 같은 말만 옮긴다.

문구는 세 곳에 있고, 모두 같은 언어 코드(예: `en`)로 파일을 하나씩 더하면 된다. 빠진 문구는 한국어 원문으로 나온다.

| 어디 | 무엇 | 번역 파일 |
| --- | --- | --- |
| `shared/src/commonMain/composeResources/values-ko/strings.xml` (기본인 `values/` 는 영어) | 앱 화면 문구 | 같은 곳의 `values-en/strings.xml` 과 `values/strings.xml` |
| `core/model/src/main/resources/org/comseung/mylean/core/model/text/game.properties` | core 가 만드는 문장(안내 줄, 오류 설명, 카드 뒷면, 지도 미리보기, 잠금 사유) | 같은 폴더의 `game_en.properties` |
| Lean 콘텐츠(`worlds.json`) | 월드·판 이름, 배우는 것, 힌트, 카드 설명 | `content/text/worlds_text_en.json` |

- `game.properties` 는 core 가 순수 Kotlin 이라 안드로이드 리소스를 못 써서 따로 둔 것이다. 읽는 곳은 `GameText` 하나이고,
  `GameTextTest` 가 코드에서 쓰는 키가 모두 있는지, 번역 파일에 엉뚱한 키가 없는지 검사한다.
- 콘텐츠 번역 파일의 틀은 `python3 tools/content_text.py template > content/text/worlds_text_en.json` 으로 만들고,
  `python3 tools/content_text.py check content/text/worlds_text_en.json` 으로 빠진 곳을 본다.
  한국어 원문은 계속 Lean 파일(`Garden/World/*.lean`, `Garden/Catalog.lean` 의 카드 사전)에서 고친다.
- 콘텐츠 번역은 문구만 바꾼다. 식, 정리 이름, 택틱, 모범 풀이, 카드 예시는 Lean 이 검사한 것이라 번역하지 않는다.
  그래서 번역을 넣거나 고쳐도 저장된 증명은 낡은 것으로 바뀌지 않는다.
- 힌트는 단계 수가 원문과 같아야 쓰인다. 스테이지 이름 앞의 종류 표시(`보스: `)는 지도에서 떼어 보이는데,
  그 목록은 `game.properties` 의 `map.name_prefixes` 다. 번역 이름에 쓴 표시도 그 언어 파일에 적는다.
- 「정돈」 카드만 이름이 Lean 이름이 아니라서, 번역 파일의 `cards.tidy.name` 으로 이름을 바꾼다. 인벤토리에서 이름을 감싸는 낫표는 `game.properties` 의 `tidy.card_name` 이다.
- 테스트는 한국어 문구로 기대값을 적었다. JVM 테스트는 루트 `build.gradle.kts` 가 언어를 한국어로 못 박고, 계측 테스트는 러너 `KoreanTestRunner` 가 못 박는다(`docs/WINDOWS-VERIFY.md`).
- 번역 파일은 원문의 문구를 빠짐없이 가져야 하고 한글이 남아 있으면 안 된다. `GameTextTest`, `ContentTextTest`, `StringsTranslationTest`(앱 모듈)가 본다.
  문구를 새로 넣으면 모든 언어를 함께 넣는다. `strings.xml` 은 출시 빌드의 lint 도 빠진 번역을 막는다.
- 언어는 안드로이드가 화면 문구(`strings.xml`)를 고르는 것으로 정해진다. 언어별 `strings.xml` 은 제 언어 코드를 `text_language` 에 적고(`values-en` 이면 `en`),
  `MainActivity` 가 그 값으로 `GameText.locale` 을 정한다. core 의 문장과 콘텐츠 문구(`GameText.language`)가 그것을 따른다.
  `Locale.getDefault()` 를 따로 읽으면 어긋난다: 중국어 번체 기기는 `values-zh` 를 쓰지 않는데 언어 코드는 zh 이고,
  화면(Activity)이 하나도 없는 동안에는 앱 언어를 정해 두어도 프로세스의 기본 언어가 기기 언어로 되돌아간다.
- 지원하지 않는 언어의 기기에서는 영어로 나온다. 화면 문구의 기본(`values/`)이 영어이고 그 `text_language` 가 `en` 이라 나머지 둘도 영어 번역을 읽는다.
  `game.properties` 와 Lean 콘텐츠의 원문은 그대로 한국어다.
- 앱 언어는 설정 탭 맨 위에서 고른다(`AppLanguage`). 문구마다 언어를 가르지 않고 안드로이드가 `strings.xml` 을 고르는 언어만 바꾼다.
  안드로이드 13 이상은 시스템의 앱 언어(`LocaleManager`)를 써서 기기 설정의 앱 언어 화면과 같은 값이고, 12 이하는 앱이 값을 간직해 Activity 에 입힌다.
  언어를 더하면 `res/xml/locales_config.xml` 과 `AppLanguage.choices` 에 함께 적는다. 출시 묶음은 언어별로 나누지 않는다(`app/build.gradle.kts` 의 `bundle.language`).
  언어를 새로 더할 때는 그 언어의 `strings.xml` 에 `text_language` 를 넣는다(`StringsTranslationTest` 가 폴더 이름과 맞는지 본다).
- 인도네시아어만 코드가 둘이다. 안드로이드의 리소스 폴더는 옛 코드 `in` 을 써서 `values-in/strings.xml` 이고, 기기와 JDK 에 따라 `Locale.language` 가 `in` 또는 `id` 로 나온다.
  나머지는 모두 `id` 로 맞췄다: `text_language` 값, `game_id.properties`, `worlds_text_id.json`, `locales_config.xml`, `AppLanguage.choices`. 로케일에서 언어 코드를 얻을 때는 `GameText.code` 를 쓴다(`in` 을 `id` 로 바꿔 준다).
- 스토어 등록 문구는 `store/listing/<언어>/` 에 두면 `tools/play/publish.py listing` 이 그대로 Play 에 올린다. 스토어에 아직 없는 언어는 `--add` 를 줘야(버전과 함께 올릴 때는 `upload --add-listings store/listing`) 새로 만들어진다. 아직 올리지 않을 언어의 초안은 `store/listing-drafts/` 에 둔다.

번역할 때 화면에서 걸렸던 것(2026-11-28).

- 개수가 들어가는 문장은 `game.properties` 에 복수형이 없으니 수를 뒤에 둔다("Moves: 1", "Jugadas: 1"). "1 moves" 가 되지 않게 한다.
- 식이나 이름이 들어가는 자리 앞뒤에 관사처럼 읽히는 말을 두지 않는다("no a shape" 는 a 가 관사로 읽힌다).
- 좁은 자리에 들어가는 말은 짧게 쓴다: 아래 탭 이름, 증명 화면 위 막대의 단추(`review`, `hint`), 값 조립대의 줄 이름(`tray_use_atoms`, `tray_use_ops`),
  정원 나무의 온실 이름표(`tree_greenhouse`), 손패가 비었을 때의 한 줄(`hand_empty_here`. 폭 360dp 에서 한 줄에 들어야 한다).
- 지도의 판 이름표는 한 줄이고 넘치면 "…" 로 잘린다. 종류 표시를 뗀 이름이 라틴 글자로 서른 자 남짓을 넘지 않게 한다.
- 정원 나무에서 두 월드 뒤에 열리는 월드의 둘째 줄은 `tree.after.many` 다. 값 둘(이름을 `+` 로 이은 것, 개수)을 받는다.
  한국어, 일본어, 중국어는 이름을 쓰고, 이름이 긴 영어와 스페인어는 개수를 쓴다("After 2 worlds").
- 카드 띠에는 종류와 출신이 함께 들어간다. 종류가 띠의 절반보다 길면(영어의 Theorem, Hypothesis) 출신이 아랫줄로 내려간다.
- Lean 서버가 내는 오류 원문(한국어)은 화면에서 펼쳤을 때만 보이는 참고용이다. 화면 문장은 오류 종류로 `game.properties` 에서 고른다.
