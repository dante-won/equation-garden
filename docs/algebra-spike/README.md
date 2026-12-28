# 대수 나무 후보 판 점검 (2026-11-29)

[분야 나무와 대수 나무 설계](../DOMAIN-TREES-DESIGN.md)의 후보 판을 Lean 4.33 으로 적어 게임의 수만으로 푼 소스다.
저장소의 빌드에는 들어가지 않는다.

| 파일 | 내용 |
| --- | --- |
| `Group.lean` | "군" 월드. 규칙 카드 다섯 장, 판 15개와 도전 2개 |
| `Hom.lean` | 둘째 월드 후보 "닮은 꼴"(준동형). 판 4개와 도전 1개, 군 월드에 둘 카드 하나 |

다시 돌리려면 두 파일을 `lean-exp2/garden/Garden/Spike/` 에 복사하고, `Garden/Tactic.lean` 의 `evalApplyAt` 에
`docs/domain-spike/engine-probe-patch.diff` 의 네 줄을 넣은 뒤 `lake build Garden.Spike.Hom` 을 돌린다.
네 줄이 없으면 `apply 카드 at h` 가 "typeclass instance problem is stuck" 으로 멈춘다(판 6개).
끝나면 복사한 것과 고친 것을 되돌린다.
