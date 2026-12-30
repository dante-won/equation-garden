import Lean
import Garden.Game

/-!
# Garden.Server.Types

The small types every part of the game server shares, and the two places where
text from the app turns into Lean data: names and syntax.
-/

open Lean

namespace Garden.Server

structure Config where
  /-- Limit for one tactic. Same unit as `set_option maxHeartbeats`.
  The moves of the game cost 0.05 to 0.15 in this unit (measured on the addition
  world), so 20000 leaves a wide margin and still ends a runaway tactic in about
  a second on a PC. -/
  maxHeartbeats : Nat := 20000
  /-- Limit for one 「정돈」 (`simp only`). Lower, because a set of cards that
  goes in circles should end at once. -/
  tidyHeartbeats : Nat := 2000
  /-- Wall-clock limit for one request. -/
  timeoutMs : Nat := 3000
  /-- Which IR files to load next to each `.olean`: `none`, `sig` (`.ir.sig`) or `all` (`.ir.sig` and `.ir`). -/
  ir : String := "all"
  /-- The version of the content this server was built with. `start` compares it
  with what the app sends. -/
  contentVersion : Option String := none

/-- An error as the protocol reports it. `kind` is one of `parse`, `unknown_name`,
`card_not_owned`, `tactic_locked`, `value_invalid`, `rewrite_no_match`, `mismatch`, `timeout`, `other`. -/
structure Failure where
  kind    : String
  message : String
  /-- Where the problem starts: a code point offset into the string the app sent. -/
  pos     : Option Nat := none
  /-- The card (full Lean name) or the tactic the error is about. -/
  name    : Option String := none

def Failure.toJson (f : Failure) : Json :=
  Json.mkObj <| [("kind", Json.str f.kind), ("message", Json.str f.message)]
    ++ (f.pos.map fun p => [("pos", Lean.toJson p)]).getD []
    ++ (f.name.map fun n => [("name", Json.str n)]).getD []

/-- What the player may use in one level. A field that is `none` is not checked. -/
structure Rules where
  /-- Theorem cards in hand. -/
  cards   : Option (List Name) := none
  /-- Tactic cards that are unlocked. -/
  tactics : Option (List String) := none
  /-- Cards equipped in 「정돈」. An empty list locks `simp only`. -/
  tidy    : Option (List Name) := none
  /-- What a value given with `use` may be built from besides the variables on screen.
  This is content (`WorldData.useNums`, `useOps`), not a rule the app sends: the
  server looks it up for the level and sends it to the app with every goal that
  asks for a value (`witness`). -/
  useNums : List String := Garden.defaultUseNums
  useOps  : List String := Garden.defaultUseOps
  /-- Only numbers in `useNums` may appear in a value. Off in play, where a typed
  line may name any number; on when `export-content` checks that a model proof
  can be made with the chips. -/
  useChipsOnly : Bool := false
  /-- The namespace that is open in the level: cards are written without it. Content
  (`WorldData.ns`), like the chips. A level that is not a stage is about the natural numbers. -/
  ns : Name := `MyNat
  /-- The type of the letters on screen (`WorldData.carrier`). -/
  carrier : Name := `MyNat
  /-- How many leading binders of a stage's statement are on screen when it opens
  (`StageData.opens`). Content, like the chips. `none`: every named one. -/
  opens : Option Nat := none

def Rules.none? (r : Rules) : Bool :=
  r.cards.isNone && r.tactics.isNone && r.tidy.isNone

/-- Whether the `use` card may be played under `r`. -/
def Rules.allowsUse (r : Rules) : Bool :=
  (r.tactics.map (·.contains "use")).getD true

/-- Whether the level has the `have` card. A level without a list of tactic cards has no
tray to draw chips in, so it does not count. -/
def Rules.allowsHave (r : Rules) : Bool :=
  (r.tactics.map (·.contains "have")).getD false

/-- Whether the level has the `set` card. As with `have`, a level without a list of tactic
cards does not count. -/
def Rules.allowsSet (r : Rules) : Bool :=
  (r.tactics.map (·.contains "set")).getD false

/-- The operation chips that go behind one value (`a⁻¹`, and `Aᶜ` for the events of the probability tree). -/
def postfixOps : List String := ["⁻¹", "ᶜ"]

/-- How an operation chip is written: a name goes in front of its value (`succ a`),
a symbol goes between two values (`a + b`), and a few symbols go behind one (`a⁻¹`). -/
def useOpKind (op : String) : String :=
  if postfixOps.contains op then "postfix"
  else if (op.front?.map fun c => c.isAlpha || c == '_').getD false then "prefix" else "infix"

/-- The content word for "the minus chip is also a sign". A level that lists it among its
operations has no chip of its own for it: its `-` chip gets the kind `sign`, so in an empty
slot it writes `-a` and behind a finished value it writes `a - b`. Only levels whose numbers
have negatives list it (the real number tree). -/
def signOp : String := "neg"

/-- The operation chips as the app gets them: `{text, kind}` in the order of the content. -/
def useOpChips (ops : List String) : Array Lean.Json :=
  (ops.filter (· != signOp)).toArray.map fun op =>
    let kind := if op == "-" && ops.contains signOp then "sign" else useOpKind op
    Lean.Json.mkObj [("text", Lean.Json.str op), ("kind", Lean.Json.str kind)]

/-- How Lean prints "there is an `x` such that …" with the few `Init` modules the app
ships: `Exists fun x => a * x = b`. The notation `∃ x, …` is in a module that is not
among them (it would double the data bundle), so the text is put right here. `fun x => …`
reaches as far as `∃ x, …` does, so the brackets around it stay right. -/
def showExists (s : String) : String := Id.run do
  let parts := s.splitOn "Exists fun "
  let mut out := parts.head!
  for p in parts.tail do
    out := out ++ match p.splitOn " => " with
      | x :: rest@(_ :: _) => "∃ " ++ x ++ ", " ++ " => ".intercalate rest
      | _ => "Exists fun " ++ p
  return out

/-- Reads a Lean name as the app writes it, e.g. `Garden.Custom.«내_덧셈_마법»`.
Dots inside `«»` do not split. -/
def parseName (s : String) : Name := Id.run do
  let mut parts : Array String := #[]
  let mut cur := ""
  let mut quoted := false
  for c in s.toList do
    if c == '«' then quoted := true
    else if c == '»' then quoted := false
    else if c == '.' && !quoted then
      parts := parts.push cur
      cur := ""
    else cur := cur.push c
  parts := parts.push cur
  return parts.foldl (fun n p => if p.isEmpty then n else Name.mkStr n p) Name.anonymous

/-- Byte position → code point offset, the unit `Failure.pos` uses. -/
def codepointOffset (s : String) (p : String.Pos.Raw) : Nat := Id.run do
  let mut chars := 0
  let mut bytes := 0
  for c in s.toList do
    if bytes >= p.byteIdx then break
    bytes := bytes + c.utf8Size
    chars := chars + 1
  return chars

/-- Parses `input` as one piece of syntax of category `cat` (`tactic` or `term`).
Like `Parser.runParserCategory`, but the error keeps its position. -/
def parseCategory (env : Environment) (cat : Name) (input : String) : Except Failure Syntax :=
  let p := Parser.andthenFn Parser.whitespace (Parser.categoryParserFnImpl cat)
  let ictx := Parser.mkInputContext input "<garden>"
  let s := p.run ictx { env, options := {} } (Parser.getTokenTable env) (Parser.mkParserState input)
  if !s.allErrors.isEmpty then
    let pos := (s.allErrors[0]?.map (·.1)).getD s.pos
    .error { kind := "parse", message := s.toErrorMsg ictx, pos := some (codepointOffset input pos) }
  else if ictx.atEnd s.pos then
    .ok s.stxStack.back
  else
    .error { kind := "parse", message := (s.mkError "end of input").toErrorMsg ictx,
             pos := some (codepointOffset input s.pos) }

end Garden.Server
