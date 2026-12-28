module

prelude
public import Garden.World.SubOrder
public import Garden.World.Parity
public import Garden.World.Canopy
import Garden.StageCmd
import Garden.Tactic

/-!
# 자연수+ 첫 묶음 (133판. docs/NAT-PLUS-DESIGN.md)

자연수 나무의 보스를 모두 깨면 열린다. 새 규칙 카드도 새 조작도 없고, 본줄기에서 얻은 카드를 섞어 쓴다.
모든 판이 도전 판이고 카드를 주지 않는다. 순서가 없어서 열리면 어느 판이든 고를 수 있다.

난이도는 수의 길이가 아니라 필요한 아이디어로 매긴다:
✦ 는 맞는 카드를 찾아 쓰면 풀리는 판, ✦✦ 는 모양을 한 번 바꾸거나 무엇을 꺼내고 내놓을지 골라야 하는 판,
✦✦✦ 는 식에 보이지 않는 것(가운데에 세울 수, 귀납할 글자, 먼저 만들 사실)을 떠올려야 하는 판이다.
목록은 난이도 순이고, 같은 난이도 안에서는 기준 수 순이다.

값 칩에는 판마다 `^` 를 더한다.
-/

public section

namespace MyNat

Stage "np.dvd_mul_left" "뒤에 곱해져 있어도 약수" challenge par: 2 difficulty: 1
  teaches: "순서를 바꾸면 아는 카드의 모양이다"
  hints: "dvd_mul_right는 a가 앞에 곱해진 모양입니다."
         "mul_comm으로 a * b로 뒤집고 dvd_mul_right를 댑니다."
         "rw [mul_comm], apply dvd_mul_right"
  no_card
  use_ops: ["^"]
  theorem dvd_mul_left (a b : MyNat) : a ∣ b * a := by
    rw [mul_comm]
    apply dvd_mul_right

Stage "np.mul_le_mul_add" "곱하는 수가 크면 곱도 크다" challenge par: 2 difficulty: 1
  teaches: "카드를 목표에 대면 남는 것이 작아진다"
  hints: "양변에 같은 a가 곱해져 있습니다."
         "mul_le_mul_left를 대면 b ≤ b + c가 남고, 그것은 le_add_right입니다."
         "apply mul_le_mul_left, apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem mul_le_mul_add (a b c : MyNat) : a * b ≤ a * (b + c) := by
    apply mul_le_mul_left
    apply le_add_right

Stage "np.even_sq_add_three" "묶으면 아는 짝수" challenge par: 2 difficulty: 1
  teaches: "펼쳐진 식을 묶으면 카드의 모양이다"
  hints: "n으로 묶어 보세요."
         "mul_add를 거꾸로 써서 n * (n + 3)으로 묶으면 even_mul_add_three입니다."
         "rw [← mul_add], apply even_mul_add_three"
  no_card
  use_ops: ["^"]
  theorem even_sq_add_three (n : MyNat) : 2 ∣ n * n + n * 3 := by
    rw [← mul_add]
    apply even_mul_add_three

Stage "np.even_or_add_one" "이웃한 둘 가운데 하나는 짝수" challenge par: 2 difficulty: 1
  teaches: "더하기 1 을 다음 수로 적는다"
  hints: "n + 1은 succ n입니다."
         "add_one으로 적으면 even_or_succ_even입니다."
         "rw [add_one], apply even_or_succ_even"
  no_card
  use_ops: ["^"]
  theorem even_or_add_one (n : MyNat) : 2 ∣ n ∨ 2 ∣ n + 1 := by
    rw [add_one]
    apply even_or_succ_even

Stage "np.two_dvd_two_pow" "2의 거듭제곱은 짝수" challenge par: 2 difficulty: 1
  teaches: "더하기 1 을 다음 수로 적는다"
  hints: "n + 1은 succ n입니다."
         "add_one으로 적으면 dvd_pow_succ입니다."
         "rw [add_one], apply dvd_pow_succ"
  no_card
  use_ops: ["^"]
  theorem two_dvd_two_pow (n : MyNat) : 2 ∣ (2 : MyNat) ^ (n + 1) := by
    rw [add_one]
    apply dvd_pow_succ

Stage "np.even_add_three_mul" "순서를 바꾸면 아는 짝수" challenge par: 2 difficulty: 1
  teaches: "곱의 순서를 바꾸면 카드의 모양이다"
  hints: "even_mul_add_three는 n이 앞에 있는 모양입니다."
         "mul_comm으로 n * (n + 3)으로 뒤집고 even_mul_add_three를 댑니다."
         "rw [mul_comm], apply even_mul_add_three"
  no_card
  use_ops: ["^"]
  theorem even_add_three_mul (n : MyNat) : 2 ∣ (n + 3) * n := by
    rw [mul_comm]
    apply even_mul_add_three

Stage "np.even_sq_add" "제곱에 저를 더하면 짝수" challenge par: 3 difficulty: 1
  teaches: "묶으면 이웃한 두 수의 곱이다"
  hints: "n ^ 2 + n을 n으로 묶어 보세요."
         "pow_two로 n * n + n을 만들고 mul_succ를 거꾸로 쓰면 n * succ n입니다. 그것은 even_mul_succ입니다."
         "rw [pow_two], rw [← mul_succ], apply even_mul_succ"
  no_card
  use_ops: ["^"]
  theorem even_sq_add_self (n : MyNat) : 2 ∣ n ^ 2 + n := by
    rw [pow_two]
    rw [← mul_succ]
    apply even_mul_succ

Stage "np.dvd_pow_of_dvd" "약수는 거듭제곱의 약수" challenge par: 3 difficulty: 1
  teaches: "카드 둘을 have 로 잇는다"
  hints: "b는 b ^ succ n의 약수입니다."
         "have에 dvd_pow_succ를 올리고 b와 n을 넣습니다. h와 dvd_trans로 이으면 목표입니다."
         "have h2 := dvd_pow_succ b n, have h3 := dvd_trans h h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_pow_of_dvd (a b n : MyNat) (h : a ∣ b) : a ∣ b ^ succ n := by
    have h2 := dvd_pow_succ b n
    have h3 := dvd_trans h h2
    exact h3

Stage "np.even_of_even_pow_two" "제곱이 짝수면 저도 짝수" challenge par: 3 difficulty: 1
  teaches: "가정을 카드의 모양으로 펼친다"
  hints: "n ^ 2는 n * n입니다."
         "h에 pow_two를 쓰면 even_of_even_sq의 가정 모양이 됩니다."
         "rw [pow_two] at h, apply even_of_even_sq at h, exact h"
  no_card
  use_ops: ["^"]
  theorem even_of_even_pow_two (n : MyNat) (h : 2 ∣ n ^ 2) : 2 ∣ n := by
    rw [pow_two] at h
    apply even_of_even_sq at h
    exact h

Stage "np.two_mul" "두 배는 두 번 더하기" challenge par: 3 difficulty: 1
  teaches: "곱의 순서를 바꾸면 아는 카드의 모양이다"
  hints: "2가 뒤에 곱해져 있으면 아는 카드가 있습니다."
         "mul_comm으로 a * 2로 뒤집고 mul_two로 펼치면 양변이 같습니다."
         "rw [mul_comm], rw [mul_two], rfl"
  no_card
  use_ops: ["^"]
  theorem two_mul (a : MyNat) : 2 * a = a + a := by
    rw [mul_comm]
    rw [mul_two]
    rfl

Stage "np.le_two_mul" "두 배는 줄지 않는다" challenge par: 3 difficulty: 1
  teaches: "두 배를 합으로 펴면 부등식 카드가 맞는다"
  hints: "2 * a를 a + a로 적어 보세요."
         "mul_comm과 mul_two로 a + a를 만들면 le_add_right입니다."
         "rw [mul_comm], rw [mul_two], apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem le_two_mul (a : MyNat) : a ≤ 2 * a := by
    rw [mul_comm]
    rw [mul_two]
    apply le_add_right

Stage "np.dvd_add_mul" "배수에 배수를 더하면" challenge par: 3 difficulty: 1
  teaches: "합의 약수는 한쪽씩 본다"
  hints: "더하는 두 수가 모두 a의 배수입니다."
         "dvd_add를 대면 목표가 둘로 나뉩니다. 앞의 것은 h이고 뒤의 것은 dvd_mul_right입니다."
         "apply dvd_add, exact h, apply dvd_mul_right"
  no_card
  use_ops: ["^"]
  theorem dvd_add_mul (a b c : MyNat) (h : a ∣ b) : a ∣ b + a * c := by
    apply dvd_add
    exact h
    apply dvd_mul_right

Stage "np.add_left_eq_self" "더해도 그대로면 앞이 0" challenge par: 3 difficulty: 1
  teaches: "가정의 순서를 바꾸면 아는 카드의 모양이다"
  hints: "add_right_eq_self는 a + b = a 모양을 받습니다."
         "h에 add_comm을 써서 b + a = b로 뒤집고 add_right_eq_self에 넣습니다."
         "rw [add_comm] at h, apply add_right_eq_self at h, exact h"
  no_card
  use_ops: ["^"]
  theorem add_left_eq_self (a b : MyNat) (h : a + b = b) : a = 0 := by
    rw [add_comm] at h
    apply add_right_eq_self at h
    exact h

Stage "np.mul_eq_of_le_le" "서로 작거나 같으면 곱도 같다" challenge par: 3 difficulty: 1
  teaches: "부등식 둘에서 등식을 꺼낸다"
  hints: "a ≤ b이고 b ≤ a이면 두 수는 어떤 관계인지 생각하세요."
         "have에 le_antisymm을 올리고 h1, h2를 넣으면 a = b가 나옵니다. 그걸로 바꿔 쓰면 양변이 같습니다."
         "have h3 := le_antisymm h1 h2, rw [h3], rfl"
  no_card
  use_ops: ["^"]
  theorem mul_eq_of_le_le (a b c : MyNat) (h1 : a ≤ b) (h2 : b ≤ a) : a * c = b * c := by
    have h3 := le_antisymm h1 h2
    rw [h3]
    rfl

Stage "np.sub_le_of_le" "빼면 더 작다" challenge par: 3 difficulty: 1
  teaches: "가운데 수를 거쳐 간다"
  hints: "a - c와 b 사이에 a가 있습니다."
         "have로 sub_le a c를 꺼내고 h와 le_trans로 잇습니다."
         "have h2 := sub_le a c, have h3 := le_trans h2 h, exact h3"
  no_card
  use_ops: ["^"]
  theorem sub_le_of_le (a b c : MyNat) (h : a ≤ b) : a - c ≤ b := by
    have h2 := sub_le a c
    have h3 := le_trans h2 h
    exact h3

Stage "np.dvd_sq_of_dvd" "약수는 제곱의 약수" challenge par: 3 difficulty: 1
  teaches: "제곱을 곱으로 펼치면 곱의 카드가 맞는다"
  hints: "b ^ 2는 b * b입니다."
         "pow_two로 펼치고 dvd_mul_of_dvd_left를 대면 a ∣ b가 남습니다."
         "rw [pow_two], apply dvd_mul_of_dvd_left, exact h"
  no_card
  use_ops: ["^"]
  theorem dvd_sq_of_dvd (a b : MyNat) (h : a ∣ b) : a ∣ b ^ 2 := by
    rw [pow_two]
    apply dvd_mul_of_dvd_left
    exact h

Stage "np.even_mul_three" "이웃한 두 수가 곱해져 있으면" challenge par: 3 difficulty: 1
  teaches: "곱의 일부만 짝수여도 된다"
  hints: "n * (n + 1)은 이웃한 두 수의 곱입니다."
         "add_one으로 n + 1을 succ n으로 적고 dvd_mul_of_dvd_left를 대면 even_mul_succ가 남습니다."
         "rw [add_one], apply dvd_mul_of_dvd_left, apply even_mul_succ"
  no_card
  use_ops: ["^"]
  theorem even_mul_three (n m : MyNat) : 2 ∣ n * (n + 1) * m := by
    rw [add_one]
    apply dvd_mul_of_dvd_left
    apply even_mul_succ

Stage "np.dvd_mul_of_dvd_dvd" "약수의 약수는 곱의 약수" challenge par: 3 difficulty: 1
  teaches: "사슬을 잇고 곱으로 넓힌다"
  hints: "a는 c의 약수입니다."
         "dvd_trans로 a ∣ c를 꺼내고, dvd_mul_of_dvd_left를 대서 그걸로 끝냅니다."
         "have h3 := dvd_trans h1 h2, apply dvd_mul_of_dvd_left, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_mul_of_dvd_dvd (a b c d : MyNat) (h1 : a ∣ b) (h2 : b ∣ c) : a ∣ c * d := by
    have h3 := dvd_trans h1 h2
    apply dvd_mul_of_dvd_left
    exact h3

Stage "np.add_le_add_self" "두 번 더해도 순서는 그대로" challenge par: 3 difficulty: 1
  teaches: "합의 부등식은 한쪽씩 본다"
  hints: "양변을 한 쌍씩 견줘 보세요."
         "add_le_add_both를 대면 a ≤ b가 두 번 남습니다."
         "apply add_le_add_both, exact h, exact h"
  no_card
  use_ops: ["^"]
  theorem add_le_add_self (a b : MyNat) (h : a ≤ b) : a + a ≤ b + b := by
    apply add_le_add_both
    exact h
    exact h

Stage "np.dvd_mul_mul" "가운데 낀 약수" challenge par: 3 difficulty: 1
  teaches: "곱의 한쪽만 보면 된다"
  hints: "b는 a * b의 약수이고, a * b는 a * b * c의 약수입니다."
         "dvd_mul_of_dvd_left를 대면 b ∣ a * b가 남습니다. mul_comm으로 뒤집으면 dvd_mul_right입니다."
         "apply dvd_mul_of_dvd_left, rw [mul_comm], apply dvd_mul_right"
  no_card
  use_ops: ["^"]
  theorem dvd_mul_mul (a b c : MyNat) : b ∣ a * b * c := by
    apply dvd_mul_of_dvd_left
    rw [mul_comm]
    apply dvd_mul_right

Stage "np.sq_dvd_cube" "제곱은 세제곱의 약수" challenge par: 3 difficulty: 1
  teaches: "세제곱을 한 겹 펼치면 제곱이 곱해진 모양이다"
  hints: "a ^ 3은 a ^ 2 * a입니다."
         "three_eq_succ_two로 3을 succ 2로 적고 pow_succ로 펼치면 dvd_mul_right입니다."
         "rw [three_eq_succ_two], rw [pow_succ], apply dvd_mul_right"
  no_card
  use_ops: ["^"]
  theorem sq_dvd_cube (a : MyNat) : a ^ 2 ∣ a ^ 3 := by
    rw [three_eq_succ_two]
    rw [pow_succ]
    apply dvd_mul_right

Stage "np.add_sub_sub" "더했다 빼고, 또 빼면" challenge par: 3 difficulty: 1
  teaches: "뺄셈 카드를 차례로 쓴다"
  hints: "a + b - b는 a입니다."
         "add_sub_cancel로 a - a를 만들고 sub_self를 씁니다."
         "rw [add_sub_cancel], rw [sub_self], rfl"
  no_card
  use_ops: ["^"]
  theorem add_sub_sub (a b : MyNat) : a + b - b - a = 0 := by
    rw [add_sub_cancel]
    rw [sub_self]
    rfl

Stage "np.succ_succ_sub" "다음다음 수끼리 빼기" challenge par: 3 difficulty: 1
  teaches: "같은 카드를 두 번 쓴다"
  hints: "양변에서 succ를 하나씩 떼어 낼 수 있습니다."
         "succ_sub_succ를 두 번 쓰면 a - b가 남습니다."
         "rw [succ_sub_succ], rw [succ_sub_succ], rfl"
  no_card
  use_ops: ["^"]
  theorem succ_succ_sub (a b : MyNat) : succ (succ a) - succ (succ b) = a - b := by
    rw [succ_sub_succ]
    rw [succ_sub_succ]
    rfl

Stage "np.pow_mul_two" "지수의 두 배" challenge par: 3 difficulty: 1
  teaches: "지수의 두 배를 합으로 펴면 곱으로 갈라진다"
  hints: "n * 2는 n + n입니다."
         "mul_two로 n + n을 만들고 pow_add로 가릅니다."
         "rw [mul_two], rw [pow_add], rfl"
  no_card
  use_ops: ["^"]
  theorem pow_mul_two (a n : MyNat) : a ^ (n * 2) = a ^ n * a ^ n := by
    rw [mul_two]
    rw [pow_add]
    rfl

Stage "np.le_succ_succ" "두 칸 위까지" challenge par: 3 difficulty: 1
  teaches: "같은 카드를 두 번 댄다"
  hints: "b ≤ succ b ≤ succ (succ b)입니다."
         "le_succ_of_le를 두 번 대면 a ≤ b가 남습니다."
         "apply le_succ_of_le, apply le_succ_of_le, exact h"
  no_card
  use_ops: ["^"]
  theorem le_succ_succ (a b : MyNat) (h : a ≤ b) : a ≤ succ (succ b) := by
    apply le_succ_of_le
    apply le_succ_of_le
    exact h

Stage "np.le_of_le_zero" "0 이하면 무엇보다도 작다" challenge par: 3 difficulty: 1
  teaches: "부등식을 등식으로 바꿔서 쓴다"
  hints: "0보다 작거나 같은 수는 0뿐입니다."
         "le_zero를 h에 대면 a = 0입니다. 바꿔 쓰면 zero_le입니다."
         "apply le_zero at h, rw [h], apply zero_le"
  no_card
  use_ops: ["^"]
  theorem le_of_le_zero (a b : MyNat) (h : a ≤ 0) : a ≤ b := by
    apply le_zero at h
    rw [h]
    apply zero_le

Stage "np.mul_eq_of_add_eq" "앞을 지우고 곱하기" challenge par: 3 difficulty: 1
  teaches: "가정을 지우개 카드로 다듬어서 쓴다"
  hints: "양변에 같은 a가 더해져 있습니다."
         "add_left_cancel을 h에 대면 b = c입니다. 그걸로 바꿔 쓰면 양변이 같습니다."
         "apply add_left_cancel at h, rw [h], rfl"
  no_card
  use_ops: ["^"]
  theorem mul_eq_of_add_eq (a b c d : MyNat) (h : a + b = a + c) : b * d = c * d := by
    apply add_left_cancel at h
    rw [h]
    rfl

Stage "np.two_pow_le_succ" "2의 거듭제곱 한 칸 위" challenge par: 3 difficulty: 1
  teaches: "한 겹 펼치면 두 배이고, 두 배는 합이다"
  hints: "2 ^ succ n은 2 ^ n + 2 ^ n입니다."
         "pow_succ와 mul_two로 펼치면 le_add_right입니다."
         "rw [pow_succ], rw [mul_two], apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem two_pow_le_succ (n : MyNat) : (2 : MyNat) ^ n ≤ 2 ^ succ n := by
    rw [pow_succ]
    rw [mul_two]
    apply le_add_right

Stage "np.pow_dvd_pow_add" "뒤쪽 지수만큼의 거듭제곱" challenge par: 3 difficulty: 1
  teaches: "지수의 합을 곱으로 가르고 순서를 바꾼다"
  hints: "a ^ (m + n)은 a ^ m * a ^ n입니다."
         "pow_add로 가르고 mul_comm으로 뒤집으면 dvd_mul_right입니다."
         "rw [pow_add], rw [mul_comm], apply dvd_mul_right"
  no_card
  use_ops: ["^"]
  theorem pow_dvd_pow_add (a m n : MyNat) : a ^ n ∣ a ^ (m + n) := by
    rw [pow_add]
    rw [mul_comm]
    apply dvd_mul_right

Stage "np.mul_mul_two" "곱의 두 배" challenge par: 3 difficulty: 1
  teaches: "두 배를 합으로 펴고 한쪽의 순서를 바꾼다"
  hints: "a * b * 2는 a * b + a * b입니다."
         "mul_two로 펼치고 mul_comm b a로 오른쪽의 b * a를 a * b로 뒤집습니다."
         "rw [mul_two], rw [mul_comm b a], rfl"
  no_card
  use_ops: ["^"]
  theorem mul_mul_two (a b : MyNat) : a * b * 2 = a * b + b * a := by
    rw [mul_two]
    rw [mul_comm b a]
    rfl

Stage "np.two_sq" "2의 제곱" challenge par: 3 difficulty: 1
  teaches: "제곱을 곱으로, 두 배를 합으로"
  hints: "2 ^ 2는 2 * 2입니다."
         "pow_two로 펼치고 mul_two로 합으로 적습니다."
         "rw [pow_two], rw [mul_two], rfl"
  no_card
  use_ops: ["^"]
  theorem two_sq : (2 : MyNat) ^ 2 = 2 + 2 := by
    rw [pow_two]
    rw [mul_two]
    rfl

Stage "np.succ_le_add_one" "한 칸씩 올려도, 더하기로 적혀 있어도" challenge par: 3 difficulty: 1
  teaches: "더하기 1 을 다음 수로 적는다"
  hints: "b + 1은 succ b입니다."
         "add_one으로 적고 succ_le_succ를 대면 a ≤ b가 남습니다."
         "rw [add_one], apply succ_le_succ, exact h"
  no_card
  use_ops: ["^"]
  theorem succ_le_add_one (a b : MyNat) (h : a ≤ b) : succ a ≤ b + 1 := by
    rw [add_one]
    apply succ_le_succ
    exact h

Stage "np.le_mul_self" "제곱은 줄지 않는다" challenge par: 4 difficulty: 1
  teaches: "0 과 다음 수로 나누면 갈래마다 카드 한 장이 맞는다"
  hints: "a가 0일 때와 0이 아닐 때를 따로 보세요."
         "cases a로 나눕니다. 0이면 zero_le입니다. 다음 수이면 le_mul_of_one_le를 대고, 남는 1 ≤ succ d는 one_le_succ입니다."
         "cases a, apply zero_le, apply le_mul_of_one_le, apply one_le_succ"
  no_card
  use_ops: ["^"]
  theorem le_mul_self (a : MyNat) : a ≤ a * a := by
    cases a
    apply zero_le
    apply le_mul_of_one_le
    apply one_le_succ

Stage "np.sub_le_add" "빼면 작고 더하면 크다" challenge par: 4 difficulty: 1
  teaches: "가운데 수 a 를 거쳐 간다"
  hints: "a - b와 a + b 사이에 a가 있습니다."
         "have로 sub_le a b와 le_add_right a b를 꺼내고 le_trans로 잇습니다."
         "have h := sub_le a b, have h2 := le_add_right a b, have h3 := le_trans h h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem sub_le_add (a b : MyNat) : a - b ≤ a + b := by
    have h := sub_le a b
    have h2 := le_add_right a b
    have h3 := le_trans h h2
    exact h3

Stage "np.sub_sub_self_zero" "빼고 또 빼면" challenge par: 4 difficulty: 1
  teaches: "빼는 순서를 바꾸면 사라지는 것이 보인다"
  hints: "a에서 a를 먼저 빼면 어떻게 되는지 보세요."
         "sub_right_comm으로 a - a - b로 바꾸고 sub_self, zero_sub로 0을 만듭니다."
         "rw [sub_right_comm], rw [sub_self], rw [zero_sub], rfl"
  no_card
  use_ops: ["^"]
  theorem sub_sub_self_zero (a b : MyNat) : a - b - a = 0 := by
    rw [sub_right_comm]
    rw [sub_self]
    rw [zero_sub]
    rfl

Stage "np.mul_eq_zero_of_le_zero" "0 이하면 곱도 0" challenge par: 4 difficulty: 1
  teaches: "부등식을 등식으로 바꿔서 쓴다"
  hints: "0보다 작거나 같은 수는 0뿐입니다."
         "le_zero를 h에 대면 a = 0이 됩니다. 그걸로 바꿔 쓰고 zero_mul을 씁니다."
         "apply le_zero at h, rw [h], rw [zero_mul], rfl"
  no_card
  use_ops: ["^"]
  theorem mul_eq_zero_of_le_zero (a b : MyNat) (h : a ≤ 0) : a * b = 0 := by
    apply le_zero at h
    rw [h]
    rw [zero_mul]
    rfl

Stage "np.sub_add_of_le" "모자라게 빼면 남는 것이 없다" challenge par: 4 difficulty: 1
  teaches: "부등식에서 뺄셈의 값을 꺼낸다"
  hints: "a가 b보다 크지 않으면 a - b는 얼마인지 구하세요."
         "have에 sub_eq_zero_of_le를 올리고 h를 넣으면 a - b = 0이 나옵니다. 바꿔 쓰고 zero_add를 씁니다."
         "have h2 := sub_eq_zero_of_le h, rw [h2], rw [zero_add], rfl"
  no_card
  use_ops: ["^"]
  theorem sub_add_of_le (a b c : MyNat) (h : a ≤ b) : a - b + c = c := by
    have h2 := sub_eq_zero_of_le h
    rw [h2]
    rw [zero_add]
    rfl

Stage "np.even_cube_of_even_sq" "제곱이 짝수면 세제곱도" challenge par: 4 difficulty: 1
  teaches: "세제곱을 한 겹 펼치면 제곱이 보인다"
  hints: "n ^ 3은 n ^ 2 * n입니다."
         "three_eq_succ_two와 pow_succ로 n ^ 2 * n을 만들고 dvd_mul_of_dvd_left를 댑니다."
         "rw [three_eq_succ_two], rw [pow_succ], apply dvd_mul_of_dvd_left, exact h"
  no_card
  use_ops: ["^"]
  theorem even_cube_of_even_sq (n : MyNat) (h : 2 ∣ n ^ 2) : 2 ∣ n ^ 3 := by
    rw [three_eq_succ_two]
    rw [pow_succ]
    apply dvd_mul_of_dvd_left
    exact h

Stage "np.add_add_self" "세 번 더하면 세 배" challenge par: 4 difficulty: 1
  teaches: "숫자를 다음 수로 펼치면 곱이 한 겹씩 벗겨진다"
  hints: "3은 2의 다음 수입니다."
         "three_eq_succ_two로 3을 succ 2로 적고 mul_succ, mul_two로 펼칩니다."
         "rw [three_eq_succ_two], rw [mul_succ], rw [mul_two], rfl"
  no_card
  use_ops: ["^"]
  theorem add_add_self (a : MyNat) : a + a + a = a * 3 := by
    rw [three_eq_succ_two]
    rw [mul_succ]
    rw [mul_two]
    rfl

Stage "np.succ_mul_two" "다음 수의 두 배" challenge par: 4 difficulty: 1
  teaches: "두 배를 합으로 펴고 다음 수 표시를 밖으로 꺼낸다"
  hints: "succ a * 2는 succ a + succ a입니다."
         "mul_two로 펼치고 succ_add, add_succ로 succ를 밖으로 꺼냅니다."
         "rw [mul_two], rw [succ_add], rw [add_succ], rfl"
  no_card
  use_ops: ["^"]
  theorem succ_mul_two (a : MyNat) : succ a * 2 = succ (succ (a + a)) := by
    rw [mul_two]
    rw [succ_add]
    rw [add_succ]
    rfl

Stage "np.mul_eq_zero_of_add" "합이 0이면 곱도 0" challenge par: 4 difficulty: 1
  teaches: "가정에서 a = 0 을 꺼내 쓴다"
  hints: "합이 0이면 앞의 수는 얼마인지 구하세요."
         "eq_zero_of_add_eq_zero를 h에 대면 a = 0입니다. 바꿔 쓰고 zero_mul을 씁니다."
         "apply eq_zero_of_add_eq_zero at h, rw [h], rw [zero_mul], rfl"
  no_card
  use_ops: ["^"]
  theorem mul_eq_zero_of_add (a b c : MyNat) (h : a + b = 0) : a * c = 0 := by
    apply eq_zero_of_add_eq_zero at h
    rw [h]
    rw [zero_mul]
    rfl

Stage "np.add_mul_two" "합의 두 배" challenge par: 4 difficulty: 1
  teaches: "곱을 나눠 주고 두 배를 합으로 편다"
  hints: "(a + b) * 2는 a * 2 + b * 2입니다."
         "add_mul로 나눠 주고 mul_two를 두 번 씁니다."
         "rw [add_mul], rw [mul_two], rw [mul_two], rfl"
  no_card
  use_ops: ["^"]
  theorem add_mul_two (a b : MyNat) : (a + b) * 2 = a + a + (b + b) := by
    rw [add_mul]
    rw [mul_two]
    rw [mul_two]
    rfl

Stage "np.three_le_five" "3은 5보다 작다" challenge par: 4 difficulty: 1
  teaches: "숫자를 다음 수로 펼치면 부등식 카드가 맞는다"
  hints: "5는 3의 다음다음 수입니다."
         "five_eq_succ_four와 four_eq_succ_three로 5를 succ (succ 3)으로 적고 le_succ_of_le, le_succ_self를 댑니다."
         "rw [five_eq_succ_four], rw [four_eq_succ_three], apply le_succ_of_le, apply le_succ_self"
  no_card
  use_ops: ["^"]
  theorem three_le_five : (3 : MyNat) ≤ 5 := by
    rw [five_eq_succ_four]
    rw [four_eq_succ_three]
    apply le_succ_of_le
    apply le_succ_self

Stage "np.even_mul_of_or" "하나가 짝수면 곱도 짝수" challenge par: 5 difficulty: 1
  teaches: "갈래마다 다른 카드"
  hints: "어느 쪽이 짝수인지에 따라 쓰는 카드가 다릅니다."
         "cases h로 가릅니다. 2 ∣ a이면 dvd_mul_of_dvd_left, 2 ∣ b이면 dvd_mul_of_dvd_right를 대고 h로 끝냅니다."
         "cases h, apply dvd_mul_of_dvd_left, exact h, apply dvd_mul_of_dvd_right, exact h"
  no_card
  use_ops: ["^"]
  theorem even_mul_of_or (a b : MyNat) (h : 2 ∣ a ∨ 2 ∣ b) : 2 ∣ a * b := by
    cases h
    apply dvd_mul_of_dvd_left
    exact h
    apply dvd_mul_of_dvd_right
    exact h

Stage "np.even_add_two" "짝수에 2를 더해도 짝수" challenge par: 5 difficulty: 1
  teaches: "합의 약수는 한쪽씩 본다. 2 는 2 의 한 배다"
  hints: "2도 2의 배수입니다."
         "dvd_add를 대고 앞은 h로 끝냅니다. 2 ∣ 2는 1을 내놓고 mul_one으로 맞춥니다."
         "apply dvd_add, exact h, use 1, rw [mul_one], rfl"
  no_card
  use_ops: ["^"]
  theorem even_add_two (a : MyNat) (h : 2 ∣ a) : 2 ∣ a + 2 := by
    apply dvd_add
    exact h
    use 1
    rw [mul_one]
    rfl

Stage "np.anything_of_even_odd" "짝수이면서 홀수이면" challenge par: 2 difficulty: 2
  teaches: "모순인 가정에서는 무엇이든 나온다"
  hints: "a와 succ a가 둘 다 짝수일 수는 없습니다."
         "have에 not_even_and_odd를 올리고 h1, h2를 넣으면 False가 나옵니다. 그러면 contradiction으로 끝납니다."
         "have h3 := not_even_and_odd h1 h2, contradiction"
  no_card
  use_ops: ["^"]
  theorem anything_of_even_odd (a b : MyNat) (h1 : 2 ∣ a) (h2 : 2 ∣ succ a) : 2 ∣ b := by
    have h3 := not_even_and_odd h1 h2
    contradiction

Stage "np.one_le_two_pow_mul" "2의 거듭제곱끼리 곱해도 1 이상" challenge par: 2 difficulty: 2
  teaches: "곱을 거듭제곱 하나로 모은다"
  hints: "2 ^ n * 2 ^ m은 2의 거듭제곱 하나입니다."
         "pow_add를 거꾸로 써서 2 ^ (n + m)으로 모으면 one_le_two_pow입니다."
         "rw [← pow_add], apply one_le_two_pow"
  no_card
  use_ops: ["^"]
  theorem one_le_two_pow_mul (n m : MyNat) : 1 ≤ (2 : MyNat) ^ n * 2 ^ m := by
    rw [← pow_add]
    apply one_le_two_pow

Stage "np.sub_sub_le" "두 번 빼도 원래보다 작다" challenge par: 2 difficulty: 2
  teaches: "두 번 빼기를 한 번 빼기로 모은다"
  hints: "a - b - c는 a - (b + c)입니다."
         "sub_sub로 모으면 sub_le입니다."
         "rw [sub_sub], apply sub_le"
  no_card
  use_ops: ["^"]
  theorem sub_sub_le (a b c : MyNat) : a - b - c ≤ a := by
    rw [sub_sub]
    apply sub_le

Stage "np.sub_add_le_sub" "더 많이 빼면 더 작다" challenge par: 2 difficulty: 2
  teaches: "한 번 빼기를 두 번 빼기로 가른다"
  hints: "a - (b + c)는 a - b에서 c를 더 뺀 수입니다."
         "sub_sub를 거꾸로 써서 a - b - c로 가르면 sub_le입니다."
         "rw [← sub_sub], apply sub_le"
  no_card
  use_ops: ["^"]
  theorem sub_add_le_sub (a b c : MyNat) : a - (b + c) ≤ a - b := by
    rw [← sub_sub]
    apply sub_le

Stage "np.even_or_add_succ" "합이거나 그다음 수가 짝수" challenge par: 2 difficulty: 2
  teaches: "다음 수 표시를 합 밖으로 꺼낸다"
  hints: "a + succ b는 succ (a + b)입니다."
         "add_succ로 succ를 밖으로 꺼내면 even_or_succ_even입니다."
         "rw [add_succ], apply even_or_succ_even"
  no_card
  use_ops: ["^"]
  theorem even_or_add_succ (a b : MyNat) : 2 ∣ a + b ∨ 2 ∣ a + succ b := by
    rw [add_succ]
    apply even_or_succ_even

Stage "np.one_le_mul" "1 이상끼리 곱하면 1 이상" challenge par: 3 difficulty: 2
  teaches: "가운데에 a 를 세운다"
  hints: "1 ≤ a이고, a ≤ a * b입니다."
         "have에 le_mul_of_one_le를 올리고 h2와 a를 넣으면 a ≤ a * b가 나옵니다. h1과 le_trans로 잇습니다."
         "have h3 := le_mul_of_one_le h2 a, have h4 := le_trans h1 h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem one_le_mul (a b : MyNat) (h1 : 1 ≤ a) (h2 : 1 ≤ b) : 1 ≤ a * b := by
    have h3 := le_mul_of_one_le h2 a
    have h4 := le_trans h1 h3
    exact h4

Stage "np.not_lt_of_le" "크면서 작을 수는 없다" challenge par: 3 difficulty: 2
  teaches: "부등식 둘을 이으면 모순인 모양이 나온다"
  hints: "succ a ≤ b이고 b ≤ a이면 succ a ≤ a입니다."
         "le_trans로 h1과 h2를 이으면 succ a ≤ a가 나옵니다. not_succ_le를 대면 False입니다."
         "have h3 := le_trans h1 h2, apply not_succ_le at h3, exact h3"
  no_card
  use_ops: ["^"]
  theorem not_lt_of_le (a b : MyNat) (h1 : succ a ≤ b) (h2 : b ≤ a) : False := by
    have h3 := le_trans h1 h2
    apply not_succ_le at h3
    exact h3

Stage "np.pow_add_self" "지수를 두 번 더하면 제곱" challenge par: 3 difficulty: 2
  teaches: "합을 곱으로 묶으면 지수의 곱 카드가 맞는다"
  hints: "n + n은 n * 2입니다."
         "mul_two를 거꾸로 써서 n * 2로 묶고 pow_mul로 펼칩니다."
         "rw [← mul_two], rw [pow_mul], rfl"
  no_card
  use_ops: ["^"]
  theorem pow_add_self (a n : MyNat) : a ^ (n + n) = (a ^ n) ^ 2 := by
    rw [← mul_two]
    rw [pow_mul]
    rfl

Stage "np.add_sub_of_le" "빼고 다시 더하면, 앞에서" challenge par: 3 difficulty: 2
  teaches: "순서를 바꾼 뒤 등식 카드를 목표에 댄다"
  hints: "sub_add_cancel은 a - b + b 모양입니다."
         "add_comm으로 a - b + b로 뒤집고 sub_add_cancel을 대면 b ≤ a가 남습니다."
         "rw [add_comm], apply sub_add_cancel, exact h"
  no_card
  use_ops: ["^"]
  theorem add_sub_of_le (a b : MyNat) (h : b ≤ a) : b + (a - b) = a := by
    rw [add_comm]
    apply sub_add_cancel
    exact h

Stage "np.dvd_cancel_right" "합과 뒤쪽의 약수이면 앞쪽도" challenge par: 3 difficulty: 2
  teaches: "가정의 순서를 바꿔 카드의 모양에 맞춘다"
  hints: "dvd_cancel은 앞쪽이 배수일 때 뒤쪽을 꺼내 줍니다."
         "h1에 add_comm을 써서 c + b로 뒤집고 dvd_cancel에 h2, h1을 넣습니다."
         "rw [add_comm] at h1, have h3 := dvd_cancel h2 h1, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_cancel_right (a b c : MyNat) (h1 : a ∣ b + c) (h2 : a ∣ c) : a ∣ b := by
    rw [add_comm] at h1
    have h3 := dvd_cancel h2 h1
    exact h3

Stage "np.eq_of_le_cycle" "돌아오는 부등식" challenge par: 3 difficulty: 2
  teaches: "두 개를 이어서 반대쪽 부등식을 만든다"
  hints: "b ≤ c ≤ a이면 b ≤ a입니다."
         "le_trans로 h2와 h3를 이으면 b ≤ a가 나옵니다. h1과 le_antisymm에 넣습니다."
         "have h4 := le_trans h2 h3, have h5 := le_antisymm h1 h4, exact h5"
  no_card
  use_ops: ["^"]
  theorem eq_of_le_cycle (a b c : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) (h3 : c ≤ a) : a = b := by
    have h4 := le_trans h2 h3
    have h5 := le_antisymm h1 h4
    exact h5

Stage "np.even_mul_of_even_sq" "제곱이 짝수면 곱도 짝수" challenge par: 3 difficulty: 2
  teaches: "가정을 먼저 카드로 다듬는다"
  hints: "n * n이 짝수이면 n은 어떤 수인지 생각하세요."
         "even_of_even_sq를 h에 대면 2 ∣ n이 됩니다. dvd_mul_of_dvd_left를 대고 h로 끝냅니다."
         "apply even_of_even_sq at h, apply dvd_mul_of_dvd_left, exact h"
  no_card
  use_ops: ["^"]
  theorem even_mul_of_even_sq (n m : MyNat) (h : 2 ∣ n * n) : 2 ∣ n * m := by
    apply even_of_even_sq at h
    apply dvd_mul_of_dvd_left
    exact h

Stage "np.le_sq_of_one_le" "1 이상이면 제곱이 더 크다" challenge par: 3 difficulty: 2
  teaches: "제곱을 곱으로 펼치면 카드의 모양이다"
  hints: "a ^ 2는 a * a입니다."
         "pow_two로 펼치고 le_mul_of_one_le를 대면 1 ≤ a가 남습니다."
         "rw [pow_two], apply le_mul_of_one_le, exact h"
  no_card
  use_ops: ["^"]
  theorem le_sq_of_one_le (a : MyNat) (h : 1 ≤ a) : a ≤ a ^ 2 := by
    rw [pow_two]
    apply le_mul_of_one_le
    exact h

Stage "np.dvd_mul_add_self" "묶으면 배수" challenge par: 3 difficulty: 2
  teaches: "합을 곱으로 묶으면 곱의 카드가 맞는다"
  hints: "b * c + b를 b로 묶어 보세요."
         "mul_succ를 거꾸로 써서 b * succ c로 묶고 dvd_mul_of_dvd_left를 댑니다."
         "rw [← mul_succ], apply dvd_mul_of_dvd_left, exact h"
  no_card
  use_ops: ["^"]
  theorem dvd_mul_add_self (a b c : MyNat) (h : a ∣ b) : a ∣ b * c + b := by
    rw [← mul_succ]
    apply dvd_mul_of_dvd_left
    exact h

Stage "np.dvd_of_mul_dvd" "곱이 약수면 앞의 수도 약수" challenge par: 3 difficulty: 2
  teaches: "식에 없는 a ∣ a * b 를 꺼내 잇는다"
  hints: "a는 a * b의 약수입니다."
         "have로 dvd_mul_right a b를 꺼내고 h와 dvd_trans로 잇습니다."
         "have h2 := dvd_mul_right a b, have h3 := dvd_trans h2 h, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_of_mul_dvd (a b c : MyNat) (h : a * b ∣ c) : a ∣ c := by
    have h2 := dvd_mul_right a b
    have h3 := dvd_trans h2 h
    exact h3

Stage "np.not_even_add_one" "짝수에 1을 더한 수는 짝수가 아니다" challenge par: 3 difficulty: 2
  teaches: "가정을 카드의 모양으로 적는다"
  hints: "a + 1은 succ a입니다."
         "h2에 add_one을 써서 2 ∣ succ a로 적고 not_even_and_odd에 h1, h2를 넣습니다."
         "rw [add_one] at h2, have h3 := not_even_and_odd h1 h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem not_even_add_one (a : MyNat) (h1 : 2 ∣ a) (h2 : 2 ∣ a + 1) : False := by
    rw [add_one] at h2
    have h3 := not_even_and_odd h1 h2
    exact h3

Stage "np.le_of_le_sub_add" "뺐다 더한 것 이하면" challenge par: 3 difficulty: 2
  teaches: "카드에서 꺼낸 등식으로 가정을 다듬는다"
  hints: "b ≤ a이면 a - b + b는 a입니다."
         "have에 sub_add_cancel을 올리고 h1을 넣으면 a - b + b = a가 나옵니다. 그걸로 h2를 바꿔 쓰면 목표입니다."
         "have h3 := sub_add_cancel h1, rw [h3] at h2, exact h2"
  no_card
  use_ops: ["^"]
  theorem le_of_le_sub_add (a b c : MyNat) (h1 : b ≤ a) (h2 : c ≤ a - b + b) : c ≤ a := by
    have h3 := sub_add_cancel h1
    rw [h3] at h2
    exact h2

Stage "np.le_sub_add_of_le" "뺐다 더하면 큰 쪽" challenge par: 3 difficulty: 2
  teaches: "카드에서 꺼낸 등식으로 목표를 바꾼다"
  hints: "a ≤ b이면 b - a + a는 b입니다."
         "have에 sub_add_cancel을 올리고 h를 넣으면 b - a + a = b가 나옵니다. 바꿔 쓰면 목표가 h입니다."
         "have h2 := sub_add_cancel h, rw [h2], exact h"
  no_card
  use_ops: ["^"]
  theorem le_sub_add_of_le (a b : MyNat) (h : a ≤ b) : a ≤ b - a + a := by
    have h2 := sub_add_cancel h
    rw [h2]
    exact h

Stage "np.pow_dvd_pow_mul" "거듭제곱의 약수, 더 곱해도" challenge par: 3 difficulty: 2
  teaches: "카드에서 약수 관계를 꺼내고 곱으로 넓힌다"
  hints: "a ^ succ n은 b ^ succ n의 약수입니다."
         "have에 pow_dvd_pow를 올리고 h와 succ n을 넣습니다. dvd_mul_of_dvd_left를 대고 그걸로 끝냅니다."
         "have h2 := pow_dvd_pow h (succ n), apply dvd_mul_of_dvd_left, exact h2"
  no_card
  use_ops: ["^"]
  theorem pow_dvd_pow_mul (a b c n : MyNat) (h : a ∣ b) : a ^ succ n ∣ b ^ succ n * c := by
    have h2 := pow_dvd_pow h (succ n)
    apply dvd_mul_of_dvd_left
    exact h2

Stage "np.ne_of_succ_le" "한 칸 위보다 작으면 같을 수 없다" challenge par: 3 difficulty: 2
  teaches: "등식으로 바꿔 쓰면 모순인 모양이 나온다"
  hints: "a가 b와 같다면 succ b ≤ b가 됩니다."
         "h2로 h1의 a를 b로 바꿔 쓰면 succ b ≤ b입니다. not_succ_le를 대면 False입니다."
         "rw [h2] at h1, apply not_succ_le at h1, exact h1"
  no_card
  use_ops: ["^"]
  theorem ne_of_succ_le (a b : MyNat) (h1 : succ a ≤ b) (h2 : a = b) : False := by
    rw [h2] at h1
    apply not_succ_le at h1
    exact h1

Stage "np.anything_of_le_lt" "작으면서 클 때" challenge par: 3 difficulty: 2
  teaches: "부등식 둘을 이어 모순인 가정을 만든다"
  hints: "succ b ≤ a ≤ b이면 succ b ≤ b입니다."
         "le_trans로 h2와 h1을 이으면 succ b ≤ b가 나옵니다. not_succ_le로 False를 만들면 contradiction으로 끝납니다."
         "have h3 := le_trans h2 h1, apply not_succ_le at h3, contradiction"
  no_card
  use_ops: ["^"]
  theorem anything_of_le_lt (a b c d : MyNat) (h1 : a ≤ b) (h2 : succ b ≤ a) : c = d := by
    have h3 := le_trans h2 h1
    apply not_succ_le at h3
    contradiction

Stage "np.eq_zero_of_mul_two" "두 배가 0이면 0" challenge par: 3 difficulty: 2
  teaches: "두 배를 합으로 펴면 아는 카드의 모양이다"
  hints: "a * 2는 a + a입니다."
         "h에 mul_two를 써서 a + a = 0으로 적고 eq_zero_of_add_eq_zero에 넣습니다."
         "rw [mul_two] at h, apply eq_zero_of_add_eq_zero at h, exact h"
  no_card
  use_ops: ["^"]
  theorem eq_zero_of_mul_two (a : MyNat) (h : a * 2 = 0) : a = 0 := by
    rw [mul_two] at h
    apply eq_zero_of_add_eq_zero at h
    exact h

Stage "np.dvd_mul_of_dvd_add" "합에서 지우고 곱으로 넓히기" challenge par: 3 difficulty: 2
  teaches: "지워서 얻은 약수 관계를 곱으로 넓힌다"
  hints: "a가 b + c와 b의 약수이면 c의 약수입니다."
         "have에 dvd_cancel을 올리고 h2, h1을 넣으면 a ∣ c가 나옵니다. dvd_mul_of_dvd_left를 대고 그걸로 끝냅니다."
         "have h3 := dvd_cancel h2 h1, apply dvd_mul_of_dvd_left, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_mul_of_dvd_add (a b c d : MyNat) (h1 : a ∣ b + c) (h2 : a ∣ b) : a ∣ c * d := by
    have h3 := dvd_cancel h2 h1
    apply dvd_mul_of_dvd_left
    exact h3

Stage "np.eq_of_le_of_sub_eq_zero" "크거나 같은데 빼면 0" challenge par: 3 difficulty: 2
  teaches: "뺄셈의 등식을 반대쪽 부등식으로 바꾼다"
  hints: "a - b = 0이면 a ≤ b입니다. 반대쪽 부등식은 이미 있습니다."
         "le_of_sub_eq_zero를 h2에 대면 a ≤ b입니다. h1과 함께 le_antisymm에 넣습니다."
         "apply le_of_sub_eq_zero at h2, have h3 := le_antisymm h2 h1, exact h3"
  no_card
  use_ops: ["^"]
  theorem eq_of_le_of_sub_eq_zero (a b : MyNat) (h1 : b ≤ a) (h2 : a - b = 0) : a = b := by
    apply le_of_sub_eq_zero at h2
    have h3 := le_antisymm h2 h1
    exact h3

Stage "np.sq_dvd_sq" "약수의 제곱은 제곱의 약수" challenge par: 4 difficulty: 2
  teaches: "같은 수의 곱을 제곱으로 보면 거듭제곱의 카드가 맞는다"
  hints: "a * a는 a ^ 2입니다."
         "pow_two를 거꾸로 두 번 써서 a ^ 2 ∣ b ^ 2로 적으면 pow_dvd_pow가 a ∣ b를 묻습니다."
         "rw [← pow_two], rw [← pow_two], apply pow_dvd_pow, exact h"
  no_card
  use_ops: ["^"]
  theorem sq_dvd_sq (a b : MyNat) (h : a ∣ b) : a * a ∣ b * b := by
    rw [← pow_two]
    rw [← pow_two]
    apply pow_dvd_pow
    exact h

Stage "np.succ_le_succ_add" "다음 수끼리, 더 얹어도" challenge par: 4 difficulty: 2
  teaches: "카드 둘에서 꺼낸 부등식을 잇는다"
  hints: "succ a ≤ succ b이고, succ b ≤ succ b + c입니다."
         "have로 succ_le_succ에 h를, le_add_right에 succ b와 c를 넣고 le_trans로 잇습니다."
         "have h2 := succ_le_succ h, have h3 := le_add_right (succ b) c, have h4 := le_trans h2 h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem succ_le_succ_add (a b c : MyNat) (h : a ≤ b) : succ a ≤ succ b + c := by
    have h2 := succ_le_succ h
    have h3 := le_add_right (succ b) c
    have h4 := le_trans h2 h3
    exact h4

Stage "np.one_le_two_pow_add" "2의 거듭제곱에 얹어도 1 이상" challenge par: 4 difficulty: 2
  teaches: "카드 둘에서 꺼낸 부등식을 잇는다"
  hints: "1 ≤ 2 ^ n이고, 2 ^ n ≤ 2 ^ n + a입니다."
         "have로 one_le_two_pow n과 le_add_right (2 ^ n) a를 꺼내고 le_trans로 잇습니다."
         "have h := one_le_two_pow n, have h2 := le_add_right (2 ^ n) a, have h3 := le_trans h h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem one_le_two_pow_add (n a : MyNat) : 1 ≤ (2 : MyNat) ^ n + a := by
    have h := one_le_two_pow n
    have h2 := le_add_right (2 ^ n) a
    have h3 := le_trans h h2
    exact h3

Stage "np.add_sub_add_left" "앞에 같은 수를 더한 뺄셈" challenge par: 4 difficulty: 2
  teaches: "양변의 순서를 바꿔 카드의 모양에 맞춘다"
  hints: "add_sub_add_right는 같은 수가 뒤에 더해진 모양입니다."
         "add_comm b a와 add_comm b c로 b를 뒤로 보내고 add_sub_add_right를 씁니다."
         "rw [add_comm b a], rw [add_comm b c], rw [add_sub_add_right], rfl"
  no_card
  use_ops: ["^"]
  theorem add_sub_add_left (a b c : MyNat) : b + a - (b + c) = a - c := by
    rw [add_comm b a]
    rw [add_comm b c]
    rw [add_sub_add_right]
    rfl

Stage "np.mul_le_mul_add_right" "곱이 크고, 더 얹어도" challenge par: 4 difficulty: 2
  teaches: "카드 둘에서 꺼낸 부등식을 잇는다"
  hints: "a * c ≤ b * c이고, b * c ≤ b * c + d입니다."
         "have로 mul_le_mul_right에 h와 c를, le_add_right에 b * c와 d를 넣고 le_trans로 잇습니다."
         "have h2 := mul_le_mul_right h c, have h3 := le_add_right (b * c) d, have h4 := le_trans h2 h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem mul_le_mul_add_right (a b c d : MyNat) (h : a ≤ b) : a * c ≤ b * c + d := by
    have h2 := mul_le_mul_right h c
    have h3 := le_add_right (b * c) d
    have h4 := le_trans h2 h3
    exact h4

Stage "np.dvd_of_mul_dvd_right" "곱이 약수면 뒤의 수도 약수" challenge par: 4 difficulty: 2
  teaches: "가정의 순서를 바꾼 뒤 카드에서 꺼낸 것과 잇는다"
  hints: "b * a로 적으면 b가 앞에 옵니다."
         "h에 mul_comm을 써서 b * a ∣ c로 뒤집습니다. have로 dvd_mul_right b a를 꺼내고 dvd_trans로 잇습니다."
         "rw [mul_comm] at h, have h2 := dvd_mul_right b a, have h3 := dvd_trans h2 h, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_of_mul_dvd_right (a b c : MyNat) (h : a * b ∣ c) : b ∣ c := by
    rw [mul_comm] at h
    have h2 := dvd_mul_right b a
    have h3 := dvd_trans h2 h
    exact h3

Stage "np.le_add_of_le_le" "이어 가고, 더 얹어도" challenge par: 4 difficulty: 2
  teaches: "부등식 셋을 차례로 잇는다"
  hints: "a ≤ b ≤ c ≤ c + d입니다."
         "le_trans로 h1과 h2를 잇고, le_add_right c d를 꺼내서 한 번 더 잇습니다."
         "have h3 := le_trans h1 h2, have h4 := le_add_right c d, have h5 := le_trans h3 h4, exact h5"
  no_card
  use_ops: ["^"]
  theorem le_add_of_le_le (a b c d : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) : a ≤ c + d := by
    have h3 := le_trans h1 h2
    have h4 := le_add_right c d
    have h5 := le_trans h3 h4
    exact h5

Stage "np.le_of_add_le_left" "앞에 더한 것을 떼어도" challenge par: 4 difficulty: 2
  teaches: "가정의 순서를 바꾸고 가운데 수를 거쳐 간다"
  hints: "a ≤ a + c이고, a + c ≤ b입니다."
         "h에 add_comm을 써서 a + c ≤ b로 뒤집습니다. le_add_right a c를 꺼내서 le_trans로 잇습니다."
         "rw [add_comm] at h, have h2 := le_add_right a c, have h3 := le_trans h2 h, exact h3"
  no_card
  use_ops: ["^"]
  theorem le_of_add_le_left (a b c : MyNat) (h : c + a ≤ b) : a ≤ b := by
    rw [add_comm] at h
    have h2 := le_add_right a c
    have h3 := le_trans h2 h
    exact h3

Stage "np.even_succ_add" "짝수에 홀수를 더하면 홀수" challenge par: 4 difficulty: 2
  teaches: "다음 수 표시를 한쪽에 넣어 준다"
  hints: "succ (a + b)는 a + succ b입니다."
         "add_succ를 거꾸로 써서 a + succ b로 적고 dvd_add를 댑니다."
         "rw [← add_succ], apply dvd_add, exact h1, exact h2"
  no_card
  use_ops: ["^"]
  theorem even_succ_add (a b : MyNat) (h1 : 2 ∣ a) (h2 : 2 ∣ succ b) : 2 ∣ succ (a + b) := by
    rw [← add_succ]
    apply dvd_add
    exact h1
    exact h2

Stage "np.even_sq_add_two_mul" "짝수 둘의 합" challenge par: 4 difficulty: 2
  teaches: "합을 나누고 한쪽은 묶는다"
  hints: "n * n + n도 짝수이고 2 * m도 짝수입니다."
         "dvd_add로 나눕니다. 앞의 것은 mul_succ를 거꾸로 써서 n * succ n으로 묶으면 even_mul_succ이고, 뒤의 것은 dvd_mul_right입니다."
         "apply dvd_add, rw [← mul_succ], apply even_mul_succ, apply dvd_mul_right"
  no_card
  use_ops: ["^"]
  theorem even_sq_add_two_mul (n m : MyNat) : 2 ∣ n * n + n + 2 * m := by
    apply dvd_add
    rw [← mul_succ]
    apply even_mul_succ
    apply dvd_mul_right

Stage "np.one_le_sq" "1 이상이면 제곱도 1 이상" challenge par: 4 difficulty: 2
  teaches: "가운데에 a 를 세운다"
  hints: "1 ≤ a이고, a ≤ a * a입니다."
         "pow_two로 펼칩니다. le_mul_of_one_le에 h와 a를 넣어서 a ≤ a * a를 꺼내고 h와 le_trans로 잇습니다."
         "rw [pow_two], have h2 := le_mul_of_one_le h a, have h3 := le_trans h h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem one_le_sq (a : MyNat) (h : 1 ≤ a) : 1 ≤ a ^ 2 := by
    rw [pow_two]
    have h2 := le_mul_of_one_le h a
    have h3 := le_trans h h2
    exact h3

Stage "np.add_le_add_swap" "엇갈린 합" challenge par: 4 difficulty: 2
  teaches: "한쪽의 순서를 바꿔 짝을 맞춘다"
  hints: "b + d로 적으면 a는 b와, c는 d와 짝이 맞습니다."
         "add_comm d b로 오른쪽을 b + d로 뒤집고 add_le_add_both를 댑니다."
         "rw [add_comm d b], apply add_le_add_both, exact h1, exact h2"
  no_card
  use_ops: ["^"]
  theorem add_le_add_swap (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ d + b := by
    rw [add_comm d b]
    apply add_le_add_both
    exact h1
    exact h2

Stage "np.add_le_add_right_add" "같이 더하고, 더 얹어도" challenge par: 4 difficulty: 2
  teaches: "카드 둘에서 꺼낸 부등식을 잇는다"
  hints: "a + c ≤ b + c이고, b + c ≤ b + c + d입니다."
         "have로 add_le_add_right에 h와 c를, le_add_right에 b + c와 d를 넣고 le_trans로 잇습니다."
         "have h2 := add_le_add_right h c, have h3 := le_add_right (b + c) d, have h4 := le_trans h2 h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem add_le_add_right_add (a b c d : MyNat) (h : a ≤ b) : a + c ≤ b + c + d := by
    have h2 := add_le_add_right h c
    have h3 := le_add_right (b + c) d
    have h4 := le_trans h2 h3
    exact h4

Stage "np.succ_mul_succ_ne_zero" "다음 수끼리의 곱은 0이 아니다" challenge par: 4 difficulty: 2
  teaches: "펼치면 다음 수의 모양이 드러난다"
  hints: "succ a * succ b를 펼치면 맨 바깥이 succ입니다."
         "h를 mul_succ, add_succ로 펼쳐서 다음 수 = 0으로 만들고 succ_ne_zero를 대면 False입니다."
         "rw [mul_succ] at h, rw [add_succ] at h, apply succ_ne_zero at h, exact h"
  no_card
  use_ops: ["^"]
  theorem succ_mul_succ_ne_zero (a b : MyNat) (h : succ a * succ b = 0) : False := by
    rw [mul_succ] at h
    rw [add_succ] at h
    apply succ_ne_zero at h
    exact h

Stage "np.le_add_of_sub_eq_zero" "빼서 0이면 작고, 더 얹어도" challenge par: 4 difficulty: 2
  teaches: "뺄셈의 등식을 부등식으로 바꿔 잇는다"
  hints: "a - b = 0이면 a ≤ b입니다."
         "le_of_sub_eq_zero를 h에 대면 a ≤ b입니다. le_add_right b c를 꺼내서 le_trans로 잇습니다."
         "apply le_of_sub_eq_zero at h, have h2 := le_add_right b c, have h3 := le_trans h h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem le_add_of_sub_eq_zero (a b c : MyNat) (h : a - b = 0) : a ≤ b + c := by
    apply le_of_sub_eq_zero at h
    have h2 := le_add_right b c
    have h3 := le_trans h h2
    exact h3

Stage "np.pow_dvd_of_le" "지수가 작으면 약수" challenge par: 5 difficulty: 2
  teaches: "부등식에서 꺼낸 수가 지수로 올라간다"
  hints: "n은 m에 c를 더한 수입니다. 그러면 a ^ n은 a ^ m의 몇 배인지 구하세요."
         "obtain으로 c와 hc : m + c = n을 꺼내고 a ^ c를 내놓습니다. hc를 거꾸로 써서 n을 m + c로 바꾸면 pow_add가 바로 그 모양입니다."
         "obtain h, use a ^ c, rw [← hc], rw [pow_add], rfl"
  no_card
  use_ops: ["^"]
  theorem pow_dvd_pow_of_le (a m n : MyNat) (h : m ≤ n) : a ^ m ∣ a ^ n := by
    obtain h
    use a ^ c
    rw [← hc]
    rw [pow_add]
    rfl

Stage "np.two_pow_le_two_pow" "지수가 크면 2의 거듭제곱도 크다" challenge par: 5 difficulty: 2
  teaches: "부등식에서 꺼낸 수로 지수를 쪼갠다"
  hints: "n은 m에 c를 더한 수입니다. 2 ^ (m + c)를 펼쳐 보세요."
         "obtain으로 hc : m + c = n을 꺼내고 거꾸로 써서 n을 m + c로 바꿉니다. pow_add로 펼치면 le_mul_of_one_le의 모양이고, 남는 1 ≤ 2 ^ c는 one_le_two_pow입니다."
         "obtain h, rw [← hc], rw [pow_add], apply le_mul_of_one_le, apply one_le_two_pow"
  no_card
  use_ops: ["^"]
  theorem two_pow_le_two_pow (m n : MyNat) (h : m ≤ n) : (2 : MyNat) ^ m ≤ 2 ^ n := by
    obtain h
    rw [← hc]
    rw [pow_add]
    apply le_mul_of_one_le
    apply one_le_two_pow

Stage "np.even_add_of_odd_odd" "홀수 둘을 더하면 짝수" challenge par: 5 difficulty: 2
  teaches: "다음 수 표시를 양변에 하나씩 나눠 준다"
  hints: "succ (succ (a + b))는 succ a + succ b와 같은 수입니다."
         "add_succ와 succ_add를 거꾸로 써서 succ a + succ b로 적고 dvd_add를 댑니다."
         "rw [← add_succ], rw [← succ_add], apply dvd_add, exact h1, exact h2"
  no_card
  use_ops: ["^"]
  theorem even_add_of_odd_odd (a b : MyNat) (h1 : 2 ∣ succ a) (h2 : 2 ∣ succ b) : 2 ∣ succ (succ (a + b)) := by
    rw [← add_succ]
    rw [← succ_add]
    apply dvd_add
    exact h1
    exact h2

Stage "np.mul_dvd_mul_left" "앞에 같은 수를 곱해도 약수" challenge par: 5 difficulty: 2
  teaches: "꺼낸 수를 그대로 내놓고 괄호를 옮긴다"
  hints: "b가 a의 d배라면 c * b는 c * a의 몇 배인지 구하세요."
         "obtain으로 d와 hd : a * d = b를 꺼내고 d를 내놓습니다. hd를 거꾸로 써서 b를 펼치고 mul_assoc로 괄호를 옮깁니다."
         "obtain h, use d, rw [← hd], rw [mul_assoc], rfl"
  no_card
  use_ops: ["^"]
  theorem mul_dvd_mul_left (a b c : MyNat) (h : a ∣ b) : c * a ∣ c * b := by
    obtain h
    use d
    rw [← hd]
    rw [mul_assoc]
    rfl

Stage "np.dvd_sq_add_self" "약수는 제곱 더하기 저의 약수" challenge par: 5 difficulty: 2
  teaches: "합을 나누고 제곱은 곱으로 펼친다"
  hints: "m ^ 2도 m도 n의 배수입니다."
         "dvd_add로 나눕니다. 앞의 것은 pow_two로 펼치고 dvd_mul_of_dvd_left를 댑니다. 둘 다 h로 끝납니다."
         "apply dvd_add, rw [pow_two], apply dvd_mul_of_dvd_left, exact h, exact h"
  no_card
  use_ops: ["^"]
  theorem dvd_sq_add_self (n m : MyNat) (h : n ∣ m) : n ∣ m ^ 2 + m := by
    apply dvd_add
    rw [pow_two]
    apply dvd_mul_of_dvd_left
    exact h
    exact h

Stage "np.even_two_products" "이웃한 수의 곱 둘" challenge par: 5 difficulty: 2
  teaches: "더하기 1 을 다음 수로 적고 합을 나눈다"
  hints: "n * (n + 1)도 m * (m + 1)도 이웃한 두 수의 곱입니다."
         "add_one을 두 번 써서 succ로 적고 dvd_add로 나누면 둘 다 even_mul_succ입니다."
         "rw [add_one], rw [add_one], apply dvd_add, apply even_mul_succ, apply even_mul_succ"
  no_card
  use_ops: ["^"]
  theorem even_two_products (n m : MyNat) : 2 ∣ n * (n + 1) + m * (m + 1) := by
    rw [add_one]
    rw [add_one]
    apply dvd_add
    apply even_mul_succ
    apply even_mul_succ

Stage "np.two_mul_le_add" "두 배는 큰 수 둘의 합 이하" challenge par: 5 difficulty: 2
  teaches: "두 배를 합으로 펴서 한 쌍씩 견준다"
  hints: "2 * a는 a + a입니다."
         "mul_comm과 mul_two로 a + a를 만들고 add_le_add_both를 대면 h가 두 번 남습니다."
         "rw [mul_comm], rw [mul_two], apply add_le_add_both, exact h, exact h"
  no_card
  use_ops: ["^"]
  theorem two_mul_le_add (a b : MyNat) (h : a ≤ b) : 2 * a ≤ b + b := by
    rw [mul_comm]
    rw [mul_two]
    apply add_le_add_both
    exact h
    exact h

Stage "np.le_two_mul_of_le" "큰 수의 두 배보다 작다" challenge par: 5 difficulty: 2
  teaches: "두 배를 합으로 펴고 가운데 수를 거쳐 간다"
  hints: "2 * b는 b + b이고, b ≤ b + b입니다."
         "mul_comm과 mul_two로 b + b를 만듭니다. le_add_right b b를 꺼내서 h와 le_trans로 잇습니다."
         "rw [mul_comm], rw [mul_two], have h2 := le_add_right b b, have h3 := le_trans h h2, exact h3"
  no_card
  use_ops: ["^"]
  theorem le_two_mul_of_le (a b : MyNat) (h : a ≤ b) : a ≤ 2 * b := by
    rw [mul_comm]
    rw [mul_two]
    have h2 := le_add_right b b
    have h3 := le_trans h h2
    exact h3

Stage "np.le_of_add_le_add" "부등식에서 같은 수 지우기" challenge par: 5 difficulty: 2
  teaches: "꺼낸 등식에서 같은 수를 지우개 카드로 지운다"
  hints: "a + c + d = b + c에서 c를 지울 수 있으면 됩니다."
         "obtain으로 d와 hd를 꺼내고 d를 내놓습니다. hd에 add_right_comm을 써서 a + d + c = b + c로 바꾸고 add_right_cancel로 c를 지웁니다."
         "obtain h, use d, rw [add_right_comm] at hd, apply add_right_cancel at hd, exact hd"
  no_card
  use_ops: ["^"]
  theorem le_of_add_le_add (a b c : MyNat) (h : a + c ≤ b + c) : a ≤ b := by
    obtain h
    use d
    rw [add_right_comm] at hd
    apply add_right_cancel at hd
    exact hd

Stage "np.succ_le_two_mul" "두 배는 하나 더한 것보다 크다" challenge par: 6 difficulty: 2
  teaches: "두 배를 합으로 펴서 부등식 둘로 나눈다"
  hints: "2 * a는 a + a입니다. succ a는 a + 1입니다."
         "mul_comm과 mul_two로 a + a를 만들고 add_one을 거꾸로 써서 왼쪽을 a + 1로 적습니다. add_le_add_both를 대면 a ≤ a와 1 ≤ a로 나뉩니다."
         "rw [mul_comm], rw [mul_two], rw [← add_one], apply add_le_add_both, apply le_refl, exact h"
  no_card
  use_ops: ["^"]
  theorem succ_le_two_mul (a : MyNat) (h : 1 ≤ a) : succ a ≤ 2 * a := by
    rw [mul_comm]
    rw [mul_two]
    rw [← add_one]
    apply add_le_add_both
    apply le_refl
    exact h

Stage "np.mul_self_eq_zero" "제곱이 0이면 0" challenge par: 6 difficulty: 2
  teaches: "0 과 다음 수로 나누면 한쪽은 모순이다"
  hints: "a가 다음 수이면 a * a도 다음 수입니다."
         "cases a로 나눕니다. 0이면 rfl입니다. 다음 수이면 h를 mul_succ, add_succ로 펼쳐서 다음 수 = 0으로 만들고 succ_ne_zero로 모순임을 보입니다."
         "cases a, rfl, rw [mul_succ] at h, rw [add_succ] at h, apply succ_ne_zero at h, contradiction"
  no_card
  use_ops: ["^"]
  theorem mul_self_eq_zero (a : MyNat) (h : a * a = 0) : a = 0 := by
    cases a
    rfl
    rw [mul_succ] at h
    rw [add_succ] at h
    apply succ_ne_zero at h
    contradiction

Stage "np.zero_pow_or" "0의 거듭제곱" challenge par: 6 difficulty: 2
  teaches: "지수를 0 과 다음 수로 나눈다"
  hints: "지수가 0일 때만 다릅니다."
         "cases n으로 나눕니다. 0이면 오른쪽이고 rfl입니다. 다음 수이면 왼쪽이고 zero_pow_succ를 씁니다."
         "cases n, right, rfl, left, rw [zero_pow_succ], rfl"
  no_card
  use_ops: ["^"]
  theorem zero_pow_or (n : MyNat) : (0 : MyNat) ^ n = 0 ∨ n = 0 := by
    cases n
    right
    rfl
    left
    rw [zero_pow_succ]
    rfl

Stage "np.le_mul_or" "곱하면 줄지 않거나, 곱한 수가 0" challenge par: 6 difficulty: 2
  teaches: "곱하는 수를 0 과 다음 수로 나눈다"
  hints: "b가 0이 아니면 1 이상입니다."
         "cases b로 나눕니다. 0이면 오른쪽이고 rfl입니다. 다음 수이면 왼쪽에서 le_mul_of_one_le를 대고 one_le_succ로 끝냅니다."
         "cases b, right, rfl, left, apply le_mul_of_one_le, apply one_le_succ"
  no_card
  use_ops: ["^"]
  theorem le_mul_or (a b : MyNat) : a ≤ a * b ∨ b = 0 := by
    cases b
    right
    rfl
    left
    apply le_mul_of_one_le
    apply one_le_succ

Stage "np.one_le_pow" "1 이상이면 거듭제곱도" challenge par: 7 difficulty: 2
  teaches: "귀납 단계에서 한 겹 펼치고 귀납 가정에 잇는다"
  hints: "n에 귀납법을 써 보세요. 한 번 더 곱해도 줄지 않습니다."
         "0일 때는 pow_zero로 1 ≤ 1입니다. 다음 수일 때는 pow_succ로 펼치고, le_mul_of_one_le에 h와 a ^ k를 넣어서 a ^ k ≤ a ^ k * a를 꺼낸 다음 ih와 le_trans로 잇습니다."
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

Stage "np.dvd_pow_or" "거듭제곱의 약수이거나 지수가 0" challenge par: 7 difficulty: 2
  teaches: "지수를 0 과 다음 수로 나눈다"
  hints: "지수가 0이면 b ^ 0은 1이라서 알 수 없습니다."
         "cases n으로 나눕니다. 0이면 오른쪽이고 rfl입니다. 다음 수이면 왼쪽으로 가서 pow_succ로 펼치고 dvd_mul_of_dvd_right를 댑니다."
         "cases n, right, rfl, left, rw [pow_succ], apply dvd_mul_of_dvd_right, exact h"
  no_card
  use_ops: ["^"]
  theorem dvd_pow_or (a b n : MyNat) (h : a ∣ b) : a ∣ b ^ n ∨ n = 0 := by
    cases n
    right
    rfl
    left
    rw [pow_succ]
    apply dvd_mul_of_dvd_right
    exact h

Stage "np.even_succ_succ" "짝수의 다음다음 수" challenge par: 8 difficulty: 2
  teaches: "꺼낸 수의 다음 수를 내놓는다"
  hints: "n이 2의 c배라면 n + 2는 2의 몇 배인지 구하세요."
         "obtain으로 c를 꺼내고 succ c를 내놓습니다. mul_succ와 hc로 n + 2를 만들고, 2를 succ 1로 적어서 add_succ, add_one으로 맞춥니다."
         "obtain h, use succ c, rw [mul_succ], rw [hc], rw [two_eq_succ_one], rw [add_succ], rw [add_one], rfl"
  no_card
  use_ops: ["^"]
  theorem even_succ_succ (n : MyNat) (h : 2 ∣ n) : 2 ∣ succ (succ n) := by
    obtain h
    use succ c
    rw [mul_succ]
    rw [hc]
    rw [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rfl

Stage "np.le_two_pow" "2의 거듭제곱은 지수보다 크다" challenge par: 8 difficulty: 2
  teaches: "귀납 단계에서 두 배를 합으로 펴서 부등식 둘로 나눈다"
  hints: "n에 귀납법을 씁니다. 2 ^ succ k는 2 ^ k + 2 ^ k입니다."
         "0일 때는 zero_le입니다. 다음 수일 때는 pow_succ, mul_two로 펼치고 add_one을 거꾸로 써서 왼쪽을 k + 1로 적습니다. add_le_add_both를 대면 ih와 one_le_two_pow가 남습니다."
         "induction n, apply zero_le, rw [pow_succ], rw [mul_two], rw [← add_one], apply add_le_add_both, exact ih, apply one_le_two_pow"
  no_card
  use_ops: ["^"]
  theorem le_two_pow (n : MyNat) : n ≤ (2 : MyNat) ^ n := by
    induction n
    apply zero_le
    rw [pow_succ]
    rw [mul_two]
    rw [← add_one]
    apply add_le_add_both
    exact ih
    apply one_le_two_pow

Stage "np.mul_dvd_mul" "약수끼리 곱하기" challenge par: 9 difficulty: 2
  teaches: "꺼낸 두 수의 곱을 내놓고 네 수의 자리를 맞춘다"
  hints: "b는 a의 c배, n은 m의 d배입니다. b * n은 a * m의 몇 배인지 구하세요."
         "obtain 두 번으로 c와 d를 꺼내고 c * d를 내놓습니다. hc와 hd를 거꾸로 써서 펼친 다음 mul_assoc, mul_left_comm m c d, ← mul_assoc로 자리를 맞춥니다."
         "obtain h1, obtain h2, use c * d, rw [← hc], rw [← hd], rw [mul_assoc], rw [mul_left_comm m c d], rw [← mul_assoc], rfl"
  no_card
  use_ops: ["^"]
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

Stage "np.sq_dvd_mul" "공통 약수의 제곱은 곱의 약수" challenge par: 10 difficulty: 2
  teaches: "꺼낸 두 수의 곱을 내놓고 네 수의 자리를 맞춘다"
  hints: "b는 a의 d배, c는 a의 e배입니다. b * c는 a * a의 몇 배인지 구하세요."
         "obtain 두 번으로 d와 e를 꺼내고 d * e를 내놓습니다. hd와 he를 거꾸로 써서 펼치고 pow_two로 a * a를 만듭니다. mul_assoc 두 번으로 괄호를 뒤로 모으고 mul_left_comm a d e로 자리를 맞춥니다."
         "obtain h1, obtain h2, use d * e, rw [← hd], rw [← he], rw [pow_two], rw [mul_assoc], rw [mul_assoc], rw [mul_left_comm a d e], rfl"
  no_card
  use_ops: ["^"]
  theorem sq_dvd_mul (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ c) : a ^ 2 ∣ b * c := by
    obtain h1
    obtain h2
    use d * e
    rw [← hd]
    rw [← he]
    rw [pow_two]
    rw [mul_assoc]
    rw [mul_assoc]
    rw [mul_left_comm a d e]
    rfl

Stage "np.dvd_of_dvd_one" "1의 약수는 모든 수의 약수" challenge par: 3 difficulty: 3
  teaches: "수를 1 과의 곱으로 적으면 곱의 카드가 맞는다"
  hints: "b를 1 * b로 적어 보세요."
         "one_mul을 거꾸로 써서 b를 1 * b로 적으면 dvd_mul_of_dvd_left가 a ∣ 1을 묻고, 그것은 h입니다."
         "rw [← one_mul b], apply dvd_mul_of_dvd_left, exact h"
  no_card
  use_ops: ["^"]
  theorem dvd_of_dvd_one (a b : MyNat) (h : a ∣ 1) : a ∣ b := by
    rw [← one_mul b]
    apply dvd_mul_of_dvd_left
    exact h

Stage "np.mul_self_le" "작은 수의 제곱이 작다" challenge par: 4 difficulty: 3
  teaches: "한쪽씩 키워서 가운데 수를 거쳐 간다"
  hints: "a * a에서 b * b로 한 번에 갈 수는 없습니다. 가운데에 b * a를 세워 보세요."
         "have에 mul_le_mul_right를 올리고 h와 a를 넣으면 a * a ≤ b * a가 나옵니다. mul_le_mul_left에 h와 b를 넣으면 b * a ≤ b * b입니다. 둘을 le_trans로 잇습니다."
         "have h2 := mul_le_mul_right h a, have h3 := mul_le_mul_left h b, have h4 := le_trans h2 h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem mul_self_le_mul_self (a b : MyNat) (h : a ≤ b) : a * a ≤ b * b := by
    have h2 := mul_le_mul_right h a
    have h3 := mul_le_mul_left h b
    have h4 := le_trans h2 h3
    exact h4

Stage "np.dvd_one_of_dvd_succ_self" "다음 수까지 나누는 수" challenge par: 4 difficulty: 3
  teaches: "식에 없는 사실 a ∣ a 를 만들어 온다"
  hints: "a는 저 자신의 약수이기도 합니다. 그 사실을 카드로 만드세요."
         "have에 dvd_mul_right를 올리고 a와 1을 넣으면 a ∣ a * 1이 나옵니다. mul_one으로 a ∣ a로 다듬고 dvd_one_of_dvd_succ에 넣습니다."
         "have h2 := dvd_mul_right a 1, rw [mul_one] at h2, have h3 := dvd_one_of_dvd_succ h2 h, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_one_of_dvd_succ_self (a : MyNat) (h : a ∣ succ a) : a ∣ 1 := by
    have h2 := dvd_mul_right a 1
    rw [mul_one] at h2
    have h3 := dvd_one_of_dvd_succ h2 h
    exact h3

Stage "np.dvd_of_dvd_succ_dvd" "이웃한 두 수의 약수는 모든 수의 약수" challenge par: 4 difficulty: 3
  teaches: "1 의 약수임을 꺼내고, 수를 1 과의 곱으로 적는다"
  hints: "b와 succ b를 모두 나누는 수는 1도 나눕니다. 그리고 c는 1 * c입니다."
         "have에 dvd_one_of_dvd_succ를 올리고 h2, h1을 넣으면 a ∣ 1이 나옵니다. one_mul을 거꾸로 써서 c를 1 * c로 적고 dvd_mul_of_dvd_left를 댑니다."
         "have h3 := dvd_one_of_dvd_succ h2 h1, rw [← one_mul c], apply dvd_mul_of_dvd_left, exact h3"
  no_card
  use_ops: ["^"]
  theorem dvd_of_dvd_succ_dvd (a b c : MyNat) (h1 : a ∣ succ b) (h2 : a ∣ b) : a ∣ c := by
    have h3 := dvd_one_of_dvd_succ h2 h1
    rw [← one_mul c]
    apply dvd_mul_of_dvd_left
    exact h3

Stage "np.add_le_of_le_sub" "뺀 것 이하면 더해도 이하" challenge par: 4 difficulty: 3
  teaches: "양변에 같은 수를 더한 부등식을 만들고 뺐다 더한 것을 지운다"
  hints: "c ≤ a - b의 양변에 b를 더해 보세요."
         "have에 add_le_add_right를 올리고 h2와 b를 넣으면 c + b ≤ a - b + b가 나옵니다. sub_add_cancel에 h1을 넣어서 꺼낸 등식으로 오른쪽을 a로 바꿉니다."
         "have h3 := add_le_add_right h2 b, have h4 := sub_add_cancel h1, rw [h4] at h3, exact h3"
  no_card
  use_ops: ["^"]
  theorem add_le_of_le_sub (a b c : MyNat) (h1 : b ≤ a) (h2 : c ≤ a - b) : c + b ≤ a := by
    have h3 := add_le_add_right h2 b
    have h4 := sub_add_cancel h1
    rw [h4] at h3
    exact h3

Stage "np.mul_le_mul_both" "부등식끼리 곱하기" challenge par: 4 difficulty: 3
  teaches: "한쪽씩 키워서 가운데 수를 거쳐 간다"
  hints: "a * c에서 b * d로 한 번에 갈 수는 없습니다. 가운데에 b * c를 세워 보세요."
         "have에 mul_le_mul_right를 올리고 h1과 c를 넣으면 a * c ≤ b * c가 나옵니다. mul_le_mul_left에 h2와 b를 넣으면 b * c ≤ b * d입니다. 둘을 le_trans로 잇습니다."
         "have h3 := mul_le_mul_right h1 c, have h4 := mul_le_mul_left h2 b, have h5 := le_trans h3 h4, exact h5"
  no_card
  use_ops: ["^"]
  theorem mul_le_mul_both (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a * c ≤ b * d := by
    have h3 := mul_le_mul_right h1 c
    have h4 := mul_le_mul_left h2 b
    have h5 := le_trans h3 h4
    exact h5

Stage "np.odd_not_even" "짝수에 1을 더하면 짝수가 아니다" challenge par: 5 difficulty: 3
  teaches: "식에 없는 사실 2 ∣ 2 * a 를 만들어 와서 지운다"
  hints: "2 * a는 짝수입니다. 합에서 그것을 지우면 무엇이 남는지 보세요."
         "have로 dvd_mul_right 2 a를 꺼냅니다. h에 add_comm을 써서 2 * a + 1로 뒤집고 dvd_cancel에 넣으면 2 ∣ 1이 나옵니다. not_even_one이 그것을 막습니다."
         "have h2 := dvd_mul_right 2 a, rw [add_comm] at h, have h3 := dvd_cancel h2 h, apply not_even_one at h3, exact h3"
  no_card
  use_ops: ["^"]
  theorem odd_not_even (a : MyNat) (h : 2 ∣ 1 + 2 * a) : False := by
    have h2 := dvd_mul_right 2 a
    rw [add_comm] at h
    have h3 := dvd_cancel h2 h
    apply not_even_one at h3
    exact h3

Stage "np.le_sub_of_add_le" "더해서 이하면 뺀 것 이하" challenge par: 5 difficulty: 3
  teaches: "부등식에서 수를 꺼내 합으로 적으면 뺄셈이 사라진다"
  hints: "b는 a + c에 d를 더한 수입니다. 그러면 b - c를 계산할 수 있습니다."
         "obtain으로 hd : a + c + d = b를 꺼내고 거꾸로 써서 b를 펼칩니다. add_right_comm으로 c를 맨 뒤로 보내고 add_sub_cancel로 지우면 le_add_right입니다."
         "obtain h, rw [← hd], rw [add_right_comm], rw [add_sub_cancel], apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem le_sub_of_add_le (a b c : MyNat) (h : a + c ≤ b) : a ≤ b - c := by
    obtain h
    rw [← hd]
    rw [add_right_comm]
    rw [add_sub_cancel]
    apply le_add_right

Stage "np.odd_mul_odd" "홀수끼리의 곱은 짝수가 아니다" challenge par: 5 difficulty: 3
  teaches: "짝수인 succ a 를 b 에 곱해서 합에서 지우면 b 가 짝수가 된다"
  hints: "succ a * b는 a * b + b입니다. 둘 다 짝수면 b도 짝수여야 합니다."
         "have에 dvd_mul_of_dvd_left를 올리고 h1과 b를 넣어 2 ∣ succ a * b를 꺼내고 succ_mul로 펼칩니다. dvd_cancel에 h3와 함께 넣으면 2 ∣ b가 나오고, not_even_and_odd가 h2와 부딪칩니다."
         "have h4 := dvd_mul_of_dvd_left h1 b, rw [succ_mul] at h4, have h5 := dvd_cancel h3 h4, have h6 := not_even_and_odd h5 h2, exact h6"
  no_card
  use_ops: ["^"]
  theorem odd_mul_odd (a b : MyNat) (h1 : 2 ∣ succ a) (h2 : 2 ∣ succ b) (h3 : 2 ∣ a * b) : False := by
    have h4 := dvd_mul_of_dvd_left h1 b
    rw [succ_mul] at h4
    have h5 := dvd_cancel h3 h4
    have h6 := not_even_and_odd h5 h2
    exact h6

Stage "np.le_or_succ_le" "반대로도 되거나, 한 칸 위부터이거나" challenge par: 7 difficulty: 3
  teaches: "부등식을 '같거나 한 칸 위'로 갈라 본다"
  hints: "a ≤ b는 a = b이거나 succ a ≤ b입니다."
         "eq_or_succ_le를 h에 대고 cases로 가릅니다. a = b이면 왼쪽에서 바꿔 쓰고 le_refl, 아니면 그대로 오른쪽입니다."
         "apply eq_or_succ_le at h, cases h, left, rw [h], apply le_refl, right, exact h"
  no_card
  use_ops: ["^"]
  theorem le_or_succ_le (a b : MyNat) (h : a ≤ b) : b ≤ a ∨ succ a ≤ b := by
    apply eq_or_succ_le at h
    cases h
    left
    rw [h]
    apply le_refl
    right
    exact h

Stage "np.le_one_or_two_le" "1 이하이거나 2 이상" challenge par: 7 difficulty: 3
  teaches: "식에 없는 갈림길을 카드에서 꺼내고 숫자를 다음 수로 적는다"
  hints: "a ≤ 1이거나 succ 1 ≤ a입니다. 2는 succ 1입니다."
         "have에 le_or_lt를 올리고 a와 1을 넣습니다. cases로 갈라서, 앞은 그대로 왼쪽이고 뒤는 2를 succ 1로 적으면 h입니다."
         "have h := le_or_lt a 1, cases h, left, exact h, right, rw [two_eq_succ_one], exact h"
  no_card
  use_ops: ["^"]
  theorem le_one_or_two_le (a : MyNat) : a ≤ 1 ∨ 2 ≤ a := by
    have h := le_or_lt a 1
    cases h
    left
    exact h
    right
    rw [two_eq_succ_one]
    exact h

Stage "np.sub_eq_zero_or" "어느 한쪽 뺄셈은 0" challenge par: 8 difficulty: 3
  teaches: "식에 없는 부등식을 꺼내 와서 가른다"
  hints: "a와 b 가운데 어느 쪽이 큰지는 모릅니다. 하지만 둘 중 하나입니다."
         "have에 le_total을 올리고 a와 b를 넣습니다. cases로 가르면 갈래마다 sub_eq_zero_of_le가 맞습니다."
         "have h := le_total a b, cases h, left, apply sub_eq_zero_of_le, exact h, right, apply sub_eq_zero_of_le, exact h"
  no_card
  use_ops: ["^"]
  theorem sub_eq_zero_or (a b : MyNat) : a - b = 0 ∨ b - a = 0 := by
    have h := le_total a b
    cases h
    left
    apply sub_eq_zero_of_le
    exact h
    right
    apply sub_eq_zero_of_le
    exact h

Stage "np.sq_add_le_sq_add" "제곱에 저를 더한 것끼리" challenge par: 8 difficulty: 3
  teaches: "합을 한쪽씩 나누고, 곱은 가운데 수를 거쳐 간다"
  hints: "더하는 것끼리 따로 견주면 됩니다. a * a ≤ b * b는 가운데에 b * a를 세워 보세요."
         "pow_two 두 번으로 펼치고 add_le_add_both로 나눕니다. 앞의 것은 mul_le_mul_right에 h와 a를, mul_le_mul_left에 h와 b를 넣어서 le_trans로 잇습니다. 뒤의 것은 h입니다."
         "rw [pow_two], rw [pow_two], apply add_le_add_both, have h2 := mul_le_mul_right h a, have h3 := mul_le_mul_left h b, have h4 := le_trans h2 h3, exact h4, exact h"
  no_card
  use_ops: ["^"]
  theorem sq_add_le_sq_add (a b : MyNat) (h : a ≤ b) : a ^ 2 + a ≤ b ^ 2 + b := by
    rw [pow_two]
    rw [pow_two]
    apply add_le_add_both
    have h2 := mul_le_mul_right h a
    have h3 := mul_le_mul_left h b
    have h4 := le_trans h2 h3
    exact h4
    exact h

Stage "np.mul_le_total" "곱해도 견줄 수 있다" challenge par: 8 difficulty: 3
  teaches: "식에 없는 부등식을 꺼내 와서 가른다"
  hints: "a와 b 가운데 어느 쪽이 큰지는 모릅니다. 하지만 둘 중 하나입니다."
         "have에 le_total을 올리고 a와 b를 넣습니다. cases로 가르면 갈래마다 mul_le_mul_right를 대고 h로 끝냅니다."
         "have h := le_total a b, cases h, left, apply mul_le_mul_right, exact h, right, apply mul_le_mul_right, exact h"
  no_card
  use_ops: ["^"]
  theorem mul_le_total (a b c : MyNat) : a * c ≤ b * c ∨ b * c ≤ a * c := by
    have h := le_total a b
    cases h
    left
    apply mul_le_mul_right
    exact h
    right
    apply mul_le_mul_right
    exact h

Stage "np.even_mul_or" "이웃한 둘 가운데 하나를 곱하면 짝수" challenge par: 8 difficulty: 3
  teaches: "식에 없는 갈림길을 카드에서 꺼내 온다"
  hints: "n과 succ n 가운데 하나는 짝수입니다."
         "have에 even_or_succ_even을 올리고 n을 넣습니다. cases로 가르면 갈래마다 dvd_mul_of_dvd_left를 대고 h로 끝냅니다."
         "have h := even_or_succ_even n, cases h, left, apply dvd_mul_of_dvd_left, exact h, right, apply dvd_mul_of_dvd_left, exact h"
  no_card
  use_ops: ["^"]
  theorem even_mul_or (n m : MyNat) : 2 ∣ n * m ∨ 2 ∣ succ n * m := by
    have h := even_or_succ_even n
    cases h
    left
    apply dvd_mul_of_dvd_left
    exact h
    right
    apply dvd_mul_of_dvd_left
    exact h

Stage "np.one_le_or_mul_zero" "1 이상이거나 곱이 0" challenge par: 8 difficulty: 3
  teaches: "식에 없는 갈림길을 카드에서 꺼내 온다"
  hints: "a는 0이거나 1 이상입니다."
         "have에 eq_zero_or_one_le를 올리고 a를 넣습니다. cases로 갈라서, a = 0이면 오른쪽에서 바꿔 쓰고 zero_mul, 아니면 그대로 왼쪽입니다."
         "have h := eq_zero_or_one_le a, cases h, right, rw [h], rw [zero_mul], rfl, left, exact h"
  no_card
  use_ops: ["^"]
  theorem one_le_or_mul_zero (a b : MyNat) : 1 ≤ a ∨ a * b = 0 := by
    have h := eq_zero_or_one_le a
    cases h
    right
    rw [h]
    rw [zero_mul]
    rfl
    left
    exact h

Stage "np.even_or_of_even_add" "합이 짝수일 때" challenge par: 8 difficulty: 3
  teaches: "b 가 짝수인지 그다음 수가 짝수인지로 가르고, 짝수면 합에서 지운다"
  hints: "b가 짝수면 a도 짝수입니다. 아니면 succ b가 짝수입니다."
         "have로 even_or_succ_even b를 꺼내 cases로 가릅니다. 2 ∣ b이면 h에 add_comm을 써서 b + a로 뒤집고 dvd_cancel로 2 ∣ a를 꺼내 왼쪽입니다. 아니면 그대로 오른쪽입니다."
         "have h2 := even_or_succ_even b, cases h2, rw [add_comm] at h, have h3 := dvd_cancel h2 h, left, exact h3, right, exact h2"
  no_card
  use_ops: ["^"]
  theorem even_or_of_even_add (a b : MyNat) (h : 2 ∣ a + b) : 2 ∣ a ∨ 2 ∣ succ b := by
    have h2 := even_or_succ_even b
    cases h2
    rw [add_comm] at h
    have h3 := dvd_cancel h2 h
    left
    exact h3
    right
    exact h2

Stage "np.sq_add_eq_sq_add_sq" "새내기의 꿈" challenge par: 14 difficulty: 3
  teaches: "(a + b) ^ 2 = a ^ 2 + b ^ 2 이 되려면 a * b 가 0 이어야 한다. 펼쳐서 같은 것을 지운다"
  hints: "(a + b)의 제곱을 a의 제곱 더하기 b의 제곱으로 적는 실수를 '새내기의 꿈'이라고 부릅니다. 이 등식이 정말로 성립한다면, 펼쳤을 때 남는 a * b가 0이어야 합니다."
         "pow_two 세 번으로 가정의 제곱을 곱으로 풀고, mul_add와 add_mul로 왼쪽을 펼칩니다. add_assoc로 묶은 뒤 add_left_cancel로 양변의 a * a를 지웁니다. 남은 식을 b * b + (b * a + a * b) = b * b 꼴로 돌려놓으면 add_right_eq_self와 eq_zero_of_add_eq_zero로 b * a = 0이 나옵니다."
         "rw [pow_two] at h, rw [pow_two] at h, rw [pow_two] at h, rw [mul_add] at h, rw [add_mul] at h, rw [add_mul] at h, rw [add_assoc] at h, apply add_left_cancel at h, rw [← add_assoc] at h, rw [add_comm] at h, apply add_right_eq_self at h, apply eq_zero_of_add_eq_zero at h, rw [mul_comm], exact h"
  no_card
  use_ops: ["^"]
  theorem sq_add_eq_sq_add_sq (a b : MyNat) (h : (a + b) ^ 2 = a ^ 2 + b ^ 2) : a * b = 0 := by
    rw [pow_two] at h
    rw [pow_two] at h
    rw [pow_two] at h
    rw [mul_add] at h
    rw [add_mul] at h
    rw [add_mul] at h
    rw [add_assoc] at h
    apply add_left_cancel at h
    rw [← add_assoc] at h
    rw [add_comm] at h
    apply add_right_eq_self at h
    apply eq_zero_of_add_eq_zero at h
    rw [mul_comm]
    exact h

Stage "np.sub_le_of_le_add" "합 이하면 뺀 것은 나머지 이하" challenge par: 9 difficulty: 4
  teaches: "부등식 둘에서 수를 꺼내 등식으로 다루고 앞을 지운다"
  hints: "b는 a에 d를 더한 수입니다. 그러면 b - a는 d이고, a + d ≤ a + c입니다."
         "obtain으로 hd : a + d = b를 꺼내고 거꾸로 써서 목표와 h2의 b를 펼칩니다. add_sub_cancel_left로 목표가 d ≤ c가 됩니다. h2를 obtain으로 열어 add_assoc와 add_left_cancel로 d + e = c를 만들고 e를 내놓습니다."
         "obtain h1, rw [← hd], rw [add_sub_cancel_left], rw [← hd] at h2, obtain h2, rw [add_assoc] at he, apply add_left_cancel at he, use e, exact he"
  no_card
  use_ops: ["^"]
  theorem sub_le_of_le_add (a b c : MyNat) (h1 : a ≤ b) (h2 : b ≤ a + c) : b - a ≤ c := by
    obtain h1
    rw [← hd]
    rw [add_sub_cancel_left]
    rw [← hd] at h2
    obtain h2
    rw [add_assoc] at he
    apply add_left_cancel at he
    use e
    exact he

Stage "np.two_mul_le_sq" "곱의 두 배는 합의 제곱 이하" challenge par: 9 difficulty: 4
  teaches: "합의 제곱을 다 펼치면 네 덩어리가 되고, 곱이 그 가운데 두 번 나온다"
  hints: "(a + b) ^ 2를 끝까지 펼쳐 보세요. b * a와 a * b가 그 안에 있습니다."
         "pow_two, mul_add, add_mul 두 번으로 오른쪽을 a * a + b * a + (a * b + b * b)로 펼치고 add_le_add_both로 나눕니다. 앞은 mul_comm a b로 b * a로 적고 add_comm으로 뒤집으면 le_add_right입니다. 뒤는 그대로 le_add_right입니다."
         "rw [pow_two], rw [mul_add], rw [add_mul], rw [add_mul], apply add_le_add_both, rw [mul_comm a b], rw [add_comm], apply le_add_right, apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem two_mul_le_sq (a b : MyNat) : a * b + a * b ≤ (a + b) ^ 2 := by
    rw [pow_two]
    rw [mul_add]
    rw [add_mul]
    rw [add_mul]
    apply add_le_add_both
    rw [mul_comm a b]
    rw [add_comm]
    apply le_add_right
    apply le_add_right

Stage "np.even_or_of_even_mul" "곱이 짝수면 하나는 짝수" challenge par: 9 difficulty: 4
  teaches: "a 가 짝수가 아니면 succ a 가 짝수다. 그것을 b 에 곱해서 합에서 지운다"
  hints: "a가 짝수면 끝입니다. 아니라면 succ a가 짝수이고, succ a * b는 a * b + b입니다."
         "have로 even_or_succ_even a를 꺼내 cases로 가릅니다. 2 ∣ a이면 왼쪽입니다. 2 ∣ succ a이면 오른쪽으로 가서, dvd_mul_of_dvd_left에 b를 넣어 2 ∣ succ a * b를 꺼내고 succ_mul로 a * b + b로 펼칩니다. dvd_cancel에 h와 함께 넣으면 2 ∣ b입니다."
         "have h2 := even_or_succ_even a, cases h2, left, exact h2, right, have h3 := dvd_mul_of_dvd_left h2 b, rw [succ_mul] at h3, have h4 := dvd_cancel h h3, exact h4"
  no_card
  use_ops: ["^"]
  theorem even_or_of_even_mul (a b : MyNat) (h : 2 ∣ a * b) : 2 ∣ a ∨ 2 ∣ b := by
    have h2 := even_or_succ_even a
    cases h2
    left
    exact h2
    right
    have h3 := dvd_mul_of_dvd_left h2 b
    rw [succ_mul] at h3
    have h4 := dvd_cancel h h3
    exact h4

Stage "np.pow_le_pow_left" "밑이 크면 거듭제곱도 크다" challenge par: 10 difficulty: 4
  teaches: "귀납 단계에서 곱의 양변을 한쪽씩 키운다"
  hints: "n에 귀납법을 씁니다. a ^ k * a에서 b ^ k * b로 가려면 가운데에 무엇을 세울지 정하세요."
         "0일 때는 pow_zero 두 번에 le_refl입니다. 다음 수일 때는 pow_succ 두 번으로 펼치고, mul_le_mul_right에 ih와 a를, mul_le_mul_left에 h와 b ^ k를 넣어서 le_trans로 잇습니다."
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

Stage "np.sub_add_sub_cancel" "징검다리 뺄셈" challenge par: 10 difficulty: 4
  teaches: "부등식 둘에서 수를 꺼내 모든 수를 합으로 적으면 뺄셈이 하나씩 사라진다"
  hints: "뺄셈을 그대로 다루기는 어렵습니다. b는 c에 얼마를 더한 수이고, a는 b에 얼마를 더한 수입니다."
         "obtain 두 번으로 hd : c + d = b와 he : b + e = a를 꺼내고 거꾸로 써서 a와 b를 펼칩니다. add_sub_cancel_left를 두 번 쓰면 왼쪽이 e + d가 됩니다. 오른쪽은 add_assoc로 괄호를 옮긴 다음 add_sub_cancel_left로 d + e를 만들고, add_comm으로 맞춥니다."
         "obtain h1, obtain h2, rw [← he], rw [← hd], rw [add_sub_cancel_left], rw [add_sub_cancel_left], rw [add_assoc], rw [add_sub_cancel_left], rw [add_comm], rfl"
  no_card
  use_ops: ["^"]
  theorem sub_add_sub_cancel (a b c : MyNat) (h1 : c ≤ b) (h2 : b ≤ a) : a - b + (b - c) = a - c := by
    obtain h1
    obtain h2
    rw [← he]
    rw [← hd]
    rw [add_sub_cancel_left]
    rw [add_sub_cancel_left]
    rw [add_assoc]
    rw [add_sub_cancel_left]
    rw [add_comm]
    rfl

Stage "np.sq_add_sq_le" "제곱의 합은 합의 제곱 이하" challenge par: 10 difficulty: 3
  teaches: "합의 제곱을 다 펼치면 네 덩어리가 되고, 그 가운데 둘이 왼쪽에 있다"
  hints: "(a + b) ^ 2를 끝까지 펼쳐 보세요. a * a와 b * b가 그 안에 있습니다."
         "pow_two 세 번으로 제곱을 곱으로 적고 mul_add, add_mul 두 번으로 오른쪽을 a * a + b * a + (a * b + b * b)로 펼칩니다. add_le_add_both로 나누면 앞은 le_add_right이고, 뒤는 add_comm으로 뒤집으면 le_add_right입니다."
         "rw [pow_two], rw [pow_two], rw [pow_two], rw [mul_add], rw [add_mul], rw [add_mul], apply add_le_add_both, apply le_add_right, rw [add_comm], apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem sq_add_sq_le (a b : MyNat) : a ^ 2 + b ^ 2 ≤ (a + b) ^ 2 := by
    rw [pow_two]
    rw [pow_two]
    rw [pow_two]
    rw [mul_add]
    rw [add_mul]
    rw [add_mul]
    apply add_le_add_both
    apply le_add_right
    rw [add_comm]
    apply le_add_right

Stage "np.le_of_mul_le_mul" "곱셈에서 부등식 지우기" challenge par: 12 difficulty: 4
  teaches: "반대라고 치면 모순인 부등식이 나온다"
  hints: "a ≤ b가 아니라면 succ b ≤ a입니다. 그 양변에 succ c를 곱해 보세요."
         "have로 le_or_lt a b를 꺼내 cases로 가릅니다. a ≤ b이면 그대로입니다. succ b ≤ a이면 mul_le_mul_right에 succ c를 넣고 h와 le_trans로 이어서 succ b * succ c ≤ b * succ c를 만듭니다. succ_mul로 펼치고 obtain으로 등식을 꺼낸 다음 add_assoc, add_right_eq_self, succ_add로 다음 수 = 0을 만들면 succ_ne_zero가 막습니다."
         "have h2 := le_or_lt a b, cases h2, exact h2, have h3 := mul_le_mul_right h2 (succ c), have h4 := le_trans h3 h, rw [succ_mul] at h4, obtain h4, rw [add_assoc] at hd, apply add_right_eq_self at hd, rw [succ_add] at hd, apply succ_ne_zero at hd, contradiction"
  no_card
  use_ops: ["^"]
  theorem le_of_mul_le_mul (a b c : MyNat) (h : a * succ c ≤ b * succ c) : a ≤ b := by
    have h2 := le_or_lt a b
    cases h2
    exact h2
    have h3 := mul_le_mul_right h2 (succ c)
    have h4 := le_trans h3 h
    rw [succ_mul] at h4
    obtain h4
    rw [add_assoc] at hd
    apply add_right_eq_self at hd
    rw [succ_add] at hd
    apply succ_ne_zero at hd
    contradiction

Stage "np.sub_le_sub_left" "더 많이 빼면 더 적게 남는다" challenge par: 14 difficulty: 4
  teaches: "빼는 수가 큰지 작은지로 가르고, 작은 쪽에서는 모든 수를 합으로 적는다"
  hints: "c가 b보다 작거나 같으면 c - b는 0입니다. 아니면 c는 b에 얼마를 더한 수입니다."
         "have로 le_total c b를 꺼내 cases로 가릅니다. c ≤ b이면 sub_eq_zero_of_le로 왼쪽을 0으로 만들고 zero_le입니다. b ≤ c이면 obtain 두 번으로 hd : a + d = b와 he : b + e = c를 꺼내 거꾸로 써서 펼칩니다. add_sub_cancel_left로 왼쪽이 e가 되고, 오른쪽은 add_assoc와 add_sub_cancel_left로 d + e가 됩니다. add_comm으로 뒤집으면 le_add_right입니다."
         "have h2 := le_total c b, cases h2, have h3 := sub_eq_zero_of_le h2, rw [h3], apply zero_le, obtain h, obtain h2, rw [← he], rw [← hd], rw [add_sub_cancel_left], rw [add_assoc], rw [add_sub_cancel_left], rw [add_comm], apply le_add_right"
  no_card
  use_ops: ["^"]
  theorem sub_le_sub_left (a b c : MyNat) (h : a ≤ b) : c - b ≤ c - a := by
    have h2 := le_total c b
    cases h2
    have h3 := sub_eq_zero_of_le h2
    rw [h3]
    apply zero_le
    obtain h
    obtain h2
    rw [← he]
    rw [← hd]
    rw [add_sub_cancel_left]
    rw [add_assoc]
    rw [add_sub_cancel_left]
    rw [add_comm]
    apply le_add_right

Stage "np.rearrangement" "재배열 부등식" challenge par: 14 difficulty: 4
  teaches: "큰 수끼리, 작은 수끼리 곱해서 더한 쪽이 엇갈려 곱한 쪽보다 크다. 차이는 e * f 다"
  hints: "a ≤ b, c ≤ d일 때 작은 수끼리, 큰 수끼리 짝지어 곱한 a * c + b * d는 엇갈려 곱한 a * d + b * c보다 작지 않습니다. b를 a + e로, d를 c + f로 적으면 두 식의 차이가 보입니다."
         "obtain 두 번으로 e와 f를 꺼내고 b와 d를 바꿔 씁니다. use에 e * f를 내놓고 mul_add와 add_mul로 모두 펼치면, 양변은 더하는 차례만 다릅니다. add_assoc와 add_left_comm으로 맞춥니다."
         "obtain h, obtain h2, rw [← he], rw [← hf], use e * f, rw [mul_add], rw [add_mul], rw [add_mul], rw [mul_add], rw [mul_add], rw [add_assoc], rw [add_assoc (a * c) (e * c) (e * f)], rw [add_left_comm], rfl"
  no_card
  use_ops: ["^"]
  theorem rearrangement (a b c d : MyNat) (h : a ≤ b) (h2 : c ≤ d) : a * d + b * c ≤ a * c + b * d := by
    obtain h
    obtain h2
    rw [← he]
    rw [← hf]
    use e * f
    rw [mul_add]
    rw [add_mul]
    rw [add_mul]
    rw [mul_add]
    rw [mul_add]
    rw [add_assoc]
    rw [add_assoc (a * c) (e * c) (e * f)]
    rw [add_left_comm]
    rfl

Stage "np.le_of_sq_le_sq" "제곱이 작으면 저도 작다" challenge par: 17 difficulty: 4
  teaches: "반대라고 치고 제곱끼리의 부등식을 거꾸로 만들어 부딪친다"
  hints: "a ≤ b가 아니라면 succ b ≤ a입니다. 그러면 succ b * succ b ≤ a * a일 것입니다."
         "have로 le_or_lt a b를 꺼내 cases로 가릅니다. succ b ≤ a이면 mul_le_mul_right와 mul_le_mul_left로 succ b * succ b ≤ a * a를 만들고 h와 이어서 succ b * succ b ≤ b * b를 얻습니다. succ_mul, mul_succ로 펼치고 obtain으로 등식을 꺼낸 다음 add_assoc 두 번, add_right_eq_self, succ_add, add_succ로 다음 수 = 0을 만듭니다."
         "have h2 := le_or_lt a b, cases h2, exact h2, have h3 := mul_le_mul_right h2 a, have h4 := mul_le_mul_left h2 (succ b), have h5 := le_trans h4 h3, have h6 := le_trans h5 h, rw [succ_mul] at h6, rw [mul_succ] at h6, obtain h6, rw [add_assoc] at hc, rw [add_assoc] at hc, apply add_right_eq_self at hc, rw [succ_add] at hc, rw [add_succ] at hc, apply succ_ne_zero at hc, contradiction"
  no_card
  use_ops: ["^"]
  theorem le_of_sq_le_sq (a b : MyNat) (h : a * a ≤ b * b) : a ≤ b := by
    have h2 := le_or_lt a b
    cases h2
    exact h2
    have h3 := mul_le_mul_right h2 a
    have h4 := mul_le_mul_left h2 (succ b)
    have h5 := le_trans h4 h3
    have h6 := le_trans h5 h
    rw [succ_mul] at h6
    rw [mul_succ] at h6
    obtain h6
    rw [add_assoc] at hc
    rw [add_assoc] at hc
    apply add_right_eq_self at hc
    rw [succ_add] at hc
    rw [add_succ] at hc
    apply succ_ne_zero at hc
    contradiction

Stage "np.two_mul_le_sq_add_sq" "산술·기하 평균 부등식" challenge par: 29 difficulty: 5
  teaches: "두 수 가운데 큰 쪽을 작은 쪽 + c 로 적으면, 양변의 차이가 정확히 c * c 다"
  hints: "두 수의 산술 평균은 기하 평균보다 작지 않습니다. 제곱해서 자연수의 식으로 적으면 2 * (a * b) ≤ a * a + b * b입니다. a와 b 가운데 어느 쪽이 큰지 모르므로 두 경우로 가릅니다. 큰 쪽을 작은 쪽 + c로 적으면 오른쪽이 왼쪽보다 정확히 c * c만큼 큽니다."
         "have로 le_total a b를 꺼내 cases로 가릅니다. 갈래마다 obtain으로 c를 꺼내 큰 수를 바꿔 쓰고, use에 c * c를 내놓으면 등식이 남습니다. mul_comm과 mul_two로 2배를 같은 것 두 번의 합으로 풀고, add_mul과 mul_add로 모두 펼친 다음 더하는 차례를 맞춥니다. 온실에서 \"(a + c) * (a + c)를 펼친 식\"을 정리로 만들어 오면 풀이가 훨씬 짧아집니다."
         "have h := le_total a b, cases h, obtain h, rw [← hc], use c * c, rw [mul_comm], rw [mul_two], rw [add_mul], rw [mul_add], rw [mul_add], rw [mul_comm c a], rw [add_assoc], rw [add_assoc], rw [add_left_comm (a * c) (a * a + a * c) (c * c)], rfl, obtain h, rw [← hc], use c * c, rw [mul_comm], rw [mul_two], rw [add_mul], rw [mul_add], rw [add_mul], rw [add_mul], rw [mul_comm b c], rw [add_right_comm (b * b + c * b) (c * b + c * c) (b * b)], rw [← add_assoc], rw [add_assoc], rfl"
  no_card
  use_ops: ["^"]
  theorem two_mul_le_sq_add_sq (a b : MyNat) : 2 * (a * b) ≤ a * a + b * b := by
    have h := le_total a b
    cases h
    obtain h
    rw [← hc]
    use c * c
    rw [mul_comm]
    rw [mul_two]
    rw [add_mul]
    rw [mul_add]
    rw [mul_add]
    rw [mul_comm c a]
    rw [add_assoc]
    rw [add_assoc]
    rw [add_left_comm (a * c) (a * a + a * c) (c * c)]
    rfl
    obtain h
    rw [← hc]
    use c * c
    rw [mul_comm]
    rw [mul_two]
    rw [add_mul]
    rw [mul_add]
    rw [add_mul]
    rw [add_mul]
    rw [mul_comm b c]
    rw [add_right_comm (b * b + c * b) (c * b + c * c) (b * b)]
    rw [← add_assoc]
    rw [add_assoc]
    rfl

Stage "np.sqrt_two" "√2는 무리수" challenge par: 89 difficulty: 5
  teaches: "해가 있으면 더 작은 해가 있다는 것을 귀납법으로 밀어붙인다 (무한 강하법)"
  hints: "a * a = 2 * (b * b)이면 a * a가 짝수이니 a도 짝수입니다. a를 2 * c로 바꾸면 b * b = 2 * (c * c)가 되어 b도 짝수이고, b를 2 * e로 바꾸면 c * c = 2 * (e * e)입니다. 같은 식을 만족하는 더 작은 수 c가 나온 것입니다. n에 대한 귀납법으로 n 이하의 모든 a를 한꺼번에 다룹니다."
         "induction n으로 시작하고 intro로 a, b와 두 가정을 꺼냅니다. dvd_mul_right와 even_of_even_sq로 2 * c = a를 얻고, le_or_lt c k로 갈라 c ≤ k를 얻습니다. succ k ≤ c인 쪽은 2 * c ≤ succ k와 이어서 모순으로 끝냅니다. 식의 a를 2 * c로 바꾸고 양쪽에서 2를 지우면 b도 짝수이고, 한 번 더 지우면 c * c = 2 * (e * e)입니다. 마지막에 have로 ih에 c ≤ k와 이 식을 넣으면 c = 0이 나오고 a = 2 * 0 = 0입니다. 온실에서 \"2 * x = 2 * y이면 x = y\"와 \"2 * c ≤ succ k이면 c ≤ k\"를 정리로 만들어 오면 풀이가 훨씬 짧아집니다."
         "induction n, intro, intro, intro, intro, apply le_zero at h, exact h, intro, intro, intro, intro, have h3 := dvd_mul_right 2 (b * b), rw [← h2] at h3, apply even_of_even_sq at h3, obtain h3, rw [← hc] at h, have h3 := le_or_lt c k, cases h3, rw [← hc] at h2, rw [mul_left_comm] at h2, have h4 := le_or_lt ((2 * c) * c) (b * b), cases h4, obtain h4, rw [← hd] at h2, rw [mul_add] at h2, apply eq_symm at h2, apply add_right_eq_self at h2, rw [mul_comm] at h2, rw [mul_two] at h2, apply eq_zero_of_add_eq_zero at h2, rw [h2] at hd, rw [add_zero] at hd, have h4 := dvd_mul_right 2 (c * c), rw [← mul_assoc] at h4, rw [hd] at h4, apply even_of_even_sq at h4, obtain h4, rw [← he] at hd, rw [mul_left_comm] at hd, rw [mul_assoc] at hd, have h4 := le_or_lt (c * c) ((2 * e) * e), cases h4, obtain h4, rw [← hf] at hd, rw [mul_add] at hd, apply eq_symm at hd, apply add_right_eq_self at hd, rw [mul_comm] at hd, rw [mul_two] at hd, apply eq_zero_of_add_eq_zero at hd, rw [hd] at hf, rw [add_zero] at hf, rw [mul_assoc] at hf, have h4 := ih h3 hf, rw [← hc], rw [h4], rw [mul_zero], rfl, obtain h4, rw [← hf] at hd, rw [mul_add] at hd, rw [mul_succ] at hd, rw [add_assoc] at hd, apply add_right_eq_self at hd, apply eq_zero_of_add_eq_zero at hd, rw [two_eq_succ_one] at hd, apply succ_ne_zero at hd, contradiction, obtain h4, rw [← hd] at h2, rw [mul_add] at h2, rw [mul_succ] at h2, rw [add_assoc] at h2, apply add_right_eq_self at h2, apply eq_zero_of_add_eq_zero at h2, rw [two_eq_succ_one] at h2, apply succ_ne_zero at h2, contradiction, have h4 := le_trans h h3, rw [mul_comm] at h4, rw [mul_two] at h4, obtain h4, rw [add_assoc] at hd, apply add_right_eq_self at hd, apply eq_zero_of_add_eq_zero at hd, rw [hd] at h3, apply le_zero at h3, apply succ_ne_zero at h3, contradiction"
  no_card
  use_ops: ["^"]
  opens: 1
  theorem sqrt_two (n : MyNat) : ∀ a b : MyNat, a ≤ n → a * a = 2 * (b * b) → a = 0 := by
    induction n
    intro
    intro
    intro
    intro
    apply le_zero at h
    exact h
    intro
    intro
    intro
    intro
    have h3 := dvd_mul_right 2 (b * b)
    rw [← h2] at h3
    apply even_of_even_sq at h3
    obtain h3
    rw [← hc] at h
    have h3 := le_or_lt c k
    cases h3
    rw [← hc] at h2
    rw [mul_left_comm] at h2
    have h4 := le_or_lt ((2 * c) * c) (b * b)
    cases h4
    obtain h4
    rw [← hd] at h2
    rw [mul_add] at h2
    apply eq_symm at h2
    apply add_right_eq_self at h2
    rw [mul_comm] at h2
    rw [mul_two] at h2
    apply eq_zero_of_add_eq_zero at h2
    rw [h2] at hd
    rw [add_zero] at hd
    have h4 := dvd_mul_right 2 (c * c)
    rw [← mul_assoc] at h4
    rw [hd] at h4
    apply even_of_even_sq at h4
    obtain h4
    rw [← he] at hd
    rw [mul_left_comm] at hd
    rw [mul_assoc] at hd
    have h4 := le_or_lt (c * c) ((2 * e) * e)
    cases h4
    obtain h4
    rw [← hf] at hd
    rw [mul_add] at hd
    apply eq_symm at hd
    apply add_right_eq_self at hd
    rw [mul_comm] at hd
    rw [mul_two] at hd
    apply eq_zero_of_add_eq_zero at hd
    rw [hd] at hf
    rw [add_zero] at hf
    rw [mul_assoc] at hf
    have h4 := ih h3 hf
    rw [← hc]
    rw [h4]
    rw [mul_zero]
    rfl
    obtain h4
    rw [← hf] at hd
    rw [mul_add] at hd
    rw [mul_succ] at hd
    rw [add_assoc] at hd
    apply add_right_eq_self at hd
    apply eq_zero_of_add_eq_zero at hd
    rw [two_eq_succ_one] at hd
    apply succ_ne_zero at hd
    contradiction
    obtain h4
    rw [← hd] at h2
    rw [mul_add] at h2
    rw [mul_succ] at h2
    rw [add_assoc] at h2
    apply add_right_eq_self at h2
    apply eq_zero_of_add_eq_zero at h2
    rw [two_eq_succ_one] at h2
    apply succ_ne_zero at h2
    contradiction
    have h4 := le_trans h h3
    rw [mul_comm] at h4
    rw [mul_two] at h4
    obtain h4
    rw [add_assoc] at hd
    apply add_right_eq_self at hd
    apply eq_zero_of_add_eq_zero at hd
    rw [hd] at h3
    apply le_zero at h3
    apply succ_ne_zero at h3
    contradiction

end MyNat

namespace Garden

def World.np1 : WorldData where
  id := "np1"
  name := "자연수+"
  board := true
  requires := List.cons "intro.5" <|
    List.cons "seed.5" <|
    List.cons "add.9" <|
    List.cons "sub.12" <|
    List.cons "mul.10" <|
    List.cons "pow.14" <|
    List.cons "implication.9" <|
    List.cons "cancel.7" <|
    List.cons "inequality.9" <|
    List.cons "integer.9" <|
    List.cons "canopy.9" <|
    List.cons "order.13" <|
    List.cons "parity.12" <|
    List.cons "suborder.10" List.nil
  stages := List.cons Stage.«np.dvd_mul_left» <|
    List.cons Stage.«np.mul_le_mul_add» <|
    List.cons Stage.«np.even_sq_add_three» <|
    List.cons Stage.«np.even_or_add_one» <|
    List.cons Stage.«np.two_dvd_two_pow» <|
    List.cons Stage.«np.even_add_three_mul» <|
    List.cons Stage.«np.even_sq_add» <|
    List.cons Stage.«np.dvd_pow_of_dvd» <|
    List.cons Stage.«np.even_of_even_pow_two» <|
    List.cons Stage.«np.two_mul» <|
    List.cons Stage.«np.le_two_mul» <|
    List.cons Stage.«np.dvd_add_mul» <|
    List.cons Stage.«np.add_left_eq_self» <|
    List.cons Stage.«np.mul_eq_of_le_le» <|
    List.cons Stage.«np.sub_le_of_le» <|
    List.cons Stage.«np.dvd_sq_of_dvd» <|
    List.cons Stage.«np.even_mul_three» <|
    List.cons Stage.«np.dvd_mul_of_dvd_dvd» <|
    List.cons Stage.«np.add_le_add_self» <|
    List.cons Stage.«np.dvd_mul_mul» <|
    List.cons Stage.«np.sq_dvd_cube» <|
    List.cons Stage.«np.add_sub_sub» <|
    List.cons Stage.«np.succ_succ_sub» <|
    List.cons Stage.«np.pow_mul_two» <|
    List.cons Stage.«np.le_succ_succ» <|
    List.cons Stage.«np.le_of_le_zero» <|
    List.cons Stage.«np.mul_eq_of_add_eq» <|
    List.cons Stage.«np.two_pow_le_succ» <|
    List.cons Stage.«np.pow_dvd_pow_add» <|
    List.cons Stage.«np.mul_mul_two» <|
    List.cons Stage.«np.two_sq» <|
    List.cons Stage.«np.succ_le_add_one» <|
    List.cons Stage.«np.le_mul_self» <|
    List.cons Stage.«np.sub_le_add» <|
    List.cons Stage.«np.sub_sub_self_zero» <|
    List.cons Stage.«np.mul_eq_zero_of_le_zero» <|
    List.cons Stage.«np.sub_add_of_le» <|
    List.cons Stage.«np.even_cube_of_even_sq» <|
    List.cons Stage.«np.add_add_self» <|
    List.cons Stage.«np.succ_mul_two» <|
    List.cons Stage.«np.mul_eq_zero_of_add» <|
    List.cons Stage.«np.add_mul_two» <|
    List.cons Stage.«np.three_le_five» <|
    List.cons Stage.«np.even_mul_of_or» <|
    List.cons Stage.«np.even_add_two» <|
    List.cons Stage.«np.anything_of_even_odd» <|
    List.cons Stage.«np.one_le_two_pow_mul» <|
    List.cons Stage.«np.sub_sub_le» <|
    List.cons Stage.«np.sub_add_le_sub» <|
    List.cons Stage.«np.even_or_add_succ» <|
    List.cons Stage.«np.one_le_mul» <|
    List.cons Stage.«np.not_lt_of_le» <|
    List.cons Stage.«np.pow_add_self» <|
    List.cons Stage.«np.add_sub_of_le» <|
    List.cons Stage.«np.dvd_cancel_right» <|
    List.cons Stage.«np.eq_of_le_cycle» <|
    List.cons Stage.«np.even_mul_of_even_sq» <|
    List.cons Stage.«np.le_sq_of_one_le» <|
    List.cons Stage.«np.dvd_mul_add_self» <|
    List.cons Stage.«np.dvd_of_mul_dvd» <|
    List.cons Stage.«np.not_even_add_one» <|
    List.cons Stage.«np.le_of_le_sub_add» <|
    List.cons Stage.«np.le_sub_add_of_le» <|
    List.cons Stage.«np.pow_dvd_pow_mul» <|
    List.cons Stage.«np.ne_of_succ_le» <|
    List.cons Stage.«np.anything_of_le_lt» <|
    List.cons Stage.«np.eq_zero_of_mul_two» <|
    List.cons Stage.«np.dvd_mul_of_dvd_add» <|
    List.cons Stage.«np.eq_of_le_of_sub_eq_zero» <|
    List.cons Stage.«np.sq_dvd_sq» <|
    List.cons Stage.«np.succ_le_succ_add» <|
    List.cons Stage.«np.one_le_two_pow_add» <|
    List.cons Stage.«np.add_sub_add_left» <|
    List.cons Stage.«np.mul_le_mul_add_right» <|
    List.cons Stage.«np.dvd_of_mul_dvd_right» <|
    List.cons Stage.«np.le_add_of_le_le» <|
    List.cons Stage.«np.le_of_add_le_left» <|
    List.cons Stage.«np.even_succ_add» <|
    List.cons Stage.«np.even_sq_add_two_mul» <|
    List.cons Stage.«np.one_le_sq» <|
    List.cons Stage.«np.add_le_add_swap» <|
    List.cons Stage.«np.add_le_add_right_add» <|
    List.cons Stage.«np.succ_mul_succ_ne_zero» <|
    List.cons Stage.«np.le_add_of_sub_eq_zero» <|
    List.cons Stage.«np.pow_dvd_of_le» <|
    List.cons Stage.«np.two_pow_le_two_pow» <|
    List.cons Stage.«np.even_add_of_odd_odd» <|
    List.cons Stage.«np.mul_dvd_mul_left» <|
    List.cons Stage.«np.dvd_sq_add_self» <|
    List.cons Stage.«np.even_two_products» <|
    List.cons Stage.«np.two_mul_le_add» <|
    List.cons Stage.«np.le_two_mul_of_le» <|
    List.cons Stage.«np.le_of_add_le_add» <|
    List.cons Stage.«np.succ_le_two_mul» <|
    List.cons Stage.«np.mul_self_eq_zero» <|
    List.cons Stage.«np.zero_pow_or» <|
    List.cons Stage.«np.le_mul_or» <|
    List.cons Stage.«np.one_le_pow» <|
    List.cons Stage.«np.dvd_pow_or» <|
    List.cons Stage.«np.even_succ_succ» <|
    List.cons Stage.«np.le_two_pow» <|
    List.cons Stage.«np.mul_dvd_mul» <|
    List.cons Stage.«np.sq_dvd_mul» <|
    List.cons Stage.«np.dvd_of_dvd_one» <|
    List.cons Stage.«np.mul_self_le» <|
    List.cons Stage.«np.dvd_one_of_dvd_succ_self» <|
    List.cons Stage.«np.dvd_of_dvd_succ_dvd» <|
    List.cons Stage.«np.add_le_of_le_sub» <|
    List.cons Stage.«np.mul_le_mul_both» <|
    List.cons Stage.«np.odd_not_even» <|
    List.cons Stage.«np.le_sub_of_add_le» <|
    List.cons Stage.«np.odd_mul_odd» <|
    List.cons Stage.«np.le_or_succ_le» <|
    List.cons Stage.«np.le_one_or_two_le» <|
    List.cons Stage.«np.sub_eq_zero_or» <|
    List.cons Stage.«np.sq_add_le_sq_add» <|
    List.cons Stage.«np.mul_le_total» <|
    List.cons Stage.«np.even_mul_or» <|
    List.cons Stage.«np.one_le_or_mul_zero» <|
    List.cons Stage.«np.even_or_of_even_add» <|
    List.cons Stage.«np.sq_add_sq_le» <|
    List.cons Stage.«np.sq_add_eq_sq_add_sq» <|
    List.cons Stage.«np.sub_le_of_le_add» <|
    List.cons Stage.«np.two_mul_le_sq» <|
    List.cons Stage.«np.even_or_of_even_mul» <|
    List.cons Stage.«np.pow_le_pow_left» <|
    List.cons Stage.«np.sub_add_sub_cancel» <|
    List.cons Stage.«np.le_of_mul_le_mul» <|
    List.cons Stage.«np.sub_le_sub_left» <|
    List.cons Stage.«np.rearrangement» <|
    List.cons Stage.«np.le_of_sq_le_sq» <|
    List.cons Stage.«np.two_mul_le_sq_add_sq» <|
    List.cons Stage.«np.sqrt_two» List.nil
end Garden
