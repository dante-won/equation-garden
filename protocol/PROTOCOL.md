# Kotlin–Lean 프로토콜 v1

앱(Kotlin)과 Lean 게임 서버가 주고받는 JSON 줄의 모양을 고정한 문서입니다. 2단계(앱 기반과 프로토콜 고정)에서 정했고, 4단계(Lean 게임 서버)에서 서버 `lean-exp2/garden/Garden/Server.lean` 이 이 문서대로 구현됐습니다. `golden/recorded/` 의 파일은 모두 그 서버의 실제 출력이고, `tools/record_golden.py --check` 가 서버가 같은 줄을 다시 내는지 확인합니다.

2단계에서 손으로 써 두었던 예(`golden/designed/`)는 4단계에서 실제 출력으로 다시 녹화해 `golden/recorded/06-game-rules` 가 됐습니다. 필드의 이름과 모양은 그대로이고, 달라진 값은 [4단계에서 정해진 것](#4단계에서-정해진-것)에 적었습니다.

Kotlin 쪽 정의는 `engine/api` 의 `Wire.kt`(DTO), `GardenProtocol.kt`(읽고 쓰기), `ProofEngine.kt`(인터페이스)입니다.

## 줄의 규칙

- 한 줄에 JSON 객체 하나. 요청 한 줄에 응답 한 줄이고, 서버는 한 번에 하나씩 순서대로 처리합니다.
- 서버는 뜨자마자 요청 없이 시작 줄 하나를 먼저 보냅니다.
- 서버의 stdout 에는 프로토콜 줄만 나옵니다. 로그는 stderr 입니다.
- **기준형**: 객체의 키는 사전순, 공백 없음, ASCII 가 아닌 글자는 그대로 씁니다. Lean 의 `Json.compress` 가 내는 모양입니다. Kotlin 은 `CanonicalJson.write` 로 같은 모양을 씁니다. 읽는 쪽은 키 순서에 기대면 안 됩니다.
- 모든 응답에는 요청의 `id` 와, 서버 안에서 걸린 시간 `us`(마이크로초)가 있습니다. 요청을 JSON 으로 읽지 못하면 `id` 는 `null` 입니다.
- 성공은 `"ok":true`, 실패는 `"ok":false` 와 `error` 입니다.
- 선택 필드는 없을 때 키 자체를 쓰지 않습니다(`null` 을 쓰지 않습니다).
- 서버는 모르는 필드를 무시합니다. 앱도 모르는 필드를 무시합니다. 그래서 필드를 더하는 것은 버전을 올리지 않고, 있던 필드의 뜻이나 모양을 바꿀 때만 `protocol` 을 올립니다.

## 시작 줄

```
{"constants":4539,"event":"ready","lean":"4.33.0","us":8335}
{"event":"fatal","message":"…"}
```

`ready` 의 `us` 는 환경을 올리는 데 걸린 시간, `constants` 는 올라온 상수 수입니다. `fatal` 뒤에 서버는 끝납니다.

## 게임 요청 6종

### 1. start

콘텐츠 버전을 맞추고, 저장된 커스텀 정리를 만든 순서대로 다시 등록합니다. 다른 게임 요청보다 먼저 한 번 보냅니다.

```
→ {"cmd":"start","contentVersion":"0b27439ada6cf26f","customTheorems":[{"name":"Garden.Custom.«내_덧셈_마법»","script":["rw [add_comm]"],"statement":"∀ (a b : MyNat), a + b = b + a"}],"id":0}
← {"contentVersion":"0b27439ada6cf26f","failedTheorems":[],"id":0,"lean":"4.33.0","ok":true,"protocol":1,"us":0}
```

- `contentVersion` 이 서버의 콘텐츠와 다르면 `ok:false`(`other`)입니다. 앱은 그 경우 시작하지 않습니다. 서버는 자기 버전을 `--content-version` 인자, 없으면 데이터 묶음의 `MANIFEST.json` 에서 읽습니다. PC 의 `garden-repl` 은 콘텐츠에서 직접 계산합니다. 어느 쪽으로도 알 수 없으면 `start` 는 실패합니다.
- `start` 를 다시 보내면 커스텀 정리를 모두 지우고 앱에 실린 콘텐츠에서 다시 시작합니다. 이미 열려 있는 증명 상태는 그대로 남습니다.
- 다시 등록하지 못한 정리는 `failedTheorems` 에 `{"name","error"}` 로 옵니다. 나머지는 등록된 채로 계속합니다.
- `customTheorems` 는 없을 때도 빈 배열로 보냅니다.

### 2. openLevel

증명을 시작합니다. `theorem`(환경에 있는 정리의 전체 이름) 또는 `statement`(식 문자열) 중 하나를 줍니다. 스테이지는 `worlds.json` 의 `theorem` 을, 커스텀 정리는 `statement` 를 씁니다.

```
→ {"cmd":"openLevel","id":0,"theorem":"MyNat.zero_add"}
← {"done":false,"goals":[{"case":"","hyps":[{"name":"n","type":"MyNat"}],"target":"0 + n = n","tree":{…}}],"id":0,"ok":true,"stateId":0,"us":0}
```

스테이지(`theorem`)를 열면 서버는 정리에서 **이름이 붙은** 것만 가정으로 올립니다. `theorem t (a b : MyNat) (h : a = b) : …` 의 `a`, `b`, `h` 는 가정이 되고, 결론 쪽에 쓴 이름 없는 화살표(`… : a = b → a + 0 = b`)는 목표에 남습니다. 그 화살표는 플레이어가 `intro` 로 받습니다(함의 숲 3).

판이 앞의 몇 개만 올리라고 정해 둔 경우(`Stage` 의 `opens: 1`)에는 이름이 붙어 있어도 그 수만큼만 올리고 나머지는 목표에 `∀` 로 남습니다.
`np.sqrt_two` 가 `n` 만 올리고 `∀ (a b : MyNat), a ≤ n → …` 을 목표에 남깁니다. `induction n` 의 귀납 가정이 모든 `a`, `b` 에 대한 것이 되게 하려는 것입니다.
남은 글자는 플레이어가 `intro` 로 받습니다. 요청과 응답의 모양은 그대로이고, 몇 개를 올리는지는 서버가 콘텐츠에서 찾습니다(`Rules.withWorldOf`).

`statement` 는 `checkStatement` 와 같은 방식으로 읽습니다. 묶이지 않은 짧은 이름은 수로 보고 `∀` 로 묶으므로 `a + b = b + a` 를 그대로 보내도 됩니다. `p → q` 의 전제처럼 이름이 없는 가정에는 서버가 `h`, `h2`, `h3` … 을 붙입니다.

선택 필드:

| 필드 | 뜻 |
| --- | --- |
| `cards` | 보유 카드(Lean 상수 전체 이름). 주면 여기 없는 정리를 쓴 택틱이 `card_not_owned` 로 막힙니다. |
| `tactics` | 허용 택틱 이름. 주면 여기 없는 택틱이 `tactic_locked` 로 막힙니다. |
| `tidy` | 「정돈」에 장착한 카드. `simp only [...]` 는 이 목록 안의 카드만 받습니다. 빈 배열이면 `simp only` 가 `tactic_locked` 입니다. |

세 필드를 주지 않으면 서버는 그 검사를 하지 않습니다. 필드마다 따로이므로 `cards` 만 주면 카드만 검사합니다. 규칙은 이 `openLevel` 에서 나온 모든 상태에 이어집니다. 검사가 실제로 무엇을 막는지는 [규칙 검사](#규칙-검사)에 있습니다.

### 3. runTactic

`stateId` 의 **첫 목표**에 택틱 한 줄을 실행합니다. `stateId` 의 상태는 바뀌지 않고 새 `stateId` 가 돌아옵니다. 되돌리기는 예전 번호로 다시 요청하는 것입니다.

```
→ {"cmd":"runTactic","id":1,"stateId":0,"tactic":"induction n with | zero => ?_ | succ d ih => ?_"}
← {"done":false,"goals":[{"case":"zero","hyps":[],"target":"0 + 0 = 0"},{"case":"succ","hyps":[{"name":"d","type":"MyNat"},{"name":"ih","type":"0 + d = d"}],"target":"0 + succ d = succ d"}],"id":1,"ok":true,"stateId":1,"us":0}
```

목표가 다 닫히면 `done:true` 와 함께 커널 검사 결과가 옵니다.

```
← {"done":true,"goals":[],"id":4,"ok":true,"proofOk":true,"stateId":4,"us":0,"uses":["MyNat","MyNat.induction",…]}
← {"done":true,"goals":[],"id":7,"ok":true,"proofError":"the proof uses sorry","proofOk":false,"stateId":1,"us":0}
```

스테이지를 깬 것으로 치는 조건은 `done && proofOk` 입니다. `sorry` 는 `done:true` 이지만 `proofOk:false` 입니다. `uses` 는 증명 항에 들어간 상수입니다.

`rfl` 한 단어만 보내면 서버는 `with_reducible rfl` 로 실행합니다. 양변이 글자 그대로 같을 때만 통과합니다.

가정을 다루는 수(함의 숲)도 같은 요청으로 보냅니다. 서버가 받는 꼴은 다섯 가지이고, `exact` 와 `apply` 도 `with_reducible` 로 실행합니다.

| 줄 | 하는 일 |
| --- | --- |
| `exact h` | 가정이나 카드 `h` 가 목표와 똑같으면 그 목표를 닫습니다 |
| `rw [c] at h` | 목표가 아니라 가정 `h` 를 바꿔 씁니다. 택틱 카드 `at` 이 있어야 합니다 |
| `intro` | 목표 `P → Q` 의 `P` 를 가정으로 받습니다. 이름을 쓰지 않으면 `h` 가 되고, `h` 가 이미 화면에 있으면 `h`, `h2`, `h3`, … 가운데 가장 큰 번호의 다음이 됩니다. `¬P` 는 `P → False` 이므로 `intro` 로 받을 수 있습니다. `a ≠ b` 는 `a = b → False` 이므로 `intro` 로 받을 수 있습니다 |
| `apply c` | `c : P → Q` 로 목표 `Q` 를 `P` 로 바꿉니다. 화살표가 없는 `c` 가 목표와 같으면 닫습니다. 가정 `c : ¬P` 는 목표 `False` 를 `P` 로 바꿉니다 |
| `apply c at h` | `c : P → Q` 로 가정 `h : P` 를 `h : Q` 로 바꿉니다. 게임 패키지가 정의한 택틱입니다(`Garden/Tactic.lean`) |

소거 월드의 수는 둘입니다.

| 줄 | 하는 일 |
| --- | --- |
| `obtain h` | 가정 `h` 가 "어떤 수가 있다"(`a ≤ b` 는 `a + c = b` 인 `c` 가 있다)일 때 그 수를 꺼냅니다. `h` 는 사라지고 새 수와 등식이 생깁니다. 이름은 서버가 붙입니다: 화면에 없는 첫 글자(`c`, `d`, `e`, `f`, `g`, `p`, `q`, `r`, `s`, `t`)와 거기에 `h` 를 붙인 이름(`c` 와 `hc`). Lean 의 `obtain ⟨c, hc⟩ := h` 는 읽지 않습니다(`parse`). 꺼낼 수가 없는 가정이면 `other` 입니다 |
| `left`, `right` | 목표가 `P ∨ Q` 일 때 한쪽을 고릅니다. 목표가 `∨` 가 아니면 `other` 입니다 |
| `contradiction` | 가정 가운데 `False` 가 **글자 그대로** 있으면 목표가 무엇이든 닫습니다. Lean 의 `contradiction` 과 달리 `succ a = 0` 같은 가정을 스스로 알아채지 않습니다. 그런 가정은 규칙 카드에 넣어(`apply succ_ne_zero at h`) 먼저 `False` 로 바꿉니다. `False` 가 없으면 `other` 입니다 |
| `cases n` | 수 `n` 을 `0` 일 때와 `succ d` 일 때로 나눕니다. 목표가 둘이 되고, `n` 이 든 가정도 따라 바뀝니다. 귀납 가정은 없습니다. 새 수의 이름은 언제나 `d` 입니다 |
| `cases h` | 가정 `h : P ∨ Q` 를 두 갈래로 가릅니다. 목표가 둘이 되고(갈래 이름 `inl`, `inr`), 갈래마다 성립하는 쪽이 같은 이름 `h` 로 남습니다. 택틱 카드 `cases` 와 `cases_or` 가 모두 있어야 하고(`cases_or` 는 순서 6 에서 받습니다), `∨`, `∧`, `↔` 가 아닌 가정에는 `cases n` 과 같은 오류가 납니다 |
| `cases h` (그리고) | 가정 `h : P ∧ Q` 를 두 줄로 가릅니다. 목표는 나뉘지 않습니다. 왼쪽이 이름 `h` 로 남고, 오른쪽이 새 이름으로 바로 뒤에 생깁니다. 새 이름은 서버가 붙입니다: 화면의 `h`, `h2`, `h3`, … 가운데 가장 큰 번호의 다음입니다. `h : P ↔ Q` 는 `h : P → Q` 와 새 이름의 `Q → P` 가 됩니다. 택틱 카드 `cases` 와 `cases_and` 가 있어야 합니다(논리 나무의 그리고 1 에서 받습니다) |
| `constructor` | 목표 `P ∧ Q` 를 `P` 와 `Q` 로, `P ↔ Q` 를 `P → Q` 와 `Q → P` 로 나눕니다. 그 밖의 목표에는 `other` 이고 메시지는 "지금 목표는 '그리고'가 아니라서 나눌 수 없습니다" 입니다. Lean 의 `constructor` 와 달리 다른 정의의 생성자는 고르지 않습니다 |
| `have h := c x y …` | 카드나 화살표 가정 `c` 에 가정과 수를 넣어 새 가정 `h` 를 만듭니다. 넣은 가정은 그대로 남습니다. 가정은 `c` 의 가정 칸에 차례로 들어가고(적힌 그대로 같아야 하고, 다르면 `mismatch`), 가정이 정하지 못한 수만 수 인자로 차례로 받습니다. 수 칸이 비거나 인자가 남으면 `other` 입니다. 가정 칸을 남기면 화살표가 나옵니다. `h` 가 이미 화면에 있는 이름이면 `other` 입니다. 택틱 카드 `have` 는 순서 4 에서 받습니다 |
| `set c := 식` | 치환. 칠판(목표와 가정)에 보이는 식 덩어리에 새 글자 `c` 를 붙입니다. 글자 `c` 와 가정 `hc : 식 = c` 만 생기고 목표와 다른 가정은 바뀌지 않습니다. 바꾸기는 `rw [hc]`, 되돌리기는 `rw [← hc]` 입니다. 칠판에 없는 식, 글자 하나, 숫자 하나, 명제는 `other` 입니다. `c` 나 `hc` 가 이미 화면에 있는 이름이거나 그 식에 이미 이름이 있어도 `other` 입니다. 택틱 카드 `set` 은 소거의 연습 판 `cancel.set` 에서 받습니다 |

`nth_rw n [c] at h` 도 받습니다(가정 안의 한 자리만 바꾸기). 택틱 카드 `nth_rw` 와 `at` 이 모두 있어야 합니다.
가정을 든 채로 `induction n` 을 걸면 `n` 이 든 가정이 따라 바뀌고, 귀납 가정 `ih` 는 화살표(`a + k = b + k → a = b`)로 나옵니다.
`k` 나 `ih` 가 이미 있는 데서 `induction` 을 또 걸면 새 것과 이름이 겹쳐 가려지는 줄이 생깁니다. 서버는 가려진 줄에 `k2`, `ih2`(그다음은 `k3`, `ih3`)라는 이름을 붙여 돌려주므로 앱에서 고를 수 있습니다(2026-12-31, 이슈 11. 그 전에는 `k✝`, `ih✝` 로 나와 고를 수 없었습니다). 새로 생긴 수는 늘 `k` 이고, 전에 쓰던 `ih` 라는 이름이 가리키는 줄도 그대로라서 전에 적은 증명은 그대로 돕니다. `cases n` 의 `d` 도 같습니다(`d2`). 0 인 갈래에서는 가려지는 줄이 없어 이름이 바뀌지 않습니다.
다만 귀납 가정(`ih`, 이름이 바뀐 `ih2`)이 이미 말하고 있는 수에는 `induction` 을 또 걸 수 없습니다. `other` 이고 `name` 은 `induction`, 메시지는 "`k` 에는 이미 귀납법을 쓰는 중이에요. 가정 `ih` 를 쓰세요" 입니다. 걸 때마다 가려진 귀납 가정이 두 배쯤으로 길어져, `add.1` 에서 열 번째에는 응답이 6MB 에 10초가 걸리기 때문입니다. `moves` 의 `all` 목록에도 이런 `induction x` 는 들어가지 않습니다. 판이 처음부터 준 글자는 거절하지 않습니다: `a + b = b + a` 에서 `induction b` 뒤의 `ih : a + k = k + a` 는 `a` 를 말하지만 `induction a` 는 됩니다(글자마다 한 번뿐이라 끝없이 커지지 않고, 그때 생긴 `k` 는 다시 거절됩니다).

```
→ {"cmd":"runTactic","id":19,"stateId":4,"tactic":"apply h1 at h"}
← {"done":false,"goals":[{"case":"","hyps":[…,{"name":"h","tree":{…},"type":"b = 0"}],"target":"c = 0","tree":{…}}],"id":19,"ok":true,"stateId":5,"us":0}
```

**미리보기.** 요청에 `"preview":true` 를 더하면 서버는 그 수를 둔 뒤의 목표만 알려 주고 아무것도 남기지 않습니다. 응답에 `stateId` 가 없고(새 상태를 만들지 않습니다), 목표가 다 닫혀도 커널 검사를 하지 않아 `proofOk`, `uses` 도 없습니다. 실패하면 진짜로 뒀을 때와 같은 오류가 옵니다. 앱은 `use` 의 값이 완성됐을 때 이것으로 "적용하면 바뀔 목표"를 받아 그대로 보여 줍니다. 미리보기의 목표에는 `witness` 를 붙이지 않습니다.

```
→ {"cmd":"runTactic","id":2,"preview":true,"stateId":0,"tactic":"use d + e"}
← {"done":false,"goals":[{"case":"","hyps":[…],"target":"a + (d + e) = c","tree":{…}}],"id":2,"ok":true,"us":0}
```

### 4. applicableCards

> 2026-12-11 부터 앱은 이 요청을 보내지 않습니다. 맞는 카드 빛내기(힌트 1단계)와 추천 탭을 없앴기 때문입니다. 서버의 요청과 녹화본은 그대로 있고, 레벨 점검 도구(`all:true`)와 기기 점검(`NativeEngineCheck`)이 씁니다. 아래에서 "앱이 빛낸다"고 적은 곳은 그 전의 이야기입니다.

`stateId` 의 `goal` 번째 목표(0부터)에 지금 `rw [카드]`(정방향)가 통하는 보유 카드와, 지금 통하는 가정 수를 묻습니다. 그 상태를 연 `openLevel` 의 `cards` 중에서 고르고, 순서도 `cards` 의 순서입니다. `cards` 없이 연 상태면 콘텐츠의 모든 카드와 커스텀 정리에서 고릅니다. 가정(`ih`, `h`)은 들어가지 않습니다. 손패에서 밝게 표시하는 데만 쓰므로, 앱은 실패하면 빈 목록으로 취급합니다.

```
→ {"cmd":"applicableCards","goal":0,"id":5,"stateId":1}
← {"cards":["MyNat.add_zero"],"id":5,"ok":true,"us":0}
```

`moves` 는 **첫 목표**에 지금 통하는 가정 수를, 앱이 그대로 `runTactic` 에 보낼 수 있는 줄로 담습니다: `intro`, `contradiction`, `obtain h`, `left`, `right`, `exact h`, `apply c`, `apply c at h`, `rw [c] at h`. 서버가 후보마다 `runTactic` 과 같은 검사와 같은 코드로 실제로 실행해 보고 통한 것만 넣습니다(상태는 바뀌지 않습니다). 그 판에서 풀린 택틱 카드의 수만 시도하고, 통하는 수가 없으면 필드가 빠집니다. 앱은 여기 나온 가정·카드와 택틱 단추를 힌트 1단계에서 빛냅니다. 무엇이 통하는지를 앱이 따로 계산하지 않습니다.

```
→ {"cmd":"applicableCards","goal":0,"id":15,"stateId":4}
← {"cards":[],"id":15,"moves":["apply h2","apply succ_inj","apply h1 at h","rw [h] at h1","rw [h1] at h2"],"ok":true,"us":0}
```

요청에 `"all":true` 를 더하면 `moves` 에 `rfl`, `induction x`, 목표와 가정의 `rw`(양방향)까지 담깁니다. 자리 고르기와 손으로 친 줄을 뺀, 카드로 둘 수 있는 수 전부입니다. 레벨 점검 도구(`lean-exp2/garden/tools/engine_audit.py`)가 씁니다. 앱은 쓰지 않습니다.

### 5. checkStatement

커스텀 정리로 선언할 식을 검사합니다. 자유 변수를 처음 나온 순서대로 모아 `∀` 를 붙인 식이 돌아옵니다.
`card` 는 그 식이 만들 카드의 모습으로, `worlds.json` 의 카드와 같은 뜻의 필드(`statement`, `rewritable`, `op`, `slots`)입니다.

- 자유 변수로 보는 것은 `a`, `n1`, `x'` 처럼 한 글자에 숫자나 `'` 가 붙은 이름뿐입니다. `sucx a = a` 의 `sucx` 는 `unknown_name` 입니다.
- 수는 모두 게임의 수(`MyNat`)로 읽습니다. `0 + 0 = 0` 과 `∀ n, n = n` 은 그대로 통과하고, `(0 : Nat) = 0` 처럼 Lean 의 `Nat` 이 들어가면 `other` 로 거부합니다.
- 묶이지 않은 글자는 게임의 수(`MyNat`)이고, 다른 종류는 앞에 묶어 적습니다: `∀ (g : Grp.G), g * 1 = g`, `∀ (x : Sets.U) (A : Sets.Set Sets.U), x ∈ A → x ∈ A`. 게임의 타입(`Grp.G`, `Rng.R`, `Prop`, `Sets.U`, `Sets.Set`)과 그 표기(`⁻¹`, 앞의 `-`, `∈ ∩ ∪ \ ⊆`)를 받습니다(1.15). 그런 식을 `openLevel`, `registerTheorem` 으로 열면 서버가 그 나무의 이름공간을 엽니다(군의 식은 `Grp`). 온실이 이것을 쓰는 법은 `docs/GREENHOUSE-TYPES-DESIGN.md` 에 있습니다.
- 참이나 거짓을 말하는 식이어야 합니다. `a + 0` 은 `other` 입니다.
- 식의 끝에 괄호로 묶어 적은 화살표는 가정이 아니라 그 정리가 말하는 것입니다(2026-12-28). `¬P → (P → Q)` 의 `card` 는 `statement` 가 `¬P → (P → Q)`, `slots.hyps` 가 `["¬P"]` 이고, `openLevel` 과 `registerTheorem` 으로 열면 `h : ¬P` 만 받고 목표가 `P → Q` 로 시작합니다. 괄호 없이 `¬P → P → Q` 로 적으면 전처럼 화살표 앞이 모두 가정입니다. 응답의 `statement`(`∀` 를 붙인 식)는 둘이 같습니다. Lean 에게는 같은 식이기 때문입니다. 가정을 감싼 괄호(`(a = b → b = c) → a = c`)와 식 전체를 감싼 괄호는 아무것도 바꾸지 않습니다.
- 선택 필드 `name` 에 플레이어가 적은 이름(이름공간 없이, `가운데_바꾸기`)을 주면 이름도 함께 검사합니다. 쓸 수 있으면 `name`(Lean 상수의 전체 이름, 서버가 적는 꼴)과 `written`(택틱 줄에 쓰는 꼴)이 오고, 쓸 수 없으면 `nameProblem` 에 오류(`name_taken` 이나 `name_invalid`)가 옵니다. 식이 읽히면 이름이 틀려도 `ok:true` 입니다. 식과 이름은 따로 답합니다.
- 이름은 글자, 숫자, `_` 로 세 글자 이상이어야 하고 Lean 이 이름으로 읽을 수 있어야 합니다(`fun` 은 안 됩니다). `a`, `h2` 같은 이름은 화면의 수와 가정이 쓰므로 받지 않습니다. 게임의 카드 이름(`add_comm`, 다른 나무의 `inv_inv` 도)이나 이미 있는 커스텀 정리의 이름은 `name_taken` 입니다. 커스텀 정리는 모든 판에서 짧은 이름으로 열려 있습니다.
- 글자가 라틴 문자가 아닌 이름은 `«»` 로 감싸야 Lean 이 읽습니다. 그래서 `가운데_바꾸기` 의 `name` 은 `Garden.Custom.«가운데_바꾸기»`, `written` 은 `«가운데_바꾸기»` 이고, `lemma1` 은 `Garden.Custom.lemma1` 과 `lemma1` 입니다. 앱은 받은 두 이름을 그대로 저장해 씁니다.

```
→ {"cmd":"checkStatement","id":7,"statement":"a + b = b + a"}
← {"card":{"op":"add","rewritable":true,"slots":{"hyps":[],"nums":["a","b"]},"statement":"a + b = b + a"},"id":7,"ok":true,"statement":"∀ (a b : MyNat), a + b = b + a","us":0}
```

### 6. registerTheorem

`script` 를 `statement` 에서 처음부터 다시 실행해, 커널을 통과하면 `name` 으로 환경에 넣습니다. `script` 는 택틱을 한 줄에 한 수씩이고, `runTactic` 과 같은 방식(언제나 첫 목표에 적용)으로 실행합니다. 성공 응답은 커널을 통과해 등록됐다는 뜻이고, 실패는 `ok:false` 입니다.

- `name` 은 `Garden.Custom.` 아래의 이름이어야 하고, `checkStatement` 와 같은 검사를 거칩니다. 이미 있는 이름이면 `name_taken`, 쓸 수 없는 이름이면 `name_invalid` 입니다.
- 선택 필드 `cards`, `tactics`, `tidy` 는 `openLevel` 의 것과 같은 뜻입니다. 주면 서버가 `script` 를 그 규칙 아래에서 다시 둡니다. 손에 없는 카드를 쓴 줄은 `card_not_owned`, 장착이 빈 채의 `simp only` 는 `tactic_locked` 로, 증명 화면에서와 같은 답이 옵니다. 앱은 온실에서 증명을 만든 규칙을 그대로 실어 보냅니다. 주지 않으면(`start` 가 저장된 정리를 되살릴 때와 같이) 아래의 검사만 합니다.
- 성공 응답의 `name` 은 서버가 적는 꼴의 전체 이름, `written` 은 택틱 줄에 쓰는 꼴, `card` 는 카드의 모습입니다. `uses` 는 증명 항에 들어간 게임의 정리(콘텐츠의 카드와 다른 커스텀 정리)입니다. 앱은 이것으로 "이 정리를 어느 판의 손패에 넣어도 되는가"를 정합니다(`docs/GREENHOUSE-DESIGN.md`).
- 증명에는 콘텐츠의 카드와 먼저 등록된 커스텀 정리만 들어갈 수 있습니다. 그 밖의 것(`cases`, `decide`, Lean 내장 정리)이 증명 항에 들어가면 `card_not_owned` 입니다. 택틱 종류는 제한하지 않습니다. 플레이어가 그 시점에 어떤 카드를 가졌는지는 이 요청에 없으므로 서버는 검사하지 않습니다. 그 검사는 증명을 만들던 `openLevel` 의 `cards` 가 이미 했습니다.
- 규칙 필드 없이 온 정리(`start` 가 되살리는 것)의 식 끝에 괄호 친 화살표가 있고 `script` 가 지금 방식으로 통하지 않으면, 화살표 앞을 모두 가정으로 받는 예전 방식으로 한 번 더 둡니다. 2026-12-28 전에 저장한 증명은 그렇게 만들어졌습니다. 규칙 필드가 있는 요청(새로 만든 증명)은 지금 방식으로만 둡니다.
- 실패한 줄의 오류가 그대로 옵니다. `pos` 는 그 줄 안에서의 위치입니다. 줄을 다 실행하고도 목표가 남으면 `other` 입니다.
- 등록된 정리는 `«영_더하기»` 처럼 이름공간 없이 쓸 수 있고, `openLevel` 의 `cards` 에는 전체 이름(`Garden.Custom.«영_더하기»`)으로 넣습니다.

```
→ {"cmd":"registerTheorem","id":9,"name":"Garden.Custom.«영_더하기»","script":["rw [add_zero]"],"statement":"∀ (a : MyNat), a + 0 = a"}
← {"card":{"op":"add","rewritable":true,"slots":{"hyps":[],"nums":["a"]},"statement":"a + 0 = a"},"id":9,"name":"Garden.Custom.«영_더하기»","ok":true,"us":0,"uses":["MyNat.add_zero"],"written":"«영_더하기»"}
```

## 관리 요청

| 요청 | 응답 | 쓰임 |
| --- | --- | --- |
| `{"cmd":"release","stateIds":[0,1]}` | `{"ok":true,"states":<남은 상태 수>}` | 상태를 버립니다. `stateIds` 가 없으면 전부. 스테이지를 나갈 때 부릅니다. |
| `{"cmd":"ping"}` | `{"ok":true}` | 살아 있는지 확인 |
| `{"cmd":"stats"}` | `{"ok":true,"states":…,"heartbeats":…}` | 진단 |
| `{"cmd":"shutdown"}` | `{"ok":true}` | 응답한 뒤 서버가 끝납니다 |

실험 2 서버의 `modules` 는 데이터 묶음을 만드는 도구용이라 고정 대상이 아닙니다.

## 목표 하나의 모양

```
{"case":"succ","hyps":[{"name":"d","type":"MyNat"},{"name":"ih","type":"0 + d = d"}],"target":"0 + succ d = succ d"}
```

- `case`: 갈래 이름. 없으면 빈 문자열(키는 항상 있습니다).
- `hyps`: 변수와 가정. 순서는 Lean 의 지역 문맥 순서입니다.
- `target`, `type`: Lean 이 보기 좋게 쓴 식.

식 트리: 서버는 목표에 `tree`(`target` 의 트리)를, 식인 가정(`ih : 0 + k = k`)에 `tree`(`type` 의 트리)를 더합니다. `n : MyNat` 같은 변수 선언에는 붙이지 않습니다.

```
{"args":[{"args":[{"lit":"0","path":[0,0],"str":"0"},{"path":[0,1],"str":"n","var":"n"}],"op":"+","path":[0],"str":"0 + n"},{"path":[1],"str":"n","var":"n"}],"op":"=","path":[],"str":"0 + n = n"}
```

마디는 `op`(연산자나 함수, `args` 가 따라옴), `var`(변수), `lit`(숫자) 중 하나만 가집니다. `path` 는 뿌리에서 내려오는 인자 번호(뿌리는 빈 배열), `str` 은 그 하위 식의 문자열입니다. 화면에서 하위 식을 탭하면 그 마디의 `str` 이 택틱의 인자가 되고, 몇 번째 등장인지는 트리 순서에서 셉니다.

- `op` 는 화면에 보이는 기호입니다: `=`, `≠`, `+`, `*`, `^`, `≤`, `<`, `∧`, `∨`, `¬`, `↔`, `→`, `∀`, `∃`, `⁻¹`(군의 역원, 인자 하나의 뒤에 붙습니다), 집합의 `∈`, `⊆`, `∩`, `∪`, `\`, `ᶜ`(여집합과 여사건, 인자 하나의 뒤에 붙습니다. 1.12), `∅`(일어날 수 없는 사건, 인자 없음). `∈` 의 인자는 원소, 집합 순서입니다(Lean 의 `Membership.mem` 은 집합이 앞이지만 화면의 차례로 보냅니다). `-` 는 인자가 둘이면 빼기이고 하나이면 앞에 붙는 반대수입니다(`-a`. 1.10). 그 밖의 함수와 상수는 이름의 마지막 마디입니다(`succ`, `zero`).
- `args` 는 눈에 보이는 인자만입니다. 인자가 없는 상수(`zero`)는 `"args":[]` 입니다.
- `∀ x, p` 와 `∃ x, p` 는 인자가 몸통 `p` 하나입니다. 잇따른 `∀` 는 마디 하나입니다(1.9): `∀ (x y : G), p` 의 인자는 `p` 이고, 사이에 `∀ (y : G), p` 마디는 없습니다. 묶인 변수는 몸통 안에서 `var` 로 나옵니다. `∃` 마디에는 묶인 변수의 이름이 `binder` 로 붙습니다(1.8). 마디의 `str` 은 `∃ x, a * x = b`, `∀ (x : G), x * x = 1` 처럼 Lean 의 줄임 표기이고, 앱은 `str` 에서 몸통의 `str` 을 뗀 앞머리를 묶는 말로 적습니다.

**값을 내밀 자리(`witness`).** 판을 연 규칙의 `tactics` 에 `use` 가 있고(또는 `tactics` 를 주지 않았고) 첫 목표가 "…인 수가 있다" 꼴이면, 서버는 그 목표에 `witness` 를 붙입니다. 무엇이 그런 꼴인지는 서버가 정합니다. `a ≤ b` 처럼 정의를 펴야 `∃` 가 나오는 목표도 여기에 듭니다. 앱은 이 필드가 있는지만 보고, 목표의 모양을 스스로 따지지 않습니다.

```
"witness":{"body":"a + ☐ = c","nums":["0","1","2"],"ops":[{"kind":"infix","text":"+"},{"kind":"infix","text":"*"},{"kind":"prefix","text":"succ"}],"tree":{…},"var":"☐","vars":["a","b","c","d","e"]}
```

- `var`: 내놓을 수가 들어갈 빈칸의 이름(`☐`). `body` 와 `tree` 안에 이 이름 그대로 나옵니다.
- `body`, `tree`: 빈칸이 있는 식과 그 트리. `use t` 를 두면 목표는 이 식의 빈칸에 `t` 를 넣은 것이 됩니다.
- `vars`: 값에 쓸 수 있는 화면의 변수. 수(`MyNat`)인 것만이고 가정(`hd`)은 없습니다.
- `nums`, `ops`: 숫자 칩과 연산 칩. 콘텐츠가 정합니다(월드의 기본값, 스테이지의 `use_nums:`·`use_ops:`). `kind` 는 `infix`(두 값 사이), `prefix`(값 앞), `postfix`(값 뒤, 군의 `⁻¹`. 1.8. 확률 나무의 `ᶜ`), `sign`(실수 나무의 `-`: 빈칸에서 누르면 부호 `-a`, 다 찬 값 뒤에서 누르면 뺄셈 `a - b`. 콘텐츠가 연산에 `neg` 를 적은 판에서만 옵니다. `neg` 는 칩으로 오지 않습니다)입니다.

첫 목표가 아닌 목표와 미리보기 응답의 목표에는 붙지 않습니다.

## 오류

```
{"error":{"kind":"unknown_name","message":"Unknown identifier `add_zeroo`"},"id":3,"ok":false,"us":0}
```

| kind | 뜻 |
| --- | --- |
| `parse` | 택틱이나 식을 읽을 수 없음 |
| `unknown_name` | 없는 이름을 씀 |
| `card_not_owned` | 환경에는 있지만 손에 없는 것을 씀. 아직 받지 않은 카드, 「정돈」에 장착하지 않은 카드, 게임 밖의 정리 |
| `tactic_locked` | 이 스테이지에서 허용하지 않는 택틱. 한 줄에 택틱을 둘 이상 쓴 경우도 여기입니다 |
| `rewrite_no_match` | `rw` 가 바꿀 곳을 찾지 못함 |
| `value_needed` | 수가 정해지지 않은 채 남는 수. `rw [← mul_zero]` 는 `0` 을 `?m * 0` 으로 바꾸고 그 수를 묻는 목표를 하나 더 남기는데, 서버는 이런 수를 두지 않고 이 오류로 답합니다. 카드에 수를 적으면(`rw [← mul_zero a]`) 통과합니다. 앱은 이 답을 받으면 목표에서 수를 고르게 합니다 |
| `value_invalid` | `use` 의 값에 쓸 수 없는 것이 들어 있음: 가정이나 카드 이름, `_`, 타입 표기, 칩에 없는 연산 |
| `mismatch` | `exact`, `apply`, `apply … at` 에 넣은 가정이나 카드의 모양이 맞지 않음. 무엇이 어긋났는지는 `message` 에 있습니다 |
| `name_taken` | 커스텀 정리의 이름이 이미 있거나 게임의 카드 이름과 겹침. `name` 에 그 이름이 옵니다 |
| `name_invalid` | 커스텀 정리의 이름으로 쓸 수 없는 글자열: 너무 짧음, 빈칸이나 기호, Lean 의 예약어 |
| `timeout` | 택틱 하나의 heartbeat 한도(기본 20000, 「정돈」은 2000)나 벽시계 한도(기본 3초)를 넘음. 서버는 계속 응답합니다 |
| `other` | 그 밖의 모든 실패. 프로토콜 오류(모르는 `cmd`, 모르는 `stateId`, 빠진 필드, 남은 목표 없음)도 여기입니다 |

- `message` 는 Lean 원문입니다. 서버가 직접 만드는 규칙 오류(`card_not_owned`, `tactic_locked`)와 식 검사 오류는 한국어 문장입니다. 앱은 `kind` 별 한국어 문장을 보여 주고 `message` 는 펼쳤을 때만 보여 줍니다. 예외는 `use` 가 막힌 경우(`name` 이 `use` 인 `value_invalid` 와 `other`)로, 이때의 `message` 는 플레이어에게 그대로 보일 문장입니다. 허용되는 연산이 판마다 달라 서버만 그 문장을 쓸 수 있기 때문입니다.
- 선택 필드: `pos` 는 문제가 시작된 곳으로, 보낸 문자열에서 0부터 센 글자(코드포인트) 위치입니다. Lean 이 위치를 알려 준 오류에는 모두 붙습니다. `name` 은 문제가 된 카드(Lean 전체 이름)나 택틱 이름(`decide`, `simp only`, `<;>`)으로, `card_not_owned`, `tactic_locked`, `unknown_name` 에서 옵니다. `use` 의 값이 막혔을 때는 `name` 이 `use` 입니다. 실행 후 검사에서 걸린 `card_not_owned` 는 줄의 어느 글자 탓인지 알 수 없어 `pos` 가 없습니다.
- 앱은 모르는 `kind` 를 `other` 로 읽습니다.
- 실패한 요청은 서버의 상태를 바꾸지 않습니다. 같은 `stateId` 로 다시 시도할 수 있습니다.

오류 종류는 Lean 이 표시해 주는 것(없는 이름, heartbeat 초과, 문법)은 그 표시로, 나머지(`rewrite_no_match`)는 메시지 문구로 가릅니다.

## 규칙 검사

`openLevel` 에 규칙 필드를 주면 서버는 수마다 두 번 검사합니다. 구현은 `Garden/Server/Rules.lean` 입니다.

**실행 전, 줄을 문법으로만 보고** (`pos` 가 붙습니다)

- `tactics`: 줄의 첫 단어가 택틱 카드입니다. `nth_rw` 는 `rw` 카드로, `simp only [...]` 는 「정돈」으로 칩니다. 목록에 없으면 `tactic_locked` 입니다.
- `tactics` 를 주면 한 줄에는 택틱 하나만 쓸 수 있습니다. `t <;> s`, `induction n with | zero => rw [...]`, `rw [show … by rfl]` 처럼 택틱 안에 택틱이 들어 있으면 `tactic_locked` 입니다. 한 줄이 한 수여야 수를 셀 수 있기 때문입니다. `rw [a, b]` 는 허용되고, 규칙 하나가 한 수입니다.
- 「정돈」은 `simp only [카드, …]` 꼴만입니다. `at`, `*`, `-카드`, 설정이 붙은 꼴과 그냥 `simp` 는 `tactic_locked`(`name` 은 `simp`)입니다. `tidy` 가 빈 배열이면 `simp only` 도 `tactic_locked`(`name` 은 `simp only`)입니다. `tidy` 가 없고 `tactics` 만 있으면 `tactics` 에 `tidy` 가 있어야 합니다.
- `rw [...] at h` 는 `tactics` 에 `rw` 와 `at` 이 둘 다 있어야 합니다. `at` 이 없으면 `tactic_locked`(`name` 은 `at`)입니다. `at` 은 함의 숲 2 에서 받는 택틱 카드입니다.
- `exact`, `apply`, `apply … at` 에는 **이름 하나**만 씁니다. 그 이름은 화면의 가정이거나 `cards` 의 카드여야 합니다. `exact h2 (h1 h)`, `apply Eq.symm` 처럼 항을 직접 짓거나 게임 밖의 이름을 쓰면 각각 `tactic_locked`, `card_not_owned` 입니다. 없는 이름은 `unknown_name` 입니다. `intro` 는 이름을 하나까지만 받습니다. 한 수에 한 걸음이어야 기준 수를 셀 수 있고, 화살표를 손으로 이어 붙여 판을 건너뛸 수 없게 하려는 것입니다.
- `cards`: 줄에 나온 이름이 화면의 가정도 아니고 수 체계의 기본 상수(`succ`, `zero` 등)도 아니면 `cards` 에 있어야 합니다. 없으면 `card_not_owned` 이고 `name` 이 그 카드의 전체 이름입니다. `simp only` 안의 이름은 `cards` 가 아니라 `tidy` 에 있어야 합니다.
- `use`: 「값 제시」 택틱 카드입니다. 같은 일을 하는 `exists`, `refine ⟨…⟩`, `exact ⟨…⟩` 는 따로 된 택틱이라 `tactic_locked` 입니다. 첫 목표가 수를 묻지 않으면(`witness` 가 없으면) `other` 이고 메시지는 "지금 목표는 수를 내밀 곳이 없어요" 입니다. 값은 화면의 수 변수, 숫자, 그 판의 연산 칩(`ops`), 괄호로만 쓸 수 있고, 그 밖의 것이 있으면 `value_invalid` 입니다. 숫자는 칩에 없는 것(`17`)도 받습니다. 없는 이름은 `unknown_name`, 끝나지 않은 식은 `parse` 그대로입니다. 값이 맞는지는 검사하지 않습니다. 틀린 값은 풀 수 없는 목표를 남길 뿐입니다.
- `use` 는 값을 넣기만 하고 남은 목표를 닫지 않습니다(`use b` 뒤에 `a + b = a + b` 가 남고 `rfl` 로 닫습니다). `rw` 가 바꾸기만 하는 것과 같은 까닭입니다.
- `have`: `have h := c x y …` 꼴만 받습니다. `have h : P := …`, `have ⟨x, hx⟩ := …`, 이름 없는 `have := …`, 괄호로 묶은 항은 `tactic_locked`(`name` 은 `have`)입니다. `c` 는 화면의 가정이거나 `cards` 의 카드여야 하고(`card_not_owned`), 인자는 화면의 가정이거나 `use` 의 값 문법에 맞는 수여야 합니다(`value_invalid`).
- `cases h`: `h` 가 화면의 가정이면 그 모양에 맞는 카드가 `tactics` 에 있어야 합니다. `∨` 는 `cases_or`, `∧` 와 `↔` 는 `cases_and` 입니다. 없으면 `tactic_locked`(`name` 은 그 카드)입니다.

**실행 후, 지금까지 만들어진 증명 항을 보고** (`cards` 를 줬을 때)

- 증명 항에 들어간 상수가 기본 상수, `cards`, 허용된 택틱이 남기는 것(`induction` 의 `MyNat.induction` 등) 밖이면 그 수를 `card_not_owned` 로 되돌립니다. 문법 검사를 어떻게 지나왔든 `decide`, `cases`, `exact?`, Lean 내장 정리, 손에 없는 카드는 여기서 걸립니다.
- `sorry` 는 이 검사에서 막지 않습니다. `done:true`, `proofOk:false` 로 끝납니다.

`contradiction` 은 게임용 제한 버전을 따로 두지 않습니다. 게임의 숫자 `0` 은 정의가 공개되지 않아 `contradiction` 이 `0 = succ a` 를 모순으로 알아채지 못하고, 생성자를 그대로 쓴 `zero = succ a` 는 알아채지만 그 증명 항에 `False.elim`, `noConfusion` 이 들어가 실행 후 검사에서 되돌려집니다(`golden/recorded/07-rule-bypass`).

## golden 파일

`golden/**/*.jsonl` 은 세션 하나씩입니다. 첫 줄이 서버의 시작 줄이고, 그 뒤로 요청 한 줄과 응답 한 줄이 번갈아 나옵니다. 세션마다 서버를 새로 띄우므로 `stateId` 는 0부터입니다. 모든 줄은 기준형이고, 실행마다 달라지는 `us` 와 `heartbeats` 는 0으로 맞춰 두었습니다.

| 파일 | 내용 |
| --- | --- |
| `recorded/01-rfl` | `ping`, 식으로 연 판, 게임용 `rfl`, `release` |
| `recorded/02-error-kinds` | 규칙 없이 나오는 오류 5종, `sorry`, 실패 뒤 같은 상태에서 다시 풀기, `stats` |
| `recorded/03-zero-add` | 귀납법으로 `zero_add` 를 끝까지 |
| `recorded/04-add-comm` | 게임 패키지의 택틱과 `simp only` |
| `recorded/05-bad-requests` | 없는 정리, 읽을 수 없는 식, 없는 `stateId`, 남은 목표 없음, `shutdown` |
| `recorded/06-game-rules` | `start`, 규칙 필드와 식 트리, `card_not_owned`, `tactic_locked`, `applicableCards`, `checkStatement`, `registerTheorem` |
| `recorded/07-rule-bypass` | 규칙 검사가 막는 것들: 잠긴 택틱, 한 줄에 택틱 둘, 실행 후 검사에 걸리는 `exact?`·`cases`·`contradiction`, 「정돈」 장착, 버전이 다른 `start`, 커스텀 정리의 등록과 사용 |
| `recorded/08-forest` | 가정을 다루는 수: `exact`, `intro`, `apply`, `apply … at`, `rw … at`, `mismatch`, 이름 하나 규칙, `applicableCards` 의 `moves` 와 `all`, 이름 없는 화살표가 목표에 남는 것 |
| `recorded/10-inequality` | 부등식의 수: 수를 꺼내고 이름을 붙이는 `obtain h`, 꺼낼 수가 없는 가정, Lean 의 `obtain ⟨…⟩`, `∨` 의 한쪽을 고르는 `left`·`right`, `∨` 가 아닌 목표 |
| `recorded/11-value-needed` | 수가 정해지지 않은 채 남는 수(`rw [← mul_zero]`, `rw [← pow_zero]`)를 막는 `value_needed`, 수를 적으면 통과하는 것 |
| `recorded/13-greenhouse` | 온실: 이름을 함께 묻는 `checkStatement`(한글 이름, `name_taken`, `name_invalid`), 식으로 여는 `openLevel`, 규칙을 실은 `registerTheorem` 과 그 거부(겹치는 이름, 거짓인 식, 덜 끝난 증명, 손에 없는 카드, 빈 「정돈」), 내 정리를 쓴 내 정리, 판에서 내 정리 쓰기, `«»` 없는 한글 이름(`parse`), 저장된 정리를 되살리는 `start` 와 `failedTheorems` |
| `recorded/15-induction-again` | 귀납 가정이 말하는 수에 또 거는 `induction`: 귀납법에서 나온 `k` 는 거절(`other`, `name` 은 `induction`)되고 `all` 목록에도 없으며, 판이 처음 준 글자 `a` 에는 걸린다 |
| `recorded/14-iff` | ↔: ↔ 로 적은 내 정리의 카드(`rewritable` 이 참), 그 카드와 ↔ 가정을 `rw` 에 쓰기(`at h` 도), `apply c.mp`(→)와 `apply c.mpr`(←)로 한쪽 화살표만 쓰기(목표와 가정 모두), 맞지 않는 쪽과 화살표를 고르지 않은 카드(`mismatch`), `P ↔ P` 를 닫는 `rfl`, 손에 없는 카드의 `.mp`(`card_not_owned`) |
| `recorded/12-have` | have 와 "또는" 가르기: 목표의 `chips`, 가정 둘을 넣는 `le_trans`, 수를 넣는 카드, 미리보기, 모양이 다른 가정(`mismatch`), 겹치는 이름, 빈 수 칸, 받지 않는 `have` 꼴, `cases h` 와 `cases_or` 가 없는 판 |
| `recorded/16-set` | 치환(`set`): 목표의 `set` 목록, 미리보기, `rw [hc] at h` 와 `rw [← hc] at h`, 칠판에 없는 식과 글자 하나와 명제(`other`), 겹치는 이름, 이미 이름이 있는 식, 카드가 없는 판(`tactic_locked`), 숫자로 된 식, 군의 식, 집합의 식(이름 `D`), 명제만 있는 판의 빈 목록 |
| `recorded/17-arrow-conclusion` | 결론이 화살표인 내 정리: 괄호 친 화살표가 있는 식의 `card`(가정 칸이 괄호 앞까지), 화살표가 목표에 남은 채 시작하는 `openLevel`, 그 카드를 목표 `R → S` 에 대는 `apply` 와 화살표를 가정으로 꺼내는 `have`, 예전 방식으로 저장한 증명을 되살리는 `start` |
| `recorded/09-cancel` | 소거의 수: `False` 가 드러나야 닫는 `contradiction`, `cases`, 가정을 든 채로 거는 `induction`(화살표 귀납 가정), 가정 안의 한 자리(`nth_rw … at`) |
| `recorded/08-use` | 「값 제시」: `witness` 가 붙은 목표, 미리보기(`preview`), `value_invalid` 가 되는 값들, `exists`·`refine`·`exact` 로 돌아가기, 수를 묻지 않는 목표의 `use`, `use` 가 없는 판 |
| `worlds.sample.json` | `worlds.json` 의 예 ([WORLDS.md](WORLDS.md)) |

`golden/` 밖에 스테이지별 녹화본이 하나 더 있습니다. `recordings/stages/<스테이지 id>.jsonl` 은 `worlds.json` 의 스테이지마다 한 세션씩이고, 같은 줄 형식입니다. 그 스테이지의 `cards`, `tactics` 와 `tidy: []` 로 열어 모범 풀이(`solution`)를 한 줄씩 두고, 첫 상태에서는 틀린 수 몇 개도 둡니다. 앱이 묻지 않는 `applicableCards` 는 여기에 없습니다(`golden/` 의 세션들이 그 요청을 고정합니다). 녹화와 대조는 서버 하나에 판들을 이어서 보내며 하고, 서버가 이어서 세는 `stateId` 는 파일에 판마다 0부터로 적습니다. `use` 로 시작하는 줄 앞에는 같은 줄의 미리보기도 녹화합니다(카드 길이 값을 완성했을 때 묻는 것). 가짜 엔진(`ScriptedEngine`)에 넣어 Lean 없이 스테이지를 끝까지 풀어 보는 재료입니다. 

다시 녹화하거나 서버가 같은 줄을 내는지 확인하는 방법:

```sh
cd lean-exp2/garden && lake build garden-repl
python3 ../../protocol/tools/record_golden.py --check ../../protocol .lake/build/bin/garden-repl   # 비교만
python3 ../../protocol/tools/record_golden.py ../../protocol .lake/build/bin/garden-repl           # 다시 씀
```

세션의 요청은 `record_golden.py` 안에 있습니다. `start` 에는 `lean-exp2/garden/export/worlds.json` 의 `contentVersion` 을 넣습니다. 파일에는 그 버전 대신 `<contentVersion>` 이라는 말을, `ready` 의 `constants` 에는 0 을 적습니다(2026-11-29 부터). 둘은 콘텐츠를 고칠 때마다 달라져서, 그대로 적으면 판 하나를 더해도 모든 녹화본이 바뀌기 때문입니다. 다시 보내는 쪽(`record_golden.py --check`, Kotlin 의 `GoldenCheck.replay`)이 지금 버전을 넣어 보내고 답의 버전을 그 말로 되돌려 견줍니다. 콘텐츠가 바뀌면 고친 판의 녹화와 `uses` 가 달라질 수 있고, 그때는 `lake exe export-content` 뒤에 다시 녹화한 파일을 함께 커밋하면 됩니다. `:engine:api` 의 `GoldenRoundTripTest` 는 줄 수를 세므로 세션을 더하거나 빼면 그 숫자도 고칩니다.

테스트가 지키는 것:

- `:engine:api` 의 `GoldenRoundTripTest`: 모든 줄이 DTO 로 읽힌 뒤 같은 문자열로 다시 써집니다. 요청 6종과 오류 8종이 golden 에 모두 나옵니다.
- `:engine:fake` 의 `ScriptedEngine`: 이 파일들을 그대로 응답으로 써서 Lean 없이 `ProofEngine` 을 돌립니다.
- `protocol/tools/record_golden.py --check`: PC 의 `garden-repl` 이 각 세션의 요청을 순서대로 받아 같은 응답을 내는지 봅니다(`us`, `heartbeats`, `constants` 제외). `recordings/stages` 도 함께 봅니다.

## 4단계에서 정해진 것

2단계 문서와 달라졌거나, 그때 열어 두었던 것을 정한 내용입니다. 있던 필드의 이름과 모양은 바뀌지 않아 `protocol` 은 1 그대로입니다.

- 모든 목표에 `tree` 가, 식인 가정에 `tree` 가 붙습니다. Lean 이 위치를 알려 준 오류에 `pos` 가, `unknown_name` 에 `name` 이 붙습니다. 그래서 `recorded/01`~`05` 의 응답에 이 필드들이 더해졌습니다. 요청은 2단계 그대로입니다.
- `openLevel` 의 식이 문법에 맞지 않으면 `other` 가 아니라 `parse` 입니다(`recorded/05`). 메시지 앞의 `parse error: ` 는 없어졌습니다.
- `repeat rw [add_comm]` 같은 끝나지 않는 택틱은 벽시계 3초가 아니라 heartbeat 한도에서 먼저 끊깁니다(`recorded/02`). 메시지는 Lean 의 `(deterministic) timeout …` 이고 `kind` 는 그대로 `timeout` 입니다. PC 에서 1초쯤 걸립니다.
- `start` 의 `contentVersion` 은 실제 콘텐츠 버전이어야 합니다. 손으로 쓴 예의 `sample-0` 은 실제 버전으로 바뀌었습니다.
- 손으로 쓴 `06-game-rules` 와 실제 출력은 위 두 가지(`constants`, `contentVersion`)만 다릅니다. 오류 문구, `pos`, `name`, 트리는 손으로 쓴 그대로 나옵니다.
- `induction n` 은 3단계의 게임용 귀납법(새 변수 `k`, 가정 `ih`)입니다. `recorded/03`, `04` 는 2단계 요청을 그대로 두느라 `induction n with | zero => ?_ | succ d ih => ?_` 를 씁니다. 둘 다 됩니다. 다만 `tactics` 를 준 판에서 `with` 뒤 갈래에 택틱을 쓰면 `tactic_locked` 입니다.
- 실험 2 서버의 `modules` 요청은 남아 있습니다(데이터 묶음 도구용, 고정 대상 아님).

## 「값 제시」에서 더해진 것

있던 필드는 그대로이고 더해지기만 해서 `protocol` 은 1 그대로입니다. 예전 앱은 새 필드를 읽지 않고, 모르는 `kind` 는 `other` 로 읽습니다.

- `runTactic` 의 선택 필드 `preview`.
- 목표의 선택 필드 `witness`.
- 오류 종류 `value_invalid`.
- 게임의 `use t` 는 `refine ⟨t, ?_⟩` 를 줄여 쓴 것이고, 목표가 `∃` 인지 볼 때 줄여 쓴 정의(`a ≤ b`)까지만 폅니다. Mathlib 의 `use` 와 달리 남은 목표를 `rfl` 로 닫아 보지 않습니다.

## have 와 "또는" 가르기에서 더해진 것

있던 필드는 그대로이고 더해지기만 해서 `protocol` 은 1 그대로입니다.

- 줄 `have h := c x y …` 와 `cases h`(위의 표).
- 목표의 선택 필드 `chips`. 판을 연 규칙의 `tactics` 에 `have` 가 있으면 목표마다 붙습니다. `{"vars":[…],"nums":[…],"ops":[…]}` 이고 `witness` 의 칩과 같은 출처, 같은 뜻입니다. 앱은 `have` 의 수 칸을 이 칩으로 채웁니다. 미리보기의 목표에는 붙이지 않습니다.
- 미리보기(`preview`)는 `have` 줄에도 씁니다. 응답의 첫 목표에 새 가정이 들어 있고, 앱은 그 식을 "적용하면: h4 : a ≤ c" 로 보여 줍니다.
- `applicableCards` 의 `moves` 에 `cases h` 가 나옵니다. `have` 줄은 찾아 주지 않습니다(후보가 카드 × 가정² 입니다).

## "그리고" 만들고 가르기에서 더해진 것

있던 필드는 그대로이고 택틱 이름만 늘어서 `protocol` 은 1 그대로입니다. 설계는 `docs/AND-DESIGN.md` 에 있습니다.

- 줄 `constructor` 와, `∧`·`↔` 가정을 받는 `cases h`(위의 표). 택틱 카드 `constructor`, `cases_and`.
- 이름 없는 `intro` 가 `h` 가 쓰인 화면에서 다음 번호의 이름을 붙입니다. 전에는 겹치는 이름을 Lean 이 가렸습니다.
- 가정 `h : ¬P` 를 목표 `False` 에 `apply` 할 수 있습니다.
- 증명 항에 허용하는 상수: `cases_and` 는 `And.casesOn`, `And.rec`, `Iff.casesOn`, `Iff.rec`, `constructor` 는 `And.intro`, `Iff.intro`.
- `applicableCards` 의 `moves` 에 `constructor` 와 `∧`·`↔` 가정의 `cases h` 가 나옵니다.
- 식 트리는 바뀌지 않았습니다. 명제 문자(`P : Prop`)는 변수 마디이고 선언 줄의 타입은 `Prop` 입니다.
- 목표의 `chips.vars` 는 명제를 다루는 판에서 화면의 명제 문자입니다. `have h := em P` 의 `P` 를 이 칩으로 넣습니다.

## 집합에서 더해진 것

있던 필드는 그대로이고 더해지기만 해서 `protocol` 은 1 그대로입니다. 설계는 `docs/AND-DESIGN.md` 의 "1.12 에서 만든 것"에 있습니다.

- 식 트리의 `op` 에 `∈`, `⊆`, `∩`, `∪`, `\`, `ᶜ` 가 더해졌습니다(위의 식 트리 절).
- 선언 줄의 타입은 원소가 `U`, 집합이 `Set U` 입니다. 둘 다 가정이 아니라 글자의 선언입니다.
- `cases h`, `constructor`, `left`, `right`, `intro`, `apply` 가 집합 명제를 정의 한 겹 아래의 명제로 읽습니다: `x ∈ A ∩ B` 는 `∧`, `x ∈ A ∪ B` 는 `∨`, `x ∈ A \ B` 는 `x ∈ A ∧ ¬x ∈ B`, `x ∈ Aᶜ` 는 `¬x ∈ A`, `A ⊆ B` 는 `∀ x, x ∈ A → x ∈ B`. 가른 가정과 나눈 목표는 펼친 모양으로 보이고, 나머지는 그대로입니다.
- 이름 없는 `intro` 가 원소를 받으면 이름은 묶는 말의 이름(`x`)이고, 이미 있으면 `y`, `z`, `x2`, … 입니다.
- 증명 항에 허용하는 상수에 집합의 정의와 인스턴스(`Sets.Set`, `Sets.Set.Mem`, `Sets.Set.inter` 등)와 `Membership.mem`, `Inter.inter`, `Union.union`, `SDiff.sdiff`, `HasSubset.Subset` 이 더해졌습니다.

## 온실에서 더해진 것

있던 필드는 그대로이고 더해지기만 해서 `protocol` 은 1 그대로입니다.

- `checkStatement` 의 요청 필드 `name` 과 응답 필드 `card`, `name`, `written`, `nameProblem`.
- `registerTheorem` 의 요청 필드 `cards`, `tactics`, `tidy` 와 응답 필드 `written`, `card`, `uses`. 응답의 `name` 은 보낸 글자열이 아니라 서버가 적는 꼴입니다(`Garden.Custom.영_두번` 을 보내면 `Garden.Custom.«영_두번»` 이 옵니다).
- 오류 종류 `name_taken`, `name_invalid`. 전에는 겹치는 이름이 `other` 였습니다.
- 식이 될 수 있는 것에 나눠떨어짐(`∣`)이 들었습니다.
- 지운 정리는 서버의 환경에 남습니다. Lean 의 환경에서 상수를 뺄 수 없기 때문입니다. 앱을 다시 켜면(`start`) 저장된 정리만 다시 등록되므로 그때 사라집니다. 그 사이에 같은 이름을 다시 쓰면 `name_taken` 입니다.

## 치환(set)에서 더해진 것

있던 필드는 그대로이고 더해지기만 해서 `protocol` 은 1 그대로입니다. 설계는 `docs/SET-DESIGN.md` 에 있습니다.

- 줄 `set c := 식`(위의 표). 증명 항에 새로 허용하는 상수는 없습니다(`Eq.refl` 만 씁니다).
- 목표의 선택 필드 `set`. 판을 연 규칙의 `tactics` 에 `set` 이 있으면 목표마다 붙습니다. 이름을 붙일 수 있는 식의 목록이고, 없으면 빈 목록입니다.
  항목은 `{"str":"m + n + m","count":2,"top":true,"name":"c","hyp":"hc","line":"set c := m + n + m"}` 입니다.
  - `str`: 식. 칠판에 적힌 그대로입니다.
  - `count`: 목표와 가정에 그 식이 나오는 횟수.
  - `top`: 먼저 보여 줄 식인지. 두 번 넘게 나오고, 그중 한 번은 더 큰 되풀이 덩어리 안이 아닐 때 참입니다. 앱은 참인 것만 먼저 버블로 띄우고 나머지는 "더 보기" 뒤에 둡니다. 참인 것이 하나도 없으면 전부 띄웁니다.
  - `name`, `hyp`: 서버가 고른 새 글자와 가정 이름. 수는 `c, d, e, …`, 집합은 `D, E, F, …` 에서 화면에 없는 첫 글자이고 가정은 `h` 를 앞에 붙입니다.
  - `line`: 그대로 보내면 되는 줄.
- 목록은 `top` 이 참인 것이 앞이고 그 안에서는 큰 식이 앞입니다. 글자 하나, 숫자 하나, 명제, 이미 `식 = 글자` 꼴 가정이 있는 식은 넣지 않습니다.
- 미리보기(`preview`)는 `set` 줄에도 씁니다. 응답의 첫 목표에 새 가정이 들어 있습니다.
- `applicableCards` 는 `set` 줄을 찾아 주지 않습니다.
