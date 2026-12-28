package org.comseung.mylean.ui.proof

import org.comseung.mylean.platform.uptimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.comseung.mylean.core.game.BarKey
import org.comseung.mylean.core.game.HandCard
import org.comseung.mylean.core.game.ProofSession
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.engine.api.UseOp

/** 증명 화면에서 플레이어가 할 수 있는 일. 화면은 이 인터페이스만 부른다. */
interface ProofActions {
    fun selectTactic(name: String)
    fun putCard(card: HandCard)
    fun setReverse(reverse: Boolean)
    fun setTarget(at: Location)
    fun setVariable(name: String)
    fun onInputChanged(text: String)
    fun insert(key: BarKey)
    fun submit(text: String)
    fun apply()
    fun undo()
    fun hint()

    /** 힌트 띠를 닫는다. 힌트 단추를 다시 누르면 같은 단계가 다시 열린다. */
    fun closeHint() {}
    fun selectTab(id: String)
    fun restart()

    // 카드 서랍(8단계). 기본 구현이 있어서, 서랍을 쓰지 않는 화면은 그대로 둬도 된다.
    fun openDrawer() {}
    fun closeDrawer() {}
    fun setDrawerQuery(query: String) {}
    fun setDrawerFilter(id: String) {}
    fun toggleDrawerGroup(id: String) {}
    fun togglePin(card: HandCard) {}

    // 카드 사전과 자리 고르기. 기본 구현이 있어서 쓰지 않는 화면은 그대로 둬도 된다.
    /** 처음 받는 카드의 설명을 닫는다. */
    fun dismissIntro() {}

    /** 이 판에서 쓰는 택틱의 설명을 다시 연다(입문 월드의 "설명" 단추). */
    fun reviewIntro() {}

    /** 맞는 자리 가운데 하나를 고른다(0부터). 같은 자리를 다시 누르면 고르기를 푼다. */
    fun pickPlace(index: Int) {}

    /** 조립대를 비운다(잘못 넣은 카드나 택틱을 한 번에 지우기). */
    fun clearDraft() {}

    /** 둔 수를 모두 지운다. */
    fun undoAll() {}

    // `use` 카드의 값 슬롯. 칩만으로 채우고 키보드는 받지 않는다.
    /** 재료 칩(변수나 숫자)을 누른다. */
    fun useAtom(text: String) {}

    /** 연산 칩을 누른다. */
    fun useOp(op: UseOp) {}

    /** ⌫ : 칩 하나를 누르기 전으로. */
    fun useBack() {}

    // `have` 의 칸. 수 칸의 칩은 위의 셋을 같이 쓴다.
    /** 찬 가정 칸을 눌러 비운다. */
    fun clearHaveHyp(index: Int) {}

    /** 수 칸을 눌러 연산 칩이 붙을 칸으로 삼는다. */
    fun focusHaveNum(index: Int) {}

    // `set` 의 버블. 이름을 붙일 식은 칠판 아래의 버블에서 고른다.
    /** 버블 하나를 누른다([ProofUiState.setAll] 의 번호). 고른 것을 다시 누르면 푼다. */
    fun pickSet(index: Int) {}

    /** "더 보기": 나머지 식도 버블로 편다. */
    fun toggleSetMore() {}
}

/**
 * [ProofSession] 을 화면에 잇는다. 세션의 함수는 한 번에 하나씩만 돌아야 하므로
 * 누른 순서대로 줄을 세운다. Lean 이 답하는 동안 누른 것은 그 뒤에 처리된다.
 */
class SessionActions(
    private val session: ProofSession,
    private val scope: CoroutineScope,
) : ProofActions {

    private val mutex = Mutex()

    /** 적용 단추를 마지막으로 누른 때([uptimeMillis]). */
    private var lastApply = Long.MIN_VALUE / 2

    private fun run(block: suspend ProofSession.() -> Unit) {
        scope.launch { mutex.withLock { session.block() } }
    }

    override fun selectTactic(name: String) = run { selectTactic(name) }
    override fun putCard(card: HandCard) = run { putCard(card) }
    override fun setReverse(reverse: Boolean) = run { setReverse(reverse) }
    override fun setTarget(at: Location) = run { setTarget(at) }
    override fun setVariable(name: String) = run { setVariable(name) }
    override fun onInputChanged(text: String) = run { onInputChanged(text) }
    override fun insert(key: BarKey) = run { insert(key) }
    override fun submit(text: String) {
        lastApply = uptimeMillis()
        run { submit(text) }
    }
    override fun apply() {
        lastApply = uptimeMillis()
        run { apply() }
    }

    /**
     * 적용을 누른 직후의 되돌리기는 받지 않는다. 적용을 빠르게 두 번 누른 두 번째 누름이 되돌리기에 맞으면
     * 방금 둔 수가 바로 무르게 된다. 일부러 무르려면 잠깐 뒤에 누르면 된다.
     */
    override fun undo() {
        if (uptimeMillis() - lastApply < UNDO_GUARD_MS) return
        run { undo() }
    }
    override fun hint() = run { hint() }
    override fun closeHint() = run { closeHint() }
    override fun selectTab(id: String) = run { selectTab(id) }
    override fun restart() = run { open() }

    /** 처음 들어올 때: 풀던 수가 저장되어 있으면 되살린다. */
    fun resume() = run { open(resume = true) }

    override fun openDrawer() = run { openDrawer() }
    override fun closeDrawer() = run { closeDrawer() }
    override fun setDrawerQuery(query: String) = run { setDrawerQuery(query) }
    override fun setDrawerFilter(id: String) = run { setDrawerFilter(id) }
    override fun toggleDrawerGroup(id: String) = run { toggleDrawerGroup(id) }
    override fun togglePin(card: HandCard) = run { togglePin(card) }
    override fun dismissIntro() = run { dismissIntro() }
    override fun reviewIntro() = run { reviewIntro() }
    override fun pickPlace(index: Int) = run { pickPlace(index) }
    override fun clearDraft() = run { clearDraft() }
    override fun undoAll() = run { undoAll() }
    override fun useAtom(text: String) = run { useAtom(text) }
    override fun useOp(op: UseOp) = run { useOp(op) }
    override fun useBack() = run { useBack() }
    override fun clearHaveHyp(index: Int) = run { clearHaveHyp(index) }
    override fun focusHaveNum(index: Int) = run { focusHaveNum(index) }
    override fun pickSet(index: Int) = run { pickSet(index) }
    override fun toggleSetMore() = run { toggleSetMore() }
}

/** 적용을 누른 뒤 되돌리기를 받지 않는 시간. */
private const val UNDO_GUARD_MS = 600L
