package org.comseung.mylean.ios

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController

/**
 * 상태 표시줄의 글자색. 밝은 테마에서는 어두운 글자이고, 어두운 테마와 하늘이 보이는 화면에서는 밝은 글자다
 * (안드로이드의 `enableGardenEdgeToEdge`, `SystemBarIcons`, `LightIconsOnSky`).
 */
object StatusBar {
    private var controller: Host? = null

    var light: Boolean = false
        set(value) {
            field = value
            controller?.setNeedsStatusBarAppearanceUpdate()
        }

    /** [content] 를 감싸 상태 표시줄의 색을 정하는 뷰 컨트롤러. 창의 맨 위에 둔다. */
    fun host(content: UIViewController): UIViewController = Host(content).also { controller = it }

    @OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
    private class Host(private val content: UIViewController) : UIViewController(nibName = null, bundle = null) {
        override fun viewDidLoad() {
            super.viewDidLoad()
            addChildViewController(content)
            content.view.setFrame(view.bounds)
            content.view.setAutoresizingMask(18u) // 너비와 높이를 따라 늘어난다
            view.addSubview(content.view)
            content.didMoveToParentViewController(this)
        }

        override fun preferredStatusBarStyle(): UIStatusBarStyle =
            if (light) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent
    }
}
