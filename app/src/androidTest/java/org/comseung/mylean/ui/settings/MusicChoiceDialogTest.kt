package org.comseung.mylean.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.comseung.mylean.audio.MusicChoice
import org.comseung.mylean.audio.Track
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.ui.AboutScreen
import org.comseung.mylean.ui.SoundSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * 설정 탭의 "증명 화면의 곡" 창: 곡을 누르면 그 곡을 미리 들려주고, "확인"을 눌러야 바뀌고, "취소"는 그대로 둔다.
 * 소리는 내지 않는다. 미리 듣기로 넘어간 곡과 저장된 값만 본다.
 */
class MusicChoiceDialogTest {

    @get:Rule
    val rule: ComposeContentTestRule = createComposeRule()

    private var saved: MusicChoice by mutableStateOf(MusicChoice.Auto)
    private val previews = mutableListOf<Track?>()

    private fun show() {
        rule.setContent {
            GardenTheme {
                AboutScreen(
                    onOpenDevMenu = {},
                    sound = SoundSettings(
                        musicOn = true, soundOn = true, choice = saved,
                        onMusic = {}, onSound = {}, onChoice = { saved = it }, onPreview = { previews += it },
                    ),
                )
            }
        }
    }

    private fun openDialog() {
        rule.onNodeWithTag("about").performScrollToNode(hasTestTag("about:tracks"))
        rule.onNodeWithTag("about:tracks").performClick()
    }

    private fun pick(key: String) = rule.onNodeWithTag("about:tracks:$key").performScrollTo().performClick()

    @Test
    fun tappingATrackPreviewsItAndOkSavesIt() {
        show()
        openDialog()
        pick(Track.RAIN.key)
        rule.onNodeWithTag("about:tracks:${Track.RAIN.key}").assertIsSelected()
        // 누르기만 해서는 저장되지 않는다.
        assertEquals(MusicChoice.Auto, saved)
        assertEquals(listOf<Track?>(Track.RAIN), previews)
        pick(Track.CHALK.key)
        // 곡이 아닌 것을 누르면 미리 듣기가 끝난다.
        pick("calm")
        assertEquals(listOf(Track.RAIN, Track.CHALK, null), previews)
        pick(Track.CHALK.key)
        rule.onNodeWithTag("about:tracks:ok").performClick()
        rule.waitForIdle()
        assertEquals(MusicChoice.Only(Track.CHALK), saved)
        // 창이 닫히면 미리 듣기도 끝난다.
        assertEquals(null, previews.last())
        rule.onNodeWithTag("about:tracks").assertTextContains(Track.CHALK.title)
    }

    @Test
    fun cancelKeepsTheSavedChoice() {
        saved = MusicChoice.Calm
        show()
        openDialog()
        rule.onNodeWithTag("about:tracks:calm").assertIsSelected()
        pick(Track.THEOREM.key)
        rule.onNodeWithTag("about:tracks:cancel").performClick()
        rule.waitForIdle()
        assertEquals(MusicChoice.Calm, saved)
        assertEquals(listOf(Track.THEOREM, null), previews)
        // 다시 열면 저장된 것이 골라져 있다.
        openDialog()
        rule.onNodeWithTag("about:tracks:calm").assertIsSelected()
    }
}
