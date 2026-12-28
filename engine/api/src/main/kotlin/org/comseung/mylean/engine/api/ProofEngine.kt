package org.comseung.mylean.engine.api

import kotlin.jvm.JvmInline
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardId

/** Lean 서버 안에 있는 증명 상태의 번호. 상태는 바뀌지 않으므로 되돌리기는 예전 번호를 다시 쓰는 것이다. */
@JvmInline
value class StateId(val value: Long)

/**
 * 앱이 Lean 과 이야기하는 유일한 창구. 화면과 게임 로직은 이 인터페이스만 안다.
 *
 * 구현체는 폰 안 Lean(6단계), 원격 Lean, 녹화된 응답으로 도는 가짜 엔진이고,
 * 셋 다 같은 JSON 줄(protocol/PROTOCOL.md)을 주고받는다.
 *
 * 규칙에 걸리거나 택틱이 실패한 것은 결과 값으로 돌아온다.
 * 엔진과 말이 통하지 않는 경우(프로세스가 죽음, 줄을 읽을 수 없음)에만 [EngineException] 을 던진다.
 */
interface ProofEngine {

    /** 콘텐츠 버전을 맞추고 저장된 커스텀 정리를 만든 순서대로 다시 등록한다. 다른 요청보다 먼저 부른다. */
    suspend fun start(contentVersion: String, customTheorems: List<TheoremSource> = emptyList()): EngineInfo

    /** 스테이지나 커스텀 정리의 출발 상태를 만든다. */
    suspend fun openLevel(level: OpenLevel): TacticResult

    /** [state] 의 첫 목표에 택틱 한 줄을 실행한다. [state] 는 그대로 남는다. */
    suspend fun runTactic(state: StateId, tactic: String): TacticResult

    /**
     * [state] 의 첫 목표에 [tactic] 을 두면 남을 목표를 묻는다. 아무것도 두지 않는다: 새 상태도 번호도 생기지 않는다.
     * `use` 카드가 값을 적용하기 전에 바뀔 목표를 보여 주는 데 쓴다. 미리보기는 없어도 게임이 되므로,
     * 지원하지 않는 엔진은 실패를 돌려주면 된다(기본 구현).
     */
    suspend fun preview(state: StateId, tactic: String): PreviewResult =
        PreviewResult.Failure(EngineError(ErrorKind.OTHER, "이 엔진은 미리보기를 하지 않습니다"))

    /** [state] 의 [goal] 번째 목표(0부터)에 지금 `rw` 로 맞는 카드. 손패에서 밝게 표시하는 데 쓴다. */
    suspend fun applicableCards(state: StateId, goal: Int = 0): List<CardId>

    /**
     * [applicableCards] 에 더해, 지금 통하는 가정 수(`intro`, `exact h`, `apply c at h`, `rw [h] at h1`)까지 한 번에 묻는다.
     * 무엇이 통하는지는 서버가 실제로 실행해 보고 정한다. 가정 수를 모르는 엔진은 카드만 돌려준다.
     */
    suspend fun applicable(state: StateId, goal: Int = 0): Applicable = Applicable(applicableCards(state, goal))

    /**
     * 커스텀 정리로 선언할 식을 검사한다. [name] 은 플레이어가 적은 이름(이름공간 없이)이고, 주면 이름도 함께 검사한다.
     */
    suspend fun checkStatement(text: String, name: String? = null): StatementCheck

    /**
     * 증명이 끝난 커스텀 정리를 환경에 넣는다. [rules] 는 증명을 만들던 때의 규칙이고, 주면 서버가 그 규칙으로 처음부터 다시 둔다.
     */
    suspend fun registerTheorem(theorem: TheoremSource, rules: ProofRules? = null): RegisterResult

    /** 상태를 버린다. [states] 가 null 이면 전부 버린다. 스테이지를 나갈 때 부른다. */
    suspend fun release(states: List<StateId>? = null)

    /** 엔진을 끝낸다. */
    suspend fun close()
}

/** [ProofEngine.applicable] 의 답. [moves] 는 Lean 에 그대로 보낼 수 있는 택틱 줄이다. */
data class Applicable(val cards: List<CardId>, val moves: List<String> = emptyList())

data class EngineInfo(
    val lean: String,
    val protocol: Int,
    val contentVersion: String,
    val failedTheorems: List<FailedTheorem>,
)

/** [ProofEngine.openLevel] 에 넘기는 것. [theorem] 과 [statement] 중 하나만 준다. */
data class OpenLevel(
    /** 스테이지가 증명하는 Lean 정리의 전체 이름. */
    val theorem: String? = null,
    /** 커스텀 정리의 식. */
    val statement: String? = null,
    /** 보유 카드. null 이면 서버가 카드 검사를 하지 않는다. */
    val cards: List<CardId>? = null,
    /** 허용 택틱. null 이면 서버가 택틱 검사를 하지 않는다. */
    val tactics: List<String>? = null,
    /** 「정돈」에 장착한 카드. */
    val tidy: List<CardId>? = null,
) {
    init {
        require((theorem == null) != (statement == null)) { "theorem 과 statement 중 하나만 준다" }
    }
}

data class ProofState(
    val id: StateId,
    val goals: List<Goal>,
    /** 목표가 하나도 남지 않았는지. */
    val done: Boolean,
    /** [done] 일 때 커널이 증명을 받아들였는지. 아직 끝나지 않았으면 null. */
    val proofOk: Boolean?,
    val proofError: String?,
    /** 증명에 쓰인 상수. */
    val uses: List<String>,
) {
    /** 목표가 다 닫혔고 커널도 통과했는지. `sorry` 로 닫으면 [done] 이지만 이 값은 false 다. */
    val solved: Boolean get() = done && proofOk == true
}

sealed interface TacticResult {
    data class Success(val state: ProofState) : TacticResult
    data class Failure(val error: EngineError) : TacticResult
}

sealed interface PreviewResult {
    /** [goals] 는 그 줄을 두면 남을 목표. 첫 목표가 지금 목표가 바뀐 모습이다. */
    data class Goals(val goals: List<Goal>, val done: Boolean) : PreviewResult
    data class Failure(val error: EngineError) : PreviewResult
}

/** 증명 하나에 거는 규칙: 손패, 택틱 카드, 「정돈」에 장착한 카드. `openLevel` 의 세 필드와 같다. */
data class ProofRules(
    val cards: List<CardId>,
    val tactics: List<String>,
    val tidy: List<CardId>,
)

sealed interface StatementCheck {
    /**
     * [statement] 는 `∀ a b, …` 꼴로 정리된 식이고, [card] 는 그 식이 만들 카드의 모습이다.
     * 이름을 함께 물었으면 [name] 이나 [nameProblem] 가운데 하나가 있다.
     */
    data class Accepted(
        val statement: String,
        val card: CardFace? = null,
        val name: TheoremName? = null,
        val nameProblem: EngineError? = null,
    ) : StatementCheck
    data class Rejected(val error: EngineError) : StatementCheck
}

/** 내 정리의 이름 둘: Lean 상수의 전체 이름([lean])과 택틱 줄에 쓰는 이름([written]). 한글 이름은 `«»` 로 감싸인다. */
data class TheoremName(val lean: String, val written: String)

sealed interface RegisterResult {
    /**
     * [name] 은 서버가 적는 꼴의 전체 이름이다. [uses] 는 증명에 들어간 게임의 상수이고,
     * 앱은 그 가운데 카드인 것만 추려 "이 정리를 어느 판에서 쓸 수 있나"를 정한다.
     */
    data class Registered(
        val name: String,
        val written: String? = null,
        val card: CardFace? = null,
        val uses: List<String> = emptyList(),
    ) : RegisterResult
    data class Rejected(val error: EngineError) : RegisterResult
}

/** 엔진과 말이 통하지 않을 때. [error] 는 서버가 이유를 보낸 경우에만 있다. */
class EngineException(
    message: String,
    val error: EngineError? = null,
    cause: Throwable? = null,
) : Exception(message, cause)
