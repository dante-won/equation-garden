package org.comseung.mylean.engine.process

import org.comseung.mylean.engine.api.EngineTimeoutException
import org.comseung.mylean.engine.api.EngineTimeouts
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Lean 게임 서버(`garden-server`, `garden-repl`)를 자식 프로세스로 띄우고 표준 입출력으로 JSON 한 줄씩 주고받는다.
 *
 * 프로세스와 말하는 일은 모두 전용 스레드 하나에서 차례로 한다. 부르는 쪽은 그 스레드의 답을 정해진 시간만 기다리고,
 * 시간이 지나면 프로세스를 죽인다. 한 번 죽은 것은 다시 쓰지 않는다. 새 서버가 필요하면 새로 만든다.
 *
 * 만드는 순간 프로세스를 띄워 `ready` 줄까지 읽는다. 띄우지 못하면 [IOException] 을 던진다.
 */
class ChildProcessServer(
    command: List<String>,
    workDir: File? = null,
    startTimeoutMs: Long = EngineTimeouts.SPAWN_MS,
    /** 서버의 표준 오류 한 줄. 프로토콜이 아니므로 기록만 한다. */
    private val onStderr: (String) -> Unit = {},
    /**
     * pid 를 받아 그 프로세스를 SIGKILL 로 끝내는 길. Android 에서는 꼭 줘야 한다:
     * 거기서는 `destroyForcibly()` 가 SIGTERM 을 보낼 뿐이라, 멈춰 있는(SIGSTOP) 자식은 죽지 않고 남는다.
     */
    private val forceKill: ((Long) -> Unit)? = null,
) {
    private val io: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "lean-io").apply { isDaemon = true }
    }
    private val process: Process
    private val reader: BufferedReader
    private val writer: BufferedWriter

    /** 서버가 뜨면서 보낸 첫 줄. */
    val readyLine: String

    /** 프로세스를 띄워 첫 줄을 받기까지 걸린 시간(ms). */
    val startMs: Double

    /** 지금까지 보낸 요청 수. 0 이면 아직 아무 상태도 없는 서버다. */
    @Volatile
    var requests: Int = 0
        private set

    init {
        val t0 = System.nanoTime()
        process = try {
            ProcessBuilder(command).directory(workDir).redirectErrorStream(false).start()
        } catch (e: IOException) {
            io.shutdownNow()
            throw e
        }
        // 표준 오류를 읽지 않으면 버퍼가 차서 서버가 멈춘다.
        Thread({
            try {
                process.errorStream.bufferedReader().forEachLine(onStderr)
            } catch (_: IOException) {
            }
        }, "lean-stderr").apply { isDaemon = true }.start()
        reader = process.inputStream.bufferedReader(Charsets.UTF_8)
        writer = process.outputStream.bufferedWriter(Charsets.UTF_8)
        readyLine = try {
            onIoThread(startTimeoutMs, "ready 줄") {
                reader.readLine() ?: throw IOException("서버가 ready 전에 끝남: ${exitInfo()}")
            }
        } catch (e: IOException) {
            kill()
            throw e
        }
        if (!readyLine.contains("\"event\":\"ready\"")) {
            kill()
            throw IOException("서버 시작 실패: $readyLine")
        }
        startMs = (System.nanoTime() - t0) / 1e6
    }

    val isAlive: Boolean get() = process.isAlive

    /** 자식 프로세스의 pid. 알 수 없으면 -1. */
    val pid: Long by lazy {
        // Process.pid() 는 Android 에 없는 버전이 있어서 직접 부르지 않는다.
        try {
            (Process::class.java.getMethod("pid").invoke(process) as Long)
        } catch (_: Exception) {
            Regex("pid=(\\d+)").find(process.toString())?.groupValues?.get(1)?.toLong() ?: -1L
        }
    }

    /**
     * 요청 한 줄을 보내고 응답 한 줄을 받는다.
     * [timeoutMs] 안에 답이 없으면 프로세스를 죽이고 [EngineTimeoutException] 을, 프로세스가 죽어 있으면 [IOException] 을 던진다.
     */
    fun exchange(requestLine: String, timeoutMs: Long): String =
        onIoThread(timeoutMs, "응답") {
            requests++
            writer.write(requestLine)
            writer.write("\n")
            writer.flush()
            reader.readLine() ?: throw IOException("서버가 응답 없이 끝남: ${exitInfo()}")
        }

    /** 프로세스를 바로 죽인다. 여러 번 불러도 된다. */
    fun kill() {
        process.destroyForcibly()
        if (forceKill != null && pid > 0) {
            try {
                forceKill.invoke(pid)
            } catch (_: Exception) {
            }
        }
        io.shutdownNow()
    }

    private fun <T> onIoThread(timeoutMs: Long, what: String, block: () -> T): T {
        val future = try {
            io.submit(Callable(block))
        } catch (e: RejectedExecutionException) {
            throw IOException("서버가 이미 끝남: ${exitInfo()}")
        }
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            kill()
            throw EngineTimeoutException("${timeoutMs}ms 안에 ${what}이 오지 않아 서버를 끝냄")
        } catch (e: ExecutionException) {
            val cause = e.cause
            kill()
            throw if (cause is IOException) cause else IOException("서버와 말하다 실패: $cause", cause)
        } catch (e: InterruptedException) {
            kill()
            Thread.currentThread().interrupt()
            throw IOException("기다리다 끊김")
        }
    }

    private fun exitInfo(): String = try {
        if (process.waitFor(500, TimeUnit.MILLISECONDS)) "exit ${process.exitValue()}" else "아직 실행 중"
    } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
        "알 수 없음"
    }
}
