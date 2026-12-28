package org.comseung.mylean.core.game

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.stageVersion
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.SettingKeys
import org.comseung.mylean.core.model.progress.StringListCodec
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.engine.api.Hyp
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.StateId
import org.comseung.mylean.engine.api.TacticResult
import org.comseung.mylean.engine.fake.RewritingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 진행 저장과 이어하기(8단계의 끝난 기준 ①): 스테이지 도중 앱이 죽어도 같은 수에서 이어진다.
 *
 * "앱이 죽는다"는 엔진과 세션을 버리고 저장소만 남기는 것으로 흉내 낸다.
 * 새 엔진에는 예전 증명 상태가 하나도 없으므로, 되살아난 것은 저장해 둔 수를 다시 둔 결과다.
 */
class ResumeTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun stage(id: String): Stage = worlds.stages.first { it.id == id }

    private var now = 1_000L

    /** 새로 켠 앱: 엔진도 세션도 새것이고 저장소만 이어진다. */
    private suspend fun launch(id: String, store: ProgressStore?, resume: Boolean = true): ProofSession =
        ProofSession(RewritingEngine.forStage(worlds, stage(id)), worlds, stage(id), store = store, clock = { now++ }).also { it.open(resume) }

    private val ProofSession.now: ProofUiState get() = state.value

    /** 화면에 보이는 증명 상태: 남은 목표와 가정, 둔 수, 닫은 목표 수. Lean 의 상태 번호는 켤 때마다 달라서 뺀다. */
    private fun ProofUiState.visible() = Triple(goals.map { g -> g.hyps.map { it.name to it.type } to g.target }, log, closedGoals)

    @Test
    fun aKilledAppResumesAtTheSameMove() = runTest {
        val store = InMemoryProgressStore()
        val before = launch("add.1", store)
        val solution = stage("add.1").solution
        before.submit(solution[0])
        before.submit(solution[1])
        val seen = before.now.visible()
        // 여기서 앱이 죽는다: close 도 release 도 부르지 못한다.

        val after = launch("add.1", store)
        assertEquals(seen, after.now.visible())
        assertEquals(solution.take(2), after.now.log)
        assertEquals(2, after.now.resumedMoves)
        assertEquals(Messages.resumed(2), after.now.message?.text)
        assertFalse(after.now.loading)
        assertTrue(after.now.canUndo)

        // 이어서 끝까지 풀면 처음부터 푼 것과 같은 기록이 남는다.
        for (line in solution.drop(2)) after.submit(line)
        val clear = after.now.clear
        assertNotNull(clear)
        assertEquals(1, clear!!.stars)
        assertEquals(solution.size, clear.moves)
        val record = store.records().single()
        assertEquals("add.1", record.stageId)
        assertEquals(solution, record.script)
        assertFalse(record.hintUsed)
        assertEquals(worlds.stageVersion(stage("add.1")), record.contentVersion)
        assertNull("클리어하면 풀던 수는 지운다", store.draft("add.1"))
    }

    /** 모든 스테이지, 모범 풀이의 모든 지점에서 죽여 본다. */
    @Test
    fun everyStageResumesAfterEveryMove() = runTest {
        for (stage in worlds.stages.filter(RewritingEngine::canPlay)) {
            for (cut in 1 until stage.solution.size) {
                val store = InMemoryProgressStore()
                val before = launch(stage.id, store)
                for (line in stage.solution.take(cut)) before.submit(line)
                assertNull("${stage.id} $cut: ${before.now.message}", before.now.message)
                val seen = before.now.visible()

                val after = launch(stage.id, store)
                assertEquals("${stage.id} 를 ${cut}수에서 이어하기", seen, after.now.visible())
                assertEquals(before.now.tabs, after.now.tabs)

                for (line in stage.solution.drop(cut)) after.submit(line)
                assertEquals(stage.id, 1, after.now.clear?.stars)
            }
        }
    }

    @Test
    fun undoStillWorksAcrossAResume() = runTest {
        val store = InMemoryProgressStore()
        val solution = stage("add.1").solution
        val before = launch("add.1", store)
        val afterFirst = before.apply { submit(solution[0]) }.now.visible()
        before.submit(solution[1])

        val after = launch("add.1", store)
        after.undo()
        assertEquals(afterFirst, after.now.visible())
        assertEquals(solution.take(1), store.draft("add.1")?.lines)
        after.undo()
        assertEquals(emptyList<String>(), after.now.log)
        assertFalse(after.now.canUndo)
        assertNull("한 수도 남지 않으면 풀던 수도 없다", store.draft("add.1"))
    }

    @Test
    fun aHintTakenBeforeTheKillStillCostsTheStar() = runTest {
        val store = InMemoryProgressStore()
        val solution = stage("seed.4").solution
        val before = launch("seed.4", store)
        // 첫 누름은 별을 받지 못한다는 안내뿐이다. 이때까지는 힌트를 쓴 것으로 적지 않는다. 둘째 누름에 힌트가 열린다.
        before.hint()
        assertNull(store.draft("seed.4"))
        before.hint()
        assertEquals(Draft("seed.4", emptyList(), hintUsed = true, updatedAt = store.draft("seed.4")!!.updatedAt), store.draft("seed.4"))
        before.submit(solution[0])

        val after = launch("seed.4", store)
        assertTrue(after.now.hintUsed)
        for (line in solution.drop(1)) after.submit(line)
        assertEquals(0, after.now.clear?.stars)
        assertTrue(store.records().single().hintUsed)
    }

    @Test
    fun startingOverDropsTheSavedMoves() = runTest {
        val store = InMemoryProgressStore()
        val before = launch("add.1", store)
        before.submit(stage("add.1").solution[0])
        assertNotNull(store.draft("add.1"))

        // "다시 하기"
        before.open()
        assertEquals(emptyList<String>(), before.now.log)
        assertNull(store.draft("add.1"))
        assertEquals(0, launch("add.1", store).now.resumedMoves)
    }

    @Test
    fun aWorseRunDoesNotReplaceTheRecord() = runTest {
        val store = InMemoryProgressStore()
        val solution = stage("seed.4").solution
        val first = launch("seed.4", store)
        for (line in solution) first.submit(line)
        assertFalse(store.records().single().hintUsed)

        val second = launch("seed.4", store)
        repeat(3) { second.hint() } // 첫 누름은 카드 빛내기(별 그대로), 둘째는 값 안내, 셋째가 글 힌트
        for (line in solution) second.submit(line)
        assertEquals(0, second.now.clear?.stars)
        val record = store.records().single()
        assertFalse(record.hintUsed)
        assertEquals(1_000L, record.clearedAt.coerceAtMost(1_000L))
    }

    /** 콘텐츠가 바뀌어 저장해 둔 수가 중간부터 통하지 않으면, 통하는 데까지만 되살리고 알려 준다. */
    @Test
    fun movesThatNoLongerWorkAreDropped() = runTest {
        val store = InMemoryProgressStore()
        val solution = stage("add.1").solution
        store.saveDraft(Draft("add.1", listOf(solution[0], "rw [no_such_card]", solution[1]), hintUsed = false, updatedAt = 5))

        val session = launch("add.1", store)
        assertEquals(solution.take(1), session.now.log)
        assertEquals(Messages.resumedPartly(1, 3), session.now.message?.text)
        assertEquals(solution.take(1), store.draft("add.1")?.lines)
        // 그 자리에서 그대로 이어서 풀 수 있다.
        for (line in solution.drop(1)) session.submit(line)
        assertNotNull(session.now.clear)
    }

    @Test
    fun clearsFeedTheInventory() = runTest {
        val store = InMemoryProgressStore()
        val ids = worlds.worlds.first { it.id == "intro" }.stages + listOf("seed.1", "seed.2", "seed.3", "seed.4")
        for (id in ids) {
            val progress = Progress.compute(worlds, store.records())
            val session = ProofSession(RewritingEngine(worlds), worlds, stage(id), Hand.cardsFor(stage(id), progress), store).also { it.open(true) }
            for (line in stage(id).solution) session.submit(line)
            assertNotNull("$id: ${session.now.message}", session.now.clear)
        }
        val progress = Progress.compute(worlds, store.records())
        assertTrue(progress.owns("MyNat.add_one"))
        assertEquals("seed.5", progress.nextStage?.id)
        // 인벤토리에서 계산한 손패가 Lean 이 검사에 쓴 목록과 같다.
        assertEquals(stage("seed.5").cards, Hand.cardsFor(stage("seed.5"), progress).map { it.key })
    }

    @Test
    fun pinnedCardsAreRememberedAcrossStages() = runTest {
        val store = InMemoryProgressStore()
        val first = launch("seed.5", store)
        val addZero = first.now.tabs.first { it.id == Hand.ALL }.cards.first { it.name == "add_zero" }
        assertTrue(first.now.tabs.none { it.id == Hand.PINNED })
        first.togglePin(addZero)
        assertEquals(listOf("add_zero"), first.now.tabs.first { it.id == Hand.PINNED }.cards.map { it.name })
        assertEquals(listOf("MyNat.add_zero"), StringListCodec.decode(store.setting(SettingKeys.PINNED_CARDS)))

        val other = launch("add.1", store)
        assertEquals(setOf("MyNat.add_zero"), other.now.pinned)
        assertEquals(listOf("add_zero"), other.now.tabs.first { it.id == Hand.PINNED }.cards.map { it.name })
        other.togglePin(addZero)
        assertTrue(other.now.tabs.none { it.id == Hand.PINNED })
        assertEquals(emptyList<String>(), StringListCodec.decode(store.setting(SettingKeys.PINNED_CARDS)))
    }

    /** 저장소가 고장 나도 증명은 계속할 수 있다. */
    @Test
    fun aBrokenStoreDoesNotStopTheProof() = runTest {
        val broken = object : ProgressStore by InMemoryProgressStore() {
            override suspend fun saveDraft(draft: Draft) = error("디스크가 가득 참")
        }
        val session = launch("seed.4", broken)
        for (line in stage("seed.4").solution) session.submit(line)
        assertNotNull(session.now.clear)
        assertEquals("디스크가 가득 참", session.storeProblem)
    }

    @Test
    fun withoutAStoreNothingIsSaved() = runTest {
        val session = launch("seed.4", store = null)
        for (line in stage("seed.4").solution) session.submit(line)
        assertEquals(1, session.now.clear?.stars)
        assertEquals(0, session.now.resumedMoves)
    }

    /**
     * 진짜 서버에서 귀납법 위에 귀납법을 거듭 걸 때를 흉내 낸다: `grow` 를 둘 때마다 가려진 가정 하나가 두 배로 길어진다.
     * 가짜 엔진은 그 수를 모르므로 감싸서 더한다. 나머지 수는 가짜 엔진이 그대로 받는다.
     */
    private class Growing(private val inner: ProofEngine) : ProofEngine by inner {
        private val states = mutableMapOf<StateId, ProofState>()
        private var next = 1_000_000L
        var grown = 0

        private fun TacticResult.seen() = also { if (it is TacticResult.Success) states[it.state.id] = it.state }

        override suspend fun openLevel(level: OpenLevel): TacticResult = inner.openLevel(level).seen()

        override suspend fun runTactic(state: StateId, tactic: String): TacticResult {
            if (tactic != "grow" && tactic != "deepen") return inner.runTactic(state, tactic).seen()
            val from = states.getValue(state)
            val goal = from.goals.first()
            if (tactic == "deepen") {
                // `rw [← add_zero n]`: 글자는 그대로인데(서버가 깊은 식을 줄여 적는다) 식 트리만 한 겹 깊어진다.
                val inside = goal.tree ?: org.comseung.mylean.engine.api.ExprNode(emptyList(), "n", variable = "n")
                val tree = org.comseung.mylean.engine.api.ExprNode(emptyList(), inside.str, op = "+", args = listOf(inside))
                grown++
                return TacticResult.Success(from.copy(id = StateId(next++), goals = listOf(goal.copy(tree = tree)) + from.goals.drop(1))).seen()
            }
            val old = goal.hyps.firstOrNull { it.name == "ih✝" }?.type ?: "0 + k = k"
            val hyps = goal.hyps.filter { it.name != "ih✝" } + Hyp("ih✝", "($old) → $old")
            grown++
            return TacticResult.Success(from.copy(id = StateId(next++), goals = listOf(goal.copy(hyps = hyps)) + from.goals.drop(1))).seen()
        }

        override suspend fun applicableCards(state: StateId, goal: Int): List<CardId> = emptyList()
        override suspend fun release(states: List<StateId>?) = Unit
    }

    private suspend fun launchGrowing(store: ProgressStore): Pair<ProofSession, Growing> {
        val engine = Growing(RewritingEngine.forStage(worlds, stage("add.1")))
        return ProofSession(engine, worlds, stage("add.1"), store = store, clock = { now++ }).also { it.open(true) } to engine
    }

    private fun ProofUiState.text() = goals.sumOf { g -> g.target.length + g.hyps.sumOf { it.name.length + it.type.length } }

    /** 둘 때마다 식이 두 배가 되는 수: 한도를 넘기는 수는 두지 않은 것으로 한다. */
    @Test
    fun aMoveThatGrowsTheStateWithoutEndIsRefused() = runTest {
        val store = InMemoryProgressStore()
        val (session, _) = launchGrowing(store)
        repeat(40) { session.submit("grow") }

        assertTrue(session.now.text() <= StateSize.MAX_TEXT)
        assertEquals(Messages.TOO_BIG, session.now.message?.text)
        assertTrue(session.now.message?.bad == true)
        assertFalse(session.now.busy)
        assertTrue(session.now.log.size in 1 until 40)
        // 거절된 수는 저장되지 않는다. 다시 열면 화면에 있던 그대로 이어진다.
        assertEquals(session.now.log, store.draft("add.1")?.lines)
        val seen = session.now.visible()
        assertEquals(seen, launchGrowing(store).first.now.visible())
    }

    /** 글자는 늘지 않고 식만 깊어지는 수: 깊이 한도를 넘기는 수는 두지 않은 것으로 하고, 저장된 것은 그 앞까지만 되살린다. */
    @Test
    fun aMoveThatOnlyDeepensTheGoalIsRefusedToo() = runTest {
        val store = InMemoryProgressStore()
        val (session, _) = launchGrowing(store)
        val text = session.now.text()
        repeat(60) { session.submit("deepen") }

        assertEquals(text, session.now.text())
        assertEquals(Messages.TOO_BIG, session.now.message?.text)
        assertTrue(session.now.log.size in StateSize.MAX_DEPTH - 10 until StateSize.MAX_DEPTH)
        assertEquals(session.now.log, store.draft("add.1")?.lines)

        store.saveDraft(Draft("add.1", List(60) { "deepen" }, hintUsed = false, updatedAt = 5))
        val (again, engine) = launchGrowing(store)
        assertEquals(session.now.log, again.now.log)
        assertEquals(again.now.log.size + 1, engine.grown)
    }

    /** 예전 버전이 저장해 둔, 끝없이 커지는 수들: 감당할 수 있는 데까지만 되살리고 판은 열린다. */
    @Test
    fun aSavedRunawayIsCutWhereItGetsTooBig() = runTest {
        val store = InMemoryProgressStore()
        store.saveDraft(Draft("add.1", List(60) { "grow" }, hintUsed = false, updatedAt = 5))

        val (session, engine) = launchGrowing(store)
        assertFalse(session.now.loading)
        assertTrue(session.now.text() <= StateSize.MAX_TEXT)
        // 한도를 넘긴 첫 수에서 멈춘다. 그 뒤의 수는 서버에 보내지도 않는다.
        assertEquals(session.now.log.size + 1, engine.grown)
        assertEquals(Messages.resumedPartly(session.now.log.size, 60), session.now.message?.text)
        assertEquals(session.now.log, store.draft("add.1")?.lines)
        // 되돌리기로 빠져나와 끝까지 풀 수 있다.
        session.undoAll()
        for (line in stage("add.1").solution) session.submit(line)
        assertNotNull(session.now.clear)
    }

    /** 수를 되살리다 앱이 죽었으면, 다음에 열 때 그 수 앞에서 멈춘다. 같은 수를 다시 두어 또 죽지 않는다. */
    @Test
    fun aReplayThatDiedIsNotRepeated() = runTest {
        val store = InMemoryProgressStore()
        val solution = stage("add.1").solution
        store.saveDraft(Draft("add.1", solution.take(3), hintUsed = false, updatedAt = 5))
        // 지난번에 셋째 수(번호 2)를 되살리다 죽었다.
        store.putSetting(SettingKeys.REPLAY_IN_FLIGHT, "add.1\n2")

        val session = launch("add.1", store)
        assertEquals(solution.take(2), session.now.log)
        assertEquals(Messages.resumedPartly(2, 3), session.now.message?.text)
        assertEquals(solution.take(2), store.draft("add.1")?.lines)
        assertTrue(store.setting(SettingKeys.REPLAY_IN_FLIGHT).isNullOrEmpty())
        // 표시는 한 번만 쓴다. 다시 열면 남은 두 수가 그대로 되살아난다.
        assertEquals(solution.take(2), launch("add.1", store).now.log)
    }

    /** 다른 판에서 남은 표시는 이 판의 수를 자르지 않는다. 끝까지 되살리면 표시는 지워진다. */
    @Test
    fun aMarkLeftByAnotherStageIsIgnored() = runTest {
        val store = InMemoryProgressStore()
        val solution = stage("add.1").solution
        store.saveDraft(Draft("add.1", solution.take(3), hintUsed = false, updatedAt = 5))
        store.putSetting(SettingKeys.REPLAY_IN_FLIGHT, "add.2\n0")

        val session = launch("add.1", store)
        assertEquals(solution.take(3), session.now.log)
        assertEquals(Messages.resumed(3), session.now.message?.text)
        assertTrue(store.setting(SettingKeys.REPLAY_IN_FLIGHT).isNullOrEmpty())
    }
}
