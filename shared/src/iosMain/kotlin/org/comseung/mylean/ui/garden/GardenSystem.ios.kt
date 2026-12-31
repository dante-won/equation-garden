package org.comseung.mylean.ui.garden

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.comseung.mylean.ios.StatusBar
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitSecond
import platform.Foundation.NSDate
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification

// 정원 화면이 기기에 묻는 것(GardenSystem.kt)의 iOS 쪽.

/** 스토어 그림을 찍을 때 하늘의 시각을 고정한다(테스트가 정한다). 보통은 null 이다. */
var hourForShots: Float? = null

/** 폰의 지금 시각을 0~24 의 수로. 6.5 는 6시 30분. */
actual fun deviceHour(): Float {
    hourForShots?.let { return it }
    val parts = NSCalendar.currentCalendar.components(NSCalendarUnitHour or NSCalendarUnitMinute or NSCalendarUnitSecond, NSDate())
    return parts.hour + parts.minute / 60f + parts.second / 3600f
}

/** 시스템의 "동작 줄이기"(손쉬운 사용) 설정. 설정이 바뀌면 그 자리에서 따라간다. */
@Composable
actual fun rememberReduceMotion(): Boolean {
    var reduced by remember { mutableStateOf(UIAccessibilityIsReduceMotionEnabled()) }
    DisposableEffect(Unit) {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            UIAccessibilityReduceMotionStatusDidChangeNotification, null, NSOperationQueue.mainQueue,
        ) { reduced = UIAccessibilityIsReduceMotionEnabled() }
        onDispose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }
    return reduced
}

/**
 * 하늘은 어느 시각에도 위쪽이 짙어서, 상태 표시줄의 글자를 밝은 색으로 바꿔 둔다.
 * 쓰는 화면 수를 세어, 마지막 화면이 떠날 때만 되돌린다.
 */
@Composable
internal actual fun LightIconsOnSky() {
    DisposableEffect(Unit) {
        if (skyScreens++ == 0) StatusBar.light = true
        onDispose {
            if (--skyScreens == 0) StatusBar.light = appDark
        }
    }
}

private var skyScreens = 0

/** 앱의 테마가 어두운지. [SystemBarIcons] 가 넣는다. */
private var appDark = false

@Composable
internal actual fun SystemBarIcons(darkTheme: Boolean) {
    DisposableEffect(darkTheme) {
        appDark = darkTheme
        // 하늘이 보이는 화면이 떠 있으면 그 화면의 밝은 글자를 그대로 둔다.
        if (skyScreens == 0) StatusBar.light = darkTheme
        onDispose { }
    }
}
