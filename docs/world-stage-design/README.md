# 첫 출시 월드 스테이지 설계: 검증 파일

설계 문서 "첫 출시 월드 스테이지 설계"의 숫자를 확인하는 데 쓴 파일입니다.
전부 저장소 밖의 복사본(`lean-exp2/garden` 을 통째로 복사한 폴더)에서 만들고 돌렸습니다.
저장소에는 아무것도 적용하지 않았고 커밋도 하지 않았습니다. Lean 은 4.33.0, Mathlib 없음.

## 들어 있는 것

| 파일 | 내용 |
| --- | --- |
| `Power.lean` | 거듭제곱 월드 초안(`Garden/World/Power.lean` 자리). 게임의 Stage 문법 그대로. 필수 14판(`pow.1` … `pow.14`), 선택 3판(`pow.two_pow_succ`, `pow.sq_tower`, `pow.two_roads`), 도전 1판(`pow.c1`). `teaches` 는 문서의 "한 문장 발견", 힌트 1단계는 문서의 "첫 힌트", 3단계는 수 목록. 2단계 힌트는 자리만 있음 |
| `garden-setup-for-pow.diff` | 위 초안이 `export-content` 의 스테이지 검사를 통과하는 데 필요했던 추가분. `Game.lean`(pow 정의, `pow_zero`, `pow_succ`), `Server/Rules.lean`(허용 상수 7개), `Content.lean`(월드 등록). 참고용 |
| `catalog-skip-card-pages.diff` | 검증용. 새 카드의 사전 쪽이 없어도 `worlds.json` 을 쓰게 하는 5줄. 저장소에는 넣지 않는 것 |
| `Scratch/Final/Harness.lean` | 가지 월드의 새 조작을 흉내 내는 대역 택틱. 문서가 가정한 뜻 그대로: `gexact`(엄격한 exact), `gcontra`(제한판 contradiction), `apply … at`, `bapply`(목표에 apply), `use`, `nth_rw … at`, 0 과 succ 로 보이는 `cases`. ≤ 와 ∣ 의 정의, 규칙 카드 `succ_inj`, `zero_ne_succ`, `succ_ne_zero` |
| `Scratch/Final/Implication.lean` | 함의 숲 11판. 판 순서와 이름은 문서와 같음 |
| `Scratch/Final/Cancel.lean` | 소거 8판과 도전 1판 |
| `Scratch/Final/Inequality.lean` | 부등식 11판. 맨 끝에 뺀 판 `le_total`(19수) |
| `Scratch/Final/Integer.lean` | 정수론 10판과 도전 2판 |
| `Scratch/Final/PowerRoutes.lean` | 거듭제곱의 다른 풀이와 미끼(문서에 "다른 길은 몇 수"라고 적은 곳) |
| `analysis/pow-tidy-and-bots.txt` | 거듭제곱 18판: 첫 수 「정돈」 전수 검사, 추천 카드만 누르는 봇 두 가지 |
| `analysis/pow-par-search.txt` | 거듭제곱 18판: 저장소의 `tools/par_search.py` 결과 |
| `analysis/boss-tidy-finisher.txt` | 거듭제곱 보스에서 몇 수를 둔 뒤 「정돈」으로 마무리가 되는지 |
| `tools/analyze.py`, `tools/finisher.py`, `tools/boss_routes.json` | 위 analysis 를 만든 스크립트 |

### 관문과 심화 (나중에 더한 것)

| 파일 | 내용 |
| --- | --- |
| `Sums.lean` | 심화 월드 "합" 초안(`Garden/World/Sums.lean` 자리). 게임의 Stage 문법 그대로 6판(`sum.1` … `sum.6`). 새 조작 없음. `pow.5` 가 연다 |
| `garden-setup-for-sum.diff` | 위 초안에 필요한 추가분. `garden-setup-for-pow.diff` 위에 적용. `Game.lean`(tri, osum, psum 정의와 규칙 카드 여섯 장), `Server/Rules.lean`(허용 상수 3개), `Content.lean`(월드 등록) |
| `Power.lean` | `pow.5` 에 `unlocks: ["sum"]` 한 줄이 더해짐(합 월드의 관문). 그 밖에는 처음 그대로 |
| `Scratch/Final/Harness2.lean` | 순서, 소수 월드의 새 조작 대역: 가정의 "또는" 가르기(`rcases h with h \| h`), 카드를 가정으로 꺼내 놓기(`have h := 카드`), 가정 둘에 카드 대기(`apply c at h1 and h2`), 강한 귀납(`strong_induction n`), 참이거나 거짓이거나(`split_cases P with h`), "그리고" 만들기와 가르기(`constructor`, `obtain ⟨d, h1, h2⟩ := h`). 계승, 합성수, 소수의 정의와 규칙 카드 `eq_symm` |
| `Scratch/Final/Order.lean` | 심화 월드 "순서" 11판과 도전 1판(베르누이 부등식). `<` 기호 없이 `succ a ≤ b` 로 적음 |
| `Scratch/Final/Prime.lean` | 심화 월드 "소수" 14판과 도전 1판. 10번(약수는 더 크지 않다)은 `Integer.lean` 의 `le_of_dvd_succ` 를 그대로 씀. 보스 `exists_prime_gt` 는 sorry 없이 증명됨 |
| `Scratch/Final/Held.lean` | 풀어 보고 보류한 후보: 곱셈에서 지우기(24수), 나눗셈 정리(28수) 등 |
| `analysis/sum-tidy-and-bots.txt`, `analysis/sum-par-search.txt` | 합 6판: 첫 수 「정돈」 전수 검사, 봇 두 가지, 더 짧은 풀이 탐색 |

## 읽는 법

- 택틱 한 줄이 게임의 한 수입니다. `rw`, `rfl`, `induction` 은 `Garden/Game.lean` 의 게임 버전입니다(rw 는 rfl 을 자동으로 하지 않음).
- `-- 다른 풀이` 는 문서가 말한 다른 길, `-- 미끼` 는 `fail_if_success … sorry` 로 "여기서는 막힌다"를 확인한 것입니다.
  그래서 빌드에 `declaration uses sorry` 경고가 7개(가지 월드) + 2개(PowerRoutes) 나오는 것이 정상입니다.
- `pow-tidy-and-bots.txt` 의 `greedy-first` 는 서버가 알려 주는 "맞는 카드"의 첫 장만 누르는 봇(로드맵의 점검),
  `greedy-last` 는 가장 새 카드만 누르는 봇입니다. 귀납 줄은 모범 풀이에서 공짜로 줍니다. `WITHIN PAR` 가 "기준 수 안에 끝냄"입니다.

## 다시 돌리기

```sh
# 1) garden 을 저장소 밖으로 복사하고 추가분을 적용
cp -r MyLean/lean-exp2/garden /tmp/garden && cd /tmp/garden
patch -p3 < …/garden-setup-for-pow.diff          # a/lean-exp2/garden/… 경로이므로 -p3
patch -p3 < …/catalog-skip-card-pages.diff        # 검증용. 아래 설명 참고
cp …/Power.lean Garden/World/Power.lean
cp -r …/Scratch .
printf '\n[[lean_lib]]\nname = "Scratch"\n' >> lakefile.toml

# 2) 거듭제곱: 게임 서버 규칙으로 검사
lake build export-content garden-repl
lake exe export-content --out export        # "ok  pow.14  par 6  moves 6 …" 처럼 18줄

# 3) 가지 월드와 거듭제곱의 다른 풀이
lake build Scratch.Final.Integer Scratch.Final.PowerRoutes

# 3-1) 심화 월드까지 볼 때: 합 월드를 더하고(2 를 다시 돌리면 sum.1 … sum.6 이 더 나옴), 순서와 소수를 빌드
patch -p3 < …/garden-setup-for-sum.diff
cp …/Sums.lean Garden/World/Sums.lean
lake build export-content garden-repl && lake exe export-content --out export     # 54 stages ok
lake build Scratch.Final.Held                  # Order, Prime, Held 까지. 새 경고 없음
python3 …/tools/analyze.py export/worlds.json .lake/build/bin/garden-repl --prefix sum. --tidy --greedy

# 4) 「정돈」, 봇, 더 짧은 풀이
python3 …/tools/analyze.py export/worlds.json .lake/build/bin/garden-repl --prefix pow. --tidy --greedy
python3 tools/par_search.py --seconds 60 --worlds export/worlds.json .lake/build/bin/garden-repl
python3 …/tools/finisher.py export/worlds.json .lake/build/bin/garden-repl pow.14 …/tools/boss_routes.json
```

2)에서 원래 `Catalog.lean` 그대로면 48판이 모두 `ok` 로 나온 뒤, 새 카드 10장(`pow_zero`, `pow_succ`, `pow_one`, `pow_two`,
`one_pow`, `zero_pow_succ`, `pow_add`, `pow_mul`, `mul_left_comm`, `mul_pow`)의 사전 쪽이 `cardPages` 에 없다는 problems 만 남고
`worlds.json` 은 써지지 않습니다(종료 코드 1). 스테이지 검사와는 별개의 검사입니다. 4)의 분석은 `worlds.json` 이 필요하므로,
복사본에서는 `catalog-skip-card-pages.diff`(빈 사전 쪽으로 넘어가게 하는 검증용 5줄)를 더 적용해서 돌렸습니다.
이 패치는 검증용이고, 실제로 만들 때는 사전 쪽 10장을 써야 합니다.

## 한계

- 순서와 소수 월드의 기준 수도 대역 택틱에서 센 줄 수입니다. 「정돈」 검사, 봇, par_search 는 돌리지 못했습니다.
  합 월드는 새 조작이 없어서 실제 서버 규칙으로 검사했습니다.

- 가지 월드의 기준 수는 대역 택틱에서 센 줄 수입니다. 엔진에 조작을 만든 뒤 `export-content` 로 다시 세야 합니다.
  조작의 뜻이 달라지면 수가 달라집니다(예: Lean 기본 `contradiction` 은 `succ a = 0` 을 카드 없이 알아채서 소거 1, 2, 3번과 정수론 도전 1이 한 수씩 줄어듦).
- 가지 월드에는 「정돈」 검사, 봇, par_search 를 돌리지 못했습니다(도구가 새 조작을 모름).
- par_search 는 rfl, induction, rw, nth_rw, 수 인자를 준 rw 만 시도합니다. 「정돈」과 식 인자(`mul_left_comm (b ^ k) a b`)는 시도하지 않습니다.
  "cut off" 는 시간 제한까지 본 것이라 "없다"는 뜻이 아닙니다.
