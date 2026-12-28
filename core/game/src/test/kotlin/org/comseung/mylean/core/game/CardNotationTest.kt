package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.expr.write
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 카드의 식과 지도 미리보기의 목표는 서버의 트리 없이 `worlds.json` 에 글로만 있다.
 * 예쁜 표기는 그 글을 읽어 만든 트리로 적고, 다시 쓴 모양이 원문과 같을 때만 그 트리를 믿는다([Board.expr]).
 * 읽지 못한 식은 예쁘게 보기를 켜도 지금 표기로 남으므로, 칠판과 카드의 표기가 갈린다.
 * 그런 식이 생기면 여기서 걸린다: 읽개를 넓히거나, 그대로 둘 것이면 [PLAIN] 에 적는다.
 */
class CardNotationTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    @Test
    fun everyCardAndPreviewIsReadBackAsWritten() {
        val texts = LinkedHashMap<String, String>()
        for (card in worlds.cards) {
            if (card.statement.isNotBlank()) texts["카드 ${card.name}"] = card.statement
            val example = card.example
            if (example.hyp.isNotBlank()) texts["카드 ${card.name} 의 예시 가정"] = example.hyp
            if (example.before.isNotBlank()) texts["카드 ${card.name} 의 예시 목표"] = example.before
            if (example.hypAfter.isNotBlank()) texts["카드 ${card.name} 의 예시 뒤 가정"] = example.hypAfter
            example.after.split(" / ").filter { it.isNotBlank() }.forEachIndexed { i, goal -> texts["카드 ${card.name} 의 예시 뒤 목표 ${i + 1}"] = goal }
        }
        for (stage in worlds.stages) texts["판 ${stage.id} 의 목표"] = stage.goal.target
        val unread = texts.filter { (where, text) -> where !in PLAIN && Board.expr(text, null) == null }
        assertTrue(
            "읽지 못한 식(예쁘게 보기를 켜도 지금 표기로 남는다):\n" + unread.entries.joinToString("\n") { "${it.key}: ${it.value}" },
            unread.isEmpty(),
        )
        // 읽은 식은 예쁜 표기로도 빈 글이 되지 않고, 지금 표기로 쓰면 원문 그대로다.
        for ((where, text) in texts) {
            val expr = Board.expr(text, null) ?: continue
            assertEquals(where, text, expr.write(pretty = false).text)
            assertTrue(where, expr.write(pretty = true).text.isNotBlank())
        }
    }

    @Test
    fun powerCardsAreWrittenTheWayTheBoardWritesThem() {
        fun pretty(name: String) = Board.expr(worlds.cards.first { it.name == name }.statement, null)!!.write(pretty = true)
        // a ^ (m + n) = a ^ m * a ^ n
        val powAdd = pretty("pow_add")
        assertEquals("am + n = am·an", powAdd.text)
        assertEquals(listOf("m + n", "m", "n"), powAdd.raised.map { powAdd.text.substring(it.start, it.end) })
        // (a * b) ^ n = a ^ n * b ^ n
        assertEquals("(ab)n = an·bn", pretty("mul_pow").text)
        // a * (b + c) = a * b + a * c
        assertEquals("a(b + c) = ab + ac", pretty("mul_add").text)
    }

    private companion object {
        /** 읽지 못해도 그대로 두기로 한 식. 지금은 없다. */
        val PLAIN = emptySet<String>()
    }
}
