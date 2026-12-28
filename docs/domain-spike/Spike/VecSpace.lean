module

prelude
public import Garden.Spike.Algebra
import Garden.Tactic

/-! # Spike 2(a): vector space axioms. `V` is given; adding uses the shared deck. -/

public section

namespace Dom

axiom V : Type
@[instance] axiom V.instGrp : Grp V
@[instance] axiom V.instSMul : SMul K V

/-! ## Rule cards: scaling a vector -/
theorem smul_add (a : K) (u v : V) : a • (u + v) = a • u + a • v := given
theorem add_smul (a b : K) (v : V) : (a + b) • v = a • v + b • v := given
theorem mul_smul (a b : K) (v : V) : (a * b) • v = a • b • v := given
theorem one_smul (v : V) : (1 : K) • v = v := given

--@ world: 2a vector space
theorem zero_smul (v : V) : (0 : K) • v = 0 := by
  apply eq_zero_of_add_self
  rw [← add_smul]
  rw [add_zero]
  rfl

theorem smul_zero (a : K) : a • (0 : V) = 0 := by
  apply eq_zero_of_add_self
  rw [← smul_add]
  rw [add_zero]
  rfl

theorem neg_smul (a : K) (v : V) : -a • v = -(a • v) := by
  apply neg_unique
  rw [← add_smul]
  rw [add_neg]
  rw [zero_smul]
  rfl

theorem neg_one_smul (v : V) : (-1 : K) • v = -v := by
  rw [neg_smul]
  rw [one_smul]
  rfl

theorem smul_neg (a : K) (v : V) : a • -v = -(a • v) := by
  apply neg_unique
  rw [← smul_add]
  rw [add_neg]
  rw [smul_zero]
  rfl

theorem two_smul (v : V) : (2 : K) • v = v + v := by
  rw [two_eq]
  rw [add_smul]
  rw [one_smul]
  rfl

theorem smul_sub (a : K) (u v : V) : a • (u - v) = a • u - a • v := by
  rw [sub_eq]
  rw [smul_add]
  rw [smul_neg]
  rw [← sub_eq]
  rfl

theorem neg_smul_neg (a : K) (v : V) : -a • -v = a • v := by
  rw [neg_smul]
  rw [smul_neg]
  rw [neg_neg]
  rfl

theorem smul_comm (a b : K) (v : V) : a • b • v = b • a • v := by
  rw [← mul_smul]
  rw [mul_comm]
  rw [mul_smul]
  rfl

theorem sub_smul (a b : K) (v : V) : (a - b) • v = a • v - b • v := by
  rw [sub_eq]
  rw [add_smul]
  rw [neg_smul]
  rw [← sub_eq]
  rfl

theorem smul_cancel_two (u v : V) (h : u + u = v + v) : (2 : K) • (u - v) = 0 := by
  rw [smul_sub]
  rw [two_smul]
  rw [two_smul]
  rw [h]
  rw [sub_self]
  rfl

end Dom
