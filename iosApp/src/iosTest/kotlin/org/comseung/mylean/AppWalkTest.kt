package org.comseung.mylean

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.key
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.data.WorldsRepository
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.ios.IosBundle
import org.comseung.mylean.ios.IosRoot
import org.comseung.mylean.platform.IosContext
import org.comseung.mylean.ios.EngineStuck
import org.comseung.mylean.engine.ios.IosLeanEngine
import org.comseung.mylean.ui.ContentStatus
import org.comseung.mylean.ui.loadContent
import org.comseung.mylean.AppLanguage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertTextEquals
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.stageVersion
import org.comseung.mylean.core.model.progress.StageRecord
import platform.posix.fputs
import kotlin.time.TimeSource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import org.comseung.mylean.core.data.GardenDatabase
import org.comseung.mylean.core.data.defaultPath
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.res.Res
import org.comseung.mylean.res.action_back
import org.comseung.mylean.res.engine_stuck_body
import org.comseung.mylean.res.engine_stuck_title
import org.jetbrains.compose.resources.getString
import org.comseung.mylean.ui.GardenApp
import org.comseung.mylean.ui.proof.ProofTags
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSFileManager
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.getenv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 앱을 처음부터 눌러 본다: 게임 소개 → 정원 → 첫 판들을 입력줄에 쳐서 풀기 → 인벤토리 → 설정.
 * 화면은 앱이 쓰는 것 그대로(GardenApp)이고 판정은 진짜 Lean 이 한다. 화면마다 그림을 남긴다(build/shots).
 */
@OptIn(ExperimentalTestApi::class, ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
class AppWalkTest {

    private val shots: String? = getenv("GARDEN_SHOTS")?.toKString()
    private var shot = 0

    /**
     * 화면의 시계를 [ms] 만큼 돌린다. 정원에는 끝나지 않는 움직임(하늘, 반짝임)이 있어 "가라앉을 때까지 기다리기"는 끝나지 않는다.
     * 그래서 시계를 저절로 돌리지 않고(autoAdvance = false) 필요한 만큼만 손으로 돌린다.
     */
    private fun ComposeUiTest.pump(ms: Long = 600) {
        mainClock.advanceTimeBy(ms)
    }

    private fun ComposeUiTest.snap(name: String) {
        pump()
        val dir = shots ?: return
        NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        // 창(다이얼로그)이 떠 있으면 뿌리가 여럿이다. 맨 위의 것을 찍는다.
        val roots = onAllNodes(isRoot())
        val count = roots.fetchSemanticsNodes().size
        val image = roots[count - 1].captureToImage()
        val bytes = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
        val file = fopen("$dir/${(++shot).toString().padStart(2, '0')}-$name.png", "wb") ?: error("그림을 쓰지 못함: $dir")
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    private fun ComposeUiTest.waitForTag(tag: String, ms: Long = 15_000) = try {
        waitUntil(timeoutMillis = ms) { onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        // 무엇이 떠 있어서 못 찾았는지 그림으로 남긴다.
        snap("stuck-waiting-$tag")
        throw IllegalStateException("'$tag' 가 화면에 나오지 않음", e)
    }

    private fun ComposeUiTest.has(tag: String): Boolean =
        onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.tap(tag: String) {
        onAllNodesWithTag(tag, useUnmergedTree = true).onFirst().performClick()
        pump()
    }

    /** 진짜 시간으로 [ms] 를 기다린다. 그동안 메인 스레드의 일(Lean 의 답을 받는 것)이 돈다. */
    private fun ComposeUiTest.rest(ms: Long) {
        val start = TimeSource.Monotonic.markNow()
        waitUntil(timeoutMillis = ms + 5_000) { start.elapsedNow().inWholeMilliseconds >= ms }
    }

    /**
     * 판을 열 때 뜨는 안내(새 택틱 소개, 짚어 주는 안내)를 넘긴다.
     * "다음"이 없는 안내는 밝혀 둔 택틱 단추를 눌러야 넘어간다. 그때는 [line] 의 택틱을 누르고, 조립대에 오른 것은 치운다
     * (그 수는 입력줄에 쳐서 둘 것이다).
     */
    private fun ComposeUiTest.dismissGuides(line: String? = null) {
        repeat(8) {
            when {
                has(ProofTags.INTRO_OK) -> tap(ProofTags.INTRO_OK)
                has(ProofTags.COACH_NEXT) -> tap(ProofTags.COACH_NEXT)
                has(ProofTags.COACH) && line != null -> {
                    // 밝혀 둔 단추는 그 줄의 택틱이거나(induction), 그 택틱을 여는 단추다(nth_rw 는 rw). 이름이 맞는 것부터 눌러 본다.
                    val named = ProofTags.tactic(line.substringBefore(' '))
                    val buttons = onAllNodes(isTacticButton, useUnmergedTree = true).fetchSemanticsNodes()
                        .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
                        .sortedBy { if (it == named) 0 else 1 }
                    for (button in buttons) {
                        if (!has(ProofTags.COACH) || has(ProofTags.COACH_NEXT)) break
                        tap(button)
                        if (has(ProofTags.TRAY_CLEAR)) tap(ProofTags.TRAY_CLEAR)
                    }
                    if (has(ProofTags.COACH) && !has(ProofTags.COACH_NEXT)) return
                }
                else -> return
            }
        }
    }

    /** 지금 열린 판을 모범 풀이대로 입력줄에 쳐서 끝낸다. */
    private fun ComposeUiTest.solveByTyping(stage: Stage) {
        waitForTag(ProofTags.GOAL)
        pump()
        for (line in stage.solution) {
            dismissGuides(line)
            if (!has(ProofTags.INPUT)) tap(ProofTags.TYPE_TOGGLE)
            waitForTag(ProofTags.INPUT)
            onNodeWithTag(ProofTags.INPUT).performTextReplacement(line)
            pump(100)
            tap(ProofTags.RUN)
            rest(250)
            pump()
            dismissGuides()
        }
        waitForTag(ProofTags.CLEAR)
    }

    /** 클리어 화면의 "다음"을 눌러 떠난다. 카드가 나타나는 동안에는 눌리지 않으므로 화면이 바뀔 때까지 다시 누른다. */
    private fun ComposeUiTest.leaveClear() {
        repeat(12) {
            if (!has(ProofTags.CLEAR)) return
            if (has("clear:next")) tap("clear:next")
            pump(500)
        }
        snap("stuck-on-clear")
        error("클리어 화면에서 나가지 못함")
    }

    /** 지금 열린 판: 위 막대에 이름이 보이는, 아직 깨지 않은 판 가운데 순서가 가장 앞인 것. */
    private fun ComposeUiTest.openStage(worlds: Worlds, cleared: Set<String>): Stage? =
        worlds.stages.firstOrNull { it.id !in cleared && onAllNodesWithText(it.name).fetchSemanticsNodes().isNotEmpty() }

    /** 진행 상황을 결과에도 남기고, 도는 동안 볼 수 있게 파일(build/shots/progress.txt)에도 적는다. */
    private fun log(line: String) {
        println(line)
        val dir = shots ?: return
        NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        val file = fopen("$dir/progress.txt", "a") ?: return
        fputs(line + "\n", file)
        fclose(file)
    }

    private val isTacticButton = SemanticsMatcher("tactic button") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.let {
            it.startsWith("proof-tactic-") && !it.startsWith("proof-tactic-note-") && !it.startsWith("proof-tactic-list")
        } == true
    }

    private fun tagEndsWith(suffix: String) = SemanticsMatcher("tag ends with $suffix") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.let { it.startsWith("proof-card-") && (it.endsWith(":$suffix") || it.endsWith("-$suffix")) } == true
    }

    /** 지금 열린 판을 카드를 눌러 끝낸다(입문과 씨앗 월드의 풀이: `rfl`, `rw [이름]`, `rw [← 이름]`). */
    private fun ComposeUiTest.solveWithCards(stage: Stage) {
        waitForTag(ProofTags.GOAL)
        pump()
        for (line in stage.solution) {
            dismissGuides()
            if (line == "rfl") {
                tap(ProofTags.tactic("rfl"))
            } else {
                val match = Regex("""rw \[(← )?(\S+)]""").matchEntire(line) ?: error("카드로 못 두는 줄: $line")
                tap(ProofTags.tactic("rw"))
                dismissGuides()
                val card = onAllNodes(tagEndsWith(match.groupValues[2]), useUnmergedTree = true)
                if (card.fetchSemanticsNodes().isEmpty()) {
                    snap("no-card-${match.groupValues[2]}")
                    error("${stage.id}: 손패에 ${match.groupValues[2]} 카드가 없음")
                }
                card.onFirst().performClick()
                pump()
                dismissGuides()
                if (match.groupValues[1].isNotEmpty()) {
                    onAllNodes(hasText("←"), useUnmergedTree = true).onFirst().performClick()
                    pump()
                    dismissGuides()
                }
            }
            tap(ProofTags.APPLY)
            rest(250)
            pump()
        }
        waitForTag(ProofTags.CLEAR)
    }

    /**
     * 스토어에 올릴 화면 그림을 찍는다(6.9인치 아이폰 크기, 1320x2868). `-Pgarden.ios.store=1` 을 줄 때만 돈다.
     * 장면은 안드로이드의 것(`store/raw/README.md`)을 따른다. 진행 기록은 저장소에 바로 심는다.
     * 한 번에 한 언어다(`-Pgarden.ios.language`). 그림은 build/shots/store-<언어>-*.png.
     */
    @Test
    fun storeScreenshots() {
        if (getenv("GARDEN_STORE") == null) return
        runSkikoComposeUiTest(size = Size(1320f, 2868f), density = Density(3f)) {
            mainClock.autoAdvance = false
            val db = GardenDatabase.defaultPath()
            for (suffix in listOf("", "-wal", "-shm")) NSFileManager.defaultManager.removeItemAtPath(db + suffix, null)
            val language = getenv("GARDEN_LANGUAGE")?.toKString() ?: "ko"
            AppLanguage.set(IosContext, language)
            AppLanguage.apply()
            org.comseung.mylean.ui.garden.hourForShots = 18f
            val worlds = runBlocking { WorldsRepository(IosBundle.resources).load(language) } ?: error("worlds.json 을 읽지 못함")
            val owner = TestOwner()
            setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalViewModelStoreOwner provides owner) { IosRoot() }
            }
            fun shot(name: String) = snap("store-$language-$name")
            fun closeTreeMap(name: String? = null) {
                pump(1500)
                if (has("garden:map_close")) {
                    if (name != null) shot(name)
                    tap("garden:map_close")
                    pump(800)
                }
            }
            val container = (runBlocking { loadContent(IosContext) } as ContentStatus.Loaded).container
            fun seed(stages: List<Stage>) = runBlocking {
                for (stage in stages) {
                    if (stage.id in container.progress.cleared) continue
                    container.store.recordClear(
                        StageRecord(stage.id, stage.solution.size, hintUsed = false, script = stage.solution, contentVersion = worlds.stageVersion(stage), clearedAt = 1L),
                    )
                }
            }

            // 05: 처음 상태, 입문 1판의 안내가 rfl 을 가리킨다.
            waitForTag("intro")
            tap("intro:next")
            tap("intro:next")
            tap("garden:play")
            waitForTag(ProofTags.GOAL)
            pump()
            if (has(ProofTags.INTRO_OK)) tap(ProofTags.INTRO_OK)
            if (has(ProofTags.COACH_NEXT)) tap(ProofTags.COACH_NEXT)
            pump(800)
            shot("05-guide")
            onAllNodesWithContentDescription(runBlocking { getString(Res.string.action_back) }).onFirst().performClick()
            pump(1500)

            // 01, 03: 거듭제곱 월드의 「탑 뒤집기」(pow.9)만 남기고 그 앞을 모두 깬 상태에서 그 판을 연다.
            val target = worlds.stages.first { it.id == "pow.9" }
            val order = worlds.stages.map { it.id }
            val powLater = worlds.stages.filter { it.id.startsWith("pow.") && order.indexOf(it.id) >= order.indexOf(target.id) }.map { it.id }.toSet()
            seed(worlds.stages.filter { it.id !in powLater })
            pump(1500)
            closeTreeMap()
            tap("garden:play")
            waitForTag(ProofTags.GOAL)
            pump()
            check(openStage(worlds, container.progress.cleared)?.id == target.id) { "열린 판이 ${target.id} 가 아님" }
            target.solution.forEachIndexed { index, line ->
                dismissGuides(line)
                if (!has(ProofTags.INPUT)) tap(ProofTags.TYPE_TOGGLE)
                waitForTag(ProofTags.INPUT)
                onNodeWithTag(ProofTags.INPUT).performTextReplacement(line)
                pump(100)
                tap(ProofTags.RUN)
                rest(250)
                pump()
                dismissGuides()
                if (index == 0) {
                    // 한 수 둔 뒤, 입력줄을 닫아 카드가 보이는 화면.
                    if (has(ProofTags.INPUT)) tap(ProofTags.TYPE_TOGGLE)
                    pump(800)
                    shot("01-proof")
                }
            }
            waitForTag(ProofTags.CLEAR)
            pump(1200)
            shot("03b-reveal")
            pump(5000)
            shot("03-clear")

            // 04, 06: 모든 판을 깬 정원과 인벤토리.
            seed(worlds.stages)
            leaveClear()
            closeTreeMap("04b-trees")
            if (has(ProofTags.GOAL)) {
                onAllNodesWithContentDescription(runBlocking { getString(Res.string.action_back) }).onFirst().performClick()
                closeTreeMap("04b-trees")
            }
            tap("tab-garden")
            closeTreeMap("04b-trees")
            shot("04-garden")
            tap("tab-inventory")
            pump(1200)
            shot("06-cards")
            tap("tab-garden")
            pump(800)
            if (has("garden:map")) {
                tap("garden:map")
                pump(1500)
                shot("07-map")
            }
            org.comseung.mylean.ui.garden.hourForShots = null
        }
    }

    @Test
    fun walkThroughTheApp() = runSkikoComposeUiTest(size = Size(1179f, 2556f), density = Density(3f)) {
        mainClock.autoAdvance = false
        // 새 게임에서 시작한다.
        val db = GardenDatabase.defaultPath()
        for (suffix in listOf("", "-wal", "-shm")) NSFileManager.defaultManager.removeItemAtPath(db + suffix, null)
        val language = getenv("GARDEN_LANGUAGE")?.toKString() ?: "ko"
        AppLanguage.set(IosContext, language)
        AppLanguage.apply()
        val worlds = runBlocking { WorldsRepository(IosBundle.resources).load(language) } ?: error("worlds.json 을 읽지 못함")
        val byId = worlds.stages.associateBy { it.id }

        // 테스트의 화면에는 앱의 창이 주는 것(수명 주기, ViewModel 을 두는 곳)이 없다. 여기서 채운다.
        val owner = TestOwner()
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalViewModelStoreOwner provides owner) {
                IosRoot()
            }
        }
        waitForTag("intro")
        snap("intro")
        tap("intro:next")
        tap("intro:next")
        snap("garden")

        // 입문 월드를 처음부터 끝까지.
        val intro = worlds.worlds.first { it.id == "intro" }.stages.map(byId::getValue)
        tap("garden:play")
        var moves = 0
        for ((index, stage) in intro.withIndex()) {
            waitForTag(ProofTags.GOAL)
            if (index == 0) snap("proof-first-open")
            solveWithCards(stage)
            moves += stage.solution.size
            pump(1500)
            if (index == 0 || index == intro.lastIndex) snap("clear-${stage.id}")
            if (index < intro.lastIndex) leaveClear()
        }
        println("GARDEN_WALK cleared=${intro.size} moves=$moves")

        // 보스 판을 깨고 나오면 정원이다. 여기서부터는 정원의 "시작"이 권하는 판을 차례로, 입력줄에 쳐서 푼다.
        leaveClear()
        pump(1500)
        snap("garden-after-intro")
        val container = (runBlocking { loadContent(IosContext) } as ContentStatus.Loaded).container
        val budget = (getenv("GARDEN_PLAY")?.toKString() ?: "5").let { if (it == "all") Int.MAX_VALUE else it.toInt() }
        val problems = ArrayList<String>()
        var typed = 0
        var typedMoves = 0
        val started = TimeSource.Monotonic.markNow()
        garden@ while (typed < budget) {
            // 새 나무가 열리면 정원 지도가 저절로 뜬다. 찍고 닫는다.
            if (has("garden:map_close")) {
                snap("tree-opened-after-$typed")
                tap("garden:map_close")
                pump(800)
            }
            if (!has("garden:play")) {
                snap("no-play-after-$typed")
                break
            }
            val before = container.progress.cleared.size
            tap("garden:play")
            try {
                waitForTag(ProofTags.GOAL)
            } catch (e: Throwable) {
                problems.add("정원의 시작을 눌렀는데 판이 열리지 않음(깬 판 ${before})")
                break
            }
            // 한 월드 안에서는 클리어 화면의 "다음"으로 이어 간다.
            while (typed < budget) {
                pump()
                val stage = openStage(worlds, container.progress.cleared)
                if (stage == null) {
                    snap("unknown-stage")
                    problems.add("열린 판이 무엇인지 알아내지 못함")
                    break@garden
                }
                if (typed == 0) snap("typed-open-${stage.id}")
                try {
                    solveByTyping(stage)
                } catch (e: Throwable) {
                    snap("failed-${stage.id}")
                    problems.add("${stage.id}: ${e.message}")
                    break@garden
                }
                typed++
                typedMoves += stage.solution.size
                log("GARDEN_WALK typed ${stage.id} (${typed}판, ${started.elapsedNow().inWholeSeconds}초)")
                pump(1500)
                if (typed == 1) snap("clear-typed")
                if (typed >= budget) break
                leaveClear()
                pump(800)
                if (!has(ProofTags.GOAL)) break
            }
            if (container.progress.cleared.size == before) {
                problems.add("정원의 시작을 눌렀는데 깬 판이 늘지 않음")
                break
            }
            pump(1500)
        }
        log("GARDEN_WALK typed=$typed moves=$typedMoves cleared=${container.progress.cleared.size}/${worlds.stages.size} problems=${problems.size} seconds=${started.elapsedNow().inWholeSeconds}")
        problems.forEach { log("GARDEN_WALK problem: $it") }
        if (has(ProofTags.CLEAR)) leaveClear()
        pump(1500)
        snap("after-typing")
        if (has(ProofTags.GOAL)) {
            // 판 안에 있으면 정원으로 나간다.
            onAllNodesWithContentDescription(runBlocking { getString(Res.string.action_back) }).onFirst().performClick()
            pump(1500)
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))

        // 정원의 다른 화면: 월드 지도, 나무 지도, 게임 소개.
        if (has("garden:map")) {
            tap("garden:map")
            pump(1500)
            snap("world-map")
            if (has("map:back")) tap("map:back")
            pump(800)
        }
        if (has("garden:trees")) {
            tap("garden:trees")
            pump(1500)
            snap("tree-map")
            if (has("garden:map_close")) tap("garden:map_close")
            pump(800)
        }
        // 아래 탭을 돌아본다. 온실 탭은 열린 뒤에만 있다.
        for (tab in listOf("inventory", "greenhouse", "settings")) {
            if (!has("tab-$tab")) continue
            tap("tab-$tab")
            pump(800)
            snap("tab-$tab")
        }
        // 설정에서 언어를 영어로 바꾼다. 화면이 그 자리에서 영어로 다시 그려진다.
        tap("about:language")
        snap("language-dialog")
        tap("about:language:en")
        pump(1500)
        assertEquals("en", AppLanguage.language)
        assertEquals("en", GameText.language)
        snap("english-garden")

        // 열 언어로 정원과 설정을 찍는다.
        for ((tag, _) in AppLanguage.choices) {
            AppLanguage.set(IosContext, tag)
            pump(1500)
            assertEquals(tag, AppLanguage.language)
            snap("lang-$tag-garden")
            tap("tab-settings")
            pump(800)
            snap("lang-$tag-settings")
        }

        // 맨 끝: Lean 이 답하지 않게 되면 앱 전체를 덮는 안내가 뜬다. 열 언어의 문구를 견주고 찍는다.
        IosLeanEngine.reportStuck()
        pump()
        for ((tag, _) in AppLanguage.choices) {
            AppLanguage.set(IosContext, tag)
            pump(1500)
            waitForTag(EngineStuck.TAG)
            onNodeWithTag(EngineStuck.TITLE, useUnmergedTree = true).assertTextEquals(runBlocking { getString(Res.string.engine_stuck_title) })
            onNodeWithTag(EngineStuck.BODY, useUnmergedTree = true).assertTextEquals(runBlocking { getString(Res.string.engine_stuck_body) })
            snap("stuck-$tag")
        }
        // 안내가 떠 있는 동안에는 아래 화면이 눌리지 않는다.
        val shown = AppLanguage.language
        tap("tab-garden")
        pump(800)
        assertTrue(has(EngineStuck.TAG))
        assertEquals(shown, AppLanguage.language)
        AppLanguage.set(IosContext, null)
    }
}

private class TestOwner : LifecycleOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this).also { it.currentState = Lifecycle.State.RESUMED }
    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore = ViewModelStore()
}
