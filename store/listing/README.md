# 스토어 등록 문구

폴더 이름은 Play 의 언어 코드다. `tools/play/publish.py listing` 이 글(`title.txt`, `short_description.txt`, `full_description.txt`)을 Play 에 맞춘다.

- `en-US`, `ko-KR`, `ja-JP`, `zh-CN`, `es-ES`: 글과 그림(`phone/`, `feature.png`)이 있다.
- `de-DE`, `fr-FR`, `pt-BR`, `ru-RU`, `id`: 1.21 과 함께 글만 올렸다(2026-12-14). 그림이 없어 Play 가 기본 언어(영어)의 그림을 보여 준다.
  그 언어의 화면 캡처와 `feature.png` 는 `store/raw/README.md` 의 방법으로 만들어 넣으면 된다. `captions.txt` 는 그때 쓸 문구다.

숫자(월드 25, 판 384, 카드 221)는 1.19 때의 것이다. 1.20 에서 판이 514 로 늘었는데 아직 고치지 않았다.
기존 다섯 언어 글 끝의 "지원 언어" 줄도 아직 다섯 언어다. 새 다섯 언어의 글은 열 언어로 적었다.
