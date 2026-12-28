package org.comseung.mylean.engine.lean

import android.content.Context
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * 폰 안 Lean 서버가 쓰는 파일 둘.
 *
 * - 실행 파일: APK 의 `lib/arm64-v8a/libgarden.so`. 이름만 .so 이고 실제로는 Android 용 실행 파일(garden-server)이다.
 *   설치할 때 `nativeLibraryDir` 에 풀려야 실행할 수 있다(앱의 `useLegacyPackaging = true`).
 * - 데이터: 에셋 `gardendata.zip`. 게임에 필요한 `.olean` 과 IR, 그리고 콘텐츠 버전이 적힌 `MANIFEST.json`.
 *
 * 둘 다 `lean-exp2/garden/tools/build-android.sh` 가 만들어 `app/src/main` 아래에 복사한다.
 */
internal class LeanFiles(private val context: Context) {

    val exe: File get() = File(context.applicationInfo.nativeLibraryDir, EXE)

    /** 데이터를 풀어 두는 곳. 서버의 `--root` 로 넘긴다. */
    val dataDir: File get() = File(context.filesDir, "lean")

    /** 서버를 띄우는 명령. */
    fun command(tacticTimeoutMs: Long): List<String> = listOf(
        exe.absolutePath,
        "--root", dataDir.absolutePath,
        // 컴파일된 코드만 쓴다(.ir 본문을 읽지 않는다). 실험 2 에서 삼성 기기와 에뮬레이터 모두 이 모드로 통과했다.
        "--ir", "sig",
        "--timeout-ms", tacticTimeoutMs.toString(),
    )

    /**
     * 에셋의 데이터를 내부 저장소에 푼다. 걸린 시간(ms)을 돌려준다. 이미 같은 묶음이 풀려 있으면 0.
     * zip 의 첫 항목인 `MANIFEST.json` 이 묶음을 구별하는 표시다.
     */
    fun prepare(): Long {
        if (!exe.exists()) throw IOException("Lean 실행 파일이 설치되어 있지 않음: ${exe.name} (build-android.sh 로 만들어 넣는다)")
        val marker = File(dataDir, MANIFEST)
        val t0 = System.nanoTime()
        val raw = try {
            context.assets.open(DATA)
        } catch (e: FileNotFoundException) {
            throw IOException("Lean 데이터 묶음이 에셋에 없음: $DATA (build-android.sh 로 만들어 넣는다)")
        }
        raw.use {
            ZipInputStream(raw.buffered(1 shl 16)).use { zip ->
                val first = zip.nextEntry ?: throw IOException("$DATA 이 비어 있음")
                if (first.name != MANIFEST) throw IOException("$DATA 의 첫 항목이 $MANIFEST 이 아님")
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
        return ((System.nanoTime() - t0) / 1_000_000).coerceAtLeast(1)
    }

    /** 풀어 둔 데이터의 전체 크기(byte). */
    fun dataBytes(): Long = dataDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()

    companion object {
        const val EXE = "libgarden.so"
        const val DATA = "gardendata.zip"
        const val MANIFEST = "MANIFEST.json"
    }
}
