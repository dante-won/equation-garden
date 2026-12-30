module

prelude
public import Garden.Game
import Garden.StageCmd
import Garden.Tactic

/-!
# 더하기와 빼기 (대수 나무의 환 쪽 첫 월드. 본줄기 18스테이지, 도전 3)

닮은 꼴 보스가 연다. 새 수 `R` 은 더하기 `a + b`, 반대수 `-a`, 0 이 있는 수다(곱하기는 다음 월드 "환"에서 쓴다).
군의 곱하기와 달리 더하는 순서는 바꿔도 된다(`add_comm`). 그래서 규칙 카드가 넉 장이면 된다:
`add_comm`, `add_zero` (1번), `add_neg` (2번), `add_assoc` (3번). 앞쪽 규칙(`zero_add`, `neg_add`)은 판에서 증명한다.

* 1~4번: 앞쪽 규칙과 더했다가 되돌리기.
* 5~11번: 지우기, 반대수는 하나뿐, 반대수의 성질. 군 월드의 3~11번을 더하기로 다시 걷는다.
  순서를 바꿀 수 있어서 `-(a + b) = -a + -b` 는 뒤집히지 않는다.
* 12~17번: 빼기 `a - b` 는 `a + -b` 의 줄임말이다(`sub_def`).
* 보스: 징검다리 `a - b + (b - c) = a - c`.

`R` 이 어떤 환인지는 정하지 않는다. `Rng.model` 은 속을 볼 수 없는 환 하나이고, 판에서 쓸 수 있는 것은
규칙 카드뿐이다. 그래서 여기서 증명한 것은 어느 환에서나 참이다.
-/

public section

namespace Garden

/-- A field: the laws the rule cards of the ring worlds and of the field world state. The worlds
"더하기와 빼기" and "환" never hand out `mul_comm`, so what they prove holds in every ring. The
last three laws (`inv`, `zero_ne_one`, `mul_inv`) are handed out by the world "체" only, so what
the worlds before it prove holds in every commutative ring. -/
structure RingData where
  carrier : Type
  add : carrier → carrier → carrier
  neg : carrier → carrier
  zero : carrier
  mul : carrier → carrier → carrier
  one : carrier
  add_assoc : ∀ a b c, add (add a b) c = add a (add b c)
  add_comm : ∀ a b, add a b = add b a
  add_zero : ∀ a, add a zero = a
  add_neg : ∀ a, add a (neg a) = zero
  mul_assoc : ∀ a b c, mul (mul a b) c = mul a (mul b c)
  mul_comm : ∀ a b, mul a b = mul b a
  mul_one : ∀ a, mul a one = a
  mul_add : ∀ a b c, mul a (add b c) = add (mul a b) (mul a c)
  inv : carrier → carrier
  zero_ne_one : zero ≠ one
  mul_inv : ∀ a, a ≠ zero → mul a (inv a) = one
  /-- The real number tree: an order, and the absolute value. `a ≤ b` is short for
  "`a < b` or `a = b`" and is not a field of its own. -/
  lt : carrier → carrier → Prop
  abs : carrier → carrier
  lt_irrefl : ∀ a, ¬ lt a a
  lt_trans : ∀ a b c, lt a b → lt b c → lt a c
  lt_trichotomy : ∀ a b, lt a b ∨ a = b ∨ lt b a
  add_lt_add_right : ∀ a b c, lt a b → lt (add a c) (add b c)
  mul_pos : ∀ a b, lt zero a → lt zero b → lt zero (mul a b)
  abs_of_nonneg : ∀ a, lt zero a ∨ zero = a → abs a = a
  abs_of_neg : ∀ a, lt a zero → abs a = neg a
  /-- The probability tree: events and their probabilities (`P`, and `Pc A B` for A given B),
  and the elements read as random variables with their expected value `E`. -/
  ev : Type
  einter : ev → ev → ev
  eunion : ev → ev → ev
  ecompl : ev → ev
  enone : ev
  esure : ev
  P : ev → carrier
  Pc : ev → ev → carrier
  E : carrier → carrier
  inter_comm : ∀ a b, einter a b = einter b a
  union_comm : ∀ a b, eunion a b = eunion b a
  inter_assoc : ∀ a b c, einter (einter a b) c = einter a (einter b c)
  union_assoc : ∀ a b c, eunion (eunion a b) c = eunion a (eunion b c)
  inter_union : ∀ a b c, einter a (eunion b c) = eunion (einter a b) (einter a c)
  union_distrib : ∀ a b c, eunion a (einter b c) = einter (eunion a b) (eunion a c)
  inter_univ : ∀ a, einter a esure = a
  union_empty : ∀ a, eunion a enone = a
  inter_compl : ∀ a, einter a (ecompl a) = enone
  union_compl : ∀ a, eunion a (ecompl a) = esure
  P_univ : P esure = one
  P_add : ∀ a b, einter a b = enone → P (eunion a b) = add (P a) (P b)
  mul_rule : ∀ a b, mul (Pc a b) (P b) = P (einter a b)
  E_add : ∀ a b, E (add a b) = add (E a) (E b)
  E_one : E one = one
  E_E_mul : ∀ a b, E (mul (E a) b) = mul (E a) (E b)

/-- The probability of the model: two events, the impossible one and the sure one. -/
private def RingData.prob (a : Bool) : Rat := if a then 1 else 0

/-- There is such a field: the rational numbers, with their order. -/
instance RingData.instNonempty : Nonempty RingData :=
  ⟨{ carrier := Rat, add := fun a b => a + b, neg := fun a => -a, zero := 0,
     mul := fun a b => a * b, one := 1, inv := fun a => a⁻¹,
     add_assoc := Rat.add_assoc, add_comm := Rat.add_comm, add_zero := Rat.add_zero,
     add_neg := Rat.add_neg_cancel,
     mul_assoc := Rat.mul_assoc, mul_comm := Rat.mul_comm, mul_one := Rat.mul_one,
     mul_add := Rat.mul_add,
     zero_ne_one := by decide,
     mul_inv := Rat.mul_inv_cancel,
     lt := fun a b => a < b, abs := fun a => if 0 ≤ a then a else -a,
     lt_irrefl := fun _ => Rat.lt_irrefl,
     lt_trans := fun a b c h1 h2 => by grind,
     lt_trichotomy := fun a b => by grind,
     add_lt_add_right := fun a b c h => by grind,
     mul_pos := fun _ _ => Rat.mul_pos,
     abs_of_nonneg := fun a h => by grind,
     abs_of_neg := fun a h => by grind,
     -- Two events, the impossible one and the sure one, with probabilities 0 and 1.
     ev := Bool, einter := fun a b => a && b, eunion := fun a b => a || b, ecompl := fun a => !a,
     enone := false, esure := true, P := RingData.prob,
     Pc := fun a b => RingData.prob (a && b), E := fun a => a,
     inter_comm := by decide, union_comm := by decide,
     inter_assoc := by decide, union_assoc := by decide,
     inter_union := by decide, union_distrib := by decide,
     inter_univ := by decide, union_empty := by decide,
     inter_compl := by decide, union_compl := by decide,
     P_univ := rfl,
     P_add := fun a b => by revert a b; simp [RingData.prob, Rat.add_zero, Rat.zero_add],
     mul_rule := fun a b => by revert a b; simp [RingData.prob],
     E_add := fun _ _ => rfl, E_one := rfl, E_E_mul := fun _ _ => rfl }⟩

end Garden

namespace Rng

/-- The ring the stages are about. It is opaque: nothing is known about it but that it
is a ring, so what a stage proves holds in every ring. -/
noncomputable opaque model : Garden.RingData

/-- The elements of the ring: the numbers of the ring worlds. -/
@[expose] def R : Type := model.carrier

noncomputable instance instAdd : Add R := ⟨model.add⟩

noncomputable instance instNeg : Neg R := ⟨model.neg⟩

noncomputable instance instMul : Mul R := ⟨model.mul⟩

noncomputable instance instOfNatZero : OfNat R 0 := ⟨model.zero⟩

noncomputable instance instOfNatOne : OfNat R 1 := ⟨model.one⟩

/-- `a - b` is short for `a + -b`. It is a definition of its own, so that `rfl` does not
see through it: the card `sub_def` is the way in. -/
@[expose] noncomputable def sub (a b : R) : R := a + -b

noncomputable instance instSub : Sub R := ⟨sub⟩

/-! ## Rule cards -/

theorem add_assoc (a b c : R) : a + b + c = a + (b + c) := model.add_assoc a b c

theorem add_comm (a b : R) : a + b = b + a := model.add_comm a b

theorem add_zero (a : R) : a + 0 = a := model.add_zero a

theorem add_neg (a : R) : a + -a = 0 := model.add_neg a

theorem sub_def (a b : R) : a - b = a + -b := rfl

Stage "plus.1" "0을 앞에 더해도" theorem par: 3
  teaches: "새 수 R과 규칙 카드: 더하는 순서는 바꿔도 된다"
  cards: [add_comm, add_zero]
  hints: "새 수가 왔습니다. 이 수는 더하기(+)를 하고, 0이 있습니다. 군의 곱하기와 달리 더하는 순서는 바꿔도 됩니다(add_comm). 그래서 규칙 카드가 적습니다. 0을 뒤에 더하면 그대로라는 add_zero는 받았는데, 앞에 더하는 쪽은 못 받았습니다. 우리가 직접 만들어 보세요."
         "add_comm으로 0 + a를 a + 0으로 뒤집고, add_zero로 0을 지우면 됩니다."
         "rw [add_comm], rw [add_zero], rfl"
  theorem zero_add (a : R) : 0 + a = a := by
    rw [add_comm]
    rw [add_zero]
    rfl

Stage "plus.2" "반대수를 앞에 더해도" theorem par: 3
  teaches: "반대수 -a: 더하면 0이 되는 수"
  cards: [add_neg]
  hints: "-a는 a의 반대수입니다. a에 더하면 0이 되는 수입니다(add_neg). 군의 역원이 곱하기에서 하던 일을 더하기에서 합니다. 앞에 더해도 0임을 보이세요."
         "add_comm으로 -a + a를 a + -a로 뒤집으면 add_neg를 쓸 수 있는 모양이 됩니다."
         "rw [add_comm], rw [add_neg], rfl"
  theorem neg_add (a : R) : -a + a = 0 := by
    rw [add_comm]
    rw [add_neg]
    rfl

Stage "plus.3" "더했다가 되돌리기" theorem par: 4
  teaches: "규칙 카드 add_assoc: 괄호를 옮기면 b와 -b가 만난다"
  cards: [add_assoc]
  hints: "b를 더했다가 -b를 더하면 제자리로 돌아옵니다. 지금은 (a + b) + -b로 묶여 있습니다. 괄호를 옮기는 규칙 카드를 새로 받았습니다."
         "add_assoc로 괄호를 뒤로 옮기면 b + -b가 보입니다. 그것을 add_neg로 0으로 바꾸고, 남은 a + 0은 add_zero로 줄이면 됩니다."
         "rw [add_assoc], rw [add_neg], rw [add_zero], rfl"
  theorem add_neg_cancel_right (a b : R) : a + b + -b = a := by
    rw [add_assoc]
    rw [add_neg]
    rw [add_zero]
    rfl

Stage "plus.4" "앞에서 되돌리기" theorem par: 4
  teaches: "괄호를 반대로 옮기고, 방금 만든 앞쪽 규칙을 쓴다"
  hints: "이번에는 되돌리는 -a가 앞에 있습니다. -a와 a가 만나려면 괄호를 어느 쪽으로 옮겨야 하는지 보세요."
         "add_assoc를 거꾸로(←) 쓰면 -a + a + b가 됩니다. 2번에서 만든 neg_add로 -a + a를 0으로 바꾸고, 1번에서 만든 zero_add로 0 + b를 b로 줄여 주세요."
         "rw [← add_assoc], rw [neg_add], rw [zero_add], rfl"
  theorem neg_add_cancel_left (a b : R) : -a + (a + b) = b := by
    rw [← add_assoc]
    rw [neg_add]
    rw [zero_add]
    rfl

Stage "plus.5" "앞에서 지우기" theorem par: 5
  teaches: "지우개를 더하기로: have로 꺼낸 가정을 다듬는다"
  hints: "양변 앞에 같은 a가 더해져 있으면 지울 수 있습니다. 군 월드의 3번과 같은 요령입니다. 방금 받은 카드는 -a + (a + b)를 b로 줄여 줍니다. have로 그 등식을 가정 한 줄로 꺼내면, 그 안의 a + b에 h를 쓸 수 있습니다."
         "have에 neg_add_cancel_left를 올리고 수 칸에 a와 b를 넣으면 h2: -a + (a + b) = b가 생깁니다. h로 h2 안의 a + b를 a + c로 바꾸고, 같은 카드로 h2의 왼쪽을 줄이면 h2는 c = b가 됩니다. 그 가정으로 목표의 c를 b로 바꿔 주세요."
         "have h2 := neg_add_cancel_left a b, rw [h] at h2, rw [neg_add_cancel_left] at h2, rw [h2], rfl"
  theorem add_left_cancel (a b c : R) (h : a + b = a + c) : b = c := by
    have h2 := neg_add_cancel_left a b
    rw [h] at h2
    rw [neg_add_cancel_left] at h2
    rw [h2]
    rfl

Stage "plus.6" "뒤에서 지우기" theorem par: 4
  teaches: "순서를 바꿀 수 있으니, 뒤집어서 앞 판의 지우개를 쓴다"
  hints: "이번에는 같은 a가 양변 뒤에 더해져 있습니다. 군에서는 거울에 비춘 증명을 다시 해야 했지만, 여기서는 순서를 바꿀 수 있습니다. 가정의 양변을 뒤집으면 앞 판의 지우개가 받는 모양이 됩니다."
         "add_comm을 가정에 대고 b + a를 골라서 a + b로 뒤집고, 한 번 더 써서 c + a를 a + c로 뒤집어 주세요. 그러면 add_left_cancel로 b = c를 얻을 수 있습니다."
         "rw [add_comm b a] at h, rw [add_comm c a] at h, apply add_left_cancel at h, exact h"
  theorem add_right_cancel (a b c : R) (h : b + a = c + a) : b = c := by
    rw [add_comm b a] at h
    rw [add_comm c a] at h
    apply add_left_cancel at h
    exact h

Stage "plus.7" "반대수는 하나뿐" theorem par: 4
  teaches: "0을 a + -a로 적으면 지울 수 있다"
  hints: "a에 더해서 0이 되는 수는 -a 하나뿐입니다. 가정의 0을 a로 시작하는 모양으로 바꿔 적으면 지우개를 쓸 수 있습니다."
         "add_neg를 거꾸로 써서 가정의 0을 a + -a로 바꿔 주세요(수 칸에 a를 넣습니다). 가정이 a + b = a + -a가 되면 add_left_cancel로 b = -a를 얻을 수 있습니다. 그 가정으로 목표를 바꾸면 됩니다."
         "rw [← add_neg a] at h, apply add_left_cancel at h, rw [h], rfl"
  theorem neg_unique (a b : R) (h : a + b = 0) : -a = b := by
    rw [← add_neg a] at h
    apply add_left_cancel at h
    rw [h]
    rfl

Stage "plus.8" "반대수의 반대수" theorem par: 3
  teaches: "neg_unique를 목표에 대면 \"반대수인가\"가 \"더해서 0인가\"로 바뀐다"
  hints: "두 번 뒤집으면 제자리입니다. 앞 판의 카드를 목표에 대면 \"-a의 반대수가 a인가\"가 \"-a와 a를 더하면 0인가\"로 바뀝니다."
         "apply에 neg_unique를 올리면 목표가 -a + a = 0이 됩니다. 2번에서 만든 neg_add로 끝내면 됩니다."
         "apply neg_unique, rw [neg_add], rfl"
  theorem neg_neg (a : R) : - -a = a := by
    apply neg_unique
    rw [neg_add]
    rfl

Stage "plus.9" "0의 반대수" theorem par: 3
  teaches: "같은 요령을 한 번 더"
  hints: "0의 반대수는 0입니다. 앞 판과 같은 요령으로 하면 됩니다."
         "apply에 neg_unique를 올리면 목표가 0 + 0 = 0이 됩니다. add_zero로 줄이면 끝납니다."
         "apply neg_unique, rw [add_zero], rfl"
  theorem neg_zero : -(0 : R) = 0 := by
    apply neg_unique
    rw [add_zero]
    rfl

Stage "plus.10" "반대수가 같으면 같다" theorem par: 4
  teaches: "a를 - -a로 적어 가정이 들어갈 자리를 만든다"
  hints: "반대수가 같은 두 수는 같은 수입니다. 가정은 -a에 대한 것인데 목표에는 a뿐입니다. a를 -a가 보이는 모양으로 적어 보세요."
         "neg_neg를 거꾸로 써서 목표의 a를 - -a로 바꿔 주세요(수 칸에 a를 넣습니다). 가정 h로 안쪽의 -a를 -b로 바꾸고, neg_neg로 - -b를 b로 줄이면 됩니다."
         "rw [← neg_neg a], rw [h], rw [neg_neg], rfl"
  theorem neg_inj (a b : R) (h : -a = -b) : a = b := by
    rw [← neg_neg a]
    rw [h]
    rw [neg_neg]
    rfl

Stage "plus.11" "합의 반대수" theorem par: 8
  teaches: "합의 반대수는 반대수의 합이다. 순서를 바꿀 수 있어서 뒤집히지 않는다"
  hints: "군에서는 곱의 역원이 순서를 뒤집었습니다(양말과 신발). 더하기는 순서를 바꿔도 되므로 뒤집을 필요가 없습니다. 그래도 증명은 같은 길로 갑니다. neg_unique로 \"더해서 0인가\"로 바꾸고 가운데부터 지우는 것입니다."
         "apply에 neg_unique를 올리면 a + b + (-a + -b) = 0이 됩니다. add_comm으로 뒤의 -a + -b를 -b + -a로 뒤집으면 b와 -b가 가까워집니다. 괄호를 뒤로 옮기고, add_assoc를 거꾸로 쓰면서 안쪽의 b + (-b + -a)를 골라 b + -b를 묶어 주세요. add_neg와 zero_add로 가운데를 지우면 a + -a가 남습니다."
         "apply neg_unique, rw [add_comm (-a) (-b)], rw [add_assoc], rw [← add_assoc b (-b) (-a)], rw [add_neg], rw [zero_add], rw [add_neg], rfl"
  theorem neg_add_distrib (a b : R) : -(a + b) = -a + -b := by
    apply neg_unique
    rw [add_comm (-a) (-b)]
    rw [add_assoc]
    rw [← add_assoc b (-b) (-a)]
    rw [add_neg]
    rw [zero_add]
    rw [add_neg]
    rfl

Stage "plus.12" "빼기" theorem par: 3
  teaches: "빼기 a - b는 a + -b의 줄임말이다 (규칙 카드 sub_def)"
  cards: [sub_def]
  hints: "빼기가 왔습니다. 이 수에서 a - b는 \"a에 b의 반대수를 더한 것\"의 줄임말입니다. 규칙 카드 sub_def가 줄임말을 풀어 줍니다. 풀고 나면 아는 모양이 나올 것입니다."
         "sub_def로 a - a를 a + -a로 풀고, add_neg로 0으로 바꾸면 됩니다."
         "rw [sub_def], rw [add_neg], rfl"
  theorem sub_self (a : R) : a - a = 0 := by
    rw [sub_def]
    rw [add_neg]
    rfl

Stage "plus.13" "뺐다가 더하기" theorem par: 5
  teaches: "빼기를 풀고 괄호를 옮긴다"
  hints: "b를 뺐다가 b를 더하면 제자리입니다. 빼기를 풀어 적으면 -b와 b가 보입니다."
         "sub_def로 a + -b + b로 풀고, add_assoc로 괄호를 뒤로 옮기면 -b + b가 묶입니다. neg_add로 0으로 바꾸고 add_zero로 줄이면 됩니다."
         "rw [sub_def], rw [add_assoc], rw [neg_add], rw [add_zero], rfl"
  theorem sub_add_cancel (a b : R) : a - b + b = a := by
    rw [sub_def]
    rw [add_assoc]
    rw [neg_add]
    rw [add_zero]
    rfl

Stage "plus.14" "연습: 더했다가 빼기" practice par: 3
  teaches: "빼기를 풀면 3번의 카드가 받는 모양이다"
  hints: "b를 더했다가 b를 빼도 제자리입니다. 빼기를 풀면 3번에서 본 모양이 나옵니다."
         "sub_def로 a + b + -b로 풀면 3번의 카드 add_neg_cancel_right로 한 번에 a로 줄일 수 있습니다."
         "rw [sub_def], rw [add_neg_cancel_right], rfl"
  theorem add_sub_cancel (a b : R) : a + b - b = a := by
    rw [sub_def]
    rw [add_neg_cancel_right]
    rfl

Stage "plus.15" "빼서 0이면 같다" theorem par: 4
  teaches: "가정의 빼기를 풀어 neg_unique와 neg_inj에 차례로 넣는다"
  hints: "a에서 b를 뺐더니 0입니다. 그러면 a와 b는 같은 수입니다. 가정의 빼기를 풀면 \"더해서 0\"의 모양이 됩니다."
         "sub_def를 가정에 쓰면 h는 a + -b = 0이 됩니다. neg_unique를 대면 -a = -b가 되고, neg_inj로 반대수를 벗기면 됩니다."
         "rw [sub_def] at h, apply neg_unique at h, apply neg_inj at h, exact h"
  theorem eq_of_sub_eq_zero (a b : R) (h : a - b = 0) : a = b := by
    rw [sub_def] at h
    apply neg_unique at h
    apply neg_inj at h
    exact h

Stage "plus.16" "방정식 풀기" theorem par: 4
  teaches: "use: a + x = b의 답은 b - a다"
  hints: "a에 무엇을 더하면 b가 되는지 구하세요. 자연수에서는 a가 b보다 크면 답이 없었지만, 이 수에는 빼기가 있어서 언제나 답이 있습니다."
         "use로 b - a를 내놓아 주세요. 남은 목표 a + (b - a) = b는 add_comm으로 뒤집으면 b - a + a가 되고, 13번의 카드 sub_add_cancel로 줄이면 됩니다."
         "use b - a, rw [add_comm], rw [sub_add_cancel], rfl"
  no_card
  theorem exists_add_eq (a b : R) : ∃ x, a + x = b := by
    use b - a
    rw [add_comm]
    rw [sub_add_cancel]
    rfl

Stage "plus.17" "거꾸로 빼기" theorem par: 6
  teaches: "a - b의 반대수는 b - a다. 풀고, 나눠 주고, 다시 줄여 적는다"
  hints: "a - b와 b - a는 서로 반대수입니다. 빼기를 풀고 11번의 카드로 반대수를 나눠 주면 - -b가 나옵니다. 마지막에는 sub_def를 거꾸로 써서 다시 빼기로 줄여 적으면 됩니다."
         "sub_def로 -(a + -b)로 풀고, neg_add_distrib로 -a + - -b로 나눠 주세요. neg_neg로 - -b를 b로 줄이고 add_comm으로 b + -a로 뒤집으면, sub_def를 거꾸로 써서 b - a로 적을 수 있습니다."
         "rw [sub_def], rw [neg_add_distrib], rw [neg_neg], rw [add_comm], rw [← sub_def], rfl"
  theorem neg_sub (a b : R) : -(a - b) = b - a := by
    rw [sub_def]
    rw [neg_add_distrib]
    rw [neg_neg]
    rw [add_comm]
    rw [← sub_def]
    rfl

Stage "plus.18" "보스: 징검다리" boss par: 6
  teaches: "a에서 b로, b에서 c로 건너면 a에서 c로 간 것이다"
  hints: "a - b는 b에서 a까지의 거리 같은 것입니다. a - b와 b - c를 더하면 가운데의 b가 사라지고 a - c가 남습니다. 빼기 둘을 모두 풀면 -b와 b가 가까이 놓입니다."
         "sub_def를 두 번 써서(a - b와 b - c를 차례로 골라 주세요) a + -b + (b + -c)로 풉니다. 괄호를 뒤로 옮기면 -b + (b + -c)가 보이는데, 4번의 카드 neg_add_cancel_left로 -c로 줄일 수 있습니다. 남은 a + -c는 sub_def를 거꾸로 써서 a - c로 적으면 됩니다."
         "rw [sub_def a b], rw [sub_def b c], rw [add_assoc], rw [neg_add_cancel_left], rw [← sub_def], rfl"
  unlocks: ["ring"]
  theorem sub_add_sub (a b c : R) : a - b + (b - c) = a - c := by
    rw [sub_def a b]
    rw [sub_def b c]
    rw [add_assoc]
    rw [neg_add_cancel_left]
    rw [← sub_def]
    rfl

Stage "plus.c1" "도전: 더해도 그대로면" challenge par: 3 difficulty: 1
  teaches: "가정의 한 자리만 바꿔 지우개가 받는 모양으로 만든다"
  hints: "b에 a를 더했는데 b 그대로입니다. 그러면 a는 0입니다. 지우개 add_right_cancel은 양변이 같은 수로 끝나는 등식을 받습니다. 가정의 오른쪽 b도 (무엇) + b로 적을 수 있습니다."
         "zero_add를 거꾸로 써서 가정의 두 번째 b만 0 + b로 바꿔 주세요. 가정이 a + b = 0 + b가 되면 add_right_cancel로 a = 0을 얻을 수 있습니다."
         "nth_rw 2 [← zero_add b] at h, apply add_right_cancel at h, exact h"
  no_card
  theorem eq_zero_of_add_eq_self (a b : R) (h : a + b = b) : a = 0 := by
    nth_rw 2 [← zero_add b] at h
    apply add_right_cancel at h
    exact h

Stage "plus.c2" "도전: 뺀 것을 빼면" challenge par: 7 difficulty: 2
  teaches: "빼기 안의 빼기: 안쪽부터 풀고 반대수를 나눠 준다"
  hints: "b - c를 통째로 빼면 b는 빠지고 c는 도로 더해집니다. 안쪽의 빼기부터 풀어 보세요."
         "sub_def로 안쪽 b - c를 b + -c로 풀고(b와 c를 골라 주세요), 한 번 더 써서 바깥 빼기를 풉니다. neg_add_distrib로 -(b + -c)를 -b + - -c로 나누고 neg_neg로 줄이면 a + (-b + c)가 됩니다. 괄호를 앞으로 옮기고, sub_def를 거꾸로 써서 a + -b를 a - b로 적으면 됩니다."
         "rw [sub_def b c], rw [sub_def], rw [neg_add_distrib], rw [neg_neg], rw [← add_assoc], rw [← sub_def], rfl"
  no_card
  theorem sub_sub_eq (a b c : R) : a - (b - c) = a - b + c := by
    rw [sub_def b c]
    rw [sub_def]
    rw [neg_add_distrib]
    rw [neg_neg]
    rw [← add_assoc]
    rw [← sub_def]
    rfl

Stage "plus.c3" "도전: 옮겨 적기" challenge par: 3 difficulty: 1
  teaches: "등식의 한쪽에서 뺀 것은 반대쪽에 더한 것이다"
  hints: "a에서 b를 뺐더니 c입니다. 그러면 a는 c에 b를 더한 것입니다. 학교에서 \"넘기면 부호가 바뀐다\"고 배운 바로 그것입니다. 목표의 c를 가정으로 풀어 적어 보세요."
         "가정 h를 거꾸로 써서 목표의 c를 a - b로 바꾸면 a = a - b + b가 됩니다. 오른쪽은 13번의 카드 sub_add_cancel로 a로 줄이면 됩니다."
         "rw [← h], rw [sub_add_cancel], rfl"
  no_card
  theorem eq_add_of_sub_eq (a b c : R) (h : a - b = c) : a = c + b := by
    rw [← h]
    rw [sub_add_cancel]
    rfl

end Rng

namespace Garden

def World.plus : WorldData where
  id := "plus"
  name := "더하기와 빼기"
  requires := List.cons "hom.16" List.nil
  tree := "algebra"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" List.nil
  stages := List.cons Stage.«plus.1» <| List.cons Stage.«plus.2» <| List.cons Stage.«plus.3» <|
    List.cons Stage.«plus.4» <| List.cons Stage.«plus.5» <| List.cons Stage.«plus.6» <|
    List.cons Stage.«plus.7» <| List.cons Stage.«plus.8» <| List.cons Stage.«plus.9» <|
    List.cons Stage.«plus.10» <| List.cons Stage.«plus.11» <| List.cons Stage.«plus.12» <|
    List.cons Stage.«plus.13» <| List.cons Stage.«plus.14» <| List.cons Stage.«plus.15» <|
    List.cons Stage.«plus.16» <| List.cons Stage.«plus.17» <| List.cons Stage.«plus.18» <|
    List.cons Stage.«plus.c1» <| List.cons Stage.«plus.c2» <| List.cons Stage.«plus.c3» List.nil

end Garden
