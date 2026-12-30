module

prelude
public import Garden.World.Expand
import Garden.StageCmd
import Garden.Tactic

/-!
# 체 (대수 나무의 맨 위 월드. 본줄기 12스테이지, 도전 3)

펴고 묶기 보스가 연다. 같은 수 `R` 에 역수 `a⁻¹` 가 생긴다. 0 이 아닌 수에는 모두 역수가 있다:
그런 수를 체라고 부른다. 군의 역원과 달리 조건이 붙는다. 그래서 가정 `a ≠ 0` 을 들고 다닌다.

규칙 카드는 석 장이다: `mul_inv` (1번, `a ≠ 0` 이면 `a * a⁻¹ = 1`), `zero_ne_one` (5번, `0 ≠ 1`),
`eq_zero_or_ne` (10번, `a = 0 ∨ a ≠ 0`). 셋째는 논리 나무의 `em` 을 이 수에 맞춰 적은 것이다
(논리 나무의 카드는 이 나무의 손패에 들지 않는다).

새 조작은 없다. `≠` 는 함의 숲에서처럼 화살표로 다룬다: 가정의 `a ≠ 0` 에 카드를 대어 등식으로 바꾸고
(`apply mul_inv at h`), 목표의 `≠` 는 `intro` 로 받는다. "또는"은 부등식 월드와 논리 나무의 `left`, `right`,
`cases` 를 이 나무에 들인다(9번, 11번).

* 1~4번: 0 이 아닌 수의 역수. 앞에서 곱해도 1, 0 이 아닌 수는 지울 수 있다.
* 5~8번: 0 과 1 은 다르다. 역수가 있는 수는 0 이 아니다, 역수의 역수(역수는 하나뿐), 0 이 아닌 수를 곱해 0 이면.
* 9~11번: "또는". 가정을 가르기, 0 인지 아닌지로 나누기, 한쪽 고르기.
* 보스: 곱이 0 이면 둘 중 하나는 0 이다.
-/

public section

namespace Rng

noncomputable instance instInv : Inv R := ⟨model.inv⟩

/-! ## Rule cards -/

theorem mul_inv (a : R) (h : a ≠ 0) : a * a⁻¹ = 1 := model.mul_inv a h

theorem zero_ne_one : (0 : R) ≠ 1 := model.zero_ne_one

/-- 0 이거나 0 이 아니거나. 논리 나무의 `em` 을 이 수의 `a = 0` 에 대해 적은 것이다. -/
theorem eq_zero_or_ne (a : R) : a = 0 ∨ a ≠ 0 := Classical.em (a = 0)

Stage "field.1" "0이 아닌 수의 역수" theorem par: 4
  teaches: "역수 a⁻¹와 규칙 카드 mul_inv: 가정 a ≠ 0에 대면 a * a⁻¹ = 1이 나온다"
  cards: [mul_inv]
  hints: "이 수에 역수(⁻¹)가 생겼습니다. 곱해서 1이 되는 짝입니다. 다만 0에는 그런 짝이 없어서, 규칙 카드 mul_inv는 \"a가 0이 아니다\"라는 가정을 받아야 등식을 내줍니다. 가정 h가 바로 그것입니다."
         "apply에 mul_inv를 올려서 h에 대면 h가 a * a⁻¹ = 1로 바뀝니다. 그 h로 목표의 a * a⁻¹를 1로 바꾸고, one_mul로 1을 지우면 됩니다."
         "apply mul_inv at h, rw [h], rw [one_mul], rfl"
  no_card
  theorem mul_inv_mul (a b : R) (h : a ≠ 0) : a * a⁻¹ * b = b := by
    apply mul_inv at h
    rw [h]
    rw [one_mul]
    rfl

Stage "field.2" "앞에서 곱해도 1" theorem par: 3
  teaches: "역수를 앞에 곱해도 1이다. 목표를 카드가 주는 모양으로 먼저 뒤집는다"
  hints: "역수가 앞에 있어도 곱은 1입니다. 이 수는 곱하는 순서를 바꿔도 되므로, 목표를 뒤집으면 mul_inv가 주는 모양이 됩니다."
         "mul_comm으로 목표를 a * a⁻¹ = 1로 뒤집고, mul_inv를 h에 대면 h가 바로 그 등식이 됩니다. 그대로 내밀면 됩니다."
         "rw [mul_comm], apply mul_inv at h, exact h"
  theorem inv_mul (a : R) (h : a ≠ 0) : a⁻¹ * a = 1 := by
    rw [mul_comm]
    apply mul_inv at h
    exact h

Stage "field.3" "연습: 곱했다가 되돌리기" practice par: 5
  teaches: "0이 아닌 수는 곱한 것을 역수로 되돌릴 수 있다"
  hints: "a를 곱했다가 a의 역수를 곱하면 제자리로 돌아옵니다. 나누기가 하는 일이 이것입니다. 역수와 a가 만나도록 괄호를 옮겨 보세요."
         "앞 판의 카드 inv_mul을 h에 대면 h가 a⁻¹ * a = 1이 됩니다. mul_assoc를 거꾸로 써서 a⁻¹ * a * b로 묶고, h로 1로 바꾼 다음 one_mul로 지우면 됩니다."
         "apply inv_mul at h, rw [← mul_assoc], rw [h], rw [one_mul], rfl"
  no_card
  theorem inv_mul_cancel_left (a b : R) (h : a ≠ 0) : a⁻¹ * (a * b) = b := by
    apply inv_mul at h
    rw [← mul_assoc]
    rw [h]
    rw [one_mul]
    rfl

Stage "field.4" "0이 아니면 지울 수 있다" theorem par: 9
  teaches: "곱의 지우개: 양변에 곱해진 수가 0이 아니면 지울 수 있다"
  hints: "양변에 같은 수 a가 곱해져 있습니다. a가 0이 아니면 지울 수 있습니다. 0이면 안 됩니다(0 * 1 = 0 * 2이지만 1과 2는 다릅니다). b를 1 * b로 적고, 그 1을 a⁻¹ * a로 바꾸면 가정 h가 들어갈 자리가 생깁니다."
         "inv_mul을 ha에 대면 ha가 a⁻¹ * a = 1이 됩니다. one_mul을 거꾸로 써서 목표의 b를 1 * b로 바꾸고(수 칸에 b를 넣습니다), ha를 거꾸로 써서 1을 a⁻¹ * a로 바꿔 주세요. 괄호를 뒤로 옮기면 a⁻¹ * (a * b)가 되고, h로 a * b를 a * c로 바꿀 수 있습니다. 괄호를 되돌리고 ha와 one_mul로 지우면 c가 남습니다."
         "apply inv_mul at ha, rw [← one_mul b], rw [← ha], rw [mul_assoc], rw [h], rw [← mul_assoc], rw [ha], rw [one_mul], rfl"
  theorem mul_left_cancel (a b c : R) (ha : a ≠ 0) (h : a * b = a * c) : b = c := by
    apply inv_mul at ha
    rw [← one_mul b]
    rw [← ha]
    rw [mul_assoc]
    rw [h]
    rw [← mul_assoc]
    rw [ha]
    rw [one_mul]
    rfl

Stage "field.5" "0과 1은 다르다" theorem par: 5
  teaches: "규칙 카드 zero_ne_one. 목표의 ≠는 intro로 받고, 0 = 1이 나오면 모순이다"
  cards: [zero_ne_one]
  hints: "규칙 카드가 한 장 더 왔습니다. 체에서는 0과 1이 다른 수입니다(zero_ne_one). 이것으로 \"역수가 있는 수는 0이 아니다\"를 보일 수 있습니다. 목표의 ≠는 화살표입니다. a가 0이라고 치고 모순을 끌어내면 됩니다."
         "intro로 h2: a = 0을 받으면 목표는 False입니다. h2로 h의 a를 0으로 바꾸고 zero_mul로 줄이면 h는 0 = 1이 됩니다. zero_ne_one을 h에 대면 False가 됩니다."
         "intro, rw [h2] at h, rw [zero_mul] at h, apply zero_ne_one at h, exact h"
  theorem ne_zero_of_mul_eq_one (a b : R) (h : a * b = 1) : a ≠ 0 := by
    intro
    rw [h2] at h
    rw [zero_mul] at h
    apply zero_ne_one at h
    exact h

Stage "field.6" "역수는 0이 아니다" theorem par: 3
  teaches: "0이 아닌 수의 역수도 0이 아니다. 가정을 카드로 두 번 바꾼다"
  hints: "a가 0이 아니면 그 역수도 0이 아닙니다. 역수에는 곱해서 1이 되는 짝(a)이 있기 때문입니다. 앞 판의 카드가 그 말을 해 줍니다."
         "inv_mul을 h에 대면 h가 a⁻¹ * a = 1이 됩니다. 거기에 ne_zero_of_mul_eq_one을 대면 h가 a⁻¹ ≠ 0이 됩니다."
         "apply inv_mul at h, apply ne_zero_of_mul_eq_one at h, exact h"
  theorem inv_ne_zero (a : R) (h : a ≠ 0) : a⁻¹ ≠ 0 := by
    apply inv_mul at h
    apply ne_zero_of_mul_eq_one at h
    exact h

Stage "field.7" "역수의 역수" theorem par: 5
  teaches: "0이 아닌 수는 두 번 뒤집으면 제자리다. a⁻¹⁻¹도 a도 a⁻¹의 역수이고, 역수는 하나뿐이다"
  hints: "역수의 역수는 원래 수입니다. a⁻¹에 곱해서 1이 되는 수를 둘 찾을 수 있습니다. 하나는 a⁻¹⁻¹이고 하나는 a입니다. 펴고 묶기 4번에서 역수는 하나뿐이라는 것을 보았습니다. 가정 h를 두 번 써야 하므로, 한 번은 have로 꺼내 쓰세요. have에 넣은 가정은 사라지지 않습니다."
         "have에 inv_mul을 올리고 h를 넣으면 h2: a⁻¹ * a = 1이 생기고 h는 그대로 남습니다. 남은 h에 inv_ne_zero를 대면 a⁻¹ ≠ 0이 되고, 거기에 mul_inv를 대면 a⁻¹ * a⁻¹⁻¹ = 1이 됩니다. have에 inv_unique를 올리고 h와 h2를 차례로 넣으면 a⁻¹⁻¹ = a가 나옵니다."
         "have h2 := inv_mul h, apply inv_ne_zero at h, apply mul_inv at h, have h3 := inv_unique h h2, exact h3"
  theorem inv_inv (a : R) (h : a ≠ 0) : a⁻¹⁻¹ = a := by
    have h2 := inv_mul h
    apply inv_ne_zero at h
    apply mul_inv at h
    have h3 := inv_unique h h2
    exact h3

Stage "field.8" "0이 아닌 수를 곱해 0이면" theorem par: 3
  teaches: "0을 a * 0으로 적으면 지우개가 받는 모양이 된다"
  hints: "0이 아닌 a에 b를 곱했더니 0입니다. 그러면 b가 0입니다. 4번의 지우개 mul_left_cancel은 양변이 a로 시작해야 쓸 수 있습니다. 가정의 0을 a를 곱한 모양으로 적어 보세요."
         "mul_zero를 거꾸로 써서 h의 0을 a * 0으로 바꿔 주세요(수 칸에 a를 넣습니다). h가 a * b = a * 0이 되면, have에 mul_left_cancel을 올리고 ha와 h를 넣어서 b = 0을 얻을 수 있습니다."
         "rw [← mul_zero a] at h, have h2 := mul_left_cancel ha h, exact h2"
  theorem eq_zero_of_mul_eq_zero (a b : R) (ha : a ≠ 0) (h : a * b = 0) : b = 0 := by
    rw [← mul_zero a] at h
    have h2 := mul_left_cancel ha h
    exact h2

Stage "field.9" "하나가 0이면 곱도 0" theorem par: 7
  teaches: "\"또는\" 가정은 cases로 갈라 갈래마다 따로 푼다"
  tactics: ["cases_or"]
  hints: "가정 h는 \"a가 0이거나 b가 0이다\"입니다. 둘 중 어느 쪽인지는 모릅니다. 그래서 두 경우를 따로 풀어야 합니다. cases가 가정을 갈라 목표를 둘로 만들어 줍니다."
         "cases로 h를 가르면 첫 갈래의 h는 a = 0, 둘째 갈래의 h는 b = 0입니다. 갈래마다 h로 목표의 글자를 0으로 바꾸고, 첫 갈래는 zero_mul, 둘째 갈래는 mul_zero로 끝내면 됩니다."
         "cases h, rw [h], rw [zero_mul], rfl, rw [h], rw [mul_zero], rfl"
  no_card
  theorem mul_eq_zero_of_or (a b : R) (h : a = 0 ∨ b = 0) : a * b = 0 := by
    cases h
    rw [h]
    rw [zero_mul]
    rfl
    rw [h]
    rw [mul_zero]
    rfl

Stage "field.10" "0이거나 아니거나" theorem par: 9
  teaches: "규칙 카드 eq_zero_or_ne: 어떤 수든 0이거나 0이 아니다. have로 꺼내 cases로 가른다"
  cards: [eq_zero_or_ne]
  hints: "이번에는 a가 0인지 아닌지 가정이 없습니다. 그래도 이 등식은 어느 쪽이든 참입니다. 마지막 규칙 카드 eq_zero_or_ne가 \"a는 0이거나 0이 아니다\"를 내줍니다. 그것을 꺼내서 두 경우로 나누세요."
         "have에 eq_zero_or_ne를 올리고 수 칸에 a를 넣으면 h: a = 0 ∨ a ≠ 0이 생깁니다. cases로 갈라 주세요. 첫 갈래에서는 h로 a를 모두 0으로 바꾸면 mul_zero로 끝납니다. 둘째 갈래에서는 mul_inv를 h에 대고 1번처럼 풀면 됩니다."
         "have h := eq_zero_or_ne a, cases h, rw [h], rw [mul_zero], rfl, apply mul_inv at h, rw [h], rw [one_mul], rfl"
  no_card
  theorem mul_inv_mul_self (a : R) : a * a⁻¹ * a = a := by
    have h := eq_zero_or_ne a
    cases h
    rw [h]
    rw [mul_zero]
    rfl
    apply mul_inv at h
    rw [h]
    rw [one_mul]
    rfl

Stage "field.11" "한쪽을 고른다" theorem par: 3
  teaches: "\"또는\" 목표는 left나 right로 보일 쪽을 고른다"
  tactics: ["left", "right"]
  hints: "목표가 \"a가 0이거나 b가 0이다\"입니다. 둘 중 하나만 보이면 됩니다. a는 0이 아니라고 했으므로 보일 수 있는 쪽은 정해져 있습니다."
         "right로 오른쪽 b = 0을 고르세요. have에 8번의 카드 eq_zero_of_mul_eq_zero를 올리고 ha와 h를 넣으면 b = 0이 나옵니다."
         "right, have h2 := eq_zero_of_mul_eq_zero ha h, exact h2"
  no_card
  theorem zero_or_zero_of_ne (a b : R) (ha : a ≠ 0) (h : a * b = 0) : a = 0 ∨ b = 0 := by
    right
    have h2 := eq_zero_of_mul_eq_zero ha h
    exact h2

Stage "field.12" "보스: 곱이 0이면" boss par: 7
  teaches: "체에서는 곱이 0이면 둘 중 하나가 0이다"
  hints: "두 수를 곱해서 0이면 둘 중 하나는 0입니다. 방정식을 인수분해해서 풀 수 있는 까닭이 이것입니다. 이번에는 a가 0인지 아닌지 모릅니다. 모르면 나누면 됩니다."
         "have에 eq_zero_or_ne를 올리고 a를 넣어서 h2: a = 0 ∨ a ≠ 0을 만들고 cases로 갈라 주세요. 첫 갈래는 left를 고르면 h2가 곧 목표입니다. 둘째 갈래는 right를 고르고, 앞 판처럼 eq_zero_of_mul_eq_zero에 h2와 h를 넣으면 됩니다."
         "have h2 := eq_zero_or_ne a, cases h2, left, exact h2, right, have h3 := eq_zero_of_mul_eq_zero h2 h, exact h3"
  unlocks: ["less"]
  theorem mul_eq_zero (a b : R) (h : a * b = 0) : a = 0 ∨ b = 0 := by
    have h2 := eq_zero_or_ne a
    cases h2
    left
    exact h2
    right
    have h3 := eq_zero_of_mul_eq_zero h2 h
    exact h3

Stage "field.c1" "도전: 0이 아닌 둘의 곱" challenge par: 4 difficulty: 1
  teaches: "0이 아닌 수끼리 곱하면 0이 아니다"
  hints: "0이 아닌 두 수를 곱하면 0이 아닙니다. 보스를 뒤집어 읽은 말입니다. 목표의 ≠는 intro로 받을 수 있습니다."
         "intro로 h: a * b = 0을 받고, have에 eq_zero_of_mul_eq_zero를 올려 ha와 h를 넣으면 h2: b = 0이 생깁니다. hb를 h2에 대면 False입니다."
         "intro, have h2 := eq_zero_of_mul_eq_zero ha h, apply hb at h2, exact h2"
  no_card
  theorem mul_ne_zero (a b : R) (ha : a ≠ 0) (hb : b ≠ 0) : a * b ≠ 0 := by
    intro
    have h2 := eq_zero_of_mul_eq_zero ha h
    apply hb at h2
    exact h2

Stage "field.c2" "도전: 제곱해도 그대로인 수" challenge par: 8 difficulty: 2
  teaches: "체에서 제곱해도 그대로인 수는 0과 1뿐이다"
  hints: "환 월드의 보스에서는 모든 수가 제곱해도 그대로인 환을 보았습니다. 체에서는 그런 수가 0과 1 둘뿐입니다. a가 0이 아닐 때는 양변에서 a를 하나 지울 수 있습니다."
         "eq_zero_or_ne로 a가 0일 때와 아닐 때를 나눕니다. 0이면 left입니다. 아니면 right를 고르고, mul_one을 거꾸로 써서 h의 세 번째 a만 a * 1로 바꿔 주세요. h가 a * a = a * 1이 되면 mul_left_cancel에 h2와 h를 넣어 a = 1을 얻습니다."
         "have h2 := eq_zero_or_ne a, cases h2, left, exact h2, right, nth_rw 3 [← mul_one a] at h, have h3 := mul_left_cancel h2 h, exact h3"
  no_card
  theorem idem_zero_or_one (a : R) (h : a * a = a) : a = 0 ∨ a = 1 := by
    have h2 := eq_zero_or_ne a
    cases h2
    left
    exact h2
    right
    nth_rw 3 [← mul_one a] at h
    have h3 := mul_left_cancel h2 h
    exact h3

Stage "field.c3" "도전: 제곱해서 1인 수" challenge par: 13 difficulty: 3
  teaches: "체에서 제곱해서 1인 수는 1과 -1뿐이다. 인수분해하고 보스의 카드로 가른다"
  hints: "제곱해서 1이 되는 수를 찾습니다. 학교에서는 a * a - 1 = 0을 (a + 1) * (a - 1) = 0으로 인수분해해서 풀었습니다. 여기서도 같습니다. 펴고 묶기 7번의 카드가 인수분해를 해 주고, 보스의 카드가 곱을 가릅니다."
         "have에 add_mul_sub를 올리고 a와 1을 넣으면 h2: (a + 1) * (a - 1) = a * a - 1 * 1이 생깁니다. h2에서 h와 mul_one, sub_self를 차례로 쓰면 오른쪽이 0이 됩니다. mul_eq_zero를 h2에 대고 cases로 갈라 주세요. 첫 갈래 a + 1 = 0에서는 right를 고르고, add_comm으로 1 + a = 0으로 뒤집은 다음 환 6번의 카드 eq_neg_of_add_eq_zero를 댑니다. 둘째 갈래 a - 1 = 0에서는 left를 고르고 eq_of_sub_eq_zero를 대면 됩니다."
         "have h2 := add_mul_sub a 1, rw [h] at h2, rw [mul_one] at h2, rw [sub_self] at h2, apply mul_eq_zero at h2, cases h2, right, rw [add_comm] at h2, apply eq_neg_of_add_eq_zero at h2, exact h2, left, apply eq_of_sub_eq_zero at h2, exact h2"
  no_card
  theorem sq_eq_one (a : R) (h : a * a = 1) : a = 1 ∨ a = -1 := by
    have h2 := add_mul_sub a 1
    rw [h] at h2
    rw [mul_one] at h2
    rw [sub_self] at h2
    apply mul_eq_zero at h2
    cases h2
    right
    rw [add_comm] at h2
    apply eq_neg_of_add_eq_zero at h2
    exact h2
    left
    apply eq_of_sub_eq_zero at h2
    exact h2

end Rng

namespace Garden

def World.field : WorldData where
  id := "field"
  name := "체"
  requires := List.cons "expand.11" List.nil
  tree := "algebra"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" <| List.cons "⁻¹" List.nil
  stages := List.cons Stage.«field.1» <| List.cons Stage.«field.2» <| List.cons Stage.«field.3» <|
    List.cons Stage.«field.4» <| List.cons Stage.«field.5» <| List.cons Stage.«field.6» <|
    List.cons Stage.«field.7» <| List.cons Stage.«field.8» <| List.cons Stage.«field.9» <|
    List.cons Stage.«field.10» <| List.cons Stage.«field.11» <| List.cons Stage.«field.12» <|
    List.cons Stage.«field.c1» <| List.cons Stage.«field.c2» <| List.cons Stage.«field.c3» List.nil

end Garden
