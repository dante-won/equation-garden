package org.comseung.mylean

import android.app.Activity
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.util.concurrent.Executors

/**
 * 실험 2: 상주 Lean 엔진 측정 화면.
 *
 * 열리면 바로 측정을 시작한다. 결과는 화면과 logcat(태그 GardenExp)에 같이 나온다.
 * 마지막 줄 `GARDEN_EXP_RESULT {…}` 한 줄에 요약이 JSON 으로 들어 있다.
 *
 *   adb shell am start -n org.comseung.mylean/.GardenExpActivity
 *   adb logcat -s GardenExp
 *
 * PC 의 tools/session.py 와 같은 순서로 요청을 보낸다.
 */
class GardenExpActivity : Activity() {

    private class Step(
        val cmd: String,
        val theorem: String? = null,
        val statement: String? = null,
        val tactic: String? = null,
        /** 이 이름으로 저장해 둔 stateId 에서 실행한다. */
        val state: String? = null,
        /** 성공하면 새 stateId 를 이 이름으로 저장한다. */
        val save: String? = null,
        /** 이 오류 종류로 실패해야 한다. */
        val fail: String? = null,
        /** 증명이 끝나고 커널 검사까지 통과해야 한다. */
        val done: Boolean = false,
        /** proofOk 가 이 값이어야 한다. */
        val proofOk: Boolean? = null,
    )

    private val checks = listOf(
        Step("ping"),
        Step("openLevel", statement = "∀ (a b : MyNat), a + b = a + b", save = "r"),
        Step("runTactic", state = "r", tactic = "with_reducible rfl", done = true),
        Step("openLevel", statement = "∀ (a : MyNat), a + 0 = a", save = "z"),
        Step("runTactic", state = "z", tactic = "with_reducible rfl", fail = "other"),
        Step("runTactic", state = "z", tactic = "rfl", fail = "other"),
        Step("runTactic", state = "z", tactic = "decide", fail = "other"),
        Step("runTactic", state = "z", tactic = "rw [add_zeroo]", fail = "unknown_name"),
        Step("runTactic", state = "z", tactic = "rw [add_succ]", fail = "rewrite_no_match"),
        Step("runTactic", state = "z", tactic = "rw [", fail = "parse"),
        Step("runTactic", state = "z", tactic = "sorry", proofOk = false),
        // 게임의 rw 는 바꿔 쓰기만 한다(자동 rfl 없음). 남은 a = a 는 rfl 로 닫는다.
        Step("runTactic", state = "z", tactic = "rw [add_zero]", save = "z1"),
        Step("runTactic", state = "z1", tactic = "rfl", done = true),
        Step("runTactic", state = "z", tactic = "exact add_zero a", done = true),
        Step("runTactic", state = "z", tactic = "repeat rw [add_comm]", fail = "timeout"),
        Step("runTactic", state = "z", tactic = "simp only [← add_zero a]", fail = "timeout"),
        Step("ping"),
        Step("stats"),
    )

    /** 세 판에 걸친 택틱 14줄. 판마다 done 과 proofOk 로 끝나야 한다. */
    private val ten = listOf(
        Step("openLevel", theorem = "MyNat.zero_add", save = "s"),
        Step("runTactic", state = "s", tactic = "induction n with | zero => ?_ | succ d ih => ?_", save = "s"),
        Step("runTactic", state = "s", tactic = "rw [add_zero]", save = "s"),
        Step("runTactic", state = "s", tactic = "rfl", save = "s"),
        Step("runTactic", state = "s", tactic = "rw [add_succ]", save = "s"),
        Step("runTactic", state = "s", tactic = "rw [ih]", save = "s"),
        Step("runTactic", state = "s", tactic = "rfl", done = true),
        Step("openLevel", theorem = "MyNat.add_comm", save = "s"),
        Step("runTactic", state = "s", tactic = "induction b with | zero => ?_ | succ d ih => ?_", save = "s"),
        Step("runTactic", state = "s", tactic = "garden_tidy", save = "s"),
        Step("runTactic", state = "s", tactic = "simp only [add_succ, succ_add, ih]", done = true),
        Step("openLevel", theorem = "MyNat.add_assoc", save = "s"),
        Step("runTactic", state = "s", tactic = "induction c with | zero => ?_ | succ d ih => ?_", save = "s"),
        Step("runTactic", state = "s", tactic = "rw [add_zero, add_zero]", save = "s"),
        Step("runTactic", state = "s", tactic = "rfl", save = "s"),
        Step("runTactic", state = "s", tactic = "rw [add_succ, add_succ, ih, add_succ]", save = "s"),
        Step("runTactic", state = "s", tactic = "rfl", done = true),
        Step("release"),
    )

    private val rounds = 20
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var server: GardenServer
    private lateinit var logView: TextView
    private lateinit var scroll: ScrollView
    private val buttons = mutableListOf<Button>()
    private val saved = HashMap<String, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        server = GardenServer(this)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun addButton(label: String, action: () -> Unit) {
            val b = Button(this).apply {
                text = label
                setAllCaps(false)
                setOnClickListener { runInBackground(action) }
            }
            buttons += b
            row.addView(b, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        addButton("측정 다시 실행") { runExperiment() }
        addButton("살아 있나 확인") { pingOnly() }
        rootLayout.addView(row)

        logView = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextIsSelectable(true)
        }
        scroll = ScrollView(this).apply { addView(logView) }
        rootLayout.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        setContentView(rootLayout)

        if (savedInstanceState == null) runInBackground { runExperiment() }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.execute { server.close() }
        executor.shutdown()
    }

    private fun runInBackground(action: () -> Unit) {
        buttons.forEach { it.isEnabled = false }
        executor.execute {
            try {
                action()
            } catch (e: Exception) {
                say("예외: $e")
                Log.e(GardenServer.TAG, "experiment failed", e)
            } finally {
                runOnUiThread { buttons.forEach { it.isEnabled = true } }
            }
        }
    }

    private fun say(line: String) {
        Log.i(GardenServer.TAG, line)
        runOnUiThread {
            logView.append(line + "\n")
            scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    /** 서버가 떠 있으면 ping 을 보낸다. 앱을 뒤로 보냈다가 돌아온 뒤 프로세스가 살아 있는지 볼 때 쓴다. */
    private fun pingOnly() {
        if (!server.isAlive) {
            say("서버 프로세스가 없음 (pid ${server.pid})")
            return
        }
        val t0 = System.nanoTime()
        val resp = server.request(JSONObject().put("cmd", "stats"))
        val ms = (System.nanoTime() - t0) / 1e6
        val mem = server.memoryKb()
        say("살아 있음. pid ${server.pid}, 응답 ${fmt(ms)}ms, 상태 ${resp.optInt("states")}개, RSS ${mem.first}kB")
    }

    private fun runExperiment() {
        runOnUiThread { logView.text = "" }
        say("기기 ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        say("실행 파일 ${server.exe.length()} bytes: ${server.exe}")
        val prepMs = server.prepare()
        say("데이터 준비 ${prepMs}ms (0 이면 이미 풀려 있음), 풀린 크기 ${server.dataBytes()} bytes")

        // 먼저 컴파일된 코드만으로 돌려 보고, 안 되면 .ir 을 읽는 방식으로 한 번 더 해 본다.
        for (mode in listOf("sig", "all")) {
            say("")
            say("=== --ir $mode ===")
            val ok = try {
                runWith(mode, prepMs)
            } catch (e: Exception) {
                say("실패: $e")
                Log.e(GardenServer.TAG, "run with --ir $mode failed", e)
                false
            }
            if (ok) return
        }
        say("두 방식 모두 문제가 있었음. 위 로그를 확인.")
    }

    /** 한 가지 방식으로 전체 측정을 돌린다. 문제가 하나도 없으면 true. */
    private fun runWith(mode: String, prepMs: Long): Boolean {
        val startMs = server.start(irMode = mode)
        val pidAtStart = server.pid
        say("서버 시작 ${startMs}ms, pid $pidAtStart, ${server.ready}")

        var problems = 0
        saved.clear()
        for (step in checks + ten) {
            val (ms, problem) = runStep(step, verbose = true)
            if (problem != null) problems++
            if (ms < 0) break
        }

        // 택틱 10줄을 rounds 번 반복한다. 첫 줄과 그 뒤를 나눠서 본다.
        var first = -1.0
        val rest = ArrayList<Double>()
        val inside = ArrayList<Double>()
        for (round in 1..rounds) {
            for (step in ten) {
                val (ms, problem) = runStep(step, verbose = false)
                if (problem != null) problems++
                if (step.cmd == "runTactic" && ms >= 0) {
                    if (first < 0) first = ms else rest.add(ms)
                    inside.add(lastInsideUs / 1000.0)
                }
            }
        }
        rest.sort()
        inside.sort()
        val median = percentile(rest, 0.5)
        val p90 = percentile(rest, 0.9)
        val max = rest.lastOrNull() ?: -1.0
        val mem = server.memoryKb()
        val samePid = server.isAlive && server.pid == pidAtStart
        say("")
        say("택틱 10줄 x $rounds 회: 첫 줄 ${fmt(first)}ms, 그 뒤 중앙값 ${fmt(median)}ms, p90 ${fmt(p90)}ms, 최대 ${fmt(max)}ms")
        say("서버 안에서 쓴 시간 중앙값 ${fmt(percentile(inside, 0.5))}ms")
        say("같은 프로세스 유지: $samePid (pid ${server.pid}), RSS ${mem.first}kB, 최대 RSS ${mem.second}kB")
        say("문제 ${problems}건")

        val result = JSONObject()
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("api", Build.VERSION.SDK_INT)
            .put("irMode", mode)
            .put("exeBytes", server.exe.length())
            .put("dataBytes", server.dataBytes())
            .put("prepareMs", prepMs)
            .put("startMs", startMs)
            .put("firstTacticMs", first)
            .put("medianMs", median)
            .put("p90Ms", p90)
            .put("maxMs", max)
            .put("insideMedianMs", percentile(inside, 0.5))
            .put("tactics", rest.size + 1)
            .put("sameProcess", samePid)
            .put("rssKb", mem.first)
            .put("peakRssKb", mem.second)
            .put("problems", problems)
        say("GARDEN_EXP_RESULT $result")
        return problems == 0
    }

    private var lastInsideUs = 0L

    /** 요청 하나를 보낸다. (걸린 시간 ms, 문제 설명 또는 null) 을 돌려준다. 서버가 죽었으면 시간은 -1. */
    private fun runStep(step: Step, verbose: Boolean): Pair<Double, String?> {
        val req = JSONObject().put("cmd", step.cmd)
        step.theorem?.let { req.put("theorem", it) }
        step.statement?.let { req.put("statement", it) }
        step.tactic?.let { req.put("tactic", it) }
        step.state?.let { req.put("stateId", saved[it] ?: -1) }

        val t0 = System.nanoTime()
        val resp = try {
            server.request(req)
        } catch (e: Exception) {
            say("> $req")
            say("  서버와 통신 실패: $e")
            return Pair(-1.0, e.toString())
        }
        val ms = (System.nanoTime() - t0) / 1e6
        lastInsideUs = resp.optLong("us")
        val ok = resp.optBoolean("ok")
        if (ok && step.save != null) saved[step.save] = resp.optInt("stateId")

        val error = resp.optJSONObject("error")
        val problem: String? = when {
            step.fail != null ->
                if (ok) "오류 ${step.fail} 를 기대했는데 성공함"
                else if (error?.optString("kind") != step.fail) "오류 ${step.fail} 를 기대했는데 ${error?.optString("kind")}"
                else null
            !ok -> "실패: $error"
            step.done && !(resp.optBoolean("done") && resp.optBoolean("proofOk")) -> "증명이 끝나고 통과해야 하는데 아님"
            step.proofOk != null && resp.optBoolean("proofOk") != step.proofOk -> "proofOk 가 ${step.proofOk} 여야 함"
            else -> null
        }

        if (verbose || problem != null) {
            say("> $req")
            say("< ${fmt(ms)}ms (서버 안 ${resp.optLong("us")}us)" + if (problem != null) "   <-- 문제: $problem" else "")
            if (ok) {
                val goals = resp.optJSONArray("goals")
                if (goals != null) {
                    for (i in 0 until goals.length()) {
                        val g = goals.getJSONObject(i)
                        val hyps = g.getJSONArray("hyps")
                        val parts = (0 until hyps.length()).map {
                            val h = hyps.getJSONObject(it)
                            "${h.getString("name")} : ${h.getString("type")}"
                        }
                        say("    ${g.optString("case")}: ${parts.joinToString(", ")} ⊢ ${g.getString("target")}")
                    }
                }
                if (resp.has("done")) say("    done=${resp.optBoolean("done")} proofOk=${resp.opt("proofOk")} stateId=${resp.opt("stateId")}")
            } else {
                say("    error ${error?.optString("kind")}: ${error?.optString("message")?.lineSequence()?.firstOrNull()}")
            }
        }
        return Pair(ms, problem)
    }

    private fun percentile(sorted: List<Double>, p: Double): Double =
        if (sorted.isEmpty()) -1.0 else sorted[minOf(sorted.size - 1, (sorted.size * p).toInt())]

    private fun fmt(ms: Double): String = String.format("%.2f", ms)
}
