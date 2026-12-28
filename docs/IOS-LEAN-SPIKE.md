# iOS 에서 Lean 돌리기 실험 (포팅 1단계)

2026-12-22 · Mac(arm64, Xcode 27.3), iPhone 16 시뮬레이터(arm64). 기준은 `master` 77f0e9b9(버전 1.25, 518판).

계획은 [iOS 포팅 계획](IOS-PORT-PLAN.md) 3절입니다. 빌드 방법은 `native/ios/README.md` 에 있습니다.

## 결론

iOS 앱 안에서 Lean 서버가 돕니다. 시뮬레이터에서 녹화 전체가 문제 0건으로 통과했습니다. 실기기에서는 아직 돌려 보지 못했습니다(서명 인증서가 없습니다). 실기기용 빌드와 링크까지는 됩니다.

## 확인한 것

| 구성 | 검사 | 결과 |
| --- | --- | --- |
| Mac 의 `garden-repl`(기준) | `record_golden.py --check` 전체 | problems: 0 |
| 시뮬레이터, 실행 파일(`simctl spawn`) | 같은 검사 전체: 세션 535개(golden 17, 판 518), 주고받기 10,876번 | problems: 0 |
| 시뮬레이터, 서버를 두 번째 스레드에서(스택 8 MB, 파이프) | golden 17개 | problems: 0 |
| 시뮬레이터, 앱 번들(`GardenSpike.app`). 서버는 두 번째 스레드, 데이터와 녹화는 번들 안, 지역 심볼을 지운 실행 파일 | 세션 535개, 주고받기 10,876번(세션마다 앱을 새로 띄움) | problems: 0 |
| 실기기용(arm64, iOS 16.0 이상) | 런타임, 표준 라이브러리, 서버 빌드와 링크 | 됨. 실행은 못 함 |

앱 번들에서 잰 값(시뮬레이터는 Mac 의 CPU 로 돌므로 폰의 속도는 아닙니다):

| 항목 | 값 |
| --- | --- |
| 서버가 `ready` 를 내기까지 | 가운데값 32 ms, 최대 337 ms |
| 주고받기 한 번 | 세션 평균의 가운데값 2.5 ms, 가장 느린 한 번 1,622 ms(한도에 걸리는 수) |
| 앱 메모리(`phys_footprint`) | 가운데값 22 MB, 최대 28 MB. 파일을 메모리에 올린 부분(`.olean`, 실행 파일)은 빠진 값이라 안드로이드의 RSS(130 MB 안팎)와 바로 견줄 수 없습니다 |
| 실행 파일 | 179 MB, 지역 심볼을 지우면 150 MB. 앱 번들 166 MB(녹화 포함) |

## 계획의 위험 넷이 어떻게 됐는가

1. **프로세스를 띄울 수 없다.** 풀렸습니다. `Main.c` 를 `-Dmain=garden_main` 으로 컴파일해 앱의 스레드에서 부르고, 표준 입출력 자리에 파이프를 꽂았습니다. Lean 소스와 JSON 약속은 고치지 않았습니다. 다만 이 방식은 프로세스의 표준 출력을 서버가 차지하므로, 앱의 다른 코드가 `print` 를 하면 약속 줄에 섞입니다. 실제 앱에서는 서버가 쓸 통로를 따로 받게 고치는 편이 안전합니다(3단계에서 정합니다).
2. **죽이고 다시 띄울 수 없다.** 남아 있습니다. 녹화에 든 한도 초과(하트비트, 재귀 깊이)는 서버가 스스로 끊고 다음 요청을 받았습니다. 그러나 한도로 끊기지 않는 멈춤이 생기면 안드로이드처럼 프로세스를 죽일 수 없고, Lean 런타임은 한 프로세스에서 한 번만 초기화되므로 서버만 다시 띄울 수도 없습니다. 알려진 멈춤(귀납법을 거듭 거는 경우)은 서버와 앱 양쪽에서 이미 막혀 있습니다(#102). iOS 에서는 응답이 없을 때 앱을 다시 열도록 안내하는 길과, 풀던 수를 저장해 둔 것으로 이어 하는 길을 3단계에서 정해야 합니다.
3. **런타임을 새로 빌드해야 한다.** 풀렸습니다. Lean 4.33.0 을 Mac 에서 빌드해 나온 C 파일 2,322개를 iOS 용으로 컴파일했고, GMP, libuv, OpenSSL 도 빌드했습니다. 런타임 패치는 한 곳입니다(디버거를 부르는 `system()` 을 iOS 에서 뺌). 안드로이드의 포인터 태그 패치는 필요하지 않았습니다.
4. **심볼을 이름으로 찾는다.** 조건이 붙습니다. `-Wl,-export_dynamic` 으로 링크하면 됩니다. 심볼을 모두 지우면(`strip`) 서버가 뜨지 않습니다(`Could not find native implementation of external declaration 'Lean.Name.mkStr1'`). 지역 심볼만 지우면(`strip -x`) 됩니다. Xcode 의 출시 설정에서 Strip Style 을 Non-Global Symbols 로 두어야 합니다.

위 1번과 2번의 뒷이야기(3단계, 2026-12-22): 서버가 표준 입출력 대신 이름 있는 파이프를 쓰는 진입점(`Embedded.lean`)을 만들었고, 연결을 새로 하면 새 서버가 되게 해서 "다시 띄우기"를 대신했습니다. 답이 오지 않는 서버를 죽일 수 없는 것만 남았습니다. [iOS 포팅 계획](IOS-PORT-PLAN.md)의 "3단계에서 한 것"에 있습니다.

## 남은 것

- 실기기에서 같은 검사. Apple ID 로 무료 서명을 하거나 개발자 계정이 있어야 합니다. 시뮬레이터와 실기기는 같은 arm64 이지만 메모리 한도와 속도는 실기기에서만 알 수 있습니다.
- 앱 크기. 실행 파일이 150 MB 라 스토어에서 내려받는 크기를 재야 합니다. 안드로이드도 같은 크기의 실행 파일을 싣고 있습니다.
- OpenSSL 을 링크하므로 출시할 때 암호화 수출 신고 질문에 답해야 합니다. 서버가 실제로 쓰지 않는다면 빼는 길을 찾아볼 만합니다.
- 서버가 멈췄을 때의 처리(위 2번).

## 다시 돌리는 방법

```sh
W=~/mylean-ios-build; R=native/ios
SLICE=sim sh $R/build-garden.sh && sh $R/spike/build-thread-host.sh && sh $R/spike/build-app.sh
xcrun simctl boot "iPhone 16"; xcrun simctl install booted $W/sim/out/GardenSpike.app

# 실행 파일로 전체 검사 (Mac 에서 16분쯤)
cd lean-exp2/garden
python3 tools/make_data.py --server .lake/build/bin/garden-server --root "$(lean --print-libdir)" \
  --root .lake/build/lib/lean --out build --worlds export/worlds.json
export GARDEN_DATA=$PWD/build/gardendata GARDEN_CV=<worlds.json 의 contentVersion>
python3 ../../protocol/tools/record_golden.py --check --worlds export/worlds.json ../../protocol ../../native/ios/spike/garden-sim.sh

# 앱 번들로 전체 검사
python3 ../../native/ios/spike/app-replay.py ../..
```
