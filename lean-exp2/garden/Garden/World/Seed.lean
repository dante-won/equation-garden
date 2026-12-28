module

prelude
public import Garden.World.Intro
import Garden.StageCmd

/-!
# 씨앗 월드 (5스테이지)

자연수는 0과 succ(다음 수) 두 가지로만 만든다. 이 월드에서 처음으로 규칙 카드를 받는다:
숫자의 뜻(`one_eq_succ_zero`, `two_eq_succ_one`)과 덧셈의 뜻(`add_zero`, `add_succ`).
규칙 카드는 증명하는 것이 아니라 게임이 정한 정의다. 그 규칙으로 첫 정리 `add_one`을
직접 증명해 카드로 얻고, 보스에서 바로 써서 `1 + 1 = 2`를 증명한다.
-/

public section

namespace MyNat

Stage "seed.1" "숫자 펼치기" theorem par: 3
  teaches: "규칙 카드: 숫자는 succ를 줄여 쓴 이름"
  cards: [one_eq_succ_zero, two_eq_succ_one]
  hints: "2는 succ 1을, 1은 succ 0을 줄여 쓴 이름입니다. 손에 든 규칙 카드 두 장에 바로 그렇게 적혀 있습니다."
         "two_eq_succ_one으로 2를 먼저 펼치고, 안쪽에 나온 1을 one_eq_succ_zero로 펼쳐 주세요."
         "rw [two_eq_succ_one], rw [one_eq_succ_zero], rfl"
  no_card
  theorem two_eq_succ_succ_zero : (2 : MyNat) = succ (succ 0) := by
    rw [two_eq_succ_one]
    rw [one_eq_succ_zero]
    rfl

Stage "seed.2" "0을 더하면" theorem par: 3
  teaches: "덧셈의 규칙 add_zero, 같은 카드를 두 번 쓰기"
  cards: [add_zero]
  hints: "add_zero는 덧셈의 규칙입니다. 무엇이든 0을 더하면 그대로라는, 아주 당연한 뜻입니다."
         "+ 0이 두 겹으로 붙어 있습니다. rw는 한 번에 한 겹만 벗겨 줍니다."
         "rw [add_zero] 를 두 번, rfl"
  no_card
  theorem add_zero_zero (a : MyNat) : a + 0 + 0 = a := by
    rw [add_zero]
    rw [add_zero]
    rfl

Stage "seed.3" "다음 수를 더하면" theorem par: 3
  teaches: "덧셈의 규칙 add_succ"
  cards: [add_succ]
  hints: "add_succ는 덧셈의 두 번째 규칙입니다. 다음 수(succ b)를 더할 때는 succ를 밖으로 꺼낼 수 있다는 뜻입니다."
         "add_succ로 succ를 밖으로 꺼내면 + 0이 남을 것입니다. 그것은 add_zero로 지워 주세요."
         "rw [add_succ], rw [add_zero], rfl"
  no_card
  theorem add_succ_zero (a : MyNat) : a + succ 0 = succ a := by
    rw [add_succ]
    rw [add_zero]
    rfl

Stage "seed.4" "1을 더하면" theorem par: 4
  teaches: "규칙 카드로 첫 정리 만들기"
  hints: "앞 판과 거의 똑같은 목표입니다. succ 0 자리에 1이 있다는 것만 다릅니다."
         "먼저 1을 succ 0으로 펼쳐 보세요. 앞 판과 똑같아집니다. 이 판을 깨면 add_one이 내 카드가 됩니다."
         "rw [one_eq_succ_zero], rw [add_succ], rw [add_zero], rfl"
  theorem add_one (a : MyNat) : a + 1 = succ a := by
    rw [one_eq_succ_zero]
    rw [add_succ]
    rw [add_zero]
    rfl

Stage "seed.5" "보스: 1 + 1 = 2" boss par: 3
  teaches: "방금 증명한 add_one 써 보기"
  hints: "방금 직접 증명한 카드 add_one이 손에 들어와 있습니다. 한번 써 보세요."
         "add_one으로 왼쪽을 succ 1로 바꾸고, two_eq_succ_one으로 오른쪽의 2를 펼쳐 주세요."
         "rw [add_one], rw [two_eq_succ_one], rfl"
  unlocks: ["add"]
  no_card
  theorem one_add_one_eq_two : (1 : MyNat) + 1 = 2 := by
    rw [add_one]
    rw [two_eq_succ_one]
    rfl

end MyNat

namespace Garden

def World.seed : WorldData where
  id := "seed"
  name := "씨앗"
  requires := List.cons "intro.5" List.nil
  stages := List.cons Stage.«seed.1» <| List.cons Stage.«seed.2» <| List.cons Stage.«seed.3» <|
    List.cons Stage.«seed.4» <| List.cons Stage.«seed.5» List.nil

end Garden
