package org.comseung.mylean.review

import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.platform.PlatformContext

/**
 * 스토어의 리뷰 창(안드로이드는 Play, iOS 는 App Store). 언제 청할지는 `core:game` 의 `ReviewAsk` 가 정하고,
 * 플랫폼 쪽은 스토어에 청하기만 한다.
 */
expect object ReviewPrompt {
    suspend fun askIfDue(context: PlatformContext, store: ProgressStore, stage: Stage, firstClear: Boolean, cleared: Int)
}
