#!/bin/bash
# 스토어 그림에 쓰는 Noto Sans 글꼴(OFL)을 tools/store/.fonts 로 받는다. 글꼴은 git 에 넣지 않는다.
cd "$(dirname "$0")" && mkdir -p .fonts && cd .fonts
for f in "Noto+Sans" "Noto+Sans+KR" "Noto+Sans+JP" "Noto+Sans+SC"; do
  n=${f//+/}
  [ -s "$n-800.ttf" ] && continue
  # 오래된 브라우저인 척하면 통짜 ttf 주소를 준다
  css=$(curl -fsS -A "Mozilla/5.0 (Linux; Android 4.4)" "https://fonts.googleapis.com/css2?family=$f:wght@500;800")
  i=0; for u in $(echo "$css" | grep -o 'https://[^)]*'); do
    curl -fsS "$u" -o "$n-$([ $i = 0 ] && echo 500 || echo 800).ttf"; i=1
  done
done
ls -la
