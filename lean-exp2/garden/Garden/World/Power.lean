module

prelude
public import Garden.World.Multiplication
import Garden.StageCmd

/-!
# 거듭제곱 월드 (본줄기 15스테이지, 도전 5)

규칙 카드 `pow_zero`, `pow_succ` 두 장에서 출발해 지수 법칙 세 개(지수 더하기, 지수 곱하기, 곱의 거듭제곱)까지 올라간다.
리듬은 규칙 2 → 연습 1 → 귀납 1 → 연습 → [무거운 귀납 → 보상 판] 세 번 → 보스.
지수 법칙 카드는 모두 뭉친 모양에서 펼친 모양으로 준다. 보상 판과 보스는 그 카드를 거꾸로 써서 모으는 판이다.
id 가 숫자가 아닌 판(`two_pow_succ`, `sq_tower`, `two_roads`)은 변주라서, 빼도 뒤의 판이 막히지 않는다.
탑 뒤집기(`pow.9`)는 카드를 주지 않는다. 주면 보스가 그 카드와 `mul_pow` 를 건 「정돈」 한 수에 끝난다.
`pow.10`, `pow.11`(곱셈의 자리 바꾸기 두 판)은 1.4 에서 곱셈 월드로 옮겼다. `pow.12` 가 쓰는 `mul_left_comm` 은 거기서 받는다.
도전 판은 난이도 순서로 건다: `pow.c2`, `pow.c3`(✦), `pow.c4`(✦✦), `pow.c1`, `pow.c5`(✦✦✦). 출시한 `pow.c1` 의 id 는 그대로 두었고, 화면 번호는 자리를 따른다.
-/

public section

namespace MyNat

Stage "pow.1" "아무것도 안 곱하면" theorem par: 2
  teaches: "아무것도 안 곱한 것은 1이다. 밑이 0이어도 그렇다."
  cards: [pow_zero]
  hints: "지수가 0이면 밑이 무엇이든 1입니다. 방금 받은 규칙 카드에 그렇게 적혀 있습니다."
         "pow_zero로 0 ^ 0을 1로 바꾸면 양변이 똑같아집니다. rfl로 닫아 주세요."
         "rw [pow_zero], rfl"
  no_card
  theorem zero_pow_zero : (0 : MyNat) ^ 0 = 1 := by
    rw [pow_zero]
    rfl

Stage "pow.2" "한 번 곱하면" theorem par: 5
  teaches: "한 번 곱한다는 것은 아무것도 안 곱한 1에 a를 한 번 곱하는 것이다."
  cards: [pow_succ]
  hints: "1은 0의 다음 수입니다. 그렇게 펼치면 새 규칙 카드에 맞는 모양이 됩니다."
         "1을 succ 0으로 펼치고 pow_succ를 쓰면 a ^ 0 * a가 됩니다. a ^ 0은 pow_zero로 1이 되고, 남는 1 * a는 one_mul로 정리하면 됩니다."
         "rw [one_eq_succ_zero], rw [pow_succ], rw [pow_zero], rw [one_mul], rfl"
  unlocks: ["order"]
  theorem pow_one (a : MyNat) : a ^ 1 = a := by
    rw [one_eq_succ_zero]
    rw [pow_succ]
    rw [pow_zero]
    rw [one_mul]
    rfl

Stage "pow.3" "연습: 제곱" practice par: 4
  teaches: "2를 한 겹 벗기면 방금 얻은 pow_one이 바로 쓰인다."
  hints: "이번 판도 귀납법 없이 풀립니다. 2는 1의 다음 수이기 때문입니다."
         "2를 succ 1로 펼치고 pow_succ를 쓰면 a ^ 1 * a가 됩니다. a ^ 1은 방금 증명한 pow_one으로 정리해 주세요."
         "rw [two_eq_succ_one], rw [pow_succ], rw [pow_one], rfl"
  theorem pow_two (a : MyNat) : a ^ 2 = a * a := by
    rw [two_eq_succ_one]
    rw [pow_succ]
    rw [pow_one]
    rfl

Stage "pow.4" "1은 아무리 곱해도" theorem par: 7
  teaches: "한 번 더 곱해도 1에 1을 곱할 뿐이라 그대로다."
  hints: "n이 무엇이든 다 성립해야 합니다. 곱셈 월드에서 하던 대로 차례로 확인해 보세요."
         "n에 귀납법을 써 보세요. 0일 때는 pow_zero를 씁니다. 다음 수일 때는 pow_succ로 펼치고 ih를 쓴 다음, 남은 1 * 1을 mul_one으로 정리하면 됩니다."
         "induction n, rw [pow_zero], rfl, rw [pow_succ], rw [ih], rw [mul_one], rfl"
  theorem one_pow (n : MyNat) : (1 : MyNat) ^ n = 1 := by
    induction n
    rw [pow_zero]
    rfl
    rw [pow_succ]
    rw [ih]
    rw [mul_one]
    rfl

Stage "pow.5" "연습: 0을 한 번이라도 곱하면" practice par: 3
  teaches: "마지막에 곱한 것이 0이면 앞이 무엇이든 0이다. 그래서 귀납이 필요 없다."
  hints: "지수가 벌써 다음 수 모양입니다. 규칙 카드를 바로 쓸 수 있습니다."
         "pow_succ를 쓰면 0 ^ n * 0이 됩니다. 0을 곱한 거므로 mul_zero로 끝납니다."
         "rw [pow_succ], rw [mul_zero], rfl"
  theorem zero_pow_succ (n : MyNat) : (0 : MyNat) ^ succ n = 0 := by
    rw [pow_succ]
    rw [mul_zero]
    rfl

Stage "pow.two_pow_succ" "연습: 두 배씩 자란다" practice par: 4
  teaches: "지수가 하나 늘면 2를 한 번 더 곱하고, 2를 곱하는 것은 두 번 더하는 것이다."
  hints: "n + 1은 n의 다음 수입니다. 거기서부터 시작해 보세요."
         "add_one으로 n + 1을 succ n으로 바꾸고 pow_succ를 쓰면 2 ^ n * 2가 됩니다. 2를 곱한 것은 mul_two로 두 번 더한 걸로 바꿀 수 있습니다."
         "rw [add_one], rw [pow_succ], rw [mul_two], rfl"
  no_card
  theorem two_pow_succ (n : MyNat) : (2 : MyNat) ^ (n + 1) = 2 ^ n + 2 ^ n := by
    rw [add_one]
    rw [pow_succ]
    rw [mul_two]
    rfl

Stage "pow.6" "지수 더하기" theorem par: 11
  teaches: "지수가 하나 늘 때마다 양변에 a가 하나씩 붙는다. 남는 차이는 괄호뿐이다."
  hints: "규칙 카드는 지수의 맨 뒤 수를 다룹니다. 어느 수에 귀납법을 쓸지 먼저 골라 보세요."
         "n에 귀납법을 써 보세요. 0일 때는 add_zero, pow_zero, mul_one을 씁니다. 다음 수일 때는 add_succ로 succ를 꺼내고, pow_succ를 양변에 한 번씩 쓴 다음 ih를 씁니다. 마지막에는 괄호만 다르게 남으므로 mul_assoc로 옮겨 주세요."
         "induction n, rw [add_zero], rw [pow_zero], rw [mul_one], rfl, rw [add_succ], rw [pow_succ] 두 번, rw [ih], rw [mul_assoc], rfl"
  theorem pow_add (a m n : MyNat) : a ^ (m + n) = a ^ m * a ^ n := by
    induction n
    rw [add_zero]
    rw [pow_zero]
    rw [mul_one]
    rfl
    rw [add_succ]
    rw [pow_succ]
    rw [pow_succ]
    rw [ih]
    rw [mul_assoc]
    rfl

Stage "pow.7" "연습: 세 갈래" practice par: 3
  teaches: "11수짜리 정리가 이제 한 수짜리 도구다."
  hints: "방금 받은 카드가 지수 안의 덧셈을 곱으로 갈라 줍니다. 바로 써 보세요."
         "pow_add를 한 번 쓰면 a ^ (m + n) * a ^ p가 됩니다. 한 번 더 쓰면 앞의 덩어리도 갈라집니다."
         "rw [pow_add], rw [pow_add], rfl"
  no_card
  theorem pow_add_three (a m n p : MyNat) : a ^ (m + n + p) = a ^ m * a ^ n * a ^ p := by
    rw [pow_add]
    rw [pow_add]
    rfl

Stage "pow.sq_tower" "연습: 제곱의 탑" practice par: 3
  teaches: "제곱을 두 번 곱하기로 풀면 지수 더하기와 같은 말이다."
  hints: "제곱은 같은 것을 두 번 곱한 것입니다. 그것만 떠올리면 됩니다."
         "pow_two로 왼쪽을 a ^ m * a ^ m으로 풀어 주세요. 오른쪽의 a ^ (m + m)은 pow_add를 쓰면 같은 모양이 됩니다."
         "rw [pow_two], rw [pow_add], rfl"
  no_card
  theorem sq_tower (a m : MyNat) : (a ^ m) ^ 2 = a ^ (m + m) := by
    rw [pow_two]
    rw [pow_add]
    rfl

Stage "pow.8" "지수 곱하기" theorem par: 10
  teaches: "n이 하나 늘면 지수에 m 한 덩이가 더해지고, 그 덩이는 a ^ m을 한 번 더 곱하는 것이다."
  hints: "맨 뒤의 수 n을 따라 올라가 봅니다. 귀납 단계에서 지수에 덧셈이 생기는데, 그것은 이미 가진 카드로 다룰 수 있습니다."
         "n에 귀납법을 써 보세요. 0일 때는 mul_zero와 pow_zero 두 번을 씁니다. 다음 수일 때는 mul_succ로 지수를 m * k + m으로 펼치고 pow_add로 가른 다음, 오른쪽을 pow_succ로 펼치고 ih를 쓰면 됩니다."
         "induction n, rw [mul_zero], rw [pow_zero] 두 번, rfl, rw [mul_succ], rw [pow_add], rw [pow_succ], rw [ih], rfl"
  theorem pow_mul (a m n : MyNat) : a ^ (m * n) = (a ^ m) ^ n := by
    induction n
    rw [mul_zero]
    rw [pow_zero]
    rw [pow_zero]
    rfl
    rw [mul_succ]
    rw [pow_add]
    rw [pow_succ]
    rw [ih]
    rfl

Stage "pow.9" "연습: 탑 뒤집기" practice par: 4
  teaches: "두 탑은 같은 꼭대기 a ^ (m * n)에서 내려왔다. 올라가서 보면 곱하는 순서만 다르다."
  hints: "앞으로 쓸 수 있는 카드가 안 보입니다. 방금 받은 카드를 거꾸로 써 보세요. 탑이 한 층으로 접힙니다."
         "pow_mul을 거꾸로 두 번 쓰면 양변이 a ^ (m * n)과 a ^ (n * m)으로 접힙니다. 이제 곱하는 순서만 다르므로 mul_comm으로 맞춰 주세요."
         "rw [← pow_mul], rw [← pow_mul], rw [mul_comm], rfl"
  no_card
  theorem pow_right_comm (a m n : MyNat) : (a ^ m) ^ n = (a ^ n) ^ m := by
    rw [← pow_mul]
    rw [← pow_mul]
    rw [mul_comm]
    rfl

Stage "pow.two_roads" "연습: 두 길" practice par: 3
  teaches: "같은 목적지라도 탑을 먼저 세우면 3수, 지수를 먼저 펼치면 5수다."
  hints: "길이 두 갈래입니다. 지수 안을 먼저 펼쳐도 되고, 탑을 먼저 세워도 됩니다. 마음에 드는 쪽으로 가 보세요."
         "pow_mul로 a ^ m의 탑을 먼저 세우면 지수가 n + p가 됩니다. 그 덧셈을 pow_add로 가르면 끝입니다."
         "rw [pow_mul], rw [pow_add], rfl"
  no_card
  theorem two_roads (a m n p : MyNat) : a ^ (m * (n + p)) = (a ^ m) ^ n * (a ^ m) ^ p := by
    rw [pow_mul]
    rw [pow_add]
    rfl

Stage "pow.12" "곱의 거듭제곱" theorem par: 14
  teaches: "귀납 가정을 쓰고 나면 남는 일은 가운데 둘 바꾸기 하나뿐이다."
  hints: "n에 귀납법을 써 보세요. 귀납 가정을 쓰고 나면 곱셈 월드의 '가운데 둘 바꾸기'에서 본 모양이 남습니다."
         "0일 때는 pow_zero 세 번과 mul_one을 씁니다. 다음 수일 때는 pow_succ 세 번과 ih를 쓰면 a ^ k * b ^ k * (a * b)가 남습니다. mul_assoc로 괄호를 뒤로 옮기고, mul_left_comm에 b ^ k, a, b를 지정해서 가운데 둘을 바꾼 다음, mul_assoc를 거꾸로 써 주세요. mul_left_comm은 곱셈 월드의 '곱셈에서도 앞의 둘 바꾸기'에서 받는 카드입니다."
         "induction n, rw [pow_zero] 세 번, rw [mul_one], rfl, rw [pow_succ] 세 번, rw [ih], rw [mul_assoc], rw [mul_left_comm (b ^ k) a b], rw [← mul_assoc], rfl"
  theorem mul_pow (a b n : MyNat) : (a * b) ^ n = a ^ n * b ^ n := by
    induction n
    rw [pow_zero]
    rw [pow_zero]
    rw [pow_zero]
    rw [mul_one]
    rfl
    rw [pow_succ]
    rw [pow_succ]
    rw [pow_succ]
    rw [ih]
    rw [mul_assoc]
    rw [mul_left_comm (b ^ k) a b]
    rw [← mul_assoc]
    rfl

Stage "pow.13" "연습: 모았다가 펼치기" practice par: 5
  teaches: "지수가 같은 것끼리 묶으면 밑이 같아지고, 밑이 같으면 지수를 합칠 수 있다."
  hints: "지수가 같은 둘끼리 묶어 보세요. 곱의 거듭제곱 카드를 거꾸로 쓸 수 있습니다."
         "mul_pow를 거꾸로 두 번 쓰면 왼쪽이 (a * b) ^ m * (a * b) ^ n이 됩니다. pow_add를 거꾸로 써서 지수를 합치고, mul_pow로 다시 펼쳐 주세요."
         "rw [← mul_pow], rw [← mul_pow], rw [← pow_add], rw [mul_pow], rfl"
  no_card
  theorem gather_and_spread (a b m n : MyNat) : a ^ m * b ^ m * (a ^ n * b ^ n) = a ^ (m + n) * b ^ (m + n) := by
    rw [← mul_pow]
    rw [← mul_pow]
    rw [← pow_add]
    rw [mul_pow]
    rfl

Stage "pow.14" "보스: 탑 속의 곱" boss par: 6
  teaches: "곱을 한 덩어리로 묶으면 이미 풀어 본 탑 뒤집기다."
  hints: "탑 안에 있는 곱 a ^ m * b ^ m을 한 덩어리로 묶어 보세요. 그러면 이미 아는 문제가 됩니다."
         "mul_pow를 거꾸로 써서 왼쪽을 ((a * b) ^ m) ^ n으로 묶고, pow_mul을 거꾸로 써서 (a * b) ^ (m * n)으로 접습니다. mul_comm에 m과 n을 지정해서 지수의 순서를 바꾼 다음, pow_mul과 mul_pow로 다시 펼쳐 주세요."
         "rw [← mul_pow], rw [← pow_mul], rw [mul_comm m n], rw [pow_mul], rw [mul_pow], rfl"
  unlocks: ["canopy"]
  no_card
  theorem tower_prod (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
    rw [← mul_pow]
    rw [← pow_mul]
    rw [mul_comm m n]
    rw [pow_mul]
    rw [mul_pow]
    rfl

Stage "pow.c2" "도전: 세제곱" challenge par: 4 difficulty: 1
  teaches: "3은 2의 다음 수라서, 제곱에 한 번 더 곱하면 된다"
  hints: "3을 한 겹만 펼쳐 보세요. 거듭제곱의 규칙 카드에 맞는 모양이 됩니다."
         "3을 succ 2로 펼치고 pow_succ를 쓰면 a ^ 2 * a가 남습니다. a ^ 2는 '제곱'에서 받은 pow_two로 펼쳐 주세요."
         "rw [three_eq_succ_two], rw [pow_succ], rw [pow_two], rfl"
  no_card
  tidy_locked
  theorem pow_three (a : MyNat) : a ^ 3 = a * a * a := by
    rw [three_eq_succ_two]
    rw [pow_succ]
    rw [pow_two]
    rfl

Stage "pow.c3" "도전: 지수를 두 배로" challenge par: 4 difficulty: 1
  teaches: "지수의 2 * n은 n + n이고, 지수의 덧셈은 곱셈으로 갈라진다"
  hints: "지수 안의 2 * n을 덧셈으로 바꿔 보세요. pow_add에 맞는 모양이 됩니다."
         "mul_comm으로 n * 2로 바꾸고 mul_two로 n + n을 만들어 주세요. 그다음 pow_add로 가르면 끝입니다."
         "rw [mul_comm], rw [mul_two], rw [pow_add], rfl"
  no_card
  tidy_locked
  theorem pow_two_mul (a n : MyNat) : a ^ (2 * n) = a ^ n * a ^ n := by
    rw [mul_comm]
    rw [mul_two]
    rw [pow_add]
    rfl

Stage "pow.c4" "도전: 세 수의 곱을 쌓은 탑" challenge par: 4 difficulty: 2
  teaches: "탑은 먼저 접고, 곱은 그다음에 가른다. 순서를 바꾸면 길이 멀어진다"
  hints: "탑부터 접어 보세요. 지수가 하나가 되면 곱을 가르는 것은 두 번이면 됩니다."
         "pow_mul을 거꾸로 써서 (a * b * c) ^ (m * n)으로 접습니다. mul_pow를 한 번 쓰면 (a * b) ^ (m * n) * c ^ (m * n)이 되고, 한 번 더 쓰면 앞의 덩어리도 갈라집니다."
         "rw [← pow_mul], rw [mul_pow], rw [mul_pow], rfl"
  no_card
  tidy_locked
  theorem three_factor_tower (a b c m n : MyNat) :
      ((a * b * c) ^ m) ^ n = a ^ (m * n) * b ^ (m * n) * c ^ (m * n) := by
    rw [← pow_mul]
    rw [mul_pow]
    rw [mul_pow]
    rfl

Stage "pow.c1" "도전: 완전제곱" challenge par: 13 difficulty: 3
  teaches: "네 조각 중 가운데 둘이 같은 조각이고, 같은 것 둘은 2를 곱한 것이다."
  hints: "제곱을 곱으로 풀어 보세요. 곱셈 보스였던 네 조각 밭이 나옵니다."
         "pow_two로 (a + b) * (a + b)를 만들고, mul_add 한 번과 add_mul 두 번으로 네 조각을 냅니다. 오른쪽의 제곱 둘도 pow_two로 풀고, add_assoc를 거꾸로 써서 괄호를 풀어 주세요. b * a를 mul_comm으로 a * b로 바꾼 다음, 오른쪽의 2 * a * b를 mul_assoc, mul_comm, mul_two로 a * b + a * b로 만들고 add_assoc로 괄호를 맞추면 됩니다."
         "rw [pow_two], rw [mul_add], rw [add_mul] 두 번, rw [pow_two] 두 번, rw [← add_assoc], rw [mul_comm b a], rw [mul_assoc], rw [mul_comm 2 (a * b)], rw [mul_two], rw [add_assoc (a * a) (a * b) (a * b)], rfl"
  no_card
  theorem add_sq (a b : MyNat) : (a + b) ^ 2 = a ^ 2 + 2 * a * b + b ^ 2 := by
    rw [pow_two]
    rw [mul_add]
    rw [add_mul]
    rw [add_mul]
    rw [pow_two]
    rw [pow_two]
    rw [← add_assoc]
    rw [mul_comm b a]
    rw [mul_assoc]
    rw [mul_comm 2 (a * b)]
    rw [mul_two]
    rw [add_assoc (a * a) (a * b) (a * b)]
    rfl

Stage "pow.c5" "도전: 세 층 탑 뒤집기" challenge par: 7 difficulty: 3
  teaches: "한쪽 탑만 접으면서 지수의 순서를 뒤집고, 뒤집힌 순서로 다시 세운다"
  hints: "'탑 뒤집기'를 한 층 더 한 것입니다. 왼쪽 탑을 접으면서 지수의 순서를 뒤집어 두면, 다시 세웠을 때 오른쪽 탑이 됩니다."
         "pow_mul을 거꾸로 쓰면 (a ^ m) ^ (n * p)로 한 층 접힙니다. mul_comm으로 p * n으로 뒤집고, 한 번 더 접어서 a ^ (m * (p * n))을 만든 다음 mul_comm으로 a ^ (p * n * m)으로 뒤집어 주세요. 이제 pow_mul을 두 번 쓰면 탑이 ((a ^ p) ^ n) ^ m으로 다시 섭니다."
         "rw [← pow_mul], rw [mul_comm], rw [← pow_mul], rw [mul_comm], rw [pow_mul] 두 번, rfl"
  no_card
  tidy_locked
  theorem three_towers (a m n p : MyNat) : ((a ^ m) ^ n) ^ p = ((a ^ p) ^ n) ^ m := by
    rw [← pow_mul]
    rw [mul_comm]
    rw [← pow_mul]
    rw [mul_comm]
    rw [pow_mul]
    rw [pow_mul]
    rfl

end MyNat

namespace Garden

def World.pow : WorldData where
  id := "pow"
  name := "거듭제곱"
  requires := List.cons "mul.10" List.nil
  stages := List.cons Stage.«pow.1» <| List.cons Stage.«pow.2» <| List.cons Stage.«pow.3» <|
    List.cons Stage.«pow.4» <| List.cons Stage.«pow.5» <| List.cons Stage.«pow.two_pow_succ» <|
    List.cons Stage.«pow.6» <| List.cons Stage.«pow.7» <| List.cons Stage.«pow.sq_tower» <|
    List.cons Stage.«pow.8» <| List.cons Stage.«pow.9» <| List.cons Stage.«pow.two_roads» <|
    List.cons Stage.«pow.12» <|
    List.cons Stage.«pow.13» <| List.cons Stage.«pow.14» <|
    List.cons Stage.«pow.c2» <| List.cons Stage.«pow.c3» <| List.cons Stage.«pow.c4» <|
    List.cons Stage.«pow.c1» <| List.cons Stage.«pow.c5» <| List.nil

end Garden
