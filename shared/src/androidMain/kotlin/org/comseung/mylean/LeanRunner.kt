package org.comseung.mylean

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * 폰 안에서 Lean 4 (v4.33.0, 엘라보레이터 + 커널 전체)를 실행하는 실험용 래퍼.
 *
 * - 실행 파일: jniLibs/arm64-v8a/liblean.so (이름만 .so 이고 실제로는 Android용 `lean` 실행 파일)
 * - 데이터: assets/leandata.zip (Init 라이브러리의 .olean / .ir 파일과 setup.json 템플릿)
 *
 * Mathlib 없이 Lean 코어(Init)만 import 하므로, 검사할 파일은 `module` 헤더로 시작해야 한다
 * (module 시스템을 쓰면 .olean.private 파일 없이도 Init 을 불러올 수 있어 용량이 크게 줄어든다).
 */
class LeanRunner(private val context: Context) {

    data class Result(
        val exitCode: Int,
        val output: String,
        val elapsedMs: Long,
    ) {
        val ok: Boolean get() = exitCode == 0
    }

    private val dataVersion = "v4.33.0-init-1"
    private val root: File get() = File(context.filesDir, "lean")
    private val setupFile: File get() = File(root, "setup.json")

    val leanExe: File
        get() = File(context.applicationInfo.nativeLibraryDir, "liblean.so")

    /** 처음 한 번 assets 의 데이터를 내부 저장소에 푼다. 걸린 시간(ms)을 돌려준다. 이미 있으면 0. */
    fun prepare(): Long {
        val marker = File(root, ".version")
        if (marker.exists() && marker.readText() == dataVersion && setupFile.exists()) return 0
        val t0 = System.nanoTime()
        root.deleteRecursively()
        root.mkdirs()
        context.assets.open("leandata.zip").use { raw ->
            ZipInputStream(raw.buffered(1 shl 16)).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val out = File(root, e.name)
                    if (e.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        out.outputStream().buffered(1 shl 16).use { zip.copyTo(it, 1 shl 16) }
                    }
                }
            }
        }
        val template = File(root, "setup.json.in").readText()
        setupFile.writeText(template.replace("@ROOT@", root.absolutePath))
        marker.writeText(dataVersion)
        return (System.nanoTime() - t0) / 1_000_000
    }

    /** Lean 소스 한 파일을 검사한다. 오류가 없으면 exitCode 0. */
    fun check(source: String, timeoutSec: Long = 60): Result {
        prepare()
        val src = if (source.trimStart().startsWith("module")) source else "module\n\n$source"
        val work = File(context.cacheDir, "lean-work").apply { mkdirs() }
        val file = File(work, "Main.lean")
        file.writeText(src)

        val t0 = System.nanoTime()
        val pb = ProcessBuilder(leanExe.absolutePath, "--setup", setupFile.absolutePath, file.absolutePath)
            .directory(work)
            .redirectErrorStream(true)
        pb.environment()["LEAN_PATH"] = File(root, "lib").absolutePath
        val proc = pb.start()
        val output = proc.inputStream.bufferedReader().readText()
        val finished = proc.waitFor(timeoutSec, TimeUnit.SECONDS)
        if (!finished) proc.destroyForcibly()
        val ms = (System.nanoTime() - t0) / 1_000_000
        return Result(if (finished) proc.exitValue() else -1, output.trim(), ms)
    }

    fun version(): String {
        val p = ProcessBuilder(leanExe.absolutePath, "--version").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        return out.trim()
    }
}
