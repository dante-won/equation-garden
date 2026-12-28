package org.comseung.mylean.ui.inventory

import org.comseung.mylean.ui.proof.mathText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.DexEntry
import org.comseung.mylean.core.game.Inventory
import org.comseung.mylean.core.game.InventoryCard
import org.comseung.mylean.core.game.InventoryGroup
import org.comseung.mylean.core.game.Tidy
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.ui.GardenCard
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.cards.CardSearchField
import org.comseung.mylean.ui.proof.FilterChip
import org.comseung.mylean.ui.proof.MathToggle

object InventoryTags {
    const val SEARCH = "inventory-search"
    const val MATH_VIEW = "inventory-math-view"
    const val BACK_SHEET = "inventory-card-back"
    const val REPLAY = "inventory-replay"
    const val SHEET_ACTION = "card-sheet-action"
    const val SHEET_SECONDARY = "card-sheet-secondary"
    const val EXAMPLE = "card-sheet-example"
    const val COMPANIONS = "card-sheet-companions"
    const val DEX = "inventory-dex"

    /** 「정돈」 카드 뒷면의 "카드 장착하기". */
    const val TIDY_EQUIP = SHEET_ACTION
    fun dexCard(id: String) = "inventory-dex-$id"
    fun group(id: String) = "inventory-group-$id"
    fun card(id: String) = "inventory-card-$id"
}

/**
 * 인벤토리 탭: 씨앗 카탈로그처럼 모은 카드를 보는 곳.
 * 위쪽 칩은 증명 화면의 카드 서랍과 같은 월드별 묶음이고, 카드를 누르면 뒷면(내가 쓴 증명)이 시트로 올라온다.
 * 첫 칩 "도감"은 게임의 카드 전부를 월드 순서로 보여 준다. 못 얻은 카드는 실루엣(???)이다.
 * 1.14 까지는 도감이 마지막 칩이었다. 묶음이 스무 개를 넘자 끝까지 밀어야 보여서 맨 앞으로 옮겼다(1.15, SeungJu 건의).
 * 찾기 칸은 머리 줄 밑에 늘 펴 둔다. 1.14 까지는 머리 줄 오른쪽의 "검색" 글자를 눌러야 열려서 잘 띄지 않았다.
 *
 * 「정돈」 슬롯을 얻은 뒤에는 제목 줄에 「정돈」 단추가 생기고, 누르면 슬롯 장착 화면([TidyLoadoutScreen])이 이 탭을 덮는다.
 * 「정돈」 카드의 뒷면에서도 같은 화면으로 간다.
 *
 * 가진 카드는 저장된 것이 아니라 [progress] 가 클리어 기록에서 계산한 것이다.
 */
@Composable
fun InventoryScreen(
    worlds: Worlds,
    progress: Progress,
    customTheorems: List<CustomTheorem>,
    /** 카드 뒷면의 "다시 풀기". 그 카드를 준 스테이지를 연다. */
    onReplay: (StageId) -> Unit,
    modifier: Modifier = Modifier,
    /** 「정돈」에 장착한 카드 id, 슬롯 순서대로. */
    loadout: List<CardId> = emptyList(),
    /** 장착을 바꿨다. 받는 쪽이 저장한다. */
    onSetLoadout: (List<CardId>) -> Unit = {},
    /** 「정돈」을 얻고 아직 장착 화면을 열어 보지 않았다. 단추에 점을 찍고, 처음 연 화면에서 쓰는 법을 짚어 준다. */
    tidyNew: Boolean = false,
    /** 장착 화면을 열었다. 받는 쪽이 저장한다. */
    onTidySeen: () -> Unit = {},
) {
    // 장착 화면이 열려 있는 동안에는 "처음"이 그대로다. 열자마자 저장되어 안내가 바로 사라지면 읽을 틈이 없다.
    var tidyGuide by rememberSaveable { mutableStateOf(false) }
    val openTidy = {
        if (tidyNew) {
            tidyGuide = true
            onTidySeen()
        }
    }
    var tidyOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var openCard by rememberSaveable { mutableStateOf<String?>(null) }
    var openDex by rememberSaveable { mutableStateOf<String?>(null) }

    val all = remember(worlds, progress) { Inventory.groups(worlds, progress) }
    val activeQuery = query
    val found = remember(worlds, progress, activeQuery) { Inventory.groups(worlds, progress, activeQuery) }
    // 찾는 중에는 맞는 카드를 묶음 제목과 함께 다 보여 주고, 아니면 고른 묶음 하나만 보여 준다.
    val current = all.firstOrNull { it.id == selectedGroup } ?: all.firstOrNull()
    val dexMode = selectedGroup == Inventory.DEX && activeQuery.isBlank()
    val dex = remember(worlds, progress) { Inventory.dex(worlds, progress) }
    val shown: List<InventoryGroup> = when {
        activeQuery.isNotBlank() -> found
        dexMode -> emptyList()
        else -> listOfNotNull(current)
    }
    val total = all.sumOf { it.cards.size }

    Box(modifier = modifier.fillMaxSize().background(GardenPalette.Ground)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.tab_inventory), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(stringResource(Res.string.inventory_summary, total, progress.stars), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
                }
                if (progress.tidySlots > 0) {
                    val equipped = remember(progress, loadout) { Tidy.sanitize(progress, loadout).size }
                    val tidyLabel = stringResource(Res.string.tidy_open, equipped, progress.tidySlots)
                    // 누르는 자리는 48dp 그대로 두고, 보이는 알약은 옆의 x² 와 키를 맞춰 낮게 그린다.
                    // 1.14 까지는 알약이 48dp 높이로 머리 줄을 꽉 채워 x² 와 "검색" 옆에서 혼자 커 보였다(1.15, SeungJu 건의).
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = GardenDimens.MinTouch)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) {
                                openTidy()
                                tidyOpen = true
                            }
                            .padding(horizontal = 2.dp)
                            .testTag(TidyTags.OPEN),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GardenPalette.Tidy)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(tidyLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            if (tidyNew) Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(GardenPalette.Sun).testTag(TidyTags.NEW_DOT))
                        }
                    }
                }
                // 수식 표기 전환. 칠판의 것과 같은 값을 바꾼다. 카드의 식이 바로 바뀌어 보인다.
                MathToggle(light = true, tag = InventoryTags.MATH_VIEW)
            }
            CardSearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                tag = InventoryTags.SEARCH,
                keysOnDemand = true,
            )
            if (activeQuery.isBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        label = stringResource(Res.string.inventory_dex, dex.sumOf { it.owned }, dex.sumOf { it.entries.size }),
                        on = dexMode,
                        onClick = { selectedGroup = Inventory.DEX },
                        modifier = Modifier.testTag(InventoryTags.DEX),
                    )
                    for (group in all) {
                        FilterChip(
                            label = group.chip,
                            on = !dexMode && group.id == current?.id,
                            onClick = { selectedGroup = group.id },
                            modifier = Modifier.testTag(InventoryTags.group(group.id)),
                        )
                    }
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (dexMode) {
                    for (group in dex) {
                        item(key = "dex-head-${group.id}") {
                            Text(
                                group.chip,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                                color = GardenPalette.Ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = GardenDimens.MinText,
                            )
                        }
                        val rows = group.entries.chunked(2)
                        items(rows.size, key = { "dex-row-${group.id}-$it" }) { index ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (entry in rows[index]) {
                                    DexCardView(
                                        entry = entry,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) { openDex = entry.card.id }
                                            .testTag(InventoryTags.dexCard(entry.card.id)),
                                    )
                                }
                                if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (shown.isEmpty() && !dexMode) {
                    item(key = "empty") {
                        Text(
                            if (activeQuery.isNotBlank()) stringResource(Res.string.inventory_no_match, activeQuery.trim()) else stringResource(Res.string.inventory_empty),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                            color = GardenPalette.Mute,
                            fontSize = 14.sp,
                        )
                    }
                }
                for (group in shown) {
                    if (activeQuery.isNotBlank()) {
                        item(key = "head-${group.id}") {
                            Text(
                                stringResource(Res.string.inventory_group_count, group.label, group.cards.size),
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                                color = GardenPalette.Ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = GardenDimens.MinText,
                            )
                        }
                    }
                    val rows = group.cards.chunked(2)
                    items(rows.size, key = { "row-${group.id}-$it" }) { index ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (card in rows[index]) {
                                InventoryCardView(
                                    card = card,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) { openCard = card.id }
                                        .testTag(InventoryTags.card(card.id)),
                                )
                            }
                            if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        val card = openCard?.let { id -> all.asSequence().flatMap { it.cards }.firstOrNull { it.id == id } }
        if (card != null) {
            val back = remember(card, worlds, progress, customTheorems) { Inventory.back(card, worlds, progress, customTheorems) }
            CardBackSheet(
                back = back,
                onClose = { openCard = null },
                onReplay = { stage ->
                    openCard = null
                    onReplay(stage)
                },
                // 「정돈」 카드의 뒷면에서는 슬롯 장착 화면으로 간다.
                action = if (card.kind == CardKind.TIDY && progress.tidySlots > 0) {
                    SheetAction(stringResource(Res.string.tidy_equip)) {
                        openCard = null
                        openTidy()
                        tidyOpen = true
                    }
                } else {
                    null
                },
            )
        }

        val entry = openDex?.let { id -> dex.asSequence().flatMap { it.entries }.firstOrNull { it.card.id == id } }
        if (entry != null) {
            val back = remember(entry, worlds, progress) { Inventory.dexBack(entry, worlds, progress) }
            CardBackSheet(
                back = back,
                onClose = { openDex = null },
                onReplay = { stage ->
                    openDex = null
                    onReplay(stage)
                },
            )
        }

        if (tidyOpen && progress.tidySlots > 0) {
            TidyLoadoutScreen(
                worlds = worlds,
                progress = progress,
                loadout = loadout,
                onSetLoadout = onSetLoadout,
                onClose = {
                    tidyOpen = false
                    tidyGuide = false
                },
                guide = tidyGuide,
            )
        }
    }
}

/** 도감의 한 칸. 가진 카드는 인벤토리와 같고, 못 얻은 카드는 회색 실루엣에 이름 대신 ??? 가 적힌다. */
@Composable
fun DexCardView(entry: DexEntry, modifier: Modifier = Modifier) {
    if (entry.owned) {
        InventoryCardView(entry.card, modifier)
        return
    }
    val unknown = stringResource(Res.string.inventory_unknown_card, entry.card.origin)
    Box(modifier = modifier) {
        GardenCard(
            kind = "?",
            origin = entry.card.origin,
            name = entry.shownName,
            statement = " ",
            color = GardenPalette.Locked,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = unknown },
            width = Dp.Unspecified,
        )
    }
}

@Composable
fun CardKind.label(): String = stringResource(
    when (this) {
        CardKind.SEED -> Res.string.card_kind_rule
        CardKind.THEOREM -> Res.string.card_kind_theorem
        CardKind.TACTIC -> Res.string.card_kind_tactic
        CardKind.TIDY -> Res.string.card_kind_tidy
        CardKind.CUSTOM -> Res.string.card_kind_custom
    },
)

fun CardKind.color(): Color = when (this) {
    CardKind.SEED -> GardenPalette.Seed
    CardKind.THEOREM -> GardenPalette.Leaf
    CardKind.TACTIC -> GardenPalette.Tactic
    CardKind.TIDY -> GardenPalette.Tidy
    CardKind.CUSTOM -> GardenPalette.Custom
}

/** 카드 한 장에 네 줄: 띠(종류와 출신), Lean 이름, 식. 뒷면은 눌러서 본다. */
@Composable
fun InventoryCardView(card: InventoryCard, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        GardenCard(
            kind = card.kind.label(),
            origin = card.origin,
            name = card.name,
            statement = if (card.statement.isEmpty()) AnnotatedString(if (card.kind == CardKind.TACTIC) stringResource(Res.string.card_kind_tactic) else " ") else mathText(card.statement),
            color = card.kind.color(),
            modifier = Modifier.fillMaxWidth(),
            ruled = card.kind == CardKind.SEED,
            width = Dp.Unspecified,
        )
    }
}
