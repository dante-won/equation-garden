package org.comseung.mylean.engine.fake

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.StateId
import org.comseung.mylean.engine.api.TacticResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RewritingEngineTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun state(r: TacticResult): ProofState = (r as? TacticResult.Success)?.state ?: error("실패: $r")

    private fun kind(r: TacticResult): ErrorKind = (r as TacticResult.Failure).error.kind

    /** worlds.json 의 모범 풀이가 모든 스테이지에서 통과하고, 첫 목표는 내보낸 값과 같다 */
    @Test
    fun acceptsEveryModelSolution() = runTest {
        val engine = RewritingEngine(worlds)
        assertEquals(worlds.contentVersion, engine.start(worlds.contentVersion).contentVersion)
        // 가정을 다루는 함의 숲은 가짜 엔진의 범위 밖이다(녹화본으로 돌린다).
        val stages = worlds.stages.filter { RewritingEngine.supports(it) }
        // 등식만 다루는 판은 늘기만 한다. 줄었다면 supports 가 판을 잘못 거른 것이다(2026-11-28 에 63판).
        assertTrue("가짜 엔진이 다루는 판이 ${stages.size}개로 줄었음", stages.size >= 63)
        for (stage in stages) {
            var s = state(engine.openLevel(OpenLevel(theorem = stage.theorem, cards = stage.cards, tactics = stage.tactics)))
            assertEquals(stage.id, stage.goal.target, s.goals.single().target)
            assertEquals(stage.id, stage.goal.hyps.map { it.name to it.type }, s.goals.single().hyps.map { it.name to it.type })
            for (line in stage.solution) {
                assertFalse("${stage.id}: $line 전에 끝남", s.done)
                s = state(engine.runTactic(s.id, line))
            }
            assertTrue("${stage.id} 가 끝나지 않음", s.solved)
        }
    }

    /** 귀납법은 프로토콜 golden(designed/06)과 같은 모양으로 갈라진다 */
    @Test
    fun inductionSplitsLikeTheProtocolExample() = runTest {
        val engine = RewritingEngine(worlds)
        val open = state(
            engine.openLevel(OpenLevel(theorem = "MyNat.zero_add", cards = listOf("MyNat.add_zero", "MyNat.add_succ"))),
        )
        val split = state(engine.runTactic(open.id, "induction n"))
        assertEquals(listOf("zero", "succ"), split.goals.map { it.case })
        assertEquals("0 + 0 = 0", split.goals[0].target)
        assertEquals(emptyList<String>(), split.goals[0].hyps.map { it.name })
        assertEquals("0 + succ k = succ k", split.goals[1].target)
        assertEquals(listOf("k" to "MyNat", "ih" to "0 + k = k"), split.goals[1].hyps.map { it.name to it.type })
        assertEquals(listOf("MyNat.add_zero"), engine.applicableCards(split.id, 0))
        assertEquals(listOf("MyNat.add_succ"), engine.applicableCards(split.id, 1))
        // 상태는 바뀌지 않는다: 같은 번호에 다시 두면 같은 결과가 나온다.
        assertEquals(split.goals, state(engine.runTactic(open.id, "induction n")).goals)
    }

    /** 오류 종류는 프로토콜 v1 을 따른다 */
    @Test
    fun classifiesErrors() = runTest {
        val engine = RewritingEngine(worlds)
        val stage = worlds.stages.first { it.id == "seed.4" } // a + 1 = succ a
        val s = state(engine.openLevel(OpenLevel(theorem = stage.theorem, cards = stage.cards, tactics = stage.tactics)))
        assertEquals(ErrorKind.OTHER, kind(engine.runTactic(s.id, "rfl")))
        assertEquals(ErrorKind.REWRITE_NO_MATCH, kind(engine.runTactic(s.id, "rw [add_zero]")))
        assertEquals(ErrorKind.UNKNOWN_NAME, kind(engine.runTactic(s.id, "rw [add_zeroo]")))
        assertEquals(ErrorKind.CARD_NOT_OWNED, kind(engine.runTactic(s.id, "rw [add_comm]")))
        assertEquals("MyNat.add_comm", (engine.runTactic(s.id, "rw [add_comm]") as TacticResult.Failure).error.name)
        assertEquals(ErrorKind.TACTIC_LOCKED, kind(engine.runTactic(s.id, "induction a")))
        // 자리 고르기(nth_rw)는 덧셈 4 에서 여는 따로 된 택틱 카드다.
        assertEquals(ErrorKind.TACTIC_LOCKED, kind(engine.runTactic(s.id, "nth_rw 1 [one_eq_succ_zero]")))
        assertEquals(ErrorKind.TACTIC_LOCKED, kind(engine.runTactic(s.id, "simp only [add_zero]")))
        assertEquals(ErrorKind.PARSE, kind(engine.runTactic(s.id, "rw [")))
        assertEquals(ErrorKind.REWRITE_NO_MATCH, kind(engine.runTactic(s.id, "rw [← add_zero]")))
        assertEquals(ErrorKind.OTHER, kind(engine.runTactic(StateId(999), "rfl")))
        assertEquals(ErrorKind.OTHER, kind(engine.openLevel(OpenLevel(theorem = "MyNat.nope"))))
        // 실패한 수는 상태를 바꾸지 않는다.
        assertEquals("a + succ 0 = succ a", state(engine.runTactic(s.id, "rw [one_eq_succ_zero]")).goals.single().target)
    }

    /** 게임의 rw 는 바꾸기만 한다: 양변이 같아져도 목표가 남고 rfl 로 닫는다 */
    @Test
    fun rwOnlyRewritesAndRflCloses() = runTest {
        val engine = RewritingEngine(worlds)
        val s = state(engine.openLevel(OpenLevel(theorem = "MyNat.add_zero_zero"))) // a + 0 + 0 = a
        val once = state(engine.runTactic(s.id, "rw [add_zero]"))
        assertFalse(once.done)
        assertEquals("a + 0 = a", once.goals.single().target)
        val both = state(engine.runTactic(s.id, "rw [add_zero, add_zero]"))
        assertFalse(both.done)
        assertEquals("a = a", both.goals.single().target)
        val closed = state(engine.runTactic(both.id, "rfl"))
        assertTrue(closed.solved)
        assertEquals(listOf("MyNat.add_zero"), closed.uses)
    }

    /**
     * 진짜 서버와 견준다: 4단계가 녹화한 스테이지 15판의 요청을 그대로 넣으면
     * 목표의 모양, 끝났는지, 맞는 카드 목록, 오류 종류가 녹화된 응답과 같다.
     */
    @Test
    fun agreesWithTheRecordedLeanServer() = runTest {
        val stages = worlds.stages.filter { RewritingEngine.supports(it) }
        val scripts = ScriptedEngine.loadStageRecordings(stages.map { it.id })
        assertEquals(stages.size, scripts.size)
        var compared = 0
        for (script in scripts) {
            val engine = RewritingEngine(worlds)
            val mine = HashMap<Long, StateId>() // 녹화된 번호 → 가짜 엔진의 번호
            for ((request, response) in script.exchanges) {
                fun text(o: JsonObject, key: String) = o[key]?.jsonPrimitive?.content
                fun strings(o: JsonObject, key: String) = o[key]?.jsonArray?.map { it.jsonPrimitive.content }
                val where = "${script.name} ${request["cmd"]} ${text(request, "tactic").orEmpty()}"
                val result = when (text(request, "cmd")) {
                    "openLevel" -> engine.openLevel(
                        OpenLevel(theorem = text(request, "theorem"), cards = strings(request, "cards"), tactics = strings(request, "tactics")),
                    )
                    "runTactic" -> engine.runTactic(mine.getValue(request.getValue("stateId").jsonPrimitive.long), text(request, "tactic")!!)
                    "applicableCards" -> {
                        val cards = engine.applicableCards(mine.getValue(request.getValue("stateId").jsonPrimitive.long), 0)
                        assertEquals(where, strings(response, "cards")!!.toSet(), cards.toSet())
                        compared++
                        continue
                    }
                    else -> continue
                }
                compared++
                if (response.getValue("ok").jsonPrimitive.boolean) {
                    val state = (result as? TacticResult.Success)?.state ?: error("$where: 서버는 받았는데 가짜 엔진은 거절함: $result")
                    mine[response.getValue("stateId").jsonPrimitive.long] = state.id
                    val goals = response.getValue("goals").jsonArray.map { it.jsonObject }
                    assertEquals(where, goals.map { text(it, "target") }, state.goals.map { it.target })
                    assertEquals(where, goals.map { text(it, "case") }, state.goals.map { it.case })
                    assertEquals(
                        where,
                        goals.map { g -> g.getValue("hyps").jsonArray.map { text(it.jsonObject, "name") to text(it.jsonObject, "type") } },
                        state.goals.map { g -> g.hyps.map { it.name to it.type } },
                    )
                    assertEquals(where, response.getValue("done").jsonPrimitive.boolean, state.done)
                } else {
                    val error = (result as? TacticResult.Failure)?.error ?: error("$where: 서버는 거절했는데 가짜 엔진은 받음")
                    val recorded = text(response.getValue("error").jsonObject, "kind")
                    // 가짜 엔진은 모르는 택틱을 읽지 못한다(parse). 서버는 읽은 뒤 잠겼다고 답한다(tactic_locked).
                    if (recorded == "tactic_locked" && error.kind == ErrorKind.PARSE) continue
                    assertEquals(where, recorded, error.kind.wire)
                }
            }
        }
        assertTrue("견준 줄이 너무 적음: $compared", compared > 150)
    }

    /** 「정돈」: 장착한 카드로만, 더 바꿀 곳이 없을 때까지 바꿔 쓰고 양변이 같아지면 닫는다 */
    @Test
    fun tidyRewritesWithTheEquippedCardsOnly() = runTest {
        val engine = RewritingEngine(worlds)
        val boss = worlds.stages.first { it.id == "add.9" }
        fun level(tidy: List<String>?) = OpenLevel(theorem = boss.theorem, cards = boss.cards, tactics = boss.tactics, tidy = tidy)

        // 장착 목록이 비었거나, 목록도 없고 허용 택틱에 tidy 도 없으면 잠겨 있다.
        val empty = state(engine.openLevel(level(emptyList())))
        assertEquals(ErrorKind.TACTIC_LOCKED, kind(engine.runTactic(empty.id, "simp only [add_comm]")))
        val none = state(engine.openLevel(level(null)))
        assertEquals(ErrorKind.TACTIC_LOCKED, kind(engine.runTactic(none.id, "simp only [add_comm]")))

        val ac = listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm")
        val s = state(engine.openLevel(level(ac)))
        val notEquipped = engine.runTactic(s.id, "simp only [add_zero]") as TacticResult.Failure
        assertEquals(ErrorKind.CARD_NOT_OWNED, notEquipped.error.kind)
        assertEquals("MyNat.add_zero", notEquipped.error.name)

        // 순서만 바꾸는 카드가 섞여도 끝나고, 양변이 같아져 목표가 닫힌다.
        val done = state(engine.runTactic(s.id, "simp only [add_comm, add_assoc, add_left_comm]"))
        assertTrue(done.solved)
        assertEquals(ac.toSet(), done.uses.toSet())

        // 괄호만 옮기면 목표는 남는다. 한 번 더 하면 바꿀 곳이 없다.
        val moved = state(engine.runTactic(s.id, "simp only [add_assoc]"))
        assertEquals("a + (b + (c + d)) = d + (b + (c + a))", moved.goals.single().target)
        assertEquals(ErrorKind.OTHER, kind(engine.runTactic(moved.id, "simp only [add_assoc]")))
    }
}
