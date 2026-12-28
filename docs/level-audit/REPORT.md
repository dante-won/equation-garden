# 레벨 점검 리포트

`lean-exp2/garden/tools/level_audit.py` 가 만든 파일입니다. 손으로 고치지 마세요. 콘텐츠 `c849cc8741cc8833`, 스테이지 240판.

- 분기 수와 최단 수는 카드 UI 가 만들 수 있는 수만 흉내 낸 Python 모델로 셌습니다. 모범 풀이의 모든 자리에서 모델과 Lean 서버가 같은 화면, 같은 수 목록을 내는지 대조했습니다(Lean 실행 41220번, 어긋난 곳 **0곳**).
- 탐색 한도는 판마다 60초입니다. 한도에서 끊긴 값은 `?` 나 "끊김"으로 적었습니다.
- 모델이 보지 않는 것: `rw … at h`, 직접 입력, 가정에 나오는 변수나 `k` 가 이미 있는 화면에서의 `induction`.

## 읽는 법

- **수(분기)**: 모범 풀이의 각 자리에서, 손패와 택틱 카드로 둘 수 있고 화면이 실제로 바뀌는 서로 다른 수의 개수. `rw [c]`, `rw [← c]`, 자리 고르기(`nth_rw`, 인자 지정), `rfl`, `induction x` 를 모두 셉니다.
- **불**: 그 자리에서 정방향 `rw` 가 통하는 카드와 가정의 수. 앱 손패에서 밝게 보이는 카드 수와 같은 뜻입니다.
- **좋은 수**: 그 수를 두고도 기준 수 안에 끝낼 수 있는 수의 개수. 수와 좋은 수가 같으면 그 자리에서는 무엇을 눌러도 손해가 없습니다.
- **좋은 수 비율**: 자리마다 (좋은 수 ÷ 수)를 내어 평균한 값. 낮을수록 아무거나 눌러서는 기준 수를 못 맞춥니다.
- **외길**: 모든 자리에서 둘 수 있는 수가 2개 이하. **거의 외길**: 자리의 3/4 이상이 그렇습니다. **좁음**: 그 밖에 수의 중앙값이 3 이하. **틀릴 수 없음**: 모든 자리에서 둘 수 있는 수가 전부 좋은 수입니다.
- **정돈**: 그 판의 손패에서 카드 1–3장을 끼운 `simp only [...]`. "1수"는 첫 화면에서 한 번에 끝나는 장착이 있다는 뜻이고, "끼면 N수"는 장착 하나를 정해 모범 풀이 중간중간 「정돈」으로 건너뛸 때의 가장 짧은 길이입니다(모범 풀이 경로 위에서만 찾은 상한).

## 요약

| 판 | 이름 | 종류 | 기준 | 최단 | 손패 | 수(최소·중앙·최대) | 수가 1–2개인 자리 | 불이 0–1장인 자리 | 좋은 수(중앙) | 좋은 수 비율 | 정돈 1수 | 정돈 끼면 | 표시 |
| --- | --- | --- | ---: | --- | ---: | --- | --- | --- | ---: | ---: | --- | --- | --- |
| intro.1 | 같은 건 같다 | theorem | 1 | 1 | 0 | 1·1·1 | 1/1 | 1/1 | 1 | 100% | 없음 | 그대로 | 외길, 틀릴 수 없음 |
| intro.2 | 가정으로 바꿔 쓰기 | theorem | 2 | 2 | 0 | 2·2·2 | 2/2 | 2/2 | 1.5 | 75% | 없음 | 그대로 | 외길 |
| intro.3 | 두 번 바꿔 쓰기 | theorem | 3 | 3 | 0 | 2·2·3 | 2/3 | 3/3 | 2 | 72% | 없음 | 그대로 | 좁음 |
| intro.4 | 거꾸로 바꿔 쓰기 | theorem | 3 | 3 | 0 | 2·2·3 | 2/3 | 2/3 | 2 | 72% | 없음 | 그대로 | 좁음 |
| intro.5 | 보스: 세 갈래 길 | boss | 4 | 4 | 0 | 3·3.5·4 | 0/4 | 3/4 | 2 | 62% | 없음 | 그대로 |  |
| seed.1 | 숫자 펼치기 | theorem | 3 | 3 | 2 | 2·2·3 | 2/3 | 3/3 | 2 | 72% | **있음** 1가지 (다시 풀 때) | 1수 (다시 풀 때) | 좁음, 정돈 1수(다시 풀 때) |
| seed.2 | 0을 더하면 | theorem | 3 | 3 | 3 | 1·1·1 | 3/3 | 3/3 | 1 | 100% | **있음** 4가지 (다시 풀 때) | 1수 (다시 풀 때) | 외길, 틀릴 수 없음, 정돈 1수(다시 풀 때) |
| seed.3 | 다음 수를 더하면 | theorem | 3 | 3 | 4 | 1·2·2 | 3/3 | 3/3 | 1 | 67% | **있음** 3가지 (다시 풀 때) | 1수 (다시 풀 때) | 외길, 정돈 1수(다시 풀 때) |
| seed.4 | 1을 더하면 | theorem | 4 | 4 | 4 | 1·1.5·2 | 4/4 | 4/4 | 1 | 75% | **있음** 1가지 (다시 풀 때) | 1수 (다시 풀 때) | 외길, 정돈 1수(다시 풀 때) |
| seed.5 | 보스: 1 + 1 = 2 | boss | 3 | 3 | 5 | 3·4·4 | 0/3 | 1/3 | 2 | 47% | **있음** 3가지 (다시 풀 때) | 1수 (다시 풀 때) | 정돈 1수(다시 풀 때) |
| add.1 | 0이 앞에 와도 | theorem | 6 | 6 | 5 | 1·2·4 | 3/6 | 6/6 | 1 | 65% | 없음 | 5수 (다시 풀 때) | 좁음 |
| add.2 | 앞에 있는 다음 수 | theorem | 8 | 8 | 6 | 3·4·4 | 0/8 | 7/8 | 1 | 33% | 없음 | 6수 (다시 풀 때) |  |
| add.3 | 연습: 1이 앞에 와도 | practice | 4 | 4 | 7 | 3·3.5·5 | 0/4 | 4/4 | 1 | 28% | **있음** 1가지 (다시 풀 때) | 1수 (다시 풀 때) | 정돈 1수(다시 풀 때) |
| add.4 | 자리 골라 바꾸기 | practice | 6 | 6 | 10 | 4·7.5·17 | 0/6 | 1/6 | 2 | 31% | 없음 | 3수 (다시 풀 때) |  |
| add.three_add_one | 연습: 3 + 1 = 2 + 2 | practice | 5 | 5 | 10 | 6·18·29 | 0/5 | 0/5 | 2 | 18% | 없음 | 2수 (다시 풀 때) |  |
| add.5 | 순서 바꾸기 | theorem | 8 | 8 | 10 | 2·5.5·16 | 3/8 | 5/8 | 2 | 43% | 없음 | 5수 (다시 풀 때) |  |
| add.6 | 괄호 옮기기 | theorem | 9 | 9 | 11 | 6·12·21 | 0/9 | 3/9 | 2 | 17% | 없음 | 7수 (다시 풀 때) |  |
| add.7 | 연습: 뒤의 둘 바꾸기 | practice | 4 | 4 | 12 | 9·9·12 | 0/4 | 0/4 | 2 | 30% | 없음 | 3수 (다시 풀 때) |  |
| add.8 | 연습: 앞의 둘 바꾸기 | practice | 4 | 4 | 13 | 9·10·12 | 0/4 | 2/4 | 3 | 34% | 없음 | 3수 (다시 풀 때) |  |
| add.9 | 보스: 뒤엉킨 덩굴 | boss | 6 | 6 | 14 | 18·18·24 | 0/6 | 0/6 | 3 | 24% | **있음** 13가지 (다시 풀 때) | 1수 (다시 풀 때) | 정돈 1수(다시 풀 때) |
| add.tidy | 연습: 덩굴을 한 번에 | practice | 6 | 6 | 14 | 18·18·24 | 0/6 | 0/6 | 3 | 24% | **있음** 13가지 | 1수 | 정돈 1수 |
| add.c1 | 도전: 2 + 3 = 5 | challenge | 6 | 6 | 15 | 4·7·13 | 0/6 | 1/6 | 2 | 30% | 없음 | 3수 |  |
| add.c2 | 도전: 2를 더하면 | challenge | 4 | 4 | 15 | 7·11·12 | 0/4 | 1/4 | 2 | 18% | 잠김 | – |  |
| add.c3 | 도전: 거꾸로 세우기 | challenge | 4 | 4 | 15 | 11·11·15 | 0/4 | 0/4 | 3 | 33% | 잠김 | – |  |
| add.c4 | 도전: 가운데 둘 바꾸기 | challenge | 4 | 4 | 15 | 18·18·24 | 0/4 | 0/4 | 2 | 12% | 잠김 | – |  |
| add.c5 | 도전: 넷을 거꾸로 | challenge | 6 | 6 | 15 | 18·18·22 | 0/6 | 0/6 | 3 | 24% | 잠김 | – |  |
| mul.1 | 1을 곱하면 | theorem | 5 | 5 | 17 | 2·3·5 | 2/5 | 3/5 | 1 | 36% | 없음 | 2수 | 좁음 |
| mul.2 | 0이 앞에 와도 | theorem | 7 | 7 | 18 | 1·4·8 | 3/7 | 6/7 | 1 | 59% | 없음 | 5수 |  |
| mul.3 | 앞에 있는 다음 수 | theorem | 12 | 12 | 19 | 2·14·27 | 2/12 | 3/12 | 2 | 26% | 없음 | 8수 |  |
| mul.4 | 연습: 두 배 | practice | 4 | 4 | 20 | 2·3.5·5 | 2/4 | 2/4 | 1 | 35% | **있음** 1가지 | 1수 | 정돈 1수 |
| mul.5 | 순서 바꾸기 | theorem | 8 | 8 | 21 | 2·4.5·10 | 3/8 | 4/8 | 2 | 46% | 없음 | 5수 |  |
| mul.6 | 연습: 1이 앞에 와도 | practice | 3 | 3 | 22 | 2·3·4 | 1/3 | 1/3 | 1 | 36% | **있음** 20가지 | 1수 | 좁음, 정돈 1수 |
| mul.7 | 펼치기 | theorem | 11 | 11 | 23 | 6·11·20 | 0/11 | 1/11 | 2 | 16% | 없음 | 7수 |  |
| mul.8 | 연습: 반대쪽 펼치기 | practice | 5 | 5 | 24 | 8·10·12 | 0/5 | 0/5 | 3 | 28% | **있음** 23가지 | 1수 | 정돈 1수 |
| mul.9 | 괄호 옮기기 | theorem | 10 | 10 | 25 | 3·9.5·17 | 0/10 | 2/10 | 2 | 21% | 없음 | 7수 |  |
| pow.10 | 연습: 곱셈에서도 앞의 둘 바꾸기 | practice | 4 | 4 | 26 | 9·9·12 | 0/4 | 2/4 | 2 | 30% | 없음 | 3수 |  |
| pow.11 | 연습: 가운데 둘 바꾸기 | practice | 4 | 4 | 27 | 16·17·21 | 0/4 | 0/4 | 2 | 10% | **있음** 51가지 | 1수 | 정돈 1수 |
| mul.vine | 연습: 곱셈에도 덩굴이 | practice | 6 | 6 | 27 | 16·16.5·21 | 0/6 | 0/6 | 3 | 19% | **있음** 26가지 | 1수 | 정돈 1수 |
| mul.10 | 보스: 네 조각 밭 | boss | 5 | 5 | 27 | 21·28·34 | 0/5 | 0/5 | 2 | 9% | 잠김 | – |  |
| mul.c1 | 도전: 세 배 | challenge | 4 | 4 | 27 | 5·8·9 | 0/4 | 1/4 | 2 | 25% | 잠김 | – |  |
| mul.c2 | 도전: 2 × 2 = 4 | challenge | 7 | 7 | 27 | 5·7·17 | 0/7 | 1/7 | 2 | 29% | 없음 | 4수 |  |
| mul.c3 | 도전: 같은 것 둘 | challenge | 4 | 4 | 27 | 10·12.5·17 | 0/4 | 0/4 | 3 | 26% | 잠김 | – |  |
| mul.c4 | 도전: 한 줄씩 넓힌 밭 | challenge | 6 | 6 | 27 | 23·29·32 | 0/6 | 0/6 | 2.5 | 10% | 없음 | 3수 |  |
| mul.c5 | 도전: 한 칸 큰 정사각형 | challenge | 8 | 8 | 27 | 21·26.5·35 | 0/8 | 0/8 | 2? | 8%? | 없음 | 4수 |  |
| pow.1 | 아무것도 안 곱하면 | theorem | 2 | 2 | 28 | 2·3·4 | 1/2 | 1/2 | 1 | 38% | **있음** 379가지 | 1수 | 좁음, 정돈 1수 |
| pow.2 | 한 번 곱하면 | theorem | 5 | 5 | 29 | 2·4·5 | 2/5 | 3/5 | 1 | 34% | 없음 | 2수 |  |
| pow.3 | 연습: 제곱 | practice | 4 | 4 | 30 | 2·3.5·5 | 2/4 | 2/4 | 1 | 35% | **있음** 1가지 | 1수 | 정돈 1수 |
| pow.4 | 1은 아무리 곱해도 | theorem | 7 | 7 | 31 | 4·7·12 | 0/7 | 3/7 | 1 | 21% | 없음 | 5수 |  |
| pow.5 | 연습: 0을 한 번이라도 곱하면 | practice | 3 | 3 | 32 | 2·4·4 | 1/3 | 2/3 | 1 | 33% | **있음** 31가지 | 1수 | 정돈 1수 |
| pow.two_pow_succ | 연습: 두 배씩 자란다 | practice | 4 | 4 | 33 | 9·9.5·10 | 0/4 | 1/4 | 2 | 19% | **있음** 1가지 | 1수 | 정돈 1수 |
| pow.6 | 지수 더하기 | theorem | 11 | 11 | 33 | 3·8·15 | 0/11 | 1/11 | 2 | 23% | 없음 | 8수 |  |
| pow.7 | 연습: 세 갈래 | practice | 3 | 3 | 34 | 12·13·16 | 0/3 | 0/3 | 2 | 13% | **있음** 499가지 | 1수 | 정돈 1수 |
| pow.sq_tower | 연습: 제곱의 탑 | practice | 3 | 3 | 34 | 6·6·9 | 0/3 | 2/3 | 2 | 26% | **있음** 32가지 | 1수 | 정돈 1수 |
| pow.8 | 지수 곱하기 | theorem | 10 | 10 | 34 | 4·6.5·10 | 0/10 | 4/10 | 2 | 27% | 없음 | 7수 |  |
| pow.9 | 연습: 탑 뒤집기 | practice | 4 | 4 | 35 | 5·6.5·10 | 0/4 | 1/4 | 2 | 28% | 없음 | 3수 |  |
| pow.two_roads | 연습: 두 길 | practice | 3 | 3 | 35 | 11·12·16 | 0/3 | 1/3 | 2 | 14% | **있음** 34가지 | 1수 | 정돈 1수 |
| pow.12 | 곱의 거듭제곱 | theorem | 14 | 14 | 35 | 5·13.5·22 | 0/14 | 2/14 | 2 | 19% | 없음 | 9수 |  |
| pow.13 | 연습: 모았다가 펼치기 | practice | 5 | 5 | 36 | 15·18·21 | 0/5 | 0/5 | 2 | 11% | **있음** 1가지 | 1수 | 정돈 1수 |
| pow.14 | 보스: 탑 속의 곱 | boss | 6 | 6 | 36 | 10·10.5·14 | 0/6 | 0/6 | 2 | 17% | 없음 | 4수 |  |
| pow.c2 | 도전: 세제곱 | challenge | 4 | 4 | 36 | 4·7.5·8 | 0/4 | 1/4 | 2 | 29% | 잠김 | – |  |
| pow.c3 | 도전: 지수를 두 배로 | challenge | 4 | 4 | 36 | 7·8.5·12 | 0/4 | 2/4 | 3 | 36% | 잠김 | – |  |
| pow.c4 | 도전: 세 수의 곱을 쌓은 탑 | challenge | 4 | 4 | 36 | 20·22·30 | 0/4 | 0/4 | 2 | 8% | 잠김 | – |  |
| pow.c1 | 도전: 완전제곱 | challenge | 13 | 8–13 (끊김) | 36 | 18·25·38 | 0/13 | 0/13 | 2? | 10%? | 없음 | 10수 |  |
| pow.c5 | 도전: 세 층 탑 뒤집기 | challenge | 7 | 7 | 36 | 8·9·11 | 0/7 | 2/7 | 2 | 25% | 잠김 | – |  |
| implication.1 | 이미 가진 것 | theorem | 1 | | | | | | | | | | 모델 밖: the model cannot read `exact h2` |
| implication.2 | 가정을 다듬기 | theorem | 2 | | | | | | | | | | 모델 밖: the model cannot read `rw [add_zero] at h` |
| implication.chain | 연습: 가정끼리 잇기 | practice | 2 | | | | | | | | | | 모델 밖: the model cannot read `exact h2` |
| implication.3 | 화살표 받기 | theorem | 3 | | | | | | | | | | 모델 밖: a = b → a + 0 = b |
| implication.4 | 다음 수 벗기기 | theorem | 2 | | | | | | | | | | 모델 밖: the model cannot read `apply succ_inj at h` |
| implication.sub_one | 연습: 양쪽에서 1 덜기 | practice | 4 | | | | | | | | | | 모델 밖: the model cannot read `rw [add_one] at h` |
| implication.5 | 방정식 풀기 | theorem | 4 | | | | | | | | | | 모델 밖: the model cannot read `rw [two_eq_succ_one] at h` |
| implication.6 | 숲길 | theorem | 3 | | | | | | | | | | 모델 밖: a = 0 → b = 0 |
| implication.7 | 막다른 길 | theorem | 3 | | | | | | | | | | 모델 밖: a = 0 → b = 0 |
| implication.8 | 0은 1이 아니다 | theorem | 4 | | | | | | | | | | 모델 밖: 0 ≠ 1 |
| implication.9 | 보스: 자기 다음 수와는 다르다 | boss | 6 | | | | | | | | | | 모델 밖: a ≠ succ a |
| cancel.1 | 말이 안 되는 가정 | theorem | 2 | | | | | | | | | | 모델 밖: the model cannot read `apply succ_ne_zero at h` |
| cancel.add_one | 연습: a + 1 = 0이라면 | practice | 3 | | | | | | | | | | 모델 밖: the model cannot read `rw [add_one] at h` |
| cancel.2 | 합이 0이면 | theorem | 6 | | | | | | | | | | 모델 밖: the model cannot read `cases b` |
| cancel.3 | 양쪽에서 같은 것 지우기 | theorem | 9 | | | | | | | | | | 모델 밖: the model does not do `induction n` here |
| cancel.4 | 연습: 방정식에서 지우기 | practice | 3 | | | | | | | | | | 모델 밖: the model cannot read `rw [add_comm b 2] at h` |
| cancel.5 | 연습: 앞에서도 지우기 | practice | 4 | | | | | | | | | | 모델 밖: the model cannot read `rw [add_comm n a] at h` |
| cancel.6 | 더해도 그대로라면 | theorem | 3 | | | | | | | | | | 모델 밖: the model cannot read `nth_rw 2 [← add_zero a] at h` |
| cancel.7 | 보스: 숨은 0 찾기 | boss | 5 | | | | | | | | | | 모델 밖: the model cannot read `rw [add_comm c a] at h` |
| cancel.c1 | 도전: 2 + 2 ≠ 5 | challenge | 6 | | | | | | | | | | 모델 밖: 2 + 2 ≠ 5 |
| inequality.1 | 얼마를 더하면 | theorem | 2 | | | | | | | | | | 모델 밖: a ≤ a + b |
| inequality.2 | 연습: 제자리 | practice | 3 | | | | | | | | | | 모델 밖: a ≤ a |
| inequality.3 | 연습: 0에서 출발 | practice | 3 | | | | | | | | | | 모델 밖: 0 ≤ a |
| inequality.shape | 연습: 모양이 다른 증인 | practice | 3 | | | | | | | | | | 모델 밖: a + c ≤ a + b + c |
| inequality.4 | 갈림길: 어느 쪽이 참일까 | theorem | 2 | | | | | | | | | | 모델 밖: a + b ≤ a ∨ a ≤ a + b |
| inequality.5 | 꺼내 쓰기 | theorem | 5 | | | | | | | | | | 모델 밖: a ≤ b |
| inequality.6 | 이어 붙이기 | theorem | 6 | | | | | | | | | | 모델 밖: a ≤ b |
| inequality.add_right | 연습: 양쪽에 같은 것을 더해도 | practice | 5 | | | | | | | | | | 모델 밖: a ≤ b |
| inequality.7 | 0이거나 1 이상이거나 | theorem | 7 | | | | | | | | | | 모델 밖: a = 0 ∨ 1 ≤ a |
| inequality.8 | 연습: 0 아래는 없다 | practice | 3 | | | | | | | | | | 모델 밖: a ≤ 0 |
| inequality.9 | 보스: 갔다가 돌아오면 | boss | 9 | | | | | | | | | | 모델 밖: a ≤ b |
| integer.1 | 나누어떨어진다는 것 | theorem | 2 | | | | | | | | | | 모델 밖: a ∣ a * b |
| integer.2 | 연습: 0은 누구의 배수일까 | practice | 3 | | | | | | | | | | 모델 밖: a ∣ 0 |
| integer.3 | 연습: 두 배는 짝수 | practice | 4 | | | | | | | | | | 모델 밖: 2 ∣ a + a |
| integer.4 | 약수의 약수 | theorem | 6 | | | | | | | | | | 모델 밖: a ∣ b |
| integer.5 | 짝수에 무엇을 곱해도 | theorem | 5 | | | | | | | | | | 모델 밖: a ∣ b |
| integer.6 | 연습: 반대쪽에 있어도 | practice | 3 | | | | | | | | | | 모델 밖: a ∣ c |
| integer.7 | 짝수 더하기 짝수 | theorem | 7 | | | | | | | | | | 모델 밖: a ∣ b |
| integer.8 | 연습: 쪼개서 보기 | practice | 4 | | | | | | | | | | 모델 밖: a ∣ b |
| integer.textbook | 연습: 교재의 그 문제 | practice | 7 | | | | | | | | | | 모델 밖: a ∣ d |
| integer.9 | 보스: 이웃한 두 수의 곱 | boss | 9 | | | | | | | | | | 모델 밖: 2 ∣ n * succ n |
| integer.c1 | 도전: 곱이 0이면 | challenge | 8 | | | | | | | | | | 모델 밖: a = 0 ∨ b = 0 |
| integer.c2 | 도전: 약수는 더 크지 않다 | challenge | 9 | | | | | | | | | | 모델 밖: a ∣ succ b |
| np.dvd_mul_left | 뒤에 곱해져 있어도 약수 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_le_mul_add | 곱하는 수가 크면 곱도 크다 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_sq_add_three | 묶으면 아는 짝수 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_or_add_one | 이웃한 둘 가운데 하나는 짝수 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_dvd_two_pow | 2의 거듭제곱은 짝수 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_add_three_mul | 순서를 바꾸면 아는 짝수 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_sq_add | 제곱에 저를 더하면 짝수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_pow_of_dvd | 약수는 거듭제곱의 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_of_even_pow_two | 제곱이 짝수면 저도 짝수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_mul | 두 배는 두 번 더하기 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_two_mul | 두 배는 줄지 않는다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_add_mul | 배수에 배수를 더하면 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_left_eq_self | 더해도 그대로면 앞이 0 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_eq_of_le_le | 서로 작거나 같으면 곱도 같다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_le_of_le | 빼면 더 작다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_sq_of_dvd | 약수는 제곱의 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_mul_three | 이웃한 두 수가 곱해져 있으면 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_mul_of_dvd_dvd | 약수의 약수는 곱의 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_le_add_self | 두 번 더해도 순서는 그대로 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_mul_mul | 가운데 낀 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sq_dvd_cube | 제곱은 세제곱의 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_sub_sub | 더했다 빼고, 또 빼면 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.succ_succ_sub | 다음다음 수끼리 빼기 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.pow_mul_two | 지수의 두 배 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_succ_succ | 두 칸 위까지 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_of_le_zero | 0 이하면 무엇보다도 작다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_eq_of_add_eq | 앞을 지우고 곱하기 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_pow_le_succ | 2의 거듭제곱 한 칸 위 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.pow_dvd_pow_add | 뒤쪽 지수만큼의 거듭제곱 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_mul_two | 곱의 두 배 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_sq | 2의 제곱 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.succ_le_add_one | 한 칸씩 올려도, 더하기로 적혀 있어도 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_mul_self | 제곱은 줄지 않는다 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_le_add | 빼면 작고 더하면 크다 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_sub_self_zero | 빼고 또 빼면 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_eq_zero_of_le_zero | 0 이하면 곱도 0 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_add_of_le | 모자라게 빼면 남는 것이 없다 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_cube_of_even_sq | 제곱이 짝수면 세제곱도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_add_self | 세 번 더하면 세 배 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.succ_mul_two | 다음 수의 두 배 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_eq_zero_of_add | 합이 0이면 곱도 0 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_mul_two | 합의 두 배 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.three_le_five | 3은 5보다 작다 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_mul_of_or | 하나가 짝수면 곱도 짝수 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_add_two | 짝수에 2를 더해도 짝수 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.anything_of_even_odd | 짝수이면서 홀수이면 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.one_le_two_pow_mul | 2의 거듭제곱끼리 곱해도 1 이상 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_sub_le | 두 번 빼도 원래보다 작다 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_add_le_sub | 더 많이 빼면 더 작다 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_or_add_succ | 합이거나 그다음 수가 짝수 | challenge | 2 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.one_le_mul | 1 이상끼리 곱하면 1 이상 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.not_lt_of_le | 크면서 작을 수는 없다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.pow_add_self | 지수를 두 번 더하면 제곱 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_sub_of_le | 빼고 다시 더하면, 앞에서 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_cancel_right | 합과 뒤쪽의 약수이면 앞쪽도 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.eq_of_le_cycle | 돌아오는 부등식 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_mul_of_even_sq | 제곱이 짝수면 곱도 짝수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_sq_of_one_le | 1 이상이면 제곱이 더 크다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_mul_add_self | 묶으면 배수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_of_mul_dvd | 곱이 약수면 앞의 수도 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.not_even_add_one | 짝수에 1을 더한 수는 짝수가 아니다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_of_le_sub_add | 뺐다 더한 것 이하면 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_sub_add_of_le | 뺐다 더하면 큰 쪽 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.pow_dvd_pow_mul | 거듭제곱의 약수, 더 곱해도 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.ne_of_succ_le | 한 칸 위보다 작으면 같을 수 없다 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.anything_of_le_lt | 작으면서 클 때 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.eq_zero_of_mul_two | 두 배가 0이면 0 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_mul_of_dvd_add | 합에서 지우고 곱으로 넓히기 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.eq_of_le_of_sub_eq_zero | 크거나 같은데 빼면 0 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sq_dvd_sq | 약수의 제곱은 제곱의 약수 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.succ_le_succ_add | 다음 수끼리, 더 얹어도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.one_le_two_pow_add | 2의 거듭제곱에 얹어도 1 이상 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_sub_add_left | 앞에 같은 수를 더한 뺄셈 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_le_mul_add_right | 곱이 크고, 더 얹어도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_of_mul_dvd_right | 곱이 약수면 뒤의 수도 약수 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_add_of_le_le | 이어 가고, 더 얹어도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_of_add_le_left | 앞에 더한 것을 떼어도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_succ_add | 짝수에 홀수를 더하면 홀수 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_sq_add_two_mul | 짝수 둘의 합 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.one_le_sq | 1 이상이면 제곱도 1 이상 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_le_add_swap | 엇갈린 합 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_le_add_right_add | 같이 더하고, 더 얹어도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.succ_mul_succ_ne_zero | 다음 수끼리의 곱은 0이 아니다 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_add_of_sub_eq_zero | 빼서 0이면 작고, 더 얹어도 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.pow_dvd_of_le | 지수가 작으면 약수 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_pow_le_two_pow | 지수가 크면 2의 거듭제곱도 크다 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_add_of_odd_odd | 홀수 둘을 더하면 짝수 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_dvd_mul_left | 앞에 같은 수를 곱해도 약수 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_sq_add_self | 약수는 제곱 더하기 저의 약수 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_two_products | 이웃한 수의 곱 둘 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_mul_le_add | 두 배는 큰 수 둘의 합 이하 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_two_mul_of_le | 큰 수의 두 배보다 작다 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_of_add_le_add | 부등식에서 같은 수 지우기 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.succ_le_two_mul | 두 배는 하나 더한 것보다 크다 | challenge | 6 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_self_eq_zero | 제곱이 0이면 0 | challenge | 6 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.zero_pow_or | 0의 거듭제곱 | challenge | 6 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_mul_or | 곱하면 줄지 않거나, 곱한 수가 0 | challenge | 6 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.one_le_pow | 1 이상이면 거듭제곱도 | challenge | 7 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_pow_or | 거듭제곱의 약수이거나 지수가 0 | challenge | 7 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_succ_succ | 짝수의 다음다음 수 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_two_pow | 2의 거듭제곱은 지수보다 크다 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_dvd_mul | 약수끼리 곱하기 | challenge | 9 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sq_dvd_mul | 공통 약수의 제곱은 곱의 약수 | challenge | 10 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_of_dvd_one | 1의 약수는 모든 수의 약수 | challenge | 3 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_self_le | 작은 수의 제곱이 작다 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_one_of_dvd_succ_self | 다음 수까지 나누는 수 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.dvd_of_dvd_succ_dvd | 이웃한 두 수의 약수는 모든 수의 약수 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.add_le_of_le_sub | 뺀 것 이하면 더해도 이하 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_le_mul_both | 부등식끼리 곱하기 | challenge | 4 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.odd_not_even | 짝수에 1을 더하면 짝수가 아니다 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_sub_of_add_le | 더해서 이하면 뺀 것 이하 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.odd_mul_odd | 홀수끼리의 곱은 짝수가 아니다 | challenge | 5 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_or_succ_le | 반대로도 되거나, 한 칸 위부터이거나 | challenge | 7 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_one_or_two_le | 1 이하이거나 2 이상 | challenge | 7 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_eq_zero_or | 어느 한쪽 뺄셈은 0 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sq_add_le_sq_add | 제곱에 저를 더한 것끼리 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.mul_le_total | 곱해도 견줄 수 있다 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_mul_or | 이웃한 둘 가운데 하나를 곱하면 짝수 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.one_le_or_mul_zero | 1 이상이거나 곱이 0 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_or_of_even_add | 합이 짝수일 때 | challenge | 8 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sq_add_sq_le | 제곱의 합은 합의 제곱 이하 | challenge | 10 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sq_add_eq_sq_add_sq | 새내기의 꿈 | challenge | 14 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_le_of_le_add | 합 이하면 뺀 것은 나머지 이하 | challenge | 9 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_mul_le_sq | 곱의 두 배는 합의 제곱 이하 | challenge | 9 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.even_or_of_even_mul | 곱이 짝수면 하나는 짝수 | challenge | 9 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.pow_le_pow_left | 밑이 크면 거듭제곱도 크다 | challenge | 10 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_add_sub_cancel | 징검다리 뺄셈 | challenge | 10 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_of_mul_le_mul | 곱셈에서 부등식 지우기 | challenge | 12 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sub_le_sub_left | 더 많이 빼면 더 적게 남는다 | challenge | 14 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.rearrangement | 재배열 부등식 | challenge | 14 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.le_of_sq_le_sq | 제곱이 작으면 저도 작다 | challenge | 17 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.two_mul_le_sq_add_sq | 산술·기하 평균 부등식 | challenge | 29 | | | | | | | | | | 모델 밖: succ a - 1 = a |
| np.sqrt_two | √2는 무리수 | challenge | 89 | | | | | | | | | | 모델 밖: succ a - 1 = a |

## 선택지가 거의 없는 판

- **intro.1 같은 건 같다**: 1/1 자리에서 둘 수 있는 수가 2개 이하, 그중 1 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 1/1 (손패 0장, 외길)
- **intro.2 가정으로 바꿔 쓰기**: 2/2 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 2/2 (손패 0장, 외길)
- **intro.3 두 번 바꿔 쓰기**: 2/3 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 3/3 (손패 0장, 좁음)
- **intro.4 거꾸로 바꿔 쓰기**: 2/3 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 2/3 (손패 0장, 좁음)
- **seed.1 숫자 펼치기**: 2/3 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 3/3 (손패 2장, 좁음)
- **seed.2 0을 더하면**: 3/3 자리에서 둘 수 있는 수가 2개 이하, 그중 3 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 3/3 (손패 3장, 외길)
- **seed.3 다음 수를 더하면**: 3/3 자리에서 둘 수 있는 수가 2개 이하, 그중 1 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 3/3 (손패 4장, 외길)
- **seed.4 1을 더하면**: 4/4 자리에서 둘 수 있는 수가 2개 이하, 그중 2 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 4/4 (손패 4장, 외길)
- **add.1 0이 앞에 와도**: 3/6 자리에서 둘 수 있는 수가 2개 이하, 그중 3 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 6/6 (손패 5장, 좁음)
- **mul.1 1을 곱하면**: 2/5 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 3/5 (손패 17장, 좁음)
- **mul.6 연습: 1이 앞에 와도**: 1/3 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 1/3 (손패 22장, 좁음)
- **pow.1 아무것도 안 곱하면**: 1/2 자리에서 둘 수 있는 수가 2개 이하, 그중 0 자리는 1개뿐. 불이 켜지는 카드가 1장 이하인 자리 1/2 (손패 28장, 좁음)

## 「정돈」 한 수에 끝나는 판

- **seed.1 숫자 펼치기**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 1가지 장착. 가장 작은 것: `simp only [one_eq_succ_zero, two_eq_succ_one]`
- **seed.2 0을 더하면**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 4가지 장착. 가장 작은 것: `simp only [add_zero]`
- **seed.3 다음 수를 더하면**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 3가지 장착. 가장 작은 것: `simp only [add_zero, add_succ]`
- **seed.4 1을 더하면**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 1가지 장착. 가장 작은 것: `simp only [one_eq_succ_zero, add_zero, add_succ]`
- **seed.5 보스: 1 + 1 = 2**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 3가지 장착. 가장 작은 것: `simp only [two_eq_succ_one, add_one]`
- **add.3 연습: 1이 앞에 와도**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 1가지 장착. 가장 작은 것: `simp only [one_eq_succ_zero, zero_add, succ_add]`
- **add.9 보스: 뒤엉킨 덩굴**: (처음 풀 때는 슬롯이 없고, 다시 풀 때) 13가지 장착. 가장 작은 것: `simp only [add_comm, add_left_comm]`
- **add.tidy 연습: 덩굴을 한 번에**: 13가지 장착. 가장 작은 것: `simp only [add_comm, add_left_comm]`
- **mul.4 연습: 두 배**: 1가지 장착. 가장 작은 것: `simp only [two_eq_succ_one, mul_succ, mul_one]`
- **mul.6 연습: 1이 앞에 와도**: 20가지 장착. 가장 작은 것: `simp only [mul_one, mul_comm]`
- **mul.8 연습: 반대쪽 펼치기**: 23가지 장착. 가장 작은 것: `simp only [mul_comm, mul_add]`
- **pow.11 연습: 가운데 둘 바꾸기**: 51가지 장착. 가장 작은 것: `simp only [mul_assoc, mul_left_comm]`
- **mul.vine 연습: 곱셈에도 덩굴이**: 26가지 장착. 가장 작은 것: `simp only [mul_comm, mul_left_comm]`
- **pow.1 아무것도 안 곱하면**: 379가지 장착. 가장 작은 것: `simp only [pow_zero]`
- **pow.3 연습: 제곱**: 1가지 장착. 가장 작은 것: `simp only [two_eq_succ_one, pow_succ, pow_one]`
- **pow.5 연습: 0을 한 번이라도 곱하면**: 31가지 장착. 가장 작은 것: `simp only [mul_zero, pow_succ]`
- **pow.two_pow_succ 연습: 두 배씩 자란다**: 1가지 장착. 가장 작은 것: `simp only [add_one, mul_two, pow_succ]`
- **pow.7 연습: 세 갈래**: 499가지 장착. 가장 작은 것: `simp only [pow_add]`
- **pow.sq_tower 연습: 제곱의 탑**: 32가지 장착. 가장 작은 것: `simp only [pow_two, pow_add]`
- **pow.two_roads 연습: 두 길**: 34가지 장착. 가장 작은 것: `simp only [pow_add, pow_mul]`
- **pow.13 연습: 모았다가 펼치기**: 1가지 장착. 가장 작은 것: `simp only [mul_assoc, mul_left_comm, pow_add]`

## 「정돈」으로 많이 줄어드는 판

- **add.2 앞에 있는 다음 수**: (다시 풀 때) 기준 8수가 6수로. `simp only [add_zero]` 를 1수 뒤, 7수 뒤에 씀
- **add.4 자리 골라 바꾸기**: (다시 풀 때) 기준 6수가 3수로. `simp only [add_one, three_eq_succ_two, four_eq_succ_three]` 를 2수 뒤에 씀
- **add.three_add_one 연습: 3 + 1 = 2 + 2**: (다시 풀 때) 기준 5수가 2수로. `simp only [two_eq_succ_one, add_succ, add_one]` 를 1수 뒤에 씀
- **add.5 순서 바꾸기**: (다시 풀 때) 기준 8수가 5수로. `simp only [add_zero, zero_add, succ_add]` 를 1수 뒤, 6수 뒤에 씀
- **add.6 괄호 옮기기**: (다시 풀 때) 기준 9수가 7수로. `simp only [add_zero]` 를 1수 뒤, 8수 뒤에 씀
- **add.c1 도전: 2 + 3 = 5**: 기준 6수가 3수로. `simp only [one_add, four_eq_succ_three, five_eq_succ_four]` 를 2수 뒤에 씀
- **mul.1 1을 곱하면**: 기준 5수가 2수로. `simp only [zero_add, mul_zero, mul_succ]` 를 1수 뒤에 씀
- **mul.2 0이 앞에 와도**: 기준 7수가 5수로. `simp only [add_zero, mul_zero]` 를 1수 뒤, 5수 뒤에 씀
- **mul.3 앞에 있는 다음 수**: 기준 12수가 8수로. `simp only [add_zero, add_succ, add_right_comm]` 를 3수 뒤, 8수 뒤에 씀
- **mul.5 순서 바꾸기**: 기준 8수가 5수로. `simp only [mul_zero, zero_mul, succ_mul]` 를 1수 뒤, 6수 뒤에 씀
- **mul.7 펼치기**: 기준 11수가 7수로. `simp only [add_zero, add_assoc, mul_zero]` 를 1수 뒤, 9수 뒤에 씀
- **mul.9 괄호 옮기기**: 기준 10수가 7수로. `simp only [mul_zero]` 를 1수 뒤, 9수 뒤에 씀
- **mul.c2 도전: 2 × 2 = 4**: 기준 7수가 4수로. `simp only [add_one, three_eq_succ_two, four_eq_succ_three]` 를 3수 뒤에 씀
- **mul.c4 도전: 한 줄씩 넓힌 밭**: 기준 6수가 3수로. `simp only [add_assoc, mul_one, one_mul]` 를 2수 뒤에 씀
- **mul.c5 도전: 한 칸 큰 정사각형**: 기준 8수가 4수로. `simp only [two_eq_succ_one, add_assoc, succ_mul]` 를 3수 뒤에 씀
- **pow.2 한 번 곱하면**: 기준 5수가 2수로. `simp only [one_mul, pow_zero, pow_succ]` 를 1수 뒤에 씀
- **pow.4 1은 아무리 곱해도**: 기준 7수가 5수로. `simp only [mul_one, pow_zero]` 를 1수 뒤, 5수 뒤에 씀
- **pow.6 지수 더하기**: 기준 11수가 8수로. `simp only [add_zero, mul_one, pow_zero]` 를 1수 뒤, 10수 뒤에 씀
- **pow.8 지수 곱하기**: 기준 10수가 7수로. `simp only [mul_zero, pow_zero]` 를 1수 뒤, 9수 뒤에 씀
- **pow.12 곱의 거듭제곱**: 기준 14수가 9수로. `simp only [mul_one, mul_assoc, pow_zero]` 를 1수 뒤, 12수 뒤에 씀
- **pow.14 보스: 탑 속의 곱**: 기준 6수가 4수로. `simp only [pow_mul, mul_pow]` 를 3수 뒤에 씀
- **pow.c1 도전: 완전제곱**: 기준 13수가 10수로. `simp only [add_assoc, mul_two, mul_comm]` 를 9수 뒤에 씀

## 기준 수보다 짧은 풀이

없습니다.

탐색이 끊겨 확인하지 못한 판: pow.c1(7수 이하 풀이 없음까지 확인).

## 모델과 Lean 의 대조

어긋난 곳이 없습니다.

모델이 다루지 않는 겹친 `induction`(화면에 `k✝`, `ih✝` 가 생김)은 154곳에서 Lean 이 받았습니다. 이런 수를 섞은 풀이는 최단 수 탐색에 들어 있지 않습니다.

## 판별 자세히

### intro.1 같은 건 같다 (theorem, 기준 1수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b = a + b` | `rfl` | 1 | 0 | 1 |  |

### intro.2 가정으로 바꿔 쓰기 (theorem, 기준 2수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `h : a = b, ⊢ a + c = b + c` | `rw [h]` | 2 | 1 | 2 |  |
| 1 | `h : a = b, ⊢ b + c = b + c` | `rfl` | 2 | 0 | 1 | `rw [← h]` |

### intro.3 두 번 바꿔 쓰기 (theorem, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `h1 : a = b, h2 : b = c, ⊢ a = c` | `rw [h1]` | 2 | 1 | 2 |  |
| 1 | `h1 : a = b, h2 : b = c, ⊢ b = c` | `rw [h2]` | 3 | 1 | 2 | `rw [← h1]` |
| 2 | `h1 : a = b, h2 : b = c, ⊢ c = c` | `rfl` | 2 | 0 | 1 | `rw [← h2]` |

### intro.4 거꾸로 바꿔 쓰기 (theorem, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `h1 : a = b, h2 : a = c, ⊢ b = c` | `rw [← h1]` | 2 | 0 | 2 |  |
| 1 | `h1 : a = b, h2 : a = c, ⊢ a = c` | `rw [h2]` | 3 | 2 | 2 | `rw [h1]` |
| 2 | `h1 : a = b, h2 : a = c, ⊢ c = c` | `rfl` | 2 | 0 | 1 | `rw [← h2]` |

### intro.5 보스: 세 갈래 길 (boss, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `h1 : a = b, h2 : e = c, h3 : e = d, ⊢ a + c = b + d` | `rw [h1]` | 4 | 1 | 4 |  |
| 1 | `h1 : a = b, h2 : e = c, h3 : e = d, ⊢ b + c = b + d` | `rw [← h2]` | 3 | 0 | 2 | `rw [← h1]` |
| 2 | `h1 : a = b, h2 : e = c, h3 : e = d, ⊢ b + e = b + d` | `rw [h3]` | 4 | 2 | 2 | `rw [← h1]`, `rw [h2]` |
| 3 | `h1 : a = b, h2 : e = c, h3 : e = d, ⊢ b + d = b + d` | `rfl` | 3 | 0 | 1 | `rw [← h1]`, `rw [← h3]` |

### seed.1 숫자 펼치기 (theorem, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 2 = succ (succ 0)` | `rw [two_eq_succ_one]` | 2 | 1 | 2 |  |
| 1 | `⊢ succ 1 = succ (succ 0)` | `rw [one_eq_succ_zero]` | 3 | 1 | 2 | `rw [← two_eq_succ_one]` |
| 2 | `⊢ succ (succ 0) = succ (succ 0)` | `rfl` | 2 | 0 | 1 | `rw [← one_eq_succ_zero]` |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [one_eq_succ_zero, two_eq_succ_one]` 로 1수.

### seed.2 0을 더하면 (theorem, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + 0 + 0 = a` | `rw [add_zero]` | 1 | 1 | 1 |  |
| 1 | `⊢ a + 0 = a` | `rw [add_zero]` | 1 | 1 | 1 |  |
| 2 | `⊢ a = a` | `rfl` | 1 | 0 | 1 |  |

「정돈」: 한 수 장착 4가지, 가장 짧게는 `simp only [add_zero]` 로 1수.

### seed.3 다음 수를 더하면 (theorem, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + succ 0 = succ a` | `rw [add_succ]` | 2 | 1 | 1 | `rw [← one_eq_succ_zero]` |
| 1 | `⊢ succ (a + 0) = succ a` | `rw [add_zero]` | 2 | 1 | 1 | `rw [← add_succ]` |
| 2 | `⊢ succ a = succ a` | `rfl` | 1 | 0 | 1 |  |

「정돈」: 한 수 장착 3가지, 가장 짧게는 `simp only [add_zero, add_succ]` 로 1수.

### seed.4 1을 더하면 (theorem, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + 1 = succ a` | `rw [one_eq_succ_zero]` | 1 | 1 | 1 |  |
| 1 | `⊢ a + succ 0 = succ a` | `rw [add_succ]` | 2 | 1 | 1 | `rw [← one_eq_succ_zero]` |
| 2 | `⊢ succ (a + 0) = succ a` | `rw [add_zero]` | 2 | 1 | 1 | `rw [← add_succ]` |
| 3 | `⊢ succ a = succ a` | `rfl` | 1 | 0 | 1 |  |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [one_eq_succ_zero, add_zero, add_succ]` 로 1수.

### seed.5 보스: 1 + 1 = 2 (boss, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 1 + 1 = 2` | `rw [add_one]` | 3 | 3 | 2 | `rw [one_eq_succ_zero]` |
| 1 | `⊢ succ 1 = 2` | `rw [two_eq_succ_one]` | 4 | 2 | 2 | `rw [one_eq_succ_zero]`, `rw [← add_one]` |
| 2 | `⊢ succ 1 = succ 1` | `rfl` | 4 | 1 | 1 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_one]` |

「정돈」: 한 수 장착 3가지, 가장 짧게는 `simp only [two_eq_succ_one, add_one]` 로 1수.

### add.1 0이 앞에 와도 (theorem, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 0 + n = n` | `induction n` | 1 | 0 | 1 |  |
| 1 | `⊢ 0 + 0 = 0` | `rw [add_zero]` | 1 | 1 | 1 |  |
| 2 | `⊢ 0 = 0` | `rfl` | 1 | 0 | 1 |  |
| 3 | `ih : 0 + k = k, ⊢ 0 + succ k = succ k` | `rw [add_succ]` | 3 | 1 | 1 | `rw [← ih]`, `rw [← add_one]` |
| 4 | `ih : 0 + k = k, ⊢ succ (0 + k) = succ k` | `rw [ih]` | 4 | 1 | 1 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]` |
| 5 | `ih : 0 + k = k, ⊢ succ k = succ k` | `rfl` | 3 | 0 | 1 | `rw [← ih]`, `rw [← add_one]` |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero]` 로 5수.

### add.2 앞에 있는 다음 수 (theorem, 기준 8수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ succ a + b = succ (a + b)` | `induction b` | 4 | 0 | 1 | `rw [← add_succ]`, `rw [← add_one]`, `induction a` |
| 1 | `⊢ succ a + 0 = succ (a + 0)` | `rw [add_zero]` | 4 | 1 | 1 | `rw [← add_succ]`, `rw [← add_one]`, `induction a` |
| 2 | `⊢ succ a = succ (a + 0)` | `rw [add_zero]` | 4 | 1 | 1 | `rw [← add_succ]`, `rw [← add_one]`, `induction a` |
| 3 | `⊢ succ a = succ a` | `rfl` | 3 | 0 | 1 | `rw [← add_one]`, `induction a` |
| 4 | `ih : succ a + k = succ (a + k), ⊢ succ a + succ k = succ (a + succ k)` | `rw [add_succ]` | 3 | 1 | 1 | `rw [← add_succ]`, `rw [← add_one]` |
| 5 | `ih : succ a + k = succ (a + k), ⊢ succ (succ a + k) = succ (a + succ k)` | `rw [add_succ]` | 4 | 2 | 2 | `rw [← add_succ]`, `rw [← add_one]` |
| 6 | `ih : succ a + k = succ (a + k), ⊢ succ (succ a + k) = succ (succ (a + k))` | `rw [ih]` | 4 | 1 | 2 | `rw [← add_succ]`, `rw [← add_one]` |
| 7 | `ih : succ a + k = succ (a + k), ⊢ succ (succ (a + k)) = succ (succ (a + k))` | `rfl` | 4 | 0 | 1 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]` |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero]` 로 6수.

### add.3 연습: 1이 앞에 와도 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 1 + a = succ a` | `rw [one_eq_succ_zero]` | 3 | 1 | 1 | `rw [← add_one]`, `induction a` |
| 1 | `⊢ succ 0 + a = succ a` | `rw [succ_add]` | 4 | 1 | 1 | `rw [← one_eq_succ_zero]`, `rw [← add_one]`, `induction a` |
| 2 | `⊢ succ (0 + a) = succ a` | `rw [zero_add]` | 5 | 1 | 1 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `induction a` |
| 3 | `⊢ succ a = succ a` | `rfl` | 3 | 0 | 1 | `rw [← add_one]`, `induction a` |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [one_eq_succ_zero, zero_add, succ_add]` 로 1수.

### add.4 자리 골라 바꾸기 (practice, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 2 + 2 = 4` | `nth_rw 2 [two_eq_succ_one]` | 4 | 2 | 3 | `rw [two_eq_succ_one]` |
| 1 | `⊢ 2 + succ 1 = 4` | `rw [add_succ]` | 6 | 4 | 2 | `rw [one_eq_succ_zero]`, `rw [two_eq_succ_one]`, `rw [← two_eq_succ_one]`, `rw [← add_one]` |
| 2 | `⊢ succ (2 + 1) = 4` | `rw [add_one]` | 8 | 4 | 2 | `rw [one_eq_succ_zero]`, `rw [two_eq_succ_one]`, `rw [← add_succ]`, `rw [← add_one]` 외 2 |
| 3 | `⊢ succ (succ 2) = 4` | `rw [four_eq_succ_three]` | 7 | 2 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← add_one 2]` 외 1 |
| 4 | `⊢ succ (succ 2) = succ 3` | `rw [three_eq_succ_two]` | 10 | 2 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← four_eq_succ_three]` 외 4 |
| 5 | `⊢ succ (succ 2) = succ (succ 2)` | `rfl` | 17 | 1 | 1 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← three_eq_succ_two]` 외 12 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_one, three_eq_succ_two, four_eq_succ_three]` 로 3수.

### add.three_add_one 연습: 3 + 1 = 2 + 2 (practice, 기준 5수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 3 + 1 = 2 + 2` | `rw [three_eq_succ_two]` | 6 | 4 | 2 | `rw [one_eq_succ_zero]`, `rw [two_eq_succ_one]`, `rw [add_one]`, `nth_rw 1 [two_eq_succ_one]` |
| 1 | `⊢ succ 2 + 1 = 2 + 2` | `rw [two_eq_succ_one]` | 10 | 4 | 3 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [← add_one]`, `rw [← one_add]` 외 3 |
| 2 | `⊢ succ (succ 1) + 1 = succ 1 + succ 1` | `rw [add_succ]` | 18 | 4 | 2 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [add_one]`, `rw [← add_one]` 외 12 |
| 3 | `⊢ succ (succ 1) + 1 = succ (succ 1 + 1)` | `rw [succ_add]` | 20 | 3 | 2 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_succ]`, `rw [add_one]` 외 14 |
| 4 | `⊢ succ (succ 1 + 1) = succ (succ 1 + 1)` | `rfl` | 29 | 3 | 1 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_succ]`, `rw [add_one]` 외 24 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [two_eq_succ_one, add_succ, add_one]` 로 2수.

### add.5 순서 바꾸기 (theorem, 기준 8수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b = b + a` | `induction b` | 2 | 0 | 2 |  |
| 1 | `⊢ a + 0 = 0 + a` | `rw [add_zero]` | 3 | 2 | 2 | `induction a` |
| 2 | `⊢ a = 0 + a` | `rw [zero_add]` | 2 | 1 | 1 | `induction a` |
| 3 | `⊢ a = a` | `rfl` | 2 | 0 | 1 | `induction a` |
| 4 | `ih : a + k = k + a, ⊢ a + succ k = succ k + a` | `rw [add_succ]` | 8 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `nth_rw 1 [← add_one k]`, `nth_rw 2 [← add_one k]` 외 2 |
| 5 | `ih : a + k = k + a, ⊢ succ (a + k) = succ k + a` | `rw [ih]` | 8 | 2 | 2 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 2 |
| 6 | `ih : a + k = k + a, ⊢ succ (k + a) = succ k + a` | `rw [succ_add]` | 8 | 1 | 2 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← one_add]` 외 2 |
| 7 | `ih : a + k = k + a, ⊢ succ (k + a) = succ (k + a)` | `rfl` | 16 | 0 | 1 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]` 외 11 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero, zero_add, succ_add]` 로 5수.

### add.6 괄호 옮기기 (theorem, 기준 9수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + c = a + (b + c)` | `induction c` | 7 | 1 | 2 | `rw [add_comm]`, `rw [add_comm a b]`, `rw [add_comm a (b + c)]`, `rw [add_comm b c]` 외 1 |
| 1 | `⊢ a + b + 0 = a + (b + 0)` | `rw [add_zero]` | 8 | 2 | 2 | `rw [add_comm]`, `rw [add_comm a b]`, `rw [add_comm a (b + 0)]`, `rw [add_comm b 0]` 외 2 |
| 2 | `⊢ a + b = a + (b + 0)` | `rw [add_zero]` | 6 | 2 | 1 | `rw [add_comm]`, `rw [add_comm a (b + 0)]`, `rw [add_comm b 0]`, `induction a` 외 1 |
| 3 | `⊢ a + b = a + b` | `rfl` | 6 | 1 | 1 | `rw [add_comm]`, `nth_rw 1 [add_comm a b]`, `nth_rw 2 [add_comm a b]`, `induction a` 외 1 |
| 4 | `ih : a + b + k = a + (b + k), ⊢ a + b + succ k = a + (b + succ k)` | `rw [add_succ]` | 12 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `nth_rw 1 [← add_one k]` 외 6 |
| 5 | `ih : a + b + k = a + (b + k), ⊢ succ (a + b + k) = a + (b + succ k)` | `rw [add_succ]` | 12 | 3 | 2 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 6 |
| 6 | `ih : a + b + k = a + (b + k), ⊢ succ (a + b + k) = a + succ (b + k)` | `rw [add_succ]` | 14 | 3 | 2 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 8 |
| 7 | `ih : a + b + k = a + (b + k), ⊢ succ (a + b + k) = succ (a + (b + k))` | `rw [ih]` | 14 | 2 | 2 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 8 |
| 8 | `ih : a + b + k = a + (b + k), ⊢ succ (a + (b + k)) = succ (a + (b + k))` | `rfl` | 21 | 1 | 1 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]` 외 16 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero]` 로 7수.

### add.7 연습: 뒤의 둘 바꾸기 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + c = a + c + b` | `rw [add_assoc]` | 9 | 2 | 6 | `induction a`, `induction b`, `induction c` |
| 1 | `⊢ a + (b + c) = a + c + b` | `rw [add_comm b c]` | 9 | 2 | 2 | `rw [add_comm]`, `rw [← add_assoc]`, `rw [add_comm (a + c) b]`, `rw [add_comm a c]` 외 3 |
| 2 | `⊢ a + (c + b) = a + c + b` | `rw [← add_assoc]` | 9 | 2 | 2 | `rw [add_comm]`, `rw [add_comm c b]`, `rw [add_comm (a + c) b]`, `rw [add_comm a c]` 외 3 |
| 3 | `⊢ a + c + b = a + c + b` | `rfl` | 12 | 2 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `nth_rw 1 [add_comm (a + c) b]`, `nth_rw 1 [add_comm a c]` 외 7 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_assoc]` 로 3수.

### add.8 연습: 앞의 둘 바꾸기 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + (b + c) = b + (a + c)` | `rw [← add_assoc]` | 9 | 1 | 6 | `induction a`, `induction b`, `induction c` |
| 1 | `⊢ a + b + c = b + (a + c)` | `rw [add_comm a b]` | 10 | 3 | 4 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_comm a c]`, `induction a` 외 2 |
| 2 | `⊢ b + a + c = b + (a + c)` | `rw [add_assoc]` | 10 | 3 | 2 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [add_comm b a]`, `rw [add_comm b (a + c)]` 외 4 |
| 3 | `⊢ b + (a + c) = b + (a + c)` | `rfl` | 12 | 1 | 1 | `rw [add_comm]`, `rw [← add_assoc]`, `nth_rw 1 [add_comm b (a + c)]`, `nth_rw 1 [add_comm a c]` 외 7 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_assoc]` 로 3수.

### add.9 보스: 뒤엉킨 덩굴 (boss, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + (c + d) = d + b + (c + a)` | `rw [add_right_comm]` | 18 | 4 | 10 | `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_assoc d b (c + a)]`, `rw [← add_assoc (d + b) c a]` 외 4 |
| 1 | `⊢ a + (c + d) + b = d + b + (c + a)` | `rw [add_left_comm a c d]` | 18 | 4 | 7 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_comm d b]` 외 7 |
| 2 | `⊢ c + (a + d) + b = d + b + (c + a)` | `rw [add_comm a d]` | 18 | 4 | 4 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 10 |
| 3 | `⊢ c + (d + a) + b = d + b + (c + a)` | `rw [add_left_comm c d a]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_right_comm]` 외 12 |
| 4 | `⊢ d + (c + a) + b = d + b + (c + a)` | `rw [add_right_comm]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_left_comm]` 외 12 |
| 5 | `⊢ d + b + (c + a) = d + b + (c + a)` | `rfl` | 24 | 4 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_right_comm]` 외 19 |

「정돈」: 한 수 장착 13가지, 가장 짧게는 `simp only [add_comm, add_left_comm]` 로 1수.

### add.tidy 연습: 덩굴을 한 번에 (practice, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + (c + d) = d + b + (c + a)` | `rw [add_right_comm]` | 18 | 4 | 10 | `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_assoc d b (c + a)]`, `rw [← add_assoc (d + b) c a]` 외 4 |
| 1 | `⊢ a + (c + d) + b = d + b + (c + a)` | `rw [add_left_comm a c d]` | 18 | 4 | 7 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_comm d b]` 외 7 |
| 2 | `⊢ c + (a + d) + b = d + b + (c + a)` | `rw [add_comm a d]` | 18 | 4 | 4 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 10 |
| 3 | `⊢ c + (d + a) + b = d + b + (c + a)` | `rw [add_left_comm c d a]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_right_comm]` 외 12 |
| 4 | `⊢ d + (c + a) + b = d + b + (c + a)` | `rw [add_right_comm]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_left_comm]` 외 12 |
| 5 | `⊢ d + b + (c + a) = d + b + (c + a)` | `rfl` | 24 | 4 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_right_comm]` 외 19 |

「정돈」: 한 수 장착 13가지, 가장 짧게는 `simp only [add_comm, add_left_comm]` 로 1수.

### add.c1 도전: 2 + 3 = 5 (challenge, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 2 + 3 = 5` | `rw [two_eq_succ_one]` | 4 | 4 | 2 | `rw [three_eq_succ_two]`, `rw [add_comm]` |
| 1 | `⊢ succ 1 + 3 = 5` | `rw [succ_add]` | 7 | 5 | 2 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_one]`, `rw [three_eq_succ_two]` 외 1 |
| 2 | `⊢ succ (1 + 3) = 5` | `rw [one_add]` | 9 | 5 | 2 | `rw [one_eq_succ_zero]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]` 외 3 |
| 3 | `⊢ succ (succ 3) = 5` | `rw [← four_eq_succ_three]` | 7 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [three_eq_succ_two]`, `rw [← add_one 3]` 외 1 |
| 4 | `⊢ succ 4 = 5` | `rw [five_eq_succ_four]` | 5 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [four_eq_succ_three]` |
| 5 | `⊢ succ 4 = succ 4` | `rfl` | 13 | 1 | 1 | `rw [← add_one]`, `rw [← one_add]`, `rw [four_eq_succ_three]`, `rw [← five_eq_succ_four]` 외 8 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [one_add, four_eq_succ_three, five_eq_succ_four]` 로 3수.

### add.c2 도전: 2를 더하면 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + 2 = succ (succ a)` | `rw [two_eq_succ_one]` | 7 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [← one_add a]` 외 1 |
| 1 | `⊢ a + succ 1 = succ (succ a)` | `rw [add_succ]` | 10 | 3 | 2 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_one]`, `rw [add_comm]` 외 4 |
| 2 | `⊢ succ (a + 1) = succ (succ a)` | `rw [add_one]` | 12 | 3 | 2 | `rw [one_eq_succ_zero]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]` 외 6 |
| 3 | `⊢ succ (succ a) = succ (succ a)` | `rfl` | 12 | 0 | 1 | `rw [← add_one]`, `rw [← one_add]`, `nth_rw 1 [← add_one (succ a)]`, `nth_rw 1 [← add_one a]` 외 7 |

### add.c3 도전: 거꾸로 세우기 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + c = c + b + a` | `rw [add_comm a b]` | 11 | 3 | 8 | `induction a`, `induction b`, `induction c` |
| 1 | `⊢ b + a + c = c + b + a` | `rw [add_comm]` | 11 | 3 | 4 | `rw [add_assoc]`, `rw [add_comm b a]`, `rw [add_comm (c + b) a]`, `rw [add_right_comm c b a]` 외 3 |
| 2 | `⊢ c + (b + a) = c + b + a` | `rw [← add_assoc]` | 11 | 4 | 2 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [add_left_comm]`, `rw [add_comm b a]` 외 5 |
| 3 | `⊢ c + b + a = c + b + a` | `rfl` | 15 | 3 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `nth_rw 1 [add_comm (c + b) a]` 외 10 |

### add.c4 도전: 가운데 둘 바꾸기 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + (c + d) = a + c + (b + d)` | `rw [add_assoc]` | 18 | 4 | 4 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [add_left_comm]`, `rw [add_comm a b]` 외 10 |
| 1 | `⊢ a + (b + (c + d)) = a + c + (b + d)` | `rw [add_left_comm b c d]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [← add_assoc]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 12 |
| 2 | `⊢ a + (c + (b + d)) = a + c + (b + d)` | `rw [← add_assoc]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [add_left_comm]`, `rw [add_comm c (b + d)]` 외 12 |
| 3 | `⊢ a + c + (b + d) = a + c + (b + d)` | `rfl` | 24 | 4 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_right_comm]` 외 19 |

### add.c5 도전: 넷을 거꾸로 (challenge, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a + b + c + d = d + c + b + a` | `rw [add_comm a b]` | 18 | 3 | 10 | `rw [add_assoc a b c]`, `rw [add_assoc d c b]`, `rw [add_right_comm a b c]`, `rw [add_right_comm d c b]` 외 4 |
| 1 | `⊢ b + a + c + d = d + c + b + a` | `rw [add_comm (b + a) c]` | 18 | 3 | 7 | `rw [add_comm b a]`, `rw [add_comm (d + c + b) a]`, `rw [add_assoc b a c]`, `rw [add_assoc d c b]` 외 7 |
| 2 | `⊢ c + (b + a) + d = d + c + b + a` | `rw [add_comm]` | 18 | 4 | 4 | `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_left_comm]`, `rw [add_comm c (b + a)]` 외 10 |
| 3 | `⊢ d + (c + (b + a)) = d + c + b + a` | `rw [← add_assoc]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [add_left_comm]`, `rw [add_comm c (b + a)]` 외 12 |
| 4 | `⊢ d + c + (b + a) = d + c + b + a` | `rw [← add_assoc]` | 18 | 4 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 12 |
| 5 | `⊢ d + c + b + a = d + c + b + a` | `rfl` | 22 | 3 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `nth_rw 1 [add_comm (d + c + b) a]` 외 17 |

### mul.1 1을 곱하면 (theorem, 기준 5수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * 1 = a` | `rw [one_eq_succ_zero]` | 2 | 1 | 1 | `induction a` |
| 1 | `⊢ a * succ 0 = a` | `rw [mul_succ]` | 5 | 1 | 1 | `rw [← one_eq_succ_zero]`, `rw [← add_one]`, `rw [← one_add]`, `induction a` |
| 2 | `⊢ a * 0 + a = a` | `rw [mul_zero]` | 4 | 2 | 1 | `rw [add_comm]`, `rw [← mul_succ]`, `induction a` |
| 3 | `⊢ 0 + a = a` | `rw [zero_add]` | 3 | 2 | 1 | `rw [add_comm]`, `induction a` |
| 4 | `⊢ a = a` | `rfl` | 2 | 0 | 1 | `induction a` |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [zero_add, mul_zero, mul_succ]` 로 2수.

### mul.2 0이 앞에 와도 (theorem, 기준 7수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 0 * a = 0` | `induction a` | 1 | 0 | 1 |  |
| 1 | `⊢ 0 * 0 = 0` | `rw [mul_zero]` | 1 | 1 | 1 |  |
| 2 | `⊢ 0 = 0` | `rfl` | 1 | 0 | 1 |  |
| 3 | `ih : 0 * k = 0, ⊢ 0 * succ k = 0` | `rw [mul_succ]` | 6 | 1 | 2 | `rw [← ih]`, `rw [← add_one]`, `rw [← one_add]`, `nth_rw 1 [← ih]` |
| 4 | `ih : 0 * k = 0, ⊢ 0 * k + 0 = 0` | `rw [ih]` | 8 | 3 | 3 | `rw [← ih]`, `rw [add_comm]`, `rw [← mul_succ]`, `nth_rw 1 [← ih]` 외 1 |
| 5 | `ih : 0 * k = 0, ⊢ 0 + 0 = 0` | `rw [add_zero]` | 5 | 1 | 1 | `rw [← ih]`, `nth_rw 1 [← ih]`, `nth_rw 2 [← ih]`, `nth_rw 3 [← ih]` |
| 6 | `ih : 0 * k = 0, ⊢ 0 = 0` | `rfl` | 4 | 0 | 1 | `rw [← ih]`, `nth_rw 1 [← ih]`, `nth_rw 2 [← ih]` |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero, mul_zero]` 로 5수.

### mul.3 앞에 있는 다음 수 (theorem, 기준 12수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ succ a * b = a * b + b` | `induction b` | 5 | 1 | 1 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `induction a` |
| 1 | `⊢ succ a * 0 = a * 0 + 0` | `rw [mul_zero]` | 7 | 3 | 3 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `induction a` |
| 2 | `⊢ 0 = a * 0 + 0` | `rw [mul_zero]` | 4 | 3 | 2 | `rw [add_comm]`, `induction a` |
| 3 | `⊢ 0 = 0 + 0` | `rw [add_zero]` | 2 | 1 | 1 | `induction a` |
| 4 | `⊢ 0 = 0` | `rfl` | 2 | 0 | 1 | `induction a` |
| 5 | `ih : succ a * k = a * k + k, ⊢ succ a * succ k = a * succ k + succ k` | `rw [mul_succ]` | 12 | 3 | 3 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `nth_rw 1 [← add_one k]` 외 5 |
| 6 | `ih : succ a * k = a * k + k, ⊢ succ a * k + succ a = a * succ k + succ k` | `rw [mul_succ]` | 17 | 4 | 4 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [← mul_succ]` 외 9 |
| 7 | `ih : succ a * k = a * k + k, ⊢ succ a * k + succ a = a * k + a + succ k` | `rw [ih]` | 18 | 5 | 3 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [add_assoc]` 외 11 |
| 8 | `ih : succ a * k = a * k + k, ⊢ a * k + k + succ a = a * k + a + succ k` | `rw [add_succ]` | 16 | 4 | 2 | `rw [← ih]`, `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]` 외 10 |
| 9 | `ih : succ a * k = a * k + k, ⊢ succ (a * k + k + a) = a * k + a + succ k` | `rw [add_succ]` | 17 | 4 | 2 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]` 외 11 |
| 10 | `ih : succ a * k = a * k + k, ⊢ succ (a * k + k + a) = succ (a * k + a + k)` | `rw [add_right_comm]` | 18 | 3 | 2 | `rw [← ih]`, `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]` 외 12 |
| 11 | `ih : succ a * k = a * k + k, ⊢ succ (a * k + a + k) = succ (a * k + a + k)` | `rfl` | 27 | 3 | 1 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 22 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero, add_succ, add_right_comm]` 로 8수.

### mul.4 연습: 두 배 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * 2 = a + a` | `rw [two_eq_succ_one]` | 2 | 1 | 1 | `induction a` |
| 1 | `⊢ a * succ 1 = a + a` | `rw [mul_succ]` | 5 | 2 | 1 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_one]`, `induction a` |
| 2 | `⊢ a * 1 + a = a + a` | `rw [mul_one]` | 5 | 3 | 1 | `rw [one_eq_succ_zero]`, `rw [add_comm]`, `rw [← mul_succ]`, `induction a` |
| 3 | `⊢ a + a = a + a` | `rfl` | 2 | 0 | 1 | `induction a` |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [two_eq_succ_one, mul_succ, mul_one]` 로 1수.

### mul.5 순서 바꾸기 (theorem, 기준 8수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * b = b * a` | `induction b` | 2 | 0 | 2 |  |
| 1 | `⊢ a * 0 = 0 * a` | `rw [mul_zero]` | 3 | 2 | 2 | `induction a` |
| 2 | `⊢ 0 = 0 * a` | `rw [zero_mul]` | 2 | 1 | 1 | `induction a` |
| 3 | `⊢ 0 = 0` | `rfl` | 2 | 0 | 1 | `induction a` |
| 4 | `ih : a * k = k * a, ⊢ a * succ k = succ k * a` | `rw [mul_succ]` | 8 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `nth_rw 1 [← add_one k]`, `nth_rw 2 [← add_one k]` 외 2 |
| 5 | `ih : a * k = k * a, ⊢ a * k + a = succ k * a` | `rw [ih]` | 6 | 3 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [← mul_succ]` |
| 6 | `ih : a * k = k * a, ⊢ k * a + a = succ k * a` | `rw [succ_mul]` | 6 | 2 | 2 | `rw [← ih]`, `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]` |
| 7 | `ih : a * k = k * a, ⊢ k * a + a = k * a + a` | `rfl` | 10 | 1 | 1 | `rw [← ih]`, `rw [add_comm]`, `rw [← succ_mul]`, `nth_rw 1 [← ih]` 외 5 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_zero, zero_mul, succ_mul]` 로 5수.

### mul.6 연습: 1이 앞에 와도 (practice, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 1 * a = a` | `rw [mul_comm]` | 3 | 2 | 1 | `rw [one_eq_succ_zero]`, `induction a` |
| 1 | `⊢ a * 1 = a` | `rw [mul_one]` | 4 | 3 | 1 | `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `induction a` |
| 2 | `⊢ a = a` | `rfl` | 2 | 0 | 1 | `induction a` |

「정돈」: 한 수 장착 20가지, 가장 짧게는 `simp only [mul_one, mul_comm]` 로 1수.

### mul.7 펼치기 (theorem, 기준 11수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * (b + c) = a * b + a * c` | `induction c` | 8 | 2 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [add_comm (a * b) (a * c)]`, `rw [mul_comm a b]` 외 2 |
| 1 | `⊢ a * (b + 0) = a * b + a * 0` | `rw [add_zero]` | 9 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [add_comm (a * b) (a * 0)]`, `rw [mul_comm a b]` 외 3 |
| 2 | `⊢ a * b = a * b + a * 0` | `rw [mul_zero]` | 8 | 3 | 1 | `rw [add_comm]`, `rw [mul_comm]`, `nth_rw 1 [mul_comm a b]`, `nth_rw 2 [mul_comm a b]` 외 3 |
| 3 | `⊢ a * b = a * b + 0` | `rw [add_zero]` | 7 | 3 | 1 | `rw [add_comm]`, `rw [mul_comm]`, `nth_rw 1 [mul_comm a b]`, `nth_rw 2 [mul_comm a b]` 외 2 |
| 4 | `⊢ a * b = a * b` | `rfl` | 6 | 1 | 1 | `rw [mul_comm]`, `nth_rw 1 [mul_comm a b]`, `nth_rw 2 [mul_comm a b]`, `induction a` 외 1 |
| 5 | `ih : a * (b + k) = a * b + a * k, ⊢ a * (b + succ k) = a * b + a * succ k` | `rw [add_succ]` | 13 | 4 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [mul_comm]` 외 7 |
| 6 | `ih : a * (b + k) = a * b + a * k, ⊢ a * succ (b + k) = a * b + a * succ k` | `rw [mul_succ]` | 13 | 3 | 2 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 7 |
| 7 | `ih : a * (b + k) = a * b + a * k, ⊢ a * (b + k) + a = a * b + a * succ k` | `rw [mul_succ]` | 11 | 4 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [← mul_succ]` 외 5 |
| 8 | `ih : a * (b + k) = a * b + a * k, ⊢ a * (b + k) + a = a * b + (a * k + a)` | `rw [ih]` | 12 | 4 | 2 | `rw [add_comm]`, `rw [add_left_comm]`, `rw [← mul_succ]`, `rw [mul_comm]` 외 6 |
| 9 | `ih : a * (b + k) = a * b + a * k, ⊢ a * b + a * k + a = a * b + (a * k + a)` | `rw [add_assoc]` | 15 | 5 | 2 | `rw [← ih]`, `rw [add_comm]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 9 |
| 10 | `ih : a * (b + k) = a * b + a * k, ⊢ a * b + (a * k + a) = a * b + (a * k + a)` | `rfl` | 20 | 3 | 1 | `rw [add_comm]`, `rw [← add_assoc]`, `rw [add_left_comm]`, `rw [← mul_succ]` 외 15 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero, add_assoc, mul_zero]` 로 7수.

### mul.8 연습: 반대쪽 펼치기 (practice, 기준 5수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a + b) * c = a * c + b * c` | `rw [mul_comm]` | 8 | 2 | 3 | `rw [add_comm]`, `rw [add_comm (a * c) (b * c)]`, `induction a`, `induction b` 외 1 |
| 1 | `⊢ c * (a + b) = a * c + b * c` | `rw [mul_add]` | 9 | 3 | 3 | `rw [add_comm]`, `rw [mul_comm]`, `rw [add_comm (a * c) (b * c)]`, `induction a` 외 2 |
| 2 | `⊢ c * a + c * b = a * c + b * c` | `rw [mul_comm c a]` | 10 | 2 | 4 | `rw [add_comm]`, `rw [← mul_add]`, `rw [add_comm (a * c) (b * c)]`, `induction a` 외 2 |
| 3 | `⊢ a * c + c * b = a * c + b * c` | `rw [mul_comm c b]` | 10 | 2 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [add_comm (a * c) (b * c)]`, `nth_rw 1 [mul_comm a c]` 외 4 |
| 4 | `⊢ a * c + b * c = a * c + b * c` | `rfl` | 12 | 2 | 1 | `rw [add_comm]`, `rw [mul_comm]`, `nth_rw 1 [add_comm (a * c) (b * c)]`, `nth_rw 2 [add_comm (a * c) (b * c)]` 외 7 |

「정돈」: 한 수 장착 23가지, 가장 짧게는 `simp only [mul_comm, mul_add]` 로 1수.

### mul.9 괄호 옮기기 (theorem, 기준 10수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * b * c = a * (b * c)` | `induction c` | 7 | 1 | 2 | `rw [mul_comm]`, `rw [mul_comm a b]`, `rw [mul_comm a (b * c)]`, `rw [mul_comm b c]` 외 1 |
| 1 | `⊢ a * b * 0 = a * (b * 0)` | `rw [mul_zero]` | 8 | 2 | 2 | `rw [mul_comm]`, `rw [mul_comm a b]`, `rw [mul_comm a (b * 0)]`, `rw [mul_comm b 0]` 외 2 |
| 2 | `⊢ 0 = a * (b * 0)` | `rw [mul_zero]` | 5 | 2 | 1 | `rw [mul_comm]`, `rw [mul_comm b 0]`, `induction a`, `induction b` |
| 3 | `⊢ 0 = a * 0` | `rw [mul_zero]` | 4 | 2 | 1 | `rw [mul_comm]`, `induction a`, `induction b` |
| 4 | `⊢ 0 = 0` | `rfl` | 3 | 0 | 1 | `induction a`, `induction b` |
| 5 | `ih : a * b * k = a * (b * k), ⊢ a * b * succ k = a * (b * succ k)` | `rw [mul_succ]` | 12 | 2 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [mul_comm]`, `nth_rw 1 [← add_one k]` 외 6 |
| 6 | `ih : a * b * k = a * (b * k), ⊢ a * b * k + a * b = a * (b * succ k)` | `rw [mul_succ]` | 11 | 4 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [← mul_succ]` 외 5 |
| 7 | `ih : a * b * k = a * (b * k), ⊢ a * b * k + a * b = a * (b * k + b)` | `rw [mul_add]` | 11 | 4 | 2 | `rw [add_comm]`, `rw [← mul_succ]`, `rw [mul_comm]`, `rw [add_comm (b * k) b]` 외 5 |
| 8 | `ih : a * b * k = a * (b * k), ⊢ a * b * k + a * b = a * (b * k) + a * b` | `rw [ih]` | 12 | 3 | 2 | `rw [add_comm]`, `rw [← mul_succ]`, `rw [mul_comm]`, `rw [← mul_add]` 외 6 |
| 9 | `ih : a * b * k = a * (b * k), ⊢ a * (b * k) + a * b = a * (b * k) + a * b` | `rfl` | 17 | 2 | 1 | `rw [← ih]`, `rw [add_comm]`, `rw [mul_comm]`, `rw [← mul_add]` 외 12 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_zero]` 로 7수.

### pow.10 연습: 곱셈에서도 앞의 둘 바꾸기 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * (b * c) = b * (a * c)` | `rw [← mul_assoc]` | 9 | 1 | 6 | `induction a`, `induction b`, `induction c` |
| 1 | `⊢ a * b * c = b * (a * c)` | `rw [mul_comm a b]` | 9 | 2 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [mul_comm b (a * c)]`, `rw [mul_comm a c]` 외 3 |
| 2 | `⊢ b * a * c = b * (a * c)` | `rw [mul_assoc]` | 9 | 2 | 2 | `rw [mul_comm]`, `rw [mul_comm b a]`, `rw [mul_comm b (a * c)]`, `rw [mul_comm a c]` 외 3 |
| 3 | `⊢ b * (a * c) = b * (a * c)` | `rfl` | 12 | 1 | 1 | `rw [mul_comm]`, `rw [← mul_assoc]`, `nth_rw 1 [mul_comm b (a * c)]`, `nth_rw 1 [mul_comm a c]` 외 7 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_assoc]` 로 3수.

### pow.11 연습: 가운데 둘 바꾸기 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * b * (c * d) = a * c * (b * d)` | `rw [mul_assoc]` | 16 | 3 | 2 | `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [mul_comm a b]` 외 10 |
| 1 | `⊢ a * (b * (c * d)) = a * c * (b * d)` | `rw [mul_left_comm b c d]` | 17 | 3 | 2 | `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [mul_comm b (c * d)]` 외 11 |
| 2 | `⊢ a * (c * (b * d)) = a * c * (b * d)` | `rw [← mul_assoc]` | 17 | 3 | 2 | `rw [mul_comm]`, `rw [mul_left_comm]`, `rw [mul_comm c (b * d)]`, `nth_rw 1 [mul_comm b d]` 외 11 |
| 3 | `⊢ a * c * (b * d) = a * c * (b * d)` | `rfl` | 21 | 3 | 1 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 16 |

「정돈」: 한 수 장착 51가지, 가장 짧게는 `simp only [mul_comm, mul_left_comm]` 로 1수.

### mul.vine 연습: 곱셈에도 덩굴이 (practice, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * b * (c * d) = d * b * (c * a)` | `rw [mul_comm]` | 16 | 3 | 6 | `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_comm c d]`, `rw [mul_comm c a]` 외 6 |
| 1 | `⊢ c * d * (a * b) = d * b * (c * a)` | `rw [mul_assoc]` | 16 | 3 | 4 | `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [mul_comm c d]` 외 8 |
| 2 | `⊢ c * (d * (a * b)) = d * b * (c * a)` | `rw [mul_comm a b]` | 17 | 3 | 4 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 9 |
| 3 | `⊢ c * (d * (b * a)) = d * b * (c * a)` | `rw [← mul_assoc d b a]` | 17 | 3 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 11 |
| 4 | `⊢ c * (d * b * a) = d * b * (c * a)` | `rw [mul_left_comm]` | 16 | 3 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_comm (d * b) a]` 외 10 |
| 5 | `⊢ d * b * (c * a) = d * b * (c * a)` | `rfl` | 21 | 3 | 1 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 16 |

「정돈」: 한 수 장착 26가지, 가장 짧게는 `simp only [mul_comm, mul_left_comm]` 로 1수.

### mul.10 보스: 네 조각 밭 (boss, 기준 5수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a + b) * (c + d) = a * c + a * d + b * c + b * d` | `rw [add_mul]` | 21 | 6 | 3 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [mul_comm]`, `rw [mul_add]` 외 14 |
| 1 | `⊢ a * (c + d) + b * (c + d) = a * c + a * d + b * c + b * d` | `rw [mul_add]` | 24 | 5 | 4 | `rw [add_comm]`, `rw [add_right_comm]`, `rw [mul_comm]`, `rw [← add_mul]` 외 16 |
| 2 | `⊢ a * c + a * d + b * (c + d) = a * c + a * d + b * c + b * d` | `rw [mul_add]` | 28 | 5 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [mul_comm]` 외 22 |
| 3 | `⊢ a * c + a * d + (b * c + b * d) = a * c + a * d + b * c + b * d` | `rw [← add_assoc]` | 31 | 5 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 25 |
| 4 | `⊢ a * c + a * d + b * c + b * d = a * c + a * d + b * c + b * d` | `rfl` | 34 | 4 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [mul_comm]` 외 29 |

### mul.c1 도전: 세 배 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a * 3 = a + a + a` | `rw [three_eq_succ_two]` | 5 | 3 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `induction a` |
| 1 | `⊢ a * succ 2 = a + a + a` | `rw [mul_succ]` | 9 | 4 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← three_eq_succ_two]` 외 3 |
| 2 | `⊢ a * 2 + a = a + a + a` | `rw [mul_two]` | 8 | 5 | 2 | `rw [two_eq_succ_one]`, `rw [add_comm]`, `rw [add_assoc]`, `rw [← mul_succ]` 외 2 |
| 3 | `⊢ a + a + a = a + a + a` | `rfl` | 8 | 1 | 1 | `rw [add_comm]`, `rw [← mul_two]`, `nth_rw 1 [add_comm (a + a) a]`, `nth_rw 2 [add_comm (a + a) a]` 외 3 |

### mul.c2 도전: 2 × 2 = 4 (challenge, 기준 7수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 2 * 2 = 4` | `rw [mul_two]` | 5 | 3 | 2 | `rw [two_eq_succ_one]`, `nth_rw 1 [two_eq_succ_one]`, `nth_rw 2 [two_eq_succ_one]` |
| 1 | `⊢ 2 + 2 = 4` | `nth_rw 2 [two_eq_succ_one]` | 5 | 2 | 3 | `rw [two_eq_succ_one]`, `rw [← mul_two]` |
| 2 | `⊢ 2 + succ 1 = 4` | `rw [add_succ]` | 7 | 5 | 2 | `rw [one_eq_succ_zero]`, `rw [two_eq_succ_one]`, `rw [← two_eq_succ_one]`, `rw [← add_one]` 외 1 |
| 3 | `⊢ succ (2 + 1) = 4` | `rw [add_one]` | 9 | 5 | 2 | `rw [one_eq_succ_zero]`, `rw [two_eq_succ_one]`, `rw [← add_succ]`, `rw [← add_one]` 외 3 |
| 4 | `⊢ succ (succ 2) = 4` | `rw [four_eq_succ_three]` | 7 | 2 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← add_one 2]` 외 1 |
| 5 | `⊢ succ (succ 2) = succ 3` | `rw [three_eq_succ_two]` | 10 | 2 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← four_eq_succ_three]` 외 4 |
| 6 | `⊢ succ (succ 2) = succ (succ 2)` | `rfl` | 17 | 1 | 1 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← three_eq_succ_two]` 외 12 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_one, three_eq_succ_two, four_eq_succ_three]` 로 4수.

### mul.c3 도전: 같은 것 둘 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a + a) * b = 2 * (a * b)` | `rw [← mul_two]` | 10 | 4 | 5 | `rw [two_eq_succ_one]`, `rw [mul_comm]`, `rw [mul_comm a b]`, `induction a` 외 1 |
| 1 | `⊢ a * 2 * b = 2 * (a * b)` | `rw [mul_comm a 2]` | 13 | 5 | 4 | `rw [two_eq_succ_one]`, `rw [mul_two]`, `rw [mul_comm]`, `nth_rw 1 [two_eq_succ_one]` 외 5 |
| 2 | `⊢ 2 * a * b = 2 * (a * b)` | `rw [mul_assoc]` | 12 | 4 | 2 | `rw [two_eq_succ_one]`, `rw [mul_comm]`, `rw [mul_left_comm]`, `nth_rw 1 [two_eq_succ_one]` 외 6 |
| 3 | `⊢ 2 * (a * b) = 2 * (a * b)` | `rfl` | 17 | 3 | 1 | `rw [two_eq_succ_one]`, `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 12 |

### mul.c4 도전: 한 줄씩 넓힌 밭 (challenge, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a + 1) * (b + 1) = a * b + a + b + 1` | `rw [add_mul]` | 23 | 8 | 4 | `rw [one_eq_succ_zero]`, `rw [add_comm]`, `rw [add_right_comm]`, `rw [mul_comm]` 외 15 |
| 1 | `⊢ a * (b + 1) + 1 * (b + 1) = a * b + a + b + 1` | `rw [mul_add]` | 29 | 8 | 5 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_right_comm]` 외 20 |
| 2 | `⊢ a * b + a * 1 + 1 * (b + 1) = a * b + a + b + 1` | `rw [mul_one]` | 31 | 9 | 3 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 24 |
| 3 | `⊢ a * b + a + 1 * (b + 1) = a * b + a + b + 1` | `rw [one_mul]` | 29 | 8 | 2 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 23 |
| 4 | `⊢ a * b + a + (b + 1) = a * b + a + b + 1` | `rw [← add_assoc]` | 27 | 7 | 2 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 21 |
| 5 | `⊢ a * b + a + b + 1 = a * b + a + b + 1` | `rfl` | 32 | 6 | 1 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 27 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_assoc, mul_one, one_mul]` 로 3수.

### mul.c5 도전: 한 칸 큰 정사각형 (challenge, 기준 8수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a + 1) * (a + 1) = a * a + 2 * a + 1` | `rw [mul_add]` | 21 | 8 | ? |  |
| 1 | `⊢ (a + 1) * a + (a + 1) * 1 = a * a + 2 * a + 1` | `rw [mul_one]` | 26 | 9 | ? |  |
| 2 | `⊢ (a + 1) * a + (a + 1) = a * a + 2 * a + 1` | `rw [add_mul]` | 24 | 9 | 4 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 16 |
| 3 | `⊢ a * a + 1 * a + (a + 1) = a * a + 2 * a + 1` | `rw [two_eq_succ_one]` | 24 | 8 | 2 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 18 |
| 4 | `⊢ a * a + 1 * a + (a + 1) = a * a + succ 1 * a + 1` | `rw [succ_mul]` | 27 | 8 | 2 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [add_one]`, `rw [← add_one]` 외 21 |
| 5 | `⊢ a * a + 1 * a + (a + 1) = a * a + (1 * a + a) + 1` | `rw [← add_assoc]` | 29 | 7 | 2 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 23 |
| 6 | `⊢ a * a + 1 * a + a + 1 = a * a + (1 * a + a) + 1` | `rw [← add_assoc]` | 29 | 7 | 2 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 23 |
| 7 | `⊢ a * a + 1 * a + a + 1 = a * a + 1 * a + a + 1` | `rfl` | 35 | 6 | 1 | `rw [one_eq_succ_zero]`, `rw [add_one]`, `rw [add_comm]`, `rw [add_assoc]` 외 30 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [two_eq_succ_one, add_assoc, succ_mul]` 로 4수.

### pow.1 아무것도 안 곱하면 (theorem, 기준 2수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 0 ^ 0 = 1` | `rw [pow_zero]` | 2 | 2 | 1 | `rw [one_eq_succ_zero]` |
| 1 | `⊢ 1 = 1` | `rfl` | 4 | 1 | 1 | `rw [one_eq_succ_zero]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]` |

「정돈」: 한 수 장착 379가지, 가장 짧게는 `simp only [pow_zero]` 로 1수.

### pow.2 한 번 곱하면 (theorem, 기준 5수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ 1 = a` | `rw [one_eq_succ_zero]` | 2 | 1 | 1 | `induction a` |
| 1 | `⊢ a ^ succ 0 = a` | `rw [pow_succ]` | 5 | 1 | 1 | `rw [← one_eq_succ_zero]`, `rw [← add_one]`, `rw [← one_add]`, `induction a` |
| 2 | `⊢ a ^ 0 * a = a` | `rw [pow_zero]` | 4 | 2 | 1 | `rw [mul_comm]`, `rw [← pow_succ]`, `induction a` |
| 3 | `⊢ 1 * a = a` | `rw [one_mul]` | 4 | 3 | 1 | `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `induction a` |
| 4 | `⊢ a = a` | `rfl` | 2 | 0 | 1 | `induction a` |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [one_mul, pow_zero, pow_succ]` 로 2수.

### pow.3 연습: 제곱 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ 2 = a * a` | `rw [two_eq_succ_one]` | 2 | 1 | 1 | `induction a` |
| 1 | `⊢ a ^ succ 1 = a * a` | `rw [pow_succ]` | 5 | 2 | 1 | `rw [one_eq_succ_zero]`, `rw [← two_eq_succ_one]`, `rw [← add_one]`, `induction a` |
| 2 | `⊢ a ^ 1 * a = a * a` | `rw [pow_one]` | 5 | 3 | 1 | `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `rw [← pow_succ]`, `induction a` |
| 3 | `⊢ a * a = a * a` | `rfl` | 2 | 0 | 1 | `induction a` |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [two_eq_succ_one, pow_succ, pow_one]` 로 1수.

### pow.4 1은 아무리 곱해도 (theorem, 기준 7수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 1 ^ n = 1` | `induction n` | 4 | 1 | 1 | `rw [one_eq_succ_zero]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]` |
| 1 | `⊢ 1 ^ 0 = 1` | `rw [pow_zero]` | 4 | 2 | 1 | `rw [one_eq_succ_zero]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]` |
| 2 | `⊢ 1 = 1` | `rfl` | 4 | 1 | 1 | `rw [one_eq_succ_zero]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]` |
| 3 | `ih : 1 ^ k = 1, ⊢ 1 ^ succ k = 1` | `rw [pow_succ]` | 9 | 2 | 2 | `rw [← ih]`, `rw [one_eq_succ_zero]`, `rw [← add_one]`, `rw [← one_add]` 외 3 |
| 4 | `ih : 1 ^ k = 1, ⊢ 1 ^ k * 1 = 1` | `rw [ih]` | 12 | 4 | 3 | `rw [← ih]`, `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `rw [← pow_succ]` 외 5 |
| 5 | `ih : 1 ^ k = 1, ⊢ 1 * 1 = 1` | `rw [mul_one]` | 10 | 2 | 1 | `rw [← ih]`, `rw [one_eq_succ_zero]`, `rw [← pow_two]`, `nth_rw 1 [← ih]` 외 5 |
| 6 | `ih : 1 ^ k = 1, ⊢ 1 = 1` | `rfl` | 7 | 1 | 1 | `rw [← ih]`, `rw [one_eq_succ_zero]`, `nth_rw 1 [← ih]`, `nth_rw 2 [← ih]` 외 2 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_one, pow_zero]` 로 5수.

### pow.5 연습: 0을 한 번이라도 곱하면 (practice, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 0 ^ succ n = 0` | `rw [pow_succ]` | 4 | 1 | 1 | `rw [← add_one]`, `rw [← one_add]`, `induction n` |
| 1 | `⊢ 0 ^ n * 0 = 0` | `rw [mul_zero]` | 4 | 2 | 1 | `rw [mul_comm]`, `rw [← pow_succ]`, `induction n` |
| 2 | `⊢ 0 = 0` | `rfl` | 2 | 0 | 1 | `induction n` |

「정돈」: 한 수 장착 31가지, 가장 짧게는 `simp only [mul_zero, pow_succ]` 로 1수.

### pow.two_pow_succ 연습: 두 배씩 자란다 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ 2 ^ (n + 1) = 2 ^ n + 2 ^ n` | `rw [add_one]` | 9 | 4 | 2 | `rw [one_eq_succ_zero]`, `rw [two_eq_succ_one]`, `rw [add_comm]`, `nth_rw 1 [two_eq_succ_one]` 외 3 |
| 1 | `⊢ 2 ^ succ n = 2 ^ n + 2 ^ n` | `rw [pow_succ]` | 9 | 2 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `nth_rw 1 [two_eq_succ_one]` 외 3 |
| 2 | `⊢ 2 ^ n * 2 = 2 ^ n + 2 ^ n` | `rw [mul_two]` | 10 | 3 | 2 | `rw [two_eq_succ_one]`, `rw [mul_comm]`, `rw [← pow_succ]`, `nth_rw 1 [two_eq_succ_one]` 외 4 |
| 3 | `⊢ 2 ^ n + 2 ^ n = 2 ^ n + 2 ^ n` | `rfl` | 10 | 1 | 1 | `rw [two_eq_succ_one]`, `rw [← mul_two]`, `nth_rw 1 [two_eq_succ_one]`, `nth_rw 2 [two_eq_succ_one]` 외 5 |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [add_one, mul_two, pow_succ]` 로 1수.

### pow.6 지수 더하기 (theorem, 기준 11수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ (m + n) = a ^ m * a ^ n` | `induction n` | 5 | 2 | 1 | `rw [add_comm]`, `rw [mul_comm]`, `induction a`, `induction m` |
| 1 | `⊢ a ^ (m + 0) = a ^ m * a ^ 0` | `rw [add_zero]` | 6 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `induction a`, `induction m` |
| 2 | `⊢ a ^ m = a ^ m * a ^ 0` | `rw [pow_zero]` | 4 | 2 | 1 | `rw [mul_comm]`, `induction a`, `induction m` |
| 3 | `⊢ a ^ m = a ^ m * 1` | `rw [mul_one]` | 5 | 3 | 1 | `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `induction a`, `induction m` |
| 4 | `⊢ a ^ m = a ^ m` | `rfl` | 3 | 0 | 1 | `induction a`, `induction m` |
| 5 | `ih : a ^ (m + k) = a ^ m * a ^ k, ⊢ a ^ (m + succ k) = a ^ m * a ^ succ k` | `rw [add_succ]` | 10 | 4 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [mul_comm]` 외 4 |
| 6 | `ih : a ^ (m + k) = a ^ m * a ^ k, ⊢ a ^ succ (m + k) = a ^ m * a ^ succ k` | `rw [pow_succ]` | 10 | 3 | 2 | `rw [← add_succ]`, `rw [← add_one]`, `rw [← succ_add]`, `rw [← one_add]` 외 4 |
| 7 | `ih : a ^ (m + k) = a ^ m * a ^ k, ⊢ a ^ (m + k) * a = a ^ m * a ^ succ k` | `rw [pow_succ]` | 8 | 4 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [mul_comm]` 외 2 |
| 8 | `ih : a ^ (m + k) = a ^ m * a ^ k, ⊢ a ^ (m + k) * a = a ^ m * (a ^ k * a)` | `rw [ih]` | 9 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [mul_left_comm]`, `rw [← pow_succ]` 외 3 |
| 9 | `ih : a ^ (m + k) = a ^ m * a ^ k, ⊢ a ^ m * a ^ k * a = a ^ m * (a ^ k * a)` | `rw [mul_assoc]` | 9 | 3 | 2 | `rw [← ih]`, `rw [mul_comm]`, `rw [mul_left_comm]`, `rw [← pow_succ]` 외 3 |
| 10 | `ih : a ^ (m + k) = a ^ m * a ^ k, ⊢ a ^ m * (a ^ k * a) = a ^ m * (a ^ k * a)` | `rfl` | 15 | 2 | 1 | `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [← pow_succ]` 외 10 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_zero, mul_one, pow_zero]` 로 8수.

### pow.7 연습: 세 갈래 (practice, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ (m + n + p) = a ^ m * a ^ n * a ^ p` | `rw [pow_add]` | 13 | 6 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [mul_comm]` 외 7 |
| 1 | `⊢ a ^ (m + n) * a ^ p = a ^ m * a ^ n * a ^ p` | `rw [pow_add]` | 12 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← pow_add]` 외 6 |
| 2 | `⊢ a ^ m * a ^ n * a ^ p = a ^ m * a ^ n * a ^ p` | `rfl` | 16 | 2 | 1 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← pow_add]`, `nth_rw 1 [mul_comm (a ^ m * a ^ n) (a ^ p)]` 외 11 |

「정돈」: 한 수 장착 499가지, 가장 짧게는 `simp only [pow_add]` 로 1수.

### pow.sq_tower 연습: 제곱의 탑 (practice, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a ^ m) ^ 2 = a ^ (m + m)` | `rw [pow_two]` | 6 | 3 | 2 | `rw [two_eq_succ_one]`, `rw [← mul_two]`, `induction a`, `induction m` |
| 1 | `⊢ a ^ m * a ^ m = a ^ (m + m)` | `rw [pow_add]` | 6 | 1 | 2 | `rw [← mul_two]`, `rw [← pow_two]`, `induction a`, `induction m` |
| 2 | `⊢ a ^ m * a ^ m = a ^ m * a ^ m` | `rfl` | 9 | 0 | 1 | `rw [← pow_two]`, `rw [← pow_add]`, `nth_rw 1 [← pow_two (a ^ m)]`, `nth_rw 2 [← pow_two (a ^ m)]` 외 4 |

「정돈」: 한 수 장착 32가지, 가장 짧게는 `simp only [pow_two, pow_add]` 로 1수.

### pow.8 지수 곱하기 (theorem, 기준 10수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ (m * n) = (a ^ m) ^ n` | `induction n` | 4 | 1 | 1 | `rw [mul_comm]`, `induction a`, `induction m` |
| 1 | `⊢ a ^ (m * 0) = (a ^ m) ^ 0` | `rw [mul_zero]` | 5 | 3 | 2 | `rw [mul_comm]`, `induction a`, `induction m` |
| 2 | `⊢ a ^ 0 = (a ^ m) ^ 0` | `rw [pow_zero]` | 4 | 1 | 2 | `induction a`, `induction m` |
| 3 | `⊢ 1 = (a ^ m) ^ 0` | `rw [pow_zero]` | 4 | 2 | 1 | `rw [one_eq_succ_zero]`, `induction a`, `induction m` |
| 4 | `⊢ 1 = 1` | `rfl` | 6 | 1 | 1 | `rw [one_eq_succ_zero]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]`, `induction a` 외 1 |
| 5 | `ih : a ^ (m * k) = (a ^ m) ^ k, ⊢ a ^ (m * succ k) = (a ^ m) ^ succ k` | `rw [mul_succ]` | 9 | 3 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [mul_comm]`, `nth_rw 1 [← add_one k]` 외 3 |
| 6 | `ih : a ^ (m * k) = (a ^ m) ^ k, ⊢ a ^ (m * k + m) = (a ^ m) ^ succ k` | `rw [pow_add]` | 7 | 4 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [add_comm]`, `rw [← mul_succ]` 외 1 |
| 7 | `ih : a ^ (m * k) = (a ^ m) ^ k, ⊢ a ^ (m * k) * a ^ m = (a ^ m) ^ succ k` | `rw [pow_succ]` | 7 | 3 | 2 | `rw [← add_one]`, `rw [← one_add]`, `rw [mul_comm]`, `rw [← pow_add]` 외 1 |
| 8 | `ih : a ^ (m * k) = (a ^ m) ^ k, ⊢ a ^ (m * k) * a ^ m = (a ^ m) ^ k * a ^ m` | `rw [ih]` | 7 | 2 | 2 | `rw [mul_comm]`, `rw [← pow_succ]`, `rw [← pow_add]`, `rw [mul_comm m k]` 외 1 |
| 9 | `ih : a ^ (m * k) = (a ^ m) ^ k, ⊢ (a ^ m) ^ k * a ^ m = (a ^ m) ^ k * a ^ m` | `rfl` | 10 | 1 | 1 | `rw [← ih]`, `rw [mul_comm]`, `rw [← pow_succ]`, `nth_rw 1 [← ih]` 외 5 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_zero, pow_zero]` 로 7수.

### pow.9 연습: 탑 뒤집기 (practice, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a ^ m) ^ n = (a ^ n) ^ m` | `rw [← pow_mul]` | 5 | 0 | 2 | `induction a`, `induction m`, `induction n` |
| 1 | `⊢ a ^ (m * n) = (a ^ n) ^ m` | `rw [← pow_mul]` | 6 | 2 | 2 | `rw [pow_mul]`, `induction a`, `induction m`, `induction n` |
| 2 | `⊢ a ^ (m * n) = a ^ (n * m)` | `rw [mul_comm]` | 7 | 2 | 2 | `rw [pow_mul]`, `rw [pow_mul a n m]`, `induction a`, `induction m` 외 1 |
| 3 | `⊢ a ^ (n * m) = a ^ (n * m)` | `rfl` | 10 | 2 | 1 | `rw [mul_comm]`, `rw [pow_mul]`, `nth_rw 1 [mul_comm n m]`, `nth_rw 2 [mul_comm n m]` 외 5 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_comm]` 로 3수.

### pow.two_roads 연습: 두 길 (practice, 기준 3수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ (m * (n + p)) = (a ^ m) ^ n * (a ^ m) ^ p` | `rw [pow_mul]` | 12 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [mul_add]`, `rw [← pow_mul]` 외 6 |
| 1 | `⊢ (a ^ m) ^ (n + p) = (a ^ m) ^ n * (a ^ m) ^ p` | `rw [pow_add]` | 11 | 3 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [← pow_mul]`, `rw [← pow_mul a m n]` 외 5 |
| 2 | `⊢ (a ^ m) ^ n * (a ^ m) ^ p = (a ^ m) ^ n * (a ^ m) ^ p` | `rfl` | 16 | 1 | 1 | `rw [mul_comm]`, `rw [← pow_add]`, `rw [← pow_mul]`, `nth_rw 1 [mul_comm ((a ^ m) ^ n) ((a ^ m) ^ p)]` 외 11 |

「정돈」: 한 수 장착 34가지, 가장 짧게는 `simp only [pow_add, pow_mul]` 로 1수.

### pow.12 곱의 거듭제곱 (theorem, 기준 14수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a * b) ^ n = a ^ n * b ^ n` | `induction n` | 5 | 1 | 1 | `rw [mul_comm]`, `rw [mul_comm (a ^ n) (b ^ n)]`, `induction a`, `induction b` |
| 1 | `⊢ (a * b) ^ 0 = a ^ 0 * b ^ 0` | `rw [pow_zero]` | 7 | 2 | 3 | `rw [mul_comm]`, `rw [mul_comm (a ^ 0) (b ^ 0)]`, `induction a`, `induction b` |
| 2 | `⊢ 1 = a ^ 0 * b ^ 0` | `rw [pow_zero]` | 6 | 3 | 2 | `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `induction a`, `induction b` |
| 3 | `⊢ 1 = 1 * b ^ 0` | `rw [pow_zero]` | 8 | 4 | 2 | `rw [one_eq_succ_zero]`, `rw [mul_comm]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]` 외 2 |
| 4 | `⊢ 1 = 1 * 1` | `rw [mul_one]` | 8 | 2 | 1 | `rw [one_eq_succ_zero]`, `rw [← pow_two]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]` 외 3 |
| 5 | `⊢ 1 = 1` | `rfl` | 6 | 1 | 1 | `rw [one_eq_succ_zero]`, `nth_rw 1 [one_eq_succ_zero]`, `nth_rw 2 [one_eq_succ_zero]`, `induction a` 외 1 |
| 6 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ (a * b) ^ succ k = a ^ succ k * b ^ succ k` | `rw [pow_succ]` | 13 | 2 | 3 | `rw [← add_one]`, `rw [← one_add]`, `rw [mul_comm]`, `nth_rw 1 [← add_one k]` 외 6 |
| 7 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ (a * b) ^ k * (a * b) = a ^ succ k * b ^ succ k` | `rw [pow_succ]` | 16 | 4 | 3 | `rw [← add_one]`, `rw [← one_add]`, `rw [mul_comm]`, `rw [← mul_assoc]` 외 9 |
| 8 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ (a * b) ^ k * (a * b) = a ^ k * a * b ^ succ k` | `rw [pow_succ]` | 14 | 5 | 3 | `rw [← add_one]`, `rw [← one_add]`, `rw [mul_comm]`, `rw [← mul_assoc]` 외 7 |
| 9 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ (a * b) ^ k * (a * b) = a ^ k * a * (b ^ k * b)` | `rw [ih]` | 15 | 4 | 2 | `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [← pow_succ]` 외 9 |
| 10 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ a ^ k * b ^ k * (a * b) = a ^ k * a * (b ^ k * b)` | `rw [mul_assoc]` | 15 | 3 | 2 | `rw [← ih]`, `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 9 |
| 11 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ a ^ k * (b ^ k * (a * b)) = a ^ k * a * (b ^ k * b)` | `rw [mul_left_comm (b ^ k) a b]` | 15 | 3 | 2 | `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [← pow_succ]` 외 9 |
| 12 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ a ^ k * (a * (b ^ k * b)) = a ^ k * a * (b ^ k * b)` | `rw [← mul_assoc]` | 17 | 3 | 2 | `rw [mul_comm]`, `rw [mul_left_comm]`, `rw [← pow_succ]`, `rw [mul_comm a (b ^ k * b)]` 외 11 |
| 13 | `ih : (a * b) ^ k = a ^ k * b ^ k, ⊢ a ^ k * a * (b ^ k * b) = a ^ k * a * (b ^ k * b)` | `rfl` | 22 | 3 | 1 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 17 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [mul_one, mul_assoc, pow_zero]` 로 9수.

### pow.13 연습: 모았다가 펼치기 (practice, 기준 5수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ m * b ^ m * (a ^ n * b ^ n) = a ^ (m + n) * b ^ (m + n)` | `rw [← mul_pow]` | 19 | 5 | 3 | `rw [add_comm]`, `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← mul_assoc]` 외 12 |
| 1 | `⊢ (a * b) ^ m * (a ^ n * b ^ n) = a ^ (m + n) * b ^ (m + n)` | `rw [← mul_pow]` | 18 | 5 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [← mul_assoc]`, `rw [mul_left_comm]` 외 12 |
| 2 | `⊢ (a * b) ^ m * (a * b) ^ n = a ^ (m + n) * b ^ (m + n)` | `rw [← pow_add]` | 17 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [pow_add]`, `rw [mul_pow]` 외 11 |
| 3 | `⊢ (a * b) ^ (m + n) = a ^ (m + n) * b ^ (m + n)` | `rw [mul_pow]` | 15 | 4 | 2 | `rw [add_comm]`, `rw [mul_comm]`, `rw [pow_add]`, `nth_rw 1 [add_comm m n]` 외 9 |
| 4 | `⊢ a ^ (m + n) * b ^ (m + n) = a ^ (m + n) * b ^ (m + n)` | `rfl` | 21 | 3 | 1 | `rw [add_comm]`, `rw [mul_comm]`, `rw [pow_add]`, `rw [← mul_pow]` 외 16 |

「정돈」: 한 수 장착 1가지, 가장 짧게는 `simp only [mul_assoc, mul_left_comm, pow_add]` 로 1수.

### pow.14 보스: 탑 속의 곱 (boss, 기준 6수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m` | `rw [← mul_pow]` | 10 | 2 | 2 | `rw [mul_comm]`, `rw [mul_pow]`, `rw [mul_comm (a ^ n) (b ^ n)]`, `rw [mul_pow (a ^ n) (b ^ n) m]` 외 4 |
| 1 | `⊢ ((a * b) ^ m) ^ n = (a ^ n * b ^ n) ^ m` | `rw [← pow_mul]` | 10 | 2 | 2 | `rw [mul_comm]`, `rw [mul_pow]`, `rw [mul_comm (a ^ n) (b ^ n)]`, `rw [mul_pow (a ^ n) (b ^ n) m]` 외 4 |
| 2 | `⊢ (a * b) ^ (m * n) = (a ^ n * b ^ n) ^ m` | `rw [mul_comm m n]` | 11 | 3 | 2 | `rw [mul_comm]`, `rw [pow_mul]`, `rw [mul_pow]`, `rw [mul_comm (a ^ n) (b ^ n)]` 외 5 |
| 3 | `⊢ (a * b) ^ (n * m) = (a ^ n * b ^ n) ^ m` | `rw [pow_mul]` | 11 | 3 | 2 | `rw [mul_comm]`, `rw [mul_pow]`, `rw [mul_comm n m]`, `rw [mul_comm (a ^ n) (b ^ n)]` 외 5 |
| 4 | `⊢ ((a * b) ^ n) ^ m = (a ^ n * b ^ n) ^ m` | `rw [mul_pow]` | 10 | 2 | 2 | `rw [mul_comm]`, `rw [← pow_mul]`, `rw [mul_comm (a ^ n) (b ^ n)]`, `rw [mul_pow (a ^ n) (b ^ n) m]` 외 4 |
| 5 | `⊢ (a ^ n * b ^ n) ^ m = (a ^ n * b ^ n) ^ m` | `rfl` | 14 | 2 | 1 | `rw [mul_comm]`, `rw [mul_pow]`, `rw [← mul_pow]`, `nth_rw 1 [mul_comm (a ^ n) (b ^ n)]` 외 9 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [pow_mul, mul_pow]` 로 4수.

### pow.c2 도전: 세제곱 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ 3 = a * a * a` | `rw [three_eq_succ_two]` | 4 | 2 | 2 | `rw [mul_comm]`, `induction a` |
| 1 | `⊢ a ^ succ 2 = a * a * a` | `rw [pow_succ]` | 8 | 3 | 2 | `rw [two_eq_succ_one]`, `rw [← add_one]`, `rw [← one_add]`, `rw [← three_eq_succ_two]` 외 2 |
| 2 | `⊢ a ^ 2 * a = a * a * a` | `rw [pow_two]` | 7 | 4 | 2 | `rw [two_eq_succ_one]`, `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← pow_succ]` 외 1 |
| 3 | `⊢ a * a * a = a * a * a` | `rfl` | 8 | 1 | 1 | `rw [mul_comm]`, `rw [← pow_two]`, `nth_rw 1 [mul_comm (a * a) a]`, `nth_rw 2 [mul_comm (a * a) a]` 외 3 |

### pow.c3 도전: 지수를 두 배로 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ a ^ (2 * n) = a ^ n * a ^ n` | `rw [mul_comm]` | 8 | 3 | 5 | `rw [two_eq_succ_one]`, `induction a`, `induction n` |
| 1 | `⊢ a ^ (n * 2) = a ^ n * a ^ n` | `rw [mul_two]` | 9 | 4 | 4 | `rw [two_eq_succ_one]`, `rw [mul_comm]`, `rw [← mul_pow]`, `induction a` 외 1 |
| 2 | `⊢ a ^ (n + n) = a ^ n * a ^ n` | `rw [pow_add]` | 7 | 1 | 2 | `rw [← mul_two]`, `rw [← pow_two]`, `rw [← mul_pow]`, `induction a` 외 1 |
| 3 | `⊢ a ^ n * a ^ n = a ^ n * a ^ n` | `rfl` | 12 | 0 | 1 | `rw [← pow_two]`, `rw [← pow_add]`, `rw [← mul_pow]`, `nth_rw 1 [← pow_two (a ^ n)]` 외 7 |

### pow.c4 도전: 세 수의 곱을 쌓은 탑 (challenge, 기준 4수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ ((a * b * c) ^ m) ^ n = a ^ (m * n) * b ^ (m * n) * c ^ (m * n)` | `rw [← pow_mul]` | 20 | 4 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [pow_mul]`, `rw [mul_pow]` 외 14 |
| 1 | `⊢ (a * b * c) ^ (m * n) = a ^ (m * n) * b ^ (m * n) * c ^ (m * n)` | `rw [mul_pow]` | 21 | 4 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [pow_mul]`, `rw [mul_comm a b]` 외 15 |
| 2 | `⊢ (a * b) ^ (m * n) * c ^ (m * n) = a ^ (m * n) * b ^ (m * n) * c ^ (m * n)` | `rw [mul_pow]` | 23 | 4 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [pow_mul]`, `rw [← mul_pow]` 외 17 |
| 3 | `⊢ a ^ (m * n) * b ^ (m * n) * c ^ (m * n) = a ^ (m * n) * b ^ (m * n) * c ^ (m * n)` | `rfl` | 30 | 3 | 1 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [pow_mul]`, `rw [← mul_pow]` 외 25 |

### pow.c1 도전: 완전제곱 (challenge, 기준 13수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ (a + b) ^ 2 = a ^ 2 + 2 * a * b + b ^ 2` | `rw [pow_two]` | 18 | 7 | ? |  |
| 1 | `⊢ (a + b) * (a + b) = a ^ 2 + 2 * a * b + b ^ 2` | `rw [mul_add]` | 21 | 8 | ? |  |
| 2 | `⊢ (a + b) * a + (a + b) * b = a ^ 2 + 2 * a * b + b ^ 2` | `rw [add_mul]` | 23 | 8 | ? |  |
| 3 | `⊢ a * a + b * a + (a + b) * b = a ^ 2 + 2 * a * b + b ^ 2` | `rw [add_mul]` | 25 | 7 | ? |  |
| 4 | `⊢ a * a + b * a + (a * b + b * b) = a ^ 2 + 2 * a * b + b ^ 2` | `rw [pow_two]` | 28 | 7 | ? |  |
| 5 | `⊢ a * a + b * a + (a * b + b * b) = a * a + 2 * a * b + b ^ 2` | `rw [pow_two]` | 28 | 7 | ? |  |
| 6 | `⊢ a * a + b * a + (a * b + b * b) = a * a + 2 * a * b + b * b` | `rw [← add_assoc]` | 26 | 6 | 4 | `rw [two_eq_succ_one]`, `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]` 외 18 |
| 7 | `⊢ a * a + b * a + a * b + b * b = a * a + 2 * a * b + b * b` | `rw [mul_comm b a]` | 25 | 5 | 4 | `rw [two_eq_succ_one]`, `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]` 외 17 |
| 8 | `⊢ a * a + a * b + a * b + b * b = a * a + 2 * a * b + b * b` | `rw [mul_assoc]` | 24 | 5 | 3 | `rw [two_eq_succ_one]`, `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]` 외 17 |
| 9 | `⊢ a * a + a * b + a * b + b * b = a * a + 2 * (a * b) + b * b` | `rw [mul_comm 2 (a * b)]` | 25 | 5 | 2 | `rw [two_eq_succ_one]`, `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]` 외 19 |
| 10 | `⊢ a * a + a * b + a * b + b * b = a * a + a * b * 2 + b * b` | `rw [mul_two]` | 25 | 6 | 2 | `rw [two_eq_succ_one]`, `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]` 외 19 |
| 11 | `⊢ a * a + a * b + a * b + b * b = a * a + (a * b + a * b) + b * b` | `rw [add_assoc (a * a) (a * b) (a * b)]` | 27 | 4 | 2 | `rw [add_comm]`, `rw [add_assoc]`, `rw [add_right_comm]`, `rw [add_left_comm]` 외 21 |
| 12 | `⊢ a * a + (a * b + a * b) + b * b = a * a + (a * b + a * b) + b * b` | `rfl` | 38 | 4 | 1 | `rw [add_comm]`, `rw [add_assoc]`, `rw [← add_assoc]`, `rw [add_right_comm]` 외 33 |

「정돈」: 한 수 장착 0가지, 가장 짧게는 `simp only [add_assoc, mul_two, mul_comm]` 로 10수.

### pow.c5 도전: 세 층 탑 뒤집기 (challenge, 기준 7수)

| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |
| ---: | --- | --- | ---: | ---: | --- | --- |
| 0 | `⊢ ((a ^ m) ^ n) ^ p = ((a ^ p) ^ n) ^ m` | `rw [← pow_mul]` | 8 | 0 | 4 | `induction a`, `induction m`, `induction n`, `induction p` |
| 1 | `⊢ (a ^ m) ^ (n * p) = ((a ^ p) ^ n) ^ m` | `rw [mul_comm]` | 9 | 2 | 3 | `rw [pow_mul]`, `rw [← pow_mul (a ^ p) n m]`, `induction a`, `induction m` 외 2 |
| 2 | `⊢ (a ^ m) ^ (p * n) = ((a ^ p) ^ n) ^ m` | `rw [← pow_mul]` | 9 | 2 | 2 | `rw [mul_comm]`, `rw [pow_mul]`, `rw [← pow_mul (a ^ p) n m]`, `induction a` 외 3 |
| 3 | `⊢ a ^ (m * (p * n)) = ((a ^ p) ^ n) ^ m` | `rw [mul_comm]` | 11 | 3 | 2 | `rw [← mul_assoc]`, `rw [mul_left_comm]`, `rw [pow_mul]`, `rw [← pow_mul]` 외 5 |
| 4 | `⊢ a ^ (p * n * m) = ((a ^ p) ^ n) ^ m` | `rw [pow_mul]` | 10 | 3 | 2 | `rw [mul_comm]`, `rw [mul_assoc]`, `rw [← pow_mul]`, `rw [mul_comm p n]` 외 4 |
| 5 | `⊢ (a ^ (p * n)) ^ m = ((a ^ p) ^ n) ^ m` | `rw [pow_mul]` | 9 | 2 | 2 | `rw [mul_comm]`, `rw [← pow_mul]`, `rw [← pow_mul (a ^ p) n m]`, `induction a` 외 3 |
| 6 | `⊢ ((a ^ p) ^ n) ^ m = ((a ^ p) ^ n) ^ m` | `rfl` | 10 | 0 | 1 | `rw [← pow_mul]`, `nth_rw 1 [← pow_mul (a ^ p) n m]`, `nth_rw 1 [← pow_mul a p n]`, `nth_rw 2 [← pow_mul (a ^ p) n m]` 외 5 |
