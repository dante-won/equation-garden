# garden — 등식 정원의 Lean 패키지

Lean 4.33.0 고정(`lean-toolchain`). Mathlib은 쓰지 않습니다.

## 파일

| 파일 | 내용 | 앱에 `.olean`으로 실림 |
| --- | --- | --- |
| `Garden/Game.lean` | `MyNat`, 덧셈·곱셈·거듭제곱, 규칙 카드(정의), 게임용 `rw`(자동 `rfl` 없음)·`induction`·`nth_rw`, `StageData` | 예 |
| `Garden/World/Intro.lean` | 입문 월드 5판(`rfl`, 가정으로 `rw`, `←`). 카드를 주지 않음 | 예 |
| `Garden/World/Seed.lean` | 씨앗 월드 5판(규칙 카드를 받고 `add_one` 하나를 증명) | 예 |
| `Garden/World/Addition.lean` | 덧셈 월드 11판(4판은 `nth_rw`, 보스 뒤의 `add.tidy` 는 「정돈」 연습 판)과 도전 5판 | 예 |
| `Garden/World/Multiplication.lean` | 곱셈 월드 13판과 도전 5판(`pow.10`, `pow.11` 은 거듭제곱에서 옮겨 온 판) | 예 |
| `Garden/World/Power.lean` | 거듭제곱 월드 15판과 도전 5판 | 예 |
| `Garden/World/Implication.lean` | 함의 숲 월드 13판과 도전 5판(`exact`, `rw … at`, `intro`, `apply`) | 예 |
| `Garden/World/Cancel.lean` | 소거 월드 11판과 도전 4판(`contradiction`, `cases`) | 예 |
| `Garden/World/Inequality.lean` | 부등식 월드 14판과 도전 5판(`use`, `obtain`, `left`, `right`)과 `≤` 의 정의 | 예 |
| `Garden/World/Integer.lean` | 정수론 월드 12판과 도전 5판. `∣` 의 정의. 새 조작은 없고, 가정이 둘인 카드를 목표에 대어 목표를 쪼갠다 | 예 |
| `Garden/World/Canopy.lean` | 우듬지 월드 9판과 도전 3판. 거듭제곱·부등식·정수론의 카드를 섞어 쓴다. 새 조작은 없다 | 예 |
| `Garden/Content.lean` | 월드 목록 `Garden.worlds`. 서버가 불러오는 유일한 모듈 | 예 |
| `Garden/StageCmd.lean` | `Stage` 명령. 콘텐츠를 컴파일할 때만 쓰임 | 아니오 |
| `Garden/Catalog.lean` | 스테이지 검사와 `worlds.json` 생성 | 아니오 |
| `Garden/Server.lean`, `Main.lean` | 상주 서버 `garden-server`. 요청 처리와 증명 상태 보관 | 아니오 |
| `Garden/Server/Types.lean` | 설정, 오류 형식, 규칙 묶음, 파서 도우미 | 아니오 |
| `Garden/Server/Tree.lean` | 목표와 가정의 식 트리(`tree`, `path`) | 아니오 |
| `Garden/Server/Rules.lean` | 두 겹 규칙 검사(실행 전 `preCheck`, 실행 후 `postCheck`) | 아니오 |
| `Repl.lean` | PC용 `garden-repl`. 인자 없이 `lake exe garden-repl`로 뜸 | 아니오 |
| `Export.lean` | `export-content` 실행 파일 | 아니오 |

"예"인 파일은 반드시 `module`과 `prelude`로 시작하고 `Init`의 몇 개 모듈만 가져옵니다.
`import Lean`이나 `import Init`을 넣으면 앱에 실을 데이터가 수십 MB 늘어납니다.
`Garden/StageCmd.lean`은 `Lean`을 가져오지만, 월드 파일이 `public` 없이 `import`하므로
앱이 불러오는 목록에는 들어가지 않습니다. `tools/make_data.py`가 찍는 모듈 목록으로 확인할 수 있습니다.

## 자주 쓰는 명령

```sh
lake build                    # garden-server, garden-repl, export-content
lake exe garden-repl          # PC에서 JSON 줄로 서버와 대화 (루트와 contentVersion을 스스로 찾음)
lake exe export-content       # 모든 스테이지 검사 + export/worlds.json, export/REPORT.md
python3 tools/session.py .lake/build/bin/garden-server \
  --root "$(lean --print-libdir)" --root .lake/build/lib/lean      # 서버 회귀 (problems: 0)
python3 tools/par_search.py .lake/build/bin/garden-server \
  --root "$(lean --print-libdir)" --root .lake/build/lib/lean      # 기준 수보다 짧은 풀이 탐색
```

```sh
# 레벨 점검: 판마다 분기 수, 「정돈」 한 수 클리어, 기준 수보다 짧은 풀이 → docs/level-audit/REPORT.md, report.json
python3 tools/level_audit.py -- .lake/build/bin/garden-repl     # 등식 48판에 14분쯤 (4코어). 거듭제곱의 「정돈」 점검이 대부분. 함의 숲과 값 제시 시험장은 "모델 밖"으로 적힌다
python3 tools/engine_audit.py -- .lake/build/bin/garden-repl    # 가정을 다루는 판(함의 숲)을 서버에 물어 가며 탐색 → ENGINE-AUDIT.md
python3 tools/engine_audit.py --stage implication.6 --seconds 300 --no-tidy --out /tmp/audit -- .lake/build/bin/garden-repl
python3 tools/level_audit.py --stage mul.3                      # Lean 없이 분기 수와 최단 수만 (「정돈」 점검은 빠짐)
# 새 월드의 판만 다시 재서 있던 리포트에 끼워 넣기. 앞쪽 판이나 카드를 고쳤으면 다른 판의 손패도 달라지니 --stage 없이 전부 돌린다
python3 tools/level_audit.py --merge --stage canopy.1 --stage canopy.2 -- .lake/build/bin/garden-repl
```

`level_audit.py`는 카드로 둘 수 있는 수를 Python 모델로 탐색하고, 서버를 주면 모범 풀이의 모든 자리에서 모델과 Lean이
같은 수 목록을 내는지 대조합니다. 스테이지를 고친 뒤 `export-content` 다음에 돌리세요. 모델의 한계는 파일 머리말에 있습니다.

Python 모델은 등식을 바꿔 쓰는 수만 압니다. `exact`, `intro`, `apply`, `rw … at`, `contradiction`, `cases`, `obtain`, `left`, `right`가 나오는 판은 `engine_audit.py`가 맡습니다.
둘 수 있는 수 목록을 서버의 `applicableCards`(`all:true`)에서 받고 모든 수를 서버가 실제로 실행하므로 모델과 Lean이 어긋날 일이
없지만, 그만큼 느립니다(판 하나에 몇 초에서 몇 분). 탐색이 `--seconds` 안에 끝나지 않은 판은 리포트에 그렇게 적힙니다.

```sh
# golden과 스테이지 녹화가 지금 서버 출력과 같은지 확인 (problems: 0). --check를 빼면 다시 녹화
python3 ../../protocol/tools/record_golden.py --check \
  --worlds export/worlds.json ../../protocol .lake/build/bin/garden-repl
```

`export/worlds.json`과 `export/REPORT.md`는 생성물이지만 git에 넣습니다. 앱 쪽이 Lean 없이도
읽을 수 있어야 하기 때문입니다. 스테이지를 고치면 `lake exe export-content`를 다시 돌려 함께 커밋하세요.

## 스테이지 쓰는 법

```lean
Stage "add.1" "0이 앞에 와도" theorem par: 4
  teaches: "귀납법 (induction)"
  tactics: ["induction"]          -- 들어갈 때 열리는 택틱 카드 (생략 가능)
  cards: [add_zero]               -- 들어갈 때 받는 규칙 카드 (생략 가능)
  hints: "살짝 미는 말" "어떤 카드인지" "다음 수 그대로"
  -- tidy_slots: 3                보스: 깨면 「정돈」 슬롯 수
  -- unlocks: ["mul"]             보스: 깨면 열리는 월드
  -- no_card                      깨도 정리 카드를 주지 않는 판
  -- tidy_locked                  「정돈」을 쓸 수 없는 판 (no_card 뒤에)
  -- use_nums: ["0", "1"]         use 의 숫자 칩 (tidy_locked 뒤에. 생략하면 월드의 것)
  -- use_ops: ["+", "succ"]       use 의 연산 칩 (use_nums 뒤에. 생략하면 월드의 것)
  theorem zero_add (n : MyNat) : 0 + n = n := by
    induction n
    rw [add_zero]
    rfl
    rw [add_succ]
    rw [ih]
    rfl
```

- 종류는 `theorem`, `practice`, `boss`, `challenge`입니다. 도전 판은 기준 수 바로 뒤에 난이도를 적습니다:
  `challenge par: 6 difficulty: 2`(1에서 3). 도전 판에 난이도가 없거나 다른 종류에 난이도가 있으면 `export-content` 가 막습니다.
- 증명은 **한 줄에 한 수**, 앱이 보내는 문자열 그대로 씁니다. `rw`에는 규칙을 하나만 넣습니다.
  이 줄들이 그대로 `worlds.json`의 `solution`이 됩니다.
- 게임의 `rw`는 바꿔 쓰기만 합니다(`Garden/Game.lean`의 `macro_rules`가 `rewrite`로 바꿈). Lean 기본 `rw`처럼
  끝에 `rfl`을 시도하지 않으므로, 양변이 같아진 목표는 따로 `rfl` 한 줄로 닫습니다. `rfl`도 한 수입니다.
- `induction n`은 새 수를 `k`, 귀납 가정을 `ih`로 부릅니다. 목표가 둘로 갈라져도 줄을 들여 쓰지 않고
  이어서 씁니다. 서버처럼 언제나 첫 목표에 적용됩니다.
- `use t`는 "…인 수가 있다" 꼴의 목표에 수 `t`를 내밉니다(`Garden/Game.lean`의 `macro`가 `refine ⟨t, ?_⟩`로 바꿈).
  값을 넣기만 하고 남은 목표를 닫지 않으므로 그 뒤의 `rfl`도 따로 한 수입니다. 값에는 화면의 수 변수, 숫자,
  그 판의 연산 칩만 씁니다. 칩은 월드의 `useNums`/`useOps`(기본 `0 1 2`, `+ * succ`)이고 스테이지에서 바꿀 수 있습니다.
  이름이 글자인 연산(`succ`)은 값 앞에 붙고, 기호(`+`)는 두 값 사이에 놓입니다.
- 새 스테이지는 그 월드의 `World.<id>` 목록에도 넣어야 합니다. 새 월드는 `Garden/World/`에 파일을 만들고
  `Garden/Content.lean`의 import와 `Garden.worlds`에 한 줄씩 더합니다.

## export-content가 검사하는 것

서버와 같은 방식으로 환경을 불러와(`Garden.Content`의 공개 부분만) 모범 풀이를 서버의 `runTactic`과
같은 코드로 한 줄씩 다시 실행합니다. 파일 안에서 컴파일될 때보다 엄격합니다.

1. 줄마다 택틱 카드가 그 시점에 열려 있는지(`tactic_locked`), 쓴 이름이 손에 든 카드이거나
   화면의 가정인지(`card_not_owned`). 손패는 본줄기를 순서대로 깼다고 보고 계산합니다.
2. 끝난 증명이 커널을 통과하는지, 증명 항에 손에 없는 정리가 들어 있지 않은지.
3. 수의 개수가 `par`와 같은지. `rw` 규칙 하나가 한 수, 그 밖의 택틱 한 번이 한 수입니다.
4. 힌트가 세 개인지, 스테이지 id가 겹치지 않는지.
5. 게임의 `rfl`이 `a + 0 = a`, `1 + 1 = 2`, `2 = succ 1` 등을 닫지 못하는지
   (`rfl`, `with_reducible rfl`, `exact rfl`, `decide` 각각).
6. 모범 풀이의 `rw`/`nth_rw` 줄이 목표를 닫지 않는지(게임 `rw`가 바꿔 쓰기만 한다는 보증).
7. 모든 카드에 카드 사전 쪽(`about`, `example`)이 있는지, 그리고 예시를 Lean으로 실제로 돌려
   `before`에 `tactic`을 두면 `after`가 되는지. 쪽은 `Garden/Catalog.lean`의 `cardPages`에 씁니다.

8. 모범 풀이의 `use` 줄이 그 판의 칩만으로 만들 수 있는 값인지(숫자도 칩에 있는 것만), 그리고 `use`가
   목표를 닫지 않는지. 게임의 `rfl`이 `a ≤ a`, `a ≤ a + b`를 바로 닫지 못하는지도 5번과 함께 봅니다.

하나라도 어긋나면 종료 코드 1로 끝나고 파일을 쓰지 않습니다. `tools/build-android.sh`도 이 검사를 먼저 돌립니다.

`contentVersion`은 `worlds.json`에서 그 필드를 뺀 나머지를 FNV-1a 64비트로 해시한 16자리 16진수입니다.
`make_data.py --worlds export/worlds.json`이 같은 값을 `gardendata.zip`의 `MANIFEST.json`에 적습니다.

## 지금 상태 (2026-11-27, PC Linux x86_64에서 확인)

- 소거 9판(`Garden/World/Cancel.lean`)이 더해져 모두 74판이 통과합니다. `contentVersion`은 `c835fcfda5f8709c`입니다.
  새 수는 `contradiction`과 `cases`입니다. `contradiction`은 가정에 `False`가 글자 그대로 있을 때만 닫는 게임 판이고
  (`Garden/Tactic.lean`의 `evalContradiction`, 서버가 직접 부릅니다), `cases n`은 `0`과 `succ d`로 나눕니다(`Garden/Game.lean`).
  `nth_rw n [c] at h`도 받습니다. 규칙 카드 `succ_ne_zero`는 `Garden/Game.lean`에 있습니다.
- 아래 항목은 그 전(65판, `473e312c54f41111`)의 기록입니다.

- 함의 숲 11판(`Garden/World/Implication.lean`)이 더해져 모두 41판이 통과합니다. `contentVersion`은 `4088af8d4980ea30`입니다.
  새 수는 `exact`, `rw … at`, `intro`, `apply`, `apply … at`이고, `apply … at`은 게임 패키지가 정의합니다(`Garden/Tactic.lean`).
  규칙 카드 `succ_inj`, `zero_ne_succ`는 `Garden/Game.lean`에 있습니다.
- 아래 항목은 그 전(30판, `25bbda261c4e310c`)의 기록입니다.

- 입문 5판, 씨앗 5판, 덧셈 9판, 도전 1판(`add.c1`, 2 + 3 = 5), 곱셈 10판, 거듭제곱 17판, 도전 1판(`pow.c1`, 완전제곱)
  모두 48판이 통과합니다. 결과는 `export/REPORT.md`. `contentVersion`은 `a0bff86d16f44348`입니다.
- 게임 `rw`가 `rfl`을 하지 않게 바뀌어 기준 수가 늘었습니다(닫는 `rfl` 한 수씩). 기준 수는 모두 이 서버로 다시 셌습니다.
- `tools/level_audit.py`로 도전 `pow.c1`을 뺀 47판은 기준 수보다 짧은 풀이가 없음을 끝까지 확인했습니다(카드로 둘 수 있는 수, 겹친 귀납법 제외).
  `pow.c1`(13수)은 시간 한도에서 끊겼습니다.
  이 점검에서 도전 `add.c1`의 6수 풀이가 나와 기준 수를 9에서 6으로 낮췄고, 곱셈 보스 `mul.10`은 「정돈」 2수에 끝나서
  `tidy_locked`로 잠갔습니다. 결과는 `docs/level-audit/REPORT.md`에 있습니다.
- 곱셈의 규칙 카드 `mul_zero`, `mul_succ`와 거듭제곱의 `pow_zero`, `pow_succ`는 `Garden/Game.lean`에,
  허용 상수(`MyNat.mul`, `HMul.hMul`, `MyNat.pow`, `HPow.hPow` 등)는 `Server/Rules.lean`의 `baseConstants`에 있습니다.
- arm64 빌드와 기기 실행은 이 변경으로는 해 보지 않았습니다. `libgarden.so`와 `gardendata.zip`은
  `tools/build-android.sh`로 다시 만들어야 `contentVersion`이 맞습니다.

## 4단계에서 된 것 (게임 서버)

- 요청 6종(`start`, `openLevel`, `runTactic`, `applicableCards`, `checkStatement`, `registerTheorem`)과
  `release`, `ping`, `stats`, `modules`, `shutdown`. 모양은 `protocol/PROTOCOL.md`가 기준입니다.
- 규칙 검사는 두 겹입니다. 실행 전에는 택틱 카드와 손패를 보고(`tactic_locked`, `card_not_owned`),
  증명이 끝나면 증명 항에 든 상수를 하나씩 봅니다. `decide`, `simp`, `exact?`, `omega`, `Nat` 정리로 돌아가는
  길이 여기서 막힙니다. `export-content`의 스테이지 검사도 같은 코드(`openState`, `runStep`)를 씁니다.
- 한 수의 한도는 하트비트 20000(천 단위), 「정돈」 2000, 벽시계 3초입니다. 정상적인 수는 0.05–0.15 정도를 씁니다.
  `--max-heartbeats`, `--tidy-heartbeats`, `--timeout-ms`로 바꿉니다.
- 게임의 `rfl`은 서버가 `with_reducible rfl`로 바꿔 실행합니다.
- `contradiction`은 제한판을 따로 만들지 않았습니다. 숫자 `0`의 정의가 가려져 있어 `0 = succ a`에서는 실패하고,
  `MyNat.zero = succ a`처럼 날것으로 쓴 경우는 실행 후 검사가 `False.elim`과 `noConfusion`을 잡습니다.
- `start`에는 contentVersion이 필요합니다. `garden-repl`은 `Catalog`에서 계산하고, `garden-server`는
  `--content-version`이나 루트 근처의 `MANIFEST.json`에서 읽습니다.

## 뒤 단계로 넘기는 메모

- 11단계(부등식 월드)에서는 `Rules.lean`의 `baseConstants`와 `tacticConstants`에 `Ne`, `False.elim`,
  `casesOn` 등을 그 택틱 카드와 함께 넣어야 합니다. 지금은 넣지 않았으므로 그런 증명은 거절됩니다.
- `∃` 표기는 지금의 최소 import에 없습니다. 사용자 정리에서 쓰게 하려면 import를 늘려야 합니다.
- arm64 빌드는 이 변경으로 해 보지 않았습니다. `tools/build-android.sh`는 `Garden/**.lean`을 통째로 잡으므로
  새 파일 셋은 따라 들어갑니다.
- `←`는 입문 4판(`rewrite_back`)에서 가정으로 가르칩니다. 목표에 `a`가 없고 `b`만 있어 정방향으로는 맞지 않습니다.
- `nth_rw`는 기준 수로 강제할 수 없습니다. 이 대수의 바꿔 쓰기는 모두 되돌릴 수 있어서, 한 자리만 바꾸는 풀이가 있으면
  `rw`만 쓰는 풀이도 그보다 길지 않게 만들 수 있습니다. 덧셈 4판은 힌트와 화면(맞는 자리가 여러 곳이면 빛나고 탭해서 고름)으로 가르칩니다.

## 값 제시(`use`)와 시험장 (feature-use 브랜치)

- 서버는 첫 목표가 수를 물으면 `witness`(빈칸 식과 칩 목록)를 붙이고, `runTactic`의 `preview`로 "적용하면 바뀔 목표"를
  상태를 만들지 않고 알려 줍니다. 값 문법은 `Server/Rules.lean`의 `valueProblem`이 봅니다. 자세한 것은 `protocol/PROTOCOL.md`.
- `a ≤ b`는 `∃ c, a + c = b`로 정의했습니다(`Garden/World/Inequality.lean`, 부등식 월드 설계의 방향). 정의와 인스턴스가
  `@[reducible]`이라 `use`와 `witness`가 정의를 펴서 `∃`를 찾습니다.
- 시험장 `uselab`은 부등식 월드가 들어오면서 지웠습니다. `≤` 의 정의와 `use` 카드는 `inequality.1`이 줍니다.
- 이 6판을 더해 36판이 통과하고 `contentVersion`은 `3daf9851967129eb`입니다. `tools/level_audit.py`는 `use`를 모델에 두지 않아
  이 판들을 "모델 밖"으로 건너뜁니다.
