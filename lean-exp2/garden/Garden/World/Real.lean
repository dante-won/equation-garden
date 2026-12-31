module

prelude
public import Garden.World.Field
import Garden.StageCmd
import Garden.Tactic

/-!
# 실수 나무: 크기 비교(본줄기 19, 도전 3), 양수와 곱(본줄기 19, 도전 2), 절댓값(본줄기 13, 도전 3)

체 월드의 보스가 연다. 수는 대수 나무의 수 `R` 그대로이고(나무는 대수 나무와 손패를 함께 쓴다: `hand := "algebra"`),
거기에 순서 `a < b` 가 생긴다. 순서가 있는 체다. 이 나무에서는 그 수를 실수라고 부른다.
극한과 미분의 계산 법칙에 완비성은 쓰이지 않아서, 완비성 공리는 아직 두지 않는다(`docs/REAL-TREE-DESIGN.md`).

규칙 카드는 공리뿐이다.

* 순서: `lt_trans`, `lt_irrefl`, `lt_trichotomy`, `add_lt_add_right` (월드 "크기 비교"), `mul_pos` (월드 "양수와 곱").
* 정의: `le_def` (`a ≤ b` 는 `a < b ∨ a = b` 의 줄임말), `half_def` (`half` 는 `1 + 1` 의 역수),
  `abs_of_nonneg`, `abs_of_neg` (절댓값의 정의를 둘로 나눠 적은 것).

`0 < 1`, 음수를 곱하면 뒤집힌다, 제곱은 음이 아니다, 양수의 역수는 양수, 삼각부등식은 모두 판에서 증명해 얻는다.
새 수(택틱)는 없다. "그리고"를 나눠 보이는 `constructor` 를 이 나무에 들인다(양수와 곱 18번).

규칙들이 서로 어긋나지 않는다는 것은 본보기가 보여 준다: `Garden.RingData` 의 본보기는 유리수다.
-/

public section

namespace Rng

noncomputable instance instLT : LT R := ⟨model.lt⟩

/-- `a ≤ b`: smaller or equal. Reducible, so that `left`, `right` and `cases` see the "or"
once `le_def` has opened it. -/
@[expose, reducible] def le (a b : R) : Prop := a < b ∨ a = b

@[reducible] instance instLE : LE R := ⟨le⟩

/-- The absolute value. Only its two definition cards say anything about it. -/
noncomputable def abs (a : R) : R := model.abs a

/-- A half: the inverse of two. The card `half_def` is the way in. -/
@[expose] noncomputable def half : R := (1 + 1 : R)⁻¹

/-! ## Rule cards -/

theorem lt_irrefl (a : R) (h : a < a) : False := model.lt_irrefl a h

theorem lt_trans (a b c : R) (h1 : a < b) (h2 : b < c) : a < c := model.lt_trans a b c h1 h2

theorem lt_trichotomy (a b : R) : a < b ∨ a = b ∨ b < a := model.lt_trichotomy a b

theorem add_lt_add_right (a b c : R) (h : a < b) : a + c < b + c := model.add_lt_add_right a b c h

theorem mul_pos (a b : R) (ha : 0 < a) (hb : 0 < b) : 0 < a * b := model.mul_pos a b ha hb

theorem le_def (a b : R) : a ≤ b ↔ a < b ∨ a = b := Iff.rfl

theorem half_def : half = (1 + 1 : R)⁻¹ := rfl

theorem abs_of_nonneg (a : R) (h : 0 ≤ a) : abs a = a := model.abs_of_nonneg a h

theorem abs_of_neg (a : R) (h : a < 0) : abs a = -a := model.abs_of_neg a h

Stage "less.1" "작다" theorem par: 3
  teaches: "새 기호 <(작다)와 규칙 카드 lt_trans: a < b이고 b < c이면 a < c다. have에 가정 둘을 넣어 잇는다"
  cards: [lt_trans]
  hints: "새 나무에 왔습니다. 이 나무의 수는 대수 나무의 수 그대로인데, 이제 크기를 견줄 수 있습니다. a < b는 a가 b보다 작다는 뜻입니다. 이런 수를 실수라고 부릅니다. 첫 규칙 카드 lt_trans는 작다를 잇습니다. a < b이고 b < c이면 a < c입니다."
         "have에 lt_trans를 올리고 h1과 h2를 넣으면 a < c가 생깁니다. 그것과 h3을 한 번 더 이으면 a < d입니다."
         "have h4 := lt_trans h1 h2, have h5 := lt_trans h4 h3, exact h5"
  no_card
  theorem lt_chain (a b c d : R) (h1 : a < b) (h2 : b < c) (h3 : c < d) : a < d := by
    have h4 := lt_trans h1 h2
    have h5 := lt_trans h4 h3
    exact h5

Stage "less.2" "서로 작을 수는 없다" theorem par: 3
  teaches: "규칙 카드 lt_irrefl: 어떤 수도 자기보다 작지 않다. a < a가 나오면 모순이다"
  cards: [lt_irrefl]
  hints: "규칙 카드가 한 장 더 왔습니다. lt_irrefl은 a < a인 수는 없다고 말합니다. 이 카드를 a < a 꼴의 가정에 대면 False가 됩니다. a가 b보다 작으면서 b가 a보다 작을 수는 없습니다. 둘을 이으면 무엇이 나오는지 보세요."
         "have에 lt_trans를 올리고 h1과 h2를 넣으면 a < a가 생깁니다. apply에 lt_irrefl을 올려 그 가정에 대면 False가 되고, 그대로 내밀면 됩니다."
         "have h3 := lt_trans h1 h2, apply lt_irrefl at h3, exact h3"
  theorem lt_asymm (a b : R) (h1 : a < b) (h2 : b < a) : False := by
    have h3 := lt_trans h1 h2
    apply lt_irrefl at h3
    exact h3

Stage "less.3" "작으면 다르다" theorem par: 4
  teaches: "a < b이면 두 수는 다르다. 목표의 ≠는 intro로 받는다"
  hints: "a가 b보다 작으면 둘은 같은 수일 수 없습니다. 목표의 ≠는 체 월드에서처럼 화살표입니다. 같다고 치고 모순을 찾으세요."
         "intro로 h2: b = a를 받고, h2로 h의 b를 a로 바꾸면 h가 a < a가 됩니다. lt_irrefl을 h에 대면 False입니다."
         "intro, rw [h2] at h, apply lt_irrefl at h, exact h"
  theorem ne_of_gt (a b : R) (h : a < b) : b ≠ a := by
    intro
    rw [h2] at h
    apply lt_irrefl at h
    exact h

Stage "less.4" "작거나 같다" theorem par: 3
  teaches: "새 기호 ≤와 정의 카드 le_def: a ≤ b는 a < b 또는 a = b의 줄임말이다"
  cards: [le_def]
  hints: "a ≤ b는 a가 b보다 작거나 같다는 뜻입니다. 새로운 것이 아니라 a < b ∨ a = b의 줄임말입니다. 정의 카드 le_def로 줄임말을 풀 수 있습니다. 풀고 나면 어느 쪽을 보일지 고르면 됩니다."
         "le_def로 목표를 a < b ∨ a = b로 풉니다. 가진 것은 a < b이므로 left를 고르고 h를 내밉니다."
         "rw [le_def], left, exact h"
  theorem le_of_lt (a b : R) (h : a < b) : a ≤ b := by
    rw [le_def]
    left
    exact h

Stage "less.5" "연습: 같아도 된다" practice par: 3
  teaches: "모든 수는 자기보다 작거나 같다. 이번에는 같다 쪽을 고른다"
  hints: "a ≤ a입니다. 작지는 않지만 같으니까요. 줄임말을 풀고 맞는 쪽을 고르세요."
         "le_def로 풀면 a < a ∨ a = a입니다. right를 고르면 a = a가 남습니다."
         "rw [le_def], right, rfl"
  theorem le_refl (a : R) : a ≤ a := by
    rw [le_def]
    right
    rfl

Stage "less.6" "작거나 같다와 작다를 잇기" theorem par: 6
  teaches: "가정의 ≤를 풀어서 두 갈래로 나눈다. 같은 갈래에서는 등식으로 바꿔 쓴다"
  hints: "a ≤ b이고 b < c이면 a < c입니다. 가정 h1의 ≤를 풀면 또는이 나옵니다. 작을 때와 같을 때를 따로 보이면 됩니다."
         "le_def를 h1에 써서 풀고 cases로 가릅니다. a < b인 갈래는 lt_trans로 h2와 잇습니다. a = b인 갈래는 h1로 목표의 a를 b로 바꾸면 h2가 곧 목표입니다."
         "rw [le_def] at h1, cases h1, have h3 := lt_trans h1 h2, exact h3, rw [h1], exact h2"
  theorem lt_of_le_of_lt (a b c : R) (h1 : a ≤ b) (h2 : b < c) : a < c := by
    rw [le_def] at h1
    cases h1
    have h3 := lt_trans h1 h2
    exact h3
    rw [h1]
    exact h2

Stage "less.7" "연습: 순서를 바꿔 잇기" practice par: 6
  teaches: "작다 다음에 작거나 같다가 와도 이을 수 있다. 등식을 거꾸로 쓴다"
  hints: "이번에는 a < b가 먼저이고 b ≤ c가 뒤입니다. 앞 판과 같은 길입니다. 같은 갈래에서 등식을 어느 방향으로 써야 하는지만 살피세요."
         "le_def를 h2에 써서 풀고 cases로 가릅니다. b < c인 갈래는 lt_trans로 잇습니다. b = c인 갈래는 h2를 거꾸로 써서 목표의 c를 b로 바꾸면 h1이 곧 목표입니다."
         "rw [le_def] at h2, cases h2, have h3 := lt_trans h1 h2, exact h3, rw [← h2], exact h1"
  theorem lt_of_lt_of_le (a b c : R) (h1 : a < b) (h2 : b ≤ c) : a < c := by
    rw [le_def] at h2
    cases h2
    have h3 := lt_trans h1 h2
    exact h3
    rw [← h2]
    exact h1

Stage "less.8" "작거나 같다를 잇기" theorem par: 7
  teaches: "≤도 이을 수 있다. 앞 판의 카드로 작다를 만든 뒤 le_of_lt로 넘긴다"
  hints: "a ≤ b이고 b ≤ c이면 a ≤ c입니다. 가정 하나만 풀면 됩니다. 나머지는 앞에서 얻은 카드가 해 줍니다."
         "le_def를 h2에 써서 풀고 cases로 가릅니다. b < c인 갈래는 lt_of_le_of_lt에 h1과 h2를 넣어 a < c를 만들고, apply에 le_of_lt를 올려 목표를 a < c로 바꾼 뒤 내밉니다. b = c인 갈래는 h2를 거꾸로 써서 목표를 a ≤ b로 바꿉니다."
         "rw [le_def] at h2, cases h2, have h3 := lt_of_le_of_lt h1 h2, apply le_of_lt, exact h3, rw [← h2], exact h1"
  theorem le_trans (a b c : R) (h1 : a ≤ b) (h2 : b ≤ c) : a ≤ c := by
    rw [le_def] at h2
    cases h2
    have h3 := lt_of_le_of_lt h1 h2
    apply le_of_lt
    exact h3
    rw [← h2]
    exact h1

Stage "less.9" "셋 중 하나" theorem par: 11
  teaches: "규칙 카드 lt_trichotomy: 두 수는 작거나, 같거나, 크다. 세 갈래를 차례로 가른다"
  cards: [lt_trichotomy]
  hints: "규칙 카드 lt_trichotomy는 어느 두 수든 견줄 수 있다고 말합니다. a < b이거나 a = b이거나 b < a입니다. 이것을 두 갈래로 줄여 보세요. a ≤ b이거나 b < a입니다."
         "have에 lt_trichotomy를 올리고 a와 b를 넣은 뒤 cases로 가릅니다. 첫 갈래는 left를 고르고 le_of_lt로 넘깁니다. 남은 것을 한 번 더 가르면, 같은 갈래는 left를 고르고 h로 바꿔 쓴 뒤 le_refl이고, 마지막 갈래는 right입니다."
         "have h := lt_trichotomy a b, cases h, left, apply le_of_lt, exact h, cases h, left, rw [h], apply le_refl, right, exact h"
  theorem le_or_lt (a b : R) : a ≤ b ∨ b < a := by
    have h := lt_trichotomy a b
    cases h
    left
    apply le_of_lt
    exact h
    cases h
    left
    rw [h]
    apply le_refl
    right
    exact h

Stage "less.10" "양쪽에서 작거나 같으면" theorem par: 6
  teaches: "a ≤ b이고 b ≤ a이면 a = b다. 작은 갈래는 모순으로 닫는다"
  hints: "a ≤ b이고 b ≤ a이면 두 수는 같습니다. 두 수가 같다는 것을 보이는 데 자주 쓰는 길입니다. h1을 풀어서 a < b인 갈래가 왜 있을 수 없는지 보이세요."
         "le_def를 h1에 써서 풀고 cases로 가릅니다. a < b인 갈래는 lt_of_lt_of_le에 h1과 h2를 넣으면 a < a가 나옵니다. lt_irrefl을 대어 False로 만들고 contradiction으로 닫습니다. a = b인 갈래는 h1이 곧 목표입니다."
         "rw [le_def] at h1, cases h1, have h3 := lt_of_lt_of_le h1 h2, apply lt_irrefl at h3, contradiction, exact h1"
  theorem le_antisymm (a b : R) (h1 : a ≤ b) (h2 : b ≤ a) : a = b := by
    rw [le_def] at h1
    cases h1
    have h3 := lt_of_lt_of_le h1 h2
    apply lt_irrefl at h3
    contradiction
    exact h1

Stage "less.11" "양변에 더하기" theorem par: 4
  teaches: "규칙 카드 add_lt_add_right: 양변에 같은 수를 더해도 작다는 그대로다. 앞에 더한 꼴은 순서를 바꿔서 맞춘다"
  cards: [add_lt_add_right]
  hints: "규칙 카드 add_lt_add_right는 a < b이면 a + c < b + c라고 말합니다. 양변의 뒤에 같은 수를 더하는 카드입니다. 앞에 더한 꼴도 참입니다. 더하는 순서는 바꿀 수 있으니까요."
         "rw에 add_comm을 올리고 목표의 c + a를 눌러 a + c로 바꾸고, c + b도 눌러 바꿉니다. apply에 add_lt_add_right를 올리면 목표가 a < b가 됩니다."
         "rw [add_comm c a], rw [add_comm c b], apply add_lt_add_right, exact h"
  theorem add_lt_add_left (a b c : R) (h : a < b) : c + a < c + b := by
    rw [add_comm c a]
    rw [add_comm c b]
    apply add_lt_add_right
    exact h

Stage "less.12" "부등식끼리 더하기" theorem par: 4
  teaches: "작다 둘을 변끼리 더한다. 한쪽씩 더한 뒤 잇는다"
  hints: "a < b이고 c < d이면 a + c < b + d입니다. 한 번에 가지 말고 가운데에 b + c를 두세요. a + c < b + c이고 b + c < b + d입니다."
         "have에 add_lt_add_right를 올리고 h1과 c를 넣으면 a + c < b + c가 생깁니다. add_lt_add_left에 h2와 b를 넣으면 b + c < b + d가 생깁니다. 둘을 lt_trans로 잇습니다."
         "have h3 := add_lt_add_right h1 c, have h4 := add_lt_add_left h2 b, have h5 := lt_trans h3 h4, exact h5"
  theorem add_lt_add (a b c d : R) (h1 : a < b) (h2 : c < d) : a + c < b + d := by
    have h3 := add_lt_add_right h1 c
    have h4 := add_lt_add_left h2 b
    have h5 := lt_trans h3 h4
    exact h5

Stage "less.13" "음수의 반대수는 양수" theorem par: 4
  teaches: "a < 0이면 0 < -a다. 양변에 -a를 더하고 정리한다"
  hints: "0보다 작은 수를 음수, 0보다 큰 수를 양수라고 합니다. 음수의 반대수는 양수입니다. a < 0의 양변에 무엇을 더하면 왼쪽이 0이 될지 생각해 보세요."
         "have에 add_lt_add_right를 올리고 h와 -a를 넣으면 a + -a < 0 + -a가 생깁니다. add_neg로 왼쪽을 0으로, zero_add로 오른쪽을 -a로 줄입니다."
         "have h2 := add_lt_add_right h (-a), rw [add_neg] at h2, rw [zero_add] at h2, exact h2"
  theorem neg_pos_of_neg (a : R) (h : a < 0) : 0 < -a := by
    have h2 := add_lt_add_right h (-a)
    rw [add_neg] at h2
    rw [zero_add] at h2
    exact h2

Stage "less.14" "연습: 양수의 반대수는 음수" practice par: 4
  teaches: "0 < a이면 -a < 0이다. 앞 판과 같은 길이다"
  hints: "이번에는 반대쪽입니다. 양수의 반대수는 음수입니다. 앞 판과 같은 수를 더하면 됩니다."
         "have에 add_lt_add_right를 올리고 h와 -a를 넣으면 0 + -a < a + -a가 생깁니다. zero_add와 add_neg로 줄입니다."
         "have h2 := add_lt_add_right h (-a), rw [zero_add] at h2, rw [add_neg] at h2, exact h2"
  theorem neg_neg_of_pos (a : R) (h : 0 < a) : -a < 0 := by
    have h2 := add_lt_add_right h (-a)
    rw [zero_add] at h2
    rw [add_neg] at h2
    exact h2

Stage "less.15" "차가 양수" theorem par: 4
  teaches: "a < b이면 b - a는 양수다. 부등식을 0과 견주는 꼴로 바꾼다"
  hints: "a < b라는 말과 b - a가 양수라는 말은 같은 말입니다. 부등식을 0과 견주는 꼴로 바꾸면 곱셈의 규칙을 쓸 수 있게 됩니다. 양변에 -a를 더해 보세요."
         "have에 add_lt_add_right를 올리고 h와 -a를 넣으면 a + -a < b + -a가 생깁니다. add_neg로 왼쪽을 0으로 줄이고, sub_def를 거꾸로 써서 b + -a를 b - a로 묶습니다."
         "have h2 := add_lt_add_right h (-a), rw [add_neg] at h2, rw [← sub_def] at h2, exact h2"
  theorem sub_pos (a b : R) (h : a < b) : 0 < b - a := by
    have h2 := add_lt_add_right h (-a)
    rw [add_neg] at h2
    rw [← sub_def] at h2
    exact h2

Stage "less.16" "연습: 차가 양수이면" practice par: 4
  teaches: "거꾸로 가기: b - a가 양수이면 a < b다"
  hints: "앞 판을 거꾸로 갑니다. b - a가 양수이면 a < b입니다. 이번에는 양변에 a를 더합니다."
         "have에 add_lt_add_right를 올리고 h와 a를 넣으면 0 + a < b - a + a가 생깁니다. zero_add로 왼쪽을 줄이고, 더하기와 빼기 월드의 카드 sub_add_cancel로 오른쪽을 b로 줄입니다."
         "have h2 := add_lt_add_right h a, rw [zero_add] at h2, rw [sub_add_cancel] at h2, exact h2"
  theorem lt_of_sub_pos (a b : R) (h : 0 < b - a) : a < b := by
    have h2 := add_lt_add_right h a
    rw [zero_add] at h2
    rw [sub_add_cancel] at h2
    exact h2

Stage "less.17" "반대수를 붙이면 뒤집힌다" theorem par: 9
  teaches: "a < b이면 -b < -a다. 양변에 -a + -b를 더한다"
  hints: "양변에 반대수를 붙이면 부등호가 뒤집힙니다. 1 < 2이지만 -2 < -1입니다. 양변에 -a와 -b를 한꺼번에 더하면 왼쪽에서는 a가, 오른쪽에서는 b가 지워집니다."
         "have에 add_lt_add_right를 올리고 h와 -a + -b를 넣습니다. add_assoc를 거꾸로 써서 a + -a를 묶고 add_neg와 zero_add로 줄이면 왼쪽이 -b입니다. 오른쪽은 add_comm에 -a를 넣어 -b + -a로 바꾼 다음 같은 식으로 줄입니다."
         "have h2 := add_lt_add_right h (-a + -b), rw [← add_assoc] at h2, rw [add_neg] at h2, rw [zero_add] at h2, rw [add_comm (-a) (-b)] at h2, rw [← add_assoc] at h2, rw [add_neg] at h2, rw [zero_add] at h2, exact h2"
  theorem neg_lt_neg (a b : R) (h : a < b) : -b < -a := by
    have h2 := add_lt_add_right h (-a + -b)
    rw [← add_assoc] at h2
    rw [add_neg] at h2
    rw [zero_add] at h2
    rw [add_comm (-a) (-b)] at h2
    rw [← add_assoc] at h2
    rw [add_neg] at h2
    rw [zero_add] at h2
    exact h2

Stage "less.18" "작거나 같다의 양변에 더하기" theorem par: 7
  teaches: "≤의 양변에도 같은 수를 더할 수 있다. 작은 갈래와 같은 갈래로 나눈다"
  hints: "a ≤ b이면 a + c ≤ b + c입니다. 규칙 카드는 작다에 대한 것뿐이므로, 가정을 풀어 작을 때와 같을 때로 나눕니다."
         "le_def를 h에 써서 풀고 cases로 가릅니다. 작은 갈래는 le_of_lt로 목표를 a + c < b + c로 바꾸고 add_lt_add_right를 댑니다. 같은 갈래는 h로 바꿔 쓰면 le_refl입니다."
         "rw [le_def] at h, cases h, apply le_of_lt, apply add_lt_add_right, exact h, rw [h], apply le_refl"
  theorem add_le_add_right (a b c : R) (h : a ≤ b) : a + c ≤ b + c := by
    rw [le_def] at h
    cases h
    apply le_of_lt
    apply add_lt_add_right
    exact h
    rw [h]
    apply le_refl

Stage "less.19" "보스: 작거나 같다끼리 더하기" boss par: 6
  teaches: "≤ 둘을 변끼리 더한다. 가운데 수를 두고 le_trans로 잇는다"
  hints: "a ≤ b이고 c ≤ d이면 a + c ≤ b + d입니다. 12번에서 작다끼리 더한 것처럼 가운데에 b + c를 두세요. 이번에는 앞에 더하는 카드가 없으니 순서를 바꿔서 맞춥니다."
         "have에 add_le_add_right를 올려 h1과 c로 a + c ≤ b + c를, h2와 b로 c + b ≤ d + b를 만듭니다. 둘째 것은 add_comm에 c와 b, d와 b를 넣어 b + c ≤ b + d로 바꿉니다. 둘을 le_trans로 잇습니다."
         "have h3 := add_le_add_right h1 c, have h4 := add_le_add_right h2 b, rw [add_comm c b] at h4, rw [add_comm d b] at h4, have h5 := le_trans h3 h4, exact h5"
  unlocks: ["posit"]
  theorem add_le_add (a b c d : R) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ b + d := by
    have h3 := add_le_add_right h1 c
    have h4 := add_le_add_right h2 b
    rw [add_comm c b] at h4
    rw [add_comm d b] at h4
    have h5 := le_trans h3 h4
    exact h5

Stage "less.c1" "도전: 작거나 같으면 클 수 없다" challenge par: 3 difficulty: 1
  teaches: "a ≤ b와 b < a는 함께 있을 수 없다"
  hints: "a ≤ b인데 b < a일 수는 없습니다. 둘을 이으면 무엇이 나올까요."
         "have에 lt_of_le_of_lt를 올리고 h1과 h2를 넣으면 a < a가 생깁니다. lt_irrefl을 대면 False입니다."
         "have h3 := lt_of_le_of_lt h1 h2, apply lt_irrefl at h3, exact h3"
  theorem not_lt_of_le (a b : R) (h1 : a ≤ b) (h2 : b < a) : False := by
    have h3 := lt_of_le_of_lt h1 h2
    apply lt_irrefl at h3
    exact h3

Stage "less.c2" "도전: 다르면 작거나 크다" challenge par: 9 difficulty: 2
  teaches: "두 수가 다르면 한쪽이 작다. 셋 중 가운데 갈래를 가정으로 지운다"
  hints: "두 수가 다르면 어느 한쪽이 더 작습니다. 세 갈래 가운데 같다는 갈래만 지우면 됩니다. 가정 h는 화살표입니다. a = b를 주면 False를 내줍니다."
         "have에 lt_trichotomy를 올리고 a와 b를 넣은 뒤 cases로 가릅니다. 첫 갈래는 left입니다. 남은 것을 한 번 더 가르면, 같은 갈래에서는 apply에 h를 올려 h2에 대면 False가 되어 contradiction으로 닫힙니다. 마지막 갈래는 right입니다."
         "have h2 := lt_trichotomy a b, cases h2, left, exact h2, cases h2, apply h at h2, contradiction, right, exact h2"
  theorem lt_or_gt_of_ne (a b : R) (h : a ≠ b) : a < b ∨ b < a := by
    have h2 := lt_trichotomy a b
    cases h2
    left
    exact h2
    cases h2
    apply h at h2
    contradiction
    right
    exact h2

Stage "less.c3" "도전: 두 배끼리 견주기" challenge par: 10 difficulty: 3
  teaches: "a + a < b + b이면 a < b다. 나눗셈 없이 세 갈래로 나눠 둘을 모순으로 닫는다"
  hints: "두 배가 작으면 원래 수도 작습니다. 2로 나누면 될 것 같지만 아직 나눗셈을 쓸 수 없습니다. a와 b를 견주어 세 갈래로 나누고, a < b가 아닌 두 갈래가 가정과 맞지 않는다는 것을 보이세요."
         "have에 lt_trichotomy를 올리고 a와 b를 넣은 뒤 cases로 가릅니다. 첫 갈래는 곧 목표입니다. 같은 갈래는 h2로 h를 바꿔 쓰면 b + b < b + b가 되어 lt_irrefl로 모순입니다. b < a인 갈래는 add_lt_add에 h2를 두 번 넣어 b + b < a + a를 만들고, lt_asymm에 h와 함께 넣으면 False입니다."
         "have h2 := lt_trichotomy a b, cases h2, exact h2, cases h2, rw [h2] at h, apply lt_irrefl at h, contradiction, have h3 := add_lt_add h2 h2, have h4 := lt_asymm h h3, contradiction"
  theorem lt_of_double_lt (a b : R) (h : a + a < b + b) : a < b := by
    have h2 := lt_trichotomy a b
    cases h2
    exact h2
    cases h2
    rw [h2] at h
    apply lt_irrefl at h
    contradiction
    have h3 := add_lt_add h2 h2
    have h4 := lt_asymm h h3
    contradiction

Stage "posit.1" "양수끼리 곱하면" theorem par: 3
  teaches: "규칙 카드 mul_pos: 양수끼리 곱하면 양수다"
  cards: [mul_pos]
  hints: "곱하기와 순서를 잇는 규칙은 한 장뿐입니다. mul_pos는 양수 둘을 곱하면 양수라고 말합니다. 나머지는 모두 여기서 나옵니다. 먼저 양수 셋을 곱해 보세요."
         "have에 mul_pos를 올리고 ha와 hb를 넣으면 0 < a * b가 생깁니다. 그것과 hc를 한 번 더 넣으면 0 < a * b * c입니다."
         "have h := mul_pos ha hb, have h2 := mul_pos h hc, exact h2"
  no_card
  theorem mul_pos_three (a b c : R) (ha : 0 < a) (hb : 0 < b) (hc : 0 < c) : 0 < a * b * c := by
    have h := mul_pos ha hb
    have h2 := mul_pos h hc
    exact h2

Stage "posit.2" "양수를 곱해도 그대로" theorem par: 5
  teaches: "양변에 양수를 곱해도 작다는 그대로다. 차가 양수라는 꼴로 바꿔서 mul_pos를 쓴다"
  hints: "a < b의 양변에 양수 c를 곱하면 c * a < c * b입니다. mul_pos는 0과 견주는 말만 하므로, a < b를 먼저 b - a가 양수라는 말로 바꾸세요."
         "have에 sub_pos를 올리고 h를 넣으면 0 < b - a가 생깁니다. mul_pos에 hc와 함께 넣으면 0 < c * (b - a)입니다. mul_sub로 펴고, apply에 lt_of_sub_pos를 올려 그 가정에 대면 c * a < c * b가 됩니다."
         "have h2 := sub_pos h, have h3 := mul_pos hc h2, rw [mul_sub] at h3, apply lt_of_sub_pos at h3, exact h3"
  theorem mul_lt_mul_left (a b c : R) (hc : 0 < c) (h : a < b) : c * a < c * b := by
    have h2 := sub_pos h
    have h3 := mul_pos hc h2
    rw [mul_sub] at h3
    apply lt_of_sub_pos at h3
    exact h3

Stage "posit.3" "연습: 뒤에 곱하기" practice par: 5
  teaches: "뒤에 곱한 꼴은 순서를 바꿔서 앞 판의 카드에 맞춘다"
  hints: "양수를 뒤에 곱해도 같습니다. 곱하는 순서는 바꿀 수 있습니다."
         "mul_comm에 a와 c, b와 c를 넣어 목표를 c * a < c * b로 바꿉니다. apply에 mul_lt_mul_left를 올리면 목표가 둘로 나뉩니다. hc와 h를 차례로 내밉니다."
         "rw [mul_comm a c], rw [mul_comm b c], apply mul_lt_mul_left, exact hc, exact h"
  theorem mul_lt_mul_right (a b c : R) (hc : 0 < c) (h : a < b) : a * c < b * c := by
    rw [mul_comm a c]
    rw [mul_comm b c]
    apply mul_lt_mul_left
    exact hc
    exact h

Stage "posit.4" "0은 1보다 작다" theorem par: 11
  teaches: "0 < 1은 규칙이 아니라 정리다. 1 < 0이면 (-1) * (-1)이 양수라는 데서 나온다"
  hints: "0 < 1은 당연해 보이지만 규칙 카드에는 없습니다. 0과 1을 견주어 세 갈래로 나누세요. 같을 수는 없습니다(체 월드의 zero_ne_one). 1 < 0이라면 -1이 양수이고, 양수끼리 곱한 (-1) * (-1)도 양수입니다. 그런데 그 곱은 1입니다."
         "have에 lt_trichotomy를 올리고 0과 1을 넣은 뒤 cases로 가릅니다. 첫 갈래는 곧 목표입니다. 같은 갈래는 zero_ne_one을 대어 False로 만들고 contradiction으로 닫습니다. 1 < 0인 갈래는 neg_pos_of_neg로 0 < -1을 만들고, mul_pos에 그것을 두 번 넣습니다. 환 월드의 카드 neg_mul_neg로 -1 * -1을 1 * 1로 바꾸고 mul_one으로 줄입니다."
         "have h := lt_trichotomy 0 1, cases h, exact h, cases h, apply zero_ne_one at h, contradiction, have h2 := neg_pos_of_neg h, have h3 := mul_pos h2 h2, rw [neg_mul_neg] at h3, rw [mul_one] at h3, exact h3"
  theorem zero_lt_one : (0 : R) < 1 := by
    have h := lt_trichotomy 0 1
    cases h
    exact h
    cases h
    apply zero_ne_one at h
    contradiction
    have h2 := neg_pos_of_neg h
    have h3 := mul_pos h2 h2
    rw [neg_mul_neg] at h3
    rw [mul_one] at h3
    exact h3

Stage "posit.5" "연습: 2는 양수" practice par: 4
  teaches: "0 < 1 + 1. 카드를 have로 꺼내어 가정으로 쓴다"
  hints: "1이 양수이니 1 + 1도 양수입니다. 재료 없이 쓰는 카드는 have에 올려 그대로 꺼내면 가정이 됩니다."
         "have에 zero_lt_one을 올려 꺼냅니다. add_lt_add에 그것을 두 번 넣으면 0 + 0 < 1 + 1이 생깁니다. add_zero로 왼쪽을 줄입니다."
         "have h := zero_lt_one, have h2 := add_lt_add h h, rw [add_zero] at h2, exact h2"
  theorem zero_lt_two : (0 : R) < 1 + 1 := by
    have h := zero_lt_one
    have h2 := add_lt_add h h
    rw [add_zero] at h2
    exact h2

Stage "posit.6" "연습: 1을 더하면 커진다" practice par: 4
  teaches: "a < a + 1. 0 < 1의 양변에 a를 더한다"
  hints: "어떤 수든 1을 더하면 커집니다. 0 < 1의 양변 앞에 a를 더하세요."
         "have에 zero_lt_one을 올려 꺼내고, add_lt_add_left에 그것과 a를 넣으면 a + 0 < a + 1이 생깁니다. add_zero로 왼쪽을 줄입니다."
         "have h := zero_lt_one, have h2 := add_lt_add_left h a, rw [add_zero] at h2, exact h2"
  theorem lt_add_one (a : R) : a < a + 1 := by
    have h := zero_lt_one
    have h2 := add_lt_add_left h a
    rw [add_zero] at h2
    exact h2

Stage "posit.7" "음수를 곱하면 뒤집힌다" theorem par: 8
  teaches: "양변에 음수를 곱하면 부등호가 뒤집힌다. -c는 양수이므로 그것을 곱한 뒤 반대수를 붙인다"
  hints: "양변에 음수를 곱하면 부등호의 방향이 바뀝니다. 학교에서 외운 규칙이지만 여기서는 정리입니다. c가 음수이면 -c는 양수입니다. -c를 곱한 부등식을 만들고, 양변에 반대수를 붙여 뒤집으세요."
         "neg_pos_of_neg에 hc를 넣어 0 < -c를 만들고, mul_lt_mul_left에 그것과 h를 넣으면 -c * a < -c * b가 생깁니다. neg_mul을 두 번 써서 -(c * a) < -(c * b)로 바꾸고, apply에 neg_lt_neg를 올려 대면 뒤집힙니다. neg_neg를 두 번 써서 겹친 부호를 지웁니다."
         "have h2 := neg_pos_of_neg hc, have h3 := mul_lt_mul_left h2 h, rw [neg_mul] at h3, rw [neg_mul] at h3, apply neg_lt_neg at h3, rw [neg_neg] at h3, rw [neg_neg] at h3, exact h3"
  theorem mul_lt_mul_of_neg (a b c : R) (hc : c < 0) (h : a < b) : c * b < c * a := by
    have h2 := neg_pos_of_neg hc
    have h3 := mul_lt_mul_left h2 h
    rw [neg_mul] at h3
    rw [neg_mul] at h3
    apply neg_lt_neg at h3
    rw [neg_neg] at h3
    rw [neg_neg] at h3
    exact h3

Stage "posit.8" "제곱은 음수가 아니다" theorem par: 14
  teaches: "어떤 수든 제곱하면 0 이상이다. 음수, 0, 양수의 세 갈래로 나눈다"
  hints: "어떤 수든 자기와 곱하면 0보다 작지 않습니다. a가 음수인지, 0인지, 양수인지에 따라 나누세요. 음수일 때는 (-a) * (-a)가 a * a와 같다는 것을 씁니다."
         "have에 lt_trichotomy를 올리고 a와 0을 넣은 뒤 cases로 가릅니다. 음수 갈래는 neg_pos_of_neg로 0 < -a를 만들어 mul_pos에 두 번 넣고, neg_mul_neg로 a * a로 바꾼 뒤 le_of_lt로 넘깁니다. 0인 갈래는 h로 바꿔 쓰고 mul_zero를 쓰면 le_refl입니다. 양수 갈래는 mul_pos에 h를 두 번 넣습니다."
         "have h := lt_trichotomy a 0, cases h, have h2 := neg_pos_of_neg h, have h3 := mul_pos h2 h2, rw [neg_mul_neg] at h3, apply le_of_lt, exact h3, cases h, rw [h], rw [mul_zero], apply le_refl, have h2 := mul_pos h h, apply le_of_lt, exact h2"
  theorem mul_self_nonneg (a : R) : 0 ≤ a * a := by
    have h := lt_trichotomy a 0
    cases h
    have h2 := neg_pos_of_neg h
    have h3 := mul_pos h2 h2
    rw [neg_mul_neg] at h3
    apply le_of_lt
    exact h3
    cases h
    rw [h]
    rw [mul_zero]
    apply le_refl
    have h2 := mul_pos h h
    apply le_of_lt
    exact h2

Stage "posit.9" "0 이상인 수를 곱하기" theorem par: 14
  teaches: "≤의 양변에 0 이상인 수를 곱한다. 가정 둘을 풀어 네 갈래를 셋으로 닫는다"
  hints: "a ≤ b의 양변에 0 이상인 수 c를 곱하면 c * a ≤ c * b입니다. c가 양수일 때와 0일 때를 나누고, 양수일 때는 a < b일 때와 a = b일 때를 다시 나눕니다."
         "le_def를 hc에 써서 풀고 cases로 가릅니다. c가 양수인 갈래에서 h도 풀어 가릅니다. 작은 갈래는 le_of_lt와 mul_lt_mul_left이고, 같은 갈래는 h로 바꿔 쓰면 le_refl입니다. c가 0인 갈래는 hc를 거꾸로 써서 c를 0으로 바꾸고 zero_mul을 두 번 쓰면 0 ≤ 0입니다."
         "rw [le_def] at hc, cases hc, rw [le_def] at h, cases h, apply le_of_lt, apply mul_lt_mul_left, exact hc, exact h, rw [h], apply le_refl, rw [← hc], rw [zero_mul], rw [zero_mul], apply le_refl"
  theorem mul_le_mul_left (a b c : R) (hc : 0 ≤ c) (h : a ≤ b) : c * a ≤ c * b := by
    rw [le_def] at hc
    cases hc
    rw [le_def] at h
    cases h
    apply le_of_lt
    apply mul_lt_mul_left
    exact hc
    exact h
    rw [h]
    apply le_refl
    rw [← hc]
    rw [zero_mul]
    rw [zero_mul]
    apply le_refl

Stage "posit.10" "연습: 0 이상끼리 곱하면" practice par: 3
  teaches: "0 이상인 수끼리 곱하면 0 이상이다. 앞 판의 카드에 0을 넣는다"
  hints: "0 이상인 수 둘을 곱하면 0 이상입니다. 앞 판의 카드에서 작은 쪽 수를 0으로 두면 바로 나옵니다."
         "have에 mul_le_mul_left를 올리고 ha와 hb를 넣으면 a * 0 ≤ a * b가 생깁니다. mul_zero로 왼쪽을 0으로 줄입니다."
         "have h := mul_le_mul_left ha hb, rw [mul_zero] at h, exact h"
  theorem mul_nonneg (a b : R) (ha : 0 ≤ a) (hb : 0 ≤ b) : 0 ≤ a * b := by
    have h := mul_le_mul_left ha hb
    rw [mul_zero] at h
    exact h

Stage "posit.11" "작거나 같다끼리 곱하기" theorem par: 6
  teaches: "0 이상인 수 사이의 ≤ 둘을 변끼리 곱한다. 가운데 수 a * d를 두고 잇는다"
  hints: "a ≤ b이고 c ≤ d일 때 a * c ≤ b * d입니다. 다만 곱하는 수가 0 이상이어야 합니다. 가운데에 a * d를 두세요. a * c ≤ a * d이고 a * d ≤ b * d입니다."
         "mul_le_mul_left에 ha와 h2를 넣어 a * c ≤ a * d를, hd와 h1을 넣어 d * a ≤ d * b를 만듭니다. 둘째 것은 mul_comm에 d와 a, d와 b를 넣어 a * d ≤ b * d로 바꿉니다. 둘을 le_trans로 잇습니다."
         "have h3 := mul_le_mul_left ha h2, have h4 := mul_le_mul_left hd h1, rw [mul_comm d a] at h4, rw [mul_comm d b] at h4, have h5 := le_trans h3 h4, exact h5"
  theorem mul_le_mul (a b c d : R) (h1 : a ≤ b) (h2 : c ≤ d) (ha : 0 ≤ a) (hd : 0 ≤ d) : a * c ≤ b * d := by
    have h3 := mul_le_mul_left ha h2
    have h4 := mul_le_mul_left hd h1
    rw [mul_comm d a] at h4
    rw [mul_comm d b] at h4
    have h5 := le_trans h3 h4
    exact h5

Stage "posit.12" "양수의 역수" theorem par: 3
  teaches: "양수는 0이 아니므로 역수와 곱하면 1이다. 가정을 카드로 두 번 바꾼다"
  hints: "체 월드의 mul_inv는 a가 0이 아니라는 가정을 받습니다. 양수는 0이 아닙니다. 앞 월드에서 얻은 카드가 그 말을 해 줍니다."
         "apply에 ne_of_gt를 올려 h에 대면 h가 a ≠ 0이 됩니다. 거기에 mul_inv를 대면 a * a⁻¹ = 1이 됩니다."
         "apply ne_of_gt at h, apply mul_inv at h, exact h"
  theorem mul_inv_of_pos (a : R) (h : 0 < a) : a * a⁻¹ = 1 := by
    apply ne_of_gt at h
    apply mul_inv at h
    exact h

Stage "posit.13" "양수의 역수는 양수" theorem par: 15
  teaches: "양수의 역수는 양수다. 역수가 0이거나 음수이면 a * a⁻¹ = 1과 맞지 않는다"
  hints: "양수의 역수도 양수입니다. 0과 a⁻¹를 견주어 세 갈래로 나누세요. 역수가 0이면 곱이 0이라 1이 될 수 없습니다. 역수가 음수이면, 양변에 양수 a를 곱했을 때 1 < 0이 나옵니다."
         "have로 lt_trichotomy 0 a⁻¹와 mul_inv_of_pos hp를 꺼낸 뒤 cases로 가릅니다. 같은 갈래는 h를 거꾸로 써서 h2를 a * 0 = 1로 바꾸고 mul_zero와 zero_ne_one으로 False를 만듭니다. 음수 갈래는 mul_lt_mul_left에 hp와 h를 넣고 h2와 mul_zero로 줄이면 1 < 0입니다. zero_lt_one을 꺼내 lt_asymm에 함께 넣으면 False입니다."
         "have h := lt_trichotomy 0 a⁻¹, have h2 := mul_inv_of_pos hp, cases h, exact h, cases h, rw [← h] at h2, rw [mul_zero] at h2, apply zero_ne_one at h2, contradiction, have h3 := mul_lt_mul_left hp h, rw [h2] at h3, rw [mul_zero] at h3, have h4 := zero_lt_one, have h5 := lt_asymm h3 h4, contradiction"
  theorem inv_pos (a : R) (hp : 0 < a) : 0 < a⁻¹ := by
    have h := lt_trichotomy 0 a⁻¹
    have h2 := mul_inv_of_pos hp
    cases h
    exact h
    cases h
    rw [← h] at h2
    rw [mul_zero] at h2
    apply zero_ne_one at h2
    contradiction
    have h3 := mul_lt_mul_left hp h
    rw [h2] at h3
    rw [mul_zero] at h3
    have h4 := zero_lt_one
    have h5 := lt_asymm h3 h4
    contradiction

Stage "posit.14" "반" theorem par: 3
  teaches: "새 수 half(반)와 정의 카드 half_def: half는 1 + 1의 역수다. 반은 양수다"
  cards: [half_def]
  hints: "새 수 half는 반, 곧 2분의 1입니다. 정의 카드 half_def가 말하듯 1 + 1의 역수입니다. 뒤에서 어떤 양수를 둘로 나눌 때 씁니다. 먼저 반이 양수라는 것을 보이세요."
         "half_def로 목표의 half를 (1 + 1)⁻¹로 풉니다. apply에 inv_pos를 올리면 목표가 0 < 1 + 1이 되고, zero_lt_two를 내밀면 됩니다."
         "rw [half_def], apply inv_pos, exact zero_lt_two"
  theorem half_pos : (0 : R) < half := by
    rw [half_def]
    apply inv_pos
    exact zero_lt_two

Stage "posit.15" "연습: 반 둘은 하나" practice par: 6
  teaches: "half + half = 1. 1을 곱한 꼴로 적어 묶으면 1 + 1과 그 역수의 곱이다"
  hints: "반과 반을 더하면 1입니다. half를 1 * half로 적으면 둘을 (1 + 1) * half로 묶을 수 있습니다. 그것은 1 + 1과 그 역수의 곱입니다."
         "one_mul을 거꾸로 쓰면서 앞의 half를 눌러 1 * half로 바꾸고, 뒤의 half도 눌러 바꿉니다. add_mul을 거꾸로 써서 (1 + 1) * half로 묶고, half_def로 half를 풉니다. apply에 mul_inv_of_pos를 올리면 목표가 0 < 1 + 1이 되고, zero_lt_two를 내밉니다."
         "nth_rw 1 [← one_mul half], nth_rw 2 [← one_mul half], rw [← add_mul], rw [half_def], apply mul_inv_of_pos, exact zero_lt_two"
  theorem two_halves : half + half = (1 : R) := by
    nth_rw 1 [← one_mul half]
    nth_rw 2 [← one_mul half]
    rw [← add_mul]
    rw [half_def]
    apply mul_inv_of_pos
    exact zero_lt_two

Stage "posit.16" "반과 반을 더하면" theorem par: 4
  teaches: "a * half + a * half = a. 어떤 수든 똑같은 둘로 나눌 수 있다"
  hints: "a의 반과 a의 반을 더하면 a입니다. 극한을 다룰 때 허용되는 차이를 둘로 나눠 쓰는 데 이 카드가 쓰입니다. a로 묶으면 앞 판의 모양이 나옵니다."
         "mul_add를 거꾸로 써서 a * (half + half)로 묶습니다. two_halves로 half + half를 1로 바꾸고 mul_one으로 지웁니다."
         "rw [← mul_add], rw [two_halves], rw [mul_one], rfl"
  theorem half_add_half (a : R) : a * half + a * half = a := by
    rw [← mul_add]
    rw [two_halves]
    rw [mul_one]
    rfl

Stage "posit.17" "연습: 양수의 반은 양수" practice par: 3
  teaches: "양수의 반은 양수다. mul_pos를 목표에 대면 목표가 둘로 나뉜다"
  hints: "양수의 반도 양수입니다. 양수끼리의 곱이니까요."
         "apply에 mul_pos를 올리면 목표가 0 < a와 0 < half로 나뉩니다. h와 half_pos를 차례로 내밉니다."
         "apply mul_pos, exact h, exact half_pos"
  theorem mul_half_pos (a : R) (h : 0 < a) : 0 < a * half := by
    apply mul_pos
    exact h
    exact half_pos

Stage "posit.18" "둘보다 작은 양수" theorem par: 20
  teaches: "양수 둘이 있으면 둘 중 작은 쪽을 고를 수 있다. 그리고(∧)는 constructor로 나눠 보인다"
  tactics: ["constructor"]
  hints: "양수 a와 b가 있으면 e보다 작은 수는 a보다도 b보다도 작은 그런 양수 e가 있습니다. 둘 중 크지 않은 쪽을 내놓으면 됩니다. 어느 쪽이 작은지는 모르므로 le_or_lt로 나눕니다. 목표의 그리고(∧)는 constructor로 둘로 나눠 하나씩 보입니다."
         "have에 le_or_lt를 올리고 a와 b를 넣은 뒤 cases로 가릅니다. a ≤ b인 갈래는 use로 a를 내놓고 constructor로 나눕니다. 0 < a는 ha입니다. 뒤쪽은 intro를 두 번 해서 y와 h2: y < a를 받고, 다시 constructor로 나눠 h2와 lt_of_lt_of_le h2 h를 내밉니다. b < a인 갈래는 b를 내놓고 lt_trans로 같은 일을 합니다."
         "have h := le_or_lt a b, cases h, use a, constructor, exact ha, intro, intro, constructor, exact h2, have h3 := lt_of_lt_of_le h2 h, exact h3, use b, constructor, exact hb, intro, intro, constructor, have h3 := lt_trans h2 h, exact h3, exact h2"
  theorem exists_lt_both (a b : R) (ha : 0 < a) (hb : 0 < b) : ∃ e, 0 < e ∧ ∀ y, y < e → y < a ∧ y < b := by
    have h := le_or_lt a b
    cases h
    use a
    constructor
    exact ha
    intro
    intro
    constructor
    exact h2
    have h3 := lt_of_lt_of_le h2 h
    exact h3
    use b
    constructor
    exact hb
    intro
    intro
    constructor
    have h3 := lt_trans h2 h
    exact h3
    exact h2

Stage "posit.19" "보스: 양수끼리의 부등식을 곱하기" boss par: 5
  teaches: "양수 사이의 작다 둘을 변끼리 곱한다. 가운데 수 b * c를 두고 잇는다"
  hints: "a < b이고 c < d이며 a와 c가 양수이면 a * c < b * d입니다. 가운데에 b * c를 두세요. 뒤쪽 부등식에는 b가 양수라는 것이 필요합니다."
         "mul_lt_mul_right에 hc와 h1을 넣으면 a * c < b * c가 생깁니다. lt_trans에 ha와 h1을 넣어 0 < b를 만들고, mul_lt_mul_left에 그것과 h2를 넣으면 b * c < b * d가 생깁니다. 둘을 lt_trans로 잇습니다."
         "have h3 := mul_lt_mul_right hc h1, have h4 := lt_trans ha h1, have h5 := mul_lt_mul_left h4 h2, have h6 := lt_trans h3 h5, exact h6"
  unlocks: ["abs"]
  theorem mul_lt_mul (a b c d : R) (h1 : a < b) (h2 : c < d) (ha : 0 < a) (hc : 0 < c) : a * c < b * d := by
    have h3 := mul_lt_mul_right hc h1
    have h4 := lt_trans ha h1
    have h5 := mul_lt_mul_left h4 h2
    have h6 := lt_trans h3 h5
    exact h6

Stage "posit.c1" "도전: 사이에 있는 수" challenge par: 11 difficulty: 2
  teaches: "두 수 사이에는 언제나 다른 수가 있다. 둘을 더한 것의 반을 내놓는다"
  hints: "a < b이면 그 사이에 수가 하나 있습니다. 한가운데, 곧 a와 b를 더한 것의 반을 내놓으세요. a의 반 둘을 더하면 a이고 b의 반 둘을 더하면 b라는 것을 쓰면 양쪽을 다 보일 수 있습니다."
         "use로 (a + b) * half를 내놓고 add_mul로 폅니다. half_pos를 꺼내어 mul_lt_mul_right에 h와 함께 넣으면 a * half < b * half가 생깁니다. constructor로 나눈 뒤, 앞쪽은 양변 앞에 a * half를 더하고 half_add_half로 줄입니다. 뒤쪽은 양변 뒤에 b * half를 더하고 같은 카드로 줄입니다."
         "use (a + b) * half, rw [add_mul], have h2 := half_pos, have h3 := mul_lt_mul_right h2 h, constructor, have h4 := add_lt_add_left h3 (a * half), rw [half_add_half] at h4, exact h4, have h4 := add_lt_add_right h3 (b * half), rw [half_add_half] at h4, exact h4"
  theorem exists_between (a b : R) (h : a < b) : ∃ c, a < c ∧ c < b := by
    use (a + b) * half
    rw [add_mul]
    have h2 := half_pos
    have h3 := mul_lt_mul_right h2 h
    constructor
    have h4 := add_lt_add_left h3 (a * half)
    rw [half_add_half] at h4
    exact h4
    have h4 := add_lt_add_right h3 (b * half)
    rw [half_add_half] at h4
    exact h4

Stage "posit.c2" "도전: 역수는 뒤집힌다" challenge par: 15 difficulty: 3
  teaches: "양수 사이에서 a < b이면 b⁻¹ < a⁻¹다. 양변에 두 역수를 차례로 곱한다"
  hints: "양수끼리는 큰 수의 역수가 더 작습니다. 2 < 3이지만 3분의 1이 2분의 1보다 작습니다. a < b의 양변에 a⁻¹를 곱하고, 다시 b⁻¹를 곱하세요. 두 역수가 양수라는 것은 앞에서 보았습니다."
         "lt_trans로 0 < b를 만들고 inv_pos로 두 역수가 양수임을 꺼냅니다. mul_lt_mul_left에 h3과 h를 넣으면 a⁻¹ * a < a⁻¹ * b입니다. mul_comm과 mul_inv_of_pos로 왼쪽을 1로 바꿉니다. 다시 mul_lt_mul_left에 h4와 그 부등식을 넣고, mul_one으로 왼쪽을, mul_left_comm과 mul_comm과 mul_inv_of_pos와 mul_one으로 오른쪽을 정리합니다."
         "have h2 := lt_trans ha h, have h3 := inv_pos ha, have h4 := inv_pos h2, have h5 := mul_lt_mul_left h3 h, rw [mul_comm] at h5, have h6 := mul_inv_of_pos ha, rw [h6] at h5, have h7 := mul_lt_mul_left h4 h5, rw [mul_one] at h7, rw [mul_left_comm] at h7, rw [mul_comm b⁻¹ b] at h7, have h8 := mul_inv_of_pos h2, rw [h8] at h7, rw [mul_one] at h7, exact h7"
  theorem inv_lt_inv (a b : R) (ha : 0 < a) (h : a < b) : b⁻¹ < a⁻¹ := by
    have h2 := lt_trans ha h
    have h3 := inv_pos ha
    have h4 := inv_pos h2
    have h5 := mul_lt_mul_left h3 h
    rw [mul_comm] at h5
    have h6 := mul_inv_of_pos ha
    rw [h6] at h5
    have h7 := mul_lt_mul_left h4 h5
    rw [mul_one] at h7
    rw [mul_left_comm] at h7
    rw [mul_comm b⁻¹ b] at h7
    have h8 := mul_inv_of_pos h2
    rw [h8] at h7
    rw [mul_one] at h7
    exact h7

Stage "abs.1" "절댓값" theorem par: 4
  teaches: "새 기호 abs(절댓값)와 정의 카드 abs_of_nonneg: 0 이상인 수의 절댓값은 그 수다"
  cards: [abs_of_nonneg]
  hints: "abs a는 a의 절댓값, 곧 0에서 a까지의 거리입니다. 정의는 둘로 나뉘어 있습니다. 첫째 카드 abs_of_nonneg는 a가 0 이상이면 abs a = a라고 말합니다. 이 카드는 0 ≤ a 꼴의 가정을 받습니다. 1에 대해 그런 가정을 만들어 보세요."
         "have에 zero_lt_one을 올려 꺼내고, apply에 le_of_lt를 올려 대면 0 ≤ 1이 됩니다. 거기에 abs_of_nonneg를 대면 abs 1 = 1이 됩니다."
         "have h := zero_lt_one, apply le_of_lt at h, apply abs_of_nonneg at h, exact h"
  theorem abs_one : abs (1 : R) = 1 := by
    have h := zero_lt_one
    apply le_of_lt at h
    apply abs_of_nonneg at h
    exact h

Stage "abs.2" "연습: 0의 절댓값" practice par: 2
  teaches: "abs 0 = 0. 카드를 목표에 대면 0 ≤ 0이 남는다"
  hints: "0의 절댓값은 0입니다. 이번에는 카드를 목표에 대 보세요."
         "apply에 abs_of_nonneg를 올리면 목표가 0 ≤ 0이 됩니다. apply에 le_refl을 올리면 닫힙니다."
         "apply abs_of_nonneg, apply le_refl"
  theorem abs_zero : abs (0 : R) = 0 := by
    apply abs_of_nonneg
    apply le_refl

Stage "abs.3" "음수의 절댓값" theorem par: 5
  teaches: "정의 카드 abs_of_neg: 음수의 절댓값은 부호를 뗀 수다"
  cards: [abs_of_neg]
  hints: "정의의 둘째 카드 abs_of_neg는 a가 음수이면 abs a = -a라고 말합니다. 음수에 반대수를 붙이면 양수가 되니, 부호를 떼는 셈입니다. -1에 써 보세요."
         "have에 zero_lt_one을 올려 꺼내고, neg_neg_of_pos를 대면 -1 < 0이 됩니다. 거기에 abs_of_neg를 대면 abs (-1) = - -1이 되고, neg_neg로 겹친 부호를 지웁니다."
         "have h := zero_lt_one, apply neg_neg_of_pos at h, apply abs_of_neg at h, rw [neg_neg] at h, exact h"
  no_card
  theorem abs_neg_one : abs (-1 : R) = 1 := by
    have h := zero_lt_one
    apply neg_neg_of_pos at h
    apply abs_of_neg at h
    rw [neg_neg] at h
    exact h

Stage "abs.4" "절댓값은 음수가 아니다" theorem par: 10
  teaches: "절댓값은 언제나 0 이상이다. 0 이상일 때와 음수일 때로 나눠 정의를 쓴다"
  hints: "절댓값은 거리이므로 음수가 될 수 없습니다. 절댓값을 다룰 때는 늘 같은 길을 갑니다. 속의 수가 0 이상인지 음수인지 나누고, 갈래마다 맞는 정의 카드로 abs를 벗깁니다."
         "have에 le_or_lt를 올리고 0과 a를 넣은 뒤 cases로 가릅니다. 0 ≤ a인 갈래는 abs_of_nonneg h로 등식을 꺼내 목표를 바꾸면 h가 곧 목표입니다. a < 0인 갈래는 abs_of_neg h로 바꾸면 목표가 0 ≤ -a이고, le_of_lt와 neg_pos_of_neg로 닫습니다."
         "have h := le_or_lt 0 a, cases h, have h2 := abs_of_nonneg h, rw [h2], exact h, have h2 := abs_of_neg h, rw [h2], apply le_of_lt, apply neg_pos_of_neg, exact h"
  theorem abs_nonneg (a : R) : 0 ≤ abs a := by
    have h := le_or_lt 0 a
    cases h
    have h2 := abs_of_nonneg h
    rw [h2]
    exact h
    have h2 := abs_of_neg h
    rw [h2]
    apply le_of_lt
    apply neg_pos_of_neg
    exact h

Stage "abs.5" "0 이하인 수의 절댓값" theorem par: 8
  teaches: "a ≤ 0이면 abs a = -a다. 0일 때는 첫째 정의 카드로 닫는다"
  hints: "둘째 정의 카드는 음수만 말합니다. a가 0일 때도 abs a = -a는 참입니다. 양쪽이 다 0이니까요. 가정을 풀어서 나누세요."
         "le_def를 h에 써서 풀고 cases로 가릅니다. 음수 갈래는 abs_of_neg를 목표에 댑니다. 0인 갈래는 h로 a를 0으로 바꾸고 neg_zero를 쓰면 abs 0 = 0이 남습니다. abs_of_nonneg를 대고 le_refl로 닫습니다."
         "rw [le_def] at h, cases h, apply abs_of_neg, exact h, rw [h], rw [neg_zero], apply abs_of_nonneg, apply le_refl"
  theorem abs_of_nonpos (a : R) (h : a ≤ 0) : abs a = -a := by
    rw [le_def] at h
    cases h
    apply abs_of_neg
    exact h
    rw [h]
    rw [neg_zero]
    apply abs_of_nonneg
    apply le_refl

Stage "abs.6" "수는 제 절댓값 이하" theorem par: 9
  teaches: "a ≤ abs a. 음수일 때는 0을 사이에 두고 잇는다"
  hints: "어떤 수든 제 절댓값보다 크지 않습니다. 0 이상이면 둘이 같습니다. 음수이면 a는 0보다 작고 절댓값은 0 이상입니다."
         "have에 le_or_lt를 올리고 0과 a를 넣은 뒤 cases로 가릅니다. 0 ≤ a인 갈래는 abs_of_nonneg h로 바꿔 쓰면 le_refl입니다. a < 0인 갈래는 abs_nonneg a를 꺼내고 lt_of_lt_of_le에 h와 함께 넣어 a < abs a를 만든 뒤 le_of_lt로 넘깁니다."
         "have h := le_or_lt 0 a, cases h, have h2 := abs_of_nonneg h, rw [h2], apply le_refl, have h2 := abs_nonneg a, have h3 := lt_of_lt_of_le h h2, apply le_of_lt, exact h3"
  theorem le_abs_self (a : R) : a ≤ abs a := by
    have h := le_or_lt 0 a
    cases h
    have h2 := abs_of_nonneg h
    rw [h2]
    apply le_refl
    have h2 := abs_nonneg a
    have h3 := lt_of_lt_of_le h h2
    apply le_of_lt
    exact h3

Stage "abs.7" "반대수의 절댓값" theorem par: 20
  teaches: "abs (-a) = abs a. 음수, 0, 양수의 세 갈래에서 양쪽의 abs를 벗긴다"
  hints: "a와 -a는 0에서 같은 거리에 있습니다. 세 갈래로 나누세요. 갈래마다 a와 -a 가운데 하나는 음수이고 하나는 양수입니다."
         "have에 lt_trichotomy를 올리고 a와 0을 넣은 뒤 cases로 가릅니다. a < 0인 갈래는 abs_of_neg h로 오른쪽을 -a로 바꾸고, abs_of_nonneg를 목표에 댄 뒤 le_of_lt와 neg_pos_of_neg로 닫습니다. 0인 갈래는 h로 바꿔 쓰고 neg_zero를 씁니다. 양수 갈래는 neg_neg_of_pos로 -a < 0을 만들어 왼쪽을 - -a로 바꾸고 neg_neg로 지운 뒤, 오른쪽을 abs_of_nonneg로 벗깁니다."
         "have h := lt_trichotomy a 0, cases h, have h2 := abs_of_neg h, rw [h2], apply abs_of_nonneg, apply le_of_lt, apply neg_pos_of_neg, exact h, cases h, rw [h], rw [neg_zero], rfl, have h2 := neg_neg_of_pos h, have h3 := abs_of_neg h2, rw [h3], rw [neg_neg], have h4 := le_of_lt h, have h5 := abs_of_nonneg h4, rw [h5], rfl"
  theorem abs_neg (a : R) : abs (-a) = abs a := by
    have h := lt_trichotomy a 0
    cases h
    have h2 := abs_of_neg h
    rw [h2]
    apply abs_of_nonneg
    apply le_of_lt
    apply neg_pos_of_neg
    exact h
    cases h
    rw [h]
    rw [neg_zero]
    rfl
    have h2 := neg_neg_of_pos h
    have h3 := abs_of_neg h2
    rw [h3]
    rw [neg_neg]
    have h4 := le_of_lt h
    have h5 := abs_of_nonneg h4
    rw [h5]
    rfl

Stage "abs.8" "연습: 반대수도 절댓값 이하" practice par: 2
  teaches: "-a ≤ abs a. 오른쪽을 abs (-a)로 바꾸면 앞에서 본 꼴이다"
  hints: "-a도 a의 절댓값보다 크지 않습니다. 앞 판의 카드로 오른쪽을 -a의 절댓값으로 바꿔 보세요."
         "abs_neg를 거꾸로 써서 abs a를 abs (-a)로 바꾸면 목표가 -a ≤ abs (-a)입니다. apply에 le_abs_self를 올리면 닫힙니다."
         "rw [← abs_neg], apply le_abs_self"
  theorem neg_le_abs (a : R) : -a ≤ abs a := by
    rw [← abs_neg]
    apply le_abs_self

Stage "abs.9" "절댓값이 작다는 것" theorem par: 8
  teaches: "a ≤ b이고 -a ≤ b이면 abs a ≤ b다. 절댓값에 대한 부등식을 abs 없는 둘로 바꾼다"
  hints: "abs a ≤ b를 보이려면 a ≤ b와 -a ≤ b를 보이면 됩니다. 절댓값은 a와 -a 가운데 하나이기 때문입니다. 이 카드가 있으면 절댓값을 벗긴 채로 일할 수 있습니다."
         "have에 le_or_lt를 올리고 0과 a를 넣은 뒤 cases로 가릅니다. 0 ≤ a인 갈래는 abs_of_nonneg h로 바꿔 쓰면 h1이 곧 목표입니다. a < 0인 갈래는 abs_of_neg h로 바꿔 쓰면 h2가 곧 목표입니다."
         "have h3 := le_or_lt 0 a, cases h3, have h4 := abs_of_nonneg h3, rw [h4], exact h1, have h4 := abs_of_neg h3, rw [h4], exact h2"
  theorem abs_le_of (a b : R) (h1 : a ≤ b) (h2 : -a ≤ b) : abs a ≤ b := by
    have h3 := le_or_lt 0 a
    cases h3
    have h4 := abs_of_nonneg h3
    rw [h4]
    exact h1
    have h4 := abs_of_neg h3
    rw [h4]
    exact h2

Stage "abs.10" "연습: 작다로도" practice par: 8
  teaches: "같은 길을 <로 한 번 더 걷는다"
  hints: "작거나 같다 대신 작다여도 같은 길입니다."
         "have에 le_or_lt를 올리고 0과 a를 넣은 뒤 cases로 가릅니다. 갈래마다 맞는 정의 카드로 abs a를 바꾸면 h1과 h2가 곧 목표입니다."
         "have h3 := le_or_lt 0 a, cases h3, have h4 := abs_of_nonneg h3, rw [h4], exact h1, have h4 := abs_of_neg h3, rw [h4], exact h2"
  theorem abs_lt_of (a b : R) (h1 : a < b) (h2 : -a < b) : abs a < b := by
    have h3 := le_or_lt 0 a
    cases h3
    have h4 := abs_of_nonneg h3
    rw [h4]
    exact h1
    have h4 := abs_of_neg h3
    rw [h4]
    exact h2

Stage "abs.11" "0 이상인 수는 밖으로" theorem par: 16
  teaches: "a가 0 이상이면 abs (a * b) = a * abs b다. b의 부호로 나눈다"
  hints: "곱의 절댓값을 다루는 첫걸음입니다. a가 0 이상이면 a를 절댓값 밖으로 꺼낼 수 있습니다. b가 0 이상인지 음수인지 나누세요. 음수일 때는 a * b가 0 이하입니다."
         "have에 le_or_lt를 올리고 0과 b를 넣은 뒤 cases로 가릅니다. 0 ≤ b인 갈래는 mul_nonneg로 0 ≤ a * b를 만들어 왼쪽을 벗기고, abs_of_nonneg h2로 오른쪽을 벗깁니다. b < 0인 갈래는 abs_of_neg h2로 오른쪽을 a * -b로 바꾸고 mul_neg로 -(a * b)로 만든 뒤 abs_of_nonpos를 목표에 댑니다. 남은 a * b ≤ 0은 mul_le_mul_left에 h와 b ≤ 0을 넣고 mul_zero로 줄여 만듭니다."
         "have h2 := le_or_lt 0 b, cases h2, have h3 := mul_nonneg h h2, have h4 := abs_of_nonneg h3, rw [h4], have h5 := abs_of_nonneg h2, rw [h5], rfl, have h3 := abs_of_neg h2, rw [h3], rw [mul_neg], apply abs_of_nonpos, have h4 := le_of_lt h2, have h5 := mul_le_mul_left h h4, rw [mul_zero] at h5, exact h5"
  theorem abs_mul_of_nonneg (a b : R) (h : 0 ≤ a) : abs (a * b) = a * abs b := by
    have h2 := le_or_lt 0 b
    cases h2
    have h3 := mul_nonneg h h2
    have h4 := abs_of_nonneg h3
    rw [h4]
    have h5 := abs_of_nonneg h2
    rw [h5]
    rfl
    have h3 := abs_of_neg h2
    rw [h3]
    rw [mul_neg]
    apply abs_of_nonpos
    have h4 := le_of_lt h2
    have h5 := mul_le_mul_left h h4
    rw [mul_zero] at h5
    exact h5

Stage "abs.12" "곱의 절댓값" theorem par: 14
  teaches: "abs (a * b) = abs a * abs b. a가 음수이면 부호를 b로 넘겨 앞 판의 카드를 쓴다"
  hints: "곱의 절댓값은 절댓값의 곱입니다. a가 0 이상이면 앞 판 그대로입니다. a가 음수이면 a * b를 (-a) * (-b)로 바꿔 적으세요. -a는 양수이고, -b의 절댓값은 b의 절댓값과 같습니다."
         "have에 le_or_lt를 올리고 0과 a를 넣은 뒤 cases로 가릅니다. 0 ≤ a인 갈래는 abs_of_nonneg h로 바꿔 쓰고 abs_mul_of_nonneg를 댑니다. a < 0인 갈래는 abs_of_neg h로 바꿔 쓴 뒤, neg_mul_neg를 거꾸로 써서(a * b를 눌러) 왼쪽을 abs (-a * -b)로, abs_neg를 거꾸로 써서(abs b를 눌러) 오른쪽을 -a * abs (-b)로 바꿉니다. abs_mul_of_nonneg를 대면 0 ≤ -a가 남습니다."
         "have h := le_or_lt 0 a, cases h, have h2 := abs_of_nonneg h, rw [h2], apply abs_mul_of_nonneg, exact h, have h2 := abs_of_neg h, rw [h2], rw [← neg_mul_neg a b], rw [← abs_neg b], apply abs_mul_of_nonneg, apply le_of_lt, apply neg_pos_of_neg, exact h"
  theorem abs_mul (a b : R) : abs (a * b) = abs a * abs b := by
    have h := le_or_lt 0 a
    cases h
    have h2 := abs_of_nonneg h
    rw [h2]
    apply abs_mul_of_nonneg
    exact h
    have h2 := abs_of_neg h
    rw [h2]
    rw [← neg_mul_neg a b]
    rw [← abs_neg b]
    apply abs_mul_of_nonneg
    apply le_of_lt
    apply neg_pos_of_neg
    exact h

Stage "abs.13" "보스: 삼각부등식" boss par: 8
  teaches: "abs (a + b) ≤ abs a + abs b. 절댓값을 벗기는 카드를 대면 부등식끼리 더하기 둘이 된다"
  hints: "삼각부등식입니다. 더한 것의 절댓값은 절댓값을 더한 것보다 크지 않습니다. 극한의 거의 모든 증명이 이 부등식에 기대고 있습니다. 갈래를 나눌 필요는 없습니다. abs_le_of를 목표에 대면 절댓값 없는 부등식 둘이 남습니다."
         "apply에 abs_le_of를 올리면 목표가 a + b ≤ abs a + abs b와 -(a + b) ≤ abs a + abs b로 나뉩니다. 첫째는 add_le_add를 대고 le_abs_self를 두 번 댑니다. 둘째는 neg_add_distrib로 -a + -b로 편 뒤 add_le_add를 대고 neg_le_abs를 두 번 댑니다."
         "apply abs_le_of, apply add_le_add, apply le_abs_self, apply le_abs_self, rw [neg_add_distrib], apply add_le_add, apply neg_le_abs, apply neg_le_abs"
  unlocks: ["limit"]
  theorem abs_add (a b : R) : abs (a + b) ≤ abs a + abs b := by
    apply abs_le_of
    apply add_le_add
    apply le_abs_self
    apply le_abs_self
    rw [neg_add_distrib]
    apply add_le_add
    apply neg_le_abs
    apply neg_le_abs

Stage "abs.c1" "도전: 절댓값의 절댓값" challenge par: 2 difficulty: 1
  teaches: "abs (abs a) = abs a"
  hints: "절댓값을 두 번 씌워도 그대로입니다. 속에 든 것이 이미 0 이상이기 때문입니다."
         "apply에 abs_of_nonneg를 올리면 목표가 0 ≤ abs a가 됩니다. abs_nonneg를 대면 닫힙니다."
         "apply abs_of_nonneg, apply abs_nonneg"
  theorem abs_abs (a : R) : abs (abs a) = abs a := by
    apply abs_of_nonneg
    apply abs_nonneg

Stage "abs.c2" "도전: 거리는 순서를 가리지 않는다" challenge par: 3 difficulty: 2
  teaches: "abs (a - b) = abs (b - a). 두 수 사이의 거리"
  hints: "abs (a - b)는 a와 b 사이의 거리입니다. 어느 쪽에서 재도 같습니다. a - b와 b - a는 서로 반대수입니다."
         "더하기와 빼기 월드의 카드 neg_sub를 거꾸로 쓰면 왼쪽의 a - b가 -(b - a)로 바뀝니다. abs_neg로 부호를 지웁니다."
         "rw [← neg_sub], rw [abs_neg], rfl"
  theorem abs_sub_comm (a b : R) : abs (a - b) = abs (b - a) := by
    rw [← neg_sub]
    rw [abs_neg]
    rfl

Stage "abs.c3" "도전: 절댓값이 0이면" challenge par: 9 difficulty: 3
  teaches: "abs a = 0이면 a = 0이다. a ≤ 0과 0 ≤ a를 따로 만들어 맞붙인다"
  hints: "0에서의 거리가 0이면 그 수는 0입니다. 갈래를 나누지 않고도 됩니다. a도 -a도 절댓값 이하라는 두 카드에서 a ≤ 0과 0 ≤ a를 만들고, 양쪽에서 작거나 같으면 같다는 카드로 맞붙이세요."
         "le_abs_self a와 neg_le_abs a를 꺼내고, h로 두 곳의 abs a를 0으로 바꾸면 a ≤ 0과 -a ≤ 0이 됩니다. add_le_add_right에 둘째 것과 a를 넣고 neg_add와 zero_add로 줄이면 0 ≤ a입니다. le_antisymm에 둘을 넣으면 a = 0입니다."
         "have h2 := le_abs_self a, have h3 := neg_le_abs a, rw [h] at h2, rw [h] at h3, have h4 := add_le_add_right h3 a, rw [neg_add] at h4, rw [zero_add] at h4, have h5 := le_antisymm h2 h4, exact h5"
  theorem eq_zero_of_abs_eq_zero (a : R) (h : abs a = 0) : a = 0 := by
    have h2 := le_abs_self a
    have h3 := neg_le_abs a
    rw [h] at h2
    rw [h] at h3
    have h4 := add_le_add_right h3 a
    rw [neg_add] at h4
    rw [zero_add] at h4
    have h5 := le_antisymm h2 h4
    exact h5

end Rng

namespace Garden

def World.less : WorldData where
  id := "less"
  name := "크기 비교"
  requires := List.cons "field.12" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" List.nil
  stages := List.cons Stage.«less.1» <|
    List.cons Stage.«less.2» <|
    List.cons Stage.«less.3» <|
    List.cons Stage.«less.4» <|
    List.cons Stage.«less.5» <|
    List.cons Stage.«less.6» <|
    List.cons Stage.«less.7» <|
    List.cons Stage.«less.8» <|
    List.cons Stage.«less.9» <|
    List.cons Stage.«less.10» <|
    List.cons Stage.«less.11» <|
    List.cons Stage.«less.12» <|
    List.cons Stage.«less.13» <|
    List.cons Stage.«less.14» <|
    List.cons Stage.«less.15» <|
    List.cons Stage.«less.16» <|
    List.cons Stage.«less.17» <|
    List.cons Stage.«less.18» <|
    List.cons Stage.«less.19» <|
    List.cons Stage.«less.c1» <|
    List.cons Stage.«less.c2» <|
    List.cons Stage.«less.c3» List.nil

def World.posit : WorldData where
  id := "posit"
  name := "양수와 곱"
  requires := List.cons "less.19" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" List.nil
  stages := List.cons Stage.«posit.1» <|
    List.cons Stage.«posit.2» <|
    List.cons Stage.«posit.3» <|
    List.cons Stage.«posit.4» <|
    List.cons Stage.«posit.5» <|
    List.cons Stage.«posit.6» <|
    List.cons Stage.«posit.7» <|
    List.cons Stage.«posit.8» <|
    List.cons Stage.«posit.9» <|
    List.cons Stage.«posit.10» <|
    List.cons Stage.«posit.11» <|
    List.cons Stage.«posit.12» <|
    List.cons Stage.«posit.13» <|
    List.cons Stage.«posit.14» <|
    List.cons Stage.«posit.15» <|
    List.cons Stage.«posit.16» <|
    List.cons Stage.«posit.17» <|
    List.cons Stage.«posit.18» <|
    List.cons Stage.«posit.19» <|
    List.cons Stage.«posit.c1» <|
    List.cons Stage.«posit.c2» List.nil

def World.abs : WorldData where
  id := "abs"
  name := "절댓값"
  requires := List.cons "posit.19" List.nil
  tree := "real"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "half" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "neg" <| List.cons "*" <| List.cons "⁻¹" <| List.cons "abs" List.nil
  stages := List.cons Stage.«abs.1» <|
    List.cons Stage.«abs.2» <|
    List.cons Stage.«abs.3» <|
    List.cons Stage.«abs.4» <|
    List.cons Stage.«abs.5» <|
    List.cons Stage.«abs.6» <|
    List.cons Stage.«abs.7» <|
    List.cons Stage.«abs.8» <|
    List.cons Stage.«abs.9» <|
    List.cons Stage.«abs.10» <|
    List.cons Stage.«abs.11» <|
    List.cons Stage.«abs.12» <|
    List.cons Stage.«abs.13» <|
    List.cons Stage.«abs.c1» <|
    List.cons Stage.«abs.c2» <|
    List.cons Stage.«abs.c3» List.nil

end Garden
