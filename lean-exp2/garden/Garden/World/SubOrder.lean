module

prelude
public import Garden.World.Subtraction
public import Garden.World.Order
import Garden.StageCmd
import Garden.Tactic

/-!
# 뺄셈과 순서 (본줄기 10스테이지, 도전 2)

뺄셈 보스와 순서 9번(`le_total`)이 함께 연다. 뺄셈 8번(`2 - 3 + 3 = 3`)이 남긴 물음에 답한다:
뺀 것을 더하면 언제 돌아오는가. 넉넉하면(`b ≤ a`) 돌아오고(1번), 모자라면(`a ≤ b`) 차가 0 이다(2번).
보스는 그 둘을 `le_total` 로 묶어 `a - b + b` 가 두 수 가운데 큰 쪽임을 보인다.

새 조작도 새 규칙 카드도 없다. 1~5번은 `obtain` 과 뺄셈 카드로 풀고, 6번부터 순서 월드의 `have` 와
"또는" 가정 가르기를 쓴다. 6번의 `have` 는 수 칸에 `a - k` 를 넣으므로 이 월드의 값 칩에는 `-` 가 있다.

여는 조건이 뺄셈 보스와 순서 9번이라 정수론, 우듬지, 짝과 홀, 순서 10번부터의 카드와 거듭제곱 3번부터의 카드는 쓰지 않는다.
-/

public section

namespace MyNat

Stage "suborder.1" "넉넉하면 돌아온다" theorem par: 5
  teaches: "≤ 가정에서 수를 꺼내면 뺄셈이 덧셈을 되돌리는 모양이 된다"
  hints: "뺄셈 월드에서 2 - 3 + 3은 3이었습니다. 뺀 것을 더해서 제자리로 돌아오려면 뺄 것이 넉넉해야 합니다. 가정 b ≤ a가 바로 그 뜻입니다. 수를 꺼내 보세요."
         "obtain으로 c를 꺼내고(hc : b + c = a), hc를 거꾸로 써서 a를 b + c로 바꿉니다. add_sub_cancel_left로 b + c - b를 c로 줄이고, add_comm으로 순서를 맞추면 양변이 같아집니다."
         "obtain h, rw [← hc], rw [add_sub_cancel_left], rw [add_comm], rfl"
  theorem sub_add_cancel (a b : MyNat) (h : b ≤ a) : a - b + b = a := by
    obtain h
    rw [← hc]
    rw [add_sub_cancel_left]
    rw [add_comm]
    rfl

Stage "suborder.2" "모자라면 0" theorem par: 6
  teaches: "합을 빼는 것을 차례로 빼는 것으로 가르면 바닥이 보인다"
  hints: "작은 수에서 큰 수를 빼면 바닥인 0에서 멈춥니다. 가정에서 수를 꺼내 보면 b가 a + c로 보일 것입니다."
         "obtain을 쓴 다음 ← hc로 목표를 a - (a + c) = 0으로 만듭니다. sub_sub를 거꾸로 쓰면 a - a - c가 되고, sub_self로 0 - c로, zero_sub로 0으로 줄이면 됩니다."
         "obtain h, rw [← hc], rw [← sub_sub], rw [sub_self], rw [zero_sub], rfl"
  theorem sub_eq_zero_of_le (a b : MyNat) (h : a ≤ b) : a - b = 0 := by
    obtain h
    rw [← hc]
    rw [← sub_sub]
    rw [sub_self]
    rw [zero_sub]
    rfl

Stage "suborder.3" "연습: 뺀 것을 다시 빼면" practice par: 5
  teaches: "꺼낸 수로 적으면 지우기 카드 두 장이 차례로 일한다"
  hints: "a에서 b를 뺀 나머지를 a에서 다시 빼면 b가 돌아옵니다. 단, b ≤ a일 때만 그렇습니다. 첫 판과 같은 방법으로 시작해 보세요."
         "obtain을 쓴 다음 ← hc로 a를 b + c로 바꾸면 b + c - (b + c - b) = b가 됩니다. add_sub_cancel_left로 괄호 안을 c로 줄이고, add_sub_cancel로 b + c - c를 b로 줄이면 됩니다."
         "obtain h, rw [← hc], rw [add_sub_cancel_left], rw [add_sub_cancel], rfl"
  theorem sub_sub_self (a b : MyNat) (h : b ≤ a) : a - (a - b) = b := by
    obtain h
    rw [← hc]
    rw [add_sub_cancel_left]
    rw [add_sub_cancel]
    rfl

Stage "suborder.4" "연습: 괄호를 옮기려면" practice par: 7
  teaches: "덧셈과 뺄셈 사이의 괄호는 뺄 것이 넉넉할 때만 옮길 수 있다"
  hints: "a + b - c와 a + (b - c)는 c ≤ b일 때 같습니다. 가정에서 수를 꺼내서 b를 c + d로 적어 보세요."
         "obtain을 쓴 다음 ← hd로 바꾸면, 오른쪽의 c + d - c는 add_sub_cancel_left로 d가 됩니다. 왼쪽 a + (c + d) - c는 ← add_assoc와 add_right_comm으로 a + d + c - c로 고친 다음 add_sub_cancel로 지우면 됩니다."
         "obtain h, rw [← hd], rw [add_sub_cancel_left], rw [← add_assoc], rw [add_right_comm], rw [add_sub_cancel], rfl"
  no_card
  theorem add_sub_assoc (a b c : MyNat) (h : c ≤ b) : a + b - c = a + (b - c) := by
    obtain h
    rw [← hd]
    rw [add_sub_cancel_left]
    rw [← add_assoc]
    rw [add_right_comm]
    rw [add_sub_cancel]
    rfl

Stage "suborder.5" "하나 빼도 넘지 않는다" theorem par: 5
  teaches: "하나 빼기는 0일 때와 다음 수일 때의 규칙이 다르다. 경우를 나눈다"
  hints: "하나를 뺀 수가 원래 수보다 클 수는 없습니다. 하나 빼기의 규칙 카드는 0일 때(zero_sub_one)와 다음 수일 때(succ_sub_one), 이렇게 두 장입니다."
         "cases a로 나눕니다. 0일 때는 zero_sub_one으로 0 ≤ 0을 만들고 le_refl을 씁니다. 다음 수일 때는 succ_sub_one으로 d ≤ succ d를 만들면, 순서 월드 첫 판의 le_succ_self입니다."
         "cases a, rw [zero_sub_one], apply le_refl, rw [succ_sub_one], apply le_succ_self"
  theorem sub_one_le (a : MyNat) : a - 1 ≤ a := by
    cases a
    rw [zero_sub_one]
    apply le_refl
    rw [succ_sub_one]
    apply le_succ_self

Stage "suborder.6" "빼면 커지지 않는다" theorem par: 7
  teaches: "have의 수 칸에 식을 넣기. 꺼낸 사실을 귀납 가정과 잇는다"
  hints: "무엇을 빼든 원래 수보다 커지지는 않습니다. b에 귀납법을 써 보세요. 하나 더 빼는 것은 방금 받은 카드가 맡아 줍니다."
         "0일 때는 sub_zero와 le_refl을 씁니다. 다음 수일 때는 sub_succ로 a - k - 1 ≤ a를 만듭니다. have에 sub_one_le를 올리고 수 칸에 a - k를 넣으면 a - k - 1 ≤ a - k가 나옵니다(값 칩에 - 가 있습니다). 그것과 ih를 le_trans에 넣으면 목표가 됩니다."
         "induction b, rw [sub_zero], apply le_refl, rw [sub_succ], have h := sub_one_le (a - k), have h2 := le_trans h ih, exact h2"
  theorem sub_le (a b : MyNat) : a - b ≤ a := by
    induction b
    rw [sub_zero]
    apply le_refl
    rw [sub_succ]
    have h := sub_one_le (a - k)
    have h2 := le_trans h ih
    exact h2

Stage "suborder.7" "뺐다가 더하면 모자라지는 않는다" theorem par: 9
  teaches: "le_total로 경우를 나누면 1번과 2번 카드가 한 갈래씩 맡는다"
  hints: "뺐다가 더한 수는 원래 수와 같거나 더 큽니다. a와 b 중에 어느 쪽이 큰지에 따라 이유가 다릅니다. le_total을 꺼내서 갈라 보세요."
         "have h := le_total a b를 쓰고 cases h로 가릅니다. a ≤ b이면 sub_eq_zero_of_le에 h를 넣어서 a - b = 0을 얻고, 바꿔 쓴 다음 zero_add로 정리하면 목표가 h입니다. b ≤ a이면 sub_add_cancel에 h를 넣어서 a - b + b = a를 얻고, 바꿔 쓰면 le_refl로 끝납니다."
         "have h := le_total a b, cases h, have h2 := sub_eq_zero_of_le h, rw [h2], rw [zero_add], exact h, have h2 := sub_add_cancel h, rw [h2], apply le_refl"
  theorem le_sub_add (a b : MyNat) : a ≤ a - b + b := by
    have h := le_total a b
    cases h
    have h2 := sub_eq_zero_of_le h
    rw [h2]
    rw [zero_add]
    exact h
    have h2 := sub_add_cancel h
    rw [h2]
    apply le_refl

Stage "suborder.8" "차가 0이면" theorem par: 4
  teaches: "카드를 꺼내 놓고 가정으로 다듬으면 목표가 된다"
  hints: "2번 판을 거꾸로 한 것입니다. a - b가 0이면 a ≤ b입니다. 방금 받은 카드 a ≤ a - b + b에서 a - b를 0으로 바꾸면 어떻게 되는지 보세요."
         "have에 le_sub_add를 올리고 a와 b를 넣어서 꺼냅니다. h로 그 안의 a - b를 0으로 바꾸고 zero_add로 정리하면 a ≤ b가 됩니다."
         "have h2 := le_sub_add a b, rw [h] at h2, rw [zero_add] at h2, exact h2"
  theorem le_of_sub_eq_zero (a b : MyNat) (h : a - b = 0) : a ≤ b := by
    have h2 := le_sub_add a b
    rw [h] at h2
    rw [zero_add] at h2
    exact h2

Stage "suborder.9" "연습: 양쪽 차가 모두 0이면" practice par: 4
  teaches: "두 가정을 부등식으로 바꾸면 부등식 보스의 카드가 받는다"
  hints: "a에서 b를 빼도 0이고 b에서 a를 빼도 0이면, 둘은 같은 수입니다. 두 가정을 방금 받은 카드에 넣어 보세요."
         "le_of_sub_eq_zero에 h1과 h2를 차례로 넣으면 a ≤ b와 b ≤ a가 됩니다. 부등식 보스의 le_antisymm에 둘을 넣으면 a = b입니다."
         "apply le_of_sub_eq_zero at h1, apply le_of_sub_eq_zero at h2, have h3 := le_antisymm h1 h2, exact h3"
  no_card
  theorem eq_of_sub_eq_zero (a b : MyNat) (h1 : a - b = 0) (h2 : b - a = 0) : a = b := by
    apply le_of_sub_eq_zero at h1
    apply le_of_sub_eq_zero at h2
    have h3 := le_antisymm h1 h2
    exact h3

Stage "suborder.10" "보스: 뺐다가 더하면 큰 쪽" boss par: 14
  teaches: "새로운 것 없음, 갈래마다 카드 두 장을 꺼내 양변을 고친다"
  hints: "a - b + b와 b - a + a는 둘 다 a와 b 중에 큰 수입니다. 어느 쪽이 큰지 모르므로 le_total로 갈라 보세요. 갈래마다 한쪽 차는 0이고, 다른 쪽은 제자리로 돌아옵니다."
         "have h := le_total a b를 쓰고 cases h로 가릅니다. a ≤ b이면 sub_eq_zero_of_le로 a - b = 0을, sub_add_cancel로 b - a + a = b를 얻습니다. 두 식으로 바꿔 쓰고 zero_add로 정리하면 양변이 b가 됩니다. b ≤ a인 갈래도 똑같이 여섯 수이고, 양변이 a가 됩니다."
         "have h := le_total a b, cases h, have h2 := sub_eq_zero_of_le h, have h3 := sub_add_cancel h, rw [h2], rw [h3], rw [zero_add], rfl, 그리고 둘째 갈래에서 같은 여섯 수"
  no_card
  tidy_locked
  theorem sub_add_eq_max (a b : MyNat) : a - b + b = b - a + a := by
    have h := le_total a b
    cases h
    have h2 := sub_eq_zero_of_le h
    have h3 := sub_add_cancel h
    rw [h2]
    rw [h3]
    rw [zero_add]
    rfl
    have h2 := sub_eq_zero_of_le h
    have h3 := sub_add_cancel h
    rw [h2]
    rw [h3]
    rw [zero_add]
    rfl

Stage "suborder.c1" "도전: 세 번 빼면 한 번 뺀 것" challenge par: 3 difficulty: 2
  teaches: "카드의 수 자리에 식이 통째로 들어간다"
  hints: "귀납법도, 경우 나누기도 안 씁니다. 3번 카드 a - (a - b) = b는 b ≤ a일 때 성립합니다. 그 b 자리에 a - b가 들어간다면, 필요한 가정이 무엇인지 보세요."
         "have에 sub_le를 올리고 a와 b를 넣어서 a - b ≤ a를 꺼냅니다. 그것을 sub_sub_self에 넣으면 목표가 그대로 나옵니다."
         "have h := sub_le a b, have h2 := sub_sub_self h, exact h2"
  no_card
  tidy_locked
  theorem sub_sub_sub_self (a b : MyNat) : a - (a - (a - b)) = a - b := by
    have h := sub_le a b
    have h2 := sub_sub_self h
    exact h2

Stage "suborder.c2" "도전: 같은 것을 빼도 순서는 그대로" challenge par: 13 difficulty: 3
  teaches: "뺄 것이 모자라는 경우와 넉넉한 경우를 나눠, 넉넉한 쪽은 수를 꺼내 계산한다"
  hints: "a ≤ b이면 양변에서 c를 빼도 순서는 그대로입니다. a와 c 중에 어느 쪽이 큰지로 나눠 보세요. a ≤ c이면 왼쪽이 0입니다."
         "have h2 := le_total a c를 쓰고 cases h2로 가릅니다. a ≤ c이면 sub_eq_zero_of_le로 왼쪽을 0으로 바꾸고 zero_le를 씁니다. c ≤ a이면 obtain h2, obtain h로 d와 e를 꺼내서 ← he, ← hd로 b와 a를 펼칩니다. add_sub_cancel_left, add_assoc, add_sub_cancel_left로 d ≤ d + e를 만들면 le_add_right로 끝납니다."
         "have h2 := le_total a c, cases h2, have h3 := sub_eq_zero_of_le h2, rw [h3], apply zero_le, obtain h2, obtain h, rw [← he], rw [← hd], rw [add_sub_cancel_left], rw [add_assoc], rw [add_sub_cancel_left], apply le_add_right"
  no_card
  theorem sub_le_sub_right (a b c : MyNat) (h : a ≤ b) : a - c ≤ b - c := by
    have h2 := le_total a c
    cases h2
    have h3 := sub_eq_zero_of_le h2
    rw [h3]
    apply zero_le
    obtain h2
    obtain h
    rw [← he]
    rw [← hd]
    rw [add_sub_cancel_left]
    rw [add_assoc]
    rw [add_sub_cancel_left]
    apply le_add_right

end MyNat

namespace Garden

def World.suborder : WorldData where
  id := "suborder"
  name := "뺄셈과 순서"
  requires := List.cons "sub.12" <| List.cons "order.9" List.nil
  stages := List.cons Stage.«suborder.1» <| List.cons Stage.«suborder.2» <| List.cons Stage.«suborder.3» <|
    List.cons Stage.«suborder.4» <| List.cons Stage.«suborder.5» <| List.cons Stage.«suborder.6» <|
    List.cons Stage.«suborder.7» <| List.cons Stage.«suborder.8» <| List.cons Stage.«suborder.9» <|
    List.cons Stage.«suborder.10» <|
    List.cons Stage.«suborder.c1» <| List.cons Stage.«suborder.c2» List.nil
  useOps := List.cons "+" <| List.cons "*" <| List.cons "succ" <| List.cons "-" List.nil

end Garden
