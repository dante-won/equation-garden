import Scratch.Final.Harness
open MyNat
set_option linter.unusedVariables false

/-!
# 함의 숲 (설계 초안): 필수 9판, 선택 2판

택틱 한 줄이 한 수다. 판 번호와 이름은 설계 문서와 같다. `-- 다른 풀이`, `-- 미끼` 는 문서에서 언급한 것의 확인이다.
-/
namespace MyNat

-- 1. 이미 가진 것 (1수) : exact
theorem imp_1 (a b c : MyNat) (h1 : a = b) (h2 : a + b = c) : a + b = c := by
  gexact h2

-- 미끼: h1 로 목표를 먼저 바꾸면 h2 와 어긋난다
example (a b c : MyNat) (h1 : a = b) (h2 : a + b = c) : a + b = c := by
  rw [h1]
  fail_if_success gexact h2
  sorry

-- 2. 가정을 다듬기 (2수) : rw … at
theorem imp_2 (a b : MyNat) (h : a + 0 = b) : a = b := by
  rw [add_zero] at h
  gexact h

-- 다른 풀이: 옛 방식 3수
example (a b : MyNat) (h : a + 0 = b) : a = b := by
  rw [← h]
  rw [add_zero]
  with_reducible rfl

-- 3. (선택) 연습: 가정끼리 잇기 (2수)
theorem imp_3 (a b c : MyNat) (h1 : a = b) (h2 : b = c) : a = c := by
  rw [h1]
  gexact h2

example (a b c : MyNat) (h1 : a = b) (h2 : b = c) : a = c := by
  rw [h2] at h1
  gexact h1

-- 4. 화살표 받기 (3수) : intro
theorem imp_4 (a b : MyNat) : a = b → a + 0 = b := by
  intro h
  rw [add_zero]
  gexact h

-- 5. 다음 수 벗기기 (2수) : apply … at, 규칙 카드 succ_inj
theorem imp_5 (a b : MyNat) (h : succ a = succ b) : a = b := by
  apply succ_inj at h
  gexact h

-- 6. (선택) 연습: 양쪽에서 1 덜기 (4수)
theorem imp_6 (a b : MyNat) (h : a + 1 = b + 1) : a = b := by
  rw [add_one] at h
  rw [add_one] at h
  apply succ_inj at h
  gexact h

-- 다른 풀이: 목표에서 거꾸로, 역시 4수
example (a b : MyNat) (h : a + 1 = b + 1) : a = b := by
  bapply succ_inj
  rw [← add_one]
  rw [← add_one]
  gexact h

-- 7. 방정식 풀기 (4수)
theorem imp_7 (x : MyNat) (h : x + 1 = 2) : x = 1 := by
  rw [two_eq_succ_one] at h
  rw [add_one] at h
  apply succ_inj at h
  gexact h

-- 8. 숲길 (3수) : 화살표 가정을 가정에, 또는 목표에
theorem imp_8 (a b c : MyNat) (h1 : a = 0 → b = 0) (h2 : b = 0 → c = 0) (h : a = 0) : c = 0 := by
  apply h1 at h
  apply h2 at h
  gexact h

example (a b c : MyNat) (h1 : a = 0 → b = 0) (h2 : b = 0 → c = 0) (h : a = 0) : c = 0 := by
  bapply h2
  bapply h1
  gexact h

-- 9. 막다른 길 (3수) : 목표에서 거꾸로 가면 외길
theorem imp_9 (a b c d : MyNat) (h1 : a = 0 → b = 0) (h2 : a = 0 → c = 0) (h3 : c = 0 → d = 0)
    (h : a = 0) : d = 0 := by
  bapply h3
  bapply h2
  gexact h

-- 미끼: 앞으로 걷다 h1 을 타면 막힌다
example (a b c d : MyNat) (h1 : a = 0 → b = 0) (h2 : a = 0 → c = 0) (h3 : c = 0 → d = 0)
    (h : a = 0) : d = 0 := by
  apply h1 at h
  fail_if_success apply h2 at h
  fail_if_success apply h3 at h
  fail_if_success gexact h
  sorry

-- 10. 0은 1이 아니다 (4수) : ≠ 는 화살표, 규칙 카드 zero_ne_succ
theorem zero_ne_one : (0 : MyNat) ≠ 1 := by
  intro h
  rw [one_eq_succ_zero] at h
  apply zero_ne_succ at h
  gexact h

-- 11. 보스: 자기 다음 수와는 다르다 (6수)
theorem ne_succ_self (a : MyNat) : a ≠ succ a := by
  induction a
  bapply zero_ne_succ
  intro h
  apply succ_inj at h
  apply ih at h
  gexact h

end MyNat
