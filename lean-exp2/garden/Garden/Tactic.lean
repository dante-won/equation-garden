module

public import Garden.Game
public meta import Lean.Elab.Tactic

/-!
# Garden.Tactic

What the game's `apply c at h` does (the syntax is in `Garden.Game`), the
game's `contradiction`, the game's `obtain h`, the game's `have h := c x y`, what
`cases h` does to a hypothesis that says "this or that" or "this and that", and the
game's `constructor`.

World files import this module privately, the way they import `Garden.StageCmd`,
so that their model proofs compile; it is not among the files the app ships.
The server does not look the tactic up in the environment. It calls `evalApplyAt`
directly (`Garden.Server.stepTactic`).
-/

public section

namespace Garden

open Lean Elab Tactic Meta

/-! ## Sets read as statements

The set world (`Garden.World.Set`) writes `x ∈ A ∩ B`, `x ∈ A ∪ B`, `x ∈ Aᶜ`, `x ∈ A \ B`
and `A ⊆ B`. Each is, one definition away, a statement the logic tree already takes
apart: `x ∈ A ∧ x ∈ B`, `x ∈ A ∨ x ∈ B`, `¬x ∈ A`, `x ∈ A ∧ ¬x ∈ B`, `∀ x, x ∈ A → x ∈ B`.
The moves that read the shape of a goal or a hypothesis (`cases h`, `constructor`, `left`,
`right`, `intro`, `apply h` on `False`) read it through `setView?`, one step at a time,
and put the statement they read on screen in its place. -/

/-- Names for a statement: `Prime p` is "2 ≤ p, and every divisor of p is 1 or p". The moves
that read a shape read such a name as the statement it stands for, like a set statement. -/
meta def statementNames : List Name := [`MyNat.Prime]

/-- What a set statement says, one step unfolded, or `none` when `e` is not one. The
result is definitionally equal to `e` (the definitions are made so), and its pieces are
again written with `∈`. -/
meta def setView? (e : Expr) : MetaM (Option Expr) := do
  let e ← instantiateMVars e
  if let .const n _ := e.getAppFn then
    if statementNames.contains n then
      if let some v ← unfoldDefinition? e then return some v.headBeta
  if e.isAppOfArity ``Membership.mem 5 then
    let s := e.getArg! 3
    let x := e.getArg! 4
    let mem (t : Expr) : Expr := mkAppN e.getAppFn #[e.getArg! 0, e.getArg! 1, e.getArg! 2, t, x]
    if s.isAppOfArity ``Inter.inter 4 then
      return some (mkAnd (mem (s.getArg! 2)) (mem (s.getArg! 3)))
    if s.isAppOfArity ``Union.union 4 then
      return some (mkOr (mem (s.getArg! 2)) (mem (s.getArg! 3)))
    if s.isAppOfArity ``SDiff.sdiff 4 then
      return some (mkAnd (mem (s.getArg! 2)) (mkNot (mem (s.getArg! 3))))
    if s.isAppOfArity `Sets.compl 2 then
      return some (mkNot (mem (s.getArg! 1)))
    return none
  if e.isAppOfArity ``HasSubset.Subset 4 then
    let a := e.getArg! 2
    let b := e.getArg! 3
    let some elem := (← whnfR (← inferType a)).getAppArgs[0]? | return none
    let ty ← withLocalDeclD `x elem fun x => do
      mkForallFVars #[x] (← mkArrow (← mkAppM ``Membership.mem #[a, x]) (← mkAppM ``Membership.mem #[b, x]))
    return some ty
  return none

/-- `e` itself when it says "this and that", "this or that" and so on as written,
otherwise what it says as a set statement (`setView?`), otherwise `e`. -/
meta def readShape (e : Expr) : MetaM Expr := do
  let e ← instantiateMVars e
  return (← setView? e).getD e

/-- Writes the goal as `setView?` reads it, when it is a set statement. -/
meta def viewTarget : TacticM Unit := withMainContext do
  let goal ← getMainGoal
  if let some v ← setView? (← goal.getType) then
    replaceMainGoal [← goal.replaceTargetDefEq v]

/-- Writes the hypothesis `d` as `setView?` reads it, when it is a set statement. -/
meta def viewHyp (d : LocalDecl) : TacticM Unit := withMainContext do
  if let some v ← setView? d.type then
    replaceMainGoal [← (← getMainGoal).replaceLocalDeclDefEq d.fvarId v]

/-! ## The two arrows of `↔`

A card or a hypothesis that says `P ↔ Q` is two arrows, and `apply` takes one of them:
`apply c.mp` uses `P → Q` and `apply c.mpr` uses `Q → P`. The app writes them with the
direction button of `rw` (→ is `.mp`, ← is `.mpr`).

Lean reads `h.mp` of a hypothesis `h : P ↔ Q` by itself, but not `c.mp` of a card
`c : ∀ a b, … ↔ …`: the card is a function of its numbers, and a function has no `.mp`.
So the game reads both itself, the numbers left open for the goal or the hypothesis to
decide, like every other card put into `apply`. -/

/-- `c.mp` or `c.mpr` where `c` is a hypothesis on screen or a card whose statement, after
its numbers (`∀ a b,`), is `… ↔ …`: `c` and whether it is `.mp`. `none` for anything else. -/
meta def iffSide? (c : Syntax) : MetaM (Option (Syntax × Bool)) := do
  unless c.isIdent do return none
  let .str base side := c.getId | return none
  unless side == "mp" || side == "mpr" do return none
  if base.isAnonymous then return none
  let type? ← do
    if let some d := (← getLCtx).findFromUserName? base then pure (some d.type)
    else match (← resolveGlobalName base).find? (·.2.isEmpty) with
      | some (n, _) => pure (some (← getConstInfo n).type)
      | none => pure none
  let some type := type? | return none
  let isIff ← forallTelescope (← instantiateMVars type) fun _ body => pure (body.isAppOfArity ``Iff 2)
  unless isIff do return none
  return some (mkIdentFrom c base, side == "mp")

/-- The arrow `Iff.mp (c ?a ?b …)` (or `Iff.mpr`) of a `↔` card or hypothesis `c`, and the
holes put in for what `c` takes (numbers, and hypotheses if it has any). -/
meta def elabIffSide (base : Syntax) (forward : Bool) : TacticM (Expr × Array Expr) := do
  let e ← elabTerm base none (mayPostpone := true)
  let type ← instantiateMVars (← inferType e)
  let (holes, _, body) ← forallMetaTelescope type
  unless body.isAppOfArity ``Iff 2 do throwError "↔ 가 아닙니다: {base}"
  let side := if forward then ``Iff.mp else ``Iff.mpr
  return (mkApp3 (mkConst side) (body.getArg! 0) (body.getArg! 1) (mkAppN e holes), holes)

/-- `apply c.mp` or `apply c.mpr` on the goal, where `c` says `… ↔ …` (`iffSide?`). The
numbers of `c` are decided by the goal; a hypothesis `c` takes and the goal does not decide
becomes a goal of its own. A number left open stays a goal too, and the server then refuses
the move (`stepTactic`). Returns `false`, and does nothing, for anything else. -/
meta def evalApplyIff? (c : Syntax) : TacticM Bool := withMainContext do
  let some (base, forward) ← iffSide? c | return false
  let (pf, holes) ← elabIffSide base forward
  Term.synthesizeSyntheticMVarsNoPostponing
  let goal ← getMainGoal
  let gs ← withReducible (goal.apply pf)
  let mut rest : Array MVarId := #[]
  for h in holes do
    let h ← instantiateMVars h
    if let .mvar m := h then
      unless (← m.isAssigned) || gs.contains m || rest.contains m do rest := rest.push m
  replaceMainGoal (gs ++ rest.toList)
  return true

/-- Feeds the hypothesis `h` to the arrow `c` and replaces `h` by the conclusion.

The number arguments of a card are filled in from the shape of `h`. The premise of
`c` and `h` must be the same as written (reducible transparency), like every other
move of the game. `a ≠ b` is read as `a = b → False`. -/
meta def evalApplyAt (c : Syntax) (h : Syntax) : TacticM Unit := withMainContext do
  let hFVar ← getFVarId h
  let hType ← instantiateMVars (← hFVar.getType)
  -- A card about any kind of number (`{α} [Grp α]`) cannot say which kind until `h` is
  -- put in, so the instances are left open here and looked for after `go`.
  -- `c.mp` and `c.mpr` of a `↔` card or hypothesis: the arrow of that side (`iffSide?`).
  let cExpr ← match ← iffSide? c with
    | some (base, forward) => pure (← elabIffSide base forward).1
    | none => elabTerm c none (mayPostpone := true)
  let cType ← inferType cExpr
  let rec go (e ty : Expr) (fuel : Nat) : TacticM Expr := do
    match fuel with
    | 0 => throwError "화살표가 아닙니다: {c}"
    | fuel + 1 =>
      match ← whnf ty with
      | .forallE _ d b _ =>
        if (← isProp d) then
          if (← withReducible (isDefEq d hType)) then
            return mkApp e (mkFVar hFVar)
          else
            throwError "모양이 맞지 않습니다: {c} 의 입구는{indentExpr d}\n인데 {h} 는{indentExpr hType}"
        else
          let m ← mkFreshExprMVar d
          go (mkApp e m) (b.instantiate1 m) fuel
      | _ => throwError "화살표가 아닙니다: {c} 에는 가정을 넣을 입구가 없습니다"
  let pf ← go cExpr cType 16
  Term.synthesizeSyntheticMVarsNoPostponing
  let pf ← instantiateMVars pf
  let pfType ← instantiateMVars (← inferType pf)
  if pf.hasExprMVar then
    throwError "{c} 의 수를 {h} 의 모양만으로는 정할 수 없습니다"
  let goal ← getMainGoal
  let r ← goal.replace hFVar pf pfType
  replaceMainGoal [r.mvarId]

elab_rules : tactic
  | `(tactic| apply $c:term at $h:ident) => evalApplyAt c h

/-- `apply h` on the goal `False`, where `h : ¬P` is a hypothesis on screen: the goal
becomes `P`. `¬P` is the arrow `P → False`, but not as written, and the game's `apply`
only sees what is written. A hypothesis that ends in such a statement behind arrows
(`h : Q → ¬P`) works the same way: the goals are `Q` and `P`, as `apply` gives them for
`Q → P → False`. Returns `false`, and does nothing, for anything else. -/
meta def evalApplyNot? (c : Syntax) : TacticM Bool := withMainContext do
  if !c.isIdent then return false
  let some d := (← getLCtx).findFromUserName? c.getId | return false
  let goal ← getMainGoal
  unless (← instantiateMVars (← goal.getType)).isConstOf ``False do return false
  -- The premises in front of the `¬`, as written: arrows only, no `∀`.
  let rec premises (ty : Expr) (acc : Array Expr) (fuel : Nat) : MetaM (Option (Array Expr × Expr)) := do
    let ty := ty.consumeMData
    match fuel with
    | 0 => return none
    | fuel + 1 =>
      if ty.isAppOfArity ``Not 1 then return some (acc, ty.appArg!)
      match ty with
      | .forallE _ q b _ =>
        if b.hasLooseBVars || !(← isProp q) then return none
        premises b (acc.push q) fuel
      | _ => return none
  let type ← readShape d.type
  let some (qs, p) ← premises type #[] 8 | return false
  viewHyp d
  let goal ← getMainGoal
  let tag ← goal.getTag
  let mut pf := d.toExpr
  let mut goals : Array MVarId := #[]
  for q in qs.push p do
    let m ← mkFreshExprSyntheticOpaqueMVar q tag
    pf := mkApp pf m
    goals := goals.push m.mvarId!
  goal.assign pf
  replaceMainGoal goals.toList
  return true

/-- The game's `contradiction`: ends the goal when one of the hypotheses is `False`
as written. Lean's own `contradiction` also sees through `succ a = 0` and the like;
in the game the player first turns such a hypothesis into `False` with a rule card
(`apply succ_ne_zero at h`), and that move is the point of the stage.

There is no `elab_rules` for it: Lean would fall back on its own `contradiction`
whenever this one fails. The server calls this function directly
(`Garden.Server.stepTactic`); the model proofs in the world files compile with
Lean's version, and `export-content` replays them with this one. -/
meta def evalContradiction : TacticM Unit := withMainContext do
  let goal ← getMainGoal
  for d in ← getLCtx do
    if d.isImplementationDetail then continue
    if (← instantiateMVars d.type).isConstOf ``False then
      goal.assign (← mkFalseElim (← goal.getType) d.toExpr)
      replaceMainGoal []
      return
  throwError "가정 가운데 False(거짓)가 없습니다. 말이 안 되는 가정을 먼저 규칙 카드에 넣어 False 로 바꾸세요"

/-- The names the game gives to a number taken out of a hypothesis, in order. The
first one not on screen is used, and its equation is called `h` plus that name:
`c` and `hc`, then `d` and `hd`. -/
meta def obtainNames : List String :=
  List.cons "c" <| List.cons "d" <| List.cons "e" <| List.cons "f" <| List.cons "g" <|
  List.cons "p" <| List.cons "q" <| List.cons "r" <| List.cons "s" <| List.cons "t" List.nil

/-- The game's `obtain h`: `h` says "there is a number such that …" (`a ≤ b` is
"there is a `c` with `a + c = b`"). The move takes that number out: `h` is replaced
by a new number `c` and the hypothesis `hc : a + c = b`. Like `induction` and
`cases`, the game picks the names. -/
meta def evalObtain (h : Syntax) : TacticM Unit := withMainContext do
  let lctx ← getLCtx
  let some d := lctx.findFromUserName? h.getId
    | throwErrorAt h "`{h.getId}` 이라는 가정은 없습니다"
  let type ← withReducibleAndInstances (whnf (← instantiateMVars d.type))
  unless type.isAppOfArity ``Exists 2 do
    throwErrorAt h "가정 {h.getId} 에는 꺼낼 수가 없습니다. obtain 은 a ≤ b 처럼 \"어떤 수를 더하면\"이라는 가정에 씁니다"
  -- On a board with a function (`f : R → R`) the letters `f` and `g` stay names of functions.
  let mut hasFn := false
  for l in lctx do
    if !l.isImplementationDetail && l.type.isArrow && !(← isProp l.type) then hasFn := true
  let taken (n : Name) : Bool := (lctx.findFromUserName? n).isSome
    || (hasFn && (n == `f || n == `g))
  let some x := obtainNames.find? fun x => !taken (Name.mkSimple x) && !taken (Name.mkSimple ("h" ++ x))
    | throwError "새 수에 붙일 이름이 남지 않았습니다"
  let xId := mkIdent (Name.mkSimple x)
  let hxId := mkIdent (Name.mkSimple ("h" ++ x))
  let hId := mkIdent h.getId
  evalTactic (← `(tactic| rcases $hId:ident with ⟨$xId:ident, $hxId:ident⟩))

@[tactic Garden.obtain] meta def evalObtainLine : Tactic := fun stx => evalObtain stx[1]

/-- The one name of `obtain h` as Lean's own parser reads it: no pattern, type or value. -/
meta partial def obtainBareName? (stx : Syntax) : Option Syntax :=
  let rec only (s : Syntax) : Option Syntax :=
    if s.isIdent then some s
    else match s with
      | .node _ _ #[a] => only a
      | _ => none
  if stx[2].isNone && stx[3].isNone then only stx[1] else none

/- In a world file Lean's own `obtain` is in scope too and may be the one that reads
the line. A bare name means nothing to it, so that form is the game's. -/
@[tactic Lean.Parser.Tactic.obtain] meta def evalObtainLean : Tactic := fun stx =>
  match obtainBareName? stx with
  | some h => evalObtain h
  | none => throwUnsupportedSyntax

/-! ## `set c := e`

Gives a longer expression on the board a name of one letter, so that the lines after it are
about `c` and not about `(m + n) * (m + n)`. The move adds the letter and the equation
`hc : e = c` and nothing else: the board changes when the player rewrites with `hc`. -/

/-- The names for a set that gets a name: capital letters, as the sets of the board are written. -/
meta def setNamesForSets : List String :=
  List.cons "D" <| List.cons "E" <| List.cons "F" <| List.cons "G" <| List.cons "H" <| List.cons "K" List.nil

/-- The first name free for an expression of type `type`, together with the name of its
equation (`c` and `hc`), or `none` when every name is taken. -/
meta def setNameFor (lctx : LocalContext) (type : Expr) : Option (String × String) :=
  let taken (n : String) : Bool := (lctx.findFromUserName? (Name.mkSimple n)).isSome
  let names := if type.getAppFn.isConstOf `Sets.Set then setNamesForSets else obtainNames
  (names.find? fun x => !taken x && !taken ("h" ++ x)).map fun x => (x, "h" ++ x)

private meta def numeralExpr (e : Expr) : Bool :=
  e.isAppOfArity ``OfNat.ofNat 3 || e.isRawNatLit

/-- Whether `e` is something `set` may name: an operation applied to something (not one
letter, not a numeral) whose value is a number, an element or a set, not a statement. -/
meta def nameable (e : Expr) : MetaM Bool := do
  unless e.isApp do return false
  if numeralExpr e || e.hasLooseBVars then return false
  let t ← whnfR (← inferType e)
  if t.isSort || t.isForall then return false
  return !(← isProp t)

/-- The pieces of `e` as the board shows them, each as often as it stands there: `e` itself
and, below an operation, what is written in its explicit places. The two sides of an arrow
are pieces; what stands under `∀` or `∃` is not looked at. `inside` says that `e` stands
within a piece `skip` answered `true` for, and is passed to `visit`. -/
meta partial def forBoardParts [Monad m] [MonadLiftT MetaM m] (e : Expr)
    (visit : Expr → Bool → m Bool) (inside : Bool := false) : m Unit := do
  let e := e.consumeMData
  match e with
  | .forallE _ d b _ =>
    unless b.hasLooseBVars do
      forBoardParts d visit inside
      forBoardParts b visit inside
  | .app .. =>
    if numeralExpr e then return
    let inside' ← visit e inside
    let f := e.getAppFn
    let args := e.getAppArgs
    let info ← (getFunInfoNArgs f args.size : MetaM FunInfo)
    for i in [0:args.size] do
      if (info.paramInfo[i]?.map (·.isExplicit)).getD true then
        forBoardParts args[i]! visit (inside || inside')
  | _ => return

/-- The statements on the board: the hypotheses, in order, and the goal. -/
meta def boardStatements (goal : MVarId) : MetaM (Array Expr) := goal.withContext do
  let mut out : Array Expr := #[]
  for d in ← getLCtx do
    if d.isImplementationDetail then continue
    let t ← instantiateMVars d.type
    if ← isProp t then out := out.push t
  return out.push (← instantiateMVars (← goal.getType))

/-- Whether a hypothesis already says `e = c` for a letter `c`: `e` has a name. -/
meta def namedAlready (goal : MVarId) (e : Expr) : MetaM Bool := goal.withContext do
  for d in ← getLCtx do
    if d.isImplementationDetail then continue
    let t ← instantiateMVars d.type
    if t.isAppOfArity ``Eq 3 && t.appArg!.isFVar && t.appFn!.appArg! == e then return true
  return false

/-- One expression `set` can name. -/
structure SetChoice where
  expr : Expr
  /-- How often it stands on the board. -/
  count : Nat
  /-- It stands there more than once, and at least once not inside a longer one that does. -/
  top : Bool

/-- Everything on the board that `set` can name. First the expressions that stand there
more than once, the longer ones first, each only if it also stands somewhere outside a
longer one of them (with `m + n + m` on both sides, `m + n` is not among the first).
Then the rest, again the longer ones first. -/
meta def setChoices (goal : MVarId) : MetaM (Array SetChoice) := goal.withContext do
  let statements ← boardStatements goal
  let mut seen : Array (Expr × Nat) := #[]
  for s in statements do
    let ((), found) ← (forBoardParts s (m := StateT (Array Expr) MetaM) fun e _ => do
      if ← (nameable e : MetaM Bool) then modify (·.push e)
      return false).run #[]
    for e in found do
      match seen.findIdx? (·.1 == e) with
      | some i => seen := seen.modify i fun (x, n) => (x, n + 1)
      | none => seen := seen.push (e, 1)
  let repeated (e : Expr) : Bool := seen.any fun (x, n) => x == e && n ≥ 2
  let mut outer : Array Expr := #[]
  for s in statements do
    let ((), found) ← (forBoardParts s (m := StateT (Array Expr) MetaM) fun e inside => do
      if repeated e then
        unless inside do modify (·.push e)
        return true
      return false).run #[]
    outer := outer ++ found
  let mut choices : Array SetChoice := #[]
  for (e, n) in seen do
    if ← namedAlready goal e then continue
    choices := choices.push { expr := e, count := n, top := outer.contains e }
  let size (c : SetChoice) : Nat := c.expr.sizeWithoutSharing
  let sorted (cs : Array SetChoice) : Array SetChoice := cs.insertionSort fun a b => size a > size b
  return sorted (choices.filter (·.top)) ++ sorted (choices.filter (!·.top))

/-- The game's `set c := e`: `e` is an expression that stands on the board, in the goal or
in a hypothesis. Adds the letter `c` and the hypothesis `hc : e = c`. Nothing else changes. -/
meta def evalSet (x t : Syntax) : TacticM Unit := withMainContext do
  let goal ← getMainGoal
  let lctx ← getLCtx
  let name := x.getId
  let hName := Name.mkSimple ("h" ++ name.toString)
  unless name.isAtomic do
    throwErrorAt x "`{name}` 은(는) 이름으로 쓸 수 없습니다. 글자 하나로 지어 주세요"
  for n in [name, hName] do
    if (lctx.findFromUserName? n).isSome then
      throwErrorAt x "`{n}` 은(는) 이미 화면에 있는 이름입니다. 다른 이름을 붙이세요"
  let e ← elabTerm t none (mayPostpone := true)
  let mut parts : Array Expr := #[]
  for s in ← boardStatements goal do
    let ((), found) ← (forBoardParts s (m := StateT (Array Expr) MetaM) fun p _ => do
      if ← (nameable p : MetaM Bool) then modify (·.push p)
      return false).run #[]
    parts := parts ++ found
  let mut found? : Option Expr := none
  for p in parts do
    if ← withReducible (isDefEq e p) then
      found? := some p
      break
  let some p := found?
    | throwErrorAt t "칠판에 그런 식이 없습니다. set 은 목표나 가정에 보이는 식 덩어리에 이름을 붙입니다 (글자 하나나 숫자 하나는 뺍니다)"
  Term.synthesizeSyntheticMVarsNoPostponing
  let p ← instantiateMVars p
  if ← namedAlready goal p then
    throwErrorAt t "이 식에는 이미 이름이 있습니다"
  let type ← inferType p
  let newType ← withLocalDeclD name type fun d => do
    mkForallFVars #[d] (← mkArrow (← mkEq p d) (← goal.getType))
  let m ← mkFreshExprSyntheticOpaqueMVar newType (← goal.getTag)
  goal.assign (mkApp2 m p (← mkEqRefl p))
  let (_, g) ← m.mvarId!.introN 2 [name, hName]
  replaceMainGoal [g]

@[tactic Garden.set] meta def evalSetLine : Tactic := fun stx => evalSet stx[1] stx[3]

/-! ## `have h := c x y …`

The game's `have` does not take a statement. It takes a card (or a hypothesis that is an
arrow) and what goes into it, and puts what comes out on the board as a new hypothesis:
`have h3 := le_trans h1 h2`. The line is one Lean reads as its own `have`, but desktop Lean
would reject most of them: the numbers of a card are explicit arguments, and here they are
filled in from the shapes of the hypotheses. -/

/-- The pieces of `have h := c x y …`: the new name, the card and what is put into it.
`none` for every other form of `have` (a type, a pattern, a term that is not a name
followed by arguments). -/
meta def haveParts? (stx : Syntax) : Option (Syntax × Syntax × Array Syntax) :=
  match stx with
  | `(tactic| have $h:ident := $c:ident $args*) => some (h, c, args.map (·.raw))
  | `(tactic| have $h:ident := $c:ident) => some (h, c, #[])
  | _ => none

/-- Whether `a`, one of the things put into a card, names a hypothesis on screen. -/
meta def hypArg? (lctx : LocalContext) (a : Syntax) : MetaM (Option LocalDecl) := do
  if !a.isIdent then return none
  match lctx.findFromUserName? a.getId with
  | some d => return if (← isProp d.type) then some d else none
  | none => return none

/-- Puts `args` into the card (or arrow hypothesis) `c` and adds what comes out as the new
hypothesis `h`. What was put in stays on the board.

* The hypotheses among `args` go into the hypothesis slots of `c`, in order. Each must be
  the same as written as the slot it goes into (reducible transparency).
* A number of `c` that the hypotheses decide is filled in from their shapes:
  `have h3 := le_trans h1 h2` gives no number at all.
* The numbers the hypotheses leave open are given by the rest of `args`, in order:
  `have h := le_total a b`, `have h2 := add_le_add_right h1 c`.
* A number left open, or something put in that has no slot, is an error. Hypothesis slots
  may be left over: what comes out is then an arrow. -/
meta def evalHaveCard (h c : Syntax) (args : Array Syntax) : TacticM Unit := withMainContext do
  let lctx ← getLCtx
  if (lctx.findFromUserName? h.getId).isSome then
    throwErrorAt h "`{h.getId}` 은(는) 이미 화면에 있는 이름입니다. 새 가정에는 다른 이름을 붙이세요"
  let mut hyps : Array Expr := #[]
  let mut nums : Array Syntax := #[]
  for a in args do
    match ← hypArg? lctx a with
    | some d => hyps := hyps.push d.toExpr
    | none => nums := nums.push a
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
          let hT ← instantiateMVars (← inferType hE)
          unless ← withReducible (isDefEq d hT) do
            throwError "모양이 맞지 않습니다: {c} 의 {hi + 1}번째 가정 칸은{indentExpr (← instantiateMVars d)}\n인데 넣은 가정은{indentExpr hT}"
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
  unless hi == hyps.size do
    throwError "{c} 에는 가정을 넣을 칸이 {hi}개뿐입니다"
  let mut ni := 0
  for m in numMVars do
    unless ← m.mvarId!.isAssigned do
      unless ni < nums.size do
        throwError "{c} 의 수 칸이 비어 있습니다. 넣은 가정만으로는 정해지지 않는 수를 적어 주세요"
      let v ← elabTermEnsuringType nums[ni]! (← inferType m)
      m.mvarId!.assign v
      ni := ni + 1
  unless ni == nums.size do
    throwError "{c} 에 넣을 곳이 없는 수가 남았습니다"
  Term.synthesizeSyntheticMVarsNoPostponing
  let pf ← instantiateMVars e
  if pf.hasExprMVar then
    throwError "{c} 의 수 칸이 비어 있습니다. 넣은 가정만으로는 정해지지 않는 수를 적어 주세요"
  let pfType ← instantiateMVars (← inferType pf)
  unless ← isProp pfType do
    throwError "{c} 에서는 새 사실이 나오지 않습니다"
  let goal ← getMainGoal
  let g ← goal.assert h.getId pfType pf
  let (_, g) ← g.intro1P
  replaceMainGoal [g]

/-- Only for the world files, where the model proofs have to compile: the server calls
`evalHaveCard` itself. -/
syntax (name := gardenHave) "garden_have " ident ppSpace ident (ppSpace colGt term:max)* : tactic

@[tactic Garden.gardenHave] meta def evalGardenHave : Tactic := fun stx =>
  evalHaveCard stx[1] stx[2] stx[3].getArgs

/- In a world file Lean reads `have h3 := le_trans h1 h2` as its own `have`, which would
log an error about the missing numbers. This rule is newer than Lean's, so the game's
reading is tried first; a line it cannot run falls through to Lean's. -/
macro_rules
  | `(tactic| have $h:ident := $c:ident $args*) => `(tactic| garden_have $h $c $args*)
  | `(tactic| have $h:ident := $c:ident) => `(tactic| garden_have $h $c)

/-! ## `cases h` on "this or that" -/

/-- When `h` is a hypothesis that says "this or that" as written, splits the goal in two:
one where the left side holds and one where the right side holds. In both the side that
holds is called `h` again. Returns `false`, and does nothing, for anything else (a number
is split by the `cases` of `Garden.Game`). -/
meta def evalCasesOr? (h : Syntax) : TacticM Bool := withMainContext do
  if !h.isIdent then return false
  let some d := (← getLCtx).findFromUserName? h.getId | return false
  let type ← readShape d.type
  unless type.isAppOfArity ``Or 2 do return false
  viewHyp d
  let goal ← getMainGoal
  let some d := (← goal.getDecl).lctx.findFromUserName? h.getId | return false
  let names : AltVarNames := { varNames := [h.getId] }
  let subgoals ← goal.cases d.fvarId #[names, names]
  replaceMainGoal (subgoals.toList.map (·.mvarId))
  return true

/-! ## `cases h` on "this and that" -/

/-- The name the game gives to the second half of a hypothesis that is taken apart: `h`
with the number after the largest one on screen (`h` counts as 1). With `h` alone it is
`h2`; with `h1`, `h2`, `h3` it is `h4`; with none it is `h`. The same rule the app follows
for `have`. -/
meta def nextHypName (lctx : LocalContext) : Name := Id.run do
  let mut top := 0
  for d in lctx do
    if d.isImplementationDetail then continue
    match d.userName with
    | .str .anonymous s =>
      if s == "h" then top := max top 1
      else if s.startsWith "h" then
        match (s.drop 1).toNat? with
        | some n => top := max top n
        | none => pure ()
    | _ => pure ()
  return Name.mkSimple (if top == 0 then "h" else s!"h{top + 1}")

/-- The game's bare `intro`: the hypothesis taken in is called `h`, and when that name is
on screen already, `nextHypName` (`h2`, `h3`, …), so that no two lines share a name. -/
meta def evalIntroBare : TacticM Unit := do
  viewTarget
  withMainContext do
    let lctx ← getLCtx
    -- An element taken in (`A ⊆ B` is "every x in A is in B") keeps the name it is bound to,
    -- or the next free one of `x`, `y`, `z`, `x2`, ….
    if let .forallE n d _ _ ← whnf (← instantiateMVars (← getMainTarget)) then
      unless ← isProp d do
        let taken (m : Name) := (lctx.findFromUserName? m).isSome
        let base := if n.isAnonymous then `x else n.eraseMacroScopes
        let cands := [base, `x, `y, `z] ++ (List.range 8).map fun i => Name.mkSimple s!"{base}{i + 2}"
        let name := mkIdent ((cands.find? (!taken ·)).getD base)
        evalTactic (← `(tactic| intro $name:ident))
        return
    let name := mkIdent (if (lctx.findFromUserName? `h).isSome then nextHypName lctx else `h)
    evalTactic (← `(tactic| intro $name:ident))

syntax (name := gardenIntro) "garden_intro" : tactic

@[tactic Garden.gardenIntro] meta def evalGardenIntro : Tactic := fun _ => evalIntroBare

/- Newer than the rule in `Garden.Game`, so in a world file a bare `intro` goes through here. -/
macro_rules
  | `(tactic| intro) => `(tactic| garden_intro)

/-- When `h` is a hypothesis that says "this and that" as written, replaces it by its two
halves: the left one keeps the name, the right one gets `nextHypName`. A hypothesis that
says "this exactly when that" comes apart the same way, into its two arrows. The goal is
not split. Returns `false`, and does nothing, for anything else. -/
meta def evalCasesAnd? (h : Syntax) : TacticM Bool := withMainContext do
  if !h.isIdent then return false
  let lctx ← getLCtx
  let some d := lctx.findFromUserName? h.getId | return false
  let type ← readShape d.type
  unless type.isAppOfArity ``And 2 || type.isAppOfArity ``Iff 2 do return false
  viewHyp d
  let goal ← getMainGoal
  let some d := (← goal.getDecl).lctx.findFromUserName? h.getId | return false
  let names : AltVarNames := { varNames := [h.getId, nextHypName lctx] }
  let subgoals ← goal.cases d.fvarId #[names]
  replaceMainGoal (subgoals.toList.map (·.mvarId))
  return true

/-- The game's `constructor`: splits a goal that says "this and that" as written into its
two halves, and one that says "this exactly when that" into its two arrows. Lean's own
`constructor` also picks the constructor of any other definition. -/
meta def evalConstructor : TacticM Unit := withMainContext do
  viewTarget
  let goal ← getMainGoal
  let type ← instantiateMVars (← goal.getType)
  let c ← if type.isAppOfArity ``And 2 then pure ``And.intro
    else if type.isAppOfArity ``Iff 2 then pure ``Iff.intro
    else throwError "지금 목표는 \"그리고\"가 아니라서 둘로 나눌 수 없습니다"
  let subgoals ← goal.apply (← mkConstWithFreshMVarLevels c)
  replaceMainGoal subgoals

/-- The game's `left` and `right`: choose a side of "this or that", also when the goal
says it as a set statement (`x ∈ A ∪ B`). -/
meta def evalSide (left : Bool) : TacticM Unit := do
  viewTarget
  if left then evalTactic (← `(tactic| apply Or.inl)) else evalTactic (← `(tactic| apply Or.inr))

syntax (name := gardenLeft) "garden_left" : tactic
syntax (name := gardenRight) "garden_right" : tactic
@[tactic Garden.gardenLeft] meta def evalGardenLeft : Tactic := fun _ => evalSide true
@[tactic Garden.gardenRight] meta def evalGardenRight : Tactic := fun _ => evalSide false

macro_rules
  | `(tactic| left) => `(tactic| garden_left)
macro_rules
  | `(tactic| right) => `(tactic| garden_right)

/-- After `induction` or `cases` brought in a new `k`, `ih` or `d`, an older line of the
same name is still on the board, but nothing can say its name any more: Lean shows it as
`k✝`, and the app cannot send that. Give every such line a name of its own (`k2` and
`ih2`, then `k3` and `ih3`), so that the player can pick it.

The new lines keep the plain names. Proofs written before this rule never mention the
older lines (they could not), so they run as before. In the branch for `0` nothing is
hidden and nothing is renamed. -/
meta def renameHidden (goal : MVarId) (bases : List Name) : MetaM MVarId := do
  let mut goal := goal
  -- Lines to rename, oldest first: a line is hidden when a later line has the same name.
  let lctx := (← goal.getDecl).lctx
  let visible := lctx.foldl (init := #[]) fun acc d => if d.isImplementationDetail then acc else acc.push d
  let mut hidden : Array (FVarId × Name) := #[]
  for i in [0:visible.size] do
    let d := visible[i]!
    let base := d.userName.eraseMacroScopes
    unless bases.contains base do continue
    let later := (visible.extract (i + 1) visible.size).any fun e => e.userName.eraseMacroScopes == base
    if later || d.userName.hasMacroScopes then hidden := hidden.push (d.fvarId, base)
  if hidden.isEmpty then return goal
  -- One number for all of them, so that `k2` and `ih2` belong together.
  let taken (n : Name) : Bool := visible.any fun d => d.userName == n
  let mut n := 2
  while bases.any (fun b => taken (Name.mkSimple s!"{b}{n}")) do n := n + 1
  let mut used : List Name := []
  for (fvar, base) in hidden do
    let mut m := n
    while used.contains (Name.mkSimple s!"{base}{m}") || taken (Name.mkSimple s!"{base}{m}") do m := m + 1
    let name := Name.mkSimple s!"{base}{m}"
    used := name :: used
    goal ← goal.rename fvar name
  return goal

/-- Runs `tac` on the main goal and names the lines it hid in the goals it left. -/
meta def withHiddenRenamed (bases : List Name) (tac : TacticM Unit) : TacticM Unit := do
  let before ← getGoals
  tac
  let after ← getGoals
  setGoals (← after.mapM fun g => if before.contains g then pure g else renameHidden g bases)

syntax (name := gardenInduction) "garden_induction " ident : tactic

/-- The game's `induction n` (see `Garden.Game`), with the older `k` and `ih` renamed. -/
@[tactic Garden.gardenInduction] meta def evalGardenInduction : Tactic := fun stx => do
  let x : Ident := ⟨stx[1]⟩
  let k := mkIdent `k
  let ih := mkIdent `ih
  withHiddenRenamed [`k, `ih] do
    evalTactic (← `(tactic| induction $x:ident with | zero => ?_ | succ $k $ih => ?_))

/- Newer than the rule in `Garden.Game`, so `induction n` goes through here. -/
macro_rules
  | `(tactic| induction $x:ident) => `(tactic| garden_induction $x)

syntax (name := gardenCases) "garden_cases " ident : tactic

/-- Only for the world files: `cases x`, the game's way, for a hypothesis or a number. -/
@[tactic Garden.gardenCases] meta def evalGardenCases : Tactic := fun stx => do
  let x := stx[1]
  unless ← evalCasesOr? x <||> evalCasesAnd? x do
    let x : Ident := ⟨x⟩
    let d := mkIdent `d
    withHiddenRenamed [`d] do
      evalTactic (← `(tactic| cases $x:ident with | zero => ?_ | succ $d => ?_))

/- Newer than the rule in `Garden.Game`, so in a world file `cases h` goes through here. -/
macro_rules
  | `(tactic| cases $x:ident) => `(tactic| garden_cases $x)

end Garden
