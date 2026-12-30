# 선형대수 나무

2026-12-30 에 만들었다. 정원의 다섯째 나무이고 월드가 둘이다: "벡터"(`vec`, 27판), "선형사상"(`linmap`, 23판).
Mathlib 는 쓰지 않는다. 벡터 공간을 직접 정의했고, 엔진에는 새 택틱을 더하지 않았다.

## 1. 대수 나무와의 관계

벡터를 늘이는 수는 대수 나무의 환(`Rng.R`)이다. 그래서 이 나무는 대수 나무와 손패를 함께 쓴다(`hand := "algebra"`, [소수 나무](PRIME-TREE-DESIGN.md) 2절의 방식).
환의 카드(`add_zero`, `add_neg`, `mul_comm`, `sub_def`, `neg_neg`)를 그대로 들고 들어오고, 여기서 얻은 카드도 환의 판에서 보인다.
여는 조건은 "펴고 묶기" 보스(`expand.11`)다. 이 판까지 오면 환의 덧셈과 곱셈 카드, `mul_comm` 이 보장된다. 판은 그 카드만 쓴다.

환 위의 벡터 공간(가군)이므로 나눗셈이 없다. "a * v = 0 이면 v = 0" 같은 것은 참이 아니고, 곱해서 1 이 되는 짝이 가정으로 있을 때만 된다(도전 판 둘이 이 생각을 쓴다).

## 2. 벡터를 적는 방법

```lean
structure Garden.VecData where   -- 환 R 위의 가군과 그 위의 선형사상 둘
  carrier : Type
  add : carrier → carrier → carrier
  neg : carrier → carrier
  zero : carrier
  smul : Rng.R → carrier → carrier
  f : carrier → carrier
  g : carrier → carrier
  -- 규칙들
```

`Rng.V` 가 벡터의 종류다. `opaque vecModel` 에서 꺼내므로 판 안에서는 규칙 카드 말고는 아무것도 알 수 없다(모델은 `Unit` 으로 있음만 보인다).

| 적는 것 | 뜻 | 카드 |
| --- | --- | --- |
| `u + v`, `-v`, `0`, `u - v` | 벡터의 덧셈, 반대 벡터, 영벡터, 뺄셈 | `vadd_assoc`, `vadd_comm`, `vadd_zero`, `vadd_neg`, `vsub_def` |
| `a * v` | 수 `a` 로 벡터 `v` 를 늘인다(`HMul R V V`). 언제나 수가 앞이다 | `smul_add`, `add_smul`, `mul_smul`, `one_smul` |
| `f v`, `g v` | 선형사상 | `f_add`, `f_smul`, `g_add`, `g_smul` |

벡터의 덧셈 카드는 이름 앞에 `v` 를 붙였다. 환의 `add_comm` 과 이름이 겹치면 손패에서 둘을 가릴 수 없기 때문이다.
스칼라배의 카드는 Mathlib 의 이름(`smul_add`, `add_smul`)을 따랐다. 기호는 `•` 대신 `*` 를 썼다: 자판에 없는 기호를 더하지 않아도 되고, 종류(수인지 벡터인지)는 글자로 구별된다(`a b c` 는 수, `u v w` 는 벡터).

앱에서는 `V` 를 수의 종류로 친다(`NUMBER_TYPES`). 목표 판의 "대상" 줄에는 "벡터"로 적힌다. `f`, `g` 는 함수 글자다(`ExprText`, `Drawer`).

## 3. 판에서 얻는 여섯 장

```lean
theorem vneg_vadd (v : V) : -v + v = 0
theorem vneg_vadd_cancel_left (u v : V) : -u + (u + v) = v
theorem vadd_left_cancel (u v w : V) (h : u + v = u + w) : v = w
theorem eq_zero_of_vadd_self (v : V) (h : v + v = v) : v = 0
theorem eq_vneg_of_vadd_eq_zero (u v : V) (h : u + v = 0) : v = -u
theorem eq_of_vsub_eq_zero (u v : V) (h : u - v = 0) : u = v
```

처음에는 아래 셋을 증명 없이 건넸다. 환의 월드에서 이미 증명해 본 것(`eq_zero_of_add_self` 들)과 증명이 같다는 까닭이었다.
규칙 카드는 공리와 정의만 주고 정리는 판에서 얻게 한다는 기준(2026-12-30)에 맞춰 여섯 장 모두 판의 보상으로 바꿨다(`vec.negl`, `vec.undo`, `vec.cancel`, `vec.self`, `vec.opp`, `vec.same`). 저마다 쓰이는 판 바로 앞에 놓았다.
"영벡터인가"를 "자기를 더해도 그대로인가"로, "반대 벡터인가"를 "더해서 영벡터인가"로 바꾸는 길이 이 나무의 주된 도구다.

## 4. 판 목록

### 벡터 (`vec`, 23판과 도전 4판)

아래 표의 번호는 처음 만든 열일곱 판의 것이다. 위의 여섯 판은 번호 없이 이름으로 끼어 있다(판 id 는 바꾸지 않는다).

| 판 | 내용 |
| --- | --- |
| 1\~3 | 덧셈의 규칙, 괄호와 순서, 뺄셈(`vsub_self`) |
| 4\~6 | 늘이기: 두 배, `0 * v = 0`, `a * 0 = 0` |
| 7\~10 | 부호: `-a * v = -(a * v)`, `-1 * v = -v`, `a * -v = -(a * v)`, 연습 |
| 11\~12 | 늘이는 순서(`mul_smul`, `mul_comm`) |
| 13\~16 | 뺄셈과 늘이기(`smul_sub`, `sub_smul`), 차가 0배면 같은 배와 그 역 |
| 17 (보스) | `-(u + v) = -u + -v`. 반대 벡터를 -1배로 보면 분배 한 번으로 끝난다 |
| 도전 1\~4 | 두 배가 같으면, 반대의 반대(`-1 * -1` 을 돌아가기), 두 배도 세 배도 영벡터면, 되돌릴 수 있는 배 |

### 선형사상 (`linmap`, 19판과 도전 4판)

| 판 | 내용 |
| --- | --- |
| 1\~5 | `f` 의 두 규칙에서 `f 0 = 0`, `f (-v) = -f v`, 일차결합, `f (u - v)` |
| 6\~11 | 핵: 더해도 늘여도 핵, 같은 곳으로 가는 둘의 차, "핵이 영벡터뿐이면 단사"와 그 역 |
| 12\~14 | 둘째 사상 `g` 와 합성 |
| 15\~17 | 고유벡터: 같은 배로 늘어나는 둘의 합, 두 번 보내기, 배가 둘이면 |
| 18 | 사영(`f (f w) = f w`): `v - f v` 는 핵에 든다 |
| 19 (보스) | 멱영(`f (f w) = 0`): `v + f v` 로 옮긴 것을 `- f` 로 되돌린다 |
| 도전 1\~4 | 대합의 고정 벡터, 바꿔도 되는 두 사상과 고유벡터, 왼쪽 역이 있으면 단사, 고윳값이 다르면 고유벡터도 다르다 |

난이도는 길이보다 생각으로 올렸다. 도전 판의 기준 수는 4\~9 이고, 어려운 것은 "무엇으로 볼 것인가"다(1 을 `a * b` 로, 반대 벡터를 -1배로, 0 을 `f 0` 으로).
새 말이 처음 나오는 판에서 개념 팁이 뜬다: 벡터(`vec.1`), 선형사상(`linmap.1`), 핵(`linmap.6`), 고유벡터(`linmap.15`).

## 5. 고친 곳

| 곳 | 한 것 |
| --- | --- |
| `Garden/World/Linear.lean` | 정의와 규칙, 판 50개 |
| `Garden/Content.lean` | 월드 둘, 나무 `linear`(`hand := "algebra"`) |
| `Garden/Server/Rules.lean` | 쓸 수 있는 상수에 벡터의 것을 더했다. 온실 문장이 속하는 이름공간을 고를 때 `V` 도 환으로 친다 |
| `Garden/Catalog.lean` | 카드 설명 32장 |
| `Garden/World/Expand.lean` | 보스가 `vec` 를 연다 |
| 앱 | `NUMBER_TYPES` 에 `V`, 나무 자리(`TreeLayout.LINEAR`)와 잎 색, 팁 넷, 문구 |

## 6. 이어 갈 주제

기저와 차원은 유한 합을 적을 방법이 있어야 한다(리스트나 `Fin`). 지금 엔진으로 이을 수 있는 것은 부분공간(집합 월드의 `∈` 와 함께), 2×2 행렬(성분 넷을 수로 적기), 내적이다.
