package org.comseung.mylean.platform

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import org.comseung.mylean.core.data.GardenDatabase
import org.comseung.mylean.core.data.WorldsRepository
import org.comseung.mylean.core.data.create
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.ios.IosBundle
import platform.Foundation.NSBundle
import kotlin.experimental.ExperimentalNativeApi
import kotlin.time.TimeSource

// 화면 코드가 플랫폼에 묻는 것(Platform.kt)의 iOS 쪽.

/** iOS 에는 안드로이드의 Context 같은 것이 없다. 앱에 하나뿐인 값([IosContext])이 그 자리를 채운다. */
actual abstract class PlatformContext

object IosContext : PlatformContext()

actual val LocalPlatformContext: ProvidableCompositionLocal<PlatformContext> = staticCompositionLocalOf { IosContext }

/** Info.plist 의 버전(CFBundleShortVersionString). */
actual fun PlatformContext.appVersionName(): String =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String).orEmpty()

@OptIn(ExperimentalNativeApi::class)
actual fun PlatformContext.isDebuggable(): Boolean = Platform.isDebugBinary

/** 앱 묶음의 `worlds.json` 과 번역(`text/worlds_text_<언어>.json`)을 읽는다. */
actual suspend fun loadWorlds(context: PlatformContext, language: String): Worlds? = WorldsRepository(IosBundle.resources).load(language)

/** Application Support 아래의 `garden.db`. */
actual fun openGardenDatabase(context: PlatformContext): GardenDatabase = GardenDatabase.create()

/**
 * 앱 안의 Lean 엔진을 만드는 법. iOS 앱(`:iosApp`)이 켜질 때 넣는다(`Main.kt` 의 `installIosEngine`).
 *
 * 엔진(`:engine:ios`)은 C 로 된 Lean 서버와 이어져 있어서 Mac 에서만 컴파일된다. 이 모듈이 그것에 기대지 않아야
 * 이 모듈의 iOS 쪽 코드가 Windows 와 Linux 에서도 컴파일된다(`./gradlew :shared:compileKotlinIosSimulatorArm64`).
 * 그래서 엔진을 여기서 직접 만들지 않고 앱이 넣어 준 것을 부른다.
 */
var iosEngineFactory: (() -> ProofEngine)? = null

actual fun createNativeEngine(context: PlatformContext): ProofEngine =
    (iosEngineFactory ?: error("iosEngineFactory 를 넣지 않았음(iosApp 의 installIosEngine)"))()

private val start = TimeSource.Monotonic.markNow()

/** 앱이 뜬 뒤로 흐른 시간(밀리초). */
actual fun uptimeMillis(): Long = start.elapsedNow().inWholeMilliseconds

/** iOS 에서는 화면 왼쪽 가장자리에서 미는 "뒤로" 동작을 받는다. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = androidx.compose.ui.backhandler.BackHandler(enabled, onBack)

/** 키보드 높이로 안다. */
actual val WindowInsets.Companion.isImeVisible: Boolean
    @Composable get() = WindowInsets.ime.getBottom(LocalDensity.current) > 0

/** iOS 에서는 지금 자리와 같게 본다. */
actual val WindowInsets.Companion.imeAnimationTarget: WindowInsets
    @Composable get() = WindowInsets.ime
