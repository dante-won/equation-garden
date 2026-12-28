package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.render
import org.comseung.mylean.core.model.text.GameText

/** 「정돈」 슬롯 한 칸. 비어 있으면 [card] 가 null. */
data class TidySlot(val index: Int, val card: InventoryCard?)

/** 장착 화면의 후보 카드 한 장. */
data class TidyCandidate(val card: InventoryCard, val equipped: Boolean)

/** 장착 화면의 후보 묶음. 인벤토리 탭과 같은 월드별 묶음이다. */
data class TidyCandidateGroup(val id: String, val label: String, val cards: List<TidyCandidate>)

/**
 * 한 번 눌러 함께 끼우는 묶음: "덧셈 자리 맞추기"(`add_comm`, `add_assoc`, `add_left_comm`).
 * 누르는 수고만 줄인다. 슬롯은 카드 수만큼 그대로 든다.
 */
data class TidyBundle(
    val id: String,
    val label: String,
    /** 묶음의 카드, 끼워지는 순서대로. */
    val cards: List<InventoryCard>,
    /** 묶음의 카드가 모두 끼워져 있다. */
    val equipped: Boolean,
)

/** 「정돈」 장착 화면이 그리는 것 전부. */
data class TidyLoadoutView(
    /** 슬롯 전부, 앞에서부터. 수는 [Progress.tidySlots] 다. */
    val slots: List<TidySlot>,
    /** 끼울 수 있는 카드(가진 등식 카드), 최근 월드부터. */
    val groups: List<TidyCandidateGroup>,
    /** 지금 장착으로 만들어지는 한 줄: `simp only [add_comm, add_assoc]`. 장착한 카드가 없으면 빈 문자열. */
    val preview: String,
    /** 한 번에 끼우는 묶음. 묶음의 카드를 다 가졌고 슬롯이 그만큼 있을 때만 있다. */
    val bundles: List<TidyBundle> = emptyList(),
) {
    /** 장착한 카드의 id, 슬롯 순서대로. 저장하는 것은 이것이다. */
    val loadout: List<CardId> get() = slots.mapNotNull { it.card?.id }
    val equipped: Int get() = slots.count { it.card != null }
    val full: Boolean get() = equipped >= slots.size

    /** "2 / 3칸" */
    val summary: String get() = GameText["tidy.summary", equipped, slots.size]
}

/** 카드를 눌렀을 때의 결과. 슬롯이 가득 차서 못 끼웠으면 [full] 이고 [loadout] 은 그대로다. */
data class TidyChange(val loadout: List<CardId>, val full: Boolean = false)

/**
 * 증명 화면이 받는 「정돈」: 이 스테이지에서 쓸 수 있는 장착 카드.
 * [slots] 가 0 이면 아직 「정돈」이 없어서 택틱 줄에 단추도 없다.
 */
data class TidyKit(
    val slots: Int = 0,
    /** 장착한 카드 가운데 이 스테이지의 손패에 있는 것, 슬롯 순서대로. */
    val cards: List<HandCard> = emptyList(),
    /** 스테이지가 「정돈」을 잠갔는지(`tidyLocked`). */
    val locked: Boolean = false,
    /** 끼워 둔 카드 전체 수. 이 스테이지의 손패에 없어서 [cards] 에서 빠진 것도 센다. */
    val equipped: Int = 0,
) {
    val owned: Boolean get() = slots > 0

    /** 단추를 누르면 만들 줄이 있는지: 단추가 열려 있고 이 스테이지에서 쓸 카드가 한 장은 있다. */
    val usable: Boolean get() = owned && !locked && cards.isNotEmpty()

    /**
     * 쓸 카드가 없을 때([cards] 가 비었을 때) 단추가 하는 말. 아무것도 안 끼웠으면 어디서 끼우는지,
     * 끼웠는데 이 스테이지에서 못 쓰는 것뿐이면 그 까닭을 알린다.
     */
    val emptyMessage: String get() = if (equipped > 0 && !locked) Messages.TIDY_LATER else Messages.TIDY_EMPTY

    companion object {
        val NONE = TidyKit()
    }
}

/**
 * 「정돈」 슬롯 장착. 덧셈 보스를 깨면 슬롯이 생기고, 가진 등식 카드를 끼워 두면
 * 증명 화면의 「정돈」 단추가 `simp only [끼운 카드들]` 한 줄을 만든다.
 *
 * 저장하는 것은 카드 id 목록뿐이고([org.comseung.mylean.core.model.progress.ProgressStore.loadout]),
 * 나머지는 여기서 매번 계산한다. 순수 계산이라 테스트는 가짜 진행 기록으로 한다.
 */
object Tidy {
    /** 택틱 줄과 조립대에서 「정돈」을 가리키는 이름. 콘텐츠의 카드 id, 서버의 택틱 카드 이름과 같다. */
    const val ID = TacticDraft.TIDY

    /** 택틱 줄의 단추에 적는 이름. */
    val label: String get() = GameText["tidy.label"]

    /**
     * 저장된 장착 목록을 지금 쓸 수 있는 것으로 다듬는다: 가진 등식 카드만, 겹치지 않게, 슬롯 수까지.
     * 콘텐츠가 바뀌어 카드가 사라졌거나 기록을 지워 슬롯이 줄어도 화면이 깨지지 않게 한다.
     */
    fun sanitize(progress: Progress, loadout: List<CardId>): List<CardId> {
        val equippable = equippable(progress).map { it.card.id }.toSet()
        return loadout.filter { it in equippable }.distinct().take(progress.tidySlots)
    }

    fun view(worlds: Worlds, progress: Progress, loadout: List<CardId>): TidyLoadoutView {
        val equipped = sanitize(progress, loadout)
        val cards = equippable(progress).map(Inventory::toCard)
        val byId = cards.associateBy { it.id }
        val slots = (0 until progress.tidySlots).map { i -> TidySlot(i, equipped.getOrNull(i)?.let(byId::get)) }

        val groupOf = progress.cards.associate { it.card.id to it.group }
        fun pick(group: String) = cards.filter { groupOf[it.id] == group }.map { TidyCandidate(it, it.id in equipped) }
        val groups = ArrayList<TidyCandidateGroup>()
        for (world in worlds.worlds.reversed()) groups.add(TidyCandidateGroup(world.id, world.name, pick(world.id)))
        groups.add(TidyCandidateGroup(Inventory.GREENHOUSE, GameText["inventory.group.greenhouse"], pick(Inventory.GREENHOUSE)))

        val names = slots.mapNotNull { it.card?.name }
        return TidyLoadoutView(
            slots = slots,
            groups = groups.filter { it.cards.isNotEmpty() },
            preview = if (names.isEmpty()) "" else TacticCommand.Tidy(names).render(),
            bundles = bundles(progress).map { (id, ids) ->
                val key = "tidy.bundle.$id"
                TidyBundle(id, GameText[key], ids.mapNotNull(byId::get), equipped.containsAll(ids))
            },
        )
    }

    /** 후보 카드나 슬롯의 카드를 눌렀다: 끼워져 있으면 빼고, 아니면 빈 슬롯에 끼운다. */
    fun toggle(progress: Progress, loadout: List<CardId>, card: CardId): TidyChange {
        val current = sanitize(progress, loadout)
        return when {
            card in current -> TidyChange(current - card)
            equippable(progress).none { it.card.id == card } -> TidyChange(current)
            current.size >= progress.tidySlots -> TidyChange(current, full = true)
            else -> TidyChange(current + card)
        }
    }

    /**
     * 묶음을 눌렀다: 묶음의 카드가 다 끼워져 있으면 그 카드들을 빼고, 아니면 빠진 카드를 마저 끼운다.
     * 자리가 모자라면 묶음 밖의 카드를 뒤에서부터 필요한 만큼만 뺀다. 이미 끼워 둔 묶음 카드는 제자리에 둔다.
     */
    fun toggleBundle(progress: Progress, loadout: List<CardId>, bundle: String): TidyChange {
        val current = sanitize(progress, loadout)
        val ids = bundles(progress)[bundle] ?: return TidyChange(current)
        if (current.containsAll(ids)) return TidyChange(current - ids.toSet())
        val missing = ids.filter { it !in current }
        val evict = (current.size + missing.size - progress.tidySlots).coerceAtLeast(0)
        val out = current.filter { it !in ids }.takeLast(evict).toSet()
        return TidyChange(current.filter { it !in out } + missing)
    }

    /** 지금 [loadout] 에 [bundle] 의 카드가 모두 끼워져 있는지. 묶음을 쓸 수 없으면(카드나 슬롯이 모자라면) false. */
    fun bundleEquipped(progress: Progress, loadout: List<CardId>, bundle: String): Boolean =
        bundles(progress)[bundle]?.let { sanitize(progress, loadout).containsAll(it) } == true

    /** 지금 쓸 수 있는 묶음과 그 카드 id: 카드를 다 가졌고 슬롯이 카드 수만큼 있는 것. */
    private fun bundles(progress: Progress): Map<String, List<CardId>> {
        val owned = equippable(progress).map { it.card.id }.toSet()
        return BUNDLES.filterValues { ids -> ids.size <= progress.tidySlots && owned.containsAll(ids) }
    }

    /** [bundle] 을 지금 쓸 수 있는지: 그 카드를 다 가졌고 슬롯이 카드 수만큼 있다. */
    fun bundleAvailable(progress: Progress, bundle: String): Boolean = bundle in bundles(progress)

    /** 증명 화면이 받은 장착([kit])에 [bundle] 의 카드가 모두 있는지. 연습 판의 안내가 어느 걸음인지 이것으로 안다. */
    fun bundleReady(kit: TidyKit, bundle: String): Boolean =
        BUNDLES[bundle]?.let { ids -> kit.cards.map { it.key }.containsAll(ids) } == true

    /**
     * 장착 화면에 적어 두는 전후 예시. 덧셈 보스의 식에 덧셈 묶음 세 장으로 「정돈」을 쓰면 양쪽이 [EXAMPLE_AFTER] 의 모양으로 줄 선다.
     * 뒤의 식은 진짜 서버(`garden-repl`)에 양쪽을 따로 넣어 `simp only [add_comm, add_assoc, add_left_comm]` 로 받은 것이다(2026-11-29).
     * 판에서는 양쪽이 같아지는 순간 닫히므로 이 줄이 화면에 보이지는 않는다.
     */
    const val EXAMPLE_BEFORE = "a + b + (c + d) = d + b + (c + a)"
    const val EXAMPLE_AFTER = "a + (b + (c + d)) = a + (b + (c + d))"

    /** 덧셈 묶음의 이름. 덧셈 보스 뒤의 연습 판(`add.tidy`)이 이것을 끼우게 한다. */
    const val ADD_BUNDLE = "add"

    /**
     * 묶음과 그 카드. 교환, 결합, "앞의 둘 바꾸기" 세 장을 함께 끼우면 괄호와 순서가 한 가지 모양으로 줄 선다.
     * 이름은 `game.properties` 의 `tidy.bundle.<id>` 다.
     */
    private val BUNDLES: Map<String, List<CardId>> = linkedMapOf(
        ADD_BUNDLE to listOf("MyNat.add_comm", "MyNat.add_assoc", "MyNat.add_left_comm"),
        "mul" to listOf("MyNat.mul_comm", "MyNat.mul_assoc", "MyNat.mul_left_comm"),
    )

    /**
     * [stage] 의 증명 화면이 쓸 「정돈」. 장착한 카드 가운데 그 스테이지의 손패([hand])에 있는 것만 남긴다.
     * 스테이지를 다시 풀 때 그 스테이지의 보상(증명하려는 바로 그 정리)을 「정돈」으로 돌려 쓰지 못하게 하려는 것이다.
     */
    fun forStage(stage: Stage, hand: List<HandCard>, progress: Progress, loadout: List<CardId>): TidyKit {
        if (progress.tidySlots <= 0) return TidyKit.NONE
        val byKey = hand.associateBy { it.key }
        val equipped = sanitize(progress, loadout)
        return TidyKit(
            slots = progress.tidySlots,
            cards = if (stage.tidyLocked) emptyList() else equipped.mapNotNull(byKey::get),
            locked = stage.tidyLocked,
            equipped = equipped.size,
        )
    }

    /**
     * 끼울 수 있는 카드: 가진 카드 가운데 등식인 것(규칙, 정리, 내 정리). 택틱 카드와 「정돈」 자신은 아니다.
     * 「정돈」은 아직 자연수 나무의 것이다(다른 나무의 판은 `tidyLocked`). 그래서 다른 나무의 카드는 끼우지 않는다.
     */
    private fun equippable(progress: Progress) = progress.cards.filter { it.card.rewritable && progress.treeOf(it) == Tree.NAT }
}
