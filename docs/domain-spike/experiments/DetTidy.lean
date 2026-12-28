import Garden.Spike.Matrix
import Garden.Tactic
/-! Does 「정돈」 cope with det (A * B) = det A * det B?  No: it sorts both sides but cannot cancel
`x + -x` when the two are not next to each other. This file is expected to FAIL with an open goal. -/
open Dom
open M2 (mat)

theorem neg_add_distrib {α : Type} [Grp α] (a b : α) : -(a + b) = -a + -b := given
theorem add_neg_cancel_left {α : Type} [Grp α] (a b : α) : a + (-a + b) = b := given
theorem neg_add_cancel_left {α : Type} [Grp α] (a b : α) : -a + (a + b) = b := given
theorem mul_left_comm {α : Type} [CRing α] (a b c : α) : a * (b * c) = b * (a * c) := given

theorem det_mul (a b c d e f g h : K) : det (mat a b c d * mat e f g h) = det (mat a b c d) * det (mat e f g h) := by
  rw [mul_mat]
  rw [det_mat]
  rw [det_mat]
  rw [det_mat]
  simp only [sub_eq, mul_add, add_mul, mul_neg, neg_mul, neg_neg, neg_add_distrib, mul_comm, mul_left_comm, mul_assoc, add_comm, add_left_comm, add_assoc, add_neg_cancel_left, neg_add_cancel_left]
