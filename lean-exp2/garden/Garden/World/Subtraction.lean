module

prelude
public import Garden.World.Addition
import Garden.StageCmd

/-!
# 뺄셈 (본줄기 12스테이지, 도전 3)

덧셈 보스가 연다. 곱셈, 함의 숲과 나란한 셋째 가지다. 이 게임의 수는 0 아래로 내려가지 않아서,
뺄 것이 모자라면 0 에서 멈춘다(`2 - 3 = 0`). 규칙 카드 넉 장(`succ_sub_one`, `sub_succ`, `sub_zero`,
`zero_sub_one`)에서 출발해 "더한 것을 빼면 돌아온다"(6번)까지 올라간다. 8번은 그 거울이다: 뺀 것을 더하면
돌아오지 않을 수 있다. 언제 돌아오는지는 `≤` 가 있어야 말할 수 있어서 다음 월드("뺄셈과 순서")의 일이다.

새 조작은 없다. `rw`, `nth_rw`, `induction`, `rfl` 만 쓰고 카드는 씨앗과 덧셈 월드의 것뿐이다.
월드 목록에서 덧셈 바로 뒤에 두어, 이 월드의 판에는 뒤 월드의 택틱 단추와 카드가 따라오지 않는다.

리듬은 숫자 2 → 귀납 2 → 연습 1 → 귀납 1 → 연습 2 → 귀납 1 → 연습 1 → 귀납 1 → 보스.
번 카드만 고르면 끝나는 판(7, 10번, 보스, 도전 2, 3)은 「정돈」을 잠근다.
-/

public section

namespace MyNat

Stage "sub.1" "하나 빼기" theorem par: 3
  teaches: "뺄셈의 첫 규칙: 다음 수에서 하나 빼면 제자리"
  cards: [succ_sub_one]
  hints: "뺄셈도 규칙 카드로 계산합니다. 새로 받은 succ_sub_one은 succ a - 1 모양에만 맞습니다. 3을 그 모양으로 바꿔 보세요."
         "three_eq_succ_two로 3을 succ 2로 펼치면 succ 2 - 1이 됩니다. 거기에 succ_sub_one을 써 주세요."
         "rw [three_eq_succ_two], rw [succ_sub_one], rfl"
  no_card
  theorem three_sub_one : (3 : MyNat) - 1 = 2 := by
    rw [three_eq_succ_two]
    rw [succ_sub_one]
    rfl

Stage "sub.2" "둘 빼기" theorem par: 7
  teaches: "다음 수를 빼는 것은 빼고 나서 하나 더 빼는 것"
  cards: [sub_succ]
  hints: "둘을 한 번에 뺄 수는 없습니다. 대신 새로 받은 sub_succ가 '다음 수 빼기'를 '빼고, 하나 더 빼기'로 풀어 줍니다."
         "2를 succ 1로 펼치고 sub_succ를 쓰면 3 - 1 - 1이 됩니다. 그 뒤는 앞 판처럼 숫자를 펼쳐서 succ_sub_one을 두 번 쓰면 됩니다."
         "rw [two_eq_succ_one], rw [sub_succ], rw [three_eq_succ_two], rw [succ_sub_one], rw [two_eq_succ_one], rw [succ_sub_one], rfl"
  no_card
  theorem three_sub_two : (3 : MyNat) - 2 = 1 := by
    rw [two_eq_succ_one]
    rw [sub_succ]
    rw [three_eq_succ_two]
    rw [succ_sub_one]
    rw [two_eq_succ_one]
    rw [succ_sub_one]
    rfl

Stage "sub.3" "바닥" theorem par: 7
  teaches: "0에서는 더 내려가지 않는다. 뺄셈의 첫 귀납"
  cards: [sub_zero, zero_sub_one]
  hints: "0에서는 무엇을 빼도 0입니다. 이 게임의 수에는 0보다 작은 수가 없습니다. 빼는 수 a가 무엇이든 정말 그런지 차례로 확인해 봅니다."
         "a에 귀납법을 써 보세요. 0일 때는 sub_zero를 쓰고, 다음 수일 때는 sub_succ로 풀고 ih를 쓴 다음 zero_sub_one으로 끝내면 됩니다."
         "induction a, rw [sub_zero], rfl, rw [sub_succ], rw [ih], rw [zero_sub_one], rfl"
  theorem zero_sub (a : MyNat) : 0 - a = 0 := by
    induction a
    rw [sub_zero]
    rfl
    rw [sub_succ]
    rw [ih]
    rw [zero_sub_one]
    rfl

Stage "sub.4" "양쪽의 다음 수 벗기기" theorem par: 10
  teaches: "양변에서 하나씩 덜어 내도 차는 같다"
  hints: "양변이 똑같이 하나씩 커졌으므로 차는 그대로입니다. 빼는 쪽 b에 귀납법을 써 보세요."
         "0일 때는 왼쪽을 sub_succ, sub_zero, succ_sub_one으로 줄이고 오른쪽을 sub_zero로 줄입니다. 다음 수일 때는 왼쪽에 sub_succ를 쓰고 ih를 쓴 다음, 오른쪽에 sub_succ를 쓰면 됩니다."
         "induction b, rw [sub_succ], rw [sub_zero], rw [succ_sub_one], rw [sub_zero], rfl, rw [sub_succ], rw [ih], rw [sub_succ], rfl"
  theorem succ_sub_succ (a b : MyNat) : succ a - succ b = a - b := by
    induction b
    rw [sub_succ]
    rw [sub_zero]
    rw [succ_sub_one]
    rw [sub_zero]
    rfl
    rw [sub_succ]
    rw [ih]
    rw [sub_succ]
    rfl

Stage "sub.5" "자기 자신을 빼면" theorem par: 6
  teaches: "방금 받은 벗기기 카드로 귀납"
  hints: "자기 자신을 빼면 당연히 0입니다. a에 귀납법을 써 보세요. 다음 수일 때 방금 받은 카드에 맞는 모양이 나옵니다."
         "0일 때는 sub_zero를 씁니다. 다음 수일 때는 succ_sub_succ로 양변의 succ를 벗기고 ih를 쓰면 됩니다."
         "induction a, rw [sub_zero], rfl, rw [succ_sub_succ], rw [ih], rfl"
  theorem sub_self (a : MyNat) : a - a = 0 := by
    induction a
    rw [sub_zero]
    rfl
    rw [succ_sub_succ]
    rw [ih]
    rfl

Stage "sub.6" "더한 것을 빼면 돌아온다" theorem par: 8
  teaches: "뺄셈은 덧셈을 되돌린다"
  hints: "더했다가 같은 수를 빼면 처음으로 돌아옵니다. 더하고 빼는 수 b에 귀납법을 써 보세요."
         "0일 때는 add_zero와 sub_zero를 씁니다. 다음 수일 때는 add_succ로 succ를 밖으로 꺼내면 succ_sub_succ에 맞는 모양이 됩니다. succ를 벗긴 다음 ih를 쓰면 됩니다."
         "induction b, rw [add_zero], rw [sub_zero], rfl, rw [add_succ], rw [succ_sub_succ], rw [ih], rfl"
  theorem add_sub_cancel (a b : MyNat) : a + b - b = a := by
    induction b
    rw [add_zero]
    rw [sub_zero]
    rfl
    rw [add_succ]
    rw [succ_sub_succ]
    rw [ih]
    rfl

Stage "sub.7" "연습: 앞의 것을 빼도" practice par: 3
  teaches: "모양을 뒤집으면 방금 받은 카드가 맞는다"
  hints: "앞 판과 거의 같습니다. 빼는 수가 덧셈의 앞쪽에 있다는 것만 다릅니다."
         "add_comm으로 a + b를 b + a로 뒤집어 보세요. add_sub_cancel에 맞는 모양이 됩니다."
         "rw [add_comm], rw [add_sub_cancel], rfl"
  tidy_locked
  theorem add_sub_cancel_left (a b : MyNat) : a + b - a = b := by
    rw [add_comm]
    rw [add_sub_cancel]
    rfl

Stage "sub.8" "연습: 뺐다가 더하면" practice par: 6
  teaches: "뺀 것을 더해도 돌아오지 않을 수 있다"
  hints: "2에서 3을 빼면 모자라므로 0에서 멈춥니다. 거기에 3을 더하면 2로 돌아오지 않고 3이 됩니다. 앞의 '더한 것을 빼면'과 한번 비교해 보세요."
         "3을 전부 succ 2로 펼치고 sub_succ를 쓰면 2 - 2 - 1이 나옵니다. sub_self로 0 - 1을 만들고, zero_sub_one으로 바닥에 닿은 다음, zero_add로 정리하면 됩니다."
         "rw [three_eq_succ_two], rw [sub_succ], rw [sub_self], rw [zero_sub_one], rw [zero_add], rfl"
  no_card
  theorem two_sub_three_add_three : (2 : MyNat) - 3 + 3 = 3 := by
    rw [three_eq_succ_two]
    rw [sub_succ]
    rw [sub_self]
    rw [zero_sub_one]
    rw [zero_add]
    rfl

Stage "sub.9" "두 번 빼기는 합을 빼기" theorem par: 9
  teaches: "차례로 빼는 것과 한 번에 빼는 것은 같다"
  hints: "b를 빼고 c를 또 빼는 것은, b + c를 한 번에 빼는 것과 같습니다. 맨 뒤의 수 c에 귀납법을 써 보세요."
         "0일 때는 sub_zero와 add_zero를 씁니다. 다음 수일 때는 왼쪽에 sub_succ를 쓰고 ih를 쓴 다음, 오른쪽을 add_succ와 sub_succ로 같은 모양으로 만들면 됩니다."
         "induction c, rw [sub_zero], rw [add_zero], rfl, rw [sub_succ], rw [ih], rw [add_succ], rw [sub_succ], rfl"
  theorem sub_sub (a b c : MyNat) : a - b - c = a - (b + c) := by
    induction c
    rw [sub_zero]
    rw [add_zero]
    rfl
    rw [sub_succ]
    rw [ih]
    rw [add_succ]
    rw [sub_succ]
    rfl

Stage "sub.10" "연습: 빼는 순서 바꾸기" practice par: 4
  teaches: "합으로 모으면 덧셈 카드가 일한다"
  hints: "빼는 순서는 바꿔도 같습니다. 뺄셈에는 자리 바꾸기 카드가 없지만, 덧셈에는 있습니다."
         "sub_sub를 쓰면 양변이 다 '합을 빼기'가 됩니다(카드가 맞는 자리가 양변에 하나씩이라 두 번 씁니다). 그다음에 add_comm으로 한쪽의 순서를 바꿔 주세요."
         "rw [sub_sub] 두 번, rw [add_comm], rfl"
  tidy_locked
  theorem sub_right_comm (a b c : MyNat) : a - b - c = a - c - b := by
    rw [sub_sub]
    rw [sub_sub]
    rw [add_comm]
    rfl

Stage "sub.11" "양쪽에 같은 것을 더해도" theorem par: 9
  teaches: "양변에 같은 수를 더해도 차는 그대로"
  hints: "양변에 같은 수 c를 더했으므로 차는 변하지 않습니다. c에 귀납법을 써 보세요."
         "0일 때는 add_zero를 두 번 씁니다(두 자리의 모양이 달라서 한 번에 하나씩만 바뀝니다). 다음 수일 때는 add_succ 두 번으로 양변에 succ를 세우고, succ_sub_succ로 벗긴 다음 ih를 쓰면 됩니다."
         "induction c, rw [add_zero] 두 번, rfl, rw [add_succ] 두 번, rw [succ_sub_succ], rw [ih], rfl"
  theorem add_sub_add_right (a b c : MyNat) : a + c - (b + c) = a - b := by
    induction c
    rw [add_zero]
    rw [add_zero]
    rfl
    rw [add_succ]
    rw [add_succ]
    rw [succ_sub_succ]
    rw [ih]
    rfl

Stage "sub.12" "보스: 남는 것이 없다" boss par: 6
  teaches: "새로운 것 없음, 번 카드 다섯 장을 고르기"
  hints: "이번 보스는 귀납법 없이 풉니다. a + b에서 b + c를 빼고 a를 또 빼면 남는 것이 없습니다. 이 월드에서 번 카드를 하나씩 대 보세요."
         "b + c를 c + b로 뒤집으면 add_sub_add_right로 뒤의 b를 지울 수 있습니다. 남은 a - c - a는 빼는 순서를 바꾸면 a - a가 나옵니다. 그 뒤는 sub_self와 zero_sub로 끝내면 됩니다."
         "rw [add_comm b c], rw [add_sub_add_right], rw [sub_right_comm], rw [sub_self], rw [zero_sub], rfl"
  unlocks: ["suborder"]
  no_card
  tidy_locked
  theorem sub_boss (a b c : MyNat) : a + b - (b + c) - a = 0 := by
    rw [add_comm b c]
    rw [add_sub_add_right]
    rw [sub_right_comm]
    rw [sub_self]
    rw [zero_sub]
    rfl

Stage "sub.c1" "도전: 5 - 2 = 3" challenge par: 8 difficulty: 1
  teaches: "숫자를 끝까지 펼치면 벗기기 카드가 일한다"
  cards: [five_eq_succ_four]
  hints: "5와 2를 succ 모양으로 펼쳐 보세요. 양변의 succ를 벗길 수 있게 됩니다."
         "5를 succ (succ 3)까지, 2를 succ (succ 0)까지 펼칩니다. succ_sub_succ를 두 번 쓰면 3 - 0이 남습니다."
         "rw [five_eq_succ_four], rw [four_eq_succ_three], rw [two_eq_succ_one], rw [one_eq_succ_zero], rw [succ_sub_succ] 두 번, rw [sub_zero], rfl"
  no_card
  theorem five_sub_two : (5 : MyNat) - 2 = 3 := by
    rw [five_eq_succ_four]
    rw [four_eq_succ_three]
    rw [two_eq_succ_one]
    rw [one_eq_succ_zero]
    rw [succ_sub_succ]
    rw [succ_sub_succ]
    rw [sub_zero]
    rfl

Stage "sub.c2" "도전: 더 큰 것을 빼면" challenge par: 4 difficulty: 2
  teaches: "카드를 거꾸로 써서 합을 두 번 빼기로 가른다"
  hints: "a + b는 a보다 작을 수 없으므로, 빼면 바닥에 닿습니다. 합을 빼는 것을 하나씩 차례로 빼는 걸로 바꿔 보세요."
         "sub_sub를 거꾸로(←) 쓰면 a - a - b가 됩니다. 나머지는 sub_self와 zero_sub로 정리하면 됩니다."
         "rw [← sub_sub], rw [sub_self], rw [zero_sub], rfl"
  no_card
  tidy_locked
  theorem sub_add_eq_zero (a b : MyNat) : a - (a + b) = 0 := by
    rw [← sub_sub]
    rw [sub_self]
    rw [zero_sub]
    rfl

Stage "sub.c3" "도전: 다음 수에서 자기를 빼면" challenge par: 3 difficulty: 3
  teaches: "succ a 를 a + 1 로 되돌려 보는 발상"
  hints: "succ a - a 에 바로 맞는 카드는 없습니다. 그래도 succ a를 다른 모양으로 적으면 이미 가진 카드가 맞습니다."
         "add_one을 거꾸로(←) 쓰면 succ a가 a + 1이 됩니다. 그러면 '앞의 것을 빼도'에서 본 모양입니다."
         "rw [← add_one], rw [add_sub_cancel_left], rfl"
  no_card
  tidy_locked
  theorem succ_sub_self (a : MyNat) : succ a - a = 1 := by
    rw [← add_one]
    rw [add_sub_cancel_left]
    rfl

end MyNat

namespace Garden

def World.sub : WorldData where
  id := "sub"
  name := "뺄셈"
  requires := List.cons "add.9" List.nil
  stages := List.cons Stage.«sub.1» <| List.cons Stage.«sub.2» <| List.cons Stage.«sub.3» <|
    List.cons Stage.«sub.4» <| List.cons Stage.«sub.5» <| List.cons Stage.«sub.6» <|
    List.cons Stage.«sub.7» <| List.cons Stage.«sub.8» <| List.cons Stage.«sub.9» <|
    List.cons Stage.«sub.10» <| List.cons Stage.«sub.11» <| List.cons Stage.«sub.12» <|
    List.cons Stage.«sub.c1» <| List.cons Stage.«sub.c2» <| List.cons Stage.«sub.c3» List.nil

end Garden
