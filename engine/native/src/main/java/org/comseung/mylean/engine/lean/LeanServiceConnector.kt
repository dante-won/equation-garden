package org.comseung.mylean.engine.lean

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import android.os.RemoteException
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import org.comseung.mylean.engine.api.EngineConnector
import org.comseung.mylean.engine.api.EngineTimeoutException
import org.comseung.mylean.engine.api.EngineTimeouts
import org.comseung.mylean.engine.api.ServerLink
import org.json.JSONObject
import java.io.IOException

/** `:lean` 프로세스와 그 안의 Lean 서버가 지금 어떤지. 측정과 테스트에 쓴다. */
data class LeanDiagnostics(
    /** `:lean` 프로세스의 pid. */
    val servicePid: Int,
    /** Lean 서버(자식 프로세스)의 pid. 떠 있지 않으면 -1. */
    val childPid: Int,
    /** 서버를 띄울 때마다 오르는 번호. */
    val generation: Int,
    val readyLine: String,
    /** 지금 서버가 받은 요청 수. */
    val requests: Int,
    /** 데이터 묶음을 푸는 데 걸린 시간(ms). 이미 풀려 있었으면 0. */
    val prepareMs: Long,
    /** 서버 프로세스를 띄워 `ready` 줄을 받기까지(ms). */
    val spawnMs: Double,
    val exeBytes: Long,
    val dataBytes: Long,
    val childRssKb: Long,
    val childPeakRssKb: Long,
    val serviceRssKb: Long,
    val servicePeakRssKb: Long,
    /** 느린 묶음(배경 cgroup)에 남은 서버를 버리고 새로 띄운 횟수. */
    val heldBackRestarts: Int = 0,
    /** 지금 서버가 느린 묶음에 있는가. 앱이 앞에 있는데 true 면 서버가 느리게 돈다. */
    val childSlowGroup: Boolean = false,
)

/**
 * UI 프로세스 쪽에서 [LeanService] 에 묶여 서버로 가는 길을 내주는 [EngineConnector].
 *
 * `:lean` 프로세스가 죽으면 시스템이 서비스를 다시 띄워 다시 묶어 준다. 그때까지 [connect] 가 기다린다.
 * 서비스가 스스로 지키는 시간 제한 말고도 여기서 한 번 더 지킨다: Binder 호출이 돌아오지 않으면 `:lean` 프로세스를 죽인다.
 */
class LeanServiceConnector(context: Context) : EngineConnector {

    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    /** 묶기 한 번. 프로세스가 죽으면 이 묶기는 버리고 새로 묶는다. */
    private inner class Binding : ServiceConnection {
        val service = CompletableDeferred<IBinder>()

        /** 이 묶기로 받은 Binder 는 죽은 프로세스의 것이다. */
        @Volatile
        var lost = false

        override fun onServiceConnected(name: ComponentName?, binder: IBinder) {
            // 시스템이 죽은 서비스를 다시 띄워 붙여 준 경우다. 그쪽은 기다리지 않고 새로 묶으므로 이 묶기는 버린다.
            if (!service.complete(binder)) lost = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            lost = true
        }

        override fun onBindingDied(name: ComponentName?) {
            lost = true
        }
    }

    private var binding: Binding? = null

    @Volatile
    private var servicePid = -1

    override suspend fun connect(): ServerLink {
        var last: IOException? = null
        repeat(2) {
            try {
                val service = awaitBinder()
                val reply = call(service, LeanIpc.OPEN, EngineTimeouts.SPAWN_MS + BACKSTOP_MS) {}
                if (reply.status != LeanIpc.OK) throw IOException(reply.text)
                // 죽여야 할 때를 대비해 pid 를 알아 둔다.
                try {
                    diagnostics(service)
                } catch (_: IOException) {
                }
                return Link(service, reply.generation, reply.text)
            } catch (e: ServiceGone) {
                // 죽은 프로세스의 Binder 였다. 풀고 다시 묶어 본다.
                last = e
                unbind()
            }
        }
        throw last ?: IOException("LeanService 에 닿지 못함")
    }

    override suspend fun close() {
        unbind()
    }

    /** 지금 상태. 서비스에 묶여 있지 않으면 묶는다. */
    suspend fun diagnostics(): LeanDiagnostics = diagnostics(awaitBinder())

    private suspend fun diagnostics(service: IBinder): LeanDiagnostics {
        val reply = call(service, LeanIpc.INFO, BACKSTOP_MS) {}
        if (reply.status != LeanIpc.OK) throw IOException(reply.text)
        val o = JSONObject(reply.text)
        return LeanDiagnostics(
            servicePid = o.getInt("servicePid"),
            childPid = o.getInt("childPid"),
            generation = o.getInt("generation"),
            readyLine = o.getString("readyLine"),
            requests = o.getInt("requests"),
            prepareMs = o.getLong("prepareMs"),
            spawnMs = o.getDouble("spawnMs"),
            exeBytes = o.getLong("exeBytes"),
            dataBytes = o.getLong("dataBytes"),
            childRssKb = o.getLong("childRssKb"),
            childPeakRssKb = o.getLong("childPeakRssKb"),
            serviceRssKb = o.getLong("serviceRssKb"),
            servicePeakRssKb = o.getLong("servicePeakRssKb"),
            heldBackRestarts = o.optInt("heldBackRestarts"),
            childSlowGroup = o.optBoolean("childSlowGroup"),
        ).also { servicePid = it.servicePid }
    }

    /**
     * 살아 있는 서비스의 Binder 를 준다. 묶여 있지 않거나 묶어 둔 프로세스가 죽었으면 새로 묶는다.
     * 죽은 서비스를 시스템이 다시 띄워 주기를 기다리지 않는다(거듭 죽으면 시스템이 점점 늦게 띄운다).
     */
    private suspend fun awaitBinder(): IBinder {
        repeat(3) {
            val current = synchronized(lock) {
                var b = binding
                if (b != null && b.lost) {
                    release(b)
                    b = null
                }
                if (b == null) {
                    b = Binding()
                    if (!app.bindService(Intent(app, LeanService::class.java), b, Context.BIND_AUTO_CREATE)) {
                        release(b)
                        throw IOException("LeanService 에 묶을 수 없음")
                    }
                    binding = b
                }
                b
            }
            val service = withTimeoutOrNull(BIND_TIMEOUT_MS) { current.service.await() }
            if (service != null && service.isBinderAlive && !current.lost) return service
            synchronized(lock) {
                if (binding === current) release(current)
            }
        }
        throw ServiceGone("LeanService 가 뜨지 않음")
    }

    private fun unbind() {
        synchronized(lock) {
            binding?.let { release(it) }
        }
    }

    /** [lock] 을 쥐고 부른다. */
    private fun release(b: Binding) {
        try {
            app.unbindService(b)
        } catch (_: IllegalArgumentException) {
        }
        if (binding === b) binding = null
    }

    private class Reply(val status: Int, val generation: Int, val text: String)

    /** `:lean` 프로세스가 죽어서 호출이 닿지 않았다. */
    private class ServiceGone(message: String) : IOException(message)

    /**
     * Binder 호출 하나. 기다리는 동안 스레드가 막히므로 IO 스레드에서 부르고, [backstopMs] 안에 돌아오지 않으면
     * `:lean` 프로세스를 죽여 호출을 풀어 준다.
     */
    private suspend fun call(service: IBinder, code: Int, backstopMs: Long, write: (Parcel) -> Unit): Reply {
        val pending = scope.async {
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            try {
                data.writeInterfaceToken(LeanIpc.DESCRIPTOR)
                write(data)
                if (!service.transact(code, data, reply, 0)) throw IOException("LeanService 가 모르는 호출: $code")
                Reply(reply.readInt(), reply.readInt(), reply.readString() ?: "")
            } catch (e: RemoteException) {
                throw ServiceGone("Lean 프로세스가 죽음: $e")
            } finally {
                data.recycle()
                reply.recycle()
            }
        }
        val reply = withTimeoutOrNull(backstopMs) { pending.await() }
        if (reply != null) return reply
        Log.w(TAG, "Binder 호출이 ${backstopMs}ms 안에 돌아오지 않아 :lean 프로세스(pid $servicePid)를 끝냄")
        if (servicePid > 0) Process.killProcess(servicePid)
        throw EngineTimeoutException("Lean 프로세스가 ${backstopMs}ms 안에 답하지 않아 끝냄")
    }

    private inner class Link(
        private val service: IBinder,
        private val generation: Int,
        override val readyLine: String,
    ) : ServerLink {

        override suspend fun exchange(requestLine: String): String {
            val timeoutMs = EngineTimeouts.forRequest(requestLine)
            val reply = call(service, LeanIpc.EXCHANGE, timeoutMs + BACKSTOP_MS) {
                it.writeInt(generation)
                it.writeLong(timeoutMs)
                it.writeString(requestLine)
            }
            return when (reply.status) {
                LeanIpc.OK -> reply.text
                LeanIpc.TIMEOUT -> throw EngineTimeoutException(reply.text)
                else -> throw IOException(reply.text)
            }
        }
    }

    private companion object {
        const val TAG = "LeanEngine"

        /** 서비스가 떠서 묶이기까지 기다려 줄 시간. */
        const val BIND_TIMEOUT_MS = 10_000L

        /** 서비스 쪽 시간 제한에 더 얹어 주는 여유. 이것마저 넘기면 `:lean` 프로세스가 멈춘 것이다. */
        const val BACKSTOP_MS = 3_000L
    }
}
