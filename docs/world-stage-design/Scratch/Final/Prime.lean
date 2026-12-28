import Scratch.Final.Order
open MyNat
set_option linter.unusedVariables false

/-!
# 소수 (심화 월드 초안): 소수는 끝없이 있다

새 조작 넷: 가정 둘에 카드 대기(7번), "그리고" 만들기와 가르기(12번), 강한 귀납과
참이거나 거짓이거나(13번). 규칙 카드: 계승 두 장(1번), 뒤집기 eq_symm(6번).
10번(약수는 더 크지 않다)은 Integer.lean 의 le_of_dvd_succ 를 옮겨 온다.

판 순서와 기준 수: 5, 3, 10, 3, 6, 9, 10, 3, 12, 9, 8, 7, 17, 17 (합 119수), 도전 15수
-/
namespace MyNat

-- 1. 계승 (5수) : 규칙 카드 fact_zero, fact_succ
theorem fact_one : fact 1 = 1 := by
  rw [one_eq_succ_zero]
  rw [fact_succ]
  rw [fact_zero]
  rw [mul_one]
  with_reducible rfl

-- 2. 연습: 다음 수는 1 이상 (3수)
theorem one_le_succ (a : MyNat) : 1 ≤ succ a := by
  use a
  rw [one_add]
  with_reducible rfl

-- 3. 계승은 1 이상
theorem fact_pos (n : MyNat) : 1 ≤ fact n := by
  induction n
  rw [fact_zero]
  bapply le_refl
  rw [fact_succ]
  obtain ⟨c, hc⟩ := ih
  rw [← hc]
  rw [mul_add]
  rw [mul_one]
  rw [succ_add]
  bapply one_le_succ

-- 4. 연습: 자기 자신의 약수 (3수)
theorem dvd_refl (a : MyNat) : a ∣ a := by
  use 1
  rw [mul_one]
  with_reducible rfl

-- 5. 보조 정리 하나: 몫이 더 클 때
theorem dvd_cancel_ge (a d e c : MyNat) (h : a * e = a * d + c) (hle : d ≤ e) : a ∣ c := by
  obtain ⟨f, hf⟩ := hle
  rw [← hf] at h
  rw [mul_add] at h
  apply add_left_cancel at h
  use f
  gexact h

-- 6. 보조 정리 둘: 몫이 더 작을 때 (규칙 카드 eq_symm)
theorem dvd_cancel_le (a d e c : MyNat) (h : a * e = a * d + c) (hle : e ≤ d) : c = 0 := by
  obtain ⟨f, hf⟩ := hle
  rw [← hf] at h
  rw [mul_add] at h
  rw [add_assoc] at h
  apply eq_symm at h
  apply add_right_eq_self at h
  rw [add_comm] at h
  apply eq_zero_of_add_eq_zero at h
  gexact h

-- 7. 나누어떨어짐에서 지우기
theorem dvd_cancel (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ b + c) : a ∣ c := by
  obtain ⟨d, hd⟩ := h1
  obtain ⟨e, he⟩ := h2
  rw [← hd] at he
  have t := le_total2 d e
  rcases t with t | t
  apply dvd_cancel_ge at he and t
  gexact he
  apply dvd_cancel_le at he and t
  rw [he]
  bapply dvd_zero

-- 8. 연습: 이웃한 두 수의 공약수 (3수)
theorem dvd_one_of_dvd_succ (a b : MyNat) (h1 : a ∣ b) (h2 : a ∣ succ b) : a ∣ 1 := by
  rw [← add_one] at h2
  apply dvd_cancel at h1 and h2
  gexact h1

-- 9. n 이하의 수는 n! 을 나눈다
theorem dvd_fact (e n : MyNat) (h : succ e ≤ n) : succ e ∣ fact n := by
  induction n
  apply le_zero at h
  apply succ_ne_zero at h
  gcontra
  rw [fact_succ]
  apply le_succ_split at h
  rcases h with h | h
  apply ih at h
  bapply dvd_mul_of_dvd_right
  gexact h
  rw [h]
  bapply dvd_mul_right

-- 10. 약수는 더 크지 않다 (정수론 도전 1 을 이리로)
-- le_of_dvd_succ 는 Integer.lean 에 있다 (9수)

-- 11. n 이하의 수가 n! + 1 을 나눈다면 그 수는 1 이하
theorem le_one_of_dvd_fact_succ (d n : MyNat) (h1 : d ≤ n) (h2 : d ∣ succ (fact n)) : d ≤ 1 := by
  cases d with | zero => ?_ | succ e => ?_
  bapply zero_le
  apply dvd_fact at h1
  apply dvd_one_of_dvd_succ at h1 and h2
  rw [one_eq_succ_zero] at h1
  apply le_of_dvd_succ at h1
  rw [← one_eq_succ_zero] at h1
  gexact h1

-- 12. 2는 소수다
theorem prime_two : Prime 2 := by
  constructor
  bapply le_refl
  intro hc
  obtain ⟨d, hd, h2, hlt⟩ := hc
  apply le_trans at hlt and h2
  apply not_succ_le_self at hlt
  gexact hlt

-- 13. 2 이상인 수에는 소수 약수가 있다 : 강한 귀납, 참이거나 거짓이거나
theorem exists_prime_dvd (n : MyNat) (h : 2 ≤ n) : ∃ p, Prime p ∧ p ∣ n := by
  strong_induction n
  split_cases (Composite n) with hc
  obtain ⟨d, hd, h2, hlt⟩ := hc
  apply ih at hlt
  apply hlt at h2
  obtain ⟨p, hp, hpd⟩ := h2
  use p
  constructor
  gexact hp
  apply dvd_trans at hpd and hd
  gexact hpd
  use n
  constructor
  constructor
  gexact h
  gexact hc
  bapply dvd_refl

-- 14. 보스: 소수는 끝없이 있다
theorem exists_prime_gt (n : MyNat) : ∃ p, Prime p ∧ succ n ≤ p := by
  have h := fact_pos n
  apply succ_le_succ at h
  rw [← two_eq_succ_one] at h
  apply exists_prime_dvd at h
  obtain ⟨p, hp, hd⟩ := h
  use p
  constructor
  gexact hp
  have t := le_or_lt p n
  rcases t with t | t
  apply le_one_of_dvd_fact_succ at t and hd
  obtain ⟨h2, hnc⟩ := hp
  apply le_trans at h2 and t
  rw [two_eq_succ_one] at h2
  apply not_succ_le_self at h2
  gcontra
  gexact t

-- 도전: 짝수이거나, 다음 수가 짝수이거나 (15수)
theorem even_or_succ_even (n : MyNat) : 2 ∣ n ∨ 2 ∣ succ n := by
  induction n
  left
  bapply dvd_zero
  rcases ih with h | h
  right
  obtain ⟨c, hc⟩ := h
  use succ c
  rw [mul_succ]
  rw [hc]
  rw [two_eq_succ_one]
  rw [add_succ]
  rw [add_one]
  with_reducible rfl
  left
  gexact h

end MyNat
