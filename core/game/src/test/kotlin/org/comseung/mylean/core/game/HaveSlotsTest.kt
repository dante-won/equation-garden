package org.comseung.mylean.core.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `have` 의 수 칸: 번호표와, 만들어질 가정을 빈칸째로 보여 주는 모양. */
class HaveSlotsTest {
    @Test
    fun templateShowsMarksUntilTheSlotsAreFilled() {
        var slots = HaveSlots("h2", labels = listOf("a", "b"), statement = "a ≤ a + b")
        assertEquals("① ≤ ① + ②", slots.template())
        // 칠판의 수 c 를 첫 칸에 넣으면 카드의 a 자리가 모두 c 가 된다.
        slots = slots.atom("c")
        assertEquals("c ≤ c + ②", slots.template())
        slots = slots.atom("a")
        assertEquals("c ≤ c + a", slots.template())
    }

    @Test
    fun templateBracketsAValueThatNeedsIt() {
        val slots = HaveSlots("h", shapes = listOf("a ≤ b"), labels = listOf("c"), statement = "a ≤ b → a * c ≤ b * c")
        assertEquals("a ≤ b → a * ① ≤ b * ①", slots.template())
        assertEquals("a ≤ b → a * (x + 1) ≤ b * (x + 1)", slots.atom("x").infix("+").atom("1").template())
    }

    @Test
    fun noTemplateWithoutNumberSlots() {
        assertNull(HaveSlots("h4", shapes = listOf("a ≤ b", "b ≤ c"), statement = "a ≤ b → b ≤ c → a ≤ c").template())
    }
}
