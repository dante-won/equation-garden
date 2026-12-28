package org.comseung.mylean.core.game

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.engine.api.Goal
import org.comseung.mylean.engine.api.Hyp
import org.comseung.mylean.engine.fake.RewritingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 카드 서랍의 검색과 묶음(8단계의 끝난 기준 ③)을 가짜 인벤토리 33장으로 고정한다.
 * 장면은 화면 설계의 "카드 서랍" 그대로다: 거듭제곱 6 「곱의 거듭제곱」의 귀납 단계.
 */
class DrawerTest {

    private val worlds = SampleInventory.worlds
    private val cards = SampleInventory.hand
    private val goal = Goal(
        case = "succ",
        hyps = listOf(Hyp("a", "MyNat"), Hyp("b", "MyNat"), Hyp("k", "MyNat"), Hyp("ih", "(a * b) ^ k = a ^ k * b ^ k")),
        target = "(a * b) ^ succ k = a ^ succ k * b ^ succ k",
    )
    private val hyps = Hand.hypsOf(goal)
    private val POW = Hand.opTab(CardOp.POW)
    private val MUL = Hand.opTab(CardOp.MUL)

    private fun view(
        query: String = "",
        filter: String = Drawer.ALL,
        toggled: Set<String> = emptySet(),
        pinned: Set<String> = emptySet(),
        recent: List<String> = emptyList(),
    ) = Drawer.view(worlds, cards, hyps, pinned, recent, DrawerState(query, filter, toggled))

    private fun DrawerView.names(): List<String> = groups.flatMap { g -> g.cards.map { it.name } }

    private fun found(query: String): Set<String> = view(query).names().toSet()

    @Test
    fun thirtyThreeCardsAreGroupedByOperation() {
        val v = view()
        assertEquals(33, v.total)
        assertEquals(33, v.shown)
        // 가정, 그다음 나중에 배우는 연산부터. 씨앗 월드와 덧셈 월드의 카드는 `+` 한 묶음이다.
        // 내 정리는 따로 묶지 않고 제 카테고리의 연산 묶음에 든다(`a * 2 + a = a * 3` 은 mul, `a + b + 0 = b + a` 는 add).
        assertEquals(
            listOf("가정" to 1, "pow" to 7, "mul" to 12, "add" to 13),
            v.groups.map { it.label to it.cards.size },
        )
        // 묶음 안에서는 얻은 순서 그대로: 씨앗 카드가 먼저, 정리는 깬 순서대로.
        assertEquals(
            listOf("pow_zero", "pow_succ", "zero_pow_zero", "pow_one", "one_pow", "pow_two", "pow_add"),
            v.groups[1].cards.map { it.name },
        )
        assertEquals(HandCardKind.SEED, v.groups[1].cards[0].kind)
        assertEquals(HandCardKind.CUSTOM, v.groups.last().cards.last().kind)
        assertEquals("두배_더하기", v.groups.first { it.id == MUL }.cards.last().name)
        // 아직 못 깬 지금 스테이지의 정리와 증명하지 못한 추측은 카드가 아니다.
        assertFalse("mul_pow" in v.names())
        assertFalse("세배는_세번" in v.names())
    }

    @Test
    fun groupTitlesCountTheirCards() {
        val v = view()
        assertEquals("7장", v.groups.first { it.id == POW }.summary)
        assertEquals("12장", v.groups.first { it.id == MUL }.summary)
    }

    @Test
    fun onlyTheNewestWorldStartsOpen() {
        val v = view()
        assertEquals(listOf(Drawer.HYP, POW), v.groups.filter { it.expanded }.map { it.id })
        // 접힌 묶음을 누르면 펴지고, 펴진 묶음을 누르면 접힌다.
        val toggled = view(toggled = setOf(MUL, POW))
        assertEquals(listOf(Drawer.HYP, MUL), toggled.groups.filter { it.expanded }.map { it.id })
        // 접혀 있어도 장수는 그대로 센다.
        assertEquals(33, toggled.shown)
    }

    @Test
    fun filtersCountWhatTheyKeep() {
        val pinned = setOf("MyNat.add_comm", "MyNat.mul_comm", "MyNat.pow_succ", "MyNat.not_owned")
        val recent = listOf("MyNat.mul_one", "MyNat.pow_zero")
        val v = view(pinned = pinned, recent = recent)
        assertEquals(
            listOf("전체" to 33, "가정" to 1, "고정" to 3, "최근" to 2),
            v.filters.map { it.label to it.count },
        )
        assertEquals(listOf("ih"), view(filter = Drawer.HYP).names())
        assertEquals(listOf("pow_succ", "mul_comm", "add_comm"), view(filter = Drawer.PINNED, pinned = pinned).names())
        assertEquals(setOf("pow_zero", "mul_one"), view(filter = Drawer.RECENT, recent = recent).names().toSet())
        // 거르는 중에는 남은 묶음이 모두 펴진다.
        assertTrue(view(filter = Drawer.PINNED, pinned = pinned).groups.all { it.expanded })
    }

    @Test
    fun searchByName() {
        assertEquals(setOf("add_comm", "add_right_comm", "add_left_comm", "mul_comm"), found("comm"))
        assertEquals(setOf("add_comm", "add_right_comm", "add_left_comm", "mul_comm"), found("  COMM "))
        assertEquals(setOf("add_right_comm", "add_left_comm"), found("add comm t"))
        assertEquals(setOf("pow_zero", "pow_succ", "zero_pow_zero", "pow_one", "one_pow", "pow_two", "pow_add"), found("pow"))
        assertEquals(setOf("내_덧셈_마법"), found("마법"))
        assertEquals(setOf("ih"), found("ih"))
        val v = view("comm")
        assertEquals(listOf("mul" to 1, "add" to 3), v.groups.map { it.label to it.cards.size })
        assertTrue(v.groups.all { it.expanded })
        assertEquals(4, v.shown)
        assertEquals(33, v.total)
    }

    @Test
    fun searchByShape() {
        // 곱이 들어 있는 카드 전부: 곱셈 월드 11장, 거듭제곱의 3장, 내 정리 1장, 가정 ih.
        assertEquals(
            setOf(
                "mul_zero", "mul_succ", "mul_one", "zero_mul", "succ_mul", "two_mul", "mul_comm", "one_mul", "mul_add", "add_mul", "mul_assoc",
                "pow_succ", "pow_two", "pow_add", "두배_더하기", "ih",
            ),
            found("□ * □"),
        )
        assertEquals(found("□ * □"), found("□*□"))
        assertEquals(found("□ * □"), found("? * ?"))
        assertEquals(setOf("add_zero", "내_덧셈_마법"), found("□ + 0"))
        assertEquals(setOf("pow_succ"), found("□ ^ succ □"))
        assertEquals(setOf("add_succ", "succ_add"), found("succ (□ + □)"))
        assertEquals(setOf("mul_add"), found("□ * (□ + □)"))
        // 등식 전체도 모양이다.
        assertEquals(setOf("add_comm", "mul_comm"), found("a + b = b + a") + found("a * b = b * a"))
        assertEquals(setOf("add_comm"), found("a + b = b + a"))
    }

    @Test
    fun lettersInAShapeMustAgree() {
        // 같은 글자는 같은 것이어야 한다: a + a 는 두 배 모양만 찾는다.
        assertEquals(setOf("two_mul"), found("a + a"))
        // 다른 글자는 달라도 되고 같아도 된다.
        assertTrue(found("a + b").containsAll(listOf("add_comm", "two_mul", "add_zero")))
        // 숫자는 그대로 맞아야 한다.
        assertEquals(setOf("pow_zero", "zero_pow_zero"), found("□ ^ 0"))
        assertEquals(setOf("zero_pow_zero"), found("0 ^ 0"))
    }

    @Test
    fun aHalfTypedShapeStillNarrows() {
        val typing = found("□ +")
        assertTrue(typing.containsAll(listOf("add_zero", "add_comm", "add_succ")))
        // 0 + n 은 빈칸으로 시작하지 않는다.
        assertFalse("zero_add" in typing)
        assertFalse("pow_zero" in typing)
        assertFalse("mul_comm" in typing)
        // 빈칸 하나는 아무것도 거르지 않는다.
        assertEquals(33, view("□").shown)
    }

    @Test
    fun nothingFoundSaysSo() {
        val v = view("없는카드")
        assertEquals(0, v.shown)
        assertTrue(v.groups.isEmpty())
        assertEquals("'없는카드'에 맞는 카드가 없습니다", v.emptyMessage)
        assertEquals("카드를 길게 누르면 여기에 고정됩니다", view(filter = Drawer.PINNED).emptyMessage)
        assertNull(view().emptyMessage)
    }

    @Test
    fun recentCardsComeFromTheMoveLog() {
        val log = listOf("induction n", "rw [pow_zero, pow_zero, pow_zero]", "rw [mul_one]", "rw [← ih]")
        assertEquals(listOf("hyp:ih", "MyNat.mul_one", "MyNat.pow_zero"), Drawer.recentKeys(log, hyps + cards))
    }

    @Test
    fun cardShapes() {
        fun shape(name: String) = Drawer.shapeOf(cards.first { it.name == name })
        assertEquals("□ + 0", shape("add_zero"))
        assertEquals("□ ^ succ □", shape("pow_succ"))
        assertEquals("(a * b) ^ k", Drawer.shapeOf(hyps.single()))
    }

    /** 같은 장면을 증명 화면의 상태 기계로 돌린다: 가짜 엔진이 가짜 월드의 스테이지를 열고, 서랍이 그 위에서 움직인다. */
    @Test
    fun theProofScreenDrawerOnThirtyThreeCards() = runTest {
        val store = InMemoryProgressStore()
        val session = ProofSession(RewritingEngine(worlds), worlds, SampleInventory.stage, cards, store)
        session.open(resume = true)
        for (line in listOf("induction n", "rw [pow_zero]", "rw [pow_zero]", "rw [pow_zero]", "rw [mul_one]", "rfl")) {
            session.submit(line)
            assertNull("$line: ${session.state.value.message}", session.state.value.message)
        }
        var s = session.state.value
        assertEquals("(a * b) ^ succ k = a ^ succ k * b ^ succ k", s.goals.first().target)
        assertEquals(33, s.handSize)
        assertNull(s.drawer)
        assertEquals(
            listOf("이 월드", "가정", "pow", "mul", "add", "내 정리", "전체"),
            s.tabs.map { it.label },
        )

        session.openDrawer()
        s = session.state.value
        assertEquals(33, s.drawer!!.total)
        assertEquals(listOf(1, 7, 12, 13), s.drawer!!.groups.map { it.cards.size })
        // 손패의 탭에서는 내 정리가 제 탭에도, 카테고리의 연산 탭에도 있다.
        assertEquals(listOf("내_덧셈_마법", "두배_더하기"), s.tabs.first { it.id == Hand.CUSTOM }.cards.map { it.name })
        assertTrue(s.tabs.first { it.id == MUL }.cards.any { it.name == "두배_더하기" })
        assertTrue(s.tabs.first { it.id == Hand.opTab(org.comseung.mylean.core.model.CardOp.ADD) }.cards.any { it.name == "내_덧셈_마법" })
        assertEquals(2, s.drawer!!.filters.first { it.id == Drawer.RECENT }.count)

        session.setDrawerQuery("□ ^ succ □")
        assertEquals(listOf("pow_succ"), session.state.value.drawer!!.groups.flatMap { g -> g.cards.map { it.name } })
        session.setDrawerQuery("")
        session.toggleDrawerGroup(MUL)
        assertTrue(session.state.value.drawer!!.groups.first { it.id == MUL }.expanded)

        val mulComm = cards.first { it.name == "mul_comm" }
        session.togglePin(mulComm)
        session.setDrawerFilter(Drawer.PINNED)
        assertEquals(listOf("mul_comm"), session.state.value.drawer!!.groups.flatMap { g -> g.cards.map { it.name } })
        assertEquals(listOf("mul_comm"), session.state.value.tabs.first { it.id == Hand.PINNED }.cards.map { it.name })

        // 서랍에서 카드를 고르면 조립대에 들어가고 서랍은 접힌다.
        session.putCard(cards.first { it.name == "pow_succ" })
        s = session.state.value
        assertNull(s.drawer)
        assertEquals("rw [pow_succ]", s.input)
        assertNotNull(s.highlight)
        session.apply()
        assertNull(session.state.value.message)
        assertEquals("(a * b) ^ k * (a * b) = a ^ succ k * b ^ succ k", session.state.value.goals.first().target)
        assertEquals(7, store.draft(SampleInventory.STAGE)!!.lines.size)
    }

    /** 세 숫자를 섞지 않는다: 가진 카드 35장, 스테이지에 들고 들어가는 손패 32장, 가정 `ih` 가 붙은 손패 33장. */
    @Test
    fun theSampleCountsAreToldApart() {
        assertEquals(35, SampleInventory.progress.cards.size)
        assertEquals(32, SampleInventory.hand.size)
        assertEquals(3, SampleInventory.progress.cards.count { !it.card.rewritable })
    }

    /**
     * 가정을 `have` 의 카드로 올릴 때의 칸: 전제는 가정 칸, 묶인 글자는 수 칸이다.
     * 전제가 정하는 글자에는 수 칸이 없다(√2 판의 귀납 가정). 서버가 그런 수를 적지 못하게 하기 때문이다.
     */
    @Test
    fun aHypothesisCardAsksOnlyForNumbersItsPremisesDoNotDecide() {
        val ih = Hand.hypSlots("∀ (a b : MyNat), a ≤ k → a * a = 2 * (b * b) → a = 0")
        assertEquals(listOf("a ≤ k", "a * a = 2 * (b * b)"), ih.hyps)
        assertEquals(emptyList<String>(), ih.nums)
        // 전제가 없으면 묶인 글자를 모두 수로 받는다(군 월드의 `∀ (x : G), x * x = 1`).
        assertEquals(listOf("x"), Hand.hypSlots("∀ (x : G), x * x = 1").nums)
        // 전제에 나오지 않는 글자만 남는다.
        assertEquals(listOf("b"), Hand.hypSlots("∀ (a b : MyNat), a ≤ k → a + b = b + a").nums)
        assertEquals(listOf("a = b"), Hand.hypSlots("a = b → b = a").hyps)
    }
}
