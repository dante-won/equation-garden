package org.comseung.mylean.review

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comseung.mylean.core.game.ReviewAsk
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.SettingKeys

/**
 * Play 의 리뷰 창. 언제 청할지는 [ReviewAsk] 가 정하고, 여기서는 Play 에 청하기만 한다.
 *
 * 창은 Play 스토어 앱이 띄우고 별점과 글도 Play 가 받는다. 앱은 네트워크를 쓰지 않고 권한도 늘지 않는다.
 * Play 스토어가 없는 기기(에뮬레이터, 따로 깐 APK)에서는 청하는 데 실패하고, 그때는 아무 일도 일어나지 않는다.
 * 창이 실제로 떴는지는 Play 가 알려 주지 않는다. 청한 것만 세어 둔다.
 */
actual object ReviewPrompt {
    actual suspend fun askIfDue(context: Context, store: ProgressStore, stage: Stage, firstClear: Boolean, cleared: Int) {
        // 창은 Activity 위에 뜬다. 화면에서 부르므로 context 는 Activity(를 감싼 것)다.
        val activity = context.findActivity() ?: return
        val asks = store.setting(SettingKeys.REVIEW_ASKS)?.toIntOrNull() ?: 0
        val last = store.setting(SettingKeys.REVIEW_LAST_ASKED)?.toLongOrNull()
        val now = System.currentTimeMillis()
        if (!ReviewAsk.due(stage, firstClear, cleared, asks, last, now)) return
        try {
            val manager = ReviewManagerFactory.create(activity.applicationContext)
            val info = manager.requestReview()
            store.putSetting(SettingKeys.REVIEW_ASKS, (asks + 1).toString())
            store.putSetting(SettingKeys.REVIEW_LAST_ASKED, now.toString())
            withContext(Dispatchers.Main) { manager.launchReview(activity, info) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Play 스토어가 없거나 닿지 않는다. 다음 보스 판에서 다시 청한다.
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
