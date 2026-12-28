package org.comseung.mylean.core.game.garden

import java.io.File
import kotlin.random.Random
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.Restricted
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.model.progress.StageRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 표 월드(자연수+)의 표: 잠김과 열림, 거르기, 아무 판이나, 정원 지도의 자리. */
class BoardTest {
    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )
    private val board = worlds.worlds.single { it.board }
    private val stages = worlds.stages.associateBy { it.id }
    private val natMain = worlds.worlds.filter { it.tree == "nat" && !it.board }
        .flatMap { w -> w.stages.filter { stages.getValue(it).kind != StageKind.CHALLENGE } }

    private fun record(id: String, hintUsed: Boolean = false) =
        StageRecord(id, stages.getValue(id).par, hintUsed = hintUsed, script = stages.getValue(id).solution, contentVersion = worlds.contentVersion, clearedAt = 1_000)

    private fun progress(vararg extra: StageRecord, without: String? = null): GardenProgress =
        GardenProgress.of(worlds, Progress.compute(worlds, natMain.filter { it != without }.map { record(it) } + extra))

    @Test
    fun theLockedBoardShowsItsRowsAndSaysWhatIsLeft() {
        val p = progress(without = "parity.12")
        val map = WorldMap.of(worlds, p, board.id)!!
        assertTrue(map.board)
        assertTrue(map.worldLocked)
        assertEquals(133, map.lanterns.size)
        assertTrue(map.lanterns.all { it.state == LanternState.LOCKED })
        // 처음에는 아무 판도 골라져 있지 않다.
        assertNull(map.focus)
        assertNull(Board.pick(map))
        val summary = GardenTree.boards(worlds, p).single()
        assertFalse(summary.open)
        assertEquals(13 to 14, summary.gatesDone to summary.gates)
        assertEquals(listOf("짝과 홀"), summary.worldsLeft)
        // 잠긴 표의 시트는 까닭을 말하고 시작할 수 없다.
        val preview = map.preview(worlds, map.lanterns.first().stage.id)!!
        assertFalse(preview.canStart)
        // 자연수 나무에는 등불로 걸리지 않는다.
        assertNull(GardenTree.of(worlds, p).lanterns.firstOrNull { it.id == board.id })
        assertEquals(14, GardenTree.of(worlds, p).lanterns.size)
        assertEquals(14, GardenTree.grove(worlds, p).first { it.id == "nat" }.worlds)
    }

    @Test
    fun theOpenBoardFiltersAndPicks() {
        // 맨 끝은 ☠ 판(난이도 5)이다. 여기서는 ✦✦✦✦ 의 마지막 판을 깬다.
        val grand = board.stages.last()
        val hard = board.stages.last { stages.getValue(it).difficulty == 4 }
        val easy = board.stages.first()
        val p = progress(record(hard), record(easy, hintUsed = true), Restricted.record(easy, stages.getValue(easy).par, stages.getValue(easy).par, hintUsed = false, script = stages.getValue(easy).solution, contentVersion = worlds.contentVersion, clearedAt = 2_000))
        val map = WorldMap.of(worlds, p, board.id)!!
        assertFalse(map.worldLocked)
        assertEquals(2, map.cleared)
        assertEquals(1, map.stars)
        assertEquals(listOf(1, 2, 3, 4, 5), Board.difficulties(map))
        assertEquals(listOf(45, 58, 19, 9, 2), Board.difficulties(map).map { Board.tally(map, it).second })
        assertEquals(1 to 9, Board.tally(map, 4))
        assertEquals(0 to 2, Board.tally(map, GRAND_DIFFICULTY))
        assertEquals("np.sqrt_two", grand)
        assertEquals(133, Board.rows(map).size)
        assertEquals(131, Board.rows(map, BoardFilter(unsolvedOnly = true)).size)
        assertEquals(8, Board.rows(map, BoardFilter(4, unsolvedOnly = true)).size)
        // 줄의 차례는 콘텐츠의 차례다: 쉬운 것부터.
        assertEquals(board.stages, Board.rows(map).map { it.stage.id })
        assertEquals(Board.rows(map).map { it.stage.difficulty }.sorted(), Board.rows(map).map { it.stage.difficulty })

        // 깬 판, 별, 제한 모드 표시가 줄에 있다.
        val easyRow = map.lantern(easy)!!
        assertEquals(LanternState.DONE, easyRow.state)
        assertEquals(0, easyRow.stars)
        assertEquals(RestrictedMark.PAR, easyRow.mark)
        assertEquals(1, map.lantern(hard)!!.stars)
        assertEquals(LanternState.OPEN, map.lantern(board.stages[1])!!.state)

        // "아무 판이나"는 안 깬 판에서 뽑고, 지금 고른 판은 다시 뽑지 않는다.
        repeat(50) { seed ->
            val pick = Board.pick(map, BoardFilter(4), Random(seed), except = board.stages[board.stages.size - 3])
            assertNotNull(pick)
            assertEquals(4, pick!!.stage.difficulty)
            assertTrue(pick.state != LanternState.DONE)
            assertTrue(pick.stage.id != board.stages[board.stages.size - 3])
        }
        // 다 깬 난이도에서는 깬 판에서 뽑는다.
        val all = progress(*board.stages.map { record(it) }.toTypedArray())
        assertNotNull(Board.pick(WorldMap.of(worlds, all, board.id)!!, BoardFilter(4)))

        // 시트는 가정까지 적은 문제를 보여 준다.
        val withHyp = stages.getValue("np.mul_self_le")
        assertEquals("a ≤ b → a * a ≤ b * b", Board.problem(withHyp))
        assertEquals("a ≤ b → a * a ≤ b * b", map.preview(worlds, withHyp.id)!!.target)
        assertEquals("2 ∣ succ a → 2 ∣ succ b → 2 ∣ a * b → False", Board.problem(stages.getValue("np.odd_mul_odd")))
        assertEquals("a ≤ a * a", Board.problem(stages.getValue("np.le_mul_self")))
        assertTrue(map.preview(worlds, hard)!!.title.contains("✦✦✦✦"))
        assertTrue(map.preview(worlds, grand)!!.title.contains(GRAND_GLYPH))
        val summary = GardenTree.boards(worlds, p).single()
        assertEquals(listOf(true, 2, 133, 1), listOf(summary.open, summary.cleared, summary.total, summary.stars))
    }

    /** 난이도 표시는 넷까지 ✦ 이고, 다섯(이름난 정리)은 ☠ 하나다. 모르는 큰 값은 다섯으로 본다 */
    @Test
    fun theGrandDifficultyIsASkull() {
        assertEquals("✦", difficultyGlyphs(0))
        assertEquals("✦✦✦✦", difficultyGlyphs(4))
        assertEquals(GRAND_GLYPH, difficultyGlyphs(GRAND_DIFFICULTY))
        assertEquals(GRAND_GLYPH, difficultyGlyphs(9))
        val stage = worlds.stages.first { it.world == board.id }
        assertEquals(GRAND_GLYPH, difficultyMark(stage.copy(difficulty = GRAND_DIFFICULTY)))
    }
}
