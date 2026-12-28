import Scratch.Final.Integer
open MyNat
set_option linter.unusedVariables false

/-!
# 정상 코스(순서, 소수 월드)용 대역: 새 기호와 새 조작 (게임 콘텐츠가 아님)

| 게임 조작                    | 이 파일의 대역                          |
| ---------------------------- | --------------------------------------- |
| 가정의 "또는" 가르기         | `rcases h with h \| h`                  |
| 카드를 가정으로 꺼내 놓기    | `have h := 카드 수 수`                  |
| 카드에 가정 둘 넣기          | `apply 카드 at h1 and h2` (h1 이 결론으로 바뀜) |
| 강한 귀납                    | `strong_induction n` (ih : ∀ m, succ m ≤ n → …) |
| 참이거나 거짓이거나          | `split_cases P with h`                  |
| "그리고" 목표 나누기         | `constructor`                           |
| 꺼내기(∃ 와 "그리고"를 한 번에) | `obtain ⟨d, h1, h2⟩ := h`            |
-/
namespace MyNat

/-! "a 가 b 보다 작다"는 따로 기호를 두지 않고 `succ a ≤ b` 로 쓴다.
`<` 를 두면 식 안의 succ 가 기호 뒤에 숨어서 카드가 걸리는 자리가 보이지 않는다. -/

/-- 강한 귀납. 게임에서는 조작으로 준다. -/
theorem strong_induction {motive : MyNat → Prop}
    (h : ∀ n, (∀ m, succ m ≤ n → motive m) → motive n) (t : MyNat) : motive t := by
  have key : ∀ n m, succ m ≤ n → motive m := by
    intro n
    induction n with
    | zero =>
      intro m hm
      obtain ⟨c, hc⟩ := hm
      rw [succ_add] at hc
      exact absurd hc (succ_ne_zero _)
    | succ k ih =>
      intro m hm
      apply h
      intro j hj
      apply ih
      obtain ⟨c, hc⟩ := hm
      obtain ⟨d, hd⟩ := hj
      rw [succ_add] at hc
      have hc' := succ_inj hc
      rw [← hd] at hc'
      rw [add_assoc] at hc'
      exact (le_iff _ _).mpr ⟨d + c, hc'⟩
  exact h t (fun m hm => key t m hm)

/-- 계승. 규칙 카드 `fact_zero`, `fact_succ` 로만 쓴다. -/
def fact : MyNat → MyNat
  | zero => succ zero
  | succ n => mul (succ n) (fact n)
theorem fact_zero : fact 0 = 1 := rfl
theorem fact_succ (n : MyNat) : fact (succ n) = succ n * fact n := rfl

/-- 쪼갤 수 있는 수: 2 이상이고 자기보다 작은 약수가 있다. -/
@[reducible] def Composite (n : MyNat) : Prop := ∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n
/-- 소수: 2 이상이고 쪼갤 수 없다. -/
@[reducible] def Prime (p : MyNat) : Prop := 2 ≤ p ∧ ¬ Composite p

/-- 규칙 카드: 등식 뒤집기. -/
theorem eq_symm {a b : MyNat} (h : a = b) : b = a := h.symm

end MyNat

set_option hygiene false in
macro "strong_induction " x:ident : tactic =>
  `(tactic| induction $x:ident using MyNat.strong_induction with | h $x ih => ?_)

macro "split_cases " t:term " with " h:ident : tactic =>
  `(tactic| rcases Classical.em $t with $h:ident | $h:ident)

macro "apply " c:term " at " h1:ident " and " h2:ident : tactic =>
  `(tactic| first
    | replace $h1 := $c _ _ _ _ $h1 $h2
    | replace $h1 := $c _ _ _ $h1 $h2
    | replace $h1 := $c _ _ $h1 $h2
    | replace $h1 := $c _ $h1 $h2
    | replace $h1 := $c $h1 $h2)
