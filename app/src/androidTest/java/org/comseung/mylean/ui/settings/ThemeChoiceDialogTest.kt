package org.comseung.mylean.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.core.ui.ThemeChoice
import org.comseung.mylean.ui.AboutScreen
import org.comseung.mylean.ui.ThemeSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 설정 탭의 "화면 테마" 창: 고르면 바로 바뀌고 창이 닫힌다. 어두운 테마에서는 카드와 증명 화면의 색([GardenPalette])도 함께 바뀐다.
 */
class ThemeChoiceDialogTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private var saved: ThemeChoice by mutableStateOf(ThemeChoice.LIGHT)

    private fun show() {
        rule.setContent {
            GardenTheme(darkTheme = saved.dark(systemDark = false)) {
                AboutScreen(onOpenDevMenu = {}, theme = ThemeSetting(saved) { saved = it })
            }
        }
    }

    @Test
    fun pickingDarkSwitchesThePaletteAndPickingLightSwitchesBack() {
        show()
        rule.waitForIdle()
        assertFalse(GardenPalette.isDark)
        rule.onNodeWithTag("about:theme").performClick()
        rule.onNodeWithTag("about:theme:light").assertIsSelected()
        rule.onNodeWithTag("about:theme:dark").performClick()
        rule.waitForIdle()
        assertEquals(ThemeChoice.DARK, saved)
        assertTrue(GardenPalette.isDark)
        rule.onNodeWithTag("about:theme:dark").assertDoesNotExist()

        rule.onNodeWithTag("about:theme").performClick()
        rule.onNodeWithTag("about:theme:dark").assertIsSelected()
        rule.onNodeWithTag("about:theme:light").performClick()
        rule.waitForIdle()
        assertEquals(ThemeChoice.LIGHT, saved)
        assertFalse(GardenPalette.isDark)
    }

    @Test
    fun systemDefaultIsOffered() {
        show()
        rule.onNodeWithTag("about:theme").performClick()
        rule.onNodeWithTag("about:theme:system").performClick()
        rule.waitForIdle()
        assertEquals(ThemeChoice.SYSTEM, saved)
    }
}
