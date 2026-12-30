module

prelude
public import Garden.World.Or
import Garden.StageCmd
import Garden.Tactic

/-!
# 집합 (논리 나무의 가지 월드. 본줄기 15스테이지와 보스, 도전 2)

또는 보스가 연다. 새 글자는 둘이다: 원소 `x : U` 와 집합 `A B C : Set U`. 새 수는 없다.
`x ∈ A ∩ B` 는 한 겹 풀면 `x ∈ A ∧ x ∈ B` 이고, `x ∈ A ∪ B` 는 `x ∈ A ∨ x ∈ B`, `x ∈ Aᶜ` 는 `¬x ∈ A`,
`A ⊆ B` 는 "A 의 모든 원소 x 가 B 에 있다"이다. 그리고와 또는 월드의 수(`cases`, `constructor`, `left`, `right`,
`intro`, `apply`)가 이 풀이를 거쳐 그대로 통한다(`Garden.setView?`). 그래서 "원소 하나를 잡고 명제로 풀어 푸는" 것이
이 월드의 전부다.

* 1~4번: 교집합과 합집합에 든 원소. 5~6번: 여집합(밖에 있는 원소)은 `False` 로 가는 화살표.
* 7~11번: 부분집합. `intro` 가 원소 `x` 를 받는다.
* 12번: 규칙 카드 `subset_antisymm`, 같은 집합. 13~14번: 드모르간. 15번: 나눠 주기.
* 보스: 교집합을 합집합 위로 나눠 주는 등식.
-/

public section

namespace Sets

/-! ## Sets

A set of elements of `α` is a statement about them. The definitions are made so that each
set statement is, one definition away, the statement it says (`setView?`). -/

/-- A set of elements of `α`: which of them are in it. -/
@[expose] def Set (α : Type) : Type := α → Prop

variable {α : Type}

/-- `a ∈ s`. -/
@[expose] protected def Set.Mem (s : Set α) (a : α) : Prop := s a
instance : Membership α (Set α) := ⟨Set.Mem⟩
/-- `s ∩ t`: in both. -/
@[expose] protected def Set.inter (s t : Set α) : Set α := fun a => a ∈ s ∧ a ∈ t
instance : Inter (Set α) := ⟨Set.inter⟩
/-- `s ∪ t`: in one of them. -/
@[expose] protected def Set.union (s t : Set α) : Set α := fun a => a ∈ s ∨ a ∈ t
instance : Union (Set α) := ⟨Set.union⟩
/-- `s \ t`: in `s` and not in `t`. -/
@[expose] protected def Set.diff (s t : Set α) : Set α := fun a => a ∈ s ∧ ¬a ∈ t
instance : SDiff (Set α) := ⟨Set.diff⟩
/-- `s ⊆ t`: every element of `s` is in `t`. -/
@[expose] protected def Set.Subset (s t : Set α) : Prop := ∀ x, x ∈ s → x ∈ t
instance : HasSubset (Set α) := ⟨Set.Subset⟩
/-- `sᶜ`: not in `s`. -/
@[expose] def compl (s : Set α) : Set α := fun a => ¬a ∈ s
@[inherit_doc] postfix:max "ᶜ" => compl

/-- The elements the stages are about. Nothing is known about them. -/
opaque U : Type

/-! ## The rule card -/

/-- Two sets that are each other's subsets are the same set. Handed out, not proved in a
stage: it is what "the same set" means. -/
theorem subset_antisymm (A B : Set U) (h1 : A ⊆ B) (h2 : B ⊆ A) : A = B :=
  funext fun x => propext ⟨h1 x, h2 x⟩

Stage "set.1" "둘 다에 있는 원소" theorem par: 2
  teaches: "집합과 원소. x ∈ A ∩ B 는 \"x 가 A 에도 B 에도 있다\"이고, cases 로 가른다"
  hints: "새 글자가 둘 나왔습니다. x는 원소, A와 B는 원소를 모아 놓은 집합입니다. x ∈ A는 \"x가 A에 있다\"는 뜻이고, A ∩ B(교집합)는 A에도 B에도 있는 원소들입니다. 즉 x ∈ A ∩ B는 x ∈ A ∧ x ∈ B와 같은 말입니다."
         "cases로 h를 가르면 h는 x ∈ A, h2는 x ∈ B가 됩니다. h를 exact로 내밀어 주세요."
         "cases h, exact h"
  no_card
  theorem mem_of_mem_inter (A B : Set U) (x : U) (h : x ∈ A ∩ B) : x ∈ A := by
    cases h
    exact h

Stage "set.2" "둘 다에 넣기" theorem par: 3
  teaches: "교집합에 있다는 목표는 constructor 로 둘로 나눈다"
  hints: "이번에는 x가 A ∩ B에 있다는 것을 보여야 합니다. A에도 있고 B에도 있으면 됩니다. \"그리고\" 목표와 하는 일이 같습니다."
         "constructor로 목표를 x ∈ A와 x ∈ B로 나누고 ha, hb를 차례로 내밀면 됩니다."
         "constructor, exact ha, exact hb"
  no_card
  theorem mem_inter (A B : Set U) (x : U) (ha : x ∈ A) (hb : x ∈ B) : x ∈ A ∩ B := by
    constructor
    exact ha
    exact hb

Stage "set.3" "어느 한쪽에" theorem par: 2
  teaches: "합집합 A ∪ B 는 둘 중 하나에 있는 원소들. left, right 로 고른다"
  hints: "A ∪ B(합집합)는 A나 B 가운데 적어도 하나에 있는 원소들입니다. x ∈ A ∪ B는 x ∈ A ∨ x ∈ B와 같은 말입니다. x는 B에 있는데, 맞는 쪽을 고르세요."
         "right로 오른쪽 x ∈ B를 고르고 h를 내밀어 주세요."
         "right, exact h"
  no_card
  theorem mem_union_right (A B : Set U) (x : U) (h : x ∈ B) : x ∈ A ∪ B := by
    right
    exact h

Stage "set.4" "합집합 뒤집기" theorem par: 5
  teaches: "합집합에 있다는 가정은 cases 로 두 갈래로 가른다"
  hints: "x가 A ∪ B에 있으면 B ∪ A에도 있습니다. 어느 쪽에 있는지 모르므로 두 갈래로 갈라 보세요."
         "cases로 h를 가르면 첫 갈래의 h는 x ∈ A이므로 right, 둘째 갈래의 h는 x ∈ B이므로 left를 고르면 됩니다."
         "cases h, right, exact h, left, exact h"
  no_card
  theorem mem_union_swap (A B : Set U) (x : U) (h : x ∈ A ∪ B) : x ∈ B ∪ A := by
    cases h
    right
    exact h
    left
    exact h

Stage "set.5" "밖에 있는 원소" theorem par: 2
  teaches: "여집합 Aᶜ 은 A 밖의 원소들. x ∈ Aᶜ 은 \"x ∈ A 이면 모순이다\"는 화살표"
  hints: "Aᶜ(여집합)는 A에 없는 원소들입니다. x ∈ Aᶜ은 \"x가 A에 있다고 치면 모순이다\", 즉 x ∈ A에서 False로 가는 화살표입니다. 함의 숲의 ≠와 같습니다."
         "apply에 hn을 올려서 h에 대면 h가 False가 됩니다. 목표와 같으므로 그대로 내밀면 됩니다."
         "apply hn at h, exact h"
  no_card
  theorem not_mem_and_compl (A : Set U) (x : U) (h : x ∈ A) (hn : x ∈ Aᶜ) : False := by
    apply hn at h
    exact h

Stage "set.6" "여집합에 넣기" theorem par: 4
  teaches: "여집합에 있다는 목표는 intro 로 받는다. 남는 목표는 False"
  hints: "x가 A 밖에 있으면 A ∩ B 밖에도 있습니다. 목표 x ∈ (A ∩ B)ᶜ도 화살표이므로, intro로 x ∈ A ∩ B를 받고 모순임을 보이면 됩니다."
         "intro로 h: x ∈ A ∩ B를 받으면 목표는 False입니다. cases로 h를 가르고 hn을 h(x ∈ A)에 대면 False가 됩니다."
         "intro, cases h, apply hn at h, exact h"
  no_card
  theorem compl_inter_of_compl (A B : Set U) (x : U) (hn : x ∈ Aᶜ) : x ∈ (A ∩ B)ᶜ := by
    intro
    cases h
    apply hn at h
    exact h

Stage "set.7" "부분집합" theorem par: 4
  teaches: "A ⊆ B 는 \"A 의 모든 원소가 B 에 있다\". intro 가 원소 x 를 먼저 받는다"
  hints: "A ⊆ B(부분집합)는 A의 원소가 모두 B에도 있다는 뜻입니다. 모든 원소를 하나하나 보일 수는 없으므로, 원소 하나 x를 아무렇게나 잡고 그것이 B에 있다는 것을 보입니다. 첫 intro가 원소 x를 받고, 둘째 intro가 x ∈ A ∩ B를 받습니다."
         "intro를 두 번 하면 x와 h: x ∈ A ∩ B가 생기고 목표는 x ∈ A가 됩니다. cases로 h를 가르고 h를 내밀어 주세요."
         "intro, intro, cases h, exact h"
  theorem inter_subset_left (A B : Set U) : A ∩ B ⊆ A := by
    intro
    intro
    cases h
    exact h

Stage "set.8" "부분집합 쓰기" theorem par: 2
  teaches: "가정 A ⊆ B 는 화살표처럼 쓴다. x ∈ A 에 대면 x ∈ B"
  hints: "가정 h는 A의 원소는 B에도 있다고 말합니다. x가 A에 있으므로 h에 넣으면 됩니다."
         "apply에 h를 올려서 hx에 대면 hx가 x ∈ B가 됩니다."
         "apply h at hx, exact hx"
  no_card
  theorem mem_of_subset (A B : Set U) (x : U) (h : A ⊆ B) (hx : x ∈ A) : x ∈ B := by
    apply h at hx
    exact hx

Stage "set.9" "이어지는 부분집합" theorem par: 5
  teaches: "부분집합 둘을 잇는다. 받은 원소를 화살표 둘에 차례로 넣는다"
  hints: "A가 B 안에, B가 C 안에 있으면 A는 C 안에 있습니다. 원소 x를 잡아서 A에서 B로, B에서 C로 옮겨 주세요."
         "intro를 두 번 하면 x와 h: x ∈ A가 생깁니다. h1을 h에 대고, h2를 h에 대면 h가 x ∈ C가 됩니다."
         "intro, intro, apply h1 at h, apply h2 at h, exact h"
  theorem subset_trans (A B C : Set U) (h1 : A ⊆ B) (h2 : B ⊆ C) : A ⊆ C := by
    intro
    intro
    apply h1 at h
    apply h2 at h
    exact h

Stage "set.10" "합쳐서 넓히기" theorem par: 4
  teaches: "집합은 다른 집합과 합친 것 안에 있다"
  hints: "A의 원소는 A ∪ B에도 있습니다. 원소를 잡고 왼쪽을 고르면 됩니다."
         "intro를 두 번 해서 x와 h: x ∈ A를 받고, left를 골라서 h를 내밀어 주세요."
         "intro, intro, left, exact h"
  theorem subset_union_left (A B : Set U) : A ⊆ A ∪ B := by
    intro
    intro
    left
    exact h

Stage "set.11" "교집합 뒤집기" theorem par: 6
  teaches: "가르고 다시 나눠서 순서를 바꾼다"
  hints: "A와 B 모두에 있으면 B와 A 모두에 있습니다. 그리고 월드의 순서 바꾸기와 하는 일이 같습니다."
         "intro 두 번으로 x와 h: x ∈ A ∩ B를 받고 cases로 가르면 h는 x ∈ A, h2는 x ∈ B입니다. constructor로 나눠서 h2, h를 차례로 내밀어 주세요."
         "intro, intro, cases h, constructor, exact h2, exact h"
  theorem inter_swap (A B : Set U) : A ∩ B ⊆ B ∩ A := by
    intro
    intro
    cases h
    constructor
    exact h2
    exact h

Stage "set.12" "같은 집합" theorem par: 3
  teaches: "규칙 카드 subset_antisymm: 서로의 부분집합이면 같은 집합이다"
  cards: [subset_antisymm]
  hints: "두 집합이 같다는 것은 원소가 똑같다는 것, 즉 서로가 서로의 부분집합이라는 것입니다. 새 규칙 카드 subset_antisymm이 목표 A ∩ B = B ∩ A를 부분집합 둘로 나눠 줍니다."
         "apply에 subset_antisymm을 올려서 목표에 대면 목표가 A ∩ B ⊆ B ∩ A와 B ∩ A ⊆ A ∩ B 둘이 됩니다. 앞 판의 카드 inter_swap을 목표에 대면 둘 다 금방 끝납니다."
         "apply subset_antisymm, apply inter_swap, apply inter_swap"
  no_card
  theorem inter_comm (A B : Set U) : A ∩ B = B ∩ A := by
    apply subset_antisymm
    apply inter_swap
    apply inter_swap

Stage "set.13" "합집합 밖" theorem par: 11
  teaches: "드모르간: 합집합 밖에 있으면 둘 다의 밖에 있다"
  hints: "x가 A ∪ B 밖에 있으면 A 밖에도, B 밖에도 있습니다. 목표를 나누고, 각각 intro로 받은 다음 h를 목표 False에 대면 목표가 x ∈ A ∪ B로 바뀝니다."
         "intro 두 번으로 x와 h를 받고 constructor로 나눠 주세요. 첫 목표에서 intro로 h2: x ∈ A를 받고, h를 목표에 대면 목표가 x ∈ A ∪ B가 되므로 left를 골라서 h2를 내밉니다. 둘째 목표는 right로 똑같이 하면 됩니다."
         "intro, intro, constructor, intro, apply h, left, exact h2, intro, apply h, right, exact h2"
  theorem compl_union_sub (A B : Set U) : (A ∪ B)ᶜ ⊆ Aᶜ ∩ Bᶜ := by
    intro
    intro
    constructor
    intro
    apply h
    left
    exact h2
    intro
    apply h
    right
    exact h2

Stage "set.14" "둘 다의 밖" theorem par: 9
  teaches: "드모르간의 반대쪽: 둘 다의 밖에 있으면 합집합 밖에 있다"
  hints: "x가 A 밖에도, B 밖에도 있으면 A ∪ B 밖에 있습니다. 받은 가정을 가르고, 목표의 여집합을 intro로 받아서 다시 갈라 주세요."
         "intro 두 번으로 x와 h를 받고 cases로 가르면 h는 x ∈ Aᶜ, h2는 x ∈ Bᶜ입니다. intro로 h3: x ∈ A ∪ B를 받아서 가르고, 첫 갈래는 h를, 둘째 갈래는 h2를 h3에 대면 False가 됩니다."
         "intro, intro, cases h, intro, cases h3, apply h at h3, exact h3, apply h2 at h3, exact h3"
  theorem union_compl_sub (A B : Set U) : Aᶜ ∩ Bᶜ ⊆ (A ∪ B)ᶜ := by
    intro
    intro
    cases h
    intro
    cases h3
    apply h at h3
    exact h3
    apply h2 at h3
    exact h3

Stage "set.15" "나눠 주기" theorem par: 12
  teaches: "교집합을 합집합 위로 나눠 준다. 그리고와 또는을 모두 가른다"
  hints: "A ∩ (B ∪ C)의 원소는 A ∩ B나 A ∩ C에 있습니다. 또는 월드의 나눠 주기와 같은 모양입니다."
         "intro 두 번으로 x와 h를 받고 cases로 가르면 h는 x ∈ A, h2는 x ∈ B ∪ C입니다. h2를 가르고, 첫 갈래는 left, 둘째 갈래는 right를 고른 다음 constructor로 나눠서 h와 h2를 내밀어 주세요."
         "intro, intro, cases h, cases h2, left, constructor, exact h, exact h2, right, constructor, exact h, exact h2"
  theorem inter_union_sub (A B C : Set U) : A ∩ (B ∪ C) ⊆ A ∩ B ∪ A ∩ C := by
    intro
    intro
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

Stage "set.16" "보스: 나눠 주는 등식" boss par: 15
  teaches: "A ∩ (B ∪ C) = A ∩ B ∪ A ∩ C. 한쪽은 카드로, 반대쪽은 손으로"
  hints: "앞 판에서 한쪽 부분집합을 보였습니다. 등식은 부분집합 둘이므로, subset_antisymm으로 나누면 한쪽은 카드 inter_union_sub로 끝나고 반대쪽만 남습니다."
         "subset_antisymm과 inter_union_sub를 차례로 목표에 대 주세요. 남은 목표에서 intro 두 번으로 x와 h를 받고 h를 가르면 두 갈래가 됩니다. 각 갈래에서 h를 다시 가르고 constructor로 나눠서 h를 내민 다음, 첫 갈래는 left, 둘째 갈래는 right를 골라서 h2를 내밀면 됩니다."
         "apply subset_antisymm, apply inter_union_sub, intro, intro, cases h, cases h, constructor, exact h, left, exact h2, cases h, constructor, exact h, right, exact h2"
  unlocks: ["fn"]
  no_card
  theorem inter_union_eq (A B C : Set U) : A ∩ (B ∪ C) = A ∩ B ∪ A ∩ C := by
    apply subset_antisymm
    apply inter_union_sub
    intro
    intro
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

Stage "set.c1" "도전: 밖과 안을 뒤집기" challenge par: 6 difficulty: 2
  teaches: "A ⊆ B 이면 Bᶜ ⊆ Aᶜ"
  hints: "A가 B 안에 있으면, B 밖의 원소는 A 밖에 있습니다. 원소를 잡고, A에 있다고 쳐서 모순임을 보여 주세요."
         "intro 세 번으로 x, h2: x ∈ Bᶜ, h3: x ∈ A를 받습니다. h를 h3에 대면 x ∈ B가 되고, 거기에 h2를 대면 False입니다."
         "intro, intro, intro, apply h at h3, apply h2 at h3, exact h3"
  no_card
  theorem compl_subset_compl (A B : Set U) (h : A ⊆ B) : Bᶜ ⊆ Aᶜ := by
    intro
    intro
    intro
    apply h at h3
    apply h2 at h3
    exact h3

Stage "set.c2" "도전: 겹치는 부분이 전부" challenge par: 8 difficulty: 2
  teaches: "A ⊆ B 이면 A ∩ B = A"
  hints: "A가 B 안에 있으면 A와 B가 겹치는 부분은 A 전체입니다. 등식을 부분집합 둘로 나누면 한쪽은 이미 카드가 있습니다."
         "subset_antisymm과 inter_subset_left를 목표에 대 주세요. 남은 A ⊆ A ∩ B는 intro 두 번으로 x와 h2: x ∈ A를 받고 constructor로 나눕니다. 첫 목표는 h2를 내밀고, 둘째 목표는 h를 h2에 댄 다음 내밀면 됩니다."
         "apply subset_antisymm, apply inter_subset_left, intro, intro, constructor, exact h2, apply h at h2, exact h2"
  no_card
  theorem inter_eq_left (A B : Set U) (h : A ⊆ B) : A ∩ B = A := by
    apply subset_antisymm
    apply inter_subset_left
    intro
    intro
    constructor
    exact h2
    apply h at h2
    exact h2

end Sets

namespace Garden

def World.set : WorldData where
  id := "set"
  name := "집합"
  requires := List.cons "or.13" List.nil
  tree := "logic"
  ns := "Sets"
  carrier := "U"
  useNums := List.nil
  useOps := List.nil
  stages := List.cons Stage.«set.1» <| List.cons Stage.«set.2» <| List.cons Stage.«set.3» <|
    List.cons Stage.«set.4» <| List.cons Stage.«set.5» <| List.cons Stage.«set.6» <|
    List.cons Stage.«set.7» <| List.cons Stage.«set.8» <| List.cons Stage.«set.9» <|
    List.cons Stage.«set.10» <| List.cons Stage.«set.11» <| List.cons Stage.«set.12» <|
    List.cons Stage.«set.13» <| List.cons Stage.«set.14» <| List.cons Stage.«set.15» <|
    List.cons Stage.«set.16» <| List.cons Stage.«set.c1» <| List.cons Stage.«set.c2» List.nil

end Garden
