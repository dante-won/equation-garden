package org.comseung.mylean

import org.comseung.mylean.audio.MusicChoice
import org.comseung.mylean.audio.Track
import org.junit.Assert.assertEquals
import org.junit.Test

/** 설정의 "증명 화면의 곡"이 저장되는 값. */
class MusicChoiceTest {
    @Test
    fun `저장한 값을 되읽으면 같은 것이 나온다`() {
        for (choice in MusicChoice.all) assertEquals(choice, MusicChoice.of(choice.key))
        assertEquals(MusicChoice.all.size, MusicChoice.all.map { it.key }.toSet().size)
    }

    @Test
    fun `없는 값과 모르는 값은 자동이다`() {
        assertEquals(MusicChoice.Auto, MusicChoice.of(null))
        assertEquals(MusicChoice.Auto, MusicChoice.of("puzzle_gone"))
    }

    @Test
    fun `곡마다 고를 수 있고 저장되는 이름은 그대로다`() {
        assertEquals(Track.entries.size + 2, MusicChoice.all.size)
        assertEquals("boss_theorem", MusicChoice.Only(Track.THEOREM).key)
        assertEquals("calm", MusicChoice.Calm.key)
    }
}
