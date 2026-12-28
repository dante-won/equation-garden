package org.comseung.mylean.engine.api

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardSlots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class JsonLineProofEngineTest {

    /** golden 세션을 순서대로만 돌려주는 길. 다른 줄이 오면 테스트가 실패한다. */
    private class ReplayTransport(session: GoldenSession) : LineTransport {
        private val left = ArrayDeque(session.exchanges)
        val isFinished: Boolean get() = left.isEmpty()

        override suspend fun exchange(requestLine: String): String {
            val (expected, response) = left.removeFirst()
            assertEquals(expected, requestLine)
            return response
        }
    }

    /** zero_add 를 녹화본과 같은 줄로 끝까지 푼다 */
    @Test
    fun solvesZeroAddWithTheRecordedLines() = runTest {
        val transport = ReplayTransport(GoldenSession.named("03-zero-add"))
        val engine = JsonLineProofEngine(transport)

        var state = (engine.openLevel(OpenLevel(theorem = "MyNat.zero_add")) as TacticResult.Success).state
        assertEquals("0 + n = n", state.goals.single().target)
        for (tactic in listOf(
            // 게임의 rw 는 바꾸기만 하므로 양변이 같아지면 rfl 로 닫는다.
            "induction n with | zero => ?_ | succ d ih => ?_", "rw [add_zero]", "rfl", "rw [add_succ]", "rw [ih]", "rfl",
        )) {
            assertFalse(state.solved)
            state = (engine.runTactic(state.id, tactic) as TacticResult.Success).state
        }
        assertTrue(state.solved)
        assertTrue("MyNat.add_succ" in state.uses)
        engine.release()
        assertTrue(transport.isFinished)
    }

    /** 실패는 결과 값으로 오고 sorry 는 풀린 것으로 치지 않는다 */
    @Test
    fun failuresAreValuesAndSorryIsNotSolved() = runTest {
        val session = GoldenSession.named("02-error-kinds")
        val engine = JsonLineProofEngine(ReplayTransport(session))
        val start = (engine.openLevel(OpenLevel(statement = "∀ (a : MyNat), a + 0 = a")) as TacticResult.Success).state

        fun kind(r: TacticResult) = (r as TacticResult.Failure).error.kind
        assertEquals(ErrorKind.OTHER, kind(engine.runTactic(start.id, "with_reducible rfl")))
        assertEquals(ErrorKind.OTHER, kind(engine.runTactic(start.id, "decide")))
        assertEquals(ErrorKind.UNKNOWN_NAME, kind(engine.runTactic(start.id, "rw [add_zeroo]")))
        assertEquals(ErrorKind.REWRITE_NO_MATCH, kind(engine.runTactic(start.id, "rw [add_succ]")))
        assertEquals(ErrorKind.PARSE, kind(engine.runTactic(start.id, "rw [")))
        assertEquals(ErrorKind.TIMEOUT, kind(engine.runTactic(start.id, "repeat rw [add_comm]")))

        val sorry = (engine.runTactic(start.id, "sorry") as TacticResult.Success).state
        assertTrue(sorry.done)
        assertFalse(sorry.solved)
        // 실패한 뒤에도 처음 상태에서 다시 풀 수 있다(되돌리기). 게임의 rw 는 a = a 를 남긴다.
        val rewritten = (engine.runTactic(start.id, "rw [add_zero]") as TacticResult.Success).state
        assertFalse(rewritten.done)
        assertEquals("a = a", rewritten.goals.single().target)
    }

    /** 게임 규칙 세션의 나머지 요청들도 결과 값으로 바뀐다 */
    @Test
    fun gameRulesSessionMapsToResults() = runTest {
        val session = GoldenSession.named("06-game-rules")
        val transport = ReplayTransport(session)
        val engine = JsonLineProofEngine(transport)
        // 녹화본은 실제 서버의 콘텐츠 버전으로 시작한다. 콘텐츠가 바뀌면 녹화본과 함께 바뀐다.
        val contentVersion =
            Regex("\"contentVersion\":\"([^\"]+)\"").find(session.exchanges.first().first)!!.groupValues[1]

        val info = engine.start(
            contentVersion,
            listOf(
                TheoremSource("Garden.Custom.«내_덧셈_마법»", "∀ (a b : MyNat), a + b = b + a", listOf("rw [add_comm]", "rfl")),
                TheoremSource("Garden.Custom.«깨진_정리»", "∀ (a : MyNat), a + 0 = a", listOf("rw [add_zeroo]")),
            ),
        )
        assertEquals(GardenProtocol.VERSION, info.protocol)
        assertEquals("Garden.Custom.«깨진_정리»", info.failedTheorems.single().name)

        val opened = engine.openLevel(
            OpenLevel(
                theorem = "MyNat.zero_add",
                cards = listOf("MyNat.add_zero", "MyNat.add_succ"),
                tactics = listOf("rfl", "rw", "induction"),
                tidy = emptyList(),
            )
        ) as TacticResult.Success
        assertEquals(listOf(0, 1), opened.state.goals.single().tree!!.args!![0].args!![1].path)

        val notOwned = engine.runTactic(opened.state.id, "rw [add_comm]") as TacticResult.Failure
        assertEquals(ErrorKind.CARD_NOT_OWNED, notOwned.error.kind)
        assertEquals("MyNat.add_comm", notOwned.error.name)
        val locked = engine.runTactic(opened.state.id, "simp only [add_zero]") as TacticResult.Failure
        assertEquals(ErrorKind.TACTIC_LOCKED, locked.error.kind)

        val split = (engine.runTactic(opened.state.id, "induction n") as TacticResult.Success).state
        assertEquals(listOf("zero", "succ"), split.goals.map { it.case })
        assertEquals(listOf("MyNat.add_zero"), engine.applicableCards(split.id, 0))
        assertEquals(listOf("MyNat.add_succ"), engine.applicableCards(split.id, 1))

        assertEquals(
            StatementCheck.Accepted(
                "∀ (a b : MyNat), a + b = b + a",
                card = CardFace("a + b = b + a", rewritable = true, op = "add", slots = CardSlots(nums = listOf("a", "b"))),
            ),
            engine.checkStatement("a + b = b + a"),
        )
        assertTrue(engine.checkStatement("a + = a") is StatementCheck.Rejected)
        assertEquals(
            RegisterResult.Registered(
                "Garden.Custom.«영_더하기»",
                written = "«영_더하기»",
                card = CardFace("a + 0 = a", rewritable = true, op = "add", slots = CardSlots(nums = listOf("a"))),
                uses = listOf("MyNat.add_zero"),
            ),
            engine.registerTheorem(
                TheoremSource("Garden.Custom.«영_더하기»", "∀ (a : MyNat), a + 0 = a", listOf("rw [add_zero]", "rfl"))
            ),
        )
        assertTrue(
            engine.registerTheorem(
                TheoremSource("Garden.Custom.«거짓»", "∀ (a : MyNat), a + 0 = 0", listOf("sorry"))
            ) is RegisterResult.Rejected
        )
        engine.release(listOf(opened.state.id, split.id))
        assertTrue(transport.isFinished)
    }

    /** 읽을 수 없는 응답과 번호가 다른 응답은 EngineException 이다 */
    @Test
    fun unreadableOrMismatchedAnswerThrows() = runTest {
        for (line in listOf("not json", """{"id":7,"ok":true,"us":0}""", """{"id":0,"ok":true}""")) {
            val engine = JsonLineProofEngine(object : LineTransport {
                override suspend fun exchange(requestLine: String) = line
            })
            try {
                engine.runTactic(StateId(0), "rfl")
                fail("예외가 나야 함: $line")
            } catch (_: EngineException) {
            }
        }
    }
}
