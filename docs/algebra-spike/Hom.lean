module

prelude
public import Garden.Spike.Group
import Garden.Tactic

/-!
# Spike: 대수 나무의 둘째 월드 후보 "닮은 꼴"(준동형)

`f : G → H` 가 곱을 곱으로 보낸다는 것을 가정 `hf` 로 둔다. 정의를 펴는 수(`unfold`)와 "그리고"를 피하려는 것이다.
-/

public section

namespace Alg

variable {G H : Type} [Grp G] [Grp H]

--@ 군 월드에 둘 카드: 제곱해도 그대로면 1
theorem eq_one_of_mul_self {a : G} (h : a * a = a) : a = 1 := by
  apply one_unique at h
  exact h

--@ 1 1 은 1 로 간다
theorem map_one (f : G → H) (hf : ∀ a b, f (a * b) = f a * f b) : f 1 = 1 := by
  have h := hf 1 1
  rw [one_mul] at h
  apply eq_one_of_mul_self
  rw [← h]
  rfl

--@ 2 역원은 역원으로 간다
theorem map_inv (f : G → H) (hf : ∀ a b, f (a * b) = f a * f b) (h1 : f 1 = 1) (a : G) :
    (f a)⁻¹ = f a⁻¹ := by
  apply inv_unique
  rw [← hf]
  rw [mul_inv]
  exact h1

--@ 3 1 로 가는 둘을 곱해도 1 로 간다
theorem ker_mul (f : G → H) (hf : ∀ a b, f (a * b) = f a * f b) (a b : G)
    (ha : f a = 1) (hb : f b = 1) : f (a * b) = 1 := by
  rw [hf]
  rw [ha]
  rw [hb]
  rw [one_mul]
  rfl

--@ 4 켤레도 1 로 간다
theorem ker_conj (f : G → H) (hf : ∀ a b, f (a * b) = f a * f b) (a g : G)
    (ha : f a = 1) : f (g * a * g⁻¹) = f (g * g⁻¹) := by
  rw [hf]
  rw [hf]
  rw [ha]
  rw [mul_one]
  rw [← hf]
  rfl

--@ 도전: 1 로 가는 것이 1 뿐이면 다른 것은 다른 곳으로 간다
theorem inj_of_ker (f : G → H) (hf : ∀ a b, f (a * b) = f a * f b)
    (hinv : ∀ a, (f a)⁻¹ = f a⁻¹) (hk : ∀ a, f a = 1 → a = 1)
    (a b : G) (h : f a = f b) : a = b := by
  have h2 := hf b⁻¹ a
  rw [h] at h2
  rw [← hinv] at h2
  rw [inv_mul] at h2
  apply hk at h2
  rw [← inv_mul b] at h2
  apply mul_left_cancel at h2
  exact h2

end Alg
