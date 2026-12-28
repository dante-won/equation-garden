module

prelude
public import Garden.World.Implication
import Garden.StageCmd
import Garden.Tactic

/-!
# 그리고 (논리 나무의 첫 월드. 본줄기 15스테이지, 도전 2)

함의 숲 보스가 연다. 이 나무에서는 수 대신 명제 `P`, `Q`, `R` 을 다룬다. 참인지 거짓인지는 몰라도
"P 이고 Q 이다"에서 무엇이 따라 나오는지는 알 수 있다.

새 조작은 둘이다(`docs/AND-DESIGN.md`).

* `cases h`: "그리고" 가정을 두 줄로 가른다. 왼쪽은 이름이 그대로이고 오른쪽은 다음 번호(`h2`)다.
* `constructor`: "그리고" 목표를 둘로 나눈다.

* 1~4번: 가르기, 만들기, 순서 바꾸기.
* 5~7번: 셋을 잇는 "그리고", 괄호 옮기기, 화살표를 지나기.
* 8~12번: 가정 둘을 받는 화살표와 "그리고"를 받는 화살표.
* 13~14번: "…일 때, 그리고 그때만"(↔)은 화살표 둘의 "그리고"다.
* 보스: "그리고"는 순서를 가리지 않는다(↔ 로 적은 것).
-/

public section

namespace Logic

Stage "and.1" "둘 가운데 왼쪽" theorem par: 2
  teaches: "명제 P, Q 와 \"그리고\"(∧). cases 로 가정을 두 줄로 가른다"
  tactics: ["cases", "cases_and"]
  hints: "새 나무에 왔습니다. 여기서는 수 대신 명제를 다룹니다. P와 Q는 참인지 거짓인지 모르는 문장입니다. P ∧ Q는 \"P이고 Q이다\"라는 뜻입니다. 둘 다 참이라는 가정에서 P만 꺼내 보세요."
         "cases 카드를 고르고 가정 h를 탭하면 h가 두 줄로 갈라집니다. 왼쪽 P는 h로 남고, 오른쪽 Q는 h2가 됩니다. 목표와 똑같은 h를 exact로 내밀면 끝납니다."
         "cases h, exact h"
  theorem and_left (P Q : Prop) (h : P ∧ Q) : P := by
    cases h
    exact h

Stage "and.2" "둘 가운데 오른쪽" theorem par: 2
  teaches: "가른 뒤의 오른쪽은 새 이름 h2 로 생긴다"
  hints: "이번에는 오른쪽 Q가 필요합니다. 가르면 오른쪽이 어떤 이름으로 생기는지 확인하세요."
         "cases로 h를 가르면 Q는 h2입니다. exact에 h2를 올려 주세요."
         "cases h, exact h2"
  theorem and_right (P Q : Prop) (h : P ∧ Q) : Q := by
    cases h
    exact h2

Stage "and.3" "둘을 묶기" theorem par: 3
  teaches: "constructor: \"그리고\" 목표를 둘로 나눠 하나씩 증명한다"
  tactics: ["constructor"]
  hints: "이번에는 반대로 \"P이고 Q이다\"를 만들어야 합니다. 둘 다 참이라는 것을 보이면 됩니다. 새 카드 constructor가 목표를 둘로 나눠 줍니다."
         "constructor를 쓰면 목표가 P와 Q, 둘로 나뉩니다. 첫 목표에는 hp를, 둘째 목표에는 hq를 exact로 내밀면 됩니다."
         "constructor, exact hp, exact hq"
  theorem and_intro (P Q : Prop) (hp : P) (hq : Q) : P ∧ Q := by
    constructor
    exact hp
    exact hq

Stage "and.4" "순서 바꾸기" theorem par: 4
  teaches: "갈라서 다시 묶는다. 묶는 순서는 내가 정한다"
  hints: "\"P이고 Q\"이면 \"Q이고 P\"입니다. 당연해 보여도 증명은 해야 합니다. 가정을 갈라서 조각을 얻고, 목표를 나눠서 조각을 하나씩 내밀면 됩니다."
         "cases로 h를 가르면 h는 P, h2는 Q입니다. constructor로 목표를 Q와 P로 나누고, 첫 목표에 h2를, 둘째 목표에 h를 내밀어 주세요."
         "cases h, constructor, exact h2, exact h"
  theorem and_swap (P Q : Prop) (h : P ∧ Q) : Q ∧ P := by
    cases h
    constructor
    exact h2
    exact h

Stage "and.5" "셋 가운데 가운데" theorem par: 3
  teaches: "P ∧ Q ∧ R 은 P ∧ (Q ∧ R) 이다. 두 번 가른다"
  hints: "\"그리고\"가 셋을 이으면 뒤쪽이 먼저 묶입니다. P ∧ Q ∧ R은 P와 (Q ∧ R)의 \"그리고\"입니다. 가운데 Q를 꺼내려면 두 번 갈라야 합니다."
         "cases로 h를 가르면 h는 P, h2는 Q ∧ R입니다. h2를 한 번 더 가르면 h2는 Q, h3은 R이 됩니다."
         "cases h, cases h2, exact h2"
  no_card
  theorem and_middle (P Q R : Prop) (h : P ∧ Q ∧ R) : Q := by
    cases h
    cases h2
    exact h2

Stage "and.6" "괄호 옮기기" theorem par: 7
  teaches: "다 갈라서 조각 셋을 얻고, 원하는 모양으로 다시 묶는다"
  hints: "(P ∧ Q) ∧ R을 P ∧ (Q ∧ R)로 바꿔 봅니다. 조각은 같은 셋이고 묶은 모양만 다릅니다. 먼저 가정을 끝까지 갈라서 조각 셋을 얻어 주세요."
         "cases로 h를 가르면 h는 P ∧ Q, h2는 R입니다. h를 또 가르면 h는 P, h3은 Q가 됩니다. constructor로 목표를 P와 Q ∧ R로 나누고, 둘째 목표는 constructor로 한 번 더 나누면 됩니다."
         "cases h, cases h, constructor, exact h, constructor, exact h3, exact h2"
  theorem and_regroup (P Q R : Prop) (h : (P ∧ Q) ∧ R) : P ∧ (Q ∧ R) := by
    cases h
    cases h
    constructor
    exact h
    constructor
    exact h3
    exact h2

Stage "and.7" "한쪽만 건너기" theorem par: 5
  teaches: "가른 조각 하나를 화살표에 넣어 바꾼다"
  hints: "P에서 R로 가는 화살표가 있습니다. \"P이고 Q\"의 P만 R로 건너가면 \"R이고 Q\"가 됩니다. 함의 숲에서 하던 대로, 화살표를 가정에 대면 그 가정이 한 칸 앞으로 갑니다."
         "cases로 h를 가르고, apply에 hr을 올려서 h에 대면 h가 R이 됩니다. constructor로 목표를 나누고 h와 h2를 내밀어 주세요."
         "cases h, apply hr at h, constructor, exact h, exact h2"
  no_card
  theorem and_imp_left (P Q R : Prop) (h : P ∧ Q) (hr : P → R) : R ∧ Q := by
    cases h
    apply hr at h
    constructor
    exact h
    exact h2

Stage "and.8" "둘을 받는 화살표" theorem par: 3
  teaches: "have: 가정 둘을 받는 화살표에 조각 둘을 넣는다"
  tactics: ["have"]
  hints: "hr은 P와 Q를 차례로 받아서 R을 내는 화살표입니다. 가정 둘을 넣어야 하므로 have 카드를 씁니다. 화살표 모양의 가정도 카드처럼 have에 올릴 수 있습니다."
         "cases로 h를 가르면 h는 P, h2는 Q입니다. have에 hr을 올리고 가정 칸에 h와 h2를 넣으면 h3: R이 생깁니다."
         "cases h, have h3 := hr h h2, exact h3"
  no_card
  theorem and_elim (P Q R : Prop) (h : P ∧ Q) (hr : P → Q → R) : R := by
    cases h
    have h3 := hr h h2
    exact h3

Stage "and.9" "묶어서 받는 화살표" theorem par: 4
  teaches: "화살표를 목표에 대면 목표가 화살표의 왼쪽(P ∧ Q)이 된다"
  hints: "이번 화살표는 \"P이고 Q\"를 통째로 받습니다. 함의 숲에서처럼 화살표를 목표에 대면 목표가 화살표의 왼쪽으로 바뀝니다. 그 목표는 앞 판의 방법으로 만듭니다."
         "apply에 hr을 올려서 목표에 대면 목표가 P ∧ Q가 됩니다. constructor로 나누고 hp와 hq를 내밀어 주세요."
         "apply hr, constructor, exact hp, exact hq"
  no_card
  theorem and_apply (P Q R : Prop) (hr : P ∧ Q → R) (hp : P) (hq : Q) : R := by
    apply hr
    constructor
    exact hp
    exact hq

Stage "and.10" "풀어서 받는 화살표" theorem par: 4
  teaches: "intro 로 받은 \"그리고\" 가정도 가를 수 있다"
  hints: "목표가 화살표입니다. intro로 왼쪽 P ∧ Q를 가정으로 받고, 그것을 갈라서 hr에 넣어 주세요."
         "intro로 h: P ∧ Q를 받고 cases로 가르면 h는 P, h2는 Q입니다. have에 hr을 올리고 h와 h2를 넣으면 h3: R이 생깁니다."
         "intro, cases h, have h3 := hr h h2, exact h3"
  no_card
  theorem and_uncurry (P Q R : Prop) (hr : P → Q → R) : P ∧ Q → R := by
    intro
    cases h
    have h3 := hr h h2
    exact h3

Stage "and.11" "연습: 같은 것 둘" practice par: 3
  teaches: "같은 가정을 두 번 내밀어도 된다"
  hints: "P가 참이면 \"P이고 P\"도 참입니다. 가정은 써도 없어지지 않습니다."
         "constructor로 나누면 두 목표가 모두 P입니다. hp를 두 번 내밀면 됩니다."
         "constructor, exact hp, exact hp"
  no_card
  theorem and_self (P : Prop) (hp : P) : P ∧ P := by
    constructor
    exact hp
    exact hp

Stage "and.12" "연습: 둘 다 건너기" practice par: 6
  teaches: "조각마다 제 화살표를 지난다"
  hints: "P는 R로, Q는 S로 건너갑니다. 가른 조각마다 맞는 화살표에 넣어 주세요."
         "cases로 h를 가르고, hpr을 h에, hqs를 h2에 대 주세요. 그러면 h는 R, h2는 S가 됩니다. constructor로 나눠서 하나씩 내밀면 됩니다."
         "cases h, apply hpr at h, apply hqs at h2, constructor, exact h, exact h2"
  no_card
  theorem and_imp_both (P Q R S : Prop) (h : P ∧ Q) (hpr : P → R) (hqs : Q → S) : R ∧ S := by
    cases h
    apply hpr at h
    apply hqs at h2
    constructor
    exact h
    exact h2

Stage "and.13" "그리고 그때만" theorem par: 3
  teaches: "P ↔ Q 는 화살표 둘이다. constructor 가 화살표 둘로 나눈다"
  hints: "P ↔ Q는 \"P일 때, 그리고 그때만 Q\"입니다. P에서 Q로 가는 화살표와 Q에서 P로 가는 화살표, 둘의 \"그리고\"인 것입니다. 그래서 constructor로 나눌 수 있습니다."
         "constructor를 쓰면 목표가 P → Q와 Q → P로 나뉩니다. 가정 hpq와 hqp가 바로 그것입니다."
         "constructor, exact hpq, exact hqp"
  no_card
  theorem iff_intro (P Q : Prop) (hpq : P → Q) (hqp : Q → P) : P ↔ Q := by
    constructor
    exact hpq
    exact hqp

Stage "and.14" "거꾸로 가는 화살표" theorem par: 3
  teaches: "↔ 가정도 cases 로 가른다. 화살표 둘이 나온다"
  hints: "가정 h는 P ↔ Q입니다. 가르면 화살표 둘이 나옵니다. Q에서 P로 가는 쪽을 고르세요."
         "cases로 h를 가르면 h는 P → Q, h2는 Q → P입니다. apply에 h2를 올려서 hq에 대면 hq가 P가 됩니다."
         "cases h, apply h2 at hq, exact hq"
  no_card
  theorem iff_back (P Q : Prop) (h : P ↔ Q) (hq : Q) : P := by
    cases h
    apply h2 at hq
    exact hq

Stage "and.15" "보스: 순서를 가리지 않는다" boss par: 7
  teaches: "\"그리고\"의 순서를 바꿔도 같은 말이다. 4번의 카드를 양쪽으로 쓴다"
  hints: "\"P이고 Q\"와 \"Q이고 P\"는 같은 말입니다. 같은 말이라는 것은 ↔로 적습니다. 화살표 둘을 보여야 하는데, 4번에서 만든 카드 and_swap이 양쪽 다 해 줍니다."
         "constructor로 화살표 둘로 나눠 주세요. 첫 목표에서 intro로 h: P ∧ Q를 받고, apply에 and_swap을 올려서 h에 대면 h가 Q ∧ P가 됩니다. 둘째 목표도 같은 순서로 하면 됩니다."
         "constructor, intro, apply and_swap at h, exact h, intro, apply and_swap at h, exact h"
  unlocks: ["or"]
  no_card
  theorem and_comm (P Q : Prop) : P ∧ Q ↔ Q ∧ P := by
    constructor
    intro
    apply and_swap at h
    exact h
    intro
    apply and_swap at h
    exact h

Stage "and.c1" "도전: 셋을 거꾸로" challenge par: 7 difficulty: 1
  teaches: "다 갈라서 거꾸로 묶는다"
  hints: "조각 셋을 얻어서 반대 순서로 묶어 봅니다. 목표도 뒤쪽이 먼저 묶여 있다는 것을 기억해 주세요."
         "cases를 두 번 써서 h: P, h2: Q, h3: R을 얻습니다. constructor로 R과 Q ∧ P로 나누고, 둘째 목표를 한 번 더 나누면 됩니다."
         "cases h, cases h2, constructor, exact h3, constructor, exact h2, exact h"
  no_card
  theorem and_reverse (P Q R : Prop) (h : P ∧ Q ∧ R) : R ∧ Q ∧ P := by
    cases h
    cases h2
    constructor
    exact h3
    constructor
    exact h2
    exact h

Stage "and.c2" "도전: 그때만을 뒤집기" challenge par: 4 difficulty: 2
  teaches: "↔ 를 가르고, 화살표 둘을 반대 순서로 내민다"
  hints: "P ↔ Q이면 Q ↔ P입니다. 화살표 둘의 \"그리고\"니까, \"그리고\"의 순서를 바꾸던 4번과 하는 일이 같습니다."
         "cases로 h를 가르면 h는 P → Q, h2는 Q → P입니다. constructor로 목표를 Q → P와 P → Q로 나누고 h2, h의 순서로 내밀어 주세요."
         "cases h, constructor, exact h2, exact h"
  no_card
  theorem iff_swap (P Q : Prop) (h : P ↔ Q) : Q ↔ P := by
    cases h
    constructor
    exact h2
    exact h

end Logic

namespace Garden

def World.and : WorldData where
  id := "and"
  name := "그리고"
  requires := List.cons "implication.9" List.nil
  tree := "logic"
  ns := "Logic"
  carrier := "Prop"
  stages := List.cons Stage.«and.1» <| List.cons Stage.«and.2» <| List.cons Stage.«and.3» <|
    List.cons Stage.«and.4» <| List.cons Stage.«and.5» <| List.cons Stage.«and.6» <|
    List.cons Stage.«and.7» <| List.cons Stage.«and.8» <| List.cons Stage.«and.9» <|
    List.cons Stage.«and.10» <| List.cons Stage.«and.11» <| List.cons Stage.«and.12» <|
    List.cons Stage.«and.13» <| List.cons Stage.«and.14» <| List.cons Stage.«and.15» <|
    List.cons Stage.«and.c1» <| List.cons Stage.«and.c2» List.nil

end Garden
