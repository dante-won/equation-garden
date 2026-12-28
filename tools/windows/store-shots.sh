#!/bin/bash
# 스토어에 올릴 화면 캡처와 플레이 영상의 원본을 찍는다(Git Bash. 에뮬레이터 garden33, 1080x2400, 앱이 깔려 있어야 한다).
# 고른 판과 상태, 다시 찍는 순서는 store/raw/README.md 에 있다.
#
#   bash tools/windows/store-shots.sh setup                 상태 표시줄을 데모 모드로(9:41, 배터리 100, 알림 없음), 애니메이션 켜기, 밝은 모드
#   bash tools/windows/store-shots.sh shots ko en ja zh es  언어마다 여섯 장면 -> store/raw/<언어>/<번호>-<이름>.png
#   bash tools/windows/store-shots.sh video ko en           언어마다 네 장면 -> store/raw/video/<언어>-<이름>.mp4
#   bash tools/windows/store-shots.sh restore               데모 모드, 터치 표시, 앱 언어, 시계를 원래대로
#
# 진행 기록은 seed.py 로 심는다. 디버그판이면 run-as 로, 출시판이면 su 0 으로 넣는다(google_apis 에뮬레이터는 su 가 된다).
# 단추는 ui-lang.py 가 리소스 이름으로 찾으므로 어느 언어에서나 같은 장면이 나온다.
# 정원의 하늘은 폰의 시각을 따른다. 정원을 찍기 전에 시각을 맞춘다(clock). 상태 표시줄의 시계는 데모 모드라 9:41 그대로다.
export MSYS_NO_PATHCONV=1 PYTHONIOENCODING=utf-8
HERE="$(cd "$(dirname "$0")" && pwd)"
# Git Bash 의 /c/... 경로는 MSYS_NO_PATHCONV 를 켜면 Windows 의 python 과 adb 가 읽지 못한다. C:/... 로 바꿔 둔다.
command -v cygpath > /dev/null && HERE="$(cygpath -m "$HERE")"
ROOT="$(cd "$HERE/../.." && { pwd -W 2> /dev/null || pwd; })"
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
PKG=org.comseung.mylean
RAW="${STORE_RAW:-$ROOT/store/raw}"
WORLDS="$ROOT/lean-exp2/garden/export/worlds.json"
ALL=intro,seed,add,sub,mul,pow,implication,cancel,inequality,integer,canopy,order,parity,suborder,group,hom,commute,plus,ring,expand,and,or,not,set,em
L=ko

ui() { python "$HERE/ui-lang.py" "$L" "$@" || { echo "FAILED: ui $*"; exit 1; }; }

# seed "<월드들>" [판…] [draft=<판>:<n>] [clear=settings]: 그 진행을 넣는다. 「정돈」 장착은 비우고 게임 소개는 본 것으로 한다. 앱은 멈춘 채로 둔다.
seed() {
  python "$HERE/seed.py" "$WORLDS" "$HERE/.seed.sql" "$@" clear=loadout set=intro.seen=true > /dev/null
  "$ADB" shell am force-stop $PKG
  "$ADB" push "$HERE/.seed.sql" /data/local/tmp/seed.sql > /dev/null
  rm -f "$HERE/.seed.sql"
  if "$ADB" shell "run-as $PKG id" 2> /dev/null | grep -q "uid="; then
    "$ADB" shell "run-as $PKG sh -c 'sqlite3 databases/garden.db < /data/local/tmp/seed.sql'"
  else
    "$ADB" shell "su 0 sh -c 'sqlite3 /data/data/$PKG/databases/garden.db < /data/local/tmp/seed.sql'"
  fi
}

# clock 1800: 폰의 시각을 오늘 18:00 으로. 정원의 하늘만 바뀐다.
clock() { "$ADB" shell "settings put global auto_time 0; su 0 sh -c 'date \$(date +%m%d)$1\$(date +%Y).00'" > /dev/null; }

demo() {
  local B="am broadcast -a com.android.systemui.demo -e command"
  "$ADB" shell "settings put global sysui_demo_allowed 1; $B enter; $B clock -e hhmm 0941; $B battery -e level 100 -e plugged false; $B network -e wifi show -e level 4; $B network -e mobile show -e datatype none -e level 4; $B notifications -e visible false" > /dev/null
}

setup() {
  "$ADB" shell "input keyevent KEYCODE_WAKEUP; svc power stayon true; settings put global window_animation_scale 1; settings put global transition_animation_scale 1; settings put global animator_duration_scale 1; settings put system show_touches 0; cmd uimode night no" > /dev/null
  demo
}

restore() {
  "$ADB" shell "am broadcast -a com.android.systemui.demo -e command exit; settings put global sysui_demo_allowed 0; settings put system show_touches 0; cmd uimode night no; cmd locale set-app-locales $PKG --locales ''" > /dev/null
  "$ADB" shell "su 0 date -u $(date -u +%m%d%H%M%Y.%S); settings put global auto_time 1" > /dev/null
}

# STORE_ONLY="03 04" 처럼 주면 그 장면만 찍는다.
want() { [ -z "${STORE_ONLY:-}" ] || [[ " $STORE_ONLY " == *" $1 "* ]]; }

# 여섯 장면. 판마다 진행을 다시 심고 앱을 새로 켠다.
shots() {
  L=$1; local O="$RAW/$L"; mkdir -p "$O"
  ui setlang $L
  demo

  # 05-guide: 처음 켠 상태의 입문 1판. 안내가 택틱 단추 rfl 을 가리킨다(안내 2/3).
  want 05 && seed "" clear=settings && \
    ui start 7 garden tapsx garden_start sleep 3 taps intro_ok sleep 1.2 taps coach_next sleep 1.5 shotto "$O/05-guide.png"

  # 01-proof: 거듭제곱의 「연습: 탑 뒤집기」 (a ^ m) ^ n = (a ^ n) ^ m. rw [← pow_mul] 을 한 번 둔 뒤, 조립대에 같은 수를 한 번 더 올린 순간.
  # 손패는 거듭제곱 월드 탭의 끝(zero_pow_succ, pow_add, pow_mul). 영어와 스페인어에서 카드 띠의 출신이 잘리지 않는 월드다.
  want 01 && seed intro,seed,add,mul pow.1 pow.2 pow.3 pow.4 pow.5 pow.two_pow_succ pow.6 pow.7 pow.sq_tower pow.8 draft=pow.9:1 && \
    ui start 7 garden world pow tapsx garden_continue sleep 3 try intro_ok chip rw handtab pow handswipe left 3 hyp pow_mul tapx "←" sleep 1.5 shotto "$O/01-proof.png"

  # 02-check: 함의 숲 7판(방정식 풀기) x + 1 = 2 → x = 1. 가정 h 를 한 번 바꿔 쓴 뒤, rw [add_one] at h 를 올려 바뀔 자리가 칠해진 순간.
  want 02 && seed intro,seed,add,mul implication.1 implication.2 implication.chain implication.3 implication.take_polish implication.4 implication.sub_one draft=implication.5:1 && \
    ui start 7 garden world implication tapsx garden_continue sleep 3 try intro_ok chip rw card add_one target h handswipe right 3 sleep 1.5 shotto "$O/02-check.png"

  # 03-newcard: 덧셈 5판(순서 바꾸기)을 깬 직후. 새 정리 카드 add_comm 과 별. 03b 는 그 앞의 카드 소개 화면.
  want 03 && seed intro,seed add.1 add.2 add.3 add.4 add.three_add_one draft=add.5:7 && \
    ui start 7 garden world add tapsx garden_continue sleep 3 try intro_ok play rfl sleep 2.5 shotto "$O/03b-reveal.png" try reveal_dismiss sleep 3.5 shotto "$O/03-newcard.png"

  # 04-worlds: 모든 월드를 깬 자연수 나무의 정원, 노을(18:00). 처음 켜면 "새 나무가 열렸어요" 와 함께 정원 지도(나무 셋)가 뜬다.
  #   그 화면을 04b-trees 로 찍어 두고(후보), 닫은 뒤의 정원을 04 로 찍는다.
  # 06-cards: 같은 진행의 인벤토리. 도감 탭을 덧셈 묶음이 맨 위에 오게 민 화면. 위에 예쁘게 보기(x²) 단추가 보인다.
  if want 04 || want 06; then
    seed $ALL
    clock 1800
    ui start 7 garden sleep 2
    want 04 && ui shotto "$O/04b-trees.png"
    ui try action_close sleep 2
    want 04 && ui shotto "$O/04-worlds.png"
    want 06 && ui tab inventory sleep 1 \
       swipe 900 268 200 268 swipe 900 268 200 268 swipe 900 268 200 268 swipe 900 268 200 268 swipe 900 268 200 268 \
       swipe 900 268 200 268 swipe 900 268 200 268 swipe 900 268 200 268 swipe 900 268 200 268 swipe 900 268 200 268 \
       taps inventory_dex sleep 1 scrollto "10 / 10" 372 sleep 1 shotto "$O/06-cards.png"
  fi
  echo "$L: $(ls "$O" | tr '\n' ' ')"
}

# --- 영상 ---
# 장면마다 pre_<장면> 이 진행을 심어 첫 화면까지 가고(녹화하지 않는다), act_<장면> 이 누를 것을 적는다.
# film 은 act 를 한 번 예행해 터치 자리를 적어 두고(화면을 읽어 가며 누르므로 느리다), pre 로 상태를 되돌린 뒤
# 녹화하면서 적어 둔 터치를 사람 손의 간격으로 되풀이한다(ui-lang.py replay). 터치 표시는 녹화하는 동안만 켠다.

# a-first: 앱을 켜서 정원이 보이고, 입문 1판에 들어가 안내를 따라 깬다.
pre_a() { seed "" clear=settings; clock 0800; ui start 7 garden stop; }
open_a() { "$ADB" shell am start -n $PKG/.MainActivity > /dev/null; sleep 2.6; }
act_a() {
  [ -n "$UI_LANG_TAPLOG" ] && ui start 7
  ui pause 0.6 tapsx garden_start pause 2.2 taps intro_ok pause 1.4 taps coach_next pause 1.2 chip rfl pause 1.2 apply pause 2.0
}

# b-play: 거듭제곱 3판 「연습: 제곱」 a ^ 2 = a * a 를 처음부터 끝까지. 새 정리 카드 pow_two 의 소개와 별까지.
# 2 를 펼치고(two_eq_succ_one), 거듭제곱의 규칙 pow_succ, 앞 판에서 얻은 pow_one, 끝으로 rfl. 카드는 모두 손패에 보이는 것을 누른다.
pre_b() {
  seed intro,seed,add,mul pow.1 pow.2
  ui start 7 garden world pow tapsx garden_continue sleep 3 try intro_ok
}
act_b() {
  ui pause 0.5 chip rw hyp two_eq_succ_one apply pause 0.6 chip rw handtab pow hyp pow_succ apply pause 0.6 \
     chip rw hyp pow_one apply pause 0.6 chip rfl apply pause 4.5 try reveal_dismiss pause 3.5
}

# c-garden: 정수론 월드의 보스를 깬 클리어 화면에서 「정원으로」 → 아홉 월드가 모두 켜진 정원 → 거듭제곱 월드의 긴 지도를 아래로, 다시 위로 훑는다.
# (정원 화면은 한 화면에 다 들어와 밀리지 않는다. 위아래로 미는 것은 월드 지도다.)
pre_c() {
  seed intro,seed,add,mul,pow,implication,cancel,inequality integer.1 integer.2 integer.3 integer.4 integer.5 integer.6 integer.7 integer.8 integer.textbook integer.c1 integer.c2 draft=integer.9:9
  clock 1800
  ui start 7 garden world integer tapsx garden_continue sleep 3 try intro_ok chip apply handtab integer card even_add_self apply sleep 3 try reveal_dismiss sleep 3
}
act_c() {
  ui pause 1.0 taps clear_to_garden pause 4.0 world pow pause 0.6 taps garden_open_map pause 1.8 \
     drag 540 1700 540 900 1500 0 pause 1.4 drag 540 900 540 1700 1500 0 pause 1.5
}

# d-cards: 인벤토리를 열어 도감을 훑고 add_comm 카드를 눌러 설명(뒷면)을 본다.
pre_d() { seed $ALL; clock 1800; ui start 7 garden; }
act_d() {
  ui pause 0.4 tab inventory pause 0.4 drag 950 268 150 268 250 0 drag 950 268 150 268 250 0 taps inventory_dex pause 0.5 \
     drag 540 1700 540 800 1300 150 pause 0.5 tapx add_comm pause 3.5
}

# finish <찍은 것> <내놓을 것> <앞에서 자를 초>: 고정 60fps, CRF 18 로 다시 인코딩한다.
# screenrecord 는 화면이 바뀔 때만 프레임을 남겨서, 마지막 화면이 멈춰 있던 시간이 영상에서 빠진다. 마지막 화면을 1.5초 이어 붙인다.
finish() {
  ffmpeg -hide_banner -loglevel error -y -ss "$3" -i "$1" -vf "fps=60,tpad=stop_mode=clone:stop_duration=1.5" \
    -c:v libx264 -preset slow -crf 18 -pix_fmt yuv420p -movflags +faststart -an "$2"
}

film() {
  local k=$1 name=$2 gap=$3 out="$RAW/video/$L-$2.mp4" log="$HERE/.taps-$1.txt" raw="$HERE/.rec-$1.mp4"
  mkdir -p "$RAW/video"; rm -f "$log"
  # 터치는 진짜 입력 장치로 넣는다(touch.sh). input tap 으로 넣은 터치는 터치 표시에 그려지지 않는다.
  tr -d '\r' < "$HERE/touch.sh" > "$HERE/.touch.sh"; "$ADB" push "$HERE/.touch.sh" /data/local/tmp/touch.sh > /dev/null; rm -f "$HERE/.touch.sh"
  export UI_LANG_RAW=$("$ADB" shell "su 0 getevent -pl" 2> /dev/null | tr -d '\r' | awk '/add device/{d=$4} /name:/{if($2=="\"virtio_input_multi_touch_1\"")print d}')
  [ -n "$UI_LANG_RAW" ] || { echo "no touch device"; exit 1; }
  "$ADB" shell settings put system show_touches 0
  pre_$k
  UI_LANG_TAPLOG="$log" act_$k                       # 예행: 터치 자리를 적는다
  pre_$k
  "$ADB" shell settings put system show_touches 1
  "$ADB" shell "screenrecord --size 1080x2400 --bit-rate 20000000 --time-limit 90 /sdcard/store.mp4" &
  local rec=$!
  sleep 1.5
  [ "$(type -t open_$k)" = function ] && open_$k
  ui replay "$log" $gap
  sleep 0.8
  "$ADB" shell pkill -INT screenrecord; wait $rec; sleep 1
  "$ADB" shell settings put system show_touches 0
  unset UI_LANG_RAW
  "$ADB" pull /sdcard/store.mp4 "$raw" > /dev/null
  # 앱을 켜는 장면(a)은 런처가 찍힌 앞부분을 잘라 스플래시에서 시작하게 한다: 화면이 처음 크게 바뀐 때(앱 창이 뜨기 시작한 때)에서 0.3초 뒤.
  local cut=0.3
  if [ $k = a ]; then
    cut=$(ffmpeg -hide_banner -i "$raw" -vf "select='gt(scene,0.02)',showinfo" -f null - 2>&1 | grep -o "pts_time:[0-9.]*" | head -1 | cut -d: -f2)
    cut=$(awk "BEGIN{print ${cut:-1.5} + 0.3}")
  fi
  finish "$raw" "$out" $cut
  echo "$L-$name: $(grep -c . "$log") lines of touches, cut $cut, $(ffprobe -v error -show_entries format=duration,size -of csv=p=0 "$out" 2> /dev/null)"
  rm -f "$log" "$raw"
}

video() {
  L=$1
  ui setlang $L
  demo
  for s in ${STORE_SCENES:-a b c d}; do
    case $s in a) film a a-first 0.85 ;; b) film b b-play 0.8 ;; c) film c c-garden 0.85 ;; d) film d d-cards 0.85 ;; esac
  done
}

case "${1:-}" in
  setup) setup ;;
  restore) restore ;;
  shots) shift; setup; for l in "$@"; do shots $l; done ;;
  video) shift; setup; for l in "$@"; do video $l; done ;;
  *) sed -n 2,9p "$0" ;;
esac
