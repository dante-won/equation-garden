module

prelude
public import Garden.Spike.Algebra
import Garden.Tactic

/-! # Spike 2(d): 2×2 matrices over `K`, written `mat a b c d`. -/

public section

namespace Dom

inductive M2 where
  | mat : K → K → K → K → M2
open M2 (mat)

axiom M2.add : M2 → M2 → M2
axiom M2.mul : M2 → M2 → M2
axiom M2.one : M2
axiom det : M2 → K
axiom tr : M2 → K
axiom tp : M2 → M2
noncomputable instance : Add M2 := ⟨M2.add⟩
noncomputable instance : Mul M2 := ⟨M2.mul⟩
noncomputable instance : OfNat M2 1 := ⟨M2.one⟩

/-! ## Rule cards (definitions) -/
theorem add_mat (a b c d e f g h : K) : mat a b c d + mat e f g h = mat (a + e) (b + f) (c + g) (d + h) := given
theorem mul_mat (a b c d e f g h : K) : mat a b c d * mat e f g h = mat (a * e + b * g) (a * f + b * h) (c * e + d * g) (c * f + d * h) := given
theorem one_mat : (1 : M2) = mat 1 0 0 1 := given
theorem det_mat (a b c d : K) : det (mat a b c d) = a * d - b * c := given
theorem tr_mat (a b c d : K) : tr (mat a b c d) = a + d := given
theorem tp_mat (a b c d : K) : tp (mat a b c d) = mat a c b d := given

--@ world: 2d matrices
theorem mat_add_comm (a b c d e f g h : K) : mat a b c d + mat e f g h = mat e f g h + mat a b c d := by
  rw [add_mat]
  rw [add_mat]
  rw [add_comm a]
  rw [add_comm b]
  rw [add_comm c]
  rw [add_comm d]
  rfl

theorem mat_mul_one (a b c d : K) : mat a b c d * 1 = mat a b c d := by
  rw [one_mat]
  rw [mul_mat]
  simp only [mul_one, mul_zero, add_zero, zero_add]

theorem mat_mul_one_by_hand (a b c d : K) : mat a b c d * 1 = mat a b c d := by
  rw [one_mat]
  rw [mul_mat]
  rw [mul_one]
  rw [mul_zero]
  rw [mul_zero]
  rw [mul_one]
  rw [mul_one]
  rw [mul_zero]
  rw [mul_zero]
  rw [mul_one]
  rw [add_zero]
  rw [zero_add]
  rw [add_zero]
  rw [zero_add]
  rfl

theorem det_one : det 1 = (1 : K) := by
  rw [one_mat]
  rw [det_mat]
  rw [mul_one]
  rw [mul_zero]
  rw [sub_zero]
  rfl

theorem det_tp (a b c d : K) : det (tp (mat a b c d)) = det (mat a b c d) := by
  rw [tp_mat]
  rw [det_mat]
  rw [det_mat]
  rw [mul_comm c]
  rfl

theorem tr_mul_comm (a b c d e f g h : K) : tr (mat a b c d * mat e f g h) = tr (mat e f g h * mat a b c d) := by
  rw [mul_mat]
  rw [mul_mat]
  rw [tr_mat]
  rw [tr_mat]
  simp only [mul_comm, add_comm, add_left_comm, add_assoc]

end Dom
