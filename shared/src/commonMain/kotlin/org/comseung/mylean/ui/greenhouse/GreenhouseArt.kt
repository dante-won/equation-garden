package org.comseung.mylean.ui.greenhouse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/** 온실의 색. 정원 나무의 온실(밤하늘 아래 불 켜진 유리집)과 같은 색이다. */
internal object GreenhouseInk {
    val Dusk = Color(0xFF3B2A78)
    val Lavender = Color(0xFFE3D2FB)
    val Glass = Color(0xFFFFE1A3)
    val Pane = Color(0xFFF0BD62)
    val Wash: Color get() = GardenPalette.Wash
    val Edge: Color get() = GardenPalette.WashEdge
}

/**
 * 온실 탭의 머리: 밤하늘 아래 불 켜진 유리집. 왼쪽에 제목과 정리 수, 그 아래에 "새 정리" 단추가 온다.
 * 그림은 정원 나무 옆의 온실과 같은 모양이라, 나무에서 누르고 들어온 곳이 여기라는 것이 보인다.
 */
@Composable
internal fun GreenhouseBanner(
    title: String,
    summary: String,
    action: String,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(GardenPalette.Night, GreenhouseInk.Dusk)))
            .drawBehind { drawGlassHouse() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Text(summary, modifier = Modifier.testTag(GreenhouseTags.COUNT), color = GreenhouseInk.Lavender, fontSize = 14.sp)
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .heightIn(min = GardenDimens.MinTouch)
                    .clip(RoundedCornerShape(50))
                    .background(if (enabled) GardenPalette.Sun else GardenPalette.Locked)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onAction)
                    .padding(horizontal = 18.dp)
                    .testTag(GreenhouseTags.NEW),
                contentAlignment = Alignment.Center,
            ) {
                Text(action, color = if (enabled) GardenPalette.OnSun else GardenPalette.OnLocked, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

/** 머리 그림: 오른쪽 아래의 유리집과 그 안의 새싹, 하늘의 별 몇 개. 68 × 76 의 집을 머리의 높이에 맞춰 키운다. */
private fun DrawScope.drawGlassHouse() {
    val s = size.height / 104f
    // 별
    for ((x, y, r) in listOf(Triple(0.52f, 0.2f, 1.6f), Triple(0.66f, 0.42f, 1.2f), Triple(0.93f, 0.14f, 1.8f), Triple(0.45f, 0.62f, 1.1f), Triple(0.6f, 0.82f, 1.4f))) {
        drawCircle(Color(0xB0FFFFFF), r * s, Offset(size.width * x, size.height * y))
    }
    // 땅
    drawRoundRect(Color(0xFF2A2060), Offset(size.width - 150f * s, size.height - 10f * s), Size(150f * s, 20f * s), CornerRadius(10f * s))
    translate(size.width - 104f * s, size.height - 86f * s) {
        scale(s, s, pivot = Offset.Zero) {
            // 불빛
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFE1A3), Color.Transparent), Offset(36f, 44f), 70f), 70f, Offset(36f, 44f))
            val house = Path().apply {
                moveTo(0f, 78f); lineTo(0f, 30f); lineTo(36f, 4f); lineTo(72f, 30f); lineTo(72f, 78f); close()
            }
            drawPath(house, GreenhouseInk.Glass)
            // 유리창 살
            drawLine(GreenhouseInk.Pane, Offset(36f, 6f), Offset(36f, 78f), strokeWidth = 2f)
            drawLine(GreenhouseInk.Pane, Offset(0f, 30f), Offset(72f, 30f), strokeWidth = 2f)
            drawLine(GreenhouseInk.Pane, Offset(0f, 54f), Offset(72f, 54f), strokeWidth = 2f)
            drawLine(GreenhouseInk.Pane, Offset(18f, 30f), Offset(18f, 78f), strokeWidth = 2f)
            drawLine(GreenhouseInk.Pane, Offset(54f, 30f), Offset(54f, 78f), strokeWidth = 2f)
            // 안에서 자라는 것: 보라색 화분과 잎 두 장
            drawRoundRect(GardenPalette.Custom, Offset(26f, 62f), Size(20f, 16f), CornerRadius(3f))
            val stem = Stroke(3f, cap = StrokeCap.Round)
            drawLine(GardenPalette.Leaf, Offset(36f, 62f), Offset(36f, 42f), strokeWidth = 3f, cap = StrokeCap.Round)
            val left = Path().apply { moveTo(36f, 52f); quadraticTo(22f, 50f, 22f, 38f); quadraticTo(34f, 40f, 36f, 52f) }
            val right = Path().apply { moveTo(36f, 46f); quadraticTo(50f, 44f, 50f, 32f); quadraticTo(38f, 34f, 36f, 46f) }
            drawPath(left, GardenPalette.Leaf)
            drawPath(right, Color(0xFF3F9A63))
            drawPath(left, GardenPalette.Leaf, style = stem.let { Stroke(1f) })
            drawPath(house, GreenhouseInk.Lavender, style = Stroke(3f, join = StrokeJoin.Round))
        }
    }
}

/** 아직 정리가 하나도 없을 때: 무엇을 하는 곳인지 세 걸음으로 보여 주고, 첫 카드가 놓일 빈 자리를 그린다. */
@Composable
internal fun GreenhouseEmpty(steps: List<String>, slot: String, onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(GreenhouseInk.Wash)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            steps.forEachIndexed { index, text ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(GardenPalette.Custom).clearAndSetSemantics { },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${index + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Text(text, modifier = Modifier.weight(1f), color = GardenPalette.Ink, fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
        }
        // 첫 카드의 자리. 점선 테두리의 빈 카드이고, 누르면 식 적는 화면이 열린다.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .clip(RoundedCornerShape(14.dp))
                .drawBehind {
                    drawRoundRect(
                        GreenhouseInk.Edge,
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                    )
                }
                .clickable(role = Role.Button, onClick = onStart)
                .padding(16.dp)
                .testTag(GreenhouseTags.EMPTY_SLOT),
            contentAlignment = Alignment.Center,
        ) {
            Text(slot, color = GardenPalette.CustomInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** 목록의 작은 제목: "증명할 것 2", "내 카드 5". 앞에 보라색 점 하나. */
@Composable
internal fun GreenhouseSection(label: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(8.dp)) { drawCircle(GardenPalette.Custom) }
        Text(label, color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = GardenDimens.MinText)
    }
}
