module

prelude
public import Init.Tactics
public import Init.SimpLemmas
public import Init.Core
public import Init.MetaTypes

/-!
# Garden.Game

The rules of the game: the number type, the rule cards (the definitions of
addition, subtraction, multiplication, power and the numerals), and the game versions of a few tactics.

Every file under `Garden/` that ships with the app starts with `module` and
`prelude` and imports a handful of `Init` modules only. That keeps the data
bundle at a few megabytes (see `tools/make_data.py`).
-/

public section

/-- The natural numbers of the game. -/
inductive MyNat where
  | zero : MyNat
  | succ : MyNat → MyNat

namespace MyNat

def ofNat : Nat → MyNat
  | 0 => zero
  | n + 1 => succ (ofNat n)

instance instOfNat {n : Nat} : OfNat MyNat n := ⟨ofNat n⟩

/-- Addition. The body is not exposed, so the game can only use `add_zero` and `add_succ`. -/
def add : MyNat → MyNat → MyNat
  | a, zero => a
  | a, succ b => succ (add a b)

instance instAdd : Add MyNat := ⟨add⟩

/-- Multiplication. The body is not exposed, so the game can only use `mul_zero` and `mul_succ`. -/
def mul : MyNat → MyNat → MyNat
  | _, zero => zero
  | a, succ b => add (mul a b) a

instance instMul : Mul MyNat := ⟨mul⟩

/-- Power. The body is not exposed, so the game can only use `pow_zero` and `pow_succ`. -/
def pow : MyNat → MyNat → MyNat
  | _, zero => succ zero
  | a, succ b => mul (pow a b) a

instance instPow : HomogeneousPow MyNat := ⟨pow⟩

/-- Subtraction. There is nothing below `0`, so taking away more than there is stops at `0`
(the same values as Lean's `Nat.sub`). The body is not exposed, so the game can only use
`sub_zero`, `sub_succ`, `succ_sub_one` and `zero_sub_one`. There is no `pred`: taking one
away is written `a - 1`. -/
def sub : MyNat → MyNat → MyNat
  | a, zero => a
  | a, succ b =>
    match sub a b with
    | zero => zero
    | succ c => c

instance instSub : Sub MyNat := ⟨sub⟩

/-- Factorial: `fact n` is `n!`. The body is not exposed, so the game can only use `fact_zero`
and `fact_succ` (the prime tree, `Garden/World/Factor.lean`). -/
def fact : MyNat → MyNat
  | zero => succ zero
  | succ n => mul (succ n) (fact n)

/-! ## Rule cards

Definitions the player is handed instead of proving: what the numerals `1`, `2`, …
stand for, and how `+`, `*` and `^` are computed. They are true by definition, so there is
nothing to prove; the game rfl (`with_reducible rfl`) cannot see through them,
which is why they come as cards. In `worlds.json` they have kind `seed`, and the app
shows them as 규칙 카드. A stage lists the ones it gives out. Everything else the
player holds is a theorem they proved. -/

theorem one_eq_succ_zero : (1 : MyNat) = succ 0 := by rfl

theorem two_eq_succ_one : (2 : MyNat) = succ 1 := by rfl

theorem three_eq_succ_two : (3 : MyNat) = succ 2 := by rfl

theorem four_eq_succ_three : (4 : MyNat) = succ 3 := by rfl

theorem five_eq_succ_four : (5 : MyNat) = succ 4 := by rfl

theorem add_zero (a : MyNat) : a + 0 = a := by rfl

theorem add_succ (a b : MyNat) : a + succ b = succ (a + b) := by rfl

theorem mul_zero (a : MyNat) : a * 0 = 0 := by rfl

theorem mul_succ (a b : MyNat) : a * succ b = a * b + a := by rfl

theorem pow_zero (a : MyNat) : a ^ 0 = 1 := by rfl

theorem pow_succ (a b : MyNat) : a ^ succ b = a ^ b * a := by rfl

theorem fact_zero : fact 0 = 1 := by rfl

theorem fact_succ (n : MyNat) : fact (succ n) = succ n * fact n := by rfl

theorem sub_zero (a : MyNat) : a - 0 = a := by rfl

theorem sub_succ (a b : MyNat) : a - succ b = a - b - 1 := by rfl

theorem succ_sub_one (a : MyNat) : succ a - 1 = a := by rfl

theorem zero_sub_one : (0 : MyNat) - 1 = 0 := by rfl

/-! ### Rule cards of the forest

Two facts about `succ` that cannot be proved from the cards: taking the next number
loses nothing (`succ_inj`), and `0` is nobody's next number (`zero_ne_succ`). They are
the first cards that are not equations. `succ_inj` is an arrow, used with `apply`;
`a ≠ b` is the arrow `a = b → False`. -/

theorem succ_inj {a b : MyNat} (h : succ a = succ b) : a = b := MyNat.succ.inj h

theorem zero_ne_succ (a : MyNat) : (0 : MyNat) ≠ succ a := fun h => MyNat.noConfusion h

/-! ### Rule card of the cancellation world

The same fact as `zero_ne_succ`, read the other way round: a next number is never `0`.
It is a card of its own because the game matches shapes as written, and the
hypotheses of this world come out as `succ a = 0`. -/

theorem succ_ne_zero (a : MyNat) : succ a ≠ (0 : MyNat) := fun h => MyNat.noConfusion h

/-- Induction that shows `0` and `succ n` instead of the raw constructors. -/
@[induction_eliminator]
theorem induction {motive : MyNat → Prop} (zero : motive 0)
    (succ : ∀ n, motive n → motive (succ n)) (t : MyNat) : motive t := by
  induction t with
  | zero => exact zero
  | succ n ih => exact succ n ih

/-- Case split that shows `0` and `succ d` instead of the raw constructors.
Unlike `induction` there is no induction hypothesis. -/
@[cases_eliminator]
theorem cases_zero_succ {motive : MyNat → Prop} (zero : motive 0)
    (succ : ∀ n, motive (succ n)) (t : MyNat) : motive t := by
  cases t with
  | zero => exact zero
  | succ n => exact succ n

end MyNat

/-! ## Game tactics -/

/- The game's `rw` only rewrites. Lean's own `rw` tries `rfl` afterwards and so closes
the goal the moment both sides match. In the game the player sees the rewritten goal
(`succ k = succ k`) and closes it with the `rfl` card. This rule is newer than Lean's,
so it is tried first; `nth_rw` below expands to `rw` and goes through it too. -/
macro_rules
  | `(tactic| rw $c [$rs,*] $(l)?) =>
    `(tactic| rewrite $c [$rs,*] $(l)?)

/- The game's `induction n`. Lean's own form hides the names of the new number
and of the induction hypothesis, so the game always calls them `k` and `ih`. The
longer forms of `induction` are left alone. -/
set_option hygiene false in
macro_rules
  | `(tactic| induction $x:ident) =>
    `(tactic| induction $x:ident with | zero => ?_ | succ k ih => ?_)

/- The game's `cases n`: `n` is `0` or the next number of some `d`. Like `induction`,
the game picks the name of the new number. Hypotheses that mention `n` follow along. -/
set_option hygiene false in
macro_rules
  | `(tactic| cases $x:ident) =>
    `(tactic| cases $x:ident with | zero => ?_ | succ d => ?_)

/-- `nth_rw n [h]` rewrites only the `n`-th place where `h` fits.
The app sends this when the player taps one place in the goal, or with `at h`
when the place is in a hypothesis. -/
macro "nth_rw " n:num " [" rules:Lean.Parser.Tactic.rwRule,* "]" loc:(Lean.Parser.Tactic.location)? : tactic =>
  `(tactic| rw (occs := .pos (List.cons $(⟨n.raw⟩) List.nil)) [$rules,*] $(loc)?)

/-- `use t` answers a goal of the form "there is a number such that …" with the number `t`
and leaves the claim about `t` as the new goal. It does not try to close that goal:
Lean's own `exists` runs `trivial` afterwards, which would finish some stages by itself
(the same reason the game's `rw` has no `rfl`). One value per move.

A definition counts as "there is …" when it unfolds to `Exists` through reducible
definitions and instances, e.g. a world's `a ≤ b`. The server finds those goals the
same way (`witness` in `Garden/Server/Tree.lean`). -/
macro "use " t:term : tactic => `(tactic| with_reducible_and_instances refine ⟨$t, ?_⟩)

/-- `apply c at h` puts the hypothesis `h` into the arrow `c` (a card or another
hypothesis) and replaces `h` by what comes out: with `h : succ a = succ b`,
`apply succ_inj at h` leaves `h : a = b`. `a ≠ b` counts as the arrow `a = b → False`.
Only the syntax lives here, so that the engine can read the line with the few `Init`
modules the app ships. What it does is in `Garden.Tactic`. -/
syntax (name := Garden.applyAt) "apply " term " at " ident : tactic

/-- `obtain h` takes the number out of a hypothesis that says "there is a number such
that …": with `h : a ≤ b` it leaves a new number `c` and `hc : a + c = b`. The game
picks the names. Like `apply … at`, only the syntax lives here (Lean's own `obtain`
is not among the `Init` modules the app ships); what it does is in `Garden.Tactic`. -/
syntax (name := Garden.obtain) "obtain " ident : tactic

/-- `set c := e` gives the expression `e`, which stands on the board, the name `c`: it
leaves a new letter `c` and the hypothesis `hc : e = c`. The board itself does not change;
the player puts `c` where `e` stands with `rw [hc]`, and takes it back with `rw [← hc]`.
Like `apply … at`, only the syntax lives here; what it does is in `Garden.Tactic`. -/
syntax (name := Garden.set) "set " ident " := " term : tactic

/- The game's `intro`. A bare `intro` would give the new hypothesis a name the player
cannot write, so the game always calls it `h`, the way `induction` says `k` and `ih`.
`intro x` with a name is left alone. -/
set_option hygiene false in
macro_rules
  | `(tactic| intro) => `(tactic| intro h)

/-! ## Stage data -/

namespace Garden

/-- The number chips of the `use` card, unless a world says otherwise. -/
def defaultUseNums : List String :=
  List.cons "0" <| List.cons "1" <| List.cons "2" List.nil

/-- The operation chips of the `use` card, unless a world says otherwise. A symbol goes
between two values (`a + b`), a name goes in front of one (`succ a`). -/
def defaultUseOps : List String :=
  List.cons "+" <| List.cons "*" <| List.cons "succ" List.nil

/-- One stage. Written with the `Stage` command, read by `export-content` and the server.
Card names are full Lean constant names such as `MyNat.add_zero`. -/
structure StageData where
  /-- `seed.1`, `add.4`, `add.c1` -/
  id : String
  /-- The name the player sees. -/
  name : String
  /-- `theorem`, `practice`, `boss` or `challenge` -/
  kind : String
  /-- Moves for three stars. One tactic is one move, and so is one rewrite rule. -/
  par : Nat
  /-- How hard a challenge stage is, 1 to 3 (the app shows that many ✦). 0 for every other kind. -/
  difficulty : Nat := 0
  /-- The Lean theorem this stage proves. -/
  thm : String
  /-- "새로 배우는 것" in the level design. -/
  teaches : String
  /-- Tactic cards handed out when the stage opens. -/
  givenTactics : List String
  /-- Rule cards handed out when the stage opens. -/
  givenCards : List String
  /-- Three hints, from a nudge to the next move. -/
  hints : List String
  /-- The model proof, one move per line, exactly as the app would send it. -/
  solution : List String
  /-- Whether clearing the stage gives `thm` as a card. -/
  rewardCard : Bool
  /-- 「정돈」 slots after clearing (0 = no change). -/
  tidySlots : Nat
  /-- Worlds that open when the stage is cleared. -/
  unlocks : List String
  /-- 「정돈」 cannot be used in this stage. -/
  tidyLocked : Bool := false
  /-- Number chips of the `use` card this stage adds to its world's. -/
  useNums : List String := List.nil
  /-- Operation chips of the `use` card this stage adds to its world's. -/
  useOps : List String := List.nil
  /-- How many leading binders of the statement are on screen when the stage opens
  (`opens: 1`). `none`: every named one, as `Server.namedBinders` counts them. A stage
  that proves `∀ a b, …` by induction on `n` opens with `n` alone, so that the
  induction hypothesis still speaks of every `a` and `b`. -/
  opens : Option Nat := none

structure WorldData where
  id : String
  name : String
  /-- Boss stages that must be cleared first. -/
  requires : List String
  stages : List StageData
  /-- What a value given with `use` may be built from in this world, besides the
  variables on screen: the number chips and the operation chips. The app draws
  exactly these, and the server accepts exactly these operations. -/
  useNums : List String := defaultUseNums
  useOps : List String := defaultUseOps
  /-- The tree (the field of mathematics) the world hangs on. Hands pile up inside a tree:
  a stage holds the cards of its own tree only. -/
  tree : String := "nat"
  /-- The namespace of the world's theorems. It is open while one of its stages is played,
  so cards are written without it (`add_zero`, and `mul_assoc` for whichever tree is on screen). -/
  ns : String := "MyNat"
  /-- The type of the letters on screen: the numbers of the world. -/
  carrier : String := "MyNat"
  /-- A board: a world whose stages are picked from a table instead of walked in order
  (자연수+, `docs/NAT-PLUS-DESIGN.md`). Every stage is open once the world is, the stages give
  no cards, and the stages named in `requires` do not name the world back in `unlocks`:
  a board opens after many bosses, and none of them alone "opens" it. -/
  board : Bool := false

/-- One tree of the garden: a field of mathematics. Its worlds are the ones that name it
in `tree`, in the order of `Garden.worlds`. -/
structure TreeData where
  id : String
  name : String
  /-- The tree whose hand this tree shares, when it is not its own: the prime tree (`prime`)
  is about the natural numbers, so its stages hold the cards of the natural number tree and
  the cards won here are held there too. Empty for a tree with a hand of its own. -/
  hand : String := ""

end Garden
