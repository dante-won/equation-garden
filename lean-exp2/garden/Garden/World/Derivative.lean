module

prelude
public import Garden.World.Continuity
import Garden.StageCmd
import Garden.Tactic

/-!
# 실수 나무의 넷째 묶음: 미분의 정의(본줄기 18, 도전 3)

연속 월드의 보스가 "미분의 정의"를 연다. 새 규칙 카드는 없다. 받는 것은 정의 카드 `der_def` 하나다.

`Der f a m` 은 `a` 에서 `f` 의 미분계수가 `m` 이라는 말이다. 나눗셈과 람다 없이 적는다:
`a` 근처의 모든 `x` 에서 `abs (f x - f a - m * (x - a)) ≤ e * abs (x - a)`.
`x ≠ a` 인 곳에서 양변을 `abs (x - a)` 로 나누면 `abs ((f x - f a) / (x - a) - m) ≤ e` 이므로
"차의 몫의 극한이 `m`" 이라는 교과서의 정의와 같은 말이다. `x = a` 에서는 양변이 0 이라 조건 `x ≠ a` 가 필요 없다.

곱의 미분은 오차를 세 조각으로 나눠 푼다(`mul_der_split`):
`f` 의 오차에 `g x` 를 곱한 것, `m * (x - a)` 에 `g` 의 변화를 곱한 것, `f a` 에 `g` 의 오차를 곱한 것.
가운데 둘에 필요한 "g 는 a 에서 연속" 은 `der_cont` 가 준다.
-/

public section

namespace Rng

/-- `f` has derivative `m` at `a`. Not reducible: the board shows `Der f a m` until the card `der_def` opens it. -/
@[expose] def Der (f : R → R) (a m : R) : Prop :=
  ∀ e, 0 < e → ∃ d, 0 < d ∧ ∀ x, abs (x - a) < d → abs (f x - f a - m * (x - a)) ≤ e * abs (x - a)

/-! ## Definition card -/

theorem der_def (f : R → R) (a m : R) : Der f a m ↔
    ∀ e, 0 < e → ∃ d, 0 < d ∧ ∀ x, abs (x - a) < d → abs (f x - f a - m * (x - a)) ≤ e * abs (x - a) := Iff.rfl

attribute [irreducible] Der

Stage "der.1" "미분계수" theorem par: 18
  teaches: "새 말 Der f a m과 정의 카드 der_def. a에서 f의 미분계수가 m이라는 말이다. 상수 함수의 미분계수는 0이다"
  cards: [der_def]
  hints: "새 월드입니다. Der f a m은 a에서 f의 미분계수가 m이라는 말입니다. 뜻은 정의 카드 der_def에 있습니다. a 근처에서 f x - f a와 m * (x - a)의 차가 e * abs (x - a) 이하라는 것입니다. 양변을 abs (x - a)로 나누면 기울기 (f x - f a) / (x - a)가 m에서 e 안쪽이라는 말이 됩니다. 언제나 c를 내놓는 함수의 미분계수가 0임을 보이세요. d는 아무 양수나 됩니다."
         "der_def로 풀고 intro 둘, use 1, constructor, exact zero_lt_one, intro 둘. hf로 f x와 f a를 c로 바꾸고 sub_self, zero_mul, sub_zero_right, abs_zero로 왼쪽을 0으로 만듭니다. 남은 0 ≤ e * abs (x - a)는 h를 le_of_lt로 바꾸고 abs_nonneg에 x - a를 넣은 것과 mul_nonneg에 넣으면 됩니다."
         "rw [der_def], intro, intro, use 1, constructor, exact zero_lt_one, intro, intro, rw [hf], rw [hf], rw [sub_self], rw [zero_mul], rw [sub_zero_right], rw [abs_zero], apply le_of_lt at h, have h3 := abs_nonneg (x - a), have h4 := mul_nonneg h h3, exact h4"
  theorem der_const (f : R → R) (a c : R) (hf : ∀ x, f x = c) : Der f a 0 := by
    rw [der_def]
    intro
    intro
    use 1
    constructor
    exact zero_lt_one
    intro
    intro
    rw [hf]
    rw [hf]
    rw [sub_self]
    rw [zero_mul]
    rw [sub_zero_right]
    rw [abs_zero]
    apply le_of_lt at h
    have h3 := abs_nonneg (x - a)
    have h4 := mul_nonneg h h3
    exact h4

Stage "der.2" "연습: 그대로 내놓는 함수" practice par: 17
  teaches: "f x = x인 함수의 미분계수는 어디서나 1이다"
  hints: "받은 수를 그대로 내놓는 함수의 기울기는 1입니다. x - a에서 1 * (x - a)를 빼면 0입니다. 앞 판과 같은 길입니다."
         "der_def로 풀고 intro 둘, use 1, constructor, exact zero_lt_one, intro 둘. hf로 두 번 바꾸고 one_mul, sub_self, abs_zero로 왼쪽을 0으로 만듭니다. 남은 것은 앞 판처럼 le_of_lt, abs_nonneg, mul_nonneg로 닫습니다."
         "rw [der_def], intro, intro, use 1, constructor, exact zero_lt_one, intro, intro, rw [hf], rw [hf], rw [one_mul], rw [sub_self], rw [abs_zero], apply le_of_lt at h, have h3 := abs_nonneg (x - a), have h4 := mul_nonneg h h3, exact h4"
  theorem der_id (f : R → R) (a : R) (hf : ∀ x, f x = x) : Der f a 1 := by
    rw [der_def]
    intro
    intro
    use 1
    constructor
    exact zero_lt_one
    intro
    intro
    rw [hf]
    rw [hf]
    rw [one_mul]
    rw [sub_self]
    rw [abs_zero]
    apply le_of_lt at h
    have h3 := abs_nonneg (x - a)
    have h4 := mul_nonneg h h3
    exact h4

Stage "der.3" "연습: 일차함수" practice par: 18
  teaches: "f x = k * x + c인 함수의 미분계수는 어디서나 k다"
  hints: "일차함수의 기울기는 x에 곱한 수 k입니다. k * x + c에서 k * a + c를 빼면 c가 사라지고 k * (x - a)가 남습니다."
         "der_def로 풀고 intro 둘, use 1, constructor, exact zero_lt_one, intro 둘. hf로 두 번 바꾸고 add_sub_add_right로 c를 지운 뒤 mul_sub를 거꾸로 써서 k * (x - a)로 묶습니다. sub_self와 abs_zero로 0을 만들고 앞 판처럼 닫습니다."
         "rw [der_def], intro, intro, use 1, constructor, exact zero_lt_one, intro, intro, rw [hf], rw [hf], rw [add_sub_add_right], rw [← mul_sub], rw [sub_self], rw [abs_zero], apply le_of_lt at h, have h3 := abs_nonneg (x - a), have h4 := mul_nonneg h h3, exact h4"
  theorem der_linear (f : R → R) (a k c : R) (hf : ∀ x, f x = k * x + c) : Der f a k := by
    rw [der_def]
    intro
    intro
    use 1
    constructor
    exact zero_lt_one
    intro
    intro
    rw [hf]
    rw [hf]
    rw [add_sub_add_right]
    rw [← mul_sub]
    rw [sub_self]
    rw [abs_zero]
    apply le_of_lt at h
    have h3 := abs_nonneg (x - a)
    have h4 := mul_nonneg h h3
    exact h4

Stage "der.4" "반씩 모으기" theorem par: 6
  teaches: "abs a와 abs b가 모두 e * half * t 이하이면 abs (a + b) ≤ e * t다. 합의 미분에 쓸 부등식"
  hints: "미분계수의 정의는 오차가 e * abs (x - a) 이하라는 말입니다. 오차 둘을 더할 때는 e의 반씩을 건네고 모읍니다. 삼각부등식으로 나누고, 두 부등식을 더한 뒤 반 둘을 합치세요."
         "abs_add에 a, b를 넣고, add_le_add에 h1과 h2를 넣습니다. 그 오른쪽을 add_mul을 거꾸로 써서 묶고 half_add_half로 e * t로 줄입니다. 둘을 le_trans로 이으면 목표입니다."
         "have h3 := abs_add a b, have h4 := add_le_add h1 h2, rw [← add_mul] at h4, rw [half_add_half] at h4, have h5 := le_trans h3 h4, exact h5"
  theorem abs_add_le_halves (a b e t : R) (h1 : abs a ≤ e * half * t) (h2 : abs b ≤ e * half * t) : abs (a + b) ≤ e * t := by
    have h3 := abs_add a b
    have h4 := add_le_add h1 h2
    rw [← add_mul] at h4
    rw [half_add_half] at h4
    have h5 := le_trans h3 h4
    exact h5

Stage "der.5" "합의 미분" theorem par: 31
  teaches: "f의 미분계수가 m이고 g의 미분계수가 n이면 f + g의 미분계수는 m + n이다"
  hints: "합의 극한과 같은 길입니다. e의 반을 f와 g에 건네 d 둘을 얻고 exists_lt_both로 맞춥니다. 오차 둘은 앞 판의 카드로 모읍니다. 목표의 식은 add_sub_add_comm을 두 번 써서 f의 오차와 g의 오차의 합으로 바꿉니다."
         "정의 셋을 풀고 intro 둘. h에 mul_half_pos를 대고, have에 hf와 h, hg와 h를 넣습니다. obtain 둘, cases 둘, exists_lt_both, obtain, cases, use p, constructor, exact hp, intro 둘. h5에 h4를 대고 cases로 가른 뒤 h2와 h3을 대면 오차 둘의 부등식입니다. 둘을 abs_add_le_halves에 넣습니다. 목표는 hs 둘, add_mul, add_sub_add_comm 둘로 같은 모양이 됩니다."
         "rw [der_def], rw [der_def] at hf, rw [der_def] at hg, intro, intro, apply mul_half_pos at h, have h2 := hf h, have h3 := hg h, obtain h2, obtain h3, cases hc, cases hd, have h4 := exists_lt_both hc hd, obtain h4, cases hp, use p, constructor, exact hp, intro, intro, apply h4 at h5, cases h5, apply h2 at h5, apply h3 at h6, have h7 := abs_add_le_halves h5 h6, rw [hs], rw [hs], rw [add_mul], rw [add_sub_add_comm], rw [add_sub_add_comm], exact h7"
  theorem der_add (f g s : R → R) (a m n : R) (hf : Der f a m) (hg : Der g a n) (hs : ∀ x, s x = f x + g x) : Der s a (m + n) := by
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
    have h7 := abs_add_le_halves h5 h6
    rw [hs]
    rw [hs]
    rw [add_mul]
    rw [add_sub_add_comm]
    rw [add_sub_add_comm]
    exact h7

Stage "der.6" "연습: 제곱의 차에서 접선 빼기" practice par: 6
  teaches: "x * x - a * a - (a + a) * (x - a) = (x - a) * (x - a). 제곱 함수에서 접선을 빼면 거리의 제곱이 남는다"
  hints: "다음 판에서 쓸 등식입니다. x * x와 a * a의 차에서 (a + a) * (x - a)를 빼면 (x - a) * (x - a)만 남습니다. 곱의 극한 월드의 카드 mul_sub_mul로 시작하세요."
         "mul_sub_mul로 (x - a) * x + a * (x - a)로 나누고 add_mul로 뒤쪽을 펼칩니다. mul_comm으로 (x - a) * x를 x * (x - a)로 바꾸고 add_sub_add_right로 a * (x - a)를 지웁니다. sub_mul을 거꾸로 쓰면 양쪽이 같습니다."
         "rw [mul_sub_mul], rw [add_mul], rw [mul_comm (x - a) x], rw [add_sub_add_right], rw [← sub_mul], rfl"
  theorem sq_sub_sq_sub (x a : R) : x * x - a * a - (a + a) * (x - a) = (x - a) * (x - a) := by
    rw [mul_sub_mul]
    rw [add_mul]
    rw [mul_comm (x - a) x]
    rw [add_sub_add_right]
    rw [← sub_mul]
    rfl

Stage "der.7" "제곱 함수의 미분" theorem par: 17
  teaches: "f x = x * x이면 a에서의 미분계수는 a + a다. 받은 e를 그대로 d로 낸다"
  hints: "제곱 함수의 기울기는 a에서 a + a, 곧 2a입니다. 오차는 앞 판의 등식으로 (x - a) * (x - a)가 됩니다. 이것이 e * abs (x - a) 이하이려면 abs (x - a)가 e 이하이면 됩니다. 그래서 d로 e를 냅니다."
         "der_def로 풀고 intro 둘, use e, constructor, exact h, intro 둘. hf 둘과 sq_sub_sq_sub, abs_mul로 목표의 왼쪽을 abs (x - a) * abs (x - a)로 만듭니다. h2를 le_of_lt로 바꾸고, abs_nonneg에 x - a를 넣은 것과 mul_le_mul_left에 넣습니다. 목표의 e * abs (x - a)를 mul_comm으로 뒤집으면 같습니다."
         "rw [der_def], intro, intro, use e, constructor, exact h, intro, intro, rw [hf], rw [hf], rw [sq_sub_sq_sub], rw [abs_mul], apply le_of_lt at h2, have h3 := abs_nonneg (x - a), have h4 := mul_le_mul_left h3 h2, rw [mul_comm e (abs (x - a))], exact h4"
  theorem der_sq (f : R → R) (a : R) (hf : ∀ x, f x = x * x) : Der f a (a + a) := by
    rw [der_def]
    intro
    intro
    use e
    constructor
    exact h
    intro
    intro
    rw [hf]
    rw [hf]
    rw [sq_sub_sq_sub]
    rw [abs_mul]
    apply le_of_lt at h2
    have h3 := abs_nonneg (x - a)
    have h4 := mul_le_mul_left h3 h2
    rw [mul_comm e (abs (x - a))]
    exact h4

Stage "der.8" "연습: 나눠도 양수" practice par: 4
  teaches: "0 < e이면 0 < e * (abs k + 1)⁻¹이다. 양수를 abs k + 1로 나눠도 양수다"
  hints: "곱의 극한에서처럼 e를 abs k + 1로 나눠 건넬 일이 많습니다. 그 수가 양수라는 것을 카드 하나로 만들어 둡니다. abs k + 1이 양수이니 그 역수도 양수이고, 양수끼리의 곱은 양수입니다."
         "abs_add_one_pos에 k를 넣고 inv_pos를 댑니다. h와 그것을 mul_pos에 넣으면 목표입니다."
         "have h2 := abs_add_one_pos k, apply inv_pos at h2, have h3 := mul_pos h h2, exact h3"
  theorem scale_pos (k e : R) (h : 0 < e) : 0 < e * (abs k + 1)⁻¹ := by
    have h2 := abs_add_one_pos k
    apply inv_pos at h2
    have h3 := mul_pos h h2
    exact h3

Stage "der.9" "나눈 만큼 곱해도 넘지 않는다" theorem par: 14
  teaches: "abs k * (e * (abs k + 1)⁻¹ * t) ≤ e * t. abs k + 1로 나눈 것에 abs k를 곱하면 원래보다 크지 않다"
  hints: "곱의 극한에서처럼 e를 abs k + 1로 나눠 건넬 것입니다. 나중에 abs k를 곱하면 e * t를 넘지 않아야 합니다. abs k가 abs k + 1 이하라는 것에 0 이상인 수 e * (abs k + 1)⁻¹ * t를 곱하고, 오른쪽을 e * t로 줄이세요."
         "scale_pos에 h와 수 k를 넣어 0 < e * (abs k + 1)⁻¹을 만들고 le_of_lt로 바꾼 뒤 ht와 mul_nonneg에 넣습니다. lt_add_one에 abs k를 넣고 le_of_lt로 바꿉니다. 둘을 mul_le_mul_left에 넣습니다. 왼쪽은 mul_comm으로 뒤집고, 오른쪽은 mul_assoc, mul_comm, mul_assoc 거꾸로로 abs k + 1을 역수 옆에 붙입니다. abs_add_one_pos에 k를 넣은 것과 e를 inv_mul_cancel_right에 넣어 얻은 등식으로 줄입니다."
         "have h2 := scale_pos h k, apply le_of_lt at h2, have h3 := mul_nonneg h2 ht, have h4 := lt_add_one (abs k), apply le_of_lt at h4, have h5 := mul_le_mul_left h3 h4, rw [mul_comm (e * (abs k + 1)⁻¹ * t) (abs k)] at h5, rw [mul_assoc (e * (abs k + 1)⁻¹) t (abs k + 1)] at h5, rw [mul_comm t (abs k + 1)] at h5, rw [← mul_assoc (e * (abs k + 1)⁻¹) (abs k + 1) t] at h5, have h6 := abs_add_one_pos k, have h7 := inv_mul_cancel_right h6 e, rw [h7] at h5, exact h5"
  theorem scale_le (k e t : R) (h : 0 < e) (ht : 0 ≤ t) : abs k * (e * (abs k + 1)⁻¹ * t) ≤ e * t := by
    have h2 := scale_pos h k
    apply le_of_lt at h2
    have h3 := mul_nonneg h2 ht
    have h4 := lt_add_one (abs k)
    apply le_of_lt at h4
    have h5 := mul_le_mul_left h3 h4
    rw [mul_comm (e * (abs k + 1)⁻¹ * t) (abs k)] at h5
    rw [mul_assoc (e * (abs k + 1)⁻¹) t (abs k + 1)] at h5
    rw [mul_comm t (abs k + 1)] at h5
    rw [← mul_assoc (e * (abs k + 1)⁻¹) (abs k + 1) t] at h5
    have h6 := abs_add_one_pos k
    have h7 := inv_mul_cancel_right h6 e
    rw [h7] at h5
    exact h5

Stage "der.10" "연습: 상수배의 오차" practice par: 6
  teaches: "abs u ≤ e * (abs k + 1)⁻¹ * t이면 abs (k * u) ≤ e * t다"
  hints: "앞 판의 카드를 바로 씁니다. abs (k * u)는 abs k * abs u이고, abs u의 부등식에 abs k를 곱한 뒤 앞 판의 카드와 잇습니다."
         "abs_mul로 목표를 나눕니다. abs_nonneg에 k를 넣은 것과 hu를 mul_le_mul_left에 넣고, scale_le에 h, ht와 수 k를 넣습니다. 둘을 le_trans로 이으면 목표입니다."
         "rw [abs_mul], have h2 := abs_nonneg k, have h3 := mul_le_mul_left h2 hu, have h4 := scale_le h ht k, have h5 := le_trans h3 h4, exact h5"
  theorem abs_smul_le (k u e t : R) (h : 0 < e) (ht : 0 ≤ t) (hu : abs u ≤ e * (abs k + 1)⁻¹ * t) : abs (k * u) ≤ e * t := by
    rw [abs_mul]
    have h2 := abs_nonneg k
    have h3 := mul_le_mul_left h2 hu
    have h4 := scale_le h ht k
    have h5 := le_trans h3 h4
    exact h5

Stage "der.11" "상수배의 미분" theorem par: 22
  teaches: "f의 미분계수가 m이면 k * f의 미분계수는 k * m이다. e를 abs k + 1로 나눠 건넨다"
  hints: "k배한 함수의 기울기는 k배입니다. e를 abs k + 1로 나눠 f에 건네세요. 얻은 오차의 부등식을 앞 판의 카드에 넣으면 k를 곱한 오차의 부등식이 됩니다. 마지막에 k를 안으로 넣고 hg를 거꾸로 써서 g의 식으로 바꿉니다."
         "정의를 풀고 intro 둘. scale_pos에 h와 수 k를 넣어 만든 양수에 hf를 댑니다. obtain, cases, use c, constructor, exact hc, intro 둘. h3에 h2를 대면 오차의 부등식입니다. abs_nonneg에 x - a를 넣고 abs_smul_le에 h, h4, h3을 넣습니다. mul_sub 둘, mul_assoc 거꾸로, hg 거꾸로 둘이면 목표와 같습니다."
         "rw [der_def], rw [der_def] at hf, intro, intro, have h2 := scale_pos h k, apply hf at h2, obtain h2, cases hc, use c, constructor, exact hc, intro, intro, apply h2 at h3, have h4 := abs_nonneg (x - a), have h5 := abs_smul_le h h4 h3, rw [mul_sub] at h5, rw [mul_sub] at h5, rw [← mul_assoc] at h5, rw [← hg] at h5, rw [← hg] at h5, exact h5"
  theorem der_smul (f g : R → R) (a k m : R) (hf : Der f a m) (hg : ∀ x, g x = k * f x) : Der g a (k * m) := by
    rw [der_def]
    rw [der_def] at hf
    intro
    intro
    have h2 := scale_pos h k
    apply hf at h2
    obtain h2
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    apply h2 at h3
    have h4 := abs_nonneg (x - a)
    have h5 := abs_smul_le h h4 h3
    rw [mul_sub] at h5
    rw [mul_sub] at h5
    rw [← mul_assoc] at h5
    rw [← hg] at h5
    rw [← hg] at h5
    exact h5

Stage "der.12" "연습: 뺀 것을 옮기기" practice par: 5
  teaches: "abs (a - b) ≤ c이면 abs a ≤ c + abs b다"
  hints: "a를 (a - b) + b로 보고 삼각부등식에 넣습니다. 극한 월드의 abs_lt_add_of_sub와 닮았지만 이번에는 작거나 같다입니다."
         "abs_add에 a - b와 b를 넣고 sub_add_cancel로 왼쪽을 abs a로 줄입니다. h와 abs b를 add_le_add_right에 넣고 둘을 le_trans로 이으면 목표입니다."
         "have h2 := abs_add (a - b) b, rw [sub_add_cancel] at h2, have h3 := add_le_add_right h (abs b), have h4 := le_trans h2 h3, exact h4"
  theorem abs_le_add_of_sub (a b c : R) (h : abs (a - b) ≤ c) : abs a ≤ c + abs b := by
    have h2 := abs_add (a - b) b
    rw [sub_add_cancel] at h2
    have h3 := add_le_add_right h (abs b)
    have h4 := le_trans h2 h3
    exact h4

Stage "der.13" "미분할 수 있으면 연속이다" theorem par: 35
  teaches: "f가 a에서 미분계수를 가지면 a에서 연속이다. e로 1을 건넨다"
  hints: "미분계수가 있으면 그 점에서 연속입니다. 정의에 e로 1을 건네면 f x - f a의 크기가 abs (x - a) + abs m * abs (x - a) 이하입니다. 그러니 abs (x - a)가 e를 abs m + 1로 나눈 수보다 작으면 됩니다. d 둘은 exists_lt_both로 맞춥니다."
         "cont_def, lim_def로 목표를 풀고 hf를 der_def로 풉니다. intro 둘. zero_lt_one에 hf를 대고 obtain, cases. scale_pos에 h와 수 m을 넣어 0 < e * (abs m + 1)⁻¹을 만들고 exists_lt_both, obtain, cases, use d, constructor, exact hd, intro 셋. h6에 h4를 대고 cases, h2를 대고 one_mul, abs_le_add_of_sub, abs_mul로 다듬습니다. abs_add_one_pos에 m을 넣은 것과 h7을 mul_lt_mul_left에 넣고 오른쪽을 mul_comm과 inv_mul_cancel_right의 등식으로 e로 줄인 뒤, 왼쪽을 add_mul, one_mul, add_comm으로 맞춥니다. lt_of_le_of_lt로 이으면 목표입니다."
         "rw [cont_def], rw [lim_def], rw [der_def] at hf, intro, intro, have h2 := zero_lt_one, apply hf at h2, obtain h2, cases hc, have h3 := scale_pos h m, have h4 := exists_lt_both hc h3, obtain h4, cases hd, use d, constructor, exact hd, intro, intro, intro, apply h4 at h6, cases h6, apply h2 at h6, rw [one_mul] at h6, apply abs_le_add_of_sub at h6, rw [abs_mul] at h6, have h8 := abs_add_one_pos m, have h9 := mul_lt_mul_left h8 h7, rw [mul_comm (abs m + 1) (e * (abs m + 1)⁻¹)] at h9, have h10 := inv_mul_cancel_right h8 e, rw [h10] at h9, rw [add_mul] at h9, rw [one_mul] at h9, rw [add_comm] at h9, have h11 := lt_of_le_of_lt h6 h9, exact h11"
  theorem der_cont (f : R → R) (a m : R) (hf : Der f a m) : Cont f a := by
    rw [cont_def]
    rw [lim_def]
    rw [der_def] at hf
    intro
    intro
    have h2 := zero_lt_one
    apply hf at h2
    obtain h2
    cases hc
    have h3 := scale_pos h m
    have h4 := exists_lt_both hc h3
    obtain h4
    cases hd
    use d
    constructor
    exact hd
    intro
    intro
    intro
    apply h4 at h6
    cases h6
    apply h2 at h6
    rw [one_mul] at h6
    apply abs_le_add_of_sub at h6
    rw [abs_mul] at h6
    have h8 := abs_add_one_pos m
    have h9 := mul_lt_mul_left h8 h7
    rw [mul_comm (abs m + 1) (e * (abs m + 1)⁻¹)] at h9
    have h10 := inv_mul_cancel_right h8 e
    rw [h10] at h9
    rw [add_mul] at h9
    rw [one_mul] at h9
    rw [add_comm] at h9
    have h11 := lt_of_le_of_lt h6 h9
    exact h11

Stage "der.14" "연습: 셋을 모으기" practice par: 4
  teaches: "반 하나와 반의 반 둘을 모으면 abs (a + b + c) ≤ e * t다"
  hints: "이제 목표는 곱의 미분입니다. 오차가 세 조각으로 나뉘므로 e의 반 하나와 반의 반 둘을 건넵니다. 뒤의 둘을 먼저 모으고, 그것을 앞의 것과 모으세요. 반씩 모으는 카드를 두 번 씁니다."
         "add_assoc로 a + (b + c)로 묶습니다. h2와 h3을 abs_add_le_halves에 넣고, h1과 그 결과를 다시 abs_add_le_halves에 넣으면 목표입니다."
         "rw [add_assoc], have h4 := abs_add_le_halves h2 h3, have h5 := abs_add_le_halves h1 h4, exact h5"
  theorem abs_add_le_three (a b c e t : R) (h1 : abs a ≤ e * half * t) (h2 : abs b ≤ e * half * half * t) (h3 : abs c ≤ e * half * half * t) : abs (a + b + c) ≤ e * t := by
    rw [add_assoc]
    have h4 := abs_add_le_halves h2 h3
    have h5 := abs_add_le_halves h1 h4
    exact h5

Stage "der.15" "곱의 오차를 세 조각으로" theorem par: 12
  teaches: "x * y - a * b - (m * b + a * n) * t를 (x - a - m * t) * y + m * t * (y - b) + a * (y - b - n * t)로 나눈다"
  hints: "곱의 미분의 열쇠입니다. f x * g x의 오차를 세 조각으로 나눕니다. f의 오차에 g x를 곱한 것, m * t에 g의 변화를 곱한 것, f a에 g의 오차를 곱한 것입니다. 오른쪽을 펼쳐서 왼쪽과 같아지는 것을 보이세요. 가운데의 m * t * y가 사라집니다."
         "오른쪽을 sub_mul, mul_sub로 펼치고 sub_add_sub로 m * t * y를 지웁니다. 마지막 조각을 mul_sub로 펼치고 add_sub_add_comm을 거꾸로 써서 뺄 것끼리 모읍니다. 왼쪽은 mul_sub_mul과 add_mul로 펼칩니다. 남은 차이는 곱하는 순서뿐이라 mul_assoc와 mul_comm으로 맞춥니다."
         "rw [sub_mul], rw [mul_sub], rw [sub_add_sub], rw [mul_sub], rw [← add_sub_add_comm], rw [mul_sub_mul], rw [add_mul], rw [← mul_assoc], rw [mul_assoc m t b], rw [mul_comm t b], rw [← mul_assoc], rfl"
  theorem mul_der_split (x y a b m n t : R) : x * y - a * b - (m * b + a * n) * t = (x - a - m * t) * y + m * t * (y - b) + a * (y - b - n * t) := by
    rw [sub_mul]
    rw [mul_sub]
    rw [sub_add_sub]
    rw [mul_sub]
    rw [← add_sub_add_comm]
    rw [mul_sub_mul]
    rw [add_mul]
    rw [← mul_assoc]
    rw [mul_assoc m t b]
    rw [mul_comm t b]
    rw [← mul_assoc]
    rfl

Stage "der.16" "갇힌 수를 곱한 오차" theorem par: 13
  teaches: "abs u ≤ e * b⁻¹ * t이고 abs y < b이면 abs (u * y) ≤ e * t다. 첫째 조각을 가둔다"
  hints: "첫째 조각은 f의 오차에 g x를 곱한 것입니다. g x의 크기가 b보다 작다면, 오차를 e를 b로 나눈 만큼으로 받아 두면 됩니다. abs y가 0 이상이니 b는 양수입니다. 부등식 둘을 곱하고 b⁻¹과 b를 만나게 하세요."
         "abs_mul로 나눕니다. abs_nonneg에 y를 넣고 hy와 lt_of_le_of_lt로 이어 0 < b를 얻습니다. hy를 le_of_lt로 바꾸고, abs_nonneg에 u를 넣은 것, 0 < b를 le_of_lt로 바꾼 것과 함께 mul_le_mul에 넣습니다. 오른쪽을 mul_assoc, mul_comm, mul_assoc 거꾸로로 b를 역수 옆에 붙이고 inv_mul_cancel_right의 등식으로 줄입니다."
         "rw [abs_mul], have h := abs_nonneg y, have h2 := lt_of_le_of_lt h hy, apply le_of_lt at hy, have h3 := abs_nonneg u, have h4 := le_of_lt h2, have h5 := mul_le_mul hu hy h3 h4, rw [mul_assoc (e * b⁻¹) t b] at h5, rw [mul_comm t b] at h5, rw [← mul_assoc] at h5, have h6 := inv_mul_cancel_right h2 e, rw [h6] at h5, exact h5"
  theorem abs_mul_le_of_bound (u y e b t : R) (hu : abs u ≤ e * b⁻¹ * t) (hy : abs y < b) : abs (u * y) ≤ e * t := by
    rw [abs_mul]
    have h := abs_nonneg y
    have h2 := lt_of_le_of_lt h hy
    apply le_of_lt at hy
    have h3 := abs_nonneg u
    have h4 := le_of_lt h2
    have h5 := mul_le_mul hu hy h3 h4
    rw [mul_assoc (e * b⁻¹) t b] at h5
    rw [mul_comm t b] at h5
    rw [← mul_assoc] at h5
    have h6 := inv_mul_cancel_right h2 e
    rw [h6] at h5
    exact h5

Stage "der.17" "연습: 작은 변화를 곱한 것" practice par: 8
  teaches: "abs d < e * (abs m + 1)⁻¹이면 abs (m * t * d) ≤ e * abs t다. 둘째 조각을 가둔다"
  hints: "둘째 조각은 m * t에 g의 변화 d를 곱한 것입니다. d가 e를 abs m + 1로 나눈 수보다 작으면 됩니다. t * d의 크기를 먼저 가두고 상수배의 오차 카드에 넣으세요."
         "mul_assoc로 m * (t * d)로 묶습니다. hd를 le_of_lt로 바꾸고, abs_nonneg에 t를 넣은 것과 mul_le_mul_left에 넣습니다. abs_mul을 거꾸로 써서 왼쪽을 abs (t * d)로 묶고, 오른쪽은 mul_comm으로 뒤집습니다. abs_smul_le에 h, h2, h3을 넣으면 목표입니다."
         "rw [mul_assoc], apply le_of_lt at hd, have h2 := abs_nonneg t, have h3 := mul_le_mul_left h2 hd, rw [← abs_mul] at h3, rw [mul_comm (abs t) (e * (abs m + 1)⁻¹)] at h3, have h4 := abs_smul_le h h2 h3, exact h4"
  theorem abs_mul_mul_le (m t d e : R) (h : 0 < e) (hd : abs d < e * (abs m + 1)⁻¹) : abs (m * t * d) ≤ e * abs t := by
    rw [mul_assoc]
    apply le_of_lt at hd
    have h2 := abs_nonneg t
    have h3 := mul_le_mul_left h2 hd
    rw [← abs_mul] at h3
    rw [mul_comm (abs t) (e * (abs m + 1)⁻¹)] at h3
    have h4 := abs_smul_le h h2 h3
    exact h4

Stage "der.18" "보스: 곱의 미분" boss par: 54
  teaches: "f의 미분계수가 m이고 g의 미분계수가 n이면 f * g의 미분계수는 m * g a + f a * n이다. d 넷을 얻어 맞춘다"
  hints: "이 월드의 목표입니다. 필요한 것은 넷입니다. f의 오차(e의 반을 abs (g a) + 1로 나눠 건넵니다. 나눈 수가 양수라는 것은 scale_pos가 줍니다), g x의 크기가 abs (g a) + 1보다 작다는 것, g의 변화가 작다는 것, g의 오차입니다. 가운데 둘은 g가 연속이라는 데서 나옵니다(der_cont와 cont_near). d 넷은 exists_lt_three와 exists_lt_both로 맞추고, 세 조각은 앞 판들의 카드로 하나씩 가둔 뒤 모읍니다. 길지만 걸음마다 해 본 것입니다."
         "먼저 der_cont에 hg를 넣어 둡니다. 정의 셋을 풀고 intro 둘. mul_half_pos를 두 번 써서 e의 반과 반의 반을 만듭니다. scale_pos에 h3과 수 g a를 넣어 만든 양수에 hf를 댑니다. zero_lt_one과 h를 cont_near에 넣습니다. scale_pos에 h4와 수 m을 넣어 만든 양수와 h를 cont_near에 넣습니다. scale_pos에 h4와 수 f a를 넣어 만든 양수에 hg를 댑니다. obtain 넷, cases 넷, exists_lt_three에 hc, hd, hp, 다시 exists_lt_both에 hr, hq를 넣고 use t, constructor, exact ht, intro 둘. h15를 갈라 네 범위 안이라는 것을 얻고 h9, h10, h11, h12를 댑니다. h17은 abs_lt_add_of_sub로 abs (g x) < abs (g a) + 1로 바꿉니다. 첫째 조각은 abs_mul_le_of_bound에 h15와 h17, 둘째는 abs_mul_mul_le에 h4, h18과 수 x - a, 셋째는 abs_nonneg에 x - a를 넣은 것과 함께 abs_smul_le에 h4, h21, h16을 넣어 가둡니다. 셋을 abs_add_le_three에 넣고, 목표를 hs 둘과 mul_der_split으로 바꾸면 같습니다."
         "have h := der_cont hg, rw [der_def], rw [der_def] at hf, rw [der_def] at hg, intro, intro, have h3 := mul_half_pos h2, have h4 := mul_half_pos h3, have h5 := scale_pos h3 (g a), apply hf at h5, have h6 := zero_lt_one, have h7 := cont_near h h6, have h8 := scale_pos h4 m, have h9 := cont_near h h8, have h10 := scale_pos h4 (f a), apply hg at h10, obtain h5, obtain h7, obtain h9, obtain h10, cases hc, cases hd, cases hp, cases hq, have h13 := exists_lt_three hc hd hp, obtain h13, cases hr, have h14 := exists_lt_both hr hq, obtain h14, cases ht, use t, constructor, exact ht, intro, intro, apply h14 at h15, cases h15, apply h13 at h15, cases h15, cases h17, apply h9 at h15, apply h10 at h17, apply h11 at h18, apply h12 at h16, apply abs_lt_add_of_sub at h17, have h19 := abs_mul_le_of_bound h15 h17, have h20 := abs_mul_mul_le h4 h18 (x - a), have h21 := abs_nonneg (x - a), have h22 := abs_smul_le h4 h21 h16, have h23 := abs_add_le_three h19 h20 h22, rw [hs], rw [hs], rw [mul_der_split], exact h23"
  unlocks: ["deriv"]
  theorem der_mul (f g s : R → R) (a m n : R) (hf : Der f a m) (hg : Der g a n) (hs : ∀ x, s x = f x * g x) : Der s a (m * g a + f a * n) := by
    have h := der_cont hg
    rw [der_def]
    rw [der_def] at hf
    rw [der_def] at hg
    intro
    intro
    have h3 := mul_half_pos h2
    have h4 := mul_half_pos h3
    have h5 := scale_pos h3 (g a)
    apply hf at h5
    have h6 := zero_lt_one
    have h7 := cont_near h h6
    have h8 := scale_pos h4 m
    have h9 := cont_near h h8
    have h10 := scale_pos h4 (f a)
    apply hg at h10
    obtain h5
    obtain h7
    obtain h9
    obtain h10
    cases hc
    cases hd
    cases hp
    cases hq
    have h13 := exists_lt_three hc hd hp
    obtain h13
    cases hr
    have h14 := exists_lt_both hr hq
    obtain h14
    cases ht
    use t
    constructor
    exact ht
    intro
    intro
    apply h14 at h15
    cases h15
    apply h13 at h15
    cases h15
    cases h17
    apply h9 at h15
    apply h10 at h17
    apply h11 at h18
    apply h12 at h16
    apply abs_lt_add_of_sub at h17
    have h19 := abs_mul_le_of_bound h15 h17
    have h20 := abs_mul_mul_le h4 h18 (x - a)
    have h21 := abs_nonneg (x - a)
    have h22 := abs_smul_le h4 h21 h16
    have h23 := abs_add_le_three h19 h20 h22
    rw [hs]
    rw [hs]
    rw [mul_der_split]
    exact h23

Stage "der.c1" "도전: 카드로 다항식 미분하기" challenge par: 4 difficulty: 1
  teaches: "카드를 이어 x * x + c의 미분계수를 구한다. 정의를 풀지 않아도 된다"
  hints: "g는 제곱 함수, u는 언제나 c를 내놓는 함수, s는 둘의 합입니다. 정의를 풀 필요가 없습니다. 미분 카드 셋을 이으세요."
         "der_sq에 hg와 a, der_const에 hu와 a를 넣고, 두 결과와 hs를 der_add에 넣으면 목표입니다."
         "have h := der_sq hg a, have h2 := der_const hu a, have h3 := der_add h h2 hs, exact h3"
  no_card
  theorem der_poly (g u s : R → R) (a c : R) (hg : ∀ x, g x = x * x) (hu : ∀ x, u x = c) (hs : ∀ x, s x = g x + u x) : Der s a (a + a + 0) := by
    have h := der_sq hg a
    have h2 := der_const hu a
    have h3 := der_add h h2 hs
    exact h3

Stage "der.c2" "도전: 곱의 미분으로 제곱 미분하기" challenge par: 3 difficulty: 1
  teaches: "x * x를 x와 x의 곱으로 보고 곱의 미분 카드로 미분계수를 구한다"
  hints: "g는 받은 수를 그대로 내놓고 f는 그것을 두 번 곱합니다. 곱의 미분 카드에 같은 미분을 두 번 넣으세요. 답은 1 * g a + g a * 1의 모양으로 나옵니다."
         "der_id에 hg와 a를 넣고, 그 가정을 두 번과 hf를 der_mul에 넣으면 목표입니다."
         "have h := der_id hg a, have h2 := der_mul h h hf, exact h2"
  no_card
  theorem der_sq_cards (f g : R → R) (a : R) (hg : ∀ x, g x = x) (hf : ∀ x, f x = g x * g x) : Der f a (1 * g a + g a * 1) := by
    have h := der_id hg a
    have h2 := der_mul h h hf
    exact h2

Stage "der.c3" "도전: 세제곱의 미분" challenge par: 4 difficulty: 2
  teaches: "x * x * x를 제곱과 x의 곱으로 보고 곱의 미분 카드를 두 번 쓴다"
  hints: "g는 받은 수를 그대로, u는 g를 두 번 곱한 것, f는 u에 g를 곱한 것입니다. 곱의 미분 카드를 두 번 쓰세요. 먼저 u, 그다음 f입니다."
         "der_id에 hg와 a를 넣습니다. 그 가정 둘과 hu를 der_mul에 넣어 u의 미분을 얻고, 그것과 g의 미분, hf를 다시 der_mul에 넣으면 목표입니다."
         "have h := der_id hg a, have h2 := der_mul h h hu, have h3 := der_mul h2 h hf, exact h3"
  no_card
  theorem der_cube (f g u : R → R) (a : R) (hg : ∀ x, g x = x) (hu : ∀ x, u x = g x * g x) (hf : ∀ x, f x = u x * g x) : Der f a ((1 * g a + g a * 1) * g a + u a * 1) := by
    have h := der_id hg a
    have h2 := der_mul h h hu
    have h3 := der_mul h2 h hf
    exact h3

end Rng

namespace Garden

def World.der : WorldData where
  id := "der"
  name := "미분의 정의"
  requires := List.cons "cont.14" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" <| List.cons "g" <| List.cons "s" List.nil
  stages := List.cons Stage.«der.1» <|
    List.cons Stage.«der.2» <|
    List.cons Stage.«der.3» <|
    List.cons Stage.«der.4» <|
    List.cons Stage.«der.5» <|
    List.cons Stage.«der.6» <|
    List.cons Stage.«der.7» <|
    List.cons Stage.«der.8» <|
    List.cons Stage.«der.9» <|
    List.cons Stage.«der.10» <|
    List.cons Stage.«der.11» <|
    List.cons Stage.«der.12» <|
    List.cons Stage.«der.13» <|
    List.cons Stage.«der.14» <|
    List.cons Stage.«der.15» <|
    List.cons Stage.«der.16» <|
    List.cons Stage.«der.17» <|
    List.cons Stage.«der.18» <|
    List.cons Stage.«der.c1» <|
    List.cons Stage.«der.c2» <|
    List.cons Stage.«der.c3» List.nil

end Garden
