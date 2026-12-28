package org.comseung.mylean.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * 등식 정원의 Material 3 테마. 지금은 색 틀만 잡아 둔다.
 * 카드·슬롯 같은 공통 부품은 5단계에서 이 모듈에 더한다.
 */

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB2F1B5),
    onPrimaryContainer = Color(0xFF00210A),
    secondary = Color(0xFF7A5900),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDEA0),
    onSecondaryContainer = Color(0xFF261A00),
    background = Color(0xFFFBFDF6),
    onBackground = Color(0xFF1A1C19),
    surface = Color(0xFFFBFDF6),
    onSurface = Color(0xFF1A1C19),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF97D59B),
    onPrimary = Color(0xFF003915),
    primaryContainer = Color(0xFF145224),
    onPrimaryContainer = Color(0xFFB2F1B5),
    secondary = Color(0xFFF5BF48),
    onSecondary = Color(0xFF402D00),
    secondaryContainer = Color(0xFF5C4300),
    onSecondaryContainer = Color(0xFFFFDEA0),
    background = Color(0xFF121411),
    onBackground = Color(0xFFE2E3DD),
    surface = Color(0xFF121411),
    onSurface = Color(0xFFE2E3DD),
)

@Composable
fun GardenTheme(
    // 첫 출시는 밝은 테마로 고정한다. 정원, 인벤토리, 증명 화면이 GardenPalette 의 고정색이라
    // 시스템을 따르면 정보 탭만 어두워진다. 어두운 색을 다 만든 뒤에 isSystemInDarkTheme() 로 돌린다.
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
