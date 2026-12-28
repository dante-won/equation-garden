module

prelude
public import Garden.World.Addition
import Garden.StageCmd

/-!
# 곱셈 월드 (본줄기 13스테이지, 도전 5)

규칙 카드 `mul_zero`, `mul_succ` 두 장에서 출발해 교환·분배·결합 법칙까지 올라간다.
곱셈은 덧셈을 되풀이하는 것이라, 덧셈 월드에서 모은 카드가 계속 쓰인다.
리듬은 규칙 1 → 귀납 2 → 연습 1 → 귀납 1 → 연습 1 → 귀납 1 → 연습 1 → 귀납 1 → 연습 3 → 보스.

1.4 에서 더한 것:
- `pow.10`, `pow.11` 은 곱셈만 다루는 판이라 거듭제곱 월드에서 옮겨 왔다. 출시한 판이라 id 는 그대로다.
  `mul_left_comm` 카드를 이제 여기서 받는다.
- `mul.vine` 은 「정돈」을 쓰라고 둔 연습 판이다. 덧셈 보스와 같은 모양이고 「정돈」 한 수에 끝난다. 일부러 잠그지 않았다.
- 도전 `mul.c1` ~ `mul.c5` 는 난이도 순서이고 카드를 주지 않는다. 「정돈」 한 수에 끝나는 둘(`mul.c1`, `mul.c3`)은 잠갔다.
-/

public section

namespace MyNat

Stage "mul.1" "1을 곱하면" theorem par: 5
  teaches: "곱셈의 규칙 mul_zero, mul_succ"
  cards: [mul_zero, mul_succ]
  hints: "곱셈의 규칙 카드 두 장을 받았습니다. 0을 곱하면 0이고, 다음 수(succ b)를 곱하면 한 번 더 더한다는 뜻입니다."
         "1을 succ 0으로 펼치면 mul_succ에 맞는 모양이 됩니다. 그 뒤에 남는 a * 0은 mul_zero로, 0 + a는 zero_add로 정리해 주세요."
         "rw [one_eq_succ_zero], rw [mul_succ], rw [mul_zero], rw [zero_add], rfl"
  theorem mul_one (a : MyNat) : a * 1 = a := by
    rw [one_eq_succ_zero]
    rw [mul_succ]
    rw [mul_zero]
    rw [zero_add]
    rfl

Stage "mul.2" "0이 앞에 와도" theorem par: 7
  teaches: "곱셈에서의 귀납법"
  hints: "mul_zero는 0이 뒤에 있을 때만 맞습니다. 덧셈 월드의 zero_add와 마찬가지로, 0이 앞에 있으면 차례로 확인해야 합니다."
         "a에 귀납법을 써 보세요. 0일 때는 mul_zero를 씁니다. 다음 수일 때는 mul_succ로 펼치고 ih를 쓴 다음, 남은 0 + 0을 add_zero로 정리하면 됩니다."
         "induction a, rw [mul_zero], rfl, rw [mul_succ], rw [ih], rw [add_zero], rfl"
  theorem zero_mul (a : MyNat) : 0 * a = 0 := by
    induction a
    rw [mul_zero]
    rfl
    rw [mul_succ]
    rw [ih]
    rw [add_zero]
    rfl

Stage "mul.3" "앞에 있는 다음 수" theorem par: 12
  teaches: "곱셈 귀납 안에서 덧셈 카드 쓰기"
  hints: "mul_succ는 뒤쪽 수에 붙은 succ만 펼쳐 줍니다. 앞쪽 succ를 펼치고 싶으면 뒤쪽 수 b에 귀납법을 써 보세요."
         "0일 때는 mul_zero 두 번과 add_zero를 씁니다. 다음 수일 때는 mul_succ를 양변에 한 번씩 쓰고 ih를 쓴 다음, add_succ로 succ를 양변 밖으로 꺼내 주세요. 그러면 더하는 순서만 다르게 남습니다."
         "induction b, rw [mul_zero] 두 번, rw [add_zero], rfl, rw [mul_succ] 두 번, rw [ih], rw [add_succ] 두 번, rw [add_right_comm], rfl"
  theorem succ_mul (a b : MyNat) : succ a * b = a * b + b := by
    induction b
    rw [mul_zero]
    rw [mul_zero]
    rw [add_zero]
    rfl
    rw [mul_succ]
    rw [mul_succ]
    rw [ih]
    rw [add_succ]
    rw [add_succ]
    rw [add_right_comm]
    rfl

Stage "mul.4" "연습: 두 배" practice par: 4
  teaches: "방금 받은 mul_one으로 귀납 없이"
  hints: "이번 판은 귀납법 없이 풀립니다. 2는 1의 다음 수입니다."
         "2를 succ 1로 펼치고 mul_succ를 쓰면 a * 1 + a가 됩니다. a * 1은 이미 증명한 카드로 정리해 주세요."
         "rw [two_eq_succ_one], rw [mul_succ], rw [mul_one], rfl"
  theorem mul_two (a : MyNat) : a * 2 = a + a := by
    rw [two_eq_succ_one]
    rw [mul_succ]
    rw [mul_one]
    rfl

Stage "mul.5" "순서 바꾸기" theorem par: 8
  teaches: "앞에서 만든 두 장(zero_mul, succ_mul)이 쓰이는 곳"
  hints: "b에 귀납법을 써 보세요. 규칙 카드는 뒤쪽 수를 다루고, 앞에서 증명한 zero_mul과 succ_mul은 앞쪽 수를 다룹니다."
         "0일 때는 mul_zero와 zero_mul을 씁니다. 다음 수일 때는 mul_succ, ih, succ_mul 순서로 쓰면 됩니다."
         "induction b, rw [mul_zero], rw [zero_mul], rfl, rw [mul_succ], rw [ih], rw [succ_mul], rfl"
  theorem mul_comm (a b : MyNat) : a * b = b * a := by
    induction b
    rw [mul_zero]
    rw [zero_mul]
    rfl
    rw [mul_succ]
    rw [ih]
    rw [succ_mul]
    rfl

Stage "mul.6" "연습: 1이 앞에 와도" practice par: 3
  teaches: "교환 법칙으로 아는 모양 만들기"
  hints: "1이 뒤에 있었다면 이미 가진 카드로 바로 끝났을 것입니다. 아쉽게도 앞에 있습니다."
         "mul_comm으로 순서를 바꿔 보세요. a * 1이 됩니다."
         "rw [mul_comm], rw [mul_one], rfl"
  theorem one_mul (a : MyNat) : 1 * a = a := by
    rw [mul_comm]
    rw [mul_one]
    rfl

Stage "mul.7" "펼치기" theorem par: 11
  teaches: "분배 법칙: 곱셈을 덧셈 위로 펼치기"
  hints: "변수가 셋입니다. add_succ와 mul_succ가 바로 맞는 자리는 맨 뒤에 있는 수입니다."
         "c에 귀납법을 써 보세요. 0일 때는 add_zero, mul_zero, add_zero 순서로 씁니다. 다음 수일 때는 add_succ로 succ를 꺼내고, mul_succ를 양변에 한 번씩 쓴 다음 ih를 씁니다. 마지막에는 괄호만 다르게 남을 것입니다."
         "induction c, rw [add_zero], rw [mul_zero], rw [add_zero], rfl, rw [add_succ], rw [mul_succ] 두 번, rw [ih], rw [add_assoc], rfl"
  theorem mul_add (a b c : MyNat) : a * (b + c) = a * b + a * c := by
    induction c
    rw [add_zero]
    rw [mul_zero]
    rw [add_zero]
    rfl
    rw [add_succ]
    rw [mul_succ]
    rw [mul_succ]
    rw [ih]
    rw [add_assoc]
    rfl

Stage "mul.8" "연습: 반대쪽 펼치기" practice par: 5
  teaches: "인자를 지정한 mul_comm으로 한 곳씩 바꾸기"
  hints: "이번에는 괄호가 앞에 있습니다. 괄호가 뒤에 있었다면 방금 받은 mul_add를 쓸 수 있었을 것입니다."
         "mul_comm으로 괄호를 뒤로 보내고 mul_add로 펼쳐 주세요. 그러면 c * a + c * b가 됩니다. mul_comm에 c와 a, c와 b를 지정해서 하나씩 되돌리면 됩니다."
         "rw [mul_comm], rw [mul_add], rw [mul_comm c a], rw [mul_comm c b], rfl"
  theorem add_mul (a b c : MyNat) : (a + b) * c = a * c + b * c := by
    rw [mul_comm]
    rw [mul_add]
    rw [mul_comm c a]
    rw [mul_comm c b]
    rfl

Stage "mul.9" "괄호 옮기기" theorem par: 10
  teaches: "귀납 안에서 분배 법칙 쓰기"
  hints: "덧셈의 add_assoc 때와 똑같이, 맨 뒤의 수 c에 귀납법을 써 보세요."
         "0일 때는 mul_zero를 세 번 씁니다. 다음 수일 때는 mul_succ를 양변에 한 번씩 쓰고, 오른쪽을 mul_add로 펼친 다음 ih를 쓰면 됩니다."
         "induction c, rw [mul_zero] 세 번, rfl, rw [mul_succ] 두 번, rw [mul_add], rw [ih], rfl"
  theorem mul_assoc (a b c : MyNat) : a * b * c = a * (b * c) := by
    induction c
    rw [mul_zero]
    rw [mul_zero]
    rw [mul_zero]
    rfl
    rw [mul_succ]
    rw [mul_succ]
    rw [mul_add]
    rw [ih]
    rfl

Stage "pow.10" "연습: 곱셈에서도 앞의 둘 바꾸기" practice par: 4
  teaches: "덧셈에서 했던 세 걸음이 곱셈에서도 그대로 통한다."
  hints: "덧셈 월드의 '앞의 둘 바꾸기'와 같은 걸음입니다. 괄호를 앞으로 옮기면 a와 b가 나란히 섭니다."
         "mul_assoc를 거꾸로 써서 a * b * c로 만들고, mul_comm에 a와 b를 지정해서 앞의 둘을 바꿔 주세요. 그 뒤에 mul_assoc로 괄호를 되돌리면 됩니다."
         "rw [← mul_assoc], rw [mul_comm a b], rw [mul_assoc], rfl"
  theorem mul_left_comm (a b c : MyNat) : a * (b * c) = b * (a * c) := by
    rw [← mul_assoc]
    rw [mul_comm a b]
    rw [mul_assoc]
    rfl

Stage "pow.11" "연습: 가운데 둘 바꾸기" practice par: 4
  teaches: "괄호를 뒤로 몰면 가운데 둘이 앞의 둘이 된다."
  hints: "괄호를 뒤로 옮겨 보세요. 방금 받은 카드에 맞는 모양이 보일 것입니다."
         "mul_assoc로 a * (b * (c * d))를 만들면 안쪽이 mul_left_comm의 모양입니다. b, c, d를 지정해서 b와 c를 바꾸고, mul_assoc를 거꾸로 써서 괄호를 되돌려 주세요."
         "rw [mul_assoc], rw [mul_left_comm b c d], rw [← mul_assoc], rfl"
  no_card
  theorem mul_mul_mul_comm (a b c d : MyNat) : a * b * (c * d) = a * c * (b * d) := by
    rw [mul_assoc]
    rw [mul_left_comm b c d]
    rw [← mul_assoc]
    rfl

Stage "mul.vine" "연습: 곱셈에도 덩굴이" practice par: 6
  teaches: "자리 바꾸기는 「정돈」에 맡긴다: mul_comm, mul_assoc, mul_left_comm 세 장"
  hints: "덧셈 보스였던 뒤엉킨 덩굴과 같은 모양입니다. 그때는 손으로 풀었지만 이젠 「정돈」이 있습니다."
         "인벤토리 탭의 「정돈」에 mul_comm, mul_assoc, mul_left_comm 세 장을 끼우고 「정돈」을 한 번 쓰면, 양변이 같은 순서로 정리돼서 끝납니다. 손으로 풀고 싶으면 mul_comm으로 통째로 뒤집고 mul_assoc로 괄호를 뒤로 몬 다음, a와 b를 바꾸고 d * b를 묶어서 mul_left_comm으로 앞에 꺼내 주세요."
         "「정돈」 한 수. 손으로는 rw [mul_comm], rw [mul_assoc], rw [mul_comm a b], rw [← mul_assoc d b a], rw [mul_left_comm], rfl"
  no_card
  theorem tangled_vine_mul (a b c d : MyNat) : a * b * (c * d) = d * b * (c * a) := by
    rw [mul_comm]
    rw [mul_assoc]
    rw [mul_comm a b]
    rw [← mul_assoc d b a]
    rw [mul_left_comm]
    rfl

Stage "mul.10" "보스: 네 조각 밭" boss par: 5
  teaches: "새로운 것 없음, 분배 법칙 두 장을 함께"
  hints: "가로가 a + b, 세로가 c + d인 밭을 네 조각으로 나누는 식입니다. 괄호를 하나씩 펼쳐 보세요."
         "add_mul로 앞 괄호를 펼치면 a * (c + d) + b * (c + d)가 됩니다. mul_add를 두 번 쓰고, 마지막에 남는 괄호는 add_assoc를 거꾸로 써서 풀어 주세요."
         "rw [add_mul], rw [mul_add], rw [mul_add], rw [← add_assoc], rfl"
  unlocks: ["pow", "integer"]
  no_card
  tidy_locked
  theorem four_plots (a b c d : MyNat) : (a + b) * (c + d) = a * c + a * d + b * c + b * d := by
    rw [add_mul]
    rw [mul_add]
    rw [mul_add]
    rw [← add_assoc]
    rfl

Stage "mul.c1" "도전: 세 배" challenge par: 4 difficulty: 1
  teaches: "3은 2의 다음 수라서, 두 배에 한 번 더 더하면 된다"
  hints: "3을 한 겹만 펼쳐 보세요. 곱셈의 규칙 카드에 맞는 모양이 됩니다."
         "3을 succ 2로 펼치고 mul_succ를 쓰면 a * 2 + a가 남습니다. a * 2는 '두 배'에서 받은 mul_two로 펼쳐 주세요."
         "rw [three_eq_succ_two], rw [mul_succ], rw [mul_two], rfl"
  no_card
  tidy_locked
  theorem mul_three (a : MyNat) : a * 3 = a + a + a := by
    rw [three_eq_succ_two]
    rw [mul_succ]
    rw [mul_two]
    rfl

Stage "mul.c2" "도전: 2 × 2 = 4" challenge par: 7 difficulty: 1
  teaches: "곱셈을 덧셈으로 바꾸면 덧셈 월드에서 한 계산이 된다"
  hints: "2를 곱한다는 것은 같은 수를 두 번 더한다는 뜻입니다. 그 뒤는 덧셈 월드의 '자리 골라 바꾸기'에서 해 본 계산입니다."
         "mul_two로 2 + 2를 만들어 주세요. 뒤쪽 2만 succ 1로 펼치고(nth_rw 2), add_succ와 add_one으로 succ (succ 2)를 만든 다음, 오른쪽의 4를 두 번 펼치면 됩니다."
         "rw [mul_two], nth_rw 2 [two_eq_succ_one], rw [add_succ], rw [add_one], rw [four_eq_succ_three], rw [three_eq_succ_two], rfl"
  no_card
  theorem two_mul_two_eq_four : (2 : MyNat) * 2 = 4 := by
    rw [mul_two]
    nth_rw 2 [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rw [four_eq_succ_three]
    rw [three_eq_succ_two]
    rfl

Stage "mul.c3" "도전: 같은 것 둘" challenge par: 4 difficulty: 2
  teaches: "카드를 거꾸로 쓰기: 같은 것 둘을 더한 것은 2를 곱한 것으로 접는다"
  hints: "a + a는 mul_two의 오른쪽 모양입니다. 방향 토글(←)을 켜면 다시 접을 수 있습니다."
         "mul_two를 거꾸로 써서 a + a를 a * 2로 접어 주세요. mul_comm에 a와 2를 지정해서 2 * a로 바꾸고, mul_assoc로 괄호를 뒤로 옮기면 끝입니다."
         "rw [← mul_two], rw [mul_comm a 2], rw [mul_assoc], rfl"
  no_card
  tidy_locked
  theorem double_mul (a b : MyNat) : (a + a) * b = 2 * (a * b) := by
    rw [← mul_two]
    rw [mul_comm a 2]
    rw [mul_assoc]
    rfl

Stage "mul.c4" "도전: 한 줄씩 넓힌 밭" challenge par: 6 difficulty: 2
  teaches: "네 조각 밭에서 한 변이 1이면 조각이 저절로 줄어든다"
  hints: "곱셈 보스의 네 조각 밭과 같은 식입니다. 다만 1을 곱한 조각은 더 줄일 수 있습니다."
         "add_mul로 앞 괄호를, mul_add로 뒤 괄호를 펼쳐 주세요. a * 1은 mul_one으로, 1 * (b + 1)은 one_mul로 줄이고, 마지막에 남는 괄호는 add_assoc를 거꾸로 써서 풀면 됩니다."
         "rw [add_mul], rw [mul_add], rw [mul_one], rw [one_mul], rw [← add_assoc], rfl"
  no_card
  theorem succ_mul_succ (a b : MyNat) : (a + 1) * (b + 1) = a * b + a + b + 1 := by
    rw [add_mul]
    rw [mul_add]
    rw [mul_one]
    rw [one_mul]
    rw [← add_assoc]
    rfl

Stage "mul.c5" "도전: 한 칸 큰 정사각형" challenge par: 8 difficulty: 3
  teaches: "양변을 가운데에서 만나게 한다: 오른쪽의 2 * a도 1 * a + a로 펼친다"
  hints: "왼쪽만 펼쳐서 오른쪽 모양을 만들려면 길이 멉니다. 오른쪽의 2 * a도 펼쳐서 가운데에서 만나게 해 보세요."
         "왼쪽은 mul_add, mul_one, add_mul로 a * a + 1 * a + (a + 1)까지 펼칩니다. 여기서 1 * a는 지우지 말고 그대로 두세요. 오른쪽은 2를 succ 1로 펼치고 succ_mul을 쓰면 2 * a가 1 * a + a가 됩니다. 이제 add_assoc를 거꾸로 두 번 써서 양변의 괄호를 다 풀면 같은 모양이 됩니다."
         "rw [mul_add], rw [mul_one], rw [add_mul], rw [two_eq_succ_one], rw [succ_mul], rw [← add_assoc] 두 번, rfl"
  no_card
  theorem succ_sq (a : MyNat) : (a + 1) * (a + 1) = a * a + 2 * a + 1 := by
    rw [mul_add]
    rw [mul_one]
    rw [add_mul]
    rw [two_eq_succ_one]
    rw [succ_mul]
    rw [← add_assoc]
    rw [← add_assoc]
    rfl

end MyNat

namespace Garden

def World.mul : WorldData where
  id := "mul"
  name := "곱셈"
  requires := List.cons "add.9" List.nil
  stages := List.cons Stage.«mul.1» <| List.cons Stage.«mul.2» <| List.cons Stage.«mul.3» <|
    List.cons Stage.«mul.4» <| List.cons Stage.«mul.5» <| List.cons Stage.«mul.6» <|
    List.cons Stage.«mul.7» <| List.cons Stage.«mul.8» <| List.cons Stage.«mul.9» <|
    List.cons Stage.«pow.10» <| List.cons Stage.«pow.11» <| List.cons Stage.«mul.vine» <|
    List.cons Stage.«mul.10» <| List.cons Stage.«mul.c1» <| List.cons Stage.«mul.c2» <|
    List.cons Stage.«mul.c3» <| List.cons Stage.«mul.c4» <| List.cons Stage.«mul.c5» List.nil

end Garden
