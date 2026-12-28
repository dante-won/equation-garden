import Order
open MyNat
set_option linter.unusedVariables false

/-!
# 짝과 홀 (1.5 뒤에 낼 수 있는 월드 초안)

새 조작이 없다. 1.5 의 have 와 "또는" 가르기만 쓴다. 홀수는 따로 정의하지 않고
"다음 수가 짝수인 수"(`2 ∣ succ n`)로 적는다.
앞의 여섯 판은 원래 소수 월드 설계의 4~8번(나누어떨어짐에서 지우기)을 옮겨 온 것이다.
-/
namespace MyNat

-- 1. 뒤집어도 같은 말 (2수) : 가정을 뒤집는 카드
theorem eq_symm (a b : MyNat) (h : a = b) : b = a := by
  rw [h]
  rfl

-- 2. 연습: 자기 자신의 약수 (3수)
theorem dvd_refl (a : MyNat) : a ∣ a := by
  use 1
  rw [mul_one]
  rfl

-- 3. 몫이 더 클 때 (6수)
theorem dvd_cancel_ge (a d e c : MyNat) (h : a * e = a * d + c) (hle : d ≤ e) : a ∣ c := by
  obtain hle
  rw [← hf] at h
  rw [mul_add] at h
  apply add_left_cancel at h
  use f
  exact h

-- 4. 몫이 더 작을 때 (9수)
theorem dvd_cancel_le (a d e c : MyNat) (h : a * e = a * d + c) (hle : e ≤ d) : c = 0 := by
  obtain hle
  rw [← hf] at h
  rw [mul_add] at h
  rw [add_assoc] at h
  apply eq_symm at h
  apply add_right_eq_self at h
  rw [add_comm] at h
  apply eq_zero_of_add_eq_zero at h
  exact h

-- 5. 나누어떨어짐에서 지우기 (10수) : 수 칸 have 로 le_total 을 꺼내 가르고, 가정 둘을 카드에 넣는다
theorem dvd_cancel (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ b + c) : a ∣ c := by
  obtain h1
  obtain h2
  rw [← hd] at he
  have t := le_total d e
  cases_or t
  have h := dvd_cancel_ge he t
  exact h
  have h := dvd_cancel_le he t
  rw [h]
  apply dvd_zero

-- 6. 연습: 이웃한 두 수의 공약수 (3수)
theorem dvd_one_of_dvd_succ (a b : MyNat) (h1 : a ∣ b) (h2 : a ∣ succ b) : a ∣ 1 := by
  rw [← add_one] at h2
  have h := dvd_cancel h1 h2
  exact h

-- 7. 1은 짝수가 아니다
theorem not_even_one (h : (2 : MyNat) ∣ 1) : False := by
  obtain h
  cases c
  rw [mul_zero] at hc
  apply zero_ne_one at hc
  exact hc
  rw [mul_succ] at hc
  rw [two_eq_succ_one] at hc
  rw [add_succ] at hc
  rw [one_eq_succ_zero] at hc
  apply succ_inj at hc
  rw [add_succ] at hc
  apply succ_ne_zero at hc
  exact hc

-- 8. 짝수이거나, 다음 수가 짝수이거나 (15수) : 1.4 에서 1.5 로 미룬 판
theorem even_or_succ_even (n : MyNat) : 2 ∣ n ∨ 2 ∣ succ n := by
  induction n
  left
  apply dvd_zero
  cases_or ih
  right
  obtain ih
  use succ c
  rw [mul_succ]
  rw [hc]
  rw [two_eq_succ_one]
  rw [add_succ]
  rw [add_one]
  rfl
  left
  exact ih

-- 9. 연습: 짝수이면서 홀수일 수는 없다 (3수)
theorem not_even_and_odd (n : MyNat) (h1 : 2 ∣ n) (h2 : 2 ∣ succ n) : False := by
  have h := dvd_one_of_dvd_succ h1 h2
  apply not_even_one at h
  exact h

-- 10. 세 칸 떨어진 수와의 곱 (11수) : 카드를 꺼내 경우를 나눈다
theorem even_mul_add_three (n : MyNat) : 2 ∣ n * (n + 3) := by
  have t := even_or_succ_even n
  cases_or t
  apply dvd_mul_of_dvd_left
  exact t
  apply dvd_mul_of_dvd_right
  rw [three_eq_succ_two]
  rw [add_succ]
  rw [← succ_add]
  apply dvd_add
  exact t
  apply dvd_refl

-- 11. 제곱이 짝수면 (4수) : 정수론 보스의 카드가 결정타
theorem even_of_even_sq (n : MyNat) (h : 2 ∣ n * n) : 2 ∣ n := by
  have h2 := even_mul_succ n
  rw [mul_succ] at h2
  have h3 := dvd_cancel h h2
  exact h3

-- 12. 보스: 짝수인 제곱수는 네 배수 (6수)
theorem four_dvd_sq (n : MyNat) (h : 2 ∣ n * n) : 2 * 2 ∣ n * n := by
  have h2 := even_of_even_sq h
  obtain h2
  use c * c
  rw [← hc]
  rw [mul_mul_mul_comm]
  rfl

-- 도전 1: 이웃한 두 수의 공약수는 1뿐
theorem eq_one_of_dvd_succ (a b : MyNat) (h1 : a ∣ b) (h2 : a ∣ succ b) : a = 1 := by
  have h := dvd_one_of_dvd_succ h1 h2
  rw [one_eq_succ_zero] at h
  have h3 := le_of_dvd_succ h
  apply le_succ_split at h3
  cases_or h3
  apply le_zero at h3
  rw [h3] at h
  obtain h
  rw [zero_mul] at hc
  apply zero_ne_succ at hc
  contradiction
  rw [one_eq_succ_zero]
  exact h3

-- 도전 2: 홀수의 제곱은 홀수
theorem odd_sq (n : MyNat) (h : 2 ∣ succ n) : 2 ∣ succ (n * n) := by
  have h1 := dvd_mul_of_dvd_left h (succ n)
  have h2 := even_add_self n
  rw [succ_mul] at h1
  rw [mul_succ] at h1
  rw [add_succ] at h1
  rw [add_assoc] at h1
  rw [← succ_add] at h1
  rw [add_comm] at h1
  have h3 := dvd_cancel h2 h1
  exact h3

end MyNat
