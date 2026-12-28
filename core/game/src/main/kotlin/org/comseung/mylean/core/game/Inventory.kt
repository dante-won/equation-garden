package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.stageNumbers
import org.comseung.mylean.core.model.isCurrent
import org.comseung.mylean.core.model.stageNumber
import org.comseung.mylean.core.game.garden.Board
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardExample
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.OwnedCard
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.progress.StageStatus
import org.comseung.mylean.core.model.text.GameText

/** 인벤토리 탭의 카드 한 장. */
data class InventoryCard(
    val id: CardId,
    val kind: CardKind,
    val name: String,
    val statement: String,
    /** 띠 오른쪽의 출신 표시: `규칙`, `덧셈 4`, `온실`. */
    val origin: String,
    /** 이 카드를 준 스테이지. 내 정리는 null. */
    val source: StageId?,
)

/** 인벤토리 탭의 묶음 하나. 위쪽 칩 하나가 묶음 하나다: "덧셈 7". */
data class InventoryGroup(val id: String, val label: String, val cards: List<InventoryCard>) {
    val chip: String get() = "$label ${cards.size}"
}

/**
 * 택틱 카드와 함께 쓰는 것 한 줄. `rw` 에는 방향 토글(←), 한 곳만 바꾸기(`nth_rw`), 가정에 쓰기(`at`)가 딸려 있는데,
 * 셋 다 `rw` 단추에 얹혀 있어서 `rw` 의 설명만 읽으면 있는 줄 모른다. 가진 것만 보여 준다.
 */
data class Companion(val name: String, val about: String)

/** 카드를 눌렀을 때 올라오는 시트: 카드의 뒷면. */
data class CardBack(
    val card: InventoryCard,
    /** "덧셈 4 · 순서 바꾸기 · ★★★" */
    val subtitle: String,
    /** "뒷면 · 내가 쓴 증명 6수". 증명이 없는 카드(씨앗, 택틱)는 null. */
    val proofTitle: String?,
    /** 내가 쓴 증명, 한 줄에 한 수. */
    val script: List<String>,
    /** 증명 대신, 또는 증명 아래에 보이는 한 줄. */
    val note: String?,
    /** "다시 풀기"로 열 스테이지. 없으면 버튼을 그리지 않는다. */
    val replay: StageId?,
    /** 증명을 검사한 콘텐츠가 지금 것과 다른지. 켜져 있으면 "다시 풀어 보기"를 권한다. */
    val stale: Boolean,
    /** 카드 사전: 쉬운 설명. 콘텐츠에 없으면 빈 문자열. */
    val about: String = "",
    /** 카드 사전: 바꾸기 전과 후의 예. 없으면 빈 예시. */
    val example: CardExample = CardExample(),
    /** 아직 얻지 못한 카드(도감의 실루엣). 식과 설명을 가리고 어디서 얻는지만 보여 준다. */
    val locked: Boolean = false,
    /** 택틱 카드의 "함께 쓰는 것". 가진 것만 들어 있고, 없으면 칸을 그리지 않는다. */
    val companions: List<Companion> = emptyList(),
)

/** 도감의 한 칸: 게임에 나오는 카드 한 장과 그것을 가졌는지. */
data class DexEntry(val card: InventoryCard, val owned: Boolean) {
    /** 실루엣에 쓰는 이름. 얻기 전에는 "???" 다. */
    val shownName: String get() = if (owned) card.name else "???"
}

/** 도감의 묶음: 월드 하나(그 월드에서 얻는 카드), 또는 택틱. */
data class DexGroup(val id: String, val label: String, val entries: List<DexEntry>) {
    val owned: Int get() = entries.count { it.owned }
    /** "씨앗 3 / 5" */
    val chip: String get() = "$label $owned / ${entries.size}"
}

/**
 * 인벤토리 탭. 가진 카드를 증명 화면의 카드 서랍과 같은 월드별 묶음으로 보여 준다.
 * 가진 카드는 저장하지 않고 [Progress] 에서 받는다.
 */
object Inventory {
    const val TACTICS = Progress.TACTIC_GROUP
    const val GREENHOUSE = Progress.CUSTOM_GROUP

    /**
     * 묶음: 최근 월드부터 월드별, 택틱, 온실. 빈 묶음은 만들지 않는다.
     * [query] 가 있으면 이름이나 모양이 맞는 카드만 남긴다([CardSearch]).
     */
    fun groups(worlds: Worlds, progress: Progress, query: String = ""): List<InventoryGroup> {
        fun pick(group: String) = progress.cards
            .filter { it.group == group }
            .map(::toCard)
            .filter { CardSearch.matches(it.name, it.statement, query) }

        val out = ArrayList<InventoryGroup>()
        for (world in worlds.worlds.reversed()) out.add(InventoryGroup(world.id, world.name, pick(world.id)))
        out.add(InventoryGroup(TACTICS, GameText["inventory.group.tactics"], pick(TACTICS)))
        out.add(InventoryGroup(GREENHOUSE, GameText["inventory.group.greenhouse"], pick(GREENHOUSE)))
        return out.filter { it.cards.isNotEmpty() }
    }

    fun toCard(owned: OwnedCard): InventoryCard = InventoryCard(
        id = owned.card.id,
        kind = owned.card.kind,
        name = if (owned.card.kind == CardKind.TIDY) GameText["tidy.card_name", owned.card.name] else owned.card.name,
        statement = owned.card.statement,
        origin = owned.origin,
        source = owned.source,
    )

    /** 도감 탭의 묶음 id. */
    const val DEX = "dex"

    /**
     * 도감: 게임에 나오는 카드 전부를 얻는 곳(월드) 순서로. 가진 카드는 그대로, 못 얻은 카드는 실루엣이다.
     * 택틱 카드는 맨 뒤 "택틱" 묶음에 모은다. 내 정리는 콘텐츠가 아니라서 없다.
     */
    fun dex(worlds: Worlds, progress: Progress): List<DexGroup> {
        val where = HashMap<CardId, Pair<String, Stage>>() // 카드 → (월드 id, 처음 나오는 스테이지)
        for (world in worlds.worlds) {
            for (id in world.stages) {
                val stage = worlds.stages.firstOrNull { it.id == id } ?: continue
                for (c in stage.given.cards + stage.given.tactics + stage.reward.cards) where.putIfAbsent(c, world.id to stage)
            }
        }
        val numbers = worlds.stageNumbers()
        fun entry(card: Card): DexEntry {
            val owned = progress.cards.firstOrNull { it.card.id == card.id }
            val stage = where[card.id]?.second
            val origin = owned?.origin ?: stage?.let { s ->
                val world = worlds.worlds.firstOrNull { it.id == s.world }?.name ?: s.world
                GameText["origin.stage", world, numbers[s.id] ?: s.id.substringAfter('.')]
            } ?: ""
            return DexEntry(
                InventoryCard(card.id, card.kind, if (card.kind == CardKind.TIDY) GameText["tidy.card_name", card.name] else card.name, card.statement, origin, stage?.id),
                owned = owned != null,
            )
        }
        val out = ArrayList<DexGroup>()
        val tactics = worlds.cards.filter { it.kind == CardKind.TACTIC || it.kind == CardKind.TIDY }
        for (world in worlds.worlds) {
            val cards = worlds.cards.filter { it !in tactics && where[it.id]?.first == world.id }
            if (cards.isNotEmpty()) out.add(DexGroup(world.id, world.name, cards.map(::entry)))
        }
        if (tactics.isNotEmpty()) out.add(DexGroup(TACTICS, GameText["inventory.group.tactics"], tactics.map(::entry)))
        return out
    }

    /** 도감 칸을 눌렀을 때의 시트. 가진 카드는 [back] 과 같고, 못 얻은 카드는 어디서 얻는지만 알려 준다. */
    fun dexBack(entry: DexEntry, worlds: Worlds, progress: Progress): CardBack {
        if (entry.owned) return back(entry.card, worlds, progress)
        val where = entry.card.source?.let { id -> worlds.stages.firstOrNull { it.id == id } }
        return CardBack(
            card = entry.card.copy(name = entry.shownName, statement = ""),
            subtitle = GameText["back.unknown"],
            proofTitle = null, script = emptyList(),
            note = where?.let { GameText["back.unknown.where", it.name, entry.card.origin] } ?: GameText["back.unknown.nowhere"],
            replay = null, stale = false, locked = true,
        )
    }

    /**
     * 증명 화면에서 카드를 길게 눌렀을 때의 카드 사전. 증명 기록 없이, 콘텐츠의 설명과 예시만 보여 준다.
     * 가정(`h`, `ih`)은 콘텐츠의 카드가 아니라서 식만 보인다.
     */
    fun page(card: HandCard, worlds: Worlds): CardBack {
        val content = worlds.cards.firstOrNull { it.id == card.key }
        val kind = content?.kind ?: if (card.kind == HandCardKind.CUSTOM) CardKind.CUSTOM else CardKind.THEOREM
        val inv = InventoryCard(card.key, kind, card.name, card.statement, card.origin, null)
        val subtitle = when (card.kind) {
            HandCardKind.HYP -> GameText[if (card.name == "ih") "back.page.ih" else "back.page.hyp"]
            HandCardKind.SEED -> GameText["back.page.seed"]
            HandCardKind.CUSTOM -> GameText["back.page.custom"]
            HandCardKind.THEOREM -> card.origin.takeIf { it.isNotBlank() }?.let { GameText["back.page.theorem.from", it] } ?: GameText["back.page.theorem"]
        }
        return CardBack(
            card = inv, subtitle = subtitle, proofTitle = null, script = emptyList(), note = null,
            replay = null, stale = false,
            about = content?.about.orEmpty(), example = content?.example ?: CardExample(),
        )
    }

    /**
     * 택틱 카드 하나의 사전 쪽. 택틱 줄의 버튼을 길게 누르면 열린다.
     * [stage] 를 주면 그 판에서 `rw` 와 함께 쓸 수 있는 것(←, `nth_rw`, `at`)이 "함께 쓰는 것"으로 붙는다.
     * [allowed] 는 그 판에서 쓸 수 있는 택틱이다(플레이어가 풀어 둔 것을 더한 것. 주지 않으면 판이 허용하는 것).
     */
    fun tacticPage(name: String, worlds: Worlds, stage: Stage? = null, allowed: List<String> = stage?.tactics.orEmpty()): CardBack? {
        val content = worlds.cards.firstOrNull { it.id == name } ?: return null
        val with = if (stage == null) emptyList() else {
            val upToHere = worlds.stages.take(worlds.stages.indexOfFirst { it.id == stage.id } + 1)
            companions(name, worlds, has = { it in allowed }, reverse = upToHere.any(::usesReverse))
        }
        return CardBack(
            card = InventoryCard(content.id, content.kind, content.name, "", "", null),
            subtitle = GameText["back.page.tactic"], proofTitle = null, script = emptyList(), note = null,
            replay = null, stale = false, about = content.about, example = content.example, companions = with,
        )
    }

    /** `rw` 에 딸린 것 가운데 가진 것. 다른 택틱에는 없다. */
    private fun companions(tactic: String, worlds: Worlds, has: (String) -> Boolean, reverse: Boolean): List<Companion> {
        if (tactic != TacticDraft.RW) return emptyList()
        fun name(id: String) = worlds.cards.firstOrNull { it.id == id }?.name ?: id
        return listOfNotNull(
            if (reverse) Companion(REVERSE_NAME, GameText["back.with.reverse"]) else null,
            if (has(NTH_RW)) Companion(name(NTH_RW), GameText["back.with.nth_rw"]) else null,
            if (has(AT)) Companion(name(AT), GameText["back.with.at"]) else null,
        )
    }

    /** 모범 풀이에 ← 가 나오는 판. 방향 토글은 그런 판을 처음 만날 때 알려 준다([Tips.reverse]). */
    private fun usesReverse(stage: Stage): Boolean = stage.solution.any { '←' in it }

    private const val REVERSE_NAME = "←"
    private const val NTH_RW = "nth_rw"
    private const val AT = "at"

    /** 카드의 뒷면. 정리 카드는 그 스테이지의 최고 기록 증명을 보여 준다. */
    fun back(
        card: InventoryCard,
        worlds: Worlds,
        progress: Progress,
        customTheorems: List<CustomTheorem> = emptyList(),
    ): CardBack {
        val content = worlds.cards.firstOrNull { it.id == card.id }
        val with = if (card.kind != CardKind.TACTIC) emptyList() else {
            val owned = progress.cards.map { it.card.id }.toSet()
            // ← 는 카드가 아니다. 그것이 필요한 판을 열어 봤으면 아는 것으로 친다.
            val reverse = worlds.stages.any { usesReverse(it) && progress.statusOf(it.id) != StageStatus.LOCKED }
            companions(card.id, worlds, has = { it in owned }, reverse = reverse)
        }
        return backOf(card, worlds, progress, customTheorems)
            .copy(about = content?.about.orEmpty(), example = content?.example ?: CardExample(), companions = with)
    }

    /**
     * 지도에서 깬 판의 "내 증명"을 눌렀을 때의 시트. 인벤토리에서 정리 카드의 뒷면으로만 보이던 증명을 판에서 바로 본다.
     * 카드를 주지 않는 판(연습, 보스, 표 월드)의 증명은 여기서만 보인다. 기록이 없으면 null 이고 화면은 단추를 그리지 않는다.
     *
     * 제한 모드가 켜져 있으면 제한 모드로 쓴 증명을 먼저 보이고, 그 판을 제한 모드로 깬 적이 없으면 보통의 증명을 보인다.
     * 지도에 이미 "다시 하기"가 있으므로 시트에는 "다시 풀기"를 두지 않는다([CardBack.replay] 가 null).
     */
    fun stageBack(stage: Stage, worlds: Worlds, progress: Progress, restrictedMode: Boolean = false): CardBack? {
        val run = if (restrictedMode) progress.restricted[stage.id]?.takeIf { it.script.isNotEmpty() } else null
        val record = progress.recordOf(stage.id)
        if (run == null && record == null) return null
        val world = worlds.worlds.firstOrNull { it.id == stage.world }
        // 이 판이 정리 카드를 주면 그 카드의 이름과 식을, 아니면 판의 이름과 목표 식을 머리에 적는다.
        val reward = stage.reward.cards.firstNotNullOfOrNull { id -> worlds.cards.firstOrNull { it.id == id && it.kind == CardKind.THEOREM } }
        val card = InventoryCard(
            id = reward?.id ?: stage.id,
            kind = CardKind.THEOREM,
            name = reward?.name ?: stage.name,
            statement = reward?.statement ?: if (world?.board == true) Board.problem(stage) else stage.goal.target,
            origin = "",
            source = stage.id,
        )
        val where = GameText["back.where", world?.name ?: stage.world, worlds.stageNumber(stage.id), stage.name]
        val subtitle = listOfNotNull(where, if (progress.starred(stage.id)) "★" else null).joinToString(" · ")
        if (run != null) {
            return CardBack(
                card = card, subtitle = subtitle,
                proofTitle = GameText["stage.proof_title.restricted", run.moves, WorldMap.markGlyph(run.mark)],
                script = run.script,
                note = if (run.moves > stage.par) GameText["back.over_par", stage.par] else null,
                replay = null, stale = false,
            )
        }
        record!!
        val stale = !worlds.isCurrent(stage, record.contentVersion, record.script)
        return CardBack(
            card = card, subtitle = subtitle,
            proofTitle = GameText["stage.proof_title", record.moves],
            script = record.script,
            note = when {
                stale -> GameText["back.stale"]
                record.moves > stage.par -> GameText["back.over_par", stage.par]
                else -> null
            },
            replay = null, stale = stale,
        )
    }

    private fun backOf(
        card: InventoryCard,
        worlds: Worlds,
        progress: Progress,
        customTheorems: List<CustomTheorem>,
    ): CardBack {
        val stage: Stage? = card.source?.let { id -> worlds.stages.firstOrNull { it.id == id } }
        val where = stage?.let { GameText["back.where", worlds.worlds.firstOrNull { w -> w.id == it.world }?.name ?: it.world, worlds.stageNumber(it.id), it.name] }
        return when (card.kind) {
            CardKind.THEOREM -> {
                val record: StageRecord? = stage?.let { progress.recordOf(it.id) }
                val stale = record != null && !worlds.isCurrent(stage, record.contentVersion, record.script)
                CardBack(
                    card = card,
                    subtitle = listOfNotNull(where, if (stage != null && progress.starred(stage.id)) "★" else null).joinToString(" · "),
                    proofTitle = record?.let { GameText["back.proof_title", it.moves] },
                    script = record?.script.orEmpty(),
                    note = when {
                        record == null -> GameText["back.no_record"]
                        stale -> GameText["back.stale"]
                        stage != null && record.moves > stage.par -> GameText["back.over_par", stage.par]
                        else -> null
                    },
                    replay = stage?.id,
                    stale = stale,
                )
            }
            CardKind.SEED -> CardBack(
                card, subtitle = where?.let { GameText["back.seed.from", it] } ?: GameText["back.seed"],
                proofTitle = null, script = emptyList(),
                note = GameText["back.seed.note"],
                replay = null, stale = false,
            )
            CardKind.TACTIC -> CardBack(
                card, subtitle = where?.let { GameText["back.tactic.from", it] } ?: GameText["back.tactic"],
                proofTitle = null, script = emptyList(),
                note = stage?.teaches?.takeIf { it.isNotBlank() } ?: GameText["back.tactic.note"],
                replay = null, stale = false,
            )
            CardKind.TIDY -> CardBack(
                card, subtitle = GameText["back.tidy", progress.tidySlots],
                proofTitle = null, script = emptyList(),
                note = GameText["back.tidy.note"],
                replay = null, stale = false,
            )
            CardKind.CUSTOM -> {
                val theorem = customTheorems.firstOrNull { it.leanName == card.id }
                CardBack(
                    card, subtitle = GameText["back.custom"],
                    proofTitle = theorem?.let { GameText["back.proof_title", it.script.sumOf(ProofUiState::movesOf)] },
                    script = theorem?.script.orEmpty(),
                    note = theorem?.let { Greenhouse.usesNote(it, worlds, customTheorems) }, replay = null, stale = false,
                )
            }
        }
    }
}
