module

prelude
public import Garden.World.Integer
public import Garden.World.Order
import Garden.StageCmd
import Garden.Tactic

/-!
# 짝과 홀 (본줄기 12스테이지, 도전 2)

정수론 보스와 순서 9번(`le_total`)이 함께 연다. 새 조작도 새 규칙 카드도 없다. 순서 월드에서 배운
`have` 와 "또는" 가정 가르기를 정수론의 카드에 쓴다.

홀수는 따로 정의하지 않는다. "다음 수가 짝수인 수"(`2 ∣ succ n`)로 적는다.

* 1~6번은 "나누어떨어짐에서 지우기"로 가는 길이다. 1번이 가정을 뒤집는 카드 `eq_symm` 을 주고,
  3번과 4번이 몫의 크기에 따른 두 경우를, 5번이 `le_total` 로 둘을 묶는다.
* 7~9번은 짝과 홀의 기본이다: 1은 짝수가 아니다, 어느 수든 짝수이거나 홀수다, 둘 다일 수는 없다.
* 10번부터는 번 카드를 꺼내 쓰는 판이다. 11번 "제곱이 짝수면"은 정수론 보스의 카드가 결정타다.

여는 조건이 정수론 보스와 순서 9번이라 뺄셈, 우듬지, 순서 10번부터의 카드와 거듭제곱 3번부터의 카드는 쓰지 않는다.
도전 판의 카드(`le_of_dvd_succ`)에도 기대지 않는다.
-/

public section

namespace MyNat

Stage "parity.1" "뒤집어도 같은 말" theorem par: 2
  teaches: "등식 가정은 좌우를 뒤집어도 같은 말이다"
  hints: "a = b와 b = a는 같은 뜻입니다. 가정 h로 목표를 바꿔 쓰면 양변이 같아집니다."
         "rw [h]는 목표의 a를 b로 바꿔 줍니다. 그러면 b = b가 남고 rfl로 닫을 수 있습니다. 이 판을 깨면 가정을 뒤집어 주는 카드 eq_symm을 받습니다."
         "rw [h], rfl"
  theorem eq_symm (a b : MyNat) (h : a = b) : b = a := by
    rw [h]
    rfl

Stage "parity.2" "연습: 뒤집어서 넣기" practice par: 3
  teaches: "카드가 받는 모양이 되도록 가정을 먼저 뒤집는다"
  hints: "소거 월드의 add_right_eq_self는 a + b = a 모양의 가정을 받습니다. 그런데 지금 가정은 좌우가 반대입니다."
         "방금 받은 eq_symm에 h를 넣으면 a + b = a로 뒤집힙니다. 그다음 add_right_eq_self에 넣으면 b = 0이 됩니다."
         "apply eq_symm at h, apply add_right_eq_self at h, exact h"
  no_card
  theorem eq_zero_of_self_eq_add (a b : MyNat) (h : a = a + b) : b = 0 := by
    apply eq_symm at h
    apply add_right_eq_self at h
    exact h

Stage "parity.3" "몫이 더 클 때" theorem par: 6
  teaches: "가정 안에서 같은 조각을 지우면 내놓을 수가 남는다"
  hints: "a의 e배가 a의 d배에 c를 더한 것이고, d ≤ e입니다. e를 d + (얼마)로 펼쳐 보세요. 양변에 a * d가 보일 것입니다."
         "obtain으로 hle에서 f를 꺼내고(hf : d + f = e), hf를 거꾸로 써서 h의 e를 d + f로 바꿉니다. mul_add로 펼치면 a * d + a * f = a * d + c가 되고, add_left_cancel로 앞의 a * d를 지울 수 있습니다. 남은 a * f = c는 f를 내놓으면 꼭 맞는 모양입니다."
         "obtain hle, rw [← hf] at h, rw [mul_add] at h, apply add_left_cancel at h, use f, exact h"
  theorem dvd_cancel_ge (a d e c : MyNat) (h : a * e = a * d + c) (hle : d ≤ e) : a ∣ c := by
    obtain hle
    rw [← hf] at h
    rw [mul_add] at h
    apply add_left_cancel at h
    use f
    exact h

Stage "parity.4" "몫이 더 작을 때" theorem par: 9
  teaches: "더했는데 그대로라면 더한 것은 0이다"
  hints: "이번에는 e ≤ d입니다. 작은 쪽의 a배가 큰 쪽의 a배에 c를 더한 것이라면, c가 설 자리가 없습니다. d를 e + (얼마)로 펼쳐 보세요."
         "obtain을 쓴 다음 ← hf와 mul_add로 h를 a * e = a * e + a * f + c로 만들고, add_assoc로 뒤를 묶습니다. eq_symm으로 뒤집으면 add_right_eq_self가 받는 모양이라서 a * f + c = 0이 나옵니다. add_comm으로 c를 앞에 두면 eq_zero_of_add_eq_zero로 c = 0을 얻을 수 있습니다."
         "obtain hle, rw [← hf] at h, rw [mul_add] at h, rw [add_assoc] at h, apply eq_symm at h, apply add_right_eq_self at h, rw [add_comm] at h, apply eq_zero_of_add_eq_zero at h, exact h"
  theorem dvd_cancel_le (a d e c : MyNat) (h : a * e = a * d + c) (hle : e ≤ d) : c = 0 := by
    obtain hle
    rw [← hf] at h
    rw [mul_add] at h
    rw [add_assoc] at h
    apply eq_symm at h
    apply add_right_eq_self at h
    rw [add_comm] at h
    apply eq_zero_of_add_eq_zero at h
    exact h

Stage "parity.5" "나누어떨어짐에서 지우기" theorem par: 10
  teaches: "le_total을 꺼내 가르고, 갈래마다 맞는 카드에 가정 둘을 넣는다"
  hints: "b도 b + c도 a의 배수라면 c도 a의 배수입니다. 두 가정에서 몫을 꺼내면 앞의 두 판과 같은 식이 나옵니다. 어느 몫이 더 큰지는 모르므로 두 경우를 다 봐야 합니다."
         "obtain 두 번으로 d와 e를 꺼내고, ← hd로 he의 b를 a * d로 바꿉니다. have에 le_total을 올려서 d와 e를 넣고 cases로 가릅니다. d ≤ e이면 dvd_cancel_ge에 he와 h를 넣은 것이 목표입니다. e ≤ d이면 dvd_cancel_le로 c = 0을 얻고, 바꿔 쓰면 dvd_zero로 끝납니다."
         "obtain h1, obtain h2, rw [← hd] at he, have h := le_total d e, cases h, have h2 := dvd_cancel_ge he h, exact h2, have h2 := dvd_cancel_le he h, rw [h2], apply dvd_zero"
  theorem dvd_cancel (a b c : MyNat) (h1 : a ∣ b) (h2 : a ∣ b + c) : a ∣ c := by
    obtain h1
    obtain h2
    rw [← hd] at he
    have h := le_total d e
    cases h
    have h2 := dvd_cancel_ge he h
    exact h2
    have h2 := dvd_cancel_le he h
    rw [h2]
    apply dvd_zero

Stage "parity.6" "연습: 이웃한 두 수의 공약수" practice par: 3
  teaches: "다음 수는 하나를 더한 수다. 그렇게 적으면 지우기 카드가 받는다"
  hints: "b와 succ b를 둘 다 나누는 수는 그 차이인 1도 나눕니다. succ b를 b + 1로 적으면 방금 받은 카드에 맞는 모양이 됩니다."
         "add_one을 거꾸로 써서 h2를 a ∣ b + 1로 바꿉니다. have에 dvd_cancel을 올리고 h1과 h2를 넣으면 a ∣ 1이 나옵니다."
         "rw [← add_one] at h2, have h3 := dvd_cancel h1 h2, exact h3"
  theorem dvd_one_of_dvd_succ (a b : MyNat) (h1 : a ∣ b) (h2 : a ∣ succ b) : a ∣ 1 := by
    rw [← add_one] at h2
    have h3 := dvd_cancel h1 h2
    exact h3

Stage "parity.7" "1은 짝수가 아니다" theorem par: 13
  teaches: "꺼낸 몫을 0과 다음 수로 나누면 두 경우 모두 모순이다"
  cards: [two_eq_succ_one, one_eq_succ_zero]
  hints: "2 ∣ 1에서 몫 c를 꺼내면 2 * c = 1입니다. c가 0이면 왼쪽이 0이고, 0이 아니면 왼쪽이 2 이상입니다. 어느 쪽이든 1이 될 수가 없습니다."
         "obtain h를 쓰고 cases c로 나눕니다. 0일 때는 mul_zero로 0 = 1을 만들고 zero_ne_one에 넣습니다. 다음 수일 때는 mul_succ로 펼친 다음 숫자를 succ로 풀고(two_eq_succ_one, one_eq_succ_zero) add_succ로 succ를 밖으로 꺼냅니다. succ_inj로 한 겹 벗기고 한 번 더 꺼내면 succ (…) = 0이라서 succ_ne_zero로 끝납니다."
         "obtain h, cases c, rw [mul_zero] at hc, apply zero_ne_one at hc, exact hc, rw [mul_succ] at hc, rw [two_eq_succ_one] at hc, rw [add_succ] at hc, rw [one_eq_succ_zero] at hc, apply succ_inj at hc, rw [add_succ] at hc, apply succ_ne_zero at hc, exact hc"
  theorem not_even_one (h : (2 : MyNat) ∣ 1) : False := by
    obtain h
    cases c
    rw [mul_zero] at hc
    apply zero_ne_one at hc
    exact hc
    rw [mul_succ] at hc
    rw [two_eq_succ_one] at hc
    rw [add_succ] at hc
    rw [one_eq_succ_zero] at hc
    apply succ_inj at hc
    rw [add_succ] at hc
    apply succ_ne_zero at hc
    exact hc

Stage "parity.8" "짝수이거나, 다음 수가 짝수이거나" theorem par: 15
  teaches: "귀납 가정이 \"또는\"이면 가르고, 갈래마다 반대쪽을 고른다"
  hints: "어떤 수든 짝수이거나 홀수입니다. 홀수는 '다음 수가 짝수인 수'라고 적습니다. n에 귀납법을 쓰면 짝과 홀이 한 칸마다 자리를 바꿉니다."
         "0일 때는 왼쪽입니다(dvd_zero). 다음 수일 때는 cases ih로 가릅니다. 2 ∣ k이면 오른쪽입니다. 몫 c를 꺼내서 succ c를 내놓고, mul_succ, hc로 k + 2를 만든 다음 two_eq_succ_one, add_succ, add_one으로 succ (succ k)와 맞춥니다. 2 ∣ succ k이면 그것이 그대로 왼쪽입니다."
         "induction n, left, apply dvd_zero, cases ih, right, obtain ih, use succ c, rw [mul_succ], rw [hc], rw [two_eq_succ_one], rw [add_succ], rw [add_one], rfl, left, exact ih"
  theorem even_or_succ_even (n : MyNat) : 2 ∣ n ∨ 2 ∣ succ n := by
    induction n
    left
    apply dvd_zero
    cases ih
    right
    obtain ih
    use succ c
    rw [mul_succ]
    rw [hc]
    rw [two_eq_succ_one]
    rw [add_succ]
    rw [add_one]
    rfl
    left
    exact ih

Stage "parity.9" "연습: 짝수이면서 홀수일 수는 없다" practice par: 3
  teaches: "번 카드 두 장을 이으면 False가 나온다"
  hints: "n도 succ n도 짝수라면, 2가 이웃한 두 수를 같이 나누는 셈입니다. 6번 카드가 그럴 때 무엇이라고 했는지 떠올려 보세요."
         "have에 dvd_one_of_dvd_succ를 올리고 h1, h2를 넣으면 2 ∣ 1이 나옵니다. 그것을 not_even_one에 넣으면 False입니다."
         "have h3 := dvd_one_of_dvd_succ h1 h2, apply not_even_one at h3, exact h3"
  theorem not_even_and_odd (n : MyNat) (h1 : 2 ∣ n) (h2 : 2 ∣ succ n) : False := by
    have h3 := dvd_one_of_dvd_succ h1 h2
    apply not_even_one at h3
    exact h3

Stage "parity.10" "세 칸 떨어진 수와의 곱" theorem par: 13
  teaches: "짝인지 홀인지로 경우를 나누면 귀납법이 필요 없다"
  cards: [three_eq_succ_two]
  hints: "n과 n + 3 중에 하나는 꼭 짝수입니다. 8번 카드를 n에 대고 꺼내서 갈라 보세요. 귀납법은 안 써도 됩니다."
         "have h := even_or_succ_even n을 쓰고 cases h로 가릅니다. n이 짝수이면 dvd_mul_of_dvd_left를 대고 h를 내밉니다. succ n이 짝수이면 dvd_mul_of_dvd_right로 2 ∣ n + 3을 만들고, three_eq_succ_two, add_succ, ← succ_add로 succ n + 2로 고칩니다. dvd_add로 쪼개면 앞 조각은 h입니다. 뒤 조각 2 ∣ 2는 1을 내놓고 mul_one으로 닫으면 됩니다."
         "have h := even_or_succ_even n, cases h, apply dvd_mul_of_dvd_left, exact h, apply dvd_mul_of_dvd_right, rw [three_eq_succ_two], rw [add_succ], rw [← succ_add], apply dvd_add, exact h, use 1, rw [mul_one], rfl"
  theorem even_mul_add_three (n : MyNat) : 2 ∣ n * (n + 3) := by
    have h := even_or_succ_even n
    cases h
    apply dvd_mul_of_dvd_left
    exact h
    apply dvd_mul_of_dvd_right
    rw [three_eq_succ_two]
    rw [add_succ]
    rw [← succ_add]
    apply dvd_add
    exact h
    use 1
    rw [mul_one]
    rfl

Stage "parity.11" "제곱이 짝수면" theorem par: 4
  teaches: "이미 아는 짝수를 꺼내 놓고, 거기서 짝수인 조각을 지운다"
  hints: "n * n이 짝수이면 n도 짝수입니다. 정수론 보스에서 번 카드를 보면 n * succ n은 언제나 짝수입니다. 펼치면 n * n + n입니다."
         "have에 even_mul_succ를 올리고 n을 넣어서 꺼냅니다. mul_succ로 2 ∣ n * n + n으로 펼치면 dvd_cancel이 받는 모양입니다. h와 h2를 넣으면 짝수인 n * n이 지워지고 2 ∣ n이 남습니다."
         "have h2 := even_mul_succ n, rw [mul_succ] at h2, have h3 := dvd_cancel h h2, exact h3"
  theorem even_of_even_sq (n : MyNat) (h : 2 ∣ n * n) : 2 ∣ n := by
    have h2 := even_mul_succ n
    rw [mul_succ] at h2
    have h3 := dvd_cancel h h2
    exact h3

Stage "parity.12" "보스: 짝수인 제곱수는 네 배수" boss par: 8
  teaches: "새로운 것 없음, 앞 판의 카드로 n을 2의 배수로 적는다"
  hints: "n * n이 짝수이면 n * n은 4의 배수이기도 합니다. 먼저 n이 짝수라는 것을 꺼내고, n을 2 * c로 적어 보세요."
         "have에 even_of_even_sq를 올리고 h를 넣으면 2 ∣ n이 나옵니다. obtain으로 c를 꺼내고, hc를 거꾸로 써서 n을 2 * c로 바꿉니다. 목표 2 * 2 ∣ 2 * c * (2 * c)에서 mul_assoc와 mul_left_comm을 차례로 쓰면 오른쪽이 c * (2 * (2 * c))가 됩니다. dvd_mul_of_dvd_right로 앞의 c를 떼어 내고, ← mul_assoc로 2 * 2 * c를 만들면 dvd_mul_right로 닫을 수 있습니다."
         "have h2 := even_of_even_sq h, obtain h2, rw [← hc], rw [mul_assoc], rw [mul_left_comm], apply dvd_mul_of_dvd_right, rw [← mul_assoc], apply dvd_mul_right"
  unlocks: ["prime"]
  no_card
  tidy_locked
  theorem four_dvd_of_even_sq (n : MyNat) (h : 2 ∣ n * n) : 2 * 2 ∣ n * n := by
    have h2 := even_of_even_sq h
    obtain h2
    rw [← hc]
    rw [mul_assoc]
    rw [mul_left_comm]
    apply dvd_mul_of_dvd_right
    rw [← mul_assoc]
    apply dvd_mul_right

Stage "parity.c1" "도전: 제곱이 홀수면" challenge par: 6 difficulty: 2
  teaches: "경우를 나눠, 있을 수 없는 쪽을 False로 지운다"
  hints: "n * n이 홀수이면 n도 홀수입니다. n은 짝수 아니면 홀수입니다. 짝수인 경우가 왜 있을 수 없는지만 보이면 됩니다."
         "have h2 := even_or_succ_even n을 쓰고 cases h2로 가릅니다. n이 짝수이면 dvd_mul_of_dvd_left에 h2와 n을 넣어서 2 ∣ n * n을 만듭니다. 그것과 h를 not_even_and_odd에 넣으면 False가 나오고, contradiction으로 그 갈래를 닫습니다. 다른 갈래는 h2가 그대로 목표입니다."
         "have h2 := even_or_succ_even n, cases h2, have h3 := dvd_mul_of_dvd_left h2 n, have h4 := not_even_and_odd h3 h, contradiction, exact h2"
  no_card
  theorem odd_of_odd_sq (n : MyNat) (h : 2 ∣ succ (n * n)) : 2 ∣ succ n := by
    have h2 := even_or_succ_even n
    cases h2
    have h3 := dvd_mul_of_dvd_left h2 n
    have h4 := not_even_and_odd h3 h
    contradiction
    exact h2

Stage "parity.c2" "도전: 홀수의 제곱은 홀수" challenge par: 10 difficulty: 3
  teaches: "아는 짝수 둘을 꺼내, 하나가 다른 하나에 무엇을 더한 것인지로 고쳐 쓴다"
  hints: "succ n이 짝수이면 succ n * succ n도 짝수입니다. 펼치면 n * n, n이 두 번, 그리고 1이 나옵니다. n + n은 이미 아는 짝수입니다."
         "dvd_mul_of_dvd_left에 h와 succ n을 넣어서 2 ∣ succ n * succ n을, even_add_self에 n을 넣어서 2 ∣ n + n을 꺼냅니다. 앞의 것을 succ_mul, mul_succ, add_succ, add_assoc, ← succ_add, add_comm으로 2 ∣ n + n + succ (n * n)까지 고치면 dvd_cancel로 n + n을 지울 수 있습니다."
         "have h2 := dvd_mul_of_dvd_left h (succ n), have h3 := even_add_self n, rw [succ_mul] at h2, rw [mul_succ] at h2, rw [add_succ] at h2, rw [add_assoc] at h2, rw [← succ_add] at h2, rw [add_comm] at h2, have h4 := dvd_cancel h3 h2, exact h4"
  no_card
  tidy_locked
  theorem odd_sq (n : MyNat) (h : 2 ∣ succ n) : 2 ∣ succ (n * n) := by
    have h2 := dvd_mul_of_dvd_left h (succ n)
    have h3 := even_add_self n
    rw [succ_mul] at h2
    rw [mul_succ] at h2
    rw [add_succ] at h2
    rw [add_assoc] at h2
    rw [← succ_add] at h2
    rw [add_comm] at h2
    have h4 := dvd_cancel h3 h2
    exact h4

end MyNat

namespace Garden

def World.parity : WorldData where
  id := "parity"
  name := "짝과 홀"
  requires := List.cons "integer.9" <| List.cons "order.9" List.nil
  stages := List.cons Stage.«parity.1» <| List.cons Stage.«parity.2» <| List.cons Stage.«parity.3» <|
    List.cons Stage.«parity.4» <| List.cons Stage.«parity.5» <| List.cons Stage.«parity.6» <|
    List.cons Stage.«parity.7» <| List.cons Stage.«parity.8» <| List.cons Stage.«parity.9» <|
    List.cons Stage.«parity.10» <| List.cons Stage.«parity.11» <| List.cons Stage.«parity.12» <|
    List.cons Stage.«parity.c1» <| List.cons Stage.«parity.c2» List.nil

end Garden
