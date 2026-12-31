package org.comseung.mylean.ui.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.Board
import org.comseung.mylean.core.game.ExprText
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.ExprPath
import org.comseung.mylean.core.model.expr.Kinds
import org.comseung.mylean.core.model.expr.Written
import org.comseung.mylean.core.model.expr.write
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.engine.api.ExprNode

/**
 * 칠판의 식을 어떤 표기로 적을지. 증명 화면 바깥([ProofRoute])에서 저장된 설정을 읽어 내려 준다.
 * [onToggle] 이 없으면(미리 보기, 테스트) 전환 단추가 나오지 않고 늘 지금 표기(`^`, `*`)다.
 *
 * 바뀌는 것은 눈에 보이는 것뿐이다. Lean 과 주고받는 글, 둔 수의 기록, 입력창은 언제나 `^` 와 `*` 다.
 */
class MathView(val pretty: Boolean = false, val onToggle: (() -> Unit)? = null)

val LocalMathView = compositionLocalOf { MathView() }

/**
 * 칠판 오른쪽 위 구석의 작은 단추. 켜면 지수는 올려 적고 문자 사이의 곱은 붙여 적는다. 고른 쪽은 다음에도 그대로다.
 * 인벤토리 머리에도 같은 단추가 있다([light] 는 밝은 바탕 위의 모양). 설정 탭의 스위치까지 셋이 값 하나를 바꾼다.
 */
@Composable
fun MathToggle(modifier: Modifier = Modifier, light: Boolean = false, tag: String = ProofTags.MATH_VIEW) {
    val view = LocalMathView.current
    val onToggle = view.onToggle ?: return
    val label = stringResource(if (view.pretty) Res.string.math_view_plain else Res.string.math_view_pretty)
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            // 칠판 위의 것은 누르는 자리를 낮게 잡는다. 바로 아래가 목표 식이라 그 자리 누르기를 가로채지 않게 한다.
            .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = if (light) GardenDimens.MinTouch else 32.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = label; selected = view.pretty }
            .testTag(tag),
        contentAlignment = if (light) Alignment.Center else Alignment.TopEnd,
    ) {
        Text(
            "x²",
            modifier = Modifier
                .background(
                    when {
                        view.pretty -> GardenPalette.Sun
                        light -> Color.White
                        else -> GardenPalette.DeepChip
                    },
                    shape,
                )
                .border(BorderStroke(if (light) 1.5.dp else 1.dp, GardenPalette.Sun.copy(alpha = if (view.pretty) 1f else 0.6f)), shape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            color = when {
                view.pretty -> GardenPalette.OnSun
                light -> GardenPalette.Ink
                else -> GardenPalette.OnDeep
            },
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
    }
}

/**
 * 칠판에 적을 식 하나. [expr] 은 서버가 보낸 트리에서 만든 것이고([Board.expr]), 믿을 수 없으면 null 이다.
 * 그때는 Lean 의 글 [text] 를 그대로 적고 자리는 칠하지 않는다.
 */
class BoardExpr(val text: String, val expr: Expr?) {
    constructor(text: String, tree: ExprNode?) : this(text, Board.expr(text, tree))

    /**
     * [pretty] 표기로 적은 글. [places] 는 고를 수 있는 자리다: 붙여 적은 곱에는 곱 전체를 누를 글자가 없어서,
     * 곱과 그 안의 수가 함께 고를 자리이면 그 곱은 가운뎃점으로 적는다.
     */
    fun written(pretty: Boolean, places: List<ExprPath> = emptyList()): Written =
        expr?.let { Board.write(it, pretty, places) } ?: Written(Kinds.inText(text), emptyList())

    /** [path] 의 하위 식만 따로 적은 것(자리 단추의 글). 그런 자리가 없으면 null. */
    fun part(path: ExprPath, pretty: Boolean): Written? = expr?.let { Board.at(it, path) }?.write(pretty, kinds = true)
}

/**
 * 카드의 식, 지도 미리보기처럼 서버의 트리 없이 글로만 있는 식 [text] 를 지금 고른 표기로 적는다.
 * 예쁜 표기는 글을 읽어 만든 트리로 적는데, 그 트리를 다시 쓴 모양이 원문과 같을 때만 믿는다([Board.expr]).
 * 읽지 못하면 원문을 그대로 적는다. 틀린 식을 그리는 일은 없다.
 * [small] 은 글자가 작은 곳(카드)이다: 지수를 거의 줄이지 않고 올리기만 한다.
 */
@Composable
fun mathText(text: String, small: Boolean = true): AnnotatedString {
    val pretty = LocalMathView.current.pretty
    return remember(text, pretty, small) { mathText(text, pretty, small) }
}

fun mathText(text: String, pretty: Boolean, small: Boolean = true): AnnotatedString {
    val expr = if (pretty) Board.expr(text, null) else null
    return if (expr == null) AnnotatedString(ExprText.forDisplay(Kinds.inText(text))) else buildAnnotatedString { appendMath(expr.write(pretty = true, kinds = true), small) }
}

/**
 * [written] 을 [AnnotatedString] 에 이어 적는다. 올려 적을 곳은 작게 올리고, 줄이 곱이나 `succ k` 사이에서 갈라지지 않게 한다.
 * 적은 글이 시작하는 자리를 돌려준다. [Written.range] 의 범위에 이만큼 더하면 이 글 안의 자리다.
 */
fun AnnotatedString.Builder.appendMath(written: Written, small: Boolean = false): Int {
    val shift = length
    append(ExprText.forDisplay(written.text))
    for (r in written.raised) {
        val style = if (small) (if (r.level == 1) SMALL_RAISED else SMALL_RAISED_TWICE) else (if (r.level == 1) RAISED else RAISED_TWICE)
        addStyle(style, shift + r.start, shift + r.end)
    }
    return shift
}

/** 지수. 목표 식(21sp)에서는 줄여도 15sp 다. 줄 높이 안에서만 올린다. */
private val RAISED = SpanStyle(fontSize = 0.72.em, baselineShift = BaselineShift(0.55f))

/** 지수의 지수. 목표 식에서 13sp 다. */
private val RAISED_TWICE = SpanStyle(fontSize = 0.62.em, baselineShift = BaselineShift(1.05f))

/** 가정 칩과 자리 단추처럼 글자가 이미 가장 작은 곳(13sp)의 지수. 거의 줄이지 않고 올리기만 한다. */
private val SMALL_RAISED = SpanStyle(fontSize = 0.9.em, baselineShift = BaselineShift(0.4f))

private val SMALL_RAISED_TWICE = SpanStyle(fontSize = 0.85.em, baselineShift = BaselineShift(0.75f))
