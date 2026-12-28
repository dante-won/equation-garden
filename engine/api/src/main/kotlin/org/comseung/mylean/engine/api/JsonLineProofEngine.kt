package org.comseung.mylean.engine.api

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import org.comseung.mylean.core.model.CardId

/**
 * JSON 한 줄을 보내고 한 줄을 받는 길. 폰 안에서는 자식 프로세스의 표준 입출력,
 * 원격이면 WebSocket, 테스트에서는 녹화본이다.
 */
interface LineTransport {
    /** 요청 한 줄(줄바꿈 없음)을 보내고 그 응답 한 줄을 돌려준다. */
    suspend fun exchange(requestLine: String): String

    suspend fun close() {}
}

/**
 * [LineTransport] 위에서 프로토콜 v1 을 말하는 [ProofEngine].
 * 요청 번호를 붙이고, 한 번에 하나씩만 보내고, 응답을 결과 값으로 바꾼다.
 */
class JsonLineProofEngine(private val transport: LineTransport) : ProofEngine {

    private val mutex = Mutex()
    private var nextId = 0L

    override suspend fun start(contentVersion: String, customTheorems: List<TheoremSource>): EngineInfo =
        when (val r = call { StartRequest(it, contentVersion, customTheorems) }) {
            is StartResponse -> EngineInfo(r.lean, r.protocol, r.contentVersion, r.failedTheorems)
            is ErrorResponse -> throw EngineException("start 실패: ${r.error.message}", r.error)
            else -> unexpected(r)
        }

    override suspend fun openLevel(level: OpenLevel): TacticResult =
        stateResult(call {
            OpenLevelRequest(it, level.theorem, level.statement, level.cards, level.tactics, level.tidy)
        })

    override suspend fun runTactic(state: StateId, tactic: String): TacticResult =
        stateResult(call { RunTacticRequest(it, state.value, tactic) })

    override suspend fun preview(state: StateId, tactic: String): PreviewResult =
        when (val r = call { RunTacticRequest(it, state.value, tactic, preview = true) }) {
            is PreviewResponse -> PreviewResult.Goals(r.goals, r.done)
            is ErrorResponse -> PreviewResult.Failure(r.error)
            else -> unexpected(r)
        }

    override suspend fun applicableCards(state: StateId, goal: Int): List<CardId> = applicable(state, goal).cards

    override suspend fun applicable(state: StateId, goal: Int): Applicable =
        when (val r = call { ApplicableCardsRequest(it, state.value, goal) }) {
            is CardsResponse -> Applicable(r.cards, r.moves)
            // 밝게 표시는 없어도 게임이 되므로, 서버가 못 답하면 빈 목록으로 둔다.
            is ErrorResponse -> Applicable(emptyList())
            else -> unexpected(r)
        }

    override suspend fun checkStatement(text: String, name: String?): StatementCheck =
        when (val r = call { CheckStatementRequest(it, text, name) }) {
            is StatementResponse -> StatementCheck.Accepted(
                statement = r.statement,
                card = r.card?.toFace(),
                name = if (r.name != null && r.written != null) TheoremName(r.name, r.written) else null,
                nameProblem = r.nameProblem,
            )
            is ErrorResponse -> StatementCheck.Rejected(r.error)
            else -> unexpected(r)
        }

    override suspend fun registerTheorem(theorem: TheoremSource, rules: ProofRules?): RegisterResult =
        when (val r = call {
            RegisterTheoremRequest(it, theorem.name, theorem.statement, theorem.script, rules?.cards, rules?.tactics, rules?.tidy)
        }) {
            is RegisterResponse -> RegisterResult.Registered(r.name, r.written, r.card?.toFace(), r.uses.orEmpty())
            is ErrorResponse -> RegisterResult.Rejected(r.error)
            else -> unexpected(r)
        }

    override suspend fun release(states: List<StateId>?) {
        call { ReleaseRequest(it, states?.map { s -> s.value }) }
    }

    override suspend fun close() {
        try {
            call { ShutdownRequest(it) }
        } catch (_: EngineException) {
            // 이미 죽은 엔진을 닫는 것은 실패가 아니다.
        }
        transport.close()
    }

    private fun stateResult(r: Response): TacticResult = when (r) {
        is StateResponse -> TacticResult.Success(
            ProofState(StateId(r.stateId), r.goals, r.done, r.proofOk, r.proofError, r.uses ?: emptyList())
        )
        is ErrorResponse -> TacticResult.Failure(r.error)
        else -> unexpected(r)
    }

    private suspend fun call(build: (Long) -> Request): Response = mutex.withLock {
        val request = build(nextId++)
        val line = try {
            transport.exchange(GardenProtocol.encodeRequest(request))
        } catch (e: EngineException) {
            throw e
        } catch (e: IOException) {
            throw EngineException("엔진과 연결이 끊어짐: ${e.message}", cause = e)
        }
        val response = try {
            GardenProtocol.decodeResponse(request, line)
        } catch (e: SerializationException) {
            throw EngineException("응답을 읽을 수 없음: $line", cause = e)
        } catch (e: IllegalArgumentException) {
            throw EngineException("응답을 읽을 수 없음: $line", cause = e)
        }
        if (response.id != request.id) {
            throw EngineException("응답 번호가 다름: 보낸 것 ${request.id}, 받은 것 ${response.id}")
        }
        response
    }

    private fun unexpected(r: Response): Nothing =
        throw EngineException("요청과 맞지 않는 응답: ${GardenProtocol.encodeResponse(r)}")
}
