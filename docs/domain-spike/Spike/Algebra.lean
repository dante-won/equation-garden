module

prelude
public import Garden.World.Inequality
import Garden.Tactic

/-!
# Spike: the shared algebra deck

One deck of cards for every new type (scalars `K`, vectors `V`, functions `F`, random
variables `RV`): the cards are stated once over two small classes that carry only the
operations. A card marked `:= given` is a rule card (handed over, not proved).
Stages are the theorems proved with `by`.
-/

public section

namespace Dom

/-- "This is handed to the player as a rule card." -/
axiom given {p : Prop} : p

/-- Things you can add: `+`, `-`, `0`. Only the operations; the laws are rule cards. -/
class Grp (α : Type) extends Add α, Neg α, Sub α where
  zero : α

instance instZero {α : Type} [Grp α] : OfNat α 0 := ⟨Grp.zero⟩

/-- Things you can also multiply: `*`, `1`. -/
class CRing (α : Type) extends Grp α, Mul α where
  one : α

instance instOne {α : Type} [CRing α] : OfNat α 1 := ⟨CRing.one⟩

def CRing.two {α : Type} [CRing α] : α := 1 + 1
def CRing.three {α : Type} [CRing α] : α := CRing.two + 1
instance instTwo {α : Type} [CRing α] : OfNat α 2 := ⟨CRing.two⟩
instance instThree {α : Type} [CRing α] : OfNat α 3 := ⟨CRing.three⟩

section group
variable {α : Type} [Grp α]

/-! ## Rule cards: adding -/
theorem add_assoc (a b c : α) : a + b + c = a + (b + c) := given
theorem add_comm (a b : α) : a + b = b + a := given
theorem add_zero (a : α) : a + 0 = a := given
theorem add_neg (a : α) : a + -a = 0 := given
theorem sub_eq (a b : α) : a - b = a + -b := given

--@ world: 1 group
theorem zero_add (a : α) : 0 + a = a := by
  rw [add_comm]
  rw [add_zero]
  rfl

theorem neg_add (a : α) : -a + a = 0 := by
  rw [add_comm]
  rw [add_neg]
  rfl

theorem add_left_cancel {a b c : α} (h : a + b = a + c) : b = c := by
  rw [← zero_add b]
  rw [← neg_add a]
  rw [add_assoc]
  rw [h]
  rw [← add_assoc]
  rw [neg_add]
  rw [zero_add]
  rfl

theorem eq_zero_of_add_self {a : α} (h : a + a = a) : a = 0 := by
  nth_rw 3 [← add_zero a] at h
  apply add_left_cancel at h
  exact h

theorem neg_unique {a b : α} (h : a + b = 0) : b = -a := by
  rw [← add_neg a] at h
  apply add_left_cancel at h
  exact h

theorem zero_unique {a b : α} (h : a + b = a) : b = 0 := by
  nth_rw 2 [← add_zero a] at h
  apply add_left_cancel at h
  exact h

theorem neg_neg (a : α) : - -a = a := by
  have h := neg_add a
  apply neg_unique at h
  rw [← h]
  rfl

theorem sub_self (a : α) : a - a = 0 := by
  rw [sub_eq]
  rw [add_neg]
  rfl

theorem eq_of_sub_eq_zero {a b : α} (h : a - b = 0) : a = b := by
  rw [← add_zero a]
  rw [← neg_add b]
  rw [← add_assoc]
  rw [← sub_eq]
  rw [h]
  rw [zero_add]
  rfl

theorem add_left_comm (a b c : α) : a + (b + c) = b + (a + c) := by
  rw [← add_assoc]
  rw [add_comm a b]
  rw [add_assoc]
  rfl

theorem add_add_add_comm (a b c d : α) : a + b + (c + d) = a + c + (b + d) := by
  rw [add_assoc]
  rw [add_assoc]
  rw [add_left_comm b]
  rfl

theorem eq_sub_of_add_eq {a b c : α} (h : a + b = c) : b = c - a := by
  rw [← h]
  rw [sub_eq]
  rw [add_comm]
  rw [← add_assoc]
  rw [neg_add]
  rw [zero_add]
  rfl

theorem sub_zero (a : α) : a - 0 = a := by
  rw [← add_zero (a - 0)]
  rw [sub_eq]
  rw [add_assoc]
  rw [neg_add]
  rw [add_zero]
  rfl

end group

section ring
variable {α : Type} [CRing α]

/-! ## Rule cards: multiplying -/
theorem mul_assoc (a b c : α) : a * b * c = a * (b * c) := given
theorem mul_comm (a b : α) : a * b = b * a := given
theorem mul_one (a : α) : a * 1 = a := given
theorem mul_add (a b c : α) : a * (b + c) = a * b + a * c := given
theorem two_eq : (2 : α) = 1 + 1 := given
theorem three_eq : (3 : α) = 2 + 1 := given

--@ world: 1 ring
theorem one_mul (a : α) : 1 * a = a := by
  rw [mul_comm]
  rw [mul_one]
  rfl

theorem add_mul (a b c : α) : (a + b) * c = a * c + b * c := by
  rw [mul_comm]
  rw [mul_add]
  rw [mul_comm c a]
  rw [mul_comm c b]
  rfl

theorem mul_zero (a : α) : a * 0 = 0 := by
  apply eq_zero_of_add_self
  rw [← mul_add]
  rw [add_zero]
  rfl

theorem zero_mul (a : α) : 0 * a = 0 := by
  rw [mul_comm]
  rw [mul_zero]
  rfl

theorem mul_neg (a b : α) : a * -b = -(a * b) := by
  apply neg_unique
  rw [← mul_add]
  rw [add_neg]
  rw [mul_zero]
  rfl

theorem neg_mul (a b : α) : -a * b = -(a * b) := by
  rw [mul_comm]
  rw [mul_neg]
  rw [mul_comm]
  rfl

theorem two_mul (a : α) : 2 * a = a + a := by
  rw [two_eq]
  rw [add_mul]
  rw [one_mul]
  rfl

theorem mul_sub (a b c : α) : a * (b - c) = a * b - a * c := by
  rw [sub_eq]
  rw [mul_add]
  rw [mul_neg]
  rw [← sub_eq]
  rfl

theorem neg_mul_neg (a b : α) : -a * -b = a * b := by
  rw [neg_mul]
  rw [mul_neg]
  rw [neg_neg]
  rfl

end ring

/-! ## The scalars -/

axiom K : Type
@[instance] axiom K.instCRing : CRing K
@[instance] axiom K.instLT : LT K
@[instance] axiom K.instLE : LE K
@[instance] axiom K.instDiv : Div K

end Dom
