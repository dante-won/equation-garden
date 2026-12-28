package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind

/**
 * Play 의 리뷰 창을 언제 청할지. 창을 실제로 띄울지는 Play 가 정하고(한 사람에게 보이는 횟수에 Play 의 한도가 있다),
 * 여기서는 청하는 때를 좁힌다: 보스 판을 처음 깨고 나갈 때, 충분히 해 본 뒤에, 드물게.
 *
 * Play 의 지침대로 창 앞에 "마음에 드시나요?" 같은 물음을 두지 않고, 단추로 부르지도 않는다.
 */
object ReviewAsk {
    /** 이만큼은 깬 뒤에 청한다. 입문과 씨앗(10판)을 지나 덧셈 보스가 첫 기회다. */
    const val MIN_CLEARED = 15

    /** 한 번 청한 뒤 다시 청하기까지의 간격. */
    const val GAP_MS = 30L * 24 * 60 * 60 * 1000

    /** 모두 합쳐 청하는 횟수. */
    const val MAX_ASKS = 3

    fun due(stage: Stage, firstClear: Boolean, cleared: Int, asks: Int, lastAskedAt: Long?, now: Long): Boolean =
        stage.kind == StageKind.BOSS &&
            firstClear &&
            cleared >= MIN_CLEARED &&
            asks < MAX_ASKS &&
            (lastAskedAt == null || now - lastAskedAt >= GAP_MS)
}
