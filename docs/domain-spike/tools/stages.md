| sub-world | stage | statement | moves | which moves | widest goal (chars) | widest hyp | outside the allowed set | game server replay |
|---|---|---|---|---|---|---|---|---|
| 1 group | zero_add | `(a : α) : 0 + a = a` | 3 | rw×2, rfl | 9: `0 + a = a` | 0 | - | ok |
| 1 group | neg_add | `(a : α) : -a + a = 0` | 3 | rw×2, rfl | 10: `-a + a = 0` | 0 | - | ok |
| 1 group | add_left_cancel | `{a b c : α} (h : a + b = a + c) : b = c` | 8 | rw×7, rfl | 16: `-a + (a + b) = c` | 17 | - | ok |
| 1 group | eq_zero_of_add_self | `{a : α} (h : a + a = a) : a = 0` | 3 | nth_rw, apply at, exact | 5: `a = 0` | 17 | - | ok |
| 1 group | neg_unique | `{a b : α} (h : a + b = 0) : b = -a` | 3 | rw, apply at, exact | 6: `b = -a` | 18 | - | ok |
| 1 group | zero_unique | `{a b : α} (h : a + b = a) : b = 0` | 3 | nth_rw, apply at, exact | 5: `b = 0` | 17 | - | ok |
| 1 group | neg_neg | `(a : α) : - -a = a` | 4 | have, apply at, rw, rfl | 8: `- -a = a` | 14 | - | ok |
| 1 group | sub_self | `(a : α) : a - a = 0` | 3 | rw×2, rfl | 10: `a + -a = 0` | 0 | - | ok |
| 1 group | eq_of_sub_eq_zero | `{a b : α} (h : a - b = 0) : a = b` | 7 | rw×6, rfl | 16: `a + (-b + b) = b` | 13 | - | ok |
| 1 group | add_left_comm | `(a b c : α) : a + (b + c) = b + (a + c)` | 4 | rw×3, rfl | 25: `a + (b + c) = b + (a + c)` | 0 | - | ok |
| 1 group | add_add_add_comm | `(a b c d : α) : a + b + (c + d) = a + c + (b + d)` | 4 | rw×3, rfl | 37: `a + (b + (c + d)) = a + (c + (b + d))` | 0 | - | ok |
| 1 group | eq_sub_of_add_eq | `{a b c : α} (h : a + b = c) : b = c - a` | 7 | rw×6, rfl | 16: `b = -a + (a + b)` | 13 | - | ok |
| 1 group | sub_zero | `(a : α) : a - 0 = a` | 6 | rw×5, rfl | 16: `a + (-0 + 0) = a` | 0 | - | ok |
| 1 ring | one_mul | `(a : α) : 1 * a = a` | 3 | rw×2, rfl | 9: `1 * a = a` | 0 | - | ok |
| 1 ring | add_mul | `(a b c : α) : (a + b) * c = a * c + b * c` | 5 | rw×4, rfl | 29: `c * a + c * b = a * c + b * c` | 0 | - | ok |
| 1 ring | mul_zero | `(a : α) : a * 0 = 0` | 4 | apply, rw×2, rfl | 21: `a * 0 + a * 0 = a * 0` | 0 | - | ok |
| 1 ring | zero_mul | `(a : α) : 0 * a = 0` | 3 | rw×2, rfl | 9: `0 * a = 0` | 0 | - | ok |
| 1 ring | mul_neg | `(a b : α) : a * -b = -(a * b)` | 5 | apply, rw×3, rfl | 18: `a * b + a * -b = 0` | 0 | - | ok |
| 1 ring | neg_mul | `(a b : α) : -a * b = -(a * b)` | 4 | rw×3, rfl | 19: `-(b * a) = -(a * b)` | 0 | - | ok |
| 1 ring | two_mul | `(a : α) : 2 * a = a + a` | 4 | rw×3, rfl | 21: `1 * a + 1 * a = a + a` | 0 | - | ok |
| 1 ring | mul_sub | `(a b c : α) : a * (b - c) = a * b - a * c` | 5 | rw×4, rfl | 32: `a * b + -(a * c) = a * b - a * c` | 0 | - | ok |
| 1 ring | neg_mul_neg | `(a b : α) : -a * -b = a * b` | 4 | rw×3, rfl | 18: `- -(a * b) = a * b` | 0 | - | ok |
| 3a derivative rules | D_sq | `: D (X * X) = 2 * X` | 6 | rw×5, rfl | 25: `D X * X + X * D X = 2 * X` | 0 | - | ok |
| 3a derivative rules | D_zero | `: D (0 : F) = 0` | 4 | apply, rw×2, rfl | 15: `D 0 + D 0 = D 0` | 0 | - | ok |
| 3a derivative rules | D_two | `: D (2 : F) = 0` | 5 | rw×4, rfl | 13: `D (1 + 1) = 0` | 0 | - | ok |
| 3a derivative rules | D_two_mul | `(f : F) : D (2 * f) = 2 * D f` | 5 | rw×4, rfl | 27: `D 2 * f + 2 * D f = 2 * D f` | 0 | - | ok |
| 3a derivative rules | D_neg | `(f : F) : D (-f) = -D f` | 5 | apply, rw×3, rfl | 16: `D f + D (-f) = 0` | 0 | - | ok |
| 3a derivative rules | D_sub | `(f g : F) : D (f - g) = D f - D g` | 5 | rw×4, rfl | 24: `D f + D (-g) = D f - D g` | 0 | - | ok |
| 3a derivative rules | D_cube | `: D (X * X * X) = 3 * (X * X)` | 9 | rw×8, rfl | 45: `2 * X * X + X * X = 2 * (X * X) + 1 * (X * X)` | 0 | - | ok |
| 3a derivative rules | D_mul3 | `(f g h : F) : D (f * g * h) = D f * g * h + f * D g * h + f * g * D h` | 4 | rw×3, rfl | 81: `D f * g * h + f * D g * h + f * g * D h = D f * g * h + f * D g * h + f * g * D h` | 0 | - | ok |
| 3a derivative rules | D_sin_cos | `: D (sin * cos) = cos * cos - sin * sin` | 6 | rw×5, rfl | 49: `D sin * cos + sin * D cos = cos * cos - sin * sin` | 0 | - | ok |
| 3a derivative rules | D_sin_sq | `: D (sin ⊙ (X * X)) = cos ⊙ (X * X) * (2 * X)` | 4 | rw×3, rfl | 53: `D sin ⊙ (X * X) * D (X * X) = cos ⊙ (X * X) * (2 * X)` | 0 | - | ok |
| 3a derivative rules | D_exp_two | `: D (exp ⊙ (2 * X)) = 2 * exp ⊙ (2 * X)` | 7 | rw×6, rfl | 47: `D exp ⊙ (2 * X) * D (2 * X) = 2 * exp ⊙ (2 * X)` | 0 | - | ok |
| 3a derivative rules | D_x_exp | `: D (X * exp) = (1 + X) * exp` | 5 | rw×4, rfl | 37: `D X * exp + X * D exp = (1 + X) * exp` | 0 | - | ok |
| 3a derivative rules | D_inverse | `(f g : F) (h : f * g = 1) : D f * g = -(f * D g)` | 6 | apply, rw×4, rfl | 21: `f * D g + D f * g = 0` | 13 | - | ok |
| 3a derivative rules | D_pow | `(n : MyNat) : D (X ^ succ n) = num (succ n) * X ^ n` | 21 ⚠ moves | induction, rw×18, rfl×2 | 79: `num k.succ * X ^ k.succ + X ^ k.succ = num k.succ * X ^ k.succ + 1 * X ^ k.succ` | 40 | - | ok |
| 2e dimension | dim_im_of_ker_zero | `(f : Lin) (h : dim (ker f) = 0) : dim (im f) = dim whole` | 4 | rw×3, rfl | 37: `dim (im f) = dim (ker f) + dim (im f)` | 19 | - | ok |
| 2e dimension | onto_of_ker_zero | `(f : Lin) (h : dim (ker f) = 0) : Onto f` | 5 | apply, rw×3, rfl | 37: `dim (im f) = dim (ker f) + dim (im f)` | 19 | - | ok |
| 2e dimension | dim_direct_sum | `(S T : Subsp) (h : dim (S ∩ T) = 0) : dim (S + T) = dim S + dim T` | 4 | rw×3, rfl | 39: `dim (S + T) = dim (S + T) + dim (S ∩ T)` | 19 | - | ok |
| 2e dimension | planes_meet | `(S T : Subsp) (h3 : dim whole = 3) (hS : dim S = 2) (hT : dim T = 2) : dim (S ∩ T) ≠ 0` | 12 ⚠ hyp width | intro, have×2, rw×7, apply at, contradiction | 15: `dim (S ∩ T) ≠ 0` | 46 | - | ok |
| X needs a new move | inj_iff_ker | `{f : V → V} (hf : Additive f) : Inj f ↔ ∀ v, f v = 0 → v = 0` | 17 ⚠ moves | OUTSIDE, intro×7, rw×4, apply at, exact, apply×2, rfl | 36: `(∀ (v : V), f v = 0 → v = 0) → Inj f` | 31 | `constructor` | refused: `constructor` (card_not_owned Iff.intro) |
| X needs a new move | comp_linear | `{f g : V → V} (hf : Linear f) (hg : Linear g) : Linear (f ⊚ g)` | 5 | OUTSIDE×3, apply×2 | 16: `Additive (f ⊚ g)` | 16 | `cases hf with | intro hf1 hf2 => ?_`; `cases hg with | intro hg1 hg2 => ?_`; `constructor` | refused: `cases hf with | intro hf1 hf2 => ?_` (tactic_locked cases) |
| X needs a new move | indep_compl_def | `(A B : Ev) (h : Indep A B) : Indep A Bᶜ` | 11 ⚠ hyp width | OUTSIDE, have, apply at, rw×6, apply, rfl | 32: `P (A ∩ Bᶜ) = P A * 1 - P A * P B` | 48 | `unfold Indep` | refused: `unfold Indep` (card_not_owned Dom.Indep) |
| 3b limits | lim_const | `(c : K) : Lim (const c) c` | 9 | intro×4, use, rw×3, exact | 59: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs (const c n - c) < ε` | 10 | - | ok |
| 3b limits | lim_shift | `(s : MyNat → K) (L : K) (h : Lim s L) : Lim (shift s) L` | 11 ⚠ hyp width | intro×4, have, obtain, use, rw, apply×2, exact | 59: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs (shift s n - L) < ε` | 50 | - | ok |
| 3b limits | lim_neg | `(s : MyNat → K) (L : K) (h : Lim s L) : Lim (-s) (-L)` | 11 ⚠ hyp width | intro×4, have, obtain, use, rw×2, apply, exact | 57: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs ((-s) n - -L) < ε` | 50 | - | ok |
| 3b limits | lim_add | `(s t : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim t M) : Lim (s + t) (L + M)` | 19 ⚠ moves/hyp width | intro×4, have×5, obtain×2, use, rw×2, apply×3, exact×2 | 65: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs ((s + t) n - (L + M)) < ε` | 55 | - | refused: `have h1 := hs (half ε) h0` (card_not_owned Dom.half) |
| 3b limits | lim_add_raw | `(s t : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim t M) : Lim (s + t) (L + M)` | 21 ⚠ moves/hyp width | intro×4, have×8, obtain×2, use, apply at×2, rw×3, exact | 65: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs ((s + t) n - (L + M)) < ε` | 62 | - | refused: `have h1 := hs (half ε) h0` (card_not_owned Dom.half) |
| 3b limits | lim_unique | `(s : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim s M) : L = M` | 15 ⚠ moves/hyp width | apply, intro×2, have×6, obtain×2, apply at×2, rw, exact | 34: `∀ (ε : K), 0 < ε → abs (L - M) < ε` | 55 | - | refused: `have h1 := hs (half ε) h0` (card_not_owned Dom.half) |
| 2b linear maps | map_zero | `{f : V → V} (hf : Additive f) : f 0 = 0` | 4 | apply, rw×2, rfl | 15: `f 0 + f 0 = f 0` | 15 | - | ok |
| 2b linear maps | map_neg | `{f : V → V} (hf : Additive f) (v : V) : f (-v) = -f v` | 5 | apply, rw×3, rfl | 16: `f v + f (-v) = 0` | 15 | - | ok |
| 2b linear maps | map_sub | `{f : V → V} (hf : Additive f) (u v : V) : f (u - v) = f u - f v` | 5 | rw×4, rfl | 24: `f u + f (-v) = f u - f v` | 15 | - | ok |
| 2b linear maps | map_two | `{f : V → V} (hf : Additive f) (v : V) : f ((2 : K) • v) = f v + f v` | 3 | rw×2, rfl | 21: `f (2 • v) = f v + f v` | 15 | - | ok |
| 2b linear maps | map_comb | `{f : V → V} (hf : Additive f) (hs : Scaling f) (a b : K) (u v : V) : f (a • u + b • v) = a • f u + b • f v` | 4 | rw×3, rfl | 41: `f (a • u) + f (b • v) = a • f u + b • f v` | 15 | - | ok |
| 2b linear maps | idm_additive | `: Additive idm` | 3 | intro×2, tidy | 38: `∀ (v : V), idm (u + v) = idm u + idm v` | 0 | - | ok |
| 2b linear maps | comp_additive | `{f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f ⊚ g)` | 6 | intro×2, tidy, rw×2, rfl | 50: `∀ (v : V), (f ⊚ g) (u + v) = (f ⊚ g) u + (f ⊚ g) v` | 15 | - | ok |
| 2b linear maps | comp_additive_by_hand | `{f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f ⊚ g)` | 8 | intro×2, rw×5, rfl | 50: `∀ (v : V), (f ⊚ g) (u + v) = (f ⊚ g) u + (f ⊚ g) v` | 15 | - | ok |
| 2b linear maps | comp_scaling | `{f g : V → V} (hf : Scaling f) (hg : Scaling g) : Scaling (f ⊚ g)` | 6 | intro×2, tidy, rw×2, rfl | 42: `∀ (v : V), (f ⊚ g) (a • v) = a • (f ⊚ g) v` | 14 | - | ok |
| 2b linear maps | add_additive | `{f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f + g)` | 7 | intro×2, tidy, rw×3, rfl | 50: `∀ (v : V), (f + g) (u + v) = (f + g) u + (f + g) v` | 15 | - | ok |
| 2b linear maps | add_scaling | `{f g : V → V} (hf : Scaling f) (hg : Scaling g) : Scaling (f + g)` | 7 | intro×2, tidy, rw×3, rfl | 42: `∀ (v : V), (f + g) (a • v) = a • (f + g) v` | 14 | - | ok |
| 2b linear maps | comp_idm | `(f : V → V) (v : V) : (f ⊚ idm) v = f v` | 3 | rw×2, rfl | 17: `(f ⊚ idm) v = f v` | 0 | - | ok |
| 2c kernel | ker_add | `{f : V → V} (hf : Additive f) (u v : V) (hu : f u = 0) (hv : f v = 0) : f (u + v) = 0` | 5 | rw×4, rfl | 13: `f (u + v) = 0` | 15 | - | ok |
| 2c kernel | ker_smul | `{f : V → V} (hs : Scaling f) (a : K) (v : V) (hv : f v = 0) : f (a • v) = 0` | 4 | rw×3, rfl | 13: `f (a • v) = 0` | 14 | - | ok |
| 2c kernel | ker_trivial_of_inj | `{f : V → V} (hf : Additive f) (hi : Inj f) (v : V) (h : f v = 0) : v = 0` | 3 | rw, apply at, exact | 5: `v = 0` | 15 | - | ok |
| 2c kernel | inj_of_ker_trivial | `{f : V → V} (hf : Additive f) (hk : ∀ v, f v = 0 → v = 0) : Inj f` | 9 | intro×3, apply×2, rw×3, rfl | 28: `∀ (v : V), f u = f v → u = v` | 31 | - | ok |
| 2c kernel | image_add | `{f : V → V} (hf : Additive f) (u v : V) : ∃ w, f w = f u + f v` | 3 | use, rw, rfl | 21: `f (u + v) = f u + f v` | 15 | - | ok |
| 2c kernel | ker_of_both | `{f g : V → V} (u : V) (hu : f u = 0) (hv : g u = 0) : (f + g) u = 0` | 5 | rw×4, rfl | 13: `(f + g) u = 0` | 12 | - | ok |
| 2d matrices | mat_add_comm | `(a b c d e f g h : K) : mat a b c d + mat e f g h = mat e f g h + mat a b c d` | 7 | rw×6, rfl | 73: `mat (a + e) (b + f) (c + g) (d + h) = mat (e + a) (f + b) (g + c) (h + d)` | 0 | - | ok |
| 2d matrices | mat_mul_one | `(a b c d : K) : mat a b c d * 1 = mat a b c d` | 3 | rw×2, tidy | 81: `mat (a * 1 + b * 0) (a * 0 + b * 1) (c * 1 + d * 0) (c * 0 + d * 1) = mat a b c d` | 0 | - | ok |
| 2d matrices | mat_mul_one_by_hand | `(a b c d : K) : mat a b c d * 1 = mat a b c d` | 15 ⚠ moves | rw×14, rfl | 81: `mat (a * 1 + b * 0) (a * 0 + b * 1) (c * 1 + d * 0) (c * 0 + d * 1) = mat a b c d` | 0 | - | ok |
| 2d matrices | det_one | `: det 1 = (1 : K)` | 6 | rw×5, rfl | 21: `det (mat 1 0 0 1) = 1` | 0 | - | ok |
| 2d matrices | det_tp | `(a b c d : K) : det (tp (mat a b c d)) = det (mat a b c d)` | 5 | rw×4, rfl | 42: `det (tp (mat a b c d)) = det (mat a b c d)` | 0 | - | ok |
| 2d matrices | tr_mul_comm | `(a b c d e f g h : K) : tr (mat a b c d * mat e f g h) = tr (mat e f g h * mat a b c d)` | 5 ⚠ goal width | rw×4, tidy | 147: `tr (mat (a * e + b * g) (a * f + b * h) (c * e + d * g) (c * f + d * h)) = tr (mat (e * a + f * c) (e * b + f * d) (g * a + h * c) (g * b + h * d))` | 0 | - | ok |
| 4 probability | P_compl_add | `(A : Ev) : P A + P Aᶜ = 1` | 6 | have, apply at, rw×3, rfl | 14: `P A + P Aᶜ = 1` | 27 | - | ok |
| 4 probability | P_compl | `(A : Ev) : P Aᶜ = 1 - P A` | 2 | apply×2 | 14: `P Aᶜ = 1 - P A` | 0 | - | ok |
| 4 probability | P_empty | `: P ∅ = 0` | 5 | have, rw×2, apply at, exact | 7: `P ∅ = 0` | 18 | - | refused: `have h := P_compl_add Ω` (card_not_owned Dom.Ω) |
| 4 probability | P_le_one | `(A : Ev) : P A ≤ 1` | 3 | rw, apply×2 | 16: `P A ≤ P A + P Aᶜ` | 0 | - | ok |
| 4 probability | P_mono | `(A B : Ev) (h : A ⊆ B) : P A ≤ P B` | 7 | apply at×2, rw×2, have, apply×2 | 22: `P A ≤ P A + P (B ∩ Aᶜ)` | 38 | - | ok |
| 4 probability | P_union | `(A B : Ev) : P (A ∪ B) + P (A ∩ B) = P A + P B` | 12 ⚠ hyp width | have×2, apply at×2, rw×7, rfl | 63: `P A + (P (B ∩ Aᶜ) + P (A ∩ B)) = P A + (P (A ∩ B) + P (B ∩ Aᶜ))` | 48 | - | refused: `rw [add_comm (P (B ∩ Aᶜ))]` (card_not_owned Dom.P) |
| 4 probability | bayes_mul | `(A B : Ev) : Pc A B * P B = Pc B A * P A` | 4 | rw×3, rfl | 27: `Pc A B * P B = Pc B A * P A` | 0 | - | ok |
| 4 probability | bayes | `(A B : Ev) (h : P B ≠ 0) : Pc A B = Pc B A * P A / P B` | 3 | apply×2, exact | 27: `Pc A B = Pc B A * P A / P B` | 11 | - | ok |
| 4 probability | total_prob | `(A B : Ev) : P A = Pc A B * P B + Pc A Bᶜ * P Bᶜ` | 6 ⚠ hyp width | rw×3, have, apply at, exact | 35: `P A = Pc A B * P B + Pc A Bᶜ * P Bᶜ` | 47 | - | ok |
| 4 probability | indep_compl | `(A B : Ev) (h : P (A ∩ B) = P A * P B) : P (A ∩ Bᶜ) = P A * P Bᶜ` | 10 ⚠ hyp width | have, apply at, rw×6, apply, rfl | 32: `P (A ∩ Bᶜ) = P A * 1 - P A * P B` | 48 | - | ok |
| 4b expectation | E_zero | `: E 0 = 0` | 4 | apply, rw×2, rfl | 15: `E 0 + E 0 = E 0` | 0 | - | ok |
| 4b expectation | E_neg | `(X : RV) : E (-X) = -E X` | 5 | apply, rw×3, rfl | 16: `E X + E (-X) = 0` | 0 | - | ok |
| 4b expectation | E_affine | `(a b : K) (X : RV) : E (a • X + b • 1) = a * E X + b` | 6 | rw×5, rfl | 35: `E (a • X) + E (b • 1) = a * E X + b` | 0 | - | ok |
| 4b expectation | cov_self | `(X : RV) : Cov X X = Var X` | 3 | rw×2, rfl | 45: `E (X * X) - E X * E X = E (X * X) - E X * E X` | 0 | - | ok |
| 4b expectation | cov_comm | `(X Y : RV) : Cov X Y = Cov Y X` | 5 | rw×4, rfl | 45: `E (X * Y) - E X * E Y = E (Y * X) - E Y * E X` | 0 | - | refused: `rw [mul_comm (E X)]` (card_not_owned Dom.E) |
| 4b expectation | cov_of_indep | `(X Y : RV) (h : E (X * Y) = E X * E Y) : Cov X Y = 0` | 4 | rw×3, rfl | 25: `E (X * Y) - E X * E Y = 0` | 25 | - | ok |
| 2a vector space | zero_smul | `(v : V) : (0 : K) • v = 0` | 4 | apply, rw×2, rfl | 21: `0 • v + 0 • v = 0 • v` | 0 | - | ok |
| 2a vector space | smul_zero | `(a : K) : a • (0 : V) = 0` | 4 | apply, rw×2, rfl | 21: `a • 0 + a • 0 = a • 0` | 0 | - | ok |
| 2a vector space | neg_smul | `(a : K) (v : V) : -a • v = -(a • v)` | 5 | apply, rw×3, rfl | 18: `a • v + -a • v = 0` | 0 | - | ok |
| 2a vector space | neg_one_smul | `(v : V) : (-1 : K) • v = -v` | 3 | rw×2, rfl | 13: `-(1 • v) = -v` | 0 | - | ok |
| 2a vector space | smul_neg | `(a : K) (v : V) : a • -v = -(a • v)` | 5 | apply, rw×3, rfl | 18: `a • v + a • -v = 0` | 0 | - | ok |
| 2a vector space | two_smul | `(v : V) : (2 : K) • v = v + v` | 4 | rw×3, rfl | 21: `1 • v + 1 • v = v + v` | 0 | - | ok |
| 2a vector space | smul_sub | `(a : K) (u v : V) : a • (u - v) = a • u - a • v` | 5 | rw×4, rfl | 32: `a • u + -(a • v) = a • u - a • v` | 0 | - | ok |
| 2a vector space | neg_smul_neg | `(a : K) (v : V) : -a • -v = a • v` | 4 | rw×3, rfl | 18: `- -(a • v) = a • v` | 0 | - | ok |
| 2a vector space | smul_comm | `(a b : K) (v : V) : a • b • v = b • a • v` | 4 | rw×3, rfl | 23: `(a * b) • v = b • a • v` | 0 | - | ok |
| 2a vector space | sub_smul | `(a b : K) (v : V) : (a - b) • v = a • v - b • v` | 5 | rw×4, rfl | 32: `a • v + -(b • v) = a • v - b • v` | 0 | - | ok |
| 2a vector space | smul_cancel_two | `(u v : V) (h : u + u = v + v) : (2 : K) • (u - v) = 0` | 6 | rw×5, rfl | 19: `u + u - (v + v) = 0` | 17 | - | ok |
