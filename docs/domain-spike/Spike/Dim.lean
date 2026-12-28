module

prelude
public import Garden.Spike.Algebra
import Garden.Tactic

/-! # Spike 2(e): dimension facts as rule cards. Subspaces and linear maps of one
finite-dimensional space are given things; `dim` counts in the numbers of the game. -/

public section

namespace Dom

axiom Subsp : Type
axiom Lin : Type
axiom dim : Subsp → MyNat
axiom ker : Lin → Subsp
axiom im : Lin → Subsp
/-- The whole space. -/
axiom whole : Subsp
@[instance] axiom Subsp.instAdd : Add Subsp
@[instance] axiom Subsp.instInter : Inter Subsp
axiom Onto : Lin → Prop

/-! ## Rule cards (theorems of linear algebra, handed over) -/
theorem rank_nullity (f : Lin) : dim (ker f) + dim (im f) = dim whole := given
theorem dim_sum (S T : Subsp) : dim (S + T) + dim (S ∩ T) = dim S + dim T := given
theorem dim_le_whole (S : Subsp) : dim S ≤ dim whole := given
theorem onto_of_dim {f : Lin} (h : dim (im f) = dim whole) : Onto f := given
theorem four_not_le_three : ¬ ((4 : MyNat) ≤ 3) := given
theorem two_add_two : (2 : MyNat) + 2 = 4 := given

--@ world: 2e dimension
theorem dim_im_of_ker_zero (f : Lin) (h : dim (ker f) = 0) : dim (im f) = dim whole := by
  rw [← rank_nullity f]
  rw [h]
  rw [MyNat.zero_add]
  rfl

theorem onto_of_ker_zero (f : Lin) (h : dim (ker f) = 0) : Onto f := by
  apply onto_of_dim
  rw [← rank_nullity f]
  rw [h]
  rw [MyNat.zero_add]
  rfl

theorem dim_direct_sum (S T : Subsp) (h : dim (S ∩ T) = 0) : dim (S + T) = dim S + dim T := by
  rw [← dim_sum]
  rw [h]
  rw [MyNat.add_zero]
  rfl

theorem planes_meet (S T : Subsp) (h3 : dim whole = 3) (hS : dim S = 2) (hT : dim T = 2) : dim (S ∩ T) ≠ 0 := by
  intro h
  have h1 := dim_sum S T
  rw [h] at h1
  rw [MyNat.add_zero] at h1
  rw [hS] at h1
  rw [hT] at h1
  rw [two_add_two] at h1
  have h2 := dim_le_whole (S + T)
  rw [h1] at h2
  rw [h3] at h2
  apply four_not_le_three at h2
  contradiction

end Dom
