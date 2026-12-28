package org.comseung.mylean.engine.process

import org.comseung.mylean.engine.api.EngineTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** 셸 스크립트를 서버 삼아 프로세스 다루기(전용 스레드, 시간 제한, 죽음)를 확인한다. */
class ChildProcessServerTest {

    /** 받은 줄을 그대로 돌려주는 서버. `hang` 이 든 줄에는 답하지 않고, `die` 가 든 줄에는 끝난다. */
    private fun echoServer() = ChildProcessServer(
        listOf(
            "sh", "-c",
            """echo '{"event":"ready"}'; while read -r l; do case "${'$'}l" in *hang*) sleep 60;; *die*) exit 3;; *) echo "${'$'}l";; esac; done""",
        ),
    )

    /** 한 줄을 보내면 한 줄이 온다 */
    @Test
    fun exchangesLines() {
        val server = echoServer()
        assertEquals("""{"event":"ready"}""", server.readyLine)
        assertEquals(0, server.requests)
        assertEquals("하나", server.exchange("하나", 2000))
        assertEquals("둘", server.exchange("둘", 2000))
        assertEquals(2, server.requests)
        assertTrue(server.pid > 0)
        server.kill()
        server.waitUntilDead()
    }

    /** 시간 안에 답이 없으면 프로세스를 죽이고 알린다 */
    @Test
    fun killsTheServerWhenItDoesNotAnswer() {
        val server = echoServer()
        val t0 = System.nanoTime()
        try {
            server.exchange("hang", 300)
            fail("예외가 나야 함")
        } catch (e: EngineTimeoutException) {
            // 기다린 시간은 제한 근처다.
            assertTrue((System.nanoTime() - t0) / 1_000_000 < 3000)
        }
        server.waitUntilDead()
        try {
            server.exchange("하나", 300)
            fail("죽은 서버는 다시 쓸 수 없음")
        } catch (e: IOException) {
            assertFalse(e is EngineTimeoutException)
        }
    }

    /** 서버가 끝나 버리면 IOException 이다 */
    @Test
    fun reportsAServerThatDied() {
        val server = echoServer()
        try {
            server.exchange("die", 2000)
            fail("예외가 나야 함")
        } catch (e: IOException) {
            assertFalse(e is EngineTimeoutException)
        }
        server.waitUntilDead()
    }

    /** ready 가 아닌 첫 줄이면 시작 실패다 */
    @Test
    fun failsWhenTheFirstLineIsNotReady() {
        try {
            ChildProcessServer(listOf("sh", "-c", """echo '{"event":"fatal","message":"no data"}'"""))
            fail("예외가 나야 함")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("no data"))
        }
    }

    /** 없는 실행 파일이면 IOException 이다 */
    @Test
    fun failsWhenTheExecutableIsMissing() {
        try {
            ChildProcessServer(listOf("/no/such/garden-server"))
            fail("예외가 나야 함")
        } catch (_: IOException) {
        }
    }

    private fun ChildProcessServer.waitUntilDead() {
        repeat(100) {
            if (!isAlive) return
            Thread.sleep(20)
        }
        fail("프로세스가 죽지 않음")
    }

    /** 죽일 때 플랫폼이 준 길(SIGKILL)도 함께 부른다 */
    @Test
    fun killAlsoUsesThePlatformKill() {
        val killed = ArrayList<Long>()
        val server = ChildProcessServer(
            listOf("sh", "-c", """echo '{"event":"ready"}'; sleep 60"""),
            forceKill = { killed += it },
        )
        server.kill()
        assertEquals(listOf(server.pid), killed)
        server.waitUntilDead()
    }
}
