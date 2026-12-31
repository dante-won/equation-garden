package org.comseung.mylean.core.model.progress

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.StageId

/*
 * 플레이어가 만드는 진행 기록. 저장하는 것은 이것뿐이고(Room 의 다섯 테이블),
 * 인벤토리·해금 택틱·열린 월드는 여기서 매번 계산한다([Progress]).
 */

/**
 * 클리어한 스테이지 하나의 최고 기록. 줄이 있으면 클리어한 것이다.
 * 잠김·열림은 저장하지 않고 [Progress] 가 클리어 목록에서 계산한다.
 */
data class StageRecord(
    val stageId: StageId,
    /** 가장 적게 둔 수. */
    val moves: Int,
    /**
     * 힌트 없이 깬 적이 한 번도 없는지. 별은 "힌트 없이 풀었다" 하나이고 여기서 계산한다([Progress.starred]).
     * 입문 월드는 힌트를 봐도 별을 받으므로 이 값만 보고 별을 정하지 않는다.
     */
    val hintUsed: Boolean,
    /** 가장 적은 수로 푼 증명. Lean 에 보낸 택틱 문자열 그대로이고, 카드 뒷면에 보인다. */
    val script: List<String>,
    /**
     * 이 증명을 검사한 스테이지의 버전([org.comseung.mylean.core.model.stageVersion]).
     * 지금 값과 다르면 다시 검사해야 한다. 스테이지별 버전 전에 남은 기록에는 전체 contentVersion 이 들어 있다.
     */
    val contentVersion: String,
    /** 처음 클리어한 시각(epoch ms). */
    val clearedAt: Long,
) {
    /**
     * 같은 스테이지를 다시 깼을 때 남길 기록: 한 번이라도 힌트 없이 깼으면 그것을 남기고, 증명은 수가 적은 쪽.
     * 수가 같으면 예전 증명을 그대로 둔다.
     */
    fun mergedWith(run: StageRecord): StageRecord {
        require(run.stageId == stageId) { "다른 스테이지의 기록: ${run.stageId}" }
        val shorter = run.moves < moves
        return StageRecord(
            stageId = stageId,
            moves = minOf(moves, run.moves),
            hintUsed = hintUsed && run.hintUsed,
            script = if (shorter) run.script else script,
            contentVersion = if (shorter) run.contentVersion else contentVersion,
            clearedAt = minOf(clearedAt, run.clearedAt),
        )
    }
}

/** 제한 모드로 깬 판에 다는 표시. 설계는 `docs/RESTRICTED-MODE-DESIGN.md`. */
enum class RestrictedMark {
    /** 제한 모드로 깬 적이 없다. */
    NONE,
    /** 제한 모드로 깼다(◇). */
    CLEARED,
    /** 제한 모드에서 힌트 없이 기준 수 이하로 깼다(◆). 한 번 받으면 없어지지 않는다. */
    PAR,
}

/** 제한 모드로 깬 판 하나: 가장 적게 둔 수와 받은 표시. */
data class RestrictedRun(val moves: Int, val mark: RestrictedMark, val script: List<String> = emptyList())

/**
 * 제한 모드의 기록과 풀던 수를 두는 이름.
 *
 * 표를 더하지 않고 `stage_record` 와 `draft` 에 `r:add.5` 처럼 머리를 붙인 이름으로 둔다(온실의 풀던 수 `custom:3` 과 같은 방식).
 * 콘텐츠에 없는 이름이라 보통 진행의 계산([Progress.compute])은 이 줄들을 세지 않는다.
 *
 * 제한 기록의 [StageRecord.hintUsed] 는 뜻이 다르다: "기준 수 달성(◆)을 아직 못 했다"이다. 판을 깰 때마다
 * `힌트를 썼거나 기준 수를 넘었다`를 적고, 합칠 때는 지금처럼 둘 다 참일 때만 참으로 남는다([StageRecord.mergedWith]).
 * 그래서 한 번 ◆ 를 받으면 뒤에 기준 수가 내려가도, 더 긴 풀이로 다시 깨도 그대로다.
 */
object Restricted {
    const val PREFIX = "r:"

    fun key(stage: StageId): StageId = PREFIX + stage

    fun isKey(id: StageId): Boolean = id.startsWith(PREFIX)

    /** [key] 가 제한 모드의 이름이면 그 판의 id, 아니면 null. */
    fun stageOf(key: StageId): StageId? = if (isKey(key)) key.removePrefix(PREFIX) else null

    /** 제한 모드로 깬 한 판의 기록. [par] 는 그 판의 기준 수다. */
    fun record(stage: StageId, par: Int, moves: Int, hintUsed: Boolean, script: List<String>, contentVersion: String, clearedAt: Long) =
        StageRecord(key(stage), moves, hintUsed = !metPar(par, moves, hintUsed), script, contentVersion, clearedAt)

    /** 이번 판이 ◆ 를 받는지: 힌트 없이 기준 수 이하. */
    fun metPar(par: Int, moves: Int, hintUsed: Boolean): Boolean = !hintUsed && moves <= par

    fun runOf(record: StageRecord): RestrictedRun =
        RestrictedRun(record.moves, if (record.hintUsed) RestrictedMark.CLEARED else RestrictedMark.PAR, record.script)
}

/** 풀던 스테이지의 지금까지 둔 수. Lean 의 상태는 저장하지 않고, 이 줄들을 처음부터 다시 두어 되살린다. */
data class Draft(
    val stageId: StageId,
    val lines: List<String>,
    val hintUsed: Boolean,
    val updatedAt: Long,
)

enum class CustomStatus {
    /** 선언만 했다. 손패에 나오지 않는다. */
    CONJECTURE,
    /** 커널을 통과했다. 카드로 쓸 수 있다. */
    PROVED,
    /** 앱을 켤 때 다시 등록했더니 통과하지 못했다. 증명은 남아 있고, 다시 증명해야 카드가 된다. */
    RECHECK_FAILED,
}

/** 온실에서 만든 정리. 설계는 `docs/GREENHOUSE-DESIGN.md`. */
data class CustomTheorem(
    /** 저장할 때 붙는 번호. 아직 저장하지 않았으면 0. */
    val id: Long,
    /** 택틱 줄에 쓰는 이름이자 카드에 적히는 이름: `«내_덧셈_마법»`, `lemma1`. 서버가 정해 준다(한글 이름은 `«»` 로 감싼다). */
    val name: String,
    /** Lean 상수의 전체 이름: `Garden.Custom.«내_덧셈_마법»`. 카드의 id 다. */
    val leanName: String,
    /** 플레이어가 적은 식. Lean 에는 이것을 그대로 보낸다. */
    val statement: String,
    /** 증명: 둔 수를 한 줄에 하나씩. 추측이면 비어 있다. */
    val script: List<String>,
    val status: CustomStatus,
    val createdAt: Long,
    /** 카드의 모습. 서버가 식을 검사할 때 준 것이다. */
    val card: CardFace = CardFace(statement),
    /** 증명에 쓴 카드의 id(콘텐츠의 카드와 다른 내 정리). 추측이면 비어 있다. */
    val uses: List<CardId> = emptyList(),
    /** 증명된 때. 앱을 켤 때 이 순서로 다시 등록한다(나중에 증명한 정리가 먼저 증명한 정리를 쓸 수 있다). 추측이면 0. */
    val provedAt: Long = 0,
) {
    val proved: Boolean get() = status == CustomStatus.PROVED

    /**
     * 카테고리: 이 정리가 손패에서 어느 연산의 탭에 놓이는지(`add`, `mul`, …). [card] 의 `op` 에 적혀 있다.
     * 처음에는 서버가 식에서 읽어 준 것이고(가장 센 기호 하나), 온실의 카드 뒷면에서 바꿀 수 있다.
     * 적혀 있지 않으면(1.6 이전에 저장한 줄) 식에서 읽는다.
     */
    val category: CardOp get() = CardOp.of(card.op) ?: CardOp.ofStatement(card.statement)

    /** 카테고리를 [op] 로 바꾼 정리. */
    fun withCategory(op: CardOp): CustomTheorem = copy(card = card.copy(op = op.id))

    /**
     * 이 정리가 어느 이름공간의 카드와 함께 쓰이는지(1.15): 자연수가 아닌 글자는 식 앞에 `∀ (g : Grp.G), ` 처럼 묶여 있다.
     * 서버의 `statementNamespace` 와 같은 순서로 정한다: 군, 환, 집합, 명제, 그 밖은 자연수.
     */
    val namespace: String get() = namespaceOfStatement(statement)

    /** 풀던 수를 적어 두는 이름. 판의 이어하기와 같은 표를 쓴다. */
    val draftId: StageId get() = draftId(id)

    companion object {
        fun draftId(id: Long): StageId = "custom:$id"
    }
}

/** `settings` 테이블에 쓰는 이름. */
object SettingKeys {
    /** 카드 서랍에 고정한 카드 id 의 JSON 배열. */
    const val PINNED_CARDS = "drawer.pinned"

    /** 풀던 수를 되살리는 동안만 적혀 있다: "판 id, 줄바꿈, 지금 두는 수의 번호". 끝나면 빈 글자로 지운다. 판을 열 때 남아 있으면 지난번에 그 수에서 앱이 죽은 것이다. */
    const val REPLAY_IN_FLIGHT = "resume.inFlight"

    /** 처음 나올 때의 설명을 이미 본 카드(규칙 카드, 택틱 카드) id 의 JSON 배열. */
    const val INTRODUCED_CARDS = "cards.introduced"

    /** "힌트를 보면 이 판의 별을 받지 못한다"는 안내를 봤는지. "true" 또는 없음. */
    const val HINT_COST_SEEN = "hint.costSeen"

    /** 처음 켰을 때의 게임 소개를 봤는지. "true" 또는 없음. */
    const val GAME_INTRO_SEEN = "intro.seen"

    /** 「정돈」 장착 화면을 열어 봤는지. "true" 또는 없음. 없는 동안 인벤토리 탭에 점이 찍힌다. */
    const val TIDY_SEEN = "tidy.seen"

    /** 장착 화면을 본 뒤 증명 화면에서 「정돈」 단추를 한 번 짚어 줬는지. "true" 또는 없음. */
    const val TIDY_POINTED = "tidy.pointed"

    /** 온실 탭을 열어 봤는지. "true" 또는 없음. 없는 동안 온실 탭에 점이 찍힌다. */
    const val GREENHOUSE_SEEN = "greenhouse.seen"

    /** 손패를 이름만 적은 칩으로 작게 보는지. "true" 또는 없음. */
    const val HAND_COMPACT = "hand.compact"

    /** 칠판의 식을 예쁜 표기(지수는 올리고 문자 사이의 곱은 붙여 적기)로 보는지. "true" 또는 없음. */
    const val MATH_PRETTY = "math.pretty"

    /**
     * 택틱 단추 아래의 짧은 풀이("같으면 끝")를 보일지. "on"(늘 보기), "off"(안 보기), 없음(저절로: 덧셈 월드 보스를 깨기 전까지만).
     * 설정 탭에서 스위치를 한 번이라도 바꾸면 "on" 이나 "off" 로 남는다.
     */
    const val TACTIC_NOTES = "tactic.notes"

    /**
     * 정원이 열린 모습을 이미 보여 준 월드의 id, 쉼표로 이은 것. 앱을 새로 켰을 때(업데이트 뒤 포함) 그 사이에 열린 월드의
     * 가지 자라는 연출을 한 번 보여 주는 데 쓴다. 없으면 한 판이라도 깬 월드를 본 것으로 친다.
     */
    const val GARDEN_OPENED = "garden.opened"

    /** 정원에서 지금 보고 있는 나무의 id(`nat`, `algebra`). 없으면 자연수 나무. */
    const val GARDEN_TREE = "garden.tree"

    /** 정원 지도가 "열렸다"고 이미 알린 나무의 id, 쉼표로 이은 것. 새 나무가 열리면 지도가 한 번 저절로 뜬다. 없으면 자연수 나무만 본 것으로 친다. */
    const val GARDEN_TREES_SEEN = "garden.treesSeen"

    /** 덧셈 6 에 들어올 때의 "누르고 있으면 괄호가 보인다"는 안내를 봤는지. "true" 또는 없음. */
    const val BRACKETS_SEEN = "brackets.seen"

    /** 제한 모드가 켜져 있는지. "true" 또는 없음. */
    const val RESTRICTED_MODE = "mode.restricted"

    /** 제한 모드를 처음 켤 때의 설명을 봤는지. "true" 또는 없음. */
    const val RESTRICTED_INTRO_SEEN = "mode.restricted.introSeen"

    /** 제한 모드에서 "힌트를 보면 이 판의 ◆ 를 받지 못한다"는 안내를 봤는지. "true" 또는 없음. */
    const val RESTRICTED_HINT_COST_SEEN = "mode.restricted.hintCostSeen"

    /** 개발자 메뉴: 켜면 모든 스테이지를 열어 둔다. "true" 또는 없음. */
    const val DEV_UNLOCK_ALL = "dev.unlockAll"

    /** 배경음악을 껐는지. "true" 또는 없음(켜짐). */
    const val MUSIC_OFF = "audio.musicOff"

    /** 증명 화면에서 틀 곡(앱의 `MusicChoice.key`): 없음(자동), "calm"(보스 판에서도 차분한 곡), 곡 이름(그 곡만). */
    const val MUSIC_CHOICE = "audio.musicChoice"

    /** 화면 테마(앱의 `ThemeChoice.key`): 없음(기기의 다크 모드를 따름), "light", "dark". */
    const val THEME = "display.theme"

    /** 효과음을 껐는지. "true" 또는 없음(켜짐). */
    const val SOUND_OFF = "audio.soundOff"

    /** Play 의 리뷰 창을 청한 횟수와 마지막으로 청한 때(밀리초). 너무 자주 청하지 않는 데 쓴다. */
    const val REVIEW_ASKS = "review.asks"
    const val REVIEW_LAST_ASKED = "review.lastAskedAt"
}

/** 문자열 목록을 한 칸에 넣을 때의 모양(JSON 배열). 증명 스크립트와 고정 카드 목록에 쓴다. */
object StringListCodec {
    private val serializer = ListSerializer(String.serializer())

    fun encode(items: List<String>): String = Json.encodeToString(serializer, items)

    /** 읽지 못하면 빈 목록. 저장 데이터 한 칸이 깨져도 앱이 죽지 않게 한다. */
    fun decode(text: String?): List<String> = if (text.isNullOrBlank()) emptyList() else try {
        Json.decodeFromString(serializer, text)
    } catch (_: Exception) {
        emptyList()
    }
}

/** [CardFace] 를 저장소의 한 칸(JSON)으로 바꾼다. */
object CardFaceCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(face: CardFace): String = json.encodeToString(CardFace.serializer(), face)

    /** 읽지 못하면 null. 부르는 쪽이 식만으로 만든 기본 모습을 쓴다. */
    fun decode(text: String?): CardFace? = if (text.isNullOrBlank()) null else try {
        json.decodeFromString(CardFace.serializer(), text)
    } catch (_: Exception) {
        null
    }
}

/**
 * 진행 기록을 두는 곳. 실제 구현은 `:core:data` 의 Room 이고, 테스트와 미리보기는 [InMemoryProgressStore] 를 쓴다.
 */
interface ProgressStore {
    suspend fun records(): List<StageRecord>

    /** 클리어 한 판을 남긴다. 이미 기록이 있으면 [StageRecord.mergedWith] 로 합친다. 남은 기록을 돌려준다. */
    suspend fun recordClear(run: StageRecord): StageRecord

    suspend fun draft(stageId: StageId): Draft?

    /** 풀던 스테이지들, 최근에 둔 것이 앞. */
    suspend fun drafts(): List<Draft>

    suspend fun saveDraft(draft: Draft)

    suspend fun clearDraft(stageId: StageId)

    /** 만든 순서대로. 뒤의 정리가 앞의 정리를 쓸 수 있으므로 순서가 중요하다. */
    suspend fun customTheorems(): List<CustomTheorem>

    /** 새로 넣거나(id 0) 고친다. 번호가 붙은 것을 돌려준다. */
    suspend fun saveCustomTheorem(theorem: CustomTheorem): CustomTheorem

    suspend fun deleteCustomTheorem(id: Long)

    /** 「정돈」에 장착한 카드, 슬롯 순서대로. */
    suspend fun loadout(): List<CardId>

    suspend fun setLoadout(cards: List<CardId>)

    suspend fun setting(name: String): String?

    /** [value] 가 null 이면 지운다. */
    suspend fun putSetting(name: String, value: String?)
}

/** 메모리에만 두는 [ProgressStore]. 앱을 끄면 사라진다. */
class InMemoryProgressStore : ProgressStore {
    private val lock = Any()
    private val records = LinkedHashMap<StageId, StageRecord>()
    private val drafts = LinkedHashMap<StageId, Draft>()
    private val theorems = ArrayList<CustomTheorem>()
    private var loadout: List<CardId> = emptyList()
    private val settings = HashMap<String, String>()
    private var nextId = 1L

    override suspend fun records(): List<StageRecord> = synchronized(lock) { records.values.toList() }

    override suspend fun recordClear(run: StageRecord): StageRecord = synchronized(lock) {
        val merged = records[run.stageId]?.mergedWith(run) ?: run
        records[run.stageId] = merged
        merged
    }

    override suspend fun draft(stageId: StageId): Draft? = synchronized(lock) { drafts[stageId] }

    override suspend fun drafts(): List<Draft> = synchronized(lock) { drafts.values.sortedByDescending { it.updatedAt } }

    override suspend fun saveDraft(draft: Draft): Unit = synchronized(lock) { drafts[draft.stageId] = draft }

    override suspend fun clearDraft(stageId: StageId): Unit = synchronized(lock) { drafts.remove(stageId) }

    override suspend fun customTheorems(): List<CustomTheorem> = synchronized(lock) { theorems.toList() }

    override suspend fun saveCustomTheorem(theorem: CustomTheorem): CustomTheorem = synchronized(lock) {
        if (theorem.id == 0L) {
            theorem.copy(id = nextId++).also { theorems.add(it) }
        } else {
            val at = theorems.indexOfFirst { it.id == theorem.id }
            if (at >= 0) theorems[at] = theorem else theorems.add(theorem)
            theorem
        }
    }

    override suspend fun deleteCustomTheorem(id: Long): Unit = synchronized(lock) { theorems.removeAll { it.id == id } }

    override suspend fun loadout(): List<CardId> = synchronized(lock) { loadout }

    override suspend fun setLoadout(cards: List<CardId>): Unit = synchronized(lock) { loadout = cards.toList() }

    override suspend fun setting(name: String): String? = synchronized(lock) { settings[name] }

    override suspend fun putSetting(name: String, value: String?): Unit = synchronized(lock) {
        if (value == null) settings.remove(name) else settings[name] = value
    }
}

/** [CustomTheorem.namespace]. 식 앞의 묶음(`∀ (…) (…), `)만 본다. */
fun namespaceOfStatement(statement: String): String {
    val head = Regex("^∀ ((?:\\([^()]*\\) ?)+), ").find(statement.trim())?.groupValues?.get(1) ?: return "MyNat"
    return when {
        "Grp.G" in head -> "Grp"
        "Rng.R" in head -> "Rng"
        "Sets." in head -> "Sets"
        Regex(": Prop\\)").containsMatchIn(head) -> "Logic"
        else -> "MyNat"
    }
}
