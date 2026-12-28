module

prelude
public import Garden.World.And
import Garden.StageCmd
import Garden.Tactic

/-!
# 또는 (논리 나무. 본줄기 13스테이지, 도전 2)

그리고 보스가 연다. "P 이거나 Q 이다"(∨)를 만들고 가른다. 새 조작은 없다. 자연수 나무의 부등식과
순서 월드에서 쓰던 `left`, `right`, "또는" 가정 가르기를 명제에 쓴다. 이 나무에서 먼저 온 사람을
위해 카드를 여기서도 준다.

* 1~2번: 한쪽을 골라 만든다.
* 3~5번: 가정을 두 갈래로 가른다. 어느 쪽이든 같은 곳에 닿아야 한다.
* 6~8번: "그리고"에서 "또는"으로, 괄호 옮기기, 한쪽만 건너기.
* 9~12번: "그리고"와 "또는"이 서로에게 나눠 주기, "또는"을 받는 화살표.
* 보스: "또는"을 "그리고" 위로 나눠 주기.
-/

public section

namespace Logic

Stage "or.1" "왼쪽을 고른다" theorem par: 2
  teaches: "\"또는\"(∨)은 한쪽만 보이면 된다. left 로 왼쪽을 고른다"
  tactics: ["left", "right"]
  hints: "P ∨ Q는 \"P이거나 Q이다\"입니다. 둘 가운데 하나만 참이면 됩니다. 가진 것이 P이므로 왼쪽을 골라 보세요."
         "left 카드를 쓰면 목표가 왼쪽 P만 남습니다. hp를 exact로 내밀어 주세요."
         "left, exact hp"
  no_card
  theorem or_left (P Q : Prop) (hp : P) : P ∨ Q := by
    left
    exact hp

Stage "or.2" "오른쪽을 고른다" theorem par: 2
  teaches: "right 로 오른쪽을 고른다. 고르기 전에 무엇을 가졌는지 본다"
  hints: "이번에 가진 것은 Q입니다. 왼쪽을 고르면 증명할 수 없습니다."
         "right 카드로 오른쪽 Q를 고르고 hq를 내밀면 됩니다."
         "right, exact hq"
  no_card
  theorem or_right (P Q : Prop) (hq : Q) : P ∨ Q := by
    right
    exact hq

Stage "or.3" "두 갈래 길" theorem par: 5
  teaches: "cases: \"또는\" 가정을 두 갈래로 가른다. 갈래마다 따로 증명한다"
  tactics: ["cases_or"]
  hints: "가정 h는 \"P이거나 Q\"입니다. 어느 쪽이 참인지는 모릅니다. 그래서 두 경우를 다 증명해야 합니다. P일 때도 R, Q일 때도 R이면 어느 쪽이든 R입니다."
         "cases 카드를 고르고 h를 탭하면 목표가 둘로 나뉩니다. 첫 갈래에서 h는 P입니다. hpr을 h에 대면 R이 됩니다. 둘째 갈래에서는 h가 Q이므로 hqr을 대면 됩니다."
         "cases h, apply hpr at h, exact h, apply hqr at h, exact h"
  no_card
  theorem or_elim (P Q R : Prop) (h : P ∨ Q) (hpr : P → R) (hqr : Q → R) : R := by
    cases h
    apply hpr at h
    exact h
    apply hqr at h
    exact h

Stage "or.4" "순서 바꾸기" theorem par: 5
  teaches: "갈래마다 고르는 쪽이 다르다"
  hints: "\"P이거나 Q\"이면 \"Q이거나 P\"입니다. 가정을 가르면 갈래마다 가진 것이 다릅니다. 가진 것이 목표의 어느 쪽에 있는지 보고 골라 주세요."
         "cases로 h를 갈라 주세요. 첫 갈래의 h는 P인데, 목표 Q ∨ P에서 P는 오른쪽이므로 right를 씁니다. 둘째 갈래의 h는 Q이므로 left입니다."
         "cases h, right, exact h, left, exact h"
  theorem or_swap (P Q : Prop) (h : P ∨ Q) : Q ∨ P := by
    cases h
    right
    exact h
    left
    exact h

Stage "or.5" "연습: 같은 것 둘" practice par: 3
  teaches: "두 갈래가 같은 곳에 닿는다"
  hints: "\"P이거나 P\"이면 P입니다. 갈라 보면 두 갈래가 똑같습니다."
         "cases로 h를 가르면 두 갈래 모두 h가 P입니다. 두 번 내밀면 됩니다."
         "cases h, exact h, exact h"
  no_card
  theorem or_self_elim (P : Prop) (h : P ∨ P) : P := by
    cases h
    exact h
    exact h

Stage "or.6" "둘 다면 하나는" theorem par: 3
  teaches: "\"그리고\"는 \"또는\"보다 센 말이다"
  hints: "\"P이고 Q\"이면 \"P이거나 Q\"입니다. 둘 다 가졌으므로 어느 쪽을 골라도 됩니다."
         "cases로 h를 가르면 h는 P, h2는 Q입니다. left를 고르고 h를 내밉니다. right를 고르고 h2를 내밀어도 됩니다."
         "cases h, left, exact h"
  no_card
  theorem or_of_and (P Q : Prop) (h : P ∧ Q) : P ∨ Q := by
    cases h
    left
    exact h

Stage "or.7" "괄호 옮기기" theorem par: 10
  teaches: "세 갈래: 두 번 가르고, 갈래마다 두 번까지 고른다"
  hints: "(P ∨ Q) ∨ R을 P ∨ (Q ∨ R)로 바꿔 봅니다. 가정을 끝까지 가르면 P일 때, Q일 때, R일 때의 세 갈래가 나옵니다. 갈래마다 목표의 어디에 있는지 찾아가면 됩니다."
         "cases로 h를 가르고, 첫 갈래의 h(P ∨ Q)를 한 번 더 갈라 주세요. P일 때는 left를 씁니다. Q일 때는 right로 Q ∨ R에 간 다음 left를 씁니다. R일 때는 right를 두 번 쓰면 됩니다."
         "cases h, cases h, left, exact h, right, left, exact h, right, right, exact h"
  theorem or_regroup (P Q R : Prop) (h : (P ∨ Q) ∨ R) : P ∨ (Q ∨ R) := by
    cases h
    cases h
    left
    exact h
    right
    left
    exact h
    right
    right
    exact h

Stage "or.8" "한쪽만 건너기" theorem par: 6
  teaches: "갈래 하나에서만 화살표를 지난다"
  hints: "P에서 R로 가는 화살표가 있습니다. \"P이거나 Q\"에서 P 쪽만 R로 건너가면 \"R이거나 Q\"가 됩니다."
         "cases로 h를 갈라 주세요. 첫 갈래에서 hpr을 h에 대면 h가 R이 되므로 left로 고릅니다. 둘째 갈래의 h는 Q이므로 right입니다."
         "cases h, apply hpr at h, left, exact h, right, exact h"
  no_card
  theorem or_imp_left (P Q R : Prop) (h : P ∨ Q) (hpr : P → R) : R ∨ Q := by
    cases h
    apply hpr at h
    left
    exact h
    right
    exact h

Stage "or.9" "나눠 주기" theorem par: 10
  teaches: "\"그리고\"를 \"또는\" 위로 나눠 준다: P ∧ (Q ∨ R) 에서 (P ∧ Q) ∨ (P ∧ R)"
  hints: "수에서 곱하기를 더하기 위로 나눠 주듯이, \"그리고\"를 \"또는\" 위로 나눠 줄 수 있습니다. 먼저 \"그리고\"를 가르고, 나온 \"또는\"을 갈래로 나눠 주세요. P는 두 갈래 모두에서 쓸 수 있습니다."
         "cases로 h를 가르면 h는 P, h2는 Q ∨ R입니다. h2를 가르면 첫 갈래의 h2는 Q입니다. left로 P ∧ Q를 고르고 constructor로 나눠서 h와 h2를 내밉니다. 둘째 갈래는 right로 같은 일을 하면 됩니다."
         "cases h, cases h2, left, constructor, exact h, exact h2, right, constructor, exact h, exact h2"
  theorem and_or_distrib (P Q R : Prop) (h : P ∧ (Q ∨ R)) : (P ∧ Q) ∨ (P ∧ R) := by
    cases h
    cases h2
    left
    constructor
    exact h
    exact h2
    right
    constructor
    exact h
    exact h2

Stage "or.10" "묶기" theorem par: 11
  teaches: "거꾸로: (P ∧ Q) ∨ (P ∧ R) 에서 P ∧ (Q ∨ R)"
  hints: "앞 판의 반대 방향입니다. 이번에는 \"또는\"을 먼저 가르고, 갈래마다 \"그리고\"를 가르면 됩니다."
         "cases로 h를 가르고, 첫 갈래에서 h(P ∧ Q)를 또 가르면 h는 P, h2는 Q입니다. constructor로 목표를 나눠서 h를 내밀고, Q ∨ R에서는 left로 h2를 내밉니다. 둘째 갈래도 같은 순서인데 right를 골라 주세요."
         "cases h, cases h, constructor, exact h, left, exact h2, cases h, constructor, exact h, right, exact h2"
  no_card
  theorem and_or_collect (P Q R : Prop) (h : (P ∧ Q) ∨ (P ∧ R)) : P ∧ (Q ∨ R) := by
    cases h
    cases h
    constructor
    exact h
    left
    exact h2
    cases h
    constructor
    exact h
    right
    exact h2

Stage "or.11" "또는을 받는 화살표" theorem par: 4
  teaches: "화살표를 목표에 대면 \"또는\"이 목표가 된다. 그다음 한쪽을 고른다"
  hints: "hr은 \"P이거나 Q\"를 받아서 R을 냅니다. P만 가지고도 R에 갈 수 있음을 보이세요. 화살표를 목표에 대면 목표가 P ∨ Q로 바뀝니다."
         "intro로 h: P를 받고, apply에 hr을 올려서 목표에 대면 목표가 P ∨ Q가 됩니다. left를 고르고 h를 내밀어 주세요."
         "intro, apply hr, left, exact h"
  no_card
  theorem imp_of_or_imp (P Q R : Prop) (hr : P ∨ Q → R) : P → R := by
    intro
    apply hr
    left
    exact h

Stage "or.12" "화살표 둘로" theorem par: 9
  teaches: "\"또는\"을 받는 화살표 하나는 화살표 둘과 같다"
  hints: "앞 판을 양쪽으로 해 봅니다. \"P이거나 Q이면 R\"에서 \"P이면 R\"과 \"Q이면 R\"이 둘 다 나옵니다."
         "constructor로 목표를 화살표 둘로 나눠 주세요. 갈래마다 intro로 가정을 받고 hr을 목표에 댄 다음, 첫 갈래는 left, 둘째 갈래는 right를 고르면 됩니다."
         "constructor, intro, apply hr, left, exact h, intro, apply hr, right, exact h"
  no_card
  theorem or_imp_split (P Q R : Prop) (hr : P ∨ Q → R) : (P → R) ∧ (Q → R) := by
    constructor
    intro
    apply hr
    left
    exact h
    intro
    apply hr
    right
    exact h

Stage "or.13" "보스: 또는을 나눠 주기" boss par: 12
  teaches: "\"또는\"도 \"그리고\" 위로 나눠 줄 수 있다. 수에는 없는 일이다"
  hints: "수에서는 더하기를 곱하기 위로 나눠 줄 수 없습니다. 그런데 \"또는\"은 \"그리고\" 위로 나눠 줄 수 있습니다. P ∨ (Q ∧ R)에서 (P ∨ Q) ∧ (P ∨ R)이 나옵니다. 가정을 가르면 갈래마다 할 일이 보일 것입니다."
         "cases로 h를 갈라 주세요. 첫 갈래의 h는 P이므로, constructor로 나눈 두 목표에서 모두 left를 고릅니다. 둘째 갈래에서는 h(Q ∧ R)를 가르고, 두 목표에서 right를 골라서 h와 h2를 차례로 내밀면 됩니다."
         "cases h, constructor, left, exact h, left, exact h, cases h, constructor, right, exact h, right, exact h2"
  unlocks: ["not", "set"]
  no_card
  theorem or_and_distrib (P Q R : Prop) (h : P ∨ (Q ∧ R)) : (P ∨ Q) ∧ (P ∨ R) := by
    cases h
    constructor
    left
    exact h
    left
    exact h
    cases h
    constructor
    right
    exact h
    right
    exact h2

Stage "or.c1" "도전: 거꾸로 묶기" challenge par: 11 difficulty: 2
  teaches: "보스의 반대 방향. 갈래 안에서 다른 가정을 또 가른다"
  hints: "(P ∨ Q) ∧ (P ∨ R)에서 P ∨ (Q ∧ R)로 가 봅니다. \"그리고\"를 가르면 \"또는\" 가정이 둘 생깁니다. 하나씩 갈라 주세요. P가 나오는 갈래는 금방 끝납니다."
         "cases로 h를 가르면 h는 P ∨ Q, h2는 P ∨ R입니다. 먼저 h를 가릅니다. P일 때는 left를 씁니다. Q일 때는 h2를 가르는데, P일 때는 left, R일 때는 right로 Q ∧ R을 만들면 됩니다."
         "cases h, cases h, left, exact h, cases h2, left, exact h2, right, constructor, exact h, exact h2"
  no_card
  theorem or_and_collect (P Q R : Prop) (h : (P ∨ Q) ∧ (P ∨ R)) : P ∨ (Q ∧ R) := by
    cases h
    cases h
    left
    exact h
    cases h2
    left
    exact h2
    right
    constructor
    exact h
    exact h2

Stage "or.c2" "도전: 순서를 가리지 않는다" challenge par: 7 difficulty: 1
  teaches: "4번의 카드를 양쪽으로 쓴다"
  hints: "그리고 보스와 같은 꼴입니다. \"또는\"의 순서를 바꿔도 같은 말입니다."
         "constructor로 화살표 둘로 나누고, 갈래마다 intro로 받은 가정에 or_swap을 대 주세요."
         "constructor, intro, apply or_swap at h, exact h, intro, apply or_swap at h, exact h"
  no_card
  theorem or_swap_iff (P Q : Prop) : P ∨ Q ↔ Q ∨ P := by
    constructor
    intro
    apply or_swap at h
    exact h
    intro
    apply or_swap at h
    exact h

end Logic

namespace Garden

def World.or : WorldData where
  id := "or"
  name := "또는"
  requires := List.cons "and.15" List.nil
  tree := "logic"
  ns := "Logic"
  carrier := "Prop"
  stages := List.cons Stage.«or.1» <| List.cons Stage.«or.2» <| List.cons Stage.«or.3» <|
    List.cons Stage.«or.4» <| List.cons Stage.«or.5» <| List.cons Stage.«or.6» <|
    List.cons Stage.«or.7» <| List.cons Stage.«or.8» <| List.cons Stage.«or.9» <|
    List.cons Stage.«or.10» <| List.cons Stage.«or.11» <| List.cons Stage.«or.12» <|
    List.cons Stage.«or.13» <| List.cons Stage.«or.c1» <| List.cons Stage.«or.c2» List.nil

end Garden
