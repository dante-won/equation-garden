package org.comseung.mylean.ui.proof

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.game.Tidy
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.ui.inventory.TidyLoadoutScreen
import org.comseung.mylean.ui.inventory.TidyTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * 덧셈 보스 뒤의 연습 판(`add.tidy`)의 짚어 주는 안내: 칠판 설명, 「정돈」 장착 화면을 열어 묶음 끼우기,
 * 돌아와 「정돈」 단추, 적용. 증명 화면은 가짜 엔진에 잇는다.
 *
 * 화면을 잇는 방식은 [ProofRoute] 와 같다: 장착 화면이 열려 있는 동안에는 열 때의 장착을 붙들고,
 * 닫으면 판을 새 장착으로 다시 연다. 증명 화면 자체는 그대로 있어서 안내의 걸음이 이어진다.
 */
class TidyPracticeCoachTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val worlds: Worlds = loadTestWorlds()
    private val stage = worlds.stages.first { it.id == Coach.TIDY_PRACTICE }
    private val bundle = listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm")

    private fun record(id: String): StageRecord {
        val stage = worlds.stages.first { it.id == id }
        return StageRecord(id, stage.par, false, stage.solution, worlds.contentVersion, 10)
    }

    /** 덧셈 보스까지 깼고 연습 판은 아직이다. 슬롯 3칸. */
    private val afterBoss = Progress.compute(
        worlds,
        worlds.stages
            .filter { it.world in setOf("intro", "seed", "add") && it.kind != StageKind.CHALLENGE && it.id != stage.id }
            .map { record(it.id) },
    )

    private var saved: List<CardId> = emptyList()
    private lateinit var session: ProofSession

    private fun show(initial: List<CardId>) {
        saved = initial
        rule.setContent {
            var loadout by remember { mutableStateOf(initial) }
            var held by remember { mutableStateOf<List<CardId>?>(null) }
            val used = held ?: loadout
            val scope = rememberCoroutineScope()
            val current = remember(used) {
                val hand = Hand.cardsFor(stage, afterBoss)
                ProofSession(RewritingEngine(worlds), worlds, stage, hand, tidy = Tidy.forStage(stage, hand, afterBoss, used)).also { session = it }
            }
            val actions = remember(current) { SessionActions(current, scope).also { it.restart() } }
            val ui by current.state.collectAsState()
            GardenTheme {
                Box(Modifier.fillMaxSize()) {
                    ProofScreen(
                        ui, actions, onBack = {}, onNext = {}, worlds = worlds,
                        coach = Coach.stepsFor(stage.id),
                        onCoachAction = { if (it == Coach.OPEN_TIDY) held = loadout },
                    )
                    if (held != null) {
                        TidyLoadoutScreen(
                            worlds = worlds,
                            progress = afterBoss,
                            loadout = loadout,
                            onSetLoadout = {
                                loadout = it
                                saved = it
                            },
                            onClose = { held = null },
                            coachBundle = Tidy.ADD_BUNDLE,
                        )
                    }
                }
            }
        }
        rule.waitUntil(5_000) { !session.state.value.loading }
    }

    private fun coachSays(part: String) {
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasTestTag(ProofTags.COACH_TEXT), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag(ProofTags.COACH_TEXT, useUnmergedTree = true).assertTextContains(part, substring = true)
    }

    @Test
    fun theCoachOpensTheLoadoutAndTheBundleFinishesInOneMove() {
        show(emptyList())
        assertEquals(3, afterBoss.tidySlots)
        // (a) 방금 손으로 푼 식이다.
        coachSays("6수")
        rule.onNodeWithTag(ProofTags.COACH_NEXT, useUnmergedTree = true).performClick()
        // (b) 세 장이 아직 없다: 말풍선의 단추가 장착 화면을 이 판 위에 연다.
        coachSays("묶음")
        rule.onNodeWithTag(ProofTags.COACH_ACTION, useUnmergedTree = true).performClick()
        rule.onNodeWithTag(TidyTags.SCREEN).assertIsDisplayed()
        rule.onNodeWithTag(TidyTags.COACH, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("인벤토리 탭", substring = true, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag(TidyTags.COACH_RETURN, useUnmergedTree = true).assertDoesNotExist()
        val row = TidyTags.bundle(Tidy.ADD_BUNDLE)
        rule.onNodeWithTag(TidyTags.LIST, useUnmergedTree = true).performScrollToNode(hasTestTag(row))
        rule.onNodeWithTag(row).performClick()
        assertEquals(bundle, saved)
        // 끼우면 돌아가는 단추가 나온다. 장착 화면이 열려 있는 동안에는 판이 다시 열리지 않는다.
        assertEquals(emptyList<String>(), session.state.value.tidy.cards.map { it.key })
        rule.onNodeWithTag(TidyTags.LIST, useUnmergedTree = true).performScrollToNode(hasTestTag(TidyTags.COACH_RETURN))
        rule.onNodeWithTag(TidyTags.COACH_RETURN, useUnmergedTree = true).performClick()
        rule.onNodeWithTag(TidyTags.SCREEN).assertDoesNotExist()
        rule.waitUntil(5_000) { !session.state.value.loading && session.state.value.tidy.cards.map { it.key } == bundle }
        // (c) 판이 새 장착으로 다시 열렸고 안내는 「정돈」 단추에서 잇는다.
        coachSays("택틱 줄")
        rule.onNodeWithTag(ProofTags.COACH_ACTION, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag(ProofTags.tactic(Tidy.ID)).performScrollTo().performClick()
        rule.waitUntil(5_000) { session.state.value.input == "simp only [add_comm, add_assoc, add_left_comm]" }
        // (d) 적용.
        coachSays("적용")
        rule.onNodeWithTag(ProofTags.APPLY).performClick()
        rule.waitUntil(5_000) { session.state.value.clear != null }
        assertEquals(1, session.state.value.clear!!.moves)
        rule.onNodeWithTag(ProofTags.COACH).assertDoesNotExist()
    }

    /** 묶음이 이미 끼워져 있으면 장착 화면을 여는 걸음은 지나가고 바로 「정돈」 단추를 짚는다. */
    @Test
    fun anEquippedBundleSkipsStraightToTheTidyButton() {
        show(bundle)
        coachSays("6수")
        rule.onNodeWithTag(ProofTags.COACH_NEXT, useUnmergedTree = true).performClick()
        coachSays("택틱 줄")
        rule.onNodeWithTag(ProofTags.COACH_ACTION, useUnmergedTree = true).assertDoesNotExist()
    }
}
