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
 * 상태 표시줄의 글자색. 앱은 밝은 테마로 고정이라 보통은 어두운 글자이고, 하늘이 보이는 화면에서만 밝은 글자로 바꾼다
 * (안드로이드의 `enableGardenEdgeToEdge` 와 `LightIconsOnSky`).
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
