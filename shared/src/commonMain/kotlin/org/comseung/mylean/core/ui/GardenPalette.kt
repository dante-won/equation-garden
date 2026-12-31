package org.comseung.mylean.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 카드와 증명 화면의 색. 색 하나가 종류 하나다(화면 설계의 "카드 규칙").
 *
 * 값은 지금 테마([colors])를 따른다: 밝은 테마는 [LightGardenColors], 어두운 테마는 [DarkGardenColors].
 * [GardenTheme] 이 테마를 정하고, 색을 읽은 화면은 테마가 바뀌면 다시 그려진다(값이 Compose 의 상태다).
 * 그래서 색을 파일 맨 위의 `val` 이나 `remember` 에 담아 두지 않는다. 담아 두면 테마가 바뀌어도 옛 색으로 남는다.
 *
 * 종류의 색(잎 초록, 흙 갈색 ...)은 카드의 띠와 단추의 바탕으로 쓰고 그 위에 흰 글자를 얹는다. 두 테마에서 같다.
 * 같은 색을 바탕 위의 글자나 테두리로 쓸 때는 `...Ink` 를 쓴다. 정원과 지도의 밤하늘 색은 테마를 따르지 않는다.
 */
object GardenPalette {
    var colors: GardenColors by mutableStateOf(LightGardenColors)

    val isDark: Boolean get() = colors.dark

    /** 화면 바탕과 글자 */
    val Ground: Color get() = colors.ground
    val Ink: Color get() = colors.ink
    val InkSoft: Color get() = colors.inkSoft
    val Mute: Color get() = colors.mute
    val Soft: Color get() = colors.soft
    val Line: Color get() = colors.line
    val Panel: Color get() = colors.panel
    /** 글 적는 칸의 바탕과 테두리 */
    val Field: Color get() = colors.field
    val FieldLine: Color get() = colors.fieldLine
    /** 칩과 단추의 옅은 테두리, 구분선 */
    val Edge: Color get() = colors.edge
    /** 시트 안의 가는 줄과 둥근 단추의 바탕 */
    val Rule: Color get() = colors.rule
    /** 시트를 끄는 손잡이 */
    val Grip: Color get() = colors.grip
    /** 칸이 비었을 때의 안내 글과 돋보기 */
    val Hint: Color get() = colors.hint
    val Faint: Color get() = colors.faint
    /** 목표 패널의 진한 초록 한 판. 어두운 테마에서도 진한 초록이고 그 위의 글자는 밝다 */
    val Deep: Color get() = colors.deep
    val OnDeep: Color get() = colors.onDeep
    val OnDeepMute: Color get() = colors.onDeepMute
    /** 밝은 바탕 위에서 글자와 테두리로 쓰는 진한 초록. 어두운 테마에서는 밝은 초록이 된다 */
    val DeepInk: Color get() = colors.deepInk
    /** 초록으로 짚는 칸의 옅은 바탕 */
    val LeafSoft: Color get() = colors.leafSoft
    /** 아이콘, 로딩 화면, 아래 탭의 색: 남보라 밤에 민트 잎과 노란 등호 */
    val Night: Color get() = colors.night
    val NightChip: Color get() = colors.nightChip
    val Mint: Color get() = colors.mint
    val OnNightMute: Color get() = colors.onNightMute
    val DeepChip: Color get() = colors.deepChip
    /** 정리: 잎 초록 */
    val Leaf: Color get() = colors.leaf
    /** 씨앗(공리): 흙 갈색 */
    val Seed: Color get() = colors.seed
    /** 가정: 회녹색 */
    val Hyp: Color get() = colors.hyp
    /** 내 정리: 보라 */
    val Custom: Color get() = colors.custom
    /** 「정돈」: 해바라기 노랑 */
    val Tidy: Color get() = colors.tidy
    /** 택틱: 하늘 파랑 */
    val Tactic: Color get() = colors.tactic
    /** 종류의 색을 바탕 위의 글자와 테두리로 쓸 때. 밝은 테마에서는 위의 색 그대로이고, 어두운 테마에서는 읽히게 밝힌다 */
    val LeafInk: Color get() = colors.leafInk
    val SeedInk: Color get() = colors.seedInk
    val HypInk: Color get() = colors.hypInk
    val CustomInk: Color get() = colors.customInk
    val TidyInk: Color get() = colors.tidyInk
    val TacticInk: Color get() = colors.tacticInk
    val TacticSoft: Color get() = colors.tacticSoft
    val TacticOver: Color get() = colors.tacticOver
    /** 적용 버튼과 바뀔 자리 표시: 해 노랑 */
    val Sun: Color get() = colors.sun
    val OnSun: Color get() = colors.onSun
    /** 힌트 띠: 옅은 해 노랑 바탕과 그 위의 글자 */
    val SunSoft: Color get() = colors.sunSoft
    val OnSunSoft: Color get() = colors.onSunSoft
    val Error: Color get() = colors.error
    val ErrorInk: Color get() = colors.errorInk
    val Locked: Color get() = colors.locked
    val OnLocked: Color get() = colors.onLocked
    /** 온실: 옅은 보라 바탕과 그 테두리 */
    val Wash: Color get() = colors.wash
    val WashEdge: Color get() = colors.washEdge
}

/** 테마 하나의 색. 이름과 뜻은 [GardenPalette] 에 있다. */
class GardenColors(
    val dark: Boolean,
    val ground: Color,
    val ink: Color,
    val inkSoft: Color,
    val mute: Color,
    val soft: Color,
    val line: Color,
    val panel: Color,
    val field: Color,
    val fieldLine: Color,
    val edge: Color,
    val rule: Color,
    val grip: Color,
    val hint: Color,
    val faint: Color,
    val deep: Color,
    val onDeep: Color,
    val onDeepMute: Color,
    val deepInk: Color,
    val leafSoft: Color,
    val night: Color,
    val nightChip: Color,
    val mint: Color,
    val onNightMute: Color,
    val deepChip: Color,
    val leaf: Color,
    val seed: Color,
    val hyp: Color,
    val custom: Color,
    val tidy: Color,
    val tactic: Color,
    val leafInk: Color,
    val seedInk: Color,
    val hypInk: Color,
    val customInk: Color,
    val tidyInk: Color,
    val tacticInk: Color,
    val tacticSoft: Color,
    val tacticOver: Color,
    val sun: Color,
    val onSun: Color,
    val sunSoft: Color,
    val onSunSoft: Color,
    val error: Color,
    val errorInk: Color,
    val locked: Color,
    val onLocked: Color,
    val wash: Color,
    val washEdge: Color,
)

val LightGardenColors = GardenColors(
    dark = false,
    ground = Color(0xFFF4F7EE),
    ink = Color(0xFF14231A),
    inkSoft = Color(0xFF3D4C42),
    mute = Color(0xFF56685B),
    soft = Color(0xFFE2EBDA),
    line = Color(0xFFC9D4C3),
    panel = Color(0xFFFFFFFF),
    field = Color(0xFFFBFCF8),
    fieldLine = Color(0xFFB9C9B1),
    edge = Color(0xFFD3DDCC),
    rule = Color(0xFFE3EADD),
    grip = Color(0xFFC3CFBD),
    hint = Color(0xFF6B7C70),
    faint = Color(0xFF9AA79E),
    deep = Color(0xFF163D2B),
    onDeep = Color(0xFFF1F8EF),
    onDeepMute = Color(0xFFA8C9B3),
    deepInk = Color(0xFF163D2B),
    leafSoft = Color(0xFFE7F1E9),
    night = Color(0xFF1B1F52),
    nightChip = Color(0xFF353B90),
    mint = Color(0xFF6EE7B7),
    onNightMute = Color(0xFF9AA0D6),
    deepChip = Color(0xFF22513A),
    leaf = Color(0xFF2E7B4D),
    seed = Color(0xFF8F5F36),
    hyp = Color(0xFF5C6B61),
    custom = Color(0xFF7D47B8),
    tidy = Color(0xFFC98F00),
    tactic = Color(0xFF2F55C4),
    leafInk = Color(0xFF2E7B4D),
    seedInk = Color(0xFF8F5F36),
    hypInk = Color(0xFF5C6B61),
    customInk = Color(0xFF7D47B8),
    tidyInk = Color(0xFFC98F00),
    tacticInk = Color(0xFF2F55C4),
    tacticSoft = Color(0xFFE9EEFC),
    tacticOver = Color(0xFFDBE4FB),
    sun = Color(0xFFF2B419),
    onSun = Color(0xFF2B2000),
    sunSoft = Color(0xFFFFF6DA),
    onSunSoft = Color(0xFF2B2000),
    error = Color(0xFFC93C34),
    errorInk = Color(0xFFC93C34),
    locked = Color(0xFFD5DDD0),
    onLocked = Color(0xFF6C7A70),
    wash = Color(0xFFF1E9FB),
    washEdge = Color(0xFFCDB6EC),
)

val DarkGardenColors = GardenColors(
    dark = true,
    ground = Color(0xFF101613),
    ink = Color(0xFFE7EEE6),
    inkSoft = Color(0xFFC5D0C6),
    mute = Color(0xFF9DAC9F),
    soft = Color(0xFF232D27),
    line = Color(0xFF37453C),
    panel = Color(0xFF1B2420),
    field = Color(0xFF151C18),
    fieldLine = Color(0xFF4A5A50),
    edge = Color(0xFF34413A),
    rule = Color(0xFF2A352E),
    grip = Color(0xFF4A5A50),
    hint = Color(0xFF8E9E92),
    faint = Color(0xFF6F7F74),
    deep = Color(0xFF1B4732),
    onDeep = Color(0xFFF1F8EF),
    onDeepMute = Color(0xFFA8C9B3),
    deepInk = Color(0xFF8FD3AC),
    leafSoft = Color(0xFF1D3327),
    night = Color(0xFF1B1F52),
    nightChip = Color(0xFF353B90),
    mint = Color(0xFF6EE7B7),
    onNightMute = Color(0xFF9AA0D6),
    deepChip = Color(0xFF2A5E44),
    leaf = Color(0xFF2E7B4D),
    seed = Color(0xFF8F5F36),
    hyp = Color(0xFF5C6B61),
    custom = Color(0xFF7D47B8),
    tidy = Color(0xFFC98F00),
    tactic = Color(0xFF2F55C4),
    leafInk = Color(0xFF6FCB93),
    seedInk = Color(0xFFD9A273),
    hypInk = Color(0xFFA9B8AD),
    customInk = Color(0xFFC29BF0),
    tidyInk = Color(0xFFE9B43A),
    tacticInk = Color(0xFF8FA8FF),
    tacticSoft = Color(0xFF222C4A),
    tacticOver = Color(0xFF2E3B66),
    sun = Color(0xFFF2B419),
    onSun = Color(0xFF2B2000),
    sunSoft = Color(0xFF3A3115),
    onSunSoft = Color(0xFFFFE9A8),
    error = Color(0xFFC93C34),
    errorInk = Color(0xFFFF8A80),
    locked = Color(0xFF2C3630),
    onLocked = Color(0xFF8C9A90),
    wash = Color(0xFF2A2140),
    washEdge = Color(0xFF5A4A86),
)

/** 화면 설계가 정한 크기의 아래 한도. 누를 수 있는 것은 44dp 이상, 카드 안 글자는 13sp 이상. */
object GardenDimens {
    val MinTouch = 44.dp
    val MinText = 13.sp
    val CardWidth = 116.dp

    /**
     * 증명 화면 손패의 카드 폭. 한 줄에 서너 장 보이게 기본보다 좁다(폭 360dp 에서 세 장과 넷째의 끝, 411dp 에서 세 장 반).
     * 13sp 고정폭 글자가 한 줄에 열 자 들어가는 폭이다. 96dp 에서는 아홉 자라 규칙 카드의 `1 = succ 0` 이 두 줄로 갈라지고
     * `add_right_` 가 한 줄에 들지 않았다.
     */
    val HandCardWidth = 104.dp
}
