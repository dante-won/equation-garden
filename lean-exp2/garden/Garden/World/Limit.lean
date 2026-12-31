module

prelude
public import Garden.World.Real
import Garden.StageCmd
import Garden.Tactic

/-!
# 실수 나무의 둘째 묶음: 극한(본줄기 12, 도전 2), 극한의 법칙(본줄기 12, 도전 2)

절댓값 월드의 보스가 연다. 함수는 판마다 글자 `f g s : R → R` 로 오고, 함수에 대해 아는 것은 그 판의 가정뿐이다.
그래서 여기서 얻는 카드는 어떤 함수에나 쓸 수 있다. 함수를 값으로 적을 일은 없다: 카드에 넣는 가정이 함수를 정한다.

극한은 정의 하나다. `Lim f a L` 은 "모든 양수 `e` 에 대해 양수 `d` 가 있어서, `a` 가 아닌 `x` 가 `a` 에서 `d` 안쪽이면
`f x` 가 `L` 에서 `e` 안쪽"이라는 문장의 줄임말이고, 정의 카드 `lim_def` 가 그것을 푼다. 새 규칙 카드는 없다.
합의 극한, 극한의 유일성, 샌드위치 정리까지 모두 판에서 증명해 얻는다. 곱의 극한은 다음 묶음에 둔다(`docs/REAL-TREE-DESIGN.md`).

합친 함수는 이름으로 적는다: `s` 가 `f + g` 라는 것은 가정 `hs : ∀ x, s x = f x + g x` 가 말한다.
-/

public section

namespace Rng

/-- The limit of `f` at `a` is `L`. Not reducible: the board shows `Lim f a L` until the card `lim_def` opens it. -/
@[expose] def Lim (f : R → R) (a L : R) : Prop :=
  ∀ e, 0 < e → ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → abs (f x - L) < e

/-! ## Definition card -/

theorem lim_def (f : R → R) (a L : R) :
    Lim f a L ↔ ∀ e, 0 < e → ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → abs (f x - L) < e := Iff.rfl

/- From here on `Lim` stays closed: a card that ends in `Lim s a L` has no slot for `0 < e`. -/
attribute [irreducible] Lim

Stage "limit.1" "극한" theorem par: 4
  teaches: "새 낱말 Lim f a L과 정의 카드 lim_def: x가 a에 가까워지면 f x가 L에 가까워진다. 정의를 풀고 양수 하나를 넣어 본다"
  cards: [lim_def]
  hints: "새 월드입니다. f는 수를 받아 수를 내놓는 함수입니다. Lim f a L은 x가 a에 가까워질 때 f x가 L에 가까워진다는 말이고, L을 f의 a에서의 극한이라고 합니다. 정확한 뜻은 정의 카드 lim_def에 있습니다. 어떤 양수 e를 받아도, x가 a에서 d 안쪽이면 f x가 L에서 e 안쪽이 되는 양수 d가 있다는 것입니다. 정의를 풀어서 e 자리에 1을 넣어 보세요."
         "lim_def를 hf에 써서 풉니다. have에 zero_lt_one을 올려 0 < 1을 꺼내고, apply에 hf를 올려 그 가정에 대면 e가 1인 문장이 됩니다. 그대로 내밀면 됩니다."
         "rw [lim_def] at hf, have h := zero_lt_one, apply hf at h, exact h"
  no_card
  theorem lim_use (f : R → R) (a L : R) (hf : Lim f a L) : ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → abs (f x - L) < 1 := by
    rw [lim_def] at hf
    have h := zero_lt_one
    apply hf at h
    exact h

Stage "limit.2" "상수 함수의 극한" theorem par: 13
  teaches: "극한을 보이는 길: e를 받고, d를 내놓고, x를 받아 거리를 잰다. 늘 c인 함수의 극한은 c다"
  hints: "f가 늘 c를 내놓으면 어디에서든 극한은 c입니다. 극한을 보일 때는 늘 같은 길을 갑니다. 정의를 풀고, intro로 e와 0 < e를 받고, use로 d를 내놓고, constructor로 나눕니다. 이 함수는 f x와 c의 거리가 늘 0이므로 d는 아무 양수나 됩니다."
         "lim_def로 목표를 풀고 intro를 두 번 합니다. use로 1을 내놓고 constructor로 나눈 뒤 0 < 1은 zero_lt_one으로 닫습니다. intro를 세 번 해서 x와 가정들을 받고, hf로 f x를 c로 바꾸면 abs (c - c) < e가 남습니다. sub_self와 abs_zero로 0 < e가 되고, 이것이 h입니다."
         "rw [lim_def], intro, intro, use 1, constructor, exact zero_lt_one, intro, intro, intro, rw [hf], rw [sub_self], rw [abs_zero], exact h"
  theorem lim_const (f : R → R) (a c : R) (hf : ∀ x, f x = c) : Lim f a c := by
    rw [lim_def]
    intro
    intro
    use 1
    constructor
    exact zero_lt_one
    intro
    intro
    intro
    rw [hf]
    rw [sub_self]
    rw [abs_zero]
    exact h

Stage "limit.3" "연습: 그대로 내놓는 함수" practice par: 11
  teaches: "f x = x이면 a에서의 극한은 a다. d로 e를 그대로 내놓는다"
  hints: "받은 수를 그대로 내놓는 함수입니다. x가 a에 가까워지면 f x도 a에 가까워집니다. f x와 a의 거리가 x와 a의 거리와 같으니, d로 e를 그대로 내놓으면 됩니다."
         "lim_def로 풀고 intro를 두 번 한 뒤 use로 e를 내놓습니다. constructor로 나누고 0 < e는 h로 닫습니다. intro를 세 번 하고 hf로 f x를 x로 바꾸면 마지막에 받은 가정이 곧 목표입니다."
         "rw [lim_def], intro, intro, use e, constructor, exact h, intro, intro, intro, rw [hf], exact h3"
  theorem lim_id (f : R → R) (a : R) (hf : ∀ x, f x = x) : Lim f a a := by
    rw [lim_def]
    intro
    intro
    use e
    constructor
    exact h
    intro
    intro
    intro
    rw [hf]
    exact h3

Stage "limit.4" "같은 수를 더한 둘의 차" theorem par: 7
  teaches: "a + c - (b + c) = a - b. 뒤에 같은 수를 더한 둘의 차는 그대로다"
  hints: "두 수에 같은 수를 더해도 둘의 차는 달라지지 않습니다. 다음 판에서 쓸 카드입니다. 빼기를 더하기와 반대수로 풀어서 c와 -c를 만나게 하세요."
         "sub_def로 빼기를 풀고 neg_add_distrib로 -(b + c)를 -b + -c로 나눕니다. add_comm으로 -c + -b로 바꾸고 add_assoc을 거꾸로 써서 앞으로 묶으면 a + c + -c + -b입니다. add_neg_cancel_right로 c를 지우고 sub_def를 거꾸로 써서 a - b로 되돌립니다."
         "rw [sub_def], rw [neg_add_distrib], rw [add_comm (-b) (-c)], rw [← add_assoc], rw [add_neg_cancel_right], rw [← sub_def], rfl"
  theorem add_sub_add_right (a b c : R) : a + c - (b + c) = a - b := by
    rw [sub_def]
    rw [neg_add_distrib]
    rw [add_comm (-b) (-c)]
    rw [← add_assoc]
    rw [add_neg_cancel_right]
    rw [← sub_def]
    rfl

Stage "limit.5" "연습: 옮긴 함수" practice par: 12
  teaches: "f x = x + c이면 a에서의 극한은 a + c다. 앞 판의 카드로 거리를 줄인다"
  hints: "받은 수에 c를 더해 내놓는 함수입니다. x가 a에 가까워지면 f x는 a + c에 가까워집니다. f x와 a + c의 차는 앞 판의 카드로 x - a가 됩니다."
         "lim_def로 풀고 intro를 두 번 한 뒤 use로 e를 내놓습니다. constructor로 나누고 h로 앞쪽을 닫습니다. intro를 세 번 하고 hf로 바꾼 뒤 add_sub_add_right를 쓰면 마지막에 받은 가정이 곧 목표입니다."
         "rw [lim_def], intro, intro, use e, constructor, exact h, intro, intro, intro, rw [hf], rw [add_sub_add_right], exact h3"
  no_card
  theorem lim_shift (f : R → R) (a c : R) (hf : ∀ x, f x = x + c) : Lim f a (a + c) := by
    rw [lim_def]
    intro
    intro
    use e
    constructor
    exact h
    intro
    intro
    intro
    rw [hf]
    rw [add_sub_add_right]
    exact h3

Stage "limit.6" "거리로 누르기" theorem par: 12
  teaches: "f x와 L의 거리가 x와 a의 거리 이하이면 극한은 L이다. 가정 hf에 x를 넣어 꺼낸다"
  hints: "f x가 L에서 떨어진 거리가 x가 a에서 떨어진 거리보다 크지 않다고 합니다. 그러면 x가 a에 가까워질 때 f x도 L에 가까워질 수밖에 없습니다. 이번에도 d는 e입니다. hf는 모든 x에 대한 문장이므로, have에 올리고 x를 넣어 지금의 x에 대한 것을 꺼내세요."
         "lim_def로 풀고 intro 둘, use e, constructor, exact h, intro 셋까지는 앞 판과 같습니다. have에 hf를 올리고 x를 넣으면 abs (f x - L) ≤ abs (x - a)가 생깁니다. lt_of_le_of_lt에 그것과 h3을 넣으면 목표가 나옵니다."
         "rw [lim_def], intro, intro, use e, constructor, exact h, intro, intro, intro, have h4 := hf x, have h5 := lt_of_le_of_lt h4 h3, exact h5"
  theorem lim_of_le (f : R → R) (a L : R) (hf : ∀ x, abs (f x - L) ≤ abs (x - a)) : Lim f a L := by
    rw [lim_def]
    intro
    intro
    use e
    constructor
    exact h
    intro
    intro
    intro
    have h4 := hf x
    have h5 := lt_of_le_of_lt h4 h3
    exact h5

Stage "limit.7" "다른 점에서 같은 함수" theorem par: 17
  teaches: "가정으로 받은 극한을 쓰는 길: e를 대고, obtain으로 d를 꺼내고, cases로 나눈다. a가 아닌 곳에서 같은 두 함수는 극한이 같다"
  tactics: ["obtain", "cases_and"]
  hints: "이번에는 극한을 가정으로 받았습니다. g는 a가 아닌 곳에서 f와 같습니다. 정의에 x ≠ a가 들어 있는 까닭이 여기에 있습니다. 극한은 a 바로 그 자리의 값을 보지 않습니다. 가정의 극한은 이렇게 씁니다. 받은 0 < e에 hf를 대면 그런 d가 있다는 문장이 되고, obtain으로 그 수를 꺼내고, cases로 그리고를 나눕니다."
         "두 곳의 정의를 풀고 intro를 두 번 합니다. apply에 hf를 올려 h에 댄 뒤 obtain h로 c와 hc를 꺼내고 cases hc로 나눕니다. use로 c를 내놓고 constructor, exact hc. intro를 세 번 한 뒤, have에 hg를 올리고 h2를 넣어 g x = f x를 꺼내 목표를 바꿉니다. have에 h를 올리고 h2와 h3을 넣으면 목표가 나옵니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, intro, have h4 := hg h2, rw [h4], have h5 := h h2 h3, exact h5"
  theorem lim_congr (f g : R → R) (a L : R) (hf : Lim f a L) (hg : ∀ x, x ≠ a → g x = f x) : Lim g a L := by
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
    have h4 := hg h2
    rw [h4]
    have h5 := h h2 h3
    exact h5

Stage "limit.8" "연습: 반대수끼리의 차" practice par: 4
  teaches: "-a - -b = -(a - b)"
  hints: "반대수 둘의 차는 차의 반대수입니다. 다음 판에서 쓸 카드입니다. 빼기를 풀어 양쪽을 같은 모양으로 만드세요."
         "sub_def를 두 번 쓰면 양쪽의 빼기가 모두 풀립니다. neg_add_distrib로 오른쪽의 -(a + -b)를 나누면 양변이 일치합니다."
         "rw [sub_def], rw [sub_def], rw [neg_add_distrib], rfl"
  theorem neg_sub_neg (a b : R) : -a - -b = -(a - b) := by
    rw [sub_def]
    rw [sub_def]
    rw [neg_add_distrib]
    rfl

Stage "limit.9" "반대 함수의 극한" theorem par: 18
  teaches: "f의 극한이 L이면 -f의 극한은 -L이다. 받은 e를 그대로 f에게 넘긴다"
  hints: "g가 f의 값에 반대수를 붙여 내놓으면 극한도 반대수가 됩니다. -f x와 -L의 거리는 f x와 L의 거리와 같기 때문입니다. 받은 e를 hf에 그대로 넘겨서 d를 얻고, 그 d를 내놓으세요."
         "앞앞 판처럼 정의를 풀고, intro 둘, hf를 h에 대고, obtain h, cases hc, use c, constructor, exact hc, intro 셋까지 갑니다. hg로 g x를 바꾸고 neg_sub_neg와 abs_neg를 쓰면 목표가 abs (f x - L) < e가 됩니다. have에 h를 올리고 h2와 h3을 넣으면 그것이 나옵니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, intro, rw [hg], rw [neg_sub_neg], rw [abs_neg], have h4 := h h2 h3, exact h4"
  theorem lim_neg (f g : R → R) (a L : R) (hf : Lim f a L) (hg : ∀ x, g x = -f x) : Lim g a (-L) := by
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
    rw [hg]
    rw [neg_sub_neg]
    rw [abs_neg]
    have h4 := h h2 h3
    exact h4

Stage "limit.10" "가까우면 크기도 비슷하다" theorem par: 6
  teaches: "abs (a - b) < e이면 abs a < abs b + e. 삼각부등식에 a - b와 b를 넣는다"
  hints: "a가 b에서 e 안쪽에 있으면 a의 절댓값은 b의 절댓값에 e를 더한 것보다 작습니다. a는 (a - b) + b입니다. 삼각부등식에 이 둘을 넣어 보세요."
         "have에 abs_add를 올리고 a - b와 b를 넣은 뒤 sub_add_cancel로 왼쪽을 abs a로 줄입니다. have에 add_lt_add_right를 올리고 h와 abs b를 넣으면 abs (a - b) + abs b < e + abs b가 생깁니다. lt_of_le_of_lt로 둘을 잇고, 목표에 add_comm을 써서 모양을 맞춘 뒤 내밉니다."
         "have h2 := abs_add (a - b) b, rw [sub_add_cancel] at h2, have h3 := add_lt_add_right h (abs b), have h4 := lt_of_le_of_lt h2 h3, rw [add_comm], exact h4"
  theorem abs_lt_add_of_sub (a b e : R) (h : abs (a - b) < e) : abs a < abs b + e := by
    have h2 := abs_add (a - b) b
    rw [sub_add_cancel] at h2
    have h3 := add_lt_add_right h (abs b)
    have h4 := lt_of_le_of_lt h2 h3
    rw [add_comm]
    exact h4

Stage "limit.11" "극한이 있으면 근처에서 갇힌다" theorem par: 14
  teaches: "극한이 있는 함수는 a 근처에서 크기가 abs L + 1을 넘지 않는다. e로 1을 고른다"
  hints: "f의 극한이 L이면 a 근처에서 f x는 L 가까이에 머뭅니다. 그러니 그 크기가 한없이 커질 수 없습니다. e를 내가 고를 차례입니다. 1을 고르고, 앞 판의 카드로 마무리하세요."
         "hf의 정의를 풀고, zero_lt_one을 꺼내 hf를 대면 d가 있다는 문장이 됩니다. obtain h, cases hc, use c, constructor, exact hc, intro 셋. have에 h를 올리고 h2와 h3을 넣으면 abs (f x - L) < 1이 나오고, abs_lt_add_of_sub를 대면 목표가 됩니다."
         "rw [lim_def] at hf, have h := zero_lt_one, apply hf at h, obtain h, cases hc, use c, constructor, exact hc, intro, intro, intro, have h4 := h h2 h3, apply abs_lt_add_of_sub at h4, exact h4"
  theorem lim_bound (f : R → R) (a L : R) (hf : Lim f a L) : ∃ d, 0 < d ∧ ∀ x, x ≠ a → abs (x - a) < d → abs (f x) < abs L + 1 := by
    rw [lim_def] at hf
    have h := zero_lt_one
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
    apply abs_lt_add_of_sub at h4
    exact h4

Stage "limit.12" "보스: 양수를 곱한 함수" boss par: 29
  teaches: "f의 극한이 L이면 k * f의 극한은 k * L이다(k는 양수). f에게는 e * k⁻¹를 넘긴다"
  hints: "g가 f의 값에 양수 k를 곱해 내놓습니다. k * f x와 k * L의 거리는 f x와 L의 거리의 k배입니다. 그러니 f에게 e를 그대로 넘기면 모자랍니다. e를 k로 나눈 e * k⁻¹를 넘기세요. 그것이 양수라는 것부터 만들어야 합니다."
         "정의를 풀고 intro 둘. inv_pos에 hk를 넣고 mul_pos에 h와 그것을 넣으면 0 < e * k⁻¹입니다. 거기에 hf를 대고 obtain, cases, use c, constructor, exact hc, intro 셋. hg로 바꾸고 mul_sub를 거꾸로 써서 k * (f x - L)로 묶은 뒤 abs_mul로 나눕니다. le_of_lt와 abs_of_nonneg로 abs k = k를 만들어 바꿉니다. h3에 가정 둘을 넣고, mul_lt_mul_left에 hk와 함께 넣으면 k * abs (f x - L) < k * (e * k⁻¹)입니다. mul_comm e, mul_assoc 거꾸로, mul_inv_of_pos, one_mul로 오른쪽을 e로 줄입니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, have h2 := inv_pos hk, have h3 := mul_pos h h2, apply hf at h3, obtain h3, cases hc, use c, constructor, exact hc, intro, intro, intro, rw [hg], rw [← mul_sub], rw [abs_mul], have h6 := le_of_lt hk, apply abs_of_nonneg at h6, rw [h6], have h7 := h3 h4 h5, have h8 := mul_lt_mul_left hk h7, rw [mul_comm e k⁻¹] at h8, rw [← mul_assoc] at h8, have h9 := mul_inv_of_pos hk, rw [h9] at h8, rw [one_mul] at h8, exact h8"
  unlocks: ["limlaw"]
  theorem lim_smul (f g : R → R) (a k L : R) (hk : 0 < k) (hf : Lim f a L) (hg : ∀ x, g x = k * f x) : Lim g a (k * L) := by
    rw [lim_def]
    rw [lim_def] at hf
    intro
    intro
    have h2 := inv_pos hk
    have h3 := mul_pos h h2
    apply hf at h3
    obtain h3
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    intro
    rw [hg]
    rw [← mul_sub]
    rw [abs_mul]
    have h6 := le_of_lt hk
    apply abs_of_nonneg at h6
    rw [h6]
    have h7 := h3 h4 h5
    have h8 := mul_lt_mul_left hk h7
    rw [mul_comm e k⁻¹] at h8
    rw [← mul_assoc] at h8
    have h9 := mul_inv_of_pos hk
    rw [h9] at h8
    rw [one_mul] at h8
    exact h8

Stage "limit.c1" "도전: 카드로 극한 구하기" challenge par: 3 difficulty: 1
  teaches: "극한 카드를 이어 쓴다. 정의를 풀지 않아도 된다"
  hints: "f는 받은 수를 그대로 내놓고 g는 거기에 반대수를 붙입니다. g의 a에서의 극한은 -a입니다. 이번에는 정의를 풀 필요가 없습니다. 앞에서 얻은 극한 카드 둘이면 됩니다."
         "have에 lim_id를 올리고 a와 hf를 넣으면 Lim f a a가 생깁니다. have에 lim_neg를 올리고 그것과 hg를 넣으면 목표가 나옵니다."
         "have h := lim_id hf a, have h2 := lim_neg h hg, exact h2"
  no_card
  theorem lim_neg_id (f g : R → R) (a : R) (hf : ∀ x, f x = x) (hg : ∀ x, g x = -f x) : Lim g a (-a) := by
    have h := lim_id hf a
    have h2 := lim_neg h hg
    exact h2

Stage "limit.c2" "도전: 뒤집어 옮긴 함수" challenge par: 18 difficulty: 2
  teaches: "f x = c - x이면 a에서의 극한은 c - a다. 차의 순서를 뒤집어 거리를 맞춘다"
  hints: "c에서 받은 수를 빼서 내놓는 함수입니다. x가 a에 가까워지면 f x는 c - a에 가까워집니다. c - x - (c - a)의 절댓값이 x - a의 절댓값과 같다는 것을 보이면 됩니다. 두 차의 순서를 뒤집어 반대수로 적고, 이 월드에서 얻은 카드 둘을 쓰세요."
         "use e와 intro 셋, hf로 바꾸기까지는 앞의 판들과 같습니다. neg_sub를 거꾸로 써서 c - x를 -(x - c)로, c - a를 -(a - c)로 바꿉니다. neg_sub_neg와 abs_neg로 바깥의 부호를 지우면 abs (x - c - (a - c))가 남습니다. sub_def로 두 차를 풀고 add_sub_add_right를 쓰면 abs (x - a)입니다."
         "rw [lim_def], intro, intro, use e, constructor, exact h, intro, intro, intro, rw [hf], rw [← neg_sub x c], rw [← neg_sub a c], rw [neg_sub_neg], rw [abs_neg], rw [sub_def x c], rw [sub_def a c], rw [add_sub_add_right], exact h3"
  no_card
  theorem lim_const_sub (f : R → R) (a c : R) (hf : ∀ x, f x = c - x) : Lim f a (c - a) := by
    rw [lim_def]
    intro
    intro
    use e
    constructor
    exact h
    intro
    intro
    intro
    rw [hf]
    rw [← neg_sub x c]
    rw [← neg_sub a c]
    rw [neg_sub_neg]
    rw [abs_neg]
    rw [sub_def x c]
    rw [sub_def a c]
    rw [add_sub_add_right]
    exact h3

Stage "limlaw.1" "합끼리의 차" theorem par: 10
  teaches: "a + b - (c + d) = a - c + (b - d). 합의 차를 차의 합으로 나눈다"
  hints: "합의 극한을 구하려면 f x + g x와 L + M의 차를 f 쪽의 차와 g 쪽의 차로 나눠야 합니다. 그 일을 하는 카드를 먼저 만듭니다. 빼기를 모두 풀고 가운데 둘의 자리를 바꾸세요."
         "sub_def를 세 번 쓰고 neg_add_distrib로 -(c + d)를 나눕니다. add_assoc을 두 번 써서 양쪽을 a + (…) 꼴로 만든 뒤, add_assoc을 거꾸로 써서 b와 -c를, 그리고 -c와 b를 묶습니다. add_comm으로 b + -c를 -c + b로 바꾸면 양변이 일치합니다."
         "rw [sub_def], rw [sub_def], rw [sub_def], rw [neg_add_distrib], rw [add_assoc], rw [add_assoc], rw [← add_assoc b (-c) (-d)], rw [← add_assoc (-c) b (-d)], rw [add_comm b (-c)], rfl"
  theorem add_sub_add_comm (a b c d : R) : a + b - (c + d) = a - c + (b - d) := by
    rw [sub_def]
    rw [sub_def]
    rw [sub_def]
    rw [neg_add_distrib]
    rw [add_assoc]
    rw [add_assoc]
    rw [← add_assoc b (-c) (-d)]
    rw [← add_assoc (-c) b (-d)]
    rw [add_comm b (-c)]
    rfl

Stage "limlaw.2" "삼각부등식으로 더하기" theorem par: 4
  teaches: "abs a < c이고 abs b < d이면 abs (a + b) < c + d"
  hints: "두 수의 절댓값이 각각 c, d보다 작으면 합의 절댓값은 c + d보다 작습니다. 삼각부등식과 부등식끼리 더하기를 이으면 됩니다."
         "have에 abs_add를 올리고 a와 b를 넣습니다. add_lt_add에 h1과 h2를 넣으면 abs a + abs b < c + d입니다. lt_of_le_of_lt로 둘을 이으면 목표가 나옵니다."
         "have h3 := abs_add a b, have h4 := add_lt_add h1 h2, have h5 := lt_of_le_of_lt h3 h4, exact h5"
  theorem abs_add_lt (a b c d : R) (h1 : abs a < c) (h2 : abs b < d) : abs (a + b) < c + d := by
    have h3 := abs_add a b
    have h4 := add_lt_add h1 h2
    have h5 := lt_of_le_of_lt h3 h4
    exact h5

Stage "limlaw.3" "연습: 반씩 모으기" practice par: 3
  teaches: "둘 다 e의 반보다 작으면 합은 e보다 작다"
  hints: "극한 둘을 더할 때 쓰는 요령입니다. 받은 e를 반씩 나눠 두 함수에 넘기면, 두 차가 각각 e의 반보다 작아지고 합은 e보다 작아집니다. 앞 판의 카드와 반 둘을 더하는 카드를 쓰세요."
         "have에 abs_add_lt를 올리고 h1과 h2를 넣으면 abs (a + b) < e * half + e * half입니다. half_add_half로 오른쪽을 e로 줄여 내밉니다."
         "have h3 := abs_add_lt h1 h2, rw [half_add_half] at h3, exact h3"
  theorem abs_add_lt_of_halves (a b e : R) (h1 : abs a < e * half) (h2 : abs b < e * half) : abs (a + b) < e := by
    have h3 := abs_add_lt h1 h2
    rw [half_add_half] at h3
    exact h3

Stage "limlaw.4" "합의 극한" theorem par: 29
  teaches: "f의 극한이 L이고 g의 극한이 M이면 f + g의 극한은 L + M이다. e를 반씩 넘기고, d 둘을 exists_lt_both로 한꺼번에 맞춘다"
  hints: "이 월드의 첫 큰 정리입니다. s가 f x + g x를 내놓으면 극한은 L + M입니다. 받은 e의 반을 f와 g에게 하나씩 넘기면 d가 둘 나옵니다. x가 두 d 모두의 안쪽에 있어야 하므로, 양수와 곱 월드의 카드 exists_lt_both로 둘 다보다 크지 않은 양수를 얻어 그것을 내놓습니다. 길지만 한 걸음씩은 모두 해 본 것입니다."
         "정의 셋을 풀고 intro 둘. mul_half_pos를 h에 대어 0 < e * half로 바꿉니다. have에 hf를 올리고 h를 넣은 뒤, hg는 h에 댑니다. obtain 둘, cases 둘로 c, d와 가정 넷을 얻습니다. exists_lt_both에 hc와 hd를 넣고 obtain, cases로 p를 얻습니다. use p, constructor, exact hp, intro 셋. h3을 h5에 대고 cases로 나누면 x가 c 안쪽이고 d 안쪽입니다. hs로 바꾸고 add_sub_add_comm으로 나눕니다. h와 h2에 가정들을 넣어 두 차를 얻고, abs_add_lt_of_halves에 넣으면 목표가 나옵니다."
         "rw [lim_def], rw [lim_def] at hf, rw [lim_def] at hg, intro, intro, apply mul_half_pos at h, have h2 := hf h, apply hg at h, obtain h2, obtain h, cases hc, cases hd, have h3 := exists_lt_both hc hd, obtain h3, cases hp, use p, constructor, exact hp, intro, intro, intro, apply h3 at h5, cases h5, rw [hs], rw [add_sub_add_comm], have h7 := h h4 h5, have h8 := h2 h4 h6, have h9 := abs_add_lt_of_halves h7 h8, exact h9"
  theorem lim_add (f g s : R → R) (a L M : R) (hf : Lim f a L) (hg : Lim g a M) (hs : ∀ x, s x = f x + g x) : Lim s a (L + M) := by
    rw [lim_def]
    rw [lim_def] at hf
    rw [lim_def] at hg
    intro
    intro
    apply mul_half_pos at h
    have h2 := hf h
    apply hg at h
    obtain h2
    obtain h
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
    rw [hs]
    rw [add_sub_add_comm]
    have h7 := h h4 h5
    have h8 := h2 h4 h6
    have h9 := abs_add_lt_of_halves h7 h8
    exact h9

Stage "limlaw.5" "연습: 0을 빼기" practice par: 4
  teaches: "a - 0 = a"
  hints: "극한이 0인 함수를 다루려면 f x - 0을 f x로 줄여야 합니다. 그 카드를 만듭니다."
         "sub_def로 풀면 a + -0입니다. neg_zero로 -0을 0으로, add_zero로 지웁니다."
         "rw [sub_def], rw [neg_zero], rw [add_zero], rfl"
  theorem sub_zero_right (a : R) : a - 0 = a := by
    rw [sub_def]
    rw [neg_zero]
    rw [add_zero]
    rfl

Stage "limlaw.6" "0 이상인 수끼리 곱하기" theorem par: 6
  teaches: "0 ≤ a < b이고 0 ≤ c < d이면 a * c < b * d. 가운데에 a * d를 둔다"
  hints: "양수와 곱 월드의 보스는 양수끼리의 부등식을 곱했습니다. 절댓값은 0일 수도 있으므로 0 이상인 수에 대한 카드가 필요합니다. 가운데에 a * d를 두세요. a * c ≤ a * d이고 a * d < b * d입니다."
         "le_of_lt로 c ≤ d를 만들고 mul_le_mul_left에 ha와 함께 넣으면 a * c ≤ a * d입니다. lt_of_le_of_lt에 hc와 h2를 넣어 0 < d를 만들고 mul_lt_mul_right에 h1과 함께 넣으면 a * d < b * d입니다. 둘을 lt_of_le_of_lt로 잇습니다."
         "have h3 := le_of_lt h2, have h4 := mul_le_mul_left ha h3, have h5 := lt_of_le_of_lt hc h2, have h6 := mul_lt_mul_right h5 h1, have h7 := lt_of_le_of_lt h4 h6, exact h7"
  theorem mul_lt_mul_of_nonneg (a b c d : R) (ha : 0 ≤ a) (h1 : a < b) (hc : 0 ≤ c) (h2 : c < d) : a * c < b * d := by
    have h3 := le_of_lt h2
    have h4 := mul_le_mul_left ha h3
    have h5 := lt_of_le_of_lt hc h2
    have h6 := mul_lt_mul_right h5 h1
    have h7 := lt_of_le_of_lt h4 h6
    exact h7

Stage "limlaw.7" "0으로 가는 함수와 갇힌 함수의 곱" theorem par: 30
  teaches: "f의 극한이 0이고 g의 크기가 M보다 작으면 f * g의 극한은 0이다. f에게 e * M⁻¹를 넘긴다"
  hints: "f x가 0에 가까워지고 g x의 크기는 늘 M보다 작습니다. 그러면 곱도 0에 가까워집니다. 곱의 크기는 abs (f x) * abs (g x)이고 뒤쪽이 M보다 작으므로, f에게는 e를 M으로 나눈 것을 넘기면 됩니다."
         "정의를 풀고 intro 둘. inv_pos와 mul_pos로 0 < e * M⁻¹를 만들어 hf를 대고 obtain, cases, use c, constructor, exact hc, intro 셋. h3에 가정 둘을 넣고 sub_zero_right로 줄이면 abs (f x) < e * M⁻¹입니다. 목표도 sub_zero_right, hs, abs_mul로 abs (f x) * abs (g x) < e로 바꿉니다. hg에 x를 넣고, abs_nonneg 둘을 꺼내 mul_lt_mul_of_nonneg에 넷을 넣습니다. 오른쪽은 mul_assoc, mul_comm M⁻¹, mul_inv_of_pos, mul_one으로 e가 됩니다."
         "rw [lim_def], rw [lim_def] at hf, intro, intro, have h2 := inv_pos hM, have h3 := mul_pos h h2, apply hf at h3, obtain h3, cases hc, use c, constructor, exact hc, intro, intro, intro, have h6 := h3 h4 h5, rw [sub_zero_right] at h6, rw [sub_zero_right], rw [hs], rw [abs_mul], have h7 := hg x, have h8 := abs_nonneg (f x), have h9 := abs_nonneg (g x), have h10 := mul_lt_mul_of_nonneg h8 h6 h9 h7, rw [mul_assoc] at h10, rw [mul_comm M⁻¹ M] at h10, have h11 := mul_inv_of_pos hM, rw [h11] at h10, rw [mul_one] at h10, exact h10"
  theorem lim_zero_mul (f g s : R → R) (a M : R) (hf : Lim f a 0) (hs : ∀ x, s x = f x * g x) (hM : 0 < M) (hg : ∀ x, abs (g x) < M) : Lim s a 0 := by
    rw [lim_def]
    rw [lim_def] at hf
    intro
    intro
    have h2 := inv_pos hM
    have h3 := mul_pos h h2
    apply hf at h3
    obtain h3
    cases hc
    use c
    constructor
    exact hc
    intro
    intro
    intro
    have h6 := h3 h4 h5
    rw [sub_zero_right] at h6
    rw [sub_zero_right]
    rw [hs]
    rw [abs_mul]
    have h7 := hg x
    have h8 := abs_nonneg (f x)
    have h9 := abs_nonneg (g x)
    have h10 := mul_lt_mul_of_nonneg h8 h6 h9 h7
    rw [mul_assoc] at h10
    rw [mul_comm M⁻¹ M] at h10
    have h11 := mul_inv_of_pos hM
    rw [h11] at h10
    rw [mul_one] at h10
    exact h10

Stage "limlaw.8" "연습: 작거나 같다도 뒤집힌다" practice par: 7
  teaches: "a ≤ b이면 -b ≤ -a"
  hints: "반대수를 붙이면 작다가 뒤집힌다는 것은 크기 비교 월드에서 보았습니다. 작거나 같다도 그렇습니다. ≤를 풀어 두 갈래로 나누세요."
         "le_def를 h에 써서 풀고 cases로 가릅니다. a < b인 갈래는 neg_lt_neg를 h에 대고 le_of_lt를 대면 목표가 됩니다. a = b인 갈래는 h로 목표를 바꾸면 -b ≤ -b이고 le_refl로 닫습니다."
         "rw [le_def] at h, cases h, apply neg_lt_neg at h, apply le_of_lt at h, exact h, rw [h], apply le_refl"
  theorem neg_le_neg (a b : R) (h : a ≤ b) : -b ≤ -a := by
    rw [le_def] at h
    cases h
    apply neg_lt_neg at h
    apply le_of_lt at h
    exact h
    rw [h]
    apply le_refl

Stage "limlaw.9" "한없이 가까우면 같다" theorem par: 16
  teaches: "두 수의 거리가 모든 양수보다 작으면 두 수는 같다. 거리가 양수이면 그 거리 자신을 e로 넣어 모순을 낸다"
  hints: "a와 b의 거리가 어떤 양수보다도 작다면 그 거리는 0이고 두 수는 같습니다. 거리 abs (a - b)는 0 이상입니다. 0보다 크다면 그 거리 자신을 e로 넣어 보세요. 0과 같다면 a - b가 0 이하이면서 0 이상임을 보이면 됩니다."
         "apply에 eq_of_sub_eq_zero를 올려 목표를 a - b = 0으로 바꿉니다. abs_nonneg (a - b)를 꺼내 le_def로 풀고 cases로 가릅니다. 0 < abs (a - b)인 갈래는 h를 대면 abs (a - b) < abs (a - b)가 되고 lt_irrefl과 contradiction으로 끝납니다. 0 = abs (a - b)인 갈래는 le_antisymm을 대어 둘로 나눕니다. 앞쪽은 h2로 0을 바꾸면 le_abs_self입니다. 뒤쪽은 neg_le_abs (a - b)를 꺼내 h2를 거꾸로 써서 -(a - b) ≤ 0으로 만들고, neg_le_neg를 댄 뒤 neg_zero와 neg_neg로 정리합니다."
         "apply eq_of_sub_eq_zero, have h2 := abs_nonneg (a - b), rw [le_def] at h2, cases h2, apply h at h2, apply lt_irrefl at h2, contradiction, apply le_antisymm, rw [h2], apply le_abs_self, have h3 := neg_le_abs (a - b), rw [← h2] at h3, apply neg_le_neg at h3, rw [neg_zero] at h3, rw [neg_neg] at h3, exact h3"
  theorem eq_of_abs_sub_lt (a b : R) (h : ∀ e, 0 < e → abs (a - b) < e) : a = b := by
    apply eq_of_sub_eq_zero
    have h2 := abs_nonneg (a - b)
    rw [le_def] at h2
    cases h2
    apply h at h2
    apply lt_irrefl at h2
    contradiction
    apply le_antisymm
    rw [h2]
    apply le_abs_self
    have h3 := neg_le_abs (a - b)
    rw [← h2] at h3
    apply neg_le_neg at h3
    rw [neg_zero] at h3
    rw [neg_neg] at h3
    exact h3

Stage "limlaw.10" "한 점에서 둘 다 가까우면" theorem par: 5
  teaches: "c가 a에서도 b에서도 e의 반 안쪽이면 a와 b는 e 안쪽이다"
  hints: "어떤 수 c가 a에도 b에도 가까우면 a와 b도 서로 가깝습니다. a - b는 (a - c) + (c - b)입니다. h1의 차를 뒤집어 a - c로 만들고 반씩 모으는 카드를 쓰세요."
         "h1에 neg_sub를 거꾸로 쓰고 abs_neg를 쓰면 abs (a - c) < e * half가 됩니다. abs_add_lt_of_halves에 h1과 h2를 넣고, sub_add_sub로 a - c + (c - b)를 a - b로 줄여 내밉니다."
         "rw [← neg_sub] at h1, rw [abs_neg] at h1, have h3 := abs_add_lt_of_halves h1 h2, rw [sub_add_sub] at h3, exact h3"
  theorem abs_sub_lt (a b c e : R) (h1 : abs (c - a) < e * half) (h2 : abs (c - b) < e * half) : abs (a - b) < e := by
    rw [← neg_sub] at h1
    rw [abs_neg] at h1
    have h3 := abs_add_lt_of_halves h1 h2
    rw [sub_add_sub] at h3
    exact h3

Stage "limlaw.11" "가까운 다른 점" theorem par: 15
  teaches: "a에서 d 안쪽에 a가 아닌 수가 있다. d * half + a를 내놓는다"
  hints: "극한의 정의는 a가 아닌 x만 봅니다. 그런 x가 a 가까이에 정말 있을까요? 있습니다. a에 d의 반을 더한 수입니다. 그것이 a와 다르다는 것과 a에서 d 안쪽이라는 것을 보이세요."
         "use로 d * half + a를 내놓고 mul_half_pos에 h를 넣어 0 < d * half를 꺼낸 뒤 constructor로 나눕니다. 앞쪽은 add_lt_add_right에 h2와 a를 넣고 zero_add로 줄이면 a < d * half + a이고, ne_of_gt를 대면 다르다는 문장이 됩니다. 뒤쪽은 add_sub_cancel로 abs (d * half) < d가 되고, le_of_lt와 abs_of_nonneg로 abs를 벗깁니다. add_lt_add_left에 h2와 d * half를 넣고 add_zero와 half_add_half로 정리하면 d * half < d입니다."
         "use (d * half) + a, have h2 := mul_half_pos h, constructor, have h3 := add_lt_add_right h2 a, rw [zero_add] at h3, apply ne_of_gt at h3, exact h3, rw [add_sub_cancel], have h3 := le_of_lt h2, apply abs_of_nonneg at h3, rw [h3], have h4 := add_lt_add_left h2 (d * half), rw [add_zero] at h4, rw [half_add_half] at h4, exact h4"
  theorem exists_near (a d : R) (h : 0 < d) : ∃ x, x ≠ a ∧ abs (x - a) < d := by
    use (d * half) + a
    have h2 := mul_half_pos h
    constructor
    have h3 := add_lt_add_right h2 a
    rw [zero_add] at h3
    apply ne_of_gt at h3
    exact h3
    rw [add_sub_cancel]
    have h3 := le_of_lt h2
    apply abs_of_nonneg at h3
    rw [h3]
    have h4 := add_lt_add_left h2 (d * half)
    rw [add_zero] at h4
    rw [half_add_half] at h4
    exact h4

Stage "limlaw.12" "보스: 극한은 하나뿐" boss par: 24
  teaches: "한 함수의 한 점에서의 극한은 하나다. 두 극한 모두에 가까운 점 하나를 잡아 두 극한의 거리를 e보다 작게 만든다"
  hints: "f의 a에서의 극한이 L이기도 하고 M이기도 하다면 L = M입니다. 앞의 카드들을 모을 차례입니다. L과 M의 거리가 모든 양수 e보다 작음을 보이면 됩니다. e의 반을 두 극한에 넘겨 d 둘을 얻고, 둘 다의 안쪽에 있는 a가 아닌 점 하나를 잡으세요. 그 점에서 f의 값은 L에도 M에도 e의 반 안쪽입니다."
         "apply에 eq_of_abs_sub_lt를 올리고 두 정의를 풀고 intro 둘. mul_half_pos를 h에 대고, h1에 h를 넣고, h2는 h에 댑니다. obtain 둘, cases 둘. exists_lt_both에 hc와 hd를 넣고 obtain, cases로 p를 얻습니다. exists_near에 a와 hp를 넣고 obtain, cases로 q를 얻습니다. h5를 h6에 대고 cases로 나눕니다. h3과 h4에 가정들을 넣어 두 거리를 얻고 abs_sub_lt에 넣으면 목표가 나옵니다."
         "apply eq_of_abs_sub_lt, rw [lim_def] at h1, rw [lim_def] at h2, intro, intro, apply mul_half_pos at h, have h3 := h1 h, apply h2 at h, obtain h3, obtain h, cases hc, cases hd, have h5 := exists_lt_both hc hd, obtain h5, cases hp, have h6 := exists_near hp a, obtain h6, cases hq, apply h5 at h6, cases h6, have h8 := h3 hq h6, have h9 := h4 hq h7, have h10 := abs_sub_lt h8 h9, exact h10"
  unlocks: ["limmul"]
  theorem lim_unique (f : R → R) (a L M : R) (h1 : Lim f a L) (h2 : Lim f a M) : L = M := by
    apply eq_of_abs_sub_lt
    rw [lim_def] at h1
    rw [lim_def] at h2
    intro
    intro
    apply mul_half_pos at h
    have h3 := h1 h
    apply h2 at h
    obtain h3
    obtain h
    cases hc
    cases hd
    have h5 := exists_lt_both hc hd
    obtain h5
    cases hp
    have h6 := exists_near hp a
    obtain h6
    cases hq
    apply h5 at h6
    cases h6
    have h8 := h3 hq h6
    have h9 := h4 hq h7
    have h10 := abs_sub_lt h8 h9
    exact h10

Stage "limlaw.c1" "도전: 카드로 차의 극한 구하기" challenge par: 3 difficulty: 1
  teaches: "극한 카드 둘을 이어 f - g의 극한을 구한다"
  hints: "u는 g의 값에 반대수를 붙이고 s는 f와 u를 더합니다. 곧 s는 f에서 g를 뺀 함수입니다. 정의를 풀 필요가 없습니다. 반대 함수의 카드와 합의 카드를 이으세요."
         "have에 lim_neg를 올리고 hg와 hu를 넣으면 Lim u a (-M)이 생깁니다. have에 lim_add를 올리고 hf, 그것, hs를 넣으면 목표가 나옵니다."
         "have h := lim_neg hg hu, have h2 := lim_add hf h hs, exact h2"
  no_card
  theorem lim_add_neg (f g u s : R → R) (a L M : R) (hf : Lim f a L) (hg : Lim g a M) (hu : ∀ x, u x = -g x) (hs : ∀ x, s x = f x + u x) : Lim s a (L + -M) := by
    have h := lim_neg hg hu
    have h2 := lim_add hf h hs
    exact h2

Stage "limlaw.c2" "도전: 샌드위치 정리" challenge par: 42 difficulty: 3
  teaches: "f ≤ g ≤ s이고 f와 s의 극한이 모두 L이면 g의 극한도 L이다"
  hints: "g가 f와 s 사이에 끼어 있고 양쪽이 같은 극한 L로 가면 g도 L로 갑니다. 아주 긴 판입니다. 받은 e를 f와 s에 그대로 넘겨 d 둘을 얻고 exists_lt_both로 맞춥니다. 그다음 abs_lt_of로 목표를 g x - L < e와 -(g x - L) < e로 나눕니다. 위쪽은 s가, 아래쪽은 f가 막아 줍니다."
         "정의 셋을 풀고 intro 둘. hf에 h를 넣고 hs는 h에 댑니다. obtain 둘, cases 둘, exists_lt_both, obtain, cases, use p, constructor, exact hp, intro 셋. h5를 h6에 대고 cases로 나눈 뒤 h3과 h4에 가정들을 넣어 두 거리를 얻습니다. abs_lt_of를 댑니다. 위쪽은 h2에 x를 넣고 add_le_add_right로 -L을 더한 뒤 sub_def를 거꾸로 두 번 써서 g x - L ≤ s x - L로 만듭니다. le_abs_self (s x - L)과 le_trans, lt_of_le_of_lt로 잇습니다. 아래쪽은 h1에 x를 넣고 같은 식으로 f x - L ≤ g x - L을 만든 뒤 neg_le_neg를 대고, neg_le_abs (f x - L)과 이어 닫습니다."
         "rw [lim_def], rw [lim_def] at hf, rw [lim_def] at hs, intro, intro, have h3 := hf h, apply hs at h, obtain h3, obtain h, cases hc, cases hd, have h5 := exists_lt_both hc hd, obtain h5, cases hp, use p, constructor, exact hp, intro, intro, intro, apply h5 at h6, cases h6, have h8 := h3 h h6, have h9 := h4 h h7, apply abs_lt_of, have h10 := h2 x, have h11 := add_le_add_right h10 (-L), rw [← sub_def] at h11, rw [← sub_def] at h11, have h12 := le_abs_self (s x - L), have h13 := le_trans h11 h12, have h14 := lt_of_le_of_lt h13 h9, exact h14, have h10 := h1 x, have h11 := add_le_add_right h10 (-L), rw [← sub_def] at h11, rw [← sub_def] at h11, apply neg_le_neg at h11, have h12 := neg_le_abs (f x - L), have h13 := le_trans h11 h12, have h14 := lt_of_le_of_lt h13 h8, exact h14"
  theorem lim_squeeze (f g s : R → R) (a L : R) (hf : Lim f a L) (hs : Lim s a L) (h1 : ∀ x, f x ≤ g x) (h2 : ∀ x, g x ≤ s x) : Lim g a L := by
    rw [lim_def]
    rw [lim_def] at hf
    rw [lim_def] at hs
    intro
    intro
    have h3 := hf h
    apply hs at h
    obtain h3
    obtain h
    cases hc
    cases hd
    have h5 := exists_lt_both hc hd
    obtain h5
    cases hp
    use p
    constructor
    exact hp
    intro
    intro
    intro
    apply h5 at h6
    cases h6
    have h8 := h3 h h6
    have h9 := h4 h h7
    apply abs_lt_of
    have h10 := h2 x
    have h11 := add_le_add_right h10 (-L)
    rw [← sub_def] at h11
    rw [← sub_def] at h11
    have h12 := le_abs_self (s x - L)
    have h13 := le_trans h11 h12
    have h14 := lt_of_le_of_lt h13 h9
    exact h14
    have h10 := h1 x
    have h11 := add_le_add_right h10 (-L)
    rw [← sub_def] at h11
    rw [← sub_def] at h11
    apply neg_le_neg at h11
    have h12 := neg_le_abs (f x - L)
    have h13 := le_trans h11 h12
    have h14 := lt_of_le_of_lt h13 h8
    exact h14

end Rng

namespace Garden

def World.limit : WorldData where
  id := "limit"
  name := "극한"
  requires := List.cons "abs.13" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" <| List.cons "g" <| List.cons "s" List.nil
  stages := List.cons Stage.«limit.1» <|
    List.cons Stage.«limit.2» <|
    List.cons Stage.«limit.3» <|
    List.cons Stage.«limit.4» <|
    List.cons Stage.«limit.5» <|
    List.cons Stage.«limit.6» <|
    List.cons Stage.«limit.7» <|
    List.cons Stage.«limit.8» <|
    List.cons Stage.«limit.9» <|
    List.cons Stage.«limit.10» <|
    List.cons Stage.«limit.11» <|
    List.cons Stage.«limit.12» <|
    List.cons Stage.«limit.c1» <|
    List.cons Stage.«limit.c2» List.nil

def World.limlaw : WorldData where
  id := "limlaw"
  name := "극한의 법칙"
  requires := List.cons "limit.12" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" <| List.cons "f" <| List.cons "g" <| List.cons "s" List.nil
  stages := List.cons Stage.«limlaw.1» <|
    List.cons Stage.«limlaw.2» <|
    List.cons Stage.«limlaw.3» <|
    List.cons Stage.«limlaw.4» <|
    List.cons Stage.«limlaw.5» <|
    List.cons Stage.«limlaw.6» <|
    List.cons Stage.«limlaw.7» <|
    List.cons Stage.«limlaw.8» <|
    List.cons Stage.«limlaw.9» <|
    List.cons Stage.«limlaw.10» <|
    List.cons Stage.«limlaw.11» <|
    List.cons Stage.«limlaw.12» <|
    List.cons Stage.«limlaw.c1» <|
    List.cons Stage.«limlaw.c2» List.nil

end Garden
