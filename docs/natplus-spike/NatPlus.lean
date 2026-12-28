module

prelude
public import Garden.World.SubOrder
public import Garden.World.Parity
public import Garden.World.Canopy
import Garden.StageCmd
import Garden.Tactic

/-!
# 자연수+ 시험 판 (docs/NAT-PLUS-DESIGN.md)

자연수 나무의 모든 보스를 깬 손패로 푸는 판의 후보다. 모두 도전 판이고 카드를 주지 않는다.
-/

public section

namespace MyNat

Stage "np.le_mul_self" "제곱은 줄지 않는다" challenge par: 4 difficulty: 1
  teaches: "0 과 다음 수로 나누면 갈래마다 카드 한 장이 맞는다"
  hints: "a가 0일 때와 0이 아닐 때를 따로 보세요."
         "cases a로 나눠요. 0이면 zero_le예요. 다음 수이면 le_mul_of_one_le를 대고, 남는 1 ≤ succ d는 one_le_succ예요."
         "cases a, apply zero_le, apply le_mul_of_one_le, apply one_le_succ"
  no_card
  theorem le_mul_self (a : MyNat) : a ≤ a * a := by
    cases a
    apply zero_le
    apply le_mul_of_one_le
    apply one_le_succ

Stage "np.mul_self_le" "작은 수의 제곱이 작다" challenge par: 4 difficulty: 2
  teaches: "한쪽씩 키워서 가운데 수를 거쳐 간다"
  hints: "a * a에서 b * b로 한 번에 갈 수는 없어요. 가운데에 b * a를 세워 보세요."
         "have에 mul_le_mul_right를 올리고 h와 a를 넣으면 a * a ≤ b * a가 나와요. mul_le_mul_left에 h와 b를 넣으면 b * a ≤ b * b예요. 둘을 le_trans로 이어요."
         "have h2 := mul_le_mul_right h a, have h3 := mul_le_mul_left h b, have h4 := le_trans h2 h3, exact h4"
  no_card
  theorem mul_self_le_mul_self (a b : MyNat) (h : a ≤ b) : a * a ≤ b * b := by
    have h2 := mul_le_mul_right h a
    have h3 := mul_le_mul_left h b
    have h4 := le_trans h2 h3
    exact h4

Stage "np.even_sq_add" "제곱에 저를 더하면 짝수" challenge par: 3 difficulty: 1
  teaches: "묶으면 이웃한 두 수의 곱이다"
  hints: "n ^ 2 + n을 n으로 묶어 보세요."
         "pow_two로 n * n + n을 만들고 mul_succ를 거꾸로 쓰면 n * succ n이에요. 그건 even_mul_succ예요."
         "rw [pow_two], rw [← mul_succ], apply even_mul_succ"
  no_card
  theorem even_sq_add_self (n : MyNat) : 2 ∣ n ^ 2 + n := by
    rw [pow_two]
    rw [← mul_succ]
    apply even_mul_succ

Stage "np.pow_dvd_of_le" "지수가 작으면 약수" challenge par: 5 difficulty: 2
  teaches: "부등식에서 꺼낸 수가 지수로 올라간다"
  hints: "n은 m에 c를 더한 수예요. 그러면 a ^ n은 a ^ m의 몇 배일까요?"
         "obtain으로 c와 hc : m + c = n을 꺼내고 a ^ c를 내놓아요. hc를 거꾸로 써서 n을 m + c로 바꾸면 pow_add가 딱 그 모양이에요."
         "obtain h, use a ^ c, rw [← hc], rw [pow_add], rfl"
  no_card
  use_ops: ["^"]
  theorem pow_dvd_pow_of_le (a m n : MyNat) (h : m ≤ n) : a ^ m ∣ a ^ n := by
    obtain h
    use a ^ c
    rw [← hc]
    rw [pow_add]
    rfl

Stage "np.mul_dvd_mul" "약수끼리 곱하기" challenge par: 9 difficulty: 2
  teaches: "꺼낸 두 수의 곱을 내놓고 네 수의 자리를 맞춘다"
  hints: "b는 a의 c배, n은 m의 d배예요. b * n은 a * m의 몇 배일까요?"
         "obtain 두 번으로 c와 d를 꺼내고 c * d를 내놓아요. hc와 hd를 거꾸로 써서 펼친 다음 mul_assoc, mul_left_comm m c d, ← mul_assoc로 자리를 맞춰요."
         "obtain h1, obtain h2, use c * d, rw [← hc], rw [← hd], rw [mul_assoc], rw [mul_left_comm m c d], rw [← mul_assoc], rfl"
  no_card
  theorem mul_dvd_mul (a b m n : MyNat) (h1 : a ∣ b) (h2 : m ∣ n) : a * m ∣ b * n := by
    obtain h1
    obtain h2
    use c * d
    rw [← hc]
    rw [← hd]
    rw [mul_assoc]
    rw [mul_left_comm m c d]
    rw [← mul_assoc]
    rfl

Stage "np.one_le_pow" "1 이상이면 거듭제곱도" challenge par: 7 difficulty: 2
  teaches: "귀납 단계에서 한 겹 펼치고 귀납 가정에 잇는다"
  hints: "n에 귀납법을 써 보세요. 한 번 더 곱해도 줄지 않아요."
         "0일 때는 pow_zero로 1 ≤ 1이에요. 다음 수일 때는 pow_succ로 펼치고, le_mul_of_one_le에 h와 a ^ k를 넣어서 a ^ k ≤ a ^ k * a를 꺼낸 다음 ih와 le_trans로 이어요."
         "induction n, rw [pow_zero], apply le_refl, rw [pow_succ], have h2 := le_mul_of_one_le h (a ^ k), have h3 := le_trans ih h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem one_le_pow (a n : MyNat) (h : 1 ≤ a) : 1 ≤ a ^ n := by
    induction n
    rw [pow_zero]
    apply le_refl
    rw [pow_succ]
    have h2 := le_mul_of_one_le h (a ^ k)
    have h3 := le_trans ih h2
    exact h3

Stage "np.dvd_pow_of_dvd" "약수는 거듭제곱의 약수" challenge par: 3 difficulty: 1
  teaches: "카드 둘을 have 로 잇는다"
  hints: "b는 b ^ succ n의 약수예요."
         "have에 dvd_pow_succ를 올리고 b와 n을 넣어요. h와 dvd_trans로 이으면 목표예요."
         "have h2 := dvd_pow_succ b n, have h3 := dvd_trans h h2, exact h3"
  no_card
  theorem dvd_pow_of_dvd (a b n : MyNat) (h : a ∣ b) : a ∣ b ^ succ n := by
    have h2 := dvd_pow_succ b n
    have h3 := dvd_trans h h2
    exact h3

Stage "np.sub_le_add" "빼면 작고 더하면 크다" challenge par: 4 difficulty: 1
  teaches: "가운데 수 a 를 거쳐 간다"
  hints: "a - b와 a + b 사이에 a가 있어요."
         "have로 sub_le a b와 le_add_right a b를 꺼내고 le_trans로 이어요."
         "have h1 := sub_le a b, have h2 := le_add_right a b, have h3 := le_trans h1 h2, exact h3"
  no_card
  theorem sub_le_add (a b : MyNat) : a - b ≤ a + b := by
    have h1 := sub_le a b
    have h2 := le_add_right a b
    have h3 := le_trans h1 h2
    exact h3

Stage "np.even_mul_of_or" "하나가 짝수면 곱도 짝수" challenge par: 5 difficulty: 1
  teaches: "갈래마다 다른 카드"
  hints: "어느 쪽이 짝수인지에 따라 쓰는 카드가 달라요."
         "cases h로 갈라요. 2 ∣ a이면 dvd_mul_of_dvd_left, 2 ∣ b이면 dvd_mul_of_dvd_right를 대고 h로 끝내요."
         "cases h, apply dvd_mul_of_dvd_left, exact h, apply dvd_mul_of_dvd_right, exact h"
  no_card
  theorem even_mul_of_or (a b : MyNat) (h : 2 ∣ a ∨ 2 ∣ b) : 2 ∣ a * b := by
    cases h
    apply dvd_mul_of_dvd_left
    exact h
    apply dvd_mul_of_dvd_right
    exact h

Stage "np.succ_le_two_mul" "두 배는 하나 더한 것보다 크다" challenge par: 6 difficulty: 2
  teaches: "두 배를 합으로 펴서 부등식 둘로 나눈다"
  hints: "2 * a는 a + a예요. succ a는 a + 1이고요."
         "mul_comm과 mul_two로 a + a를 만들고 add_one을 거꾸로 써서 왼쪽을 a + 1로 적어요. add_le_add_both를 대면 a ≤ a와 1 ≤ a로 나뉘어요."
         "rw [mul_comm], rw [mul_two], rw [← add_one], apply add_le_add_both, apply le_refl, exact h"
  no_card
  theorem succ_le_two_mul (a : MyNat) (h : 1 ≤ a) : succ a ≤ 2 * a := by
    rw [mul_comm]
    rw [mul_two]
    rw [← add_one]
    apply add_le_add_both
    apply le_refl
    exact h

Stage "np.even_of_even_pow_two" "제곱이 짝수면 저도 짝수" challenge par: 3 difficulty: 1
  teaches: "가정을 카드의 모양으로 펼친다"
  hints: "n ^ 2는 n * n이에요."
         "h에 pow_two를 쓰면 even_of_even_sq의 가정 모양이 돼요."
         "rw [pow_two] at h, apply even_of_even_sq at h, exact h"
  no_card
  theorem even_of_even_pow_two (n : MyNat) (h : 2 ∣ n ^ 2) : 2 ∣ n := by
    rw [pow_two] at h
    apply even_of_even_sq at h
    exact h

Stage "np.pow_le_pow_left" "밑이 크면 거듭제곱도 크다" challenge par: 10 difficulty: 3
  teaches: "귀납 단계에서 곱의 양쪽을 한쪽씩 키운다"
  hints: "n에 귀납법을 써요. a ^ k * a에서 b ^ k * b로 가려면 가운데에 무엇을 세울까요?"
         "0일 때는 pow_zero 두 번에 le_refl이에요. 다음 수일 때는 pow_succ 두 번으로 펼치고, mul_le_mul_right에 ih와 a를, mul_le_mul_left에 h와 b ^ k를 넣어서 le_trans로 이어요."
         "induction n, rw [pow_zero], rw [pow_zero], apply le_refl, rw [pow_succ], rw [pow_succ], have h2 := mul_le_mul_right ih a, have h3 := mul_le_mul_left h (b ^ k), have h4 := le_trans h2 h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem pow_le_pow_left (a b n : MyNat) (h : a ≤ b) : a ^ n ≤ b ^ n := by
    induction n
    rw [pow_zero]
    rw [pow_zero]
    apply le_refl
    rw [pow_succ]
    rw [pow_succ]
    have h2 := mul_le_mul_right ih a
    have h3 := mul_le_mul_left h (b ^ k)
    have h4 := le_trans h2 h3
    exact h4

end MyNat

namespace Garden

def World.np1 : WorldData where
  id := "np1"
  name := "자연수+ 1"
  requires := List.nil
  stages := List.cons Stage.«np.le_mul_self» <| List.cons Stage.«np.mul_self_le» <|
    List.cons Stage.«np.even_sq_add» <| List.cons Stage.«np.pow_dvd_of_le» <|
    List.cons Stage.«np.mul_dvd_mul» <| List.cons Stage.«np.one_le_pow» <|
    List.cons Stage.«np.dvd_pow_of_dvd» <| List.cons Stage.«np.sub_le_add» <|
    List.cons Stage.«np.even_mul_of_or» <| List.cons Stage.«np.succ_le_two_mul» <|
    List.cons Stage.«np.even_of_even_pow_two» <| List.cons Stage.«np.pow_le_pow_left» List.nil

end Garden
