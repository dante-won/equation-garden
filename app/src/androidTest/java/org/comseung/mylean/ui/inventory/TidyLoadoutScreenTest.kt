package org.comseung.mylean.ui.inventory

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.game.Tidy
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.ui.proof.ProofScreen
import org.comseung.mylean.ui.proof.ProofTags
import org.comseung.mylean.ui.proof.SessionActions
import org.comseung.mylean.ui.proof.loadTestWorlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/**
 * 「정돈」 슬롯 장착(10단계)을 실제로 눌러 본다: 인벤토리 탭의 「정돈」 단추, 장착 화면, 증명 화면의 「정돈」 단추.
 * 증명 화면은 가짜 엔진에 잇는다. 진짜 Lean 의 판정은 RealServerTest 와 기기 확인에서 본다.
 */
class TidyLoadoutScreenTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val worlds: Worlds = loadTestWorlds()

    private fun record(id: String): StageRecord {
        val stage = worlds.stages.first { it.id == id }
        return StageRecord(id, stage.par, false, stage.solution, worlds.contentVersion, 10)
    }

    /** 덧셈 보스 뒤에 오는 월드. 이 테스트의 진행 상태에는 넣지 않는다. */
    private val LATER = setOf("mul", "pow", "implication")

    /** 덧셈 보스까지 깬 진행 상태. 슬롯 3칸. */
    private val afterBoss = Progress.compute(worlds, worlds.stages.filter { it.id != "add.c1" && it.world !in LATER }.map { record(it.id) })
    private val beforeBoss = Progress.compute(worlds, worlds.stages.filter { it.id != "add.c1" && it.id != "add.9" && it.world !in LATER }.map { record(it.id) })

    private var saved: List<CardId> = emptyList()

    private fun showInventory(progress: Progress) {
        rule.setContent {
            var loadout by remember { mutableStateOf(saved) }
            GardenTheme {
                InventoryScreen(
                    worlds = worlds,
                    progress = progress,
                    customTheorems = emptyList(),
                    onReplay = {},
                    loadout = loadout,
                    onSetLoadout = {
                        loadout = it
                        saved = it
                    },
                )
            }
        }
    }

    private fun tapCandidate(name: String) {
        val tag = TidyTags.candidate("MyNat.$name")
        // 장착 화면의 목록은 unmerged tree 에서 찾고, 화면 밖 후보까지 스크롤한다.
        rule.onNodeWithTag(TidyTags.LIST, useUnmergedTree = true).performScrollToNode(hasTestTag(tag))
        rule.onNodeWithTag(tag).performClick()
    }

    @Test
    fun theTidyButtonIsHiddenUntilTheSlotsAreEarned() {
        showInventory(beforeBoss)
        rule.onNodeWithTag(TidyTags.OPEN).assertDoesNotExist()
    }

    @Test
    fun equipsThreeCardsAndStopsWhenFull() {
        showInventory(afterBoss)
        rule.onNodeWithTag(TidyTags.OPEN).assertTextContains("0/3", substring = true).performClick()
        rule.onNodeWithTag(TidyTags.SCREEN).assertIsDisplayed()

        for (name in listOf("add_comm", "add_assoc", "add_left_comm")) tapCandidate(name)
        assertEquals(listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm"), saved)

        // 가득 찼으면 더 끼워지지 않고 안내가 뜬다.
        tapCandidate("add_right_comm")
        assertEquals(3, saved.size)
        rule.onNodeWithTag(TidyTags.LIST, useUnmergedTree = true).performScrollToNode(hasTestTag(TidyTags.PREVIEW))
        rule.onNodeWithTag(TidyTags.PREVIEW, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag(TidyTags.NOTICE, useUnmergedTree = true).assertIsDisplayed()

        // 슬롯을 누르면 빠지고 뒤의 카드가 당겨진다.
        rule.onNodeWithTag(TidyTags.slot(0)).performClick()
        assertEquals(listOf("MyNat.add_assoc", "MyNat.add_left_comm"), saved)

        rule.onNodeWithTag(TidyTags.BACK).performClick()
        rule.onNodeWithTag(TidyTags.SCREEN).assertDoesNotExist()
        rule.onNodeWithTag(TidyTags.OPEN).assertTextContains("2/3", substring = true)
    }

    /** 묶음 줄: 한 번 누르면 세 장이 슬롯 3칸에 들어가고, 다시 누르면 빠진다. 원리의 전후 예시도 이 화면에 있다. */
    @Test
    fun aBundleEquipsThreeCardsWithOneTap() {
        showInventory(afterBoss)
        rule.onNodeWithTag(TidyTags.OPEN).performClick()
        rule.onNodeWithTag(TidyTags.EXAMPLE, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("더 바꿀 곳이 없을 때까지", substring = true, useUnmergedTree = true).assertIsDisplayed()
        // 연습 판의 안내가 연 화면이 아니면 맨 위의 안내 말은 없다.
        rule.onNodeWithTag(TidyTags.COACH, useUnmergedTree = true).assertDoesNotExist()
        val row = TidyTags.bundle(Tidy.ADD_BUNDLE)
        rule.onNodeWithTag(TidyTags.LIST, useUnmergedTree = true).performScrollToNode(hasTestTag(row))
        rule.onNodeWithTag(row).assertTextContains("덧셈 자리 맞추기").performClick()
        assertEquals(listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm"), saved)
        // 곱셈 카드는 아직 없어서 곱셈 묶음은 없다.
        rule.onNodeWithTag(TidyTags.bundle("mul")).assertDoesNotExist()
        rule.onNodeWithTag(row).performClick()
        assertEquals(emptyList<CardId>(), saved)
    }

    @Test
    fun theTidyCardBackOpensTheLoadout() {
        showInventory(afterBoss)
        rule.onNodeWithTag(InventoryTags.group(org.comseung.mylean.core.game.Inventory.TACTICS)).performScrollTo().performClick()
        rule.onNodeWithTag(InventoryTags.card(Tidy.ID)).performClick()
        rule.onNodeWithTag(InventoryTags.TIDY_EQUIP).performClick()
        rule.onNodeWithTag(TidyTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun theProofScreenTidyButtonClearsTheBoss() {
        val stage = worlds.stages.first { it.id == "add.9" }
        val hand = Hand.cardsFor(stage, afterBoss)
        val loadout = listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm")
        val session = ProofSession(RewritingEngine(worlds), worlds, stage, hand, tidy = Tidy.forStage(stage, hand, afterBoss, loadout))
        rule.setContent {
            val scope = rememberCoroutineScope()
            val actions = remember(session) { SessionActions(session, scope).also { it.restart() } }
            val ui by session.state.collectAsState()
            GardenTheme { ProofScreen(ui, actions, onBack = {}, onNext = {}, worlds = worlds) }
        }
        rule.waitUntil(5_000) { !session.state.value.loading }

        rule.onNodeWithTag(ProofTags.tactic(Tidy.ID)).performScrollTo().performClick()
        rule.waitUntil(5_000) { session.state.value.input == "simp only [add_comm, add_assoc, add_left_comm]" }
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { session.state.value.clear != null }
        assertNotNull(session.state.value.clear)
        assertEquals(1, session.state.value.clear!!.moves)
    }
}
