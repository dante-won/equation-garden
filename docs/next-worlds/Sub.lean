import Harness
import SubDef

/-!
뺄셈 월드 초안. 덧셈 보스 뒤에 열리는 가지 월드다. 12판과 도전 3판, 한 줄이 한 수다.
쓰는 수는 `rw`, `nth_rw`, `induction`, `rfl` 뿐이고 카드는 씨앗과 덧셈 월드의 것뿐이다.
규칙 카드 넉 장(`sub_zero`, `sub_succ`, `succ_sub_one`, `zero_sub_one`)은 `SubDef.lean` 에 있다.
-/

open MyNat

namespace MyNat

/-! ## 본줄기 -/

/-- 1. 하나 빼기. 3수. `succ_sub_one` 을 받는다. -/
theorem three_sub_one : (3 : MyNat) - 1 = 2 := by
  rw [three_eq_succ_two]
  rw [succ_sub_one]
  rfl

/-- 2. 둘 빼기. 7수. `sub_succ` 를 받는다. -/
theorem three_sub_two : (3 : MyNat) - 2 = 1 := by
  rw [two_eq_succ_one]
  rw [sub_succ]
  rw [three_eq_succ_two]
  rw [succ_sub_one]
  rw [two_eq_succ_one]
  rw [succ_sub_one]
  rfl

/-- 3. 바닥. 0 에서는 뺄 것이 없다. 7수. `sub_zero`, `zero_sub_one` 을 받는다. -/
theorem zero_sub (a : MyNat) : 0 - a = 0 := by
  induction a
  rw [sub_zero]
  rfl
  rw [sub_succ]
  rw [ih]
  rw [zero_sub_one]
  rfl

/-- 4. 양쪽의 다음 수 벗기기. 10수. -/
theorem succ_sub_succ (a b : MyNat) : succ a - succ b = a - b := by
  induction b
  rw [sub_succ]
  rw [sub_zero]
  rw [succ_sub_one]
  rw [sub_zero]
  rfl
  rw [sub_succ]
  rw [ih]
  rw [sub_succ]
  rfl

/-- 5. 자기 자신을 빼면. 6수. -/
theorem sub_self (a : MyNat) : a - a = 0 := by
  induction a
  rw [sub_zero]
  rfl
  rw [succ_sub_succ]
  rw [ih]
  rfl

/-- 6. 더한 것을 빼면 돌아온다. 8수. -/
theorem add_sub_cancel (a b : MyNat) : a + b - b = a := by
  induction b
  rw [add_zero]
  rw [sub_zero]
  rfl
  rw [add_succ]
  rw [succ_sub_succ]
  rw [ih]
  rfl

/-- 7. 연습: 앞의 것을 빼도. 3수. -/
theorem add_sub_cancel_left (a b : MyNat) : a + b - a = b := by
  rw [add_comm]
  rw [add_sub_cancel]
  rfl

/-- 8. 연습: 뺐다가 더하면 돌아오지 않는다. 6수. -/
theorem two_sub_three_add_three : (2 : MyNat) - 3 + 3 = 3 := by
  rw [three_eq_succ_two]
  rw [sub_succ]
  rw [sub_self]
  rw [zero_sub_one]
  rw [zero_add]
  rfl

/-- 9. 두 번 빼기는 합을 빼기. 9수. -/
theorem sub_sub (a b c : MyNat) : a - b - c = a - (b + c) := by
  induction c
  rw [sub_zero]
  rw [add_zero]
  rfl
  rw [sub_succ]
  rw [ih]
  rw [add_succ]
  rw [sub_succ]
  rfl

/-- 10. 연습: 빼는 순서 바꾸기. 4수. -/
theorem sub_right_comm (a b c : MyNat) : a - b - c = a - c - b := by
  rw [sub_sub]
  rw [sub_sub]
  rw [add_comm]
  rfl

/-- 11. 양쪽에 같은 것을 더해도 차는 그대로. 9수. -/
theorem add_sub_add_right (a b c : MyNat) : a + c - (b + c) = a - b := by
  induction c
  rw [add_zero]
  rw [add_zero]
  rfl
  rw [add_succ]
  rw [add_succ]
  rw [succ_sub_succ]
  rw [ih]
  rfl

/-- 12. 보스: 남는 것이 없다. 6수. -/
theorem sub_boss (a b c : MyNat) : a + b - (b + c) - a = 0 := by
  rw [add_comm b c]
  rw [add_sub_add_right]
  rw [sub_right_comm]
  rw [sub_self]
  rw [zero_sub]
  rfl

/-! ## 도전 -/

/-- 도전 1: 5 - 2 = 3. 8수. -/
theorem five_sub_two : (5 : MyNat) - 2 = 3 := by
  rw [five_eq_succ_four]
  rw [four_eq_succ_three]
  rw [two_eq_succ_one]
  rw [one_eq_succ_zero]
  rw [succ_sub_succ]
  rw [succ_sub_succ]
  rw [sub_zero]
  rfl

/-- 도전 2: 더 큰 것을 빼면 0. 4수. -/
theorem sub_add_eq_zero (a b : MyNat) : a - (a + b) = 0 := by
  rw [← sub_sub]
  rw [sub_self]
  rw [zero_sub]
  rfl

/-- 도전 3: 다음 수에서 자기를 빼면 1. 3수. -/
theorem succ_sub_self (a : MyNat) : succ a - a = 1 := by
  rw [← add_one]
  rw [add_sub_cancel_left]
  rfl

end MyNat
