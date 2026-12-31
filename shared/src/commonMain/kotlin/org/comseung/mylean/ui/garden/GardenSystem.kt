package org.comseung.mylean.ui.garden

import androidx.compose.runtime.Composable

/*
 * 정원 화면이 기기에 묻는 것(지금 시각, 애니메이션 줄이기 설정, 상태 표시줄의 아이콘 색).
 * 실제 일은 플랫폼마다 한다: GardenSystem.android.kt, GardenSystem.ios.kt.
 */

/** 폰의 지금 시각을 0~24 의 수로. 6.5 는 6시 30분. */
expect fun deviceHour(): Float

/** 시스템의 "애니메이션 삭제"(안드로이드), "동작 줄이기"(iOS) 설정. */
@Composable
expect fun rememberReduceMotion(): Boolean

/**
 * 하늘은 어느 시각에도 위쪽이 짙어서, 상태 표시줄의 아이콘을 밝은 색으로 바꿔 둔다.
 * 정원에서 지도로 넘어갈 때 두 화면이 잠깐 함께 있으므로 쓰는 화면 수를 세어, 마지막 화면이 떠날 때만 되돌린다.
 */
@Composable
internal expect fun LightIconsOnSky()

/**
 * 앱의 테마가 어두운지를 기기에 알린다. 어두운 테마에서는 상태 표시줄의 아이콘이 밝은 색이 된다.
 * 하늘이 보이는 화면([LightIconsOnSky])은 어느 테마에서든 밝은 아이콘이다.
 */
@Composable
internal expect fun SystemBarIcons(darkTheme: Boolean)
