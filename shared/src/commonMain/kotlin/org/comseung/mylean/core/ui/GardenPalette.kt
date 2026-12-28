package org.comseung.mylean.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 카드와 증명 화면의 색. 색 하나가 종류 하나다(화면 설계의 "카드 규칙").
 * 증명 화면은 식이 잘 읽히도록 다크 테마에서도 이 밝은 색을 그대로 쓴다.
 */
object GardenPalette {
    /** 화면 바탕과 글자 */
    val Ground = Color(0xFFF4F7EE)
    val Ink = Color(0xFF14231A)
    val InkSoft = Color(0xFF3D4C42)
    val Mute = Color(0xFF56685B)
    val Soft = Color(0xFFE2EBDA)
    val Line = Color(0xFFC9D4C3)
    val Panel = Color(0xFFFFFFFF)

    /** 목표 패널의 진한 초록 한 판 */
    val Deep = Color(0xFF163D2B)
    val OnDeep = Color(0xFFF1F8EF)
    val OnDeepMute = Color(0xFFA8C9B3)

    // 아이콘, 로딩 화면, 아래 탭의 색: 남보라 밤에 민트 잎과 노란 등호.
    val Night = Color(0xFF1B1F52)
    val NightChip = Color(0xFF353B90)
    val Mint = Color(0xFF6EE7B7)
    val OnNightMute = Color(0xFF9AA0D6)
    val DeepChip = Color(0xFF22513A)

    /** 정리: 잎 초록 */
    val Leaf = Color(0xFF2E7B4D)
    /** 씨앗(공리): 흙 갈색 */
    val Seed = Color(0xFF8F5F36)
    /** 가정: 회녹색 */
    val Hyp = Color(0xFF5C6B61)
    /** 내 정리: 보라 */
    val Custom = Color(0xFF7D47B8)
    /** 「정돈」: 해바라기 노랑 */
    val Tidy = Color(0xFFC98F00)
    /** 택틱: 하늘 파랑 */
    val Tactic = Color(0xFF2F55C4)
    val TacticSoft = Color(0xFFE9EEFC)
    /** 적용 버튼과 바뀔 자리 표시: 해 노랑 */
    val Sun = Color(0xFFF2B419)
    val OnSun = Color(0xFF2B2000)
    val Error = Color(0xFFC93C34)
    val Locked = Color(0xFFD5DDD0)
    val OnLocked = Color(0xFF6C7A70)
}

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
