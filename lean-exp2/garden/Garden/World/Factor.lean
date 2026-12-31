module

prelude
public import Garden.World.Prime
import Garden.StageCmd
import Garden.Tactic

/-!
# 소인수와 계승 (소수 나무의 둘째 월드. 본줄기 16스테이지, 도전 3)

약수와 소수의 보스가 연다. 규칙 카드 두 장(`fact_zero`, `fact_succ`)으로 계승을 계산하고, 만든 카드
`prime_or_composite` 로 "소수이거나, 더 작은 약수가 있거나"를 가른다.

* 1~8번: 계승. 7번 "n 이하의 수는 n!을 나눈다"는 목표에 `∀ d` 를 남긴 채 귀납하는 첫 판이다.
* 9~12번: 소인수(`∃ q, Prime q ∧ q ∣ n`).
* 보스: 2 이상인 수에는 소인수가 있다. 강한 귀납법 대신 문장을 넓힌다: "n보다 작은 모든 m에 대해"로 적고
  보통의 귀납법을 쓴다. 엔진의 `induction` 은 그대로다.
* 도전 3: 소수는 끝없이 많다(유클리드). n! + 1의 소인수는 n보다 크다.

받는 규칙 카드는 `divisor_or_none` 한 장이다: 더 작은 약수는 있거나 없거나(배중률을 이 한 문장에 쓴 것).
`prime_or_composite` 는 그 카드와 "더 작은 약수가 없으면 소수"(`factor.nodiv`)로 플레이어가 만든다.

쓰는 카드는 약수와 소수의 본줄기와 그 여는 조건이 보장하는 것뿐이다. `le_of_succ_le`, `le_of_succ_le_succ` 는
카드가 아니라서(부등식의 연습 판) 쓰지 않는다.
-/

public section

namespace MyNat

/-- 규칙 카드: 2 이상이고 자기보다 작은 약수는 있거나, 하나도 없거나. 배중률을 이 한 문장에 쓴 것이다. -/
theorem divisor_or_none (n : MyNat) :
    (∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n) ∨ (∀ d : MyNat, d ∣ n → 2 ≤ d → succ d ≤ n → False) :=
  (Classical.em (∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n)).elim Or.inl fun hno =>
    Or.inr fun d h1 h2 h3 => hno ⟨d, h1, h2, h3⟩

Stage "factor.1" "계승" theorem par: 5
  teaches: "계승 fact n: 1부터 n까지 곱한 수. 규칙 카드 두 장으로 계산한다"
  cards: [fact_zero, fact_succ]
  hints: "새 글자 fact가 나왔습니다. fact n은 1부터 n까지를 모두 곱한 수이고, 수학에서는 n!이라고 적습니다. 규칙 카드 두 장을 받았습니다. fact_zero는 fact 0 = 1이고, fact_succ는 fact (succ n) = succ n * fact n입니다. 거듭제곱의 규칙 카드처럼 한 겹씩 풀어 계산합니다."
         "1을 succ 0으로 적으면 fact_succ가 succ 0 * fact 0으로 풀어 줍니다. fact_zero로 fact 0을 1로 바꾸고 mul_one으로 정리하면 succ 0 = succ 0입니다."
         "rw [one_eq_succ_zero], rw [fact_succ], rw [fact_zero], rw [mul_one], rfl"
  theorem fact_one : fact 1 = 1 := by
    rw [one_eq_succ_zero]
    rw [fact_succ]
    rw [fact_zero]
    rw [mul_one]
    rfl

Stage "factor.2" "연습: 2의 계승" practice par: 5
  teaches: "한 겹 풀고, 앞에서 구한 값을 쓴다"
  hints: "2! = 2 × 1! 입니다. 1!은 앞 판에서 구했습니다."
         "2를 succ 1로 적고 fact_succ로 풀면 succ 1 * fact 1입니다. 앞 판의 카드 fact_one으로 fact 1을 1로 바꾸고 mul_one을 씁니다."
         "rw [two_eq_succ_one], rw [fact_succ], rw [fact_one], rw [mul_one], rfl"
  no_card
  theorem fact_two : fact 2 = 2 := by
    rw [two_eq_succ_one]
    rw [fact_succ]
    rw [fact_one]
    rw [mul_one]
    rfl

Stage "factor.3" "연습: 계승은 그 수의 배수" practice par: 2
  teaches: "계승을 한 겹 풀면 곱이고, 곱은 정수론의 카드가 알아본다"
  hints: "succ n의 계승은 succ n에 무언가를 곱한 수입니다. 그러니 succ n의 배수입니다."
         "fact_succ로 풀면 succ n ∣ succ n * fact n입니다. 정수론 첫 판의 dvd_mul_right가 바로 그 뜻입니다."
         "rw [fact_succ], apply dvd_mul_right"
  no_card
  theorem succ_dvd_fact (n : MyNat) : succ n ∣ fact (succ n) := by
    rw [fact_succ]
    apply dvd_mul_right

Stage "factor.4" "계승은 1 이상" theorem par: 10
  teaches: "귀납법으로 계승의 크기를 잰다. 귀납 가정에서 \"얼마를 더하면 되는지\"를 꺼내 쓴다"
  hints: "계승은 1 이상인 수만 곱하니 언제나 1 이상입니다. n에 귀납법을 쓰세요. 다음 수일 때는 fact (succ k)를 풀어서 fact k가 따로 보이게 만들면 귀납 가정을 쓸 수 있습니다."
         "0일 때는 fact_zero와 le_refl입니다. 다음 수일 때는 fact_succ와 succ_mul로 k * fact k + fact k를 만들고 add_comm으로 fact k를 앞에 둡니다. obtain으로 ih에서 c와 hc : 1 + c = fact k를 꺼내고, hc를 거꾸로 써서 fact k를 1 + c로 바꿉니다. add_assoc로 1 + (…) 모양을 만들면 le_add_right가 닫습니다."
         "induction n, rw [fact_zero], apply le_refl, rw [fact_succ], rw [succ_mul], rw [add_comm], obtain ih, rw [← hc], rw [add_assoc], apply le_add_right"
  theorem fact_pos (n : MyNat) : 1 ≤ fact n := by
    induction n
    rw [fact_zero]
    apply le_refl
    rw [fact_succ]
    rw [succ_mul]
    rw [add_comm]
    obtain ih
    rw [← hc]
    rw [add_assoc]
    apply le_add_right

Stage "factor.5" "연습: 계승은 0이 아니다" practice par: 6
  teaches: "방금 만든 카드를 have로 꺼내 쓴다"
  hints: "계승은 1 이상인데 0이라고 하면 1 ≤ 0이 됩니다."
         "have h2 := fact_pos n으로 1 ≤ fact n을 꺼내고, h로 fact n을 0으로 바꿉니다. le_zero가 1 = 0을 주고, 1을 succ 0으로 적으면 succ_ne_zero가 False로 바꿉니다."
         "have h2 := fact_pos n, rw [h] at h2, apply le_zero at h2, rw [one_eq_succ_zero] at h2, apply succ_ne_zero at h2, exact h2"
  no_card
  theorem fact_ne_zero (n : MyNat) (h : fact n = 0) : False := by
    have h2 := fact_pos n
    rw [h] at h2
    apply le_zero at h2
    rw [one_eq_succ_zero] at h2
    apply succ_ne_zero at h2
    exact h2

Stage "factor.6" "연습: 계승은 그 수 이상" practice par: 6
  teaches: "1 이상을 곱하면 줄지 않는다(우듬지의 카드)"
  hints: "n!은 n에 (n − 1)!을 곱한 수이고, 계승은 1 이상입니다. 1 이상을 곱하면 줄지 않습니다. 0일 때만 따로 보면 됩니다."
         "cases로 n을 나눕니다. 0일 때는 zero_le입니다. succ d일 때는 fact_succ로 풀어 succ d ≤ succ d * fact d를 만듭니다. have h := fact_pos d로 1 ≤ fact d를 꺼내고, 우듬지의 le_mul_of_one_le에 h와 succ d를 넣으면 목표와 같은 h2가 나옵니다."
         "cases n, apply zero_le, rw [fact_succ], have h := fact_pos d, have h2 := le_mul_of_one_le h (succ d), exact h2"
  no_card
  theorem self_le_fact (n : MyNat) : n ≤ fact n := by
    cases n
    apply zero_le
    rw [fact_succ]
    have h := fact_pos d
    have h2 := le_mul_of_one_le h (succ d)
    exact h2

Stage "factor.7" "n 이하의 수는 n!을 나눈다" theorem par: 23
  teaches: "\"모든 d에 대해\"를 목표에 남긴 채 귀납한다. 그러면 귀납 가정도 모든 d에 대한 말이 된다"
  hints: "1부터 n까지의 수는 모두 n!을 나눕니다. 이번 목표는 \"모든 d에 대해\"로 시작합니다. d를 받기 전에 먼저 n에 귀납법을 쓰세요. 그러면 귀납 가정 ih도 \"모든 d에 대해\"로 시작해서, 어느 d에든 쓸 수 있습니다."
         "induction n 뒤에 갈래마다 intro 세 번으로 d, h : 1 ≤ d, h2를 받습니다. 0일 때는 h2 : d ≤ 0에서 d = 0이 나오고, h가 1 ≤ 0이 되어 모순입니다. 다음 수일 때는 le_succ_split으로 h2를 d ≤ k와 d = succ k로 가릅니다. d ≤ k이면 fact_succ로 풀고 dvd_mul_of_dvd_right로 목표를 d ∣ fact k로 줄인 다음 apply ih를 씁니다. 남는 두 목표는 h와 h2입니다. d = succ k이면 목표를 바꿔 쓰고 fact_succ, dvd_mul_right로 닫습니다."
         "induction n, intro, intro, intro, apply le_zero at h2, rw [h2] at h, apply le_zero at h, rw [one_eq_succ_zero] at h, apply succ_ne_zero at h, contradiction, intro, intro, intro, apply le_succ_split at h2, cases h2, rw [fact_succ], apply dvd_mul_of_dvd_right, apply ih, exact h, exact h2, rw [h2], rw [fact_succ], apply dvd_mul_right"
  opens: 1
  theorem dvd_fact (n : MyNat) : ∀ d : MyNat, 1 ≤ d → d ≤ n → d ∣ fact n := by
    induction n
    intro
    intro
    intro
    apply le_zero at h2
    rw [h2] at h
    apply le_zero at h
    rw [one_eq_succ_zero] at h
    apply succ_ne_zero at h
    contradiction
    intro
    intro
    intro
    apply le_succ_split at h2
    cases h2
    rw [fact_succ]
    apply dvd_mul_of_dvd_right
    apply ih
    exact h
    exact h2
    rw [h2]
    rw [fact_succ]
    apply dvd_mul_right

Stage "factor.8" "연습: 2 이상이면 계승은 짝수" practice par: 4
  teaches: "앞 판의 카드에 가정 둘을 넣는다. 없는 가정은 먼저 만든다"
  hints: "dvd_fact는 1 ≤ d와 d ≤ n을 받아 d ∣ fact n을 줍니다. d가 2일 때 필요한 1 ≤ 2를 먼저 만드세요."
         "have h2 := one_le_succ 1로 1 ≤ succ 1을 꺼내고, two_eq_succ_one을 거꾸로 써서 1 ≤ 2로 고칩니다. have h3 := dvd_fact h2 h가 목표입니다."
         "have h2 := one_le_succ 1, rw [← two_eq_succ_one] at h2, have h3 := dvd_fact h2 h, exact h3"
  no_card
  theorem two_dvd_fact (n : MyNat) (h : 2 ≤ n) : 2 ∣ fact n := by
    have h2 := one_le_succ 1
    rw [← two_eq_succ_one] at h2
    have h3 := dvd_fact h2 h
    exact h3

Stage "factor.zero" "0은 2 이상이 아니다" theorem par: 4
  teaches: "2 ≤ 0은 모순이다. 뒤의 판들이 여러 번 쓸 작은 카드"
  hints: "0은 2 이상이 아닙니다. 당연한 사실이지만 카드로 만들어 두면 뒤에서 \"n = 0인 갈래\"를 한 수로 닫을 수 있습니다."
         "le_zero가 h를 2 = 0으로 바꿉니다. 2를 succ 1로 적으면 succ_ne_zero가 False를 줍니다."
         "apply le_zero at h, rw [two_eq_succ_one] at h, apply succ_ne_zero at h, contradiction"
  theorem not_two_le_zero (h : (2 : MyNat) ≤ 0) : False := by
    apply le_zero at h
    rw [two_eq_succ_one] at h
    apply succ_ne_zero at h
    contradiction

Stage "factor.nodiv" "더 작은 약수가 없으면 소수" theorem par: 30
  teaches: "소수임을 보이는 다른 길: 2 이상이고 자기보다 작은 약수가 없으면 소수다. 약수 d를 크기로 나눠 살핀다"
  hints: "소수의 정의는 \"약수가 1과 자기뿐\"입니다. 이번에는 다른 모양의 가정에서 출발합니다. hno는 \"n을 나누고, 2 이상이고, n보다 작은 d는 없다\"입니다(d < n은 succ d ≤ n으로 적습니다). constructor로 나누고 약수 d를 받은 뒤, d가 1 이하인지 2 이상인지부터 갈라 보세요."
         "constructor, exact h, intro, intro로 d와 h2 : d ∣ n을 받습니다. have h3 := le_or_lt d 1로 가릅니다. d ≤ 1이면 1을 succ 0으로 적고 le_succ_split으로 d ≤ 0과 d = succ 0을 가르는데, d ≤ 0은 le_zero로 d = 0이 되고 그러면 n = 0이어서 h가 2 ≤ 0이 되어 앞 판의 not_two_le_zero로 닫습니다. 2 ≤ d이면 le_of_dvd로 d ≤ n을 얻고 eq_or_succ_le로 d = n과 succ d ≤ n을 가릅니다. 마지막 갈래에서 hno에 h2, h3, h4를 넣으면 False입니다."
         "constructor, exact h, intro, intro, have h3 := le_or_lt d 1, cases h3, rw [one_eq_succ_zero] at h3, apply le_succ_split at h3, cases h3, apply le_zero at h3, rw [h3] at h2, apply eq_zero_of_zero_dvd at h2, rw [h2] at h, apply not_two_le_zero at h, contradiction, rw [← one_eq_succ_zero] at h3, left, exact h3, rw [← two_eq_succ_one] at h3, have h4 := le_of_dvd h2, cases h4, apply eq_or_succ_le at h4, cases h4, right, exact h4, have h5 := hno h2 h3 h4, contradiction, rw [h4] at h, apply not_two_le_zero at h, contradiction"
  theorem prime_of_no_divisor (n : MyNat) (h : 2 ≤ n) (hno : ∀ d : MyNat, d ∣ n → 2 ≤ d → succ d ≤ n → False) : Prime n := by
    constructor
    exact h
    intro
    intro
    have h3 := le_or_lt d 1
    cases h3
    rw [one_eq_succ_zero] at h3
    apply le_succ_split at h3
    cases h3
    apply le_zero at h3
    rw [h3] at h2
    apply eq_zero_of_zero_dvd at h2
    rw [h2] at h
    apply not_two_le_zero at h
    contradiction
    rw [← one_eq_succ_zero] at h3
    left
    exact h3
    rw [← two_eq_succ_one] at h3
    have h4 := le_of_dvd h2
    cases h4
    apply eq_or_succ_le at h4
    cases h4
    right
    exact h4
    have h5 := hno h2 h3 h4
    contradiction
    rw [h4] at h
    apply not_two_le_zero at h
    contradiction

Stage "factor.pc" "소수이거나, 더 작은 약수가 있거나" theorem par: 7
  teaches: "규칙 카드 divisor_or_none: 더 작은 약수는 있거나 없거나 둘 중 하나다. 없는 쪽이 앞 판에서 소수가 된다"
  cards: [divisor_or_none]
  hints: "규칙 카드 divisor_or_none을 받았습니다. 어떤 수 n이든, 2 이상이면서 n보다 작은 약수가 있거나 그런 수가 하나도 없습니다. \"있거나 없거나\"는 증명할 것이 없는 논리의 규칙(배중률)입니다. 이 카드로 2 이상인 수를 소수와 소수가 아닌 수로 가릅니다."
         "have h2 := divisor_or_none n으로 꺼내고 cases로 가릅니다. 약수가 있는 갈래는 right를 고르면 h2가 목표 그대로입니다. 없는 갈래는 left를 고르고 앞 판의 prime_of_no_divisor에 h와 h2를 넣습니다."
         "have h2 := divisor_or_none n, cases h2, right, exact h2, left, have h3 := prime_of_no_divisor h h2, exact h3"
  theorem prime_or_composite (n : MyNat) (h : 2 ≤ n) : Prime n ∨ ∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n := by
    have h2 := divisor_or_none n
    cases h2
    right
    exact h2
    left
    have h3 := prime_of_no_divisor h h2
    exact h3

Stage "factor.9" "연습: 소수가 아니면" practice par: 5
  teaches: "prime_or_composite를 꺼내 가르기: 소수가 아닌 2 이상의 수에는 더 작은 약수가 있다"
  hints: "앞 판에서 만든 prime_or_composite를 써 봅니다. 2 이상인 수 n은 소수이거나, 2 이상이면서 n보다 작은 약수 d를 가집니다. 여기서는 n이 소수가 아니라는 가정 hn이 있으니 한쪽 갈래가 사라집니다."
         "have h2 := prime_or_composite h로 꺼내고 cases로 가릅니다. 소수인 갈래는 hn에 넣으면 False가 되어 contradiction으로 닫습니다. 다른 갈래는 목표 그대로입니다."
         "have h2 := prime_or_composite h, cases h2, apply hn at h2, contradiction, exact h2"
  no_card
  theorem composite_of_not_prime (n : MyNat) (h : 2 ≤ n) (hn : Prime n → False) : ∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n := by
    have h2 := prime_or_composite h
    cases h2
    apply hn at h2
    contradiction
    exact h2

Stage "factor.10" "소수는 스스로가 소인수" theorem par: 6
  teaches: "\"소인수가 있다\"는 목표에는 소수 하나를 내놓고, 두 가지(소수이다, 나눈다)를 보인다"
  hints: "어떤 수의 약수인 소수를 그 수의 소인수라고 합니다. \"소인수가 있다\"는 ∃ q, Prime q ∧ q ∣ p로 적습니다. p가 소수이면 p 자신이 소인수입니다."
         "use로 p를 내놓으면 Prime p ∧ p ∣ p가 남습니다. constructor로 나누고, 앞은 h입니다. 뒤는 1을 내놓고 mul_one으로 닫습니다."
         "use p, constructor, exact h, use 1, rw [mul_one], rfl"
  theorem prime_factor_self (p : MyNat) (h : Prime p) : ∃ q, Prime q ∧ q ∣ p := by
    use p
    constructor
    exact h
    use 1
    rw [mul_one]
    rfl

Stage "factor.11" "연습: 짝수의 소인수" practice par: 4
  teaches: "소인수를 직접 내놓는다"
  hints: "2 * a의 소인수 하나는 바로 보입니다."
         "use로 2를 내놓고 constructor로 나눕니다. Prime 2는 앞 월드의 prime_two, 2 ∣ 2 * a는 dvd_mul_right입니다."
         "use 2, constructor, apply prime_two, apply dvd_mul_right"
  no_card
  use_nums: ["2"]
  theorem even_prime_factor (a : MyNat) : ∃ q, Prime q ∧ q ∣ 2 * a := by
    use 2
    constructor
    apply prime_two
    apply dvd_mul_right

Stage "factor.12" "약수의 소인수는 내 소인수" theorem par: 7
  teaches: "꺼낸 소인수를 그대로 내놓는다. 나누는 관계는 dvd_trans로 잇는다"
  hints: "d에 소인수가 있고 d가 n을 나누면, 그 소인수는 n의 소인수이기도 합니다. 약수의 약수는 약수이기 때문입니다."
         "obtain으로 h1에서 c와 hc : Prime c ∧ c ∣ d를 꺼내고 cases로 가르면 hc : Prime c, h3 : c ∣ d입니다. use c와 constructor 뒤에 앞 목표는 hc입니다. 뒤 목표는 have h4 := dvd_trans h3 h2로 만듭니다."
         "obtain h1, cases hc, use c, constructor, exact hc, have h4 := dvd_trans h3 h2, exact h4"
  theorem prime_factor_of_dvd (d n : MyNat) (h1 : ∃ q, Prime q ∧ q ∣ d) (h2 : d ∣ n) : ∃ q, Prime q ∧ q ∣ n := by
    obtain h1
    cases hc
    use c
    constructor
    exact hc
    have h4 := dvd_trans h3 h2
    exact h4

Stage "factor.13" "보스: 2 이상인 수에는 소인수가 있다" boss par: 28
  teaches: "문장을 넓혀서 귀납한다: \"n보다 작은 모든 m에 대해\". 그래야 귀납 가정을 훨씬 작은 수에도 쓸 수 있다"
  hints: "2 이상인 수 m에는 소인수가 있습니다. m이 소수가 아니면 더 작은 약수 c가 있고, c의 소인수가 m의 소인수입니다. 그런데 c는 m 바로 앞의 수가 아니라 훨씬 작을 수 있어서, 보통의 귀납 가정으로는 닿지 않습니다. 그래서 문장을 \"n보다 작은 모든 m에 대해\"(succ m ≤ n)로 넓혀 n에 귀납합니다. 그러면 귀납 가정이 k보다 작은 모든 수에 대해 말해 줍니다."
         "induction n 뒤에 갈래마다 intro 세 번으로 m, h, h2를 받습니다. 0일 때는 h : succ m ≤ 0이 le_zero와 succ_ne_zero로 모순입니다. 다음 수일 때는 le_succ_split으로 h를 가릅니다. succ m ≤ k이면 ih에 h를 넣고 거기에 h2를 넣으면 끝납니다. succ m = succ k이면 succ_inj로 m = k를 얻고 prime_or_composite h2를 가릅니다. 소수이면 prime_factor_self입니다. 아니면 obtain과 cases 두 번으로 hc : c ∣ m, h3 : 2 ≤ c, h4 : succ c ≤ m을 꺼냅니다. h로 h4의 m을 k로 바꾸면 ih에 넣을 수 있고, 거기에 h3을 넣으면 c의 소인수가 나옵니다. prime_factor_of_dvd가 그것을 m의 소인수로 옮깁니다."
         "induction n, intro, intro, intro, apply le_zero at h, apply succ_ne_zero at h, contradiction, intro, intro, intro, apply le_succ_split at h, cases h, apply ih at h, apply h at h2, exact h2, apply succ_inj at h, have h3 := prime_or_composite h2, cases h3, have h4 := prime_factor_self h3, exact h4, obtain h3, cases hc, cases h3, rw [h] at h4, apply ih at h4, apply h4 at h3, have h5 := prime_factor_of_dvd h3 hc, exact h5"
  opens: 1
  theorem exists_prime_factor_lt (n : MyNat) : ∀ m : MyNat, succ m ≤ n → 2 ≤ m → ∃ q, Prime q ∧ q ∣ m := by
    induction n
    intro
    intro
    intro
    apply le_zero at h
    apply succ_ne_zero at h
    contradiction
    intro
    intro
    intro
    apply le_succ_split at h
    cases h
    apply ih at h
    apply h at h2
    exact h2
    apply succ_inj at h
    have h3 := prime_or_composite h2
    cases h3
    have h4 := prime_factor_self h3
    exact h4
    obtain h3
    cases hc
    cases h3
    rw [h] at h4
    apply ih at h4
    apply h4 at h3
    have h5 := prime_factor_of_dvd h3 hc
    exact h5

Stage "factor.c1" "도전: 넓힌 문장에서 원래 문장으로" challenge par: 3 difficulty: 1
  teaches: "넓힌 문장의 카드에 \"n은 succ n보다 작다\"를 넣으면 원래 문장이 나온다"
  hints: "보스의 카드는 \"succ m ≤ n이고 2 ≤ m이면 m에 소인수가 있다\"입니다. 여기서 원래 하려던 말을 꺼내 보세요. n은 succ n보다 작습니다."
         "have h2 := le_refl (succ n)으로 succ n ≤ succ n을 만듭니다. have h3 := exists_prime_factor_lt h2 h가 목표입니다."
         "have h2 := le_refl (succ n), have h3 := exists_prime_factor_lt h2 h, exact h3"
  no_card
  theorem exists_prime_factor (n : MyNat) (h : 2 ≤ n) : ∃ q, Prime q ∧ q ∣ n := by
    have h2 := le_refl (succ n)
    have h3 := exists_prime_factor_lt h2 h
    exact h3

Stage "factor.c2" "도전: n 이하의 소수는 n! + 1을 나누지 못한다" challenge par: 9 difficulty: 2
  teaches: "n 이하의 수는 n!을 나누고, 이웃한 두 수의 공약수는 1뿐이다"
  hints: "p가 n 이하이면 p는 n!을 나눕니다. 그런 p가 n! + 1(succ (fact n))까지 나눈다면 이웃한 두 수를 함께 나누는 셈입니다. 소수에게는 있을 수 없는 일입니다."
         "dvd_fact에는 1 ≤ p가 필요합니다. two_le_of_prime hp로 2 ≤ p를, one_le_succ 1과 two_eq_succ_one으로 1 ≤ 2를 만들어 le_trans로 잇습니다. have h5 := dvd_fact h4 h가 p ∣ fact n이고, coprime_succ h5 hd가 p = 1을 줍니다. hp가 Prime 1이 되면 not_prime_one으로 끝납니다."
         "have h2 := two_le_of_prime hp, have h3 := one_le_succ 1, rw [← two_eq_succ_one] at h3, have h4 := le_trans h3 h2, have h5 := dvd_fact h4 h, have h6 := coprime_succ h5 hd, rw [h6] at hp, apply not_prime_one at hp, exact hp"
  no_card
  theorem prime_not_dvd_fact_succ (p n : MyNat) (hp : Prime p) (h : p ≤ n) (hd : p ∣ succ (fact n)) : False := by
    have h2 := two_le_of_prime hp
    have h3 := one_le_succ 1
    rw [← two_eq_succ_one] at h3
    have h4 := le_trans h3 h2
    have h5 := dvd_fact h4 h
    have h6 := coprime_succ h5 hd
    rw [h6] at hp
    apply not_prime_one at hp
    exact hp

Stage "factor.c3" "도전: 소수는 끝없이 많다" challenge par: 22 difficulty: 3
  teaches: "유클리드의 증명: n! + 1의 소인수는 n보다 크다"
  hints: "2300년 전 유클리드가 증명한 정리입니다. 어떤 수 n을 잡아도 n보다 큰 소수가 있습니다. 그러니 소수는 끝이 없습니다. 열쇠는 n! + 1입니다. 이 수에는 소인수가 있고, 그 소인수는 n 이하일 수 없습니다. n 이하의 수는 모두 n!을 나누는데, 소수는 이웃한 두 수를 함께 나누지 못하기 때문입니다."
         "먼저 2 ≤ succ (fact n)을 만듭니다. fact_pos n에 succ_le_succ를 대고 two_eq_succ_one을 거꾸로 씁니다. le_refl (succ (succ (fact n)))과 함께 exists_prime_factor_lt에 넣으면 succ (fact n)의 소인수가 나옵니다. obtain과 cases로 c, hc : Prime c, h3 : c ∣ succ (fact n)을 꺼내 use c, constructor, exact hc를 합니다. 남은 succ n ≤ c는 have h4 := le_or_lt c n으로 가릅니다. c ≤ n이면 1 ≤ c를 만들어 dvd_fact로 c ∣ fact n을 얻고, coprime_succ가 c = 1을 줍니다. hc가 Prime 1이 되어 모순입니다. 다른 갈래는 목표 그대로입니다."
         "have h := fact_pos n, apply succ_le_succ at h, rw [← two_eq_succ_one] at h, have h2 := le_refl (succ (succ (fact n))), have h3 := exists_prime_factor_lt h2 h, obtain h3, cases hc, use c, constructor, exact hc, have h4 := le_or_lt c n, cases h4, have h5 := two_le_of_prime hc, have h6 := one_le_succ 1, rw [← two_eq_succ_one] at h6, have h7 := le_trans h6 h5, have h8 := dvd_fact h7 h4, have h9 := coprime_succ h8 h3, rw [h9] at hc, apply not_prime_one at hc, contradiction, exact h4"
  no_card
  theorem exists_prime_gt (n : MyNat) : ∃ p, Prime p ∧ succ n ≤ p := by
    have h := fact_pos n
    apply succ_le_succ at h
    rw [← two_eq_succ_one] at h
    have h2 := le_refl (succ (succ (fact n)))
    have h3 := exists_prime_factor_lt h2 h
    obtain h3
    cases hc
    use c
    constructor
    exact hc
    have h4 := le_or_lt c n
    cases h4
    have h5 := two_le_of_prime hc
    have h6 := one_le_succ 1
    rw [← two_eq_succ_one] at h6
    have h7 := le_trans h6 h5
    have h8 := dvd_fact h7 h4
    have h9 := coprime_succ h8 h3
    rw [h9] at hc
    apply not_prime_one at hc
    contradiction
    exact h4

end MyNat

namespace Garden

def World.factor : WorldData where
  id := "factor"
  name := "소인수와 계승"
  requires := List.cons "prime.17" List.nil
  tree := "prime"
  useOps := List.cons "+" <| List.cons "*" <| List.cons "succ" <| List.cons "fact" List.nil
  stages := List.cons Stage.«factor.1» <|
    List.cons Stage.«factor.2» <|
    List.cons Stage.«factor.3» <|
    List.cons Stage.«factor.4» <|
    List.cons Stage.«factor.5» <|
    List.cons Stage.«factor.6» <|
    List.cons Stage.«factor.7» <|
    List.cons Stage.«factor.8» <|
    List.cons Stage.«factor.zero» <|
    List.cons Stage.«factor.nodiv» <|
    List.cons Stage.«factor.pc» <|
    List.cons Stage.«factor.9» <|
    List.cons Stage.«factor.10» <|
    List.cons Stage.«factor.11» <|
    List.cons Stage.«factor.12» <|
    List.cons Stage.«factor.13» <|
    List.cons Stage.«factor.c1» <|
    List.cons Stage.«factor.c2» <|
    List.cons Stage.«factor.c3» List.nil

end Garden
