module

prelude
public import Garden.World.Group
import Garden.StageCmd
import Garden.Tactic

/-!
# 닮은 꼴 (대수 나무의 둘째 월드. 본줄기 16스테이지, 도전 3)

군 보스가 연다. 새로 드는 것은 `f` 하나다. `f` 는 수를 수로 보내는데, 곱을 곱으로 보낸다
(`map_mul : f (a * b) = f a * f b`). 이 한 장에서 "1 은 1 로", "역원은 역원으로"가 나온다.

`f` 가 어떤 것인지는 정하지 않는다. `Grp.homModel` 은 속을 볼 수 없고, 판에서 쓸 수 있는 것은
규칙 카드 `map_mul` 뿐이다. 그래서 여기서 증명한 것은 곱을 곱으로 보내는 어떤 `f` 에나 참이다.
`f` 는 `G` 에서 `G` 로 간다. 수의 종류를 하나로 두어 화면과 값 칩이 군 월드와 같다.

새 조작은 없다. 자리바꿈 월드의 카드는 쓰지 않는다(두 월드는 군 보스에서 따로 갈라진다).

* 1~5번: `map_mul`, 1 은 1 로(`map_one`), 역원은 역원으로(`map_inv`).
* 6~9번: 1 로 가는 수. 곱, 역원, 켤레를 해도 1 로 간다.
* 10~11번: 같은 곳으로 가는 둘은 "1 로 가는 수"만큼 다르다.
* 12~15번: 바꿔도 되는 사이, 제자리인 수, `f` 의 값으로 나오는 수.
* 보스: 1 로 가는 것이 1 뿐이면, 같은 곳으로 간 둘은 같은 수다.
-/

public section

namespace Garden

/-- A map of the group into itself that sends products to products. -/
structure HomData where
  map : Grp.G → Grp.G
  map_mul : ∀ a b, map (a * b) = map a * map b

/-- There is one: the map that leaves everything where it is. -/
instance HomData.instNonempty : Nonempty HomData :=
  ⟨{ map := fun a => a, map_mul := fun _ _ => rfl }⟩

end Garden

namespace Grp

/-- The map the stages are about. It is opaque: nothing is known about it but that it sends
products to products, so what a stage proves holds for every such map. -/
noncomputable opaque homModel : Garden.HomData

/-- `f a`: where the map sends `a`. -/
noncomputable def f (a : G) : G := homModel.map a

/-! ## Rule card -/

theorem map_mul (a b : G) : f (a * b) = f a * f b := homModel.map_mul a b

Stage "hom.1" "곱을 곱으로" theorem par: 3
  teaches: "새 글자 f와 규칙 카드 map_mul: f는 곱을 곱으로 보낸다"
  cards: [map_mul]
  hints: "이 월드에는 새 글자 f가 나옵니다. f는 함수입니다. 수 a를 넣으면 수 f a가 나오는데, 이것을 \"f가 a를 f a로 보낸다\"고 말합니다. f에 대해 아는 것은 규칙 카드 map_mul 한 장뿐입니다. 두 수를 곱한 다음 f로 보낸 것과, 각각 f로 보낸 다음 곱한 것이 같다는 규칙입니다. 세 수의 곱에서도 마찬가지임을 보이세요."
         "a * b * c는 (a * b) * c입니다. map_mul을 한 번 쓰면 f (a * b) * f c가 되고, 한 번 더 쓰면 f (a * b)도 갈립니다."
         "rw [map_mul], rw [map_mul], rfl"
  no_card
  theorem map_mul_three (a b c : G) : f (a * b * c) = f a * f b * f c := by
    rw [map_mul]
    rw [map_mul]
    rfl

Stage "hom.2" "제곱해도 그대로면" theorem par: 2
  teaches: "제곱해도 그대로인 수는 1뿐이다. 다음 판의 열쇠"
  hints: "f 이야기는 잠깐 멈추고 연장을 하나 만들어 봅니다. 제곱했는데 그대로인 수를 찾습니다. 군 5번의 카드 one_unique가 a * e = a이면 e = 1이라고 했습니다. 여기서는 e가 a 자신입니다."
         "가정 h에 one_unique를 대면 h가 a = 1로 바뀝니다."
         "apply one_unique at h, exact h"
  theorem eq_one_of_mul_self (a : G) (h : a * a = a) : a = 1 := by
    apply one_unique at h
    exact h

Stage "hom.3" "1은 1로" theorem par: 4
  teaches: "f는 1을 1로 보낸다. \"1인가\"를 \"제곱해도 그대로인가\"로 바꿔 푼다"
  hints: "f가 1을 어디로 보내는지는 규칙에 안 적혀 있습니다. 그래도 알아낼 수 있습니다. 방금 만든 카드를 목표에 대면 \"f 1이 1인가\"가 \"f 1을 제곱해도 그대로인가\"로 바뀝니다."
         "apply에 eq_one_of_mul_self를 올리면 목표가 f 1 * f 1 = f 1이 됩니다. map_mul을 거꾸로 쓰면 왼쪽이 f (1 * 1)로 묶이고, 안쪽은 one_mul로 1로 줄이면 됩니다."
         "apply eq_one_of_mul_self, rw [← map_mul], rw [one_mul], rfl"
  theorem map_one : f 1 = 1 := by
    apply eq_one_of_mul_self
    rw [← map_mul]
    rw [one_mul]
    rfl

Stage "hom.4" "역원은 역원으로" theorem par: 5
  teaches: "f는 역원을 역원으로 보낸다. inv_unique로 \"곱해서 1인가\"로 바꾼다"
  hints: "a의 역원을 보낸 것과, a를 보낸 것의 역원은 같습니다. \"역원인가\"는 군 6번의 카드 inv_unique가 \"곱해서 1인가\"로 바꿔 줬습니다."
         "apply에 inv_unique를 올리면 목표가 f a * f a⁻¹ = 1이 됩니다. map_mul을 거꾸로 써서 f (a * a⁻¹)로 묶고, mul_inv로 안쪽을 1로 바꾼 다음, 앞 판의 map_one을 써 주세요."
         "apply inv_unique, rw [← map_mul], rw [mul_inv], rw [map_one], rfl"
  theorem map_inv (a : G) : (f a)⁻¹ = f a⁻¹ := by
    apply inv_unique
    rw [← map_mul]
    rw [mul_inv]
    rw [map_one]
    rfl

Stage "hom.5" "연습: 켤레의 닮은 꼴" practice par: 4
  teaches: "map_mul과 map_inv를 이어 쓴다"
  hints: "f는 곱도 역원도 그대로 옮겨 줍니다. 즉 켤레 a * b * a⁻¹도 모양 그대로 옮겨집니다."
         "map_mul을 두 번 쓰면 f a * f b * f a⁻¹가 됩니다. 오른쪽의 (f a)⁻¹는 map_inv로 f a⁻¹로 바꾸면 됩니다."
         "rw [map_mul], rw [map_mul], rw [map_inv], rfl"
  no_card
  theorem map_conj (a b : G) : f (a * b * a⁻¹) = f a * f b * (f a)⁻¹ := by
    rw [map_mul]
    rw [map_mul]
    rw [map_inv]
    rfl

Stage "hom.6" "1로 가는 둘의 곱" theorem par: 5
  teaches: "1로 가는 수: f가 1로 보내는 수끼리 곱해도 1로 간다"
  hints: "f가 1로 보내는 수들을 생각해 봅시다. 서로 다른 수여도 f로 보내면 모두 1이 되어 구별되지 않습니다. 이런 수끼리 곱한 것도 1로 간다는 것을 보이세요."
         "map_mul로 f (a * b)를 f a * f b로 가르고, 가정 ha와 hb로 둘 다 1로 바꿔 주세요. 1 * 1은 one_mul로 줄이면 됩니다."
         "rw [map_mul], rw [ha], rw [hb], rw [one_mul], rfl"
  theorem ker_mul (a b : G) (ha : f a = 1) (hb : f b = 1) : f (a * b) = 1 := by
    rw [map_mul]
    rw [ha]
    rw [hb]
    rw [one_mul]
    rfl

Stage "hom.7" "1로 가는 수의 역원" theorem par: 4
  teaches: "1로 가는 수의 역원도 1로 간다"
  hints: "a가 1로 가면 a⁻¹도 1로 갑니다. f a⁻¹를 f a가 보이는 모양으로 바꿔 적어 보세요."
         "map_inv를 거꾸로 쓰면 f a⁻¹가 (f a)⁻¹가 됩니다. 가정 h로 f a를 1로 바꾸면 1⁻¹이 남는데, 군 8번의 카드 inv_one으로 1로 줄이면 됩니다."
         "rw [← map_inv], rw [h], rw [inv_one], rfl"
  theorem ker_inv (a : G) (h : f a = 1) : f a⁻¹ = 1 := by
    rw [← map_inv]
    rw [h]
    rw [inv_one]
    rfl

Stage "hom.8" "1로 가는 수의 켤레" theorem par: 8
  teaches: "1로 가는 수는 무엇으로 감싸도 1로 간다"
  hints: "a가 1로 가면, a를 아무 b로 감싼 켤레 b * a * b⁻¹도 1로 갑니다. f로 옮기고 나면 가운데가 1이 돼서 양옆이 만납니다."
         "map_mul을 두 번 써서 f b * f a * f b⁻¹로 가르고, 가정 h로 f a를 1로 바꾼 다음 mul_one으로 지워 주세요. 남은 f b * f b⁻¹는 map_mul을 거꾸로 써서 f (b * b⁻¹)로 묶고, mul_inv와 map_one으로 끝내면 됩니다."
         "rw [map_mul], rw [map_mul], rw [h], rw [mul_one], rw [← map_mul], rw [mul_inv], rw [map_one], rfl"
  no_card
  theorem ker_conj (a b : G) (h : f a = 1) : f (b * a * b⁻¹) = 1 := by
    rw [map_mul]
    rw [map_mul]
    rw [h]
    rw [mul_one]
    rw [← map_mul]
    rw [mul_inv]
    rw [map_one]
    rfl

Stage "hom.9" "연습: 1로 가는 수를 곱해도" practice par: 4
  teaches: "1로 가는 수를 곱해도 가는 곳은 그대로다"
  hints: "b가 1로 간다면, a에 b를 곱해도 f가 보내는 곳은 안 달라집니다."
         "map_mul로 가르고, 가정 h로 f b를 1로 바꾸고, mul_one으로 지우면 됩니다."
         "rw [map_mul], rw [h], rw [mul_one], rfl"
  no_card
  theorem map_mul_ker (a b : G) (h : f b = 1) : f (a * b) = f a := by
    rw [map_mul]
    rw [h]
    rw [mul_one]
    rfl

Stage "hom.10" "같은 곳으로 간 둘" theorem par: 5
  teaches: "f a = f b이면 a⁻¹ * b는 1로 간다"
  hints: "a와 b가 같은 곳으로 갔습니다. 그러면 a⁻¹ * b는 1로 갑니다. b는 a에 a⁻¹ * b를 곱한 수이므로, 같은 곳으로 간 두 수는 \"1로 가는 수\"를 곱한 만큼만 다릅니다."
         "map_mul로 f a⁻¹ * f b로 가르고, map_inv를 거꾸로 써서 f a⁻¹를 (f a)⁻¹로 바꿔 주세요. 가정 h로 f a를 f b로 바꾸면 (f b)⁻¹ * f b가 되는데, inv_mul로 1로 바꾸면 됩니다."
         "rw [map_mul], rw [← map_inv], rw [h], rw [inv_mul], rfl"
  theorem ker_of_map_eq (a b : G) (h : f a = f b) : f (a⁻¹ * b) = 1 := by
    rw [map_mul]
    rw [← map_inv]
    rw [h]
    rw [inv_mul]
    rfl

Stage "hom.11" "a⁻¹ * b가 1로 가면" theorem par: 5
  teaches: "앞 판의 역. 가정을 다듬어 목표로 만든다"
  hints: "거꾸로도 됩니다. a⁻¹ * b가 1로 가면 a와 b는 같은 곳으로 갑니다. 이번에는 가정을 다듬어 봅니다. 가정을 가르면 \"곱해서 1\"의 모양이 나옵니다."
         "가정에 map_mul을 쓰고 map_inv를 거꾸로 쓰면 h는 (f a)⁻¹ * f b = 1이 됩니다. inv_unique를 대면 (f a)⁻¹⁻¹ = f b가 되고, 왼쪽은 inv_inv로 f a로 줄이면 됩니다."
         "rw [map_mul] at h, rw [← map_inv] at h, apply inv_unique at h, rw [inv_inv] at h, exact h"
  no_card
  theorem map_eq_of_ker (a b : G) (h : f (a⁻¹ * b) = 1) : f a = f b := by
    rw [map_mul] at h
    rw [← map_inv] at h
    apply inv_unique at h
    rw [inv_inv] at h
    exact h

Stage "hom.12" "바꿔도 되는 사이는 옮겨도" theorem par: 4
  teaches: "묶었다가 다시 가르기: a와 b를 바꿔도 되면 f a와 f b도 그렇다"
  hints: "a와 b가 순서를 바꿔도 되는 사이라면, 옮겨 간 f a와 f b도 그렇습니다. 가정은 f 바깥의 a * b에 대한 거라서, 먼저 f a * f b를 f 안으로 묶어야 가정을 쓸 수 있습니다."
         "map_mul을 거꾸로 써서 왼쪽의 f a * f b를 f (a * b)로 묶어 주세요(왼쪽을 고르면 됩니다). 가정 h로 안쪽을 b * a로 바꾸고, map_mul로 다시 가르면 오른쪽과 같아집니다."
         "rw [← map_mul a b], rw [h], rw [map_mul], rfl"
  no_card
  theorem map_comm (a b : G) (h : a * b = b * a) : f a * f b = f b * f a := by
    rw [← map_mul a b]
    rw [h]
    rw [map_mul]
    rfl

Stage "hom.13" "연습: 제자리인 수" practice par: 3
  teaches: "f가 제자리에 두는 수의 역원도 제자리다"
  hints: "f가 a를 a로 보낸다면 a는 제자리인 수입니다. 그러면 a⁻¹도 제자리입니다."
         "map_inv를 거꾸로 쓰면 f a⁻¹가 (f a)⁻¹가 됩니다. 그다음 가정 h로 f a를 a로 바꾸면 됩니다."
         "rw [← map_inv], rw [h], rfl"
  no_card
  theorem fixed_inv (a : G) (h : f a = a) : f a⁻¹ = a⁻¹ := by
    rw [← map_inv]
    rw [h]
    rfl

Stage "hom.14" "f의 값으로 나오는 수" theorem par: 5
  teaches: "f의 값으로 나오는 수: 그런 수끼리 곱한 것도 f의 값으로 나온다 (use)"
  hints: "c와 d는 f의 값으로 나오는 수입니다. f a = c이고 f b = d입니다. 그러면 c * d도 f의 값으로 나옵니다. 어떤 수를 f에 넣어야 c * d가 나오는지 찾으세요."
         "use로 a * b를 내놓아 주세요. 남은 목표 f (a * b) = c * d는 map_mul로 가르고 가정 둘로 바꾸면 끝납니다."
         "use a * b, rw [map_mul], rw [ha], rw [hb], rfl"
  no_card
  theorem range_mul (a b c d : G) (ha : f a = c) (hb : f b = d) : ∃ x, f x = c * d := by
    use a * b
    rw [map_mul]
    rw [ha]
    rw [hb]
    rfl

Stage "hom.15" "연습: f의 값의 역원" practice par: 4
  teaches: "f의 값으로 나오는 수의 역원도 f의 값으로 나온다"
  hints: "a가 c로 갔습니다. 그러면 c⁻¹로 가는 수를 찾으세요."
         "use로 a⁻¹를 내놓아 주세요. map_inv를 거꾸로 쓰면 f a⁻¹가 (f a)⁻¹가 되고, 가정 h로 f a를 c로 바꾸면 됩니다."
         "use a⁻¹, rw [← map_inv], rw [h], rfl"
  no_card
  theorem range_inv (a c : G) (h : f a = c) : ∃ x, f x = c⁻¹ := by
    use a⁻¹
    rw [← map_inv]
    rw [h]
    rfl

Stage "hom.16" "보스: 뭉개지 않는 f" boss par: 5
  teaches: "1로 가는 것이 1뿐이면, 같은 곳으로 간 둘은 같은 수다"
  hints: "f가 1로 보내는 수가 1뿐이라고 합니다(가정 hk). 그러면 f는 서로 다른 두 수를 같은 곳으로 보내지 않습니다. 즉 같은 곳으로 간 a와 b는 같은 수입니다. 10번의 카드가 \"같은 곳으로 갔다\"를 \"a⁻¹ * b가 1로 간다\"로 바꿔 줍니다."
         "가정 h에 ker_of_map_eq를 대면 h는 f (a⁻¹ * b) = 1이 됩니다. 가정 hk를 카드처럼 h에 대면 h는 a⁻¹ * b = 1이 됩니다. 이제 inv_unique와 inv_inv로 a = b를 꺼내 주세요."
         "apply ker_of_map_eq at h, apply hk at h, apply inv_unique at h, rw [inv_inv] at h, exact h"
  unlocks: ["plus"]
  no_card
  theorem inj_of_ker (a b : G) (hk : ∀ x : G, f x = 1 → x = 1) (h : f a = f b) : a = b := by
    apply ker_of_map_eq at h
    apply hk at h
    apply inv_unique at h
    rw [inv_inv] at h
    exact h

Stage "hom.c1" "도전: 뭉개지 않으면" challenge par: 3 difficulty: 1
  teaches: "보스의 역. 가정의 1을 f 1로 적는다"
  hints: "보스를 거꾸로 가 봅니다. f가 다른 수를 다른 곳으로 보낸다면(가정 hi), 1로 가는 수는 1뿐입니다. hi는 f x = f y 모양의 가정을 받습니다. 가정 h의 오른쪽 1을 f로 시작하는 모양으로 적어 보세요."
         "map_one을 거꾸로 써서 h의 1을 f 1로 바꾸면 h는 f a = f 1이 됩니다. 가정 hi를 카드처럼 h에 대면 a = 1이 나옵니다."
         "rw [← map_one] at h, apply hi at h, exact h"
  no_card
  theorem ker_of_inj (a : G) (hi : ∀ x y : G, f x = f y → x = y) (h : f a = 1) : a = 1 := by
    rw [← map_one] at h
    apply hi at h
    exact h

Stage "hom.c2" "도전: 두 번 해도 같은 f" challenge par: 6 difficulty: 2
  teaches: "두 번 보내도 같은 f에서는 a⁻¹ * f a가 1로 간다"
  hints: "이 f는 두 번 보내도 한 번 보낸 것과 같습니다(가정 hf). 그러면 어떤 a든 a⁻¹ * f a는 1로 갑니다. 가르고, 가정을 쓰고, 다시 묶어 보세요."
         "map_mul로 f a⁻¹ * f (f a)로 가르고, hf로 f (f a)를 f a로 바꿔 주세요. map_mul을 거꾸로 써서 f (a⁻¹ * a)로 묶으면 inv_mul과 map_one으로 끝낼 수 있습니다."
         "rw [map_mul], rw [hf], rw [← map_mul], rw [inv_mul], rw [map_one], rfl"
  no_card
  theorem ker_of_idem (a : G) (hf : ∀ x : G, f (f x) = f x) : f (a⁻¹ * f a) = 1 := by
    rw [map_mul]
    rw [hf]
    rw [← map_mul]
    rw [inv_mul]
    rw [map_one]
    rfl

Stage "hom.c3" "도전: 뒤집기가 닮은 꼴이면" challenge par: 8 difficulty: 3
  teaches: "f가 역원으로 보내기라면 이 군은 순서를 바꿔도 되는 군이다"
  hints: "이 f는 모든 수를 제 역원으로 보냅니다(가정 h). 역원은 곱의 순서를 뒤집는데, f는 곱의 순서를 지킵니다. 둘이 같으려면 이 군에서는 순서가 상관없어야 합니다. a * b를 f로 보낸 것을 두 가지로 적어 보세요."
         "have에 h를 올리고 a * b를 넣으면 h2: f (a * b) = (a * b)⁻¹가 생깁니다. h2에서 map_mul로 왼쪽을 가르고, h를 두 번 써서(a와 b를 차례로 골라 주세요) a⁻¹ * b⁻¹로 바꿉니다. mul_inv_rev를 거꾸로 쓰면 왼쪽이 (b * a)⁻¹로 묶이고, inv_inj로 역원을 벗길 수 있습니다. 그렇게 나온 b * a = a * b로 목표를 바꾸면 됩니다."
         "have h2 := h (a * b), rw [map_mul] at h2, rw [h a] at h2, rw [h] at h2, rw [← mul_inv_rev] at h2, apply inv_inj at h2, rw [h2], rfl"
  no_card
  theorem comm_of_inv_hom (a b : G) (h : ∀ x : G, f x = x⁻¹) : a * b = b * a := by
    have h2 := h (a * b)
    rw [map_mul] at h2
    rw [h a] at h2
    rw [h] at h2
    rw [← mul_inv_rev] at h2
    apply inv_inj at h2
    rw [h2]
    rfl

end Grp

namespace Garden

def World.hom : WorldData where
  id := "hom"
  name := "닮은 꼴"
  requires := List.cons "group.15" List.nil
  tree := "algebra"
  ns := "Grp"
  carrier := "Grp.G"
  useNums := List.cons "1" List.nil
  useOps := List.cons "*" <| List.cons "⁻¹" List.nil
  stages := List.cons Stage.«hom.1» <| List.cons Stage.«hom.2» <| List.cons Stage.«hom.3» <|
    List.cons Stage.«hom.4» <| List.cons Stage.«hom.5» <| List.cons Stage.«hom.6» <|
    List.cons Stage.«hom.7» <| List.cons Stage.«hom.8» <| List.cons Stage.«hom.9» <|
    List.cons Stage.«hom.10» <| List.cons Stage.«hom.11» <| List.cons Stage.«hom.12» <|
    List.cons Stage.«hom.13» <| List.cons Stage.«hom.14» <| List.cons Stage.«hom.15» <|
    List.cons Stage.«hom.16» <|
    List.cons Stage.«hom.c1» <| List.cons Stage.«hom.c2» <| List.cons Stage.«hom.c3» List.nil

end Garden
