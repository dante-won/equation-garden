package org.comseung.mylean.ui.proof

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 증명 화면의 선 아이콘. 셋 다 24칸 격자에 같은 굵기(2칸)의 둥근 선으로 그린다. */
enum class LineIcon { BACK, HINT, UNDO }

/**
 * 선 아이콘 하나. 글자(‹, ↶)는 글꼴마다 굵기와 자리가 달라서 단추로 읽히지 않았다. 직접 그려 굵기를 맞춘다.
 * 꾸밈이라 읽어 주는 말은 없다. 단추 쪽이 `contentDescription` 을 단다.
 */
@Composable
fun LineIconView(icon: LineIcon, color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        val path = Path()
        when (icon) {
            LineIcon.BACK -> {
                path.moveTo(15f * u, 5f * u)
                path.lineTo(8f * u, 12f * u)
                path.lineTo(15f * u, 19f * u)
            }
            LineIcon.HINT -> {
                // 전구: 아래가 열린 둥근 유리, 그 밑에 받침 두 줄.
                path.arcTo(Rect(center = p(12f, 9.5f), radius = 6f * u), startAngleDegrees = 125f, sweepAngleDegrees = 290f, forceMoveTo = true)
                path.moveTo(9.5f * u, 18f * u)
                path.lineTo(14.5f * u, 18f * u)
                path.moveTo(10.5f * u, 21f * u)
                path.lineTo(13.5f * u, 21f * u)
            }
            LineIcon.UNDO -> {
                // 왼쪽으로 꺾여 돌아가는 화살표.
                path.moveTo(9f * u, 14f * u)
                path.lineTo(4f * u, 9f * u)
                path.lineTo(9f * u, 4f * u)
                path.moveTo(4f * u, 9f * u)
                path.lineTo(15f * u, 9f * u)
                path.arcTo(Rect(Offset(10f * u, 9f * u), Size(10f * u, 10f * u)), startAngleDegrees = 270f, sweepAngleDegrees = 180f, forceMoveTo = false)
                path.lineTo(11f * u, 19f * u)
            }
        }
        drawPath(path, color, style = stroke)
    }
}
