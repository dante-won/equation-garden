module

prelude
public import Garden.World.Inequality
public import Garden.World.Multiplication
import Garden.StageCmd
import Garden.Tactic

/-!
# 정수론 (본줄기 12스테이지, 도전 5)

곱셈 보스와 부등식 6번(이어 붙이기)이 함께 연다. `a ∣ b` 는 "`a` 에 어떤 수를 곱하면 `b` 가 된다"이고,
짝수는 `2 ∣ n` 으로 쓴다. 새 조작은 없다. 거듭제곱 카드는 쓰지 않는다.

묶음은 내놓기(1~3번) → 꺼내서 곱하기(4, 5번)와 보상 판(6번) → 더하기(7번)와 카드로 목표 쪼개기(8번, 선택 판)
→ 보스(9번) → 도전 다섯(설계의 도전 2가 `integer.c1`, 도전 1이 `integer.c2` 다. 카드를 주는 판을 뒤에 둬야
앞 도전 판의 손패가 그 카드에 기대지 않는다). id가 숫자가 아닌 판 가운데 `integer.textbook` 은 설계의 "선택" 판이고,
`integer.self`(2번 뒤)와 `integer.split_even`(8번 뒤)은 1.4 에서 끼운 연습 판이다. 끼운 판은 카드를 주지 않는다.

도전 판은 쉬운 것부터 놓는다: `integer.c3`(✦), `integer.c1` 과 `integer.c4`(✦✦), `integer.c5` 와 `integer.c2`(✦✦✦).
1.4 에서 더한 셋(c3, c4, c5)은 카드를 주지 않는다. 카드를 주는 `integer.c2` 는 맨 뒤에 둔다
(도전 판의 손패는 본줄기만 깬 사람의 손패와 같아야 한다. `ProgressTest` 가 본다).

가정이 둘인 카드(`dvd_add`)를 목표에 대면 목표가 두 조각으로 나뉜다. 8번에서 처음 쓰고 보스에서 다시 쓴다.

4번(`dvd_trans`)은 설계와 달리 카드를 주지 않는다. 부등식 6번의 `le_trans` 와 같은 까닭이다:
목표에 대도 가정에 대도 가운데 수가 정해지지 않아, 지금 있는 수로는 쓸 길이 없다.
-/

public section

namespace MyNat

/-- `a ∣ b`: multiplying `a` by some number gives `b`. Reducible like `≤`, so that `use`,
`obtain` and the server's `witness` see the "there is a number" inside it. -/
@[expose, reducible] def dvd (a b : MyNat) : Prop := Exists fun c => a * c = b

@[reducible] instance instDvd : Dvd MyNat := ⟨dvd⟩

Stage "integer.1" "나누어떨어진다는 것" theorem par: 2
  teaches: "a ∣ b: a에 어떤 수를 곱하면 b가 된다"
  hints: "a ∣ a * b 는 'a에 어떤 수를 곱하면 a * b가 된다'는 뜻입니다. 그러면 a에 무엇을 곱해야 a * b가 되는지 구하세요."
         "부등식에서 더하던 자리에 곱하기가 들어왔을 뿐입니다. use 카드로 b를 내놓으면 a * b = a * b 가 남습니다."
         "use b, rfl"
  theorem dvd_mul_right (a b : MyNat) : a ∣ a * b := by
    use b
    rfl

Stage "integer.2" "연습: 0은 누구의 배수일까" practice par: 3
  teaches: "0은 모든 수의 배수다"
  hints: "a에 무엇을 곱하면 0이 되는지 구하세요."
         "0을 내놓으면 a * 0 = 0 이 남습니다. 곱셈의 규칙 카드 mul_zero 가 바로 그 뜻입니다."
         "use 0, rw [mul_zero], rfl"
  theorem dvd_zero (a : MyNat) : a ∣ 0 := by
    use 0
    rw [mul_zero]
    rfl

Stage "integer.self" "연습: 자기 자신" practice par: 3
  teaches: "어떤 수든 자기 자신의 약수다: 1을 곱하면 그대로다"
  hints: "a에 무엇을 곱하면 a 그대로인지 구하세요."
         "숫자 칩 1을 내놓으면 a * 1 = a가 남습니다. 곱셈 월드의 첫 카드 mul_one이 바로 그 뜻입니다."
         "use 1, rw [mul_one], rfl"
  no_card
  theorem dvd_self (a : MyNat) : a ∣ a := by
    use 1
    rw [mul_one]
    rfl

Stage "integer.3" "연습: 두 배는 짝수" practice par: 4
  teaches: "짝수는 2에 무언가를 곱한 수다"
  hints: "2에 무엇을 곱하면 a + a가 되는지 구하세요. 곱셈 월드의 \"두 배\" 카드를 떠올려 보세요."
         "a를 내놓으면 2 * a = a + a 가 남습니다. mul_comm 으로 a * 2 로 뒤집으면 mul_two 에 맞는 모양이 됩니다."
         "use a, rw [mul_comm], rw [mul_two], rfl"
  theorem even_add_self (a : MyNat) : 2 ∣ a + a := by
    use a
    rw [mul_comm]
    rw [mul_two]
    rfl

Stage "integer.4" "약수의 약수" theorem par: 6
  teaches: "꺼낸 두 수를 곱해 내놓기"
  hints: "부등식 월드의 \"이어 붙이기\"랑 같은 걸음입니다. 이번에는 꺼낸 두 수를 곱해 주면 됩니다."
         "h1 과 h2 를 차례로 펼치면 d와 e가 나옵니다. d * e 를 내놓고 mul_assoc 를 거꾸로 써서 괄호를 앞으로 옮기면 hd 를 쓸 수 있고, 남는 식은 he 그대로입니다."
         "obtain h1, obtain h2, use d * e, rw [← mul_assoc], rw [hd], exact he"
  theorem dvd_trans (a b c : MyNat) (h1 : a ∣ b) (h2 : b ∣ c) : a ∣ c := by
    obtain h1
    obtain h2
    use d * e
    rw [← mul_assoc]
    rw [hd]
    exact he

Stage "integer.5" "짝수에 무엇을 곱해도" theorem par: 5
  teaches: "꺼낸 수에 곱해서 내놓기"
  hints: "b가 a의 배수라면, b * c는 a에 무엇을 곱한 수인지 구하세요."
         "h를 펼치면 d와 hd : a * d = b 가 나옵니다. d * c 를 내놓고 mul_assoc 를 거꾸로 쓰면 a * d * c 가 돼서 hd 를 쓸 수 있습니다."
         "obtain h, use d * c, rw [← mul_assoc], rw [hd], rfl"
  theorem dvd_mul_of_dvd_left (a b c : MyNat) (h : a ∣ b) : a ∣ b * c := by
    obtain h
    use d * c
    rw [← mul_assoc]
    rw [hd]
    rfl

Stage "integer.6" "연습: 반대쪽에 있어도" practice par: 3
  teaches: "카드를 목표에 대면 목표가 카드의 가정으로 바뀐다"
  hints: "c가 앞에 있었다면 방금 받은 카드가 맞았을 것입니다."
         "mul_comm 으로 b * c 를 c * b 로 뒤집어 주세요. 그러면 방금 받은 dvd_mul_of_dvd_left 의 결론과 같은 모양이라, apply 로 목표에 대면 목표가 a ∣ c 로 바뀝니다. 그것은 가정 h 입니다."
         "rw [mul_comm], apply dvd_mul_of_dvd_left, exact h"
  theorem dvd_mul_of_dvd_right (a b c : MyNat) (h : a ∣ c) : a ∣ b * c := by
    rw [mul_comm]
    apply dvd_mul_of_dvd_left
    exact h

Stage "integer.7" "짝수 더하기 짝수" theorem par: 7
  teaches: "꺼낸 두 수를 더해 내놓고 분배 법칙으로 확인하기"
  hints: "b와 c가 각각 a의 몇 배인지 꺼내 보세요. 그러면 합은 a의 몇 배인지 구하세요."
         "h1 과 h2 를 펼치면 d와 e가 나옵니다. d + e 를 내놓으면 a * (d + e) = b + c 가 남고, mul_add 로 펼치면 a * d + a * e 가 돼서 hd 와 he 를 차례로 쓸 수 있습니다."
         "obtain h1, obtain h2, use d + e, rw [mul_add], rw [hd], rw [he], rfl"
  theorem dvd_add (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ c) : a ∣ b + c := by
    obtain h1
    obtain h2
    use d + e
    rw [mul_add]
    rw [hd]
    rw [he]
    rfl

Stage "integer.8" "연습: 쪼개서 보기" practice par: 4
  teaches: "큰 목표는 카드로 쪼갠다. 조각마다 맞는 카드가 있다"
  hints: "덧셈으로 묶인 목표입니다. 방금 받은 카드를 목표에 대면 두 조각으로 나뉩니다."
         "apply 로 dvd_add 를 목표에 대면 a ∣ a * c 와 a ∣ b * d 두 목표가 됩니다. 첫 조각은 dvd_mul_right 로 바로 끝나고, 둘째 조각은 dvd_mul_of_dvd_left 를 대면 a ∣ b 가 남아서 가정 h 로 끝납니다."
         "apply dvd_add, apply dvd_mul_right, apply dvd_mul_of_dvd_left, exact h"
  no_card
  theorem dvd_split (a b c d : MyNat) (h : a ∣ b) : a ∣ a * c + b * d := by
    apply dvd_add
    apply dvd_mul_right
    apply dvd_mul_of_dvd_left
    exact h

Stage "integer.split_even" "연습: 짝수로 쪼개기" practice par: 4
  teaches: "쪼갠 조각마다 짝수인 까닭이 다르다"
  hints: "덧셈으로 묶인 목표입니다. 쪼갠 다음에 조각마다 왜 짝수인지 살펴보세요."
         "apply로 dvd_add를 목표에 대면 2 ∣ a * b와 2 ∣ c + c 두 목표가 됩니다. 앞 조각은 dvd_mul_of_dvd_left를 대면 2 ∣ a가 남아서 가정 h로 끝나고, 뒤 조각은 '두 배는 짝수'의 카드 even_add_self로 끝납니다."
         "apply dvd_add, apply dvd_mul_of_dvd_left, exact h, apply even_add_self"
  no_card
  theorem even_split (a b c : MyNat) (h : 2 ∣ a) : 2 ∣ a * b + (c + c) := by
    apply dvd_add
    apply dvd_mul_of_dvd_left
    exact h
    apply even_add_self

Stage "integer.textbook" "연습: 교재의 그 문제" practice par: 7
  teaches: "세 조각이 각각 다른 이유로 a의 배수다"
  hints: "덧셈이 두 번 있으므로 두 번 쪼개면 됩니다."
         "dvd_add 를 두 번 대면 조각이 셋이 됩니다. b * (a * c) 는 dvd_mul_of_dvd_right 로 a ∣ a * c 가 되고 dvd_mul_right 로 끝납니다. a * a 는 dvd_mul_right 로 바로 끝납니다. d * d 는 dvd_mul_of_dvd_left 로 a ∣ d 가 되는데, 그것은 가정 h 입니다."
         "apply dvd_add, apply dvd_add, apply dvd_mul_of_dvd_right, apply dvd_mul_right, apply dvd_mul_right, apply dvd_mul_of_dvd_left, exact h"
  no_card
  theorem dvd_textbook (a b c d : MyNat) (h : a ∣ d) : a ∣ b * (a * c) + a * a + d * d := by
    apply dvd_add
    apply dvd_add
    apply dvd_mul_of_dvd_right
    apply dvd_mul_right
    apply dvd_mul_right
    apply dvd_mul_of_dvd_left
    exact h

Stage "integer.9" "보스: 이웃한 두 수의 곱" boss par: 9
  teaches: "새로운 것 없음, 묶은 뒤에 쪼갠다"
  hints: "n에 귀납법을 써 보세요. 귀납 단계에서 곱을 펼치면 귀납 가정의 식과 나머지 조각이 보일 것입니다."
         "0일 때는 zero_mul 로 2 ∣ 0 을 만들면 dvd_zero 로 끝납니다. 귀납 단계에서는 mul_succ 와 succ_mul 로 펼쳐서 k * succ k + succ k + succ k 를 만들어 주세요. 여기서 바로 쪼개면 2 ∣ succ k 라는 거짓 조각이 나오므로 조심하세요. add_assoc 로 뒤의 둘을 먼저 묶은 다음 dvd_add 를 대면, 앞 조각은 ih 이고 뒤 조각은 even_add_self 입니다."
         "induction n, rw [zero_mul], apply dvd_zero, rw [mul_succ], rw [succ_mul], rw [add_assoc], apply dvd_add, exact ih, apply even_add_self"
  unlocks: ["canopy", "parity"]
  theorem even_mul_succ (n : MyNat) : 2 ∣ n * succ n := by
    induction n
    rw [zero_mul]
    apply dvd_zero
    rw [mul_succ]
    rw [succ_mul]
    rw [add_assoc]
    apply dvd_add
    exact ih
    apply even_add_self

Stage "integer.c3" "도전: 자기 자신을 더해도" challenge par: 5 difficulty: 1
  teaches: "쪼갠 조각 하나는 가정이고, 하나는 직접 수를 내놓는다"
  hints: "b도 a의 배수이고, a도 당연히 a의 배수입니다. 목표를 둘로 쪼개 보세요."
         "apply로 dvd_add를 목표에 대면 a ∣ b와 a ∣ a 두 목표가 됩니다. 앞 조각은 가정 h입니다. 뒤 조각은 1을 내놓고 mul_one으로 정리하면 됩니다."
         "apply dvd_add, exact h, use 1, rw [mul_one], rfl"
  no_card
  theorem dvd_add_self (a b : MyNat) (h : a ∣ b) : a ∣ b + a := by
    apply dvd_add
    exact h
    use 1
    rw [mul_one]
    rfl

Stage "integer.c1" "도전: 곱이 0이면" challenge par: 8 difficulty: 2
  teaches: "경우마다 다른 쪽을 고른다"
  hints: "b가 0인 경우는 바로 끝납니다. 다음 수인 경우에는 가정을 펼쳐 보세요."
         "cases 로 b를 나눕니다. b가 0이면 오른쪽(right)이 0 = 0 입니다. b가 succ d 이면 mul_succ 로 h가 a * d + a = 0 이 되고, add_comm 으로 a를 앞으로 보내면 소거 월드의 eq_zero_of_add_eq_zero 로 a = 0 을 얻을 수 있습니다. 그것이 왼쪽(left)입니다."
         "cases b, right, rfl, rw [mul_succ] at h, rw [add_comm] at h, apply eq_zero_of_add_eq_zero at h, left, exact h"
  no_card
  theorem mul_eq_zero (a b : MyNat) (h : a * b = 0) : a = 0 ∨ b = 0 := by
    cases b
    right
    rfl
    rw [mul_succ] at h
    rw [add_comm] at h
    apply eq_zero_of_add_eq_zero at h
    left
    exact h

Stage "integer.c4" "도전: 양쪽에 같은 것을 곱해도" challenge par: 7 difficulty: 2
  teaches: "증인은 그대로, 곱하는 순서만 맞춘다"
  hints: "꺼낸 수를 그대로 내놓아 보세요. 남는 일은 곱하는 순서를 바꿔서 가정의 식을 만드는 것입니다."
         "h를 펼쳐서 나온 d를 그대로 내놓으면 a * c * d = b * c가 남습니다. mul_assoc로 괄호를 뒤로 옮기고, mul_comm에 c와 d를 지정해서 뒤집은 다음, mul_assoc를 거꾸로 쓰면 a * d * c가 돼서 hd를 쓸 수 있습니다."
         "obtain h, use d, rw [mul_assoc], rw [mul_comm c d], rw [← mul_assoc], rw [hd], rfl"
  no_card
  tidy_locked
  theorem mul_dvd_mul_right (a b c : MyNat) (h : a ∣ b) : a * c ∣ b * c := by
    obtain h
    use d
    rw [mul_assoc]
    rw [mul_comm c d]
    rw [← mul_assoc]
    rw [hd]
    rfl

Stage "integer.c5" "도전: 홀수 더하기 홀수" challenge par: 9 difficulty: 3
  teaches: "홀수 둘을 더하면 남는 1 두 개가 모여 2가 된다"
  hints: "홀수는 짝수의 다음 수입니다. 2 * a와 2 * b의 다음 수끼리 더하면, 2에 무엇을 곱한 수가 되는지 구하세요."
         "a + b의 다음 수인 succ (a + b)를 내놓아 주세요. 왼쪽은 mul_succ와 mul_add로 2 * a + 2 * b + 2까지 펼치고, 오른쪽은 succ_add와 add_succ로 succ를 전부 밖으로 꺼냅니다. 왼쪽 끝의 2 한 곳만 골라서 succ 1로 펼친 다음 add_succ와 add_one을 쓰면 양변이 같아집니다."
         "use succ (a + b), rw [mul_succ], rw [mul_add], rw [succ_add], rw [add_succ], nth_rw 3 [two_eq_succ_one], rw [add_succ], rw [add_one], rfl"
  no_card
  tidy_locked
  theorem even_odd_add_odd (a b : MyNat) : 2 ∣ succ (2 * a) + succ (2 * b) := by
    use succ (a + b)
    rw [mul_succ]
    rw [mul_add]
    rw [succ_add]
    rw [add_succ]
    nth_rw 3 [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rfl

Stage "integer.c2" "도전: 약수는 더 크지 않다" challenge par: 9 difficulty: 3
  teaches: "가지 월드의 조작이 한 판에 모인다"
  hints: "a에 곱한 수를 꺼내서, 그 수가 0인 경우와 다음 수인 경우로 나눠 보세요."
         "h를 펼쳐서 나온 c를 cases 로 나눕니다. c가 0이면 mul_zero 로 hc 가 0 = succ b 가 되고, zero_ne_succ 에 넣으면 False 라서 contradiction 으로 끝납니다. c가 succ d 이면 mul_succ 로 hc 가 a * d + a = succ b 가 됩니다. a * d 를 내놓고 add_comm 으로 자리를 바꾸면 hc 그대로입니다."
         "obtain h, cases c, rw [mul_zero] at hc, apply zero_ne_succ at hc, contradiction, rw [mul_succ] at hc, use a * d, rw [add_comm], exact hc"
  theorem le_of_dvd_succ (a b : MyNat) (h : a ∣ succ b) : a ≤ succ b := by
    obtain h
    cases c
    rw [mul_zero] at hc
    apply zero_ne_succ at hc
    contradiction
    rw [mul_succ] at hc
    use a * d
    rw [add_comm]
    exact hc

end MyNat

namespace Garden

def World.integer : WorldData where
  id := "integer"
  name := "정수론"
  requires := List.cons "mul.10" <| List.cons "inequality.6" List.nil
  stages := List.cons Stage.«integer.1» <| List.cons Stage.«integer.2» <|
    List.cons Stage.«integer.self» <|
    List.cons Stage.«integer.3» <| List.cons Stage.«integer.4» <|
    List.cons Stage.«integer.5» <| List.cons Stage.«integer.6» <|
    List.cons Stage.«integer.7» <| List.cons Stage.«integer.8» <|
    List.cons Stage.«integer.split_even» <|
    List.cons Stage.«integer.textbook» <| List.cons Stage.«integer.9» <|
    List.cons Stage.«integer.c3» <| List.cons Stage.«integer.c1» <|
    List.cons Stage.«integer.c4» <| List.cons Stage.«integer.c5» <|
    List.cons Stage.«integer.c2» List.nil

end Garden
