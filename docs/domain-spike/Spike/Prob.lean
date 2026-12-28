module

prelude
public import Garden.Spike.Algebra
import Garden.Tactic

/-! # Spike 4: probability from Kolmogorov-style rule cards over an algebra of events,
and expectation as a linear operator. -/

public section

namespace Dom

axiom Ev : Type
@[instance] axiom Ev.instUnion : Union Ev
@[instance] axiom Ev.instInter : Inter Ev
@[instance] axiom Ev.instEmpty : EmptyCollection Ev
@[instance] axiom Ev.instSubset : HasSubset Ev
/-- The sure event. -/
axiom Ω : Ev
axiom Ev.compl : Ev → Ev
postfix:max "ᶜ" => Ev.compl
/-- Probability. -/
axiom P : Ev → K
/-- `Pc A B` is the probability of `A` given `B`. -/
axiom Pc : Ev → Ev → K

/-! ## Rule cards: events -/
theorem inter_comm (A B : Ev) : A ∩ B = B ∩ A := given
theorem union_compl (A : Ev) : A ∪ Aᶜ = Ω := given
theorem inter_compl (A : Ev) : A ∩ Aᶜ = ∅ := given
theorem compl_univ : Ωᶜ = (∅ : Ev) := given
theorem split (A B : Ev) : A ∩ B ∪ A ∩ Bᶜ = A := given
theorem split_disj (A B : Ev) : A ∩ B ∩ (A ∩ Bᶜ) = ∅ := given
theorem union_rest (A B : Ev) : A ∪ B ∩ Aᶜ = A ∪ B := given
theorem rest_disj (A B : Ev) : A ∩ (B ∩ Aᶜ) = ∅ := given
theorem rest_of_subset {A B : Ev} (h : A ⊆ B) : A ∪ B ∩ Aᶜ = B := given

/-! ## Rule cards: probability -/
theorem P_univ : P Ω = 1 := given
theorem P_nonneg (A : Ev) : 0 ≤ P A := given
theorem P_add {A B : Ev} (h : A ∩ B = ∅) : P (A ∪ B) = P A + P B := given
theorem mul_rule (A B : Ev) : Pc A B * P B = P (A ∩ B) := given
theorem le_add_of_nonneg {a b : K} (h : 0 ≤ b) : a ≤ a + b := given
theorem eq_div_of_mul_eq {a b c : K} (hc : c ≠ 0) (h : a * c = b) : a = b / c := given

--@ world: 4 probability
theorem P_compl_add (A : Ev) : P A + P Aᶜ = 1 := by
  have h := inter_compl A
  apply P_add at h
  rw [union_compl] at h
  rw [P_univ] at h
  rw [← h]
  rfl

theorem P_compl (A : Ev) : P Aᶜ = 1 - P A := by
  apply eq_sub_of_add_eq
  apply P_compl_add

theorem P_empty : P ∅ = 0 := by
  have h := P_compl_add Ω
  rw [P_univ] at h
  rw [compl_univ] at h
  apply zero_unique at h
  exact h

theorem P_le_one (A : Ev) : P A ≤ 1 := by
  rw [← P_compl_add A]
  apply le_add_of_nonneg
  apply P_nonneg

theorem P_mono (A B : Ev) (h : A ⊆ B) : P A ≤ P B := by
  apply rest_of_subset at h
  rw [← h]
  have h2 := rest_disj A B
  apply P_add at h2
  rw [h2]
  apply le_add_of_nonneg
  apply P_nonneg

theorem P_union (A B : Ev) : P (A ∪ B) + P (A ∩ B) = P A + P B := by
  have h1 := rest_disj A B
  apply P_add at h1
  rw [union_rest] at h1
  have h2 := split_disj B A
  apply P_add at h2
  rw [split] at h2
  rw [h1]
  rw [h2]
  rw [inter_comm B A]
  rw [add_assoc]
  rw [add_comm (P (B ∩ Aᶜ))]
  rfl

theorem bayes_mul (A B : Ev) : Pc A B * P B = Pc B A * P A := by
  rw [mul_rule]
  rw [mul_rule]
  rw [inter_comm]
  rfl

theorem bayes (A B : Ev) (h : P B ≠ 0) : Pc A B = Pc B A * P A / P B := by
  apply eq_div_of_mul_eq
  exact h
  apply bayes_mul

theorem total_prob (A B : Ev) : P A = Pc A B * P B + Pc A Bᶜ * P Bᶜ := by
  rw [mul_rule]
  rw [mul_rule]
  have h := split_disj A B
  apply P_add at h
  rw [split] at h
  exact h

theorem indep_compl (A B : Ev) (h : P (A ∩ B) = P A * P B) : P (A ∩ Bᶜ) = P A * P Bᶜ := by
  have h1 := split_disj A B
  apply P_add at h1
  rw [split] at h1
  rw [P_compl]
  rw [mul_sub]
  rw [mul_one]
  rw [← h]
  apply eq_sub_of_add_eq
  rw [← h1]
  rfl

/-! ## Expectation -/

axiom RV : Type
@[instance] axiom RV.instCRing : CRing RV
@[instance] axiom RV.instSMul : SMul K RV
/-- Expected value. -/
axiom E : RV → K
axiom Var : RV → K
axiom Cov : RV → RV → K

theorem E_add (X Y : RV) : E (X + Y) = E X + E Y := given
theorem E_smul (a : K) (X : RV) : E (a • X) = a * E X := given
theorem E_one : E 1 = 1 := given
theorem var_eq (X : RV) : Var X = E (X * X) - E X * E X := given
theorem cov_eq (X Y : RV) : Cov X Y = E (X * Y) - E X * E Y := given

--@ world: 4b expectation
theorem E_zero : E 0 = 0 := by
  apply eq_zero_of_add_self
  rw [← E_add]
  rw [add_zero]
  rfl

theorem E_neg (X : RV) : E (-X) = -E X := by
  apply neg_unique
  rw [← E_add]
  rw [add_neg]
  rw [E_zero]
  rfl

theorem E_affine (a b : K) (X : RV) : E (a • X + b • 1) = a * E X + b := by
  rw [E_add]
  rw [E_smul]
  rw [E_smul]
  rw [E_one]
  rw [mul_one]
  rfl

theorem cov_self (X : RV) : Cov X X = Var X := by
  rw [cov_eq]
  rw [var_eq]
  rfl

theorem cov_comm (X Y : RV) : Cov X Y = Cov Y X := by
  rw [cov_eq]
  rw [cov_eq]
  rw [mul_comm X]
  rw [mul_comm (E X)]
  rfl

theorem cov_of_indep (X Y : RV) (h : E (X * Y) = E X * E Y) : Cov X Y = 0 := by
  rw [cov_eq]
  rw [h]
  rw [sub_self]
  rfl

end Dom
