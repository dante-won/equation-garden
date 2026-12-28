#!/bin/bash
# 홍보 영상을 만든다: bash tools/store/promo.sh ko en
# store/raw/video/<lang>-{a-first,b-play,c-garden,d-cards}.mp4 를 문구가 든 틀(1920x1080)에 넣어 이어 붙인다.
# 나오는 것: store/video/promo-<lang>.mp4. 앱의 정원 곡(bgm_garden.ogg)을 깐다. YouTube 에 올려 그 주소를 스토어에 넣는다.
set -e
cd "$(dirname "$0")/../.."
SPEED=${SPEED:-1.35}                 # 녹화를 이만큼 빠르게
BGM=shared/src/androidMain/res/raw/bgm_garden.ogg
mkdir -p store/video
for L in "$@"; do
  node tools/store/compose.cjs "$L" video >/dev/null
  B=store/build/video/$L; parts=()
  still() { ffmpeg -v error -y -loop 1 -t "$2" -i "$B/title.png" -vf "fps=30,format=yuv420p,fade=t=in:d=0.4,fade=t=out:st=$(echo "$2-0.4" | bc):d=0.4" -c:v libx264 -crf 18 "$B/$1.mp4"; parts+=("$1.mp4"); }
  still intro 2.2
  for seg in a-first b-play d-cards c-garden; do
    s=${seg%%-*}; in=store/raw/video/$L-$seg.mp4
    # 화면이 처음과 마지막으로 바뀐 때를 찾아 앞뒤의 멈춘 구간을 잘라 낸다
    t=$(ffmpeg -hide_banner -i "$in" -vf "select='gt(scene,0.003)',showinfo" -f null - 2>&1 | grep -o "pts_time:[0-9.]*" | cut -d: -f2)
    a=$(echo "$t" | head -1); z=$(echo "$t" | tail -1)
    a=$(echo "x=$a-0.4; if (x<0) 0 else x" | bc -l); d=$(echo "$z+1.2-$a" | bc -l)
    ffmpeg -v error -y -ss "$a" -t "$d" -i "$in" -i "$B/frame-$s.png" -filter_complex \
      "[0:v]setpts=PTS/$SPEED,fps=30,scale=450:1000[v];color=c=black:s=1920x1080:r=30[bg];[bg][v]overlay=330:40:shortest=1[x];[x][1:v]overlay=0:0,format=yuv420p,fade=t=in:d=0.3[o]" \
      -map "[o]" -c:v libx264 -crf 18 "$B/$s.mp4"
    parts+=("$s.mp4")
  done
  still outro 2.8
  printf "file '%s'\n" "${parts[@]}" > "$B/list.txt"
  ffmpeg -v error -y -f concat -safe 0 -i "$B/list.txt" -c copy "$B/silent.mp4"
  # 곡은 처음부터 영상 길이만큼 쓰고, 끝 2초 동안 줄인다
  len=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$B/silent.mp4")
  ffmpeg -v error -y -i "$B/silent.mp4" -i "$BGM" -filter_complex \
    "[1:a]atrim=0:$len,afade=t=in:d=0.5,afade=t=out:st=$(echo "$len-2" | bc -l):d=2,volume=3dB[a]" \
    -map 0:v -map "[a]" -c:v copy -c:a aac -b:a 192k -shortest -movflags +faststart "store/video/promo-$L.mp4"
  echo "store/video/promo-$L.mp4 $(ffprobe -v error -show_entries format=duration -of csv=p=0 "store/video/promo-$L.mp4")s"
done
