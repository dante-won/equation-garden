package org.comseung.mylean.ui.garden

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.comseung.mylean.core.game.ExprText
import org.comseung.mylean.core.game.garden.GardenProgress
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.SampleGarden
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.model.progress.RestrictedRun
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 정원과 월드 지도를 화면 설계의 가짜 진행으로 띄워 실제로 눌러 본다.
 * 9단계의 끝난 기준 가운데 화면에서만 볼 수 있는 것(등불을 누르면 시트가 바뀐다, 누를 자리 44dp,
 * 동작 줄이기에서 멈춘다)을 고정한다.
 */
class GardenScreenTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val worlds = SampleGarden.worlds
    private val tree = GardenTree.of(worlds, SampleGarden.progress)
    private val still: State<Float?> = mutableStateOf(null)

    private val played = ArrayList<String>()
    private val opened = ArrayList<String>()
    private var greenhouse = 0

    private fun showTree(tree: GardenTree = this.tree, hour: Float = 12f) {
        rule.setContent {
            GardenTheme {
                GardenScreen(tree, hour, still, onPlay = { played += it.id }, onOpenMap = { opened += it }, onOpenGreenhouse = { greenhouse++ })
            }
        }
    }

    private fun showMap(world: String, progress: GardenProgress = SampleGarden.progress) {
        val map = WorldMap.of(worlds, progress, world)!!
        rule.setContent {
            GardenTheme { WorldMapScreen(map, worlds, 21f, still, onBack = { opened += "back" }, onPlay = { played += it.id }) }
        }
    }

    @Test
    fun sheetStartsOnTheWorldInProgress() {
        showTree()
        rule.onNodeWithTag("garden:sheet:title").assertTextEquals("곱셈 월드 · 4 / 10")
        rule.onNodeWithTag("garden:sheet:facts").assertTextContains("다음: 순서 바꾸기", substring = true)
        rule.onNodeWithTag("garden:stars").assertTextEquals("★ 13")
        rule.onNodeWithTag("garden:play").assertTextEquals("이어 하기").performClick()
        assertEquals(listOf("mul.5"), played)
        rule.onNodeWithTag("garden:map").performClick()
        assertEquals(listOf("mul"), opened)
    }

    @Test
    fun tappingALanternMovesTheSheet() {
        showTree()
        rule.onNodeWithTag("world:implication").performClick()
        rule.onNodeWithTag("garden:sheet:title").assertTextEquals("함의 숲 월드 · 0 / 6")
        rule.onNodeWithTag("garden:play").assertTextEquals("시작")

        // 끝낸 월드는 지도만 연다.
        rule.onNodeWithTag("world:add").performClick()
        rule.onNodeWithTag("garden:sheet:title").assertTextEquals("덧셈 월드 · ★ 5")
        rule.onNodeWithTag("garden:play").assertDoesNotExist()
        rule.onNodeWithTag("garden:map").assertTextEquals("지도 보기").performClick()
        assertEquals(listOf("add"), opened)

        // 잠긴 월드는 열리는 조건을 알려 주고 시작할 수 없다. 지도는 구경할 수 있다.
        rule.onNodeWithTag("world:integer").performClick()
        rule.onNodeWithTag("garden:sheet:title").assertTextEquals("정수 월드 · 잠김")
        rule.onNodeWithTag("garden:sheet:facts").assertTextEquals("곱셈, 소거 월드를 둘 다 깨 나가면 열립니다.")
        rule.onNodeWithTag("garden:play").assertDoesNotExist()
        rule.onNodeWithTag("garden:locked").assertIsNotEnabled()
        rule.onNodeWithTag("garden:map").assertTextEquals("지도").performClick()
        assertEquals(listOf("add", "integer"), opened)
        assertTrue(played.isEmpty())
    }

    @Test
    fun greenhouseIsAHouseYouCanTap() {
        showTree()
        rule.onNodeWithTag("garden:greenhouse").assertHasClickAction().performClick()
        assertEquals(1, greenhouse)
    }

    @Test
    fun everyLanternIsAtLeast44dpAndHasAName() {
        showTree()
        val min = GardenDimens.MinTouch
        for (lantern in tree.lanterns) {
            val node = rule.onNodeWithTag("world:${lantern.id}").fetchSemanticsNode()
            val size = with(rule.density) { node.size.width.toDp() to node.size.height.toDp() }
            assertTrue("${lantern.id} 의 누를 자리가 $size", size.first >= min && size.second >= min)
            val name = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            assertTrue("${lantern.id} 의 이름이 $name", name != null && lantern.name in name)
        }
        rule.onNodeWithTag("world:mul").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("곱셈 월드, 진행 중, 4 / 10")),
        )
    }

    @Test
    fun lanternsDoNotOverlapEachOther() {
        showTree()
        // 누를 자리끼리 겹치면 옆 월드가 눌린다.
        val boxes = tree.lanterns.map { rule.onNodeWithTag("world:${it.id}").fetchSemanticsNode().boundsInRoot }
        for (i in boxes.indices) for (j in i + 1 until boxes.size) {
            assertTrue("${tree.lanterns[i].id} 와 ${tree.lanterns[j].id} 가 겹칩니다", !boxes[i].overlaps(boxes[j]))
        }
    }

    @Test
    fun mapPreviewsTheStageInProgress() {
        showMap("mul")
        rule.onNodeWithTag("map:progress").assertTextEquals("4 / 10 · 별 3")
        rule.onNodeWithTag("map:sheet:title").assertTextEquals("5 · 순서 바꾸기")
        rule.onNodeWithTag("map:sheet:target").assertTextEquals(ExprText.forDisplay("a * b = b * a"))
        rule.onNodeWithTag("map:sheet:facts").assertTextContains("보상 mul_comm", substring = true)
        rule.onNodeWithTag("map:start").assertTextEquals("시작").assertIsEnabled().performClick()
        assertEquals(listOf("mul.5"), played)
    }

    /** 내 증명이 남아 있는 판의 시트에만 "내 증명" 단추가 있다. 단추가 있든 없든 시트의 높이는 같다. */
    @Test
    fun aClearedStageOffersMyProofOnTheSheet() {
        val shown = ArrayList<String>()
        val map = WorldMap.of(worlds, SampleGarden.progress, "mul")!!
        rule.setContent {
            GardenTheme {
                WorldMapScreen(
                    map, worlds, 21f, still, onBack = {}, onPlay = { played += it.id },
                    proofs = setOf("mul.1"), onShowProof = { shown += it.id },
                )
            }
        }
        rule.onNodeWithTag("map:proof").assertDoesNotExist()
        val before = rule.onNodeWithTag("map:sheet").fetchSemanticsNode().boundsInRoot

        rule.onNodeWithTag("stage:mul.1").performClick()
        rule.onNodeWithTag("map:proof").assertTextEquals("내 증명").performClick()
        assertEquals(listOf("mul.1"), shown)
        assertTrue(played.isEmpty())
        assertEquals(before, rule.onNodeWithTag("map:sheet").fetchSemanticsNode().boundsInRoot)
    }

    /** 풀던 수가 있는 판은 시트에서 이어 할지 처음부터 할지 고른다. 다른 판의 시트는 그대로다. */
    @Test
    fun aStageWithSavedMovesOffersContinueAndStartOver() {
        val restarted = ArrayList<String>()
        val map = WorldMap.of(worlds, SampleGarden.progress, "mul")!!
        rule.setContent {
            GardenTheme {
                WorldMapScreen(
                    map, worlds, 21f, still, onBack = {}, onPlay = { played += it.id },
                    resumable = setOf("mul.5"), onRestart = { restarted += it.id },
                )
            }
        }
        rule.onNodeWithTag("map:start").assertTextEquals("이어 하기").performClick()
        rule.onNodeWithTag("map:restart").assertTextEquals("처음부터").performClick()
        assertEquals(listOf("mul.5"), played)
        assertEquals(listOf("mul.5"), restarted)

        rule.onNodeWithTag("stage:mul.1").performClick()
        rule.onNodeWithTag("map:start").assertTextEquals("다시 하기")
        rule.onNodeWithTag("map:restart").assertDoesNotExist()
    }

    /**
     * 제한 모드의 스위치와 표시: 스위치는 넘겨받은 값대로 켜지고 누르면 바뀐 값을 알린다.
     * 켠 지도의 시트는 기준 수와 내 제한 기록을 적고 단추가 "제한 모드로 풀기"가 된다. 머리 줄의 숫자는 그대로다.
     */
    @Test
    fun theRestrictedSwitchChangesTheStageSheet() {
        val marks = mapOf(
            "mul.1" to RestrictedRun(4, RestrictedMark.PAR),
            "mul.2" to RestrictedRun(9, RestrictedMark.CLEARED),
        )
        val progress = SampleGarden.progress.copy(restricted = marks)
        val on = mutableStateOf(false)
        rule.setContent {
            GardenTheme {
                WorldMapScreen(
                    WorldMap.of(worlds, progress, "mul", restrictedMode = on.value)!!, worlds, 21f, still, onBack = {}, onPlay = { played += it.id },
                    restricted = on.value, onToggleRestricted = { on.value = it },
                )
            }
        }
        rule.onNodeWithTag("map:progress").assertTextEquals("4 / 10 · 별 3")
        rule.onNodeWithTag("stage:mul.2").performClick()
        rule.onNodeWithTag("map:start").assertTextEquals("다시 하기")

        rule.onNodeWithTag("restricted:switch").performClick()
        rule.waitForIdle()
        assertTrue(on.value)
        rule.onNodeWithTag("map:progress").assertTextEquals("4 / 10 · 별 3")
        rule.onNodeWithTag("map:sheet:facts").assertTextContains("내 기록 9수 ◇", substring = true)
        rule.onNodeWithTag("map:start").assertTextEquals("제한 모드로 풀기").performClick()
        assertEquals(listOf("mul.2"), played)

        rule.onNodeWithTag("restricted:switch").performClick()
        rule.waitForIdle()
        assertTrue(!on.value)
        rule.onNodeWithTag("map:start").assertTextEquals("다시 하기")
    }

    /** 스위치 옆의 ? 는 모드가 꺼져 있어도 있고, 누르면 설명을 다시 청한다. 스위치의 값은 바꾸지 않는다 */
    @Test
    fun theHelpButtonBesideTheRestrictedSwitchAsksForTheIntroAgain() {
        val on = mutableStateOf(false)
        var asked = 0
        rule.setContent {
            GardenTheme {
                WorldMapScreen(
                    WorldMap.of(worlds, SampleGarden.progress, "mul", restrictedMode = on.value)!!, worlds, 21f, still, onBack = {}, onPlay = {},
                    restricted = on.value, onToggleRestricted = { on.value = it }, onRestrictedHelp = { asked++ },
                )
            }
        }
        rule.onNodeWithTag("restricted:help").performClick()
        rule.waitForIdle()
        assertEquals(1, asked)
        assertTrue(!on.value)

        rule.onNodeWithTag("restricted:switch").performClick()
        rule.onNodeWithTag("restricted:help").performClick()
        rule.waitForIdle()
        assertEquals(2, asked)
        assertTrue(on.value)
    }

    /** 스위치는 넘겨받은 값이 없으면(덧셈 보스 전) 보이지 않는다 */
    @Test
    fun theRestrictedSwitchIsHiddenUntilItIsAvailable() {
        showMap("mul")
        rule.onNodeWithTag("restricted:switch").assertDoesNotExist()
        rule.onNodeWithTag("restricted:help").assertDoesNotExist()
    }

    @Test
    fun mapLetsYouReplayButNotSkipAhead() {
        showMap("mul")
        rule.onNodeWithTag("stage:mul.1").performClick()
        rule.onNodeWithTag("map:sheet:title").assertTextEquals("1 · 1을 곱하면")
        rule.onNodeWithTag("map:start").assertTextEquals("다시 하기").performClick()
        assertEquals(listOf("mul.1"), played)

        rule.onNodeWithTag("stage:mul.10").performClick()
        rule.onNodeWithTag("map:sheet:title").assertTextEquals("보스 · 완전제곱")
        rule.onNodeWithTag("map:start").assertTextEquals("앞 스테이지를 먼저 깨세요").assertIsNotEnabled()

        rule.onNodeWithTag("map:back").performClick()
        assertEquals(listOf("back"), opened)
    }

    /** 보스까지 깬 월드에 새 판이 끼어들면 시트가 그 까닭을 알리고 "이어 하기"가 새 판으로 간다. 도전 판은 난이도를 ✦ 로 적는다 */
    @Test
    fun aFinishedWorldSaysWhenNewStagesArrived() {
        // 덧셈 4(순서 바꾸기)를 안 깬 것으로 두면, 보스를 깬 뒤에 그 자리에 새 판이 끼어든 것과 같다.
        val grown = GardenProgress.provisional(worlds, SampleGarden.stars - "add.4")
        showTree(GardenTree.of(worlds, grown))
        rule.onNodeWithTag("world:add").performClick()
        rule.onNodeWithTag("garden:sheet:title").assertTextEquals("덧셈 월드 · 7 / 8")
        rule.onNodeWithTag("garden:sheet:facts").assertTextContains("새 판이 1개 생겼습니다", substring = true)
        // 보스를 깼으니 도전 판도 열려 있다. 남은 수를 새 판과 함께 알린다(지도에 들어가야만 보이지 않게).
        val left = GardenTree.of(worlds, grown).summaries.getValue("add").challengesLeft
        assertTrue("덧셈 월드에 남은 도전 판이 있어야 한다", left > 0)
        rule.onNodeWithTag("garden:sheet:facts").assertTextContains("도전 판 ${left}개가 남았습니다", substring = true)
        rule.onNodeWithTag("garden:sheet:facts").assertTextContains("다음: 순서 바꾸기", substring = true)
        rule.onNodeWithTag("garden:play").assertTextEquals("이어 하기").performClick()
        assertEquals(listOf("add.4"), played)
    }

    @Test
    fun aChallengeStageShowsItsDifficulty() {
        showMap("add")
        rule.onNodeWithTag("stage:add.c1").performClick()
        rule.onNodeWithTag("map:sheet:title").assertTextEquals("도전 ✦ · 2 + 2 = 4")
        rule.onNodeWithTag("stage:add.c1").assert(
            SemanticsMatcher("난이도를 읽어 준다") { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { d -> "난이도 1" in d } },
        )
    }

    @Test
    fun everyStageLanternIsAtLeast44dp() {
        showMap("add")
        val min = GardenDimens.MinTouch
        val map = WorldMap.of(worlds, SampleGarden.progress, "add")!!
        assertEquals(9, map.lanterns.size)
        for (lantern in map.lanterns) {
            val node = rule.onNodeWithTag("stage:${lantern.stage.id}").fetchSemanticsNode()
            val size = with(rule.density) { node.size.width.toDp() to node.size.height.toDp() }
            assertTrue("${lantern.stage.id} 의 누를 자리가 $size", size.first >= min && size.second >= min)
        }
        rule.onNodeWithTag("map:back").fetchSemanticsNode().let {
            assertTrue(with(rule.density) { it.size.width.toDp() } >= 44.dp)
        }
    }

    @Test
    fun twinkleClockStopsWhenMotionIsReduced() {
        val enabled = mutableStateOf(true)
        lateinit var seconds: State<Float?>
        rule.mainClock.autoAdvance = false
        rule.setContent { seconds = rememberTwinkleSeconds(enabled.value) }
        rule.mainClock.advanceTimeBy(1_000)
        val first = seconds.value
        assertNotNull(first)
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue("시간이 흘러야 합니다: $first → ${seconds.value}", seconds.value!! > first!!)

        // 동작 줄이기를 켜면 값이 없어지고(모든 깜빡임이 원래 밝기로 멈춘다) 더는 흐르지 않는다.
        enabled.value = false
        rule.mainClock.advanceTimeBy(1_000)
        assertNull(seconds.value)
        rule.mainClock.advanceTimeBy(1_000)
        assertNull(seconds.value)
    }

    @Test
    fun twinkleLeavesBrightnessAloneWhenStill() {
        // 멈춘 그림에서는 별과 반딧불이 원래 밝기 그대로다.
        assertEquals(0.45f, twinkle(0.45f, null, 1.2f), 0f)
        assertEquals(0.45f, twinkle(0.45f, 0f, 0f), 1e-6f)
        // 움직일 때는 주기의 절반에서 가장 어둡다.
        assertEquals(0.15f, twinkle(0.45f, 1.7f, 0f), 1e-4f)
    }
}
