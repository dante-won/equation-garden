package org.comseung.mylean.ui.proof

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.model.isDeclaredType
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.World
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.progress.StageStatus
import org.comseung.mylean.core.model.stageVersion
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.lean.NativeLeanEngine
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * 새로 더한 판을 손으로 풀어 보는 대신 기기에서 코드로 풀어 본다. 진짜 Lean 이 `:lean` 프로세스에서 돈다.
 *
 * 어느 판을 볼지는 계측 인자로 준다. 둘 다 없으면 건너뛴다(전체 실행에 끼어도 시간이 들지 않는다).
 *
 *     adb shell am instrument -w -e class org.comseung.mylean.ui.proof.StagePlayDeviceTest \
 *       -e stages pow.c2,pow.c5 org.comseung.mylean.test/org.comseung.mylean.KoreanTestRunner
 *     adb shell am instrument -w -e class org.comseung.mylean.ui.proof.StagePlayDeviceTest \
 *       -e worlds cancel,inequality org.comseung.mylean.test/org.comseung.mylean.KoreanTestRunner
 *     adb logcat -d -s GardenStagePlay
 *
 * `-e pretty true` 를 더하면 칠판을 예쁜 표기(지수는 올리고 곱은 붙여 적기)로 켠 채 푼다. 캡처는 `stage-play-pretty` 에 남는다.
 * 표기는 보이는 것만 바꾸므로 조립되는 줄과 결과가 같아야 한다.
 *     adb pull /sdcard/Android/data/org.comseung.mylean/files/stage-play     # 판마다 첫 화면과 클리어 화면
 *
 * 판마다 보는 것:
 *  1. 그 판에 닿으려면 깨야 하는 판만 깬 진행에서 판이 열려 있다. 손패는 그 진행에서 계산한다(앱과 같다).
 *  2. 모범 풀이의 모든 수를 화면의 카드와 단추만 눌러 조립할 수 있다. 손패에 카드가 없거나 단추가 없으면 여기서 걸린다.
 *  3. Lean 이 모든 수를 받고, 판이 끝나며, 힌트 없이 풀었으니 별이 하나다.
 *  4. 판마다 첫 화면과 클리어 화면을 한 장씩 남긴다. 글이 잘리는지는 그 캡처로 본다(결과 줄의 `title` 은 참고용).
 *  5. 도전 판이 아니면 힌트 단추를 단계 수만큼 눌러 단계마다 글이 나온다.
 *
 * 결과는 `GARDEN_STAGE_PLAY <판> {…}` 한 줄씩 logcat 에 남는다. 문제가 있는 판이 하나라도 있으면 끝에서 한꺼번에 실패한다.
 */
class StagePlayDeviceTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val worlds: Worlds = loadTestWorlds()
    private val byId = worlds.stages.associateBy { it.id }
    private var engine: ProofEngine? = null

    private lateinit var state: StateFlow<ProofUiState>
    private val shown = mutableStateOf<ProofSession?>(null)
    private var contentSet = false

    /** `-e pretty true`: 칠판을 예쁜 표기로 켠 채 푼다. */
    private var pretty = false

    @After
    fun tearDown() {
        // JUnit 은 @After 가 값을 돌려주면 클래스를 받지 않는다(`engine?.close()` 는 Unit? 이다).
        runBlocking {
            shown.value?.close()
            engine?.close()
        }
    }

    @Test
    fun playsTheGivenStagesWithCards() {
        val args = InstrumentationRegistry.getArguments()
        val targets = targetsOf(args.getString("stages"), args.getString("worlds"))
        assumeTrue("-e stages 나 -e worlds 를 주지 않아 건너뜀", targets.isNotEmpty())
        pretty = args.getString("pretty") == "true"
        assertEquals(
            "app/src/main 의 libgarden.so 와 gardendata.zip 이 지금 worlds.json 과 짝이 아님",
            worlds.contentVersion, bundledContentVersion(),
        )
        val lean = runBlocking { NativeLeanEngine.create(context).also { it.start(worlds.contentVersion) } }
        engine = lean
        val shots = File(context.getExternalFilesDir(null) ?: context.filesDir, if (pretty) "stage-play-pretty" else "stage-play").apply {
            deleteRecursively()
            mkdirs()
        }
        Log.i(TAG, "GARDEN_STAGE_PLAY shots ${shots.absolutePath}")

        val failed = ArrayList<String>()
        for (stage in targets) {
            val problems = ArrayList<String>()
            val result = JSONObject()
            val started = System.nanoTime()
            try {
                play(lean, stage, shots, problems, result)
            } catch (e: Throwable) {
                // 한 판에서 화면을 찾지 못해도 나머지 판은 본다.
                problems.add("${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()}")
            }
            result.put("ms", Math.round((System.nanoTime() - started) / 1e6)).put("problems", JSONArray(problems))
            Log.i(TAG, "GARDEN_STAGE_PLAY ${stage.id} $result")
            problems.mapTo(failed) { "${stage.id}: $it" }
        }
        assertTrue("${targets.size}판 가운데 문제:\n" + failed.joinToString("\n"), failed.isEmpty())
    }

    /** `-e stages a,b` 는 적은 순서대로, `-e worlds x,y` 는 그 월드의 판을 지도 순서대로. 모르는 이름은 바로 실패한다. */
    private fun targetsOf(stages: String?, worldIds: String?): List<Stage> {
        fun names(text: String?) = text.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val picked = names(stages).map { id -> byId[id] ?: throw AssertionError("그런 판이 없음: $id") }
        val fromWorlds = names(worldIds).flatMap { id ->
            val world = worlds.worlds.firstOrNull { it.id == id } ?: throw AssertionError("그런 월드가 없음: $id")
            world.stages.map(byId::getValue)
        }
        return (picked + fromWorlds).distinctBy { it.id }
    }

    private fun play(lean: ProofEngine, stage: Stage, shots: File, problems: MutableList<String>, result: JSONObject) {
        val store = InMemoryProgressStore()
        val progress = runBlocking {
            for (record in recordsBefore(stage)) store.recordClear(record)
            Progress.compute(worlds, store.records(), store.customTheorems())
        }
        if (progress.statusOf(stage.id) == StageStatus.LOCKED) {
            problems.add("앞 판을 모두 깬 진행에서도 잠겨 있음")
            return
        }
        val hand = Hand.cardsFor(stage, progress)
        result.put("hand", hand.size)

        show(ProofSession(lean, worlds, stage, hand, store))
        if (state.value.goals.firstOrNull()?.target != stage.goal.target) {
            problems.add("열린 목표가 ${state.value.goals.firstOrNull()?.target} (${state.value.message?.detail})")
            return
        }
        capture(shots, "${stage.id}-1-open")
        val title = titleLayout(stage.name)
        result.put("title", title)
        if ((0 until title.length()).any { title.getJSONObject(it).getBoolean("ellipsized") }) {
            problems.add("판 이름이 말줄임(…)으로 잘림: ${stage.name}")
        }

        val typed = JSONArray()
        for (line in stage.solution) {
            val before = state.value.log.size
            val tag = try {
                assembleWithCards(line)
                if (state.value.input != line) throw AssertionError("조립대가 \"${state.value.input}\"")
                ProofTags.APPLY
            } catch (e: AssertionError) {
                // 카드로 못 만든 수는 문제로 적고, 나머지 수를 마저 보려고 입력줄에 쳐서 넘어간다.
                problems.add("$line: 카드로 조립하지 못함: ${e.message?.lineSequence()?.firstOrNull()}")
                typed.put(line)
                type(line)
            }
            rule.onNodeWithTag(tag).performClick()
            rule.waitUntil(LEAN_WAIT_MS) {
                state.value.log.size > before || (!state.value.busy && state.value.message?.bad == true)
            }
            rule.waitForIdle()
            if (state.value.log.size <= before) {
                problems.add("$line: Lean 이 받지 않음: ${state.value.message?.text} / ${state.value.message?.detail}")
                return
            }
        }
        result.put("moves", state.value.log.size).put("typed", typed)

        val clear = state.value.clear
        if (clear == null) {
            problems.add("모범 풀이를 다 두었는데 끝나지 않음")
            return
        }
        if (clear.stars != 1) problems.add("힌트 없이 풀었는데 별이 ${clear.stars}개")
        if (rule.onAllNodesWithTag(ProofTags.CLEAR).fetchSemanticsNodes().isEmpty()) problems.add("클리어 화면이 뜨지 않음")
        capture(shots, "${stage.id}-2-clear")

        if (stage.kind != StageKind.CHALLENGE) result.put("hints", hints(lean, stage, hand, problems))
    }

    /**
     * 힌트를 단계 수만큼 눌러 본다. 단계마다 판에 적은 힌트 글이 나온다.
     * 별은 위에서 이미 확인했으니 저장소 없이 새로 연다.
     */
    private fun hints(lean: ProofEngine, stage: Stage, hand: List<org.comseung.mylean.core.game.HandCard>, problems: MutableList<String>): Int {
        show(ProofSession(lean, worlds, stage, hand))
        val levels = stage.hints.size
        for (level in 1..levels) {
            rule.onNodeWithTag(ProofTags.HINT).performClick()
            rule.waitUntil(LEAN_WAIT_MS) { state.value.hintLevel == level && !state.value.busy }
            rule.waitForIdle()
            val text = state.value.hintText
            if (text.isNullOrBlank()) {
                problems.add("힌트 $level/$levels 에 글이 없음")
            } else if (rule.onAllNodesWithTag(ProofTags.HINT_STRIP).fetchSemanticsNodes().isEmpty()) {
                problems.add("힌트 $level/$levels 의 띠가 보이지 않음")
            } else if (stage.hints[level - 1] !in text) {
                problems.add("힌트 $level/$levels 이 판에 적은 글과 다름: $text")
            }
        }
        return levels
    }

    /**
     * [stage] 에 닿으려면 깨야 하는 판들의 기록: 이 월드를 여는 월드들의 본줄기(거슬러 올라가며 모두)와
     * 이 월드에서 [stage] 앞의 본줄기. 도전 판이면 이 월드의 본줄기 전부다. 입문 월드는 늘 깬 것으로 둔다.
     */
    private fun recordsBefore(stage: Stage): List<StageRecord> {
        val worldOf = worlds.worlds.associateBy { it.id }
        fun main(world: World) = world.stages.map(byId::getValue).filter { it.kind != StageKind.CHALLENGE }
        val needed = LinkedHashSet<String>()
        fun need(world: World) {
            for (required in world.requires) {
                val before = worldOf.getValue(byId.getValue(required).world)
                if (needed.add(before.id)) need(before)
            }
        }
        val own = worldOf.getValue(stage.world)
        need(own)
        worldOf["intro"]?.let { needed.add(it.id) }
        needed.remove(own.id)
        val cleared = worlds.worlds.filter { it.id in needed }.flatMap(::main) +
            if (stage.kind == StageKind.CHALLENGE) main(own) else main(own).takeWhile { it.id != stage.id }
        return cleared.mapIndexed { i, s ->
            StageRecord(s.id, s.solution.size, hintUsed = false, script = s.solution, contentVersion = worlds.stageVersion(s), clearedAt = 1_700_000_000_000L + i * 1000L)
        }
    }

    // ───────────── 조립 ─────────────

    /**
     * 카드로 한 줄을 조립한다. `core/game` 의 `RecordedStagesTest.assembleWithCards` 가 `ProofSession` 을 불러 하는 일을
     * 화면의 탭으로 한다: 택틱 단추, 손패의 카드와 가정, 방향 토글, 대상 토글, 변수 고르기, 자리 단추, `use` 의 칩.
     */
    private fun assembleWithCards(line: String) {
        val hyps = state.value.goals.first().hyps.map { it.name }.toSet()
        when (val command = TacticParser.parse(line, hyps)) {
            TacticCommand.Rfl -> tactic("rfl")
            TacticCommand.Contradiction -> tactic("contradiction")
            TacticCommand.Left -> tactic("left")
            TacticCommand.Constructor -> tactic("constructor")
            TacticCommand.Right -> tactic("right")
            is TacticCommand.Intro -> tactic("intro")
            is TacticCommand.Induction -> {
                tactic("induction")
                toggle(command.variable)
            }
            is TacticCommand.Cases -> {
                tactic("cases")
                toggle(command.variable)
            }
            is TacticCommand.Exact -> {
                tactic("exact")
                tapCard(command.term.name)
            }
            is TacticCommand.Apply -> {
                tactic("apply")
                tapCard(command.term.name)
                (command.at as? Location.Hyp)?.let { toggle(it.name) }
            }
            is TacticCommand.Rw -> {
                val rw = command.rules.single()
                tactic("rw")
                tapCard(rw.term.name)
                if (rw.reverse) toggle("←")
                (command.at as? Location.Hyp)?.let { toggle(it.name) }
                if (state.value.input != line) pickPlace(line)
            }
            is TacticCommand.Obtain -> {
                tactic("obtain")
                // 가정이 하나뿐이면 슬롯에 미리 들어가 있다.
                if (state.value.input != line) tapCard(command.from)
            }
            is TacticCommand.Use -> {
                tactic("use")
                rule.waitUntil(LEAN_WAIT_MS) { state.value.using && state.value.witness != null }
                useValue(command.expr, line)
            }
            is TacticCommand.Have -> {
                // 카드를 올리면 칸이 생긴다. 가정은 손패에서 눌러 넣고, 수는 칩으로 넣는다. 새 가정의 이름은 조립대가 붙인다.
                tactic("have")
                tapCard(command.head)
                val letters = state.value.goals.first().hyps.map { it.name }
                val premises = state.value.goals.first().hyps.filter { !isDeclaredType(it.type, letters) }.map { it.name }.toSet()
                var num = 0
                for (arg in command.args) {
                    // 변수(`a : MyNat`, `a : G`)도 가정 목록에 있다. 그것은 수라서 칩으로 넣는다.
                    if (arg in premises) {
                        tapCard(arg)
                    } else {
                        // `(succ n)`, `(a - k)` 처럼 만든 수는 use 와 같이 칩을 차례로 누른다: succ, n 그리고 a, -, k.
                        // 부호도 되는 `-` 칩이 있는 판에서는 `-a` 를 -, a 로 누른다.
                        val signed = rule.onAllNodesWithTag(ProofTags.useChip("-")).fetchSemanticsNodes().isNotEmpty()
                        val tokens = chipTokens(if (signed) arg.replace("-", " - ") else arg)
                        // 둘째 칸부터 앞에 붙는 칩(`f`)으로 시작하면 그 칸을 먼저 누른다. 누르지 않으면 앞 칸의 값을 감싼다(`f (f x)`).
                        if (num > 0 && state.value.chips?.ops?.any { it.text == tokens.first() } == true) {
                            rule.onNodeWithTag(ProofTags.haveNum(num)).reach().performClick()
                            rule.waitForIdle()
                        }
                        num++
                        for (token in tokens) {
                            if (rule.onAllNodesWithTag(ProofTags.useChip(token)).fetchSemanticsNodes().isEmpty()) throw AssertionError("have 의 칩에 $token 이 없음")
                            rule.onNodeWithTag(ProofTags.useChip(token)).reach().performClick()
                            rule.waitForIdle()
                        }
                    }
                }
                // 칸이 다 차면 생길 가정이 조립대에 미리 보인다.
                rule.waitUntil(LEAN_WAIT_MS) { state.value.havePreview != null }
                state.value.havePreview?.problem?.let { throw AssertionError("have 미리보기가 막힘: ${it.text}") }
                if (rule.onAllNodesWithTag(ProofTags.HAVE_PREVIEW).fetchSemanticsNodes().isEmpty()) throw AssertionError("have 미리보기 줄이 보이지 않음")
            }
            is TacticCommand.Set -> {
                // 치환: 단추를 누르면 칠판 위에 버블이 뜬다. 먼저 뜨지 않는 식은 "더 보기" 뒤에 있다.
                tactic("set")
                if (state.value.input != line) {
                    val index = state.value.setAll.indexOfFirst { it.str == command.expr }
                    if (index < 0) throw AssertionError("${command.expr} 버블이 없음")
                    if (state.value.setChoices.none { it.str == command.expr }) {
                        rule.onNodeWithTag(ProofTags.SET_MORE).reach().performClick()
                        rule.waitForIdle()
                    }
                    rule.onNodeWithTag(ProofTags.setChoice(index)).reach().performClick()
                    rule.waitForIdle()
                }
            }
            else -> throw AssertionError("카드로 조립할 수 없는 줄")
        }
        rule.waitForIdle()
    }

    /** 택틱 단추를 누른다. 이미 그 택틱이 조립대에 있으면(가정 하나가 미리 들어간 `obtain` 등) 그대로 둔다. */
    private fun tactic(name: String) {
        if (rule.onAllNodesWithTag(ProofTags.tactic(name)).fetchSemanticsNodes().isEmpty()) {
            throw AssertionError("택틱 단추 $name 이 화면에 없음")
        }
        rule.onNodeWithTag(ProofTags.tactic(name)).performScrollTo().performClick()
        rule.waitForIdle()
    }

    /** 방향(←), 대상(가정 이름), 변수 고르기는 모두 라디오 단추다. */
    private fun toggle(text: String) {
        val nodes = rule.onAllNodes(hasText(text) and isToggle)
        if (nodes.fetchSemanticsNodes().isEmpty()) throw AssertionError("고를 수 있는 $text 가 없음 (${state.value.input})")
        nodes[0].reach().performClick()
        rule.waitForIdle()
    }

    /** 인자가 붙은 줄(`add_comm b c`)과 `nth_rw` 는 자리 단추로 만든다. 틀린 자리는 다시 눌러 푼다. */
    private fun pickPlace(line: String) {
        if (!state.value.placesPickable) throw AssertionError("고를 자리가 없음 (${state.value.input})")
        val found = state.value.places.indices.any { i ->
            rule.onNodeWithTag(ProofTags.place(i)).reach().performClick()
            rule.waitForIdle()
            (state.value.input == line).also { ok ->
                if (!ok) {
                    rule.onNodeWithTag(ProofTags.place(i)).reach().performClick()
                    rule.waitForIdle()
                }
            }
        }
        if (!found) throw AssertionError("어느 자리를 골라도 되지 않음 (${state.value.input})")
    }

    /**
     * `use` 의 값을 칩으로 만든다. 괄호를 떼고 토큰으로 나눠 적힌 순서대로 눌러 보고,
     * 그래서 줄이 맞지 않으면 지우고 맨 앞의 연산 칩(`succ`)을 인자 뒤에 누른다.
     */
    private fun useValue(expr: String, line: String) {
        val witness = state.value.witness ?: throw AssertionError("목표가 수를 묻지 않음")
        val tokens = chipTokens(expr)
        val prefix = witness.ops.filter { it.isPrefix }.map { it.text }.toSet()
        val known = (witness.vars + witness.nums + witness.ops.map { it.text }).toSet()
        tokens.firstOrNull { it !in known }?.let { throw AssertionError("값 칩에 $it 이 없음 (칩: $known)") }
        // 앞에 붙는 연산 칩은 값이 완성돼 있으면 지금까지의 값 전체를 감싼다. 그래서 `succ (a + b)` 는 a, +, b, succ 다.
        var inner = expr.trim()
        val wraps = ArrayList<String>()
        while (true) {
            val head = inner.substringBefore(' ')
            val rest = inner.substringAfter(' ', "").trim()
            val whole = rest.isNotEmpty() && (' ' !in rest || (rest.startsWith("(") && closes(rest) == rest.length - 1))
            if (head !in prefix || !whole) break
            wraps.add(0, head)
            inner = if (rest.startsWith("(")) rest.substring(1, rest.length - 1).trim() else rest
        }
        val wrapLast = chipTokens(inner) + wraps
        for (order in listOf(tokens, wrapLast).distinct()) {
            for (token in order) {
                rule.onNodeWithTag(ProofTags.useChip(token)).reach().performClick()
                rule.waitForIdle()
            }
            if (state.value.input == line) {
                rule.waitUntil(LEAN_WAIT_MS) { state.value.usePreview != null || state.value.message != null }
                return
            }
            // 처음으로 되돌린다.
            repeat(order.size + 2) {
                if (state.value.input != "use ☐" && rule.onAllNodesWithTag(ProofTags.USE_BACK).fetchSemanticsNodes().isNotEmpty()) {
                    rule.onNodeWithTag(ProofTags.USE_BACK).performClick()
                    rule.waitForIdle()
                }
            }
        }
        throw AssertionError("칩으로 $expr 를 만들지 못함 (${state.value.input})")
    }

    /** 값을 누를 칩으로 나눈다. 괄호는 떼고, 뒤에 붙는 `⁻¹` 과 `ᶜ` 은 따로 누르는 칩이다: `a⁻¹ * b` 는 a, ⁻¹, *, b. */
    private fun chipTokens(expr: String): List<String> =
        expr.replace("(", " ").replace(")", " ").replace("⁻¹", " ⁻¹ ").replace("ᶜ", " ᶜ ").split(' ').filter { it.isNotEmpty() }

    /** [text] 의 첫 글자가 여는 괄호일 때 짝이 되는 닫는 괄호의 자리. 없으면 -1. */
    private fun closes(text: String): Int {
        var depth = 0
        for ((i, c) in text.withIndex()) {
            if (c == '(') depth++
            if (c == ')' && --depth == 0) return i
        }
        return -1
    }

    /** 밀리는 줄 안에 있으면 화면 안으로 민다. 밀리지 않는 곳(토글, 값 칩, 가정의 자리 단추)에 있으면 그대로 둔다. */
    private fun SemanticsNodeInteraction.reach(): SemanticsNodeInteraction = try {
        performScrollTo()
    } catch (e: AssertionError) {
        this
    }

    /** 손패에서 [name] 카드(또는 가정)를 누른다. 지금 탭에 없으면 전체 탭으로 간다. 누른 뒤 조립대가 바뀌어야 한다. */
    private fun tapCard(name: String) {
        val card = state.value.tabs.firstOrNull { it.id == Hand.ALL }?.cards?.firstOrNull { it.name == name }
            ?: throw AssertionError("손패에 $name 이 없음")
        if (state.value.currentTab?.cards?.none { it.key == card.key } != false) {
            rule.onNodeWithTag(ProofTags.tab(Hand.ALL)).performScrollTo().performClick()
            rule.waitForIdle()
        }
        val before = state.value.input
        val node = rule.onNodeWithTag(ProofTags.card(card.key))
        node.performScrollTo()
        // 손패가 미끄러지는 동안의 탭은 "미끄럼 멈추기"로 먹힌다. 멈춘 뒤에 누른다.
        rule.waitForIdle()
        node.performClick()
        rule.waitForIdle()
        if (state.value.input == before) {
            node.performClick()
            rule.waitForIdle()
            if (state.value.input == before) throw AssertionError("$name 카드를 두 번 눌러도 조립대에 오르지 않음 ($before)")
        }
    }

    /** 입력줄을 펴고 [line] 을 친다. 누를 단추의 태그를 돌려준다. */
    private fun type(line: String): String {
        if (rule.onAllNodesWithTag(ProofTags.TRAY_CLEAR).fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithTag(ProofTags.TRAY_CLEAR).performClick()
            rule.waitForIdle()
        }
        rule.openInput()
        rule.onNodeWithTag(ProofTags.INPUT).performTextInput(line)
        rule.waitForIdle()
        return ProofTags.RUN
    }

    // ───────────── 화면 ─────────────

    /**
     * 위 막대의 판 이름이 어떻게 놓였는지 결과 줄에 적는다(줄 수, 말줄임, 넘침). 이 가운데 말줄임만 실패로 친다:
     * `GetTextLayoutResult` 가 주는 넘침 값은 에뮬레이터에서 잘리지 않은 글에도 참으로 나왔다(2026-11-28).
     * 줄이 넘어간 것은 판마다 남기는 첫 화면 캡처로 본다.
     */
    private fun titleLayout(name: String): JSONArray {
        val out = JSONArray()
        for (node in rule.onAllNodes(hasText(name) and hasTextLayout, useUnmergedTree = true).fetchSemanticsNodes()) {
            val results = ArrayList<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            for (layout in results) {
                out.put(JSONObject()
                    .put("lines", layout.lineCount)
                    .put("ellipsized", (0 until layout.lineCount).any { layout.isLineEllipsized(it) })
                    .put("overflowWidth", layout.didOverflowWidth)
                    .put("overflowHeight", layout.didOverflowHeight)
                    .put("size", "${layout.size.width}x${layout.size.height}"))
            }
        }
        return out
    }

    /** 화면을 한 장 남긴다. 한 번 훑어보는 용도라 찍지 못해도 실패로 치지 않는다. */
    private fun capture(dir: File, name: String) {
        try {
            val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (e: Throwable) {
            Log.w(TAG, "GARDEN_STAGE_PLAY capture $name failed: ${e.message?.lineSequence()?.firstOrNull()}")
        }
    }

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
        rule.waitUntil(LEAN_WAIT_MS) { state.value.stage.id == session.state.value.stage.id && !state.value.loading }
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
        CompositionLocalProvider(LocalMathView provides MathView(pretty = pretty, onToggle = {})) {
            GardenTheme { ProofScreen(ui, actions, onBack = {}, onNext = {}, worlds = worlds) }
        }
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

    private val isToggle = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private val hasTextLayout = SemanticsMatcher("has text layout") {
        it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null
    }

    private companion object {
        const val TAG = "GardenStagePlay"

        /** 한 수를 기다리는 한도. 넘으면 Lean 이 멈춘 것으로 본다(서비스 쪽 제한 5초 + 여유). */
        const val LEAN_WAIT_MS = 15_000L
    }
}
