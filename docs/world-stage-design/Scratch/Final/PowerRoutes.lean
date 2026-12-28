import Scratch.Final.Harness
open MyNat
set_option linter.unusedVariables false
set_option linter.unusedSimpArgs false

/-!
# 거듭제곱: 문서에서 말한 다른 풀이와 미끼

월드의 모범 풀이 18개는 `Power.lean` (Stage 문법, export-content 로 통과)에 있다. 이 파일은 설계 문서가
"다른 길로는 몇 수"라고 적은 곳들의 확인이다. `rw`, `rfl`, `induction` 은 게임의 것과 같다(Garden/Game.lean).
택틱 한 줄이 한 수다. 「정돈」은 `simp only [장착 카드]` 한 줄이다.
-/
namespace MyNat

-- 7. 지수 더하기: m 에 귀납하면 12수 (모범 풀이는 n 에 귀납해 11수)
example (a m n : MyNat) : a ^ (m + n) = a ^ m * a ^ n := by
  induction m
  rw [zero_add]
  rw [pow_zero]
  rw [one_mul]
  with_reducible rfl
  rw [succ_add]
  rw [pow_succ]
  rw [pow_succ]
  rw [ih]
  rw [mul_assoc]
  rw [mul_assoc]
  rw [mul_comm (a ^ n) a]
  with_reducible rfl

-- 12. 두 길: 지수를 먼저 펼치면 5수 (탑을 먼저 세우면 3수)
example (a m n p : MyNat) : a ^ (m * (n + p)) = (a ^ m) ^ n * (a ^ m) ^ p := by
  rw [mul_add]
  rw [pow_add]
  rw [pow_mul]
  rw [pow_mul]
  with_reducible rfl

-- 15. 곱의 거듭제곱: mul_left_comm 카드가 없으면 16수 (있으면 14수)
example (a b n : MyNat) : (a * b) ^ n = a ^ n * b ^ n := by
  induction n
  rw [pow_zero]
  rw [pow_zero]
  rw [pow_zero]
  rw [mul_one]
  with_reducible rfl
  rw [pow_succ]
  rw [pow_succ]
  rw [pow_succ]
  rw [ih]
  rw [mul_assoc]
  rw [← mul_assoc (b ^ k)]
  rw [mul_comm (b ^ k) a]
  rw [mul_assoc a]
  rw [← mul_assoc]
  with_reducible rfl

-- 15. 곱의 거듭제곱: 귀납 가정을 쓴 뒤 「정돈」으로 순서를 맞추면 11수
example (a b n : MyNat) : (a * b) ^ n = a ^ n * b ^ n := by
  induction n
  rw [pow_zero]
  rw [pow_zero]
  rw [pow_zero]
  rw [mul_one]
  with_reducible rfl
  rw [pow_succ]
  rw [pow_succ]
  rw [pow_succ]
  rw [ih]
  simp only [mul_assoc, mul_comm, mul_left_comm]

-- 17. 보스: 양쪽을 다 모으는 길도 6수
example (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
  rw [← mul_pow]
  rw [← mul_pow]
  rw [← pow_mul]
  rw [← pow_mul]
  rw [mul_comm m n]
  with_reducible rfl

-- 17. 보스: 양쪽을 먼저 다 펼치는 정공법은 9수
example (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
  rw [mul_pow]
  rw [mul_pow]
  rw [← pow_mul]
  rw [mul_comm m n]
  rw [pow_mul]
  rw [← pow_mul b]
  rw [mul_comm m n]
  rw [pow_mul]
  with_reducible rfl

-- 17. 보스의 미끼: mul_comm 을 자리 지정 없이 쓰면 지수가 아니라 a * b 가 먼저 바뀐다
example (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
  rw [← mul_pow]
  rw [← pow_mul]
  rw [mul_comm]
  guard_target =ₛ (b * a) ^ (m * n) = (a ^ n * b ^ n) ^ m
  sorry

-- 17. 보스: 모으기, 접기, 뒤집기를 손으로 둔 뒤 「정돈」으로 마무리하면 4수
example (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
  rw [← mul_pow]
  rw [← pow_mul]
  rw [mul_comm m n]
  simp only [pow_mul, mul_pow]

-- 17. 보스: 처음부터 「정돈」만으로는 닫히지 않는다 (게임 서버로 손패 조합 7,806개 전부 확인, 여기서는 대표 하나)
example (a b m n : MyNat) : (a ^ m * b ^ m) ^ n = (a ^ n * b ^ n) ^ m := by
  fail_if_success (simp only [mul_pow, pow_mul, mul_comm]; done)
  sorry

end MyNat
