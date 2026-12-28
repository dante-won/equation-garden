package org.comseung.mylean.engine.lean

import android.content.Context
import android.os.Process
import android.os.SystemClock
import android.util.Log
import org.comseung.mylean.engine.api.EngineTimeoutException
import org.comseung.mylean.engine.api.EngineTimeouts
import org.comseung.mylean.engine.process.ChildProcessServer
import org.comseung.mylean.engine.process.SchedGroups
import org.json.JSONObject
import java.io.File
import java.io.IOException

/**
 * `:lean` 프로세스 안에서 Lean 서버(자식 프로세스) 하나를 돌본다.
 *
 * 서버와 말하는 일은 [ChildProcessServer] 의 전용 스레드 하나가 차례로 하고, Binder 스레드는 그 답을 기다리기만 한다.
 * 답이 시간 안에 오지 않으면 서버를 죽인다. 죽은 서버는 다음 [open] 때 새로 띄운다.
 * 서버가 바뀔 때마다 세대 번호가 오르므로, 예전 서버의 번호(stateId)를 든 요청이 새 서버로 가는 일은 없다.
 *
 * 앱이 뒤에 있을 때 뜬 서버는 느린 묶음(배경 cgroup)에 남는다([SchedGroups]). 요청을 받을 때 그것을 알아보고
 * 서버를 버린다. 위층([org.comseung.mylean.engine.api.RecoveringProofEngine])이 새로 띄워 두었던 수를 재생한다.
 */
internal class LeanHost(private val context: Context) {

    class Opened(val generation: Int, val readyLine: String)

    private val files = LeanFiles(context)
    private var server: ChildProcessServer? = null
    private var generation = 0

    @Volatile
    private var prepareMs = -1L

    /** 느린 묶음에 남은 서버를 버린 횟수. */
    @Volatile
    private var heldBackRestarts = 0

    /** 새로 띄워도 느린 묶음이라면 이 기기에서는 묶음 이름으로 알 수 없는 것이다. 그때는 더 보지 않는다. */
    @Volatile
    private var watchSchedGroup = true

    @Volatile
    private var schedCheckedAt = 0L

    /**
     * 아무 요청도 받지 않은 서버를 마련한다. 떠 있는 서버가 아직 요청을 받은 적이 없으면 그대로 쓴다
     * (서비스가 뜰 때 미리 띄워 둔 서버가 이 경우다).
     */
    @Synchronized
    fun open(): Opened {
        val current = server
        if (current != null && current.isAlive && current.requests == 0) {
            // 미리 띄워 둔 서버가 앱이 뒤에 있을 때 뜬 것이면 쓰지 않는다.
            if (!heldBack(current, force = true)) return Opened(generation, current.readyLine)
            heldBackRestarts++
            Log.w(TAG, "미리 띄운 서버(pid ${current.pid})가 배경 묶음에 남아 있어 새로 띄움")
        }
        current?.kill()
        server = null
        val unpacked = files.prepare()
        if (prepareMs < 0 || unpacked > 0) prepareMs = unpacked
        // 띄우는 사이에 앱이 앞으로 오면 이 프로세스만 앞 묶음으로 옮겨진다. 그래서 띄우기 전의 묶음을 적어 둔다.
        val slowBefore = cgroupOf(Process.myPid())?.let { SchedGroups.isSlow(it) } ?: true
        val started = ChildProcessServer(
            files.command(EngineTimeouts.SERVER_TACTIC_MS),
            workDir = context.cacheDir,
            onStderr = { Log.w(TAG, "stderr: $it") },
            // Android 의 destroyForcibly() 는 SIGTERM 이라 얼어붙은 서버를 못 죽인다. SIGKILL 을 직접 보낸다.
            forceKill = { pid -> Process.killProcess(pid.toInt()) },
        )
        server = started
        generation++
        Log.i(TAG, "garden-server 를 띄움: 세대 $generation, pid ${started.pid}, ${"%.0f".format(started.startMs)}ms")
        // 앞 묶음에서 띄웠는데도 느린 묶음이라면 포기한다. 뒤에서 띄운 것이면 다음 요청 때 알아보고 버린다.
        if (!slowBefore && heldBack(started, force = true)) {
            watchSchedGroup = false
            Log.w(TAG, "새로 띄운 서버도 배경 묶음에 있음. 묶음은 더 보지 않음")
        }
        return Opened(generation, started.readyLine)
    }

    /** @throws EngineTimeoutException 답이 없어 서버를 죽였을 때 */
    fun exchange(generation: Int, requestLine: String, timeoutMs: Long): String {
        val current = synchronized(this) {
            if (generation != this.generation) throw IOException("서버가 그 사이에 다시 떴음 (세대 $generation → ${this.generation})")
            server ?: throw IOException("서버가 떠 있지 않음")
        }
        if (heldBack(current, force = false)) {
            heldBackRestarts++
            Log.w(TAG, "서버(pid ${current.pid})가 배경 묶음에 남아 있어 버림. 다음 open 이 새로 띄움")
            current.kill()
            throw IOException("서버가 배경 묶음에 남아 있어 다시 띄움")
        }
        try {
            return current.exchange(requestLine, timeoutMs)
        } catch (e: EngineTimeoutException) {
            Log.w(TAG, "서버가 ${timeoutMs}ms 안에 답하지 않아 끝냄: $requestLine")
            throw e
        } catch (e: IOException) {
            Log.w(TAG, "서버가 죽어 있음: ${e.message}")
            throw e
        }
    }

    fun info(): String {
        val current: ChildProcessServer?
        val gen: Int
        synchronized(this) {
            current = server
            gen = generation
        }
        val child = current?.takeIf { it.isAlive }?.pid?.toInt() ?: -1
        val (childRss, childPeak) = memoryKb(child)
        val (serviceRss, servicePeak) = memoryKb(Process.myPid())
        return JSONObject()
            .put("servicePid", Process.myPid())
            .put("childPid", child)
            .put("generation", gen)
            .put("readyLine", current?.readyLine ?: "")
            .put("requests", current?.requests ?: 0)
            .put("prepareMs", prepareMs)
            .put("spawnMs", current?.startMs ?: -1.0)
            .put("exeBytes", files.exe.length())
            .put("dataBytes", files.dataBytes())
            .put("childRssKb", childRss)
            .put("childPeakRssKb", childPeak)
            .put("serviceRssKb", serviceRss)
            .put("servicePeakRssKb", servicePeak)
            .put("heldBackRestarts", heldBackRestarts)
            .put("childSlowGroup", cgroupOf(child)?.let { SchedGroups.isSlow(it) } ?: false)
            .toString()
    }

    @Synchronized
    fun shutdown() {
        server?.kill()
        server = null
    }

    /**
     * [child] 가 이 프로세스보다 느린 묶음에 남아 있는가. 요청마다 파일 둘을 읽지 않도록 [force] 가 아니면 띄엄띄엄 본다.
     * 묶음이 어긋나는 것은 앱이 뒤로 갔다 온 뒤이므로 그 사이는 이 간격보다 길다.
     */
    private fun heldBack(child: ChildProcessServer, force: Boolean): Boolean {
        if (!watchSchedGroup) return false
        val now = SystemClock.elapsedRealtime()
        if (!force && now - schedCheckedAt < SCHED_CHECK_EVERY_MS) return false
        schedCheckedAt = now
        return SchedGroups.childHeldBack(cgroupOf(Process.myPid()), cgroupOf(child.pid.toInt()))
    }

    private fun cgroupOf(pid: Int): String? {
        if (pid <= 0) return null
        return try {
            File("/proc/$pid/cgroup").readText()
        } catch (e: Exception) {
            null
        }
    }

    /** `/proc/<pid>/status` 의 VmRSS 와 VmHWM(kB). 읽지 못하면 -1. */
    private fun memoryKb(pid: Int): Pair<Long, Long> {
        if (pid <= 0) return -1L to -1L
        return try {
            val lines = File("/proc/$pid/status").readLines()
            fun field(name: String): Long =
                lines.firstOrNull { it.startsWith("$name:") }
                    ?.substringAfter(":")?.trim()?.substringBefore(" ")?.toLong() ?: -1
            field("VmRSS") to field("VmHWM")
        } catch (e: Exception) {
            -1L to -1L
        }
    }

    companion object {
        const val TAG = "LeanEngine"

        /** 서버의 묶음을 다시 보는 간격. */
        const val SCHED_CHECK_EVERY_MS = 2_000L
    }
}
