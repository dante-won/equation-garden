package org.comseung.mylean.core.game.garden

import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.RestrictedRun
import org.comseung.mylean.core.model.progress.StageStatus
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.TreeId
import org.comseung.mylean.core.model.World
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.text.GameText

/** 등불 하나의 상태. 월드 트리의 월드와 월드 지도의 스테이지가 같은 네 가지를 쓴다. */
enum class LanternState {
    /** 끝냈다: 따뜻하게 불 켜진 등불. */
    DONE,
    /** 진행 중: 가장 밝고 고리가 숨 쉬는 등불. */
    NOW,
    /** 열렸지만 시작하지 않았다: 불을 안 켠 흰 테 등불. */
    OPEN,
    /** 잠겼다: 어두운 등불과 자물쇠. */
    LOCKED,
}

/**
 * 정원을 그리는 데 필요한 진행 상태.
 *
 * 8단계(진행 저장)가 클리어 기록에서 이 값을 계산해 넘긴다. 그 전까지는 [GardenProgress.provisional]
 * 이 `worlds.json` 의 `requires` 와 `reward` 만 보고 같은 모양을 만든다.
 */
data class GardenProgress(
    /** 깬 스테이지와 그 별(힌트 없이 깼으면 1, 아니면 0). 안 깬 스테이지는 들어 있지 않다. */
    val stars: Map<StageId, Int>,
    /** 열린 월드. 온실은 `custom`. */
    val openWorlds: Set<WorldId>,
    /** 가진 카드 수(씨앗, 정리, 택틱). */
    val cardCount: Int,
    /** 「정돈」 슬롯 수. 아직 없으면 0. */
    val tidySlots: Int,
    /**
     * 지금 시작할 수 있는 스테이지(깬 것 포함). 클리어 기록에서 계산한 [Progress] 가 정한다.
     * null 이면 지도가 별만 보고 "앞 스테이지를 깼는가"로 어림한다(가짜 진행, 미리보기).
     */
    val openStages: Set<StageId>? = null,
    /** 제한 모드로 깬 판과 그 기록. 월드 지도의 판 등불에 표시를 다는 데에만 쓴다. */
    val restricted: Map<StageId, RestrictedRun> = emptyMap(),
) {
    /** [stage] 를 시작할 수 있는지. 모르면 null. */
    fun canStart(stage: StageId): Boolean? = openStages?.let { stage in it }

    companion object {
        /**
         * 클리어 기록에서 계산한 진행 상태를 정원이 쓰는 모양으로 옮긴다.
         * 스테이지별 열림 상태도 그대로 넘기므로 "모든 스테이지 열기"가 정원과 지도에도 통한다.
         */
        fun of(worlds: Worlds, progress: Progress): GardenProgress {
            val stars = LinkedHashMap<StageId, Int>()
            val open = LinkedHashSet<StageId>()
            for (stage in worlds.stages) {
                if (stage.id in progress.cleared) stars[stage.id] = if (progress.starred(stage.id)) 1 else 0
                if (progress.statusOf(stage.id) != StageStatus.LOCKED) open += stage.id
            }
            return GardenProgress(stars, progress.unlockedWorlds, progress.cards.size, progress.tidySlots, open, progress.restricted)
        }

        /**
         * 8단계의 계산이 들어오기 전에 쓰는 임시 계산.
         * 월드는 `requires` 를 모두 깼으면 열리고, 온실은 어느 보상이든 `custom` 을 열면 열린다.
         */
        fun provisional(worlds: Worlds, stars: Map<StageId, Int>): GardenProgress {
            val cleared = stars
            val stages = worlds.stages.associateBy { it.id }
            val open = LinkedHashSet<WorldId>()
            for (world in worlds.worlds) if (world.requires.all { it in cleared }) open += world.id
            val cards = LinkedHashSet<CardId>()
            var tidy = 0
            for (world in worlds.worlds) {
                if (world.id !in open) continue
                // 스테이지에 들어가면 받는 것은 그 스테이지가 열렸을 때부터 가진 것으로 친다.
                val main = world.stages.mapNotNull { stages[it] }
                for ((i, stage) in main.withIndex()) {
                    val reachable = stage.id in cleared || stage.kind == StageKind.CHALLENGE ||
                        main.take(i).all { it.id in cleared || it.kind == StageKind.CHALLENGE }
                    if (reachable) {
                        cards += stage.given.cards
                        cards += stage.given.tactics
                    }
                    if (stage.id in cleared) {
                        cards += stage.reward.cards
                        tidy = maxOf(tidy, stage.reward.tidySlots)
                        open += stage.reward.worlds
                    }
                }
            }
            return GardenProgress(cleared, open, cards.size, tidy)
        }
    }
}

/** 월드 트리에 걸린 등불 하나. 자리는 그림 좌표(340 × 548). */
data class WorldLantern(
    val id: WorldId,
    val name: String,
    val x: Float,
    val y: Float,
    val state: LanternState,
    /** 이름 아래 한 줄: `★ 17`, `4 / 10`, `곱셈 후`. */
    val caption: String,
    /** `worlds.json` 에 들어 있는 월드인지. 아직 콘텐츠가 없는 월드는 자리만 있고 들어갈 수 없다. */
    val playable: Boolean,
    /**
     * 보스를 깬 월드에 남은 도전 판이 있을 때: `✦ 1 남음`. 없으면 빈 문자열.
     * 보스를 깨면 등불이 다 켜져서 월드가 끝난 것처럼 보이는데, 도전 판은 그 뒤에 열린다.
     * 새 판 때문에 다시 열린 월드(`10 / 13`)에도 적는다. 도전 판은 보스가 열어서 그때도 열려 있다.
     */
    val challengeCaption: String = "",
    /**
     * 보스까지 깬 월드에 업데이트로 새 본줄기 판이 생겼을 때: `새 판 3`. 없으면 빈 문자열.
     * 끝냈던 월드의 수가 줄어 보이는 까닭을 알려 준다.
     */
    val newCaption: String = "",
    /**
     * [caption] 아래에 그리는 한 줄. [newCaption] 과 [challengeCaption] 가운데 있는 것이고,
     * 둘 다 있으면 한 줄에 줄여 적는다: `새 판 1 · ✦ 4`. 둘 다 없으면 빈 문자열.
     */
    val extraCaption: String = "",
)

/** 정원 아래 시트에 보이는 월드 한 개의 요약. */
data class WorldSummary(
    val id: WorldId,
    val name: String,
    val state: LanternState,
    /** 깬 본줄기 스테이지 수와 전체 수. 도전 스테이지는 세지 않는다. */
    val cleared: Int,
    val total: Int,
    val stars: Int,
    /** 이어서 할 스테이지. 다 깼거나 잠겼으면 null. */
    val next: Stage?,
    /** 잠긴 까닭: `곱셈 월드를 끝내면 열립니다`. 열려 있으면 빈 문자열. */
    val lockedReason: String,
    /** 보스를 깬 월드에 남은(아직 못 깬) 도전 판 수. 새 판 때문에 다시 열린 월드에서도 센다. 보스를 아직 못 깼거나 잠긴 월드는 0. */
    val challengesLeft: Int = 0,
    /** 보스까지 깬 월드에 새로 생긴(아직 못 깬) 본줄기 판 수. 보스를 아직 못 깼으면 0. */
    val newStages: Int = 0,
)

/**
 * 정원 지도(나무를 고르는 바깥 화면)에 선 나무 한 그루.
 * 나무는 그 나무의 월드가 하나라도 열리면 열린다. 나무끼리는 월드의 `requires` 로 이어진다(대수는 소거 보스).
 */
data class TreeSummary(
    val id: TreeId,
    val name: String,
    val open: Boolean,
    /** 끝낸 월드 수와 `worlds.json` 에 있는 월드 수. */
    val worldsDone: Int,
    val worlds: Int,
    /** 이 나무에서 깬 판 수(도전 판 포함)와 별. */
    val flowers: Int,
    val stars: Int,
    /** 잠긴 까닭: `소거 월드를 끝내면 열립니다.` 열려 있으면 빈 문자열. */
    val lockedReason: String,
    /** 지도의 작은 나무에 다는 등불. 아직 콘텐츠가 없는 월드까지, 아래에서 위로. */
    val lanterns: List<LanternState>,
)

/**
 * 정원 지도에 따로 선 표 월드(자연수+, [World.board]) 하나. 나무가 아니라서 등불이 없고, 들어가면 판의 표가 나온다.
 * 열리기 전에는 여는 판(자연수 월드의 보스) 가운데 몇을 깼는지를 말한다.
 */
data class BoardSummary(
    val id: WorldId,
    val name: String,
    val open: Boolean,
    /** 깬 판 수와 전체 판 수, 받은 별. */
    val cleared: Int,
    val total: Int,
    val stars: Int,
    /** 여는 판(`requires`) 가운데 깬 수와 전체 수. */
    val gatesDone: Int,
    val gates: Int,
    /** 아직 보스를 못 깬 월드의 이름. 열려 있으면 비어 있다. */
    val worldsLeft: List<String>,
)

/** 월드 트리 화면 전체. 나무 한 그루([tree])의 것이다. */
data class GardenTree(
    val lanterns: List<WorldLantern>,
    val summaries: Map<WorldId, WorldSummary>,
    /** 나무에 핀 꽃 수. 이 나무에서 깬 스테이지 수와 같다. */
    val flowers: Int,
    val totalStars: Int,
    val cardCount: Int,
    val tidySlots: Int,
    /** 온실 창에 불이 들어왔는지. */
    val greenhouseOpen: Boolean,
    /** 처음 시트에 띄울 월드. */
    val focus: WorldId?,
    /** 이 화면이 그리는 나무. */
    val tree: TreeId = Tree.NAT,
    /** 정원에 선 나무 전부, 지도에 서는 순서대로. 한 그루뿐이면 지도를 열 일이 없다. */
    val trees: List<TreeSummary> = emptyList(),
    /** 정원 지도에 나무들과 함께 서는 표 월드(자연수+). */
    val boards: List<BoardSummary> = emptyList(),
) {
    /** 지금 열려 있는 월드. */
    val openWorlds: Set<WorldId> get() = lanterns.filter { it.playable && it.state != LanternState.LOCKED }.mapTo(LinkedHashSet()) { it.id }

    /**
     * 앱을 새로 켰을 때, 정원이 열린 모습을 아직 보여 주지 않은 월드. 그 월드로 가는 가지가 한 번 자란다.
     * [shown] 은 지난번까지 보여 준 월드([org.comseung.mylean.core.model.progress.SettingKeys.GARDEN_OPENED])이고,
     * 이 기록이 생기기 전의 진행(1.3 까지)에는 없다. 그때는 한 판이라도 깬 월드를 본 것으로 친다:
     * 세 보스를 이미 깬 사람이 업데이트하면 우듬지만 자란다. 아무것도 깨지 않았으면(처음 켠 때) 자랄 것이 없다.
     */
    fun unseenOpen(shown: Set<WorldId>?): Set<WorldId> {
        val open = openWorlds
        val seen = shown ?: open.filterTo(HashSet()) { (summaries[it]?.cleared ?: 0) > 0 }.ifEmpty { return emptySet() }
        return open - seen
    }

    companion object {
        const val GREENHOUSE: WorldId = "custom"

        /** [tree] 나무의 화면. 등불과 꽃은 그 나무의 월드만 센다. 별과 카드 수(위쪽 막대)는 정원 전체의 것이다. */
        fun of(worlds: Worlds, progress: GardenProgress, tree: TreeId = Tree.NAT): GardenTree {
            val stages = worlds.stages.associateBy { it.id }
            val known = worlds.worlds.associateBy { it.id }
            val planned = TreeLayout.planned(tree)
            val roots = TreeLayout.roots(tree)
            val names: Map<WorldId, String> =
                planned.associate { it.id to it.name } + worlds.worlds.associate { it.id to it.name }

            // 월드마다 깬 수를 세고 상태를 정한다.
            class Tally(val world: World, val main: List<Stage>, val cleared: Int, val stars: Int, val open: Boolean, val challengesOpen: Int) {
                val done get() = main.isNotEmpty() && cleared == main.size
                /** 보스를 깼는지. 도전 판은 이때부터 열려 있다. */
                fun gateCleared(stars: Map<StageId, Int>) = open && Progress.gate(main)?.id in stars
                /** 보스는 깼는데 안 깬 본줄기 판이 있다: 업데이트로 끼어든 새 판이다(보스 뒤에 끼운 `add.tidy` 도 그렇다). */
                fun newStages(stars: Map<StageId, Int>) = if (gateCleared(stars)) main.size - cleared else 0
            }
            // 표 월드(자연수+)는 나무에 걸지 않는다. 정원 지도에 따로 선다([boards]).
            val tallies = worlds.worlds.filter { it.tree == tree && !it.board }.map { world ->
                val all = world.stages.mapNotNull { stages[it] }
                val main = all.filter { it.kind != StageKind.CHALLENGE }
                Tally(
                    world, main,
                    cleared = main.count { it.id in progress.stars },
                    stars = all.sumOf { progress.stars[it.id] ?: 0 },
                    open = world.id in progress.openWorlds,
                    challengesOpen = all.count { it.kind == StageKind.CHALLENGE && it.id !in progress.stars },
                )
            }
            // 하다 만 월드는 모두 진행 중이다. 하나도 없으면 열린 것 가운데 첫 월드를 진행 중으로 밝힌다.
            // 보스까지 깬 월드가 새 판 때문에 다시 열린 것은 따로 센다. 그것도 진행 중으로 밝히지만,
            // 하던 월드를 가리지는 않는다: 처음 띄우는 월드는 하던 월드이고, 새 판은 등불의 "새 판" 줄이 알린다.
            val unfinished = tallies.filter { it.open && !it.done }
            val (reopened, fresh) = unfinished.partition { it.newStages(progress.stars) > 0 }
            // 처음 밝히는 월드는 "다음에 풀 판"과 같은 차례로 고른다: 가지 월드(뺄셈)는 다른 열린 월드 뒤다.
            val current = fresh.filter { it.cleared > 0 }.ifEmpty { fresh.sortedBy { it.world.id in Progress.BRANCH_WORLDS }.take(1) }
            val now = (current + reopened).map { it.world.id }.toSet()

            val summaries = LinkedHashMap<WorldId, WorldSummary>()
            val lanterns = ArrayList<WorldLantern>()
            val spare = TreeLayout.SPARE.iterator()
            for (t in tallies) {
                val id = t.world.id
                val state = when {
                    !t.open -> LanternState.LOCKED
                    t.done -> LanternState.DONE
                    id in now -> LanternState.NOW
                    else -> LanternState.OPEN
                }
                val after = t.world.requires.mapNotNull { stages[it]?.world }.distinct().map { names[it] ?: it }
                // 등불 밑에는 아직 끝내지 않은 월드만 적는다. 셋 가운데 둘을 끝냈는데 "월드 3곳 후"면 셋이 더 남은 것으로 읽힌다.
                // 눌렀을 때의 까닭 글(lockReason)은 여는 조건을 그대로 다 적는다.
                val left = t.world.requires.filter { it !in progress.stars }.mapNotNull { stages[it]?.world }.distinct().map { names[it] ?: it }
                val place = (roots + planned).firstOrNull { it.id == id }
                    ?: (if (spare.hasNext()) spare.next() else TreeLayout.SPARE.last()).let { TreeLayout.Slot(id, t.world.name, it.x, it.y, emptyList()) }
                // 도전 판은 보스가 연다. 새 판 때문에 다시 열린 월드(DONE 이 아니다)에서도 열려 있으니 그때도 센다.
                val challengesLeft = if (t.gateCleared(progress.stars)) t.challengesOpen else 0
                val newStages = t.newStages(progress.stars)
                val challengeCaption = if (challengesLeft > 0) GameText["tree.challenges_left", challengesLeft] else ""
                val newCaption = if (newStages > 0) GameText["tree.new_stages", newStages] else ""
                lanterns += WorldLantern(
                    id, t.world.name, place.x, place.y, state,
                    caption = when (state) {
                        LanternState.DONE -> "★ ${t.stars}"
                        LanternState.LOCKED -> lockCaption(left.ifEmpty { after })
                        else -> "${t.cleared} / ${t.main.size}"
                    },
                    playable = true,
                    challengeCaption = challengeCaption,
                    newCaption = newCaption,
                    extraCaption = when {
                        newStages > 0 && challengesLeft > 0 -> GameText["tree.new_and_challenges", newStages, challengesLeft]
                        else -> newCaption.ifEmpty { challengeCaption }
                    },
                )
                summaries[id] = WorldSummary(
                    id, t.world.name, state, t.cleared, t.main.size, t.stars,
                    next = if (state == LanternState.LOCKED) null else t.main.firstOrNull { it.id !in progress.stars },
                    lockedReason = if (state == LanternState.LOCKED) lockReason(after) else "",
                    challengesLeft = challengesLeft,
                    newStages = newStages,
                )
            }
            // 아직 콘텐츠가 없는 월드도 나무에는 걸어 둔다.
            for (slot in planned) {
                if (slot.id in known) continue
                val after = slot.after.map { names[it] ?: it }
                // 앞 월드를 다 끝냈으면 "… 후"라고 적지 않는다. 끝내도 열리지 않으니 "준비 중"이라고만 적는다.
                val waited = slot.after.isNotEmpty() && slot.after.all { id -> lanterns.any { it.id == id && it.state == LanternState.DONE } }
                val caption = if (waited) GameText["tree.soon"] else lockCaption(after)
                lanterns += WorldLantern(slot.id, slot.name, slot.x, slot.y, LanternState.LOCKED, caption, playable = false)
                summaries[slot.id] = WorldSummary(
                    slot.id, slot.name, LanternState.LOCKED, 0, 0, 0, null,
                    lockedReason = GameText["tree.planned", if (waited) "" else lockReason(after)].trim(),
                )
            }
            val order = (roots + planned).map { it.id }
            lanterns.sortBy { order.indexOf(it.id).let { i -> if (i < 0) order.size else i } }

            return GardenTree(
                lanterns = lanterns,
                summaries = summaries,
                flowers = tallies.sumOf { t -> t.world.stages.count { it in progress.stars } },
                totalStars = progress.stars.values.sum(),
                cardCount = progress.cardCount,
                tidySlots = progress.tidySlots,
                greenhouseOpen = GREENHOUSE in progress.openWorlds,
                focus = (current.firstOrNull() ?: reopened.firstOrNull() ?: tallies.lastOrNull { it.open })?.world?.id,
                tree = tree,
                trees = grove(worlds, progress),
                boards = boards(worlds, progress),
            )
        }

        /** 정원 지도에 서는 표 월드들, 목록 순서대로. */
        fun boards(worlds: Worlds, progress: GardenProgress): List<BoardSummary> {
            val stages = worlds.stages.associateBy { it.id }
            val names = worlds.worlds.associate { it.id to it.name }
            return worlds.worlds.filter { it.board }.map { world ->
                val open = world.id in progress.openWorlds
                BoardSummary(
                    world.id, world.name, open,
                    cleared = world.stages.count { it in progress.stars },
                    total = world.stages.size,
                    stars = world.stages.sumOf { progress.stars[it] ?: 0 },
                    gatesDone = world.requires.count { it in progress.stars },
                    gates = world.requires.size,
                    worldsLeft = if (open) emptyList() else world.requires.filter { it !in progress.stars }
                        .mapNotNull { stages[it]?.world }.distinct().map { names[it] ?: it },
                )
            }
        }

        /** 정원에 선 나무들. 지도의 작은 나무는 본줄기를 다 깬 월드에 불을 켜고, 열린 월드는 흰 등불로 둔다. */
        fun grove(worlds: Worlds, progress: GardenProgress): List<TreeSummary> {
            val stages = worlds.stages.associateBy { it.id }
            val names = worlds.worlds.associate { it.id to it.name }
            return worlds.trees.map { tree ->
                val own = worlds.worlds.filter { it.tree == tree.id && !it.board }
                val states = own.map { world ->
                    val main = world.stages.mapNotNull { stages[it] }.filter { it.kind != StageKind.CHALLENGE }
                    when {
                        world.id !in progress.openWorlds -> LanternState.LOCKED
                        main.isNotEmpty() && main.all { it.id in progress.stars } -> LanternState.DONE
                        main.any { it.id in progress.stars } -> LanternState.NOW
                        else -> LanternState.OPEN
                    }
                }
                val open = states.any { it != LanternState.LOCKED }
                val cleared = own.flatMap { it.stages }.filter { it in progress.stars }
                val after = own.firstOrNull()?.requires.orEmpty().mapNotNull { stages[it]?.world }.distinct().map { names[it] ?: it }
                TreeSummary(
                    tree.id, tree.name, open,
                    worldsDone = states.count { it == LanternState.DONE },
                    worlds = own.size,
                    flowers = cleared.size,
                    stars = cleared.sumOf { progress.stars[it] ?: 0 },
                    lockedReason = if (open) "" else lockReason(after),
                    lanterns = states + TreeLayout.planned(tree.id).filter { slot -> own.none { it.id == slot.id } }.map { LanternState.LOCKED },
                )
            }
        }

        private fun lockCaption(after: List<String>) = when (after.size) {
            0 -> GameText["tree.preparing"]
            1 -> GameText["tree.after", after[0]]
            // 한국어는 이름을 그대로 잇는다("곱셈+부등식"). 이름이 긴 언어는 개수만 적는다("After 2 worlds").
            2 -> GameText["tree.after.many", after.joinToString("+"), after.size]
            // 셋부터는 한국어 이름도 등불 밑에 다 들어가지 않는다(우듬지: "거듭제곱+부등식+정수론"). 어느 언어나 개수만 적는다.
            else -> GameText["tree.after.count", after.size]
        }

        private fun lockReason(after: List<String>) = when (after.size) {
            0 -> ""
            1 -> GameText["tree.locked.one", after[0]]
            2 -> GameText["tree.locked.many", after.joinToString(GameText["tree.list_separator"])]
            else -> GameText["tree.locked.all", after.joinToString(GameText["tree.list_separator"])]
        }
    }
}

/**
 * 등불이 나무의 어디에 걸리는지. 줄기와 가지 그림이 이 자리를 지나도록 그려져 있어서
 * 자리는 콘텐츠가 아니라 그림의 일부다. 화면 설계의 여덟 월드를 그대로 옮겼고, 우듬지는 나무 꼭대기 위에 새로 냈다.
 */
object TreeLayout {
    /** [after] 는 이 월드를 여는 앞 월드들. `worlds.json` 에 아직 없는 월드의 잠금 문구에만 쓴다. */
    data class Slot(val id: WorldId, val name: String, val x: Float, val y: Float, val after: List<WorldId>)

    data class Point(val x: Float, val y: Float)

    /** [tree] 나무의 등불 자리. 표에 없는 나무는 자리가 없어서 월드가 [SPARE] 에 걸린다. */
    fun planned(tree: TreeId): List<Slot> = when (tree) {
        Tree.NAT -> PLANNED
        ALGEBRA -> ALGEBRA_PLANNED
        LOGIC -> LOGIC_PLANNED
        PRIME -> PRIME_PLANNED
        LINEAR -> LINEAR_PLANNED
        CALCULUS -> CALCULUS_PLANNED
        PROB -> PROB_PLANNED
        REAL -> REAL_PLANNED
        else -> emptyList()
    }

    /** [tree] 나무의 뿌리에 거는 자리. 입문은 자연수 나무의 것이다. */
    fun roots(tree: TreeId): List<Slot> = if (tree == Tree.NAT) ROOTS else emptyList()

    const val ALGEBRA: TreeId = "algebra"

    /**
     * 대수 나무(1.8). 같은 나무 그림의 줄기를 따라 아래에서 위로 건다: 군, 닮은 꼴, 환, 체.
     * 자리바꿈(1.9)은 닮은 꼴 옆에서 오른쪽으로 난 가지다(자연수 나무의 함의 숲 자리). 군 보스가 닮은 꼴과 함께 연다.
     * 체는 줄기 맨 위에 걸리고 펴고 묶기 보스가 연다.
     */
    val ALGEBRA_PLANNED: List<Slot> get() = listOf(
        Slot("group", GameText["world.group"], 170f, 452f, emptyList()),
        Slot("hom", GameText["world.hom"], 170f, 352f, listOf("group")),
        Slot("commute", GameText["world.commute"], 262f, 300f, listOf("group")),
        // 환 쪽(1.10): 더하기와 빼기는 닮은 꼴에서 왼쪽으로 난 가지이고, 거기서 줄기의 환으로 올라간다. 펴고 묶기는 환에서 오른쪽 위로 자란다.
        // 두 가지의 등불은 자연수 나무의 뺄셈, 정수론 자리보다 조금 바깥이다. 이름이 길어서("더하기와 빼기 후", "After Expand and Factor")
        // 그 자리에서는 환과 체의 둘째 줄이 이 등불들을 덮었다.
        Slot("plus", GameText["world.plus"], 60f, 318f, listOf("hom")),
        Slot("ring", GameText["world.ring"], 140f, 238f, listOf("plus")),
        Slot("expand", GameText["world.expand"], 236f, 180f, listOf("ring")),
        Slot("field", GameText["world.field"], 160f, 96f, listOf("expand")),
    )

    const val LOGIC: TreeId = "logic"

    /**
     * 논리 나무(docs/AND-DESIGN.md). 줄기를 따라 그리고, 또는, 아니다가 오르고 맨 위가 "참 아니면 거짓"이다.
     * 집합은 또는에서 오른쪽으로 난 가지이고, 함수는 그 가지에서 위로 자란다.
     */
    val LOGIC_PLANNED: List<Slot> get() = listOf(
        Slot("and", GameText["world.and"], 170f, 452f, emptyList()),
        Slot("or", GameText["world.or"], 170f, 352f, listOf("and")),
        Slot("not", GameText["world.not"], 140f, 238f, listOf("or")),
        Slot("set", GameText["world.set"], 262f, 300f, listOf("or")),
        Slot("em", GameText["world.em"], 160f, 96f, listOf("not")),
        // 함수는 집합에서 위로 자란다(자연수 나무의 소거 자리).
        Slot("fn", GameText["world.fn"], 290f, 206f, listOf("set")),
    )

    const val PRIME: TreeId = "prime"

    /**
     * 소수 나무. 줄기를 따라 아래에서 위로 건다: 약수와 소수, 그 위에 소인수와 계승.
     * 첫 월드는 자연수 나무의 보스 셋(우듬지, 순서, 짝과 홀)이 연다.
     */
    val PRIME_PLANNED: List<Slot> get() = listOf(
        Slot("prime", GameText["world.prime"], 170f, 452f, emptyList()),
        Slot("factor", GameText["world.factor"], 170f, 352f, listOf("prime")),
    )

    const val LINEAR: TreeId = "linear"

    /**
     * 선형대수 나무. 줄기를 따라 아래에서 위로 건다: 벡터, 그 위에 선형사상.
     * 첫 월드는 대수 나무의 "펴고 묶기" 보스가 연다.
     */
    val LINEAR_PLANNED: List<Slot> get() = listOf(
        Slot("vec", GameText["world.vec"], 170f, 452f, emptyList()),
        Slot("linmap", GameText["world.linmap"], 170f, 352f, listOf("vec")),
    )

    const val CALCULUS: TreeId = "calculus"

    /**
     * 미적분 나무. 줄기를 따라 아래에서 위로 건다: 미분 계산, 그 위에 물결과 자람. 옆 가지에 연쇄 법칙과 사슬 잇기.
     * 첫 월드는 실수 나무의 "미분의 정의" 보스(곱의 미분)가 연다.
     */
    val CALCULUS_PLANNED: List<Slot> get() = listOf(
        Slot("deriv", GameText["world.deriv"], 170f, 452f, emptyList()),
        // 물결과 자람은 조금만 올려 건다. 도전 판이 남았을 때의 셋째 줄이 미분 계산 등불에 닿지 않게 하되,
        // 이름표가 연쇄 법칙의 이름표와 같은 높이에 오지 않게 한다(영어 이름은 둘이 맞닿을 만큼 길다).
        Slot("wave", GameText["world.wave"], 170f, 346f, listOf("deriv")),
        // 연쇄 법칙은 미분 계산에서 오른쪽으로 난 가지이고, 사슬 잇기는 그 위에 걸린다.
        // 옆 가지의 등불 셋은 세로로 110쯤씩 띄운다. 도전 판이 남으면 이름 아래에 줄이 셋이 되어 아래 등불까지 내려오기 때문이다.
        Slot("chain", GameText["world.chain"], 272f, 330f, listOf("deriv")),
        Slot("link", GameText["world.link"], 290f, 226f, listOf("chain")),
        // 삼각함수 묶음: 덧셈정리는 사슬 잇기 위의 가지 끝이고, 삼각함수의 미분은 거기서 우듬지로 건너간다.
        // 삼각함수의 미분은 이름이 길다(영어는 서른 글자). 이름표와 판 수 줄이 덧셈정리의 등불보다 위에서 끝나게 높이를 벌려 둔다.
        Slot("angle", GameText["world.angle"], 290f, 116f, listOf("link")),
        Slot("trig", GameText["world.trig"], 190f, 28f, listOf("angle")),
    )

    const val PROB: TreeId = "prob"

    /**
     * 확률 나무. 사건이 맨 아래이고 그 위가 확률의 덧셈이다. 그 보스가 둘을 연다: 줄기 위의 조건부 확률과 옆 가지의 기댓값.
     * 첫 월드는 대수 나무의 "펴고 묶기" 보스가 연다.
     */
    val PROB_PLANNED: List<Slot> get() = listOf(
        Slot("event", GameText["world.event"], 170f, 452f, emptyList()),
        Slot("chance", GameText["world.chance"], 170f, 352f, listOf("event")),
        Slot("cond", GameText["world.cond"], 170f, 238f, listOf("chance")),
        Slot("expect", GameText["world.expect"], 262f, 300f, listOf("chance")),
    )

    const val REAL: TreeId = "real"

    /**
     * 실수 나무. 줄기를 따라 아래에서 위로 건다: 순서, 양수와 곱, 절댓값, 그 위로 극한과 극한의 법칙, 곱의 극한, 연속, 미분의 정의.
     * 첫 월드는 대수 나무의 체 보스가 연다.
     */
    val REAL_PLANNED: List<Slot> get() = listOf(
        Slot("less", GameText["world.less"], 170f, 452f, emptyList()),
        Slot("posit", GameText["world.posit"], 170f, 352f, listOf("less")),
        Slot("abs", GameText["world.abs"], 170f, 238f, listOf("posit")),
        // 둘째 묶음: 극한은 절댓값에서 오른쪽 위로 난 가지이고, 극한의 법칙은 거기서 줄기 꼭대기로 올라간다.
        Slot("limit", GameText["world.limit"], 236f, 180f, listOf("abs")),
        Slot("limlaw", GameText["world.limlaw"], 160f, 96f, listOf("limit")),
        // 셋째 묶음: 곱의 극한은 줄기 꼭대기에서 오른쪽 가지로 건너가고, 연속은 그 위 우듬지에 걸린다.
        Slot("limmul", GameText["world.limmul"], 286f, 110f, listOf("limlaw")),
        Slot("cont", GameText["world.cont"], 222f, 44f, listOf("limmul")),
        // 넷째 묶음: 미분의 정의는 우듬지에서 왼쪽 가지로 건너간다.
        Slot("der", GameText["world.der"], 92f, 44f, listOf("cont")),
    )

    val PLANNED: List<Slot> get() = listOf(
        Slot("seed", GameText["world.seed"], 170f, 452f, emptyList()),
        Slot("add", GameText["world.add"], 170f, 352f, listOf("seed")),
        Slot("mul", GameText["world.mul"], 140f, 238f, listOf("add")),
        Slot("pow", GameText["world.pow"], 160f, 96f, listOf("mul")),
        Slot("implication", GameText["world.implication"], 262f, 300f, listOf("add")),
        Slot("cancel", GameText["world.cancel"], 290f, 206f, listOf("implication")),
        Slot("inequality", GameText["world.inequality"], 286f, 110f, listOf("cancel")),
        Slot("integer", GameText["world.integer"], 220f, 168f, listOf("mul", "inequality")),
        Slot("canopy", GameText["world.canopy"], 222f, 44f, listOf("pow", "inequality", "integer")),
        // 1.5 의 두 월드. 뺄셈은 덧셈에서 왼쪽으로 난 가지(함의 숲의 맞은편)이고, 순서는 부등식 위의 오른쪽 끝이다.
        Slot("sub", GameText["world.sub"], 76f, 300f, listOf("add")),
        Slot("order", GameText["world.order"], 318f, 28f, listOf("inequality", "pow")),
        // 1.7 의 두 월드. 나무 왼쪽의 빈 곳에 건다: 짝과 홀은 정수론에서 줄기 뒤를 지나 왼쪽 위로, 뺄셈과 순서는 뺄셈 바로 위로 자란다.
        // 둘 다 순서 9번도 깨야 열리지만 순서는 나무의 반대쪽 끝이라 점선을 긋지 않는다. 잠금 문구가 두 조건을 말한다.
        Slot("parity", GameText["world.parity"], 60f, 92f, listOf("integer", "order")),
        Slot("suborder", GameText["world.suborder"], 56f, 200f, listOf("sub", "order")),
    )

    /**
     * `worlds.json` 에 있을 때만 거는 자리. 콘텐츠가 없으면 "준비 중" 등불도 걸지 않는다.
     * 입문은 땅속 뿌리 자리다. 나무(씨앗부터)를 오르기 전에 Lean 의 기본 동작을 익히는 곳이다.
     * 줄기 바로 아래에 두면 씨앗 이름표와 겹치고 이름표가 아래 월드 패널에 가려서, 오른쪽 뿌리 끝에 건다.
     */
    val ROOTS: List<Slot> get() = listOf(
        Slot("intro", GameText["world.intro"], 262f, 472f, emptyList()),
    )

    /** 위 표에 없는 id 의 월드가 `worlds.json` 에 생겼을 때 걸어 둘 빈 자리. 나무 왼쪽은 1.7 의 두 월드가 차지해서 아래쪽 빈 곳으로 옮겼다. */
    val SPARE: List<Point> = listOf(Point(308f, 394f), Point(116f, 420f))

    /** 온실 집의 가운데. */
    val GREENHOUSE = Point(60f, 444f)
}
