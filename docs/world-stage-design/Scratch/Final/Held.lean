import Scratch.Final.Prime
open MyNat
set_option linter.unusedVariables false

/-!
# 보류한 후보: 풀리기는 하지만 폰에서 한 판으로 내기에는 무거운 것
-/
namespace MyNat

-- 양쪽에 같은 것을 곱해도 (5수) : 쓸 곳이 없어 뺐다
theorem mul_le_mul_right (a b c : MyNat) (h : a ≤ b) : a * c ≤ b * c := by
  obtain ⟨d, hd⟩ := h
  use d * c
  rw [← add_mul]
  rw [hd]
  with_reducible rfl

-- 이웃한 두 수의 곱은 짝수, 가우스의 합으로 다시 (3수)
-- 정수론과 합 월드의 카드가 함께 필요해서 둘 곳이 없다
theorem even_mul_succ' (n : MyNat) : 2 ∣ n * succ n := by
  use tri n
  rw [gauss]
  with_reducible rfl

-- 곱셈에서 지우기 (24수) : 거의 같은 12수를 두 번 되풀이한다
theorem mul_left_cancel (a b c : MyNat) (h : succ a * b = succ a * c) : b = c := by
  have t := le_total2 b c
  rcases t with t | t
  obtain ⟨d, hd⟩ := t
  rw [← hd] at h
  rw [mul_add] at h
  apply eq_symm at h
  apply add_right_eq_self at h
  rw [succ_mul] at h
  rw [add_comm] at h
  apply eq_zero_of_add_eq_zero at h
  rw [h] at hd
  rw [add_zero] at hd
  gexact hd
  obtain ⟨d, hd⟩ := t
  rw [← hd] at h
  rw [mul_add] at h
  apply add_right_eq_self at h
  rw [succ_mul] at h
  rw [add_comm] at h
  apply eq_zero_of_add_eq_zero at h
  rw [h] at hd
  rw [add_zero] at hd
  apply eq_symm at hd
  gexact hd

-- 나눗셈 정리 (28수) : 식을 여섯 번 내놓아야 한다
theorem div_mod (a b : MyNat) : ∃ q r, a = succ b * q + r ∧ r ≤ b := by
  induction a
  use 0
  use 0
  constructor
  rw [mul_zero]
  rw [add_zero]
  with_reducible rfl
  bapply zero_le
  obtain ⟨q, r, h1, h2⟩ := ih
  apply eq_or_succ_le at h2
  rcases h2 with h2 | h2
  use succ q
  use 0
  constructor
  rw [h1]
  rw [h2]
  rw [mul_succ]
  rw [add_zero]
  rw [add_succ]
  with_reducible rfl
  bapply zero_le
  use q
  use succ r
  constructor
  rw [h1]
  rw [add_succ]
  with_reducible rfl
  gexact h2

end MyNat
