package org.comseung.mylean.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toCValues
import org.comseung.mylean.AppLanguage
import org.comseung.mylean.audio.GardenAudio
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.engine.ios.IosLeanEngine
import org.comseung.mylean.platform.IosContext
import org.comseung.mylean.platform.iosEngineFactory
import org.comseung.mylean.ui.GardenApp
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSStringFromClass
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDelegateProtocol
import platform.UIKit.UIApplicationDelegateProtocolMeta
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationMain
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIResponder
import platform.UIKit.UIResponderMeta
import platform.UIKit.UIScreen
import platform.UIKit.UIWindow

/** 앱의 화면 전체. 테스트도 이것을 그대로 띄운다. */
@Composable
fun IosRoot() {
    installIosEngine()
    // 언어를 바꾸면 화면을 처음부터 다시 만든다(안드로이드에서 Activity 가 다시 만들어지는 것과 같다).
    key(AppLanguage.language) {
        GardenTheme {
            EngineStuckGuard { GardenApp() }
        }
    }
}

/**
 * 화면(:shared)에 앱 안의 Lean 엔진을 만드는 법을 넣는다. 화면이 콘텐츠를 읽기 전에 불려야 하므로 [IosRoot] 가 맨 먼저 부른다.
 * 데이터 묶음은 앱 묶음의 `gardendata` 폴더에 풀린 채로 들어 있다(안드로이드처럼 압축을 풀 일이 없다).
 */
fun installIosEngine() {
    if (iosEngineFactory != null) return
    iosEngineFactory = {
        IosLeanEngine.create(
            dataRoot = IosBundle.resources + "/gardendata",
            workDir = NSTemporaryDirectory() + "garden-pipes",
        )
    }
}

/**
 * iOS 앱의 시작점. 안드로이드의 `MainActivity` 가 하는 일을 한다: 언어를 정하고, 화면(GardenApp)을 올리고,
 * 앱이 앞에 있는 동안만 소리를 낸다. 화면은 전부 Compose 이고 창 하나에 올린다.
 */
@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
class AppDelegate @OverrideInit constructor() : UIResponder(), UIApplicationDelegateProtocol {
    companion object : UIResponderMeta(), UIApplicationDelegateProtocolMeta

    private var _window: UIWindow? = null
    override fun window(): UIWindow? = _window
    override fun setWindow(window: UIWindow?) {
        _window = window
    }

    override fun application(application: UIApplication, didFinishLaunchingWithOptions: Map<Any?, *>?): Boolean {
        AppLanguage.apply()
        val window = UIWindow(frame = UIScreen.mainScreen.bounds)
        window.rootViewController = StatusBar.host(
            ComposeUIViewController {
                IosRoot()
            },
        )
        window.makeKeyAndVisible()
        this.window = window

        val audio = GardenAudio.get(IosContext)
        val center = NSNotificationCenter.defaultCenter
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue) { audio.setForeground(true) }
        center.addObserverForName(UIApplicationWillResignActiveNotification, null, NSOperationQueue.mainQueue) { audio.setForeground(false) }
        return true
    }
}

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
fun main(args: Array<String>) {
    memScoped {
        val argv = (listOf("EquationGarden") + args).map { it.cstr.ptr }.toCValues()
        autoreleasepool {
            UIApplicationMain(args.size + 1, argv, null, NSStringFromClass(AppDelegate))
        }
    }
}
