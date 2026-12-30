module

prelude
public import Garden.World.Canopy
public import Garden.World.Parity
import Garden.StageCmd
import Garden.Tactic

/-!
# 약수와 소수 (소수 나무의 첫 월드. 본줄기 17스테이지, 도전 4)

우듬지, 순서, 짝과 홀의 보스를 모두 깨면 열린다. 소수 나무(`prime`)의 첫 월드이고, 자연수 나무의 손패를 그대로 쓴다
(`TreeData.hand`). 그래서 여기서 얻는 카드도 자연수의 카드다.

소수는 문장 둘을 묶은 이름이다: `Prime p` 는 `2 ≤ p ∧ ∀ d, d ∣ p → d = 1 ∨ d = p`. `cases h` 와 `constructor`
가 이 이름을 열어 읽는다(`Garden/Tactic.lean` 의 `statementNames`). 논리 나무를 지나지 않은 사람도 풀 수 있게
"그리고" 가르기(1번)와 `constructor`(10번)를 여기서도 준다.

* 1~5번: 소수라는 말. 1과 0은 소수가 아니다.
* 6~9번: 약수 세기. 약수는 더 크지 않으니 후보가 몇 개뿐이다.
* 10~11번: 첫 소수 2.
* 12~14번: 이웃한 두 수의 공약수는 1. 13번 카드가 다음 월드의 "소수는 끝없이 많다"에 쓰인다.
* 15~16번, 보스: 소수의 약수 카드로 경우를 가르는 판.

쓰는 카드는 여는 조건이 보장하는 것뿐이다: 우듬지와 그 앞(거듭제곱, 부등식, 정수론), 순서, 짝과 홀의 본줄기.
뺄셈과 도전 판의 카드(`le_one`, `le_add_left`, `le_of_dvd_succ`)에는 기대지 않는다.
-/

public section

namespace MyNat

/-- "p는 소수다": p는 2 이상이고, p를 나누는 수는 1과 p뿐이다. -/
@[expose, reducible] def Prime (p : MyNat) : Prop := 2 ≤ p ∧ ∀ d : MyNat, d ∣ p → d = 1 ∨ d = p

Stage "prime.1" "소수라는 것" theorem par: 2
  teaches: "소수(Prime p)는 두 문장을 묶은 이름이다. cases로 가르면 두 줄이 된다"
  tactics: ["cases_and"]
  hints: "새 나무에 왔습니다. 여기서는 소수를 다룹니다. Prime p는 \"p는 2 이상이고, p의 약수는 1과 p뿐이다\"를 줄여 적은 이름입니다. 이름 안의 두 문장을 꺼내 보세요."
         "cases 카드를 고르고 가정 h를 탭하면 h가 두 줄로 갈라집니다. 앞 문장 2 ≤ p는 h로 남고, 뒤 문장 \"모든 d에 대해 d ∣ p이면 d = 1이거나 d = p\"는 h2로 생깁니다. 목표는 h와 똑같으니 exact로 내밀면 됩니다."
         "cases h, exact h"
  theorem two_le_of_prime (p : MyNat) (h : Prime p) : 2 ≤ p := by
    cases h
    exact h

Stage "prime.2" "소수의 약수" theorem par: 3
  teaches: "가른 뒤의 둘째 줄은 \"약수이면 1이거나 자기 자신\"이라는 화살표다"
  hints: "이번에는 소수의 뒤 문장을 씁니다. p의 약수 d는 1이거나 p 자신입니다."
         "cases로 h를 가르면 h2가 \"d ∣ p이면 d = 1 ∨ d = p\"라는 화살표입니다. apply로 h2를 가정 hd에 대면 hd가 d = 1 ∨ d = p로 바뀝니다. 그것이 목표입니다. 이 판을 깨면 같은 일을 한 번에 하는 카드 dvd_prime을 받습니다."
         "cases h, apply h2 at hd, exact hd"
  theorem dvd_prime (p d : MyNat) (h : Prime p) (hd : d ∣ p) : d = 1 ∨ d = p := by
    cases h
    apply h2 at hd
    exact hd

Stage "prime.3" "1은 소수가 아니다" theorem par: 4
  teaches: "소수는 2 이상이다. 그래서 1은 소수가 아니다"
  hints: "1이 소수라고 치면 소수의 앞 문장이 2 ≤ 1을 말합니다. 있을 수 없는 일입니다."
         "cases로 h를 가르면 h가 2 ≤ 1입니다. two_eq_succ_one으로 2를 succ 1로 적으면 succ 1 ≤ 1이 되고, 순서 월드의 not_succ_le에 넣으면 False가 나옵니다."
         "cases h, rw [two_eq_succ_one] at h, apply not_succ_le at h, exact h"
  theorem not_prime_one (h : Prime 1) : False := by
    cases h
    rw [two_eq_succ_one] at h
    apply not_succ_le at h
    exact h

Stage "prime.4" "연습: 0도 소수가 아니다" practice par: 5
  teaches: "같은 생각을 0에 쓴다"
  hints: "0이 소수라면 2 ≤ 0이어야 합니다. 0 이하인 수는 0뿐입니다."
         "cases로 가른 뒤 le_zero에 h를 넣으면 2 = 0이 됩니다. 2를 succ 1로 적고 succ_ne_zero에 넣으면 False입니다."
         "cases h, apply le_zero at h, rw [two_eq_succ_one] at h, apply succ_ne_zero at h, exact h"
  no_card
  theorem not_prime_zero (h : Prime 0) : False := by
    cases h
    apply le_zero at h
    rw [two_eq_succ_one] at h
    apply succ_ne_zero at h
    exact h

Stage "prime.5" "2는 1이 아니다" theorem par: 5
  teaches: "수를 succ로 풀어 적고 한 겹 벗기면 다른 수끼리는 모순이 드러난다"
  hints: "소수의 약수는 1이거나 자기 자신이라서, 앞으로 \"2 = 1\" 같은 갈래가 자주 나옵니다. 그런 갈래를 닫는 카드를 만들어 둡니다."
         "2를 succ 1로, 1을 succ 0으로 적으면 succ (succ 0) = succ 0입니다. succ_inj로 한 겹 벗기면 succ 0 = 0이 되고, succ_ne_zero가 False로 바꿉니다."
         "rw [two_eq_succ_one] at h, rw [one_eq_succ_zero] at h, apply succ_inj at h, apply succ_ne_zero at h, exact h"
  theorem two_ne_one (h : (2 : MyNat) = 1) : False := by
    rw [two_eq_succ_one] at h
    rw [one_eq_succ_zero] at h
    apply succ_inj at h
    apply succ_ne_zero at h
    exact h

Stage "prime.6" "0은 0만 나눈다" theorem par: 4
  teaches: "0의 배수는 0뿐이다"
  hints: "0 ∣ a는 \"0에 어떤 수를 곱하면 a가 된다\"는 뜻입니다. 0에 무엇을 곱해도 0입니다."
         "obtain으로 h에서 c와 hc : 0 * c = a를 꺼냅니다. zero_mul로 0 = a가 되고, eq_symm으로 뒤집으면 목표입니다."
         "obtain h, rw [zero_mul] at hc, apply eq_symm at hc, exact hc"
  theorem eq_zero_of_zero_dvd (a : MyNat) (h : 0 ∣ a) : a = 0 := by
    obtain h
    rw [zero_mul] at hc
    apply eq_symm at hc
    exact hc

Stage "prime.7" "약수는 더 크지 않다" theorem par: 11
  teaches: "약수는 그 수 이하다. 다만 0은 모든 수의 배수라서 따로 뺀다"
  hints: "a가 b를 나누면 a는 b보다 크지 않습니다. 예외가 하나 있습니다. 0은 어떤 수로도 나누어떨어지므로 b가 0일 때는 a가 무엇이든 됩니다. 꺼낸 몫이 0인지 아닌지로 나눠 보세요."
         "obtain으로 c와 hc : a * c = b를 꺼내고 cases로 c를 나눕니다. c가 0이면 오른쪽(right)입니다. mul_zero로 hc가 0 = b가 되니 뒤집어서 내밉니다. c가 succ d이면 왼쪽(left)입니다. hc를 거꾸로 써서 b를 a * succ d로 바꾸고 mul_succ로 펼치면 a ≤ a * d + a입니다. add_comm으로 a를 앞에 두면 le_add_right가 닫습니다."
         "obtain h, cases c, right, rw [mul_zero] at hc, apply eq_symm at hc, exact hc, left, rw [← hc], rw [mul_succ], rw [add_comm], apply le_add_right"
  theorem le_of_dvd (a b : MyNat) (h : a ∣ b) : a ≤ b ∨ b = 0 := by
    obtain h
    cases c
    right
    rw [mul_zero] at hc
    apply eq_symm at hc
    exact hc
    left
    rw [← hc]
    rw [mul_succ]
    rw [add_comm]
    apply le_add_right

Stage "prime.8" "2 이하의 수는 셋뿐" theorem par: 17
  teaches: "\"이하\"를 한 칸씩 쪼개면 가능한 수를 하나하나 셀 수 있다"
  hints: "2 이하인 수는 0, 1, 2뿐입니다. 순서 월드의 le_succ_split은 a ≤ succ b를 \"a ≤ b이거나 a = succ b\"로 쪼갭니다. 두 번 쓰면 세 경우가 나옵니다."
         "2를 succ 1로 적고 le_succ_split에 넣은 뒤 cases로 가릅니다. a ≤ 1인 갈래에서는 1을 succ 0으로 적고 한 번 더 쪼개 가릅니다. a ≤ 0은 le_zero로 a = 0이 됩니다. 갈래마다 left와 right로 맞는 자리를 고르세요. \"또는\"이 셋이면 right 다음에 다시 left나 right를 고릅니다. succ 0과 succ 1은 목표 쪽에서 one_eq_succ_zero, two_eq_succ_one으로 맞춥니다."
         "rw [two_eq_succ_one] at h, apply le_succ_split at h, cases h, rw [one_eq_succ_zero] at h, apply le_succ_split at h, cases h, apply le_zero at h, left, exact h, right, left, rw [one_eq_succ_zero], exact h, right, right, rw [two_eq_succ_one], exact h"
  theorem le_two (a : MyNat) (h : a ≤ 2) : a = 0 ∨ a = 1 ∨ a = 2 := by
    rw [two_eq_succ_one] at h
    apply le_succ_split at h
    cases h
    rw [one_eq_succ_zero] at h
    apply le_succ_split at h
    cases h
    apply le_zero at h
    left
    exact h
    right
    left
    rw [one_eq_succ_zero]
    exact h
    right
    right
    rw [two_eq_succ_one]
    exact h

Stage "prime.9" "2의 약수" theorem par: 13
  teaches: "약수는 더 크지 않으니 후보는 몇 개뿐이다. 하나씩 지운다"
  hints: "2의 약수는 2 이하입니다. 그러면 후보는 0, 1, 2뿐이고, 0은 2를 나누지 못합니다."
         "have에 le_of_dvd를 올리고 h를 넣으면 h2 : d ≤ 2 ∨ 2 = 0입니다. cases로 가릅니다. d ≤ 2 갈래에서는 le_two로 세 경우를 만들고 다시 가릅니다. d = 0이면 h가 0 ∣ 2가 되고 eq_zero_of_zero_dvd가 2 = 0을 줍니다. 2를 succ 1로 적어 succ_ne_zero로 False를 만들고 contradiction으로 닫습니다. 남은 d = 1 ∨ d = 2는 목표와 같습니다. 2 = 0 갈래도 같은 방법으로 닫습니다."
         "have h2 := le_of_dvd h, cases h2, apply le_two at h2, cases h2, rw [h2] at h, apply eq_zero_of_zero_dvd at h, rw [two_eq_succ_one] at h, apply succ_ne_zero at h, contradiction, exact h2, rw [two_eq_succ_one] at h2, apply succ_ne_zero at h2, contradiction"
  theorem dvd_two (d : MyNat) (h : d ∣ 2) : d = 1 ∨ d = 2 := by
    have h2 := le_of_dvd h
    cases h2
    apply le_two at h2
    cases h2
    rw [h2] at h
    apply eq_zero_of_zero_dvd at h
    rw [two_eq_succ_one] at h
    apply succ_ne_zero at h
    contradiction
    exact h2
    rw [two_eq_succ_one] at h2
    apply succ_ne_zero at h2
    contradiction

Stage "prime.10" "2는 소수다" theorem par: 6
  teaches: "constructor: 소수임을 보이려면 두 문장을 하나씩 증명한다"
  tactics: ["constructor"]
  hints: "첫 소수를 만듭니다. Prime 2를 보이려면 \"2 ≤ 2\"와 \"2의 약수는 1이거나 2\"를 모두 보여야 합니다. 새 카드 constructor가 목표를 그 둘로 나눕니다."
         "constructor로 목표를 나눕니다. 첫 목표 2 ≤ 2는 le_refl입니다. 둘째 목표는 \"모든 d에 대해\"로 시작하니 intro로 d를 받고, 한 번 더 intro로 가정 h : d ∣ 2를 받습니다. 앞 판의 dvd_two에 h를 넣으면 목표와 같아집니다."
         "constructor, apply le_refl, intro, intro, apply dvd_two at h, exact h"
  theorem prime_two : Prime 2 := by
    constructor
    apply le_refl
    intro
    intro
    apply dvd_two at h
    exact h

Stage "prime.11" "연습: 소수임을 보이려면" practice par: 3
  teaches: "constructor로 나눈 두 목표에 가진 것을 내민다"
  hints: "소수의 두 문장을 이미 가정으로 가지고 있습니다. 묶기만 하면 됩니다."
         "constructor로 목표를 둘로 나누고, 첫 목표에 h1을, 둘째 목표에 h2를 exact로 내밉니다."
         "constructor, exact h1, exact h2"
  no_card
  theorem prime_of (p : MyNat) (h1 : 2 ≤ p) (h2 : ∀ d : MyNat, d ∣ p → d = 1 ∨ d = p) : Prime p := by
    constructor
    exact h1
    exact h2

Stage "prime.12" "1의 약수는 1뿐" theorem par: 16
  teaches: "2의 약수를 셀 때와 같은 방법을 1에 쓴다"
  hints: "1의 약수는 1 이하이니 0 아니면 1입니다. 0은 1을 나누지 못합니다. 2의 약수를 찾던 방법 그대로입니다."
         "have h2 := le_of_dvd h로 d ≤ 1 ∨ 1 = 0을 꺼내 가릅니다. d ≤ 1 갈래에서는 1을 succ 0으로 적고 le_succ_split으로 쪼개 다시 가릅니다. d ≤ 0이면 le_zero로 d = 0이고, h가 0 ∣ 1이 되어 eq_zero_of_zero_dvd, one_eq_succ_zero, succ_ne_zero로 False가 나옵니다. d = succ 0이면 목표의 1을 succ 0으로 적어 맞춥니다. 1 = 0 갈래도 succ_ne_zero로 닫습니다."
         "have h2 := le_of_dvd h, cases h2, rw [one_eq_succ_zero] at h2, apply le_succ_split at h2, cases h2, apply le_zero at h2, rw [h2] at h, apply eq_zero_of_zero_dvd at h, rw [one_eq_succ_zero] at h, apply succ_ne_zero at h, contradiction, rw [one_eq_succ_zero], exact h2, rw [one_eq_succ_zero] at h2, apply succ_ne_zero at h2, contradiction"
  theorem dvd_one (d : MyNat) (h : d ∣ 1) : d = 1 := by
    have h2 := le_of_dvd h
    cases h2
    rw [one_eq_succ_zero] at h2
    apply le_succ_split at h2
    cases h2
    apply le_zero at h2
    rw [h2] at h
    apply eq_zero_of_zero_dvd at h
    rw [one_eq_succ_zero] at h
    apply succ_ne_zero at h
    contradiction
    rw [one_eq_succ_zero]
    exact h2
    rw [one_eq_succ_zero] at h2
    apply succ_ne_zero at h2
    contradiction

Stage "prime.13" "연습: 이웃한 두 수의 공약수는 1" practice par: 3
  teaches: "짝과 홀 월드의 카드와 방금 만든 카드를 잇는다"
  hints: "n과 succ n을 모두 나누는 수는 1도 나눕니다(짝과 홀 월드의 dvd_one_of_dvd_succ). 그리고 1을 나누는 수는 1뿐입니다."
         "have에 dvd_one_of_dvd_succ를 올리고 h1, h2를 넣으면 h3 : d ∣ 1입니다. dvd_one에 넣으면 d = 1이 됩니다."
         "have h3 := dvd_one_of_dvd_succ h1 h2, apply dvd_one at h3, exact h3"
  theorem coprime_succ (d n : MyNat) (h1 : d ∣ n) (h2 : d ∣ succ n) : d = 1 := by
    have h3 := dvd_one_of_dvd_succ h1 h2
    apply dvd_one at h3
    exact h3

Stage "prime.14" "연습: 소수는 이웃한 두 수를 함께 나누지 못한다" practice par: 4
  teaches: "이웃한 두 수의 공약수는 1뿐인데, 1은 소수가 아니다"
  hints: "소수 p가 n도 succ n도 나눈다면 p는 1이어야 합니다. 그런데 1은 소수가 아닙니다. 이 사실이 \"소수는 끝없이 많다\"의 열쇠입니다."
         "have h3 := coprime_succ h1 h2로 p = 1을 얻습니다. h3으로 hp의 p를 1로 바꾸면 Prime 1이 되고, not_prime_one이 False로 바꿉니다."
         "have h3 := coprime_succ h1 h2, rw [h3] at hp, apply not_prime_one at hp, exact hp"
  no_card
  theorem prime_not_dvd_succ (p n : MyNat) (hp : Prime p) (h1 : p ∣ n) (h2 : p ∣ succ n) : False := by
    have h3 := coprime_succ h1 h2
    rw [h3] at hp
    apply not_prime_one at hp
    exact hp

Stage "prime.15" "짝수인 소수는 2뿐" theorem par: 6
  teaches: "소수의 약수 카드를 2에 쓴다"
  hints: "2가 소수 p를 나누면 2는 1이거나 p 자신입니다. 2는 1이 아닙니다."
         "have h2 := dvd_prime hp h로 2 = 1 ∨ 2 = p를 얻고 가릅니다. 2 = 1은 two_ne_one으로 False가 되니 contradiction으로 닫습니다. 2 = p는 eq_symm으로 뒤집으면 목표입니다."
         "have h2 := dvd_prime hp h, cases h2, apply two_ne_one at h2, contradiction, apply eq_symm at h2, exact h2"
  theorem even_prime (p : MyNat) (hp : Prime p) (h : 2 ∣ p) : p = 2 := by
    have h2 := dvd_prime hp h
    cases h2
    apply two_ne_one at h2
    contradiction
    apply eq_symm at h2
    exact h2

Stage "prime.16" "연습: 소수가 소수를 나누면" practice par: 6
  teaches: "소수의 약수는 1이거나 자기 자신인데, 소수는 1이 아니다"
  hints: "소수 p가 소수 q를 나누면 p는 1이거나 q입니다. p는 소수이니 1일 수 없습니다."
         "have h2 := dvd_prime hq h로 p = 1 ∨ p = q를 얻고 가릅니다. p = 1이면 hp가 Prime 1이 되어 not_prime_one으로 False입니다. p = q는 목표 그대로입니다."
         "have h2 := dvd_prime hq h, cases h2, rw [h2] at hp, apply not_prime_one at hp, contradiction, exact h2"
  no_card
  theorem prime_dvd_prime (p q : MyNat) (hp : Prime p) (hq : Prime q) (h : p ∣ q) : p = q := by
    have h2 := dvd_prime hq h
    cases h2
    rw [h2] at hp
    apply not_prime_one at hp
    contradiction
    exact h2

Stage "prime.17" "보스: 곱은 소수가 아니다" boss par: 19
  teaches: "새로운 것 없음. 약수 a를 소수의 약수 카드에 넣고, 남는 갈래는 크기로 닫는다"
  hints: "2 이상인 두 수의 곱은 소수가 아닙니다. a는 a * b의 약수이니, a * b가 소수라면 a는 1이거나 a * b 자신입니다. 앞쪽은 2 ≤ a에 어긋납니다. 뒤쪽은 b가 2 이상이라 a * b가 a보다 커야 한다는 데 어긋납니다."
         "have h2 := dvd_mul_right a b와 have h3 := dvd_prime h h2로 a = 1 ∨ a = a * b를 얻고 가릅니다. a = 1이면 ha가 2 ≤ 1이 되어 not_succ_le로 닫습니다. a = a * b이면 우듬지의 mul_le_mul_left에 hb와 a를 넣어 h4 : a * 2 ≤ a * b를 만들고, h3을 거꾸로 써서 a * 2 ≤ a로 바꿉니다. mul_two로 a + a ≤ a가 되면 obtain으로 a + a + c = a를 꺼내고, add_assoc, add_right_eq_self, eq_zero_of_add_eq_zero로 a = 0을 얻습니다. 그러면 ha가 2 ≤ 0이 되어 모순입니다."
         "have h2 := dvd_mul_right a b, have h3 := dvd_prime h h2, cases h3, rw [h3] at ha, rw [two_eq_succ_one] at ha, apply not_succ_le at ha, exact ha, have h4 := mul_le_mul_left hb a, rw [← h3] at h4, rw [mul_two] at h4, obtain h4, rw [add_assoc] at hc, apply add_right_eq_self at hc, apply eq_zero_of_add_eq_zero at hc, rw [hc] at ha, apply le_zero at ha, rw [two_eq_succ_one] at ha, apply succ_ne_zero at ha, exact ha"
  unlocks: ["factor"]
  no_card
  theorem not_prime_mul (a b : MyNat) (ha : 2 ≤ a) (hb : 2 ≤ b) (h : Prime (a * b)) : False := by
    have h2 := dvd_mul_right a b
    have h3 := dvd_prime h h2
    cases h3
    rw [h3] at ha
    rw [two_eq_succ_one] at ha
    apply not_succ_le at ha
    exact ha
    have h4 := mul_le_mul_left hb a
    rw [← h3] at h4
    rw [mul_two] at h4
    obtain h4
    rw [add_assoc] at hc
    apply add_right_eq_self at hc
    apply eq_zero_of_add_eq_zero at hc
    rw [hc] at ha
    apply le_zero at ha
    rw [two_eq_succ_one] at ha
    apply succ_ne_zero at ha
    exact ha

Stage "prime.c1" "도전: 서로 나누는 두 수" challenge par: 16 difficulty: 1
  teaches: "약수는 더 크지 않다는 카드를 양쪽으로 쓴다. 0인 갈래는 따로 닫는다"
  hints: "서로가 서로의 약수이면 두 수는 같습니다. 약수는 더 크지 않으니 a ≤ b이고 b ≤ a입니다. 다만 le_of_dvd에는 \"0일 때\"라는 갈래가 붙어 있습니다."
         "le_of_dvd를 h1과 h2에 각각 써서 h3 : a ≤ b ∨ b = 0, h4 : b ≤ a ∨ a = 0을 얻고 둘 다 가릅니다. 둘 다 \"이하\"이면 le_antisymm입니다. a = 0인 갈래에서는 h1이 0 ∣ b가 되어 b = 0이고, b = 0인 갈래에서는 h2가 0 ∣ a가 되어 a = 0입니다. 양변을 0으로 바꾸고 rfl로 닫습니다."
         "have h3 := le_of_dvd h1, have h4 := le_of_dvd h2, cases h3, cases h4, have h5 := le_antisymm h3 h4, exact h5, rw [h4] at h1, apply eq_zero_of_zero_dvd at h1, rw [h4], rw [h1], rfl, rw [h3] at h2, apply eq_zero_of_zero_dvd at h2, rw [h2], rw [h3], rfl"
  no_card
  theorem dvd_antisymm (a b : MyNat) (h1 : a ∣ b) (h2 : b ∣ a) : a = b := by
    have h3 := le_of_dvd h1
    have h4 := le_of_dvd h2
    cases h3
    cases h4
    have h5 := le_antisymm h3 h4
    exact h5
    rw [h4] at h1
    apply eq_zero_of_zero_dvd at h1
    rw [h4]
    rw [h1]
    rfl
    rw [h3] at h2
    apply eq_zero_of_zero_dvd at h2
    rw [h2]
    rw [h3]
    rfl

Stage "prime.c2" "도전: 2보다 큰 소수는 홀수" challenge par: 8 difficulty: 2
  teaches: "짝수이거나 홀수라는 카드로 가르고, 짝수 갈래는 \"짝수인 소수는 2뿐\"으로 닫는다"
  hints: "3 이상인 소수는 모두 홀수입니다. 이 게임에서 홀수는 \"다음 수가 짝수인 수\"(2 ∣ succ p)입니다. 어느 수든 짝수이거나 홀수이니, 짝수일 수 없다는 것만 보이면 됩니다."
         "have h2 := even_or_succ_even p로 꺼내 가릅니다. p가 짝수이면 even_prime이 p = 2를 줍니다. 그러면 h가 3 ≤ 2가 되고, 3을 succ 2로 적어 not_succ_le로 False를 만듭니다. 다른 갈래는 목표 그대로입니다."
         "have h2 := even_or_succ_even p, cases h2, have h3 := even_prime hp h2, rw [h3] at h, rw [three_eq_succ_two] at h, apply not_succ_le at h, contradiction, exact h2"
  no_card
  theorem odd_of_prime (p : MyNat) (hp : Prime p) (h : 3 ≤ p) : 2 ∣ succ p := by
    have h2 := even_or_succ_even p
    cases h2
    have h3 := even_prime hp h2
    rw [h3] at h
    rw [three_eq_succ_two] at h
    apply not_succ_le at h
    contradiction
    exact h2

Stage "prime.c3" "도전: 이웃한 소수는 2와 3뿐" challenge par: 10 difficulty: 2
  teaches: "이웃한 두 수 가운데 하나는 짝수이고, 짝수인 소수는 2뿐이다"
  hints: "p와 succ p가 모두 소수이면 p는 2입니다. 이웃한 두 수 가운데 하나는 짝수인데, 짝수인 소수는 2뿐이기 때문입니다. succ p가 2인 경우는 왜 안 되는지도 생각해 보세요."
         "have h := even_or_succ_even p로 가릅니다. p가 짝수이면 even_prime hp h가 바로 목표입니다. succ p가 짝수이면 even_prime hq h가 succ p = 2를 줍니다. 2를 succ 1로 적고 succ_inj로 벗기면 p = 1이고, hp가 Prime 1이 되어 not_prime_one으로 모순입니다."
         "have h := even_or_succ_even p, cases h, have h2 := even_prime hp h, exact h2, have h2 := even_prime hq h, rw [two_eq_succ_one] at h2, apply succ_inj at h2, rw [h2] at hp, apply not_prime_one at hp, contradiction"
  no_card
  theorem adjacent_primes (p : MyNat) (hp : Prime p) (hq : Prime (succ p)) : p = 2 := by
    have h := even_or_succ_even p
    cases h
    have h2 := even_prime hp h
    exact h2
    have h2 := even_prime hq h
    rw [two_eq_succ_one] at h2
    apply succ_inj at h2
    rw [h2] at hp
    apply not_prime_one at hp
    contradiction

Stage "prime.c4" "도전: 3은 소수다" challenge par: 32 difficulty: 3
  teaches: "후보 0, 1, 2, 3을 하나씩 살핀다. 2가 3을 나누지 못하는 까닭은 짝과 홀에 있다"
  hints: "3의 약수 후보는 0, 1, 2, 3입니다. 0은 3을 나누지 못하고, 1과 3은 괜찮습니다. 남은 것은 2입니다. 3은 succ 2이고 2는 짝수이니, 3은 홀수입니다. 긴 판이니 온실에서 \"2는 3을 나누지 못한다\"를 따로 만들어 두고 와도 좋습니다."
         "constructor로 나눕니다. 2 ≤ 3은 3을 succ 2로 적으면 le_succ_self입니다. 둘째 목표는 intro 두 번 뒤에 le_of_dvd로 d ≤ 3 ∨ 3 = 0을 꺼내 가릅니다. d ≤ succ 2를 le_succ_split으로 쪼개고, d ≤ 2는 le_two로 세 경우를 만듭니다. d = 0은 eq_zero_of_zero_dvd로, d = 2는 not_even_and_odd로 닫습니다. 2 ∣ 2는 have h3 := dvd_mul_right 2 1에 mul_one을 써서 만듭니다. d = 1은 left, d = succ 2는 right입니다."
         "constructor, rw [three_eq_succ_two], apply le_succ_self, intro, intro, have h2 := le_of_dvd h, cases h2, rw [three_eq_succ_two] at h2, apply le_succ_split at h2, cases h2, apply le_two at h2, cases h2, rw [h2] at h, apply eq_zero_of_zero_dvd at h, rw [three_eq_succ_two] at h, apply succ_ne_zero at h, contradiction, cases h2, left, exact h2, rw [h2] at h, rw [three_eq_succ_two] at h, have h3 := dvd_mul_right 2 1, rw [mul_one] at h3, have h4 := not_even_and_odd h3 h, contradiction, right, rw [three_eq_succ_two], exact h2, rw [three_eq_succ_two] at h2, apply succ_ne_zero at h2, contradiction"
  no_card
  use_nums: ["1", "2"]
  theorem prime_three : Prime 3 := by
    constructor
    rw [three_eq_succ_two]
    apply le_succ_self
    intro
    intro
    have h2 := le_of_dvd h
    cases h2
    rw [three_eq_succ_two] at h2
    apply le_succ_split at h2
    cases h2
    apply le_two at h2
    cases h2
    rw [h2] at h
    apply eq_zero_of_zero_dvd at h
    rw [three_eq_succ_two] at h
    apply succ_ne_zero at h
    contradiction
    cases h2
    left
    exact h2
    rw [h2] at h
    rw [three_eq_succ_two] at h
    have h3 := dvd_mul_right 2 1
    rw [mul_one] at h3
    have h4 := not_even_and_odd h3 h
    contradiction
    right
    rw [three_eq_succ_two]
    exact h2
    rw [three_eq_succ_two] at h2
    apply succ_ne_zero at h2
    contradiction

end MyNat

namespace Garden

def World.prime : WorldData where
  id := "prime"
  name := "약수와 소수"
  requires := List.cons "canopy.9" <| List.cons "order.13" <| List.cons "parity.12" List.nil
  tree := "prime"
  stages := List.cons Stage.«prime.1» <|
    List.cons Stage.«prime.2» <|
    List.cons Stage.«prime.3» <|
    List.cons Stage.«prime.4» <|
    List.cons Stage.«prime.5» <|
    List.cons Stage.«prime.6» <|
    List.cons Stage.«prime.7» <|
    List.cons Stage.«prime.8» <|
    List.cons Stage.«prime.9» <|
    List.cons Stage.«prime.10» <|
    List.cons Stage.«prime.11» <|
    List.cons Stage.«prime.12» <|
    List.cons Stage.«prime.13» <|
    List.cons Stage.«prime.14» <|
    List.cons Stage.«prime.15» <|
    List.cons Stage.«prime.16» <|
    List.cons Stage.«prime.17» <|
    List.cons Stage.«prime.c1» <|
    List.cons Stage.«prime.c2» <|
    List.cons Stage.«prime.c3» <|
    List.cons Stage.«prime.c4» List.nil

end Garden
