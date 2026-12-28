import Parity
open MyNat
set_option linter.unusedVariables false

/-!
# have 가 있을 때와 없을 때 (문서의 예시)
-/
namespace MyNat

-- 예 1. 약수 사슬: have 로 3수
theorem ex_dvd_chain (a b c : MyNat) (h1 : 2 ∣ a) (h2 : a ∣ b) : 2 ∣ b * c := by
  have h := dvd_trans h1 h2
  apply dvd_mul_of_dvd_left
  exact h

-- 예 1 을 have 없이: 8수, 식 d * e * c 를 손으로 내놓아야 한다
theorem ex_dvd_chain_by_hand (a b c : MyNat) (h1 : 2 ∣ a) (h2 : a ∣ b) : 2 ∣ b * c := by
  obtain h1
  obtain h2
  use d * e * c
  rw [← mul_assoc]
  rw [← mul_assoc]
  rw [hd]
  rw [he]
  rfl

-- 예 2. 1은 짝수가 아니다, 정수론 도전의 카드 le_of_dvd_succ 가 있으면 6수
theorem not_even_one' (h : (2 : MyNat) ∣ 1) : False := by
  rw [one_eq_succ_zero] at h
  apply le_of_dvd_succ at h
  rw [← one_eq_succ_zero] at h
  rw [two_eq_succ_one] at h
  apply not_succ_le_self at h
  exact h

-- 예 3. 화살표 가정도 카드 자리에 올라간다: 재료로 쓴 h 가 남아서 두 번 쓸 수 있다
theorem ex_twice (a b c : MyNat) (h1 : a = 0 → b = 0) (h2 : a = 0 → c = 0) (h : a = 0) : b + c = 0 := by
  have hb := h1 h
  have hc := h2 h
  rw [hb]
  rw [hc]
  rw [add_zero]
  rfl

-- 예 4. 결론이 "또는"인 카드: 부등식 7 의 카드(a = 0 ∨ 1 ≤ a)가 처음으로 쓰인다
theorem ex_zero_or_pos (a b : MyNat) (h : a * b = 0) : a = 0 ∨ b = 0 := by
  have t := eq_zero_or_one_le b
  cases_or t
  right
  exact t
  left
  obtain t
  rw [← hc] at h
  rw [mul_add] at h
  rw [mul_one] at h
  apply eq_zero_of_add_eq_zero at h
  exact h

end MyNat

namespace MyNat

-- 예 3 을 have 없이: `apply … at` 이 h 를 바꿔 버려서, a 를 경우로 나눠 돌아가야 한다 (8수)
theorem ex_twice_by_hand (a b c : MyNat) (h1 : a = 0 → b = 0) (h2 : a = 0 → c = 0) (h : a = 0) : b + c = 0 := by
  cases a
  apply h1 at h
  rw [h]
  rw [zero_add]
  apply h2
  rfl
  apply succ_ne_zero at h
  contradiction

-- 작으면서 클 수는 없다, have 없이 (10수)
theorem not_le_and_lt_by_hand (a b : MyNat) (h1 : a ≤ b) (h2 : succ b ≤ a) : False := by
  obtain h1
  obtain h2
  rw [← hc] at hd
  rw [succ_add] at hd
  rw [← add_succ] at hd
  rw [add_assoc] at hd
  apply add_right_eq_self at hd
  rw [add_succ] at hd
  apply succ_ne_zero at hd
  exact hd

end MyNat
