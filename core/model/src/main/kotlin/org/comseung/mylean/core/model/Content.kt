package org.comseung.mylean.core.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 카드 id. 정리 카드는 Lean 상수의 전체 이름(`MyNat.add_zero`), 택틱 카드는 택틱 이름(`rw`)이다. */
typealias CardId = String

/**
 * 스테이지 id. `add.1`, 도전 스테이지는 `add.c1` 꼴이다. 저장된 기록의 열쇠라서 한 번 정하면 바꾸지 않는다.
 * 순서와 화면 번호는 id 가 아니라 월드의 `stages` 목록에서 나온다([stageNumbers]).
 */
typealias StageId = String

/** 월드 id. `seed`, `add` 등. */
typealias WorldId = String

/** 나무 id. `nat`, `algebra`. */
typealias TreeId = String

/**
 * 변수 선언의 형: 판에 나오는 수의 종류. 목표의 `a : MyNat`, `a : G` 는 식이 아니라 "a 는 수"라는 선언이다.
 * 자연수 나무는 `MyNat`, 대수 나무의 군 월드는 `G`(군의 원소)다. 논리 나무의 집합 월드는 `U`(전체 집합의 원소)다.
 * 선형대수 나무의 벡터는 `V` 다.
 * 월드를 더해 새 수가 생기면 여기에 더한다.
 */
val NUMBER_TYPES: Set<String> = setOf("MyNat", "G", "R", "U", "V", "Ev")

/** 집합 월드의 집합 선언 `A : Set U`. 수가 아니라 글자의 선언이다([isDeclaredType]). */
const val SET_TYPE: String = "Set U"

/** [type] 이 식이 아니라 수의 종류인지([NUMBER_TYPES]). */
fun isNumberType(type: String): Boolean = type in NUMBER_TYPES

/**
 * [type] 이 가정이 아니라 글자의 선언인지: 수(`a : MyNat`)이거나 명제 문자(`P : Prop`, 논리 나무)이거나 집합(`A : Set U`).
 * 선언은 손패의 가정 카드가 아니고, 명제 문자는 `induction` 이나 `cases` 로 고를 수도 없다.
 */
fun isDeclaredType(type: String): Boolean = isNumberType(type) || type == "Prop" || type == SET_TYPE

/**
 * 화면의 글자들([letters]) 사이에서 [type] 이 수의 종류인지. 논리 나무의 명제 문자 `R` 은 환의 수 `R` 과 글자가 같아서,
 * `R` 이 화면의 글자이면 `h2 : R` 은 선언이 아니라 "R 이 참"이라는 가정이다.
 */
fun isNumberType(type: String, letters: Collection<String>): Boolean = isNumberType(type) && type !in letters

/** 화면의 글자들([letters]) 사이에서 [type] 이 글자의 선언인지([isDeclaredType]). */
fun isDeclaredType(type: String, letters: Collection<String>): Boolean = type == "Prop" || type == SET_TYPE || isNumberType(type, letters)

/**
 * `worlds.json` 전체. Lean 의 `lake exe export-content` 가 만들고 앱은 읽기만 한다.
 * 모양은 protocol/WORLDS.md 에 고정되어 있다. 모든 필드는 생략 없이 항상 들어 있다.
 */
@Serializable
data class Worlds(
    /** 이 파일 모양의 버전. 지금은 1. */
    val schema: Int,
    /** 콘텐츠 해시. `.olean` 묶음과 같은 값이어야 앱이 시작한다. */
    val contentVersion: String,
    /** 콘텐츠를 만든 Lean 버전. */
    val lean: String,
    /** 정원의 나무(수학의 분야), 지도에 서는 순서대로. 월드는 [World.tree] 로 제 나무를 가리킨다. */
    val trees: List<Tree> = listOf(Tree(Tree.NAT, "")),
    val worlds: List<World>,
    val stages: List<Stage>,
    val cards: List<Card>,
) {
    /** [world] 가 걸린 나무의 id. 콘텐츠에 없는 월드는 자연수 나무로 본다. */
    fun treeOf(world: WorldId): TreeId = worlds.firstOrNull { it.id == world }?.tree ?: Tree.NAT

    /** [stage] 가 걸린 나무의 id. */
    fun treeOf(stage: Stage): TreeId = treeOf(stage.world)

    /** [tree] 가 손패를 쌓는 나무([Tree.hand]). 손패가 따로 있는 나무는 자기 자신이다. */
    fun handOf(tree: TreeId): TreeId = trees.firstOrNull { it.id == tree }?.hand?.ifEmpty { tree } ?: tree

    /** [stage] 의 손패가 쌓이는 나무. 자연수의 판인지는 이것으로 묻는다(소수 나무의 판도 자연수의 판이다). */
    fun handOf(stage: Stage): TreeId = handOf(treeOf(stage))

    /**
     * 나무마다 그 판들에 나오는 글자의 종류(`R`, `V`, `Ev`, `R → R`). 판 머리의 선언에서 모은다.
     * 가정(`h : a = b`)은 종류가 아니라서 뺀다: 대문자로 시작하는 낱말이거나 그런 낱말을 화살표로 이은 것만 센다.
     */
    private val kindsByTree: Map<TreeId, Set<String>> by lazy {
        val out = HashMap<TreeId, MutableSet<String>>()
        for (stage in stages) {
            val kinds = out.getOrPut(treeOf(stage)) { HashSet() }
            for (hyp in stage.goal.hyps) if (hyp.type == SET_TYPE || KIND.matches(hyp.type)) kinds.add(hyp.type)
        }
        out
    }

    /**
     * 나무 [tree] 의 판에 나무 [from] 에서 얻은 카드가 드는지. 손패를 함께 쓰는 나무들([handOf]) 사이에서 묻는다.
     *
     * 제 나무의 카드와, 손패를 빌려 온 나무의 카드(선형대수 판의 환 카드)는 든다. 그 밖의 나무의 카드는 그 나무의 판에 나오는
     * 글자의 종류가 이 나무의 판에도 다 나올 때만 든다. 소수 나무의 카드는 자연수 판에 들고(둘 다 자연수뿐이다),
     * 미적분과 실수는 서로의 카드가 든다(둘 다 수와 함수다). 벡터나 사건에 대한 카드는 환과 체의 판에 들지 않는다:
     * 거기에는 벡터도 사건도 없어서 쓸 곳이 없고, `a * 0 = 0`(`smul_zero`) 같은 카드는 환의 카드와 모양까지 같아 헷갈린다.
     */
    fun handSees(tree: TreeId, from: TreeId): Boolean =
        from == tree || from == handOf(tree) ||
            handOf(from) == handOf(tree) && kindsByTree[tree].orEmpty().containsAll(kindsByTree[from].orEmpty())

    /** [tree] 의 월드, 목록 순서대로. */
    fun worldsOf(tree: TreeId): List<World> = worlds.filter { it.tree == tree }

    companion object {
        const val SCHEMA = 1

        /** 글자의 종류로 치는 선언: `R`, `Ev`, `R → R`. */
        private val KIND = Regex("[A-Z][A-Za-z]*( → [A-Z][A-Za-z]*)*")

        private val json = Json { encodeDefaults = true }

        fun decode(text: String): Worlds = json.decodeFromString(serializer(), text)

        /** 기준형(키 사전순, 공백 없음)으로 쓴다. */
        fun encode(worlds: Worlds): String =
            CanonicalJson.write(json.encodeToJsonElement(serializer(), worlds))
    }
}

/**
 * 화면에 보이는 스테이지 번호. id 가 아니라 월드 안의 자리로 매긴다.
 * 본줄기(보스 포함)는 1, 2, …, 도전 스테이지는 c1, c2, … 이다.
 *
 * 스테이지를 중간에 끼워 넣으면 뒤의 번호는 저절로 밀리고, id 와 저장된 기록은 그대로다.
 * 그래서 id 의 숫자(`add.4`)를 잘라 화면에 쓰면 안 된다(docs/CONTENT.md).
 */
fun Worlds.stageNumbers(): Map<StageId, String> {
    val kinds = stages.associate { it.id to it.kind }
    val out = HashMap<StageId, String>()
    for (world in worlds) {
        var main = 0
        var challenge = 0
        for (id in world.stages) {
            out[id] = if (kinds[id] == StageKind.CHALLENGE) "c${++challenge}" else (++main).toString()
        }
    }
    return out
}

/** [stageNumbers] 의 한 칸. 콘텐츠에 없는 id 면 id 의 뒷부분을 그대로 쓴다. */
fun Worlds.stageNumber(id: StageId): String = stageNumbers()[id] ?: id.substringAfter('.')

/**
 * 스테이지 하나의 검사 버전. 클리어 기록([org.comseung.mylean.core.model.progress.StageRecord.contentVersion])에
 * 이 값을 적고, 카드 뒷면은 지금 값과 다를 때만 "다시 확인하지 못했다"고 알린다.
 *
 * 증명이 그대로 통하는지에 영향을 주는 것만 넣는다: Lean 버전, 정리와 그 명제, 허용 택틱,
 * 손패 카드와 그 명제, 「정돈」 잠금. 이름·힌트·카드 설명 같은 문구(번역 포함)를 고치거나
 * 다른 스테이지를 더하고 빼도 값은 그대로다. 전체 [Worlds.contentVersion] 은 그런 것에도 바뀌므로
 * 기록의 낡음을 가리는 데 쓰지 않는다.
 *
 * 게임 규칙(Garden/Game.lean 의 택틱 정의)을 바꾸면 이 값에 드러나지 않으니 [STAGE_RULES_REVISION] 을 올린다.
 */
fun Worlds.stageVersion(stage: Stage): String = stageVersion(stage, STAGE_RULES_REVISION)

/** [rules] 번째 게임 규칙에서의 스테이지 버전. 옛 규칙의 값은 테스트가 [LegacyVersions] 의 표를 확인할 때만 쓴다. */
internal fun Worlds.stageVersion(stage: Stage, rules: Int): String {
    val cardText = cards.associate { it.id to it.statement }
    val parts = buildList {
        add("rules=$rules")
        add("lean=$lean")
        add("theorem=${stage.theorem}")
        add("statement=${stage.statement}")
        add("tactics=${stage.tactics.joinToString(",")}")
        add("tidyLocked=${stage.tidyLocked}")
        for (id in stage.cards) add("card=$id:${cardText[id].orEmpty()}")
    }
    return fnv1a64Hex(parts.joinToString("\n"))
}

/**
 * 게임 규칙을 바꿔 예전 증명이 통하지 않을 수 있을 때 올린다([stageVersion]).
 *
 * - 2: 가정을 바꿔 쓰는 `rw … at h` 가 따로 받는 택틱 카드(`at`, 함의 숲 2)가 되었다.
 *   그 전의 판에서 `rw [add_succ] at ih` 로 깬 증명은 이제 서버가 받지 않는다.
 */
/** 힌트를 봐도 별을 받는 월드(입문). 처음 켠 사람이 힌트를 겁내지 않게 한다. */
const val HINT_FREE_WORLD: WorldId = "intro"

/** 이 판에서는 힌트를 봐도 별을 받는지. */
val Stage.hintFree: Boolean get() = world == HINT_FREE_WORLD

const val STAGE_RULES_REVISION = 2

/**
 * [record] 의 증명이 지금 콘텐츠로 검사된 것인지. 스테이지별 버전을 쓰기 전에 남은 기록은
 * 전체 [Worlds.contentVersion] 을 적어 두었으므로 그 값이 지금과 같아도 최신으로 본다.
 * 그 값이 옛 콘텐츠의 것이면 그때 이 스테이지의 버전([LegacyVersions])이 지금과 같은지로 가린다.
 * 출시한 버전에서 남긴 기록은, 그 뒤로 손패에 카드가 늘기만 한 스테이지면 최신으로 본다([ReleasedVersions]).
 * 손패에서 카드가 빠진 스테이지(앞쪽 월드로 옮긴 판)는 그 증명 [script] 가 빠진 카드를 쓰지 않았을 때만 최신이다.
 */
fun Worlds.isCurrent(stage: Stage, recordVersion: String, script: List<String>? = null): Boolean {
    val now = stageVersion(stage)
    return recordVersion == now || recordVersion == contentVersion ||
        LegacyVersions.stageVersion(recordVersion, stage.id) == now ||
        ReleasedVersions.stillValid(stage.id, recordVersion, script)
}

private fun fnv1a64Hex(text: String): String {
    var h = -0x340d631b7bdddcdbL // 14695981039346656037
    for (b in text.encodeToByteArray()) {
        h = h xor (b.toLong() and 0xff)
        h *= 0x100000001b3L
    }
    return h.toULong().toString(16).padStart(16, '0')
}

/**
 * 정원의 나무 한 그루: 수학의 분야 하나(자연수, 대수). 손패는 나무 안에서만 쌓인다:
 * 판에는 그 판이 걸린 나무의 카드만 든다. 택틱은 배운 것이라 나무를 건너가도 쓴다.
 * 나무는 그 월드 가운데 하나가 열리면 열린다.
 */
@Serializable
data class Tree(
    val id: TreeId,
    val name: String,
    /**
     * 손패를 함께 쓰는 나무의 id. 비어 있으면 제 손패가 따로 있다. 소수 나무(`prime`)는 자연수에 대한 나무라서
     * `nat` 이다: 자연수 나무의 카드가 소수 나무의 판에 들고, 소수 나무에서 얻은 카드도 자연수 나무의 판에 든다.
     */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val hand: TreeId = "",
) {
    companion object {
        /** 처음부터 있는 나무. `tree` 가 적히지 않은 월드는 여기에 걸린다. */
        const val NAT: TreeId = "nat"
    }
}

@Serializable
data class World(
    val id: WorldId,
    val name: String,
    /** 이 월드가 걸린 나무([Tree.id]). */
    val tree: TreeId = Tree.NAT,
    /**
     * 표 월드(자연수+, `docs/NAT-PLUS-DESIGN.md`): 판을 차례로 걷지 않고 표에서 골라 푼다. 월드가 열리면 모든 판이 열려 있고,
     * 판은 도전 판뿐이며 카드도 월드도 주지 않는다. 정원 지도에서는 제 나무의 등불이 아니라 따로 선 자리로 보인다.
     */
    val board: Boolean = false,
    /** 이 스테이지들(앞 월드의 보스)을 모두 깨야 열린다. 비어 있으면 처음부터 열려 있다. */
    val requires: List<StageId>,
    /** 이 월드에서 받는 씨앗 카드. 스테이지들의 `given.cards` 를 모은 것이다. */
    val seedCards: List<CardId>,
    /** 진행 순서대로. 도전 스테이지는 맨 뒤에 온다. */
    val stages: List<StageId>,
)

@Serializable
enum class StageKind {
    @SerialName("theorem") THEOREM,
    @SerialName("practice") PRACTICE,
    @SerialName("boss") BOSS,
    @SerialName("challenge") CHALLENGE,
}

@Serializable
data class Stage(
    val id: StageId,
    val world: WorldId,
    val name: String,
    val kind: StageKind,
    /** 이 스테이지가 증명하는 Lean 정리의 전체 이름. `openLevel` 의 `theorem` 으로 보낸다. */
    val theorem: String,
    /** `∀ (n : MyNat), 0 + n = n` 꼴의 전체 명제. */
    val statement: String,
    /** 변수와 가정을 꺼낸 뒤의 첫 목표. 미리보기에 쓴다. `openLevel` 응답의 첫 목표와 같다. */
    val goal: StageGoal,
    /** 새로 배우는 것 한 줄. 없으면 빈 문자열. */
    val teaches: String,
    /**
     * 기준 수. 모범 풀이의 줄 수와 같다. 판에서 주는 카드와 택틱만으로 센 값이고(온실 정리는 넣지 않는다),
     * "이만큼으로도 풀 수 있다"는 도전 표시로만 보인다. 별과는 상관없다.
     */
    val par: Int,
    /** 도전 스테이지의 난이도, 1에서 3. 화면에 ✦ 를 그만큼 그린다. 도전이 아닌 스테이지는 0. */
    val difficulty: Int = 0,
    /** 힌트 3단계. */
    val hints: List<String>,
    /** 이 스테이지에서 허용하는 택틱. */
    val tactics: List<String>,
    /** 본줄기를 순서대로 깼을 때 쓸 수 있는 카드(Lean 쪽 검사에 쓴 값, 참고용). 실제 손패는 앱이 계산한다. */
    val cards: List<CardId>,
    /** 켜져 있으면 「정돈」을 쓸 수 없다. */
    val tidyLocked: Boolean,
    /** 모범 풀이. 앱이 보내는 택틱 문자열 그대로 한 줄에 한 수. */
    val solution: List<String>,
    /** 스테이지에 들어갈 때 미리 받는 것. */
    val given: Given,
    /** 클리어한 뒤 받는 것. */
    val reward: Reward,
)

@Serializable
data class StageGoal(
    val hyps: List<StageHyp>,
    val target: String,
)

@Serializable
data class StageHyp(
    val name: String,
    val type: String,
)

@Serializable
data class Given(
    val cards: List<CardId>,
    val tactics: List<String>,
)

@Serializable
data class Reward(
    val cards: List<CardId>,
    /** 클리어 뒤의 「정돈」 슬롯 수. 바뀌지 않으면 0. */
    val tidySlots: Int,
    /** 이 스테이지를 깨면 열리는 월드. */
    val worlds: List<WorldId>,
)

@Serializable
enum class CardKind {
    /**
     * 규칙 카드: 증명하지 않고 받는 정의(숫자의 뜻 `one_eq_succ_zero`, 덧셈의 뜻 `add_zero`).
     * 파일에는 예전 이름 그대로 `seed` 로 쓴다. 화면에는 "규칙"으로 보인다.
     */
    @SerialName("seed") SEED,
    @SerialName("theorem") THEOREM,
    @SerialName("tactic") TACTIC,
    @SerialName("tidy") TIDY,
    @SerialName("custom") CUSTOM,
}

@Serializable
data class Card(
    val id: CardId,
    /** 화면에 보이는 이름. */
    val name: String,
    val kind: CardKind,
    /** 카드에 적힌 식. 택틱 카드와 「정돈」은 빈 문자열. */
    val statement: String,
    /** `rw` 에 넣을 수 있는 등식인지. */
    val rewritable: Boolean,
    /**
     * 이 카드가 다루는 연산([CardOp.id]). 손패는 카드를 받은 월드가 아니라 이것으로 묶는다.
     * 택틱 카드와 「정돈」은 빈 문자열이다. 내 정리는 온실에서 정한 카테고리다.
     */
    val op: String = "",
    /** 카드 사전의 쉬운 설명. 규칙 카드가 처음 나올 때와 택틱 카드를 길게 눌렀을 때도 이 글을 보여 준다. */
    val about: String = "",
    /** 카드 사전의 예시 한 개. Lean 이 검사한 것이다. 내 정리(`custom`)는 빈 예시다. */
    val example: CardExample = CardExample(),
    /** `have` 로 쓸 때 조립대가 그리는 칸. 서버가 카드의 식에서 읽어 적는다. 택틱 카드와 「정돈」은 빈 칸이다. */
    val slots: CardSlots = CardSlots(),
) {
    /**
     * 손패에 들어가 조립대에 올릴 수 있는 카드인지: 식이 적힌 규칙 카드와 정리 카드.
     * 등식은 `rw` 에, 화살표와 ≠ 카드(`succ_inj`, `zero_ne_succ`)는 `apply`·`exact` 에 쓴다.
     */
    val playable: Boolean get() = kind != CardKind.TACTIC && kind != CardKind.TIDY && statement.isNotEmpty()
}

/**
 * 식 하나가 만드는 카드의 모습: 보이는 식, `rw` 에 쓸 수 있는지, 다루는 연산([CardOp.id]), `have` 의 칸.
 * 콘텐츠의 카드는 `worlds.json` 에 이 값들이 적혀 있고, 온실의 내 정리는 서버가 식을 검사할 때 같은 코드로 만들어 준다.
 */
@Serializable
data class CardFace(
    val statement: String,
    val rewritable: Boolean = true,
    val op: String = "",
    val slots: CardSlots = CardSlots(),
)

/**
 * `have` 의 조립대에 카드를 올렸을 때 생기는 칸.
 * [hyps] 는 가정 칸마다 그 칸이 받는 식(`a ≤ b`)이고, [nums] 는 가정을 다 넣어도 정해지지 않아 손으로 채울 수의 이름이다.
 */
@Serializable
data class CardSlots(
    val hyps: List<String> = emptyList(),
    val nums: List<String> = emptyList(),
)

/**
 * 카드가 다루는 연산. Lean 쪽(`Catalog.cardOp`)이 카드의 식에서 가장 센 기호 하나로 정해 `worlds.json` 에 적는다.
 * `pow_add` 는 거듭제곱, `add_le_add_right` 는 부등식이고, 기호가 없는 수의 규칙(`1 = succ 0`)은 덧셈이다.
 * 대수 나무의 `f` 가 든 카드(`map_one`: `f 1 = 1`)는 곱셈 기호가 없어도 곱셈이다. 대수 나무에는 덧셈이 없다.
 *
 * 순서는 배우는 순서다. [label] 은 탭과 묶음에 적는 이름이다. 그 연산의 카드 이름에 들어 있는 글자(`add_comm`, `mul_one`)를
 * 그대로 써서 어느 언어에서나 같고 번역하지 않는다. 처음에는 기호(+, ×, ^)로 적었는데 작은 탭에서 눈에 잘 들어오지 않았다.
 */
enum class CardOp(val id: String, val label: String) {
    ADD("add", "add"),
    SUB("sub", "sub"),
    MUL("mul", "mul"),
    POW("pow", "pow"),
    /** 역원(`⁻¹`)이 든 카드. 대수 나무의 것이다. */
    INV("inv", "inv"),
    /** 화살표와 ≠: `succ` 에 대한 사실들(`succ_inj`, `zero_ne_succ`). */
    LOGIC("logic", "succ"),
    LE("le", "le"),
    DVD("dvd", "dvd"),
    /** 극한(`Lim f a L`)이나 연속(`Cont f a`)이 든 카드. 실수 나무의 것이다. */
    LIM("lim", "lim");

    companion object {
        fun of(id: String): CardOp? = entries.firstOrNull { it.id == id }

        /**
         * 식에서 연산을 읽는다. Lean 쪽 `Catalog.cardOp` 와 같은 규칙이고, 콘텐츠의 카드가 모두 이 규칙대로인지 테스트가 본다.
         * `worlds.json` 을 거치지 않는 카드(가짜 인벤토리)에 쓴다.
         */
        fun ofStatement(statement: String): CardOp = when {
            "Lim " in statement || "Cont " in statement || "Der " in statement -> LIM
            '∣' in statement -> DVD
            '≤' in statement -> LE
            '^' in statement -> POW
            "⁻¹" in statement -> INV
            '*' in statement || statement.startsWith("f ") || " f " in statement || "(f " in statement -> MUL
            " - " in statement -> SUB
            '+' in statement -> ADD
            statement.any { it in "→≠∧∨¬↔" } -> LOGIC
            // 집합 카드(`A ∩ B ⊆ A`)는 위의 기호가 없어도 논리 카드다. 집합 월드의 손패에 add 탭이 생기지 않는다.
            statement.any { it in "∈⊆∩∪ᶜ" } -> LOGIC
            else -> ADD
        }
    }
}

/**
 * 카드를 한 번 쓴 예: 가정 [hyp] 이 있는 목표 [before] 에 [tactic] 을 두면 [after] 가 된다.
 * [after] 가 비어 있으면 증명이 끝난 것이고, 목표가 여럿이면 ` / ` 로 이어 쓴다.
 */
@Serializable
data class CardExample(
    /** 가정 `h` 의 식. 없으면 빈 문자열. */
    val hyp: String = "",
    val before: String = "",
    val tactic: String = "",
    val after: String = "",
    /** 가정을 바꾸는 수(`rw … at h`, `apply … at h`)의 예에서, 수를 둔 뒤 가정 `h` 의 식. 그 밖에는 빈 문자열. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val hypAfter: String = "",
    /** [hypAfter] 가 말하는 가정의 이름. 수가 가정에 새 이름을 붙일 때만 다르다(`obtain h` 뒤의 `he`). */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val hypAfterName: String = "h",
    /** 가정을 둘 받는 수(`have h3 := le_trans h h2`)의 예에서 둘째 가정 `h2` 의 식. 그 밖에는 빈 문자열. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val hyp2: String = "",
    /** 가정을 셋 받는 수(`have h4 := lim_add h h2 h3`)의 예에서 셋째 가정 `h3` 의 식. 그 밖에는 빈 문자열. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val hyp3: String = "",
) {
    val isEmpty: Boolean get() = before.isEmpty()
}
