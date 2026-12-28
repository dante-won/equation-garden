package org.comseung.mylean.engine.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2단계의 끝난 기준: 모든 golden JSON 이 DTO 로 읽힌 뒤 같은 문자열로 다시 써진다. */
class GoldenRoundTripTest {

    private val sessions = GoldenSession.all()

    /** golden 세션이 다 있다 */
    @Test
    fun allGoldenSessionsArePresent() {
        assertEquals(
            listOf(
                "01-rfl", "02-error-kinds", "03-zero-add", "04-add-comm", "05-bad-requests",
                "06-game-rules", "07-rule-bypass", "08-forest", "08-use", "09-cancel", "10-inequality",
                "11-value-needed",
                "12-have",
                "13-greenhouse",
                "14-iff",
                "15-induction-again",
                "16-set",
                "17-arrow-conclusion",
            ),
            sessions.map { it.name },
        )
    }

    /** 모든 줄이 DTO 로 읽힌 뒤 같은 문자열로 다시 써진다 */
    @Test
    fun everyGoldenLineRoundTripsThroughDtos() {
        var lines = 0
        for (session in sessions) {
            assertEquals(session.name, session.event, GardenProtocol.encodeEvent(GardenProtocol.decodeEvent(session.event)))
            lines++
            for ((requestLine, responseLine) in session.exchanges) {
                val request = GardenProtocol.decodeRequest(requestLine)
                assertEquals(session.name, requestLine, GardenProtocol.encodeRequest(request))
                val response = GardenProtocol.decodeResponse(request, responseLine)
                assertEquals(session.name, responseLine, GardenProtocol.encodeResponse(response))
                assertEquals(session.name, request.id, response.id)
                lines += 2
            }
        }
        assertEquals(708, lines)
    }

    /** 요청 6종과 오류의 모든 종류가 golden 에 나온다 */
    @Test
    fun goldenCoversSixRequestsAndEveryErrorKind() {
        val requests = mutableSetOf<String>()
        val kinds = mutableSetOf<ErrorKind>()
        val rawKinds = mutableSetOf<String>()
        for (session in sessions) for ((requestLine, responseLine) in session.exchanges) {
            val request = GardenProtocol.decodeRequest(requestLine)
            requests += request::class.simpleName!!
            val response = GardenProtocol.decodeResponse(request, responseLine)
            if (response is ErrorResponse) {
                kinds += response.error.kind
                rawKinds += Regex("\"kind\":\"([a-z_]+)\"").find(responseLine)!!.groupValues[1]
            }
        }
        assertTrue(
            requests.containsAll(
                listOf(
                    "StartRequest", "OpenLevelRequest", "RunTacticRequest",
                    "ApplicableCardsRequest", "CheckStatementRequest", "RegisterTheoremRequest",
                )
            )
        )
        assertEquals(ErrorKind.entries.toSet(), kinds)
        // 모르는 종류가 OTHER 로 뭉개져 들어온 것이 아닌지 확인한다.
        assertEquals(ErrorKind.entries.map { it.wire }.toSet(), rawKinds)
    }

    /** 모르는 오류 종류는 OTHER 로 읽는다 */
    @Test
    fun unknownErrorKindReadsAsOther() {
        val response = GardenProtocol.decodeResponse(
            PingRequest(0), """{"error":{"kind":"brand_new","message":"m"},"id":0,"ok":false,"us":1}"""
        )
        assertEquals(ErrorKind.OTHER, (response as ErrorResponse).error.kind)
    }

    /** 읽지 못한 요청의 응답은 id 가 null 이다 */
    @Test
    fun unparsedRequestAnswerHasNullId() {
        val response = GardenProtocol.decodeResponse(
            PingRequest(0),
            """{"error":{"kind":"other","message":"bad request: offset 20: unexpected end of input"},"id":null,"ok":false,"us":10}""",
        )
        assertEquals(null, response.id)
    }
}
