package org.comseung.mylean.engine.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.comseung.mylean.core.model.CanonicalJson

/**
 * 녹화된 세션(protocol/golden, protocol/recordings)을 떠 있는 서버에 다시 보내 보고 응답을 비교한다.
 * protocol/tools/record_golden.py 의 `--check` 와 같은 일을 Kotlin 에서 한다. 폰 안 서버가 PC 와 같은 답을 내는지 볼 때 쓴다.
 */
object GoldenCheck {

    data class Diff(val session: String, val line: Int, val expected: String, val actual: String) {
        override fun toString(): String = "$session ${line}번째 줄\n  파일: $expected\n  서버: $actual"
    }

    /** 녹화본에서 콘텐츠 버전이 있던 자리에 적혀 있는 말. 콘텐츠를 고칠 때마다 모든 녹화본이 바뀌지 않게 버전 대신 이것을 적어 둔다. */
    const val CONTENT_VERSION = "<contentVersion>"

    private val volatile = setOf("us", "heartbeats", "constants")

    /**
     * 녹화할 때와 같은 손질: 키를 사전순으로 놓고, 잴 때마다 달라지는 `us` 와 `heartbeats`, 콘텐츠를 고칠 때마다 달라지는
     * `constants`(환경의 크기)를 0 으로 둔다.
     */
    fun stable(line: String): String {
        val obj = Json.parseToJsonElement(line).jsonObject
        val fixed = obj.mapValues { (key, value) -> if (key in volatile) JsonPrimitive(0) else value }
        return CanonicalJson.write(JsonObject(fixed))
    }

    /**
     * 비교할 때만 쓰는 손질. `timeout` 오류는 종류만 남긴다. 무한 반복하는 수에는 Lean 의 연산량 제한과 서버의 벽시계
     * 제한이 함께 걸려서, 기기가 느리면 어느 쪽이 먼저 끊는지에 따라 `message` 와 `pos` 가 달라진다.
     */
    fun comparable(line: String): String = try {
        val obj = Json.parseToJsonElement(stable(line)).jsonObject
        val error = obj["error"] as? JsonObject
        if (error != null && (error["kind"] as? JsonPrimitive)?.content == ErrorKind.TIMEOUT.wire) {
            CanonicalJson.write(JsonObject(obj + ("error" to JsonObject(mapOf("kind" to error.getValue("kind"))))))
        } else {
            CanonicalJson.write(obj)
        }
    } catch (e: Exception) {
        line
    }

    /**
     * 파일 하나([text])를 [link] 의 서버에 처음부터 보낸다. 세션마다 번호가 0부터 시작하므로 [link] 는 방금 뜬 서버여야 한다.
     * 다른 줄을 돌려준다. 비어 있으면 서버가 녹화본과 같다는 뜻이다([comparable] 의 timeout 손질 말고는 글자 하나까지).
     * 녹화본의 [CONTENT_VERSION] 자리에는 [contentVersion] 을 넣어 보내고, 서버의 답에서는 그 버전을 다시 [CONTENT_VERSION] 으로 바꿔 견준다.
     */
    suspend fun replay(session: String, text: String, link: ServerLink, contentVersion: String): List<Diff> =
        Shared(link, contentVersion).replay(session, text)

    /**
     * 서버 하나([link])에 판 녹화를 여러 개 이어서 보낸다. 앱이 서버 하나로 여러 판을 여는 것과 같다.
     * 서버를 띄우는 데 10초쯤 들고 한 판의 수를 두는 데는 1초도 들지 않으므로, 판마다 서버를 새로 띄우면 시간의 거의 전부가 띄우는 데 든다.
     *
     * 서버는 상태 번호를 세션이 바뀌어도 이어서 센다. 녹화본에는 새 서버가 주는 대로 0부터 적혀 있으므로, 보낼 때는 이 서버가
     * 지금까지 센 만큼을 더하고 받은 답에서는 그만큼을 뺀다. 판 녹화에서 번호가 나오는 자리는 요청과 응답의 `stateId` 뿐이다.
     * 번호 목록을 보내는 세션(golden 의 `release`)은 여기 말고 [GoldenCheck.replay] 로 새 서버에 보낸다.
     */
    class Shared(private val link: ServerLink, private val contentVersion: String) {
        private var next = 0L

        suspend fun replay(session: String, text: String): List<Diff> {
            val lines = text.lines().filter { it.isNotBlank() }
            require(lines.size % 2 == 1) { "$session: 시작 줄 하나와 요청·응답 쌍이어야 함" }
            val base = next
            val diffs = ArrayList<Diff>()
            fun compare(index: Int, actual: String) {
                val got = try {
                    stable(actual)
                } catch (e: Exception) {
                    actual
                }.replace(contentVersion, CONTENT_VERSION)
                if (comparable(got) != comparable(lines[index])) diffs.add(Diff(session, index + 1, lines[index], got))
            }
            compare(0, link.readyLine)
            var i = 1
            while (i < lines.size) {
                val answer = link.exchange(shifted(lines[i], base).replace(CONTENT_VERSION, contentVersion))
                stateId(answer)?.let { next = maxOf(next, it + 1) }
                compare(i + 1, shifted(answer, -base))
                i += 2
            }
            return diffs
        }

        private fun stateId(line: String): Long? = try {
            (Json.parseToJsonElement(line).jsonObject["stateId"] as? JsonPrimitive)?.content?.toLongOrNull()
        } catch (e: Exception) {
            null
        }

        /** [line] 의 `stateId` 에 [by] 를 더한 줄. 번호가 없거나 더할 것이 없으면 그대로다. */
        private fun shifted(line: String, by: Long): String {
            if (by == 0L) return line
            val id = stateId(line) ?: return line
            val obj = Json.parseToJsonElement(line).jsonObject
            return CanonicalJson.write(JsonObject(obj + ("stateId" to JsonPrimitive(id + by))))
        }
    }
}
