package org.comseung.mylean.ui.proof

import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.HandCard
import org.comseung.mylean.core.game.HandCardKind
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.game.TacticButton
import org.comseung.mylean.core.game.TacticDraft
import org.comseung.mylean.core.ui.GardenCard
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/** 손패에서 끌고 있는 카드와 손가락 위치(화면 뿌리 기준). */
class CardDrag {
    var card: HandCard? by mutableStateOf(null)
    var position: Offset by mutableStateOf(Offset.Zero)
}

@Composable
fun HandCardKind.label(): String = stringResource(
    when (this) {
        HandCardKind.SEED -> Res.string.card_kind_rule
        HandCardKind.THEOREM -> Res.string.card_kind_theorem
        HandCardKind.HYP -> Res.string.card_kind_hyp
        HandCardKind.CUSTOM -> Res.string.card_kind_custom
    },
)

fun HandCardKind.color(): Color = when (this) {
    HandCardKind.SEED -> GardenPalette.Seed
    HandCardKind.THEOREM -> GardenPalette.Leaf
    HandCardKind.HYP -> GardenPalette.Hyp
    HandCardKind.CUSTOM -> GardenPalette.Custom
}

@Composable
fun HandCardView(card: HandCard, modifier: Modifier = Modifier, dim: Boolean = false) {
    GardenCard(
        kind = card.kind.label(),
        origin = card.origin,
        name = card.name,
        statement = mathText(card.statement),
        color = card.kind.color(),
        modifier = modifier,
        dim = dim,
        ruled = card.kind == HandCardKind.SEED,
        width = GardenDimens.HandCardWidth,
        // 긴 가정(`∀ e, 0 < e → ∃ d, …`)이 손패 줄을 화면 절반까지 키워 칠판이 사라졌다(미분의 정의 월드).
        // 손패에서는 앞의 몇 줄만 적는다. 전체는 칠판의 가정 목록과, 길게 눌러 여는 카드 사전에 있다.
        statementLines = HAND_STATEMENT_LINES,
    )
}

private const val HAND_STATEMENT_LINES = 5

/** 택틱 줄. 카드가 아니라 동사라서 손패 위 한 줄에 따로 둔다. 길게 누르면 그 택틱의 사전 쪽이 열린다(잠긴 것도). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TacticRow(
    tactics: List<TacticButton>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    onInfo: (String) -> Unit = {},
    /**
     * 이 판에서 처음 생긴 단추([ProofUiState.newTactics]). 그 판에서만 줄의 맨 앞에 둔다.
     * 전에는 줄 끝에 두고 거기까지 줄을 밀었는데, 그러면 앞쪽의 `use` 같은 단추가 화면 밖으로 나갔다(부등식 4, 5).
     * 앞에 두면 줄을 밀지 않아도 새 단추와 자주 쓰는 앞쪽 단추가 함께 보인다. 아래의 밀기는 그래도 가려질 때를 위한 것이다.
     */
    reveal: Set<String> = emptySet(),
) {
    @Suppress("NAME_SHADOWING")
    val tactics = if (reveal.isEmpty()) tactics else tactics.filter { it.name in reveal } + tactics.filterNot { it.name in reveal }
    val revealed = tactics.lastOrNull { it.name in reveal }?.name
    val bringer = remember { BringIntoViewRequester() }
    var revealedSize by remember { mutableStateOf(IntSize.Zero) }
    val margin = with(LocalDensity.current) { 14.dp.toPx() }
    LaunchedEffect(revealed, tactics.size, revealedSize) {
        // 단추만 맞추면 화면 가장자리에 딱 붙는다(소거 1, 2). 줄의 안쪽 여백만큼 더 밀어 숨을 둔다.
        if (revealed != null && revealedSize != IntSize.Zero) {
            bringer.bringIntoView(Rect(-margin, 0f, revealedSize.width + margin, revealedSize.height.toFloat()))
        }
    }
    // 배치: 한 줄로 두고 가로로 민다. 단추가 열 개 가까이 되면서(소거에서 아홉) 두 줄로 접는 쪽도 따져 봤지만,
    // 증명 화면은 세로가 가장 모자라고(좁은 폰에서 목표와 자리 단추가 스크롤 아래로 밀린 적이 있다) 택틱은 판마다 한두 개만 쓴다.
    // 그래서 줄 수는 그대로 두고, 단추의 옆 여백을 줄여 한 화면에 더 많이 들이고, 넘친 쪽 가장자리를 흐리게 해 더 있다는 것을 알린다.
    val scroll = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fade = 14.dp.toPx()
                if (scroll.value > 0) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fade),
                        size = Size(fade, size.height),
                        blendMode = BlendMode.DstIn,
                    )
                }
                if (scroll.value < scroll.maxValue) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                        topLeft = Offset(size.width - fade, 0f),
                        size = Size(fade, size.height),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
            .horizontalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (tactic in tactics) {
            TacticChip(
                tactic = tactic,
                on = tactic.name == selected,
                onSelect = onSelect,
                onInfo = onInfo,
                // 단추 전체를 밝힌다. 안쪽 여백 뒤에 붙이면 밝힌 자리가 단추보다 좁아진다.
                modifier = Modifier
                    .coachMark(Coach.tactic(tactic.name))
                    .then(if (tactic.name == revealed) Modifier.bringIntoViewRequester(bringer).onSizeChanged { revealedSize = it } else Modifier),
                tag = ProofTags.tactic(tactic.name),
            )
        }
    }
}

/** 택틱 단추 하나. 택틱 줄과 택틱 목록 창([TacticListDialog])이 같이 쓴다. 길게 누르면 그 택틱의 사전 쪽이 열린다. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TacticChip(
    tactic: TacticButton,
    on: Boolean,
    onSelect: (String) -> Unit,
    onInfo: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: String,
) {
    val pickLabel = stringResource(Res.string.hand_pick)
    val infoLabel = stringResource(Res.string.hand_show_info)
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .then(if (on) Modifier.border(BorderStroke(3.dp, GardenPalette.Sun), shape) else Modifier)
            .clip(shape)
            // 「정돈」은 택틱 카드와 색이 다르다(인벤토리의 자동 카드와 같은 해바라기색).
            .background(
                when {
                    tactic.locked -> GardenPalette.Locked
                    tactic.name == TacticDraft.TIDY -> GardenPalette.Tidy
                    // 가진 카드지만 지금 목표에는 쓸 곳이 없다(`use`). 누르면 까닭을 알려 주므로 누를 수는 있다.
                    tactic.dim -> GardenPalette.Tactic.copy(alpha = 0.4f)
                    else -> GardenPalette.Tactic
                },
            )
            .defaultMinSize(minWidth = 52.dp, minHeight = GardenDimens.MinTouch)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = pickLabel,
                onLongClickLabel = infoLabel,
                // 잠긴 카드도 누를 수 있다. 조립대에는 오르지 않고, 어느 월드 몇 번 판에서 열리는지 알려 준다.
                onClick = { onSelect(tactic.name) },
                onLongClick = { onInfo(tactic.name) },
            )
            .semantics { this.selected = on }
            .padding(horizontal = 11.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        // 입문 월드처럼 단추에 하는 일이 이미 적혀 있으면(label 이 이름과 다르면) 풀이를 또 달지 않는다.
        val note = if (LocalTacticNotes.current && tactic.label == tactic.name) tacticNoteRes(tactic.name) else null
        val color = if (tactic.locked) GardenPalette.OnLocked else Color.White
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (tactic.locked) stringResource(Res.string.hand_tactic_locked, tactic.label) else tactic.label,
                color = color,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                // 풀이가 붙으면 두 줄이 48dp 안에 들도록 줄 높이를 좁힌다. 풀이가 없으면 예전 그대로.
                lineHeight = if (note != null) 18.sp else TextUnit.Unspecified,
            )
            if (note != null) {
                Text(
                    stringResource(note),
                    color = color.copy(alpha = 0.85f),
                    fontSize = GardenDimens.MinText,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    modifier = Modifier.testTag(ProofTags.tacticNote(tactic.name)),
                )
            }
        }
    }
}

/**
 * 택틱 단추 아래에 작은 풀이를 달지. 이름(rfl, rw)은 Lean 그대로 두고, 처음 배우는 동안만 한두 낱말로 하는 일을 덧붙인다.
 * 증명 화면 바깥([ProofRoute])에서 설정과 진행을 보고 정해 내려 준다. 미리 보기와 테스트에서는 꺼져 있다.
 */
val LocalTacticNotes = compositionLocalOf { false }

/** 택틱마다 짧은 풀이. 모르는 택틱(「정돈」 등)은 풀이 없이 둔다. */
private fun tacticNoteRes(name: String): StringResource? = when (name) {
    TacticDraft.RFL -> Res.string.tactic_note_rfl
    TacticDraft.RW -> Res.string.tactic_note_rw
    TacticDraft.INDUCTION -> Res.string.tactic_note_induction
    TacticDraft.USE -> Res.string.tactic_note_use
    TacticDraft.EXACT -> Res.string.tactic_note_exact
    TacticDraft.INTRO -> Res.string.tactic_note_intro
    TacticDraft.APPLY -> Res.string.tactic_note_apply
    TacticDraft.CONTRADICTION -> Res.string.tactic_note_contradiction
    TacticDraft.CASES -> Res.string.tactic_note_cases
    TacticDraft.OBTAIN -> Res.string.tactic_note_obtain
    TacticDraft.LEFT -> Res.string.tactic_note_left
    TacticDraft.RIGHT -> Res.string.tactic_note_right
    TacticDraft.CONSTRUCTOR -> Res.string.tactic_note_constructor
    TacticDraft.HAVE -> Res.string.tactic_note_have
    TacticDraft.SET -> Res.string.tactic_note_set
    else -> null
}

/** "택틱" 줄 머리의 목록 단추. 택틱이 많아 줄이 넘칠 때 [TacticListDialog] 를 연다. 글 없이 그림(⊞)만 둔다. */
@Composable
fun TacticListButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.proof_tactic_list)
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(ProofTags.TACTIC_LIST),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "⊞",
            modifier = Modifier
                .background(GardenPalette.Panel, shape)
                .border(BorderStroke(1.dp, GardenPalette.Edge), shape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            color = GardenPalette.InkSoft,
            fontSize = 16.sp,
        )
    }
}

/**
 * 택틱 목록 창. 택틱 줄의 단추를 모두 여러 줄로 펼쳐, 줄을 밀지 않고 한 번에 고른다(SeungJu 건의, 2026-11-30.
 * 논리 나무에서 단추가 열 개를 넘으면서 `constructor`, `have` 를 쓰려면 줄을 끝까지 밀어야 했다).
 * 순서는 줄과 같다. 누르면 고르고 닫히며, 길게 누르면 닫고 그 택틱의 사전 쪽을 연다. 줄의 순서는 월드마다 바꾸지 않는다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TacticListDialog(
    tactics: List<TacticButton>,
    selected: String?,
    onSelect: (String) -> Unit,
    onInfo: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GardenPalette.Ground)
                .padding(18.dp)
                .testTag(ProofTags.TACTIC_LIST_DIALOG),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(Res.string.proof_tactics), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(stringResource(Res.string.proof_tactic_list_note), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (tactic in tactics) {
                    TacticChip(
                        tactic = tactic,
                        on = tactic.name == selected,
                        onSelect = {
                            onDismiss()
                            onSelect(it)
                        },
                        onInfo = {
                            onDismiss()
                            onInfo(it)
                        },
                        tag = ProofTags.tacticInList(tactic.name),
                    )
                }
            }
        }
    }
}

/**
 * 손패: 탭으로 묶인 카드 서랍. 기본 탭은 "이 월드"(가정과 이 월드의 카드)다.
 * 카드는 탭하거나 위로 끌어 조립대에 넣고, 길게 누르면 카드 사전([onPage])이 열린다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandPanel(
    state: ProofUiState,
    actions: ProofActions,
    drag: CardDrag,
    /** 끌던 카드를 놓았다. 조립대 위였는지는 부모가 안다. */
    onDrop: (HandCard) -> Unit,
    /** 카드를 길게 눌렀다: 카드 사전 시트를 연다. 고정은 그 시트의 버튼으로 한다. */
    onPage: (HandCard) -> Unit,
    modifier: Modifier = Modifier,
    /** 서랍의 손잡이 줄을 두는가. 두지 않으면(나란히 둔 배치) 탭 줄 맨 앞의 단추가 서랍을 연다. */
    handle: Boolean = true,
) {
    val current = state.currentTab
    if (handle) DrawerHandle(state, onOpen = actions::openDrawer, modifier = modifier)
    Row(
        modifier = (if (handle) Modifier else modifier).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!handle) {
            val openLabel = stringResource(Res.string.drawer_open)
            val shape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .clip(shape)
                    .border(BorderStroke(1.dp, GardenPalette.DeepInk), shape)
                    .defaultMinSize(minWidth = 52.dp, minHeight = GardenDimens.MinTouch)
                    .clickable(role = Role.Button, onClick = actions::openDrawer)
                    .semantics { contentDescription = openLabel }
                    .padding(horizontal = 14.dp)
                    .testTag(ProofTags.DRAWER_HANDLE),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.drawer_total, state.handSize), color = GardenPalette.DeepInk, fontSize = GardenDimens.MinText, maxLines = 1)
            }
        }
        for (tab in state.tabs) {
            val on = tab.id == current?.id
            val shape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(if (on) GardenPalette.Deep else GardenPalette.Panel)
                    .border(BorderStroke(1.dp, if (on) GardenPalette.Deep else GardenPalette.Edge), shape)
                    .defaultMinSize(minWidth = 52.dp, minHeight = GardenDimens.MinTouch)
                    .clickable(role = Role.Tab) { actions.selectTab(tab.id) }
                    .semantics { this.selected = on }
                    .padding(horizontal = 14.dp)
                    .testTag(ProofTags.tab(tab.id)),
                contentAlignment = Alignment.Center,
            ) {
                Text("${tab.label} ${tab.cards.size}", color = if (on) Color.White else GardenPalette.Ink, fontSize = GardenDimens.MinText)
            }
        }
    }
    val cards = current?.cards.orEmpty()
    val empty: @Composable () -> Unit = {
        Text(
            when (current?.id) {
                Hand.HYP -> stringResource(Res.string.hand_empty_hyp)
                else -> stringResource(Res.string.hand_empty_here)
            },
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
            color = GardenPalette.Hint,
            fontSize = GardenDimens.MinText,
        )
    }
    if (LocalHandView.current.compact) {
        // 작게 보기: 이름만 적은 칩을 여러 줄로 놓는다. 카드가 많은 탭에서도 옆으로 넘기지 않고 한눈에 찾는다.
        // 세 줄을 넘으면 그 안에서 세로로 민다. 그래서 여기서는 끌어 올리는 손짓이 없고, 탭으로만 조립대에 올린다.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 106.dp, max = 146.dp)
                // 탭을 옮기면 맨 윗줄부터 보인다. 민 자리가 남으면 새 탭의 윗줄이 가려진 채로 열린다.
                .verticalScroll(key(current?.id) { rememberScrollState() })
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag(ProofTags.HAND),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (cards.isEmpty()) empty()
            for (card in cards) CardChip(card, onTap = { actions.putCard(card) }, onLongPress = { onPage(card) })
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 106.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag(ProofTags.HAND),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (cards.isEmpty()) empty()
        for (card in cards) {
            DraggableCard(card, drag, onTap = { actions.putCard(card) }, onLongPress = { onPage(card) }, onDrop = onDrop)
        }
    }
}

/**
 * 손패를 어떻게 보일지. 증명 화면 바깥([ProofRoute])에서 저장된 설정을 읽어 내려 준다.
 * [onToggle] 이 없으면(미리 보기, 테스트) 전환 단추가 나오지 않고 늘 큰 카드다.
 */
class HandView(val compact: Boolean = false, val onToggle: (() -> Unit)? = null)

val LocalHandView = compositionLocalOf { HandView() }

/** "택틱" 줄 머리의 작은 단추. 손패를 큰 카드와 이름만 적은 칩 사이에서 바꾼다. 고른 쪽은 다음에도 그대로다. */
@Composable
fun CompactToggle(modifier: Modifier = Modifier, /** 글 없이 그림만 둔다(자리가 좁은 줄). 읽어 주는 글은 그대로다. */ iconOnly: Boolean = false) {
    val view = LocalHandView.current
    val onToggle = view.onToggle ?: return
    val label = stringResource(if (view.compact) Res.string.hand_view_large else Res.string.hand_view_compact)
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = GardenDimens.MinTouch)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = label; selected = view.compact }
            .padding(end = 4.dp)
            .testTag(ProofTags.HAND_COMPACT),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            // 칩 여러 줄(▤)과 큰 카드(▭). 글자는 고르면 바뀔 모습을 말한다.
            (if (view.compact) "▭" else "▤") + if (iconOnly) "" else " $label",
            modifier = Modifier
                .background(if (view.compact) GardenPalette.Deep else GardenPalette.Panel, shape)
                .border(BorderStroke(1.dp, if (view.compact) GardenPalette.Deep else GardenPalette.Edge), shape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (view.compact) Color.White else GardenPalette.InkSoft,
            fontSize = GardenDimens.MinText,
        )
    }
}

/** 작게 보기의 카드 한 장: 종류 색 테두리에 이름만. 누르면 조립대에 오르고, 길게 누르면 카드 사전이 열린다. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardChip(card: HandCard, onTap: () -> Unit, onLongPress: () -> Unit) {
    val pageLabel = stringResource(Res.string.card_show_page)
    val shape = RoundedCornerShape(10.dp)
    val color = card.kind.color()
    Box(
        modifier = Modifier
            .clip(shape)
            .background(GardenPalette.Panel)
            .border(2.dp, color, shape)
            .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
            .combinedClickable(role = Role.Button, onClick = onTap, onLongClickLabel = pageLabel, onLongClick = onLongPress)
            .padding(horizontal = 10.dp)
            .testTag(ProofTags.card(card.key))
            .coachMark(Coach.card(card.name)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            card.name,
            color = GardenPalette.Ink,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = GardenDimens.MinText,
            maxLines = 1,
        )
    }
}

/**
 * 서랍의 손잡이. 누르거나 위로 밀면 전체 목록이 펼쳐진다.
 * 왼쪽에는 지금 맞는 카드 수, 오른쪽에는 손패 전체 장수가 나온다.
 */
@Composable
private fun DrawerHandle(state: ProofUiState, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val currentOnOpen by rememberUpdatedState(onOpen)
    val openLabel = stringResource(Res.string.drawer_open)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = GardenDimens.MinTouch)
            .clickable(role = Role.Button, onClick = onOpen)
            .pointerInput(Unit) {
                var pulled = 0f
                detectVerticalDragGestures(
                    onDragStart = { pulled = 0f },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        pulled += amount
                    },
                    onDragEnd = { if (pulled < -24f) currentOnOpen() },
                )
            }
            .semantics { contentDescription = openLabel }
            .padding(horizontal = 14.dp)
            .testTag(ProofTags.DRAWER_HANDLE),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.padding(top = 4.dp, bottom = 4.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(GardenPalette.Grip))
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(Res.string.drawer_cards),
                color = GardenPalette.Mute,
                fontSize = GardenDimens.MinText,
            )
            Text(stringResource(Res.string.drawer_total, state.handSize), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DraggableCard(
    card: HandCard,
    drag: CardDrag,
    onTap: () -> Unit,
    /** 길게 누르면 카드 사전이 열린다. */
    onLongPress: () -> Unit,
    onDrop: (HandCard) -> Unit,
) {
    var coordinates: LayoutCoordinates? by remember { mutableStateOf(null) }
    val currentCard by rememberUpdatedState(card)
    val currentOnDrop by rememberUpdatedState(onDrop)
    val pageLabel = stringResource(Res.string.card_show_page)
    HandCardView(
        card = card,
        modifier = Modifier
            .onGloballyPositioned { coordinates = it }
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(role = Role.Button, onClick = onTap, onLongClickLabel = pageLabel, onLongClick = onLongPress)
            // 손패는 가로로 넘기므로, 세로로 끄는 것만 조립대로 옮기는 손짓으로 본다.
            .pointerInput(card.key) {
                detectVerticalDragGestures(
                    onDragStart = { start ->
                        drag.position = (coordinates?.positionInRoot() ?: Offset.Zero) + start
                        drag.card = currentCard
                    },
                    onDragEnd = {
                        drag.card?.let(currentOnDrop)
                        drag.card = null
                    },
                    onDragCancel = { drag.card = null },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        drag.position = (coordinates?.positionInRoot() ?: Offset.Zero) + change.position
                    },
                )
            }
            .testTag(ProofTags.card(card.key))
            .coachMark(Coach.card(card.name)),
    )
}
