module

prelude
public import Garden.World.Intro
public import Garden.World.Seed
public import Garden.World.Addition
public import Garden.World.Multiplication
public import Garden.World.Power
public import Garden.World.Implication
public import Garden.World.Cancel
public import Garden.World.Inequality
public import Garden.World.Integer
public import Garden.World.Canopy
public import Garden.World.Subtraction
public import Garden.World.Order
public import Garden.World.Parity
public import Garden.World.SubOrder
public import Garden.World.NatPlus1
public import Garden.World.Group
public import Garden.World.Hom
public import Garden.World.Commute
public import Garden.World.Plus
public import Garden.World.Ring
public import Garden.World.Expand
public import Garden.World.Field
public import Garden.World.And
public import Garden.World.Or
public import Garden.World.Not
public import Garden.World.Em
public import Garden.World.Set
public import Garden.World.Function
public import Garden.World.Prime
public import Garden.World.Factor
public import Garden.World.Linear
public import Garden.World.Calculus
public import Garden.World.Chain
public import Garden.World.Trig
public import Garden.World.Linear
public import Garden.World.Prob
public import Garden.World.Real
public import Garden.World.Limit
public import Garden.World.Continuity
public import Garden.World.Derivative

/-!
# Garden.Content

Everything the engine loads: the game rules (`Garden.Game`) and the worlds.
The server imports this module only. A new world is a new file under
`Garden/World/` plus one line here and one entry in `Garden.worlds`.
-/

public section

/-- A tactic defined by the game itself. It checks that the engine can run
syntax and macros that live in our own package, not only in `Init`. -/
macro "garden_tidy" : tactic =>
  `(tactic| simp only [MyNat.add_zero, MyNat.zero_add, MyNat.add_succ, MyNat.succ_add])


namespace Garden

/-- All worlds. Hands and tactic cards pile up in this order, so a world stands after the
worlds whose cards its stages may use: subtraction right after addition, then order, parity and
subtraction-with-order at the end (a new world goes last, so no shipped stage's hand changes).
The board 자연수+ stands after them all: its stages hold every card of the natural numbers.
Theorem cards pile up inside a tree (`WorldData.tree`), so the worlds of another tree may
stand anywhere after the stages that open them. -/
def worlds : List WorldData :=
  List.cons World.intro <| List.cons World.seed <| List.cons World.add <| List.cons World.sub <|
    List.cons World.mul <| List.cons World.pow <| List.cons World.implication <|
    List.cons World.cancel <| List.cons World.inequality <| List.cons World.integer <|
    List.cons World.canopy <| List.cons World.order <| List.cons World.parity <|
    List.cons World.suborder <| List.cons World.np1 <| List.cons World.group <| List.cons World.hom <|
    List.cons World.commute <| List.cons World.plus <| List.cons World.ring <|
    List.cons World.expand <| List.cons World.field <| List.cons World.and <|
    List.cons World.or <| List.cons World.not <| List.cons World.set <| List.cons World.em <|
    List.cons World.fn <| List.cons World.prime <| List.cons World.factor <| List.cons World.vec <| List.cons World.linmap <|
    List.cons World.event <| List.cons World.chance <| List.cons World.cond <| List.cons World.expect <|
    List.cons World.less <| List.cons World.posit <| List.cons World.abs <|
    List.cons World.limit <| List.cons World.limlaw <|
    List.cons World.limmul <| List.cons World.cont <| List.cons World.der <|
    List.cons World.deriv <| List.cons World.wave <|
    List.cons World.chain <| List.cons World.link <|
    List.cons World.angle <| List.cons World.trig List.nil

/-- The trees of the garden, in the order the map shows them. Every world names one of
them in `tree`. A tree opens when one of its worlds does. -/
def trees : List TreeData :=
  List.cons { id := "nat", name := "자연수" } <| List.cons { id := "algebra", name := "대수" } <|
    List.cons { id := "logic", name := "논리" } <| List.cons { id := "prime", name := "소수", hand := "nat" } <|
    List.cons { id := "linear", name := "선형대수", hand := "algebra" } <|
    List.cons { id := "calculus", name := "미적분", hand := "algebra" } <|
    List.cons { id := "prob", name := "확률", hand := "algebra" } <|
    List.cons { id := "real", name := "실수", hand := "algebra" } List.nil

end Garden
