# Domain spike: linear algebra, calculus and probability without Mathlib

Date: 2026-11-29. Base: `dante-won/MyLean` master `e7394d7`, Lean 4.33.0, no Mathlib.
Scratch clone: `~/domain-spike` in WSL (left in place, nothing committed, nothing pushed).

## Answer

Yes. All three domains can be defined by ourselves the way `MyNat` is, and played with the moves the
game already has plus the two planned for 1.5. Nothing here needs Mathlib.

- 100 candidate stages compile. 97 use only the allowed moves, and each `rfl` in them closes under the
  game's `with_reducible rfl`. The other 3 are in `Spike/Hard.lean` on purpose: they show the moves that are missing.
- After a 15-line patch to the scratch engine, the real game server (`garden-repl`, with `preCheck` and
  `postCheck` on) replays 91 of the 100 stages move by move. The 9 it refuses are listed under "Engine".
- One statement could not be proved at all with the allowed moves: `det (A * B) = det A * det B`.
- Typical stage (median): 5 moves, widest goal 24 characters. The existing 144 stages: 4 moves, 18 characters.
  14 of the 100 stages go past an existing maximum (moves 14, goal 81, hypothesis 44); they are flagged below.

| domain | recommendation |
|---|---|
| Scalars | Given as rule cards (a type `K` with 11 cards). Do not build integers from `MyNat`. |
| Linear algebra: vector space, linear maps, kernel | Self-defined. Fits today. |
| Linear algebra: 2×2 matrices | Self-defined, but only identities 「정돈」 can finish. `det (A * B)` goes out as a rule card, or waits for a ring-normalising move. |
| Linear algebra: basis and dimension | Theorems handed out as rule cards (rank–nullity, dimension of a sum). The stages are then `MyNat` arithmetic on `dim`. |
| Calculus: rules of differentiation | Self-defined with rule cards. The best fit of everything tried. |
| Calculus: ε–N limits | Possible with `have` and packaged inequality cards, but long and wide. A short boss world at most. |
| Probability and expectation | Self-defined with rule cards. Depends on `have` (6 of 10 probability stages). |

## What I built

Sources are in `Spike/`. Every file is shipped-style (`module`, `prelude`, imports only `Garden.*`), one
tactic per line. A rule card is a theorem ending in `:= given`; a stage is a theorem proved with `by`.

| file | sub-world | stages | rule cards handed out | given types and operations |
|---|---|---|---|---|
| `Algebra.lean` | 1 shared deck: adding (13), multiplying (9) | 22 | 11 | `K` and two classes that carry only `+ - 0` and `* 1` |
| `VecSpace.lean` | 2a vector space | 11 | 4 | `V`, `a • v` |
| `LinMap.lean` | 2b linear maps (12), 2c kernel (6) | 18 | 3 definitions | none: maps are functions `V → V` |
| `Matrix.lean` | 2d 2×2 matrices | 6 | 6 | `mat a b c d`, `det`, `tr`, `tp` |
| `Dim.lean` | 2e dimension | 4 | 6 | subspaces, `dim`, `ker`, `im` |
| `Deriv.lean` | 3a derivative rules | 14 | 12 | `F`, `D`, `X`, `sin`, `cos`, `exp`, `f ⊙ g` |
| `Limit.lean` | 3b ε–N limits | 6 | 15 + 3 definitions | `abs`, `half`, `max` |
| `Prob.lean` | 4 probability (10), 4b expectation (6) | 16 | 20 | events, `P`, `Pc`, `RV`, `E`, `Var`, `Cov` |
| `Hard.lean` | needs a new move | 3 | 0 | |
| `StageDsl.lean` | one stage written with the `Stage` command | (1) | | |

Design choices, and why:

- **One deck for every type.** The adding and multiplying cards are stated once over two small classes
  (`Grp`, `CRing`) that hold only the operations. `add_comm` then works on scalars, vectors, functions and
  random variables alike. The 22 base stages pay off four times: `eq_zero_of_add_self` proves `0 • v = 0`,
  `a • 0 = 0`, `f 0 = 0`, `D 0 = 0` and `E 0 = 0` in the same four moves, and `neg_unique` does the same for
  `-a • v`, `f (-v)`, `D (-f)` and `E (-X)`.
- **Functions as things, not lambdas.** For derivatives, `F` is a given type with `+` and `*`, and `X` is
  the function x. Goals read `D (X * X) = 2 * X`. With real lambdas `rw` cannot work under the binder and
  the goals fill with `fun x =>`.
- **Linear maps as two properties** (`Additive f`, `Scaling f`) of a function `V → V`, instead of one
  word "linear" with `∧`. That keeps `constructor` out. `intro`, `rw [hf]`, `apply hi at h`, `use` and
  `obtain` all see through a reducible definition already.
- **Conditional probability by the multiplication rule** `Pc A B * P B = P (A ∩ B)`, which holds with no
  side condition, so Bayes is 4 moves with no division.

## Scalars: given as cards, or built from MyNat?

Given as cards is much cheaper. `K` costs 11 rule cards and no proofs, and the same `K` serves as the
reals for limits and probability. Building integers from `MyNat` needs pairs or a quotient, about a dozen
ring laws proved by hand, then fractions for division and order, and it still cannot reach the reals.

What the given style runs into in the engine:

- **Cards must be theorems.** `preCheck` accepts a name as a card only if it is a `thmInfo`
  (`Garden/Server/Rules.lean:335`), so an `axiom` cannot be a card. In the spike each card is a theorem
  whose proof is one shared axiom `given`. For shipping, give each rule card its own named axiom, or build
  a model: one shared axiom proves anything, and a wrong card would make a whole world trivially true.
- **Types, operations and instances are not on the allow-list.** `postCheck` refuses `Dom.K`, `Dom.V`,
  `Dom.Grp` and the rest (`Rules.lean:32`). This was the first thing the server said for every stage.
- **`rfl`.** The game's `rfl` cannot prove anything about given operations, which is what we want. One
  trap: instances are reducible, so `instance : OfNat α 2 := ⟨1 + 1⟩` would let `rfl` close `2 = 1 + 1`.
  The spike hides `2` and `3` behind a plain definition (`CRing.two`), and `two_eq` is a card.
- **Numerals, subtraction, negation.** `0` and `1` come from the classes, `2` and `3` as above.
  `a - b` and `-a` print normally (`-a • v`, `- -a`); `sub_eq : a - b = a + -b` is a rule card.
- **`noncomputable`.** Definitions built on given things need the word (`Matrix.lean`). No effect at run time.
- The `rfl` guard list in `Catalog.lean:125-142` is about `MyNat` only and would need lines for `K`.

## Per domain

### Linear algebra

- **2a vector space (11 stages, 3–6 moves)**: `0 • v = 0`, `a • 0 = 0`, `-a • v = -(a • v)`, `(-1) • v = -v`,
  `2 • v = v + v`, `a • (u - v)`, and so on. Cancellation and uniqueness of zero and of negatives are in
  the shared deck (`add_left_cancel` 8 moves, `zero_unique` 3, `neg_unique` 3). Fits with today's moves.
- **2b linear maps (12 stages, 3–8 moves)**: `f 0 = 0`, `f (-v) = -f v`, `f (u - v)`, composition and sum
  keep sums and scaling. 「정돈」 with one card (`comp_apply` or `add_apply`) saves two moves in five of them.
- **2c kernel (6 stages, 3–9 moves)**: kernel closed under `+` and `•`; injective → trivial kernel (3 moves);
  trivial kernel → injective (9 moves). The `↔` form is in `Hard.lean`: it needs `constructor`.
- **2d matrices (6 stages)**: `A + B = B + A` 7 moves, `A * 1 = A` 3 moves with 「정돈」 (4 cards) against 15
  by hand, `det 1 = 1`, `det (tp A) = det A`, `tr (A * B) = tr (B * A)` 5 moves with 「정돈」 (4 cards).
  Goals are wide: 73 to 147 characters once a product is written out.
  **`det (A * B) = det A * det B` failed.** 「정돈」 with 15 cards sorts both sides but cannot cancel `x` against
  `-x` when they are not neighbours (`experiments/DetTidy.lean`, left failing on purpose). A hand proof would
  be 40 moves or more. Core Lean's `grind` closes it in one move once `K` is registered as a
  `Lean.Grind.CommRing` (`experiments/GrindTest.lean`), but see "Bundle" for what that costs.
- **2e dimension (4 stages, 4–12 moves)**: rank–nullity, `dim (S + T) + dim (S ∩ T) = dim S + dim T` and
  `dim S ≤ dim whole` as rule cards. Stages: trivial kernel → full image, trivial kernel → onto, direct
  sum, and "two planes in 3-space meet" (12 moves, 2 `have`). Playable, and they reuse the `MyNat` cards.

### Calculus

- **3a derivative rules (14 stages, median 5 moves)**: `(x²)' = 2x` 6 moves, `(x³)' = 3x²` 9, `(fgh)'` 4,
  `(sin · cos)'` 6, chain rule `sin(x²)` 4, `exp(2x)` 7, `(x eˣ)'` 5, `(-f)'`, `(f - g)'`, and
  "if `f * g = 1` then `f' g = -(f g')`" 6. The power rule `(xⁿ⁺¹)' = (n+1) xⁿ` by induction on `MyNat`
  works but is 21 moves; split it into base and step, or make it a boss.
- **3b ε–N limits (6 stages, 9–21 moves)**: constant sequence 9 moves with today's moves only. Shifted
  sequence 11, negated sequence 11, uniqueness of the limit 15, sum of limits 19. All but the first need
  `have h1 := h ε hε`, and the last three need `have h1 := hs (half ε) h0` with a compound value.
  Inequalities without `linarith` are the pain: the sum is 19 moves only because the triangle inequality
  and the addition of two `<` come packaged as one rule card (`abs_add_lt`). With the small cards instead
  (`abs_add`, `add_lt_add`, `lt_of_le_of_lt`, `add_sub_add_comm`) it is 21 moves with 8 `have`
  (`lim_add_raw`). Hypotheses are 50–62 characters wide, past today's maximum of 44, and the server prints
  `∃ N, …` as `Exists fun N => …` (see "Engine"). The smallest thing that helps is not a new move but
  packaged cards, plus `have` that accepts compound values. A `linarith`-like move was not tested.

### Probability

- **4 probability (10 stages, 2–12 moves)**: `P A + P Aᶜ = 1` 6, `P Aᶜ = 1 - P A` 2, `P ∅ = 0` 5,
  `P A ≤ 1` 3, monotonicity 7, inclusion–exclusion 12, Bayes in product form 4, Bayes with division 3,
  total probability 6, independence of the complement 10. Set identities such as
  `A ∩ B ∪ A ∩ Bᶜ = A` are handed out as rule cards rather than proved from boolean algebra.
- **4b expectation (6 stages, 3–6 moves)**: `E 0 = 0`, `E (-X)`, `E (a • X + b • 1) = a * E X + b`,
  `Cov X X = Var X`, `Cov` symmetric, independent → `Cov = 0`. Anything that expands a square
  (`Var (a • X)`, `E ((X - μ)²)`) needs the ring-normalising move and was not attempted.

## New moves and inputs, ranked by stages unlocked

| # | move or input | stages in this spike that need it | can content avoid it? |
|---|---|---|---|
| 1 | `have name := card arg…` (planned for 1.5), with values and hypotheses as arguments | 14: five of six limits, six of ten probability, `planes_meet`, `neg_neg`, one in `Hard` | No. Limits cannot start without it. |
| 2 | Values that name a given thing or apply a function: `Ω`, `half ε`, `max c d`, `P (B ∩ Aᶜ)`, `E X`, `s n - L` | 6 refused by the server today | No. A chip per world for its functions and constants. |
| 3 | A ring-normalising 「정돈」 | 1 failed (`det (A * B)`); it also gates every "expand and compare" stage I did not write (variance, `(a + b)²`, matrix products) | Only by handing those results out as cards. |
| 4 | Split a goal in two (`constructor`) and take an "and" hypothesis apart | 2 (`inj_iff_ker`, `comp_linear`) | Yes: state each direction, or each property, as its own stage. I did. |
| 5 | Open a definition in the goal (`unfold`) | 1 (`indep_compl_def`) | Yes: state the goal already opened. |
| 6 | Function equality (`ext`) | 0 | Yes: state things at a point, `(f ⊚ idm) v = f v`. |
| 7 | `cases h` on an "or" (planned for 1.5), `left`, `right` | 0 | Not needed by these domains so far. |

`rw [card value]` with an explicit value or hypothesis (`rw [← zero_add b]`, `rw [map_zero hf]`) appears
in 21 stages. The game already asks for a value in this case, so I counted it as existing; `rw [map_zero hf]`
passes a hypothesis rather than a number, which the app's value input may not offer yet.
「정돈」 is used in 7 stages: five with 1 card, two with 4 cards. Today's stages give at most 3 slots.

## Mobile usability numbers

Move counts are from my proofs, not from a shortest-proof search. Width is characters of the pretty-printed
goal or hypothesis line, taken at every step.

### Existing worlds (worlds.json + protocol/recordings/stages)

min / median / max. "statement" = characters of the goal the stage opens with; "widest goal" and "widest hyp" = the longest goal / hypothesis line seen anywhere in the stage recording.

| world | stages | moves (par) | statement | widest goal | widest hyp |
|---|---|---|---|---|---|
| intro | 5 | 1 / 3 / 4 | 5 / 13 / 13 | 5 / 13 / 13 | 0 / 10 / 10 |
| seed | 5 | 3 / 3 / 4 | 9 / 14 / 19 | 13 / 21 / 29 | 0 / 0 / 0 |
| add | 15 | 4 / 6 / 9 | 9 / 21 / 33 | 17 / 29 / 41 | 0 / 0 / 30 |
| mul | 18 | 3 / 5.5 / 12 | 9 / 24 / 49 | 9 / 29 / 63 | 0 / 0 / 32 |
| pow | 20 | 2 / 4 / 14 | 9 / 27 / 63 | 9 / 33 / 81 | 0 / 0 / 32 |
| implication | 18 | 1 / 3 / 8 | 5 / 5 / 23 | 5 / 5 / 23 | 0 / 18 / 26 |
| cancel | 15 | 2 / 4 / 9 | 5 / 5 / 9 | 5 / 5 / 10 | 14 / 18 / 31 |
| inequality | 19 | 2 / 5 / 12 | 5 / 9 / 23 | 5 / 15 / 35 | 0 / 14 / 26 |
| integer | 17 | 2 / 5 / 9 | 5 / 9 / 31 | 9 / 18 / 57 | 0 / 9 / 24 |
| canopy | 12 | 3 / 5.5 / 12 | 5 / 13 / 18 | 5 / 19.5 / 37 | 0 / 14 / 44 |
| **all** | 144 | 1 / 4 / 14 | 5 / 13 / 63 | 5 / 18 / 81 | 0 / 9 / 44 |

### Spike sub-worlds

| sub-world | stages | moves | statement | widest goal | widest hyp | over the existing maximum |
|---|---|---|---|---|---|---|
| 1 group | 13 | 3 / 4 / 8 | 5 / 9 / 33 | 5 / 10 / 37 | 0 / 13 / 18 | - |
| 1 ring | 9 | 3 / 4 / 5 | 9 / 15 / 27 | 9 / 19 / 32 | 0 / 0 / 0 | - |
| 3a derivative rules | 14 | 4 / 5 / 21 | 7 / 24 / 55 | 13 / 32 / 81 | 0 / 0 / 40 | D_pow |
| 2e dimension | 4 | 4 / 4.5 / 12 | 6 / 18.5 / 27 | 15 / 37 / 39 | 19 / 19 / 46 | planes_meet |
| X needs a new move | 3 | 5 / 11 / 17 | 10 / 14 / 34 | 16 / 32 / 36 | 16 / 31 / 48 | inj_iff_ker, indep_compl_def |
| 3b limits | 6 | 9 / 13 / 21 | 5 / 15 / 19 | 34 / 59 / 65 | 10 / 52.5 / 62 | lim_shift, lim_neg, lim_add, lim_add_raw, lim_unique |
| 2b linear maps | 12 | 3 / 5 / 8 | 7 / 16 / 37 | 15 / 39.5 / 50 | 0 / 15 / 15 | - |
| 2c kernel | 6 | 3 / 4.5 / 9 | 5 / 13 / 20 | 5 / 13 / 28 | 12 / 15 / 31 | - |
| 2d matrices | 6 | 3 / 5.5 / 15 | 9 / 35.5 / 63 | 21 / 77 / 147 | 0 / 0 / 0 | mat_mul_one_by_hand, tr_mul_comm |
| 4 probability | 10 | 2 / 5.5 / 12 | 7 / 18.5 / 35 | 7 / 24.5 / 63 | 0 / 22.5 / 48 | P_union, total_prob, indep_compl |
| 4b expectation | 6 | 3 / 4.5 / 6 | 7 / 14 / 31 | 15 / 30 / 45 | 0 / 0 / 25 | - |
| 2a vector space | 11 | 3 / 4 / 6 | 9 / 15 / 27 | 13 / 21 / 32 | 0 / 0 / 17 | - |
| **all** | 100 | 2 / 5 / 21 | 5 / 15 / 63 | 5 / 23.5 / 147 | 0 / 0 / 62 | |

Existing maxima used for the flags: moves 14, widest goal 81, widest hyp 44.

Existing 90th percentile: moves 9, widest goal 41, widest hyp 26. Spike 90th percentile: moves 11, widest goal 59, widest hyp 46.

Stages past an existing maximum, and what to do about each:

- Moves: `D_pow` 21, `lim_add_raw` 21, `lim_add` 19, `inj_iff_ker` 17, `lim_unique` 15, `mat_mul_one_by_hand` 15
  (3 with 「정돈」). Split or drop.
- Goal width: `tr_mul_comm` 147. Any written-out 2×2 product is 73 or more; three sub-worlds stay under 40.
- Hypothesis width: the limit stages 50–62, `planes_meet` 46, `P_union`, `total_prob`, `indep_compl` 48.
  These come from `have`: the instantiated card sits on screen as a hypothesis.

## Engine and DSL places hard-wired to MyNat

Line numbers are for master `e7394d7`. `engine-probe-patch.diff` is the patch I used in the scratch clone.

| place | what is hard-wired | effect seen | fix |
|---|---|---|---|
| `Garden/Server.lean:114` | Only the `MyNat` namespace is open | With `Dom` opened next to it, `rw [add_comm]` silently picks `MyNat.add_comm` and reports "no match"; `add_zero (a - 0)` is "Ambiguous term" | Open namespaces per world |
| `Garden/Server/Rules.lean:32` `baseConstants` | `MyNat` and its operations | `postCheck` refuses every stage: "`K` 카드를 아직 가지고 있지 않습니다" | Allow any constant of a `Garden` module that is not a theorem (3 lines), and add the core notation classes (`HSMul`, `Neg`, `HSub`, `HDiv`, `Union`, `Inter`, `LT`, `Max`, `And`, `Iff`) |
| `Rules.lean:315-338` `preCheck` names | A name in a line must be a card, a hypothesis or a base constant | 6 stages refused: `half`, `Ω`, `P`, `E` used inside a card's argument | Same rule as above |
| `Rules.lean:182` `valueProblem` | `use` values: variables, numerals, chips; a named chip takes one argument | `use u + v` passes; `use max c d` would not (not reached in the replay) | Chips with two arguments |
| `Rules.lean:49-52`, `:277`, `Server.lean:455` | `induction` and `cases` only on a `MyNat` | None: `D_pow` replays | Leave |
| `Garden/Tactic.lean:32` `evalApplyAt` | Elaborates the card with nothing postponed | `apply add_left_cancel at h` fails on a class-generic card: "typeclass instance problem is stuck" | 4 lines (in the patch) |
| `Tactic.lean:82` `obtainNames` | New numbers are called `c d e f g …` | Works, but those letters are scalars, matrix entries and functions in these worlds | Names per world |
| `Garden/Server/Tree.lean:24` `opName` | Symbols for `+ - * ^ ≤ …` only | The tree says `hSMul`, `neg`, `union`, `inter`, `comp` | Symbol table per world |
| `Tree.lean:73` | A local function applied to something is a leaf | `f (u + v)` and `s n` have no parts to tap, so no `nth_rw` inside | Recurse into the arguments |
| Server pretty-printing | The `∃` notation is not among the shipped `Init` modules | Goals show `Exists fun N => ∀ (n : MyNat), …` | Own unexpander in `Garden.Game` |
| `Server.lean:181-221` `elabStatement`, `checkStatementType` | Unknown names and open types become `MyNat` | Only matters for player-written theorems | Leave as a `MyNat` feature |
| `Garden/StageCmd.lean:83`, `:104` | Card and theorem names get the prefix `MyNat.` | `Stage` elaborates for a `K` statement (`StageDsl.lean`) but records wrong names | Use the current namespace |
| `Garden/Catalog.lean:44`, `:404`, `:125-142` | Strips `∀ (a b : MyNat),`; `rfl` guards about `MyNat` | Not run | Generalise the binder strip, add guards per domain |

Rough size: 60 to 100 lines of Lean across those files plus a per-world record (namespace, symbols,
chips, names). The first 15 lines took the replay from 0 to 91 of 100. I did not look at the Kotlin side
(variable types such as `V → V` on screen, Greek letters, chips), nor at `tools/level_audit.py` and
`engine_audit.py`, whose Python model knows only `MyNat` equations.

## Bundle impact

| | modules | .olean | .ir | total |
|---|---|---|---|---|
| Shipped today (what the server loads) | 19 | 8.38 MB | 2.81 MB | 11.20 MB |
| The 9 spike modules | 9 | 431 KB | 80 KB | 512 KB (+4.6%) |
| `Init.Grind.Ring.CommSolver` and what it imports (for `grind` on rings) | 63 | 16.0 MB | 4.4 MB | 20.4 MB |
| All of `Init.Grind` | 190 | 38.4 MB | 7.1 MB | 45.5 MB |

Sizes are unzipped. The spike modules need no new `Init` module. Real worlds would add stage texts on top:
an existing world carries 80–110 KB of `.ir` for those. `grind` would about triple the bundle, so the
ring-normalising move is better written as our own tactic inside the server (like `apply … at`), which adds
nothing to the bundle. That tactic was not written or tested here.

## Authoring time

By file timestamps the Lean for all 100 stages took about 10 minutes of my time: shared deck 3 minutes,
2a–2e 3, 3a and 3b 2, probability 1, `Hard.lean` 1. Two things failed on first compile: one ill-posed
stage (dropped) and the `apply … at` engine bug. This is a poor proxy for content cost. What remains per
stage is what costs today: three hints in five languages, the card texts, par tuning and the audits.

## Not done

- No hints, names or card texts; no `export-content` run; no shortest-proof search.
- No `linarith`-like move and no own ring normaliser were tried.
- The Android app and the emulator were not touched.

## Per-stage table

"Game server replay" is the real `garden-repl` with the patch, rules on, every Dom card in hand.

| sub-world | stage | statement | moves | which moves | widest goal (chars) | widest hyp | outside the allowed set | game server replay |
|---|---|---|---|---|---|---|---|---|
| 1 group | zero_add | `(a : α) : 0 + a = a` | 3 | rw×2, rfl | 9: `0 + a = a` | 0 | - | ok |
| 1 group | neg_add | `(a : α) : -a + a = 0` | 3 | rw×2, rfl | 10: `-a + a = 0` | 0 | - | ok |
| 1 group | add_left_cancel | `{a b c : α} (h : a + b = a + c) : b = c` | 8 | rw×7, rfl | 16: `-a + (a + b) = c` | 17 | - | ok |
| 1 group | eq_zero_of_add_self | `{a : α} (h : a + a = a) : a = 0` | 3 | nth_rw, apply at, exact | 5: `a = 0` | 17 | - | ok |
| 1 group | neg_unique | `{a b : α} (h : a + b = 0) : b = -a` | 3 | rw, apply at, exact | 6: `b = -a` | 18 | - | ok |
| 1 group | zero_unique | `{a b : α} (h : a + b = a) : b = 0` | 3 | nth_rw, apply at, exact | 5: `b = 0` | 17 | - | ok |
| 1 group | neg_neg | `(a : α) : - -a = a` | 4 | have, apply at, rw, rfl | 8: `- -a = a` | 14 | - | ok |
| 1 group | sub_self | `(a : α) : a - a = 0` | 3 | rw×2, rfl | 10: `a + -a = 0` | 0 | - | ok |
| 1 group | eq_of_sub_eq_zero | `{a b : α} (h : a - b = 0) : a = b` | 7 | rw×6, rfl | 16: `a + (-b + b) = b` | 13 | - | ok |
| 1 group | add_left_comm | `(a b c : α) : a + (b + c) = b + (a + c)` | 4 | rw×3, rfl | 25: `a + (b + c) = b + (a + c)` | 0 | - | ok |
| 1 group | add_add_add_comm | `(a b c d : α) : a + b + (c + d) = a + c + (b + d)` | 4 | rw×3, rfl | 37: `a + (b + (c + d)) = a + (c + (b + d))` | 0 | - | ok |
| 1 group | eq_sub_of_add_eq | `{a b c : α} (h : a + b = c) : b = c - a` | 7 | rw×6, rfl | 16: `b = -a + (a + b)` | 13 | - | ok |
| 1 group | sub_zero | `(a : α) : a - 0 = a` | 6 | rw×5, rfl | 16: `a + (-0 + 0) = a` | 0 | - | ok |
| 1 ring | one_mul | `(a : α) : 1 * a = a` | 3 | rw×2, rfl | 9: `1 * a = a` | 0 | - | ok |
| 1 ring | add_mul | `(a b c : α) : (a + b) * c = a * c + b * c` | 5 | rw×4, rfl | 29: `c * a + c * b = a * c + b * c` | 0 | - | ok |
| 1 ring | mul_zero | `(a : α) : a * 0 = 0` | 4 | apply, rw×2, rfl | 21: `a * 0 + a * 0 = a * 0` | 0 | - | ok |
| 1 ring | zero_mul | `(a : α) : 0 * a = 0` | 3 | rw×2, rfl | 9: `0 * a = 0` | 0 | - | ok |
| 1 ring | mul_neg | `(a b : α) : a * -b = -(a * b)` | 5 | apply, rw×3, rfl | 18: `a * b + a * -b = 0` | 0 | - | ok |
| 1 ring | neg_mul | `(a b : α) : -a * b = -(a * b)` | 4 | rw×3, rfl | 19: `-(b * a) = -(a * b)` | 0 | - | ok |
| 1 ring | two_mul | `(a : α) : 2 * a = a + a` | 4 | rw×3, rfl | 21: `1 * a + 1 * a = a + a` | 0 | - | ok |
| 1 ring | mul_sub | `(a b c : α) : a * (b - c) = a * b - a * c` | 5 | rw×4, rfl | 32: `a * b + -(a * c) = a * b - a * c` | 0 | - | ok |
| 1 ring | neg_mul_neg | `(a b : α) : -a * -b = a * b` | 4 | rw×3, rfl | 18: `- -(a * b) = a * b` | 0 | - | ok |
| 3a derivative rules | D_sq | `: D (X * X) = 2 * X` | 6 | rw×5, rfl | 25: `D X * X + X * D X = 2 * X` | 0 | - | ok |
| 3a derivative rules | D_zero | `: D (0 : F) = 0` | 4 | apply, rw×2, rfl | 15: `D 0 + D 0 = D 0` | 0 | - | ok |
| 3a derivative rules | D_two | `: D (2 : F) = 0` | 5 | rw×4, rfl | 13: `D (1 + 1) = 0` | 0 | - | ok |
| 3a derivative rules | D_two_mul | `(f : F) : D (2 * f) = 2 * D f` | 5 | rw×4, rfl | 27: `D 2 * f + 2 * D f = 2 * D f` | 0 | - | ok |
| 3a derivative rules | D_neg | `(f : F) : D (-f) = -D f` | 5 | apply, rw×3, rfl | 16: `D f + D (-f) = 0` | 0 | - | ok |
| 3a derivative rules | D_sub | `(f g : F) : D (f - g) = D f - D g` | 5 | rw×4, rfl | 24: `D f + D (-g) = D f - D g` | 0 | - | ok |
| 3a derivative rules | D_cube | `: D (X * X * X) = 3 * (X * X)` | 9 | rw×8, rfl | 45: `2 * X * X + X * X = 2 * (X * X) + 1 * (X * X)` | 0 | - | ok |
| 3a derivative rules | D_mul3 | `(f g h : F) : D (f * g * h) = D f * g * h + f * D g * h + f * g * D h` | 4 | rw×3, rfl | 81: `D f * g * h + f * D g * h + f * g * D h = D f * g * h + f * D g * h + f * g * D h` | 0 | - | ok |
| 3a derivative rules | D_sin_cos | `: D (sin * cos) = cos * cos - sin * sin` | 6 | rw×5, rfl | 49: `D sin * cos + sin * D cos = cos * cos - sin * sin` | 0 | - | ok |
| 3a derivative rules | D_sin_sq | `: D (sin ⊙ (X * X)) = cos ⊙ (X * X) * (2 * X)` | 4 | rw×3, rfl | 53: `D sin ⊙ (X * X) * D (X * X) = cos ⊙ (X * X) * (2 * X)` | 0 | - | ok |
| 3a derivative rules | D_exp_two | `: D (exp ⊙ (2 * X)) = 2 * exp ⊙ (2 * X)` | 7 | rw×6, rfl | 47: `D exp ⊙ (2 * X) * D (2 * X) = 2 * exp ⊙ (2 * X)` | 0 | - | ok |
| 3a derivative rules | D_x_exp | `: D (X * exp) = (1 + X) * exp` | 5 | rw×4, rfl | 37: `D X * exp + X * D exp = (1 + X) * exp` | 0 | - | ok |
| 3a derivative rules | D_inverse | `(f g : F) (h : f * g = 1) : D f * g = -(f * D g)` | 6 | apply, rw×4, rfl | 21: `f * D g + D f * g = 0` | 13 | - | ok |
| 3a derivative rules | D_pow | `(n : MyNat) : D (X ^ succ n) = num (succ n) * X ^ n` | 21 ⚠ moves | induction, rw×18, rfl×2 | 79: `num k.succ * X ^ k.succ + X ^ k.succ = num k.succ * X ^ k.succ + 1 * X ^ k.succ` | 40 | - | ok |
| 2e dimension | dim_im_of_ker_zero | `(f : Lin) (h : dim (ker f) = 0) : dim (im f) = dim whole` | 4 | rw×3, rfl | 37: `dim (im f) = dim (ker f) + dim (im f)` | 19 | - | ok |
| 2e dimension | onto_of_ker_zero | `(f : Lin) (h : dim (ker f) = 0) : Onto f` | 5 | apply, rw×3, rfl | 37: `dim (im f) = dim (ker f) + dim (im f)` | 19 | - | ok |
| 2e dimension | dim_direct_sum | `(S T : Subsp) (h : dim (S ∩ T) = 0) : dim (S + T) = dim S + dim T` | 4 | rw×3, rfl | 39: `dim (S + T) = dim (S + T) + dim (S ∩ T)` | 19 | - | ok |
| 2e dimension | planes_meet | `(S T : Subsp) (h3 : dim whole = 3) (hS : dim S = 2) (hT : dim T = 2) : dim (S ∩ T) ≠ 0` | 12 ⚠ hyp width | intro, have×2, rw×7, apply at, contradiction | 15: `dim (S ∩ T) ≠ 0` | 46 | - | ok |
| X needs a new move | inj_iff_ker | `{f : V → V} (hf : Additive f) : Inj f ↔ ∀ v, f v = 0 → v = 0` | 17 ⚠ moves | OUTSIDE, intro×7, rw×4, apply at, exact, apply×2, rfl | 36: `(∀ (v : V), f v = 0 → v = 0) → Inj f` | 31 | `constructor` | refused: `constructor` (card_not_owned Iff.intro) |
| X needs a new move | comp_linear | `{f g : V → V} (hf : Linear f) (hg : Linear g) : Linear (f ⊚ g)` | 5 | OUTSIDE×3, apply×2 | 16: `Additive (f ⊚ g)` | 16 | `cases hf with | intro hf1 hf2 => ?_`; `cases hg with | intro hg1 hg2 => ?_`; `constructor` | refused: `cases hf with | intro hf1 hf2 => ?_` (tactic_locked cases) |
| X needs a new move | indep_compl_def | `(A B : Ev) (h : Indep A B) : Indep A Bᶜ` | 11 ⚠ hyp width | OUTSIDE, have, apply at, rw×6, apply, rfl | 32: `P (A ∩ Bᶜ) = P A * 1 - P A * P B` | 48 | `unfold Indep` | refused: `unfold Indep` (card_not_owned Dom.Indep) |
| 3b limits | lim_const | `(c : K) : Lim (const c) c` | 9 | intro×4, use, rw×3, exact | 59: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs (const c n - c) < ε` | 10 | - | ok |
| 3b limits | lim_shift | `(s : MyNat → K) (L : K) (h : Lim s L) : Lim (shift s) L` | 11 ⚠ hyp width | intro×4, have, obtain, use, rw, apply×2, exact | 59: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs (shift s n - L) < ε` | 50 | - | ok |
| 3b limits | lim_neg | `(s : MyNat → K) (L : K) (h : Lim s L) : Lim (-s) (-L)` | 11 ⚠ hyp width | intro×4, have, obtain, use, rw×2, apply, exact | 57: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs ((-s) n - -L) < ε` | 50 | - | ok |
| 3b limits | lim_add | `(s t : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim t M) : Lim (s + t) (L + M)` | 19 ⚠ moves/hyp width | intro×4, have×5, obtain×2, use, rw×2, apply×3, exact×2 | 65: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs ((s + t) n - (L + M)) < ε` | 55 | - | refused: `have h1 := hs (half ε) h0` (card_not_owned Dom.half) |
| 3b limits | lim_add_raw | `(s t : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim t M) : Lim (s + t) (L + M)` | 21 ⚠ moves/hyp width | intro×4, have×8, obtain×2, use, apply at×2, rw×3, exact | 65: `0 < ε → ∃ N, ∀ (n : MyNat), N ≤ n → abs ((s + t) n - (L + M)) < ε` | 62 | - | refused: `have h1 := hs (half ε) h0` (card_not_owned Dom.half) |
| 3b limits | lim_unique | `(s : MyNat → K) (L M : K) (hs : Lim s L) (ht : Lim s M) : L = M` | 15 ⚠ moves/hyp width | apply, intro×2, have×6, obtain×2, apply at×2, rw, exact | 34: `∀ (ε : K), 0 < ε → abs (L - M) < ε` | 55 | - | refused: `have h1 := hs (half ε) h0` (card_not_owned Dom.half) |
| 2b linear maps | map_zero | `{f : V → V} (hf : Additive f) : f 0 = 0` | 4 | apply, rw×2, rfl | 15: `f 0 + f 0 = f 0` | 15 | - | ok |
| 2b linear maps | map_neg | `{f : V → V} (hf : Additive f) (v : V) : f (-v) = -f v` | 5 | apply, rw×3, rfl | 16: `f v + f (-v) = 0` | 15 | - | ok |
| 2b linear maps | map_sub | `{f : V → V} (hf : Additive f) (u v : V) : f (u - v) = f u - f v` | 5 | rw×4, rfl | 24: `f u + f (-v) = f u - f v` | 15 | - | ok |
| 2b linear maps | map_two | `{f : V → V} (hf : Additive f) (v : V) : f ((2 : K) • v) = f v + f v` | 3 | rw×2, rfl | 21: `f (2 • v) = f v + f v` | 15 | - | ok |
| 2b linear maps | map_comb | `{f : V → V} (hf : Additive f) (hs : Scaling f) (a b : K) (u v : V) : f (a • u + b • v) = a • f u + b • f v` | 4 | rw×3, rfl | 41: `f (a • u) + f (b • v) = a • f u + b • f v` | 15 | - | ok |
| 2b linear maps | idm_additive | `: Additive idm` | 3 | intro×2, tidy | 38: `∀ (v : V), idm (u + v) = idm u + idm v` | 0 | - | ok |
| 2b linear maps | comp_additive | `{f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f ⊚ g)` | 6 | intro×2, tidy, rw×2, rfl | 50: `∀ (v : V), (f ⊚ g) (u + v) = (f ⊚ g) u + (f ⊚ g) v` | 15 | - | ok |
| 2b linear maps | comp_additive_by_hand | `{f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f ⊚ g)` | 8 | intro×2, rw×5, rfl | 50: `∀ (v : V), (f ⊚ g) (u + v) = (f ⊚ g) u + (f ⊚ g) v` | 15 | - | ok |
| 2b linear maps | comp_scaling | `{f g : V → V} (hf : Scaling f) (hg : Scaling g) : Scaling (f ⊚ g)` | 6 | intro×2, tidy, rw×2, rfl | 42: `∀ (v : V), (f ⊚ g) (a • v) = a • (f ⊚ g) v` | 14 | - | ok |
| 2b linear maps | add_additive | `{f g : V → V} (hf : Additive f) (hg : Additive g) : Additive (f + g)` | 7 | intro×2, tidy, rw×3, rfl | 50: `∀ (v : V), (f + g) (u + v) = (f + g) u + (f + g) v` | 15 | - | ok |
| 2b linear maps | add_scaling | `{f g : V → V} (hf : Scaling f) (hg : Scaling g) : Scaling (f + g)` | 7 | intro×2, tidy, rw×3, rfl | 42: `∀ (v : V), (f + g) (a • v) = a • (f + g) v` | 14 | - | ok |
| 2b linear maps | comp_idm | `(f : V → V) (v : V) : (f ⊚ idm) v = f v` | 3 | rw×2, rfl | 17: `(f ⊚ idm) v = f v` | 0 | - | ok |
| 2c kernel | ker_add | `{f : V → V} (hf : Additive f) (u v : V) (hu : f u = 0) (hv : f v = 0) : f (u + v) = 0` | 5 | rw×4, rfl | 13: `f (u + v) = 0` | 15 | - | ok |
| 2c kernel | ker_smul | `{f : V → V} (hs : Scaling f) (a : K) (v : V) (hv : f v = 0) : f (a • v) = 0` | 4 | rw×3, rfl | 13: `f (a • v) = 0` | 14 | - | ok |
| 2c kernel | ker_trivial_of_inj | `{f : V → V} (hf : Additive f) (hi : Inj f) (v : V) (h : f v = 0) : v = 0` | 3 | rw, apply at, exact | 5: `v = 0` | 15 | - | ok |
| 2c kernel | inj_of_ker_trivial | `{f : V → V} (hf : Additive f) (hk : ∀ v, f v = 0 → v = 0) : Inj f` | 9 | intro×3, apply×2, rw×3, rfl | 28: `∀ (v : V), f u = f v → u = v` | 31 | - | ok |
| 2c kernel | image_add | `{f : V → V} (hf : Additive f) (u v : V) : ∃ w, f w = f u + f v` | 3 | use, rw, rfl | 21: `f (u + v) = f u + f v` | 15 | - | ok |
| 2c kernel | ker_of_both | `{f g : V → V} (u : V) (hu : f u = 0) (hv : g u = 0) : (f + g) u = 0` | 5 | rw×4, rfl | 13: `(f + g) u = 0` | 12 | - | ok |
| 2d matrices | mat_add_comm | `(a b c d e f g h : K) : mat a b c d + mat e f g h = mat e f g h + mat a b c d` | 7 | rw×6, rfl | 73: `mat (a + e) (b + f) (c + g) (d + h) = mat (e + a) (f + b) (g + c) (h + d)` | 0 | - | ok |
| 2d matrices | mat_mul_one | `(a b c d : K) : mat a b c d * 1 = mat a b c d` | 3 | rw×2, tidy | 81: `mat (a * 1 + b * 0) (a * 0 + b * 1) (c * 1 + d * 0) (c * 0 + d * 1) = mat a b c d` | 0 | - | ok |
| 2d matrices | mat_mul_one_by_hand | `(a b c d : K) : mat a b c d * 1 = mat a b c d` | 15 ⚠ moves | rw×14, rfl | 81: `mat (a * 1 + b * 0) (a * 0 + b * 1) (c * 1 + d * 0) (c * 0 + d * 1) = mat a b c d` | 0 | - | ok |
| 2d matrices | det_one | `: det 1 = (1 : K)` | 6 | rw×5, rfl | 21: `det (mat 1 0 0 1) = 1` | 0 | - | ok |
| 2d matrices | det_tp | `(a b c d : K) : det (tp (mat a b c d)) = det (mat a b c d)` | 5 | rw×4, rfl | 42: `det (tp (mat a b c d)) = det (mat a b c d)` | 0 | - | ok |
| 2d matrices | tr_mul_comm | `(a b c d e f g h : K) : tr (mat a b c d * mat e f g h) = tr (mat e f g h * mat a b c d)` | 5 ⚠ goal width | rw×4, tidy | 147: `tr (mat (a * e + b * g) (a * f + b * h) (c * e + d * g) (c * f + d * h)) = tr (mat (e * a + f * c) (e * b + f * d) (g * a + h * c) (g * b + h * d))` | 0 | - | ok |
| 4 probability | P_compl_add | `(A : Ev) : P A + P Aᶜ = 1` | 6 | have, apply at, rw×3, rfl | 14: `P A + P Aᶜ = 1` | 27 | - | ok |
| 4 probability | P_compl | `(A : Ev) : P Aᶜ = 1 - P A` | 2 | apply×2 | 14: `P Aᶜ = 1 - P A` | 0 | - | ok |
| 4 probability | P_empty | `: P ∅ = 0` | 5 | have, rw×2, apply at, exact | 7: `P ∅ = 0` | 18 | - | refused: `have h := P_compl_add Ω` (card_not_owned Dom.Ω) |
| 4 probability | P_le_one | `(A : Ev) : P A ≤ 1` | 3 | rw, apply×2 | 16: `P A ≤ P A + P Aᶜ` | 0 | - | ok |
| 4 probability | P_mono | `(A B : Ev) (h : A ⊆ B) : P A ≤ P B` | 7 | apply at×2, rw×2, have, apply×2 | 22: `P A ≤ P A + P (B ∩ Aᶜ)` | 38 | - | ok |
| 4 probability | P_union | `(A B : Ev) : P (A ∪ B) + P (A ∩ B) = P A + P B` | 12 ⚠ hyp width | have×2, apply at×2, rw×7, rfl | 63: `P A + (P (B ∩ Aᶜ) + P (A ∩ B)) = P A + (P (A ∩ B) + P (B ∩ Aᶜ))` | 48 | - | refused: `rw [add_comm (P (B ∩ Aᶜ))]` (card_not_owned Dom.P) |
| 4 probability | bayes_mul | `(A B : Ev) : Pc A B * P B = Pc B A * P A` | 4 | rw×3, rfl | 27: `Pc A B * P B = Pc B A * P A` | 0 | - | ok |
| 4 probability | bayes | `(A B : Ev) (h : P B ≠ 0) : Pc A B = Pc B A * P A / P B` | 3 | apply×2, exact | 27: `Pc A B = Pc B A * P A / P B` | 11 | - | ok |
| 4 probability | total_prob | `(A B : Ev) : P A = Pc A B * P B + Pc A Bᶜ * P Bᶜ` | 6 ⚠ hyp width | rw×3, have, apply at, exact | 35: `P A = Pc A B * P B + Pc A Bᶜ * P Bᶜ` | 47 | - | ok |
| 4 probability | indep_compl | `(A B : Ev) (h : P (A ∩ B) = P A * P B) : P (A ∩ Bᶜ) = P A * P Bᶜ` | 10 ⚠ hyp width | have, apply at, rw×6, apply, rfl | 32: `P (A ∩ Bᶜ) = P A * 1 - P A * P B` | 48 | - | ok |
| 4b expectation | E_zero | `: E 0 = 0` | 4 | apply, rw×2, rfl | 15: `E 0 + E 0 = E 0` | 0 | - | ok |
| 4b expectation | E_neg | `(X : RV) : E (-X) = -E X` | 5 | apply, rw×3, rfl | 16: `E X + E (-X) = 0` | 0 | - | ok |
| 4b expectation | E_affine | `(a b : K) (X : RV) : E (a • X + b • 1) = a * E X + b` | 6 | rw×5, rfl | 35: `E (a • X) + E (b • 1) = a * E X + b` | 0 | - | ok |
| 4b expectation | cov_self | `(X : RV) : Cov X X = Var X` | 3 | rw×2, rfl | 45: `E (X * X) - E X * E X = E (X * X) - E X * E X` | 0 | - | ok |
| 4b expectation | cov_comm | `(X Y : RV) : Cov X Y = Cov Y X` | 5 | rw×4, rfl | 45: `E (X * Y) - E X * E Y = E (Y * X) - E Y * E X` | 0 | - | refused: `rw [mul_comm (E X)]` (card_not_owned Dom.E) |
| 4b expectation | cov_of_indep | `(X Y : RV) (h : E (X * Y) = E X * E Y) : Cov X Y = 0` | 4 | rw×3, rfl | 25: `E (X * Y) - E X * E Y = 0` | 25 | - | ok |
| 2a vector space | zero_smul | `(v : V) : (0 : K) • v = 0` | 4 | apply, rw×2, rfl | 21: `0 • v + 0 • v = 0 • v` | 0 | - | ok |
| 2a vector space | smul_zero | `(a : K) : a • (0 : V) = 0` | 4 | apply, rw×2, rfl | 21: `a • 0 + a • 0 = a • 0` | 0 | - | ok |
| 2a vector space | neg_smul | `(a : K) (v : V) : -a • v = -(a • v)` | 5 | apply, rw×3, rfl | 18: `a • v + -a • v = 0` | 0 | - | ok |
| 2a vector space | neg_one_smul | `(v : V) : (-1 : K) • v = -v` | 3 | rw×2, rfl | 13: `-(1 • v) = -v` | 0 | - | ok |
| 2a vector space | smul_neg | `(a : K) (v : V) : a • -v = -(a • v)` | 5 | apply, rw×3, rfl | 18: `a • v + a • -v = 0` | 0 | - | ok |
| 2a vector space | two_smul | `(v : V) : (2 : K) • v = v + v` | 4 | rw×3, rfl | 21: `1 • v + 1 • v = v + v` | 0 | - | ok |
| 2a vector space | smul_sub | `(a : K) (u v : V) : a • (u - v) = a • u - a • v` | 5 | rw×4, rfl | 32: `a • u + -(a • v) = a • u - a • v` | 0 | - | ok |
| 2a vector space | neg_smul_neg | `(a : K) (v : V) : -a • -v = a • v` | 4 | rw×3, rfl | 18: `- -(a • v) = a • v` | 0 | - | ok |
| 2a vector space | smul_comm | `(a b : K) (v : V) : a • b • v = b • a • v` | 4 | rw×3, rfl | 23: `(a * b) • v = b • a • v` | 0 | - | ok |
| 2a vector space | sub_smul | `(a b : K) (v : V) : (a - b) • v = a • v - b • v` | 5 | rw×4, rfl | 32: `a • v + -(b • v) = a • v - b • v` | 0 | - | ok |
| 2a vector space | smul_cancel_two | `(u v : V) (h : u + u = v + v) : (2 : K) • (u - v) = 0` | 6 | rw×5, rfl | 19: `u + u - (v + v) = 0` | 17 | - | ok |
