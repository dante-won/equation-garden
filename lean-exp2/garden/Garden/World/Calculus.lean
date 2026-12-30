module

prelude
public import Garden.World.Expand
import Garden.StageCmd
import Garden.Tactic

/-!
# 미적분 나무: 미분(본줄기 17, 도전 4)과 지수와 삼각함수(본줄기 17, 도전 4)

대수 나무의 "펴고 묶기" 보스가 연다. 이 나무는 환 `R` 의 글자를 x 에 대한 함수로 읽는다.
더하기와 곱하기의 카드는 환의 것 그대로이고(나무는 대수 나무와 손패를 함께 쓴다), 새로 생기는 것은 미분 `D` 다.

* 극한은 쓰지 않는다. `D` 는 속을 볼 수 없는 함수이고 규칙 카드 셋(`D_add`, `D_mul`, `D_X`)만 안다.
  `D 0 = 0`, `D 1 = 0`, `D (-p) = -D p` 는 규칙이 아니라 판에서 증명하는 정리다.
* `X` 는 함수 x, `sin`, `cos`, `exp` 는 미분 규칙 하나씩만 아는 함수다.
* 환에 나눗셈이 없으므로 역수는 가정으로 적는다(`p * q = 1`). 합성함수는 적지 않는다:
  연쇄법칙은 제곱과 세제곱의 꼴(`D (p * p) = (1 + 1) * (p * D p)`)로만 나온다.
* 미분방정식은 가정으로 적는다(`D p = p`, `D (D p) = -p`).

`D` 와 함수들, 규칙 여섯은 Lean 의 공리(`axiom`)로 적었다. 수가 체가 된 뒤로(체 월드) 본보기는 유리함수의 체여야 하는데 이 패키지에 없다. 까닭은 아래 "Rule cards" 에 있다.
-/

public section

namespace Rng

/-- The derivative. Only the rule cards say anything about it. -/
axiom D : R → R
/-- The function x. -/
axiom X : R
axiom sin : R
axiom cos : R
axiom exp : R

/-! ## Rule cards

These six are Lean axioms. The other trees take their rules out of a model, so Lean checks that
the rules can hold together. Here the numbers are a field (the world "체"), and a field with a
derivative and `D X = 1` is the field of rational functions, which is not built in this package.
The rules hold there (with `sin`, `cos`, `exp` read as 0, or in any field of functions that has
them). The tree is to be rebuilt on the real numbers, where the derivative is defined by a limit
and these become theorems (docs/CALCULUS-TREE-DESIGN.md). -/

axiom D_add (p q : R) : D (p + q) = D p + D q
axiom D_mul (p q : R) : D (p * q) = D p * q + p * D q
axiom D_X : D X = 1
axiom D_sin : D sin = cos
axiom D_cos : D cos = -sin
axiom D_exp : D exp = exp

Stage "deriv.1" "더한 것을 미분하면" theorem par: 3
  teaches: "새 기호 D(미분)와 규칙 카드 D_add: 더한 것의 미분은 미분한 것의 합이다"
  cards: [D_add]
  hints: "새 나무에 왔습니다. 이 나무에서는 환의 글자를 x에 대한 함수로 읽습니다. p, q, r은 함수이고, 0과 1은 늘 그 값인 함수(상수함수)입니다. 더하기와 곱하기의 카드는 환에서 쓰던 것 그대로입니다. 새로 생긴 것은 D 하나입니다. D p는 p를 미분한 함수, 곧 p가 변하는 빠르기입니다. 극한은 쓰지 않고 D가 따르는 규칙만으로 계산합니다. 첫 규칙은 D_add입니다. 더한 것을 미분하면 따로 미분해서 더한 것과 같습니다."
         "p + q + r은 (p + q) + r입니다. D_add를 한 번 쓰면 D (p + q) + D r이 되고, 한 번 더 쓰면 D (p + q)도 나뉩니다."
         "rw [D_add], rw [D_add], rfl"
  no_card
  theorem D_add_three (p q r : R) : D (p + q + r) = D p + D q + D r := by
    rw [D_add]
    rw [D_add]
    rfl

Stage "deriv.2" "0의 미분" theorem par: 4
  teaches: "늘 0인 함수를 미분하면 0이다. \"0인가\"를 \"자기를 더해도 그대로인가\"로 바꿔 푼다"
  hints: "늘 0인 함수는 변하지 않으니 미분하면 0입니다. 규칙에는 없고 D_add에서 나오는 정리입니다. 환의 월드에서 a * 0 = 0을 보일 때 쓴 카드 eq_zero_of_add_self를 떠올려 보세요."
         "apply에 eq_zero_of_add_self를 올리면 목표가 D 0 + D 0 = D 0이 됩니다. D_add를 거꾸로 써서 D (0 + 0)으로 묶고 add_zero로 줄입니다."
         "apply eq_zero_of_add_self, rw [← D_add], rw [add_zero], rfl"
  theorem D_zero : D 0 = 0 := by
    apply eq_zero_of_add_self
    rw [← D_add]
    rw [add_zero]
    rfl

Stage "deriv.3" "반대수의 미분" theorem par: 5
  teaches: "부호를 바꾼 함수의 미분은 미분의 부호를 바꾼 것이다"
  hints: "반대수임을 보이려면 더해서 0이 됨을 보이면 됩니다. 환의 카드 eq_neg_of_add_eq_zero가 그 일을 합니다."
         "apply에 eq_neg_of_add_eq_zero를 올리면 목표가 D p + D (-p) = 0이 됩니다. D_add를 거꾸로 써서 D (p + -p)로 묶고, add_neg와 방금 만든 D_zero로 닫습니다."
         "apply eq_neg_of_add_eq_zero, rw [← D_add], rw [add_neg], rw [D_zero], rfl"
  theorem D_neg (p : R) : D (-p) = -D p := by
    apply eq_neg_of_add_eq_zero
    rw [← D_add]
    rw [add_neg]
    rw [D_zero]
    rfl

Stage "deriv.4" "뺀 것을 미분하면" theorem par: 5
  teaches: "뺀 것의 미분은 미분한 것의 차다"
  hints: "빼기는 풀어서 다루고 다시 묶습니다. p - q는 p + -q의 줄임말입니다(sub_def)."
         "sub_def로 D (p + -q)를 만들고 D_add로 나눕니다. D_neg가 D (-q)를 -D q로 바꾸면 sub_def를 거꾸로 써서 빼기로 묶습니다."
         "rw [sub_def], rw [D_add], rw [D_neg], rw [← sub_def], rfl"
  theorem D_sub (p q : R) : D (p - q) = D p - D q := by
    rw [sub_def]
    rw [D_add]
    rw [D_neg]
    rw [← sub_def]
    rfl

Stage "deriv.5" "x²의 미분" theorem par: 5
  teaches: "함수 X와 곱의 규칙 D_mul: 곱의 미분은 앞을 미분한 것에 뒤를 곱하고, 앞에 뒤를 미분한 것을 곱해 더한다"
  cards: [D_mul, D_X]
  hints: "X는 \"x를 넣으면 x가 나오는\" 함수입니다. X의 미분은 1입니다(D_X). 그리고 미분에서 가장 중요한 규칙이 나옵니다. 곱의 규칙 D_mul입니다. D (p * q) = D p * q + p * D q. 곱을 미분할 때는 하나씩 번갈아 미분해서 더합니다. 이 둘로 x²의 미분이 2x임을 보이세요. 2x는 X + X로 적었습니다."
         "D_mul로 D X * X + X * D X를 만들고, D_X로 D X를 1로 바꿉니다. one_mul과 mul_one으로 1을 지우면 X + X입니다."
         "rw [D_mul], rw [D_X], rw [one_mul], rw [mul_one], rfl"
  theorem D_X_sq : D (X * X) = X + X := by
    rw [D_mul]
    rw [D_X]
    rw [one_mul]
    rw [mul_one]
    rfl

Stage "deriv.6" "연습: x² + x의 미분" practice par: 4
  teaches: "만든 카드로 다항식을 미분한다"
  hints: "x² + x를 미분하면 2x + 1입니다. 방금 만든 카드 D_X_sq를 써 보세요."
         "D_add로 나누고, D_X_sq와 D_X로 하나씩 바꿉니다."
         "rw [D_add], rw [D_X_sq], rw [D_X], rfl"
  no_card
  theorem D_X_sq_add : D (X * X + X) = X + X + 1 := by
    rw [D_add]
    rw [D_X_sq]
    rw [D_X]
    rfl

Stage "deriv.7" "1의 미분" theorem par: 6
  teaches: "늘 1인 함수의 미분도 0이다. 이번에는 곱의 규칙에서 나온다"
  hints: "늘 1인 함수도 변하지 않으니 미분하면 0이어야 합니다. 그런데 이것도 규칙 카드에 없습니다. 1은 곱하기의 수이므로 곱의 규칙에서 끌어내야 합니다. 열쇠는 1 = 1 * 1입니다. 1 * 1을 곱의 규칙으로 미분하면 D 1이 두 번 나옵니다."
         "apply에 eq_zero_of_add_self를 올리면 목표가 D 1 + D 1 = D 1입니다. mul_one을 거꾸로 써서 세 번째 1만 1 * 1로 바꾸고(nth_rw 3), D_mul로 풀면 오른쪽이 D 1 * 1 + 1 * D 1이 됩니다. mul_one과 one_mul로 1을 지우면 양변이 같습니다."
         "apply eq_zero_of_add_self, nth_rw 3 [← mul_one 1], rw [D_mul], rw [mul_one], rw [one_mul], rfl"
  theorem D_one : D 1 = 0 := by
    apply eq_zero_of_add_self
    nth_rw 3 [← mul_one 1]
    rw [D_mul]
    rw [mul_one]
    rw [one_mul]
    rfl

Stage "deriv.8" "연습: 상수를 곱한 함수" practice par: 5
  teaches: "미분이 0인 함수(상수)는 미분 밖으로 나온다"
  hints: "미분하면 0인 함수를 상수라고 부릅니다. 가정 h는 c가 상수라고 말합니다. 상수를 곱한 함수를 미분하면 상수는 그대로 밖에 남습니다."
         "D_mul로 D c * p + c * D p를 만들고, h로 D c를 0으로 바꿉니다. zero_mul과 zero_add로 앞쪽을 지웁니다."
         "rw [D_mul], rw [h], rw [zero_mul], rw [zero_add], rfl"
  no_card
  theorem D_const_mul (c p : R) (h : D c = 0) : D (c * p) = c * D p := by
    rw [D_mul]
    rw [h]
    rw [zero_mul]
    rw [zero_add]
    rfl

Stage "deriv.9" "두 배의 미분" theorem par: 7
  teaches: "1 + 1도 상수다. 두 배 한 함수의 미분은 미분의 두 배다"
  hints: "1 + 1은 늘 2인 함수입니다. 1의 미분이 0이니 1 + 1의 미분도 0입니다."
         "D_mul로 풀면 D (1 + 1) * p + (1 + 1) * D p입니다. D_add와 D_one으로 D (1 + 1)을 0 + 0으로 만들고 add_zero로 줄인 다음, zero_mul과 zero_add로 앞쪽을 지웁니다."
         "rw [D_mul], rw [D_add], rw [D_one], rw [add_zero], rw [zero_mul], rw [zero_add], rfl"
  theorem D_two_mul (p : R) : D ((1 + 1) * p) = (1 + 1) * D p := by
    rw [D_mul]
    rw [D_add]
    rw [D_one]
    rw [add_zero]
    rw [zero_mul]
    rw [zero_add]
    rfl

Stage "deriv.10" "제곱의 미분" theorem par: 5
  teaches: "p²의 미분은 2 · p · p'이다. 연쇄법칙의 첫 모습"
  hints: "x²의 미분은 2x였습니다. X 자리에 아무 함수 p가 오면 어떻게 될까요? 2p가 아니라 2p에 p의 미분이 한 번 더 곱해집니다. 속에 든 함수의 미분이 따라 나오는 것, 이것이 연쇄법칙의 첫 모습입니다."
         "D_mul로 D p * p + p * D p를 만듭니다. mul_comm (D p) p로 앞쪽을 p * D p로 뒤집으면 같은 것이 두 번입니다. 오른쪽은 add_mul로 1 * (p * D p) + 1 * (p * D p)로 나눠 주고 one_mul로 1을 지우면 같은 식입니다."
         "rw [D_mul], rw [mul_comm (D p) p], rw [add_mul], rw [one_mul], rfl"
  theorem D_sq (p : R) : D (p * p) = (1 + 1) * (p * D p) := by
    rw [D_mul]
    rw [mul_comm (D p) p]
    rw [add_mul]
    rw [one_mul]
    rfl

Stage "deriv.11" "연습: x를 곱한 함수" practice par: 4
  teaches: "x를 곱한 함수의 미분"
  hints: "x · p를 미분합니다. 곱의 규칙을 쓰면 X가 미분되어 1이 됩니다."
         "D_mul로 D X * p + X * D p를 만들고, D_X와 one_mul로 앞쪽을 p로 줄입니다."
         "rw [D_mul], rw [D_X], rw [one_mul], rfl"
  theorem D_X_mul (p : R) : D (X * p) = p + X * D p := by
    rw [D_mul]
    rw [D_X]
    rw [one_mul]
    rfl

Stage "deriv.12" "미분하고 곱하기, 곱하고 미분하기" theorem par: 3
  teaches: "\"x를 곱하고 미분\"과 \"미분하고 x를 곱하기\"는 다르다. 그 차는 언제나 원래 함수다"
  hints: "함수에 x를 곱한 뒤 미분한 것과, 미분한 뒤 x를 곱한 것은 같지 않습니다. 순서를 바꾸면 결과가 달라집니다. 놀랍게도 둘의 차는 언제나 원래 함수 p입니다. 양자역학에서 위치와 운동량이 서로 바뀌지 않는다고 말할 때 쓰는 바로 그 식입니다."
         "방금 만든 D_X_mul로 D (X * p)를 p + X * D p로 바꾸면 p + X * D p - X * D p입니다. 환의 카드 add_sub_cancel이 더했다 뺀 것을 지웁니다."
         "rw [D_X_mul], rw [add_sub_cancel], rfl"
  no_card
  theorem D_X_comm (p : R) : D (X * p) - X * D p = p := by
    rw [D_X_mul]
    rw [add_sub_cancel]
    rfl

Stage "deriv.13" "셋의 곱" theorem par: 4
  teaches: "셋을 곱한 것의 미분: 하나씩 번갈아 미분한다"
  hints: "셋을 곱한 것도 같은 규칙입니다. 하나씩 번갈아 미분한 셋을 더합니다."
         "p * q * r은 (p * q) * r입니다. D_mul을 두 번 쓰면 (D p * q + p * D q) * r + p * q * D r이 되고, add_mul로 앞쪽을 나눠 줍니다."
         "rw [D_mul], rw [D_mul], rw [add_mul], rfl"
  no_card
  theorem D_mul_three (p q r : R) : D (p * q * r) = D p * q * r + p * D q * r + p * q * D r := by
    rw [D_mul]
    rw [D_mul]
    rw [add_mul]
    rfl

Stage "deriv.14" "x³의 미분" theorem par: 9
  teaches: "x³의 미분은 3x²이다. 지수가 앞으로 내려온다"
  hints: "x³을 미분하면 3x²입니다. x³을 x² · x로 보고 곱의 규칙을 쓰면 x²의 미분이 다시 쓰입니다. 양쪽을 모두 X * X를 세 번 더한 모양으로 펴서 맞춥니다."
         "D_mul, D_X_sq, D_X, mul_one을 차례로 쓰면 왼쪽이 (X + X) * X + X * X입니다. add_mul을 한 번 쓰면 왼쪽이 X * X + X * X + X * X로 펴집니다. 두 번 더 쓰면 오른쪽이 1 * (X * X)를 세 번 더한 것으로 나뉘고, one_mul로 1을 지우면 같은 모양입니다."
         "rw [D_mul], rw [D_X_sq], rw [D_X], rw [mul_one], rw [add_mul], rw [add_mul], rw [add_mul], rw [one_mul], rfl"
  no_card
  theorem D_X_cube : D (X * X * X) = (1 + 1 + 1) * (X * X) := by
    rw [D_mul]
    rw [D_X_sq]
    rw [D_X]
    rw [mul_one]
    rw [add_mul]
    rw [add_mul]
    rw [add_mul]
    rw [one_mul]
    rfl

Stage "deriv.15" "곱해서 1이 되는 두 함수" theorem par: 4
  teaches: "곱의 규칙을 거꾸로 읽는다. 곱이 상수면 번갈아 미분한 합은 0이다"
  hints: "환에는 나눗셈이 없어서 1/p을 적을 수 없습니다. 대신 \"p에 곱해서 1이 되는 q\"를 가정으로 둡니다. 목표의 왼쪽은 곱의 규칙의 오른쪽과 똑같이 생겼습니다. 규칙을 거꾸로 읽어 보세요."
         "D_mul을 거꾸로 쓰면 왼쪽이 D (p * q)로 묶입니다. h로 p * q를 1로 바꾸고 D_one으로 닫습니다."
         "rw [← D_mul], rw [h], rw [D_one], rfl"
  theorem D_of_inv (p q : R) (h : p * q = 1) : D p * q + p * D q = 0 := by
    rw [← D_mul]
    rw [h]
    rw [D_one]
    rfl

Stage "deriv.16" "연습: 역수의 미분" practice par: 4
  teaches: "방금 만든 카드를 목표에 댄다"
  hints: "같은 사실을 반대수로 적은 것입니다. 1/p의 미분에 음의 부호가 붙는 까닭이 여기 있습니다."
         "apply에 eq_neg_of_add_eq_zero를 올리면 목표가 p * D q + D p * q = 0입니다. add_comm으로 순서를 뒤집으면 D_of_inv의 모양이니 apply로 대고, 남은 p * q = 1은 h로 닫습니다."
         "apply eq_neg_of_add_eq_zero, rw [add_comm], apply D_of_inv, exact h"
  no_card
  theorem D_inv_neg (p q : R) (h : p * q = 1) : D p * q = -(p * D q) := by
    apply eq_neg_of_add_eq_zero
    rw [add_comm]
    apply D_of_inv
    exact h

Stage "deriv.17" "보스: 두 번 미분한 곱" boss par: 10
  teaches: "곱을 두 번 미분하면 가운데 항이 두 번 나온다. (a + b)² = a² + 2ab + b²와 같은 모양"
  hints: "곱을 두 번 미분합니다. 한 번 미분하면 항이 둘이고, 각각을 다시 곱의 규칙으로 미분하면 넷입니다. 그 가운데 D p * D q가 두 번 나옵니다. (a + b)²을 펼 때 ab가 두 번 나오는 것과 같은 까닭입니다. 라이프니츠의 규칙이라고 부릅니다."
         "D_mul, D_add, D_mul, D_mul을 차례로 쓰면 왼쪽이 D (D p) * q + D p * D q + (D p * D q + p * D (D q))입니다. 오른쪽의 (1 + 1) * (D p * D q)는 add_mul과 one_mul로 D p * D q를 두 번 더한 것으로 폅니다. 남은 것은 괄호뿐입니다. add_assoc를 세 번 쓰면 양쪽 괄호가 모두 뒤로 모입니다."
         "rw [D_mul], rw [D_add], rw [D_mul], rw [D_mul], rw [add_mul], rw [one_mul], rw [add_assoc], rw [add_assoc], rw [add_assoc], rfl"
  unlocks: ["wave"]
  no_card
  theorem D_D_mul (p q : R) : D (D (p * q)) = D (D p) * q + (1 + 1) * (D p * D q) + p * D (D q) := by
    rw [D_mul]
    rw [D_add]
    rw [D_mul]
    rw [D_mul]
    rw [add_mul]
    rw [one_mul]
    rw [add_assoc]
    rw [add_assoc]
    rw [add_assoc]
    rfl

Stage "deriv.c1" "도전: 상수끼리 곱하면" challenge par: 7 difficulty: 1
  teaches: "상수끼리 곱한 것도 상수다"
  hints: "미분이 0인 함수 둘을 곱해도 미분이 0입니다."
         "D_mul로 풀고 h1, h2로 미분을 0으로 바꿉니다. zero_mul, mul_zero, add_zero로 정리합니다."
         "rw [D_mul], rw [h1], rw [h2], rw [zero_mul], rw [mul_zero], rw [add_zero], rfl"
  no_card
  theorem D_const_prod (p q : R) (h1 : D p = 0) (h2 : D q = 0) : D (p * q) = 0 := by
    rw [D_mul]
    rw [h1]
    rw [h2]
    rw [zero_mul]
    rw [mul_zero]
    rw [add_zero]
    rfl

Stage "deriv.c2" "도전: 부분적분" challenge par: 6 difficulty: 2
  teaches: "미분해서 p · q'이 되는 함수를 찾는다. 부분적분의 식"
  hints: "적분은 미분을 거꾸로 하는 일입니다. \"미분하면 p * D q가 되는 함수\"를 찾고 싶습니다. D p * q의 적분 r을 알고 있다면(가정 h) 답은 p * q - r입니다. 부분적분이라고 부르는 방법입니다."
         "D_sub와 D_mul로 풀면 D p * q + p * D q - D r입니다. h로 D r을 D p * q로 바꾸고, add_comm으로 앞의 합을 뒤집으면 add_sub_cancel이 닫습니다."
         "rw [D_sub], rw [D_mul], rw [h], rw [add_comm], rw [add_sub_cancel], rfl"
  no_card
  theorem by_parts (p q r : R) (h : D r = D p * q) : D (p * q - r) = p * D q := by
    rw [D_sub]
    rw [D_mul]
    rw [h]
    rw [add_comm]
    rw [add_sub_cancel]
    rfl

Stage "deriv.c3" "도전: 제곱해서 x가 되는 함수" challenge par: 4 difficulty: 2
  teaches: "√x의 미분. 식을 몰라도 미분을 알 수 있다"
  hints: "제곱해서 x가 되는 함수 p가 있다고 합시다. √x입니다. p가 어떻게 생겼는지 몰라도 p의 미분이 무엇인지 알 수 있습니다. 2 · p · p' = 1, 곧 p' = 1/(2√x)입니다. 목표의 왼쪽을 어디서 본 적이 있는지 떠올려 보세요."
         "왼쪽은 D_sq의 오른쪽과 같습니다. D_sq를 거꾸로 쓰면 D (p * p)가 되고, h로 p * p를 X로 바꾼 뒤 D_X로 닫습니다."
         "rw [← D_sq], rw [h], rw [D_X], rfl"
  no_card
  theorem D_sqrt (p : R) (h : p * p = X) : (1 + 1) * (p * D p) = 1 := by
    rw [← D_sq]
    rw [h]
    rw [D_X]
    rfl

Stage "deriv.c4" "도전: 세제곱의 미분" challenge par: 9 difficulty: 3
  teaches: "p³의 미분은 3 · p² · p'이다"
  hints: "p³을 미분하면 3p²에 p의 미분이 곱해집니다. p³을 p² · p로 보고 곱의 규칙과 D_sq를 씁니다. 그다음은 곱의 순서와 괄호를 맞추는 일입니다. 오른쪽의 1 + 1 + 1을 (1 + 1)과 1로 나눠 주면 왼쪽과 견주기 쉽습니다."
         "D_mul과 D_sq로 왼쪽을 (1 + 1) * (p * D p) * p + p * p * D p로 만듭니다. add_mul로 오른쪽을 (1 + 1) * (p * p * D p) + 1 * (p * p * D p)로 나누고 one_mul로 1을 지웁니다. mul_assoc를 두 번 쓰고 mul_comm (D p) p로 순서를 맞춘 뒤, mul_assoc를 거꾸로 써서 p * (p * D p)의 괄호를 맞춥니다."
         "rw [D_mul], rw [D_sq], rw [add_mul (1 + 1) 1 (p * p * D p)], rw [one_mul], rw [mul_assoc], rw [mul_assoc], rw [mul_comm (D p) p], rw [← mul_assoc p p (D p)], rfl"
  no_card
  theorem D_cube (p : R) : D (p * p * p) = (1 + 1 + 1) * (p * p * D p) := by
    rw [D_mul]
    rw [D_sq]
    rw [add_mul (1 + 1) 1 (p * p * D p)]
    rw [one_mul]
    rw [mul_assoc]
    rw [mul_assoc]
    rw [mul_comm (D p) p]
    rw [← mul_assoc p p (D p)]
    rfl

Stage "wave.1" "사인과 코사인" theorem par: 5
  teaches: "새 함수 sin, cos와 규칙 카드 D_sin, D_cos: 사인을 미분하면 코사인, 코사인을 미분하면 -사인"
  cards: [D_sin, D_cos]
  hints: "새 함수 둘이 왔습니다. sin과 cos는 물결처럼 오르내리는 함수입니다. 원 위를 도는 점의 높이가 sin이고 가로 위치가 cos입니다. 여기서는 생김새가 아니라 규칙 둘만 압니다. sin을 미분하면 cos이고(D_sin), cos를 미분하면 -sin입니다(D_cos)."
         "D_add로 나누고 D_sin, D_cos로 바꾸면 cos + -sin입니다. sub_def를 거꾸로 써서 빼기로 묶습니다."
         "rw [D_add], rw [D_sin], rw [D_cos], rw [← sub_def], rfl"
  no_card
  theorem D_sin_add_cos : D (sin + cos) = cos - sin := by
    rw [D_add]
    rw [D_sin]
    rw [D_cos]
    rw [← sub_def]
    rfl

Stage "wave.2" "두 번 미분한 사인" theorem par: 3
  teaches: "사인을 두 번 미분하면 부호만 바뀐 자기 자신이다"
  hints: "sin을 두 번 미분하면 -sin입니다. 두 번 미분하면 부호만 바뀌어 돌아오는 것, 이것이 흔들리는 것들(용수철, 진자, 소리)의 식입니다."
         "D_sin으로 안쪽을 cos로 바꾸고 D_cos로 한 번 더 미분합니다."
         "rw [D_sin], rw [D_cos], rfl"
  theorem D_D_sin : D (D sin) = -sin := by
    rw [D_sin]
    rw [D_cos]
    rfl

Stage "wave.3" "연습: 두 번 미분한 코사인" practice par: 4
  teaches: "코사인도 마찬가지다"
  hints: "cos도 두 번 미분하면 -cos입니다. 이번에는 중간에 반대수의 미분이 끼어 있습니다."
         "D_cos로 D (-sin)을 만들고, 미분 월드에서 만든 D_neg로 -D sin으로 바꾼 다음 D_sin을 씁니다."
         "rw [D_cos], rw [D_neg], rw [D_sin], rfl"
  theorem D_D_cos : D (D cos) = -cos := by
    rw [D_cos]
    rw [D_neg]
    rw [D_sin]
    rfl

Stage "wave.4" "사인 곱하기 코사인" theorem par: 6
  teaches: "곱의 규칙을 삼각함수에 쓴다"
  hints: "sin · cos를 미분합니다. 곱의 규칙으로 풀면 cos² - sin²이 나옵니다."
         "D_mul, D_sin, D_cos로 cos * cos + sin * -sin을 만듭니다. 환의 카드 mul_neg로 부호를 밖으로 꺼내고 sub_def를 거꾸로 써서 빼기로 묶습니다."
         "rw [D_mul], rw [D_sin], rw [D_cos], rw [mul_neg], rw [← sub_def], rfl"
  no_card
  theorem D_sin_mul_cos : D (sin * cos) = cos * cos - sin * sin := by
    rw [D_mul]
    rw [D_sin]
    rw [D_cos]
    rw [mul_neg]
    rw [← sub_def]
    rfl

Stage "wave.5" "사인의 제곱" theorem par: 3
  teaches: "제곱의 미분 카드 D_sq를 쓴다"
  hints: "sin²의 미분입니다. 미분 월드에서 만든 D_sq가 바로 이럴 때 쓰는 카드입니다."
         "D_sq로 (1 + 1) * (sin * D sin)을 만들고 D_sin으로 바꿉니다."
         "rw [D_sq], rw [D_sin], rfl"
  theorem D_sin_sq : D (sin * sin) = (1 + 1) * (sin * cos) := by
    rw [D_sq]
    rw [D_sin]
    rfl

Stage "wave.6" "연습: 코사인의 제곱" practice par: 5
  teaches: "부호를 밖으로 꺼낸다"
  hints: "cos²의 미분에는 음의 부호가 붙습니다."
         "D_sq와 D_cos로 (1 + 1) * (cos * -sin)을 만들고, mul_neg를 두 번 써서 부호를 맨 밖으로 꺼냅니다."
         "rw [D_sq], rw [D_cos], rw [mul_neg], rw [mul_neg], rfl"
  theorem D_cos_sq : D (cos * cos) = -((1 + 1) * (cos * sin)) := by
    rw [D_sq]
    rw [D_cos]
    rw [mul_neg]
    rw [mul_neg]
    rfl

Stage "wave.7" "sin² + cos²은 변하지 않는다" theorem par: 6
  teaches: "sin² + cos²의 미분은 0이다. 원 위를 도는 점은 중심에서 늘 같은 거리에 있다"
  hints: "sin² + cos² = 1이라는 식을 들어 보았을 것입니다. 원 위를 도는 점은 중심에서 늘 같은 거리에 있다는 뜻입니다. 여기서는 그 값이 1인지는 말할 수 없지만, 변하지 않는다는 것은 증명할 수 있습니다. 미분이 0입니다."
         "D_add로 나누고 D_sin_sq와 D_cos_sq로 바꾸면 (1 + 1) * (sin * cos) + -((1 + 1) * (cos * sin))입니다. mul_comm cos sin으로 순서를 맞추면 add_neg가 닫습니다."
         "rw [D_add], rw [D_sin_sq], rw [D_cos_sq], rw [mul_comm cos sin], rw [add_neg], rfl"
  no_card
  theorem D_pyth : D (sin * sin + cos * cos) = 0 := by
    rw [D_add]
    rw [D_sin_sq]
    rw [D_cos_sq]
    rw [mul_comm cos sin]
    rw [add_neg]
    rfl

Stage "wave.8" "지수함수" theorem par: 3
  teaches: "새 함수 exp와 규칙 카드 D_exp: 미분해도 자기 자신인 함수"
  cards: [D_exp]
  hints: "exp는 지수함수 eˣ입니다. 규칙은 하나입니다. 미분해도 자기 자신입니다(D_exp). 클수록 더 빨리 자라는 것, 복리 이자나 세균의 수가 이런 함수입니다. exp의 제곱을 미분하면 제곱의 두 배가 됩니다."
         "D_sq로 (1 + 1) * (exp * D exp)를 만들고 D_exp로 바꿉니다."
         "rw [D_sq], rw [D_exp], rfl"
  no_card
  theorem D_exp_sq : D (exp * exp) = (1 + 1) * (exp * exp) := by
    rw [D_sq]
    rw [D_exp]
    rfl

Stage "wave.9" "x 곱하기 지수함수" theorem par: 5
  teaches: "곱의 규칙과 D_exp"
  hints: "x · eˣ을 미분하면 (1 + x) · eˣ입니다."
         "D_mul, D_X, D_exp로 1 * exp + X * exp를 만듭니다. 오른쪽을 add_mul로 나눠 주면 같은 식입니다."
         "rw [D_mul], rw [D_X], rw [D_exp], rw [add_mul], rfl"
  no_card
  theorem D_X_exp : D (X * exp) = (1 + X) * exp := by
    rw [D_mul]
    rw [D_X]
    rw [D_exp]
    rw [add_mul]
    rfl

Stage "wave.10" "연습: 지수함수 곱하기 사인" practice par: 5
  teaches: "세 규칙을 함께 쓴다"
  hints: "eˣ · sin x는 점점 크게 흔들리는 함수입니다."
         "D_mul, D_exp, D_sin으로 exp * sin + exp * cos를 만듭니다. 오른쪽을 mul_add로 나눠 주면 같은 식입니다."
         "rw [D_mul], rw [D_exp], rw [D_sin], rw [mul_add], rfl"
  no_card
  theorem D_exp_sin : D (exp * sin) = exp * (sin + cos) := by
    rw [D_mul]
    rw [D_exp]
    rw [D_sin]
    rw [mul_add]
    rfl

Stage "wave.11" "미분해도 그대로인 함수들" theorem par: 4
  teaches: "미분방정식 D p = p. 풀이 둘을 더해도 풀이다"
  hints: "이제 함수의 생김새 대신 \"미분하면 어떻게 되는가\"만 가정으로 둡니다. 이런 식을 미분방정식이라고 부릅니다. D p = p는 \"미분해도 그대로\"라는 식이고 exp가 그 풀이입니다. 풀이 둘을 더한 것도 풀이임을 보이세요."
         "D_add로 나누고 h1, h2로 바꿉니다."
         "rw [D_add], rw [h1], rw [h2], rfl"
  no_card
  theorem D_self_add (p q : R) (h1 : D p = p) (h2 : D q = q) : D (p + q) = p + q := by
    rw [D_add]
    rw [h1]
    rw [h2]
    rfl

Stage "wave.12" "연습: 풀이의 상수배" practice par: 6
  teaches: "풀이에 상수를 곱해도 풀이다"
  hints: "풀이에 상수를 곱한 것도 풀이입니다. 그래서 D p = p의 풀이는 하나가 아니라 c · eˣ 꼴로 아주 많습니다."
         "D_mul로 풀고 hc로 D c를 0으로 바꿉니다. zero_mul과 zero_add로 앞쪽을 지우고 h로 D p를 p로 바꿉니다."
         "rw [D_mul], rw [hc], rw [zero_mul], rw [zero_add], rw [h], rfl"
  no_card
  theorem D_self_const (c p : R) (h : D p = p) (hc : D c = 0) : D (c * p) = c * p := by
    rw [D_mul]
    rw [hc]
    rw [zero_mul]
    rw [zero_add]
    rw [h]
    rfl

Stage "wave.13" "자라는 함수 곱하기 줄어드는 함수" theorem par: 6
  teaches: "eˣ · e⁻ˣ은 상수다"
  hints: "p는 미분하면 그대로인 함수(eˣ처럼 자라는 함수)이고, q는 미분하면 부호가 바뀌는 함수(e⁻ˣ처럼 줄어드는 함수)입니다. 둘을 곱하면 자라는 만큼 줄어들어서 변하지 않습니다."
         "D_mul로 풀고 h1, h2로 바꾸면 p * q + p * -q입니다. mul_neg로 부호를 꺼내면 add_neg가 닫습니다."
         "rw [D_mul], rw [h1], rw [h2], rw [mul_neg], rw [add_neg], rfl"
  no_card
  theorem D_grow_decay (p q : R) (h1 : D p = p) (h2 : D q = -q) : D (p * q) = 0 := by
    rw [D_mul]
    rw [h1]
    rw [h2]
    rw [mul_neg]
    rw [add_neg]
    rfl

Stage "wave.14" "사인과 코사인을 닮은 짝" theorem par: 10
  teaches: "미분하면 서로가 되는 짝은 제곱의 합이 변하지 않는다"
  hints: "7번에서 sin² + cos²이 변하지 않음을 보였습니다. 그때 쓴 것은 \"sin을 미분하면 cos, cos를 미분하면 -sin\"뿐이었습니다. 그러니 같은 관계에 있는 짝이면 무엇이든 제곱의 합이 변하지 않습니다. 용수철에서는 이것이 에너지가 보존된다는 말입니다."
         "D_add로 나누고 D_sq를 두 번 씁니다. h1, h2로 미분을 바꾸면 (1 + 1) * (p * q) + (1 + 1) * (q * -p)입니다. mul_neg 두 번으로 부호를 꺼내고 mul_comm q p로 순서를 맞추면 add_neg가 닫습니다."
         "rw [D_add], rw [D_sq], rw [D_sq], rw [h1], rw [h2], rw [mul_neg], rw [mul_neg], rw [mul_comm q p], rw [add_neg], rfl"
  no_card
  theorem D_pair (p q : R) (h1 : D p = q) (h2 : D q = -p) : D (p * p + q * q) = 0 := by
    rw [D_add]
    rw [D_sq]
    rw [D_sq]
    rw [h1]
    rw [h2]
    rw [mul_neg]
    rw [mul_neg]
    rw [mul_comm q p]
    rw [add_neg]
    rfl

Stage "wave.15" "연습: 줄어드는 함수를 두 번 미분하면" practice par: 5
  teaches: "가정을 두 번 쓴다"
  hints: "미분하면 부호가 바뀌는 함수는 두 번 미분하면 제자리로 돌아옵니다."
         "h로 안쪽을 -q로 바꾸고 D_neg로 -D q를 만듭니다. h를 한 번 더 쓰면 - -q이고 neg_neg가 지웁니다."
         "rw [h], rw [D_neg], rw [h], rw [neg_neg], rfl"
  no_card
  theorem D_D_decay (q : R) (h : D q = -q) : D (D q) = q := by
    rw [h]
    rw [D_neg]
    rw [h]
    rw [neg_neg]
    rfl

Stage "wave.16" "흔들림의 식" theorem par: 6
  teaches: "두 번 미분하면 부호가 바뀌는 함수들. 둘을 더해도 그렇다"
  hints: "D (D p) = -p는 흔들림의 식입니다. sin과 cos가 풀이였습니다(2번, 3번). 풀이 둘을 더한 것도 풀이입니다. 두 물결이 겹쳐도 물결인 까닭입니다."
         "D_add를 두 번 써서 D (D p) + D (D q)로 나누고 h1, h2로 바꿉니다. 오른쪽은 환의 카드 neg_add_distrib로 -p + -q로 폅니다."
         "rw [D_add], rw [D_add], rw [h1], rw [h2], rw [neg_add_distrib], rfl"
  no_card
  theorem wave_add (p q : R) (h1 : D (D p) = -p) (h2 : D (D q) = -q) : D (D (p + q)) = -(p + q) := by
    rw [D_add]
    rw [D_add]
    rw [h1]
    rw [h2]
    rw [neg_add_distrib]
    rfl

Stage "wave.17" "보스: 두 물결이 지키는 것" boss par: 10
  teaches: "흔들림의 식의 두 풀이 p, q에 대해 p · q' - p' · q는 변하지 않는다"
  hints: "흔들림의 식의 풀이 둘이 있습니다. 둘이 어떻게 생겼는지는 모릅니다. 그래도 p * D q - D p * q라는 양은 변하지 않습니다. p가 cos이고 q가 sin이면 이 양이 바로 cos² + sin²입니다. 론스키안이라고 부르고, 두 풀이가 정말 다른 풀이인지 가릴 때 씁니다."
         "D_sub로 나누고 D_mul을 두 번 쓰면 D p * D q + p * D (D q) - (D (D p) * q + D p * D q)입니다. h1, h2로 두 번 미분한 것을 바꾸고, mul_neg와 neg_mul로 부호를 꺼내면 D p * D q + -(p * q) - (-(p * q) + D p * D q)입니다. add_comm으로 앞의 합을 뒤집으면 같은 것을 빼는 꼴이라 sub_self가 닫습니다."
         "rw [D_sub], rw [D_mul], rw [D_mul], rw [h1], rw [h2], rw [mul_neg], rw [neg_mul], rw [add_comm], rw [sub_self], rfl"
  no_card
  theorem wronskian (p q : R) (h1 : D (D p) = -p) (h2 : D (D q) = -q) : D (p * D q - D p * q) = 0 := by
    rw [D_sub]
    rw [D_mul]
    rw [D_mul]
    rw [h1]
    rw [h2]
    rw [mul_neg]
    rw [neg_mul]
    rw [add_comm]
    rw [sub_self]
    rfl

Stage "wave.c1" "도전: x sin x + cos x" challenge par: 7 difficulty: 1
  teaches: "x cos x의 적분을 확인한다"
  hints: "x · sin x + cos x를 미분하면 sin이 사라지고 x · cos x만 남습니다. 거꾸로 읽으면 x · cos x의 적분을 찾은 것입니다."
         "D_add로 나누고 D_X_mul, D_sin, D_cos로 바꾸면 sin + X * cos + -sin입니다. add_comm으로 -sin을 앞으로 보내면 환의 카드 neg_add_cancel_left가 sin을 지웁니다."
         "rw [D_add], rw [D_X_mul], rw [D_sin], rw [D_cos], rw [add_comm], rw [neg_add_cancel_left], rfl"
  no_card
  theorem D_X_sin_cos : D (X * sin + cos) = X * cos := by
    rw [D_add]
    rw [D_X_mul]
    rw [D_sin]
    rw [D_cos]
    rw [add_comm]
    rw [neg_add_cancel_left]
    rfl

Stage "wave.c2" "도전: x eˣ의 적분" challenge par: 6 difficulty: 2
  teaches: "미분해서 x · eˣ이 되는 함수"
  hints: "미분해서 x · eˣ이 되는 함수는 x · eˣ - eˣ입니다. 부분적분으로 찾는 답인데, 여기서는 미분해서 맞는지 확인합니다."
         "D_sub로 나누고 D_X_mul과 D_exp로 바꾸면 exp + X * exp - exp입니다. add_comm으로 앞의 합을 뒤집으면 add_sub_cancel이 닫습니다."
         "rw [D_sub], rw [D_X_mul], rw [D_exp], rw [add_comm], rw [add_sub_cancel], rfl"
  no_card
  theorem int_X_exp : D (X * exp - exp) = X * exp := by
    rw [D_sub]
    rw [D_X_mul]
    rw [D_exp]
    rw [add_comm]
    rw [add_sub_cancel]
    rfl

Stage "wave.c3" "도전: 서로가 되는 짝" challenge par: 8 difficulty: 2
  teaches: "미분하면 부호 없이 서로가 되는 짝은 제곱의 차가 변하지 않는다"
  hints: "이번 짝은 부호가 없습니다. 미분하면 그냥 서로가 됩니다. 쌍곡선함수 cosh, sinh가 이런 짝입니다. 이때는 제곱의 합이 아니라 제곱의 차가 변하지 않습니다."
         "D_sub로 나누고 D_sq를 두 번 씁니다. h1, h2로 바꾸면 (1 + 1) * (p * q) - (1 + 1) * (q * p)입니다. mul_comm q p로 순서를 맞추면 sub_self가 닫습니다."
         "rw [D_sub], rw [D_sq], rw [D_sq], rw [h1], rw [h2], rw [mul_comm q p], rw [sub_self], rfl"
  no_card
  theorem D_hyp (p q : R) (h1 : D p = q) (h2 : D q = p) : D (p * p - q * q) = 0 := by
    rw [D_sub]
    rw [D_sq]
    rw [D_sq]
    rw [h1]
    rw [h2]
    rw [mul_comm q p]
    rw [sub_self]
    rfl

Stage "wave.c4" "도전: 지수함수의 역수" challenge par: 12 difficulty: 3
  teaches: "eˣ에 곱해서 1이 되는 함수는 미분하면 부호가 바뀐다. e⁻ˣ의 미분"
  hints: "exp에 곱해서 1이 되는 함수 q가 있습니다. e⁻ˣ입니다. 이 함수의 미분이 -q임을 보이세요. 아는 것은 exp * q = 1 하나뿐입니다. 미분 월드의 D_of_inv에 가정 h를 넣으면 D q가 든 식을 하나 얻습니다. 거기서 D q만 남기려면 exp를 지워야 하는데, 나눗셈이 없으니 q를 곱해서 지웁니다."
         "have h2 := D_of_inv h로 D exp * q + exp * D q = 0을 얻습니다. D_exp와 h로 1 + exp * D q = 0으로 줄이고, eq_neg_of_add_eq_zero를 대면 h2가 exp * D q = -1입니다. 목표의 D q를 one_mul을 거꾸로 써서 1 * D q로 적고, h를 거꾸로 써서 1을 exp * q로 바꿉니다. mul_comm exp q와 mul_assoc로 q * (exp * D q)를 만들면 h2가 q * -1로 바꾸고, mul_neg와 mul_one으로 -q가 됩니다."
         "have h2 := D_of_inv h, rw [D_exp] at h2, rw [h] at h2, apply eq_neg_of_add_eq_zero at h2, rw [← one_mul (D q)], rw [← h], rw [mul_comm exp q], rw [mul_assoc], rw [h2], rw [mul_neg], rw [mul_one], rfl"
  no_card
  theorem D_exp_inv (q : R) (h : exp * q = 1) : D q = -q := by
    have h2 := D_of_inv h
    rw [D_exp] at h2
    rw [h] at h2
    apply eq_neg_of_add_eq_zero at h2
    rw [← one_mul (D q)]
    rw [← h]
    rw [mul_comm exp q]
    rw [mul_assoc]
    rw [h2]
    rw [mul_neg]
    rw [mul_one]
    rfl

end Rng

namespace Garden

def World.deriv : WorldData where
  id := "deriv"
  name := "미분"
  requires := List.cons "expand.11" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "X" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" <| List.cons "D" List.nil
  stages := List.cons Stage.«deriv.1» <|
    List.cons Stage.«deriv.2» <|
    List.cons Stage.«deriv.3» <|
    List.cons Stage.«deriv.4» <|
    List.cons Stage.«deriv.5» <|
    List.cons Stage.«deriv.6» <|
    List.cons Stage.«deriv.7» <|
    List.cons Stage.«deriv.8» <|
    List.cons Stage.«deriv.9» <|
    List.cons Stage.«deriv.10» <|
    List.cons Stage.«deriv.11» <|
    List.cons Stage.«deriv.12» <|
    List.cons Stage.«deriv.13» <|
    List.cons Stage.«deriv.14» <|
    List.cons Stage.«deriv.15» <|
    List.cons Stage.«deriv.16» <|
    List.cons Stage.«deriv.17» <|
    List.cons Stage.«deriv.c1» <|
    List.cons Stage.«deriv.c2» <|
    List.cons Stage.«deriv.c3» <|
    List.cons Stage.«deriv.c4» List.nil

def World.wave : WorldData where
  id := "wave"
  name := "지수와 삼각함수"
  requires := List.cons "deriv.17" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "X" <| List.cons "sin" <| List.cons "cos" <| List.cons "exp" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" <| List.cons "D" List.nil
  stages := List.cons Stage.«wave.1» <|
    List.cons Stage.«wave.2» <|
    List.cons Stage.«wave.3» <|
    List.cons Stage.«wave.4» <|
    List.cons Stage.«wave.5» <|
    List.cons Stage.«wave.6» <|
    List.cons Stage.«wave.7» <|
    List.cons Stage.«wave.8» <|
    List.cons Stage.«wave.9» <|
    List.cons Stage.«wave.10» <|
    List.cons Stage.«wave.11» <|
    List.cons Stage.«wave.12» <|
    List.cons Stage.«wave.13» <|
    List.cons Stage.«wave.14» <|
    List.cons Stage.«wave.15» <|
    List.cons Stage.«wave.16» <|
    List.cons Stage.«wave.17» <|
    List.cons Stage.«wave.c1» <|
    List.cons Stage.«wave.c2» <|
    List.cons Stage.«wave.c3» <|
    List.cons Stage.«wave.c4» List.nil

end Garden
