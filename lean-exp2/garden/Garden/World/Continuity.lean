module

prelude
public import Garden.World.Limit
import Garden.StageCmd
import Garden.Tactic

/-!
# 실수 나무의 셋째 묶음: 곱의 극한(본줄기 12, 도전 2), 연속(본줄기 14, 도전 3)

극한의 법칙 월드의 보스가 "곱의 극한"을 열고, 그 보스가 "연속"을 연다. 새 규칙 카드는 없다.

곱의 극한은 `f x * g x - L * M` 을 `(f x - L) * g x + L * (g x - M)` 으로 나눠 푼다.
`g` 의 크기는 `lim_bound` 가 `abs M + 1` 로 가두고, `e` 의 반을 `abs M + 1` 과 `abs L + 1` 로 나눠 건넨다.
어떤 수든 절댓값에 1을 더하면 양수이므로 `L` 이나 `M` 이 0이어도 나눌 수 있다.

연속은 정의 하나다. `Cont f a` 는 `Lim f a (f a)` 의 줄임말이고 정의 카드 `cont_def` 가 그것을 푼다.
합성한 함수도 이름으로 적는다: `s` 가 `g ∘ f` 라는 것은 가정 `hs : ∀ x, s x = g (f x)` 가 말한다.
-/

public section

namespace Rng

/-- `f` is continuous at `a`. Not reducible: the board shows `Cont f a` until the card `cont_def` opens it. -/
@[expose] def Cont (f : R → R) (a : R) : Prop := Lim f a (f a)

/-! ## Definition card -/

theorem cont_def (f : R → R) (a : R) : Cont f a ↔ Lim f a (f a) := Iff.rfl

attribute [irreducible] Cont

Stage "limmul.1" "절댓값에 1을 더하면 양수" theorem par: 4
  teaches: "0 < abs a + 1. 어떤 수든 절댓값에 1을 더하면 양수다. 나눌 수 있는 수를 만드는 요령"
  hints: "새 월드입니다. 목표는 곱의 극한입니다. f의 극한이 L이고 g의 극한이 M이면 f * g의 극한은 L * M입니다. 가는 길에 e를 어떤 수로 나눠서 건네야 하는데, 나누려면 그 수가 양수여야 합니다. abs a는 0일 수도 있지만 abs a + 1은 언제나 양수입니다. 먼저 그것을 보이세요."
         "abs_nonneg에 a를 넣어 0 ≤ abs a를 꺼내고, lt_add_one에 abs a를 넣어 abs a < abs a + 1을 꺼냅니다. 둘을 lt_of_le_of_lt로 이으면 목표입니다."
         "have h := abs_nonneg a, have h2 := lt_add_one (abs a), have h3 := lt_of_le_of_lt h h2, exact h3"
  theorem abs_add_one_pos (a : R) : 0 < abs a + 1 := by
    have h := abs_nonneg a
    have h2 := lt_add_one (abs a)
    have h3 := lt_of_le_of_lt h h2
    exact h3

Stage "limmul.2" "곱끼리의 차" theorem par: 4
  teaches: "a * b - c * d = (a - c) * b + c * (b - d). 곱끼리의 차를 한쪽씩 바꾼 차 둘로 나눈다"
  hints: "f x * g x와 L * M의 차를 다루려면, 한 번에 한쪽씩만 바꿔야 합니다. 먼저 a를 c로 바꾸고, 그다음 b를 d로 바꿉니다. 오른쪽을 펼쳐서 가운데의 c * b가 사라지는 것을 보이세요."
         "sub_mul로 (a - c) * b를 펼치고 mul_sub로 c * (b - d)를 펼칩니다. 오른쪽이 a * b - c * b + (c * b - c * d)가 되고, sub_add_sub가 가운데를 지워 a * b - c * d로 만듭니다."
         "rw [sub_mul], rw [mul_sub], rw [sub_add_sub], rfl"
  theorem mul_sub_mul (a b c d : R) : a * b - c * d = (a - c) * b + c * (b - d) := by
    rw [sub_mul]
    rw [mul_sub]
    rw [sub_add_sub]
    rfl

Stage "limmul.3" "곱의 절댓값 가두기" theorem par: 5
  teaches: "abs a < c이고 abs b < d이면 abs (a * b) < c * d. 크기를 가둔 둘을 곱한다"
  hints: "두 수의 크기가 각각 c, d보다 작으면 곱의 크기는 c * d보다 작습니다. 곱의 절댓값은 절댓값의 곱이고, 절댓값은 0 이상이니 극한의 법칙에서 얻은 카드 mul_lt_mul_of_nonneg를 쓸 수 있습니다."
         "abs_mul로 목표를 abs a * abs b < c * d로 바꿉니다. abs_nonneg에 a와 b를 넣어 0 이상임을 둘 꺼내고, mul_lt_mul_of_nonneg에 넷을 차례로 넣으면 목표입니다."
         "rw [abs_mul], have h3 := abs_nonneg a, have h4 := abs_nonneg b, have h5 := mul_lt_mul_of_nonneg h3 h1 h4 h2, exact h5"
  theorem abs_mul_lt (a b c d : R) (h1 : abs a < c) (h2 : abs b < d) : abs (a * b) < c * d := by
    rw [abs_mul]
    have h3 := abs_nonneg a
    have h4 := abs_nonneg b
    have h5 := mul_lt_mul_of_nonneg h3 h1 h4 h2
    exact h5

Stage "limmul.4" "0으로 가는 둘의 곱" theorem par: 32
  teaches: "f와 g의 극한이 모두 0이면 f * g의 극한도 0이다. f에는 e를, g에는 1을 건넨다"
  hints: "둘 다 0으로 가면 곱도 0으로 갑니다. e를 반으로 나눌 필요가 없습니다. f에는 e를 그대로 건네고 g에는 1을 건네면, 곱의 크기는 e * 1보다 작습니다. d가 둘 나오니 exists_lt_both로 맞춥니다."
         "정의 셋을 풀고 intro를 두 번 합니다. hf를 h에 대고, zero_lt_one을 꺼내 hg를 댑니다. obtain 둘, cases 둘, exists_lt_both, obtain, cases, use p, constructor, exact hp, intro 셋. h3을 h5에 대고 cases로 가른 뒤 h와 h2에 가정을 넣어 거리 둘을 얻습니다. sub_zero_right로 둘 다 줄이고 abs_mul_lt에 넣으면 abs (f x * g x) < e * 1입니다. mul_one으로 줄이고, 목표도 sub_zero_right와 hs로 바꾸면 같습니다."
         "rw [lim_def], rw [lim_def] at hf, rw [lim_def] at hg, intro, intro, apply hf at h, have h2 := zero_lt_one, apply hg at h2, obtain h, obtain h2, cases hc, cases hd, have h3 := exists_lt_both hc hd, obtain h3, cases hp, use p, constructor, exact hp, intro, intro, intro, apply h3 at h5, cases h5, have h7 := h h4 h5, have h8 := h2 h4 h6, rw [sub_zero_right] at h7, rw [sub_zero_right] at h8, have h9 := abs_mul_lt h7 h8, rw [mul_one] at h9, rw [sub_zero_right], rw [hs], exact h9"
  theorem lim_zero_mul_zero (f g s : R → R) (a : R) (hf : Lim f a 0) (hg : Lim g a 0) (hs : ∀ x, s x = f x * g x) : Lim s a 0 := by
    rw [lim_def]
    rw [lim_def] at hf
    rw [lim_def] at hg
    intro
    intro
    apply hf at h
    have h2 := zero_lt_one
    apply hg at h2
    obtain h
    obtain h2
    cases hc
    cases hd
    have h3 := exists_lt_both hc hd
    obtain h3
    cases hp
    use p
    constructor
    exact hp
    intro
    intro
    intro
    apply h3 at h5
    cases h5
    have h7 := h h4 h5
    have h8 := h2 h4 h6
    rw [sub_zero_right] at h7
    rw [sub_zero_right] at h8
    have h9 := abs_mul_lt h7 h8
    rw [mul_one] at h9
    rw [sub_zero_right]
    rw [hs]
    exact h9

Stage "limmul.5" "연습: 나눴다가 곱하기" practice par: 6
  teaches: "0 < b이면 a * b⁻¹ * b = a. b로 나눈 것에 b를 곱하면 원래대로다"
  hints: "e를 양수 b로 나눠서 건넨 뒤에는 b를 다시 곱해 e로 돌아와야 합니다. 그때 쓸 카드입니다. b⁻¹과 b를 붙여 1로 만드세요."
         "mul_assoc로 a * (b⁻¹ * b)로 묶고 mul_comm으로 b * b⁻¹로 바꿉니다. mul_inv_of_pos에 h를 넣어 b * b⁻¹ = 1을 얻고 그것으로 바꾼 뒤 mul_one으로 줄입니다."
         "rw [mul_assoc], rw [mul_comm b⁻¹ b], have h2 := mul_inv_of_pos h, rw [h2], rw [mul_one], rfl"
  theorem inv_mul_cancel_right (a b : R) (h : 0 < b) : a * b⁻¹ * b = a := by
    rw [mul_assoc]
    rw [mul_comm b⁻¹ b]
    have h2 := mul_inv_of_pos h
    rw [h2]
    rw [mul_one]
    rfl

Stage "limmul.6" "셋보다 작은 양수" theorem par: 17
  teaches: "양수 셋이 있으면 셋 모두보다 크지 않은 양수가 있다. exists_lt_both를 두 번 쓴다"
  hints: "곱의 극한에서는 d가 셋 나옵니다. 셋 모두의 안쪽에 있으려면 셋보다 크지 않은 양수가 필요합니다. 둘에 대한 카드 exists_lt_both를 두 번 쓰면 됩니다. 먼저 b와 c를 묶고, 나온 수를 a와 묶으세요."
         "exists_lt_both에 hb와 hc를 넣고 obtain, cases로 d를 얻습니다. 다시 exists_lt_both에 ha와 hd를 넣고 obtain, cases로 e를 얻습니다. use e, constructor, exact he, intro 둘. h2를 h3에 대고 cases로 가르면 y < a와 y < d입니다. constructor로 나눠 앞쪽은 h3으로 닫고, 뒤쪽은 h를 h4에 대면 나옵니다."
         "have h := exists_lt_both hb hc, obtain h, cases hd, have h2 := exists_lt_both ha hd, obtain h2, cases he, use e, constructor, exact he, intro, intro, apply h2 at h3, cases h3, constructor, exact h3, apply h at h4, exact h4"
  theorem exists_lt_three (a b c : R) (ha : 0 < a) (hb : 0 < b) (hc : 0 < c) : ∃ e, 0 < e ∧ ∀ y, y < e → y < a ∧ y < b ∧ y < c := by
    have h := exists_lt_both hb hc
    obtain h
    cases hd
    have h2 := exists_lt_both ha hd
    obtain h2
    cases he
    use e
    constructor
    exact he
    intro
    intro
    apply h2 at h3
    cases h3
    constructor
    exact h3
    apply h at h4
    exact h4

Stage "limmul.7" "극한을 0으로 옮기기" theorem par: 17
  teaches: "f의 극한이 L이면 f - L의 극한은 0이다. 같은 d를 그대로 내놓는다"
  hints: "f x가 L에 가까워진다는 것은 f x - L이 0에 가까워진다는 것과 같은 말입니다. g가 f x - L을 내놓는 함수이면 g의 극한은 0입니다. 받은 e를 그대로 건네고 받은 d를 그대로 내놓으세요."
         "정의를 풀고 intro 둘, hf를 h에 대고 obtain, cases, use c, constructor, exact hc, intro 셋. sub_zero_right와 hg로 목표를 abs (f x - L) < e로 바꾸고, h에 h2와 h3을 넣으면 그것입니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, intro, rw [sub_zero_right], rw [hg], have h4 := h h2 h3, exact h4"
  theorem lim_sub_const (f g : R → R) (a L : R) (hf : Lim f a L) (hg : ∀ x, g x = f x - L) : Lim g a 0 := by
    rw [lim_def]
    rw [lim_def] at hf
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
    intro
    rw [sub_zero_right]
    rw [hg]
    have h4 := h h2 h3
    exact h4

Stage "limmul.8" "연습: 더해서 커졌으면 양수" practice par: 4
  teaches: "a < a + b이면 0 < b"
  hints: "a에 b를 더했더니 커졌다면 b는 양수입니다. 다음 판에서 쓸 카드입니다. 크기 비교 월드의 sub_pos로 차가 양수라는 것부터 꺼내세요."
         "sub_pos에 h를 넣으면 0 < a + b - a입니다. add_comm으로 b + a - a로 바꾸고 add_sub_cancel로 줄이면 0 < b입니다."
         "have h2 := sub_pos h, rw [add_comm] at h2, rw [add_sub_cancel] at h2, exact h2"
  theorem pos_of_lt_add (a b : R) (h : a < a + b) : 0 < b := by
    have h2 := sub_pos h
    rw [add_comm] at h2
    rw [add_sub_cancel] at h2
    exact h2

Stage "limmul.9" "극한이 양수이면 근처에서도 양수" theorem par: 18
  teaches: "f의 극한 L이 양수이면 a 근처에서 f x도 양수다. e로 L 자신을 건넨다"
  hints: "극한이 양수이면 a 근처의 함숫값도 양수입니다. 이번에는 e를 내가 고릅니다. L 자신을 건네세요. f x가 L에서 L 안쪽이면 0 아래로 내려갈 수 없습니다."
         "hf를 풀고 have에 hf와 hL을 넣은 뒤 obtain, cases, use c, constructor, exact hc, intro 셋. h에 가정 둘을 넣으면 abs (f x - L) < L입니다. neg_le_abs에 f x - L을 넣고 lt_of_le_of_lt로 이으면 -(f x - L) < L이고, neg_sub로 L - f x < L이 됩니다. add_lt_add_right로 f x를 더하고 sub_add_cancel로 줄이면 L < L + f x입니다. pos_of_lt_add를 대면 목표입니다."
         "rw [lim_def] at hf, have h := hf hL, obtain h, cases hc, use c, constructor, exact hc, intro, intro, intro, have h4 := h h2 h3, have h5 := neg_le_abs (f x - L), have h6 := lt_of_le_of_lt h5 h4, rw [neg_sub] at h6, have h7 := add_lt_add_right h6 (f x), rw [sub_add_cancel] at h7, apply pos_of_lt_add at h7, exact h7"
  theorem lim_pos (f : R → R) (a L : R) (hf : Lim f a L) (hL : 0 < L) : ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → 0 < f x := by
    rw [lim_def] at hf
    have h := hf hL
    obtain h
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    intro
    have h4 := h h2 h3
    have h5 := neg_le_abs (f x - L)
    have h6 := lt_of_le_of_lt h5 h4
    rw [neg_sub] at h6
    have h7 := add_lt_add_right h6 (f x)
    rw [sub_add_cancel] at h7
    apply pos_of_lt_add at h7
    exact h7

Stage "limmul.10" "어떤 수를 곱해도" theorem par: 25
  teaches: "f의 극한이 L이면 k * f의 극한은 k * L이다. k가 양수가 아니어도 된다. e를 abs k + 1로 나눠 건넨다"
  hints: "극한 월드의 보스는 양수 k만 다뤘습니다. 이제 k가 어떤 수여도 됩니다. k로 나눌 수는 없지만 abs k + 1로는 나눌 수 있습니다. e를 abs k + 1로 나눠 f에 건네세요. abs k는 abs k + 1보다 작으니 곱은 e보다 작아집니다."
         "정의를 풀고 intro 둘. abs_add_one_pos에 k를 넣고, inv_pos와 mul_pos로 0 < e * (abs k + 1)⁻¹을 만들어 hf를 댑니다. obtain, cases, use c, constructor, exact hc, intro 셋. h4에 가정 둘을 넣어 거리를 얻고, lt_add_one에 abs k를 넣은 것과 함께 abs_mul_lt에 넣습니다. mul_comm으로 순서를 바꾸고 inv_mul_cancel_right에 h2와 e를 넣어 얻은 등식으로 오른쪽을 e로 줄입니다. 목표는 hg와 mul_sub를 거꾸로 써서 같은 모양으로 만듭니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, have h2 := abs_add_one_pos k, have h3 := inv_pos h2, have h4 := mul_pos h h3, apply hf at h4, obtain h4, cases hc, use c, constructor, exact hc, intro, intro, intro, have h7 := h4 h5 h6, have h8 := lt_add_one (abs k), have h9 := abs_mul_lt h8 h7, rw [mul_comm (abs k + 1) (e * (abs k + 1)⁻¹)] at h9, have h10 := inv_mul_cancel_right h2 e, rw [h10] at h9, rw [hg], rw [← mul_sub], exact h9"
  theorem lim_mul_const (f g : R → R) (a k L : R) (hf : Lim f a L) (hg : ∀ x, g x = k * f x) : Lim g a (k * L) := by
    rw [lim_def]
    rw [lim_def] at hf
    intro
    intro
    have h2 := abs_add_one_pos k
    have h3 := inv_pos h2
    have h4 := mul_pos h h3
    apply hf at h4
    obtain h4
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    intro
    have h7 := h4 h5 h6
    have h8 := lt_add_one (abs k)
    have h9 := abs_mul_lt h8 h7
    rw [mul_comm (abs k + 1) (e * (abs k + 1)⁻¹)] at h9
    have h10 := inv_mul_cancel_right h2 e
    rw [h10] at h9
    rw [hg]
    rw [← mul_sub]
    exact h9

Stage "limmul.11" "곱의 차 가두기" theorem par: 7
  teaches: "x가 L 근처, y가 M 근처이고 y의 크기가 B보다 작으면 x * y는 L * M 근처다. 보스에서 쓸 부등식을 미리 만든다"
  hints: "보스에서 쓸 부등식입니다. x * y - L * M을 (x - L) * y + L * (y - M)으로 나눕니다. 앞쪽은 p * B보다 작고, 뒤쪽은 abs L이 abs L + 1보다 작으니 (abs L + 1) * q보다 작습니다. 이 월드에서 얻은 카드 둘이면 됩니다."
         "mul_sub_mul로 목표를 나눕니다. abs_mul_lt에 h1과 h2를 넣고, lt_add_one에 abs L을 넣은 것과 h3을 다시 abs_mul_lt에 넣습니다. 뒤의 것은 mul_comm으로 q * (abs L + 1)로 바꿉니다. 둘을 abs_add_lt에 넣으면 목표입니다."
         "rw [mul_sub_mul], have h4 := abs_mul_lt h1 h2, have h5 := lt_add_one (abs L), have h6 := abs_mul_lt h5 h3, rw [mul_comm (abs L + 1) q] at h6, have h7 := abs_add_lt h4 h6, exact h7"
  theorem abs_mul_sub_lt (x y L M p q B : R) (h1 : abs (x - L) < p) (h2 : abs y < B) (h3 : abs (y - M) < q) : abs (x * y - L * M) < p * B + q * (abs L + 1) := by
    rw [mul_sub_mul]
    have h4 := abs_mul_lt h1 h2
    have h5 := lt_add_one (abs L)
    have h6 := abs_mul_lt h5 h3
    rw [mul_comm (abs L + 1) q] at h6
    have h7 := abs_add_lt h4 h6
    exact h7

Stage "limmul.12" "보스: 곱의 극한" boss par: 44
  teaches: "f의 극한이 L이고 g의 극한이 M이면 f * g의 극한은 L * M이다. d를 셋 구해 exists_lt_three로 맞춘다"
  hints: "이 월드의 목표입니다. 필요한 것은 셋입니다. g의 크기가 abs M + 1보다 작다는 것(lim_bound), f x가 L에서 e의 반을 abs M + 1로 나눈 것 안쪽, g x가 M에서 e의 반을 abs L + 1로 나눈 것 안쪽. 그러면 앞 판의 카드가 차를 e의 반 둘의 합보다 작게 가둡니다. 길지만 한 걸음씩은 모두 해 본 것입니다."
         "먼저 lim_bound에 hg를 넣어 둡니다. 정의 셋을 풀고 intro 둘, mul_half_pos를 댑니다. abs_add_one_pos에 M을 넣고 inv_pos, mul_pos로 양수를 만들어 hf를 댑니다. L로도 똑같이 해서 hg를 댑니다. obtain 셋, cases 셋, exists_lt_three에 hd, hc, hp를 넣고 obtain, cases, use q, constructor, exact hq, intro 셋. h11을 h12에 대고 cases를 두 번 하면 x가 세 범위 안입니다. h9, h8, h10에 가정을 넣어 사실 셋을 얻고 abs_mul_sub_lt에 넣습니다. inv_mul_cancel_right에 h3과 e * half, h6과 e * half를 넣어 얻은 등식 둘로 오른쪽을 e * half + e * half로 줄이고 half_add_half로 e를 만듭니다. 목표를 hs로 바꾸면 같습니다."
         "have h := lim_bound hg, rw [lim_def], rw [lim_def] at hf, rw [lim_def] at hg, intro, intro, apply mul_half_pos at h2, have h3 := abs_add_one_pos M, have h4 := inv_pos h3, have h5 := mul_pos h2 h4, apply hf at h5, have h6 := abs_add_one_pos L, have h7 := inv_pos h6, have h8 := mul_pos h2 h7, apply hg at h8, obtain h, obtain h5, obtain h8, cases hc, cases hd, cases hp, have h11 := exists_lt_three hd hc hp, obtain h11, cases hq, use q, constructor, exact hq, intro, intro, intro, apply h11 at h12, cases h12, cases h13, have h15 := h9 h h12, have h16 := h8 h h13, have h17 := h10 h h14, have h18 := abs_mul_sub_lt h15 h16 h17, have h19 := inv_mul_cancel_right h3 (e * half), rw [h19] at h18, have h20 := inv_mul_cancel_right h6 (e * half), rw [h20] at h18, rw [half_add_half] at h18, rw [hs], exact h18"
  unlocks: ["cont"]
  theorem lim_mul (f g s : R → R) (a L M : R) (hf : Lim f a L) (hg : Lim g a M) (hs : ∀ x, s x = f x * g x) : Lim s a (L * M) := by
    have h := lim_bound hg
    rw [lim_def]
    rw [lim_def] at hf
    rw [lim_def] at hg
    intro
    intro
    apply mul_half_pos at h2
    have h3 := abs_add_one_pos M
    have h4 := inv_pos h3
    have h5 := mul_pos h2 h4
    apply hf at h5
    have h6 := abs_add_one_pos L
    have h7 := inv_pos h6
    have h8 := mul_pos h2 h7
    apply hg at h8
    obtain h
    obtain h5
    obtain h8
    cases hc
    cases hd
    cases hp
    have h11 := exists_lt_three hd hc hp
    obtain h11
    cases hq
    use q
    constructor
    exact hq
    intro
    intro
    intro
    apply h11 at h12
    cases h12
    cases h13
    have h15 := h9 h h12
    have h16 := h8 h h13
    have h17 := h10 h h14
    have h18 := abs_mul_sub_lt h15 h16 h17
    have h19 := inv_mul_cancel_right h3 (e * half)
    rw [h19] at h18
    have h20 := inv_mul_cancel_right h6 (e * half)
    rw [h20] at h18
    rw [half_add_half] at h18
    rw [hs]
    exact h18

Stage "limmul.c1" "도전: 제곱 함수의 극한" challenge par: 3 difficulty: 1
  teaches: "카드를 이어 x * x의 극한을 구한다. 정의를 풀 필요가 없다"
  hints: "g는 받은 수를 그대로 내놓고 f는 그것을 두 번 곱합니다. f의 a에서의 극한은 a * a입니다. 정의를 풀지 않아도 됩니다. 극한 카드 둘이면 충분합니다."
         "have에 lim_id를 올리고 hg와 a를 넣으면 Lim g a a입니다. have에 lim_mul을 올리고 그 가정을 두 번, 그리고 hf를 넣으면 목표입니다."
         "have h := lim_id hg a, have h2 := lim_mul h h hf, exact h2"
  no_card
  theorem lim_sq (f g : R → R) (a : R) (hg : ∀ x, g x = x) (hf : ∀ x, f x = g x * g x) : Lim f a (a * a) := by
    have h := lim_id hg a
    have h2 := lim_mul h h hf
    exact h2

Stage "limmul.c2" "도전: 0으로 가는 함수에 곱하기" challenge par: 3 difficulty: 1
  teaches: "f의 극한이 0이고 g에 극한이 있으면 f * g의 극한은 0이다. 곱의 극한 카드 하나로 끝난다"
  hints: "극한의 법칙 월드에서는 g의 크기가 어디서나 M보다 작아야 했습니다. 이제는 g에 극한이 있기만 하면 됩니다. 곱의 극한 카드를 쓰고 0 * M을 줄이세요."
         "have에 lim_mul을 올리고 hf, hg, hs를 넣으면 Lim s a (0 * M)입니다. zero_mul로 0 * M을 0으로 줄이면 목표입니다."
         "have h := lim_mul hf hg hs, rw [zero_mul] at h, exact h"
  theorem lim_zero_mul_near (f g s : R → R) (a M : R) (hf : Lim f a 0) (hg : Lim g a M) (hs : ∀ x, s x = f x * g x) : Lim s a 0 := by
    have h := lim_mul hf hg hs
    rw [zero_mul] at h
    exact h

Stage "cont.1" "연속" theorem par: 4
  teaches: "새 낱말 Cont f a와 정의 카드 cont_def: f의 a에서의 극한이 함숫값 f a와 같다. 상수 함수는 연속이다"
  cards: [cont_def]
  hints: "새 월드입니다. Cont f a는 f가 a에서 연속이라는 말입니다. 뜻은 정의 카드 cont_def에 있습니다. f의 a에서의 극한이 바로 그 자리의 값 f a라는 것입니다. 극한은 a에서의 값을 보지 않았지만 연속은 그 값까지 맞아야 합니다. 늘 c를 내놓는 함수가 연속임을 보이세요."
         "cont_def로 풀면 Lim f a (f a)입니다. hf로 f a를 c로 바꾸면 Lim f a c이고, apply에 lim_const를 올리면 남는 것이 hf입니다."
         "rw [cont_def], rw [hf], apply lim_const, exact hf"
  theorem cont_const (f : R → R) (a c : R) (hf : ∀ x, f x = c) : Cont f a := by
    rw [cont_def]
    rw [hf]
    apply lim_const
    exact hf

Stage "cont.2" "연습: 그대로 내놓는 함수" practice par: 4
  teaches: "f x = x인 함수는 어디서나 연속이다"
  hints: "받은 수를 그대로 내놓는 함수도 연속입니다. 앞 판과 같은 길입니다. 정의를 풀고 함숫값을 바꾼 뒤 극한 카드를 쓰세요."
         "cont_def로 풀고 hf로 f a를 a로 바꾸면 Lim f a a입니다. apply에 lim_id를 올리고 hf로 닫습니다."
         "rw [cont_def], rw [hf], apply lim_id, exact hf"
  theorem cont_id (f : R → R) (a : R) (hf : ∀ x, f x = x) : Cont f a := by
    rw [cont_def]
    rw [hf]
    apply lim_id
    exact hf

Stage "cont.3" "연속인 둘의 합" theorem par: 6
  teaches: "f와 g가 a에서 연속이면 f + g도 a에서 연속이다. 합의 극한 카드에서 바로 나온다"
  hints: "연속인 함수 둘을 더해도 연속입니다. 연속은 극한이 함숫값이라는 말이니, 정의를 풀고 합의 극한 카드를 쓰면 됩니다. 마지막에 s a를 f a + g a로 바꿔 모양을 맞추세요."
         "목표와 hf, hg를 cont_def로 풉니다. lim_add에 hf, hg, hs를 넣으면 Lim s a (f a + g a)입니다. 목표의 s a를 hs로 바꾸면 같습니다."
         "rw [cont_def], rw [cont_def] at hf, rw [cont_def] at hg, have h := lim_add hf hg hs, rw [hs], exact h"
  theorem cont_add (f g s : R → R) (a : R) (hf : Cont f a) (hg : Cont g a) (hs : ∀ x, s x = f x + g x) : Cont s a := by
    rw [cont_def]
    rw [cont_def] at hf
    rw [cont_def] at hg
    have h := lim_add hf hg hs
    rw [hs]
    exact h

Stage "cont.4" "연습: 연속인 둘의 곱" practice par: 6
  teaches: "f와 g가 a에서 연속이면 f * g도 a에서 연속이다"
  hints: "곱도 마찬가지입니다. 앞 판과 같은 길로, 곱의 극한 카드를 쓰세요."
         "목표와 hf, hg를 cont_def로 풉니다. lim_mul에 hf, hg, hs를 넣고, 목표의 s a를 hs로 바꾸면 같습니다."
         "rw [cont_def], rw [cont_def] at hf, rw [cont_def] at hg, have h := lim_mul hf hg hs, rw [hs], exact h"
  theorem cont_mul (f g s : R → R) (a : R) (hf : Cont f a) (hg : Cont g a) (hs : ∀ x, s x = f x * g x) : Cont s a := by
    rw [cont_def]
    rw [cont_def] at hf
    rw [cont_def] at hg
    have h := lim_mul hf hg hs
    rw [hs]
    exact h

Stage "cont.5" "연속이면 극한은 함숫값" theorem par: 3
  teaches: "f가 a에서 연속이고 극한이 L이면 L = f a다. 극한은 하나뿐이다"
  hints: "연속인 함수의 극한을 구하려면 수를 넣어 보기만 하면 됩니다. 극한이 L이라고 해도, 극한은 하나뿐이니 L은 f a일 수밖에 없습니다."
         "hf를 cont_def로 풀고, lim_unique에 hL과 hf를 넣으면 L = f a입니다."
         "rw [cont_def] at hf, have h := lim_unique hL hf, exact h"
  no_card
  theorem lim_eq_of_cont (f : R → R) (a L : R) (hf : Cont f a) (hL : Lim f a L) : L = f a := by
    rw [cont_def] at hf
    have h := lim_unique hL hf
    exact h

Stage "cont.6" "연습: 작으면 다르다" practice par: 4
  teaches: "a < b이면 a ≠ b"
  hints: "크기 비교 월드에서 a < b이면 b ≠ a임을 보였습니다. 반대쪽도 필요합니다. 같다고 받아 놓고 모순을 만드세요."
         "intro로 a = b를 받습니다. 그것으로 h를 바꾸면 b < b가 되고, lt_irrefl을 대면 False입니다."
         "intro, rw [h2] at h, apply lt_irrefl at h, exact h"
  theorem ne_of_lt (a b : R) (h : a < b) : a ≠ b := by
    intro
    rw [h2] at h
    apply lt_irrefl at h
    exact h

Stage "cont.7" "같거나 다르거나" theorem par: 11
  teaches: "두 수는 같거나 다르다. 순서의 공리 lt_trichotomy에서 나온다"
  hints: "두 수는 같거나 다릅니다. 당연해 보이지만 이것도 순서의 공리에서 꺼냅니다. lt_trichotomy가 주는 세 갈래 가운데 둘은 다르다는 쪽이고 하나는 같다는 쪽입니다."
         "lt_trichotomy에 a와 b를 넣고 cases로 가릅니다. a < b이면 right를 고르고 ne_of_lt를 댑니다. 다시 cases로 갈라, a = b이면 left로, b < a이면 right를 고르고 ne_of_gt를 댑니다."
         "have h := lt_trichotomy a b, cases h, right, apply ne_of_lt, exact h, cases h, left, exact h, right, apply ne_of_gt, exact h"
  theorem eq_or_ne (a b : R) : a = b ∨ a ≠ b := by
    have h := lt_trichotomy a b
    cases h
    right
    apply ne_of_lt
    exact h
    cases h
    left
    exact h
    right
    apply ne_of_gt
    exact h

Stage "cont.8" "a 자신까지 넣기" theorem par: 18
  teaches: "연속이면 x ≠ a라는 조건이 없어도 된다. x = a이면 거리가 0이다"
  hints: "극한의 정의는 a가 아닌 x만 봤습니다. 연속이면 a 자신을 넣어도 됩니다. x가 a이면 f x와 f a의 거리가 0이기 때문입니다. 앞 판의 카드로 x = a인 갈래와 아닌 갈래를 나누세요."
         "hf를 cont_def와 lim_def로 풀고, have에 hf와 he를 넣은 뒤 obtain, cases, use c, constructor, exact hc, intro 둘. eq_or_ne에 x와 a를 넣고 cases로 가릅니다. x = a이면 그것으로 바꾸고 sub_self, abs_zero로 줄여 he로 닫습니다. x ≠ a이면 h에 h3과 h2를 넣으면 목표입니다."
         "rw [cont_def] at hf, rw [lim_def] at hf, have h := hf he, obtain h, cases hc, use c, constructor, exact hc, intro, intro, have h3 := eq_or_ne x a, cases h3, rw [h3], rw [sub_self], rw [abs_zero], exact he, have h4 := h h3 h2, exact h4"
  theorem cont_near (f : R → R) (a e : R) (hf : Cont f a) (he : 0 < e) : ∃ d, 0 < d ∧ ∀ x, abs (x - a) < d → abs (f x - f a) < e := by
    rw [cont_def] at hf
    rw [lim_def] at hf
    have h := hf he
    obtain h
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    have h3 := eq_or_ne x a
    cases h3
    rw [h3]
    rw [sub_self]
    rw [abs_zero]
    exact he
    have h4 := h h3 h2
    exact h4

Stage "cont.9" "연습: 더한 것을 넘기기" practice par: 4
  teaches: "a ≤ b + c이면 a - c ≤ b"
  hints: "오른쪽에 더해진 c를 왼쪽으로 넘기면 빼기가 됩니다. 다음 판에서 쓸 카드입니다. 양쪽에 -c를 더하세요."
         "add_le_add_right에 h와 -c를 넣으면 a + -c ≤ b + c + -c입니다. add_neg_cancel_right로 오른쪽을 b로 줄이고, sub_def를 거꾸로 써서 왼쪽을 a - c로 만듭니다."
         "have h2 := add_le_add_right h (-c), rw [add_neg_cancel_right] at h2, rw [← sub_def] at h2, exact h2"
  theorem sub_le_of_le_add (a b c : R) (h : a ≤ b + c) : a - c ≤ b := by
    have h2 := add_le_add_right h (-c)
    rw [add_neg_cancel_right] at h2
    rw [← sub_def] at h2
    exact h2

Stage "cont.10" "절댓값의 차" theorem par: 4
  teaches: "abs a - abs b ≤ abs (a - b). 크기의 차는 거리보다 크지 않다"
  hints: "두 수의 크기의 차는 두 수 사이의 거리보다 크지 않습니다. a를 (a - b) + b로 보고 삼각부등식에 넣으세요."
         "abs_add에 a - b와 b를 넣고 sub_add_cancel로 왼쪽을 abs a로 줄이면 abs a ≤ abs (a - b) + abs b입니다. sub_le_of_le_add를 대면 목표입니다."
         "have h := abs_add (a - b) b, rw [sub_add_cancel] at h, apply sub_le_of_le_add at h, exact h"
  theorem abs_sub_abs_le (a b : R) : abs a - abs b ≤ abs (a - b) := by
    have h := abs_add (a - b) b
    rw [sub_add_cancel] at h
    apply sub_le_of_le_add at h
    exact h

Stage "cont.11" "연습: 양쪽에서" practice par: 7
  teaches: "abs (abs a - abs b) ≤ abs (a - b). 앞 판을 양쪽으로 써서 절댓값을 씌운다"
  hints: "앞 판의 부등식은 a와 b를 바꿔도 됩니다. 그러면 abs a - abs b와 그 반대수가 모두 거리 이하이니, 절댓값 월드의 abs_le_of로 절댓값을 씌울 수 있습니다."
         "abs_sub_abs_le에 a, b를 넣고, 다시 b, a를 넣습니다. 둘째 것에서 neg_sub를 거꾸로 써서 abs b - abs a를 -(abs a - abs b)로, b - a를 -(a - b)로 바꾸고 abs_neg로 부호를 지웁니다. 둘을 abs_le_of에 넣으면 목표입니다."
         "have h := abs_sub_abs_le a b, have h2 := abs_sub_abs_le b a, rw [← neg_sub (abs a) (abs b)] at h2, rw [← neg_sub a b] at h2, rw [abs_neg] at h2, have h3 := abs_le_of h h2, exact h3"
  theorem abs_abs_sub_le (a b : R) : abs (abs a - abs b) ≤ abs (a - b) := by
    have h := abs_sub_abs_le a b
    have h2 := abs_sub_abs_le b a
    rw [← neg_sub (abs a) (abs b)] at h2
    rw [← neg_sub a b] at h2
    rw [abs_neg] at h2
    have h3 := abs_le_of h h2
    exact h3

Stage "cont.12" "절댓값을 씌운 함수" theorem par: 21
  teaches: "f가 a에서 연속이면 abs (f x)를 내놓는 함수도 a에서 연속이다"
  hints: "g가 f x의 절댓값을 내놓는 함수이면, f가 연속인 곳에서 g도 연속입니다. abs (f x)와 abs (f a)의 거리는 f x와 f a의 거리보다 크지 않기 때문입니다. 받은 e를 그대로 건네세요."
         "정의를 모두 풀고 intro 둘, hf를 h에 대고 obtain, cases, use c, constructor, exact hc, intro 셋. h에 가정 둘을 넣어 abs (f x - f a) < e를 얻습니다. 목표를 hg로 두 번 바꾸고, abs_abs_sub_le에 f x와 f a를 넣은 것과 lt_of_le_of_lt로 이으면 목표입니다."
         "rw [cont_def], rw [cont_def] at hf, rw [lim_def], rw [lim_def] at hf, intro, intro, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, intro, have h4 := h h2 h3, rw [hg], rw [hg], have h5 := abs_abs_sub_le (f x) (f a), have h6 := lt_of_le_of_lt h5 h4, exact h6"
  theorem cont_abs (f g : R → R) (a : R) (hf : Cont f a) (hg : ∀ x, g x = abs (f x)) : Cont g a := by
    rw [cont_def]
    rw [cont_def] at hf
    rw [lim_def]
    rw [lim_def] at hf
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
    intro
    have h4 := h h2 h3
    rw [hg]
    rw [hg]
    have h5 := abs_abs_sub_le (f x) (f a)
    have h6 := lt_of_le_of_lt h5 h4
    exact h6

Stage "cont.13" "연습: 양수는 근처에서도 양수" practice par: 3
  teaches: "f가 a에서 연속이고 f a가 양수이면 a 근처에서 f x도 양수다"
  hints: "연속인 함수는 값이 양수인 곳 근처에서도 양수입니다. 곱의 극한 월드에서 얻은 카드 lim_pos가 그대로 답입니다."
         "hf를 cont_def로 풀고 lim_pos에 hf와 hp를 넣으면 목표입니다."
         "rw [cont_def] at hf, have h := lim_pos hf hp, exact h"
  theorem cont_pos (f : R → R) (a : R) (hf : Cont f a) (hp : 0 < f a) : ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → 0 < f x := by
    rw [cont_def] at hf
    have h := lim_pos hf hp
    exact h

Stage "cont.14" "보스: 연속인 함수의 합성" boss par: 23
  teaches: "f가 a에서 연속이고 g가 f a에서 연속이면 g (f x)를 내놓는 함수도 a에서 연속이다"
  hints: "g (f x)는 x를 f에 넣고 나온 수를 다시 g에 넣은 것입니다. 거꾸로 따라가세요. 받은 e를 g에 건네면 범위 c가 나옵니다. 그 c를 f에 e 대신 건네면 범위 d가 나옵니다. x가 a에서 d 안쪽이면 f x는 f a에서 c 안쪽이고, 그러면 g (f x)는 g (f a)에서 e 안쪽입니다. f x가 f a와 같을 수도 있으니 g 쪽에는 cont_near를 씁니다."
         "목표와 hf를 cont_def와 lim_def로 풀고 intro 둘. cont_near에 hg와 h를 넣고 obtain, cases. hf를 hc에 대고 obtain, cases, use d, constructor, exact hd, intro 셋. h3에 가정 둘을 넣으면 abs (f x - f a) < c이고, h2를 대면 abs (g (f x) - g (f a)) < e입니다. 목표를 hs로 두 번 바꾸면 같습니다."
         "rw [cont_def], rw [lim_def], rw [cont_def] at hf, rw [lim_def] at hf, intro, intro, have h2 := cont_near hg h, obtain h2, cases hc, apply hf at hc, obtain hc, cases hd, use d, constructor, exact hd, intro, intro, intro, have h6 := h3 h4 h5, apply h2 at h6, rw [hs], rw [hs], exact h6"
  unlocks: ["der"]
  theorem cont_comp (f g s : R → R) (a : R) (hf : Cont f a) (hg : Cont g (f a)) (hs : ∀ x, s x = g (f x)) : Cont s a := by
    rw [cont_def]
    rw [lim_def]
    rw [cont_def] at hf
    rw [lim_def] at hf
    intro
    intro
    have h2 := cont_near hg h
    obtain h2
    cases hc
    apply hf at hc
    obtain hc
    cases hd
    use d
    constructor
    exact hd
    intro
    intro
    intro
    have h6 := h3 h4 h5
    apply h2 at h6
    rw [hs]
    rw [hs]
    exact h6

Stage "cont.c1" "도전: 제곱 함수는 연속" challenge par: 3 difficulty: 1
  teaches: "카드를 이어 x * x가 연속임을 보인다"
  hints: "g는 받은 수를 그대로 내놓고 f는 그것을 두 번 곱합니다. 정의를 풀지 않아도 됩니다. 연속 카드 둘이면 충분합니다."
         "have에 cont_id를 올리고 hg와 a를 넣습니다. have에 cont_mul을 올리고 그 가정을 두 번, 그리고 hf를 넣으면 목표입니다."
         "have h := cont_id hg a, have h2 := cont_mul h h hf, exact h2"
  no_card
  theorem cont_sq (f g : R → R) (a : R) (hg : ∀ x, g x = x) (hf : ∀ x, f x = g x * g x) : Cont f a := by
    have h := cont_id hg a
    have h2 := cont_mul h h hf
    exact h2

Stage "cont.c2" "도전: 다항식은 연속" challenge par: 5 difficulty: 1
  teaches: "카드를 이어 x * x + c가 연속임을 보인다"
  hints: "g는 받은 수를 그대로, u는 늘 c를, f는 g를 두 번 곱한 것을, s는 f와 u의 합을 내놓습니다. s는 x * x + c입니다. 연속 카드를 차례로 이으세요."
         "cont_id에 hg와 a, cont_mul에 그 가정 둘과 hf, cont_const에 hu와 a, cont_add에 둘과 hs를 차례로 넣으면 목표입니다."
         "have h := cont_id hg a, have h2 := cont_mul h h hf, have h3 := cont_const hu a, have h4 := cont_add h2 h3 hs, exact h4"
  no_card
  theorem cont_poly (f g u s : R → R) (a c : R) (hg : ∀ x, g x = x) (hu : ∀ x, u x = c) (hf : ∀ x, f x = g x * g x) (hs : ∀ x, s x = f x + u x) : Cont s a := by
    have h := cont_id hg a
    have h2 := cont_mul h h hf
    have h3 := cont_const hu a
    have h4 := cont_add h2 h3 hs
    exact h4

Stage "cont.c3" "도전: 극한을 안으로" challenge par: 20 difficulty: 2
  teaches: "f의 극한이 b이고 g가 b에서 연속이면 g (f x)의 극한은 g b다. 극한을 연속인 함수 안으로 넣는다"
  hints: "g가 연속이면 극한을 g 안으로 넣을 수 있습니다. 보스와 같은 길입니다. 받은 e를 g에 건네 c를 얻고, 그 c를 f에 건네 d를 얻으세요."
         "목표와 hf를 lim_def로 풀고 intro 둘. cont_near에 hg와 h를 넣고 obtain, cases. hf를 hc에 대고 obtain, cases, use d, constructor, exact hd, intro 셋. h3에 가정 둘을 넣고 h2를 대면 abs (g (f x) - g b) < e입니다. 목표를 hs로 바꾸면 같습니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, have h2 := cont_near hg h, obtain h2, cases hc, apply hf at hc, obtain hc, cases hd, use d, constructor, exact hd, intro, intro, intro, have h6 := h3 h4 h5, apply h2 at h6, rw [hs], exact h6"
  theorem lim_comp (f g s : R → R) (a b : R) (hf : Lim f a b) (hg : Cont g b) (hs : ∀ x, s x = g (f x)) : Lim s a (g b) := by
    rw [lim_def]
    rw [lim_def] at hf
    intro
    intro
    have h2 := cont_near hg h
    obtain h2
    cases hc
    apply hf at hc
    obtain hc
    cases hd
    use d
    constructor
    exact hd
    intro
    intro
    intro
    have h6 := h3 h4 h5
    apply h2 at h6
    rw [hs]
    exact h6

end Rng

namespace Garden

def World.limmul : WorldData where
  id := "limmul"
  name := "곱의 극한"
  requires := List.cons "limlaw.12" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" <| List.cons "g" <| List.cons "s" List.nil
  stages := List.cons Stage.«limmul.1» <|
    List.cons Stage.«limmul.2» <|
    List.cons Stage.«limmul.3» <|
    List.cons Stage.«limmul.4» <|
    List.cons Stage.«limmul.5» <|
    List.cons Stage.«limmul.6» <|
    List.cons Stage.«limmul.7» <|
    List.cons Stage.«limmul.8» <|
    List.cons Stage.«limmul.9» <|
    List.cons Stage.«limmul.10» <|
    List.cons Stage.«limmul.11» <|
    List.cons Stage.«limmul.12» <|
    List.cons Stage.«limmul.c1» <|
    List.cons Stage.«limmul.c2» List.nil

def World.cont : WorldData where
  id := "cont"
  name := "연속"
  requires := List.cons "limmul.12" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" <| List.cons "g" <| List.cons "s" List.nil
  stages := List.cons Stage.«cont.1» <|
    List.cons Stage.«cont.2» <|
    List.cons Stage.«cont.3» <|
    List.cons Stage.«cont.4» <|
    List.cons Stage.«cont.5» <|
    List.cons Stage.«cont.6» <|
    List.cons Stage.«cont.7» <|
    List.cons Stage.«cont.8» <|
    List.cons Stage.«cont.9» <|
    List.cons Stage.«cont.10» <|
    List.cons Stage.«cont.11» <|
    List.cons Stage.«cont.12» <|
    List.cons Stage.«cont.13» <|
    List.cons Stage.«cont.14» <|
    List.cons Stage.«cont.c1» <|
    List.cons Stage.«cont.c2» <|
    List.cons Stage.«cont.c3» List.nil

end Garden
