package org.comseung.mylean.ui.proof

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.comseung.mylean.core.game.HandCard
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.game.TidyKit
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.engine.api.ProofEngine

/**
 * 스테이지 하나를 여는 동안의 ViewModel. 상태 기계는 순수 Kotlin 인 [ProofSession] 에 있고,
 * 여기서는 화면 회전에도 살아남게 붙들고 있다가 나갈 때 Lean 의 상태를 버리게 할 뿐이다.
 * 둔 수는 세션이 한 수마다 저장소에 적으므로, 나갈 때 따로 저장할 것은 없다.
 */
class ProofViewModel(
    engine: ProofEngine,
    worlds: Worlds,
    stage: Stage,
    /** 이 스테이지의 손패. 클리어 기록에서 계산한 인벤토리에서 온다. */
    cards: List<HandCard>,
    /** 풀던 수와 클리어 기록을 적어 두는 곳. */
    store: ProgressStore,
    /** 화면이 사라진 뒤에도 `release` 를 끝까지 보내기 위한, 앱만큼 오래 사는 스코프. */
    private val appScope: CoroutineScope,
    /** 「정돈」에 장착한 카드 가운데 이 스테이지에서 쓸 수 있는 것. */
    tidy: TidyKit = TidyKit.NONE,
    /** 온실에서 증명하는 내 정리. 판을 풀 때는 null. */
    custom: CustomTheorem? = null,
    /** 이 판에서 쓸 수 있는 택틱. 판이 허용하는 것에 플레이어가 풀어 둔 것을 더해서 준다. */
    tactics: List<String> = stage.tactics,
    /** 제한 모드로 여는지. 손패와 택틱, 「정돈」은 부르는 쪽이 이미 줄여서 준다. */
    restricted: Boolean = false,
) : ViewModel() {

    private val session = ProofSession(engine, worlds, stage, cards, store, tidy = tidy, custom = custom, allowed = tactics, restricted = restricted)

    val state: StateFlow<ProofUiState> = session.state
    private val sessionActions = SessionActions(session, viewModelScope)
    val actions: ProofActions = sessionActions

    init {
        // 풀던 수가 저장되어 있으면 그 수에서 이어진다(앱이 죽었다 켜진 뒤에도).
        sessionActions.resume()
    }

    override fun onCleared() {
        appScope.launch { session.close() }
    }
}
