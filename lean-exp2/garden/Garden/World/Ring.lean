module

prelude
public import Garden.World.Plus
import Garden.StageCmd
import Garden.Tactic

/-!
# 환 (대수 나무의 줄기 월드. 본줄기 17스테이지, 도전 2)

더하기와 빼기 보스가 연다. 같은 수 `R` 에 곱하기가 더해진다. 더하기와 곱하기를 잇는 것은
나눠 주는 규칙 둘뿐이다(`mul_add`, `add_mul`). "0 을 곱하면 0", "음수 곱하기 음수는 양수"는 규칙이 아니라
이 둘에서 나오는 정리다. 이 월드가 그것을 증명한다.

규칙 카드는 넉 장이다: `add_mul`, `one_mul` (1번), `mul_add`, `mul_one` (2번).
곱하는 순서를 바꾸는 `mul_comm` 과 괄호를 옮기는 `mul_assoc` 는 주지 않는다(다음 월드 "펴고 묶기").
그래서 여기서 증명한 것은 곱하는 순서를 바꿀 수 없는 환에서도 참이다.

* 1~2번: 나눠 주는 규칙.
* 3~5번: 더해도 그대로인 수는 0 뿐이다. 그래서 0 을 곱하면 0 이다.
* 6~11번: 곱 안의 반대수. `a * -b = -(a * b)`, `-a * -b = a * b`.
* 12~15번: 빼기를 나눠 주기, 넷으로 펴기.
* 16번: 제곱이 0 인 수. 보스: 제곱해도 그대로인 수만 있는 환에서는 `a + a = 0`.
-/

public section

namespace Rng

/-! ## Rule cards -/

theorem mul_one (a : R) : a * 1 = a := model.mul_one a

theorem one_mul (a : R) : 1 * a = a := (model.mul_comm _ _).trans (model.mul_one a)

theorem mul_add (a b c : R) : a * (b + c) = a * b + a * c := model.mul_add a b c

theorem add_mul (a b c : R) : (a + b) * c = a * c + b * c :=
  (model.mul_comm _ _).trans ((model.mul_add c a b).trans
    (congr (congrArg _ (model.mul_comm c a)) (model.mul_comm c b)))

Stage "ring.1" "두 배" theorem par: 3
  teaches: "곱하기와 규칙 카드 add_mul: 합에 곱한 것은 나눠 준다"
  cards: [add_mul, one_mul]
  hints: "이 수에 곱하기(*)가 생겼습니다. 더하기와 곱하기가 함께 있는 수를 환이라고 부릅니다. 둘을 잇는 규칙은 \"나눠 주기\"입니다. 합에 무언가를 곱하면, 하나씩 곱해서 더한 것과 같습니다. 1 + 1을 곱하면 두 배가 됨을 보이세요."
         "add_mul로 (1 + 1) * a를 1 * a + 1 * a로 나눠 주고, one_mul로 1 * a를 a로 줄여 주세요. one_mul 한 번에 두 곳이 다 바뀝니다."
         "rw [add_mul], rw [one_mul], rfl"
  no_card
  theorem two_mul (a : R) : (1 + 1) * a = a + a := by
    rw [add_mul]
    rw [one_mul]
    rfl

Stage "ring.2" "하나 더 곱하기" theorem par: 3
  teaches: "규칙 카드 mul_add: 뒤쪽의 합에도 나눠 준다"
  cards: [mul_add, mul_one]
  hints: "곱하는 순서는 아직 바꿀 수 없어서, 나눠 주는 규칙도 앞쪽용과 뒤쪽용이 따로 있습니다. 이번에는 합이 뒤에 있습니다."
         "mul_add로 a * (b + 1)을 a * b + a * 1로 나눠 주고, mul_one으로 a * 1을 a로 줄이면 됩니다."
         "rw [mul_add], rw [mul_one], rfl"
  no_card
  theorem mul_add_one (a b : R) : a * (b + 1) = a * b + a := by
    rw [mul_add]
    rw [mul_one]
    rfl

Stage "ring.3" "더해도 그대로면" theorem par: 3
  teaches: "자기를 더해도 그대로인 수는 0뿐이다. 다음 판의 열쇠"
  hints: "곱하기는 잠깐 멈추고 연장을 하나 만들어 봅니다. 자기 자신을 더했는데 그대로인 수를 찾습니다. 가정의 오른쪽 a를 a + 0으로 적으면 양변이 a로 시작하므로 지우개를 쓸 수 있습니다."
         "add_zero를 거꾸로 써서 가정의 세 번째 a만 a + 0으로 바꿔 주세요. 가정이 a + a = a + 0이 되면 add_left_cancel로 a = 0을 얻을 수 있습니다."
         "nth_rw 3 [← add_zero a] at h, apply add_left_cancel at h, exact h"
  theorem eq_zero_of_add_self (a : R) (h : a + a = a) : a = 0 := by
    nth_rw 3 [← add_zero a] at h
    apply add_left_cancel at h
    exact h

Stage "ring.4" "0을 곱하면" theorem par: 4
  teaches: "a * 0 = 0은 규칙이 아니라 정리다. \"0인가\"를 \"더해도 그대로인가\"로 바꿔 푼다"
  hints: "0을 곱하면 0이라는 것은 규칙 카드에 없습니다. 0은 더하기의 수이고, 곱하기와는 나눠 주는 규칙으로만 이어져 있습니다. 방금 만든 카드를 목표에 대면 \"a * 0이 0인가\"가 \"a * 0에 자기를 더해도 그대로인가\"로 바뀝니다."
         "apply에 eq_zero_of_add_self를 올리면 목표가 a * 0 + a * 0 = a * 0이 됩니다. mul_add를 거꾸로 쓰면 왼쪽이 a * (0 + 0)으로 묶이고, 안쪽은 add_zero로 0으로 줄이면 됩니다."
         "apply eq_zero_of_add_self, rw [← mul_add], rw [add_zero], rfl"
  theorem mul_zero (a : R) : a * 0 = 0 := by
    apply eq_zero_of_add_self
    rw [← mul_add]
    rw [add_zero]
    rfl

Stage "ring.5" "0에 곱해도" theorem par: 4
  teaches: "같은 요령을 앞쪽으로"
  hints: "0이 앞에 있어도 마찬가지입니다. 이번에는 앞쪽용 나눠 주기 add_mul을 거꾸로 써 보세요."
         "apply에 eq_zero_of_add_self를 올리면 0 * a + 0 * a = 0 * a가 됩니다. add_mul을 거꾸로 써서 (0 + 0) * a로 묶고 add_zero로 줄여 주세요."
         "apply eq_zero_of_add_self, rw [← add_mul], rw [add_zero], rfl"
  theorem zero_mul (a : R) : 0 * a = 0 := by
    apply eq_zero_of_add_self
    rw [← add_mul]
    rw [add_zero]
    rfl

Stage "ring.6" "더해서 0이면 반대수" theorem par: 3
  teaches: "neg_unique를 뒤집어 읽은 연장: (무엇) = -a 꼴의 목표에 댄다"
  hints: "연장을 하나 더 만들어 봅니다. a에 b를 더해서 0이면 b는 a의 반대수입니다. neg_unique와 같은 말인데 등식의 좌우가 반대입니다. 목표가 (무엇) = -a 꼴일 때 쓰려고 만들어 두는 것입니다."
         "가정에 neg_unique를 대면 h는 -a = b가 됩니다. 그 가정으로 목표의 -a를 b로 바꾸면 양변이 같아집니다."
         "apply neg_unique at h, rw [h], rfl"
  theorem eq_neg_of_add_eq_zero (a b : R) (h : a + b = 0) : b = -a := by
    apply neg_unique at h
    rw [h]
    rfl

Stage "ring.7" "반대수를 곱하면" theorem par: 5
  teaches: "곱 안의 반대수는 밖으로 나온다. \"반대수인가\"를 \"더해서 0인가\"로 바꿔 푼다"
  hints: "a에 -b를 곱한 것은 a * b의 반대수입니다. 이것도 규칙이 아니라 정리입니다. 앞 판의 카드를 목표에 대면 \"a * b와 a * -b를 더하면 0인가\"로 바뀝니다."
         "apply에 eq_neg_of_add_eq_zero를 올리면 목표가 a * b + a * -b = 0이 됩니다. mul_add를 거꾸로 써서 a * (b + -b)로 묶고, add_neg로 안쪽을 0으로 바꾼 다음 4번의 mul_zero로 끝내면 됩니다."
         "apply eq_neg_of_add_eq_zero, rw [← mul_add], rw [add_neg], rw [mul_zero], rfl"
  theorem mul_neg (a b : R) : a * -b = -(a * b) := by
    apply eq_neg_of_add_eq_zero
    rw [← mul_add]
    rw [add_neg]
    rw [mul_zero]
    rfl

Stage "ring.8" "반대수에 곱하면" theorem par: 5
  teaches: "같은 요령을 앞쪽으로"
  hints: "반대수가 앞에 있어도 밖으로 나옵니다. 앞 판을 앞쪽용 카드로 다시 걸어 보세요."
         "apply에 eq_neg_of_add_eq_zero를 올리면 a * b + -a * b = 0이 됩니다. add_mul을 거꾸로 써서 (a + -a) * b로 묶고, add_neg로 0을 만든 다음 5번의 zero_mul로 끝내 주세요."
         "apply eq_neg_of_add_eq_zero, rw [← add_mul], rw [add_neg], rw [zero_mul], rfl"
  theorem neg_mul (a b : R) : -a * b = -(a * b) := by
    apply eq_neg_of_add_eq_zero
    rw [← add_mul]
    rw [add_neg]
    rw [zero_mul]
    rfl

Stage "ring.9" "음수 곱하기 음수" theorem par: 4
  teaches: "반대수끼리 곱하면 반대수가 사라진다"
  hints: "\"음수 곱하기 음수는 양수\"는 학교에서 그냥 외웠습니다. 여기서는 증명해 볼 것입니다. 반대수를 하나씩 밖으로 꺼내면 반대수의 반대수가 됩니다."
         "neg_mul로 앞의 반대수를 꺼내면 -(a * -b)가 되고, mul_neg로 안쪽 것을 꺼내면 - -(a * b)가 됩니다. neg_neg로 두 겹을 벗기면 끝납니다."
         "rw [neg_mul], rw [mul_neg], rw [neg_neg], rfl"
  theorem neg_mul_neg (a b : R) : -a * -b = a * b := by
    rw [neg_mul]
    rw [mul_neg]
    rw [neg_neg]
    rfl

Stage "ring.10" "연습: -1을 곱하면" practice par: 3
  teaches: "-1을 곱하는 것이 반대수로 만드는 것이다"
  hints: "-1을 곱하면 반대수가 됩니다."
         "mul_neg로 반대수를 밖으로 꺼내면 -(a * 1)이 됩니다. 안쪽은 mul_one으로 a로 줄이면 됩니다."
         "rw [mul_neg], rw [mul_one], rfl"
  no_card
  theorem mul_neg_one (a : R) : a * -1 = -a := by
    rw [mul_neg]
    rw [mul_one]
    rfl

Stage "ring.11" "연습: -1 곱하기 -1" practice par: 3
  teaches: "9번의 카드를 한 번에"
  hints: "-1에 -1을 곱하면 1입니다. 9번의 카드가 바로 이 모양을 받습니다."
         "neg_mul_neg로 -1 * -1을 1 * 1로 바꾸고, mul_one으로 1로 줄이면 됩니다."
         "rw [neg_mul_neg], rw [mul_one], rfl"
  no_card
  theorem neg_one_mul_neg_one : -(1 : R) * -1 = 1 := by
    rw [neg_mul_neg]
    rw [mul_one]
    rfl

Stage "ring.12" "빼기에 나눠 주기" theorem par: 5
  teaches: "빼기를 풀고, 나눠 주고, 다시 빼기로 적는다"
  hints: "차에 곱해도 나눠 줄 수 있습니다. 빼기는 줄임말이므로 풀어서 나눠 주고, 끝에 다시 줄여 적으면 됩니다."
         "sub_def로 a * (b + -c)로 풀고 mul_add로 나눠 주세요. mul_neg로 a * -c의 반대수를 꺼내면 a * b + -(a * c)가 되고, sub_def를 거꾸로 써서 빼기로 적으면 됩니다."
         "rw [sub_def], rw [mul_add], rw [mul_neg], rw [← sub_def], rfl"
  theorem mul_sub (a b c : R) : a * (b - c) = a * b - a * c := by
    rw [sub_def]
    rw [mul_add]
    rw [mul_neg]
    rw [← sub_def]
    rfl

Stage "ring.13" "앞의 빼기에도" theorem par: 5
  teaches: "같은 요령을 앞쪽으로"
  hints: "차가 앞에 있어도 나눠 줄 수 있습니다. 앞 판을 앞쪽용 카드로 다시 걸어 보세요."
         "sub_def로 (a + -b) * c로 풀고 add_mul로 나눠 주세요. neg_mul로 반대수를 꺼내고 sub_def를 거꾸로 써서 빼기로 적으면 됩니다."
         "rw [sub_def], rw [add_mul], rw [neg_mul], rw [← sub_def], rfl"
  theorem sub_mul (a b c : R) : (a - b) * c = a * c - b * c := by
    rw [sub_def]
    rw [add_mul]
    rw [neg_mul]
    rw [← sub_def]
    rfl

Stage "ring.14" "넷으로 펴기" theorem par: 4
  teaches: "합 곱하기 합: 앞을 먼저 나누고 뒤를 나눈다"
  hints: "합에 합을 곱하면 넷이 나옵니다. 한 번에 하나씩 나눠 주면 됩니다. 곱하는 순서는 바꿀 수 없으므로 a * c, a * d, b * c, b * d의 글자 순서가 그대로 남습니다."
         "add_mul로 a * (c + d) + b * (c + d)로 나누고, mul_add를 두 번 써서 각각을 나눠 주세요."
         "rw [add_mul], rw [mul_add], rw [mul_add], rfl"
  no_card
  theorem add_mul_add (a b c d : R) : (a + b) * (c + d) = a * c + a * d + (b * c + b * d) := by
    rw [add_mul]
    rw [mul_add]
    rw [mul_add]
    rfl

Stage "ring.15" "연습: 하나 큰 수의 제곱" practice par: 5
  teaches: "펴고 나서 1을 지운다"
  hints: "a + 1을 제곱하면 넷으로 펴집니다. 1이 곱해진 곳은 줄일 수 있습니다."
         "add_mul로 a * (a + 1) + 1 * (a + 1)로 나누고, mul_add로 앞을 a * a + a * 1로 펴 주세요. a * 1은 mul_one으로 a로 줄입니다. 뒤의 1 * (a + 1)은 펼 필요 없이 one_mul로 통째로 a + 1로 줄이면 됩니다."
         "rw [add_mul], rw [mul_add], rw [mul_one], rw [one_mul], rfl"
  no_card
  theorem add_one_mul_self (a : R) : (a + 1) * (a + 1) = a * a + a + (a + 1) := by
    rw [add_mul]
    rw [mul_add]
    rw [mul_one]
    rw [one_mul]
    rfl

Stage "ring.16" "제곱이 0인 수" theorem par: 8
  teaches: "제곱이 0인 수 a: 1 + a와 1 - a를 곱하면 1이다"
  hints: "0이 아닌데 제곱하면 0이 되는 수가 있는 환도 있습니다. 그런 a에 대해서는 1 + a와 1 - a를 곱하면 정확히 1입니다. 펴 보면 a * a가 나오는데, 가정으로 지울 수 있습니다."
         "mul_sub로 (1 + a) * 1 - (1 + a) * a로 나누고 mul_one으로 앞을 줄여 주세요. 뒤는 add_mul로 1 * a + a * a로 펴고, one_mul과 가정 h로 a + 0, add_zero로 a가 됩니다. 남은 1 + a - a는 더하기와 빼기 14번의 카드 add_sub_cancel로 1로 줄이면 됩니다."
         "rw [mul_sub], rw [mul_one], rw [add_mul], rw [one_mul], rw [h], rw [add_zero], rw [add_sub_cancel], rfl"
  no_card
  theorem one_add_mul_one_sub (a : R) (h : a * a = 0) : (1 + a) * (1 - a) = 1 := by
    rw [mul_sub]
    rw [mul_one]
    rw [add_mul]
    rw [one_mul]
    rw [h]
    rw [add_zero]
    rw [add_sub_cancel]
    rfl

Stage "ring.17" "보스: 제곱해도 그대로인 환" boss par: 6
  teaches: "모든 수가 제곱해도 그대로인 환에서는 어떤 수든 두 번 더하면 0이다"
  hints: "이 환에서는 어떤 수를 제곱해도 그대로입니다(가정 h). 0과 1만 있는 세계가 그렇습니다. 이런 환에서는 a + a가 언제나 0입니다. h에 무엇을 넣으면 a + a가 나오는지 찾으세요. 넣은 수의 제곱을 펴 보세요."
         "have에 h를 올리고 a + a를 넣으면 h2: (a + a) * (a + a) = a + a가 생깁니다. h2에서 add_mul과 mul_add로 펴면 a * a가 네 번 나오는데, h로 모두 a로 바꾸면 h2는 a + a + (a + a) = a + a가 됩니다. 3번의 카드 eq_zero_of_add_self가 받는 모양입니다."
         "have h2 := h (a + a), rw [add_mul] at h2, rw [mul_add] at h2, rw [h] at h2, apply eq_zero_of_add_self at h2, exact h2"
  unlocks: ["expand"]
  no_card
  theorem add_self_of_idem (a : R) (h : ∀ x : R, x * x = x) : a + a = 0 := by
    have h2 := h (a + a)
    rw [add_mul] at h2
    rw [mul_add] at h2
    rw [h] at h2
    apply eq_zero_of_add_self at h2
    exact h2

Stage "ring.c1" "도전: 같은 것을 빼고 곱하면" challenge par: 3 difficulty: 1
  teaches: "안쪽부터 줄인다"
  hints: "괄호 안이 무엇인지 먼저 보세요."
         "더하기와 빼기 12번의 카드 sub_self로 b - b를 0으로 바꾸고, mul_zero로 끝내면 됩니다."
         "rw [sub_self], rw [mul_zero], rfl"
  no_card
  theorem mul_sub_self (a b : R) : a * (b - b) = 0 := by
    rw [sub_self]
    rw [mul_zero]
    rfl

Stage "ring.c2" "도전: 그대로인 수의 짝" challenge par: 10 difficulty: 2
  teaches: "제곱해도 그대로인 a가 있으면 1 - a도 그렇다"
  hints: "a는 제곱해도 그대로인 수입니다(가정 h). 그러면 1 - a도 제곱해도 그대로입니다. 1 - a를 제곱해서 펴면 a * a가 나오는데, 가정으로 a로 바꿀 수 있습니다. 끝에 남는 \"0을 빼기\"는 빼기를 풀어서 지우면 됩니다."
         "mul_sub로 (1 - a) * 1 - (1 - a) * a로 나누고 mul_one으로 앞을 줄여 주세요. sub_mul로 뒤를 1 * a - a * a로 펴고, one_mul과 h로 a - a, sub_self로 0을 만듭니다. 남은 1 - a - 0은 sub_def로 바깥 빼기를 풀고(1 - a와 0을 골라 주세요) neg_zero와 add_zero로 지우면 됩니다."
         "rw [mul_sub], rw [mul_one], rw [sub_mul], rw [one_mul], rw [h], rw [sub_self], rw [sub_def (1 - a) 0], rw [neg_zero], rw [add_zero], rfl"
  no_card
  theorem idem_one_sub (a : R) (h : a * a = a) : (1 - a) * (1 - a) = 1 - a := by
    rw [mul_sub]
    rw [mul_one]
    rw [sub_mul]
    rw [one_mul]
    rw [h]
    rw [sub_self]
    rw [sub_def (1 - a) 0]
    rw [neg_zero]
    rw [add_zero]
    rfl

end Rng

namespace Garden

def World.ring : WorldData where
  id := "ring"
  name := "환"
  requires := List.cons "plus.18" List.nil
  tree := "algebra"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" List.nil
  stages := List.cons Stage.«ring.1» <| List.cons Stage.«ring.2» <| List.cons Stage.«ring.3» <|
    List.cons Stage.«ring.4» <| List.cons Stage.«ring.5» <| List.cons Stage.«ring.6» <|
    List.cons Stage.«ring.7» <| List.cons Stage.«ring.8» <| List.cons Stage.«ring.9» <|
    List.cons Stage.«ring.10» <| List.cons Stage.«ring.11» <| List.cons Stage.«ring.12» <|
    List.cons Stage.«ring.13» <| List.cons Stage.«ring.14» <| List.cons Stage.«ring.15» <|
    List.cons Stage.«ring.16» <| List.cons Stage.«ring.17» <|
    List.cons Stage.«ring.c1» <| List.cons Stage.«ring.c2» List.nil

end Garden
