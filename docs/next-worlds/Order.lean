import Harness
open MyNat
set_option linter.unusedVariables false

/-!
# 순서 (1.5 의 새 월드 초안)

원래 설계(`docs/world-stage-design/Scratch/Final/Order.lean`)를 지금 게임의 택틱으로 옮기고,
have 를 배우는 판 둘(4, 5번)과 도전 둘을 더했다. 한 줄이 한 수다.
-/
namespace MyNat

-- 1. 바로 다음 수 (2수)
theorem le_succ_self (a : MyNat) : a ≤ succ a := by
  apply le_succ_of_le
  apply le_refl

-- 2. 연습: 한 칸씩 올려도 (5수)
theorem succ_le_succ (a b : MyNat) (h : a ≤ b) : succ a ≤ succ b := by
  obtain h
  use c
  rw [succ_add]
  rw [hc]
  rfl

-- 3. 다음 수가 더 작을 수는 없다 (6수)
theorem not_succ_le_self (a : MyNat) (h : succ a ≤ a) : False := by
  obtain h
  rw [succ_add] at hc
  rw [← add_succ] at hc
  apply add_right_eq_self at hc
  apply succ_ne_zero at hc
  exact hc

-- 4. 카드에 가정 넣기 (3수) : 새 조작 have. le_trans 가 처음으로 일한다
theorem le_chain (a b c d : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) (h3 : c ≤ d) : a ≤ d := by
  have h4 := le_trans h1 h2
  have h5 := le_trans h4 h3
  exact h5

-- 4 를 have 없이 풀면 (9수)
theorem le_chain_by_hand (a b c d : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) (h3 : c ≤ d) : a ≤ d := by
  obtain h1
  obtain h2
  obtain h3
  use e + f + g
  rw [← add_assoc]
  rw [← add_assoc]
  rw [he]
  rw [hf]
  exact hg

-- 5. 연습: 카드에 수 넣기 (3수) : 수 칸을 손으로 채우는 have
theorem le_of_add_le (a b c : MyNat) (h : a + b ≤ c) : a ≤ c := by
  have h1 := le_add_right a b
  have h2 := le_trans h1 h
  exact h2

-- 6. 가정이 갈림길일 때 (5수) : 새 조작, "또는" 가정 가르기
theorem le_one_of (a : MyNat) (h : a = 0 ∨ a = 1) : a ≤ 1 := by
  cases_or h
  rw [h]
  apply zero_le
  rw [h]
  apply le_refl

-- 7. 한 칸 아래이거나 딱 맞거나 (10수)
theorem le_succ_split (a b : MyNat) (h : a ≤ succ b) : a ≤ b ∨ a = succ b := by
  obtain h
  cases c
  right
  rw [add_zero] at hc
  exact hc
  left
  use d
  rw [add_succ] at hc
  apply succ_inj at hc
  exact hc

-- 8. 같거나, 한 칸 위부터이거나 (10수)
theorem eq_or_succ_le (a b : MyNat) (h : a ≤ b) : a = b ∨ succ a ≤ b := by
  obtain h
  cases c
  left
  rw [add_zero] at hc
  exact hc
  right
  use d
  rw [succ_add]
  rw [← add_succ]
  exact hc

-- 9. 어느 둘이든 견줄 수 있다 (14수)
theorem le_total (a b : MyNat) : a ≤ b ∨ b ≤ a := by
  induction b
  right
  apply zero_le
  cases_or ih
  left
  apply le_succ_of_le
  exact ih
  apply eq_or_succ_le at ih
  cases_or ih
  left
  rw [ih]
  apply le_succ_self
  right
  exact ih

-- 10. 작거나 같거나, 아니면 크거나 (11수) : 수 칸만 있는 카드를 가정으로 꺼내 놓고 가른다
theorem le_or_lt (a b : MyNat) : a ≤ b ∨ succ b ≤ a := by
  have h := le_total a b
  cases_or h
  left
  exact h
  apply eq_or_succ_le at h
  cases_or h
  left
  rw [h]
  apply le_refl
  right
  exact h

-- 11. 부등식끼리 더하기 (9수)
theorem add_le_add (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ b + d := by
  obtain h1
  obtain h2
  use e + f
  rw [← he]
  rw [← hf]
  rw [add_assoc]
  rw [add_left_comm c e f]
  rw [← add_assoc]
  rfl

-- 11 을 have 로 풀면 (3수 + 카드 둘). 원래 설계에서 뺐던 "양쪽에 같은 것을 더해도" 두 장이 있으면 된다
theorem add_le_add_left (a b c : MyNat) (h : a ≤ b) : c + a ≤ c + b := by
  rw [add_comm c a]
  rw [add_comm c b]
  apply add_le_add_right
  exact h

theorem add_le_add_by_cards (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ b + d := by
  have h3 := add_le_add_right h1 c
  have h4 := add_le_add_left h2 b
  have h5 := le_trans h3 h4
  exact h5

-- 12. 2의 거듭제곱은 1 이상 (9수)
theorem one_le_two_pow (n : MyNat) : 1 ≤ 2 ^ n := by
  induction n
  rw [pow_zero]
  apply le_refl
  rw [pow_succ]
  rw [mul_two]
  obtain ih
  rw [← hc]
  rw [add_assoc]
  apply le_add_right

-- 13. 보스: 거듭제곱은 앞질러 간다 (10수)
theorem lt_two_pow (n : MyNat) : succ n ≤ 2 ^ n := by
  induction n
  rw [pow_zero]
  rw [one_eq_succ_zero]
  apply le_refl
  rw [pow_succ]
  rw [mul_two]
  rw [← add_one]
  apply add_le_add
  exact ih
  apply one_le_two_pow

-- 도전 1: 작으면서 클 수는 없다 (3수)
theorem not_le_and_lt (a b : MyNat) (h1 : a ≤ b) (h2 : succ b ≤ a) : False := by
  have h := le_trans h2 h1
  apply not_succ_le_self at h
  exact h

-- 도전 2: 이웃한 두 수 사이에는 아무것도 없다 (8수)
theorem between (a b : MyNat) (h1 : a ≤ b) (h2 : b ≤ succ a) : b = a ∨ b = succ a := by
  apply eq_or_succ_le at h1
  cases_or h1
  left
  rw [h1]
  rfl
  right
  have h := le_antisymm h2 h1
  exact h

-- 도전 3: 베르누이 부등식 (18수)
theorem bernoulli (a n : MyNat) : 1 + n * a ≤ (1 + a) ^ n := by
  induction n
  rw [zero_mul]
  rw [add_zero]
  rw [pow_zero]
  apply le_refl
  rw [pow_succ]
  obtain ih
  rw [← hc]
  rw [mul_add]
  rw [mul_one]
  rw [succ_mul]
  rw [← add_assoc]
  apply add_le_add
  apply le_add_right
  rw [add_assoc]
  rw [add_mul]
  rw [one_mul]
  apply le_add_right

end MyNat
