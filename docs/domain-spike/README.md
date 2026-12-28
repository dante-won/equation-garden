# 직접 정의로 가는 길: 후보 판 점검 (2026-11-29)

선형대수, 미적분, 확률을 Mathlib 없이 `MyNat` 처럼 직접 정의해 열 수 있는지 본 점검의 소스와 결과다.
후보 판 100개를 Lean 4.33 으로 적어 지금 게임의 수만으로 풀었다. 요약과 정한 것은 [로드맵](../ROADMAP.md)의 "두 번째 큰 확장"에 있다.

2026-11-29 에 PC 의 `Downloads\domain-spike\` 에서 그대로 옮겼다(`tools/sync.sh` 의 경로만 이 폴더 기준으로 고쳤다).
점검 때의 기준은 master `e7394d7` 이고, 이 폴더의 Lean 파일은 저장소의 빌드에 들어가지 않는다.

| 곳 | 내용 |
| --- | --- |
| `RESULTS.md` | 결과 전체. 분야별 판단, 판별 표, 엔진에서 걸린 것 |
| `Spike/` | 후보 판의 Lean 소스. 분야마다 파일 하나, `Hard.lean` 은 지금 없는 수가 필요한 판 |
| `experiments/` | 행렬식과 `grind` 를 따로 시험한 파일 |
| `engine-probe-patch.diff` | 실제 `garden-repl` 이 후보 판을 받게 한 15줄 패치 |
| `tools/` | 재고 세는 스크립트와 그 출력(`spike.json`, `probe.json`, `sizes.json`, `stages.md`, `stats.md`) |

다시 돌리려면 저장소를 따로 받아 둔 곳(`~/domain-spike`)에 `tools/sync.sh <모듈 이름>` 으로 `Spike/` 를 `Garden/Spike/` 아래에 복사해 빌드한다.
