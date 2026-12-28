package org.comseung.mylean.ui.proof

import android.os.Build
import android.util.Log
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageStatus
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.lean.NativeLeanEngine
import org.comseung.mylean.ui.ContentStatus
import org.comseung.mylean.ui.EngineKind
import org.comseung.mylean.ui.loadContent
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * 7단계(첫 플레이어블)의 끝난 기준을 기기에서 확인한다. 진짜 Lean 이 `:lean` 프로세스에서 돈다.
 *
 * 새 게임에서 시작해 입문 → 씨앗 → 덧셈 스무 판을 차례로 연다. 손패는 앞 판까지의 클리어 기록에서 계산하고,
 * 판이 잠겨 있으면 실패한다. 한 번은 카드만 눌러서, 한 번은 입력줄에 쳐서 끝까지 푼다.
 * 수마다 "적용"을 누른 때부터 새 목표가 화면에 그려질 때까지를 재서, 0.5초를 넘는 수가 있으면 실패한다.
 *
 *     ./gradlew :app:connectedDebugAndroidTest \
 *       -Pandroid.testInstrumentationRunnerArguments.class=org.comseung.mylean.ui.proof.FirstPlayableDeviceTest
 *     adb logcat -d -s GardenStage7
 *
 * 테스트마다 `GARDEN_STAGE7 <이름> {…}` 한 줄을 logcat 에 남긴다.
 * APK 에 지금 콘텐츠와 짝인 Lean 실행 파일과 데이터 묶음이 들어 있어야 한다(lean-exp2/garden/tools/build-android.sh).
 */
class FirstPlayableDeviceTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val worlds: Worlds = loadTestWorlds()
    private lateinit var engine: ProofEngine

    private lateinit var state: StateFlow<ProofUiState>
    private val shown = mutableStateOf<ProofSession?>(null)
    private var contentSet = false

    /** 입문, 씨앗, 덧셈의 스테이지를 월드 순서대로. 도전(add.c1)도 들어 있다. */
    private val stages: List<Stage>
        get() = listOf("intro", "seed", "add").flatMap { id ->
            worlds.worlds.first { it.id == id }.stages.map { sid -> worlds.stages.first { it.id == sid } }
        }

    @Before
    fun setUp(): Unit = runBlocking {
        assertEquals(
            "app/src/main 의 libgarden.so 와 gardendata.zip 이 지금 worlds.json 과 짝이 아님. " +
                "APP=<저장소> 를 주고 lean-exp2/garden/tools/build-android.sh 를 다시 돌려 둘을 함께 바꾼다",
            worlds.contentVersion, bundledContentVersion(),
        )
        engine = NativeLeanEngine.create(context)
        engine.start(worlds.contentVersion)
    }

    @After
    fun tearDown() = runBlocking {
        shown.value?.close()
        engine.close()
    }

    /** 앱은 켜자마자 폰 안 Lean 으로 시작한다. 가짜 엔진으로 물러서지 않는다 */
    @Test
    fun appStartsOnTheLeanEngine() = runBlocking {
        val status = loadContent(context)
        assertTrue("콘텐츠를 읽지 못함: $status", status is ContentStatus.Loaded)
        val container = (status as ContentStatus.Loaded).container
        val started = System.nanoTime()
        while (container.nativeProblem == "띄우는 중입니다" && System.nanoTime() - started < 60_000_000_000L) {
            Thread.sleep(50)
        }
        val result = JSONObject()
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("api", Build.VERSION.SDK_INT)
            .put("engine", container.engineKind.name)
            .put("readyMs", round((System.nanoTime() - started) / 1e6))
            .put("nativeProblem", container.nativeProblem ?: JSONObject.NULL)
            .put("problems", JSONArray(listOfNotNull(
                container.nativeProblem?.let { "폰 안 Lean 을 띄우지 못함: $it" },
                if (container.engineKind != EngineKind.NATIVE) "기본 엔진이 ${container.engineKind}" else null,
            )))
        report("startup", result)
    }

    /** 끝난 기준: 새 게임에서 스무 판을 카드만 눌러서 끝낸다 */
    @Test
    fun finishesTheFirstThreeWorldsByTappingCards() = play("cards") { line -> assembleWithCards(line) }

    /** 끝난 기준: 새 게임에서 스무 판을 입력줄에 쳐서 끝낸다 */
    @Test
    fun finishesTheFirstThreeWorldsByTyping() = play("typing") { line ->
        rule.openInput()
        rule.onNodeWithTag(ProofTags.INPUT).performTextInput(line)
        rule.waitForIdle()
        // 사람은 키보드가 다 올라온 뒤에 ⏎ 를 누른다. 올라오는 도중이나 올라오기 전에 누르면 키보드가 올라왔다가
        // 다시 내려가는 시간이 한 수의 시간에 겹쳐 잡힌다(FEEDBACK1 9절).
        awaitKeyboardSettled()
        rule.waitForIdle()
        ProofTags.RUN
    }

    /** 화면을 그리는 뷰. 키보드 높이를 읽는 데 쓴다. */
    private var hostView: View? = null

    /** 키보드가 지금 차지한 높이(px). 뷰가 아직 없거나 창에 붙지 않았으면 -1. */
    private fun imeBottom(): Int = rule.runOnUiThread {
        hostView?.let { ViewCompat.getRootWindowInsets(it) }?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: -1
    }

    /**
     * 키보드가 다 올라와 멈출 때까지 기다린다(높이가 0보다 크고 두 번 이어서 같을 때).
     * 화면 키보드가 뜨지 않는 기기(하드웨어 키보드를 쓰는 에뮬레이터)에서도 멈추지 않도록 1초가 지나면 그냥 넘어간다.
     */
    private fun awaitKeyboardSettled() {
        val deadline = System.nanoTime() + 1_000_000_000L
        var last = -1
        while (System.nanoTime() < deadline) {
            val now = imeBottom()
            if (now > 0 && now == last) return
            last = now
            Thread.sleep(32)
        }
    }

    /**
     * 새 게임의 저장소로 [stages] 를 차례로 푼다. [assemble] 은 한 줄을 화면에 준비하고 누를 단추의 태그를 돌려준다.
     * 수마다 단추를 누른 때부터 그 수가 기록되고 화면이 가라앉을 때까지를 잰다.
     * 그 가운데 수가 기록될 때까지(Lean 의 답이 상태에 들어온 때)를 따로 남긴다. 기준(0.5초)은 그대로 전체 시간에 건다.
     * 입력 경로는 ⏎ 를 누르면 키보드가 내려가므로 나머지 시간에 키보드가 내려가는 움직임이 들어 있다.
     */
    private fun play(mode: String, assemble: (String) -> String) = runBlocking {
        val store = InMemoryProgressStore()
        val problems = ArrayList<String>()
        val moveMs = ArrayList<Double>()
        val answerMs = ArrayList<Double>()
        var imeMax = 0
        var slowest = JSONObject()
        val perStage = JSONObject()
        val total = System.nanoTime()
        for (stage in stages) {
            val progress = Progress.compute(worlds, store.records(), store.customTheorems())
            if (progress.statusOf(stage.id) == StageStatus.LOCKED) {
                problems.add("${stage.id}: 앞 판을 깼는데도 잠겨 있음")
                break
            }
            show(ProofSession(engine, worlds, stage, Hand.cardsFor(stage, progress), store))
            if (state.value.goals.firstOrNull()?.target != stage.goal.target) {
                problems.add("${stage.id}: 열린 목표가 ${state.value.goals.firstOrNull()?.target} (${state.value.message?.detail})")
                break
            }
            val stageStart = System.nanoTime()
            var failed = false
            for (line in stage.solution) {
                val before = state.value.log.size
                val tag = try {
                    assemble(line)
                } catch (e: AssertionError) {
                    problems.add("${stage.id} $line: 조립하지 못함: ${e.message}")
                    failed = true
                    break
                }
                if (state.value.input != line) {
                    problems.add("${stage.id}: 입력창이 \"${state.value.input}\", 기대 \"$line\"")
                    failed = true
                    break
                }
                val imeAtClick = imeBottom()
                if (imeAtClick > imeMax) imeMax = imeAtClick
                val started = System.nanoTime()
                rule.onNodeWithTag(tag).performClick()
                rule.waitUntil(LEAN_WAIT_MS) {
                    state.value.log.size > before || (!state.value.busy && state.value.message?.bad == true)
                }
                val answered = (System.nanoTime() - started) / 1e6
                rule.waitForIdle()
                val ms = (System.nanoTime() - started) / 1e6
                if (state.value.log.size <= before) {
                    problems.add("${stage.id} $line: Lean 이 받지 않음: ${state.value.message?.text} / ${state.value.message?.detail}")
                    failed = true
                    break
                }
                moveMs.add(ms)
                answerMs.add(answered)
                if (ms > (slowest.optDouble("ms", -1.0))) {
                    slowest = JSONObject().put("stage", stage.id).put("line", line).put("ms", round(ms))
                        .put("answerMs", round(answered)).put("imeAtClickPx", imeAtClick)
                }
                if (ms > LIMIT_MS) {
                    problems.add(
                        "${stage.id} $line: 화면 갱신까지 ${round(ms)}ms (기준 ${LIMIT_MS}ms). " +
                            "수가 기록될 때까지 ${round(answered)}ms, 그 뒤 가라앉을 때까지 ${round(ms - answered)}ms, " +
                            "누를 때 키보드 높이 ${imeAtClick}px (이번 실행에서 가장 컸을 때 ${imeMax}px)",
                    )
                }
            }
            if (failed) break
            val clear = state.value.clear
            if (clear == null || clear.stars != 1) {
                problems.add("${stage.id}: 끝나지 않았거나 별이 ${clear?.stars}개")
                break
            }
            rule.onNodeWithTag(ProofTags.CLEAR).assertExists()
            perStage.put(stage.id, round((System.nanoTime() - stageStart) / 1e6))
        }
        val cleared = store.records().map { it.stageId }.toSet()
        val missing = stages.map { it.id }.filter { it !in cleared }
        if (missing.isNotEmpty() && problems.isEmpty()) problems.add("깨지 못한 판: $missing")
        val sorted = moveMs.sorted()
        val answerSorted = answerMs.sorted()
        report(mode, JSONObject()
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("api", Build.VERSION.SDK_INT)
            .put("stages", cleared.size)
            .put("moves", moveMs.size)
            .put("moveMedianMs", round(percentile(sorted, 0.5)))
            .put("moveP90Ms", round(percentile(sorted, 0.9)))
            .put("moveMaxMs", round(sorted.lastOrNull() ?: 0.0))
            .put("answerMedianMs", round(percentile(answerSorted, 0.5)))
            .put("answerP90Ms", round(percentile(answerSorted, 0.9)))
            .put("answerMaxMs", round(answerSorted.lastOrNull() ?: 0.0))
            .put("imeMaxPx", imeMax)
            .put("slowest", slowest)
            .put("missedTaps", JSONArray(missedTaps))
            .put("totalMs", round((System.nanoTime() - total) / 1e6))
            .put("stageMs", perStage)
            .put("problems", JSONArray(problems)))
    }

    /** 카드로 한 줄을 조립한다: 택틱 카드, 손패 카드, 방향 토글, 변수 고르기, 목표의 자리. 누를 단추는 "적용". */
    private fun assembleWithCards(line: String): String {
        val hyps = state.value.goals.first().hyps.map { it.name }.toSet()
        when (val command = TacticParser.parse(line, hyps)) {
            TacticCommand.Rfl -> rule.onNodeWithTag(ProofTags.tactic("rfl")).performClick()
            is TacticCommand.Induction -> {
                rule.onNodeWithTag(ProofTags.tactic("induction")).performClick()
                rule.waitForIdle()
                rule.onNode(hasText(command.variable) and isToggle).performClick()
            }
            is TacticCommand.Rw -> {
                val rw = command.rules.single()
                rule.onNodeWithTag(ProofTags.tactic("rw")).performClick()
                tapCard(rw.term.name)
                if (rw.reverse) rule.onNode(hasText("←") and isToggle).performClick()
                rule.waitForIdle()
                if (state.value.input != line) {
                    // 인자가 붙은 줄(add_comm b c)과 nth_rw 는 목표의 자리를 눌러 만든다. 틀린 자리는 다시 눌러 푼다.
                    assertTrue("고를 자리가 없음 (${state.value.input})", state.value.placesPickable)
                    val found = state.value.places.indices.any { i ->
                        rule.onNodeWithTag(ProofTags.place(i)).performScrollTo().performClick()
                        rule.waitForIdle()
                        (state.value.input == line).also { ok ->
                            if (!ok) {
                                rule.onNodeWithTag(ProofTags.place(i)).performScrollTo().performClick()
                                rule.waitForIdle()
                            }
                        }
                    }
                    assertTrue("어느 자리를 골라도 $line 이 되지 않음", found)
                }
            }
            else -> throw AssertionError("카드로 조립할 수 없는 줄: $line")
        }
        rule.waitForIdle()
        return ProofTags.APPLY
    }

    /** 손패에서 [name] 카드를 누른다. 지금 탭에 없으면 전체 탭으로 간다(덧셈 월드의 규칙 카드는 씨앗 묶음에 있다). */
    private fun tapCard(name: String) {
        val card = state.value.tabs.first { it.id == Hand.ALL }.cards.firstOrNull { it.name == name }
            ?: throw AssertionError("손패에 $name 이 없음")
        if (state.value.currentTab?.cards?.none { it.key == card.key } != false) {
            rule.onNodeWithTag(ProofTags.tab(Hand.ALL)).performClick()
            rule.waitForIdle()
        }
        val node = rule.onNodeWithTag(ProofTags.card(card.key))
        node.performScrollTo()
        // 손패가 미끄러지는 동안의 탭은 Compose 가 "미끄럼 멈추기"로 먹는다(삼성 입문 5 에서 슬롯이 비던 까닭으로 본다).
        // 미끄럼이 끝난 뒤에 누른다.
        rule.waitForIdle()
        node.performClick()
        rule.waitForIdle()
        if (state.value.draft.rules.none { it.term.name == name }) {
            // 한 번 더 눌러 본다. 두 번째에 들어가면 횟수만 남기고, 그래도 안 들어가면 화면 배치를 적어 실패한다.
            val bounds = "카드 ${node.fetchSemanticsNode().boundsInRoot}, 화면 ${rule.onRoot().fetchSemanticsNode().boundsInRoot}"
            node.performClick()
            rule.waitForIdle()
            if (state.value.draft.rules.none { it.term.name == name }) {
                throw AssertionError("$name 카드를 두 번 눌러도 슬롯에 들어가지 않음 (${state.value.input}; $bounds)")
            }
            missedTaps.add("${state.value.stage.id} $name: $bounds")
        }
    }

    /** 첫 탭이 카드에 닿지 않아 다시 누른 곳. 문제로 치지 않고 결과 줄에 남긴다. */
    private val missedTaps = ArrayList<String>()

    private fun show(session: ProofSession) {
        val previous = shown.value
        state = session.state
        if (!contentSet) {
            // Android 에서는 한 Activity 에 setContent 를 한 번만 부를 수 있다.
            contentSet = true
            shown.value = session
            rule.setContent { shown.value?.let { current -> key(current) { Harness(current) } } }
        } else {
            rule.runOnIdle { shown.value = session }
        }
        previous?.let { runBlocking { it.close() } }
        rule.waitUntil(LEAN_WAIT_MS) { !state.value.loading }
        if (state.value.intro.isNotEmpty()) {
            // 설명창 바깥 막(누름을 막는 clickable)이 안쪽을 한 노드로 합치므로 합치기 전 트리에서 찾는다.
            rule.onNodeWithTag(ProofTags.INTRO_OK, useUnmergedTree = true).performClick()
            rule.waitUntil(5_000) { state.value.intro.isEmpty() }
        }
        rule.waitForIdle()
    }

    @Composable
    private fun Harness(session: ProofSession) {
        val scope = rememberCoroutineScope()
        val actions = remember(session) { SessionActions(session, scope).also { it.restart() } }
        val ui by session.state.collectAsState()
        val view = LocalView.current
        SideEffect { hostView = view }
        GardenTheme { ProofScreen(ui, actions, onBack = {}, onNext = {}, worlds = worlds) }
    }

    private fun report(name: String, result: JSONObject) {
        Log.i(TAG, "GARDEN_STAGE7 $name $result")
        val problems = result.getJSONArray("problems")
        assertTrue((0 until problems.length()).joinToString("\n") { problems.getString(it) }, problems.length() == 0)
    }

    /** 에셋 `gardendata.zip` 의 `MANIFEST.json` 에 적힌 contentVersion. 없으면 그 까닭. */
    private fun bundledContentVersion(): String = try {
        ZipInputStream(context.assets.open("gardendata.zip")).use { zip ->
            val first = zip.nextEntry
            if (first?.name != "MANIFEST.json") "(MANIFEST.json 없음)"
            else JSONObject(zip.readBytes().toString(Charsets.UTF_8)).optString("contentVersion", "(contentVersion 없음)")
        }
    } catch (e: IOException) {
        "(gardendata.zip 없음)"
    }

    private fun percentile(sorted: List<Double>, p: Double): Double =
        if (sorted.isEmpty()) 0.0 else sorted[((sorted.size - 1) * p).toInt()]

    private fun round(v: Double): Double = Math.round(v * 10.0) / 10.0

    /** 방향 토글과 변수 고르기는 라디오 단추다. 같은 글자의 기호 키·가정 칩과 가린다. */
    private val isToggle = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private companion object {
        const val TAG = "GardenStage7"

        /** 로드맵의 기준: 입력에서 화면 갱신까지 0.5초. */
        const val LIMIT_MS = 500.0

        /** 한 수를 기다리는 한도. 넘으면 Lean 이 멈춘 것으로 본다(서비스 쪽 제한 5초 + 여유). */
        const val LEAN_WAIT_MS = 15_000L
    }
}
