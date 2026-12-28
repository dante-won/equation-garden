package org.comseung.mylean.engine.api

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class RecoveringProofEngineTest {

    /**
     * 메모리 안의 흉내 서버. 상태의 목표 식은 "연 판 ▸ 둔 수 ▸ 둔 수 …" 라서, 같은 수를 다시 두면 같은 식이 나온다.
     * `boom` 을 두면 죽고, `hang` 을 두면 답하지 않다가 죽임당한 것으로 친다. `nope` 은 서버가 거절하는 수다.
     */
    private class FakeServer(private val contentVersion: String) : ServerLink {
        override val readyLine = """{"constants":1,"event":"ready","lean":"fake","us":0}"""
        var dead = false
        val states = HashMap<Long, String>()
        private var nextState = 0L
        val theorems = ArrayList<String>()

        override suspend fun exchange(requestLine: String): String {
            if (dead) throw IOException("죽은 서버")
            val response: Response = when (val r = GardenProtocol.decodeRequest(requestLine)) {
                is StartRequest ->
                    if (r.contentVersion != contentVersion) {
                        error(r.id, "content version mismatch")
                    } else {
                        theorems.clear()
                        theorems.addAll(r.customTheorems.map { it.name })
                        StartResponse(r.id, true, "fake", 1, contentVersion, emptyList(), 0)
                    }
                is OpenLevelRequest -> state(r.id, r.theorem ?: r.statement!!)
                is RunTacticRequest -> {
                    val parent = states[r.stateId] ?: return GardenProtocol.encodeResponse(error(r.id, "unknown stateId"))
                    when (r.tactic) {
                        "boom" -> {
                            dead = true
                            throw IOException("서버가 응답 없이 끝남")
                        }
                        "hang" -> {
                            dead = true
                            throw EngineTimeoutException("답이 없어 서버를 끝냄")
                        }
                        "nope" -> error(r.id, "that does not work")
                        else -> state(r.id, "$parent ▸ ${r.tactic}")
                    }
                }
                is ApplicableCardsRequest -> CardsResponse(r.id, true, listOf(states.getValue(r.stateId)), 0)
                is CheckStatementRequest -> StatementResponse(r.id, true, theorems.joinToString(","), 0)
                is RegisterTheoremRequest -> {
                    theorems.add(r.name)
                    RegisterResponse(r.id, true, r.name, 0)
                }
                is ReleaseRequest -> {
                    if (r.stateIds == null) states.clear() else r.stateIds!!.forEach { states.remove(it) }
                    ReleaseResponse(r.id, true, states.size, 0)
                }
                is StatsRequest -> StatsResponse(r.id, true, states.size, 0, 0)
                is PingRequest -> AckResponse(r.id, true, 0)
                is ShutdownRequest -> {
                    dead = true
                    AckResponse(r.id, true, 0)
                }
            }
            return GardenProtocol.encodeResponse(response)
        }

        private fun state(id: Long, target: String): Response {
            val n = nextState++
            states[n] = target
            return StateResponse(id, true, n, listOf(Goal("", emptyList(), target)), done = false, us = 0)
        }

        private fun error(id: Long, message: String) = ErrorResponse(id, false, EngineError(ErrorKind.OTHER, message), 0)
    }

    private class FakeConnector(private val contentVersion: String = "v1") : EngineConnector {
        var connects = 0
        var failing = false
        var current: FakeServer? = null

        override suspend fun connect(): ServerLink {
            if (failing) throw IOException("띄울 수 없음")
            connects++
            return FakeServer(contentVersion).also { current = it }
        }

        fun kill() {
            current!!.dead = true
        }
    }

    private fun TacticResult.state(): ProofState = (this as TacticResult.Success).state
    private fun TacticResult.target(): String = state().goals.single().target
    private fun TacticResult.error(): EngineError = (this as TacticResult.Failure).error

    /** 서버가 죽어도 들고 있던 번호로 같은 상태에서 이어 간다 */
    @Test
    fun killedServerComesBackToTheSameState() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector)
        engine.start("v1")
        val s0 = engine.openLevel(OpenLevel(theorem = "L")).state()
        val s1 = engine.runTactic(s0.id, "a").state()
        val s2 = engine.runTactic(s1.id, "b").state()
        assertEquals("L ▸ a ▸ b", s2.goals.single().target)

        connector.kill()

        assertEquals(listOf("L ▸ a ▸ b"), engine.applicableCards(s2.id))
        assertEquals("L ▸ a ▸ b ▸ c", engine.runTactic(s2.id, "c").target())
        // 되돌리기: 예전 번호도 그대로 쓸 수 있다.
        assertEquals("L ▸ a ▸ x", engine.runTactic(s1.id, "x").target())
        assertEquals(1, engine.restarts)
        assertEquals(2, connector.connects)
        assertTrue(engine.lastRecoveryMs >= 0)
    }

    /** 답이 없어 죽인 수는 timeout 실패로 돌아오고 앞선 상태는 살아 있다 */
    @Test
    fun hangingTacticFailsAsTimeoutAndTheProofGoesOn() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector)
        engine.start("v1")
        val s0 = engine.openLevel(OpenLevel(theorem = "L")).state()
        val s1 = engine.runTactic(s0.id, "a").state()

        val failed = engine.runTactic(s1.id, "hang").error()
        assertEquals(ErrorKind.TIMEOUT, failed.kind)
        assertTrue(RecoveringProofEngine.isRestart(failed))
        // 멈춘 수를 다시 보내지 않는다: 서버는 아직 다시 뜨지 않았다.
        assertEquals(1, connector.connects)

        assertEquals("L ▸ a ▸ b", engine.runTactic(s1.id, "b").target())
        assertEquals(1, engine.restarts)
    }

    /** 같은 수에서 두 번 죽으면 그 수를 실패로 돌려준다 */
    @Test
    fun tacticThatKillsTheServerTwiceFails() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector)
        engine.start("v1")
        val s0 = engine.openLevel(OpenLevel(theorem = "L")).state()

        val failed = engine.runTactic(s0.id, "boom").error()
        assertEquals(ErrorKind.OTHER, failed.kind)
        assertTrue(RecoveringProofEngine.isRestart(failed))
        assertEquals(2, connector.connects)
        assertEquals("L ▸ a", engine.runTactic(s0.id, "a").target())
        assertEquals(3, connector.connects)
        // 서버가 거절한 수는 다시 켠 것이 아니다.
        assertTrue(!RecoveringProofEngine.isRestart(engine.runTactic(s0.id, "nope").error()))
    }

    /** 서버가 거절한 수는 그대로 실패 값이고 서버를 다시 띄우지 않는다 */
    @Test
    fun rejectedTacticIsAPlainFailure() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector)
        engine.start("v1")
        val s0 = engine.openLevel(OpenLevel(theorem = "L")).state()
        assertEquals("that does not work", engine.runTactic(s0.id, "nope").error().message)
        assertEquals(0, engine.restarts)
    }

    /** 다시 뜬 서버에 커스텀 정리를 만든 순서대로 다시 등록한다 */
    @Test
    fun customTheoremsAreRegisteredAgainAfterARestart() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector)
        engine.start("v1", listOf(TheoremSource("A", "s", listOf("t"))))
        assertTrue(engine.registerTheorem(TheoremSource("B", "s", listOf("t"))) is RegisterResult.Registered)

        connector.kill()

        assertEquals("A,B", (engine.checkStatement("?") as StatementCheck.Accepted).statement)
        assertEquals(1, engine.restarts)
    }

    /** 버린 번호는 모르는 번호가 되고, 그 자식은 서버가 다시 떠도 재생된다 */
    @Test
    fun releasedStatesAreForgottenButTheirChildrenReplay() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector)
        engine.start("v1")
        val s0 = engine.openLevel(OpenLevel(theorem = "L")).state()
        val s1 = engine.runTactic(s0.id, "a").state()
        val s2 = engine.runTactic(s1.id, "b").state()

        engine.release(listOf(s1.id))
        assertEquals(2, connector.current!!.states.size)
        assertTrue(engine.runTactic(s1.id, "c") is TacticResult.Failure)

        connector.kill()
        assertEquals("L ▸ a ▸ b ▸ c", engine.runTactic(s2.id, "c").target())

        engine.release()
        assertEquals(0, connector.current!!.states.size)
        assertTrue(engine.runTactic(s2.id, "d") is TacticResult.Failure)
    }

    /** 서버를 띄울 수 없으면 예외로 알린다 */
    @Test
    fun throwsWhenTheServerCannotBeStarted() = runTest {
        val connector = FakeConnector()
        val engine = RecoveringProofEngine(connector, maxReconnects = 1)
        engine.start("v1")
        val s0 = engine.openLevel(OpenLevel(theorem = "L")).state()
        connector.kill()
        connector.failing = true
        try {
            engine.runTactic(s0.id, "a")
            fail("예외가 나야 함")
        } catch (e: EngineException) {
            assertNull(e.error)
        }
        // 다시 띄울 수 있게 되면 그대로 이어진다.
        connector.failing = false
        assertEquals("L ▸ a", engine.runTactic(s0.id, "a").target())
    }

    /** 콘텐츠 버전이 다르면 start 가 서버의 거절을 실어 던진다 */
    @Test
    fun startWithAnotherContentVersionIsRejected() = runTest {
        val engine = RecoveringProofEngine(FakeConnector("v2"))
        try {
            engine.start("v1")
            fail("예외가 나야 함")
        } catch (e: EngineException) {
            assertNotNull(e.error)
        }
    }
}
