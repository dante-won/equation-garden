package org.comseung.mylean.engine.api

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import org.comseung.mylean.core.model.CanonicalJson

/**
 * 프로토콜 v1 의 줄과 DTO 를 서로 바꾼다. 쓰는 쪽은 항상 기준형(키 사전순, 공백 없음)이다.
 */
object GardenProtocol {

    const val VERSION = 1

    val json: Json = Json {
        classDiscriminator = "cmd"
        encodeDefaults = false
        explicitNulls = false
        // 서버가 필드를 더해도 예전 앱이 읽을 수 있게 한다. golden 테스트는 문자열 비교라서 빠진 필드를 잡아낸다.
        ignoreUnknownKeys = true
    }

    fun encodeRequest(request: Request): String =
        CanonicalJson.write(json.encodeToJsonElement(Request.serializer(), request))

    fun decodeRequest(line: String): Request = json.decodeFromString(Request.serializer(), line)

    /** 응답 한 줄을 읽는다. 성공 응답의 모양은 [request] 의 종류가 정한다. */
    fun decodeResponse(request: Request, line: String): Response {
        val obj = json.parseToJsonElement(line).jsonObject
        if (!isOk(obj)) return json.decodeFromJsonElement(ErrorResponse.serializer(), obj)
        return json.decodeFromJsonElement(successSerializer(request), obj)
    }

    fun encodeResponse(response: Response): String {
        val element = when (response) {
            is ErrorResponse -> json.encodeToJsonElement(ErrorResponse.serializer(), response)
            is StartResponse -> json.encodeToJsonElement(StartResponse.serializer(), response)
            is StateResponse -> json.encodeToJsonElement(StateResponse.serializer(), response)
            is PreviewResponse -> json.encodeToJsonElement(PreviewResponse.serializer(), response)
            is CardsResponse -> json.encodeToJsonElement(CardsResponse.serializer(), response)
            is StatementResponse -> json.encodeToJsonElement(StatementResponse.serializer(), response)
            is RegisterResponse -> json.encodeToJsonElement(RegisterResponse.serializer(), response)
            is ReleaseResponse -> json.encodeToJsonElement(ReleaseResponse.serializer(), response)
            is StatsResponse -> json.encodeToJsonElement(StatsResponse.serializer(), response)
            is AckResponse -> json.encodeToJsonElement(AckResponse.serializer(), response)
        }
        return CanonicalJson.write(element)
    }

    fun decodeEvent(line: String): ServerEvent = json.decodeFromString(ServerEvent.serializer(), line)

    fun encodeEvent(event: ServerEvent): String =
        CanonicalJson.write(json.encodeToJsonElement(ServerEvent.serializer(), event))

    private fun isOk(obj: JsonObject): Boolean = (obj["ok"] as? JsonPrimitive)?.booleanOrNull == true

    private fun successSerializer(request: Request): KSerializer<out Response> = when (request) {
        is StartRequest -> StartResponse.serializer()
        is OpenLevelRequest -> StateResponse.serializer()
        is RunTacticRequest -> if (request.preview == true) PreviewResponse.serializer() else StateResponse.serializer()
        is ApplicableCardsRequest -> CardsResponse.serializer()
        is CheckStatementRequest -> StatementResponse.serializer()
        is RegisterTheoremRequest -> RegisterResponse.serializer()
        is ReleaseRequest -> ReleaseResponse.serializer()
        is StatsRequest -> StatsResponse.serializer()
        is PingRequest, is ShutdownRequest -> AckResponse.serializer()
    }
}
