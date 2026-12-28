module

prelude
public import Garden.Spike.Matrix
public import Garden.Spike.LinMap
public import Garden.Spike.Prob
import Garden.Tactic

/-! # Spike: what does not fit. Every theorem here needs a move the game does not have.

`det (A * B) = det A * det B` is not here: 「정돈」 (`simp only` with 15 cards) leaves it open,
see `experiments/DetTidy.lean`, and `experiments/GrindTest.lean` closes it with `grind`. -/

public section

namespace Dom

--@ world: X needs a new move
/-- `↔` needs a move that splits the goal in two (`constructor`). -/
theorem inj_iff_ker {f : V → V} (hf : Additive f) : Inj f ↔ ∀ v, f v = 0 → v = 0 := by
  constructor
  intro hi
  intro v
  intro h
  rw [← map_zero hf] at h
  apply hi at h
  exact h
  intro hk
  intro u
  intro v
  intro h
  apply eq_of_sub_eq_zero
  apply hk
  rw [map_sub hf]
  rw [h]
  rw [sub_self]
  rfl

/-- "Linear" as one word (`∧`) needs the same splitting move, and a move that takes an "and" apart. -/
@[expose, reducible] def Linear (f : V → V) : Prop := Additive f ∧ Scaling f

theorem comp_linear {f g : V → V} (hf : Linear f) (hg : Linear g) : Linear (f ⊚ g) := by
  cases hf with | intro hf1 hf2 => ?_
  cases hg with | intro hg1 hg2 => ?_
  constructor
  apply comp_additive hf1 hg1
  apply comp_scaling hf2 hg2

/-- A definition in the goal has to be opened before `rw` can reach inside it (`unfold`). -/
@[expose, reducible] def Indep (A B : Ev) : Prop := P (A ∩ B) = P A * P B

theorem indep_compl_def (A B : Ev) (h : Indep A B) : Indep A Bᶜ := by
  unfold Indep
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

end Dom
