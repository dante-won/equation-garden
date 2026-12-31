package org.comseung.mylean.ui

import org.comseung.mylean.core.game.currentTimeMillis
import org.comseung.mylean.platform.isDebuggable
import org.comseung.mylean.platform.openGardenDatabase
import org.comseung.mylean.platform.createNativeEngine
import org.comseung.mylean.platform.loadWorlds
import org.comseung.mylean.platform.PlatformContext
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.comseung.mylean.core.data.RoomProgressStore
import org.comseung.mylean.core.game.Greenhouse
import org.comseung.mylean.core.game.SampleInventory
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.Restricted
import org.comseung.mylean.core.model.progress.SettingKeys
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.TheoremSource
import org.comseung.mylean.engine.fake.RewritingEngine
import org.comseung.mylean.engine.fake.ScriptedEngine

/** 증명 화면이 쓰는 엔진. 앱은 [NATIVE] 로 시작한다. 디버그 빌드는 Lean 을 띄우지 못하면 [REWRITING] 으로 물러선다. */
enum class EngineKind(val label: String, val note: String) {
    REWRITING("손으로 쓴 가짜 엔진", "Kotlin 이 등식 바꿔 쓰기를 흉내 냅니다. 어떤 수든 둘 수 있습니다"),
    RECORDED("녹화된 Lean 응답", "진짜 서버가 낸 응답을 재생합니다. 모범 풀이와 녹화된 틀린 수만 둘 수 있습니다"),
    NATIVE("폰 안 Lean", "진짜 Lean 4 가 별도 프로세스에서 한 수 한 수를 검사합니다"),
}

/**
 * 저장소에서 읽어 온 진행 기록의 한 장면. 화면은 이것과, 여기서 계산한 [Progress] 만 본다.
 * 저장소에 쓸 때마다 새로 읽어서 통째로 바꾼다.
 */
data class SavedProgress(
    val records: List<StageRecord> = emptyList(),
    val drafts: List<Draft> = emptyList(),
    val customTheorems: List<CustomTheorem> = emptyList(),
    /** 「정돈」에 장착한 카드 id, 슬롯 순서대로. */
    val loadout: List<CardId> = emptyList(),
    /** 개발자 메뉴의 "모든 스테이지 열기". */
    val unlockAll: Boolean = false,
    /** 정보 탭의 소리 설정. 둘 다 처음에는 켜져 있다. */
    val musicOn: Boolean = true,
    val soundOn: Boolean = true,
    /** 증명 화면에서 틀 곡. 저장된 값 그대로다([SettingKeys.MUSIC_CHOICE]). */
    val musicChoice: String? = null,
    /** 「정돈」 장착 화면을 열어 봤는지. */
    val tidySeen: Boolean = false,
    /** 증명 화면에서 「정돈」 단추를 짚어 줬는지. */
    val tidyPointed: Boolean = false,
    /** 손패 작게 보기. */
    val handCompact: Boolean = false,
    /** 괄호 보기 안내를 봤는지. */
    val bracketsSeen: Boolean = false,
    /** 화면 테마. 저장된 값 그대로다([SettingKeys.THEME]). */
    val theme: String? = null,
    /** 칠판의 식을 예쁜 표기로 보기. */
    val mathPretty: Boolean = false,
    /** 온실 탭을 열어 봤는지. */
    val greenhouseSeen: Boolean = false,
    /** 택틱 풀이 보기: true(늘), false(안 봄), null(저절로). [SettingKeys.TACTIC_NOTES] */
    val tacticNotes: Boolean? = null,
    /** 제한 모드가 켜져 있는지([SettingKeys.RESTRICTED_MODE]). 스위치가 나오기 전이면 켜져 있어도 쓰지 않는다([GardenContainer.restrictedOn]). */
    val restricted: Boolean = false,
    /** 제한 모드를 처음 켤 때의 설명을 봤는지. */
    val restrictedIntroSeen: Boolean = false,
) {
    companion object {
        suspend fun load(store: ProgressStore) = SavedProgress(
            records = store.records(),
            drafts = store.drafts(),
            customTheorems = store.customTheorems(),
            loadout = store.loadout(),
            unlockAll = store.setting(SettingKeys.DEV_UNLOCK_ALL) == "true",
            musicOn = store.setting(SettingKeys.MUSIC_OFF) != "true",
            soundOn = store.setting(SettingKeys.SOUND_OFF) != "true",
            musicChoice = store.setting(SettingKeys.MUSIC_CHOICE),
            tidySeen = store.setting(SettingKeys.TIDY_SEEN) == "true",
            tidyPointed = store.setting(SettingKeys.TIDY_POINTED) == "true",
            handCompact = store.setting(SettingKeys.HAND_COMPACT) == "true",
            bracketsSeen = store.setting(SettingKeys.BRACKETS_SEEN) == "true",
            theme = store.setting(SettingKeys.THEME),
            mathPretty = store.setting(SettingKeys.MATH_PRETTY) == "true",
            greenhouseSeen = store.setting(SettingKeys.GREENHOUSE_SEEN) == "true",
            restricted = store.setting(SettingKeys.RESTRICTED_MODE) == "true",
            restrictedIntroSeen = store.setting(SettingKeys.RESTRICTED_INTRO_SEEN) == "true",
            tacticNotes = when (store.setting(SettingKeys.TACTIC_NOTES)) {
                "on" -> true
                "off" -> false
                else -> null
            },
        )
    }
}

/**
 * 앱이 떠 있는 동안 하나만 있는 것들: 콘텐츠, 엔진, 진행 기록.
 *
 * 진행 기록은 [store](Room)에 있고, 화면이 보는 [saved] 는 그 사본이다.
 * 인벤토리, 해금 택틱, 열린 월드는 어디에도 저장하지 않고 [progress] 가 매번 계산한다.
 */
class GardenContainer(
    worlds: Worlds,
    private val engines: Map<EngineKind, ProofEngine>,
    /** 화면이 사라진 뒤에도 끝까지 가야 하는 일(`release`, 저장)에 쓴다. */
    val appScope: CoroutineScope,
    /** 녹화본 엔진을 띄우지 못한 까닭. 문제없으면 null. */
    val recordedProblem: String? = null,
    store: ProgressStore = InMemoryProgressStore(),
    initial: SavedProgress = SavedProgress(),
    /** 저장소를 열지 못한 까닭. 이때는 메모리에만 적으므로 앱을 끄면 진행이 사라진다. */
    val storeProblem: String? = null,
    /** 컨테이너의 이름. 가짜 인벤토리용 컨테이너와 ViewModel 이 섞이지 않게 한다. */
    val name: String = "main",
) {
    /** 콘텐츠. 기기 언어가 바뀌면 문구만 다른 사본으로 갈아 끼운다([loadContent]). 식과 id 는 그대로다. */
    var worlds: Worlds by mutableStateOf(worlds)
        internal set

    var engineKind: EngineKind by mutableStateOf(EngineKind.REWRITING)

    /** 폰 안 Lean 을 쓸 수 없는 까닭. 쓸 수 있으면 null. 앱이 뜬 뒤 배경에서 띄우므로 처음에는 띄우는 중이다. */
    var nativeProblem: String? by mutableStateOf("띄우는 중입니다")

    /** [kind] 를 지금 쓸 수 없는 까닭. 쓸 수 있으면 null. */
    fun problemOf(kind: EngineKind): String? = when (kind) {
        EngineKind.REWRITING -> null
        EngineKind.RECORDED -> recordedProblem
        EngineKind.NATIVE -> nativeProblem
    }

    val engine: ProofEngine get() = engines.getValue(engineKind)

    var saved: SavedProgress by mutableStateOf(initial)
        private set

    /** 진행 기록을 두는 곳. 여기에 쓰면 [saved] 와 [progress] 가 따라 바뀐다. */
    val store: ProgressStore = ObservedStore(store) { saved = SavedProgress.load(store) }

    /** 클리어 기록에서 계산한 지금의 진행 상태: 가진 카드, 풀린 택틱, 열린 월드와 스테이지. */
    val progress: Progress by derivedStateOf {
        Progress.compute(worlds, saved.records, saved.customTheorems, saved.unlockAll, saved.drafts.map { it.stageId })
    }

    /** 깬 스테이지와 그 별(힌트 없이 깼으면 1, 아니면 0). */
    val stars: Map<StageId, Int>
        get() = saved.records.filter { !Restricted.isKey(it.stageId) }.associate { it.stageId to if (progress.starred(it.stageId)) 1 else 0 }

    /**
     * 지금 여는 판이 제한 모드인지: 스위치가 나와 있고(덧셈 보스 뒤) 켜져 있다. 판에 들어갈 때 이 값으로 정한다.
     * 설계는 `docs/RESTRICTED-MODE-DESIGN.md`.
     */
    val restrictedOn: Boolean get() = saved.restricted && progress.restrictedAvailable

    fun setRestricted(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.RESTRICTED_MODE, if (on) "true" else null) }
    }

    fun setRestrictedIntroSeen() {
        if (!saved.restrictedIntroSeen) appScope.launch { store.putSetting(SettingKeys.RESTRICTED_INTRO_SEEN, "true") }
    }

    /** 「정돈」 장착을 바꾼다. 저장이 끝나면 [saved] 가 따라 바뀐다. */
    fun setLoadout(cards: List<CardId>) {
        appScope.launch { store.setLoadout(cards) }
    }

    /**
     * 「정돈」을 얻었는데 아직 장착 화면을 열어 보지 않았다. 인벤토리 탭과 「정돈」 단추에 점을 찍는다.
     * 이미 카드를 끼워 둔 사람(이 표시가 생기기 전부터 쓰던 사람)에게는 찍지 않는다.
     */
    val tidyNew: Boolean get() = progress.tidySlots > 0 && !saved.tidySeen && saved.loadout.isEmpty()

    fun setTidySeen() {
        if (!saved.tidySeen) appScope.launch { store.putSetting(SettingKeys.TIDY_SEEN, "true") }
    }

    /** 온실이 열렸는데 아직 들어가 보지 않았다. 온실 탭에 점을 찍는다. */
    val greenhouseNew: Boolean get() = progress.greenhouseOpen && !saved.greenhouseSeen && saved.customTheorems.isEmpty()

    fun setGreenhouseSeen() {
        if (!saved.greenhouseSeen) appScope.launch { store.putSetting(SettingKeys.GREENHOUSE_SEEN, "true") }
    }

    /**
     * 엔진을 띄울 때 다시 등록한 내 정리의 결과를 적는다. 통과하지 못한 정리는 카드에서 빼고(다시 증명하면 돌아온다),
     * 둔 수는 풀던 수로 옮겨 둬서 증명 화면을 열면 어디서 막히는지 바로 보인다. 전에 실패했다가 이번에 통과한 것은 카드로 돌린다.
     */
    suspend fun markReplayed(sent: List<CustomTheorem>, failed: Set<String>) {
        for (theorem in sent) {
            val bad = theorem.leanName in failed
            when {
                bad && theorem.status == CustomStatus.PROVED -> {
                    store.saveCustomTheorem(theorem.copy(status = CustomStatus.RECHECK_FAILED))
                    store.saveDraft(Draft(theorem.draftId, theorem.script, hintUsed = false, updatedAt = currentTimeMillis()))
                }
                !bad && theorem.status == CustomStatus.RECHECK_FAILED -> {
                    store.saveCustomTheorem(theorem.copy(status = CustomStatus.PROVED))
                    store.clearDraft(theorem.draftId)
                }
            }
        }
    }

    fun setTidyPointed() {
        if (!saved.tidyPointed) appScope.launch { store.putSetting(SettingKeys.TIDY_POINTED, "true") }
    }

    fun setHandCompact(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.HAND_COMPACT, if (on) "true" else null) }
    }

    fun setMathPretty(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.MATH_PRETTY, if (on) "true" else null) }
    }

    /**
     * 택틱 단추 아래에 짧은 풀이를 보일지. 저절로 두면 덧셈 월드의 보스를 깨기 전까지만 보인다.
     * 그때쯤이면 rfl 과 rw 를 수십 번 눌러 봤고, 그 뒤로 새로 배우는 택틱은 소개 카드와 사전이 설명한다.
     */
    val tacticNotesShown: Boolean
        get() = saved.tacticNotes ?: worlds.stages.firstOrNull { it.world == "add" && it.kind == StageKind.BOSS }
            ?.let { it.id !in progress.cleared } ?: true

    fun setTacticNotes(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.TACTIC_NOTES, if (on) "on" else "off") }
    }

    fun setBracketsSeen() {
        if (!saved.bracketsSeen) appScope.launch { store.putSetting(SettingKeys.BRACKETS_SEEN, "true") }
    }

    fun setMusicOn(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.MUSIC_OFF, if (on) null else "true") }
    }

    fun setMusicChoice(key: String?) {
        appScope.launch { store.putSetting(SettingKeys.MUSIC_CHOICE, key) }
    }

    /** 화면 테마를 고른다. null 은 기기의 다크 모드를 따른다. */
    fun setTheme(key: String?) {
        appScope.launch { store.putSetting(SettingKeys.THEME, key) }
    }

    fun setSoundOn(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.SOUND_OFF, if (on) null else "true") }
    }

    fun setUnlockAll(on: Boolean) {
        appScope.launch { store.putSetting(SettingKeys.DEV_UNLOCK_ALL, if (on) "true" else null) }
    }
}

/** 쓰기가 끝날 때마다 [changed] 를 부르는 저장소. 읽기는 그대로 넘긴다. */
private class ObservedStore(
    private val inner: ProgressStore,
    private val changed: suspend () -> Unit,
) : ProgressStore by inner {
    override suspend fun recordClear(run: StageRecord): StageRecord = inner.recordClear(run).also { changed() }
    override suspend fun saveDraft(draft: Draft) = inner.saveDraft(draft).also { changed() }
    override suspend fun clearDraft(stageId: StageId) = inner.clearDraft(stageId).also { changed() }
    override suspend fun saveCustomTheorem(theorem: CustomTheorem): CustomTheorem = inner.saveCustomTheorem(theorem).also { changed() }
    override suspend fun deleteCustomTheorem(id: Long) = inner.deleteCustomTheorem(id).also { changed() }
    override suspend fun setLoadout(cards: List<CardId>) = inner.setLoadout(cards).also { changed() }
    override suspend fun putSetting(name: String, value: String?) = inner.putSetting(name, value).also { changed() }
}

sealed interface ContentStatus {
    data object Loading : ContentStatus
    data object Missing : ContentStatus
    data class Broken(val reason: String) : ContentStatus
    data class Loaded(val container: GardenContainer) : ContentStatus
}

/** 앱 프로세스만큼 오래 사는 스코프. 화면이 돌아가도 끊기지 않는다. */
private val processScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private val loadLock = Mutex()
private var loaded: ContentStatus.Loaded? = null
private var loadedLanguage: String? = null

/**
 * 에셋의 `worlds.json` 을 읽고 엔진을 띄우고 진행 기록을 연다. 한 번 읽은 뒤에는 같은 것을 돌려주므로,
 * 화면을 돌려 Activity 가 다시 만들어져도 엔진이 그대로다. 진행 기록은 앱을 꺼도 Room 에 남는다.
 */
suspend fun loadContent(context: PlatformContext): ContentStatus = loadLock.withLock {
    val language = GameText.language
    loaded?.let { status ->
        // 앱이 떠 있는 동안 언어가 바뀌면(설정의 앱 언어) Activity 만 다시 만들어진다. 엔진과 기록은 두고 문구만 새로 읽는다.
        if (language != loadedLanguage) {
            loadWorlds(context, language)?.let { status.container.worlds = it }
            loadedLanguage = language
        }
    }
    loaded ?: try {
        loadedLanguage = language
        val worlds = loadWorlds(context, language)
        if (worlds == null) {
            ContentStatus.Missing
        } else {
            val engines = mapOf(
                EngineKind.REWRITING to RewritingEngine(worlds),
                EngineKind.RECORDED to ScriptedEngine.forStages(worlds.stages.map { it.id }),
                EngineKind.NATIVE to createNativeEngine(context),
            )
            // 녹화본이 지금 콘텐츠와 안 맞아도(재녹화 전) 기본 엔진으로는 놀 수 있어야 한다.
            engines.getValue(EngineKind.REWRITING).start(worlds.contentVersion)
            val recordedProblem = try {
                engines.getValue(EngineKind.RECORDED).start(worlds.contentVersion)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: e.toString()
            }
            // 진행 기록. 저장소를 열지 못해도 놀 수는 있게 메모리 저장소로 물러선다.
            var storeProblem: String? = null
            var store: ProgressStore = InMemoryProgressStore()
            var initial = SavedProgress()
            try {
                val room = RoomProgressStore(openGardenDatabase(context))
                initial = SavedProgress.load(room)
                store = room
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                storeProblem = e.message ?: e.toString()
            }
            val container = GardenContainer(worlds, engines, processScope, recordedProblem, store, initial, storeProblem)
            // 기본 엔진은 폰 안 Lean 이다. `:lean` 프로세스를 띄워 환경을 읽는 일은 화면을 기다리게 하지 않고 배경에서 한다.
            // 바로 시작(UNDISPATCHED)하므로 start 가 엔진의 차례를 먼저 잡고, 그 사이에 연 스테이지는 start 뒤에 이어진다.
            // APK 에 Lean 실행 파일이 없거나 뜨지 않으면 까닭을 남긴다. 디버그 빌드에서만 손으로 쓴 가짜 엔진으로 물러선다.
            // 출시판에서는 물러서지 않는다. 가짜 엔진의 판정으로 판을 깨게 두느니 판을 열지 못했다고 알리는 쪽이 낫다.
            val debuggable = context.isDebuggable()
            container.engineKind = EngineKind.NATIVE
            processScope.launch(start = CoroutineStart.UNDISPATCHED) {
                container.nativeProblem = try {
                    // 내 정리는 증명한 순서대로 다시 등록한다. Lean 의 환경은 프로세스와 함께 사라지기 때문이다.
                    val replay = Greenhouse.replayOrder(initial.customTheorems)
                    val info = engines.getValue(EngineKind.NATIVE)
                        .start(worlds.contentVersion, replay.map { TheoremSource(it.leanName, it.statement, it.script) })
                    container.markReplayed(replay, info.failedTheorems.map { it.name }.toSet())
                    null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.message ?: e.toString()
                }
                if (debuggable && container.nativeProblem != null && container.engineKind == EngineKind.NATIVE) {
                    container.engineKind = EngineKind.REWRITING
                }
            }
            ContentStatus.Loaded(container).also { loaded = it }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ContentStatus.Broken(e.message ?: e.toString())
    }
}

private var sample: GardenContainer? = null

/**
 * 가짜 인벤토리 33장으로 채운 컨테이너(개발자 메뉴용). 곱셈·거듭제곱 콘텐츠가 생기기 전에
 * 카드가 많을 때의 서랍과 인벤토리 탭을 기기에서 눌러 볼 수 있다. 메모리에만 있고 진짜 진행 기록은 건드리지 않는다.
 */
suspend fun sampleContainer(): GardenContainer = loadLock.withLock {
    sample ?: run {
        val worlds = SampleInventory.worlds
        val engine = RewritingEngine(worlds).also { it.start(worlds.contentVersion) }
        val store = InMemoryProgressStore()
        for (record in SampleInventory.records) store.recordClear(record)
        for (theorem in SampleInventory.customTheorems) store.saveCustomTheorem(theorem.copy(id = 0))
        GardenContainer(
            worlds = worlds,
            engines = EngineKind.entries.associateWith { engine },
            appScope = processScope,
            store = store,
            initial = SavedProgress.load(store),
            name = "sample",
        ).also { sample = it }
    }
}
