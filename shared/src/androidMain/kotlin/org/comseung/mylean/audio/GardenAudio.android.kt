package org.comseung.mylean.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import androidx.annotation.RawRes
import org.comseung.mylean.shared.R

/**
 * 배경음악과 효과음. 앱이 떠 있는 동안 하나만 있다([get]).
 *
 * 소리를 다루는 일은 전부 제 스레드([audio])에서 한다. 바깥에서 부르는 함수는 할 일을 그 스레드에 넘기고 바로 돌아온다.
 * `MediaPlayer` 와 `AudioManager` 는 부를 때마다 미디어 서버에 묻고 답을 기다리는데, 그 답이 늦는 기기에서
 * 메인 스레드로 부르면 화면이 멈춘다(1.16 의 ANR: 볼륨을 줄이는 `setVolume`, 곡을 연 뒤 트랙 정보를 읽는 호출).
 * `MediaPlayer` 는 만든 스레드의 루퍼로 제 일과 콜백을 돌리므로 만드는 것도 이 스레드에서 한다.
 * 아래의 상태는 이 스레드에서만 읽고 쓴다.
 *
 * 무엇을 틀지는 네 가지로 정한다: 지금 화면([setScene]), 음악 설정([musicOn]), 앱이 앞에 있는지([setForeground]),
 * 그리고 다른 앱이 음악을 틀고 있는지. 다른 앱의 음악이 나오고 있으면 배경음악을 시작하지 않고, 그 음악이 멈추면 시작한다(효과음은 늘 낸다).
 *
 * 정원 곡은 끝나면 처음부터 다시 돌고, 증명 화면에 다녀와도 멈췄던 자리에서 이어진다.
 * 증명 곡은 판이 바뀌어도 끊지 않고 끝까지 튼 다음 다음 곡으로 넘어간다. 판은 금방 끝나서, 판마다 곡을 바꾸면
 * 곡의 앞머리만 되풀이해 듣게 된다. 정원에 다녀오면 다음 곡부터 튼다.
 * 보스 판에 들어가면 틀던 증명 곡을 내리고 보스 곡을 틀고, 보스 판에서 나오면 다시 증명 곡이나 정원 곡으로 돌아간다.
 * 설정에서 곡을 골랐으면([choice]) 보스 판에서도 증명 곡을 돌려 틀거나, 증명 화면 내내 고른 한 곡만 되풀이해 튼다.
 */
actual class GardenAudio private constructor(context: Context) {
    private val app = context.applicationContext
    private val audio = Handler(HandlerThread("garden-audio").apply { start() }.looper)
    private val manager = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val sounds: Map<Sfx, Int> = Sfx.entries.associateWith { pool.load(app, it.res, 1) }

    private var player: MediaPlayer? = null

    /** [player] 에 올라 있는 곡. */
    private var current: Int? = null
    private var scene: Scene? = null
    private var foreground = false
    private var gardenPosition = 0
    private var puzzleIndex = -1
    private var bossIndex = -1

    /** 줄이며 내리는 중인 곡의 수. 그동안에는 시스템이 "음악이 나오는 중"이라고 답한다. */
    private var fading = 0

    /** 이때까지는 시스템이 말하는 "음악이 나오는 중"을 우리 곡의 것으로 친다. */
    private var oursUntil = 0L
    private val recheck = Runnable { refresh() }

    @Volatile private var music = true
    @Volatile private var picked: MusicChoice = MusicChoice.Auto
    @Volatile private var sound = true
    private var previewing: Track? = null

    actual var musicOn: Boolean
        get() = music
        set(value) {
            audio.post {
                if (music == value) return@post
                music = value
                refresh()
            }
        }

    /** 증명 화면에서 틀 곡. 증명 화면에서 바꾸면 틀던 곡을 내리고 바로 고른 곡을 튼다. */
    actual var choice: MusicChoice
        get() = picked
        set(value) {
            audio.post {
                if (picked == value) return@post
                picked = value
                refresh()
            }
        }

    /**
     * 설정의 곡 고르는 창에서 미리 들어 보는 곡. null 이 아니면 어느 화면에서든 그 곡을 되풀이해 튼다(배경음악이 켜져 있을 때).
     * 창을 닫으면 null 로 되돌리고, 그러면 그 화면의 곡(설정 탭은 정원 곡)이 멈췄던 자리에서 이어진다.
     */
    actual fun preview(track: Track?) {
        audio.post {
            if (previewing == track) return@post
            previewing = track
            refresh()
        }
    }

    actual var soundOn: Boolean
        get() = sound
        set(value) {
            sound = value
        }

    /** 지금 화면. 콘텐츠를 읽는 동안에는 null 이고 아무것도 틀지 않는다. */
    actual fun setScene(next: Scene?) {
        audio.post {
            if (scene == next) return@post
            scene = next
            refresh()
        }
    }

    /** Activity 가 보이는 동안만 소리를 낸다. 홈으로 나가거나 화면을 끄면 멈추고, 돌아오면 그 자리에서 잇는다. */
    actual fun setForeground(on: Boolean) {
        audio.post {
            if (foreground == on) return@post
            foreground = on
            refresh()
        }
    }

    actual fun play(sfx: Sfx) {
        val id = sounds[sfx] ?: return
        audio.post {
            if (sound && foreground) pool.play(id, SFX_VOLUME, SFX_VOLUME, 1, 0, 1f)
        }
    }

    private fun refresh() {
        val choice = picked
        val want: Int? = when {
            !music || !foreground && player == null -> null
            previewing != null -> previewing?.res
            scene == Scene.GARDEN -> R.raw.bgm_garden
            scene == null -> null
            choice is MusicChoice.Only -> choice.track.res
            scene == Scene.BOSS && choice == MusicChoice.Auto -> current?.takeIf { it in BOSS_TRACKS } ?: BOSS_TRACKS.after(bossIndex)
            else -> current?.takeIf { it in PUZZLE_TRACKS } ?: PUZZLE_TRACKS.after(puzzleIndex)
        }
        // 다른 앱이 음악을 틀고 있으면 끼어들지 않는다.
        // `isMusicActive` 는 이 앱의 곡이 나오는 동안에도 참이다. 그래서 우리 곡이 나오고 있거나 줄이며 내리는 중이면
        // 다른 앱의 것으로 치지 않는다(치면 곡이 나오던 화면에서 다른 화면으로 갈 때 다음 곡이 시작되지 않는다).
        // 곡을 멈추거나 내린 바로 뒤에도 시스템은 잠깐 "나오는 중"이라고 답한다(앱 언어를 바꿔 화면이 다시 만들어질 때).
        // 그 잠깐도 우리 것으로 친다.
        val playing = runCatching { player?.isPlaying == true }.getOrDefault(false)
        val ours = playing || fading > 0 || SystemClock.uptimeMillis() < oursUntil
        val othersPlaying = !ours && manager.isMusicActive
        if (playing) oursUntil = SystemClock.uptimeMillis() + OURS_GRACE_MS
        // 다른 앱의 음악에 양보했으면 조금 뒤에 다시 본다. 그 음악이 멈추면 화면을 옮기지 않아도 우리 곡이 나온다.
        audio.removeCallbacks(recheck)
        if (othersPlaying && want != null && foreground) audio.postDelayed(recheck, RECHECK_MS)
        if (want != current) {
            close()
            if (want != null && foreground && !othersPlaying) open(want)
        }
        val p = player ?: return
        runCatching {
            if (foreground) {
                if (!p.isPlaying && !othersPlaying) p.start()
            } else if (p.isPlaying) {
                p.pause()
            }
        }
    }

    /** 돌려 트는 곡 가운데 다음에 틀 곡. 차례는 실제로 틀 때([open]) 넘어간다. */
    private fun List<Int>.after(index: Int): Int = this[(index + 1) % size]

    private fun open(@RawRes res: Int) {
        val p = runCatching { MediaPlayer.create(app, res, attributes, manager.generateAudioSessionId()) }.getOrNull() ?: return
        player = p
        current = res
        if (res == R.raw.bgm_garden) {
            p.isLooping = true
            if (gardenPosition > 0) runCatching { p.seekTo(gardenPosition) }
        } else {
            if (res in BOSS_TRACKS) bossIndex = BOSS_TRACKS.indexOf(res) else puzzleIndex = PUZZLE_TRACKS.indexOf(res)
            // 증명 곡과 보스 곡은 끝나면 다음 곡으로 넘어간다.
            p.setOnCompletionListener {
                if (player === it) {
                    oursUntil = SystemClock.uptimeMillis() + OURS_GRACE_MS
                    player = null
                    current = null
                    it.release()
                    refresh()
                }
            }
        }
        fade(p, from = 0f, to = MUSIC_VOLUME, ms = FADE_IN_MS, then = {})
    }

    /** 틀던 곡을 짧게 줄이며 내린다. 정원 곡은 멈춘 자리를 적어 둔다. */
    private fun close() {
        val p = player ?: return
        if (current == R.raw.bgm_garden) gardenPosition = runCatching { p.currentPosition }.getOrDefault(0)
        player = null
        current = null
        p.setOnCompletionListener(null)
        if (runCatching { p.isPlaying }.getOrDefault(false)) {
            fading++
            fade(p, from = MUSIC_VOLUME, to = 0f, ms = FADE_OUT_MS, then = {
                fading--
                p.release()
            })
        } else {
            p.release()
        }
    }

    private fun fade(p: MediaPlayer, from: Float, to: Float, ms: Long, then: () -> Unit) {
        val steps = (ms / FADE_STEP_MS).toInt().coerceAtLeast(1)
        fun step(i: Int) {
            val v = from + (to - from) * i / steps
            val alive = runCatching { p.setVolume(v, v) }.isSuccess
            if (i == steps || !alive) then() else audio.postDelayed({ step(i + 1) }, FADE_STEP_MS)
        }
        step(0)
    }

    actual companion object {
        /** 증명 화면에서 돌려 트는 곡. */
        private val PUZZLE_TRACKS = Track.entries.filter { !it.boss }.map { it.res }

        /** 보스 판에서 돌려 트는 곡. */
        private val BOSS_TRACKS = Track.entries.filter { it.boss }.map { it.res }

        // 배경음악은 효과음과 말소리(TalkBack)를 가리지 않게 낮게 깐다.
        private const val MUSIC_VOLUME = 0.55f
        private const val SFX_VOLUME = 0.8f
        private const val FADE_IN_MS = 700L
        private const val FADE_OUT_MS = 300L
        private const val FADE_STEP_MS = 50L
        private const val OURS_GRACE_MS = 1500L
        private const val RECHECK_MS = 3000L

        private var instance: GardenAudio? = null

        actual fun get(context: Context): GardenAudio = instance ?: GardenAudio(context).also { instance = it }
    }
}

/** 소리 파일 이름에서 `R.raw` 의 번호. 파일은 `src/androidMain/res/raw` 에 있다. */
private val RAW: Map<String, Int> = mapOf(
    "bgm_garden" to R.raw.bgm_garden,
    "bgm_puzzle_numbers" to R.raw.bgm_puzzle_numbers,
    "bgm_puzzle_invention" to R.raw.bgm_puzzle_invention,
    "bgm_puzzle_greenhouse" to R.raw.bgm_puzzle_greenhouse,
    "bgm_puzzle_rain" to R.raw.bgm_puzzle_rain,
    "bgm_puzzle_clockwork" to R.raw.bgm_puzzle_clockwork,
    "bgm_puzzle_compass" to R.raw.bgm_puzzle_compass,
    "bgm_puzzle_paper" to R.raw.bgm_puzzle_paper,
    "bgm_puzzle_study" to R.raw.bgm_puzzle_study,
    "bgm_puzzle_chalk" to R.raw.bgm_puzzle_chalk,
    "bgm_puzzle_phase" to R.raw.bgm_puzzle_phase,
    "bgm_puzzle_lantern" to R.raw.bgm_puzzle_lantern,
    "bgm_puzzle_axioms" to R.raw.bgm_puzzle_axioms,
    "bgm_puzzle_morning" to R.raw.bgm_puzzle_morning,
    "bgm_boss_theorem" to R.raw.bgm_boss_theorem,
    "bgm_boss_lemma" to R.raw.bgm_boss_lemma,
    "sfx_card" to R.raw.sfx_card,
    "sfx_ok" to R.raw.sfx_ok,
    "sfx_bad" to R.raw.sfx_bad,
    "sfx_clear" to R.raw.sfx_clear,
)

/** 곡과 효과음의 `R.raw` 번호. 목록에 곡을 더했는데 여기에 없으면 앱을 켤 때 바로 드러난다. */
private val Track.res: Int get() = RAW.getValue(file)
private val Sfx.res: Int get() = RAW.getValue(file)
