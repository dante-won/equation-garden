package org.comseung.mylean.engine.api

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GoldenCheckTest {
    private val ready = """{"event":"ready","us":0}"""
    private val request = """{"cmd":"runTactic","id":0}"""
    private val heartbeats =
        """{"error":{"kind":"timeout","message":"maximum number of heartbeats (20000) has been reached","pos":0},"id":0,"ok":false,"us":0}"""

    private fun server(reply: String) = object : ServerLink {
        override val readyLine = ready
        override suspend fun exchange(requestLine: String) = reply
    }

    private suspend fun diffs(reply: String) =
        GoldenCheck.replay("s", listOf(ready, request, heartbeats).joinToString("\n"), server(reply), "v1")

    /** 녹화본의 버전 자리에는 지금 버전을 넣어 보내고, 답의 버전과 `constants` 는 녹화본의 적힌 말과 같은 것으로 본다 */
    @Test
    fun contentVersionAndConstantsAreNotCompared() = runTest {
        val sent = ArrayList<String>()
        val link = object : ServerLink {
            override val readyLine = """{"constants":5383,"event":"ready","lean":"4.33.0","us":12}"""
            override suspend fun exchange(requestLine: String): String {
                sent += requestLine
                return """{"error":{"kind":"other","message":"the server has abc123, the app sent x"},"contentVersion":"abc123","id":0,"ok":true,"us":3}"""
            }
        }
        val file = listOf(
            """{"constants":0,"event":"ready","lean":"4.33.0","us":0}""",
            """{"cmd":"start","contentVersion":"<contentVersion>","customTheorems":[],"id":0}""",
            """{"contentVersion":"<contentVersion>","error":{"kind":"other","message":"the server has <contentVersion>, the app sent x"},"id":0,"ok":true,"us":0}""",
        ).joinToString("\n")
        assertEquals(emptyList<GoldenCheck.Diff>(), GoldenCheck.replay("s", file, link, "abc123"))
        assertEquals(listOf("""{"cmd":"start","contentVersion":"abc123","customTheorems":[],"id":0}"""), sent)
        assertEquals(1, GoldenCheck.replay("s", file, link, "other").size)
    }

    /** 끊긴 쪽이 연산량 제한이든 벽시계든 timeout 이면 같은 답으로 본다 */
    @Test
    fun aTimeoutMatchesWhicheverLimitStoppedIt() = runTest {
        assertEquals(emptyList<GoldenCheck.Diff>(), diffs("""{"error":{"kind":"timeout","message":"stopped after 3000 ms"},"id":0,"ok":false,"us":17}"""))
    }

    /** timeout 이 아닌 오류는 문구까지 같아야 하고, timeout 대신 다른 답이 오면 다르다 */
    @Test
    fun otherRepliesStillHaveToMatchExactly() = runTest {
        assertEquals(1, diffs("""{"error":{"kind":"other","message":"stopped after 3000 ms"},"id":0,"ok":false,"us":0}""").size)
        assertEquals(1, diffs("""{"id":0,"ok":true,"us":0}""").size)
        assertEquals(
            GoldenCheck.comparable("""{"error":{"kind":"parse","message":"a","pos":1},"id":0,"ok":false,"us":0}"""),
            """{"error":{"kind":"parse","message":"a","pos":1},"id":0,"ok":false,"us":0}""",
        )
    }
}
