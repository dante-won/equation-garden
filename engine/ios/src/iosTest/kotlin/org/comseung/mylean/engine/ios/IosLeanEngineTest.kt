package org.comseung.mylean.engine.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.GoldenCheck
import org.comseung.mylean.engine.api.RecoveringProofEngine
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile
import platform.posix.getenv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.comseung.mylean.engine.api.EngineTimeoutException
import org.comseung.mylean.engine.api.IOException
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 시뮬레이터 안에서 진짜 Lean 서버로 도는 검사. 안드로이드의 `NativeEngineDeviceTest` 와 같은 자리다.
 * 서버는 프로세스에 하나뿐이라 모든 테스트가 연결자 하나를 같이 쓴다.
 */
@OptIn(ExperimentalForeignApi::class)
class IosLeanEngineTest {

    private fun env(name: String): String = getenv(name)?.toKString() ?: error("$name 이 설정되지 않음(build.gradle.kts 참고)")

    private fun readText(path: String): String =
        NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null) ?: error("읽지 못함: $path")

    @Suppress("UNCHECKED_CAST")
    private fun listDir(path: String): List<String> =
        (NSFileManager.defaultManager.contentsOfDirectoryAtPath(path, null) as List<String>).sorted()

    private val worlds: Worlds by lazy { Worlds.decode(readText(env("GARDEN_WORLDS"))) }

    /** golden 세션 전부와 판 녹화를 다시 보내 한 글자까지 견준다. golden 은 세션마다 새로 연결하고 판 녹화는 한 연결에 이어서 보낸다. */
    @Test
    fun replaysRecordedSessions() = runBlocking {
        val protocol = env("GARDEN_PROTOCOL")
        val golden = listDir("$protocol/golden/recorded").filter { it.endsWith(".jsonl") }.map { "golden/recorded/$it" }
        val allStages = listDir("$protocol/recordings/stages").filter { it.endsWith(".jsonl") }.map { "recordings/stages/$it" }
        val want = env("GARDEN_STAGES")
        val stages = if (want == "all") allStages else {
            val count = want.toInt().coerceAtMost(allStages.size)
            if (count == 0) emptyList() else List(count) { allStages[it * allStages.size / count] }
        }
        var exchanges = 0
        val problems = ArrayList<String>()
        for (name in golden) {
            val text = readText("$protocol/$name")
            exchanges += text.lines().count { it.isNotBlank() } / 2
            val link = connector.connect()
            val diffs = GoldenCheck.replay(name, text, link, worlds.contentVersion)
            if (diffs.isNotEmpty()) problems.add(diffs.first().toString())
        }
        // 판 녹화는 서버 하나에 이어서 보낸다(GoldenCheck.Shared).
        val shared = GoldenCheck.Shared(connector.connect(), worlds.contentVersion)
        for (name in stages) {
            val text = readText("$protocol/$name")
            exchanges += text.lines().count { it.isNotBlank() } / 2
            val diffs = shared.replay(name, text)
            if (diffs.isNotEmpty()) problems.add(diffs.first().toString())
        }
        println("GARDEN_IOS_REPLAY sessions=${golden.size + stages.size} exchanges=$exchanges problems=${problems.size}")
        assertTrue(problems.isEmpty(), problems.take(3).joinToString("\n"))
    }

    /** 증명 화면의 상태 기계(ProofSession)가 앱이 쓰는 엔진으로 모든 판을 모범 풀이대로 끝낸다. */
    @Test
    fun proofSessionFinishesEveryStage() = runBlocking {
        val engine = RecoveringProofEngine(connector)
        engine.start(worlds.contentVersion)
        var moves = 0
        for (stage in worlds.stages) {
            val session = ProofSession(engine, worlds, stage)
            session.open()
            assertEquals(stage.goal.target, session.state.value.goals.single().target, stage.id)
            for (line in stage.solution) {
                session.submit(line)
                assertNull(session.state.value.message, "${stage.id} $line: ${session.state.value.message}")
                moves++
            }
            val clear = session.state.value.clear
            assertNotNull(clear, "${stage.id} 가 끝나지 않음")
            assertEquals(1, clear.stars, stage.id)
            session.close()
        }
        println("GARDEN_IOS_SESSIONS stages=${worlds.stages.size} moves=$moves")
    }

    /** 연결을 다시 하면 상태 번호가 0부터 다시 시작한다(새 서버). */
    @Test
    fun reconnectGivesAFreshServer() = runBlocking {
        repeat(3) {
            val link = connector.connect()
            assertTrue(link.readyLine.contains("\"event\":\"ready\""), link.readyLine)
            val answer = link.exchange("""{"id":1,"cmd":"openLevel","statement":"∀ (a b : MyNat), a + b = a + b"}""")
            assertTrue(answer.contains("\"stateId\":0"), answer)
        }
    }

    /**
     * 답하지 않는 서버: 그 수는 시간 초과로 끝나고, 연결자는 [IosLeanConnector.stuck] 이 되어 다시 연결하지 않으며,
     * [IosLeanEngine.stuck] 으로 알린다. 서버는 프로세스에 하나뿐이라 이 뒤로는 쓸 수 없다. 그래서 맨 마지막 테스트다.
     */
    @Test
    fun zzASilentServerMarksTheConnectorStuck() = runBlocking {
        val link = connector.connect()
        assertEquals(false, IosLeanEngine.stuck.value)
        connector.requestTimeoutForTest = 0
        assertFailsWith<EngineTimeoutException> {
            link.exchange("""{"id":1,"cmd":"openLevel","statement":"∀ (a b : MyNat), a + b = a + b"}""")
        }
        assertTrue(connector.stuck)
        assertTrue(IosLeanEngine.stuck.value)
        val again = assertFailsWith<IOException> { connector.connect() }
        assertTrue(again !is EngineTimeoutException, again.toString())
    }

    companion object {
        private val connector: IosLeanConnector by lazy {
            val data = getenv("GARDEN_DATA")?.toKString() ?: error("GARDEN_DATA 가 설정되지 않음")
            IosLeanConnector(data, NSTemporaryDirectory() + "garden-pipes-test")
        }
    }
}
