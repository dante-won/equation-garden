package org.comseung.mylean.ui.dev

import androidx.compose.runtime.Composable
import org.comseung.mylean.ui.GardenContainer

/*
 * 개발자 메뉴에서 플랫폼마다 다른 화면. 디버그 빌드에서만 들어올 수 있고 문구는 번역하지 않는다.
 * 안드로이드에는 폰 안 lean 실행 파일을 직접 돌리는 실험 둘이 더 있다(DevMenuScreen.kt, LeanCheckScreen.kt). iOS 쪽은 DevScreens.ios.kt.
 */

@Composable
expect fun DevMenuScreen(
    container: GardenContainer?,
    onOpenLeanCheck: () -> Unit,
    onOpenScriptedEngine: () -> Unit,
    onOpenGardenDemo: () -> Unit,
    onOpenSampleInventory: () -> Unit = {},
)

@Composable
expect fun LeanCheckScreen()
