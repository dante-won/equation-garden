package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewAskTest {
    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )
    private val boss = worlds.stages.first { it.kind == StageKind.BOSS }
    private val plain = worlds.stages.first { it.kind == StageKind.THEOREM }
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun asksAfterTheFirstClearOfABossOnceEnoughIsPlayed() {
        assertTrue(ReviewAsk.due(boss, firstClear = true, cleared = 19, asks = 0, lastAskedAt = null, now = 0))
        assertFalse("a plain stage", ReviewAsk.due(plain, firstClear = true, cleared = 19, asks = 0, lastAskedAt = null, now = 0))
        assertFalse("a replay", ReviewAsk.due(boss, firstClear = false, cleared = 19, asks = 0, lastAskedAt = null, now = 0))
        assertFalse("too early", ReviewAsk.due(boss, firstClear = true, cleared = 10, asks = 0, lastAskedAt = null, now = 0))
    }

    @Test
    fun doesNotAskOften() {
        assertFalse(ReviewAsk.due(boss, firstClear = true, cleared = 40, asks = 1, lastAskedAt = 0, now = 29 * day))
        assertTrue(ReviewAsk.due(boss, firstClear = true, cleared = 40, asks = 1, lastAskedAt = 0, now = 30 * day))
        assertFalse(ReviewAsk.due(boss, firstClear = true, cleared = 80, asks = 3, lastAskedAt = 0, now = 400 * day))
    }
}
