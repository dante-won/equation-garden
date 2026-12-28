package org.comseung.mylean.audio

import org.comseung.mylean.platform.PlatformContext
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.secondaryAudioShouldBeSilencedHint
import platform.AVFAudio.setActive
import org.comseung.mylean.ios.IosBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL

/**
 * 배경음악과 효과음의 iOS 쪽. 안드로이드의 `GardenAudio` 와 바깥 모양(함수와 값)이 같고, 무엇을 틀지 정하는 규칙도 같다:
 * 정원 쪽 화면은 한 곡을 이어 틀고(다녀와도 멈췄던 자리에서), 증명 화면은 곡을 끝까지 튼 다음 다음 곡으로 넘어가고,
 * 보스 판은 제 곡들을 따로 돌려 튼다. 설정에서 곡을 골랐으면 그 곡만 되풀이한다.
 *
 * 소리 파일은 앱 묶음의 `audio` 폴더에 있다. iOS 는 .ogg 를 틀지 못해서 빌드할 때 .m4a 로 바꿔 넣는다(iosApp/build.gradle.kts).
 * 오디오 세션은 Ambient 다: 무음 스위치를 따르고, 다른 앱이 틀던 음악을 끊지 않는다. 다른 음악이 나오는 동안에는 배경음악을 틀지 않는다.
 * 모든 일은 메인 스레드에서 한다(AVAudioPlayer 는 부르는 쪽을 기다리게 하지 않는다).
 */
@OptIn(ExperimentalForeignApi::class)
actual class GardenAudio private constructor() {

    private val scope = CoroutineScope(Dispatchers.Main)
    private val session = AVAudioSession.sharedInstance()

    private var player: AVAudioPlayer? = null
    private var current: String? = null
    private var scene: Scene? = null
    private var foreground = true
    private var gardenPosition = 0.0
    private var puzzleIndex = -1
    private var bossIndex = -1
    private var previewing: Track? = null
    private var watch: Job? = null

    private val sounds = HashMap<Sfx, AVAudioPlayer>()

    init {
        session.setCategory(AVAudioSessionCategoryAmbient, null)
        session.setActive(true, null)
        for (sfx in Sfx.entries) open(sfx.file)?.let { it.volume = SFX_VOLUME; it.prepareToPlay(); sounds[sfx] = it }
    }

    actual var musicOn: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            refresh()
        }

    actual var choice: MusicChoice = MusicChoice.Auto
        set(value) {
            if (field == value) return
            field = value
            refresh()
        }

    actual var soundOn: Boolean = true

    /** 설정의 곡 고르는 창에서 곡을 미리 들어 본다. null 이면 미리 듣기를 끝낸다. */
    actual fun preview(track: Track?) {
        if (previewing == track) return
        previewing = track
        refresh()
    }

    /** 지금 화면. null 이면 음악을 틀지 않는다(로딩 화면). */
    actual fun setScene(next: Scene?) {
        if (scene == next) return
        scene = next
        refresh()
    }

    /** 앱이 앞에 있는지. 뒤로 가면 멈추고, 돌아오면 그 자리에서 잇는다. */
    actual fun setForeground(on: Boolean) {
        if (foreground == on) return
        foreground = on
        refresh()
    }

    actual fun play(sfx: Sfx) {
        if (!soundOn || !foreground) return
        val sound = sounds[sfx] ?: return
        sound.currentTime = 0.0
        sound.play()
    }

    private fun refresh() {
        val choice = choice
        val want: String? = when {
            !musicOn || !foreground && player == null -> null
            previewing != null -> previewing?.file
            scene == Scene.GARDEN -> GARDEN_TRACK_FILE
            scene == null -> null
            choice is MusicChoice.Only -> choice.track.file
            scene == Scene.BOSS && choice == MusicChoice.Auto -> current?.takeIf { it in BOSS_TRACKS } ?: BOSS_TRACKS.after(bossIndex)
            else -> current?.takeIf { it in PUZZLE_TRACKS } ?: PUZZLE_TRACKS.after(puzzleIndex)
        }
        // 다른 앱이 음악을 틀고 있으면 끼어들지 않는다. 조금 뒤에 다시 본다.
        val othersPlaying = player?.playing != true && session.secondaryAudioShouldBeSilencedHint
        if (want != current) {
            close()
            if (want != null && foreground && !othersPlaying) start(want)
        }
        val p = player
        if (p != null) {
            if (foreground) {
                if (!p.playing && !othersPlaying) p.play()
            } else if (p.playing) {
                p.pause()
            }
        }
        watch?.cancel()
        watch = if (want == null || !foreground) null else scope.launch {
            // 곡이 끝났는지(다음 곡으로), 양보했던 다른 앱의 음악이 멈췄는지를 가끔 본다.
            delay(if (player == null) RECHECK_MS else WATCH_MS)
            val playing = player
            if (playing != null && !playing.playing && current != GARDEN_TRACK_FILE) {
                player = null
                current = null
            }
            refresh()
        }
    }

    private fun List<String>.after(index: Int): String = this[(index + 1) % size]

    private fun open(name: String): AVAudioPlayer? {
        val path = IosBundle.resources + "/audio/$name.m4a"
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return null
        return AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path), error = null)
    }

    private fun start(res: String) {
        val p = open(res) ?: return
        player = p
        current = res
        if (res == GARDEN_TRACK_FILE) {
            p.numberOfLoops = -1
            if (gardenPosition > 0) p.currentTime = gardenPosition
        } else {
            if (res in BOSS_TRACKS) bossIndex = BOSS_TRACKS.indexOf(res) else puzzleIndex = PUZZLE_TRACKS.indexOf(res)
        }
        p.volume = 0f
        p.play()
        p.setVolume(MUSIC_VOLUME, FADE_IN_S)
    }

    private fun close() {
        val p = player ?: return
        if (current == GARDEN_TRACK_FILE) gardenPosition = p.currentTime
        player = null
        current = null
        if (p.playing) {
            p.setVolume(0f, FADE_OUT_S)
            scope.launch {
                delay((FADE_OUT_S * 1000).toLong())
                p.stop()
            }
        }
    }

    actual companion object {
        private val PUZZLE_TRACKS = Track.entries.filter { !it.boss }.map { it.file }
        private val BOSS_TRACKS = Track.entries.filter { it.boss }.map { it.file }
        private const val MUSIC_VOLUME = 0.55f
        private const val SFX_VOLUME = 0.8f
        private const val FADE_IN_S = 0.7
        private const val FADE_OUT_S = 0.3
        private const val WATCH_MS = 1000L
        private const val RECHECK_MS = 3000L

        private var instance: GardenAudio? = null

        @Suppress("UNUSED_PARAMETER")
        actual fun get(context: PlatformContext): GardenAudio = instance ?: GardenAudio().also { instance = it }
    }
}
