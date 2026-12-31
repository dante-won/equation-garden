import Lean
import Garden.Server.Types
import Garden.Tactic

/-!
# Garden.Server.Tree

Goals as JSON. Next to the pretty-printed string, every target and every
hypothesis that is a statement comes as a tree. A node is

* `{"op":"+","args":[…]}` an operator or a function with its explicit arguments,
* `{"var":"n"}` a variable, or
* `{"lit":"0"}` a numeral,

and always carries `path` (argument numbers from the root, the root is `[]`)
and `str` (that subterm, pretty-printed on its own). The app lets the player
tap a subterm and uses the node's `str` as a tactic argument.
-/

open Lean Meta

namespace Garden.Server

/-- An expression as the player reads it. -/
def ppShown (e : Expr) : MetaM String :=
  return showExists ((← ppExpr e).pretty 10000)

/-- The symbol the player sees for a constant at the head of a subterm. -/
def opName (c : Name) : String :=
  match c with
  | ``Eq => "=" | ``Ne => "≠" | ``HEq => "≍"
  | ``HAdd.hAdd => "+" | ``HSub.hSub => "-" | ``HMul.hMul => "*" | ``HPow.hPow => "^"
  | ``LE.le => "≤" | ``LT.lt => "<" | ``GE.ge => "≥" | ``GT.gt => ">"
  | ``And => "∧" | ``Or => "∨" | ``Not => "¬" | ``Iff => "↔" | ``Exists => "∃"
  | ``Inv.inv => "⁻¹"
  -- the sets of the logic tree
  | ``Membership.mem => "∈" | ``Inter.inter => "∩" | ``Union.union => "∪" | ``SDiff.sdiff => "\\"
  | ``HasSubset.Subset => "⊆" | `Sets.compl => "ᶜ"
  -- the events of the probability tree
  | `Rng.ecompl => "ᶜ" | ``EmptyCollection.emptyCollection => "∅"
  -- `-a`. The app tells it from `a - b` by the number of arguments.
  | ``Neg.neg => "-"
  | .str _ s => s
  | _ => toString c

private def numeral? (e : Expr) : Option Nat :=
  if e.isAppOfArity ``OfNat.ofNat 3 then e.appFn!.appArg!.rawNatLit? else e.rawNatLit?

/-- Runs `k` on what is under the leading `∀ x y …` of `e`, with the bound variables as
local ones. An arrow (`p → q`) is not a `∀` here and stops the descent. -/
private partial def underForalls (e : Expr) (k : Expr → MetaM Json) : MetaM Json :=
  match e.consumeMData with
  | .forallE n d b bi =>
    if b.hasLooseBVars then withLocalDecl n bi d fun x => underForalls (b.instantiate1 x) k else k e
  | e => k e

partial def exprTree (e : Expr) (path : Array Nat := #[]) : MetaM Json := do
  let e := e.consumeMData
  let str := (← ppShown e)
  let mk (extra : List (String × Json)) : Json :=
    Json.mkObj ([("path", toJson path), ("str", Json.str str)] ++ extra)
  let opNode (op : String) (args : Array Expr) : MetaM Json := do
    let mut js : Array Json := #[]
    for a in args do
      js := js.push (← exprTree a (path.push js.size))
    return mk [("op", Json.str op), ("args", Json.arr js)]
  if let some n := numeral? e then
    return mk [("lit", Json.str (toString n))]
  match e with
  | .fvar id => return mk [("var", Json.str (toString (← id.getUserName)))]
  | .forallE _ d b _ =>
    if !b.hasLooseBVars then
      opNode "→" #[d, b]
    else
      -- `∀ x y, p` is one node whose only argument is `p`. Lean prints the binders as one
      -- group (`∀ (x y : G), p`), so the inner `∀ y, p` is not a part of the string.
      let body ← underForalls e fun p => exprTree p (path.push 0)
      return mk [("op", Json.str "∀"), ("args", Json.arr #[body])]
  | _ =>
    let f := e.getAppFn
    let args := e.getAppArgs
    match f with
    | .const c _ =>
      if c == ``Exists && args.size == 2 then
        if let .lam n d b bi := args[1]! then
          -- The body may speak of a letter of the board with the binder's own name
          -- (`∃ e, … y < e * k` where the second `e` is the board's). Lean prints the binder as `e_1` then.
          -- Name it the same way here, or the parts would show the board's letter as `e✝`.
          let used ← (collectFVars {} b).fvarIds.mapM (·.getUserName)
          let mut name := n
          let mut i := 1
          while used.contains name do
            name := n.appendIndexAfter i
            i := i + 1
          return ← withLocalDecl name bi d fun x => do
            let body ← exprTree (b.instantiate1 x) (path.push 0)
            return mk [("op", Json.str "∃"), ("args", Json.arr #[body]), ("binder", Json.str (toString name))]
      let info ← getFunInfoNArgs f args.size
      let mut explicit : Array Expr := #[]
      for i in [0:args.size] do
        if (info.paramInfo[i]?.map (·.isExplicit)).getD true then
          explicit := explicit.push args[i]!
      -- `x ∈ A` is `Membership.mem A x`: the element is written first.
      let shown := if c == ``Membership.mem && explicit.size == 2 then #[explicit[1]!, explicit[0]!] else explicit
      opNode (opName c) shown
    -- A function that is a letter of the board (`f : R → R` in the real tree): `f x` is read like `abs x`.
    | .fvar id =>
      let name ← id.getUserName
      opNode (toString name) args
    | _ => return mk [("op", Json.str str), ("args", Json.arr #[])]

/-- How the number asked for is written in `witness`: the blank the app draws, so
`body` reads `a + ☐ = b` as it stands. -/
def blank : String := "☐"

/-- `☐` is not a name Lean would print bare, so the claim is printed with this
stand-in, which is then replaced in every string of the result. -/
private def blankStandIn : String := "garden_blank"

private partial def mapStrings (f : String → String) : Json → Json
  | .str s => .str (f s)
  | .arr a => .arr (a.map (mapStrings f))
  | .obj kvs => Json.mkObj (kvs.toList.map fun (k, v) => (k, mapStrings f v))
  | j => j

/-- When `target` says "there is a number such that …", what the `use` card needs to
show it: the claim with a blank where the number goes (`body` and `tree`; the blank
is the variable `var`), and the chips a value can be built from. `vars` are the
variables on screen of the type asked for; `nums` and `ops` come from the content.

A target counts when it is `Exists` after unfolding reducible definitions and
instances. That is how the game's `use` reads it too, so the card is lit exactly
when the tactic would be accepted. -/
def witnessJson (target : Expr) (rules : Rules) : MetaM (Option Json) := do
  unless rules.allowsUse do return none
  let t ← withReducibleAndInstances (whnf target)
  unless t.isAppOfArity ``Exists 2 do return none
  let dom := t.appFn!.appArg!
  let pred := t.appArg!
  let mut vars : Array String := #[]
  for ld in (← getLCtx) do
    if ld.isImplementationDetail then continue
    if (← withReducible (isDefEq (← instantiateMVars ld.type) dom)) then
      vars := vars.push (toString ld.userName)
  let fill (s : String) : String := s.replace blankStandIn blank
  let body ← withLocalDeclD (Name.mkSimple blankStandIn) dom fun x => do
    let b := (mkApp pred x).headBeta
    return (fill ((← ppShown b)), mapStrings fill (← exprTree b))
  let ops := useOpChips rules.useOps
  return some <| Json.mkObj [
    ("var", Json.str blank),
    ("body", Json.str body.1),
    ("tree", body.2),
    ("vars", toJson vars),
    ("nums", toJson rules.useNums),
    ("ops", Json.arr ops)]

/-- What a number put into a card with `have` can be built from: the numbers on screen
and the chips of the level, the same ones `witness` lists for `use`. Sent with every goal
of a level that has the `have` card, so the app draws the chips without knowing what a
number is. -/
def chipsJson (rules : Rules) : MetaM (Option Json) := do
  unless rules.allowsHave do return none
  let mut vars : Array String := #[]
  for ld in (← getLCtx) do
    if ld.isImplementationDetail then continue
    -- The letters of the logic tree are propositions: their type is `Prop`, which is a sort, not a constant.
    let t ← instantiateMVars ld.type
    -- The linear algebra tree has two kinds of letters, the numbers of the ring and the vectors over them.
    if t.isConstOf rules.carrier || (rules.carrier == `Prop && t.isProp)
        || (rules.carrier == `Rng.R && (t.isConstOf `Rng.V || t.isConstOf `Rng.Ev)) then
      vars := vars.push (toString ld.userName)
  let ops := useOpChips rules.useOps
  return some <| Json.mkObj [
    ("vars", toJson vars),
    ("nums", toJson rules.useNums),
    ("ops", Json.arr ops)]

/-- What the `set` card can name on the board of `g`, in the order the app offers it
(`Garden.setChoices`): the expression (`str`, as the node of a tree on the board that
shows it has it), how often it stands on the board
(`count`), whether it is one of the first offered (`top`), and the line that names it with
the names the game picks (`name`, `hyp`, `line`). Sent with every goal of a level that has
the `set` card. Printed in the context the caller has set up. -/
def setJson (g : MVarId) (rules : Rules) : MetaM (Option Json) := do
  unless rules.allowsSet do return none
  let lctx ← getLCtx
  let mut out : Array Json := #[]
  for c in ← Garden.setChoices g do
    let some (name, hyp) := Garden.setNameFor lctx (← whnfR (← inferType c.expr)) | continue
    let str ← ppShown c.expr
    out := out.push <| Json.mkObj [
      ("str", Json.str str),
      ("count", toJson c.count),
      ("top", Json.bool c.top),
      ("name", Json.str name),
      ("hyp", Json.str hyp),
      ("line", Json.str s!"set {name} := {str}")]
  return some (Json.arr out)

/-- One goal as JSON: the case name, the hypotheses and the target, with trees.
`rules` are the rules of the level; they decide whether `witness` is sent. -/
def goalJson (g : MVarId) (rules : Rules := {}) : MetaM Json := do
  let decl ← g.getDecl
  let lctx : LocalContext := decl.lctx.sanitizeNames.run' { options := ← getOptions }
  withLCtx lctx decl.localInstances do
    let mut hyps : Array Json := #[]
    for ld in lctx.decls.toList.filterMap id do
      if ld.isImplementationDetail then continue
      let ty ← instantiateMVars ld.type
      let base : List (String × Json) := [
        ("name", toString ld.userName),
        ("type", (← ppShown ty))]
      -- Variable declarations such as `n : MyNat` have no tree.
      let tree ← if (← isProp ty) then pure [("tree", ← exprTree ty)] else pure []
      hyps := hyps.push <| Json.mkObj (base ++ tree)
    let target ← instantiateMVars decl.type
    let witness : List (String × Json) := match ← witnessJson target rules with
      | some w => [("witness", w)]
      | none => []
    let chips : List (String × Json) := match ← chipsJson rules with
      | some c => [("chips", c)]
      | none => []
    let set : List (String × Json) := match ← setJson g rules with
      | some s => [("set", s)]
      | none => []
    let fields : List (String × Json) := [
      ("case", if decl.userName.isAnonymous then "" else toString decl.userName),
      ("hyps", Json.arr hyps),
      ("target", (← ppShown target)),
      ("tree", ← exprTree target)]
    return Json.mkObj (fields ++ witness ++ chips ++ set)

end Garden.Server
