module

prelude
public import Garden.Spike.VecSpace
import Garden.StageCmd
import Garden.Tactic

/-! # Spike: the `Stage` command on a statement that is not about `MyNat`.
It elaborates as it is. What it records is wrong, though: `thm` and the card names get the
prefix `MyNat.` (Garden/StageCmd.lean:83 and :104), so `export-content` would not find them. -/

public section

namespace Dom

Stage "vec.1" "0을 곱하면" theorem par: 4
  teaches: "벡터에 0을 곱하기"
  cards: [add_smul]
  hints: "힌트 1" "힌트 2" "힌트 3"
  theorem zero_smul_stage (v : V) : (0 : K) • v = 0 := by
    apply eq_zero_of_add_self
    rw [← add_smul]
    rw [add_zero]
    rfl

end Dom
