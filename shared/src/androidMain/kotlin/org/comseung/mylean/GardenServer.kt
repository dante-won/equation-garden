package org.comseung.mylean

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * 실험 2: 상주 Lean 엔진(garden-server)을 자식 프로세스로 띄우고 JSON 한 줄씩 주고받는 래퍼.
 *
 * - 실행 파일: jniLibs/arm64-v8a/libgarden.so (이름만 .so 이고 실제로는 Android용 실행 파일)
 * - 데이터: assets/gardendata.zip (게임에 필요한 .olean 과 IR 파일. 풀면 약 9MB)
 *
 * 프로세스는 한 번 띄우면 계속 살아 있고, 증명 상태는 그 프로세스 안에 stateId 로 남는다.
 * 요청은 한 번에 하나씩만 보낸다(request 가 동기화되어 있다).
 */
class GardenServer(private val context: Context) : Closeable {

    companion object {
        const val TAG = "GardenExp"
    }

    val exe: File
        get() = File(context.applicationInfo.nativeLibraryDir, "libgarden.so")

    /** .olean 파일을 풀어 두는 곳. 서버의 --root 로 넘긴다. */
    val dataDir: File
        get() = File(context.filesDir, "garden")

    private var proc: Process? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private var nextId = 0

    /** 서버가 시작하며 보낸 첫 줄({"event":"ready",…}). */
    var ready: JSONObject? = null
        private set

    /**
     * assets 의 데이터를 내부 저장소에 푼다. 걸린 시간(ms)을 돌려준다. 이미 같은 버전이면 0.
     * zip 의 첫 항목인 MANIFEST.json 이 버전 표시 역할을 한다.
     */
    fun prepare(): Long {
        val marker = File(dataDir, "MANIFEST.json")
        val t0 = System.nanoTime()
        context.assets.open("gardendata.zip").use { raw ->
            ZipInputStream(raw.buffered(1 shl 16)).use { zip ->
                val first = zip.nextEntry ?: throw IOException("gardendata.zip 이 비어 있음")
                if (first.name != "MANIFEST.json") throw IOException("gardendata.zip 의 첫 항목이 MANIFEST.json 이 아님")
                val manifest = zip.readBytes()
                if (marker.exists() && marker.readBytes().contentEquals(manifest)) return 0
                dataDir.deleteRecursively()
                dataDir.mkdirs()
                val rootPath = dataDir.canonicalPath + File.separator
                while (true) {
                    val e = zip.nextEntry ?: break
                    val out = File(dataDir, e.name)
                    if (!out.canonicalPath.startsWith(rootPath)) throw IOException("잘못된 경로: ${e.name}")
                    if (e.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        out.outputStream().buffered(1 shl 16).use { zip.copyTo(it, 1 shl 16) }
                    }
                }
                // 다 풀린 뒤에 표시를 남긴다. 도중에 죽으면 다음에 처음부터 다시 푼다.
                marker.writeBytes(manifest)
            }
        }
        return (System.nanoTime() - t0) / 1_000_000
    }

    /** 풀어 둔 데이터의 전체 크기(byte). */
    fun dataBytes(): Long = dataDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()

    /**
     * 서버 프로세스를 띄우고 ready 줄을 기다린다. 걸린 시간(ms)을 돌려준다.
     * @param irMode "sig" 는 컴파일된 코드만 쓴다. "all" 은 .ir 파일도 읽어 인터프리터로 대신 실행할 수 있다.
     */
    fun start(irMode: String = "sig", timeoutMs: Int = 3000): Long {
        close()
        val t0 = System.nanoTime()
        val p = ProcessBuilder(
            exe.absolutePath,
            "--root", dataDir.absolutePath,
            "--ir", irMode,
            "--timeout-ms", timeoutMs.toString(),
        ).directory(context.cacheDir).redirectErrorStream(false).start()
        proc = p
        // stderr 는 프로토콜이 아니므로 logcat 으로만 보낸다. 읽지 않으면 버퍼가 차서 서버가 멈춘다.
        Thread({
            try {
                p.errorStream.bufferedReader().forEachLine { Log.w(TAG, "stderr: $it") }
            } catch (_: IOException) {
            }
        }, "garden-stderr").apply { isDaemon = true }.start()
        reader = p.inputStream.bufferedReader(Charsets.UTF_8)
        writer = p.outputStream.bufferedWriter(Charsets.UTF_8)
        val line = reader!!.readLine() ?: throw IOException("서버가 ready 전에 끝남: ${exitInfo()}")
        val first = JSONObject(line)
        ready = first
        if (first.optString("event") != "ready") throw IOException("서버 시작 실패: $line")
        return (System.nanoTime() - t0) / 1_000_000
    }

    /** 요청 한 줄을 보내고 응답 한 줄을 받는다. id 는 여기서 붙인다. */
    @Synchronized
    fun request(req: JSONObject): JSONObject {
        val w = writer ?: throw IOException("서버가 떠 있지 않음")
        val r = reader ?: throw IOException("서버가 떠 있지 않음")
        req.put("id", nextId++)
        w.write(req.toString())
        w.write("\n")
        w.flush()
        val line = r.readLine() ?: throw IOException("서버가 응답 없이 끝남: ${exitInfo()}")
        return JSONObject(line)
    }

    val isAlive: Boolean
        get() = proc?.isAlive == true

    /** 자식 프로세스의 pid. 알 수 없으면 -1. */
    val pid: Int
        get() = Regex("pid=(\\d+)").find(proc?.toString() ?: "")?.groupValues?.get(1)?.toInt() ?: -1

    /** 서버 프로세스의 메모리 사용량(kB). /proc/<pid>/status 의 VmRSS, VmHWM. 읽지 못하면 -1. */
    fun memoryKb(): Pair<Long, Long> {
        return try {
            val lines = File("/proc/$pid/status").readLines()
            fun field(name: String): Long =
                lines.firstOrNull { it.startsWith("$name:") }
                    ?.substringAfter(":")?.trim()?.substringBefore(" ")?.toLong() ?: -1
            Pair(field("VmRSS"), field("VmHWM"))
        } catch (e: Exception) {
            Pair(-1L, -1L)
        }
    }

    private fun exitInfo(): String {
        val p = proc ?: return "프로세스 없음"
        return if (p.waitFor(2, TimeUnit.SECONDS)) "exit ${p.exitValue()}" else "아직 실행 중"
    }

    override fun close() {
        val p = proc ?: return
        try {
            if (p.isAlive) {
                writer?.write("{\"cmd\":\"shutdown\"}\n")
                writer?.flush()
                if (!p.waitFor(2, TimeUnit.SECONDS)) p.destroyForcibly()
            }
        } catch (_: IOException) {
            p.destroyForcibly()
        }
        proc = null
        reader = null
        writer = null
    }
}
