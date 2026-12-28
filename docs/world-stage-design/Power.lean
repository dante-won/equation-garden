module

prelude
public import Garden.World.Multiplication
import Garden.StageCmd

/-!
# 거듭제곱 월드 (설계 초안: 필수 14판, 선택 3판, 도전 1판)

규칙 카드 `pow_zero`, `pow_succ` 두 장에서 출발해 지수 법칙 세 개(지수 더하기, 지수 곱하기, 곱의 거듭제곱)까지 올라간다.
리듬은 규칙 2 → 연습 1 → 귀납 1 → 연습 → [무거운 귀납 → 보상 판] 세 번 → 보스.
id 가 숫자가 아닌 판(two_pow_succ, sq_tower, two_roads)은 빼도 되는 선택 판이다.
이 파일은 설계 검증용 초안이다. 모범 풀이와 기준 수는 export-content 로 확인했고, 2단계 힌트는 비워 두었다.

필요한 준비: Garden/Game.lean 에 pow 정의와 pow_zero, pow_succ, Garden/Server/Rules.lean 의 허용 상수에
MyNat.pow, MyNat.instPow, HPow.hPow, instHPow, Pow.pow, HomogeneousPow.pow, instPowOfHomogeneousPow.
-/

public section

namespace MyNat

Stage "pow.1" "아무것도 안 곱하면" theorem par: 2
  teaches: "아무것도 안 곱한 것은 1이다. 밑이 0이어도 그렇다."
  cards: [pow_zero]
  hints: "지수가 0이면 밑이 무엇이든 1입니다. 방금 받은 규칙 카드가 그 말을 합니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [pow_zero], rfl"
  no_card
  theorem zero_pow_zero : (0 : MyNat) ^ 0 = 1 := by
    rw [pow_zero]
    rfl

Stage "pow.2" "한 번 곱하면" theorem par: 5
  teaches: "한 번 곱한다는 것은 아무것도 안 곱한 1에 a를 한 번 곱하는 것이다."
  cards: [pow_succ]
  hints: "1은 0의 다음 수입니다. 그렇게 펼치면 새 규칙 카드가 맞는 모양이 됩니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [one_eq_succ_zero], rw [pow_succ], rw [pow_zero], rw [one_mul], rfl"
  theorem pow_one (a : MyNat) : a ^ 1 = a := by
    rw [one_eq_succ_zero]
    rw [pow_succ]
    rw [pow_zero]
    rw [one_mul]
    rfl

Stage "pow.3" "연습: 제곱" practice par: 4
  teaches: "2를 한 겹 벗기면 방금 얻은 pow_one이 바로 쓰인다."
  hints: "귀납법 없이 풀 수 있습니다. 2는 1의 다음 수입니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [two_eq_succ_one], rw [pow_succ], rw [pow_one], rfl"
  theorem pow_two (a : MyNat) : a ^ 2 = a * a := by
    rw [two_eq_succ_one]
    rw [pow_succ]
    rw [pow_one]
    rfl

Stage "pow.4" "1은 아무리 곱해도" theorem par: 7
  teaches: "한 번 더 곱해도 1에 1을 곱할 뿐이라 그대로다."
  hints: "n이 무엇이든 성립해야 합니다. 곱셈 월드에서 하던 대로 차례로 확인하세요."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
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
  hints: "지수가 이미 다음 수 모양입니다. 규칙 카드를 바로 쓸 수 있습니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [pow_succ], rw [mul_zero], rfl"
  unlocks: ["sum"]
  theorem zero_pow_succ (n : MyNat) : (0 : MyNat) ^ succ n = 0 := by
    rw [pow_succ]
    rw [mul_zero]
    rfl

Stage "pow.two_pow_succ" "연습: 두 배씩 자란다" practice par: 4
  teaches: "지수가 하나 늘면 2를 한 번 더 곱하고, 2를 곱하는 것은 두 번 더하는 것이다. (선택 판)"
  hints: "n + 1은 n의 다음 수입니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [add_one], rw [pow_succ], rw [mul_two], rfl"
  no_card
  theorem two_pow_succ (n : MyNat) : (2 : MyNat) ^ (n + 1) = 2 ^ n + 2 ^ n := by
    rw [add_one]
    rw [pow_succ]
    rw [mul_two]
    rfl

Stage "pow.6" "지수 더하기" theorem par: 11
  teaches: "지수가 하나 늘 때마다 양쪽에 a가 하나씩 붙는다. 남는 차이는 괄호뿐이다."
  hints: "규칙 카드는 지수의 맨 뒤 수를 다룹니다. 어느 수에 귀납법을 쓸지 먼저 고르세요."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "induction n, rw [add_zero], rw [pow_zero], rw [mul_one], rfl, rw [add_succ], rw [pow_succ], rw [pow_succ], rw [ih], rw [mul_assoc], rfl"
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
  hints: "방금 받은 카드가 지수의 덧셈을 곱으로 갈라 줍니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [pow_add], rw [pow_add], rfl"
  no_card
  theorem pow_add_three (a m n p : MyNat) : a ^ (m + n + p) = a ^ m * a ^ n * a ^ p := by
    rw [pow_add]
    rw [pow_add]
    rfl

Stage "pow.sq_tower" "연습: 제곱의 탑" practice par: 3
  teaches: "제곱을 두 번 곱하기로 풀면 지수 더하기와 같은 말이다. (선택 판)"
  hints: "제곱은 같은 것을 두 번 곱한 것입니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [pow_two], rw [pow_add], rfl"
  no_card
  theorem sq_tower (a m : MyNat) : (a ^ m) ^ 2 = a ^ (m + m) := by
    rw [pow_two]
    rw [pow_add]
    rfl

Stage "pow.8" "지수 곱하기" theorem par: 10
  teaches: "n이 하나 늘면 지수에 m 한 덩이가 더해지고, 그 덩이는 a ^ m을 한 번 더 곱하는 것이다."
  hints: "맨 뒤의 수 n을 따라 올라갑니다. 귀납 단계에서 지수에 덧셈이 생기면 이미 가진 카드가 있습니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "induction n, rw [mul_zero], rw [pow_zero], rw [pow_zero], rfl, rw [mul_succ], rw [pow_add], rw [pow_succ], rw [ih], rfl"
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
  hints: "앞으로 쓸 수 있는 카드가 없습니다. 방금 받은 카드를 거꾸로 쓰면 탑이 한 층으로 접힙니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [← pow_mul], rw [← pow_mul], rw [mul_comm], rfl"
  no_card
  theorem pow_right_comm (a m n : MyNat) : (a ^ m) ^ n = (a ^ n) ^ m := by
    rw [← pow_mul]
    rw [← pow_mul]
    rw [mul_comm]
    rfl

Stage "pow.two_roads" "연습: 두 길" practice par: 3
  teaches: "같은 목적지라도 탑을 먼저 세우면 3수, 지수를 먼저 펼치면 5수다. (선택 판)"
  hints: "길이 둘입니다. 지수 안을 먼저 펼칠 수도 있고, 탑을 먼저 세울 수도 있습니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [pow_mul], rw [pow_add], rfl"
  no_card
  theorem two_roads (a m n p : MyNat) : a ^ (m * (n + p)) = (a ^ m) ^ n * (a ^ m) ^ p := by
    rw [pow_mul]
    rw [pow_add]
    rfl

Stage "pow.10" "연습: 곱셈에서도 앞의 둘 바꾸기" practice par: 4
  teaches: "덧셈에서 했던 세 걸음이 곱셈에서도 그대로 통한다."
  hints: "덧셈 월드의 '앞의 둘 바꾸기'와 같은 걸음입니다. 괄호를 앞으로 옮기면 a와 b가 나란히 섭니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [← mul_assoc], rw [mul_comm a b], rw [mul_assoc], rfl"
  theorem mul_left_comm (a b c : MyNat) : a * (b * c) = b * (a * c) := by
    rw [← mul_assoc]
    rw [mul_comm a b]
    rw [mul_assoc]
    rfl

Stage "pow.11" "연습: 가운데 둘 바꾸기" practice par: 4
  teaches: "괄호를 뒤로 몰면 가운데 둘이 앞의 둘이 된다."
  hints: "괄호를 뒤로 옮기면 방금 받은 카드가 맞는 모양이 보입니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [mul_assoc], rw [mul_left_comm b c d], rw [← mul_assoc], rfl"
  no_card
  theorem mul_mul_mul_comm (a b c d : MyNat) : a * b * (c * d) = a * c * (b * d) := by
    rw [mul_assoc]
    rw [mul_left_comm b c d]
    rw [← mul_assoc]
    rfl

Stage "pow.12" "곱의 거듭제곱" theorem par: 14
  teaches: "귀납 가정을 쓰고 나면 남는 일은 가운데 둘 바꾸기 하나뿐이다."
  hints: "n에 귀납법을 쓰세요. 귀납 가정을 쓰고 나면 바로 앞 판에서 본 모양이 남습니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "induction n, rw [pow_zero], rw [pow_zero], rw [pow_zero], rw [mul_one], rfl, rw [pow_succ], rw [pow_succ], rw [pow_succ], rw [ih], rw [mul_assoc], rw [mul_left_comm (b ^ k) a b], rw [← mul_assoc], rfl"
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
  hints: "지수가 같은 둘을 묶으면 곱의 거듭제곱 카드를 거꾸로 쓸 수 있습니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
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
  hints: "탑 안의 곱 a ^ m * b ^ m을 한 덩어리로 묶어 보세요. 아는 문제가 됩니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [← mul_pow], rw [← pow_mul], rw [mul_comm m n], rw [pow_mul], rw [mul_pow], rfl"
  no_card
  theorem tower_prod (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
    rw [← mul_pow]
    rw [← pow_mul]
    rw [mul_comm m n]
    rw [pow_mul]
    rw [mul_pow]
    rfl

Stage "pow.c1" "도전: 완전제곱" challenge par: 13
  teaches: "네 조각 중 가운데 둘이 같은 조각이고, 같은 것 둘은 2를 곱한 것이다."
  hints: "제곱을 곱으로 풀면 곱셈 보스의 네 조각 밭이 나옵니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [pow_two], rw [mul_add], rw [add_mul], rw [add_mul], rw [pow_two], rw [pow_two], rw [← add_assoc], rw [mul_comm b a], rw [mul_assoc], rw [mul_comm 2 (a * b)], rw [mul_two], rw [add_assoc (a * a) (a * b) (a * b)], rfl"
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
    List.cons Stage.«pow.10» <| List.cons Stage.«pow.11» <| List.cons Stage.«pow.12» <|
    List.cons Stage.«pow.13» <| List.cons Stage.«pow.14» <| List.cons Stage.«pow.c1» <| List.nil

end Garden
