package org.comseung.mylean.audio


/*
 * 곡과 효과음의 목록, 무엇을 틀지 고르는 값. 소리를 실제로 내는 쪽([GardenAudio])은 플랫폼마다 따로 있다
 * (src/androidMain 과 src/iosMain 의 GardenAudio). 이 파일은 둘이 같이 쓴다.
 *
 * 소리 파일은 이름([Track.file], [Sfx.file])으로 가리킨다. 안드로이드는 `src/androidMain/res/raw/<이름>.ogg` 를 틀고,
 * iOS 는 빌드할 때 그 파일을 .m4a 로 바꿔 앱 묶음의 `audio` 폴더에 넣은 것을 튼다.
 */

/**
 * 배경음악이 깔리는 곳. 정원 쪽 화면(정원, 지도, 인벤토리, 정보)은 한 곡을 이어서 틀고, 증명 화면은 여러 곡을 돌려 튼다.
 * 보스 판은 증명 화면이지만 제 곡들을 따로 돌려 튼다.
 */
enum class Scene { GARDEN, PUZZLE, BOSS }

/** 정원 쪽 화면에서 이어 트는 곡의 파일 이름. */
const val GARDEN_TRACK_FILE = "bgm_garden"

/**
 * 증명 화면과 보스 판에서 트는 곡, 트는 순서대로. [key] 는 설정에 저장하는 이름이라 바꾸지 않는다.
 * [title] 은 곡 이름이고 번역하지 않는다. 곡을 더하거나 바꾸면 `tools/audio/README.md` 의 표도 함께 고친다.
 */
enum class Track(val key: String, val file: String, val title: String, val boss: Boolean = false) {
    NUMBERS("puzzle_numbers", "bgm_puzzle_numbers", "Quiet Numbers"),
    INVENTION("puzzle_invention", "bgm_puzzle_invention", "Two-Part Invention"),
    GREENHOUSE("puzzle_greenhouse", "bgm_puzzle_greenhouse", "Greenhouse Glass"),
    RAIN("puzzle_rain", "bgm_puzzle_rain", "Rain on the Window"),
    CLOCKWORK("puzzle_clockwork", "bgm_puzzle_clockwork", "Clockwork Garden"),
    COMPASS("puzzle_compass", "bgm_puzzle_compass", "Slow Compass"),
    PAPER("puzzle_paper", "bgm_puzzle_paper", "Paper Lanterns"),
    STUDY("puzzle_study", "bgm_puzzle_study", "Study Window"),
    CHALK("puzzle_chalk", "bgm_puzzle_chalk", "Chalk Dust"),
    PHASE("puzzle_phase", "bgm_puzzle_phase", "Phase Patterns"),
    LANTERN("puzzle_lantern", "bgm_puzzle_lantern", "Lantern Glow"),
    AXIOMS("puzzle_axioms", "bgm_puzzle_axioms", "Evening Axioms"),
    MORNING("puzzle_morning", "bgm_puzzle_morning", "Morning Proof"),
    THEOREM("boss_theorem", "bgm_boss_theorem", "Final Theorem", boss = true),
    LEMMA("boss_lemma", "bgm_boss_lemma", "Last Lemma", boss = true),
}

/**
 * 증명 화면에서 무슨 곡을 틀지(설정의 "증명 화면의 곡"). 보스 곡이 산만하다는 리뷰(2026-12)를 받고 넣었다.
 * [key] 가 저장되는 값이다([of] 로 되읽는다). 정원 쪽 화면의 곡은 이것과 상관없이 늘 정원 곡이다.
 */
sealed interface MusicChoice {
    val key: String?

    /** 증명 곡을 돌려 틀고, 보스 판에서는 보스 곡을 돌려 튼다. */
    data object Auto : MusicChoice {
        override val key: String? = null
    }

    /** 보스 판에서도 증명 곡을 돌려 튼다. */
    data object Calm : MusicChoice {
        override val key: String = "calm"
    }

    /** 증명 화면과 보스 판에서 이 곡만 되풀이해 튼다. */
    data class Only(val track: Track) : MusicChoice {
        override val key: String get() = track.key
    }

    companion object {
        /** 고를 수 있는 것 전부, 보이는 순서대로. */
        val all: List<MusicChoice> = listOf(Auto, Calm) + Track.entries.map(::Only)

        /** 저장된 값을 되읽는다. 모르는 값(없어진 곡)은 [Auto] 로 친다. */
        fun of(key: String?): MusicChoice = all.firstOrNull { it.key == key } ?: Auto
    }
}

/** 증명 화면의 효과음. 소리는 `tools/audio/make_sfx.py` 로 만들었다. */
enum class Sfx(val file: String) {
    /** 조립대에 택틱이나 카드를 올렸다. */
    CARD("sfx_card"),

    /** 둔 수가 통했다. */
    OK("sfx_ok"),

    /** 둔 수가 통하지 않았다. */
    BAD("sfx_bad"),

    /** 판을 깼다. */
    CLEAR("sfx_clear"),
}
