import Lean
import Garden.Content
import Garden.Server

/-!
# Garden.Catalog

Turns the stages written with `Stage` into the catalog the app reads
(`worlds.json`), and checks every stage on the way:

* the model proof is replayed line by line through the same code path the server
  uses for `runTactic`, in an environment loaded the way the server loads it;
* each line runs under the rules of `Garden.Server.Rules`, with the tactic cards
  and theorem cards the player owns at that point of the main line;
* the finished proof must pass the kernel;
* the number of moves must equal `par`.

This module imports `Lean`, so it is compiled into executables only. It is not
part of the data the app ships.
-/

open Lean Elab Meta

namespace Garden.Catalog

open Garden.Server (runElab openState runStep checkProof goalJson parseName parseCategory moveCount Rules ppShown)

/-- What the player holds when a stage starts, after its own hand-outs. -/
structure Hand where
  tactics : List String := []
  cards : List String := []

structure Checked where
  stage : StageData
  world : String
  hand : Hand
  statement : String
  goal : Json
  moves : Nat
  /-- Constants of the finished proof. -/
  uses : Array Name
  problems : List String

/-- The statement of a card and whether it is an equation (`Server.cardStatementOf`). -/
def cardStatement (n : Name) : MetaM (String × Bool) := do
  Server.cardStatementOf (← getConstInfo n).type

/-- The `have` slots of a card (`Server.cardSlotsOf`). -/
def cardSlots (n : Name) : MetaM (List String × List String) := do
  Server.cardSlotsOf (← getConstInfo n).type

/-- Replays one stage through the server, under the rules the app will send for it:
the tactic cards and theorem cards in `hand`. A line the server rejects
(`tactic_locked`, `card_not_owned`, a Lean error) is a problem of the stage. -/
def checkStage (env : Environment) (cfg : Server.Config) (world : String) (st : StageData) (hand : Hand) :
    IO Checked := do
  let thm := parseName st.thm
  let fail (msg : String) : Checked :=
    { stage := st, world, hand, statement := "", goal := Json.null, moves := 0, uses := #[], problems := [msg] }
  unless env.contains thm do
    return fail s!"theorem {thm} is not in the environment"
  -- `useChipsOnly`: a model proof may only give values the chips of the stage can build.
  let rules : Rules := ({ cards := some (hand.cards.map parseName), tactics := some hand.tactics,
                          useChipsOnly := true } : Rules).withWorldOf thm
  let .ok st0 ← openState cfg env (.thm thm) rules
    | return fail "could not open the goal"
  let described ← runElab cfg "" st0.core st0.metaSt st0.term (ns := rules.ns) do
    let statement := (← ppShown (← getConstInfo thm).type)
    let goal ← goalJson st0.goals.head!
    return (statement, goal)
  let .ok ((statement, goal), _, _, _) := described
    | return fail "could not describe the goal"
  let mut cur := st0
  let mut moves := 0
  let mut problems : List String := []
  for line in st.solution do
    if cur.goals.isEmpty then
      problems := problems ++ [s!"`{line}`: no goals left"]
      break
    match ← runStep cfg cur line with
    | .error f =>
      problems := problems ++ [s!"`{line}` failed ({f.kind}): {f.message}"]
      break
    | .ok next =>
      -- The game's `rw` only rewrites: the player closes the goal with `rfl`.
      if (line.startsWith "rw " || line.startsWith "nth_rw ") && next.goals.length < cur.goals.length then
        problems := problems ++ [s!"`{line}` closed a goal; the game's rw must leave it for rfl"]
      -- The game's `use` only puts the value in: the claim about it stays as the goal.
      if line.startsWith "use " && next.goals.length < cur.goals.length then
        problems := problems ++ [s!"`{line}` closed a goal; the game's use must leave the claim open"]
      cur := next
      moves := moves + (match parseCategory env `tactic line with
        | .ok stx => moveCount stx
        | .error _ => 1)
  let mut uses : Array Name := #[]
  if problems.isEmpty then
    if !cur.goals.isEmpty then
      problems := problems ++ [s!"the model proof leaves {cur.goals.length} goal(s) open"]
    else
      match ← runElab cfg "" cur.core cur.metaSt cur.term (checkProof cur.root) with
      | .error f => problems := problems ++ [s!"kernel check failed: {f.message}"]
      | .ok ((some err, _), _, _, _) => problems := problems ++ [s!"kernel check failed: {err}"]
      | .ok ((none, used), _, _, _) => uses := used
  if problems.isEmpty && moves != st.par then
    problems := problems ++ [s!"the model proof takes {moves} moves but par is {st.par}"]
  if st.hints.length != 3 || st.hints.any (·.isEmpty) then
    problems := problems ++ ["a stage needs three hints"]
  if st.kind == "challenge" && (st.difficulty < 1 || st.difficulty > 5) then
    problems := problems ++ ["a challenge stage needs `difficulty: 1`, `2` or `3` after its par (a board stage may have 4 or 5)"]
  if st.kind != "challenge" && st.difficulty != 0 then
    problems := problems ++ ["only a challenge stage has a difficulty"]
  return { stage := st, world, hand, statement, goal, moves, uses, problems }

/-- Statements the game's `rfl` must not close, with the tactics to try on them.
If any of these goes through, early stages can be skipped in one move. -/
def rflGuards : List (String × List String) := [
  ("∀ (a : MyNat), a + 0 = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), 0 + a = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : MyNat), a + succ b = succ (a + b)", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(1 : MyNat) = succ 0", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(2 : MyNat) = succ 1", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("succ (succ 0) = succ 1", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(1 : MyNat) + 1 = 2", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(2 : MyNat) + 2 = 4", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a * 0 = 0", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : MyNat), a * succ b = a * b + a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a * 1 = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(2 : MyNat) * 2 = 4", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a ^ 0 = 1", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : MyNat), a ^ succ b = a ^ b * a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a ^ 1 = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(2 : MyNat) ^ 2 = 4", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a - 0 = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : MyNat), a - succ b = a - b - 1", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), succ a - 1 = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(0 : MyNat) - 1 = 0", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("(3 : MyNat) - 1 = 2", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a - a = 0", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : MyNat), a ≤ a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : MyNat), a ≤ a + b", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  -- the group: nothing is known about it but the rule cards
  ("∀ (a b c : Grp.G), a * b * c = a * (b * c)", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : Grp.G), 1 * a = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : Grp.G), a * 1 = a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : Grp.G), a⁻¹ * a = 1", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a : Grp.G), a * a⁻¹ = 1", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : Grp.G), a * b = b * a", ["rfl", "with_reducible rfl", "exact rfl", "decide"]),
  ("∀ (a b : Grp.G), a = b", ["rfl", "with_reducible rfl", "exact rfl", "decide"])]

/-- Returns one line per guard that failed to hold. The guards run without level
rules, so what stops these tactics is the content itself and not a rule check. -/
def checkRflGuards (env : Environment) (cfg : Server.Config) : IO (List String) := do
  let mut bad : List String := []
  for (statement, tactics) in rflGuards do
    let .ok st ← openState cfg env (.statement statement false false)
      | bad := bad ++ [s!"rfl guard `{statement}` does not elaborate"]
    for tac in tactics do
      match ← runStep cfg st tac with
      | .error f =>
        if f.kind == "parse" then bad := bad ++ [s!"rfl guard tactic `{tac}` does not parse"]
      | .ok next =>
        if next.goals.isEmpty then bad := bad ++ [s!"`{tac}` closes `{statement}`"]
  return bad

/-! ## worlds.json -/

private def strs (l : List String) : Json := Json.arr (l.toArray.map Json.str)

/-- The catalog shows hypotheses as text. The trees are for the proof screen and
come from the server when a level is opened. -/
private def plainHyps : Json → Json
  | .arr hs => Json.arr <| hs.map fun h => Json.mkObj [
      ("name", (h.getObjVal? "name").toOption.getD ""),
      ("type", (h.getObjVal? "type").toOption.getD "")]
  | j => j

def stageJson (c : Checked) : Json :=
  let st := c.stage
  let goal := match c.goal with
    | .obj _ => Json.mkObj [
        ("hyps", plainHyps ((c.goal.getObjVal? "hyps").toOption.getD (Json.arr #[]))),
        ("target", (c.goal.getObjVal? "target").toOption.getD "")]
    | _ => Json.mkObj [("hyps", Json.arr #[]), ("target", "")]
  Json.mkObj [
    ("id", st.id), ("world", c.world), ("name", st.name), ("kind", st.kind),
    ("theorem", st.thm), ("statement", c.statement), ("goal", goal),
    ("par", st.par), ("difficulty", st.difficulty), ("teaches", st.teaches), ("hints", strs st.hints),
    ("given", Json.mkObj [("cards", strs st.givenCards), ("tactics", strs st.givenTactics)]),
    ("tactics", strs c.hand.tactics), ("cards", strs c.hand.cards),
    ("tidyLocked", st.tidyLocked),
    ("solution", strs st.solution),
    ("reward", Json.mkObj [
      ("cards", strs (if st.rewardCard then [st.thm] else [])),
      ("tidySlots", st.tidySlots),
      ("worlds", strs st.unlocks)])]

def worldJson (w : WorldData) : Json :=
  Json.mkObj [
    ("id", w.id), ("name", w.name), ("tree", w.tree), ("board", w.board), ("requires", strs w.requires),
    ("seedCards", strs (w.stages.flatMap (·.givenCards)).eraseDups),
    ("stages", strs (w.stages.map (·.id)))]

/-- A card's page in the card dictionary: a plain explanation and one worked example.
The example is a goal (with an optional hypothesis `h`), the move, and the goal after
it (`""` when the move ends the proof; several goals are joined with ` / `).
`export-content` plays every example through the server and checks the result. -/
structure CardPage where
  about : String
  hyp : String := ""
  /-- A second hypothesis, called `h2`, for the cards that take two (`have h3 := le_trans h h2`). -/
  hyp2 : String := ""
  /-- A third hypothesis, called `h3`, for the cards that take three (`have h4 := lim_add h h2 h3`). -/
  hyp3 : String := ""
  /-- How `hyp` is shown on the page, when it has to be written for the reader of the
  server in another way (the server reads no `∃`: `Exists fun q => …`). -/
  hypShown : String := ""
  before : String
  tactic : String
  after : String
  /-- What the hypothesis `h` says after the move, for the moves that work on a
  hypothesis (`rw … at h`, `apply … at h`) or bring one in (`intro`). `""` when
  the example is about the goal only. -/
  hypAfter : String := ""
  /-- The name of the hypothesis `hypAfter` is about, when the move gives it a new one
  (`obtain h` leaves `he`). -/
  hypAfterName : String := "h"
  /-- The numbers on screen in the example. `obtain` names its new number after the
  first letter that is not there, so its page keeps `c` free. -/
  vars : List String := ["a", "b", "c", "d", "n"]
  /-- The binders the example is read under, when the letters are not all numbers of the
  world (`(A B C : Set U) (x : U)` in the set world). `vars` then only counts them. -/
  binders : String := ""

/-- Every card in the game has a page. Rule cards (kind `seed`) and tactic cards say
in `about` what they are; theorem cards say it in plain words. -/
def cardPages : List (String × CardPage) := [
  ("rfl", { about := "양변이 일치할 때 증명을 끝냅니다. 모양이 다르면 같은 값이어도 통과하지 않습니다. 그럴 때는 rw로 먼저 모양을 맞추세요.",
            before := "a + b = a + b", tactic := "rfl", after := "" }),
  ("rw", { about := "등식 카드나 가정을 끼워, 목표에서 등식 왼쪽 모양을 오른쪽 모양으로 바꿔 씁니다. ←를 켜면 거꾸로 바꿉니다. 바꾸기만 하고 끝내지는 않으니, 양변이 같아지면 rfl로 닫으세요.",
           hyp := "a = b", before := "a + c = b + c", tactic := "rw [h]", after := "b + c = b + c" }),
  ("nth_rw", { about := "rw처럼 바꿔 쓰지만, 맞는 자리가 여러 곳일 때 그중 한 곳만 바꿉니다. rw 카드에 등식을 넣고 빛나는 자리 하나를 탭하면 됩니다. 직접 칠 때는 몇 번째 자리인지 숫자로 씁니다.",
               before := "(2 : MyNat) + 2 = 4", tactic := "nth_rw 2 [two_eq_succ_one]", after := "2 + succ 1 = 4" }),
  ("induction", { about := "수 하나를 골라 0일 때와 다음 수(succ k)일 때로 나눠 증명합니다. 두 번째 목표에서는 k일 때 이미 성립한다는 가정 ih를 쓸 수 있습니다.",
                  before := "0 + n = n", tactic := "induction n", after := "0 + 0 = 0 / 0 + succ k = succ k" }),
  ("use", { about := "'어떤 수가 있다'는 목표에 그 수를 직접 내놓습니다. a ≤ b 는 'a에 어떤 수를 더하면 b가 된다'는 뜻이라, 더할 수를 내놓으면 등식 하나가 남습니다. 틀린 수도 받아 주지만 그러면 맞출 수 없는 식이 남습니다.",
            before := "a ≤ a + b", tactic := "use b", after := "a + b = a + b" }),
  ("tidy", { about := "장착한 정리를 모두 써서 식을 한 번에 정리합니다. 손으로 하던 바꿔 쓰기를 대신해 줍니다.",
             before := "a + 0 + (0 + b) = a + b", tactic := "simp only [add_zero, zero_add]", after := "" }),
  ("exact", { about := "가정이나 카드가 목표와 일치할 때, 그것을 내밀어 증명을 끝냅니다. 모양이 조금이라도 다르면 통과하지 않습니다. 그럴 때는 목표나 가정을 먼저 같은 모양으로 맞추세요.",
              hyp := "a + b = c", before := "a + b = c", tactic := "exact h", after := "" }),
  ("at", { about := "rw를 목표가 아니라 가정에 씁니다. rw에 카드를 끼우고 대상을 가정으로 고르면 그 가정이 바뀝니다. 목표에 고칠 곳이 없을 때 가정 쪽을 다듬습니다.",
           hyp := "a + 0 = b", before := "a = b", tactic := "rw [add_zero] at h", after := "a = b", hypAfter := "a = b" }),
  ("intro", { about := "목표가 \"…이면 …이다\"(→) 모양일 때, 화살표의 왼쪽을 가정 h로 받아 둡니다. 그러면 오른쪽만 목표로 남습니다. ≠도 \"같다고 치면 모순이다\"는 화살표라서 받을 수 있고, 그때 남는 목표는 False(거짓)입니다.",
              before := "a = b → a + 0 = b", tactic := "intro", after := "a + 0 = b", hypAfter := "a = b" }),
  ("apply", { about := "화살표(→) 모양의 카드나 가정을 씁니다. 가정에 대면 그 가정이 화살표의 오른쪽으로 바뀌고(앞으로 한 칸), 목표에 대면 목표가 화살표의 왼쪽으로 바뀝니다(뒤로 한 칸).",
              hyp := "succ a = succ b", before := "a = b", tactic := "apply succ_inj at h", after := "a = b", hypAfter := "a = b" }),
  ("MyNat.succ_inj", { about := "수의 규칙: 다음 수가 같으면 원래 수도 같습니다. 양변의 succ를 한 겹 벗겨 주는 화살표 카드입니다. 수의 생김새에서 나오는 사실이라 증명하지 않고 받아들입니다.",
                       before := "a = b", tactic := "apply succ_inj", after := "succ a = succ b" }),
  ("MyNat.zero_ne_succ", { about := "수의 규칙: 0은 어떤 수의 다음 수도 아닙니다. 가정이 0 = succ a 모양이면 이 카드에 넣어 False(거짓)로 바꿀 수 있습니다. succ_ne_zero와 같은 규칙을 좌우만 뒤집어 적은 것이라, 가정의 모양에 맞는 쪽을 쓰면 됩니다. 수의 생김새에서 나오는 사실이라 증명하지 않고 받아들입니다.",
                                            hyp := "0 = succ a", before := "False", tactic := "apply zero_ne_succ at h", after := "False", hypAfter := "False" }),
  ("MyNat.zero_ne_one", { about := "0과 1은 다릅니다. 목표가 0 ≠ 1이면 이 카드를 대서 바로 끝냅니다. ≠ 카드는 \"같다고 치면 모순이다\"는 화살표이기도 해서, 0 = 1이라는 가정을 넣으면 False(거짓)가 됩니다.",
                          before := "(0 : MyNat) ≠ 1", tactic := "apply zero_ne_one", after := "" }),
  ("MyNat.ne_succ_self", { about := "어떤 수도 자기 다음 수와는 다릅니다. 2 = 3 같은 가정을 False(거짓)로 바꾸는 데 씁니다.",
                           before := "a ≠ succ a", tactic := "apply ne_succ_self", after := "" }),
  ("contradiction", { about := "가정 가운데 False(거짓)가 있으면 목표가 무엇이든 증명을 끝냅니다. 있을 수 없는 일을 가정했다면 그 뒤는 무엇이든 따라 나오기 때문입니다. 모순인 가정은 먼저 규칙 카드에 넣어 False로 바꾸세요.",
                      hyp := "False", before := "(0 : MyNat) = 1", tactic := "contradiction", after := "" }),
  ("cases", { about := "수 하나를 골라 0일 때와 다음 수(succ d)일 때, 두 경우로 나눠 증명합니다. 그 수가 들어 있는 가정도 따라 바뀝니다. 경우마다 답이 달라지는 목표(…이거나 …이다)는 먼저 이 카드로 나눠 보세요. induction과 달리 귀납 가정은 없습니다.",
              hyp := "a + b = 0", before := "b = 0", tactic := "cases b", after := "0 = 0 / succ d = 0", hypAfter := "a + 0 = 0" }),
  ("MyNat.succ_ne_zero", { about := "수의 규칙: 어떤 수의 다음 수도 0이 아닙니다. 가정이 succ a = 0 모양이면 이 카드에 넣어 False(거짓)로 바꿀 수 있습니다. zero_ne_succ와 같은 규칙을 좌우만 뒤집어 적은 것이라, 가정의 모양에 맞는 쪽을 쓰면 됩니다. 수의 생김새에서 나오는 사실이라 증명하지 않고 받아들입니다.",
                                            hyp := "succ a = 0", before := "a = b", tactic := "apply succ_ne_zero at h", after := "a = b", hypAfter := "False" }),
  ("MyNat.eq_zero_of_add_eq_zero", { about := "두 수를 더해 0이면 앞의 수는 0입니다. 가정 a + b = 0을 넣으면 a = 0이 나오는 화살표 카드입니다.",
                                            hyp := "a + b = 0", before := "a = 0", tactic := "apply eq_zero_of_add_eq_zero at h", after := "a = 0", hypAfter := "a = 0" }),
  ("MyNat.add_right_cancel", { about := "지우개: 등식의 양변 끝에 같은 수가 더해져 있으면 지울 수 있습니다. 가정 a + n = b + n을 넣으면 a = b가 나옵니다. 양변의 맨 뒤가 글자 그대로 같아야 하니, 필요하면 add_comm으로 자리를 먼저 맞추세요.",
                                            hyp := "a + n = b + n", before := "a = b", tactic := "apply add_right_cancel at h", after := "a = b", hypAfter := "a = b" }),
  ("MyNat.add_left_cancel", { about := "지우개: 등식의 양변이 같은 수로 시작하면 그 수를 지울 수 있습니다. 가정 n + a = n + b를 넣으면 a = b가 나옵니다. add_right_cancel의 짝입니다.",
                                            hyp := "n + a = n + b", before := "a = b", tactic := "apply add_left_cancel at h", after := "a = b", hypAfter := "a = b" }),
  ("MyNat.add_right_eq_self", { about := "어떤 수에 더했는데 그대로라면, 더한 수는 0입니다. 가정 a + b = a를 넣으면 b = 0이 나옵니다.",
                                            hyp := "a + b = a", before := "b = 0", tactic := "apply add_right_eq_self at h", after := "b = 0", hypAfter := "b = 0" }),
  ("obtain", { about := "\"어떤 수가 있다\"는 가정에서 그 수를 꺼냅니다. a ≤ b 는 'a에 어떤 수를 더하면 b가 된다'는 뜻이라, 펼치면 더한 수와 등식 하나가 나옵니다. 새 수의 이름은 화면에 없는 첫 글자(c, d, e, …)로, 등식의 이름은 거기에 h를 붙여 게임이 정합니다.",
               hyp := "a ≤ b", before := "a ≤ succ b", tactic := "obtain h", after := "a ≤ succ b", hypAfter := "a + c = b", hypAfterName := "hc", vars := ["a", "b"] }),
  ("left", { about := "목표가 \"…이거나 …이다\"(∨) 모양일 때 왼쪽을 증명하겠다고 고릅니다. 둘 중 하나만 증명하면 되니, 고르기 전에 어느 쪽이 참인지 먼저 보세요. 틀린 쪽을 골랐다면 되돌리면 됩니다.",
             before := "a = a ∨ a = succ a", tactic := "left", after := "a = a" }),
  ("right", { about := "목표가 \"…이거나 …이다\"(∨) 모양일 때 오른쪽을 증명하겠다고 고릅니다. left의 짝입니다.",
              before := "a = succ a ∨ a = a", tactic := "right", after := "a = a" }),
  ("MyNat.le_add_right", { about := "어떤 수에 무엇을 더하든 원래 수보다 작아지지 않습니다. 목표가 a ≤ a + b 모양이면 apply로 대서 바로 끝냅니다.",
                           before := "a ≤ a + b", tactic := "apply le_add_right", after := "" }),
  ("MyNat.le_refl", { about := "모든 수는 자기 자신 이하입니다. 0을 더하면 그대로이기 때문입니다.",
                      before := "a ≤ a", tactic := "apply le_refl", after := "" }),
  ("MyNat.zero_le", { about := "0은 모든 수 이하입니다. 0에 a를 더하면 a가 되기 때문입니다.",
                      before := "0 ≤ a", tactic := "apply zero_le", after := "" }),
  ("MyNat.le_succ_of_le", { about := "a ≤ b이면 a ≤ succ b이기도 합니다. 가정 a ≤ b를 넣으면 오른쪽이 하나 커져서 나오는 화살표 카드입니다.",
                            hyp := "a ≤ b", before := "a ≤ succ b", tactic := "apply le_succ_of_le at h", after := "a ≤ succ b", hypAfter := "a ≤ succ b" }),
  ("MyNat.add_le_add_right", { about := "양변에 같은 수를 더해도 순서는 그대로입니다. 목표가 a + c ≤ b + c 모양이면 이 카드를 대서 a ≤ b로 줄일 수 있습니다.",
                               before := "a + c ≤ b + c", tactic := "apply add_le_add_right", after := "a ≤ b" }),
  ("MyNat.eq_zero_or_one_le", { about := "모든 수는 0이거나 1 이상입니다. 목표가 a = 0 ∨ 1 ≤ a 모양이면 apply로 대서 바로 끝냅니다.",
                                before := "a = 0 ∨ 1 ≤ a", tactic := "apply eq_zero_or_one_le", after := "" }),
  ("MyNat.le_zero", { about := "0 이하인 수는 0뿐입니다. 가정 a ≤ 0을 넣으면 a = 0이 나오는 화살표 카드입니다.",
                      hyp := "a ≤ 0", before := "a = 0", tactic := "apply le_zero at h", after := "a = 0", hypAfter := "a = 0" }),
  ("MyNat.le_antisymm", { about := "a ≤ b이고 b ≤ a이면 a = b입니다. 가정 a ≤ b를 넣으면 \"b ≤ a이면 a = b\"라는 화살표가 남고, 그 화살표에 반대쪽 가정을 넣으면 등식이 나옵니다.",
                          hyp := "a ≤ b", before := "a = b", tactic := "apply le_antisymm at h", after := "a = b", hypAfter := "b ≤ a → a = b" }),
  ("MyNat.dvd_mul_right", { about := "어떤 수에 무엇을 곱하든 그 수의 배수입니다. 목표가 a ∣ a * b 모양이면 apply로 대서 바로 끝냅니다.",
                            before := "a ∣ a * b", tactic := "apply dvd_mul_right", after := "" }),
  ("MyNat.dvd_zero", { about := "0은 모든 수의 배수입니다. 무엇에든 0을 곱하면 0이기 때문입니다.",
                       before := "a ∣ 0", tactic := "apply dvd_zero", after := "" }),
  ("MyNat.even_add_self", { about := "같은 수를 두 번 더하면 짝수입니다. 짝수는 2 ∣ n, 곧 2에 무언가를 곱한 수입니다.",
                            before := "2 ∣ a + a", tactic := "apply even_add_self", after := "" }),
  ("MyNat.dvd_mul_of_dvd_left", { about := "a의 배수에 무엇을 곱해도 a의 배수입니다. 목표가 a ∣ b * c 모양이면 이 카드를 대서 a ∣ b로 줄일 수 있습니다. 짝수에 무엇을 곱해도 짝수인 까닭입니다.",
                                  before := "a ∣ b * c", tactic := "apply dvd_mul_of_dvd_left", after := "a ∣ b" }),
  ("MyNat.dvd_mul_of_dvd_right", { about := "곱의 뒤쪽이 a의 배수여도 곱은 a의 배수입니다. 목표가 a ∣ b * c 모양이면 이 카드를 대서 a ∣ c로 줄일 수 있습니다. dvd_mul_of_dvd_left의 짝입니다.",
                                   before := "a ∣ b * c", tactic := "apply dvd_mul_of_dvd_right", after := "a ∣ c" }),
  ("MyNat.dvd_add", { about := "a의 배수 둘을 더하면 a의 배수입니다. 가정이 둘인 카드라서, 목표 a ∣ b + c에 대면 목표가 a ∣ b와 a ∣ c 두 조각으로 나뉩니다. 짝수 더하기 짝수가 짝수인 까닭입니다.",
                      before := "a ∣ b + c", tactic := "apply dvd_add", after := "a ∣ b / a ∣ c" }),
  ("MyNat.even_mul_succ", { about := "이웃한 두 수의 곱은 짝수입니다. 둘 중 하나는 짝수이기 때문입니다.",
                            before := "2 ∣ n * succ n", tactic := "apply even_mul_succ", after := "" }),
  ("MyNat.le_of_dvd_succ", { about := "0이 아닌 수의 약수는 그 수보다 크지 않습니다. 가정 a ∣ succ b를 넣으면 a ≤ succ b가 나오는 화살표 카드입니다.",
                             hyp := "a ∣ succ b", before := "a ≤ succ b", tactic := "apply le_of_dvd_succ at h", after := "a ≤ succ b", hypAfter := "a ≤ succ b" }),
  ("have", { about := "카드에 가정과 수를 넣어 새 가정을 한 줄 만듭니다. 카드를 올리면 카드가 받는 만큼 칸이 생깁니다. 가정 칸에는 칠판의 가정을, 수 칸에는 수를 넣습니다. 넣은 가정의 모양으로 정해지는 수는 저절로 차고, 넣은 가정은 사라지지 않습니다. 화살표(→) 모양의 가정도 카드처럼 올릴 수 있습니다.",
             hyp := "a ≤ b", hyp2 := "b ≤ c", before := "a ≤ c", tactic := "have h3 := le_trans h h2", after := "a ≤ c", hypAfter := "a ≤ c", hypAfterName := "h3" }),
  ("set", { about := "긴 식에 이름을 붙여 한 글자로 치환합니다. 칠판에 보이는 식 덩어리를 고르면 새 글자 c와 가정 hc : (고른 식) = c가 생깁니다. 칠판은 바로 바뀌지 않습니다. rw에 hc를 넣으면 그 식이 c로 바뀌고, 거꾸로 넣으면 원래 식으로 돌아옵니다. 글자의 이름은 화면에 없는 첫 글자로 게임이 정합니다.",
            hyp := "a + (b + n) = b + n", before := "a = 0", tactic := "set c := b + n", after := "a = 0", hypAfter := "b + n = c", hypAfterName := "hc", vars := ["a", "b", "n"] }),
  ("cases_or", { about := "\"…이거나 …이다\"(∨) 모양의 가정을 두 갈래로 가릅니다. 어느 쪽이 참인지 모르니 두 경우를 모두 증명해야 합니다. 갈래마다 성립하는 쪽이 같은 이름의 가정으로 남습니다. cases 카드를 고르고 가정을 탭하세요.",
                 hyp := "a = 0 ∨ a = 1", before := "a ≤ 1", tactic := "cases h", after := "a ≤ 1 / a ≤ 1", hypAfter := "a = 0" }),
  ("constructor", { about := "목표가 \"…이고 …이다\"(∧) 모양일 때 둘로 나눕니다. 왼쪽과 오른쪽을 따로 증명하면 됩니다. \"…일 때, 그리고 그때만\"(↔) 모양의 목표는 화살표 둘로 나뉩니다.",
                    before := "a = a ∧ b = b", tactic := "constructor", after := "a = a / b = b" }),
  ("cases_and", { about := "\"…이고 …이다\"(∧) 모양의 가정을 두 줄로 가릅니다. 왼쪽은 원래 이름으로 남고, 오른쪽은 새 이름으로 바로 아래에 생깁니다. 둘 다 참이니 목표는 나뉘지 않습니다. \"…일 때, 그리고 그때만\"(↔) 가정은 화살표 둘이 됩니다. cases 카드를 고르고 가정을 탭하세요.",
                  hyp := "a = 0 ∧ b = 0", before := "a + b = 0", tactic := "cases h", after := "a + b = 0", hypAfter := "b = 0", hypAfterName := "h2" }),
  ("Logic.and_left", { about := "\"P이고 Q\"에서 왼쪽 P만 남깁니다. apply로 가정에 대면 그 가정이 P가 됩니다. 오른쪽도 쓸 일이 있으면 cases로 가르세요.", hyp := "P ∧ Q", before := "P", tactic := "apply and_left at h", after := "P", hypAfter := "P", vars := ["P", "Q", "R"] }),
  ("Logic.and_right", { about := "\"P이고 Q\"에서 오른쪽 Q만 남깁니다. apply로 가정에 대면 그 가정이 Q가 됩니다.", hyp := "P ∧ Q", before := "Q", tactic := "apply and_right at h", after := "Q", hypAfter := "Q", vars := ["P", "Q", "R"] }),
  ("Logic.and_intro", { about := "P와 Q를 받아 \"P이고 Q\"를 만듭니다. 가정 둘을 받는 카드라서 have로 씁니다. 목표가 \"그리고\"일 때는 constructor로 나누는 쪽이 빠릅니다.", hyp := "P", hyp2 := "Q", before := "P ∧ Q", tactic := "have h3 := and_intro h h2", after := "P ∧ Q", hypAfter := "P ∧ Q", hypAfterName := "h3", vars := ["P", "Q", "R"] }),
  ("Logic.and_swap", { about := "\"그리고\"의 순서를 바꿉니다. apply로 가정 P ∧ Q에 대면 Q ∧ P가 됩니다.", hyp := "P ∧ Q", before := "Q ∧ P", tactic := "apply and_swap at h", after := "Q ∧ P", hypAfter := "Q ∧ P", vars := ["P", "Q", "R"] }),
  ("Logic.and_regroup", { about := "\"그리고\"의 괄호를 앞에서 뒤로 옮깁니다. apply로 가정 (P ∧ Q) ∧ R에 대면 P ∧ Q ∧ R이 됩니다.", hyp := "(P ∧ Q) ∧ R", before := "P", tactic := "apply and_regroup at h", after := "P", hypAfter := "P ∧ Q ∧ R", vars := ["P", "Q", "R"] }),
  ("Logic.or_swap", { about := "\"또는\"의 순서를 바꿉니다. apply로 가정 P ∨ Q에 대면 Q ∨ P가 됩니다.", hyp := "P ∨ Q", before := "Q ∨ P", tactic := "apply or_swap at h", after := "Q ∨ P", hypAfter := "Q ∨ P", vars := ["P", "Q", "R"] }),
  ("Logic.or_regroup", { about := "\"또는\"의 괄호를 앞에서 뒤로 옮깁니다. apply로 가정 (P ∨ Q) ∨ R에 대면 P ∨ Q ∨ R이 됩니다.", hyp := "(P ∨ Q) ∨ R", before := "P ∨ Q ∨ R", tactic := "apply or_regroup at h", after := "P ∨ Q ∨ R", hypAfter := "P ∨ Q ∨ R", vars := ["P", "Q", "R"] }),
  ("Logic.and_or_distrib", { about := "\"그리고\"를 \"또는\" 위로 나눠 줍니다. apply로 가정 P ∧ (Q ∨ R)에 대면 P ∧ Q ∨ P ∧ R이 됩니다.", hyp := "P ∧ (Q ∨ R)", before := "P", tactic := "apply and_or_distrib at h", after := "P", hypAfter := "P ∧ Q ∨ P ∧ R", vars := ["P", "Q", "R"] }),
  ("Logic.not_not_in", { about := "P이면 \"P가 아닌 것은 아니다\"(¬¬P)입니다. apply로 가정 P에 대면 ¬¬P가 됩니다. 거꾸로 두 겹을 지우는 것은 이 카드로 할 수 없습니다.", hyp := "P", before := "¬¬P", tactic := "apply not_not_in at h", after := "¬¬P", hypAfter := "¬¬P", vars := ["P", "Q", "R"] }),
  ("Logic.not_or_split", { about := "드모르간: \"P이거나 Q\"가 아니면 P도 아니고 Q도 아닙니다. apply로 가정 ¬(P ∨ Q)에 대면 ¬P ∧ ¬Q가 됩니다.", hyp := "¬(P ∨ Q)", before := "¬P", tactic := "apply not_or_split at h", after := "¬P", hypAfter := "¬P ∧ ¬Q", vars := ["P", "Q", "R"] }),
  ("Logic.or_resolve", { about := "\"P이거나 Q\"인데 P가 아니면 Q입니다. 가정 둘(P ∨ Q와 ¬P)을 받는 카드라서 have로 씁니다.", hyp := "P ∨ Q", hyp2 := "¬P", before := "Q", tactic := "have h3 := or_resolve h h2", after := "Q", hypAfter := "Q", hypAfterName := "h3", vars := ["P", "Q", "R"] }),
  ("Sets.subset_antisymm", { about := "집합의 규칙: 서로가 서로의 부분집합이면 두 집합은 같습니다. apply로 목표 A = B에 대면 목표가 A ⊆ B와 B ⊆ A 둘로 나뉩니다. 집합이 같다는 것은 원소가 같다는 뜻이라서 증명하지 않고 받아들입니다.", before := "A ∩ B = B ∩ A", tactic := "apply subset_antisymm", after := "A ∩ B ⊆ B ∩ A / B ∩ A ⊆ A ∩ B", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.inter_subset_left", { about := "교집합은 왼쪽 집합의 부분집합입니다. apply로 가정 x ∈ A ∩ B에 대면 그 가정이 x ∈ A가 됩니다.", hyp := "x ∈ A ∩ B", before := "x ∈ A", tactic := "apply inter_subset_left at h", after := "x ∈ A", hypAfter := "x ∈ A", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.subset_trans", { about := "A가 B의 부분집합이고 B가 C의 부분집합이면 A는 C의 부분집합입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "A ⊆ B", hyp2 := "B ⊆ C", before := "A ⊆ C", tactic := "have h3 := subset_trans h h2", after := "A ⊆ C", hypAfter := "A ⊆ C", hypAfterName := "h3", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.subset_union_left", { about := "집합은 자기와 다른 집합을 합친 것의 부분집합입니다. 목표 A ⊆ A ∪ B에 apply로 대면 바로 끝납니다. 가정 x ∈ A에 대면 무엇과 합친 것인지 정할 수 없어서 가정에는 쓰지 않습니다.", before := "A ⊆ A ∪ B", tactic := "apply subset_union_left", after := "", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.inter_swap", { about := "교집합의 순서를 바꿉니다. apply로 가정 x ∈ A ∩ B에 대면 그 가정이 x ∈ B ∩ A가 됩니다.", hyp := "x ∈ A ∩ B", before := "x ∈ B ∩ A", tactic := "apply inter_swap at h", after := "x ∈ B ∩ A", hypAfter := "x ∈ B ∩ A", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.compl_union_sub", { about := "드모르간: 합집합 밖에 있으면 두 집합 모두의 밖에 있습니다. apply로 가정 x ∈ (A ∪ B)ᶜ에 대면 x ∈ Aᶜ ∩ Bᶜ가 됩니다.", hyp := "x ∈ (A ∪ B)ᶜ", before := "x ∈ Aᶜ ∩ Bᶜ", tactic := "apply compl_union_sub at h", after := "x ∈ Aᶜ ∩ Bᶜ", hypAfter := "x ∈ Aᶜ ∩ Bᶜ", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.union_compl_sub", { about := "드모르간의 반대쪽: 두 집합 모두의 밖에 있으면 합집합 밖에 있습니다. apply로 가정 x ∈ Aᶜ ∩ Bᶜ에 대면 x ∈ (A ∪ B)ᶜ가 됩니다.", hyp := "x ∈ Aᶜ ∩ Bᶜ", before := "x ∈ (A ∪ B)ᶜ", tactic := "apply union_compl_sub at h", after := "x ∈ (A ∪ B)ᶜ", hypAfter := "x ∈ (A ∪ B)ᶜ", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Sets.inter_union_sub", { about := "교집합을 합집합 위로 나눠 줍니다. apply로 가정 x ∈ A ∩ (B ∪ C)에 대면 x ∈ A ∩ B ∪ A ∩ C가 됩니다.", hyp := "x ∈ A ∩ (B ∪ C)", before := "x ∈ A ∩ B ∪ A ∩ C", tactic := "apply inter_union_sub at h", after := "x ∈ A ∩ B ∪ A ∩ C", hypAfter := "x ∈ A ∩ B ∪ A ∩ C", binders := "(A B C : Set U) (x : U)", vars := ["A", "B", "C", "x"] }),
  ("Logic.em", { about := "어떤 명제든 참이거나 거짓이거나 둘 중 하나입니다. have에 올리고 명제 칸에 P를 넣으면 가정 P ∨ ¬P가 생깁니다. 그 가정을 cases로 가르면 P일 때와 P가 아닐 때로 나눠 증명할 수 있습니다.", before := "Q", tactic := "have h := em P", after := "Q", hypAfter := "P ∨ ¬P", vars := ["P", "Q", "R"] }),
  ("Logic.not_not_out", { about := "\"P가 아닌 것은 아니다\"(¬¬P)이면 P입니다. apply로 가정 ¬¬P에 대면 P가 됩니다. 목표 P에 대면 목표가 ¬¬P로 바뀝니다. 그러면 intro로 ¬P를 받아 모순임을 보이면 됩니다(거꾸로 증명하기).", hyp := "¬¬P", before := "P", tactic := "apply not_not_out at h", after := "P", hypAfter := "P", vars := ["P", "Q", "R"] }),
  ("Logic.not_and_split", { about := "드모르간의 남은 쪽: \"P이고 Q\"가 아니면, P가 아니거나 Q가 아닙니다. apply로 가정 ¬(P ∧ Q)에 대면 ¬P ∨ ¬Q가 됩니다.", hyp := "¬(P ∧ Q)", before := "¬P ∨ ¬Q", tactic := "apply not_and_split at h", after := "¬P ∨ ¬Q", hypAfter := "¬P ∨ ¬Q", vars := ["P", "Q", "R"] }),
  ("Logic.not_imp_split", { about := "\"P이면 Q\"가 아니면, P인데 Q가 아닙니다. apply로 가정 ¬(P → Q)에 대면 P ∧ ¬Q가 됩니다.", hyp := "¬(P → Q)", before := "P", tactic := "apply not_imp_split at h", after := "P", hypAfter := "P ∧ ¬Q", vars := ["P", "Q", "R"] }),
  ("MyNat.le_trans", { about := "a ≤ b이고 b ≤ c이면 a ≤ c입니다(이어 붙이기). 가정 둘을 받는 카드라서 have로 씁니다. 가운데 수는 넣은 가정의 모양이 정해 줍니다.",
                       hyp := "a ≤ b", hyp2 := "b ≤ c", before := "a ≤ c", tactic := "have h3 := le_trans h h2", after := "a ≤ c", hypAfter := "a ≤ c", hypAfterName := "h3" }),
  ("MyNat.dvd_trans", { about := "a가 b의 약수이고 b가 c의 약수이면 a는 c의 약수입니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                        hyp := "a ∣ b", hyp2 := "b ∣ c", before := "a ∣ c", tactic := "have h3 := dvd_trans h h2", after := "a ∣ c", hypAfter := "a ∣ c", hypAfterName := "h3" }),
  ("MyNat.succ_sub_one", { about := "뺄셈의 규칙 1: 다음 수에서 하나를 빼면 원래 수입니다. 뺄셈은 이 카드와 sub_succ, sub_zero, zero_sub_one 넉 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                           before := "succ a - 1 + b = c", tactic := "rw [succ_sub_one]", after := "a + b = c" }),
  ("MyNat.sub_succ", { about := "뺄셈의 규칙 2: 다음 수(succ b)를 빼는 것은 b를 빼고 나서 하나를 더 빼는 것입니다. 정의라서 증명하지 않고 받아들입니다.",
                       before := "a - succ b = c", tactic := "rw [sub_succ]", after := "a - b - 1 = c" }),
  ("MyNat.sub_zero", { about := "뺄셈의 규칙 3: 0을 빼면 그 수 그대로입니다. 정의라서 증명하지 않고 받아들입니다.",
                       before := "a - 0 + b = c", tactic := "rw [sub_zero]", after := "a + b = c" }),
  ("MyNat.zero_sub_one", { about := "뺄셈의 규칙 4: 0에서 하나를 빼도 0입니다. 이 게임의 수에는 0 아래가 없어서, 뺄 것이 모자라면 0에서 멈춥니다. 학교의 뺄셈과 갈리는 곳이 이 한 장입니다. 정의라서 증명하지 않고 받아들입니다.",
                           before := "(0 : MyNat) - 1 + a = b", tactic := "rw [zero_sub_one]", after := "0 + a = b" }),
  ("MyNat.zero_sub", { about := "0에서는 무엇을 빼든 0입니다. 바닥에서는 더 내려가지 않습니다.",
                       before := "0 - a + b = c", tactic := "rw [zero_sub]", after := "0 + b = c" }),
  ("MyNat.succ_sub_succ", { about := "양변이 모두 다음 수이면 succ를 한 겹씩 벗겨도 차는 같습니다. 뺄셈 월드에서 가장 자주 쓰는 카드입니다.",
                            before := "succ a - succ b = c", tactic := "rw [succ_sub_succ]", after := "a - b = c" }),
  ("MyNat.sub_self", { about := "자기 자신을 빼면 0입니다.",
                       before := "a - a + b = c", tactic := "rw [sub_self]", after := "0 + b = c" }),
  ("MyNat.add_sub_cancel", { about := "더한 것을 빼면 처음으로 돌아옵니다. 거꾸로 뺀 것을 더하는 쪽은 언제나 돌아오지는 않습니다. 2 - 3 + 3은 3이라서 2로 돌아오지 않습니다.",
                             before := "a + b - b = c", tactic := "rw [add_sub_cancel]", after := "a = c" }),
  ("MyNat.add_sub_cancel_left", { about := "더한 뒤 앞의 수를 빼면 뒤의 수가 남습니다. add_sub_cancel의 짝입니다.",
                                  before := "a + b - a = c", tactic := "rw [add_sub_cancel_left]", after := "b = c" }),
  ("MyNat.sub_sub", { about := "두 번 빼는 것은 합을 한 번에 빼는 것과 같습니다. ←로 쓰면 합을 빼는 것을 차례로 빼는 것으로 가릅니다.",
                      before := "a - b - c = d", tactic := "rw [sub_sub]", after := "a - (b + c) = d" }),
  ("MyNat.sub_right_comm", { about := "두 번 뺄 때 빼는 순서를 바꿔도 같습니다.",
                             before := "a - b - c = d", tactic := "rw [sub_right_comm]", after := "a - c - b = d" }),
  ("MyNat.add_sub_add_right", { about := "양변에 같은 수를 더해도 차는 그대로입니다. 빼어지는 쪽과 빼는 쪽의 맨 뒤가 같은 수이면 함께 지웁니다.",
                                before := "a + c - (b + c) = d", tactic := "rw [add_sub_add_right]", after := "a - b = d" }),
  ("MyNat.le_succ_self", { about := "어떤 수든 자기 다음 수 이하입니다.",
                           before := "a ≤ succ a", tactic := "apply le_succ_self", after := "" }),
  ("MyNat.succ_le_succ", { about := "양변을 한 칸씩 올려도 순서는 그대로입니다. 목표가 succ a ≤ succ b 모양이면 이 카드를 대서 a ≤ b로 줄일 수 있습니다.",
                           before := "succ a ≤ succ b", tactic := "apply succ_le_succ", after := "a ≤ b" }),
  ("MyNat.not_succ_le", { about := "다음 수가 원래 수 이하일 수는 없습니다. 가정 succ a ≤ a를 넣으면 False(거짓)가 나오는 화살표 카드입니다.",
                          hyp := "succ a ≤ a", before := "a = b", tactic := "apply not_succ_le at h", after := "a = b", hypAfter := "False" }),
  ("MyNat.le_succ_split", { about := "a ≤ succ b이면 a는 b 이하이거나 정확히 succ b입니다. 가정을 넣으면 \"또는\" 가정이 나오고, 그것은 cases로 가를 수 있습니다.",
                            hyp := "a ≤ succ b", before := "c = d", tactic := "apply le_succ_split at h", after := "c = d", hypAfter := "a ≤ b ∨ a = succ b" }),
  ("MyNat.eq_or_succ_le", { about := "a ≤ b이면 둘이 같거나, b가 a보다 한 칸 이상 위입니다(succ a ≤ b, 곧 a < b). 가정을 넣으면 \"또는\" 가정이 나옵니다.",
                            hyp := "a ≤ b", before := "c = d", tactic := "apply eq_or_succ_le at h", after := "c = d", hypAfter := "a = b ∨ succ a ≤ b" }),
  ("MyNat.le_total", { about := "어느 두 수든 견줄 수 있습니다: a ≤ b이거나 b ≤ a입니다. have로 꺼내 놓고 cases로 가르면, 크기에 따라 경우를 나눠 증명할 수 있습니다.",
                       before := "c = d", tactic := "have h := le_total a b", after := "c = d", hypAfter := "a ≤ b ∨ b ≤ a" }),
  ("MyNat.le_or_lt", { about := "두 수 a, b는 a ≤ b이거나 b < a(succ b ≤ a)입니다. 두 경우가 겹치지 않게 나뉩니다.",
                       before := "c = d", tactic := "have h := le_or_lt a b", after := "c = d", hypAfter := "a ≤ b ∨ succ b ≤ a" }),
  ("MyNat.add_le_add_both", { about := "작은 것끼리 더하면 큰 것끼리 더한 것 이하입니다. 가정이 둘인 카드라서, 목표 a + c ≤ b + d에 대면 목표가 a ≤ b와 c ≤ d 두 조각으로 나뉩니다.",
                              before := "a + c ≤ b + d", tactic := "apply add_le_add_both", after := "a ≤ b / c ≤ d" }),
  ("MyNat.one_le_succ", { about := "다음 수는 모두 1 이상입니다.",
                          before := "1 ≤ succ a", tactic := "apply one_le_succ", after := "" }),
  ("MyNat.eq_symm", { about := "등식은 좌우를 뒤집어도 같은 말입니다. 가정 a = b를 넣으면 b = a가 나옵니다. 카드가 받는 모양과 가정의 좌우가 반대일 때 먼저 뒤집습니다.",
                      hyp := "a = b", before := "b = a", tactic := "apply eq_symm at h", after := "b = a", hypAfter := "b = a" }),
  ("MyNat.dvd_cancel_ge", { about := "a의 n배가 a의 d배에 c를 더한 것이고 d ≤ n이면, c는 a의 배수입니다. 양변에서 a * d를 지우고 남는 것이 c이기 때문입니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                            hyp := "a * n = a * d + c", hyp2 := "d ≤ n", before := "a ∣ c", tactic := "have h3 := dvd_cancel_ge h h2", after := "a ∣ c", hypAfter := "a ∣ c", hypAfterName := "h3" }),
  ("MyNat.dvd_cancel_le", { about := "a의 n배가 a의 d배에 c를 더한 것인데 n ≤ d이면, c는 0일 수밖에 없습니다. 작은 쪽이 큰 쪽에 무언가를 더한 것일 수는 없기 때문입니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                            hyp := "a * n = a * d + c", hyp2 := "n ≤ d", before := "c = 0", tactic := "have h3 := dvd_cancel_le h h2", after := "c = 0", hypAfter := "c = 0", hypAfterName := "h3" }),
  ("MyNat.dvd_cancel", { about := "b도 b + c도 a의 배수이면 c도 a의 배수입니다(나누어떨어짐에서 지우기). 가정 둘을 받는 카드라서 have로 씁니다. 짝수에서 짝수인 조각을 지우면 남는 것도 짝수입니다.",
                         hyp := "a ∣ b", hyp2 := "a ∣ b + c", before := "a ∣ c", tactic := "have h3 := dvd_cancel h h2", after := "a ∣ c", hypAfter := "a ∣ c", hypAfterName := "h3" }),
  ("MyNat.dvd_one_of_dvd_succ", { about := "이웃한 두 수 b와 succ b를 모두 나누는 수는 1도 나눕니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                                  hyp := "a ∣ b", hyp2 := "a ∣ succ b", before := "a ∣ 1", tactic := "have h3 := dvd_one_of_dvd_succ h h2", after := "a ∣ 1", hypAfter := "a ∣ 1", hypAfterName := "h3" }),
  ("MyNat.not_even_one", { about := "1은 짝수가 아닙니다. 가정 2 ∣ 1을 넣으면 False(거짓)가 나오는 화살표 카드입니다.",
                           hyp := "(2 : MyNat) ∣ 1", before := "a = b", tactic := "apply not_even_one at h", after := "a = b", hypAfter := "False" }),
  ("MyNat.even_or_succ_even", { about := "어느 수든 짝수이거나 홀수입니다. 홀수는 \"다음 수가 짝수인 수\"(2 ∣ succ n)로 적습니다. have로 꺼내 놓고 cases로 가르면, 짝인지 홀인지에 따라 경우를 나눠 증명할 수 있습니다.",
                                before := "c = d", tactic := "have h := even_or_succ_even n", after := "c = d", hypAfter := "2 ∣ n ∨ 2 ∣ succ n" }),
  ("MyNat.not_even_and_odd", { about := "한 수가 짝수이면서 홀수일 수는 없습니다. 가정 2 ∣ n과 2 ∣ succ n을 넣으면 False(거짓)가 나옵니다. 경우를 나눈 뒤 있을 수 없는 갈래를 닫을 때 씁니다.",
                               hyp := "2 ∣ n", hyp2 := "2 ∣ succ n", before := "a = b", tactic := "have h3 := not_even_and_odd h h2", after := "a = b", hypAfter := "False", hypAfterName := "h3" }),
  ("MyNat.even_mul_add_three", { about := "세 칸 떨어진 두 수의 곱은 짝수입니다. n과 n + 3 가운데 하나는 짝수이기 때문입니다.",
                                 before := "2 ∣ n * (n + 3)", tactic := "apply even_mul_add_three", after := "" }),
  ("MyNat.even_of_even_sq", { about := "제곱이 짝수이면 그 수도 짝수입니다. 가정 2 ∣ n * n을 넣으면 2 ∣ n이 나옵니다. √2가 유리수가 아니라는 증명의 첫 걸음입니다.",
                              hyp := "2 ∣ n * n", before := "2 ∣ n", tactic := "apply even_of_even_sq at h", after := "2 ∣ n", hypAfter := "2 ∣ n" }),
  ("MyNat.sub_add_cancel", { about := "뺄 것이 넉넉하면(b ≤ a) 뺐다가 더했을 때 제자리로 돌아옵니다. 가정 b ≤ a를 넣으면 a - b + b = a가 나옵니다. 가정이 없으면 돌아오지 않을 수 있습니다. 2 - 3 + 3은 3이라서 2로 돌아오지 않습니다.",
                             hyp := "b ≤ a", before := "c = d", tactic := "have h2 := sub_add_cancel h", after := "c = d", hypAfter := "a - b + b = a", hypAfterName := "h2" }),
  ("MyNat.sub_eq_zero_of_le", { about := "작은 수에서 큰 수를 빼면 0입니다. 가정 a ≤ b를 넣으면 a - b = 0이 나옵니다.",
                                hyp := "a ≤ b", before := "c = d", tactic := "have h2 := sub_eq_zero_of_le h", after := "c = d", hypAfter := "a - b = 0", hypAfterName := "h2" }),
  ("MyNat.sub_sub_self", { about := "a에서 b를 뺀 나머지를 a에서 다시 빼면 b가 돌아옵니다. b ≤ a일 때만 그렇습니다. 가정 b ≤ a를 넣으면 a - (a - b) = b가 나옵니다.",
                           hyp := "b ≤ a", before := "c = d", tactic := "have h2 := sub_sub_self h", after := "c = d", hypAfter := "a - (a - b) = b", hypAfterName := "h2" }),
  ("MyNat.sub_one_le", { about := "하나를 뺀 수는 원래 수보다 크지 않습니다. 0에서는 그대로 0이고, 그 밖에는 한 칸 아래입니다.",
                         before := "a - 1 ≤ a", tactic := "apply sub_one_le", after := "" }),
  ("MyNat.sub_le", { about := "무엇을 빼든 원래 수보다 커지지 않습니다.",
                     before := "a - b ≤ a", tactic := "apply sub_le", after := "" }),
  ("MyNat.le_sub_add", { about := "뺐다가 더한 수는 원래 수보다 작지 않습니다. 넉넉했으면 제자리이고, 모자랐으면 더 커집니다.",
                         before := "a ≤ a - b + b", tactic := "apply le_sub_add", after := "" }),
  ("MyNat.le_of_sub_eq_zero", { about := "차가 0이면 앞의 수가 뒤의 수 이하입니다. 가정 a - b = 0을 넣으면 a ≤ b가 나옵니다. sub_eq_zero_of_le의 역입니다.",
                                hyp := "a - b = 0", before := "a ≤ b", tactic := "apply le_of_sub_eq_zero at h", after := "a ≤ b", hypAfter := "a ≤ b" }),
  ("MyNat.one_eq_succ_zero", { about := "숫자의 규칙: 1은 succ 0, 곧 0의 다음 수를 줄여 쓴 이름입니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "1 + a = b", tactic := "rw [one_eq_succ_zero]", after := "succ 0 + a = b" }),
  ("MyNat.two_eq_succ_one", { about := "숫자의 규칙: 2는 succ 1, 곧 1의 다음 수를 줄여 쓴 이름입니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "2 + a = b", tactic := "rw [two_eq_succ_one]", after := "succ 1 + a = b" }),
  ("MyNat.three_eq_succ_two", { about := "숫자의 규칙: 3은 succ 2, 곧 2의 다음 수를 줄여 쓴 이름입니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "3 + a = b", tactic := "rw [three_eq_succ_two]", after := "succ 2 + a = b" }),
  ("MyNat.four_eq_succ_three", { about := "숫자의 규칙: 4는 succ 3, 곧 3의 다음 수를 줄여 쓴 이름입니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "4 + a = b", tactic := "rw [four_eq_succ_three]", after := "succ 3 + a = b" }),
  ("MyNat.five_eq_succ_four", { about := "숫자의 규칙: 5는 succ 4, 곧 4의 다음 수를 줄여 쓴 이름입니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "5 + a = b", tactic := "rw [five_eq_succ_four]", after := "succ 4 + a = b" }),
  ("MyNat.add_zero", { about := "덧셈의 규칙 1: 어떤 수에 0을 더하면 그 수 그대로입니다. 덧셈은 이 규칙과 add_succ 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "a + 0 + b = c", tactic := "rw [add_zero]", after := "a + b = c" }),
  ("MyNat.add_succ", { about := "덧셈의 규칙 2: a에 다음 수(succ b)를 더하면 a + b의 다음 수입니다. 덧셈은 이 규칙과 add_zero 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "a + succ b = c", tactic := "rw [add_succ]", after := "succ (a + b) = c" }),
  ("MyNat.add_one", { about := "어떤 수에 1을 더하면 그 수의 다음 수입니다.",
                                   before := "a + 1 = b", tactic := "rw [add_one]", after := "succ a = b" }),
  ("MyNat.zero_add", { about := "0을 앞에 더해도 그 수 그대로입니다. add_zero와 달리 0이 앞에 있어도 쓸 수 있습니다.",
                                   before := "0 + a = b", tactic := "rw [zero_add]", after := "a = b" }),
  ("MyNat.succ_add", { about := "앞쪽 수에 붙은 succ도 밖으로 꺼낼 수 있습니다. add_succ의 짝입니다.",
                                   before := "succ a + b = c", tactic := "rw [succ_add]", after := "succ (a + b) = c" }),
  ("MyNat.one_add", { about := "1을 앞에 더해도 그 수의 다음 수입니다.",
                                   before := "1 + a = b", tactic := "rw [one_add]", after := "succ a = b" }),
  ("MyNat.add_comm", { about := "더하는 두 수의 순서를 바꿔도 같습니다(교환 법칙). 인자를 지정하면 원하는 두 수만 바꿉니다.",
                                   before := "a + b = c", tactic := "rw [add_comm]", after := "b + a = c" }),
  ("MyNat.add_assoc", { about := "세 수를 더할 때 괄호를 앞에서 뒤로 옮겨도 같습니다(결합 법칙). ←로 쓰면 뒤에서 앞으로 옮깁니다.",
                                   before := "a + b + c = d", tactic := "rw [add_assoc]", after := "a + (b + c) = d" }),
  ("MyNat.add_right_comm", { about := "세 수의 합에서 뒤의 두 수의 순서를 바꿉니다.",
                                   before := "a + b + c = d", tactic := "rw [add_right_comm]", after := "a + c + b = d" }),
  ("MyNat.add_left_comm", { about := "세 수의 합에서 앞의 두 수의 순서를 바꿉니다.",
                                   before := "a + (b + c) = d", tactic := "rw [add_left_comm]", after := "b + (a + c) = d" }),
  ("MyNat.mul_zero", { about := "곱셈의 규칙 1: 어떤 수에 0을 곱하면 0입니다. 곱셈은 이 규칙과 mul_succ 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "a * 0 + b = c", tactic := "rw [mul_zero]", after := "0 + b = c" }),
  ("MyNat.mul_succ", { about := "곱셈의 규칙 2: a에 다음 수(succ b)를 곱하면 a * b에 a를 한 번 더 더한 것입니다. 곱셈은 이 규칙과 mul_zero 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "a * succ b = c", tactic := "rw [mul_succ]", after := "a * b + a = c" }),
  ("MyNat.mul_one", { about := "어떤 수에 1을 곱하면 그 수 그대로입니다.",
                                   before := "a * 1 + b = c", tactic := "rw [mul_one]", after := "a + b = c" }),
  ("MyNat.zero_mul", { about := "0에 어떤 수를 곱해도 0입니다. mul_zero와 달리 0이 앞에 있어도 쓸 수 있습니다.",
                                   before := "0 * a + b = c", tactic := "rw [zero_mul]", after := "0 + b = c" }),
  ("MyNat.succ_mul", { about := "앞쪽 수에 붙은 succ도 펼칠 수 있습니다. mul_succ의 짝입니다.",
                                   before := "succ a * b = c", tactic := "rw [succ_mul]", after := "a * b + b = c" }),
  ("MyNat.mul_two", { about := "어떤 수에 2를 곱하면 그 수를 두 번 더한 것입니다.",
                                   before := "a * 2 = b", tactic := "rw [mul_two]", after := "a + a = b" }),
  ("MyNat.mul_comm", { about := "곱하는 두 수의 순서를 바꿔도 같습니다(교환 법칙). 인자를 지정하면 원하는 두 수만 바꿉니다.",
                                   before := "a * b = c", tactic := "rw [mul_comm]", after := "b * a = c" }),
  ("MyNat.one_mul", { about := "1에 어떤 수를 곱해도 그 수 그대로입니다. mul_one과 달리 1이 앞에 있어도 쓸 수 있습니다.",
                                   before := "1 * a + b = c", tactic := "rw [one_mul]", after := "a + b = c" }),
  ("MyNat.mul_add", { about := "괄호 안의 합에 곱한 것을 하나씩 곱해 더한 것으로 펼칩니다(분배 법칙). ←로 쓰면 공통으로 곱한 수를 묶어 냅니다.",
                                   before := "a * (b + c) = d", tactic := "rw [mul_add]", after := "a * b + a * c = d" }),
  ("MyNat.add_mul", { about := "괄호가 앞에 있을 때의 분배 법칙입니다. 합에 수를 곱한 것을 하나씩 곱해 더한 것으로 펼칩니다.",
                                   before := "(a + b) * c = d", tactic := "rw [add_mul]", after := "a * c + b * c = d" }),
  ("MyNat.mul_assoc", { about := "세 수를 곱할 때 괄호를 앞에서 뒤로 옮겨도 같습니다(결합 법칙). ←로 쓰면 뒤에서 앞으로 옮깁니다.",
                                   before := "a * b * c = d", tactic := "rw [mul_assoc]", after := "a * (b * c) = d" }),
  ("MyNat.pow_zero", { about := "거듭제곱의 규칙 1: 어떤 수든 0번 곱한 것은 1입니다. 거듭제곱은 이 규칙과 pow_succ 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "a ^ 0 * b = c", tactic := "rw [pow_zero]", after := "1 * b = c" }),
  ("MyNat.pow_succ", { about := "거듭제곱의 규칙 2: a를 다음 수(succ b)번 곱한 것은 a ^ b에 a를 한 번 더 곱한 것입니다. 거듭제곱은 이 규칙과 pow_zero 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                                   before := "a ^ succ b = c", tactic := "rw [pow_succ]", after := "a ^ b * a = c" }),
  ("MyNat.pow_one", { about := "어떤 수를 한 번 곱한 것은 그 수 그대로입니다.",
                                   before := "a ^ 1 * b = c", tactic := "rw [pow_one]", after := "a * b = c" }),
  ("MyNat.pow_two", { about := "제곱은 같은 수를 두 번 곱한 것입니다.",
                                   before := "a ^ 2 = b", tactic := "rw [pow_two]", after := "a * a = b" }),
  ("MyNat.one_pow", { about := "1은 몇 번을 곱해도 1입니다.",
                                   before := "1 ^ n * a = b", tactic := "rw [one_pow]", after := "1 * a = b" }),
  ("MyNat.zero_pow_succ", { about := "0을 한 번이라도 곱하면 0입니다. 지수가 다음 수(succ n) 모양일 때 쓸 수 있습니다. 0 ^ 0은 1이라서 여기에 들지 않습니다.",
                                   before := "0 ^ succ n + a = b", tactic := "rw [zero_pow_succ]", after := "0 + a = b" }),
  ("MyNat.pow_add", { about := "지수의 덧셈을 곱으로 가릅니다(지수 더하기). ←로 쓰면 밑이 같은 두 거듭제곱의 곱을 하나로 모읍니다.",
                                   before := "a ^ (b + c) = d", tactic := "rw [pow_add]", after := "a ^ b * a ^ c = d" }),
  ("MyNat.pow_mul", { about := "지수의 곱셈을 거듭제곱의 탑으로 세웁니다(지수 곱하기). ←로 쓰면 탑을 한 층으로 접습니다.",
                                   before := "a ^ (b * c) = d", tactic := "rw [pow_mul]", after := "(a ^ b) ^ c = d" }),
  ("MyNat.mul_left_comm", { about := "세 수의 곱에서 앞의 두 수의 순서를 바꿉니다. 덧셈의 add_left_comm과 짝입니다.",
                                   before := "a * (b * c) = d", tactic := "rw [mul_left_comm]", after := "b * (a * c) = d" }),
  ("MyNat.mul_pow", { about := "곱의 거듭제곱을 하나씩 거듭제곱한 것의 곱으로 펼칩니다. ←로 쓰면 지수가 같은 두 거듭제곱을 하나로 묶습니다.",
                                   before := "(a * b) ^ n = c", tactic := "rw [mul_pow]", after := "a ^ n * b ^ n = c" }),
  ("MyNat.dvd_pow_succ", { about := "한 번 이상 거듭제곱한 수는 밑의 배수입니다. a ^ succ n은 a ^ n에 a를 한 번 더 곱한 수이기 때문입니다.",
                           before := "a ∣ a ^ succ n", tactic := "apply dvd_pow_succ", after := "" }),
  ("MyNat.pow_dvd_pow", { about := "a가 b의 약수이면 a ^ n도 b ^ n의 약수입니다. 목표가 a ^ n ∣ b ^ n 모양이면 이 카드를 대서 a ∣ b로 줄일 수 있습니다.",
                          before := "a ^ n ∣ b ^ n", tactic := "apply pow_dvd_pow", after := "a ∣ b" }),
  ("MyNat.mul_le_mul_right", { about := "양변에 같은 수를 곱해도 순서는 그대로입니다. 목표가 a * c ≤ b * c 모양이면 이 카드를 대서 a ≤ b로 줄일 수 있습니다.",
                               before := "a * c ≤ b * c", tactic := "apply mul_le_mul_right", after := "a ≤ b" }),
  ("MyNat.mul_le_mul_left", { about := "같은 수를 앞에 곱해도 순서는 그대로입니다. 목표가 c * a ≤ c * b 모양이면 이 카드를 대서 a ≤ b로 줄일 수 있습니다.",
                              before := "c * a ≤ c * b", tactic := "apply mul_le_mul_left", after := "a ≤ b" }),
  ("MyNat.le_mul_of_one_le", { about := "1 이상인 수를 곱하면 줄지 않습니다. 목표가 a ≤ a * b 모양이면 이 카드를 대서 1 ≤ b로 줄일 수 있습니다.",
                               before := "a ≤ a * b", tactic := "apply le_mul_of_one_le", after := "1 ≤ b" }),
  ("MyNat.one_le_two_pow", { about := "2를 몇 번 곱해도 1 이상입니다. 2의 거듭제곱은 0이 되지 않습니다.",
                             before := "1 ≤ 2 ^ n", tactic := "apply one_le_two_pow", after := "" }),
  ("Grp.mul_assoc", { about := "군의 규칙 1: 세 수를 곱할 때 괄호를 앞에서 뒤로 옮겨도 같습니다(결합 법칙). ←로 쓰면 뒤에서 앞으로 옮깁니다. 이 나무의 수는 곱하는 순서를 바꿀 수 없어서, 괄호 옮기기가 가장 자주 쓰는 수입니다. 군이라면 지키는 규칙이라 증명하지 않고 받아들입니다.",
                      before := "a * b * c = d", tactic := "rw [mul_assoc]", after := "a * (b * c) = d" }),
  ("Grp.mul_inv", { about := "군의 규칙 2: 어떤 수에 그 역원(⁻¹, 뒤집은 것)을 뒤에 곱하면 1입니다. 군이라면 지키는 규칙이라 증명하지 않고 받아들입니다.",
                    before := "a * a⁻¹ * b = c", tactic := "rw [mul_inv]", after := "1 * b = c" }),
  ("Grp.mul_one", { about := "군의 규칙 3: 어떤 수에 1을 뒤에 곱하면 그 수 그대로입니다. 군이라면 지키는 규칙이라 증명하지 않고 받아들입니다.",
                    before := "a * 1 * b = c", tactic := "rw [mul_one]", after := "a * b = c" }),
  ("Grp.inv_mul", { about := "군의 규칙 4: 역원을 앞에 곱해도 1입니다. 순서를 바꿀 수 없어서 mul_inv와 따로 받는 카드입니다. 군이라면 지키는 규칙이라 증명하지 않고 받아들입니다.",
                    before := "a⁻¹ * a * b = c", tactic := "rw [inv_mul]", after := "1 * b = c" }),
  ("Grp.one_mul", { about := "군의 규칙 5: 1을 앞에 곱해도 그 수 그대로입니다. mul_one의 짝입니다. 군이라면 지키는 규칙이라 증명하지 않고 받아들입니다.",
                    before := "1 * a * b = c", tactic := "rw [one_mul]", after := "a * b = c" }),
  ("Grp.mul_inv_cancel_right", { about := "뒤에 곱했다가 그 역원을 곱하면 제자리로 돌아옵니다. ←로 쓰면 수 하나를 a * b * b⁻¹로 부풀려, 가정이 들어갈 자리를 만들 수 있습니다.",
                                 before := "a * b * b⁻¹ = c", tactic := "rw [mul_inv_cancel_right]", after := "a = c" }),
  ("Grp.inv_mul_cancel_left", { about := "앞에 곱한 것을 그 역원으로 앞에서 되돌립니다. mul_inv_cancel_right의 짝입니다.",
                                before := "a⁻¹ * (a * b) = c", tactic := "rw [inv_mul_cancel_left]", after := "b = c" }),
  ("Grp.mul_left_cancel", { about := "지우개: 등식의 양변이 같은 수로 시작하면 그 수를 지울 수 있습니다. 가정 a * b = a * c를 넣으면 b = c가 나옵니다.",
                            hyp := "a * b = a * c", before := "b = c", tactic := "apply mul_left_cancel at h", after := "b = c", hypAfter := "b = c" }),
  ("Grp.mul_right_cancel", { about := "지우개: 등식의 양변이 같은 수로 끝나면 그 수를 지울 수 있습니다. 가정 b * a = c * a를 넣으면 b = c가 나옵니다. mul_left_cancel의 짝입니다.",
                             hyp := "b * a = c * a", before := "b = c", tactic := "apply mul_right_cancel at h", after := "b = c", hypAfter := "b = c" }),
  ("Grp.one_unique", { about := "곱했는데 그대로라면 곱한 것은 1입니다. 가정 a * b = a를 넣으면 b = 1이 나옵니다. 1 노릇을 하는 수는 1 하나뿐입니다.",
                       hyp := "a * b = a", before := "b = 1", tactic := "apply one_unique at h", after := "b = 1", hypAfter := "b = 1" }),
  ("Grp.inv_unique", { about := "a에 곱해서 1이 되는 수는 a⁻¹ 하나뿐입니다. 가정 a * b = 1을 넣으면 a⁻¹ = b가 나옵니다. 목표가 (무엇)⁻¹ = (무엇) 모양일 때 대면 \"둘을 곱하면 1인가\"로 바뀝니다.",
                       before := "a⁻¹ = b", tactic := "apply inv_unique", after := "a * b = 1" }),
  ("Grp.inv_inv", { about := "두 번 뒤집으면 제자리입니다. ←로 쓰면 a를 a⁻¹⁻¹로 적어 a⁻¹에 대한 가정이 들어갈 자리를 만듭니다.",
                    before := "a⁻¹⁻¹ * b = c", tactic := "rw [inv_inv]", after := "a * b = c" }),
  ("Grp.inv_one", { about := "1의 역원은 1입니다.",
                    before := "1⁻¹ * a = b", tactic := "rw [inv_one]", after := "1 * a = b" }),
  ("Grp.mul_inv_rev", { about := "양말과 신발: 곱의 역원은 역원을 거꾸로 곱한 것입니다. 신은 순서의 반대로 벗는 것과 같습니다.",
                        before := "(a * b)⁻¹ = c", tactic := "rw [mul_inv_rev]", after := "b⁻¹ * a⁻¹ = c" }),
  ("Grp.mul_eq_one_comm", { about := "한쪽에서 곱해 1이면 반대쪽에서 곱해도 1입니다. 가정 a * b = 1을 넣으면 b * a = 1이 나옵니다.",
                            hyp := "a * b = 1", before := "b * a = 1", tactic := "apply mul_eq_one_comm at h", after := "b * a = 1", hypAfter := "b * a = 1" }),
  ("Grp.inv_inj", { about := "역원이 같으면 원래 수도 같습니다. 가정 a⁻¹ = b⁻¹를 넣으면 a = b가 나옵니다.",
                    hyp := "a⁻¹ = b⁻¹", before := "a = b", tactic := "apply inv_inj at h", after := "a = b", hypAfter := "a = b" }),
  ("Grp.map_mul", { about := "함수 f의 규칙입니다. 두 수를 곱한 다음 f로 보낸 것은, 각각 f로 보낸 다음 곱한 것과 같습니다. ←로 쓰면 f a * f b를 f (a * b)로 묶습니다. f에 대해 아는 것은 이 규칙 하나뿐이고, 증명 없이 받아들입니다.",
                    before := "f (a * b) = c", tactic := "rw [map_mul]", after := "f a * f b = c" }),
  ("Grp.eq_one_of_mul_self", { about := "제곱해도 그대로인 수는 1뿐입니다. 가정 a * a = a를 넣으면 a = 1이 나옵니다. 목표가 (무엇) = 1일 때 apply로 대면 \"제곱해도 그대로인가\"로 바뀝니다.",
                               hyp := "a * a = a", before := "a = 1", tactic := "apply eq_one_of_mul_self at h", after := "a = 1", hypAfter := "a = 1" }),
  ("Grp.map_one", { about := "f는 1을 1로 보냅니다. ←로 쓰면 1을 f 1로 적어 f에 대한 가정이 들어갈 자리를 만들 수 있습니다.",
                    before := "f 1 * a = b", tactic := "rw [map_one]", after := "1 * a = b" }),
  ("Grp.map_inv", { about := "f는 역원을 역원으로 보냅니다. 보낸 것의 역원 (f a)⁻¹를 역원을 보낸 것 f a⁻¹로 바꿉니다. ←로 쓰면 반대로 바꿉니다.",
                    before := "(f a)⁻¹ = b", tactic := "rw [map_inv]", after := "f a⁻¹ = b" }),
  ("Grp.ker_mul", { about := "1로 가는 수끼리 곱해도 1로 갑니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                    hyp := "f a = 1", hyp2 := "f b = 1", before := "f (a * b) = 1", tactic := "have h3 := ker_mul h h2", after := "f (a * b) = 1", hypAfter := "f (a * b) = 1", hypAfterName := "h3" }),
  ("Grp.ker_inv", { about := "1로 가는 수의 역원도 1로 갑니다. 가정 f a = 1을 넣으면 f a⁻¹ = 1이 나옵니다.",
                    hyp := "f a = 1", before := "f a⁻¹ = 1", tactic := "apply ker_inv at h", after := "f a⁻¹ = 1", hypAfter := "f a⁻¹ = 1" }),
  ("Grp.ker_of_map_eq", { about := "a와 b가 같은 곳으로 가면 a⁻¹ * b는 1로 갑니다. 가정 f a = f b를 넣으면 f (a⁻¹ * b) = 1이 나옵니다.",
                          hyp := "f a = f b", before := "a = b", tactic := "apply ker_of_map_eq at h", after := "a = b", hypAfter := "f (a⁻¹ * b) = 1" }),
  ("Grp.mul_inv_of_comm", { about := "바꿔도 되는 둘이면 곱의 역원을 순서대로 나눠 줘도 됩니다. 가정 a * b = b * a를 넣으면 (a * b)⁻¹ = a⁻¹ * b⁻¹가 나옵니다.",
                            hyp := "a * b = b * a", before := "c = d", tactic := "apply mul_inv_of_comm at h", after := "c = d", hypAfter := "(a * b)⁻¹ = a⁻¹ * b⁻¹" }),
  ("Grp.inv_comm_inv", { about := "바꿔도 되는 둘은 역원끼리도 바꿔도 됩니다. 가정 a * b = b * a를 넣으면 a⁻¹ * b⁻¹ = b⁻¹ * a⁻¹가 나옵니다.",
                         hyp := "a * b = b * a", before := "c = d", tactic := "apply inv_comm_inv at h", after := "c = d", hypAfter := "a⁻¹ * b⁻¹ = b⁻¹ * a⁻¹" }),
  ("Grp.inv_comm_of_comm", { about := "바꿔도 되는 둘은 한쪽만 뒤집어도 바꿔도 됩니다. 가정 a * b = b * a를 넣으면 a⁻¹ * b = b * a⁻¹가 나옵니다.",
                             hyp := "a * b = b * a", before := "c = d", tactic := "apply inv_comm_of_comm at h", after := "c = d", hypAfter := "a⁻¹ * b = b * a⁻¹" }),
  ("Grp.comm_mul", { about := "a가 b와도 c와도 바꿔도 되는 사이면 b * c와도 그렇습니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                     hyp := "a * b = b * a", hyp2 := "a * c = c * a", before := "c = d", tactic := "have h3 := comm_mul h h2", after := "c = d", hypAfter := "a * (b * c) = b * c * a", hypAfterName := "h3" }),
  ("Grp.conj_eq_of_comm", { about := "바꿔도 되는 사이면 켤레는 제자리입니다. 가정 a * b = b * a를 넣으면 a * b * a⁻¹ = b가 나옵니다.",
                            hyp := "a * b = b * a", before := "c = d", tactic := "apply conj_eq_of_comm at h", after := "c = d", hypAfter := "a * b * a⁻¹ = b" }),
  ("Grp.comm_of_conj_eq", { about := "켤레가 제자리면 바꿔도 되는 사이입니다. 가정 a * b * a⁻¹ = b를 넣으면 a * b = b * a가 나옵니다.",
                            hyp := "a * b * a⁻¹ = b", before := "a * b = b * a", tactic := "apply comm_of_conj_eq at h", after := "a * b = b * a", hypAfter := "a * b = b * a" }),
  ("Grp.comm_of_commutator", { about := "교환자가 1이면 바꿔도 되는 사이입니다. 가정 a * b * a⁻¹ * b⁻¹ = 1을 넣으면 a * b = b * a가 나옵니다.",
                               hyp := "a * b * a⁻¹ * b⁻¹ = 1", before := "a * b = b * a", tactic := "apply comm_of_commutator at h", after := "a * b = b * a", hypAfter := "a * b = b * a" }),
  ("Grp.conj_inv", { about := "켤레의 역원은 역원의 켤레입니다. 감싼 a는 그대로 두고 가운데만 뒤집습니다.",
                     before := "(a * b * a⁻¹)⁻¹ = c", tactic := "rw [conj_inv]", after := "a * b⁻¹ * a⁻¹ = c" }),
  ("Rng.add_comm", { about := "환의 규칙: 더하는 순서는 바꿔도 됩니다. 맞는 곳이 여럿이면 바꿀 곳을 골라 주세요. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a + b = c", tactic := "rw [add_comm]", after := "b + a = c" }),
  ("Rng.add_zero", { about := "환의 규칙: 0을 뒤에 더하면 그 수 그대로입니다. ←로 쓰면 a를 a + 0으로 적어 지우개가 받는 모양을 만들 수 있습니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a + 0 + b = c", tactic := "rw [add_zero]", after := "a + b = c" }),
  ("Rng.add_neg", { about := "환의 규칙: 어떤 수에 그 반대수(-)를 더하면 0입니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a + -a + b = c", tactic := "rw [add_neg]", after := "0 + b = c" }),
  ("Rng.add_assoc", { about := "환의 규칙: 세 수를 더할 때 괄호를 앞에서 뒤로 옮겨도 같습니다. ←로 쓰면 뒤에서 앞으로 옮깁니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a + b + c = d", tactic := "rw [add_assoc]", after := "a + (b + c) = d" }),
  ("Rng.sub_def", { about := "빼기의 뜻: a - b는 a에 b의 반대수를 더한 것의 줄임말입니다. ←로 쓰면 a + -b를 a - b로 줄여 적습니다.", before := "a - b = c", tactic := "rw [sub_def]", after := "a + -b = c" }),
  ("Rng.zero_add", { about := "0을 앞에 더해도 그 수 그대로입니다. add_zero의 짝입니다.", before := "0 + a + b = c", tactic := "rw [zero_add]", after := "a + b = c" }),
  ("Rng.neg_add", { about := "반대수를 앞에 더해도 0입니다. add_neg의 짝입니다.", before := "-a + a + b = c", tactic := "rw [neg_add]", after := "0 + b = c" }),
  ("Rng.add_neg_cancel_right", { about := "더했다가 그 반대수를 더하면 제자리로 돌아옵니다.", before := "a + b + -b = c", tactic := "rw [add_neg_cancel_right]", after := "a = c" }),
  ("Rng.neg_add_cancel_left", { about := "앞에 더한 것을 그 반대수로 앞에서 되돌립니다. have로 꺼내 쓰면 지우개를 만드는 재료가 됩니다.", before := "-a + (a + b) = c", tactic := "rw [neg_add_cancel_left]", after := "b = c" }),
  ("Rng.add_left_cancel", { about := "지우개: 등식의 양변이 같은 수로 시작하면 그 수를 지울 수 있습니다. 가정 a + b = a + c를 넣으면 b = c가 나옵니다.", hyp := "a + b = a + c", before := "b = c", tactic := "apply add_left_cancel at h", after := "b = c", hypAfter := "b = c" }),
  ("Rng.add_right_cancel", { about := "지우개: 등식의 양변이 같은 수로 끝나면 그 수를 지울 수 있습니다. 가정 b + a = c + a를 넣으면 b = c가 나옵니다.", hyp := "b + a = c + a", before := "b = c", tactic := "apply add_right_cancel at h", after := "b = c", hypAfter := "b = c" }),
  ("Rng.neg_unique", { about := "a에 더해서 0이 되는 수는 -a 하나뿐입니다. 가정 a + b = 0을 넣으면 -a = b가 나옵니다. 목표가 -(무엇) = (무엇) 모양일 때 대면 \"둘을 더하면 0인가\"로 바뀝니다.", before := "-a = b", tactic := "apply neg_unique", after := "a + b = 0" }),
  ("Rng.neg_neg", { about := "반대수의 반대수는 제자리입니다. ←로 쓰면 a를 - -a로 적어 -a에 대한 가정이 들어갈 자리를 만듭니다.", before := "- -a + b = c", tactic := "rw [neg_neg]", after := "a + b = c" }),
  ("Rng.neg_zero", { about := "0의 반대수는 0입니다.", before := "-0 + a = b", tactic := "rw [neg_zero]", after := "0 + a = b" }),
  ("Rng.neg_inj", { about := "반대수가 같으면 원래 수도 같습니다. 가정 -a = -b를 넣으면 a = b가 나옵니다.", hyp := "-a = -b", before := "a = b", tactic := "apply neg_inj at h", after := "a = b", hypAfter := "a = b" }),
  ("Rng.neg_add_distrib", { about := "합의 반대수는 반대수의 합입니다. 군의 양말과 신발과 달리 순서가 뒤집히지 않습니다.", before := "-(a + b) = c", tactic := "rw [neg_add_distrib]", after := "-a + -b = c" }),
  ("Rng.sub_self", { about := "같은 수를 빼면 0입니다.", before := "a - a + b = c", tactic := "rw [sub_self]", after := "0 + b = c" }),
  ("Rng.sub_add_cancel", { about := "뺐다가 같은 수를 더하면 제자리입니다.", before := "a - b + b = c", tactic := "rw [sub_add_cancel]", after := "a = c" }),
  ("Rng.add_sub_cancel", { about := "더했다가 같은 수를 빼면 제자리입니다.", before := "a + b - b = c", tactic := "rw [add_sub_cancel]", after := "a = c" }),
  ("Rng.eq_of_sub_eq_zero", { about := "빼서 0이면 같은 수입니다. 가정 a - b = 0을 넣으면 a = b가 나옵니다.", hyp := "a - b = 0", before := "a = b", tactic := "apply eq_of_sub_eq_zero at h", after := "a = b", hypAfter := "a = b" }),
  ("Rng.neg_sub", { about := "a - b의 반대수는 거꾸로 뺀 b - a입니다.", before := "-(a - b) = c", tactic := "rw [neg_sub]", after := "b - a = c" }),
  ("Rng.sub_add_sub", { about := "징검다리: a - b와 b - c를 더하면 가운데의 b가 사라지고 a - c가 남습니다.", before := "a - b + (b - c) = d", tactic := "rw [sub_add_sub]", after := "a - c = d" }),
  ("Rng.add_mul", { about := "환의 규칙: 앞쪽의 합에 곱한 것은 하나씩 곱해 더한 것과 같습니다(나눠 주기). ←로 쓰면 묶습니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "(a + b) * c = d", tactic := "rw [add_mul]", after := "a * c + b * c = d" }),
  ("Rng.one_mul", { about := "환의 규칙: 1을 앞에 곱해도 그 수 그대로입니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "1 * a + b = c", tactic := "rw [one_mul]", after := "a + b = c" }),
  ("Rng.mul_add", { about := "환의 규칙: 뒤쪽의 합에 곱한 것도 나눠 줍니다. ←로 쓰면 묶습니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a * (b + c) = d", tactic := "rw [mul_add]", after := "a * b + a * c = d" }),
  ("Rng.mul_one", { about := "환의 규칙: 1을 뒤에 곱하면 그 수 그대로입니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a * 1 + b = c", tactic := "rw [mul_one]", after := "a + b = c" }),
  ("Rng.eq_zero_of_add_self", { about := "자기를 더해도 그대로인 수는 0뿐입니다. 가정 a + a = a를 넣으면 a = 0이 나옵니다. 목표가 (무엇) = 0일 때 apply로 대면 \"자기를 더해도 그대로인가\"로 바뀝니다.", hyp := "a + a = a", before := "a = 0", tactic := "apply eq_zero_of_add_self at h", after := "a = 0", hypAfter := "a = 0" }),
  ("Rng.mul_zero", { about := "0을 곱하면 0입니다. 규칙이 아니라 나눠 주는 규칙에서 나온 정리입니다.", before := "a * 0 + b = c", tactic := "rw [mul_zero]", after := "0 + b = c" }),
  ("Rng.zero_mul", { about := "0에 무엇을 곱해도 0입니다. mul_zero의 짝입니다.", before := "0 * a + b = c", tactic := "rw [zero_mul]", after := "0 + b = c" }),
  ("Rng.eq_neg_of_add_eq_zero", { about := "더해서 0이면 반대수입니다. 가정 a + b = 0을 넣으면 b = -a가 나옵니다. 목표가 (무엇) = -(무엇) 모양일 때 apply로 대면 \"둘을 더하면 0인가\"로 바뀝니다.", hyp := "a + b = 0", before := "b = -a", tactic := "apply eq_neg_of_add_eq_zero at h", after := "b = -a", hypAfter := "b = -a" }),
  ("Rng.mul_neg", { about := "곱 안의 반대수는 밖으로 나옵니다.", before := "a * -b = c", tactic := "rw [mul_neg]", after := "-(a * b) = c" }),
  ("Rng.neg_mul", { about := "앞쪽의 반대수도 밖으로 나옵니다. mul_neg의 짝입니다.", before := "-a * b = c", tactic := "rw [neg_mul]", after := "-(a * b) = c" }),
  ("Rng.neg_mul_neg", { about := "반대수끼리 곱하면 반대수가 사라집니다. \"음수 곱하기 음수는 양수\"입니다.", before := "-a * -b = c", tactic := "rw [neg_mul_neg]", after := "a * b = c" }),
  ("Rng.mul_sub", { about := "차에 곱한 것도 나눠 줍니다.", before := "a * (b - c) = d", tactic := "rw [mul_sub]", after := "a * b - a * c = d" }),
  ("Rng.sub_mul", { about := "앞쪽의 차에 곱한 것도 나눠 줍니다. mul_sub의 짝입니다.", before := "(a - b) * c = d", tactic := "rw [sub_mul]", after := "a * c - b * c = d" }),
  ("Rng.mul_comm", { about := "순서를 바꿔도 되는 환의 규칙: 곱하는 순서는 바꿔도 됩니다. 맞는 곳이 여럿이면 바꿀 곳을 골라 주세요. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a * b = c", tactic := "rw [mul_comm]", after := "b * a = c" }),
  ("Rng.mul_assoc", { about := "환의 규칙: 세 수를 곱할 때 괄호를 앞에서 뒤로 옮겨도 같습니다. ←로 쓰면 뒤에서 앞으로 옮깁니다. 환이라면 지키는 규칙이라 증명하지 않고 받아들입니다.", before := "a * b * c = d", tactic := "rw [mul_assoc]", after := "a * (b * c) = d" }),
  ("Rng.mul_left_comm", { about := "괄호 밖의 수와 괄호 안의 앞 수를 바꿉니다. 긴 곱에서 같은 것끼리 모을 때 씁니다.", before := "a * (b * c) = d", tactic := "rw [mul_left_comm]", after := "b * (a * c) = d" }),
  ("Rng.mul_mul_self", { about := "곱의 제곱은 제곱의 곱입니다.", before := "a * b * (a * b) = c", tactic := "rw [mul_mul_self]", after := "a * a * (b * b) = c" }),
  ("Rng.inv_unique", { about := "곱해서 1이 되는 짝(역수)은 하나뿐입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "a * b = 1", hyp2 := "a * c = 1", before := "b = c", tactic := "have h3 := inv_unique h h2", after := "b = c", hypAfter := "b = c", hypAfterName := "h3" }),
  ("Rng.add_mul_sub", { about := "합과 차의 곱은 제곱의 차입니다.", before := "(a + b) * (a - b) = c", tactic := "rw [add_mul_sub]", after := "a * a - b * b = c" }),
  ("MyNat.two_le_of_prime", { about := "소수는 2 이상입니다. 가정 Prime p를 넣으면 2 ≤ p가 나옵니다. 소수의 뒤 문장(약수는 1과 자기 자신뿐)도 쓸 일이 있으면 cases로 가르세요.",
                              hyp := "Prime p", before := "2 ≤ p", tactic := "apply two_le_of_prime at h", after := "2 ≤ p", hypAfter := "2 ≤ p", vars := ["p", "d", "n", "a", "b"] }),
  ("MyNat.dvd_prime", { about := "소수의 약수는 1이거나 자기 자신입니다. 가정 Prime p와 d ∣ p를 받는 카드라서 have로 씁니다. 나온 \"또는\" 가정은 cases로 가릅니다.",
                        hyp := "Prime p", hyp2 := "d ∣ p", before := "d = 1 ∨ d = p", tactic := "have h3 := dvd_prime h h2", after := "d = 1 ∨ d = p", hypAfter := "d = 1 ∨ d = p", hypAfterName := "h3", vars := ["p", "d", "n", "a", "b"] }),
  ("MyNat.not_prime_one", { about := "1은 소수가 아닙니다. 소수는 2 이상이기 때문입니다. 가정 Prime 1을 넣으면 False(거짓)가 나옵니다.",
                            hyp := "Prime 1", before := "a = b", tactic := "apply not_prime_one at h", after := "a = b", hypAfter := "False" }),
  ("MyNat.two_ne_one", { about := "2는 1이 아닙니다. 가정 2 = 1을 넣으면 False(거짓)가 나옵니다. 소수의 약수를 가르다 나오는 \"2 = 1\" 갈래를 닫을 때 씁니다.",
                         hyp := "(2 : MyNat) = 1", before := "a = b", tactic := "apply two_ne_one at h", after := "a = b", hypAfter := "False" }),
  ("MyNat.eq_zero_of_zero_dvd", { about := "0이 나누는 수는 0뿐입니다. 0에 무엇을 곱해도 0이기 때문입니다. 가정 0 ∣ a를 넣으면 a = 0이 나옵니다.",
                                  hyp := "0 ∣ a", before := "a = 0", tactic := "apply eq_zero_of_zero_dvd at h", after := "a = 0", hypAfter := "a = 0" }),
  ("MyNat.le_of_dvd", { about := "약수는 그 수보다 크지 않습니다. 다만 0은 모든 수의 배수라서, a ∣ b이면 a ≤ b이거나 b = 0입니다. 가정을 넣으면 \"또는\" 가정이 나오고, cases로 가릅니다.",
                        hyp := "a ∣ b", before := "c = d", tactic := "apply le_of_dvd at h", after := "c = d", hypAfter := "a ≤ b ∨ b = 0" }),
  ("MyNat.le_two", { about := "2 이하인 수는 0, 1, 2뿐입니다. 가정 a ≤ 2를 넣으면 세 경우의 \"또는\" 가정이 나옵니다. cases로 가르면 a = 0과 나머지(a = 1 ∨ a = 2)로 나뉩니다.",
                     hyp := "a ≤ 2", before := "c = d", tactic := "apply le_two at h", after := "c = d", hypAfter := "a = 0 ∨ a = 1 ∨ a = 2" }),
  ("MyNat.dvd_two", { about := "2의 약수는 1과 2뿐입니다. 가정 d ∣ 2를 넣으면 d = 1 ∨ d = 2가 나옵니다.",
                      hyp := "d ∣ 2", before := "a = b", tactic := "apply dvd_two at h", after := "a = b", hypAfter := "d = 1 ∨ d = 2" }),
  ("MyNat.prime_two", { about := "2는 소수입니다. 가장 작은 소수이고, 하나뿐인 짝수 소수입니다.",
                        before := "Prime 2", tactic := "apply prime_two", after := "" }),
  ("MyNat.dvd_one", { about := "1의 약수는 1뿐입니다. 가정 d ∣ 1을 넣으면 d = 1이 나옵니다.",
                      hyp := "d ∣ 1", before := "a = b", tactic := "apply dvd_one at h", after := "a = b", hypAfter := "d = 1" }),
  ("MyNat.coprime_succ", { about := "이웃한 두 수 n과 succ n을 모두 나누는 수는 1뿐입니다. 가정 둘을 받는 카드라서 have로 씁니다. 소수는 1이 아니니, 어떤 소수도 이웃한 두 수를 함께 나누지 못합니다.",
                           hyp := "d ∣ n", hyp2 := "d ∣ succ n", before := "d = 1", tactic := "have h3 := coprime_succ h h2", after := "d = 1", hypAfter := "d = 1", hypAfterName := "h3" }),
  ("MyNat.even_prime", { about := "짝수인 소수는 2뿐입니다. 가정 Prime p와 2 ∣ p를 받는 카드라서 have로 씁니다.",
                         hyp := "Prime p", hyp2 := "2 ∣ p", before := "p = 2", tactic := "have h3 := even_prime h h2", after := "p = 2", hypAfter := "p = 2", hypAfterName := "h3", vars := ["p", "d", "n", "a", "b"] }),
  ("MyNat.fact_zero", { about := "계승의 규칙 1: 0의 계승은 1입니다. 아무것도 곱하지 않은 값이 1이기 때문입니다. 계승은 이 규칙과 fact_succ 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                        before := "fact 0 * a = b", tactic := "rw [fact_zero]", after := "1 * a = b" }),
  ("MyNat.fact_succ", { about := "계승의 규칙 2: 다음 수(succ n)의 계승은 n의 계승에 succ n을 곱한 것입니다. 계승은 이 규칙과 fact_zero 두 장으로 정해집니다. 정의라서 증명하지 않고 받아들입니다.",
                        before := "fact (succ n) = a", tactic := "rw [fact_succ]", after := "succ n * fact n = a" }),
  ("MyNat.fact_one", { about := "1의 계승은 1입니다.",
                       before := "fact 1 * a = b", tactic := "rw [fact_one]", after := "1 * a = b" }),
  ("MyNat.fact_pos", { about := "계승은 언제나 1 이상입니다. 1 이상인 수만 곱하기 때문입니다. have로 꺼내 쓸 때는 수를 넣습니다.",
                       before := "1 ≤ fact n", tactic := "apply fact_pos", after := "" }),
  ("MyNat.dvd_fact", { about := "1 이상이고 n 이하인 수 d는 n의 계승을 나눕니다. 계승이 1부터 n까지를 모두 곱한 수이기 때문입니다. 가정 1 ≤ d와 d ≤ n을 받는 카드라서 have로 씁니다.",
                       hyp := "1 ≤ d", hyp2 := "d ≤ n", before := "d ∣ fact n", tactic := "have h3 := dvd_fact h h2", after := "d ∣ fact n", hypAfter := "d ∣ fact n", hypAfterName := "h3", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("MyNat.not_two_le_zero", { about := "0은 2 이상이 아닙니다. 가정 2 ≤ 0을 넣으면 False가 나옵니다.",
                                 hyp := "(2 : MyNat) ≤ 0", before := "a = b", tactic := "apply not_two_le_zero at h", after := "a = b", hypAfter := "False", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("MyNat.divisor_or_none", { about := "규칙: 2 이상이면서 n보다 작은 약수는 있거나, 하나도 없습니다(d가 n보다 작다는 것은 succ d ≤ n으로 적습니다). \"있거나 없거나\"는 논리의 규칙입니다. have로 꺼내 놓고 cases로 가릅니다.",
                                 before := "a = b", tactic := "have h := divisor_or_none n", after := "a = b", hypAfter := "(∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n) ∨ ∀ (d : MyNat), d ∣ n → 2 ≤ d → succ d ≤ n → False", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("MyNat.prime_of_no_divisor", { about := "2 이상이고, 2 이상이면서 자기보다 작은 약수가 하나도 없는 수는 소수입니다. 가정 둘을 받는 카드라서 have로 씁니다. 가정을 하나만 넣으면 남은 가정을 기다리는 화살표가 나옵니다.",
                                     hyp := "2 ≤ n", before := "a = b", tactic := "have h2 := prime_of_no_divisor h", after := "a = b", hypAfter := "(∀ (d : MyNat), d ∣ n → 2 ≤ d → succ d ≤ n → False) → Prime n", hypAfterName := "h2", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("MyNat.prime_or_composite", { about := "2 이상인 수는 소수이거나, 2 이상이면서 자기보다 작은 약수를 가집니다(d가 n보다 작다는 것은 succ d ≤ n으로 적습니다). 가정 2 ≤ n을 넣으면 \"또는\" 가정이 나오고, cases로 가릅니다.",
                                 hyp := "2 ≤ n", before := "a = b", tactic := "apply prime_or_composite at h", after := "a = b", hypAfter := "Prime n ∨ ∃ d, d ∣ n ∧ 2 ≤ d ∧ succ d ≤ n", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("MyNat.prime_factor_self", { about := "소수 p의 소인수는 p 자신입니다. 가정 Prime p를 넣으면 \"p에 소인수가 있다\"가 나옵니다.",
                                hyp := "Prime p", before := "a = b", tactic := "apply prime_factor_self at h", after := "a = b", hypAfter := "∃ q, Prime q ∧ q ∣ p", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("MyNat.prime_factor_of_dvd", { about := "d에 소인수가 있고 d가 n을 나누면 n에도 소인수가 있습니다. 약수의 약수는 약수이기 때문입니다. 가정 둘을 받는 카드라서 have로 씁니다.",
                                  hyp := "(Exists fun q => And (Prime q) (q ∣ d))", hypShown := "∃ q, Prime q ∧ q ∣ d", hyp2 := "d ∣ n", before := "a = b", tactic := "have h3 := prime_factor_of_dvd h h2", after := "a = b", hypAfter := "∃ q, Prime q ∧ q ∣ n", hypAfterName := "h3", vars := ["d", "n", "a", "b"] }),
  ("MyNat.exists_prime_factor_lt", { about := "2 이상인 수에는 소인수가 있습니다. 귀납법이 닿도록 \"n보다 작은 m\"(succ m ≤ n)에 대한 말로 넓혀 적었습니다. 가정 succ m ≤ n과 2 ≤ m을 받는 카드라서 have로 씁니다. m 하나에 대해 쓰려면 n 자리에 succ m을 두고 le_refl (succ m)을 넣으세요.",
                                     hyp := "succ m ≤ n", hyp2 := "2 ≤ m", before := "a = b", tactic := "have h3 := exists_prime_factor_lt h h2", after := "a = b", hypAfter := "∃ q, Prime q ∧ q ∣ m", hypAfterName := "h3", vars := ["p", "d", "n", "a", "b", "m", "q"] }),
  ("Rng.vadd_comm", { about := "벡터의 규칙: 벡터를 더하는 순서는 바꿔도 됩니다. 환의 add_comm과 같은 규칙이고, 벡터의 것이라 이름 앞에 v가 붙습니다.",
                                        before := "u + v = w", tactic := "rw [vadd_comm]", after := "v + u = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vadd_zero", { about := "벡터의 규칙: 영벡터 0을 더해도 그대로입니다. 여기서 0은 수가 아니라 벡터입니다.",
                                        before := "u + 0 = v", tactic := "rw [vadd_zero]", after := "u = v", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.zero_vadd", { about := "영벡터를 앞에 더해도 그대로입니다.",
                                        before := "0 + u = v", tactic := "rw [zero_vadd]", after := "u = v", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vadd_assoc", { about := "벡터의 규칙: 벡터 셋을 더할 때 괄호는 어디에 쳐도 됩니다.",
                                        before := "u + v + w = 0", tactic := "rw [vadd_assoc]", after := "u + (v + w) = 0", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vadd_neg", { about := "벡터의 규칙: -v는 v의 반대 벡터입니다. v에 더하면 영벡터가 됩니다.",
                                        before := "u + -u = v", tactic := "rw [vadd_neg]", after := "0 = v", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vsub_def", { about := "벡터의 빼기 u - v는 u + -v를 줄여 적은 것입니다. 빼기가 든 식은 이 카드로 풀어서 다루고, 거꾸로 쓰면 다시 묶습니다.",
                                        before := "u - v = w", tactic := "rw [vsub_def]", after := "u + -v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vsub_self", { about := "벡터에서 자기를 빼면 영벡터입니다.",
                                        before := "u - u = v", tactic := "rw [vsub_self]", after := "0 = v", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.add_smul", { about := "늘이기의 규칙: (a + b)배는 a배와 b배를 더한 것입니다. 수 쪽으로 나눠 줍니다.",
                                        before := "(a + b) * v = u", tactic := "rw [add_smul]", after := "a * v + b * v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.one_smul", { about := "늘이기의 규칙: 1배 한 벡터는 그대로입니다.",
                                        before := "(1 : R) * v = u", tactic := "rw [one_smul]", after := "v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.two_smul", { about := "(1 + 1)배 한 벡터는 그 벡터를 두 번 더한 것입니다.",
                                        before := "((1 : R) + 1) * v = u", tactic := "rw [two_smul]", after := "v + v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vneg_vadd", { about := "반대 벡터를 앞에서 더해도 영벡터입니다.",
                                        before := "-v + v = u", tactic := "rw [vneg_vadd]", after := "0 = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vneg_vadd_cancel_left", { about := "더했던 벡터를 앞에서 도로 뺍니다. -u와 u가 만나 사라집니다.",
                                        before := "-u + (u + v) = w", tactic := "rw [vneg_vadd_cancel_left]", after := "v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.vadd_left_cancel", { about := "지우개: 등식의 양변이 같은 벡터로 시작하면 그 벡터를 지울 수 있습니다. 가정 u + v = u + w를 넣으면 v = w가 나옵니다.",
                                        hyp := "u + v = u + w", before := "v = w", tactic := "apply vadd_left_cancel at h", after := "v = w", hypAfter := "v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.eq_zero_of_vadd_self", { about := "자기를 더해도 그대로인 벡터는 영벡터뿐입니다. 목표가 \"… = 0\"일 때 apply로 대면 \"자기를 더해도 그대로인가\"로 바뀝니다.",
                                        before := "(0 : R) * v = 0", tactic := "apply eq_zero_of_vadd_self", after := "0 * v + 0 * v = 0 * v", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.zero_smul", { about := "수 0을 곱하면 영벡터입니다. 왼쪽의 0은 수이고 오른쪽의 0은 영벡터입니다.",
                                        before := "(0 : R) * v = u", tactic := "rw [zero_smul]", after := "0 = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.smul_add", { about := "늘이기의 규칙: 더한 벡터를 늘이면 늘인 것끼리 더한 것과 같습니다. 벡터 쪽으로 나눠 줍니다.",
                                        before := "a * (u + v) = w", tactic := "rw [smul_add]", after := "a * u + a * v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.smul_zero", { about := "영벡터는 몇 배를 해도 영벡터입니다.",
                                        before := "a * (0 : V) = u", tactic := "rw [smul_zero]", after := "0 = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.eq_vneg_of_vadd_eq_zero", { about := "u에 더해서 영벡터가 되는 벡터는 -u입니다. 목표가 \"… = -u\"일 때 apply로 대면 \"더하면 영벡터인가\"로 바뀝니다.",
                                        before := "-a * v = -(a * v)", tactic := "apply eq_vneg_of_vadd_eq_zero", after := "a * v + -a * v = 0", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.neg_smul", { about := "-a배 한 벡터는 a배 한 벡터의 반대 벡터입니다.",
                                        before := "-a * v = u", tactic := "rw [neg_smul]", after := "-(a * v) = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.neg_one_smul", { about := "-1배 한 벡터는 반대 벡터입니다. 거꾸로 쓰면 반대 벡터를 -1배로 바꿔 곱하기의 규칙을 쓸 수 있습니다.",
                                        before := "(-1 : R) * v = u", tactic := "rw [neg_one_smul]", after := "-v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.smul_neg", { about := "반대 벡터를 a배 하면 a배 한 벡터의 반대 벡터입니다.",
                                        before := "a * -v = u", tactic := "rw [smul_neg]", after := "-(a * v) = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.mul_smul", { about := "늘이기의 규칙: (a * b)배는 b배 한 뒤 a배 한 것입니다.",
                                        before := "a * b * v = u", tactic := "rw [mul_smul]", after := "a * (b * v) = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.smul_comm", { about := "두 번 늘일 때 순서는 바꿔도 됩니다.",
                                        before := "a * (b * v) = u", tactic := "rw [smul_comm]", after := "b * (a * v) = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.smul_sub", { about := "뺀 벡터를 늘이면 늘인 것끼리 뺀 것과 같습니다.",
                                        before := "a * (u - v) = w", tactic := "rw [smul_sub]", after := "a * u - a * v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.sub_smul", { about := "(a - b)배는 a배에서 b배를 뺀 것입니다.",
                                        before := "(a - b) * v = u", tactic := "rw [sub_smul]", after := "a * v - b * v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.eq_of_vsub_eq_zero", { about := "뺀 것이 영벡터이면 두 벡터는 같습니다. 가정 u - v = 0을 넣으면 u = v가 나옵니다.",
                                        hyp := "u - v = 0", before := "a = b", tactic := "apply eq_of_vsub_eq_zero at h", after := "a = b", hypAfter := "u = v", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.f_add", { about := "선형사상의 규칙 1: f는 더한 것을 더한 것으로 보냅니다.",
                                        before := "f (u + v) = w", tactic := "rw [f_add]", after := "f u + f v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.f_smul", { about := "선형사상의 규칙 2: 늘인 것을 보내면 보낸 것을 늘인 것과 같습니다. 수가 f 밖으로 나옵니다.",
                                        before := "f (a * v) = u", tactic := "rw [f_smul]", after := "a * f v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.f_zero", { about := "f는 영벡터를 영벡터로 보냅니다.",
                                        before := "f 0 = u", tactic := "rw [f_zero]", after := "0 = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.f_neg", { about := "f는 반대 벡터를 반대 벡터로 보냅니다.",
                                        before := "f (-v) = u", tactic := "rw [f_neg]", after := "-f v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.f_sub", { about := "f는 뺀 것을 뺀 것으로 보냅니다.",
                                        before := "f (u - v) = w", tactic := "rw [f_sub]", after := "f u - f v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.f_sub_eq_zero", { about := "f가 두 벡터를 같은 곳으로 보내면, 둘의 차는 영벡터로 갑니다. 가정 f u = f v를 넣으면 f (u - v) = 0이 나옵니다.",
                                        hyp := "f u = f v", before := "a = b", tactic := "apply f_sub_eq_zero at h", after := "a = b", hypAfter := "f (u - v) = 0", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.g_add", { about := "둘째 선형사상 g의 규칙 1: g는 더한 것을 더한 것으로 보냅니다.",
                                        before := "g (u + v) = w", tactic := "rw [g_add]", after := "g u + g v = w", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.g_smul", { about := "둘째 선형사상 g의 규칙 2: 늘인 것을 보내면 보낸 것을 늘인 것과 같습니다.",
                                        before := "g (a * v) = u", tactic := "rw [g_smul]", after := "a * g v = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.g_zero", { about := "g는 영벡터를 영벡터로 보냅니다.",
                                        before := "g 0 = u", tactic := "rw [g_zero]", after := "0 = u", binders := "(a b : R) (u v w : V)", vars := ["a", "b", "u", "v", "w"] }),
  ("Rng.P_add", { about := "확률의 규칙: 함께 일어날 수 없는 두 사건은 확률을 더합니다. apply로 목표 P (A ∪ B) = P A + P B에 대면 \"겹치지 않는가\"가 남고, 가정 A ∩ B = ∅에 대면 그 가정이 확률의 식으로 바뀝니다.",
                                        hyp := "A ∩ B = ∅", before := "P (A ∪ B) = a", tactic := "apply P_add at h", after := "P (A ∪ B) = a", hypAfter := "P (A ∪ B) = P A + P B", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.univ_inter", { about := "반드시 일어나는 사건을 앞에서 \"그리고\"로 묶어도 그대로입니다.",
                                        before := "P (Ω ∩ A) = a", tactic := "rw [univ_inter]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_comm", { about := "사건의 규칙: \"A 또는 B\"와 \"B 또는 A\"는 같은 사건입니다.",
                                        before := "P (A ∪ B) = a", tactic := "rw [union_comm]", after := "P (B ∪ A) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_empty", { about := "사건의 규칙: 일어날 수 없는 사건과 \"또는\"으로 묶어도 그대로입니다.",
                                        before := "P (A ∪ ∅) = a", tactic := "rw [union_empty]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_union", { about := "사건의 규칙: ∩를 ∪ 위로 나눠 줍니다. 환의 mul_add와 같은 모양입니다.",
                                        before := "P (A ∩ (B ∪ C)) = a", tactic := "rw [inter_union]", after := "P (A ∩ B ∪ A ∩ C) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_assoc", { about := "사건의 규칙: ∩를 셋에 쓸 때 괄호를 옮겨도 같은 사건입니다.",
                                        before := "P (A ∩ B ∩ C) = a", tactic := "rw [inter_assoc]", after := "P (A ∩ (B ∩ C)) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_empty", { about := "일어날 수 없는 사건과 \"그리고\"로 묶으면 일어날 수 없는 사건입니다.",
                                        before := "P (A ∩ ∅) = a", tactic := "rw [inter_empty]", after := "P ∅ = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_distrib", { about := "사건의 규칙: ∪를 ∩ 위로 나눠 줍니다. inter_union의 짝이고, 환에는 없는 규칙입니다. have에 올리고 사건 셋을 넣어 가정으로 꺼내 쓰기도 합니다.",
                                        before := "P (A ∪ B ∩ C) = a", tactic := "rw [union_distrib]", after := "P ((A ∪ B) ∩ (A ∪ C)) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_self", { about := "\"A 또는 A\"는 A입니다.",
                                        before := "P (A ∪ A) = a", tactic := "rw [union_self]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_assoc", { about := "사건의 규칙: ∪를 셋에 쓸 때 괄호를 옮겨도 같은 사건입니다.",
                                        before := "P (A ∪ B ∪ C) = a", tactic := "rw [union_assoc]", after := "P (A ∪ (B ∪ C)) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_univ", { about := "반드시 일어나는 사건과 \"또는\"으로 묶으면 반드시 일어나는 사건입니다.",
                                        before := "P (A ∪ Ω) = a", tactic := "rw [union_univ]", after := "P Ω = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_inter", { about := "∩를 뒤에서 나눠 줍니다. inter_union을 뒤집어 놓은 것입니다.",
                                        before := "P ((A ∪ B) ∩ C) = a", tactic := "rw [union_inter]", after := "P (A ∩ C ∪ B ∩ C) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.compl_unique", { about := "여사건은 하나뿐입니다. A와 함께 일어날 수 없고 A와 합치면 Ω인 사건은 Aᶜ입니다. have에 올리고 가정 둘을 넣으면 B = Aᶜ가 나옵니다.",
                                        hyp := "A ∩ B = ∅", hyp2 := "A ∪ B = Ω", before := "P B = a", tactic := "have h3 := compl_unique h h2", after := "P B = a", hypAfter := "B = Aᶜ", hypAfterName := "h3", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_compl", { about := "사건의 규칙: A와 A의 여사건은 함께 일어날 수 없습니다. have에 올리고 사건을 넣어 가정으로 꺼내 쓰기도 합니다.",
                                        before := "P (A ∩ Aᶜ) = a", tactic := "rw [inter_compl]", after := "P ∅ = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_compl", { about := "사건의 규칙: A와 A의 여사건 가운데 하나는 반드시 일어납니다.",
                                        before := "P (A ∪ Aᶜ) = a", tactic := "rw [union_compl]", after := "P Ω = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_univ", { about := "확률의 규칙: 반드시 일어나는 사건 Ω의 확률은 1입니다.",
                                        before := "P Ω = a", tactic := "rw [P_univ]", after := "1 = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_compl_add", { about := "일어날 확률과 일어나지 않을 확률을 더하면 1입니다.",
                                        before := "P A + P Aᶜ = a", tactic := "rw [P_compl_add]", after := "1 = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_compl", { about := "일어나지 않을 확률은 1에서 일어날 확률을 뺀 것입니다.",
                                        before := "P Aᶜ = a", tactic := "rw [P_compl]", after := "1 - P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.compl_univ", { about := "반드시 일어나는 사건의 여사건은 일어날 수 없는 사건입니다.",
                                        before := "P Ωᶜ = a", tactic := "rw [compl_univ]", after := "P ∅ = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_empty", { about := "일어날 수 없는 사건의 확률은 0입니다.",
                                        before := "P ∅ = a", tactic := "rw [P_empty]", after := "0 = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.sub_zero", { about := "0을 빼도 그대로입니다.",
                                        before := "a - 0 = P A", tactic := "rw [sub_zero]", after := "a = P A", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.split", { about := "A는 \"A이고 B\"와 \"A이고 B가 아님\"을 합친 것입니다.",
                                        before := "P (A ∩ B ∪ A ∩ Bᶜ) = a", tactic := "rw [split]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.split_disj", { about := "\"A이고 B\"와 \"A이고 B가 아님\"은 함께 일어날 수 없습니다. have에 올리고 사건 둘을 넣어 가정으로 꺼내 씁니다.",
                                        before := "P (A ∩ B ∩ (A ∩ Bᶜ)) = a", tactic := "rw [split_disj]", after := "P ∅ = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_split", { about := "A의 확률은 B가 일어난 쪽과 일어나지 않은 쪽으로 나뉩니다. 거꾸로 쓰면 P A를 두 조각의 합으로 쪼갭니다.",
                                        before := "P (A ∩ B) + P (A ∩ Bᶜ) = a", tactic := "rw [P_split]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_inter_compl", { about := "A는 일어나고 B는 일어나지 않을 확률은, A의 확률에서 둘 다 일어날 확률을 뺀 것입니다.",
                                        before := "P (A ∩ Bᶜ) = a", tactic := "rw [P_inter_compl]", after := "P A - P (A ∩ B) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.union_rest", { about := "A에 \"B 가운데 A가 아닌 부분\"을 합치면 A ∪ B입니다.",
                                        before := "P (A ∪ B ∩ Aᶜ) = a", tactic := "rw [union_rest]", after := "P (A ∪ B) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.rest_disj", { about := "A와 \"B 가운데 A가 아닌 부분\"은 함께 일어날 수 없습니다. have에 올리고 사건 둘을 넣어 가정으로 꺼내 씁니다.",
                                        before := "P (A ∩ (B ∩ Aᶜ)) = a", tactic := "rw [rest_disj]", after := "P ∅ = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_union_rest", { about := "합친 사건의 확률을 겹치지 않는 두 조각으로 나눕니다: A 전체와, B 가운데 A가 아닌 부분.",
                                        before := "P (A ∪ B) = a", tactic := "rw [P_union_rest]", after := "P A + P (B ∩ Aᶜ) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_comm", { about := "사건의 규칙: \"A이고 B\"와 \"B이고 A\"는 같은 사건입니다.",
                                        before := "P (A ∩ B) = a", tactic := "rw [inter_comm]", after := "P (B ∩ A) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_union_add_inter", { about := "포함과 배제: 합친 것의 확률과 겹친 것의 확률을 더하면 두 확률의 합입니다. 겹친 부분을 두 번 세기 때문입니다.",
                                        before := "P (A ∪ B) + P (A ∩ B) = a", tactic := "rw [P_union_add_inter]", after := "P A + P B = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.mul_rule", { about := "조건부 확률의 규칙: B가 일어났을 때 A의 확률(Pc A B)에 B의 확률을 곱하면 둘 다 일어날 확률입니다.",
                                        before := "Pc A B * P B = a", tactic := "rw [mul_rule]", after := "P (A ∩ B) = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_univ", { about := "사건의 규칙: 반드시 일어나는 사건과 \"그리고\"로 묶어도 그대로입니다.",
                                        before := "P (A ∩ Ω) = a", tactic := "rw [inter_univ]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.Pc_univ", { about := "반드시 일어나는 사건을 조건으로 걸면 보통의 확률입니다.",
                                        before := "Pc A Ω = a", tactic := "rw [Pc_univ]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.inter_self", { about := "\"A이고 A\"는 A입니다.",
                                        before := "P (A ∩ A) = a", tactic := "rw [inter_self]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.bayes", { about := "베이즈 정리: 조건을 뒤집습니다. B일 때 A의 확률에 B의 확률을 곱한 것은, A일 때 B의 확률에 A의 확률을 곱한 것과 같습니다.",
                                        before := "Pc A B * P B = a", tactic := "rw [bayes]", after := "Pc B A * P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.P_total", { about := "전체 확률의 법칙: B인 경우와 B가 아닌 경우로 나눠 더하면 A의 확률입니다. 거꾸로 쓰면 P A를 경우로 나눕니다.",
                                        before := "Pc A B * P B + Pc A Bᶜ * P Bᶜ = a", tactic := "rw [P_total]", after := "P A = a", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.indep_compl", { about := "A와 B가 독립이면 A와 B의 여사건도 독립입니다. 목표에 apply로 대면 \"A와 B가 독립인가\"가 남습니다. have에 독립이라는 가정을 넣어 식을 꺼낼 수도 있습니다.",
                                        before := "P (A ∩ Bᶜ) = P A * P Bᶜ", tactic := "apply indep_compl", after := "P (A ∩ B) = P A * P B", binders := "(A B C : Ev) (a : R)", vars := ["A", "B", "C", "a"] }),
  ("Rng.E_add", { about := "기댓값의 규칙: 더한 것의 기댓값은 기댓값을 더한 것입니다.",
                                        before := "E (X + Y) = Z", tactic := "rw [E_add]", after := "E X + E Y = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_zero", { about := "늘 0인 확률변수의 기댓값은 0입니다.",
                                        before := "E 0 = X", tactic := "rw [E_zero]", after := "0 = X", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_neg", { about := "부호를 바꾼 확률변수의 기댓값은 기댓값의 부호를 바꾼 것입니다.",
                                        before := "E (-X) = Y", tactic := "rw [E_neg]", after := "-E X = Y", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_sub", { about := "뺀 것의 기댓값은 기댓값을 뺀 것입니다.",
                                        before := "E (X - Y) = Z", tactic := "rw [E_sub]", after := "E X - E Y = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_one", { about := "기댓값의 규칙: 늘 1인 확률변수의 기댓값은 1입니다.",
                                        before := "E 1 = X", tactic := "rw [E_one]", after := "1 = X", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_E_mul", { about := "기댓값의 규칙: 기댓값은 정해진 수라서 E 밖으로 나옵니다.",
                                        before := "E (E X * Y) = Z", tactic := "rw [E_E_mul]", after := "E X * E Y = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_E", { about := "기댓값의 기댓값은 그대로입니다.",
                                        before := "E (E X) = Y", tactic := "rw [E_E]", after := "E X = Y", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_center", { about := "확률변수에서 그 평균을 뺀 것의 기댓값은 0입니다.",
                                        before := "E (X - E X) = Y", tactic := "rw [E_center]", after := "0 = Y", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.E_mul_E", { about := "뒤에 곱해진 기댓값도 E 밖으로 나옵니다.",
                                        before := "E (X * E Y) = Z", tactic := "rw [E_mul_E]", after := "E X * E Y = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.var_def", { about := "분산의 정의: 제곱의 기댓값에서 기댓값의 제곱을 뺀 것입니다. 거꾸로 쓰면 그 모양을 Var로 묶습니다.",
                                        before := "Var X = Y", tactic := "rw [var_def]", after := "E (X * X) - E X * E X = Y", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.cov_def", { about := "공분산의 정의: 곱의 기댓값에서 기댓값의 곱을 뺀 것입니다. 거꾸로 쓰면 그 모양을 Cov로 묶습니다.",
                                        before := "Cov X Y = Z", tactic := "rw [cov_def]", after := "E (X * Y) - E X * E Y = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.cov_self", { about := "자기 자신과의 공분산은 분산입니다.",
                                        before := "Cov X X = Y", tactic := "rw [cov_self]", after := "Var X = Y", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.cov_comm", { about := "공분산은 순서를 바꿔도 같습니다.",
                                        before := "Cov X Y = Z", tactic := "rw [cov_comm]", after := "Cov Y X = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.cov_center", { about := "공분산은 각자 평균에서 벗어난 값을 곱한 것의 기댓값입니다.",
                                        before := "Cov X Y = Z", tactic := "rw [cov_center]", after := "E ((X - E X) * (Y - E Y)) = Z", binders := "(X Y Z : R)", vars := ["X", "Y", "Z"] }),
  ("Rng.mul_inv", { about := "체의 규칙: 0이 아닌 수에 그 역수(⁻¹)를 곱하면 1입니다. 가정 a ≠ 0을 넣으면 a * a⁻¹ = 1이 나옵니다. 0에는 역수가 없어서, 0이 아니라는 가정을 받아야 쓸 수 있습니다. 체라면 지키는 규칙이라 증명하지 않고 받아들입니다.", hyp := "a ≠ 0", before := "a * a⁻¹ * b = b", tactic := "apply mul_inv at h", after := "a * a⁻¹ * b = b", hypAfter := "a * a⁻¹ = 1" }),
  ("Rng.inv_mul", { about := "0이 아닌 수의 역수를 앞에 곱해도 1입니다. 가정 a ≠ 0을 넣으면 a⁻¹ * a = 1이 나옵니다. mul_inv의 짝입니다.", hyp := "a ≠ 0", before := "a⁻¹ * a * b = b", tactic := "apply inv_mul at h", after := "a⁻¹ * a * b = b", hypAfter := "a⁻¹ * a = 1" }),
  ("Rng.mul_left_cancel", { about := "곱의 지우개: 양변이 0이 아닌 같은 수로 시작하면 그 수를 지울 수 있습니다. 가정 둘(a ≠ 0과 a * b = a * c)을 받는 카드라서 have로 씁니다.", hyp := "a ≠ 0", hyp2 := "a * b = a * c", before := "b = c", tactic := "have h3 := mul_left_cancel h h2", after := "b = c", hypAfter := "b = c", hypAfterName := "h3" }),
  ("Rng.zero_ne_one", { about := "체의 규칙: 0과 1은 다른 수입니다. 가정이 0 = 1 모양이면 이 카드에 넣어 False(거짓)로 바꿀 수 있습니다. 체라면 지키는 규칙이라 증명하지 않고 받아들입니다.", hyp := "(0 : R) = 1", before := "a = b", tactic := "apply zero_ne_one at h", after := "a = b", hypAfter := "False" }),
  ("Rng.ne_zero_of_mul_eq_one", { about := "곱해서 1이 되는 짝이 있는 수는 0이 아닙니다. 가정 a * b = 1을 넣으면 a ≠ 0이 나옵니다.", hyp := "a * b = 1", before := "a ≠ 0", tactic := "apply ne_zero_of_mul_eq_one at h", after := "a ≠ 0", hypAfter := "a ≠ 0" }),
  ("Rng.inv_ne_zero", { about := "0이 아닌 수의 역수도 0이 아닙니다. 가정 a ≠ 0을 넣으면 a⁻¹ ≠ 0이 나옵니다. 역수의 역수를 쓰기 전에 꺼내 둡니다.", hyp := "a ≠ 0", before := "a⁻¹ ≠ 0", tactic := "apply inv_ne_zero at h", after := "a⁻¹ ≠ 0", hypAfter := "a⁻¹ ≠ 0" }),
  ("Rng.inv_inv", { about := "0이 아닌 수는 두 번 뒤집으면 제자리입니다. 가정 a ≠ 0을 넣으면 a⁻¹⁻¹ = a가 나옵니다.", hyp := "a ≠ 0", before := "a⁻¹⁻¹ * b = c", tactic := "apply inv_inv at h", after := "a⁻¹⁻¹ * b = c", hypAfter := "a⁻¹⁻¹ = a" }),
  ("Rng.eq_zero_of_mul_eq_zero", { about := "0이 아닌 수에 곱해서 0이 됐다면 곱한 수가 0입니다. 가정 둘(a ≠ 0과 a * b = 0)을 받는 카드라서 have로 씁니다.", hyp := "a ≠ 0", hyp2 := "a * b = 0", before := "b = 0", tactic := "have h3 := eq_zero_of_mul_eq_zero h h2", after := "b = 0", hypAfter := "b = 0", hypAfterName := "h3" }),
  ("Rng.eq_zero_or_ne", { about := "체의 규칙: 어떤 수든 0이거나 0이 아니거나 둘 중 하나입니다. have에 올리고 수 칸에 a를 넣으면 가정 a = 0 ∨ a ≠ 0이 생깁니다. 그 가정을 cases로 가르면 a가 0일 때와 아닐 때로 나눠 증명할 수 있습니다. 증명하지 않고 받아들입니다.", before := "a * b = c", tactic := "have h := eq_zero_or_ne a", after := "a * b = c", hypAfter := "a = 0 ∨ a ≠ 0" }),
  ("Rng.mul_eq_zero", { about := "곱이 0이면 둘 중 하나는 0입니다. 가정 a * b = 0을 넣으면 a = 0 ∨ b = 0이 나옵니다. 그 가정을 cases로 갈라 쓰면 됩니다.", hyp := "a * b = 0", before := "c = d", tactic := "apply mul_eq_zero at h", after := "c = d", hypAfter := "a = 0 ∨ b = 0" }),
  -- the real number tree
  ("Rng.lt_trans", { about := "순서의 규칙: a < b이고 b < c이면 a < c입니다. 가정 둘을 받는 카드라서 have로 씁니다. 증명하지 않고 받아들입니다.", hyp := "a < b", hyp2 := "b < c", before := "a < c", tactic := "have h3 := lt_trans h h2", after := "a < c", hypAfter := "a < c", hypAfterName := "h3" }),
  ("Rng.lt_irrefl", { about := "순서의 규칙: 어떤 수도 자기보다 작지 않습니다. a < a 꼴의 가정에 대면 False(거짓)가 됩니다. 증명하지 않고 받아들입니다.", hyp := "a < a", before := "c = d", tactic := "apply lt_irrefl at h", after := "c = d", hypAfter := "False" }),
  ("Rng.le_def", { about := "정의: a ≤ b는 a < b ∨ a = b의 줄임말입니다. rw로 줄임말을 풀고, ←를 켜면 다시 묶습니다.", before := "a ≤ b", tactic := "rw [le_def]", after := "a < b ∨ a = b" }),
  ("Rng.lt_trichotomy", { about := "순서의 규칙: 두 수는 작거나, 같거나, 큽니다. have에 올리고 수 둘을 넣으면 그 가정이 생기고, cases로 갈라 씁니다. 증명하지 않고 받아들입니다.", before := "c = d", tactic := "have h := lt_trichotomy a b", after := "c = d", hypAfter := "a < b ∨ a = b ∨ b < a" }),
  ("Rng.add_lt_add_right", { about := "순서의 규칙: 양변의 뒤에 같은 수를 더해도 작다는 그대로입니다. have에 가정과 더할 수를 넣습니다. 증명하지 않고 받아들입니다.", hyp := "a < b", before := "a + c < b + c", tactic := "have h2 := add_lt_add_right h c", after := "a + c < b + c", hypAfter := "a + c < b + c", hypAfterName := "h2" }),
  ("Rng.mul_pos", { about := "순서의 규칙: 양수끼리 곱하면 양수입니다. 가정 둘을 받는 카드라서 have로 씁니다. 증명하지 않고 받아들입니다.", hyp := "0 < a", hyp2 := "0 < b", before := "0 < a * b", tactic := "have h3 := mul_pos h h2", after := "0 < a * b", hypAfter := "0 < a * b", hypAfterName := "h3" }),
  ("Rng.half_def", { about := "정의: half(반)는 1 + 1의 역수입니다. rw로 half를 풀어 씁니다.", before := "a * half = b", tactic := "rw [half_def]", after := "a * (1 + 1)⁻¹ = b" }),
  ("Rng.abs_of_nonneg", { about := "절댓값의 정의 1: 0 이상인 수의 절댓값은 그 수입니다. 가정 0 ≤ a를 넣으면 abs a = a가 나옵니다.", hyp := "0 ≤ a", before := "abs a = a", tactic := "apply abs_of_nonneg at h", after := "abs a = a", hypAfter := "abs a = a" }),
  ("Rng.abs_of_neg", { about := "절댓값의 정의 2: 음수의 절댓값은 부호를 뗀 수입니다. 가정 a < 0을 넣으면 abs a = -a가 나옵니다.", hyp := "a < 0", before := "abs a = -a", tactic := "apply abs_of_neg at h", after := "abs a = -a", hypAfter := "abs a = -a" }),
  ("Rng.lt_asymm", { about := "a < b이면서 b < a일 수는 없습니다. 두 가정을 넣으면 False(거짓)가 나옵니다.", hyp := "a < b", hyp2 := "b < a", before := "c = d", tactic := "have h3 := lt_asymm h h2", after := "c = d", hypAfter := "False", hypAfterName := "h3" }),
  ("Rng.ne_of_gt", { about := "작은 수와 큰 수는 다릅니다. 가정 a < b를 넣으면 b ≠ a가 나옵니다. 양수가 0이 아니라는 것을 꺼낼 때 씁니다.", hyp := "a < b", before := "b ≠ a", tactic := "apply ne_of_gt at h", after := "b ≠ a", hypAfter := "b ≠ a" }),
  ("Rng.le_of_lt", { about := "작으면 작거나 같습니다. 가정 a < b를 a ≤ b로 바꾸거나, 목표 a ≤ b를 a < b로 바꿉니다.", hyp := "a < b", before := "a ≤ b", tactic := "apply le_of_lt at h", after := "a ≤ b", hypAfter := "a ≤ b" }),
  ("Rng.le_refl", { about := "모든 수는 자기보다 작거나 같습니다. 목표가 a ≤ a이면 이 카드로 끝냅니다.", before := "c = d", tactic := "have h := le_refl a", after := "c = d", hypAfter := "a ≤ a" }),
  ("Rng.lt_of_le_of_lt", { about := "a ≤ b와 b < c를 이으면 a < c입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "a ≤ b", hyp2 := "b < c", before := "a < c", tactic := "have h3 := lt_of_le_of_lt h h2", after := "a < c", hypAfter := "a < c", hypAfterName := "h3" }),
  ("Rng.lt_of_lt_of_le", { about := "a < b와 b ≤ c를 이으면 a < c입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "a < b", hyp2 := "b ≤ c", before := "a < c", tactic := "have h3 := lt_of_lt_of_le h h2", after := "a < c", hypAfter := "a < c", hypAfterName := "h3" }),
  ("Rng.le_trans", { about := "a ≤ b와 b ≤ c를 이으면 a ≤ c입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "a ≤ b", hyp2 := "b ≤ c", before := "a ≤ c", tactic := "have h3 := le_trans h h2", after := "a ≤ c", hypAfter := "a ≤ c", hypAfterName := "h3" }),
  ("Rng.le_or_lt", { about := "두 수 a, b에 대해 a ≤ b이거나 b < a입니다. have에 올리고 수 둘을 넣은 뒤 cases로 갈라 씁니다.", before := "c = d", tactic := "have h := le_or_lt a b", after := "c = d", hypAfter := "a ≤ b ∨ b < a" }),
  ("Rng.le_antisymm", { about := "a ≤ b이고 b ≤ a이면 a = b입니다. 두 수가 같다는 것을 부등식 둘로 보일 때 씁니다.", hyp := "a ≤ b", hyp2 := "b ≤ a", before := "a = b", tactic := "have h3 := le_antisymm h h2", after := "a = b", hypAfter := "a = b", hypAfterName := "h3" }),
  ("Rng.add_lt_add_left", { about := "양변의 앞에 같은 수를 더해도 작다는 그대로입니다. have에 가정과 더할 수를 넣습니다.", hyp := "a < b", before := "c + a < c + b", tactic := "have h2 := add_lt_add_left h c", after := "c + a < c + b", hypAfter := "c + a < c + b", hypAfterName := "h2" }),
  ("Rng.add_lt_add", { about := "작다 둘을 변끼리 더합니다. a < b이고 c < d이면 a + c < b + d입니다.", hyp := "a < b", hyp2 := "c < d", before := "a + c < b + d", tactic := "have h3 := add_lt_add h h2", after := "a + c < b + d", hypAfter := "a + c < b + d", hypAfterName := "h3" }),
  ("Rng.neg_pos_of_neg", { about := "음수의 반대수는 양수입니다. 가정 a < 0을 넣으면 0 < -a가 나옵니다.", hyp := "a < 0", before := "0 < -a", tactic := "apply neg_pos_of_neg at h", after := "0 < -a", hypAfter := "0 < -a" }),
  ("Rng.neg_neg_of_pos", { about := "양수의 반대수는 음수입니다. 가정 0 < a를 넣으면 -a < 0이 나옵니다.", hyp := "0 < a", before := "-a < 0", tactic := "apply neg_neg_of_pos at h", after := "-a < 0", hypAfter := "-a < 0" }),
  ("Rng.sub_pos", { about := "a < b이면 b - a는 양수입니다. 부등식을 0과 견주는 꼴로 바꿉니다.", hyp := "a < b", before := "0 < b - a", tactic := "apply sub_pos at h", after := "0 < b - a", hypAfter := "0 < b - a" }),
  ("Rng.lt_of_sub_pos", { about := "b - a가 양수이면 a < b입니다. sub_pos를 거꾸로 간 카드입니다.", hyp := "0 < b - a", before := "a < b", tactic := "apply lt_of_sub_pos at h", after := "a < b", hypAfter := "a < b" }),
  ("Rng.neg_lt_neg", { about := "양변에 반대수를 붙이면 부등호가 뒤집힙니다. 가정 a < b를 넣으면 -b < -a가 나옵니다.", hyp := "a < b", before := "-b < -a", tactic := "apply neg_lt_neg at h", after := "-b < -a", hypAfter := "-b < -a" }),
  ("Rng.add_le_add_right", { about := "≤의 양변 뒤에 같은 수를 더합니다. have에 가정과 더할 수를 넣습니다.", hyp := "a ≤ b", before := "a + c ≤ b + c", tactic := "have h2 := add_le_add_right h c", after := "a + c ≤ b + c", hypAfter := "a + c ≤ b + c", hypAfterName := "h2" }),
  ("Rng.add_le_add", { about := "≤ 둘을 변끼리 더합니다. a ≤ b이고 c ≤ d이면 a + c ≤ b + d입니다.", hyp := "a ≤ b", hyp2 := "c ≤ d", before := "a + c ≤ b + d", tactic := "have h3 := add_le_add h h2", after := "a + c ≤ b + d", hypAfter := "a + c ≤ b + d", hypAfterName := "h3" }),
  ("Rng.not_lt_of_le", { about := "a ≤ b와 b < a는 함께 있을 수 없습니다. 두 가정을 넣으면 False(거짓)가 나옵니다.", hyp := "a ≤ b", hyp2 := "b < a", before := "c = d", tactic := "have h3 := not_lt_of_le h h2", after := "c = d", hypAfter := "False", hypAfterName := "h3" }),
  ("Rng.lt_or_gt_of_ne", { about := "두 수가 다르면 한쪽이 더 작습니다. 가정 a ≠ b를 넣으면 a < b ∨ b < a가 나옵니다.", hyp := "a ≠ b", before := "a < b ∨ b < a", tactic := "apply lt_or_gt_of_ne at h", after := "a < b ∨ b < a", hypAfter := "a < b ∨ b < a" }),
  ("Rng.lt_of_double_lt", { about := "두 배끼리 견주어 작으면 원래 수도 작습니다. 가정 a + a < b + b를 넣으면 a < b가 나옵니다.", hyp := "a + a < b + b", before := "a < b", tactic := "apply lt_of_double_lt at h", after := "a < b", hypAfter := "a < b" }),
  ("Rng.mul_lt_mul_left", { about := "양변의 앞에 양수를 곱해도 작다는 그대로입니다. 0 < c와 a < b를 넣으면 c * a < c * b가 나옵니다.", hyp := "0 < c", hyp2 := "a < b", before := "c * a < c * b", tactic := "have h3 := mul_lt_mul_left h h2", after := "c * a < c * b", hypAfter := "c * a < c * b", hypAfterName := "h3" }),
  ("Rng.mul_lt_mul_right", { about := "양변의 뒤에 양수를 곱해도 작다는 그대로입니다. 0 < c와 a < b를 넣으면 a * c < b * c가 나옵니다.", hyp := "0 < c", hyp2 := "a < b", before := "a * c < b * c", tactic := "have h3 := mul_lt_mul_right h h2", after := "a * c < b * c", hypAfter := "a * c < b * c", hypAfterName := "h3" }),
  ("Rng.zero_lt_one", { about := "0은 1보다 작습니다. have에 올려 꺼내면 가정이 됩니다.", before := "a = b", tactic := "have h := zero_lt_one", after := "a = b", hypAfter := "0 < 1" }),
  ("Rng.zero_lt_two", { about := "1 + 1은 양수입니다. have에 올려 꺼내거나 목표에 그대로 내밉니다.", before := "a = b", tactic := "have h := zero_lt_two", after := "a = b", hypAfter := "0 < 1 + 1" }),
  ("Rng.lt_add_one", { about := "어떤 수든 1을 더하면 커집니다. have에 올리고 수를 넣으면 a < a + 1이 생깁니다.", before := "c = d", tactic := "have h := lt_add_one a", after := "c = d", hypAfter := "a < a + 1" }),
  ("Rng.mul_lt_mul_of_neg", { about := "양변에 음수를 곱하면 부등호가 뒤집힙니다. c < 0과 a < b를 넣으면 c * b < c * a가 나옵니다.", hyp := "c < 0", hyp2 := "a < b", before := "c * b < c * a", tactic := "have h3 := mul_lt_mul_of_neg h h2", after := "c * b < c * a", hypAfter := "c * b < c * a", hypAfterName := "h3" }),
  ("Rng.mul_self_nonneg", { about := "어떤 수든 제곱하면 0 이상입니다. have에 올리고 수를 넣으면 0 ≤ a * a가 생깁니다.", before := "c = d", tactic := "have h := mul_self_nonneg a", after := "c = d", hypAfter := "0 ≤ a * a" }),
  ("Rng.mul_le_mul_left", { about := "≤의 양변 앞에 0 이상인 수를 곱합니다. 0 ≤ c와 a ≤ b를 넣으면 c * a ≤ c * b가 나옵니다.", hyp := "0 ≤ c", hyp2 := "a ≤ b", before := "c * a ≤ c * b", tactic := "have h3 := mul_le_mul_left h h2", after := "c * a ≤ c * b", hypAfter := "c * a ≤ c * b", hypAfterName := "h3" }),
  ("Rng.mul_nonneg", { about := "0 이상인 수끼리 곱하면 0 이상입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "0 ≤ a", hyp2 := "0 ≤ b", before := "0 ≤ a * b", tactic := "have h3 := mul_nonneg h h2", after := "0 ≤ a * b", hypAfter := "0 ≤ a * b", hypAfterName := "h3" }),
  ("Rng.mul_le_mul", { about := "0 이상인 수 사이의 ≤ 둘을 변끼리 곱합니다. 가정 넷(a ≤ b, c ≤ d, 0 ≤ a, 0 ≤ d)을 have에 차례로 넣으면 a * c ≤ b * d가 나옵니다.", before := "a * c ≤ b * d", tactic := "apply mul_le_mul", after := "a ≤ b / c ≤ d / 0 ≤ a / 0 ≤ d" }),
  ("Rng.mul_inv_of_pos", { about := "양수에 그 역수를 곱하면 1입니다. 가정 0 < a를 넣으면 a * a⁻¹ = 1이 나옵니다.", hyp := "0 < a", before := "a * a⁻¹ = 1", tactic := "apply mul_inv_of_pos at h", after := "a * a⁻¹ = 1", hypAfter := "a * a⁻¹ = 1" }),
  ("Rng.inv_pos", { about := "양수의 역수는 양수입니다. 가정 0 < a를 넣으면 0 < a⁻¹이 나옵니다.", hyp := "0 < a", before := "0 < a⁻¹", tactic := "apply inv_pos at h", after := "0 < a⁻¹", hypAfter := "0 < a⁻¹" }),
  ("Rng.half_pos", { about := "반(half)은 양수입니다. have에 올려 꺼내거나 목표에 그대로 내밉니다.", before := "a = b", tactic := "have h := half_pos", after := "a = b", hypAfter := "0 < half" }),
  ("Rng.two_halves", { about := "반과 반을 더하면 1입니다.", before := "a * (half + half) = a", tactic := "rw [two_halves]", after := "a * 1 = a" }),
  ("Rng.half_add_half", { about := "어떤 수의 반과 반을 더하면 그 수입니다. 양수 하나를 똑같은 둘로 나눠 쓸 때 씁니다.", before := "a * half + a * half = c", tactic := "rw [half_add_half]", after := "a = c" }),
  ("Rng.mul_half_pos", { about := "양수의 반은 양수입니다. 가정 0 < a를 넣으면 0 < a * half가 나옵니다.", hyp := "0 < a", before := "0 < a * half", tactic := "apply mul_half_pos at h", after := "0 < a * half", hypAfter := "0 < a * half" }),
  ("Rng.exists_lt_both", { about := "양수 둘이 있으면 둘 다보다 크지 않은 양수 e가 있습니다. e보다 작은 수는 a보다도 b보다도 작습니다. 두 조건을 한꺼번에 맞출 때 씁니다.", hyp := "0 < a", hyp2 := "0 < b", before := "c = d", tactic := "have h3 := exists_lt_both h h2", after := "c = d", hypAfter := "∃ e, 0 < e ∧ ∀ (y : R), y < e → y < a ∧ y < b", hypAfterName := "h3" }),
  ("Rng.mul_lt_mul", { about := "양수 사이의 작다 둘을 변끼리 곱합니다. 가정 넷(a < b, c < d, 0 < a, 0 < c)을 have에 차례로 넣으면 a * c < b * d가 나옵니다.", before := "a * c < b * d", tactic := "apply mul_lt_mul", after := "a < b / c < d / 0 < a / 0 < c" }),
  ("Rng.exists_between", { about := "두 수 사이에는 언제나 다른 수가 있습니다. 가정 a < b를 넣으면 그런 수가 있다는 가정이 나옵니다.", hyp := "a < b", before := "c = d", tactic := "apply exists_between at h", after := "c = d", hypAfter := "∃ c, a < c ∧ c < b" }),
  ("Rng.inv_lt_inv", { about := "양수끼리는 큰 수의 역수가 더 작습니다. 0 < a와 a < b를 넣으면 b⁻¹ < a⁻¹이 나옵니다.", hyp := "0 < a", hyp2 := "a < b", before := "b⁻¹ < a⁻¹", tactic := "have h3 := inv_lt_inv h h2", after := "b⁻¹ < a⁻¹", hypAfter := "b⁻¹ < a⁻¹", hypAfterName := "h3" }),
  ("Rng.abs_one", { about := "1의 절댓값은 1입니다.", before := "abs 1 * a = a", tactic := "rw [abs_one]", after := "1 * a = a" }),
  ("Rng.abs_zero", { about := "0의 절댓값은 0입니다.", before := "abs 0 + a = a", tactic := "rw [abs_zero]", after := "0 + a = a" }),
  ("Rng.abs_nonneg", { about := "절댓값은 언제나 0 이상입니다. have에 올리고 수를 넣으면 0 ≤ abs a가 생깁니다.", before := "c = d", tactic := "have h := abs_nonneg a", after := "c = d", hypAfter := "0 ≤ abs a" }),
  ("Rng.abs_of_nonpos", { about := "0 이하인 수의 절댓값은 부호를 뗀 수입니다. 가정 a ≤ 0을 넣으면 abs a = -a가 나옵니다.", hyp := "a ≤ 0", before := "abs a = -a", tactic := "apply abs_of_nonpos at h", after := "abs a = -a", hypAfter := "abs a = -a" }),
  ("Rng.le_abs_self", { about := "어떤 수든 제 절댓값보다 크지 않습니다. have에 올리고 수를 넣으면 a ≤ abs a가 생깁니다.", before := "c = d", tactic := "have h := le_abs_self a", after := "c = d", hypAfter := "a ≤ abs a" }),
  ("Rng.abs_neg", { about := "반대수의 절댓값은 원래 수의 절댓값과 같습니다.", before := "abs (-a) = c", tactic := "rw [abs_neg]", after := "abs a = c" }),
  ("Rng.neg_le_abs", { about := "반대수도 절댓값보다 크지 않습니다. have에 올리고 수를 넣으면 -a ≤ abs a가 생깁니다.", before := "c = d", tactic := "have h := neg_le_abs a", after := "c = d", hypAfter := "-a ≤ abs a" }),
  ("Rng.abs_le_of", { about := "a ≤ b이고 -a ≤ b이면 abs a ≤ b입니다. 절댓값에 대한 부등식을 절댓값 없는 둘로 바꿉니다.", hyp := "a ≤ b", hyp2 := "-a ≤ b", before := "abs a ≤ b", tactic := "have h3 := abs_le_of h h2", after := "abs a ≤ b", hypAfter := "abs a ≤ b", hypAfterName := "h3" }),
  ("Rng.abs_lt_of", { about := "a < b이고 -a < b이면 abs a < b입니다. 절댓값에 대한 부등식을 절댓값 없는 둘로 바꿉니다.", hyp := "a < b", hyp2 := "-a < b", before := "abs a < b", tactic := "have h3 := abs_lt_of h h2", after := "abs a < b", hypAfter := "abs a < b", hypAfterName := "h3" }),
  ("Rng.abs_mul_of_nonneg", { about := "0 이상인 수는 절댓값 밖으로 꺼낼 수 있습니다. 가정 0 ≤ a를 넣으면 abs (a * b) = a * abs b가 나옵니다.", before := "abs (a * b) = a * abs b", tactic := "apply abs_mul_of_nonneg", after := "0 ≤ a" }),
  ("Rng.abs_mul", { about := "곱의 절댓값은 절댓값의 곱입니다.", before := "abs (a * b) = c", tactic := "rw [abs_mul]", after := "abs a * abs b = c" }),
  ("Rng.abs_add", { about := "삼각부등식: 더한 것의 절댓값은 절댓값을 더한 것보다 크지 않습니다. have에 올리고 수 둘을 넣습니다.", before := "c = d", tactic := "have h := abs_add a b", after := "c = d", hypAfter := "abs (a + b) ≤ abs a + abs b" }),
  ("Rng.abs_abs", { about := "절댓값을 두 번 씌워도 그대로입니다.", before := "abs (abs a) = c", tactic := "rw [abs_abs]", after := "abs a = c" }),
  ("Rng.abs_sub_comm", { about := "두 수 사이의 거리는 어느 쪽에서 재도 같습니다.", before := "abs (a - b) = c", tactic := "rw [abs_sub_comm]", after := "abs (b - a) = c" }),
  ("Rng.eq_zero_of_abs_eq_zero", { about := "절댓값이 0인 수는 0입니다. 가정 abs a = 0을 넣으면 a = 0이 나옵니다.", hyp := "abs a = 0", before := "a = 0", tactic := "apply eq_zero_of_abs_eq_zero at h", after := "a = 0", hypAfter := "a = 0" }),
  -- 극한 묶음
  ("Rng.lim_def", { about := "정의: Lim f a L은 x가 a에 가까워질 때 f x가 L에 가까워진다는 말입니다. 어떤 양수 e를 받아도, a가 아닌 x가 a에서 d 안쪽이면 f x가 L에서 e 안쪽이 되는 양수 d가 있다는 뜻입니다. rw로 풀어 씁니다.", before := "Lim f a L", tactic := "rw [lim_def]", after := "∀ (e : R), 0 < e → ∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → abs (f x - L) < e", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_const", { about := "늘 c를 내놓는 함수의 극한은 어디에서든 c입니다. 목표에 대면 모든 x에서 f x = c임을 보이는 일이 남습니다.", before := "Lim f a c", tactic := "apply lim_const", after := "∀ (x : R), f x = c", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_id", { about := "받은 수를 그대로 내놓는 함수의 a에서의 극한은 a입니다. 목표에 대면 모든 x에서 f x = x임을 보이는 일이 남습니다.", before := "Lim f a a", tactic := "apply lim_id", after := "∀ (x : R), f x = x", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.add_sub_add_right", { about := "뒤에 같은 수를 더한 둘의 차는 그대로입니다. a + c - (b + c)를 a - b로 줄입니다.", before := "a + c - (b + c) = d", tactic := "rw [add_sub_add_right]", after := "a - b = d", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_of_le", { about := "f x와 L의 거리가 x와 a의 거리 이하이면 f의 a에서의 극한은 L입니다. 목표에 대면 그 부등식을 보이는 일이 남습니다.", before := "Lim f a L", tactic := "apply lim_of_le", after := "∀ (x : R), abs (f x - L) ≤ abs (x - a)", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_congr", { about := "a가 아닌 곳에서 같은 두 함수는 a에서의 극한이 같습니다. 극한은 a 바로 그 자리의 값을 보지 않습니다. have에 극한과 등식을 넣습니다.", hyp := "Lim f a L", hyp2 := "(∀ x, x ≠ a → g x = f x)", before := "c = d", tactic := "have h3 := lim_congr h h2", after := "c = d", hypAfter := "Lim g a L", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.neg_sub_neg", { about := "반대수 둘의 차는 차의 반대수입니다. -a - -b를 -(a - b)로 바꿉니다.", before := "-a - -b = c", tactic := "rw [neg_sub_neg]", after := "-(a - b) = c", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_neg", { about := "f의 극한이 L이면 -f의 극한은 -L입니다. have에 극한과 g x = -f x를 넣습니다.", hyp := "Lim f a L", hyp2 := "(∀ x, g x = -f x)", before := "c = d", tactic := "have h3 := lim_neg h h2", after := "c = d", hypAfter := "Lim g a (-L)", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_lt_add_of_sub", { about := "a가 b에서 e 안쪽이면 a의 절댓값은 abs b + e보다 작습니다. 가까운 수끼리는 크기도 비슷합니다.", hyp := "abs (a - b) < e", before := "abs a < abs b + e", tactic := "apply abs_lt_add_of_sub at h", after := "abs a < abs b + e", hypAfter := "abs a < abs b + e", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_bound", { about := "극한이 있는 함수는 그 점 근처에서 크기가 abs L + 1보다 작습니다. 극한을 넣으면 그런 d가 있다는 가정이 나옵니다.", hyp := "Lim f a L", before := "c = d", tactic := "apply lim_bound at h", after := "c = d", hypAfter := "∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → abs (f x) < abs L + 1", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_smul", { about := "f의 극한이 L이면 양수 k를 곱한 함수의 극한은 k * L입니다. have에 0 < k, 극한, g x = k * f x를 넣습니다.", hyp := "0 < k", hyp2 := "Lim f a L", hyp3 := "(∀ x, g x = k * f x)", before := "c = d", tactic := "have h4 := lim_smul h h2 h3", after := "c = d", hypAfter := "Lim g a (k * L)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.add_sub_add_comm", { about := "합끼리의 차를 차끼리의 합으로 나눕니다. a + b - (c + d)를 a - c + (b - d)로 바꿉니다.", before := "a + b - (c + d) = e", tactic := "rw [add_sub_add_comm]", after := "a - c + (b - d) = e", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_add_lt", { about := "abs a < c이고 abs b < d이면 abs (a + b) < c + d입니다. 삼각부등식과 부등식끼리 더하기를 이은 카드입니다.", hyp := "abs a < c", hyp2 := "abs b < d", before := "abs (a + b) < c + d", tactic := "have h3 := abs_add_lt h h2", after := "abs (a + b) < c + d", hypAfter := "abs (a + b) < c + d", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_add_lt_of_halves", { about := "둘 다 e의 반보다 작으면 합은 e보다 작습니다. 극한 둘을 더할 때 e를 반씩 나눠 쓰는 요령입니다.", hyp := "abs a < e * half", hyp2 := "abs b < e * half", before := "abs (a + b) < e", tactic := "have h3 := abs_add_lt_of_halves h h2", after := "abs (a + b) < e", hypAfter := "abs (a + b) < e", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_add", { about := "합의 극한: f의 극한이 L이고 g의 극한이 M이면 f + g의 극한은 L + M입니다. have에 극한 둘과 s x = f x + g x를 넣습니다.", hyp := "Lim f a L", hyp2 := "Lim g a M", hyp3 := "(∀ x, s x = f x + g x)", before := "c = d", tactic := "have h4 := lim_add h h2 h3", after := "c = d", hypAfter := "Lim s a (L + M)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.sub_zero_right", { about := "0을 빼도 그대로입니다. a - 0을 a로 줄입니다.", before := "a - 0 = b", tactic := "rw [sub_zero_right]", after := "a = b", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.mul_lt_mul_of_nonneg", { about := "0 이상인 수 사이의 작다 둘을 변끼리 곱합니다. 0 ≤ a < b이고 0 ≤ c < d이면 a * c < b * d입니다.", before := "a * c < b * d", tactic := "apply mul_lt_mul_of_nonneg", after := "0 ≤ a / a < b / 0 ≤ c / c < d", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_zero_mul", { about := "0으로 가는 함수에 크기가 M보다 작은 함수를 곱하면 0으로 갑니다. have에 극한, s x = f x * g x, 0 < M, abs (g x) < M을 넣습니다.", hyp := "Lim f a 0", hyp2 := "(∀ x, s x = f x * g x)", hyp3 := "0 < M", before := "c = d", tactic := "have h4 := lim_zero_mul h h2 h3", after := "c = d", hypAfter := "(∀ (x : R), abs (g x) < M) → Lim s a 0", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.neg_le_neg", { about := "반대수를 붙이면 작거나 같다도 뒤집힙니다. a ≤ b이면 -b ≤ -a입니다.", hyp := "a ≤ b", before := "-b ≤ -a", tactic := "apply neg_le_neg at h", after := "-b ≤ -a", hypAfter := "-b ≤ -a", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.eq_of_abs_sub_lt", { about := "두 수의 거리가 모든 양수보다 작으면 두 수는 같습니다. 목표 a = b에 대면 그 거리가 모든 e보다 작음을 보이는 일이 남습니다.", before := "a = b", tactic := "apply eq_of_abs_sub_lt", after := "∀ (e : R), 0 < e → abs (a - b) < e", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_sub_lt", { about := "c가 a에서도 b에서도 e의 반 안쪽이면 a와 b는 e 안쪽입니다. 가정 둘을 받는 카드라서 have로 씁니다.", hyp := "abs (c - a) < e * half", hyp2 := "abs (c - b) < e * half", before := "abs (a - b) < e", tactic := "have h3 := abs_sub_lt h h2", after := "abs (a - b) < e", hypAfter := "abs (a - b) < e", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.exists_near", { about := "a에서 d 안쪽에 a가 아닌 수가 있습니다. have에 0 < d와 a를 넣으면 그런 x가 있다는 가정이 생기고, obtain으로 꺼냅니다.", hyp := "0 < d", before := "b = c", tactic := "have h2 := exists_near h a", after := "b = c", hypAfter := "∃ x, x ≠ a ∧ abs (x - a) < d", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_unique", { about := "극한은 하나뿐입니다. 한 함수의 한 점에서의 극한 둘을 넣으면 둘이 같다는 등식이 나옵니다.", hyp := "Lim f a L", hyp2 := "Lim f a M", before := "L = M", tactic := "have h3 := lim_unique h h2", after := "L = M", hypAfter := "L = M", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_squeeze", { about := "샌드위치 정리: f ≤ g ≤ s이고 f와 s의 극한이 모두 L이면 g의 극한도 L입니다. have에 극한 둘과 부등식 둘을 넣습니다.", hyp := "Lim f a L", hyp2 := "Lim s a L", hyp3 := "(∀ x, f x ≤ g x)", before := "c = d", tactic := "have h4 := lim_squeeze h h2 h3", after := "c = d", hypAfter := "(∀ (x : R), g x ≤ s x) → Lim g a L", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  -- 극한 묶음 끝
  -- 연속 묶음
  ("Rng.abs_add_one_pos", { about := "어떤 수든 절댓값에 1을 더하면 양수입니다. have에 올리고 수를 넣으면 0 < abs a + 1이 생깁니다. 나눌 양수가 필요할 때 씁니다.", before := "c = d", tactic := "have h := abs_add_one_pos  a", after := "c = d", hypAfter := "0 < abs a + 1", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.mul_sub_mul", { about := "곱끼리의 차를 한쪽씩 바꾼 차 둘로 나눕니다. a * b - c * d를 (a - c) * b + c * (b - d)로 바꿉니다.", before := "a * b - c * d = e", tactic := "rw [mul_sub_mul]", after := "(a - c) * b + c * (b - d) = e", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_mul_lt", { about := "abs a < c이고 abs b < d이면 abs (a * b) < c * d입니다. 크기를 가둔 둘을 곱합니다.", hyp := "abs a < c", hyp2 := "abs b < d", before := "c = d", tactic := "have h3 := abs_mul_lt h h2", after := "c = d", hypAfter := "abs (a * b) < c * d", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_zero_mul_zero", { about := "극한이 모두 0인 두 함수의 곱은 극한이 0입니다. have에 극한 둘과 s x = f x * g x를 넣습니다.", hyp := "Lim f a 0", hyp2 := "Lim g a 0", hyp3 := "(∀ x, s x = f x * g x)", before := "c = d", tactic := "have h4 := lim_zero_mul_zero h h2 h3", after := "c = d", hypAfter := "Lim s a 0", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.inv_mul_cancel_right", { about := "양수 b로 나눈 것에 b를 곱하면 원래대로입니다. have에 0 < b와 수 a를 넣으면 a * b⁻¹ * b = a가 생깁니다.", hyp := "0 < b", before := "c = d", tactic := "have h2 := inv_mul_cancel_right h a", after := "c = d", hypAfter := "a * b⁻¹ * b = a", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.exists_lt_three", { about := "양수 셋이 있으면 셋 모두보다 크지 않은 양수 e가 있습니다. e보다 작은 수는 셋 모두보다 작습니다. 조건 셋을 한꺼번에 맞출 때 씁니다.", hyp := "0 < a", hyp2 := "0 < b", hyp3 := "0 < c", before := "c = d", tactic := "have h4 := exists_lt_three h h2 h3", after := "c = d", hypAfter := "∃ e, 0 < e ∧ ∀ (y : R), y < e → y < a ∧ y < b ∧ y < c", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_sub_const", { about := "f의 극한이 L이면 f - L의 극한은 0입니다. have에 극한과 g x = f x - L을 넣습니다.", hyp := "Lim f a L", hyp2 := "(∀ x, g x = f x - L)", before := "c = d", tactic := "have h3 := lim_sub_const h h2", after := "c = d", hypAfter := "Lim g a 0", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.pos_of_lt_add", { about := "a에 b를 더해서 커졌다면 b는 양수입니다. 가정 a < a + b를 넣으면 0 < b가 나옵니다.", hyp := "a < a + b", before := "0 < b", tactic := "apply pos_of_lt_add at h", after := "0 < b", hypAfter := "0 < b", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_pos", { about := "극한이 양수이면 그 점 근처에서 함숫값도 양수입니다. have에 극한과 0 < L을 넣으면 그런 d가 있다는 가정이 나옵니다.", hyp := "Lim f a L", hyp2 := "0 < L", before := "c = d", tactic := "have h3 := lim_pos h h2", after := "c = d", hypAfter := "∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → 0 < f x", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_mul_const", { about := "f의 극한이 L이면 어떤 수 k를 곱한 함수의 극한은 k * L입니다. k가 양수가 아니어도 됩니다. have에 극한과 g x = k * f x를 넣습니다.", hyp := "Lim f a L", hyp2 := "(∀ x, g x = k * f x)", before := "c = d", tactic := "have h3 := lim_mul_const h h2", after := "c = d", hypAfter := "Lim g a (k * L)", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_mul_sub_lt", { about := "x가 L에서 p 안쪽, y가 M에서 q 안쪽이고 y의 크기가 B보다 작으면 x * y는 L * M에서 p * B + q * (abs L + 1) 안쪽입니다. 곱의 극한에서 쓰는 부등식입니다.", hyp := "abs (x - L) < p", hyp2 := "abs y < B", hyp3 := "abs (y - M) < q", before := "c = d", tactic := "have h4 := abs_mul_sub_lt h h2 h3", after := "c = d", hypAfter := "abs (x * y - L * M) < p * B + q * (abs L + 1)", hypAfterName := "h4", binders := "(x y L M p q B c d : R)", vars := ["x", "y", "L", "M", "p", "q", "B", "c", "d"] }),
  ("Rng.lim_mul", { about := "곱의 극한: f의 극한이 L이고 g의 극한이 M이면 f * g의 극한은 L * M입니다. have에 극한 둘과 s x = f x * g x를 넣습니다.", hyp := "Lim f a L", hyp2 := "Lim g a M", hyp3 := "(∀ x, s x = f x * g x)", before := "c = d", tactic := "have h4 := lim_mul h h2 h3", after := "c = d", hypAfter := "Lim s a (L * M)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_zero_mul_near", { about := "극한이 0인 함수에 극한이 있는 함수를 곱하면 극한이 0입니다. have에 극한 둘과 s x = f x * g x를 넣습니다.", hyp := "Lim f a 0", hyp2 := "Lim g a M", hyp3 := "(∀ x, s x = f x * g x)", before := "c = d", tactic := "have h4 := lim_zero_mul_near h h2 h3", after := "c = d", hypAfter := "Lim s a 0", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_def", { about := "정의: Cont f a는 f가 a에서 연속이라는 말입니다. f의 a에서의 극한이 그 자리의 값 f a와 같다는 뜻입니다. rw로 풀어 씁니다.", before := "Cont f a", tactic := "rw [cont_def]", after := "Lim f a (f a)", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_const", { about := "늘 c를 내놓는 함수는 어디서나 연속입니다. have에 f x = c와 점 a를 넣습니다.", hyp := "(∀ x, f x = c)", before := "c = d", tactic := "have h2 := cont_const h a", after := "c = d", hypAfter := "Cont f a", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_id", { about := "받은 수를 그대로 내놓는 함수는 어디서나 연속입니다. have에 f x = x와 점 a를 넣습니다.", hyp := "(∀ x, f x = x)", before := "c = d", tactic := "have h2 := cont_id h a", after := "c = d", hypAfter := "Cont f a", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_add", { about := "a에서 연속인 두 함수의 합은 a에서 연속입니다. have에 연속 둘과 s x = f x + g x를 넣습니다.", hyp := "Cont f a", hyp2 := "Cont g a", hyp3 := "(∀ x, s x = f x + g x)", before := "c = d", tactic := "have h4 := cont_add h h2 h3", after := "c = d", hypAfter := "Cont s a", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_mul", { about := "a에서 연속인 두 함수의 곱은 a에서 연속입니다. have에 연속 둘과 s x = f x * g x를 넣습니다.", hyp := "Cont f a", hyp2 := "Cont g a", hyp3 := "(∀ x, s x = f x * g x)", before := "c = d", tactic := "have h4 := cont_mul h h2 h3", after := "c = d", hypAfter := "Cont s a", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.ne_of_lt", { about := "작은 수와 큰 수는 다릅니다. 가정 a < b를 넣으면 a ≠ b가 나옵니다.", hyp := "a < b", before := "a ≠ b", tactic := "apply ne_of_lt at h", after := "a ≠ b", hypAfter := "a ≠ b", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.eq_or_ne", { about := "두 수는 같거나 다릅니다. have에 올리고 수 둘을 넣은 뒤 cases로 갈라 씁니다.", before := "c = d", tactic := "have h := eq_or_ne  a b", after := "c = d", hypAfter := "a = b ∨ a ≠ b", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_near", { about := "연속이면 a 자신까지 넣어도 됩니다. have에 연속과 0 < e를 넣으면, a에서 d 안쪽인 모든 x에서 f x가 f a에서 e 안쪽이 되는 d가 있다는 가정이 나옵니다.", hyp := "Cont f a", hyp2 := "0 < e", before := "c = d", tactic := "have h3 := cont_near h h2", after := "c = d", hypAfter := "∃ d, 0 < d ∧ ∀ (x : R), abs (x - a) < d → abs (f x - f a) < e", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.sub_le_of_le_add", { about := "오른쪽에 더해진 수를 왼쪽으로 넘기면 빼기가 됩니다. 가정 a ≤ b + c를 넣으면 a - c ≤ b가 나옵니다.", hyp := "a ≤ b + c", before := "a - c ≤ b", tactic := "apply sub_le_of_le_add at h", after := "a - c ≤ b", hypAfter := "a - c ≤ b", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_sub_abs_le", { about := "크기의 차는 거리보다 크지 않습니다. have에 올리고 수 둘을 넣으면 abs a - abs b ≤ abs (a - b)가 생깁니다.", before := "c = d", tactic := "have h := abs_sub_abs_le  a b", after := "c = d", hypAfter := "abs a - abs b ≤ abs (a - b)", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.abs_abs_sub_le", { about := "절댓값끼리의 거리는 원래 거리보다 크지 않습니다. have에 올리고 수 둘을 넣으면 abs (abs a - abs b) ≤ abs (a - b)가 생깁니다.", before := "c = d", tactic := "have h := abs_abs_sub_le  a b", after := "c = d", hypAfter := "abs (abs a - abs b) ≤ abs (a - b)", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_abs", { about := "f가 a에서 연속이면 abs (f x)를 내놓는 함수도 a에서 연속입니다. have에 연속과 g x = abs (f x)를 넣습니다.", hyp := "Cont f a", hyp2 := "(∀ x, g x = abs (f x))", before := "c = d", tactic := "have h3 := cont_abs h h2", after := "c = d", hypAfter := "Cont g a", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_pos", { about := "연속인 함수는 값이 양수인 곳 근처에서도 양수입니다. have에 연속과 0 < f a를 넣으면 그런 d가 있다는 가정이 나옵니다.", hyp := "Cont f a", hyp2 := "0 < f a", before := "c = d", tactic := "have h3 := cont_pos h h2", after := "c = d", hypAfter := "∃ d, 0 < d ∧ ∀ (x : R), x ≠ a → abs (x - a) < d → 0 < f x", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.cont_comp", { about := "합성: f가 a에서 연속이고 g가 f a에서 연속이면 g (f x)를 내놓는 함수도 a에서 연속입니다. have에 연속 둘과 s x = g (f x)를 넣습니다.", hyp := "Cont f a", hyp2 := "Cont g (f a)", hyp3 := "(∀ x, s x = g (f x))", before := "c = d", tactic := "have h4 := cont_comp h h2 h3", after := "c = d", hypAfter := "Cont s a", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  ("Rng.lim_comp", { about := "f의 극한이 b이고 g가 b에서 연속이면 g (f x)의 극한은 g b입니다. 극한을 연속인 함수 안으로 넣습니다. have에 극한, 연속, s x = g (f x)를 넣습니다.", hyp := "Lim f a b", hyp2 := "Cont g b", hyp3 := "(∀ x, s x = g (f x))", before := "c = d", tactic := "have h4 := lim_comp h h2 h3", after := "c = d", hypAfter := "Lim s a (g b)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k L M : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "L", "M"] }),
  -- 연속 묶음 끝
  -- 미분 묶음
  ("Rng.der_def", { about := "정의: Der f a m은 a에서 f의 미분계수가 m이라는 말입니다. a 근처의 모든 x에서 f x - f a와 m * (x - a)의 차가 e * abs (x - a) 이하입니다. rw로 풉니다.", before := "Der f a m", tactic := "rw [der_def]", after := "∀ (e : R), 0 < e → ∃ d, 0 < d ∧ ∀ (x : R), abs (x - a) < d → abs (f x - f a - m * (x - a)) ≤ e * abs (x - a)", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_const", { about := "언제나 c를 내놓는 함수의 미분계수는 어디서나 0입니다. have에 f x = c와 점 a를 넣습니다.", hyp := "(∀ x, f x = c)", before := "c = d", tactic := "have h2 := der_const h a", after := "c = d", hypAfter := "Der f a 0", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_id", { about := "받은 수를 그대로 내놓는 함수의 미분계수는 어디서나 1입니다. have에 f x = x와 점 a를 넣습니다.", hyp := "(∀ x, f x = x)", before := "c = d", tactic := "have h2 := der_id h a", after := "c = d", hypAfter := "Der f a 1", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_linear", { about := "일차함수 k * x + c의 미분계수는 어디서나 k입니다. have에 f x = k * x + c와 점 a를 넣습니다.", hyp := "(∀ x, f x = k * x + c)", before := "c = d", tactic := "have h2 := der_linear h a", after := "c = d", hypAfter := "Der f a k", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.abs_add_le_halves", { about := "abs a와 abs b가 모두 e * half * t 이하이면 abs (a + b) ≤ e * t입니다. 반씩 받은 오차 둘을 모읍니다.", hyp := "abs a ≤ e * half * t", hyp2 := "abs b ≤ e * half * t", before := "c = d", tactic := "have h3 := abs_add_le_halves h h2", after := "c = d", hypAfter := "abs (a + b) ≤ e * t", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_add", { about := "합의 미분: f의 미분계수가 m이고 g의 미분계수가 n이면 f + g의 미분계수는 m + n입니다. have에 미분 둘과 s x = f x + g x를 넣습니다.", hyp := "Der f a m", hyp2 := "Der g a n", hyp3 := "(∀ x, s x = f x + g x)", before := "c = d", tactic := "have h4 := der_add h h2 h3", after := "c = d", hypAfter := "Der s a (m + n)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.sq_sub_sq_sub", { about := "제곱의 차에서 접선을 빼면 거리의 제곱이 남습니다. x * x - a * a - (a + a) * (x - a)를 (x - a) * (x - a)로 바꿉니다.", before := "y * y - a * a - (a + a) * (y - a) = e", tactic := "rw [sq_sub_sq_sub]", after := "(y - a) * (y - a) = e", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_sq", { about := "제곱 함수 x * x의 a에서의 미분계수는 a + a입니다. have에 f x = x * x와 점 a를 넣습니다.", hyp := "(∀ x, f x = x * x)", before := "c = d", tactic := "have h2 := der_sq h a", after := "c = d", hypAfter := "Der f a (a + a)", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.scale_pos", { about := "양수를 abs k + 1로 나눠도 양수입니다. have에 0 < e와 수 k를 넣으면 0 < e * (abs k + 1)⁻¹이 생깁니다.", hyp := "0 < e", before := "c = d", tactic := "have h2 := scale_pos h k", after := "c = d", hypAfter := "0 < e * (abs k + 1)⁻¹", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.scale_le", { about := "abs k + 1로 나눈 것에 abs k를 곱하면 원래보다 크지 않습니다. have에 0 < e, 0 ≤ t와 수 k를 넣으면 abs k * (e * (abs k + 1)⁻¹ * t) ≤ e * t가 생깁니다.", hyp := "0 < e", hyp2 := "0 ≤ t", before := "c = d", tactic := "have h3 := scale_le h h2 k", after := "c = d", hypAfter := "abs k * (e * (abs k + 1)⁻¹ * t) ≤ e * t", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.abs_smul_le", { about := "abs u ≤ e * (abs k + 1)⁻¹ * t이면 abs (k * u) ≤ e * t입니다. have에 0 < e, 0 ≤ t, 그 부등식을 넣습니다.", hyp := "0 < e", hyp2 := "0 ≤ t", hyp3 := "abs u ≤ e * (abs k + 1)⁻¹ * t", before := "c = d", tactic := "have h4 := abs_smul_le h h2 h3", after := "c = d", hypAfter := "abs (k * u) ≤ e * t", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_smul", { about := "상수배의 미분: f의 미분계수가 m이면 k * f의 미분계수는 k * m입니다. have에 미분과 g x = k * f x를 넣습니다.", hyp := "Der f a m", hyp2 := "(∀ x, g x = k * f x)", before := "c = d", tactic := "have h3 := der_smul h h2", after := "c = d", hypAfter := "Der g a (k * m)", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.abs_le_add_of_sub", { about := "abs (a - b) ≤ c이면 abs a ≤ c + abs b입니다. 가정에 대면 그렇게 바뀝니다.", hyp := "abs (a - b) ≤ c", before := "abs a ≤ c + abs b", tactic := "apply abs_le_add_of_sub at h", after := "abs a ≤ c + abs b", hypAfter := "abs a ≤ c + abs b", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_cont", { about := "a에서 미분계수가 있으면 a에서 연속입니다. have에 미분을 넣으면 Cont f a가 생깁니다.", hyp := "Der f a m", before := "c = d", tactic := "have h2 := der_cont h", after := "c = d", hypAfter := "Cont f a", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.abs_add_le_three", { about := "abs a ≤ e * half * t이고 abs b와 abs c가 e * half * half * t 이하이면 abs (a + b + c) ≤ e * t입니다. 반 하나와 반의 반 둘을 모읍니다.", hyp := "abs a ≤ e * half * t", hyp2 := "abs b ≤ e * half * half * t", hyp3 := "abs c ≤ e * half * half * t", before := "c = d", tactic := "have h4 := abs_add_le_three h h2 h3", after := "c = d", hypAfter := "abs (a + b + c) ≤ e * t", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.mul_der_split", { about := "곱의 오차를 세 조각으로 나눕니다. x * y - a * b - (m * b + a * n) * t를 (x - a - m * t) * y + m * t * (y - b) + a * (y - b - n * t)로 바꿉니다.", before := "u * y - a * b - (m * b + a * n) * t = e", tactic := "rw [mul_der_split]", after := "(u - a - m * t) * y + m * t * (y - b) + a * (y - b - n * t) = e", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.abs_mul_le_of_bound", { about := "abs u ≤ e * b⁻¹ * t이고 abs y < b이면 abs (u * y) ≤ e * t입니다. 오차에 갇힌 수를 곱합니다.", hyp := "abs u ≤ e * b⁻¹ * t", hyp2 := "abs y < b", before := "c = d", tactic := "have h3 := abs_mul_le_of_bound h h2", after := "c = d", hypAfter := "abs (u * y) ≤ e * t", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.abs_mul_mul_le", { about := "abs d < e * (abs m + 1)⁻¹이면 abs (m * t * d) ≤ e * abs t입니다. have에 0 < e, 그 부등식과 수 t를 넣습니다.", hyp := "0 < e", hyp2 := "abs d < e * (abs m + 1)⁻¹", before := "c = d", tactic := "have h3 := abs_mul_mul_le h h2 t", after := "c = d", hypAfter := "abs (m * t * d) ≤ e * abs t", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  ("Rng.der_mul", { about := "곱의 미분: f의 미분계수가 m이고 g의 미분계수가 n이면 f * g의 미분계수는 m * g a + f a * n입니다. have에 미분 둘과 s x = f x * g x를 넣습니다.", hyp := "Der f a m", hyp2 := "Der g a n", hyp3 := "(∀ x, s x = f x * g x)", before := "c = d", tactic := "have h4 := der_mul h h2 h3", after := "c = d", hypAfter := "Der s a (m * g a + f a * n)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k m n t u y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "t", "u", "y"] }),
  -- 미분 묶음 끝
  -- 미적분 묶음
  ("Rng.der_neg", { about := "부호를 바꾼 함수의 미분: f의 미분계수가 m이면 -f의 미분계수는 -m입니다. have에 미분과 g x = -f x를 넣습니다.", hyp := "Der f a m", hyp2 := "(∀ x, g x = -f x)", before := "c = d", tactic := "have h3 := der_neg h h2", after := "c = d", hypAfter := "Der g a (-m)", hypAfterName := "h3", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.sub_sub_sub_comm", { about := "빼기 넷을 바꿔 묶습니다. a - b - (c - d)를 a - c - (b - d)로 바꿉니다.", before := "a - b - (c - d) = e", tactic := "rw [sub_sub_sub_comm]", after := "a - c - (b - d) = e", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.abs_sub_le_halves", { about := "abs a와 abs b가 모두 e * half * t 이하이면 abs (a - b) ≤ e * t입니다. 반씩 받은 오차 둘을 빼서 모읍니다.", hyp := "abs a ≤ e * half * t", hyp2 := "abs b ≤ e * half * t", before := "c = d", tactic := "have h3 := abs_sub_le_halves h h2", after := "c = d", hypAfter := "abs (a - b) ≤ e * t", hypAfterName := "h3", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.der_sub", { about := "차의 미분: f의 미분계수가 m이고 g의 미분계수가 n이면 f - g의 미분계수는 m - n입니다. have에 미분 둘과 s x = f x - g x를 넣습니다.", hyp := "Der f a m", hyp2 := "Der g a n", hyp3 := "(∀ x, s x = f x - g x)", before := "c = d", tactic := "have h4 := der_sub h h2 h3", after := "c = d", hypAfter := "Der s a (m - n)", hypAfterName := "h4", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.der_add_const", { about := "상수 함수를 더해도 미분계수는 같습니다. have에 미분, u x = c, s x = f x + u x를 넣습니다.", hyp := "Der f a m", hyp2 := "(∀ x, u x = c)", hyp3 := "(∀ x, s x = f x + u x)", before := "c = d", tactic := "have h4 := der_add_const h h2 h3", after := "c = d", hypAfter := "Der s a m", hypAfterName := "h4", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.der_id_mul", { about := "x를 곱한 함수의 미분: x * f x의 미분계수는 f a + a * m입니다. have에 미분, g x = x, s x = g x * f x를 넣습니다.", hyp := "Der f a m", hyp2 := "(∀ x, g x = x)", hyp3 := "(∀ x, s x = g x * f x)", before := "c = d", tactic := "have h4 := der_id_mul h h2 h3", after := "c = d", hypAfter := "Der s a (f a + a * m)", hypAfterName := "h4", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.der_fsq", { about := "제곱한 함수의 미분: f x * f x의 미분계수는 (1 + 1) * (f a * m)입니다. have에 미분과 s x = f x * f x를 넣습니다.", hyp := "Der f a m", hyp2 := "(∀ x, s x = f x * f x)", before := "c = d", tactic := "have h3 := der_fsq h h2", after := "c = d", hypAfter := "Der s a ((1 + 1) * (f a * m))", hypAfterName := "h3", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.mul_half_lt", { about := "양수의 반은 그 수보다 작습니다. have에 0 < a를 넣으면 a * half < a가 생깁니다.", hyp := "0 < a", before := "c = d", tactic := "have h2 := mul_half_lt h", after := "c = d", hypAfter := "a * half < a", hypAfterName := "h2", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.le_of_mul_le_mul_right", { about := "양변에 곱해진 양수를 지웁니다. have에 0 < c와 a * c ≤ b * c를 넣으면 a ≤ b가 생깁니다.", hyp := "0 < c", hyp2 := "a * c ≤ b * c", before := "c = d", tactic := "have h3 := le_of_mul_le_mul_right h h2", after := "c = d", hypAfter := "a ≤ b", hypAfterName := "h3", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.sub_sub_sub_cancel", { about := "같은 것에서 뺀 둘을 서로 빼면 그것이 사라집니다. a - b - (a - c)를 c - b로 바꿉니다.", before := "a - b - (a - c) = e", tactic := "rw [sub_sub_sub_cancel]", after := "c - b = e", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  ("Rng.der_unique", { about := "미분계수는 하나뿐입니다. 같은 함수의 같은 점에서의 미분계수 둘을 have에 넣으면 둘이 같다는 등식이 생깁니다.", hyp := "Der f a m", hyp2 := "Der f a n", before := "c = d", tactic := "have h3 := der_unique h h2", after := "c = d", hypAfter := "m = n", hypAfterName := "h3", binders := "(f g s u : R → R) (a b c d e k m n t y : R)", vars := ["f", "g", "s", "u", "a", "b", "c", "d", "e", "k", "m", "n", "t", "y"] }),
  -- 미적분 묶음 끝
  -- 연쇄 법칙 묶음
  ("Rng.chain_split", { about := "연쇄 법칙의 오차를 합칩니다. p - q - n * (y - b) + n * (y - b - m * t)를 p - q - n * m * t로 바꿉니다.", before := "p - q - n * (y - b) + n * (y - b - m * t) = c", tactic := "rw [chain_split]", after := "p - q - n * m * t = c", binders := "(f g s : R → R) (a b c d e k m n p q t u w y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "u", "w", "y"] }),
  ("Rng.abs_le_of_scaled", { about := "abs u ≤ e * (abs k + 1)⁻¹ * w이고 w ≤ (abs k + 1) * t이면 abs u ≤ e * t입니다. have에 0 < e와 부등식 둘을 넣습니다.", hyp := "0 < e", hyp2 := "abs u ≤ e * (abs k + 1)⁻¹ * w", hyp3 := "w ≤ (abs k + 1) * t", before := "c = d", tactic := "have h4 := abs_le_of_scaled h h2 h3", after := "c = d", hypAfter := "abs u ≤ e * t", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k m n p q t u w y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "u", "w", "y"] }),
  ("Rng.der_bound", { about := "a에서 미분계수가 m이면 a 가까이에서 abs (f x - f a) ≤ (abs m + 1) * abs (x - a)입니다. have에 미분을 넣으면 그런 범위 d가 있다는 가정이 생깁니다.", hyp := "Der f a m", before := "c = d", tactic := "have h2 := der_bound h", after := "c = d", hypAfter := "∃ d, 0 < d ∧ ∀ (x : R), abs (x - a) < d → abs (f x - f a) ≤ (abs m + 1) * abs (x - a)", hypAfterName := "h2", binders := "(f g s : R → R) (a b c d e k m n p q t u w y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "u", "w", "y"] }),
  ("Rng.der_comp", { about := "연쇄 법칙: f의 a에서의 미분계수가 m이고 g의 f a에서의 미분계수가 n이면 g (f x)의 미분계수는 n * m입니다. have에 미분 둘과 s x = g (f x)를 넣습니다.", hyp := "Der f a m", hyp2 := "Der g (f a) n", hyp3 := "(∀ x, s x = g (f x))", before := "c = d", tactic := "have h4 := der_comp h h2 h3", after := "c = d", hypAfter := "Der s a (n * m)", hypAfterName := "h4", binders := "(f g s : R → R) (a b c d e k m n p q t u w y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "u", "w", "y"] }),
  ("Rng.der_congr", { about := "어디서나 값이 같은 함수는 미분계수도 같습니다. have에 미분과 g x = f x를 넣으면 Der g a m이 생깁니다.", hyp := "Der f a m", hyp2 := "(∀ x, g x = f x)", before := "c = d", tactic := "have h3 := der_congr h h2", after := "c = d", hypAfter := "Der g a m", hypAfterName := "h3", binders := "(f g s : R → R) (a b c d e k m n p q t u w y : R)", vars := ["f", "g", "s", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "u", "w", "y"] }),
  -- 연쇄 법칙 묶음 끝
  -- 삼각함수 묶음
  ("Rng.der_sub_const", { about := "x에서 상수를 뺀 함수 x - c의 미분계수는 어디서나 1입니다. have에 v x = x - c와 점 a를 넣습니다.", hyp := "(∀ x, v x = x - c)", before := "c = d", tactic := "have h2 := der_sub_const h a", after := "c = d", hypAfter := "Der v a 1", hypAfterName := "h2", binders := "(f g s u v : R → R) (a b c d e k m n p q t w y : R)", vars := ["f", "g", "s", "u", "v", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "w", "y"] }),
  ("Rng.der_shift", { about := "0에서의 미분계수를 a로 옮깁니다. u의 0에서의 미분계수가 m이고 f x = u (x - a)이면 f의 a에서의 미분계수는 m입니다. have에 미분, v x = x - a, f x = u (v x)를 넣습니다.", hyp := "Der u 0 m", hyp2 := "(∀ x, v x = x - a)", hyp3 := "(∀ x, f x = u (v x))", before := "c = d", tactic := "have h4 := der_shift h h2 h3", after := "c = d", hypAfter := "Der f a m", hypAfterName := "h4", binders := "(f g s u v : R → R) (a b c d e k m n p q t w y : R)", vars := ["f", "g", "s", "u", "v", "a", "b", "c", "d", "e", "k", "m", "n", "p", "q", "t", "w", "y"] })
  -- 삼각함수 묶음 끝
]

private def page? (id : String) : Option CardPage :=
  (cardPages.find? (·.1 == id)).map (·.2)

/-- A hypothesis of a page as the screen shows it: a numeral that had to be written with its
type (`(2 : MyNat) ∣ 1`, where no letter says which numbers these are) loses the annotation. -/
private def shownHyp (hyp : String) : String :=
  let s := ["0", "1", "2", "3", "4", "5"].foldl (fun s n => ((s.replace s!"({n} : MyNat)" n).replace s!"({n} : G)" n).replace s!"({n} : R)" n) hyp
  -- A "for all" hypothesis is written in parentheses so that it reads as one premise; the page shows it without.
  if s.startsWith "(∀" && s.endsWith ")" then ((s.drop 1).dropEnd 1).toString else s

/-- The page fields of a card in `worlds.json`. `before` is the goal as Lean prints it. -/
private def pageFields (p : CardPage) (before : String) : List (String × Json) :=
  let second : List (String × Json) := (if p.hyp2.isEmpty then [] else [("hyp2", Json.str (shownHyp p.hyp2))]) ++
    (if p.hyp3.isEmpty then [] else [("hyp3", Json.str (shownHyp p.hyp3))])
  let shownExample : List (String × Json) :=
    [("hyp", Json.str (if p.hypShown.isEmpty then shownHyp p.hyp else p.hypShown))] ++ second ++
    [("before", Json.str before), ("tactic", Json.str p.tactic), ("after", Json.str p.after)]
  let hypAfter : List (String × Json) := if p.hypAfter.isEmpty then [] else
    [("hypAfter", Json.str p.hypAfter)] ++ (if p.hypAfterName == "h" then [] else [("hypAfterName", Json.str p.hypAfterName)])
  [("about", p.about), ("example", Json.mkObj (shownExample ++ hypAfter))]

/-- Plays the example of a card page through the server and checks the goals after it.
Returns the goal before the move as Lean prints it. -/
def checkPage (env : Environment) (cfg : Server.Config) (id : String) (p : CardPage) :
    IO (Except String String) := do
  -- The hypothesis is written as a premise, so that its numerals are read together with
  -- the rest (a binder `(h : 0 = 1)` on its own would be about Lean's `Nat`).
  let hyp := (if p.hyp.isEmpty then "" else s!"{p.hyp} → ") ++ (if p.hyp2.isEmpty then "" else s!"{p.hyp2} → ") ++
    (if p.hyp3.isEmpty then "" else s!"{p.hyp3} → ")
  -- The page of a card is read in the world the card comes from: its namespace is open
  -- and the letters are its numbers.
  let rules := ({} : Rules).withWorldOfCard (parseName id)
  let ns := rules.ns
  let text := if p.binders.isEmpty then s!"∀ ({" ".intercalate p.vars} : {rules.carrier}), {hyp}{p.before}"
    else s!"∀ {p.binders}, {hyp}{p.before}"
  let st ← match ← openState cfg env (.shown text (p.vars.length + (if p.hyp.isEmpty then 0 else 1) + (if p.hyp2.isEmpty then 0 else 1) + (if p.hyp3.isEmpty then 0 else 1))) rules with
    | .ok st => pure st
    | .error f => return .error s!"card page `{id}`: `{text}` does not open: {f.message}"
  let hypShown (gs : List MVarId) : MetaM String := do
    let some g := gs.head? | return ""
    g.withContext do
      match (← getLCtx).findFromUserName? (Name.mkSimple p.hypAfterName) with
      | some d => return (← ppShown (← instantiateMVars d.type))
      | none => return ""
  let targets (gs : List MVarId) : MetaM (List String) := gs.mapM fun g => g.withContext do
    return (← ppShown (← instantiateMVars (← g.getType)))
  let .ok (shown, _, _, _) ← runElab cfg "" st.core st.metaSt st.term (targets st.goals) (ns := ns)
    | return .error s!"card page `{id}`: could not print the goal"
  match ← runStep cfg st p.tactic with
  | .error f => return .error s!"card page `{id}`: `{p.tactic}` failed ({f.kind}): {f.message}"
  | .ok next =>
    match ← runElab cfg "" next.core next.metaSt next.term (targets next.goals) (ns := ns) with
    | .error f => return .error s!"card page `{id}`: {f.message}"
    | .ok (after, _, _, _) =>
      let got := " / ".intercalate after
      if got != p.after then
        return .error s!"card page `{id}`: after `{p.tactic}` the goal is `{got}`, the page says `{p.after}`"
      if !p.hypAfter.isEmpty then
        match ← runElab cfg "" next.core next.metaSt next.term (hypShown next.goals) (ns := ns) with
        | .error f => return .error s!"card page `{id}`: {f.message}"
        | .ok (h, _, _, _) =>
          if h != p.hypAfter then
            return .error s!"card page `{id}`: after `{p.tactic}` {p.hypAfterName} is `{h}`, the page says `{p.hypAfter}`"
      return .ok (" / ".intercalate shown)

private def shortName (full : String) : String :=
  match full.toName with
  | .str _ s => s
  | _ => full

def cardsJson (env : Environment) (cfg : Server.Config) (worlds : List WorldData) : IO (Array Json × List String) := do
  let core : Core.State := { env, infoState := { enabled := false } }
  let mut out : Array Json := #[]
  let mut problems : List String := []
  let mut seen : List String := []
  let mut tidy := false
  let theoremCard (id kind : String) : IO (Except String Json) := do
    unless env.contains (parseName id) do return .error s!"card `{id}` is not in the environment"
    let described : MetaM _ := do
      return (← cardStatement (parseName id), ← cardSlots (parseName id))
    match ← runElab cfg "" core {} {} described (ns := (parseName id).getPrefix) with
    | .error f => return .error s!"card `{id}`: {f.message}"
    | .ok (((statement, eq), (hyps, nums)), _, _, _) =>
      return .ok <| Json.mkObj ([("id", Json.str id), ("name", Json.str (shortName id)), ("kind", Json.str kind),
        ("statement", Json.str statement), ("rewritable", Json.bool eq), ("op", Json.str (Server.cardOp statement)),
        ("slots", Json.mkObj [("hyps", strs hyps), ("nums", strs nums)])])
  for w in worlds do
    for st in w.stages do
      for t in st.givenTactics do
        unless seen.contains t do
          seen := t :: seen
          -- `at` is not a tactic of its own: the card is `rw` pointed at a hypothesis.
          -- Nor is `cases_or`: the card is `cases` pointed at a hypothesis that says "this or that".
          -- `cases_and` likewise, for a hypothesis that says "this and that".
          let name := if t == "at" then "rw … at" else if t == "cases_or" then "cases h" else if t == "cases_and" then "cases h ∧" else t
          out := out.push <| Json.mkObj ([("id", Json.str t), ("name", Json.str name), ("kind", Json.str "tactic"),
            ("statement", Json.str ""), ("rewritable", Json.bool false), ("op", Json.str ""),
            ("slots", Json.mkObj [("hyps", strs []), ("nums", strs [])])])
      let mut entries : List (String × String) := st.givenCards.map (·, "seed")
      if st.rewardCard then entries := entries ++ [(st.thm, "theorem")]
      for (id, kind) in entries do
        unless seen.contains id do
          seen := id :: seen
          match ← theoremCard id kind with
          | .ok j => out := out.push j
          | .error e => problems := problems ++ [e]
      if st.tidySlots > 0 && !tidy then
        tidy := true
        out := out.push <| Json.mkObj ([("id", Json.str "tidy"), ("name", Json.str "정돈"), ("kind", Json.str "tidy"),
          ("statement", Json.str ""), ("rewritable", Json.bool false), ("op", Json.str ""),
            ("slots", Json.mkObj [("hyps", strs []), ("nums", strs [])])])
  let mut paged : Array Json := #[]
  for j in out do
    let id := (j.getObjValAs? String "id").toOption.getD ""
    match page? id with
    | none => problems := problems ++ [s!"card `{id}` has no page in cardPages"]
    | some p =>
      match ← checkPage env cfg id p with
      | .error e => problems := problems ++ [e]
      | .ok before =>
        let fields := match j with
          | .obj kvs => kvs.toList
          | _ => []
        paged := paged.push (Json.mkObj (fields ++ pageFields p before))
  return (paged, problems)

/-- FNV-1a, 64 bit, over the UTF-8 bytes. Written out here so that the value does
not depend on the platform or the Lean version. -/
def fnv1a64 (s : String) : UInt64 :=
  s.toUTF8.foldl (fun h b => (h ^^^ b.toUInt64) * 1099511628211) 14695981039346656037

def hex16 (n : UInt64) : String :=
  let digits := (Nat.toDigits 16 n.toNat)
  String.ofList (List.replicate (16 - digits.length) '0' ++ digits)

/-- The two ends of a world link must agree. A world's `requires` names the stages
that open it, and each of those stages names the world in its `unlocks`; editing
only one end would open the world in one place and not the other. `unlocks` may
name a world that has no content yet (`integer`, `custom`); that is not a problem.
A board (`WorldData.board`) is named by no `unlocks`: its `requires` is the only end. -/
def checkLinks (worlds : List WorldData) : List String := Id.run do
  let stages := worlds.flatMap (·.stages)
  let mut problems : List String := []
  for w in worlds do
    for r in w.requires do
      match stages.find? (·.id == r) with
      | none => problems := problems ++ [s!"world {w.id}: requires `{r}`, which is not a stage"]
      | some st =>
        unless w.board || st.unlocks.contains w.id do
          problems := problems ++ [s!"world {w.id}: requires `{r}`, but `{r}` does not unlock {w.id}"]
  for st in stages do
    for u in st.unlocks do
      if let some w := worlds.find? (·.id == u) then
        unless w.requires.contains st.id do
          problems := problems ++ [s!"{st.id}: unlocks {u}, but world {u} does not require `{st.id}`"]
  return problems

structure Result where
  json : Json
  contentVersion : String
  checked : List Checked
  problems : List String

/-- A board holds challenge stages only, and they give nothing: no card, no tactic, no world.
The fourth and fifth difficulties are for boards alone (the lanterns of a world map draw at most three ✦).
The fifth is a famous theorem: the board marks it with ☠ and the app advises the greenhouse on entering. -/
def checkBoards (worlds : List WorldData) : List String := Id.run do
  let mut problems : List String := []
  for w in worlds do
    for st in w.stages do
      if w.board then
        if st.kind != "challenge" then
          problems := problems ++ [s!"{st.id}: a board stage is a challenge stage"]
        if st.rewardCard || !st.givenCards.isEmpty || !st.givenTactics.isEmpty || !st.unlocks.isEmpty || st.tidySlots != 0 then
          problems := problems ++ [s!"{st.id}: a board stage gives nothing"]
      else if st.difficulty > 3 then
        problems := problems ++ [s!"{st.id}: `difficulty: 4` and `5` are for a board stage"]
  return problems

/-- Every world hangs on a tree of `trees`, and every tree has a world. -/
def checkTrees (worlds : List WorldData) (trees : List TreeData) : List String :=
  (worlds.filter fun w => !trees.any (·.id == w.tree)).map (fun w => s!"world {w.id}: `{w.tree}` is not a tree")
    ++ (trees.filter fun t => !worlds.any (·.tree == t.id)).map (fun t => s!"tree {t.id} has no world")

/-- The tree every world hangs on unless it says otherwise. -/
def natTree : String := "nat"

/-- Tactic cards that only mean something for natural numbers. A tree other than the first
does not carry them over: `induction` on a group element is an error, not a move. -/
def natOnlyTactics : List String := ["induction"]

/-- Checks every stage of `worlds` and builds the catalog.

Hands pile up tree by tree. Theorem cards stay inside their tree: a stage holds the cards
of its own tree only, and of those the ones in its world's namespace (`WorldData.ns`). Tactic cards are what the player has learned, so a tree other than the
first starts with the tactic cards held after the stages that open its first world, without
`natOnlyTactics`. 「정돈」 is switched off outside the natural number tree. -/
def build (env : Environment) (cfg : Server.Config) (worlds : List WorldData)
    (trees : List TreeData := Garden.trees) : IO Result := do
  let mut hands : List (String × Hand) := []
  /- The tactic cards held after each stage of the main line. -/
  let mut tacticsAfter : List (String × List String) := []
  let mut checked : List Checked := []
  let mut problems : List String := []
  let mut ids : List String := []
  -- The tree whose hand the worlds of `tree` pile their cards on (`TreeData.hand`).
  let handOf (tree : String) : String :=
    match trees.find? (·.id == tree) with
    | some t => if t.hand.isEmpty then tree else t.hand
    | none => tree
  for w in worlds do
    let mut hand : Hand := match hands.lookup (handOf w.tree) with
      | some h => h
      | none => { tactics := ((w.requires.flatMap fun r => (tacticsAfter.lookup r).getD []).eraseDups).filter
                    (!natOnlyTactics.contains ·) }
    for st in w.stages do
      if ids.contains st.id then problems := problems ++ [s!"{st.id}: duplicate stage id"]
      ids := st.id :: ids
      hand := { tactics := (hand.tactics ++ st.givenTactics).eraseDups,
                cards := (hand.cards ++ st.givenCards).eraseDups }
      -- 「정돈」 belongs to the natural number tree for now: its loadout holds that tree's cards.
      let st := if handOf w.tree == natTree then st else { st with tidyLocked := true }
      -- A tree may hold more than one kind of number (the group `G` and the ring `R` of the
      -- algebra tree). A stage holds the cards about its own: the ones in its world's namespace.
      let c ← checkStage env cfg w.id st { hand with cards := hand.cards.filter ((w.ns ++ ".").isPrefixOf ·) }
      checked := checked ++ [c]
      problems := problems ++ c.problems.map (s!"{st.id}: " ++ ·)
      -- A challenge stage is off the main line: the card it gives (`integer.c2`) is not in the hand
      -- that later stages are checked with, so no stage can lean on a card the player may not have.
      if st.rewardCard && st.kind != "challenge" then
        hand := { hand with cards := (hand.cards ++ [st.thm]).eraseDups }
      tacticsAfter := (st.id, hand.tactics) :: tacticsAfter
    hands := (handOf w.tree, hand) :: hands.filter (·.1 != handOf w.tree)
  problems := problems ++ checkLinks worlds ++ checkBoards worlds ++ checkTrees worlds trees
  problems := problems ++ (← checkRflGuards env cfg)
  let (cards, cardProblems) ← cardsJson env cfg worlds
  problems := problems ++ cardProblems
  let body := [
    ("schema", (1 : Json)), ("lean", Json.str Lean.versionString),
    ("trees", Json.arr (trees.toArray.map fun t => Json.mkObj ([("id", Json.str t.id), ("name", Json.str t.name)] ++
      (if t.hand.isEmpty then [] else [("hand", Json.str t.hand)])))),
    ("worlds", Json.arr (worlds.toArray.map worldJson)),
    ("stages", Json.arr (checked.toArray.map stageJson)),
    ("cards", Json.arr cards)]
  let contentVersion := hex16 (fnv1a64 (Json.mkObj body).compress)
  let json := Json.mkObj (("contentVersion", Json.str contentVersion) :: body)
  return { json, contentVersion, checked, problems }

end Garden.Catalog
