module

prelude
public import Garden.World.Ring
import Garden.StageCmd
import Garden.Tactic

/-!
# 펴고 묶기 (대수 나무의 가지 월드. 본줄기 11스테이지, 도전 2)

환 보스가 연다. 규칙 카드 두 장이 더 온다: 곱하는 순서를 바꾸는 `mul_comm` 과 괄호를 옮기는 `mul_assoc` (1번).
곱하는 순서를 바꿔도 되는 환에서는 학교에서 배운 전개 공식이 성립한다.

* 1~3번: 곱에서 자리 바꾸기.
* 4~6번: 역수(곱해서 1 이 되는 짝).
* 7~10번: 합과 차의 곱, 제곱의 차.
* 보스: 완전제곱 `(a + b) * (a + b) = a * a + (a * b + a * b) + b * b`.
-/

public section

namespace Rng

/-! ## Rule cards -/

theorem mul_assoc (a b c : R) : a * b * c = a * (b * c) := model.mul_assoc a b c

theorem mul_comm (a b : R) : a * b = b * a := model.mul_comm a b

Stage "expand.1" "앞의 둘을 바꾸기" theorem par: 4
  teaches: "규칙 카드 mul_comm과 mul_assoc: 이제 곱하는 순서도 바꿔도 된다"
  cards: [mul_comm, mul_assoc]
  hints: "규칙 카드가 두 장 더 왔습니다. 이 가지에서는 곱하는 순서를 바꿔도 되고(mul_comm), 곱의 괄호도 옮길 수 있습니다(mul_assoc). 학교에서 쓰던 수가 이런 수입니다. 괄호 밖의 a와 괄호 안의 b를 바꿔 보세요."
         "mul_assoc를 거꾸로 써서 a * b * c로 만들고, mul_comm으로 a * b를 b * a로 뒤집은 다음(a와 b를 골라 주세요), mul_assoc로 괄호를 되돌리면 됩니다."
         "rw [← mul_assoc], rw [mul_comm a b], rw [mul_assoc], rfl"
  theorem mul_left_comm (a b c : R) : a * (b * c) = b * (a * c) := by
    rw [← mul_assoc]
    rw [mul_comm a b]
    rw [mul_assoc]
    rfl

Stage "expand.2" "연습: 셋을 뒤집기" practice par: 4
  teaches: "mul_comm을 어느 곱에 쓸지 고른다"
  hints: "세 수의 곱을 거꾸로 적어 봅니다. 바깥 곱을 먼저 뒤집고, 그다음 안쪽 곱을 뒤집으면 됩니다."
         "mul_comm으로 바깥 곱 (a * b) * c를 c * (a * b)로 뒤집고(a * b와 c를 골라 주세요), 한 번 더 써서 안쪽 a * b를 b * a로 뒤집습니다. 괄호를 앞으로 옮기면 오른쪽과 같아집니다."
         "rw [mul_comm (a * b) c], rw [mul_comm a b], rw [← mul_assoc], rfl"
  no_card
  theorem mul_rev (a b c : R) : a * b * c = c * b * a := by
    rw [mul_comm (a * b) c]
    rw [mul_comm a b]
    rw [← mul_assoc]
    rfl

Stage "expand.3" "곱의 제곱" theorem par: 4
  teaches: "가운데의 둘을 바꿔 같은 것끼리 모은다"
  hints: "군에서는 a와 b가 바꿔도 되는 사이일 때만 됐던 일입니다. 여기서는 언제나 됩니다. a * b * (a * b)의 가운데에 있는 b와 a를 바꾸면 a끼리, b끼리 모입니다."
         "mul_assoc로 a * (b * (a * b))로 옮기고, 1번의 카드 mul_left_comm으로 안쪽을 a * (b * b)로 바꿔 주세요(b, a, b를 고릅니다). 괄호를 앞으로 옮기면 a * a * (b * b)가 됩니다."
         "rw [mul_assoc], rw [mul_left_comm b a b], rw [← mul_assoc], rfl"
  theorem mul_mul_self (a b : R) : a * b * (a * b) = a * a * (b * b) := by
    rw [mul_assoc]
    rw [mul_left_comm b a b]
    rw [← mul_assoc]
    rfl

Stage "expand.4" "역수는 하나뿐" theorem par: 7
  teaches: "곱해서 1이 되는 짝(역수)은 있다면 하나뿐이다"
  hints: "환의 수에는 역수가 있을 수도 있고 없을 수도 있습니다. 그래도 있다면 하나뿐입니다. b도 c도 a의 역수라면 둘은 같은 수입니다. b를 b * 1로 적고, 그 1을 a * c로 바꿔 보세요."
         "mul_one을 거꾸로 써서 목표의 b를 b * 1로 바꾸고(수 칸에 b를 넣습니다), hc를 거꾸로 써서 1을 a * c로 바꿔 주세요. 괄호를 앞으로 옮기면 b * a * c가 되고, mul_comm으로 b * a를 a * b로 뒤집으면 hb로 1로 바꿀 수 있습니다. 마지막은 one_mul로 끝내면 됩니다."
         "rw [← mul_one b], rw [← hc], rw [← mul_assoc], rw [mul_comm b a], rw [hb], rw [one_mul], rfl"
  theorem inv_unique (a b c : R) (hb : a * b = 1) (hc : a * c = 1) : b = c := by
    rw [← mul_one b]
    rw [← hc]
    rw [← mul_assoc]
    rw [mul_comm b a]
    rw [hb]
    rw [one_mul]
    rfl

Stage "expand.5" "역수가 있으면" theorem par: 7
  teaches: "역수가 있는 수는 0이 아닌 수를 곱해 0으로 만들지 못한다"
  hints: "a에 역수 b가 있습니다. 그런 a에 c를 곱해서 0이 됐다면 c가 0인 것입니다. c를 1 * c로 적고, 그 1을 역수의 곱으로 바꿔 보세요."
         "one_mul을 거꾸로 써서 목표의 c를 1 * c로 바꾸고(수 칸에 c를 넣습니다), hb를 거꾸로 써서 1을 a * b로 바꿔 주세요. mul_comm으로 b * a로 뒤집고 괄호를 뒤로 옮기면 b * (a * c)가 됩니다. hc로 안쪽을 0으로 바꾸고 mul_zero로 끝내면 됩니다."
         "rw [← one_mul c], rw [← hb], rw [mul_comm a b], rw [mul_assoc], rw [hc], rw [mul_zero], rfl"
  no_card
  theorem eq_zero_of_unit_mul (a b c : R) (hb : a * b = 1) (hc : a * c = 0) : c = 0 := by
    rw [← one_mul c]
    rw [← hb]
    rw [mul_comm a b]
    rw [mul_assoc]
    rw [hc]
    rw [mul_zero]
    rfl

Stage "expand.6" "연습: 역수끼리의 곱" practice par: 6
  teaches: "역수가 있는 둘을 곱한 것에도 역수가 있다"
  hints: "a의 역수가 c이고 b의 역수가 d입니다. 그러면 a * b의 역수는 c * d입니다. 같은 것끼리 모이도록 자리를 바꿔 보세요."
         "mul_assoc로 a * (b * (c * d))로 옮기고, mul_left_comm으로 안쪽을 c * (b * d)로 바꿔 주세요(b, c, d를 고릅니다). hb로 b * d를 1로 바꾸고 mul_one으로 지우면 a * c가 남습니다."
         "rw [mul_assoc], rw [mul_left_comm b c d], rw [hb], rw [mul_one], rw [ha], rfl"
  no_card
  theorem unit_mul (a b c d : R) (ha : a * c = 1) (hb : b * d = 1) : a * b * (c * d) = 1 := by
    rw [mul_assoc]
    rw [mul_left_comm b c d]
    rw [hb]
    rw [mul_one]
    rw [ha]
    rfl

Stage "expand.7" "합과 차의 곱" theorem par: 6
  teaches: "(a + b) * (a - b)를 펴면 가운데가 사라진다. 징검다리 카드가 지운다"
  hints: "합과 차를 곱하면 제곱의 차가 됩니다. 펴면 넷이 나오는데, 가운데의 a * b와 b * a는 이제 같은 수라서 서로 지워집니다. 더하기와 빼기 보스의 카드 sub_add_sub(징검다리)가 바로 그 모양을 받습니다."
         "add_mul로 a * (a - b) + b * (a - b)로 나누고, mul_sub를 두 번 써서 a * a - a * b + (b * a - b * b)로 펴 주세요. mul_comm으로 b * a를 a * b로 뒤집으면(b와 a를 고릅니다) 징검다리 모양이 되고, sub_add_sub로 가운데를 지울 수 있습니다."
         "rw [add_mul], rw [mul_sub], rw [mul_sub], rw [mul_comm b a], rw [sub_add_sub], rfl"
  theorem add_mul_sub (a b : R) : (a + b) * (a - b) = a * a - b * b := by
    rw [add_mul]
    rw [mul_sub]
    rw [mul_sub]
    rw [mul_comm b a]
    rw [sub_add_sub]
    rfl

Stage "expand.8" "연습: 제곱이 같으면" practice par: 4
  teaches: "제곱이 같은 둘은 합과 차를 곱하면 0이다"
  hints: "a와 b의 제곱이 같습니다. 그러면 합과 차의 곱은 0입니다. 앞 판의 카드로 펴면 가정이 들어갈 자리가 보일 것입니다."
         "add_mul_sub로 a * a - b * b로 바꾸고, 가정 h로 a * a를 b * b로 바꾼 다음 sub_self로 0으로 줄이면 됩니다."
         "rw [add_mul_sub], rw [h], rw [sub_self], rfl"
  no_card
  theorem add_mul_sub_of_sq_eq (a b : R) (h : a * a = b * b) : (a + b) * (a - b) = 0 := by
    rw [add_mul_sub]
    rw [h]
    rw [sub_self]
    rfl

Stage "expand.9" "연습: 1을 뺀 제곱" practice par: 3
  teaches: "공식에 수를 넣어 읽는다"
  hints: "a * a - 1은 (a + 1)과 (a - 1)의 곱입니다. 7번의 카드에서 b 자리에 1이 들어간 모양입니다."
         "add_mul_sub로 왼쪽을 a * a - 1 * 1로 바꾸고, mul_one으로 1 * 1을 1로 줄이면 됩니다."
         "rw [add_mul_sub], rw [mul_one], rfl"
  no_card
  theorem add_one_mul_sub_one (a : R) : (a + 1) * (a - 1) = a * a - 1 := by
    rw [add_mul_sub]
    rw [mul_one]
    rfl

Stage "expand.10" "같은 것 둘" theorem par: 2
  teaches: "가운데의 두 곱은 같은 수다"
  hints: "보스로 가기 전에 준비 운동을 해 봅니다. 펴면 나오는 a * b와 b * a는 이제 같은 수입니다."
         "mul_comm으로 b * a를 a * b로 뒤집으면(b와 a를 골라 주세요) 양변이 같아집니다."
         "rw [mul_comm b a], rfl"
  no_card
  theorem cross_terms (a b : R) : a * b + b * a = a * b + a * b := by
    rw [mul_comm b a]
    rfl

Stage "expand.11" "보스: 완전제곱" boss par: 8
  teaches: "합의 제곱은 두 제곱에 가운데 곱 둘을 더한 것이다"
  hints: "(a + b)의 제곱입니다. 넷으로 펴면 a * a, a * b, b * a, b * b가 나옵니다. 가운데 둘은 같은 수이므로 a * b 둘로 모으면 됩니다. 남은 일은 괄호를 오른쪽 모양에 맞추는 것뿐입니다. 차근차근 하면 어렵지 않습니다."
         "add_mul로 나누고 mul_add를 두 번 써서 a * a + a * b + (b * a + b * b)까지 편 다음, mul_comm으로 b * a를 a * b로 뒤집어 주세요. add_assoc로 a * a + (a * b + (a * b + b * b))로 옮긴 뒤, add_assoc를 거꾸로 두 번 써서(먼저 안쪽의 a * b + (a * b + b * b)를 고릅니다) 오른쪽 모양으로 묶으면 됩니다."
         "rw [add_mul], rw [mul_add], rw [mul_add], rw [mul_comm b a], rw [add_assoc], rw [← add_assoc (a * b) (a * b) (b * b)], rw [← add_assoc], rfl"
  unlocks: ["field", "vec", "deriv", "chance"]
  no_card
  theorem add_mul_self (a b : R) : (a + b) * (a + b) = a * a + (a * b + a * b) + b * b := by
    rw [add_mul]
    rw [mul_add]
    rw [mul_add]
    rw [mul_comm b a]
    rw [add_assoc]
    rw [← add_assoc (a * b) (a * b) (b * b)]
    rw [← add_assoc]
    rfl

Stage "expand.c1" "도전: 바꿔도 되는 닮은 수" challenge par: 4 difficulty: 1
  teaches: "제곱해도 그대로인 둘을 곱한 것도 제곱해도 그대로다"
  hints: "a도 b도 제곱해도 그대로인 수입니다. 곱하는 순서를 바꿀 수 있으면 a * b도 그런 수입니다. 3번의 카드가 곱의 제곱을 제곱의 곱으로 바꿔 줍니다."
         "mul_mul_self로 a * b * (a * b)를 a * a * (b * b)로 바꾸고, ha와 hb로 제곱을 줄이면 됩니다."
         "rw [mul_mul_self], rw [ha], rw [hb], rfl"
  no_card
  theorem idem_mul (a b : R) (ha : a * a = a) (hb : b * b = b) : a * b * (a * b) = a * b := by
    rw [mul_mul_self]
    rw [ha]
    rw [hb]
    rfl

Stage "expand.c2" "도전: 차의 제곱에서" challenge par: 7 difficulty: 2
  teaches: "(a - b) * (a + b)도 제곱의 차다. 카드가 받는 모양으로 먼저 뒤집는다"
  hints: "이번에는 차가 앞에, 합이 뒤에 있습니다. 7번의 카드는 합이 앞에 있는 모양만 받습니다. 곱하는 순서를 바꿀 수 있다는 것을 떠올려 보세요. 그리고 끝에는 0을 빼는 일이 남습니다."
         "mul_comm으로 (a + b) * (a - b)로 뒤집고(a - b와 a + b를 골라 주세요) add_mul_sub로 a * a - b * b로 바꿉니다. 가정 h로 b * b를 0으로 바꾸면 a * a - 0이 됩니다. sub_def로 풀고 neg_zero와 add_zero로 지우면 됩니다."
         "rw [mul_comm (a - b) (a + b)], rw [add_mul_sub], rw [h], rw [sub_def], rw [neg_zero], rw [add_zero], rfl"
  no_card
  theorem sub_mul_add_of_sq_zero (a b : R) (h : b * b = 0) : (a - b) * (a + b) = a * a := by
    rw [mul_comm (a - b) (a + b)]
    rw [add_mul_sub]
    rw [h]
    rw [sub_def]
    rw [neg_zero]
    rw [add_zero]
    rfl

end Rng

namespace Garden

def World.expand : WorldData where
  id := "expand"
  name := "펴고 묶기"
  requires := List.cons "ring.17" List.nil
  tree := "algebra"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" List.nil
  stages := List.cons Stage.«expand.1» <| List.cons Stage.«expand.2» <| List.cons Stage.«expand.3» <|
    List.cons Stage.«expand.4» <| List.cons Stage.«expand.5» <| List.cons Stage.«expand.6» <|
    List.cons Stage.«expand.7» <| List.cons Stage.«expand.8» <| List.cons Stage.«expand.9» <|
    List.cons Stage.«expand.10» <| List.cons Stage.«expand.11» <|
    List.cons Stage.«expand.c1» <| List.cons Stage.«expand.c2» List.nil

end Garden
