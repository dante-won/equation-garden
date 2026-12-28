import Garden.Spike.Matrix
import Init.Grind
open Dom
open M2 (mat)

axiom anyData {α : Type} : α

noncomputable instance : Lean.Grind.CommRing K where
  add := (· + ·)
  mul := (· * ·)
  neg := (- ·)
  sub := (· - ·)
  natCast := ⟨fun _ => anyData⟩
  ofNat := fun _ => ⟨anyData⟩
  nsmul := ⟨fun _ _ => anyData⟩
  npow := ⟨fun _ _ => anyData⟩
  intCast := ⟨fun _ => anyData⟩
  zsmul := ⟨fun _ _ => anyData⟩
  add_zero := given
  add_comm := given
  add_assoc := given
  mul_assoc := given
  mul_one := given
  one_mul := given
  left_distrib := given
  right_distrib := given
  zero_mul := given
  mul_zero := given
  pow_zero := given
  pow_succ := given
  ofNat_succ := given
  ofNat_eq_natCast := given
  nsmul_eq_natCast_mul := given
  neg_add_cancel := given
  sub_eq_add_neg := given
  neg_zsmul := given
  zsmul_natCast_eq_nsmul := given
  intCast_ofNat := given
  intCast_neg := given
  mul_comm := given

theorem det_mul (a b c d e f g h : K) : det (mat a b c d * mat e f g h) = det (mat a b c d) * det (mat e f g h) := by
  rw [mul_mat]
  rw [det_mat]
  rw [det_mat]
  rw [det_mat]
  grind
