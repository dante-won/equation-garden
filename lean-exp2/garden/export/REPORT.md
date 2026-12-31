# export-content report

contentVersion `f02529dbacf78c94`, Lean 4.33.0

| stage | name | par | moves in the model proof | cards the proof uses |
| --- | --- | --- | --- | --- |
| intro.1 | 같은 것은 같다 | 1 | 1 |  |
| intro.2 | 가정으로 바꿔 쓰기 | 2 | 2 |  |
| intro.3 | 두 번 바꿔 쓰기 | 3 | 3 |  |
| intro.4 | 거꾸로 바꿔 쓰기 | 3 | 3 |  |
| intro.5 | 보스: 세 갈래 길 | 4 | 4 |  |
| seed.1 | 숫자 펼치기 | 3 | 3 | two_eq_succ_one, one_eq_succ_zero |
| seed.2 | 0을 더하면 | 3 | 3 | add_zero |
| seed.3 | 다음 수를 더하면 | 3 | 3 | add_succ, add_zero |
| seed.4 | 1을 더하면 | 4 | 4 | one_eq_succ_zero, add_succ, add_zero |
| seed.5 | 보스: 1 + 1 = 2 | 3 | 3 | add_one, two_eq_succ_one |
| add.1 | 0이 앞에 와도 | 6 | 6 | add_zero, add_succ |
| add.2 | 앞에 있는 다음 수 | 8 | 8 | add_zero, add_succ |
| add.3 | 연습: 1이 앞에 와도 | 4 | 4 | one_eq_succ_zero, succ_add, zero_add |
| add.4 | 자리 골라 바꾸기 | 6 | 6 | two_eq_succ_one, add_succ, add_one, four_eq_succ_three, three_eq_succ_two |
| add.three_add_one | 연습: 3 + 1 = 2 + 2 | 5 | 5 | three_eq_succ_two, two_eq_succ_one, add_succ, succ_add |
| add.5 | 순서 바꾸기 | 8 | 8 | add_zero, zero_add, add_succ, succ_add |
| add.6 | 괄호 옮기기 | 9 | 9 | add_zero, add_succ |
| add.7 | 연습: 뒤의 둘 바꾸기 | 4 | 4 | add_assoc, add_comm |
| add.8 | 연습: 앞의 둘 바꾸기 | 4 | 4 | add_assoc, add_comm |
| add.9 | 보스: 뒤엉킨 덩굴 | 6 | 6 | add_right_comm, add_left_comm, add_comm |
| add.tidy | 연습: 덩굴을 한 번에 | 6 | 6 | add_right_comm, add_left_comm, add_comm |
| add.c1 | 도전: 2 + 3 = 5 | 6 | 6 | two_eq_succ_one, succ_add, one_add, four_eq_succ_three, five_eq_succ_four |
| add.c2 | 도전: 2를 더하면 | 4 | 4 | two_eq_succ_one, add_succ, add_one |
| add.c3 | 도전: 거꾸로 세우기 | 4 | 4 | add_comm, add_assoc |
| add.c4 | 도전: 가운데 둘 바꾸기 | 4 | 4 | add_assoc, add_left_comm |
| add.c5 | 도전: 넷을 거꾸로 | 6 | 6 | add_comm, add_assoc |
| sub.1 | 하나 빼기 | 3 | 3 | three_eq_succ_two, succ_sub_one |
| sub.2 | 둘 빼기 | 7 | 7 | two_eq_succ_one, sub_succ, three_eq_succ_two, succ_sub_one |
| sub.3 | 바닥 | 7 | 7 | sub_zero, sub_succ, zero_sub_one |
| sub.4 | 양쪽의 다음 수 벗기기 | 10 | 10 | sub_succ, sub_zero, succ_sub_one |
| sub.5 | 자기 자신을 빼면 | 6 | 6 | sub_zero, succ_sub_succ |
| sub.6 | 더한 것을 빼면 돌아온다 | 8 | 8 | add_zero, sub_zero, add_succ, succ_sub_succ |
| sub.7 | 연습: 앞의 것을 빼도 | 3 | 3 | add_comm, add_sub_cancel |
| sub.8 | 연습: 뺐다가 더하면 | 6 | 6 | three_eq_succ_two, sub_succ, sub_self, zero_sub_one, zero_add |
| sub.9 | 두 번 빼기는 합을 빼기 | 9 | 9 | sub_zero, add_zero, sub_succ, add_succ |
| sub.10 | 연습: 빼는 순서 바꾸기 | 4 | 4 | sub_sub, add_comm |
| sub.11 | 양쪽에 같은 것을 더해도 | 9 | 9 | add_zero, add_succ, succ_sub_succ |
| sub.12 | 보스: 남는 것이 없다 | 6 | 6 | add_comm, add_sub_add_right, sub_right_comm, sub_self, zero_sub |
| sub.c1 | 도전: 5 - 2 = 3 | 8 | 8 | five_eq_succ_four, four_eq_succ_three, two_eq_succ_one, one_eq_succ_zero, succ_sub_succ, sub_zero |
| sub.c2 | 도전: 더 큰 것을 빼면 | 4 | 4 | sub_sub, sub_self, zero_sub |
| sub.c3 | 도전: 다음 수에서 자기를 빼면 | 3 | 3 | add_one, add_sub_cancel_left |
| mul.1 | 1을 곱하면 | 5 | 5 | one_eq_succ_zero, mul_succ, mul_zero, zero_add |
| mul.2 | 0이 앞에 와도 | 7 | 7 | mul_zero, mul_succ, add_zero |
| mul.3 | 앞에 있는 다음 수 | 12 | 12 | mul_zero, add_zero, mul_succ, add_succ, add_right_comm |
| mul.4 | 연습: 두 배 | 4 | 4 | two_eq_succ_one, mul_succ, mul_one |
| mul.5 | 순서 바꾸기 | 8 | 8 | mul_zero, zero_mul, mul_succ, succ_mul |
| mul.6 | 연습: 1이 앞에 와도 | 3 | 3 | mul_comm, mul_one |
| mul.7 | 펼치기 | 11 | 11 | add_zero, mul_zero, add_succ, mul_succ, add_assoc |
| mul.8 | 연습: 반대쪽 펼치기 | 5 | 5 | mul_comm, mul_add |
| mul.9 | 괄호 옮기기 | 10 | 10 | mul_zero, mul_succ, mul_add |
| pow.10 | 연습: 곱셈에서도 앞의 둘 바꾸기 | 4 | 4 | mul_assoc, mul_comm |
| pow.11 | 연습: 가운데 둘 바꾸기 | 4 | 4 | mul_assoc, mul_left_comm |
| mul.vine | 연습: 곱셈에도 덩굴이 | 6 | 6 | mul_comm, mul_assoc, mul_left_comm |
| mul.10 | 보스: 네 조각 밭 | 5 | 5 | add_mul, mul_add, add_assoc |
| mul.c1 | 도전: 세 배 | 4 | 4 | three_eq_succ_two, mul_succ, mul_two |
| mul.c2 | 도전: 2 × 2 = 4 | 7 | 7 | mul_two, two_eq_succ_one, add_succ, add_one, four_eq_succ_three, three_eq_succ_two |
| mul.c3 | 도전: 같은 것 둘 | 4 | 4 | mul_two, mul_comm, mul_assoc |
| mul.c4 | 도전: 한 줄씩 넓힌 밭 | 6 | 6 | add_mul, mul_add, mul_one, one_mul, add_assoc |
| mul.c5 | 도전: 한 칸 큰 정사각형 | 8 | 8 | mul_add, mul_one, add_mul, two_eq_succ_one, succ_mul, add_assoc |
| pow.1 | 아무것도 안 곱하면 | 2 | 2 | pow_zero |
| pow.2 | 한 번 곱하면 | 5 | 5 | one_eq_succ_zero, pow_succ, pow_zero, one_mul |
| pow.3 | 연습: 제곱 | 4 | 4 | two_eq_succ_one, pow_succ, pow_one |
| pow.4 | 1은 아무리 곱해도 | 7 | 7 | pow_zero, pow_succ, mul_one |
| pow.5 | 연습: 0을 한 번이라도 곱하면 | 3 | 3 | pow_succ, mul_zero |
| pow.two_pow_succ | 연습: 두 배씩 자란다 | 4 | 4 | add_one, pow_succ, mul_two |
| pow.6 | 지수 더하기 | 11 | 11 | add_zero, pow_zero, mul_one, add_succ, pow_succ, mul_assoc |
| pow.7 | 연습: 세 갈래 | 3 | 3 | pow_add |
| pow.sq_tower | 연습: 제곱의 탑 | 3 | 3 | pow_two, pow_add |
| pow.8 | 지수 곱하기 | 10 | 10 | mul_zero, pow_zero, mul_succ, pow_add, pow_succ |
| pow.9 | 연습: 탑 뒤집기 | 4 | 4 | pow_mul, mul_comm |
| pow.two_roads | 연습: 두 길 | 3 | 3 | pow_mul, pow_add |
| pow.12 | 곱의 거듭제곱 | 14 | 14 | pow_zero, mul_one, pow_succ, mul_assoc, mul_left_comm |
| pow.13 | 연습: 모았다가 펼치기 | 5 | 5 | mul_pow, pow_add |
| pow.14 | 보스: 탑 속의 곱 | 6 | 6 | mul_pow, pow_mul, mul_comm |
| pow.c2 | 도전: 세제곱 | 4 | 4 | three_eq_succ_two, pow_succ, pow_two |
| pow.c3 | 도전: 지수를 두 배로 | 4 | 4 | mul_comm, mul_two, pow_add |
| pow.c4 | 도전: 세 수의 곱을 쌓은 탑 | 4 | 4 | pow_mul, mul_pow |
| pow.c1 | 도전: 완전제곱 | 13 | 13 | pow_two, mul_add, add_mul, add_assoc, mul_comm, mul_assoc, mul_two |
| pow.c5 | 도전: 세 층 탑 뒤집기 | 7 | 7 | pow_mul, mul_comm |
| implication.1 | 이미 가진 것 | 1 | 1 |  |
| implication.2 | 가정을 다듬기 | 2 | 2 | add_zero |
| implication.chain | 연습: 가정끼리 잇기 | 2 | 2 |  |
| implication.3 | 화살표 받기 | 3 | 3 | add_zero |
| implication.take_polish | 연습: 받아서 다듬기 | 3 | 3 | add_one |
| implication.4 | 다음 수 벗기기 | 2 | 2 | succ_inj |
| implication.sub_one | 연습: 양쪽에서 1 덜기 | 4 | 4 | succ_inj, add_one |
| implication.5 | 방정식 풀기 | 4 | 4 | succ_inj, add_one, two_eq_succ_one |
| implication.6 | 숲길 | 3 | 3 |  |
| implication.7 | 막다른 길 | 3 | 3 |  |
| implication.join | 연습: 길 잇기 | 4 | 4 |  |
| implication.8 | 0은 1이 아니다 | 4 | 4 | zero_ne_succ, one_eq_succ_zero |
| implication.9 | 보스: 자기 다음 수와는 다르다 | 6 | 6 | zero_ne_succ, succ_inj |
| implication.c1 | 도전: 다음 수도 같다 | 3 | 3 |  |
| implication.c2 | 도전: 1은 2가 아니다 | 2 | 2 | two_eq_succ_one, ne_succ_self |
| implication.c3 | 도전: 화살표 뒤집기 | 4 | 4 |  |
| implication.c4 | 도전: 두 겹 방정식 | 8 | 8 | succ_inj, add_one, two_eq_succ_one, three_eq_succ_two, add_succ |
| implication.c5 | 도전: 연립방정식 | 8 | 8 | succ_inj, one_eq_succ_zero, add_one, two_eq_succ_one |
| cancel.1 | 말이 안 되는 가정 | 2 | 2 | succ_ne_zero |
| cancel.add_one | 연습: a + 1 = 0이라면 | 3 | 3 | succ_ne_zero, add_one |
| cancel.2 | 합이 0이면 | 6 | 6 | add_zero, succ_ne_zero, add_succ |
| cancel.same_sum | 연습: 합이 0이면 둘은 같다 | 6 | 6 | add_zero, succ_ne_zero, add_succ |
| cancel.3 | 양쪽에서 같은 것 지우기 | 9 | 9 | add_zero, succ_inj, add_succ |
| cancel.4 | 연습: 방정식에서 지우기 | 3 | 3 | add_right_cancel, add_comm |
| cancel.set | 연습: 긴 식을 한 글자로 | 5 | 5 | add_right_cancel, add_comm |
| cancel.5 | 연습: 앞에서도 지우기 | 4 | 4 | add_right_cancel, add_comm |
| cancel.peel_cancel | 연습: 벗기고 지우기 | 4 | 4 | add_right_cancel, succ_inj, succ_add |
| cancel.6 | 더해도 그대로라면 | 3 | 3 | add_left_cancel, add_zero |
| cancel.no_growth | 연습: 더했는데 그대로일 수는 없다 | 3 | 3 | succ_ne_zero, add_right_eq_self |
| cancel.7 | 보스: 숨은 0 찾기 | 5 | 5 | add_right_eq_self, add_comm, add_left_cancel |
| cancel.c2 | 도전: 셋의 합이 0이면 | 3 | 3 | eq_zero_of_add_eq_zero |
| cancel.c1 | 도전: 2 + 2 ≠ 5 | 6 | 6 | ne_succ_self, three_eq_succ_two, add_left_cancel |
| cancel.c3 | 도전: 두 번 지우기 | 6 | 6 | add_right_cancel, add_comm, add_left_cancel, add_assoc |
| cancel.c4 | 도전: 같은 수 둘로는 1을 못 만든다 | 9 | 9 | add_zero, succ_ne_zero, succ_add, succ_inj, one_eq_succ_zero, add_succ |
| inequality.1 | 얼마를 더하면 | 2 | 2 |  |
| inequality.2 | 연습: 제자리 | 3 | 3 | add_zero |
| inequality.3 | 연습: 0에서 출발 | 3 | 3 | zero_add |
| inequality.shape | 연습: 모양이 다른 증인 | 3 | 3 | add_right_comm |
| inequality.4 | 갈림길: 어느 쪽이 참일까 | 2 | 2 | le_add_right |
| inequality.left | 연습: 이번에는 왼쪽 | 4 | 4 | add_one |
| inequality.5 | 꺼내 쓰기 | 5 | 5 | add_succ |
| inequality.step_down | 연습: 한 칸 아래에서 출발해도 | 5 | 5 | add_succ, succ_add |
| inequality.6 | 이어 붙이기 | 6 | 6 | add_assoc |
| inequality.add_right | 연습: 양쪽에 같은 것을 더해도 | 5 | 5 | add_right_comm |
| inequality.both_down | 연습: 양쪽에서 한 칸씩 내리기 | 5 | 5 | succ_inj, succ_add |
| inequality.7 | 0이거나 1 이상이거나 | 7 | 7 | one_add |
| inequality.8 | 연습: 0 아래는 없다 | 3 | 3 | eq_zero_of_add_eq_zero |
| inequality.9 | 보스: 갔다가 돌아오면 | 9 | 9 | add_zero, eq_zero_of_add_eq_zero, add_right_eq_self, add_assoc |
| inequality.c1 | 도전: 앞에 더해도 | 2 | 2 | add_comm, le_add_right |
| inequality.c2 | 도전: 앞에 같은 것을 더해도 | 4 | 4 | add_comm, add_le_add_right |
| inequality.c3 | 도전: 다음 수가 더 작을 수는 없다 | 6 | 6 | succ_ne_zero, add_right_eq_self, add_succ, succ_add |
| inequality.c4 | 도전: 부등식끼리 더하기 | 9 | 9 | add_assoc, add_left_comm |
| inequality.c5 | 도전: 1 이하의 수는 둘뿐 | 12 | 12 | eq_zero_of_add_eq_zero, succ_inj, one_eq_succ_zero, succ_add |
| integer.1 | 나누어떨어진다는 것 | 2 | 2 |  |
| integer.2 | 연습: 0은 누구의 배수일까 | 3 | 3 | mul_zero |
| integer.self | 연습: 자기 자신 | 3 | 3 | mul_one |
| integer.3 | 연습: 두 배는 짝수 | 4 | 4 | mul_comm, mul_two |
| integer.4 | 약수의 약수 | 6 | 6 | mul_assoc |
| integer.5 | 짝수에 무엇을 곱해도 | 5 | 5 | mul_assoc |
| integer.6 | 연습: 반대쪽에 있어도 | 3 | 3 | mul_comm, dvd_mul_of_dvd_left |
| integer.7 | 짝수 더하기 짝수 | 7 | 7 | mul_add |
| integer.8 | 연습: 쪼개서 보기 | 4 | 4 | dvd_add, dvd_mul_right, dvd_mul_of_dvd_left |
| integer.split_even | 연습: 짝수로 쪼개기 | 4 | 4 | dvd_add, dvd_mul_of_dvd_left, even_add_self |
| integer.textbook | 연습: 교재의 그 문제 | 7 | 7 | dvd_add, dvd_mul_of_dvd_right, dvd_mul_right, dvd_mul_of_dvd_left |
| integer.9 | 보스: 이웃한 두 수의 곱 | 9 | 9 | zero_mul, dvd_zero, mul_succ, succ_mul, add_assoc, dvd_add, even_add_self |
| integer.c3 | 도전: 자기 자신을 더해도 | 5 | 5 | dvd_add, mul_one |
| integer.c1 | 도전: 곱이 0이면 | 8 | 8 | eq_zero_of_add_eq_zero, add_comm, mul_succ |
| integer.c4 | 도전: 양쪽에 같은 것을 곱해도 | 7 | 7 | mul_assoc, mul_comm |
| integer.c5 | 도전: 홀수 더하기 홀수 | 9 | 9 | mul_succ, mul_add, succ_add, add_succ, two_eq_succ_one, add_one |
| integer.c2 | 도전: 약수는 더 크지 않다 | 9 | 9 | zero_ne_succ, mul_zero, add_comm, mul_succ |
| canopy.1 | 거듭제곱은 밑의 배수 | 3 | 3 | pow_succ, mul_comm, dvd_mul_right |
| canopy.2 | 약수의 거듭제곱 | 5 | 5 | mul_pow |
| canopy.3 | 연습: 짝수의 거듭제곱 | 3 | 3 | pow_succ, dvd_mul_of_dvd_right |
| canopy.4 | 양쪽에 곱해도 순서가 남는다 | 5 | 5 | add_mul |
| canopy.5 | 연습: 앞에 곱해도 | 4 | 4 | mul_comm, mul_le_mul_right |
| canopy.6 | 1 이상을 곱하면 줄지 않는다 | 6 | 6 | mul_one, mul_add |
| canopy.7 | 연습: 제곱하면 줄지 않는다 | 7 | 7 | zero_le, pow_two, le_mul_of_one_le, one_add |
| canopy.8 | 2의 거듭제곱은 1 이상 | 10 | 10 | pow_zero, le_refl, pow_succ, mul_two, add_left_comm |
| canopy.9 | 보스: 곱셈에서 지우기 | 12 | 12 | add_zero, add_left_cancel, mul_add, zero_ne_succ, add_succ, mul_succ |
| canopy.c1 | 도전: 거듭제곱은 줄지 않는다 | 3 | 3 | pow_succ, le_mul_of_one_le |
| canopy.c2 | 도전: 짝수의 제곱은 4의 배수 | 7 | 7 | mul_assoc, mul_left_comm |
| canopy.c3 | 도전: 2의 거듭제곱은 0이 아니다 | 10 | 10 | pow_zero, one_eq_succ_zero, succ_ne_zero, eq_zero_of_add_eq_zero, mul_two, pow_succ |
| order.1 | 바로 다음 수 | 2 | 2 | le_succ_of_le, le_refl |
| order.2 | 연습: 한 칸씩 올려도 | 5 | 5 | succ_add |
| order.3 | 다음 수가 더 작을 수는 없다 | 6 | 6 | succ_ne_zero, add_right_eq_self, add_succ, succ_add |
| order.4 | 카드에 가정 넣기 | 3 | 3 | le_trans |
| order.5 | 연습: 카드에 수 넣기 | 3 | 3 | le_trans, le_add_right |
| order.6 | 가정이 갈림길일 때 | 5 | 5 | zero_le, le_refl |
| order.7 | 한 칸 아래이거나 딱 맞거나 | 10 | 10 | add_zero, succ_inj, add_succ |
| order.8 | 같거나, 한 칸 위부터이거나 | 10 | 10 | add_zero, succ_add, add_succ |
| order.9 | 어느 둘이든 견줄 수 있다 | 14 | 14 | zero_le, le_succ_of_le, eq_or_succ_le, le_succ_self |
| order.10 | 작거나 같거나, 아니면 크거나 | 11 | 11 | le_total, eq_or_succ_le, le_refl |
| order.11 | 부등식끼리 더하기 | 9 | 9 | add_assoc, add_left_comm |
| order.12 | 연습: 0 다음부터는 1 이상 | 3 | 3 | one_add |
| order.13 | 보스: 거듭제곱은 앞질러 간다 | 12 | 12 | pow_zero, one_eq_succ_zero, le_refl, pow_succ, mul_two, add_one, add_le_add_both, le_trans, one_le_succ |
| order.c1 | 도전: 작으면서 클 수는 없다 | 3 | 3 | not_succ_le, le_trans |
| order.c2 | 도전: 이웃한 두 수 사이에는 아무것도 없다 | 8 | 8 | eq_or_succ_le, le_antisymm |
| order.c3 | 도전: 베르누이 부등식 | 18 | 18 | zero_mul, add_zero, pow_zero, le_refl, pow_succ, mul_add, mul_one, succ_mul, add_assoc, add_le_add_both, le_add_right, add_mul, one_mul |
| parity.1 | 뒤집어도 같은 말 | 2 | 2 |  |
| parity.2 | 연습: 뒤집어서 넣기 | 3 | 3 | add_right_eq_self, eq_symm |
| parity.3 | 몫이 더 클 때 | 6 | 6 | add_left_cancel, mul_add |
| parity.4 | 몫이 더 작을 때 | 9 | 9 | eq_zero_of_add_eq_zero, add_comm, add_right_eq_self, eq_symm, add_assoc, mul_add |
| parity.5 | 나누어떨어짐에서 지우기 | 10 | 10 | le_total, dvd_cancel_ge, dvd_cancel_le, dvd_zero |
| parity.6 | 연습: 이웃한 두 수의 공약수 | 3 | 3 | dvd_cancel, add_one |
| parity.7 | 1은 짝수가 아니다 | 13 | 13 | zero_ne_one, mul_zero, succ_ne_zero, add_succ, succ_inj, one_eq_succ_zero, two_eq_succ_one, mul_succ |
| parity.8 | 짝수이거나, 다음 수가 짝수이거나 | 15 | 15 | dvd_zero, mul_succ, two_eq_succ_one, add_succ, add_one |
| parity.9 | 연습: 짝수이면서 홀수일 수는 없다 | 3 | 3 | not_even_one, dvd_one_of_dvd_succ |
| parity.10 | 세 칸 떨어진 수와의 곱 | 13 | 13 | even_or_succ_even, dvd_mul_of_dvd_left, dvd_mul_of_dvd_right, three_eq_succ_two, add_succ, succ_add, dvd_add, mul_one |
| parity.11 | 제곱이 짝수면 | 4 | 4 | dvd_cancel, mul_succ, even_mul_succ |
| parity.12 | 보스: 짝수인 제곱수는 네 배수 | 8 | 8 | even_of_even_sq, mul_assoc, mul_left_comm, dvd_mul_of_dvd_right, dvd_mul_right |
| parity.c1 | 도전: 제곱이 홀수면 | 6 | 6 | even_or_succ_even, not_even_and_odd, dvd_mul_of_dvd_left |
| parity.c2 | 도전: 홀수의 제곱은 홀수 | 10 | 10 | dvd_cancel, even_add_self, add_comm, succ_add, add_assoc, add_succ, mul_succ, succ_mul, dvd_mul_of_dvd_left |
| suborder.1 | 넉넉하면 돌아온다 | 5 | 5 | add_sub_cancel_left, add_comm |
| suborder.2 | 모자라면 0 | 6 | 6 | sub_sub, sub_self, zero_sub |
| suborder.3 | 연습: 뺀 것을 다시 빼면 | 5 | 5 | add_sub_cancel_left, add_sub_cancel |
| suborder.4 | 연습: 괄호를 옮기려면 | 7 | 7 | add_sub_cancel_left, add_assoc, add_right_comm, add_sub_cancel |
| suborder.5 | 하나 빼도 넘지 않는다 | 5 | 5 | zero_sub_one, le_refl, succ_sub_one, le_succ_self |
| suborder.6 | 빼면 커지지 않는다 | 7 | 7 | sub_zero, le_refl, sub_succ, le_trans, sub_one_le |
| suborder.7 | 뺐다가 더하면 모자라지는 않는다 | 9 | 9 | le_total, sub_eq_zero_of_le, zero_add, sub_add_cancel, le_refl |
| suborder.8 | 차가 0이면 | 4 | 4 | zero_add, le_sub_add |
| suborder.9 | 연습: 양쪽 차가 모두 0이면 | 4 | 4 | le_antisymm, le_of_sub_eq_zero |
| suborder.10 | 보스: 뺐다가 더하면 큰 쪽 | 14 | 14 | le_total, sub_eq_zero_of_le, sub_add_cancel, zero_add |
| suborder.c1 | 도전: 세 번 빼면 한 번 뺀 것 | 3 | 3 | sub_sub_self, sub_le |
| suborder.c2 | 도전: 같은 것을 빼도 순서는 그대로 | 13 | 13 | le_total, sub_eq_zero_of_le, zero_le, add_sub_cancel_left, add_assoc, le_add_right |
| np.dvd_mul_left | 뒤에 곱해져 있어도 약수 | 2 | 2 | mul_comm, dvd_mul_right |
| np.mul_le_mul_add | 곱하는 수가 크면 곱도 크다 | 2 | 2 | mul_le_mul_left, le_add_right |
| np.even_sq_add_three | 묶으면 아는 짝수 | 2 | 2 | mul_add, even_mul_add_three |
| np.even_or_add_one | 이웃한 둘 가운데 하나는 짝수 | 2 | 2 | add_one, even_or_succ_even |
| np.two_dvd_two_pow | 2의 거듭제곱은 짝수 | 2 | 2 | add_one, dvd_pow_succ |
| np.even_add_three_mul | 순서를 바꾸면 아는 짝수 | 2 | 2 | mul_comm, even_mul_add_three |
| np.even_sq_add | 제곱에 저를 더하면 짝수 | 3 | 3 | pow_two, mul_succ, even_mul_succ |
| np.dvd_pow_of_dvd | 약수는 거듭제곱의 약수 | 3 | 3 | dvd_trans, dvd_pow_succ |
| np.even_of_even_pow_two | 제곱이 짝수면 저도 짝수 | 3 | 3 | even_of_even_sq, pow_two |
| np.two_mul | 두 배는 두 번 더하기 | 3 | 3 | mul_comm, mul_two |
| np.le_two_mul | 두 배는 줄지 않는다 | 3 | 3 | mul_comm, mul_two, le_add_right |
| np.dvd_add_mul | 배수에 배수를 더하면 | 3 | 3 | dvd_add, dvd_mul_right |
| np.add_left_eq_self | 더해도 그대로면 앞이 0 | 3 | 3 | add_right_eq_self, add_comm |
| np.mul_eq_of_le_le | 서로 작거나 같으면 곱도 같다 | 3 | 3 | le_antisymm |
| np.sub_le_of_le | 빼면 더 작다 | 3 | 3 | le_trans, sub_le |
| np.dvd_sq_of_dvd | 약수는 제곱의 약수 | 3 | 3 | pow_two, dvd_mul_of_dvd_left |
| np.even_mul_three | 이웃한 두 수가 곱해져 있으면 | 3 | 3 | add_one, dvd_mul_of_dvd_left, even_mul_succ |
| np.dvd_mul_of_dvd_dvd | 약수의 약수는 곱의 약수 | 3 | 3 | dvd_mul_of_dvd_left, dvd_trans |
| np.add_le_add_self | 두 번 더해도 순서는 그대로 | 3 | 3 | add_le_add_both |
| np.dvd_mul_mul | 가운데 낀 약수 | 3 | 3 | dvd_mul_of_dvd_left, mul_comm, dvd_mul_right |
| np.sq_dvd_cube | 제곱은 세제곱의 약수 | 3 | 3 | three_eq_succ_two, pow_succ, dvd_mul_right |
| np.add_sub_sub | 더했다 빼고, 또 빼면 | 3 | 3 | add_sub_cancel, sub_self |
| np.succ_succ_sub | 다음다음 수끼리 빼기 | 3 | 3 | succ_sub_succ |
| np.pow_mul_two | 지수의 두 배 | 3 | 3 | mul_two, pow_add |
| np.le_succ_succ | 두 칸 위까지 | 3 | 3 | le_succ_of_le |
| np.le_of_le_zero | 0 이하면 무엇보다도 작다 | 3 | 3 | le_zero, zero_le |
| np.mul_eq_of_add_eq | 앞을 지우고 곱하기 | 3 | 3 | add_left_cancel |
| np.two_pow_le_succ | 2의 거듭제곱 한 칸 위 | 3 | 3 | pow_succ, mul_two, le_add_right |
| np.pow_dvd_pow_add | 뒤쪽 지수만큼의 거듭제곱 | 3 | 3 | pow_add, mul_comm, dvd_mul_right |
| np.mul_mul_two | 곱의 두 배 | 3 | 3 | mul_two, mul_comm |
| np.two_sq | 2의 제곱 | 3 | 3 | pow_two, mul_two |
| np.succ_le_add_one | 한 칸씩 올려도, 더하기로 적혀 있어도 | 3 | 3 | add_one, succ_le_succ |
| np.le_mul_self | 제곱은 줄지 않는다 | 4 | 4 | zero_le, le_mul_of_one_le, one_le_succ |
| np.sub_le_add | 빼면 작고 더하면 크다 | 4 | 4 | le_trans, sub_le, le_add_right |
| np.sub_sub_self_zero | 빼고 또 빼면 | 4 | 4 | sub_right_comm, sub_self, zero_sub |
| np.mul_eq_zero_of_le_zero | 0 이하면 곱도 0 | 4 | 4 | le_zero, zero_mul |
| np.sub_add_of_le | 모자라게 빼면 남는 것이 없다 | 4 | 4 | sub_eq_zero_of_le, zero_add |
| np.even_cube_of_even_sq | 제곱이 짝수면 세제곱도 | 4 | 4 | three_eq_succ_two, pow_succ, dvd_mul_of_dvd_left |
| np.add_add_self | 세 번 더하면 세 배 | 4 | 4 | three_eq_succ_two, mul_succ, mul_two |
| np.succ_mul_two | 다음 수의 두 배 | 4 | 4 | mul_two, succ_add, add_succ |
| np.mul_eq_zero_of_add | 합이 0이면 곱도 0 | 4 | 4 | eq_zero_of_add_eq_zero, zero_mul |
| np.add_mul_two | 합의 두 배 | 4 | 4 | add_mul, mul_two |
| np.three_le_five | 3은 5보다 작다 | 4 | 4 | five_eq_succ_four, four_eq_succ_three, le_succ_of_le, le_succ_self |
| np.even_mul_of_or | 하나가 짝수면 곱도 짝수 | 5 | 5 | dvd_mul_of_dvd_left, dvd_mul_of_dvd_right |
| np.even_add_two | 짝수에 2를 더해도 짝수 | 5 | 5 | dvd_add, mul_one |
| np.anything_of_even_odd | 짝수이면서 홀수이면 | 2 | 2 | not_even_and_odd |
| np.one_le_two_pow_mul | 2의 거듭제곱끼리 곱해도 1 이상 | 2 | 2 | pow_add, one_le_two_pow |
| np.sub_sub_le | 두 번 빼도 원래보다 작다 | 2 | 2 | sub_sub, sub_le |
| np.sub_add_le_sub | 더 많이 빼면 더 작다 | 2 | 2 | sub_sub, sub_le |
| np.even_or_add_succ | 합이거나 그다음 수가 짝수 | 2 | 2 | add_succ, even_or_succ_even |
| np.one_le_mul | 1 이상끼리 곱하면 1 이상 | 3 | 3 | le_trans, le_mul_of_one_le |
| np.not_lt_of_le | 크면서 작을 수는 없다 | 3 | 3 | not_succ_le, le_trans |
| np.pow_add_self | 지수를 두 번 더하면 제곱 | 3 | 3 | mul_two, pow_mul |
| np.add_sub_of_le | 빼고 다시 더하면, 앞에서 | 3 | 3 | add_comm, sub_add_cancel |
| np.dvd_cancel_right | 합과 뒤쪽의 약수이면 앞쪽도 | 3 | 3 | dvd_cancel, add_comm |
| np.eq_of_le_cycle | 돌아오는 부등식 | 3 | 3 | le_antisymm, le_trans |
| np.even_mul_of_even_sq | 제곱이 짝수면 곱도 짝수 | 3 | 3 | dvd_mul_of_dvd_left, even_of_even_sq |
| np.le_sq_of_one_le | 1 이상이면 제곱이 더 크다 | 3 | 3 | pow_two, le_mul_of_one_le |
| np.dvd_mul_add_self | 묶으면 배수 | 3 | 3 | mul_succ, dvd_mul_of_dvd_left |
| np.dvd_of_mul_dvd | 곱이 약수면 앞의 수도 약수 | 3 | 3 | dvd_trans, dvd_mul_right |
| np.not_even_add_one | 짝수에 1을 더한 수는 짝수가 아니다 | 3 | 3 | not_even_and_odd, add_one |
| np.le_of_le_sub_add | 뺐다 더한 것 이하면 | 3 | 3 | sub_add_cancel |
| np.le_sub_add_of_le | 뺐다 더하면 큰 쪽 | 3 | 3 | sub_add_cancel |
| np.pow_dvd_pow_mul | 거듭제곱의 약수, 더 곱해도 | 3 | 3 | dvd_mul_of_dvd_left, pow_dvd_pow |
| np.ne_of_succ_le | 한 칸 위보다 작으면 같을 수 없다 | 3 | 3 | not_succ_le |
| np.anything_of_le_lt | 작으면서 클 때 | 3 | 3 | not_succ_le, le_trans |
| np.eq_zero_of_mul_two | 두 배가 0이면 0 | 3 | 3 | eq_zero_of_add_eq_zero, mul_two |
| np.dvd_mul_of_dvd_add | 합에서 지우고 곱으로 넓히기 | 3 | 3 | dvd_mul_of_dvd_left, dvd_cancel |
| np.eq_of_le_of_sub_eq_zero | 크거나 같은데 빼면 0 | 3 | 3 | le_antisymm, le_of_sub_eq_zero |
| np.sq_dvd_sq | 약수의 제곱은 제곱의 약수 | 4 | 4 | pow_two, pow_dvd_pow |
| np.succ_le_succ_add | 다음 수끼리, 더 얹어도 | 4 | 4 | le_trans, succ_le_succ, le_add_right |
| np.one_le_two_pow_add | 2의 거듭제곱에 얹어도 1 이상 | 4 | 4 | le_trans, one_le_two_pow, le_add_right |
| np.add_sub_add_left | 앞에 같은 수를 더한 뺄셈 | 4 | 4 | add_comm, add_sub_add_right |
| np.mul_le_mul_add_right | 곱이 크고, 더 얹어도 | 4 | 4 | le_trans, mul_le_mul_right, le_add_right |
| np.dvd_of_mul_dvd_right | 곱이 약수면 뒤의 수도 약수 | 4 | 4 | dvd_trans, dvd_mul_right, mul_comm |
| np.le_add_of_le_le | 이어 가고, 더 얹어도 | 4 | 4 | le_trans, le_add_right |
| np.le_of_add_le_left | 앞에 더한 것을 떼어도 | 4 | 4 | le_trans, le_add_right, add_comm |
| np.even_succ_add | 짝수에 홀수를 더하면 홀수 | 4 | 4 | add_succ, dvd_add |
| np.even_sq_add_two_mul | 짝수 둘의 합 | 4 | 4 | dvd_add, mul_succ, even_mul_succ, dvd_mul_right |
| np.one_le_sq | 1 이상이면 제곱도 1 이상 | 4 | 4 | pow_two, le_trans, le_mul_of_one_le |
| np.add_le_add_swap | 엇갈린 합 | 4 | 4 | add_comm, add_le_add_both |
| np.add_le_add_right_add | 같이 더하고, 더 얹어도 | 4 | 4 | le_trans, add_le_add_right, le_add_right |
| np.succ_mul_succ_ne_zero | 다음 수끼리의 곱은 0이 아니다 | 4 | 4 | succ_ne_zero, add_succ, mul_succ |
| np.le_add_of_sub_eq_zero | 빼서 0이면 작고, 더 얹어도 | 4 | 4 | le_trans, le_of_sub_eq_zero, le_add_right |
| np.pow_dvd_of_le | 지수가 작으면 약수 | 5 | 5 | pow_add |
| np.two_pow_le_two_pow | 지수가 크면 2의 거듭제곱도 크다 | 5 | 5 | pow_add, le_mul_of_one_le, one_le_two_pow |
| np.even_add_of_odd_odd | 홀수 둘을 더하면 짝수 | 5 | 5 | add_succ, succ_add, dvd_add |
| np.mul_dvd_mul_left | 앞에 같은 수를 곱해도 약수 | 5 | 5 | mul_assoc |
| np.dvd_sq_add_self | 약수는 제곱 더하기 저의 약수 | 5 | 5 | dvd_add, pow_two, dvd_mul_of_dvd_left |
| np.even_two_products | 이웃한 수의 곱 둘 | 5 | 5 | add_one, dvd_add, even_mul_succ |
| np.two_mul_le_add | 두 배는 큰 수 둘의 합 이하 | 5 | 5 | mul_comm, mul_two, add_le_add_both |
| np.le_two_mul_of_le | 큰 수의 두 배보다 작다 | 5 | 5 | mul_comm, mul_two, le_trans, le_add_right |
| np.le_of_add_le_add | 부등식에서 같은 수 지우기 | 5 | 5 | add_right_cancel, add_right_comm |
| np.succ_le_two_mul | 두 배는 하나 더한 것보다 크다 | 6 | 6 | mul_comm, mul_two, add_one, add_le_add_both, le_refl |
| np.mul_self_eq_zero | 제곱이 0이면 0 | 6 | 6 | succ_ne_zero, add_succ, mul_succ |
| np.zero_pow_or | 0의 거듭제곱 | 6 | 6 | zero_pow_succ |
| np.le_mul_or | 곱하면 줄지 않거나, 곱한 수가 0 | 6 | 6 | le_mul_of_one_le, one_le_succ |
| np.one_le_pow | 1 이상이면 거듭제곱도 | 7 | 7 | pow_zero, le_refl, pow_succ, le_trans, le_mul_of_one_le |
| np.dvd_pow_or | 거듭제곱의 약수이거나 지수가 0 | 7 | 7 | pow_succ, dvd_mul_of_dvd_right |
| np.even_succ_succ | 짝수의 다음다음 수 | 8 | 8 | mul_succ, two_eq_succ_one, add_succ, add_one |
| np.le_two_pow | 2의 거듭제곱은 지수보다 크다 | 8 | 8 | zero_le, pow_succ, mul_two, add_one, add_le_add_both, one_le_two_pow |
| np.mul_dvd_mul | 약수끼리 곱하기 | 9 | 9 | mul_assoc, mul_left_comm |
| np.sq_dvd_mul | 공통 약수의 제곱은 곱의 약수 | 10 | 10 | pow_two, mul_assoc, mul_left_comm |
| np.dvd_of_dvd_one | 1의 약수는 모든 수의 약수 | 3 | 3 | one_mul, dvd_mul_of_dvd_left |
| np.mul_self_le | 작은 수의 제곱이 작다 | 4 | 4 | le_trans, mul_le_mul_right, mul_le_mul_left |
| np.dvd_one_of_dvd_succ_self | 다음 수까지 나누는 수 | 4 | 4 | dvd_one_of_dvd_succ, mul_one, dvd_mul_right |
| np.dvd_of_dvd_succ_dvd | 이웃한 두 수의 약수는 모든 수의 약수 | 4 | 4 | one_mul, dvd_mul_of_dvd_left, dvd_one_of_dvd_succ |
| np.add_le_of_le_sub | 뺀 것 이하면 더해도 이하 | 4 | 4 | sub_add_cancel, add_le_add_right |
| np.mul_le_mul_both | 부등식끼리 곱하기 | 4 | 4 | le_trans, mul_le_mul_right, mul_le_mul_left |
| np.odd_not_even | 짝수에 1을 더하면 짝수가 아니다 | 5 | 5 | not_even_one, dvd_cancel, dvd_mul_right, add_comm |
| np.le_sub_of_add_le | 더해서 이하면 뺀 것 이하 | 5 | 5 | add_right_comm, add_sub_cancel, le_add_right |
| np.odd_mul_odd | 홀수끼리의 곱은 짝수가 아니다 | 5 | 5 | not_even_and_odd, dvd_cancel, succ_mul, dvd_mul_of_dvd_left |
| np.le_or_succ_le | 반대로도 되거나, 한 칸 위부터이거나 | 7 | 7 | eq_or_succ_le, le_refl |
| np.le_one_or_two_le | 1 이하이거나 2 이상 | 7 | 7 | le_or_lt, two_eq_succ_one |
| np.sub_eq_zero_or | 어느 한쪽 뺄셈은 0 | 8 | 8 | le_total, sub_eq_zero_of_le |
| np.sq_add_le_sq_add | 제곱에 저를 더한 것끼리 | 8 | 8 | pow_two, add_le_add_both, le_trans, mul_le_mul_right, mul_le_mul_left |
| np.mul_le_total | 곱해도 견줄 수 있다 | 8 | 8 | le_total, mul_le_mul_right |
| np.even_mul_or | 이웃한 둘 가운데 하나를 곱하면 짝수 | 8 | 8 | even_or_succ_even, dvd_mul_of_dvd_left |
| np.one_le_or_mul_zero | 1 이상이거나 곱이 0 | 8 | 8 | eq_zero_or_one_le, zero_mul |
| np.even_or_of_even_add | 합이 짝수일 때 | 8 | 8 | even_or_succ_even, dvd_cancel, add_comm |
| np.sq_add_sq_le | 제곱의 합은 합의 제곱 이하 | 10 | 10 | pow_two, mul_add, add_mul, add_le_add_both, le_add_right, add_comm |
| np.sq_add_eq_sq_add_sq | 새내기의 꿈 | 14 | 14 | mul_comm, eq_zero_of_add_eq_zero, add_right_eq_self, add_comm, add_assoc, add_left_cancel, add_mul, mul_add, pow_two |
| np.sub_le_of_le_add | 합 이하면 뺀 것은 나머지 이하 | 9 | 9 | add_sub_cancel_left, add_left_cancel, add_assoc |
| np.two_mul_le_sq | 곱의 두 배는 합의 제곱 이하 | 9 | 9 | pow_two, mul_add, add_mul, add_le_add_both, mul_comm, add_comm, le_add_right |
| np.even_or_of_even_mul | 곱이 짝수면 하나는 짝수 | 9 | 9 | even_or_succ_even, dvd_cancel, succ_mul, dvd_mul_of_dvd_left |
| np.pow_le_pow_left | 밑이 크면 거듭제곱도 크다 | 10 | 10 | pow_zero, le_refl, pow_succ, le_trans, mul_le_mul_right, mul_le_mul_left |
| np.sub_add_sub_cancel | 징검다리 뺄셈 | 10 | 10 | add_sub_cancel_left, add_assoc, add_comm |
| np.le_of_mul_le_mul | 곱셈에서 부등식 지우기 | 12 | 12 | le_or_lt, succ_mul, le_trans, mul_le_mul_right, succ_ne_zero, succ_add, add_right_eq_self, add_assoc |
| np.sub_le_sub_left | 더 많이 빼면 더 적게 남는다 | 14 | 14 | le_total, sub_eq_zero_of_le, zero_le, add_sub_cancel_left, add_assoc, add_comm, le_add_right |
| np.rearrangement | 재배열 부등식 | 14 | 14 | mul_add, add_mul, add_assoc, add_left_comm |
| np.le_of_sq_le_sq | 제곱이 작으면 저도 작다 | 17 | 17 | le_or_lt, mul_succ, succ_mul, le_trans, mul_le_mul_left, mul_le_mul_right, succ_ne_zero, add_succ, succ_add, add_right_eq_self, add_assoc |
| np.two_mul_le_sq_add_sq | 산술·기하 평균 부등식 | 29 | 29 | le_total, mul_comm, mul_two, add_mul, mul_add, add_assoc, add_left_comm, add_right_comm |
| np.sqrt_two | √2는 무리수 | 89 | 89 | le_zero, even_of_even_sq, dvd_mul_right, le_or_lt, add_zero, eq_zero_of_add_eq_zero, mul_two, mul_comm, add_right_eq_self, eq_symm, mul_add, mul_left_comm, mul_assoc, mul_zero, succ_ne_zero, two_eq_succ_one, add_assoc, mul_succ, le_trans |
| group.1 | 곱했다가 되돌리기 | 4 | 4 | mul_assoc, mul_inv, mul_one |
| group.2 | 앞에서 되돌리기 | 4 | 4 | mul_assoc, inv_mul, one_mul |
| group.3 | 앞에서 지우기 | 5 | 5 | inv_mul_cancel_left |
| group.4 | 뒤에서 지우기 | 5 | 5 | mul_inv_cancel_right |
| group.5 | 1은 하나뿐 | 3 | 3 | mul_left_cancel, mul_one |
| group.6 | 역원은 하나뿐 | 4 | 4 | mul_left_cancel, mul_inv |
| group.7 | 역원의 역원 | 3 | 3 | inv_unique, inv_mul |
| group.8 | 1의 역원 | 3 | 3 | inv_unique, one_mul |
| group.9 | 양말과 신발 | 7 | 7 | inv_unique, mul_assoc, mul_inv, one_mul |
| group.10 | 한쪽이면 반대쪽도 | 4 | 4 | inv_unique, inv_mul |
| group.11 | 역원이 같으면 같다 | 4 | 4 | inv_inv |
| group.12 | 방정식 풀기 | 5 | 5 | mul_assoc, mul_inv, one_mul |
| group.13 | 연습: 켤레의 곱 | 6 | 6 | mul_assoc, inv_mul_cancel_left |
| group.14 | 연습: 바꿔도 되는 둘의 제곱 | 6 | 6 | mul_assoc |
| group.15 | 보스: 모두가 제 역원이면 | 11 | 11 | inv_unique, mul_inv_rev |
| group.c1 | 도전: 제곱이 갈리면 | 8 | 8 | mul_right_cancel, mul_assoc, mul_left_cancel |
| group.c2 | 도전: 켤레가 1이면 | 4 | 4 | one_unique, mul_right_cancel, mul_inv |
| hom.1 | 곱을 곱으로 | 3 | 3 | map_mul |
| hom.2 | 제곱해도 그대로면 | 2 | 2 | one_unique |
| hom.3 | 1은 1로 | 4 | 4 | eq_one_of_mul_self, map_mul, one_mul |
| hom.4 | 역원은 역원으로 | 5 | 5 | inv_unique, map_mul, mul_inv, map_one |
| hom.5 | 연습: 켤레의 닮은 꼴 | 4 | 4 | map_mul, map_inv |
| hom.6 | 1로 가는 둘의 곱 | 5 | 5 | map_mul, one_mul |
| hom.7 | 1로 가는 수의 역원 | 4 | 4 | map_inv, inv_one |
| hom.8 | 1로 가는 수의 켤레 | 8 | 8 | map_mul, mul_one, mul_inv, map_one |
| hom.9 | 연습: 1로 가는 수를 곱해도 | 4 | 4 | map_mul, mul_one |
| hom.10 | 같은 곳으로 간 둘 | 5 | 5 | map_mul, map_inv, inv_mul |
| hom.11 | a⁻¹ * b가 1로 가면 | 5 | 5 | inv_inv, inv_unique, map_inv, map_mul |
| hom.12 | 바꿔도 되는 사이는 옮겨도 | 4 | 4 | map_mul |
| hom.13 | 연습: 제자리인 수 | 3 | 3 | map_inv |
| hom.14 | f의 값으로 나오는 수 | 5 | 5 | map_mul |
| hom.15 | 연습: f의 값의 역원 | 4 | 4 | map_inv |
| hom.16 | 보스: 뭉개지 않는 f | 5 | 5 | inv_inv, inv_unique, ker_of_map_eq |
| hom.c1 | 도전: 뭉개지 않으면 | 3 | 3 | map_one |
| hom.c2 | 도전: 두 번 해도 같은 f | 6 | 6 | map_mul, inv_mul, map_one |
| hom.c3 | 도전: 뒤집기가 닮은 꼴이면 | 8 | 8 | inv_inj, mul_inv_rev, map_mul |
| commute.1 | 1은 누구와도 | 3 | 3 | mul_one, one_mul |
| commute.2 | 제 역원과도 | 3 | 3 | mul_inv, inv_mul |
| commute.3 | 양말 먼저 벗어도 | 3 | 3 | mul_inv_rev |
| commute.4 | 역원끼리도 바꾼다 | 4 | 4 | mul_inv_rev |
| commute.5 | 한쪽만 뒤집어도 | 6 | 6 | mul_inv_cancel_right, mul_assoc, inv_mul_cancel_left |
| commute.6 | 곱과도 바꾼다 | 6 | 6 | mul_assoc |
| commute.7 | 켤레가 제자리 | 3 | 3 | mul_inv_cancel_right |
| commute.8 | 제자리면 바꿔도 된다 | 5 | 5 | mul_assoc, inv_mul, mul_one |
| commute.9 | 교환자가 1이면 | 4 | 4 | comm_of_conj_eq, inv_inj, inv_unique |
| commute.10 | 연습: 바꿔도 되면 교환자는 1 | 4 | 4 | mul_inv_cancel_right, mul_inv |
| commute.11 | 켤레의 역원 | 5 | 5 | mul_inv_rev, inv_inv, mul_assoc |
| commute.12 | 연습: 켤레 되돌리기 | 7 | 7 | mul_assoc, inv_mul_cancel_left, inv_mul, mul_one |
| commute.13 | 모두와 바꾸는 수 | 6 | 6 | mul_assoc |
| commute.14 | 보스: 아무렇게나 벗어도 되면 | 7 | 7 | inv_inj, mul_inv_rev, mul_inv_cancel_right, mul_inv |
| commute.c1 | 도전: 건너면 뒤집히는 사이 | 8 | 8 | inv_mul_cancel_left, mul_assoc, inv_mul, mul_one |
| commute.c2 | 도전: 엇갈려 곱해도 같다면 | 6 | 6 | one_unique, one_mul, mul_one |
| plus.1 | 0을 앞에 더해도 | 3 | 3 | add_comm, add_zero |
| plus.2 | 반대수를 앞에 더해도 | 3 | 3 | add_comm, add_neg |
| plus.3 | 더했다가 되돌리기 | 4 | 4 | add_assoc, add_neg, add_zero |
| plus.4 | 앞에서 되돌리기 | 4 | 4 | add_assoc, neg_add, zero_add |
| plus.5 | 앞에서 지우기 | 5 | 5 | neg_add_cancel_left |
| plus.6 | 뒤에서 지우기 | 4 | 4 | add_left_cancel, add_comm |
| plus.7 | 반대수는 하나뿐 | 4 | 4 | add_left_cancel, add_neg |
| plus.8 | 반대수의 반대수 | 3 | 3 | neg_unique, neg_add |
| plus.9 | 0의 반대수 | 3 | 3 | neg_unique, add_zero |
| plus.10 | 반대수가 같으면 같다 | 4 | 4 | neg_neg |
| plus.11 | 합의 반대수 | 8 | 8 | neg_unique, add_comm, add_assoc, add_neg, zero_add |
| plus.12 | 빼기 | 3 | 3 | sub_def, add_neg |
| plus.13 | 뺐다가 더하기 | 5 | 5 | sub_def, add_assoc, neg_add, add_zero |
| plus.14 | 연습: 더했다가 빼기 | 3 | 3 | sub_def, add_neg_cancel_right |
| plus.15 | 빼서 0이면 같다 | 4 | 4 | neg_inj, neg_unique, sub_def |
| plus.16 | 방정식 풀기 | 4 | 4 | add_comm, sub_add_cancel |
| plus.17 | 거꾸로 빼기 | 6 | 6 | sub_def, neg_add_distrib, neg_neg, add_comm |
| plus.18 | 보스: 징검다리 | 6 | 6 | sub_def, add_assoc, neg_add_cancel_left |
| plus.c1 | 도전: 더해도 그대로면 | 3 | 3 | add_right_cancel, zero_add |
| plus.c2 | 도전: 뺀 것을 빼면 | 7 | 7 | sub_def, neg_add_distrib, neg_neg, add_assoc |
| plus.c3 | 도전: 옮겨 적기 | 3 | 3 | sub_add_cancel |
| ring.1 | 두 배 | 3 | 3 | add_mul, one_mul |
| ring.2 | 하나 더 곱하기 | 3 | 3 | mul_add, mul_one |
| ring.3 | 더해도 그대로면 | 3 | 3 | add_left_cancel, add_zero |
| ring.4 | 0을 곱하면 | 4 | 4 | eq_zero_of_add_self, mul_add, add_zero |
| ring.5 | 0에 곱해도 | 4 | 4 | eq_zero_of_add_self, add_mul, add_zero |
| ring.6 | 더해서 0이면 반대수 | 3 | 3 | neg_unique |
| ring.7 | 반대수를 곱하면 | 5 | 5 | eq_neg_of_add_eq_zero, mul_add, add_neg, mul_zero |
| ring.8 | 반대수에 곱하면 | 5 | 5 | eq_neg_of_add_eq_zero, add_mul, add_neg, zero_mul |
| ring.9 | 음수 곱하기 음수 | 4 | 4 | neg_mul, mul_neg, neg_neg |
| ring.10 | 연습: -1을 곱하면 | 3 | 3 | mul_neg, mul_one |
| ring.11 | 연습: -1 곱하기 -1 | 3 | 3 | neg_mul_neg, mul_one |
| ring.12 | 빼기에 나눠 주기 | 5 | 5 | sub_def, mul_add, mul_neg |
| ring.13 | 앞의 빼기에도 | 5 | 5 | sub_def, add_mul, neg_mul |
| ring.14 | 넷으로 펴기 | 4 | 4 | add_mul, mul_add |
| ring.15 | 연습: 하나 큰 수의 제곱 | 5 | 5 | add_mul, mul_add, mul_one, one_mul |
| ring.16 | 제곱이 0인 수 | 8 | 8 | mul_sub, mul_one, add_mul, one_mul, add_zero, add_sub_cancel |
| ring.17 | 보스: 제곱해도 그대로인 환 | 6 | 6 | eq_zero_of_add_self, mul_add, add_mul |
| ring.c1 | 도전: 같은 것을 빼고 곱하면 | 3 | 3 | sub_self, mul_zero |
| ring.c2 | 도전: 그대로인 수의 짝 | 10 | 10 | mul_sub, mul_one, sub_mul, one_mul, sub_self, sub_def, neg_zero, add_zero |
| expand.1 | 앞의 둘을 바꾸기 | 4 | 4 | mul_assoc, mul_comm |
| expand.2 | 연습: 셋을 뒤집기 | 4 | 4 | mul_comm, mul_assoc |
| expand.3 | 곱의 제곱 | 4 | 4 | mul_assoc, mul_left_comm |
| expand.4 | 역수는 하나뿐 | 7 | 7 | mul_one, mul_assoc, mul_comm, one_mul |
| expand.5 | 역수가 있으면 | 7 | 7 | one_mul, mul_comm, mul_assoc, mul_zero |
| expand.6 | 연습: 역수끼리의 곱 | 6 | 6 | mul_assoc, mul_left_comm, mul_one |
| expand.7 | 합과 차의 곱 | 6 | 6 | add_mul, mul_sub, mul_comm, sub_add_sub |
| expand.8 | 연습: 제곱이 같으면 | 4 | 4 | add_mul_sub, sub_self |
| expand.9 | 연습: 1을 뺀 제곱 | 3 | 3 | add_mul_sub, mul_one |
| expand.10 | 같은 것 둘 | 2 | 2 | mul_comm |
| expand.11 | 보스: 완전제곱 | 8 | 8 | add_mul, mul_add, mul_comm, add_assoc |
| expand.c1 | 도전: 바꿔도 되는 닮은 수 | 4 | 4 | mul_mul_self |
| expand.c2 | 도전: 차의 제곱에서 | 7 | 7 | mul_comm, add_mul_sub, sub_def, neg_zero, add_zero |
| field.1 | 0이 아닌 수의 역수 | 4 | 4 | mul_inv, one_mul |
| field.2 | 앞에서 곱해도 1 | 3 | 3 | mul_comm, mul_inv |
| field.3 | 연습: 곱했다가 되돌리기 | 5 | 5 | mul_assoc, inv_mul, one_mul |
| field.4 | 0이 아니면 지울 수 있다 | 9 | 9 | one_mul, inv_mul, mul_assoc |
| field.5 | 0과 1은 다르다 | 5 | 5 | zero_ne_one, zero_mul |
| field.6 | 역수는 0이 아니다 | 3 | 3 | ne_zero_of_mul_eq_one, inv_mul |
| field.7 | 역수의 역수 | 5 | 5 | inv_unique, mul_inv, inv_ne_zero, inv_mul |
| field.8 | 0이 아닌 수를 곱해 0이면 | 3 | 3 | mul_left_cancel, mul_zero |
| field.9 | 하나가 0이면 곱도 0 | 7 | 7 | zero_mul, mul_zero |
| field.10 | 0이거나 아니거나 | 9 | 9 | eq_zero_or_ne, mul_zero, mul_inv, one_mul |
| field.11 | 한쪽을 고른다 | 3 | 3 | eq_zero_of_mul_eq_zero |
| field.12 | 보스: 곱이 0이면 | 7 | 7 | eq_zero_or_ne, eq_zero_of_mul_eq_zero |
| field.c1 | 도전: 0이 아닌 둘의 곱 | 4 | 4 | eq_zero_of_mul_eq_zero |
| field.c2 | 도전: 제곱해도 그대로인 수 | 8 | 8 | eq_zero_or_ne, mul_left_cancel, mul_one |
| field.c3 | 도전: 제곱해서 1인 수 | 13 | 13 | mul_eq_zero, sub_self, mul_one, add_mul_sub, eq_neg_of_add_eq_zero, add_comm, eq_of_sub_eq_zero |
| and.1 | 둘 가운데 왼쪽 | 2 | 2 |  |
| and.2 | 둘 가운데 오른쪽 | 2 | 2 |  |
| and.3 | 둘을 묶기 | 3 | 3 |  |
| and.4 | 순서 바꾸기 | 4 | 4 |  |
| and.5 | 셋 가운데 가운데 | 3 | 3 |  |
| and.6 | 괄호 옮기기 | 7 | 7 |  |
| and.7 | 한쪽만 건너기 | 5 | 5 |  |
| and.8 | 둘을 받는 화살표 | 3 | 3 |  |
| and.9 | 묶어서 받는 화살표 | 4 | 4 |  |
| and.10 | 풀어서 받는 화살표 | 4 | 4 |  |
| and.11 | 연습: 같은 것 둘 | 3 | 3 |  |
| and.12 | 연습: 둘 다 건너기 | 6 | 6 |  |
| and.13 | 그리고 그때만 | 3 | 3 |  |
| and.14 | 거꾸로 가는 화살표 | 3 | 3 |  |
| and.15 | 보스: 순서를 가리지 않는다 | 7 | 7 | and_swap |
| and.c1 | 도전: 셋을 거꾸로 | 7 | 7 |  |
| and.c2 | 도전: 그때만을 뒤집기 | 4 | 4 |  |
| or.1 | 왼쪽을 고른다 | 2 | 2 |  |
| or.2 | 오른쪽을 고른다 | 2 | 2 |  |
| or.3 | 두 갈래 길 | 5 | 5 |  |
| or.4 | 순서 바꾸기 | 5 | 5 |  |
| or.5 | 연습: 같은 것 둘 | 3 | 3 |  |
| or.6 | 둘 다면 하나는 | 3 | 3 |  |
| or.7 | 괄호 옮기기 | 10 | 10 |  |
| or.8 | 한쪽만 건너기 | 6 | 6 |  |
| or.9 | 나눠 주기 | 10 | 10 |  |
| or.10 | 묶기 | 11 | 11 |  |
| or.11 | 또는을 받는 화살표 | 4 | 4 |  |
| or.12 | 화살표 둘로 | 9 | 9 |  |
| or.13 | 보스: 또는을 나눠 주기 | 12 | 12 |  |
| or.c1 | 도전: 거꾸로 묶기 | 11 | 11 |  |
| or.c2 | 도전: 순서를 가리지 않는다 | 7 | 7 | or_swap |
| not.1 | 아니다는 화살표 | 2 | 2 |  |
| not.2 | 말이 안 되면 무엇이든 | 2 | 2 |  |
| not.3 | 아니다 만들기 | 4 | 4 |  |
| not.4 | 아닌 것이 아니다 | 3 | 3 |  |
| not.5 | 세 겹은 한 겹 | 4 | 4 | not_not_in |
| not.6 | 둘 다일 수는 없다 | 4 | 4 |  |
| not.7 | 또는이 아니면 | 4 | 4 |  |
| not.8 | 또는의 아니다 | 9 | 9 |  |
| not.9 | 둘 다 아니면 | 7 | 7 |  |
| not.10 | 갈래 하나 지우기 | 4 | 4 |  |
| not.11 | 아니거나 맞거나 | 5 | 5 |  |
| not.12 | 그리고의 아니다 | 7 | 7 |  |
| not.13 | 보스: 아닐 수는 없다 | 7 | 7 |  |
| not.c1 | 도전: 제 발을 거는 화살표 | 4 | 4 |  |
| not.c2 | 도전: 화살표가 아니면 | 4 | 4 |  |
| set.1 | 둘 다에 있는 원소 | 2 | 2 |  |
| set.2 | 둘 다에 넣기 | 3 | 3 |  |
| set.3 | 어느 한쪽에 | 2 | 2 |  |
| set.4 | 합집합 뒤집기 | 5 | 5 |  |
| set.5 | 밖에 있는 원소 | 2 | 2 |  |
| set.6 | 여집합에 넣기 | 4 | 4 |  |
| set.7 | 부분집합 | 4 | 4 |  |
| set.8 | 부분집합 쓰기 | 2 | 2 |  |
| set.9 | 이어지는 부분집합 | 5 | 5 |  |
| set.10 | 합쳐서 넓히기 | 4 | 4 |  |
| set.11 | 교집합 뒤집기 | 6 | 6 |  |
| set.12 | 같은 집합 | 3 | 3 | subset_antisymm, inter_swap |
| set.13 | 합집합 밖 | 11 | 11 |  |
| set.14 | 둘 다의 밖 | 9 | 9 |  |
| set.15 | 나눠 주기 | 12 | 12 |  |
| set.16 | 보스: 나눠 주는 등식 | 15 | 15 | subset_antisymm, inter_union_sub |
| set.c1 | 도전: 밖과 안을 뒤집기 | 6 | 6 |  |
| set.c2 | 도전: 겹치는 부분이 전부 | 8 | 8 | subset_antisymm, inter_subset_left |
| em.1 | 둘 중 하나 | 6 | 6 | em |
| em.2 | 두 겹 지우기 | 5 | 5 | em |
| em.3 | 거꾸로 증명하기 | 5 | 5 | not_not_out |
| em.4 | 연습: 아니라고 치면 | 5 | 5 | not_not_out |
| em.5 | 대우를 되돌리기 | 7 | 7 | em |
| em.6 | 화살표는 또는 | 7 | 7 | em |
| em.7 | 연습: 아니면 저쪽 | 7 | 7 | em |
| em.8 | 드모르간의 남은 쪽 | 10 | 10 | em |
| em.9 | 화살표가 아니면 | 11 | 11 | not_not_out |
| em.10 | 보스: 드모르간 | 12 | 12 | not_and_split |
| em.c1 | 도전: 돌아오는 화살표 | 7 | 7 | em |
| em.c2 | 도전: 어느 한쪽은 간다 | 9 | 9 | em |
| fn.1 | 같은 것을 넣으면 | 2 | 2 |  |
| fn.2 | 이어서 보내기 | 2 | 2 |  |
| fn.3 | 단사 | 2 | 2 |  |
| fn.inj2 | 연습: 두 겹 벗기기 | 3 | 3 |  |
| fn.4 | 다른 둘은 다른 곳으로 | 4 | 4 |  |
| fn.5 | 단사를 목표에 쓰기 | 4 | 4 |  |
| fn.6 | 되돌리는 함수 | 3 | 3 |  |
| fn.7 | 되돌릴 수 있으면 단사 | 5 | 5 |  |
| fn.8 | f의 값으로 나오는 원소 | 2 | 2 |  |
| fn.use2 | 연습: 이어서 보낸 값 | 3 | 3 |  |
| fn.9 | 전사 | 5 | 5 |  |
| fn.obtain2 | 연습: 두 번 거슬러 오르기 | 7 | 7 |  |
| fn.10 | 오른쪽에서 되돌리면 전사 | 4 | 4 |  |
| fn.11 | 단사와 단사를 이으면 | 6 | 6 |  |
| fn.12 | 전사와 전사를 이으면 | 8 | 8 |  |
| fn.13 | 이은 것이 단사이면 | 6 | 6 |  |
| fn.14 | 이은 것이 전사이면 | 5 | 5 |  |
| fn.15 | 두 번 해도 그대로 | 4 | 4 |  |
| fn.16 | 보스: 짝이 있는 함수 | 13 | 13 |  |
| fn.c1 | 도전: 한쪽 짝이면 양쪽 짝 | 4 | 4 |  |
| fn.c2 | 도전: 두 번 해도 그대로인 전사 | 6 | 6 |  |
| fn.c3 | 도전: 앞이 전사이면 뒤가 단사 | 14 | 14 |  |
| fn.c4 | 도전: 칸토어의 대각선 | 14 | 14 |  |
| prime.1 | 소수라는 것 | 2 | 2 |  |
| prime.2 | 소수의 약수 | 3 | 3 |  |
| prime.3 | 1은 소수가 아니다 | 4 | 4 | not_succ_le, two_eq_succ_one |
| prime.4 | 연습: 0도 소수가 아니다 | 5 | 5 | succ_ne_zero, two_eq_succ_one, le_zero |
| prime.5 | 2는 1이 아니다 | 5 | 5 | succ_ne_zero, succ_inj, one_eq_succ_zero, two_eq_succ_one |
| prime.6 | 0은 0만 나눈다 | 4 | 4 | eq_symm, zero_mul |
| prime.7 | 약수는 더 크지 않다 | 11 | 11 | eq_symm, mul_zero, mul_succ, add_comm, le_add_right |
| prime.8 | 2 이하의 수는 셋뿐 | 17 | 17 | le_succ_split, two_eq_succ_one, one_eq_succ_zero, le_zero |
| prime.9 | 2의 약수 | 13 | 13 | le_of_dvd, le_two, succ_ne_zero, two_eq_succ_one, eq_zero_of_zero_dvd |
| prime.10 | 2는 소수다 | 6 | 6 | le_refl, dvd_two |
| prime.11 | 연습: 소수임을 보이려면 | 3 | 3 |  |
| prime.12 | 1의 약수는 1뿐 | 16 | 16 | le_of_dvd, le_succ_split, one_eq_succ_zero, succ_ne_zero, eq_zero_of_zero_dvd, le_zero |
| prime.13 | 연습: 이웃한 두 수의 공약수는 1 | 3 | 3 | dvd_one, dvd_one_of_dvd_succ |
| prime.14 | 연습: 소수는 이웃한 두 수를 함께 나누지 못한다 | 4 | 4 | not_prime_one, coprime_succ |
| prime.15 | 짝수인 소수는 2뿐 | 6 | 6 | dvd_prime, two_ne_one, eq_symm |
| prime.16 | 연습: 소수가 소수를 나누면 | 6 | 6 | dvd_prime, not_prime_one |
| prime.17 | 보스: 곱은 소수가 아니다 | 19 | 19 | dvd_prime, dvd_mul_right, not_succ_le, two_eq_succ_one, mul_two, mul_le_mul_left, succ_ne_zero, le_zero, eq_zero_of_add_eq_zero, add_right_eq_self, add_assoc |
| prime.c1 | 도전: 서로 나누는 두 수 | 16 | 16 | le_of_dvd, le_antisymm, eq_zero_of_zero_dvd |
| prime.c2 | 도전: 2보다 큰 소수는 홀수 | 8 | 8 | even_or_succ_even, not_succ_le, three_eq_succ_two, even_prime |
| prime.c3 | 도전: 이웃한 소수는 2와 3뿐 | 10 | 10 | even_or_succ_even, even_prime, not_prime_one, succ_inj, two_eq_succ_one |
| prime.c4 | 도전: 3은 소수다 | 32 | 32 | three_eq_succ_two, le_succ_self, le_of_dvd, le_succ_split, le_two, succ_ne_zero, eq_zero_of_zero_dvd, not_even_and_odd, mul_one, dvd_mul_right |
| factor.1 | 계승 | 5 | 5 | one_eq_succ_zero, fact_succ, fact_zero, mul_one |
| factor.2 | 연습: 2의 계승 | 5 | 5 | two_eq_succ_one, fact_succ, fact_one, mul_one |
| factor.3 | 연습: 계승은 그 수의 배수 | 2 | 2 | fact_succ, dvd_mul_right |
| factor.4 | 계승은 1 이상 | 10 | 10 | fact_zero, le_refl, fact_succ, succ_mul, add_comm, add_assoc, le_add_right |
| factor.5 | 연습: 계승은 0이 아니다 | 6 | 6 | succ_ne_zero, one_eq_succ_zero, le_zero, fact_pos |
| factor.6 | 연습: 계승은 그 수 이상 | 6 | 6 | zero_le, fact_succ, le_mul_of_one_le, fact_pos |
| factor.7 | n 이하의 수는 n!을 나눈다 | 23 | 23 | succ_ne_zero, one_eq_succ_zero, le_zero, le_succ_split, fact_succ, dvd_mul_of_dvd_right, dvd_mul_right |
| factor.8 | 연습: 2 이상이면 계승은 짝수 | 4 | 4 | dvd_fact, two_eq_succ_one, one_le_succ |
| factor.zero | 0은 2 이상이 아니다 | 4 | 4 | succ_ne_zero, two_eq_succ_one, le_zero |
| factor.nodiv | 더 작은 약수가 없으면 소수 | 30 | 30 | le_or_lt, le_succ_split, one_eq_succ_zero, not_two_le_zero, eq_zero_of_zero_dvd, le_zero, le_of_dvd, eq_or_succ_le, two_eq_succ_one |
| factor.pc | 소수이거나, 더 작은 약수가 있거나 | 7 | 7 | divisor_or_none, prime_of_no_divisor |
| factor.9 | 연습: 소수가 아니면 | 5 | 5 | prime_or_composite |
| factor.10 | 소수는 스스로가 소인수 | 6 | 6 | mul_one |
| factor.11 | 연습: 짝수의 소인수 | 4 | 4 | prime_two, dvd_mul_right |
| factor.12 | 약수의 소인수는 내 소인수 | 7 | 7 | dvd_trans |
| factor.13 | 보스: 2 이상인 수에는 소인수가 있다 | 28 | 28 | succ_ne_zero, le_zero, le_succ_split, prime_or_composite, prime_factor_self, prime_factor_of_dvd, succ_inj |
| factor.c1 | 도전: 넓힌 문장에서 원래 문장으로 | 3 | 3 | exists_prime_factor_lt, le_refl |
| factor.c2 | 도전: n 이하의 소수는 n! + 1을 나누지 못한다 | 9 | 9 | not_prime_one, coprime_succ, dvd_fact, le_trans, two_eq_succ_one, one_le_succ, two_le_of_prime |
| factor.c3 | 도전: 소수는 끝없이 많다 | 22 | 22 | exists_prime_factor_lt, le_refl, two_eq_succ_one, succ_le_succ, fact_pos, le_or_lt, not_prime_one, coprime_succ, dvd_fact, le_trans, one_le_succ, two_le_of_prime |
| vec.1 | 0을 앞에 더해도 | 3 | 3 | vadd_comm, vadd_zero |
| vec.2 | 연습: 괄호와 순서 | 4 | 4 | vadd_assoc, vadd_comm |
| vec.3 | 자기를 빼면 | 3 | 3 | vsub_def, vadd_neg |
| vec.4 | 두 배 | 3 | 3 | add_smul, one_smul |
| vec.negl | 반대 벡터를 앞에 더해도 | 3 | 3 | vadd_comm, vadd_neg |
| vec.undo | 더했다가 되돌리기 | 4 | 4 | vadd_assoc, vneg_vadd, zero_vadd |
| vec.cancel | 앞에서 지우기 | 5 | 5 | vneg_vadd_cancel_left |
| vec.self | 더해도 그대로면 | 3 | 3 | vadd_left_cancel, vadd_zero |
| vec.5 | 0배는 영벡터 | 4 | 4 | eq_zero_of_vadd_self, add_smul, add_zero |
| vec.6 | 영벡터를 늘여도 | 4 | 4 | eq_zero_of_vadd_self, smul_add, vadd_zero |
| vec.opp | 더해서 영벡터면 반대 벡터 | 3 | 3 | vadd_left_cancel, vadd_neg |
| vec.7 | 반대수를 곱하면 | 5 | 5 | eq_vneg_of_vadd_eq_zero, add_smul, add_neg, zero_smul |
| vec.8 | -1배는 반대 벡터 | 3 | 3 | neg_smul, one_smul |
| vec.9 | 반대 벡터를 늘이면 | 5 | 5 | eq_vneg_of_vadd_eq_zero, smul_add, vadd_neg, smul_zero |
| vec.10 | 연습: 부호 옮기기 | 3 | 3 | smul_neg, neg_smul |
| vec.11 | 늘이는 순서 | 4 | 4 | mul_smul, mul_comm |
| vec.12 | 연습: 곱을 풀어 늘이기 | 3 | 3 | mul_comm, mul_smul |
| vec.13 | 뺀 것을 늘이면 | 5 | 5 | vsub_def, smul_add, smul_neg |
| vec.14 | 뺀 수로 늘이면 | 5 | 5 | sub_def, add_smul, neg_smul, vsub_def |
| vec.same | 빼서 영벡터면 같은 벡터 | 5 | 5 | vadd_left_cancel, vneg_vadd, vadd_comm, vsub_def |
| vec.15 | 차가 0배면 같은 배 | 3 | 3 | eq_of_vsub_eq_zero, sub_smul |
| vec.16 | 연습: 같은 배면 차는 0배 | 4 | 4 | sub_smul, vsub_self |
| vec.17 | 보스: 합의 반대 벡터 | 5 | 5 | neg_one_smul, smul_add |
| vec.c1 | 도전: 두 배가 같으면 | 6 | 6 | smul_sub, two_smul, vsub_self |
| vec.c2 | 도전: 반대의 반대 | 5 | 5 | neg_one_smul, neg_smul, neg_neg, one_smul |
| vec.c3 | 도전: 두 배도 세 배도 영벡터면 | 5 | 5 | one_smul, zero_vadd, add_smul |
| vec.c4 | 도전: 되돌릴 수 있는 배 | 7 | 7 | one_smul, mul_comm, mul_smul, smul_zero |
| linmap.1 | 더한 것을 보내면 | 3 | 3 | f_add |
| linmap.2 | 영벡터는 영벡터로 | 4 | 4 | eq_zero_of_vadd_self, f_add, vadd_zero |
| linmap.3 | 반대 벡터는 반대 벡터로 | 5 | 5 | eq_vneg_of_vadd_eq_zero, f_add, vadd_neg, f_zero |
| linmap.4 | 늘인 것을 보내면 | 4 | 4 | f_add, f_smul |
| linmap.5 | 뺀 것을 보내면 | 5 | 5 | vsub_def, f_add, f_neg |
| linmap.6 | 영벡터로 가는 벡터 | 5 | 5 | f_add, vadd_zero |
| linmap.7 | 연습: 늘여도 영벡터로 | 4 | 4 | f_smul, smul_zero |
| linmap.8 | 같은 곳으로 가는 둘의 차 | 4 | 4 | f_sub, vsub_self |
| linmap.9 | 연습: 차가 영벡터로 가면 | 3 | 3 | eq_of_vsub_eq_zero, f_sub |
| linmap.10 | 영벡터로 가는 것이 영벡터뿐이면 | 4 | 4 | eq_of_vsub_eq_zero, f_sub_eq_zero |
| linmap.11 | 연습: 거꾸로 | 3 | 3 | f_zero |
| linmap.12 | 둘째 사상 g | 4 | 4 | eq_zero_of_vadd_self, g_add, vadd_zero |
| linmap.13 | 이어 보내기 | 3 | 3 | f_add, g_add |
| linmap.14 | 연습: 이어 보내도 영벡터로 | 3 | 3 | g_zero |
| linmap.15 | 늘어나기만 하는 벡터 | 5 | 5 | f_add, smul_add |
| linmap.16 | 연습: 두 번 보내면 | 5 | 5 | f_smul, mul_smul |
| linmap.17 | 늘어나는 배가 둘이면 | 5 | 5 | sub_smul, vsub_self |
| linmap.18 | 두 번 해도 같은 사상 | 4 | 4 | f_sub, vsub_self |
| linmap.19 | 보스: 두 번 하면 사라지는 사상 | 8 | 8 | f_add, vadd_zero, vsub_def, vadd_assoc, vadd_neg |
| linmap.c1 | 도전: 두 번 하면 제자리 | 4 | 4 | f_add, vadd_comm |
| linmap.c2 | 도전: 바꿔도 되는 두 사상 | 4 | 4 | g_smul |
| linmap.c3 | 도전: 되돌리는 사상이 있으면 | 5 | 5 |  |
| linmap.c4 | 도전: 배가 다르면 함께 늘어나는 벡터는 영벡터뿐 | 9 | 9 | one_smul, mul_smul, sub_smul, vsub_self, smul_zero |
| event.1 | 반드시 일어나는 사건과 겹치면 | 3 | 3 | inter_comm, inter_univ |
| event.2 | 연습: 일어날 수 없는 사건과 합치면 | 3 | 3 | union_comm, union_empty |
| event.3 | 사건을 둘로 쪼개기 | 4 | 4 | inter_union, union_compl, inter_univ |
| event.4 | 자기 자신과 겹치면 | 4 | 4 | union_empty, inter_compl, split |
| event.5 | 일어날 수 없는 사건과 겹치면 | 4 | 4 | inter_compl, inter_assoc, inter_self |
| event.6 | 반드시 일어나는 사건의 반대 | 3 | 3 | inter_compl, univ_inter |
| event.7 | 나머지는 겹치지 않는다 | 6 | 6 | inter_comm, inter_assoc, inter_compl, inter_empty |
| event.8 | 두 조각은 겹치지 않는다 | 8 | 8 | inter_comm, inter_assoc, inter_compl, inter_empty |
| event.9 | 자기 자신과 합치면 | 7 | 7 | inter_univ, union_compl, union_empty, inter_compl, union_distrib |
| event.10 | 반드시 일어나는 사건과 합치면 | 4 | 4 | union_compl, union_assoc, union_self |
| event.11 | 합친 사건을 쪼개기 | 4 | 4 | union_distrib, union_compl, inter_univ |
| event.12 | 뒤에서 나눠 주기 | 5 | 5 | inter_comm, inter_union |
| event.13 | 보스: 여사건은 하나뿐 | 10 | 10 | inter_univ, union_compl, inter_union, inter_comm, inter_compl, union_inter, univ_inter |
| event.c1 | 도전: 아닌 것의 아닌 것 | 7 | 7 | compl_unique, inter_comm, inter_compl, union_comm, union_compl |
| event.c2 | 도전: 삼키기 | 6 | 6 | inter_univ, inter_union, union_comm, union_univ |
| event.c3 | 도전: 드모르간의 법칙 | 24 | 24 | compl_unique, inter_union, inter_assoc, inter_compl, inter_empty, union_empty, inter_comm, union_comm, union_distrib, union_assoc, union_compl, union_univ, inter_univ |
| chance.1 | 겹치지 않는 두 사건 | 3 | 3 | add_comm, P_add |
| chance.2 | 연습: 세 사건 | 5 | 5 | P_add |
| chance.3 | 일어나거나 일어나지 않거나 | 6 | 6 | P_univ, union_compl, P_add, inter_compl |
| chance.4 | 여사건의 확률 | 4 | 4 | P_compl_add, add_comm, add_sub_cancel |
| chance.5 | 연습: 반드시 일어나는 사건의 반대 | 4 | 4 | P_compl, sub_self |
| chance.6 | 일어날 수 없는 사건 | 6 | 6 | add_left_cancel, add_zero, compl_univ, P_univ, P_compl_add |
| chance.7 | 0을 빼면 | 4 | 4 | sub_def, neg_zero, add_zero |
| chance.8 | 사건을 둘로 쪼개기 | 5 | 5 | split, P_add, split_disj |
| chance.9 | 연습: A이고 B가 아닐 확률 | 5 | 5 | P_split, add_comm, add_sub_cancel |
| chance.10 | 연습: 겹치지 않으면 | 5 | 5 | P_inter_compl, P_empty, sub_zero |
| chance.11 | 합친 사건을 쪼개기 | 4 | 4 | union_rest, P_add, rest_disj |
| chance.12 | 연습: 더할 것이 없으면 | 5 | 5 | P_union_rest, P_empty, add_zero |
| chance.13 | 아닌 것의 아닌 것 | 7 | 7 | P_compl, sub_def, neg_sub, add_comm, sub_add_cancel |
| chance.14 | 보스: 합친 것과 겹친 것 | 7 | 7 | P_union_rest, P_split, inter_comm, add_assoc, add_comm |
| chance.c1 | 도전: 빼기로 적은 꼴 | 3 | 3 | P_union_add_inter, add_sub_cancel |
| chance.c2 | 도전: 겹친 것이 A 전체이면 | 5 | 5 | add_right_cancel, add_comm, P_union_add_inter |
| chance.c3 | 도전: 세 조각 | 6 | 6 | P_union_rest, P_split, add_comm, add_assoc |
| chance.c4 | 도전: 둘 다 반드시 일어나면 | 6 | 6 | add_left_cancel, P_union_add_inter |
| cond.1 | 조건이 붙은 확률 | 3 | 3 | mul_rule, inter_comm |
| cond.2 | 조건이 없는 것과 같은 조건 | 5 | 5 | inter_univ, mul_one, P_univ, mul_rule |
| cond.3 | 연습: 자기 자신이 조건이면 | 3 | 3 | mul_rule, inter_self |
| cond.4 | 조건을 뒤집기 | 4 | 4 | mul_rule, inter_comm |
| cond.5 | 연습: 함께 일어날 수 없으면 | 4 | 4 | mul_rule, P_empty |
| cond.6 | 경우를 나눠 더하기 | 4 | 4 | mul_rule, P_split |
| cond.7 | 연습: 세 사건을 차례로 | 3 | 3 | mul_rule |
| cond.8 | 베이즈 정리의 온전한 꼴 | 3 | 3 | P_total, bayes |
| cond.9 | 서로 상관없는 사건 | 2 | 2 | mul_rule |
| cond.10 | 독립은 서로의 일 | 3 | 3 | inter_comm, mul_comm |
| cond.11 | 연습: 겹치지 않는데 독립이면 | 4 | 4 | P_empty |
| cond.12 | 독립이면 여사건과도 독립 | 6 | 6 | P_inter_compl, P_compl, mul_sub, mul_one |
| cond.13 | 연습: 반드시 일어나는 사건 | 4 | 4 | inter_univ, P_univ, mul_one |
| cond.14 | 보스: 둘 다 일어나지 않는 것 | 7 | 7 | inter_comm, mul_comm, indep_compl |
| cond.c1 | 도전: 조건이 붙어도 확률이다 | 6 | 6 | mul_rule, inter_comm, P_split |
| cond.c2 | 도전: 자기 자신과 독립인 사건 | 6 | 6 | mul_sub, mul_one, inter_self, sub_self |
| cond.c3 | 도전: 어느 쪽이든 같은 확률이면 | 8 | 8 | P_total, mul_add, P_compl_add, mul_one |
| expect.1 | 더한 것의 기댓값 | 3 | 3 | E_add |
| expect.2 | 0의 기댓값 | 4 | 4 | eq_zero_of_add_self, E_add, add_zero |
| expect.3 | 부호를 바꾼 것의 기댓값 | 5 | 5 | eq_neg_of_add_eq_zero, E_add, add_neg, E_zero |
| expect.4 | 뺀 것의 기댓값 | 5 | 5 | sub_def, E_add, E_neg |
| expect.5 | 연습: 1을 뺀 것 | 3 | 3 | E_sub, E_one |
| expect.6 | 기댓값의 기댓값 | 5 | 5 | mul_one, E_E_mul, E_one |
| expect.7 | 연습: 평균을 뺀 것 | 4 | 4 | E_sub, E_E, sub_self |
| expect.8 | 정해진 수를 곱하면 | 3 | 3 | E_E_mul |
| expect.9 | 연습: 뒤에 곱해진 기댓값 | 4 | 4 | mul_comm, E_E_mul |
| expect.10 | 분산 | 5 | 5 | var_def, E_E_mul, sub_self |
| expect.11 | 분산을 보는 다른 눈 | 5 | 5 | var_def, sub_mul, E_sub, E_E_mul |
| expect.12 | 공분산 | 3 | 3 | cov_def, var_def |
| expect.13 | 연습: 순서를 바꿔도 | 5 | 5 | cov_def, mul_comm |
| expect.14 | 연습: 독립이면 | 4 | 4 | cov_def, sub_self |
| expect.15 | 연습: 상수와의 공분산 | 5 | 5 | cov_def, E_mul_E, E_E, sub_self |
| expect.16 | 보스: 평균에서 벗어난 것끼리 | 11 | 11 | mul_sub, E_sub, E_mul_E, E_center, zero_mul, sub_zero, sub_mul, E_E_mul, cov_def |
| expect.c1 | 도전: 분산의 뜻 | 3 | 3 | cov_self, cov_center |
| expect.c2 | 도전: 평균이 0이면 | 5 | 5 | var_def, mul_zero, sub_zero |
| expect.c3 | 도전: 0 아니면 1인 확률변수 | 5 | 5 | var_def, mul_sub, mul_one |
| expect.c4 | 도전: 상수배의 분산 | 12 | 12 | var_def, mul_mul_self, mul_assoc, E_E_mul, mul_sub |
| less.1 | 작다 | 3 | 3 | lt_trans |
| less.2 | 서로 작을 수는 없다 | 3 | 3 | lt_irrefl, lt_trans |
| less.3 | 작으면 다르다 | 4 | 4 | lt_irrefl |
| less.4 | 작거나 같다 | 3 | 3 | le_def |
| less.5 | 연습: 같아도 된다 | 3 | 3 | le_def |
| less.6 | 작거나 같다와 작다를 잇기 | 6 | 6 | le_def, lt_trans |
| less.7 | 연습: 순서를 바꿔 잇기 | 6 | 6 | le_def, lt_trans |
| less.8 | 작거나 같다를 잇기 | 7 | 7 | le_def, le_of_lt, lt_of_le_of_lt |
| less.9 | 셋 중 하나 | 11 | 11 | lt_trichotomy, le_of_lt, le_refl |
| less.10 | 양쪽에서 작거나 같으면 | 6 | 6 | le_def, lt_irrefl, lt_of_lt_of_le |
| less.11 | 양변에 더하기 | 4 | 4 | add_comm, add_lt_add_right |
| less.12 | 부등식끼리 더하기 | 4 | 4 | lt_trans, add_lt_add_right, add_lt_add_left |
| less.13 | 음수의 반대수는 양수 | 4 | 4 | zero_add, add_neg, add_lt_add_right |
| less.14 | 연습: 양수의 반대수는 음수 | 4 | 4 | add_neg, zero_add, add_lt_add_right |
| less.15 | 차가 양수 | 4 | 4 | sub_def, add_neg, add_lt_add_right |
| less.16 | 연습: 차가 양수이면 | 4 | 4 | sub_add_cancel, zero_add, add_lt_add_right |
| less.17 | 반대수를 붙이면 뒤집힌다 | 9 | 9 | zero_add, add_neg, add_assoc, add_comm, add_lt_add_right |
| less.18 | 작거나 같다의 양변에 더하기 | 7 | 7 | le_def, le_of_lt, add_lt_add_right, le_refl |
| less.19 | 보스: 작거나 같다끼리 더하기 | 6 | 6 | le_trans, add_le_add_right, add_comm |
| less.c1 | 도전: 작거나 같으면 클 수 없다 | 3 | 3 | lt_irrefl, lt_of_le_of_lt |
| less.c2 | 도전: 다르면 작거나 크다 | 9 | 9 | lt_trichotomy |
| less.c3 | 도전: 두 배끼리 견주기 | 10 | 10 | lt_trichotomy, lt_irrefl, lt_asymm, add_lt_add |
| posit.1 | 양수끼리 곱하면 | 3 | 3 | mul_pos |
| posit.2 | 양수를 곱해도 그대로 | 5 | 5 | lt_of_sub_pos, mul_sub, mul_pos, sub_pos |
| posit.3 | 연습: 뒤에 곱하기 | 5 | 5 | mul_comm, mul_lt_mul_left |
| posit.4 | 0은 1보다 작다 | 11 | 11 | lt_trichotomy, zero_ne_one, mul_one, neg_mul_neg, mul_pos, neg_pos_of_neg |
| posit.5 | 연습: 2는 양수 | 4 | 4 | add_zero, add_lt_add, zero_lt_one |
| posit.6 | 연습: 1을 더하면 커진다 | 4 | 4 | add_zero, add_lt_add_left, zero_lt_one |
| posit.7 | 음수를 곱하면 뒤집힌다 | 8 | 8 | neg_neg, neg_lt_neg, neg_mul, mul_lt_mul_left, neg_pos_of_neg |
| posit.8 | 제곱은 음수가 아니다 | 14 | 14 | lt_trichotomy, le_of_lt, neg_mul_neg, mul_pos, neg_pos_of_neg, mul_zero, le_refl |
| posit.9 | 0 이상인 수를 곱하기 | 14 | 14 | le_def, le_of_lt, mul_lt_mul_left, le_refl, zero_mul |
| posit.10 | 연습: 0 이상끼리 곱하면 | 3 | 3 | mul_zero, mul_le_mul_left |
| posit.11 | 작거나 같다끼리 곱하기 | 6 | 6 | le_trans, mul_le_mul_left, mul_comm |
| posit.12 | 양수의 역수 | 3 | 3 | mul_inv, ne_of_gt |
| posit.13 | 양수의 역수는 양수 | 15 | 15 | lt_trichotomy, zero_ne_one, mul_zero, mul_inv_of_pos, lt_asymm, mul_lt_mul_left, zero_lt_one |
| posit.14 | 반 | 3 | 3 | half_def, inv_pos, zero_lt_two |
| posit.15 | 연습: 반 둘은 하나 | 6 | 6 | one_mul, add_mul, half_def, mul_inv_of_pos, zero_lt_two |
| posit.16 | 반과 반을 더하면 | 4 | 4 | mul_add, two_halves, mul_one |
| posit.17 | 연습: 양수의 반은 양수 | 3 | 3 | mul_pos, half_pos |
| posit.18 | 둘보다 작은 양수 | 20 | 20 | le_or_lt, lt_of_lt_of_le, lt_trans |
| posit.19 | 보스: 양수끼리의 부등식을 곱하기 | 5 | 5 | lt_trans, mul_lt_mul_right, mul_lt_mul_left |
| posit.c1 | 도전: 사이에 있는 수 | 11 | 11 | add_mul, half_add_half, add_lt_add_left, mul_lt_mul_right, half_pos, add_lt_add_right |
| posit.c2 | 도전: 역수는 뒤집힌다 | 15 | 15 | mul_one, mul_inv_of_pos, lt_trans, mul_comm, mul_left_comm, mul_lt_mul_left, inv_pos |
| abs.1 | 절댓값 | 4 | 4 | abs_of_nonneg, le_of_lt, zero_lt_one |
| abs.2 | 연습: 0의 절댓값 | 2 | 2 | abs_of_nonneg, le_refl |
| abs.3 | 음수의 절댓값 | 5 | 5 | neg_neg, abs_of_neg, neg_neg_of_pos, zero_lt_one |
| abs.4 | 절댓값은 음수가 아니다 | 10 | 10 | le_or_lt, abs_of_nonneg, abs_of_neg, le_of_lt, neg_pos_of_neg |
| abs.5 | 0 이하인 수의 절댓값 | 8 | 8 | le_def, abs_of_neg, neg_zero, abs_of_nonneg, le_refl |
| abs.6 | 수는 제 절댓값 이하 | 9 | 9 | le_or_lt, abs_of_nonneg, le_refl, le_of_lt, lt_of_lt_of_le, abs_nonneg |
| abs.7 | 반대수의 절댓값 | 20 | 20 | lt_trichotomy, abs_of_neg, abs_of_nonneg, le_of_lt, neg_pos_of_neg, neg_zero, neg_neg_of_pos, neg_neg |
| abs.8 | 연습: 반대수도 절댓값 이하 | 2 | 2 | abs_neg, le_abs_self |
| abs.9 | 절댓값이 작다는 것 | 8 | 8 | le_or_lt, abs_of_nonneg, abs_of_neg |
| abs.10 | 연습: 작다로도 | 8 | 8 | le_or_lt, abs_of_nonneg, abs_of_neg |
| abs.11 | 0 이상인 수는 밖으로 | 16 | 16 | le_or_lt, abs_of_nonneg, mul_nonneg, abs_of_neg, mul_neg, abs_of_nonpos, mul_zero, mul_le_mul_left, le_of_lt |
| abs.12 | 곱의 절댓값 | 14 | 14 | le_or_lt, abs_of_nonneg, abs_mul_of_nonneg, abs_of_neg, neg_mul_neg, abs_neg, le_of_lt, neg_pos_of_neg |
| abs.13 | 보스: 삼각부등식 | 8 | 8 | abs_le_of, add_le_add, le_abs_self, neg_add_distrib, neg_le_abs |
| abs.c1 | 도전: 절댓값의 절댓값 | 2 | 2 | abs_of_nonneg, abs_nonneg |
| abs.c2 | 도전: 거리는 순서를 가리지 않는다 | 3 | 3 | neg_sub, abs_neg |
| abs.c3 | 도전: 절댓값이 0이면 | 9 | 9 | le_antisymm, le_abs_self, zero_add, neg_add, add_le_add_right, neg_le_abs |
| limit.1 | 극한 | 4 | 4 | lim_def, zero_lt_one |
| limit.2 | 상수 함수의 극한 | 13 | 13 | lim_def, zero_lt_one, sub_self, abs_zero |
| limit.3 | 연습: 그대로 내놓는 함수 | 11 | 11 | lim_def |
| limit.4 | 같은 수를 더한 둘의 차 | 7 | 7 | sub_def, neg_add_distrib, add_comm, add_assoc, add_neg_cancel_right |
| limit.5 | 연습: 옮긴 함수 | 12 | 12 | lim_def, add_sub_add_right |
| limit.6 | 거리로 누르기 | 12 | 12 | lim_def, lt_of_le_of_lt |
| limit.7 | 다른 점에서 같은 함수 | 17 | 17 | lim_def |
| limit.8 | 연습: 반대수끼리의 차 | 4 | 4 | sub_def, neg_add_distrib |
| limit.9 | 반대 함수의 극한 | 18 | 18 | lim_def, neg_sub_neg, abs_neg |
| limit.10 | 가까우면 크기도 비슷하다 | 6 | 6 | add_comm, lt_of_le_of_lt, sub_add_cancel, abs_add, add_lt_add_right |
| limit.11 | 극한이 있으면 근처에서 갇힌다 | 14 | 14 | lim_def, zero_lt_one, abs_lt_add_of_sub |
| limit.12 | 보스: 양수를 곱한 함수 | 29 | 29 | lim_def, mul_pos, inv_pos, mul_sub, abs_mul, abs_of_nonneg, le_of_lt, one_mul, mul_inv_of_pos, mul_assoc, mul_comm, mul_lt_mul_left |
| limit.c1 | 도전: 카드로 극한 구하기 | 3 | 3 | lim_neg, lim_id |
| limit.c2 | 도전: 뒤집어 옮긴 함수 | 18 | 18 | lim_def, neg_sub, neg_sub_neg, abs_neg, sub_def, add_sub_add_right |
| limlaw.1 | 합끼리의 차 | 10 | 10 | sub_def, neg_add_distrib, add_assoc, add_comm |
| limlaw.2 | 삼각부등식으로 더하기 | 4 | 4 | lt_of_le_of_lt, abs_add, add_lt_add |
| limlaw.3 | 연습: 반씩 모으기 | 3 | 3 | half_add_half, abs_add_lt |
| limlaw.4 | 합의 극한 | 29 | 29 | lim_def, mul_half_pos, exists_lt_both, add_sub_add_comm, abs_add_lt_of_halves |
| limlaw.5 | 연습: 0을 빼기 | 4 | 4 | sub_def, neg_zero, add_zero |
| limlaw.6 | 0 이상인 수끼리 곱하기 | 6 | 6 | lt_of_le_of_lt, mul_le_mul_left, le_of_lt, mul_lt_mul_right |
| limlaw.7 | 0으로 가는 함수와 갇힌 함수의 곱 | 30 | 30 | lim_def, mul_pos, inv_pos, sub_zero_right, abs_mul, mul_one, mul_inv_of_pos, mul_comm, mul_assoc, mul_lt_mul_of_nonneg, abs_nonneg |
| limlaw.8 | 연습: 작거나 같다도 뒤집힌다 | 7 | 7 | le_def, le_of_lt, neg_lt_neg, le_refl |
| limlaw.9 | 한없이 가까우면 같다 | 16 | 16 | eq_of_sub_eq_zero, le_def, abs_nonneg, lt_irrefl, le_antisymm, le_abs_self, neg_neg, neg_zero, neg_le_neg, neg_le_abs |
| limlaw.10 | 한 점에서 둘 다 가까우면 | 5 | 5 | sub_add_sub, abs_add_lt_of_halves, abs_neg, neg_sub |
| limlaw.11 | 가까운 다른 점 | 15 | 15 | ne_of_gt, zero_add, add_lt_add_right, mul_half_pos, add_sub_cancel, abs_of_nonneg, le_of_lt, half_add_half, add_zero, add_lt_add_left |
| limlaw.12 | 보스: 극한은 하나뿐 | 24 | 24 | eq_of_abs_sub_lt, lim_def, mul_half_pos, exists_lt_both, exists_near, abs_sub_lt |
| limlaw.c1 | 도전: 카드로 차의 극한 구하기 | 3 | 3 | lim_add, lim_neg |
| limlaw.c2 | 도전: 샌드위치 정리 | 42 | 42 | lim_def, exists_lt_both, abs_lt_of, lt_of_le_of_lt, le_trans, sub_def, add_le_add_right, le_abs_self, neg_le_neg, neg_le_abs |
| limmul.1 | 절댓값에 1을 더하면 양수 | 4 | 4 | lt_of_le_of_lt, abs_nonneg, lt_add_one |
| limmul.2 | 곱끼리의 차 | 4 | 4 | sub_mul, mul_sub, sub_add_sub |
| limmul.3 | 곱의 절댓값 가두기 | 5 | 5 | abs_mul, mul_lt_mul_of_nonneg, abs_nonneg |
| limmul.4 | 0으로 가는 둘의 곱 | 32 | 32 | lim_def, zero_lt_one, exists_lt_both, sub_zero_right, mul_one, abs_mul_lt |
| limmul.5 | 연습: 나눴다가 곱하기 | 6 | 6 | mul_assoc, mul_comm, mul_inv_of_pos, mul_one |
| limmul.6 | 셋보다 작은 양수 | 17 | 17 | exists_lt_both |
| limmul.7 | 극한을 0으로 옮기기 | 17 | 17 | lim_def, sub_zero_right |
| limmul.8 | 연습: 더해서 커졌으면 양수 | 4 | 4 | add_sub_cancel, add_comm, sub_pos |
| limmul.9 | 극한이 양수이면 근처에서도 양수 | 18 | 18 | lim_def, pos_of_lt_add, sub_add_cancel, add_lt_add_right, neg_sub, lt_of_le_of_lt, neg_le_abs |
| limmul.10 | 어떤 수를 곱해도 | 25 | 25 | lim_def, mul_pos, inv_pos, abs_add_one_pos, mul_sub, inv_mul_cancel_right, mul_comm, abs_mul_lt, lt_add_one |
| limmul.11 | 곱의 차 가두기 | 7 | 7 | mul_sub_mul, abs_add_lt, abs_mul_lt, mul_comm, lt_add_one |
| limmul.12 | 보스: 곱의 극한 | 44 | 44 | lim_def, lim_bound, mul_pos, mul_half_pos, inv_pos, abs_add_one_pos, exists_lt_three, half_add_half, inv_mul_cancel_right, abs_mul_sub_lt |
| limmul.c1 | 도전: 제곱 함수의 극한 | 3 | 3 | lim_mul, lim_id |
| limmul.c2 | 도전: 0으로 가는 함수에 곱하기 | 3 | 3 | zero_mul, lim_mul |
| cont.1 | 연속 | 4 | 4 | cont_def, lim_const |
| cont.2 | 연습: 그대로 내놓는 함수 | 4 | 4 | cont_def, lim_id |
| cont.3 | 연속인 둘의 합 | 6 | 6 | cont_def, lim_add |
| cont.4 | 연습: 연속인 둘의 곱 | 6 | 6 | cont_def, lim_mul |
| cont.5 | 연속이면 극한은 함숫값 | 3 | 3 | lim_unique, cont_def |
| cont.6 | 연습: 작으면 다르다 | 4 | 4 | lt_irrefl |
| cont.7 | 같거나 다르거나 | 11 | 11 | lt_trichotomy, ne_of_lt, ne_of_gt |
| cont.8 | a 자신까지 넣기 | 18 | 18 | lim_def, cont_def, eq_or_ne, sub_self, abs_zero |
| cont.9 | 연습: 더한 것을 넘기기 | 4 | 4 | sub_def, add_neg_cancel_right, add_le_add_right |
| cont.10 | 절댓값의 차 | 4 | 4 | sub_le_of_le_add, sub_add_cancel, abs_add |
| cont.11 | 연습: 양쪽에서 | 7 | 7 | abs_le_of, abs_sub_abs_le, abs_neg, neg_sub |
| cont.12 | 절댓값을 씌운 함수 | 21 | 21 | cont_def, lim_def, lt_of_le_of_lt, abs_abs_sub_le |
| cont.13 | 연습: 양수는 근처에서도 양수 | 3 | 3 | lim_pos, cont_def |
| cont.14 | 보스: 연속인 함수의 합성 | 23 | 23 | cont_def, lim_def, cont_near |
| cont.c1 | 도전: 제곱 함수는 연속 | 3 | 3 | cont_mul, cont_id |
| cont.c2 | 도전: 다항식은 연속 | 5 | 5 | cont_add, cont_mul, cont_id, cont_const |
| cont.c3 | 도전: 극한을 안으로 | 20 | 20 | lim_def, cont_near |
| der.1 | 미분계수 | 18 | 18 | der_def, zero_lt_one, sub_self, zero_mul, sub_zero_right, abs_zero, mul_nonneg, le_of_lt, abs_nonneg |
| der.2 | 연습: 그대로 내놓는 함수 | 17 | 17 | der_def, zero_lt_one, one_mul, sub_self, abs_zero, mul_nonneg, le_of_lt, abs_nonneg |
| der.3 | 연습: 일차함수 | 18 | 18 | der_def, zero_lt_one, add_sub_add_right, mul_sub, sub_self, abs_zero, mul_nonneg, le_of_lt, abs_nonneg |
| der.4 | 반씩 모으기 | 6 | 6 | le_trans, abs_add, half_add_half, add_mul, add_le_add |
| der.5 | 합의 미분 | 31 | 31 | der_def, mul_half_pos, exists_lt_both, add_mul, add_sub_add_comm, abs_add_le_halves |
| der.6 | 연습: 제곱의 차에서 접선 빼기 | 6 | 6 | mul_sub_mul, add_mul, mul_comm, add_sub_add_right, sub_mul |
| der.7 | 제곱 함수의 미분 | 17 | 17 | der_def, sq_sub_sq_sub, abs_mul, mul_comm, mul_le_mul_left, abs_nonneg, le_of_lt |
| der.8 | 연습: 나눠도 양수 | 4 | 4 | mul_pos, inv_pos, abs_add_one_pos |
| der.9 | 나눈 만큼 곱해도 넘지 않는다 | 14 | 14 | inv_mul_cancel_right, abs_add_one_pos, mul_assoc, mul_comm, mul_le_mul_left, mul_nonneg, le_of_lt, scale_pos, lt_add_one |
| der.10 | 연습: 상수배의 오차 | 6 | 6 | abs_mul, le_trans, mul_le_mul_left, abs_nonneg, scale_le |
| der.11 | 상수배의 미분 | 22 | 22 | der_def, scale_pos, mul_assoc, mul_sub, abs_smul_le, abs_nonneg |
| der.12 | 연습: 뺀 것을 옮기기 | 5 | 5 | le_trans, sub_add_cancel, abs_add, add_le_add_right |
| der.13 | 미분할 수 있으면 연속이다 | 35 | 35 | cont_def, lim_def, der_def, zero_lt_one, exists_lt_both, scale_pos, lt_of_le_of_lt, abs_mul, abs_le_add_of_sub, one_mul, add_comm, add_mul, inv_mul_cancel_right, abs_add_one_pos, mul_comm, mul_lt_mul_left |
| der.14 | 연습: 셋을 모으기 | 4 | 4 | add_assoc, abs_add_le_halves |
| der.15 | 곱의 오차를 세 조각으로 | 12 | 12 | sub_mul, mul_sub, sub_add_sub, add_sub_add_comm, mul_sub_mul, add_mul, mul_assoc, mul_comm |
| der.16 | 갇힌 수를 곱한 오차 | 13 | 13 | abs_mul, inv_mul_cancel_right, lt_of_le_of_lt, abs_nonneg, mul_assoc, mul_comm, mul_le_mul, le_of_lt |
| der.17 | 연습: 작은 변화를 곱한 것 | 8 | 8 | mul_assoc, abs_smul_le, abs_nonneg, mul_comm, abs_mul, mul_le_mul_left, le_of_lt |
| der.18 | 보스: 곱의 미분 | 54 | 54 | der_def, scale_pos, mul_half_pos, cont_near, der_cont, zero_lt_one, exists_lt_three, exists_lt_both, mul_der_split, abs_add_le_three, abs_mul_le_of_bound, abs_lt_add_of_sub, abs_mul_mul_le, abs_smul_le, abs_nonneg |
| der.c1 | 도전: 카드로 다항식 미분하기 | 4 | 4 | der_add, der_sq, der_const |
| der.c2 | 도전: 곱의 미분으로 제곱 미분하기 | 3 | 3 | der_mul, der_id |
| der.c3 | 도전: 세제곱의 미분 | 4 | 4 | der_mul, der_id |
| deriv.1 | x² + x의 미분 | 4 | 4 | der_add, der_sq, der_id |
| deriv.2 | 연습: 2x로 적기 | 4 | 4 | add_mul, one_mul, der_sq |
| deriv.3 | 부호를 바꾼 함수 | 20 | 20 | der_def, neg_mul, neg_sub_neg, abs_neg |
| deriv.4 | 연습: -x²의 미분 | 3 | 3 | der_neg, der_sq |
| deriv.5 | 연습: 빼기 넷을 바꿔 묶기 | 6 | 6 | sub_def, add_sub_add_comm, neg_sub_neg |
| deriv.6 | 연습: 반씩 모으기, 빼기 | 4 | 4 | sub_def, abs_add_le_halves, abs_neg |
| deriv.7 | 차의 미분 | 31 | 31 | der_def, mul_half_pos, exists_lt_both, sub_mul, sub_sub_sub_comm, abs_sub_le_halves |
| deriv.8 | 연습: x² - x의 미분 | 4 | 4 | der_sub, der_sq, der_id |
| deriv.9 | 상수를 더해도 기울기는 같다 | 4 | 4 | add_zero, der_add, der_const |
| deriv.10 | x를 곱한 함수 | 5 | 5 | one_mul, der_mul, der_id |
| deriv.11 | 제곱한 함수 | 5 | 5 | add_mul, one_mul, mul_comm, der_mul |
| deriv.12 | 연습: x⁴의 미분 | 4 | 4 | der_fsq, der_sq |
| deriv.13 | 셋의 곱 | 5 | 5 | add_mul, der_mul |
| deriv.14 | 연습: x³의 미분 | 13 | 13 | add_mul, one_mul, mul_one, der_mul, der_id |
| deriv.15 | 도함수 | 4 | 4 | der_mul |
| deriv.16 | 두 번 미분한 곱 | 12 | 12 | add_mul, one_mul, add_assoc, der_add, der_mul |
| deriv.17 | 연습: 반은 더 작다 | 5 | 5 | half_add_half, add_zero, add_lt_add_left, mul_half_pos |
| deriv.18 | 양수는 지울 수 있다 | 13 | 13 | one_mul, inv_mul, ne_of_gt, mul_assoc, mul_le_mul_left, le_of_lt, inv_pos, mul_comm |
| deriv.19 | 연습: 같은 것에서 뺀 둘 | 6 | 6 | sub_sub_sub_comm, sub_self, sub_def, zero_add, neg_sub |
| deriv.20 | 보스: 미분계수는 하나뿐 | 42 | 42 | eq_of_abs_sub_lt, der_def, mul_half_pos, exists_lt_both, mul_half_lt, lt_of_le_of_lt, le_of_mul_le_mul_right, abs_of_nonneg, le_of_lt, abs_mul, sub_mul, sub_sub_sub_cancel, abs_sub_le_halves, add_sub_cancel |
| deriv.c1 | 도전: 기울기 0인 둘의 곱 | 5 | 5 | add_zero, mul_zero, zero_mul, der_mul |
| deriv.c2 | 도전: 부분적분 | 5 | 5 | add_sub_cancel, add_comm, der_sub, der_mul |
| deriv.c3 | 도전: 제곱해서 x가 되는 함수 | 4 | 4 | der_unique, der_fsq, der_id |
| deriv.c4 | 도전: 세제곱한 함수 | 10 | 10 | add_mul, one_mul, mul_assoc, mul_comm, der_mul, der_fsq |
| wave.1 | 미분하면 서로가 되는 짝 | 5 | 5 | sub_def, der_add |
| wave.2 | 돌아오는 길 | 4 | 4 | neg_neg, der_neg |
| wave.3 | 연습: s - c의 미분 | 6 | 6 | neg_neg, sub_def, der_sub |
| wave.4 | s 곱하기 c | 6 | 6 | sub_def, mul_neg, der_mul |
| wave.5 | s의 제곱 | 3 | 3 | der_fsq |
| wave.6 | 연습: c의 제곱 | 5 | 5 | mul_neg, der_fsq |
| wave.7 | s² + c²은 변하지 않는다 | 10 | 10 | add_neg, mul_comm, mul_neg, der_add, der_fsq |
| wave.8 | 미분해도 그대로인 함수 | 3 | 3 | der_fsq |
| wave.9 | x 곱하기 e | 5 | 5 | add_mul, one_mul, der_id_mul |
| wave.10 | 연습: e 곱하기 s | 5 | 5 | mul_add, der_mul |
| wave.11 | 그대로인 함수 둘의 합 | 5 | 5 | der_add |
| wave.12 | 연습: 풀이의 상수배 | 4 | 4 | der_smul |
| wave.13 | 자라는 함수 곱하기 줄어드는 함수 | 6 | 6 | add_neg, mul_neg, der_mul |
| wave.14 | 곱해서 1이 되는 두 함수 | 4 | 4 | der_unique, der_mul, der_const |
| wave.15 | 연습: 줄어드는 함수의 반대 | 4 | 4 | neg_neg, der_neg |
| wave.16 | 흔들림의 식 | 14 | 14 | der_add, neg_add_distrib |
| wave.17 | 보스: 두 물결이 지키는 것 | 12 | 12 | sub_self, add_comm, neg_mul, mul_neg, der_sub, der_mul |
| wave.c1 | 도전: x s + c | 7 | 7 | add_neg_cancel_right, add_comm, der_add, der_id_mul |
| wave.c2 | 도전: x e - e | 6 | 6 | add_sub_cancel, add_comm, der_sub, der_id_mul |
| wave.c3 | 도전: 서로가 되는 짝 | 8 | 8 | sub_self, mul_comm, der_sub, der_fsq |
| wave.c4 | 도전: e의 역수 | 11 | 11 | eq_neg_of_add_eq_zero, eq_zero_of_mul_eq_zero, ne_zero_of_mul_eq_one, mul_add, der_unique, der_mul, der_const |
| chain.1 | 먼저 f, 다음에 g | 4 | 4 |  |
| chain.2 | 연습: 순서를 바꾸면 | 4 | 4 |  |
| chain.3 | 연습: 오차를 둘로 나누기 | 4 | 4 | mul_sub, sub_add_sub, mul_assoc |
| chain.4 | 연습: 나눠 받은 오차 되돌리기 | 9 | 9 | le_trans, inv_mul_cancel_right, abs_add_one_pos, mul_assoc, mul_le_mul_left, le_of_lt, scale_pos |
| chain.5 | 함숫값은 기울기만큼만 움직인다 | 18 | 18 | der_def, zero_lt_one, add_mul, one_mul, add_comm, abs_mul, abs_le_add_of_sub |
| chain.6 | 연습: 기울기가 0일 때 | 13 | 13 | zero_add, abs_zero, der_bound, one_mul |
| chain.7 | 보스: 연쇄 법칙 | 44 | 44 | der_def, scale_pos, mul_half_pos, der_bound, cont_near, der_cont, exists_lt_three, chain_split, abs_add_le_halves, abs_le_of_scaled, abs_smul_le, abs_nonneg |
| chain.c1 | 도전: 함수를 제곱하기 | 3 | 3 | der_comp, der_sq |
| chain.c2 | 도전: 세 겹의 합성 | 3 | 3 | der_comp |
| link.1 | x²을 넣은 함수 | 5 | 5 | der_comp, der_sq |
| link.2 | 연습: 일차식을 넣은 함수 | 5 | 5 | der_comp, der_linear |
| link.3 | -x를 넣은 함수 | 9 | 9 | mul_one, mul_neg, der_comp, der_neg, der_id |
| link.4 | 어디서나 같은 함수 | 16 | 16 | der_def |
| link.5 | 연습: 이름만 다른 함수 | 3 | 3 | der_congr, der_sq |
| link.6 | 되돌리는 함수의 기울기 | 4 | 4 | der_unique, der_comp, der_id |
| link.7 | 연습: 제곱을 되돌리는 함수 | 5 | 5 | der_unique, der_comp, der_sq, der_id |
| link.8 | 보스: 좌우가 같은 함수 | 11 | 11 | mul_one, mul_neg, der_congr, der_comp, der_neg, der_id, neg_neg |
| link.c1 | 도전: 뒤집으면 부호가 바뀌는 함수 | 12 | 12 | neg_neg, mul_one, mul_neg, der_neg, der_comp, der_id |
| link.c2 | 도전: 줄어드는 지수함수 | 8 | 8 | mul_one, mul_neg, der_comp, der_neg, der_id |
| angle.1 | 코사인의 덧셈정리 | 2 | 2 |  |
| angle.2 | 연습: 사인의 배각 | 5 | 5 | mul_comm, add_mul, one_mul |
| angle.3 | 코사인의 배각을 사인으로 | 14 | 14 | add_comm, add_sub_cancel, add_mul, one_mul, sub_def, neg_add_distrib, add_assoc |
| angle.4 | 연습: 코사인의 배각을 코사인으로 | 13 | 13 | add_sub_cancel, sub_def, neg_sub, add_mul, one_mul, add_assoc |
| angle.5 | 반각 공식 | 6 | 6 | sub_def, neg_sub, add_comm, sub_add_cancel |
| angle.6 | 차의 공식 | 7 | 7 | sub_def, mul_neg |
| angle.7 | 연습: 코사인의 차 | 8 | 8 | sub_def, mul_neg, neg_neg |
| angle.8 | 합과 차를 더하면 | 9 | 9 | sub_def, add_comm, add_assoc, add_neg_cancel_right, add_mul, one_mul |
| angle.9 | 보스: 합의 제곱 | 13 | 13 | add_mul, mul_add, add_comm, add_assoc |
| angle.c1 | 도전: 합 곱하기 차 | 3 | 3 | add_mul_sub |
| angle.c2 | 도전: 합의 사인 곱하기 차의 사인 | 6 | 6 | add_mul_sub, mul_mul_self |
| trig.1 | x에서 상수를 뺀 함수 | 20 | 20 | der_def, zero_lt_one, sub_def, add_sub_add_right, one_mul, sub_self, abs_zero, mul_nonneg, le_of_lt, abs_nonneg |
| trig.2 | 연습: 옆으로 옮긴 함수 | 6 | 6 | mul_one, der_comp, der_sub_const |
| trig.3 | 0에서 a로 옮기기 | 7 | 7 | mul_one, der_comp, der_sub_const, sub_self |
| trig.4 | 지수함수의 미분 | 4 | 4 | mul_one, der_smul, der_shift |
| trig.5 | 연습: 빠르기가 k인 지수함수 | 4 | 4 | mul_comm, der_smul, der_shift |
| trig.6 | 사인의 미분 | 8 | 8 | mul_one, zero_add, mul_zero, der_shift, der_add, der_smul |
| trig.7 | 연습: 코사인의 미분 | 9 | 9 | zero_add, sub_def, mul_one, mul_zero, der_shift, der_sub, der_smul |
| trig.8 | 보스: 기본 극한은 하나면 된다 | 19 | 19 | sub_self, mul_zero, der_sub, der_const, der_smul, zero_mul, der_fsq, der_comp, der_id |
| trig.c1 | 도전: 더하기만 있는 짝 | 8 | 8 | mul_one, zero_add, mul_zero, der_shift, der_add, der_smul |
| trig.c2 | 도전: 배각의 미분 | 8 | 8 | mul_comm, der_comp, der_add, der_id |

Game `rfl` guards (each must fail):

- `∀ (a : MyNat), a + 0 = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), 0 + a = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : MyNat), a + succ b = succ (a + b)` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(1 : MyNat) = succ 0` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(2 : MyNat) = succ 1` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `succ (succ 0) = succ 1` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(1 : MyNat) + 1 = 2` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(2 : MyNat) + 2 = 4` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a * 0 = 0` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : MyNat), a * succ b = a * b + a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a * 1 = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(2 : MyNat) * 2 = 4` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a ^ 0 = 1` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : MyNat), a ^ succ b = a ^ b * a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a ^ 1 = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(2 : MyNat) ^ 2 = 4` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a - 0 = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : MyNat), a - succ b = a - b - 1` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), succ a - 1 = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(0 : MyNat) - 1 = 0` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `(3 : MyNat) - 1 = 2` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a - a = 0` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : MyNat), a ≤ a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : MyNat), a ≤ a + b` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b c : Grp.G), a * b * c = a * (b * c)` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : Grp.G), 1 * a = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : Grp.G), a * 1 = a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : Grp.G), a⁻¹ * a = 1` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a : Grp.G), a * a⁻¹ = 1` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : Grp.G), a * b = b * a` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
- `∀ (a b : Grp.G), a = b` is rejected by `rfl`, `with_reducible rfl`, `exact rfl`, `decide`
