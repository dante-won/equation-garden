import Order
import Sub
set_option linter.unusedVariables false

/-!
"뺄셈과 순서" 월드 초안. 뺄셈 보스와 순서 월드의 `le_total` 뒤에 열린다. 10판과 도전 2판, 한 줄이 한 수다.
뺄셈이 덧셈을 언제 되돌리는지를 `≤` 로 말한다. 1.5 의 have 와 "또는" 가정 가르기를 쓴다.
-/

open MyNat

namespace MyNat

/-! ## 본줄기 -/

/-- 1. 넉넉하면 돌아온다. 5수. -/
theorem sub_add_cancel (a b : MyNat) (h : b ≤ a) : a - b + b = a := by
  obtain h
  rw [← hc]
  rw [add_sub_cancel_left]
  rw [add_comm]
  rfl

/-- 2. 모자라면 0. 6수. -/
theorem sub_eq_zero_of_le (a b : MyNat) (h : a ≤ b) : a - b = 0 := by
  obtain h
  rw [← hc]
  rw [← sub_sub]
  rw [sub_self]
  rw [zero_sub]
  rfl

/-- 3. 연습: 뺀 것을 다시 빼면. 5수. -/
theorem sub_sub_self (a b : MyNat) (h : b ≤ a) : a - (a - b) = b := by
  obtain h
  rw [← hc]
  rw [add_sub_cancel_left]
  rw [add_sub_cancel]
  rfl

/-- 4. 연습: 괄호를 옮기려면. 7수. -/
theorem add_sub_assoc (a b c : MyNat) (h : c ≤ b) : a + b - c = a + (b - c) := by
  obtain h
  rw [← hd]
  rw [add_sub_cancel_left]
  rw [← add_assoc]
  rw [add_right_comm]
  rw [add_sub_cancel]
  rfl

/-- 5. 하나 빼도 넘지 않는다. 5수. -/
theorem sub_one_le (a : MyNat) : a - 1 ≤ a := by
  cases a
  rw [zero_sub_one]
  apply le_refl
  rw [succ_sub_one]
  apply le_succ_self

/-- 6. 빼면 커지지 않는다. 7수. have 로 `le_trans` 에 가정 둘을 넣는다. -/
theorem sub_le (a b : MyNat) : a - b ≤ a := by
  induction b
  rw [sub_zero]
  apply le_refl
  rw [sub_succ]
  have h := sub_one_le (a - k)
  have h2 := le_trans h ih
  exact h2

/-- 7. 뺐다가 더하면 모자라지는 않는다. 9수. `le_total` 을 꺼내 놓고 가른다. -/
theorem le_sub_add (a b : MyNat) : a ≤ a - b + b := by
  have h := le_total a b
  cases_or h
  have h1 := sub_eq_zero_of_le h
  rw [h1]
  rw [zero_add]
  exact h
  have h1 := sub_add_cancel h
  rw [h1]
  apply le_refl

/-- 8. 차가 0 이면. 4수. -/
theorem le_of_sub_eq_zero (a b : MyNat) (h : a - b = 0) : a ≤ b := by
  have h1 := le_sub_add a b
  rw [h] at h1
  rw [zero_add] at h1
  exact h1

/-- 9. 연습: 양쪽 차가 모두 0 이면. 4수. -/
theorem eq_of_sub_eq_zero (a b : MyNat) (h1 : a - b = 0) (h2 : b - a = 0) : a = b := by
  apply le_of_sub_eq_zero at h1
  apply le_of_sub_eq_zero at h2
  have h := le_antisymm h1 h2
  exact h

/-- 10. 보스: 뺐다가 더하면 큰 쪽. 14수. -/
theorem sub_add_comm_max (a b : MyNat) : a - b + b = b - a + a := by
  have h := le_total a b
  cases_or h
  have h1 := sub_eq_zero_of_le h
  have h2 := sub_add_cancel h
  rw [h1]
  rw [h2]
  rw [zero_add]
  rfl
  have h1 := sub_eq_zero_of_le h
  have h2 := sub_add_cancel h
  rw [h1]
  rw [h2]
  rw [zero_add]
  rfl

/-! ## 도전 -/

/-- 도전 1: 세 번 빼면 한 번 뺀 것. 3수. -/
theorem sub_sub_sub_self (a b : MyNat) : a - (a - (a - b)) = a - b := by
  have h := sub_le a b
  have h1 := sub_sub_self h
  exact h1

/-- 도전 2: 같은 것을 빼도 순서는 그대로. 13수. -/
theorem sub_le_sub_right (a b c : MyNat) (h : a ≤ b) : a - c ≤ b - c := by
  have h1 := le_total a c
  cases_or h1
  have h2 := sub_eq_zero_of_le h1
  rw [h2]
  apply zero_le
  obtain h1
  obtain h
  rw [← he]
  rw [← hd]
  rw [add_sub_cancel_left]
  rw [add_assoc]
  rw [add_sub_cancel_left]
  apply le_add_right

/-! ## 곱셈, 나눗셈과 만나는 판 (후보)

월드에 넣은 판은 아니다. 뺄셈 카드가 생기면 곱셈과 정수론 쪽에서 낼 수 있는 문제의 예다. -/

/-- 하나 덜 곱하면. 9수. -/
theorem mul_sub_one (a b : MyNat) : a * (b - 1) = a * b - a := by
  cases b
  rw [zero_sub_one]
  rw [mul_zero]
  rw [zero_sub]
  rfl
  rw [succ_sub_one]
  rw [mul_succ]
  rw [add_sub_cancel]
  rfl

/-- 곱셈을 뺄셈 위로 펼치기. 11수. -/
theorem mul_sub (a b c : MyNat) : a * (b - c) = a * b - a * c := by
  induction c
  rw [sub_zero]
  rw [mul_zero]
  rw [sub_zero]
  rfl
  rw [sub_succ]
  rw [mul_sub_one]
  rw [ih]
  rw [mul_succ]
  rw [sub_sub]
  rfl

/-- 두 배수의 차도 배수. 7수. `use` 의 값에 `-` 가 들어간다. -/
theorem dvd_sub (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ c) : a ∣ b - c := by
  obtain h1
  obtain h2
  use d - e
  rw [mul_sub]
  rw [hd]
  rw [he]
  rfl

/-- 나누어떨어짐에서 지우기. 3수. 짝과 홀의 3, 4, 5번(25수)이 하던 일이다. -/
theorem dvd_cancel_by_sub (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ b + c) : a ∣ c := by
  have h := dvd_sub h2 h1
  rw [add_sub_cancel_left] at h
  exact h

end MyNat

