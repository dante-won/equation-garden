package org.comseung.mylean.core.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Test

class ExprTextTest {

    private val nb = ExprText.NO_BREAK_SPACE

    /** 곱은 한 덩어리로 남고, 줄은 `+` 와 `=` 옆의 빈칸에서만 바뀔 수 있다 */
    @Test
    fun productsStayTogetherAndSumsCanBreak() {
        val boss = "(a + b) * (c + d) = a * c + a * d + b * c + b * d"
        val shown = ExprText.keepProductsTogether(boss)
        assertEquals("(a + b)$nb*$nb(c + d) = a$nb*${nb}c + a$nb*${nb}d + b$nb*${nb}c + b$nb*${nb}d", shown)
        // 줄이 바뀔 수 있는 조각마다 곱셈 기호가 양쪽 항과 함께 있다.
        for (piece in shown.split(' ')) {
            if ('*' in piece) assertEquals(piece, false, piece.startsWith("*") || piece.endsWith("*"))
        }
    }

    /** 글자 수와 자리가 그대로여서 서버가 준 범위를 그대로 칠할 수 있다 */
    @Test
    fun everyCharacterKeepsItsPlace() {
        val expr = "a * succ b = a * b + a"
        val shown = ExprText.keepProductsTogether(expr)
        assertEquals(expr.length, shown.length)
        assertEquals(expr, shown.replace(nb, ' '))
    }

    /** 닮은 꼴 월드의 `f a` 도 한 덩어리다. 줄이 f 와 그 수 사이에서 바뀌지 않는다 */
    @Test
    fun aMapStaysWithItsNumber() {
        assertEquals("f${nb}(a$nb*${nb}b) = f${nb}a$nb*${nb}f${nb}b", ExprText.forDisplay("f (a * b) = f a * f b"))
        assertEquals("(f${nb}a)⁻¹ = f${nb}a⁻¹", ExprText.forDisplay("(f a)⁻¹ = f a⁻¹"))
        val line = "apply hf at h"
        assertSame(line, ExprText.keepSuccTogether(line))
    }

    /** `succ k` 도 한 덩어리다. 이름 속의 succ 는 그대로다 */
    @Test
    fun succStaysWithItsNumber() {
        assertEquals(
            "succ${nb}a$nb*${nb}succ${nb}k = a$nb*${nb}succ${nb}k + succ${nb}k",
            ExprText.forDisplay("succ a * succ k = a * succ k + succ k"),
        )
        assertEquals("succ${nb}(a + b)", ExprText.forDisplay("succ (a + b)"))
        val line = "rw [succ_add] at h"
        assertSame(line, ExprText.keepSuccTogether(line))
        val expr = "2 + succ 1 = 4"
        assertEquals(expr.length, ExprText.forDisplay(expr).length)
        assertEquals(expr, ExprText.forDisplay(expr).replace(nb, ' '))
    }

    /** 나누어떨어짐 기호는 화면에서 키 큰 세로줄로 적는다. 글자 수는 그대로다 */
    @Test
    fun dividesIsShownAsATallBar() {
        assertEquals("2 | a + a", ExprText.forDisplay("2 \u2223 a + a"))
    }

    /** 거듭제곱은 한 덩어리이고, 줄은 `^` 나 `*` 로 시작하지 않는다 */
    @Test
    fun powersStayTogetherAndProductsBreakAfterTheSign() {
        val goal = "a ^ m * b ^ m * (a ^ n * b ^ n) = a ^ (m + n) * b ^ (m + n)"
        val shown = ExprText.forDisplay(goal)
        assertEquals(
            "a$nb^${nb}m$nb* b$nb^${nb}m$nb* (a$nb^${nb}n$nb* b$nb^${nb}n) = a$nb^$nb(m + n)$nb* b$nb^$nb(m + n)",
            shown,
        )
        for (piece in shown.split(' ')) {
            assertEquals(piece, false, piece.startsWith("^") || piece.endsWith("^") || piece.startsWith("*"))
        }
        assertEquals(goal.length, shown.length)
        assertEquals(goal, shown.replace(nb, ' '))
        // 거듭제곱이 없는 식은 전과 같다.
        assertEquals("a$nb*${nb}b + c", ExprText.forDisplay("a * b + c"))
    }

    @Test
    fun expressionsWithoutProductsAreLeftAlone() {
        val expr = "a + b + (c + d) = d + b + (c + a)"
        assertSame(expr, ExprText.forDisplay(expr))
    }

    /** 칠판을 누르고 있으면 생략된 괄호가 보인다. 셈의 양쪽에 놓인 셈만 감싸고, 새 괄호의 자리를 따로 알려 준다. */
    @Test
    fun omittedBracketsAreWrittenOut() {
        fun full(expr: String) = ExprText.bracketed(expr)?.text?.replace(ExprText.NO_BREAK_SPACE, ' ')
        // add_assoc: 왼쪽은 앞의 둘이 먼저 묶여 있다. 오른쪽의 괄호는 원래 있던 것이다.
        assertEquals("(a + b) + c = a + (b + c)", full("a + b + c = a + (b + c)"))
        assertEquals(listOf(0, 6), ExprText.bracketed("a + b + c = a + (b + c)")!!.added)
        assertEquals("((a + b) + c) + d = a", full("a + b + c + d = a"))
        // 곱은 더하기보다 먼저, 거듭제곱은 곱보다 먼저, 거듭제곱끼리는 뒤에서부터 묶인다.
        assertEquals("(a * b) + c = c + (a * b)", full("a * b + c = c + a * b"))
        assertEquals("(a ^ m) * (a ^ n) = a ^ (m + n)", full("a ^ m * a ^ n = a ^ (m + n)"))
        assertEquals("a ^ (b ^ c) = d", full("a ^ b ^ c = d"))
        // succ 의 인자, 부등식과 나누어떨어짐의 양쪽, 화살표의 양쪽은 헷갈릴 일이 없어 그대로 둔다.
        assertEquals("succ (a + b) + c = succ ((a + b) + c)", full("succ (a + b) + c = succ (a + b + c)"))
        assertEquals("(a + c) + d ≤ b + c", full("a + c + d ≤ b + c"))
        assertEquals("a | (b * c) + d", full("a ∣ b * c + d"))
        // 더 적을 괄호가 없으면 null: 화면은 아무것도 바꾸지 않는다.
        assertEquals(null, ExprText.bracketed("a + b = b + a"))
        assertEquals(null, ExprText.bracketed("a + (b + c) = d"))
        assertEquals(null, ExprText.bracketed("succ a = succ b → a = b"))
        // 읽지 못하는 글도 null.
        assertEquals(null, ExprText.bracketed("∃ c, a + c = b"))
        assertEquals(null, ExprText.bracketed("False"))
    }

    /** 새 괄호를 빼면 원래 글 그대로다. 게임의 모든 판의 목표에서 그렇다. */
    @Test
    fun bracketsOnlyAddCharacters() {
        val worlds = org.comseung.mylean.core.model.Worlds.decode(
            java.io.File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
        )
        var shown = 0
        for (stage in worlds.stages) {
            for (text in stage.goal.hyps.map { it.type } + stage.goal.target) {
                val full = ExprText.bracketed(text) ?: continue
                shown++
                val without = full.text.filterIndexed { i, _ -> i !in full.added }
                // 묶는 말 안의 종류 이름은 화면의 말로 적힌다(`∀ (x y : G),` 는 `∀ (x y : 군의 원소),`).
                assertEquals(stage.id, ExprText.forDisplay(org.comseung.mylean.core.model.expr.Kinds.inText(text)), without)
                assertTrue(stage.id, full.added.all { full.text[it] == '(' || full.text[it] == ')' })
            }
        }
        // 덧셈 6(add_assoc)을 비롯해 괄호가 생략된 판이 적지 않다.
        assertTrue("괄호를 더 적을 판: $shown", shown >= 20)
        assertEquals("(a + b) + c = a + (b + c)", ExprText.bracketed(worlds.stages.first { it.id == "add.6" }.goal.target)!!.text.replace(ExprText.NO_BREAK_SPACE, ' '))
    }
}
