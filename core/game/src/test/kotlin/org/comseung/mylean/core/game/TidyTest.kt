package org.comseung.mylean.core.game

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.engine.fake.RewritingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 「정돈」 슬롯 장착(10단계): 장착 화면의 계산과, 증명 화면의 「정돈」 단추. */
class TidyTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun record(id: String): StageRecord {
        val stage = worlds.stages.first { it.id == id }
        return StageRecord(id, stage.par, false, stage.solution, worlds.contentVersion, 10)
    }

    /** 덧셈 보스까지의 본줄기. 그 뒤의 곱셈·거듭제곱 월드는 아직 깨지 않았다. */
    private val mainLine = worlds.stages.filter { it.id != "add.c1" && it.world !in setOf("mul", "pow", "prime", "factor", "vec", "linmap", "deriv", "wave", "chain", "link", "angle", "trig", "event", "chance", "cond", "expect") }.map { it.id }

    /** 덧셈 보스까지 깬 진행 상태. 슬롯 3칸. */
    private val afterBoss = Progress.compute(worlds, mainLine.map(::record))

    /** 덧셈 보스 앞까지만 깬 진행 상태. 아직 「정돈」이 없다. */
    private val beforeBoss = Progress.compute(worlds, mainLine.filter { it != "add.9" }.map(::record))

    private fun id(name: String) = "MyNat.$name"

    @Test
    fun slotsComeFromTheAdditionBoss() {
        assertEquals(0, Tidy.view(worlds, beforeBoss, emptyList()).slots.size)
        val view = Tidy.view(worlds, afterBoss, emptyList())
        assertEquals(3, view.slots.size)
        assertTrue(view.slots.all { it.card == null })
        assertEquals("", view.preview)
        assertEquals("0 / 3칸", view.summary)
        assertFalse(view.full)
    }

    @Test
    fun candidatesAreTheOwnedEquationCards() {
        val view = Tidy.view(worlds, afterBoss, listOf(id("add_comm")))
        // 인벤토리 탭과 같은 묶음, 최근 월드부터. 택틱 카드와 「정돈」 자신은 끼울 수 없다.
        // 덧셈 보스가 연 곱셈 1 의 규칙 카드 두 장과 뺄셈 1 의 규칙 카드 한 장도 가진 것이라 묶음이 생긴다.
        assertEquals(listOf("곱셈", "뺄셈", "덧셈", "씨앗"), view.groups.map { it.label })
        assertEquals(listOf("mul_zero", "mul_succ"), view.groups.first().cards.map { it.card.name })
        val names = view.groups.flatMap { it.cards }.map { it.card.name }
        assertTrue("add_zero" in names && "add_assoc" in names && "five_eq_succ_four" in names)
        assertFalse(names.any { it == "rw" || it == "rfl" || it == "정돈" })
        assertEquals(listOf("add_comm"), view.groups.flatMap { it.cards }.filter { it.equipped }.map { it.card.name })
    }

    @Test
    fun togglingFillsTheSlotsInOrderAndStopsWhenFull() {
        var loadout = emptyList<String>()
        for (name in listOf("add_comm", "add_assoc", "add_left_comm")) {
            val change = Tidy.toggle(afterBoss, loadout, id(name))
            assertFalse(change.full)
            loadout = change.loadout
        }
        val view = Tidy.view(worlds, afterBoss, loadout)
        assertEquals(listOf("add_comm", "add_assoc", "add_left_comm"), view.slots.map { it.card?.name })
        assertEquals("simp only [add_comm, add_assoc, add_left_comm]", view.preview)
        assertEquals("3 / 3칸", view.summary)
        assertTrue(view.full)

        // 가득 찼으면 더 끼우지 못하고 그대로다.
        val full = Tidy.toggle(afterBoss, loadout, id("add_zero"))
        assertTrue(full.full)
        assertEquals(loadout, full.loadout)

        // 끼운 카드를 다시 누르면 빠지고 뒤의 카드가 당겨진다.
        val removed = Tidy.toggle(afterBoss, loadout, id("add_comm"))
        assertFalse(removed.full)
        assertEquals(listOf(id("add_assoc"), id("add_left_comm")), removed.loadout)
    }

    @Test
    fun onlyOwnedEquationCardsCanBeEquipped() {
        assertEquals(emptyList<String>(), Tidy.toggle(afterBoss, emptyList(), "rw").loadout)
        assertEquals(emptyList<String>(), Tidy.toggle(afterBoss, emptyList(), "tidy").loadout)
        assertEquals(emptyList<String>(), Tidy.toggle(afterBoss, emptyList(), "MyNat.mul_comm").loadout)
        // 저장된 목록이 지금과 안 맞아도(없는 카드, 겹친 카드, 슬롯보다 많은 카드) 쓸 수 있는 것만 남긴다.
        val saved = listOf("MyNat.gone", id("add_comm"), id("add_comm"), "rw", id("add_zero"), id("add_succ"), id("add_assoc"))
        assertEquals(listOf(id("add_comm"), id("add_zero"), id("add_succ")), Tidy.sanitize(afterBoss, saved))
        assertEquals(emptyList<String>(), Tidy.sanitize(beforeBoss, saved))
    }

    /** 곱셈 월드까지 본줄기를 다 깬 진행 상태. 슬롯은 그대로 3칸이다. */
    private val mulRecords = (mainLine + worlds.stages.filter { it.world == "mul" && it.kind != org.comseung.mylean.core.model.StageKind.CHALLENGE }.map { it.id }).map(::record)
    private val afterMul = Progress.compute(worlds, mulRecords)

    /** 슬롯이 5칸으로 는 때(지금 콘텐츠에는 없다). 묶음이 자리를 필요한 만큼만 비우는지 본다. */
    private val fiveSlots = Progress.compute(
        worlds.copy(stages = worlds.stages.map { if (it.id == "mul.10") it.copy(reward = it.reward.copy(tidySlots = 5)) else it }),
        mulRecords,
    )

    private val addBundle = listOf(id("add_comm"), id("add_assoc"), id("add_left_comm"))
    private val mulBundle = listOf(id("mul_comm"), id("mul_assoc"), id("mul_left_comm"))

    @Test
    fun aBundleShowsOnceItsCardsAndSlotsAreThere() {
        assertEquals(emptyList<String>(), Tidy.view(worlds, beforeBoss, emptyList()).bundles.map { it.id })
        // 덧셈 보스를 깨면 덧셈 묶음이 생긴다. 곱셈 카드는 아직 없어서 곱셈 묶음은 없다.
        val view = Tidy.view(worlds, afterBoss, emptyList())
        assertEquals(listOf("add"), view.bundles.map { it.id })
        val bundle = view.bundles.single()
        assertEquals("덧셈 자리 맞추기", bundle.label)
        assertEquals(listOf("add_comm", "add_assoc", "add_left_comm"), bundle.cards.map { it.name })
        assertFalse(bundle.equipped)
        assertTrue(Tidy.view(worlds, afterBoss, addBundle.reversed()).bundles.single().equipped)
        assertFalse(Tidy.view(worlds, afterBoss, addBundle.take(2)).bundles.single().equipped)
        assertEquals(listOf("add", "mul"), Tidy.view(worlds, afterMul, emptyList()).bundles.map { it.id })
        assertEquals("곱셈 자리 맞추기", Tidy.view(worlds, afterMul, emptyList()).bundles.last().label)
        assertTrue(Tidy.bundleEquipped(afterBoss, addBundle, Tidy.ADD_BUNDLE))
        assertFalse(Tidy.bundleEquipped(afterBoss, addBundle.take(2), Tidy.ADD_BUNDLE))
        assertFalse(Tidy.bundleEquipped(beforeBoss, addBundle, Tidy.ADD_BUNDLE))
    }

    @Test
    fun aBundleFillsThreeSlotsWithOneTap() {
        // 빈 슬롯에: 세 장이 정해진 순서로 들어가고, 슬롯 3칸을 다 쓴다.
        val filled = Tidy.toggleBundle(afterBoss, emptyList(), "add")
        assertEquals(addBundle, filled.loadout)
        assertFalse(filled.full)
        val view = Tidy.view(worlds, afterBoss, filled.loadout)
        assertEquals("simp only [add_comm, add_assoc, add_left_comm]", view.preview)
        assertEquals("3 / 3칸", view.summary)
        // 다 끼워진 묶음을 다시 누르면 세 장이 빠진다.
        assertEquals(emptyList<String>(), Tidy.toggleBundle(afterBoss, filled.loadout, "add").loadout)
        // 일부만 끼워져 있으면 빠진 것만 뒤에 더한다. 끼워 둔 것은 제자리다.
        assertEquals(
            listOf(id("add_assoc"), id("add_comm"), id("add_left_comm")),
            Tidy.toggleBundle(afterBoss, listOf(id("add_assoc")), "add").loadout,
        )
    }

    @Test
    fun aBundleEvictsOtherCardsFromTheEndOnlyAsFarAsNeeded() {
        // 3칸이 다른 카드로 찼으면 셋 다 밀려난다.
        val others = listOf(id("add_zero"), id("add_succ"), id("zero_add"))
        assertEquals(addBundle, Tidy.toggleBundle(afterBoss, others, "add").loadout)
        // 묶음 카드 한 장과 다른 카드 두 장: 다른 카드 둘이 빠지고 묶음 카드는 남는다.
        assertEquals(
            listOf(id("add_assoc"), id("add_comm"), id("add_left_comm")),
            Tidy.toggleBundle(afterBoss, listOf(id("add_zero"), id("add_assoc"), id("add_succ")), "add").loadout,
        )
        // 5칸에 다른 카드 셋: 자리가 하나 모자라니 맨 뒤의 한 장만 빠진다.
        assertEquals(3, afterMul.tidySlots)
        assertEquals(5, fiveSlots.tidySlots)
        assertEquals(mulBundle, Tidy.toggleBundle(afterMul, addBundle, "mul").loadout)
        assertEquals(
            listOf(id("add_zero"), id("add_succ")) + addBundle,
            Tidy.toggleBundle(fiveSlots, others, "add").loadout,
        )
        // 5칸에 덧셈 묶음이 있을 때 곱셈 묶음을 누르면 덧셈 묶음의 뒤쪽 한 장이 밀려난다. 덧셈 묶음은 이제 다 끼워진 것이 아니다.
        val both = Tidy.toggleBundle(fiveSlots, addBundle, "mul").loadout
        assertEquals(addBundle.take(2) + mulBundle, both)
        assertEquals(listOf(false, true), Tidy.view(worlds, fiveSlots, both).bundles.map { it.equipped })
        // 자리가 넉넉하면 아무것도 빼지 않는다.
        assertEquals(listOf(id("add_zero")) + mulBundle, Tidy.toggleBundle(fiveSlots, listOf(id("add_zero")), "mul").loadout)
    }

    @Test
    fun aBundleThatIsNotAvailableDoesNothing() {
        assertEquals(emptyList<String>(), Tidy.toggleBundle(beforeBoss, emptyList(), "add").loadout)
        assertEquals(listOf(id("add_zero")), Tidy.toggleBundle(afterBoss, listOf(id("add_zero")), "mul").loadout)
        assertEquals(listOf(id("add_zero")), Tidy.toggleBundle(afterBoss, listOf(id("add_zero")), "nope").loadout)
    }

    /** 덧셈 보스 뒤의 연습 판은 보스와 같은 식이고, 묶음을 끼운 「정돈」 한 수에 끝난다. */
    @Test
    fun theBundleClearsThePracticeStageInOneMove() = runTest {
        val practice = worlds.stages.first { it.id == "add.tidy" }
        assertEquals(worlds.stages.first { it.id == "add.9" }.goal.target, practice.goal.target)
        assertFalse(practice.tidyLocked)
        val session = open("add.tidy", afterBoss, Tidy.toggleBundle(afterBoss, emptyList(), Tidy.ADD_BUNDLE).loadout)
        session.selectTactic(Tidy.ID)
        session.apply()
        assertEquals(1, session.state.value.clear?.moves)
    }

    @Test
    fun aStageOnlyGetsTheEquippedCardsItsHandHas() {
        val loadout = listOf(id("add_comm"), id("add_assoc"), id("add_zero"))
        fun kit(stageId: String): TidyKit {
            val stage = worlds.stages.first { it.id == stageId }
            return Tidy.forStage(stage, Hand.cardsFor(stage, afterBoss), afterBoss, loadout)
        }
        // 보스를 다시 풀 때는 셋 다 쓸 수 있다.
        assertEquals(listOf("add_comm", "add_assoc", "add_zero"), kit("add.9").cards.map { it.name })
        // add_comm 을 증명하는 덧셈 5 에서는 add_comm 만 빠진다. 그 뒤에 얻은 add_assoc 은 쓸 수 있다.
        assertEquals(listOf("add_assoc", "add_zero"), kit("add.5").cards.map { it.name })
        assertEquals(3, kit("add.5").slots)
        // 「정돈」을 얻기 전에는 단추도 없다.
        val boss = worlds.stages.first { it.id == "add.9" }
        assertFalse(Tidy.forStage(boss, Hand.cardsFor(boss, beforeBoss), beforeBoss, loadout).owned)
        // 스테이지가 잠갔으면 장착한 카드가 있어도 쓰지 못한다.
        val locked = Tidy.forStage(boss.copy(tidyLocked = true), Hand.cardsFor(boss, afterBoss), afterBoss, loadout)
        assertTrue(locked.owned && locked.locked && locked.cards.isEmpty())
    }

    private suspend fun open(stageId: String, progress: Progress, loadout: List<String>, store: InMemoryProgressStore? = null): ProofSession {
        val stage = worlds.stages.first { it.id == stageId }
        val hand = Hand.cardsFor(stage, progress)
        return ProofSession(RewritingEngine(worlds), worlds, stage, hand, store, tidy = Tidy.forStage(stage, hand, progress, loadout))
            .also { it.open(resume = store != null) }
    }

    /**
     * 장착은 한 판 동안 고정이다. 판 안에서는 바꿀 길이 없고, 나갔다가 다른 장착으로 다시 들어오면
     * 풀던 수 가운데 지금 장착으로 안 되는 `simp only` 줄에서 이어하기가 멈춘다.
     * 그래서 한 판의 증명은 한 가지 장착으로만 끝난다.
     */
    @Test
    fun aProofIsFinishedWithOneLoadout() = runTest {
        val store = InMemoryProgressStore()
        val first = open("add.9", afterBoss, listOf(id("add_comm")), store)
        first.submit("simp only [add_comm]")
        assertEquals(listOf("simp only [add_comm]"), first.state.value.log)
        assertNull(first.state.value.clear)
        assertEquals(listOf("simp only [add_comm]"), store.draft("add.9")?.lines)

        // 같은 장착으로 돌아오면 그 수가 되살아난다.
        assertEquals(1, open("add.9", afterBoss, listOf(id("add_comm")), store).state.value.resumedMoves)

        // 장착을 갈아 끼우고 돌아오면 그 수는 다시 통과하지 못한다.
        val swapped = open("add.9", afterBoss, listOf(id("add_assoc"), id("add_left_comm")), store)
        assertEquals(0, swapped.state.value.resumedMoves)
        assertTrue(swapped.state.value.log.isEmpty())
        assertEquals(listOf("add_assoc", "add_left_comm"), swapped.state.value.tidy.cards.map { it.name })
    }

    @Test
    fun theTidyButtonAppearsOnceTheSlotsAreEarned() = runTest {
        val before = open("add.9", beforeBoss, emptyList())
        assertEquals(listOf("rfl", "rw", "induction"), before.state.value.tactics.map { it.name })

        val after = open("add.9", afterBoss, emptyList())
        val button = after.state.value.tactics.last()
        assertEquals(Tidy.ID, button.name)
        assertEquals("정돈", button.label)
        assertFalse(button.locked)

        // 끼운 카드가 없으면 조립대에 오르지 않고, 어디서 끼우는지 알려 준다.
        after.selectTactic(Tidy.ID)
        assertTrue(after.state.value.draft.isEmpty)
        assertEquals(Messages.TIDY_EMPTY, after.state.value.message?.text)
        assertFalse(after.state.value.tidy.usable)
    }

    /**
     * 그 판이 증명하려는 정리만 끼운 채 그 판을 다시 풀면(add_comm 을 끼우고 add_comm 을 증명하는 덧셈 5) 쓸 카드가 없다.
     * 규칙은 그대로다: 조립대에 오르지 않는다. 다만 "끼운 카드가 없다"가 아니라 왜 여기서 못 쓰는지를 말한다.
     * 안내가 단추를 짚는 조건([TidyKit.usable])도 거짓이라, 눌러도 끝나지 않는 걸음이 생기지 않는다.
     */
    @Test
    fun cardsEarnedLaterAreExplainedNotCalledMissing() = runTest {
        val session = open("add.5", afterBoss, listOf(id("add_comm")))
        val kit = session.state.value.tidy
        assertTrue(kit.owned && !kit.locked)
        assertTrue(kit.cards.isEmpty())
        assertEquals(1, kit.equipped)
        assertFalse(kit.usable)

        session.selectTactic(Tidy.ID)
        assertTrue(session.state.value.draft.isEmpty)
        assertEquals(Messages.TIDY_LATER, session.state.value.message?.text)
        assertTrue(Messages.TIDY_LATER != Messages.TIDY_EMPTY)

        // 빈 「정돈」 줄을 적용할 때 쓰는 말도 같은 데서 고른다.
        assertEquals(Messages.TIDY_LATER, kit.emptyMessage)

        // 이 판의 손패에 있는 카드를 함께 끼웠으면 그 카드로 된다. 전체 수는 끼운 대로 센다.
        val mixed = open("add.5", afterBoss, listOf(id("add_comm"), id("add_zero")))
        assertEquals(listOf("add_zero"), mixed.state.value.tidy.cards.map { it.name })
        assertEquals(2, mixed.state.value.tidy.equipped)
        assertTrue(mixed.state.value.tidy.usable)
        mixed.selectTactic(Tidy.ID)
        assertEquals(TacticDraft.TIDY, mixed.state.value.draft.tactic)

        // 보스를 다시 풀 때는 add_comm 이 손패에 있어서 단추가 일한다.
        assertTrue(open("add.9", afterBoss, listOf(id("add_comm"))).state.value.tidy.usable)

        // 스테이지가 「정돈」을 잠갔을 때는 끼운 카드가 있어도 "이 판의 정리"라고 하지 않는다.
        val boss = worlds.stages.first { it.id == "add.9" }
        val locked = Tidy.forStage(boss.copy(tidyLocked = true), Hand.cardsFor(boss, afterBoss), afterBoss, listOf(id("add_comm")))
        assertFalse(locked.usable)
        assertEquals(Messages.TIDY_EMPTY, locked.emptyMessage)
        assertEquals(Messages.TIDY_EMPTY, TidyKit.NONE.emptyMessage)
    }

    @Test
    fun tidyClearsTheBossInOneMove() = runTest {
        val store = InMemoryProgressStore()
        val session = open("add.9", afterBoss, listOf(id("add_comm"), id("add_assoc"), id("add_left_comm")), store)
        session.selectTactic(Tidy.ID)
        val s = session.state.value
        assertEquals(TacticDraft.TIDY, s.draft.tactic)
        assertEquals("simp only [add_comm, add_assoc, add_left_comm]", s.input)
        assertEquals(Messages.tidyReady(3), s.message?.text)

        session.apply()
        val clear = session.state.value.clear
        assertNotNull(session.state.value.message?.text, clear)
        assertEquals(1, clear!!.moves)
        assertEquals(listOf("simp only [add_comm, add_assoc, add_left_comm]"), session.state.value.log)
        assertEquals(1, store.records().single { it.stageId == "add.9" }.moves)
    }

    @Test
    fun tidyOnlyTakesTheEquippedCards() = runTest {
        val session = open("add.9", afterBoss, listOf(id("add_zero")))
        // 손패에는 있지만 끼우지 않은 카드를 직접 쳐 넣으면 막힌다.
        session.submit("simp only [add_comm]")
        val message = session.state.value.message
        assertTrue(message!!.bad)
        assertEquals("add_comm 카드는 정돈에 끼워져 있지 않습니다. 인벤토리 탭에서 장착해 주세요.", message.text)
        assertTrue(session.state.value.log.isEmpty())

        // 끼운 카드로 바꿀 곳이 없으면 수로 세지 않는다.
        session.clearDraft()
        session.selectTactic(Tidy.ID)
        session.apply()
        assertEquals("정돈으로 더 정리할 곳이 없습니다. 장착한 카드로 바꿀 수 있는 모양이 목표에 없습니다.", session.state.value.message?.text)
        assertTrue(session.state.value.log.isEmpty())
        assertNull(session.state.value.clear)
    }

    @Test
    fun aTypedTidyLineShowsOnTheTray() = runTest {
        val session = open("add.9", afterBoss, listOf(id("add_comm")))
        session.onInputChanged("simp only [add_comm]")
        assertEquals(TacticDraft(tactic = TacticDraft.TIDY, equipped = listOf("add_comm")), session.state.value.draft)
        // 누른 단추를 다시 누르면 조립대가 비워진다.
        session.selectTactic(Tidy.ID)
        assertTrue(session.state.value.draft.isEmpty)
    }

    /** 덧셈 월드의 "이 월드" 탭에는 씨앗 월드에서 받았지만 덧셈 내내 쓰는 add_zero, add_succ 도 있다. */
    @Test
    fun theHereTabHasEarlierCardsThisWorldUses() = runTest {
        val first = Progress.compute(worlds, mainLine.takeWhile { it != "add.1" }.map(::record))
        val session = open("add.1", first, emptyList())
        val here = session.state.value.tabs.first { it.id == Hand.HERE }.cards.map { it.name }
        assertTrue("add_zero" in here && "add_succ" in here)
        assertEquals(Hand.HERE, session.state.value.currentTab?.id)

        val boss = open("add.9", afterBoss, emptyList()).state.value.tabs.first { it.id == Hand.HERE }.cards.map { it.name }
        // 얻은 순서대로: 앞 월드의 카드가 먼저, 이 월드의 카드가 뒤. 보스를 깨서 열린 도전 판이 주는 five_eq_succ_four 도 이 월드의 카드다.
        assertEquals(
            listOf("one_eq_succ_zero", "two_eq_succ_one", "add_zero", "add_succ", "add_one", "zero_add", "succ_add", "one_add",
                "three_eq_succ_two", "four_eq_succ_three", "add_comm", "add_assoc", "add_right_comm", "add_left_comm", "five_eq_succ_four"),
            boss,
        )
        // 씨앗 월드의 "이 월드" 탭은 그대로 자기 카드만이다. 뒤에서 얻은 카드는 손패에는 있고 연산 탭에서 찾는다.
        val seed = open("seed.5", afterBoss, emptyList()).state.value.tabs.first { it.id == Hand.HERE }.cards.map { it.name }
        assertEquals(listOf("one_eq_succ_zero", "two_eq_succ_one", "add_zero", "add_succ", "add_one"), seed)
        val all = open("seed.5", afterBoss, emptyList()).state.value.tabs.flatMap { it.cards }.map { it.name }
        assertTrue("add_comm" in all && "add_left_comm" in all)
    }
}
