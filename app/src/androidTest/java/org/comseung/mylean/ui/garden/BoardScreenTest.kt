package org.comseung.mylean.ui.garden

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.comseung.mylean.core.game.garden.GardenProgress
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.SampleGarden
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.World
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.model.progress.RestrictedRun
import org.comseung.mylean.core.ui.GardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 표 월드(자연수+)의 화면을 가짜 콘텐츠로 띄워 눌러 본다: 줄을 누르면 시트가 뜨고, 칩이 줄을 거르고,
 * "아무 판이나"가 판을 고르고, 잠긴 표는 까닭을 적고 시작할 수 없다. 정원 지도에는 나무들 아래에 표의 자리가 선다.
 */
class BoardScreenTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val played = ArrayList<String>()

    /** 화면 설계의 가짜 콘텐츠에 표 월드 하나를 붙인다. 판 여섯: ✦ 둘, ✦✦ 둘, ✦✦✦ 하나, ✦✦✦✦ 하나. */
    private val worlds: Worlds = SampleGarden.worlds.let { base ->
        val template = base.stages.first { it.world == "mul" }
        val levels = listOf(1, 1, 2, 2, 3, 4)
        val stages = levels.mapIndexed { i, level ->
            template.copy(
                id = "np.t$i", world = "np1", name = "표의 판 $i", kind = StageKind.CHALLENGE, difficulty = level, par = 2 + i,
                reward = template.reward.copy(cards = emptyList(), tidySlots = 0, worlds = emptyList()),
                given = template.given.copy(cards = emptyList(), tactics = emptyList()),
            )
        }
        base.copy(
            worlds = base.worlds + World("np1", "자연수+", board = true, requires = listOf("mul.10"), seedCards = emptyList(), stages = stages.map { it.id }),
            stages = base.stages + stages,
        )
    }

    private fun progress(open: Boolean, cleared: Map<String, Int> = emptyMap(), marks: Map<String, RestrictedRun> = emptyMap()): GardenProgress {
        val base = SampleGarden.progress
        return base.copy(
            stars = base.stars + cleared,
            openWorlds = if (open) base.openWorlds + "np1" else base.openWorlds,
            openStages = null,
            restricted = marks,
        )
    }

    private fun show(progress: GardenProgress, lockedNote: String? = null, restrictedMode: Boolean = false) {
        rule.setContent {
            GardenTheme {
                BoardScreen(
                    WorldMap.of(worlds, progress, "np1", restrictedMode = restrictedMode)!!, worlds, 21f,
                    onBack = {}, onPlay = { played += it.id }, lockedNote = lockedNote,
                    restricted = if (restrictedMode) true else null,
                )
            }
        }
    }

    @Test
    fun aRowOpensTheSheetAndStarts() {
        show(progress(open = true, cleared = mapOf("np.t0" to 1, "np.t2" to 0)))
        rule.onNodeWithTag("map:progress").assertTextEquals("2 / 6 · 별 1")
        // 처음에는 고른 판이 없다. 시트는 고르라고 하고 "아무 판이나"를 둔다.
        rule.onNodeWithTag("board:hint").assertExists()
        rule.onNodeWithTag("map:start").assertDoesNotExist()
        rule.onNodeWithTag("stage:np.t5").performClick()
        rule.onNodeWithTag("map:sheet:title").assertTextContains("✦✦✦✦", substring = true)
        rule.onNodeWithTag("map:start").assertTextEquals("시작").performClick()
        assertEquals(listOf("np.t5"), played)
        // 깬 판은 "다시 하기".
        rule.onNodeWithTag("stage:np.t0").performClick()
        rule.onNodeWithTag("map:start").assertTextEquals("다시 하기")
    }

    @Test
    fun chipsFilterTheRowsAndRandomPicksOne() {
        // 칩 줄은 가로로 밀린다. 폭 411dp 에서 "안 푼 판"은 화면 밖이라 밀어 온 뒤에 누른다.
        show(progress(open = true, cleared = mapOf("np.t0" to 1)))
        rule.onNodeWithTag("board:filter:2").assertTextEquals("✦✦ 0/2").performScrollTo().performClick()
        rule.onNodeWithTag("stage:np.t2").assertExists()
        rule.onNodeWithTag("stage:np.t0").assertDoesNotExist()
        rule.onNodeWithTag("stage:np.t5").assertDoesNotExist()
        // 같은 칩을 다시 누르면 전체로 돌아온다.
        rule.onNodeWithTag("board:filter:2").performScrollTo().performClick()
        rule.onNodeWithTag("stage:np.t0").assertExists()
        // "안 푼 판"은 깬 판을 뺀다.
        rule.onNodeWithTag("board:filter:unsolved").performScrollTo().performClick()
        rule.onNodeWithTag("stage:np.t0").assertDoesNotExist()
        rule.onNodeWithTag("stage:np.t1").assertExists()
        // ✦ 에서 안 푼 판은 하나뿐이다. "아무 판이나"가 그 판을 고른다.
        rule.onNodeWithTag("board:filter:1").performScrollTo().performClick()
        rule.onNodeWithTag("board:random").performClick()
        rule.onNodeWithTag("map:sheet:title").assertTextContains("표의 판 1", substring = true)
        rule.onNodeWithTag("map:start").performClick()
        assertEquals(listOf("np.t1"), played)
        // 맞는 판이 없으면 그렇게 적는다.
        rule.onNodeWithTag("board:filter:1").performScrollTo().performClick()
        rule.onNodeWithTag("board:filter:unsolved").performScrollTo().performClick()
        rule.onNodeWithTag("board:list").assertExists()
    }

    @Test
    fun theLockedBoardSaysWhyAndCannotStart() {
        show(progress(open = false), lockedNote = "자연수 월드의 보스를 모두 깨면 열립니다 (3 / 4). 남은 월드: 곱셈")
        rule.onNodeWithTag("board:locked_note").assertTextContains("남은 월드: 곱셈", substring = true)
        rule.onNodeWithTag("board:random").assertIsNotEnabled()
        rule.onNodeWithTag("stage:np.t0").performClick()
        rule.onNodeWithTag("map:start").assertIsNotEnabled()
        rule.onNodeWithTag("map:start").performClick()
        assertTrue(played.isEmpty())
    }

    @Test
    fun restrictedModeShowsMarksAndItsButton() {
        show(
            progress(open = true, cleared = mapOf("np.t0" to 1), marks = mapOf("np.t0" to RestrictedRun(2, RestrictedMark.PAR))),
            restrictedMode = true,
        )
        rule.onNodeWithTag("restricted:switch").assertExists()
        rule.onNodeWithTag("stage:np.t0").performClick()
        rule.onNodeWithTag("map:sheet:facts").assertTextContains("내 기록 2수 ◆", substring = true)
        rule.onNodeWithTag("map:start").assertTextEquals("제한 모드로 풀기")
    }

    /** 정원 지도: 나무들 아래에 표의 자리가 서고, 누르면 나무를 고르는 것이 아니라 표를 연다 */
    @Test
    fun theGardenMapHasAPlaceForTheBoard() {
        val picked = ArrayList<String>()
        val tree = mutableStateOf(GardenTree.of(worlds, progress(open = false)))
        rule.setContent {
            GardenTheme {
                GardenMap(
                    trees = tree.value.trees, current = "nat", sky = Sky.at(21f), onPick = { picked += "tree:$it" }, onClose = {},
                    boards = tree.value.boards, onPickBoard = { picked += "board:$it" },
                )
            }
        }
        rule.onNodeWithTag("garden:board:np1").assertTextContains("자연수 보스 0 / 1", substring = true)
        tree.value = GardenTree.of(worlds, progress(open = true, cleared = mapOf("np.t0" to 1)))
        rule.waitForIdle()
        rule.onNodeWithTag("garden:board:np1").assertTextContains("1 / 6판 · ★ 1", substring = true)
        rule.onNodeWithTag("garden:board:np1").performClick()
        assertEquals(listOf("board:np1"), picked)
        // 자연수 나무에는 표가 등불로 걸리지 않는다.
        assertTrue(tree.value.lanterns.none { it.id == "np1" })
    }
}
