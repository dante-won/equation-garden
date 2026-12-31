package org.comseung.mylean.engine

import android.content.Context
import android.os.Build
import android.os.Process
import kotlinx.coroutines.delay
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.GoldenCheck
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.RecoveringProofEngine
import org.comseung.mylean.engine.api.TacticResult
import org.comseung.mylean.engine.lean.LeanDiagnostics
import org.comseung.mylean.engine.lean.LeanServiceConnector
import org.comseung.mylean.engine.lean.NativeLeanEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 6단계의 끝난 기준 셋을 기기에서 확인하는 본체. JUnit 껍데기는 [NativeEngineDeviceTest] 다.
 *
 * 1. 폰 안 서버가 PC 에서 녹화한 세션과 글자 하나까지 같은 답을 낸다.
 * 2. 택틱 한 줄의 응답 시간, 콜드 스타트, 메모리를 잰다.
 * 3. 엔진 프로세스를 죽여도 같은 증명 상태로 돌아온다.
 *
 * 함수마다 결과를 JSON 으로 돌려주고, 기대와 다른 것은 `problems` 에 적는다.
 */
class NativeEngineCheck(private val context: Context, private val worlds: Worlds) {

    val connector = LeanServiceConnector(context)

    private val device = "${Build.MANUFACTURER} ${Build.MODEL}"

    // ───────────── 1. golden ─────────────

    /**
     * [sessions] 는 (이름, 파일 내용). golden(`recorded/…`)은 세션마다 새 서버를 띄워 처음부터 보내고,
     * 판 녹화(`stages/…`)는 서버 하나에 이어서 보낸다([GoldenCheck.Shared]). 이어서 보내다 서버가 죽으면 새로 띄워 그 판부터 잇는다.
     */
    suspend fun goldens(sessions: List<Pair<String, String>>): JSONObject {
        val problems = JSONArray()
        var lines = 0
        val t0 = System.nanoTime()
        var shared: GoldenCheck.Shared? = null
        for ((name, text) in sessions) {
            lines += text.lines().count { it.isNotBlank() }
            val diffs = try {
                if (name.startsWith("stages/")) {
                    val server = shared ?: GoldenCheck.Shared(connector.connect(), worlds.contentVersion).also { shared = it }
                    server.replay(name, text)
                } else {
                    shared = null
                    GoldenCheck.replay(name, text, connector.connect(), worlds.contentVersion)
                }
            } catch (e: Exception) {
                shared = null
                problems.put("$name: $e")
                continue
            }
            diffs.forEach { problems.put(it.toString()) }
        }
        return JSONObject()
            .put("device", device).put("api", Build.VERSION.SDK_INT)
            .put("sessions", sessions.size).put("lines", lines)
            .put("ms", ms(t0))
            .put("problems", problems)
    }

    // ───────────── 2. 측정 ─────────────

    /**
     * 콜드 스타트([coldStarts] 번), 그리고 모든 스테이지의 모범 풀이를 [rounds] 번 돌며 한 수 한 수의 왕복 시간을 잰다.
     * 왕복 시간은 `runTactic` 을 부르기 직전부터 결과를 받은 직후까지다: Binder, 자식 프로세스의 표준 입출력, JSON 을 모두 거친다.
     * 걸리는 시간은 판 수에 [rounds] 를 곱한 만큼이다. 144판이면 한 바퀴가 700수를 넘어서 세 바퀴로도 가운데값과 90% 값을 내기에 넉넉하다
     * (열 바퀴일 때 에뮬레이터에서 이 테스트 하나가 5분을 넘겼다).
     */
    suspend fun measure(rounds: Int = 3, coldStarts: Int = 5): JSONObject {
        val problems = JSONArray()

        // 설치 직후처럼: 풀어 둔 데이터가 없고 :lean 프로세스도 없다.
        stopService()
        File(context.filesDir, "lean").deleteRecursively()
        val (firstRunMs, first) = coldStart()

        // 보통의 콜드 스타트: 데이터는 풀려 있고 :lean 프로세스만 없다.
        val cold = ArrayList<Double>()
        val spawn = ArrayList<Double>()
        val load = ArrayList<Double>()
        repeat(coldStarts) {
            stopService()
            val (total, d) = coldStart()
            cold += total
            spawn += d.spawnMs
            load += JSONObject(d.readyLine).optDouble("us", -1000.0) / 1000.0
            if (d.prepareMs != 0L) problems.put("데이터가 이미 풀려 있는데 다시 풀었음: ${d.prepareMs}ms")
        }

        // 택틱: 스테이지마다 판을 열고 모범 풀이를 한 수씩 둔다.
        val engine = NativeLeanEngine.create(connector)
        engine.start(worlds.contentVersion)
        val tactic = ArrayList<Double>()
        val open = ArrayList<Double>()
        var firstTacticMs = -1.0
        repeat(rounds) {
            for (stage in worlds.stages) {
                var t = System.nanoTime()
                var state = when (val r = engine.openLevel(stage.rules())) {
                    is TacticResult.Success -> r.state
                    is TacticResult.Failure -> {
                        problems.put("${stage.id}: 열지 못함: ${r.error.message}")
                        continue
                    }
                }
                open += ms(t)
                val issued = arrayListOf(state.id)
                for (line in stage.solution) {
                    t = System.nanoTime()
                    val r = engine.runTactic(state.id, line)
                    val took = ms(t)
                    if (firstTacticMs < 0) firstTacticMs = took else tactic += took
                    when (r) {
                        is TacticResult.Success -> state = r.state
                        is TacticResult.Failure -> {
                            problems.put("${stage.id}: `$line` 실패: ${r.error.message}")
                            break
                        }
                    }
                    issued += state.id
                }
                if (!state.solved) problems.put("${stage.id}: 모범 풀이로 풀리지 않음")
                engine.release(issued)
            }
        }
        val after = connector.diagnostics()
        if (engine.restarts != 0) problems.put("측정 중에 엔진이 ${engine.restarts}번 다시 떴음")
        engine.close()

        return JSONObject()
            .put("device", device).put("api", Build.VERSION.SDK_INT)
            .put("exeBytes", after.exeBytes).put("dataBytes", after.dataBytes)
            .put("firstRunMs", round(firstRunMs)).put("firstRunUnpackMs", first.prepareMs)
            .put("coldStartMedianMs", round(median(cold))).put("coldStartMaxMs", round(cold.max()))
            .put("spawnToReadyMedianMs", round(median(spawn))).put("envLoadMedianMs", round(median(load)))
            // 중앙값에 들어간 줄 수. 맨 첫 줄은 firstTacticMs 로 따로 적으므로 둔 수보다 하나 적다.
            .put("tactics", tactic.size)
            .put("firstTacticMs", round(firstTacticMs))
            .put("tacticMedianMs", round(median(tactic))).put("tacticP90Ms", round(percentile(tactic, 0.9)))
            .put("tacticMaxMs", round(tactic.max()))
            .put("openLevelMedianMs", round(median(open)))
            .put("leanRssKb", after.childRssKb).put("leanPeakRssKb", after.childPeakRssKb)
            .put("serviceRssKb", after.serviceRssKb).put("servicePeakRssKb", after.servicePeakRssKb)
            .put("problems", problems)
    }

    /** `:lean` 프로세스가 없는 데서 `start` 의 답을 받기까지(ms). */
    private suspend fun coldStart(): Pair<Double, LeanDiagnostics> {
        val t0 = System.nanoTime()
        val engine = NativeLeanEngine.create(connector)
        engine.start(worlds.contentVersion)
        val total = ms(t0)
        return total to connector.diagnostics()
    }

    // ───────────── 3. 죽여도 같은 상태 ─────────────

    /**
     * `add.5`(덧셈의 교환법칙)를 세 수까지 두고 세 가지로 엔진을 무너뜨린다:
     * Lean 서버 프로세스를 죽이고, `:lean` 프로세스를 통째로 죽이고, Lean 서버를 얼려서 답이 없게 한다.
     * 그때마다 죽기 전에 받은 번호로 같은 답이 오는지 보고, 마지막에 끝까지 푼다.
     */
    suspend fun killRecovery(): JSONObject {
        val problems = JSONArray()
        val engine = NativeLeanEngine.create(connector)
        engine.start(worlds.contentVersion)
        val stage = worlds.stages.first { it.id == "add.5" }
        val states = ArrayList<ProofState>()
        states += (engine.openLevel(stage.rules()) as TacticResult.Success).state
        for (line in stage.solution.take(3)) {
            states += (engine.runTactic(states.last().id, line) as TacticResult.Success).state
        }
        val bright = engine.applicableCards(states.last().id)

        suspend fun sameAsBefore(what: String) {
            val cards = engine.applicableCards(states.last().id)
            if (cards != bright) problems.put("$what: 밝은 카드가 다름: $cards (전에는 $bright)")
            when (val again = engine.runTactic(states[2].id, stage.solution[2])) {
                is TacticResult.Success ->
                    if (again.state.goals != states[3].goals) problems.put("$what: 같은 수를 두었는데 목표가 다름")
                is TacticResult.Failure -> problems.put("$what: 같은 수가 실패함: ${again.error.message}")
            }
        }

        // (가) Lean 서버(자식 프로세스)만 죽인다.
        var d = connector.diagnostics()
        Process.killProcess(d.childPid)
        if (!waitGone(d.childPid)) problems.put("Lean 서버가 죽지 않음")
        sameAsBefore("서버를 죽인 뒤")
        val afterChildKillMs = engine.lastRecoveryMs
        if (engine.restarts != 1) problems.put("서버를 죽인 뒤 다시 뜬 횟수가 ${engine.restarts}")

        // (나) :lean 프로세스를 통째로 죽인다. Lean 서버는 표준 입력이 닫힌 것을 보고 스스로 끝나야 한다.
        d = connector.diagnostics()
        Process.killProcess(d.servicePid)
        if (!waitGone(d.servicePid)) problems.put(":lean 프로세스가 죽지 않음")
        val orphanGone = waitGone(d.childPid)
        if (!orphanGone) problems.put(":lean 프로세스가 죽었는데 Lean 서버(pid ${d.childPid})가 남아 있음")
        sameAsBefore(":lean 프로세스를 죽인 뒤")
        val afterServiceKillMs = engine.lastRecoveryMs
        if (engine.restarts != 2) problems.put(":lean 프로세스를 죽인 뒤 다시 뜬 횟수가 ${engine.restarts}")

        // (다) Lean 서버를 얼린다(SIGSTOP). 서비스가 정해진 시간 뒤에 죽이고, 그 수는 timeout 으로 돌아와야 한다.
        d = connector.diagnostics()
        Process.sendSignal(d.childPid, SIGSTOP)
        val t0 = System.nanoTime()
        val frozen = engine.runTactic(states.last().id, stage.solution[3])
        val timeoutMs = ms(t0)
        if ((frozen as? TacticResult.Failure)?.error?.kind != ErrorKind.TIMEOUT) problems.put("얼린 서버에 둔 수가 timeout 이 아님: $frozen")
        if (!waitGone(d.childPid)) problems.put("얼린 서버를 죽이지 않았음")
        sameAsBefore("멈춘 서버를 끝낸 뒤")
        val afterTimeoutMs = engine.lastRecoveryMs
        if (engine.restarts != 3) problems.put("멈춘 서버를 끝낸 뒤 다시 뜬 횟수가 ${engine.restarts}")

        // 죽기 전에 받은 번호에서 끝까지 푼다.
        var state = states.last()
        for (line in stage.solution.drop(3)) {
            when (val r = engine.runTactic(state.id, line)) {
                is TacticResult.Success -> state = r.state
                is TacticResult.Failure -> {
                    problems.put("이어서 둔 `$line` 실패: ${r.error.message}")
                    break
                }
            }
        }
        if (!state.solved) problems.put("죽기 전의 상태에서 이어서 풀지 못함")
        engine.close()

        return JSONObject()
            .put("device", device).put("api", Build.VERSION.SDK_INT)
            .put("replayedMoves", 3)
            .put("recoveryAfterServerKillMs", round(afterChildKillMs))
            .put("recoveryAfterLeanProcessKillMs", round(afterServiceKillMs))
            .put("recoveryAfterTimeoutMs", round(afterTimeoutMs))
            .put("timeoutDetectedMs", round(timeoutMs))
            .put("serverExitsWithLeanProcess", orphanGone)
            .put("solvedAfterwards", state.solved)
            .put("problems", problems)
    }

    // ───────────── 도구 ─────────────

    private fun Stage.rules() = OpenLevel(theorem = theorem, cards = cards, tactics = tactics, tidy = emptyList())

    /** `:lean` 프로세스를 끝내고 묶기도 푼다. 다음 연결은 프로세스를 새로 띄운다. */
    private suspend fun stopService() {
        val d = try {
            connector.diagnostics()
        } catch (e: Exception) {
            null
        }
        connector.close()
        if (d != null) {
            Process.killProcess(d.servicePid)
            waitGone(d.servicePid)
            if (d.childPid > 0) waitGone(d.childPid)
        }
    }

    private suspend fun waitGone(pid: Int): Boolean {
        if (pid <= 0) return true
        repeat(200) {
            if (!File("/proc/$pid").exists()) return true
            delay(25)
        }
        return false
    }

    private fun ms(sinceNanos: Long): Double = (System.nanoTime() - sinceNanos) / 1e6

    private fun round(v: Double): Double = Math.round(v * 1000.0) / 1000.0

    private fun median(values: List<Double>): Double = percentile(values, 0.5)

    private fun percentile(values: List<Double>, p: Double): Double {
        if (values.isEmpty()) return -1.0
        val sorted = values.sorted()
        return sorted[((sorted.size - 1) * p).toInt()]
    }

    private companion object {
        const val SIGSTOP = 19
    }
}
