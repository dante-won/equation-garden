module

prelude
public import Garden.Game
import all Garden.Game

/-!
뺄셈의 정의와 규칙 카드의 대역. 게임에 넣을 때는 `Garden/Game.lean` 의 덧셈 옆에 들어갈 내용이다.
`Garden.Game` 처럼 몸체를 드러내지 않아서, 판에서는 아래 규칙 카드 넉 장으로만 뺄셈을 다룬다.
-/

public section

namespace MyNat

/-- 뺄셈. 뺄 것이 모자라면 0 에서 멈춘다. Lean 의 `Nat.sub` 와 같은 꼴이다. -/
def sub : MyNat → MyNat → MyNat
  | a, zero => a
  | a, succ b =>
    match sub a b with
    | zero => zero
    | succ c => c

instance instSub : Sub MyNat := ⟨sub⟩

theorem sub_zero (a : MyNat) : a - 0 = a := by rfl

theorem sub_succ (a b : MyNat) : a - succ b = a - b - 1 := by rfl

theorem succ_sub_one (a : MyNat) : succ a - 1 = a := by rfl

theorem zero_sub_one : (0 : MyNat) - 1 = 0 := by rfl

end MyNat
