#!/bin/bash
# usage: motion-sheet.sh <in.mp4> <t0> <t1> <out.png> [cols] [crop w:h:x:y] [step] [frame width]
# 녹화의 t0~t1 초 사이 프레임을 모두(또는 step 장마다 한 장) 한 장에 늘어놓고 프레임마다 시각을 적는다.
IN=$1; T0=$2; T1=$3; OUT=$4; C=${5:-10}; CROP=${6:-}; STEP=${7:-1}; W=${8:-270}
N=$(ffmpeg -hide_banner -i "$IN" -vf "select='between(t,$T0,$T1)',showinfo" -f null - 2>&1 | grep -c "pts_time")
K=$(( (N + STEP - 1) / STEP )); R=$(( (K + C - 1) / C )); [ $R -lt 1 ] && R=1
ffmpeg -y -loglevel error -i "$IN" -vf "select='between(t,$T0,$T1)',select='not(mod(n,$STEP))',${CROP:+crop=$CROP,}scale=$W:-1,drawtext=fontfile=C\:/Windows/Fonts/consola.ttf:text='%{pts\:hms}':x=4:y=h-22:fontsize=18:fontcolor=white:box=1:boxcolor=black@0.6,tile=${C}x${R}" -vsync 0 -frames:v 1 "$OUT" 2>&1 | grep -v Fontconfig
echo "frames=$N shown=$K rows=$R -> $OUT"
