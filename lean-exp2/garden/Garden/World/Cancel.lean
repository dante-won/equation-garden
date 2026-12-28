module

prelude
public import Garden.World.Implication
import Garden.StageCmd
import Garden.Tactic

/-!
# 소거 (본줄기 11스테이지, 도전 4)

함의 숲 보스가 연다. 새 조작은 `contradiction`(1번)과 `cases`(2번)이고, 규칙 카드는
`succ_ne_zero` 한 장이다(1번).

묶음은 모순인 가정(1번, 연습) → 경우 나누기(2번) → 지우개(3번)와 그 카드로 푸는 세 판(4~6번)
→ 보스(7번) → 도전. 3번은 가정을 든 채로 귀납을 걸어서 귀납 가정이 화살표로 나오는 첫 판이다.
id가 숫자가 아닌 판 가운데 `cancel.add_one` 은 설계의 "선택" 판이고, `cancel.same_sum`(2번 뒤),
`cancel.peel_cancel`(5번 뒤), `cancel.no_growth`(6번 뒤)는 1.4 에서 끼운 연습 판이다. 끼운 판은 카드를 주지 않는다.

도전 판은 쉬운 것부터 놓는다: `cancel.c2`(✦), `cancel.c1` 과 `cancel.c3`(✦✦), `cancel.c4`(✦✦✦). 이 월드까지의 카드만 쓴다.

모든 판이 가정 `h` 를 이름 붙여 미리 준다. `intro` 를 누르는 기계적인 한 수가 없고,
귀납이나 경우 나누기를 걸면 `h` 가 따라 바뀐다.
-/

public section

namespace MyNat

Stage "cancel.1" "말이 안 되는 가정" theorem par: 2
  teaches: "contradiction: 가정이 거짓이면 무엇이든 증명된다. 규칙 카드 succ_ne_zero"
  tactics: ["contradiction"]
  cards: [succ_ne_zero]
  hints: "0 = 1은 거짓이라 카드로 직접 증명할 수는 없습니다. 그런데 가정 h도 있을 수 없는 일입니다. 모순인 가정에서는 무엇이든 나올 수 있습니다."
         "새 규칙 카드 succ_ne_zero는 \"다음 수는 0이 아니다\"라는 뜻입니다. apply로 가정 h에 대면 h가 False(거짓)가 됩니다. 가정에 False가 있으면 contradiction 카드로 어떤 목표든 끝낼 수 있습니다."
         "apply succ_ne_zero at h, contradiction"
  no_card
  theorem absurd_hyp (a : MyNat) (h : succ a = 0) : (0 : MyNat) = 1 := by
    apply succ_ne_zero at h
    contradiction

Stage "cancel.add_one" "연습: a + 1 = 0이라면" practice par: 3
  teaches: "가정을 규칙 카드가 알아보는 모양으로 먼저 고친다"
  hints: "a + 1은 a의 다음 수입니다. 다음 수는 0일 수 없습니다."
         "가정 h에 add_one을 쓰면 succ a = 0이 됩니다. 그다음은 앞 판과 같습니다. 목표 a = 5는 건드릴 필요도 없습니다."
         "rw [add_one] at h, apply succ_ne_zero at h, contradiction"
  no_card
  theorem add_one_eq_zero (a : MyNat) (h : a + 1 = 0) : a = 5 := by
    rw [add_one] at h
    apply succ_ne_zero at h
    contradiction

Stage "cancel.2" "합이 0이면" theorem par: 6
  teaches: "cases: 수 하나를 0일 때와 다음 수일 때로 나누기"
  tactics: ["cases"]
  hints: "b가 0인 경우와 다음 수인 경우로 나눠 보세요. 이번에는 귀납 가정이 필요 없습니다."
         "cases 카드로 b를 나누면 가정 h도 따라서 바뀝니다. b가 0이면 h를 add_zero로 다듬어서 그대로 내밀면 됩니다. b가 succ d이면 add_succ로 h를 '다음 수 = 0' 모양으로 만들 수 있는데, 그것은 모순입니다."
         "cases b, rw [add_zero] at h, exact h, rw [add_succ] at h, apply succ_ne_zero at h, contradiction"
  theorem eq_zero_of_add_eq_zero (a b : MyNat) (h : a + b = 0) : a = 0 := by
    cases b
    rw [add_zero] at h
    exact h
    rw [add_succ] at h
    apply succ_ne_zero at h
    contradiction

Stage "cancel.same_sum" "연습: 합이 0이면 둘은 같다" practice par: 6
  teaches: "경우를 나누면 가정뿐 아니라 목표도 따라 바뀐다"
  hints: "이번에도 b를 0일 때와 다음 수일 때로 나눕니다. 나누고 나면 목표의 b도 같이 바뀌어 있을 것입니다."
         "cases 카드로 b를 나눠 주세요. b가 0이면 목표는 a = 0이 되는데, h를 add_zero로 다듬으면 바로 그 뜻입니다. b가 succ d이면 add_succ로 h를 '다음 수 = 0' 모양으로 만들 수 있고, 그것은 모순입니다."
         "cases b, rw [add_zero] at h, exact h, rw [add_succ] at h, apply succ_ne_zero at h, contradiction"
  no_card
  theorem eq_of_add_eq_zero (a b : MyNat) (h : a + b = 0) : a = b := by
    cases b
    rw [add_zero] at h
    exact h
    rw [add_succ] at h
    apply succ_ne_zero at h
    contradiction

Stage "cancel.3" "양쪽에서 같은 것 지우기" theorem par: 9
  teaches: "가정을 든 채로 귀납법: 귀납 가정 ih가 화살표로 나온다"
  hints: "n에 귀납법을 써 보세요. 이번에는 귀납 가정 ih가 화살표 모양입니다."
         "n이 0이면 h의 양변을 add_zero로 다듬어서 내밉니다. n이 succ k이면 h의 양변을 add_succ로 바꾸고 succ_inj로 한 겹 벗겨 주세요. 그러면 h가 ih의 입구와 같은 모양이 되고, ih에 넣으면 a = b가 나옵니다."
         "induction n, rw [add_zero] at h 두 번, exact h, rw [add_succ] at h 두 번, apply succ_inj at h, apply ih at h, exact h"
  theorem add_right_cancel (a b n : MyNat) (h : a + n = b + n) : a = b := by
    induction n
    rw [add_zero] at h
    rw [add_zero] at h
    exact h
    rw [add_succ] at h
    rw [add_succ] at h
    apply succ_inj at h
    apply ih at h
    exact h

Stage "cancel.4" "연습: 방정식에서 지우기" practice par: 3
  teaches: "지우개 카드는 양변 끝이 같을 때 쓴다"
  hints: "지우개 카드는 양변 끝이 같을 때 쓸 수 있습니다. 오른쪽의 순서를 바꿔 보세요."
         "가정 h의 오른쪽 b + 2를 add_comm으로 2 + b로 바꾸면 양변이 다 b로 끝납니다. 자리를 골라서 오른쪽만 바꿔 주세요. 그다음에는 add_right_cancel에 h를 넣으면 됩니다."
         "rw [add_comm b 2] at h, apply add_right_cancel at h, exact h"
  no_card
  theorem solve_by_cancel (a b : MyNat) (h : a + b = b + 2) : a = 2 := by
    rw [add_comm b 2] at h
    apply add_right_cancel at h
    exact h

Stage "cancel.set" "연습: 긴 식을 한 글자로" practice par: 5
  teaches: "set: 긴 식에 이름을 붙여 한 글자로 치환하기"
  tactics: ["set"]
  hints: "양변에 똑같이 긴 덩어리 m + n + m이 있습니다. 이 덩어리가 글자 하나였다면 앞 판과 똑같은 문제일 것입니다."
         "새 택틱 set은 칠판의 식 덩어리에 이름을 붙여 줍니다. set을 고르고 m + n + m을 누르면 새 글자 c와 가정 hc : m + n + m = c가 생깁니다. 칠판은 아직 그대로입니다. hc로 h를 바꿔 쓰면 긴 덩어리가 c가 되고, 그다음은 앞 판처럼 순서를 바꾸고 지우면 됩니다."
         "set c := m + n + m, rw [hc] at h, rw [add_comm c 2] at h, apply add_right_cancel at h, exact h"
  no_card
  theorem cancel_long (a m n : MyNat) (h : a + (m + n + m) = m + n + m + 2) : a = 2 := by
    set c := m + n + m
    rw [hc] at h
    rw [add_comm c 2] at h
    apply add_right_cancel at h
    exact h

Stage "cancel.5" "연습: 앞에서도 지우기" practice par: 4
  teaches: "순서를 바꾸면 이미 가진 카드의 모양이 된다"
  hints: "이번에는 같은 것이 앞에 있습니다. 뒤에 있었다면 이미 가진 카드로 끝났을 것입니다."
         "가정 h의 양변을 add_comm으로 한 번씩 뒤집으면 a + n = b + n이 됩니다. 자리를 골라서 한쪽씩 바꿔 주세요. 그다음은 add_right_cancel입니다."
         "rw [add_comm n a] at h, rw [add_comm n b] at h, apply add_right_cancel at h, exact h"
  theorem add_left_cancel (a b n : MyNat) (h : n + a = n + b) : a = b := by
    rw [add_comm n a] at h
    rw [add_comm n b] at h
    apply add_right_cancel at h
    exact h

Stage "cancel.peel_cancel" "연습: 벗기고 지우기" practice par: 4
  teaches: "숲의 succ_inj와 이 월드의 지우개를 이어 쓴다"
  hints: "양변에 succ가 한 겹씩, n이 하나씩 붙어 있습니다. 하나씩 걷어 내 보세요."
         "가정 h의 왼쪽에 succ_add를 써서 succ를 밖으로 꺼내면 양변이 succ로 시작합니다. succ_inj로 한 겹 벗기면 a + n = b + n이 되고, add_right_cancel로 n을 지우면 됩니다."
         "rw [succ_add] at h, apply succ_inj at h, apply add_right_cancel at h, exact h"
  no_card
  theorem peel_and_cancel (a b n : MyNat) (h : succ a + n = succ (b + n)) : a = b := by
    rw [succ_add] at h
    apply succ_inj at h
    apply add_right_cancel at h
    exact h

Stage "cancel.6" "더해도 그대로라면" theorem par: 3
  teaches: "지울 짝이 없으면 만든다: a는 a + 0이기도 하다"
  hints: "오른쪽에는 지울 짝이 없어 보입니다. 그런데 a는 a + 0이라고도 적을 수 있습니다."
         "add_zero를 거꾸로(←) 써서 가정 h의 오른쪽 a 한 곳만 a + 0으로 바꿔 주세요. 그러면 양변이 a +로 시작하므로 add_left_cancel로 a를 지울 수 있습니다."
         "nth_rw 2 [← add_zero a] at h, apply add_left_cancel at h, exact h"
  theorem add_right_eq_self (a b : MyNat) (h : a + b = a) : b = 0 := by
    nth_rw 2 [← add_zero a] at h
    apply add_left_cancel at h
    exact h

Stage "cancel.no_growth" "연습: 더했는데 그대로일 수는 없다" practice par: 3
  teaches: "방금 받은 카드와 첫 판의 카드를 이으면 모순인 가정이 드러난다"
  hints: "목표 0 = 1은 거짓이라 카드로 직접 증명할 수는 없습니다. 대신 가정 h가 모순임을 보여 주세요. a에 다음 수를 더했는데 a 그대로라면, 더한 수는 0이어야 합니다."
         "add_right_eq_self에 h를 넣으면 succ b = 0이 됩니다. 다음 수는 0이 아니므로 succ_ne_zero로 False를 만들고 contradiction으로 끝내 주세요."
         "apply add_right_eq_self at h, apply succ_ne_zero at h, contradiction"
  no_card
  theorem no_growth (a b : MyNat) (h : a + succ b = a) : (0 : MyNat) = 1 := by
    apply add_right_eq_self at h
    apply succ_ne_zero at h
    contradiction

Stage "cancel.7" "보스: 숨은 0 찾기" boss par: 5
  teaches: "새로운 것 없음, 이 월드의 지우개 카드 전부"
  hints: "양변에 똑같이 들어 있는 것부터 지워 보세요. 지우려면 먼저 자리를 맞춰 줘야 합니다."
         "지우개 카드를 바로 대면 모양이 안 맞습니다. 오른쪽 c + a를 a + c로 뒤집으면 양변이 a +로 시작해서 add_left_cancel을 쓸 수 있습니다. 남은 b + c = c를 한 번 더 뒤집으면 add_right_eq_self의 입구와 같은 모양이 됩니다."
         "rw [add_comm c a] at h, apply add_left_cancel at h, rw [add_comm] at h, apply add_right_eq_self at h, exact h"
  unlocks: ["inequality", "group"]
  no_card
  theorem hidden_zero (a b c : MyNat) (h : a + (b + c) = c + a) : b = 0 := by
    rw [add_comm c a] at h
    apply add_left_cancel at h
    rw [add_comm] at h
    apply add_right_eq_self at h
    exact h

Stage "cancel.c2" "도전: 셋의 합이 0이면" challenge par: 3 difficulty: 1
  teaches: "카드를 한 번 대면 한 겹만 벗겨진다. 같은 카드를 다시 댄다"
  hints: "a + b + c는 (a + b) + c입니다. 합이 0이면 앞의 덩어리도 0입니다."
         "eq_zero_of_add_eq_zero에 h를 넣으면 a + b = 0이 됩니다. 한 번 더 넣으면 a = 0입니다."
         "apply eq_zero_of_add_eq_zero at h 두 번, exact h"
  no_card
  theorem three_sum_zero (a b c : MyNat) (h : a + b + c = 0) : a = 0 := by
    apply eq_zero_of_add_eq_zero at h
    apply eq_zero_of_add_eq_zero at h
    exact h

Stage "cancel.c1" "도전: 2 + 2 ≠ 5" challenge par: 6 difficulty: 2
  teaches: "앞 월드의 카드가 모이는 판"
  hints: "가정 h5는 5를 2 + 3으로 바꿔 써도 된다는 뜻입니다. 그러면 양변이 다 2로 시작합니다."
         "intro로 2 + 2 = 5를 가정 h로 받고, h5를 거꾸로(←) 써서 h의 5를 2 + 3으로 바꿔 주세요. 앞의 2를 add_left_cancel로 지우면 2 = 3이 남습니다. 3을 succ 2로 풀면 숲의 보스 카드 ne_succ_self로 끝낼 수 있습니다."
         "intro, rw [← h5] at h, apply add_left_cancel at h, rw [three_eq_succ_two] at h, apply ne_succ_self at h, exact h"
  no_card
  theorem two_add_two_ne_five (h5 : (2 : MyNat) + 3 = 5) : (2 : MyNat) + 2 ≠ 5 := by
    intro
    rw [← h5] at h
    apply add_left_cancel at h
    rw [three_eq_succ_two] at h
    apply ne_succ_self at h
    exact h

Stage "cancel.c3" "도전: 두 번 지우기" challenge par: 6 difficulty: 2
  teaches: "지울 것이 둘이면 하나씩, 자리를 맞춰 가며 지운다"
  hints: "양변에 a와 c가 다 들어 있습니다. 먼저 a를 양변 맨 앞으로 모아 보세요."
         "오른쪽 c + d + a를 add_comm으로 a + (c + d)로 뒤집고, 왼쪽은 add_assoc로 a + (b + c)로 묶으면 add_left_cancel로 a를 지울 수 있습니다. 남은 b + c = c + d에서 오른쪽을 d + c로 뒤집으면 add_right_cancel로 c도 지울 수 있습니다."
         "rw [add_comm (c + d) a] at h, rw [add_assoc] at h, apply add_left_cancel at h, rw [add_comm c d] at h, apply add_right_cancel at h, exact h"
  no_card
  theorem cancel_twice (a b c d : MyNat) (h : a + b + c = c + d + a) : b = d := by
    rw [add_comm (c + d) a] at h
    rw [add_assoc] at h
    apply add_left_cancel at h
    rw [add_comm c d] at h
    apply add_right_cancel at h
    exact h

Stage "cancel.c4" "도전: 같은 수 둘로는 1을 못 만든다" challenge par: 9 difficulty: 3
  teaches: "경우 나누기와 벗기기를 섞는다: 0이면 바로 거짓이고, 다음 수이면 한 겹 벗겨서 거짓이다"
  hints: "a가 0인 경우와 다음 수인 경우로 나눠 보세요. 어느 쪽이든 가정이 모순입니다."
         "cases로 a를 나눕니다. a가 0이면 h를 add_zero로 다듬은 것이 목표 그대로입니다. a가 succ d이면 add_succ로 succ를 밖으로 꺼내고, 1을 succ 0으로 펼쳐서 한 겹 벗겨 주세요. 남은 succ d + d = 0은 succ_add를 쓰면 '다음 수 = 0' 모양이라 모순입니다."
         "cases a, rw [add_zero] at h, exact h, rw [add_succ] at h, rw [one_eq_succ_zero] at h, apply succ_inj at h, rw [succ_add] at h, apply succ_ne_zero at h, contradiction"
  no_card
  theorem double_ne_one (a : MyNat) (h : a + a = 1) : (0 : MyNat) = 1 := by
    cases a
    rw [add_zero] at h
    exact h
    rw [add_succ] at h
    rw [one_eq_succ_zero] at h
    apply succ_inj at h
    rw [succ_add] at h
    apply succ_ne_zero at h
    contradiction

end MyNat

namespace Garden

def World.cancel : WorldData where
  id := "cancel"
  name := "소거"
  requires := List.cons "implication.9" List.nil
  stages := List.cons Stage.«cancel.1» <| List.cons Stage.«cancel.add_one» <|
    List.cons Stage.«cancel.2» <| List.cons Stage.«cancel.same_sum» <| List.cons Stage.«cancel.3» <|
    List.cons Stage.«cancel.4» <| List.cons Stage.«cancel.set» <| List.cons Stage.«cancel.5» <| List.cons Stage.«cancel.peel_cancel» <|
    List.cons Stage.«cancel.6» <| List.cons Stage.«cancel.no_growth» <| List.cons Stage.«cancel.7» <|
    List.cons Stage.«cancel.c2» <| List.cons Stage.«cancel.c1» <|
    List.cons Stage.«cancel.c3» <| List.cons Stage.«cancel.c4» List.nil

end Garden
