package org.comseung.mylean.core.model.expr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotationTest {

    private fun expr(text: String): Expr = Expr.parse(text) ?: error("읽지 못함: $text")

    /** 올린 글자를 `⟨ ⟩` 로 감싸 적는다(지수의 지수는 두 겹). 눈으로 견주기 쉽다. */
    private fun shown(w: Written): String {
        val level = IntArray(w.text.length)
        for (r in w.raised) for (i in r.start until r.end) level[i] = r.level
        val out = StringBuilder()
        var at = 0
        for ((i, c) in w.text.withIndex()) {
            while (at < level[i]) { out.append('⟨'); at++ }
            while (at > level[i]) { out.append('⟩'); at-- }
            out.append(c)
        }
        while (at > 0) { out.append('⟩'); at-- }
        return out.toString()
    }

    private fun pretty(text: String, explicit: Boolean = false) = shown(expr(text).write(pretty = true, explicit = explicit))

    /** 화면에 그릴 때는 묶는 말 안의 종류 이름을 화면의 말로 적는다. 자리는 적은 글에서 다시 찾는다 */
    @Test
    fun bindersShowTheKindInTheScreenLanguage() {
        val before = org.comseung.mylean.core.model.text.GameText.locale
        try {
            org.comseung.mylean.core.model.text.GameText.locale = java.util.Locale.KOREAN
            val text = "∀ (d : MyNat), d ∣ p → d = 1"
            assertEquals(text, expr(text).write(pretty = false).text)
            val w = expr(text).write(pretty = false, kinds = true)
            assertEquals("∀ (d : 자연수), d ∣ p → d = 1", w.text)
            assertEquals("d ∣ p → d = 1", w.text.substring(w.range(listOf(0))!!.first, w.range(listOf(0))!!.last + 1))
            assertEquals("(∀ (v : 벡터), f v = 0) → f w = 0", expr("(∀ (v : V), f v = 0) → f w = 0").write(pretty = false, kinds = true).text)
            assertEquals("∀ (v : 벡터), f(v) = 0", expr("∀ (v : V), f v = 0").write(pretty = true, kinds = true).text)
            assertEquals("∀ d, d = d", expr("∀ (d : MyNat), d = d").write(pretty = true, kinds = true).text)
            assertEquals("∃ x, x = a ∧ ∀ (A : 집합), A = A", Kinds.inText("∃ x, x = a ∧ ∀ (A : Set U), A = A"))
            assertEquals("(2 : MyNat) ≤ 0", Kinds.inText("(2 : MyNat) ≤ 0"))
            org.comseung.mylean.core.model.text.GameText.locale = java.util.Locale.ENGLISH
            assertEquals("∀ (d : natural number), d = d", expr("∀ (d : MyNat), d = d").write(pretty = false, kinds = true).text)
        } finally {
            org.comseung.mylean.core.model.text.GameText.locale = before
        }
    }

    /** 여사건과 여집합의 `ᶜ` 는 예쁜 표기에서도 뒤에 붙는다 */
    @Test
    fun complementStaysBehind() {
        assertEquals("P(A) + P(Aᶜ) = 1", expr("P A + P Aᶜ = 1").write(pretty = true).text)
        assertEquals("x ∈ (A ∩ B)ᶜ", expr("x ∈ (A ∩ B)ᶜ").write(pretty = true).text)
        assertEquals("A = Aᶜᶜ", expr("A = Aᶜᶜ").write(pretty = true).text)
    }

    /** 지금 표기는 Lean 이 준 글 그대로다 */
    @Test
    fun plainIsWhatLeanPrints() {
        for (text in listOf("a ^ m * b ^ m * (a ^ n * b ^ n)", "succ a * b = a * b + b", "2 ∣ a * (b + c)")) {
            val w = expr(text).write(pretty = false)
            assertEquals(text, w.text)
            assertTrue(w.raised.isEmpty())
            assertEquals(0 until text.length, w.range(emptyList()))
        }
    }

    /** 지수는 올려 적고 지수의 괄호는 뺀다 */
    @Test
    fun exponentsAreRaised() {
        assertEquals("a⟨2⟩", pretty("a ^ 2"))
        assertEquals("a⟨m + n⟩", pretty("a ^ (m + n)"))
        assertEquals("a⟨m⟩·a⟨n⟩ = a⟨m + n⟩", pretty("a ^ m * a ^ n = a ^ (m + n)"))
        assertEquals("(a⟨m⟩)⟨n⟩ = a⟨mn⟩", pretty("(a ^ m) ^ n = a ^ (m * n)"))
        assertEquals("a⟨b⟨c⟩⟩", pretty("a ^ b ^ c"))
        assertEquals("(ab)⟨n⟩", pretty("(a * b) ^ n"))
        assertEquals("(a + b)⟨3⟩", pretty("(a + b) ^ 3"))
        assertEquals("(succ a)⟨n⟩", pretty("succ a ^ n"))
        assertEquals("a⟨succ n⟩ = a⟨n⟩·a", pretty("a ^ succ n = a ^ n * a"))
    }

    /** 글자와 묶음 사이의 곱은 붙이고, 숫자는 맨 앞에 올 때만 붙인다 */
    @Test
    fun productsAreJoined() {
        assertEquals("ab", pretty("a * b"))
        assertEquals("2a", pretty("2 * a"))
        assertEquals("a(b + c)", pretty("a * (b + c)"))
        assertEquals("(a + b)(c + d)", pretty("(a + b) * (c + d)"))
        assertEquals("abc = a(bc)", pretty("a * b * c = a * (b * c)"))
        assertEquals("2ab", pretty("2 * a * b"))
        assertEquals("ab⟨n⟩", pretty("a * b ^ n"))
        assertEquals("2a⟨n⟩", pretty("2 * a ^ n"))
        assertEquals("ab + ac", pretty("a * b + a * c"))
    }

    /** 숫자끼리 만나거나 숫자가 뒤에 오거나, 붙이면 다르게 읽히면 가운뎃점을 둔다 */
    @Test
    fun otherProductsGetADot() {
        assertEquals("2·3", pretty("2 * 3"))
        assertEquals("a·2", pretty("a * 2"))
        assertEquals("2·2⟨n⟩", pretty("2 * 2 ^ n"))
        assertEquals("a·2·b", pretty("a * 2 * b"))
        assertEquals("2·3·a", pretty("2 * 3 * a"))
        assertEquals("a⟨m⟩·2", pretty("a ^ m * 2"))
        // 왼쪽이 거듭제곱으로 끝나면 붙이지 않는다. 올린 지수 뒤에 글자를 붙이면 지수에 딸려 보인다.
        assertEquals("a⟨m⟩·b", pretty("a ^ m * b"))
        assertEquals("2⟨k⟩·a", pretty("2 ^ k * a"))
        assertEquals("ab⟨n⟩·c", pretty("a * b ^ n * c"))
        assertEquals("a⟨m⟩·(b + c)", pretty("a ^ m * (b + c)"))
        assertEquals("a⟨m⟩·b⟨m⟩·(a⟨n⟩·b⟨n⟩)", pretty("a ^ m * b ^ m * (a ^ n * b ^ n)"))
        assertEquals("succ a · b", pretty("succ a * b"))
        assertEquals("a · succ b = ab + a", pretty("a * succ b = a * b + a"))
        assertEquals("(a + b)·2", pretty("(a + b) * 2"))
        assertEquals("2(a + b)", pretty("2 * (a + b)"))
    }

    /** 곱이 아닌 것은 그대로다 */
    @Test
    fun theRestIsUnchanged() {
        for (text in listOf("a + b + c = a + (b + c)", "succ (a + b) = a + succ b", "a ≤ b → a ≤ succ b", "a = 0 ∨ b = 0", "2 + 2 ≠ 5", "False")) {
            assertEquals(text, pretty(text))
        }
        assertEquals("a ∣ bc", pretty("a ∣ b * c"))
    }

    /** 자리는 path 로 찾는다. 표기가 달라도 같은 식을 가리킨다 */
    @Test
    fun rangesFollowThePath() {
        val e = expr("a ^ m * b ^ m = (a * b) ^ m")
        val plain = e.write(pretty = false)
        val pretty = e.write(pretty = true)
        assertEquals("aᵐ·bᵐ = (ab)ᵐ".length, pretty.text.length)
        fun at(w: Written, vararg path: Int) = w.text.substring(w.range(path.toList())!!)
        assertEquals("a ^ m * b ^ m", at(plain, 0))
        assertEquals("am·bm", at(pretty, 0))
        assertEquals("b ^ m", at(plain, 0, 1))
        assertEquals("bm", at(pretty, 0, 1))
        assertEquals("a * b", at(plain, 1, 0))
        assertEquals("ab", at(pretty, 1, 0))
        // 모든 하위 식이 두 표기 모두에서 자리를 갖는다.
        assertEquals(plain.spans.map { it.path }.toSet(), pretty.spans.map { it.path }.toSet())
    }

    /** 고를 자리인 곱은 가운뎃점으로 적어 곱 전체를 누를 글자를 만든다 */
    @Test
    fun aPickableProductKeepsItsDot() {
        val e = expr("a * b + c")
        assertEquals("ab + c", e.write(pretty = true).text)
        val dotted = e.write(pretty = true, dots = setOf(listOf(0)))
        assertEquals("a·b + c", dotted.text)
        assertEquals(0..2, dotted.range(listOf(0)))
        assertEquals(0..0, dotted.range(listOf(0, 0)))
    }

    /** 길게 누르면 생략된 괄호를 다 적는다. 새 괄호의 자리를 안다 */
    @Test
    fun explicitWritesTheOmittedBrackets() {
        assertEquals("(a + b) + c", pretty("a + b + c", explicit = true))
        assertEquals("(ab)c", pretty("a * b * c", explicit = true))
        assertEquals("(ab) + c", pretty("a * b + c", explicit = true))
        assertEquals("a⟨m⟩·b", pretty("a ^ m * b", explicit = true))
        assertEquals("a⟨b⟨c⟩⟩", pretty("a ^ b ^ c", explicit = true))
        val w = expr("a + b + c").write(pretty = true, explicit = true)
        assertEquals(listOf(0, 6), w.added)
        val plain = expr("a + b + c").write(pretty = false, explicit = true)
        assertEquals("(a + b) + c", plain.text)
        assertEquals(listOf(0, 6), plain.added)
    }

    /** 역원은 제 밑에 붙어 한 덩어리다. 곱에서는 글자처럼 붙여 적는다 */
    @Test
    fun inversesJoinLikeLetters() {
        assertEquals("ab⁻¹", pretty("a * b⁻¹"))
        assertEquals("a⁻¹b", pretty("a⁻¹ * b"))
        assertEquals("(ab)⁻¹ = b⁻¹a⁻¹", pretty("(a * b)⁻¹ = b⁻¹ * a⁻¹"))
        assertEquals("a⁻¹(ab) = b", pretty("a⁻¹ * (a * b) = b"))
        assertEquals("a⁻¹⁻¹ = a", pretty("a⁻¹⁻¹ = a"))
        assertEquals("∃ x, ax = b", pretty("∃ x, a * x = b"))
        assertEquals("∀ (x : G), xx = 1", pretty("∀ (x : G), x * x = 1"))
        // 자연수를 묶는 말은 종류를 떼고 적는다(√2 판의 목표와 귀납 가정).
        assertEquals("∀ a b, a ≤ n → aa = 2(bb) → a = 0", pretty("∀ (a b : MyNat), a ≤ n → a * a = 2 * (b * b) → a = 0"))
    }

    /** 실수 나무: 절댓값은 세로줄로 감싸고, 반은 ½ 로 적는다. 보통 표기는 Lean 이 적는 그대로다 */
    @Test
    fun absoluteValuesGetBarsAndHalfIsAFraction() {
        assertEquals("|a|", pretty("abs a"))
        assertEquals("|a + b| ≤ |a| + |b|", pretty("abs (a + b) ≤ abs a + abs b"))
        assertEquals("|ab| = |a| · |b|", pretty("abs (a * b) = abs a * abs b"))
        assertEquals("|-a| = |a|", pretty("abs (-a) = abs a"))
        assertEquals("||a|| = |a|", pretty("abs (abs a) = abs a"))
        assertEquals("a · ½ + a · ½ = a", pretty("a * half + a * half = a"))
        assertEquals("0 < ½", pretty("0 < half"))
        for (text in listOf("abs (a + b) ≤ abs a + abs b", "0 < half")) assertEquals(text, expr(text).write(pretty = false).text)
    }

    /** 이름이 글자 하나인 함수는 넣는 것을 괄호로 감싸 붙여 적는다. 낱말 이름(succ)은 그대로다 */
    @Test
    fun oneLetterFunctionsTakeParentheses() {
        assertEquals("f(ab) = f(a)f(b)", pretty("f (a * b) = f a * f b"))
        assertEquals("f(1) = 1", pretty("f 1 = 1"))
        assertEquals("f(1)a = b", pretty("f 1 * a = b"))
        assertEquals("f(a)⁻¹ = f(a⁻¹)", pretty("(f a)⁻¹ = f a⁻¹"))
        assertEquals("f(abc) = f(a)f(b)f(c)", pretty("f (a * b * c) = f a * f b * f c"))
        assertEquals("f(a⁻¹b) = 1", pretty("f (a⁻¹ * b) = 1"))
        assertEquals("f(f(a)) = f(a)", pretty("f (f a) = f a"))
        assertEquals("af(b)", pretty("a * f b"))
        assertEquals("f(a)⟨2⟩", pretty("f a ^ 2"))
        assertEquals("succ a · b", pretty("succ a * b"))
        // 생략된 괄호를 다 적을 때도 함수의 괄호는 한 겹이다
        assertEquals("f((ab)c)", pretty("f (a * b * c)", explicit = true))
        // 넣은 것의 자리는 괄호를 뺀 안쪽이다
        val w = expr("f (a * b)").write(pretty = true)
        assertEquals("f(ab)", w.text)
        assertEquals(2 until 4, w.range(listOf(0)))
        assertEquals(0 until 5, w.range(emptyList()))
    }
}
