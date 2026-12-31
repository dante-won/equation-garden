module

prelude
public import Garden.World.Derivative
import Garden.StageCmd
import Garden.Tactic

/-!
# 미적분 나무: 미분 계산(본줄기 20, 도전 4)와 물결과 자람(본줄기 17, 도전 4)

실수 나무의 "미분의 정의" 보스(곱의 미분)가 연다. 이 나무에는 공리가 없다. 미분계수 `Der f a m` 은
실수 나무에서 극한의 말로 정의한 것이고, 여기서 쓰는 미분 규칙은 모두 그 월드에서 증명해 받은 카드다.

* 함수는 판의 글자다(`f g s : R → R`). 합친 함수는 가정이 말한다(`hs : ∀ x, s x = f x * g x`).
* 도함수도 판의 글자다. `u` 가 `f` 의 도함수라는 것은 가정 `hf : ∀ x, Der f x (u x)` 가 말한다.
* 사인과 코사인, 지수함수는 이름 있는 함수로 두지 않는다. "미분하면 서로가 되는 짝"
  (`∀ x, Der s x (c x)`, `∀ x, Der c x (-s x)`)과 "미분해도 그대로인 함수"(`∀ x, Der e x (e x)`)라는
  가정으로 적는다. 그런 함수가 있다는 것은 말하지 않고, 있다면 무엇이 따라 나오는지만 증명한다.
* 미분계수는 하나뿐이라는 것(`der_unique`)이 "미분 계산" 월드의 보스다. 이것으로 함수의 등식에서 수의 등식을 얻는다.
-/

public section

namespace Rng


Stage "deriv.1" "x² + x의 미분" theorem par: 4
  teaches: "받아 둔 미분 카드로 미분계수를 계산한다. have로 조각마다 미분계수를 얻고 합의 미분으로 모은다"
  hints: "새 나무입니다. 실수 나무에서 미분계수 Der f a m을 정의하고 합, 상수배, 곱의 미분을 증명했습니다. 이제 그 카드들로 계산합니다. 정의를 다시 풀 일은 거의 없습니다. 함수 g는 x * x, u는 x, s는 둘의 합입니다. a에서 s의 미분계수가 a + a + 1임을 보이세요. have에 카드와 가정을 넣어 조각마다 미분계수를 얻고 모으면 됩니다."
         "have에 der_sq와 hg, 점 a를 넣으면 Der g a (a + a)가 생깁니다. der_id와 hu, 점 a로 Der u a 1을 얻습니다. 둘과 hs를 der_add에 넣으면 목표와 같습니다."
         "have h := der_sq hg a, have h2 := der_id hu a, have h3 := der_add h h2 hs, exact h3"
  no_card
  theorem der_sq_add_id (g u s : R → R) (a : R) (hg : ∀ x, g x = x * x) (hu : ∀ x, u x = x) (hs : ∀ x, s x = g x + u x) : Der s a (a + a + 1) := by
    have h := der_sq hg a
    have h2 := der_id hu a
    have h3 := der_add h h2 hs
    exact h3

Stage "deriv.2" "연습: 2x로 적기" practice par: 4
  teaches: "미분계수의 식을 다듬는다. 목표의 (1 + 1) * a를 펼치면 a + a다"
  hints: "x * x의 미분계수는 a + a로 받았습니다. 흔히 적는 꼴은 2a, 여기서는 (1 + 1) * a입니다. 목표 쪽을 펼쳐서 받은 것과 같게 만드세요."
         "der_sq에 hs와 점 a를 넣습니다. 목표의 (1 + 1) * a를 add_mul로 나누고 one_mul로 1을 지우면 a + a입니다."
         "have h := der_sq hs a, rw [add_mul], rw [one_mul], exact h"
  no_card
  theorem der_two_x (s : R → R) (a : R) (hs : ∀ x, s x = x * x) : Der s a ((1 + 1) * a) := by
    have h := der_sq hs a
    rw [add_mul]
    rw [one_mul]
    exact h

Stage "deriv.3" "부호를 바꾼 함수" theorem par: 20
  teaches: "g x = -f x이면 g의 미분계수는 -m이다. 정의로 돌아가 보인다"
  hints: "부호를 바꾼 함수의 기울기는 부호가 바뀝니다. 이 카드는 아직 없으니 정의로 보입니다. 받은 e를 그대로 f에 건네면 됩니다. 오차의 식은 부호만 다르고, 절댓값은 부호를 보지 않습니다."
         "정의 둘을 풀고 intro 둘. h에 hf를 대고 obtain, cases, use c, constructor, exact hc, intro 둘. h2에 h를 대면 f의 오차의 부등식입니다. 목표는 hg 둘로 바꾸고, neg_mul로 부호를 꺼낸 뒤 neg_sub_neg를 두 번 써서 부호 하나로 모읍니다. abs_neg로 지우면 h2와 같습니다."
         "rw [der_def], rw [der_def] at hf, intro, intro, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, apply h at h2, rw [hg], rw [hg], rw [neg_mul], rw [neg_sub_neg], rw [neg_sub_neg], rw [abs_neg], exact h2"
  theorem der_neg (f g : R → R) (a m : R) (hf : Der f a m) (hg : ∀ x, g x = -f x) : Der g a (-m) := by
    rw [der_def]
    rw [der_def] at hf
    intro
    intro
    apply hf at h
    obtain h
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    apply h at h2
    rw [hg]
    rw [hg]
    rw [neg_mul]
    rw [neg_sub_neg]
    rw [neg_sub_neg]
    rw [abs_neg]
    exact h2

Stage "deriv.4" "연습: -x²의 미분" practice par: 3
  teaches: "새 카드 der_neg를 계산에 쓴다"
  hints: "방금 만든 카드를 써 보세요. g는 x * x, s는 -g입니다."
         "der_sq에 hg와 점 a를 넣고, 그것과 hs를 der_neg에 넣으면 목표입니다."
         "have h := der_sq hg a, have h2 := der_neg h hs, exact h2"
  no_card
  theorem der_neg_sq (g s : R → R) (a : R) (hg : ∀ x, g x = x * x) (hs : ∀ x, s x = -g x) : Der s a (-(a + a)) := by
    have h := der_sq hg a
    have h2 := der_neg h hs
    exact h2

Stage "deriv.5" "연습: 빼기 넷을 바꿔 묶기" practice par: 6
  teaches: "a - b - (c - d) = a - c - (b - d). 빼기의 미분에 쓸 등식"
  hints: "차의 미분을 보이려면 빼기 넷을 바꿔 묶어야 합니다. 더하기에서는 add_sub_add_comm이 그 일을 했습니다. 빼기를 더하기와 부호로 풀어 그 카드를 쓰고 다시 묶으세요."
         "sub_def로 a - b와 c - d를 풉니다(자리를 골라야 합니다). add_sub_add_comm으로 바꿔 묶고, neg_sub_neg로 부호 둘을 하나로 모은 뒤 sub_def를 거꾸로 써서 빼기로 되돌립니다."
         "rw [sub_def a b], rw [sub_def c d], rw [add_sub_add_comm], rw [neg_sub_neg], rw [← sub_def], rfl"
  theorem sub_sub_sub_comm (a b c d : R) : a - b - (c - d) = a - c - (b - d) := by
    rw [sub_def a b]
    rw [sub_def c d]
    rw [add_sub_add_comm]
    rw [neg_sub_neg]
    rw [← sub_def]
    rfl

Stage "deriv.6" "연습: 반씩 모으기, 빼기" practice par: 4
  teaches: "abs a와 abs b가 모두 e * half * t 이하이면 abs (a - b) ≤ e * t다"
  hints: "오차 둘을 더해 모으는 카드 abs_add_le_halves는 있습니다. 빼는 것도 같습니다. b의 부호를 바꿔도 절댓값은 같으니, h2를 -b의 부등식으로 바꾸고 그 카드에 넣으세요."
         "h2에 abs_neg를 거꾸로 써서 abs (-b)로 바꿉니다. h1과 h2를 abs_add_le_halves에 넣고, 얻은 것의 a + -b를 sub_def 거꾸로로 a - b로 묶습니다."
         "rw [← abs_neg] at h2, have h3 := abs_add_le_halves h1 h2, rw [← sub_def] at h3, exact h3"
  theorem abs_sub_le_halves (a b e t : R) (h1 : abs a ≤ e * half * t) (h2 : abs b ≤ e * half * t) : abs (a - b) ≤ e * t := by
    rw [← abs_neg] at h2
    have h3 := abs_add_le_halves h1 h2
    rw [← sub_def] at h3
    exact h3

Stage "deriv.7" "차의 미분" theorem par: 31
  teaches: "f의 미분계수가 m이고 g의 미분계수가 n이면 f - g의 미분계수는 m - n이다"
  hints: "합의 미분과 같은 길입니다. e의 반을 f와 g에 건네고 d 둘을 exists_lt_both로 맞춥니다. 오차 둘은 앞 판의 카드로 모읍니다. 목표의 식은 빼기 넷을 바꿔 묶는 카드를 두 번 써서 f의 오차에서 g의 오차를 뺀 꼴로 만듭니다."
         "정의 셋을 풀고 intro 둘. h에 mul_half_pos를 대고 have에 hf와 h, hg와 h를 넣습니다. obtain 둘, cases 둘, exists_lt_both, obtain, cases, use p, constructor, exact hp, intro 둘. h5에 h4를 대고 cases, h2와 h3을 대면 오차 둘의 부등식입니다. 둘을 abs_sub_le_halves에 넣습니다. 목표는 hs 둘, sub_mul, sub_sub_sub_comm 둘로 같은 모양이 됩니다. 첫 sub_sub_sub_comm은 f x - g x - (f a - g a) 자리를 고릅니다."
         "rw [der_def], rw [der_def] at hf, rw [der_def] at hg, intro, intro, apply mul_half_pos at h, have h2 := hf h, have h3 := hg h, obtain h2, obtain h3, cases hc, cases hd, have h4 := exists_lt_both hc hd, obtain h4, cases hp, use p, constructor, exact hp, intro, intro, apply h4 at h5, cases h5, apply h2 at h5, apply h3 at h6, have h7 := abs_sub_le_halves h5 h6, rw [hs], rw [hs], rw [sub_mul], rw [sub_sub_sub_comm (f x) (g x) (f a) (g a)], rw [sub_sub_sub_comm], exact h7"
  theorem der_sub (f g s : R → R) (a m n : R) (hf : Der f a m) (hg : Der g a n) (hs : ∀ x, s x = f x - g x) : Der s a (m - n) := by
    rw [der_def]
    rw [der_def] at hf
    rw [der_def] at hg
    intro
    intro
    apply mul_half_pos at h
    have h2 := hf h
    have h3 := hg h
    obtain h2
    obtain h3
    cases hc
    cases hd
    have h4 := exists_lt_both hc hd
    obtain h4
    cases hp
    use p
    constructor
    exact hp
    intro
    intro
    apply h4 at h5
    cases h5
    apply h2 at h5
    apply h3 at h6
    have h7 := abs_sub_le_halves h5 h6
    rw [hs]
    rw [hs]
    rw [sub_mul]
    rw [sub_sub_sub_comm (f x) (g x) (f a) (g a)]
    rw [sub_sub_sub_comm]
    exact h7

Stage "deriv.8" "연습: x² - x의 미분" practice par: 4
  teaches: "새 카드 der_sub를 계산에 쓴다"
  hints: "g는 x * x, u는 x, s는 g - u입니다. 첫 판과 같은 길에 der_sub를 씁니다."
         "der_sq와 der_id로 미분계수 둘을 얻고, 둘과 hs를 der_sub에 넣습니다."
         "have h := der_sq hg a, have h2 := der_id hu a, have h3 := der_sub h h2 hs, exact h3"
  no_card
  theorem der_sq_sub_id (g u s : R → R) (a : R) (hg : ∀ x, g x = x * x) (hu : ∀ x, u x = x) (hs : ∀ x, s x = g x - u x) : Der s a (a + a - 1) := by
    have h := der_sq hg a
    have h2 := der_id hu a
    have h3 := der_sub h h2 hs
    exact h3

Stage "deriv.9" "상수를 더해도 기울기는 같다" theorem par: 4
  teaches: "f에 상수 함수를 더한 함수의 미분계수는 f의 것과 같다"
  hints: "그래프를 위아래로 옮겨도 기울기는 변하지 않습니다. u는 언제나 c인 함수이고 s는 f + u입니다. 상수 함수의 미분계수는 0이라는 카드와 합의 미분을 쓰세요."
         "der_const에 hu와 점 a를 넣어 Der u a 0을 얻습니다. hf와 그것, hs를 der_add에 넣으면 Der s a (m + 0)입니다. add_zero로 다듬습니다."
         "have h := der_const hu a, have h2 := der_add hf h hs, rw [add_zero] at h2, exact h2"
  theorem der_add_const (f u s : R → R) (a m c : R) (hf : Der f a m) (hu : ∀ x, u x = c) (hs : ∀ x, s x = f x + u x) : Der s a m := by
    have h := der_const hu a
    have h2 := der_add hf h hs
    rw [add_zero] at h2
    exact h2

Stage "deriv.10" "x를 곱한 함수" theorem par: 5
  teaches: "s x = x * f x이면 미분계수는 f a + a * m이다. 곱의 미분에 x의 미분 1을 넣는다"
  hints: "g는 x를 그대로 내놓는 함수이고 s는 g * f입니다. 곱의 미분 der_mul은 앞의 미분계수에 뒤의 값을 곱하고, 앞의 값에 뒤의 미분계수를 곱해 더합니다. g의 미분계수는 1, a에서의 값은 a입니다."
         "der_id에 hg와 점 a를 넣고, 그것과 hf, hs를 der_mul에 넣으면 Der s a (1 * f a + g a * m)입니다. one_mul로 1을 지우고 hg로 g a를 a로 바꿉니다."
         "have h := der_id hg a, have h2 := der_mul h hf hs, rw [one_mul] at h2, rw [hg] at h2, exact h2"
  theorem der_id_mul (f g s : R → R) (a m : R) (hf : Der f a m) (hg : ∀ x, g x = x) (hs : ∀ x, s x = g x * f x) : Der s a (f a + a * m) := by
    have h := der_id hg a
    have h2 := der_mul h hf hs
    rw [one_mul] at h2
    rw [hg] at h2
    exact h2

Stage "deriv.11" "제곱한 함수" theorem par: 5
  teaches: "s x = f x * f x이면 미분계수는 (1 + 1) * (f a * m)이다. 속에 든 함수의 미분계수 m이 곱해진다"
  hints: "함수를 제곱하면 기울기는 2 f(a) m입니다. 속에 든 f의 기울기 m이 한 번 더 곱해집니다. 연쇄 법칙의 첫 모습입니다. 곱의 미분에 f를 두 번 넣으세요."
         "der_mul에 hf, hf, hs를 넣으면 Der s a (m * f a + f a * m)입니다. mul_comm으로 m * f a를 f a * m으로 뒤집습니다(자리를 고릅니다). 목표의 (1 + 1) * (f a * m)은 add_mul과 one_mul로 펼치면 같습니다."
         "have h := der_mul hf hf hs, rw [mul_comm m (f a)] at h, rw [add_mul], rw [one_mul], exact h"
  theorem der_fsq (f s : R → R) (a m : R) (hf : Der f a m) (hs : ∀ x, s x = f x * f x) : Der s a ((1 + 1) * (f a * m)) := by
    have h := der_mul hf hf hs
    rw [mul_comm m (f a)] at h
    rw [add_mul]
    rw [one_mul]
    exact h

Stage "deriv.12" "연습: x⁴의 미분" practice par: 4
  teaches: "제곱한 함수의 카드를 x * x에 쓴다"
  hints: "g는 x * x이고 s는 g * g, 곧 x⁴입니다. 앞 판의 카드 der_fsq에 g의 미분계수를 넣으세요."
         "der_sq에 hg와 점 a를 넣고, 그것과 hs를 der_fsq에 넣습니다. 남은 g a를 hg로 a * a로 바꾸면 목표입니다."
         "have h := der_sq hg a, have h2 := der_fsq h hs, rw [hg] at h2, exact h2"
  no_card
  theorem der_fourth (g s : R → R) (a : R) (hg : ∀ x, g x = x * x) (hs : ∀ x, s x = g x * g x) : Der s a ((1 + 1) * (a * a * (a + a))) := by
    have h := der_sq hg a
    have h2 := der_fsq h hs
    rw [hg] at h2
    exact h2

Stage "deriv.13" "셋의 곱" theorem par: 5
  teaches: "세 함수의 곱의 미분계수는 하나씩 번갈아 미분한 셋의 합이다"
  hints: "셋을 곱한 함수는 둘을 먼저 곱한 u에 셋째 w를 곱한 것입니다. 곱의 미분을 두 번 쓰세요. 하나씩 번갈아 미분한 것 셋이 더해집니다."
         "der_mul에 hf, hg, hu를 넣어 u의 미분계수를 얻고, 그것과 hw, hs를 der_mul에 넣습니다. add_mul로 펼치고 hu로 u a를 f a * g a로 바꾸면 목표입니다."
         "have h := der_mul hf hg hu, have h2 := der_mul h hw hs, rw [add_mul] at h2, rw [hu] at h2, exact h2"
  no_card
  theorem der_mul3 (f g w u s : R → R) (a m n k : R) (hf : Der f a m) (hg : Der g a n) (hw : Der w a k) (hu : ∀ x, u x = f x * g x) (hs : ∀ x, s x = u x * w x) : Der s a (m * g a * w a + f a * n * w a + f a * g a * k) := by
    have h := der_mul hf hg hu
    have h2 := der_mul h hw hs
    rw [add_mul] at h2
    rw [hu] at h2
    exact h2

Stage "deriv.14" "연습: x³의 미분" practice par: 13
  teaches: "곱의 미분을 두 번 써서 x³의 미분계수가 (1 + 1 + 1) * (a * a)임을 보인다"
  hints: "g는 x, u는 g * g, s는 u * g입니다. 곱의 미분을 두 번 쓰고 식을 다듬으면 3a²입니다. 얻은 것과 목표를 양쪽에서 펼쳐 a * a 셋의 합으로 맞추세요."
         "der_id로 g의 미분계수 1을 얻고 der_mul을 두 번 씁니다. 얻은 것에서 hu, hg로 함수의 값을 a로 바꾸고 one_mul, mul_one 둘, add_mul로 a * a + a * a + a * a를 만듭니다. 목표는 add_mul 둘과 one_mul로 같은 꼴이 됩니다."
         "have h := der_id hg a, have h2 := der_mul h h hu, have h3 := der_mul h2 h hs, rw [hu] at h3, rw [hg] at h3, rw [one_mul] at h3, rw [mul_one] at h3, rw [mul_one] at h3, rw [add_mul] at h3, rw [add_mul], rw [add_mul], rw [one_mul], exact h3"
  no_card
  theorem der_cube_id (g u s : R → R) (a : R) (hg : ∀ x, g x = x) (hu : ∀ x, u x = g x * g x) (hs : ∀ x, s x = u x * g x) : Der s a ((1 + 1 + 1) * (a * a)) := by
    have h := der_id hg a
    have h2 := der_mul h h hu
    have h3 := der_mul h2 h hs
    rw [hu] at h3
    rw [hg] at h3
    rw [one_mul] at h3
    rw [mul_one] at h3
    rw [mul_one] at h3
    rw [add_mul] at h3
    rw [add_mul]
    rw [add_mul]
    rw [one_mul]
    exact h3

Stage "deriv.15" "도함수" theorem par: 4
  teaches: "u가 f의 도함수라는 것은 모든 x에서 Der f x (u x)라는 가정이 말한다. 점 a를 넣어 그 점의 미분계수를 꺼낸다"
  hints: "지금까지는 한 점 a에서의 미분계수를 다뤘습니다. 모든 점에서 미분계수를 내놓는 함수가 도함수입니다. u가 f의 도함수라는 것은 가정 hf: ∀ x, Der f x (u x)가 말합니다. have에 hf와 점 a를 넣으면 그 점의 미분계수 Der f a (u a)가 나옵니다. 곱 f * g의 a에서의 미분계수를 구하세요."
         "have에 hf와 a, hg와 a를 넣어 미분계수 둘을 꺼냅니다. 둘과 hs를 der_mul에 넣으면 목표입니다."
         "have h := hf a, have h2 := hg a, have h3 := der_mul h h2 hs, exact h3"
  no_card
  theorem der_fun_mul (f g u v s : R → R) (a : R) (hf : ∀ x, Der f x (u x)) (hg : ∀ x, Der g x (v x)) (hs : ∀ x, s x = f x * g x) : Der s a (u a * g a + f a * v a) := by
    have h := hf a
    have h2 := hg a
    have h3 := der_mul h h2 hs
    exact h3

Stage "deriv.16" "두 번 미분한 곱" theorem par: 12
  teaches: "곱을 두 번 미분하면 가운데 항이 두 배가 된다. 도함수의 도함수를 가정으로 적는다"
  hints: "u는 f의 도함수, v는 u의 도함수입니다. w는 g의 도함수, z는 w의 도함수입니다. 곱 f * g의 도함수는 u * g + f * w이고, 그것이 s입니다(p와 q의 합). s를 한 번 더 미분하세요. u * w가 두 번 나와서 두 배가 됩니다."
         "hu와 a, hg와 a로 미분계수를 꺼내 hp와 der_mul에 넣습니다. hf와 a, hw와 a도 꺼내 hq와 der_mul에 넣습니다. 둘과 hs를 der_add에 넣습니다. add_assoc을 거꾸로 써서 괄호를 풀고, v a * g a를 앞에 둔 add_assoc으로 u a * w a 둘을 묶습니다. 목표의 (1 + 1) * (u a * w a)는 add_mul과 one_mul로 펼칩니다."
         "have h := hu a, have h2 := hg a, have h3 := der_mul h h2 hp, have h4 := hf a, have h5 := hw a, have h6 := der_mul h4 h5 hq, have h7 := der_add h3 h6 hs, rw [← add_assoc] at h7, rw [add_assoc (v a * g a) (u a * w a) (u a * w a)] at h7, rw [add_mul], rw [one_mul], exact h7"
  no_card
  theorem der_leibniz (f u v g w z p q s : R → R) (a : R) (hf : ∀ x, Der f x (u x)) (hu : ∀ x, Der u x (v x)) (hg : ∀ x, Der g x (w x)) (hw : ∀ x, Der w x (z x)) (hp : ∀ x, p x = u x * g x) (hq : ∀ x, q x = f x * w x) (hs : ∀ x, s x = p x + q x) : Der s a (v a * g a + (1 + 1) * (u a * w a) + f a * z a) := by
    have h := hu a
    have h2 := hg a
    have h3 := der_mul h h2 hp
    have h4 := hf a
    have h5 := hw a
    have h6 := der_mul h4 h5 hq
    have h7 := der_add h3 h6 hs
    rw [← add_assoc] at h7
    rw [add_assoc (v a * g a) (u a * w a) (u a * w a)] at h7
    rw [add_mul]
    rw [one_mul]
    exact h7

Stage "deriv.17" "연습: 반은 더 작다" practice par: 5
  teaches: "0 < a이면 a * half < a다"
  hints: "보스를 준비합니다. 양수의 반은 그 수보다 작습니다. a * half가 양수이니 a * half에 그것을 더하면 더 커지고, 반 둘을 더하면 a입니다."
         "mul_half_pos에 h를 넣어 0 < a * half를 얻습니다. 그것과 수 a * half를 add_lt_add_left에 넣고 add_zero, half_add_half로 다듬으면 목표입니다."
         "have h2 := mul_half_pos h, have h3 := add_lt_add_left h2 (a * half), rw [add_zero] at h3, rw [half_add_half] at h3, exact h3"
  theorem mul_half_lt (a : R) (h : 0 < a) : a * half < a := by
    have h2 := mul_half_pos h
    have h3 := add_lt_add_left h2 (a * half)
    rw [add_zero] at h3
    rw [half_add_half] at h3
    exact h3

Stage "deriv.18" "양수는 지울 수 있다" theorem par: 13
  teaches: "0 < c이고 a * c ≤ b * c이면 a ≤ b다. 양변에 곱해진 양수를 지운다"
  hints: "양변에 같은 양수가 곱해져 있으면 지울 수 있습니다. c의 역수도 양수이니 양변에 곱해도 부등호가 그대로입니다. 곱한 뒤 c⁻¹ * c를 1로 줄이세요."
         "inv_pos에 hc를 넣고 le_of_lt로 0 ≤ c⁻¹을 만듭니다. h의 양변을 mul_comm으로 c * a, c * b로 뒤집고(자리를 고릅니다) mul_le_mul_left에 넣습니다. mul_assoc을 거꾸로 두 번 써서 c⁻¹ * c를 묶습니다. ne_of_gt에 hc를 넣고 inv_mul을 대면 c⁻¹ * c = 1입니다. 그것으로 바꾸고 one_mul 둘로 지웁니다."
         "have h2 := inv_pos hc, apply le_of_lt at h2, rw [mul_comm a c] at h, rw [mul_comm b c] at h, have h3 := mul_le_mul_left h2 h, rw [← mul_assoc] at h3, rw [← mul_assoc] at h3, apply ne_of_gt at hc, apply inv_mul at hc, rw [hc] at h3, rw [one_mul] at h3, rw [one_mul] at h3, exact h3"
  theorem le_of_mul_le_mul_right (a b c : R) (hc : 0 < c) (h : a * c ≤ b * c) : a ≤ b := by
    have h2 := inv_pos hc
    apply le_of_lt at h2
    rw [mul_comm a c] at h
    rw [mul_comm b c] at h
    have h3 := mul_le_mul_left h2 h
    rw [← mul_assoc] at h3
    rw [← mul_assoc] at h3
    apply ne_of_gt at hc
    apply inv_mul at hc
    rw [hc] at h3
    rw [one_mul] at h3
    rw [one_mul] at h3
    exact h3

Stage "deriv.19" "연습: 같은 것에서 뺀 둘" practice par: 6
  teaches: "a - b - (a - c) = c - b"
  hints: "같은 a에서 뺀 둘을 서로 빼면 a가 사라집니다. 빼기 넷을 바꿔 묶는 카드로 a끼리 모으세요."
         "sub_sub_sub_comm으로 a - a - (b - c)를 만들고 sub_self로 0으로 줄입니다. sub_def와 zero_add로 -(b - c)만 남기고 neg_sub로 뒤집습니다."
         "rw [sub_sub_sub_comm], rw [sub_self], rw [sub_def], rw [zero_add], rw [neg_sub], rfl"
  theorem sub_sub_sub_cancel (a b c : R) : a - b - (a - c) = c - b := by
    rw [sub_sub_sub_comm]
    rw [sub_self]
    rw [sub_def]
    rw [zero_add]
    rw [neg_sub]
    rfl

Stage "deriv.20" "보스: 미분계수는 하나뿐" boss par: 42
  teaches: "f의 a에서의 미분계수가 m이기도 하고 n이기도 하면 m = n이다. a에서 조금 떨어진 점 하나를 넣는다"
  hints: "한 점에서 기울기가 둘일 수는 없습니다. 어떤 양수 e보다도 abs (m - n)이 작음을 보이면 됩니다(eq_of_abs_sub_lt). e의 반의 반을 두 정의에 건네 d 둘을 얻고 맞춘 p를 구합니다. 그리고 점 p * half + a를 넣습니다. a에서 p * half만큼 떨어진 점입니다. 두 오차의 차에서 f가 사라지고 (m - n) * (p * half)만 남습니다. 양수 p * half를 지우면 abs (m - n) ≤ e * half입니다."
         "apply eq_of_abs_sub_lt, intro 둘. mul_half_pos를 두 번 써서 0 < e * half * half를 만들고 정의 둘에 건넵니다. obtain 둘, cases 둘, exists_lt_both, obtain, cases. hp로 0 < p * half와 p * half < p를 만들고, 뒤의 것에 h6을 대고 cases로 가릅니다. le_of_lt와 abs_of_nonneg로 abs (p * half) = p * half를 얻습니다. have에 add_sub_cancel과 수 p * half, a를 넣어 p * half + a - a = p * half를 얻습니다. h8을 두 등식으로 거꾸로 바꿔 abs (p * half + a - a) < c로 만들고 h4를 댄 뒤, 같은 두 등식으로 다듬습니다. h9와 h5도 같습니다. 둘을 abs_sub_le_halves에 넣고 sub_sub_sub_cancel, sub_mul 거꾸로, abs_mul, 그 등식으로 abs (m - n) * (p * half) ≤ e * half * (p * half)를 만듭니다. le_of_mul_le_mul_right로 지우고 mul_half_lt, lt_of_le_of_lt로 닫습니다."
         "apply eq_of_abs_sub_lt, intro, intro, have h2 := mul_half_pos h, have h3 := mul_half_pos h2, rw [der_def] at hf, rw [der_def] at hg, have h4 := hf h3, have h5 := hg h3, obtain h4, obtain h5, cases hc, cases hd, have h6 := exists_lt_both hc hd, obtain h6, cases hp, have h7 := mul_half_pos hp, have h8 := mul_half_lt hp, apply h6 at h8, cases h8, have h10 := le_of_lt h7, apply abs_of_nonneg at h10, have h11 := add_sub_cancel (p * half) a, rw [← h10] at h8, rw [← h11] at h8, apply h4 at h8, rw [h11] at h8, rw [h10] at h8, rw [← h10] at h9, rw [← h11] at h9, apply h5 at h9, rw [h11] at h9, rw [h10] at h9, have h12 := abs_sub_le_halves h9 h8, rw [sub_sub_sub_cancel] at h12, rw [← sub_mul] at h12, rw [abs_mul] at h12, rw [h10] at h12, have h13 := le_of_mul_le_mul_right h7 h12, have h14 := mul_half_lt h, have h15 := lt_of_le_of_lt h13 h14, exact h15"
  unlocks: ["wave", "chain"]
  theorem der_unique (f : R → R) (a m n : R) (hf : Der f a m) (hg : Der f a n) : m = n := by
    apply eq_of_abs_sub_lt
    intro
    intro
    have h2 := mul_half_pos h
    have h3 := mul_half_pos h2
    rw [der_def] at hf
    rw [der_def] at hg
    have h4 := hf h3
    have h5 := hg h3
    obtain h4
    obtain h5
    cases hc
    cases hd
    have h6 := exists_lt_both hc hd
    obtain h6
    cases hp
    have h7 := mul_half_pos hp
    have h8 := mul_half_lt hp
    apply h6 at h8
    cases h8
    have h10 := le_of_lt h7
    apply abs_of_nonneg at h10
    have h11 := add_sub_cancel (p * half) a
    rw [← h10] at h8
    rw [← h11] at h8
    apply h4 at h8
    rw [h11] at h8
    rw [h10] at h8
    rw [← h10] at h9
    rw [← h11] at h9
    apply h5 at h9
    rw [h11] at h9
    rw [h10] at h9
    have h12 := abs_sub_le_halves h9 h8
    rw [sub_sub_sub_cancel] at h12
    rw [← sub_mul] at h12
    rw [abs_mul] at h12
    rw [h10] at h12
    have h13 := le_of_mul_le_mul_right h7 h12
    have h14 := mul_half_lt h
    have h15 := lt_of_le_of_lt h13 h14
    exact h15

Stage "deriv.c1" "도전: 기울기 0인 둘의 곱" challenge par: 5 difficulty: 1
  teaches: "미분계수가 0인 두 함수의 곱은 미분계수가 0이다"
  hints: "두 함수 모두 a에서 기울기가 0입니다. 곱의 기울기도 0임을 보이세요."
         "der_mul에 hf, hg, hs를 넣고 zero_mul, mul_zero, add_zero로 줄입니다."
         "have h := der_mul hf hg hs, rw [zero_mul] at h, rw [mul_zero] at h, rw [add_zero] at h, exact h"
  no_card
  theorem der_const_prod (f g s : R → R) (a : R) (hf : Der f a 0) (hg : Der g a 0) (hs : ∀ x, s x = f x * g x) : Der s a 0 := by
    have h := der_mul hf hg hs
    rw [zero_mul] at h
    rw [mul_zero] at h
    rw [add_zero] at h
    exact h

Stage "deriv.c2" "도전: 부분적분" challenge par: 5 difficulty: 2
  teaches: "w의 미분계수가 m * g a이면 f * g - w의 미분계수는 f a * n이다"
  hints: "부분적분의 뼈대입니다. f * g를 미분하면 두 항이 나옵니다. 그 가운데 하나를 미분계수로 가진 w를 빼면 다른 하나만 남습니다."
         "der_mul로 u의 미분계수를 얻고 hw, hs와 함께 der_sub에 넣습니다. add_comm으로 순서를 바꾸고 add_sub_cancel로 지웁니다."
         "have h := der_mul hf hg hu, have h2 := der_sub h hw hs, rw [add_comm] at h2, rw [add_sub_cancel] at h2, exact h2"
  no_card
  theorem by_parts (f g w u s : R → R) (a m n : R) (hf : Der f a m) (hg : Der g a n) (hw : Der w a (m * g a)) (hu : ∀ x, u x = f x * g x) (hs : ∀ x, s x = u x - w x) : Der s a (f a * n) := by
    have h := der_mul hf hg hu
    have h2 := der_sub h hw hs
    rw [add_comm] at h2
    rw [add_sub_cancel] at h2
    exact h2

Stage "deriv.c3" "도전: 제곱해서 x가 되는 함수" challenge par: 4 difficulty: 2
  teaches: "f x * f x = x이면 (1 + 1) * (f a * m) = 1이다. 같은 함수의 미분계수 둘은 같다"
  hints: "f는 제곱근 같은 함수입니다. 제곱하면 x가 됩니다. s를 두 길로 미분하세요. 제곱한 함수로 보면 (1 + 1) * (f a * m)이고, x 그대로인 함수로 보면 1입니다. 미분계수는 하나뿐입니다."
         "der_fsq에 hf와 hs를 넣고, der_id에 hx와 점 a를 넣습니다. 둘을 der_unique에 넣으면 목표입니다."
         "have h := der_fsq hf hs, have h2 := der_id hx a, have h3 := der_unique h h2, exact h3"
  no_card
  theorem der_sqrt (f s : R → R) (a m : R) (hf : Der f a m) (hs : ∀ x, s x = f x * f x) (hx : ∀ x, s x = x) : (1 + 1) * (f a * m) = 1 := by
    have h := der_fsq hf hs
    have h2 := der_id hx a
    have h3 := der_unique h h2
    exact h3

Stage "deriv.c4" "도전: 세제곱한 함수" challenge par: 10 difficulty: 3
  teaches: "s x = f x * f x * f x이면 미분계수는 (1 + 1 + 1) * (f a * f a * m)이다"
  hints: "u는 f의 제곱, s는 u * f입니다. 제곱한 함수의 카드와 곱의 미분을 쓰고, 두 항을 f a * f a * m의 배수로 맞추세요."
         "der_fsq로 u의 미분계수를 얻고 hf, hs와 함께 der_mul에 넣습니다. hu로 u a를 풀고, mul_assoc과 mul_comm으로 첫 항을 (1 + 1) * (f a * f a * m)으로 만듭니다. 목표는 add_mul과 one_mul로 펼치면 같습니다."
         "have h := der_fsq hf hu, have h2 := der_mul h hf hs, rw [hu] at h2, rw [mul_assoc (1 + 1) (f a * m) (f a)] at h2, rw [mul_assoc (f a) m (f a)] at h2, rw [mul_comm m (f a)] at h2, rw [← mul_assoc (f a) (f a) m] at h2, rw [add_mul], rw [one_mul], exact h2"
  no_card
  theorem der_fcube (f u s : R → R) (a m : R) (hf : Der f a m) (hu : ∀ x, u x = f x * f x) (hs : ∀ x, s x = u x * f x) : Der s a ((1 + 1 + 1) * (f a * f a * m)) := by
    have h := der_fsq hf hu
    have h2 := der_mul h hf hs
    rw [hu] at h2
    rw [mul_assoc (1 + 1) (f a * m) (f a)] at h2
    rw [mul_assoc (f a) m (f a)] at h2
    rw [mul_comm m (f a)] at h2
    rw [← mul_assoc (f a) (f a) m] at h2
    rw [add_mul]
    rw [one_mul]
    exact h2

Stage "wave.1" "미분하면 서로가 되는 짝" theorem par: 5
  teaches: "s의 도함수가 c이고 c의 도함수가 -s인 짝. 사인과 코사인이 이런 짝이다"
  hints: "새 월드입니다. 함수 s와 c는 짝입니다. s를 미분하면 c가 되고, c를 미분하면 -s가 됩니다. 사인과 코사인이 바로 이런 짝입니다. 여기서는 사인이 무엇인지는 묻지 않습니다. 이런 짝이라는 가정만으로 무엇이 따라 나오는지 봅니다. s + c의 미분계수를 구하세요."
         "hs와 a, hc와 a로 미분계수를 꺼내고 hw와 함께 der_add에 넣습니다. c a + -s a를 sub_def 거꾸로로 c a - s a로 묶습니다."
         "have h := hs a, have h2 := hc a, have h3 := der_add h h2 hw, rw [← sub_def] at h3, exact h3"
  no_card
  theorem der_s_add_c (s c w : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hc : ∀ x, Der c x (-s x)) (hw : ∀ x, w x = s x + c x) : Der w a (c a - s a) := by
    have h := hs a
    have h2 := hc a
    have h3 := der_add h h2 hw
    rw [← sub_def] at h3
    exact h3

Stage "wave.2" "돌아오는 길" theorem par: 4
  teaches: "-c의 도함수는 s다. 미분해서 s가 되는 함수를 찾았다"
  hints: "c를 미분하면 -s입니다. 그러면 -c를 미분하면 s입니다. 미분해서 s가 되는 함수를 찾은 것이고, 이것이 적분의 씨앗입니다."
         "hc와 a로 미분계수를 꺼내고 hw와 함께 der_neg에 넣습니다. neg_neg로 부호 둘을 지웁니다."
         "have h := hc a, have h2 := der_neg h hw, rw [neg_neg] at h2, exact h2"
  no_card
  theorem der_neg_c (s c w : R → R) (a : R) (hc : ∀ x, Der c x (-s x)) (hw : ∀ x, w x = -c x) : Der w a (s a) := by
    have h := hc a
    have h2 := der_neg h hw
    rw [neg_neg] at h2
    exact h2

Stage "wave.3" "연습: s - c의 미분" practice par: 6
  teaches: "차의 미분을 짝에 쓴다"
  hints: "s - c를 미분하세요. 빼는 것의 미분계수가 -s a라서 부호가 두 번 겹칩니다."
         "미분계수 둘을 꺼내 der_sub에 넣습니다. sub_def로 풀고 neg_neg로 부호 둘을 지우면 c a + s a입니다."
         "have h := hs a, have h2 := hc a, have h3 := der_sub h h2 hw, rw [sub_def] at h3, rw [neg_neg] at h3, exact h3"
  no_card
  theorem der_s_sub_c (s c w : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hc : ∀ x, Der c x (-s x)) (hw : ∀ x, w x = s x - c x) : Der w a (c a + s a) := by
    have h := hs a
    have h2 := hc a
    have h3 := der_sub h h2 hw
    rw [sub_def] at h3
    rw [neg_neg] at h3
    exact h3

Stage "wave.4" "s 곱하기 c" theorem par: 6
  teaches: "짝의 곱의 미분계수는 c a * c a - s a * s a다"
  hints: "곱의 미분을 짝에 씁니다. 앞을 미분하면 c가 한 번 더 곱해지고, 뒤를 미분하면 -s가 곱해집니다."
         "미분계수 둘을 꺼내 der_mul에 넣습니다. mul_neg로 부호를 꺼내고 sub_def 거꾸로로 빼기로 묶습니다."
         "have h := hs a, have h2 := hc a, have h3 := der_mul h h2 hw, rw [mul_neg] at h3, rw [← sub_def] at h3, exact h3"
  no_card
  theorem der_s_mul_c (s c w : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hc : ∀ x, Der c x (-s x)) (hw : ∀ x, w x = s x * c x) : Der w a (c a * c a - s a * s a) := by
    have h := hs a
    have h2 := hc a
    have h3 := der_mul h h2 hw
    rw [mul_neg] at h3
    rw [← sub_def] at h3
    exact h3

Stage "wave.5" "s의 제곱" theorem par: 3
  teaches: "s * s의 미분계수는 (1 + 1) * (s a * c a)다"
  hints: "제곱한 함수의 카드를 s에 씁니다. 속에 든 s의 미분계수 c a가 곱해집니다."
         "hs와 a로 미분계수를 꺼내고 hw와 함께 der_fsq에 넣습니다."
         "have h := hs a, have h2 := der_fsq h hw, exact h2"
  no_card
  theorem der_s_sq (s c w : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hw : ∀ x, w x = s x * s x) : Der w a ((1 + 1) * (s a * c a)) := by
    have h := hs a
    have h2 := der_fsq h hw
    exact h2

Stage "wave.6" "연습: c의 제곱" practice par: 5
  teaches: "c * c의 미분계수는 -((1 + 1) * (c a * s a))다"
  hints: "c의 제곱도 같은 길입니다. c의 미분계수가 -s a라서 부호가 붙습니다. 부호를 맨 앞으로 꺼내세요."
         "hc와 a로 미분계수를 꺼내 der_fsq에 넣고 mul_neg를 두 번 씁니다."
         "have h := hc a, have h2 := der_fsq h hw, rw [mul_neg] at h2, rw [mul_neg] at h2, exact h2"
  no_card
  theorem der_c_sq (s c w : R → R) (a : R) (hc : ∀ x, Der c x (-s x)) (hw : ∀ x, w x = c x * c x) : Der w a (-((1 + 1) * (c a * s a))) := by
    have h := hc a
    have h2 := der_fsq h hw
    rw [mul_neg] at h2
    rw [mul_neg] at h2
    exact h2

Stage "wave.7" "s² + c²은 변하지 않는다" theorem par: 10
  teaches: "짝의 제곱의 합은 미분계수가 0이다. 사인과 코사인의 제곱의 합이 늘 같은 까닭"
  hints: "s의 제곱과 c의 제곱을 더한 함수는 기울기가 어디서나 0입니다. 사인의 제곱과 코사인의 제곱을 더하면 늘 1인 것과 이어지는 사실입니다. 앞의 두 판을 더하면 두 항이 서로 지워집니다."
         "s와 c의 미분계수를 꺼내 der_fsq에 넣고 둘을 der_add에 넣습니다. mul_neg 둘로 부호를 꺼내고, mul_comm으로 c a * s a를 s a * c a로 뒤집으면 add_neg로 0이 됩니다."
         "have h := hs a, have h2 := der_fsq h hp, have h3 := hc a, have h4 := der_fsq h3 hq, have h5 := der_add h2 h4 hw, rw [mul_neg] at h5, rw [mul_neg] at h5, rw [mul_comm (c a) (s a)] at h5, rw [add_neg] at h5, exact h5"
  no_card
  theorem der_pyth (s c p q w : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hc : ∀ x, Der c x (-s x)) (hp : ∀ x, p x = s x * s x) (hq : ∀ x, q x = c x * c x) (hw : ∀ x, w x = p x + q x) : Der w a 0 := by
    have h := hs a
    have h2 := der_fsq h hp
    have h3 := hc a
    have h4 := der_fsq h3 hq
    have h5 := der_add h2 h4 hw
    rw [mul_neg] at h5
    rw [mul_neg] at h5
    rw [mul_comm (c a) (s a)] at h5
    rw [add_neg] at h5
    exact h5

Stage "wave.8" "미분해도 그대로인 함수" theorem par: 3
  teaches: "e의 도함수가 e 자신이다. 지수함수가 이런 함수다. e * e의 미분계수는 (1 + 1) * (e a * e a)다"
  hints: "함수 e는 미분해도 자기 자신입니다. 지수함수가 바로 이런 함수입니다. 자라는 빠르기가 지금 크기와 같습니다. e의 제곱을 미분하세요."
         "he와 a로 미분계수를 꺼내고 hw와 함께 der_fsq에 넣습니다."
         "have h := he a, have h2 := der_fsq h hw, exact h2"
  no_card
  theorem der_e_sq (e w : R → R) (a : R) (he : ∀ x, Der e x (e x)) (hw : ∀ x, w x = e x * e x) : Der w a ((1 + 1) * (e a * e a)) := by
    have h := he a
    have h2 := der_fsq h hw
    exact h2

Stage "wave.9" "x 곱하기 e" theorem par: 5
  teaches: "x * e x의 미분계수는 (1 + a) * e a다"
  hints: "x를 곱한 함수의 카드 der_id_mul을 e에 씁니다. e a + a * e a를 e a로 묶은 꼴이 목표입니다. 목표 쪽을 펼치세요."
         "he와 a로 미분계수를 꺼내고 hg, hw와 함께 der_id_mul에 넣습니다. 목표의 (1 + a) * e a를 add_mul과 one_mul로 펼치면 같습니다."
         "have h := he a, have h2 := der_id_mul h hg hw, rw [add_mul], rw [one_mul], exact h2"
  no_card
  theorem der_id_mul_e (e g w : R → R) (a : R) (he : ∀ x, Der e x (e x)) (hg : ∀ x, g x = x) (hw : ∀ x, w x = g x * e x) : Der w a ((1 + a) * e a) := by
    have h := he a
    have h2 := der_id_mul h hg hw
    rw [add_mul]
    rw [one_mul]
    exact h2

Stage "wave.10" "연습: e 곱하기 s" practice par: 5
  teaches: "e * s의 미분계수는 e a * (s a + c a)다"
  hints: "자라는 함수에 흔들리는 함수를 곱했습니다. 곱의 미분을 쓰고 e a로 묶으세요."
         "미분계수 둘을 꺼내 der_mul에 넣고 mul_add를 거꾸로 써서 묶습니다."
         "have h := he a, have h2 := hs a, have h3 := der_mul h h2 hw, rw [← mul_add] at h3, exact h3"
  no_card
  theorem der_e_mul_s (e s c w : R → R) (a : R) (he : ∀ x, Der e x (e x)) (hs : ∀ x, Der s x (c x)) (hw : ∀ x, w x = e x * s x) : Der w a (e a * (s a + c a)) := by
    have h := he a
    have h2 := hs a
    have h3 := der_mul h h2 hw
    rw [← mul_add] at h3
    exact h3

Stage "wave.11" "그대로인 함수 둘의 합" theorem par: 5
  teaches: "미분해도 그대로인 두 함수의 합도 미분해도 그대로다"
  hints: "f와 g는 둘 다 미분해도 자기 자신입니다. 합 s도 그런지 보세요. 미분방정식 \"도함수가 자기 자신\"의 풀이 둘을 더해도 풀이라는 말입니다."
         "미분계수 둘을 꺼내 der_add에 넣으면 Der s a (f a + g a)입니다. hs를 거꾸로 써서 f a + g a를 s a로 묶습니다."
         "have h := hf a, have h2 := hg a, have h3 := der_add h h2 hs, rw [← hs] at h3, exact h3"
  no_card
  theorem der_self_add (f g s : R → R) (a : R) (hf : ∀ x, Der f x (f x)) (hg : ∀ x, Der g x (g x)) (hs : ∀ x, s x = f x + g x) : Der s a (s a) := by
    have h := hf a
    have h2 := hg a
    have h3 := der_add h h2 hs
    rw [← hs] at h3
    exact h3

Stage "wave.12" "연습: 풀이의 상수배" practice par: 4
  teaches: "미분해도 그대로인 함수의 상수배도 미분해도 그대로다"
  hints: "풀이에 상수를 곱해도 풀이입니다. 상수배의 미분 der_smul을 쓰세요."
         "hf와 a로 미분계수를 꺼내고 hg와 함께 der_smul에 넣습니다. hg를 거꾸로 써서 k * f a를 g a로 묶습니다."
         "have h := hf a, have h2 := der_smul h hg, rw [← hg] at h2, exact h2"
  no_card
  theorem der_self_smul (f g : R → R) (a k : R) (hf : ∀ x, Der f x (f x)) (hg : ∀ x, g x = k * f x) : Der g a (g a) := by
    have h := hf a
    have h2 := der_smul h hg
    rw [← hg] at h2
    exact h2

Stage "wave.13" "자라는 함수 곱하기 줄어드는 함수" theorem par: 6
  teaches: "도함수가 자기 자신인 함수와 자기의 반대인 함수를 곱하면 미분계수가 0이다"
  hints: "f는 미분하면 자기 자신, g는 미분하면 자기의 반대입니다. 하나는 자라고 하나는 줄어듭니다. 곱하면 기울기가 0입니다. 지수함수와 그 역수의 곱이 늘 1인 것과 이어집니다."
         "미분계수 둘을 꺼내 der_mul에 넣습니다. mul_neg로 부호를 꺼내면 add_neg로 0이 됩니다."
         "have h := hf a, have h2 := hg a, have h3 := der_mul h h2 hw, rw [mul_neg] at h3, rw [add_neg] at h3, exact h3"
  no_card
  theorem der_grow_decay (f g w : R → R) (a : R) (hf : ∀ x, Der f x (f x)) (hg : ∀ x, Der g x (-g x)) (hw : ∀ x, w x = f x * g x) : Der w a 0 := by
    have h := hf a
    have h2 := hg a
    have h3 := der_mul h h2 hw
    rw [mul_neg] at h3
    rw [add_neg] at h3
    exact h3

Stage "wave.14" "곱해서 1이 되는 두 함수" theorem par: 4
  teaches: "f x * g x가 늘 1이면 m * g a + f a * n = 0이다. 미분계수는 하나뿐이라는 카드를 쓴다"
  hints: "w는 f * g이고 늘 1입니다. w를 두 길로 미분하세요. 곱으로 보면 m * g a + f a * n이고, 상수 함수로 보면 0입니다. 미분계수는 하나뿐이니 둘이 같습니다."
         "der_mul에 hf, hg, hw를 넣고, der_const에 h1과 점 a를 넣습니다. 둘을 der_unique에 넣으면 목표입니다."
         "have h2 := der_mul hf hg hw, have h3 := der_const h1 a, have h4 := der_unique h2 h3, exact h4"
  no_card
  theorem der_mul_eq_one (f g w : R → R) (a m n : R) (hf : Der f a m) (hg : Der g a n) (hw : ∀ x, w x = f x * g x) (h1 : ∀ x, w x = 1) : m * g a + f a * n = 0 := by
    have h2 := der_mul hf hg hw
    have h3 := der_const h1 a
    have h4 := der_unique h2 h3
    exact h4

Stage "wave.15" "연습: 줄어드는 함수의 반대" practice par: 4
  teaches: "도함수가 자기의 반대인 함수 g에서, -g의 도함수는 g다"
  hints: "g를 미분하면 -g입니다. n은 -g입니다. n을 미분하면 g로 돌아옵니다. g를 두 번 미분하면 g라는 말입니다."
         "hg와 a로 미분계수를 꺼내고 hn과 함께 der_neg에 넣은 뒤 neg_neg로 다듬습니다."
         "have h := hg a, have h2 := der_neg h hn, rw [neg_neg] at h2, exact h2"
  no_card
  theorem der_neg_decay (g n : R → R) (a : R) (hg : ∀ x, Der g x (-g x)) (hn : ∀ x, n x = -g x) : Der n a (g a) := by
    have h := hg a
    have h2 := der_neg h hn
    rw [neg_neg] at h2
    exact h2

Stage "wave.16" "흔들림의 식" theorem par: 14
  teaches: "두 번 미분하면 부호가 바뀌는 함수 둘을 더해도 그렇다. 목표가 둘이다"
  hints: "f를 미분하면 u, u를 미분하면 -f입니다. f는 두 번 미분하면 부호가 바뀌는 함수입니다. 흔들리는 것들이 따르는 식입니다. g와 v도 같습니다. 합 s와 w도 그런 짝임을 보이세요. 목표는 \"그리고\"로 묶인 둘입니다."
         "constructor로 가릅니다. 첫 목표는 intro 뒤에 hf와 x, hg와 x로 미분계수를 꺼내 der_add에 넣고 hw를 거꾸로 써서 묶습니다. 둘째 목표는 hu와 x, hv와 x를 der_add에 넣고, neg_add_distrib을 거꾸로 써서 부호를 밖으로 꺼낸 뒤 hs를 거꾸로 씁니다."
         "constructor, intro, have h := hf x, have h2 := hg x, have h3 := der_add h h2 hs, rw [← hw] at h3, exact h3, intro, have h := hu x, have h2 := hv x, have h3 := der_add h h2 hw, rw [← neg_add_distrib] at h3, rw [← hs] at h3, exact h3"
  no_card
  theorem wave_add (f u g v s w : R → R) (hf : ∀ x, Der f x (u x)) (hu : ∀ x, Der u x (-f x)) (hg : ∀ x, Der g x (v x)) (hv : ∀ x, Der v x (-g x)) (hs : ∀ x, s x = f x + g x) (hw : ∀ x, w x = u x + v x) : (∀ x, Der s x (w x)) ∧ ∀ x, Der w x (-s x) := by
    constructor
    intro
    have h := hf x
    have h2 := hg x
    have h3 := der_add h h2 hs
    rw [← hw] at h3
    exact h3
    intro
    have h := hu x
    have h2 := hv x
    have h3 := der_add h h2 hw
    rw [← neg_add_distrib] at h3
    rw [← hs] at h3
    exact h3

Stage "wave.17" "보스: 두 물결이 지키는 것" boss par: 12
  teaches: "두 번 미분하면 부호가 바뀌는 두 함수 f, g에서 f * v - u * g의 미분계수는 0이다"
  hints: "f와 g는 같은 흔들림의 식을 따릅니다. u와 v는 그 도함수입니다. f * v - u * g는 어디서나 기울기가 0입니다. 두 물결이 함께 지키는 양입니다. 곱 둘을 미분하고 빼면 네 항이 둘씩 지워집니다."
         "hf와 a, hv와 a를 hp와 der_mul에 넣고, hu와 a, hg와 a를 hq와 der_mul에 넣습니다. 둘과 hw를 der_sub에 넣습니다. mul_neg와 neg_mul로 부호를 꺼내고, u a * v a를 앞에 둔 add_comm으로 순서를 맞추면 sub_self로 0이 됩니다."
         "have h := hf a, have h2 := hv a, have h3 := der_mul h h2 hp, have h4 := hu a, have h5 := hg a, have h6 := der_mul h4 h5 hq, have h7 := der_sub h3 h6 hw, rw [mul_neg] at h7, rw [neg_mul] at h7, rw [add_comm (u a * v a) (-(f a * g a))] at h7, rw [sub_self] at h7, exact h7"
  no_card
  theorem wronskian (f u g v p q w : R → R) (a : R) (hf : ∀ x, Der f x (u x)) (hu : ∀ x, Der u x (-f x)) (hg : ∀ x, Der g x (v x)) (hv : ∀ x, Der v x (-g x)) (hp : ∀ x, p x = f x * v x) (hq : ∀ x, q x = u x * g x) (hw : ∀ x, w x = p x - q x) : Der w a 0 := by
    have h := hf a
    have h2 := hv a
    have h3 := der_mul h h2 hp
    have h4 := hu a
    have h5 := hg a
    have h6 := der_mul h4 h5 hq
    have h7 := der_sub h3 h6 hw
    rw [mul_neg] at h7
    rw [neg_mul] at h7
    rw [add_comm (u a * v a) (-(f a * g a))] at h7
    rw [sub_self] at h7
    exact h7

Stage "wave.c1" "도전: x s + c" challenge par: 7 difficulty: 1
  teaches: "x * s x + c x의 미분계수는 a * c a다"
  hints: "x에 s를 곱하고 c를 더한 함수입니다. 미분하면 s a가 한 번 나오고 한 번 지워집니다."
         "hs와 a로 미분계수를 꺼내 hg, hp와 der_id_mul에 넣습니다. hc와 a도 꺼내 hw와 der_add에 넣습니다. s a를 앞에 둔 add_comm으로 순서를 바꾸면 add_neg_cancel_right로 지워집니다."
         "have h := hs a, have h2 := der_id_mul h hg hp, have h3 := hc a, have h4 := der_add h2 h3 hw, rw [add_comm (s a) (a * c a)] at h4, rw [add_neg_cancel_right] at h4, exact h4"
  no_card
  theorem der_id_s_add_c (s c g p w : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hc : ∀ x, Der c x (-s x)) (hg : ∀ x, g x = x) (hp : ∀ x, p x = g x * s x) (hw : ∀ x, w x = p x + c x) : Der w a (a * c a) := by
    have h := hs a
    have h2 := der_id_mul h hg hp
    have h3 := hc a
    have h4 := der_add h2 h3 hw
    rw [add_comm (s a) (a * c a)] at h4
    rw [add_neg_cancel_right] at h4
    exact h4

Stage "wave.c2" "도전: x e - e" challenge par: 6 difficulty: 2
  teaches: "x * e x - e x의 미분계수는 a * e a다. 미분해서 x * e가 되는 함수"
  hints: "미분해서 x * e가 되는 함수를 찾는 문제입니다. x * e에서 e를 빼면 됩니다. 확인해 보세요."
         "he와 a로 미분계수를 꺼내 hg, hp와 der_id_mul에 넣습니다. 그것과 e의 미분계수, hw를 der_sub에 넣습니다. add_comm으로 순서를 바꾸고 add_sub_cancel로 지웁니다."
         "have h := he a, have h2 := der_id_mul h hg hp, have h3 := der_sub h2 h hw, rw [add_comm] at h3, rw [add_sub_cancel] at h3, exact h3"
  no_card
  theorem der_id_e_sub_e (e g p w : R → R) (a : R) (he : ∀ x, Der e x (e x)) (hg : ∀ x, g x = x) (hp : ∀ x, p x = g x * e x) (hw : ∀ x, w x = p x - e x) : Der w a (a * e a) := by
    have h := he a
    have h2 := der_id_mul h hg hp
    have h3 := der_sub h2 h hw
    rw [add_comm] at h3
    rw [add_sub_cancel] at h3
    exact h3

Stage "wave.c3" "도전: 서로가 되는 짝" challenge par: 8 difficulty: 2
  teaches: "f의 도함수가 g, g의 도함수가 f이면 f² - g²의 미분계수는 0이다"
  hints: "이번 짝은 부호 없이 서로가 됩니다. 쌍곡선 함수가 이런 짝입니다. 제곱의 차가 변하지 않음을 보이세요."
         "미분계수를 꺼내 der_fsq에 넣고 둘을 der_sub에 넣습니다. mul_comm으로 g a * f a를 f a * g a로 뒤집으면 sub_self로 0이 됩니다."
         "have h := hf a, have h2 := der_fsq h hp, have h3 := hg a, have h4 := der_fsq h3 hq, have h5 := der_sub h2 h4 hw, rw [mul_comm (g a) (f a)] at h5, rw [sub_self] at h5, exact h5"
  no_card
  theorem der_hyp (f g p q w : R → R) (a : R) (hf : ∀ x, Der f x (g x)) (hg : ∀ x, Der g x (f x)) (hp : ∀ x, p x = f x * f x) (hq : ∀ x, q x = g x * g x) (hw : ∀ x, w x = p x - q x) : Der w a 0 := by
    have h := hf a
    have h2 := der_fsq h hp
    have h3 := hg a
    have h4 := der_fsq h3 hq
    have h5 := der_sub h2 h4 hw
    rw [mul_comm (g a) (f a)] at h5
    rw [sub_self] at h5
    exact h5

Stage "wave.c4" "도전: e의 역수" challenge par: 11 difficulty: 3
  teaches: "e x * q x가 늘 1이면 q의 미분계수는 -q a다. e의 역수는 줄어드는 함수다"
  hints: "q는 e에 곱해서 1이 되는 함수, 곧 e의 역수입니다. q를 미분하면 -q가 됨을 보이세요. 곱이 늘 1이라는 것에서 e a * q a + e a * n = 0을 얻습니다. e a는 0이 아니니 지울 수 있습니다."
         "he와 a로 미분계수를 꺼내 hq, hw와 der_mul에 넣고, der_const에 h1과 a를 넣어 둘을 der_unique에 넣습니다. mul_add를 거꾸로 써서 e a * (q a + n) = 0으로 묶습니다. h1에 a를 넣고 hw로 풀면 e a * q a = 1이고, ne_zero_of_mul_eq_one으로 e a ≠ 0을 얻습니다. eq_zero_of_mul_eq_zero로 q a + n = 0을 얻고 eq_neg_of_add_eq_zero를 댑니다."
         "have h2 := he a, have h3 := der_mul h2 hq hw, have h4 := der_const h1 a, have h5 := der_unique h3 h4, rw [← mul_add] at h5, have h6 := h1 a, rw [hw] at h6, apply ne_zero_of_mul_eq_one at h6, have h7 := eq_zero_of_mul_eq_zero h6 h5, apply eq_neg_of_add_eq_zero at h7, exact h7"
  no_card
  theorem der_e_inv (e q w : R → R) (a n : R) (he : ∀ x, Der e x (e x)) (hq : Der q a n) (hw : ∀ x, w x = e x * q x) (h1 : ∀ x, w x = 1) : n = -q a := by
    have h2 := he a
    have h3 := der_mul h2 hq hw
    have h4 := der_const h1 a
    have h5 := der_unique h3 h4
    rw [← mul_add] at h5
    have h6 := h1 a
    rw [hw] at h6
    apply ne_zero_of_mul_eq_one at h6
    have h7 := eq_zero_of_mul_eq_zero h6 h5
    apply eq_neg_of_add_eq_zero at h7
    exact h7

end Rng

namespace Garden

def World.deriv : WorldData where
  id := "deriv"
  name := "미분 계산"
  requires := List.cons "der.18" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" List.nil
  stages := List.cons Stage.«deriv.1» <|
    List.cons Stage.«deriv.2» <|
    List.cons Stage.«deriv.3» <|
    List.cons Stage.«deriv.4» <|
    List.cons Stage.«deriv.5» <|
    List.cons Stage.«deriv.6» <|
    List.cons Stage.«deriv.7» <|
    List.cons Stage.«deriv.8» <|
    List.cons Stage.«deriv.9» <|
    List.cons Stage.«deriv.10» <|
    List.cons Stage.«deriv.11» <|
    List.cons Stage.«deriv.12» <|
    List.cons Stage.«deriv.13» <|
    List.cons Stage.«deriv.14» <|
    List.cons Stage.«deriv.15» <|
    List.cons Stage.«deriv.16» <|
    List.cons Stage.«deriv.17» <|
    List.cons Stage.«deriv.18» <|
    List.cons Stage.«deriv.19» <|
    List.cons Stage.«deriv.20» <|
    List.cons Stage.«deriv.c1» <|
    List.cons Stage.«deriv.c2» <|
    List.cons Stage.«deriv.c3» <|
    List.cons Stage.«deriv.c4» List.nil

def World.wave : WorldData where
  id := "wave"
  name := "물결과 자람"
  requires := List.cons "deriv.20" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" List.nil
  stages := List.cons Stage.«wave.1» <|
    List.cons Stage.«wave.2» <|
    List.cons Stage.«wave.3» <|
    List.cons Stage.«wave.4» <|
    List.cons Stage.«wave.5» <|
    List.cons Stage.«wave.6» <|
    List.cons Stage.«wave.7» <|
    List.cons Stage.«wave.8» <|
    List.cons Stage.«wave.9» <|
    List.cons Stage.«wave.10» <|
    List.cons Stage.«wave.11» <|
    List.cons Stage.«wave.12» <|
    List.cons Stage.«wave.13» <|
    List.cons Stage.«wave.14» <|
    List.cons Stage.«wave.15» <|
    List.cons Stage.«wave.16» <|
    List.cons Stage.«wave.17» <|
    List.cons Stage.«wave.c1» <|
    List.cons Stage.«wave.c2» <|
    List.cons Stage.«wave.c3» <|
    List.cons Stage.«wave.c4» List.nil

end Garden
