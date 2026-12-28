package org.comseung.mylean.review

import org.comseung.mylean.platform.PlatformContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comseung.mylean.core.game.ReviewAsk
import org.comseung.mylean.core.game.currentTimeMillis
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.SettingKeys
import platform.Foundation.NSBundle
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UIWindowScene

/**
 * App Store 의 리뷰 창. 언제 청할지는 안드로이드와 같이 [ReviewAsk] 가 정하고, 여기서는 iOS 에 청하기만 한다.
 * 창을 실제로 띄울지는 iOS 가 정한다(한 해에 몇 번까지만 띄운다). 청한 것만 세어 둔다.
 */
actual object ReviewPrompt {
    actual suspend fun askIfDue(context: PlatformContext, store: ProgressStore, stage: Stage, firstClear: Boolean, cleared: Int) {
        val asks = store.setting(SettingKeys.REVIEW_ASKS)?.toIntOrNull() ?: 0
        val last = store.setting(SettingKeys.REVIEW_LAST_ASKED)?.toLongOrNull()
        val now = currentTimeMillis()
        if (!ReviewAsk.due(stage, firstClear, cleared, asks, last, now)) return
        store.putSetting(SettingKeys.REVIEW_ASKS, (asks + 1).toString())
        store.putSetting(SettingKeys.REVIEW_LAST_ASKED, now.toString())
        withContext(Dispatchers.Main) {
            // 앱이 아닌 곳(시뮬레이터 테스트의 실행 파일)에는 UIApplication 이 없다. 그때는 청하지 않는다.
            val app: UIApplication? = if (NSBundle.mainBundle.bundleIdentifier == null) null else UIApplication.sharedApplication
            val scene = app?.connectedScenes?.firstOrNull { it is UIWindowScene } as? UIWindowScene
            if (scene != null) SKStoreReviewController.requestReviewInScene(scene)
        }
    }
}
