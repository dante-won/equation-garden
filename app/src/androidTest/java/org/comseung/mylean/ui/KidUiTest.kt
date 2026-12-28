package org.comseung.mylean.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.game.TacticButton
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.SettingKeys
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.ui.proof.LocalTacticNotes
import org.comseung.mylean.ui.proof.ProofTags
import org.comseung.mylean.ui.proof.TacticRow
import org.comseung.mylean.ui.proof.loadTestWorlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 9~12세를 위한 다듬기: 택틱 단추 아래의 짧은 풀이와 설정의 "택틱 풀이 보기" 스위치.
 * 증명 화면 전체를 띄우지 않고 해당 부품만 띄워 빨리 끝난다.
 */
class KidUiTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val worlds: Worlds = loadTestWorlds()

    private val row = listOf(TacticButton("rfl"), TacticButton("rw"), TacticButton("induction", locked = true), TacticButton("tidy", label = "정돈"))
    private val notes = mutableStateOf(true)

    private fun showRow(tactics: List<TacticButton> = row) {
        rule.setContent {
            GardenTheme {
                CompositionLocalProvider(LocalTacticNotes provides notes.value) {
                    TacticRow(tactics = tactics, selected = null, onSelect = {})
                }
            }
        }
    }

    private fun height(tag: String): Dp = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun tacticNotesSitUnderTheLeanNameWithoutGrowingTheButton() {
        showRow()
        rule.onNodeWithTag(ProofTags.tacticNote("rfl"), useUnmergedTree = true).assertIsDisplayed().assertTextEquals("같으면 끝")
        rule.onNodeWithTag(ProofTags.tacticNote("rw"), useUnmergedTree = true).assertTextEquals("바꿔 쓰기")
        rule.onNodeWithTag(ProofTags.tacticNote("induction"), useUnmergedTree = true).assertIsDisplayed()
        // 「정돈」처럼 풀이를 정하지 않은 단추는 그대로다.
        rule.onNodeWithTag(ProofTags.tacticNote("tidy"), useUnmergedTree = true).assertDoesNotExist()
        val withNotes = height(ProofTags.tactic("rfl"))
        rule.runOnIdle { notes.value = false }
        rule.onNodeWithTag(ProofTags.tacticNote("rfl"), useUnmergedTree = true).assertDoesNotExist()
        val without = height(ProofTags.tactic("rfl"))
        // 글자 크기 1.0 에서는 두 줄이 누를 곳(44dp) 안에 든다. 증명 화면의 세로가 줄지 않는다.
        assertEquals(without, withNotes)
        assertTrue(withNotes >= GardenDimens.MinTouch)
    }

    @Test
    fun introWorldLabelsKeepTheirOwnWords() {
        // 입문 월드의 단추는 이미 하는 일을 적는다("같으면 끝내기 · rfl"). 풀이를 또 달지 않는다.
        showRow(listOf(TacticButton("rfl", label = "같으면 끝내기 · rfl")))
        rule.onNodeWithTag(ProofTags.tacticNote("rfl"), useUnmergedTree = true).assertDoesNotExist()
    }

    private fun record(id: String): StageRecord {
        val stage = worlds.stages.first { it.id == id }
        return StageRecord(id, stage.par, false, stage.solution, worlds.contentVersion, 10)
    }

    private fun container(cleared: List<String>, setting: String? = null): GardenContainer = runBlocking {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        for (id in cleared) store.recordClear(record(id))
        if (setting != null) store.putSetting(SettingKeys.TACTIC_NOTES, setting)
        GardenContainer(
            worlds = worlds,
            engines = EngineKind.entries.associateWith { engine },
            appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            store = store,
            initial = SavedProgress.load(store),
            name = "kid-test",
        )
    }

    @Test
    fun notesShowUntilTheAdditionBossUnlessTheSettingSaysOtherwise() {
        val upTo = { last: String ->
            val order = worlds.worlds.filter { it.id in setOf("intro", "seed", "add") }.flatMap { it.stages }
            order.take(order.indexOf(last) + 1)
        }
        assertTrue(container(emptyList()).tacticNotesShown)
        assertTrue(container(upTo("add.8")).tacticNotesShown)
        assertFalse(container(upTo("add.9")).tacticNotesShown)
        assertTrue(container(upTo("add.9"), setting = "on").tacticNotesShown)
        assertFalse(container(emptyList(), setting = "off").tacticNotesShown)
    }

    @Test
    fun settingsSwitchShowsTheCurrentStateAndReportsTheChange() {
        val changes = mutableListOf<Boolean>()
        rule.setContent {
            GardenTheme {
                AboutScreen(onOpenDevMenu = {}, tacticNotes = TacticNotesSetting(true) { changes += it })
            }
        }
        rule.onNodeWithTag("about:tactic-notes").assertIsDisplayed().assertIsOn().performClick()
        rule.runOnIdle { assertEquals(listOf(false), changes) }
    }
}
