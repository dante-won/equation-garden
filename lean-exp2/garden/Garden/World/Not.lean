module

prelude
public import Garden.World.Or
import Garden.StageCmd
import Garden.Tactic

/-!
# 아니다 (논리 나무. 본줄기 13스테이지, 도전 2)

또는 보스가 연다. `¬P` 는 "P 라고 치면 모순이다", 곧 `P → False` 인 화살표다. 함의 숲에서 `≠` 를
다루던 손 그대로다: 목표의 `¬` 는 `intro` 로 받고, 가정의 `¬` 는 `apply` 로 쓴다. 새 조작은 없다.

"참이거나 거짓이거나"(`P ∨ ¬P`)는 쓰지 않는다. 그래서 여기서 증명되는 것은 그것 없이도 참인 쪽뿐이다
(이중 부정을 넣을 수는 있어도 지울 수는 없다). 지우는 쪽은 다음 월드의 몫이다.

* 1~2번: `¬P` 와 `P` 가 함께 있으면 모순이다. 모순이면 무엇이든 따라 나온다.
* 3~6번: `¬` 만들기. 대우, 이중 부정 넣기, 세 겹은 한 겹.
* 7~9번: "또는"의 아니다(드모르간).
* 10~12번: 갈래 하나를 지우기, 화살표와 "또는", "그리고"의 아니다.
* 보스: "참이거나 거짓이거나"가 아닐 수는 없다.
-/

public section

namespace Logic

Stage "not.1" "아니다는 화살표" theorem par: 2
  teaches: "¬P 는 \"P 이면 모순이다\"는 화살표. P 를 넣으면 False 가 나온다"
  hints: "¬P는 \"P가 아니다\"입니다. 이 게임에서는 \"P라고 치면 모순이다\"는 화살표로 읽습니다. 함의 숲의 ≠와 같습니다. 화살표이므로 P를 넣을 수 있고, 나오는 것은 False(거짓)입니다."
         "apply에 hn을 올려서 hp에 대면 hp가 False가 됩니다. 목표도 False이므로 그대로 내밀면 됩니다."
         "apply hn at hp, exact hp"
  no_card
  theorem not_elim (P : Prop) (hp : P) (hn : ¬P) : False := by
    apply hn at hp
    exact hp

Stage "not.2" "말이 안 되면 무엇이든" theorem par: 2
  teaches: "contradiction: 가정에 False 가 있으면 어떤 목표든 끝난다"
  tactics: ["contradiction"]
  hints: "P이면서 P가 아닐 수는 없습니다. 있을 수 없는 일을 가정했다면, 그 뒤로는 무엇이든 따라 나옵니다. 목표 Q는 가정과 아무 상관이 없는데도 증명이 됩니다."
         "apply에 hn을 올려서 hp에 대면 hp가 False가 됩니다. 가정에 False가 있으면 contradiction 카드로 끝낼 수 있습니다."
         "apply hn at hp, contradiction"
  no_card
  theorem ex_falso (P Q : Prop) (hp : P) (hn : ¬P) : Q := by
    apply hn at hp
    contradiction

Stage "not.3" "아니다 만들기" theorem par: 4
  teaches: "목표의 ¬ 는 intro 로 받는다. 남는 목표는 False"
  hints: "이번에는 ¬P를 증명해야 합니다. 화살표이므로 intro로 P를 받고, 거기서 모순인 것(False)을 끌어내면 됩니다. P이면 Q인데 Q가 아니라고 했으므로, P일 수가 없습니다."
         "intro로 h: P를 받으면 목표는 False입니다. hpq를 h에 대면 h가 Q가 되고, 거기에 hq를 대면 False가 됩니다."
         "intro, apply hpq at h, apply hq at h, exact h"
  no_card
  theorem contrapose (P Q : Prop) (hpq : P → Q) (hq : ¬Q) : ¬P := by
    intro
    apply hpq at h
    apply hq at h
    exact h

Stage "not.4" "아닌 것이 아니다" theorem par: 3
  teaches: "P 이면 ¬¬P. 받은 가정이 화살표일 때는 그것을 다른 가정에 댄다"
  hints: "P가 참이면 \"P가 아닌 것은 아니다\"도 참입니다. ¬¬P는 ¬P를 받아서 False를 내는 화살표입니다. 이번에 intro로 받는 것은 ¬P입니다."
         "intro로 h: ¬P를 받아 주세요. h가 화살표이므로 apply에 h를 올려서 hp에 대면 hp가 False가 됩니다."
         "intro, apply h at hp, exact hp"
  theorem not_not_in (P : Prop) (hp : P) : ¬¬P := by
    intro
    apply h at hp
    exact hp

Stage "not.5" "세 겹은 한 겹" theorem par: 4
  teaches: "¬¬¬P 이면 ¬P. 앞 판의 카드로 한 겹을 올린다"
  hints: "아니다가 세 겹이면 한 겹과 같습니다. 두 겹을 그냥 지울 수는 없습니다. 대신 P에서 ¬¬P를 만들 수는 있습니다(앞 판의 카드). 그러면 세 겹짜리 화살표에 넣을 수 있습니다."
         "intro로 h: P를 받고, not_not_in를 h에 대면 h가 ¬¬P가 됩니다. h3을 h에 대면 False입니다."
         "intro, apply not_not_in at h, apply h3 at h, exact h"
  no_card
  theorem not_not_not (P : Prop) (h3 : ¬¬¬P) : ¬P := by
    intro
    apply not_not_in at h
    apply h3 at h
    exact h

Stage "not.6" "둘 다일 수는 없다" theorem par: 4
  teaches: "P 이면서 ¬P 일 수는 없다"
  hints: "\"P이고, P가 아니다\"는 있을 수 없습니다. 그것이 아니라는 것을 보이려면, 그렇다고 치고 False를 끌어내면 됩니다."
         "intro로 h: P ∧ ¬P를 받고 cases로 가르면 h는 P, h2는 ¬P입니다. h2를 h에 대면 False입니다."
         "intro, cases h, apply h2 at h, exact h"
  no_card
  theorem not_and_not_self (P : Prop) : ¬(P ∧ ¬P) := by
    intro
    cases h
    apply h2 at h
    exact h

Stage "not.7" "또는이 아니면" theorem par: 4
  teaches: "¬ 가정을 목표 False 에 대면 목표가 그 속으로 바뀐다"
  hints: "\"P이거나 Q\"가 아니라면 P도 아닙니다. intro로 P를 받으면 목표는 False입니다. 가정 hn은 P ∨ Q를 받아서 False를 내는 화살표이므로, 목표에 대면 목표가 P ∨ Q로 바뀝니다. 그것은 만들 수 있습니다."
         "intro로 h: P를 받고, apply에 hn을 올려서 목표에 대면 목표가 P ∨ Q가 됩니다. left를 고르고 h를 내밀어 주세요."
         "intro, apply hn, left, exact h"
  no_card
  theorem not_left_of_not_or (P Q : Prop) (hn : ¬(P ∨ Q)) : ¬P := by
    intro
    apply hn
    left
    exact h

Stage "not.8" "또는의 아니다" theorem par: 9
  teaches: "드모르간: \"P 이거나 Q\"가 아니면, P 도 아니고 Q 도 아니다"
  hints: "앞 판을 양쪽으로 해 봅니다. \"P이거나 Q\"가 아니라면 P도 아니고 Q도 아닙니다. 드모르간의 법칙이라고 부릅니다."
         "constructor로 목표를 ¬P와 ¬Q로 나눠 주세요. 갈래마다 intro로 받고 hn을 목표에 댄 다음, 첫 갈래는 left, 둘째 갈래는 right를 고르면 됩니다."
         "constructor, intro, apply hn, left, exact h, intro, apply hn, right, exact h"
  theorem not_or_split (P Q : Prop) (hn : ¬(P ∨ Q)) : ¬P ∧ ¬Q := by
    constructor
    intro
    apply hn
    left
    exact h
    intro
    apply hn
    right
    exact h

Stage "not.9" "둘 다 아니면" theorem par: 7
  teaches: "드모르간의 반대 방향: 받은 \"또는\"을 갈래로 나눠 갈래마다 막는다"
  hints: "P도 아니고 Q도 아니면 \"P이거나 Q\"도 아닙니다. intro로 P ∨ Q를 받으면 가정이 이미 h, h2를 쓰고 있어서 새 가정은 h3이 됩니다. 그것을 가르면 갈래마다 막아 줄 화살표가 있습니다."
         "cases로 h를 가르면 h는 ¬P, h2는 ¬Q입니다. intro로 h3: P ∨ Q를 받고 갈라 주세요. 첫 갈래에서는 h를 h3에, 둘째 갈래에서는 h2를 h3에 대면 False입니다."
         "cases h, intro, cases h3, apply h at h3, exact h3, apply h2 at h3, exact h3"
  no_card
  theorem not_or_of_not_and_not (P Q : Prop) (h : ¬P ∧ ¬Q) : ¬(P ∨ Q) := by
    cases h
    intro
    cases h3
    apply h at h3
    exact h3
    apply h2 at h3
    exact h3

Stage "not.10" "갈래 하나 지우기" theorem par: 4
  teaches: "\"또는\"의 한쪽이 아니면 다른 쪽이다. 모순인 갈래는 contradiction 으로 끝낸다"
  hints: "\"P이거나 Q\"인데 P가 아닙니다. 그러면 Q입니다. 가정을 가르면 P인 갈래는 모순입니다. 모순인 갈래는 목표가 무엇이든 끝낼 수 있습니다."
         "cases로 h를 갈라 주세요. 첫 갈래에서 hn을 h에 대면 False이므로 contradiction으로 끝냅니다. 둘째 갈래의 h는 Q입니다."
         "cases h, apply hn at h, contradiction, exact h"
  theorem or_resolve (P Q : Prop) (h : P ∨ Q) (hn : ¬P) : Q := by
    cases h
    apply hn at h
    contradiction
    exact h

Stage "not.11" "아니거나 맞거나" theorem par: 5
  teaches: "¬P ∨ Q 이면 P → Q"
  hints: "\"P가 아니거나, Q이다\"에서 \"P이면 Q이다\"가 나옵니다. P를 받은 다음 가정을 가르면, P가 아닌 갈래는 모순입니다."
         "intro로 h2: P를 받고 cases로 h를 갈라 주세요. 첫 갈래에서 h(¬P)를 h2에 대면 False이므로 contradiction을 씁니다. 둘째 갈래의 h는 Q입니다."
         "intro, cases h, apply h at h2, contradiction, exact h"
  no_card
  theorem imp_of_not_or (P Q : Prop) (h : ¬P ∨ Q) : P → Q := by
    intro
    cases h
    apply h at h2
    contradiction
    exact h

Stage "not.12" "그리고의 아니다" theorem par: 7
  teaches: "드모르간의 다른 반쪽: 하나가 아니면 둘 다일 수는 없다"
  hints: "P가 아니거나 Q가 아니면, \"P이고 Q\"는 아닙니다. intro로 P ∧ Q를 받아서 가르고, 가정 h를 갈라서 갈래마다 맞는 조각을 막으면 됩니다."
         "intro로 h2: P ∧ Q를 받고 가르면 h2는 P, h3은 Q입니다. cases로 h를 갈라 주세요. 첫 갈래의 h는 ¬P이므로 h2에 대고, 둘째 갈래의 h는 ¬Q이므로 h3에 대면 됩니다."
         "intro, cases h2, cases h, apply h at h2, exact h2, apply h at h3, exact h3"
  no_card
  theorem not_and_of_not_or_not (P Q : Prop) (h : ¬P ∨ ¬Q) : ¬(P ∧ Q) := by
    intro
    cases h2
    cases h
    apply h at h2
    exact h2
    apply h at h3
    exact h3

Stage "not.13" "보스: 아닐 수는 없다" boss par: 7
  teaches: "\"P 이거나 P 가 아니다\"가 아닐 수는 없다. 같은 가정을 두 번 쓴다"
  hints: "\"P이거나, P가 아니다\"는 당연해 보입니다. 그런데 P가 무엇인지 모르면 어느 쪽인지 고를 수가 없습니다. 그래도 그것이 \"아닐 수는 없다\"는 것은 증명할 수 있습니다. intro로 받은 가정을 목표에 대고 오른쪽을 고르면 P를 얻을 수 있고, 그때 같은 가정을 한 번 더 쓰면 됩니다."
         "intro로 h: ¬(P ∨ ¬P)를 받고, h를 목표에 대면 목표가 P ∨ ¬P가 됩니다. right를 골라서 ¬P를 목표로 삼고 intro로 h2: P를 받아 주세요. 다시 h를 목표에 대고 이번에는 left를 골라서 h2를 내밀면 됩니다."
         "intro, apply h, right, intro, apply h, left, exact h2"
  unlocks: ["em"]
  no_card
  theorem not_not_em (P : Prop) : ¬¬(P ∨ ¬P) := by
    intro
    apply h
    right
    intro
    apply h
    left
    exact h2

Stage "not.c1" "도전: 제 발을 거는 화살표" challenge par: 4 difficulty: 2
  teaches: "P 이면 ¬P 라면 P 가 아니다. 받은 가정을 두 번 쓴다"
  hints: "\"P이면 P가 아니다\"가 참이라면 P는 거짓일 수밖에 없습니다. intro로 받은 P를 화살표에 넣으면 ¬P가 나오고, 그것을 다시 P에 댈 수 있습니다. P를 두 번 쓰므로 have로 한 줄을 따로 꺼내 주세요."
         "intro로 h2: P를 받습니다. have에 h를 올리고 h2를 넣으면 h3: ¬P가 생깁니다. h3을 h2에 대면 False입니다."
         "intro, have h3 := h h2, apply h3 at h2, exact h2"
  no_card
  theorem not_of_imp_not_self (P : Prop) (h : P → ¬P) : ¬P := by
    intro
    have h3 := h h2
    apply h3 at h2
    exact h2

Stage "not.c2" "도전: 화살표가 아니면" challenge par: 4 difficulty: 2
  teaches: "\"P 이면 Q\"가 아니면 Q 가 아니다. 목표에 댄 뒤 화살표를 만든다"
  hints: "\"P이면 Q\"가 아니라면 Q는 거짓입니다. Q가 참이면 P가 무엇이든 \"P이면 Q\"가 참이 됩니다. intro로 Q를 받고, 가정을 목표에 대면 목표가 화살표 P → Q가 됩니다."
         "intro로 h2: Q를 받고 h를 목표에 대면 목표가 P → Q가 됩니다. intro로 h3: P를 받고(쓰지는 않습니다) h2를 내밀어 주세요."
         "intro, apply h, intro, exact h2"
  no_card
  theorem not_of_not_imp (P Q : Prop) (h : ¬(P → Q)) : ¬Q := by
    intro
    apply h
    intro
    exact h2

end Logic

namespace Garden

def World.not : WorldData where
  id := "not"
  name := "아니다"
  requires := List.cons "or.13" List.nil
  tree := "logic"
  ns := "Logic"
  carrier := "Prop"
  stages := List.cons Stage.«not.1» <| List.cons Stage.«not.2» <| List.cons Stage.«not.3» <|
    List.cons Stage.«not.4» <| List.cons Stage.«not.5» <| List.cons Stage.«not.6» <|
    List.cons Stage.«not.7» <| List.cons Stage.«not.8» <| List.cons Stage.«not.9» <|
    List.cons Stage.«not.10» <| List.cons Stage.«not.11» <| List.cons Stage.«not.12» <|
    List.cons Stage.«not.13» <| List.cons Stage.«not.c1» <| List.cons Stage.«not.c2» List.nil

end Garden
