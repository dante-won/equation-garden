module

prelude
public import Garden.World.Inequality
public import Garden.World.Power
import Garden.StageCmd
import Garden.Tactic

/-!
# 순서 (본줄기 13스테이지, 도전 3)

부등식 보스와 거듭제곱 2번이 함께 연다. 조작 둘을 여기서 배운다.

* `have` (4번): 카드에 가정과 수를 넣어 새 가정 한 줄을 만든다. `have h4 := le_trans h1 h2`.
  넣은 가정은 그대로 남고, 가정의 모양으로 정해지는 수는 저절로 찬다. 5번은 수 칸을 손으로 채운다.
* "또는" 가정 가르기 (6번): `cases h` 가 `h : P ∨ Q` 를 두 갈래로 나눈다. 갈래마다 성립하는 쪽이 `h` 로 남는다.

10번에서 둘이 만난다: 카드 `le_total` 을 `have` 로 꺼내 놓고 가른다. 맨 위 판은 `n < 2 ^ n` 이다.
`<` 기호는 만들지 않고 `a < b` 는 `succ a ≤ b` 로 적는다.

새 가정의 이름은 앱이 붙인다. 화면의 `h`, `h2`, `h3`, … 가운데 가장 큰 번호의 다음이고(`h` 는 1번으로 센다),
하나도 없으면 `h` 다. 모범 풀이도 그 이름을 쓴다.

여는 조건이 부등식 보스와 거듭제곱 2번뿐이라, 정수론과 우듬지의 카드(`one_le_two_pow` 등)와 거듭제곱 3번부터의
카드는 쓰지 않는다. 12번이 보스에 필요한 `1 ≤ succ a` 를 준다.
-/

public section

namespace MyNat

Stage "order.1" "바로 다음 수" theorem par: 2
  teaches: "가진 카드 두 장을 목표에 차례로 대기"
  hints: "어떤 수든 자기 다음 수보다 크지는 않습니다. 부등식 월드에서 받은 카드 중에 오른쪽을 한 칸 올려 주는 카드가 있었습니다."
         "le_succ_of_le를 목표에 대면 목표가 a ≤ a로 줄어듭니다. 그것은 le_refl로 끝납니다."
         "apply le_succ_of_le, apply le_refl"
  theorem le_succ_self (a : MyNat) : a ≤ succ a := by
    apply le_succ_of_le
    apply le_refl

Stage "order.2" "연습: 한 칸씩 올려도" practice par: 5
  teaches: "꺼낸 수를 그대로 내놓기"
  hints: "양변을 한 칸씩 올려도 순서는 그대로입니다. 가정에서 수를 꺼내 보면 목표에 내놓을 수가 보일 것입니다."
         "obtain으로 h에서 c를 꺼내고, 같은 c를 내놓아 주세요. succ_add로 succ를 밖으로 꺼낸 다음 hc로 맞추면 됩니다."
         "obtain h, use c, rw [succ_add], rw [hc], rfl"
  theorem succ_le_succ (a b : MyNat) (h : a ≤ b) : succ a ≤ succ b := by
    obtain h
    use c
    rw [succ_add]
    rw [hc]
    rfl

Stage "order.3" "다음 수가 더 작을 수는 없다" theorem par: 6
  teaches: "모순인 가정을 False까지 끌고 가기"
  hints: "succ a ≤ a는 있을 수 없는 일입니다. 가정에서 수를 꺼내 보면 소거 월드에서 본 '더했는데 그대로' 모양이 나옵니다."
         "obtain을 쓴 다음 hc를 succ_add, ← add_succ로 고쳐서 a + succ c = a로 만듭니다. add_right_eq_self로 succ c = 0을 얻고, succ_ne_zero로 그것을 False로 바꿉니다. 목표가 False이므로 그 가정을 그대로 내밀면 됩니다."
         "obtain h, rw [succ_add] at hc, rw [← add_succ] at hc, apply add_right_eq_self at hc, apply succ_ne_zero at hc, exact hc"
  theorem not_succ_le (a : MyNat) (h : succ a ≤ a) : False := by
    obtain h
    rw [succ_add] at hc
    rw [← add_succ] at hc
    apply add_right_eq_self at hc
    apply succ_ne_zero at hc
    exact hc

Stage "order.4" "카드에 가정 넣기" theorem par: 3
  teaches: "have: 카드에 가정을 넣어 새 가정 만들기"
  tactics: ["have"]
  hints: "부등식 월드에서 여섯 수나 들여서 증명한 '이어 붙이기'가 le_trans 카드가 돼서 돌아왔습니다. 새 택틱 have는 카드에 가정을 넣어서 새 가정을 한 줄 만들어 줍니다. 넣은 가정은 사라지지 않으니 걱정 마세요."
         "have를 고르고 le_trans 카드를 올리면 가정 칸이 두 개 생깁니다. h1과 h2를 차례로 넣으면 a ≤ c가 새 가정 h4로 나옵니다. 가운데 수는 가정의 모양이 알아서 정해 줍니다. 한 번 더 이어서 a ≤ d를 만들어 주세요."
         "have h4 := le_trans h1 h2, have h5 := le_trans h4 h3, exact h5"
  no_card
  theorem le_chain (a b c d : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) (h3 : c ≤ d) : a ≤ d := by
    have h4 := le_trans h1 h2
    have h5 := le_trans h4 h3
    exact h5

Stage "order.5" "연습: 카드에 수 넣기" practice par: 3
  teaches: "가정이 정해 주지 않는 수 칸은 손으로 채운다"
  hints: "a ≤ a + b는 이미 가진 카드(le_add_right)입니다. 그것을 칠판에 꺼내 놓으면 가정 h와 이을 수 있습니다."
         "have에 le_add_right를 올리면 가정 칸은 없고 수 칸만 두 개 있습니다. a와 b를 넣어서 a ≤ a + b를 꺼내고, le_trans로 h와 이어 주세요."
         "have h2 := le_add_right a b, have h3 := le_trans h2 h, exact h3"
  no_card
  theorem le_of_add_le (a b c : MyNat) (h : a + b ≤ c) : a ≤ c := by
    have h2 := le_add_right a b
    have h3 := le_trans h2 h
    exact h3

Stage "order.6" "가정이 갈림길일 때" theorem par: 5
  teaches: "cases: \"또는\" 가정을 두 갈래로 가르기"
  tactics: ["cases_or"]
  hints: "가정 h는 둘 중 하나가 참이라는 것만 알려 줍니다. 어느 쪽인지 모르므로 두 경우를 다 증명해야 합니다. 이제 cases로 \"또는\" 가정도 가를 수 있습니다."
         "cases를 고르고 h를 탭하면 목표가 둘로 나뉘고, 갈래마다 성립하는 쪽이 h로 남습니다. 갈래마다 h로 a를 바꿔 쓴 다음, 0 ≤ 1은 zero_le로, 1 ≤ 1은 le_refl로 끝내면 됩니다."
         "cases h, rw [h], apply zero_le, rw [h], apply le_refl"
  no_card
  theorem le_one_of (a : MyNat) (h : a = 0 ∨ a = 1) : a ≤ 1 := by
    cases h
    rw [h]
    apply zero_le
    rw [h]
    apply le_refl

Stage "order.7" "한 칸 아래이거나 딱 맞거나" theorem par: 10
  teaches: "꺼낸 수를 0과 다음 수로 나누면 목표의 두 쪽이 된다"
  hints: "a ≤ succ b이면 a는 b 이하이거나, 정확히 succ b입니다. 가정에서 꺼낸 수가 0이냐 아니냐가 바로 그 두 경우입니다."
         "obtain으로 c를 꺼내고 cases c로 나눕니다. 0이면 hc가 a = succ b가 되므로 오른쪽이고, 다음 수 succ d이면 d를 내놓고 왼쪽입니다. hc는 add_zero로, 또는 add_succ와 succ_inj로 다듬어 주세요."
         "obtain h, cases c, right, rw [add_zero] at hc, exact hc, left, use d, rw [add_succ] at hc, apply succ_inj at hc, exact hc"
  theorem le_succ_split (a b : MyNat) (h : a ≤ succ b) : a ≤ b ∨ a = succ b := by
    obtain h
    cases c
    right
    rw [add_zero] at hc
    exact hc
    left
    use d
    rw [add_succ] at hc
    apply succ_inj at hc
    exact hc

Stage "order.8" "같거나, 한 칸 위부터이거나" theorem par: 10
  teaches: "a < b 는 succ a ≤ b 로 적는다"
  hints: "a ≤ b이면 둘이 같거나, b가 a보다 적어도 한 칸 위입니다. 앞 판과 같은 방법으로 풀 수 있습니다."
         "obtain으로 c를 꺼내고 cases c로 나눕니다. 0이면 왼쪽이고(hc에 add_zero), 다음 수 succ d이면 오른쪽에서 d를 내놓습니다. 목표 succ a + d = b는 succ_add, ← add_succ를 쓰면 hc의 모양이 됩니다."
         "obtain h, cases c, left, rw [add_zero] at hc, exact hc, right, use d, rw [succ_add], rw [← add_succ], exact hc"
  theorem eq_or_succ_le (a b : MyNat) (h : a ≤ b) : a = b ∨ succ a ≤ b := by
    obtain h
    cases c
    left
    rw [add_zero] at hc
    exact hc
    right
    use d
    rw [succ_add]
    rw [← add_succ]
    exact hc

Stage "order.9" "어느 둘이든 견줄 수 있다" theorem par: 14
  teaches: "귀납 가정이 \"또는\"이면 가른다"
  hints: "두 수는 언제나 어느 한쪽이 다른 쪽 이하입니다. b에 귀납법을 쓰면 귀납 가정 ih가 \"또는\" 모양이라서 가를 수 있습니다."
         "0일 때는 오른쪽입니다(zero_le). 다음 수일 때는 cases ih로 가릅니다. a ≤ k이면 왼쪽으로 가서 le_succ_of_le를 씁니다. k ≤ a이면 eq_or_succ_le에 넣어서 한 번 더 가릅니다. k = a이면 왼쪽이고(바꿔 쓰면 le_succ_self), succ k ≤ a이면 그대로 오른쪽입니다."
         "induction b, right, apply zero_le, cases ih, left, apply le_succ_of_le, exact ih, apply eq_or_succ_le at ih, cases ih, left, rw [ih], apply le_succ_self, right, exact ih"
  unlocks: ["parity", "suborder"]
  theorem le_total (a b : MyNat) : a ≤ b ∨ b ≤ a := by
    induction b
    right
    apply zero_le
    cases ih
    left
    apply le_succ_of_le
    exact ih
    apply eq_or_succ_le at ih
    cases ih
    left
    rw [ih]
    apply le_succ_self
    right
    exact ih

Stage "order.10" "작거나 같거나, 아니면 크거나" theorem par: 11
  teaches: "카드를 have로 꺼내 놓고 가르기"
  hints: "방금 받은 le_total은 목표와 모양이 달라서 바로 댈 수는 없습니다. 대신 have로 칠판에 꺼내 놓으면 가정이 되고, 가정은 가를 수 있습니다."
         "have에 le_total을 올리고 수 칸에 a와 b를 넣습니다. cases h로 가르면 a ≤ b는 그대로 왼쪽입니다. b ≤ a는 eq_or_succ_le에 넣어서 한 번 더 가릅니다. b = a이면 왼쪽이고(바꿔 쓰면 le_refl), succ b ≤ a이면 오른쪽입니다."
         "have h := le_total a b, cases h, left, exact h, apply eq_or_succ_le at h, cases h, left, rw [h], apply le_refl, right, exact h"
  theorem le_or_lt (a b : MyNat) : a ≤ b ∨ succ b ≤ a := by
    have h := le_total a b
    cases h
    left
    exact h
    apply eq_or_succ_le at h
    cases h
    left
    rw [h]
    apply le_refl
    right
    exact h

Stage "order.11" "부등식끼리 더하기" theorem par: 9
  teaches: "꺼낸 두 수를 더해 내놓고, 네 수의 자리를 맞춘다"
  hints: "작은 것끼리 더하면 큰 것끼리 더한 것 이하입니다. 두 가정에서 수를 하나씩 꺼내 보세요. 내놓을 수는 그 둘의 합입니다."
         "obtain 두 번으로 e와 f를 꺼내고 e + f를 내놓습니다. he와 hf를 거꾸로(←) 써서 b와 d를 펼친 다음, add_assoc, add_left_comm c e f, ← add_assoc로 왼쪽의 자리를 맞춰 주세요."
         "obtain h1, obtain h2, use e + f, rw [← he], rw [← hf], rw [add_assoc], rw [add_left_comm c e f], rw [← add_assoc], rfl"
  tidy_locked
  theorem add_le_add_both (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ b + d := by
    obtain h1
    obtain h2
    use e + f
    rw [← he]
    rw [← hf]
    rw [add_assoc]
    rw [add_left_comm c e f]
    rw [← add_assoc]
    rfl

Stage "order.12" "연습: 0 다음부터는 1 이상" practice par: 3
  teaches: "보스에 쓸 작은 카드 한 장"
  hints: "다음 수는 전부 1 이상입니다. 1에 얼마를 더하면 succ a가 되는지 구하세요."
         "a를 내놓으면 1 + a = succ a가 남습니다. 덧셈 월드의 one_add가 바로 그 등식입니다."
         "use a, rw [one_add], rfl"
  theorem one_le_succ (a : MyNat) : 1 ≤ succ a := by
    use a
    rw [one_add]
    rfl

Stage "order.13" "보스: 거듭제곱은 앞질러 간다" boss par: 12
  teaches: "새로운 것 없음, 귀납 가정을 have로 두 번 쓴다"
  hints: "n < 2 ^ n을 이 게임에서는 succ n ≤ 2 ^ n이라고 적습니다. n에 귀납법을 써 보세요. 다음 수일 때 2 ^ succ k는 2 ^ k를 두 번 더한 거라서, 귀납 가정을 두 번 쓸 수 있습니다."
         "0일 때는 pow_zero와 one_eq_succ_zero로 양변을 같게 만들고 le_refl을 씁니다. 다음 수일 때는 pow_succ, mul_two로 2 ^ k + 2 ^ k를 만들고, ← add_one으로 왼쪽을 succ k + 1로 적습니다. add_le_add_both를 대면 목표가 succ k ≤ 2 ^ k와 1 ≤ 2 ^ k로 나뉩니다. 앞의 것은 ih고, 뒤의 것은 one_le_succ k를 꺼내서 ih와 le_trans로 이으면 나옵니다."
         "induction n, rw [pow_zero], rw [one_eq_succ_zero], apply le_refl, rw [pow_succ], rw [mul_two], rw [← add_one], apply add_le_add_both, exact ih, have h := one_le_succ k, have h2 := le_trans h ih, exact h2"
  unlocks: ["prime"]
  no_card
  theorem lt_two_pow (n : MyNat) : succ n ≤ (2 : MyNat) ^ n := by
    induction n
    rw [pow_zero]
    rw [one_eq_succ_zero]
    apply le_refl
    rw [pow_succ]
    rw [mul_two]
    rw [← add_one]
    apply add_le_add_both
    exact ih
    have h := one_le_succ k
    have h2 := le_trans h ih
    exact h2

Stage "order.c1" "도전: 작으면서 클 수는 없다" challenge par: 3 difficulty: 1
  teaches: "두 가정을 이으면 모순인 가정이 나온다"
  hints: "a ≤ b이면서 동시에 b < a일 수는 없습니다. 두 가정을 이어 보세요."
         "le_trans에 h2, h1을 차례로 넣으면 succ b ≤ b가 나옵니다. 그것을 not_succ_le에 넣으면 False입니다."
         "have h3 := le_trans h2 h1, apply not_succ_le at h3, exact h3"
  no_card
  theorem not_le_and_lt (a b : MyNat) (h1 : a ≤ b) (h2 : succ b ≤ a) : False := by
    have h3 := le_trans h2 h1
    apply not_succ_le at h3
    exact h3

Stage "order.c2" "도전: 이웃한 두 수 사이에는 아무것도 없다" challenge par: 8 difficulty: 2
  teaches: "가정 둘을 받는 카드에 양변 부등식을 넣는다"
  hints: "a와 succ a 사이에 낀 b는 둘 중 하나일 수밖에 없습니다. h1을 '같거나, 한 칸 위부터이거나'로 바꿔서 갈라 보세요."
         "apply eq_or_succ_le at h1을 쓴 다음 cases h1로 가릅니다. a = b이면 왼쪽입니다(바꿔 쓰고 rfl). succ a ≤ b이면 오른쪽이고, le_antisymm에 h2와 h1을 넣으면 b = succ a가 나옵니다."
         "apply eq_or_succ_le at h1, cases h1, left, rw [h1], rfl, right, have h3 := le_antisymm h2 h1, exact h3"
  no_card
  theorem between (a b : MyNat) (h1 : a ≤ b) (h2 : b ≤ succ a) : b = a ∨ b = succ a := by
    apply eq_or_succ_le at h1
    cases h1
    left
    rw [h1]
    rfl
    right
    have h3 := le_antisymm h2 h1
    exact h3

Stage "order.c3" "도전: 베르누이 부등식" challenge par: 18 difficulty: 3
  teaches: "귀납 가정에서 꺼낸 식으로 거듭제곱을 바꿔 쓰고, 부등식끼리 더한다"
  hints: "(1 + a) ^ n은 1 + n * a보다 작지 않습니다. n에 귀납법을 써 보세요. 다음 수일 때는 귀납 가정에서 수를 꺼내서 (1 + a) ^ k를 1 + k * a + c로 바꿔 쓸 수 있습니다."
         "0일 때는 zero_mul, add_zero, pow_zero, le_refl 순서입니다. 다음 수일 때는 pow_succ를 쓴 다음 obtain ih, ← hc로 바꿔 쓰고 mul_add, mul_one으로 펼칩니다. 왼쪽은 succ_mul, ← add_assoc로 1 + k * a + a로 만들고 add_le_add_both를 댑니다. 앞 조각은 le_add_right로 끝나고, 뒤 조각은 add_assoc, add_mul, one_mul로 a ≤ a + … 모양을 만들면 le_add_right로 끝납니다."
         "induction n, rw [zero_mul], rw [add_zero], rw [pow_zero], apply le_refl, rw [pow_succ], obtain ih, rw [← hc], rw [mul_add], rw [mul_one], rw [succ_mul], rw [← add_assoc], apply add_le_add_both, apply le_add_right, rw [add_assoc], rw [add_mul], rw [one_mul], apply le_add_right"
  no_card
  tidy_locked
  theorem bernoulli (a n : MyNat) : 1 + n * a ≤ (1 + a) ^ n := by
    induction n
    rw [zero_mul]
    rw [add_zero]
    rw [pow_zero]
    apply le_refl
    rw [pow_succ]
    obtain ih
    rw [← hc]
    rw [mul_add]
    rw [mul_one]
    rw [succ_mul]
    rw [← add_assoc]
    apply add_le_add_both
    apply le_add_right
    rw [add_assoc]
    rw [add_mul]
    rw [one_mul]
    apply le_add_right

end MyNat

namespace Garden

def World.order : WorldData where
  id := "order"
  name := "순서"
  requires := List.cons "inequality.9" <| List.cons "pow.2" List.nil
  stages := List.cons Stage.«order.1» <| List.cons Stage.«order.2» <| List.cons Stage.«order.3» <|
    List.cons Stage.«order.4» <| List.cons Stage.«order.5» <| List.cons Stage.«order.6» <|
    List.cons Stage.«order.7» <| List.cons Stage.«order.8» <| List.cons Stage.«order.9» <|
    List.cons Stage.«order.10» <| List.cons Stage.«order.11» <| List.cons Stage.«order.12» <|
    List.cons Stage.«order.13» <|
    List.cons Stage.«order.c1» <| List.cons Stage.«order.c2» <| List.cons Stage.«order.c3» List.nil

end Garden
