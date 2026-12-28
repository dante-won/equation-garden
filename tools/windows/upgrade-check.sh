#!/bin/bash
# 예전 버전 위에 새 버전을 덮어 깔아, 진행 기록이 그대로인지 본다(Git Bash, 에뮬레이터가 켜져 있어야 한다).
#
#   bash tools/windows/upgrade-check.sh <예전 APK> <새 APK> <세이브 폴더> [세이브 이름…]
#
#   예전 APK     출시한 버전의 태그(v1.1)를 받아 만든 APK
#   새 APK       지금 작업 트리로 만든 APK. 예전 것과 같은 열쇠로 서명돼 있어야 덮어 깔린다
#                (둘 다 디버그판이거나, 둘 다 출시 열쇠로 서명한 출시판. 에뮬레이터용이므로 x86_64 를 담는다)
#   세이브 폴더  본보기 세이브의 SQL 이 든 곳. WSL 에서
#                ./gradlew :core:model:test --tests '*UpgradeTest*' -Pgarden.saves.out=<폴더>
#                로 만들면 <폴더>/<버전>/<이름>.sql 이 생긴다. 그 <폴더>/<버전> 을 넘긴다
#   세이브 이름  몇 개만 볼 때. 없으면 폴더의 것을 모두 본다
#
# 세이브마다: 앱을 지우고 예전 APK 를 깐다 → 세이브를 넣고 켠다 → 새 APK 를 덮어 깐다 → 켠다.
# 덮어 깔기 앞뒤의 기록(stage_record, draft, loadout)이 한 글자라도 다르거나 앱이 죽으면 실패로 센다.
# 기기가 둘 이상 붙어 있으면 ANDROID_SERIAL 로 하나를 고른다(docs/WINDOWS-VERIFY.md). 없으면 시작하지 않는다.
# 캡처는 $UPGRADE_OUT(없으면 ./upgrade-shots)에 <이름>-1-old.png, <이름>-2-new.png 로 쌓인다. 정원의 나무와 별을 눈으로 견준다.
export MSYS_NO_PATHCONV=1 PYTHONIOENCODING=utf-8
OLD=$1; NEW=$2; SAVES=$3; shift 3 || { sed -n '2,17p' "$0"; exit 2; }
PKG=org.comseung.mylean
ADB="${ADB:-$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe}"
OUT="${UPGRADE_OUT:-./upgrade-shots}"
mkdir -p "$OUT"
NAMES=("$@")
if [ ${#NAMES[@]} -eq 0 ]; then
  for f in "$SAVES"/*.sql; do NAMES+=("$(basename "$f" .sql)"); done
fi

# 디버그판은 run-as 로, 출시판은 su 로 앱의 데이터에 들어간다(garden33 은 google_apis 이미지라 su 가 된다).
indb() {
  if "$ADB" shell "run-as $PKG true" > /dev/null 2>&1; then
    "$ADB" shell "run-as $PKG sh -c '$1'"
  else
    "$ADB" shell "su 0 sh -c 'cd /data/data/$PKG && $1'"
  fi
}
records() {
  indb "sqlite3 databases/garden.db \"select * from stage_record order by stageId; select * from draft order by stageId; select * from loadout;\""
}
front() { "$ADB" shell dumpsys activity activities | grep -q "ResumedActivity.*$PKG/"; }
launch() {
  "$ADB" shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
  for _ in $(seq 40); do front && break; sleep 0.5; done
  sleep "$1"
}
# 앱을 켜고 화면이 앞에 올 때까지 기다린다(길어야 20초). 그 뒤 $1 초는 정원이 그려지고 기록이 읽히는 시간이다.
# 기다린 뒤에 앱이 앞에 없으면(런처가 찍힌 적이 있다) 한 번 더 켠다. 죽어서 없는 것은 crashed 가 따로 잡는다.
start() {
  "$ADB" logcat -c
  launch "${1:-3}"
  front || launch "${1:-3}"
}
# 처음 켠 앱이 데이터베이스를 만들 때까지 기다린다(길어야 20초).
dbready() {
  for _ in $(seq 40); do
    [ -n "$(indb "sqlite3 databases/garden.db \"select name from sqlite_master where name=\\\"stage_record\\\"\"" 2> /dev/null)" ] && return 0
    sleep 0.5
  done
  return 1
}
crashed() { "$ADB" logcat -d -s AndroidRuntime:E | grep -q "FATAL EXCEPTION"; }
shot() { front || why="$why $1 캡처 때 앱이 앞에 없었다."; "$ADB" exec-out screencap -p > "$OUT/$1.png"; }

if [ -z "$ANDROID_SERIAL" ] && [ "$("$ADB" devices | grep -c "device$")" -ne 1 ]; then
  echo "붙어 있는 기기가 하나가 아니다. ANDROID_SERIAL 로 고른다:"; "$ADB" devices; exit 2
fi
"$ADB" shell "input keyevent KEYCODE_WAKEUP; svc power stayon true" > /dev/null
bad=0
for name in "${NAMES[@]}"; do
  sql="$SAVES/$name.sql"
  [ -f "$sql" ] || { echo "$name: 세이브가 없다 ($sql)"; bad=$((bad+1)); continue; }
  why=""
  "$ADB" uninstall $PKG > /dev/null 2>&1
  "$ADB" install -t "$OLD" > /dev/null || { echo "$name: 예전 APK 가 깔리지 않는다"; bad=$((bad+1)); continue; }
  start 1                                   # 데이터베이스가 생기게 한 번 켠다
  dbready || why="$why 예전 버전이 데이터베이스를 만들지 않았다."
  "$ADB" shell am force-stop $PKG
  "$ADB" push "$sql" /data/local/tmp/save.sql > /dev/null
  indb "sqlite3 databases/garden.db < /data/local/tmp/save.sql"
  indb "sqlite3 databases/garden.db \"insert or replace into settings(name,value) values(\\\"intro.seen\\\",\\\"true\\\")\""
  start 3
  crashed && why="$why 예전 버전이 세이브를 넣자 죽었다."
  shot "$name-1-old"
  "$ADB" shell am force-stop $PKG
  before="$(records)"
  [ -n "$before" ] || why="$why 세이브가 들어가지 않았다."
  if ! "$ADB" install -r -t "$NEW" > "$OUT/$name-install.txt" 2>&1; then
    why="$why 덮어 깔리지 않는다($(tail -1 "$OUT/$name-install.txt"))."
  else
    start 4
    crashed && why="$why 새 버전이 켜지다 죽었다."
    shot "$name-2-new"
    "$ADB" shell am force-stop $PKG
    after="$(records)"
    if [ "$before" != "$after" ]; then
      why="$why 기록이 달라졌다."
      diff <(echo "$before") <(echo "$after") > "$OUT/$name-records.diff"
    fi
  fi
  if [ -n "$why" ]; then echo "$name: 실패.$why"; bad=$((bad+1)); else echo "$name: 기록 $(echo "$before" | wc -l)줄 그대로"; fi
done
echo "실패: $bad"
[ $bad -eq 0 ]
