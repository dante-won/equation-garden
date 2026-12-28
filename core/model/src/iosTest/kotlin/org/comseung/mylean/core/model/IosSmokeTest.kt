package org.comseung.mylean.core.model

import org.comseung.mylean.core.model.progress.InMemoryProgressStore
import org.comseung.mylean.core.model.text.GameText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 공통 코드가 iOS 에서 실제로 도는지 보는 작은 검사. 규칙의 검사는 JVM 테스트(src/test/kotlin)가 한다. */
class IosSmokeTest {
    @AfterTest
    fun reset() {
        GameText.languageOverride = null
    }

    @Test
    fun textComesFromTheGeneratedTables() {
        GameText.languageOverride = "ko"
        assertEquals("ko", GameText.language)
        assertEquals("덧셈 월드 · 3", GameText["proof.subtitle", "덧셈", 3])
        GameText.languageOverride = "en"
        assertEquals("Addition World · 3", GameText["proof.subtitle", "Addition", 3])
        assertTrue(GameText.has("proof.subtitle"))
    }

    @Test
    fun unknownLanguageFallsBackToTheBaseFile() {
        GameText.languageOverride = "xx"
        assertEquals("덧셈 월드 · 3", GameText["proof.subtitle", "덧셈", 3])
    }

    @Test
    fun formatHandlesNumberedAndPlainPlaceholders() {
        assertEquals("a b", GameText.format("%1\$s %2\$s", arrayOf("a", "b")))
        assertEquals("b a", GameText.format("%2\$s %1\$s", arrayOf("a", "b")))
        assertEquals("3 of 5 (100%)", GameText.format("%d of %d (100%%)", arrayOf(3, 5)))
    }

    @Test
    fun inMemoryStoreKeepsSettings() = kotlinx.coroutines.test.runTest {
        val store = InMemoryProgressStore()
        store.putSetting("music", "calm")
        assertEquals("calm", store.setting("music"))
        store.putSetting("music", null)
        assertEquals(null, store.setting("music"))
    }
}
