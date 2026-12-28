module

prelude
public import Garden.Game
import Garden.StageCmd
import Garden.Tactic

/-!
# 군 (대수 나무의 첫 월드. 본줄기 15스테이지, 도전 2)

자연수 나무의 소거 보스가 연다. 새 수 `G` 는 곱하기 `a * b`, 역원 `a⁻¹`, 1 만 있는 수다.
자연수와 달리 곱하는 순서를 바꿀 수 없다(`mul_comm` 이 없다).

규칙 카드는 다섯 장이다: `mul_assoc`, `mul_inv`, `mul_one` (1번), `inv_mul`, `one_mul` (2번).
새 조작은 없다. 소거 월드까지 배운 `rw`, `nth_rw`, `rw … at`, `apply`, `apply … at`, `exact` 로 푼다.
`use` 는 12번에서, `have` 는 보스에서 건넨다(자연수 나무에서 이미 받은 사람에게는 다시 짚어 주는 판이다).

* 1~2번: 곱했다가 되돌리기. 이 두 카드가 3~4번의 지우개가 된다.
* 3~6번: 지우기와 하나뿐임. 6번 `inv_unique` 가 "역원인가"를 "곱해서 1 인가"로 바꿔 준다.
* 7~11번: 역원의 성질. 9번 "양말과 신발"(`mul_inv_rev`)이 보스의 결정타다.
* 12번: 방정식 풀기(`use`). 13~14번: 긴 식에서 괄호 옮기기 연습.
* 보스: 모든 원소가 제 역원이면 순서를 바꿔도 된다.

`G` 가 어떤 군인지는 정하지 않는다. `Grp.model` 은 속을 볼 수 없는 군 하나이고, 판에서 쓸 수 있는 것은
규칙 카드 다섯 장뿐이다. 그래서 여기서 증명한 것은 어느 군에서나 참이다.
-/

public section

namespace Garden

/-- A group: a set with a product, inverses and a `1`, and the five laws the rule cards state. -/
structure GroupData where
  carrier : Type
  mul : carrier → carrier → carrier
  inv : carrier → carrier
  one : carrier
  mul_assoc : ∀ a b c, mul (mul a b) c = mul a (mul b c)
  one_mul : ∀ a, mul one a = a
  mul_one : ∀ a, mul a one = a
  inv_mul : ∀ a, mul (inv a) a = one
  mul_inv : ∀ a, mul a (inv a) = one

/-- There is a group: the one with a single element. -/
instance GroupData.instNonempty : Nonempty GroupData :=
  ⟨{ carrier := Unit, mul := fun _ _ => (), inv := fun _ => (), one := (),
     mul_assoc := fun _ _ _ => rfl, one_mul := fun _ => rfl, mul_one := fun _ => rfl,
     inv_mul := fun _ => rfl, mul_inv := fun _ => rfl }⟩

end Garden

namespace Grp

/-- The group the stages are about. It is opaque: nothing is known about it but that it
is a group, so what a stage proves holds in every group. -/
noncomputable opaque model : Garden.GroupData

/-- The elements of the group: the "numbers" of the algebra tree's first world. The body
is exposed so that the instances below can be written; it says nothing, because `model`
is opaque. -/
@[expose] def G : Type := model.carrier

noncomputable instance instMul : Mul G := ⟨model.mul⟩

noncomputable instance instInv : Inv G := ⟨model.inv⟩

noncomputable instance instOfNatOne : OfNat G 1 := ⟨model.one⟩

/-! ## Rule cards

The five laws of a group. They are handed out, not proved: they are what "group" means. -/

theorem mul_assoc (a b c : G) : a * b * c = a * (b * c) := model.mul_assoc a b c

theorem one_mul (a : G) : 1 * a = a := model.one_mul a

theorem mul_one (a : G) : a * 1 = a := model.mul_one a

theorem inv_mul (a : G) : a⁻¹ * a = 1 := model.inv_mul a

theorem mul_inv (a : G) : a * a⁻¹ = 1 := model.mul_inv a

Stage "group.1" "곱했다가 되돌리기" theorem par: 4
  teaches: "새 수와 규칙 카드: 괄호를 옮기면 역원끼리 만난다"
  cards: [mul_assoc, mul_inv, mul_one]
  hints: "새 나무의 수에는 곱하기(*), 뒤집은 것(⁻¹, 역원), 그리고 1밖에 없습니다. 자연수와 달리 곱하는 순서는 바꿀 수 없습니다. 대신 괄호는 옮길 수 있습니다. b를 곱했다가 b⁻¹를 곱하면 제자리로 돌아옵니다."
         "지금은 (a * b) * b⁻¹로 묶여 있습니다. mul_assoc로 괄호를 뒤로 옮기면 b * b⁻¹가 보이고, mul_inv로 그것을 1로 바꿀 수 있습니다. 남은 a * 1은 mul_one으로 a로 줄이면 됩니다."
         "rw [mul_assoc], rw [mul_inv], rw [mul_one], rfl"
  theorem mul_inv_cancel_right (a b : G) : a * b * b⁻¹ = a := by
    rw [mul_assoc]
    rw [mul_inv]
    rw [mul_one]
    rfl

Stage "group.2" "앞에서 되돌리기" theorem par: 4
  teaches: "괄호를 반대로 옮기기(←), 앞쪽 규칙 inv_mul과 one_mul"
  cards: [inv_mul, one_mul]
  hints: "이번에는 되돌리는 a⁻¹가 앞에 있습니다. 순서를 바꿀 수 없으므로 앞쪽용 규칙 카드 두 장을 새로 받았습니다. a⁻¹와 a가 만나려면 괄호를 어느 쪽으로 옮겨야 하는지 보세요."
         "mul_assoc를 거꾸로(←) 쓰면 a⁻¹ * (a * b)가 a⁻¹ * a * b로 바뀝니다. inv_mul로 a⁻¹ * a를 1로 바꾸고, one_mul로 1 * b를 b로 줄이면 됩니다."
         "rw [← mul_assoc], rw [inv_mul], rw [one_mul], rfl"
  theorem inv_mul_cancel_left (a b : G) : a⁻¹ * (a * b) = b := by
    rw [← mul_assoc]
    rw [inv_mul]
    rw [one_mul]
    rfl

Stage "group.3" "앞에서 지우기" theorem par: 5
  teaches: "have: 카드에 수를 넣어 가정 한 줄을 꺼내고, 그 가정을 다듬는다"
  tactics: ["have"]
  hints: "양변 앞에 같은 a가 곱해져 있으면 지울 수 있습니다. 방금 받은 카드는 a⁻¹ * (a * b)를 b로 줄여 줍니다. 택틱 have는 카드에 수를 넣어서 그 등식을 가정 한 줄로 꺼내 놓습니다. 꺼낸 가정 안에 a * b가 보이므로 h를 쓸 수 있습니다."
         "have에 inv_mul_cancel_left를 올리고 수 칸에 a와 b를 넣으면 가정 h2: a⁻¹ * (a * b) = b가 생깁니다. h2 안의 a * b를 h로 a * c로 바꾸고, 같은 카드로 h2의 왼쪽을 줄이면 h2는 c = b가 됩니다. 그 가정으로 목표의 c를 b로 바꾸면 양변이 같아집니다."
         "have h2 := inv_mul_cancel_left a b, rw [h] at h2, rw [inv_mul_cancel_left] at h2, rw [h2], rfl"
  theorem mul_left_cancel (a b c : G) (h : a * b = a * c) : b = c := by
    have h2 := inv_mul_cancel_left a b
    rw [h] at h2
    rw [inv_mul_cancel_left] at h2
    rw [h2]
    rfl

Stage "group.4" "뒤에서 지우기" theorem par: 5
  teaches: "같은 요령을 거울에 비춰서"
  hints: "앞 판을 거울에 비춘 판입니다. 이번에는 같은 a가 양변 뒤에 곱해져 있습니다. 1번에서 받은 카드가 뒤에서 되돌리는 카드였습니다."
         "have에 mul_inv_cancel_right를 올리고 수 칸에 b와 a를 넣으면 가정 h2: b * a * a⁻¹ = b가 생깁니다. h로 h2 안의 b * a를 c * a로 바꾸고 같은 카드로 줄이면 h2는 c = b가 됩니다. 그 가정으로 목표를 바꿔 주세요."
         "have h2 := mul_inv_cancel_right b a, rw [h] at h2, rw [mul_inv_cancel_right] at h2, rw [h2], rfl"
  theorem mul_right_cancel (a b c : G) (h : b * a = c * a) : b = c := by
    have h2 := mul_inv_cancel_right b a
    rw [h] at h2
    rw [mul_inv_cancel_right] at h2
    rw [h2]
    rfl

Stage "group.5" "1은 하나뿐" theorem par: 3
  teaches: "가정의 한 자리만 바꿔 지우개 카드가 받는 모양으로 만든다"
  hints: "a에 무언가를 곱했는데 그대로라면, 곱한 것은 1일 수밖에 없습니다. 방금 받은 지우개 mul_left_cancel은 양변이 같은 수로 시작하는 등식을 받습니다. 가정의 오른쪽 a도 a * (무엇)으로 적을 수 있습니다."
         "mul_one을 거꾸로 쓰면 a가 a * 1이 됩니다. 거꾸로 쓴 mul_one은 어떤 수에든 맞아서, 바꿀 수를 직접 골라 줘야 합니다. rw에 mul_one을 거꾸로 끼우고 대상을 가정 h로 한 다음, 오른쪽의 a를 골라 주세요. a * e = a * 1이 되면 mul_left_cancel로 e = 1을 얻을 수 있습니다."
         "nth_rw 2 [← mul_one a] at h, apply mul_left_cancel at h, exact h"
  theorem one_unique (a e : G) (h : a * e = a) : e = 1 := by
    nth_rw 2 [← mul_one a] at h
    apply mul_left_cancel at h
    exact h

Stage "group.6" "역원은 하나뿐" theorem par: 4
  teaches: "1을 a * a⁻¹로 적으면 지울 수 있다"
  hints: "a에 곱해서 1이 되는 수는 a⁻¹ 하나뿐입니다. 가정의 오른쪽 1을 a로 시작하는 곱으로 적을 수 있다면, 앞의 a를 지울 수 있습니다."
         "mul_inv를 거꾸로 써서 가정 h에 대면, 1을 무엇의 곱으로 적을지 물어봅니다. a를 고르면 가정의 1이 a * a⁻¹가 됩니다. mul_left_cancel로 b = a⁻¹를 얻고, 그 가정으로 목표의 b를 바꾸면 양변이 같아집니다."
         "rw [← mul_inv a] at h, apply mul_left_cancel at h, rw [h], rfl"
  theorem inv_unique (a b : G) (h : a * b = 1) : a⁻¹ = b := by
    rw [← mul_inv a] at h
    apply mul_left_cancel at h
    rw [h]
    rfl

Stage "group.7" "역원의 역원" theorem par: 3
  teaches: "inv_unique를 목표에 대면 \"역원인가\"가 \"곱해서 1인가\"로 바뀐다"
  hints: "두 번 뒤집으면 제자리로 돌아옵니다. 방금 받은 inv_unique는 화살표 카드라서 목표에 댈 수 있습니다. 목표가 (무엇)⁻¹ = (무엇) 모양이면 \"둘을 곱하면 1인가\"만 보이면 됩니다."
         "inv_unique를 목표에 대면 목표가 a⁻¹ * a = 1로 바뀝니다. 그것은 규칙 카드 inv_mul 그대로입니다."
         "apply inv_unique, rw [inv_mul], rfl"
  theorem inv_inv (a : G) : a⁻¹⁻¹ = a := by
    apply inv_unique
    rw [inv_mul]
    rfl

Stage "group.8" "1의 역원" theorem par: 3
  teaches: "같은 요령을 한 번 더"
  hints: "1은 뒤집어도 1입니다. 앞 판과 같은 요령으로 풀면 됩니다."
         "inv_unique를 목표에 대면 목표가 1 * 1 = 1로 바뀝니다. one_mul로 왼쪽을 1로 줄이면 됩니다."
         "apply inv_unique, rw [one_mul], rfl"
  theorem inv_one : (1 : G)⁻¹ = 1 := by
    apply inv_unique
    rw [one_mul]
    rfl

Stage "group.9" "양말과 신발" theorem par: 7
  teaches: "곱의 역원은 순서가 뒤집힌다. 가운데부터 차례로 사라진다"
  hints: "양말을 신고 신발을 신었다면, 벗을 때는 신발부터 벗습니다. 곱을 뒤집으면 순서도 뒤집힙니다. inv_unique로 \"곱해서 1인가\"로 바꾸면 가운데에서 b와 b⁻¹가 만납니다."
         "inv_unique를 대면 a * b * (b⁻¹ * a⁻¹) = 1이 됩니다. mul_assoc로 괄호를 뒤로 옮기고, mul_assoc를 거꾸로 쓰면서 안쪽의 b * (b⁻¹ * a⁻¹)를 골라서 b * b⁻¹를 묶어 주세요. mul_inv와 one_mul로 가운데를 지우면 a * a⁻¹가 남고, mul_inv를 한 번 더 쓰면 끝납니다."
         "apply inv_unique, rw [mul_assoc], rw [← mul_assoc b b⁻¹ a⁻¹], rw [mul_inv], rw [one_mul], rw [mul_inv], rfl"
  theorem mul_inv_rev (a b : G) : (a * b)⁻¹ = b⁻¹ * a⁻¹ := by
    apply inv_unique
    rw [mul_assoc]
    rw [← mul_assoc b b⁻¹ a⁻¹]
    rw [mul_inv]
    rw [one_mul]
    rw [mul_inv]
    rfl

Stage "group.10" "한쪽이면 반대쪽도" theorem par: 4
  teaches: "가정을 inv_unique에 넣으면 b가 곧 a⁻¹임이 나온다"
  hints: "순서를 바꿀 수 없는데도, 한쪽에서 곱해서 1이면 반대쪽에서 곱해도 1입니다. a * b = 1이라면 b가 어떤 수인지 생각하세요."
         "가정 h를 inv_unique에 넣으면 a⁻¹ = b가 됩니다. 그 가정을 거꾸로 써서 목표의 b를 a⁻¹로 바꾸면 a⁻¹ * a = 1이 되는데, 그것은 inv_mul입니다."
         "apply inv_unique at h, rw [← h], rw [inv_mul], rfl"
  theorem mul_eq_one_comm (a b : G) (h : a * b = 1) : b * a = 1 := by
    apply inv_unique at h
    rw [← h]
    rw [inv_mul]
    rfl

Stage "group.11" "역원이 같으면 같다" theorem par: 4
  teaches: "a를 a⁻¹⁻¹로 적어 가정이 들어갈 자리를 만든다"
  hints: "뒤집은 것이 같으면 원래도 같습니다. 가정은 a⁻¹에 대한 것인데, 목표에는 a⁻¹가 안 보입니다. 7번 카드가 a⁻¹⁻¹를 a로 줄여 줬습니다."
         "inv_inv를 거꾸로 쓰고 목표의 a를 고르면 a가 a⁻¹⁻¹로 바뀝니다. h로 그 안의 a⁻¹를 b⁻¹로 바꾸면 b⁻¹⁻¹ = b가 되고, inv_inv로 왼쪽을 b로 줄이면 됩니다."
         "rw [← inv_inv a], rw [h], rw [inv_inv], rfl"
  theorem inv_inj (a b : G) (h : a⁻¹ = b⁻¹) : a = b := by
    rw [← inv_inv a]
    rw [h]
    rw [inv_inv]
    rfl

Stage "group.12" "방정식 풀기" theorem par: 5
  teaches: "use: 방정식의 답을 직접 내놓기"
  tactics: ["use"]
  hints: "a * x = b를 만족하는 x가 있다는 목표입니다. 택틱 use는 \"이런 수가 있다\"는 목표에 그 수를 직접 내놓습니다. 양변 앞에 a⁻¹를 곱한다고 생각해 보면 x가 무엇인지 보일 것입니다."
         "use를 고르고 a, ⁻¹, *, b 칩으로 a⁻¹ * b를 만들어서 내놓아 주세요. 그러면 a * (a⁻¹ * b) = b가 남습니다. 괄호를 앞으로 옮기면(mul_assoc를 거꾸로) a * a⁻¹가 1이 되고 one_mul로 끝납니다."
         "use a⁻¹ * b, rw [← mul_assoc], rw [mul_inv], rw [one_mul], rfl"
  no_card
  theorem exists_mul_eq (a b : G) : ∃ x, a * x = b := by
    use a⁻¹ * b
    rw [← mul_assoc]
    rw [mul_inv]
    rw [one_mul]
    rfl

Stage "group.13" "연습: 켤레의 곱" practice par: 6
  teaches: "긴 곱에서 괄호를 옮겨 가운데의 a⁻¹ * a를 지운다"
  hints: "a * b * a⁻¹처럼 앞뒤를 a와 a⁻¹로 감싼 것을 b의 켤레라고 부릅니다. 켤레 둘을 곱하면 가운데에서 a⁻¹와 a가 만나서 사라집니다. 2번 카드 inv_mul_cancel_left가 a⁻¹ * (a * …)를 통째로 줄여 줍니다."
         "mul_assoc는 맞는 자리가 여럿이라서 바꿀 곳을 골라 줘야 합니다. 먼저 왼쪽 전체를 골라서 a⁻¹를 뒤쪽 묶음으로 보내고, mul_assoc를 거꾸로 쓰면서 a⁻¹ * (a * c * a⁻¹)를 골라 a⁻¹ * (a * c)를 만들어 주세요. inv_mul_cancel_left로 줄이면 a * b * (c * a⁻¹)가 됩니다. 이제 괄호 옮기기 두 번만 남았습니다."
         "rw [mul_assoc (a * b) a⁻¹ (a * c * a⁻¹)], rw [← mul_assoc a⁻¹ (a * c) a⁻¹], rw [inv_mul_cancel_left], rw [← mul_assoc (a * b) c a⁻¹], rw [mul_assoc a b c], rfl"
  no_card
  theorem conj_mul (a b c : G) : a * b * a⁻¹ * (a * c * a⁻¹) = a * (b * c) * a⁻¹ := by
    rw [mul_assoc (a * b) a⁻¹ (a * c * a⁻¹)]
    rw [← mul_assoc a⁻¹ (a * c) a⁻¹]
    rw [inv_mul_cancel_left]
    rw [← mul_assoc (a * b) c a⁻¹]
    rw [mul_assoc a b c]
    rfl

Stage "group.14" "연습: 바꿔도 되는 둘의 제곱" practice par: 6
  teaches: "가운데의 b * a를 드러내 가정으로 뒤집는다"
  hints: "a와 b의 순서를 바꿔도 된다는 가정이 있습니다. 왼쪽 a * b * (a * b)의 가운데에는 b * a가 숨어 있습니다. 괄호를 옮겨서 그것을 드러내 보세요."
         "mul_assoc로 왼쪽을 a * (b * (a * b))로 만들고, mul_assoc를 거꾸로 쓰면서 b * (a * b)를 골라 a * (b * a * b)로 묶습니다. h를 거꾸로 쓰면 b * a가 a * b로 뒤집힙니다. 이제 괄호를 오른쪽과 같은 모양으로 옮기기만 하면 됩니다."
         "rw [mul_assoc a b (a * b)], rw [← mul_assoc b a b], rw [← h], rw [mul_assoc a b b], rw [← mul_assoc a a (b * b)], rfl"
  no_card
  theorem mul_self_of_comm (a b : G) (h : a * b = b * a) : a * b * (a * b) = a * a * (b * b) := by
    rw [mul_assoc a b (a * b)]
    rw [← mul_assoc b a b]
    rw [← h]
    rw [mul_assoc a b b]
    rw [← mul_assoc a a (b * b)]
    rfl

Stage "group.15" "보스: 모두가 제 역원이면" boss par: 11
  teaches: "\"모든 수에 대해\"라는 가정도 have에 올려 수를 넣는다"
  hints: "어떤 수든 두 번 곱하면 1이 되는 군에서는 곱하는 순서를 바꿔도 됩니다. 가정 h는 \"모든 x에 대해\"라서 어떤 수든 넣어서 쓸 수 있습니다. have에는 카드뿐 아니라 이런 가정도 올릴 수 있습니다. a, b, 그리고 a * b를 넣어 보세요."
         "have에 h를 올리고 수 칸에 a, b, a * b를 차례로 넣어서 가정 셋을 꺼냅니다. 셋을 모두 inv_unique에 넣으면 a⁻¹ = a, b⁻¹ = b, (a * b)⁻¹ = a * b가 됩니다. 모두가 자기 자신의 역원이라는 뜻입니다. 마지막 가정의 왼쪽을 mul_inv_rev(양말과 신발)로 펴면 b⁻¹ * a⁻¹ = a * b가 되고, 앞의 두 가정으로 바꿔 쓰면 b * a = a * b가 됩니다."
         "have h2 := h a, have h3 := h b, have h4 := h (a * b), apply inv_unique at h2, apply inv_unique at h3, apply inv_unique at h4, rw [mul_inv_rev] at h4, rw [h2] at h4, rw [h3] at h4, rw [h4], rfl"
  unlocks: ["hom", "commute"]
  no_card
  theorem comm_of_mul_self (a b : G) (h : ∀ x : G, x * x = 1) : a * b = b * a := by
    have h2 := h a
    have h3 := h b
    have h4 := h (a * b)
    apply inv_unique at h2
    apply inv_unique at h3
    apply inv_unique at h4
    rw [mul_inv_rev] at h4
    rw [h2] at h4
    rw [h3] at h4
    rw [h4]
    rfl

Stage "group.c1" "도전: 제곱이 갈리면" challenge par: 8 difficulty: 2
  teaches: "가정을 다듬어 앞과 뒤에서 하나씩 지운다"
  hints: "14번을 거꾸로 한 것입니다. (a * b)의 제곱이 a의 제곱과 b의 제곱으로 갈린다면, a와 b는 순서를 바꿔도 됩니다. 가정의 양변이 다 a로 시작하고 b로 끝납니다."
         "가정에서 mul_assoc를 두 번 써서(처음에는 왼쪽을 고릅니다) 양변을 a * (…) 모양으로 만들고, mul_left_cancel로 앞의 a를 지웁니다. 남은 b * (a * b) = a * (b * b)의 괄호를 양쪽 다 거꾸로 옮기면 양변이 b로 끝나고, mul_right_cancel로 b * a = a * b를 얻을 수 있습니다."
         "rw [mul_assoc a b (a * b)] at h, rw [mul_assoc] at h, apply mul_left_cancel at h, rw [← mul_assoc b a b] at h, rw [← mul_assoc] at h, apply mul_right_cancel at h, rw [h], rfl"
  no_card
  theorem comm_of_mul_self_eq (a b : G) (h : a * b * (a * b) = a * a * (b * b)) : a * b = b * a := by
    rw [mul_assoc a b (a * b)] at h
    rw [mul_assoc] at h
    apply mul_left_cancel at h
    rw [← mul_assoc b a b] at h
    rw [← mul_assoc] at h
    apply mul_right_cancel at h
    rw [h]
    rfl

Stage "group.c2" "도전: 켤레가 1이면" challenge par: 4 difficulty: 1
  teaches: "1을 a * a⁻¹로 적고 양변에서 지운다"
  hints: "b를 a와 a⁻¹로 감쌌더니 1이 됐습니다. 그러면 b도 1입니다. 6번에서 쓴 요령으로 가정의 1을 바꿔 적어 보세요."
         "mul_inv를 거꾸로 써서 가정에 대고 a를 고르면, 가정이 a * b * a⁻¹ = a * a⁻¹가 됩니다. mul_right_cancel로 뒤의 a⁻¹를 지우면 a * b = a가 나오는데, 그것은 5번 카드 one_unique가 받는 모양입니다."
         "rw [← mul_inv a] at h, apply mul_right_cancel at h, apply one_unique at h, exact h"
  no_card
  theorem eq_one_of_conj (a b : G) (h : a * b * a⁻¹ = 1) : b = 1 := by
    rw [← mul_inv a] at h
    apply mul_right_cancel at h
    apply one_unique at h
    exact h

end Grp

namespace Garden

def World.group : WorldData where
  id := "group"
  name := "군"
  requires := List.cons "cancel.7" List.nil
  tree := "algebra"
  ns := "Grp"
  carrier := "Grp.G"
  useNums := List.cons "1" List.nil
  useOps := List.cons "*" <| List.cons "⁻¹" List.nil
  stages := List.cons Stage.«group.1» <| List.cons Stage.«group.2» <| List.cons Stage.«group.3» <|
    List.cons Stage.«group.4» <| List.cons Stage.«group.5» <| List.cons Stage.«group.6» <|
    List.cons Stage.«group.7» <| List.cons Stage.«group.8» <| List.cons Stage.«group.9» <|
    List.cons Stage.«group.10» <| List.cons Stage.«group.11» <| List.cons Stage.«group.12» <|
    List.cons Stage.«group.13» <| List.cons Stage.«group.14» <| List.cons Stage.«group.15» <|
    List.cons Stage.«group.c1» <| List.cons Stage.«group.c2» List.nil

end Garden
