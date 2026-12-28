package org.comseung.mylean.core.game.garden

import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.model.progress.RestrictedRun
import org.comseung.mylean.core.model.text.GameText

/** 덩굴 길 위의 등불 하나. 자리는 그림 좌표(340 × 430). */
data class StageLantern(
    val stage: Stage,
    val x: Float,
    val y: Float,
    val radius: Float,
    val state: LanternState,
    /** 등불 안의 글자: 번호, `보스`, 도전은 `✦`. */
    val glyph: String,
    /** 등불 옆의 이름. `보스: `, `연습: ` 같은 머리말은 뗀다. */
    val label: String,
    /** 얻은 별. 안 깼으면 0. */
    val stars: Int,
    /** 등불이 길의 오른쪽에 있으면 이름은 왼쪽에 쓴다. */
    val labelOnLeft: Boolean,
    /** 제한 모드로 받은 표시. 등불의 테로 그린다: ◆ 는 금빛 테, ◇ 는 가는 테. */
    val mark: RestrictedMark = RestrictedMark.NONE,
    /** 제한 모드로 깬 기록. 없으면 null. */
    val restricted: RestrictedRun? = null,
) {
    /** 도전 판의 난이도 표시: `✦`, `✦✦`, `✦✦✦`, 표 월드에서는 `✦✦✦✦` 와 `☠` 도. 이름 앞에 쓴다. 도전 판이 아니면 빈 문자열. */
    val difficultyMark: String get() = difficultyMark(stage)
}

/**
 * 도전 판의 난이도 표시. 난이도만큼의 ✦ 이고, 가장 높은 [GRAND_DIFFICULTY](이름난 정리를 증명하는 판)는 ✦ 대신 ☠ 하나다.
 * 난이도를 적지 않은 옛 콘텐츠의 도전 판은 하나로 본다. 넷과 다섯은 표 월드(자연수+)에만 있다.
 */
fun difficultyMark(stage: Stage): String =
    if (stage.kind == StageKind.CHALLENGE) difficultyGlyphs(stage.difficulty) else ""

/** 난이도 [level] 의 표시: `✦`, `✦✦`, `✦✦✦`, `✦✦✦✦`, `☠`. */
fun difficultyGlyphs(level: Int): String = level.coerceIn(1, MAX_DIFFICULTY).let { if (it >= GRAND_DIFFICULTY) GRAND_GLYPH else "✦".repeat(it) }

/** 이름난 정리를 증명하는 판의 난이도. 풀이가 길어서 온실에서 보조 정리를 만들어 와 푸는 판이다. */
const val GRAND_DIFFICULTY = 5

/** [GRAND_DIFFICULTY] 의 표시. 뒤의 U+FE0E 는 색 있는 이모지가 아니라 글자로 그리라는 표시다. */
const val GRAND_GLYPH = "☠\uFE0E"

/** 도전 판의 가장 높은 난이도. */
const val MAX_DIFFICULTY = GRAND_DIFFICULTY

/** 미리보기 시트의 내용. */
data class StagePreview(
    /** `5 · 순서 바꾸기` */
    val title: String,
    /** 목표 식. */
    val target: String,
    /** `기준 6수`, `보상 mul_comm` 같은 짧은 정보들. */
    val facts: List<String>,
    /** 시작 버튼의 글자. */
    val action: String,
    val canStart: Boolean,
)

/** 월드 안의 지도. */
data class WorldMap(
    val id: WorldId,
    val name: String,
    /** 아래에서 위로. 도전 스테이지는 보스 위에 점선으로 이어진다. */
    val lanterns: List<StageLantern>,
    /** 본줄기 스테이지 수. [lanterns] 의 앞쪽 이만큼이 덩굴 길로 이어진다. */
    val mainCount: Int,
    val cleared: Int,
    val stars: Int,
    val tidySlots: Int,
    /** 처음 시트에 띄울 스테이지. */
    val focus: StageId?,
    /**
     * 그림의 높이. 보통은 [Scenery.MAP_HEIGHT] 이고 화면에 다 들어온다.
     * 판이 많은 월드는 등불 간격을 [MIN_STEP] 아래로 좁히지 않고 그림을 위로 늘린다. 화면은 넘치는 만큼 세로로 민다.
     */
    val height: Float = Scenery.MAP_HEIGHT,
    /** 아직 열리지 않은 월드를 구경하는 중인지. 모든 판이 잠겨 있고 시트는 까닭을 "아직 잠긴 월드"로 적는다. */
    val worldLocked: Boolean = false,
    /** 제한 모드가 켜진 채로 보는 지도인지. 시트가 기준 수와 내 제한 기록, 쓸 수 있는 카드의 수를 적고 단추가 "제한 모드로 풀기"가 된다. */
    val restrictedMode: Boolean = false,
    /** 표 월드([org.comseung.mylean.core.model.World.board])인지. 화면은 덩굴 길 대신 판의 표([Board])를 그린다. [lanterns] 의 자리는 쓰지 않는다. */
    val board: Boolean = false,
) {
    fun lantern(id: StageId?): StageLantern? = lanterns.firstOrNull { it.stage.id == id }

    fun preview(worlds: Worlds, id: StageId?): StagePreview? {
        val lantern = lantern(id) ?: return null
        val stage = lantern.stage
        val cards = worlds.cards.associateBy { it.id }
        val worldNames = worlds.worlds.associate { it.id to it.name } + TreeLayout.PLANNED.associate { it.id to it.name }
        val facts = ArrayList<String>()
        if (restrictedMode) {
            facts += GameText["restricted.map.par", stage.par]
            lantern.restricted?.let { facts += GameText["restricted.map.record", it.moves, markGlyph(it.mark)] }
            // 택틱의 수는 적지 않는다. `nth_rw` 처럼 단추가 따로 없는 택틱이 있어 택틱 줄의 단추 수와 어긋나 보인다.
            facts += GameText["restricted.map.kit", stage.cards.count { cards[it]?.playable == true }]
        } else {
            facts += GameText["map.fact.par", stage.par]
        }
        // 제한 모드에서 이미 깬 판은 보상을 다시 적지 않는다. 받은 것이고, 시트에는 기준 수와 기록이 먼저다.
        val rewarding = !(restrictedMode && lantern.state == LanternState.DONE)
        val rewards = if (!rewarding) emptyList() else stage.reward.cards.map { cards[it]?.name ?: it.substringAfterLast('.') }
        val separator = GameText["tree.list_separator"]
        if (rewards.isNotEmpty()) facts += GameText["map.fact.reward", rewards.joinToString(separator)]
        if (rewarding && stage.reward.tidySlots > 0) facts += GameText["map.fact.reward_tidy", stage.reward.tidySlots]
        val opens = stage.reward.worlds.map { if (it == GardenTree.GREENHOUSE) GameText["map.fact.greenhouse"] else (worldNames[it] ?: it) }
        if (rewarding && opens.isNotEmpty()) facts += GameText["map.fact.opens", opens.joinToString(separator)]
        // 「정돈」을 쓸 수 있는 판인지는 적지 않는다. 판마다 붙으면 읽을 것만 늘고, 들어가면 택틱 줄의 단추로 바로 보인다.
        return StagePreview(
            title = GameText["map.title", if (stage.kind == StageKind.CHALLENGE) GameText["map.challenge"] + " " + lantern.difficultyMark else lantern.glyph, lantern.label],
            target = if (board) Board.problem(stage) else stage.goal.target,
            facts = facts,
            action = when (lantern.state) {
                LanternState.LOCKED -> GameText[
                    when {
                        worldLocked -> "map.action.world_locked"
                        stage.kind == StageKind.CHALLENGE -> "map.action.boss_first"
                        else -> "map.action.previous_first"
                    },
                ]
                else -> if (restrictedMode) GameText["restricted.map.action"] else if (lantern.state == LanternState.DONE) GameText["map.action.again"] else GameText["map.action.start"]
            },
            canStart = lantern.state != LanternState.LOCKED,
        )
    }

    companion object {
        /** 길이 좌우로 오가는 두 줄의 x. */
        private const val LEFT = 104f
        private const val RIGHT = 236f
        /** 맨 아래와 맨 위 등불의 y. 열 판짜리 월드가 이 사이를 꽉 채운다. */
        private const val BOTTOM = 398f
        private const val TOP = 51.5f
        private const val MAX_STEP = 58f
        /**
         * 등불 사이의 가장 좁은 간격. 이름표는 길 가운데 쪽으로 쓰이므로 위아래 줄의 등불 사이를 지나간다.
         * 이보다 좁으면 이름표와 별이 건너편 등불과 그 빛에 겹친다(열여덟 판을 20.4 간격으로 걸었을 때 그랬다).
         */
        const val MIN_STEP = 34f

        /** 제한 모드 표시의 글자. 시트의 "내 기록 9수 ◇" 에 쓴다. */
        fun markGlyph(mark: RestrictedMark): String = when (mark) {
            RestrictedMark.PAR -> "◆"
            RestrictedMark.CLEARED -> "◇"
            RestrictedMark.NONE -> ""
        }

        fun of(worlds: Worlds, progress: GardenProgress, worldId: WorldId, restrictedMode: Boolean = false): WorldMap? {
            val world = worlds.worlds.firstOrNull { it.id == worldId } ?: return null
            val byId = worlds.stages.associateBy { it.id }
            val all = world.stages.mapNotNull { byId[it] }
            val main = all.filter { it.kind != StageKind.CHALLENGE }
            val extra = all.filter { it.kind == StageKind.CHALLENGE }
            val rows = main + extra
            val open = worldId in progress.openWorlds
            val current = if (open) main.firstOrNull { it.id !in progress.stars } else null
            // 도전 판은 보스가 연다. 보스 뒤에 본줄기 판이 더 있어도 그렇다.
            val bossDone = open && Progress.gate(main)?.id in progress.stars

            val step = if (rows.size > 1) ((BOTTOM - TOP) / (rows.size - 1)).coerceIn(MIN_STEP, MAX_STEP) else 0f
            // 판이 많아 길이 그림보다 길면 그림을 그만큼 늘린다. 맨 위 등불의 자리(TOP)는 그대로이고 아래가 내려간다.
            val grown = maxOf(0f, step * (rows.size - 1) - (BOTTOM - TOP))
            // 판 수가 적은 월드는 길을 세로 가운데에 둔다.
            val bottom = BOTTOM + grown - ((BOTTOM - TOP + grown) - step * (rows.size - 1)) / 2f
            var number = 0
            val lanterns = rows.mapIndexed { i, stage ->
                val earned = progress.stars[stage.id] ?: 0
                val state = when {
                    // 힌트를 보고 깬 판은 별이 0이어도 깬 판이다.
                    stage.id in progress.stars -> LanternState.DONE
                    // 진행 기록이 열림 여부를 알려 주면 그대로 따른다("모든 스테이지 열기" 포함).
                    progress.canStart(stage.id) == false -> LanternState.LOCKED
                    stage.id == current?.id -> LanternState.NOW
                    progress.canStart(stage.id) == true -> LanternState.OPEN
                    world.board -> if (open) LanternState.OPEN else LanternState.LOCKED
                    stage.kind == StageKind.CHALLENGE -> if (bossDone) LanternState.OPEN else LanternState.LOCKED
                    else -> LanternState.LOCKED
                }
                val right = i % 2 == 1
                StageLantern(
                    stage = stage,
                    x = if (right) RIGHT else LEFT,
                    y = bottom - i * step,
                    radius = when (stage.kind) {
                        StageKind.BOSS -> 21f
                        StageKind.PRACTICE, StageKind.CHALLENGE -> 13f
                        else -> 16f
                    },
                    state = state,
                    glyph = when (stage.kind) {
                        StageKind.BOSS -> { number++; GameText["map.boss"] }
                        StageKind.CHALLENGE -> "✦"
                        else -> (++number).toString()
                    },
                    label = shortName(stage.name),
                    stars = earned,
                    labelOnLeft = right,
                    mark = progress.restricted[stage.id]?.mark ?: RestrictedMark.NONE,
                    restricted = progress.restricted[stage.id],
                )
            }
            return WorldMap(
                id = world.id,
                name = world.name,
                lanterns = lanterns,
                mainCount = main.size,
                // 도전 판도 함께 센다. 별은 도전 판에서도 받으므로, 본줄기만 세면 "9 / 9 · 별 10"처럼 어긋난다.
                cleared = all.count { it.id in progress.stars },
                stars = all.sumOf { progress.stars[it.id] ?: 0 },
                tidySlots = progress.tidySlots,
                // 잠긴 월드를 구경할 때는 첫 판부터 보인다.
                focus = (current ?: if (open) main.lastOrNull() else main.firstOrNull())?.id,
                height = Scenery.MAP_HEIGHT + grown,
                worldLocked = !open,
                restrictedMode = restrictedMode,
                board = world.board,
            )
        }

        /** `보스: 뒤엉킨 덩굴` → `뒤엉킨 덩굴`. 종류는 등불의 크기와 글자가 이미 말해 준다. */
        fun shortName(name: String): String {
            for (prefix in GameText["map.name_prefixes"].split('|')) if (prefix.isNotEmpty() && name.startsWith(prefix)) return name.removePrefix(prefix)
            return name
        }
    }
}
