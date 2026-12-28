module

public import Garden.Game
public import Lean.Elab.Command
public meta import Lean.Elab.Command
public meta import Lean.Syntax

/-!
# The `Stage` command

Only used while the content is compiled. World files import this module
privately, so it (and `Lean`) is not among the files the app has to ship.
-/

public section

namespace Garden

declare_syntax_cat stageKind
syntax "theorem" : stageKind
syntax "practice" : stageKind
syntax "boss" : stageKind
syntax "challenge" : stageKind

/--
```
Stage "add.1" "0이 앞에 와도" theorem par: 4
  teaches: "귀납법 (induction)"
  tactics: ["induction"]
  cards: [add_zero]
  hints: "…" "…" "…"
  theorem zero_add (n : MyNat) : 0 + n = n := by
    induction n
    rw [add_zero]
    rw [add_succ]
    rw [ih]
```
declares `theorem zero_add` with that proof and `Garden.Stage.«add.1» : StageData`.
The theorem becomes a card when the stage is cleared, unless `no_card` stands before it.
`tidy_locked` (after `no_card`) switches 「정돈」 off in the stage.
A challenge stage says how hard it is right after its par: `challenge par: 6 difficulty: 2` (1 to 3; a board stage may have 4 or 5).
`use_nums: ["3"]` and `use_ops: ["^"]` (after those) add chips to the `use` card for this stage.
`opens: 1` (last) puts only that many leading variables of the statement on screen when the
stage opens; the rest stay in the goal behind `∀`. Without it every named one is on screen.
`tactics:` and `cards:` are what the stage hands out on entry.
Write one move per line: `export-content` replays the lines under the game rules and counts them.
-/
syntax (name := stageCmd) "Stage " str str stageKind " par: " num (" difficulty: " num)?
  " teaches: " str
  (" tactics: " "[" str,* "]")?
  (" cards: " "[" ident,* "]")?
  " hints: " str str str
  (" tidy_slots: " num)?
  (" unlocks: " "[" str,* "]")?
  (" no_card")?
  (" tidy_locked")?
  (" use_nums: " "[" str,* "]")?
  (" use_ops: " "[" str,* "]")?
  (" opens: " num)?
  "theorem " declId declSig " := " "by " tacticSeq : command

open Lean in
macro_rules
  | `(Stage $id:str $name:str $kind:stageKind par: $parN:num $[difficulty: $diff:num]?
        teaches: $teach:str
        $[tactics: [$tacs:str,*]]?
        $[cards: [$cds:ident,*]]?
        hints: $h1:str $h2:str $h3:str
        $[tidy_slots: $slots:num]?
        $[unlocks: [$unl:str,*]]?
        $[no_card%$noCard]?
        $[tidy_locked%$tidyLocked]?
        $[use_nums: [$useNums:str,*]]?
        $[use_ops: [$useOps:str,*]]?
        $[opens: $nOpen:num]?
        theorem $thm:declId $sig:declSig := by $seq:tacticSeq) => do
    let kindStr := match kind with
      | `(stageKind| theorem) => "theorem"
      | `(stageKind| practice) => "practice"
      | `(stageKind| boss) => "boss"
      | _ => "challenge"
    let steps : Array Syntax := seq.raw[0][0].getSepArgs
    let stepLits : Array (TSyntax `term) := steps.map fun s =>
      Syntax.mkStrLit ((s.reprint).getD "").trimAscii.toString
    let thmName := thm.raw[0].getId
    -- Cards and the theorem are written without the namespace the stage stands in.
    let ns := (← Macro.getCurrNamespace).toString ++ "."
    let cardLits : Array (TSyntax `term) := (cds.map (·.getElems)).getD #[] |>.map fun c =>
      Syntax.mkStrLit (ns ++ c.getId.toString)
    let tacLits : Array (TSyntax `term) := (tacs.map (·.getElems)).getD #[] |>.map fun t => ⟨t.raw⟩
    let unlLits : Array (TSyntax `term) := (unl.map (·.getElems)).getD #[] |>.map fun t => ⟨t.raw⟩
    let useNumLits : Array (TSyntax `term) := (useNums.map (·.getElems)).getD #[] |>.map fun t => ⟨t.raw⟩
    let useOpLits : Array (TSyntax `term) := (useOps.map (·.getElems)).getD #[] |>.map fun t => ⟨t.raw⟩
    let slotsLit : TSyntax `term := match slots with
      | some n => ⟨n.raw⟩
      | none => Syntax.mkNumLit "0"
    let diffLit : TSyntax `term := match diff with
      | some n => ⟨n.raw⟩
      | none => Syntax.mkNumLit "0"
    let opensLit : TSyntax `term ← match nOpen with
      | some n => `(some $n)
      | none => `(none)
    let defName := mkIdent (Name.mkStr `_root_.Garden.Stage id.getString)
    let rewardLit : TSyntax `term := if noCard.isNone then mkIdent ``true else mkIdent ``false
    let lockedLit : TSyntax `term := if tidyLocked.isNone then mkIdent ``false else mkIdent ``true
    `(theorem $thm $sig := by $seq
      def $defName : Garden.StageData where
        id := $id
        name := $name
        kind := $(Syntax.mkStrLit kindStr)
        par := $parN
        difficulty := $diffLit
        thm := $(Syntax.mkStrLit (ns ++ thmName.toString))
        teaches := $teach
        givenTactics := [$tacLits,*]
        givenCards := [$cardLits,*]
        hints := [$h1, $h2, $h3]
        solution := [$stepLits,*]
        rewardCard := $rewardLit
        tidySlots := $slotsLit
        unlocks := [$unlLits,*]
        tidyLocked := $lockedLit
        useNums := [$useNumLits,*]
        useOps := [$useOpLits,*]
        opens := $opensLit)

end Garden
