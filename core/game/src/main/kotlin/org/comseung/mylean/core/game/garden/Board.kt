package org.comseung.mylean.core.game.garden

import kotlin.random.Random
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.isDeclaredType

/** 표에서 판을 거르는 조건. */
data class BoardFilter(
    /** 이 난이도의 판만. 0 이면 모든 난이도. */
    val difficulty: Int = 0,
    /** 아직 못 깬 판만. */
    val unsolvedOnly: Boolean = false,
)

/**
 * 표 월드(자연수+)의 표: 판을 차례로 걷지 않고 골라 푼다(`docs/NAT-PLUS-DESIGN.md`).
 * 줄은 [WorldMap.lanterns] 그대로이고(콘텐츠의 순서: 쉬운 것부터, 같은 난이도에서는 기준 수가 적은 것부터), 여기서는 거르고 고르기만 한다.
 */
object Board {
    /**
     * 표의 줄과 시트에 적는 문제: 가정을 화살표로 이어 목표 앞에 둔다(`a ≤ b → a * a ≤ b * b`).
     * 월드 지도의 시트는 목표만 적지만, 이곳의 판은 가정이 문제의 절반이다(`… → False`).
     */
    fun problem(stage: Stage): String {
        val letters = stage.goal.hyps.map { it.name }
        val hyps = stage.goal.hyps.filter { !isDeclaredType(it.type, letters) }.map { if ("→" in it.type) "(${it.type})" else it.type }
        return (hyps + stage.goal.target).joinToString(" → ")
    }

    /** [filter] 에 맞는 줄. */
    fun rows(map: WorldMap, filter: BoardFilter = BoardFilter()): List<StageLantern> = map.lanterns.filter { row ->
        (filter.difficulty == 0 || row.stage.difficulty.coerceIn(1, MAX_DIFFICULTY) == filter.difficulty) &&
            (!filter.unsolvedOnly || row.state != LanternState.DONE)
    }

    /** 표에 있는 난이도, 낮은 것부터. 거르는 칩을 이것으로 만든다. */
    fun difficulties(map: WorldMap): List<Int> = map.lanterns.map { it.stage.difficulty.coerceIn(1, MAX_DIFFICULTY) }.distinct().sorted()

    /** 난이도별로 깬 판 수와 전체 판 수. */
    fun tally(map: WorldMap, difficulty: Int): Pair<Int, Int> {
        val rows = rows(map, BoardFilter(difficulty))
        return rows.count { it.state == LanternState.DONE } to rows.size
    }

    /**
     * "아무 판이나": [filter] 에 맞는 판 가운데 아직 못 깬 판에서 하나를 뽑는다. 다 깼으면 깬 판에서 뽑는다.
     * 잠긴 표에서는 null 이다. [except] 는 지금 고른 판이라 다시 뽑지 않는다(다른 판이 있을 때).
     */
    fun pick(map: WorldMap, filter: BoardFilter = BoardFilter(), random: Random = Random.Default, except: String? = null): StageLantern? {
        if (map.worldLocked) return null
        val rows = rows(map, filter)
        val fresh = rows.filter { it.state != LanternState.DONE }
        val pool = fresh.ifEmpty { rows }
        return (pool.filter { it.stage.id != except }.ifEmpty { pool }).randomOrNull(random)
    }
}
