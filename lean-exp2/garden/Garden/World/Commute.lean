module

prelude
public import Garden.World.Group
import Garden.StageCmd
import Garden.Tactic

/-!
# 자리바꿈 (대수 나무의 가지 월드. 본줄기 14스테이지, 도전 2)

군 보스가 연다. 군에서는 곱하는 순서를 바꿀 수 없지만, 어떤 둘은 바꿔도 된다(`a * b = b * a`).
이 월드는 "이 둘은 바꿔도 된다"는 가정을 들고 다니며 무엇까지 바꿀 수 있는지 본다.

새 규칙 카드도 새 조작도 없다. 군 월드의 카드만 쓴다. 닮은 꼴 월드의 카드는 쓰지 않는다
(두 월드는 군 보스에서 따로 갈라진다).

* 1~3번: 누구와도 바꾸는 1, 제 역원, 바꿔도 되는 둘의 곱의 역원.
* 4~6번: 바꿔도 되는 사이는 역원과 곱으로 넓어진다.
* 7~10번: 켤레(`a * b * a⁻¹`)와 교환자(`a * b * a⁻¹ * b⁻¹`)가 "바꿔도 되는가"를 잰다.
* 11~13번: 켤레 다루기, 모두와 바꾸는 수.
* 보스: 역원을 순서대로 나눠 줘도 되면 교환자가 모두 1 이다.
-/

public section

namespace Grp

Stage "commute.1" "1은 누구와도" theorem par: 3
  teaches: "자리바꿈: 군에서도 순서를 바꿔도 되는 둘이 있다"
  hints: "군에서는 a * b와 b * a가 다를 수 있습니다. 그래도 순서를 바꿔도 되는 사이가 있습니다. 이 가지에서는 그런 사이를 찾아다닐 것입니다. 첫 번째는 1입니다. 1은 어느 쪽에 곱해도 사라집니다."
         "왼쪽의 a * 1은 mul_one으로, 오른쪽의 1 * a는 one_mul로 a로 줄이면 됩니다."
         "rw [mul_one], rw [one_mul], rfl"
  no_card
  theorem one_comm (a : G) : a * 1 = 1 * a := by
    rw [mul_one]
    rw [one_mul]
    rfl

Stage "commute.2" "제 역원과도" theorem par: 3
  teaches: "수는 제 역원과 순서를 바꿔도 된다"
  hints: "a와 a⁻¹는 어느 순서로 곱해도 1입니다. 즉 둘은 바꿔도 되는 사이입니다."
         "왼쪽은 mul_inv로, 오른쪽은 inv_mul로 1로 바꾸면 됩니다."
         "rw [mul_inv], rw [inv_mul], rfl"
  no_card
  theorem self_inv_comm (a : G) : a * a⁻¹ = a⁻¹ * a := by
    rw [mul_inv]
    rw [inv_mul]
    rfl

Stage "commute.3" "양말 먼저 벗어도" theorem par: 3
  teaches: "바꿔도 되는 둘이면 곱의 역원을 순서대로 나눠 줘도 된다"
  hints: "곱의 역원은 순서가 뒤집힙니다(양말과 신발). 그런데 a와 b가 바꿔도 되는 사이라면 안 뒤집힌 것처럼 적을 수 있습니다. 뒤집기 전에 안쪽의 순서를 먼저 바꿔 두세요."
         "가정 h로 (a * b)⁻¹를 (b * a)⁻¹로 바꾼 다음 mul_inv_rev를 쓰면 a⁻¹ * b⁻¹가 나옵니다."
         "rw [h], rw [mul_inv_rev], rfl"
  theorem mul_inv_of_comm (a b : G) (h : a * b = b * a) : (a * b)⁻¹ = a⁻¹ * b⁻¹ := by
    rw [h]
    rw [mul_inv_rev]
    rfl

Stage "commute.4" "역원끼리도 바꾼다" theorem par: 4
  teaches: "양말과 신발을 거꾸로 써서 두 역원을 하나로 묶는다"
  hints: "a와 b가 바꿔도 되는 사이면 a⁻¹와 b⁻¹도 그렇습니다. 역원 둘의 곱은 mul_inv_rev를 거꾸로 쓰면 곱 하나의 역원으로 묶입니다."
         "mul_inv_rev를 거꾸로 써서 왼쪽 a⁻¹ * b⁻¹를 (b * a)⁻¹로 묶고, 한 번 더 써서 오른쪽을 (a * b)⁻¹로 묶어 주세요. 이제 가정 h가 들어갈 자리가 보일 것입니다."
         "rw [← mul_inv_rev b a], rw [← mul_inv_rev], rw [h], rfl"
  theorem inv_comm_inv (a b : G) (h : a * b = b * a) : a⁻¹ * b⁻¹ = b⁻¹ * a⁻¹ := by
    rw [← mul_inv_rev b a]
    rw [← mul_inv_rev]
    rw [h]
    rfl

Stage "commute.5" "한쪽만 뒤집어도" theorem par: 6
  teaches: "가정을 다듬어 b를 a * b * a⁻¹로 바꿔 적는다"
  hints: "a와 b가 바꿔도 되는 사이면 a⁻¹와 b도 그렇습니다. 가정에는 a⁻¹가 없으므로 직접 만들어야 합니다. 군 1번의 카드 mul_inv_cancel_right가 b * a * a⁻¹ = b를 주는데, 그 안의 b * a는 가정으로 뒤집을 수 있습니다."
         "have에 mul_inv_cancel_right를 올리고 b와 a를 넣어서 h2: b * a * a⁻¹ = b를 꺼내 주세요. h를 거꾸로 써서 h2를 a * b * a⁻¹ = b로 바꿉니다. 이 h2를 거꾸로 써서 목표 왼쪽의 b만 바꾸면 a⁻¹ * (a * b * a⁻¹)가 되고, 괄호를 옮기면 inv_mul_cancel_left로 앞을 지울 수 있습니다."
         "have h2 := mul_inv_cancel_right b a, rw [← h] at h2, nth_rw 1 [← h2], rw [mul_assoc], rw [inv_mul_cancel_left], rfl"
  theorem inv_comm_of_comm (a b : G) (h : a * b = b * a) : a⁻¹ * b = b * a⁻¹ := by
    have h2 := mul_inv_cancel_right b a
    rw [← h] at h2
    nth_rw 1 [← h2]
    rw [mul_assoc]
    rw [inv_mul_cancel_left]
    rfl

Stage "commute.6" "곱과도 바꾼다" theorem par: 6
  teaches: "둘과 따로 바꿀 수 있으면 그 곱과도 바꿀 수 있다. 하나씩 건너뛴다"
  hints: "a가 b와도 c와도 바꿔도 되는 사이라면 b * c와도 그렇습니다. a가 b를 먼저 건너뛰고, 그다음 c를 건너뛰면 됩니다. 건너뛰려면 a와 b가 한 괄호 안에 있어야 합니다."
         "mul_assoc를 거꾸로 써서 a * (b * c)를 a * b * c로 만들고 hb로 b * a * c로 바꿔 주세요. 괄호를 b * (a * c)로 옮기고 hc로 a * c를 c * a로 바꾼 다음, 괄호를 다시 앞으로 옮기면 오른쪽과 같아집니다."
         "rw [← mul_assoc], rw [hb], rw [mul_assoc b a c], rw [hc], rw [← mul_assoc], rfl"
  theorem comm_mul (a b c : G) (hb : a * b = b * a) (hc : a * c = c * a) : a * (b * c) = b * c * a := by
    rw [← mul_assoc]
    rw [hb]
    rw [mul_assoc b a c]
    rw [hc]
    rw [← mul_assoc]
    rfl

Stage "commute.7" "켤레가 제자리" theorem par: 3
  teaches: "켤레 a * b * a⁻¹: 바꿔도 되는 사이면 감싸도 그대로다"
  hints: "b를 a와 a⁻¹로 감싼 a * b * a⁻¹를 b의 켤레라고 부릅니다. a와 b가 바꿔도 되는 사이라면 a가 b를 건너가서 a⁻¹와 만나 사라지므로, 켤레는 b 그대로입니다."
         "가정 h로 a * b를 b * a로 바꾸면 b * a * a⁻¹가 됩니다. 군 1번의 카드 mul_inv_cancel_right로 b로 줄이면 됩니다."
         "rw [h], rw [mul_inv_cancel_right], rfl"
  theorem conj_eq_of_comm (a b : G) (h : a * b = b * a) : a * b * a⁻¹ = b := by
    rw [h]
    rw [mul_inv_cancel_right]
    rfl

Stage "commute.8" "제자리면 바꿔도 된다" theorem par: 5
  teaches: "앞 판의 역. 목표의 한 자리에만 가정을 거꾸로 쓴다"
  hints: "앞 판을 거꾸로 가 봅니다. 켤레가 b 그대로라면 a와 b는 바꿔도 되는 사이입니다. 목표 오른쪽 b * a의 b를 가정으로 a * b * a⁻¹라고 적으면 끝의 a⁻¹와 a가 만납니다."
         "가정 h를 거꾸로 써서 목표의 두 번째 b만 바꾸면 오른쪽이 a * b * a⁻¹ * a가 됩니다. 괄호를 옮겨서 a⁻¹ * a를 만들고 inv_mul과 mul_one으로 지워 주세요."
         "nth_rw 2 [← h], rw [mul_assoc (a * b) a⁻¹ a], rw [inv_mul], rw [mul_one], rfl"
  theorem comm_of_conj_eq (a b : G) (h : a * b * a⁻¹ = b) : a * b = b * a := by
    nth_rw 2 [← h]
    rw [mul_assoc (a * b) a⁻¹ a]
    rw [inv_mul]
    rw [mul_one]
    rfl

Stage "commute.9" "교환자가 1이면" theorem par: 4
  teaches: "교환자 a * b * a⁻¹ * b⁻¹: 1이면 바꿔도 되는 사이다"
  hints: "a * b * a⁻¹ * b⁻¹를 a와 b의 교환자라고 부릅니다. 둘을 바꿀 수 있는지를 재는 수입니다. 이것이 1이라는 가정은 \"곱해서 1\"의 모양이므로 inv_unique를 쓸 수 있습니다."
         "가정에 inv_unique를 대면 (a * b * a⁻¹)⁻¹ = b⁻¹가 되고, inv_inj로 양변의 역원을 벗기면 a * b * a⁻¹ = b가 나옵니다. 앞 판의 카드가 받는 모양입니다."
         "apply inv_unique at h, apply inv_inj at h, apply comm_of_conj_eq at h, exact h"
  theorem comm_of_commutator (a b : G) (h : a * b * a⁻¹ * b⁻¹ = 1) : a * b = b * a := by
    apply inv_unique at h
    apply inv_inj at h
    apply comm_of_conj_eq at h
    exact h

Stage "commute.10" "연습: 바꿔도 되면 교환자는 1" practice par: 4
  teaches: "앞 판의 역. 뒤에서부터 차례로 사라진다"
  hints: "거꾸로도 됩니다. a와 b가 바꿔도 되는 사이면 교환자는 1입니다."
         "가정 h로 맨 앞의 a * b를 b * a로 바꾸면 b * a * a⁻¹ * b⁻¹가 됩니다. a * a⁻¹는 mul_inv_cancel_right로 지우고, 남은 b * b⁻¹는 mul_inv로 1로 바꾸면 됩니다."
         "rw [h], rw [mul_inv_cancel_right], rw [mul_inv], rfl"
  no_card
  theorem commutator_of_comm (a b : G) (h : a * b = b * a) : a * b * a⁻¹ * b⁻¹ = 1 := by
    rw [h]
    rw [mul_inv_cancel_right]
    rw [mul_inv]
    rfl

Stage "commute.11" "켤레의 역원" theorem par: 5
  teaches: "켤레의 역원은 역원의 켤레다"
  hints: "켤레 a * b * a⁻¹의 역원을 구합니다. 양말과 신발을 두 번 벗기면 됩니다."
         "mul_inv_rev를 두 번 쓰면 a⁻¹⁻¹ * (b⁻¹ * a⁻¹)가 됩니다. inv_inv로 a⁻¹⁻¹를 a로 줄이고, 괄호를 앞으로 옮기면 오른쪽과 같아집니다."
         "rw [mul_inv_rev], rw [mul_inv_rev], rw [inv_inv], rw [← mul_assoc], rfl"
  theorem conj_inv (a b : G) : (a * b * a⁻¹)⁻¹ = a * b⁻¹ * a⁻¹ := by
    rw [mul_inv_rev]
    rw [mul_inv_rev]
    rw [inv_inv]
    rw [← mul_assoc]
    rfl

Stage "commute.12" "연습: 켤레 되돌리기" practice par: 7
  teaches: "a로 감싼 것은 a⁻¹로 감싸면 풀린다"
  hints: "b를 a로 감쌌더니 c가 됐습니다. 그러면 c를 반대로, a⁻¹와 a로 감싸면 b가 돌아옵니다. 목표의 c를 가정으로 풀어 적어 보세요."
         "가정 h를 거꾸로 써서 c를 a * b * a⁻¹로 바꿔 주세요. 안쪽 괄호를 a * (b * a⁻¹)로 옮기면 inv_mul_cancel_left로 앞의 a⁻¹ * a를 지울 수 있습니다. 남은 b * a⁻¹ * a는 괄호를 옮겨서 inv_mul과 mul_one으로 지우면 됩니다."
         "rw [← h], rw [mul_assoc a b a⁻¹], rw [inv_mul_cancel_left], rw [mul_assoc], rw [inv_mul], rw [mul_one], rfl"
  no_card
  theorem conj_undo (a b c : G) (h : a * b * a⁻¹ = c) : b = a⁻¹ * c * a := by
    rw [← h]
    rw [mul_assoc a b a⁻¹]
    rw [inv_mul_cancel_left]
    rw [mul_assoc]
    rw [inv_mul]
    rw [mul_one]
    rfl

Stage "commute.13" "모두와 바꾸는 수" theorem par: 6
  teaches: "\"모든 수와 바꿔도 된다\"는 가정을 rw에 쓴다. 그런 수끼리 곱해도 그렇다"
  hints: "1처럼 모든 수와 순서를 바꿔도 되는 수가 있습니다. 가정 ha는 a가 그런 수라는 뜻이고, hb는 b가 그렇다는 뜻입니다. 그러면 a * b도 그런 수입니다. c가 b를 건너고, 그다음 a를 건너면 됩니다."
         "괄호를 a * (b * c)로 옮기고 hb로 b * c를 c * b로 바꿔 주세요(hb를 rw에 끼우면 됩니다). 괄호를 a * c * b로 되돌리고 ha로 a * c를 c * a로 바꾼 다음, 괄호를 뒤로 옮기면 오른쪽과 같아집니다."
         "rw [mul_assoc], rw [hb], rw [← mul_assoc a c b], rw [ha c], rw [mul_assoc], rfl"
  no_card
  theorem center_mul (a b c : G) (ha : ∀ x : G, a * x = x * a) (hb : ∀ x : G, b * x = x * b) :
      a * b * c = c * (a * b) := by
    rw [mul_assoc]
    rw [hb]
    rw [← mul_assoc a c b]
    rw [ha c]
    rw [mul_assoc]
    rfl

Stage "commute.14" "보스: 아무렇게나 벗어도 되면" boss par: 7
  teaches: "모든 곱의 역원을 순서대로 나눠 줘도 되면, 모든 교환자가 1이다"
  hints: "양말과 신발은 신은 순서의 반대로 벗어야 합니다. 그런데 이 군에서는 아무 순서로나 벗어도 된댑니다(가정 h). 그러면 이 군에서는 무엇이든 순서를 바꿔도 되고, 교환자는 모두 1입니다. h에 a와 b를 넣은 한 줄과, 언제나 참인 mul_inv_rev를 견줘 보세요."
         "have에 h를 올리고 a와 b를 넣으면 h2: (a * b)⁻¹ = a⁻¹ * b⁻¹가 생깁니다. 오른쪽의 a⁻¹ * b⁻¹는 mul_inv_rev를 거꾸로 쓰면 (b * a)⁻¹로 묶입니다. inv_inj로 양변의 역원을 벗기면 h2는 a * b = b * a가 됩니다. 그 뒤는 10번과 같습니다."
         "have h2 := h a b, rw [← mul_inv_rev] at h2, apply inv_inj at h2, rw [h2], rw [mul_inv_cancel_right], rw [mul_inv], rfl"
  no_card
  theorem commutator_of_inv_mul (a b : G) (h : ∀ x y : G, (x * y)⁻¹ = x⁻¹ * y⁻¹) :
      a * b * a⁻¹ * b⁻¹ = 1 := by
    have h2 := h a b
    rw [← mul_inv_rev] at h2
    apply inv_inj at h2
    rw [h2]
    rw [mul_inv_cancel_right]
    rw [mul_inv]
    rfl

Stage "commute.c1" "도전: 건너면 뒤집히는 사이" challenge par: 8 difficulty: 2
  teaches: "바꾸면 역원이 되는 사이. 가정을 다듬어 목표의 한 자리에 쓴다"
  hints: "이번 둘은 바꿔도 되는 사이가 아닙니다. a가 b를 건너면 a⁻¹로 뒤집힙니다(가정 h). 그러면 a⁻¹가 b를 건너면 a가 됩니다. 5번에서 쓴 요령을 떠올려 보세요. b를 다르게 적은 가정 한 줄을 만들어서 목표의 한 자리에 쓰는 것입니다."
         "have에 inv_mul_cancel_left를 올리고 a와 b를 넣으면 h2: a⁻¹ * (a * b) = b가 생깁니다. h로 안쪽을 바꾸면 h2는 a⁻¹ * (b * a⁻¹) = b입니다. h2를 거꾸로 써서 목표의 두 번째 b만 바꾸면 오른쪽이 a⁻¹ * (b * a⁻¹) * a가 되고, 괄호를 두 번 옮기면 끝의 a⁻¹ * a가 사라집니다."
         "have h2 := inv_mul_cancel_left a b, rw [h] at h2, nth_rw 2 [← h2], rw [mul_assoc], rw [mul_assoc], rw [inv_mul], rw [mul_one], rfl"
  no_card
  theorem inv_mul_of_flip (a b : G) (h : a * b = b * a⁻¹) : a⁻¹ * b = b * a := by
    have h2 := inv_mul_cancel_left a b
    rw [h] at h2
    nth_rw 2 [← h2]
    rw [mul_assoc]
    rw [mul_assoc]
    rw [inv_mul]
    rw [mul_one]
    rfl

Stage "commute.c2" "도전: 엇갈려 곱해도 같다면" challenge par: 6 difficulty: 2
  teaches: "\"모든 수에 대해\"라는 가정에 무엇을 넣을지 고른다"
  hints: "어떤 두 수를 골라도 x * y * x와 y * x * y가 같습니다. 매우 강한 가정입니다. 이런 군에는 수가 1 하나뿐입니다. 가정에 넣을 수 둘을 잘 고르면 식이 크게 줄어듭니다."
         "have에 h를 올리고 a와 1을 넣으면 h2: a * 1 * a = 1 * a * 1이 생깁니다. mul_one을 두 번, one_mul을 한 번 쓰면 h2는 a * a = a가 됩니다. 군 5번의 카드 one_unique가 받는 모양입니다."
         "have h2 := h a 1, rw [mul_one] at h2, rw [mul_one] at h2, rw [one_mul] at h2, apply one_unique at h2, exact h2"
  no_card
  theorem eq_one_of_braid (a : G) (h : ∀ x y : G, x * y * x = y * x * y) : a = 1 := by
    have h2 := h a 1
    rw [mul_one] at h2
    rw [mul_one] at h2
    rw [one_mul] at h2
    apply one_unique at h2
    exact h2

end Grp

namespace Garden

def World.commute : WorldData where
  id := "commute"
  name := "자리바꿈"
  requires := List.cons "group.15" List.nil
  tree := "algebra"
  ns := "Grp"
  carrier := "Grp.G"
  useNums := List.cons "1" List.nil
  useOps := List.cons "*" <| List.cons "⁻¹" List.nil
  stages := List.cons Stage.«commute.1» <| List.cons Stage.«commute.2» <| List.cons Stage.«commute.3» <|
    List.cons Stage.«commute.4» <| List.cons Stage.«commute.5» <| List.cons Stage.«commute.6» <|
    List.cons Stage.«commute.7» <| List.cons Stage.«commute.8» <| List.cons Stage.«commute.9» <|
    List.cons Stage.«commute.10» <| List.cons Stage.«commute.11» <| List.cons Stage.«commute.12» <|
    List.cons Stage.«commute.13» <| List.cons Stage.«commute.14» <|
    List.cons Stage.«commute.c1» <| List.cons Stage.«commute.c2» List.nil

end Garden
