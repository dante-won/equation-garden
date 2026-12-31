package org.comseung.mylean

import org.comseung.mylean.core.ui.DarkGardenColors
import org.comseung.mylean.core.ui.LightGardenColors
import org.comseung.mylean.core.ui.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 설정의 "화면 테마"가 저장되는 값과, 그 선택이 어두운 테마인지. */
class ThemeChoiceTest {
    @Test
    fun `저장한 값을 되읽으면 같은 것이 나온다`() {
        for (choice in ThemeChoice.entries) assertEquals(choice, ThemeChoice.of(choice.key))
        assertEquals(ThemeChoice.entries.size, ThemeChoice.entries.map { it.key }.toSet().size)
    }

    @Test
    fun `값이 없거나 모르는 값이면 시스템을 따른다`() {
        assertEquals(ThemeChoice.SYSTEM, ThemeChoice.of(null))
        assertEquals(ThemeChoice.SYSTEM, ThemeChoice.of("sepia"))
    }

    @Test
    fun `시스템 기본값만 기기의 다크 모드를 따른다`() {
        assertTrue(ThemeChoice.SYSTEM.dark(systemDark = true))
        assertFalse(ThemeChoice.SYSTEM.dark(systemDark = false))
        assertFalse(ThemeChoice.LIGHT.dark(systemDark = true))
        assertTrue(ThemeChoice.DARK.dark(systemDark = false))
    }

    @Test
    fun `어두운 테마는 바탕과 글자가 뒤집히고 종류의 색은 그대로다`() {
        assertFalse(LightGardenColors.dark)
        assertTrue(DarkGardenColors.dark)
        assertNotEquals(LightGardenColors.ground, DarkGardenColors.ground)
        assertNotEquals(LightGardenColors.ink, DarkGardenColors.ink)
        // 카드의 띠 색은 종류를 뜻하므로 두 테마에서 같다. 바탕 위의 글자로 쓰는 색만 어두운 테마에서 밝아진다.
        assertEquals(LightGardenColors.leaf, DarkGardenColors.leaf)
        assertEquals(LightGardenColors.tactic, DarkGardenColors.tactic)
        assertEquals(LightGardenColors.leaf, LightGardenColors.leafInk)
        assertNotEquals(DarkGardenColors.leaf, DarkGardenColors.leafInk)
    }
}
