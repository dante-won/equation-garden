import Scratch.Final.Implication
open MyNat
set_option linter.unusedVariables false

/-!
# 소거 (설계 초안): 필수 7판, 선택 1판, 도전 1판
-/
namespace MyNat

-- 1. 말이 안 되는 가정 (2수) : contradiction, 규칙 카드 succ_ne_zero
theorem can_1 (a : MyNat) (h : succ a = 0) : (0 : MyNat) = 1 := by
  apply succ_ne_zero at h
  gcontra

-- 제한판 contradiction 은 규칙 카드 없이 succ a = 0 을 알아채지 못한다
example (a : MyNat) (h : succ a = 0) : (0 : MyNat) = 1 := by
  fail_if_success gcontra
  sorry

-- 참고: Lean 기본 contradiction 은 카드 없이도 닫는다. 그래서 게임에는 제한판이 필요하다.
-- 기본판을 그대로 쓰면 소거 1, 2, 3번과 정수론 도전 1이 한 수씩 줄어든다
example (a : MyNat) (h : succ a = 0) : (0 : MyNat) = 1 := by
  contradiction

example (a b : MyNat) (hc : (0 : MyNat) = succ b) : a ≤ succ b := by
  contradiction

-- 2. (선택) 연습: a + 1 = 0이라면 (3수)
theorem can_2 (a : MyNat) (h : a + 1 = 0) : a = 5 := by
  rw [add_one] at h
  apply succ_ne_zero at h
  gcontra

-- 3. 합이 0이면 (6수) : cases
theorem eq_zero_of_add_eq_zero (a b : MyNat) (h : a + b = 0) : a = 0 := by
  cases b with | zero => ?_ | succ d => ?_
  rw [add_zero] at h
  gexact h
  rw [add_succ] at h
  apply succ_ne_zero at h
  gcontra

-- 4. 양쪽에서 같은 것 지우기 (9수) : 귀납 가정이 화살표
theorem add_right_cancel (a b n : MyNat) (h : a + n = b + n) : a = b := by
  induction n
  rw [add_zero] at h
  rw [add_zero] at h
  gexact h
  rw [add_succ] at h
  rw [add_succ] at h
  apply succ_inj at h
  apply ih at h
  gexact h

-- 5. 연습: 방정식에서 지우기 (3수)
theorem can_5 (a b : MyNat) (h : a + b = b + 2) : a = 2 := by
  rw [add_comm b 2] at h
  apply add_right_cancel at h
  gexact h

-- 6. 연습: 앞에서도 지우기 (4수)
theorem add_left_cancel (a b n : MyNat) (h : n + a = n + b) : a = b := by
  rw [add_comm n a] at h
  rw [add_comm n b] at h
  apply add_right_cancel at h
  gexact h

-- 7. 더해도 그대로라면 (3수) : 오른쪽 a 한 곳만 a + 0 으로
theorem add_right_eq_self (a b : MyNat) (h : a + b = a) : b = 0 := by
  nth_rw 2 [← add_zero a] at h
  apply add_left_cancel at h
  gexact h

-- 다른 풀이: 자리 지정 없이 5수
example (a b : MyNat) (h : a + b = a) : b = 0 := by
  rw [← add_zero a] at h
  rw [add_assoc] at h
  apply add_left_cancel at h
  rw [zero_add] at h
  gexact h

-- 다른 풀이: 귀납 7수
example (a b : MyNat) (h : a + b = a) : b = 0 := by
  induction a
  rw [zero_add] at h
  gexact h
  rw [succ_add] at h
  apply succ_inj at h
  apply ih at h
  gexact h

-- 8. 보스: 숨은 0 찾기 (5수)
theorem hidden_zero (a b c : MyNat) (h : a + (b + c) = c + a) : b = 0 := by
  rw [add_comm c a] at h
  apply add_left_cancel at h
  rw [add_comm] at h
  apply add_right_eq_self at h
  gexact h

-- 다른 풀이: c 를 먼저 지우기, 역시 5수
example (a b c : MyNat) (h : a + (b + c) = c + a) : b = 0 := by
  rw [add_comm] at h
  apply add_right_cancel at h
  rw [add_comm] at h
  apply add_right_eq_self at h
  gexact h

-- 미끼: 자리를 맞추기 전에는 지우개 카드가 걸리지 않는다
example (a b c : MyNat) (h : a + (b + c) = c + a) : b = 0 := by
  fail_if_success apply add_left_cancel at h
  fail_if_success apply add_right_cancel at h
  sorry

-- 도전: 2 + 2 ≠ 5 (6수) : 덧셈 도전의 사실을 가정 h5 로 받는다
theorem two_add_two_ne_five (h5 : (2 : MyNat) + 3 = 5) : (2 : MyNat) + 2 ≠ 5 := by
  intro h
  rw [← h5] at h
  apply add_left_cancel at h
  rw [three_eq_succ_two] at h
  apply ne_succ_self at h
  gexact h

-- 다른 풀이: h5 없이 한 겹씩 벗기기 11수
example : (2 : MyNat) + 2 ≠ 5 := by
  intro h
  nth_rw 2 [two_eq_succ_one] at h
  rw [add_succ] at h
  rw [add_one] at h
  rw [five_eq_succ_four] at h
  apply succ_inj at h
  rw [four_eq_succ_three] at h
  apply succ_inj at h
  rw [three_eq_succ_two] at h
  apply ne_succ_self at h
  gexact h

-- 숲의 보스 카드 ne_succ_self 가 없다면: 지운 뒤 0 = 1 까지 벗겨야 해서 11수
example (h5 : (2 : MyNat) + 3 = 5) : (2 : MyNat) + 2 ≠ 5 := by
  intro h
  rw [← h5] at h
  apply add_left_cancel at h
  rw [three_eq_succ_two] at h
  nth_rw 1 [two_eq_succ_one] at h
  apply succ_inj at h
  rw [two_eq_succ_one] at h
  nth_rw 1 [one_eq_succ_zero] at h
  apply succ_inj at h
  apply zero_ne_one at h
  gexact h

end MyNat
