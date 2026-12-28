package org.comseung.mylean.engine.api

/** 방금 뜬 서버 하나와 이어진 길. 서버가 죽으면 이 길도 끝이고, 새 길은 [EngineConnector.connect] 로 얻는다. */
interface ServerLink : LineTransport {
    /** 서버가 뜨면서 보낸 첫 줄(`{"event":"ready",…}`). */
    val readyLine: String
}

/**
 * 서버를 띄우는 쪽. 폰에서는 `:lean` 프로세스의 서비스, PC 에서는 자식 프로세스다.
 *
 * [connect] 는 부를 때마다 아무 상태도 없는 새 서버에 닿는 길을 준다. 앞서 준 길은 그때부터 쓸 수 없다.
 * 띄우지 못하면 [IOException] 을 던진다.
 */
interface EngineConnector {
    suspend fun connect(): ServerLink

    /** 서버를 내리고 붙잡고 있던 것을 놓는다. */
    suspend fun close() {}
}

/**
 * 서버가 정해진 시간 안에 답하지 않아 죽였다는 뜻. 그 서버가 들고 있던 증명 상태는 사라졌다.
 * 서버가 스스로 끊고 돌려주는 `timeout` 오류(응답 한 줄)와는 다르다.
 */
class EngineTimeoutException(message: String) : IOException(message)

/** 요청 한 줄을 기다려 줄 시간. `start` 는 커스텀 정리를 모두 다시 증명하므로 길게 준다. */
object EngineTimeouts {
    /** 서버가 한 수를 스스로 끊는 벽시계 한도. 서버의 `--timeout-ms` 로 넘긴다. */
    const val SERVER_TACTIC_MS = 3_000L

    /** 보통 요청. 서버의 한도보다 넉넉하게 길어서, 이 시간을 넘겼다면 서버가 정말 멈춘 것이다. */
    const val REQUEST_MS = 5_000L

    const val START_MS = 60_000L

    /** 프로세스를 띄워 `ready` 줄을 받기까지. */
    const val SPAWN_MS = 20_000L

    fun forRequest(requestLine: String): Long =
        if (requestLine.contains("\"cmd\":\"start\"")) START_MS else REQUEST_MS
}
