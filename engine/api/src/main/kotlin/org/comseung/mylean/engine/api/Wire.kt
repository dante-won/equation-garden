package org.comseung.mylean.engine.api

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.CardSlots

/*
 * Kotlin–Lean 프로토콜 v1 의 줄 하나하나에 대응하는 DTO.
 * 모양은 protocol/PROTOCOL.md 에 고정되어 있고, protocol/golden 의 모든 줄이
 * 이 DTO 로 읽힌 뒤 같은 문자열로 다시 써지는지 테스트가 확인한다.
 *
 * 선택 필드는 null 을 기본값으로 두고, null 이면 JSON 에 쓰지 않는다.
 */

// ───────────── 요청 ─────────────

/** 요청 한 줄. JSON 의 `cmd` 가 종류를 가른다. */
@Serializable
sealed interface Request {
    /** 응답이 그대로 돌려주는 번호. */
    val id: Long
}

/** 게임 요청 ①. 콘텐츠 버전을 맞추고 저장된 커스텀 정리를 순서대로 다시 등록한다. */
@Serializable
@SerialName("start")
data class StartRequest(
    override val id: Long,
    val contentVersion: String,
    val customTheorems: List<TheoremSource>,
) : Request

/** 커스텀 정리 하나. `script` 는 택틱을 한 줄에 한 수씩. */
@Serializable
data class TheoremSource(
    /** Lean 이름. 예: `Garden.Custom.«내_덧셈_마법»` */
    val name: String,
    val statement: String,
    val script: List<String>,
)

/**
 * 게임 요청 ②. 증명을 시작한다. `theorem`(환경에 있는 정리 이름)과 `statement`(식 문자열) 중 하나를 준다.
 * `cards`, `tactics`, `tidy` 를 주면 서버가 그 범위로 규칙을 검사하고, 주지 않으면 검사하지 않는다.
 */
@Serializable
@SerialName("openLevel")
data class OpenLevelRequest(
    override val id: Long,
    val theorem: String? = null,
    val statement: String? = null,
    /** 보유 카드. */
    val cards: List<CardId>? = null,
    /** 허용 택틱. */
    val tactics: List<String>? = null,
    /** 「정돈」에 장착한 카드. 비어 있으면 `simp only` 가 잠긴다. */
    val tidy: List<CardId>? = null,
) : Request

/**
 * 게임 요청 ③. `stateId` 의 첫 목표에 택틱 한 줄을 실행한다. `stateId` 의 상태는 바뀌지 않는다.
 * `preview` 가 true 면 미리보기다: 서버는 새 상태를 두지 않고 남을 목표만 돌려준다([PreviewResponse]).
 */
@Serializable
@SerialName("runTactic")
data class RunTacticRequest(
    override val id: Long,
    val stateId: Long,
    val tactic: String,
    val preview: Boolean? = null,
) : Request

/**
 * 게임 요청 ④. `stateId` 의 `goal` 번째 목표(0부터)에 지금 `rw` 로 맞는 카드와 둘 수 있는 가정 수를 묻는다.
 * [all] 을 켜면 `moves` 에 `rfl`, 목표와 가정의 `rw`(양방향), `induction` 까지 담긴다(레벨 점검 도구가 쓴다).
 */
@Serializable
@SerialName("applicableCards")
data class ApplicableCardsRequest(
    override val id: Long,
    val stateId: Long,
    val goal: Int,
    val all: Boolean = false,
) : Request

/** 게임 요청 ⑤. 커스텀 정리로 선언할 식을 검사한다. */
@Serializable
@SerialName("checkStatement")
data class CheckStatementRequest(
    override val id: Long,
    val statement: String,
    /** 플레이어가 적은 이름(이름공간 없이). 주면 이름도 함께 검사한다. */
    val name: String? = null,
) : Request

/** 게임 요청 ⑥. 증명이 끝난 커스텀 정리를 환경에 넣는다. */
@Serializable
@SerialName("registerTheorem")
data class RegisterTheoremRequest(
    override val id: Long,
    val name: String,
    val statement: String,
    val script: List<String>,
    /**
     * 증명을 만들던 때의 규칙. `openLevel` 의 것과 같은 뜻이고, 주면 서버가 그 규칙으로 다시 둔다.
     * 주지 않으면 콘텐츠의 카드 전부를 허용한다(`start` 의 재등록과 같다).
     */
    val cards: List<CardId>? = null,
    val tactics: List<String>? = null,
    val tidy: List<CardId>? = null,
) : Request

/** 상태를 버린다. `stateIds` 가 없으면 전부 버린다. */
@Serializable
@SerialName("release")
data class ReleaseRequest(
    override val id: Long,
    val stateIds: List<Long>? = null,
) : Request

@Serializable
@SerialName("ping")
data class PingRequest(override val id: Long) : Request

@Serializable
@SerialName("stats")
data class StatsRequest(override val id: Long) : Request

@Serializable
@SerialName("shutdown")
data class ShutdownRequest(override val id: Long) : Request

// ───────────── 응답 ─────────────

/** 응답 한 줄. 어떤 모양인지는 요청의 종류와 `ok` 가 정한다. */
sealed interface Response {
    /** 요청의 `id`. 요청을 JSON 으로 읽지 못했을 때만 null 이다. */
    val id: Long?
    val ok: Boolean
    /** 서버 안에서 걸린 시간(마이크로초). */
    val us: Long
}

/** `ok:false`. 모든 요청의 실패가 이 모양이다. */
@Serializable
data class ErrorResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val error: EngineError,
    override val us: Long,
) : Response

@Serializable
data class EngineError(
    val kind: ErrorKind,
    /** Lean 원문. 화면에서는 펼쳤을 때만 보인다. */
    val message: String,
    /** 문제가 시작된 곳. 보낸 문자열에서 0부터 센 글자(코드포인트) 위치. */
    val pos: Int? = null,
    /** 문제가 된 카드나 택틱의 이름. `card_not_owned`, `tactic_locked`, `unknown_name` 에서 온다. */
    val name: String? = null,
)

/** 오류의 종류. 모르는 값은 [OTHER] 로 읽는다. */
@Serializable(with = ErrorKindSerializer::class)
enum class ErrorKind(val wire: String) {
    PARSE("parse"),
    UNKNOWN_NAME("unknown_name"),
    CARD_NOT_OWNED("card_not_owned"),
    TACTIC_LOCKED("tactic_locked"),
    /** `use` 의 값에 수가 아닌 것(카드, 가정, `by`, `_`)이나 칩에 없는 연산을 썼다. */
    VALUE_INVALID("value_invalid"),

    /** 수가 정해지지 않은 채 남는 수(`rw [← mul_zero]`). 카드에 수를 적어야 둘 수 있다. */
    VALUE_NEEDED("value_needed"),
    REWRITE_NO_MATCH("rewrite_no_match"),

    /** `exact`, `apply` 에 넣은 가정이나 카드의 모양이 맞지 않는다. */
    MISMATCH("mismatch"),

    /** 내 정리의 이름이 이미 있거나 게임의 카드 이름과 겹친다. */
    NAME_TAKEN("name_taken"),

    /** 내 정리의 이름으로 쓸 수 없는 글자열이다(너무 짧음, 빈칸, 기호, Lean 의 예약어). */
    NAME_INVALID("name_invalid"),
    TIMEOUT("timeout"),
    OTHER("other"),
}

object ErrorKindSerializer : KSerializer<ErrorKind> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ErrorKind", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ErrorKind) = encoder.encodeString(value.wire)

    override fun deserialize(decoder: Decoder): ErrorKind {
        val wire = decoder.decodeString()
        return ErrorKind.entries.firstOrNull { it.wire == wire } ?: ErrorKind.OTHER
    }
}

/** `start` 의 성공 응답. */
@Serializable
data class StartResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val lean: String,
    /** 서버가 말하는 프로토콜 버전. */
    val protocol: Int,
    val contentVersion: String,
    /** 다시 등록하지 못한 커스텀 정리. */
    val failedTheorems: List<FailedTheorem>,
    override val us: Long,
) : Response

@Serializable
data class FailedTheorem(
    val name: String,
    val error: EngineError,
)

/** `openLevel` 과 `runTactic` 의 성공 응답: 새 증명 상태. */
@Serializable
data class StateResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val stateId: Long,
    /** 남은 목표. 택틱은 첫 목표에 적용된다. */
    val goals: List<Goal>,
    /** 목표가 하나도 남지 않았는지. */
    val done: Boolean,
    /** `done` 일 때만 온다. 커널이 증명을 받아들였는지. */
    val proofOk: Boolean? = null,
    /** `proofOk:false` 일 때의 이유. */
    val proofError: String? = null,
    /** `proofOk:true` 일 때 증명에 쓰인 상수. */
    val uses: List<String>? = null,
    override val us: Long,
) : Response

/**
 * `runTactic` 에 `preview:true` 를 줬을 때의 성공 응답: 그 줄을 두면 남을 목표.
 * 서버는 아무것도 두지 않으므로 `stateId` 가 없고, 다 닫혀도 커널 검사 결과가 없다.
 */
@Serializable
data class PreviewResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val goals: List<Goal>,
    val done: Boolean,
    override val us: Long,
) : Response

@Serializable
data class Goal(
    /** 갈래 이름(`zero`, `succ`). 없으면 빈 문자열. */
    @SerialName("case") val case: String,
    val hyps: List<Hyp>,
    /** 보기 좋게 쓴 목표 식. */
    val target: String,
    /** 목표 식의 트리. 서버가 4단계부터 낸다. */
    val tree: ExprNode? = null,
    /** 목표가 "어떤 수가 있다" 꼴이고 `use` 카드를 쓸 수 있을 때만 온다. */
    val witness: Witness? = null,
    /** `have` 를 쓸 수 있는 판에서만 온다: 카드의 수 칸에 넣을 칩. */
    val chips: Chips? = null,
    /** `set` 을 쓸 수 있는 판에서만 온다: 이름을 붙일 수 있는 식, 앱이 보여 줄 차례대로. */
    @SerialName("set") val names: List<SetChoice>? = null,
)

/**
 * `set` 으로 이름을 붙일 수 있는 식 하나. 무엇이 그런 식인지, 어떤 이름을 붙일지는 서버가 정한다.
 * 앱은 [line] 을 그대로 보내고, [str] 과 같은 글의 마디를 칠판에서 찾아 칠할 뿐이다.
 */
@Serializable
data class SetChoice(
    /** 그 식. 칠판의 트리에서 `str` 이 이것과 같은 마디가 그 식이 선 자리다. */
    val str: String,
    /** 칠판(목표와 가정)에 몇 번 나오는지. */
    val count: Int,
    /** 먼저 보여 줄 것인지: 두 번 넘게 나오고, 그런 더 긴 식 밖에도 서 있는 식. */
    val top: Boolean,
    /** 새 글자의 이름(`c`). */
    val name: String,
    /** 새 가정의 이름(`hc`). 가정은 `str = name` 이다. */
    val hyp: String,
    /** 서버에 보낼 줄: `set c := m + n + m`. */
    val line: String,
)

/** `have` 의 수 칸에 쓰는 칩. [Witness] 의 칩과 같은 출처이고 같은 뜻이다. */
@Serializable
data class Chips(
    val vars: List<String>,
    val nums: List<String>,
    val ops: List<UseOp>,
)

/**
 * `use` 카드가 그릴 것 전부. 앱은 이것을 그대로 그리기만 하고, 식을 따로 읽거나 계산하지 않는다.
 * 무엇이 "있다" 꼴인지(`a ≤ b`, 짝수 …)와 어떤 칩이 있는지는 서버와 콘텐츠가 정한다.
 */
@Serializable
data class Witness(
    /** 내놓을 수가 들어갈 빈칸의 이름. [body] 와 [tree] 안에 이 이름 그대로 나온다(`☐`). */
    @SerialName("var") val blank: String,
    /** 빈칸이 있는 식: `a + ☐ = b`. */
    val body: String,
    /** [body] 의 트리. 빈칸은 `var` 가 [blank] 인 마디다. */
    val tree: ExprNode? = null,
    /** 재료 칩: 값에 쓸 수 있는 화면의 변수. */
    val vars: List<String>,
    /** 재료 칩: 숫자. */
    val nums: List<String>,
    /** 연산 칩. */
    val ops: List<UseOp>,
)

/**
 * 연산 칩 하나. [kind] 는 `infix`(두 값 사이에 놓는다), `prefix`(값 앞에 붙인다), `postfix`(값 뒤에 붙인다, `⁻¹`),
 * `sign`(실수 나무의 `-`: 빈칸에서 누르면 부호 `-a`, 다 찬 값 뒤에서 누르면 뺄셈 `a - b`) 가운데 하나다.
 */
@Serializable
data class UseOp(val text: String, val kind: String) {
    val isPrefix: Boolean get() = kind == PREFIX
    val isPostfix: Boolean get() = kind == POSTFIX
    val isSign: Boolean get() = kind == SIGN

    companion object {
        const val INFIX = "infix"
        const val PREFIX = "prefix"
        const val POSTFIX = "postfix"
        const val SIGN = "sign"
    }
}

@Serializable
data class Hyp(
    val name: String,
    val type: String,
    /** `type` 의 트리. 서버가 4단계부터 낸다. */
    val tree: ExprNode? = null,
)

/**
 * 식 트리의 마디. `op`(연산자나 함수), `var`(변수), `lit`(숫자) 중 하나만 있다.
 * 화면에서 하위 식을 탭하면 그 마디의 `path` 와 `str` 을 쓴다.
 */
@Serializable
data class ExprNode(
    /** 뿌리에서 이 마디까지 내려오는 인자 번호. 뿌리는 빈 배열. */
    val path: List<Int>,
    /** 이 하위 식을 보기 좋게 쓴 문자열. */
    val str: String,
    val op: String? = null,
    @SerialName("var") val variable: String? = null,
    val lit: String? = null,
    /** `op` 마디의 인자. */
    val args: List<ExprNode>? = null,
)

/** `applicableCards` 의 성공 응답. */
@Serializable
data class CardsResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val cards: List<CardId>,
    override val us: Long,
    /**
     * 지금 통하는 가정 수의 택틱 줄: `intro`, `exact h`, `apply c`, `apply c at h`, `rw [h] at h1`.
     * 서버가 실제로 실행해 본 것이다. 없으면 필드가 빠진다.
     */
    val moves: List<String> = emptyList(),
) : Response

/**
 * `checkStatement` 의 성공 응답. `statement` 는 `∀ a b, …` 꼴로 정리된 식이고, `card` 는 그 식이 만들 카드의 모습이다.
 * 요청에 `name` 을 줬으면 이름의 답도 온다: 쓸 수 있으면 `name`(Lean 전체 이름)과 `written`(택틱 줄에 쓰는 이름),
 * 쓸 수 없으면 `nameProblem`.
 */
@Serializable
data class StatementResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val statement: String,
    override val us: Long,
    val card: WireCard? = null,
    val name: String? = null,
    val written: String? = null,
    val nameProblem: EngineError? = null,
) : Response

/** 식이 만드는 카드의 모습. `worlds.json` 의 카드와 같은 뜻의 필드들이다. */
@Serializable
data class WireCard(
    val statement: String,
    val rewritable: Boolean,
    val op: String,
    val slots: WireSlots,
) {
    fun toFace() = CardFace(statement, rewritable, op, CardSlots(slots.hyps, slots.nums))
}

@Serializable
data class WireSlots(val hyps: List<String>, val nums: List<String>)

/**
 * `registerTheorem` 의 성공 응답. 커널을 통과해 환경에 들어갔다는 뜻이다.
 * `name` 은 서버가 적는 꼴의 전체 이름(`Garden.Custom.«영_더하기»`), `written` 은 택틱 줄에 쓰는 이름(`«영_더하기»`),
 * `uses` 는 증명에 들어간 게임의 상수(카드와 내 정리, 택틱이 남긴 것)다.
 */
@Serializable
data class RegisterResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val name: String,
    override val us: Long,
    val written: String? = null,
    val card: WireCard? = null,
    val uses: List<String>? = null,
) : Response

/** `release` 의 성공 응답. `states` 는 남아 있는 상태 수. */
@Serializable
data class ReleaseResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val states: Int,
    override val us: Long,
) : Response

/** `stats` 의 성공 응답. */
@Serializable
data class StatsResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    val states: Int,
    val heartbeats: Long,
    override val us: Long,
) : Response

/** `ping`, `shutdown` 의 성공 응답. */
@Serializable
data class AckResponse(
    override val id: Long? = null,
    override val ok: Boolean,
    override val us: Long,
) : Response

// ───────────── 시작 줄 ─────────────

/** 서버가 뜨면서 요청 없이 먼저 보내는 한 줄. `event` 는 `ready` 또는 `fatal`. */
@Serializable
data class ServerEvent(
    val event: String,
    /** `ready`: Lean 버전. */
    val lean: String? = null,
    /** `ready`: 환경에 올라온 상수 수. */
    val constants: Long? = null,
    /** `ready`: 환경을 올리는 데 걸린 시간(마이크로초). */
    val us: Long? = null,
    /** `fatal`: 이유. */
    val message: String? = null,
) {
    val isReady: Boolean get() = event == "ready"
}
