#!/bin/bash
# 한 언어로 앱의 화면을 차례로 밟으며 캡처한다(Git Bash, 에뮬레이터가 켜져 있고 디버그판이 깔려 있어야 한다).
# 단추는 tools/windows/ui-lang.py 가 리소스 이름으로 찾으므로 어느 언어에서나 같은 흐름이다.
#
#   bash tools/windows/lang-flow.sh <언어> fresh      앱 데이터를 지우고 처음 켠 흐름: 게임 소개, 정원, 입문 1~5판의 안내, 힌트, 틀린 수, 클리어, 씨앗 1판의 새 규칙 카드
#   bash tools/windows/lang-flow.sh <언어> progress   진행을 넣고 보는 화면: 잠긴 월드, 새 정리 카드, 지도, 뒤쪽 월드의 증명 화면, 카드 서랍, 인벤토리, 카드 뒷면, 「정돈」 장착, 정보 탭
#                                                    (fresh 를 먼저 돌려 게임 소개 창이 닫힌 뒤에 돌린다)
#
# 캡처는 $UI_LANG_OUT(없으면 ./shots)에 <언어>-<이름>.png 로 쌓인다. 한 언어에 5~6분쯤 걸린다.
export MSYS_NO_PATHCONV=1 PYTHONIOENCODING=utf-8
L=$1
HERE="$(cd "$(dirname "$0")" && pwd)"
# Git Bash 의 /c/... 경로는 MSYS_NO_PATHCONV 를 켜면 Windows 의 python 과 adb 가 읽지 못한다. C:/... 로 바꿔 둔다.
command -v cygpath > /dev/null && HERE="$(cygpath -m "$HERE")"
ROOT="$HERE/../.."
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
D="python $HERE/ui-lang.py $L"
# seed "<월드들>" [판…]: 그 월드와 판을 깬 진행을 넣는다. 「정돈」 장착은 비운다. 앱은 멈춘 채로 둔다.
seed() {
  python "$HERE/seed.py" "$ROOT/lean-exp2/garden/export/worlds.json" "$HERE/.seed.sql" "$@"
  echo "DELETE FROM loadout;" >> "$HERE/.seed.sql"
  "$ADB" shell am force-stop org.comseung.mylean
  "$ADB" push "$HERE/.seed.sql" /data/local/tmp/seed.sql > /dev/null
  "$ADB" shell "run-as org.comseung.mylean sh -c 'sqlite3 databases/garden.db < /data/local/tmp/seed.sql'"
  rm -f "$HERE/.seed.sql"
}
set -e
if [ "${2:-fresh}" = fresh ]; then
$D stop clear setlang $L start 9 shot a01-intro1 taps game_intro_next shot a02-intro2 taps game_intro_start sleep 1.5 shot a03-garden
# intro.1
$D tapsx garden_start sleep 2.5 shot b01-newtactic-rfl taps intro_ok sleep 1 shot b02-coach1-goal taps coach_next shot b03-coach1-rfl chip rfl shot b04-coach1-apply apply sleep 1.5 shot b05-clear1
# intro.2
$D taps clear_next sleep 2.5 shot b06-newtactic-rw taps intro_ok sleep 1 shot b07-coach2-hyp taps coach_next shot b08-coach2-rw chip rw shot b09-coach2-card hyp h shot b10-coach2-apply apply sleep 1.2 shot b11-coach2-rfl chip rfl shot b12-coach2-finish apply sleep 1.5 shot b13-clear2
# intro.3
$D taps clear_next sleep 2.5 shot b14-coach3-two taps coach_next shot b15-coach3-rw chip rw shot b16-coach3-card hyp h1 shot b17-coach3-apply apply sleep 1.2 shot b18-coach3-rest taps coach_next sleep 0.5 play "rw [h2]" play rfl sleep 1 shot b19-clear3
# intro.4
$D taps clear_next sleep 2.5 shot b20-newfeature taps intro_ok sleep 1 shot b21-coach4-why taps coach_next shot b22-coach4-rw chip rw shot b23-coach4-card hyp h1 shot b24-coach4-reverse tapx "←" shot b25-coach4-apply apply sleep 1.2 shot b26-coach4-rest taps coach_next sleep 0.5 play "rw [h2]" play rfl sleep 1 shot b27-clear4
# intro.5: hints, a wrong move, the boss clear
$D taps clear_next sleep 2.5 shot b28-boss tapsx hint sleep 1 shot c01-hint1 taps hint sleep 1 shot c02-hint2 taps hint sleep 1 shot c03-hint3 taps hint sleep 1 shot c04-hint4 play "rw [h2]" sleep 0.5 shot c05-wrong try message_more sleep 0.8 shot c06-wrong-more
$D tapsx proof_tray_clear play "rw [h1]" play "rw [← h2]" play "rw [h3]" play rfl sleep 1.5 shot c07-clear-boss
# back to the garden, seed.1 with its new rule cards
$D taps clear_to_garden sleep 3 shot d01-garden-seed tapsx garden_start sleep 2.5 shot d02-newrules
else
# --- S1: intro done, seed 1-3 done
seed intro seed.1 seed.2 seed.3
$D setlang $L start 7 try intro_ok try game_intro_next try game_intro_start shot e01-garden-s1 world integer sleep 0.5 shot e02-locked-many world mul sleep 0.5 shot e03-locked-one world seed
$D tapsx garden_continue sleep 2.5 try intro_ok shot e04-seed4 play "rw [one_eq_succ_zero]" play "rw [add_succ]" shot e05-seed4-mid play "rw [add_zero]" play rfl sleep 1.2 shot e06-reveal try reveal_dismiss sleep 1.2 shot e07-clear-newcard
# --- S2: everything but the last worlds
seed intro,seed,add,mul,pow,implication,cancel,inequality integer.1 integer.2 integer.3
$D start 7 try intro_ok shot f01-garden-s2 world add sleep 0.5 shot f02-sheet-done taps garden_open_map sleep 2 shot f03-map-add lantern 9 shot f04-map-boss lantern 5 shot f05-map-reward lantern 10 shot f06-map-challenge lantern 4 shot f07-map-practice
$D back sleep 1 world pow sleep 0.5 taps garden_open_map sleep 2 shot f08-map-pow lantern 3 shot f09-map-pow3 swipe 540 600 540 1500 sleep 1 shot f10-map-pow-top
$D back sleep 1 world integer sleep 0.5 shot f11-sheet-now tapsx garden_continue sleep 2.5 try intro_ok shot g01-proof-integer4 tapsx hint sleep 1 shot g02-hint-lit taps hint sleep 1 shot g03-hint-cost
$D chip use sleep 0.5 shot g06-use tapsx proof_tray_clear chip obtain sleep 0.5 shot g07-obtain chip apply sleep 0.5 shot g08-apply chip induction sleep 0.5 shot g09-induction tapsx proof_tray_clear tapsx drawer_open sleep 1 shot g04-drawer long dvd_zero shot g05-cardpage tapsx back_close sleep 0.5 back sleep 0.5 back sleep 1.5
$D tab inventory shot h01-inventory tapx dvd_zero sleep 1 shot h02-cardback tapsx back_close sleep 0.5 swipe 900 268 200 268 sleep 0.5 swipe 900 268 200 268 sleep 0.5 swipe 900 268 200 268 sleep 0.5 swipe 900 268 200 268 sleep 0.5 swipe 900 268 200 268 sleep 0.5 swipe 900 268 200 268 shot h03-inventory-tabs taps inventory_dex sleep 1 shot h07-dex
$D taps tidy_open sleep 1.5 shot h04-tidy tapx pow_zero tapx pow_one sleep 0.5 shot h05-tidy-equipped tapsx tidy_back sleep 1 tapsx inventory_search sleep 0.8 shot h06-search tapsx inventory_search_close
$D tab settings sleep 1 shot i01-about swipe 540 1800 540 600 shot i02-about-end
# the Tidy button in a level where the equipped cards work (pow.2)
$D tab garden sleep 1 world pow sleep 0.5 taps garden_open_map sleep 2 lantern 2 shot j01-map-pow2 tapg map.action.again sleep 2.5 try intro_ok shot j02-pow2 chipg tidy.label sleep 0.8 shot j03-tidy-ready
fi
