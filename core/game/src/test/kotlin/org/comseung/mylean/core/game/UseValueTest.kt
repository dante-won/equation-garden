package org.comseung.mylean.core.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** `use` 카드의 값 슬롯: 칩을 누른 순서대로 자라고, 문법이 틀린 식은 만들어지지 않는다. */
class UseValueTest {

    private val empty = UseValue()

    /** 아무것도 누르지 않으면 빈칸 하나다 */
    @Test
    fun startsAsOneBlank() {
        assertEquals("☐", empty.print())
        assertFalse(empty.complete)
        assertTrue(empty.canAtom)
        assertFalse(empty.canInfix)
        assertTrue(empty.canPrefix)
        assertFalse(empty.canBack)
    }

    /** d, +, e 를 차례로 누르면 d + e 가 된다 */
    @Test
    fun growsLikeACalculator() {
        val d = empty.atom("d")
        assertEquals("d", d.print())
        assertTrue(d.complete)
        // 완성된 값에는 재료를 더 놓을 수 없다. 연산이 먼저다.
        assertFalse(d.canAtom)
        assertEquals(d, d.atom("e"))

        val open = d.infix("+")
        assertEquals("d + ☐", open.print())
        assertFalse(open.complete)
        // 빈칸이 있는 동안에는 사이 연산을 또 놓을 수 없다.
        assertEquals(open, open.infix("*"))

        assertEquals("d + e", open.atom("e").print())
    }

    /** 뒤에 이어 붙인 연산은 앞의 값을 통째로 받는다. 괄호가 그것을 그대로 보여 준다 */
    @Test
    fun laterOperationsTakeTheWholeValue() {
        val sum = empty.atom("d").infix("+").atom("e")
        assertEquals("(d + e) * 2", sum.infix("*").atom("2").print())
        assertEquals("succ (d + e)", sum.prefix("succ").print())
    }

    /** 앞에 붙이는 연산은 빈칸이 있으면 그 자리에 들어간다 */
    @Test
    fun prefixGoesIntoTheBlank() {
        val s = empty.prefix("succ")
        assertEquals("succ ☐", s.print())
        assertEquals("succ c", s.atom("c").print())
        assertEquals("a + succ ☐", empty.atom("a").infix("+").prefix("succ").print())
        assertEquals("succ (succ c)", empty.prefix("succ").prefix("succ").atom("c").print())
    }

    /** ⌫ 는 칩 하나를 누르기 전으로 돌아간다 */
    @Test
    fun backUndoesOneChip() {
        val v = empty.atom("d").infix("+").atom("e")
        assertEquals("d + ☐", v.back().print())
        assertEquals("d", v.back().back().print())
        assertEquals("☐", v.back().back().back().print())
        assertFalse(v.back().back().back().canBack)
    }

    /** 연산은 세 개까지다 */
    @Test
    fun stopsAtThreeOperations() {
        val three = empty.atom("a").infix("+").atom("b").infix("+").atom("c").prefix("succ")
        assertEquals(UseValue.MAX_OPS, three.ops)
        assertFalse(three.canInfix)
        assertFalse(three.canPrefix)
        assertEquals(three, three.infix("+"))
        assertEquals(three, three.prefix("succ"))
    }

    /** 뒤에 붙는 연산(군의 `⁻¹`)은 앞에 붙는 연산과 같은 규칙이다: 완성된 값은 통째로 받고, 빈칸에는 `☐⁻¹` 가 들어간다 */
    @Test
    fun postfixTakesWhatIsThere() {
        assertEquals("a⁻¹", empty.atom("a").postfix("⁻¹").print())
        assertEquals("a⁻¹ * b", empty.atom("a").postfix("⁻¹").infix("*").atom("b").print())
        assertEquals("(a * b)⁻¹", empty.atom("a").infix("*").atom("b").postfix("⁻¹").print())
        assertEquals("a⁻¹⁻¹", empty.atom("a").postfix("⁻¹").postfix("⁻¹").print())
        // 빈칸에 먼저 놓으면 그 자리의 값에 붙는다: a, *, ⁻¹, b 는 a * b⁻¹.
        assertEquals("☐⁻¹", empty.postfix("⁻¹").print())
        assertEquals("a * ☐⁻¹", empty.atom("a").infix("*").postfix("⁻¹").print())
        assertEquals("a * b⁻¹", empty.atom("a").infix("*").postfix("⁻¹").atom("b").print())
    }

    /** 실수 나무의 `-` 칩: 빈칸에서는 부호, 완성된 값 뒤에서는 뺄셈이다 */
    @Test
    fun theMinusChipIsASignInABlank() {
        assertEquals("-☐", empty.sign("-").print())
        assertEquals("-a", empty.sign("-").atom("a").print())
        assertEquals("a - ☐", empty.atom("a").sign("-").print())
        assertEquals("a - b", empty.atom("a").sign("-").atom("b").print())
        // `-a + -b`: -, a, +, -, b
        assertEquals("-a + -b", empty.sign("-").atom("a").infix("+").sign("-").atom("b").print())
        assertEquals("a * -b", empty.atom("a").infix("*").sign("-").atom("b").print())
        // 부호가 겹치면 띄운다. `--` 는 Lean 의 주석이다.
        assertEquals("- -a", empty.sign("-").sign("-").atom("a").print())
        assertEquals("-a⁻¹", empty.sign("-").postfix("⁻¹").atom("a").print())
        // 연산의 수는 부호까지 센다.
        val full = empty.sign("-").atom("a").infix("+").sign("-").atom("b")
        assertFalse(full.canSign)
        assertEquals(full, full.sign("-"))
        // ⌫ 는 부호도 한 동작으로 되돌린다.
        assertEquals("☐", empty.sign("-").back().print())
    }
}
