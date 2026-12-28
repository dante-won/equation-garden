# 다음 월드와 have 계획: 검증 파일

[다음 월드와 have 계획](../NEXT-WORLDS-PLAN.md)의 판과 기준 수를 확인하는 데 쓴 파일입니다.
게임 콘텐츠가 아닙니다. `lean-exp2/garden` 의 어느 파일도 바꾸지 않았고, 월드로 등록하지도 않았습니다.
Lean 은 게임과 같은 4.33.0 이고 Mathlib 은 쓰지 않았습니다.

## 들어 있는 것

| 파일 | 내용 |
| --- | --- |
| `Harness.lean` | 1.5 의 새 조작 둘의 대역. `have h := 카드 재료…`(카드에 가정과 수를 넣어 새 가정 만들기)와 `cases_or h`("또는" 가정 가르기) |
| `Order.lean` | 순서 월드 초안. 13판과 도전 3판. `le_chain_by_hand`, `add_le_add_left`, `add_le_add_by_cards` 는 판이 아니라 비교용 풀이 |
| `Parity.lean` | 짝과 홀 월드 초안. 12판과 도전 2판 |
| `Examples.lean` | 문서의 예시 문제와, 같은 문제를 지금 수로 푼 풀이 |
| `SubDef.lean` | 뺄셈의 대역. 정의와 규칙 카드 넉 장(`sub_zero`, `sub_succ`, `succ_sub_one`, `zero_sub_one`). 게임에서는 `Garden/Game.lean` 에 들어갈 내용 |
| `Sub.lean` | 뺄셈 월드 초안. 12판과 도전 3판. `rw`, `nth_rw`, `induction`, `rfl` 만 쓴다 |
| `SubOrder.lean` | 뺄셈과 순서 월드 초안. 10판과 도전 2판. 끝의 넷(`mul_sub_one`, `mul_sub`, `dvd_sub`, `dvd_cancel_by_sub`)은 판이 아니라 곱셈과 정수론 쪽 후보 |

판마다 한 줄이 한 수입니다. `rw`, `obtain h`, `use`, `cases x`, `induction x`, `apply … at` 은 게임의 것(`Garden.Game`, `Garden.Tactic`)을 그대로 씁니다.
새 수와 가정의 이름(`c`, `hc`, `d`, `ih`)도 게임이 붙이는 그대로입니다.

## have 대역의 뜻

`have h := c x y …` 에서 `c` 는 카드나 화살표 가정이고, 뒤의 재료는 가정이거나 수입니다.

- 재료 가운데 가정은 카드의 가정 칸에 앞에서부터 차례로 들어갑니다. 모양이 "적힌 그대로" 같아야 합니다.
- 카드의 수 칸은 넣은 가정의 모양으로 정해지면 저절로 찹니다. `have h3 := le_trans h1 h2` 는 수 칸 셋이 모두 저절로 찹니다.
- 가정만으로 정해지지 않는 수 칸은 수 재료로 앞에서부터 채웁니다. `have h := le_total a b`, `have h1 := dvd_mul_of_dvd_left h (succ n)`.
- 수 칸이 비거나 재료가 남으면 거절합니다. 새 가정이 한 줄 늘고 재료로 쓴 가정은 남습니다.

## 뺄셈 대역의 뜻

`SubDef.lean` 은 게임의 덧셈과 같은 방식으로 뺄셈을 정의합니다. 몸체를 드러내지 않아서(`module` 파일의 보통 `def`) 판에서는 규칙 카드 넉 장으로만 뺄셈을 다룹니다.
뺄 것이 모자라면 0 에서 멈추고(Lean 의 `Nat.sub` 와 같은 값), 새 함수 `pred` 는 만들지 않았습니다. 하나 빼기 `a - 1` 이 그 자리를 맡습니다.
규칙 카드는 정의에서 `rfl` 로 나옵니다. 이 파일만 `module` 이고 `import all Garden.Game` 으로 게임의 숫자 정의를 들여다봅니다.

데스크톱 Lean 의 `have` 는 이 줄을 받지 않습니다(카드의 수 칸이 드러난 인자라서). 그래서 이 폴더의 파일은 `Harness.lean` 없이는 빌드되지 않습니다.

## 다시 돌리는 방법

`lean-exp2/garden` 을 먼저 빌드한 뒤, 이 폴더에서 파일을 차례로 검사합니다. 오류가 없으면 아무것도 찍히지 않습니다.

```sh
source ~/.elan/env
cd lean-exp2/garden && lake build
GARDEN="$(lake env printenv LEAN_PATH)"
cd ../../docs/next-worlds
mkdir -p /tmp/next-worlds
for f in Harness Order Parity Examples SubDef Sub SubOrder; do
  LEAN_PATH="$GARDEN:/tmp/next-worlds" lean -R . -o /tmp/next-worlds/$f.olean $f.lean
done
```

게임의 `rfl`, `exact`, `apply` 는 "적힌 그대로"만 맞춥니다. 같은 세기로 보려면 판의 `rfl`, `exact …`, 목표에 대는 `apply …` 앞에 `with_reducible` 을 붙인 사본을 만들어 같은 방법으로 검사합니다.
2026-11-28 에 그렇게 해서 `Order.lean`, `Parity.lean`, `Sub.lean`, `SubOrder.lean` 이 통과했습니다.

## 확인하지 못한 것

- 게임 서버의 규칙 검사(`export-content`)는 돌리지 못했습니다. 두 조작과 뺄셈이 엔진에 없습니다. 기준 수는 조작을 만든 뒤 다시 셉니다.
- 「정돈」 한 수, 추천 카드 봇, 더 짧은 풀이 탐색(`par_search.py`)도 같은 까닭으로 돌리지 못했습니다.
- 힌트 문구는 없습니다.
