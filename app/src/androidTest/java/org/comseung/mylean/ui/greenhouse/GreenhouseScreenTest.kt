package org.comseung.mylean.ui.greenhouse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.ui.EngineKind
import org.comseung.mylean.ui.GardenContainer
import org.comseung.mylean.ui.SavedProgress
import org.comseung.mylean.ui.inventory.InventoryTags
import org.comseung.mylean.ui.proof.GreenhouseProofRoute
import org.comseung.mylean.ui.proof.ProofTags
import org.comseung.mylean.ui.proof.loadTestWorlds
import org.comseung.mylean.ui.proof.openInput
import androidx.compose.ui.test.assertIsSelected
import org.comseung.mylean.core.model.CardOp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 온실의 화면을 실제로 눌러 본다: 칩으로 식을 적고, 추측으로 저장하고, 증명 화면에서 다 풀어 카드로 만들고, 지운다.
 * 엔진은 가짜다(등식만 읽는다). 진짜 Lean 의 판정은 `:core:game` 의 GreenhouseTest 와 NativeEngineDeviceTest 의 13번 녹화가 본다.
 */
class GreenhouseScreenTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val worlds: Worlds = loadTestWorlds()

    private fun record(id: String): StageRecord {
        val stage = worlds.stages.first { it.id == id }
        return StageRecord(id, stage.par, false, stage.solution, worlds.contentVersion, 10)
    }

    private fun container(through: Set<String>): GardenContainer = runBlocking {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        for (stage in worlds.stages) if (stage.world in through && stage.id != "add.c1") store.recordClear(record(stage.id))
        GardenContainer(
            worlds = worlds,
            engines = EngineKind.entries.associateWith { engine },
            appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            store = store,
            initial = SavedProgress.load(store),
            name = "greenhouse-test",
        )
    }

    private fun show(container: GardenContainer) {
        rule.setContent {
            var proving by remember { mutableStateOf<Long?>(null) }
            GardenTheme {
                val id = proving
                if (id == null) GreenhouseScreen(container, onProve = { proving = it })
                else GreenhouseProofRoute(container, id, onBack = { proving = null })
            }
        }
    }

    /** 식 칸은 글자를 치는 동안 300ms 를 기다렸다가 엔진에 묻는다. 테스트의 시계를 그만큼 밀어 준다. */
    private fun waitForTag(tag: String) {
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitUntil(10_000) { rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun beforeTheAdditionBossTheGreenhouseSaysHowItOpens() {
        show(container(setOf("intro", "seed")))
        rule.onNodeWithTag(GreenhouseTags.LOCKED).assertIsDisplayed()
        assertTrue(rule.onAllNodesWithTag(GreenhouseTags.NEW).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theIffChipIsShownLockedAndSaysWhereItOpens() {
        show(container(setOf("intro", "seed", "add")))
        rule.onNodeWithTag(GreenhouseTags.EMPTY_SLOT).performScrollTo().performClick()
        // 그리고 13번을 깨기 전에도 ↔ 칩이 보인다. 누르면 식에 붙지 않고 어디서 열리는지 알려 준다.
        rule.onNodeWithTag(GreenhouseTags.chip("↔")).performScrollTo().performClick()
        rule.onNodeWithTag(GreenhouseTags.LOCKED_NOTE).performScrollTo().assertTextContains("13번 판을 깨면", substring = true)
        rule.onNodeWithTag(GreenhouseTags.STATEMENT).performScrollTo().assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        // 열린 칩을 누르면 안내는 사라진다.
        rule.onNodeWithTag(GreenhouseTags.chip("a")).performScrollTo().performClick()
        assertTrue(rule.onAllNodesWithTag(GreenhouseTags.LOCKED_NOTE).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun eachLetterCanBeGivenAnotherSortOnceThatWorldIsCleared() {
        // 덧셈까지만 깬 사람에게는 종류 줄이 없다.
        show(container(setOf("intro", "seed", "add")))
        rule.onNodeWithTag(GreenhouseTags.EMPTY_SLOT).performScrollTo().performClick()
        rule.onNodeWithTag(GreenhouseTags.chip("a")).performScrollTo().performClick()
        assertTrue(rule.onAllNodesWithTag(GreenhouseTags.sort("a")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aLetterTurnsIntoAGroupElement() {
        show(container(worlds.worlds.map { it.id }.toSet()))
        rule.onNodeWithTag(GreenhouseTags.EMPTY_SLOT).performScrollTo().performClick()
        for (chip in listOf("a", "*", "1", "=", "a")) rule.onNodeWithTag(GreenhouseTags.chip(chip)).performScrollTo().performClick()
        // 처음은 자연수다. 눌러서 군으로 바꾼다.
        rule.onNodeWithTag(GreenhouseTags.sort("a")).performScrollTo().assertTextContains("자연수", substring = true).performClick()
        rule.onNodeWithTag(GreenhouseTags.sortOption("a", "group")).performClick()
        rule.onNodeWithTag(GreenhouseTags.sort("a")).performScrollTo().assertTextContains("군", substring = true)
        // P 칩은 명제로 시작한다.
        rule.onNodeWithTag(GreenhouseTags.chip("∧")).performScrollTo().performClick()
        rule.onNodeWithTag(GreenhouseTags.chip("P")).performScrollTo().performClick()
        rule.onNodeWithTag(GreenhouseTags.sort("P")).performScrollTo().assertTextContains("명제", substring = true)
    }

    @Test
    fun aStatementWrittenWithChipsIsProvedIntoACardAndDeleted() {
        val container = container(setOf("intro", "seed", "add"))
        show(container)
        rule.onNodeWithTag(GreenhouseTags.COUNT).assertTextContains("0 / 100", substring = true)
        // 정리가 없을 때는 첫 카드의 빈 자리가 있고, 그것을 눌러도 식 적는 화면이 열린다.
        rule.onNodeWithTag(GreenhouseTags.EMPTY_SLOT).performScrollTo().performClick()

        // "증명하러 가기"는 스크롤 밖 화면 아래에 고정되어 있어 내리지 않아도 보인다.
        rule.onNodeWithTag(GreenhouseTags.PROVE).assertIsDisplayed().assertIsNotEnabled()
        // 반쯤 적은 식은 식이 아니다. 단추가 눌리지 않는다.
        for (chip in listOf("a", "+", "b", "=")) rule.onNodeWithTag(GreenhouseTags.chip(chip)).performScrollTo().performClick()
        waitForTag(GreenhouseTags.PROBLEM)
        rule.onNodeWithTag(GreenhouseTags.PROVE).assertIsDisplayed().assertIsNotEnabled().performClick()
        assertTrue(container.saved.customTheorems.isEmpty())

        // ⌫ 는 마지막 조각을 뗀다. 다시 붙여 끝까지 적으면 카드가 미리 보인다.
        rule.onNodeWithTag(GreenhouseTags.BACKSPACE).performScrollTo().performClick()
        for (chip in listOf("=", "b", "+", "a")) rule.onNodeWithTag(GreenhouseTags.chip(chip)).performScrollTo().performClick()
        rule.onNodeWithTag(GreenhouseTags.STATEMENT).performScrollTo().assertTextContains("a + b = b + a")
        rule.onNodeWithTag(GreenhouseTags.NAME).performScrollTo().performTextInput("my swap")
        waitForTag(GreenhouseTags.PREVIEW)
        rule.onNodeWithTag(GreenhouseTags.PROVE).assertIsDisplayed().assertIsEnabled().performClick()

        // 추측으로 저장되고 증명 화면이 열린다.
        waitForTag(ProofTags.HAND)
        val guess = container.saved.customTheorems.single()
        assertEquals("my_swap", guess.name)
        assertEquals(CustomStatus.CONJECTURE, guess.status)

        rule.openInput()
        rule.onNodeWithTag(ProofTags.INPUT).performTextInput("rw [add_comm]")
        rule.onNodeWithTag(ProofTags.RUN).performClick()
        rule.waitForIdle()
        if (rule.onAllNodesWithTag(ProofTags.CUSTOM_CLEAR).fetchSemanticsNodes().isEmpty()) {
            rule.openInput()
            rule.onNodeWithTag(ProofTags.INPUT).performTextInput("rfl")
            rule.onNodeWithTag(ProofTags.RUN).performClick()
        }
        waitForTag(ProofTags.CUSTOM_CLEAR)
        rule.waitUntil(10_000) { container.saved.customTheorems.single().proved }
        rule.onNodeWithTag(ProofTags.CUSTOM_CLEAR_BACK).performScrollTo().performClick()

        // 목록에 카드로 놓이고, 손패에 드는 카드가 됐다.
        rule.onNodeWithTag(GreenhouseTags.COUNT).assertTextContains("1 / 100", substring = true)
        assertTrue(container.progress.customCards.any { it.card.name == "my_swap" })
        rule.onNodeWithTag(GreenhouseTags.theorem("my_swap")).performClick()
        waitForTag(InventoryTags.SHEET_SECONDARY)
        // 카테고리: 식에서 읽은 add 가 골라져 있고, 다른 것을 누르면 바로 바뀌어 손패의 그 연산 탭으로 옮겨 간다.
        rule.onNodeWithTag(GreenhouseTags.category("add")).performScrollTo().assertIsSelected()
        rule.onNodeWithTag(GreenhouseTags.category("mul")).performScrollTo().performClick()
        rule.waitUntil(10_000) { container.saved.customTheorems.single().category == CardOp.MUL }
        rule.waitUntil(10_000) { container.progress.customCards.single().card.op == "mul" }
        rule.onNodeWithTag(GreenhouseTags.category("mul")).assertIsSelected()
        // 지우기는 두 번 눌러야 한다.
        rule.onNodeWithTag(InventoryTags.SHEET_SECONDARY).performClick()
        assertEquals(1, container.saved.customTheorems.size)
        rule.onNodeWithTag(InventoryTags.SHEET_SECONDARY).performClick()
        rule.waitUntil(10_000) { container.saved.customTheorems.isEmpty() }
    }
}
