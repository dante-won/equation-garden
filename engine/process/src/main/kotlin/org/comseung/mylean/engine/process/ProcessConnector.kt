package org.comseung.mylean.engine.process

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comseung.mylean.engine.api.EngineConnector
import org.comseung.mylean.engine.api.EngineTimeouts
import org.comseung.mylean.engine.api.ServerLink
import java.io.File

/**
 * 같은 프로세스에서 서버를 자식으로 바로 띄우는 [EngineConnector]. PC 의 테스트와 도구에서 쓴다.
 * 폰에서는 `:engine:native` 가 같은 [ChildProcessServer] 를 `:lean` 프로세스 안에서 띄운다.
 */
class ProcessConnector(
    private val command: List<String>,
    private val workDir: File? = null,
    /** 요청 한 줄을 기다려 줄 시간(ms). */
    private val timeoutFor: (String) -> Long = EngineTimeouts::forRequest,
    private val onStderr: (String) -> Unit = {},
) : EngineConnector {

    /** 지금 떠 있는 서버. 테스트가 죽여 보는 데 쓴다. */
    @Volatile
    var current: ChildProcessServer? = null
        private set

    override suspend fun connect(): ServerLink = withContext(Dispatchers.IO) {
        current?.kill()
        val server = ChildProcessServer(command, workDir, onStderr = onStderr)
        current = server
        Link(server, timeoutFor)
    }

    override suspend fun close() {
        current?.kill()
        current = null
    }

    private class Link(private val server: ChildProcessServer, private val timeoutFor: (String) -> Long) : ServerLink {
        override val readyLine: String get() = server.readyLine

        override suspend fun exchange(requestLine: String): String = withContext(Dispatchers.IO) {
            server.exchange(requestLine, timeoutFor(requestLine))
        }

        override suspend fun close() {
            server.kill()
        }
    }
}
