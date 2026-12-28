package org.comseung.mylean.core.game

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.engine.api.EngineError
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.UseOp
import org.comseung.mylean.engine.fake.ScriptedEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * `use` 카드의 길을 진짜 서버가 녹화한 응답으로 돌린다(값 제시 시험장).
 * 빈칸 식, 칩 목록, 미리보기는 모두 서버가 준 것이고, 앱은 누른 칩을 문자열로 이어 붙일 뿐이다.
 */
class UseCardTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    /** [first] 는 판을 연 뒤 먼저 두는 수: 가정에서 수를 꺼내 두어야 값의 재료가 생기는 판에 쓴다. */
    private suspend fun open(id: String, vararg first: String): ProofSession {
        val engine = ScriptedEngine.forStages(listOf(id)).also { it.start(worlds.contentVersion) }
        return ProofSession(engine, worlds, worlds.stages.first { it.id == id }).also { session ->
            session.open()
            for (line in first) session.submit(line)
        }
    }

    private val ProofSession.now: ProofUiState get() = state.value

    private fun ProofSession.op(text: String): UseOp = now.witness!!.ops.first { it.text == text }

    /** 목표가 수를 물으면 서버가 빈칸 식과 칩을 붙여 보내고, use 버튼이 밝다 */
    @Test
    fun theServerSendsTheBlankAndTheChips() = runTest {
        val session = open("inequality.5", "obtain h") // hc : a + c = b ⊢ a ≤ succ b
        val witness = session.now.witness
        assertNotNull(witness)
        assertEquals("☐", witness!!.blank)
        assertEquals("a + ☐ = succ b", witness.body)
        // 가정 hc 는 수가 아니라서 재료에 없다.
        assertEquals(listOf("a", "b", "c"), witness.vars)
        assertEquals(listOf("0", "1", "2"), witness.nums)
        assertEquals(listOf("+" to false, "*" to false, "succ" to true), witness.ops.map { it.text to it.isPrefix })
        assertFalse(session.now.tactics.first { it.name == "use" }.dim)
        // 카드를 올리기 전에는 빈칸 식도 칩도 보이지 않는다.
        assertFalse(session.now.using)
    }

    /** 칩으로 use b 를 만들면 적용 전에 바뀔 목표가 보이고, 적용하면 그 목표가 된다 */
    @Test
    fun chipsBuildTheValueAndPreviewTheGoal() = runTest {
        val session = open("inequality.1") // a ≤ a + b
        session.selectTactic("use")
        assertTrue(session.now.using)
        assertEquals("use ☐", session.now.input)
        assertNull(session.now.usePreview)

        // 빈칸이 남은 채로는 적용되지 않는다.
        session.apply()
        assertEquals(Messages.USE_INCOMPLETE, session.now.message?.text)
        assertTrue(session.now.log.isEmpty())

        session.useAtom("b")
        assertEquals("use b", session.now.input)
        assertEquals("a + b = a + b", session.now.usePreview?.target)
        // 미리보기는 수가 아니다. 목표는 그대로다.
        assertEquals("a ≤ a + b", session.now.goals.single().target)
        assertTrue(session.now.log.isEmpty())

        session.apply()
        assertNull(session.now.message)
        assertEquals("a + b = a + b", session.now.goals.single().target)
        assertEquals(listOf("use b"), session.now.log)

        session.selectTactic("rfl")
        session.apply()
        assertEquals(1, session.now.clear?.stars)
    }

    /** 틀린 값도 미리보기가 나오고 적용된다. 맞는지는 말해 주지 않는다 */
    @Test
    fun aWrongValueIsNotFlagged() = runTest {
        val session = open("inequality.1")
        session.selectTactic("use")
        session.useAtom("1")
        assertEquals("a + 1 = a + b", session.now.usePreview?.target)
        assertNull(session.now.message)
        session.apply()
        assertNull(session.now.message)
        assertEquals("a + 1 = a + b", session.now.goals.single().target)
    }

    /** 값을 고치면 예전 미리보기는 사라진다 */
    @Test
    fun editingTheValueDropsTheOldPreview() = runTest {
        val session = open("inequality.1")
        session.selectTactic("use")
        session.useAtom("b")
        assertNotNull(session.now.usePreview)
        session.useBack()
        assertEquals("use ☐", session.now.input)
        assertNull(session.now.usePreview)
        // 녹화에 없는 값은 미리보기 없이도 조립된다. 미리보기는 없어도 둘 수 있다.
        session.useAtom("a")
        assertEquals("use a", session.now.input)
        assertNull(session.now.usePreview)
    }

    /** succ 칩은 앞에 붙는다: succ, c 를 누르면 use succ c */
    @Test
    fun prefixChipsWrapTheValue() = runTest {
        val session = open("inequality.5", "obtain h")
        session.selectTactic("use")
        session.useOp(session.op("succ"))
        assertEquals("use succ ☐", session.now.input)
        session.useAtom("c")
        assertEquals("use succ c", session.now.input)
        assertEquals("a + succ c = succ b", session.now.usePreview?.target)
        session.apply()
        assertEquals(listOf("obtain h", "use succ c"), session.now.log)
    }

    /** d, +, e 를 눌러 use d + e 를 만든다 */
    @Test
    fun infixChipsJoinTwoValues() = runTest {
        val session = open("inequality.6", "obtain h1", "obtain h2")
        session.selectTactic("use")
        session.useAtom("d")
        session.useOp(session.op("+"))
        assertEquals("use d + ☐", session.now.input)
        assertNull(session.now.usePreview)
        session.useAtom("e")
        assertEquals("use d + e", session.now.input)
        assertEquals("a + (d + e) = c", session.now.usePreview?.target)
        session.apply()
        assertEquals("a + (d + e) = c", session.now.goals.single().target)
    }

    /** 목표가 등식이 된 뒤에는 use 버튼이 흐리고, 눌러도 조립대에 오르지 않는다 */
    @Test
    fun useIsDimWhenTheGoalAsksForNothing() = runTest {
        val session = open("inequality.1")
        session.submit("use b")
        assertNull(session.now.witness)
        assertTrue(session.now.tactics.first { it.name == "use" }.dim)
        session.selectTactic("use")
        assertEquals(Messages.USE_NO_WITNESS, session.now.message?.text)
        assertNull(session.now.draft.tactic)
        assertFalse(session.now.using)
    }

    /** 입력줄에 직접 친 use 는 조립대를 열지 않는다. 카드 길과 따로다 */
    @Test
    fun typedUseStaysInTheInputLine() = runTest {
        val session = open("inequality.1")
        session.onInputChanged("use b")
        assertFalse(session.now.using)
        assertNull(session.now.draft.value)
        session.apply()
        assertEquals(listOf("use b"), session.now.log)
    }

    /** use 가 없는 판에는 버튼도 없다. 등식 월드의 화면은 그대로다 */
    @Test
    fun stagesWithoutUseShowNoButton() = runTest {
        val session = open("seed.2")
        assertTrue(session.now.tactics.none { it.name == "use" })
        assertNull(session.now.witness)
    }

    /** 서버가 값을 막으면 서버의 문장을 그대로 보여 준다 */
    @Test
    fun valueErrorsShowTheServersSentence() {
        val message = Messages.describe(
            EngineError(ErrorKind.VALUE_INVALID, "값에는 화면의 문자와 숫자, +, *, succ 만 쓸 수 있습니다", name = "use"),
            TacticCommand.Raw("use a - b"),
            emptyList(),
        )
        assertEquals("값에는 화면의 문자와 숫자, +, *, succ 만 쓸 수 있습니다", message.text)
        assertTrue(message.bad)
    }
}
