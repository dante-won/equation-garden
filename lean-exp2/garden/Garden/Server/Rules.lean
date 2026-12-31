import Lean
import Garden.Content
import Garden.Server.Types
import Garden.Tactic

/-!
# Garden.Server.Rules

The game rules, checked twice for every move.

* **Before the tactic runs** (`preCheck`) the line is looked at as syntax, together
  with the names and types on screen:
  the tactic card must be unlocked, a line holds one tactic, and every name in it
  must be a card in hand, a hypothesis on screen, or part of the number system.
  The value of `use` is held to a narrower grammar: variables, numerals and the
  operations of the level's chips.
  This is the check that gives the player a precise message.
* **After it ran** (`postCheck`) the constants of the proof term built so far are
  collected. Anything that is not a card in hand is rejected and the move is
  undone. This is the check that cannot be talked around: whatever syntax got
  through, `decide`, `Nat` lemmas, `noConfusion` and cards the player does not own
  all show up here.

The environment holds every theorem of every world together with its model proof,
so "not yet a card" has to be enforced here and not by Lean.
-/

open Lean Elab Meta

namespace Garden.Server

/-- Constants every proof may mention: the number type, its operations, and the
plumbing that `rfl`, `rw`, `simp only` and numerals leave behind. -/
def baseConstants : List Name := [
  ``MyNat, ``MyNat.zero, ``MyNat.succ, ``MyNat.add, ``MyNat.ofNat, ``MyNat.instOfNat, ``MyNat.instAdd,
  ``MyNat.sub, ``MyNat.instSub, ``HSub.hSub, ``instHSub, ``Sub.sub,
  ``MyNat.mul, ``MyNat.instMul, ``HMul.hMul, ``instHMul, ``Mul.mul,
  ``MyNat.pow, ``MyNat.instPow, ``HPow.hPow, ``instHPow, ``Pow.pow, ``HomogeneousPow.pow, ``instPowOfHomogeneousPow,
  ``OfNat.ofNat, ``HAdd.hAdd, ``instHAdd, ``Add.add, ``Nat, ``instOfNatNat,
  ``Eq, ``Eq.refl, ``Eq.mpr, ``Eq.mp, ``Eq.symm, ``Eq.trans, ``Eq.ndrec, ``Eq.rec,
  ``congrArg, ``congrFun, ``congr, ``id, ``rfl, ``letFun, ``of_eq_true, ``eq_self, ``True, ``True.intro,
  -- "there is a number such that …" and the definitions that unfold to it
  ``Exists, ``LE.le, ``MyNat.le, ``MyNat.instLE,
  -- "divides": the number theory world's "there is a number such that a * c = b"
  ``Dvd.dvd, ``MyNat.dvd, ``MyNat.instDvd, ``MyNat.Prime, ``MyNat.fact,
  -- "this or that": the statements of the inequality world
  ``Or, ``And, ``Iff,
  -- a `↔` card in `rw` (`propext` turns it into an equation of statements) and in `apply`
  -- (`c.mp` and `c.mpr`, its two arrows)
  ``propext, ``Iff.mp, ``Iff.mpr,
  -- `rfl` on `P ↔ P`, as on `a = a`
  ``Iff.rfl, ``Iff.refl,
  -- what the statements of the forest are written with: `a ≠ b` is `a = b → False`
  ``Ne, ``Not, ``False,
  -- the algebra tree: the elements of the group and what they are written with
  ``Grp.G, ``Grp.model, ``Grp.instMul, ``Grp.instInv, ``Grp.instOfNatOne, ``Inv.inv,
  ``Garden.GroupData, ``Garden.GroupData.carrier, ``Garden.GroupData.mul, ``Garden.GroupData.inv,
  ``Garden.GroupData.one,
  -- the map of the "닮은 꼴" world
  ``Grp.f, ``Grp.homModel, ``Garden.HomData, ``Garden.HomData.map,
  -- the ring of the algebra tree
  ``Rng.R, ``Rng.model, ``Rng.instAdd, ``Rng.instNeg, ``Rng.instSub, ``Rng.instMul,
  ``Rng.instOfNatZero, ``Rng.instOfNatOne, ``Rng.sub, ``Neg.neg, ``Rng.instInv,
  ``Garden.RingData, ``Garden.RingData.carrier, ``Garden.RingData.add, ``Garden.RingData.neg,
  ``Garden.RingData.zero, ``Garden.RingData.mul, ``Garden.RingData.one, ``Garden.RingData.inv,
  -- the vectors of the linear algebra tree and its two linear maps
  ``Rng.V, ``Rng.vecModel, ``Rng.instAddV, ``Rng.instNegV, ``Rng.instSubV, ``Rng.instOfNatZeroV, ``Rng.instHMulV,
  ``Rng.vsub, ``Rng.f, ``Rng.g, ``Garden.VecData, ``Garden.VecData.carrier, ``Garden.VecData.add,
  ``Garden.VecData.neg, ``Garden.VecData.zero, ``Garden.VecData.smul, ``Garden.VecData.f, ``Garden.VecData.g,
  -- the probability tree: events, their probabilities, and the expected value
  ``Rng.Ev, ``Rng.instInterEv, ``Rng.instUnionEv, ``Rng.instEmptyEv, ``Rng.ecompl, ``Rng.Ω, ``Rng.P, ``Rng.Pc,
  ``Rng.E, ``Rng.Var, ``Rng.Cov, ``EmptyCollection.emptyCollection,
  ``Garden.RingData.ev, ``Garden.RingData.einter, ``Garden.RingData.eunion, ``Garden.RingData.ecompl,
  ``Garden.RingData.enone, ``Garden.RingData.esure, ``Garden.RingData.P, ``Garden.RingData.Pc, ``Garden.RingData.E,
  -- the real number tree: the order, the absolute value and the half
  ``LT.lt, ``Rng.instLT, ``Rng.le, ``Rng.instLE, ``Rng.abs, ``Rng.half,
  ``Garden.RingData.lt, ``Garden.RingData.abs,
  -- the limit of the real number tree: a definition, opened by the card `lim_def`
  ``Rng.Lim, ``Rng.Cont, ``Rng.Der,
  -- the sets of the logic tree: what `∈`, `∩`, `∪`, `\`, `⊆` and `ᶜ` are made of
  ``Sets.Set, ``Sets.U, ``Sets.Set.Mem, ``Sets.instMembershipSet, ``Sets.Set.inter, ``Sets.instInterSet,
  ``Sets.Set.union, ``Sets.instUnionSet, ``Sets.Set.diff, ``Sets.instSDiffSet, ``Sets.Set.Subset,
  ``Sets.instHasSubsetSet, ``Sets.compl, ``Membership.mem, ``Inter.inter, ``Union.union, ``SDiff.sdiff,
  ``HasSubset.Subset,
  -- the functions of the logic tree
  ``Sets.f, ``Sets.g, ``Sets.F]

/-- Constants a tactic card brings with it. -/
def tacticConstants : String → List Name
  | "induction" => [``MyNat.induction]
  | "use" => [``Exists.intro]
  | "cases" => [``MyNat.cases_zero_succ]
  | "contradiction" => [``False.elim]
  | "obtain" => [``Exists.casesOn, ``Exists.rec]
  | "left" => [``Or.inl]
  | "right" => [``Or.inr]
  -- splitting a hypothesis that says "this or that"
  | "cases_or" => [``Or.casesOn, ``Or.rec]
  -- taking apart a hypothesis that says "this and that" or "this exactly when that"
  | "cases_and" => [``And.casesOn, ``And.rec, ``Iff.casesOn, ``Iff.rec]
  -- splitting a goal of those shapes
  | "constructor" => [``And.intro, ``Iff.intro]
  -- what `simp only` builds its rewriting proofs from
  | "tidy" => [``congrFun', ``eq_true, ``of_eq_true, ``eq_self, ``Eq.mpr_prop, ``implies_congr]
  | _ => []

/-- Every tactic card that brings constants. Used when the tactic cards are not restricted. -/
def allTacticConstants : List Name :=
  ["induction", "use", "cases", "contradiction", "obtain", "left", "right", "cases_or", "cases_and", "constructor", "tidy"].flatMap tacticConstants

/-- Whether `n` belongs to the game: declared in a `Garden` module, or registered
in this session as a custom theorem. -/
def isGameConstant (env : Environment) (n : Name) : Bool :=
  match env.getModuleIdxFor? n with
  | some idx => (env.header.moduleNames[idx.toNat]?.map (·.getRoot == `Garden)).getD false
  | none => env.contains n

/-! ## Reading a tactic line -/

private def tacticKinds (env : Environment) : Option Parser.SyntaxNodeKindSet :=
  ((Parser.parserExtension.getState env).categories.find? `tactic).map (·.kinds)

private def isTacticNode (kinds : Option Parser.SyntaxNodeKindSet) : Syntax → Bool
  | .node _ k _ => (kinds.map (·.contains k)).getD false
  | _ => false

partial def hasKind (ks : List SyntaxNodeKind) : Syntax → Bool
  | .node _ k args => ks.contains k || args.any (hasKind ks)
  | _ => false

/-- The keyword a tactic starts with: the first atom among its direct children.
For `t <;> s` that is `<;>`, not the keyword of `t`. -/
def keyword (stx : Syntax) : String :=
  match stx with
  | .node _ _ args =>
    (args.findSome? fun | .atom _ v => some v.trimAscii.toString | _ => none).getD "?"
  | .atom _ v => v.trimAscii.toString
  | _ => "?"

def isSimp (stx : Syntax) : Bool :=
  stx.getKind == ``Lean.Parser.Tactic.simp

/-- 「정돈」 is exactly `simp only [card, …]`: no configuration, no `*`, no `-card`,
no `at`, no discharger. -/
def isPlainSimpOnly (stx : Syntax) : Bool :=
  isSimp stx
    && (stx.getArgs.any fun a => a.getArgs.any fun | .atom _ v => v.trimAscii == "only" | _ => false)
    && !hasKind [``Lean.Parser.Tactic.simpStar, ``Lean.Parser.Tactic.simpErase,
                 ``Lean.Parser.Tactic.location, ``Lean.Parser.Tactic.discharger,
                 ``Lean.Parser.Tactic.posConfigItem, ``Lean.Parser.Tactic.negConfigItem,
                 ``Lean.Parser.Tactic.valConfigItem, ``Lean.Parser.Tactic.config] stx

/-- Whether the line works on a hypothesis: `rw [c] at h`, `nth_rw 2 [c] at h`. -/
def hasLocation (stx : Syntax) : Bool :=
  hasKind [``Lean.Parser.Tactic.location] stx

/-- Which tactic cards a line needs. `rw … at h` needs the `at` card next to `rw`:
changing a hypothesis is something the player learns in the forest. -/
def tacticCards (stx : Syntax) : List String :=
  if isSimp stx then ["tidy"]
  else if hasLocation stx then [keyword stx, "at"]
  else [keyword stx]

/-- The moves that name one thing: `exact h`, `apply c`, `apply c at h`. -/
def isNamingMove (stx : Syntax) : Bool :=
  let k := stx.getKind
  k == ``Lean.Parser.Tactic.exact || k == ``Lean.Parser.Tactic.apply || k == ``Garden.applyAt

def isHave (stx : Syntax) : Bool :=
  stx.getKind == ``Lean.Parser.Tactic.tacticHave__

/-- The one name of `cases x`: no `with`, no `using`, no pattern. -/
def casesBareName? (stx : Syntax) : Option Syntax :=
  if stx.getKind == ``Lean.Parser.Tactic.cases && stx[1].getSepArgs.size == 1
      && stx[1].getSepArgs[0]![1].isIdent && stx[2].isNone && stx[3].isNone then
    some stx[1].getSepArgs[0]![1]
  else none

/-- The name of the tactic as the player wrote it, for messages. -/
def tacticLabel (stx : Syntax) : String :=
  if isSimp stx then (if isPlainSimpOnly stx then "simp only" else "simp") else keyword stx

partial def countKind (k : SyntaxNodeKind) (stx : Syntax) : Nat :=
  match stx with
  | .node _ kind args => (if kind == k then 1 else 0) + args.foldl (fun n a => n + countKind k a) 0
  | _ => 0

/-- One tactic is one move. A rewrite with several rules is one move per rule. -/
def moveCount (stx : Syntax) : Nat :=
  let rules := countKind ``Lean.Parser.Tactic.rwRule stx
  if rules == 0 then 1 else rules

/-- The identifiers of a line, in order, each with the syntax it came from. -/
partial def identsWithRef : Syntax → Array (Name × Syntax)
  | stx@(.ident _ _ n _) => #[(n.eraseMacroScopes, stx)]
  | .node _ _ args => args.foldl (fun acc a => acc ++ identsWithRef a) #[]
  | _ => #[]

/-- Tactic nodes strictly below the root. -/
private partial def nestedTactics (kinds : Option Parser.SyntaxNodeKindSet) (root : Syntax) : Array Syntax :=
  let rec go (stx : Syntax) (acc : Array Syntax) : Array Syntax :=
    match stx with
    | .node _ _ args =>
      let acc := if isTacticNode kinds stx then acc.push stx else acc
      args.foldl (fun acc a => go a acc) acc
    | _ => acc
  root.getArgs.foldl (fun acc a => go a acc) #[]

private def posOf (input : String) (stx : Syntax) : Option Nat :=
  stx.getPos?.map (codepointOffset input)

private def shortName (n : Name) : String :=
  match n with
  | .str _ s => s
  | _ => toString n

/-! ## The value of `use` -/

/-- The rules of the level that proves `thm`, with what its world says filled in from the
content: the `use` chips of the world and the stage, the namespace that is open and the
type of the letters. A level that is not a stage keeps the defaults. -/
def Rules.withWorldOf (r : Rules) (thm : Name) : Rules := Id.run do
  for w in Garden.worlds do
    for st in w.stages do
      if parseName st.thm == thm then
        return { r with useNums := (w.useNums ++ st.useNums).eraseDups,
                        useOps := (w.useOps ++ st.useOps).eraseDups,
                        ns := parseName w.ns, carrier := parseName w.carrier,
                        opens := st.opens }
  return r

/-- The namespace a statement the player wrote is about, read off the types of its
variables (1.15). The greenhouse writes a letter of another kind with a binder in front
(`∀ (g : Grp.G), g * 1 = g`); every other letter is a natural number. Groups come first,
then rings, then sets, then propositions: a statement about the elements of a group that
also has a proposition in it is still about the group. -/
def statementNamespace (type : Expr) : Name := Id.run do
  let used := type.getUsedConstants
  if used.contains ``Grp.G then return `Grp
  if used.contains ``Rng.R || used.contains ``Rng.V || used.contains ``Rng.Ev then return `Rng
  if used.contains ``Sets.U || used.contains ``Sets.Set then return `Sets
  let rec props : Expr → Bool
    | .forallE _ d b _ => d.isProp || props b
    | .mdata _ e => props e
    | _ => false
  if props type then return `Logic
  return `MyNat

/-- The rules of a level about a statement the player wrote: the namespace of its kind of
letters is open, as in a stage of that kind ([`statementNamespace`]). -/
def Rules.withStatement (r : Rules) (type : Expr) : Rules :=
  let ns := statementNamespace type
  if ns == `MyNat then r else
  match Garden.worlds.find? fun w => parseName w.ns == ns with
  | some w => { r with useNums := w.useNums, useOps := w.useOps, ns, carrier := parseName w.carrier }
  | none => r

/-- The world a card comes from, read off its namespace (`Grp.mul_assoc` is a card of the
world whose namespace is `Grp`). Tactic cards and the cards players make belong to the
natural numbers. -/
def Rules.withWorldOfCard (r : Rules) (card : Name) : Rules :=
  match Garden.worlds.find? fun w => parseName w.ns == card.getPrefix with
  | some w => { r with useNums := w.useNums, useOps := w.useOps,
                       ns := parseName w.ns, carrier := parseName w.carrier }
  | none => r

def isUse (stx : Syntax) : Bool :=
  !isSimp stx && keyword stx == "use"

/-- Checks the value of `use value`: `none` when it is built only from variables on
screen, numerals, the operations in `rules.useOps` and parentheses, and otherwise
the first piece that is something else. A value is a number and nothing more, so
this is narrower than the name check below: no proofs (`by`, `fun`, `⟨⟩`), no
holes (`_`, `?_`), no cards, no hypotheses. Whether the value has the right type
is left to Lean. -/
partial def valueProblem (rules : Rules) (lctx : LocalContext) (stx : Syntax) : MetaM (Option Syntax) := do
  let infixOps := rules.useOps.filter (useOpKind · == "infix")
  let prefixOps := rules.useOps.filter fun op => useOpKind op == "prefix" && op != signOp
  let postfixOps := rules.useOps.filter (useOpKind · == "postfix")
  let rec go (stx : Syntax) : MetaM (Option Syntax) := do
    match stx with
    | .ident _ _ n _ =>
      let n := n.eraseMacroScopes
      match lctx.findFromUserName? n with
      | some ld => return if (← isProp ld.type) then some stx else none
      | none =>
        -- A name Lean does not know is left to Lean, which reports it as a typo.
        -- A named function of the level (`sin` in the calculus tree) is one of its number chips.
        return if (← resolveGlobalName n).isEmpty || rules.useNums.contains (toString n) then none else some stx
    | .node _ k args =>
      if k == numLitKind then
        match stx.isNatLit? with
        | some n => return if rules.useChipsOnly && !rules.useNums.contains (toString n) then some stx else none
        | none => return some stx
      if k == ``Lean.Parser.Term.paren && args.size == 3 then return ← go args[1]!
      -- `Aᶜ` is written the same for sets and for events, so with both notations open the
      -- parser hands back every reading. They are the same text: one of them is enough to check.
      if k == choiceKind && args.size > 0 then return ← go args[0]!
      -- `∅`, the event that never happens, is a number chip of the probability tree.
      if args.size == 1 then
        if let .atom _ a := args[0]! then
          if a.trimAscii.toString == "∅" && rules.useNums.contains "∅" then return none
      if k == ``Lean.Parser.Term.app && args.size == 2 then
        if let .ident _ _ f _ := args[0]! then
          if prefixOps.contains (toString f.eraseMacroScopes) && args[1]!.getNumArgs == 1 then
            return ← go args[1]![0]
        return some stx
      if args.size == 2 then
        if let .atom _ op := args[1]! then
          -- `ᶜ` is declared inside a namespace (`Rng.«term_ᶜ»`), `⁻¹` is not.
          if postfixOps.contains op.trimAscii.toString
              && (match k with | .str _ s => s == s!"term_{op.trimAscii}" | _ => false) then
            return ← go args[0]!
      -- `-a`: the minus chip in an empty slot, where the level says its minus is also a sign.
      if args.size == 2 && k == Name.mkSimple "term-_" && rules.useOps.contains signOp then
        return ← go args[1]!
      if args.size == 3 then
        if let .atom _ op := args[1]! then
          if infixOps.contains op.trimAscii.toString
              && k == Name.mkSimple s!"term_{op.trimAscii}_" then
            if let some bad ← go args[0]! then return some bad
            return ← go args[2]!
      return some stx
    | _ => return some stx
  go stx

/-! ## Before the tactic runs -/

/-- Checks one parsed line against `rules`. `none` means the line may run. -/
def preCheck (rules : Rules) (input : String) (stx : Syntax) (goal : MVarId) : MetaM (Option Failure) := do
  if rules.none? then return none
  let env ← getEnv
  let simp := isSimp stx
  let locked (s : Syntax) (message : String) : Failure :=
    { kind := "tactic_locked", message, name := some (tacticLabel s), pos := posOf input s }
  let lockedHere (s : Syntax) : Failure :=
    locked s s!"이 스테이지에서는 `{tacticLabel s}` 를 쓸 수 없습니다"
  -- 1. the tactic card
  if simp then
    if rules.tactics.isSome || rules.tidy.isSome then
      unless isPlainSimpOnly stx do return some (lockedHere stx)
    match rules.tidy, rules.tactics with
    | some [], _ => return some (lockedHere stx)
    | some _, _ => pure ()
    | none, some allowed => unless allowed.contains "tidy" do return some (lockedHere stx)
    | none, none => pure ()
  else if let some allowed := rules.tactics then
    for card in tacticCards stx do
      unless allowed.contains card do
        if card == "at" then
          return some { kind := "tactic_locked", message := "이 스테이지에서는 가정을 바꿔 쓸 수 없습니다 (`at`)",
                        name := some "at", pos := posOf input stx }
        return some (lockedHere stx)
  if rules.tactics.isSome then
    -- A line is one move, so it holds one tactic. Tactics inside `by`, after `<;>`
    -- or in the branches of `induction … with` would hide moves from the count.
    if let some inner := (nestedTactics (tacticKinds env) stx)[0]? then
      return some (locked inner "한 줄에는 택틱 하나만 쓸 수 있습니다")
    -- `exact`, `apply` and `apply … at` take one name: a hypothesis on screen or a card.
    -- A longer term (`exact h2 (h1 h)`, `exact h.symm`) would be several moves in one.
    -- The game's `have` is `have h := c x y …` and nothing else: no statement, no pattern.
    let havePieces := if isHave stx then Garden.haveParts? stx else none
    if isHave stx && havePieces.isNone then
      return some (locked stx "`have` 는 `have h := 카드 재료…` 꼴로만 씁니다 (예: have h3 := le_trans h1 h2)")
    if isNamingMove stx || isHave stx then
      let term := match havePieces with
        | some (_, c, _) => c
        | none => stx[1]
      -- `apply c.mp`, `apply c.mpr`: one of the two arrows of the `↔` card or hypothesis `c`.
      let term ← if isNamingMove stx then
          goal.withContext do pure (((← Garden.iffSide? term).map (·.1)).getD term)
        else pure term
      let known ← goal.withContext do
        if !term.isIdent then pure false
        else if ((← getLCtx).findFromUserName? term.getId).isSome then pure true
        else pure ((← resolveGlobalName term.getId).any (·.2.isEmpty))
      if !term.isIdent then
        return some (locked stx s!"`{tacticLabel stx}` 에는 가정이나 카드의 이름 하나만 씁니다")
      unless known do
        return some { kind := "unknown_name", message := s!"`{term.getId}` 이라는 가정이나 카드는 없습니다",
                      name := some (toString term.getId), pos := posOf input term }
      -- Not `Eq.symm` or `rfl` either: those are part of every proof but they are not cards.
      if let some owned := rules.cards then
        let isHyp ← goal.withContext do return ((← getLCtx).findFromUserName? term.getId).isSome
        let candidates := (← resolveGlobalName term.getId).map (·.1)
        unless isHyp || candidates.any owned.contains do
          let c := candidates.head!
          let message := if isGameConstant env c then s!"`{term.getId}` 카드를 아직 가지고 있지 않습니다"
            else s!"`{term.getId}` 은(는) 이 게임의 카드가 아닙니다"
          return some { kind := "card_not_owned", message, name := some (toString c), pos := posOf input term }
    -- What goes into the card: hypotheses on screen by name, and numbers held to the
    -- grammar of `use` (variables, numerals, the operation chips of the level).
    if let some (_, _, args) := havePieces then
      let bad ← goal.withContext do
        let lctx ← getLCtx
        for a in args do
          if (← Garden.hypArg? lctx a).isSome then continue
          if let some bad ← valueProblem rules lctx a then return some bad
        return none
      if let some bad := bad then
        let allowed := ", ".intercalate (rules.useOps.filter (· != signOp))
        return some { kind := "value_invalid", name := some "have", pos := posOf input bad
                      message := s!"카드에는 화면의 가정과, 화면의 문자와 숫자, {allowed} 로 만든 수만 넣을 수 있습니다" }
    -- `cases` splits one number, or a hypothesis that says "this or that". Lean's `cases`
    -- also takes other hypotheses apart (`cases h` with `h : a = b` substitutes, with
    -- `h : False` ends the goal); those are other moves.
    if stx.getKind == ``Lean.Parser.Tactic.cases then
      let type? ← goal.withContext do
        match casesBareName? stx with
        | some x =>
          match (← getLCtx).findFromUserName? x.getId with
          | some d => pure (some (← Garden.readShape d.type))
          | none => pure none
        | none => pure none
      -- Only the natural numbers come apart into `0` and a next number.
      let isNumber := (type?.map (·.isConstOf ``MyNat)).getD false
      let isOr := (type?.map (·.isAppOfArity ``Or 2)).getD false
      let isAnd := (type?.map fun t => t.isAppOfArity ``And 2 || t.isAppOfArity ``Iff 2).getD false
      if isOr then
        unless (rules.tactics.map (·.contains "cases_or")).getD true do
          return some { kind := "tactic_locked", message := "이 스테이지에서는 가정을 두 갈래로 가를 수 없습니다",
                        name := some "cases_or", pos := posOf input stx }
      else if isAnd then
        unless (rules.tactics.map (·.contains "cases_and")).getD true do
          return some { kind := "tactic_locked", message := "이 스테이지에서는 \"그리고\" 가정을 가를 수 없습니다",
                        name := some "cases_and", pos := posOf input stx }
      else unless isNumber do
        return some (locked stx "`cases` 는 수 하나를 0 일 때와 다음 수일 때로 나누거나, \"또는\" 가정을 두 갈래로, \"그리고\" 가정을 두 줄로 가릅니다")
    -- `left` and `right` choose a side of "this or that". Lean's own also pick a
    -- constructor of any other two-sided definition.
    if stx.getKind == ``Lean.Parser.Tactic.left || stx.getKind == ``Lean.Parser.Tactic.right then
      let isOr ← goal.withContext do
        return (← Garden.readShape (← goal.getType)).isAppOfArity ``Or 2
      unless isOr do
        return some { kind := "other", message := "지금 목표는 \"또는\"이 아니라서 고를 쪽이 없습니다",
                      name := some (tacticLabel stx), pos := posOf input stx }
    -- `constructor` splits "this and that" and "this exactly when that". Lean's own also
    -- picks the constructor of any other definition (`∃`, `≤`).
    if stx.getKind == ``Lean.Parser.Tactic.constructor then
      let splits ← goal.withContext do
        let t ← Garden.readShape (← goal.getType)
        return t.isAppOfArity ``And 2 || t.isAppOfArity ``Iff 2
      unless splits do
        return some { kind := "other", message := "지금 목표는 \"그리고\"가 아니라서 둘로 나눌 수 없습니다",
                      name := some "constructor", pos := posOf input stx }
    -- `intro` takes in one hypothesis at a time.
    if stx.getKind == ``Lean.Parser.Tactic.intro then
      let names := stx[1].getArgs
      if names.size > 1 || names.any (!·.isIdent) then
        return some (locked stx "`intro` 는 한 번에 가정 하나를 받습니다")
  -- 2. the value of `use`
  if isUse stx then
    let failure ← goal.withContext do
      let target ← instantiateMVars (← goal.getType)
      unless (← withReducibleAndInstances (whnf target)).isAppOfArity ``Exists 2 do
        return some { kind := "other", message := "지금 목표는 수를 내밀 곳이 없습니다",
                      name := some "use", pos := posOf input stx : Failure }
      match ← valueProblem rules (← getLCtx) stx[1] with
      | some bad =>
        let allowed := ", ".intercalate (rules.useOps.filter (· != signOp))
        return some { kind := "value_invalid", name := some "use", pos := posOf input bad
                      message := s!"값에는 화면의 문자와 숫자, {allowed} 만 쓸 수 있습니다" }
      | none => return none
    -- The value holds variables and operations only, so there is no card left to check.
    return failure
  -- 3. the names
  let tidyOnly : Option (List Name) := if simp then rules.tidy else none
  if rules.cards.isNone && tidyOnly.isNone then return none
  goal.withContext do
    let lctx ← getLCtx
    for (n, ref) in identsWithRef stx do
      if n.isAnonymous then continue
      if (lctx.findFromUserName? n).isSome then continue
      let candidates := (← resolveGlobalName n).map (·.1)
      -- Not a global name: a new variable (`succ d ih`) or a typo. Lean reports typos.
      if candidates.isEmpty then continue
      let inBase (c : Name) := baseConstants.contains c || allTacticConstants.contains c
      let ok ← match tidyOnly with
        | some equipped => pure (candidates.any fun c => equipped.contains c || (inBase c && !isGameTheorem env c))
        | none => pure (candidates.any fun c => inBase c || (rules.cards.getD []).contains c)
      unless ok do
        let c := candidates.head!
        let message :=
          if tidyOnly.isSome && (rules.cards.map (·.contains c)).getD true then
            s!"`{n}` 카드는 「정돈」에 장착되어 있지 않습니다"
          else if isGameConstant env c then s!"`{n}` 카드를 아직 가지고 있지 않습니다"
          else s!"`{n}` 은(는) 이 게임의 카드가 아닙니다"
        return some { kind := "card_not_owned", message, name := some (toString c), pos := posOf input ref }
    return none
where
  isGameTheorem (env : Environment) (c : Name) : Bool :=
    match env.find? c with
    | some (.thmInfo _) => true
    | _ => false

/-- Induction on a number an induction hypothesis already speaks about.

Lean allows it: it takes the hypothesis into the statement being proved, so the
new hypothesis is "old hypothesis → old goal" and the old one stays on as a
hidden `ih✝`. Doing that again on the new `k` roughly doubles the hidden
hypotheses every time. On `add.1` the tenth round answers with 6 MB after ten
seconds, and the limits of one tactic do not help, because the time goes into
writing the state out. It never helps in the game, so the move is refused with
a hint to use `ih`.

Hypotheses of the level itself (`h : a + n = b + n`) are not induction
hypotheses, and induction with those in hand goes on as before.

`opening` holds the variables the level opened with. Those are never refused: in
`a + b = b + a` after `induction b` the hypothesis `ih : a + k = k + a` speaks about
`a`, yet `induction a` is an induction on a new variable. It happens once per
variable, so it does not grow without end; the `k` it brings in is refused again. -/
def repeatedInduction? (opening : Array FVarId) (input : String) (stx : Syntax) (goal : MVarId) :
    MetaM (Option Failure) := do
  unless stx.getKind == ``Lean.Parser.Tactic.induction do return none
  goal.withContext do
    let lctx ← getLCtx
    for (n, ref) in identsWithRef stx[1] do
      let some x := lctx.findFromUserName? n | continue
      if opening.contains x.fvarId then continue
      for ld in lctx do
        -- `ih`, or an older one that got a number (`ih2`, see `renameHidden`).
        let isIh := match ld.userName.eraseMacroScopes with
          | .str .anonymous s => s == "ih" || (s.startsWith "ih" && (s.drop 2).toNat?.isSome)
          | _ => false
        if ld.isImplementationDetail || !isIh then continue
        if (← instantiateMVars ld.type).containsFVar x.fvarId then
          return some { kind := "other", pos := posOf input ref, name := some "induction"
                        message := s!"`{n}` 에는 이미 귀납법을 쓰는 중입니다. 가정 `{ld.userName.eraseMacroScopes}` 를 쓰세요" }
    return none

/-! ## After the tactic ran -/

/-- Every constant in the proof built so far. Goals that are still open are holes
in it. Parts that Lean has only assigned "delayed" (the branches of `induction`)
are followed too, so a move is judged when it is made and not when the level ends. -/
partial def proofConstants (root : MVarId) : MetaM (Array Name) := do
  let rec visit (e : Expr) (seen : Std.HashSet MVarId) (acc : Array Name) :
      MetaM (Std.HashSet MVarId × Array Name) := do
    let e ← instantiateMVars e
    let mut acc := acc
    for c in e.getUsedConstants do
      unless acc.contains c do acc := acc.push c
    let mut seen := seen
    for m in (e.collectMVars {}).result do
      if seen.contains m then continue
      seen := seen.insert m
      if let some d ← getDelayedMVarAssignment? m then
        (seen, acc) ← visit (mkMVar d.mvarIdPending) seen acc
    return (seen, acc)
  return (← visit (mkMVar root) {} #[]).2

/-- Checks the proof built so far against the cards in hand. `none` means the move stands. -/
def postCheck (rules : Rules) (root : MVarId) : MetaM (Option Failure) := do
  let some owned := rules.cards | return none
  let env ← getEnv
  let fromTactics := match rules.tactics with
    | some ts => (if (rules.tidy.getD []).isEmpty then ts else "tidy" :: ts).flatMap tacticConstants
    | none => allTacticConstants
  let used ← proofConstants root
  -- `sorry` is not a way around the cards: the level then ends with `proofOk:false`.
  -- It is left to that report, which names the reason.
  if used.contains ``sorryAx then return none
  for c in used do
    if baseConstants.contains c || owned.contains c || fromTactics.contains c then continue
    let message :=
      if isGameConstant env c then s!"`{shortName c}` 카드를 아직 가지고 있지 않습니다"
      else s!"증명에 게임 밖의 `{c}` 이(가) 들어갔습니다"
    return some { kind := "card_not_owned", message, name := some (toString c) }
  return none

end Garden.Server
