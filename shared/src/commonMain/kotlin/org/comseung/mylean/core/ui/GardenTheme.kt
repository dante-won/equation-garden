package org.comseung.mylean.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/*
 * 등식 정원의 Material 3 테마와 테마 고르기. 카드와 증명 화면의 색은 GardenPalette.kt 에 있다.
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

// 어두운 테마의 바탕은 [DarkGardenColors] 의 바탕과 같은 초록빛 검정이다. 설정 탭과 창(AlertDialog)이 이 색을 쓴다.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF97D59B),
    onPrimary = Color(0xFF003915),
    primaryContainer = Color(0xFF145224),
    onPrimaryContainer = Color(0xFFB2F1B5),
    secondary = Color(0xFFF5BF48),
    onSecondary = Color(0xFF402D00),
    secondaryContainer = Color(0xFF5C4300),
    onSecondaryContainer = Color(0xFFFFDEA0),
    background = Color(0xFF101613),
    onBackground = Color(0xFFE2E6DF),
    surface = Color(0xFF101613),
    onSurface = Color(0xFFE2E6DF),
    surfaceVariant = Color(0xFF3A463E),
    onSurfaceVariant = Color(0xFFBCC9BE),
    outline = Color(0xFF86948A),
    outlineVariant = Color(0xFF3A463E),
    surfaceContainerLowest = Color(0xFF0B100D),
    surfaceContainerLow = Color(0xFF161D19),
    surfaceContainer = Color(0xFF1B2420),
    surfaceContainerHigh = Color(0xFF242E29),
    surfaceContainerHighest = Color(0xFF2F3A34),
)

/**
 * 설정 탭에서 고르는 화면 테마. 저장되는 값은 [key] 다(`SettingKeys.THEME`): 없음(시스템을 따름), "light", "dark".
 */
enum class ThemeChoice(val key: String?) {
    SYSTEM(null),
    LIGHT("light"),
    DARK("dark"),
    ;

    /** 이 선택에서 어두운 테마인지. [systemDark] 는 기기의 다크 모드다. */
    fun dark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        /** 지금 고른 테마. 저장된 설정을 읽으면 앱(`GardenApp`)이 여기에 넣고, [GardenTheme] 이 따른다. */
        var current: ThemeChoice by mutableStateOf(SYSTEM)

        /** 저장된 값의 선택. 모르는 값은 시스템을 따른다. */
        fun of(key: String?): ThemeChoice = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * 앱의 테마. 고른 것이 없으면 기기의 다크 모드를 따르고, 설정 탭에서 고르면([ThemeChoice.current]) 그것을 따른다.
 * Material 의 색(설정 탭, 창)과 [GardenPalette] 의 색(카드, 증명 화면, 시트)을 함께 바꾼다.
 */
@Composable
fun GardenTheme(
    darkTheme: Boolean = ThemeChoice.current.dark(isSystemInDarkTheme()),
    content: @Composable () -> Unit,
) {
    // 아래의 화면이 색을 읽기 전에 바꿔 둔다. 테마가 바뀌면 색을 읽은 화면이 다시 그려진다.
    val colors = if (darkTheme) DarkGardenColors else LightGardenColors
    if (GardenPalette.colors !== colors) GardenPalette.colors = colors
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
