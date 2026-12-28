package org.comseung.mylean.engine.lean

import android.content.Context
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.RecoveringProofEngine

/**
 * 폰 안 Lean 으로 도는 [ProofEngine].
 *
 * 세 겹이다. 맨 아래는 `:lean` 프로세스가 자식으로 띄운 Lean 게임 서버(garden-server)이고, 표준 입출력으로 JSON 줄을 받는다.
 * 그 위에서 [LeanServiceConnector] 가 Binder 로 같은 줄을 나르고, 맨 위의 [RecoveringProofEngine] 이
 * 서버가 죽거나 멈췄을 때 다시 띄워 두었던 수를 재생한다. 화면은 엔진이 죽었다 살아난 것을 모른다.
 */
object NativeLeanEngine {

    fun create(context: Context): ProofEngine = RecoveringProofEngine(LeanServiceConnector(context))

    /** 측정과 테스트용: 연결하는 쪽을 따로 쥐고 싶을 때. */
    fun create(connector: LeanServiceConnector): RecoveringProofEngine = RecoveringProofEngine(connector)
}
