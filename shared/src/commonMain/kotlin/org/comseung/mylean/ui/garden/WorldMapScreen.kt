package org.comseung.mylean.ui.garden

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import org.comseung.mylean.ui.sideSheetWidth
import org.comseung.mylean.ui.isLowWideWindow
import org.comseung.mylean.ui.proof.mathText
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clipToBounds
import org.comseung.mylean.ui.proof.rubberBand
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.garden.LanternState
import org.comseung.mylean.core.game.garden.MAX_DIFFICULTY
import org.comseung.mylean.core.game.garden.Scenery
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.StageLantern
import org.comseung.mylean.core.game.garden.StagePreview
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/**
 * 지도 위쪽 막대의 제목과 제한 모드 스위치. 스위치가 먼저 자리를 받고 제목이 남는 폭을 쓴다.
 * Row 에 그대로 두면 번역된 스위치가 길 때 제목이 첫 낱말만 남았다("Welt", "Mundo", "Implication").
 */
@Composable
private fun MapTopBarContent(
    title: @Composable () -> Unit,
    switch: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(content = { Box { title() }; Box { switch() } }, modifier = modifier) { measurables, constraints ->
        val gap = 6.dp.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val sw = measurables[1].measure(loose)
        val swSpace = if (sw.width > 0) sw.width + gap else 0
        val ti = measurables[0].measure(loose.copy(maxWidth = (constraints.maxWidth - swSpace).coerceAtLeast(0)))
        layout(constraints.maxWidth, constraints.maxHeight) {
            ti.placeRelative(0, (constraints.maxHeight - ti.height) / 2)
            sw.placeRelative(constraints.maxWidth - sw.width, (constraints.maxHeight - sw.height) / 2)
        }
    }
}

/**
 * 월드 안의 지도: 덩굴 길을 따라 아래에서 위로 등불이 걸려 있고 보스가 꼭대기에 있다.
 * 등불을 누르면 아래 시트에 그 스테이지의 목표 식, 기준 수, 보상이 미리 보인다.
 */
@Composable
fun WorldMapScreen(
    map: WorldMap,
    worlds: Worlds,
    hour: Float,
    seconds: State<Float?>,
    onBack: () -> Unit,
    onPlay: (Stage) -> Unit,
    modifier: Modifier = Modifier,
    skyInset: Dp = 0.dp,
    /** 풀던 수가 저장되어 있는 판. 이 판의 시트에는 "이어서 하기"와 "처음부터"가 함께 나온다. */
    resumable: Set<StageId> = emptySet(),
    /** 풀던 수를 버리고 처음부터 연다. */
    onRestart: (Stage) -> Unit = onPlay,
    /** 제한 모드가 켜져 있는지. null 이면 스위치를 보이지 않는다(덧셈 보스 전). */
    restricted: Boolean? = null,
    onToggleRestricted: (Boolean) -> Unit = {},
    /** 내가 쓴 증명이 남아 있는 판. 이 판의 시트에는 "내 증명" 단추가 나온다. */
    proofs: Set<StageId> = emptySet(),
    onShowProof: (Stage) -> Unit = {},
    onRestrictedHelp: () -> Unit = {},
) {
    val sky = Sky.at(hour)
    var picked by rememberSaveable(map.id) { mutableStateOf<String?>(null) }
    val selected = picked?.takeIf { map.lantern(it) != null } ?: map.focus
    val preview = map.preview(worlds, selected)
    val floor = rgb(mapFloor(sky))

    // 낮고 넓은 창(눕힌 폰)에서는 미리보기 시트를 지도 옆에 세운다. 아래에 붙이면 지도에 남는 높이가 얼마 없다.
    val side = isLowWideWindow()
    val picture: @Composable (Modifier) -> Unit = { place ->
        Box(modifier = place) {
            WorldMapCanvas(map, sky, seconds, selected, onSelect = { picked = it }, modifier = Modifier.fillMaxSize(), topInset = TopBarHeight + skyInset)
            // 긴 지도는 머리글 밑으로 밀려 올라간다. 판 이름이 머리글 글자와 겹치지 않게 하늘 색으로 덮고 아래쪽만 흐리게 푼다.
            if (map.height > Scenery.MAP_HEIGHT) {
                val top = rgb(sky.gradient[0])
                Box(
                    modifier = Modifier.fillMaxWidth().height(TopBarHeight + skyInset + 20.dp)
                        .background(Brush.verticalGradient(0f to top, 0.8f to top, 1f to top.copy(alpha = 0f))),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = skyInset).height(TopBarHeight).padding(start = 6.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val back = stringResource(Res.string.action_back)
                Box(
                    modifier = Modifier
                        .size(GardenDimens.MinTouch)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = back, onClick = onBack)
                        .testTag("map:back")
                        .semantics { contentDescription = back },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("‹", color = Color.White, fontSize = 26.sp)
                }
                MapTopBarContent(
                    modifier = Modifier.weight(1f),
                    title = {
                        Column {
                            Text(
                                stringResource(Res.string.map_title, map.name),
                                color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                stringResource(Res.string.map_progress, map.cleared, map.lanterns.size, map.stars),
                                color = Color(0xFFDDD5F0), fontSize = GardenDimens.MinText,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("map:progress"),
                            )
                        }
                    },
                    switch = { if (restricted != null) RestrictedSwitch(restricted, onToggleRestricted, onHelp = onRestrictedHelp) },
                )
            }
        }
    }
    val sheet: @Composable (Modifier) -> Unit = { place ->
        GardenSheet(behind = floor, modifier = place.testTag("map:sheet"), side = side, topInset = skyInset) {
            if (preview == null) {
                Text(stringResource(Res.string.map_no_stages), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
            } else {
                StageSheet(
                    preview,
                    onStart = { map.lantern(selected)?.let { onPlay(it.stage) } },
                    resumable = selected in resumable,
                    onRestart = { map.lantern(selected)?.let { onRestart(it.stage) } },
                    onShowProof = map.lantern(selected)?.stage?.takeIf { it.id in proofs }?.let { stage -> { onShowProof(stage) } },
                )
            }
        }
    }
    if (side) {
        Row(modifier = modifier.fillMaxSize()) {
            picture(Modifier.weight(1f).fillMaxHeight())
            sheet(Modifier.width(sideSheetWidth()))
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            picture(Modifier.weight(1f).fillMaxWidth())
            sheet(Modifier)
        }
    }
}

/** 시트의 제목 줄 높이. "내 증명" 단추가 있든 없든 같아서, 깬 판과 안 깬 판을 오가도 시트의 높이가 바뀌지 않는다. */
private val SheetTitleRow = 32.dp

@Composable
internal fun StageSheet(
    preview: StagePreview,
    onStart: () -> Unit,
    resumable: Boolean = false,
    onRestart: () -> Unit = onStart,
    /** 이 판에 내가 쓴 증명이 있으면 그것을 여는 일. null 이면 단추를 그리지 않는다. */
    onShowProof: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = SheetTitleRow),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            preview.title,
            color = GardenPalette.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).testTag("map:sheet:title").semantics { heading() },
        )
        // 내 증명: 깬 판의 증명을 지도에서 바로 본다. 아래 단추들은 언어와 모드에 따라 이미 폭을 다 쓰므로
        // (제한 모드의 "Im eingeschränkten Modus spielen") 제목 줄의 오른쪽에 작은 알약으로 둔다.
        if (onShowProof != null) {
            val shape = RoundedCornerShape(50)
            // 높이는 최소값이다. 기기 글자를 키우면 알약도 따라 커진다(고정 높이에서는 글자 아래쪽이 잘렸다).
            // 위아래 여백은 두지 않는다. 한글 한 줄의 높이가 24dp 쯤이라 여백 4dp 씩으로도 알약이 제목 줄보다 1px 커져
            // 깬 판의 시트가 그만큼 높아졌다. 글자는 가운데에 놓이므로 여백 없이도 테두리에 닿지 않는다.
            Box(
                modifier = Modifier
                    .heightIn(min = SheetTitleRow)
                    .clip(shape)
                    .border(1.5.dp, GardenPalette.Line, shape)
                    .clickable(role = Role.Button, onClick = onShowProof)
                    .padding(horizontal = 12.dp)
                    .testTag("map:proof"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(Res.string.map_action_proof),
                    color = GardenPalette.Ink, fontSize = GardenDimens.MinText, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
        }
    }
    Text(
        mathText(preview.target, small = false),
        color = GardenPalette.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace,
        modifier = Modifier.padding(top = 6.dp).testTag("map:sheet:target"),
    )
    // "보상 mul_comm" 의 카드 이름은 Lean 이름이라 고정폭 굵은 글씨로 쓴다.
    val rewardPrefix = GameText["map.fact.reward_prefix"]
    val facts = buildAnnotatedString {
        preview.facts.forEachIndexed { i, fact ->
            if (i > 0) append("    ")
            if (fact.startsWith(rewardPrefix) && !fact.contains("「")) {
                append(rewardPrefix)
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = GardenPalette.Ink)) {
                    append(fact.removePrefix(rewardPrefix))
                }
            } else append(fact)
        }
    }
    Text(
        facts,
        color = GardenPalette.Mute, fontSize = GardenDimens.MinText,
        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp).testTag("map:sheet:facts"),
    )
    if (resumable && preview.canStart) {
        // 풀던 수가 있는 판: 이어서 할지 처음부터 할지 여기서 고른다. 풀던 수 때문에 판이 열리지 않아도 "처음부터"로 빠져나올 수 있다.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GhostButton(stringResource(Res.string.map_action_restart), onClick = onRestart, modifier = Modifier.weight(1f).testTag("map:restart"))
            SunButton(stringResource(Res.string.map_action_resume), onClick = onStart, modifier = Modifier.weight(1f).testTag("map:start"))
        }
    } else {
        SunButton(preview.action, onClick = onStart, enabled = preview.canStart, modifier = Modifier.fillMaxWidth().testTag("map:start"))
    }
}

/** 지도 바닥 쪽의 숲 색. 낮일수록 밝은 초록이다. */
private fun mapFloor(sky: Sky) = Sky.mix(0x1c4a44, 0x2f7a55, sky.daylight * 0.6f)

@Composable
private fun WorldMapCanvas(
    map: WorldMap,
    sky: Sky,
    seconds: State<Float?>,
    selected: StageId?,
    onSelect: (StageId) -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        // 틀은 늘 보통 높이의 그림에 맞춘다. 판이 많아 그림이 더 긴 월드(map.height)는 같은 배율로 그리고 넘치는 만큼 세로로 민다.
        val frame = with(density) {
            Frame.map(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), topInset.toPx(), Scenery.MAP_WIDTH, Scenery.MAP_HEIGHT)
        }
        val overflowPx = ((map.height - Scenery.MAP_HEIGHT) * frame.scale).coerceAtLeast(0f)
        val contentHeight = with(density) { (constraints.maxHeight + overflowPx).toDp() }
        val scroll = rememberScrollState()
        // 들어올 때 지금 할 판이 보이게 맞춘다. 첫 판은 맨 아래에 있으니 긴 지도는 아래쪽에서 시작한다.
        val focusY = map.lantern(map.focus)?.let { frame.y(it.y) }
        // 그 뒤로는 사람이 민 자리를 건드리지 않는다. 판을 고르면 아래 시트의 높이가 달라져(보스의 두 줄 목표) 이 효과가 다시 도는데,
        // 그때마다 지금 할 판으로 되돌리면 방금 고른 등불이 화면 밖으로 나갔다. 고른 등불이 가려졌을 때만 보이는 데까지 민다.
        var placed by remember(map.id) { mutableStateOf(false) }
        val selectedY = selected?.let { map.lantern(it) }?.let { frame.y(it.y) }
        val topPx = with(density) { topInset.toPx() }
        val marginPx = with(density) { 40.dp.toPx() }
        LaunchedEffect(map.id, constraints.maxHeight, overflowPx, selected) {
            if (overflowPx <= 0f) return@LaunchedEffect
            val max = overflowPx.roundToInt()
            if (!placed) {
                if (focusY != null) scroll.scrollTo((focusY - constraints.maxHeight * 0.6f).roundToInt().coerceIn(0, max))
                placed = true
            } else if (selectedY != null) {
                val top = scroll.value + topPx + marginPx
                val bottom = scroll.value + constraints.maxHeight - marginPx
                if (selectedY < top) scroll.scrollTo((selectedY - topPx - marginPx).roundToInt().coerceIn(0, max))
                else if (selectedY > bottom) scroll.scrollTo((selectedY - constraints.maxHeight + marginPx).roundToInt().coerceIn(0, max))
            }
        }
        val main = map.lanterns.take(map.mainCount)
        // 지도는 위아래로 끌린다. 끝에서는(판이 적어 밀 것이 없는 지도에서도) 조금 끌려 왔다가 튕겨 돌아간다.
        // 끌려 온 틈으로는 지도의 위쪽 색과 아래쪽 색이 그대로 이어져 보인다.
        val edges = Brush.verticalGradient(0f to rgb(sky.gradient[0]), 0.5f to rgb(sky.gradient[0]), 0.5f to rgb(mapFloor(sky)), 1f to rgb(mapFloor(sky)))
        Box(modifier = Modifier.fillMaxSize().background(edges).clipToBounds().rubberBand().verticalScroll(scroll).testTag("map:scroll")) {
        Box(modifier = Modifier.fillMaxWidth().height(contentHeight)) {
        Canvas(modifier = Modifier.fillMaxSize().testTag("map:canvas")) {
            val t = seconds.value
            // 위는 정원과 같은 하늘 색, 아래로 갈수록 숲 속이다.
            drawRect(Brush.verticalGradient(listOf(rgb(sky.gradient[0]), rgb(mapFloor(sky)))))
            for (bush in Scenery.map.bushes) {
                drawCircle(Color(0xFF2F7359).copy(alpha = 0.16f), bush.radius * frame.scale, frame.at(bush.x, bush.y))
            }
            drawVine(frame, main)
            // 도전 스테이지는 본줄기가 아니라서 점선으로 잇는다.
            var from = main.lastOrNull()
            for (extra in map.lanterns.drop(map.mainCount)) {
                if (from != null) {
                    drawLine(
                        GardenInk.Dashed, frame.at(from.x, from.y), frame.at(extra.x, extra.y),
                        strokeWidth = 2f * frame.scale,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * frame.scale, 5f * frame.scale)),
                    )
                }
                from = extra
            }
            for (fly in Scenery.map.fireflies.take(Scenery.mapFireflies(sky))) firefly(frame, fly.x, fly.y, fly.delay, t)
            for (lantern in map.lanterns) {
                lantern(frame, lantern.x, lantern.y, lantern.radius, lantern.state, t)
                // 제한 모드로 깬 판은 등불에 테를 두른다: ◆(기준 수 달성)는 굵은 금빛 테, ◇(제한 클리어)는 가는 테.
                // 표시는 여기, 판 등불에만 있다. 개수는 어디에도 세지 않는다.
                val marked = lantern.mark != RestrictedMark.NONE
                if (marked) {
                    val par = lantern.mark == RestrictedMark.PAR
                    drawCircle(
                        if (par) GardenInk.Star else GardenInk.Star.copy(alpha = 0.75f),
                        (lantern.radius + 4f) * frame.scale, frame.at(lantern.x, lantern.y),
                        style = Stroke((if (par) 2.6f else 1.1f) * frame.scale),
                    )
                }
                if (lantern.stage.id == selected && lantern.state != LanternState.NOW) {
                    // 테가 있는 등불은 고른 표시를 그 바깥에 두른다.
                    val ring = lantern.radius + if (marked) 8f else 4.5f
                    drawCircle(Color.White.copy(alpha = 0.9f), ring * frame.scale, frame.at(lantern.x, lantern.y), style = Stroke(1.5f * frame.scale))
                }
                val lit = lantern.state == LanternState.DONE || lantern.state == LanternState.NOW
                label(
                    measurer, lantern.glyph, frame, lantern.x, lantern.y, 13f,
                    color = if (lit) GardenInk.OnLantern else Color(0xC8FFFFFF), bold = true, outline = null,
                )
                val gap = lantern.radius + if (lantern.state == LanternState.NOW) 16f else 10f
                // 도전 판은 이름 앞에 난이도를 ✦ 로 적는다. 등불 안의 ✦ 하나는 "도전 판"이라는 표시다.
                val mark = lantern.difficultyMark
                label(
                    measurer, if (mark.isEmpty()) lantern.label else "$mark ${lantern.label}", frame,
                    x = if (lantern.labelOnLeft) lantern.x - gap else lantern.x + gap,
                    y = lantern.y, designSize = 13f, color = Color.White,
                    anchor = if (lantern.labelOnLeft) Anchor.END else Anchor.START,
                    maxDesignWidth = if (lantern.labelOnLeft) lantern.x - gap - 6f else Scenery.MAP_WIDTH - 6f - (lantern.x + gap),
                    tail = (if (lantern.stars > 0) " " + "★".repeat(lantern.stars) else "") + WorldMap.markGlyph(lantern.mark).let { if (it.isEmpty()) "" else " $it" },
                    tailColor = GardenInk.Star,
                )
            }
        }
        for (lantern in map.lanterns) {
            val touch = with(density) { maxOf(GardenDimens.MinTouch.toPx(), (lantern.radius + 8f) * 2f * frame.scale) }
            TouchSpot(
                centre = frame.at(lantern.x, lantern.y), sizePx = touch,
                tag = "stage:${lantern.stage.id}",
                description = stageDescription(lantern),
                selected = lantern.stage.id == selected,
                onClick = { onSelect(lantern.stage.id) },
            )
        }
        }
        }
    }
}

@Composable
private fun stageDescription(lantern: StageLantern): String {
    val kind = when (lantern.stage.kind) {
        StageKind.BOSS -> stringResource(Res.string.map_kind_boss)
        StageKind.PRACTICE -> stringResource(Res.string.map_kind_practice, lantern.glyph)
        StageKind.CHALLENGE -> stringResource(Res.string.map_kind_challenge_level, lantern.stage.difficulty.coerceIn(1, MAX_DIFFICULTY))
        StageKind.THEOREM -> stringResource(Res.string.map_kind_stage, lantern.glyph)
    }
    val state = stateWord(lantern.state)
    val text = if (lantern.stars > 0) {
        stringResource(Res.string.map_stage_description_stars, kind, lantern.label, state)
    } else {
        stringResource(Res.string.map_stage_description, kind, lantern.label, state)
    }
    return when (lantern.mark) {
        RestrictedMark.PAR -> text + ", " + stringResource(Res.string.restricted_mark_par)
        RestrictedMark.CLEARED -> text + ", " + stringResource(Res.string.restricted_mark_cleared)
        RestrictedMark.NONE -> text
    }
}

/**
 * 등불을 잇는 덩굴. 화면 설계의 SVG 길(`M … S … S …`)과 같은 곡선이다:
 * 구간마다 끝 쪽 조절점을 바깥으로 40 내밀고, 시작 쪽 조절점은 앞 구간의 것을 뒤집어 매끄럽게 잇는다.
 */
private fun DrawScope.drawVine(frame: Frame, lanterns: List<StageLantern>) {
    if (lanterns.size < 2) return
    val path = Path()
    val first = lanterns.first()
    path.moveTo(frame.x(first.x), frame.y(first.y))
    var previousControl = Offset(first.x, first.y)
    for (i in 1 until lanterns.size) {
        val from = lanterns[i - 1]
        val to = lanterns[i]
        val lift = (from.y - to.y) * 0.4935f
        val c1 = Offset(2f * from.x - previousControl.x, 2f * from.y - previousControl.y)
        val c2 = Offset((to.x + from.x) / 2f + if (i % 2 == 1) 40f else -40f, to.y + lift)
        path.cubicTo(frame.x(c1.x), frame.y(c1.y), frame.x(c2.x), frame.y(c2.y), frame.x(to.x), frame.y(to.y))
        previousControl = c2
    }
    drawPath(path, Color(0xFF3F8A66), style = Stroke(9f * frame.scale, cap = StrokeCap.Round))
    drawPath(path, Color(0xFF8AD6A8).copy(alpha = 0.7f), style = Stroke(2f * frame.scale, cap = StrokeCap.Round))
}
