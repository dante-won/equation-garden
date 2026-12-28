# 엔진으로 한 레벨 점검 (가정을 다루는 판)

`tools/engine_audit.py` 가 만든 파일이다. contentVersion `4088af8d4980ea30`, Lean 4.33.0.

`level_audit.py` 의 Python 모델에는 `exact`, `intro`, `apply`, `rw … at` 이 없어서, 이 판들은 게임 서버에 직접 물어 가며 탐색했다. 수 목록은 `applicableCards` 의 `all:true` 가 주는 것이고(자리 고르기와 손으로 친 줄은 빠진다), 모든 수는 서버가 실제로 실행했다.

## 한눈에

| 판 | 이름 | 기준 수 | 가장 짧은 풀이 | 가장 짧은 풀이의 수 | 본 자리 | 첫 장만 누르는 봇 | 끝 장만 누르는 봇 | 「정돈」이 닫는 목표 |
| --- | --- | ---: | ---: | ---: | ---: | --- | --- | --- |
| implication.1 | 이미 가진 것 | 1 | 1 | 1 | 10 | 못 끝냄 | 기준 수 안에 끝냄 | 없음 |
| implication.2 | 가정을 다듬기 | 2 | 2 | 1 | 66 | 기준 수 안에 끝냄 | 못 끝냄 | 없음 |
| implication.chain | 연습: 가정끼리 잇기 | 2 | 2 | 4 | 64 | 기준 수 안에 끝냄 | 기준 수 안에 끝냄 | 없음 |
| implication.3 | 화살표 받기 | 3 | 3 | 2 | 511 | 기준 수 안에 끝냄 | 못 끝냄 | 없음 |
| implication.4 | 다음 수 벗기기 | 2 | 2 | 4 | 52 | 기준 수 안에 끝냄 | 못 끝냄 | 없음 |
| implication.sub_one | 연습: 양쪽에서 1 덜기 | 4 | 4 | 13 | 5726 | 못 끝냄 | 못 끝냄 | 없음 |
| implication.5 | 방정식 풀기 | 4 | 4 | 38 | 4805 | 못 끝냄 | 못 끝냄 | 없음 |
| implication.6 | 숲길 | 3 | 3 | 8 | 14037 | 기준 수 안에 끝냄 | 못 끝냄 | 없음 |
| implication.7 | 막다른 길 | 3 | 3 | 8 | 39733 | 기준 수 안에 끝냄 | 못 끝냄 | 없음 |
| implication.8 | 0은 1이 아니다 | 4 | 2 | 1 | 2273 | 기준 수 안에 끝냄 | 기준 수 안에 끝냄 | 없음 |
| implication.9 | 보스: 자기 다음 수와는 다르다 | 6 | 6 | 2 | 42691 | 끝냈지만 기준 수 넘김 | 못 끝냄 | 없음 |

## 기준 수보다 짧은 풀이

- **implication.8 0은 1이 아니다**: 기준 수 4, 가장 짧은 풀이 2수: `rw [one_eq_succ_zero]`, `apply zero_ne_succ`

## 판별

### implication.1 이미 가진 것 (기준 수 1)

처음 화면: `h1 : a = b, h2 : a + b = c ⊢ a + b = c`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h1 : a = b, h2 : a + b = c ⊢ a + b = c` | `exact h2` | 10 | 2 | 1: `exact h2` |

- 첫 장만 누르는 봇: 못 끝냄 (`rw [add_comm]`, `rw [add_comm]`, `rw [add_comm]`, `rw [add_comm]`)
- 끝 장만 누르는 봇: 기준 수 안에 끝냄 (`exact h2`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 2951가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.2 가정을 다듬기 (기준 수 2)

처음 화면: `h : a + 0 = b ⊢ a = b`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h : a + 0 = b ⊢ a = b` | `rw [add_zero] at h` | 8 | 2 | 1: `rw [add_zero] at h` |
| 2 | `h : a = b ⊢ a = b` | `exact h` | 5 | 1 | 1: `exact h` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`rw [add_zero] at h`, `exact h`)
- 끝 장만 누르는 봇: 못 끝냄 (`rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 5902가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.chain 연습: 가정끼리 잇기 (기준 수 2)

처음 화면: `h1 : a = b, h2 : b = c ⊢ a = c`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h1 : a = b, h2 : b = c ⊢ a = c` | `rw [h1]` | 7 | 1 | 4: `rw [h2] at h1`, `rw [← h1] at h2`, `rw [h1]`, `rw [← h2]` |
| 2 | `h1 : a = b, h2 : b = c ⊢ b = c` | `exact h2` | 9 | 2 | 1: `exact h2` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`rw [h2] at h1`, `exact h1`)
- 끝 장만 누르는 봇: 기준 수 안에 끝냄 (`rw [h2] at h1`, `exact h1`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 5902가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.3 화살표 받기 (기준 수 3)

처음 화면: `⊢ a = b → a + 0 = b`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `⊢ a = b → a + 0 = b` | `intro` | 8 | 3 | 2: `intro`, `rw [add_zero]` |
| 2 | `h : a = b ⊢ a + 0 = b` | `rw [add_zero]` | 9 | 2 | 1: `rw [add_zero]` |
| 3 | `h : a = b ⊢ a = b` | `exact h` | 5 | 1 | 1: `exact h` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`rw [add_zero]`, `intro`, `exact h`)
- 끝 장만 누르는 봇: 못 끝냄 (`intro`, `rw [add_comm]`, `rw [add_comm]`, `rw [add_comm]`, `rw [add_comm]`, `rw [add_comm]`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 8853가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.4 다음 수 벗기기 (기준 수 2)

처음 화면: `h : succ a = succ b ⊢ a = b`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h : succ a = succ b ⊢ a = b` | `apply succ_inj at h` | 6 | 2 | 2: `apply succ_inj`, `apply succ_inj at h` |
| 2 | `h : a = b ⊢ a = b` | `exact h` | 7 | 3 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`apply succ_inj`, `exact h`)
- 끝 장만 누르는 봇: 못 끝냄 (`apply succ_inj at h`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 5902가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.sub_one 연습: 양쪽에서 1 덜기 (기준 수 4)

처음 화면: `h : a + 1 = b + 1 ⊢ a = b`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h : a + 1 = b + 1 ⊢ a = b` | `rw [add_one] at h` | 7 | 4 | 2: `apply succ_inj`, `rw [add_one] at h` |
| 2 | `h : succ a = b + 1 ⊢ a = b` | `rw [add_one] at h` | 9 | 4 | 2: `apply succ_inj`, `rw [add_one] at h` |
| 3 | `h : succ a = succ b ⊢ a = b` | `apply succ_inj at h` | 6 | 2 | 2: `apply succ_inj`, `apply succ_inj at h` |
| 4 | `h : a = b ⊢ a = b` | `exact h` | 7 | 3 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 못 끝냄 (`apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`)
- 끝 장만 누르는 봇: 못 끝냄 (`rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 11804가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.5 방정식 풀기 (기준 수 4)

처음 화면: `h : x + 1 = 2 ⊢ x = 1`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h : x + 1 = 2 ⊢ x = 1` | `rw [two_eq_succ_one] at h` | 8 | 6 | 3: `apply succ_inj`, `rw [two_eq_succ_one] at h`, `rw [add_one] at h` |
| 2 | `h : x + 1 = succ 1 ⊢ x = 1` | `rw [add_one] at h` | 10 | 5 | 2: `apply succ_inj`, `rw [add_one] at h` |
| 3 | `h : succ x = succ 1 ⊢ x = 1` | `apply succ_inj at h` | 8 | 4 | 2: `apply succ_inj`, `apply succ_inj at h` |
| 4 | `h : x = 1 ⊢ x = 1` | `exact h` | 8 | 5 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 못 끝냄 (`rw [one_eq_succ_zero]`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`)
- 끝 장만 누르는 봇: 못 끝냄 (`rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`, `rw [add_comm] at h`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 11804가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.6 숲길 (기준 수 3)

처음 화면: `h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : a = 0 ⊢ c = 0`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : a = 0 ⊢ c = 0` | `apply h1 at h` | 26 | 5 | 2: `apply h2`, `apply h1 at h` |
| 2 | `h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : b = 0 ⊢ c = 0` | `apply h2 at h` | 28 | 7 | 2: `apply h2`, `apply h2 at h` |
| 3 | `h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : c = 0 ⊢ c = 0` | `exact h` | 29 | 7 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`apply h2`, `apply h1`, `exact h`)
- 끝 장만 누르는 봇: 못 끝냄 (`rw [h1] at h2`, `rw [h] at h1`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 8853가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.7 막다른 길 (기준 수 3)

처음 화면: `h1 : a = 0 → b = 0, h2 : a = 0 → c = 0, h3 : c = 0 → d = 0, h : a = 0 ⊢ d = 0`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `h1 : a = 0 → b = 0, h2 : a = 0 → c = 0, h3 : c = 0 → d = 0, h : a = 0 ⊢ d = 0` | `apply h3` | 38 | 7 | 2: `apply h3`, `apply h2 at h` |
| 2 | `h1 : a = 0 → b = 0, h2 : a = 0 → c = 0, h3 : c = 0 → d = 0, h : a = 0 ⊢ c = 0` | `apply h2` | 38 | 7 | 2: `apply h2`, `apply h2 at h` |
| 3 | `h1 : a = 0 → b = 0, h2 : a = 0 → c = 0, h3 : c = 0 → d = 0, h : a = 0 ⊢ a = 0` | `exact h` | 39 | 8 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`apply h3`, `apply h2`, `exact h`)
- 끝 장만 누르는 봇: 못 끝냄 (`rw [h2] at h3`, `rw [h] at h2`, `rw [h] at h1`, `apply succ_inj`, `apply succ_inj`, `apply succ_inj`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 8853가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.8 0은 1이 아니다 (기준 수 4)

처음 화면: `⊢ 0 ≠ 1`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `⊢ 0 ≠ 1` | `intro` | 4 | 2 | 4: `intro`, `rw [one_eq_succ_zero]`, `rw [← mul_zero]`, `rw [← zero_mul]` |
| 2 | `h : 0 = 1 ⊢ False` | `rw [one_eq_succ_zero] at h` | 3 | 1 | 1: `rw [one_eq_succ_zero] at h` |
| 3 | `h : 0 = succ 0 ⊢ False` | `apply zero_ne_succ at h` | 6 | 1 | 1: `apply zero_ne_succ at h` |
| 4 | `h : False ⊢ False` | `exact h` | 2 | 2 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 기준 수 안에 끝냄 (`rw [one_eq_succ_zero]`, `intro`, `apply zero_ne_succ at h`, `exact h`)
- 끝 장만 누르는 봇: 기준 수 안에 끝냄 (`intro`, `rw [one_eq_succ_zero] at h`, `apply zero_ne_succ at h`, `apply h`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 11804가지를 걸어 봤고, 목표를 닫는 것은 없다.

### implication.9 보스: 자기 다음 수와는 다르다 (기준 수 6)

처음 화면: `⊢ a ≠ succ a`

| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `⊢ a ≠ succ a` | `induction a` | 4 | 1 | 1: `induction a` |
| 2 | `⊢ 0 ≠ succ 0` | `apply zero_ne_succ` | 7 | 2 | 1: `apply zero_ne_succ` |
| 3 | `ih : k ≠ succ k ⊢ succ k ≠ succ (succ k)` | `intro` | 6 | 1 | 1: `intro` |
| 4 | `ih : k ≠ succ k, h : succ k = succ (succ k) ⊢ False` | `apply succ_inj at h` | 7 | 2 | 1: `apply succ_inj at h` |
| 5 | `ih : k ≠ succ k, h : k = succ k ⊢ False` | `apply ih at h` | 8 | 2 | 1: `apply ih at h` |
| 6 | `ih : k ≠ succ k, h : False ⊢ False` | `exact h` | 5 | 2 | 2: `exact h`, `apply h` |

- 첫 장만 누르는 봇: 끝냈지만 기준 수 넘김 (`intro`, `induction a`, `apply zero_ne_succ at h`, `exact h`, `apply ih`, `apply succ_inj`, `exact h`)
- 끝 장만 누르는 봇: 못 끝냄 (`intro`, `induction a`, `apply zero_ne_succ at h`, `apply h`, `rw [h] at ih`, `rw [h] at ih`, `rw [h] at ih`, `rw [h] at ih`, `rw [h] at ih`)
- 「정돈」: 모범 풀이의 모든 자리에서 장착 17706가지를 걸어 봤고, 목표를 닫는 것은 없다.

## 다시 만들기

```sh
cd lean-exp2/garden
python3 tools/engine_audit.py -- .lake/build/bin/garden-repl
```
