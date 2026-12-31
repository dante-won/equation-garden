module

prelude
public import Garden.World.Chain
import Garden.StageCmd
import Garden.Tactic

/-!
# 미적분 나무: 덧셈정리(본줄기 9, 도전 2)와 삼각함수의 미분(본줄기 8, 도전 2)

"사슬 잇기" 보스가 연다. 공리는 없다. 사인, 코사인, 지수함수는 이름 있는 함수가 아니라
"덧셈정리를 만족하는 함수"라는 가정으로만 나온다(수의 본보기가 유리수라서 진짜 sin 을 담을 수 없다).

* 덧셈정리는 가정이 말한다(`hs : ∀ x y, s (x + y) = s x * c y + c x * s y`). 배각, 반각, 차의 공식을 거기서 얻는다.
* 미분은 0 에서의 미분계수 하나에서 시작한다(`Der s 0 1`). 덧셈정리로 `s x` 를 `x - a` 의 함수로 적고,
  연쇄 법칙으로 0 에서의 미분계수를 `a` 로 옮긴다(`der_shift`).
-/

public section

namespace Rng


Stage "angle.1" "코사인의 덧셈정리" theorem par: 2
  teaches: "덧셈정리를 가정으로 받아 쓴다. 같은 각을 두 번 더하면 c (a + a) = c a * c a - s a * s a다"
  hints: "새 월드입니다. s와 c는 사인과 코사인을 닮은 함수입니다. 이 둘이 무엇인지는 가정이 말합니다. hc는 코사인의 덧셈정리입니다. 어떤 x, y를 넣어도 성립하므로 rw에 쓰면 c (a + a)가 그대로 풀립니다."
         "rw에 hc를 쓰면 c (a + a)가 c a * c a - s a * s a로 풀립니다. 양쪽이 같으니 rfl로 끝냅니다."
         "rw [hc], rfl"
  no_card
  theorem cos_double (s c : R → R) (a : R) (hc : ∀ x y, c (x + y) = c x * c y - s x * s y) : c (a + a) = c a * c a - s a * s a := by
    rw [hc]
    rfl

Stage "angle.2" "연습: 사인의 배각" practice par: 5
  teaches: "사인의 덧셈정리에 같은 각을 넣으면 s (a + a) = (1 + 1) * (s a * c a)다"
  hints: "hs는 사인의 덧셈정리입니다. 같은 각을 두 번 더하면 두 항이 같은 것이 되어 2배가 됩니다. 2는 1 + 1로 적습니다."
         "hs로 s (a + a)를 풉니다. mul_comm으로 c a * s a를 s a * c a로 바꾸면 같은 것 둘의 합입니다. 목표의 (1 + 1) * 를 add_mul과 one_mul로 펼치면 같아집니다."
         "rw [hs], rw [mul_comm (c a) (s a)], rw [add_mul], rw [one_mul], rfl"
  no_card
  theorem sin_double (s c : R → R) (a : R) (hs : ∀ x y, s (x + y) = s x * c y + c x * s y) : s (a + a) = (1 + 1) * (s a * c a) := by
    rw [hs]
    rw [mul_comm (c a) (s a)]
    rw [add_mul]
    rw [one_mul]
    rfl

Stage "angle.3" "코사인의 배각을 사인으로" theorem par: 14
  teaches: "s x * s x + c x * c x = 1을 써서 c (a + a) = 1 - (1 + 1) * (s a * s a)를 보인다"
  hints: "새 가정 hp는 사인의 제곱과 코사인의 제곱을 더하면 1이라는 것입니다. 이것으로 배각 공식에서 c a * c a를 지워 사인만 남깁니다. c a * c a는 1 - s a * s a와 같습니다. 이 등식을 가정으로 만들어 목표에 거꾸로 쓰세요."
         "hc로 풉니다. have에 add_sub_cancel과 수 c a * c a, s a * s a를 넣고, hp에 a를 넣어 얻은 가정을 add_comm으로 순서를 바꿔 거기에 쓰면 1 - s a * s a = c a * c a가 됩니다. 그것을 거꾸로 써서 목표의 c a * c a를 바꿉니다. 오른쪽은 add_mul, one_mul로 펼치고, sub_def, neg_add_distrib, add_assoc(거꾸로), sub_def(거꾸로 두 번)로 왼쪽과 같은 꼴로 만듭니다."
         "rw [hc], have h := add_sub_cancel (c a * c a) (s a * s a), have h2 := hp a, rw [add_comm] at h2, rw [h2] at h, rw [← h], rw [add_mul], rw [one_mul], rw [sub_def 1 (s a * s a + s a * s a)], rw [neg_add_distrib], rw [← add_assoc], rw [← sub_def], rw [← sub_def], rfl"
  no_card
  theorem cos_double_sin (s c : R → R) (a : R) (hc : ∀ x y, c (x + y) = c x * c y - s x * s y) (hp : ∀ x, s x * s x + c x * c x = 1) : c (a + a) = 1 - (1 + 1) * (s a * s a) := by
    rw [hc]
    have h := add_sub_cancel (c a * c a) (s a * s a)
    have h2 := hp a
    rw [add_comm] at h2
    rw [h2] at h
    rw [← h]
    rw [add_mul]
    rw [one_mul]
    rw [sub_def 1 (s a * s a + s a * s a)]
    rw [neg_add_distrib]
    rw [← add_assoc]
    rw [← sub_def]
    rw [← sub_def]
    rfl

Stage "angle.4" "연습: 코사인의 배각을 코사인으로" practice par: 13
  teaches: "같은 길로 c (a + a) = (1 + 1) * (c a * c a) - 1을 보인다"
  hints: "이번에는 s a * s a를 지워 코사인만 남깁니다. s a * s a는 1 - c a * c a와 같습니다."
         "hc로 풉니다. add_sub_cancel에 s a * s a와 c a * c a를 넣고 hp a를 거기에 쓰면 1 - c a * c a = s a * s a입니다. 거꾸로 써서 목표의 s a * s a를 바꿉니다. sub_def와 neg_sub로 빼기의 괄호를 풀고, 오른쪽은 add_mul, one_mul로 펼칩니다. 남은 빼기 둘을 sub_def로 더하기로 바꾸고 add_assoc를 거꾸로 쓰면 같습니다."
         "rw [hc], have h := add_sub_cancel (s a * s a) (c a * c a), have h2 := hp a, rw [h2] at h, rw [← h], rw [sub_def (c a * c a) (1 - c a * c a)], rw [neg_sub], rw [add_mul], rw [one_mul], rw [sub_def (c a * c a) 1], rw [sub_def], rw [← add_assoc], rfl"
  no_card
  theorem cos_double_cos (s c : R → R) (a : R) (hc : ∀ x y, c (x + y) = c x * c y - s x * s y) (hp : ∀ x, s x * s x + c x * c x = 1) : c (a + a) = (1 + 1) * (c a * c a) - 1 := by
    rw [hc]
    have h := add_sub_cancel (s a * s a) (c a * c a)
    have h2 := hp a
    rw [h2] at h
    rw [← h]
    rw [sub_def (c a * c a) (1 - c a * c a)]
    rw [neg_sub]
    rw [add_mul]
    rw [one_mul]
    rw [sub_def (c a * c a) 1]
    rw [sub_def]
    rw [← add_assoc]
    rfl

Stage "angle.5" "반각 공식" theorem par: 6
  teaches: "배각 공식을 거꾸로 읽으면 (1 + 1) * (s a * s a) = 1 - c (a + a)다"
  hints: "방금 보인 배각 공식을 가정 hd로 받았습니다. 이것을 사인의 제곱에 대해 풀면 반각 공식입니다. 각 a + a의 코사인을 알면 각 a의 사인의 제곱을 압니다."
         "hd로 c (a + a)를 풉니다. 1 - (1 - …) 꼴이 됩니다. sub_def와 neg_sub로 괄호를 풀고, add_comm으로 순서를 바꾼 뒤 sub_add_cancel로 1을 지웁니다."
         "rw [hd], rw [sub_def 1 (1 - (1 + 1) * (s a * s a))], rw [neg_sub], rw [add_comm 1 ((1 + 1) * (s a * s a) - 1)], rw [sub_add_cancel], rfl"
  no_card
  theorem half_angle (s c : R → R) (a : R) (hd : ∀ x, c (x + x) = 1 - (1 + 1) * (s x * s x)) : (1 + 1) * (s a * s a) = 1 - c (a + a) := by
    rw [hd]
    rw [sub_def 1 (1 - (1 + 1) * (s a * s a))]
    rw [neg_sub]
    rw [add_comm 1 ((1 + 1) * (s a * s a) - 1)]
    rw [sub_add_cancel]
    rfl

Stage "angle.6" "차의 공식" theorem par: 7
  teaches: "s (-x) = -s x와 c (-x) = c x를 써서 s (a - b) = s a * c b - c a * s b를 보인다"
  hints: "빼기는 음수를 더하는 것입니다. 사인은 -x를 넣으면 부호가 바뀌고(ho), 코사인은 그대로입니다(he). 덧셈정리에 -b를 넣고 이 둘로 정리하세요."
         "sub_def로 a - b를 a + -b로 바꾸고 hs로 풉니다. he로 c (-b)를 c b로, ho로 s (-b)를 -s b로 바꿉니다. mul_neg로 부호를 밖으로 꺼내고 sub_def를 거꾸로 써서 빼기로 묶습니다."
         "rw [sub_def], rw [hs], rw [he], rw [ho], rw [mul_neg], rw [← sub_def], rfl"
  no_card
  theorem sin_sub (s c : R → R) (a b : R) (hs : ∀ x y, s (x + y) = s x * c y + c x * s y) (ho : ∀ x, s (-x) = -s x) (he : ∀ x, c (-x) = c x) : s (a - b) = s a * c b - c a * s b := by
    rw [sub_def]
    rw [hs]
    rw [he]
    rw [ho]
    rw [mul_neg]
    rw [← sub_def]
    rfl

Stage "angle.7" "연습: 코사인의 차" practice par: 8
  teaches: "같은 길로 c (a - b) = c a * c b + s a * s b를 보인다"
  hints: "코사인의 덧셈정리에 -b를 넣습니다. 빼기 뒤에 음수가 와서 더하기가 됩니다."
         "sub_def, hc, he, ho, mul_neg까지는 앞 판과 같습니다. 남은 빼기를 sub_def로 더하기로 바꾸고 neg_neg로 부호 둘을 지웁니다."
         "rw [sub_def], rw [hc], rw [he], rw [ho], rw [mul_neg], rw [sub_def], rw [neg_neg], rfl"
  no_card
  theorem cos_sub (s c : R → R) (a b : R) (hc : ∀ x y, c (x + y) = c x * c y - s x * s y) (ho : ∀ x, s (-x) = -s x) (he : ∀ x, c (-x) = c x) : c (a - b) = c a * c b + s a * s b := by
    rw [sub_def]
    rw [hc]
    rw [he]
    rw [ho]
    rw [mul_neg]
    rw [sub_def]
    rw [neg_neg]
    rfl

Stage "angle.8" "합과 차를 더하면" theorem par: 9
  teaches: "s (a + b) + s (a - b) = (1 + 1) * (s a * c b). 곱을 합으로 바꾸는 공식"
  hints: "합의 공식 hs와 차의 공식 hm을 더하면 c a * s b가 지워지고 s a * c b가 두 번 남습니다."
         "hs와 hm으로 풉니다. sub_def로 빼기를 더하기로 바꾸고, add_comm에 s a * c b와 -(c a * s b)를 적어 뒤의 둘을 바꿉니다. add_assoc를 거꾸로 써서 괄호를 옮기면 add_neg_cancel_right가 지웁니다. 오른쪽은 add_mul, one_mul로 펼칩니다."
         "rw [hs], rw [hm], rw [sub_def], rw [add_comm (s a * c b) (-(c a * s b))], rw [← add_assoc], rw [add_neg_cancel_right], rw [add_mul], rw [one_mul], rfl"
  no_card
  theorem prod_to_sum (s c : R → R) (a b : R) (hs : ∀ x y, s (x + y) = s x * c y + c x * s y) (hm : ∀ x y, s (x - y) = s x * c y - c x * s y) : s (a + b) + s (a - b) = (1 + 1) * (s a * c b) := by
    rw [hs]
    rw [hm]
    rw [sub_def]
    rw [add_comm (s a * c b) (-(c a * s b))]
    rw [← add_assoc]
    rw [add_neg_cancel_right]
    rw [add_mul]
    rw [one_mul]
    rfl

Stage "angle.9" "보스: 합의 제곱" boss par: 13
  teaches: "(s a + c a) * (s a + c a) = 1 + s (a + a)"
  hints: "사인과 코사인의 합을 제곱하면 제곱 둘과 곱 둘이 나옵니다. 제곱 둘은 더해서 1이고 곱 둘은 배각의 사인입니다. 오른쪽을 먼저 풀어 네 항으로 만들고, 왼쪽을 펼친 뒤 순서를 맞추세요."
         "hs로 s (a + a)를 풉니다. hp에 a를 넣은 가정을 거꾸로 써서 1을 제곱의 합으로 바꿉니다. 왼쪽은 add_mul, mul_add 두 번으로 펼칩니다. add_comm에 c a * s a와 c a * c a를 적어 바꾸고, add_assoc와 add_comm에 수를 적어 가며 가운데 두 항의 자리를 바꿉니다."
         "rw [hs], have h := hp a, rw [← h], rw [add_mul], rw [mul_add], rw [mul_add], rw [add_comm (c a * s a) (c a * c a)], rw [add_assoc (s a * s a) (s a * c a) (c a * c a + c a * s a)], rw [← add_assoc (s a * c a) (c a * c a) (c a * s a)], rw [add_comm (s a * c a) (c a * c a)], rw [add_assoc (c a * c a) (s a * c a) (c a * s a)], rw [← add_assoc (s a * s a) (c a * c a) (s a * c a + c a * s a)], rfl"
  unlocks: ["trig"]
  no_card
  theorem sq_sum (s c : R → R) (a : R) (hs : ∀ x y, s (x + y) = s x * c y + c x * s y) (hp : ∀ x, s x * s x + c x * c x = 1) : (s a + c a) * (s a + c a) = 1 + s (a + a) := by
    rw [hs]
    have h := hp a
    rw [← h]
    rw [add_mul]
    rw [mul_add]
    rw [mul_add]
    rw [add_comm (c a * s a) (c a * c a)]
    rw [add_assoc (s a * s a) (s a * c a) (c a * c a + c a * s a)]
    rw [← add_assoc (s a * c a) (c a * c a) (c a * s a)]
    rw [add_comm (s a * c a) (c a * c a)]
    rw [add_assoc (c a * c a) (s a * c a) (c a * s a)]
    rw [← add_assoc (s a * s a) (c a * c a) (s a * c a + c a * s a)]
    rfl

Stage "angle.c1" "도전: 합 곱하기 차" challenge par: 3 difficulty: 1
  teaches: "c (a + a) = (c a + s a) * (c a - s a)"
  hints: "배각의 코사인은 제곱의 차입니다. 제곱의 차는 합 곱하기 차로 묶입니다."
         "hc로 풀고, 목표의 오른쪽을 add_mul_sub로 펼칩니다."
         "rw [hc], rw [add_mul_sub], rfl"
  no_card
  theorem cos_double_factor (s c : R → R) (a : R) (hc : ∀ x y, c (x + y) = c x * c y - s x * s y) : c (a + a) = (c a + s a) * (c a - s a) := by
    rw [hc]
    rw [add_mul_sub]
    rfl

Stage "angle.c2" "도전: 합의 사인 곱하기 차의 사인" challenge par: 6 difficulty: 2
  teaches: "s (a + b) * s (a - b) = s a * s a * (c b * c b) - c a * c a * (s b * s b)"
  hints: "합의 공식과 차의 공식을 곱하면 합 곱하기 차의 꼴입니다. 제곱의 차로 펼치고 곱의 제곱을 제곱의 곱으로 나누세요."
         "hs와 hm으로 풉니다. add_mul_sub로 제곱의 차를 만들고 mul_mul_self를 두 번 씁니다."
         "rw [hs], rw [hm], rw [add_mul_sub], rw [mul_mul_self], rw [mul_mul_self], rfl"
  no_card
  theorem sin_prod (s c : R → R) (a b : R) (hs : ∀ x y, s (x + y) = s x * c y + c x * s y) (hm : ∀ x y, s (x - y) = s x * c y - c x * s y) : s (a + b) * s (a - b) = s a * s a * (c b * c b) - c a * c a * (s b * s b) := by
    rw [hs]
    rw [hm]
    rw [add_mul_sub]
    rw [mul_mul_self]
    rw [mul_mul_self]
    rfl

Stage "trig.1" "x에서 상수를 뺀 함수" theorem par: 20
  teaches: "v x = x - c인 함수의 미분계수는 어디서나 1이다. 정의로 보인다"
  hints: "새 월드입니다. 목표는 사인, 코사인, 지수함수의 미분입니다. 0에서의 미분계수 하나만 알면 덧셈정리가 모든 점의 미분계수를 알려 줍니다. 그러려면 점을 옮기는 함수 x - c가 필요합니다. 먼저 이 함수의 미분계수가 1임을 정의로 보이세요. 오차가 0이라서 범위는 1이면 됩니다."
         "der_def로 풀고 intro 둘, use 1, constructor, exact zero_lt_one, intro 둘. hv로 v x와 v a를 풉니다. sub_def에 수를 적어 빼기 둘을 더하기로 바꾸면 add_sub_add_right가 c를 지웁니다. one_mul, sub_self, abs_zero로 왼쪽이 0이 됩니다. le_of_lt, abs_nonneg, mul_nonneg로 오른쪽이 0 이상임을 보입니다."
         "rw [der_def], intro, intro, use 1, constructor, exact zero_lt_one, intro, intro, rw [hv], rw [hv], rw [sub_def x c], rw [sub_def a c], rw [add_sub_add_right], rw [one_mul], rw [sub_self], rw [abs_zero], apply le_of_lt at h, have h3 := abs_nonneg (x - a), have h4 := mul_nonneg h h3, exact h4"
  theorem der_sub_const (v : R → R) (a c : R) (hv : ∀ x, v x = x - c) : Der v a 1 := by
    rw [der_def]
    intro
    intro
    use 1
    constructor
    exact zero_lt_one
    intro
    intro
    rw [hv]
    rw [hv]
    rw [sub_def x c]
    rw [sub_def a c]
    rw [add_sub_add_right]
    rw [one_mul]
    rw [sub_self]
    rw [abs_zero]
    apply le_of_lt at h
    have h3 := abs_nonneg (x - a)
    have h4 := mul_nonneg h h3
    exact h4

Stage "trig.2" "연습: 옆으로 옮긴 함수" practice par: 6
  teaches: "g의 도함수가 u이면 f x = g (x - c)의 미분계수는 u (a - c)다"
  hints: "f는 g의 그래프를 옆으로 c만큼 옮긴 함수입니다. 기울기도 그대로 옮겨 갑니다. 방금 받은 카드와 연쇄 법칙을 쓰세요."
         "der_sub_const에 hv와 a를 넣습니다. hg에 점 v a를 넣습니다. 둘과 hf를 der_comp에 넣고, mul_one으로 1을 지운 뒤 hv로 v a를 풉니다."
         "have h := der_sub_const hv a, have h2 := hg (v a), have h3 := der_comp h h2 hf, rw [mul_one] at h3, rw [hv] at h3, exact h3"
  no_card
  theorem der_translate (f g u v : R → R) (a c : R) (hg : ∀ x, Der g x (u x)) (hv : ∀ x, v x = x - c) (hf : ∀ x, f x = g (v x)) : Der f a (u (a - c)) := by
    have h := der_sub_const hv a
    have h2 := hg (v a)
    have h3 := der_comp h h2 hf
    rw [mul_one] at h3
    rw [hv] at h3
    exact h3

Stage "trig.3" "0에서 a로 옮기기" theorem par: 7
  teaches: "f x = u (x - a)이고 u의 0에서의 미분계수가 m이면 f의 a에서의 미분계수는 m이다"
  hints: "u의 0에서의 미분계수를 알고, f는 u를 a만큼 옮긴 함수입니다. 그러면 f의 a에서의 미분계수가 같습니다. 연쇄 법칙에 넣으려면 hu의 0을 v a로 적어야 합니다. v a는 a - a, 곧 0입니다."
         "der_sub_const에 hv와 a를 넣습니다. have에 hv와 a를 넣어 v a = a - a를 얻고 sub_self로 v a = 0을 만듭니다. 그것을 거꾸로 써서 hu의 0을 v a로 바꿉니다. der_comp로 모으고 mul_one으로 다듬습니다."
         "have h := der_sub_const hv a, have h2 := hv a, rw [sub_self] at h2, rw [← h2] at hu, have h3 := der_comp h hu hf, rw [mul_one] at h3, exact h3"
  theorem der_shift (f u v : R → R) (a m : R) (hu : Der u 0 m) (hv : ∀ x, v x = x - a) (hf : ∀ x, f x = u (v x)) : Der f a m := by
    have h := der_sub_const hv a
    have h2 := hv a
    rw [sub_self] at h2
    rw [← h2] at hu
    have h3 := der_comp h hu hf
    rw [mul_one] at h3
    exact h3

Stage "trig.4" "지수함수의 미분" theorem par: 4
  teaches: "e x = e a * e (x - a)이고 0에서의 미분계수가 1이면 e의 a에서의 미분계수는 e a다"
  hints: "e는 지수함수를 닮은 함수입니다. 지수함수는 더한 것을 곱으로 바꿉니다. 그래서 e x는 e a 곱하기 e (x - a)입니다. 여기서는 w x = e (x - a)로 이름을 붙여 적었습니다. 0에서의 기울기가 1이라는 것 하나에서 모든 점의 기울기가 나옵니다."
         "der_shift에 hd, hv, hw를 넣으면 Der w a 1입니다. 그것과 he를 der_smul에 넣고 mul_one으로 다듬습니다."
         "have h := der_shift hd hv hw, have h2 := der_smul h he, rw [mul_one] at h2, exact h2"
  no_card
  theorem der_exp (e w v : R → R) (a : R) (hd : Der e 0 1) (hv : ∀ x, v x = x - a) (hw : ∀ x, w x = e (v x)) (he : ∀ x, e x = e a * w x) : Der e a (e a) := by
    have h := der_shift hd hv hw
    have h2 := der_smul h he
    rw [mul_one] at h2
    exact h2

Stage "trig.5" "연습: 빠르기가 k인 지수함수" practice par: 4
  teaches: "0에서의 미분계수가 k이면 a에서의 미분계수는 k * e a다"
  hints: "0에서의 기울기가 1이 아니라 k인 함수입니다. 2ˣ 같은 함수가 그렇습니다. 어느 점에서나 기울기는 그 점의 값의 k배입니다."
         "der_shift, der_smul까지는 앞 판과 같습니다. mul_comm으로 순서를 바꾸면 목표와 같습니다."
         "have h := der_shift hd hv hw, have h2 := der_smul h he, rw [mul_comm] at h2, exact h2"
  no_card
  theorem der_exp_rate (e w v : R → R) (a k : R) (hd : Der e 0 k) (hv : ∀ x, v x = x - a) (hw : ∀ x, w x = e (v x)) (he : ∀ x, e x = e a * w x) : Der e a (k * e a) := by
    have h := der_shift hd hv hw
    have h2 := der_smul h he
    rw [mul_comm] at h2
    exact h2

Stage "trig.6" "사인의 미분" theorem par: 8
  teaches: "덧셈정리와 0에서의 미분계수 둘에서 s의 a에서의 미분계수가 c a임을 보인다"
  hints: "사인의 덧셈정리는 s x = s a * c (x - a) + c a * s (x - a)라고 말합니다. 여기서는 조각마다 이름을 붙였습니다. p는 s a * c, q는 c a * s, u는 둘의 합이고 s x = u (x - a)입니다. 0에서 s의 기울기는 1, c의 기울기는 0입니다. u의 0에서의 미분계수를 구해 a로 옮기세요."
         "der_smul에 hc와 hp, hs와 hq를 넣어 p와 q의 미분계수를 얻습니다. der_add로 u의 미분계수를 얻고 der_shift에 hv, hf와 함께 넣습니다. mul_zero, zero_add, mul_one으로 다듬으면 c a입니다."
         "have h := der_smul hc hp, have h2 := der_smul hs hq, have h3 := der_add h h2 hu, have h4 := der_shift h3 hv hf, rw [mul_zero] at h4, rw [zero_add] at h4, rw [mul_one] at h4, exact h4"
  no_card
  theorem der_sin (s c p q u v : R → R) (a : R) (hs : Der s 0 1) (hc : Der c 0 0) (hp : ∀ x, p x = s a * c x) (hq : ∀ x, q x = c a * s x) (hu : ∀ x, u x = p x + q x) (hv : ∀ x, v x = x - a) (hf : ∀ x, s x = u (v x)) : Der s a (c a) := by
    have h := der_smul hc hp
    have h2 := der_smul hs hq
    have h3 := der_add h h2 hu
    have h4 := der_shift h3 hv hf
    rw [mul_zero] at h4
    rw [zero_add] at h4
    rw [mul_one] at h4
    exact h4

Stage "trig.7" "연습: 코사인의 미분" practice par: 9
  teaches: "같은 길로 c의 a에서의 미분계수가 -s a임을 보인다"
  hints: "코사인의 덧셈정리는 c x = c a * c (x - a) - s a * s (x - a)입니다. 이번에는 조각 둘을 뺍니다."
         "der_smul 두 번, der_sub, der_shift까지 앞 판과 같습니다. mul_zero, mul_one으로 다듬으면 0 - s a가 남습니다. sub_def와 zero_add로 -s a로 만듭니다."
         "have h := der_smul hc hp, have h2 := der_smul hs hq, have h3 := der_sub h h2 hu, have h4 := der_shift h3 hv hf, rw [mul_zero] at h4, rw [mul_one] at h4, rw [sub_def] at h4, rw [zero_add] at h4, exact h4"
  no_card
  theorem der_cos (s c p q u v : R → R) (a : R) (hs : Der s 0 1) (hc : Der c 0 0) (hp : ∀ x, p x = c a * c x) (hq : ∀ x, q x = s a * s x) (hu : ∀ x, u x = p x - q x) (hv : ∀ x, v x = x - a) (hf : ∀ x, c x = u (v x)) : Der c a (-s a) := by
    have h := der_smul hc hp
    have h2 := der_smul hs hq
    have h3 := der_sub h h2 hu
    have h4 := der_shift h3 hv hf
    rw [mul_zero] at h4
    rw [mul_one] at h4
    rw [sub_def] at h4
    rw [zero_add] at h4
    exact h4

Stage "trig.8" "보스: 기본 극한은 하나면 된다" boss par: 19
  teaches: "반각 공식과 s의 0에서의 미분계수에서 c의 0에서의 미분계수가 0임을 보인다"
  hints: "앞의 두 판은 0에서의 기울기를 둘 받았습니다. 사실 하나면 됩니다. 반각 공식은 c x = 1 - 2 s(x의 반)²이라고 말합니다. 조각마다 이름을 붙였습니다. i는 x 그대로, v는 그 반, p는 s (v x), q는 p의 제곱, r은 그 2배, u는 1이고 c x = u x - r x입니다. p의 0에서의 값이 s 0, 곧 0이라서 제곱의 기울기가 0이 됩니다."
         "der_id와 der_smul로 Der v 0 (half * 1)을 얻습니다. hv에 0을 넣고 hi, mul_zero로 v 0 = 0을 만든 뒤 거꾸로 써서 hs의 0을 v 0으로 바꿉니다. der_comp로 p의 미분계수를, der_fsq로 q의 미분계수를 얻습니다. 그 안의 p 0을 hp, 방금 얻은 가정, hz로 0으로 바꾸고 zero_mul, mul_zero로 0으로 만듭니다. der_smul, der_const, der_sub로 모으고 mul_zero, sub_self로 다듬습니다."
         "have h := der_id hi 0, have h2 := der_smul h hv, have h3 := hv 0, rw [hi] at h3, rw [mul_zero] at h3, rw [← h3] at hs, have h4 := der_comp h2 hs hp, have h5 := der_fsq h4 hq, rw [hp] at h5, rw [h3] at h5, rw [hz] at h5, rw [zero_mul] at h5, rw [mul_zero] at h5, have h6 := der_smul h5 hr, have h7 := der_const hu 0, have h8 := der_sub h7 h6 hc, rw [mul_zero] at h8, rw [sub_self] at h8, exact h8"
  no_card
  theorem der_cos_zero (s c i v p q r u : R → R) (hs : Der s 0 1) (hz : s 0 = 0) (hi : ∀ x, i x = x) (hv : ∀ x, v x = half * i x) (hp : ∀ x, p x = s (v x)) (hq : ∀ x, q x = p x * p x) (hr : ∀ x, r x = (1 + 1) * q x) (hu : ∀ x, u x = 1) (hc : ∀ x, c x = u x - r x) : Der c 0 0 := by
    have h := der_id hi 0
    have h2 := der_smul h hv
    have h3 := hv 0
    rw [hi] at h3
    rw [mul_zero] at h3
    rw [← h3] at hs
    have h4 := der_comp h2 hs hp
    have h5 := der_fsq h4 hq
    rw [hp] at h5
    rw [h3] at h5
    rw [hz] at h5
    rw [zero_mul] at h5
    rw [mul_zero] at h5
    have h6 := der_smul h5 hr
    have h7 := der_const hu 0
    have h8 := der_sub h7 h6 hc
    rw [mul_zero] at h8
    rw [sub_self] at h8
    exact h8

Stage "trig.c1" "도전: 더하기만 있는 짝" challenge par: 8 difficulty: 1
  teaches: "c x = c a * c (x - a) + s a * s (x - a)인 짝에서 c의 미분계수는 s a다"
  hints: "코사인과 닮았지만 덧셈정리의 부호가 더하기인 짝입니다. 쌍곡선함수가 그렇습니다. 이 짝에서는 c를 미분하면 부호 없이 s가 나옵니다."
         "사인의 미분과 같은 길입니다. der_smul 두 번, der_add, der_shift, 그리고 mul_zero, zero_add, mul_one입니다."
         "have h := der_smul hc hp, have h2 := der_smul hs hq, have h3 := der_add h h2 hu, have h4 := der_shift h3 hv hf, rw [mul_zero] at h4, rw [zero_add] at h4, rw [mul_one] at h4, exact h4"
  no_card
  theorem der_cosh (s c p q u v : R → R) (a : R) (hs : Der s 0 1) (hc : Der c 0 0) (hp : ∀ x, p x = c a * c x) (hq : ∀ x, q x = s a * s x) (hu : ∀ x, u x = p x + q x) (hv : ∀ x, v x = x - a) (hf : ∀ x, c x = u (v x)) : Der c a (s a) := by
    have h := der_smul hc hp
    have h2 := der_smul hs hq
    have h3 := der_add h h2 hu
    have h4 := der_shift h3 hv hf
    rw [mul_zero] at h4
    rw [zero_add] at h4
    rw [mul_one] at h4
    exact h4

Stage "trig.c2" "도전: 배각의 미분" challenge par: 8 difficulty: 2
  teaches: "s의 도함수가 c이면 w x = s (x + x)의 미분계수는 (1 + 1) * c (a + a)다"
  hints: "각을 두 배로 한 사인입니다. 안쪽 x + x의 미분계수는 1 + 1이니 연쇄 법칙으로 바깥의 미분계수에 그것을 곱합니다."
         "der_id에 hv와 a를 넣고, 그것을 두 번과 hd를 der_add에 넣으면 Der d a (1 + 1)입니다. hs에 점 d a를 넣고 der_comp로 모읍니다. hd, hv로 d a를 a + a로 풀고 mul_comm으로 순서를 바꿉니다."
         "have h := der_id hv a, have h2 := der_add h h hd, have h3 := hs (d a), have h4 := der_comp h2 h3 hw, rw [hd] at h4, rw [hv] at h4, rw [mul_comm] at h4, exact h4"
  no_card
  theorem der_sin_double (s c d w v : R → R) (a : R) (hs : ∀ x, Der s x (c x)) (hv : ∀ x, v x = x) (hd : ∀ x, d x = v x + v x) (hw : ∀ x, w x = s (d x)) : Der w a ((1 + 1) * c (a + a)) := by
    have h := der_id hv a
    have h2 := der_add h h hd
    have h3 := hs (d a)
    have h4 := der_comp h2 h3 hw
    rw [hd] at h4
    rw [hv] at h4
    rw [mul_comm] at h4
    exact h4

end Rng

namespace Garden

def World.angle : WorldData where
  id := "angle"
  name := "덧셈정리"
  requires := List.cons "link.8" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "s" <| List.cons "c" List.nil
  stages := List.cons Stage.«angle.1» <|
    List.cons Stage.«angle.2» <|
    List.cons Stage.«angle.3» <|
    List.cons Stage.«angle.4» <|
    List.cons Stage.«angle.5» <|
    List.cons Stage.«angle.6» <|
    List.cons Stage.«angle.7» <|
    List.cons Stage.«angle.8» <|
    List.cons Stage.«angle.9» <|
    List.cons Stage.«angle.c1» <|
    List.cons Stage.«angle.c2» List.nil

def World.trig : WorldData where
  id := "trig"
  name := "삼각함수의 미분"
  requires := List.cons "angle.9" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "v" <| List.cons "d" List.nil
  stages := List.cons Stage.«trig.1» <|
    List.cons Stage.«trig.2» <|
    List.cons Stage.«trig.3» <|
    List.cons Stage.«trig.4» <|
    List.cons Stage.«trig.5» <|
    List.cons Stage.«trig.6» <|
    List.cons Stage.«trig.7» <|
    List.cons Stage.«trig.8» <|
    List.cons Stage.«trig.c1» <|
    List.cons Stage.«trig.c2» List.nil

end Garden
