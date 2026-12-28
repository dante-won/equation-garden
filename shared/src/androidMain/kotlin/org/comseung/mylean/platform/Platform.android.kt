package org.comseung.mylean.platform

import android.content.pm.ApplicationInfo
import android.os.SystemClock
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imeAnimationTarget as androidImeAnimationTarget
import androidx.compose.foundation.layout.isImeVisible as androidIsImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.ui.platform.LocalContext
import org.comseung.mylean.core.data.GardenDatabase
import org.comseung.mylean.core.data.WorldsRepository
import org.comseung.mylean.core.data.create
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.lean.NativeLeanEngine

// 화면 코드가 플랫폼에 묻는 것(Platform.kt)의 안드로이드 쪽.

actual typealias PlatformContext = android.content.Context

actual val LocalPlatformContext: ProvidableCompositionLocal<PlatformContext> get() = LocalContext

actual fun PlatformContext.appVersionName(): String =
    runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()

actual fun PlatformContext.isDebuggable(): Boolean = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

/** 에셋의 `worlds.json` 과 번역(`text/worlds_text_<언어>.json`)을 읽는다. 에셋은 `:app` 이 넣는다. */
actual suspend fun loadWorlds(context: PlatformContext, language: String): Worlds? = WorldsRepository(context).load(language)

actual fun openGardenDatabase(context: PlatformContext): GardenDatabase = GardenDatabase.create(context)

// 엔진은 앱이 떠 있는 동안 살아 있으므로 Activity 가 아니라 앱의 Context 를 쥐게 한다.
actual fun createNativeEngine(context: PlatformContext): ProofEngine = NativeLeanEngine.create(context.applicationContext)

actual fun uptimeMillis(): Long = SystemClock.uptimeMillis()

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = androidx.activity.compose.BackHandler(enabled, onBack)

actual val WindowInsets.Companion.isImeVisible: Boolean
    @OptIn(ExperimentalLayoutApi::class)
    @Composable get() = androidIsImeVisible

actual val WindowInsets.Companion.imeAnimationTarget: WindowInsets
    @OptIn(ExperimentalLayoutApi::class)
    @Composable get() = androidImeAnimationTarget
