module

prelude
public import Garden.Game
import Garden.StageCmd

/-!
# 입문 월드 (5스테이지)

Lean을 전혀 몰라도 되는 첫 월드. 목표와 가정을 읽는 법, `rfl`로 끝내는 법,
`rw`로 가정을 써서 목표를 바꾸는 법을 한 판에 하나씩 익힌다. 덧셈이나 숫자의
규칙은 아직 나오지 않는다. 식에 `+`가 있어도 그 뜻은 몰라도 된다.
-/

public section

namespace MyNat

Stage "intro.1" "같은 것은 같다" theorem par: 1
  teaches: "rfl: 등호 양변이 똑같으면 증명 끝"
  tactics: ["rfl"]
  hints: "맨 위의 식이 증명할 목표입니다. 그 아래는 주어진 변수와 가정입니다. 좌변과 우변을 비교하세요."
         "양변이 일치합니다. 그럴 때는 rfl 카드 한 장이면 끝납니다."
         "rfl"
  no_card
  theorem same_is_same (a b : MyNat) : a + b = a + b := by
    rfl

Stage "intro.2" "가정으로 바꿔 쓰기" theorem par: 2
  teaches: "rw: 가정 h로 목표를 바꿔 쓰기"
  tactics: ["rw"]
  hints: "가정 h에 따르면 a와 b는 같습니다. 그러면 목표에 있는 a를 b로 바꿔 써도 됩니다."
         "rw 카드에 가정 h를 끼워 보세요. 목표의 a가 b로 바뀔 것입니다. 바뀐 목표를 보고 다음 수를 골라 주세요."
         "rw [h], rfl"
  no_card
  theorem rewrite_once (a b c : MyNat) (h : a = b) : a + c = b + c := by
    rw [h]
    rfl

Stage "intro.3" "두 번 바꿔 쓰기" theorem par: 3
  teaches: "가정 두 개를 차례로 쓰기"
  hints: "이번에는 가정이 두 개입니다. 한 번에 하나씩 바꿔 쓰면서 목표가 어떻게 변하는지 지켜봅니다."
         "h1로 a를 b로 바꾸면 b = c가 남습니다. 그다음은 h2 차례입니다."
         "rw [h1], rw [h2], rfl"
  no_card
  theorem rewrite_twice (a b c : MyNat) (h1 : a = b) (h2 : b = c) : a = c := by
    rw [h1]
    rw [h2]
    rfl

Stage "intro.4" "거꾸로 바꿔 쓰기" theorem par: 3
  teaches: "방향 토글(←): 오른쪽을 왼쪽으로 바꾸기"
  hints: "h1은 a를 b로 바꿔 주는데, 어라, 목표에는 a가 없고 b만 있습니다."
         "rw 카드의 방향 토글(←)을 켜면 h1을 거꾸로 써서 b를 a로 바꿀 수 있습니다. 그러고 나면 h2를 쓸 수 있을 것입니다."
         "rw [← h1], rw [h2], rfl"
  no_card
  theorem rewrite_back (a b c : MyNat) (h1 : a = b) (h2 : a = c) : b = c := by
    rw [← h1]
    rw [h2]
    rfl

Stage "intro.5" "보스: 세 갈래 길" boss par: 4
  teaches: "새로운 것 없음, 가정 세 개를 엮기"
  hints: "왼쪽 a + c 를 오른쪽 b + d 와 일치하게 만들면 rfl로 끝낼 수 있습니다. a를 b로, c를 d로 바꿔 줄 가정이 어디 있는지 찾아보세요."
         "먼저 h1로 a를 b로 바꿉니다. c는 h2를 거꾸로 써서 e로 바꾸고, 그다음에 h3으로 e를 d로 바꾸면 됩니다."
         "rw [h1], rw [← h2], rw [h3], rfl"
  unlocks: ["seed"]
  no_card
  -- 목표의 양쪽에 같은 글자가 없게 한다. 예전의 `a + c = c + a` 는 교환법칙을 증명하는 것처럼 보였다.
  theorem three_paths (a b c d e : MyNat) (h1 : a = b) (h2 : e = c) (h3 : e = d) :
      a + c = b + d := by
    rw [h1]
    rw [← h2]
    rw [h3]
    rfl

end MyNat

namespace Garden

def World.intro : WorldData where
  id := "intro"
  name := "입문"
  requires := List.nil
  stages := List.cons Stage.«intro.1» <| List.cons Stage.«intro.2» <| List.cons Stage.«intro.3» <|
    List.cons Stage.«intro.4» <| List.cons Stage.«intro.5» List.nil

end Garden
