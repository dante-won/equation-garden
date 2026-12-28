#!/bin/bash
# usage: motion-rec.sh <out.mp4> <seconds> <ui.py args...>
# Git Bash 에서 쓴다. ui.py 가 앱을 누르는 동안 에뮬레이터 화면을 녹화해 <out.mp4> 로 가져온다.
# 끝에 화면이 바뀐 시각(초)을 적어 주니, 그 둘레를 motion-sheet.sh 로 펼쳐 본다.
export MSYS_NO_PATHCONV=1 PYTHONIOENCODING=utf-8
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
HERE="$(cd "$(dirname "$0")" && { pwd -W 2>/dev/null || pwd; })"
OUT=$1; S=$2; shift 2
"$ADB" shell screenrecord --time-limit "$S" --bit-rate 16000000 /sdcard/motion.mp4 &
REC=$!
sleep 1.5
python "$HERE/ui.py" "$@"
wait $REC
sleep 0.5
"$ADB" pull /sdcard/motion.mp4 "$OUT" | tail -1
ffmpeg -hide_banner -i "$OUT" -vf "select='gt(scene,0.004)',showinfo" -f null - 2>&1 | grep -o "pts_time:[0-9.]*" | tr '\n' ' '; echo
