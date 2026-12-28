import Scratch.Final.Inequality
open MyNat
set_option linter.unusedVariables false

/-!
# 정수론 (설계 초안): 필수 9판, 선택 1판, 도전 2판

`a ∣ b` 는 `∃ c, a * c = b` 다. 짝수는 `2 ∣ n`. 거듭제곱 카드는 쓰지 않는다.
-/
namespace MyNat

-- 1. 나누어떨어진다는 것 (2수)
theorem dvd_mul_right (a b : MyNat) : a ∣ a * b := by
  use b
  with_reducible rfl

-- 2. 연습: 0은 누구의 배수일까 (3수)
theorem dvd_zero (a : MyNat) : a ∣ 0 := by
  use 0
  rw [mul_zero]
  with_reducible rfl

-- 3. 연습: 두 배는 짝수 (4수)
theorem even_add_self (a : MyNat) : 2 ∣ a + a := by
  use a
  rw [mul_comm]
  rw [mul_two]
  with_reducible rfl

-- 4. 약수의 약수 (6수)
theorem dvd_trans (a b c : MyNat) (h1 : a ∣ b) (h2 : b ∣ c) : a ∣ c := by
  obtain ⟨d, hd⟩ := h1
  obtain ⟨e, he⟩ := h2
  use d * e
  rw [← mul_assoc]
  rw [hd]
  gexact he

-- 5. 짝수에 무엇을 곱해도 (5수)
theorem dvd_mul_of_dvd_left (a b c : MyNat) (h : a ∣ b) : a ∣ b * c := by
  obtain ⟨d, hd⟩ := h
  use d * c
  rw [← mul_assoc]
  rw [hd]
  with_reducible rfl

-- 6. 연습: 반대쪽에 있어도 (3수) : 카드를 목표에
theorem dvd_mul_of_dvd_right (a b c : MyNat) (h : a ∣ c) : a ∣ b * c := by
  rw [mul_comm]
  bapply dvd_mul_of_dvd_left
  gexact h

-- 7. 짝수 더하기 짝수 (7수)
theorem dvd_add (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ c) : a ∣ b + c := by
  obtain ⟨d, hd⟩ := h1
  obtain ⟨e, he⟩ := h2
  use d + e
  rw [mul_add]
  rw [hd]
  rw [he]
  with_reducible rfl

-- 8. 연습: 쪼개서 보기 (4수) : 가정이 둘인 카드를 목표에 대면 목표가 둘로
theorem int_8 (a b c d : MyNat) (h : a ∣ b) : a ∣ a * c + b * d := by
  bapply dvd_add
  bapply dvd_mul_right
  bapply dvd_mul_of_dvd_left
  gexact h

-- 9. (선택) 연습: 교재의 그 문제 (7수) : Mathematics in Lean 2장 4절, 거듭제곱 없이
theorem int_9 (a b c d : MyNat) (h : a ∣ d) : a ∣ b * (a * c) + a * a + d * d := by
  bapply dvd_add
  bapply dvd_add
  bapply dvd_mul_of_dvd_right
  bapply dvd_mul_right
  bapply dvd_mul_right
  bapply dvd_mul_of_dvd_left
  gexact h

-- 10. 보스: 이웃한 두 수의 곱 (9수)
theorem even_mul_succ (n : MyNat) : 2 ∣ n * succ n := by
  induction n
  rw [zero_mul]
  bapply dvd_zero
  rw [mul_succ]
  rw [succ_mul]
  rw [add_assoc]
  bapply dvd_add
  gexact ih
  bapply even_add_self

-- 미끼: 묶지 않고 바로 쪼개면 거짓 조각(2 ∣ succ k)이 나온다
example (n : MyNat) : 2 ∣ n * succ n := by
  induction n
  rw [zero_mul]
  bapply dvd_zero
  rw [mul_succ]
  rw [succ_mul]
  bapply dvd_add
  · fail_if_success gexact ih
    sorry
  · fail_if_success bapply even_add_self
    sorry

-- 도전 1: 약수는 더 크지 않다 (9수)
theorem le_of_dvd_succ (a b : MyNat) (h : a ∣ succ b) : a ≤ succ b := by
  obtain ⟨c, hc⟩ := h
  cases c with | zero => ?_ | succ d => ?_
  rw [mul_zero] at hc
  apply zero_ne_succ at hc
  gcontra
  rw [mul_succ] at hc
  use a * d
  rw [add_comm]
  gexact hc

-- 도전 2: 곱이 0이면 (8수)
theorem mul_eq_zero (a b : MyNat) (h : a * b = 0) : a = 0 ∨ b = 0 := by
  cases b with | zero => ?_ | succ e => ?_
  right
  with_reducible rfl
  rw [mul_succ] at h
  rw [add_comm] at h
  apply eq_zero_of_add_eq_zero at h
  left
  gexact h

end MyNat
