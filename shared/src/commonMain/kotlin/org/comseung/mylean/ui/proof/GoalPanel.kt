package org.comseung.mylean.ui.proof

import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.withFrameNanos
import org.comseung.mylean.platform.isImeVisible
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import org.comseung.mylean.ui.garden.MOTION_MS
import org.comseung.mylean.ui.garden.rememberReduceMotion
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.ExprText
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.model.SET_TYPE
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.isDeclaredType
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.core.ui.GoalTextSize
import org.comseung.mylean.core.game.UsePreview
import org.comseung.mylean.core.model.expr.ExprPath
import org.comseung.mylean.core.model.expr.Written
import org.comseung.mylean.engine.api.Witness

/**
 * 목표 패널: 진한 초록 한 판에 지금 증명할 식만 크게.
 * 갈라진 목표는 위쪽 탭으로, 끝난 목표는 체크로 남는다. 탭은 한 줄이고 넘치면 가로로 넘기며, 지금 푸는 탭이 보이는 곳으로 따라온다.
 * 아직 남은 다른 목표의 탭을 누르면 그 목표의 식과 가정을 보기만 한다. 수는 언제나 지금 목표(첫 목표)에 둔다.
 * 조립대의 카드가 바꿔 쓸 부분은 노란 바탕으로 표시한다.
 *
 * 자리 고르기(nth_rw)를 배운 뒤 고를 자리가 있으면([ProofUiState.placesPickable]) 식의 자리를 탭하거나
 * 식 아래의 "자리 n" 단추를 눌러 고른다([onPickPlace], 0부터). 고른 자리는 진하게, 나머지는 옅게 칠한다.
 * 같은 식 여러 곳 가운데 한 곳을 고르면 `nth_rw` 가, 카드가 맞는 서로 다른 식 가운데 하나를 고르면
 * 그 식에 맞춰 인자를 채운 `rw [add_comm b c]` 가 된다. 자리가 겹치면(`a + (b + c)` 와 `b + c`) 가장 작은 쪽이 잡힌다.
 *
 * 조립대의 `rw` 가 가정을 향해 있으면([ProofUiState.placesAt]) 자리는 그 가정의 칩에 칠해지고, 식 아래의 자리 단추로 고른다.
 * 가정은 글씨가 작아 식을 직접 탭하게 하지 않는다.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GoalPanel(
    state: ProofUiState,
    modifier: Modifier = Modifier,
    onPickPlace: (Int) -> Unit = {},
    /** `set` 의 버블을 누른다([ProofUiState.setAll] 의 번호). */
    onPickSet: (Int) -> Unit = {},
    /** `set` 의 "더 보기" 버블을 누른다. */
    onSetMore: () -> Unit = {},
    /** 가정 칩을 누른다(가정의 이름). 손패에서 그 가정 카드를 누른 것과 같은 일을 하게 잇는다. 없으면 칩은 눌리지 않는다. */
    onTapHyp: ((String) -> Unit)? = null,
    /**
     * 지금까지 둔 수. 칠판 안, 목표와 가정 아래에 분필 글씨로 적는다.
     * 목록은 칠판에 남은 높이만큼만 차지하고, 넘으면 그 안에서 스크롤해 마지막 수를 보여 준다.
     */
    log: List<String> = emptyList(),
    /** 둔 수를 모두 지운다. 주면 둔 수가 둘 이상일 때 구분선 끝에 "모두 지우기"가 보인다. */
    onClearLog: (() -> Unit)? = null,
) {
    // 탭으로 들여다보는 다른 목표([ProofUiState.goals] 의 번호). 0 이면 지금 푸는 목표다.
    // 수를 두거나 조립대를 건드리면 지금 목표로 돌아온다. 보는 동안에는 칠할 자리도 고를 것도 없다.
    var viewed by remember(state.goals, state.draft) { mutableStateOf(0) }
    val viewing = viewed in 1 until state.goals.size
    val currentViewing by rememberUpdatedState(viewing)
    val goal = if (viewing) state.goals[viewed] else state.goals.firstOrNull()
    val math = LocalMathView.current
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val places = if (state.placesPickable && !viewing) state.places else emptyList()
    // 자리가 가정 안의 것이면(`rw … at h`) 목표가 아니라 그 가정의 칩에 칠하고, 자리 단추의 글자도 그 가정에서 딴다.
    val placesHyp = if (viewing) null else (state.placesAt as? Location.Hyp)?.name
    val onGoal = placesHyp == null
    val goalPlaces = if (onGoal) places else emptyList()
    // 자리는 식 트리 안의 길이다. 글자 범위는 지금 표기로 적은 글에서 찾는다(표기마다 글자 수가 다르다).
    val goalExpr = remember(goal?.target, goal?.tree) { goal?.let { BoardExpr(it.target, it.tree) } }
    val goalWritten = remember(goalExpr, math.pretty, goalPlaces) { goalExpr?.written(math.pretty, goalPlaces) }
    val goalRanges = remember(goalWritten, goalPlaces) { goalPlaces.map { goalWritten?.range(it) } }
    val currentRanges by rememberUpdatedState(goalRanges)
    val currentOnPick by rememberUpdatedState(onPickPlace)
    val currentOnTapHyp by rememberUpdatedState(onTapHyp)
    // 수를 둬서 목표 식이 바뀌면 식이 잠깐 옅어졌다가 돌아온다. 식이 바뀌었다는 것을 눈이 놓치지 않게 한다.
    // 새 식이 그려지는 바로 그 프레임부터 옅어야 한다. 효과(LaunchedEffect)는 한 프레임 뒤에 돌기 때문에,
    // 거기서만 옅게 하면 새 식이 한 프레임 또렷하게 보였다가 옅어져서 깜빡인다. 그래서 아직 따라오지 않은 동안에는
    // 그리는 단계에서 바로 옅게 그린다.
    val reduceMotion = rememberReduceMotion()
    val pulse = remember { Animatable(1f) }
    val target = goal?.target
    var pulsedFor by remember { mutableStateOf(target) }
    val pending = !reduceMotion && target != null && pulsedFor != null && target != pulsedFor
    LaunchedEffect(target) {
        if (pending) pulse.snapTo(GOAL_PULSE_FROM)
        pulsedFor = target
        pulse.animateTo(1f, tween(MOTION_MS + 80))
    }
    // 식을 길게 누르고 있는 동안에는 생략된 괄호를 다 적은 식을 보여 준다. 새로 적은 괄호만 옅다.
    // 그동안에는 글자 자리가 달라지므로 바뀔 자리를 칠하지 않고, 손을 떼면 원래 식으로 돌아간다.
    // 더 적을 괄호가 없거나 식을 믿을 수 없으면 그대로 둔다.
    var held by remember { mutableStateOf(false) }
    val full = remember(goalExpr, math.pretty) { ExprText.bracketed(goalExpr?.takeIf { it.text != FALSE }?.expr, math.pretty) }
    BoardLayout(
        modifier = modifier
            .fillMaxWidth()
            .background(GardenPalette.Deep, RoundedCornerShape(18.dp))
            // 보스 판의 칠판은 테두리가 금색이다. 들어올 때의 이름표가 사라진 뒤에도 보스 판이라는 것이 남는다.
            .then(if (state.stage.kind == StageKind.BOSS) Modifier.border(2.dp, GardenPalette.Sun, RoundedCornerShape(18.dp)) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        corner = { MathToggle() },
        log = {
            if (log.isNotEmpty()) {
                if (onClearLog != null && log.size >= 2) {
                    // 구분선 줄의 높이는 "모두 지우기"가 없을 때와 같다(선 위 12dp, 아래 8dp). 단추는 그 줄보다 키가 커서 위아래로 넘쳐 그린다.
                    // 단추 높이만큼 줄을 키우면 목록의 최소 자리([LogMinHeight])에서 글이 두 줄도 안 남아, 칠판이 좁은 판(덧셈 9, 폭 360dp)에서 마지막 수가 가려졌다.
                    // 아래로 넘친 부분이 목록(스크롤)에 가려 눌리지 않는 일이 없게 줄을 목록 위에 둔다.
                    Row(modifier = Modifier.zIndex(1f).padding(top = 4.dp).fillMaxWidth().height(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(1.dp).background(GardenPalette.DeepChip))
                        ClearLogLink(onClearLog, Modifier.wrapContentHeight(unbounded = true))
                    }
                    MoveLog(log, maxHeight = Dp.Unspecified, onBoard = true)
                } else {
                    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(1.dp).background(GardenPalette.DeepChip))
                    MoveLog(log, modifier = Modifier.padding(top = 8.dp), maxHeight = Dp.Unspecified, onBoard = true)
                }
            }
        },
    ) {
        val total = state.closedGoals + state.goals.size
        if (total > 1) {
            // 탭은 한 줄에 두고 가로로 넘긴다. 줄에 다 들어가지 않으면(폭 360dp 에서 여섯째부터) 뒤의 탭이 눌려 글자가 세로로 쪼개졌다.
            // 끝낸 목표의 탭이 앞에 쌓이므로, 지금 푸는 탭이 늘 보이게 그 자리로 따라간다. 줄은 오른쪽 위 구석의 전환 단추 앞에서 끝난다.
            val tabScroll = rememberScrollState()
            var currentTabX by remember { mutableStateOf(0) }
            LaunchedEffect(state.closedGoals, total, currentTabX) { tabScroll.animateScrollTo(currentTabX) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(bottom = 6.dp, end = if (math.onToggle != null) CornerWidth else 0.dp)
                    .horizontalScroll(tabScroll),
            ) {
                for (i in 0 until total) {
                    val open = i - state.closedGoals
                    GoalTab(
                        number = i + 1,
                        closed = open < 0,
                        current = open == 0,
                        viewed = viewing && open == viewed,
                        // 끝낸 목표는 내용이 남아 있지 않아 누를 수 없다. 지금 목표의 탭을 누르면 보던 것을 접고 돌아온다.
                        onTap = if (open >= 0) ({ viewed = open }) else null,
                        modifier = (if (open == 0) Modifier.onPlaced { currentTabX = it.positionInParent().x.toInt() } else Modifier)
                            .testTag(ProofTags.goalTab(i + 1)),
                    )
                }
            }
        }
        // 다른 목표를 들여다보는 동안에는 그 목표에 수를 둘 수 없다는 것을 식 위에 적는다.
        if (viewing) {
            Text(
                stringResource(Res.string.goal_viewing, state.closedGoals + 1),
                modifier = Modifier.padding(bottom = 2.dp).testTag(ProofTags.GOAL_VIEWING),
                color = GardenPalette.Sun,
                fontSize = GardenDimens.MinText,
                lineHeight = 16.sp,
            )
        }
        // 가정이 있는 판에서만 목표와 가정에 이름표를 단다. "가정을 알고 있을 때 목표를 보인다"는 관계를 처음 하는 사람도 읽게 한다.
        // 가정이 없는 판(덧셈, 곱셈의 대부분)은 지금처럼 식만 둔다.
        val letters = goal?.hyps?.map { it.name }.orEmpty()
        val declared = goal?.hyps?.filter { isDeclaredType(it.type, letters) }.orEmpty()
        val premises = goal?.hyps?.filter { !isDeclaredType(it.type, letters) }.orEmpty()
        if (premises.isNotEmpty()) BoardLabel(Res.string.board_goal_label, Modifier.padding(bottom = 2.dp).testTag(ProofTags.GOAL_LABEL))
        val goalText = when {
            state.loading -> AnnotatedString("…")
            goal == null -> AnnotatedString(stringResource(Res.string.goal_none))
            // ≠ 를 받고 나면 목표가 "거짓"이 된다(함의 숲 10, 11). Lean 의 False 를 우리말과 함께 적는다. 바꿔 쓸 자리는 없다.
            goal.target == FALSE -> AnnotatedString(stringResource(Res.string.goal_false))
            held && full != null -> buildAnnotatedString {
                val shift = appendMath(full)
                for (at in full.added) addStyle(SpanStyle(color = GardenPalette.OnDeep.copy(alpha = 0.5f)), shift + at, shift + at + 1)
            }
            // `set` 으로 고른 식은 목표와 가정에서 그 식이 선 자리를 모두 칠한다.
            state.naming && !viewing -> highlighted(goalWritten ?: Written(goal.target, emptyList()), state.setMarks(Location.Goal), emptyList())
            else -> highlighted(goalWritten ?: Written(goal.target, emptyList()), if (onGoal && !viewing) state.highlights else emptyList(), goalPlaces)
        }
        // 한 줄을 조금 넘는 목표는 글자를 살짝 줄여 한 줄에 담는다. 집합 보스의 `A ∩ (B ∪ C) = A ∩ B ∪ A ∩ C` 는
        // 칠판 폭(1080px, 420dpi)에서 끝의 `∩ C` 만 다음 줄로 넘어가 식이 끊겨 읽혔다. 많이 넘는 식은 그대로 줄을 바꾼다.
        BoxWithConstraints {
            val measurer = rememberTextMeasurer()
            val maxWidth = constraints.maxWidth
            // 아래 Text 는 테마의 글자 모양(LocalTextStyle, 글자 사이 0.5sp)을 이어받는다. 잴 때도 같은 모양으로 재야
            // 재기에는 들어가는데 그리면 넘치는 일이 없다(처음에는 빼고 재서 0.93 배가 골라졌고 보스 목표가 그대로 두 줄이었다).
            val baseStyle = LocalTextStyle.current
            val goalSize = remember(goalText, maxWidth, baseStyle) { fitGoalSize(measurer, goalText, maxWidth, baseStyle) }
            // 전환 단추가 칠판 오른쪽 위 구석에 있다. 목표 위에 탭이나 이름표가 없고 목표의 첫 줄이 단추 자리까지 닿으면
            // 목표를 단추 아래로 내린다. 짧은 목표는 그대로 단추 옆에 선다.
            val cornerWidth = with(LocalDensity.current) { CornerWidth.roundToPx() }
            val underCorner = math.onToggle != null && total <= 1 && premises.isEmpty() &&
                remember(goalText, maxWidth, baseStyle, goalSize, cornerWidth) { reachesCorner(measurer, goalText, maxWidth - cornerWidth, baseStyle, goalSize) }
            Text(
                text = goalText,
                onTextLayout = { layout = it },
                modifier = Modifier
                    .padding(top = if (underCorner) CornerDrop else 0.dp)
                    .graphicsLayer { alpha = if (pending) GOAL_PULSE_FROM else pulse.value }
                    .heightIn(min = 58.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { held = true },
                            onPress = {
                                tryAwaitRelease()
                                held = false
                            },
                        ) { position ->
                            val shown = layout ?: return@detectTapGestures
                            // 누른 글자. 가장 가까운 글자 사이(커서 자리)가 아니라 손가락 밑의 글자를 찾는다.
                            // 붙여 적은 곱(ab)처럼 고를 자리가 글자 하나씩 맞닿아 있어도 누른 쪽이 잡힌다.
                            val near = shown.getOffsetForPosition(position)
                            val length = shown.layoutInput.text.length
                            val offset = listOf(near, near - 1).firstOrNull { it in 0 until length && shown.getBoundingBox(it).contains(position) } ?: near
                            // 겹친 자리 가운데 누른 글자를 감싸는 가장 작은 식. `+` 를 누르면 그 `+` 의 식이 잡힌다.
                            val ranges = currentRanges
                            val index = ranges.indices.filter { ranges[it]?.contains(offset) == true }
                                .minByOrNull { ranges[it]!!.let { r -> r.last - r.first } }
                            if (index != null) currentOnPick(index)
                        }
                    }
                    .testTag(ProofTags.GOAL),
                color = GardenPalette.OnDeep,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = goalSize,
                lineHeight = goalSize * 1.35f,
            )
        }
        // `use` 를 고른 동안: 엔진이 준 빈칸 식. 값이 완성되면 엔진이 답한 "적용하면 바뀔 목표"를 흐리게 보여 준다.
        // 맞는지 틀리는지는 말하지 않는다. 틀린 값은 풀 수 없는 식으로 보일 뿐이다.
        val witness = state.witness
        if (state.using && witness != null && !viewing) {
            WitnessLine(witness, state.usePreview)
        }
        // 자리가 들어 있는 식: 목표, 또는 `at h` 로 고른 가정.
        val subject = when {
            goal == null -> null
            onGoal -> goalExpr
            else -> goal.hyps.firstOrNull { it.name == placesHyp }?.let { BoardExpr(it.type, it.tree) }
        }
        if (places.isNotEmpty() && subject != null && places.all { subject.part(it, pretty = false) != null }) {
            // 글자를 정확히 누르기 어려운 손가락과 화면 낭독기를 위해 자리마다 단추도 둔다.
            // 목표가 길면 자리 단추가 스크롤 아래에 숨는다(삼성 덧셈 9 에서 12px 만 보였다). 단추가 새로 생기면 보이는 곳으로 끌어온다.
            // 서랍에서 검색해 고르면 키보드가 내려가고 서랍이 접히면서 위쪽 스크롤 영역이 한 번 더 줄어든다(삼성 덧셈 9, 14절).
            // 그래서 키보드와 서랍이 바뀔 때도 다시 부르고, 배치가 끝난 다음 프레임에 부른다.
            val placesInView = remember { BringIntoViewRequester() }
            val imeVisible = WindowInsets.isImeVisible
            val drawerOpen = state.drawer != null
            // 자리를 고르면 조립대의 줄이 길어져 두 줄이 되기도 한다(`mul_comm (abs (x - a)) (abs (x - a))`). 그만큼 칠판이 줄어
            // 단추가 다시 가려지므로, 조립대의 글이 바뀔 때도 끌어온다. 가려진 채로는 고른 자리를 풀 수도 바꿀 수도 없다.
            LaunchedEffect(places, imeVisible, drawerOpen, state.input) {
                withFrameNanos { }
                withFrameNanos { }
                placesInView.bringIntoView()
            }
            val buttons: @Composable () -> Unit = {
                places.forEachIndexed { i, path ->
                    val on = state.pickedPlace == i
                    val shape = RoundedCornerShape(50)
                    // 단추의 글도 칠판과 같은 표기로 적는다.
                    val part = subject.part(path, math.pretty) ?: return@forEachIndexed
                    val label = stringResource(Res.string.goal_place, i + 1, part.text)
                    val at = label.lastIndexOf(part.text).coerceAtLeast(0)
                    Text(
                        buildAnnotatedString {
                            append(label.substring(0, at))
                            appendMath(part, small = true)
                            append(label.substring(at + part.text.length))
                        },
                        modifier = Modifier
                            .background(if (on) GardenPalette.Sun else Color.Transparent, shape)
                            .border(1.dp, GardenPalette.Sun, shape)
                            .clickable(role = Role.Button) { onPickPlace(i) }
                            .semantics { selected = on }
                            .heightIn(min = GardenDimens.MinTouch)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                            .testTag(ProofTags.place(i)),
                        color = if (on) GardenPalette.OnSun else GardenPalette.OnDeep,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
            if (onGoal) {
                // 한 줄로 두고 가로로 넘긴다. 줄을 넘기면(FlowRow) 덧셈 9 의 여섯 단추가 여러 줄이 되어, 위쪽 스크롤 영역이 좁은 폰에서
                // 다 보이게 맞출 수 없었다(15.1: 자리 4·5 는 위 테두리만 보임). 한 줄이면 늘 한 번에 보이고, 식의 자리를 직접 탭해도 된다.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .bringIntoViewRequester(placesInView)
                        .horizontalScroll(rememberScrollState()),
                ) { buttons() }
            } else {
                // 가정의 자리는 식을 직접 탭할 수 없어 단추가 유일한 길이다. 가로로 넘기면 화면 밖 단추가 있는 줄 모른다
                // (소거 6: 풀이에 필요한 넷째 단추가 오른쪽 끝에서 잘렸다). 그래서 여기서는 줄을 넘겨 모두 보이게 한다.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp).bringIntoViewRequester(placesInView),
                ) { buttons() }
            }
        }
        if (state.naming && !viewing && goal != null && state.setAll.isNotEmpty()) {
            // `set` 을 고른 동안: 이름을 붙일 수 있는 식의 버블. 무엇이 그런 식이고 어느 것을 먼저 보일지는 엔진이 정했다.
            // 두 번 넘게 나오는 큰 덩어리가 먼저 보이고, 나머지는 "더 보기" 뒤에 있다. 줄을 넘겨 모두 보이게 한다.
            val setInView = remember { BringIntoViewRequester() }
            LaunchedEffect(state.setChoices.size) {
                withFrameNanos { }
                withFrameNanos { }
                setInView.bringIntoView()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 6.dp).bringIntoViewRequester(setInView),
            ) {
                val shape = RoundedCornerShape(50)
                val picked = state.setPicked
                state.setAll.forEachIndexed { i, choice ->
                    if (choice !in state.setChoices) return@forEachIndexed
                    val on = picked == choice
                    Text(
                        mathText(choice.str, small = true),
                        modifier = Modifier
                            .background(if (on) GardenPalette.Sun else Color.Transparent, shape)
                            .border(1.dp, GardenPalette.Sun, shape)
                            .clickable(role = Role.Button) { onPickSet(i) }
                            .semantics { selected = on }
                            .heightIn(min = GardenDimens.MinTouch)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                            .testTag(ProofTags.setChoice(i)),
                        color = if (on) GardenPalette.OnSun else GardenPalette.OnDeep,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
                if (state.setHidden > 0 || state.setMore && state.setAll.any { it.top }) {
                    Text(
                        if (state.setMore) stringResource(Res.string.goal_set_less) else stringResource(Res.string.goal_set_more, state.setHidden),
                        modifier = Modifier
                            .border(1.dp, GardenPalette.OnDeepMute, shape)
                            .clickable(role = Role.Button) { onSetMore() }
                            .heightIn(min = GardenDimens.MinTouch)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                            .testTag(ProofTags.SET_MORE),
                        color = GardenPalette.OnDeepMute,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
        if (goal != null && goal.hyps.isNotEmpty()) {
            // 칩 줄에는 가정만 둔다. 글자의 선언(`a : 자연수`)은 칩이 아니라 아래의 옅은 한 줄로 접어,
            // 가정이 변수 사이에 같은 무게로 섞여 "주어진 사실"이라는 것이 묻히지 않게 한다.
            if (premises.isNotEmpty()) {
                BoardLabel(Res.string.board_hyps_label, Modifier.padding(top = 10.dp).testTag(ProofTags.HYPS_LABEL))
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (hyp in premises) {
                        val marked = hyp.name == placesHyp
                        val prefix = "${hyp.name} : "
                        // `set` 으로 고른 식이 이 가정 안에 선 자리.
                        val named = if (state.naming && !viewing) state.setMarks(Location.Hyp(hyp.name)) else emptyList()
                        Text(
                            when (hyp.type) {
                                FALSE -> AnnotatedString(prefix + stringResource(Res.string.goal_false))
                                // 조립대의 `rw … at h` 가 바꿀 자리와 고를 수 있는 자리를 그 가정의 식에 칠한다. 고르는 것은 위의 자리 단추로 한다.
                                else -> highlighted(
                                    BoardExpr(hyp.type, hyp.tree).written(math.pretty, if (marked) places else emptyList()),
                                    if (state.naming) named else if (marked) state.highlights else emptyList(),
                                    if (marked) places else emptyList(),
                                    prefix,
                                    small = true,
                                )
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GardenPalette.DeepChip)
                                // 가정 칩의 왼쪽 노란 띠: 칠판에서 "알고 있는 것"을 한눈에 찾게 한다.
                                .drawBehind { drawRect(GardenPalette.Sun, size = Size(HYP_BAR.toPx(), size.height)) }
                                // 칩의 크기와 모양은 그대로 두고 누르기만 받는다. 주된 길은 손패의 가정 카드이고 이쪽은 지름길이라,
                                // 단추로 알리지 않는다(`clickable` 이면 44dp 터치 영역 기준에 걸려 칩을 키워야 한다).
                                .pointerInput(hyp.name) { detectTapGestures { if (!currentViewing) currentOnTapHyp?.invoke(hyp.name) } }
                                .padding(start = 9.dp + HYP_BAR, end = 9.dp, top = 4.dp, bottom = 4.dp)
                                .testTag(ProofTags.hyp(hyp.name)),
                            color = GardenPalette.OnDeep,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = GardenDimens.MinText,
                        )
                    }
                }
            }
            if (declared.isNotEmpty()) {
                // 같은 종류의 글자는 묶어 적는다: `a b c : 자연수`. 종류가 여럿이면(`P Q : 명제`, `a : 자연수`) 띄워서 잇는다.
                val kinds = declared.groupBy { it.type }.map { (type, list) ->
                    val kind = when (type) {
                        "MyNat" -> stringResource(Res.string.goal_natural)
                        "G" -> stringResource(Res.string.goal_group_element)
                        "R" -> stringResource(Res.string.goal_ring_element)
                        "Prop" -> stringResource(Res.string.goal_proposition)
                        "U" -> stringResource(Res.string.goal_set_element)
                        "V" -> stringResource(Res.string.goal_vector)
                        "Ev" -> stringResource(Res.string.goal_event)
                        SET_TYPE -> stringResource(Res.string.goal_set)
                        else -> type
                    }
                    list.joinToString(" ") { it.name } + " : " + kind
                }
                Text(
                    kinds.joinToString("    "),
                    modifier = Modifier.padding(top = 8.dp).testTag(ProofTags.DECLARED),
                    color = GardenPalette.OnDeepMute,
                    fontFamily = FontFamily.Monospace,
                    fontSize = GardenDimens.MinText,
                )
            }
        }
    }
}

/** 칠판 안의 작은 이름표("보일 것", "알고 있는 것"). 식보다 앞에 나서지 않게 옅은 색으로 적는다. */
@Composable
private fun BoardLabel(text: StringResource, modifier: Modifier = Modifier) {
    Text(
        stringResource(text),
        modifier = modifier,
        color = GardenPalette.OnDeepMute,
        fontSize = GardenDimens.MinText,
        lineHeight = 16.sp,
    )
}

/** 가정 칩 왼쪽 띠의 굵기. */
private val HYP_BAR = 3.dp

/**
 * 목표 아래 한 덩어리: 수를 묻는 식. [preview] 가 없으면 빈칸 `☐` 이 노랗게 보이는 식을,
 * 있으면 그 값을 넣은 뒤의 목표를 흐리게 적는다. 둘 다 엔진이 준 그대로고, 칠판과 같은 표기로 적는다.
 */
@Composable
private fun WitnessLine(witness: Witness, preview: UsePreview?) {
    val blank = witness.blank
    val pretty = LocalMathView.current.pretty
    val written = remember(witness, preview, pretty) {
        (if (preview != null) BoardExpr(preview.target, preview.tree) else BoardExpr(witness.body, witness.tree)).written(pretty)
    }
    Column(
        modifier = Modifier
            .padding(top = 6.dp)
            .fillMaxWidth()
            .border(1.dp, GardenPalette.Sun.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            if (preview == null) stringResource(Res.string.goal_use_blank, blank) else stringResource(Res.string.goal_use_preview),
            modifier = Modifier.testTag(ProofTags.WITNESS_LABEL),
            color = GardenPalette.Sun,
            fontSize = GardenDimens.MinText,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = buildAnnotatedString {
                val shift = appendMath(written)
                var at = if (preview == null) written.text.indexOf(blank) else -1
                while (blank.isNotEmpty() && at >= 0) {
                    addStyle(SpanStyle(color = GardenPalette.OnSun, background = GardenPalette.Sun), shift + at, shift + at + blank.length)
                    at = written.text.indexOf(blank, at + blank.length)
                }
            },
            modifier = Modifier.padding(top = 2.dp).testTag(ProofTags.WITNESS),
            color = if (preview != null) GardenPalette.OnDeep.copy(alpha = 0.72f) else GardenPalette.OnDeep,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 25.sp,
        )
    }
}

/**
 * 칠판 안쪽 배치: 위에 목표와 가정([content]), 아래에 둔 수 목록([log]).
 *
 * 칠판은 화면의 남는 자리를 채우는데(받은 최소 높이), 목록은 그 가운데 [content] 가 쓰고 남은 높이까지만 차지한다.
 * 그래서 수가 늘어도 칠판 전체가 길어져 바깥으로 스크롤되지 않고, 목록 안에서만 넘어가 마지막 수가 늘 보인다
 * (삼성 덧셈 7 에서 8수째가 칠판 스크롤 아래로 내려가 있었다, FEEDBACK1 8.2).
 * 남은 높이가 [LogMinHeight] 보다 작으면(큰 글꼴, 키보드) 목록은 그만큼은 쓰고 칠판 전체가 스크롤된다.
 * 측정 단계에서만 정하므로 상태를 거치지 않는다.
 */
@Composable
private fun BoardLayout(
    modifier: Modifier,
    /** 오른쪽 위 구석에 얹는 것(표기 전환 단추). 자리를 따로 차지하지 않는다. 긴 목표가 그 밑으로 들어가지 않게 하는 것은 [content] 쪽이 한다. */
    corner: @Composable () -> Unit,
    log: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Layout(
        content = {
            Column(content = content)
            Column(content = log)
            Box { corner() }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val top = measurables[0].measure(loose)
        val room = maxOf(constraints.minHeight - top.height, LogMinHeight.roundToPx())
        val bottom = measurables[1].measure(loose.copy(maxHeight = room))
        val chip = measurables[2].measure(loose.copy(minWidth = 0))
        val width = maxOf(top.width, bottom.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (top.height + bottom.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        // 단추는 칠판의 안쪽 여백으로 조금 나가 구석에 붙는다. 칠판이 스크롤돼도 맨 위에서는 늘 보인다
        // (오른쪽 아래에 있을 때는 내용이 긴 판에서 스크롤 아래에 가려 있었다).
        val out = CornerOut.roundToPx()
        layout(width, height) {
            top.place(0, 0)
            bottom.place(0, top.height)
            chip.place(width - chip.width + out, -out)
        }
    }
}

/** 표기 전환 단추가 칠판의 안쪽 여백으로 나가는 만큼. */
private val CornerOut = 8.dp

/** 목표의 첫 줄이 이 폭 안으로 들어오면 단추와 겹친다(단추의 누르는 폭 48dp 에서 [CornerOut] 을 뺀 것에 틈 4dp). */
private val CornerWidth = 44.dp

/** 단추와 겹치는 목표를 내리는 높이. 단추의 누르는 자리(위에서 24dp)가 목표 글자에 닿지 않는다. */
private val CornerDrop = 20.dp

/** [text] 의 첫 줄이 [free] 폭을 넘는지: 넘으면 오른쪽 위 구석의 단추 밑으로 들어간다. */
private fun reachesCorner(measurer: TextMeasurer, text: AnnotatedString, free: Int, base: TextStyle, size: TextUnit): Boolean {
    if (text.isEmpty()) return false
    val result = measurer.measure(
        text,
        style = base.merge(TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.35f)),
        constraints = Constraints(maxWidth = free.coerceAtLeast(0)),
    )
    return result.lineCount > 1
}

/**
 * "모두 지우기". 잘못 눌러 수를 다 잃지 않게 두 번 눌러야 지워진다.
 * 한 번 누르면 글이 바뀌고, 3초 안에 다시 누르지 않으면 원래대로 돌아간다.
 */
@Composable
private fun ClearLogLink(onClear: () -> Unit, modifier: Modifier = Modifier) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed) {
            delay(3000)
            armed = false
        }
    }
    Text(
        stringResource(if (armed) Res.string.log_clear_confirm else Res.string.log_clear),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) {
                if (armed) {
                    armed = false
                    onClear()
                } else {
                    armed = true
                }
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(ProofTags.CLEAR_LOG),
        color = if (armed) GardenPalette.Sun else GardenPalette.OnDeepMute,
        fontSize = GardenDimens.MinText,
    )
}

/** 목표를 한 줄에 담으려고 줄여 보는 비율. 이보다 더 줄이면 칠판의 다른 식보다 눈에 띄게 작아진다. */
private val GoalFitSteps = listOf(1f, 0.93f, 0.86f)

/** [text] 가 [maxWidth] 안에 한 줄로 들어가는 가장 큰 글자 크기. 줄여도 안 들어가면 원래 크기로 두고 줄을 바꾼다. */
private fun fitGoalSize(measurer: TextMeasurer, text: AnnotatedString, maxWidth: Int, base: TextStyle): TextUnit {
    if (maxWidth == Constraints.Infinity || text.isEmpty()) return GoalTextSize
    for (step in GoalFitSteps) {
        val size = GoalTextSize * step
        val result = measurer.measure(
            text,
            style = base.merge(TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.35f)),
            constraints = Constraints(maxWidth = maxWidth),
        )
        if (result.lineCount <= 1) return size
    }
    return GoalTextSize
}

/** 목표 식이 바뀔 때 옅어지는 정도. 더 낮추면(0.3) 수를 둘 때마다 식이 꺼졌다 켜지는 것처럼 보였다. */
private const val GOAL_PULSE_FROM = 0.45f

/** 둔 수 목록이 늘 쓸 수 있는 높이: 구분선과 여백 21dp + 글 세 줄 남짓 64dp. */
private val LogMinHeight = 85.dp

@Composable
private fun GoalTab(
    number: Int,
    closed: Boolean,
    current: Boolean,
    /** 지금 칠판에 들여다보고 있는 다른 목표인지. 테두리와 글자가 노랗다. */
    viewed: Boolean,
    onTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val currentOnTap by rememberUpdatedState(onTap)
    Text(
        stringResource(if (closed) Res.string.goal_tab_closed else Res.string.goal_tab, number),
        // 한 줄에 다 못 들어가도 글자를 쪼개지 않는다. 넘치는 탭은 줄을 가로로 넘겨서 본다.
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(shape)
            .background(if (current) GardenPalette.OnDeep else Color.Transparent, shape)
            .border(1.dp, if (current) GardenPalette.OnDeep else if (viewed) GardenPalette.Sun else Color(0xFF3D6650), shape)
            // 가정 칩처럼 크기는 그대로 두고 누르기만 받는다(`clickable` 이면 44dp 터치 영역 기준에 걸려 탭 줄이 두 배로 높아진다).
            .pointerInput(Unit) { detectTapGestures { currentOnTap?.invoke() } }
            .semantics { selected = viewed || current && !closed }
            .padding(horizontal = 8.dp, vertical = 1.dp),
        color = if (current) GardenPalette.Deep else if (viewed) GardenPalette.Sun else GardenPalette.OnDeepMute,
        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
        fontSize = GardenDimens.MinText,
    )
}

/** [ranges] 는 바뀔 자리(진하게), [places] 는 고를 수 있는 자리 전부(고르지 않은 곳은 옅게). */
/** Lean 이 "말이 안 되는 것"을 적는 이름. 화면에는 [Res.string.goal_false] 로 적는다. */
private const val FALSE = "False"

private fun highlighted(
    written: Written,
    ranges: List<ExprPath>,
    places: List<ExprPath>,
    /** 식 앞에 붙여 적는 글자(가정의 `h : `). 자리는 식 안의 것이라 이만큼 밀어서 칠한다. */
    prefix: String = "",
    /** 가정 칩처럼 글자가 가장 작은 곳인지. 지수를 더 줄이지 않는다. */
    small: Boolean = false,
): AnnotatedString = buildAnnotatedString {
    append(prefix)
    // 자리는 식 트리 안의 길이고, 글자 범위는 지금 적은 글에서 찾는다. 줄바꿈 손질은 글자 수를 바꾸지 않는다.
    val shift = appendMath(written, small)
    for (p in places) {
        val r = written.range(p) ?: continue
        if (p !in ranges) addStyle(SpanStyle(background = GardenPalette.Sun.copy(alpha = 0.18f)), shift + r.first, shift + r.last + 1)
    }
    for (p in ranges) {
        val r = written.range(p) ?: continue
        addStyle(SpanStyle(background = GardenPalette.Sun.copy(alpha = 0.45f)), shift + r.first, shift + r.last + 1)
    }
}

/**
 * 지금까지 둔 수. 한 줄에 한 수, Lean 에 보낸 문자열 그대로. [maxHeight] 를 넘으면 안에서 스크롤하고 마지막 수를 보여 준다.
 * [onBoard] 이면 칠판(진한 초록) 위에 적는 색이다.
 */
@Composable
fun MoveLog(log: List<String>, modifier: Modifier = Modifier, maxHeight: Dp = 64.dp, onBoard: Boolean = false) {
    if (log.isEmpty()) return
    val scroll = rememberScrollState()
    // 수가 늘거나 쓸 수 있는 높이가 줄면(키보드) 스크롤할 길이가 바뀐다. 그때마다 맨 아래로 내려 마지막 수를 보여 준다.
    // 길이는 배치가 끝나야 정해지므로 수의 개수가 아니라 길이를 지켜본다.
    LaunchedEffect(scroll) { snapshotFlow { scroll.maxValue }.collect { scroll.scrollTo(it) } }
    Column(modifier = modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(scroll)) {
        log.forEachIndexed { i, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${i + 1}",
                    color = if (onBoard) GardenPalette.OnDeepMute else GardenPalette.Faint,
                    fontFamily = FontFamily.Monospace,
                    fontSize = GardenDimens.MinText,
                )
                Text(
                    line,
                    color = if (onBoard) GardenPalette.OnDeep else GardenPalette.Mute,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = GardenDimens.MinText,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}

/** 화면 테스트가 부품을 찾는 이름표. */
object ProofTags {
    const val GOAL = "proof-goal"
    /** 제한 모드의 이름표와 "3 / 8수". 위쪽 줄의 판 이름 아래에 있다. */
    const val RESTRICTED = "proof-restricted"
    const val RESTRICTED_COUNT = "proof-restricted-count"
    const val TRAY = "proof-tray"
    /** 가로로 넓은 창에서 칠판 옆에 서는 칸(조립대, 메시지, 택틱 줄, 손패). 세로로 긴 창에는 없다. */
    const val SIDE = "proof-side"
    const val SLOT = "proof-slot"
    const val APPLY = "proof-apply"
    const val MESSAGE = "proof-message"
    const val INPUT = "proof-input"
    const val RUN = "proof-run"
    const val HAND = "proof-hand"
    const val CLEAR = "proof-clear"
    const val CLEAR_LOG = "proof-clear-log"
    /** 온실에서 내 정리를 다 증명했을 때의 화면과 그 단추. */
    const val CUSTOM_CLEAR = "proof-custom-clear"
    const val CUSTOM_CLEAR_BACK = "proof-custom-clear-back"
    /** 짚어 주는 안내(입문 1, 2판)의 막, 말풍선 글, 단추. */
    const val COACH = "proof-coach"
    const val COACH_TEXT = "proof-coach-text"
    const val COACH_NEXT = "proof-coach-next"
    /** 말풍선에 달린 일 단추(「정돈」 열기). */
    const val COACH_ACTION = "proof-coach-action"
    const val NEW_CARD = "proof-new-card"
    const val DRAWER_HANDLE = "proof-drawer-handle"
    const val DRAWER = "proof-drawer"
    const val DRAWER_SEARCH = "proof-drawer-search"
    /** 펼친 서랍 맨 위의 손잡이(누르거나 아래로 끌면 접힌다). */
    const val DRAWER_GRIP = "proof-drawer-grip"
    /** 입력줄을 펴고 접는 떠 있는 버튼. */
    const val TYPE_TOGGLE = "proof-type-toggle"
    /** "택틱" 줄 머리의 손패 작게 보기 단추. */
    const val HAND_COMPACT = "proof-hand-compact"
    const val MATH_VIEW = "proof-math-view"
    /** 조립대를 비우는 × 버튼. */
    const val TRAY_CLEAR = "proof-tray-clear"
    /** 한 수 되돌리기(조립대의 적용 단추 왼쪽, 입력줄이 펴져 있으면 실행 단추 왼쪽). */
    const val UNDO = "proof-undo"
    /** 위쪽 줄의 힌트 단추와 그 아래의 힌트 띠. */
    const val HINT = "proof-hint"
    const val HINT_STRIP = "proof-hint-strip"
    const val HINT_TEXT = "proof-hint-text"
    const val HINT_CLOSE = "proof-hint-close"
    /** 보스 판에 들어갈 때 잠깐 뜨는 이름표. */
    const val BOSS_BANNER = "proof-boss-banner"
    const val WORLD_BANNER = "proof-world-banner"
    fun drawerCard(key: String) = "proof-drawer-card-$key"
    fun drawerGroup(id: String) = "proof-drawer-group-$id"
    fun drawerFilter(id: String) = "proof-drawer-filter-$id"
    fun tactic(name: String) = "proof-tactic-$name"
    fun tacticNote(name: String) = "proof-tactic-note-$name"
    const val TACTIC_LIST = "proof-tactic-list"
    const val TACTIC_LIST_DIALOG = "proof-tactic-list-dialog"
    fun tacticInList(name: String) = "proof-tactic-list-$name"
    fun card(key: String) = "proof-card-$key"
    fun tab(id: String) = "proof-tab-$id"
    fun place(index: Int) = "proof-place-$index"
    /** 갈라진 목표의 탭(1부터)과, 다른 목표를 들여다보는 동안 식 위에 뜨는 한 줄. */
    fun goalTab(number: Int) = "proof-goal-tab-$number"
    const val GOAL_VIEWING = "proof-goal-viewing"

    /** `set` 의 버블([ProofUiState.setAll] 의 번호)과 "더 보기", 조립대의 슬롯과 미리보기 줄. */
    fun setChoice(index: Int) = "proof-set-choice-$index"
    const val SET_MORE = "proof-set-more"
    const val SET_SLOT = "proof-set-slot"
    const val SET_PREVIEW = "proof-set-preview"
    /** 칠판의 가정 칩 하나. */
    fun hyp(name: String) = "proof-hyp-$name"
    /** 칠판의 이름표 "보일 것", "알고 있는 것"과 글자 선언 한 줄(`a b : 자연수`). */
    const val GOAL_LABEL = "proof-goal-label"
    const val HYPS_LABEL = "proof-hyps-label"
    const val DECLARED = "proof-declared"
    /** `use` 를 고른 동안 목표 아래에 보이는 빈칸 식(값이 완성되면 미리보기). */
    const val WITNESS = "proof-witness"
    /** 위 식의 머리말: 빈칸을 채우라는 말 또는 "적용하면". */
    const val WITNESS_LABEL = "proof-witness-label"
    /** `use` 의 값 슬롯. */
    const val USE_VALUE = "proof-use-value"
    const val USE_BACK = "proof-use-back"

    /** `have` 조립대의 카드 자리, 가정 칸, 수 칸, 미리보기 줄. */
    const val HAVE_CARD = "proof-have-card"
    const val HAVE_SHAPE = "proof-have-shape"
    const val HAVE_PREVIEW = "proof-have-preview"
    fun haveHyp(index: Int) = "proof-have-hyp-$index"
    fun haveNum(index: Int) = "proof-have-num-$index"
    /** 재료 칩과 연산 칩. [text] 는 칩에 적힌 글자(`d`, `0`, `+`, `succ`). */
    fun useChip(text: String) = "proof-use-chip-$text"
    const val CARD_PAGE = "proof-card-page"
    const val INTRO = "proof-intro"
    const val REVIEW = "proof-review"
    const val INTRO_OK = "proof-intro-ok"
}
