module

prelude
public import Garden.World.Expand
import Garden.StageCmd
import Garden.Tactic

/-!
# 선형대수 나무: 벡터(본줄기 23, 도전 4)와 선형사상(본줄기 19, 도전 4)

대수 나무의 "펴고 묶기" 보스가 연다. 수는 대수 나무의 환 `R` 그대로이고, 새 종류 `V`(벡터)가 더해진다.
나무는 대수 나무와 손패를 함께 쓴다(`hand := "algebra"`): 환의 카드가 이 나무의 판에 든다.

* 벡터의 더하기는 환의 더하기와 같은 규칙을 따른다. 카드 이름 앞에 `v` 를 붙였다(`vadd_comm`).
  규칙 카드는 공리뿐이다. 환에서 증명해 본 것(`eq_zero_of_vadd_self` 같은 것)도 여기서 다시 증명해 얻는다.
* 수를 곱해 늘이기는 `a * v` 로 적는다(`HMul R V V`). 새 기호를 들이지 않으려는 것이다.
  영벡터도 `0` 으로 적는다. 판의 식에서는 `(0 : R) * v = 0` 처럼 종류를 적어 준다.
* 선형사상 `f`, `g` 는 닮은 꼴 월드의 `f` 처럼 속을 볼 수 없는 함수이고, 규칙 카드 둘씩(`f_add`, `f_smul`)만 안다.
  핵, 고유벡터, 사영은 새 정의 없이 가정으로 적는다(`f v = 0`, `f v = a * v`, `∀ w, f (f w) = f w`).

`V` 가 어떤 벡터 공간인지는 정하지 않는다. `Rng.vecModel` 은 속을 볼 수 없는 것 하나다.
-/

public section

namespace Garden

/-- A module over the ring of the algebra tree, with two linear maps of it into itself. -/
structure VecData where
  carrier : Type
  add : carrier → carrier → carrier
  neg : carrier → carrier
  zero : carrier
  smul : Rng.R → carrier → carrier
  add_assoc : ∀ u v w, add (add u v) w = add u (add v w)
  add_comm : ∀ u v, add u v = add v u
  add_zero : ∀ v, add v zero = v
  add_neg : ∀ v, add v (neg v) = zero
  smul_add : ∀ a u v, smul a (add u v) = add (smul a u) (smul a v)
  add_smul : ∀ a b v, smul (a + b) v = add (smul a v) (smul b v)
  mul_smul : ∀ a b v, smul (a * b) v = smul a (smul b v)
  one_smul : ∀ v, smul 1 v = v
  f : carrier → carrier
  f_add : ∀ u v, f (add u v) = add (f u) (f v)
  f_smul : ∀ a v, f (smul a v) = smul a (f v)
  g : carrier → carrier
  g_add : ∀ u v, g (add u v) = add (g u) (g v)
  g_smul : ∀ a v, g (smul a v) = smul a (g v)

instance VecData.instNonempty : Nonempty VecData :=
  ⟨{ carrier := Unit, add := fun _ _ => (), neg := fun _ => (), zero := (), smul := fun _ _ => (),
     add_assoc := fun _ _ _ => rfl, add_comm := fun _ _ => rfl, add_zero := fun _ => rfl,
     add_neg := fun _ => rfl, smul_add := fun _ _ _ => rfl, add_smul := fun _ _ _ => rfl,
     mul_smul := fun _ _ _ => rfl, one_smul := fun _ => rfl,
     f := fun _ => (), f_add := fun _ _ => rfl, f_smul := fun _ _ => rfl,
     g := fun _ => (), g_add := fun _ _ => rfl, g_smul := fun _ _ => rfl }⟩

end Garden

namespace Rng

noncomputable opaque vecModel : Garden.VecData

@[expose] def V : Type := vecModel.carrier

noncomputable instance instAddV : Add V := ⟨vecModel.add⟩
noncomputable instance instNegV : Neg V := ⟨vecModel.neg⟩
noncomputable instance instOfNatZeroV : OfNat V 0 := ⟨vecModel.zero⟩
noncomputable instance instHMulV : HMul R V V := ⟨vecModel.smul⟩

@[expose] noncomputable def vsub (u v : V) : V := u + -v
noncomputable instance instSubV : Sub V := ⟨vsub⟩

noncomputable def f (v : V) : V := vecModel.f v
noncomputable def g (v : V) : V := vecModel.g v

theorem vadd_assoc (u v w : V) : u + v + w = u + (v + w) := vecModel.add_assoc u v w
theorem vadd_comm (u v : V) : u + v = v + u := vecModel.add_comm u v
theorem vadd_zero (v : V) : v + 0 = v := vecModel.add_zero v
theorem vadd_neg (v : V) : v + -v = 0 := vecModel.add_neg v
theorem vsub_def (u v : V) : u - v = u + -v := rfl
theorem smul_add (a : R) (u v : V) : a * (u + v) = a * u + a * v := vecModel.smul_add a u v
theorem add_smul (a b : R) (v : V) : (a + b) * v = a * v + b * v := vecModel.add_smul a b v
theorem mul_smul (a b : R) (v : V) : a * b * v = a * (b * v) := vecModel.mul_smul a b v
theorem one_smul (v : V) : (1 : R) * v = v := vecModel.one_smul v
theorem f_add (u v : V) : f (u + v) = f u + f v := vecModel.f_add u v
theorem f_smul (a : R) (v : V) : f (a * v) = a * f v := vecModel.f_smul a v
theorem g_add (u v : V) : g (u + v) = g u + g v := vecModel.g_add u v
theorem g_smul (a : R) (v : V) : g (a * v) = a * g v := vecModel.g_smul a v

Stage "vec.1" "0을 앞에 더해도" theorem par: 3
  teaches: "새 수 벡터(u, v, w)와 더하기 규칙. 영벡터 0을 더해도 그대로다"
  cards: [vadd_comm, vadd_zero]
  hints: "새 나무에 왔습니다. 이 나무의 주인공은 벡터입니다. 벡터는 u, v, w로 적고, 화살표처럼 방향과 길이가 있는 것이라고 생각하면 됩니다. 벡터끼리는 더할 수 있고, 더해도 그대로 두는 벡터 0(영벡터)이 있습니다. 환의 수 a, b, c도 함께 나오지만 벡터와는 다른 종류입니다. 벡터의 더하기 카드는 이름 앞에 v가 붙습니다(vadd_comm, vadd_zero). 영벡터를 앞에 더해도 그대로임을 보이세요."
         "환의 \"더하기와 빼기\" 1번과 같은 증명입니다. vadd_comm으로 0 + v를 v + 0으로 뒤집고 vadd_zero로 0을 지웁니다."
         "rw [vadd_comm], rw [vadd_zero], rfl"
  theorem zero_vadd (v : V) : 0 + v = v := by
    rw [vadd_comm]
    rw [vadd_zero]
    rfl

Stage "vec.2" "연습: 괄호와 순서" practice par: 4
  teaches: "벡터의 더하기도 괄호를 옮길 수 있다(vadd_assoc)"
  cards: [vadd_assoc]
  hints: "벡터 셋을 더할 때 괄호는 어디에 쳐도 됩니다(vadd_assoc). 순서 규칙과 함께 쓰면 더하는 차례를 마음대로 바꿀 수 있습니다."
         "vadd_assoc를 거꾸로 써서 u + v + w로 만들고, vadd_comm u v로 앞의 둘만 뒤집은 다음, vadd_assoc로 괄호를 다시 뒤로 옮깁니다."
         "rw [← vadd_assoc], rw [vadd_comm u v], rw [vadd_assoc], rfl"
  no_card
  theorem vadd_left_comm (u v w : V) : u + (v + w) = v + (u + w) := by
    rw [← vadd_assoc]
    rw [vadd_comm u v]
    rw [vadd_assoc]
    rfl

Stage "vec.3" "자기를 빼면" theorem par: 3
  teaches: "반대 벡터 -v와 빼기. u - v는 u + -v의 줄임말이다"
  cards: [vadd_neg, vsub_def]
  hints: "-v는 v의 반대 벡터입니다. 길이는 같고 방향이 반대라서 v에 더하면 영벡터가 됩니다(vadd_neg). 벡터의 빼기 u - v는 u + -v를 줄여 적은 것입니다(vsub_def)."
         "vsub_def로 v - v를 v + -v로 풀면 vadd_neg가 0으로 바꿉니다."
         "rw [vsub_def], rw [vadd_neg], rfl"
  theorem vsub_self (v : V) : v - v = 0 := by
    rw [vsub_def]
    rw [vadd_neg]
    rfl

Stage "vec.4" "두 배" theorem par: 3
  teaches: "벡터에 수를 곱해 늘인다. a * v는 v를 a배 한 벡터다"
  cards: [add_smul, one_smul]
  hints: "벡터에 환의 수를 곱할 수 있습니다. a * v는 v를 a배로 늘인 벡터입니다. 수 * 벡터의 순서로만 적습니다. 규칙 카드 두 장을 받았습니다. add_smul은 (a + b) * v = a * v + b * v이고, one_smul은 1 * v = v입니다. v를 (1 + 1)배 하면 v를 두 번 더한 것과 같음을 보이세요."
         "add_smul로 (1 + 1) * v를 1 * v + 1 * v로 나누고, one_smul로 1 * v를 v로 바꿉니다. rw는 같은 모양을 한꺼번에 바꿉니다."
         "rw [add_smul], rw [one_smul], rfl"
  theorem two_smul (v : V) : ((1 : R) + 1) * v = v + v := by
    rw [add_smul]
    rw [one_smul]
    rfl

Stage "vec.negl" "반대 벡터를 앞에 더해도" theorem par: 3
  teaches: "반대 벡터는 앞에 더해도 영벡터가 된다"
  hints: "여기서 연장을 몇 개 만듭니다. 환의 \"더하기와 빼기\" 월드에서 만든 것들의 벡터판입니다. 규칙 vadd_neg는 v + -v = 0, 곧 반대 벡터를 뒤에 더한 꼴입니다. 앞에 더한 꼴도 카드로 만들어 둡니다."
         "vadd_comm으로 -v + v를 v + -v로 뒤집으면 vadd_neg가 0으로 바꿉니다."
         "rw [vadd_comm], rw [vadd_neg], rfl"
  theorem vneg_vadd (v : V) : -v + v = 0 := by
    rw [vadd_comm]
    rw [vadd_neg]
    rfl

Stage "vec.undo" "더했다가 되돌리기" theorem par: 4
  teaches: "u를 더한 것 앞에 -u를 더하면 원래대로 돌아온다"
  hints: "v에 u를 더했다가 그 앞에 -u를 더하면 v로 돌아옵니다. 다음 판에서 양변의 같은 벡터를 지우는 데 쓸 카드입니다."
         "vadd_assoc를 거꾸로 써서 괄호를 앞으로 옮기면 -u + u + v입니다. 방금 만든 vneg_vadd가 -u + u를 0으로 바꾸고, 1번의 zero_vadd가 0 + v를 v로 줄입니다."
         "rw [← vadd_assoc], rw [vneg_vadd], rw [zero_vadd], rfl"
  theorem vneg_vadd_cancel_left (u v : V) : -u + (u + v) = v := by
    rw [← vadd_assoc]
    rw [vneg_vadd]
    rw [zero_vadd]
    rfl

Stage "vec.cancel" "앞에서 지우기" theorem par: 5
  teaches: "양변 앞의 같은 벡터는 지울 수 있다. have로 꺼낸 가정을 다듬는다"
  hints: "양변 앞에 같은 벡터 u가 더해져 있으면 지울 수 있습니다. 환의 \"더하기와 빼기\" 월드에서 지우개를 만들 때와 같은 요령입니다. 방금 만든 카드를 have로 가정 한 줄로 꺼내면 그 안의 u + v에 h를 쓸 수 있습니다."
         "have에 vneg_vadd_cancel_left를 올리고 u와 v를 넣으면 h2: -u + (u + v) = v가 생깁니다. h로 h2 안의 u + v를 u + w로 바꾸고, 같은 카드로 h2의 왼쪽을 줄이면 h2는 w = v가 됩니다. 그 가정으로 목표의 w를 v로 바꾸세요."
         "have h2 := vneg_vadd_cancel_left u v, rw [h] at h2, rw [vneg_vadd_cancel_left] at h2, rw [h2], rfl"
  theorem vadd_left_cancel (u v w : V) (h : u + v = u + w) : v = w := by
    have h2 := vneg_vadd_cancel_left u v
    rw [h] at h2
    rw [vneg_vadd_cancel_left] at h2
    rw [h2]
    rfl

Stage "vec.self" "더해도 그대로면" theorem par: 3
  teaches: "자기를 더해도 그대로인 벡터는 영벡터뿐이다. 다음 판의 열쇠"
  hints: "자기 자신을 더했는데 그대로인 벡터를 찾습니다. 가정의 오른쪽 v를 v + 0으로 적으면 양변이 v로 시작하므로 방금 만든 지우개를 쓸 수 있습니다."
         "vadd_zero를 거꾸로 써서 가정의 세 번째 v만 v + 0으로 바꿉니다. 가정이 v + v = v + 0이 되면 vadd_left_cancel을 대서 v = 0을 얻습니다."
         "nth_rw 3 [← vadd_zero v] at h, apply vadd_left_cancel at h, exact h"
  theorem eq_zero_of_vadd_self (v : V) (h : v + v = v) : v = 0 := by
    nth_rw 3 [← vadd_zero v] at h
    apply vadd_left_cancel at h
    exact h

Stage "vec.5" "0배는 영벡터" theorem par: 4
  teaches: "0배 하면 영벡터. \"영벡터인가\"를 \"자기를 더해도 그대로인가\"로 바꿔 푼다"
  hints: "수 0을 곱하면 영벡터가 됩니다. 등호 왼쪽의 0은 수이고 오른쪽의 0은 영벡터입니다. 이것은 규칙이 아니라 정리입니다. 앞 판에서 만든 eq_zero_of_vadd_self를 목표에 대면 \"0 * v가 영벡터인가\"가 \"0 * v에 자기를 더해도 그대로인가\"로 바뀝니다. 환 월드에서 a * 0 = 0을 보일 때 쓴 것과 같은 생각입니다."
         "apply에 eq_zero_of_vadd_self를 올리면 목표가 0 * v + 0 * v = 0 * v가 됩니다. add_smul을 거꾸로 쓰면 (0 + 0) * v로 묶이고, 환의 카드 add_zero가 0 + 0을 0으로 줄입니다."
         "apply eq_zero_of_vadd_self, rw [← add_smul], rw [add_zero], rfl"
  theorem zero_smul (v : V) : (0 : R) * v = 0 := by
    apply eq_zero_of_vadd_self
    rw [← add_smul]
    rw [add_zero]
    rfl

Stage "vec.6" "영벡터를 늘여도" theorem par: 4
  teaches: "영벡터는 몇 배를 해도 영벡터. 벡터 쪽으로 나눠 주는 규칙 smul_add"
  cards: [smul_add]
  hints: "영벡터는 아무리 늘여도 영벡터입니다. 새 규칙 카드 smul_add는 a * (u + v) = a * u + a * v입니다. 앞 판과 같은 생각을 이번에는 벡터 쪽에서 쓰세요."
         "apply eq_zero_of_vadd_self 뒤에 smul_add를 거꾸로 써서 a * (0 + 0)으로 묶고, vadd_zero로 안쪽을 0으로 줄입니다."
         "apply eq_zero_of_vadd_self, rw [← smul_add], rw [vadd_zero], rfl"
  theorem smul_zero (a : R) : a * (0 : V) = 0 := by
    apply eq_zero_of_vadd_self
    rw [← smul_add]
    rw [vadd_zero]
    rfl

Stage "vec.opp" "더해서 영벡터면 반대 벡터" theorem par: 3
  teaches: "u에 더해서 영벡터가 되는 벡터는 -u뿐이다. (무엇) = -u 꼴의 목표에 대는 연장"
  hints: "연장을 하나 더 만듭니다. u에 v를 더해서 영벡터이면 v는 u의 반대 벡터입니다. 가정의 0을 u + -u로 적으면 양변이 u로 시작합니다."
         "vadd_neg를 거꾸로 써서(u를 넣습니다) 가정의 0을 u + -u로 바꾸면 h: u + v = u + -u입니다. vadd_left_cancel을 h에 대면 v = -u가 됩니다."
         "rw [← vadd_neg u] at h, apply vadd_left_cancel at h, exact h"
  theorem eq_vneg_of_vadd_eq_zero (u v : V) (h : u + v = 0) : v = -u := by
    rw [← vadd_neg u] at h
    apply vadd_left_cancel at h
    exact h

Stage "vec.7" "반대수를 곱하면" theorem par: 5
  teaches: "반대수를 곱하면 반대 벡터. \"반대 벡터인가\"를 \"더하면 영벡터인가\"로 바꿔 푼다"
  hints: "-a배 한 벡터는 a배 한 벡터의 반대 벡터입니다. 앞 판에서 만든 eq_vneg_of_vadd_eq_zero는 \"u + v = 0이면 v = -u\"입니다. 반대 벡터임을 보이려면 더해서 영벡터가 됨을 보이면 됩니다."
         "apply에 eq_vneg_of_vadd_eq_zero를 올리면 목표가 a * v + -a * v = 0이 됩니다. add_smul을 거꾸로 써서 (a + -a) * v로 묶고, add_neg로 0 * v를 만든 뒤 앞에서 만든 zero_smul을 씁니다."
         "apply eq_vneg_of_vadd_eq_zero, rw [← add_smul], rw [add_neg], rw [zero_smul], rfl"
  theorem neg_smul (a : R) (v : V) : -a * v = -(a * v) := by
    apply eq_vneg_of_vadd_eq_zero
    rw [← add_smul]
    rw [add_neg]
    rw [zero_smul]
    rfl

Stage "vec.8" "-1배는 반대 벡터" theorem par: 3
  teaches: "-1배 한 벡터가 반대 벡터다"
  hints: "반대 벡터 -v는 v를 -1배 한 것과 같습니다. 이 카드가 있으면 반대 벡터에 대한 일을 곱하기의 규칙으로 풀 수 있습니다. 이 월드의 보스에서 씁니다."
         "neg_smul로 -1 * v를 -(1 * v)로 바꾸고 one_smul로 1 * v를 v로 줄입니다."
         "rw [neg_smul], rw [one_smul], rfl"
  theorem neg_one_smul (v : V) : (-1 : R) * v = -v := by
    rw [neg_smul]
    rw [one_smul]
    rfl

Stage "vec.9" "반대 벡터를 늘이면" theorem par: 5
  teaches: "반대 벡터를 늘여도 반대 벡터"
  hints: "7번의 짝입니다. 이번에는 음수 부호가 벡터 쪽에 있습니다. 같은 생각을 smul_add로 하세요."
         "apply eq_vneg_of_vadd_eq_zero 뒤의 목표는 a * v + a * -v = 0입니다. smul_add를 거꾸로 써서 a * (v + -v)로 묶고, vadd_neg와 smul_zero로 닫습니다."
         "apply eq_vneg_of_vadd_eq_zero, rw [← smul_add], rw [vadd_neg], rw [smul_zero], rfl"
  theorem smul_neg (a : R) (v : V) : a * -v = -(a * v) := by
    apply eq_vneg_of_vadd_eq_zero
    rw [← smul_add]
    rw [vadd_neg]
    rw [smul_zero]
    rfl

Stage "vec.10" "연습: 부호 옮기기" practice par: 3
  teaches: "부호는 수 쪽에 있든 벡터 쪽에 있든 같다"
  hints: "a * -v와 -a * v는 둘 다 -(a * v)입니다."
         "smul_neg로 왼쪽을, neg_smul로 오른쪽을 -(a * v)로 바꿉니다."
         "rw [smul_neg], rw [neg_smul], rfl"
  no_card
  theorem smul_neg_eq_neg_smul (a : R) (v : V) : a * -v = -a * v := by
    rw [smul_neg]
    rw [neg_smul]
    rfl

Stage "vec.11" "늘이는 순서" theorem par: 4
  teaches: "두 번 늘이기는 곱으로 한 번 늘이기와 같다(mul_smul)"
  cards: [mul_smul]
  hints: "새 규칙 카드 mul_smul은 a * b * v = a * (b * v)입니다. b배 한 뒤 a배 하면 a * b배입니다. 수의 곱은 순서를 바꿔도 되니(mul_comm), 늘이는 순서도 바꿀 수 있습니다."
         "mul_smul을 거꾸로 써서 a * b * v로 묶고, 환의 mul_comm으로 b * a * v로 뒤집은 다음, mul_smul로 다시 풉니다."
         "rw [← mul_smul], rw [mul_comm], rw [mul_smul], rfl"
  theorem smul_comm (a b : R) (v : V) : a * (b * v) = b * (a * v) := by
    rw [← mul_smul]
    rw [mul_comm]
    rw [mul_smul]
    rfl

Stage "vec.12" "연습: 곱을 풀어 늘이기" practice par: 3
  teaches: "곱을 뒤집고 푼다"
  hints: "a * b * v는 (a * b)배 한 벡터입니다. 수의 곱을 먼저 뒤집으세요."
         "mul_comm으로 b * a * v를 만들고 mul_smul로 b * (a * v)로 풉니다."
         "rw [mul_comm], rw [mul_smul], rfl"
  no_card
  theorem mul_smul_comm (a b : R) (v : V) : a * b * v = b * (a * v) := by
    rw [mul_comm]
    rw [mul_smul]
    rfl

Stage "vec.13" "뺀 것을 늘이면" theorem par: 5
  teaches: "뺄셈은 풀어서 하고 다시 묶는다"
  hints: "뺀 벡터를 늘이면 늘인 것끼리 뺀 것과 같습니다. 빼기를 더하기와 반대 벡터로 풀고, 일이 끝나면 다시 빼기로 묶습니다."
         "vsub_def로 a * (u + -v)를 만들고 smul_add로 나눕니다. smul_neg가 a * -v를 -(a * v)로 바꾸면, vsub_def를 거꾸로 써서 빼기로 묶습니다."
         "rw [vsub_def], rw [smul_add], rw [smul_neg], rw [← vsub_def], rfl"
  theorem smul_sub (a : R) (u v : V) : a * (u - v) = a * u - a * v := by
    rw [vsub_def]
    rw [smul_add]
    rw [smul_neg]
    rw [← vsub_def]
    rfl

Stage "vec.14" "뺀 수로 늘이면" theorem par: 5
  teaches: "수의 빼기도 같은 방법으로"
  hints: "이번에는 뺄셈이 수 쪽에 있습니다. 수의 빼기는 환의 카드 sub_def로 풉니다."
         "sub_def로 (a + -b) * v를 만들고 add_smul로 나눕니다. neg_smul이 -b * v를 -(b * v)로 바꾸면, vsub_def를 거꾸로 써서 묶습니다."
         "rw [sub_def], rw [add_smul], rw [neg_smul], rw [← vsub_def], rfl"
  theorem sub_smul (a b : R) (v : V) : (a - b) * v = a * v - b * v := by
    rw [sub_def]
    rw [add_smul]
    rw [neg_smul]
    rw [← vsub_def]
    rfl

Stage "vec.same" "빼서 영벡터면 같은 벡터" theorem par: 5
  teaches: "뺀 것이 영벡터이면 두 벡터는 같다"
  hints: "u에서 v를 뺀 것이 영벡터이면 u와 v는 같은 벡터입니다. 빼기를 풀면 u + -v = 0입니다. -v에 더해서 영벡터가 되는 벡터로는 v도 있습니다. 둘을 나란히 놓고 -v를 지워 보세요."
         "가정을 vsub_def로 풀고 vadd_comm으로 뒤집으면 h: -v + u = 0입니다. vneg_vadd를 거꾸로 써서(v를 넣습니다) 0을 -v + v로 바꾸면 h: -v + u = -v + v이고, vadd_left_cancel이 앞의 -v를 지웁니다."
         "rw [vsub_def] at h, rw [vadd_comm] at h, rw [← vneg_vadd v] at h, apply vadd_left_cancel at h, exact h"
  theorem eq_of_vsub_eq_zero (u v : V) (h : u - v = 0) : u = v := by
    rw [vsub_def] at h
    rw [vadd_comm] at h
    rw [← vneg_vadd v] at h
    apply vadd_left_cancel at h
    exact h

Stage "vec.15" "차가 0배면 같은 배" theorem par: 3
  teaches: "앞 판의 카드 eq_of_vsub_eq_zero를 가정에 댄다"
  hints: "앞 판에서 만든 eq_of_vsub_eq_zero는 \"u - v = 0이면 u = v\"입니다. (a - b)배가 영벡터이면 a배와 b배가 같음을 보이세요."
         "가정 h에 sub_smul을 쓰면 a * v - b * v = 0이 됩니다. eq_of_vsub_eq_zero를 h에 대면 a * v = b * v로 바뀝니다."
         "rw [sub_smul] at h, apply eq_of_vsub_eq_zero at h, exact h"
  no_card
  theorem smul_eq_of_sub_smul (a b : R) (v : V) (h : (a - b) * v = 0) : a * v = b * v := by
    rw [sub_smul] at h
    apply eq_of_vsub_eq_zero at h
    exact h

Stage "vec.16" "연습: 같은 배면 차는 0배" practice par: 4
  teaches: "거꾸로도 된다"
  hints: "앞 판을 뒤집은 것입니다. 이번에는 목표를 풀어 가세요."
         "sub_smul로 목표를 a * v - b * v = 0으로 풀고, h로 a * v를 b * v로 바꾸면 vsub_self가 닫습니다."
         "rw [sub_smul], rw [h], rw [vsub_self], rfl"
  no_card
  theorem sub_smul_eq_zero (a b : R) (v : V) (h : a * v = b * v) : (a - b) * v = 0 := by
    rw [sub_smul]
    rw [h]
    rw [vsub_self]
    rfl

Stage "vec.17" "보스: 합의 반대 벡터" boss par: 5
  teaches: "반대 벡터를 -1배로 보면, 나눠 주는 규칙 하나로 끝난다"
  hints: "합의 반대 벡터는 반대 벡터의 합입니다. 환에서는 더하기의 규칙만으로 길게 증명했습니다. 벡터에서는 지름길이 있습니다. 8번의 neg_one_smul이 -v는 -1 * v라고 했습니다. 반대 벡터를 -1배로 보세요."
         "neg_one_smul을 거꾸로 쓰면 왼쪽의 -(u + v)가 -1 * (u + v)로 바뀝니다. smul_add로 -1 * u + -1 * v로 나누고, neg_one_smul을 두 번 써서 -u + -v로 되돌립니다."
         "rw [← neg_one_smul], rw [smul_add], rw [neg_one_smul], rw [neg_one_smul], rfl"
  unlocks: ["linmap"]
  no_card
  theorem vneg_vadd_distrib (u v : V) : -(u + v) = -u + -v := by
    rw [← neg_one_smul]
    rw [smul_add]
    rw [neg_one_smul]
    rw [neg_one_smul]
    rfl

Stage "vec.c1" "도전: 두 배가 같으면" challenge par: 6 difficulty: 1
  teaches: "늘인 것끼리의 차로 푼다"
  hints: "두 배가 같은 두 벡터가 있습니다. 그 차를 두 배 하면 영벡터입니다."
         "smul_sub로 (1 + 1) * u - (1 + 1) * v로 나누고, two_smul 두 번으로 u + u - (v + v)를 만듭니다. h로 바꾸면 vsub_self가 닫습니다."
         "rw [smul_sub], rw [two_smul], rw [two_smul], rw [h], rw [vsub_self], rfl"
  no_card
  theorem two_smul_sub (u v : V) (h : u + u = v + v) : ((1 : R) + 1) * (u - v) = 0 := by
    rw [smul_sub]
    rw [two_smul]
    rw [two_smul]
    rw [h]
    rw [vsub_self]
    rfl

Stage "vec.c2" "도전: 반대의 반대" challenge par: 5 difficulty: 2
  teaches: "반대의 반대를 -1 * -1 = 1로 본다"
  hints: "반대 벡터의 반대 벡터는 처음 벡터입니다. -1배를 두 번 하면 (-1 * -1)배, 곧 1배입니다. 다만 Lean은 -1 * -1을 저절로 계산해 주지 않습니다. 가진 카드로 돌아가는 길을 찾아보세요."
         "neg_one_smul v를 거꾸로 써서 안쪽의 -v를 -1 * v로 바꾸면 -(-1 * v)입니다. neg_smul을 거꾸로 쓰면 - -1 * v가 되고, 환의 neg_neg가 - -1을 1로 줄입니다. one_smul로 끝냅니다."
         "rw [← neg_one_smul v], rw [← neg_smul], rw [neg_neg], rw [one_smul], rfl"
  no_card
  theorem vneg_vneg (v : V) : - -v = v := by
    rw [← neg_one_smul v]
    rw [← neg_smul]
    rw [neg_neg]
    rw [one_smul]
    rfl

Stage "vec.c3" "도전: 두 배도 세 배도 영벡터면" challenge par: 5 difficulty: 2
  teaches: "세 배는 두 배에 한 배를 더한 것"
  hints: "두 배도 세 배도 영벡터인 벡터는 영벡터입니다. 세 배에서 두 배를 덜어 내면 한 배가 남기 때문입니다."
         "h2에 add_smul을 쓰면 (1 + 1) * v + 1 * v = 0으로 나뉩니다. h로 앞쪽을 0으로 바꾸고, zero_vadd와 one_smul로 정리하면 h2가 v = 0이 됩니다."
         "rw [add_smul] at h2, rw [h] at h2, rw [zero_vadd] at h2, rw [one_smul] at h2, exact h2"
  no_card
  theorem eq_zero_of_two_three (v : V) (h : ((1 : R) + 1) * v = 0) (h2 : ((1 : R) + 1 + 1) * v = 0) : v = 0 := by
    rw [add_smul] at h2
    rw [h] at h2
    rw [zero_vadd] at h2
    rw [one_smul] at h2
    exact h2

Stage "vec.c4" "도전: 되돌릴 수 있는 배" challenge par: 7 difficulty: 3
  teaches: "곱해서 1이 되는 짝이 있는 수로는 되돌릴 수 있다"
  hints: "환의 수로는 나눌 수 없습니다. 그래서 a * v = 0이라고 v = 0이라 할 수 없습니다. 하지만 a에 곱해서 1이 되는 짝 b가 있다면 됩니다. v는 1 * v이고, 1은 a * b입니다."
         "one_smul v를 거꾸로 써서 목표를 1 * v = 0으로 만들고, h를 거꾸로 써서 1을 a * b로 바꿉니다. mul_comm으로 b * a * v를 만들고 mul_smul로 b * (a * v)로 풀면, h2가 a * v를 0으로 바꾸고 smul_zero가 닫습니다."
         "rw [← one_smul v], rw [← h], rw [mul_comm], rw [mul_smul], rw [h2], rw [smul_zero], rfl"
  no_card
  theorem eq_zero_of_inv_smul (a b : R) (v : V) (h : a * b = 1) (h2 : a * v = 0) : v = 0 := by
    rw [← one_smul v]
    rw [← h]
    rw [mul_comm]
    rw [mul_smul]
    rw [h2]
    rw [smul_zero]
    rfl

Stage "linmap.1" "더한 것을 보내면" theorem par: 3
  teaches: "새 글자 f와 규칙 카드 f_add: f는 합을 합으로 보낸다"
  cards: [f_add]
  hints: "이 월드의 주인공은 선형사상 f입니다. f는 벡터를 넣으면 벡터가 나오는 함수이고, 두 가지 규칙을 지킵니다. 첫째가 f_add입니다. 더한 것을 보낸 결과는 보낸 것을 더한 결과와 같습니다. 돌리기, 늘이기, 그림자 만들기가 모두 이런 함수입니다."
         "u + v + w는 (u + v) + w입니다. f_add를 한 번 쓰면 f (u + v) + f w가 되고, 한 번 더 쓰면 f (u + v)도 갈립니다."
         "rw [f_add], rw [f_add], rfl"
  no_card
  theorem f_add_three (u v w : V) : f (u + v + w) = f u + f v + f w := by
    rw [f_add]
    rw [f_add]
    rfl

Stage "linmap.2" "영벡터는 영벡터로" theorem par: 4
  teaches: "f는 영벡터를 영벡터로 보낸다"
  hints: "합을 합으로 보내는 함수는 영벡터를 영벡터로 보냅니다. \"영벡터인가\"를 \"자기를 더해도 그대로인가\"로 바꾸는 카드를 기억하세요."
         "apply eq_zero_of_vadd_self 뒤의 목표는 f 0 + f 0 = f 0입니다. f_add를 거꾸로 써서 f (0 + 0)으로 묶고 vadd_zero로 줄입니다."
         "apply eq_zero_of_vadd_self, rw [← f_add], rw [vadd_zero], rfl"
  theorem f_zero : f 0 = 0 := by
    apply eq_zero_of_vadd_self
    rw [← f_add]
    rw [vadd_zero]
    rfl

Stage "linmap.3" "반대 벡터는 반대 벡터로" theorem par: 5
  teaches: "f는 반대 벡터를 반대 벡터로 보낸다"
  hints: "반대 벡터임을 보이려면 더해서 영벡터가 됨을 보이면 됩니다."
         "apply eq_vneg_of_vadd_eq_zero 뒤의 목표는 f v + f (-v) = 0입니다. f_add를 거꾸로 써서 f (v + -v)로 묶고, vadd_neg와 앞 판의 f_zero로 닫습니다."
         "apply eq_vneg_of_vadd_eq_zero, rw [← f_add], rw [vadd_neg], rw [f_zero], rfl"
  theorem f_neg (v : V) : f (-v) = -f v := by
    apply eq_vneg_of_vadd_eq_zero
    rw [← f_add]
    rw [vadd_neg]
    rw [f_zero]
    rfl

Stage "linmap.4" "늘인 것을 보내면" theorem par: 4
  teaches: "둘째 규칙 f_smul: 늘인 것을 보내면 보낸 것을 늘인 것과 같다"
  cards: [f_smul]
  hints: "선형사상의 둘째 규칙이 f_smul입니다. f (a * v) = a * f v. 두 규칙을 합치면 f는 \"늘이고 더한 것\"을 그대로 \"늘이고 더한 것\"으로 보냅니다. 이것이 선형이라는 말의 뜻입니다."
         "f_add로 f (a * u) + f (b * v)로 나누고, f_smul을 두 번 써서 수를 밖으로 꺼냅니다."
         "rw [f_add], rw [f_smul], rw [f_smul], rfl"
  no_card
  theorem f_lincomb (a b : R) (u v : V) : f (a * u + b * v) = a * f u + b * f v := by
    rw [f_add]
    rw [f_smul]
    rw [f_smul]
    rfl

Stage "linmap.5" "뺀 것을 보내면" theorem par: 5
  teaches: "f는 차를 차로 보낸다"
  hints: "빼기는 풀어서 하고 다시 묶습니다. 벡터 월드의 13번과 같은 걸음입니다."
         "vsub_def로 f (u + -v)를 만들고 f_add로 나눕니다. f_neg가 f (-v)를 -f v로 바꾸면, vsub_def를 거꾸로 써서 묶습니다."
         "rw [vsub_def], rw [f_add], rw [f_neg], rw [← vsub_def], rfl"
  theorem f_sub (u v : V) : f (u - v) = f u - f v := by
    rw [vsub_def]
    rw [f_add]
    rw [f_neg]
    rw [← vsub_def]
    rfl

Stage "linmap.6" "영벡터로 가는 벡터" theorem par: 5
  teaches: "핵: f가 영벡터로 보내는 벡터들. 핵의 두 벡터를 더해도 핵에 있다"
  hints: "f가 영벡터로 보내는 벡터들을 f의 핵이라고 합니다. 그림자를 만드는 사상이라면 빛의 방향으로 선 벡터들이 핵입니다. 핵에 있는 두 벡터를 더한 것도 핵에 있음을 보이세요."
         "f_add로 f u + f v로 나누고, h1과 h2로 둘 다 0으로 바꿉니다. 0 + 0은 vadd_zero가 줄입니다."
         "rw [f_add], rw [h1], rw [h2], rw [vadd_zero], rfl"
  no_card
  theorem ker_add (u v : V) (h1 : f u = 0) (h2 : f v = 0) : f (u + v) = 0 := by
    rw [f_add]
    rw [h1]
    rw [h2]
    rw [vadd_zero]
    rfl

Stage "linmap.7" "연습: 늘여도 영벡터로" practice par: 4
  teaches: "핵의 벡터는 늘여도 핵에 있다"
  hints: "핵에 있는 벡터를 몇 배로 늘여도 f는 그것을 영벡터로 보냅니다."
         "f_smul로 a * f v를 만들고 h로 f v를 0으로 바꾸면, 벡터 월드의 smul_zero가 닫습니다."
         "rw [f_smul], rw [h], rw [smul_zero], rfl"
  no_card
  theorem ker_smul (a : R) (v : V) (h : f v = 0) : f (a * v) = 0 := by
    rw [f_smul]
    rw [h]
    rw [smul_zero]
    rfl

Stage "linmap.8" "같은 곳으로 가는 둘의 차" theorem par: 4
  teaches: "같은 곳으로 가는 두 벡터의 차는 핵에 있다"
  hints: "f가 u와 v를 같은 곳으로 보낸다면, 둘의 차 u - v는 영벡터로 갑니다. 핵은 \"f가 구별하지 못하는 차이\"를 모아 둔 곳입니다."
         "f_sub로 f u - f v로 나누고, h로 f u를 f v로 바꾸면 vsub_self가 닫습니다."
         "rw [f_sub], rw [h], rw [vsub_self], rfl"
  theorem f_sub_eq_zero (u v : V) (h : f u = f v) : f (u - v) = 0 := by
    rw [f_sub]
    rw [h]
    rw [vsub_self]
    rfl

Stage "linmap.9" "연습: 차가 영벡터로 가면" practice par: 3
  teaches: "거꾸로: 차가 핵에 있으면 같은 곳으로 간다"
  hints: "앞 판을 뒤집은 것입니다. 가정을 고쳐 가세요."
         "h에 f_sub를 쓰면 f u - f v = 0이 되고, eq_of_vsub_eq_zero를 h에 대면 f u = f v로 바뀝니다."
         "rw [f_sub] at h, apply eq_of_vsub_eq_zero at h, exact h"
  no_card
  theorem f_eq_of_sub (u v : V) (h : f (u - v) = 0) : f u = f v := by
    rw [f_sub] at h
    apply eq_of_vsub_eq_zero at h
    exact h

Stage "linmap.10" "영벡터로 가는 것이 영벡터뿐이면" theorem par: 4
  teaches: "핵에 영벡터뿐이면, f는 서로 다른 벡터를 서로 다른 곳으로 보낸다"
  hints: "선형대수에서 가장 자주 쓰는 사실 가운데 하나입니다. 가정 hk는 \"f가 영벡터로 보내는 것은 영벡터뿐\"이라고 말합니다. 그러면 같은 곳으로 간 두 벡터는 같은 벡터입니다. 함수 하나하나를 견줄 필요 없이 핵만 보면 된다는 뜻입니다."
         "8번의 카드 f_sub_eq_zero를 h에 대면 h가 f (u - v) = 0이 됩니다. hk를 h에 대면 u - v = 0이고, eq_of_vsub_eq_zero를 대면 u = v입니다."
         "apply f_sub_eq_zero at h, apply hk at h, apply eq_of_vsub_eq_zero at h, exact h"
  no_card
  theorem f_inj_of_ker (u v : V) (hk : ∀ w : V, f w = 0 → w = 0) (h : f u = f v) : u = v := by
    apply f_sub_eq_zero at h
    apply hk at h
    apply eq_of_vsub_eq_zero at h
    exact h

Stage "linmap.11" "연습: 거꾸로" practice par: 3
  teaches: "거꾸로: 서로 다른 벡터를 서로 다른 곳으로 보내면 핵에는 영벡터뿐"
  hints: "f w = 0의 오른쪽 0을 f 0으로 볼 수 있습니다. f는 영벡터를 영벡터로 보내기 때문입니다."
         "f_zero를 거꾸로 써서 h를 f w = f 0으로 바꾸고, hi를 h에 대면 w = 0이 됩니다."
         "rw [← f_zero] at h, apply hi at h, exact h"
  no_card
  theorem ker_of_inj (w : V) (hi : ∀ u v : V, f u = f v → u = v) (h : f w = 0) : w = 0 := by
    rw [← f_zero] at h
    apply hi at h
    exact h

Stage "linmap.12" "둘째 사상 g" theorem par: 4
  teaches: "둘째 선형사상 g. f에서 한 증명이 글자만 바꿔 그대로 통한다"
  cards: [g_add, g_smul]
  hints: "선형사상이 하나 더 왔습니다. g도 같은 두 규칙을 지킵니다(g_add, g_smul). f에 대해 증명한 것은 g에 대해서도 같은 방법으로 증명됩니다."
         "2번과 같습니다. apply eq_zero_of_vadd_self 뒤에 g_add를 거꾸로 쓰고 vadd_zero로 줄입니다."
         "apply eq_zero_of_vadd_self, rw [← g_add], rw [vadd_zero], rfl"
  theorem g_zero : g 0 = 0 := by
    apply eq_zero_of_vadd_self
    rw [← g_add]
    rw [vadd_zero]
    rfl

Stage "linmap.13" "이어 보내기" theorem par: 3
  teaches: "이어 보내기: f로 보낸 뒤 g로 보낸다. 이것도 합을 합으로 보낸다"
  hints: "g (f v)는 v를 f로 보내고 그 결과를 다시 g로 보낸 것입니다. 선형사상 둘을 이어도 선형사상입니다. 안쪽부터 풀어 가세요."
         "f_add로 안쪽을 f u + f v로 나누면 g (f u + f v)가 되고, g_add가 바깥을 나눕니다."
         "rw [f_add], rw [g_add], rfl"
  no_card
  theorem comp_add (u v : V) : g (f (u + v)) = g (f u) + g (f v) := by
    rw [f_add]
    rw [g_add]
    rfl

Stage "linmap.14" "연습: 이어 보내도 영벡터로" practice par: 3
  teaches: "f의 핵은 이어 보낸 사상의 핵에도 들어 있다"
  hints: "f가 영벡터로 보낸 벡터는 g로 더 보내도 영벡터입니다."
         "h로 f v를 0으로 바꾸고 g_zero를 씁니다."
         "rw [h], rw [g_zero], rfl"
  no_card
  theorem comp_ker (v : V) (h : f v = 0) : g (f v) = 0 := by
    rw [h]
    rw [g_zero]
    rfl

Stage "linmap.15" "늘어나기만 하는 벡터" theorem par: 5
  teaches: "고유벡터: f가 방향은 그대로 두고 a배로 늘이기만 하는 벡터"
  hints: "f v = a * v인 벡터 v를 f의 고유벡터라고 하고, a를 고윳값이라고 합니다. f가 v의 방향은 건드리지 않고 길이만 a배 한다는 뜻입니다. 같은 배로 늘어나는 두 벡터를 더한 것도 같은 배로 늘어남을 보이세요."
         "f_add로 나누고 h1, h2로 a * u + a * v를 만듭니다. 오른쪽은 smul_add로 풀면 같은 식이 됩니다."
         "rw [f_add], rw [h1], rw [h2], rw [smul_add], rfl"
  no_card
  theorem eigen_add (a : R) (u v : V) (h1 : f u = a * u) (h2 : f v = a * v) : f (u + v) = a * (u + v) := by
    rw [f_add]
    rw [h1]
    rw [h2]
    rw [smul_add]
    rfl

Stage "linmap.16" "연습: 두 번 보내면" practice par: 5
  teaches: "고유벡터에 f를 두 번 쓰면 a * a배"
  hints: "a배로 늘어나는 벡터에 f를 두 번 쓰면 a * a배가 됩니다."
         "h로 안쪽의 f v를 a * v로 바꾸면 f (a * v)입니다. f_smul로 a * f v를 만들고 h를 한 번 더 쓰면 a * (a * v)입니다. 오른쪽을 mul_smul로 풀면 같아집니다."
         "rw [h], rw [f_smul], rw [h], rw [mul_smul], rfl"
  no_card
  theorem eigen_sq (a : R) (v : V) (h : f v = a * v) : f (f v) = a * a * v := by
    rw [h]
    rw [f_smul]
    rw [h]
    rw [mul_smul]
    rfl

Stage "linmap.17" "늘어나는 배가 둘이면" theorem par: 5
  teaches: "한 벡터가 a배로도 b배로도 늘어난다면"
  hints: "같은 벡터가 f로 a배도 되고 b배도 된다고 합시다. 그러면 a * v와 b * v가 같은 벡터이니, 그 차 (a - b) * v는 영벡터입니다."
         "sub_smul로 a * v - b * v = 0으로 풉니다. h1을 거꾸로 써서 a * v를 f v로, h2를 거꾸로 써서 b * v를 f v로 바꾸면 vsub_self가 닫습니다."
         "rw [sub_smul], rw [← h1], rw [← h2], rw [vsub_self], rfl"
  no_card
  theorem eigen_two (a b : R) (v : V) (h1 : f v = a * v) (h2 : f v = b * v) : (a - b) * v = 0 := by
    rw [sub_smul]
    rw [← h1]
    rw [← h2]
    rw [vsub_self]
    rfl

Stage "linmap.18" "두 번 해도 같은 사상" theorem par: 4
  teaches: "사영: 두 번 해도 한 번 한 것과 같은 사상"
  hints: "그림자의 그림자는 그림자 그대로입니다. 이렇게 f (f w) = f w인 사상을 사영이라고 합니다. 가정 hp가 그 말입니다. 사영에서는 벡터에서 제 그림자를 뺀 것 v - f v가 핵에 있습니다."
         "f_sub로 f v - f (f v)로 나누고, hp로 f (f v)를 f v로 바꾸면 vsub_self가 닫습니다."
         "rw [f_sub], rw [hp], rw [vsub_self], rfl"
  no_card
  theorem proj_ker (v : V) (hp : ∀ w : V, f (f w) = f w) : f (v - f v) = 0 := by
    rw [f_sub]
    rw [hp]
    rw [vsub_self]
    rfl

Stage "linmap.19" "보스: 두 번 하면 사라지는 사상" boss par: 8
  teaches: "f를 두 번 하면 영벡터일 때, \"더하기 f\"는 \"빼기 f\"로 되돌려진다"
  hints: "가정 hn은 f를 두 번 쓰면 무엇이든 영벡터가 된다고 말합니다. 그런 f로 벡터 v를 v + f v로 옮겼다고 합시다. 옮긴 벡터에서 그것의 f를 빼면 처음의 v로 돌아옵니다. 수에서 (1 + x)(1 - x) = 1 - x * x인 것과 같은 일입니다."
         "f_add로 f (v + f v)를 f v + f (f v)로 나누고, hn과 vadd_zero로 f v만 남깁니다. 남은 v + f v - f v = v는 vsub_def로 풀고, vadd_assoc로 f v + -f v를 묶어 vadd_neg와 vadd_zero로 지웁니다."
         "rw [f_add], rw [hn], rw [vadd_zero], rw [vsub_def], rw [vadd_assoc], rw [vadd_neg], rw [vadd_zero], rfl"
  no_card
  theorem nilpotent_inv (v : V) (hn : ∀ w : V, f (f w) = 0) : v + f v - f (v + f v) = v := by
    rw [f_add]
    rw [hn]
    rw [vadd_zero]
    rw [vsub_def]
    rw [vadd_assoc]
    rw [vadd_neg]
    rw [vadd_zero]
    rfl

Stage "linmap.c1" "도전: 두 번 하면 제자리" challenge par: 4 difficulty: 1
  teaches: "두 번 하면 제자리인 사상에서, v + f v는 움직이지 않는다"
  hints: "거울에 비추기처럼 두 번 하면 제자리로 돌아오는 사상이 있습니다(hi). 그런 f는 v + f v를 제자리에 둡니다."
         "f_add로 f v + f (f v)로 나누고 hi로 f (f v)를 v로 바꾸면 f v + v입니다. vadd_comm으로 뒤집습니다."
         "rw [f_add], rw [hi], rw [vadd_comm], rfl"
  no_card
  theorem invol_fixed (v : V) (hi : ∀ w : V, f (f w) = w) : f (v + f v) = v + f v := by
    rw [f_add]
    rw [hi]
    rw [vadd_comm]
    rfl

Stage "linmap.c2" "도전: 바꿔도 되는 두 사상" challenge par: 4 difficulty: 2
  teaches: "f와 g가 바꿔도 되는 사이면, g는 f의 고유벡터를 고유벡터로 보낸다"
  hints: "가정 hc는 f와 g를 어느 순서로 이어도 같다고 말합니다. v가 f로 a배 늘어나는 벡터라면 g v도 f로 a배 늘어납니다."
         "hc로 f (g v)를 g (f v)로 바꾸고, h로 f v를 a * v로 바꿉니다. g_smul이 a를 밖으로 꺼냅니다."
         "rw [hc], rw [h], rw [g_smul], rfl"
  no_card
  theorem comm_eigen (a : R) (v : V) (hc : ∀ w : V, f (g w) = g (f w)) (h : f v = a * v) : f (g v) = a * g v := by
    rw [hc]
    rw [h]
    rw [g_smul]
    rfl

Stage "linmap.c3" "도전: 되돌리는 사상이 있으면" challenge par: 5 difficulty: 2
  teaches: "되돌리는 사상이 있으면 f는 서로 다른 벡터를 서로 다른 곳으로 보낸다"
  hints: "가정 hl은 f로 보낸 것을 g가 제자리로 되돌린다고 말합니다. 그러면 f가 같은 곳으로 보낸 두 벡터는 같은 벡터입니다. hl을 u에 대해 꺼내 보세요."
         "have h2 := hl u로 g (f u) = u를 꺼냅니다. h로 f u를 f v로 바꾸면 g (f v) = u이고, hl로 왼쪽을 v로 줄이면 h2가 v = u입니다. h2로 목표의 v를 u로 바꾸면 끝납니다."
         "have h2 := hl u, rw [h] at h2, rw [hl] at h2, rw [h2], rfl"
  no_card
  theorem inj_of_left_inv (u v : V) (hl : ∀ w : V, g (f w) = w) (h : f u = f v) : u = v := by
    have h2 := hl u
    rw [h] at h2
    rw [hl] at h2
    rw [h2]
    rfl

Stage "linmap.c4" "도전: 배가 다르면 함께 늘어나는 벡터는 영벡터뿐" challenge par: 9 difficulty: 3
  teaches: "고윳값이 다르면 고유벡터도 다르다. 차이로 \"나눌\" 수 있을 때"
  hints: "한 벡터가 f로 a배도 되고 b배도 된다면 (a - b) * v = 0입니다(17번). 여기서 v = 0이라고 하려면 a - b로 나눠야 하는데, 환에서는 나눌 수 없습니다. 그래서 가정 hc가 a - b에 곱해 1이 되는 짝 c를 줍니다. v는 1 * v이고, 1은 c * (a - b)입니다."
         "one_smul v를 거꾸로 써서 목표를 1 * v = 0으로 만들고, hc를 거꾸로 써서 c * (a - b) * v로 바꿉니다. mul_smul로 c * ((a - b) * v)로 풀고 sub_smul로 안쪽을 a * v - b * v로 나눕니다. h1과 h2를 거꾸로 써서 둘 다 f v로 바꾸면 vsub_self와 smul_zero가 닫습니다."
         "rw [← one_smul v], rw [← hc], rw [mul_smul], rw [sub_smul], rw [← h1], rw [← h2], rw [vsub_self], rw [smul_zero], rfl"
  no_card
  theorem eigen_distinct (a b c : R) (v : V) (h1 : f v = a * v) (h2 : f v = b * v) (hc : c * (a - b) = 1) : v = 0 := by
    rw [← one_smul v]
    rw [← hc]
    rw [mul_smul]
    rw [sub_smul]
    rw [← h1]
    rw [← h2]
    rw [vsub_self]
    rw [smul_zero]
    rfl

end Rng

namespace Garden

def World.vec : WorldData where
  id := "vec"
  name := "벡터"
  requires := List.cons "expand.11" List.nil
  tree := "linear"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" List.nil
  stages := List.cons Stage.«vec.1» <|
    List.cons Stage.«vec.2» <|
    List.cons Stage.«vec.3» <|
    List.cons Stage.«vec.4» <|
    List.cons Stage.«vec.negl» <|
    List.cons Stage.«vec.undo» <|
    List.cons Stage.«vec.cancel» <|
    List.cons Stage.«vec.self» <|
    List.cons Stage.«vec.5» <|
    List.cons Stage.«vec.6» <|
    List.cons Stage.«vec.opp» <|
    List.cons Stage.«vec.7» <|
    List.cons Stage.«vec.8» <|
    List.cons Stage.«vec.9» <|
    List.cons Stage.«vec.10» <|
    List.cons Stage.«vec.11» <|
    List.cons Stage.«vec.12» <|
    List.cons Stage.«vec.13» <|
    List.cons Stage.«vec.14» <|
    List.cons Stage.«vec.same» <|
    List.cons Stage.«vec.15» <|
    List.cons Stage.«vec.16» <|
    List.cons Stage.«vec.17» <|
    List.cons Stage.«vec.c1» <|
    List.cons Stage.«vec.c2» <|
    List.cons Stage.«vec.c3» <|
    List.cons Stage.«vec.c4» List.nil

def World.linmap : WorldData where
  id := "linmap"
  name := "선형사상"
  requires := List.cons "vec.17" List.nil
  tree := "linear"
  ns := "Rng"
  carrier := "Rng.R"
  useNums := List.cons "0" <| List.cons "1" List.nil
  useOps := List.cons "+" <| List.cons "-" <| List.cons "*" List.nil
  stages := List.cons Stage.«linmap.1» <|
    List.cons Stage.«linmap.2» <|
    List.cons Stage.«linmap.3» <|
    List.cons Stage.«linmap.4» <|
    List.cons Stage.«linmap.5» <|
    List.cons Stage.«linmap.6» <|
    List.cons Stage.«linmap.7» <|
    List.cons Stage.«linmap.8» <|
    List.cons Stage.«linmap.9» <|
    List.cons Stage.«linmap.10» <|
    List.cons Stage.«linmap.11» <|
    List.cons Stage.«linmap.12» <|
    List.cons Stage.«linmap.13» <|
    List.cons Stage.«linmap.14» <|
    List.cons Stage.«linmap.15» <|
    List.cons Stage.«linmap.16» <|
    List.cons Stage.«linmap.17» <|
    List.cons Stage.«linmap.18» <|
    List.cons Stage.«linmap.19» <|
    List.cons Stage.«linmap.c1» <|
    List.cons Stage.«linmap.c2» <|
    List.cons Stage.«linmap.c3» <|
    List.cons Stage.«linmap.c4» List.nil

end Garden
