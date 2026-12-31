module

prelude
public import Garden.World.Set
import Garden.StageCmd
import Garden.Tactic

/-!
# 함수 (논리 나무의 가지 월드. 본줄기 18스테이지와 보스, 도전 4)

집합 보스가 연다. 새 글자는 함수 `f` 와 `g` 다. 둘 다 원소를 원소로 보내고(`U → U`), 어떤 함수인지는
정하지 않는다(`opaque`). 그래서 판에서 `f` 에 대해 아는 것은 그 판의 가정뿐이고, 증명한 것은 그런
가정을 만족하는 어떤 함수에나 참이다.

"단사", "전사" 같은 말은 정의로 감싸지 않고 가정과 목표에 풀어 적는다:

* 단사: `∀ x y, f x = f y → x = y` (다른 둘을 같은 곳으로 보내지 않는다)
* 전사: `∀ y, ∃ x, f x = y` (모든 원소가 f 의 값으로 나온다)

화면에 보이는 것이 곧 쓸 수 있는 것이라, 정의를 펼치는 수가 따로 필요 없다. `∀` 가정은 화살표 카드처럼
`apply … at` 과 `apply` 로 쓰고, 수를 넣어 꺼낼 때는 `have` 로 쓴다.

새 조작은 없다. 논리 나무에서 처음 쓰는 `use`(8번)와 `obtain`(9번)의 택틱 카드를 그 판이 준다.

판의 id 는 만든 차례이고 화면 번호와 다르다(연습 판 셋을 사이에 끼웠다). 아래는 id 다.

* `fn.1`~`fn.2`: 함수와 합성. `fn.3`~`fn.5`: 단사. `fn.6`~`fn.7`: 되돌리는 함수.
* `fn.8`~`fn.10`: 전사, `use` 와 `obtain`. `fn.11`~`fn.14`: 합성과 단사, 전사.
* `fn.15`: 두 번 해도 그대로인 함수. 보스 `fn.16`: 양쪽에서 되돌릴 수 있으면 단사이고 전사.
-/

public section

namespace Sets

/-- A function of the stages: it sends elements to elements. Nothing is known about it but
what a stage assumes, so what a stage proves holds for every function with those properties. -/
opaque f : U → U := fun x => x

/-- A second function, for composing with `f`. -/
opaque g : U → U := fun x => x

/-- A function that sends every element to a set, for Cantor's diagonal (`fn.c4`). -/
opaque F : U → Set U := fun _ _ => True

Stage "fn.1" "같은 것을 넣으면" theorem par: 2
  teaches: "새 글자 f: 원소를 원소로 보내는 함수. 같은 것을 넣으면 같은 것이 나온다"
  hints: "새 글자 f가 나왔습니다. f는 함수입니다. 원소 a를 넣으면 원소 f a가 나오고, 이것을 \"f가 a를 f a로 보낸다\"고 말합니다. f가 어떤 함수인지는 정해져 있지 않습니다. 아는 것은 a와 b가 같다는 가정 h뿐입니다."
         "h로 목표의 a를 b로 바꾸면 양변이 f b로 일치합니다."
         "rw [h], rfl"
  no_card
  theorem fn_congr (a b : U) (h : a = b) : f a = f b := by
    rw [h]
    rfl

Stage "fn.2" "이어서 보내기" theorem par: 2
  teaches: "함수 둘을 이어서 쓴다. g (f a) 는 a 를 f 로 보낸 다음 g 로 보낸 것"
  hints: "함수가 하나 더 나왔습니다. g (f a)는 a를 먼저 f로 보내고, 그 결과를 다시 g로 보낸 것입니다. 이것을 f와 g의 합성이라고 합니다. f가 a와 b를 같은 곳으로 보냈다면, 거기에 g를 이어도 같은 곳으로 갑니다."
         "h로 목표의 f a를 f b로 바꾸면 양변이 일치합니다."
         "rw [h], rfl"
  no_card
  theorem comp_congr (a b : U) (h : f a = f b) : g (f a) = g (f b) := by
    rw [h]
    rfl

Stage "fn.3" "단사" theorem par: 2
  teaches: "단사: 같은 곳으로 간 둘은 같은 원소. 가정 hf 를 화살표 카드처럼 쓴다"
  hints: "가정 hf는 \"f x와 f y가 같으면 x와 y가 같다\"가 모든 x, y에 대해 성립한다고 말합니다. 서로 다른 둘을 같은 곳으로 보내지 않는다는 뜻이고, 이런 함수를 단사라고 합니다. hf는 화살표 카드처럼 쓸 수 있습니다."
         "apply에 hf를 올려서 h에 대면 h가 a = b로 바뀝니다. 그대로 내밀면 됩니다."
         "apply hf at h, exact h"
  no_card
  theorem inj_use (a b : U) (hf : ∀ x y, f x = f y → x = y) (h : f a = f b) : a = b := by
    apply hf at h
    exact h

Stage "fn.inj2" "연습: 두 겹 벗기기" practice par: 3
  teaches: "단사 가정을 두 번 쓴다"
  hints: "f를 두 번 한 것이 같습니다. 단사 가정 hf는 f 한 겹을 벗겨 줍니다."
         "hf를 h에 대면 h가 f a = f b가 되고, 한 번 더 대면 a = b가 됩니다."
         "apply hf at h, apply hf at h, exact h"
  no_card
  theorem inj_twice (a b : U) (hf : ∀ x y, f x = f y → x = y) (h : f (f a) = f (f b)) : a = b := by
    apply hf at h
    apply hf at h
    exact h

Stage "fn.4" "다른 둘은 다른 곳으로" theorem par: 4
  teaches: "단사를 뒤집어 읽는다: 다른 둘은 다른 곳으로 간다"
  hints: "f가 단사이고 a와 b가 다르면 f a와 f b도 다릅니다. 목표 f a ≠ f b는 \"f a = f b이면 모순\"이라는 화살표이므로 intro로 받을 수 있습니다."
         "intro로 h2: f a = f b를 받으면 목표는 False입니다. hf를 h2에 대면 a = b가 되고, 거기에 h를 대면 False가 됩니다."
         "intro, apply hf at h2, apply h at h2, exact h2"
  no_card
  theorem inj_ne (a b : U) (hf : ∀ x y, f x = f y → x = y) (h : a ≠ b) : f a ≠ f b := by
    intro
    apply hf at h2
    apply h at h2
    exact h2

Stage "fn.5" "단사를 목표에 쓰기" theorem par: 4
  teaches: "목표 a = b 에 단사 가정을 대면 목표가 f a = f b 로 바뀐다"
  hints: "이번에는 hf를 목표에 씁니다. a = b를 보이려면, f가 단사이므로 f a = f b만 보이면 충분합니다."
         "apply에 hf를 올려서 목표에 대면 목표가 f a = f b가 됩니다. h로 f a를 c로 바꾸고, h2를 거꾸로 써서 맞추세요."
         "apply hf, rw [h], rw [h2], rfl"
  no_card
  theorem inj_goal (a b c : U) (hf : ∀ x y, f x = f y → x = y) (h : f a = c) (h2 : f b = c) : a = b := by
    apply hf
    rw [h]
    rw [h2]
    rfl

Stage "fn.6" "되돌리는 함수" theorem par: 3
  teaches: "g 가 f 를 되돌린다(g (f x) = x). 가정 hg 는 바꿔 쓰기 카드처럼 쓴다"
  hints: "가정 hg는 f로 보낸 것을 g가 제자리로 되돌린다고 말합니다. 등식으로 끝나는 가정이므로 바꿔 쓰기에 쓸 수 있습니다. 이런 g를 f의 왼쪽 역함수라고 합니다. f a = b에서 g b = a를 얻으세요."
         "h를 거꾸로 써서 목표의 b를 f a로 바꾸면 g (f a) = a가 됩니다. hg로 왼쪽을 a로 바꾸면 끝납니다."
         "rw [← h], rw [hg], rfl"
  no_card
  theorem undo_use (a b : U) (hg : ∀ x, g (f x) = x) (h : f a = b) : g b = a := by
    rw [← h]
    rw [hg]
    rfl

Stage "fn.7" "되돌릴 수 있으면 단사" theorem par: 5
  teaches: "되돌리는 함수가 있으면 단사. have 로 가정에 원소를 넣어 꺼낸다"
  hints: "g가 f를 되돌리면 f는 단사입니다. f a = f b라면 양쪽을 g로 되돌려서 a = b를 얻을 수 있기 때문입니다. hg에 a를 넣은 등식 g (f a) = a에서 시작하세요."
         "have에 hg를 올리고 a를 넣으면 h2: g (f a) = a가 생깁니다. h로 h2의 f a를 f b로 바꾸고, hg로 g (f b)를 b로 바꾸면 h2는 b = a입니다. h2로 목표의 b를 a로 바꾸면 끝납니다."
         "have h2 := hg a, rw [h] at h2, rw [hg] at h2, rw [h2], rfl"
  no_card
  theorem inj_of_undo (a b : U) (hg : ∀ x, g (f x) = x) (h : f a = f b) : a = b := by
    have h2 := hg a
    rw [h] at h2
    rw [hg] at h2
    rw [h2]
    rfl

Stage "fn.8" "f의 값으로 나오는 원소" theorem par: 2
  teaches: "새 택틱 use: \"어떤 x 가 있다\"는 목표에 그 x 를 내놓는다"
  tactics: ["use"]
  hints: "목표 ∃ x, f x = b는 \"f로 보내면 b가 되는 x가 있다\"는 뜻입니다. 그런 x를 직접 찾아서 내놓으면 됩니다. 새 택틱 use가 그 일을 합니다."
         "가정 h가 f a = b라고 말합니다. use로 a를 내놓으면 목표가 f a = b가 됩니다."
         "use a, exact h"
  no_card
  theorem range_use (a b : U) (h : f a = b) : ∃ x, f x = b := by
    use a
    exact h

Stage "fn.use2" "연습: 이어서 보낸 값" practice par: 3
  teaches: "use 로 내놓은 다음 남은 등식을 맞춘다"
  hints: "f로 보낸 다음 g로 보내면 g b가 되는 원소를 찾으세요. 가정 h가 실마리입니다."
         "use로 a를 내놓으면 목표가 g (f a) = g b가 됩니다. h로 f a를 b로 바꾸면 양변이 일치합니다."
         "use a, rw [h], rfl"
  no_card
  theorem range_comp (a b : U) (h : f a = b) : ∃ x, g (f x) = g b := by
    use a
    rw [h]
    rfl

Stage "fn.9" "전사" theorem par: 5
  teaches: "전사: 모든 원소가 f 의 값으로 나온다. 새 택틱 obtain 으로 그 x 를 꺼낸다"
  tactics: ["obtain"]
  hints: "가정 hf는 어떤 y를 잡아도 f x = y인 x가 있다고 말합니다. 모든 원소가 f의 값으로 나온다는 뜻이고, 이런 함수를 전사라고 합니다. hf에 b를 넣으면 \"f x = b인 x가 있다\"를 얻고, 새 택틱 obtain이 그 x를 꺼내 줍니다."
         "have에 hf를 올리고 b를 넣으면 h: ∃ x, f x = b가 생깁니다. obtain으로 h에서 원소 c와 hc: f c = b를 꺼내세요. use로 c를 내놓고 hc로 바꾸면 끝납니다."
         "have h := hf b, obtain h, use c, rw [hc], rfl"
  no_card
  theorem surj_use (b : U) (hf : ∀ y, ∃ x, f x = y) : ∃ x, g (f x) = g b := by
    have h := hf b
    obtain h
    use c
    rw [hc]
    rfl

Stage "fn.obtain2" "연습: 두 번 거슬러 오르기" practice par: 7
  teaches: "전사 가정을 두 번 쓴다. 꺼낸 원소에서 한 번 더 꺼낸다"
  hints: "f가 전사이면 f를 두 번 한 것도 전사입니다. a로 가는 원소를 꺼내고, 그 원소로 가는 원소를 다시 꺼내세요."
         "have로 hf에 a를 넣어 obtain하면 c와 hc: f c = a가 생깁니다. 다시 have로 hf에 c를 넣어 obtain하면 d와 hd: f d = c가 생깁니다. use로 d를 내놓고 hd로 바꾼 다음 hc를 내밀면 됩니다."
         "have h := hf a, obtain h, have h := hf c, obtain h, use d, rw [hd], exact hc"
  no_card
  theorem surj_twice (a : U) (hf : ∀ y, ∃ x, f x = y) : ∃ x, f (f x) = a := by
    have h := hf a
    obtain h
    have h := hf c
    obtain h
    use d
    rw [hd]
    exact hc

Stage "fn.10" "오른쪽에서 되돌리면 전사" theorem par: 4
  teaches: "f (g y) = y 이면 f 는 전사. 내놓을 원소는 g y"
  hints: "이번에는 f가 g를 되돌립니다(f (g y) = y). 이런 g를 f의 오른쪽 역함수라고 합니다. 그러면 f는 전사입니다. 목표가 \"모든 y에 대해\"로 시작하므로 intro로 y를 먼저 받고, f로 보내면 y가 되는 원소를 찾으세요."
         "intro로 y를 받으면 목표는 ∃ x, f x = y입니다. use로 g y를 내놓으면 목표가 f (g y) = y가 되고, hg로 바꾸면 끝납니다."
         "intro, use g y, rw [hg], rfl"
  no_card
  opens: 1
  theorem surj_of_undo (hg : ∀ y, f (g y) = y) : ∀ y, ∃ x, f x = y := by
    intro
    use g y
    rw [hg]
    rfl

Stage "fn.11" "단사와 단사를 이으면" theorem par: 6
  teaches: "단사끼리 합성하면 단사. 바깥 함수부터 차례로 벗긴다"
  hints: "f와 g가 모두 단사이면 이어서 보내는 것도 단사입니다. 목표의 x, y와 가정을 intro로 받은 다음, 바깥의 g부터 벗기세요."
         "intro를 세 번 하면 h: g (f x) = g (f y)가 생깁니다. hg를 h에 대면 f x = f y가 되고, hf를 대면 x = y가 됩니다."
         "intro, intro, intro, apply hg at h, apply hf at h, exact h"
  no_card
  opens: 2
  theorem inj_comp (hf : ∀ x y, f x = f y → x = y) (hg : ∀ x y, g x = g y → x = y) :
      ∀ x y, g (f x) = g (f y) → x = y := by
    intro
    intro
    intro
    apply hg at h
    apply hf at h
    exact h

Stage "fn.12" "전사와 전사를 이으면" theorem par: 8
  teaches: "전사끼리 합성하면 전사. 바깥 함수부터 거슬러 올라간다"
  hints: "f와 g가 모두 전사이면 이어서 보내는 것도 전사입니다. y를 받은 다음, g로 보내면 y가 되는 원소를 먼저 꺼내고, f로 보내면 그 원소가 되는 것을 다시 꺼내세요."
         "intro로 y를 받고, have로 hg에 y를 넣어 obtain하면 c와 hc: g c = y가 생깁니다. 다시 have로 hf에 c를 넣어 obtain하면 d와 hd: f d = c가 생깁니다. use로 d를 내놓고 hd로 바꾼 다음 hc를 내밀면 됩니다."
         "intro, have h := hg y, obtain h, have h := hf c, obtain h, use d, rw [hd], exact hc"
  no_card
  opens: 2
  theorem surj_comp (hf : ∀ y, ∃ x, f x = y) (hg : ∀ y, ∃ x, g x = y) :
      ∀ y, ∃ x, g (f x) = y := by
    intro
    have h := hg y
    obtain h
    have h := hf c
    obtain h
    use d
    rw [hd]
    exact hc

Stage "fn.13" "이은 것이 단사이면" theorem par: 6
  teaches: "합성이 단사이면 먼저 보내는 함수가 단사"
  hints: "f 다음에 g를 이은 것이 단사이면 f도 단사입니다. f가 둘을 같은 곳으로 보냈다면 g를 이어도 같은 곳으로 가기 때문입니다. 가정 h를 목표에 대면 목표에 g가 씌워집니다."
         "intro를 세 번 하면 h2: f x = f y가 생기고 목표는 x = y입니다. h를 목표에 대면 목표가 g (f x) = g (f y)가 되고, h2로 바꾸면 양변이 일치합니다."
         "intro, intro, intro, apply h, rw [h2], rfl"
  no_card
  opens: 1
  theorem inj_of_comp (h : ∀ x y, g (f x) = g (f y) → x = y) : ∀ x y, f x = f y → x = y := by
    intro
    intro
    intro
    apply h
    rw [h2]
    rfl

Stage "fn.14" "이은 것이 전사이면" theorem par: 5
  teaches: "합성이 전사이면 나중에 보내는 함수가 전사. 내놓을 원소는 f c"
  hints: "f 다음에 g를 이은 것이 전사이면 g도 전사입니다. g (f c) = y인 c가 있다면, g로 보내서 y가 되는 원소를 찾으세요."
         "intro로 y를 받고, have로 h에 y를 넣어 obtain하면 c와 hc: g (f c) = y가 생깁니다. use로 f c를 내놓으면 목표가 hc와 같아집니다."
         "intro, have h2 := h y, obtain h2, use f c, exact hc"
  no_card
  opens: 1
  theorem surj_of_comp (h : ∀ y, ∃ x, g (f x) = y) : ∀ y, ∃ x, g x = y := by
    intro
    have h2 := h y
    obtain h2
    use f c
    exact hc

Stage "fn.15" "두 번 해도 그대로" theorem par: 4
  teaches: "f (f x) = f x 이고 단사이면 f 는 아무것도 옮기지 않는다"
  hints: "가정 h는 f를 두 번 한 것이 한 번 한 것과 같다고 말합니다. 여기에 f가 단사이면 f x = x입니다. 목표의 양변에 f를 씌운 모양을 만드세요."
         "intro로 x를 받고 hf를 목표에 대면 목표가 f (f x) = f x가 됩니다. h로 바꾸면 양변이 일치합니다."
         "intro, apply hf, rw [h], rfl"
  no_card
  opens: 2
  theorem id_of_idem_inj (h : ∀ x, f (f x) = f x) (hf : ∀ x y, f x = f y → x = y) : ∀ x, f x = x := by
    intro
    apply hf
    rw [h]
    rfl

Stage "fn.16" "보스: 역함수가 있는 함수" boss par: 13
  teaches: "양쪽에서 되돌릴 수 있는 함수는 단사이고 전사"
  hints: "g가 f를 되돌리고(h1) f도 g를 되돌립니다(h2). 양쪽에서 되돌리는 g를 f의 역함수라고 합니다. 이런 f는 단사이면서 전사입니다. 목표가 \"그리고\"이므로 constructor로 둘로 나누세요. 앞쪽은 8번, 뒤쪽은 13번과 같은 일입니다."
         "constructor로 나눈 다음, 첫 목표는 intro 세 번으로 x, y, h: f x = f y를 받고 have로 h1에 x를 넣어 8번처럼 풉니다. 둘째 목표는 intro로 y를 받고 use로 g y를 내놓은 다음 h2로 바꿉니다."
         "constructor, intro, intro, intro, have h3 := h1 x, rw [h] at h3, rw [h1] at h3, rw [h3], rfl, intro, use g y, rw [h2], rfl"
  no_card
  theorem bij_of_inverse (h1 : ∀ x, g (f x) = x) (h2 : ∀ y, f (g y) = y) :
      (∀ x y, f x = f y → x = y) ∧ (∀ y, ∃ x, f x = y) := by
    constructor
    intro
    intro
    intro
    have h3 := h1 x
    rw [h] at h3
    rw [h1] at h3
    rw [h3]
    rfl
    intro
    use g y
    rw [h2]
    rfl

Stage "fn.c1" "도전: 한쪽 짝이면 양쪽 짝" challenge par: 4 difficulty: 1
  teaches: "f 가 단사이고 f (g y) = y 이면 g (f x) = x"
  hints: "f는 g를 되돌립니다. 여기에 f가 단사이면 g도 f를 되돌립니다. 목표의 양변에 f를 씌운 모양을 만드세요."
         "intro로 x를 받고 hf를 목표에 대면 목표가 f (g (f x)) = f x가 됩니다. h로 바꾸면 양변이 일치합니다."
         "intro, apply hf, rw [h], rfl"
  no_card
  opens: 2
  theorem left_of_right_inj (hf : ∀ x y, f x = f y → x = y) (h : ∀ y, f (g y) = y) : ∀ x, g (f x) = x := by
    intro
    apply hf
    rw [h]
    rfl

Stage "fn.c2" "도전: 두 번 해도 그대로인 전사" challenge par: 6 difficulty: 2
  teaches: "f (f x) = f x 이고 전사이면 f 는 아무것도 옮기지 않는다"
  hints: "18번에서는 단사였고 이번에는 전사입니다. y가 f의 값으로 나온다는 것을 써서, 목표의 y를 f c 꼴로 바꾸세요."
         "intro로 y를 받고, have로 hf에 y를 넣어 obtain하면 c와 hc: f c = y가 생깁니다. hc를 거꾸로 써서 목표의 y를 f c로 바꾸면 f (f c) = f c가 되고, h로 바꾸면 양변이 일치합니다."
         "intro, have h2 := hf y, obtain h2, rw [← hc], rw [h], rfl"
  no_card
  opens: 2
  theorem id_of_idem_surj (h : ∀ x, f (f x) = f x) (hf : ∀ y, ∃ x, f x = y) : ∀ y, f y = y := by
    intro
    have h2 := hf y
    obtain h2
    rw [← hc]
    rw [h]
    rfl

Stage "fn.c3" "도전: 앞이 전사이면 뒤가 단사" challenge par: 14 difficulty: 3
  teaches: "합성이 단사이고 먼저 보내는 함수가 전사이면, 나중에 보내는 함수가 단사"
  hints: "f 다음에 g를 이은 것이 단사이고 f가 전사이면 g도 단사입니다. g a = g b인 두 원소 a, b는 모두 f의 값으로 나오므로, f c와 f d 꼴로 바꿔 적을 수 있습니다."
         "intro 세 번으로 x, y, h2: g x = g y를 받습니다. have와 obtain으로 hf에서 c, hc: f c = x와 d, hd: f d = y를 꺼내세요. hc와 hd를 거꾸로 써서 h2를 g (f c) = g (f d)로 바꾸고 h를 대면 c = d입니다. 목표의 x와 y도 같은 식으로 바꾼 다음 h2로 맞추면 끝납니다."
         "intro, intro, intro, have h3 := hf x, obtain h3, have h3 := hf y, obtain h3, rw [← hc] at h2, rw [← hd] at h2, apply h at h2, rw [← hc], rw [← hd], rw [h2], rfl"
  no_card
  opens: 2
  theorem inj_of_comp_surj (h : ∀ x y, g (f x) = g (f y) → x = y) (hf : ∀ b, ∃ a, f a = b) :
      ∀ x y, g x = g y → x = y := by
    intro
    intro
    intro
    have h3 := hf x
    obtain h3
    have h3 := hf y
    obtain h3
    rw [← hc] at h2
    rw [← hd] at h2
    apply h at h2
    rw [← hc]
    rw [← hd]
    rw [h2]
    rfl

Stage "fn.c4" "도전: 칸토어의 대각선" challenge par: 14 difficulty: 3
  teaches: "원소마다 집합을 하나씩 짝지어도 빠지는 집합이 있다(칸토어의 정리)"
  hints: "F는 원소 x마다 집합 F x를 하나씩 짝지어 줍니다. D는 \"자기와 짝지어진 집합에 들어 있지 않은 원소\"를 모은 집합입니다(가정 hD). 이 D는 어떤 원소와도 짝이 될 수 없습니다. D가 c의 짝이라면(가정 hc), c가 D에 있는지를 따져 보면 모순이 생깁니다."
         "have로 hD에 c를 넣으면 h: c ∈ D ↔ ¬c ∈ F c가 생깁니다. hc를 거꾸로 써서 h의 D를 F c로 바꾸고 cases로 가르면 h는 \"c ∈ F c이면 c ∈ F c가 아니다\", h2는 그 반대 방향입니다. 목표 False에 h를 대면 c ∈ F c를 두 번 보이는 일이 남습니다. 그때마다 h2를 대고, intro로 받은 가정을 h로 모순으로 이끄세요."
         "have h := hD c, rw [← hc] at h, cases h, apply h, apply h2, intro, apply h, exact h3, exact h3, apply h2, intro, apply h, exact h3, exact h3"
  no_card
  theorem cantor (D : Set U) (c : U) (hD : ∀ x, x ∈ D ↔ ¬x ∈ F x) (hc : F c = D) : False := by
    have h := hD c
    rw [← hc] at h
    cases h
    apply h
    apply h2
    intro
    apply h
    exact h3
    exact h3
    apply h2
    intro
    apply h
    exact h3
    exact h3

end Sets

namespace Garden

def World.fn : WorldData where
  id := "fn"
  name := "함수"
  requires := List.cons "set.16" List.nil
  tree := "logic"
  ns := "Sets"
  carrier := "Sets.U"
  useNums := List.nil
  useOps := List.cons "f" <| List.cons "g" List.nil
  stages := List.cons Stage.«fn.1» <| List.cons Stage.«fn.2» <| List.cons Stage.«fn.3» <|
    List.cons Stage.«fn.inj2» <| List.cons Stage.«fn.4» <| List.cons Stage.«fn.5» <| List.cons Stage.«fn.6» <|
    List.cons Stage.«fn.7» <| List.cons Stage.«fn.8» <| List.cons Stage.«fn.use2» <| List.cons Stage.«fn.9» <|
    List.cons Stage.«fn.obtain2» <| List.cons Stage.«fn.10» <| List.cons Stage.«fn.11» <| List.cons Stage.«fn.12» <|
    List.cons Stage.«fn.13» <| List.cons Stage.«fn.14» <| List.cons Stage.«fn.15» <|
    List.cons Stage.«fn.16» <| List.cons Stage.«fn.c1» <| List.cons Stage.«fn.c2» <|
    List.cons Stage.«fn.c3» <| List.cons Stage.«fn.c4» List.nil

end Garden
