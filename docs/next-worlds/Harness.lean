import Garden.Content
import Garden.Tactic
open Lean Elab Tactic Meta

/-!
# 대역: 1.5 의 새 조작 둘 (게임 콘텐츠가 아님)

| 게임 조작 | 이 파일의 대역 |
| --- | --- |
| 카드에 재료를 넣어 새 가정 만들기 | `have h := 카드 재료…` |
| "또는" 가정 가르기 | `cases_or h` |

`have` 의 뜻은 로드맵 1.5 의 것이다. 카드(또는 화살표 가정) 뒤에 재료를 적는다.
가정은 카드의 가정 칸에 순서대로 들어가고, 수 칸은 가정의 모양으로 정해지면 저절로 찬다.
가정만으로 정해지지 않는 수 칸만 수 재료로 순서대로 채운다.
`have h3 := le_trans h1 h2` 는 수 칸 셋이 모두 저절로 차고, `have h := le_total a b` 는 둘 다 손으로 채운다.
새 가정이 한 줄 늘고 재료로 쓴 가정은 그대로 남는다.
-/

namespace Garden.Plan

/-- `have h := c 재료…` 의 대역. -/
def evalHaveCard (h : Syntax) (c : Syntax) (args : Array Syntax) : TacticM Unit := withMainContext do
  let lctx ← getLCtx
  let mut hyps : Array Expr := #[]
  let mut nums : Array Syntax := #[]
  for a in args do
    let isHyp ← (do
      if a.isIdent then
        match lctx.findFromUserName? a.getId with
        | some d => isProp d.type
        | none => pure false
      else pure false)
    if isHyp then
      hyps := hyps.push (lctx.findFromUserName? a.getId).get!.toExpr
    else nums := nums.push a
  let cExpr ← elabTerm c none
  let mut e := cExpr
  let mut ty ← inferType cExpr
  let mut numMVars : Array Expr := #[]
  let mut hi := 0
  let mut fuel := 16
  while fuel > 0 do
    fuel := fuel - 1
    match ← whnfR ty with
    | .forallE _ d b _ =>
      if (← isProp d) then
        if hi < hyps.size then
          let hE := hyps[hi]!
          unless ← withReducible (isDefEq d (← inferType hE)) do
            throwError "모양이 맞지 않습니다: 카드의 가정 칸은{indentExpr d}\n인데 넣은 가정은{indentExpr (← inferType hE)}"
          e := mkApp e hE
          ty := b.instantiate1 hE
          hi := hi + 1
        else
          break
      else
        let m ← mkFreshExprMVar d
        numMVars := numMVars.push m
        e := mkApp e m
        ty := b.instantiate1 m
    | _ => break
  unless hi == hyps.size do throwError "가정을 넣을 칸이 모자랍니다"
  let mut ni := 0
  for m in numMVars do
    unless ← m.mvarId!.isAssigned do
      unless ni < nums.size do throwError "수 칸이 비어 있습니다"
      let v ← elabTermEnsuringType nums[ni]! (← inferType m)
      m.mvarId!.assign v
      ni := ni + 1
  unless ni == nums.size do throwError "수 재료가 남습니다"
  let pf ← instantiateMVars e
  if pf.hasExprMVar then throwError "수 칸이 비어 있습니다"
  let pfType ← instantiateMVars (← inferType pf)
  unless ← isProp pfType do throwError "재료가 모자랍니다"
  let goal ← getMainGoal
  let g ← goal.assert h.getId pfType pf
  let (_, g) ← g.intro1P
  replaceMainGoal [g]

end Garden.Plan

syntax (name := Garden.Plan.haveCard) "have " ident " := " ident (ppSpace colGt term:max)* : tactic

@[tactic Garden.Plan.haveCard] def Garden.Plan.evalHaveCardLine : Tactic := fun stx =>
  Garden.Plan.evalHaveCard stx[1] stx[3] stx[4].getArgs

/-- "또는" 가정 가르기의 대역. 갈래마다 같은 이름 `h` 로 한쪽씩 남는다. -/
macro "cases_or " h:ident : tactic => `(tactic| rcases $h:ident with $h:ident | $h:ident)
