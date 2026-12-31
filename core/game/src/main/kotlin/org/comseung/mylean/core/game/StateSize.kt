package org.comseung.mylean.core.game

import org.comseung.mylean.engine.api.ExprNode
import org.comseung.mylean.engine.api.ProofState

/**
 * 증명 상태가 감당할 만한 크기인지.
 *
 * 귀납법으로 생긴 `k` 에 귀납법을 또 걸면 걸 때마다 `succ` 가 한 겹 늘고, 가려진 귀납 가정(`ih✝`)이 하나 더 생기며 저마다 두 배쯤으로 길어진다.
 * 목표 수는 늘지 않는다. `add.1` 에서 재 보면 응답이 걸 때마다 2.4배쯤 커져 여덟 번째에 1.2MB(PC 에서 2초), 열한 번째에 14MB(25초)다.
 * 그대로 두면 서버 응답과 칠판이 감당 못 할 크기가 되어 앱이 멈추고(엔진 프로세스의 답이 Binder 한도 1MB 를 넘으면 엔진이 죽는다),
 * 저장된 수를 되살릴 때도 같은 일이 되풀이된다.
 * 그래서 이 크기를 넘기는 수는 두지 않은 것으로 하고, 되살릴 때도 그 앞에서 멈춘다([ProofSession]).
 * 지금 서버는 이런 귀납법을 처음부터 거절하므로(`repeatedInduction?`), 이 한도는 서버가 막지 못한 다른 길과 예전에 저장된 수를 위한 것이다.
 *
 * 다른 길은 값을 넣는 바꿔 쓰기다(PC 에서 잰 값. 폰은 몇 배 느리다).
 * - `rw [← add_zero 0]` 은 `0` 마다 `0 + 0` 으로 바꿔 둘 때마다 글자가 두 배가 된다: 7번째 649자(0.09초), 8번째 1289자(0.2초), 10번째 5129자(1초).
 *   [MAX_TEXT] 가 9번째에서 막는다.
 * - `rw [← add_zero n]` 은 한 겹씩 깊어진다(`n + 0 + 0 + …`). 글자는 한 수에 8자씩만 늘다가, 서버가 깊은 식을 `⋯` 로 줄여 적는 탓에 413자에서 멈춘다.
 *   그런데 식 트리는 줄지 않아 응답은 64번째 44KB(0.19초), 256번째 400KB(1.1초), 392번째 830KB(5초)로 커지고,
 *   처음부터 되살리는 시간은 64수에 4.6초, 128수에 27초다. 글자 수로는 잡히지 않으므로 트리의 깊이([MAX_DEPTH])로 막는다: 38번째(0.1초, 되살리기 1.6초).
 *
 * 글자 수는 목표 하나의 것(목표와 그 가정들)이다. 바꿔 쓰기로 불어나는 것은 한 목표의 식이고, 목표가 여럿이어도 응답은 [MAX_GOALS] 배를 넘지 않는다.
 * 모범 풀이를 녹화한 것(`protocol/recordings/stages`, `protocol/golden/recorded`)에서 가장 큰 목표는 곱의 미분 보스(`der.18`)의 1552자다(가정 마흔 남짓).
 * 한도는 그보다 조금 크게 두었다. `0` 을 두 배로 불리는 바꿔 쓰기는 8번째(1289자, 0.2초)까지 두어지고 9번째(2569자)에서 막힌다.
 */
internal object StateSize {
    const val MAX_GOALS = 16
    const val MAX_TEXT = 1800
    const val MAX_DEPTH = 40

    fun tooBig(state: ProofState): Boolean {
        if (state.goals.size > MAX_GOALS) return true
        for (goal in state.goals) {
            // 글자는 목표마다 따로 센다. 극한의 판은 긴 가정 여럿을 든 채 목표가 둘로 갈라져서, 합으로 세면 모범 풀이가 걸린다.
            var text = goal.target.length
            for (hyp in goal.hyps) text += hyp.name.length + hyp.type.length
            if (text > MAX_TEXT) return true
            if (deeper(goal.tree, MAX_DEPTH) || goal.hyps.any { deeper(it.tree, MAX_DEPTH) }) return true
        }
        return false
    }

    /** 트리가 [limit] 겹보다 깊은가. 한도를 넘는 데서 바로 멈춘다. */
    private fun deeper(node: ExprNode?, limit: Int): Boolean {
        if (node == null) return false
        if (limit <= 0) return true
        return node.args?.any { deeper(it, limit - 1) } == true
    }
}
