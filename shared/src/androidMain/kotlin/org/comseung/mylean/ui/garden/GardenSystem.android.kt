package org.comseung.mylean.ui.garden

import android.content.ContentResolver
import android.database.ContentObserver
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Calendar

// 정원 화면이 기기에 묻는 것(GardenSystem.kt)의 안드로이드 쪽.

/**
 * 화면을 가장자리까지 쓰고, 상태 표시줄의 아이콘을 앱의 테마에 맞춘다: 밝은 테마에서는 어두운 아이콘, 어두운 테마에서는 밝은 아이콘.
 * 기본값(`enableEdgeToEdge()`)은 앱이 아니라 시스템의 다크 모드를 따르므로, 설정 탭에서 시스템과 다른 테마를 고르면
 * 인벤토리, 설정, 증명 화면의 바탕 위에서 시계와 아이콘이 보이지 않는다. 테마는 [SystemBarIcons] 가 알려 준다.
 */
fun ComponentActivity.enableGardenEdgeToEdge() =
    if (appDark) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)),
        )
    } else {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT))
    }

/** 앱의 테마가 어두운지. [SystemBarIcons] 가 넣는다. */
private var appDark = false

@Composable
internal actual fun SystemBarIcons(darkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, darkTheme) {
        appDark = darkTheme
        // 하늘이 보이는 화면이 떠 있으면 그 화면의 밝은 아이콘을 그대로 둔다. 그 화면이 떠날 때 이 테마의 것으로 돌아온다.
        if (skyScreens == 0) activity?.enableGardenEdgeToEdge()
        onDispose { }
    }
}

/** 폰의 지금 시각을 0~24 의 수로. 6.5 는 6시 30분. */
actual fun deviceHour(): Float {
    val now = Calendar.getInstance()
    return now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60f + now.get(Calendar.SECOND) / 3600f
}

/**
 * 시스템의 "애니메이션 삭제"(접근성) 설정. 켜져 있으면 애니메이터 배율이 0 이 된다.
 *
 * 설정 앱에 다녀오면 화면이 다시 앞으로 올 때(ON_RESUME) 값을 새로 읽는다. 설정 변경 알림(ContentObserver)은
 * 기기에 따라 오지 않아서 그것만 믿지 않는다.
 */
@Composable
actual fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    val lifecycleOwner = LocalLifecycleOwner.current
    var reduced by remember { mutableStateOf(readReduceMotion(resolver)) }
    DisposableEffect(resolver, lifecycleOwner) {
        val onResume = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reduced = readReduceMotion(resolver)
        }
        val onChange = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readReduceMotion(resolver)
            }
        }
        lifecycleOwner.lifecycle.addObserver(onResume)
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, onChange)
        reduced = readReduceMotion(resolver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(onResume)
            resolver.unregisterContentObserver(onChange)
        }
    }
    return reduced
}

private fun readReduceMotion(resolver: ContentResolver): Boolean =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * 하늘은 어느 시각에도 위쪽이 짙어서, 상태 표시줄의 아이콘을 밝은 색으로 바꿔 둔다.
 * 정원에서 지도로 넘어갈 때 두 화면이 잠깐 함께 있으므로 쓰는 화면 수를 세어, 마지막 화면이 떠날 때만 되돌린다.
 */
@Composable
internal actual fun LightIconsOnSky() {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity) {
        if (skyScreens++ == 0) {
            activity.enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        }
        onDispose {
            if (--skyScreens == 0) activity.enableGardenEdgeToEdge()
        }
    }
}

private var skyScreens = 0
