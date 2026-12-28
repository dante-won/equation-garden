import Garden.Content
import Lean

/-!
# 가지 월드 검증용 대역 택틱 (게임 콘텐츠가 아님)

함의 숲, 소거, 부등식, 정수론의 새 조작은 아직 게임 엔진에 없다. 이 파일은 설계 문서가 가정하는 뜻 그대로
동작하는 대역을 만들어, 판마다 모범 풀이가 실제로 통하는지와 수가 몇 개인지를 Lean 으로 확인하게 해 준다.

게임 조작과 대역의 짝:

| 게임 조작              | 이 파일의 대역                 | 뜻 |
| ---------------------- | ------------------------------ | --- |
| exact h                | `gexact h`                     | 가정이 목표와 글자 그대로 같을 때만 닫는다 (`with_reducible exact`) |
| rfl                    | `with_reducible rfl`           | 게임의 rfl 과 같은 엄격함 |
| rw [c] at h            | `rw [c] at h`                  | Lean 그대로. 게임 rw 는 rfl 을 자동으로 하지 않지만 여기서는 가정만 고치므로 차이가 없다 |
| 자리 골라 가정 고치기  | `nth_rw n [c] at h`            | 게임의 nth_rw 를 가정에도 |
| apply c at h           | `apply c at h`                 | 화살표 카드(또는 화살표 가정)에 가정을 넣어 결론으로 바꾼다. 수 인자는 가정 모양에서 채운다. ≠ 카드도 화살표로 본다 |
| apply c (목표에)       | `bapply c`                     | 목표를 카드의 가정으로 바꾼다 (`with_reducible apply`) |
| contradiction          | `gcontra`                      | 가정에 False 가 드러나 있을 때만 닫는다 (`with_reducible contradiction`) |
| cases x                | `cases x with \| zero => ?_ \| succ d => ?_` | 0 과 succ d 로 나눈다 |
| use e                  | `use e`                        | ≤ 와 ∣ 의 정의를 펼쳐 수를 내놓는다 |
| obtain                 | `obtain ⟨c, hc⟩ := h`          | Lean 그대로 |
| left / right / intro   | Lean 그대로                    | |

수 세기: 아래 파일들에서 택틱 한 줄이 게임의 한 수다.
-/
open Lean Elab Tactic Meta

set_option linter.unusedVariables false

namespace MyNat

/-- cases 가 `0` 과 `succ d` 를 보여 주게 한다. -/
@[cases_eliminator]
theorem casesOn' {motive : MyNat → Prop} (zero : motive 0)
    (succ : ∀ n, motive (succ n)) (t : MyNat) : motive t := by
  cases t with
  | zero => exact zero
  | succ n => exact succ n

/-! 규칙 카드 (증명 없이 받는 카드) -/
theorem succ_inj {a b : MyNat} (h : succ a = succ b) : a = b := MyNat.succ.inj h
theorem zero_ne_succ (a : MyNat) : (0 : MyNat) ≠ succ a := fun h => MyNat.noConfusion h
theorem succ_ne_zero (a : MyNat) : succ a ≠ (0 : MyNat) := fun h => MyNat.noConfusion h

/-! ≤ 와 ∣ : "얼마를 더하면 / 곱하면 닿는가". 결과를 오른쪽에 둔다. -/
instance instLE : LE MyNat := ⟨fun a b => ∃ c, a + c = b⟩
instance instDvd : Dvd MyNat := ⟨fun a b => ∃ c, a * c = b⟩

theorem le_iff (a b : MyNat) : a ≤ b ↔ ∃ c, a + c = b := Iff.rfl
theorem dvd_iff (a b : MyNat) : a ∣ b ↔ ∃ c, a * c = b := Iff.rfl

end MyNat

/-- 게임 `exact`: 가정이 목표와 글자 그대로 같아야 한다. -/
macro "gexact " e:term : tactic => `(tactic| with_reducible exact $e)

/-- 게임 `contradiction` (제한판): 가정에 False 가 드러나 있을 때만. -/
macro "gcontra" : tactic => `(tactic| with_reducible contradiction)

/-- 게임 `apply c at h`: 화살표 카드(또는 화살표 가정) `c` 에 가정 `h` 를 넣는다.
카드의 수 인자는 카드의 가정을 `h` 에 맞춰서 채운다(다른 수와 같은 reducible 엄격함). -/
elab "apply " c:term " at " h:ident : tactic => withMainContext do
  let hFVar ← getFVarId h
  let hType ← instantiateMVars (← hFVar.getType)
  let cExpr ← elabTerm c none
  let cType ← inferType cExpr
  let rec go (e ty : Expr) (fuel : Nat) : TacticM Expr := do
    match fuel with
    | 0 => throwError "no premise of {c} matches {h}"
    | fuel + 1 =>
      let ty ← whnf ty
      match ty with
      | .forallE _ d b _ =>
        if (← isProp d) then
          if (← withReducible (isDefEq d hType)) then
            return mkApp e (mkFVar hFVar)
          else throwError "the premise{indentExpr d}\nof {c} does not match {h} :{indentExpr hType}"
        else
          let m ← mkFreshExprMVar d
          go (mkApp e m) (b.instantiate1 m) fuel
      | _ => throwError "{c} is not an arrow"
  let pf ← instantiateMVars (← go cExpr cType 10)
  let pfType ← instantiateMVars (← inferType pf)
  let mvarId ← getMainGoal
  let mvarId ← mvarId.assert h.getId pfType pf
  let (_, mvarId) ← mvarId.intro1P
  let mvarId ← mvarId.clear hFVar
  replaceMainGoal [mvarId]

/-- 게임 `use x`: 수를 내놓는다. ≤ 와 ∣ 는 정의를 펼쳐서 받는다. -/
macro "use " e:term : tactic => `(tactic| first
  | with_reducible refine ⟨$e, ?_⟩
  | with_reducible refine (MyNat.le_iff _ _).mpr ⟨$e, ?_⟩
  | with_reducible refine (MyNat.dvd_iff _ _).mpr ⟨$e, ?_⟩)

/-- 게임 `apply c` (목표에). -/
macro "bapply " e:term : tactic => `(tactic| with_reducible apply $e)

/-- `nth_rw n [c] at h`: 자리 골라 가정 고치기. -/
macro "nth_rw " n:num " [" rules:Lean.Parser.Tactic.rwRule,* "]" " at " h:ident : tactic =>
  `(tactic| rw (occs := .pos (List.cons $(⟨n.raw⟩) List.nil)) [$rules,*] at $h:ident)
