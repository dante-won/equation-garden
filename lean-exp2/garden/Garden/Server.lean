import Lean
import Garden.Content
import Garden.Tactic
import Garden.Server.Types
import Garden.Server.Tree
import Garden.Server.Rules

/-!
# Garden.Server

The game server of 「등식 정원」. It loads the game environment once, then answers
one JSON request per line on stdin with one JSON response per line on stdout.
The wire format is protocol v1, fixed in `protocol/PROTOCOL.md` at the root of the
repository; `protocol/golden` holds sessions this server reproduces line by line.

Game requests

* `start` checks the content version and registers the saved custom theorems again.
* `openLevel` starts a proof of a `theorem` of the environment or of a `statement`.
  `cards`, `tactics` and `tidy` are the rules of the level (see `Garden.Server.Rules`).
* `runTactic` runs one line on the first goal of a `stateId`. With `preview` it
  only reports the goals the line would leave.
* `applicableCards` lists the cards in hand that `rw` can use on a goal right now.
* `checkStatement` reads the statement of a custom theorem and closes it with `∀`.
* `registerTheorem` replays a proof script and adds the theorem to the environment.

Housekeeping: `release`, `ping`, `stats`, `shutdown`, and `modules` (used to build
the data bundle).

Proof states are immutable and live in this process under a `stateId`.
`runTactic` never changes the state it starts from. It returns a new `stateId`,
so undo is "go back to the earlier id". The rules of a level travel with its states.

Nothing but protocol lines may be written to stdout. Logs go to stderr.
-/

open Lean Elab Meta

namespace Garden.Server

def protocolVersion : Nat := 1

/-- One immutable proof state. -/
structure ProofState where
  core   : Core.State
  metaSt : Meta.State
  term   : Term.State
  /-- The goal the level started with. The finished proof is read from here. -/
  root   : MVarId
  goals  : List MVarId
  /-- The rules of the level this state belongs to. -/
  rules  : Rules := {}
  /-- The variables and hypotheses the level opened with. Induction on one of these
  variables is not the repeated induction that `repeatedInduction?` refuses. -/
  opening : Array FVarId := #[]

structure Engine where
  /-- The environment as loaded from the data bundle. `start` goes back to it. -/
  baseEnv : Environment
  /-- `baseEnv` plus the custom theorems registered so far. -/
  env    : Environment
  cfg    : Config
  /-- Every card of the shipped content: seed cards and stage rewards. -/
  contentCards : List Name
  /-- Custom theorems, in the order they were registered. -/
  custom : List Name := []
  nextId : Nat := 0
  states : Std.HashMap Nat ProofState := {}

/-- Every card the worlds hand out or reward. -/
def contentCardsOf (worlds : List WorldData) : List Name :=
  (worlds.flatMap fun w => w.stages.flatMap fun st =>
    st.givenCards ++ (if st.rewardCard then [st.thm] else [])).eraseDups.map parseName

/-! ## Errors -/

/-- Lower-case substring test. -/
private def has (s pat : String) : Bool :=
  (s.toLower.splitOn pat.toLower).length > 1

/-- Sorts a Lean error message into the error kinds of the protocol. Only used
for what Lean does not mark in a way a program can read. -/
def classify (msg : String) : String :=
  if has msg "(deterministic) timeout" || has msg "maximum recursion depth"
      || has msg "maximum number of steps" then "timeout"
  else if has msg "unknown identifier" || has msg "unknown constant" then "unknown_name"
  else if has msg "did not find" || has msg "motive is not type correct"
      || has msg "pattern is a metavariable" || has msg "substituted is a metavariable" then "rewrite_no_match"
  else "other"

/-- The first `` `name` `` quoted in a message. -/
private def quotedName (msg : String) : Option String :=
  match msg.splitOn "`" with
  | _ :: n :: _ :: _ => some n
  | _ => none

/-- Turns a Lean error into a protocol error. -/
def failureOf (input : String) (data : MessageData) (ref : Syntax) (runtime : Bool := false) : IO Failure := do
  let message ← data.toString
  -- Lean adds a note about implicitly bound variables to unknown names in statements.
  let message := (message.splitOn "\n\nNote: It is not possible to treat").head!
  let pos := ref.getPos?.map (codepointOffset input)
  -- A heartbeat or recursion limit. The advice Lean appends is for someone editing a file.
  if runtime then return { kind := "timeout", message := (message.splitOn "\n\n").head!, pos }
  let kind := if data.hasTag (· == unknownIdentifierMessageTag) then "unknown_name" else classify message
  let name := if kind != "unknown_name" then none
    else if ref.isIdent then some (toString ref.getId.eraseMacroScopes)
    else quotedName message
  return { kind, message, pos, name }

/-- Custom theorems whose short name is also a card of another tree (`Grp.inv_inv` and a
player's `inv_inv` made before 1.15, when a player's theorems were open among the natural
numbers only). They stay hidden where that tree's namespace is open, so the card keeps its name. -/
initialize hiddenCustom : IO.Ref (List (Name × Name)) ← IO.mkRef []

def coreContext (input : String) (tk : IO.CancelToken) (heartbeats : Nat) (ns : Name := `MyNat) :
    IO Core.Context := do
  let hidden := (← hiddenCustom.get).filterMap fun (where_, c) => if where_ == ns then some c else none
  return {
    fileName := "<garden>"
    fileMap := FileMap.ofString input
    options := (Elab.async.set {} false).setBool `pp.fieldNotation.generalized false
    -- Cards are written without their namespace: `add_zero`, `«내_덧셈_마법»`. Which
    -- namespace that is depends on the world of the level (`Rules.ns`): two trees may
    -- both have a `mul_assoc`.
    -- The theorems players make are open in every tree (1.15: they may be about a group, a
    -- ring, sets or propositions). A new name may not be a card of any tree (`customName`);
    -- an older one that is stays hidden where that card is open (`hiddenCustom`).
    openDecls := [OpenDecl.simple ns [], OpenDecl.simple `Garden.Custom hidden]
    initHeartbeats := ← IO.getNumHeartbeats
    maxHeartbeats := heartbeats * 1000
    cancelTk? := some tk
  }

/-- Sets `tk` after `ms` milliseconds unless `done` is set first. -/
private def watchdog (ms : Nat) (tk : IO.CancelToken) (done : IO.Ref Bool) : IO Unit := do
  let _ ← IO.asTask (prio := .dedicated) do
    let mut waited := 0
    while waited < ms do
      IO.sleep 20
      if (← done.get) then return
      waited := waited + 20
    tk.set

/-- Runs `x` from the given state under the limits of `cfg`. Lean errors come back
as `Failure`, both the ones that were thrown and the ones that were only logged.
`heartbeats` overrides `cfg.maxHeartbeats`. `ns` is the namespace that is open while `x` runs. -/
def runElab (cfg : Config) (input : String)
    (core : Core.State) (metaSt : Meta.State) (term : Term.State) (x : TermElabM α)
    (heartbeats : Option Nat := none) (ns : Name := `MyNat) :
    IO (Except Failure (α × Core.State × Meta.State × Term.State)) := do
  let tk ← IO.CancelToken.new
  let ctx ← coreContext input tk (heartbeats.getD cfg.maxHeartbeats) ns
  let done ← IO.mkRef false
  watchdog cfg.timeoutMs tk done
  let core := { core with messages := {} }
  let termCtx : Term.Context := { errToSorry := false }
  let r ← (((x.run termCtx term).run {} metaSt).run ctx core).toBaseIO
  done.set true
  match r with
  | .ok (((a, term'), metaSt'), core') =>
    match core'.messages.toList.filter (·.severity matches .error) with
    | [] => return .ok (a, core', metaSt', term')
    | errs@(first :: _) =>
      let texts ← errs.mapM (·.data.toString)
      let f ← failureOf input first.data .missing
      let pos := codepointOffset input (ctx.fileMap.ofPosition first.pos)
      return .error { f with message := "\n".intercalate texts, pos := some pos }
  | .error ex =>
    if ex.isInterrupt then
      return .error { kind := "timeout", message := s!"stopped after {cfg.timeoutMs} ms" }
    else
      return .error (← failureOf input ex.toMessageData ex.getRef (runtime := ex.isRuntime))

/-! ## Proof states -/

/-- Kernel-checks the finished proof. `none` means the proof is accepted. -/
def checkProof (root : MVarId) (addAs : Option Name := none) : MetaM (Option String × Array Name) := do
  let pf ← instantiateMVars (mkMVar root)
  if pf.hasExprMVar then return (some "the proof still has holes", #[])
  if pf.hasSorry then return (some "the proof uses sorry", #[])
  let type ← instantiateMVars (← root.getType)
  let decl := Declaration.thmDecl
    { name := addAs.getD `_garden_check, levelParams := [], type, value := pf }
  let used := pf.getUsedConstants
  try
    if addAs.isSome then addDecl decl else withoutModifyingEnv (addDecl decl)
    return (none, used)
  catch ex =>
    return (some (← ex.toMessageData.toString), used)

/-- Elaborates a statement written by the player. Names that are not bound and
not known are taken as numbers and bound with `∀` in the order they appear, so
`a + b = b + a` reads as `∀ (a b : MyNat), a + b = b + a`. Only short names
(`a`, `n1`) are bound this way; `sucx a` is still an unknown name. `carrier` is the
type they are bound with: the numbers of the world the statement is about. -/
partial def elabStatement (stx : Syntax) (carrier : Name := ``MyNat) : TermElabM Expr := do
  let rec loop (s : Term.SavedState) (vars : Array Expr) (ctx : AutoBoundImplicitContext) :
      TermElabM Expr := do
    try
      let t ← withReader ({ · with autoBoundImplicitContext := some ctx }) do
        let t ← Term.elabTermEnsuringType stx (mkSort Level.zero)
        -- Before Lean falls back on its defaults (a bare numeral would become a `Nat`),
        -- everything whose type is still open is taken as one of the game's numbers.
        -- That reads `0 + 0 = 0` and `∀ n, n = n` the way the player means them.
        Term.synthesizeSyntheticMVars (postpone := .yes)
        for m in ((← instantiateMVars t).collectMVars {}).result do
          if !(← m.isAssigned) && (← whnf (← m.getType)).isSort then
            discard <| isDefEq (mkMVar m) (mkConst carrier)
        Term.synthesizeSyntheticMVarsNoPostponing
        let t ← instantiateMVars t
        if t.hasMVar then throwError "참이나 거짓을 말하는 식으로 읽을 수 없습니다 (예: a + 0 = a)"
        pure t
      mkForallFVars vars t
    catch ex =>
      match isAutoBoundImplicitLocalException? ex with
      | some n =>
        s.restore
        withLocalDeclD n (mkConst carrier) fun x => do
          loop (← saveState) (vars.push x) (ctx.push x)
      | none => throw ex
  withOptions (fun o => relaxedAutoImplicit.set (autoImplicit.set o true) false) do
    loop (← saveState) #[] { autoImplicitEnabled := true }

/-- What a custom statement may be built from besides the game's own definitions. -/
def statementConstants : List Name := [
  ``Eq, ``Ne, ``Not, ``And, ``Or, ``Iff, ``Exists, ``True, ``False,
  ``OfNat.ofNat, ``HAdd.hAdd, ``instHAdd, ``HSub.hSub, ``instHSub, ``HMul.hMul, ``instHMul, ``HPow.hPow, ``instHPow, ``instPowOfHomogeneousPow,
  ``LE.le, ``LT.lt, ``GE.ge, ``GT.gt, ``Dvd.dvd,
  -- 1.15: statements about a group (`g⁻¹`), a ring (`-a`) and sets (`x ∈ A ∩ B`, `A ⊆ B`).
  -- The types and instances are the game's own; the notation classes are Lean's.
  ``Inv.inv, ``Neg.neg, ``Membership.mem, ``Inter.inter, ``Union.union, ``SDiff.sdiff, ``HasSubset.Subset]

/-- A custom statement has to be about the game's numbers. (That it is a
proposition is already part of how `elabStatement` reads it.) -/
def checkStatementType (type : Expr) : MetaM Unit := do
  let env ← getEnv
  for c in type.getUsedConstants do
    unless statementConstants.contains c || isGameConstant env c do
      throwError "이 게임의 수(MyNat)로 쓴 식이 아닙니다: `{c}` 이(가) 들어 있습니다"

/-! ## Cards and the names of custom theorems -/

/-- How many arrows the player put in parentheses at the end of a statement: one in
`¬P → (P → Q)`, two in `a = b → (b = c → c = d → a = d)`, none in `¬P → P → Q`.

Lean reads both ways of writing as the same statement. The greenhouse does not: what is
in the parentheses is what the theorem says, an arrow, and only what stands before it is a
premise. The proof starts with the arrow still in the goal, and the card gives it back
whole when its premises are filled in (`have h2 := c h` puts `P → Q` on the board). -/
partial def keptArrows (stx : Syntax) : Nat :=
  let rec arrows (s : Syntax) : Nat :=
    if s.isOfKind ``Lean.Parser.Term.arrow then arrows s[2] + 1
    else if s.isOfKind ``Lean.Parser.Term.paren then arrows s[1]
    else 0
  let rec go (s : Syntax) (premise : Bool) : Nat :=
    if s.isOfKind ``Lean.Parser.Term.arrow then go s[2] true
    else if s.isOfKind ``Lean.Parser.Term.forall then go s[4] false
    else if s.isOfKind ``Lean.Parser.Term.paren then
      -- Parentheses around the whole statement say nothing: `(a = b → b = a)`.
      if premise then arrows s[1] else go s[1] false
    else 0
  go stx false

/-- [`keptArrows`] of a statement given as text; `0` when it does not parse. -/
def keptArrowsOf (env : Environment) (text : String) : Nat :=
  match parseCategory env `term text with
  | .ok stx => keptArrows stx
  | .error _ => 0

/-- How many leading binders of a statement the player wrote are taken in when its proof
starts, and are the slots of its card: all of them, but for the `keep` arrows the player
put in parentheses at the end. -/
def openedBinders (type : Expr) (keep : Nat) : Nat :=
  type.getNumHeadForalls - keep

/-- The statement of a card as the player reads it: without the leading `∀ (a b : MyNat),`.
The second component says whether `rw` can use it: an equation, or a `↔`.

With `keep` (see [`keptArrows`]) the arrow the theorem says is written in parentheses, the
way the player wrote it: `¬P → (P → Q)`. -/
def cardStatementOf (type : Expr) (keep : Nat := 0) : MetaM (String × Bool) := do
  let rec leading (e : Expr) (k : Nat) : MetaM Nat := do
    match e with
    | .forallE _ d b _ =>
      if d.hasLooseBVars then return k
      if (← isProp d) then return k
      leading b (k + 1)
    | _ => return k
  let k ← leading type 0
  forallBoundedTelescope type (some k) fun _ body => do
    let body ← instantiateMVars body
    -- `rw` also rewrites with `P ↔ Q`: it puts `Q` where `P` stands, inside a bigger statement too.
    let shown ← ppShown body
    let rewritable := body.isEq || body.isAppOfArity ``Iff 2
    if keep == 0 then return (shown, rewritable)
    -- What the theorem says: the statement without its premises (they are arrows, so
    -- nothing of what follows hangs on them).
    let rec says (e : Expr) (n : Nat) : Expr :=
      match n, e with
      | n + 1, .forallE _ _ b _ => if b.hasLooseBVar 0 then e else says (b.lowerLooseBVars 1 1) n
      | _, _ => e
    let said := says body (openedBinders body keep)
    if said == body then return (shown, rewritable)
    let tail := " → " ++ (← ppShown said)
    if shown.endsWith tail then
      return ((shown.dropEnd tail.length).toString ++ " → (" ++ (tail.drop 3).toString ++ ")", rewritable)
    return (shown, rewritable)

/-- What goes into a card when it is played with `have`: the statements of its hypothesis
slots, in order, and the names of the numbers that have to be given by hand. A number
that appears in one of the hypothesis slots is not listed: the hypothesis put there decides
it (`le_trans` lists no number, `add_le_add_right` lists `c`, `le_total` lists `a` and `b`). -/
def cardSlotsOf (type : Expr) (keep : Nat := 0) : MetaM (List String × List String) := do
  -- With `keep`, the arrows the theorem says are not slots: the card stops before them.
  let telescope (k : Array Expr → Expr → MetaM (List String × List String)) :=
    if keep == 0 then forallTelescopeReducing type k
    else forallBoundedTelescope type (some (openedBinders type keep)) k
  telescope fun xs _ => do
    let mut hyps : List String := []
    let mut premises : Array Expr := #[]
    for x in xs do
      let t ← instantiateMVars (← inferType x)
      if ← isProp t then
        hyps := hyps ++ [(← ppShown t)]
        premises := premises.push t
    let mut nums : List String := []
    for x in xs do
      let d ← x.fvarId!.getDecl
      if ← isProp d.type then continue
      unless d.binderInfo.isExplicit do continue
      unless premises.any (·.containsFVar x.fvarId!) do
        nums := nums ++ [toString d.userName]
    return (hyps, nums)

/-- Which operation a card is about: `add`, `sub`, `mul`, `pow`, `inv`, `logic`, `le`, `dvd` or `lim`.
The hand groups its cards by this, not by the world that gave them: `add_zero` comes
from the seed world, `add_comm` from the addition world and `mul_left_comm` from the
power world, and a player looking for one of them thinks of the operation.

It is read off the statement. The strongest sign in it decides (`∣`, `≤`, `^`, `⁻¹`, `*`,
`-`, `+`, in that order), so `pow_add` is a power card, `add_le_add_right` an inequality
card and `add_sub_cancel` (`a + b - b = a`) a subtraction card. A statement with none of them is a fact about `succ`: an arrow or a `≠`
(`succ_inj`) is a card of the forest, and a bare equation (`1 = succ 0`) is one of the
counting rules that the addition cards are built on.

A statement about the map `f` of the algebra tree (`f 1 = 1`) goes with the multiplication
cards even when it has no `*`: `f` is the map that keeps products, and the algebra tree has
no addition. -/
def cardOp (statement : String) : String :=
  let has (sign : String) : Bool := (statement.splitOn sign).length > 1
  let map : Bool := statement.startsWith "f " || has " f " || has "(f "
  -- A card about a limit is a limit card whatever else is in it.
  if has "Lim " || has "Cont " || has "Der " then "lim"
  else if has "∣" then "dvd"
  else if has "≤" then "le"
  else if has "^" then "pow"
  else if has "⁻¹" then "inv"
  else if has "*" || map then "mul"
  else if has " - " then "sub"
  else if has "+" then "add"
  else if has "→" || has "≠" || has "∧" || has "∨" || has "¬" || has "↔" then "logic"
  -- Set cards (`A ∩ B ⊆ A`) have none of the signs above; they are logic cards, not addition.
  else if has "∈" || has "⊆" || has "∩" || has "∪" || has "ᶜ" then "logic"
  else "add"

/-- The face of the card a statement makes, with the fields a card has in `worlds.json`. -/
def cardFaceJson (type : Expr) (keep : Nat := 0) : MetaM Json := do
  let (statement, eq) ← cardStatementOf type keep
  let (hyps, nums) ← cardSlotsOf type keep
  return Json.mkObj [("statement", Json.str statement), ("rewritable", Json.bool eq), ("op", Json.str (cardOp statement)),
    ("slots", Json.mkObj [("hyps", toJson hyps), ("nums", toJson nums)])]

/-- The namespace of the theorems players make. It is open in every level, so a custom
theorem is written without it. -/
def customNamespace : Name := `Garden.Custom

/-- The name a card is written with in a tactic line: without its namespace. -/
def writtenName (c : Name) : String :=
  match c with
  | .str _ s => (Name.mkSimple s).toString
  | _ => c.toString

/-- The namespaces the trees write their cards in: `MyNat`, `Grp`, `Rng`, `Logic`, `Sets`. -/
def treeNamespaces : List Name :=
  (Garden.worlds.map fun w => parseName w.ns).eraseDups

/-- Checks the name a player gives a theorem, without its namespace (`가운데_바꾸기`), and
returns the constant it becomes.

A line names a card by its short name, and `MyNat` and `Garden.Custom` are both open.
So the name must not be one a card of the game already has (`rw [add_comm]` could not
tell which is meant), and must not be one the screen gives to a number or a hypothesis
(`a`, `h2`, `ih`: those would hide the card). -/
def customName (env : Environment) (short : String) (strict : Bool := true) : Except Failure Name := do
  let invalid (message : String) : Except Failure Name :=
    .error { kind := "name_invalid", message }
  let taken (message : String) : Except Failure Name :=
    .error { kind := "name_taken", message, name := some short }
  let chars := short.toList
  if chars.isEmpty then invalid "이름이 비어 있습니다"
  else if chars.length > 40 then invalid "이름이 너무 깁니다"
  else if chars.any (fun c => c == '«' || c == '»' || (c.toNat < 128 && !(c.isAlphanum || c == '_'))) then
    invalid "이름에는 글자, 숫자, _ 만 쓸 수 있습니다"
  else if chars.length < 3 || (chars.head! == 'h' && chars.tail.all Char.isDigit) then
    invalid "이름은 세 글자 이상이어야 합니다 (a, h2 같은 이름은 화면의 수와 가정이 씁니다)"
  else
    let name := Name.str customNamespace short
    -- The name has to come back as itself when a line is read: `at` and `fun` do not.
    let written := writtenName name
    let reads := match parseCategory env `term written with
      | .ok stx => stx.isIdent && stx.getId == Name.mkSimple short
      | .error _ => false
    if !reads then invalid s!"`{short}` 은(는) 이름으로 쓸 수 없습니다"
    else if env.contains name then taken s!"`{short}` 은(는) 이미 있는 이름입니다"
    else if env.contains (Name.str `MyNat short) || env.contains (Name.mkSimple short) then
      taken s!"`{short}` 은(는) 게임의 카드가 쓰는 이름입니다"
    -- 1.15: a player's theorems are open in every tree, so a new name may not be a card of
    -- any tree. A theorem made before keeps its name (`strict := false`, see `hiddenCustom`).
    else if strict && treeNamespaces.any (fun ns => env.contains (Name.str ns short)) then
      taken s!"`{short}` 은(는) 게임의 카드가 쓰는 이름입니다"
    else .ok name

/-- The short name of a custom theorem given by its full name, or `none` when the name
is not directly under `Garden.Custom`. -/
def customShort? (name : Name) : Option String :=
  match name with
  | .str p s => if p == customNamespace then some s else none
  | _ => none

/-- Where a level's goal comes from. -/
inductive Source where
  /-- A theorem of the environment, by its full name. -/
  | thm (name : Name)
  /-- A statement as text. `strict` applies `checkStatementType`. With `whole` every premise
  is taken in when the proof starts, also an arrow the player put in parentheses at the end
  ([`keptArrows`]): proofs saved before 2026-12-28 were made that way. -/
  | statement (text : String) (strict : Bool) (whole : Bool)
  /-- A statement as text of which the first `intros` binders are introduced and the
  rest stays in the goal. The card dictionary shows its examples this way. -/
  | shown (text : String) (intros : Nat)

/-- Names for what a level's statement introduces. Variables and named hypotheses
keep their names. The premise of a plain `p → q` has none, and the player needs
one to use it, so those become `h`, `h2`, `h3`, …. -/
def introNames (type : Expr) : List Name := Id.run do
  let rec binders : Expr → List (Name × Bool)
    | .forallE n _ b _ => (n, !b.hasLooseBVar 0 && (n.hasMacroScopes || n.isAnonymous)) :: binders b
    | .mdata _ e => binders e
    | _ => []
  let bs := binders type
  let mut taken := bs.filterMap fun (n, fresh) => if fresh then none else some n
  let mut out : List Name := []
  let mut next := 1
  for (n, fresh) in bs do
    if !fresh then
      out := out ++ [n]
    else
      let mut candidate := `h
      repeat
        candidate := if next == 1 then `h else Name.mkSimple s!"h{next}"
        next := next + 1
        if !taken.contains candidate then break
      taken := candidate :: taken
      out := out ++ [candidate]
  return out

/-- How many leading binders of a stage's statement have a name: its variables and
the hypotheses written as `(h : a = b)`. An arrow written out (`a = b → a + 0 = b`)
has none, and the level starts with it still in the goal, for the player to `intro`. -/
def namedBinders : Expr → Nat
  | .forallE n _ b _ => if !b.hasLooseBVar 0 && (n.hasMacroScopes || n.isAnonymous) then 0 else namedBinders b + 1
  | .mdata _ e => namedBinders e
  | _ => 0

/-- Builds the first goal of a level and introduces its variables.

A stage (`.thm`) starts with its named hypotheses on screen, or with the first `opens`
of them when the stage says so (`opens: 1`). A statement the player
wrote (`.statement`) starts with every premise taken in and named, but for an arrow
written in parentheses at its end (`¬P → (P → Q)`, see [`keptArrows`]): that one is what
the theorem says, and it stays in the goal. -/
def openGoal (src : Source) (carrier : Name := ``MyNat) (opens : Option Nat := none) : TermElabM (MVarId × List MVarId) := do
  let read (text : String) (strict : Bool) : TermElabM (Expr × Nat) := do
    match parseCategory (← getEnv) `term text with
    | .error f => throwError "{f.message}"  -- callers parse first; this is a safety net
    | .ok stx =>
      let t ← elabStatement stx carrier
      if strict then checkStatementType t
      pure (t, keptArrows stx)
  let (type, count) ← match src with
    | .thm n =>
      let t := (← getConstInfo n).type
      pure (t, match opens with
        | some k => min k (namedBinders t)
        | none => namedBinders t)
    | .statement text strict whole =>
      let (t, keep) ← read text strict
      pure (t, openedBinders t (if whole then 0 else keep))
    | .shown text intros =>
      let (t, _) ← read text false
      pure (t, min intros t.getNumHeadForalls)
  let root ← mkFreshExprMVar type (kind := .syntheticOpaque)
  let (_, g) ← root.mvarId!.introN count ((introNames type).take count)
  return (root.mvarId!, [g])

/-- Runs one tactic on the first goal and returns the goals that are left.

The moves of the game only accept what is the same as written, so a bare `rfl`
runs as `with_reducible rfl`, and `exact` and `apply` run under `with_reducible`
too. `apply c at h` is the game's own tactic: its syntax is in the environment
(`Garden.Game`) and what it does is compiled into this server (`Garden.Tactic`).
`contradiction` is the game's narrow one, from the same module, and so are `obtain h`,
`have h := c x y` and `cases h` on a hypothesis that says "this or that". -/
def stepTactic (stx : Syntax) (goals : List MVarId) : TermElabM (List MVarId) := do
  let kind := stx.getKind
  let reducible := kind == ``Lean.Parser.Tactic.tacticRfl || kind == ``Lean.Parser.Tactic.exact
    || kind == ``Lean.Parser.Tactic.apply
  let run : Tactic.TacticM Unit :=
    if kind == ``Garden.applyAt then Garden.evalApplyAt stx[1] stx[3]
    else if kind == ``Lean.Parser.Tactic.contradiction then Garden.evalContradiction
    else if kind == ``Garden.obtain then Garden.evalObtain stx[1]
    else if kind == ``Garden.set then Garden.evalSet stx[1] stx[3]
    else if let some (h, c, args) := Garden.haveParts? stx then Garden.evalHaveCard h c args
    else if kind == ``Lean.Parser.Tactic.cases then do
      -- `cases h` on a hypothesis that says "this or that"; a number goes on to the game's macro.
      let bare := match casesBareName? stx with
        | some x => x
        | none => Syntax.missing
      unless ← Garden.evalCasesOr? bare <||> Garden.evalCasesAnd? bare do
        Garden.withHiddenRenamed [`d] (Tactic.evalTactic stx)
    -- An older `k` or `ih` that the new ones hide gets a name of its own (`k2`, `ih2`).
    else if kind == ``Lean.Parser.Tactic.induction then
      Garden.withHiddenRenamed [`k, `ih] (Tactic.evalTactic stx)
    else if kind == ``Lean.Parser.Tactic.constructor then Garden.evalConstructor
    -- `left`, `right` also on a goal that says "or" as a set statement (`x ∈ A ∪ B`).
    else if kind == ``Lean.Parser.Tactic.left then Garden.evalSide true
    else if kind == ``Lean.Parser.Tactic.right then Garden.evalSide false
    -- A bare `intro` names what it takes in `h`, or the next free `h2`, `h3`, ….
    else if kind == ``Lean.Parser.Tactic.intro && stx[1].getArgs.isEmpty then Garden.evalIntroBare
    -- A hypothesis `h : ¬P` put on the goal `False` leaves `P`.
    else if kind == ``Lean.Parser.Tactic.apply then do
      unless ← Garden.evalApplyNot? stx[1] <||> Garden.evalApplyIff? stx[1] do withReducible (Tactic.evalTactic stx)
    else if reducible then withReducible (Tactic.evalTactic stx)
    else Tactic.evalTactic stx
  let x : Tactic.TacticM (List MVarId) := do
    try
      run
    catch ex =>
      if isAbortTacticException ex then pure () else throw ex
    Term.synthesizeSyntheticMVarsNoPostponing
    let gs ← Tactic.getUnsolvedGoals
    -- A card put on the goal may leave a number open (`apply le_trans`). The player
    -- has no way to fill it in, so such a move is not made.
    if kind == ``Lean.Parser.Tactic.apply then
      for g in gs do
        let isStatement ← g.withContext do isProp (← g.getType)
        unless isStatement do
          throwErrorAt stx "이 카드를 목표에 대면 정해지지 않는 수가 남습니다"
    return gs
  let (gs, _) ← (x { elaborator := .anonymous, recover := false }).run { goals }
  return gs

/-- What the server says when a move leaves a number open (`rw [← mul_zero]`). -/
def valueNeededMessage : String :=
  "이 카드를 어느 수에 쓸지 정해지지 않았습니다. 카드에 수를 적어 주세요 (예: rw [← mul_zero a])"

/-- Opens a level in `env`. -/
def openState (cfg : Config) (env : Environment) (src : Source) (rules : Rules := {}) :
    IO (Except Failure ProofState) := do
  let input := match src with
    | .statement text .. => text
    | .shown text _ => text
    | .thm _ => ""
  if !input.isEmpty then
    if let .error f := parseCategory env `term input then return .error f
  -- No info trees: nothing here reads them and they grow with every tactic.
  let core : Core.State := { env, infoState := { enabled := false } }
  let x : TermElabM (MVarId × List MVarId × Expr × Array FVarId) := do
    let (root, goals) ← openGoal src rules.carrier rules.opens
    let opening ← match goals.head? with
      | some g => g.withContext do
        return (← getLCtx).foldl (fun acc d => if d.isImplementationDetail then acc else acc.push d.fvarId) #[]
      | none => pure #[]
    return (root, goals, ← instantiateMVars (← root.getType), opening)
  match ← runElab cfg input core {} {} x (ns := rules.ns) with
  | .error f => return .error f
  | .ok ((root, goals, type, opening), core, metaSt, term) =>
    -- A statement the player wrote about a group (or a ring, sets, propositions) is proved
    -- with that tree's cards written short, as in its stages.
    let rules := match src with
      | .statement .. => rules.withStatement type
      | _ => rules
    return .ok { core, metaSt, term, root, goals, rules, opening }

/-- Runs one line on the first goal of `st` under the rules of its level.
`st` is not changed. -/
def runStep (cfg : Config) (st : ProofState) (tac : String) : IO (Except Failure ProofState) := do
  let some goal := st.goals.head?
    | return .error { kind := "other", message := "no goals left" }
  let stx ← match parseCategory st.core.env `tactic tac with
    | .error f => return .error f
    | .ok stx => pure stx
  let x : TermElabM (Except Failure (List MVarId)) := do
    if let some f ← preCheck st.rules tac stx goal then return .error f
    if let some f ← repeatedInduction? st.opening tac stx goal then return .error f
    let goals ← stepTactic stx st.goals
    -- A card may leave a number open: `rw [← mul_zero]` turns `0` into `?m * 0` and adds
    -- a goal that asks for the number. Desktop Lean goes on from there, but the player
    -- would see `?m.4` on the board and a goal that is not a statement. Such a move is
    -- not made. The answer tells the app to ask which number the card is for.
    for g in goals do
      let type ← instantiateMVars (← g.getType)
      -- In the goal's own context: the statement may be a letter of the board (`P`).
      if type.hasExprMVar || !(← g.withContext (isProp type)) then
        return .error { kind := "value_needed", message := valueNeededMessage }
    if let some f ← postCheck st.rules st.root then return .error f
    return .ok goals
  let heartbeats := if isSimp stx then some cfg.tidyHeartbeats else none
  match ← runElab cfg tac st.core st.metaSt st.term x heartbeats st.rules.ns with
  | .error f =>
    -- `exact`, `apply` and `apply … at` fail in one way the player can act on: the
    -- shapes are not the same as written. The game's `have` has other ways to fail (a name
    -- that is taken, a number left open); those keep their own message.
    let shapes := isNamingMove stx || (isHave stx && has f.message "모양이 맞지 않습니다")
    return .error (if f.kind == "other" && shapes then { f with kind := "mismatch" } else f)
  | .ok (.error f, _, _, _) => return .error f
  | .ok (.ok goals, core, metaSt, term) =>
    -- Caches are dropped before the state is kept. They only save time within one tactic.
    return .ok { st with core := { core with cache := {} }, metaSt := { metaSt with cache := {} }, term, goals }

/-- The cards of `cards` that `rw [card]` can use on `g` as it stands. -/
def applicableCards (g : MVarId) (cards : List Name) : MetaM (List Name) :=
  g.withContext do
    let target ← instantiateMVars (← g.getType)
    cards.filterM fun c => do
      try
        withoutModifyingState do
          let e ← mkConstWithFreshMVarLevels c
          let r ← g.rewrite target e
          return r.eNew != target
      catch ex =>
        if ex.isRuntime then throw ex else return false

/-- The moves of the forest that work on the first goal of `st` as it stands, each
as the line the app would send: `intro`, `contradiction`, `obtain h`, `cases h`, `left`, `right`, `exact h`, `apply c`, `apply c at h`,
`rw [c] at h`. Every candidate goes through the same checks and the same code as
`runTactic`, so a line listed here is a line the server accepts. Only tactic cards
the level has unlocked are tried. `rw [c]` on the goal is not listed; that is
`applicableCards`.

With `all` the list is every move the cards can make without picking a place:
`rfl`, `induction x`, `cases x`, and `rw` in both directions on the goal and on every
hypothesis as well. The level tools search with it (`tools/engine_audit.py`). -/
def applicableMoves (st : ProofState) (cards : List Name) (all : Bool := false) :
    TermElabM (List String) := do
  let some goal := st.goals.head? | return []
  let env ← getEnv
  let allowed (t : String) : Bool := (st.rules.tactics.map (·.contains t)).getD true
  let hyps : List String ← goal.withContext do
    let mut out : List String := []
    for d in ← getLCtx do
      if d.isImplementationDetail then continue
      if ← isProp d.type then out := out ++ [d.userName.toString]
    return out
  let cardNames := cards.map writtenName
  let works (line : String) : TermElabM Bool := do
    let .ok stx := parseCategory env `tactic line | return false
    let saved ← saveState
    try
      if (← preCheck st.rules line stx goal).isSome then return false
      if (← repeatedInduction? st.opening line stx goal).isSome then return false
      discard <| stepTactic stx st.goals
      return (← postCheck st.rules st.root).isNone
    catch ex =>
      if ex.isRuntime then throw ex else return false
    finally
      saved.restore
  let mut candidates : List String := []
  if allowed "intro" then candidates := candidates ++ ["intro"]
  if allowed "contradiction" then candidates := candidates ++ ["contradiction"]
  if allowed "obtain" then candidates := candidates ++ hyps.map (s!"obtain {·}")
  if allowed "cases" && (allowed "cases_or" || allowed "cases_and") then candidates := candidates ++ hyps.map (s!"cases {·}")
  if allowed "constructor" then candidates := candidates ++ ["constructor"]
  if allowed "left" then candidates := candidates ++ ["left"]
  if allowed "right" then candidates := candidates ++ ["right"]
  if allowed "exact" then candidates := candidates ++ (hyps ++ cardNames).map (s!"exact {·}")
  if allowed "apply" then
    candidates := candidates ++ (hyps ++ cardNames).map (s!"apply {·}")
    for h in hyps do
      candidates := candidates ++ ((hyps.filter (· != h)) ++ cardNames).map (s!"apply {·} at {h}")
  if allowed "at" && allowed "rw" then
    for h in hyps do
      candidates := candidates ++ (cardNames ++ hyps.filter (· != h)).map (s!"rw [{·}] at {h}")
      if all then
        candidates := candidates ++ (cardNames ++ hyps.filter (· != h)).map (s!"rw [← {·}] at {h}")
  if all then
    if allowed "rfl" then candidates := candidates ++ ["rfl"]
    if allowed "rw" then
      candidates := candidates ++ (cardNames ++ hyps).map (s!"rw [{·}]")
        ++ (cardNames ++ hyps).map (s!"rw [← {·}]")
    if allowed "induction" || allowed "cases" then
      let vars : List String ← goal.withContext do
        let mut out : List String := []
        for d in ← getLCtx do
          if d.isImplementationDetail then continue
          if d.type.isConstOf st.rules.carrier then out := out ++ [d.userName.toString]
        return out
      if allowed "induction" then candidates := candidates ++ vars.map (s!"induction {·}")
      if allowed "cases" then candidates := candidates ++ vars.map (s!"cases {·}")
  candidates.filterM works

/-! ## Requests -/

private def nowUs : IO Nat := return (← IO.monoNanosNow) / 1000

private def failJson (f : Failure) : List (String × Json) :=
  [("ok", false), ("error", f.toJson)]

private def other (message : String) : List (String × Json) :=
  failJson { kind := "other", message }

private def store (eng : IO.Ref Engine) (st : ProofState) : IO Nat := do
  let id := (← eng.get).nextId
  eng.modify fun e => { e with nextId := id + 1, states := e.states.insert id st }
  return id

/-- The part of a response that describes a proof state. A preview (`check := false`)
shows the goals only: the proof is not sent to the kernel. -/
private def stateJson (cfg : Config) (st : ProofState) (check : Bool := true) : IO (List (String × Json)) := do
  let x : TermElabM (Array Json × Option (Option String × Array Name)) := do
    let gs ← st.goals.toArray.mapM fun g => (goalJson g st.rules : MetaM Json)
    if st.goals.isEmpty && check then
      return (gs, some (← checkProof st.root))
    else
      return (gs, none)
  match ← runElab cfg "" st.core st.metaSt st.term x (ns := st.rules.ns) with
  | .error f => return failJson f
  | .ok ((gs, chk), _, _, _) =>
    let base : List (String × Json) := [("ok", true), ("goals", Json.arr gs), ("done", st.goals.isEmpty)]
    match chk with
    | none => return base
    | some (none, used) =>
      return base ++ [("proofOk", Json.bool true), ("uses", toJson (used.map toString))]
    | some (some err, _) =>
      return base ++ [("proofOk", Json.bool false), ("proofError", Json.str err)]

private def names? (req : Json) (key : String) : Option (List Name) :=
  (req.getObjValAs? (List String) key).toOption.map (·.map parseName)

def cmdOpenLevel (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  let e ← eng.get
  let rules : Rules := {
    cards := names? req "cards"
    tactics := (req.getObjValAs? (List String) "tactics").toOption
    tidy := names? req "tidy" }
  let (src, rules) ← match (req.getObjValAs? String "theorem").toOption, (req.getObjValAs? String "statement").toOption with
    | some n, _ => pure (Source.thm (parseName n), rules.withWorldOf (parseName n))
    | none, some s => pure (Source.statement s false false, rules)
    | none, none => return other "openLevel needs `theorem` or `statement`"
  match ← openState e.cfg e.env src rules with
  | .error f => return failJson f
  | .ok st =>
    let id ← store eng st
    return ("stateId", toJson id) :: (← stateJson e.cfg st)

def cmdRunTactic (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  let e ← eng.get
  let some id := (req.getObjValAs? Nat "stateId").toOption
    | return other "runTactic needs `stateId`"
  let some tac := (req.getObjValAs? String "tactic").toOption
    | return other "runTactic needs `tactic`"
  let some st := e.states[id]?
    | return other s!"unknown stateId {id}"
  let preview := (req.getObjValAs? Bool "preview").toOption.getD false
  match ← runStep e.cfg st tac with
  | .error f => return failJson f
  | .ok st' =>
    -- A preview answers "what would the goals be": nothing is kept, so there is no stateId.
    if preview then return ← stateJson e.cfg st' (check := false)
    let id' ← store eng st'
    return ("stateId", toJson id') :: (← stateJson e.cfg st')

def cmdApplicableCards (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  let e ← eng.get
  let some id := (req.getObjValAs? Nat "stateId").toOption
    | return other "applicableCards needs `stateId`"
  let some st := e.states[id]?
    | return other s!"unknown stateId {id}"
  let idx := (req.getObjValAs? Nat "goal").toOption.getD 0
  let some g := st.goals[idx]?
    | return other s!"state {id} has no goal {idx}"
  let cards := st.rules.cards.getD (e.contentCards ++ e.custom)
  let x : TermElabM (List Name × List String) := do
    let found ← applicableCards g cards
    -- The moves are about the first goal: that is where a line runs.
    let all := (req.getObjValAs? Bool "all").toOption.getD false
    let moves ← if idx == 0 then applicableMoves st cards all else pure []
    return (found, moves)
  match ← runElab e.cfg "" st.core st.metaSt st.term x (ns := st.rules.ns) with
  | .error f => return failJson f
  | .ok ((found, moves), _, _, _) =>
    let base : List (String × Json) := [("ok", true), ("cards", toJson (found.map toString))]
    return if moves.isEmpty then base else base ++ [("moves", toJson moves)]

def cmdCheckStatement (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  let e ← eng.get
  let some text := (req.getObjValAs? String "statement").toOption
    | return other "checkStatement needs `statement`"
  let stx ← match parseCategory e.env `term text with
    | .error f => return failJson f
    | .ok stx => pure stx
  let x : TermElabM (String × Json) := do
    let t ← elabStatement stx
    checkStatementType t
    return ((← ppShown t), ← cardFaceJson t (keptArrows stx))
  let core : Core.State := { env := e.env, infoState := { enabled := false } }
  match ← runElab e.cfg text core {} {} x with
  | .error f => return failJson f
  | .ok ((statement, card), _, _, _) =>
    let base : List (String × Json) := [("ok", true), ("statement", Json.str statement), ("card", card)]
    -- With a `name` (as the player typed it, without the namespace) the name is checked too.
    -- A statement that reads and a name that does not are two separate answers.
    match (req.getObjValAs? String "name").toOption with
    | none => return base
    | some short =>
      match customName e.env short with
      | .ok name => return base ++ [("name", Json.str (toString name)), ("written", Json.str (writtenName name))]
      | .error f => return base ++ [("nameProblem", f.toJson)]

/-- What `registerTheorem` answers with: the constant, how a line writes it, the face of
its card, and the game's theorems its proof is built from. -/
structure Registered where
  name : Name
  card : Json
  uses : Array Name

/-- Replays `script` on `statement` and, when the kernel accepts the proof, adds
it to the environment as `nameStr`.

With `rules` the replay runs under them, the way the proof was made: the cards in hand,
the tactic cards, the cards in the 「정돈」 slots. Without, it may use every card of the
content and the custom theorems registered before it, and nothing else. That is how
`start` brings saved theorems back: what was proved stays proved, whatever the player
has in the slots today. -/
def registerCore (eng : IO.Ref Engine) (nameStr statement : String) (script : List String)
    (rules : Option Rules := none) : IO (Except Failure Registered) := do
  let e ← eng.get
  let some short := customShort? (parseName nameStr)
    | return .error { kind := "name_invalid", message := "a custom theorem needs a name in `Garden.Custom`" }
  -- A new theorem comes with the rules it was proved under; `start` brings old ones back without.
  let name ← match customName e.env short (strict := rules.isSome) with
    | .error f => return .error f
    | .ok name => pure name
  -- A theorem that comes back without rules (`start`) may have been proved before the arrow
  -- in parentheses stayed in the goal. Its saved lines then name premises the proof no longer
  -- starts with, and it is replayed the old way, with every premise taken in.
  let kept := keptArrowsOf e.env statement
  let ways := if kept > 0 && rules.isNone then [kept, 0] else [kept]
  let rules := rules.getD { cards := some (e.contentCards ++ e.custom) }
  let replay (keep : Nat) : IO (Except Failure ProofState) := do
    let mut st ← match ← openState e.cfg e.env (.statement statement true (keep == 0)) rules with
      | .error f => return .error f
      | .ok st => pure st
    for line in script do
      match ← runStep e.cfg st line with
      | .error f => return .error f
      | .ok st' => st := st'
    unless st.goals.isEmpty do
      return .error { kind := "other", message := s!"the proof leaves {st.goals.length} goal(s) open" }
    return .ok st
  let mut done : Except Failure (ProofState × Nat) := .error { kind := "other", message := "no proof" }
  for keep in ways do
    match ← replay keep with
    | .ok st => done := .ok (st, keep); break
    -- The answer is the one of the first way: that is how the proof would be made today.
    | .error f => if keep == kept then done := .error f
  let (st, keep) ← match done with
    | .error f => return .error f
    | .ok r => pure r
  let add : MetaM (Option String × Array Name × Json) := do
    let (err, used) ← checkProof st.root (addAs := some name)
    if err.isSome then return (err, used, Json.null)
    return (none, used, ← cardFaceJson (← instantiateMVars (← st.root.getType)) keep)
  match ← runElab e.cfg "" st.core st.metaSt st.term add with
  | .error f => return .error f
  | .ok ((some err, _, _), _, _, _) => return .error { kind := "other", message := err }
  | .ok ((none, used, card), core, _, _) =>
    eng.modify fun e => { e with env := core.env, custom := e.custom ++ [name] }
    -- An older name that is also a card of another tree stays hidden there.
    let clashes := treeNamespaces.filter fun ns => ns != `MyNat && core.env.contains (Name.str ns short)
    hiddenCustom.modify (· ++ clashes.map (·, name))
    -- The game's own constants in the proof: the cards it is built from, and the plumbing of
    -- its tactics (`MyNat.induction`). The app keeps the ones that are cards.
    let theorems := used.filter fun c => isGameConstant core.env c && !baseConstants.contains c
    return .ok { name, card, uses := theorems }

def cmdRegisterTheorem (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  let some name := (req.getObjValAs? String "name").toOption
    | return other "registerTheorem needs `name`"
  let some statement := (req.getObjValAs? String "statement").toOption
    | return other "registerTheorem needs `statement`"
  let some script := (req.getObjValAs? (List String) "script").toOption
    | return other "registerTheorem needs `script`"
  -- The rules the proof was made under, as `openLevel` takes them.
  let asked : Rules := {
    cards := names? req "cards"
    tactics := (req.getObjValAs? (List String) "tactics").toOption
    tidy := names? req "tidy" }
  let rules := if asked.none? then none else some asked
  match ← registerCore eng name statement script rules with
  | .error f => return failJson f
  | .ok r =>
    return [("ok", true), ("name", Json.str (toString r.name)), ("written", Json.str (writtenName r.name)),
      ("card", r.card), ("uses", toJson (r.uses.map toString))]

def cmdStart (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  let e ← eng.get
  let some theirs := (req.getObjValAs? String "contentVersion").toOption
    | return other "start needs `contentVersion`"
  let some mine := e.cfg.contentVersion
    | return other "this server does not know its content version (--content-version or MANIFEST.json)"
  if mine != theirs then
    return other s!"content version mismatch: the server has {mine}, the app sent {theirs}"
  -- A second `start` begins again from the shipped content.
  eng.modify fun e => { e with env := e.baseEnv, custom := [] }
  hiddenCustom.set []
  let theorems := ((req.getObjVal? "customTheorems").toOption.bind (·.getArr?.toOption)).getD #[]
  let mut failed : Array Json := #[]
  for t in theorems do
    let name := (t.getObjValAs? String "name").toOption.getD ""
    let r ← match (t.getObjValAs? String "statement").toOption, (t.getObjValAs? (List String) "script").toOption with
      | some statement, some script => (·.map fun _ => ()) <$> registerCore eng name statement script
      | _, _ => pure (.error { kind := "other", message := "a custom theorem needs `name`, `statement` and `script`" })
    if let .error f := r then
      failed := failed.push <| Json.mkObj [("name", Json.str name), ("error", f.toJson)]
  return [("ok", true), ("lean", Json.str Lean.versionString), ("protocol", toJson protocolVersion),
    ("contentVersion", Json.str mine), ("failedTheorems", Json.arr failed)]

def cmdRelease (eng : IO.Ref Engine) (req : Json) : IO (List (String × Json)) := do
  match (req.getObjValAs? (Array Nat) "stateIds").toOption with
  | some ids => eng.modify fun e => { e with states := ids.foldl (·.erase ·) e.states }
  | none => eng.modify fun e => { e with states := {} }
  return [("ok", true), ("states", toJson (← eng.get).states.size)]

/-- Answers one request. The second component is `false` when the server should stop. -/
def handle (eng : IO.Ref Engine) (line : String) : IO (Json × Bool) := do
  let t0 ← nowUs
  let (fields, id, continue?) ← match Json.parse line with
    | .error err =>
      pure (other s!"bad request: {err}", Json.null, true)
    | .ok req =>
      let id := (req.getObjVal? "id").toOption.getD Json.null
      match (req.getObjValAs? String "cmd").toOption with
      | some "start" => pure (← cmdStart eng req, id, true)
      | some "openLevel" => pure (← cmdOpenLevel eng req, id, true)
      | some "runTactic" => pure (← cmdRunTactic eng req, id, true)
      | some "applicableCards" => pure (← cmdApplicableCards eng req, id, true)
      | some "checkStatement" => pure (← cmdCheckStatement eng req, id, true)
      | some "registerTheorem" => pure (← cmdRegisterTheorem eng req, id, true)
      | some "release" => pure (← cmdRelease eng req, id, true)
      | some "ping" => pure ([("ok", true)], id, true)
      | some "stats" =>
        pure ([("ok", true), ("states", toJson (← eng.get).states.size),
          ("heartbeats", toJson (← IO.getNumHeartbeats))], id, true)
      | some "modules" =>
        let names := (← eng.get).env.header.moduleNames.map toString
        pure ([("ok", true), ("modules", toJson names)], id, true)
      | some "shutdown" => pure ([("ok", true)], id, false)
      | _ => pure (other "unknown cmd", id, true)
  let us := (← nowUs) - t0
  return (Json.mkObj (("id", id) :: fields ++ [("us", toJson us)]), continue?)

/-! ## Starting up -/

private def parseArgs : List String → SearchPath → Config → Except String (SearchPath × Config)
  | [], sp, cfg => .ok (sp.reverse, cfg)
  | "--root" :: dir :: rest, sp, cfg => parseArgs rest (System.FilePath.mk dir :: sp) cfg
  | "--timeout-ms" :: n :: rest, sp, cfg => parseArgs rest sp { cfg with timeoutMs := n.toNat! }
  | "--heartbeats" :: n :: rest, sp, cfg => parseArgs rest sp { cfg with maxHeartbeats := n.toNat! }
  | "--tidy-heartbeats" :: n :: rest, sp, cfg => parseArgs rest sp { cfg with tidyHeartbeats := n.toNat! }
  | "--ir" :: mode :: rest, sp, cfg => parseArgs rest sp { cfg with ir := mode }
  | "--content-version" :: v :: rest, sp, cfg => parseArgs rest sp { cfg with contentVersion := some v }
  | arg :: _, _, _ => .error s!"unknown argument {arg}"

private partial def stripSlash (s : String) : String :=
  if s.length > 1 && s.endsWith "/" then stripSlash (s.dropEnd 1).toString else s

/-- Lists every module found under `roots` together with the files to load for it.

Lean would otherwise also read `.olean.server` and `.olean.private` for every module.
With this map it reads the public `.olean` only, plus the IR files chosen by `ir`
when they exist. This is what keeps the data shipped with the app small. -/
def scanArtifacts (roots : SearchPath) (ir : String) : IO (NameMap ImportArtifacts) := do
  let mut arts : NameMap ImportArtifacts := {}
  for root in roots do
    let root : System.FilePath := ⟨stripSlash root.toString⟩
    let rootStr := root.toString ++ "/"
    for f in ← root.walkDir do
      if f.extension != some "olean" then continue
      let some rel := (f.withExtension "").toString.dropPrefix? rootStr | continue
      let mod := rel.toString.splitOn "/" |>.foldl Name.mkStr Name.anonymous
      if arts.contains mod then continue
      let mut irFiles : Array System.FilePath := #[]
      let sig := f.withExtension "ir.sig"
      let body := f.withExtension "ir"
      if ir != "none" && (← sig.pathExists) then
        irFiles := irFiles.push sig
        if ir == "all" && (← body.pathExists) then
          irFiles := irFiles.push body
      arts := arts.insert mod (.ofArrays #[#[f], irFiles])
  return arts

/-- Loads the game environment the way the app does: the public part of
`Garden.Content` and what it imports, from the files under `roots`. -/
unsafe def loadEnv (roots : SearchPath) (ir : String) : IO Environment := do
  searchPathRef.set roots
  enableInitializersExecution
  let arts ← scanArtifacts roots ir
  let env ← importModules #[{ module := `Garden.Content }] {} (loadExts := true)
    (level := .exported) (arts := arts)
  return env.setMainModule `GardenSession

/-- The `contentVersion` that `tools/make_data.py` writes into `MANIFEST.json`
of the data bundle. The bundle is unpacked so that the manifest sits in a root
or one or two levels above it. -/
def manifestContentVersion (roots : SearchPath) : IO (Option String) := do
  for root in roots do
    for dir in [root, root / "..", root / ".." / ".."] do
      let file := dir / "MANIFEST.json"
      if ← file.pathExists then
        if let .ok json := Json.parse (← IO.FS.readFile file) then
          if let .ok v := json.getObjValAs? String "contentVersion" then return some v
  return none

/-- The server loop.

`garden-server --root <dir with .olean files> [--root <dir>…] [--ir none|sig|all]
[--timeout-ms N] [--heartbeats N] [--tidy-heartbeats N] [--content-version V]`

Requests are read from `stdin` and answers written to `stdout` (the process's own in `run`,
a pair of named pipes in `Embedded.lean`).

`defaultRoots` is used when no `--root` is given. `contentVersionOf` is asked for
the content version when neither `--content-version` nor a `MANIFEST.json` gives one. -/
unsafe def runOn (stdin stdout : IO.FS.Stream) (args : List String) (defaultRoots : IO SearchPath := pure [])
    (contentVersionOf : Environment → Config → IO (Option String) := fun _ _ => pure none) : IO UInt32 := do
  let t0 ← nowUs
  let say (j : Json) : IO Unit := do
    stdout.putStrLn j.compress
    stdout.flush
  let (roots, cfg) ← match parseArgs args [] {} with
    | .ok r => pure r
    | .error e => IO.eprintln e; return 2
  let roots ← if !roots.isEmpty then pure roots else
    try defaultRoots
    catch ex =>
      say <| Json.mkObj [("event", "fatal"), ("message", s!"no --root given and no default found: {ex}")]
      return 1
  if roots.isEmpty then
    IO.eprintln "garden-server: --root <dir> is required"
    return 2
  let env ← try loadEnv roots cfg.ir
    catch ex =>
      say <| Json.mkObj [("event", "fatal"), ("message", toString ex)]
      return 1
  let contentVersion ← match cfg.contentVersion with
    | some v => pure (some v)
    | none => match ← manifestContentVersion roots with
      | some v => pure (some v)
      | none => contentVersionOf env cfg
  let cfg := { cfg with contentVersion }
  let eng ← IO.mkRef ({ baseEnv := env, env, cfg, contentCards := contentCardsOf Garden.worlds } : Engine)
  say <| Json.mkObj [
    ("event", "ready"), ("lean", Lean.versionString),
    ("constants", toJson (env.constants.fold (fun n _ _ => n + 1) 0)),
    ("us", toJson ((← nowUs) - t0))]
  repeat
    let line ← stdin.getLine
    if line.isEmpty then break
    let line := line.trimAscii.toString
    if line.isEmpty then continue
    let (resp, continue?) ← handle eng line
    say resp
    if !continue? then break
  return 0

/-- The server loop on the process's stdin and stdout. -/
unsafe def run (args : List String) (defaultRoots : IO SearchPath := pure [])
    (contentVersionOf : Environment → Config → IO (Option String) := fun _ _ => pure none) : IO UInt32 := do
  runOn (← IO.getStdin) (← IO.getStdout) args defaultRoots contentVersionOf

unsafe def main (args : List String) : IO UInt32 := run args

end Garden.Server
