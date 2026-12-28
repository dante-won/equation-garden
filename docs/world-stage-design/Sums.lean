module

prelude
public import Garden.World.Power
import Garden.StageCmd

/-!
# 합 월드 (심화 설계 초안: 6판)

차례로 더한 합 셋을 규칙 카드 두 장씩으로 정의한다: `tri n` = 1 + 2 + … + n,
`osum n` = 처음 n개의 홀수의 합, `psum n` = 1 + 2 + 4 + … + 2 ^ (n - 1).
새 조작이 없고, 가정도 내놓는 식도 없다. 거듭제곱 5번(`pow.5`)이 연다.
리듬은 규칙 익히기 → [무거운 귀납 → 보상 판] → 귀납 → [가장 무거운 귀납 → 보상 판].
보스는 두지 않았다. 이 월드의 판은 전부 선택이고, 이 월드가 여는 곳은 없다.
이 파일은 설계 검증용 초안이다. 2단계 힌트는 비워 두었다.

필요한 준비: Garden/Game.lean 에 tri, osum, psum 정의와 규칙 카드 여섯 장,
Garden/Server/Rules.lean 의 허용 상수에 MyNat.tri, MyNat.osum, MyNat.psum.
-/

public section

namespace MyNat

Stage "sum.1" "차례로 더하기" practice par: 5
  teaches: "1까지 더한 합은 0까지 더한 합에 1을 더한 것이다."
  cards: [tri_zero, tri_succ]
  hints: "1은 0의 다음 수입니다. 그렇게 펼치면 새 규칙 카드가 맞는 모양이 됩니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [one_eq_succ_zero], rw [tri_succ], rw [tri_zero], rw [zero_add], rfl"
  no_card
  theorem tri_one : tri 1 = 1 := by
    rw [one_eq_succ_zero]
    rw [tri_succ]
    rw [tri_zero]
    rw [zero_add]
    rfl

Stage "sum.2" "가우스의 합" theorem par: 14
  teaches: "귀납 가정을 쓰고 남은 두 조각을 succ k로 묶으면 다음 칸의 모양이 된다."
  hints: "귀납 가정을 쓰고 나면 두 조각에 같은 것이 곱해져 있습니다. 묶어 보세요."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "induction n, rw [tri_zero], rw [mul_zero], rw [zero_mul], rfl, rw [tri_succ], rw [mul_add], rw [ih], rw [← add_mul], rw [mul_comm], rw [two_eq_succ_one], rw [add_succ], rw [add_one], rfl"
  theorem gauss (n : MyNat) : 2 * tri n = n * succ n := by
    induction n
    rw [tri_zero]
    rw [mul_zero]
    rw [zero_mul]
    rfl
    rw [tri_succ]
    rw [mul_add]
    rw [ih]
    rw [← add_mul]
    rw [mul_comm]
    rw [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rfl

Stage "sum.3" "연습: 세모 둘이면 네모" practice par: 7
  teaches: "이웃한 두 합을 붙이면 같은 합이 두 번 나오고, 그것이 가우스의 합의 왼쪽이다."
  hints: "큰 쪽을 한 칸 펼치면 같은 합이 두 개가 됩니다. 두 개는 2를 곱한 것입니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [tri_succ], rw [← add_assoc], rw [← mul_two], rw [mul_comm (tri n) 2], rw [gauss], rw [← succ_mul], rfl"
  no_card
  theorem tri_add_tri (n : MyNat) : tri n + tri (succ n) = succ n * succ n := by
    rw [tri_succ]
    rw [← add_assoc]
    rw [← mul_two]
    rw [mul_comm (tri n) 2]
    rw [gauss]
    rw [← succ_mul]
    rfl

Stage "sum.4" "두 배씩 더하면" theorem par: 11
  teaches: "끝의 1을 앞의 합 옆으로 옮기면 귀납 가정이 들어가고, 같은 거듭제곱 둘이 남는다."
  cards: [psum_zero, psum_succ]
  hints: "귀납 가정의 왼쪽은 합 바로 옆에 1이 붙은 모양입니다. 1을 그 자리로 옮기세요."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "induction n, rw [psum_zero], rw [zero_add], rw [pow_zero], rfl, rw [psum_succ], rw [add_right_comm], rw [ih], rw [pow_succ], rw [mul_two], rfl"
  no_card
  theorem pow_sum (n : MyNat) : psum n + 1 = 2 ^ n := by
    induction n
    rw [psum_zero]
    rw [zero_add]
    rw [pow_zero]
    rfl
    rw [psum_succ]
    rw [add_right_comm]
    rw [ih]
    rw [pow_succ]
    rw [mul_two]
    rfl

Stage "sum.5" "홀수를 차례로 더하면" theorem par: 15
  teaches: "제곱수에 다음 홀수를 더하면 다음 제곱수다. 양쪽을 끝까지 펼치면 같은 조각들이다."
  cards: [osum_zero, osum_succ]
  hints: "귀납 가정을 쓴 뒤에는 양쪽을 덧셈 조각으로 다 펼쳐서 맞춥니다."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "induction n, rw [osum_zero], rw [mul_zero], rfl, rw [osum_succ], rw [ih], rw [mul_succ], rw [succ_mul], rw [mul_comm 2 k], rw [mul_two], rw [add_one], rw [add_succ], rw [add_succ], rw [← add_assoc], rfl"
  theorem odd_sum (n : MyNat) : osum n = n * n := by
    induction n
    rw [osum_zero]
    rw [mul_zero]
    rfl
    rw [osum_succ]
    rw [ih]
    rw [mul_succ]
    rw [succ_mul]
    rw [mul_comm 2 k]
    rw [mul_two]
    rw [add_one]
    rw [add_succ]
    rw [add_succ]
    rw [← add_assoc]
    rfl

Stage "sum.6" "연습: 다음 네모까지" practice par: 4
  teaches: "방금 손으로 맞춘 식이다. 제곱수를 홀수의 합으로 되돌리면 규칙 카드가 한 칸을 올려 준다."
  hints: "n * n은 방금 얻은 카드의 오른쪽입니다. 카드를 거꾸로 써 보세요."
         "(2단계 힌트: 구현할 때 모범 풀이의 계획을 한두 문장으로)"
         "rw [← odd_sum], rw [← osum_succ], rw [odd_sum], rfl"
  no_card
  theorem next_square (n : MyNat) : n * n + (2 * n + 1) = succ n * succ n := by
    rw [← odd_sum]
    rw [← osum_succ]
    rw [odd_sum]
    rfl

end MyNat

namespace Garden

def World.sum : WorldData where
  id := "sum"
  name := "합"
  requires := List.cons "pow.5" List.nil
  stages := List.cons Stage.«sum.1» <| List.cons Stage.«sum.2» <| List.cons Stage.«sum.3» <|
    List.cons Stage.«sum.4» <| List.cons Stage.«sum.5» <| List.cons Stage.«sum.6» <| List.nil

end Garden
