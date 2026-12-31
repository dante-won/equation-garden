package org.comseung.mylean.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 카드 한 장. 맨 위 띠에 종류와 출신, 그 아래 Lean 이름과 식.
 * 띠 색([color])으로 종류를 구분한다. [dim] 이면 지금 목표에 맞지 않는 카드다(넣을 수는 있다).
 * [ruled] 는 규칙 카드(증명하지 않고 받는 정의)다. 색만으로 구분하지 않도록 띠 아래의 테두리를 두 겹으로 그린다.
 */
@Composable
fun GardenCard(
    kind: String,
    origin: String,
    name: String,
    statement: String,
    color: Color,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    ruled: Boolean = false,
    width: Dp = GardenDimens.CardWidth,
    nameSize: TextUnit = GardenDimens.MinText,
    statementSize: TextUnit = GardenDimens.MinText,
    statementLines: Int = Int.MAX_VALUE,
) = GardenCard(kind, origin, name, AnnotatedString(statement), color, modifier, dim, ruled, width, nameSize, statementSize, statementLines)

/** 식을 꾸며 적은 카드(올려 적은 지수). 나머지는 위와 같다. */
@Composable
fun GardenCard(
    kind: String,
    origin: String,
    name: String,
    statement: AnnotatedString,
    color: Color,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    ruled: Boolean = false,
    width: Dp = GardenDimens.CardWidth,
    nameSize: TextUnit = GardenDimens.MinText,
    statementSize: TextUnit = GardenDimens.MinText,
    /** 식을 몇 줄까지 적을지. 넘으면 … 로 끊는다. 손패의 카드는 키가 정해져야 칠판이 눌리지 않는다. */
    statementLines: Int = Int.MAX_VALUE,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .width(width)
            .alpha(if (dim) 0.38f else 1f)
            .clip(shape)
            .background(GardenPalette.Panel)
            .border(2.dp, color, shape)
            // 규칙 카드의 안쪽 테두리는 내용 위에 덧그린다. 예전에는 내용을 3dp 안으로 들이고 그 둘레에 그려서, 색 띠와
            // 바깥 테두리 사이에 바탕색이 1dp 드러났고(어두운 테마에서 눈에 띈다) 띠의 네모난 모서리가 둥근 안쪽 테두리 밖으로 나왔다.
            // 띠는 바깥 테두리까지 닿고, 띠와 같은 색인 안쪽 테두리는 띠 위에서는 보이지 않고 그 아래에서만 두 겹으로 보인다.
            .then(
                if (ruled) {
                    Modifier.drawWithContent {
                        drawContent()
                        val inset = 3.5.dp.toPx()
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(8.5.dp.toPx()),
                            style = Stroke(1.dp.toPx()),
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        // 띠: 왼쪽에 종류, 오른쪽에 출신. 종류가 띠의 절반보다 긴 언어(영어의 Theorem, Hypothesis)에서는
        // 출신이 설 자리가 없어 "…" 만 남으므로 아랫줄로 내린다. 한국어처럼 종류가 짧으면 전과 같이 한 줄이다.
        Layout(
            content = {
                Text(kind, color = Color.White, fontSize = GardenDimens.MinText, maxLines = 1)
                Text(origin, color = Color.White, fontSize = GardenDimens.MinText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.fillMaxWidth().background(color).padding(horizontal = 8.dp, vertical = 2.dp),
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val kindText = measurables[0].measure(loose)
            // 종류가 짧아도 출신이 그 옆에 다 들어가지 않으면 아랫줄로 내린다. 손패의 좁은 카드에서 "정리" 옆의
            // "거듭제곱 10" 이 "거듭제곱 …" 로 잘리고 종류에 붙어 보였다. 겨우 들어가도 사이가 3dp 가 안 되면 한 낱말처럼 읽히므로
            // (일본어의 "ルールルール") 그것도 내린다. 넉넉히 들어가는 띠("정리 곱셈 5", "규칙 규칙")는 전과 같이 한 줄이다.
            val originWidth = measurables[1].maxIntrinsicWidth(constraints.maxHeight)
            val fits = kindText.width + 3.dp.roundToPx() + originWidth <= constraints.maxWidth
            val stacked = origin.isNotEmpty() && constraints.hasBoundedWidth && (kindText.width * 2 > constraints.maxWidth || !fits)
            val room = if (stacked || !constraints.hasBoundedWidth) loose else loose.copy(maxWidth = (constraints.maxWidth - kindText.width).coerceAtLeast(0))
            val originText = measurables[1].measure(room)
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else kindText.width + originText.width
            val height = if (stacked) kindText.height + originText.height else maxOf(kindText.height, originText.height)
            layout(width, height) {
                kindText.placeRelative(0, 0)
                if (stacked) originText.placeRelative(0, kindText.height) else originText.placeRelative(width - originText.width, 0)
            }
        }
        // 긴 이름은 밑줄 뒤에서 줄이 바뀌게 그린다. 읽어 주는 글과 테스트가 보는 글은 원문이다.
        Text(
            name.breakAfterUnderscores(),
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp).clearAndSetSemantics { text = AnnotatedString(name) },
            color = GardenPalette.Ink,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = nameSize,
            lineHeight = nameSize * 1.25f,
        )
        Text(
            statement,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
            color = GardenPalette.InkSoft,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = statementSize,
            lineHeight = statementSize * 1.3f,
            maxLines = statementLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 식을 쓰는 글자 크기 가운데 가장 큰 것: 목표 식. */
val GoalTextSize = 21.sp
