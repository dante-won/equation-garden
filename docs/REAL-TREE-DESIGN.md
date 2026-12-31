# 실수 나무

2026-12-30 에 첫 묶음을 만들었다. 정원의 여덟째 나무다. 첫 묶음은 월드 셋이다: "크기 비교"(`less`, 22판), "양수와 곱"(`posit`, 21판), "절댓값"(`abs`, 16판).
Mathlib 는 쓰지 않는다. 같은 날 둘째 묶음으로 "극한"(`limit`, 14판)과 "극한의 법칙"(`limlaw`, 14판)을 더했다(8절).
뒤에 연속과 미분의 정의가 이어지고, 미적분 나무는 이 나무 위에서 다시 짠다(9절).

## 1. 왜 세웠나

미적분 나무는 미분 `D` 의 규칙 여섯을 규칙 카드로 그냥 준다(`docs/CALCULUS-TREE-DESIGN.md`). 규칙 카드는 공리와 정의만 주고 정리는 판에서 증명해 얻는다는 기준(2026-12-30)에 맞지 않는다.
미분의 규칙을 증명해 얻으려면 미분을 극한으로 정의해야 하고, 극한에는 크기를 견주는 말(`<`)과 절댓값이 있어야 한다. 이 나무가 그 바닥이다.
꼼수는 쓰지 않는다. 판의 문장과 증명은 순서가 있는 체에서 참인 그대로이고, 정의는 교과서의 것이다.

## 2. 수는 대수 나무의 `R` 그대로다

실수를 새 종류로 만들지 않았다. 대수 나무의 환 `Rng.R` 에 순서를 더했다. 나무 `real` 은 대수 나무와 손패를 함께 쓴다(`hand := "algebra"`).

- 대수 나무에서 얻은 카드(`add_comm`, `neg_mul_neg`, `mul_inv`, `zero_ne_one` …)를 그대로 들고 들어온다. 덧셈과 곱셈의 사실을 다시 증명하지 않는다.
- 여는 조건은 체 월드의 보스(`field.12`)다. 역수와 `0 ≠ 1` 이 체 월드에서 오기 때문이다. 판은 그 앞의 본줄기가 주는 카드만 쓴다.
- 이 나무에서는 그 수를 실수라고 부른다. 쓰는 것은 순서가 있는 체의 성질뿐이다. 완비성(위로 막힌 집합의 가장 작은 위끝)은 연속과 최대, 최소를 다룰 때까지 필요하지 않다.
- 묶는 말의 종류 이름은 대수 나무와 같이 "환의 원소"로 보인다. "실수"로 바꿔 보이는 것은 뒤로 미뤘다.

`R` 의 실제 모형(`Garden.RingData` 의 인스턴스)은 유리수 `Rat` 로 바꿨다. 예전의 `Bool` 모형에는 순서를 줄 수 없다.
확률 나무의 사건은 그대로 `Bool` 이고, 확률은 `0` 과 `1` 인 유리수로 읽는다. 모형은 공리가 서로 어긋나지 않음을 보이는 데만 쓰이고 판에는 드러나지 않는다.

## 3. 규칙 카드와 정의 카드

규칙 카드는 순서의 공리 다섯뿐이다.

| 카드 | 문장 | 받는 판 |
| --- | --- | --- |
| `lt_trans` | `a < b → b < c → a < c` | 크기 비교 1 |
| `lt_irrefl` | `a < a → False` | 크기 비교 2 |
| `lt_trichotomy` | `a < b ∨ a = b ∨ b < a` | 크기 비교 9 |
| `add_lt_add_right` | `a < b → a + c < b + c` | 크기 비교 11 |
| `mul_pos` | `0 < a → 0 < b → 0 < a * b` | 양수와 곱 1 |

정의 카드는 넷이다. 새 기호가 무엇의 줄임말인지 말할 뿐이다.

| 카드 | 문장 | 받는 판 |
| --- | --- | --- |
| `le_def` | `a ≤ b ↔ a < b ∨ a = b` | 크기 비교 4 |
| `half_def` | `half = (1 + 1)⁻¹` | 양수와 곱 14 |
| `abs_of_nonneg` | `0 ≤ a → abs a = a` | 절댓값 1 |
| `abs_of_neg` | `a < 0 → abs a = -a` | 절댓값 3 |

`0 < 1`, 음수를 곱하면 뒤집힌다, 제곱은 음수가 아니다, 삼각부등식 같은 익숙한 사실은 모두 판에서 증명해 얻는다.

## 4. 새 기호를 여닫는 방법

- `a ≤ b` 는 `a < b ∨ a = b` 의 줄임말이다(`@[reducible]`). 새 택틱은 없다. `rw [le_def]` 로 풀고, 목표에서는 `left`/`right`, 가정에서는 `cases` 를 쓴다.
- `abs` 는 값 앞에 붙는 연산 칩이다(`succ` 와 같은 자리). 절댓값을 다루는 길은 늘 같다: `le_or_lt 0 a` 로 가르고 갈래마다 정의 카드로 `abs` 를 벗긴다.
- `half` 는 숫자 칩이다. 나눗셈 없이 양수를 둘로 나누는 데 쓴다(`a * half + a * half = a`). 극한에서 허락된 차이를 반씩 나눌 때 쓴다.
- 「수식 예쁘게 보기」에서는 `abs a` 를 `|a|`, `half` 를 `½` 로 적는다(`Notation.kt`). 보통 표기는 Lean 이 적는 그대로다.
- 개념 팁 다섯이 처음 나오는 판에서 뜬다: 작다(크기 비교 1), 작거나 같다(4), 양수와 음수(양수와 곱 1), 반(14), 절댓값(절댓값 1).

## 5. 부호도 되는 `-` 칩

`have` 의 수 칸에 `-a` 를 넣어야 하는 판이 있다(크기 비교 13: `a < 0` 의 양변에 `-a` 를 더한다). 값 조립대의 `-` 는 두 값 사이에만 놓였다.
계산기처럼 고쳤다. 이 나무의 `-` 칩은 빈칸에서 누르면 부호가 되고(`-☐`), 다 찬 값 뒤에서 누르면 뺄셈이 된다(`a - ☐`). `-a + -b` 는 `-`, `a`, `+`, `-`, `b` 로 만든다.

| 곳 | 한 것 |
| --- | --- |
| 월드의 `useOps` | `"neg"` 를 적는다. 칩으로는 오지 않는다 |
| `Garden/Server/Types.lean` 의 `useOpChips` | `neg` 가 있는 판의 `-` 칩을 `kind: "sign"` 으로 보낸다 |
| `Garden/Server/Rules.lean` 의 `valueProblem` | `neg` 가 있는 판에서만 값의 `-a` 를 받는다 |
| `UseValue.sign`, `HaveSlots.sign` | 빈칸이면 부호, 아니면 뺄셈 |

자연수의 판에는 `neg` 가 없어서 예전과 같다. 대수 나무의 다른 월드에도 아직 적지 않았다(녹화를 다시 떠야 한다).

## 6. 판 목록

"기준" 은 모범 풀이의 수다.

### 크기 비교 (본줄기 19, 도전 3)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 작다 | `lt_chain` | `∀ (a b c d : R), a < b → b < c → c < d → a < d` | 3 |
| 2 | 서로 작을 수는 없다 | `lt_asymm` | `∀ (a b : R), a < b → b < a → False` | 3 |
| 3 | 작으면 다르다 | `ne_of_gt` | `∀ (a b : R), a < b → b ≠ a` | 4 |
| 4 | 작거나 같다 | `le_of_lt` | `∀ (a b : R), a < b → a ≤ b` | 3 |
| 5 | 연습: 같아도 된다 | `le_refl` | `∀ (a : R), a ≤ a` | 3 |
| 6 | 작거나 같다와 작다를 잇기 | `lt_of_le_of_lt` | `∀ (a b c : R), a ≤ b → b < c → a < c` | 6 |
| 7 | 연습: 순서를 바꿔 잇기 | `lt_of_lt_of_le` | `∀ (a b c : R), a < b → b ≤ c → a < c` | 6 |
| 8 | 작거나 같다를 잇기 | `le_trans` | `∀ (a b c : R), a ≤ b → b ≤ c → a ≤ c` | 7 |
| 9 | 셋 중 하나 | `le_or_lt` | `∀ (a b : R), a ≤ b ∨ b < a` | 11 |
| 10 | 양쪽에서 작거나 같으면 | `le_antisymm` | `∀ (a b : R), a ≤ b → b ≤ a → a = b` | 6 |
| 11 | 양변에 더하기 | `add_lt_add_left` | `∀ (a b c : R), a < b → c + a < c + b` | 4 |
| 12 | 부등식끼리 더하기 | `add_lt_add` | `∀ (a b c d : R), a < b → c < d → a + c < b + d` | 4 |
| 13 | 음수의 반대수는 양수 | `neg_pos_of_neg` | `∀ (a : R), a < 0 → 0 < -a` | 4 |
| 14 | 연습: 양수의 반대수는 음수 | `neg_neg_of_pos` | `∀ (a : R), 0 < a → -a < 0` | 4 |
| 15 | 차가 양수 | `sub_pos` | `∀ (a b : R), a < b → 0 < b - a` | 4 |
| 16 | 연습: 차가 양수이면 | `lt_of_sub_pos` | `∀ (a b : R), 0 < b - a → a < b` | 4 |
| 17 | 반대수를 붙이면 뒤집힌다 | `neg_lt_neg` | `∀ (a b : R), a < b → -b < -a` | 9 |
| 18 | 작거나 같다의 양변에 더하기 | `add_le_add_right` | `∀ (a b c : R), a ≤ b → a + c ≤ b + c` | 7 |
| 19 | 보스: 작거나 같다끼리 더하기 | `add_le_add` | `∀ (a b c d : R), a ≤ b → c ≤ d → a + c ≤ b + d` | 6 |
| c1 | 도전: 작거나 같으면 클 수 없다 | `not_lt_of_le` | `∀ (a b : R), a ≤ b → b < a → False` | 3 |
| c2 | 도전: 다르면 작거나 크다 | `lt_or_gt_of_ne` | `∀ (a b : R), a ≠ b → a < b ∨ b < a` | 9 |
| c3 | 도전: 두 배끼리 견주기 | `lt_of_double_lt` | `∀ (a b : R), a + a < b + b → a < b` | 10 |

### 양수와 곱 (본줄기 19, 도전 2)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 양수끼리 곱하면 | `mul_pos_three` | `∀ (a b c : R), 0 < a → 0 < b → 0 < c → 0 < a * b * c` | 3 |
| 2 | 양수를 곱해도 그대로 | `mul_lt_mul_left` | `∀ (a b c : R), 0 < c → a < b → c * a < c * b` | 5 |
| 3 | 연습: 뒤에 곱하기 | `mul_lt_mul_right` | `∀ (a b c : R), 0 < c → a < b → a * c < b * c` | 5 |
| 4 | 0은 1보다 작다 | `zero_lt_one` | `0 < 1` | 11 |
| 5 | 연습: 2는 양수 | `zero_lt_two` | `0 < 1 + 1` | 4 |
| 6 | 연습: 1을 더하면 커진다 | `lt_add_one` | `∀ (a : R), a < a + 1` | 4 |
| 7 | 음수를 곱하면 뒤집힌다 | `mul_lt_mul_of_neg` | `∀ (a b c : R), c < 0 → a < b → c * b < c * a` | 8 |
| 8 | 제곱은 음수가 아니다 | `mul_self_nonneg` | `∀ (a : R), 0 ≤ a * a` | 14 |
| 9 | 0 이상인 수를 곱하기 | `mul_le_mul_left` | `∀ (a b c : R), 0 ≤ c → a ≤ b → c * a ≤ c * b` | 14 |
| 10 | 연습: 0 이상끼리 곱하면 | `mul_nonneg` | `∀ (a b : R), 0 ≤ a → 0 ≤ b → 0 ≤ a * b` | 3 |
| 11 | 작거나 같다끼리 곱하기 | `mul_le_mul` | `∀ (a b c d : R), a ≤ b → c ≤ d → 0 ≤ a → 0 ≤ d → a * c ≤ b * d` | 6 |
| 12 | 양수의 역수 | `mul_inv_of_pos` | `∀ (a : R), 0 < a → a * a⁻¹ = 1` | 3 |
| 13 | 양수의 역수는 양수 | `inv_pos` | `∀ (a : R), 0 < a → 0 < a⁻¹` | 15 |
| 14 | 반 | `half_pos` | `0 < half` | 3 |
| 15 | 연습: 반 둘은 하나 | `two_halves` | `half + half = 1` | 5 |
| 16 | 반과 반을 더하면 | `half_add_half` | `∀ (a : R), a * half + a * half = a` | 4 |
| 17 | 연습: 양수의 반은 양수 | `mul_half_pos` | `∀ (a : R), 0 < a → 0 < a * half` | 3 |
| 18 | 둘보다 작은 양수 | `exists_lt_both` | `∀ (a b : R), 0 < a → 0 < b → ∃ e, 0 < e ∧ ∀ (y : R), y < e → y < a ∧ y < b` | 20 |
| 19 | 보스: 양수끼리의 부등식을 곱하기 | `mul_lt_mul` | `∀ (a b c d : R), a < b → c < d → 0 < a → 0 < c → a * c < b * d` | 5 |
| c1 | 도전: 사이에 있는 수 | `exists_between` | `∀ (a b : R), a < b → ∃ c, a < c ∧ c < b` | 11 |
| c2 | 도전: 역수는 뒤집힌다 | `inv_lt_inv` | `∀ (a b : R), 0 < a → a < b → b⁻¹ < a⁻¹` | 15 |

### 절댓값 (본줄기 13, 도전 3)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 절댓값 | `abs_one` | `abs 1 = 1` | 4 |
| 2 | 연습: 0의 절댓값 | `abs_zero` | `abs 0 = 0` | 2 |
| 3 | 음수의 절댓값 | `abs_neg_one` | `abs (-1) = 1` | 5 |
| 4 | 절댓값은 음수가 아니다 | `abs_nonneg` | `∀ (a : R), 0 ≤ abs a` | 10 |
| 5 | 0 이하인 수의 절댓값 | `abs_of_nonpos` | `∀ (a : R), a ≤ 0 → abs a = -a` | 8 |
| 6 | 수는 제 절댓값 이하 | `le_abs_self` | `∀ (a : R), a ≤ abs a` | 9 |
| 7 | 반대수의 절댓값 | `abs_neg` | `∀ (a : R), abs (-a) = abs a` | 20 |
| 8 | 연습: 반대수도 절댓값 이하 | `neg_le_abs` | `∀ (a : R), -a ≤ abs a` | 2 |
| 9 | 절댓값이 작다는 것 | `abs_le_of` | `∀ (a b : R), a ≤ b → -a ≤ b → abs a ≤ b` | 8 |
| 10 | 연습: 작다로도 | `abs_lt_of` | `∀ (a b : R), a < b → -a < b → abs a < b` | 8 |
| 11 | 0 이상인 수는 밖으로 | `abs_mul_of_nonneg` | `∀ (a b : R), 0 ≤ a → abs (a * b) = a * abs b` | 16 |
| 12 | 곱의 절댓값 | `abs_mul` | `∀ (a b : R), abs (a * b) = abs a * abs b` | 14 |
| 13 | 보스: 삼각부등식 | `abs_add` | `∀ (a b : R), abs (a + b) ≤ abs a + abs b` | 8 |
| c1 | 도전: 절댓값의 절댓값 | `abs_abs` | `∀ (a : R), abs (abs a) = abs a` | 2 |
| c2 | 도전: 거리는 순서를 가리지 않는다 | `abs_sub_comm` | `∀ (a b : R), abs (a - b) = abs (b - a)` | 3 |
| c3 | 도전: 절댓값이 0이면 | `eq_zero_of_abs_eq_zero` | `∀ (a : R), abs a = 0 → a = 0` | 9 |

난이도는 길이보다 발상에 둔다. 긴 판(양수와 곱 18, 절댓값 7과 11)은 갈래마다 같은 길을 되풀이하는 판이고, 발상이 필요한 판은 양수와 곱 4(`0 < 1`)와 13(역수는 양수), 도전판들이다.
새 규칙이나 정의가 나온 판 뒤에는 연습 판을 두었다.

## 7. 지도

정원 지도의 여덟째 나무다. 등불은 여덟이다. 첫 묶음의 셋이 한 줄로 서고 그 위로 극한의 둘, 곱의 극한과 연속, 미분의 정의가 이어진다(`TreeLayout.REAL_PLANNED`). 잎은 청록(`REAL_FOLIAGE`)이다.

## 8. 극한 묶음 (2026-12-30)

둘째 묶음은 월드 둘이다: "극한"(`limit`, 14판)과 "극한의 법칙"(`limlaw`, 14판). "극한"은 절댓값의 보스(abs.13)를 깨면 열리고 "극한의 법칙"은 극한의 보스를 깨면 열린다.
새 규칙 카드는 없다. 받는 것은 정의 카드 `lim_def` 하나이고 나머지 23장은 판에서 증명해 얻는다.

### 함수를 적는 방법

함수는 판의 글자다. 판 머리에 `(f g s u : R → R)` 로 두고 종류 이름은 "함수"(`kind.fn`)다. 칠판과 손패는 `f x` 를 그대로 보여 준다.
정해진 함수를 상수로 두지 않았으므로 얻는 카드는 어떤 함수에나 쓸 수 있다.
합친 함수에는 람다를 쓰지 않는다. 이름을 붙이고 가정으로 적는다: `s` 가 `f` 와 `g` 의 합이라는 것은 `hs : ∀ x, s x = f x + g x` 가 말한다.
값 칩에는 `f`, `g`, `s` 가 있고, `obtain` 은 판에 함수 글자가 있으면 수에 `f`, `g` 라는 이름을 붙이지 않는다.

### 극한의 정의

```lean
def Lim (f : R → R) (a L : R) : Prop :=
  ∀ e, 0 < e → ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → abs (f x - L) < e
```

교과서의 정의 그대로다. `x ≠ a` 가 있으므로 `a` 에서의 값은 보지 않는다(limit.7 이 이것을 쓴다).
`Lim` 은 정의 카드 `lim_def` 를 `rw` 에 올려야 풀린다. 카드의 빈칸이 풀린 식을 보여 주지 않도록 `Lim` 은 `irreducible` 로 닫아 두었다.
팁은 넷이다: 극한이라는 말(limit.1), 극한을 증명하는 순서(limit.2), 가정으로 받은 극한을 쓰는 순서(limit.7), 받은 `e` 를 반으로 나누는 요령(limlaw.1).

### 극한 (본줄기 12, 도전 2)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 극한 | `lim_use` | `∀ (f : R → R) (a L : R), Lim f a L → ∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → abs (f x - L) < 1` | 4 |
| 2 | 상수 함수의 극한 | `lim_const` | `∀ (f : R → R) (a c : R), (∀ (x : R), f x = c) → Lim f a c` | 13 |
| 3 | 연습: 그대로 내놓는 함수 | `lim_id` | `∀ (f : R → R) (a : R), (∀ (x : R), f x = x) → Lim f a a` | 11 |
| 4 | 같은 수를 더한 둘의 차 | `add_sub_add_right` | `∀ (a b c : R), a + c - (b + c) = a - b` | 7 |
| 5 | 연습: 옮긴 함수 | `lim_shift` | `∀ (f : R → R) (a c : R), (∀ (x : R), f x = x + c) → Lim f a (a + c)` | 12 |
| 6 | 거리로 누르기 | `lim_of_le` | `∀ (f : R → R) (a L : R), (∀ (x : R), abs (f x - L) ≤ abs (x - a)) → Lim f a L` | 12 |
| 7 | 다른 점에서 같은 함수 | `lim_congr` | `∀ (f g : R → R) (a L : R), Lim f a L → (∀ (x : R), x ≠ a → g x = f x) → Lim g a L` | 17 |
| 8 | 연습: 반대수끼리의 차 | `neg_sub_neg` | `∀ (a b : R), -a - -b = -(a - b)` | 4 |
| 9 | 반대 함수의 극한 | `lim_neg` | `∀ (f g : R → R) (a L : R), Lim f a L → (∀ (x : R), g x = -f x) → Lim g a (-L)` | 18 |
| 10 | 가까우면 크기도 비슷하다 | `abs_lt_add_of_sub` | `∀ (a b e : R), abs (a - b) < e → abs a < abs b + e` | 6 |
| 11 | 극한이 있으면 근처에서 갇힌다 | `lim_bound` | `∀ (f : R → R) (a L : R), Lim f a L → ∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → abs (f x) < abs L + 1` | 14 |
| 12 | 보스: 양수를 곱한 함수 | `lim_smul` | `∀ (f g : R → R) (a k L : R), 0 < k → Lim f a L → (∀ (x : R), g x = k * f x) → Lim g a (k * L)` | 29 |
| c1 | 도전: 카드로 극한 구하기 | `lim_neg_id` | `∀ (f g : R → R) (a : R), (∀ (x : R), f x = x) → (∀ (x : R), g x = -f x) → Lim g a (-a)` | 3 |
| c2 | 도전: 뒤집어 옮긴 함수 | `lim_const_sub` | `∀ (f : R → R) (a c : R), (∀ (x : R), f x = c - x) → Lim f a (c - a)` | 18 |

### 극한의 법칙 (본줄기 12, 도전 2)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 합끼리의 차 | `add_sub_add_comm` | `∀ (a b c d : R), a + b - (c + d) = a - c + (b - d)` | 10 |
| 2 | 삼각부등식으로 더하기 | `abs_add_lt` | `∀ (a b c d : R), abs a < c → abs b < d → abs (a + b) < c + d` | 4 |
| 3 | 연습: 반씩 모으기 | `abs_add_lt_of_halves` | `∀ (a b e : R), abs a < e * half → abs b < e * half → abs (a + b) < e` | 3 |
| 4 | 합의 극한 | `lim_add` | `∀ (f g s : R → R) (a L M : R), Lim f a L → Lim g a M → (∀ (x : R), s x = f x + g x) → Lim s a (L + M)` | 29 |
| 5 | 연습: 0을 빼기 | `sub_zero_right` | `∀ (a : R), a - 0 = a` | 4 |
| 6 | 0 이상인 수끼리 곱하기 | `mul_lt_mul_of_nonneg` | `∀ (a b c d : R), 0 ≤ a → a < b → 0 ≤ c → c < d → a * c < b * d` | 6 |
| 7 | 0으로 가는 함수와 갇힌 함수의 곱 | `lim_zero_mul` | `∀ (f g s : R → R) (a M : R), Lim f a 0 → (∀ (x : R), s x = f x * g x) → 0 < M → (∀ (x : R), abs (g x) < M) → Lim s a 0` | 30 |
| 8 | 연습: 작거나 같다도 뒤집힌다 | `neg_le_neg` | `∀ (a b : R), a ≤ b → -b ≤ -a` | 7 |
| 9 | 한없이 가까우면 같다 | `eq_of_abs_sub_lt` | `∀ (a b : R), (∀ (e : R), 0 < e → abs (a - b) < e) → a = b` | 16 |
| 10 | 한 점에서 둘 다 가까우면 | `abs_sub_lt` | `∀ (a b c e : R), abs (c - a) < e * half → abs (c - b) < e * half → abs (a - b) < e` | 5 |
| 11 | 가까운 다른 점 | `exists_near` | `∀ (a d : R), 0 < d → ∃ x, x ≠ a ∧ abs (x - a) < d` | 15 |
| 12 | 보스: 극한은 하나뿐 | `lim_unique` | `∀ (f : R → R) (a L M : R), Lim f a L → Lim f a M → L = M` | 24 |
| c1 | 도전: 카드로 차의 극한 구하기 | `lim_add_neg` | `∀ (f g u s : R → R) (a L M : R), Lim f a L → Lim g a M → (∀ (x : R), u x = -g x) → (∀ (x : R), s x = f x + u x) → Lim s a (L + -M)` | 3 |
| c2 | 도전: 샌드위치 정리 | `lim_squeeze` | `∀ (f g s : R → R) (a L : R), Lim f a L → Lim s a L → (∀ (x : R), f x ≤ g x) → (∀ (x : R), g x ≤ s x) → Lim g a L` | 42 |

가장 긴 판은 샌드위치 정리(limlaw.c2)이고 도전 판이다. 합의 극한(limlaw.4)과 극한의 유일성(limlaw.12)은 길지만 앞 판에서 해 본 걸음을 잇는 판이다.
발상이 필요한 판은 `e` 를 `k` 로 나눠 건네는 limit.12, 거리 자신을 `e` 로 넣는 limlaw.9, 가까운 다른 점을 만드는 limlaw.11 이다.

### 앱과 프로토콜에 더한 것

| 곳 | 내용 |
| --- | --- |
| 카드 사전의 예시 | 가정을 셋 받는 카드(`lim_add`)를 위해 셋째 가정 `hyp3` 을 더했다(`protocol/WORLDS.md`) |
| 손패의 묶음 | 문장에 `Lim` 이 있는 카드는 `lim` 묶음에 든다 |
| 식의 나무 | 함수 글자를 수에 쓴 식(`f x`)을 연산 마디로 보낸다. 자리 고르기가 그 안의 수를 집을 수 있다 |
| 서버 | `Lim` 은 카드 없이도 판에 나올 수 있는 말이다 |

## 9. 곱의 극한과 연속 묶음 (2026-12-31)

셋째 묶음은 월드 둘이다: "곱의 극한"(`limmul`, 14판)과 "연속"(`cont`, 17판). "곱의 극한"은 극한의 법칙의 보스(limlaw.12)를 깨면 열리고 "연속"은 곱의 극한의 보스(limmul.12)를 깨면 열린다.
새 규칙 카드는 없다. 받는 것은 정의 카드 `cont_def` 하나이고 나머지 27장은 판에서 증명해 얻는다.

### 곱의 극한을 얻는 길

`f x * g x - L * M` 을 `(f x - L) * g x + L * (g x - M)` 으로 나눈다(limmul.2). 앞쪽은 `g x` 의 크기가 갇혀 있어야 작아지므로 극한 월드의 `lim_bound` 로 `abs M + 1` 에 가둔다.
`e` 를 나눠 건넬 수는 양수여야 하는데 `L` 이나 `M` 은 0 일 수 있다. 그래서 `abs M + 1` 과 `abs L + 1` 로 나눈다(limmul.1 이 이 수가 양수임을 준다).
보스(limmul.12)는 `d` 를 셋 얻고 `exists_lt_three`(limmul.6)로 맞춘다. 부등식 계산은 앞 판의 카드 `abs_mul_sub_lt`(limmul.11)에 모아 두어 보스에서는 한 번에 쓴다.
보스는 44수로 이 나무에서 가장 길다. 걸음마다 앞 판에서 해 본 것이고, 발상은 limmul.1 과 limmul.11 에서 먼저 익힌다.

### 연속의 정의

```lean
def Cont (f : R → R) (a : R) : Prop := Lim f a (f a)
```

한 점에서의 연속이다. 정의 카드 `cont_def` 를 `rw` 에 올리면 `Lim f a (f a)` 로 풀린다. `Lim` 과 같이 `irreducible` 로 닫아 두었다.
연속이면 `x ≠ a` 라는 조건 없이 쓸 수 있다는 것(`cont_near`, cont.8)이 합성의 열쇠다. 안쪽 함수의 값 `f x` 가 `f a` 와 같을 수 있기 때문이다.
"같거나 다르다"(`eq_or_ne`, cont.7)는 공리로 받지 않고 순서의 공리 `lt_trichotomy` 에서 꺼낸다.

### 함수의 합성

합성도 람다 없이 이름과 가정으로 적는다: `s` 가 `f` 다음에 `g` 를 한 함수라는 것은 `hs : ∀ x, s x = g (f x)` 가 말한다.
칠판은 `g (f x)` 를 그대로 보여 준다. 합성이 처음 나오는 보스(cont.14)에서 팁 `compose` 가 뜬다.
팁은 셋이다: 곱의 극한의 길(limmul.1), 연속이라는 말(cont.1), 합성 읽는 법(cont.14).

### 곱의 극한 (본줄기 12, 도전 2)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 절댓값에 1을 더하면 양수 | `abs_add_one_pos` | `∀ (a : R), 0 < abs a + 1` | 4 |
| 2 | 곱끼리의 차 | `mul_sub_mul` | `∀ (a b c d : R), a * b - c * d = (a - c) * b + c * (b - d)` | 4 |
| 3 | 곱의 절댓값 가두기 | `abs_mul_lt` | `∀ (a b c d : R), abs a < c → abs b < d → abs (a * b) < c * d` | 5 |
| 4 | 0으로 가는 둘의 곱 | `lim_zero_mul_zero` | `∀ (f g s : R → R) (a : R), Lim f a 0 → Lim g a 0 → (∀ (x : R), s x = f x * g x) → Lim s a 0` | 32 |
| 5 | 연습: 나눴다가 곱하기 | `inv_mul_cancel_right` | `∀ (a b : R), 0 < b → a * b⁻¹ * b = a` | 6 |
| 6 | 셋보다 작은 양수 | `exists_lt_three` | `∀ (a b c : R), 0 < a → 0 < b → 0 < c → ∃ e, 0 < e ∧ ∀ (y : R), y < e → y < a ∧ y < b ∧ y < c` | 17 |
| 7 | 극한을 0으로 옮기기 | `lim_sub_const` | `∀ (f g : R → R) (a L : R), Lim f a L → (∀ (x : R), g x = f x - L) → Lim g a 0` | 17 |
| 8 | 연습: 더해서 커졌으면 양수 | `pos_of_lt_add` | `∀ (a b : R), a < a + b → 0 < b` | 4 |
| 9 | 극한이 양수이면 근처에서도 양수 | `lim_pos` | `∀ (f : R → R) (a L : R), Lim f a L → 0 < L → ∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → 0 < f x` | 18 |
| 10 | 어떤 수를 곱해도 | `lim_mul_const` | `∀ (f g : R → R) (a k L : R), Lim f a L → (∀ (x : R), g x = k * f x) → Lim g a (k * L)` | 25 |
| 11 | 곱의 차 가두기 | `abs_mul_sub_lt` | `∀ (x y L M p q B : R), abs (x - L) < p → abs y < B → abs (y - M) < q → abs (x * y - L * M) < p * B + q * (abs L + 1)` | 7 |
| 12 | 보스: 곱의 극한 | `lim_mul` | `∀ (f g s : R → R) (a L M : R), Lim f a L → Lim g a M → (∀ (x : R), s x = f x * g x) → Lim s a (L * M)` | 44 |
| c1 | 도전: 제곱 함수의 극한 | `lim_sq` | `∀ (f g : R → R) (a : R), (∀ (x : R), g x = x) → (∀ (x : R), f x = g x * g x) → Lim f a (a * a)` | 3 |
| c2 | 도전: 0으로 가는 함수에 곱하기 | `lim_zero_mul_near` | `∀ (f g s : R → R) (a M : R), Lim f a 0 → Lim g a M → (∀ (x : R), s x = f x * g x) → Lim s a 0` | 3 |

### 연속 (본줄기 14, 도전 3)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 연속 | `cont_const` | `∀ (f : R → R) (a c : R), (∀ (x : R), f x = c) → Cont f a` | 4 |
| 2 | 연습: 그대로 내놓는 함수 | `cont_id` | `∀ (f : R → R) (a : R), (∀ (x : R), f x = x) → Cont f a` | 4 |
| 3 | 연속인 둘의 합 | `cont_add` | `∀ (f g s : R → R) (a : R), Cont f a → Cont g a → (∀ (x : R), s x = f x + g x) → Cont s a` | 6 |
| 4 | 연습: 연속인 둘의 곱 | `cont_mul` | `∀ (f g s : R → R) (a : R), Cont f a → Cont g a → (∀ (x : R), s x = f x * g x) → Cont s a` | 6 |
| 5 | 연속이면 극한은 함숫값 | `lim_eq_of_cont` | `∀ (f : R → R) (a L : R), Cont f a → Lim f a L → L = f a` | 3 |
| 6 | 연습: 작으면 다르다 | `ne_of_lt` | `∀ (a b : R), a < b → a ≠ b` | 4 |
| 7 | 같거나 다르거나 | `eq_or_ne` | `∀ (a b : R), a = b ∨ a ≠ b` | 11 |
| 8 | a 자신까지 넣기 | `cont_near` | `∀ (f : R → R) (a e : R), Cont f a → 0 < e → ∃ d, 0 < d ∧ ∀ (x : R), abs (x - a) < d → abs (f x - f a) < e` | 18 |
| 9 | 연습: 더한 것을 넘기기 | `sub_le_of_le_add` | `∀ (a b c : R), a ≤ b + c → a - c ≤ b` | 4 |
| 10 | 절댓값의 차 | `abs_sub_abs_le` | `∀ (a b : R), abs a - abs b ≤ abs (a - b)` | 4 |
| 11 | 연습: 양쪽에서 | `abs_abs_sub_le` | `∀ (a b : R), abs (abs a - abs b) ≤ abs (a - b)` | 7 |
| 12 | 절댓값을 씌운 함수 | `cont_abs` | `∀ (f g : R → R) (a : R), Cont f a → (∀ (x : R), g x = abs (f x)) → Cont g a` | 21 |
| 13 | 연습: 양수는 근처에서도 양수 | `cont_pos` | `∀ (f : R → R) (a : R), Cont f a → 0 < f a → ∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → 0 < f x` | 3 |
| 14 | 보스: 연속인 함수의 합성 | `cont_comp` | `∀ (f g s : R → R) (a : R), Cont f a → Cont g (f a) → (∀ (x : R), s x = g (f x)) → Cont s a` | 23 |
| c1 | 도전: 제곱 함수는 연속 | `cont_sq` | `∀ (f g : R → R) (a : R), (∀ (x : R), g x = x) → (∀ (x : R), f x = g x * g x) → Cont f a` | 3 |
| c2 | 도전: 다항식은 연속 | `cont_poly` | `∀ (f g u s : R → R) (a c : R), (∀ (x : R), g x = x) → (∀ (x : R), u x = c) → (∀ (x : R), f x = g x * g x) → (∀ (x : R), s x = f x + u x) → Cont s a` | 5 |
| c3 | 도전: 극한을 안으로 | `lim_comp` | `∀ (f g s : R → R) (a b : R), Lim f a b → Cont g b → (∀ (x : R), s x = g (f x)) → Lim s a (g b)` | 20 |

발상이 필요한 판은 절댓값에 1을 더해 나눌 수를 만드는 limmul.1, `L` 자신을 `e` 로 넣는 limmul.9, 바깥 함수부터 거꾸로 건네는 cont.14 다.
도전 판 `lim_comp`(cont.c3)는 극한을 연속인 함수 안으로 넣는 정리이고, 다음 묶음에서 미분의 연쇄 법칙에 쓴다.

### 앱에 고친 것

| 곳 | 내용 |
| --- | --- |
| 상태 크기 한도 | 식 글자 수 한도(1200)를 목표들의 합이 아니라 목표 하나마다 센다(`StateSize`). 보스 limmul.12 는 가정이 열둘 남짓인 채로 `constructor` 가 목표를 둘로 가르는데, 합으로 세면 1283 자라서 막혔다. 목표 하나는 668 자다. 화면에는 목표를 하나씩 보이므로 하나의 크기가 기준이다 |
| 손패의 묶음 | 문장에 `Cont` 가 있는 카드도 `lim` 묶음에 든다 |
| 값 칩 | 함수 글자에 `u` 를 더했다 |
| 서버 | `Cont` 는 카드 없이도 판에 나올 수 있는 말이다 |
| 테스트 | `have` 의 둘째 수 칸이 앞에 붙는 칩으로 시작하면(`abs_abs_sub_le (f x) (f a)`, cont.12) 그 칸을 먼저 누른다. 누르지 않으면 앞 칸의 값을 감싼다. 앱은 원래 칸을 눌러 고를 수 있고, 이렇게 눌러야 하는 판은 cont.12 하나다 |

## 10. 미분의 정의 묶음 (2026-12-31)

넷째 묶음은 월드 하나다: "미분의 정의"(`der`, 본줄기 18판과 도전 3판). 연속의 보스(cont.14)를 깨면 열린다.
새 규칙 카드는 없다. 받는 것은 정의 카드 `der_def` 하나이고 나머지 18장은 판에서 증명해 얻는다.

### 미분계수의 정의

```lean
def Der (f : R → R) (a m : R) : Prop :=
  ∀ e, 0 < e → ∃ d, 0 < d ∧ ∀ x, abs (x - a) < d → abs (f x - f a - m * (x - a)) ≤ e * abs (x - a)
```

`Der f a m` 은 `a` 에서 `f` 의 미분계수가 `m` 이라는 말이다. 나눗셈과 람다 없이 적었다.
`x ≠ a` 인 곳에서 양변을 `abs (x - a)` 로 나누면 `abs ((f x - f a) / (x - a) - m) ≤ e` 이므로 "차의 몫의 극한이 `m`"이라는 교과서의 정의와 같은 말이다.
`x = a` 에서는 양변이 0 이라 조건 `x ≠ a` 를 적지 않아도 된다. 처음 계획에는 `a + h` 로 적었으나, 극한과 같은 모양(`x` 가 `a` 근처)이 되도록 `x` 로 적었다.
`Lim`, `Cont` 와 같이 정의 카드 `der_def` 를 `rw` 에 올려야 풀리고 `irreducible` 로 닫아 두었다.

### 곱의 미분을 얻는 길

곱의 오차를 세 조각으로 나눈다(`mul_der_split`, der.15): `f` 의 오차에 `g x` 를 곱한 것, `m * (x - a)` 에 `g` 의 변화를 곱한 것, `f a` 에 `g` 의 오차를 곱한 것.
첫째 조각에는 `e` 의 반을, 둘째와 셋째에는 반의 반을 건넨다. 조각마다 가두는 카드(der.10, der.16, der.17)를 먼저 얻고 `abs_add_le_three`(der.14)로 모은다.
가운데 둘에 필요한 "`g` 는 `a` 에서 연속"은 `der_cont`(der.13)가 준다. `g x` 의 크기와 `g` 의 변화는 연속 월드의 `cont_near` 로 얻는다.
보스(der.18)는 `d` 를 넷 얻어 `exists_lt_three` 와 `exists_lt_both` 로 맞춘다. 60수로 이 나무에서 가장 길다. 걸음마다 앞 판에서 해 본 것이다.
`e` 를 `abs k + 1` 로 나눈 수가 양수라는 것을 카드 하나(`scale_pos`, der.8)로 만들어, 긴 판에서 가정이 덜 쌓이게 했다.
팁은 둘이다: 미분계수라는 말(der.1), 곱의 미분의 길(der.14).

### 미분의 정의 (본줄기 18, 도전 3)

| 판 | 이름 | 정리 | 문장 | 기준 |
| --- | --- | --- | --- | --- |
| 1 | 미분계수 | `der_const` | `∀ (f : R → R) (a c : R), (∀ (x : R), f x = c) → Der f a 0` | 18 |
| 2 | 연습: 그대로 내놓는 함수 | `der_id` | `∀ (f : R → R) (a : R), (∀ (x : R), f x = x) → Der f a 1` | 17 |
| 3 | 연습: 일차함수 | `der_linear` | `∀ (f : R → R) (a k c : R), (∀ (x : R), f x = k * x + c) → Der f a k` | 18 |
| 4 | 반씩 모으기 | `abs_add_le_halves` | `∀ (a b e t : R), abs a ≤ e * half * t → abs b ≤ e * half * t → abs (a + b) ≤ e * t` | 6 |
| 5 | 합의 미분 | `der_add` | `∀ (f g s : R → R) (a m n : R), Der f a m → Der g a n → (∀ (x : R), s x = f x + g x) → Der s a (m + n)` | 31 |
| 6 | 연습: 제곱의 차에서 접선 빼기 | `sq_sub_sq_sub` | `∀ (x a : R), x * x - a * a - (a + a) * (x - a) = (x - a) * (x - a)` | 6 |
| 7 | 제곱 함수의 미분 | `der_sq` | `∀ (f : R → R) (a : R), (∀ (x : R), f x = x * x) → Der f a (a + a)` | 17 |
| 8 | 연습: 나눠도 양수 | `scale_pos` | `∀ (k e : R), 0 < e → 0 < e * (abs k + 1)⁻¹` | 4 |
| 9 | 나눈 만큼 곱해도 넘지 않는다 | `scale_le` | `∀ (k e t : R), 0 < e → 0 ≤ t → abs k * (e * (abs k + 1)⁻¹ * t) ≤ e * t` | 14 |
| 10 | 연습: 상수배의 오차 | `abs_smul_le` | `∀ (k u e t : R), 0 < e → 0 ≤ t → abs u ≤ e * (abs k + 1)⁻¹ * t → abs (k * u) ≤ e * t` | 6 |
| 11 | 상수배의 미분 | `der_smul` | `∀ (f g : R → R) (a k m : R), Der f a m → (∀ (x : R), g x = k * f x) → Der g a (k * m)` | 22 |
| 12 | 연습: 뺀 것을 옮기기 | `abs_le_add_of_sub` | `∀ (a b c : R), abs (a - b) ≤ c → abs a ≤ c + abs b` | 5 |
| 13 | 미분할 수 있으면 연속이다 | `der_cont` | `∀ (f : R → R) (a m : R), Der f a m → Cont f a` | 35 |
| 14 | 연습: 셋을 모으기 | `abs_add_le_three` | `∀ (a b c e t : R), abs a ≤ e * half * t → abs b ≤ e * half * half * t → abs c ≤ e * half * half * t → abs (a + b + c) ≤ e * t` | 4 |
| 15 | 곱의 오차를 세 조각으로 | `mul_der_split` | `∀ (x y a b m n t : R), x * y - a * b - (m * b + a * n) * t = (x - a - m * t) * y + m * t * (y - b) + a * (y - b - n * t)` | 12 |
| 16 | 갇힌 수를 곱한 오차 | `abs_mul_le_of_bound` | `∀ (u y e b t : R), abs u ≤ e * b⁻¹ * t → abs y < b → abs (u * y) ≤ e * t` | 13 |
| 17 | 연습: 작은 변화를 곱한 것 | `abs_mul_mul_le` | `∀ (m t d e : R), 0 < e → abs d < e * (abs m + 1)⁻¹ → abs (m * t * d) ≤ e * abs t` | 8 |
| 18 | 보스: 곱의 미분 | `der_mul` | `∀ (f g s : R → R) (a m n : R), Der f a m → Der g a n → (∀ (x : R), s x = f x * g x) → Der s a (m * g a + f a * n)` | 54 |
| c1 | 도전: 카드로 다항식 미분하기 | `der_poly` | `∀ (g u s : R → R) (a c : R), (∀ (x : R), g x = x * x) → (∀ (x : R), u x = c) → (∀ (x : R), s x = g x + u x) → Der s a (a + a + 0)` | 4 |
| c2 | 도전: 곱의 미분으로 제곱 미분하기 | `der_sq_cards` | `∀ (f g : R → R) (a : R), (∀ (x : R), g x = x) → (∀ (x : R), f x = g x * g x) → Der f a (1 * g a + g a * 1)` | 3 |
| c3 | 도전: 세제곱의 미분 | `der_cube` | `∀ (f g u : R → R) (a : R), (∀ (x : R), g x = x) → (∀ (x : R), u x = g x * g x) → (∀ (x : R), f x = u x * g x) → Der f a ((1 * g a + g a * 1) * g a + u a * 1)` | 4 |

발상이 필요한 판은 받은 `e` 를 그대로 `d` 로 내는 der.7, `e` 로 1 을 건네는 der.13, 오차를 세 조각으로 나누는 der.15 다.
도전 판은 정의를 풀지 않고 카드만 이어 다항식의 미분계수를 구한다. 답은 `1 * g a + g a * 1` 처럼 카드가 내놓는 모양 그대로다.

### 앱에 고친 것

| 곳 | 내용 |
| --- | --- |
| 상태 크기 한도 | 식 글자 수 한도를 1200 에서 1800 으로 올렸다(`StateSize.MAX_TEXT`). 보스 der.18 은 가정이 마흔 남짓 쌓여 목표 하나가 1552 자다. `0` 을 두 배로 불리는 바꿔 쓰기는 9번째(2569자)에서 막힌다 |
| 손패의 묶음 | 문장에 `Der` 가 있는 카드도 `lim` 묶음에 든다 |
| 서버 | `Der` 는 카드 없이도 판에 나올 수 있는 말이다 |

## 11. 다음에 이을 것

| 묶음 | 내용 |
| --- | --- |
| 미적분 나무 다시 짜기 | 했다(2026-12-31). 도함수를 이름과 가정으로 적는다: `u` 가 `f` 의 도함수라는 것은 `∀ x, Der f x (u x)` 가 말한다. 임시 규칙 카드(공리) 여섯을 지우고 판 45개를 이 묶음의 `der_add`, `der_mul`, `der_id` 들로 다시 적었다. [미적분 나무](CALCULUS-TREE-DESIGN.md) |
| 연쇄 법칙 | 했다(2026-12-31). 미적분 나무의 월드 "연쇄 법칙"과 "사슬 잇기"(19판). `der_cont`, `cont_near`, `exists_lt_three`, `abs_smul_le`, `abs_add_le_halves` 를 쓴다. `lim_comp` 는 쓰지 않았다. [미적분 나무](CALCULUS-TREE-DESIGN.md) 5절 |
| 삼각함수와 지수 | 했다(2026-12-31). 미적분 나무의 월드 "덧셈정리"와 "삼각함수의 미분"(21판). 사인, 코사인, 지수함수는 공리가 아니라 덧셈정리를 지키는 함수라는 가정으로 적는다. 미분은 0에서의 미분계수를 연쇄 법칙으로 `a` 로 옮겨 얻는다. [미적분 나무](CALCULUS-TREE-DESIGN.md) 6절 |

미적분 나무에는 이제 공리가 없다. 사인, 코사인, 지수함수는 "물결과 자람"에서는 "미분하면 이렇게 되는 함수"라는 가정으로, "덧셈정리"부터는 "덧셈정리를 지키는 함수"라는 가정으로 나온다.
