module

prelude
public import Garden.World.Not
import Garden.StageCmd
import Garden.Tactic

/-!
# 참 아니면 거짓 (논리 나무. 본줄기 10스테이지, 도전 2)

아니다 보스가 연다. 규칙 카드 `em P : P ∨ ¬P` 한 장이 새로 든다. 새 수는 없다: `have` 로 꺼내
`cases` 로 가른다. `have` 의 수 칸에 명제 문자를 넣는 것이 처음이다.

아니다 월드에서 증명하지 못한 쪽이 여기서 풀린다: 이중 부정 지우기, 대우의 역, 드모르간의 남은 쪽,
"P 이면 Q"는 "P 가 아니거나 Q".

* 1~2번: `em` 을 꺼내 가르기, 이중 부정 지우기.
* 3~5번: 거꾸로 증명하기(목표 `P` 를 `¬¬P` 로 바꾼다), 대우의 역.
* 6~7번: 화살표와 "또는".
* 8~9번: 드모르간의 남은 쪽, 화살표의 아니다.
* 보스: 드모르간을 ↔ 로.
-/

public section

namespace Logic

/-- 참이거나 거짓이거나. 이 나무의 다른 카드에서 증명되지 않는, 받아들이는 규칙이다. -/
theorem em (P : Prop) : P ∨ ¬P := Classical.em P

Stage "em.1" "둘 중 하나" theorem par: 6
  teaches: "규칙 카드 em: 어떤 명제든 참이거나 거짓이거나. have 로 꺼내 cases 로 가른다"
  cards: [em]
  hints: "P이면 Q이고, P가 아니어도 Q입니다. 그러면 어느 쪽이든 Q입니다. 그런데 \"P이거나 P가 아니다\"라는 가정이 없습니다. 새 규칙 카드 em이 그것을 줍니다. 아니다 보스에서 \"아닐 수는 없다\"까지만 보였던 바로 그 문장입니다."
         "have에 em을 올리고 명제 칸에 P를 넣으면 h: P ∨ ¬P가 생깁니다. cases로 h를 갈라 주세요. 첫 갈래의 h는 P이므로 hpq를 대고, 둘째 갈래의 h는 ¬P이므로 hnq를 대면 됩니다."
         "have h := em P, cases h, apply hpq at h, exact h, apply hnq at h, exact h"
  no_card
  theorem em_cases (P Q : Prop) (hpq : P → Q) (hnq : ¬P → Q) : Q := by
    have h := em P
    cases h
    apply hpq at h
    exact h
    apply hnq at h
    exact h

Stage "em.2" "두 겹 지우기" theorem par: 5
  teaches: "¬¬P 이면 P. 아니다 월드에서는 넣기만 할 수 있었다"
  hints: "\"P가 아닌 것은 아니다\"이면 P입니다. 아니다 월드에서는 증명할 수 없던 방향입니다. em으로 P일 때와 아닐 때를 나누면, 아닐 때는 가정 h와 부딪힙니다."
         "have에 em을 올리고 P를 넣어서 h2: P ∨ ¬P를 만들고 cases로 갈라 주세요. 첫 갈래는 h2가 곧 목표입니다. 둘째 갈래에서는 h를 h2(¬P)에 대면 False가 되므로 contradiction으로 끝내면 됩니다."
         "have h2 := em P, cases h2, exact h2, apply h at h2, contradiction"
  theorem not_not_out (P : Prop) (h : ¬¬P) : P := by
    have h2 := em P
    cases h2
    exact h2
    apply h at h2
    contradiction

Stage "em.3" "거꾸로 증명하기" theorem par: 5
  teaches: "목표 P 에 not_not_out 을 대면 목표가 ¬¬P 가 된다. P 가 아니라고 치고 모순임을 보인다"
  hints: "P를 바로 보일 길이 없을 때는 거꾸로 갑니다. \"P가 아니라고 치자. 그러면 모순이다. 그러니 P다.\" 앞 판의 카드 not_not_out을 목표에 대면 목표가 ¬¬P로 바뀌는데, 그것은 intro로 받을 수 있는 화살표입니다."
         "apply에 not_not_out을 올려서 목표에 대면 목표가 ¬¬P가 됩니다. intro로 h2: ¬P를 받아 주세요. h를 h2에 대면 Q가 되고, 거기에 hq를 대면 False입니다."
         "apply not_not_out, intro, apply h at h2, apply hq at h2, exact h2"
  no_card
  theorem by_contra_use (P Q : Prop) (h : ¬P → Q) (hq : ¬Q) : P := by
    apply not_not_out
    intro
    apply h at h2
    apply hq at h2
    exact h2

Stage "em.4" "연습: 아니라고 치면" practice par: 5
  teaches: "거꾸로 증명하기를 한 번 더"
  hints: "\"P가 아니거나 Q\"가 아닙니다. 그러면 P입니다. P가 아니라고 치면 \"P가 아니거나 Q\"의 왼쪽이 생겨 버립니다."
         "not_not_out을 목표에 대고 intro로 h2: ¬P를 받아 주세요. h를 목표에 대면 목표가 ¬P ∨ Q가 되므로 left를 골라서 h2를 내밀면 됩니다."
         "apply not_not_out, intro, apply h, left, exact h2"
  no_card
  theorem of_not_not_or (P Q : Prop) (h : ¬(¬P ∨ Q)) : P := by
    apply not_not_out
    intro
    apply h
    left
    exact h2

Stage "em.5" "대우를 되돌리기" theorem par: 7
  teaches: "\"Q 가 아니면 P 가 아니다\"에서 \"P 이면 Q\"로. 가르는 명제는 Q"
  hints: "아니다 3번에서 \"P이면 Q\"로부터 \"Q가 아니면 P가 아니다\"(대우)를 얻었습니다. 이번에는 거꾸로입니다. em으로 가를 명제는 P가 아니라 Q입니다. Q이면 끝이고, Q가 아니면 가정 h에서 ¬P가 나와서 받아 둔 P와 부딪힙니다."
         "intro로 h2: P를 받습니다. have에 em을 올리고 Q를 넣어서 h3: Q ∨ ¬Q를 만들고 갈라 주세요. 첫 갈래는 h3이 목표입니다. 둘째 갈래에서는 h를 h3에 대면 ¬P가 되고, 그 h3을 h2에 대면 False입니다."
         "intro, have h3 := em Q, cases h3, exact h3, apply h at h3, apply h3 at h2, contradiction"
  no_card
  theorem contrapose_back (P Q : Prop) (h : ¬Q → ¬P) : P → Q := by
    intro
    have h3 := em Q
    cases h3
    exact h3
    apply h at h3
    apply h3 at h2
    contradiction

Stage "em.6" "화살표는 또는" theorem par: 7
  teaches: "\"P 이면 Q\"는 \"P 가 아니거나 Q\". 아니다 11번의 반대 방향"
  hints: "\"P이면 Q\"가 참이라면, P가 아니거나 Q입니다. 어느 쪽인지는 P가 참인지에 달렸으므로 em으로 갈라 보세요."
         "have에 em을 올리고 P를 넣어서 h2를 만들고 갈라 주세요. 첫 갈래에서는 h를 h2에 대면 Q가 되므로 right를 고르고, 둘째 갈래의 h2는 ¬P이므로 left를 고르면 됩니다."
         "have h2 := em P, cases h2, apply h at h2, right, exact h2, left, exact h2"
  no_card
  theorem not_or_of_imp (P Q : Prop) (h : P → Q) : ¬P ∨ Q := by
    have h2 := em P
    cases h2
    apply h at h2
    right
    exact h2
    left
    exact h2

Stage "em.7" "연습: 아니면 저쪽" practice par: 7
  teaches: "\"P 가 아니면 Q\"는 \"P 이거나 Q\""
  hints: "P가 아니면 Q입니다. 그러면 P이거나 Q입니다. 앞 판과 하는 일이 같습니다."
         "em P를 꺼내서 갈라 주세요. 첫 갈래의 h2는 P이므로 left, 둘째 갈래에서는 h를 h2에 대면 Q가 되므로 right입니다."
         "have h2 := em P, cases h2, left, exact h2, apply h at h2, right, exact h2"
  no_card
  theorem or_of_not_imp (P Q : Prop) (h : ¬P → Q) : P ∨ Q := by
    have h2 := em P
    cases h2
    left
    exact h2
    apply h at h2
    right
    exact h2

Stage "em.8" "드모르간의 남은 쪽" theorem par: 10
  teaches: "\"P 이고 Q\"가 아니면, P 가 아니거나 Q 가 아니다"
  hints: "아니다 월드에서 드모르간의 네 방향 가운데 셋을 보였습니다. 남은 하나가 이것입니다. \"P이고 Q\"가 아니라는 것만으로는 어느 쪽이 아닌지 알 수 없어서, em으로 P를 갈라야 합니다. P이면 Q가 아니어야 하고, P가 아니면 그걸로 끝입니다."
         "em P를 꺼내서 갈라 주세요. 첫 갈래(h2: P)에서는 right를 골라서 ¬Q를 목표로 삼고 intro로 h3: Q를 받습니다. h를 목표에 대면 목표가 P ∧ Q가 되므로 constructor로 나눠서 h2와 h3을 내밉니다. 둘째 갈래는 left를 골라서 h2를 내밀면 됩니다."
         "have h2 := em P, cases h2, right, intro, apply h, constructor, exact h2, exact h3, left, exact h2"
  theorem not_and_split (P Q : Prop) (h : ¬(P ∧ Q)) : ¬P ∨ ¬Q := by
    have h2 := em P
    cases h2
    right
    intro
    apply h
    constructor
    exact h2
    exact h3
    left
    exact h2

Stage "em.9" "화살표가 아니면" theorem par: 11
  teaches: "\"P 이면 Q\"가 아니면, P 인데 Q 가 아니다. P 쪽은 거꾸로 증명한다"
  hints: "\"P이면 Q\"가 거짓이 되는 것은 P인데 Q가 아닐 때뿐입니다. 목표를 둘로 나눠 주세요. P 쪽은 거꾸로 증명합니다. P가 아니라고 치면 \"P이면 Q\"가 빈말로 참이 돼서 h와 부딪힙니다. ¬Q 쪽은 아니다 월드의 도전 판과 같습니다."
         "constructor로 나눠 주세요. 첫 목표에 not_not_out을 대고 intro로 h2: ¬P를 받은 다음, h를 목표에 대면 목표가 P → Q가 됩니다. intro로 h3: P를 받아서 h2를 h3에 대면 False이므로 contradiction을 씁니다. 둘째 목표는 intro로 h2: Q를 받고 h를 목표에 댄 다음, intro로 받고 h2를 내밀면 됩니다."
         "constructor, apply not_not_out, intro, apply h, intro, apply h2 at h3, contradiction, intro, apply h, intro, exact h2"
  theorem not_imp_split (P Q : Prop) (h : ¬(P → Q)) : P ∧ ¬Q := by
    constructor
    apply not_not_out
    intro
    apply h
    intro
    apply h2 at h3
    contradiction
    intro
    apply h
    intro
    exact h2

Stage "em.10" "보스: 드모르간" boss par: 12
  teaches: "\"P 이고 Q\"가 아니다와 \"P 가 아니거나 Q 가 아니다\"는 같은 말이다"
  hints: "드모르간의 법칙을 ↔로 적어 봅니다. 한쪽 화살표는 8번에서 만든 카드 not_and_split이 해 줍니다. 반대쪽은 아니다 12번에서 한 번 풀어 본 것입니다. 받은 \"그리고\"를 가르고, \"또는\"을 갈라서 갈래마다 맞는 조각을 막으면 됩니다."
         "constructor로 화살표 둘로 나눠 주세요. 첫 목표는 intro로 h를 받아서 not_and_split을 h에 대면 목표와 같아집니다. 둘째 목표는 intro를 두 번 해서 h: ¬P ∨ ¬Q와 h2: P ∧ Q를 받고, h2를 가르고(h2: P, h3: Q) h를 가른 다음, 첫 갈래는 h를 h2에, 둘째 갈래는 h를 h3에 대면 됩니다."
         "constructor, intro, apply not_and_split at h, exact h, intro, intro, cases h2, cases h, apply h at h2, exact h2, apply h at h3, exact h3"
  no_card
  theorem not_and_iff (P Q : Prop) : ¬(P ∧ Q) ↔ ¬P ∨ ¬Q := by
    constructor
    intro
    apply not_and_split at h
    exact h
    intro
    intro
    cases h2
    cases h
    apply h at h2
    exact h2
    apply h at h3
    exact h3

Stage "em.c1" "도전: 돌아오는 화살표" challenge par: 7 difficulty: 2
  teaches: "퍼스의 법칙: \"(P 이면 Q)이면 P\"이면 P"
  hints: "이상하게 생겼지만 참입니다. P이면 끝입니다. P가 아니면 \"P이면 Q\"가 빈말로 참이 되고, 그것을 h에 넣으면 P가 나옵니다. h를 목표에 대면 목표가 P → Q로 바뀝니다."
         "em P를 꺼내서 갈라 주세요. 첫 갈래는 h2가 목표입니다. 둘째 갈래에서는 h를 목표에 대서 목표를 P → Q로 만들고, intro로 h3: P를 받아서 h2를 h3에 대면 False이므로 contradiction으로 끝냅니다."
         "have h2 := em P, cases h2, exact h2, apply h, intro, apply h2 at h3, contradiction"
  no_card
  theorem peirce (P Q : Prop) (h : (P → Q) → P) : P := by
    have h2 := em P
    cases h2
    exact h2
    apply h
    intro
    apply h2 at h3
    contradiction

Stage "em.c2" "도전: 어느 한쪽은 간다" challenge par: 9 difficulty: 2
  teaches: "아무 명제 둘을 잡아도 \"P 이면 Q\"이거나 \"Q 이면 P\""
  hints: "서로 아무 상관 없는 P와 Q를 잡아도, 화살표 둘 가운데 하나는 참입니다. P가 참이면 무엇에서든 P가 나오고, P가 거짓이면 P에서 무엇이든 나옵니다. em으로 P를 갈라 보세요."
         "em P를 꺼내서 h로 두고 갈라 주세요. 첫 갈래(h: P)에서는 right를 고르고 intro로 h2: Q를 받은 다음 h를 내밉니다. 둘째 갈래(h: ¬P)에서는 left를 고르고 intro로 h2: P를 받아서 h를 h2에 대면 False이므로 contradiction으로 끝냅니다."
         "have h := em P, cases h, right, intro, exact h, left, intro, apply h at h2, contradiction"
  no_card
  theorem imp_or_imp (P Q : Prop) : (P → Q) ∨ (Q → P) := by
    have h := em P
    cases h
    right
    intro
    exact h
    left
    intro
    apply h at h2
    contradiction

end Logic

namespace Garden

def World.em : WorldData where
  id := "em"
  name := "참 아니면 거짓"
  requires := List.cons "not.13" List.nil
  tree := "logic"
  ns := "Logic"
  carrier := "Prop"
  useNums := List.nil
  useOps := List.nil
  stages := List.cons Stage.«em.1» <| List.cons Stage.«em.2» <| List.cons Stage.«em.3» <|
    List.cons Stage.«em.4» <| List.cons Stage.«em.5» <| List.cons Stage.«em.6» <|
    List.cons Stage.«em.7» <| List.cons Stage.«em.8» <| List.cons Stage.«em.9» <|
    List.cons Stage.«em.10» <| List.cons Stage.«em.c1» <| List.cons Stage.«em.c2» List.nil

end Garden
