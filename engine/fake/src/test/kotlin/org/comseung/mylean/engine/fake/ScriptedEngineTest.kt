package org.comseung.mylean.engine.fake

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.TacticResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScriptedEngineTest {

    private fun state(r: TacticResult): ProofState = (r as TacticResult.Success).state

    /** 들어 있는 녹화본 목록이 golden 폴더와 같다 */
    @Test
    fun bundledListMatchesGoldenFolder() {
        val root = File(System.getProperty("garden.golden") ?: error("garden.golden 이 설정되지 않음"))
        val onDisk = root.walkTopDown().filter { it.isFile && it.extension == "jsonl" }
            .map { it.relativeTo(root).invariantSeparatorsPath.removeSuffix(".jsonl") }.toSet()
        assertEquals(onDisk, ScriptedEngine.bundled.toSet())
        assertEquals(ScriptedEngine.bundled.size, ScriptedEngine.loadBundled().size)
    }

    /** 두 스테이지를 차례로 열어 끝까지 풀고 되돌리기도 된다 */
    @Test
    fun opensTwoLevelsSolvesAndUndoes() = runTest {
        val engine = ScriptedEngine.create()
        assertEquals("4.33.0", engine.start("sample-0").lean)

        val zeroAdd = state(engine.openLevel(OpenLevel(theorem = "MyNat.zero_add")))
        val split = state(engine.runTactic(zeroAdd.id, "induction n with | zero => ?_ | succ d ih => ?_"))
        assertEquals(2, split.goals.size)

        // 다른 스테이지를 열어도 앞 스테이지의 번호와 겹치지 않는다.
        val addComm = state(engine.openLevel(OpenLevel(theorem = "MyNat.add_comm")))
        assertNotEquals(zeroAdd.id, addComm.id)
        assertNotEquals(split.id, addComm.id)
        assertEquals("a + b = b + a", addComm.goals.single().target)

        // 녹화본에 없는 수는 other 오류이고, 상태는 그대로다.
        val wrong = engine.runTactic(split.id, "rw [add_comm]") as TacticResult.Failure
        assertEquals(ErrorKind.OTHER, wrong.error.kind)

        var s = split
        for (tactic in listOf("rw [add_zero]", "rfl", "rw [add_succ]", "rw [ih]", "rfl")) s = state(engine.runTactic(s.id, tactic))
        assertTrue(s.solved)

        // 되돌리기: 예전 번호에서 같은 수를 다시 두면 같은 상태가 나온다. 게임의 rw 는 0 = 0 을 남긴다.
        val again = state(engine.runTactic(split.id, "rw [add_zero]"))
        assertEquals(listOf("zero", "succ"), again.goals.map { it.case })
        assertEquals("0 = 0", again.goals.first().target)

        engine.release()
        assertTrue(engine.runTactic(split.id, "rw [add_zero]") is TacticResult.Failure)
        engine.close()
    }

    /** 식으로 연 판에서 오류 종류가 그대로 온다 */
    @Test
    fun errorKindsComeThroughForStatementLevels() = runTest {
        val engine = ScriptedEngine.create()
        val start = state(engine.openLevel(OpenLevel(statement = "∀ (a : MyNat), a + 0 = a")))
        assertEquals(ErrorKind.PARSE, (engine.runTactic(start.id, "rw [") as TacticResult.Failure).error.kind)
        assertTrue(state(engine.runTactic(start.id, "exact add_zero a")).solved)
        assertTrue(engine.openLevel(OpenLevel(theorem = "MyNat.mul_comm")) is TacticResult.Failure)
    }
}
