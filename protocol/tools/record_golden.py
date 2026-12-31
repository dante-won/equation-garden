#!/usr/bin/env python3
"""Records the protocol sessions from the real game server, or checks them.

usage: record_golden.py [--check] [--only <text>] [--worlds <worlds.json>] <protocol dir> <server command and its arguments>

Two sets of files are written under <protocol dir>:

  golden/recorded/*.jsonl      the sessions that pin down protocol v1 (SCENARIOS below)
  recordings/stages/*.jsonl    one session per stage of worlds.json: the model
                               solution played under the stage's rules, with a
                               preview before every `use` and `have`, and a few
                               wrong moves

A golden session starts a fresh server. The stage sessions share one server, the way
the app keeps one server for every stage it opens: starting it takes ten seconds, and
a stage's moves take a fraction of one. The server goes on counting its stateIds from
one session to the next, so they are written counted from 0 in every file, as a fresh
server would hand them out. (Until 2026-12-31 every stage had a server of its own and
asked `applicableCards` for every state. The app stopped asking that, and those two
made up nearly all of the hour the check took. `applicableCards` is still pinned down
by the golden sessions.)
A file holds the server's first line (the ready event) and then request and
response lines in turn, exactly as they went over stdin/stdout, with two
changes that make the files stable: object keys are sorted and the timing
fields (`us`, `heartbeats`) are set to 0.

With --only, just the sessions whose name contains the text are played (`--only stages/group.`
while writing the stages of one world). Left-over files are not looked for then.

With --check nothing is written. The sessions are played again and compared
with the files; the exit status is 1 when a line differs or a file is missing
or left over. This is how "the PC REPL reproduces the golden files" is tested.

  cd lean-exp2/garden && lake build garden-repl
  python3 ../../protocol/tools/record_golden.py --check ../../protocol .lake/build/bin/garden-repl

The server has to know its content version (garden-repl computes it;
garden-server takes --content-version). `start` in the sessions sends the
version found in worlds.json, by default lean-exp2/garden/export/worlds.json.
"""
import json, os, re, subprocess, sys

IND = "induction {} with | zero => ?_ | succ d ih => ?_"

# Stands for the contentVersion of worlds.json in the requests below, and in the recorded files:
# the files keep this word where the server was sent or answered the real version, and `constants`
# (the size of the environment) as 0. Both change with every content change, and with them every
# recording would change on every new stage. Whoever replays a file puts the real version back
# (here, and GoldenCheck.replay in Kotlin).
CV = "<contentVersion>"

ZERO_ADD_RULES = {"cards": ["MyNat.add_zero", "MyNat.add_succ"], "tactics": ["rfl", "rw", "induction"], "tidy": []}
FOUR = ["MyNat.add_zero", "MyNat.zero_add", "MyNat.add_succ", "MyNat.succ_add"]
FOREST_RULES = {"cards": ["MyNat.add_zero", "MyNat.add_succ", "MyNat.succ_inj", "MyNat.zero_ne_succ"],
                "tactics": ["rfl", "rw", "induction", "exact", "at", "intro", "apply"], "tidy": []}


def run(state, tactic):
    return {"cmd": "runTactic", "stateId": state, "tactic": tactic}


def preview(state, tactic):
    return {"cmd": "runTactic", "stateId": state, "tactic": tactic, "preview": True}


USE_RULES = {"cards": ["MyNat.add_zero", "MyNat.add_assoc"], "tactics": ["rfl", "rw", "use", "obtain"], "tidy": []}


SCENARIOS = {
    "01-rfl": [
        {"cmd": "ping"},
        {"cmd": "openLevel", "statement": "∀ (a b : MyNat), a + b = a + b"},
        run(0, "with_reducible rfl"),
        {"cmd": "release", "stateIds": [0, 1]},
    ],
    "02-error-kinds": [
        {"cmd": "openLevel", "statement": "∀ (a : MyNat), a + 0 = a"},
        run(0, "with_reducible rfl"),
        run(0, "decide"),
        run(0, "rw [add_zeroo]"),
        run(0, "rw [add_succ]"),
        run(0, "rw ["),
        run(0, "repeat rw [add_comm]"),
        run(0, "sorry"),
        run(0, "rw [add_zero]"),
        run(0, "exact add_zero a"),
        {"cmd": "stats"},
        {"cmd": "release"},
    ],
    "03-zero-add": [
        {"cmd": "openLevel", "theorem": "MyNat.zero_add"},
        run(0, IND.format("n")),
        run(1, "rw [add_zero]"),
        # the game's rw only rewrites: 0 = 0 stays until rfl
        run(2, "rfl"),
        run(3, "rw [add_succ]"),
        run(4, "rw [ih]"),
        run(5, "rfl"),
        {"cmd": "release"},
    ],
    "04-add-comm": [
        {"cmd": "openLevel", "theorem": "MyNat.add_comm"},
        run(0, IND.format("b")),
        run(1, "garden_tidy"),
        run(2, "simp only [add_succ, succ_add, ih]"),
        {"cmd": "release"},
    ],
    "05-bad-requests": [
        {"cmd": "openLevel", "theorem": "MyNat.no_such_theorem"},
        {"cmd": "openLevel", "statement": "∀ (a : MyNat), a + = a"},
        run(99, "rfl"),
        {"cmd": "openLevel", "statement": "∀ (a : MyNat), a = a"},
        run(0, "with_reducible rfl"),
        run(1, "with_reducible rfl"),
        {"cmd": "shutdown"},
    ],
    # The six game requests, the rule fields and the expression trees.
    # Until stage 4 this session was written by hand (golden/designed).
    "06-game-rules": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": [
            {"name": "Garden.Custom.«내_덧셈_마법»", "statement": "∀ (a b : MyNat), a + b = b + a",
             "script": ["rw [add_comm]", "rfl"]},
            {"name": "Garden.Custom.«깨진_정리»", "statement": "∀ (a : MyNat), a + 0 = a",
             "script": ["rw [add_zeroo]"]},
        ]},
        {"cmd": "openLevel", "theorem": "MyNat.zero_add", **ZERO_ADD_RULES},
        run(0, "rw [add_comm]"),
        run(0, "simp only [add_zero]"),
        run(0, "induction n"),
        {"cmd": "applicableCards", "stateId": 1, "goal": 0},
        {"cmd": "applicableCards", "stateId": 1, "goal": 1},
        {"cmd": "checkStatement", "statement": "a + b = b + a"},
        {"cmd": "checkStatement", "statement": "a + = a"},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«영_더하기»", "statement": "∀ (a : MyNat), a + 0 = a",
         "script": ["rw [add_zero]", "rfl"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«거짓»", "statement": "∀ (a : MyNat), a + 0 = 0",
         "script": ["sorry"]},
        {"cmd": "release", "stateIds": [0, 1]},
    ],
    # What the two rule checks stop, and what custom theorems may do.
    "07-rule-bypass": [
        {"cmd": "start", "contentVersion": "some-other-content", "customTheorems": []},
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0. Before the tactic runs: locked tactics, more than one tactic in a line, cards not in hand
        {"cmd": "openLevel", "theorem": "MyNat.zero_add", **ZERO_ADD_RULES},
        run(0, "decide"),
        run(0, "exact?"),
        run(0, "rw [add_zero] <;> rfl"),
        run(0, "induction n with | zero => rw [add_zero] | succ k ih => ?_"),
        run(0, "rw [zero_add]"),
        run(0, "rfl"),
        # state 1. After it ran: only `cards` is given, so any tactic may be tried,
        # and the proof term is what gives the move away
        {"cmd": "openLevel", "theorem": "MyNat.zero_add", "cards": ["MyNat.add_zero", "MyNat.add_succ"]},
        run(1, "exact?"),
        run(1, "cases n"),
        run(1, "sorry"),
        # state 3. `contradiction` sees through the raw constructors, and is caught the same way
        {"cmd": "openLevel", "statement": "zero = succ a → False", "cards": []},
        run(3, "contradiction"),
        # state 4. 「정돈」 with four cards equipped
        {"cmd": "openLevel", "theorem": "MyNat.add_comm", "cards": FOUR, "tactics": ["rw", "induction"], "tidy": FOUR},
        run(4, "induction b"),
        run(5, "simp only [add_comm]"),
        run(5, "simp only [add_zero, zero_add] at ih"),
        run(5, "simp only [← add_zero]"),
        run(5, "simp only [add_zero, zero_add]"),
        run(6, "simp only [add_succ, succ_add, ih]"),
        # state 8. a card in hand that is not equipped
        {"cmd": "openLevel", "theorem": "MyNat.add_comm", "cards": FOUR, "tactics": ["rw", "induction"],
         "tidy": ["MyNat.add_succ"]},
        run(8, "simp only [add_zero]"),
        # statements: numbers are the game's numbers, premises get names
        {"cmd": "checkStatement", "statement": "0 + 0 = 0"},
        {"cmd": "checkStatement", "statement": "∀ n, n = n"},
        {"cmd": "checkStatement", "statement": "(0 : Nat) = 0"},
        {"cmd": "checkStatement", "statement": "sucx a = a"},
        {"cmd": "checkStatement", "statement": "a + 0"},
        # state 9, 10
        {"cmd": "openLevel", "statement": "a + b = c → c = a + b", "cards": [], "tactics": ["rw"], "tidy": []},
        run(9, "rw [h]"),
        # custom theorems: only cards of the content and earlier custom theorems
        {"cmd": "registerTheorem", "name": "Garden.Custom.«영_더하기»", "statement": "∀ (a : MyNat), a + 0 = a",
         "script": ["rw [add_zero]", "rfl"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«영_더하기»", "statement": "∀ (a : MyNat), a + 0 = a",
         "script": ["rw [add_zero]", "rfl"]},
        {"cmd": "registerTheorem", "name": "MyNat.add_zero", "statement": "∀ (a : MyNat), a + 0 = a",
         "script": ["rw [add_zero]", "rfl"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«지름길»", "statement": "∀ (a : MyNat), 0 + a = a",
         "script": ["cases a", "rfl"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«덜_끝난»", "statement": "∀ (a : MyNat), 0 + a = a",
         "script": ["induction a", "rw [add_zero]"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«영_두_번»", "statement": "∀ (a : MyNat), a + 0 + 0 = a",
         "script": ["rw [«영_더하기»]", "rw [«영_더하기»]", "rfl"]},
        # state 11, 12. a custom card in a level
        {"cmd": "openLevel", "statement": "∀ (a : MyNat), a + 0 + 0 = a",
         "cards": ["Garden.Custom.«영_두_번»"], "tactics": ["rw"], "tidy": []},
        {"cmd": "applicableCards", "stateId": 11, "goal": 0},
        run(11, "rw [«영_더하기»]"),
        run(11, "rw [«영_두_번»]"),
        {"cmd": "release"},
    ],
    # The moves of the forest: exact, rw … at, intro, apply, apply … at.
    "08-forest": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0, 1. exact takes one name and only what is the same as written
        {"cmd": "openLevel", "theorem": "MyNat.have_it", "cards": ["MyNat.add_zero"],
         "tactics": ["rfl", "rw", "exact"], "tidy": []},
        {"cmd": "applicableCards", "stateId": 0, "goal": 0},
        run(0, "exact h1"),
        run(0, "exact Eq.symm h2"),
        run(0, "exact rfl"),
        run(0, "exact h3"),
        run(0, "rw [h1] at h2"),
        run(0, "intro"),
        run(0, "exact h2"),
        # state 2, 3. an arrow written in the statement stays in the goal until intro
        {"cmd": "openLevel", "theorem": "MyNat.take_arrow", **FOREST_RULES},
        {"cmd": "applicableCards", "stateId": 2, "goal": 0},
        run(2, "intro x y"),
        run(2, "intro"),
        # state 4, 5, 6. arrows: forward on a hypothesis, backward on the goal
        {"cmd": "openLevel", "theorem": "MyNat.forest_path", **FOREST_RULES},
        {"cmd": "applicableCards", "stateId": 4, "goal": 0},
        run(4, "apply h2 at h"),
        run(4, "apply add_zero at h"),
        run(4, "exact h2 (h1 h)"),
        run(4, "apply h1 at h"),
        run(4, "apply h2"),
        run(4, "rw [h] at h1"),
        # state 8 … 14. the boss: ≠ is an arrow
        {"cmd": "openLevel", "theorem": "MyNat.ne_succ_self", **FOREST_RULES},
        run(8, "induction a"),
        {"cmd": "applicableCards", "stateId": 9, "goal": 0},
        run(9, "apply zero_ne_succ"),
        run(10, "intro"),
        {"cmd": "applicableCards", "stateId": 11, "goal": 0},
        {"cmd": "applicableCards", "stateId": 11, "goal": 0, "all": True},
        run(11, "contradiction"),
        run(11, "apply succ_inj at h"),
        run(12, "apply ih at h"),
        run(13, "exact h"),
        {"cmd": "release"},
    ],
    # The moves of the cancellation world: the game's narrow `contradiction`, `cases`,
    # induction with a hypothesis in hand, and one place of a hypothesis (`nth_rw … at`).
    "09-cancel": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0..2. contradiction needs a hypothesis that is `False` as written
        {"cmd": "openLevel", "theorem": "MyNat.absurd_hyp", "cards": ["MyNat.succ_ne_zero"],
         "tactics": ["rfl", "rw", "exact", "at", "intro", "apply", "contradiction"], "tidy": []},
        run(0, "contradiction"),
        run(0, "cases a"),
        run(0, "exact absurd h"),
        run(0, "apply succ_ne_zero at h"),
        {"cmd": "applicableCards", "stateId": 1, "goal": 0},
        run(1, "exact h"),
        run(1, "contradiction"),
        # state 3..5. cases splits a number into 0 and succ d and the hypothesis follows
        {"cmd": "openLevel", "theorem": "MyNat.eq_zero_of_add_eq_zero",
         "cards": ["MyNat.add_zero", "MyNat.add_succ", "MyNat.succ_ne_zero"],
         "tactics": ["rfl", "rw", "induction", "exact", "at", "apply", "contradiction", "cases"], "tidy": []},
        run(3, "cases h"),
        run(3, "cases a b"),
        run(3, "cases b"),
        {"cmd": "applicableCards", "stateId": 4, "goal": 0, "all": True},
        run(4, "contradiction"),
        run(3, "induction b"),
        # state 6, 7. induction with a hypothesis in hand: ih comes out as an arrow
        {"cmd": "openLevel", "theorem": "MyNat.add_right_cancel",
         "cards": ["MyNat.add_zero", "MyNat.add_succ", "MyNat.succ_inj"],
         "tactics": ["rfl", "rw", "induction", "exact", "at", "apply"], "tidy": []},
        run(6, "induction n"),
        run(6, "cases n"),
        # state 8..10. one place of a hypothesis
        {"cmd": "openLevel", "theorem": "MyNat.add_right_eq_self",
         "cards": ["MyNat.add_zero", "MyNat.add_left_cancel"],
         "tactics": ["rfl", "rw", "nth_rw", "exact", "at", "apply"], "tidy": []},
        run(8, "nth_rw 2 [← add_zero a] at h"),
        run(8, "nth_rw 3 [← add_zero a] at h"),
        run(9, "apply add_left_cancel at h"),
        {"cmd": "release"},
    ],
    # The `use` card: `witness` on a goal that asks for a number, previews, the grammar of a value.
    "08-use": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0..2. a ≤ c with h1 : a ≤ b, h2 : b ≤ c; taking the numbers out leaves
        # hd : a + d = b, he : b + e = c
        {"cmd": "openLevel", "theorem": "MyNat.le_trans", **USE_RULES},
        run(0, "obtain h1"),
        run(1, "obtain h2"),
        # a preview keeps nothing: no stateId, and state 2 stays as it was
        preview(2, "use d + e"),
        preview(2, "use succ (d + e) * 2"),
        # a value may only be variables, numerals and the operations of the chips
        run(2, "use hd"),
        run(2, "use add_zero"),
        run(2, "use _"),
        run(2, "use (d : MyNat)"),
        run(2, "use d ^ e"),
        run(2, "use d e"),
        run(2, "use by rfl"),
        run(2, "use q"),
        run(2, "use d +"),
        # the ways around the card are other tactics, and those are locked
        run(2, "exists d + e"),
        run(2, "refine ⟨d + e, ?_⟩"),
        run(2, "exact ⟨d + e, sorry⟩"),
        run(2, "rfl"),
        # state 3. a wrong value is not an error: the goal that is left cannot be proved
        run(2, "use 0"),
        # state 4. a typed line may name any number, also one that has no chip
        run(2, "use 17"),
        # state 5..9. the model proof. Once the number is given the goal no longer asks for one
        run(2, "use d + e"),
        run(5, "use 0"),
        preview(5, "use 0"),
        run(5, "rw [← add_assoc]"),
        run(6, "rw [hd]"),
        run(7, "rw [he]"),
        # a preview of the last move shows that no goal is left; the kernel is not asked
        preview(8, "rfl"),
        run(8, "rfl"),
        # state 10. without the `use` card the goal carries no `witness`
        {"cmd": "openLevel", "theorem": "MyNat.le_trans", "cards": [], "tactics": ["rfl", "rw"], "tidy": []},
        run(10, "use b"),
        {"cmd": "release"},
    ],
    # The moves of the inequality world: the game's `obtain h`, `left` and `right`.
    "10-inequality": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0..2. obtain takes the number out of `a ≤ b` and names it
        {"cmd": "openLevel", "theorem": "MyNat.le_antisymm", "cards": ["MyNat.add_zero"],
         "tactics": ["rfl", "rw", "exact", "at", "apply", "obtain", "left", "right"], "tidy": []},
        run(0, "obtain a"),
        run(0, "obtain h3"),
        run(0, "obtain ⟨c, hc⟩ := h1"),
        run(0, "left"),
        run(0, "obtain h1"),
        run(1, "obtain h2"),
        # an equation holds no number to take out
        run(2, "obtain hc"),
        # state 3..5. left and right choose a side of "or"
        {"cmd": "openLevel", "theorem": "MyNat.fork", "cards": ["MyNat.le_add_right"],
         "tactics": ["rfl", "rw", "exact", "apply", "left", "right"], "tidy": []},
        run(3, "constructor"),
        run(3, "left"),
        run(3, "right"),
        run(5, "apply le_add_right"),
        {"cmd": "applicableCards", "stateId": 3, "goal": 0},
        {"cmd": "release"},
    ],
    # A move that leaves a number open is not made: the board would show `?m.4` and a
    # goal that is not a statement. With the number written on the card it goes through.
    "11-value-needed": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        {"cmd": "openLevel", "theorem": "MyNat.dvd_zero", "cards": ["MyNat.mul_zero", "MyNat.pow_zero", "MyNat.dvd_mul_right"],
         "tactics": ["rfl", "rw", "apply", "use"], "tidy": []},
        run(0, "rw [← mul_zero]"),
        run(0, "rw [← mul_zero a]"),
        run(1, "apply dvd_mul_right"),
        # the same with a card of another world: `1` becomes `?a ^ 0`
        {"cmd": "openLevel", "statement": "∀ (a : MyNat), a ^ 0 = 1", "cards": ["MyNat.pow_zero"], "tactics": ["rfl", "rw"], "tidy": []},
        run(3, "rw [← pow_zero]"),
        run(3, "rw [← pow_zero a]"),
        {"cmd": "release"},
    ],
    # `have h := c x y` puts hypotheses and numbers into a card and adds what comes out.
    # `cases h` splits a hypothesis that says "this or that".
    "12-have": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0..3. two hypotheses into le_trans: the numbers come from their shapes
        {"cmd": "openLevel", "theorem": "MyNat.le_chain", "cards": ["MyNat.le_trans", "MyNat.le_add_right", "MyNat.le_antisymm"],
         "tactics": ["rfl", "rw", "exact", "apply", "obtain", "have"], "tidy": []},
        preview(0, "have h4 := le_trans h1 h2"),
        run(0, "have h4 := le_trans h1 h2"),
        run(1, "have h5 := le_trans h4 h3"),
        run(2, "exact h5"),
        # what does not go through: a name that is taken, shapes that differ, too few and too
        # many things put in, a statement, a pattern, no name, a card that is not in hand,
        # `Eq.symm`, a proof where a number goes
        run(0, "have h1 := le_trans h1 h2"),
        run(0, "have h4 := le_trans h2 h1"),
        run(0, "have h4 := le_trans h1"),
        run(0, "have h4 := le_trans h1 h2 h3"),
        run(0, "have h4 := le_trans h1 h2 a"),
        run(0, "have h4 : a ≤ c := le_trans a b c h1 h2"),
        run(0, "have ⟨x, hx⟩ := h1"),
        run(0, "have := le_trans h1 h2"),
        run(0, "have h4 := le_total a b"),
        run(0, "have h4 := Eq.symm h1"),
        run(0, "have h4 := le_add_right a (by exact b)"),
        run(0, "have h4 := le_add_right (le_refl a) b"),
        # state 4, 5. numbers given by hand; hypothesis slots left over leave an arrow
        run(0, "have h4 := le_add_right a (b + succ 2)"),
        run(0, "have h4 := le_antisymm h1"),
        # state 6..8. cases on "this or that": both branches keep the name
        {"cmd": "openLevel", "theorem": "MyNat.le_one_of", "cards": ["MyNat.zero_le", "MyNat.le_refl"],
         "tactics": ["rfl", "rw", "apply", "cases", "cases_or"], "tidy": []},
        {"cmd": "applicableCards", "stateId": 6, "goal": 0},
        run(6, "cases h"),
        run(7, "rw [h]"),
        run(6, "cases a"),
        # without the card `cases` still splits numbers only
        {"cmd": "openLevel", "theorem": "MyNat.le_one_of", "cards": [], "tactics": ["rfl", "rw", "cases"], "tidy": []},
        run(10, "cases h"),
        run(10, "cases a"),
        {"cmd": "release"},
    ],
    # The greenhouse: a statement and the card it makes, names, a proof under the rules of
    # the hand, and what `registerTheorem` refuses.
    "13-greenhouse": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # the statement, its card, and the name as the player typed it
        {"cmd": "checkStatement", "statement": "a + b + c = a + c + b", "name": "가운데_바꾸기"},
        {"cmd": "checkStatement", "statement": "a ≤ b → a ≤ succ b", "name": "lemma1"},
        {"cmd": "checkStatement", "statement": "a ∣ a * b"},
        # a power: `^` on the game's numbers is read through `instPowOfHomogeneousPow`
        {"cmd": "checkStatement", "statement": "a ^ (b + c) = a ^ b * a ^ c", "name": "거듭제곱_합"},
        # names that do not go through: a card of the game, a name the screen uses, a space, a keyword
        {"cmd": "checkStatement", "statement": "a + b = b + a", "name": "add_comm"},
        {"cmd": "checkStatement", "statement": "a + b = b + a", "name": "h2"},
        {"cmd": "checkStatement", "statement": "a + b = b + a", "name": "내 정리"},
        {"cmd": "checkStatement", "statement": "a + b = b + a", "name": "fun"},
        # a statement that is not finished, with a name: the statement is what is wrong
        {"cmd": "checkStatement", "statement": "a + b =", "name": "가운데_바꾸기"},
        # state 0..4. the proof, with the cards in hand
        {"cmd": "openLevel", "statement": "a + b + c = a + c + b", "cards": ["MyNat.add_assoc", "MyNat.add_comm"],
         "tactics": ["rfl", "rw", "induction", "tidy"], "tidy": []},
        run(0, "rw [add_assoc]"),
        run(1, "rw [add_comm b c]"),
        run(2, "rw [← add_assoc]"),
        run(3, "rfl"),
        # registered under the same rules: the answer has the card and what the proof is built from
        {"cmd": "registerTheorem", "name": "Garden.Custom.«가운데_바꾸기»", "statement": "a + b + c = a + c + b",
         "script": ["rw [add_assoc]", "rw [add_comm b c]", "rw [← add_assoc]", "rfl"],
         "cards": ["MyNat.add_assoc", "MyNat.add_comm"], "tactics": ["rfl", "rw", "induction", "tidy"], "tidy": []},
        # what is refused: the name again, a statement that is false, a proof that stops early,
        # a card that is not in hand, 「정돈」 with a card that is not in the slots
        {"cmd": "registerTheorem", "name": "Garden.Custom.«가운데_바꾸기»", "statement": "a + 0 = a", "script": ["rw [add_zero]", "rfl"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.거짓말", "statement": "a + b = a", "script": ["rfl"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.덜_끝남", "statement": "a + b + c = a + c + b", "script": ["rw [add_assoc]"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.없는_카드", "statement": "a * b = b * a", "script": ["rw [mul_comm]", "rfl"],
         "cards": ["MyNat.add_assoc", "MyNat.add_comm"], "tactics": ["rfl", "rw"], "tidy": []},
        {"cmd": "registerTheorem", "name": "Garden.Custom.빈_정돈", "statement": "a + 0 + 0 = a", "script": ["simp only [add_zero]"],
         "cards": ["MyNat.add_zero"], "tactics": ["rfl", "rw", "tidy"], "tidy": []},
        # with the card in a slot it goes through, and a theorem may be built on an earlier one
        {"cmd": "registerTheorem", "name": "Garden.Custom.영_두번", "statement": "a + 0 + 0 = a", "script": ["simp only [add_zero]"],
         "cards": ["MyNat.add_zero"], "tactics": ["rfl", "rw", "tidy"], "tidy": ["MyNat.add_zero"]},
        {"cmd": "registerTheorem", "name": "Garden.Custom.lemma1", "statement": "a + b + 0 = a + 0 + b",
         "script": ["rw [«가운데_바꾸기»]", "rfl"],
         "cards": ["Garden.Custom.«가운데_바꾸기»"], "tactics": ["rfl", "rw"], "tidy": []},
        # state 5, 6. in a level the card is written without its namespace, and lights up like any other.
        # A name that is not made of Latin letters needs its «» (the app writes the name the server gave).
        {"cmd": "openLevel", "theorem": "MyNat.add_right_comm", "cards": ["Garden.Custom.«가운데_바꾸기»", "Garden.Custom.lemma1"],
         "tactics": ["rfl", "rw"], "tidy": []},
        {"cmd": "applicableCards", "stateId": 5, "goal": 0},
        run(5, "rw [가운데_바꾸기]"),
        run(5, "rw [«가운데_바꾸기»]"),
        run(6, "rfl"),
        # the next launch: saved theorems come back in order, without the rules of the day
        # (nothing is in the slots, and 영_두번 is still a theorem). One that fails is reported.
        {"cmd": "start", "contentVersion": CV, "customTheorems": [
            {"name": "Garden.Custom.«가운데_바꾸기»", "statement": "a + b + c = a + c + b",
             "script": ["rw [add_assoc]", "rw [add_comm b c]", "rw [← add_assoc]", "rfl"]},
            {"name": "Garden.Custom.영_두번", "statement": "a + 0 + 0 = a", "script": ["simp only [add_zero]"]},
            {"name": "Garden.Custom.거짓말", "statement": "a + b = a", "script": ["rfl"]},
            {"name": "Garden.Custom.lemma1", "statement": "a + b + 0 = a + 0 + b", "script": ["rw [«가운데_바꾸기»]", "rfl"]}]},
        {"cmd": "release"},
    ],
    "14-iff": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # a ↔ statement makes a card that `rw` can use
        {"cmd": "checkStatement", "statement": "a = b ↔ b = a", "name": "뒤집기"},
        {"cmd": "registerTheorem", "name": "Garden.Custom.«뒤집기»", "statement": "a = b ↔ b = a",
         "script": ["constructor", "intro h", "rw [h]", "rfl", "intro h", "rw [h]", "rfl"]},
        # state 0. the card in a level: in `rw`, and in `apply` as one of its two arrows
        {"cmd": "openLevel", "statement": "∀ (x y : MyNat), y = x → x = y", "cards": ["Garden.Custom.«뒤집기»"],
         "tactics": ["rfl", "rw", "intro", "exact", "apply", "at"], "tidy": []},
        run(0, "rw [«뒤집기»]"),
        run(0, "rw [«뒤집기»] at h"),
        run(0, "apply «뒤집기».mp"),
        run(0, "apply «뒤집기».mpr at h"),
        # the whole card is not an arrow
        run(0, "apply «뒤집기»"),
        # state 5. a ↔ hypothesis: rw with it, either arrow on the goal or on a hypothesis, and the wrong arrow
        {"cmd": "openLevel", "statement": "∀ (x y : MyNat), (x = 0 ↔ y = 0) → y = 0 → x = 0", "cards": [],
         "tactics": ["rfl", "rw", "intro", "exact", "apply", "at"], "tidy": []},
        run(5, "rw [h]"),
        run(5, "apply h.mpr"),
        run(5, "apply h.mpr at h2"),
        run(5, "apply h.mp"),
        # state 9. `rfl` closes P ↔ P
        {"cmd": "openLevel", "theorem": "Logic.iff_swap", "cards": [],
         "tactics": ["rfl", "rw", "intro", "exact", "apply", "at"], "tidy": []},
        run(9, "rw [h]"),
        run(10, "rfl"),
        # a level without the card
        {"cmd": "openLevel", "statement": "∀ (x y : MyNat), y = x → x = y", "cards": [],
         "tactics": ["rfl", "rw", "intro", "exact", "apply", "at"], "tidy": []},
        run(12, "apply «뒤집기».mp"),
        {"cmd": "release"},
    ],
    "15-induction-again": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0. a + b = b + a. states 1-4: induction b, and the zero case closed
        {"cmd": "openLevel", "theorem": "MyNat.add_comm", "cards": FOUR, "tactics": ["rfl", "rw", "induction"], "tidy": []},
        run(0, "induction b"),
        run(1, "rw [add_zero]"),
        run(2, "rw [zero_add]"),
        run(3, "rfl"),
        # `k` came out of the induction and `ih` speaks about it: refused, and not in the `all` list
        run(4, "induction k"),
        {"cmd": "applicableCards", "stateId": 4, "goal": 0, "all": True},
        # state 5. `ih` speaks about `a` too, but the level opened with `a`: allowed.
        # The older `k` and the induction hypothesis the old `ih` hides come back as `k2`, `ih2`.
        run(4, "induction a"),
        # the `k` that `induction a` brought in is refused again, in both cases
        run(5, "induction k"),
        {"cmd": "applicableCards", "stateId": 5, "goal": 0, "all": True},
        {"cmd": "release"},
    ],
    # `set c := e` gives an expression on the board a name: a new letter and `hc : e = c`.
    "16-set": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # state 0. the goals of a level with the `set` card list what can be named (`set`):
        # what stands there twice first, the longer first
        {"cmd": "openLevel", "theorem": "MyNat.cancel_long", "cards": ["MyNat.add_comm", "MyNat.add_right_cancel"],
         "tactics": ["rfl", "rw", "at", "exact", "apply", "set"], "tidy": []},
        preview(0, "set c := m + n + m"),
        # states 1..5. the board stays as it is; `rw [hc] at h` puts the letter in
        run(0, "set c := m + n + m"),
        run(1, "rw [hc] at h"),
        run(2, "rw [add_comm c 2] at h"),
        run(3, "apply add_right_cancel at h"),
        run(4, "exact h"),
        # state 6. and back again
        run(2, "rw [← hc] at h"),
        # what does not go through: one letter, something that is not on the board as written,
        # a statement, a name that is taken, an expression that has a name already
        run(0, "set c := m"),
        run(0, "set c := n + m"),
        run(0, "set c := a = 2"),
        run(0, "set a := m + n"),
        run(0, "set h := m + n"),
        run(1, "set d := m + n + m"),
        # state 7. a second name, for a part of the first
        run(1, "set d := m + n"),
        # state 8. a level without the card: no `set` in the goal, and the line is locked
        {"cmd": "openLevel", "theorem": "MyNat.cancel_long", "cards": ["MyNat.add_comm", "MyNat.add_right_cancel"],
         "tactics": ["rfl", "rw", "at", "exact", "apply"], "tidy": []},
        run(8, "set c := m + n + m"),
        # state 9. numerals are read as the numbers of the board; elements of a group
        {"cmd": "openLevel", "statement": "a + (2 + 2) = 2 + 2 + b → a = b", "cards": [], "tactics": ["rw", "at", "set"], "tidy": []},
        run(9, "set c := 2 + 2"),
        {"cmd": "openLevel", "statement": "∀ (g h k : Grp.G), g * (h * k⁻¹) = h * k⁻¹ * g → g = g", "cards": [],
         "tactics": ["rw", "at", "set"], "tidy": []},
        run(11, "set c := h * k⁻¹"),
        # sets get a capital letter; statements are not named
        {"cmd": "openLevel", "statement": "∀ (x : Sets.U) (A B C : Sets.Set Sets.U), x ∈ (A ∩ B) ∪ C → x ∈ C ∪ (A ∩ B)", "cards": [],
         "tactics": ["rw", "at", "set"], "tidy": []},
        run(13, "set D := A ∩ B"),
        {"cmd": "openLevel", "statement": "∀ (P Q : Prop), (P ∧ Q) ∨ (P ∧ Q) → P ∧ Q", "cards": [], "tactics": ["rw", "at", "set"], "tidy": []},
        {"cmd": "release"},
    ],
    # The greenhouse: a theorem that says an arrow. The arrow the player puts in parentheses
    # at the end of the statement is not a premise: the proof starts with it in the goal and
    # the card stops before it.
    "17-arrow-conclusion": [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        # without parentheses every arrow is a premise, as before; with them the card has one slot
        {"cmd": "checkStatement", "statement": "∀ (P Q : Prop), ¬P → P → Q", "name": "거짓에서"},
        {"cmd": "checkStatement", "statement": "∀ (P Q : Prop), ¬P → (P → Q)", "name": "거짓에서"},
        # two arrows kept; parentheses around a premise or around the whole statement keep nothing
        {"cmd": "checkStatement", "statement": "a = b → (b = c → c = d → a = d)"},
        {"cmd": "checkStatement", "statement": "∀ (P Q R : Prop), (P → Q) → ((Q → R) → (P → R))"},
        {"cmd": "checkStatement", "statement": "(a = b → b = c) → a = b → a = c"},
        {"cmd": "checkStatement", "statement": "(a = b → b = a)"},
        # state 0..3. the proof starts with `P → Q` still in the goal
        {"cmd": "openLevel", "statement": "∀ (P Q : Prop), ¬P → (P → Q)", "cards": [],
         "tactics": ["intro", "apply", "at", "contradiction"], "tidy": []},
        run(0, "intro"),
        run(1, "apply h at h2"),
        run(2, "contradiction"),
        {"cmd": "registerTheorem", "name": "Garden.Custom.«거짓에서»", "statement": "∀ (P Q : Prop), ¬P → (P → Q)",
         "script": ["intro", "apply h at h2", "contradiction"],
         "cards": [], "tactics": ["intro", "apply", "at", "contradiction"], "tidy": []},
        # a new proof is made the new way: lines that name the premise the proof no longer starts with are refused
        {"cmd": "registerTheorem", "name": "Garden.Custom.«옛_방식»", "statement": "∀ (P Q : Prop), ¬P → (P → Q)",
         "script": ["apply h at h2", "contradiction"],
         "cards": [], "tactics": ["intro", "apply", "at", "contradiction"], "tidy": []},
        # state 4..6. in a level: put on the goal `R → S` the card leaves its one premise,
        {"cmd": "openLevel", "statement": "∀ (R S : Prop), ¬R → (R → S)", "cards": ["Garden.Custom.«거짓에서»"],
         "tactics": ["exact", "apply", "have"], "tidy": []},
        run(4, "apply «거짓에서»"),
        run(5, "exact h"),
        # state 7, 8. and with `have` it puts the arrow on the board. `S` is not decided by the premise.
        run(4, "have h2 := «거짓에서» h"),
        run(4, "have h2 := «거짓에서» h S"),
        run(7, "exact h2"),
        # the next launch: a proof saved before the arrow stayed in the goal names `h2` at once.
        # It comes back the old way; one made the new way comes back as it is; a wrong one is reported.
        {"cmd": "start", "contentVersion": CV, "customTheorems": [
            {"name": "Garden.Custom.«옛_방식»", "statement": "∀ (P Q : Prop), ¬P → (P → Q)", "script": ["apply h at h2", "contradiction"]},
            {"name": "Garden.Custom.«거짓에서»", "statement": "∀ (P Q : Prop), ¬P → (P → Q)",
             "script": ["intro", "apply h at h2", "contradiction"]},
            {"name": "Garden.Custom.«틀린_것»", "statement": "∀ (P Q : Prop), ¬P → (P → Q)", "script": ["contradiction"]}]},
        {"cmd": "openLevel", "statement": "∀ (R S : Prop), ¬R → (R → S)", "cards": ["Garden.Custom.«옛_방식»"],
         "tactics": ["exact", "apply", "have"], "tidy": []},
        # state 9, 10. states are numbered on across a `start`
        run(9, "apply «옛_방식»"),
        {"cmd": "release"},
    ],
}


def stage_session(stage, cards_by_id, order):
    """The model solution of one stage, as the app would play it."""
    rules = {"cards": stage["cards"], "tactics": stage["tactics"], "tidy": []}
    steps = [
        {"cmd": "start", "contentVersion": CV, "customTheorems": []},
        {"cmd": "openLevel", "theorem": stage["theorem"], **rules},
    ]
    # wrong moves on the first state, one per error kind the player can run into
    wrong = ["rw [", "decide"]
    if "rw" in stage["tactics"]:
        wrong.append("rw [add_zeroo]")
        later = [c for c in order if c not in stage["cards"] and cards_by_id[c]["kind"] in ("seed", "theorem")]
        if later:
            wrong.append("rw [{}]".format(cards_by_id[later[0]]["name"]))
        # a card in hand, pointed the way that usually does not fit: the newest one that is
        # neither the first move of the model solution (the same request would be recorded
        # twice, with two state ids) nor a card whose left side has a blank the right side
        # cannot fill (`rw [← pow_zero]` turns `1` into `?a ^ 0` and leaves `?a` as a goal).
        for cid in reversed(stage["cards"]):
            line = "rw [← {}]".format(cards_by_id[cid]["name"])
            left, _, right = cards_by_id[cid]["statement"].partition(" = ")
            blanks = set(re.findall(r"\b[a-z]\b", left)) - set(re.findall(r"\b[a-z]\b", right))
            if line != stage["solution"][0] and not blanks:
                wrong.append(line)
                break
    if "induction" not in stage["tactics"] and stage["goal"]["hyps"]:
        wrong.append("induction {}".format(stage["goal"]["hyps"][0]["name"]))
    if "exact" in stage["tactics"]:
        # a hypothesis that is not the goal as written (when it is, the move simply works)
        props = [h["name"] for h in stage["goal"]["hyps"] if h["type"] != "MyNat"]
        if props and "exact {}".format(props[0]) != stage["solution"][0]:
            wrong.append("exact {}".format(props[0]))
    # State ids are whatever the server hands out: a "wrong" move that happens
    # to work takes an id too. `_state` and `_save` name states instead.
    for tactic in wrong:
        steps.append({"cmd": "runTactic", "_state": 0, "tactic": tactic})
    if stage["solution"][0].startswith("use "):
        # a value that is accepted and leads nowhere, as the card plays it: preview, then apply.
        # Where 1 is the answer (integer.self) the probe is 0: the same line from the same state
        # twice would give the answer's first move two state ids.
        probe = "use 0" if stage["solution"][0] == "use 1" else "use 1"
        steps.append({"cmd": "runTactic", "_state": 0, "tactic": probe, "preview": True})
        steps.append({"cmd": "runTactic", "_state": 0, "tactic": probe})
    for n, line in enumerate(stage["solution"]):
        if line.startswith("use ") or line.startswith("have "):
            # the card asks what the goal would become before the value is applied
            steps.append({"cmd": "runTactic", "_state": n, "tactic": line, "preview": True})
        steps.append({"cmd": "runTactic", "_state": n, "tactic": line, "_save": n + 1})
    steps.append({"cmd": "release"})
    steps[1]["_save"] = 0
    return steps


def canon(obj):
    return json.dumps(obj, ensure_ascii=False, sort_keys=True, separators=(",", ":"))


def stable(line, version):
    obj = json.loads(line)
    for key in ("us", "heartbeats", "constants"):
        if key in obj:
            obj[key] = 0
    return canon(obj).replace(version, CV)


def comparable(line):
    """Only for --check. A timeout keeps just its kind: an endless move hits Lean's heartbeat
    limit or the server's wall clock, whichever comes first, and the message and pos differ."""
    try:
        obj = json.loads(line)
    except ValueError:
        return line
    error = obj.get("error")
    if isinstance(error, dict) and error.get("kind") == "timeout":
        obj["error"] = {"kind": "timeout"}
    return canon(obj)


def fill(obj, version):
    if isinstance(obj, dict):
        return {k: fill(v, version) for k, v in obj.items()}
    if isinstance(obj, list):
        return [fill(v, version) for v in obj]
    return version if obj == CV else obj


class Server:
    """A running server, and how far it has counted its stateIds."""

    def __init__(self, argv):
        self.p = subprocess.Popen(argv + ["--ir", "sig"], stdin=subprocess.PIPE,
                                  stdout=subprocess.PIPE, text=True, encoding="utf-8")
        self.ready = self.p.stdout.readline()
        self.next = 0

    def ask(self, req):
        self.p.stdin.write(req + "\n")
        self.p.stdin.flush()
        line = self.p.stdout.readline()
        if not line:
            raise EOFError("the server stopped answering")
        return line

    def close(self):
        try:
            self.p.stdin.close()
            self.p.wait(5)
        except Exception:
            self.p.kill()


def shifted(line, by):
    """The line with its stateId counted from the start of the session."""
    if by == 0 or '"stateId"' not in line:
        return line
    obj = json.loads(line)
    if isinstance(obj.get("stateId"), int):
        obj["stateId"] -= by
    return canon(obj)


def play(argv, steps, version, server=None):
    """Plays one session. Without `server` on a fresh one; with it on a server that
    played other sessions before, with the stateIds written as a fresh one counts them."""
    own = server is None
    if own:
        server = Server(argv)
    base = server.next
    lines = [stable(server.ready, version)]
    saved = {}
    try:
        for i, step in enumerate(steps):
            step = fill(step, version)
            if "_state" in step:
                step["stateId"] = saved[step["_state"]]
            req = canon({"id": i, **{k: v for k, v in step.items() if not k.startswith("_")}})
            answer = stable(server.ask(req), version)
            resp = json.loads(answer)
            if isinstance(resp.get("stateId"), int):
                server.next = max(server.next, resp["stateId"] + 1)
            lines.append(shifted(req, base).replace(version, CV))
            lines.append(shifted(answer, base))
            if "_save" in step:
                if not resp.get("ok"):
                    sys.exit("a step that has to succeed failed:\n  " + req + "\n  " + answer)
                saved[step["_save"]] = resp["stateId"]
    finally:
        if own:
            server.close()
    return lines


def main():
    args = sys.argv[1:]
    check = "--check" in args
    if check:
        args.remove("--check")
    only = None
    if "--only" in args:
        i = args.index("--only")
        only = args[i + 1]
        del args[i:i + 2]
    worlds_path = None
    if "--worlds" in args:
        i = args.index("--worlds")
        worlds_path = args[i + 1]
        del args[i:i + 2]
    if len(args) < 2:
        sys.exit(__doc__)
    protocol, argv = args[0], args[1:]
    worlds_path = worlds_path or os.path.join(protocol, "..", "lean-exp2", "garden", "export", "worlds.json")
    with open(worlds_path, encoding="utf-8") as f:
        worlds = json.load(f)
    version = worlds["contentVersion"]
    cards_by_id = {c["id"]: c for c in worlds["cards"]}
    order = [c["id"] for c in worlds["cards"]]

    sessions = {os.path.join("golden", "recorded", name): steps for name, steps in SCENARIOS.items()}
    for stage in worlds["stages"]:
        sessions[os.path.join("recordings", "stages", stage["id"])] = stage_session(stage, cards_by_id, order)

    problems = 0
    shared = None
    for name, steps in sessions.items():
        if only is not None and only not in name.replace(os.sep, "/"):
            continue
        path = os.path.join(protocol, name + ".jsonl")
        if name.startswith("golden"):
            lines = play(argv, steps, version)
        else:
            try:
                shared = shared or Server(argv)
                lines = play(argv, steps, version, shared)
            except EOFError:
                # The server died on this stage or on the one before. Play it alone,
                # so that the file shows what a fresh server answers, and go on with a new one.
                shared.close()
                shared = None
                lines = play(argv, steps, version)
        if check:
            try:
                with open(path, encoding="utf-8") as f:
                    want = f.read().split("\n")[:-1]
            except FileNotFoundError:
                print(name, "MISSING")
                problems += 1
                continue
            bad = [i for i in range(max(len(want), len(lines)))
                   if i >= len(want) or i >= len(lines) or comparable(want[i]) != comparable(lines[i])]
            print(name, len(steps), "exchanges", "ok" if not bad else "DIFFERENT")
            for i in bad[:3]:
                print("  line", i + 1)
                print("    file  :", want[i] if i < len(want) else "(nothing)")
                print("    server:", lines[i] if i < len(lines) else "(nothing)")
            problems += bool(bad)
        else:
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as f:
                f.write("\n".join(lines) + "\n")
            print(name, len(steps), "exchanges")
    if shared is not None:
        shared.close()
    # files that no scenario produces any more
    for folder in (os.path.join("golden", "recorded"), os.path.join("recordings", "stages")) if only is None else ():
        full = os.path.join(protocol, folder)
        for entry in sorted(os.listdir(full)) if os.path.isdir(full) else []:
            if entry.endswith(".jsonl") and os.path.join(folder, entry[:-6]) not in sessions:
                print(os.path.join(folder, entry), "is not produced by this script")
                problems += 1
    if check:
        print("\nproblems:", problems)
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
