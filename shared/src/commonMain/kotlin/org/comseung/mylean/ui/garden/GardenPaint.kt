package org.comseung.mylean.ui.garden

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.game.garden.LanternState
import org.comseung.mylean.core.game.garden.Sky
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/*
 * 월드 트리와 월드 지도가 함께 쓰는 그리기 도구. 화면 설계의 SVG 를 한 줄씩 옮긴 것이라
 * 색과 치수는 그 문서의 값 그대로다. 좌표는 "그림 좌표"(SVG viewBox)이고 [Frame] 이 화면으로 옮긴다.
 */

/** `0xRRGGBB` 를 Compose 색으로. */
internal fun rgb(value: Int, alpha: Float = 1f): Color = Color(0xFF000000 or value.toLong()).copy(alpha = alpha)

internal object GardenInk {
    val Warm = Color(0xFFFFD98A)
    val WarmRim = Color(0xFFFFF3D1)
    val Bright = Color(0xFFFFE9A8)
    val BrightFill = Color(0xFFFFF6DC)
    val BrightRim = Color(0xFFFFB52E)
    val LockedFill = Color(0x991D1B3D)
    val LockedRim = Color(0x70FFFFFF)
    val OpenFill = Color(0x2EFFFFFF)
    /** 글자 테두리. 어느 하늘 위에서도 흰 글자가 읽히게 한다. */
    val Outline = Color(0xFF1D1B3D)
    val Caption = Color(0xFFF0E8FF)
    val Star = Color(0xFFFFD35C)
    val OnLantern = Color(0xFF4A3200)
    val Dashed = Color(0xB0FFFFFF)
}

/** 그림 좌표를 화면 픽셀로 옮기는 틀: `화면 = origin + 그림 * scale`. */
internal data class Frame(val scale: Float, val originX: Float, val originY: Float) {
    fun x(designX: Float) = originX + designX * scale
    fun y(designY: Float) = originY + designY * scale
    fun at(designX: Float, designY: Float) = Offset(x(designX), y(designY))

    companion object {
        /**
         * 월드 트리의 틀(SVG 의 `xMidYMax slice`): 폭을 꽉 채우고 바닥을 맞춘다.
         * 다만 맨 위 등불이 [topInset](위쪽 막대) 아래로 숨지 않게, 그럴 때는 줄여서 옆에 하늘을 더 보여 준다.
         * [minScale] 은 그림 좌표 1 이 차지할 최소 픽셀이다.
         */
        fun tree(
            width: Float, height: Float, topInset: Float,
            designWidth: Float, designHeight: Float, keepAbove: Float, minScale: Float,
        ): Frame {
            var scale = maxOf(width / designWidth, height / designHeight)
            val room = (height - topInset).coerceAtLeast(1f)
            scale = minOf(scale, room / (designHeight - keepAbove))
            // 가로로 눕힌 폰처럼 낮은 화면에서는 더 줄이지 않는다. 이름표가 겹치느니 나무 꼭대기가 잘리는 편이 낫다.
            scale = maxOf(scale, minScale)
            return Frame(scale, (width - designWidth * scale) / 2f, height - designHeight * scale)
        }

        /** 월드 지도의 틀(`xMidYMid meet`): 다 보이게 맞추고 가운데에 둔다. */
        fun map(width: Float, height: Float, topInset: Float, designWidth: Float, designHeight: Float): Frame {
            val room = (height - topInset).coerceAtLeast(1f)
            val scale = minOf(width / designWidth, room / designHeight)
            return Frame(scale, (width - designWidth * scale) / 2f, topInset + (room - designHeight * scale) / 2f)
        }
    }
}

/**
 * 깜빡임(설계의 `tw` 애니메이션): 3.4초마다 원래 밝기에서 0.15 까지 어두워졌다 돌아온다.
 * [seconds] 가 null 이면(동작 줄이기) 원래 밝기 그대로다.
 */
fun twinkle(base: Float, seconds: Float?, delay: Float): Float {
    if (seconds == null) return base
    val phase = ((seconds - delay) / TWINKLE_PERIOD).let { it - kotlin.math.floor(it) }
    val dip = (1f - cos(2.0 * PI * phase).toFloat()) / 2f
    return base + (TWINKLE_LOW - base) * dip
}

private const val TWINKLE_PERIOD = 3.4f
private const val TWINKLE_LOW = 0.15f

/** 등불 뒤에 번지는 빛 두 겹. */
internal fun DrawScope.glow(frame: Frame, x: Float, y: Float, radius: Float, color: Color = GardenInk.Warm) {
    drawCircle(color.copy(alpha = 0.14f), (radius + 13f) * frame.scale, frame.at(x, y))
    drawCircle(color.copy(alpha = 0.24f), (radius + 6f) * frame.scale, frame.at(x, y))
}

/** 상태 네 가지의 등불. [seconds] 가 null 이면 진행 중 등불의 고리가 숨 쉬지 않는다. */
internal fun DrawScope.lantern(frame: Frame, x: Float, y: Float, radius: Float, state: LanternState, seconds: Float?) {
    val c = frame.at(x, y)
    val r = radius * frame.scale
    fun rim(color: Color, width: Float, at: Float = r) = drawCircle(color, at, c, style = Stroke(width * frame.scale))
    when (state) {
        LanternState.DONE -> {
            glow(frame, x, y, radius)
            drawCircle(GardenInk.Warm, r, c)
            rim(GardenInk.WarmRim, 2.5f)
        }
        LanternState.NOW -> {
            glow(frame, x, y, radius + 3f, GardenInk.Bright)
            rim(GardenInk.Bright.copy(alpha = twinkle(1f, seconds, 0f)), 2f, at = (radius + 8f) * frame.scale)
            drawCircle(GardenInk.BrightFill, r, c)
            rim(GardenInk.BrightRim, 4f)
        }
        LanternState.OPEN -> {
            drawCircle(GardenInk.OpenFill, r, c)
            rim(Color.White, 2.5f)
        }
        LanternState.LOCKED -> {
            drawCircle(GardenInk.LockedFill, r, c)
            rim(GardenInk.LockedRim, 2f)
        }
    }
}

/** 고른 등불을 두르는 고리의 반지름(등불 반지름에 더하는 값). 진행 중 등불의 숨 쉬는 고리와 같은 자리라 그 위를 덮는다. */
private const val PICK_GAP = 8f
/** 물결 하나가 퍼졌다 사라지는 시간(초)과, 그동안 퍼지는 거리(그림 좌표). */
private const val RIPPLE_PERIOD = 2.4f
private const val RIPPLE_REACH = 24f

/**
 * 고른 등불의 고리. 움직임 없이도 어느 등불을 골랐는지 보여야 하므로("동작 줄이기"를 켠 폰) 굵은 흰 고리를 어두운 테로 받쳐서,
 * 밝은 하늘과 나뭇잎 위에서도, 테두리가 원래 흰 등불(열린 월드) 옆에서도 눈에 띄게 한다.
 */
internal fun DrawScope.pickRing(frame: Frame, x: Float, y: Float, radius: Float) {
    val c = frame.at(x, y)
    val r = (radius + PICK_GAP) * frame.scale
    drawCircle(GardenInk.Outline.copy(alpha = 0.55f), r, c, style = Stroke(6f * frame.scale))
    drawCircle(Color.White, r, c, style = Stroke(3f * frame.scale))
}

/**
 * 고른 등불에서 퍼져 나가는 물결 두 겹. [since] 는 고른 뒤로 흐른 시간(초)이라 고르자마자 첫 물결이 나간다.
 * 둘째 물결은 반 박자 뒤에 따라 나간다. 옆 등불의 이름표에 닿으므로 등불과 이름표보다 먼저 그린다.
 */
internal fun DrawScope.pickRipple(frame: Frame, x: Float, y: Float, radius: Float, since: Float) {
    val c = frame.at(x, y)
    for (wave in 0..1) {
        val age = since / RIPPLE_PERIOD - wave * 0.5f
        if (age < 0f) continue
        val q = age - kotlin.math.floor(age)
        // 낮 하늘과 나뭇잎 위에서는 옅은 물결이 묻히므로, 퍼지는 동안 거의 끝까지 또렷하다가 마지막에 사라지게 한다.
        val fade = 1f - q * q
        val r = (radius + PICK_GAP + RIPPLE_REACH * q) * frame.scale
        drawCircle(GardenInk.Outline.copy(alpha = 0.4f * fade), r, c, style = Stroke((5.5f - 2f * q) * frame.scale))
        drawCircle(Color.White.copy(alpha = 0.95f * fade), r, c, style = Stroke((3f - 1.2f * q) * frame.scale))
    }
}

/** 반딧불 한 마리: 깜빡이는 빛무리와 밝은 점. */
internal fun DrawScope.firefly(frame: Frame, x: Float, y: Float, delay: Float, seconds: Float?) {
    drawCircle(Color(0xFFFFE98A).copy(alpha = twinkle(0.45f, seconds, delay)), 4.5f * frame.scale, frame.at(x, y))
    drawCircle(Color(0xFFFFF6B8), 1.7f * frame.scale, frame.at(x, y))
}

internal enum class Anchor { START, MIDDLE, END }

/**
 * 테두리를 두른 한 줄 글자. [y] 는 글자의 세로 가운데다.
 * 글자 크기는 그림과 함께 커지되 [minSp] 아래로는 내려가지 않는다.
 */
internal fun DrawScope.label(
    measurer: TextMeasurer,
    text: String,
    frame: Frame,
    x: Float,
    y: Float,
    designSize: Float,
    color: Color,
    anchor: Anchor = Anchor.MIDDLE,
    bold: Boolean = false,
    outline: Color? = GardenInk.Outline,
    minSp: Float = 13f,
    maxDesignWidth: Float? = null,
    tail: String = "",
    tailColor: Color = color,
    /** 그림 밖으로 나가는 글을 안쪽으로 민다. 가장자리 등불의 이름표가 번역되어 길어졌을 때 잘리지 않게 한다. */
    keepInside: Boolean = false,
) {
    val px = maxOf(designSize * frame.scale, minSp.sp.toPx())
    val style = TextStyle(fontSize = px.toSp(), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = color)
    val limit = maxDesignWidth?.let { Constraints(maxWidth = (it * frame.scale).toInt().coerceAtLeast(1)) } ?: Constraints()
    val tailLayout = if (tail.isEmpty()) null else measurer.measure(tail, style.copy(color = tailColor), maxLines = 1)
    val room = if (tailLayout == null || !limit.hasBoundedWidth) limit
    else Constraints(maxWidth = (limit.maxWidth - tailLayout.size.width).coerceAtLeast(1))
    val main = measurer.measure(text, style, overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = room)
    val width = main.size.width + (tailLayout?.size?.width ?: 0)
    val anchored = when (anchor) {
        Anchor.START -> frame.x(x)
        Anchor.MIDDLE -> frame.x(x) - width / 2f
        Anchor.END -> frame.x(x) - width
    }
    val edge = 4.dp.toPx()
    val left = if (keepInside && width + 2 * edge <= size.width) anchored.coerceIn(edge, size.width - width - edge) else anchored
    val top = frame.y(y) - main.size.height / 2f
    if (outline != null) {
        // 테두리는 채우기와 다른 글자 배치로 그린다. 한 배치를 테두리로 한 번, 채우기로 한 번 그리면 iOS 에서는
        // 테두리가 프레임마다 그려졌다 빠졌다 해서 글자가 반짝인다(배치가 직전에 그린 스타일을 기억한다).
        // 배치마다 늘 같은 스타일로만 그리면 어느 플랫폼에서도 그런 일이 없다.
        val stroke = Stroke(width = maxOf(3.5f * frame.scale, px * 0.24f), join = StrokeJoin.Round)
        // 글자 사이 0 을 적어 둔 까닭: TextMeasurer 는 색과 그리는 스타일이 달라도 같은 배치를 돌려준다(배치에 영향이 없어서).
        // 배치에 영향을 주는 값을 하나 다르게 두어야 테두리용 배치가 따로 생긴다. 글자 사이 0 은 적지 않은 것과 모양이 같다.
        val edgeStyle = style.copy(color = outline, drawStyle = stroke, letterSpacing = 0.sp)
        val mainEdge = measurer.measure(text, edgeStyle, overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = room)
        drawText(mainEdge, color = outline, topLeft = Offset(left, top), drawStyle = stroke)
        if (tailLayout != null) {
            val tailEdge = measurer.measure(tail, edgeStyle, maxLines = 1)
            drawText(tailEdge, color = outline, topLeft = Offset(left + main.size.width, top), drawStyle = stroke)
        }
    }
    // 채우기를 꼭 적어 준다. Android 는 drawStyle 을 비워 두면 같은 글자 배치에 직전에 쓴 테두리 스타일을
    // 그대로 다시 써서, 글자가 테두리 두께만큼 부푼 흰 덩어리가 된다.
    drawText(main, topLeft = Offset(left, top), drawStyle = Fill)
    if (tailLayout != null) drawText(tailLayout, topLeft = Offset(left + main.size.width, top), drawStyle = Fill)
}

/** 하늘 그라데이션의 색 자리들. */
internal fun Sky.stops(): Array<Pair<Float, Color>> =
    Array(gradient.size) { Sky.GRADIENT_STOPS[it] to rgb(gradient[it]) }

/** 화면 전체를 한 색으로 덮는다. */
internal fun DrawScope.fill(color: Color) = drawRect(color, Offset.Zero, Size(size.width, size.height))

/** 두 값이 사실상 같은지. 좌표 비교에 쓴다. */
internal fun near(a: Float, b: Float) = abs(a - b) < 0.01f
