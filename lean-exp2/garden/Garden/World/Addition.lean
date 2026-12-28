module

prelude
public import Garden.World.Seed
import Garden.StageCmd

/-!
# 덧셈 월드 (본줄기 11스테이지, 도전 5)

규칙 카드 `add_zero`, `add_succ` 두 장에서 출발해 교환·결합 법칙까지 올라간다.
리듬은 귀납 2 → 연습 3(4번에서 자리 고르기 nth_rw, 5번에서는 거꾸로 모두 펼치기) → 귀납 2 → 연습 2 → 보스.
`add.three_add_one` 과 도전 `add.c2` ~ `add.c5` 는 1.4 에서 더했다. 새 판은 카드를 주지 않는다(뒤 판의 손패가 그대로다).
`add.tidy` 는 보스 바로 뒤에 둔 「정돈」 연습 판이다(1.5 뒤의 작은 업데이트). 보스와 같은 식을 「정돈」 한 수로 끝내게 하고, 앱이 걸음마다 짚어 준다(`ui/proof/Coach.kt`).
도전 판은 난이도 순서다. 자리 바꾸기만 하는 판은 「정돈」 한 수에 끝나므로 잠근다.
-/

public section

namespace MyNat

Stage "add.1" "0이 앞에 와도" theorem par: 6
  teaches: "귀납법 (induction)"
  tactics: ["induction"]
  hints: "add_zero는 0이 뒤에 있을 때만 쓸 수 있습니다. 0이 앞에 있을 때는 n이 무엇이든 다 되는지 차례로 확인해야 합니다. 그것이 귀납법입니다."
         "induction 카드를 고르고 n을 탭해 보세요. 0일 때는 add_zero, 다음 수일 때는 add_succ를 쓰고 나서 가정 ih를 쓰면 됩니다. 양변이 같아질 때마다 rfl로 닫아 주세요."
         "induction n, rw [add_zero], rfl, rw [add_succ], rw [ih], rfl"
  theorem zero_add (n : MyNat) : 0 + n = n := by
    induction n
    rw [add_zero]
    rfl
    rw [add_succ]
    rw [ih]
    rfl

Stage "add.2" "앞에 있는 다음 수" theorem par: 8
  teaches: "귀납 가정 쓰기"
  hints: "add_succ는 뒤쪽 수에 붙은 succ만 꺼내 줍니다. 앞쪽 succ를 꺼내고 싶으면 뒤쪽 수 b에 귀납법을 써 보세요."
         "0일 때는 add_zero를 양변에 한 번씩 씁니다. 다음 수일 때는 add_succ를 양변에 한 번씩 쓰고 ih로 맞추면 됩니다."
         "induction b, rw [add_zero] 두 번, rfl, rw [add_succ] 두 번, rw [ih], rfl"
  theorem succ_add (a b : MyNat) : succ a + b = succ (a + b) := by
    induction b
    rw [add_zero]
    rw [add_zero]
    rfl
    rw [add_succ]
    rw [add_succ]
    rw [ih]
    rfl

Stage "add.3" "연습: 1이 앞에 와도" practice par: 4
  teaches: "방금 받은 두 장으로 귀납 없이"
  hints: "이번 판은 귀납법 없이도 풀립니다. 방금 받은 succ_add와 zero_add를 떠올려 보세요."
         "1을 succ 0으로 펼치면 succ_add에 꼭 맞는 모양이 됩니다."
         "rw [one_eq_succ_zero], rw [succ_add], rw [zero_add], rfl"
  theorem one_add (a : MyNat) : 1 + a = succ a := by
    rw [one_eq_succ_zero]
    rw [succ_add]
    rw [zero_add]
    rfl

Stage "add.4" "자리 골라 바꾸기" practice par: 6
  teaches: "nth_rw: 여러 자리 중 한 곳만 바꿔 쓰기"
  tactics: ["nth_rw"]
  cards: [three_eq_succ_two, four_eq_succ_three]
  hints: "2가 두 개 있습니다. rw로 two_eq_succ_one을 쓰면 두 2가 한 번에 펼쳐져서, 나중에 하나를 다시 접어야 합니다. 하나만 펼치는 방법이 있습니다."
         "rw 카드에 two_eq_succ_one을 넣으면 맞는 자리 두 곳이 빛납니다. 뒤쪽 2를 탭해서 그곳만 펼쳐 주세요(nth_rw 2). 그다음에는 add_succ, add_one으로 왼쪽을 정리하고, 오른쪽의 4를 두 번 펼치면 됩니다."
         "nth_rw 2 [two_eq_succ_one], rw [add_succ], rw [add_one], rw [four_eq_succ_three], rw [three_eq_succ_two], rfl"
  no_card
  theorem two_add_two_eq_four : (2 : MyNat) + 2 = 4 := by
    nth_rw 2 [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rw [four_eq_succ_three]
    rw [three_eq_succ_two]
    rfl

Stage "add.three_add_one" "연습: 3 + 1 = 2 + 2" practice par: 5
  teaches: "끝까지 계산하지 않기: 양변이 같은 모양이 되면 끝난다"
  hints: "앞 판에서는 2 하나만 골라서 펼쳤습니다. 이번에는 모두 펼쳐도 됩니다. 4까지 계산할 필요도 없습니다. 양변이 같은 모양만 되면 rfl로 닫을 수 있습니다."
         "3을 succ 2로 펼친 다음, two_eq_succ_one으로 2를 전부 succ 1로 펼쳐 주세요. 오른쪽은 add_succ로, 왼쪽은 succ_add로 succ를 밖으로 꺼내면 양변이 같아집니다."
         "rw [three_eq_succ_two], rw [two_eq_succ_one], rw [add_succ], rw [succ_add], rfl"
  no_card
  theorem three_add_one_eq_two_add_two : (3 : MyNat) + 1 = 2 + 2 := by
    rw [three_eq_succ_two]
    rw [two_eq_succ_one]
    rw [add_succ]
    rw [succ_add]
    rfl

Stage "add.5" "순서 바꾸기" theorem par: 8
  teaches: "여러 카드를 섞은 귀납"
  hints: "b에 귀납법을 써 보세요. 지금까지 모은 카드 네 장이 전부 필요합니다."
         "0일 때는 add_zero와 zero_add를 씁니다. 다음 수일 때는 add_succ, ih, succ_add 순서로 쓰면 됩니다."
         "induction b, rw [add_zero], rw [zero_add], rfl, rw [add_succ], rw [ih], rw [succ_add], rfl"
  theorem add_comm (a b : MyNat) : a + b = b + a := by
    induction b
    rw [add_zero]
    rw [zero_add]
    rfl
    rw [add_succ]
    rw [ih]
    rw [succ_add]
    rfl

Stage "add.6" "괄호 옮기기" theorem par: 9
  teaches: "어느 변수로 귀납할지 고르기"
  hints: "변수가 셋입니다. 귀납할 변수를 골라야 합니다. add_zero와 add_succ가 바로 맞는 자리는 맨 뒤에 있는 수입니다."
         "c에 귀납법을 써 보세요. 다음 수일 때는 add_succ로 succ를 세 번 밖으로 꺼낸 다음 ih를 쓰면 됩니다."
         "induction c, rw [add_zero] 두 번, rfl, rw [add_succ] 세 번, rw [ih], rfl"
  theorem add_assoc (a b c : MyNat) : a + b + c = a + (b + c) := by
    induction c
    rw [add_zero]
    rw [add_zero]
    rfl
    rw [add_succ]
    rw [add_succ]
    rw [add_succ]
    rw [ih]
    rfl

Stage "add.7" "연습: 뒤의 둘 바꾸기" practice par: 4
  teaches: "카드에 인자 지정 (add_comm b c)"
  hints: "b와 c를 바꾸고 싶은데, 지금은 둘이 같은 괄호 안에 있지 않습니다."
         "add_assoc로 b + c를 먼저 묶어 주세요. 그다음 add_comm에 b와 c를 지정해서 그 둘만 바꾸고, 괄호를 원래대로 되돌리면 됩니다."
         "rw [add_assoc], rw [add_comm b c], rw [← add_assoc], rfl"
  theorem add_right_comm (a b c : MyNat) : a + b + c = a + c + b := by
    rw [add_assoc]
    rw [add_comm b c]
    rw [← add_assoc]
    rfl

Stage "add.8" "연습: 앞의 둘 바꾸기" practice par: 4
  teaches: "← 방향과 인자 지정 함께 쓰기"
  hints: "이번에는 a와 b를 바꿔야 하는데, 둘이 서로 다른 괄호에 들어 있습니다."
         "add_assoc를 거꾸로 써서 a + b를 묶어 주세요. add_comm a b로 둘을 바꾸고, 괄호를 원래대로 되돌리면 됩니다."
         "rw [← add_assoc], rw [add_comm a b], rw [add_assoc], rfl"
  theorem add_left_comm (a b c : MyNat) : a + (b + c) = b + (a + c) := by
    rw [← add_assoc]
    rw [add_comm a b]
    rw [add_assoc]
    rfl

Stage "add.9" "보스: 뒤엉킨 덩굴" boss par: 6
  teaches: "새로운 것 없음, 조합만"
  hints: "양변에서 b와 c는 이미 제자리에 있습니다. 자리를 바꿔야 하는 것은 a와 d뿐입니다."
         "add_right_comm으로 b를 맨 뒤로 보내면 a + (c + d)가 남습니다. 거기서 add_left_comm과 add_comm으로 a와 d를 바꿔 주세요."
         "rw [add_right_comm], rw [add_left_comm a c d], rw [add_comm a d], rw [add_left_comm c d a], rw [add_right_comm], rfl"
  tidy_slots: 3
  unlocks: ["mul", "implication", "custom", "sub"]
  no_card
  theorem tangled_vine (a b c d : MyNat) : a + b + (c + d) = d + b + (c + a) := by
    rw [add_right_comm]
    rw [add_left_comm a c d]
    rw [add_comm a d]
    rw [add_left_comm c d a]
    rw [add_right_comm]
    rfl

Stage "add.tidy" "연습: 덩굴을 한 번에" practice par: 6
  teaches: "자리 바꾸기는 「정돈」에 맡긴다: add_comm, add_assoc, add_left_comm 세 장"
  hints: "방금 손으로 6수 만에 푼 보스와 같은 식입니다. 이번에는 보스를 깨고 받은 「정돈」으로 한 수에 끝내 보세요."
         "인벤토리 탭의 「정돈」에서 '덧셈 자리 맞추기' 묶음을 누르면 add_comm, add_assoc, add_left_comm 세 장이 끼워집니다. 판으로 돌아와서 「정돈」을 한 번 쓰면 양변이 같은 순서로 줄 서서 끝납니다. 손으로 풀고 싶으면 보스 때처럼 add_right_comm으로 b를 맨 뒤로 보내고, add_left_comm과 add_comm으로 a와 d를 바꿔 주세요."
         "「정돈」 한 수. 손으로는 rw [add_right_comm], rw [add_left_comm a c d], rw [add_comm a d], rw [add_left_comm c d a], rw [add_right_comm], rfl"
  no_card
  theorem tangled_vine_tidy (a b c d : MyNat) : a + b + (c + d) = d + b + (c + a) := by
    rw [add_right_comm]
    rw [add_left_comm a c d]
    rw [add_comm a d]
    rw [add_left_comm c d a]
    rw [add_right_comm]
    rfl

Stage "add.c1" "도전: 2 + 3 = 5" challenge par: 6 difficulty: 1
  teaches: "가장 짧은 길 찾기: 앞쪽 수를 펼치고 숫자를 거꾸로 접기"
  cards: [five_eq_succ_four]
  hints: "뒤쪽 3을 펼치는 길은 깁니다. 앞쪽 2를 펼치세요. 앞에 있는 succ를 꺼내는 카드는 이 월드에서 직접 증명했습니다."
         "2를 succ 1로 펼치고 succ_add로 succ를 밖으로 꺼내면 1 + 3이 남습니다. one_add로 succ 3으로 바꾼 다음, 방향 토글(←)을 켠 four_eq_succ_three로 succ 3을 4로 접어 주세요. 마지막으로 오른쪽의 5를 펼치면 됩니다."
         "rw [two_eq_succ_one], rw [succ_add], rw [one_add], rw [← four_eq_succ_three], rw [five_eq_succ_four], rfl"
  no_card
  theorem two_add_three_eq_five : (2 : MyNat) + 3 = 5 := by
    rw [two_eq_succ_one]
    rw [succ_add]
    rw [one_add]
    rw [← four_eq_succ_three]
    rw [five_eq_succ_four]
    rfl

Stage "add.c2" "도전: 2를 더하면" challenge par: 4 difficulty: 1
  teaches: "2는 1의 다음 수라서, 1을 더하는 일을 두 번 하면 된다"
  hints: "2를 한 겹만 펼쳐 보세요. 규칙 카드에 맞는 모양이 나옵니다."
         "2를 succ 1로 펼치고 add_succ로 succ를 밖으로 꺼내면 succ (a + 1)이 남습니다. 안쪽의 a + 1은 add_one으로 succ a로 바꾸면 됩니다."
         "rw [two_eq_succ_one], rw [add_succ], rw [add_one], rfl"
  no_card
  tidy_locked
  theorem add_two (a : MyNat) : a + 2 = succ (succ a) := by
    rw [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rfl

Stage "add.c3" "도전: 거꾸로 세우기" challenge par: 4 difficulty: 1
  teaches: "안쪽을 먼저 뒤집고 바깥을 뒤집으면 괄호만 남는다"
  hints: "한 번에 다 뒤집어 주는 카드는 없습니다. 안쪽 둘부터 뒤집어 보세요."
         "add_comm에 a와 b를 지정해서 b + a + c로 만듭니다. add_comm을 한 번 더 써서 통째로 뒤집으면 c + (b + a)가 됩니다. 이제 다른 것은 괄호뿐이므로 add_assoc를 거꾸로 써 주세요."
         "rw [add_comm a b], rw [add_comm], rw [← add_assoc], rfl"
  no_card
  tidy_locked
  theorem add_reverse_three (a b c : MyNat) : a + b + c = c + b + a := by
    rw [add_comm a b]
    rw [add_comm]
    rw [← add_assoc]
    rfl

Stage "add.c4" "도전: 가운데 둘 바꾸기" challenge par: 4 difficulty: 2
  teaches: "괄호를 뒤로 몰면 가운데 둘이 앞의 둘이 된다"
  hints: "b와 c가 서로 다른 괄호에 있습니다. 괄호를 옮겨 보세요. '앞의 둘 바꾸기' 카드에 맞는 모양이 나옵니다."
         "add_assoc로 a + (b + (c + d))를 만들면 안쪽이 add_left_comm의 모양입니다. b, c, d를 지정해서 b와 c를 바꾸고, add_assoc를 거꾸로 써서 괄호를 되돌려 주세요."
         "rw [add_assoc], rw [add_left_comm b c d], rw [← add_assoc], rfl"
  no_card
  tidy_locked
  theorem add_add_add_comm (a b c d : MyNat) : a + b + (c + d) = a + c + (b + d) := by
    rw [add_assoc]
    rw [add_left_comm b c d]
    rw [← add_assoc]
    rfl

Stage "add.c5" "도전: 넷을 거꾸로" challenge par: 6 difficulty: 3
  teaches: "안에서 바깥으로 한 겹씩 뒤집는다"
  hints: "세 수를 거꾸로 세울 때 쓴 방법을 한 겹 더 쓰면 됩니다."
         "add_comm으로 가장 안쪽의 a + b를 뒤집고, 그다음 겹 (b + a) + c를 뒤집고, 마지막에 통째로 뒤집으면 d + (c + (b + a))가 됩니다. add_assoc를 거꾸로 두 번 써서 괄호를 앞으로 옮겨 주세요."
         "rw [add_comm a b], rw [add_comm (b + a) c], rw [add_comm], rw [← add_assoc] 두 번, rfl"
  no_card
  tidy_locked
  theorem add_reverse_four (a b c d : MyNat) : a + b + c + d = d + c + b + a := by
    rw [add_comm a b]
    rw [add_comm (b + a) c]
    rw [add_comm]
    rw [← add_assoc]
    rw [← add_assoc]
    rfl

end MyNat

namespace Garden

def World.add : WorldData where
  id := "add"
  name := "덧셈"
  requires := List.cons "seed.5" List.nil
  stages := List.cons Stage.«add.1» <| List.cons Stage.«add.2» <| List.cons Stage.«add.3» <|
    List.cons Stage.«add.4» <| List.cons Stage.«add.three_add_one» <|
    List.cons Stage.«add.5» <| List.cons Stage.«add.6» <|
    List.cons Stage.«add.7» <| List.cons Stage.«add.8» <| List.cons Stage.«add.9» <|
    List.cons Stage.«add.tidy» <|
    List.cons Stage.«add.c1» <| List.cons Stage.«add.c2» <| List.cons Stage.«add.c3» <|
    List.cons Stage.«add.c4» <| List.cons Stage.«add.c5» List.nil

end Garden
