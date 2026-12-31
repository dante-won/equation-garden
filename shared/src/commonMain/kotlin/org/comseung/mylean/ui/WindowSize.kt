package org.comseung.mylean.ui

import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/*
 * 창의 크기에 맞춰 화면을 짜는 데 쓰는 것들.
 *
 * 기기의 종류(폰, 태블릿, 폴더블)나 돌린 방향은 어디에서도 보지 않는다. 창의 폭과 높이(dp)만 본다.
 * 그래서 눕힌 폰, 태블릿, 펼친 폴더블, 화면을 나눠 쓰는 창이 모두 같은 규칙으로 정해진다.
 * 창 크기는 키보드가 올라와도 바뀌지 않으므로, 키보드가 움직이는 동안 배치가 뒤집히지 않는다.
 */

/** 두 칸을 나란히 두려면 창의 폭이 적어도 이만큼은 돼야 한다. 그보다 좁으면 두 칸 모두 폰 세로보다 좁아진다. */
private val SplitMinWidth = 560.dp

/** 창의 높이가 이보다 낮으면 한 줄로 쌓았을 때 위쪽 그림(칠판, 나무)에 남는 높이가 거의 없다(증명 화면의 조립대부터 손패까지가 500dp 안팎이다). */
private val StackMinHeight = 600.dp

/** 창의 폭이 이만큼 넓으면 높이가 넉넉해도 나란히 둔다. 한 줄로 쌓으면 옆으로 늘어나기만 한다. */
private val SplitAlwaysWidth = 840.dp

/** 창의 크기(dp). */
@Composable
internal fun windowDpSize(): DpSize {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(size.width.toDp(), size.height.toDp()) }
}

/** 증명 화면에서 칠판을 옆에 따로 둘 만큼 넓은 창인가([splitsBoard]). */
@Composable
internal fun isWideWindow(): Boolean = windowDpSize().let { splitsBoard(it.width, it.height) }

/** 창의 높이가 한 줄로 쌓기에 모자란가(눕힌 폰). 이런 창에서는 높이를 아끼는 쪽으로 배치한다. */
@Composable
internal fun isShortWindow(): Boolean = windowDpSize().height < StackMinHeight

/** 낮고 넓은 창인가(눕힌 폰). 아래에 붙이던 시트를 옆에 세운다. */
@Composable
internal fun isLowWideWindow(): Boolean = windowDpSize().let { it.width >= SplitMinWidth && it.height < StackMinHeight }

/** 옆에 세운 시트의 폭: 창 폭의 2/5, 300dp 와 420dp 사이. */
@Composable
internal fun sideSheetWidth(): Dp = (windowDpSize().width * 0.4f).coerceIn(300.dp, 420.dp)

/** 폭 [width], 높이 [height] 인 창에서 칠판을 옆에 따로 두는가. */
internal fun splitsBoard(width: Dp, height: Dp): Boolean =
    width >= SplitMinWidth && (height < StackMinHeight || width >= SplitAlwaysWidth)

/**
 * 큰 화면에서 화면 전체를 키우는 배율. 창의 짧은 변(dp)으로 정한다: 480dp 까지는 1(폰은 그대로),
 * 그 뒤로 조금씩 커져 960dp 에서 1.3 이 된다. 폰 기준으로 잡은 글자(13sp)와 단추가 태블릿에서는 멀리서 보기에 작다.
 */
internal fun windowScale(width: Dp, height: Dp): Float {
    val short = minOf(width, height)
    return 1f + ((short - ScaleFrom) / (ScaleFull - ScaleFrom)).coerceIn(0f, 1f) * (ScaleMost - 1f)
}

private val ScaleFrom = 480.dp
private val ScaleFull = 960.dp
private const val ScaleMost = 1.3f

/**
 * [content] 를 창 크기에 맞는 배율([windowScale])로 그린다. 밀도를 키우므로 글자와 단추, 여백이 함께 커지고,
 * 안쪽에서 재는 창 크기(dp)는 그만큼 작아진다(1280×800dp 의 태블릿이 1.2 배에서는 1067×667dp 의 창처럼 배치된다).
 */
@Composable
internal fun ScaledToWindow(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val size = windowDpSize()
    val scale = windowScale(size.width, size.height)
    // 배율이 1 이어도 같은 꼴로 감싼다. 창 크기가 바뀌어 배율이 1 을 넘나들 때 안쪽의 상태가 버려지지 않는다.
    val scaled = remember(density, scale) { Density(density.density * scale, density.fontScale) }
    CompositionLocalProvider(LocalDensity provides scaled, content = content)
}
