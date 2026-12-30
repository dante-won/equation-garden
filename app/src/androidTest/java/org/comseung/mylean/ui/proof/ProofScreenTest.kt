package org.comseung.mylean.ui.proof

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.game.ExprText
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.game.newTacticsOf
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.engine.fake.ScriptedEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 증명 화면을 가짜 엔진에 이어 실제로 눌러 본다.
 * 5단계의 끝난 기준 가운데 화면에서만 볼 수 있는 것(터치 영역 44dp, 글자 13sp, 카드로 끝내기, 입력으로 끝내기)을 고정한다.
 */
class ProofScreenTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val worlds: Worlds = loadTestWorlds()

    private fun stage(id: String): Stage = worlds.stages.first { it.id == id }

    private lateinit var state: StateFlow<ProofUiState>

    /** 지금 화면에 띄운 스테이지. 한 테스트가 여러 스테이지를 차례로 띄울 때 이것만 바꿔 끼운다. */
    private val shown = mutableStateOf<ProofSession?>(null)
    private var contentSet = false

    /** 켜면 [Harness] 가 짚어 주는 안내를 붙인다(앱에서는 그 판을 처음 풀 때만 붙는다). */
    private val coachedState = mutableStateOf(false)
    private var coached: Boolean
        get() = coachedState.value
        set(value) { coachedState.value = value }

    private fun show(stageId: String, engine: ProofEngine? = null, restricted: Boolean = false) {
        // 가정을 다루는 함의 숲의 판은 진짜 서버의 녹화본으로 돈다(가짜 엔진은 등식을 바꿔 쓰는 수만 안다).
        val session = ProofSession(engine ?: runBlocking { RewritingEngine.forStage(worlds, stage(stageId)) }, worlds, stage(stageId), restricted = restricted)
        state = session.state
        if (!contentSet) {
            // Android 에서는 한 Activity 에 setContent 를 한 번만 부를 수 있다.
            contentSet = true
            shown.value = session
            rule.setContent {
                // 스테이지가 바뀌면 화면을 통째로 새로 만든다(입력줄, 고른 탭 같은 화면 안 상태도 처음부터).
                shown.value?.let { current -> key(current) { Harness(current) } }
            }
        } else {
            rule.runOnIdle { shown.value = session }
        }
        rule.waitUntil(5_000) { !state.value.loading }
        // 처음 받는 규칙 카드·택틱 카드의 설명이 뜨면 닫는다(저장소가 없어 스테이지마다 뜬다).
        if (state.value.intro.isNotEmpty()) {
            // 설명창 바깥 막(누름을 막는 clickable)이 안쪽을 한 노드로 합치므로 합치기 전 트리에서 찾는다.
            rule.onNodeWithTag(ProofTags.INTRO, useUnmergedTree = true).assertIsDisplayed()
            rule.onNodeWithTag(ProofTags.INTRO_OK, useUnmergedTree = true).performClick()
            rule.waitUntil(5_000) { state.value.intro.isEmpty() }
        }
    }

    /** 입문 월드와 씨앗 월드의 스테이지, 차례대로. */
    private val firstStages: List<String>
        get() = worlds.worlds.first { it.id == "intro" }.stages + worlds.worlds.first { it.id == "seed" }.stages

    @Composable
    private fun Harness(session: ProofSession) {
        val scope = rememberCoroutineScope()
        val actions = remember(session) { SessionActions(session, scope).also { it.restart() } }
        val ui by session.state.collectAsState()
        GardenTheme {
            val view = compact.value?.let { on -> HandView(compact = on, onToggle = { compact.value = !on }) } ?: HandView()
            val math = pretty.value?.let { on -> MathView(pretty = on, onToggle = { pretty.value = !on }) } ?: MathView()
            CompositionLocalProvider(LocalHandView provides view, LocalMathView provides math) {
                val coach = if (coached) Coach.stepsFor(ui.stage.id) else emptyList()
                val size = lying.value
                if (size == null) {
                    ProofScreen(ui, actions, onBack = {}, onNext = {}, worlds = worlds, coach = coach)
                } else {
                    // 기기를 돌리지 않고 눕힌 크기의 칸에 그린다. 기기가 그보다 작으면 밀도를 낮춰 맞춘다.
                    DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
                        ProofScreen(ui, actions, onBack = {}, onNext = {}, worlds = worlds, coach = coach, wide = true)
                    }
                }
            }
        }
    }

    /** 눕힌 화면의 크기. null 이면 기기의 화면 그대로(세로)다. */
    private val lying = mutableStateOf<DpSize?>(null)

    /**
     * 가로 화면: 폰을 눕힌 크기(780×360dp)에서 칠판은 왼쪽에, 조립대와 손패는 오른쪽 칸에 선다.
     * 높이가 모자라도 칠판이 사라지지 않고, 오른쪽 칸을 밀어 카드를 눌러 판을 끝낸다.
     */
    @Test
    fun lyingPhoneKeepsTheBoardBesideTheHand() {
        lying.value = DpSize(780.dp, 360.dp)
        val id = "seed.1"
        show(id)
        rule.onNodeWithTag(ProofTags.SIDE).assertIsDisplayed()
        val board = rule.onNodeWithTag(ProofTags.GOAL).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val tray = rule.onNodeWithTag(ProofTags.TRAY).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("칠판 $board 이 조립대 $tray 의 왼쪽에 있어야 한다", board.right <= tray.left)
        // 눕힌 높이에는 오른쪽 칸이 다 들어가지 않아 칸이 스크롤된다. 맨 위에서는 조립대와 택틱 줄이, 맨 아래에서는 손패가 보인다.
        // performScrollTo 는 가장 가까운 스크롤 칸만 민다. 그래서 오른쪽 칸을 먼저 밀고(조립대나 손패로), 그다음에 줄 안에서 민다.
        val toTop = { rule.onNodeWithTag(ProofTags.TRAY).performScrollTo() }
        for (line in stage(id).solution) {
            toTop()
            if (line == "rfl") {
                rule.onNodeWithTag(ProofTags.tactic("rfl")).performScrollTo().performClick()
            } else {
                rule.onNodeWithTag(ProofTags.tactic("rw")).performScrollTo().performClick()
                rule.onNodeWithTag(ProofTags.HAND).performScrollTo()
                tapCard(line.substringAfter('[').substringBefore(']').removePrefix("← "))
            }
            rule.waitForIdle()
            assertEquals(line, state.value.input)
            toTop()
            rule.onNodeWithTag(ProofTags.APPLY).performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(ProofTags.GOAL).assertIsDisplayed()
        }
        rule.onNodeWithTag(ProofTags.CLEAR).assertIsDisplayed()
        assertEquals(stage(id).solution, state.value.log)
    }

    /** 손패 작게 보기. null 이면 전환 단추가 없다(앱에서는 저장된 설정이 내려온다). */
    private val compact = mutableStateOf<Boolean?>(null)

    /** 칠판의 식을 예쁜 표기로 보기. null 이면 전환 단추가 없다(앱에서는 저장된 설정이 내려온다). */
    private val pretty = mutableStateOf<Boolean?>(null)

    /** 목표 식의 [index] 번째 글자를 누른다. */
    private fun tapGoalChar(index: Int) {
        val node = rule.onNodeWithTag(ProofTags.GOAL)
        val results = ArrayList<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val box = results.first().getBoundingBox(index)
        node.performTouchInput { click(box.center) }
        rule.waitForIdle()
    }

    /**
     * 예쁜 표기: 칠판 구석의 단추를 누르면 지수는 올라가고 문자 사이의 곱은 붙는다. 바뀌는 것은 보이는 글뿐이다.
     * 어느 표기에서든 같은 식을 누르면 같은 줄이 조립대에 오른다. 붙여 적은 곱도 곱 전체를 누를 글자(가운뎃점)가 있다.
     */
    @Test
    fun prettyMathKeepsTheSamePlacesUnderTheFinger() {
        show("pow.c4")
        rule.onNodeWithTag(ProofTags.MATH_VIEW).assertDoesNotExist()
        rule.runOnIdle { pretty.value = false }
        val target = state.value.goals.single().target
        val board = BoardExpr(target, tree = null)
        rule.onNodeWithTag(ProofTags.GOAL).assertTextEquals(ExprText.forDisplay(target))
        rule.onNodeWithTag(ProofTags.MATH_VIEW).performClick()
        rule.waitForIdle()
        assertEquals(true, pretty.value)
        val shown = board.written(pretty = true).text
        assertEquals("((abc)m)n = amn·bmn·cmn", shown)
        rule.onNodeWithTag(ProofTags.GOAL).assertTextEquals(ExprText.forDisplay(shown))
        rule.onNodeWithTag(ProofTags.MATH_VIEW).performClick()
        rule.waitForIdle()
        assertEquals(false, pretty.value)

        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("mul_comm")
        rule.waitForIdle()
        val places = state.value.places
        assertTrue("고를 자리: $places", state.value.placesPickable && places.size >= 4)
        // 지금 표기에서 자리 단추로 고른 줄. 다시 누르면 풀린다.
        val lines = places.indices.map { i ->
            rule.onNodeWithTag(ProofTags.place(i)).performScrollTo().performClick()
            rule.waitForIdle()
            state.value.input.also {
                rule.onNodeWithTag(ProofTags.place(i)).performClick()
                rule.waitForIdle()
            }
        }
        assertEquals(lines.toString(), lines.size, lines.toSet().size)
        for (on in listOf(false, true)) {
            rule.runOnIdle { pretty.value = on }
            rule.waitForIdle()
            val written = board.written(on, places)
            rule.onNodeWithTag(ProofTags.GOAL).assertTextEquals(ExprText.forDisplay(written.text))
            if (on) assertTrue(written.text, '^' !in written.text && '*' !in written.text && written.raised.isNotEmpty())
            for (i in places.indices) {
                // 그 식에만 속한 글자: 안쪽의 더 작은 자리가 덮지 않는 곳.
                val inner = places.filter { it.size > places[i].size && it.subList(0, places[i].size) == places[i] }.mapNotNull { written.range(it) }
                val at = written.range(places[i])!!.firstOrNull { c -> written.text[c] != ' ' && inner.none { c in it } }
                assertNotNull("${written.text} 의 자리 $i 에 누를 글자가 없음", at)
                tapGoalChar(at!!)
                assertEquals("${written.text} 의 자리 $i", lines[i], state.value.input)
                tapGoalChar(at)
            }
        }
        // 입력창과 Lean 에 가는 줄은 언제나 ^ 와 * 다.
        assertTrue(lines.toString(), lines.all { "mul_comm" in it })
    }

    /**
     * 예쁘게 보기는 손패의 카드 식도 같은 표기로 바꾼다. 카드의 모양을 칠판의 식에 맞춰 보는 것이 한 수라서, 둘의 표기가 갈리면 안 된다.
     * 카드의 이름과 조립대에 오르는 줄은 그대로다.
     */
    @Test
    fun prettyMathWritesTheCardsTheWayTheBoardIsWritten() {
        show("pow.c4")
        rule.runOnIdle { pretty.value = false }
        rule.waitForIdle()
        val card = state.value.currentTab!!.cards.first { '^' in it.statement }
        val plain = ExprText.forDisplay(card.statement)
        val shown = mathText(card.statement, pretty = true).text
        assertTrue("$plain / $shown", plain != shown && '^' !in shown)
        fun cardShows(text: String) =
            rule.onAllNodes(hasTestTag(ProofTags.card(card.key)) and hasAnyDescendant(hasText(text)), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        rule.onNodeWithTag(ProofTags.card(card.key)).performScrollTo()
        rule.waitForIdle()
        assertTrue("지금 표기의 카드 식 $plain", cardShows(plain))
        rule.onNodeWithTag(ProofTags.MATH_VIEW).performClick()
        rule.waitForIdle()
        assertTrue("예쁜 표기의 카드 식 $shown", cardShows(shown))
        assertTrue(!cardShows(plain))
        // 카드를 올리면 조립대의 줄은 Lean 의 이름 그대로다.
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard(card.name)
        rule.waitForIdle()
        assertTrue(state.value.input, card.name in state.value.input)
        rule.onNodeWithTag(ProofTags.MATH_VIEW).performClick()
        rule.waitForIdle()
        assertTrue(cardShows(plain))
    }

    /** 치환으로 고른 식과 "적용하면" 줄은 조립대에서도 칠판과 같은 표기다. Lean 에 가는 줄은 그대로다. */
    @Test
    fun prettyMathWritesTheSetSlotTheWayTheBoardIsWritten() {
        show("group.10") // 버블: a * b, b * a
        rule.runOnIdle { pretty.value = true }
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.tactic("set")).performScrollTo().performClick()
        rule.waitForIdle()
        val index = state.value.setAll.indexOfFirst { it.str == "a * b" }
        assertTrue("${state.value.setAll}", index >= 0)
        rule.onNodeWithTag(ProofTags.setChoice(index)).performClick()
        rule.waitUntil(5_000) { state.value.input == "set c := a * b" }
        fun shows(tag: String, text: String) =
            rule.onAllNodes(hasTestTag(tag) and (hasText(text, substring = true) or hasAnyDescendant(hasText(text, substring = true))), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        val shown = mathText("a * b", pretty = true).text
        assertEquals("ab", shown)
        assertTrue("칸에 $shown", shows(ProofTags.SET_SLOT, shown))
        assertTrue("미리보기에 $shown = c", shows(ProofTags.SET_PREVIEW, "$shown = c"))
        // 지금 표기는 곱셈 기호 양옆이 줄바꿈 없는 빈칸이다(칠판과 같다).
        val plain = ExprText.forDisplay("a * b")
        assertTrue(!shows(ProofTags.SET_SLOT, plain))
        rule.runOnIdle { pretty.value = false }
        rule.waitForIdle()
        assertTrue(shows(ProofTags.SET_SLOT, plain))
        assertTrue(shows(ProofTags.SET_PREVIEW, ExprText.forDisplay("a * b = c")))
        assertEquals("set c := a * b", state.value.input)
    }

    /** 작게 보기: 전환 단추를 누르면 카드가 이름만 적힌 칩이 되고, 칩을 눌러도 조립대에 오른다. */
    @Test
    fun compactHandShowsNamesAndStillPlays() {
        show("add.5")
        rule.onNodeWithTag(ProofTags.HAND_COMPACT).assertDoesNotExist()
        rule.runOnIdle { compact.value = false }
        val card = state.value.currentTab!!.cards.first { it.statement.isNotEmpty() }
        rule.onNodeWithTag(ProofTags.HAND_COMPACT).performClick()
        rule.waitUntil(5_000) { compact.value == true }
        rule.onNodeWithTag(ProofTags.card(card.key)).assertTextEquals(card.name)
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        rule.onNodeWithTag(ProofTags.card(card.key)).performClick()
        rule.waitUntil(5_000) { state.value.draft.rules.isNotEmpty() }
        rule.onNodeWithTag(ProofTags.HAND_COMPACT).performClick()
        rule.waitUntil(5_000) { compact.value == false }
    }

    private fun tapCard(name: String) {
        val tabs = state.value.tabs
        val card = tabs.first { it.id == Hand.ALL }.cards.first { it.name == name }
        if (state.value.currentTab?.cards?.none { it.key == card.key } != false) {
            rule.onNodeWithTag(ProofTags.tab(Hand.ALL)).performClick()
        }
        // 손패가 가로로 넘치면 뒤쪽 카드는 화면 밖에 있다.
        rule.onNodeWithTag(ProofTags.card(card.key)).performScrollTo().performClick()
    }

    /** 플레이 피드백: 조립대의 × 는 잘못 넣은 것을 비우고, 펼친 서랍은 손잡이를 아래로 끌면 접힌다 */
    @Test
    fun trayClearsAndDrawerDragsClosed() {
        show("seed.1")
        rule.onNodeWithTag(ProofTags.TRAY_CLEAR).assertDoesNotExist()
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        rule.waitUntil(5_000) { !state.value.draft.isEmpty }
        rule.onNodeWithTag(ProofTags.TRAY_CLEAR).performClick()
        rule.waitUntil(5_000) { state.value.draft.isEmpty && state.value.input.isEmpty() }
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.TRAY_CLEAR).assertDoesNotExist()

        // 입력줄은 기본으로 접혀 있다가 ⌨ 버튼으로 펴진다.
        rule.onNodeWithTag(ProofTags.INPUT).assertDoesNotExist()
        rule.openInput()
        rule.onNodeWithTag(ProofTags.INPUT).assertIsDisplayed()
        rule.onNodeWithTag(ProofTags.TYPE_TOGGLE).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.INPUT).assertDoesNotExist()

        rule.onNodeWithTag(ProofTags.DRAWER_HANDLE).performClick()
        rule.waitUntil(5_000) { state.value.drawer != null }
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.DRAWER_GRIP, useUnmergedTree = true)
            .performTouchInput { swipeDown(startY = centerY, endY = centerY + 700f, durationMillis = 400) }
        rule.waitUntil(5_000) { state.value.drawer == null }
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.DRAWER).assertDoesNotExist()
    }

    /**
     * `use` 카드: 키보드 없이 칩으로 값을 만들고, 적용하기 전에 바뀔 목표가 보인다.
     * 가짜 엔진은 `use` 를 모르므로 진짜 서버가 녹화한 응답(값 제시 시험장 1)으로 돌린다.
     */
    @Test
    fun useCardBuildsTheValueWithChips() {
        val engine = ScriptedEngine.forStages(listOf("inequality.1"))
        runBlocking { engine.start(worlds.contentVersion) }
        show("inequality.1", engine)
        rule.onNodeWithTag(ProofTags.WITNESS).assertDoesNotExist()

        rule.onNodeWithTag(ProofTags.tactic("use")).performScrollTo().performClick()
        rule.waitUntil(5_000) { state.value.using }
        rule.waitForIdle()
        // 목표 아래에 서버가 준 빈칸 식이 보이고, 입력줄(키보드)은 열리지 않는다.
        rule.onNodeWithTag(ProofTags.WITNESS).assertIsDisplayed()
        rule.onNodeWithTag(ProofTags.INPUT).assertDoesNotExist()
        rule.onNodeWithTag(ProofTags.USE_VALUE).assertIsDisplayed()

        // 칩은 서버가 보낸 목록 그대로이고, 엄지로 누를 만큼 크다.
        val witness = state.value.witness!!
        val min = GardenDimens.MinTouch
        for (chip in witness.vars + witness.nums + witness.ops.map { it.text }) {
            val node = rule.onNodeWithTag(ProofTags.useChip(chip)).fetchSemanticsNode()
            val size = with(rule.density) { node.size.width.toDp() to node.size.height.toDp() }
            assertTrue("칩 $chip 의 누를 자리가 $size", size.first >= min && size.second >= min)
        }

        rule.onNodeWithTag(ProofTags.useChip("b")).performClick()
        rule.waitUntil(5_000) { state.value.usePreview != null }
        rule.waitForIdle()
        assertEquals("use b", state.value.input)
        assertEquals("a + b = a + b", state.value.usePreview?.target)
        // 미리보기는 수가 아니다. 목표는 아직 그대로다.
        assertEquals("a ≤ a + b", state.value.goals.single().target)

        // ⌫ 로 지우면 빈칸으로 돌아가고, 다시 고를 수 있다.
        rule.onNodeWithTag(ProofTags.USE_BACK).performClick()
        rule.waitUntil(5_000) { state.value.input == "use ☐" }
        rule.onNodeWithTag(ProofTags.useChip("b")).performClick()
        rule.waitUntil(5_000) { state.value.usePreview != null }

        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.log == listOf("use b") }
        rule.waitForIdle()
        assertEquals("a + b = a + b", state.value.goals.single().target)
        rule.onNodeWithTag(ProofTags.WITNESS).assertDoesNotExist()

        rule.onNodeWithTag(ProofTags.tactic("rfl")).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.clear != null }
        assertEquals(1, state.value.clear?.stars)
    }

    /** 끝난 기준: 입문 5판과 씨앗 5판을 카드를 눌러서 끝낸다 */
    @Test
    fun finishesEverySeedStageByTappingCards() {
        for (id in firstStages) {
            show(id)
            for (line in stage(id).solution) {
                when {
                    line == "rfl" -> rule.onNodeWithTag(ProofTags.tactic("rfl")).performClick()
                    else -> {
                        val reverse = "←" in line
                        val name = line.substringAfter('[').substringBefore(']').removePrefix("← ")
                        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
                        tapCard(name)
                        if (reverse) rule.onNode(hasText("←") and isToggle).performClick()
                    }
                }
                rule.waitForIdle()
                assertEquals("$id: 조립대가 입력창에 찍은 줄", line, state.value.input)
                rule.onNodeWithTag(ProofTags.APPLY).performClick()
                rule.waitForIdle()
            }
            rule.onNodeWithTag(ProofTags.CLEAR).assertIsDisplayed()
            assertEquals(id, 1, state.value.clear?.stars)
            assertEquals(id, stage(id).solution, state.value.log)
        }
    }

    /** 플레이 피드백: 둔 수가 둘 이상이면 "모두 지우기"가 보이고, 두 번 눌러야 지워진다 */
    @Test
    fun clearsEveryMoveAfterTwoTaps() {
        show("seed.2") // a + 0 + 0 = a
        for (line in listOf("rw [add_zero]", "rw [add_zero]")) {
            rule.openInput()
            rule.onNodeWithTag(ProofTags.INPUT).performTextInput(line)
            rule.onNodeWithTag(ProofTags.RUN).performClick()
            rule.waitForIdle()
        }
        assertEquals(2, state.value.log.size)
        rule.onNodeWithTag(ProofTags.CLEAR_LOG, useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals("한 번만 눌러서는 지워지지 않는다", 2, state.value.log.size)
        rule.onNodeWithTag(ProofTags.CLEAR_LOG, useUnmergedTree = true).performClick()
        rule.waitUntil(5_000) { state.value.log.isEmpty() }
        assertEquals("a + 0 + 0 = a", state.value.goals.single().target)
    }

    /** 제한 모드: 위쪽에 이름표와 "0 / 3수" 가 뜨고, 기준 수에 깨면 클리어 화면이 ◆ 를 적는다. 보통 모드에는 둘 다 없다 */
    @Test
    fun restrictedModeShowsTheCountAndTheMark() {
        show("seed.5")
        rule.onNodeWithTag(ProofTags.RESTRICTED).assertDoesNotExist()

        show("seed.5", restricted = true)
        rule.onNodeWithTag(ProofTags.RESTRICTED).assertTextEquals("◆ 제한 모드")
        rule.onNodeWithTag(ProofTags.RESTRICTED_COUNT).assertTextEquals("0 / 3수")
        for ((i, line) in stage("seed.5").solution.withIndex()) {
            rule.openInput()
            rule.onNodeWithTag(ProofTags.INPUT).performTextInput(line)
            rule.onNodeWithTag(ProofTags.RUN).performClick()
            rule.waitForIdle()
            if (i == 0) rule.onNodeWithTag(ProofTags.RESTRICTED_COUNT).assertTextEquals("1 / 3수")
        }
        rule.onNodeWithTag(ProofTags.CLEAR).assertIsDisplayed()
        rule.onNodeWithTag("clear:restricted", useUnmergedTree = true).assertTextEquals("◆ 기준 수 달성")
    }

    /** 끝난 기준: 입문 5판과 씨앗 5판을 입력줄에 쳐서 끝낸다 */
    @Test
    fun finishesEverySeedStageByTyping() {
        for (id in firstStages) {
            show(id)
            for (line in stage(id).solution) {
                rule.openInput()
                rule.onNodeWithTag(ProofTags.INPUT).performTextInput(line)
                rule.onNodeWithTag(ProofTags.RUN).performClick()
                rule.waitForIdle()
            }
            rule.onNodeWithTag(ProofTags.CLEAR).assertIsDisplayed()
            assertEquals(id, stage(id).solution, state.value.log)
        }
    }

    /** 카드를 위로 끌어 조립대에 놓으면 슬롯이 채워진다 */
    @Test
    fun dragsACardOntoTheTray() {
        show("seed.4")
        val card = state.value.tabs.first { it.id == Hand.ALL }.cards.first { it.name == "add_zero" }
        val tray = rule.onNodeWithTag(ProofTags.TRAY).fetchSemanticsNode().boundsInRoot
        val from = rule.onNodeWithTag(ProofTags.card(card.key)).fetchSemanticsNode().boundsInRoot
        rule.onNodeWithTag(ProofTags.card(card.key)).performTouchInput {
            down(center)
            val steps = 12
            val dx = (tray.center.x - from.center.x) / steps
            val dy = (tray.center.y - from.center.y) / steps
            repeat(steps) { moveBy(Offset(dx, dy), 16) }
            up()
        }
        rule.waitForIdle()
        assertEquals("rw [add_zero]", state.value.input)
    }

    /** 입문 1판의 짚어 주는 안내: 읽는 걸음은 "다음"으로, 시키는 걸음은 그 단추를 누르면 넘어가고, 판을 깨면 사라진다 */
    @Test
    fun coachWalksThroughTheFirstStage() {
        coached = true
        show("intro.1")
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("목표", substring = true)
        rule.onNodeWithTag(ProofTags.COACH_NEXT, useUnmergedTree = true).performClick()
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("택틱", substring = true)
        // 막은 누르는 것을 막지 않는다. 밝힌 단추를 그대로 누른다.
        rule.onNodeWithTag(ProofTags.tactic("rfl")).performClick()
        rule.waitUntil(5_000) { state.value.draft.tactic == "rfl" || state.value.log.isNotEmpty() }
        if (state.value.clear == null) {
            rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("적용", substring = true)
            rule.onNodeWithTag(ProofTags.APPLY).performClick()
        }
        rule.waitUntil(5_000) { state.value.clear != null }
        rule.onNodeWithTag(ProofTags.COACH).assertDoesNotExist()
    }

    /** 조립대를 비우면 "적용" 걸음이 가리킬 단추가 없다. 안내가 "rfl 을 누르세요" 걸음으로 돌아간다 */
    @Test
    fun coachStepsBackWhenTheTrayIsCleared() {
        coached = true
        show("intro.1")
        rule.onNodeWithTag(ProofTags.COACH_NEXT, useUnmergedTree = true).performClick()
        rule.onNodeWithTag(ProofTags.tactic("rfl")).performClick()
        rule.waitUntil(5_000) { state.value.draft.tactic == "rfl" }
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("적용", substring = true)
        rule.onNodeWithTag(ProofTags.TRAY_CLEAR).performClick()
        rule.waitUntil(5_000) { state.value.draft.tactic == null }
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("택틱", substring = true)
    }

    /** 수를 둔 판에 다시 들어오면(이어 하기) 안내가 첫 걸음의 설명부터 다시 하지 않는다. 남은 일을 시키는 걸음에서 잇고, 없으면 나오지 않는다 */
    @Test
    fun coachPicksUpWhereAResumedStageIs() {
        // 앱에서는 판을 나갔다 들어오면 화면이 새로 만들어져 걸음이 처음부터다. 여기서는 수를 둔 뒤에 안내를 붙여 같은 상태를 만든다.
        show("intro.2") // h : a = b ⊢ a + c = b + c
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("h")
        rule.waitUntil(5_000) { state.value.input == "rw [h]" }
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.log.size == 1 }
        coached = true
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("양변이 일치합니다", substring = true)

        // 입문 3판은 첫 바꿔 쓰기까지만 짚는다. 그 수를 이미 두었으면 안내가 없다.
        coached = false
        show("intro.3") // h1 : a = b, h2 : b = c ⊢ a = c
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("h1")
        rule.waitUntil(5_000) { state.value.input == "rw [h1]" }
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.log.size == 1 }
        coached = true
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.COACH).assertDoesNotExist()
    }

    /** 입문 4판: 안내가 ← 까지 짚어 주고, 거꾸로 바꿔 쓴 뒤에는 "나머지는 배운 대로"라고 말하고 물러난다 */
    @Test
    fun coachTeachesTheReverseArrowThenLetsGo() {
        coached = true
        show("intro.4") // h1 : a = b, h2 : a = c ⊢ b = c
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("거꾸로", substring = true)
        rule.onNodeWithTag(ProofTags.COACH_NEXT, useUnmergedTree = true).performClick()
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("h1")
        rule.waitUntil(5_000) { state.value.input == "rw [h1]" }
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("←", substring = true)
        rule.onNode(hasText("←") and isToggle).performClick()
        rule.waitUntil(5_000) { state.value.input == "rw [← h1]" }
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.log.size == 1 }
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains("배운 대로", substring = true)
        rule.onNodeWithTag(ProofTags.COACH_NEXT, useUnmergedTree = true).performClick()
        rule.onNodeWithTag(ProofTags.COACH).assertDoesNotExist()
    }

    /** 틀린 수는 목표를 그대로 두고 이유 한 문장을 보여 준다. 되돌리기와 힌트도 버튼으로 된다 */
    @Test
    fun showsWhyAMoveFailed() {
        show("seed.4")
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("add_zero")
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.onNodeWithText("목표에 □ + 0 모양이 없습니다", substring = true).assertIsDisplayed()
        assertEquals("a + 1 = succ a", state.value.goals.single().target)

        rule.onNodeWithContentDescription("힌트").performClick()
        // 힌트를 처음 보려 하면 별이 빠진다는 안내가 먼저 한 번 뜬다. 그때는 한 번 더 누른다.
        rule.waitForIdle()
        if (state.value.hintLevel == 0) rule.onNodeWithContentDescription("힌트").performClick()
        // 버튼 글자와 힌트 띠의 문장이 둘 다 "힌트 1/3" 으로 시작하므로 버튼은 정확히, 문장은 상태와 띠로 본다.
        rule.onNodeWithText("힌트 1/3").assertIsDisplayed()
        assertTrue(state.value.hintText?.startsWith("힌트 1/3 · ") == true)
        rule.onNodeWithTag(ProofTags.HINT_STRIP).assertIsDisplayed()
        // 되돌리기는 조립대에 있다. 둔 수가 없으면 흐리고 눌리지 않는다.
        rule.onNodeWithTag(ProofTags.UNDO).assertIsDisplayed().assertIsNotEnabled()

        // 한 수 두면 되돌리기가 켜지고, 본 힌트는 그대로 남는다.
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("one_eq_succ_zero")
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.log.size == 1 }
        rule.onNodeWithTag(ProofTags.HINT_STRIP).assertIsDisplayed()
        // 적용을 누른 직후의 되돌리기는 받지 않는다(적용 연타가 되돌리기에 맞는 것을 막는다). 잠깐 기다린다.
        Thread.sleep(700)
        rule.onNodeWithTag(ProofTags.UNDO).assertIsEnabled().performClick()
        rule.waitUntil(5_000) { state.value.log.isEmpty() }
        rule.onNodeWithTag(ProofTags.HINT_STRIP).assertIsDisplayed()
    }

    /** 끝난 기준: 누를 수 있는 것은 모두 44dp 이상, 글자는 모두 13sp 이상 */
    @Test
    fun touchTargetsAndTextMeetTheMinimums() {
        val checks = listOf<Pair<String, () -> Unit>>(
            "seed.1" to {},
            "intro.2" to {
                rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
                tapCard("h")
            },
            "add.4" to {
                // 맞는 자리가 두 곳: 자리 단추가 나온다.
                rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
                tapCard("two_eq_succ_one")
            },
            "seed.5" to {
                // 카드를 길게 눌러 카드 사전을 연다.
                val card = state.value.tabs.first { it.id == Hand.ALL }.cards.first { it.name == "add_zero" }
                rule.onNodeWithTag(ProofTags.card(card.key)).performTouchInput { longClick(durationMillis = 1_000) }
            },
            "seed.4" to {
                // 틀린 수를 두어 펼칠 수 있는 오류 메시지를 띄운다.
                rule.onNodeWithTag(ProofTags.tactic("rfl")).performClick()
                rule.onNodeWithTag(ProofTags.APPLY).performClick()
                rule.onNodeWithTag(ProofTags.MESSAGE).performClick()
            },
            "seed.3" to {
                rule.onNodeWithTag(ProofTags.tab(Hand.ALL)).performClick()
                rule.openInput()
                rule.onNodeWithTag(ProofTags.INPUT).performTextInput("rw [ad")
            },
            "add.1" to { rule.onNodeWithTag(ProofTags.tactic("induction")).performClick() },
            "intro.1" to {
                rule.openInput()
                rule.onNodeWithTag(ProofTags.INPUT).performTextInput("rfl")
                rule.onNodeWithTag(ProofTags.RUN).performClick()
            },
        )
        var targets = 0
        var texts = 0
        for ((id, arrange) in checks) {
            show(id)
            arrange()
            rule.waitForIdle()
            val min = with(rule.density) { GardenDimens.MinTouch.toPx() } - 0.5f
            for (node in rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()) {
                val label = node.config.getOrNull(SemanticsProperties.TestTag)
                    ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
                    ?: node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
                assertTrue("$id: 터치 영역이 44dp 보다 작음: $label ${node.size}", node.size.width >= min && node.size.height >= min)
                targets++
            }
            for (node in rule.onAllNodes(hasTextLayout, useUnmergedTree = true).fetchSemanticsNodes()) {
                val results = ArrayList<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                val layout = results.firstOrNull() ?: continue
                val size = layout.layoutInput.style.fontSize
                assertTrue("$id: 글자가 13sp 보다 작음: \"${layout.layoutInput.text}\" $size", size.isSp && size >= GardenDimens.MinText)
                texts++
            }
        }
        assertTrue("본 터치 영역이 너무 적음: $targets", targets > 60)
        assertTrue("본 글자가 너무 적음: $texts", texts > 100)
        assertEquals(44.dp, GardenDimens.MinTouch)
        assertEquals(13.sp, GardenDimens.MinText)
        assertNotNull(state.value.clear)
    }

    /** 기본 탭은 "이 월드"다 */
    @Test
    fun theDefaultTabIsThisWorld() {
        show("seed.5")
        rule.onNodeWithTag(ProofTags.tab(Hand.HERE)).assertIsDisplayed()
        assertEquals(Hand.HERE, state.value.currentTab?.id)
    }

    /** 맞는 자리가 여러 곳이면 자리 단추로 한 곳을 고르고, 입력창에는 nth_rw 가 찍힌다 */
    @Test
    fun picksOnePlaceWithNthRw() {
        show("add.4")
        rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
        tapCard("two_eq_succ_one")
        rule.waitForIdle()
        rule.onNodeWithTag(ProofTags.place(1)).performClick()
        rule.waitForIdle()
        assertEquals("nth_rw 2 [two_eq_succ_one]", state.value.input)
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitForIdle()
        assertEquals("2 + succ 1 = 4", state.value.goals.single().target)
    }

    /** 카드와 택틱 버튼을 길게 누르면 카드 사전이 열린다. 고정은 그 시트에서 한다 */
    @Test
    fun longPressOpensTheCardPage() {
        show("seed.5")
        val card = state.value.tabs.first { it.id == Hand.ALL }.cards.first { it.name == "add_zero" }
        rule.onNodeWithTag(ProofTags.card(card.key)).performTouchInput { longClick(durationMillis = 1_000) }
        rule.onNodeWithTag(ProofTags.CARD_PAGE).assertIsDisplayed()
        rule.onNodeWithText("규칙 카드 · 증명하지 않고 받는 정의").assertIsDisplayed()
        rule.onNodeWithText("예시").assertIsDisplayed()
        rule.onNodeWithText("고정하기").performClick()
        rule.waitForIdle()
        assertTrue(card.key in state.value.pinned)
        rule.onNodeWithTag(ProofTags.CARD_PAGE).assertDoesNotExist()

        rule.onNodeWithTag(ProofTags.tactic("rw")).performTouchInput { longClick() }
        rule.onNodeWithText("택틱 카드").assertIsDisplayed()
    }

    /** 방향 토글의 ← 는 기호 키의 ← 와 글자가 같아서 역할로 가린다. */
    private val isToggle = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private val hasTextLayout = SemanticsMatcher("has text layout") {
        it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null
    }

    /**
     * 함의 숲: 화살표 가정을 탭하면 apply 의 슬롯에 올라가고, 대상 토글로 가정에 댄다(`apply h1 at h`).
     * exact 는 단추를 누르고 가정을 슬롯에 넣는다. 응답은 진짜 서버의 녹화본이다.
     */
    @Test
    fun forestMovesAssembleWithCards() {
        show("implication.6") // h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : a = 0 ⊢ c = 0
        for (name in listOf("exact", "intro", "apply")) rule.onNodeWithTag(ProofTags.tactic(name)).assertExists()

        for ((move, arrow) in listOf(1 to "h1", 2 to "h2")) {
            tapCard(arrow)
            rule.waitUntil(5_000) { state.value.input == "apply $arrow" }
            // 대상 토글: 목표와, 슬롯에 넣은 가정을 뺀 나머지 가정.
            rule.onNode(hasText("h") and isToggle).performClick()
            rule.waitUntil(5_000) { state.value.input == "apply $arrow at h" }
            rule.onNodeWithTag(ProofTags.APPLY).performClick()
            rule.waitUntil(5_000) { state.value.log.size == move && !state.value.busy }
            rule.waitForIdle()
        }
        assertEquals("c = 0", state.value.goals.single().hyps.first { it.name == "h" }.type)

        rule.onNodeWithTag(ProofTags.tactic("exact")).performScrollTo().performClick()
        rule.waitUntil(5_000) { state.value.input == "exact ☐" }
        tapCard("h")
        rule.waitUntil(5_000) { state.value.input == "exact h" }
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.clear != null }
        assertEquals(1, state.value.clear!!.stars)
        assertEquals(listOf("apply h1 at h", "apply h2 at h", "exact h"), state.value.log)
    }

    /**
     * 칠판의 가정 칩을 누르면 손패에서 그 가정 카드를 누른 것과 같다: 화살표 가정은 apply 에, exact 를 고른 뒤에는 그 슬롯에 오른다.
     */
    @Test
    fun tappingAHypOnTheBoardPutsItsCard() {
        show("implication.6") // h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : a = 0 ⊢ c = 0
        for (arrow in listOf("h1", "h2")) {
            tapCard(arrow)
            rule.waitUntil(5_000) { state.value.input == "apply $arrow" }
            val fromCard = state.value.draft
            rule.onNodeWithTag(ProofTags.TRAY_CLEAR).performClick()
            rule.waitUntil(5_000) { !state.value.input.startsWith("apply") }
            rule.onNodeWithTag(ProofTags.hyp(arrow)).performClick()
            rule.waitUntil(5_000) { state.value.input == "apply $arrow" }
            assertEquals(fromCard, state.value.draft)
        }
        rule.onNodeWithTag(ProofTags.tactic("exact")).performScrollTo().performClick()
        rule.waitUntil(5_000) { state.value.input == "exact ☐" }
        rule.onNodeWithTag(ProofTags.hyp("h")).performClick()
        rule.waitUntil(5_000) { state.value.input == "exact h" }

        show("intro.2") // h : a = b ⊢ a + c = b + c
        rule.onNodeWithTag(ProofTags.hyp("h")).performClick()
        rule.waitUntil(5_000) { state.value.input == "rw [h]" }
    }

    /**
     * 목표가 갈라지면 남은 목표의 탭을 눌러 그 목표를 보기만 할 수 있다. 지금 목표의 탭을 누르거나 수를 두면 돌아온다.
     * 수는 보고 있던 목표가 아니라 지금 목표에 놓인다.
     */
    @Test
    fun tappingAGoalTabShowsThatGoal() {
        show("and.3") // hp : P, hq : Q ⊢ P ∧ Q
        fun run(line: String) {
            rule.openInput()
            rule.onNodeWithTag(ProofTags.INPUT).performTextInput(line)
            rule.onNodeWithTag(ProofTags.RUN).performClick()
            rule.waitForIdle()
        }
        run("constructor")
        rule.waitUntil(5_000) { state.value.goals.size == 2 }
        val (first, second) = state.value.goals.map { it.target }
        rule.onNodeWithTag(ProofTags.GOAL).assertTextContains(first, substring = true)
        rule.onNodeWithTag(ProofTags.GOAL_VIEWING).assertDoesNotExist()

        rule.onNodeWithTag(ProofTags.goalTab(2)).performScrollTo().performClick()
        rule.onNodeWithTag(ProofTags.GOAL).assertTextContains(second, substring = true)
        rule.onNodeWithTag(ProofTags.GOAL_VIEWING).assertExists()
        rule.onNodeWithTag(ProofTags.goalTab(1)).performScrollTo().performClick()
        rule.onNodeWithTag(ProofTags.GOAL).assertTextContains(first, substring = true)
        rule.onNodeWithTag(ProofTags.GOAL_VIEWING).assertDoesNotExist()

        rule.onNodeWithTag(ProofTags.goalTab(2)).performScrollTo().performClick()
        rule.onNodeWithTag(ProofTags.GOAL_VIEWING).assertExists()
        run("exact hp")
        rule.waitUntil(5_000) { state.value.goals.size == 1 }
        assertEquals(second, state.value.goals.single().target)
        rule.onNodeWithTag(ProofTags.GOAL).assertTextContains(second, substring = true)
        rule.onNodeWithTag(ProofTags.GOAL_VIEWING).assertDoesNotExist()
    }

    /**
     * 택틱 줄은 단추가 많으면 가로로 밀린다. 어느 판이든, 그 판에서 처음 생긴 단추는 판을 열었을 때 화면 안에 다 보인다
     * (함의 숲 5번의 `apply` 와 값 제시 시험장 1번의 `use` 가 줄 끝이라 화면 밖에 있었다).
     */
    @Test
    fun newTacticButtonsAreOnScreenWhenAStageOpens() {
        var checked = 0
        for (stage in worlds.stages) {
            val fresh = newTacticsOf(worlds, stage)
            if (fresh.isEmpty()) continue
            show(stage.id)
            rule.waitForIdle()
            val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
            for (button in state.value.tactics.filter { it.name in fresh }) {
                val bounds = rule.onNodeWithTag(ProofTags.tactic(button.name)).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue("${stage.id} 의 ${button.name}: ${bounds.left}..${bounds.right} (화면 폭 $screen)", bounds.left >= 0f && bounds.right <= screen + 0.5f)
                checked++
            }
        }
        // rfl, rw, induction, exact, intro, apply, contradiction, cases, use, left, right, obtain, have, constructor, set.
        assertEquals(15, checked)
    }

    /** 가정을 바꿔 쓰는 대상 토글은 `rw … at` 을 배운 판(함의 숲 2)부터 나온다 */
    @Test
    fun rewriteTargetToggleAppearsWithAt() {
        show("intro.2") // h : a = b ⊢ a + c = b + c
        tapCard("h")
        rule.waitUntil(5_000) { state.value.input == "rw [h]" }
        rule.waitForIdle()
        rule.onNode(hasText("h") and isToggle).assertDoesNotExist()

        show("implication.2") // h : a + 0 = b ⊢ a = b
        tapCard("add_zero")
        rule.waitUntil(5_000) { state.value.input == "rw [add_zero]" }
        rule.onNode(hasText("h") and isToggle).performClick()
        rule.waitUntil(5_000) { state.value.input == "rw [add_zero] at h" }
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { state.value.log.size == 1 }
        assertEquals("a = b", state.value.goals.single().hyps.first { it.name == "h" }.type)
    }
}
