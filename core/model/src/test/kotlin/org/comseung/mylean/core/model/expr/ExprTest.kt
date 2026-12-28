package org.comseung.mylean.core.model.expr

import org.comseung.mylean.core.model.isNumberType
import org.comseung.mylean.core.model.Worlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExprTest {

    private fun expr(text: String): Expr = Expr.parse(text) ?: error("읽지 못함: $text")

    private fun rw(target: String, card: String, reverse: Boolean = false, occurrence: Int? = null): String {
        val eq = Equation.ofCard(card)!!.let { if (reverse) it.reversed() else it }
        return when (val r = expr(target).rewrite(eq, occurrence)) {
            is Rewrite.Done -> r.result.print()
            else -> r.toString()
        }
    }

    /** Lean 이 쓰는 모양 그대로 읽고 쓴다 */
    @Test
    fun printsWhatLeanPrints() {
        for (text in listOf(
            "a + b = a + b",
            "succ a = succ (succ b)",
            "a + 0 + 0 = a",
            "a + b + c = a + (b + c)",
            "succ a + b = succ (a + b)",
            "a + b + (c + d) = d + b + (c + a)",
            "0 + succ k = succ k",
            "2 + 2 = 4",
            "a * (b + c) = a * b + a * c",
            "a ^ succ n = a ^ n * a",
            "(a * b) ^ succ k = a ^ succ k * b ^ succ k",
        )) {
            assertEquals(text, expr(text).print())
        }
        assertEquals("a + b + c", expr("(a + b) + c").print())
        assertEquals("succ a", expr("succ (a)").print())
    }

    /** 내보낸 worlds.json 의 식은 모두 읽히고 같은 문자열로 다시 써진다 */
    @Test
    fun readsEveryStatementInTheExportedWorlds() {
        val file = File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음"))
        if (!file.exists()) return
        val worlds = Worlds.decode(file.readText())
        val texts = worlds.cards.map { it.statement }.filter { it.isNotEmpty() } +
            worlds.stages.map { it.goal.target } +
            worlds.stages.flatMap { s -> s.goal.hyps.map { it.type }.filter { !isNumberType(it) } }
        assertTrue(texts.size > 20)
        for (text in texts) assertEquals(text, expr(text).print())
    }

    @Test
    fun rejectsBrokenText() {
        for (text in listOf("", "a +", "a + = a", "(a + b", "a + b)", "a = b = c", "∀ a a = a", "∃ , a = a")) {
            assertNull(text, Expr.parse(text))
        }
    }

    /** rw 는 처음 맞는 자리에서 빈 자리를 정하고, 같은 식을 모두 바꾼다 */
    @Test
    fun rewritesLikeLean() {
        assertEquals("a + 0 = a", rw("a + 0 + 0 = a", "a + 0 = a"))
        assertEquals("a = a", rw("a + 0 = a", "a + 0 = a"))
        assertEquals("succ (0 + k) = succ k", rw("0 + succ k = succ k", "a + succ b = succ (a + b)"))
        assertEquals("succ (succ 0) = succ (succ 0)", rw("succ (succ 0) = succ 1", "1 = succ 0"))
        assertEquals("succ 1 = succ 1", rw("succ (succ 0) = succ 1", "1 = succ 0", reverse = true))
        assertEquals("succ 1 + succ 1 = 4", rw("2 + 2 = 4", "2 = succ 1"))
        assertEquals("2 + succ 1 = 4", rw("2 + 2 = 4", "2 = succ 1", occurrence = 2))
        assertEquals("b + a = b + a", rw("a + b = b + a", "a + b = b + a"))
        assertEquals("a + (b + c) = a + c + b", rw("a + b + c = a + c + b", "a + b + c = a + (b + c)"))
    }

    @Test
    fun reportsWhyARewriteFails() {
        assertEquals(Rewrite.NoMatch(expr("a + succ b")), expr("a + 0 = a").rewrite(Equation.ofCard("a + succ b = succ (a + b)")!!))
        // ← add_zero 는 무엇을 a + 0 으로 펼칠지 알 수 없다.
        assertTrue(expr("a = a").rewrite(Equation.ofCard("a + 0 = a")!!.reversed()) is Rewrite.Underdetermined)
        assertEquals(Rewrite.NoSuchOccurrence(2), expr("2 + 2 = 4").rewrite(Equation.ofCard("2 = succ 1")!!, occurrence = 3))
    }

    /** 인자를 주면 그 자리만 맞는다: add_comm b c */
    @Test
    fun appliesExplicitArguments() {
        val comm = Equation.ofCard("a + b = b + a")!!
        val bc = comm.applyArgs(listOf(expr("b"), expr("c")))!!
        assertEquals("a + (c + b) = a + c + b", (expr("a + (b + c) = a + c + b").rewrite(bc) as Rewrite.Done).result.print())
        // 인자 없이는 바깥의 a + (b + c) 가 먼저 맞는다.
        assertEquals("b + c + a = a + c + b", (expr("a + (b + c) = a + c + b").rewrite(comm) as Rewrite.Done).result.print())
        assertNull(comm.applyArgs(listOf(expr("a"), expr("b"), expr("c"))))
    }

    /** 가정의 변수는 그 이름 그대로만 맞는다 */
    @Test
    fun hypothesesMatchRigidly() {
        val ih = Equation.ofHyp("0 + k = k")!!
        assertEquals("succ k = succ k", (expr("succ (0 + k) = succ k").rewrite(ih) as Rewrite.Done).result.print())
        assertTrue(expr("succ (0 + n) = succ n").rewrite(ih) is Rewrite.NoMatch)
    }

    @Test
    fun showsShapesAndSpans() {
        val card = Equation.ofCard("a + succ b = succ (a + b)")!!
        assertEquals("□ + succ □", card.lhs.shape(card.patternVars))
        val (text, spans) = expr("succ (0 + k) = succ k").printWithSpans()
        val match = expr(text).findFirst(expr("0 + k"), emptyList())
        assertNotNull(match)
        val span = spans.first { it.path == match!!.path }
        assertEquals("0 + k", text.substring(span.start, span.end))
    }

    @Test
    fun findsEveryMatchOutsideIn() {
        val comm = Equation.ofCard("a + b = b + a")!!
        val target = expr("a + (b + c) = a + c + b")
        val found = target.findAll(comm.lhs, comm.patternVars).map { it.binding.getValue("a").print() + " | " + it.binding.getValue("b").print() }
        assertEquals(listOf("a | b + c", "b | c", "a + c | b", "a | c"), found)
        assertEquals(target.findFirst(comm.lhs, comm.patternVars), target.findAll(comm.lhs, comm.patternVars).first())
        // 빈칸 하나뿐인 패턴은 어디에나 맞으므로 받지 않는다.
        assertTrue(target.findAll(expr("a"), listOf("a")).isEmpty())
    }

    /** 군의 역원 `⁻¹` 는 값 뒤에 붙는다. 한 덩어리가 아니면 감싸고, 겹쳐 쓸 수 있다 */
    @Test
    fun readsAndWritesInverses() {
        for (text in listOf("a⁻¹", "a⁻¹⁻¹ = a", "(a * b)⁻¹ = b⁻¹ * a⁻¹", "a⁻¹ * (a * b) = b", "a * b * b⁻¹ = a", "1⁻¹ = 1")) {
            assertEquals(text, expr(text).print())
        }
        val inv = expr("(a * b)⁻¹") as Expr.App
        assertEquals("⁻¹", inv.op)
        assertEquals("a * b", inv.args.single().print())
        // 카드의 모양도 역원을 속까지 맞춘다.
        assertEquals("b = b", rw("b⁻¹⁻¹ = b", "a⁻¹⁻¹ = a"))
        assertEquals("1 = 1", rw("b⁻¹ * b = 1", "a⁻¹ * a = 1"))
    }

    /** 집합의 연산은 Lean 과 같은 세기로 묶인다: `∈`, `⊆` 는 비교, `∪` 는 더하기, `∩`, `\\` 는 곱하기, `ᶜ` 는 뒤에 붙는다 */
    @Test
    fun readsAndWritesSets() {
        for (text in listOf(
            "x ∈ A ∩ B", "x ∈ A ∪ B → x ∈ B ∪ A", "A ∩ B ⊆ A", "x ∈ Aᶜ", "(A ∪ B)ᶜ ⊆ Aᶜ ∩ Bᶜ",
            "A ∩ (B ∪ C) = A ∩ B ∪ A ∩ C", "x ∈ A \\ B", "A ∩ B = B ∩ A",
        )) {
            assertEquals(text, expr(text).print())
        }
        val mem = expr("x ∈ A ∩ B") as Expr.App
        assertEquals("∈", mem.op)
        assertEquals("A ∩ B", mem.args[1].print())
        val compl = expr("Aᶜ") as Expr.App
        assertEquals("ᶜ", compl.op)
        assertEquals("A", compl.args.single().print())
    }

    /** `∃ x,` 와 `∀ (x : G),` 는 묶는 말이 통째로 연산 이름이고 뒤의 식이 인자 하나다 */
    @Test
    fun readsAndWritesBinders() {
        for (text in listOf("∃ x, a * x = b", "∀ (x : G), x * x = 1", "∀ (a b : G), ∃ x, a * x = b")) {
            val e = expr(text)
            assertEquals(text, e.print())
            assertTrue(text, e.isBinder())
        }
        val e = expr("∃ x, a * x = b") as Expr.App
        assertEquals("∃ x,", e.op)
        assertEquals("a * x = b", e.args.single().print())
        // 다른 식 안에 놓이면 감싼다.
        assertEquals("(∃ x, a * x = b) → a = b", Expr.App("→", listOf(e, expr("a = b"))).print())
        assertTrue(!expr("a = b").isBinder())
    }

    /** `rw` 는 ↔ 도 등식처럼 쓴다. 양쪽은 명제이고, 식 안의 명제 자리에서 맞는 곳을 찾는다 */
    @Test
    fun anIffRewritesLikeAnEquation() {
        val card = Equation.ofCard("a + 0 = b ↔ a = b")
        assertNotNull(card)
        assertTrue(card!!.iff)
        assertEquals(listOf("a", "b"), card.patternVars)
        val goal = Expr.parse("x + 0 = y ∧ y = x")!!
        assertEquals(listOf(0), goal.findFirst(card.lhs, card.patternVars)?.path)
        val hyp = Equation.ofHyp("x = 0 ↔ y = 0")
        assertTrue(hyp!!.iff)
        assertTrue(hyp.reversed().iff)
        assertTrue(Equation.ofCard("a + 0 = a")?.iff == false)
        assertNull(Equation.ofCard("a = b → b = a"))
    }
}

