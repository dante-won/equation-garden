package org.comseung.mylean.core.model.tactic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticCommandTest {

    private fun card(name: String, vararg args: String) = TermRef.Card(name, args.toList())

    /** 아키텍처 문서의 표에 있는 다섯 줄 */
    @Test
    fun rendersTheExamplesInTheArchitectureDoc() {
        assertEquals(
            "rw [add_succ] at h",
            TacticCommand.Rw(listOf(RwRule(card("add_succ"))), at = Location.Hyp("h")).render(),
        )
        assertEquals(
            "rw [← add_comm b c]",
            TacticCommand.Rw(listOf(RwRule(card("add_comm", "b", "c"), reverse = true))).render(),
        )
        assertEquals(
            "nth_rw 2 [add_zero]",
            TacticCommand.Rw(listOf(RwRule(card("add_zero"))), occurrence = 2).render(),
        )
        assertEquals("induction n", TacticCommand.Induction("n").render())
        assertEquals(
            "simp only [add_comm, add_assoc, add_left_comm]",
            TacticCommand.Tidy(listOf("add_comm", "add_assoc", "add_left_comm")).render(),
        )
    }

    @Test
    fun rendersTheRest() {
        assertEquals("rfl", TacticCommand.Rfl.render())
        assertEquals("rw [h]", TacticCommand.Rw(listOf(RwRule(TermRef.Hyp("h")))).render())
        assertEquals(
            "rw [add_zero, ← ih]",
            TacticCommand.Rw(listOf(RwRule(card("add_zero")), RwRule(TermRef.Hyp("ih"), reverse = true))).render(),
        )
        assertEquals("rw [add_comm (b + c) a]", TacticCommand.Rw(listOf(RwRule(card("add_comm", "b + c", "a")))).render())
        assertEquals("exact add_zero a", TacticCommand.Exact(card("add_zero", "a")).render())
        assertEquals("apply h", TacticCommand.Apply(TermRef.Hyp("h")).render())
        assertEquals("intro a b", TacticCommand.Intro(listOf("a", "b")).render())
        assertEquals("cases h", TacticCommand.Cases("h").render())
        assertEquals("use 2", TacticCommand.Use("2").render())
        assertEquals("obtain ⟨x, hx⟩ := h", TacticCommand.Obtain(listOf("x", "hx"), "h").render())
        assertEquals("left", TacticCommand.Left.render())
        assertEquals("right", TacticCommand.Right.render())
        assertEquals("contradiction", TacticCommand.Contradiction.render())
        assertEquals("repeat rw [add_comm]", TacticCommand.Raw("  repeat rw [add_comm] ").render())
    }

    /** 친 줄을 읽었다가 다시 쓰면 같은 줄이 나온다 */
    @Test
    fun parsesWhatItRenders() {
        val hyps = setOf("h", "ih")
        val lines = listOf(
            "rfl",
            "rw [add_succ]",
            "rw [← one_eq_succ_zero]",
            "rw [h]",
            "rw [ih] at h",
            "rw [add_comm b c]",
            "rw [← add_comm (b + c) a] at h",
            "rw [add_zero, ← ih]",
            "nth_rw 2 [two_eq_succ_one]",
            "nth_rw 1 [← add_zero] at h",
            "induction n",
            "cases h",
            "exact add_zero a",
            "apply h",
            "intro a b",
            "use 2",
            "obtain ⟨x, hx⟩ := h",
            "left",
            "right",
            "contradiction",
            "simp only [add_comm, add_assoc]",
        )
        for (line in lines) {
            val command = TacticParser.parse(line, hyps)
            assertTrue("트리로 읽혀야 함: $line", command !is TacticCommand.Raw)
            assertEquals(line, command.render())
            assertEquals(command, TacticParser.parse(command.render(), hyps))
        }
    }

    /** 띄어쓰기와 `<-` 는 달라도 같은 트리가 된다 */
    @Test
    fun normalisesSpacingAndAsciiArrow() {
        val want = TacticCommand.Rw(listOf(RwRule(card("add_succ"), reverse = true)), Location.Hyp("h"))
        for (line in listOf("rw [← add_succ] at h", "rw[<-add_succ]at h", "  rw  [ <- add_succ ]  at  h ", "rw [←add_succ] at h")) {
            assertEquals(line, want, TacticParser.parse(line))
        }
        assertEquals("rw [← add_succ] at h", want.render())
    }

    /** 가정 이름은 가정으로, 그 밖의 이름은 카드로 읽는다 */
    @Test
    fun tellsHypothesesFromCards() {
        assertEquals(
            TacticCommand.Rw(listOf(RwRule(TermRef.Hyp("h")))),
            TacticParser.parse("rw [h]", hyps = setOf("h")),
        )
        assertEquals(TacticCommand.Rw(listOf(RwRule(card("h")))), TacticParser.parse("rw [h]"))
    }

    /** 읽지 못한 줄은 Raw 로 남아 그대로 Lean 에 간다 */
    @Test
    fun keepsUnreadableLinesAsRaw() {
        for (line in listOf(
            "rw [",
            "rw []",
            "rw [add_succ",
            "rw [add_succ] at",
            "rw [add_succ] in h",
            "rw [a + b]",
            "nth_rw x [add_zero]",
            "nth_rw 0 [add_zero]",
            "induction n with | zero => ?_ | succ d ih => ?_",
            "repeat rw [add_comm]",
            "simp",
            "sorry",
            "rw [☐]",
        )) {
            assertEquals(TacticCommand.Raw(line), TacticParser.parse(line))
        }
        assertEquals(TacticCommand.Raw(""), TacticParser.parse("   "))
    }

    /** ↔ 카드나 가정을 `apply` 에 쓸 때는 한쪽 화살표다: → 는 `.mp`, ← 는 `.mpr` */
    @Test
    fun applyTakesOneArrowOfAnIff() {
        assertEquals("apply h.mp", TacticCommand.Apply(TermRef.Hyp("h"), side = IffSide.MP).render())
        assertEquals("apply «뒤집기».mpr at h2", TacticCommand.Apply(card("«뒤집기»"), Location.Hyp("h2"), IffSide.MPR).render())
        assertEquals("apply (foo a b).mp", TacticCommand.Apply(card("foo", "a", "b"), side = IffSide.MP).render())
        for (line in listOf("apply h.mp", "apply «뒤집기».mpr at h2", "apply (foo a b).mp", "apply h")) {
            assertEquals(line, TacticParser.parse(line, setOf("h", "h2")).render())
        }
        assertEquals(TacticCommand.Apply(TermRef.Hyp("h"), side = IffSide.MPR), TacticParser.parse("apply h.mpr", setOf("h")))
    }

    /** 치환: `set c := 식` 은 새 글자와 식을 그대로 들고 다닌다 */
    @Test
    fun setNamesAnExpression() {
        assertEquals("set c := m + n + m", TacticCommand.Set("c", "m + n + m").render())
        assertEquals(TacticCommand.Set("c", "m + n + m"), TacticParser.parse("set c := m + n + m"))
        assertEquals(TacticCommand.Set("D", "A ∩ B"), TacticParser.parse("set  D  :=  A ∩ B"))
        // 식이 없으면 아직 한 줄이 아니다.
        assertEquals(TacticCommand.Raw("set c :="), TacticParser.parse("set c :="))
    }
}
