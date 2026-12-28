# 자연수+ 시험 판: 검증 파일

[자연수+ 설계](../NAT-PLUS-DESIGN.md)의 판이 지금 검사기로 만들어지는지 확인하는 데 쓴 파일입니다.
게임 콘텐츠가 아닙니다. `lean-exp2/garden` 의 어느 파일도 바꾸지 않았고, 월드로 등록하지도 않았습니다.

## 들어 있는 것

| 파일 | 내용 |
| --- | --- |
| `NatPlus.lean` | 시험 판 12개. 모두 도전 판이고 카드를 주지 않습니다. 월드 `np1` 로 묶여 있습니다 |

## 확인한 것 (2026-12-12)

Lean 4.33.0 에서 게임의 검사기(`export-content`)를 그대로 돌렸습니다. 손패는 자연수 나무의 본줄기를 모두 깬 손패입니다.

- 12판 모두 `ok` 입니다. 모범 풀이의 한 줄이 한 수이고, 기준 수가 풀이의 수와 같습니다.
- 처음 돌렸을 때는 8판이 통과했고 4판을 고쳤습니다. 셋은 값 칩에 `^` 가 없어서(`use_ops: ["^"]` 를 더함), 하나는 기준 수를 잘못 세어서였습니다.
- `engine_audit.py` 로 더 짧은 풀이를 판마다 45초씩 찾았습니다. 4판(`np.le_mul_self`, `np.even_sq_add`, `np.dvd_pow_of_dvd`, `np.even_of_even_pow_two`)은 끝까지 찾았고 기준 수가 가장 짧은 수였습니다.
  나머지 8판은 45초 안에 끝나지 않았습니다. 손패가 백 장을 넘어서 둘 수 있는 수가 많기 때문입니다.

## 다시 돌리는 방법

```sh
cd lean-exp2/garden
cp ../../docs/natplus-spike/NatPlus.lean Garden/World/NatPlus.lean
# Garden/Content.lean 에 두 줄:
#   public import Garden.World.NatPlus
#   worlds 목록의 World.suborder 뒤에  List.cons World.np1 <|
lake build export-content garden-repl
lake exe export-content --out /tmp/npexport        # np.* 열두 줄이 ok
python3 tools/engine_audit.py --worlds /tmp/npexport/worlds.json --world np1 --seconds 45 --out /tmp/npaudit -- .lake/build/bin/garden-repl
git checkout Garden/Content.lean && rm Garden/World/NatPlus.lean
```

시험 판의 `requires` 는 비워 두었습니다. 실제로 넣을 때는 설계 문서 3절의 보스 열넷을 적고, 그 보스들의 `unlocks` 에도 적습니다(`docs/CONTENT.md` 의 규칙 5).

## 그 뒤 (2026-12-12)

이 시험 판들을 고치고 늘려 129판을 `lean-exp2/garden/Garden/World/NatPlus1.lean` 에 넣었습니다. 이 폴더의 `NatPlus.lean` 은 시험 때의 모습 그대로입니다.
