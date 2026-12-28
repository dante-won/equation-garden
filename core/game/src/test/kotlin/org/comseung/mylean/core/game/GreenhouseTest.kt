package org.comseung.mylean.core.game

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.RecoveringProofEngine
import org.comseung.mylean.engine.api.StatementCheck
import org.comseung.mylean.engine.api.TheoremSource
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.engine.process.ProcessConnector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * 온실: 내 정리를 적고, 증명하고, 카드로 쓰는 흐름. 설계는 `docs/GREENHOUSE-DESIGN.md`.
 *
 * 앞쪽은 앱이 정하는 규칙([Greenhouse], 손패에 드는 조건)이고, 뒤쪽은 그 흐름을 엔진과 함께 끝까지 돌린다.
 * 진짜 Lean 서버로 도는 것은 서버 경로를 줄 때만 돈다:
 *
 *     ./gradlew :core:game:test -Pgarden.server=$PWD/lean-exp2/garden/.lake/build/bin/garden-repl
 */
class GreenhouseTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun stage(id: String): Stage = worlds.stages.first { it.id == id }

    private fun record(id: String) = StageRecord(id, stage(id).par, hintUsed = false, script = stage(id).solution, contentVersion = worlds.contentVersion, clearedAt = 0)

    /** 덧셈 월드를 보스까지 깬 사람. 온실이 막 열렸다. */
    private val additionDone: List<StageRecord> by lazy {
        listOf("intro", "seed", "add").flatMap { id -> worlds.worlds.first { it.id == id }.stages }
            .filter { stage(it).kind != StageKind.CHALLENGE }.map(::record)
    }

    private fun theorem(
        id: Long,
        name: String,
        statement: String,
        status: CustomStatus = CustomStatus.PROVED,
        uses: List<String> = emptyList(),
        provedAt: Long = id,
        script: List<String> = if (status == CustomStatus.CONJECTURE) emptyList() else listOf("rfl"),
    ) = CustomTheorem(
        id, name, "Garden.Custom.$name", statement, script, status, createdAt = id,
        card = CardFace(statement), uses = uses, provedAt = if (status == CustomStatus.CONJECTURE) 0 else provedAt,
    )

    // ───────────── 이름과 식 ─────────────

    @Test
    fun namesAreCleanedAndSuggested() {
        assertEquals("내_정리", Greenhouse.cleanName("내 정리"))
        assertEquals("ab_1", Greenhouse.cleanName("a+b_1!"))
        assertEquals(Greenhouse.MAX_NAME, Greenhouse.cleanName("가".repeat(40)).length)
        assertEquals("가운데_바꾸기", Greenhouse.bare("«가운데_바꾸기»"))
        assertEquals("lemma1", Greenhouse.bare("lemma1"))

        val some = listOf(theorem(1, "«정리1»", "a + 0 = a"), theorem(2, "«정리3»", "0 + a = a"))
        assertEquals("정리2", Greenhouse.suggestName("정리", some))
        assertEquals("정리4", Greenhouse.suggestName("정리", some, refused = setOf("정리2")))
        assertEquals("lemma1", Greenhouse.suggestName("lemma", some))
    }

    @Test
    fun chipsWriteTheStatementTheWayLeanPrintsIt() {
        var text = ""
        for (chip in listOf("a", "+", "(", "b", "+", "c", ")", "=", "succ", "a")) text = Greenhouse.append(text, chip)
        assertEquals("a + (b + c) = succ a", text)
        assertEquals("a + (b + c) =", Greenhouse.backspace(Greenhouse.backspace(text)))
        assertEquals("a + (b + c", Greenhouse.backspace("a + (b + c)"))
        assertEquals("a + (", Greenhouse.backspace("a + (b"))
        assertEquals("a +", Greenhouse.backspace("a + ("))
        assertEquals("", Greenhouse.backspace("a"))
        assertEquals("", Greenhouse.backspace(""))
        assertEquals(Greenhouse.MAX_STATEMENT, Greenhouse.append("a".repeat(Greenhouse.MAX_STATEMENT), "+").length)
    }

    @Test
    fun chipsFollowTheCardsThePlayerHas() {
        // 덧셈 보스 앞까지: 덧셈 카드뿐이다.
        val early = Greenhouse.chips(Progress.compute(worlds, additionDone.filter { it.stageId != "add.9" }))
        assertEquals(listOf("+", "succ", "(", ")"), early.ops.map { it.text })
        assertEquals(listOf("="), early.relations.map { it.text })
        assertTrue(early.atoms.map { it.text }.containsAll(listOf("a", "b", "c", "0", "1")))
        // 보스를 깨면 곱셈과 뺄셈 월드가 열리며 그 규칙 카드를 받는다. 온실이 열릴 때의 칩이 이것이다.
        val open = Greenhouse.chips(Progress.compute(worlds, additionDone))
        assertEquals(listOf("+", "*", "-", "succ", "(", ")"), open.ops.map { it.text })
        assertEquals(listOf("="), open.relations.map { it.text })

        val everything = Greenhouse.chips(Progress.compute(worlds, worlds.stages.map { record(it.id) }))
        assertTrue(everything.ops.map { it.text }.containsAll(listOf("+", "*", "^", "-")))
        assertTrue(everything.relations.map { it.text }.containsAll(listOf("=", "≠", "≤", "∣", "↔")))
        // ↔ 는 "그리고" 13번에서 배운다. ↔ 가 적힌 카드는 없어서, 그 판을 깼는지로 칩을 낸다.
        assertTrue("↔" !in Greenhouse.chips(Progress.compute(worlds, worlds.stages.filter { it.id != "and.13" }.map { record(it.id) })).relations.map { it.text })

        // 내용(worlds)을 주면 그 전에도 잠긴 칩으로 보이고, 어디서 열리는지 알려 준다(1.15).
        val before = Greenhouse.chips(Progress.compute(worlds, additionDone), worlds).relations
        assertEquals(listOf("=", "↔"), before.map { it.text })
        assertFalse(before[0].locked)
        assertTrue(before[1].locked)
        assertEquals("↔ 기호는 아직 열리지 않았습니다. 월드 \"그리고\" 13번 판을 깨면 쓸 수 있습니다.", before[1].opensAt)
        // 깨면 보통 칩이 된다.
        val after = Greenhouse.chips(Progress.compute(worlds, worlds.stages.map { record(it.id) }), worlds).relations
        assertEquals(1, after.count { it.text == "↔" })
        assertTrue(after.none { it.locked })
    }

    // ───────────── 글자의 종류 (1.15) ─────────────

    @Test
    fun lettersOfOtherSortsAreBoundInFrontOfTheStatement() {
        assertEquals(listOf("x", "A"), Greenhouse.letters("x ∈ Aᶜ → ¬ x ∈ A"))
        assertEquals(listOf("a", "b"), Greenhouse.letters("succ a + b⁻¹ = a"))
        assertEquals(listOf("n1", "x'"), Greenhouse.letters("n1 + x' = 0"))
        // 자연수뿐이면 그대로다. 1.14 까지 저장한 식과 같은 꼴이다.
        assertEquals("a + b = b + a", Greenhouse.leanStatement("a + b = b + a", mapOf("a" to Greenhouse.Sort.NAT)))
        val set = Greenhouse.leanStatement("x ∈ A ∩ B → x ∈ B", mapOf("x" to Greenhouse.Sort.ELEM, "A" to Greenhouse.Sort.SET, "B" to Greenhouse.Sort.SET))
        assertEquals("∀ (x : Sets.U) (A B : Sets.Set Sets.U), x ∈ A ∩ B → x ∈ B", set)
        assertEquals("Sets", Greenhouse.namespaceOf(set))
        val (sorts, body) = Greenhouse.splitStatement(set)
        assertEquals("x ∈ A ∩ B → x ∈ B", body)
        assertEquals(Greenhouse.Sort.SET, sorts["B"])
        // 군과 자연수가 섞이면 군의 이름공간이다(서버의 statementNamespace 와 같은 순서).
        val mixed = Greenhouse.leanStatement("g * 1 = g ∧ n = n", mapOf("g" to Greenhouse.Sort.GROUP, "n" to Greenhouse.Sort.NAT))
        assertEquals("∀ (g : Grp.G), g * 1 = g ∧ n = n", mixed)
        assertEquals("Grp", Greenhouse.namespaceOf(mixed))
        assertEquals("Logic", Greenhouse.namespaceOf("∀ (P Q : Prop), P ∧ Q → P"))
        assertEquals("MyNat", Greenhouse.namespaceOf("a + 0 = a"))
        // 칩의 ⁻¹ 와 ᶜ 는 앞에 붙고, ⌫ 는 그것만 뗀다.
        assertEquals("a⁻¹", Greenhouse.append("a", "⁻¹"))
        assertEquals("a", Greenhouse.backspace("a⁻¹"))
    }

    @Test
    fun aSortOpensWithItsFirstStageAndLettersStartAsNumbers() {
        val early = Progress.compute(worlds, additionDone)
        assertEquals(listOf(Greenhouse.Sort.NAT), Greenhouse.sorts(early))
        assertEquals(Greenhouse.Sort.NAT, Greenhouse.defaultSort("P", Greenhouse.sorts(early)))
        val everything = Progress.compute(worlds, worlds.stages.map { record(it.id) })
        val open = Greenhouse.sorts(everything)
        assertEquals(Greenhouse.Sort.entries.toList(), open)
        assertEquals(Greenhouse.Sort.NAT, Greenhouse.defaultSort("a", open))
        assertEquals(Greenhouse.Sort.PROP, Greenhouse.defaultSort("P", open))
        assertEquals(Greenhouse.Sort.SET, Greenhouse.defaultSort("A", open))
        assertEquals(Greenhouse.Sort.ELEM, Greenhouse.defaultSort("x", open))
        // 열린 종류의 글자가 칩 줄에 생긴다.
        assertTrue(Greenhouse.chips(everything).atoms.map { it.text }.containsAll(listOf("P", "A", "x")))
        assertFalse("P" in Greenhouse.chips(early).atoms.map { it.text })
        // ∈ 가 적힌 카드는 없어서, 원소 종류가 열리면 ∈ 칩을 낸다.
        assertTrue("∈" in Greenhouse.chips(everything).relations.map { it.text })
        assertFalse("∈" in Greenhouse.chips(early).relations.map { it.text })
    }

    /** 군에 대한 내 정리는 군의 판과 군의 온실 손패에만 든다. 자연수의 판에는 들지 않는다. */
    @Test
    fun aTheoremAboutAGroupGoesToGroupHandsOnly() {
        val group = theorem(1, "grp_twice", "∀ (g : Grp.G), g * 1 * 1 = g", uses = listOf("Grp.mul_one"))
        val nat = theorem(2, "nat_plain", "a + 0 = a", uses = listOf("MyNat.add_zero"))
        val progress = Progress.compute(worlds, worlds.stages.map { record(it.id) }, listOf(group, nat))
        fun customIn(id: String) = progress.handFor(stage(id)).filter { it.source == null }.map { it.card.name }.toSet()
        assertEquals(setOf("grp_twice"), customIn("group.5"))
        assertEquals(setOf("nat_plain"), customIn("add.7"))
        assertEquals(emptySet<String>(), customIn("ring.3"))
        val hand = Greenhouse.hand(theorem(3, "grp_next", "∀ (g : Grp.G), g = g", status = CustomStatus.CONJECTURE), progress).map { it.key }
        assertTrue(hand.containsAll(listOf("Grp.mul_one", group.leanName)))
        assertFalse(hand.any { it.startsWith("MyNat.") || it == nat.leanName })
        assertEquals("온실 · 군", progress.customCards.first { it.card.name == "grp_twice" }.origin)
    }

    // ───────────── 목록과 손패 ─────────────

    /** 내 정리는 카테고리의 연산 탭에 콘텐츠의 카드와 함께 놓인다. 처음 카테고리는 식에서 읽고, 바꾸면 그 탭으로 옮겨 간다 */
    @Test
    fun aTheoremSitsInTheTabOfItsCategory() {
        val sum = theorem(1, "my_sum", "a + b + 0 = b + a", uses = listOf("MyNat.add_zero"))
        val grp = theorem(2, "grp_twice", "∀ (g : Grp.G), g * 1 * 1 = g", uses = listOf("Grp.mul_one"))
        assertEquals(CardOp.ADD, sum.category)
        assertEquals(CardOp.MUL, grp.category)
        val records = worlds.stages.map { record(it.id) }
        fun tabsOf(theorems: List<CustomTheorem>, id: String): Map<String, List<String>> {
            val progress = Progress.compute(worlds, records, theorems)
            return Hand.tabs(worlds, Hand.cardsFor(stage(id), progress), emptyList()).associate { tab -> tab.id to tab.cards.map { it.name } }
        }
        val add = Hand.opTab(CardOp.ADD)
        val mul = Hand.opTab(CardOp.MUL)
        var tabs = tabsOf(listOf(sum, grp), "mul.5")
        assertTrue("my_sum" in tabs.getValue(add))
        assertTrue("add_comm" in tabs.getValue(add))
        assertFalse("my_sum" in tabs.getValue(mul))
        // "내 정리" 탭에도 그대로 있다.
        assertEquals(listOf("my_sum"), tabs.getValue(Hand.CUSTOM))
        // 카테고리를 바꾸면 그 탭으로 옮겨 간다.
        val moved = sum.withCategory(CardOp.MUL)
        assertEquals(CardOp.MUL, moved.category)
        tabs = tabsOf(listOf(moved, grp), "mul.5")
        assertFalse("my_sum" in tabs.getValue(add))
        assertTrue("my_sum" in tabs.getValue(mul))
        assertTrue("grp_twice" in tabsOf(listOf(moved, grp), "group.5").getValue(mul))

        // 고를 수 있는 것은 그 분야에서 가진 카드에 나온 연산이다. 자연수에는 역원이 없고 군에는 덧셈이 없다.
        val progress = Progress.compute(worlds, records, listOf(sum, grp))
        val nat = Greenhouse.categories(sum, progress)
        assertTrue(nat.containsAll(listOf(CardOp.ADD, CardOp.SUB, CardOp.MUL, CardOp.POW, CardOp.LOGIC, CardOp.LE, CardOp.DVD)))
        assertFalse(CardOp.INV in nat)
        val group = Greenhouse.categories(grp, progress)
        assertTrue(group.containsAll(listOf(CardOp.MUL, CardOp.INV)))
        assertFalse(CardOp.ADD in group)
        // 덧셈 월드까지만 깬 사람에게는 add, sub, mul 쯤만 보인다. 지금의 카테고리는 언제나 들어 있다.
        val early = Progress.compute(worlds, additionDone, listOf(sum))
        assertFalse(CardOp.DVD in Greenhouse.categories(sum, early))
        assertTrue(CardOp.DVD in Greenhouse.categories(sum.withCategory(CardOp.DVD), early))
        assertEquals("succ", Greenhouse.categoryLabel(CardOp.LOGIC, sum))
        assertEquals("logic", Greenhouse.categoryLabel(CardOp.LOGIC, grp))
    }

    /** 추측일 때 고른 카테고리는 증명해서 카드가 된 뒤에도 그대로다 */
    @Test
    fun provingKeepsTheChosenCategory() = runTest {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        val statement = "a + b + c = a + c + b"
        val check = engine.checkStatement(statement, "swap_mid") as StatementCheck.Accepted
        val guess = store.saveCustomTheorem(
            CustomTheorem(0, check.name!!.written, check.name!!.lean, statement, emptyList(), CustomStatus.CONJECTURE, createdAt = 1, card = check.card ?: CardFace(check.statement))
                .withCategory(CardOp.MUL),
        )
        val progress = Progress.compute(worlds, additionDone, store.customTheorems())
        val session = ProofSession(engine, worlds, Greenhouse.stageFor(guess, progress), Greenhouse.hand(guess, progress), store, custom = guess)
        session.open(resume = true)
        for (line in listOf("rw [add_assoc]", "rw [add_comm b c]", "rw [← add_assoc]", "rfl")) session.submit(line)
        val proved = store.customTheorems().single()
        assertEquals(CustomStatus.PROVED, proved.status)
        assertEquals(CardOp.MUL, proved.category)
        assertEquals("mul", session.state.value.clear!!.custom?.op)
        session.close()
    }

    @Test
    fun aTheoremUsedByAnotherCannotBeDeletedFirst() {
        val base = theorem(1, "base", "a + 0 = a")
        val user = theorem(2, "user", "a + 0 + 0 = a", uses = listOf(base.leanName))
        val guess = theorem(3, "guess", "a = a", status = CustomStatus.CONJECTURE, uses = listOf(base.leanName))
        val all = listOf(base, user, guess)
        assertEquals(listOf(user), Greenhouse.dependents(base, all))
        assertTrue(Greenhouse.dependents(user, all).isEmpty())
        assertTrue(Greenhouse.back(base, all, worlds).note.orEmpty().contains("user"))
        assertNull(Greenhouse.back(guess, all, worlds).proofTitle)
        assertEquals(listOf("guess", "base", "user"), Greenhouse.listOrder(all).map { it.name })
    }

    @Test
    fun replayGoesInTheOrderTheoremsWereProved() {
        val late = theorem(1, "late", "a = a", provedAt = 30)
        val early = theorem(2, "early", "a = a", provedAt = 10)
        val failed = theorem(3, "failed", "a = a", status = CustomStatus.RECHECK_FAILED, provedAt = 20)
        val guess = theorem(4, "guess", "a = a", status = CustomStatus.CONJECTURE)
        assertEquals(listOf("early", "failed", "late"), Greenhouse.replayOrder(listOf(late, early, failed, guess)).map { it.name })
    }

    /**
     * 내 정리는 그 증명에 쓴 카드를 모두 쓸 수 있는 판에서만 손패에 든다. 다른 내 정리를 거쳐 쓴 것까지 따진다.
     * 판에서 못 쓰는 카드는 그 판이 증명하려는 정리 하나뿐이라, 그 정리로 증명한 내 정리만 그 판에서 빠진다.
     */
    @Test
    fun aTheoremEntersOnlyTheHandsThatHoldEveryCardItsProofUsed() {
        val swap = theorem(1, "swap", "a + b + c = a + c + b", uses = listOf("MyNat.add_assoc", "MyNat.add_comm"))
        val onTop = theorem(2, "onTop", "a + b + 0 = a + 0 + b", uses = listOf(swap.leanName))
        val plain = theorem(3, "plain", "a + 0 + 0 = a", uses = listOf("MyNat.add_zero"))
        val guess = theorem(4, "guess", "a = a", status = CustomStatus.CONJECTURE)
        val progress = Progress.compute(worlds, additionDone, listOf(swap, onTop, plain, guess))

        fun customIn(id: String) = progress.handFor(stage(id)).filter { it.source == null }.map { it.card.name }.toSet()
        // add.7 과 add.2 의 손패에는 add_comm 과 add_assoc 이 있다(뒤에서 얻은 카드도 앞 판에서 쓴다).
        assertEquals(setOf("swap", "onTop", "plain"), customIn("add.7"))
        assertEquals(setOf("swap", "onTop", "plain"), customIn("add.2"))
        // add_comm 을 증명하는 add.5 에는 add_comm 이 없다. 그것으로 증명한 swap 과, swap 으로 증명한 onTop 도 들지 않는다.
        assertEquals(setOf("plain"), customIn("add.5"))
        // 온실에서는 가진 카드 전부와 증명된 내 정리 전부를 쓴다. 지금 증명하려는 정리 자신은 빼고.
        val hand = Greenhouse.hand(onTop, progress).map { it.key }
        assertTrue(hand.containsAll(listOf("MyNat.add_comm", swap.leanName, plain.leanName)))
        assertFalse(onTop.leanName in hand)
        assertFalse(guess.leanName in hand)
        // 쓰던 정리가 사라지면(지워졌거나 다시 확인에 실패) 그것을 쓴 정리도 판에는 들지 않는다.
        val broken = Progress.compute(worlds, additionDone, listOf(swap.copy(status = CustomStatus.RECHECK_FAILED), onTop, plain))
        assertEquals(setOf("plain"), broken.handFor(stage("add.7")).filter { it.source == null }.map { it.card.name }.toSet())
    }

    // ───────────── 끝에서 끝까지 ─────────────

    /** 식을 검사해 추측으로 적고, 증명 화면의 세션으로 끝까지 푼다. 저장소에 남은 정리를 돌려준다. */
    private suspend fun declareAndProve(
        engine: ProofEngine,
        store: ProgressStore,
        records: List<StageRecord>,
        name: String,
        statement: String,
        script: List<String>,
    ): Pair<ProofSession, CustomTheorem> {
        val check = engine.checkStatement(statement, name) as StatementCheck.Accepted
        val names = check.name!!
        val guess = store.saveCustomTheorem(
            CustomTheorem(0, names.written, names.lean, statement, emptyList(), CustomStatus.CONJECTURE, createdAt = 1, card = check.card ?: CardFace(check.statement)),
        )
        val progress = Progress.compute(worlds, records, store.customTheorems())
        val session = ProofSession(engine, worlds, Greenhouse.stageFor(guess, progress), Greenhouse.hand(guess, progress), store, custom = guess)
        session.open(resume = true)
        for (line in script) session.submit(line)
        return session to store.customTheorems().first { it.id == guess.id }
    }

    /** 가짜 엔진으로: 다 풀면 클리어 기록이 아니라 카드가 생기고, 풀던 수는 지워진다. */
    @Test
    fun provingAConjectureTurnsItIntoACard() = runTest {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        val script = listOf("rw [add_assoc]", "rw [add_comm b c]", "rw [← add_assoc]", "rfl")
        val (session, proved) = declareAndProve(engine, store, additionDone, "swap_mid", "a + b + c = a + c + b", script)

        val clear = session.state.value.clear!!
        assertEquals(proved.leanName, clear.custom?.id)
        assertEquals(CustomStatus.PROVED, proved.status)
        assertEquals(script, proved.script)
        assertTrue(proved.provedAt > 0)
        assertTrue(store.records().isEmpty())
        assertTrue(store.drafts().isEmpty())
        // 이제 손패에 든다.
        val progress = Progress.compute(worlds, additionDone, store.customTheorems())
        assertTrue(progress.customCards.any { it.card.id == proved.leanName })
        session.close()
    }

    /** 온실의 증명 화면은 판과 같은 기본 탭으로 열린다. 추천 탭도 힌트도 없다 */
    @Test
    fun theGreenhouseOpensWithoutHints() = runTest {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        val (session, _) = declareAndProve(engine, store, additionDone, "swap_mid", "a + b + c = a + c + b", emptyList())
        val now = session.state.value
        assertEquals(0, now.hintLevels)
        assertFalse(now.hintUsed)
        assertEquals(Hand.HERE, now.currentTab?.id)
        // 힌트를 불러도 아무 일도 없다(화면에는 단추가 없다).
        session.hint()
        assertNull(session.state.value.hintText)
        assertFalse(session.state.value.hintUsed)
        session.close()
    }

    /** 가짜 엔진으로: 중간에 나가면 추측으로 남고, 둔 수는 그 정리의 이름으로 저장된다. */
    @Test
    fun leavingHalfwayKeepsTheMovesUnderTheTheoremsDraft() = runTest {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        val (session, guess) = declareAndProve(engine, store, additionDone, "swap_mid", "a + b + c = a + c + b", listOf("rw [add_assoc]"))
        assertNull(session.state.value.clear)
        assertEquals(CustomStatus.CONJECTURE, guess.status)
        assertEquals(listOf(guess.draftId), store.drafts().map { it.stageId })
        assertTrue(Greenhouse.isDraftId(guess.draftId))
        session.close()
    }

    /** 가짜 엔진도 반쯤 적은 식은 거절한다. 화면 테스트(GreenhouseScreenTest)가 이것에 기댄다. */
    @Test
    fun theFakeEngineRefusesAHalfWrittenStatement() = runTest {
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        assertTrue(engine.checkStatement("a + b =", "lemma1") is StatementCheck.Rejected)
        assertTrue(engine.checkStatement("a + b", "lemma1") is StatementCheck.Rejected)
        assertTrue(engine.checkStatement("a + b = b + a", "lemma1") is StatementCheck.Accepted)
    }

    private val server: String? = System.getProperty("garden.server")

    private fun realEngine(): RecoveringProofEngine {
        val project = File(server!!).absoluteFile.parentFile?.parentFile?.parentFile?.parentFile?.takeIf { File(it, "lean-toolchain").exists() }
        return RecoveringProofEngine(ProcessConnector(listOf(server, "--ir", "sig"), workDir = project, onStderr = { System.err.println("lean: $it") }))
    }

    /**
     * 진짜 Lean 으로: 한글 이름의 정리를 적어 증명하고, 그 카드를 덧셈 7에서 카드로 조립해 두고,
     * 그 위에 정리를 하나 더 쌓고, 서버를 새로 띄워 저장된 정리를 순서대로 되살린다.
     */
    @Test
    fun aKoreanNamedTheoremIsProvedUsedAndBroughtBackByTheRealServer() = runBlocking<Unit> {
        assumeTrue("garden.server 가 없어 건너뜀", server != null)
        val engine = realEngine()
        engine.start(worlds.contentVersion)
        val store = InMemoryProgressStore()

        // 이름과 식을 따로 답한다.
        val taken = engine.checkStatement("a + b = b + a", "add_comm") as StatementCheck.Accepted
        assertEquals(ErrorKind.NAME_TAKEN, taken.nameProblem?.kind)
        assertTrue(engine.checkStatement("a + b =", "가운데") is StatementCheck.Rejected)

        val (first, swap) = declareAndProve(
            engine, store, additionDone, "가운데_바꾸기", "a + b + c = a + c + b",
            listOf("rw [add_assoc]", "rw [add_comm b c]", "rw [← add_assoc]", "rfl"),
        )
        assertEquals("«가운데_바꾸기»", swap.name)
        assertEquals("Garden.Custom.«가운데_바꾸기»", swap.leanName)
        assertEquals(CustomStatus.PROVED, swap.status)
        assertEquals(listOf("MyNat.add_assoc", "MyNat.add_comm"), swap.uses.sorted())
        assertEquals("a + b + c = a + c + b", first.state.value.clear?.custom?.statement)
        first.close()

        // 덧셈 7(add_right_comm)의 손패에 들고, 카드로 조립한 줄이 그대로 Lean 에 통한다.
        val progress = Progress.compute(worlds, additionDone, store.customTheorems())
        val seven = stage("add.7")
        val play = ProofSession(engine, worlds, seven, Hand.cardsFor(seven, progress), InMemoryProgressStore())
        play.open()
        val card = play.state.value.tabs.first { it.id == Hand.ALL }.cards.first { it.key == swap.leanName }
        play.selectTactic("rw")
        play.putCard(card)
        assertEquals("rw [«가운데_바꾸기»]", play.state.value.input)
        play.apply()
        play.submit("rfl")
        assertNotNull("내 정리 카드로 덧셈 7이 풀리지 않음: ${play.state.value.message}", play.state.value.clear)
        play.close()

        // 내 정리를 써서 정리를 하나 더 만든다.
        val (second, onTop) = declareAndProve(
            engine, store, additionDone, "lemma_top", "a + b + 0 = a + 0 + b", listOf("rw [«가운데_바꾸기»]", "rfl"),
        )
        assertEquals(CustomStatus.PROVED, onTop.status)
        assertEquals(listOf(swap.leanName), onTop.uses)
        assertEquals(listOf(onTop), Greenhouse.dependents(swap, store.customTheorems()))
        second.close()
        engine.close()

        // 앱을 다시 켠다: 증명한 순서대로 다시 등록하면 둘 다 통과한다. 순서를 뒤집으면 뒤의 것이 실패한다.
        val replay = Greenhouse.replayOrder(store.customTheorems()).map { TheoremSource(it.leanName, it.statement, it.script) }
        val again = realEngine()
        assertTrue(again.start(worlds.contentVersion, replay).failedTheorems.isEmpty())
        again.close()
        val reversed = realEngine()
        assertEquals(listOf(onTop.leanName), reversed.start(worlds.contentVersion, replay.reversed()).failedTheorems.map { it.name })
        reversed.close()
    }

    /** 진짜 Lean 으로(1.15): 군과 집합의 글자로 적은 정리를 그 나무의 카드로 증명하고, 군의 판에서 쓴다. */
    @Test
    fun theoremsAboutAGroupAndSetsAreProvedByTheRealServer() = runBlocking<Unit> {
        assumeTrue("garden.server 가 없어 건너뜀", server != null)
        val engine = realEngine()
        engine.start(worlds.contentVersion)
        val store = InMemoryProgressStore()
        val everything = worlds.stages.map { record(it.id) }

        // 다른 나무의 카드 이름도 새 정리의 이름으로 쓸 수 없다(내 정리는 이제 모든 나무에서 열려 있다).
        val clash = engine.checkStatement("∀ (g : Grp.G), g = g", "inv_inv") as StatementCheck.Accepted
        assertEquals(ErrorKind.NAME_TAKEN, clash.nameProblem?.kind)
        assertEquals("g * 1 * 1 = g", (engine.checkStatement("∀ (g : Grp.G), g * 1 * 1 = g", "grp_twice") as StatementCheck.Accepted).card?.statement)

        val (first, twice) = declareAndProve(
            engine, store, everything, "grp_twice", "∀ (g : Grp.G), g * 1 * 1 = g", listOf("rw [mul_one]", "rw [mul_one]", "rfl"),
        )
        assertEquals("군의 카드로 증명되지 않음: ${first.state.value.message}", CustomStatus.PROVED, twice.status)
        assertEquals(listOf("Grp.mul_one"), twice.uses)
        first.close()

        val (second, swap) = declareAndProve(
            engine, store, everything, "inter_flip", "∀ (x : Sets.U) (A B : Sets.Set Sets.U), x ∈ A ∩ B → x ∈ B ∩ A",
            listOf("cases h", "constructor", "exact h2", "exact h"),
        )
        assertEquals("집합의 정리가 증명되지 않음: ${second.state.value.message}", CustomStatus.PROVED, swap.status)
        assertEquals("x ∈ A ∩ B → x ∈ B ∩ A", swap.card.statement)
        second.close()

        // 군 5번(아무 군의 판)의 손패에 들고, 줄에 짧은 이름으로 쓴다.
        val progress = Progress.compute(worlds, everything, store.customTheorems())
        val five = stage("group.5")
        assertTrue(Hand.cardsFor(five, progress).any { it.key == twice.leanName })
        engine.close()

        // 다시 켜도 그대로 되살아난다.
        val replay = Greenhouse.replayOrder(store.customTheorems()).map { TheoremSource(it.leanName, it.statement, it.script) }
        val again = realEngine()
        assertTrue(again.start(worlds.contentVersion, replay).failedTheorems.isEmpty())
        again.close()
    }
}
