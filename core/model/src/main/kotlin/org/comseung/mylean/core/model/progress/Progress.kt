package org.comseung.mylean.core.model.progress

import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.TreeId
import org.comseung.mylean.core.model.World
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.hintFree
import org.comseung.mylean.core.model.stageNumbers
import org.comseung.mylean.core.model.text.GameText

enum class StageStatus { LOCKED, OPEN, CLEARED }

/** 월드 트리의 등불 네 가지. */
enum class WorldStatus {
    /** 앞 월드의 보스를 아직 못 깼다. */
    LOCKED,
    /** 열렸지만 한 판도 깨지 않았다. */
    OPEN,
    /** 한 판 이상 깼고 본줄기가 남았다. */
    IN_PROGRESS,
    /** 본줄기(도전 스테이지를 뺀 전부)를 다 깼다. */
    DONE,
}

/** 가진 카드 한 장과 그것을 어디서 얻었는지. */
data class OwnedCard(
    val card: Card,
    /** 묶음: 얻은 월드의 id, 내 정리는 [Progress.CUSTOM_GROUP], 택틱은 [Progress.TACTIC_GROUP]. */
    val group: String,
    /** 이 카드를 준 스테이지. 내 정리는 null. */
    val source: StageId?,
    /** 스테이지에 들어갈 때 미리 받은 것인지(규칙 카드, 새 택틱). 아니면 클리어 보상이다. */
    val given: Boolean,
    /** 띠 오른쪽의 출신 표시: `규칙`, `덧셈 4`, `온실`. */
    val origin: String,
    /** 콘텐츠 전체에서 [source] 가 몇 번째 스테이지인지. 내 정리는 맨 뒤. */
    val sourceOrder: Int,
    /**
     * 내 정리의 증명이 기대는 콘텐츠의 카드(다른 내 정리를 썼으면 그 정리가 기대는 것까지). 콘텐츠의 카드는 비어 있다.
     * 이 카드들을 쓸 수 있는 판에서만 내 정리를 쓸 수 있다([Progress.handFor]).
     */
    val needs: Set<CardId> = emptySet(),
    /**
     * 카드가 적힌 이름공간: 콘텐츠의 카드는 id 의 앞부분(`Grp.mul_assoc` 은 `Grp`), 내 정리는 그 식의 글자 종류([CustomTheorem.namespace]).
     * 판에는 그 판과 같은 이름공간의 카드만 든다.
     */
    val ns: String = namespaceOf(card.id),
)

/**
 * 클리어 기록에서 계산한 지금의 진행 상태. 저장하지 않는다.
 *
 * 규칙은 다섯이다.
 * - 월드는 `requires` 의 스테이지를 모두 깨면 열린다.
 * - 본줄기 스테이지는 월드가 열려 있고 바로 앞 본줄기 스테이지를 깼으면 열린다(월드의 첫 스테이지는 월드가 열리면 열린다).
 *   도전 스테이지는 그 월드의 마지막 본줄기 스테이지(보스)를 깨면 열린다.
 *   순서대로 깨는 동안에는 "앞 스테이지를 모두 깼으면 열린다"와 같은 말이다. 다른 것은 업데이트로 앞쪽에 새 판이 끼었을 때다:
 *   이미 지나간 사람의 길을 새 판이 막지 않고, 새 판은 열린 채로 남는다. 새 판이 여럿 이어서 끼었으면 앞의 것부터 차례로 열린다
 *   (앞 판이 주는 카드를 뒤 판이 쓴다). 풀던 스테이지([compute] 의 `drafts`)도 닫히지 않는다.
 * - 열린 스테이지의 `given` 과 깬 스테이지의 `reward` 가 가진 것이다. 증명된 내 정리가 거기에 더해진다.
 * - 표 월드([World.board], 자연수+)는 열리면 모든 판이 열려 있다. 판을 깨도 아무것도 받지 않는다.
 * - 「정돈」 슬롯 수는 깬 스테이지의 `reward.tidySlots` 가운데 가장 큰 값이다.
 */
class Progress private constructor(
    private val worlds: Worlds,
    /** 깬 스테이지. 콘텐츠에 없는 id 의 기록은 들어 있지 않다. */
    val cleared: Set<StageId>,
    private val stageStatus: Map<StageId, StageStatus>,
    private val worldStatus: Map<WorldId, WorldStatus>,
    /** 깬 스테이지의 보상으로 열린 월드 id. 아직 콘텐츠에 없는 월드(`integer`)와 온실(`custom`)도 여기에 나온다. */
    val unlockedWorlds: Set<WorldId>,
    /** 가진 카드 전부, 얻은 순서대로. 택틱 카드와 「정돈」도 들어 있다. */
    val cards: List<OwnedCard>,
    /** 풀린 택틱 이름, 얻은 순서대로. */
    val tactics: List<String>,
    val tidySlots: Int,
    /** 별의 수: 힌트 없이 깬 판의 수. */
    val stars: Int,
    private val records: Map<StageId, StageRecord>,
    val unlockAll: Boolean,
    /** 제한 모드로 깬 판과 그 기록. 진행(열림, 카드, 별)에는 쓰지 않는다. */
    val restricted: Map<StageId, RestrictedRun> = emptyMap(),
) {
    private val byId: Map<CardId, OwnedCard> = cards.associateBy { it.card.id }

    fun statusOf(stage: StageId): StageStatus = stageStatus[stage] ?: StageStatus.LOCKED

    fun statusOf(world: World): WorldStatus = worldStatus[world.id] ?: WorldStatus.LOCKED

    fun recordOf(stage: StageId): StageRecord? = records[stage]

    /** 이 판의 별을 받았는지: 깼고, 힌트 없이 깬 적이 있다. 입문 월드는 깨기만 하면 받는다. */
    fun starred(stage: StageId): Boolean = records[stage]?.let { starred(worlds, it) } ?: false

    fun owns(card: CardId): Boolean = card in byId

    /** 이 판에서 받은 제한 모드 표시. */
    fun restrictedMark(stage: StageId): RestrictedMark = restricted[stage]?.mark ?: RestrictedMark.NONE

    /**
     * 제한 모드의 스위치가 나오는지: 「정돈」이나 온실을 받은 뒤(덧셈 보스). 그 전에는 두 모드의 손패가 같아서 스위치를 보이지 않는다.
     */
    val restrictedAvailable: Boolean get() = tidySlots > 0 || greenhouseOpen

    /**
     * 제한 모드에서 [stage] 의 손패: 그 판의 `cards` 그대로다(본줄기를 순서대로 깼을 때 그 판에 들고 오는 카드).
     * 뒤에서 얻은 카드와 내 정리는 들지 않는다. `export-content` 가 모범 풀이를 검사하는 손패와 같아서, 어느 판이든 이 손패로 기준 수에 풀린다.
     * 플레이어가 그 카드를 가졌는지는 따지지 않는다(업데이트로 앞에 낀 판을 건너뛴 사람도 같은 조건으로 푼다).
     */
    fun restrictedHandFor(stage: Stage): List<OwnedCard> {
        val all = allCards(worlds).associateBy { it.card.id }
        // 차례도 `stage.cards` 그대로 둔다. 녹화본(가짜 엔진)이 같은 차례로 열었다.
        val tree = worlds.treeOf(stage)
        return stage.cards.mapNotNull { all[it] }.filter { it.card.playable && worlds.handSees(tree, worlds.treeOf(it.group)) }
    }

    /** 제한 모드에서 [stage] 의 택틱: 그 판의 `tactics` 그대로다. 뒤에서 배운 택틱은 따라오지 않는다. */
    fun restrictedTacticsFor(stage: Stage): List<String> = stage.tactics

    /** 온실(커스텀 월드)이 열렸는지. */
    val greenhouseOpen: Boolean get() = CUSTOM_GROUP in unlockedWorlds

    /** 깬 스테이지 수. 월드 트리에 피는 꽃의 수다. */
    val clearedCount: Int get() = cleared.size

    /** 월드 하나에서 깬 본줄기 스테이지 수와 본줄기 전체 수. */
    fun mainLine(world: World): Pair<Int, Int> {
        val main = mainStages(worlds, world)
        return main.count { it.id in cleared } to main.size
    }

    /**
     * 다음에 풀 스테이지: 열려 있고 아직 못 깬 본줄기 스테이지 가운데 첫 번째. 다 깼으면 null.
     * 가지 월드([BRANCH_WORLDS])는 맨 뒤에 본다. 목록에서는 앞쪽에 있어도 가던 길을 끊지 않는다.
     */
    val nextStage: Stage?
        get() = (worlds.worlds.filter { it.id !in BRANCH_WORLDS } + worlds.worlds.filter { it.id in BRANCH_WORLDS }).asSequence()
            .flatMap { mainStages(worlds, it) }
            .firstOrNull { statusOf(it.id) == StageStatus.OPEN }

    /**
     * [stage] 의 손패에 들어가는 카드(등식과 화살표·≠ 카드), 얻은 순서대로.
     *
     * 가진 카드 가운데 그 스테이지와 같은 나무, 같은 수에 대한 것 전부다. 뒤 월드에서 얻은 카드도 앞 월드의 판에서 쓸 수 있다
     * (1.20 부터. 그 전에는 그 판보다 앞에서 얻은 것만 들었다). 빼는 것은 하나, 그 판이 증명하려는 바로 그 정리의 카드다:
     * 다시 풀 때 자기 자신으로 한 수에 끝나지 않게 한다.
     *
     * 손패를 함께 쓰는 나무들 사이에서는 그 판에 없는 종류의 글자(벡터, 사건, 함수)에 대한 나무의 카드가 들지 않는다
     * ([Worlds.handSees]). 체의 판에 벡터의 규칙이나 사건의 `inter_union` 이 보이던 것을 뺐다.
     *
     * 판을 만들고 검사하는 기준은 그대로 `worlds.json` 의 `stage.cards` 다(본줄기를 순서대로 깼을 때 확실히 가진 카드).
     * 그 카드들은 순서대로 온 사람의 이 손패에 모두 들어 있다(테스트가 확인한다).
     *
     * 증명된 내 정리는 그 증명이 기대는 카드([OwnedCard.needs])가 모두 이 손패에 있을 때 들어간다.
     * 이 판의 정리로 증명한 내 정리를 들고 와서 위의 규칙을 뚫지 못하게 하려는 것이다.
     */
    fun handFor(stage: Stage): List<OwnedCard> {
        // 손패는 나무 안에서만 쌓인다: 다른 나무에서 얻은 카드는 이 판의 수에 대한 것이 아니다.
        // 손패를 함께 쓰는 나무(자연수와 소수)는 한 나무로 친다.
        val tree = worlds.handOf(stage)
        // 한 나무에 수의 종류가 둘일 수 있다(대수 나무의 군 `G` 와 환 `R`). 판에는 제 수에 대한 카드만 든다.
        val kind = namespaceOf(stage.theorem)
        val own = worlds.treeOf(stage)
        fun seen(owned: OwnedCard) = worlds.handSees(own, worlds.treeOf(owned.group))
        var earned = cards.filter { owned ->
            owned.card.playable && owned.source != null && treeOf(owned) == tree && seen(owned) &&
                namespaceOf(owned.card.id) == kind && owned.card.id != stage.theorem
        }
        if (unlockAll) {
            // 개발자 메뉴로 다 열어 둔 때에는 깨지 않은 앞 스테이지의 보상도 있어야 풀 수 있다.
            val have = earned.map { it.card.id }.toSet()
            val all = allCards(worlds).associateBy { it.card.id }
            earned = (earned + stage.cards.filter { it !in have }.mapNotNull { all[it] }.filter { it.card.playable && seen(it) })
                .sortedBy { it.sourceOrder }
        }
        // 내 정리는 그 글자의 종류와 같은 판에만 든다(1.15 까지는 자연수뿐이었다). 군에 대한 내 정리는 군의 판에.
        val here = earned.map { it.card.id }.toSet()
        return earned + customCards.filter { owned -> owned.ns == kind && here.containsAll(owned.needs) }
    }

    /**
     * [stage] 에서 쓸 수 있는 택틱: 그 판이 허용하는 것(`stage.tactics`)에 지금까지 풀린 택틱을 더한 것.
     * 뒤 월드에서 배운 택틱도 앞 월드의 판에서 쓸 수 있다(1.20 부터). 자연수 밖의 나무에는 귀납이 없다.
     * 판을 검사하는 기준은 그대로 `stage.tactics` 이고, 기록에 적는 스테이지별 버전도 그것으로 만든다.
     */
    fun tacticsFor(stage: Stage): List<String> {
        val nat = worlds.handOf(stage) == Tree.NAT
        return (stage.tactics + tactics.filter { nat || it != NAT_ONLY_TACTIC }).distinct()
    }

    /** 증명된 내 정리, 증명한 순서대로. */
    val customCards: List<OwnedCard> get() = cards.filter { it.source == null && it.card.playable }

    /**
     * 온실의 증명 화면에서 쓰는 손패: [ns] 이름공간에서 가진 카드 전부와 같은 이름공간의 증명된 내 정리. 판의 손패와 달리 어디서 얻었는지를 따지지 않는다.
     * 자연수(`MyNat`)는 1.14 까지와 같이 자연수 나무의 택틱과 규칙 카드까지 모두다.
     * [except] 는 지금 증명하려는 정리다(다시 증명할 때 자기 자신을 쓸 수 없다).
     */
    fun greenhouseHand(except: CardId? = null, ns: String = "MyNat"): List<OwnedCard> =
        cards.filter { owned ->
            owned.card.playable && owned.card.id != except &&
                if (owned.source == null) owned.ns == ns
                else if (ns == "MyNat") treeOf(owned) == Tree.NAT
                else owned.ns == ns
        }

    /** [card] 의 손패가 쌓이는 나무([Worlds.handOf]). 택틱 카드와 내 정리는 자연수 나무로 친다. */
    fun treeOf(card: OwnedCard): TreeId = worlds.handOf(worlds.treeOf(card.group))

    companion object {
        const val CUSTOM_GROUP = "custom"

        /** 자연수 나무에서만 쓰는 택틱(`Garden/Catalog.lean` 의 `natOnlyTactics`). */
        const val NAT_ONLY_TACTIC = "induction"

        /**
         * 본줄기 옆으로 난 가지 월드. 뺄셈은 덧셈 보스가 열지만 곱셈으로 가는 길 위에 있지 않다.
         * 손패가 목록 순서로 쌓여서 목록에서는 덧셈 바로 뒤에 두었고(뒤 월드의 택틱이 따라오지 않게),
         * "다음에 풀 판"에서는 다른 월드를 다 본 뒤에 권한다.
         */
        val BRANCH_WORLDS: Set<WorldId> = setOf("sub")

        /** 스테이지에 들어갈 때 받은 카드(규칙 카드, 새 택틱)의 출신 표시. */
        val RULE_ORIGIN: String get() = GameText["origin.rule"]
        const val TACTIC_GROUP = "tactic"

        fun compute(
            worlds: Worlds,
            records: Collection<StageRecord>,
            customTheorems: List<CustomTheorem> = emptyList(),
            /** 개발자 메뉴: 모든 월드와 스테이지를 열어 둔다. 가진 카드는 그대로다. */
            unlockAll: Boolean = false,
            /** 풀던 스테이지. 월드가 열려 있으면 이 스테이지들도 열려 있다(바로 앞에 새 판이 끼어도 이어서 풀 수 있다). */
            drafts: Collection<StageId> = emptyList(),
        ): Progress {
            val stages = worlds.stages.associateBy { it.id }
            val kept = records.filter { it.stageId in stages }.associateBy { it.stageId }
            // 제한 모드의 기록은 이름 앞에 머리가 붙어 있어 위에서 빠진다. 여기서 따로 모은다.
            val restricted = LinkedHashMap<StageId, RestrictedRun>()
            for (record in records) {
                val id = Restricted.stageOf(record.stageId) ?: continue
                if (id in stages) restricted[id] = Restricted.runOf(record)
            }
            val cleared = kept.keys

            val unlocked = LinkedHashSet<WorldId>()
            // 콘텐츠에 있는 월드는 아래에서 `requires` 를 모두 깼을 때만 열린다. 여는 판이 둘인 월드(정수론)가
            // 한쪽 보상만으로 열리면 안 된다. 보상은 콘텐츠에 없는 곳(온실 `custom`, 아직 없는 월드)만 바로 연다.
            val inContent = worlds.worlds.map { it.id }.toSet()
            for (stage in worlds.stages) if (stage.id in cleared) unlocked.addAll(stage.reward.worlds.filter { it !in inContent })

            val stageStatus = HashMap<StageId, StageStatus>()
            val worldStatus = HashMap<WorldId, WorldStatus>()
            for (world in worlds.worlds) {
                val open = unlockAll || world.requires.all { it in cleared }
                if (open) unlocked.add(world.id)
                val main = mainStages(worlds, world)
                val mainDone = main.all { it.id in cleared }
                val bossCleared = gate(main)?.id in cleared
                var previousCleared = true
                for (id in world.stages) {
                    val stage = stages[id] ?: continue
                    val reachable = when {
                        !open -> false
                        unlockAll -> true
                        id in drafts -> true
                        // 표 월드는 차례가 없다. 열리면 모든 판을 고를 수 있다.
                        world.board -> true
                        stage.kind == StageKind.CHALLENGE -> bossCleared
                        else -> previousCleared
                    }
                    stageStatus[id] = when {
                        id in cleared -> StageStatus.CLEARED
                        reachable -> StageStatus.OPEN
                        else -> StageStatus.LOCKED
                    }
                    if (stage.kind != StageKind.CHALLENGE) previousCleared = id in cleared
                }
                worldStatus[world.id] = when {
                    !open -> WorldStatus.LOCKED
                    // 표 월드에는 본줄기가 없다. 모든 판을 깨야 끝난 것이다.
                    world.board -> when {
                        world.stages.isNotEmpty() && world.stages.all { it in cleared } -> WorldStatus.DONE
                        world.stages.any { it in cleared } -> WorldStatus.IN_PROGRESS
                        else -> WorldStatus.OPEN
                    }
                    main.isNotEmpty() && mainDone -> WorldStatus.DONE
                    world.stages.any { it in cleared } -> WorldStatus.IN_PROGRESS
                    else -> WorldStatus.OPEN
                }
            }

            // 가진 것: 열린 스테이지의 given, 깬 스테이지의 reward. 한 번 얻은 카드는 처음 얻은 자리로 센다.
            val owned = LinkedHashMap<CardId, OwnedCard>()
            val tactics = LinkedHashSet<String>()
            var tidySlots = 0
            for (candidate in allCards(worlds)) {
                val source = candidate.source ?: continue
                val status = stageStatus[source] ?: StageStatus.LOCKED
                // 다 열어 둔 것만으로는 카드를 주지 않는다. 깨서 연 스테이지의 것만 준다.
                val reached = if (unlockAll) reachedWithoutUnlock(worlds, source, cleared) else status != StageStatus.LOCKED
                val has = if (candidate.given) reached || source in cleared else source in cleared
                if (!has) continue
                owned.putIfAbsent(candidate.card.id, candidate)
                if (candidate.card.kind == CardKind.TACTIC) tactics.add(candidate.card.id)
            }
            for (stage in worlds.stages) if (stage.id in cleared) tidySlots = maxOf(tidySlots, stage.reward.tidySlots)
            if (tidySlots > 0) {
                worlds.cards.firstOrNull { it.kind == CardKind.TIDY }?.let { tidy ->
                    val from = worlds.stages.first { it.id in cleared && it.reward.tidySlots > 0 }
                    owned.putIfAbsent(
                        tidy.id,
                        OwnedCard(tidy, TACTIC_GROUP, from.id, given = false, origin = GameText["origin.reward"], sourceOrder = stageOrder(worlds).getValue(from.id)),
                    )
                }
            }
            // 증명된 내 정리. 증명이 기대는 내 정리가 (지워졌거나 다시 증명해야 해서) 없으면 그것도 카드가 되지 못한다.
            val proved = customTheorems.filter { it.proved }.sortedBy { it.provedAt }
            val needs = HashMap<CardId, Set<CardId>>()
            val customIds = customTheorems.map { it.leanName }.toSet()
            val contentIds = worlds.cards.map { it.id }.toSet()
            proved.forEachIndexed { i, theorem ->
                val content = LinkedHashSet<CardId>()
                var usable = true
                for (used in theorem.uses) {
                    val inner = needs[used]
                    when {
                        inner != null -> content.addAll(inner)
                        used in customIds -> usable = false
                        // 카드가 아닌 상수(택틱이 남긴 `MyNat.induction`)는 따지지 않는다.
                        used in contentIds -> content.add(used)
                    }
                }
                if (!usable) return@forEachIndexed
                needs[theorem.leanName] = content
                val face = theorem.card
                // 내 정리도 카테고리(연산)가 있다. 손패는 그 연산의 탭에 콘텐츠의 카드와 함께 놓는다.
                val card = Card(theorem.leanName, theorem.name, CardKind.CUSTOM, face.statement, face.rewritable, op = theorem.category.id, slots = face.slots)
                owned.putIfAbsent(
                    card.id,
                    OwnedCard(
                        card, CUSTOM_GROUP, source = null, given = false, origin = greenhouseOrigin(theorem.namespace),
                        sourceOrder = Int.MAX_VALUE - proved.size + i, needs = content, ns = theorem.namespace,
                    ),
                )
            }

            return Progress(
                worlds = worlds,
                cleared = cleared,
                stageStatus = stageStatus,
                worldStatus = worldStatus,
                unlockedWorlds = unlocked,
                cards = owned.values.sortedBy { it.sourceOrder },
                tactics = tactics.toList(),
                tidySlots = tidySlots,
                stars = kept.values.count { starred(worlds, it) },
                records = kept,
                unlockAll = unlockAll,
                restricted = restricted,
            )
        }

        /**
         * 별의 규칙은 여기 한 곳이다: 힌트 없이 깼거나, 힌트가 별을 막지 않는 판([hintFree])이다.
         * 수가 기준보다 많아도, 예전 규칙으로 별 1~2개였던 기록도 같은 식으로 본다.
         */
        fun starred(worlds: Worlds, record: StageRecord): Boolean =
            !record.hintUsed || worlds.stages.firstOrNull { it.id == record.stageId }?.hintFree == true

        /** 도전 스테이지를 뺀 본줄기, 진행 순서대로. */
        fun mainStages(worlds: Worlds, world: World): List<Stage> {
            val stages = worlds.stages.associateBy { it.id }
            return world.stages.mapNotNull { stages[it] }.filter { it.kind != StageKind.CHALLENGE }
        }

        /** 콘텐츠 전체에서의 스테이지 순서: 월드 순서대로, 월드 안에서는 진행 순서대로. */
        fun stageOrder(worlds: Worlds): Map<StageId, Int> {
            val order = LinkedHashMap<StageId, Int>()
            for (world in worlds.worlds) for (id in world.stages) order.putIfAbsent(id, order.size)
            // 어느 월드에도 없는 스테이지는 맨 뒤에 둔다.
            for (stage in worlds.stages) order.putIfAbsent(stage.id, order.size)
            return order
        }

        /**
         * 콘텐츠가 줄 수 있는 모든 카드와 그 출처, 얻는 순서대로.
         * 한 스테이지 안에서는 들어갈 때 받는 것(택틱, 씨앗)이 클리어 보상보다 앞이다.
         */
        fun allCards(worlds: Worlds): List<OwnedCard> {
            val cards = worlds.cards.associateBy { it.id }
            val stages = worlds.stages.associateBy { it.id }
            val worldOf = worlds.worlds.associateBy { it.id }
            val numbers = worlds.stageNumbers()
            val out = LinkedHashMap<CardId, OwnedCard>()
            for ((id, at) in stageOrder(worlds)) {
                val stage = stages[id] ?: continue
                val worldName = worldOf[stage.world]?.name ?: stage.world
                for (tactic in stage.given.tactics) {
                    val card = cards[tactic] ?: Card(tactic, tactic, CardKind.TACTIC, "", rewritable = false)
                    out.putIfAbsent(card.id, OwnedCard(card, TACTIC_GROUP, id, given = true, origin = worldName, sourceOrder = at))
                }
                for (cardId in stage.given.cards) {
                    val card = cards[cardId] ?: continue
                    out.putIfAbsent(cardId, OwnedCard(card, stage.world, id, given = true, origin = RULE_ORIGIN, sourceOrder = at))
                }
                for (cardId in stage.reward.cards) {
                    val card = cards[cardId] ?: continue
                    val label = GameText["origin.stage", worldName, numbers[id] ?: id.substringAfter('.')]
                    out.putIfAbsent(cardId, OwnedCard(card, stage.world, id, given = false, origin = label, sourceOrder = at))
                }
            }
            return out.values.toList()
        }

        /**
         * 도전 판을 여는 판: 본줄기([main])의 보스. 보스 뒤에 본줄기 판이 더 있어도(덧셈의 `add.tidy`) 보스를 깨면 도전 판이 열린다.
         * 보스가 없는 월드에서는 본줄기의 마지막 판이다.
         */
        fun gate(main: List<Stage>): Stage? = main.lastOrNull { it.kind == StageKind.BOSS } ?: main.lastOrNull()

        /** [stage] 가 "다 열기" 없이도 열려 있었을지. */
        private fun reachedWithoutUnlock(worlds: Worlds, stage: StageId, cleared: Set<StageId>): Boolean {
            val s = worlds.stages.firstOrNull { it.id == stage } ?: return false
            val world = worlds.worlds.firstOrNull { it.id == s.world } ?: return false
            if (!world.requires.all { it in cleared }) return false
            if (world.board) return true
            val main = mainStages(worlds, world)
            if (s.kind == StageKind.CHALLENGE) return gate(main)?.id in cleared
            val at = main.indexOfFirst { it.id == stage }
            return at == 0 || main.getOrNull(at - 1)?.id in cleared
        }
    }
}

/** 정리 이름의 이름공간: `Rng.add_zero` 의 `Rng`. 수의 종류마다 하나다(`MyNat`, `Grp`, `Rng`). */
private fun namespaceOf(name: String): String = name.substringBeforeLast('.', "")

/** 내 정리 카드 띠의 출신: 자연수는 "온실", 다른 종류는 "온실 · 군"(1.15). */
fun greenhouseOrigin(ns: String): String {
    val sort = when (ns) {
        "Grp" -> "group"
        "Rng" -> "ring"
        "Sets" -> "set"
        "Logic" -> "prop"
        else -> return GameText["origin.greenhouse"]
    }
    return GameText["origin.greenhouse.sort", GameText["greenhouse.sort.$sort"]]
}
