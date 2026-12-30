module

prelude
public import Garden.World.Expand
import Garden.StageCmd
import Garden.Tactic

/-!
# 확률 나무: 사건(본줄기 13, 도전 3), 사건과 확률(본줄기 14, 도전 4), 조건부 확률(본줄기 14, 도전 3), 기댓값(본줄기 16, 도전 4)

대수 나무의 "펴고 묶기" 보스가 연다. 확률은 환 `R` 의 수이고, 나무는 대수 나무와 손패를 함께 쓴다.

* 새 종류 `Ev`(사건)가 더해진다. `A ∩ B`, `A ∪ B`, `Aᶜ`, `∅`, `Ω` 로 적는다. 사건이 무엇으로 이루어졌는지는
  보지 않는다: 사건끼리의 규칙 카드 열 장(불 대수의 공리)과 확률의 규칙 카드 둘(`P_univ`, `P_add`)만 안다.
  사건을 쪼개는 정리(`split`, `union_rest` 같은 것)는 "사건" 월드에서 그 열 장으로 증명해 얻는다.
  `P ∅ = 0`, 여사건의 확률, 포함과 배제는 판에서 증명한다.
* 환에 순서가 없으므로 "확률은 0 이상 1 이하"는 다루지 않는다. 나눗셈도 없어서 조건부 확률은
  곱셈으로 적는다(`mul_rule : Pc A B * P B = P (A ∩ B)`). 독립은 가정으로 적는다(`P (A ∩ B) = P A * P B`).
* "기댓값" 월드는 환의 글자를 확률변수로 읽는다. `E` 는 규칙 카드 셋만 안다:
  `E_add`, `E_one`, 그리고 기댓값이 정해진 수라는 `E_E_mul : E (E X * Y) = E X * E Y`.
  상수는 가정으로 적는다(`E c = c`). 분산과 공분산은 정의다(`var_def`, `cov_def`).

`Ev`, `P`, `Pc`, `E` 는 `Rng.model`(`Garden.RingData`) 안에 있다. 원소가 하나인 환이 본보기라서 규칙들이 모순 없이 함께 선다.
-/

public section

namespace Rng

/-- The events. Nothing is known about them but the rule cards. -/
@[expose] def Ev : Type := model.ev

noncomputable instance instInterEv : Inter Ev := ⟨model.einter⟩
noncomputable instance instUnionEv : Union Ev := ⟨model.eunion⟩
noncomputable instance instEmptyEv : EmptyCollection Ev := ⟨model.enone⟩
/-- `Aᶜ`: the event that `A` does not happen. -/
noncomputable def ecompl (A : Ev) : Ev := model.ecompl A
@[inherit_doc] postfix:max "ᶜ" => ecompl
/-- The event that always happens. -/
noncomputable def Ω : Ev := model.esure
/-- The probability of an event: a number of the ring. -/
noncomputable def P (A : Ev) : R := model.P A
/-- `Pc A B` is the probability of `A` given `B`. -/
noncomputable def Pc (A B : Ev) : R := model.Pc A B
/-- The expected value, with the elements of the ring read as random variables. -/
noncomputable def E (X : R) : R := model.E X
/-- The variance. `var_def` is the way in. -/
@[expose] noncomputable def Var (X : R) : R := E (X * X) - E X * E X
/-- The covariance. `cov_def` is the way in. -/
@[expose] noncomputable def Cov (X Y : R) : R := E (X * Y) - E X * E Y

/-! ## Rule cards -/

theorem inter_comm (A B : Ev) : A ∩ B = B ∩ A := model.inter_comm A B
theorem union_comm (A B : Ev) : A ∪ B = B ∪ A := model.union_comm A B
theorem inter_assoc (A B C : Ev) : A ∩ B ∩ C = A ∩ (B ∩ C) := model.inter_assoc A B C
theorem union_assoc (A B C : Ev) : A ∪ B ∪ C = A ∪ (B ∪ C) := model.union_assoc A B C
theorem inter_union (A B C : Ev) : A ∩ (B ∪ C) = A ∩ B ∪ A ∩ C := model.inter_union A B C
theorem union_distrib (A B C : Ev) : A ∪ B ∩ C = (A ∪ B) ∩ (A ∪ C) := model.union_distrib A B C
theorem inter_univ (A : Ev) : A ∩ Ω = A := model.inter_univ A
theorem union_empty (A : Ev) : A ∪ ∅ = A := model.union_empty A
theorem inter_compl (A : Ev) : A ∩ Aᶜ = ∅ := model.inter_compl A
theorem union_compl (A : Ev) : A ∪ Aᶜ = Ω := model.union_compl A
theorem P_univ : P Ω = 1 := model.P_univ
theorem P_add (A B : Ev) (h : A ∩ B = ∅) : P (A ∪ B) = P A + P B := model.P_add A B h
theorem mul_rule (A B : Ev) : Pc A B * P B = P (A ∩ B) := model.mul_rule A B
theorem E_add (X Y : R) : E (X + Y) = E X + E Y := model.E_add X Y
theorem E_one : E 1 = 1 := model.E_one
theorem E_E_mul (X Y : R) : E (E X * Y) = E X * E Y := model.E_E_mul X Y
theorem var_def (X : R) : Var X = E (X * X) - E X * E X := rfl
theorem cov_def (X Y : R) : Cov X Y = E (X * Y) - E X * E Y := rfl

Stage "event.1" "반드시 일어나는 사건과 겹치면" theorem par: 3
  teaches: "새 종류 사건(A, B, C)과 ∩(그리고). 반드시 일어나는 사건 Ω와 겹쳐도 그대로다"
  cards: [inter_comm, inter_univ]
  hints: "새 나무에 왔습니다. 이 나무의 주인공은 사건입니다. A, B, C로 적고, \"주사위가 짝수가 나온다\" 같은 것입니다. A ∩ B는 \"A이고 B\", 곧 둘 다 일어나는 사건입니다. Ω는 반드시 일어나는 사건입니다. 규칙 카드 두 장을 받았습니다. inter_comm은 A ∩ B = B ∩ A이고, inter_univ는 A ∩ Ω = A입니다. 확률은 다음 월드에서 나옵니다. 먼저 사건끼리의 계산을 익힙니다."
         "inter_comm으로 Ω ∩ A를 A ∩ Ω로 뒤집고 inter_univ로 Ω를 지웁니다."
         "rw [inter_comm], rw [inter_univ], rfl"
  theorem univ_inter (A : Ev) : Ω ∩ A = A := by
    rw [inter_comm]
    rw [inter_univ]
    rfl

Stage "event.2" "연습: 일어날 수 없는 사건과 합치면" practice par: 3
  teaches: "∪(또는)와 일어날 수 없는 사건 ∅. ∅과 합쳐도 그대로다"
  cards: [union_comm, union_empty]
  hints: "A ∪ B는 \"A이거나 B\", 곧 둘 중 하나라도 일어나는 사건입니다. ∅은 일어날 수 없는 사건입니다. 규칙은 앞 판과 짝을 이룹니다. union_comm은 A ∪ B = B ∪ A이고, union_empty는 A ∪ ∅ = A입니다."
         "union_comm으로 ∅ ∪ A를 A ∪ ∅로 뒤집고 union_empty로 ∅을 지웁니다."
         "rw [union_comm], rw [union_empty], rfl"
  no_card
  theorem empty_union (A : Ev) : ∅ ∪ A = A := by
    rw [union_comm]
    rw [union_empty]
    rfl

Stage "event.3" "사건을 둘로 쪼개기" theorem par: 4
  teaches: "여사건 Aᶜ과 나눠 주는 규칙. A는 \"A이고 B\"와 \"A이고 B가 아님\"을 합친 것이다"
  cards: [inter_union, union_compl]
  hints: "Bᶜ은 \"B가 일어나지 않는다\"는 사건(여사건)입니다. B와 Bᶜ 가운데 하나는 반드시 일어납니다(union_compl: B ∪ Bᶜ = Ω). 또 ∩는 ∪에 나눠 줄 수 있습니다(inter_union: A ∩ (B ∪ C) = A ∩ B ∪ A ∩ C). 환에서 곱하기를 더하기에 나눠 주던 것과 같은 모양입니다. 사건 A를 B가 일어났느냐로 두 조각으로 쪼갠 뒤 다시 합치면 A가 됨을 보이세요."
         "inter_union을 거꾸로 쓰면 왼쪽이 A ∩ (B ∪ Bᶜ)로 묶입니다. union_compl이 괄호 안을 Ω로 바꾸고 inter_univ가 Ω를 지웁니다."
         "rw [← inter_union], rw [union_compl], rw [inter_univ], rfl"
  theorem split (A B : Ev) : A ∩ B ∪ A ∩ Bᶜ = A := by
    rw [← inter_union]
    rw [union_compl]
    rw [inter_univ]
    rfl

Stage "event.4" "자기 자신과 겹치면" theorem par: 4
  teaches: "A ∩ A = A는 규칙이 아니라 정리다. 만든 카드에 같은 사건을 두 번 넣어 본다"
  cards: [inter_compl]
  hints: "\"A이고 A\"는 당연히 A이지만 규칙 카드에는 없습니다. 끌어내야 합니다. 새 규칙 inter_compl은 A ∩ Aᶜ = ∅입니다. A와 Aᶜ은 함께 일어날 수 없습니다. 실마리는 앞 판의 카드입니다. split은 어떤 B로도 A를 쪼갭니다. B 자리에 A 자신을 넣으면 어떻게 될까요."
         "have에 split을 올리고 A, A를 넣으면 h: A ∩ A ∪ A ∩ Aᶜ = A입니다. inter_compl이 뒤 조각을 ∅로 바꾸고 union_empty가 ∅을 지우면 h가 바로 목표입니다."
         "have h := split A A, rw [inter_compl] at h, rw [union_empty] at h, exact h"
  theorem inter_self (A : Ev) : A ∩ A = A := by
    have h := split A A
    rw [inter_compl] at h
    rw [union_empty] at h
    exact h

Stage "event.5" "일어날 수 없는 사건과 겹치면" theorem par: 4
  teaches: "∅과 겹치면 ∅이다. 괄호를 옮기는 규칙 inter_assoc"
  cards: [inter_assoc]
  hints: "일어날 수 없는 사건과 함께 일어나는 것은 일어날 수 없습니다. 이것도 정리입니다. 새 규칙 inter_assoc은 A ∩ B ∩ C = A ∩ (B ∩ C), 곧 괄호를 옮겨도 된다는 것입니다. ∅을 A ∩ Aᶜ으로 적고 시작해 보세요."
         "inter_compl을 거꾸로 쓰면(A를 넣습니다) 양쪽의 ∅이 모두 A ∩ Aᶜ으로 바뀌어 A ∩ (A ∩ Aᶜ) = A ∩ Aᶜ이 됩니다. inter_assoc을 거꾸로 써서 괄호를 앞으로 옮기면 A ∩ A ∩ Aᶜ이고, 앞 판의 inter_self가 A ∩ A를 A로 줄입니다."
         "rw [← inter_compl A], rw [← inter_assoc], rw [inter_self], rfl"
  theorem inter_empty (A : Ev) : A ∩ ∅ = ∅ := by
    rw [← inter_compl A]
    rw [← inter_assoc]
    rw [inter_self]
    rfl

Stage "event.6" "반드시 일어나는 사건의 반대" theorem par: 3
  teaches: "Ω의 여사건은 ∅이다"
  hints: "반드시 일어나는 사건이 일어나지 않는 일은 없습니다. ∅을 Ω ∩ Ωᶜ으로 적으면 1번에서 만든 카드를 쓸 수 있습니다."
         "inter_compl을 거꾸로 써서(Ω를 넣습니다) ∅을 Ω ∩ Ωᶜ으로 바꿉니다. 1번의 univ_inter가 Ω ∩ Ωᶜ을 Ωᶜ으로 줄입니다."
         "rw [← inter_compl Ω], rw [univ_inter], rfl"
  theorem compl_univ : Ωᶜ = (∅ : Ev) := by
    rw [← inter_compl Ω]
    rw [univ_inter]
    rfl

Stage "event.7" "나머지는 겹치지 않는다" theorem par: 6
  teaches: "A와 \"B 가운데 A가 아닌 부분\"은 함께 일어날 수 없다. 순서와 괄호를 옮겨 A와 Aᶜ을 만나게 한다"
  hints: "B ∩ Aᶜ은 \"B가 일어났지만 A는 아니다\"입니다. 이것이 A와 함께 일어날 수는 없습니다. 식에서는 A와 Aᶜ이 떨어져 있습니다. 순서를 바꾸고 괄호를 옮겨 둘을 나란히 놓으세요."
         "inter_comm B Aᶜ으로 안쪽을 Aᶜ ∩ B로 뒤집고, inter_assoc을 거꾸로 써서 A ∩ Aᶜ ∩ B로 만듭니다. inter_compl이 A ∩ Aᶜ을 ∅로 바꾸면 ∅ ∩ B입니다. inter_comm으로 뒤집고 앞에서 만든 inter_empty로 닫습니다."
         "rw [inter_comm B Aᶜ], rw [← inter_assoc], rw [inter_compl], rw [inter_comm], rw [inter_empty], rfl"
  theorem rest_disj (A B : Ev) : A ∩ (B ∩ Aᶜ) = ∅ := by
    rw [inter_comm B Aᶜ]
    rw [← inter_assoc]
    rw [inter_compl]
    rw [inter_comm]
    rw [inter_empty]
    rfl

Stage "event.8" "두 조각은 겹치지 않는다" theorem par: 8
  teaches: "\"A이고 B\"와 \"A이고 B가 아님\"은 함께 일어날 수 없다"
  hints: "3번에서 A를 두 조각으로 쪼갰습니다. 그 두 조각은 겹치지 않습니다. 한쪽은 B가 일어났고 다른 쪽은 일어나지 않았으니까요. 앞 판과 같은 요령으로 B와 Bᶜ을 나란히 놓으세요. 조금 깁니다."
         "inter_comm A Bᶜ으로 뒤 조각을 Bᶜ ∩ A로 뒤집고, inter_assoc을 거꾸로 써서 A ∩ B ∩ Bᶜ ∩ A로 폅니다. inter_assoc A B Bᶜ으로 가운데를 묶으면 A ∩ (B ∩ Bᶜ) ∩ A이고, inter_compl과 inter_empty로 ∅ ∩ A가 됩니다. inter_comm으로 뒤집고 inter_empty로 닫습니다."
         "rw [inter_comm A Bᶜ], rw [← inter_assoc], rw [inter_assoc A B Bᶜ], rw [inter_compl], rw [inter_empty], rw [inter_comm], rw [inter_empty], rfl"
  theorem split_disj (A B : Ev) : A ∩ B ∩ (A ∩ Bᶜ) = ∅ := by
    rw [inter_comm A Bᶜ]
    rw [← inter_assoc]
    rw [inter_assoc A B Bᶜ]
    rw [inter_compl]
    rw [inter_empty]
    rw [inter_comm]
    rw [inter_empty]
    rfl

Stage "event.9" "자기 자신과 합치면" theorem par: 7
  teaches: "∪ 쪽의 나눠 주는 규칙 union_distrib. ∩에서 한 일을 ∪에서 그대로 한다"
  cards: [union_distrib]
  hints: "사건의 규칙은 ∩와 ∪를 맞바꾸고 ∅과 Ω를 맞바꿔도 그대로 성립합니다. 새 규칙 union_distrib가 inter_union의 짝입니다: A ∪ B ∩ C = (A ∪ B) ∩ (A ∪ C). 환에는 없던 규칙입니다. 4번에서 A ∩ A = A를 보였으니 이번에는 A ∪ A = A입니다. 새 규칙에 A, A, Aᶜ을 넣은 식을 가정으로 꺼내 양쪽을 다듬어 보세요."
         "have에 union_distrib를 올리고 A, A, Aᶜ을 넣으면 h: A ∪ A ∩ Aᶜ = (A ∪ A) ∩ (A ∪ Aᶜ)입니다. 왼쪽은 inter_compl과 union_empty로 A가 되고, 오른쪽은 union_compl과 inter_univ로 A ∪ A가 됩니다. h: A = A ∪ A를 거꾸로 써서 목표를 닫습니다."
         "have h := union_distrib A A Aᶜ, rw [inter_compl] at h, rw [union_empty] at h, rw [union_compl] at h, rw [inter_univ] at h, rw [← h], rfl"
  theorem union_self (A : Ev) : A ∪ A = A := by
    have h := union_distrib A A Aᶜ
    rw [inter_compl] at h
    rw [union_empty] at h
    rw [union_compl] at h
    rw [inter_univ] at h
    rw [← h]
    rfl

Stage "event.10" "반드시 일어나는 사건과 합치면" theorem par: 4
  teaches: "Ω와 합치면 Ω이다. 괄호를 옮기는 규칙 union_assoc"
  cards: [union_assoc]
  hints: "반드시 일어나는 사건과 합치면 반드시 일어납니다. 5번의 짝입니다. 새 규칙 union_assoc은 A ∪ B ∪ C = A ∪ (B ∪ C)입니다. Ω를 A ∪ Aᶜ으로 적고 시작하세요."
         "union_compl을 거꾸로 쓰면(A를 넣습니다) 양쪽의 Ω가 A ∪ Aᶜ으로 바뀌어 A ∪ (A ∪ Aᶜ) = A ∪ Aᶜ이 됩니다. union_assoc을 거꾸로 써서 괄호를 앞으로 옮기고 union_self로 A ∪ A를 A로 줄입니다."
         "rw [← union_compl A], rw [← union_assoc], rw [union_self], rfl"
  theorem union_univ (A : Ev) : A ∪ Ω = Ω := by
    rw [← union_compl A]
    rw [← union_assoc]
    rw [union_self]
    rfl

Stage "event.11" "합친 사건을 쪼개기" theorem par: 4
  teaches: "A ∪ B는 A와 \"B 가운데 A가 아닌 부분\"을 합친 것이다"
  hints: "A와 B가 겹칠 수 있을 때, A ∪ B를 겹치지 않는 두 조각으로 다시 쪼갤 수 있습니다. A 전체와, B 가운데 A가 아닌 부분(B ∩ Aᶜ)입니다. 두 조각이 겹치지 않는다는 것은 7번에서 보였습니다. 이번에는 둘을 합치면 A ∪ B임을 보입니다. 9번의 규칙 union_distrib가 열쇠입니다."
         "union_distrib로 왼쪽을 (A ∪ B) ∩ (A ∪ Aᶜ)로 폅니다. union_compl이 뒤 괄호를 Ω로 바꾸고 inter_univ가 Ω를 지웁니다."
         "rw [union_distrib], rw [union_compl], rw [inter_univ], rfl"
  theorem union_rest (A B : Ev) : A ∪ B ∩ Aᶜ = A ∪ B := by
    rw [union_distrib]
    rw [union_compl]
    rw [inter_univ]
    rfl

Stage "event.12" "뒤에서 나눠 주기" theorem par: 5
  teaches: "나눠 주는 규칙을 ∩가 뒤에 있을 때에도 쓸 수 있게 한다"
  hints: "inter_union은 ∩가 앞에 있을 때 나눠 줍니다. 뒤에 있을 때 쓸 카드를 만들어 둡니다. 환의 add_mul과 같은 자리입니다. 보스에서 씁니다."
         "inter_comm (A ∪ B) C로 왼쪽을 C ∩ (A ∪ B)로 뒤집고 inter_union으로 나눠 줍니다. C ∩ A와 C ∩ B를 inter_comm으로 하나씩 뒤집으면 오른쪽과 같아집니다."
         "rw [inter_comm (A ∪ B) C], rw [inter_union], rw [inter_comm C A], rw [inter_comm C B], rfl"
  theorem union_inter (A B C : Ev) : (A ∪ B) ∩ C = A ∩ C ∪ B ∩ C := by
    rw [inter_comm (A ∪ B) C]
    rw [inter_union]
    rw [inter_comm C A]
    rw [inter_comm C B]
    rfl

Stage "event.13" "보스: 여사건은 하나뿐" boss par: 10
  teaches: "A와 겹치지 않으면서 A와 합치면 전부인 사건은 Aᶜ뿐이다"
  hints: "Aᶜ은 두 가지로 정해집니다. A와 함께 일어날 수 없고(A ∩ Aᶜ = ∅), 둘 중 하나는 반드시 일어납니다(A ∪ Aᶜ = Ω). 거꾸로, 이 둘을 만족하는 사건 B가 있으면 그것은 Aᶜ일 수밖에 없습니다. B를 Ω와 겹쳐 놓고 시작하세요. Ω를 A ∪ Aᶜ으로 적어 B를 두 조각으로 쪼갠 다음, 한 조각을 가정으로 지우고 다른 모양으로 다시 묶습니다."
         "inter_univ를 거꾸로 써서(B를 넣습니다) B를 B ∩ Ω로 만들고, union_compl을 거꾸로 써서(A를 넣습니다) Ω를 A ∪ Aᶜ으로 바꿉니다. inter_union으로 나누면 B ∩ A ∪ B ∩ Aᶜ입니다. inter_comm B A로 뒤집고 h1로 A ∩ B를 ∅로 바꿉니다. 그 ∅을 inter_compl을 거꾸로 써서(A를 넣습니다) A ∩ Aᶜ으로 적으면 A ∩ Aᶜ ∪ B ∩ Aᶜ입니다. 앞 판의 union_inter를 거꾸로 써서 (A ∪ B) ∩ Aᶜ으로 묶고, h2와 univ_inter로 닫습니다."
         "rw [← inter_univ B], rw [← union_compl A], rw [inter_union], rw [inter_comm B A], rw [h1], rw [← inter_compl A], rw [← union_inter], rw [h2], rw [univ_inter], rfl"
  unlocks: ["chance"]
  theorem compl_unique (A B : Ev) (h1 : A ∩ B = ∅) (h2 : A ∪ B = Ω) : B = Aᶜ := by
    rw [← inter_univ B]
    rw [← union_compl A]
    rw [inter_union]
    rw [inter_comm B A]
    rw [h1]
    rw [← inter_compl A]
    rw [← union_inter]
    rw [h2]
    rw [univ_inter]
    rfl

Stage "event.c1" "도전: 아닌 것의 아닌 것" challenge par: 7 difficulty: 1
  teaches: "여사건의 여사건은 원래 사건이다"
  hints: "\"A가 아닌 것이 아니다\"는 A입니다. 보스에서 얻은 카드 compl_unique는 목표가 (무엇) = (어떤 사건)ᶜ 꼴일 때 댈 수 있습니다. 대고 나면 보일 것이 둘 남습니다. Aᶜ과 A가 겹치지 않는다는 것, 그리고 합치면 Ω라는 것입니다."
         "apply에 compl_unique를 올리면 목표가 둘이 됩니다. 첫째 Aᶜ ∩ A = ∅은 inter_comm으로 뒤집으면 inter_compl이 닫습니다. 둘째 Aᶜ ∪ A = Ω는 union_comm으로 뒤집으면 union_compl이 닫습니다."
         "apply compl_unique, rw [inter_comm], rw [inter_compl], rfl, rw [union_comm], rw [union_compl], rfl"
  no_card
  theorem compl_compl (A : Ev) : A = Aᶜᶜ := by
    apply compl_unique
    rw [inter_comm]
    rw [inter_compl]
    rfl
    rw [union_comm]
    rw [union_compl]
    rfl

Stage "event.c2" "도전: 삼키기" challenge par: 6 difficulty: 2
  teaches: "A에 \"A이고 B\"를 합쳐도 A 그대로다(흡수법칙)"
  hints: "\"A이고 B\"는 이미 A 안에 있으니 A에 합쳐도 달라지지 않습니다. 식으로 보이려면 앞의 A를 A ∩ Ω로 적어 두 항을 같은 모양으로 맞춥니다."
         "inter_univ를 거꾸로 써서 첫 번째 A만 A ∩ Ω로 바꾸면(nth_rw 1) A ∩ Ω ∪ A ∩ B입니다. inter_union을 거꾸로 써서 A ∩ (Ω ∪ B)로 묶습니다. union_comm으로 B ∪ Ω로 뒤집으면 union_univ가 Ω로 바꾸고, inter_univ가 닫습니다."
         "nth_rw 1 [← inter_univ A], rw [← inter_union], rw [union_comm], rw [union_univ], rw [inter_univ], rfl"
  no_card
  theorem union_inter_self (A B : Ev) : A ∪ A ∩ B = A := by
    nth_rw 1 [← inter_univ A]
    rw [← inter_union]
    rw [union_comm]
    rw [union_univ]
    rw [inter_univ]
    rfl

Stage "event.c3" "도전: 드모르간의 법칙" challenge par: 24 difficulty: 3
  teaches: "\"A이고 B\"가 아니라는 것은 \"A가 아니거나 B가 아니다\"와 같다"
  hints: "논리 나무에서 만난 드모르간의 법칙을 사건으로 보입니다. 이 월드에서 가장 긴 판입니다. 보스의 카드 compl_unique를 대면 보일 것이 둘로 나뉩니다. 하나는 A ∩ B와 Aᶜ ∪ Bᶜ이 겹치지 않는다는 것이고, 다른 하나는 둘을 합치면 Ω라는 것입니다. 각각 나눠 주는 규칙으로 편 다음 A와 Aᶜ, B와 Bᶜ을 만나게 하면 됩니다. 길면 온실에서 두 조각을 따로 정리로 만들어 와도 좋습니다."
         "apply에 compl_unique를 올립니다. 첫째 목표는 inter_union으로 A ∩ B ∩ Aᶜ ∪ A ∩ B ∩ Bᶜ으로 펴고, 뒤 조각은 inter_assoc A B Bᶜ, inter_compl, inter_empty, union_empty로 지웁니다. 남은 A ∩ B ∩ Aᶜ은 inter_comm A B로 뒤집고 inter_assoc, inter_compl, inter_empty로 닫습니다. 둘째 목표는 union_comm (A ∩ B) (Aᶜ ∪ Bᶜ)으로 뒤집고 union_distrib로 (Aᶜ ∪ Bᶜ ∪ A) ∩ (Aᶜ ∪ Bᶜ ∪ B)로 폅니다. 뒤 괄호는 union_assoc Aᶜ Bᶜ B, union_comm Bᶜ B, union_compl, union_univ로 Ω가 되어 inter_univ가 지웁니다. 앞 괄호는 union_comm Aᶜ Bᶜ, union_assoc, union_comm Aᶜ A, union_compl, union_univ로 Ω가 됩니다."
         "apply compl_unique, rw [inter_union], rw [inter_assoc A B Bᶜ], rw [inter_compl], rw [inter_empty], rw [union_empty], rw [inter_comm A B], rw [inter_assoc], rw [inter_compl], rw [inter_empty], rfl, rw [union_comm (A ∩ B) (Aᶜ ∪ Bᶜ)], rw [union_distrib], rw [union_assoc Aᶜ Bᶜ B], rw [union_comm Bᶜ B], rw [union_compl], rw [union_univ], rw [inter_univ], rw [union_comm Aᶜ Bᶜ], rw [union_assoc], rw [union_comm Aᶜ A], rw [union_compl], rw [union_univ], rfl"
  no_card
  theorem de_morgan (A B : Ev) : Aᶜ ∪ Bᶜ = (A ∩ B)ᶜ := by
    apply compl_unique
    rw [inter_union]
    rw [inter_assoc A B Bᶜ]
    rw [inter_compl]
    rw [inter_empty]
    rw [union_empty]
    rw [inter_comm A B]
    rw [inter_assoc]
    rw [inter_compl]
    rw [inter_empty]
    rfl
    rw [union_comm (A ∩ B) (Aᶜ ∪ Bᶜ)]
    rw [union_distrib]
    rw [union_assoc Aᶜ Bᶜ B]
    rw [union_comm Bᶜ B]
    rw [union_compl]
    rw [union_univ]
    rw [inter_univ]
    rw [union_comm Aᶜ Bᶜ]
    rw [union_assoc]
    rw [union_comm Aᶜ A]
    rw [union_compl]
    rw [union_univ]
    rfl

Stage "chance.1" "겹치지 않는 두 사건" theorem par: 3
  teaches: "확률 P. 규칙 카드 P_add: 겹치지 않는 두 사건은 확률을 더한다"
  cards: [P_add]
  hints: "사건에 이제 확률을 붙입니다. P A는 A가 일어날 확률이고, 환의 수입니다. 그래서 더하기와 곱하기의 카드는 환에서 쓰던 것 그대로입니다. 첫 규칙은 P_add입니다. 두 사건이 함께 일어날 수 없으면(A ∩ B = ∅) \"A이거나 B\"의 확률은 두 확률의 합입니다."
         "목표의 오른쪽이 P B + P A로 순서가 뒤집혀 있습니다. add_comm으로 P A + P B로 바꾸고 apply에 P_add를 올리면, 남는 목표는 A ∩ B = ∅입니다. 가정 h가 바로 그것입니다."
         "rw [add_comm], apply P_add, exact h"
  no_card
  theorem P_add_swap (A B : Ev) (h : A ∩ B = ∅) : P (A ∪ B) = P B + P A := by
    rw [add_comm]
    apply P_add
    exact h

Stage "chance.2" "연습: 세 사건" practice par: 5
  teaches: "가정에 P_add를 대면 그 가정이 확률의 식으로 바뀐다"
  hints: "서로 겹치지 않는 세 사건입니다. P_add는 가정에 댈 수도 있습니다. \"겹치지 않는다\"는 가정에 대면 그 가정이 \"합친 것의 확률은 확률의 합\"이라는 식으로 바뀝니다."
         "apply로 P_add를 h2에 대면 h2가 P (A ∪ B ∪ C) = P (A ∪ B) + P C가 됩니다. h2로 목표를 바꾸고, h1에도 같은 일을 합니다."
         "apply P_add at h2, rw [h2], apply P_add at h1, rw [h1], rfl"
  no_card
  theorem P_add_three (A B C : Ev) (h1 : A ∩ B = ∅) (h2 : (A ∪ B) ∩ C = ∅) : P (A ∪ B ∪ C) = P A + P B + P C := by
    apply P_add at h2
    rw [h2]
    apply P_add at h1
    rw [h1]
    rfl

Stage "chance.3" "일어나거나 일어나지 않거나" theorem par: 6
  teaches: "규칙 카드 P_univ: Ω의 확률은 1. A의 확률과 A가 아닐 확률을 더하면 1이다"
  cards: [P_univ]
  hints: "두 번째 규칙 카드는 P_univ입니다. 반드시 일어나는 사건 Ω의 확률은 1입니다. A와 Aᶜ은 함께 일어날 수 없고(inter_compl), 둘 중 하나는 반드시 일어납니다(union_compl). 이 셋으로 \"일어날 확률과 일어나지 않을 확률을 더하면 1\"임을 보입니다. 목표에서 시작하지 말고, 아는 사실을 가정으로 꺼내 놓고 다듬어 보세요."
         "have에 inter_compl을 올리고 A를 넣으면 h: A ∩ Aᶜ = ∅이 생깁니다. P_add를 h에 대면 h가 P (A ∪ Aᶜ) = P A + P Aᶜ이 됩니다. union_compl과 P_univ로 h의 왼쪽을 1로 만들면 h: 1 = P A + P Aᶜ입니다. h를 거꾸로 써서 목표를 닫습니다."
         "have h := inter_compl A, apply P_add at h, rw [union_compl] at h, rw [P_univ] at h, rw [← h], rfl"
  theorem P_compl_add (A : Ev) : P A + P Aᶜ = 1 := by
    have h := inter_compl A
    apply P_add at h
    rw [union_compl] at h
    rw [P_univ] at h
    rw [← h]
    rfl

Stage "chance.4" "여사건의 확률" theorem par: 4
  teaches: "일어나지 않을 확률은 1에서 일어날 확률을 뺀 것이다"
  hints: "\"적어도 한 번은 6이 나올 확률\"처럼 직접 세기 어려운 확률은 반대쪽을 세어 1에서 뺍니다. 그 식입니다. 방금 만든 카드로 1을 풀어 쓰면 됩니다."
         "P_compl_add를 거꾸로 써서(A를 넣습니다) 1을 P A + P Aᶜ으로 바꿉니다. add_comm으로 순서를 뒤집으면 P Aᶜ + P A - P A이고, 환의 카드 add_sub_cancel이 더했다 뺀 것을 지웁니다."
         "rw [← P_compl_add A], rw [add_comm], rw [add_sub_cancel], rfl"
  theorem P_compl (A : Ev) : P Aᶜ = 1 - P A := by
    rw [← P_compl_add A]
    rw [add_comm]
    rw [add_sub_cancel]
    rfl

Stage "chance.5" "연습: 반드시 일어나는 사건의 반대" practice par: 4
  teaches: "확률이 1인 사건의 여사건은 확률이 0이다"
  hints: "A의 확률이 1이면 A가 아닐 확률은 0입니다."
         "P_compl로 1 - P A를 만들고 h로 P A를 1로 바꿉니다. sub_self가 1 - 1을 0으로 줄입니다."
         "rw [P_compl], rw [h], rw [sub_self], rfl"
  no_card
  theorem P_compl_of_one (A : Ev) (h : P A = 1) : P Aᶜ = 0 := by
    rw [P_compl]
    rw [h]
    rw [sub_self]
    rfl

Stage "chance.6" "일어날 수 없는 사건" theorem par: 6
  teaches: "일어날 수 없는 사건의 확률은 0이다. 규칙에는 없고 끌어내야 한다"
  hints: "∅의 확률이 0이라는 것은 당연해 보이지만 규칙 카드에 없습니다. 끌어내야 합니다. ∅은 Ω의 여사건입니다(사건 월드의 compl_univ). 그러니 P_compl_add에 Ω를 넣으면 1 + P ∅ = 1이 나옵니다. 여기서 양쪽의 1을 지우고 싶은데, 그러려면 오른쪽도 \"1 더하기 무엇\"의 모양이어야 합니다."
         "have에 P_compl_add를 올리고 Ω를 넣습니다. P_univ와 compl_univ를 h에 쓰면 h: 1 + P ∅ = 1입니다. add_zero를 거꾸로 써서 두 번째 1만 1 + 0으로 바꾸면(nth_rw 2) h: 1 + P ∅ = 1 + 0입니다. add_left_cancel을 h에 대면 앞의 1이 지워져 h: P ∅ = 0이 됩니다."
         "have h := P_compl_add Ω, rw [P_univ] at h, rw [compl_univ] at h, nth_rw 2 [← add_zero 1] at h, apply add_left_cancel at h, exact h"
  theorem P_empty : P ∅ = 0 := by
    have h := P_compl_add Ω
    rw [P_univ] at h
    rw [compl_univ] at h
    nth_rw 2 [← add_zero 1] at h
    apply add_left_cancel at h
    exact h

Stage "chance.7" "0을 빼면" theorem par: 4
  teaches: "환의 카드 하나를 더 만든다: 0을 빼도 그대로다"
  hints: "확률이 0인 것을 빼는 일이 곧 나옵니다. 환의 월드에서 만들지 않은 카드라 여기서 만들어 둡니다. a는 사건이 아니라 수입니다."
         "sub_def로 a + -0을 만들고, neg_zero로 -0을 0으로, add_zero로 a + 0을 a로 줄입니다."
         "rw [sub_def], rw [neg_zero], rw [add_zero], rfl"
  theorem sub_zero (a : R) : a - 0 = a := by
    rw [sub_def]
    rw [neg_zero]
    rw [add_zero]
    rfl

Stage "chance.8" "사건을 둘로 쪼개기" theorem par: 5
  teaches: "A는 \"A이고 B\"와 \"A이고 B가 아님\"으로 쪼개진다. 확률도 그렇게 나뉜다"
  hints: "사건 A는 B가 일어났는지에 따라 두 조각으로 쪼개집니다. A ∩ B와 A ∩ Bᶜ입니다. 두 조각을 합치면 A이고(split), 두 조각은 겹치지 않습니다(split_disj). 그러니 A의 확률은 두 조각의 확률의 합입니다. 확률 계산에서 가장 자주 쓰는 생각입니다."
         "have에 split_disj를 올리고 A, B를 넣으면 두 조각이 겹치지 않는다는 h가 생깁니다. P_add를 h에 대고, split으로 h의 왼쪽을 P A로 줄이면 h: P A = P (A ∩ B) + P (A ∩ Bᶜ)입니다. h로 목표의 P A를 바꾸면 양쪽이 같습니다."
         "have h := split_disj A B, apply P_add at h, rw [split] at h, rw [h], rfl"
  theorem P_split (A B : Ev) : P (A ∩ B) + P (A ∩ Bᶜ) = P A := by
    have h := split_disj A B
    apply P_add at h
    rw [split] at h
    rw [h]
    rfl

Stage "chance.9" "연습: A이고 B가 아닐 확률" practice par: 5
  teaches: "쪼갠 식을 빼기로 고쳐 적는다"
  hints: "\"A는 일어나고 B는 일어나지 않을 확률\"은 A의 확률에서 둘 다 일어날 확률을 뺀 것입니다. 여사건의 확률을 구할 때와 같은 길입니다."
         "have에 P_split을 올리고 A, B를 넣어 h: P (A ∩ B) + P (A ∩ Bᶜ) = P A를 꺼냅니다. h를 거꾸로 써서 P A를 두 조각의 합으로 바꿉니다. add_comm으로 두 조각의 순서를 뒤집으면 add_sub_cancel이 더했다 뺀 것을 지웁니다."
         "have h := P_split A B, rw [← h], rw [add_comm], rw [add_sub_cancel], rfl"
  theorem P_inter_compl (A B : Ev) : P (A ∩ Bᶜ) = P A - P (A ∩ B) := by
    have h := P_split A B
    rw [← h]
    rw [add_comm]
    rw [add_sub_cancel]
    rfl

Stage "chance.10" "연습: 겹치지 않으면" practice par: 5
  teaches: "만든 카드 셋을 이어 쓴다"
  hints: "A와 B가 함께 일어날 수 없으면, \"A이고 B가 아님\"은 그냥 A입니다. 확률로 확인해 보세요."
         "P_inter_compl로 P A - P (A ∩ B)를 만들고, h와 P_empty로 뒤쪽을 0으로 바꿉니다. 방금 만든 sub_zero가 0을 뺀 것을 지웁니다."
         "rw [P_inter_compl], rw [h], rw [P_empty], rw [sub_zero], rfl"
  no_card
  theorem P_inter_compl_of_disj (A B : Ev) (h : A ∩ B = ∅) : P (A ∩ Bᶜ) = P A := by
    rw [P_inter_compl]
    rw [h]
    rw [P_empty]
    rw [sub_zero]
    rfl

Stage "chance.11" "합친 사건을 쪼개기" theorem par: 4
  teaches: "A ∪ B는 A와 \"B 가운데 A가 아닌 부분\"으로 쪼개진다"
  hints: "A와 B가 겹칠 수 있으면 P_add를 바로 쓸 수 없습니다. 그래서 A ∪ B를 겹치지 않는 두 조각으로 다시 쪼갭니다. A 전체와, B 가운데 A가 아닌 부분(B ∩ Aᶜ)입니다. 둘을 합치면 A ∪ B이고(union_rest), 둘은 겹치지 않습니다(rest_disj)."
         "have에 rest_disj를 올리고 A, B를 넣습니다. P_add를 h에 대고, union_rest로 h의 왼쪽을 P (A ∪ B)로 줄이면 h가 목표와 같습니다."
         "have h := rest_disj A B, apply P_add at h, rw [union_rest] at h, exact h"
  theorem P_union_rest (A B : Ev) : P (A ∪ B) = P A + P (B ∩ Aᶜ) := by
    have h := rest_disj A B
    apply P_add at h
    rw [union_rest] at h
    exact h

Stage "chance.12" "연습: 더할 것이 없으면" practice par: 5
  teaches: "B가 A 밖으로 나가지 않으면 합쳐도 확률이 그대로다"
  hints: "B 가운데 A가 아닌 부분이 없다는 것은 B가 A 안에 들어 있다는 뜻입니다. 그러면 A에 B를 합쳐도 달라지지 않습니다."
         "P_union_rest로 P A + P (B ∩ Aᶜ)를 만들고, h와 P_empty로 뒤쪽을 0으로 바꿉니다. add_zero로 닫습니다."
         "rw [P_union_rest], rw [h], rw [P_empty], rw [add_zero], rfl"
  no_card
  theorem P_union_of_rest_empty (A B : Ev) (h : B ∩ Aᶜ = ∅) : P (A ∪ B) = P A := by
    rw [P_union_rest]
    rw [h]
    rw [P_empty]
    rw [add_zero]
    rfl

Stage "chance.13" "아닌 것의 아닌 것" theorem par: 7
  teaches: "여사건의 여사건의 확률은 원래 확률이다. 사건은 건드리지 않고 확률의 계산만으로 보인다"
  hints: "\"A가 아닌 것이 아니다\"는 A와 같은 사건입니다(사건 월드의 도전 판). 그 카드는 손에 없지만, 확률이 같다는 것은 확률의 계산만으로 보일 수 있습니다. P_compl을 두 번 쓰면 1 - (1 - P A)가 됩니다. 남은 것은 환의 계산입니다."
         "P_compl을 두 번 쓰면 1 - (1 - P A) = P A입니다. sub_def 1 (1 - P A)로 바깥 빼기를 1 + -(1 - P A)로 풀고, neg_sub으로 -(1 - P A)를 P A - 1로 뒤집습니다. add_comm으로 P A - 1 + 1을 만들면 sub_add_cancel이 닫습니다."
         "rw [P_compl], rw [P_compl], rw [sub_def 1 (1 - P A)], rw [neg_sub], rw [add_comm], rw [sub_add_cancel], rfl"
  no_card
  theorem P_compl_compl (A : Ev) : P Aᶜᶜ = P A := by
    rw [P_compl]
    rw [P_compl]
    rw [sub_def 1 (1 - P A)]
    rw [neg_sub]
    rw [add_comm]
    rw [sub_add_cancel]
    rfl

Stage "chance.14" "보스: 합친 것과 겹친 것" boss par: 7
  teaches: "두 사건이 겹칠 때: 합친 것의 확률과 겹친 것의 확률을 더하면 두 확률의 합이다"
  hints: "P A와 P B를 그냥 더하면 겹친 부분 A ∩ B를 두 번 센 것이 됩니다. 그래서 P (A ∪ B) + P (A ∩ B) = P A + P B입니다. 포함과 배제의 원리라고 부릅니다. 지금까지 만든 쪼개기 둘을 씁니다. 왼쪽의 A ∪ B는 A와 나머지로, 오른쪽의 B는 A와 겹친 부분과 나머지로 쪼개 보세요. B ∩ A와 A ∩ B는 inter_comm으로 맞춥니다."
         "P_union_rest로 왼쪽을 P A + P (B ∩ Aᶜ) + P (A ∩ B)로 만듭니다. have에 P_split을 올리고 B, A를 넣어 h: P (B ∩ A) + P (B ∩ Aᶜ) = P B를 꺼내고, h를 거꾸로 써서 오른쪽의 P B를 쪼갭니다. inter_comm B A로 B ∩ A를 A ∩ B로 바꾸면 양쪽에 같은 셋이 있습니다. add_assoc으로 왼쪽의 괄호를 뒤로 옮기고 add_comm으로 뒤의 둘을 뒤집으면 같은 식입니다."
         "rw [P_union_rest], have h := P_split B A, rw [← h], rw [inter_comm B A], rw [add_assoc], rw [add_comm (P (B ∩ Aᶜ)) (P (A ∩ B))], rfl"
  unlocks: ["cond", "expect"]
  theorem P_union_add_inter (A B : Ev) : P (A ∪ B) + P (A ∩ B) = P A + P B := by
    rw [P_union_rest]
    have h := P_split B A
    rw [← h]
    rw [inter_comm B A]
    rw [add_assoc]
    rw [add_comm (P (B ∩ Aᶜ)) (P (A ∩ B))]
    rfl

Stage "chance.c1" "도전: 빼기로 적은 꼴" challenge par: 3 difficulty: 1
  teaches: "합친 사건의 확률: 더한 다음 겹친 것을 한 번 뺀다"
  hints: "보스에서 얻은 식을 교과서에 나오는 꼴로 고쳐 적습니다. 두 확률을 더하고 겹친 부분을 한 번 뺍니다."
         "P_union_add_inter를 거꾸로 써서 P A + P B를 P (A ∪ B) + P (A ∩ B)로 바꾸면 add_sub_cancel이 닫습니다."
         "rw [← P_union_add_inter], rw [add_sub_cancel], rfl"
  no_card
  theorem P_union (A B : Ev) : P (A ∪ B) = P A + P B - P (A ∩ B) := by
    rw [← P_union_add_inter]
    rw [add_sub_cancel]
    rfl

Stage "chance.c2" "도전: 겹친 것이 A 전체이면" challenge par: 5 difficulty: 2
  teaches: "겹친 부분의 확률이 A의 확률과 같으면 합친 것의 확률은 B의 확률이다"
  hints: "A ∩ B의 확률이 A의 확률과 같다는 것은, 확률로 볼 때 A가 B 안에 들어 있다는 뜻입니다. 그러면 A를 합쳐도 B의 확률 그대로입니다. 보스의 식을 가정으로 꺼내 놓고 양쪽에서 같은 것을 지워 보세요."
         "have에 P_union_add_inter를 올리고 A, B를 넣습니다. h로 h2의 P (A ∩ B)를 P A로 바꾸면 h2: P (A ∪ B) + P A = P A + P B입니다. add_comm (P A) (P B)로 오른쪽을 뒤집으면 양쪽의 끝이 P A로 같아지고, add_right_cancel을 h2에 대면 지워집니다."
         "have h2 := P_union_add_inter A B, rw [h] at h2, rw [add_comm (P A) (P B)] at h2, apply add_right_cancel at h2, exact h2"
  no_card
  theorem P_union_of_inter_eq (A B : Ev) (h : P (A ∩ B) = P A) : P (A ∪ B) = P B := by
    have h2 := P_union_add_inter A B
    rw [h] at h2
    rw [add_comm (P A) (P B)] at h2
    apply add_right_cancel at h2
    exact h2

Stage "chance.c3" "도전: 세 조각" challenge par: 6 difficulty: 2
  teaches: "A ∪ B는 \"A만\", \"B만\", \"둘 다\"의 세 조각이다"
  hints: "두 사건을 합친 것은 겹치지 않는 세 조각으로 나뉩니다. A만 일어난 것, B만 일어난 것, 둘 다 일어난 것입니다. 벤 다이어그램의 세 칸입니다."
         "P_union_rest로 오른쪽을 P A + P (B ∩ Aᶜ)로 만들고, have에 P_split을 올리고 A, B를 넣어 h를 꺼낸 다음 h를 거꾸로 써서 P A를 P (A ∩ B) + P (A ∩ Bᶜ)로 쪼갭니다. 이제 양쪽에 같은 셋이 순서만 다르게 있습니다. 왼쪽에서 add_comm으로 P (A ∩ B)를 맨 앞으로 보내고, add_assoc을 거꾸로 써서 괄호를 앞으로 옮깁니다."
         "rw [P_union_rest], have h := P_split A B, rw [← h], rw [add_comm (P (A ∩ Bᶜ) + P (B ∩ Aᶜ)) (P (A ∩ B))], rw [← add_assoc], rfl"
  no_card
  theorem P_three_pieces (A B : Ev) : P (A ∩ Bᶜ) + P (B ∩ Aᶜ) + P (A ∩ B) = P (A ∪ B) := by
    rw [P_union_rest]
    have h := P_split A B
    rw [← h]
    rw [add_comm (P (A ∩ Bᶜ) + P (B ∩ Aᶜ)) (P (A ∩ B))]
    rw [← add_assoc]
    rfl

Stage "chance.c4" "도전: 둘 다 반드시 일어나면" challenge par: 6 difficulty: 2
  teaches: "확률이 1인 두 사건은 함께 일어날 확률도 1이다"
  hints: "A도 B도 확률이 1이면 둘이 함께 일어날 확률도 1입니다. 환에는 크기 비교가 없어서 \"확률은 1을 넘지 않는다\"를 쓸 수 없으니, 합친 것의 확률이 1이라는 것은 가정으로 받았습니다."
         "have에 P_union_add_inter를 올리고 A, B를 넣습니다. ha, hb, hu로 h를 1 + P (A ∩ B) = 1 + 1로 만들고, add_left_cancel을 h에 대면 앞의 1이 지워집니다."
         "have h := P_union_add_inter A B, rw [ha] at h, rw [hb] at h, rw [hu] at h, apply add_left_cancel at h, exact h"
  no_card
  theorem P_inter_of_sure (A B : Ev) (ha : P A = 1) (hb : P B = 1) (hu : P (A ∪ B) = 1) : P (A ∩ B) = 1 := by
    have h := P_union_add_inter A B
    rw [ha] at h
    rw [hb] at h
    rw [hu] at h
    apply add_left_cancel at h
    exact h

Stage "cond.1" "조건이 붙은 확률" theorem par: 3
  teaches: "새 기호 Pc와 규칙 카드 mul_rule: 조건부 확률에 조건의 확률을 곱하면 둘 다 일어날 확률이다"
  cards: [mul_rule]
  hints: "Pc A B는 \"B가 일어났다는 것을 알 때 A가 일어날 확률\"입니다. 책에서는 P(A | B)로 적고 조건부 확률이라고 부릅니다. 비가 온 날만 놓고 본 지각할 확률 같은 것입니다. 환에는 나눗셈이 없어서 \"P (A ∩ B)를 P B로 나눈 것\"이라고 적지 못하고, 곱셈으로 적습니다. mul_rule: Pc A B * P B = P (A ∩ B). B가 일어나고, 그 안에서 A가 일어나면 둘 다 일어난 것입니다."
         "mul_rule로 왼쪽을 P (A ∩ B)로 바꾸고, inter_comm으로 순서를 뒤집습니다."
         "rw [mul_rule], rw [inter_comm], rfl"
  no_card
  theorem mul_rule_swap (A B : Ev) : Pc A B * P B = P (B ∩ A) := by
    rw [mul_rule]
    rw [inter_comm]
    rfl

Stage "cond.2" "조건이 없는 것과 같은 조건" theorem par: 5
  teaches: "반드시 일어나는 사건을 조건으로 걸면 보통의 확률이다"
  hints: "Ω는 반드시 일어나므로, \"Ω가 일어났을 때\"라는 조건은 아무것도 알려 주지 않습니다. 그래서 Pc A Ω는 그냥 P A입니다. 사건 월드의 inter_univ가 A ∩ Ω를 A로 줄입니다."
         "have에 mul_rule을 올리고 A, Ω를 넣으면 h: Pc A Ω * P Ω = P (A ∩ Ω)입니다. P_univ와 mul_one으로 왼쪽을 Pc A Ω로, inter_univ로 오른쪽을 P A로 줄입니다."
         "have h := mul_rule A Ω, rw [P_univ] at h, rw [mul_one] at h, rw [inter_univ] at h, exact h"
  theorem Pc_univ (A : Ev) : Pc A Ω = P A := by
    have h := mul_rule A Ω
    rw [P_univ] at h
    rw [mul_one] at h
    rw [inter_univ] at h
    exact h

Stage "cond.3" "연습: 자기 자신이 조건이면" practice par: 3
  teaches: "A가 일어났을 때 A가 일어날 확률"
  hints: "A가 일어났다는 것을 알면 A는 틀림없이 일어난 것입니다. 나눗셈이 없어서 \"Pc A A = 1\"이라고는 적지 못하고, P A를 곱한 꼴로 적었습니다. 사건 월드에서 만든 inter_self가 A ∩ A를 A로 줄입니다."
         "mul_rule로 P (A ∩ A)를 만들고 inter_self로 줄입니다."
         "rw [mul_rule], rw [inter_self], rfl"
  no_card
  theorem mul_rule_self (A : Ev) : Pc A A * P A = P A := by
    rw [mul_rule]
    rw [inter_self]
    rfl

Stage "cond.4" "조건을 뒤집기" theorem par: 4
  teaches: "베이즈 정리: \"B일 때 A\"와 \"A일 때 B\"를 잇는 식"
  hints: "\"병이 있을 때 검사가 양성일 확률\"과 \"검사가 양성일 때 병이 있을 확률\"은 다릅니다. 둘을 이어 주는 것이 베이즈 정리입니다. 양쪽 모두 \"둘 다 일어날 확률\"을 다르게 적은 것일 뿐입니다."
         "mul_rule을 두 번 쓰면 P (A ∩ B) = P (B ∩ A)가 되고, inter_comm으로 닫습니다."
         "rw [mul_rule], rw [mul_rule], rw [inter_comm], rfl"
  theorem bayes (A B : Ev) : Pc A B * P B = Pc B A * P A := by
    rw [mul_rule]
    rw [mul_rule]
    rw [inter_comm]
    rfl

Stage "cond.5" "연습: 함께 일어날 수 없으면" practice par: 4
  teaches: "함께 일어날 수 없는 사건의 조건부 확률"
  hints: "A와 B가 함께 일어날 수 없으면, B가 일어났을 때 A가 일어날 길은 없습니다."
         "mul_rule로 P (A ∩ B)를 만들고, h와 P_empty로 0으로 바꿉니다."
         "rw [mul_rule], rw [h], rw [P_empty], rfl"
  no_card
  theorem mul_rule_disj (A B : Ev) (h : A ∩ B = ∅) : Pc A B * P B = 0 := by
    rw [mul_rule]
    rw [h]
    rw [P_empty]
    rfl

Stage "cond.6" "경우를 나눠 더하기" theorem par: 4
  teaches: "전체 확률의 법칙: B인 경우와 B가 아닌 경우로 나눠 더한다"
  hints: "A의 확률을 바로 알기 어려울 때는 경우를 나눕니다. 비가 오는 날의 지각 확률과 비가 오지 않는 날의 지각 확률을, 각 날의 확률을 곱해 더하면 전체 지각 확률입니다. 사건과 확률 월드에서 만든 쪼개기 카드 P_split이 다시 쓰입니다."
         "mul_rule을 두 번 쓰면 P (A ∩ B) + P (A ∩ Bᶜ)이고, P_split이 이것을 P A로 묶습니다."
         "rw [mul_rule], rw [mul_rule], rw [P_split], rfl"
  theorem P_total (A B : Ev) : Pc A B * P B + Pc A Bᶜ * P Bᶜ = P A := by
    rw [mul_rule]
    rw [mul_rule]
    rw [P_split]
    rfl

Stage "cond.7" "연습: 세 사건을 차례로" practice par: 3
  teaches: "조건부 확률을 차례로 곱하면 모두 일어날 확률이다"
  hints: "C가 일어나고, 그때 B가 일어나고, 그때 A가 일어날 확률을 차례로 곱합니다. 카드를 한 장씩 뽑을 때 쓰는 계산입니다."
         "mul_rule을 쓰면 괄호 안이 P (B ∩ C)로 묶여 Pc A (B ∩ C) * P (B ∩ C)가 되어, mul_rule을 한 번 더 쓸 수 있습니다."
         "rw [mul_rule], rw [mul_rule], rfl"
  no_card
  theorem mul_rule_chain (A B C : Ev) : Pc A (B ∩ C) * (Pc B C * P C) = P (A ∩ (B ∩ C)) := by
    rw [mul_rule]
    rw [mul_rule]
    rfl

Stage "cond.8" "베이즈 정리의 온전한 꼴" theorem par: 3
  teaches: "조건을 뒤집을 때 분모는 경우를 나눠 더한 것이다"
  hints: "검사 문제에서 실제로 쓰는 꼴입니다. 아는 것은 \"병이 있을 때 양성일 확률\"과 \"병이 없을 때 양성일 확률\"뿐이고, 양성일 확률 P A는 모릅니다. 그 자리에 경우를 나눠 더한 것이 들어갑니다. 길어 보이지만 만든 카드 둘이면 됩니다."
         "P_total이 괄호 안을 P A로 묶습니다. 남은 Pc B A * P A = Pc A B * P B는 bayes로 바꾸면 같은 식입니다."
         "rw [P_total], rw [bayes], rfl"
  no_card
  theorem bayes_total (A B : Ev) : Pc B A * (Pc A B * P B + Pc A Bᶜ * P Bᶜ) = Pc A B * P B := by
    rw [P_total]
    rw [bayes]
    rfl

Stage "cond.9" "서로 상관없는 사건" theorem par: 2
  teaches: "독립: 둘 다 일어날 확률이 두 확률의 곱인 것. 조건이 붙어도 확률이 달라지지 않는다"
  hints: "동전을 두 번 던질 때 첫 번째 결과는 두 번째 결과에 아무 영향이 없습니다. 이런 두 사건을 독립이라고 부르고, 식으로는 P (A ∩ B) = P A * P B라고 적습니다. 가정 h가 그 말입니다. 독립이면 B가 일어났다는 것을 알아도 A의 확률이 그대로입니다(양쪽에 P B가 곱해진 꼴로 적었습니다)."
         "mul_rule로 왼쪽을 P (A ∩ B)로 바꾸면 가정 h와 같은 식입니다."
         "rw [mul_rule], exact h"
  no_card
  theorem indep_cond (A B : Ev) (h : P (A ∩ B) = P A * P B) : Pc A B * P B = P A * P B := by
    rw [mul_rule]
    exact h

Stage "cond.10" "독립은 서로의 일" theorem par: 3
  teaches: "A가 B와 독립이면 B도 A와 독립이다"
  hints: "독립은 한쪽만의 성질이 아닙니다. 순서를 바꿔 적어도 같은 말입니다."
         "inter_comm으로 B ∩ A를 A ∩ B로, mul_comm으로 P B * P A를 P A * P B로 뒤집으면 h와 같습니다."
         "rw [inter_comm], rw [mul_comm], exact h"
  no_card
  theorem indep_symm (A B : Ev) (h : P (A ∩ B) = P A * P B) : P (B ∩ A) = P B * P A := by
    rw [inter_comm]
    rw [mul_comm]
    exact h

Stage "cond.11" "연습: 겹치지 않는데 독립이면" practice par: 4
  teaches: "\"함께 일어날 수 없다\"와 \"독립\"은 다른 말이다"
  hints: "겹치지 않는 것과 독립인 것을 헷갈리기 쉽습니다. 함께 일어날 수 없는 두 사건은 오히려 서로 크게 얽혀 있습니다. 하나가 일어나면 다른 하나는 못 일어나니까요. 둘 다 성립하려면 두 확률의 곱이 0이어야 합니다."
         "h2를 거꾸로 써서 P A * P B를 P (A ∩ B)로 바꾸고, h1과 P_empty로 0으로 만듭니다."
         "rw [← h2], rw [h1], rw [P_empty], rfl"
  no_card
  theorem indep_disj (A B : Ev) (h1 : A ∩ B = ∅) (h2 : P (A ∩ B) = P A * P B) : P A * P B = 0 := by
    rw [← h2]
    rw [h1]
    rw [P_empty]
    rfl

Stage "cond.12" "독립이면 여사건과도 독립" theorem par: 6
  teaches: "A가 B와 독립이면 B가 일어나지 않는 것과도 독립이다"
  hints: "B가 일어나는지가 A와 상관없다면, B가 일어나지 않는지도 A와 상관없습니다. 사건과 확률 월드의 카드 P_inter_compl과 P_compl로 양쪽을 풀어 쓰면 같은 식이 됩니다."
         "P_inter_compl로 왼쪽을 P A - P (A ∩ B)로 만들고 h로 P A - P A * P B로 바꿉니다. 오른쪽은 P_compl로 P A * (1 - P B)가 되고, mul_sub과 mul_one으로 펴면 같은 식입니다."
         "rw [P_inter_compl], rw [h], rw [P_compl], rw [mul_sub], rw [mul_one], rfl"
  theorem indep_compl (A B : Ev) (h : P (A ∩ B) = P A * P B) : P (A ∩ Bᶜ) = P A * P Bᶜ := by
    rw [P_inter_compl]
    rw [h]
    rw [P_compl]
    rw [mul_sub]
    rw [mul_one]
    rfl

Stage "cond.13" "연습: 반드시 일어나는 사건" practice par: 4
  teaches: "반드시 일어나는 사건은 모든 사건과 독립이다"
  hints: "Ω는 언제나 일어나므로 어떤 사건에 대해서도 알려 주는 것이 없습니다. 그래서 모든 사건과 독립입니다."
         "inter_univ로 왼쪽을 P A로, P_univ와 mul_one으로 오른쪽을 P A로 줄입니다."
         "rw [inter_univ], rw [P_univ], rw [mul_one], rfl"
  no_card
  theorem indep_univ (A : Ev) : P (A ∩ Ω) = P A * P Ω := by
    rw [inter_univ]
    rw [P_univ]
    rw [mul_one]
    rfl

Stage "cond.14" "보스: 둘 다 일어나지 않는 것" boss par: 7
  teaches: "A와 B가 독립이면 두 여사건도 독립이다. 만든 카드를 가정에 두 번 쓴다"
  hints: "A와 B가 독립이면 \"A가 일어나지 않는 것\"과 \"B가 일어나지 않는 것\"도 독립입니다. 계산으로 밀면 길어집니다. 대신 방금 만든 카드 indep_compl을 보세요. 이 카드는 독립인 짝의 뒤쪽을 여사건으로 바꿔 줍니다. 앞쪽도 바꾸려면 어떻게 해야 할까요?"
         "have에 indep_compl을 올리고 h를 넣으면 h2: P (A ∩ Bᶜ) = P A * P Bᶜ입니다. inter_comm과 mul_comm으로 h2의 순서를 뒤집으면 h2: P (Bᶜ ∩ A) = P Bᶜ * P A, 곧 Bᶜ과 A가 독립이라는 말입니다. 여기에 indep_compl을 한 번 더 쓰면 h3: P (Bᶜ ∩ Aᶜ) = P Bᶜ * P Aᶜ입니다. 목표의 순서를 inter_comm과 mul_comm으로 뒤집으면 h3과 같습니다."
         "have h2 := indep_compl h, rw [inter_comm] at h2, rw [mul_comm] at h2, have h3 := indep_compl h2, rw [inter_comm], rw [mul_comm], exact h3"
  no_card
  theorem indep_compl_compl (A B : Ev) (h : P (A ∩ B) = P A * P B) : P (Aᶜ ∩ Bᶜ) = P Aᶜ * P Bᶜ := by
    have h2 := indep_compl h
    rw [inter_comm] at h2
    rw [mul_comm] at h2
    have h3 := indep_compl h2
    rw [inter_comm]
    rw [mul_comm]
    exact h3

Stage "cond.c1" "도전: 조건이 붙어도 확률이다" challenge par: 6 difficulty: 2
  teaches: "같은 조건에서 A일 확률과 A가 아닐 확률을 더하면 1이다(조건의 확률을 곱한 꼴)"
  hints: "B가 일어났을 때 A가 일어날 확률과 일어나지 않을 확률을 더하면 1이어야 합니다. 조건이 붙어도 확률은 확률입니다. 나눗셈이 없으니 양쪽에 P B를 곱한 꼴로 적었습니다. 이번에는 조건 B를 A로 쪼갭니다."
         "mul_rule을 두 번 쓰면 P (A ∩ B) + P (Aᶜ ∩ B)입니다. inter_comm A B와 inter_comm Aᶜ B로 둘 다 B를 앞으로 보내면 P (B ∩ A) + P (B ∩ Aᶜ)이고, P_split이 P B로 묶습니다."
         "rw [mul_rule], rw [mul_rule], rw [inter_comm A B], rw [inter_comm Aᶜ B], rw [P_split], rfl"
  no_card
  theorem cond_compl (A B : Ev) : Pc A B * P B + Pc Aᶜ B * P B = P B := by
    rw [mul_rule]
    rw [mul_rule]
    rw [inter_comm A B]
    rw [inter_comm Aᶜ B]
    rw [P_split]
    rfl

Stage "cond.c2" "도전: 자기 자신과 독립인 사건" challenge par: 6 difficulty: 2
  teaches: "자기 자신과 독립인 사건의 확률은 0 아니면 1뿐이다"
  hints: "사건이 자기 자신과 독립일 수 있을까요? 그러려면 P A = P A * P A여야 합니다. 제곱해서 자기가 되는 수는 0과 1뿐이니, 그런 사건은 절대 일어나지 않거나 반드시 일어납니다. 환에는 \"0 아니면 1\"이라는 말을 적을 방법이 마땅치 않아 P A * (1 - P A) = 0으로 적었습니다."
         "inter_self를 h에 쓰면 h: P A = P A * P A입니다. 목표를 mul_sub과 mul_one으로 펴면 P A - P A * P A이고, h를 거꾸로 써서 P A * P A를 P A로 바꾸면 sub_self가 닫습니다."
         "rw [inter_self] at h, rw [mul_sub], rw [mul_one], rw [← h], rw [sub_self], rfl"
  no_card
  theorem indep_self (A : Ev) (h : P (A ∩ A) = P A * P A) : P A * (1 - P A) = 0 := by
    rw [inter_self] at h
    rw [mul_sub]
    rw [mul_one]
    rw [← h]
    rw [sub_self]
    rfl

Stage "cond.c3" "도전: 어느 쪽이든 같은 확률이면" challenge par: 8 difficulty: 3
  teaches: "B가 일어나든 아니든 A의 조건부 확률이 같은 값이면, 그 값이 A의 확률이다"
  hints: "B가 일어났을 때도, 일어나지 않았을 때도 A의 확률이 같은 수 k라면, B를 모를 때의 확률도 k입니다. 경우를 나눠 더하는 카드 P_total로 P A를 풀어 쓰면 k가 두 번 나옵니다. k를 밖으로 묶어 보세요."
         "have에 P_total을 올리고 A, B를 넣어 h3을 꺼내고, h3을 거꾸로 써서 P A를 Pc A B * P B + Pc A Bᶜ * P Bᶜ으로 바꿉니다. h1, h2로 조건부 확률을 k로 바꾸면 k * P B + k * P Bᶜ입니다. mul_add를 거꾸로 써서 k * (P B + P Bᶜ)로 묶고, P_compl_add와 mul_one으로 닫습니다."
         "have h3 := P_total A B, rw [← h3], rw [h1], rw [h2], rw [← mul_add], rw [P_compl_add], rw [mul_one], rfl"
  no_card
  theorem P_of_cond_eq (A B : Ev) (k : R) (h1 : Pc A B = k) (h2 : Pc A Bᶜ = k) : P A = k := by
    have h3 := P_total A B
    rw [← h3]
    rw [h1]
    rw [h2]
    rw [← mul_add]
    rw [P_compl_add]
    rw [mul_one]
    rfl

Stage "expect.1" "더한 것의 기댓값" theorem par: 3
  teaches: "확률변수와 기댓값 E. 규칙 카드 E_add: 더한 것의 기댓값은 기댓값의 합이다"
  cards: [E_add]
  hints: "이 월드에서는 환의 글자를 확률변수로 읽습니다. X, Y, Z는 \"주사위의 눈\"처럼 결과에 따라 값이 정해지는 수입니다. 더하기와 곱하기의 카드는 환에서 쓰던 것 그대로입니다. 새로 생긴 것은 E입니다. E X는 X의 기댓값, 곧 여러 번 해 보았을 때의 평균입니다. 첫 규칙은 E_add입니다. 더한 것의 기댓값은 기댓값을 더한 것입니다. 두 확률변수가 서로 얽혀 있어도 성립합니다."
         "X + Y + Z는 (X + Y) + Z입니다. E_add를 두 번 쓰면 됩니다."
         "rw [E_add], rw [E_add], rfl"
  no_card
  theorem E_add_three (X Y Z : R) : E (X + Y + Z) = E X + E Y + E Z := by
    rw [E_add]
    rw [E_add]
    rfl

Stage "expect.2" "0의 기댓값" theorem par: 4
  teaches: "늘 0인 확률변수의 기댓값은 0이다"
  hints: "늘 0인 확률변수의 평균은 0입니다. 규칙에는 없고 E_add에서 나옵니다. 환의 월드에서 쓴 카드 eq_zero_of_add_self를 떠올려 보세요."
         "apply에 eq_zero_of_add_self를 올리면 목표가 E 0 + E 0 = E 0이 됩니다. E_add를 거꾸로 써서 E (0 + 0)으로 묶고 add_zero로 줄입니다."
         "apply eq_zero_of_add_self, rw [← E_add], rw [add_zero], rfl"
  theorem E_zero : E 0 = 0 := by
    apply eq_zero_of_add_self
    rw [← E_add]
    rw [add_zero]
    rfl

Stage "expect.3" "부호를 바꾼 것의 기댓값" theorem par: 5
  teaches: "부호를 바꾼 확률변수의 기댓값은 기댓값의 부호를 바꾼 것이다"
  hints: "반대수임을 보이려면 더해서 0이 됨을 보이면 됩니다(eq_neg_of_add_eq_zero)."
         "apply에 eq_neg_of_add_eq_zero를 올리면 목표가 E X + E (-X) = 0이 됩니다. E_add를 거꾸로 써서 E (X + -X)로 묶고, add_neg와 E_zero로 닫습니다."
         "apply eq_neg_of_add_eq_zero, rw [← E_add], rw [add_neg], rw [E_zero], rfl"
  theorem E_neg (X : R) : E (-X) = -E X := by
    apply eq_neg_of_add_eq_zero
    rw [← E_add]
    rw [add_neg]
    rw [E_zero]
    rfl

Stage "expect.4" "뺀 것의 기댓값" theorem par: 5
  teaches: "뺀 것의 기댓값은 기댓값의 차다"
  hints: "빼기는 풀어서 다루고 다시 묶습니다."
         "sub_def로 E (X + -Y)를 만들고 E_add로 나눕니다. E_neg가 E (-Y)를 -E Y로 바꾸면 sub_def를 거꾸로 써서 빼기로 묶습니다."
         "rw [sub_def], rw [E_add], rw [E_neg], rw [← sub_def], rfl"
  theorem E_sub (X Y : R) : E (X - Y) = E X - E Y := by
    rw [sub_def]
    rw [E_add]
    rw [E_neg]
    rw [← sub_def]
    rfl

Stage "expect.5" "연습: 1을 뺀 것" practice par: 3
  teaches: "규칙 카드 E_one: 늘 1인 확률변수의 기댓값은 1이다"
  cards: [E_one]
  hints: "둘째 규칙은 E_one입니다. 늘 1인 확률변수의 평균은 1입니다. 미적분 나무에서 D 1 = 0은 끌어낼 수 있었지만, E 1 = 1은 끌어낼 수 없어서 규칙으로 받습니다."
         "E_sub로 E X - E 1을 만들고 E_one으로 바꿉니다."
         "rw [E_sub], rw [E_one], rfl"
  no_card
  theorem E_sub_one (X : R) : E (X - 1) = E X - 1 := by
    rw [E_sub]
    rw [E_one]
    rfl

Stage "expect.6" "기댓값의 기댓값" theorem par: 5
  teaches: "규칙 카드 E_E_mul: 기댓값은 정해진 수라서 E 밖으로 나온다. 기댓값을 한 번 더 구해도 그대로다"
  cards: [E_E_mul]
  hints: "셋째이자 마지막 규칙입니다. E X는 더는 결과에 따라 달라지지 않는, 정해진 수입니다. 정해진 수를 곱한 것의 평균은 평균에 그 수를 곱한 것입니다. E_E_mul: E (E X * Y) = E X * E Y. 이 규칙으로 \"기댓값의 기댓값은 그대로\"임을 보입니다. 그런데 E (E X)에는 곱셈이 없습니다. 곱셈을 만들어 주어야 합니다."
         "mul_one을 거꾸로 써서 첫 번째 E X만 E X * 1로 바꿉니다(nth_rw 1). 그러면 왼쪽이 E (E X * 1)이고 E_E_mul을 쓸 수 있습니다. E X * E 1이 되면 E_one과 mul_one으로 닫습니다."
         "nth_rw 1 [← mul_one (E X)], rw [E_E_mul], rw [E_one], rw [mul_one], rfl"
  theorem E_E (X : R) : E (E X) = E X := by
    nth_rw 1 [← mul_one (E X)]
    rw [E_E_mul]
    rw [E_one]
    rw [mul_one]
    rfl

Stage "expect.7" "연습: 평균을 뺀 것" practice par: 4
  teaches: "확률변수에서 그 평균을 빼면 기댓값이 0이 된다"
  hints: "X에서 그 평균을 빼면 평균이 0인 확률변수가 됩니다. 평균에서 얼마나 벗어났는지를 재는 값(편차)이고, 뒤에서 분산을 다룰 때 쓰입니다."
         "E_sub로 E X - E (E X)를 만들고, E_E로 뒤쪽을 E X로 바꾸면 sub_self가 닫습니다."
         "rw [E_sub], rw [E_E], rw [sub_self], rfl"
  theorem E_center (X : R) : E (X - E X) = 0 := by
    rw [E_sub]
    rw [E_E]
    rw [sub_self]
    rfl

Stage "expect.8" "정해진 수를 곱하면" theorem par: 3
  teaches: "기댓값이 자기 자신인 것(상수)은 E 밖으로 나온다"
  hints: "E c = c라는 가정은 c가 결과에 따라 달라지지 않는 정해진 수(상수)라는 뜻입니다. 평균을 내도 그대로이니까요. 상수는 E 밖으로 나옵니다. E_E_mul은 \"E 무엇\"의 꼴만 밖으로 꺼내 주므로, c를 그런 꼴로 바꿔 적어야 합니다."
         "hc를 거꾸로 쓰면 c가 모두 E c로 바뀌어 E (E c * X) = E c * E X가 됩니다. E_E_mul을 쓰면 양쪽이 같습니다."
         "rw [← hc], rw [E_E_mul], rfl"
  no_card
  theorem E_const_mul (c X : R) (hc : E c = c) : E (c * X) = c * E X := by
    rw [← hc]
    rw [E_E_mul]
    rfl

Stage "expect.9" "연습: 뒤에 곱해진 기댓값" practice par: 4
  teaches: "기댓값이 뒤에 곱해져 있어도 밖으로 나온다"
  hints: "E_E_mul은 기댓값이 앞에 곱해진 꼴입니다. 뒤에 곱해진 꼴도 카드로 만들어 둡니다."
         "mul_comm X (E Y)로 순서를 뒤집어 E (E Y * X)를 만들고 E_E_mul을 씁니다. E Y * E X가 되면 mul_comm (E Y) (E X)로 다시 뒤집습니다."
         "rw [mul_comm X (E Y)], rw [E_E_mul], rw [mul_comm (E Y) (E X)], rfl"
  theorem E_mul_E (X Y : R) : E (X * E Y) = E X * E Y := by
    rw [mul_comm X (E Y)]
    rw [E_E_mul]
    rw [mul_comm (E Y) (E X)]
    rfl

Stage "expect.10" "분산" theorem par: 5
  teaches: "새 기호 Var(분산)와 카드 var_def: 제곱의 평균에서 평균의 제곱을 뺀 것. 상수의 분산은 0이다"
  cards: [var_def]
  hints: "Var X는 X의 분산입니다. 값이 평균에서 얼마나 흩어져 있는지를 잽니다. 정의는 var_def입니다. Var X = E (X * X) - E X * E X, 곧 제곱의 평균에서 평균의 제곱을 뺀 것입니다. 늘 같은 값인 상수는 흩어져 있지 않으니 분산이 0이어야 합니다."
         "var_def로 풀면 E (c * c) - E c * E c입니다. hc를 거꾸로 써서 첫 번째 c만 E c로 바꾸면(nth_rw 1) E (E c * c)가 되고, E_E_mul이 E c * E c로 바꿉니다. 같은 것을 뺐으니 sub_self가 닫습니다."
         "rw [var_def], nth_rw 1 [← hc], rw [E_E_mul], rw [sub_self], rfl"
  no_card
  theorem var_const (c : R) (hc : E c = c) : Var c = 0 := by
    rw [var_def]
    nth_rw 1 [← hc]
    rw [E_E_mul]
    rw [sub_self]
    rfl

Stage "expect.11" "분산을 보는 다른 눈" theorem par: 5
  teaches: "분산은 \"평균을 뺀 것\"에 X를 곱한 것의 기댓값이다"
  hints: "분산의 정의에는 평균을 뺀 값이 보이지 않습니다. 그런데 오른쪽을 펴 보면 정의와 같습니다."
         "var_def로 왼쪽을 풉니다. 오른쪽은 sub_mul로 E (X * X - E X * X)로 펴고, E_sub로 나눈 다음 E_E_mul로 E (E X * X)를 E X * E X로 바꿉니다."
         "rw [var_def], rw [sub_mul], rw [E_sub], rw [E_E_mul], rfl"
  no_card
  theorem var_eq (X : R) : Var X = E ((X - E X) * X) := by
    rw [var_def]
    rw [sub_mul]
    rw [E_sub]
    rw [E_E_mul]
    rfl

Stage "expect.12" "공분산" theorem par: 3
  teaches: "새 기호 Cov(공분산)와 카드 cov_def. 자기 자신과의 공분산이 분산이다"
  cards: [cov_def]
  hints: "Cov X Y는 X와 Y의 공분산입니다. 둘이 함께 커지고 작아지는 정도를 잽니다. 정의는 cov_def입니다. Cov X Y = E (X * Y) - E X * E Y. 분산의 정의와 닮았습니다. Y 자리에 X를 넣으면 분산입니다."
         "cov_def와 var_def로 양쪽을 풀면 같은 식입니다."
         "rw [cov_def], rw [var_def], rfl"
  theorem cov_self (X : R) : Cov X X = Var X := by
    rw [cov_def]
    rw [var_def]
    rfl

Stage "expect.13" "연습: 순서를 바꿔도" practice par: 5
  teaches: "공분산은 순서를 바꿔도 같다"
  hints: "X와 Y가 함께 움직이는 정도는 Y와 X가 함께 움직이는 정도와 같습니다."
         "cov_def를 두 번 써서 양쪽을 풉니다. mul_comm X Y와 mul_comm (E X) (E Y)로 왼쪽의 곱을 뒤집으면 같은 식입니다."
         "rw [cov_def], rw [cov_def], rw [mul_comm X Y], rw [mul_comm (E X) (E Y)], rfl"
  theorem cov_comm (X Y : R) : Cov X Y = Cov Y X := by
    rw [cov_def]
    rw [cov_def]
    rw [mul_comm X Y]
    rw [mul_comm (E X) (E Y)]
    rfl

Stage "expect.14" "연습: 독립이면" practice par: 4
  teaches: "곱의 기댓값이 기댓값의 곱이면 공분산은 0이다"
  hints: "두 확률변수가 독립이면 곱의 기댓값이 기댓값의 곱입니다(가정 h). 그러면 공분산은 0입니다. 서로 상관없는 둘은 함께 움직이지 않습니다."
         "cov_def로 풀고 h로 E (X * Y)를 바꾸면 같은 것을 뺀 꼴입니다."
         "rw [cov_def], rw [h], rw [sub_self], rfl"
  no_card
  theorem cov_of_indep (X Y : R) (h : E (X * Y) = E X * E Y) : Cov X Y = 0 := by
    rw [cov_def]
    rw [h]
    rw [sub_self]
    rfl

Stage "expect.15" "연습: 상수와의 공분산" practice par: 5
  teaches: "정해진 수는 어떤 확률변수와도 함께 움직이지 않는다"
  hints: "E Y는 정해진 수입니다. 움직이지 않는 것과의 공분산은 0입니다."
         "cov_def로 풀면 E (X * E Y) - E X * E (E Y)입니다. E_mul_E가 앞쪽을 E X * E Y로, E_E가 뒤쪽의 E (E Y)를 E Y로 바꿉니다."
         "rw [cov_def], rw [E_mul_E], rw [E_E], rw [sub_self], rfl"
  no_card
  theorem cov_const (X Y : R) : Cov X (E Y) = 0 := by
    rw [cov_def]
    rw [E_mul_E]
    rw [E_E]
    rw [sub_self]
    rfl

Stage "expect.16" "보스: 평균에서 벗어난 것끼리" boss par: 11
  teaches: "공분산의 뜻: 각자 평균에서 벗어난 값을 곱한 것의 기댓값"
  hints: "공분산이 왜 \"함께 움직이는 정도\"인지 보여 주는 식입니다. X가 평균보다 클 때 Y도 평균보다 크면 곱이 양수이고, 엇갈리면 음수입니다. 그 곱의 평균이 공분산입니다. 오른쪽을 펴서 정의와 맞춥니다. 뒤쪽 괄호부터 펴면 \"평균을 뺀 것의 기댓값은 0\"(E_center)이 한 조각을 통째로 지워 줍니다."
         "mul_sub로 뒤쪽 괄호를 펴고 E_sub로 나누면 E ((X - E X) * Y) - E ((X - E X) * E Y)입니다. E_mul_E로 뒤쪽을 E (X - E X) * E Y로 꺼내면 E_center가 0으로 만들고, zero_mul과 sub_zero로 지웁니다. 남은 E ((X - E X) * Y)는 sub_mul, E_sub, E_E_mul로 E (X * Y) - E X * E Y가 됩니다. 왼쪽을 cov_def로 풀면 같은 식입니다."
         "rw [mul_sub], rw [E_sub], rw [E_mul_E], rw [E_center], rw [zero_mul], rw [sub_zero], rw [sub_mul], rw [E_sub], rw [E_E_mul], rw [cov_def], rfl"
  theorem cov_center (X Y : R) : Cov X Y = E ((X - E X) * (Y - E Y)) := by
    rw [mul_sub]
    rw [E_sub]
    rw [E_mul_E]
    rw [E_center]
    rw [zero_mul]
    rw [sub_zero]
    rw [sub_mul]
    rw [E_sub]
    rw [E_E_mul]
    rw [cov_def]
    rfl

Stage "expect.c1" "도전: 분산의 뜻" challenge par: 3 difficulty: 1
  teaches: "분산은 평균에서 벗어난 값의 제곱의 기댓값이다"
  hints: "분산의 본래 뜻입니다. 평균에서 벗어난 값을 제곱해 평균을 낸 것입니다. 처음부터 펴도 되지만, 보스에서 얻은 카드가 있습니다. 분산은 자기 자신과의 공분산이었습니다."
         "cov_self를 거꾸로 써서 Var X를 Cov X X로 바꾸고, cov_center로 풀면 같은 식입니다."
         "rw [← cov_self], rw [cov_center], rfl"
  no_card
  theorem var_center (X : R) : Var X = E ((X - E X) * (X - E X)) := by
    rw [← cov_self]
    rw [cov_center]
    rfl

Stage "expect.c2" "도전: 평균이 0이면" challenge par: 5 difficulty: 1
  teaches: "평균이 0인 확률변수의 분산은 제곱의 기댓값이다"
  hints: "평균이 0이면 빼는 것이 없으니 분산은 제곱의 평균 그대로입니다."
         "var_def로 풀고 h로 E X를 0으로 바꾸면 E (X * X) - 0 * 0입니다. mul_zero와 sub_zero로 지웁니다."
         "rw [var_def], rw [h], rw [mul_zero], rw [sub_zero], rfl"
  no_card
  theorem var_of_mean_zero (X : R) (h : E X = 0) : Var X = E (X * X) := by
    rw [var_def]
    rw [h]
    rw [mul_zero]
    rw [sub_zero]
    rfl

Stage "expect.c3" "도전: 0 아니면 1인 확률변수" challenge par: 5 difficulty: 2
  teaches: "제곱해도 그대로인 확률변수(0 아니면 1)의 분산은 p(1 - p)이다"
  hints: "어떤 사건이 일어나면 1, 아니면 0인 확률변수가 있습니다. 이런 것은 제곱해도 그대로입니다(가정 h). 이때 기댓값 E X는 사건의 확률 p이고, 분산은 p(1 - p)입니다. 동전 던지기의 분산이 여기서 나옵니다."
         "var_def로 풀고 h로 X * X를 X로 바꾸면 E X - E X * E X입니다. 오른쪽을 mul_sub과 mul_one으로 펴면 같은 식입니다."
         "rw [var_def], rw [h], rw [mul_sub], rw [mul_one], rfl"
  no_card
  theorem var_indicator (X : R) (h : X * X = X) : Var X = E X * (1 - E X) := by
    rw [var_def]
    rw [h]
    rw [mul_sub]
    rw [mul_one]
    rfl

Stage "expect.c4" "도전: 상수배의 분산" challenge par: 12 difficulty: 3
  teaches: "확률변수에 상수를 곱하면 분산은 상수의 제곱배가 된다"
  hints: "값을 두 배로 늘리면 흩어진 정도(분산)는 네 배가 됩니다. 일반적으로 c배 하면 분산은 c * c배입니다. 양쪽을 정의로 풀면 길어 보이지만, 환의 월드에서 만든 카드 mul_mul_self(a * b * (a * b) = a * a * (b * b))가 곱의 순서를 한 번에 정리해 줍니다. 상수 c를 E 밖으로 꺼내려면 c를 E c로 바꿔 적어야 합니다."
         "var_def를 두 번 써서 양쪽을 풉니다. mul_mul_self로 c * X * (c * X)를 c * c * (X * X)로 바꾸고 mul_assoc으로 c * (c * (X * X))로 옮깁니다. hc를 거꾸로 써서 c를 모두 E c로 바꾸면 E_E_mul을 세 번 쓸 수 있고, 왼쪽이 E c * (E c * E (X * X)) - E c * E X * (E c * E X)가 됩니다. 오른쪽을 mul_sub로 펴고, 왼쪽 앞쪽은 mul_assoc을 거꾸로, 뒤쪽은 mul_mul_self로 맞춥니다."
         "rw [var_def], rw [var_def], rw [mul_mul_self], rw [mul_assoc], rw [← hc], rw [E_E_mul], rw [E_E_mul], rw [E_E_mul], rw [mul_sub], rw [← mul_assoc], rw [mul_mul_self], rfl"
  no_card
  theorem var_const_mul (c X : R) (hc : E c = c) : Var (c * X) = c * c * Var X := by
    rw [var_def]
    rw [var_def]
    rw [mul_mul_self]
    rw [mul_assoc]
    rw [← hc]
    rw [E_E_mul]
    rw [E_E_mul]
    rw [E_E_mul]
    rw [mul_sub]
    rw [← mul_assoc]
    rw [mul_mul_self]
    rfl

end Rng

namespace Garden

def World.event : WorldData where
  id := "event"
  name := "사건"
  requires := List.cons "expand.11" List.nil
  tree := "prob"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "∅" <| List.cons "Ω" List.nil
  useOps := List.cons "∩" <| List.cons "∪" <| List.cons "ᶜ" List.nil
  stages := List.cons Stage.«event.1» <|
    List.cons Stage.«event.2» <|
    List.cons Stage.«event.3» <|
    List.cons Stage.«event.4» <|
    List.cons Stage.«event.5» <|
    List.cons Stage.«event.6» <|
    List.cons Stage.«event.7» <|
    List.cons Stage.«event.8» <|
    List.cons Stage.«event.9» <|
    List.cons Stage.«event.10» <|
    List.cons Stage.«event.11» <|
    List.cons Stage.«event.12» <|
    List.cons Stage.«event.13» <|
    List.cons Stage.«event.c1» <|
    List.cons Stage.«event.c2» <|
    List.cons Stage.«event.c3» List.nil

def World.chance : WorldData where
  id := "chance"
  name := "확률의 덧셈"
  requires := List.cons "event.13" List.nil
  tree := "prob"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "∅" <| List.cons "Ω" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" <| List.cons "∩" <| List.cons "∪" <| List.cons "ᶜ" <| List.cons "P" List.nil
  stages := List.cons Stage.«chance.1» <|
    List.cons Stage.«chance.2» <|
    List.cons Stage.«chance.3» <|
    List.cons Stage.«chance.4» <|
    List.cons Stage.«chance.5» <|
    List.cons Stage.«chance.6» <|
    List.cons Stage.«chance.7» <|
    List.cons Stage.«chance.8» <|
    List.cons Stage.«chance.9» <|
    List.cons Stage.«chance.10» <|
    List.cons Stage.«chance.11» <|
    List.cons Stage.«chance.12» <|
    List.cons Stage.«chance.13» <|
    List.cons Stage.«chance.14» <|
    List.cons Stage.«chance.c1» <|
    List.cons Stage.«chance.c2» <|
    List.cons Stage.«chance.c3» <|
    List.cons Stage.«chance.c4» List.nil

def World.cond : WorldData where
  id := "cond"
  name := "조건부 확률"
  requires := List.cons "chance.14" List.nil
  tree := "prob"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" <| List.cons "∅" <| List.cons "Ω" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" <| List.cons "∩" <| List.cons "∪" <| List.cons "ᶜ" <| List.cons "P" List.nil
  stages := List.cons Stage.«cond.1» <|
    List.cons Stage.«cond.2» <|
    List.cons Stage.«cond.3» <|
    List.cons Stage.«cond.4» <|
    List.cons Stage.«cond.5» <|
    List.cons Stage.«cond.6» <|
    List.cons Stage.«cond.7» <|
    List.cons Stage.«cond.8» <|
    List.cons Stage.«cond.9» <|
    List.cons Stage.«cond.10» <|
    List.cons Stage.«cond.11» <|
    List.cons Stage.«cond.12» <|
    List.cons Stage.«cond.13» <|
    List.cons Stage.«cond.14» <|
    List.cons Stage.«cond.c1» <|
    List.cons Stage.«cond.c2» <|
    List.cons Stage.«cond.c3» List.nil

def World.expect : WorldData where
  id := "expect"
  name := "기댓값"
  requires := List.cons "chance.14" List.nil
  tree := "prob"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" <| List.cons "E" List.nil
  stages := List.cons Stage.«expect.1» <|
    List.cons Stage.«expect.2» <|
    List.cons Stage.«expect.3» <|
    List.cons Stage.«expect.4» <|
    List.cons Stage.«expect.5» <|
    List.cons Stage.«expect.6» <|
    List.cons Stage.«expect.7» <|
    List.cons Stage.«expect.8» <|
    List.cons Stage.«expect.9» <|
    List.cons Stage.«expect.10» <|
    List.cons Stage.«expect.11» <|
    List.cons Stage.«expect.12» <|
    List.cons Stage.«expect.13» <|
    List.cons Stage.«expect.14» <|
    List.cons Stage.«expect.15» <|
    List.cons Stage.«expect.16» <|
    List.cons Stage.«expect.c1» <|
    List.cons Stage.«expect.c2» <|
    List.cons Stage.«expect.c3» <|
    List.cons Stage.«expect.c4» List.nil

end Garden
