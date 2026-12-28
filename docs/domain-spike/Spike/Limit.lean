module

prelude
public import Garden.Spike.LinMap
import Garden.Tactic

/-! # Spike 3(b): ε–N limits of sequences `MyNat → K`. The order on `K`, `abs`, `half`
and `max` come with rule cards; nothing about inequalities is proved here. -/

public section

namespace Dom
open MyNat (succ)

axiom abs : K → K
/-- Half of a number. -/
axiom half : K → K
@[instance] axiom instMaxMyNat : Max MyNat

/-- `s n` gets as close to `L` as you like. -/
@[expose, reducible] def Lim (s : MyNat → K) (L : K) : Prop :=
  ∀ ε, 0 < ε → ∃ N, ∀ n, N ≤ n → abs (s n - L) < ε

/-- The sequence that is always `c`. -/
def const (c : K) : MyNat → K := fun _ => c
/-- The sequence one step ahead. -/
def shift (s : MyNat → K) : MyNat → K := fun n => s (succ n)
def Pi.neg {ι α : Type} [Neg α] (f : ι → α) : ι → α := fun i => -f i
instance instNegPi {ι α : Type} [Neg α] : Neg (ι → α) := ⟨Pi.neg⟩

/-! ## Rule cards -/
theorem const_apply (c : K) (n : MyNat) : const c n = c := by rfl
theorem shift_apply (s : MyNat → K) (n : MyNat) : shift s n = s (succ n) := by rfl
theorem neg_apply {ι α : Type} [Neg α] (f : ι → α) (i : ι) : (-f) i = -f i := by rfl
theorem abs_zero : abs 0 = 0 := given
theorem abs_neg_sub_neg (a b : K) : abs (-a - -b) = abs (a - b) := given
theorem abs_add_lt {a b L M x y : K} (h1 : abs (a - L) < x) (h2 : abs (b - M) < y) : abs (a + b - (L + M)) < x + y := given
theorem half_pos {x : K} (h : 0 < x) : 0 < half x := given
theorem half_add_half (x : K) : half x + half x = x := given
theorem le_of_max_le_left {a b n : MyNat} (h : max a b ≤ n) : a ≤ n := given
theorem le_of_max_le_right {a b n : MyNat} (h : max a b ≤ n) : b ≤ n := given
/-! The same facts in smaller pieces, for `lim_add_raw`. -/
theorem abs_add (x y : K) : abs (x + y) ≤ abs x + abs y := given
theorem add_lt_add {a b x y : K} (h1 : a < x) (h2 : b < y) : a + b < x + y := given
theorem lt_of_le_of_lt {a b c : K} (h1 : a ≤ b) (h2 : b < c) : a < c := given
theorem add_sub_add_comm (a b c d : K) : a + b - (c + d) = a - c + (b - d) := given
theorem le_max_left (a b : MyNat) : a ≤ max a b := given
theorem le_max_right (a b : MyNat) : b ≤ max a b := given
theorem eq_of_forall_abs_lt {L M : K} (h : ∀ ε, 0 < ε → abs (L - M) < ε) : L = M := given
theorem abs_sub_lt {x L M a b : K} (h1 : abs (x - L) < a) (h2 : abs (x - M) < b) : abs (L - M) < a + b := given

--@ world: 3b limits
theorem lim_const (c : K) : Lim (const c) c := by
  intro ε
  intro h
  use 0
  intro n
  intro hn
  rw [const_apply]
  rw [sub_self]
  rw [abs_zero]
  exact h

theorem lim_shift (s : MyNat → K) (L : K) (h : Lim s L) : Lim (shift s) L := by
  intro ε
  intro hε
  have h1 := h ε hε
  obtain h1
  use c
  intro n
  intro hn
  rw [shift_apply]
  apply hc
  apply MyNat.le_succ_of_le
  exact hn

theorem lim_neg (s : MyNat → K) (L : K) (h : Lim s L) : Lim (-s) (-L) := by
  intro ε
  intro hε
  have h1 := h ε hε
  obtain h1
  use c
  intro n
  intro hn
  rw [neg_apply]
  rw [abs_neg_sub_neg]
  apply hc
  exact hn

theorem lim_add (s t : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim t M) : Lim (s + t) (L + M) := by
  intro ε
  intro hε
  have h0 := half_pos hε
  have h1 := hs (half ε) h0
  have h2 := ht (half ε) h0
  obtain h1
  obtain h2
  use max c d
  intro n
  intro hn
  have h3 := le_of_max_le_left hn
  have h4 := le_of_max_le_right hn
  rw [add_apply]
  rw [← half_add_half ε]
  apply abs_add_lt
  apply hc
  exact h3
  apply hd
  exact h4

theorem lim_add_raw (s t : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim t M) : Lim (s + t) (L + M) := by
  intro ε
  intro hε
  have h0 := half_pos hε
  have h1 := hs (half ε) h0
  have h2 := ht (half ε) h0
  obtain h1
  obtain h2
  use max c d
  intro n
  intro hn
  have h3 := le_of_max_le_left hn
  have h4 := le_of_max_le_right hn
  apply hc at h3
  apply hd at h4
  have h5 := add_lt_add h3 h4
  rw [half_add_half] at h5
  have h6 := abs_add (s n - L) (t n - M)
  rw [add_apply]
  rw [add_sub_add_comm]
  have h7 := lt_of_le_of_lt h6 h5
  exact h7

theorem lim_unique (s : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim s M) : L = M := by
  apply eq_of_forall_abs_lt
  intro ε
  intro hε
  have h0 := half_pos hε
  have h1 := hs (half ε) h0
  have h2 := ht (half ε) h0
  obtain h1
  obtain h2
  have h3 := le_max_left c d
  have h4 := le_max_right c d
  apply hc at h3
  apply hd at h4
  have h5 := abs_sub_lt h3 h4
  rw [half_add_half] at h5
  exact h5

end Dom
