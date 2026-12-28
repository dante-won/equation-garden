module

prelude
public import Garden.Spike.Algebra
import Garden.Tactic

/-! # Spike 3(a): rules of differentiation. `F` is "functions of x" as given things that
can be added and multiplied (the shared deck); `D f` is the derivative, `X` the function x. -/

public section

namespace Dom
open MyNat (succ)

axiom F : Type
@[instance] axiom F.instCRing : CRing F
axiom D : F → F
axiom X : F
axiom sin : F
axiom cos : F
axiom exp : F
/-- `f ⊙ g` is `f(g(x))`. -/
axiom F.comp : F → F → F
infixr:90 " ⊙ " => F.comp
@[instance] axiom F.instPow : HPow F MyNat F
/-- A counting number as a constant function. -/
axiom num : MyNat → F

/-! ## Rule cards -/
theorem D_add (f g : F) : D (f + g) = D f + D g := given
theorem D_mul (f g : F) : D (f * g) = D f * g + f * D g := given
theorem D_X : D X = 1 := given
theorem D_one : D (1 : F) = 0 := given
theorem D_sin : D sin = cos := given
theorem D_cos : D cos = -sin := given
theorem D_exp : D exp = exp := given
theorem D_comp (f g : F) : D (f ⊙ g) = D f ⊙ g * D g := given
theorem pow_zero (f : F) : f ^ (0 : MyNat) = 1 := given
theorem pow_succ (f : F) (n : MyNat) : f ^ succ n = f ^ n * f := given
theorem num_zero : num 0 = 0 := given
theorem num_succ (n : MyNat) : num (succ n) = num n + 1 := given

--@ world: 3a derivative rules
theorem D_sq : D (X * X) = 2 * X := by
  rw [D_mul]
  rw [D_X]
  rw [one_mul]
  rw [mul_one]
  rw [← two_mul]
  rfl

theorem D_zero : D (0 : F) = 0 := by
  apply eq_zero_of_add_self
  rw [← D_add]
  rw [add_zero]
  rfl

theorem D_two : D (2 : F) = 0 := by
  rw [two_eq]
  rw [D_add]
  rw [D_one]
  rw [add_zero]
  rfl

theorem D_two_mul (f : F) : D (2 * f) = 2 * D f := by
  rw [D_mul]
  rw [D_two]
  rw [zero_mul]
  rw [zero_add]
  rfl

theorem D_neg (f : F) : D (-f) = -D f := by
  apply neg_unique
  rw [← D_add]
  rw [add_neg]
  rw [D_zero]
  rfl

theorem D_sub (f g : F) : D (f - g) = D f - D g := by
  rw [sub_eq]
  rw [D_add]
  rw [D_neg]
  rw [← sub_eq]
  rfl

theorem D_cube : D (X * X * X) = 3 * (X * X) := by
  rw [D_mul]
  rw [D_sq]
  rw [D_X]
  rw [mul_one]
  rw [three_eq]
  rw [add_mul]
  rw [one_mul]
  rw [mul_assoc]
  rfl

theorem D_mul3 (f g h : F) : D (f * g * h) = D f * g * h + f * D g * h + f * g * D h := by
  rw [D_mul]
  rw [D_mul]
  rw [add_mul]
  rfl

theorem D_sin_cos : D (sin * cos) = cos * cos - sin * sin := by
  rw [D_mul]
  rw [D_sin]
  rw [D_cos]
  rw [mul_neg]
  rw [← sub_eq]
  rfl

theorem D_sin_sq : D (sin ⊙ (X * X)) = cos ⊙ (X * X) * (2 * X) := by
  rw [D_comp]
  rw [D_sin]
  rw [D_sq]
  rfl

theorem D_exp_two : D (exp ⊙ (2 * X)) = 2 * exp ⊙ (2 * X) := by
  rw [D_comp]
  rw [D_exp]
  rw [D_two_mul]
  rw [D_X]
  rw [mul_one]
  rw [mul_comm]
  rfl

theorem D_x_exp : D (X * exp) = (1 + X) * exp := by
  rw [D_mul]
  rw [D_X]
  rw [D_exp]
  rw [add_mul]
  rfl

theorem D_inverse (f g : F) (h : f * g = 1) : D f * g = -(f * D g) := by
  apply neg_unique
  rw [add_comm]
  rw [← D_mul]
  rw [h]
  rw [D_one]
  rfl

theorem D_pow (n : MyNat) : D (X ^ succ n) = num (succ n) * X ^ n := by
  induction n
  rw [pow_succ]
  rw [pow_zero]
  rw [one_mul]
  rw [D_X]
  rw [num_succ]
  rw [num_zero]
  rw [zero_add]
  rw [mul_one]
  rfl
  rw [pow_succ]
  rw [D_mul]
  rw [ih]
  rw [D_X]
  rw [mul_one]
  rw [mul_assoc]
  rw [← pow_succ]
  rw [num_succ (succ k)]
  rw [add_mul]
  rw [one_mul]
  rfl

end Dom
