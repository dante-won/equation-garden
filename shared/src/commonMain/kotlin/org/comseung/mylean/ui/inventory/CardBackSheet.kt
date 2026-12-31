package org.comseung.mylean.ui.inventory

import org.comseung.mylean.ui.proof.mathText
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.AnnotatedString
import org.comseung.mylean.platform.BackHandler
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.CardBack
import org.comseung.mylean.core.model.CardExample
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/** 시트 아래쪽 버튼 하나. 증명 화면에서는 "고정하기"/"고정 풀기"다. */
data class SheetAction(val label: String, val onClick: () -> Unit)

/** 시트가 올라오고 내려가는 시간. 증명 화면의 카드 서랍과 같다. */
private const val SHEET_MS = 240

/**
 * 카드 뒷면 시트(카드 사전). 인벤토리에서 카드를 누르거나, 증명 화면에서 카드·택틱을 길게 누르면 아래에서 올라온다.
 *
 * 위에서부터: 이름과 종류, 식, 쉬운 설명, 바꾸기 전과 후의 예시, 내가 쓴 증명(정리 카드), 한 줄 메모.
 * 정리 카드는 "다시 풀기"로 그 스테이지를 다시 연다. 더 짧게 풀면 기록이 바뀌고 별이 오른다.
 * 아직 얻지 못한 카드([CardBack.locked])는 실루엣이라 식과 설명을 가리고 어디서 얻는지만 보인다.
 */
@Composable
fun CardBackSheet(
    back: CardBack,
    onClose: () -> Unit,
    onReplay: (StageId) -> Unit = {},
    modifier: Modifier = Modifier,
    /** "다시 풀기"가 없는 시트의 아래쪽 버튼. */
    action: SheetAction? = null,
    /** 그 아래의 덜 중요한 버튼. 온실의 "지우기"다. */
    secondary: SheetAction? = null,
    /** 식 바로 아래에 끼우는 것. 온실의 카테고리 고르기다. */
    extra: (@Composable () -> Unit)? = null,
) {
    // 아래로 끌면 닫힌다. 손잡이를 끌거나, 내용이 맨 위에 있을 때 내용을 아래로 끌면 시트가 따라 내려가고,
    // 놓을 때 충분히(96dp) 내려갔으면 닫고 아니면 제자리로 돌아간다. 바깥(어두운 곳)을 탭해도 닫힌다.
    val density = LocalDensity.current
    val closeAt = with(density) { 96.dp.toPx() }
    var pulled by remember { mutableFloatStateOf(0f) }
    val currentOnClose by rememberUpdatedState(onClose)
    // 뜰 때 어두운 바깥은 스며들고 시트는 아래에서 올라온다(카드 서랍과 같은 움직임). 바깥을 누르거나, 손잡이를 누르거나,
    // 끌어 내려 닫을 때, 뒤로 가기를 누를 때는 같은 길로 내려간 뒤에 닫힌다. 아래쪽 단추는 부르는 쪽이 시트를 바로 치운다.
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(SHEET_MS, easing = FastOutSlowInEasing)) }
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch {
            shown.animateTo(0f, tween(SHEET_MS, easing = FastOutSlowInEasing))
            currentOnClose()
        }
    }
    // 뒤로 가기는 시트만 내린다. 시트를 띄운 화면(인벤토리 탭)의 뒤로 가기보다 먼저 받는다.
    // 전에는 인벤토리에서 카드 뒷면을 본 채 뒤로 가면 시트를 둔 채 정원 탭으로 넘어갔다.
    BackHandler(onBack = close)
    fun release() {
        if (pulled > closeAt) close() else pulled = 0f
    }
    val pullToClose = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 내려간 시트를 다시 올리는 손짓은 내용보다 시트가 먼저 받는다.
                if (pulled > 0f && available.y < 0f) {
                    val used = maxOf(available.y, -pulled)
                    pulled += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // 내용이 맨 위라서 남은 아래 방향 끌기는 시트를 내린다. 손가락으로 끌 때만(관성은 빼고).
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    pulled += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pulled > 0f) {
                    release()
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    val closeLabel = stringResource(Res.string.back_close)
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shown.value }
                .background(Color(0x66000000))
                .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = close),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(0, pulled.roundToInt()) }
                .graphicsLayer { translationY = (1f - shown.value) * size.height }
                .nestedScroll(pullToClose)
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(GardenPalette.Panel)
                .clickable(enabled = false) {}
                .testTag(InventoryTags.BACK_SHEET),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = GardenDimens.MinTouch)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta -> pulled = (pulled + delta).coerceAtLeast(0f) },
                        onDragStopped = { release() },
                    )
                    .clickable(role = Role.Button, onClick = close)
                    .semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(GardenPalette.Grip))
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(10.dp).height(22.dp).clip(RoundedCornerShape(3.dp)).background(if (back.locked) GardenPalette.Locked else back.card.kind.color()))
                    Text(
                        back.card.name,
                        color = if (back.locked) GardenPalette.Mute else GardenPalette.Ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
                if (back.subtitle.isNotBlank()) {
                    Text(back.subtitle, color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
                }
                if (back.card.statement.isNotBlank()) {
                    Text(
                        mathText(back.card.statement, small = false),
                        color = GardenPalette.Ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                }
                extra?.invoke()
                if (!back.locked && back.about.isNotBlank()) {
                    Text(back.about, color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
                }
                if (!back.locked && !back.example.isEmpty) CardExampleBox(back.example)
                // 함께 쓰는 것: rw 의 ←, nth_rw, at. 가진 것만 온다.
                if (!back.locked && back.companions.isNotEmpty()) {
                    Text(stringResource(Res.string.back_with_title), modifier = Modifier.padding(top = 4.dp), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
                    Column(modifier = Modifier.testTag(InventoryTags.COMPANIONS), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (companion in back.companions) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    companion.name,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GardenPalette.Tactic)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                )
                                Text(companion.about, modifier = Modifier.weight(1f), color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
                back.proofTitle?.let { title ->
                    Text(title, modifier = Modifier.padding(top = 4.dp), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
                    // 증명은 Lean 에 보낸 줄 그대로, 한 줄에 한 수.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF10221A))
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp),
                    ) {
                        for (line in back.script) {
                            Text(line, color = Color(0xFFD9EADF), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = GardenDimens.MinText, lineHeight = 20.sp, maxLines = 1)
                        }
                    }
                }
                back.note?.let { note ->
                    Text(note, color = if (back.stale) GardenPalette.ErrorInk else GardenPalette.InkSoft, fontSize = GardenDimens.MinText)
                }
            }
            val replay = back.replay
            when {
                replay != null -> SheetButton(
                    label = stringResource(if (back.stale) Res.string.back_replay_stale else Res.string.back_replay),
                    background = GardenPalette.Sun,
                    textColor = GardenPalette.OnSun,
                    tag = InventoryTags.REPLAY,
                    onClick = { onReplay(replay) },
                )
                action != null -> SheetButton(
                    label = action.label,
                    background = GardenPalette.Deep,
                    textColor = Color.White,
                    tag = InventoryTags.SHEET_ACTION,
                    onClick = action.onClick,
                )
                secondary == null -> Box(Modifier.height(14.dp))
            }
            if (secondary != null) {
                SheetButton(
                    label = secondary.label,
                    background = GardenPalette.Panel,
                    textColor = GardenPalette.ErrorInk,
                    tag = InventoryTags.SHEET_SECONDARY,
                    onClick = secondary.onClick,
                )
            }
        }
    }
}

@Composable
private fun SheetButton(label: String, background: Color, textColor: Color, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/** 예시: 가정(있으면), 바꾸기 전 목표, 택틱 한 줄, 바뀐 가정(있으면), 바꾼 뒤 목표. 뒤가 비면 그 수로 증명이 끝난다. */
@Composable
fun CardExampleBox(example: CardExample) {
    Text(stringResource(Res.string.example_title), modifier = Modifier.padding(top = 4.dp), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GardenPalette.Ground)
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag(InventoryTags.EXAMPLE),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (example.hyp.isNotBlank()) ExampleLine("h : ", GardenPalette.HypInk, expr = example.hyp)
        // 가정을 둘 받는 수(have 에 올린 le_trans)의 둘째 가정.
        if (example.hyp2.isNotBlank()) ExampleLine("h2 : ", GardenPalette.HypInk, expr = example.hyp2)
        if (example.hyp3.isNotBlank()) ExampleLine("h3 : ", GardenPalette.HypInk, expr = example.hyp3)
        ExampleLine("⊢ ", expr = example.before)
        ExampleLine("↓ ${example.tactic}", GardenPalette.TacticInk, bold = true)
        // 가정을 바꾸는 수(rw … at h, apply … at h, intro)는 수를 둔 뒤의 가정도 보여 준다.
        if (example.hypAfter.isNotBlank()) ExampleLine("${example.hypAfterName} : ", GardenPalette.HypInk, expr = example.hypAfter)
        if (example.after.isBlank()) {
            ExampleLine(stringResource(Res.string.example_done), GardenPalette.LeafInk, bold = true)
        } else {
            // 목표가 여럿으로 갈라지면(induction) " / " 로 이어 온다. 한 줄에 하나씩.
            for (goal in example.after.split(" / ")) ExampleLine("⊢ ", expr = goal)
        }
    }
}

@Composable
private fun ExampleLine(text: String, color: Color = GardenPalette.Ink, bold: Boolean = false, expr: String? = null) {
    // 목표와 가정의 식은 칠판과 같은 표기로 적는다. 택틱 줄은 Lean 에 보내는 글이라 그대로다.
    val math = expr?.let { mathText(it) }
    Text(
        if (math == null) AnnotatedString(text) else buildAnnotatedString { append(text); append(math) },
        color = color,
        fontFamily = FontFamily.Monospace,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        fontSize = 14.sp,
        maxLines = 1,
    )
}
