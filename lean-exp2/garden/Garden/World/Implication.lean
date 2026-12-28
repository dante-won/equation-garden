module

prelude
public import Garden.World.Addition
import Garden.StageCmd
import Garden.Tactic

/-!
# 함의 숲 (본줄기 13스테이지, 도전 5)

처음으로 가정이 일을 하는 월드. 덧셈 보스가 연다. 새 조작은 넷이고 한 판에 하나씩 나온다:
`exact`(1번), `rw … at`(2번), `intro`(4번), `apply`(6번). 규칙 카드는 두 장이다:
`succ_inj`(6번)와 `zero_ne_succ`(12번).

묶음은 가정 다루기(1~5번) → 화살표 카드와 방정식(6~8번) → 숲길 미로(9~11번) → ≠와 보스(12~13번).
id가 숫자가 아닌 판(`implication.chain`, `implication.take_polish`, `implication.sub_one`, `implication.join`)은
연습 판이다. 앞의 둘은 설계의 "선택" 판이고, 뒤의 둘(5번과 11번)은 1.4 에서 끼웠다. 끼운 판은 카드를 주지 않는다.

도전 판은 이 월드의 카드만 쓴다(곱셈 없이 열리는 월드라 곱셈 카드를 쓸 수 없다): ✦ 둘, ✦✦ 둘, ✦✦✦ 하나.
-/

public section

-- 1번과 10번의 `h1` 은 일부러 쓰이지 않는 가정(미끼)이다.
set_option linter.unusedVariables false

namespace MyNat

Stage "implication.1" "이미 가진 것" theorem par: 1
  teaches: "exact: 목표와 똑같은 가정을 내밀어 끝내기"
  tactics: ["exact"]
  hints: "가정을 하나씩 살펴보세요. 목표와 똑같이 생긴 것이 있습니다."
         "쓸 수 있다고 h1로 목표를 바꿔 버리면 h2와 어긋납니다. 아무것도 바꾸지 말고, exact 카드에 목표와 일치하는 가정을 끼워 주세요."
         "exact h2"
  no_card
  theorem have_it (a b c : MyNat) (h1 : a = b) (h2 : a + b = c) : a + b = c := by
    exact h2

Stage "implication.2" "가정을 다듬기" theorem par: 2
  teaches: "rw … at: 목표가 아니라 가정을 바꿔 쓰기"
  tactics: ["at"]
  hints: "목표에는 고칠 데가 없습니다. 대신 가정 쪽에 있는 a + 0은 고칠 수 있습니다."
         "rw 카드에 add_zero를 끼우고 대상을 가정 h로 바꿔 보세요. h가 a = b가 되면 목표와 똑같으므로 exact로 내밀면 됩니다."
         "rw [add_zero] at h, exact h"
  no_card
  theorem polish_hyp (a b : MyNat) (h : a + 0 = b) : a = b := by
    rw [add_zero] at h
    exact h

Stage "implication.chain" "연습: 가정끼리 잇기" practice par: 2
  teaches: "가정도 카드처럼 쓴다: 목표를 바꿔도 되고 다른 가정을 바꿔도 된다"
  hints: "가정 h1은 a를 b로 바꿔 주는 카드로도 쓸 수 있습니다."
         "rw에 h1을 끼워서 목표의 a를 b로 바꾸면 h2와 똑같아집니다. 반대로 h2로 h1을 바꿔도 됩니다."
         "rw [h1], exact h2"
  no_card
  theorem chain_hyps (a b c : MyNat) (h1 : a = b) (h2 : b = c) : a = c := by
    rw [h1]
    exact h2

Stage "implication.3" "화살표 받기" theorem par: 3
  teaches: "intro: 화살표의 왼쪽을 가정으로 받기"
  tactics: ["intro"]
  hints: "목표가 \"…이면 …이다\" 모양입니다. 앞쪽을 먼저 가정으로 받아 두세요."
         "intro 카드를 쓰면 화살표 왼쪽의 a = b가 가정 h가 되고, 오른쪽만 목표로 남습니다. 남은 a + 0을 정리하면 h와 똑같아집니다."
         "intro, rw [add_zero], exact h"
  no_card
  theorem take_arrow (a b : MyNat) : a = b → a + 0 = b := by
    intro
    rw [add_zero]
    exact h

Stage "implication.take_polish" "연습: 받아서 다듬기" practice par: 3
  teaches: "intro로 받은 가정도 다른 가정처럼 다듬는다"
  hints: "먼저 화살표의 왼쪽을 가정으로 받아 보세요. 받은 가정이 목표와 거의 같습니다."
         "intro로 a + 1 = b를 가정 h로 받습니다. rw 카드에 add_one을 끼우고 대상을 h로 바꾸면, h가 succ a = b가 돼서 목표와 똑같아집니다."
         "intro, rw [add_one] at h, exact h"
  no_card
  theorem take_and_polish (a b : MyNat) : a + 1 = b → succ a = b := by
    intro
    rw [add_one] at h
    exact h

Stage "implication.4" "다음 수 벗기기" theorem par: 2
  teaches: "apply … at: 화살표 카드에 가정을 넣기. 규칙 카드 succ_inj"
  tactics: ["apply"]
  cards: [succ_inj]
  hints: "새 규칙 카드는 양변의 succ를 한 겹 벗겨 줍니다. 가정 h에 한번 대 보세요."
         "succ_inj는 화살표 카드입니다. apply 카드에 succ_inj를 끼우고 대상을 가정 h로 고르면, h가 화살표의 오른쪽인 a = b로 바뀝니다."
         "apply succ_inj at h, exact h"
  no_card
  theorem peel_succ (a b : MyNat) (h : succ a = succ b) : a = b := by
    apply succ_inj at h
    exact h

Stage "implication.sub_one" "연습: 양쪽에서 1 덜기" practice par: 4
  teaches: "+ 1을 succ로 바꾸면 벗길 수 있는 모양이 된다"
  hints: "a + 1은 a의 다음 수입니다. 그렇게 바꿔 적어 보세요."
         "add_one을 가정 h에 두 번 쓰면 succ a = succ b가 됩니다. 그다음은 앞 판과 같습니다. 목표에 succ_inj를 대고 거꾸로 가는 길도 있습니다."
         "rw [add_one] at h 두 번, apply succ_inj at h, exact h"
  no_card
  theorem sub_one_both (a b : MyNat) (h : a + 1 = b + 1) : a = b := by
    rw [add_one] at h
    rw [add_one] at h
    apply succ_inj at h
    exact h

Stage "implication.5" "방정식 풀기" theorem par: 4
  teaches: "가정을 다듬어 방정식 x + 1 = 2를 푼다"
  hints: "양변을 \"무언가의 다음 수\" 모양으로 맞춰 보세요."
         "가정 h에서 2를 succ 1로 풀고 x + 1을 succ x로 바꾸면 succ x = succ 1이 됩니다. 한 겹 벗기면 답이 나옵니다."
         "rw [two_eq_succ_one] at h, rw [add_one] at h, apply succ_inj at h, exact h"
  no_card
  theorem solve_equation (x : MyNat) (h : x + 1 = 2) : x = 1 := by
    rw [two_eq_succ_one] at h
    rw [add_one] at h
    apply succ_inj at h
    exact h

Stage "implication.6" "숲길" theorem par: 3
  teaches: "화살표 가정: 가정에 대면 앞으로 가고, 목표에 대면 목표가 입구로 바뀐다"
  hints: "h는 지금 a = 0에 서 있습니다. 화살표 h1을 타면 어디로 가는지 보세요."
         "apply에 h1을 끼우고 가정 h에 대면 h가 b = 0이 됩니다. h2를 한 번 더 타면 목표와 같아집니다. 목표에 h2를 대고 거꾸로 걸어가도 됩니다."
         "apply h1 at h, apply h2 at h, exact h"
  no_card
  theorem forest_path (a b c : MyNat) (h1 : a = 0 → b = 0) (h2 : b = 0 → c = 0) (h : a = 0) : c = 0 := by
    apply h1 at h
    apply h2 at h
    exact h

Stage "implication.7" "막다른 길" theorem par: 3
  teaches: "목표에서 거꾸로 걷기"
  hints: "d = 0으로 들어오는 화살표는 하나뿐입니다. 이번에는 목표에서부터 거꾸로 걸어 보세요."
         "앞으로 걷다가 h1을 타면 b = 0에서 길이 끊깁니다. apply에 h3을 끼워서 목표에 대면 목표가 c = 0으로 바뀌고, h2를 대면 a = 0으로 바뀝니다."
         "apply h3, apply h2, exact h"
  no_card
  theorem dead_end (a b c d : MyNat) (h1 : a = 0 → b = 0) (h2 : a = 0 → c = 0) (h3 : c = 0 → d = 0)
      (h : a = 0) : d = 0 := by
    apply h3
    apply h2
    exact h

Stage "implication.join" "연습: 길 잇기" practice par: 4
  teaches: "화살표 둘을 이으면 화살표 하나가 된다"
  hints: "이번에는 목표도 화살표입니다. 입구인 a = 0을 먼저 가정으로 받으면 숲길과 같은 판이 됩니다."
         "intro로 a = 0을 가정 h로 받아 주세요. apply에 h1을 끼워서 h에 대면 b = 0이 되고, h2를 대면 c = 0이 됩니다. 목표에 h2, h1을 차례로 대고 거꾸로 걸어도 됩니다."
         "intro, apply h1 at h, apply h2 at h, exact h"
  no_card
  theorem join_paths (a b c : MyNat) (h1 : a = 0 → b = 0) (h2 : b = 0 → c = 0) : a = 0 → c = 0 := by
    intro
    apply h1 at h
    apply h2 at h
    exact h

Stage "implication.8" "0은 1이 아니다" theorem par: 4
  teaches: "≠는 \"같다고 치면 모순이다\"는 화살표. 규칙 카드 zero_ne_succ"
  cards: [zero_ne_succ]
  hints: "≠도 사실은 화살표입니다. 먼저 0 = 1을 가정으로 받아 보세요."
         "intro로 0 = 1을 가정 h로 받으면 목표는 False(거짓)가 됩니다. h의 1을 succ 0으로 풀면 새 규칙 카드 zero_ne_succ의 입구와 같은 모양이 되고, 카드에 넣으면 h가 False가 됩니다."
         "intro, rw [one_eq_succ_zero] at h, apply zero_ne_succ at h, exact h"
  theorem zero_ne_one : (0 : MyNat) ≠ 1 := by
    intro
    rw [one_eq_succ_zero] at h
    apply zero_ne_succ at h
    exact h

Stage "implication.9" "보스: 자기 다음 수와는 다르다" boss par: 6
  teaches: "새로운 것 없음, 이 월드에서 배운 것 전부"
  hints: "a가 무엇이든 다 성립해야 합니다. 0일 때는 규칙 카드에 바로 그 내용이 적혀 있습니다."
         "a에 귀납법을 써 보세요. 0일 때는 zero_ne_succ를 목표에 댑니다. 다음 수일 때는 intro로 받은 가정에서 succ를 한 겹 벗기면 k = succ k가 되는데, 귀납 가정 ih가 바로 그것을 막아 주는 화살표입니다."
         "induction a, apply zero_ne_succ, intro, apply succ_inj at h, apply ih at h, exact h"
  unlocks: ["cancel", "and"]
  theorem ne_succ_self (a : MyNat) : a ≠ succ a := by
    induction a
    apply zero_ne_succ
    intro
    apply succ_inj at h
    apply ih at h
    exact h

Stage "implication.c1" "도전: 다음 수도 같다" challenge par: 3 difficulty: 1
  teaches: "succ_inj의 반대 방향은 카드가 없어도 된다: 받은 가정으로 바꿔 쓰면 양변이 같아진다"
  hints: "succ를 벗기는 카드는 있는데 씌우는 카드는 없습니다. 그래도 됩니다. 받은 가정이 a를 b로 바꿔 줍니다."
         "intro로 a = b를 가정 h로 받고, rw에 h를 끼워서 목표의 a를 b로 바꿔 주세요. 양변이 succ b로 같아지면 rfl로 닫으면 됩니다."
         "intro, rw [h], rfl"
  no_card
  theorem succ_congr (a b : MyNat) : a = b → succ a = succ b := by
    intro
    rw [h]
    rfl

Stage "implication.c2" "도전: 1은 2가 아니다" challenge par: 2 difficulty: 1
  teaches: "≠ 카드는 목표에 바로 댈 수 있다. 먼저 카드가 알아보는 모양으로 펼친다"
  hints: "2를 한 겹만 펼쳐 보세요. 보스에서 증명한 카드에 바로 그 내용이 적혀 있습니다."
         "목표의 2를 succ 1로 펼치면 1 ≠ succ 1이 됩니다. 보스의 카드 ne_succ_self가 \"어떤 수도 자기 다음 수와 다르다\"는 뜻이므로, apply로 목표에 대면 끝납니다."
         "rw [two_eq_succ_one], apply ne_succ_self"
  no_card
  theorem one_ne_two : (1 : MyNat) ≠ 2 := by
    rw [two_eq_succ_one]
    apply ne_succ_self

Stage "implication.c3" "도전: 화살표 뒤집기" challenge par: 4 difficulty: 2
  teaches: "대우: 도착지가 거짓이면 출발지도 거짓이다"
  hints: "≠는 \"같다고 치면 모순이다\"는 화살표입니다. a = b를 가정으로 받고, 그 가정을 길 따라 끝까지 보내 보세요."
         "intro로 a = b를 가정 h로 받으면 목표는 False가 됩니다. apply에 h1을 끼워서 h에 대면 h가 c = d가 되고, h2를 대면 False가 됩니다."
         "intro, apply h1 at h, apply h2 at h, exact h"
  no_card
  theorem contrapositive (a b c d : MyNat) (h1 : a = b → c = d) (h2 : c ≠ d) : a ≠ b := by
    intro
    apply h1 at h
    apply h2 at h
    exact h

Stage "implication.c4" "도전: 두 겹 방정식" challenge par: 8 difficulty: 2
  teaches: "x + 2 = 3은 두 번 벗겨야 풀린다: 펼치고 벗기기를 되풀이한다"
  hints: "'방정식 풀기'를 두 번 하는 판입니다. 한 번에 한 겹씩만 벗길 수 있습니다."
         "가정 h에서 2를 succ 1로 펼치고 add_succ로 succ를 밖으로 꺼낸 다음, 3을 succ 2로 펼쳐서 succ_inj로 한 겹 벗기면 x + 1 = 2가 됩니다. 여기서부터는 '방정식 풀기'와 같습니다."
         "rw [two_eq_succ_one] at h, rw [add_succ] at h, rw [three_eq_succ_two] at h, apply succ_inj at h, rw [two_eq_succ_one] at h, rw [add_one] at h, apply succ_inj at h, exact h"
  no_card
  theorem solve_equation_two (x : MyNat) (h : x + 2 = 3) : x = 1 := by
    rw [two_eq_succ_one] at h
    rw [add_succ] at h
    rw [three_eq_succ_two] at h
    apply succ_inj at h
    rw [two_eq_succ_one] at h
    rw [add_one] at h
    apply succ_inj at h
    exact h

Stage "implication.c5" "도전: 연립방정식" challenge par: 8 difficulty: 3
  teaches: "한 가정을 풀어 얻은 값을 다른 가정에 넣는다"
  hints: "x를 바로 구할 수는 없습니다. y만 나오는 가정 h2부터 풀어 보세요."
         "h2에서 2를 succ 1로 펼치고 add_one을 쓴 다음 succ_inj로 벗기면 y = 1이 됩니다. rw에 h2를 끼우고 대상을 h1로 바꿔서 y를 1로 바꾸면 x + 1 = 1이 됩니다. add_one을 쓰고 1을 succ 0으로 펼친 다음 한 겹 벗기면 답이 나옵니다."
         "rw [two_eq_succ_one] at h2, rw [add_one] at h2, apply succ_inj at h2, rw [h2] at h1, rw [add_one] at h1, rw [one_eq_succ_zero] at h1, apply succ_inj at h1, exact h1"
  no_card
  theorem solve_system (x y : MyNat) (h1 : x + 1 = y) (h2 : y + 1 = 2) : x = 0 := by
    rw [two_eq_succ_one] at h2
    rw [add_one] at h2
    apply succ_inj at h2
    rw [h2] at h1
    rw [add_one] at h1
    rw [one_eq_succ_zero] at h1
    apply succ_inj at h1
    exact h1

end MyNat

namespace Garden

def World.implication : WorldData where
  id := "implication"
  name := "함의 숲"
  requires := List.cons "add.9" List.nil
  stages := List.cons Stage.«implication.1» <| List.cons Stage.«implication.2» <|
    List.cons Stage.«implication.chain» <| List.cons Stage.«implication.3» <|
    List.cons Stage.«implication.take_polish» <|
    List.cons Stage.«implication.4» <| List.cons Stage.«implication.sub_one» <|
    List.cons Stage.«implication.5» <| List.cons Stage.«implication.6» <|
    List.cons Stage.«implication.7» <| List.cons Stage.«implication.join» <|
    List.cons Stage.«implication.8» <| List.cons Stage.«implication.9» <|
    List.cons Stage.«implication.c1» <| List.cons Stage.«implication.c2» <|
    List.cons Stage.«implication.c3» <| List.cons Stage.«implication.c4» <|
    List.cons Stage.«implication.c5» List.nil

end Garden
