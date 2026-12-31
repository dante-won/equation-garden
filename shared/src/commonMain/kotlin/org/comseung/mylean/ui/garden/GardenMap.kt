package org.comseung.mylean.ui.garden

import org.comseung.mylean.ui.windowDpSize
import org.comseung.mylean.ui.isShortWindow
import org.comseung.mylean.platform.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.garden.BoardSummary
import org.comseung.mylean.core.game.garden.LanternState
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.TreeSummary
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.TreeId
import org.comseung.mylean.core.ui.GardenDimens

/*
 * 정원 지도: 나무를 고르는 바깥 화면(docs/DOMAIN-TREES-DESIGN.md 3절). 분야 하나가 나무 한 그루이고,
 * 나무를 고르면 정원이 그 나무의 월드 나무로 바뀐다. 정원 위에 덮어 띄우고, 고르거나 닫으면 걷힌다.
 */

/** 나무마다 잎 색이 다르다. 표에 없는 나무는 자연수 나무의 초록이다. */
internal data class Foliage(val shade: IntArray, val light: IntArray, val sunShade: Int, val sunLight: Int)

internal val NAT_FOLIAGE = Foliage(
    shade = intArrayOf(0x17413f, 0x1f5148, 0x2a6955), light = intArrayOf(0x1f5148, 0x2a6955, 0x3c8465),
    sunShade = 0x3f8f63, sunLight = 0x63b582,
)

/** 대수 나무는 따뜻한 연둣빛 잎이다. 정원 지도에서도, 들어간 뒤에도 어느 나무인지 색으로 안다. */
internal val ALGEBRA_FOLIAGE = Foliage(
    shade = intArrayOf(0x3d5a1e, 0x4f7326, 0x668f30), light = intArrayOf(0x4f7326, 0x668f30, 0x86ad42),
    sunShade = 0x86b445, sunLight = 0xb5d96a,
)

/** 논리 나무는 자줏빛 잎이다. */
internal val LOGIC_FOLIAGE = Foliage(
    shade = intArrayOf(0x5a2440, 0x73304f, 0x8f4062), light = intArrayOf(0x73304f, 0x8f4062, 0xb05a7e),
    sunShade = 0xb8608a, sunLight = 0xe08fb0,
)

/** 소수 나무는 가을빛 잎이다. */
internal val PRIME_FOLIAGE = Foliage(
    shade = intArrayOf(0x6b3a14, 0x86501c, 0xa56a24), light = intArrayOf(0x86501c, 0xa56a24, 0xc78a36),
    sunShade = 0xd09a3c, sunLight = 0xf0c868,
)

/** 미적분 나무는 붉은 단풍잎이다. */
internal val CALCULUS_FOLIAGE = Foliage(
    shade = intArrayOf(0x6b2a22, 0x86352a, 0xa44434), light = intArrayOf(0x86352a, 0xa44434, 0xc25e48),
    sunShade = 0xd0735a, sunLight = 0xf0a58c,
)

/** 확률 나무는 보랏빛 잎이다. */
internal val PROB_FOLIAGE = Foliage(
    shade = intArrayOf(0x3a2a6b, 0x4b3786, 0x5f48a4), light = intArrayOf(0x4b3786, 0x5f48a4, 0x7a62c2),
    sunShade = 0x8870d0, sunLight = 0xb8a4f0,
)

/** 실수 나무는 청록빛 잎이다. */
internal val REAL_FOLIAGE = Foliage(
    shade = intArrayOf(0x14504c, 0x1b6660, 0x248078), light = intArrayOf(0x1b6660, 0x248078, 0x349c92),
    sunShade = 0x45b0a4, sunLight = 0x86dccf,
)

/** 선형대수 나무는 푸른 잎이다. */
internal val LINEAR_FOLIAGE = Foliage(
    shade = intArrayOf(0x1c3f66, 0x25527f, 0x30699c), light = intArrayOf(0x25527f, 0x30699c, 0x4688bd),
    sunShade = 0x4f96c8, sunLight = 0x86c4ec,
)

internal fun foliageOf(tree: TreeId): Foliage = when (tree) {
    "algebra" -> ALGEBRA_FOLIAGE
    "logic" -> LOGIC_FOLIAGE
    "prime" -> PRIME_FOLIAGE
    "linear" -> LINEAR_FOLIAGE
    "calculus" -> CALCULUS_FOLIAGE
    "prob" -> PROB_FOLIAGE
    "real" -> REAL_FOLIAGE
    else -> NAT_FOLIAGE
}

/** 정원 지도의 한 줄에 세우는 나무 수. 셋까지는 한 줄이고, 넷은 둘씩 나눈다. */
internal fun treesPerRow(trees: Int): Int = if (trees == 4) 2 else 3

/**
 * 폭 [width] 인 창에서 한 줄에 세울 나무 수. 좁은 창(폰)에서는 [treesPerRow] 그대로다.
 * 넓으면 들어가는 만큼 세우되 줄마다 수가 고르게 나눈다(일곱 그루에 여섯 자리면 6+1 이 아니라 4+3).
 * [flat] 은 누운 카드(한 장에 260dp)다.
 */
internal fun treesPerRow(trees: Int, width: Dp, flat: Boolean): Int {
    val base = treesPerRow(trees)
    val fit = ((width - 24.dp) / (if (flat) 260.dp else 172.dp)).toInt()
    if (fit <= base || trees <= base) return if (flat) minOf(base, maxOf(fit, 1)) else base
    val rows = (trees + fit - 1) / fit
    return (trees + rows - 1) / rows
}

/** 나무 이름을 화면에 적는 꼴: `자연수 나무`. 이름이 비어 있으면(견본 콘텐츠) 정원 제목을 쓴다. */
@Composable
internal fun treeTitle(name: String): String =
    if (name.isBlank()) stringResource(Res.string.garden_title) else stringResource(Res.string.garden_tree_title, name)

/**
 * 정원 지도. [trees] 를 나란히 세우고, 지금 보고 있는 나무([current])에는 "지금 여기"를 단다.
 * 잠긴 나무도 고를 수 있다: 들어가면 잠긴 등불과 여는 조건이 보인다.
 *
 * @param fresh 방금 처음 열린 나무. 지도가 저절로 떴을 때 그 나무를 알린다.
 */
@Composable
fun GardenMap(
    trees: List<TreeSummary>,
    current: TreeId,
    sky: Sky,
    onPick: (TreeId) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    skyInset: Dp = 0.dp,
    fresh: Set<TreeId> = emptySet(),
    /** 나무들 아래에 따로 서는 표 월드(자연수+). 나무가 아니라서 고르면 정원이 바뀌지 않고 표의 화면으로 간다. */
    boards: List<BoardSummary> = emptyList(),
    onPickBoard: (String) -> Unit = {},
) {
    BackHandler(onBack = onClose)
    val appear = rememberAppear()
    val ground = rgb(sky.hills[2])
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = appear.value }
            .background(Brush.verticalGradient(colorStops = sky.stops()))
            // 뒤의 정원이 눌리지 않게 빈 곳의 탭을 여기서 받는다.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .testTag("garden:map_of_trees"),
    ) {
        // 아래의 땅. 나무들이 같은 땅에 서 있다.
        Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(72.dp).background(ground))
        Column(modifier = Modifier.fillMaxSize().padding(top = skyInset)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.garden_map_title),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Box(
                    modifier = Modifier
                        .height(GardenDimens.MinTouch)
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = onClose)
                        .testTag("garden:map_close"),
                    contentAlignment = Alignment.Center,
                ) {
                    SkyChip(stringResource(Res.string.action_close))
                }
            }
            val newly = trees.filter { it.id in fresh && it.id != Tree.NAT }
            val newBoards = boards.filter { it.id in fresh }
            Text(
                when {
                    newly.isNotEmpty() -> stringResource(Res.string.garden_map_new_tree, newly.joinToString(", ") { it.name })
                    newBoards.isNotEmpty() -> stringResource(Res.string.garden_map_new_board, newBoards.joinToString(", ") { it.name })
                    else -> stringResource(Res.string.garden_map_hint)
                },
                color = if (newly.isEmpty() && newBoards.isEmpty()) GardenInk.Caption else GardenInk.Bright,
                fontSize = GardenDimens.MinText,
                fontWeight = if (newly.isEmpty() && newBoards.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp).testTag("garden:map_hint"),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // 한 줄에 셋까지 세운다. 나무가 넷이면 둘씩 두 줄이고, 그보다 많으면 셋씩 끊는다.
                // 카드의 높이는 그 줄의 가장 긴 카드에 맞춘다. 이름이 세 줄인 카드("Natural Numbers tree")가 있어도 나무들이 같은 높이에 선다.
                // 마지막 줄이 덜 차면(일곱 그루의 셋째 줄은 한 그루) 빈 자리를 양옆에 두어 카드가 다른 줄과 같은 폭으로 선다.
                // 창이 넓으면 한 줄에 더 세운다(카드 하나에 172dp). 낮은 창(눕힌 폰)에서는 세운 카드가 창보다 높아
                // 이름이 화면 밖으로 나가므로, 그림을 왼쪽에 둔 누운 카드로 바꾼다.
                val window = windowDpSize()
                val flat = isShortWindow()
                val perRow = treesPerRow(trees.size, window.width, flat)
                for (row in trees.chunked(perRow)) {
                    val empty = (perRow - row.size) / 2f
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    ) {
                        if (empty > 0f) Spacer(Modifier.weight(empty))
                        for (tree in row) {
                            TreeCard(
                                tree = tree,
                                here = tree.id == current,
                                narrow = perRow >= 3,
                                sky = sky,
                                onClick = { onPick(tree.id) },
                                modifier = Modifier.weight(1f).widthIn(max = if (flat) 320.dp else 220.dp).fillMaxHeight(),
                                flat = flat,
                            )
                        }
                        if (empty > 0f) Spacer(Modifier.weight(empty))
                    }
                }
                for (board in boards) BoardCard(board, fresh = board.id in fresh, onClick = { onPickBoard(board.id) })
                }
            }
        }
    }
}

@Composable
private fun TreeCard(
    tree: TreeSummary,
    here: Boolean,
    narrow: Boolean,
    sky: Sky,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 누운 카드: 그림이 왼쪽, 글이 오른쪽. 낮은 창에서 쓴다. */
    flat: Boolean = false,
) {
    val shape = RoundedCornerShape(20.dp)
    val title = treeTitle(tree.name)
    val caption = if (tree.open) {
        // 나무가 셋이면 카드가 좁아 "월드 5 / 14 · ★ 59" 가 숫자 하나만 다음 줄로 넘어간다. 가운뎃점에서 두 줄로 나눈다.
        stringResource(Res.string.garden_map_progress, tree.worldsDone, tree.worlds, tree.stars)
            .let { if (narrow && !flat) it.replace(" · ", "\n") else it }
    } else {
        tree.lockedReason.ifBlank { stringResource(Res.string.garden_locked) }
    }
    val frame = modifier
            .clip(shape)
            // 낮 하늘은 지평선 쪽이 옅어 흰 글이 묻힌다. 카드에 어두운 바탕을 깔아 어느 하늘에서도 글이 읽힌다.
            .background(if (here) Color(0x66102A3A) else Color(0x4D102A3A))
            .border(if (here) 2.dp else 1.dp, if (here) Color.White else Color(0x4DFFFFFF), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title. ${caption.replace('\n', ' ')}"
                selected = here
            }
            .testTag("garden:tree:${tree.id}")
            .padding(horizontal = 10.dp, vertical = 12.dp)
    if (flat) {
        Row(modifier = frame, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(modifier = Modifier.height(84.dp).aspectRatio(MINI_WIDTH / MINI_HEIGHT)) { drawMiniTree(tree, sky) }
            Column {
                if (here) Text(stringResource(Res.string.garden_map_here), color = GardenInk.Bright, fontSize = GardenDimens.MinText, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(title, color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, style = LocalTextStyle.current.copy(shadow = CardTextShadow))
                Text(
                    caption, color = Color.White.copy(alpha = 0.92f), fontSize = GardenDimens.MinText, lineHeight = 18.sp,
                    style = LocalTextStyle.current.copy(shadow = CardTextShadow), modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        return
    }
    Column(
        modifier = frame,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 자리는 늘 잡아 둔다. 두 카드의 나무가 같은 높이에 선다.
        Text(
            if (here) stringResource(Res.string.garden_map_here) else "",
            color = GardenInk.Bright,
            fontSize = GardenDimens.MinText,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(MINI_WIDTH / MINI_HEIGHT)) {
            drawMiniTree(tree, sky)
        }
        // 이름이 두 줄이 되는 언어(영어)도 있고, 잠긴 까닭은 두세 줄이 된다.
        // 이름과 아래 글을 한 덩이로 묶어 높이를 맞추면 두 카드의 바닥이 나란하다.
        Column(
            modifier = Modifier.padding(top = 6.dp).heightIn(min = 82.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                title,
                color = Color.White,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = CardTextShadow),
            )
            Text(
                caption,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = GardenDimens.MinText,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = CardTextShadow),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * 표 월드(자연수+)의 자리: 나무들 아래에 가로로 긴 카드 하나. 나무가 아니라 판의 표라서 작은 표 그림을 단다.
 * 잠겨 있어도 누를 수 있다. 들어가면 판들이 흐리게 보이고 여는 조건이 적혀 있다.
 */
@Composable
private fun BoardCard(board: BoardSummary, fresh: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val caption = if (board.open) stringResource(Res.string.garden_map_board_progress, board.cleared, board.total, board.stars)
    else stringResource(Res.string.garden_map_board_locked, board.gatesDone, board.gates)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 684.dp)
            .clip(shape)
            .background(Color(0x4D102A3A))
            .border(if (fresh) 2.dp else 1.dp, if (fresh) GardenInk.Bright else Color(0x4DFFFFFF), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${board.name}. $caption" }
            .testTag("garden:board:${board.id}")
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(modifier = Modifier.height(44.dp).aspectRatio(1f)) { drawMiniBoard(board) }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                board.name,
                color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(shadow = CardTextShadow),
            )
            Text(
                stringResource(Res.string.garden_map_board_note),
                color = Color.White.copy(alpha = 0.92f), fontSize = GardenDimens.MinText, lineHeight = 18.sp,
                style = LocalTextStyle.current.copy(shadow = CardTextShadow),
            )
        }
        Text(
            caption,
            color = if (board.open) GardenInk.Bright else Color.White.copy(alpha = 0.92f),
            fontSize = GardenDimens.MinText, lineHeight = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End,
            style = LocalTextStyle.current.copy(shadow = CardTextShadow),
        )
    }
}

/** 표 그림: 세 줄 네 칸의 작은 등불. 깬 판의 비율만큼 앞에서부터 켠다. 잠긴 표는 모두 어둡다. */
private fun DrawScope.drawMiniBoard(board: BoardSummary) {
    val columns = 4
    val rows = 3
    val cells = columns * rows
    val lit = if (!board.open || board.total == 0) 0 else if (board.cleared == 0) 0 else maxOf(1, board.cleared * cells / board.total)
    val step = size.width / columns
    val r = step * 0.3f
    val top = (size.height - step * rows) / 2f
    for (i in 0 until cells) {
        val centre = Offset(step * (i % columns + 0.5f), top + step * (i / columns + 0.5f))
        when {
            !board.open -> {
                drawCircle(GardenInk.LockedFill, r, centre)
                drawCircle(GardenInk.LockedRim, r, centre, style = Stroke(1.2f))
            }
            i < lit -> drawCircle(GardenInk.Warm, r, centre)
            else -> {
                drawCircle(GardenInk.OpenFill, r, centre)
                drawCircle(Color.White, r, centre, style = Stroke(1.4f))
            }
        }
    }
}

/** 카드 글의 옅은 그림자. 밝은 하늘 위에서 글자의 가장자리를 세운다. */
private val CardTextShadow = Shadow(color = Color(0x99000000), offset = Offset(0f, 1f), blurRadius = 4f)

private const val MINI_WIDTH = 120f
private const val MINI_HEIGHT = 150f

/** 작은 나무의 잎 뭉치: 가운데 x, y, 반지름, 색 띠. */
private val MINI_LEAVES = listOf(
    floatArrayOf(60f, 52f, 40f, 0f), floatArrayOf(32f, 70f, 26f, 1f), floatArrayOf(88f, 70f, 26f, 1f),
    floatArrayOf(46f, 36f, 24f, 2f), floatArrayOf(76f, 34f, 24f, 2f), floatArrayOf(60f, 82f, 24f, 1f),
)

/** 작은 나무에 등불을 다는 자리, 아래에서 위로. 월드가 이보다 많으면 남는 것은 달지 않는다. */
private val MINI_LANTERNS = listOf(
    60f to 118f, 60f to 96f, 40f to 82f, 80f to 82f, 60f to 72f, 28f to 64f, 92f to 64f,
    46f to 54f, 74f to 54f, 60f to 42f, 36f to 38f, 84f to 38f, 50f to 24f, 70f to 24f, 60f to 12f,
)

private val miniTrunk = Path().apply {
    moveTo(54f, 146f); cubicTo(56f, 124f, 58f, 108f, 56f, 86f); lineTo(64f, 86f); cubicTo(63f, 108f, 65f, 124f, 67f, 146f); close()
}

/** 지도에 서는 작은 나무. 잠긴 나무는 어둡게 두고, 등불은 월드의 상태대로 켠다. */
private fun DrawScope.drawMiniTree(tree: TreeSummary, sky: Sky) {
    val frame = Frame(minOf(size.width / MINI_WIDTH, size.height / MINI_HEIGHT), 0f, 0f)
        .let { it.copy(originX = (size.width - MINI_WIDTH * it.scale) / 2f, originY = size.height - MINI_HEIGHT * it.scale) }
    val foliage = foliageOf(tree.id)
    val sun = if (tree.open) sky.daylight * 0.6f else 0f
    val dim = if (tree.open) 1f else 0.55f
    for (leaf in MINI_LEAVES) {
        val band = leaf[3].toInt()
        val shade = rgb(Sky.mix(foliage.shade[band], foliage.sunShade, sun)).copy(alpha = dim)
        val light = rgb(Sky.mix(foliage.light[band], foliage.sunLight, sun)).copy(alpha = dim)
        drawCircle(shade, leaf[2] * frame.scale, frame.at(leaf[0], leaf[1]))
        drawCircle(light, leaf[2] * 0.7f * frame.scale, frame.at(leaf[0] - leaf[2] * 0.2f, leaf[1] - leaf[2] * 0.22f))
    }
    // 땅 한 줄과 줄기
    drawLine(
        Color(0xFF6FAE86).copy(alpha = 0.7f * dim), frame.at(20f, 146f), frame.at(100f, 146f),
        strokeWidth = 3f * frame.scale, cap = StrokeCap.Round,
    )
    withTransform({
        translate(frame.originX, frame.originY)
        scale(frame.scale, frame.scale, pivot = Offset.Zero)
    }) {
        drawPath(miniTrunk, Color(0xFF35262F).copy(alpha = if (tree.open) 1f else 0.8f))
    }
    tree.lanterns.take(MINI_LANTERNS.size).forEachIndexed { i, state ->
        val (x, y) = MINI_LANTERNS[i]
        val centre: Offset = frame.at(x, y)
        val r = 5.5f * frame.scale
        when (state) {
            LanternState.DONE -> {
                drawCircle(GardenInk.Warm.copy(alpha = 0.25f), r * 1.9f, centre)
                drawCircle(GardenInk.Warm, r, centre)
            }
            LanternState.NOW -> {
                drawCircle(GardenInk.Bright.copy(alpha = 0.3f), r * 2.1f, centre)
                drawCircle(GardenInk.BrightFill, r, centre)
                drawCircle(GardenInk.BrightRim, r, centre, style = Stroke(1.6f * frame.scale))
            }
            LanternState.OPEN -> {
                drawCircle(GardenInk.OpenFill, r, centre)
                drawCircle(Color.White, r, centre, style = Stroke(1.4f * frame.scale))
            }
            LanternState.LOCKED -> {
                drawCircle(GardenInk.LockedFill, r, centre)
                drawCircle(GardenInk.LockedRim, r, centre, style = Stroke(1.2f * frame.scale))
            }
        }
    }
}
