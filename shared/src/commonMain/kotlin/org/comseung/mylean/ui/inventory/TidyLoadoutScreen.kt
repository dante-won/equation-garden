package org.comseung.mylean.ui.inventory

import org.comseung.mylean.ui.proof.mathText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import org.comseung.mylean.platform.BackHandler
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.Tidy
import org.comseung.mylean.core.game.TidyBundle
import org.comseung.mylean.core.game.TidyCandidate
import org.comseung.mylean.core.game.TidySlot
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.proof.outline

object TidyTags {
    /** 인벤토리 탭 위쪽의 「정돈」 단추. 슬롯을 얻은 뒤에만 있다. */
    const val OPEN = "tidy-open"
    const val SCREEN = "tidy-loadout"
    const val BACK = "tidy-back"

    /** 슬롯과 후보 카드가 함께 스크롤되는 목록. */
    const val LIST = "tidy-list"
    const val PREVIEW = "tidy-preview"
    const val NOTICE = "tidy-notice"

    /** 처음 열었을 때의 쓰는 법 안내. */
    const val GUIDE = "tidy-guide"

    /** 인벤토리의 「정돈」 단추에 찍히는 점. */
    const val NEW_DOT = "tidy-new-dot"

    /** 원리 한 줄 아래의 전후 예시. */
    const val EXAMPLE = "tidy-example"

    /** 연습 판의 안내가 연 화면 맨 위의 말과, 묶음을 끼운 뒤에 나오는 돌아가기 단추. */
    const val COACH = "tidy-coach"
    const val COACH_RETURN = "tidy-coach-return"
    fun slot(index: Int) = "tidy-slot-$index"

    /** 한 번에 끼우는 묶음 줄: `tidy-bundle-add`. */
    fun bundle(id: String) = "tidy-bundle-$id"
    fun candidate(id: String) = "tidy-candidate-$id"
}

/**
 * 「정돈」 슬롯 장착 화면. 인벤토리 탭을 덮고, 뒤로 가기나 ← 로 닫는다.
 *
 * 위에는 슬롯(덧셈 보스를 깨면 3칸)과 지금 장착으로 만들어지는 한 줄(`simp only [...]`)이 있고,
 * 아래에는 끼울 수 있는 카드(가진 등식 카드)가 인벤토리와 같은 월드별 묶음으로 있다.
 * 카드를 누르면 빈 슬롯에 끼워지고, 끼운 카드나 슬롯을 누르면 빠진다. 누를 때마다 바로 저장한다.
 * 슬롯 위에는 원리 한 줄과 전후 예시, 한 번 눌러 세 장을 함께 끼우는 묶음("덧셈 자리 맞추기")이 있다.
 */
@Composable
fun TidyLoadoutScreen(
    worlds: Worlds,
    progress: Progress,
    /** 저장된 장착 목록(카드 id, 슬롯 순서대로). */
    loadout: List<CardId>,
    onSetLoadout: (List<CardId>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** 처음 연 화면이다. 맨 위에 쓰는 법 세 걸음을 밝게 적어 준다. */
    guide: Boolean = false,
    /**
     * 연습 판(`add.tidy`)의 안내가 증명 화면 위에 연 화면이다. 이 묶음을 밝히고 무엇을 누를지 맨 위에 적는다.
     * 묶음을 다 끼우면 판으로 돌아가는 단추가 나온다. 닫는 길은 [onClose] 하나다.
     */
    coachBundle: String? = null,
) {
    BackHandler(onBack = onClose)
    val view = remember(worlds, progress, loadout) { Tidy.view(worlds, progress, loadout) }
    // 슬롯이 가득 찼는데 새 카드를 눌렀을 때의 안내. 슬롯이 비면 보이지 않는다.
    var fullNotice by remember { mutableStateOf(false) }

    fun toggleBundle(bundle: String) {
        val change = Tidy.toggleBundle(progress, loadout, bundle)
        fullNotice = false
        if (change.loadout != loadout) onSetLoadout(change.loadout)
    }

    fun toggle(card: CardId) {
        val change = Tidy.toggle(progress, loadout, card)
        fullNotice = change.full
        if (change.loadout != loadout) onSetLoadout(change.loadout)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GardenPalette.Ground)
            // 아래에 깔린 인벤토리 탭이 눌리지 않게 막는다.
            .clickable(enabled = false) {}
            .testTag(TidyTags.SCREEN),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backLabel = stringResource(if (coachBundle != null) Res.string.tidy_coach_return else Res.string.tidy_back)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = backLabel }
                    .testTag(TidyTags.BACK),
                contentAlignment = Alignment.Center,
            ) {
                Text("←", color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.tidy_title), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(stringResource(Res.string.tidy_slots_used, view.summary), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
            }
        }

        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f).testTag(TidyTags.LIST)) {
            item(key = "slots") {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    view.bundles.firstOrNull { it.id == coachBundle }?.let { CoachNote(it, onClose) }
                    if (guide) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GardenPalette.Panel)
                                .border(BorderStroke(2.dp, GardenPalette.Sun), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                                .testTag(TidyTags.GUIDE),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(stringResource(Res.string.tidy_guide_title), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(stringResource(Res.string.tidy_guide_step1, view.slots.size), color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
                            Text(stringResource(Res.string.tidy_guide_step2), color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
                            Text(stringResource(Res.string.tidy_guide_step3), color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
                        }
                    }
                    Text(stringResource(Res.string.tidy_explain), color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
                    Example()
                    if (view.bundles.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.tidy_bundles_title),
                            modifier = Modifier.padding(top = 4.dp),
                            color = GardenPalette.Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = GardenDimens.MinText,
                        )
                        for (bundle in view.bundles) {
                            BundleRow(bundle, pointed = bundle.id == coachBundle && !bundle.equipped, onClick = { toggleBundle(bundle.id) })
                        }
                    }
                    for (slot in view.slots) {
                        SlotRow(slot = slot, onRemove = { id -> toggle(id) })
                    }
                    Preview(view.preview)
                    if (fullNotice && view.full) {
                        Text(
                            stringResource(Res.string.tidy_full),
                            modifier = Modifier.testTag(TidyTags.NOTICE),
                            color = GardenPalette.ErrorInk,
                            fontSize = GardenDimens.MinText,
                        )
                    }
                }
            }
            if (view.groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(Res.string.tidy_no_cards),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                        color = GardenPalette.Mute,
                        fontSize = 14.sp,
                    )
                }
            }
            for (group in view.groups) {
                item(key = "head-${group.id}") {
                    Text(
                        stringResource(Res.string.inventory_group_count, group.label, group.cards.size),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                        color = GardenPalette.Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = GardenDimens.MinText,
                    )
                }
                val rows = group.cards.chunked(2)
                items(rows.size, key = { "row-${group.id}-$it" }) { index ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (candidate in rows[index]) {
                            CandidateCard(candidate = candidate, onClick = { toggle(candidate.card.id) }, modifier = Modifier.weight(1f))
                        }
                        if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** 연습 판의 안내가 연 화면 맨 위의 말. 묶음을 끼우기 전에는 무엇을 누를지, 끼운 뒤에는 판으로 돌아가는 단추를 보인다. */
@Composable
private fun CoachNote(bundle: TidyBundle, onReturn: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GardenPalette.Panel)
            .border(BorderStroke(2.dp, GardenPalette.Sun), RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag(TidyTags.COACH),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            if (bundle.equipped) stringResource(Res.string.tidy_coach_done) else stringResource(Res.string.tidy_coach_bundle, bundle.label),
            color = GardenPalette.Ink, fontSize = 15.sp, lineHeight = 22.sp,
        )
        if (bundle.equipped) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GardenPalette.Sun)
                    .clickable(role = Role.Button, onClick = onReturn)
                    .padding(horizontal = 16.dp)
                    .testTag(TidyTags.COACH_RETURN),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.tidy_coach_return), color = GardenPalette.OnSun, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/** 전후 예시 하나: 덧셈 보스의 식이 덧셈 묶음 세 장으로 줄 서는 모습. 식은 카드와 같은 글씨로 그린다. */
@Composable
private fun Example() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GardenPalette.Panel)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(TidyTags.EXAMPLE),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(stringResource(Res.string.tidy_example_title), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = GardenDimens.MinText)
        Text(mathText(Tidy.EXAMPLE_BEFORE), color = GardenPalette.InkSoft, fontFamily = FontFamily.Monospace, fontSize = GardenDimens.MinText)
        Text(stringResource(Res.string.tidy_example_step), color = GardenPalette.TidyInk, fontWeight = FontWeight.Bold, fontSize = GardenDimens.MinText)
        Text(mathText(Tidy.EXAMPLE_AFTER), color = GardenPalette.Ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = GardenDimens.MinText)
        Text(stringResource(Res.string.tidy_example_note), color = GardenPalette.InkSoft, fontSize = GardenDimens.MinText)
    }
}

/**
 * 묶음 한 줄. 누르면 묶음의 카드가 한 번에 끼워지고, 다 끼워져 있을 때 누르면 빠진다.
 * [pointed] 면 연습 판의 안내가 가리키는 줄이라 노란 테두리를 친다.
 */
@Composable
private fun BundleRow(bundle: TidyBundle, pointed: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val equipped = stringResource(Res.string.tidy_equipped)
    val notEquipped = stringResource(Res.string.tidy_not_equipped)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(GardenPalette.Panel)
            .then(if (pointed) Modifier.border(BorderStroke(2.5.dp, GardenPalette.Sun), shape) else Modifier.outline(GardenPalette.Tidy, dashed = false, radius = 12.dp))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics {
                selected = bundle.equipped
                stateDescription = if (bundle.equipped) equipped else notEquipped
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(TidyTags.bundle(bundle.id)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(bundle.label, color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                bundle.cards.joinToString(" · ") { it.name },
                color = GardenPalette.InkSoft, fontFamily = FontFamily.Monospace, fontSize = GardenDimens.MinText,
            )
            Text(stringResource(Res.string.tidy_bundle_note), color = GardenPalette.InkSoft, fontSize = GardenDimens.MinText)
        }
        Text(
            if (bundle.equipped) equipped else stringResource(Res.string.tidy_bundle_equip),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (bundle.equipped) GardenPalette.Tidy else GardenPalette.Sun)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            color = if (bundle.equipped) Color.White else GardenPalette.OnSun,
            fontWeight = FontWeight.Bold,
            fontSize = GardenDimens.MinText,
        )
    }
}

/** 슬롯 한 칸. 끼운 카드가 있으면 이름과 식, 오른쪽의 "빼기"를 누르면 빠진다. 비어 있으면 점선 칸이다. */
@Composable
private fun SlotRow(slot: TidySlot, onRemove: (CardId) -> Unit) {
    val card = slot.card
    val shape = RoundedCornerShape(12.dp)
    val number = slot.index + 1
    val description = if (card == null) {
        stringResource(Res.string.tidy_slot_empty_description, number)
    } else {
        stringResource(Res.string.tidy_slot_filled_description, number, card.name)
    }
    val removeLabel = stringResource(Res.string.tidy_remove)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (card == null) Color.Transparent else GardenPalette.Panel)
            .outline(GardenPalette.Tidy, dashed = card == null, radius = 12.dp)
            .then(
                if (card == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = removeLabel) { onRemove(card.id) },
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(TidyTags.slot(slot.index)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            number.toString(),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GardenPalette.Tidy)
                .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = GardenDimens.MinText,
        )
        if (card == null) {
            Text(stringResource(Res.string.tidy_slot_empty), modifier = Modifier.weight(1f), color = GardenPalette.Mute, fontSize = 14.sp)
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(card.name, color = GardenPalette.Ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                // 등식은 자르지 않는다. 글꼴을 키우면 줄이 넘어가고 칸이 그만큼 높아진다.
                Text(mathText(card.statement), color = GardenPalette.InkSoft, fontFamily = FontFamily.Monospace, fontSize = GardenDimens.MinText)
            }
            Text(removeLabel, color = GardenPalette.Mute, fontWeight = FontWeight.Medium, fontSize = GardenDimens.MinText)
        }
    }
}

/** 지금 장착으로 「정돈」이 Lean 에 보내는 한 줄. 증명 기록과 카드 뒷면에 남는 것도 이 줄이다. */
@Composable
private fun Preview(line: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF10221A))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag(TidyTags.PREVIEW),
    ) {
        Text(
            line.ifEmpty { stringResource(Res.string.tidy_preview_empty) },
            color = if (line.isEmpty()) Color(0xFF8FA99A) else Color(0xFFD9EADF),
            fontFamily = if (line.isEmpty()) FontFamily.Default else FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = GardenDimens.MinText,
            maxLines = 1,
        )
    }
}

/** 후보 카드 한 장. 끼운 카드는 카드 아래에 "장착됨" 표시가 붙는다. 표시는 카드의 등식을 덮지 않게 카드 밖에 둔다. */
@Composable
private fun CandidateCard(candidate: TidyCandidate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val equipped = stringResource(Res.string.tidy_equipped)
    val notEquipped = stringResource(Res.string.tidy_not_equipped)
    Column(
        modifier = modifier
            .clip(shape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics {
                selected = candidate.equipped
                stateDescription = if (candidate.equipped) equipped else notEquipped
            }
            .testTag(TidyTags.candidate(candidate.card.id)),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        InventoryCardView(candidate.card)
        if (candidate.equipped) {
            Text(
                equipped,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GardenPalette.Tidy)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = GardenDimens.MinText,
            )
        }
    }
}
