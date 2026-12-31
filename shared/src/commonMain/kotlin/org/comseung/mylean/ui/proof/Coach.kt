package org.comseung.mylean.ui.proof

import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.game.Tidy
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.core.ui.keepWords

/*
 * 짚어 주는 안내: 입문 1~4판을 처음 풀 때 화면을 어둡게 하고 누를 곳만 밝혀 한 걸음씩 알려 준다.
 * 택틱, 가정 같은 낱말도 처음 나오는 걸음의 말풍선에서 함께 푼다.
 *
 * 일부러 작게 만들었다. 걸음은 아래 표가 전부이고, 어디까지 왔는지는 증명 화면의 상태([ProofUiState])만 보고 안다.
 * 판을 고치면 이 표의 그 판 줄만 함께 고친다. 새로 배우는 것(rfl, rw, ←)까지만 손을 잡아 주고,
 * 3판과 4판의 뒷부분은 "나머지는 배운 대로"라고 말하고 물러난다. 5판(보스)부터는 힌트에 맡긴다.
 * 덧셈 보스 뒤의 연습 판(`add.tidy`)도 손으로 쓴 안내가 있다: 「정돈」 장착 화면을 열어 묶음을 끼우고, 돌아와 「정돈」 한 수로 끝낸다.
 * "건너뛰기"는 없다. 지시하는 글 옆에 있으면 무심코 눌러 안내를 통째로 놓친다. 이미 깬 판에서는 안내가 뜨지 않는다(입문 1~4판만은 다시 풀 때도 뜬다).
 */

/**
 * 안내의 한 걸음.
 *
 * @param target 밝힐 곳의 이름([coachMark] 로 붙인 것). 노란 테두리를 친다. null 이면 밝히는 곳 없이 가운데에 말풍선만 뜬다.
 * @param also 함께 밝혀 둘 곳. 말풍선이 말하는 것이 누를 곳 바깥에 있을 때 쓴다(조립대에 올라온 수). 테두리는 치지 않고, 말풍선은 여기도 가리지 않는다.
 * @param literal 이미 만들어진 글. 주면 [text] 대신 이것을 띄운다(카드 설명에서 딴 한 줄처럼 문자열 자원이 아닌 글).
 * @param action 말풍선에 다는 단추. 증명 화면 밖의 일(「정돈」 장착 화면 열기)을 시킬 때 쓴다.
 * @param done 플레이어가 이 걸음의 일을 했는지. null 이면 읽고 넘기는 걸음이라 "다음"을 눌러 넘어간다.
 */
class CoachStep internal constructor(
    val target: String?,
    val text: StringResource?,
    val also: String? = null,
    val literal: String? = null,
    val action: CoachAction? = null,
    val done: ((ProofUiState) -> Boolean)? = null,
)

/** 말풍선의 단추 하나. [id] 는 화면을 가진 쪽([ProofRoute])이 알아듣는 이름이다. */
class CoachAction internal constructor(val id: String, val label: StringResource)

object Coach {
    /** 「정돈」을 쓰는 법을 걸음마다 짚어 주는 연습 판. 덧셈 보스 바로 뒤에 있다. */
    const val TIDY_PRACTICE: StageId = "add.tidy"
    /** 이 월드의 손으로 쓴 안내는 깬 판을 다시 풀 때도 뜬다(입문). 다른 판의 안내는 처음 풀 때만 뜬다. */
    const val ALWAYS_WORLD = "intro"
    /** [CoachAction.id]: 증명 화면 위에 「정돈」 장착 화면을 연다. */
    const val OPEN_TIDY = "open-tidy"
    const val BOARD = "board"
    const val APPLY = "apply"
    const val TRAY = "tray"
    /** `rw` 의 방향 토글에서 거꾸로 쓰는 칸(←). */
    const val REVERSE = "reverse"
    fun tactic(name: String) = "tactic:$name"
    fun card(name: String) = "card:$name"

    private val steps: Map<StageId, List<CoachStep>> = mapOf(
        // a + b = a + b
        "intro.1" to listOf(
            CoachStep(BOARD, Res.string.coach_intro1_goal),
            CoachStep(tactic("rfl"), Res.string.coach_intro1_rfl) { it.draft.tactic == "rfl" || it.log.isNotEmpty() },
            CoachStep(APPLY, Res.string.coach_intro1_apply, also = TRAY) { it.log.isNotEmpty() },
        ),
        // h : a = b ⊢ a + c = b + c
        "intro.2" to listOf(
            CoachStep(BOARD, Res.string.coach_intro2_hyp),
            CoachStep(tactic("rw"), Res.string.coach_intro2_rw) { it.draft.tactic == "rw" || it.log.isNotEmpty() },
            CoachStep(card("h"), Res.string.coach_intro2_card) { (it.draft.tactic == "rw" && it.draft.rules.isNotEmpty()) || it.log.isNotEmpty() },
            CoachStep(APPLY, Res.string.coach_intro2_apply, also = TRAY) { it.log.isNotEmpty() },
            CoachStep(tactic("rfl"), Res.string.coach_intro2_rfl) { it.draft.tactic == "rfl" || it.log.size >= 2 },
            CoachStep(APPLY, Res.string.coach_intro2_finish, also = TRAY) { it.log.size >= 2 },
        ),
        // h1 : a = b, h2 : b = c ⊢ a = c. 첫 바꿔 쓰기까지만 짚고 나머지는 맡긴다.
        "intro.3" to listOf(
            CoachStep(BOARD, Res.string.coach_intro3_two),
            CoachStep(tactic("rw"), Res.string.coach_intro3_rw) { it.draft.tactic == "rw" || it.log.isNotEmpty() },
            CoachStep(card("h1"), Res.string.coach_intro3_card) { (it.draft.tactic == "rw" && it.draft.rules.isNotEmpty()) || it.log.isNotEmpty() },
            CoachStep(APPLY, Res.string.coach_intro3_apply, also = TRAY) { it.log.isNotEmpty() },
            CoachStep(BOARD, Res.string.coach_intro3_rest),
        ),
        // h1 : a = b, h2 : a = c ⊢ b = c. 거꾸로 바꿔 쓰기(←)까지 짚는다.
        "intro.4" to listOf(
            CoachStep(BOARD, Res.string.coach_intro4_why),
            CoachStep(tactic("rw"), Res.string.coach_intro4_rw) { it.draft.tactic == "rw" || it.log.isNotEmpty() },
            CoachStep(card("h1"), Res.string.coach_intro4_card) { (it.draft.tactic == "rw" && it.draft.rules.isNotEmpty()) || it.log.isNotEmpty() },
            CoachStep(REVERSE, Res.string.coach_intro4_reverse, also = TRAY) { (it.draft.tactic == "rw" && it.draft.reverse) || it.log.isNotEmpty() },
            CoachStep(APPLY, Res.string.coach_intro4_apply, also = TRAY) { it.log.isNotEmpty() },
            CoachStep(BOARD, Res.string.coach_intro4_rest),
        ),
        // a + b + (c + d) = d + b + (c + a). 덧셈 보스와 같은 식을 「정돈」 한 수로.
        // 묶음이 이미 끼워져 있으면 둘째 걸음은 지나간다. 장착 화면에서 돌아오면 판이 새 장착으로 다시 열리고, 안내는 셋째 걸음에서 잇는다.
        TIDY_PRACTICE to listOf(
            CoachStep(BOARD, Res.string.coach_addtidy_board),
            CoachStep(null, Res.string.coach_addtidy_equip, action = CoachAction(OPEN_TIDY, Res.string.coach_addtidy_open)) {
                Tidy.bundleReady(it.tidy, Tidy.ADD_BUNDLE) || it.log.isNotEmpty()
            },
            CoachStep(tactic(Tidy.ID), Res.string.coach_addtidy_tidy) { it.draft.tactic == Tidy.ID || it.log.isNotEmpty() },
            CoachStep(APPLY, Res.string.coach_addtidy_apply, also = TRAY) { it.log.isNotEmpty() },
        ),
    )

    fun stepsFor(stage: StageId): List<CoachStep> = steps[stage].orEmpty()

    /**
     * 처음 생긴 택틱 단추를 밝히고 그 카드 설명의 첫 문장을 띄우는 걸음 하나([org.comseung.mylean.core.game.Tips.newTactic]).
     * 택틱을 하나라도 고르거나 수를 두면 물러난다. 막은 누르는 것을 막지 않으므로 다른 단추를 눌러도 된다.
     */
    fun newTactic(button: String, text: String, also: String? = null) =
        CoachStep(tactic(button), null, also = also?.let(::tactic), literal = text) { it.draft.tactic != null || it.log.isNotEmpty() }

    /** 장착 화면을 본 뒤의 첫 판에서 「정돈」 단추를 한 번 밝힌다. */
    fun tidy() = CoachStep(tactic(Tidy.ID), Res.string.coach_tidy) { it.draft.tactic != null || it.log.isNotEmpty() }

    /** 괄호 보기를 알리는 걸음. 읽고 넘긴다. */
    fun brackets() = CoachStep(BOARD, Res.string.coach_brackets)
}

/** 밝힐 곳들의 자리(root 기준). 안내가 없는 판에서는 null 이라 [coachMark] 가 아무 일도 하지 않는다. */
internal val LocalCoachTargets = compositionLocalOf<SnapshotStateMap<String, Rect>?> { null }

/** 이 자리를 안내가 [key] 라는 이름으로 밝힐 수 있게 한다. */
@Composable
internal fun Modifier.coachMark(key: String): Modifier {
    val targets = LocalCoachTargets.current ?: return this
    return this.onGloballyPositioned {
        val bounds = it.boundsInRoot()
        if (targets[key] != bounds) targets[key] = bounds
    }
}

/** 안내의 어두운 막. */
internal val CoachScrim = Color.Black.copy(alpha = 0.6f)

/**
 * 어두운 막과 말풍선. 일을 시키는 걸음에서는 막이 누르는 것을 막지 않는다(밝힌 곳을 그대로 누른다).
 * 읽고 넘기는 걸음에서는 아무 데나 눌러도 다음으로 간다.
 */
@Composable
internal fun CoachOverlay(
    steps: List<CoachStep>,
    state: ProofUiState,
    targets: Map<String, Rect>,
    rootOffset: Offset,
    /** 지금 걸음(0부터). 걸음 수와 같거나 크면 안내가 끝난 것이다. 막이 비켜 있는 동안에도 남도록 화면이 들고 있는다. */
    index: Int,
    onIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 말풍선의 단추([CoachStep.action])를 눌렀다. */
    onAction: (String) -> Unit = {},
) {
    // 이미 한 일의 걸음은 지나간다. 앞 걸음의 일이 풀렸으면(조립대를 비웠다, 되돌리기로 수를 물렀다) 그 걸음으로 돌아간다.
    // 돌아가지 않으면 사라진 적용 단추의 빈자리를 밝히거나, 물러서 달라진 목표를 두고 "똑같아졌어요"라고 말하게 된다.
    // 읽고 넘긴 걸음으로는 돌아가지 않고, 끝난 안내는 다시 시작하지 않는다.
    LaunchedEffect(state, index) {
        if (index >= steps.size) return@LaunchedEffect
        // 수를 둔 판에 다시 들어오면(정원의 "이어 하기") 걸음은 처음부터지만, 첫 걸음의 설명은 이미 지난 일이다.
        // 아직 하지 않은 일을 시키는 걸음에서 잇고, 그런 걸음이 없으면 안내를 끝낸다(3, 4판의 "나머지는 배운 대로"도 다시 말하지 않는다).
        if (index == 0 && state.log.isNotEmpty()) {
            val todo = steps.indexOfFirst { it.done?.invoke(state) == false }
            onIndex(if (todo < 0) steps.size else todo)
            return@LaunchedEffect
        }
        var next = index
        while (next > 0 && steps[next - 1].done?.invoke(state) == false) next--
        while (next < steps.size && steps[next].done?.invoke(state) == true) next++
        if (next != index) onIndex(next)
    }
    if (index >= steps.size) return
    val step = steps[index]
    val density = LocalDensity.current
    val pad = with(density) { 6.dp.toPx() }
    val rectOf = { key: String? -> key?.let { targets[it] }?.takeIf { !it.isEmpty }?.translate(-rootOffset.x, -rootOffset.y)?.inflate(pad) }
    val hole = rectOf(step.target)
    val around = if (hole != null) rectOf(step.also) else null
    // 말풍선이 비켜 설 자리: 밝힌 곳 전부.
    val clear = if (hole != null && around != null) {
        Rect(minOf(hole.left, around.left), minOf(hole.top, around.top), maxOf(hole.right, around.right), maxOf(hole.bottom, around.bottom))
    } else {
        hole
    }
    val advance = { onIndex(index + 1) }

    BoxWithConstraints(modifier = modifier.fillMaxSize().testTag(ProofTags.COACH)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .then(
                    if (step.done == null) {
                        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = advance)
                    } else {
                        Modifier
                    },
                ),
        ) {
            drawRect(CoachScrim)
            if (hole != null) {
                val corner = CornerRadius(12.dp.toPx())
                if (around != null) {
                    drawRoundRect(Color.Black, around.topLeft, Size(around.width, around.height), CornerRadius(18.dp.toPx()), blendMode = BlendMode.Clear)
                }
                drawRoundRect(Color.Black, hole.topLeft, Size(hole.width, hole.height), corner, blendMode = BlendMode.Clear)
                drawRoundRect(GardenPalette.Sun, hole.topLeft, Size(hole.width, hole.height), corner, style = Stroke(2.5.dp.toPx()))
            }
        }
        // 말풍선은 밝힌 곳의 위나 아래, 자리가 넓은 쪽에 둔다. 옆으로는 밝힌 곳의 가운데 쪽으로 붙인다
        // (넓은 창에서 창 가운데에 두면 오른쪽 칸의 단추를 짚으면서 왼쪽의 칠판을 덮는다).
        // 위아래가 모두 좁으면(칠판이 창의 높이를 다 쓰는 나란한 배치) 밝힌 곳의 옆, 넓은 쪽에 세운다.
        val height = constraints.maxHeight.toFloat()
        val width = constraints.maxWidth.toFloat()
        // 말풍선이 설 자리가 낮으면(눕힌 폰의 택틱 줄 위아래 160dp 쯤) 말풍선을 넓혀 줄 수를 줄인다.
        // 좁은 채로 두면 두 문단짜리 글의 둘째 문단("…을 누르세요")이 말풍선 안에서 밀어야 보인다.
        val bubble: @Composable (Boolean) -> Unit = { low ->
            CoachBubble(
                maxWidth = if (low) BubbleLowWidth else BubbleWidth,
                text = step.literal ?: step.text?.let { stringResource(it) }.orEmpty(),
                count = stringResource(Res.string.coach_count, index + 1, steps.size),
                onNext = if (step.done == null) advance else null,
                action = step.action?.let { action -> stringResource(action.label) to { onAction(action.id) } },
            )
        }
        val toDp = { px: Float -> with(density) { px.coerceAtLeast(0f).toDp() } }
        if (clear == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { bubble(false) }
        } else {
            val above = clear.top
            val below = height - clear.bottom
            val before = clear.left
            val after = width - clear.right
            val lean = ((clear.center.x / width) * 2f - 1f).coerceIn(-1f, 1f)
            val low = with(density) { BubbleLowHeight.toPx() }
            val tight = with(density) { maxOf(above, below) < BubbleMinHeight.toPx() && maxOf(before, after) >= BubbleMinWidth.toPx() }
            when {
                tight && after >= before -> Box(
                    modifier = Modifier.fillMaxSize().padding(start = toDp(clear.right)),
                    contentAlignment = Alignment.CenterStart,
                ) { bubble(false) }
                tight -> Box(
                    modifier = Modifier.fillMaxHeight().width(toDp(clear.left)),
                    contentAlignment = Alignment.CenterEnd,
                ) { bubble(false) }
                above > below -> Box(
                    modifier = Modifier.fillMaxWidth().height(toDp(clear.top)),
                    contentAlignment = BiasAlignment(lean, 1f),
                ) { bubble(above < low) }
                else -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = toDp(clear.bottom)),
                    contentAlignment = BiasAlignment(lean, -1f),
                ) { bubble(below < low) }
            }
        }
    }
}

/**
 * 밝힌 곳의 위아래에 남은 높이가 모두 이보다 낮으면 말풍선을 옆에 세운다. 글 두세 줄과 단추 줄의 높이다.
 * 이보다 높지만 글이 다 들어가지 않는 자리(눕힌 폰의 택틱 줄 위 180dp 에 네 줄짜리 글)에서는 옆으로 보내지 않고
 * 말풍선 안에서 글을 민다. 옆은 칠판이라 거기 세우면 글이 말하는 식과 가정을 덮는다.
 */
private val BubbleMinHeight = 150.dp

/** 말풍선의 가장 넓은 폭. */
private val BubbleWidth = 360.dp

/** 말풍선이 설 자리의 높이가 이보다 낮으면 폭을 [BubbleLowWidth] 까지 넓힌다. */
private val BubbleLowHeight = 220.dp
private val BubbleLowWidth = 560.dp

/** 말풍선을 옆에 세우려면 옆에 적어도 이만큼의 폭이 있어야 한다. */
private val BubbleMinWidth = 240.dp

@Composable
private fun CoachBubble(text: String, count: String, onNext: (() -> Unit)?, action: Pair<String, () -> Unit>? = null, maxWidth: Dp = BubbleWidth) {
    val buttons = onNext != null || action != null
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .widthIn(max = maxWidth)
            .clip(RoundedCornerShape(16.dp))
            .background(GardenPalette.Panel)
            // 말풍선을 눌러도 뒤의 화면이 눌리지 않는다.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = if (buttons) 4.dp else 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        // 낱말 가운데에서 줄이 바뀌지 않게 그린다. 읽어 주는 글과 테스트가 보는 글은 원문이다.
        Text(
            text.keepWords(), color = GardenPalette.Ink, fontSize = 16.sp, lineHeight = 24.sp,
            // 자리가 낮으면 글만 줄어들고 그 안에서 밀린다. 걸음 수와 단추 줄은 늘 보인다.
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(end = 8.dp)
                .testTag(ProofTags.COACH_TEXT).clearAndSetSemantics { this.text = AnnotatedString(text) },
        )
        Row(
            modifier = Modifier.padding(top = if (buttons) 0.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(count, color = GardenPalette.Mute, fontSize = GardenDimens.MinText, modifier = Modifier.weight(1f))
            if (action != null) CoachButton(action.first, tag = ProofTags.COACH_ACTION, onClick = action.second)
            if (onNext != null) CoachButton(stringResource(Res.string.coach_next), tag = ProofTags.COACH_NEXT, onClick = onNext)
        }
    }
}

@Composable
private fun CoachButton(text: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = GardenPalette.DeepInk,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
    }
}
