module

prelude
public import Garden.World.Order
import Garden.Tactic

/-!
# Spike: 대수 나무의 첫 월드 "군"

곱하기, 역원, 1 만 있는 수 `G` 를 직접 정의한다. `:= given` 으로 끝나는 정리는 규칙 카드이고
(건네받는 것), `by` 로 증명한 정리가 판이다. 한 줄이 한 수다.
-/

public section

namespace Alg

/-- "이것은 규칙 카드로 건넨다." -/
axiom given {p : Prop} : p

/-- 곱하기, 역원, 1. 연산만 있고 법칙은 규칙 카드다. -/
class Grp (α : Type) extends Mul α, Inv α where
  one : α

instance instOne {α : Type} [Grp α] : OfNat α 1 := ⟨Grp.one⟩

variable {G : Type} [Grp G]

/-! ## 규칙 카드 다섯 장 -/
theorem mul_assoc (a b c : G) : a * b * c = a * (b * c) := given
theorem one_mul (a : G) : 1 * a = a := given
theorem mul_one (a : G) : a * 1 = a := given
theorem inv_mul (a : G) : a⁻¹ * a = 1 := given
theorem mul_inv (a : G) : a * a⁻¹ = 1 := given

--@ 1 곱했다가 되돌리기
theorem mul_inv_cancel_right (a b : G) : a * b * b⁻¹ = a := by
  rw [mul_assoc]
  rw [mul_inv]
  rw [mul_one]
  rfl

--@ 2 앞에서 되돌리기
theorem inv_mul_cancel_left (a b : G) : a⁻¹ * (a * b) = b := by
  rw [← mul_assoc]
  rw [inv_mul]
  rw [one_mul]
  rfl

--@ 3 앞에서 지우기
theorem mul_left_cancel {a b c : G} (h : a * b = a * c) : b = c := by
  rw [← inv_mul_cancel_left a b]
  rw [h]
  rw [inv_mul_cancel_left]
  rfl

--@ 4 뒤에서 지우기
theorem mul_right_cancel {a b c : G} (h : b * a = c * a) : b = c := by
  rw [← mul_inv_cancel_right b a]
  rw [h]
  rw [mul_inv_cancel_right]
  rfl

--@ 5 1 은 하나뿐
theorem one_unique {a e : G} (h : a * e = a) : e = 1 := by
  nth_rw 2 [← mul_one a] at h
  apply mul_left_cancel at h
  exact h

--@ 6 역원은 하나뿐
theorem inv_unique {a b : G} (h : a * b = 1) : a⁻¹ = b := by
  rw [← mul_inv a] at h
  apply mul_left_cancel at h
  rw [h]
  rfl

--@ 7 역원의 역원
theorem inv_inv (a : G) : a⁻¹⁻¹ = a := by
  apply inv_unique
  rw [inv_mul]
  rfl

--@ 8 1 의 역원
theorem inv_one : (1 : G)⁻¹ = 1 := by
  apply inv_unique
  rw [one_mul]
  rfl

--@ 9 양말과 신발
theorem mul_inv_rev (a b : G) : (a * b)⁻¹ = b⁻¹ * a⁻¹ := by
  apply inv_unique
  rw [mul_assoc]
  rw [← mul_assoc b]
  rw [mul_inv]
  rw [one_mul]
  rw [mul_inv]
  rfl

--@ 10 한쪽에서 역원이면 반대쪽에서도
theorem mul_eq_one_comm {a b : G} (h : a * b = 1) : b * a = 1 := by
  apply inv_unique at h
  rw [← h]
  rw [inv_mul]
  rfl

--@ 11 역원이 같으면 같다
theorem inv_inj {a b : G} (h : a⁻¹ = b⁻¹) : a = b := by
  rw [← inv_inv a]
  rw [h]
  rw [inv_inv]
  rfl

--@ 12 방정식 풀기
theorem solve (a b : G) : ∃ x, a * x = b := by
  use a⁻¹ * b
  rw [← mul_assoc]
  rw [mul_inv]
  rw [one_mul]
  rfl

--@ 13 켤레의 곱
theorem conj_mul (a b c : G) : a * b * a⁻¹ * (a * c * a⁻¹) = a * (b * c) * a⁻¹ := by
  rw [mul_assoc (a * b)]
  rw [← mul_assoc a⁻¹]
  rw [inv_mul_cancel_left]
  rw [← mul_assoc (a * b)]
  rw [mul_assoc a b]
  rfl

--@ 14 바꿔도 되는 둘의 제곱
theorem sq_mul {a b : G} (h : a * b = b * a) : a * b * (a * b) = a * a * (b * b) := by
  rw [mul_assoc a b]
  rw [← mul_assoc b]
  rw [← h]
  rw [mul_assoc a b]
  rw [← mul_assoc a]
  rfl

--@ 15 보스: 모든 원소가 제 역원이면 순서를 바꿔도 된다
theorem comm_of_sq (h : ∀ a : G, a * a = 1) (a b : G) : a * b = b * a := by
  have ha := h a
  have hb := h b
  have hab := h (a * b)
  apply inv_unique at ha
  apply inv_unique at hb
  apply inv_unique at hab
  rw [mul_inv_rev] at hab
  rw [ha] at hab
  rw [hb] at hab
  rw [hab]
  rfl

--@ 도전 1 제곱이 갈리면 순서를 바꿔도 된다
theorem comm_of_sq_mul {a b : G} (h : a * b * (a * b) = a * a * (b * b)) : a * b = b * a := by
  rw [mul_assoc a b] at h
  rw [mul_assoc a a] at h
  apply mul_left_cancel at h
  rw [← mul_assoc b] at h
  rw [← mul_assoc a] at h
  apply mul_right_cancel at h
  rw [h]
  rfl

--@ 도전 2 켤레가 1 이면 원래도 1
theorem eq_one_of_conj {a b : G} (h : a * b * a⁻¹ = 1) : b = 1 := by
  rw [← mul_inv a] at h
  apply mul_right_cancel at h
  apply one_unique at h
  exact h

end Alg
