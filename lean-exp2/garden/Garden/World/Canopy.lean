module

prelude
public import Garden.World.Power
public import Garden.World.Integer
import Garden.StageCmd
import Garden.Tactic

/-!
# 우듬지 (본줄기 9스테이지, 도전 3)

거듭제곱, 부등식, 정수론의 보스를 모두 깨면 열린다. 새 조작도 새 규칙 카드도 없다.
여러 월드의 카드를 한 판에서 섞어 쓰는 곳이다: 거듭제곱과 약수(1~3번), 곱셈과 순서(4~7번),
귀납과 순서(8번), 그리고 소거·부등식·곱셈이 모이는 보스.

보스 "곱셈에서 지우기"는 `b ≤ c` 를 가정으로 준다. 가정 없이 증명하려면 "두 수는 어느 한쪽이 작거나 같다"와
"또는" 가정을 나누는 조작이 필요하고, 그것은 1.5 의 순서 월드에서 한다.

값 칩에는 `^` 를 더한 판이 있다(2번, 8번). 칩은 계산기처럼 지금 값 전체에 연산을 거니,
내놓는 값은 왼쪽부터 차례로 만들 수 있는 모양이어야 한다(`2 ^ k + c` 는 되고 `c + 2 ^ k` 는 안 된다).
-/

public section

namespace MyNat

Stage "canopy.1" "거듭제곱은 밑의 배수" theorem par: 3
  teaches: "거듭제곱을 한 겹 펼치면 곱이고, 곱은 정수론의 카드가 알아본다"
  hints: "a를 한 번 이상 곱한 수입니다. 한 겹만 펼쳐 보면 a가 곱해진 모양이 보입니다."
         "pow_succ로 a ^ n * a를 만들고 mul_comm으로 a * a ^ n으로 뒤집어 주세요. 정수론 첫 판의 카드 dvd_mul_right가 바로 그 뜻입니다."
         "rw [pow_succ], rw [mul_comm], apply dvd_mul_right"
  theorem dvd_pow_succ (a n : MyNat) : a ∣ a ^ succ n := by
    rw [pow_succ]
    rw [mul_comm]
    apply dvd_mul_right

Stage "canopy.2" "약수의 거듭제곱" theorem par: 5
  teaches: "꺼낸 수를 거듭제곱해서 내놓는다. 확인은 '곱의 거듭제곱'을 거꾸로 써서 한다"
  hints: "b가 a의 c배라면, b ^ n은 a ^ n의 몇 배인지 구하세요. 재료 칩에 ^ 도 있습니다."
         "h를 펼치면 c와 hc : a * c = b가 나옵니다. c ^ n을 내놓으면 a ^ n * c ^ n = b ^ n이 남습니다. mul_pow를 거꾸로 써서 (a * c) ^ n으로 모으면 hc를 쓸 수 있습니다."
         "obtain h, use c ^ n, rw [← mul_pow], rw [hc], rfl"
  use_ops: ["^"]
  theorem pow_dvd_pow (a b n : MyNat) (h : a ∣ b) : a ^ n ∣ b ^ n := by
    obtain h
    use c ^ n
    rw [← mul_pow]
    rw [hc]
    rfl

Stage "canopy.3" "연습: 짝수의 거듭제곱" practice par: 3
  teaches: "카드를 목표에 대면 목표가 카드의 가정으로 바뀐다. 거듭제곱도 펼치면 곱이다"
  hints: "한 겹 펼치면 a ^ n * a입니다. 뒤에 곱해진 a가 짝수입니다."
         "pow_succ로 펼친 다음 apply로 dvd_mul_of_dvd_right를 목표에 대면 목표가 2 ∣ a로 바뀝니다. 그것은 가정 h입니다."
         "rw [pow_succ], apply dvd_mul_of_dvd_right, exact h"
  no_card
  theorem even_pow_succ (a n : MyNat) (h : 2 ∣ a) : 2 ∣ a ^ succ n := by
    rw [pow_succ]
    apply dvd_mul_of_dvd_right
    exact h

Stage "canopy.4" "양쪽에 곱해도 순서가 남는다" theorem par: 5
  teaches: "꺼낸 수에 곱해서 내놓고 분배 법칙을 거꾸로 써서 확인한다"
  hints: "a에 d를 더하면 b입니다. 그러면 a * c에 무엇을 더해야 b * c가 되는지 구하세요."
         "h를 펼치면 d와 hd : a + d = b가 나옵니다. d * c를 내놓으면 a * c + d * c = b * c가 남습니다. add_mul을 거꾸로 써서 (a + d) * c로 모으면 hd를 쓸 수 있습니다."
         "obtain h, use d * c, rw [← add_mul], rw [hd], rfl"
  theorem mul_le_mul_right (a b c : MyNat) (h : a ≤ b) : a * c ≤ b * c := by
    obtain h
    use d * c
    rw [← add_mul]
    rw [hd]
    rfl

Stage "canopy.5" "연습: 앞에 곱해도" practice par: 4
  teaches: "순서를 뒤집으면 방금 받은 카드의 모양이 된다"
  hints: "c가 뒤에 있었다면 방금 받은 카드가 맞았을 것입니다."
         "mul_comm에 자리를 골라서 c * a를 a * c로, c * b를 b * c로 뒤집어 주세요. 그러면 mul_le_mul_right의 결론과 같은 모양이라, apply로 목표에 대면 목표가 a ≤ b로 바뀝니다."
         "rw [mul_comm c a], rw [mul_comm c b], apply mul_le_mul_right, exact h"
  theorem mul_le_mul_left (a b c : MyNat) (h : a ≤ b) : c * a ≤ c * b := by
    rw [mul_comm c a]
    rw [mul_comm c b]
    apply mul_le_mul_right
    exact h

Stage "canopy.6" "1 이상을 곱하면 줄지 않는다" theorem par: 6
  teaches: "짝이 없으면 만든다: a는 a * 1이기도 하다"
  hints: "b는 1에 c를 더한 수입니다. 그러면 a * b는 a에 무엇을 더한 수인지 구하세요."
         "h를 펼치면 c와 hc : 1 + c = b가 나옵니다. a * c를 내놓으면 a + a * c = a * b가 남습니다. mul_one을 거꾸로 써서 맨 앞의 a 한 곳만 a * 1로 바꾸면, mul_add를 거꾸로 써서 a * (1 + c)로 모을 수 있고 hc를 쓸 수 있습니다."
         "obtain h, use a * c, nth_rw 1 [← mul_one a], rw [← mul_add], rw [hc], rfl"
  theorem le_mul_of_one_le (a b : MyNat) (h : 1 ≤ b) : a ≤ a * b := by
    obtain h
    use a * c
    nth_rw 1 [← mul_one a]
    rw [← mul_add]
    rw [hc]
    rfl

Stage "canopy.7" "연습: 제곱하면 줄지 않는다" practice par: 7
  teaches: "0일 때와 다음 수일 때 이유가 다르면 먼저 경우를 나눈다"
  hints: "a가 0이면, 0은 어떤 수보다도 작거나 같습니다. a가 다음 수이면 1 이상을 곱한 셈입니다."
         "cases로 a를 나눠 주세요. a가 0이면 zero_le로 끝납니다. a가 succ d이면 pow_two로 succ d * succ d로 펼치고 le_mul_of_one_le를 목표에 대면 1 ≤ succ d가 남습니다. d를 내놓고 one_add로 정리하면 됩니다."
         "cases a, apply zero_le, rw [pow_two], apply le_mul_of_one_le, use d, rw [one_add], rfl"
  no_card
  theorem le_sq (a : MyNat) : a ≤ a ^ 2 := by
    cases a
    apply zero_le
    rw [pow_two]
    apply le_mul_of_one_le
    use d
    rw [one_add]
    rfl

Stage "canopy.8" "2의 거듭제곱은 1 이상" theorem par: 10
  teaches: "귀납 가정도 펼쳐서 꺼낼 수 있다"
  hints: "n에 귀납법을 써 보세요. 귀납 가정 ih는 1에 무언가를 더하면 2 ^ k가 된다는 뜻입니다."
         "0일 때는 pow_zero로 1 ≤ 1을 만들면 le_refl로 끝납니다. 귀납 단계에서는 pow_succ와 mul_two로 목표를 1 ≤ 2 ^ k + 2 ^ k로 펼치고, ih를 obtain으로 펼쳐서 c와 hc : 1 + c = 2 ^ k를 꺼냅니다. 2 ^ k + c를 내놓고 add_left_comm으로 1을 안으로 넣으면 hc를 쓸 수 있습니다."
         "induction n, rw [pow_zero], apply le_refl, rw [pow_succ], rw [mul_two], obtain ih, use (2 ^ k) + c, rw [add_left_comm], rw [hc], rfl"
  use_ops: ["^"]
  theorem one_le_two_pow (n : MyNat) : 1 ≤ (2 : MyNat) ^ n := by
    induction n
    rw [pow_zero]
    apply le_refl
    rw [pow_succ]
    rw [mul_two]
    obtain ih
    use (2 ^ k) + c
    rw [add_left_comm]
    rw [hc]
    rfl

Stage "canopy.9" "보스: 곱셈에서 지우기" boss par: 12
  teaches: "새로운 것 없음, 꺼내고 펼치고 지우고 나누는 일이 한 판에 모인다"
  hints: "c는 b에 d를 더한 수입니다. 그 d가 0이라는 것을 보이면 됩니다."
         "hle를 펼쳐서 hd : b + d = c를 꺼내고, hd를 거꾸로 써서 h의 c를 b + d로 바꾼 다음 mul_add로 펼치면 succ a * b = succ a * b + succ a * d가 됩니다. add_zero를 거꾸로 써서 왼쪽을 succ a * b + 0으로 만들면 add_left_cancel로 0 = succ a * d가 남습니다. 이제 cases로 d를 나눕니다. d가 0이면 hd를 add_zero로 다듬은 것이 목표입니다. d가 다음 수이면 mul_succ와 add_succ로 h의 오른쪽이 다음 수가 돼서 모순입니다."
         "obtain hle, rw [← hd] at h, rw [mul_add] at h, nth_rw 1 [← add_zero (succ a * b)] at h, apply add_left_cancel at h, cases d, rw [add_zero] at hd, exact hd, rw [mul_succ] at h, rw [add_succ] at h, apply zero_ne_succ at h, contradiction"
  unlocks: ["prime"]
  no_card
  theorem mul_left_cancel_of_le (a b c : MyNat) (h : succ a * b = succ a * c) (hle : b ≤ c) : b = c := by
    obtain hle
    rw [← hd] at h
    rw [mul_add] at h
    nth_rw 1 [← add_zero (succ a * b)] at h
    apply add_left_cancel at h
    cases d
    rw [add_zero] at hd
    exact hd
    rw [mul_succ] at h
    rw [add_succ] at h
    apply zero_ne_succ at h
    contradiction

Stage "canopy.c1" "도전: 거듭제곱은 줄지 않는다" challenge par: 3 difficulty: 1
  teaches: "한 겹 펼치면 이 월드에서 받은 카드의 모양이다"
  hints: "한 겹 펼치면 a ^ n에 a를 곱한 것입니다. 그리고 a는 1 이상입니다."
         "pow_succ로 a ^ n * a로 펼치면 le_mul_of_one_le의 결론과 같은 모양입니다. apply로 목표에 대면 1 ≤ a가 남는데, 그것은 가정 h입니다."
         "rw [pow_succ], apply le_mul_of_one_le, exact h"
  no_card
  theorem pow_le_pow_succ (a n : MyNat) (h : 1 ≤ a) : a ^ n ≤ a ^ succ n := by
    rw [pow_succ]
    apply le_mul_of_one_le
    exact h

Stage "canopy.c2" "도전: 짝수의 제곱은 4의 배수" challenge par: 7 difficulty: 2
  teaches: "꺼낸 수를 제곱해서 내놓고, 네 수의 곱을 같은 순서로 맞춘다"
  hints: "a가 2의 c배라면, a * a는 2 * 2의 몇 배인지 구하세요."
         "h를 펼치면 c와 hc : 2 * c = a가 나옵니다. c * c를 내놓고 hc를 거꾸로 써서 목표의 a를 2 * c로 바꾸면 2 * 2 * (c * c) = 2 * c * (2 * c)가 남습니다. mul_assoc를 두 번 써서 양변 괄호를 뒤로 모으고, mul_left_comm에 c, 2, c를 지정해서 오른쪽의 c와 2를 바꾸면 같은 모양이 됩니다."
         "obtain h, use c * c, rw [← hc], rw [mul_assoc] 두 번, rw [mul_left_comm c 2 c], rfl"
  no_card
  tidy_locked
  theorem four_dvd_sq (a : MyNat) (h : 2 ∣ a) : 2 * 2 ∣ a * a := by
    obtain h
    use c * c
    rw [← hc]
    rw [mul_assoc]
    rw [mul_assoc]
    rw [mul_left_comm c 2 c]
    rfl

Stage "canopy.c3" "도전: 2의 거듭제곱은 0이 아니다" challenge par: 10 difficulty: 3
  teaches: "귀납, ≠, 소거가 한 판에 모인다: 두 배가 0이면 원래 수도 0이다"
  hints: "n에 귀납법을 써 보세요. 귀납 단계에서는 2 ^ succ k = 0이라고 가정하고, 그것을 귀납 가정까지 끌고 가면 됩니다."
         "0일 때는 pow_zero로 1 ≠ 0을 만들고 1을 succ 0으로 펼치면 succ_ne_zero가 바로 그 뜻입니다. 귀납 단계에서는 intro로 2 ^ succ k = 0을 가정 h로 받고, pow_succ와 mul_two로 h를 2 ^ k + 2 ^ k = 0으로 펼칩니다. 합이 0이면 앞의 수도 0이므로 eq_zero_of_add_eq_zero로 2 ^ k = 0을 만들면, 귀납 가정 ih가 그것을 막아 주는 화살표입니다."
         "induction n, rw [pow_zero], rw [one_eq_succ_zero], apply succ_ne_zero, intro, rw [pow_succ] at h, rw [mul_two] at h, apply eq_zero_of_add_eq_zero at h, apply ih at h, exact h"
  no_card
  theorem two_pow_ne_zero (n : MyNat) : (2 : MyNat) ^ n ≠ 0 := by
    induction n
    rw [pow_zero]
    rw [one_eq_succ_zero]
    apply succ_ne_zero
    intro
    rw [pow_succ] at h
    rw [mul_two] at h
    apply eq_zero_of_add_eq_zero at h
    apply ih at h
    exact h

end MyNat

namespace Garden

def World.canopy : WorldData where
  id := "canopy"
  name := "우듬지"
  requires := List.cons "pow.14" <| List.cons "inequality.9" <| List.cons "integer.9" List.nil
  stages := List.cons Stage.«canopy.1» <| List.cons Stage.«canopy.2» <|
    List.cons Stage.«canopy.3» <| List.cons Stage.«canopy.4» <|
    List.cons Stage.«canopy.5» <| List.cons Stage.«canopy.6» <|
    List.cons Stage.«canopy.7» <| List.cons Stage.«canopy.8» <|
    List.cons Stage.«canopy.9» <|
    List.cons Stage.«canopy.c1» <| List.cons Stage.«canopy.c2» <|
    List.cons Stage.«canopy.c3» List.nil

end Garden
