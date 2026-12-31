package org.comseung.mylean.engine.process

import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.EngineTimeouts
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.GoldenCheck
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.RecoveringProofEngine
import org.comseung.mylean.engine.api.TacticResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * 진짜 Lean 서버로 도는 테스트. 서버 경로를 줄 때만 돈다:
 *
 *     ./gradlew :engine:process:test -Pgarden.server=$PWD/lean-exp2/garden/.lake/build/bin/garden-repl
 *
 * 폰에서는 같은 것을 `:app` 의 NativeEngineDeviceTest 가 `:lean` 프로세스를 거쳐 확인한다.
 */
class RealServerTest {

    private val server: String? = System.getProperty("garden.server")
    private val protocol = File(System.getProperty("garden.protocol") ?: "protocol")
    private val worlds: Worlds by lazy { Worlds.decode(File(System.getProperty("garden.worlds")!!).readText()) }

    /**
     * 서버를 그 Lake 프로젝트 폴더에서 띄운다. `garden-repl` 은 `lean` 을 불러 툴체인 위치를 찾는데,
     * 그 폴더에서 불러야 elan 이 `lean-toolchain`(4.33.0)을 따른다. 다른 데서 띄우면 기본 툴체인의 `.olean` 을 읽어 `incompatible header` 로 죽는다.
     */
    private val projectDir: File? = server?.let { File(it).absoluteFile.parentFile?.parentFile?.parentFile?.parentFile }
        ?.takeIf { File(it, "lean-toolchain").exists() }

    private fun connector(timeoutFor: (String) -> Long = EngineTimeouts::forRequest) = ProcessConnector(
        listOf(server!!, "--ir", "sig"), workDir = projectDir, timeoutFor = timeoutFor,
        onStderr = { System.err.println("lean: $it") },
    )

    @Before
    fun needsAServer() {
        assumeTrue("garden.server 가 없어 건너뜀", server != null)
    }

    /** golden 과 모든 스테이지의 녹화를 서버가 글자 그대로 다시 낸다 */
    @Test
    fun reproducesEveryRecordedSession() = runBlocking<Unit> {
        val files = listOf("golden/recorded", "recordings/stages")
            .flatMap { File(protocol, it).listFiles().orEmpty().toList() }
            .filter { it.extension == "jsonl" }.sortedBy { it.path }
        // 판 수는 적어 두지 않는다. 판마다 녹화가 하나씩 있고 남는 것이 없는지를 worlds.json 과 견준다.
        assertEquals(worlds.stages.map { it.id }.sorted(), files.filter { it.parentFile.name == "stages" }.map { it.nameWithoutExtension }.sorted())
        assertTrue("golden 녹화가 없음", files.any { it.parentFile.name == "recorded" })
        val connector = connector()
        val diffs = ArrayList<GoldenCheck.Diff>()
        // golden 은 세션마다 새 서버에, 판 녹화는 서버 하나에 이어서 보낸다(GoldenCheck.Shared).
        val (stages, golden) = files.partition { it.parentFile.name == "stages" }
        for (file in golden) {
            diffs += GoldenCheck.replay(file.nameWithoutExtension, file.readText(), connector.connect(), worlds.contentVersion)
        }
        val shared = GoldenCheck.Shared(connector.connect(), worlds.contentVersion)
        for (file in stages) diffs += shared.replay(file.nameWithoutExtension, file.readText())
        connector.close()
        assertTrue(diffs.joinToString("\n"), diffs.isEmpty())
    }

    /** 증명 도중에 서버 프로세스를 죽여도 같은 증명 상태로 돌아와 끝까지 풀린다 */
    @Test
    fun killedServerReturnsToTheSameProofState() = runBlocking<Unit> {
        val connector = connector()
        val engine = RecoveringProofEngine(connector)
        engine.start(worlds.contentVersion)
        val stage = worlds.stages.first { it.id == "add.4" }
        val states = ArrayList<ProofState>()
        states += (engine.openLevel(OpenLevel(theorem = stage.theorem, cards = stage.cards, tactics = stage.tactics, tidy = emptyList())) as TacticResult.Success).state
        for (line in stage.solution.take(3)) {
            states += (engine.runTactic(states.last().id, line) as TacticResult.Success).state
        }
        val bright = engine.applicableCards(states.last().id)

        connector.current!!.kill()

        // 죽기 전에 받은 번호로 물어도 같은 답이 온다.
        assertEquals(bright, engine.applicableCards(states.last().id))
        // 같은 수를 다시 두면 죽기 전과 같은 목표가 나온다.
        val again = (engine.runTactic(states[2].id, stage.solution[2]) as TacticResult.Success).state
        assertEquals(states[3].goals, again.goals)
        assertEquals(1, engine.restarts)

        var state = states.last()
        for (line in stage.solution.drop(3)) {
            state = (engine.runTactic(state.id, line) as TacticResult.Success).state
        }
        assertTrue(state.solved)
        engine.close()
    }

    /** 얼어붙은 서버는 시간 제한 뒤에 죽이고, 그 수만 timeout 으로 실패한다 */
    @Test
    fun frozenServerIsKilledAndOnlyThatMoveFails() = runBlocking<Unit> {
        val connector = connector(timeoutFor = { 1500 })
        val engine = RecoveringProofEngine(connector)
        engine.start(worlds.contentVersion)
        val stage = worlds.stages.first { it.id == "add.1" }
        val s0 = (engine.openLevel(OpenLevel(theorem = stage.theorem, cards = stage.cards, tactics = stage.tactics, tidy = emptyList())) as TacticResult.Success).state
        val s1 = (engine.runTactic(s0.id, stage.solution[0]) as TacticResult.Success).state

        val frozen = connector.current!!
        ProcessBuilder("kill", "-STOP", frozen.pid.toString()).start().waitFor()
        val failed = engine.runTactic(s1.id, stage.solution[1]) as TacticResult.Failure
        assertEquals(ErrorKind.TIMEOUT, failed.error.kind)

        var state = s1
        for (line in stage.solution.drop(1)) {
            state = (engine.runTactic(state.id, line) as TacticResult.Success).state
        }
        assertTrue(state.solved)
        assertEquals(1, engine.restarts)
        assertTrue(!frozen.isAlive)
        engine.close()
    }

    /**
     * 「정돈」(10단계): 장착한 카드로 `simp only` 가 덧셈 보스를 한 수에 닫는다.
     * 장착하지 않은 카드는 `card_not_owned`, 장착이 비었으면 `tactic_locked` 다.
     */
    @Test
    fun tidyClosesTheAdditionBossWithTheEquippedCards() = runBlocking<Unit> {
        val connector = connector()
        val engine = RecoveringProofEngine(connector)
        engine.start(worlds.contentVersion)
        val stage = worlds.stages.first { it.id == "add.9" }
        fun level(tidy: List<String>) = OpenLevel(theorem = stage.theorem, cards = stage.cards, tactics = stage.tactics, tidy = tidy)

        val equipped = listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm")
        val s0 = (engine.openLevel(level(equipped)) as TacticResult.Success).state
        val notEquipped = engine.runTactic(s0.id, "simp only [add_zero]") as TacticResult.Failure
        assertEquals(ErrorKind.CARD_NOT_OWNED, notEquipped.error.kind)
        assertEquals("MyNat.add_zero", notEquipped.error.name)

        val result = engine.runTactic(s0.id, "simp only [add_comm, add_assoc, add_left_comm]")
        assertTrue("정돈이 보스를 닫지 못함: $result", result is TacticResult.Success && result.state.solved)

        val empty = (engine.openLevel(level(emptyList())) as TacticResult.Success).state
        val locked = engine.runTactic(empty.id, "simp only [add_comm]") as TacticResult.Failure
        assertEquals(ErrorKind.TACTIC_LOCKED, locked.error.kind)
        engine.close()
    }
}
