# 실험 2 인수인계 — 상주 Lean 엔진

받는 쪽: Codex (Mac에서 Android 빌드와 기기 로그 확인 담당)
작성 기준일: 2026-11-25

후속 기기 측정값과 빌드 결과는 문서 끝의 [Android 실측 결과](#android-실측-결과-2026-11-25)에 있습니다.

## 한 줄 요약

우리 Lean 패키지(`Garden`)를 넣어 만든 상주 서버 `garden-server`가 PC(Linux x86_64)에서는 끝까지 동작합니다. 남은 일은 이 서버를 Android arm64용으로 링크해 앱에 넣고, 기기에서 같은 측정을 돌려 숫자를 기록하는 것입니다. 빌드 스크립트와 앱 쪽 측정 화면은 써 두었지만 **arm64 빌드와 기기 실행은 한 번도 해 보지 못했습니다.** 이 작업 환경에서는 NDK를 내려받을 수 없었습니다.

## 실험 2가 답해야 하는 질문

실험 1은 "기성 `lean` 실행 파일이 파일 하나를 검사한다"까지 확인했습니다. 실험 2는 다음을 확인합니다.

1. 우리 Lean 코드(Lake → C → NDK)를 Lean 런타임과 함께 링크한 실행 파일이 Android에서 뜬다.
2. 그 프로세스가 계속 살아서 증명 상태를 `stateId`로 들고 있고, 택틱을 한 줄씩 받아 실행한다.
3. `Init` 일부와 `Garden.Content`만 불러온 환경에서 `rw`, `induction`, `simp only`, 게임용 `rfl`이 돈다.
4. 응답 시간과 용량이 게임에 쓸 만하다.

끝난 기준은 다음과 같습니다. 실제 폰(에뮬레이터 값은 참고용)에서 한 프로세스로 택틱 10줄을 연속 실행하고, 둘째 줄부터의 응답 중앙값을 기록합니다. 목표는 100ms 미만, 상한은 0.5초입니다. 실행 파일과 데이터 묶음의 크기, APK 크기도 함께 기록합니다. 상한을 넘거나 프로세스를 띄울 수 없으면 원격 Lean 서버 쪽으로 방향을 바꿔야 하므로, 그 경우 어디서 막혔는지 남겨 주세요.

## PC에서 확인한 것

환경은 Linux x86_64 4코어 가상 머신, 공식 Lean 4.33.0 배포판입니다.

| 항목 | 결과 |
| --- | --- |
| 서버 시작(환경 불러오기 포함) | 약 40~50ms |
| 택틱 한 줄(10줄 × 20회, 첫 줄 제외) | 중앙값 1.6ms, p90 2.3ms, 최대 2.7~5ms |
| 첫 줄 | 1~1.6ms |
| `rw`, `induction … with`, `simp only`, `exact`, `with_reducible rfl` | 동작 |
| 우리 패키지에서 정의한 택틱 `garden_tidy` | 동작 |
| 완성된 증명의 커널 검사, `sorry` 거부 | 동작 |
| 실패 뒤에도 원래 상태 유지, 옛 `stateId`에서 다시 실행(되돌리기) | 동작 |
| 끝나지 않는 택틱(`repeat rw [add_comm]`) | 3초 뒤 `timeout`으로 끊기고 서버는 계속 응답 |
| 메모리 | 시작 직후 RSS 114MB, 택틱 3,600줄 뒤 183MB에서 더 늘지 않음 |
| 실행 파일(strip 후, x86_64) | 160.8MB |
| 데이터 묶음 | 풀면 9.4MB(`.olean` 7.6MB + `.ir` 1.8MB), zip 2.37MB |

전체 로그는 `results/pc-session.txt`에 있습니다.

실험 1과 비교해 크게 달라진 것은 데이터입니다. 실험 1은 풀어서 168MB였고 이번에는 9.4MB입니다. 줄어든 이유는 아래 "설계 메모"에 적었습니다. 실행 파일 크기는 줄이지 못했습니다.

## 폴더 구성

```
lean-exp2/
  HANDOFF.md                 이 문서
  garden/                    Lake 프로젝트 (Lean 4.33.0 고정)
    README.md                콘텐츠(3단계) 설명: 스테이지 쓰는 법, export-content
    Garden/Game.lean         MyNat, 덧셈, 씨앗 카드, 게임용 induction·nth_rw
    Garden/World/*.lean      씨앗·덧셈 월드 스테이지
    Garden/Content.lean      월드 목록과 택틱 garden_tidy. 서버가 불러오는 모듈
    Garden/StageCmd.lean     Stage 명령 (컴파일할 때만 쓰임)
    Garden/Catalog.lean      스테이지 검사와 worlds.json 생성
    Garden/Server.lean       상주 서버 본체
    Export.lean              export-content 진입점
    export/                  worlds.json, REPORT.md (생성물, git에 넣음)
    Main.lean                진입점
    android-include/lean/    Android 런타임용 헤더 (mimalloc 없음. 아래 주의 참고)
    tools/session.py         PC에서 서버를 돌려 보는 스크립트
    tools/make_data.py       데이터 묶음(gardendata.zip) 생성
    tools/build-android.sh   arm64 빌드와 앱으로 복사
  android/
    GardenServer.kt          프로세스를 띄우고 JSON을 주고받는 래퍼
    GardenExpActivity.kt     측정 화면
    AndroidManifest.snippet.xml
  prebuilt/gardendata.zip    여기서 만든 데이터 묶음 (sha256 dc0418fb…61e3)
  results/pc-session.txt     PC 실행 로그
```

## 해야 할 일

### 1. Mac에서 PC용 빌드가 되는지 확인

```sh
cd lean-exp2/garden
lake build
python3 tools/session.py --bench 20 .lake/build/bin/garden-server \
  --root "$(lean --print-libdir)" --root .lake/build/lib/lean
```

마지막 줄이 `problems: 0`이면 됩니다. `lean-toolchain` 파일이 4.33.0을 가리키므로 elan이 알아서 맞는 버전을 씁니다.

### 2. arm64로 빌드

실험 1에서 이미 만든 것들을 그대로 씁니다. 변수 이름은 저장소의 `native/BUILD.md`(실험 1 인수인계 문서)와 같습니다.

```sh
export NDK=…      # Android NDK 27.0.12077973
export B=…        # 패치한 Lean v4.33.0 런타임의 Android CMake 빌드 디렉터리
export ART=…      # conda-forge linux-aarch64 lean4 4.33.0의 libLean.a, libStd.a, libInit.a
export PREFIX=…   # Android용 libuv.a, libgmp.a가 있는 설치 위치
export SSL=…      # OpenSSL 3.5.4 빌드 디렉터리
export APP=…      # MyLean 프로젝트 루트
lean-exp2/garden/tools/build-android.sh
```

스크립트가 하는 일은 네 가지입니다. `lake build`로 C 파일을 만들고, `Main.c`와 `Garden/` 아래 모듈의 C 파일(`Catalog` 제외)을 NDK clang으로 컴파일하고, 실험 1의 링크 명령에서 `libleanmain.a`와 `libleanshell.a` 자리에 이 오브젝트들을 넣어 링크하고, 데이터 묶음을 만듭니다. 3단계(2026-11-25)에서 콘텐츠가 여러 파일로 나뉘면서 오브젝트가 세 개에서 일곱 개로 늘었고, 데이터 묶음을 만들기 전에 `lake exe export-content`로 스테이지 검사를 돌립니다. 바뀐 스크립트로 arm64 빌드를 해 본 적은 아직 없습니다. `APP`을 주면 `app/src/main/jniLibs/arm64-v8a/libgarden.so`와 `app/src/main/assets/gardendata.zip`으로 복사합니다. 실험 1의 `liblean.so`와 `leandata.zip`은 건드리지 않습니다.

### 3. 앱에 측정 화면 붙이기

- `android/GardenServer.kt`, `android/GardenExpActivity.kt`를 `app/src/main/java/org/comseung/mylean/`에 복사합니다.
- `android/AndroidManifest.snippet.xml`의 `<activity>`를 매니페스트의 `<application>` 안에 추가합니다.
- `build.gradle.kts`는 그대로 둡니다. `useLegacyPackaging = true`와 `noCompress += "zip"`이 이미 있습니다.
- `.gitignore`에 `/app/src/main/assets/gardendata.zip`을 추가합니다. `jniLibs`는 이미 무시되고 있습니다. `lean-exp2/` 폴더는 지금 git에 올라가 있지 않은 상태이고, 커밋할지는 프로젝트 주인이 정합니다.

두 Kotlin 파일은 Android API 16 스텁과 `org.json`에 대해 `kotlinc`로 컴파일만 확인했습니다. 실제 프로젝트(compileSdk 37)에서 빌드하거나 실행해 본 적은 없습니다.

### 4. 실행하고 숫자 기록

```sh
./gradlew :app:installDebug
adb shell am start -n org.comseung.mylean/.GardenExpActivity
adb logcat -s GardenExp
```

화면이 열리면 측정이 바로 시작됩니다. PC의 `session.py`와 같은 요청을 같은 순서로 보냅니다. 마지막에 `GARDEN_EXP_RESULT {…}` 한 줄이 나오며, 여기에 기기, 실행 파일과 데이터 크기, 시작 시간, 첫 줄, 중앙값, p90, 최대, 메모리, 문제 건수가 들어 있습니다.

기록해 주실 것은 다음과 같습니다.

- 실제 폰과 에뮬레이터 각각의 `GARDEN_EXP_RESULT` 줄. 어떤 기기인지 구분해 주세요.
- `--ir sig`로 통과했는지, `--ir all`로 넘어가서야 통과했는지.
- `app-debug.apk` 크기. `liblean.so`를 뺀 경우의 크기도 알 수 있으면 함께.
- 앱을 홈으로 보내고 1분, 10분 뒤에 돌아와 **살아 있나 확인** 버튼을 눌렀을 때의 결과. Android 12 이상은 자식 프로세스를 따로 정리할 수 있어서, 살아남는지와 pid가 그대로인지가 다음 설계(자식 프로세스로 둘지 `:lean` 프로세스 안에 JNI로 넣을지)를 정합니다.

## 막힐 만한 곳

**컴파일 단계에서 `lean/mimalloc.h`를 찾지 못하거나, 링크 단계에서 `mi_malloc_small`이 없다고 나오는 경우.** 데스크톱용 Lean의 `include/lean/config.h`에는 `LEAN_MIMALLOC`이 정의되어 있고, Android용 런타임은 mimalloc 없이 빌드했습니다. 그래서 우리 C 파일은 반드시 `garden/android-include`의 헤더로 컴파일해야 합니다. 스크립트가 이 디렉터리를 쓰고, `LEAN_MIMALLOC`이 정의된 헤더면 멈춥니다. conda-forge aarch64 패키지의 `config.h`에 `LEAN_MIMALLOC`이 없는 것은 직접 열어 확인했습니다. `lean.h`는 공식 배포판과 바이트 단위로 같습니다.

**링크에서 정의되지 않은 심볼이 나오는 경우.** PC에서 미리 대조해 봤습니다. 우리 오브젝트가 필요로 하는 심볼 가운데 `l_…`, `initialize_…`류는 모두 conda aarch64의 `libLean.a`, `libStd.a`, `libInit.a`에 있고, `lean_…`류는 `libleanrt.a`와 `libleancpp.a`에 있습니다. 다만 이 대조는 conda 패키지에 든 런타임으로 한 것이고, `$B`에서 직접 빌드한 런타임으로 한 것은 아닙니다. 빠진 심볼이 `lean_run_main`이나 `lean_setup_args`처럼 런타임 쪽이면 `$B`의 빌드 대상에 무엇이 빠졌는지 보면 됩니다.

**서버가 `{"event":"fatal", …}`을 내고 끝나는 경우.**
- `incompatible header`: 런타임과 `.olean`의 GMP 설정이 다릅니다. 실험 1과 같은 문제이고, `USE_GMP=ON`으로 빌드한 런타임이어야 합니다.
- `missing data file for module X`: 데이터 묶음에 `X`가 빠졌습니다. `make_data.py`를 다시 돌리면 빠진 모듈을 찾아 넣습니다.
- `failed to open file … .olean.server`: 서버가 `--root` 아래에서 `.olean`을 하나도 찾지 못해 Lean의 기본 동작으로 넘어간 것입니다. `--root` 경로와 압축이 풀린 위치를 확인하세요.

**`--ir sig`에서 택틱이 `unknown declaration`이나 `could not find native implementation` 같은 오류로 실패하는 경우.** `--ir sig`는 `.ir` 본문을 읽지 않으므로, `Init`에 정의된 문법과 매크로를 실행할 때 컴파일된 함수를 실행 파일 안에서 이름으로 찾습니다(`dlsym`). PC에서는 이 방식으로 다 통과했습니다. Android에서 못 찾는다면 `llvm-nm -D libgarden.so | grep l_Lean_Parser_Tactic_rwSeq`로 심볼이 내보내졌는지 확인하세요. 링크 옵션 `--export-dynamic`과 컴파일 옵션 `-DLEAN_EXPORTING`이 빠지면 안 됩니다. 측정 화면은 `sig`가 실패하면 `--ir all`로 한 번 더 돌립니다. `all`에서만 통과한다면 인터프리터로 돌고 있다는 뜻이니 시간 차이를 함께 적어 주세요.

**서버가 조용히 죽는 경우.** `adb logcat`에서 `GardenExp`의 `stderr:` 줄과 크래시 덤프를 보세요. 실험 1에서 겪은 포인터 태그 문제는 Android arm64 런타임 패치에서 처리합니다. 실험 2의 실행 파일도 같은 런타임을 링크합니다.

**응답이 오지 않고 멈춘 경우.** 서버는 stdout에 프로토콜 줄만 쓰고, 줄마다 flush합니다. stderr는 래퍼가 따로 읽어 logcat으로 보냅니다. 멈췄다면 서버가 stdout에 프로토콜이 아닌 것을 썼는지 먼저 의심하세요.

## 서버 프로토콜

한 줄에 JSON 하나를 보내면 한 줄로 답합니다. 자세한 설명은 `Garden/Server.lean` 맨 위 주석에 있습니다.

```
garden-server --root <.olean이 있는 디렉터리> [--ir sig|all] [--timeout-ms 3000] [--heartbeats 200000]

→ {"event":"ready","lean":"4.33.0","constants":4539,"us":8335}
← {"id":1,"cmd":"openLevel","theorem":"MyNat.zero_add"}
→ {"id":1,"ok":true,"stateId":0,"done":false,"goals":[{"case":"","hyps":[{"name":"n","type":"MyNat"}],"target":"0 + n = n"}],"us":851}
← {"id":2,"cmd":"runTactic","stateId":0,"tactic":"induction n with | zero => ?_ | succ d ih => ?_"}
→ {"id":2,"ok":true,"stateId":1,"done":false,"goals":[…두 개…],"us":1476}
← {"id":3,"cmd":"runTactic","stateId":1,"tactic":"rw [add_zeroo]"}
→ {"id":3,"ok":false,"error":{"kind":"unknown_name","message":"Unknown identifier `add_zeroo`"},"us":290}
```

- `openLevel`은 `theorem`(환경에 있는 정리 이름) 또는 `statement`(식 문자열)를 받습니다.
- `runTactic`은 받은 `stateId`를 바꾸지 않고 새 `stateId`를 돌려줍니다. 되돌리기는 예전 id로 다시 요청하는 것입니다.
- 목표가 다 닫히면 `done:true`와 함께 `proofOk`(커널 통과 여부), `uses`(증명에 쓰인 상수 목록)가 옵니다.
- 오류 종류는 `parse`, `unknown_name`, `rewrite_no_match`, `timeout`, `other`입니다.
- `release`는 상태를 버립니다. `stateIds`를 주지 않으면 전부 버립니다. 이외에 `ping`, `stats`, `modules`, `shutdown`이 있습니다.

## 설계 메모

**데이터가 작아진 이유 두 가지.**
첫째, `Garden/Content.lean`이 `prelude`로 시작하고 `Init.Tactics`, `Init.SimpLemmas`, `Init.Core`만 가져옵니다. 그러면 딸려 오는 Init 모듈이 약 630개에서 7개로 줄어듭니다. `import Init` 전체로 두면 `.olean`만 99MB(zip 28.8MB)이고 시작 시간도 140ms쯤으로 늘어납니다. 콘텐츠가 늘면서 `Init`의 다른 부분이 필요해지면 `Content.lean`의 import 줄에 그 모듈만 추가하면 됩니다. `make_data.py`가 필요한 파일을 다시 계산합니다.
둘째, 서버가 `importModules`에 불러올 파일 목록을 직접 넘깁니다(`scanArtifacts`). 넘기지 않으면 Lean은 모듈마다 `.olean.server`와 `.olean.private`까지 읽으려 하고, `Init` 전체에서 그 둘만 271MB입니다.

**`module` 체계의 부수 효과.** 공개 부분만 불러오므로 `add`의 정의 본문이 환경에 없습니다. 그래서 `rfl`이나 `decide`로 `a + 0 = a`를 바로 닫을 수 없고, `add_zero`와 `add_succ`를 써야만 합니다. 게임에 맞는 성질이라 그대로 두었습니다. 같은 이유로 `theorem … := rfl` 꼴은 컴파일되지 않아 `:= by rfl`로 썼습니다.

**임시로 둔 것.** 오류 종류는 메시지 문구로 가릅니다. 카드 보유 여부와 택틱 잠금 같은 규칙 검사는 없습니다. `openDecls`에 `MyNat`를 고정해 두었습니다. 모두 로드맵 4단계(Lean 게임 서버와 규칙 검사)에서 제대로 만들 부분입니다.

**시간 제한.** 요청마다 heartbeat 한도와 벽시계 한도(기본 3초)를 둘 다 겁니다. 벽시계 쪽은 취소 토큰을 쓰므로 프로세스를 죽이지 않고 그 택틱만 끊습니다.

**메모리.** 상태를 저장할 때 캐시를 비우고 info tree를 끕니다. 판을 떠날 때 `release`를 불러 주면 됩니다.

**실행 파일 크기는 그대로입니다.** `import Lean`을 `Lean.Elab.Tactic` 등 필요한 모듈로 좁혀 봤지만 strip 후 160.8MB에서 변하지 않았습니다. Lean의 C++ 쪽이 프런트엔드 전체를 참조해서 `libLean.a`가 통째로 따라오고, `--export-dynamic` 때문에 링커가 안 쓰는 부분을 버리지도 못합니다. 줄이려면 내보낼 심볼 목록을 따로 만들어 `--gc-sections`를 쓰는 식의 별도 작업이 필요합니다. 이번 실험 범위 밖입니다.

## 결과를 돌려줄 때

`GARDEN_EXP_RESULT` 줄들, APK 크기, 백그라운드 생존 결과, 그리고 스크립트나 Kotlin 파일을 고쳤다면 무엇을 왜 고쳤는지를 이 문서 아래에 덧붙이거나 스레드에 남겨 주세요. 그 숫자로 로드맵의 1단계(실험 2)를 닫고 다음 단계로 넘어갈지 정합니다.

## Android 실측 결과 (2026-11-25)

삼성 SM-S936N(API 36)과 Pixel 8 AVD(API 35, arm64)에서 같은 debug APK를 설치하고 `GardenExpActivity`를 실행했습니다. 두 기기 모두 첫 번째 모드인 `--ir sig`에서 통과했습니다. Mac arm64에서도 같은 Lean 4.33.0으로 `lake build`와 `session.py --bench 20`을 실행해 `problems: 0`을 확인했습니다.

| 측정 항목 | 삼성 SM-S936N | Pixel 8 에뮬레이터 |
| --- | ---: | ---: |
| 최초 데이터 풀기 | 71ms | 397ms |
| 서버 시작부터 ready까지 | 73ms | 445ms |
| 반복 구간 첫 택틱 왕복 | 0.86ms | 1.30ms |
| 둘째 줄부터 왕복 중앙값 / p90 / 최대 | 1.51 / 2.43 / 3.64ms | 1.99 / 6.71 / 31.90ms |
| 서버 내부 실행 중앙값 | 1.31ms | 1.70ms |
| 측정 종료 RSS / 최고 RSS | 129,936 / 131,844 KiB | 132,208 / 133,036 KiB |
| 반복한 택틱 수 / 예상과 다른 결과 | 200 / 0 | 200 / 0 |

초기 기능 검사와 예제 세 판을 먼저 마친 뒤, 같은 서버에서 택틱 10줄을 20회 반복했습니다. 왕복 시간은 Kotlin에서 JSON 요청을 보내기 직전부터 응답을 읽고 파싱한 직후까지입니다. 표의 첫 택틱은 반복 구간의 첫 줄이고, 왕복 중앙값은 나머지 199줄 기준입니다. 실제 폰에서 목표인 100ms를 충족했습니다.

두 기기 모두 `rw`, 귀납법, `simp only`, `garden_tidy`와 완성된 증명의 커널 검사를 통과했습니다. `sorry`는 `done=true, proofOk=false`였고, 잘못된 택틱을 보낸 뒤 원래 `stateId`에서 다시 풀 수 있었습니다. `repeat rw [add_comm]`은 3초 뒤 `timeout`으로 반환했고 다음 요청도 처리했습니다.

```text
GARDEN_EXP_RESULT {"device":"samsung SM-S936N","api":36,"irMode":"sig","exeBytes":172347728,"dataBytes":9410479,"prepareMs":71,"startMs":73,"firstTacticMs":0.864219,"medianMs":1.508906,"p90Ms":2.429791,"maxMs":3.642657,"insideMedianMs":1.308,"tactics":200,"sameProcess":true,"rssKb":129936,"peakRssKb":131844,"problems":0}
GARDEN_EXP_RESULT {"device":"Google sdk_gphone64_arm64","api":35,"irMode":"sig","exeBytes":172347728,"dataBytes":9410479,"prepareMs":397,"startMs":445,"firstTacticMs":1.295916,"medianMs":1.985833,"p90Ms":6.705,"maxMs":31.897666,"insideMedianMs":1.699,"tactics":200,"sameProcess":true,"rssKb":132208,"peakRssKb":133036,"problems":0}
```

### 홈에서 1분·10분 후 복귀

각 기기에서 홈으로 나가 60초 후 기존 Activity로 복귀해 **살아 있나 확인** 버튼을 눌렀습니다. 다시 홈으로 나가 연속 600초 후 같은 절차를 반복했습니다. 두 번 모두 기존 Activity가 재개됐고 같은 자식 PID가 `stats`에 새 응답을 보냈습니다.

| 기기 | 서버 PID | 1분 후 응답 | 10분 후 응답 |
| --- | ---: | ---: | ---: |
| 삼성 SM-S936N | 23921 | 0.34ms | 0.92ms |
| Pixel 8 에뮬레이터 | 5917 | 0.59ms | 1.92ms |

실기기는 USB 연결 상태였습니다. 10분 구간의 6분경 화면 자동 잠금을 막기 위해 런처에서 홈 키를 한 번 더 눌렀고, MyLean은 그동안 백그라운드에 있었습니다. 마지막 판의 `release`가 끝난 상태라 복귀 때 보고된 상태 수는 0개입니다. 이번 측정은 일반 홈 전환에서의 생존과 통신을 확인하며, 프로세스 강제 종료 후 진행 중인 증명을 복원하는 동작은 별도 검증 대상입니다.

### 용량과 빌드

기기별 요청, 오류 분류, 상태 ID와 응답은 [GardenExp 기기 로그](results/android-session.txt)에 있습니다.

| 항목 | 바이트 |
| --- | ---: |
| Android arm64 `libgarden.so` (strip 후) | 172,347,728 |
| `gardendata.zip` | 2,365,586 |
| 기기에 푼 데이터 (MANIFEST.json 포함) | 9,410,479 |
| 실기기와 에뮬레이터에 설치한 debug APK (실험 1+2) | 189,775,164 |
| `liblean.so`만 제외한 debug APK (실험 1 데이터 포함) | 127,856,446 |
| 실험 1 실행 파일과 데이터까지 제외한 debug APK | 76,090,245 |

용량 비교용 APK 두 개는 임시 프로젝트에서 실제로 다시 패키징했습니다. Gradle 입력에서 해당 네이티브 파일과 데이터만 제외했고 Kotlin 코드는 같습니다.

실험 1의 패치된 런타임과 GMP를 재사용했습니다. 제공된 `garden/tools/build-android.sh`와 두 Kotlin 파일은 받은 내용 그대로 빌드했습니다. 앱에 `GardenServer.kt`와 `GardenExpActivity.kt`를 복사하고 매니페스트에 측정 Activity를 등록했습니다. `.gitignore`에는 생성되는 `gardendata.zip`을 추가했습니다. Mac에서 재생성한 데이터 묶음의 SHA-256은 `dc0418fbacfd44cf7af71fd60b371d45144439efe358c5f5f3bf8d8d1d6461e3`로 인계된 ZIP과 일치합니다.
