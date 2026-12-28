package org.comseung.mylean.engine.lean

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.util.Log
import org.comseung.mylean.engine.api.EngineTimeoutException

/**
 * `:lean` 프로세스에서 도는 bound service. UI 프로세스는 Binder 로 JSON 줄만 주고받는다.
 *
 * 묶인 동안에만 살아 있다. UI 프로세스가 사라지면 서비스가 내려가고 Lean 서버도 함께 끝난다.
 * 이 프로세스가 통째로 죽으면 Lean 서버는 표준 입력이 닫힌 것을 보고 스스로 끝난다.
 */
class LeanService : Service() {

    private lateinit var host: LeanHost
    private lateinit var binder: IBinder

    override fun onCreate() {
        super.onCreate()
        host = LeanHost(applicationContext)
        binder = LeanBinder(host)
        // 환경을 읽는 시간을 숨긴다: 첫 요청이 오기 전에 미리 띄워 둔다.
        Thread({
            try {
                host.open()
            } catch (e: Exception) {
                Log.w(LeanHost.TAG, "미리 띄우기 실패: ${e.message}")
            }
        }, "lean-prewarm").start()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        host.shutdown()
        super.onDestroy()
    }
}

private class LeanBinder(private val host: LeanHost) : Binder() {

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        if (code != LeanIpc.OPEN && code != LeanIpc.EXCHANGE && code != LeanIpc.INFO) {
            return super.onTransact(code, data, reply, flags)
        }
        data.enforceInterface(LeanIpc.DESCRIPTOR)
        var status = LeanIpc.OK
        var generation = 0
        val text: String = try {
            when (code) {
                LeanIpc.OPEN -> host.open().let {
                    generation = it.generation
                    it.readyLine
                }
                LeanIpc.EXCHANGE -> {
                    generation = data.readInt()
                    val timeoutMs = data.readLong()
                    val line = data.readString() ?: ""
                    host.exchange(generation, line, timeoutMs)
                }
                else -> host.info()
            }
        } catch (e: EngineTimeoutException) {
            status = LeanIpc.TIMEOUT
            e.message ?: e.toString()
        } catch (e: Exception) {
            status = if (code == LeanIpc.OPEN) LeanIpc.FAILED else LeanIpc.LOST
            e.message ?: e.toString()
        }
        reply?.writeInt(status)
        reply?.writeInt(generation)
        reply?.writeString(text)
        return true
    }
}
