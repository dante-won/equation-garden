module

prelude
public import Garden.World.Cancel
import Garden.StageCmd
import Garden.Tactic

/-!
# 부등식 (본줄기 14스테이지, 도전 5)

소거 보스가 연다. `a ≤ b` 는 "`a` 에 어떤 수를 더하면 `b` 가 된다"이고, 그 수를 내놓는 `use`(1번),
어느 쪽을 증명할지 고르는 `right`(4번)와 `left`(7번), 가정에서 그 수를 꺼내는 `obtain`(5번)을 배운다.

묶음은 내놓기(1~3번, 선택 판, 4번) → 꺼내기(5, 6번, 선택 판) → 마무리(7, 8번, 보스).
id가 숫자가 아닌 판 가운데 `inequality.shape`, `inequality.add_right` 는 설계의 "선택" 판이고,
`inequality.left`(4번 뒤), `inequality.step_down`(5번 뒤), `inequality.both_down`(`add_right` 뒤)은 1.4 에서 끼운
연습 판이다. 끼운 판은 카드를 주지 않는다.

도전 판은 ✦ 하나, ✦✦ 둘, ✦✦✦ 둘이다. 곱셈 없이 열리는 월드라 곱셈 카드를 쓰지 않는다.

`obtain h` 가 꺼낸 수와 그 식의 이름은 게임이 붙인다. 화면에 없는 첫 글자(`c`, `d`, `e`, …)와
거기에 `h` 를 붙인 이름이다(`Garden.Tactic` 의 `obtainNames`).

6번(`le_trans`)은 설계와 달리 카드를 주지 않는다. 가정 둘을 한 번에 받는 화살표라서 `apply … at` 으로도
목표에 대는 `apply` 로도 가운데 수가 정해지지 않아, 지금 있는 수로는 쓸 길이 없다.
-/

public section

namespace MyNat

/-- `a ≤ b`: adding some number to `a` gives `b`. Reducible, so that `use`, `obtain` and the
server's `witness` see the "there is a number" inside it. The sum is on the left, so that
the equation taken out with `obtain` (`hc : a + c = b`) works as a forward card. -/
@[expose, reducible] def le (a b : MyNat) : Prop := Exists fun c => a + c = b

@[reducible] instance instLE : LE MyNat := ⟨le⟩

Stage "inequality.1" "얼마를 더하면" theorem par: 2
  teaches: "use: 조건에 맞는 수를 하나 내놓기"
  tactics: ["use"]
  hints: "a ≤ a + b 는 'a에 어떤 수를 더하면 a + b가 된다'는 뜻입니다. 그러면 a에 무엇을 더해야 a + b가 되는지 구하세요."
         "use 카드를 누르고, 빈칸 ☐ 에 넣을 수를 재료 칩에서 골라 보세요. 적용하기 전에 바뀔 목표가 흐리게 미리 보입니다."
         "use b, rfl"
  theorem le_add_right (a b : MyNat) : a ≤ a + b := by
    use b
    rfl

Stage "inequality.2" "연습: 제자리" practice par: 3
  teaches: "화면에 없는 수 0 내놓기"
  hints: "a에 무엇을 더하면 a 그대로인지 구하세요."
         "이번에는 화면의 문자 말고 숫자 칩 0을 내놓아 보세요. 남은 a + 0 은 add_zero 로 정리하면 됩니다."
         "use 0, rw [add_zero], rfl"
  theorem le_refl (a : MyNat) : a ≤ a := by
    use 0
    rw [add_zero]
    rfl

Stage "inequality.3" "연습: 0에서 출발" practice par: 3
  teaches: "목표에 있는 수를 그대로 내놓기"
  hints: "0에 무엇을 더하면 a가 되는지 구하세요."
         "a를 내놓으면 0 + a = a 가 남습니다. zero_add 에 꼭 맞는 모양입니다."
         "use a, rw [zero_add], rfl"
  theorem zero_le (a : MyNat) : 0 ≤ a := by
    use a
    rw [zero_add]
    rfl

Stage "inequality.shape" "연습: 모양이 다른 증인" practice par: 3
  teaches: "값을 내놓은 뒤 자리 맞추기"
  hints: "더할 수는 b입니다. 내놓은 다음에 양변 모양을 맞춰 주세요."
         "b를 내놓으면 a + c + b = a + b + c 가 남습니다. 뒤의 두 수의 자리를 바꿔 주는 카드가 있었습니다."
         "use b, rw [add_right_comm], rfl"
  no_card
  theorem le_shape (a b c : MyNat) : a + c ≤ a + b + c := by
    use b
    rw [add_right_comm]
    rfl

Stage "inequality.4" "갈림길: 어느 쪽이 참일까" theorem par: 2
  teaches: "right: 둘 중 하나만 증명하면 된다. 먼저 어느 쪽이 참인지 본다"
  tactics: ["left", "right"]
  hints: "왼쪽은 b가 0이 아니면 거짓입니다. 참인 쪽을 골라 보세요."
         "∨ 는 '또는'이라는 뜻입니다. right 카드로 오른쪽 a ≤ a + b 를 고르면, 첫 판에서 받은 카드 le_add_right 가 바로 그 뜻입니다. apply 로 목표에 대 주세요."
         "right, apply le_add_right"
  no_card
  theorem fork (a b : MyNat) : a + b ≤ a ∨ a ≤ a + b := by
    right
    apply le_add_right

Stage "inequality.left" "연습: 이번에는 왼쪽" practice par: 4
  teaches: "left: 참인 쪽이 왼쪽일 때. 고른 뒤에는 그 쪽만 증명한다"
  hints: "다음 수가 더 작을 수는 없으므로 오른쪽은 거짓입니다. 이번에는 왼쪽을 골라 주세요."
         "left 카드로 왼쪽 a ≤ succ a를 고릅니다. a에 1을 더하면 succ a이므로 숫자 칩 1을 내놓고, 남은 a + 1은 add_one으로 정리하면 됩니다."
         "left, use 1, rw [add_one], rfl"
  no_card
  theorem fork_left (a : MyNat) : a ≤ succ a ∨ succ a ≤ a := by
    left
    use 1
    rw [add_one]
    rfl

Stage "inequality.5" "꺼내 쓰기" theorem par: 5
  teaches: "obtain: 가정 a ≤ b 안에 든 수를 꺼내기"
  tactics: ["obtain"]
  hints: "가정 h를 펼치면 a에 더한 수 c가 나옵니다. succ b에 닿으려면 얼마를 더해야 하는지 구하세요."
         "obtain 카드로 h를 펼치면 수 c와 가정 hc : a + c = b 가 생깁니다. c보다 하나 큰 succ c 를 내놓고, add_succ 로 succ 를 밖으로 꺼낸 다음 hc 를 써 주세요."
         "obtain h, use succ c, rw [add_succ], rw [hc], rfl"
  theorem le_succ_of_le (a b : MyNat) (h : a ≤ b) : a ≤ succ b := by
    obtain h
    use succ c
    rw [add_succ]
    rw [hc]
    rfl

Stage "inequality.step_down" "연습: 한 칸 아래에서 출발해도" practice par: 5
  teaches: "꺼낸 식과 목표의 모양이 다르면 succ를 옮겨 맞춘다"
  hints: "succ a에서 b까지 c를 더했다면, a에서 b까지는 그보다 하나 더 더해야 합니다."
         "obtain으로 h를 펼치면 hc : succ a + c = b가 나옵니다. succ c를 내놓고 add_succ로 succ를 밖으로 꺼내면 succ (a + c) = b가 됩니다. succ_add를 거꾸로 쓰면 succ a + c가 돼서 hc 그대로입니다."
         "obtain h, use succ c, rw [add_succ], rw [← succ_add], exact hc"
  no_card
  theorem le_of_succ_le (a b : MyNat) (h : succ a ≤ b) : a ≤ b := by
    obtain h
    use succ c
    rw [add_succ]
    rw [← succ_add]
    exact hc

Stage "inequality.6" "이어 붙이기" theorem par: 6
  teaches: "두 가정에서 꺼낸 두 수를 더해 내놓기"
  hints: "a에서 b까지, b에서 c까지 더한 수를 각각 꺼내 보세요. 그러면 a에서 c까지는 얼마인지 구하세요."
         "h1 과 h2 를 차례로 펼치면 d와 e가 나옵니다. d + e 를 내놓고 add_assoc 를 거꾸로 써서 괄호를 앞으로 옮기면 hd 를 쓸 수 있고, 남는 식은 he 그대로입니다."
         "obtain h1, obtain h2, use d + e, rw [← add_assoc], rw [hd], exact he"
  unlocks: ["integer"]
  theorem le_trans (a b c : MyNat) (h1 : a ≤ b) (h2 : b ≤ c) : a ≤ c := by
    obtain h1
    obtain h2
    use d + e
    rw [← add_assoc]
    rw [hd]
    exact he

Stage "inequality.add_right" "연습: 양쪽에 같은 것을 더해도" practice par: 5
  teaches: "증인은 그대로, 자리만 바꾼다"
  hints: "꺼낸 수를 그대로 내놓아 보세요."
         "h를 펼쳐서 나온 d를 그대로 내놓으면 a + c + d = b + c 가 남습니다. add_right_comm 으로 c와 d의 자리를 바꾸면 hd 를 쓸 수 있습니다."
         "obtain h, use d, rw [add_right_comm], rw [hd], rfl"
  theorem add_le_add_right (a b c : MyNat) (h : a ≤ b) : a + c ≤ b + c := by
    obtain h
    use d
    rw [add_right_comm]
    rw [hd]
    rfl

Stage "inequality.both_down" "연습: 양쪽에서 한 칸씩 내리기" practice par: 5
  teaches: "꺼낸 식을 다듬어 목표에 맞춘다: 증인은 그대로다"
  hints: "양변에서 succ를 한 겹씩 벗겨도 더한 수는 그대로입니다."
         "obtain으로 h를 펼쳐서 나온 c를 그대로 내놓으면 a + c = b가 남습니다. hc : succ a + c = succ b는 succ_add로 succ를 밖으로 꺼낸 다음 succ_inj로 한 겹 벗기면 바로 그 식이 됩니다."
         "obtain h, use c, rw [succ_add] at hc, apply succ_inj at hc, exact hc"
  no_card
  theorem le_of_succ_le_succ (a b : MyNat) (h : succ a ≤ succ b) : a ≤ b := by
    obtain h
    use c
    rw [succ_add] at hc
    apply succ_inj at hc
    exact hc

Stage "inequality.7" "0이거나 1 이상이거나" theorem par: 7
  teaches: "cases 다시 쓰기: 어느 쪽이 참인지가 경우마다 다르면 먼저 경우를 나눈다"
  hints: "a가 0일 때와 다음 수일 때 참인 쪽이 다릅니다. 소거 월드에서 받은 cases 카드로 먼저 경우를 나눠 보세요."
         "cases 로 a를 나눠 주세요. a가 0이면 왼쪽(left)이 0 = 0 입니다. a가 succ d 이면 오른쪽(right)을 고르고 d를 내놓으면 1 + d = succ d 가 남습니다. one_add 가 바로 그 뜻입니다."
         "cases a, left, rfl, right, use d, rw [one_add], rfl"
  theorem eq_zero_or_one_le (a : MyNat) : a = 0 ∨ 1 ≤ a := by
    cases a
    left
    rfl
    right
    use d
    rw [one_add]
    rfl

Stage "inequality.8" "연습: 0 아래는 없다" practice par: 3
  teaches: "꺼내 보면 소거 월드에서 본 모양이다"
  hints: "가정을 펼치면 a + c = 0이 나옵니다. 어디서 본 모양입니다."
         "obtain 으로 h를 펼치면 hc : a + c = 0 이 나옵니다. 소거 월드의 카드 eq_zero_of_add_eq_zero 에 넣으면 a = 0 이 됩니다."
         "obtain h, apply eq_zero_of_add_eq_zero at hc, exact hc"
  theorem le_zero (a : MyNat) (h : a ≤ 0) : a = 0 := by
    obtain h
    apply eq_zero_of_add_eq_zero at hc
    exact hc

Stage "inequality.9" "보스: 갔다가 돌아오면" boss par: 9
  teaches: "새로운 것 없음, 소거 월드의 카드 두 장이 결정타"
  hints: "더한 수 둘을 꺼낸 다음, 한 식을 다른 식에 넣어서 a로 시작해 a로 끝나는 식을 만들어 보세요."
         "h1 과 h2 를 펼치면 hc : a + c = b 와 hd : b + d = a 가 나옵니다. hc 를 거꾸로 써서 hd 의 b를 a + c 로 바꾸고 괄호를 뒤로 모으면 a + (c + d) = a 가 됩니다. 더해도 그대로라면 더한 것은 0이고, 합이 0이면 앞의 수도 0입니다. c가 0이면 hc 가 a = b 가 됩니다."
         "obtain h1, obtain h2, rw [← hc] at hd, rw [add_assoc] at hd, apply add_right_eq_self at hd, apply eq_zero_of_add_eq_zero at hd, rw [hd] at hc, rw [add_zero] at hc, exact hc"
  unlocks: ["canopy", "order"]
  theorem le_antisymm (a b : MyNat) (h1 : a ≤ b) (h2 : b ≤ a) : a = b := by
    obtain h1
    obtain h2
    rw [← hc] at hd
    rw [add_assoc] at hd
    apply add_right_eq_self at hd
    apply eq_zero_of_add_eq_zero at hd
    rw [hd] at hc
    rw [add_zero] at hc
    exact hc

Stage "inequality.c1" "도전: 앞에 더해도" challenge par: 2 difficulty: 1
  teaches: "모양을 뒤집으면 이미 가진 카드가 그 말을 한다"
  hints: "a ≤ a + b였다면 첫 판의 카드가 바로 그 내용이었을 것입니다."
         "add_comm으로 b + a를 a + b로 뒤집고, apply로 le_add_right를 목표에 대 주세요."
         "rw [add_comm], apply le_add_right"
  no_card
  theorem le_add_left (a b : MyNat) : a ≤ b + a := by
    rw [add_comm]
    apply le_add_right

Stage "inequality.c2" "도전: 앞에 같은 것을 더해도" challenge par: 4 difficulty: 2
  teaches: "카드를 목표에 대면 목표가 카드의 가정으로 바뀐다. 그 전에 모양부터 맞춘다"
  hints: "c가 뒤에 있었다면 '양변에 같은 것을 더해도'의 카드가 맞았을 것입니다."
         "add_comm에 자리를 골라서 c + a를 a + c로, c + b를 b + c로 뒤집어 주세요. 그러면 add_le_add_right의 결론과 같은 모양이라, apply로 목표에 대면 목표가 a ≤ b로 바뀝니다. 그것은 가정 h입니다."
         "rw [add_comm c a], rw [add_comm c b], apply add_le_add_right, exact h"
  no_card
  theorem add_le_add_left (a b c : MyNat) (h : a ≤ b) : c + a ≤ c + b := by
    rw [add_comm c a]
    rw [add_comm c b]
    apply add_le_add_right
    exact h

Stage "inequality.c3" "도전: 다음 수가 더 작을 수는 없다" challenge par: 6 difficulty: 2
  teaches: "꺼낸 식을 소거 월드의 카드가 알아보는 모양으로 고친다"
  hints: "가정을 펼쳐 보세요. a에 무언가를 더했는데 a 그대로라는 식이 숨어 있습니다."
         "obtain으로 h를 펼치면 hc : succ a + c = a가 나옵니다. succ_add로 succ를 밖으로 꺼낸 다음 add_succ를 거꾸로 써서 c 쪽에 씌우면 a + succ c = a가 됩니다. 더해도 그대로라면 더한 것은 0이어야 하는데, 다음 수는 0이 아닙니다."
         "obtain h, rw [succ_add] at hc, rw [← add_succ] at hc, apply add_right_eq_self at hc, apply succ_ne_zero at hc, contradiction"
  no_card
  theorem not_succ_le_self (a : MyNat) (h : succ a ≤ a) : (0 : MyNat) = 1 := by
    obtain h
    rw [succ_add] at hc
    rw [← add_succ] at hc
    apply add_right_eq_self at hc
    apply succ_ne_zero at hc
    contradiction

Stage "inequality.c4" "도전: 부등식끼리 더하기" challenge par: 9 difficulty: 3
  teaches: "꺼낸 두 수를 더해 내놓고, 네 수의 자리를 맞춘다"
  hints: "a에서 b까지, c에서 d까지 더한 수를 각각 꺼내 보세요. a + c에서 b + d까지는 그 둘을 합친 만큼입니다."
         "h1과 h2를 펼치면 he : a + e = b와 hf : c + f = d가 나옵니다. e + f를 내놓고, he와 hf를 거꾸로 써서 목표의 b와 d를 바꾸면 a + c + (e + f) = a + e + (c + f)가 됩니다. add_assoc로 왼쪽 괄호를 뒤로 모으고, add_left_comm에 c, e, f를 지정해서 c와 e를 바꾼 다음, add_assoc를 거꾸로 쓰면 같은 모양이 됩니다."
         "obtain h1, obtain h2, use e + f, rw [← he], rw [← hf], rw [add_assoc], rw [add_left_comm c e f], rw [← add_assoc], rfl"
  no_card
  tidy_locked
  theorem add_le_add (a b c d : MyNat) (h1 : a ≤ b) (h2 : c ≤ d) : a + c ≤ b + d := by
    obtain h1
    obtain h2
    use e + f
    rw [← he]
    rw [← hf]
    rw [add_assoc]
    rw [add_left_comm c e f]
    rw [← add_assoc]
    rfl

Stage "inequality.c5" "도전: 1 이하의 수는 둘뿐" challenge par: 12 difficulty: 3
  teaches: "경우 나누기, 꺼내기, 벗기기, 지우기가 한 판에 모인다"
  hints: "a가 0인 경우는 바로 끝납니다. 다음 수인 경우에는 가정을 펼쳐서 한 겹 벗겨 보세요."
         "cases로 a를 나눕니다. a가 0이면 왼쪽(left)이 0 = 0입니다. a가 succ d이면 오른쪽(right)을 고르고 h를 펼칩니다. hc : succ d + c = 1에서 succ_add로 succ를 꺼내고 1을 succ 0으로 펼쳐서 한 겹 벗기면 d + c = 0이 되고, 합이 0이면 d = 0입니다. 목표의 d를 0으로 바꾸고 1을 펼치면 양변이 같아집니다."
         "cases a, left, rfl, right, obtain h, rw [succ_add] at hc, rw [one_eq_succ_zero] at hc, apply succ_inj at hc, apply eq_zero_of_add_eq_zero at hc, rw [hc], rw [one_eq_succ_zero], rfl"
  no_card
  theorem le_one (a : MyNat) (h : a ≤ 1) : a = 0 ∨ a = 1 := by
    cases a
    left
    rfl
    right
    obtain h
    rw [succ_add] at hc
    rw [one_eq_succ_zero] at hc
    apply succ_inj at hc
    apply eq_zero_of_add_eq_zero at hc
    rw [hc]
    rw [one_eq_succ_zero]
    rfl

end MyNat

namespace Garden

def World.inequality : WorldData where
  id := "inequality"
  name := "부등식"
  requires := List.cons "cancel.7" List.nil
  stages := List.cons Stage.«inequality.1» <| List.cons Stage.«inequality.2» <|
    List.cons Stage.«inequality.3» <| List.cons Stage.«inequality.shape» <|
    List.cons Stage.«inequality.4» <| List.cons Stage.«inequality.left» <|
    List.cons Stage.«inequality.5» <| List.cons Stage.«inequality.step_down» <|
    List.cons Stage.«inequality.6» <| List.cons Stage.«inequality.add_right» <|
    List.cons Stage.«inequality.both_down» <|
    List.cons Stage.«inequality.7» <| List.cons Stage.«inequality.8» <|
    List.cons Stage.«inequality.9» <|
    List.cons Stage.«inequality.c1» <| List.cons Stage.«inequality.c2» <|
    List.cons Stage.«inequality.c3» <| List.cons Stage.«inequality.c4» <|
    List.cons Stage.«inequality.c5» List.nil

end Garden
