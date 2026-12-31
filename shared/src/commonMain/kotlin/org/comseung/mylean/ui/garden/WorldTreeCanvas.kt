package org.comseung.mylean.ui.garden

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.LanternState
import org.comseung.mylean.core.game.garden.Orb
import org.comseung.mylean.core.game.garden.Scenery
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.TreeLayout
import org.comseung.mylean.core.game.garden.WorldLantern
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.ui.GardenDimens
import kotlin.math.roundToInt

/** 등불의 반지름(그림 좌표). */
private const val LANTERN = 22f
/** 맨 위 등불(우듬지)의 빛무리까지 보이려면 그림의 이 높이부터는 화면에 들어와야 한다. */
private const val KEEP_ABOVE = 6f
/** 그림 좌표 1 의 최소 크기. 이보다 작아지면 13sp 이름표끼리 겹친다. */
private val MIN_SCALE = 0.85.dp
/**
 * 등불 밑 둘째 줄(잠긴 까닭, 진행)의 가장 넓은 폭(그림 좌표). 번역되어 이보다 길어진 글("After Multiplication")은
 * 옆 등불을 덮으므로 낱말 사이에서 두 줄로 나눈다. 한국어 글은 가장 긴 것("곱셈+부등식")도 이보다 짧아 한 줄 그대로다.
 */
private const val CAPTION_WIDTH = 90f

/** 둘째 줄을 나눌 자리(그 자리의 빈칸은 버린다). 나누지 않으면 null. 두 줄 가운데 긴 쪽이 가장 짧아지는 자리를 고른다. */
private fun captionBreak(text: String, limitPx: Float, width: (String) -> Int): Int? {
    if (width(text) <= limitPx) return null
    return text.indices.filter { text[it] == ' ' }.minByOrNull { maxOf(width(text.substring(0, it)), width(text.substring(it + 1))) }
}

/**
 * 등불 나무. [sky] 의 시각에 맞는 하늘 아래에 월드 등불, 꽃, 온실을 그린다.
 *
 * 그림은 Canvas 한 장이고, 등불과 온실 위에는 보이지 않는 누름 자리를 따로 얹어서
 * 44dp 이상의 터치 영역과 화면 낭독기용 이름을 준다.
 *
 * @param seconds 깜빡임에 쓰는 흐르는 시간. 값이 null 이면 아무것도 움직이지 않는다.
 * @param topInset 위쪽 막대가 그림을 덮는 높이. 맨 위 등불이 그 아래로 숨지 않게 한다.
 */
@Composable
fun WorldTreeCanvas(
    tree: GardenTree,
    sky: Sky,
    seconds: State<Float?>,
    selected: WorldId?,
    onSelectWorld: (WorldId) -> Unit,
    onOpenGreenhouse: () -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    flare: LanternFlare? = null,
) {
    val measurer = rememberTextMeasurer()
    val greenhouseName = stringResource(Res.string.tree_greenhouse)
    val greenhouse = tree.tree == Tree.NAT
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val still = with(density) {
            Frame.tree(width, height, topInset.toPx(), Scenery.TREE_WIDTH, Scenery.TREE_HEIGHT, KEEP_ABOVE, MIN_SCALE.toPx())
        }
        // 나무를 손가락으로 조금 끌 수 있다. 하늘(별, 해, 달)은 제자리에 있고 먼 언덕은 절반만, 나무와 등불은 손가락만큼 움직인다.
        val pan = rememberTreePan()
        // 낮은 창에서는 나무 꼭대기가 위쪽 막대 뒤로 잘린다. 그만큼은 아래로 더 끌 수 있어야 맨 위 등불까지 볼 수 있다.
        val hidden = with(density) { topInset.toPx() + PAN_CLEAR.toPx() } - (still.originY + KEEP_ABOVE * still.scale)
        val frame = still.copy(originX = still.originX + pan.value.x, originY = still.originY + pan.value.y)
        val hills = still.copy(originX = still.originX + pan.value.x / 2f, originY = still.originY + pan.value.y / 2f)
        // 둘째 줄을 어디서 나눌지는 그리기 전에 한 번만 정한다(그림은 깜빡임 때문에 프레임마다 다시 그린다).
        val captionPx = with(density) { maxOf(13f * frame.scale, 13.sp.toPx()) }
        val breaks = remember(tree.lanterns, frame.scale, captionPx) {
            val style = TextStyle(fontSize = with(density) { captionPx.toSp() })
            tree.lanterns.associate { lantern ->
                lantern.id to captionBreak(lantern.caption, CAPTION_WIDTH * frame.scale) { measurer.measure(it, style, maxLines = 1).size.width }
            }
        }
        val ripple = remember { PickRipple() }
        Canvas(modifier = Modifier.fillMaxSize().treePan(pan, hidden).testTag("garden:tree")) {
            val t = seconds.value
            drawSky(still, sky, t)
            drawHills(hills, sky)
            drawCanopy(frame, sky, tree.flowers, foliageOf(tree.tree))
            drawGround(frame, sky)
            drawTrunk(frame, tree, flare)
            // 온실은 자연수 나무 옆에 있다(내 정리는 자연수로 적는다). 다른 나무의 화면에는 그리지 않는다.
            if (greenhouse) {
                drawGreenhouse(frame, tree.greenhouseOpen)
                label(measurer, greenhouseName, frame, TreeLayout.GREENHOUSE.x, 391f, 14f, Color(0xFFEFE3FF), bold = true, keepInside = true)
            }
            for (fly in Scenery.tree.fireflies.take(sky.fireflies)) firefly(frame, fly.x, fly.y, fly.delay, t)
            // 방금 달라진 등불에서 빛이 고리로 번지며 사라진다. 값은 그리는 단계에서만 읽는다.
            // 고리는 옆 등불의 이름표까지 닿으므로(정수론의 고리와 거듭제곱의 이름표), 모든 등불과 이름표보다 먼저 그려 그 밑에 둔다.
            if (flare != null) {
                for (lantern in tree.lanterns) {
                    val q = flare.at(lantern.id) ?: continue
                    val centre = frame.at(lantern.x, lantern.y)
                    drawCircle(GardenInk.Bright.copy(alpha = 0.35f * (1f - q)), (LANTERN + 6f + 20f * q) * frame.scale, centre)
                    drawCircle(
                        GardenInk.Bright.copy(alpha = 1f - q),
                        (LANTERN + 6f + 34f * q) * frame.scale,
                        centre,
                        style = Stroke((1f + 3f * (1f - q)) * frame.scale),
                    )
                }
            }
            // 고른 등불에서는 물결이 계속 퍼진다. 고른 때부터 세어서, 등불을 누르면 바로 첫 물결이 나간다.
            if (t != null) {
                if (ripple.world != selected) {
                    ripple.world = selected
                    ripple.since = t
                }
                tree.lanterns.firstOrNull { it.id == selected }?.let { pickRipple(frame, it.x, it.y, LANTERN, t - ripple.since) }
            }
            for (lantern in tree.lanterns) {
                lantern(frame, lantern.x, lantern.y, LANTERN, lantern.state, t)
                if (lantern.id == selected) pickRing(frame, lantern.x, lantern.y, LANTERN)
                drawLanternIcon(frame, lantern)
                label(measurer, lantern.name, frame, lantern.x, lantern.y + 35f, 14f, Color.White, bold = true, keepInside = true)
                val cut = breaks[lantern.id]
                if (cut == null) {
                    label(measurer, lantern.caption, frame, lantern.x, lantern.y + 51.5f, 13f, GardenInk.Caption, keepInside = true)
                    // 남은 도전 판은 별 수 아래에 한 줄 더, 등불 불빛 색으로 적는다. 끝난 월드의 둘째 줄(★ 17)은 짧아서 나뉘지 않는다.
                    // 새로 생긴 판도 같은 자리에 적는다. 둘 다 있으면(새 판 때문에 다시 열린 월드) 한 줄에 줄여 적은 것이 온다.
                    val extra = lantern.extraCaption
                    if (extra.isNotEmpty()) {
                        val step = captionPx * 1.2f / frame.scale
                        label(measurer, extra, frame, lantern.x, lantern.y + 51.5f + step, 13f, GardenInk.Bright, bold = true, keepInside = true)
                    }
                } else {
                    val step = captionPx * 1.2f / frame.scale
                    label(measurer, lantern.caption.substring(0, cut), frame, lantern.x, lantern.y + 51.5f, 13f, GardenInk.Caption, keepInside = true)
                    label(measurer, lantern.caption.substring(cut + 1), frame, lantern.x, lantern.y + 51.5f + step, 13f, GardenInk.Caption, keepInside = true)
                }
            }
        }
        // 누름 자리. 그림 위에 보이지 않게 얹는다.
        val touch = with(density) { maxOf(GardenDimens.MinTouch.toPx(), (LANTERN + 8f) * 2f * frame.scale) }
        for (lantern in tree.lanterns) {
            val summary = tree.summaries[lantern.id]
            TouchSpot(
                centre = frame.at(lantern.x, lantern.y), sizePx = touch,
                tag = "world:${lantern.id}",
                description = stringResource(Res.string.tree_world_description, lantern.name, stateWord(lantern.state), lantern.caption),
                selected = lantern.id == selected,
                onClick = { onSelectWorld(lantern.id) },
                enabled = summary != null,
            )
        }
        if (greenhouse) TouchSpot(
            centre = frame.at(TreeLayout.GREENHOUSE.x, TreeLayout.GREENHOUSE.y - 4f),
            sizePx = with(density) { maxOf(GardenDimens.MinTouch.toPx(), 72f * frame.scale) },
            tag = "garden:greenhouse",
            description = stringResource(if (tree.greenhouseOpen) Res.string.tree_greenhouse_open else Res.string.tree_greenhouse_locked),
            selected = false,
            onClick = onOpenGreenhouse,
        )
    }
}

/** 물결이 어느 등불에서 언제([since], 흐르는 시간의 초) 시작했는지. 그리는 단계에서만 읽고 쓴다. */
private class PickRipple {
    var world: WorldId? = null
    var since = 0f
}

/**
 * 나무 화면을 끈 거리. 그림 한 장이라 멀리 갈 곳이 없으므로 범위는 좁다([PAN_LIMIT]).
 * 범위 안에서는 손가락을 그대로 따라오고, 넘으면 덜 따라오다가 놓을 때 튕겨 돌아온다. 놓으면 조금 미끄러지다 멈춘다.
 * "동작 줄이기"를 켠 폰에서는 미끄러짐과 튕김 없이 바로 범위 안에 선다.
 */
@Composable
private fun rememberTreePan(): Animatable<Offset, AnimationVector2D> = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

@Composable
private fun Modifier.treePan(pan: Animatable<Offset, AnimationVector2D>, hidden: Float = 0f): Modifier {
    val limit = with(LocalDensity.current) { PAN_LIMIT.toPx() }
    // 아래로는 가려진 꼭대기만큼 더 간다.
    val down = maxOf(limit, hidden)
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val still by rememberUpdatedState(reduceMotion)
    return pointerInput(limit, down) {
        val tracker = VelocityTracker()
        // 범위를 넘으면 넘은 만큼의 일부만 따라온다. 아무리 끌어도 범위의 한 배 반에서 멈춘다.
        val slack = limit * (PAN_OVER - 1f)
        fun pulled(from: Float, by: Float, most: Float = limit): Float {
            val to = from + by
            val over = (to > most && by > 0f) || (to < -limit && by < 0f)
            return (if (over) from + by * PAN_RESISTANCE else to).coerceIn(-limit - slack, most + slack)
        }
        fun inside(v: Offset) = Offset(v.x.coerceIn(-limit, limit), v.y.coerceIn(-limit, down))
        // 끄는 동안의 자리는 여기서 바로 센다. 한 프레임에 손가락 움직임이 여러 번 와도 하나도 빠지지 않는다.
        var at = Offset.Zero
        detectDragGestures(
            onDragStart = {
                tracker.resetTracking()
                at = pan.value
            },
            onDrag = { change, amount ->
                tracker.addPosition(change.uptimeMillis, change.position)
                change.consume()
                at = Offset(pulled(at.x, amount.x), pulled(at.y, amount.y, down))
                val to = at
                // 미끄러지거나 돌아가던 중이었으면 여기서 멈추고 손가락을 따른다.
                scope.launch { pan.snapTo(to) }
            },
            onDragCancel = { scope.launch { pan.animateTo(inside(pan.value)) } },
            onDragEnd = {
                val velocity = tracker.calculateVelocity()
                scope.launch {
                    if (still) {
                        pan.snapTo(inside(pan.value))
                        return@launch
                    }
                    // 범위 안에서 놓았으면 놓은 빠르기로 조금 미끄러진다. 범위의 한 배 반에 닿으면 거기서 멈춘다.
                    if (pan.value == inside(pan.value)) {
                        pan.updateBounds(Offset(-limit - slack, -limit - slack), Offset(limit + slack, down + slack))
                        val speed = Offset(velocity.x.coerceIn(-PAN_MAX_SPEED, PAN_MAX_SPEED), velocity.y.coerceIn(-PAN_MAX_SPEED, PAN_MAX_SPEED))
                        pan.animateDecay(speed, exponentialDecay(frictionMultiplier = PAN_FRICTION))
                        pan.updateBounds(null, null)
                    }
                    pan.animateTo(inside(pan.value), spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
                }
            },
        )
    }
}

/** 나무를 끌 수 있는 범위(위아래, 좌우). */
private val PAN_LIMIT = 48.dp

/** 끝까지 끌어내렸을 때 맨 위 등불과 위쪽 막대 사이에 남기는 틈. */
private val PAN_CLEAR = 20.dp

/** 범위를 넘어 끌 때 따라오는 비율, 넘어갈 수 있는 끝(범위의 배수). */
private const val PAN_RESISTANCE = 0.35f
private const val PAN_OVER = 1.5f

/** 놓은 뒤 미끄러질 때의 마찰과, 받아 주는 가장 큰 빠르기(px/s). 범위가 좁아서 세게 던져도 멀리 가지 않게 한다. */
private const val PAN_FRICTION = 4f
private const val PAN_MAX_SPEED = 2400f

@Composable
internal fun stateWord(state: LanternState) = stringResource(
    when (state) {
        LanternState.DONE -> Res.string.state_done
        LanternState.NOW -> Res.string.state_now
        LanternState.OPEN -> Res.string.state_open
        LanternState.LOCKED -> Res.string.state_locked
    },
)

/** 그림 위의 보이지 않는 누름 자리. */
@Composable
internal fun TouchSpot(
    centre: Offset,
    sizePx: Float,
    tag: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val size = with(LocalDensity.current) { sizePx.toDp() }
    Box(
        modifier = Modifier
            .offset { IntOffset((centre.x - sizePx / 2f).roundToInt(), (centre.y - sizePx / 2f).roundToInt()) }
            .size(size)
            .testTag(tag)
            .semantics {
                contentDescription = description
                this.selected = selected
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                // 그림이 이미 고른 등불에 고리를 그리므로 물결 표시는 겹치지 않게 뺀다.
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    )
}

private fun DrawScope.drawSky(frame: Frame, sky: Sky, seconds: Float?) {
    // 그라데이션은 그림의 0~470 높이에 걸치고, 그 밖은 끝 색이 이어진다.
    drawRect(Brush.verticalGradient(colorStops = sky.stops(), startY = frame.y(0f), endY = frame.y(470f)))
    if (sky.stars > 0f) {
        for (star in Scenery.tree.stars) {
            val base = sky.stars * star.alpha
            val alpha = if (star.twinkles) twinkle(base, seconds, star.delay) else base
            drawCircle(Color.White.copy(alpha = alpha.coerceIn(0f, 1f)), star.radius * frame.scale, frame.at(star.x, star.y))
        }
    }
    sky.sun?.let { drawOrb(frame, it) }
    sky.moon?.let { drawOrb(frame, it) }
}

private fun DrawScope.drawOrb(frame: Frame, orb: Orb) {
    val colour = rgb(orb.color)
    val centre = frame.at(orb.x, orb.y)
    drawCircle(colour.copy(alpha = 0.1f), orb.radius * 2f * frame.scale, centre)
    drawCircle(colour.copy(alpha = 0.16f), orb.radius * 1.5f * frame.scale, centre)
    drawCircle(colour, orb.radius * frame.scale, centre)
}

/** 그림 좌표로 쓴 길을 화면에 그린다. */
private inline fun DrawScope.inFrame(frame: Frame, crossinline block: DrawScope.() -> Unit) =
    withTransform({
        translate(frame.originX, frame.originY)
        scale(frame.scale, frame.scale, pivot = Offset.Zero)
    }) { block() }

/**
 * SVG 의 `Q`(2차 곡선)를 3차 곡선으로 바꿔 잇는다. [fromX], [fromY] 는 지금 점이다.
 * Compose 버전에 따라 이름이 다른 2차 곡선 함수를 피하려는 것이다.
 */
private fun Path.quad(fromX: Float, fromY: Float, cx: Float, cy: Float, x: Float, y: Float) = cubicTo(
    fromX + (cx - fromX) * 2f / 3f, fromY + (cy - fromY) * 2f / 3f,
    x + (cx - x) * 2f / 3f, y + (cy - y) * 2f / 3f,
    x, y,
)

/** 화면이 그림보다 넓을 때 언덕과 땅이 옆으로 끊기지 않게 양쪽으로 늘이는 길이. */
private const val WIDE = 2000f

private val farHill = Path().apply {
    moveTo(-WIDE, 408f); lineTo(-10f, 408f)
    quad(-10f, 408f, 50f, 362f, 120f, 392f); quad(120f, 392f, 190f, 422f, 250f, 376f); quad(250f, 376f, 310f, 330f, 350f, 388f)
    lineTo(WIDE, 388f); lineTo(WIDE, 900f); lineTo(-WIDE, 900f); close()
}
private val nearHill = Path().apply {
    moveTo(-WIDE, 436f); lineTo(-10f, 436f)
    quad(-10f, 436f, 90f, 398f, 180f, 430f); quad(180f, 430f, 270f, 462f, 350f, 416f)
    lineTo(WIDE, 416f); lineTo(WIDE, 900f); lineTo(-WIDE, 900f); close()
}
private val groundEdge = Path().apply {
    moveTo(-WIDE, 474f); lineTo(-10f, 474f); quad(-10f, 474f, 170f, 450f, 350f, 474f); lineTo(WIDE, 474f)
}
private val ground = Path().apply {
    addPath(groundEdge); lineTo(WIDE, 900f); lineTo(-WIDE, 900f); close()
}
private val trunkDark = Path().apply {
    moveTo(162f, 470f)
    cubicTo(164f, 400f, 176f, 360f, 168f, 300f); cubicTo(160f, 250f, 132f, 230f, 142f, 170f); cubicTo(150f, 130f, 160f, 110f, 158f, 80f)
    lineTo(172f, 80f)
    cubicTo(176f, 120f, 162f, 150f, 156f, 180f); cubicTo(148f, 230f, 182f, 260f, 180f, 310f); cubicTo(184f, 360f, 176f, 410f, 180f, 470f)
    close()
}
private val trunkLight = Path().apply {
    moveTo(172f, 80f)
    cubicTo(176f, 120f, 162f, 150f, 156f, 180f); cubicTo(148f, 230f, 182f, 260f, 180f, 310f); cubicTo(184f, 360f, 176f, 410f, 180f, 470f)
    lineTo(174f, 470f)
    cubicTo(172f, 410f, 178f, 360f, 174f, 310f); cubicTo(172f, 262f, 142f, 232f, 150f, 180f); cubicTo(156f, 150f, 168f, 120f, 166f, 80f)
    close()
}
/** 땅속 뿌리. 오른쪽 뿌리 끝에 입문 월드의 등불이 걸린다(TreeLayout.ROOTS). */
private val roots = Path().apply {
    moveTo(171f, 468f); cubicTo(172f, 478f, 169f, 488f, 170f, 498f)
    moveTo(166f, 470f); cubicTo(150f, 480f, 136f, 486f, 120f, 500f)
    moveTo(176f, 470f); cubicTo(198f, 482f, 226f, 484f, 248f, 476f)
}
/**
 * 월드 등불로 가는 가지 하나. 길은 앞 월드 쪽에서 시작해 [world] 의 등불에서 끝난다.
 * 잠긴 월드의 가지는 옅게 두고, 월드가 열리면 시작한 쪽부터 그려진다([LanternFlare.grown]).
 * [dashed] 는 여는 조건이 둘 이상인 월드가 다른 앞 월드에 매달리는 점선이다.
 */
private class Limb(val world: WorldId, val dashed: Boolean, val path: Path)

private fun limb(world: WorldId, dashed: Boolean = false, build: Path.() -> Unit) = Limb(world, dashed, Path().apply(build))

/**
 * 줄기(씨앗, 덧셈, 곱셈, 거듭제곱) 밖의 월드로 가는 가지들.
 *
 * 정수론 월드는 곱셈과 부등식 두 곳에 점선으로 매달린다. 여는 조건이 곱셈 보스와 부등식 6이다(TreeLayout 의 `after`).
 * 전에는 둘째 점선이 소거에서 나와서, 소거를 끝내면 열리는 것처럼 보였다.
 *
 * 우듬지는 줄기 끝(거듭제곱)에서 가지가 하나 더 자라고, 부등식과 정수론에서 점선이 올라온다. 셋의 보스를 모두 깨야 열린다.
 * 정수론에서 오는 점선은 거듭제곱과 우듬지의 이름표 사이로 지나가게 왼쪽으로 휘었다.
 */
private val limbs = listOf(
    limb("implication") { moveTo(176f, 340f); cubicTo(210f, 330f, 240f, 318f, 262f, 300f) },
    limb("cancel") { moveTo(268f, 296f); cubicTo(282f, 268f, 290f, 240f, 290f, 206f) },
    limb("inequality") { moveTo(290f, 206f); cubicTo(292f, 170f, 290f, 140f, 286f, 110f) },
    limb("integer", dashed = true) { moveTo(140f, 238f); cubicTo(170f, 210f, 200f, 186f, 220f, 168f) },
    limb("integer", dashed = true) { moveTo(286f, 110f); cubicTo(272f, 132f, 246f, 152f, 220f, 168f) },
    limb("canopy") { moveTo(165f, 82f); cubicTo(172f, 60f, 196f, 48f, 222f, 44f) },
    limb("canopy", dashed = true) { moveTo(286f, 110f); cubicTo(284f, 84f, 262f, 58f, 222f, 44f) },
    limb("canopy", dashed = true) {
        moveTo(220f, 168f); cubicTo(200f, 150f, 190f, 110f, 196f, 80f); cubicTo(200f, 66f, 210f, 52f, 222f, 44f)
    },
    // 뺄셈은 덧셈에서 왼쪽으로(함의 숲 가지의 맞은편), 순서는 부등식에서 위로 자란다.
    // 순서는 거듭제곱 2 도 깨야 열려서, 줄기 끝에서 우듬지 위로 넘어오는 점선이 하나 더 있다.
    limb("sub") { moveTo(164f, 340f); cubicTo(134f, 330f, 100f, 318f, 76f, 300f) },
    limb("order") { moveTo(286f, 110f); cubicTo(306f, 94f, 320f, 62f, 318f, 28f) },
    limb("order", dashed = true) { moveTo(165f, 82f); cubicTo(196f, 2f, 286f, -10f, 318f, 28f) },
    // 1.7: 짝과 홀은 정수론에서 줄기 뒤를 지나 왼쪽 위로, 뺄셈과 순서는 뺄셈에서 위로 자란다.
    // 둘 다 순서 9번도 여는 조건이지만, 순서는 반대쪽 끝이라 점선을 그으면 나무 꼭대기를 세 번 넘는다. 긋지 않았다.
    limb("parity") { moveTo(220f, 168f); cubicTo(186f, 192f, 112f, 170f, 60f, 92f) },
    limb("suborder") { moveTo(76f, 300f); cubicTo(62f, 270f, 50f, 236f, 56f, 200f) },
    // 대수 나무(1.9): 자리바꿈은 닮은 꼴 옆에서 오른쪽으로 자란다. 함의 숲과 같은 길이고, 두 월드는 나무가 달라 함께 그려지지 않는다.
    limb("commute") { moveTo(176f, 340f); cubicTo(210f, 330f, 240f, 318f, 262f, 300f) },
    // 환 쪽(1.10): 더하기와 빼기는 닮은 꼴에서 왼쪽으로(뺄셈과 같은 길), 거기서 줄기의 환으로 점선이 올라간다(환은 줄기에 있지만 여는 것은 이 가지다).
    // 펴고 묶기는 환에서 오른쪽 위로 자란다(정수론으로 가던 길).
    limb("plus") { moveTo(164f, 340f); cubicTo(132f, 338f, 94f, 332f, 60f, 318f) },
    limb("ring", dashed = true) { moveTo(60f, 318f); cubicTo(74f, 284f, 106f, 254f, 140f, 238f) },
    limb("expand") { moveTo(140f, 238f); cubicTo(172f, 216f, 208f, 198f, 236f, 180f) },
    // 체: 줄기 맨 위에 있지만 여는 것은 펴고 묶기라서, 그 가지 끝에서 줄기 위로 점선이 올라간다(환으로 가는 점선과 같은 방식).
    limb("field", dashed = true) { moveTo(236f, 180f); cubicTo(232f, 146f, 200f, 114f, 160f, 96f) },
    // 논리 나무: 집합은 또는 옆에서 오른쪽으로 자란다(함의 숲, 자리바꿈과 같은 길).
    limb("set") { moveTo(176f, 340f); cubicTo(210f, 330f, 240f, 318f, 262f, 300f) },
    // 함수는 집합에서 위로 자란다(소거와 같은 길).
    limb("fn") { moveTo(268f, 296f); cubicTo(282f, 268f, 290f, 240f, 290f, 206f) },
    // 확률 나무: 기댓값은 확률의 덧셈 옆에서 오른쪽으로 자란다(함의 숲, 자리바꿈, 집합과 같은 길).
    limb("expect") { moveTo(176f, 340f); cubicTo(210f, 330f, 240f, 318f, 262f, 300f) },
)

/** 잠긴 월드로 가는 가지의 옅기. */
private const val LIMB_FAINT = 0.3f
private val house = Path().apply {
    moveTo(0f, 72f); lineTo(0f, 30f); lineTo(34f, 6f); lineTo(68f, 30f); lineTo(68f, 72f); close()
}

private fun DrawScope.drawHills(frame: Frame, sky: Sky) = inFrame(frame) {
    drawPath(farHill, rgb(sky.hills[0]))
    drawPath(nearHill, rgb(sky.hills[1]))
}

private fun DrawScope.drawCanopy(frame: Frame, sky: Sky, flowers: Int, foliage: Foliage) {
    // 낮일수록 잎이 밝은 쪽으로 기운다. 잎 색은 나무마다 다르다(자연수는 초록, 대수는 연둣빛).
    val sun = sky.daylight * 0.6f
    for (leaf in Scenery.tree.leaves) {
        val shade = rgb(Sky.mix(foliage.shade[leaf.band], foliage.sunShade, sun))
        val light = rgb(Sky.mix(foliage.light[leaf.band], foliage.sunLight, sun))
        drawCircle(shade, leaf.radius * frame.scale, frame.at(leaf.x, leaf.y))
        drawCircle(light, leaf.radius * 0.7f * frame.scale, frame.at(leaf.x - leaf.radius * 0.2f, leaf.y - leaf.radius * 0.22f))
    }
    // 깬 스테이지 하나에 꽃 한 송이.
    Scenery.tree.flowers.take(flowers).forEachIndexed { i, spot ->
        drawCircle(if (i % 3 == 0) Color(0xFFFFF2C2) else Color(0xFFFFD3E2), 3.3f * frame.scale, frame.at(spot.x, spot.y))
        drawCircle(Color(0xFFF08FB0), 1.1f * frame.scale, frame.at(spot.x, spot.y))
    }
}

private fun DrawScope.drawGround(frame: Frame, sky: Sky) = inFrame(frame) {
    drawPath(ground, rgb(sky.hills[2]))
    drawPath(groundEdge, Color(0xFF6FAE86).copy(alpha = 0.7f), style = Stroke(3f))
}

private val LIMB_INK = Color(0xFF35262F)
private val limbStroke = Stroke(7f, cap = StrokeCap.Round)
private val dashedStroke = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))

private fun DrawScope.drawTrunk(frame: Frame, tree: GardenTree, flare: LanternFlare?) = inFrame(frame) {
    drawPath(roots, LIMB_INK.copy(alpha = 0.75f), style = Stroke(5f, cap = StrokeCap.Round))
    // 가지는 줄기보다 먼저 그려서, 줄기에서 나오는 끝이 줄기 밑에 숨게 한다.
    for (limb in limbs) {
        // 등불이 없는 월드(나무에 걸지 않은 월드)의 가지는 그리지 않는다.
        val lantern = tree.lanterns.firstOrNull { it.id == limb.world } ?: continue
        val ink = if (limb.dashed) GardenInk.Dashed else LIMB_INK
        val stroke = if (limb.dashed) dashedStroke else limbStroke
        val grown = flare?.grown(limb.world)
        when {
            lantern.state == LanternState.LOCKED -> drawPath(limb.path, ink.copy(alpha = ink.alpha * LIMB_FAINT), style = stroke)
            grown == null || grown >= 1f -> drawPath(limb.path, ink, style = stroke)
            else -> {
                // 방금 열린 월드: 옅은 가지 위로, 시작한 쪽부터 자란 만큼만 진하게 덧그린다.
                drawPath(limb.path, ink.copy(alpha = ink.alpha * LIMB_FAINT), style = stroke)
                if (grown > 0f) {
                    val measure = PathMeasure().apply { setPath(limb.path, false) }
                    val part = Path()
                    measure.getSegment(0f, measure.length * grown, part, true)
                    drawPath(part, ink, style = stroke)
                }
            }
        }
    }
    drawPath(trunkDark, LIMB_INK)
    drawPath(trunkLight, Color(0xFF5B4343))
}

/** 나무 바깥 왼쪽 아래의 온실. 열리면 창에 불이 들어온다. */
/**
 * 나무 옆의 온실: 돌 받침 위의 유리집. 열려 있으면 안에 불이 켜지고, 유리 너머로 화분의 새싹이 보이고, 문 앞으로 빛이 번진다.
 * 잠겨 있으면 불 꺼진 집의 윤곽만 남는다. 온실 탭의 머리 그림(`GreenhouseBanner`)과 같은 집이다.
 */
private fun DrawScope.drawGreenhouse(frame: Frame, open: Boolean) {
    if (open) glow(frame, TreeLayout.GREENHOUSE.x, TreeLayout.GREENHOUSE.y, 30f)
    withTransform({
        translate(frame.x(26f), frame.y(404f))
        scale(frame.scale, frame.scale, pivot = Offset.Zero)
    }) {
        val edge = if (open) Color(0xFFE3D2FB) else Color(0x90E3D2FB)
        val pane = if (open) Color(0xFFF0BD62) else Color(0x55E3D2FB)
        // 옆의 덤불과 돌 받침
        val bush = if (open) Color(0xFF2E7B4D) else Color(0xFF26304F)
        drawCircle(bush, 9f, Offset(-6f, 68f))
        drawCircle(bush, 7f, Offset(74f, 70f))
        drawCircle(if (open) Color(0xFF3F9A63) else Color(0xFF2C3759), 6f, Offset(2f, 72f))
        drawRoundRect(if (open) Color(0xFF5B4A8F) else Color(0xFF3A3564), Offset(-4f, 70f), Size(76f, 7f), CornerRadius(3f))
        // 문 앞으로 번지는 빛
        if (open) {
            val spill = Path().apply { moveTo(24f, 77f); lineTo(44f, 77f); lineTo(54f, 88f); lineTo(14f, 88f); close() }
            drawPath(spill, Color(0x40FFE1A3))
        }
        // 유리집
        drawPath(house, if (open) Color(0xFFFFE1A3) else Color(0xFF2B2A4F))
        if (open) {
            // 안쪽이 가운데에서 더 밝다
            drawCircle(Brush.radialGradient(listOf(Color(0xCCFFF6DC), Color.Transparent), Offset(34f, 44f), 30f), 30f, Offset(34f, 44f))
        }
        // 유리창 살: 지붕은 부챗살, 벽은 격자
        drawLine(pane, Offset(34f, 6f), Offset(34f, 30f), strokeWidth = 1.6f)
        drawLine(pane, Offset(34f, 6f), Offset(17f, 30f), strokeWidth = 1.6f)
        drawLine(pane, Offset(34f, 6f), Offset(51f, 30f), strokeWidth = 1.6f)
        drawLine(pane, Offset(0f, 30f), Offset(68f, 30f), strokeWidth = 2f)
        drawLine(pane, Offset(0f, 50f), Offset(68f, 50f), strokeWidth = 1.6f)
        drawLine(pane, Offset(12f, 30f), Offset(12f, 72f), strokeWidth = 1.6f)
        drawLine(pane, Offset(56f, 30f), Offset(56f, 72f), strokeWidth = 1.6f)
        // 문과 그 안의 화분
        drawRoundRect(if (open) Color(0xFF7D47B8) else Color(0xFF4A3F78), Offset(23f, 44f), Size(22f, 28f), CornerRadius(3f))
        if (open) {
            drawRoundRect(Color(0xFFFFE9B8), Offset(26f, 47f), Size(16f, 22f), CornerRadius(2f))
            drawRoundRect(Color(0xFF8F5F36), Offset(30f, 62f), Size(8f, 7f), CornerRadius(1.5f))
            drawLine(Color(0xFF2E7B4D), Offset(34f, 62f), Offset(34f, 53f), strokeWidth = 2f, cap = StrokeCap.Round)
            val leftLeaf = Path().apply { moveTo(34f, 58f); quadraticTo(28f, 57f, 28f, 51f); quadraticTo(33f, 52f, 34f, 58f) }
            val rightLeaf = Path().apply { moveTo(34f, 56f); quadraticTo(40f, 55f, 40f, 49f); quadraticTo(35f, 50f, 34f, 56f) }
            drawPath(leftLeaf, Color(0xFF2E7B4D))
            drawPath(rightLeaf, Color(0xFF3F9A63))
        } else {
            // 잠긴 문의 손잡이
            drawCircle(Color(0xB0E3D2FB), 1.8f, Offset(40f, 59f))
        }
        drawPath(house, edge, style = Stroke(3f, join = StrokeJoin.Round))
        // 지붕 꼭대기의 장식
        // 이름표(위쪽 13 단위)에 닿지 않게 낮게 둔다.
        drawLine(edge, Offset(34f, 6f), Offset(34f, 2f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawCircle(if (open) Color(0xFFF2B419) else edge, 2.6f, Offset(34f, 1f))
    }
}

/** 등불 안의 표시: 끝낸 월드는 체크, 잠긴 월드는 자물쇠, 나머지는 점. */
private fun DrawScope.drawLanternIcon(frame: Frame, lantern: WorldLantern) {
    val s = frame.scale
    val x = frame.x(lantern.x)
    val y = frame.y(lantern.y)
    when (lantern.state) {
        LanternState.LOCKED -> {
            val ink = Color(0xB0FFFFFF)
            drawRoundRect(ink, Offset(x - 7f * s, y - 3f * s), Size(14f * s, 11f * s), CornerRadius(2f * s))
            val shackle = Path().apply {
                moveTo(x - 4f * s, y - 3f * s); lineTo(x - 4f * s, y - 7f * s)
                arcTo(androidx.compose.ui.geometry.Rect(x - 4f * s, y - 11f * s, x + 4f * s, y - 3f * s), 180f, 180f, false)
                lineTo(x + 4f * s, y - 3f * s)
            }
            drawPath(shackle, ink, style = Stroke(2.4f * s))
        }
        LanternState.DONE -> {
            val check = Path().apply {
                moveTo(x - 8f * s, y); lineTo(x - 2f * s, y + 6f * s); lineTo(x + 8f * s, y - 6f * s)
            }
            drawPath(check, Color(0xFF5A3D00), style = Stroke(3.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        LanternState.NOW -> drawCircle(GardenInk.BrightRim, 6f * s, Offset(x, y))
        LanternState.OPEN -> drawCircle(Color.White, 6f * s, Offset(x, y))
    }
}
