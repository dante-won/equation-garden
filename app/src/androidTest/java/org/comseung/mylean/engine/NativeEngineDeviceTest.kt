package org.comseung.mylean.engine

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.data.WorldsRepository
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * 6단계의 끝난 기준을 기기에서 확인한다. 진짜 Lean 이 `:lean` 프로세스에서 돈다.
 *
 *     ./gradlew :app:connectedDebugAndroidTest \
 *       -Pandroid.testInstrumentationRunnerArguments.class=org.comseung.mylean.engine.NativeEngineDeviceTest
 *     adb logcat -d -s GardenStage6
 *
 * 테스트마다 `GARDEN_STAGE6 <이름> {…}` 한 줄을 logcat 에 남긴다. 기록할 숫자는 그 줄에 있다.
 * APK 에 Lean 실행 파일과 데이터 묶음이 들어 있어야 한다(lean-exp2/garden/tools/build-android.sh).
 */
@RunWith(AndroidJUnit4::class)
class NativeEngineDeviceTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var check: NativeEngineCheck
    private lateinit var stageIds: List<String>

    @Before
    fun setUp() = runBlocking {
        val worlds = WorldsRepository(instrumentation.targetContext).load() ?: error("worlds.json 이 에셋에 없음")
        // APK 에 든 Lean 이 지금 콘텐츠와 짝인지 먼저 본다. 실험 2 때의 실행 파일과 데이터가 남아 있으면
        // 서버가 start 를 모르고(unknown cmd) 묶음에 contentVersion 이 없어서, 아래 테스트가 알아보기 힘들게 실패한다.
        val bundled = bundledContentVersion()
        assertEquals(
            "app/src/main 의 libgarden.so 와 gardendata.zip 이 지금 worlds.json 과 짝이 아님. " +
                "APP=<저장소> 를 주고 lean-exp2/garden/tools/build-android.sh 를 다시 돌려 둘을 함께 바꾼다",
            worlds.contentVersion, bundled,
        )
        check = NativeEngineCheck(instrumentation.targetContext, worlds)
        stageIds = worlds.stages.map { it.id }
    }

    /** 폰 안 서버가 PC 에서 녹화한 golden 과 모든 스테이지의 녹화를 글자 그대로 다시 낸다 */
    @Test
    fun phoneReproducesTheGoldensRecordedOnThePc() = runBlocking {
        // 테스트 APK 의 에셋: protocol/golden/recorded 와 protocol/recordings/stages
        val assets = instrumentation.context.assets
        val sessions = listOf("recorded", "stages").flatMap { folder ->
            assets.list(folder).orEmpty().filter { it.endsWith(".jsonl") }.sorted().map { file ->
                "$folder/${file.removeSuffix(".jsonl")}" to
                    assets.open("$folder/$file").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }
        // 판 수는 적어 두지 않는다. 판마다 녹화가 하나씩 있고 남는 것이 없는지를 worlds.json 과 견준다.
        assertEquals("스테이지 녹화", stageIds.sorted(), sessions.map { it.first }.filter { it.startsWith("stages/") }.map { it.removePrefix("stages/") }.sorted())
        assertTrue("golden 녹화가 없음", sessions.any { it.first.startsWith("recorded/") })
        report("golden", check.goldens(sessions))
    }

    /** 택틱 응답 시간, 콜드 스타트, 메모리를 재서 남긴다 */
    @Test
    fun measuresTacticTimeColdStartAndMemory() = runBlocking {
        report("measure", check.measure())
    }

    /** 엔진 프로세스를 죽이거나 얼려도 같은 증명 상태로 돌아온다 */
    @Test
    fun killedEngineReturnsToTheSameProofState() = runBlocking {
        report("recovery", check.killRecovery())
    }

    /** 에셋 `gardendata.zip` 의 `MANIFEST.json` 에 적힌 contentVersion. 묶음이 없거나 적혀 있지 않으면 그 까닭을 돌려준다. */
    private fun bundledContentVersion(): String = try {
        ZipInputStream(instrumentation.targetContext.assets.open("gardendata.zip")).use { zip ->
            val first = zip.nextEntry
            if (first?.name != "MANIFEST.json") {
                "(MANIFEST.json 없음)"
            } else {
                JSONObject(zip.readBytes().toString(Charsets.UTF_8)).optString("contentVersion", "(contentVersion 없음: 4단계 이전 묶음)")
            }
        }
    } catch (e: IOException) {
        "(gardendata.zip 없음)"
    }

    private fun report(name: String, result: JSONObject) {
        Log.i(TAG, "GARDEN_STAGE6 $name $result")
        val problems = result.getJSONArray("problems")
        assertTrue((0 until problems.length()).joinToString("\n") { problems.getString(it) }, problems.length() == 0)
    }

    private companion object {
        const val TAG = "GardenStage6"
    }
}
