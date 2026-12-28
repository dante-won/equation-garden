package org.comseung.mylean.audio

import org.comseung.mylean.platform.PlatformContext

/**
 * 배경음악과 효과음. 앱이 떠 있는 동안 하나만 있다([get]). 소리를 내는 방법이 플랫폼마다 달라서 구현은 따로 있고
 * (안드로이드는 `MediaPlayer` 와 `SoundPool`, iOS 는 `AVAudioPlayer`), 무엇을 틀지 정하는 규칙은 둘이 같다.
 * 규칙은 안드로이드 쪽 파일(`GardenAudio.android.kt`)의 머리에 적혀 있다.
 */
expect class GardenAudio {
    /** 배경음악을 틀지(설정). */
    var musicOn: Boolean

    /** 증명 화면에서 틀 곡(설정). */
    var choice: MusicChoice

    /** 효과음을 낼지(설정). */
    var soundOn: Boolean

    /** 설정의 곡 고르는 창에서 곡을 미리 들어 본다. null 이면 미리 듣기를 끝낸다. */
    fun preview(track: Track?)

    /** 지금 화면. 콘텐츠를 읽는 동안에는 null 이고 아무것도 틀지 않는다. */
    fun setScene(next: Scene?)

    /** 앱이 앞에 있는지. 뒤로 가면 멈추고, 돌아오면 그 자리에서 잇는다. */
    fun setForeground(on: Boolean)

    fun play(sfx: Sfx)

    companion object {
        fun get(context: PlatformContext): GardenAudio
    }
}
