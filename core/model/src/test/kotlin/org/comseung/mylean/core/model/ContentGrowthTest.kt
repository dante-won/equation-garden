package org.comseung.mylean.core.model

import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.progress.StageStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 콘텐츠가 자라도(스테이지를 중간에 끼우거나 문구를 고쳐도) 화면 번호와 저장된 기록이 맞게 따라가는지 본다.
 * 규칙은 docs/CONTENT.md 에 있다.
 */
class ContentGrowthTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun stage(id: String): Stage = worlds.stages.first { it.id == id }

    /** 덧셈 3번 뒤에 새 스테이지를 끼운 콘텐츠. 새 판의 id 는 번호가 아니어도 된다. */
    private val grown: Worlds by lazy {
        val extra = stage("add.3").copy(id = "add.extra", name = "끼워 넣은 판", reward = stage("add.3").reward.copy(cards = emptyList()))
        worlds.copy(
            worlds = worlds.worlds.map { w ->
                if (w.id != "add") w else w.copy(stages = w.stages.flatMap { if (it == "add.3") listOf(it, extra.id) else listOf(it) })
            },
            stages = worlds.stages.flatMap { if (it.id == "add.3") listOf(it, extra) else listOf(it) },
        )
    }

    @Test
    fun numbersFollowThePlaceInTheWorld() {
        val n = worlds.stageNumbers()
        assertEquals("1", n["intro.1"])
        assertEquals("5", n["seed.5"])
        assertEquals("5", n["add.three_add_one"])
        assertEquals("10", n["add.9"])
        assertEquals("c1", n["add.c1"])
        assertEquals("c5", n["add.c5"])
    }

    @Test
    fun anInsertedStagePushesTheLaterNumbers() {
        val n = grown.stageNumbers()
        assertEquals("3", n["add.3"])
        assertEquals("4", n["add.extra"])
        assertEquals("5", n["add.4"])
        assertEquals("11", n["add.9"])
        assertEquals("c1", n["add.c1"])
        // 카드의 출신 표시도 id(add.5)가 아니라 자리를 따른다.
        val comm = Progress.allCards(grown).first { it.card.id == "MyNat.add_comm" }
        assertEquals("덧셈 7", comm.origin)
    }

    @Test
    fun recordsKeepTheirStagesWhenAStageIsInserted() {
        val ids = worlds.worlds.flatMap { it.stages }.filter { stage(it).kind != StageKind.CHALLENGE }.takeWhile { it != "add.4" }
        val records = ids.map {
            StageRecord(it, stage(it).par, hintUsed = false, script = stage(it).solution, contentVersion = worlds.stageVersion(stage(it)), clearedAt = 0)
        }
        val before = Progress.compute(worlds, records)
        val after = Progress.compute(grown, records)
        assertEquals(before.cleared, after.cleared)
        assertEquals(StageStatus.OPEN, after.statusOf("add.extra"))
        assertEquals(StageStatus.LOCKED, after.statusOf("add.4"))
    }

    @Test
    fun stageVersionIgnoresTextAndOtherStages() {
        val s = stage("add.5")
        val v = worlds.stageVersion(s)
        val renamed = s.copy(name = "다른 이름", teaches = "다른 설명", hints = listOf("a", "b", "c"))
        assertEquals(v, worlds.stageVersion(renamed))
        assertEquals(v, grown.stageVersion(s))
        val retold = worlds.copy(cards = worlds.cards.map { it.copy(about = "번역된 설명") })
        assertEquals(v, retold.stageVersion(s))
        // 문구만 바뀌어도 전체 contentVersion 은 바뀌지만, 기록은 낡은 것으로 보지 않는다.
        assertTrue(retold.copy(contentVersion = "changed").isCurrent(s, v))
    }

    /**
     * 손패에 들어가는 카드에는 모두 연산이 적혀 있고, 그 값은 식에서 읽은 것과 같다(Lean 의 `cardOp` 와 [CardOp.ofStatement] 가 같은 규칙).
     * 연산은 카드를 묶는 표시일 뿐이라 바뀌어도 기록은 낡지 않는다.
     */
    @Test
    fun everyPlayableCardSaysItsOperation() {
        val wrong = worlds.cards.filter { it.playable && CardOp.of(it.op) != CardOp.ofStatement(it.statement) }
        assertEquals(emptyList<String>(), wrong.map { "${it.name}: ${it.op}" })
        assertTrue(worlds.cards.filterNot { it.playable }.all { it.op.isEmpty() })
        // 흩어져 있던 카드가 연산을 따라 모인다: 씨앗 월드의 add_zero, 소거 월드의 지우개, 거듭제곱 월드의 mul_left_comm.
        fun op(name: String) = CardOp.of(worlds.cards.first { it.name == name }.op)
        // 닮은 꼴의 map_one(f 1 = 1)은 기호가 없어도 곱셈 카드다. 대수 나무의 손패에 add 탭이 생기지 않는다.
        assertEquals(CardOp.MUL, op("map_one"))
        assertTrue(worlds.cards.filter { it.id.startsWith("Grp.") && it.playable }.none { CardOp.of(it.op) == CardOp.ADD })
        // 집합 카드(`A ∩ B ⊆ A`)도 기호 없이 논리 카드다. 집합 월드의 손패에 add 탭이 생기지 않는다.
        assertEquals(CardOp.LOGIC, op("inter_subset_left"))
        assertTrue(worlds.cards.filter { it.id.startsWith("Sets.") && it.playable }.none { CardOp.of(it.op) == CardOp.ADD })
        assertEquals(CardOp.ADD, op("add_zero"))
        assertEquals(CardOp.ADD, op("one_eq_succ_zero"))
        assertEquals(CardOp.ADD, op("add_right_cancel"))
        assertEquals(CardOp.MUL, op("mul_left_comm"))
        assertEquals(CardOp.POW, op("pow_add"))
        assertEquals(CardOp.LOGIC, op("succ_ne_zero"))
        assertEquals(CardOp.LE, op("add_le_add_right"))
        assertEquals(CardOp.DVD, op("le_of_dvd_succ"))
        val s = stage("add.5")
        assertEquals(worlds.stageVersion(s), worlds.copy(cards = worlds.cards.map { it.copy(op = "") }).stageVersion(s))
    }

    @Test
    fun stageVersionChangesWithWhatTheProofDependsOn() {
        val s = stage("add.5")
        val v = worlds.stageVersion(s)
        assertNotEquals(v, worlds.stageVersion(s.copy(statement = s.statement + " ")))
        assertNotEquals(v, worlds.stageVersion(s.copy(tactics = s.tactics + "simp")))
        assertNotEquals(v, worlds.stageVersion(s.copy(cards = s.cards.drop(1))))
        assertNotEquals(v, worlds.copy(lean = "other").stageVersion(s))
        assertFalse(worlds.copy(contentVersion = "changed").isCurrent(s.copy(tactics = s.tactics + "simp"), v))
    }

    @Test
    fun recordsFromBeforeStageVersionsStayCurrentWhileNothingChanged() {
        assertTrue(worlds.isCurrent(stage("seed.1"), worlds.contentVersion))
    }

    /**
     * 곱셈 월드를 더하기 전의 전체 버전으로 적힌 기록은 판마다 "그때 그 판의 버전"으로 읽는다.
     * 그때 있던 판의 정리와 손패는 그대로지만, 게임 규칙이 한 번 바뀌어(2: `rw … at` 이 따로 받는 카드가 됨) 지금은 모두 낡은 것이다.
     */
    @Test
    fun recordsWithTheOldWholeContentVersionAreJudgedStageByStage() {
        val old = "ee9df491cc7018bb"
        // 1.4 에서 덧셈 월드에 더한 판과 그 뒤의 「정돈」 연습 판은 그때 없었다.
        val later = setOf("add.three_add_one", "add.c2", "add.c3", "add.c4", "add.c5", "add.tidy")
        val then = worlds.stages.filter { it.world in setOf("intro", "seed", "add") && it.id !in later }
        assertEquals(20, then.size)
        for (id in later) assertFalse(id, worlds.isCurrent(stage(id), old))
        // 표의 값은 첫 규칙에서의 스테이지 버전이다. 판 자체는 그때와 같다.
        // 입문 5 만은 그 뒤에 정리가 바뀌었다(`a + c = b + d`). 그 판의 옛 기록은 어느 규칙으로 읽어도 낡은 것이다.
        for (s in then) {
            if (s.id == "intro.5") assertNotEquals(s.id, worlds.stageVersion(s, rules = 1), LegacyVersions.stageVersion(old, s.id))
            else assertEquals(s.id, worlds.stageVersion(s, rules = 1), LegacyVersions.stageVersion(old, s.id))
        }
        assertEquals(2, STAGE_RULES_REVISION)
        for (s in then) assertFalse(s.id, worlds.isCurrent(s, old))
        // 지금 규칙으로 적은 기록은 최신이다.
        for (s in then) assertTrue(s.id, worlds.isCurrent(s, worlds.stageVersion(s)))
        // 그때 없던 판의 기록일 수는 없다.
        assertFalse(worlds.isCurrent(stage("mul.1"), old))
        // 그 뒤에 판이 바뀌었다면 낡은 것이다.
        val s = stage("add.5")
        assertFalse(worlds.isCurrent(s.copy(tactics = s.tactics + "simp"), old))
        assertFalse(worlds.isCurrent(s, "0000000000000000"))
    }
}
