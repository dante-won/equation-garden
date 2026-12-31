module

prelude
public import Garden.World.Calculus
import Garden.StageCmd
import Garden.Tactic

/-!
# 미적분 나무: 연쇄 법칙(본줄기 7, 도전 2)과 사슬 잇기(본줄기 8, 도전 2)

"미분 계산" 보스(미분계수는 하나뿐)가 연다. 공리는 없다.

* 합성한 함수는 가정이 말한다(`hs : ∀ x, s x = g (f x)`).
* 연쇄 법칙 `der_comp` 가 "연쇄 법칙" 월드의 보스다. 오차를 두 조각으로 가르고(`chain_split`),
  바깥 함수의 조각은 "미분할 수 있으면 근처에서 기울기가 묶인다"(`der_bound`)로 가둔다.
* "사슬 잇기"는 연쇄 법칙을 쓰는 월드다: 속이 제곱이거나 일차식인 함수, 뒤집은 함수, 역함수의 미분계수,
  짝함수의 도함수.
-/

public section

namespace Rng


Stage "chain.1" "먼저 f, 다음에 g" theorem par: 4
  teaches: "합성한 함수의 값을 구한다. s x = g (f x)를 바깥부터 차례로 푼다"
  hints: "새 월드입니다. 목표는 합성한 함수의 미분, 연쇄 법칙입니다. 먼저 합성부터 손에 익힙니다. f는 제곱하는 함수, g는 c를 더하는 함수, s는 f 다음에 g를 한 함수입니다. s a가 a * a + c임을 보이세요."
         "rw에 hs를 쓰면 s a가 g (f a)로 풀립니다. hg로 바깥의 g를, hf로 안의 f를 풉니다. 양쪽이 같아지면 rfl로 끝냅니다."
         "rw [hs], rw [hg], rw [hf], rfl"
  no_card
  theorem comp_eval (f g s : R → R) (a c : R) (hf : ∀ x, f x = x * x) (hg : ∀ x, g x = x + c) (hs : ∀ x, s x = g (f x)) : s a = a * a + c := by
    rw [hs]
    rw [hg]
    rw [hf]
    rfl

Stage "chain.2" "연습: 순서를 바꾸면" practice par: 4
  teaches: "합성은 순서를 바꾸면 다른 함수가 된다. w x = f (g x)를 풀어 본다"
  hints: "같은 f와 g를 순서만 바꿔 합성했습니다. 이번에는 c를 먼저 더하고 제곱합니다. 앞 판의 a * a + c와 다른 식이 나옵니다. 합성은 순서가 중요합니다."
         "hw로 w a를 f (g a)로 풀고, 바깥의 f를 hf로, 안의 g를 hg로 풉니다. 마지막은 rfl입니다."
         "rw [hw], rw [hf], rw [hg], rfl"
  no_card
  theorem comp_eval_swap (f g w : R → R) (a c : R) (hf : ∀ x, f x = x * x) (hg : ∀ x, g x = x + c) (hw : ∀ x, w x = f (g x)) : w a = (a + c) * (a + c) := by
    rw [hw]
    rw [hf]
    rw [hg]
    rfl

Stage "chain.3" "연습: 오차를 둘로 나누기" practice par: 4
  teaches: "연쇄 법칙의 오차를 두 조각으로 나누는 등식을 보인다"
  hints: "연쇄 법칙의 증명에서 쓸 등식입니다. p는 g (f x), q는 g (f a), y는 f x, b는 f a, t는 x - a 자리입니다. 왼쪽의 앞 조각은 g의 오차이고 뒤 조각은 f의 오차에 n을 곱한 것입니다. 둘을 더하면 가운데의 n * (y - b)가 지워지고 합성한 함수의 오차가 남습니다."
         "mul_sub로 n * (y - b - m * t)를 나눕니다. 그러면 sub_add_sub가 가운데 것을 지웁니다. mul_assoc를 거꾸로 써서 n * (m * t)를 n * m * t로 묶고 rfl입니다."
         "rw [mul_sub n (y - b) (m * t)], rw [sub_add_sub], rw [← mul_assoc], rfl"
  theorem chain_split (p q y b n m t : R) : p - q - n * (y - b) + n * (y - b - m * t) = p - q - n * m * t := by
    rw [mul_sub n (y - b) (m * t)]
    rw [sub_add_sub]
    rw [← mul_assoc]
    rfl

Stage "chain.4" "연습: 나눠 받은 오차 되돌리기" practice par: 9
  teaches: "abs k + 1로 나눠 건넨 오차는 abs k + 1배 이하인 것을 곱하면 되돌아온다"
  hints: "g에는 e를 abs k + 1로 나눠 건넬 것입니다. 그러면 g의 오차는 e * (abs k + 1)⁻¹ * w 이하이고, w는 (abs k + 1) * t 이하입니다. 둘을 이으면 나눈 것과 곱한 것이 지워져 e * t 이하가 됩니다."
         "scale_pos로 0 < e * (abs k + 1)⁻¹을 얻고 le_of_lt로 0 ≤ 꼴로 바꿉니다. mul_le_mul_left로 hw의 양쪽에 그 수를 곱합니다. mul_assoc를 거꾸로 써서 묶고, abs_add_one_pos와 inv_mul_cancel_right로 나눈 것과 곱한 것을 지웁니다. le_trans로 hu와 잇습니다."
         "have h := scale_pos he k, apply le_of_lt at h, have h2 := mul_le_mul_left h hw, rw [← mul_assoc] at h2, have h3 := abs_add_one_pos k, have h4 := inv_mul_cancel_right h3 e, rw [h4] at h2, have h5 := le_trans hu h2, exact h5"
  theorem abs_le_of_scaled (u w e k t : R) (he : 0 < e) (hu : abs u ≤ e * (abs k + 1)⁻¹ * w) (hw : w ≤ (abs k + 1) * t) : abs u ≤ e * t := by
    have h := scale_pos he k
    apply le_of_lt at h
    have h2 := mul_le_mul_left h hw
    rw [← mul_assoc] at h2
    have h3 := abs_add_one_pos k
    have h4 := inv_mul_cancel_right h3 e
    rw [h4] at h2
    have h5 := le_trans hu h2
    exact h5

Stage "chain.5" "함숫값은 기울기만큼만 움직인다" theorem par: 18
  teaches: "미분계수가 m이면 a 가까이에서 abs (f x - f a) ≤ (abs m + 1) * abs (x - a)다"
  hints: "미분계수가 있으면 함숫값의 차이가 x의 차이의 몇 배를 넘지 못합니다. 정의에 e 대신 1을 건네면 오차가 abs (x - a) 이하이고, 거기에 m * (x - a)의 크기를 더하면 됩니다. 연쇄 법칙에서 f x - f a의 크기를 잴 때 씁니다."
         "hf의 정의를 풀고 zero_lt_one을 건넵니다. obtain, cases로 범위 c를 꺼내 use c, constructor, exact hc. intro 둘 뒤에 h를 대면 오차가 1 * abs (x - a) 이하입니다. one_mul로 1을 지우고 abs_le_add_of_sub, abs_mul을 댑니다. 목표를 add_mul, one_mul, add_comm으로 같은 꼴로 만듭니다."
         "rw [der_def] at hf, have h := zero_lt_one, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, apply h at h2, rw [one_mul] at h2, apply abs_le_add_of_sub at h2, rw [abs_mul] at h2, rw [add_mul], rw [one_mul], rw [add_comm], exact h2"
  theorem der_bound (f : R → R) (a m : R) (hf : Der f a m) : ∃ d, 0 < d ∧ ∀ x, abs (x - a) < d → abs (f x - f a) ≤ (abs m + 1) * abs (x - a) := by
    rw [der_def] at hf
    have h := zero_lt_one
    apply hf at h
    obtain h
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    apply h at h2
    rw [one_mul] at h2
    apply abs_le_add_of_sub at h2
    rw [abs_mul] at h2
    rw [add_mul]
    rw [one_mul]
    rw [add_comm]
    exact h2

Stage "chain.6" "연습: 기울기가 0일 때" practice par: 13
  teaches: "방금 받은 카드를 쓴다. 미분계수가 0이면 abs (f x - f a) ≤ abs (x - a)다"
  hints: "방금 받은 카드에 미분계수 0을 넣어 보세요. abs 0 + 1은 1이니 함숫값의 차이가 x의 차이를 넘지 못합니다."
         "have에 der_bound와 hf를 넣습니다. 생긴 가정에서 abs_zero, zero_add로 abs 0 + 1을 1로 만듭니다. obtain, cases로 꺼내 use c, constructor, exact hc, intro 둘. h를 대고 one_mul로 1을 지우면 목표와 같습니다."
         "have h := der_bound hf, rw [abs_zero] at h, rw [zero_add] at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, apply h at h2, rw [one_mul] at h2, exact h2"
  no_card
  theorem der_bound_zero (f : R → R) (a : R) (hf : Der f a 0) : ∃ d, 0 < d ∧ ∀ x, abs (x - a) < d → abs (f x - f a) ≤ abs (x - a) := by
    have h := der_bound hf
    rw [abs_zero] at h
    rw [zero_add] at h
    obtain h
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    apply h at h2
    rw [one_mul] at h2
    exact h2

Stage "chain.7" "보스: 연쇄 법칙" boss par: 44
  teaches: "f의 미분계수가 m이고 g의 f a에서의 미분계수가 n이면 g (f x)의 미분계수는 n * m이다"
  hints: "합성한 함수의 미분계수는 두 미분계수의 곱입니다. 오차를 둘로 나눕니다. g의 오차, 그리고 f의 오차에 n을 곱한 것입니다. 받은 e의 반을 abs m + 1로 나눠 g에, abs n + 1로 나눠 f에 건넵니다. g에 넣으려면 f x가 f a 가까이에 있어야 하니 f가 연속이라는 것도 씁니다. f x - f a의 크기는 앞에서 받은 카드가 abs m + 1배 이하로 잡아 줍니다. 범위 셋은 exists_lt_three로 한꺼번에 맞춥니다."
         "der_cont와 der_bound를 먼저 얻고 정의 셋을 풉니다. intro 둘. mul_half_pos로 e의 반을 만들고 scale_pos로 m과 n으로 나눈 양수를 만들어 hg와 hf에 건넵니다. g의 범위로 cont_near를 얻습니다. obtain과 cases로 범위 셋을 꺼내 exists_lt_three로 r을 얻고 use r. x를 받아 조건 셋을 가르고 가정들에 댑니다. abs_le_of_scaled로 g 쪽을, abs_smul_le로 f 쪽을 e의 반 이하로 만들고 abs_add_le_halves로 모읍니다. chain_split으로 합친 뒤 목표의 s를 hs로 풀면 같습니다."
         "have h := der_cont hf, have h2 := der_bound hf, rw [der_def], rw [der_def] at hf, rw [der_def] at hg, intro, intro, have h4 := mul_half_pos h3, have h5 := scale_pos h4 m, apply hg at h5, have h6 := scale_pos h4 n, apply hf at h6, obtain h5, cases hc, have h8 := cont_near h hc, obtain h2, obtain h6, obtain h8, cases hd, cases hp, cases hq, have h11 := exists_lt_three hd hp hq, obtain h11, cases hr, use r, constructor, exact hr, intro, intro, apply h11 at h12, cases h12, cases h13, apply h8 at h12, apply h9 at h13, apply h10 at h14, apply h7 at h14, have h15 := abs_le_of_scaled h4 h14 h12, have h16 := abs_nonneg (x - a), have h17 := abs_smul_le h4 h16 h13, have h18 := abs_add_le_halves h15 h17, rw [chain_split] at h18, rw [hs], rw [hs], exact h18"
  unlocks: ["link"]
  theorem der_comp (f g s : R → R) (a m n : R) (hf : Der f a m) (hg : Der g (f a) n) (hs : ∀ x, s x = g (f x)) : Der s a (n * m) := by
    have h := der_cont hf
    have h2 := der_bound hf
    rw [der_def]
    rw [der_def] at hf
    rw [der_def] at hg
    intro
    intro
    have h4 := mul_half_pos h3
    have h5 := scale_pos h4 m
    apply hg at h5
    have h6 := scale_pos h4 n
    apply hf at h6
    obtain h5
    cases hc
    have h8 := cont_near h hc
    obtain h2
    obtain h6
    obtain h8
    cases hd
    cases hp
    cases hq
    have h11 := exists_lt_three hd hp hq
    obtain h11
    cases hr
    use r
    constructor
    exact hr
    intro
    intro
    apply h11 at h12
    cases h12
    cases h13
    apply h8 at h12
    apply h9 at h13
    apply h10 at h14
    apply h7 at h14
    have h15 := abs_le_of_scaled h4 h14 h12
    have h16 := abs_nonneg (x - a)
    have h17 := abs_smul_le h4 h16 h13
    have h18 := abs_add_le_halves h15 h17
    rw [chain_split] at h18
    rw [hs]
    rw [hs]
    exact h18

Stage "chain.c1" "도전: 함수를 제곱하기" challenge par: 3 difficulty: 1
  teaches: "연쇄 법칙을 쓴다. f를 제곱한 함수의 미분계수는 (f a + f a) * m이다"
  hints: "s는 f의 값을 제곱한 함수입니다. 바깥 함수 g는 제곱이니 f a에서의 미분계수를 der_sq로 얻을 수 있습니다. 그것과 hf를 연쇄 법칙에 넣으세요."
         "have에 der_sq와 hg, 점 f a를 넣습니다. 점을 적을 때 f 칩을 누르고 a를 넣습니다. 그다음 der_comp에 hf, 방금 얻은 가정, hs를 넣습니다."
         "have h := der_sq hg (f a), have h2 := der_comp hf h hs, exact h2"
  no_card
  theorem der_comp_sq (f g s : R → R) (a m : R) (hf : Der f a m) (hg : ∀ x, g x = x * x) (hs : ∀ x, s x = g (f x)) : Der s a ((f a + f a) * m) := by
    have h := der_sq hg (f a)
    have h2 := der_comp hf h hs
    exact h2

Stage "chain.c2" "도전: 세 겹의 합성" challenge par: 3 difficulty: 1
  teaches: "연쇄 법칙을 두 번 쓴다. 세 함수를 합성하면 미분계수 셋을 곱한다"
  hints: "함수 셋을 차례로 합성했습니다. w는 f 다음에 g, s는 w 다음에 k입니다. 안쪽 둘부터 연쇄 법칙으로 묶고, 그 결과를 다시 연쇄 법칙에 넣으세요."
         "der_comp에 hf, hg, hw를 넣으면 Der w a (n * m)이 생깁니다. 그것과 hk, hs를 다시 der_comp에 넣으면 목표와 같습니다."
         "have h := der_comp hf hg hw, have h2 := der_comp h hk hs, exact h2"
  no_card
  theorem der_comp_three (f g k w s : R → R) (a m n p : R) (hf : Der f a m) (hg : Der g (f a) n) (hw : ∀ x, w x = g (f x)) (hk : Der k (w a) p) (hs : ∀ x, s x = k (w x)) : Der s a (p * (n * m)) := by
    have h := der_comp hf hg hw
    have h2 := der_comp h hk hs
    exact h2

Stage "link.1" "x²을 넣은 함수" theorem par: 5
  teaches: "도함수가 u인 g에 x * x를 넣은 함수의 미분계수는 u (a * a) * (a + a)다"
  hints: "연쇄 법칙을 받았습니다. 이제 씁니다. g의 도함수는 u입니다. s는 g에 x * x를 넣은 함수입니다. 안쪽의 미분계수와, 안쪽의 값 f a에서 잰 바깥의 미분계수를 구해 연쇄 법칙에 넣으세요."
         "der_sq에 hf와 a를 넣어 Der f a (a + a)를 얻습니다. have에 hg와 점 f a를 넣으면 Der g (f a) (u (f a))가 생깁니다. 둘과 hs를 der_comp에 넣고, 남은 f a를 hf로 풀면 목표와 같습니다."
         "have h := der_sq hf a, have h2 := hg (f a), have h3 := der_comp h h2 hs, rw [hf] at h3, exact h3"
  no_card
  theorem der_comp_inner_sq (f g u s : R → R) (a : R) (hf : ∀ x, f x = x * x) (hg : ∀ x, Der g x (u x)) (hs : ∀ x, s x = g (f x)) : Der s a (u (a * a) * (a + a)) := by
    have h := der_sq hf a
    have h2 := hg (f a)
    have h3 := der_comp h h2 hs
    rw [hf] at h3
    exact h3

Stage "link.2" "연습: 일차식을 넣은 함수" practice par: 5
  teaches: "g에 k * x + c를 넣은 함수의 미분계수는 u (k * a + c) * k다"
  hints: "안쪽이 일차식 k * x + c입니다. 안쪽의 미분계수는 어디서나 k이니, 합성한 함수의 미분계수는 바깥의 미분계수에 k를 곱한 것입니다."
         "der_linear에 hf와 a를 넣습니다. hg에 점 f a를 넣습니다. 둘과 hs를 der_comp에 넣고 hf로 f a를 풉니다."
         "have h := der_linear hf a, have h2 := hg (f a), have h3 := der_comp h h2 hs, rw [hf] at h3, exact h3"
  no_card
  theorem der_comp_linear (f g u s : R → R) (a k c : R) (hf : ∀ x, f x = k * x + c) (hg : ∀ x, Der g x (u x)) (hs : ∀ x, s x = g (f x)) : Der s a (u (k * a + c) * k) := by
    have h := der_linear hf a
    have h2 := hg (f a)
    have h3 := der_comp h h2 hs
    rw [hf] at h3
    exact h3

Stage "link.3" "-x를 넣은 함수" theorem par: 9
  teaches: "g에 -x를 넣은 함수의 미분계수는 -u (-a)다"
  hints: "s는 g를 좌우로 뒤집은 함수 g (-x)입니다. 안쪽 -x의 미분계수는 -1이니 뒤집으면 기울기의 부호가 바뀌고, 재는 곳도 -a로 옮겨 갑니다. v는 x 그대로인 함수, f는 그 부호를 바꾼 함수입니다."
         "der_id에 hv와 a를 넣고 der_neg로 Der f a (-1)을 얻습니다. hg에 점 f a를 넣습니다. der_comp로 모으면 미분계수가 u (f a) * -1입니다. mul_neg, mul_one으로 다듬고 hf, hv로 f a를 -a로 풉니다."
         "have h := der_id hv a, have h2 := der_neg h hf, have h3 := hg (f a), have h4 := der_comp h2 h3 hs, rw [mul_neg] at h4, rw [mul_one] at h4, rw [hf] at h4, rw [hv] at h4, exact h4"
  no_card
  theorem der_comp_neg (v f g u s : R → R) (a : R) (hv : ∀ x, v x = x) (hf : ∀ x, f x = -v x) (hg : ∀ x, Der g x (u x)) (hs : ∀ x, s x = g (f x)) : Der s a (-u (-a)) := by
    have h := der_id hv a
    have h2 := der_neg h hf
    have h3 := hg (f a)
    have h4 := der_comp h2 h3 hs
    rw [mul_neg] at h4
    rw [mul_one] at h4
    rw [hf] at h4
    rw [hv] at h4
    exact h4

Stage "link.4" "어디서나 같은 함수" theorem par: 16
  teaches: "모든 x에서 g x = f x이면 g의 미분계수는 f의 것과 같다"
  hints: "값이 어디서나 같은 두 함수는 미분계수도 같습니다. 당연해 보이지만 이름이 다른 함수로 미분을 옮기려면 카드가 있어야 합니다. 정의로 돌아가 받은 e를 그대로 f에 건네세요."
         "정의 둘을 풀고 intro 둘. h2에 hf를 대고 obtain, cases로 범위 c를 꺼내 use c, constructor, exact hc. intro 둘 뒤에 h2를 대면 f의 오차가 나옵니다. 목표의 g x와 g a를 h로 풀면 같습니다."
         "rw [der_def], rw [der_def] at hf, intro, intro, apply hf at h2, obtain h2, cases hc, use c, constructor, exact hc, intro, intro, apply h2 at h3, rw [h], rw [h], exact h3"
  theorem der_congr (f g : R → R) (a m : R) (hf : Der f a m) (h : ∀ x, g x = f x) : Der g a m := by
    rw [der_def]
    rw [der_def] at hf
    intro
    intro
    apply hf at h2
    obtain h2
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    apply h2 at h3
    rw [h]
    rw [h]
    exact h3

Stage "link.5" "연습: 이름만 다른 함수" practice par: 3
  teaches: "방금 받은 카드를 쓴다. f와 같은 함수 g로 미분을 옮긴다"
  hints: "g는 x * x인 f와 어디서나 같습니다. f의 미분계수를 구한 뒤 방금 받은 카드로 g에 옮기세요."
         "der_sq에 hf와 a를 넣습니다. 그 가정과 hg를 der_congr에 넣으면 목표와 같습니다."
         "have h := der_sq hf a, have h2 := der_congr h hg, exact h2"
  no_card
  theorem der_congr_sq (f g : R → R) (a : R) (hf : ∀ x, f x = x * x) (hg : ∀ x, g x = f x) : Der g a (a + a) := by
    have h := der_sq hf a
    have h2 := der_congr h hg
    exact h2

Stage "link.6" "되돌리는 함수의 기울기" theorem par: 4
  teaches: "g (f x) = x이면 두 미분계수의 곱은 1이다. 역함수의 기울기는 역수다"
  hints: "g가 f를 되돌립니다. f 다음에 g를 하면 x 그대로입니다. 합성한 함수 s의 미분계수는 연쇄 법칙으로는 n * m이고, x 그대로인 함수로 보면 1입니다. 미분계수는 하나뿐이니 둘은 같습니다."
         "der_comp에 hf, hg, hs를 넣습니다. der_id에 h1과 a를 넣습니다. 둘을 der_unique에 넣으면 n * m = 1입니다."
         "have h2 := der_comp hf hg hs, have h3 := der_id h1 a, have h4 := der_unique h2 h3, exact h4"
  no_card
  theorem der_inverse (f g s : R → R) (a m n : R) (hf : Der f a m) (hg : Der g (f a) n) (hs : ∀ x, s x = g (f x)) (h1 : ∀ x, s x = x) : n * m = 1 := by
    have h2 := der_comp hf hg hs
    have h3 := der_id h1 a
    have h4 := der_unique h2 h3
    exact h4

Stage "link.7" "연습: 제곱을 되돌리는 함수" practice par: 5
  teaches: "제곱을 되돌리는 함수의 미분계수 n은 n * (a + a) = 1을 만족한다"
  hints: "g는 제곱을 되돌리는 함수, 곧 제곱근입니다. 제곱의 미분계수가 a + a이니 g의 미분계수는 그 역수여야 합니다. 앞 판과 같은 길입니다."
         "der_sq에 hf와 a를 넣습니다. 그것과 hg, hs를 der_comp에 넣습니다. der_id에 h1과 a를 넣고 둘을 der_unique에 넣습니다."
         "have h2 := der_sq hf a, have h3 := der_comp h2 hg hs, have h4 := der_id h1 a, have h5 := der_unique h3 h4, exact h5"
  no_card
  theorem der_inverse_sq (f g s : R → R) (a n : R) (hf : ∀ x, f x = x * x) (hg : Der g (f a) n) (hs : ∀ x, s x = g (f x)) (h1 : ∀ x, s x = x) : n * (a + a) = 1 := by
    have h2 := der_sq hf a
    have h3 := der_comp h2 hg hs
    have h4 := der_id h1 a
    have h5 := der_unique h3 h4
    exact h5

Stage "link.8" "보스: 좌우가 같은 함수" boss par: 11
  teaches: "g (-x) = g x인 함수의 -a에서의 미분계수는 a에서의 것과 부호가 반대다"
  hints: "좌우로 뒤집어도 같은 함수를 짝함수라고 합니다. x * x가 그렇습니다. 그런 함수는 a에서의 기울기와 -a에서의 기울기가 부호만 다릅니다. s는 g (-x)이고 he가 g와 s가 같다고 말합니다. s를 -a에서 미분하고 그 결과를 g로 옮기세요. 연쇄 법칙에 넣으려면 hg의 a를 f (-a)로 적어야 합니다."
         "der_id에 hv와 점 -a를 넣고 der_neg로 Der f (-a) (-1)을 얻습니다. have에 hf와 -a를 넣어 f (-a) = -v (-a)를 얻고 hv, neg_neg로 f (-a) = a로 만듭니다. 그것을 거꾸로 써서 hg의 a를 f (-a)로 바꿉니다. der_comp로 모으고 der_congr로 g에 옮긴 뒤 mul_neg, mul_one으로 다듬습니다."
         "have h := der_id hv (-a), have h2 := der_neg h hf, have h3 := hf (-a), rw [hv] at h3, rw [neg_neg] at h3, rw [← h3] at hg, have h4 := der_comp h2 hg hs, have h5 := der_congr h4 he, rw [mul_neg] at h5, rw [mul_one] at h5, exact h5"
  unlocks: ["angle"]
  no_card
  theorem der_even (v f g s : R → R) (a m : R) (hg : Der g a m) (hv : ∀ x, v x = x) (hf : ∀ x, f x = -v x) (hs : ∀ x, s x = g (f x)) (he : ∀ x, g x = s x) : Der g (-a) (-m) := by
    have h := der_id hv (-a)
    have h2 := der_neg h hf
    have h3 := hf (-a)
    rw [hv] at h3
    rw [neg_neg] at h3
    rw [← h3] at hg
    have h4 := der_comp h2 hg hs
    have h5 := der_congr h4 he
    rw [mul_neg] at h5
    rw [mul_one] at h5
    exact h5

Stage "link.c1" "도전: 뒤집으면 부호가 바뀌는 함수" challenge par: 12 difficulty: 2
  teaches: "g (-x) = -g x인 함수의 -a에서의 미분계수는 a에서의 것과 같다"
  hints: "뒤집으면 부호가 바뀌는 함수를 홀함수라고 합니다. x 그대로인 함수가 그렇습니다. 그런 함수의 기울기는 a와 -a에서 같습니다. 보스와 같은 길로 가되, 마지막에 g로 옮길 때 부호를 바꾼 함수의 미분 카드를 씁니다."
         "보스처럼 Der f (-a) (-1)을 얻고 hg의 a를 f (-a)로 바꿔 der_comp로 모읍니다. 그 가정과 ho를 der_neg에 넣으면 g의 미분계수가 -(m * -1)입니다. mul_neg, mul_one, neg_neg로 m으로 만듭니다."
         "have h := der_id hv (-a), have h2 := der_neg h hf, have h3 := hf (-a), rw [hv] at h3, rw [neg_neg] at h3, rw [← h3] at hg, have h4 := der_comp h2 hg hs, have h5 := der_neg h4 ho, rw [mul_neg] at h5, rw [mul_one] at h5, rw [neg_neg] at h5, exact h5"
  no_card
  theorem der_odd (v f g s : R → R) (a m : R) (hg : Der g a m) (hv : ∀ x, v x = x) (hf : ∀ x, f x = -v x) (hs : ∀ x, s x = g (f x)) (ho : ∀ x, g x = -s x) : Der g (-a) m := by
    have h := der_id hv (-a)
    have h2 := der_neg h hf
    have h3 := hf (-a)
    rw [hv] at h3
    rw [neg_neg] at h3
    rw [← h3] at hg
    have h4 := der_comp h2 hg hs
    have h5 := der_neg h4 ho
    rw [mul_neg] at h5
    rw [mul_one] at h5
    rw [neg_neg] at h5
    exact h5

Stage "link.c2" "도전: 줄어드는 지수함수" challenge par: 8 difficulty: 2
  teaches: "e가 미분해도 그대로인 함수이면 q x = e (-x)의 도함수는 -q다"
  hints: "e는 미분해도 그대로인 함수입니다. q는 e에 -x를 넣은 함수입니다. 연쇄 법칙으로 미분하면 e (f a) * -1이 나옵니다. 이것을 다듬고 e (f a)를 다시 q a로 묶으면 q의 도함수가 -q입니다."
         "der_id와 der_neg로 Der f a (-1)을 얻습니다. he에 점 f a를 넣고 der_comp로 모읍니다. mul_neg, mul_one으로 다듬은 뒤 hq를 거꾸로 써서 e (f a)를 q a로 묶습니다."
         "have h := der_id hv a, have h2 := der_neg h hf, have h3 := he (f a), have h4 := der_comp h2 h3 hq, rw [mul_neg] at h4, rw [mul_one] at h4, rw [← hq] at h4, exact h4"
  no_card
  theorem der_e_neg (v f e q : R → R) (a : R) (he : ∀ x, Der e x (e x)) (hv : ∀ x, v x = x) (hf : ∀ x, f x = -v x) (hq : ∀ x, q x = e (f x)) : Der q a (-q a) := by
    have h := der_id hv a
    have h2 := der_neg h hf
    have h3 := he (f a)
    have h4 := der_comp h2 h3 hq
    rw [mul_neg] at h4
    rw [mul_one] at h4
    rw [← hq] at h4
    exact h4

end Rng

namespace Garden

def World.chain : WorldData where
  id := "chain"
  name := "연쇄 법칙"
  requires := List.cons "deriv.20" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" List.nil
  stages := List.cons Stage.«chain.1» <|
    List.cons Stage.«chain.2» <|
    List.cons Stage.«chain.3» <|
    List.cons Stage.«chain.4» <|
    List.cons Stage.«chain.5» <|
    List.cons Stage.«chain.6» <|
    List.cons Stage.«chain.7» <|
    List.cons Stage.«chain.c1» <|
    List.cons Stage.«chain.c2» List.nil

def World.link : WorldData where
  id := "link"
  name := "사슬 잇기"
  requires := List.cons "chain.7" List.nil
  tree := "calculus"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" List.nil
  stages := List.cons Stage.«link.1» <|
    List.cons Stage.«link.2» <|
    List.cons Stage.«link.3» <|
    List.cons Stage.«link.4» <|
    List.cons Stage.«link.5» <|
    List.cons Stage.«link.6» <|
    List.cons Stage.«link.7» <|
    List.cons Stage.«link.8» <|
    List.cons Stage.«link.c1» <|
    List.cons Stage.«link.c2» List.nil

end Garden
