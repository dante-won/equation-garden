package org.comseung.mylean.ui.greenhouse

import org.comseung.mylean.platform.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.comseung.mylean.res.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.font.FontFamily
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.game.Greenhouse
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.ui.GardenCard
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.GardenContainer
import org.comseung.mylean.ui.inventory.CardBackSheet
import org.comseung.mylean.ui.inventory.SheetAction
import org.comseung.mylean.ui.proof.mathText

object GreenhouseTags {
    const val LOCKED = "greenhouse-locked"
    const val NEW = "greenhouse-new"
    const val COUNT = "greenhouse-count"
    const val NAME = "greenhouse-name"
    const val STATEMENT = "greenhouse-statement"
    const val KEYBOARD = "greenhouse-keyboard"
    const val BACKSPACE = "greenhouse-backspace"
    const val PROBLEM = "greenhouse-problem"
    const val LOCKED_NOTE = "greenhouse-locked-note"
    const val ARROW_TIP = "greenhouse-arrow-tip"
    fun sort(letter: String) = "greenhouse-sort-$letter"
    fun sortOption(letter: String, key: String) = "greenhouse-sort-$letter-$key"
    const val PREVIEW = "greenhouse-preview"
    const val PREVIEW_STALE = "greenhouse-preview-stale"
    const val PROVE = "greenhouse-prove"
    const val EMPTY_SLOT = "greenhouse-empty-slot"
    const val CLEARED = "greenhouse-cleared"
    const val CLEARED_BACK = "greenhouse-cleared-back"
    fun chip(text: String) = "greenhouse-chip-$text"
    fun theorem(name: String) = "greenhouse-theorem-$name"
    const val CATEGORIES = "greenhouse-categories"
    fun category(id: String) = "greenhouse-category-$id"
}

/**
 * 온실 탭: 내 정리의 목록. 증명한 정리는 보라색 카드로, 아직 증명하지 않은 추측은 흐린 카드로 놓인다.
 * "새 정리"는 식을 적는 화면([StatementEditor])을 이 탭 위에 열고, 카드를 누르면 뒷면이 올라온다:
 * 추측은 거기서 증명하러 가고, 어느 것이든 거기서 지운다.
 *
 * 무엇이 식이고 어떤 이름을 쓸 수 있는지는 엔진이 답하고, 목록과 한도 같은 규칙은 [Greenhouse] 에 있다.
 */
@Composable
fun GreenhouseScreen(
    container: GardenContainer,
    /** 증명 화면을 연다. 인자는 [CustomTheorem.id]. */
    onProve: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = container.progress
    val theorems = container.saved.customTheorems
    var creating by rememberSaveable { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDelete by rememberSaveable(openId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // 들어와 봤으면 탭의 점을 지운다.
    LaunchedEffect(progress.greenhouseOpen) { if (progress.greenhouseOpen) container.setGreenhouseSeen() }

    Box(modifier = modifier.fillMaxSize().background(GardenPalette.Ground)) {
        if (!progress.greenhouseOpen) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.tab_greenhouse), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(
                    stringResource(Res.string.greenhouse_locked),
                    modifier = Modifier.testTag(GreenhouseTags.LOCKED),
                    color = GardenPalette.InkSoft, fontSize = 15.sp, lineHeight = 22.sp,
                )
            }
            return@Box
        }
        val full = theorems.size >= Greenhouse.MAX_THEOREMS
        val shown = remember(theorems) { Greenhouse.listOrder(theorems) }
        val waiting = shown.filter { !it.proved }
        val cards = shown.filter { it.proved }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
            item(key = "banner") {
                GreenhouseBanner(
                    title = stringResource(Res.string.tab_greenhouse),
                    summary = stringResource(Res.string.greenhouse_summary, theorems.size, Greenhouse.MAX_THEOREMS),
                    action = stringResource(Res.string.greenhouse_new),
                    enabled = !full,
                    onAction = { creating = true },
                    modifier = Modifier.padding(top = 10.dp, bottom = 12.dp),
                )
            }
            if (theorems.isEmpty()) {
                item(key = "empty") {
                    GreenhouseEmpty(
                        steps = listOf(
                            stringResource(Res.string.greenhouse_step_write),
                            stringResource(Res.string.greenhouse_step_prove),
                            stringResource(Res.string.greenhouse_step_use),
                        ),
                        slot = stringResource(Res.string.greenhouse_empty_slot),
                        onStart = { creating = true },
                    )
                }
            } else {
                item(key = "intro") {
                    Text(
                        stringResource(if (full) Res.string.greenhouse_full else Res.string.greenhouse_intro, Greenhouse.MAX_THEOREMS),
                        modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 12.dp),
                        color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp,
                    )
                }
            }
            for ((label, group) in listOf(Res.string.greenhouse_section_waiting to waiting, Res.string.greenhouse_section_cards to cards)) {
                if (group.isEmpty()) continue
                item(key = "head-$label") {
                    GreenhouseSection(stringResource(label, group.size), modifier = Modifier.padding(start = 2.dp, top = 4.dp, bottom = 8.dp))
                }
                val rows = group.chunked(2)
                items(rows.size, key = { index -> rows[index].joinToString("-") { it.id.toString() } }) { index ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (theorem in rows[index]) {
                            TheoremCard(
                                theorem = theorem,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) { openId = theorem.id }
                                    .testTag(GreenhouseTags.theorem(Greenhouse.bare(theorem.name))),
                            )
                        }
                        if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        val open = theorems.firstOrNull { it.id == openId }
        if (open != null) {
            val back = remember(open, theorems, container.worlds) { Greenhouse.back(open, theorems, container.worlds) }
            val deletable = remember(open, theorems) { Greenhouse.dependents(open, theorems).isEmpty() }
            CardBackSheet(
                back = back,
                onClose = { openId = null },
                action = if (open.proved) null else SheetAction(stringResource(Res.string.greenhouse_prove)) {
                    openId = null
                    onProve(open.id)
                },
                extra = {
                    CategoryPicker(
                        options = Greenhouse.categories(open, progress).map { it to Greenhouse.categoryLabel(it, open) },
                        current = open.category,
                        onPick = { op -> scope.launch { container.store.saveCustomTheorem(open.withCategory(op)) } },
                    )
                },
                // 지우기는 두 번 눌러야 한다. 지운 정리와 그 증명은 되살릴 수 없다.
                secondary = if (!deletable) null else SheetAction(
                    stringResource(if (confirmDelete) Res.string.greenhouse_delete_confirm else Res.string.greenhouse_delete),
                ) {
                    if (!confirmDelete) {
                        confirmDelete = true
                    } else {
                        openId = null
                        scope.launch {
                            container.store.deleteCustomTheorem(open.id)
                            container.store.clearDraft(open.draftId)
                        }
                    }
                },
            )
        }

        if (creating) {
            BackHandler { creating = false }
            StatementEditor(
                container = container,
                onClose = { creating = false },
                onSaved = { saved ->
                    creating = false
                    onProve(saved.id)
                },
            )
        }
    }
}

/** 목록의 한 칸. 추측과 다시 증명해야 하는 정리는 흐리게 그리고 띠에 그 사정을 적는다. */
@Composable
private fun TheoremCard(theorem: CustomTheorem, modifier: Modifier = Modifier) {
    val kind = stringResource(
        when (theorem.status) {
            CustomStatus.PROVED -> Res.string.card_kind_custom
            CustomStatus.CONJECTURE -> Res.string.greenhouse_kind_conjecture
            CustomStatus.RECHECK_FAILED -> Res.string.greenhouse_kind_failed
        },
    )
    val shape = RoundedCornerShape(12.dp)
    Box(modifier = if (theorem.proved) modifier else modifier.border(1.dp, GardenPalette.Line, shape)) {
        GardenCard(
            kind = kind,
            origin = Greenhouse.origin(theorem.statement),
            name = theorem.name,
            statement = mathText(theorem.card.statement),
            color = if (theorem.proved) GardenPalette.Custom else GardenPalette.Locked,
            modifier = Modifier.fillMaxWidth(),
            width = Dp.Unspecified,
        )
    }
}

/**
 * 카드 뒷면의 카테고리 고르기. 내 정리가 많아지면 "내 정리" 탭 하나로는 찾기 어렵다. 카테고리를 정하면 증명 화면의 손패에서
 * 그 연산의 탭(`add`, `mul`, …)에 다른 카드와 함께 놓인다. 처음 값은 식에서 읽은 것이고, 누르면 바로 바뀐다.
 * 온실의 목록은 나누지 않는다(목록까지 나누면 화면이 복잡해진다).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPicker(options: List<Pair<CardOp, String>>, current: CardOp, onPick: (CardOp) -> Unit) {
    Column(modifier = Modifier.padding(top = 4.dp).testTag(GreenhouseTags.CATEGORIES), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.greenhouse_category), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for ((op, label) in options) {
                val selected = op == current
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GardenPalette.Custom else GardenPalette.Ground)
                        .border(1.dp, if (selected) GardenPalette.Custom else GardenPalette.Line, RoundedCornerShape(10.dp))
                        .selectable(selected = selected, role = Role.RadioButton) { if (!selected) onPick(op) }
                        .padding(horizontal = 12.dp)
                        .testTag(GreenhouseTags.category(op.id)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (selected) Color.White else GardenPalette.Ink,
                        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    )
                }
            }
        }
        Text(stringResource(Res.string.greenhouse_category_note), color = GardenPalette.InkSoft, fontSize = GardenDimens.MinText)
    }
}
