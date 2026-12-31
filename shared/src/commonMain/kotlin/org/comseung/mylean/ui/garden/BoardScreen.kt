package org.comseung.mylean.ui.garden

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import org.comseung.mylean.ui.sideSheetWidth
import org.comseung.mylean.ui.isLowWideWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.garden.Board
import org.comseung.mylean.core.game.garden.BoardFilter
import org.comseung.mylean.core.game.garden.GRAND_DIFFICULTY
import org.comseung.mylean.core.game.garden.LanternState
import org.comseung.mylean.core.game.garden.MAX_DIFFICULTY
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.StageLantern
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.game.garden.difficultyGlyphs
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.proof.mathText

/**
 * 표 월드(자연수+)의 화면: 판을 차례로 걷지 않고 표에서 골라 푼다(`docs/NAT-PLUS-DESIGN.md`).
 * 줄마다 판의 이름과 문제, 난이도(✦), 기준 수, 받은 별과 제한 모드 표시가 있다. 줄을 누르면 월드 지도와 같은 시트가 뜬다.
 * 위의 칩으로 난이도와 "안 푼 판"을 거르고, 판을 고르기 전에는 "아무 판이나"가 그 가운데 하나를 골라 준다.
 */
@Composable
fun BoardScreen(
    map: WorldMap,
    worlds: Worlds,
    hour: Float,
    onBack: () -> Unit,
    onPlay: (Stage) -> Unit,
    modifier: Modifier = Modifier,
    skyInset: Dp = 0.dp,
    resumable: Set<StageId> = emptySet(),
    onRestart: (Stage) -> Unit = onPlay,
    restricted: Boolean? = null,
    onToggleRestricted: (Boolean) -> Unit = {},
    onRestrictedHelp: () -> Unit = {},
    /** 아직 잠긴 표를 구경할 때 위에 적는 한 줄: 여는 조건과 남은 월드. 열려 있으면 null. */
    lockedNote: String? = null,
    /** 내가 쓴 증명이 남아 있는 판. 이 판의 시트에는 "내 증명" 단추가 나온다. */
    proofs: Set<StageId> = emptySet(),
    onShowProof: (Stage) -> Unit = {},
) {
    val sky = Sky.at(hour)
    var picked by rememberSaveable(map.id) { mutableStateOf<String?>(null) }
    var difficulty by rememberSaveable(map.id) { mutableIntStateOf(0) }
    var unsolvedOnly by rememberSaveable(map.id) { mutableStateOf(false) }
    val filter = BoardFilter(difficulty, unsolvedOnly)
    val rows = remember(map, filter) { Board.rows(map, filter) }
    // 칩으로 걸러 표에서 빠진 판은 고른 것에서도 뺀다. 줄이 없는 판을 시트에서 시작하지 않게 한다.
    val selected = picked?.takeIf { id -> rows.any { it.stage.id == id } }
    val preview = map.preview(worlds, selected)
    val floor = rgb(Sky.mix(0x1c4a44, 0x2f7a55, sky.daylight * 0.6f))
    val list = rememberLazyListState()
    // 칩을 바꾸면 줄이 달라진다. 표를 맨 위로 돌려 첫 줄부터 보이게 한다. 안 그러면 밀어 둔 자리에 남아 위쪽 줄이 가려진다.
    // 판을 풀고 돌아왔을 때는 칩이 그대로라 보던 자리에 남는다.
    var shownFilter by remember { mutableStateOf(filter) }
    LaunchedEffect(filter) {
        if (filter != shownFilter) {
            shownFilter = filter
            list.scrollToItem(0)
        }
    }
    // "아무 판이나"로 고른 판이 화면 밖이면 그 줄까지 민다.
    var jump by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(jump, rows) {
        val at = rows.indexOfFirst { it.stage.id == jump }
        if (at >= 0) list.animateScrollToItem(at)
        jump = null
    }

    // 낮고 넓은 창(눕힌 폰)에서는 미리보기 시트를 표 옆에 세운다. 아래에 붙이면 표가 두 줄만 보인다.
    val side = isLowWideWindow()
    val table: @Composable ColumnScope.() -> Unit = {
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    map.name,
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(Res.string.map_progress, map.cleared, map.lanterns.size, map.stars),
                    color = Color(0xFFDDD5F0), fontSize = GardenDimens.MinText, maxLines = 1,
                    modifier = Modifier.testTag("map:progress"),
                )
            }
            if (restricted != null) RestrictedSwitch(restricted, onToggleRestricted, onHelp = onRestrictedHelp)
        }
        if (lockedNote != null) {
            Text(
                lockedNote,
                color = GardenInk.Bright, fontSize = GardenDimens.MinText, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp).testTag("board:locked_note"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                stringResource(Res.string.board_filter_all), on = difficulty == 0, tag = "board:filter:0",
                onClick = { difficulty = 0 },
            )
            for (level in Board.difficulties(map)) {
                val (done, total) = Board.tally(map, level)
                FilterChip(
                    difficultyGlyphs(level) + " $done/$total", on = difficulty == level, tag = "board:filter:$level",
                    description = stringResource(Res.string.board_filter_level, level, done, total),
                    onClick = { difficulty = if (difficulty == level) 0 else level },
                )
            }
            FilterChip(
                stringResource(Res.string.board_filter_unsolved), on = unsolvedOnly, tag = "board:filter:unsolved", toggle = true,
                onClick = { unsolvedOnly = !unsolvedOnly },
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (rows.isEmpty()) {
                Text(
                    stringResource(Res.string.board_empty),
                    color = GardenInk.Caption, fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp).testTag("board:empty"),
                )
            } else {
                LazyColumn(
                    state = list,
                    modifier = Modifier.fillMaxSize().testTag("board:list"),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(rows, key = { it.stage.id }) { row ->
                        BoardRow(row, selected = row.stage.id == selected, onClick = { picked = row.stage.id })
                    }
                }
            }
        }
    }
    val sheet: @Composable (Modifier) -> Unit = { place ->
        GardenSheet(behind = floor, modifier = place.testTag("map:sheet"), side = side, topInset = skyInset) {
            if (preview == null) {
                Text(
                    stringResource(Res.string.board_pick_hint),
                    color = GardenPalette.Mute, fontSize = GardenDimens.MinText, lineHeight = 19.sp,
                    modifier = Modifier.padding(bottom = 10.dp).testTag("board:hint"),
                )
                SunButton(
                    stringResource(Res.string.board_random),
                    onClick = { Board.pick(map, filter)?.let { picked = it.stage.id; jump = it.stage.id } },
                    enabled = !map.worldLocked && rows.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("board:random"),
                )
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
    val ground = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(rgb(sky.gradient[0]), floor)))
    if (side) {
        Row(modifier = modifier.then(ground)) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight(), content = table)
            sheet(Modifier.width(sideSheetWidth()))
        }
    } else {
        Column(modifier = modifier.then(ground)) {
            table()
            sheet(Modifier)
        }
    }
}

/** 표 위의 거르는 칩. 켜진 칩은 밝게 채운다. */
@Composable
private fun FilterChip(text: String, on: Boolean, tag: String, onClick: () -> Unit, description: String? = null, toggle: Boolean = false) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .heightIn(min = GardenDimens.MinTouch)
            .clip(shape)
            .then(
                if (toggle) Modifier.toggleable(value = on, role = Role.Switch, onValueChange = { onClick() })
                else Modifier.selectable(selected = on, role = Role.Tab, onClick = onClick),
            )
            .testTag(tag)
            .semantics { if (description != null) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (on) GardenInk.OnLantern else Color.White,
            fontSize = GardenDimens.MinText, fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier
                .clip(shape)
                .background(if (on) GardenInk.Bright else Color(0x24FFFFFF))
                .border(1.dp, if (on) GardenInk.BrightRim else Color(0x4DFFFFFF), shape)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

/** 표의 한 줄: 난이도와 이름, 문제, 기준 수, 받은 별과 제한 모드 표시. */
@Composable
private fun BoardRow(row: StageLantern, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val done = row.state == LanternState.DONE
    val locked = row.state == LanternState.LOCKED
    val level = row.stage.difficulty.coerceIn(1, MAX_DIFFICULTY)
    val kind = stringResource(Res.string.map_kind_challenge_level, level)
    val state = stateWord(row.state)
    val description = stringResource(if (row.stars > 0) Res.string.map_stage_description_stars else Res.string.map_stage_description, kind, row.label, state) +
        when (row.mark) {
            RestrictedMark.PAR -> ", " + stringResource(Res.string.restricted_mark_par)
            RestrictedMark.CLEARED -> ", " + stringResource(Res.string.restricted_mark_cleared)
            RestrictedMark.NONE -> ""
        }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            // 깬 줄은 따뜻한 빛으로 옅게 채운다. 등불이 켜진 것과 같은 뜻이다.
            .background(if (done) Color(0x33FFD98A) else Color(0x4D102A3A))
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color(0x33FFFFFF), shape)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .testTag("stage:${row.stage.id}")
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // 이름이 긴 언어(스페인어)에서는 두 줄까지 쓴다. ✦ 는 첫 줄에 맞춘다.
            Row {
                Text(
                    difficultyGlyphs(level),
                    // ☠ 는 같은 크기의 ✦ 보다 작고 가늘게 그려진다. 이름과 같은 크기로 키우고 굵게 적는다.
                    color = GardenInk.Star.copy(alpha = if (locked) 0.55f else 1f), maxLines = 1,
                    fontSize = if (level >= GRAND_DIFFICULTY) 17.sp else GardenDimens.MinText,
                    fontWeight = if (level >= GRAND_DIFFICULTY) FontWeight.Bold else null,
                    modifier = Modifier.alignByBaseline().padding(end = 6.dp),
                )
                Text(
                    row.label,
                    color = Color.White.copy(alpha = if (locked) 0.7f else 1f), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Text(
                mathText(Board.problem(row.stage), small = false),
                color = Color.White.copy(alpha = if (locked) 0.6f else 0.92f), fontSize = 14.sp, lineHeight = 20.sp, fontFamily = FontFamily.Monospace,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Column(modifier = Modifier.padding(start = 10.dp), horizontalAlignment = Alignment.End) {
            val marks = (if (row.stars > 0) "★" else if (done) "✓" else "") + WorldMap.markGlyph(row.mark).let { if (it.isEmpty()) "" else " $it" }
            Text(marks.trim(), color = GardenInk.Star, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                stringResource(Res.string.board_row_par, row.stage.par),
                color = GardenInk.Caption.copy(alpha = if (locked) 0.6f else 0.9f), fontSize = GardenDimens.MinText, maxLines = 1,
            )
        }
    }
}
