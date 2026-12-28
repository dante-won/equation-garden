module

prelude
public import Garden.Spike.VecSpace
import Garden.Tactic

/-! # Spike 2(b), 2(c): linear maps as two properties of a function `V → V`; kernels. -/

public section

namespace Dom

/-- `f` keeps sums. -/
@[expose, reducible] def Additive (f : V → V) : Prop := ∀ u v, f (u + v) = f u + f v
/-- `f` keeps scaling. -/
@[expose, reducible] def Scaling (f : V → V) : Prop := ∀ (a : K) v, f (a • v) = a • f v

/-- One map after another. -/
def comp (f g : V → V) : V → V := fun v => f (g v)
infixr:90 " ⊚ " => comp
def Pi.add {ι α : Type} [Add α] (f g : ι → α) : ι → α := fun i => f i + g i
instance instAddPi {ι α : Type} [Add α] : Add (ι → α) := ⟨Pi.add⟩
/-- The map that changes nothing. -/
def idm : V → V := fun v => v

/-! ## Rule cards (definitions) -/
theorem comp_apply (f g : V → V) (v : V) : (f ⊚ g) v = f (g v) := by rfl
theorem add_apply {ι α : Type} [Add α] (f g : ι → α) (i : ι) : (f + g) i = f i + g i := by rfl
theorem idm_apply (v : V) : idm v = v := by rfl

--@ world: 2b linear maps
theorem map_zero {f : V → V} (hf : Additive f) : f 0 = 0 := by
  apply eq_zero_of_add_self
  rw [← hf]
  rw [add_zero]
  rfl

theorem map_neg {f : V → V} (hf : Additive f) (v : V) : f (-v) = -f v := by
  apply neg_unique
  rw [← hf]
  rw [add_neg]
  rw [map_zero hf]
  rfl

theorem map_sub {f : V → V} (hf : Additive f) (u v : V) : f (u - v) = f u - f v := by
  rw [sub_eq]
  rw [hf]
  rw [map_neg hf]
  rw [← sub_eq]
  rfl

theorem map_two {f : V → V} (hf : Additive f) (v : V) : f ((2 : K) • v) = f v + f v := by
  rw [two_smul]
  rw [hf]
  rfl

theorem map_comb {f : V → V} (hf : Additive f) (hs : Scaling f) (a b : K) (u v : V) : f (a • u + b • v) = a • f u + b • f v := by
  rw [hf]
  rw [hs]
  rw [hs]
  rfl

theorem idm_additive : Additive idm := by
  intro u
  intro v
  simp only [idm_apply]

theorem comp_additive {f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f ⊚ g) := by
  intro u
  intro v
  simp only [comp_apply]
  rw [hg]
  rw [hf]
  rfl

theorem comp_additive_by_hand {f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f ⊚ g) := by
  intro u
  intro v
  rw [comp_apply]
  rw [comp_apply]
  rw [comp_apply]
  rw [hg]
  rw [hf]
  rfl

theorem comp_scaling {f g : V → V} (hf : Scaling f) (hg : Scaling g) : Scaling (f ⊚ g) := by
  intro a
  intro v
  simp only [comp_apply]
  rw [hg]
  rw [hf]
  rfl

theorem add_additive {f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f + g) := by
  intro u
  intro v
  simp only [add_apply]
  rw [hf]
  rw [hg]
  rw [add_add_add_comm]
  rfl

theorem add_scaling {f g : V → V} (hf : Scaling f) (hg : Scaling g) : Scaling (f + g) := by
  intro a
  intro v
  simp only [add_apply]
  rw [hf]
  rw [hg]
  rw [smul_add]
  rfl

theorem comp_idm (f : V → V) (v : V) : (f ⊚ idm) v = f v := by
  rw [comp_apply]
  rw [idm_apply]
  rfl

--@ world: 2c kernel
/-- `f` never sends two vectors to the same place. -/
@[expose, reducible] def Inj (f : V → V) : Prop := ∀ u v, f u = f v → u = v

theorem ker_add {f : V → V} (hf : Additive f) (u v : V) (hu : f u = 0) (hv : f v = 0) : f (u + v) = 0 := by
  rw [hf]
  rw [hu]
  rw [hv]
  rw [add_zero]
  rfl

theorem ker_smul {f : V → V} (hs : Scaling f) (a : K) (v : V) (hv : f v = 0) : f (a • v) = 0 := by
  rw [hs]
  rw [hv]
  rw [smul_zero]
  rfl

theorem ker_trivial_of_inj {f : V → V} (hf : Additive f) (hi : Inj f) (v : V) (h : f v = 0) : v = 0 := by
  rw [← map_zero hf] at h
  apply hi at h
  exact h

theorem inj_of_ker_trivial {f : V → V} (hf : Additive f) (hk : ∀ v, f v = 0 → v = 0) : Inj f := by
  intro u
  intro v
  intro h
  apply eq_of_sub_eq_zero
  apply hk
  rw [map_sub hf]
  rw [h]
  rw [sub_self]
  rfl

theorem image_add {f : V → V} (hf : Additive f) (u v : V) : ∃ w, f w = f u + f v := by
  use u + v
  rw [hf]
  rfl

theorem ker_of_both {f g : V → V} (u : V) (hu : f u = 0) (hv : g u = 0) : (f + g) u = 0 := by
  rw [add_apply]
  rw [hu]
  rw [hv]
  rw [add_zero]
  rfl

end Dom
