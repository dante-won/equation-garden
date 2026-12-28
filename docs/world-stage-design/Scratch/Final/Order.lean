import Scratch.Final.Harness2
open MyNat
set_option linter.unusedVariables false

/-!
# 순서 (심화 월드 초안): 크기 비교와 "또는" 가르기

새 조작 둘: 가정의 "또는" 가르기(4번), 카드를 가정으로 꺼내 놓기(8번).
`<` 기호는 쓰지 않고 `succ a ≤ b` 로 적는다.

판 순서와 기준 수: 2, 5, 6, 5, 10, 10, 14, 11, 9, 9, 10 (합 91수), 도전 18수
-/
namespace MyNat

-- 1. 바로 다음 수 (2수)
theorem le_succ_self (a : MyNat) : a ≤ succ a := by
  bapply le_succ_of_le
  bapply le_refl

-- 2. 연습: 한 칸씩 올려도 (5수)
theorem succ_le_succ (a b : MyNat) (h : a ≤ b) : succ a ≤ succ b := by
  obtain ⟨c, hc⟩ := h
  use c
  rw [succ_add]
  rw [hc]
  with_reducible rfl

-- 3. 다음 수가 더 작을 수는 없다 (6수)
theorem not_succ_le_self (a : MyNat) (h : succ a ≤ a) : False := by
  obtain ⟨c, hc⟩ := h
  rw [succ_add] at hc
  rw [← add_succ] at hc
  apply add_right_eq_self at hc
  apply succ_ne_zero at hc
  gexact hc

-- 4. 가정이 갈림길일 때 (5수) : 새 조작, 가정의 "또는" 가르기
theorem le_one_of (a : MyNat) (h : a = 0 ∨ a = 1) : a ≤ 1 := by
  rcases h with h | h
  rw [h]
  bapply zero_le
  rw [h]
  bapply le_refl

-- 5. 한 칸 아래이거나 딱 맞거나 (10수)
theorem le_succ_split (a b : MyNat) (h : a ≤ succ b) : a ≤ b ∨ a = succ b := by
  obtain ⟨c, hc⟩ := h
  cases c with | zero => ?_ | succ d => ?_
  right
  rw [add_zero] at hc
  gexact hc
  left
  use d
  rw [add_succ] at hc
  apply succ_inj at hc
  gexact hc

-- 6. 같거나, 한 칸 위부터이거나 (10수)
theorem eq_or_succ_le (a b : MyNat) (h : a ≤ b) : a = b ∨ succ a ≤ b := by
  obtain ⟨c, hc⟩ := h
  cases c with | zero => ?_ | succ d => ?_
  left
  rw [add_zero] at hc
  gexact hc
  right
  use d
  rw [succ_add]
  rw [← add_succ]
  gexact hc

-- 7. 어느 둘이든 견줄 수 있다 (14수) : 로드맵의 le_total
theorem le_total2 (a b : MyNat) : a ≤ b ∨ b ≤ a := by
  induction b
  right
  bapply zero_le
  rcases ih with h | h
  left
  bapply le_succ_of_le
  gexact h
  apply eq_or_succ_le at h
  rcases h with h | h
  left
  rw [h]
  bapply le_succ_self
  right
  gexact h

-- 8. 작거나 같거나, 아니면 크거나 (11수) : 새 조작, 카드를 가정으로 꺼내 놓기. 소수 월드의 관문
theorem le_or_lt (a b : MyNat) : a ≤ b ∨ succ b ≤ a := by
  have h := le_total2 a b
  rcases h with h | h
  left
  gexact h
  apply eq_or_succ_le at h
  rcases h with h | h
  left
  rw [h]
  bapply le_refl
  right
  gexact h

-- 9. 부등식끼리 더하기 (9수)
theorem add_le_add (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ b + d := by
  obtain ⟨e, he⟩ := h1
  obtain ⟨f, hf⟩ := h2
  use e + f
  rw [← he]
  rw [← hf]
  rw [add_assoc]
  rw [add_left_comm c e f]
  rw [← add_assoc]
  with_reducible rfl

-- 10. 2의 거듭제곱은 1 이상 (9수) : 내놓는 식 없이
theorem one_le_two_pow (n : MyNat) : 1 ≤ 2 ^ n := by
  induction n
  rw [pow_zero]
  bapply le_refl
  rw [pow_succ]
  rw [mul_two]
  obtain ⟨c, hc⟩ := ih
  rw [← hc]
  rw [add_assoc]
  bapply le_add_right

-- 11. 보스: 거듭제곱은 앞질러 간다 (10수) : n < 2 ^ n
theorem lt_two_pow (n : MyNat) : succ n ≤ 2 ^ n := by
  induction n
  rw [pow_zero]
  rw [one_eq_succ_zero]
  bapply le_refl
  rw [pow_succ]
  rw [mul_two]
  rw [← add_one]
  bapply add_le_add
  gexact ih
  bapply one_le_two_pow

-- 도전: 베르누이 부등식 (18수)
theorem bernoulli (a n : MyNat) : 1 + n * a ≤ (1 + a) ^ n := by
  induction n
  rw [zero_mul]
  rw [add_zero]
  rw [pow_zero]
  bapply le_refl
  rw [pow_succ]
  obtain ⟨d, hd⟩ := ih
  rw [← hd]
  rw [mul_add]
  rw [mul_one]
  rw [succ_mul]
  rw [← add_assoc]
  bapply add_le_add
  bapply le_add_right
  rw [add_assoc]
  rw [add_mul]
  rw [one_mul]
  bapply le_add_right

end MyNat
