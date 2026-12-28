package org.comseung.mylean.engine.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.withContext
import org.comseung.mylean.engine.api.EngineConnector
import org.comseung.mylean.engine.api.EngineTimeoutException
import org.comseung.mylean.engine.api.EngineTimeouts
import org.comseung.mylean.engine.api.IOException
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.RecoveringProofEngine
import org.comseung.mylean.engine.api.ServerLink
import org.comseung.mylean.engine.ios.host.garden_host_start
import platform.posix.EAGAIN
import platform.posix.EINTR
import platform.posix.ENXIO
import platform.posix.O_NONBLOCK
import platform.posix.O_RDONLY
import platform.posix.O_WRONLY
import platform.posix.POLLIN
import platform.posix.close
import platform.posix.errno
import platform.posix.fcntl
import platform.posix.F_SETFL
import platform.posix.mkdir
import platform.posix.mkfifo
import platform.posix.open
import platform.posix.poll
import platform.posix.pollfd
import platform.posix.read
import platform.posix.unlink
import platform.posix.usleep
import platform.posix.write
import kotlin.time.TimeSource

/**
 * iOS 앱 안의 Lean 서버로 가는 길. 안드로이드의 `LeanServiceConnector` 와 같은 일을 한다.
 *
 * iOS 는 프로세스를 따로 띄울 수 없어서 서버가 앱 안의 스레드 하나에서 돈다(`Embedded.lean`).
 * 주고받는 줄은 [workDir] 아래의 이름 있는 파이프로 다닌다. [connect] 할 때마다 서버는 환경을 다시 읽고
 * 상태 번호를 0부터 다시 세므로, 새 프로세스를 띄운 것과 같은 "방금 뜬 서버"가 된다.
 *
 * 안드로이드와 다른 점 하나: 답이 오지 않는 서버를 죽일 수 없다. 그때는 [EngineTimeoutException] 을 던지고
 * 이 연결자는 [stuck] 이 되어, 그 뒤의 [connect] 는 모두 실패한다. 앱을 다시 열어야 풀린다.
 *
 * @param dataRoot 데이터 묶음(`gardendata`)을 푼 폴더. 서버의 `--root`.
 * @param workDir 파이프를 둘 폴더. 앱의 임시 폴더 아래에 둔다. 이 연결자만 쓴다.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
class IosLeanConnector(
    private val dataRoot: String,
    private val workDir: String,
    private val tacticTimeoutMs: Long = EngineTimeouts.SERVER_TACTIC_MS,
) : EngineConnector {

    /** 파이프를 읽고 쓰는 일은 이 스레드 하나가 차례로 한다. */
    private val io = newSingleThreadContext("garden-io")

    private var started = false
    private var nextConnection = 0
    private var current: Link? = null

    /** 서버가 답하지 않아 더는 쓸 수 없는지. 참이 되면 [IosLeanEngine.stuck] 으로도 알린다(화면이 안내를 띄운다). */
    var stuck = false
        private set(value) {
            field = value
            if (value) IosLeanEngine.reportStuck()
        }

    /**
     * 테스트용: 답을 기다리는 시간을 이 값(ms)으로 바꾼다. 아주 짧게 두면 멀쩡한 서버도 "답하지 않는 서버"가 되어
     * 멈춘 서버를 다루는 길을 지나가 볼 수 있다. 보통은 null 이고 [EngineTimeouts] 를 따른다.
     */
    var requestTimeoutForTest: Long? = null

    override suspend fun connect(): ServerLink = withContext(io) {
        if (stuck) throw IOException("Lean 서버가 답하지 않는다. 앱을 다시 열어야 한다")
        current?.hangUp()
        current = null
        val n = nextConnection
        if (!started) {
            mkdir(workDir, 0x1C0u) // 0700
            makePipes(0)
            val error = garden_host_start(workDir, dataRoot, tacticTimeoutMs.toInt(), STACK_MB)
            if (error != 0) throw IOException("Lean 스레드를 띄우지 못함: pthread_create $error")
            started = true
        }
        // 서버는 이 연결이 끝나면 곧바로 다음 파이프를 연다. 그 전에 만들어 둔다.
        makePipes(n + 1)
        nextConnection = n + 1
        val deadline = TimeSource.Monotonic.markNow() + kotlin.time.Duration.parse("${EngineTimeouts.SPAWN_MS}ms")
        // 읽는 쪽(서버)이 아직 열지 않은 파이프는 O_NONBLOCK 으로 열면 ENXIO 다. 서버가 열 때까지 기다린다.
        var input = -1
        while (input < 0) {
            input = open("$workDir/in.$n", O_WRONLY or O_NONBLOCK)
            if (input >= 0) break
            if (errno != ENXIO && errno != EINTR) throw IOException("파이프를 열지 못함: in.$n errno $errno")
            if (deadline.hasPassedNow()) {
                stuck = true
                throw EngineTimeoutException("${EngineTimeouts.SPAWN_MS}ms 안에 Lean 서버가 연결을 받지 않음")
            }
            usleep(2_000u)
        }
        fcntl(input, F_SETFL, 0) // 쓰기는 기다리는 방식으로
        // 서버는 in 을 연 다음 곧바로 out 을 연다.
        val output = open("$workDir/out.$n", O_RDONLY)
        if (output < 0) {
            close(input)
            throw IOException("파이프를 열지 못함: out.$n errno $errno")
        }
        fcntl(output, F_SETFL, O_NONBLOCK)
        unlink("$workDir/in.$n")
        unlink("$workDir/out.$n")
        val link = Link(input, output)
        val ready = try {
            link.readLine(EngineTimeouts.SPAWN_MS) ?: throw IOException("Lean 서버가 첫 줄 없이 끊음")
        } catch (e: EngineTimeoutException) {
            stuck = true
            throw e
        }
        link.readyLine = ready
        current = link
        link
    }

    override suspend fun close() = withContext(io) {
        current?.hangUp()
        current = null
    }

    private fun makePipes(n: Int) {
        for (name in listOf("in.$n", "out.$n")) {
            unlink("$workDir/$name")
            if (mkfifo("$workDir/$name", 0x180u) != 0) throw IOException("파이프를 만들지 못함: $name errno $errno") // 0600
        }
    }

    private inner class Link(private var input: Int, private var output: Int) : ServerLink {
        override var readyLine: String = ""
        private val chunk = ByteArray(1 shl 16)
        private var pending = ByteArray(0)

        override suspend fun exchange(requestLine: String): String = withContext(io) {
            if (input < 0) throw IOException("끊긴 연결")
            val bytes = (requestLine + "\n").encodeToByteArray()
            var sent = 0
            bytes.usePinned { pinned ->
                while (sent < bytes.size) {
                    val n = write(input, pinned.addressOf(sent), (bytes.size - sent).toULong()).toInt()
                    if (n < 0) {
                        if (errno == EINTR) continue
                        throw IOException("Lean 서버에 쓰지 못함: errno $errno")
                    }
                    sent += n
                }
            }
            val timeoutMs = requestTimeoutForTest ?: EngineTimeouts.forRequest(requestLine)
            try {
                readLine(timeoutMs) ?: throw IOException("Lean 서버가 답 없이 끊음")
            } catch (e: EngineTimeoutException) {
                stuck = true
                throw e
            }
        }

        override suspend fun close() = withContext(io) { hangUp() }

        /** 줄 하나. 서버가 끊었으면 null. [timeoutMs] 안에 줄이 끝나지 않으면 [EngineTimeoutException]. */
        fun readLine(timeoutMs: Long): String? {
            val start = TimeSource.Monotonic.markNow()
            while (true) {
                val end = pending.indexOf('\n'.code.toByte())
                if (end >= 0) {
                    val line = pending.decodeToString(0, end)
                    pending = pending.copyOfRange(end + 1, pending.size)
                    return line
                }
                // 먼저 읽어 본다(파이프는 O_NONBLOCK). 서버가 닫았으면 0 이 온다.
                // macOS 의 poll 은 파이프의 상대가 닫은 것을 알려 주지 않을 때가 있어서, poll 은 짧게만 기다리는 데 쓴다.
                val n = chunk.usePinned { read(output, it.addressOf(0), chunk.size.toULong()).toInt() }
                if (n == 0) return null
                if (n < 0) {
                    if (errno != EAGAIN && errno != EINTR) throw IOException("Lean 서버에서 읽지 못함: errno $errno")
                    val left = timeoutMs - start.elapsedNow().inWholeMilliseconds
                    if (left <= 0) throw EngineTimeoutException("${timeoutMs}ms 안에 Lean 서버의 답이 오지 않음")
                    memScoped {
                        val fd = alloc<pollfd>()
                        fd.fd = output
                        fd.events = POLLIN.toShort()
                        poll(fd.ptr, 1u, minOf(left, POLL_MS).toInt())
                    }
                    continue
                }
                pending += chunk.copyOfRange(0, n)
            }
        }

        /** 연결을 끝낸다. 서버가 이 연결을 닫을 때까지 기다려야 다음 연결이 새 서버에 닿는다. */
        fun hangUp() {
            if (input < 0) return
            close(input)
            input = -1
            try {
                while (readLine(EngineTimeouts.REQUEST_MS) != null) { /* 남은 줄을 버린다 */ }
            } catch (e: EngineTimeoutException) {
                stuck = true
            } catch (e: IOException) {
                // 이미 끊겼다
            }
            close(output)
            output = -1
        }
    }

    companion object {
        /** Lean 스레드의 스택. 데스크톱과 안드로이드의 주 스레드와 같은 8 MB. */
        const val STACK_MB = 8

        /** 답을 기다리며 한 번에 자는 가장 긴 시간. 서버가 연결을 닫은 것은 이 간격으로 알아챈다. */
        private const val POLL_MS = 50L
    }
}

/** 앱이 쓰는 엔진: 연결이 끊기면 다시 이어 같은 수를 다시 둔다([RecoveringProofEngine]). */
object IosLeanEngine {
    private val stuckState = MutableStateFlow(false)

    /**
     * Lean 서버가 답하지 않게 되었는지. iOS 에서는 멈춘 서버를 죽이고 다시 띄울 수 없어서, 한번 참이 되면 앱을 다시 열 때까지 참이다.
     * 앱은 이것을 보고 "앱을 다시 열어 주세요" 안내를 띄운다.
     */
    val stuck: StateFlow<Boolean> = stuckState

    /** 서버가 답하지 않는다고 알린다. [IosLeanConnector] 가 부른다. */
    fun reportStuck() {
        stuckState.value = true
    }

    fun create(dataRoot: String, workDir: String): ProofEngine = RecoveringProofEngine(IosLeanConnector(dataRoot, workDir))
}
