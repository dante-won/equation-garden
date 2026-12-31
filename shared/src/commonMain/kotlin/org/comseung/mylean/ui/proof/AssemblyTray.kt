package org.comseung.mylean.ui.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.game.ExprText
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.game.TacticDraft
import org.comseung.mylean.core.game.UseValue
import org.comseung.mylean.core.game.HavePreview
import org.comseung.mylean.engine.api.UseOp
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.render
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.res.*

/**
 * 조립대. 택틱 카드를 누르면 빈 슬롯이 생기고, 손패 카드를 끌어 넣거나 탭하면 채워진다.
 * 방향(→ ←)과 대상(목표 또는 가정)은 토글로 고른다. 입력창과 같은 한 줄([TacticDraft])을 그린다.
 * `exact` 와 `apply` 는 슬롯 하나에 가정이나 카드 한 장을 받고, `intro`, `rfl`, `contradiction`, `left`, `right` 는 슬롯 없이 바로 적용한다. `obtain` 은 슬롯에 가정 하나를 받는다.
 * `induction` 과 `cases` 는 수 하나를 고른다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssemblyTray(
    state: ProofUiState,
    actions: ProofActions,
    modifier: Modifier = Modifier,
    /** 손패 카드를 끌어 조립대 위에 올려놓았는지. 슬롯이 파랗게 반응한다. */
    dragOver: Boolean = false,
) {
    val draft = state.draft
    val live = !draft.isEmpty
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 112.dp)
            .coachMark(Coach.TRAY)
            .background(GardenPalette.Panel, RoundedCornerShape(16.dp))
            .outline(if (live || dragOver) GardenPalette.TacticInk else GardenPalette.FieldLine, dashed = !live && !dragOver, radius = 16.dp)
            .padding(10.dp)
            .testTag(ProofTags.TRAY),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).heightIn(min = 40.dp),
            ) {
                val center = Modifier.align(Alignment.CenterVertically)
                when {
                    draft.raw != null -> {
                        Token(stringResource(Res.string.tray_raw), GardenPalette.Hyp, center)
                        Mono(draft.raw.orEmpty(), center)
                    }
                    draft.tactic == TacticDraft.RW -> {
                        Token(if (draft.occurrence != null) "nth_rw ${draft.occurrence}" else "rw", GardenPalette.Tactic, center)
                        Mono("[", center)
                        if (draft.rules.isEmpty()) {
                            Slot(stringResource(Res.string.tray_drop_card), filled = false, over = dragOver, modifier = center)
                        } else {
                            draft.rules.forEachIndexed { i, rule ->
                                Slot(rule.render(), filled = true, over = dragOver && i == draft.rules.lastIndex, modifier = center)
                            }
                        }
                        Mono("]", center)
                        (draft.at as? Location.Hyp)?.let { Token("at ${it.name}", GardenPalette.Hyp, center) }
                    }
                    draft.tactic == TacticDraft.EXACT || draft.tactic == TacticDraft.APPLY || draft.tactic == TacticDraft.OBTAIN -> {
                        // 함의 숲의 수: 슬롯에는 가정이나 카드 한 장. apply 는 가정에 대면 `at h` 가 붙는다. obtain 의 슬롯은 가정만 받는다.
                        val term = draft.term
                        Token(draft.tactic.orEmpty(), GardenPalette.Tactic, center)
                        Slot(term?.render() ?: stringResource(Res.string.tray_drop_card), filled = term != null, over = dragOver, modifier = center)
                        (draft.at as? Location.Hyp)?.let { Token("at ${it.name}", GardenPalette.Hyp, center) }
                    }
                    draft.tactic == TacticDraft.INDUCTION || draft.tactic == TacticDraft.CASES -> {
                        // 수 하나를 고르는 두 택틱. cases 는 귀납 가정 없이 0 과 다음 수로만 나눈다.
                        Token(draft.tactic.orEmpty(), GardenPalette.Tactic, center)
                        Slot(draft.variable ?: stringResource(if (draft.tactic == TacticDraft.CASES && state.caseHyps.isNotEmpty()) Res.string.tray_pick_variable_or_hyp else Res.string.tray_pick_variable), filled = draft.variable != null, over = false, modifier = center)
                    }
                    draft.tactic == TacticDraft.USE -> {
                        // 값 슬롯은 글자 칸이 아니다. 아래의 칩으로만 채우고 키보드는 뜨지 않는다.
                        Token("use", GardenPalette.Tactic, center)
                        ValueSlot((draft.value ?: UseValue()).print(), center)
                    }
                    draft.tactic == TacticDraft.HAVE -> {
                        // 카드 자리 하나와, 카드가 받는 만큼의 가정 칸과 수 칸. 가정 칸은 손패의 가정으로, 수 칸은 아래의 칩으로 채운다.
                        val slots = draft.have
                        Token("have", GardenPalette.Tactic, center)
                        Slot(draft.term?.name ?: stringResource(Res.string.tray_drop_card), filled = draft.term != null, over = dragOver, modifier = center, tag = ProofTags.HAVE_CARD)
                        slots?.hyps?.forEachIndexed { i, hyp ->
                            Slot(
                                hyp ?: ExprText.forDisplay(slots.shapes[i]), filled = hyp != null, over = false, modifier = center,
                                tag = ProofTags.haveHyp(i), onClick = if (hyp != null) ({ actions.clearHaveHyp(i) }) else null,
                            )
                        }
                        slots?.nums?.forEachIndexed { i, value ->
                            ValueSlot(
                                value.print(), center, tag = ProofTags.haveNum(i), prefix = slots.mark(i) + " ",
                                focused = slots.nums.size > 1 && slots.focus == i, onClick = { actions.focusHaveNum(i) },
                            )
                        }
                    }
                    draft.tactic == TacticDraft.SET -> {
                        // 치환: 칠판의 버블에서 고른 식이 슬롯에 들어온다. 새 글자의 이름은 엔진이 정한 것이다.
                        val named = draft.named
                        Token("set", GardenPalette.Tactic, center)
                        if (named != null) {
                            Mono(named.name, center)
                            Mono(":=", center)
                        }
                        // 고른 식은 칠판의 버블과 같은 표기로 적는다(예쁘게 보기가 켜져 있으면 `ab`).
                        Slot(
                            named?.let { mathText(it.expr) } ?: AnnotatedString(stringResource(Res.string.tray_pick_expression)),
                            filled = named != null, over = false, modifier = center, tag = ProofTags.SET_SLOT,
                        )
                    }
                    draft.tactic == TacticDraft.TIDY -> {
                        // 「정돈」: 장착한 카드가 이미 슬롯에 들어 있다. 손패 카드를 더 넣는 자리는 아니다.
                        Token(stringResource(Res.string.tray_tidy), GardenPalette.Tidy, center)
                        Mono("[", center)
                        for (name in draft.equipped) Slot(name, filled = true, over = false, modifier = center)
                        Mono("]", center)
                    }
                    draft.tactic != null -> Token(draft.tactic.orEmpty(), GardenPalette.Tactic, center)
                    else -> Text(stringResource(Res.string.tray_empty), modifier = center, color = GardenPalette.Hint, fontSize = 14.sp)
                }
            }
            // 잘못 넣은 카드나 택틱을 한 번에 비운다. 비어 있으면 숨긴다.
            if (live) ClearDraftButton(onClick = actions::clearDraft)
        }
        val witness = state.witness
        val slots = draft.have
        val chips = state.chips
        // 수 칸이 있는 have 는 칩이 붙어 조립대가 높아진다. 그때는 미리보기 줄에 되돌리기와 적용을 함께 두고 칩을 한 줄로 모은다.
        val haveChips = draft.tactic == TacticDraft.HAVE && slots != null && slots.nums.isNotEmpty() && chips != null
        if (draft.tactic == TacticDraft.HAVE && !haveChips) HavePreviewLine(state.havePreview)
        // 치환을 적용하면 생길 가정. 식과 이름을 엔진이 준 것이라 따로 묻지 않고 적는다.
        if (draft.tactic == TacticDraft.SET) draft.named?.let { named ->
            Text(
                previewText(named.hyp, "${named.expr} = ${named.name}"),
                modifier = Modifier.fillMaxWidth().testTag(ProofTags.SET_PREVIEW),
                color = GardenPalette.InkSoft,
                fontSize = 14.sp,
            )
        }
        if (draft.tactic == TacticDraft.USE && witness != null) {
            val value = draft.value ?: UseValue()
            UseChips(
                witness.vars, witness.nums, witness.ops, value.canAtom, value.canInfix, value.canPrefix, value.canSign, value.canBack,
                actions, applyEnabled = draft.toCommand() != null && !state.busy, canUndo = state.canUndo && !state.busy,
            )
        } else if (haveChips && slots != null && chips != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    // 만들어질 가정을 빈칸째로 먼저 보여 준다(① ≤ ① + ②). 칸이 다 차면 엔진의 답이 그 자리에 선다.
                    val shape = slots.template()
                    if (state.havePreview == null && shape != null) {
                        Text(
                            stringResource(Res.string.tray_have_shape, ExprText.forDisplay(shape)),
                            modifier = Modifier.fillMaxWidth().testTag(ProofTags.HAVE_SHAPE),
                            color = GardenPalette.InkSoft,
                            fontSize = 14.sp,
                        )
                    }
                    HavePreviewLine(state.havePreview)
                }
                UndoButton(enabled = state.canUndo && !state.busy, onClick = actions::undo)
                ApplyButton(enabled = draft.toCommand() != null && !state.busy, onClick = actions::apply)
            }
            // 재료와 연산을 한 줄에 두고 옆으로 민다. 수 칸은 대개 변수 하나로 차서 연산은 뒤에 있어도 된다.
            ChipRow(stringResource(Res.string.tray_use_atoms), oneLine = true) {
                for (name in chips.vars) Chip(name, enabled = slots.canAtom) { actions.useAtom(name) }
                for (num in chips.nums) Chip(num, enabled = slots.canAtom) { actions.useAtom(num) }
                Box(Modifier.align(Alignment.CenterVertically).size(width = 1.dp, height = 28.dp).background(GardenPalette.Line))
                for (op in chips.ops) {
                    Chip(op.text, enabled = if (op.isPrefix || op.isPostfix) slots.canPrefix else if (op.isSign) slots.canSign else slots.canInfix, operation = true) { actions.useOp(op) }
                }
                Chip(
                    "⌫", enabled = slots.canBack, operation = true,
                    label = stringResource(Res.string.tray_use_back), tag = ProofTags.USE_BACK, onClick = actions::useBack,
                )
            }
        } else if (draft.tactic != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
            ) {
                when (draft.tactic) {
                    TacticDraft.RW -> {
                        Segmented(
                            options = listOf("→" to !draft.reverse, "←" to draft.reverse),
                            onSelect = { actions.setReverse(it == 1) },
                            enabled = draft.rules.isNotEmpty(),
                            // 안내는 누르라고 하는 ← 칸만 밝힌다.
                            optionModifier = { if (it == 1) Modifier.coachMark(Coach.REVERSE) else Modifier },
                        )
                        val targets = listOf<Location>(Location.Goal) + state.targets.map { Location.Hyp(it) }
                        if (targets.size > 1) {
                            Segmented(
                                options = targets.map { (if (it is Location.Hyp) it.name else stringResource(Res.string.tray_goal)) to (it == draft.at) },
                                onSelect = { actions.setTarget(targets[it]) },
                            )
                        }
                    }
                    TacticDraft.APPLY -> {
                        // ↔ 카드나 가정은 화살표 둘이다. rw 의 방향 토글로 어느 쪽을 쓸지 고른다(→ 는 .mp, ← 는 .mpr).
                        if (draft.side != null) {
                            Segmented(
                                options = listOf("→" to !draft.reverse, "←" to draft.reverse),
                                onSelect = { actions.setReverse(it == 1) },
                            )
                        }
                        // 목표에 대면 목표가 화살표의 입구로 바뀌고, 가정에 대면 그 가정이 출구로 바뀐다. 슬롯에 넣은 가정 자신에게는 댈 수 없다.
                        val targets = listOf<Location>(Location.Goal) +
                            state.applyTargets.filter { it != draft.term?.name }.map { Location.Hyp(it) }
                        if (targets.size > 1) {
                            Segmented(
                                options = targets.map { (if (it is Location.Hyp) it.name else stringResource(Res.string.tray_goal)) to (it == draft.at) },
                                onSelect = { actions.setTarget(targets[it]) },
                            )
                        }
                    }
                    TacticDraft.INDUCTION, TacticDraft.CASES -> {
                        // cases 는 "또는" 가정도 가른다(그 수를 배운 뒤). 변수 뒤에 가정의 이름이 이어 나온다.
                        val choices = if (draft.tactic == TacticDraft.CASES) state.caseChoices else state.variables
                        if (choices.isNotEmpty()) {
                            Segmented(
                                options = choices.map { it to (it == draft.variable) },
                                onSelect = { actions.setVariable(choices[it]) },
                            )
                        }
                    }
                }
                // 되돌리기와 적용은 한 덩어리로 둔다. 대상 칸이 많아 줄이 넘어가도 둘이 갈라지지 않는다.
                // 남는 폭을 이 덩어리가 다 받아 오른쪽에 붙인다. 줄이 넘어가서 혼자 다음 줄에 서도 오른쪽이다.
                // 줄(FlowRow)은 weight 를 준 것이 들어갈지를 가장 좁은 폭으로 따지는데, 글자는 한 자 폭까지 줄 수 있다고 답한다.
                // 그러면 단추가 좁은 자리에 끼어 글자가 잘린다. width(IntrinsicSize.Max) 로 가장 좁은 폭을 제 폭으로 알린다.
                Row(Modifier.weight(1f).width(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    UndoButton(enabled = state.canUndo && !state.busy, onClick = actions::undo)
                    ApplyButton(enabled = draft.toCommand() != null && !state.busy, onClick = actions::apply)
                }
            }
        } else if (draft.raw != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                UndoButton(enabled = state.canUndo && !state.busy, onClick = actions::undo)
                ApplyButton(enabled = !state.busy, onClick = actions::apply)
            }
        } else {
            // 조립대가 비어 있어도 되돌리기는 같은 줄, 적용 단추 바로 왼쪽에 있다. 수를 둔 직후가 조립대가 비는 때다.
            // 적용 단추는 흐린 채로 제자리에 남긴다. 사라지면 되돌리기가 그 자리로 밀려와서, 적용을 연달아 누른
            // 두 번째 누름이 되돌리기가 된다.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                UndoButton(enabled = state.canUndo && !state.busy, onClick = actions::undo)
                ApplyButton(enabled = false, onClick = {})
            }
        }
    }
}

@Composable
private fun ClearDraftButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.proof_tray_clear)
    Box(
        modifier = Modifier
            .padding(start = 4.dp)
            .size(GardenDimens.MinTouch)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(ProofTags.TRAY_CLEAR),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(50)).background(GardenPalette.Rule),
            contentAlignment = Alignment.Center,
        ) {
            Text("×", color = GardenPalette.InkSoft, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

/**
 * 한 수 되돌리기. 수를 두는 곳이 조립대라 무르는 것도 여기, 적용 단추 왼쪽에 둔다.
 * 무를 수가 없으면 흐리고 눌리지 않는다. 직접 입력을 펴서 조립대가 접힌 동안에는 입력줄의 실행 단추 옆에 같은 단추가 나온다.
 */
@Composable
internal fun UndoButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.undo)
    Box(
        modifier = modifier
            .size(GardenDimens.MinTouch)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(ProofTags.UNDO),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(50))
                .background(GardenPalette.Rule.copy(alpha = if (enabled) 1f else 0.5f))
                .border(BorderStroke(1.dp, GardenPalette.DeepInk.copy(alpha = if (enabled) 0.35f else 0.1f)), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            LineIconView(LineIcon.UNDO, GardenPalette.Ink.copy(alpha = if (enabled) 1f else 0.3f), size = 20.dp)
        }
    }
}

@Composable
private fun ApplyButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.defaultMinSize(minHeight = GardenDimens.MinTouch).testTag(ProofTags.APPLY).coachMark(Coach.APPLY),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GardenPalette.Sun,
            contentColor = GardenPalette.OnSun,
            disabledContainerColor = GardenPalette.Sun.copy(alpha = 0.45f),
            disabledContentColor = GardenPalette.OnSun.copy(alpha = 0.6f),
        ),
    ) {
        Text(stringResource(Res.string.tray_apply), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun Token(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.background(color, RoundedCornerShape(9.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        color = Color.White,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
    )
}

@Composable
private fun Mono(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = GardenPalette.Ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp)
}

/** "적용하면: h : 식". 생길 가정의 식은 칠판에 적힐 표기 그대로 적는다(예쁘게 보기를 따른다). */
@Composable
private fun previewText(name: String, type: String): AnnotatedString {
    val mark = "\u0000"
    val frame = stringResource(Res.string.tray_have_preview, name, mark)
    val math = mathText(type)
    return remember(frame, math) {
        buildAnnotatedString {
            append(frame.substringBefore(mark))
            append(math)
            append(frame.substringAfter(mark, ""))
        }
    }
}

@Composable
private fun Slot(text: String, filled: Boolean, over: Boolean, modifier: Modifier = Modifier, tag: String = ProofTags.SLOT, onClick: (() -> Unit)? = null) =
    Slot(AnnotatedString(text), filled, over, modifier, tag, onClick)

@Composable
private fun Slot(
    text: AnnotatedString,
    filled: Boolean,
    over: Boolean,
    modifier: Modifier = Modifier,
    tag: String = ProofTags.SLOT,
    /** 찬 칸을 눌러 비울 때(`have` 의 가정 칸). */
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = if (tag == ProofTags.SLOT) 104.dp else 64.dp, minHeight = if (onClick != null) GardenDimens.MinTouch else 38.dp)
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClick) else Modifier)
            .background(
                when {
                    over -> GardenPalette.TacticOver
                    filled -> GardenPalette.TacticSoft
                    else -> Color.Transparent
                },
                RoundedCornerShape(10.dp),
            )
            .outline(GardenPalette.TacticInk, dashed = !filled, radius = 10.dp)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (filled) GardenPalette.Ink else GardenPalette.TacticInk,
            fontFamily = if (filled) FontFamily.Monospace else FontFamily.Default,
            fontWeight = if (filled) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp,
        )
    }
}

/** `use` 의 값 슬롯: 지금까지 쌓은 값. 남은 빈칸 `☐` 은 노랗게 보인다. */
@Composable
private fun ValueSlot(
    text: String,
    modifier: Modifier = Modifier,
    tag: String = ProofTags.USE_VALUE,
    /** 칸 앞에 적는 번호표(`① `). `have` 의 수 칸이 문장의 어느 자리인지 알린다. */
    prefix: String = "",
    /** 수 칸이 여럿일 때 연산 칩이 붙을 칸. 테두리가 진하다. */
    focused: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val label = stringResource(Res.string.tray_use_value, prefix + text)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = if (onClick != null) 64.dp else 104.dp, minHeight = if (onClick != null) GardenDimens.MinTouch else 38.dp)
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClick) else Modifier)
            .background(GardenPalette.TacticSoft, RoundedCornerShape(10.dp))
            .outline(if (focused) GardenPalette.DeepInk else GardenPalette.TacticInk, dashed = TacticDraft.SLOT in text, radius = 10.dp)
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = label }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            buildAnnotatedString {
                val shown = prefix + ExprText.forDisplay(text)
                append(shown)
                if (prefix.isNotEmpty()) addStyle(SpanStyle(color = GardenPalette.Mute, fontWeight = FontWeight.Normal), 0, prefix.length)
                var at = shown.indexOf(TacticDraft.SLOT)
                while (at >= 0) {
                    addStyle(SpanStyle(color = GardenPalette.OnSun, background = GardenPalette.Sun), at, at + TacticDraft.SLOT.length)
                    at = shown.indexOf(TacticDraft.SLOT, at + 1)
                }
            },
            color = GardenPalette.Ink,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    }
}

/**
 * `have` 의 칸이 다 찼을 때의 한 줄: 적용하면 생길 가정("적용하면: h4 : a ≤ c"), 또는 통하지 않는 까닭.
 * 엔진의 답을 그대로 적는다. 답이 아직 없으면 자리만 차지하지 않게 아무것도 그리지 않는다.
 */
@Composable
private fun HavePreviewLine(preview: HavePreview?) {
    if (preview == null) return
    val problem = preview.problem
    Text(
        if (problem != null) AnnotatedString(problem.text) else previewText(preview.name, preview.type),
        modifier = Modifier.fillMaxWidth().testTag(ProofTags.HAVE_PREVIEW),
        color = if (problem != null) GardenPalette.ErrorInk else GardenPalette.InkSoft,
        fontSize = 14.sp,
    )
}

/**
 * `use` 와 `have` 의 칩 두 줄. 재료(변수와 숫자)는 빈칸에 들어가고, 연산은 계산기처럼 지금 값에 이어 붙는다.
 * 어떤 칩이 있는지는 전부 [witness] 가 정한다. 앱이 아는 것은 연산의 놓이는 모양 두 가지뿐이다.
 * 누를 수 없는 칩(값이 완성된 뒤의 재료, 빈칸이 남았을 때의 `+`)은 흐리게 꺼 둔다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UseChips(
    vars: List<String>,
    nums: List<String>,
    ops: List<UseOp>,
    canAtom: Boolean,
    canInfix: Boolean,
    canPrefix: Boolean,
    canSign: Boolean,
    canBack: Boolean,
    actions: ProofActions,
    applyEnabled: Boolean,
    canUndo: Boolean,
) {
    // 재료가 많으면(부등식 6, 7 의 여덟 개) 두 줄로 접히면서 위의 칠판을 가렸다. 한 줄로 두고 옆으로 민다.
    ChipRow(stringResource(Res.string.tray_use_atoms), oneLine = true) {
        for (name in vars) Chip(name, enabled = canAtom) { actions.useAtom(name) }
        if (vars.isNotEmpty() && nums.isNotEmpty()) {
            Box(Modifier.align(Alignment.CenterVertically).size(width = 1.dp, height = 28.dp).background(GardenPalette.Line))
        }
        for (num in nums) Chip(num, enabled = canAtom) { actions.useAtom(num) }
    }
    ChipRow(stringResource(Res.string.tray_use_ops)) {
        for (op in ops) {
            Chip(op.text, enabled = if (op.isPrefix || op.isPostfix) canPrefix else if (op.isSign) canSign else canInfix, operation = true) { actions.useOp(op) }
        }
        Chip(
            "⌫", enabled = canBack, operation = true,
            label = stringResource(Res.string.tray_use_back), tag = ProofTags.USE_BACK, onClick = actions::useBack,
        )
        // 칩이 많거나 화면이 좁아 다음 줄로 넘어가도 되돌리기와 적용은 다른 조립대처럼 오른쪽에 선다.
        Row(Modifier.weight(1f).width(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            UndoButton(enabled = canUndo, onClick = actions::undo)
            ApplyButton(enabled = applyEnabled, onClick = actions::apply)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(label: String, oneLine: Boolean = false, content: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        // 가로로 밀리는 줄은 폭에 끝이 없어서 접히지 않는다.
        modifier = if (oneLine) Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth(),
    ) {
        Text(
            label,
            modifier = Modifier.align(Alignment.CenterVertically).defaultMinSize(minWidth = 30.dp),
            color = GardenPalette.Mute,
            fontSize = GardenDimens.MinText,
        )
        content()
    }
}

/** 칩 하나. 엄지로 누르는 것이라 44dp 이상이다. */
@Composable
private fun Chip(
    text: String,
    enabled: Boolean,
    operation: Boolean = false,
    label: String = text,
    tag: String = ProofTags.useChip(text),
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val color = if (operation) GardenPalette.DeepInk else GardenPalette.TacticInk
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
            .clip(shape)
            .background(if (operation) GardenPalette.Rule else GardenPalette.TacticSoft)
            .border(BorderStroke(1.dp, color.copy(alpha = if (enabled) 0.55f else 0.18f)), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 10.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = GardenPalette.Ink.copy(alpha = if (enabled) 1f else 0.35f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    }
}

/**
 * 둘 이상에서 하나를 고르는 토글 묶음. 칸마다 44dp 이상이다.
 * 칸이 많아 화면 폭을 넘으면(가정이 일곱쯤 쌓인 긴 판의 대상 칸) 옆으로 민다. 넘친 칸이 잘려서 고를 수 없게 되지 않는다.
 */
@Composable
fun Segmented(
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** 칸마다 덧붙일 Modifier(칸 번호를 받는다). 짚어 주는 안내가 한 칸만 밝힐 때 쓴다. */
    optionModifier: @Composable (Int) -> Modifier = { Modifier },
) {
    val shape = RoundedCornerShape(10.dp)
    Row(modifier = modifier.clip(shape).border(BorderStroke(1.dp, GardenPalette.Line), shape).horizontalScroll(rememberScrollState())) {
        options.forEachIndexed { i, (label, on) ->
            Box(
                modifier = optionModifier(i)
                    .defaultMinSize(minWidth = GardenDimens.MinTouch + 4.dp, minHeight = GardenDimens.MinTouch)
                    .background(if (on) GardenPalette.Deep else GardenPalette.Panel)
                    .clickable(enabled = enabled, role = Role.RadioButton) { onSelect(i) }
                    .semantics { selected = on }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Color.White else GardenPalette.Ink, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            }
        }
    }
}

/** 실선 또는 점선 테두리. */
internal fun Modifier.outline(color: Color, dashed: Boolean, radius: Dp): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(
            width = stroke,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null,
        ),
    )
}
