import Scratch.Final.Cancel
open MyNat
set_option linter.unusedVariables false

/-!
# 부등식 (설계 초안): 필수 9판, 선택 2판

`a ≤ b` 는 `∃ c, a + c = b` 다.
-/
namespace MyNat

-- 1. 얼마를 더하면 (2수) : use
theorem le_add_right (a b : MyNat) : a ≤ a + b := by
  use b
  with_reducible rfl

-- 2. 연습: 제자리 (3수)
theorem le_refl (a : MyNat) : a ≤ a := by
  use 0
  rw [add_zero]
  with_reducible rfl

-- 미끼: 틀린 수를 내놓으면 닫을 수 없다
example (a : MyNat) : a ≤ a := by
  use 1
  fail_if_success with_reducible rfl
  sorry

-- 3. 연습: 0에서 출발 (3수)
theorem zero_le (a : MyNat) : 0 ≤ a := by
  use a
  rw [zero_add]
  with_reducible rfl

-- 4. (선택) 연습: 모양이 다른 증인 (3수)
theorem ineq_4 (a b c : MyNat) : a + c ≤ a + b + c := by
  use b
  rw [add_right_comm]
  with_reducible rfl

-- 5. 갈림길: 어느 쪽이 참일까 (2수) : left / right
theorem ineq_5 (a b : MyNat) : a + b ≤ a ∨ a ≤ a + b := by
  right
  bapply le_add_right

-- 미끼: 틀린 쪽을 고르면 카드가 걸리지 않는다
example (a b : MyNat) : a + b ≤ a ∨ a ≤ a + b := by
  left
  fail_if_success bapply le_add_right
  sorry

-- 6. 꺼내 쓰기 (5수) : obtain
theorem le_succ_of_le (a b : MyNat) (h : a ≤ b) : a ≤ succ b := by
  obtain ⟨c, hc⟩ := h
  use succ c
  rw [add_succ]
  rw [hc]
  with_reducible rfl

-- 7. 이어 붙이기 (6수)
theorem le_trans (a b c : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) : a ≤ c := by
  obtain ⟨d, hd⟩ := h1
  obtain ⟨e, he⟩ := h2
  use d + e
  rw [← add_assoc]
  rw [hd]
  gexact he

-- 8. (선택) 연습: 양쪽에 같은 것을 더해도 (5수)
theorem add_le_add_right (a b c : MyNat) (h : a ≤ b) : a + c ≤ b + c := by
  obtain ⟨d, hd⟩ := h
  use d
  rw [add_right_comm]
  rw [hd]
  with_reducible rfl

-- 9. 0이거나 1 이상이거나 (7수) : 경우마다 다른 쪽
theorem eq_zero_or_one_le (a : MyNat) : a = 0 ∨ 1 ≤ a := by
  cases a with | zero => ?_ | succ d => ?_
  left
  with_reducible rfl
  right
  use d
  rw [one_add]
  with_reducible rfl

-- 10. 연습: 0 아래는 없다 (3수) : 소거 카드의 귀환
theorem le_zero (a : MyNat) (h : a ≤ 0) : a = 0 := by
  obtain ⟨c, hc⟩ := h
  apply eq_zero_of_add_eq_zero at hc
  gexact hc

-- 11. 보스: 갔다가 돌아오면 (9수)
theorem le_antisymm (a b : MyNat) (h1 : a ≤ b) (h2 : b ≤ a) : a = b := by
  obtain ⟨c, hc⟩ := h1
  obtain ⟨d, hd⟩ := h2
  rw [← hc] at hd
  rw [add_assoc] at hd
  apply add_right_eq_self at hd
  apply eq_zero_of_add_eq_zero at hd
  rw [hd] at hc
  rw [add_zero] at hc
  gexact hc

-- 뺀 판: le_total 은 19수에 갈래가 넷이다 (가정의 "또는"을 가르는 조작도 새로 필요)
theorem le_total (a b : MyNat) : a ≤ b ∨ b ≤ a := by
  induction b
  right
  bapply zero_le
  rcases ih with h | h
  left
  bapply le_succ_of_le
  gexact h
  obtain ⟨c, hc⟩ := h
  cases c with | zero => ?_ | succ d => ?_
  left
  rw [add_zero] at hc
  rw [← hc]
  bapply le_succ_of_le
  bapply le_refl
  right
  use d
  rw [succ_add]
  rw [← add_succ]
  gexact hc

end MyNat
