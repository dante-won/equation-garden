package org.comseung.mylean.ui.garden

import androidx.compose.ui.graphics.Brush
import org.comseung.mylean.ui.isWideWindow
import org.comseung.mylean.ui.isShortWindow
import org.comseung.mylean.ui.sideSheetWidth
import org.comseung.mylean.ui.isLowWideWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.LanternState
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.WorldSummary
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.res.*

/**
 * 정원 탭: 등불 나무와, 고른 월드를 알려 주는 아래 시트.
 *
 * 등불을 누르면 시트가 그 월드로 바뀌고, 시트의 버튼으로 이어 하거나 월드 지도로 들어간다.
 *
 * @param hour 정원의 시각(0~24). 폰 시각을 따라가게 하려면 [rememberGardenHour] 의 값을 넘긴다.
 * @param seconds 깜빡임에 쓰는 흐르는 시간. 동작 줄이기가 켜져 있으면 null 을 담은 값을 넘긴다.
 * @param skyInset 하늘이 상태 표시줄 아래까지 올라갈 때 그 높이. 위쪽 막대를 그만큼 내린다.
 */
@Composable
fun GardenScreen(
    tree: GardenTree,
    hour: Float,
    seconds: State<Float?>,
    onPlay: (Stage) -> Unit,
    onOpenMap: (WorldId) -> Unit,
    onOpenGreenhouse: () -> Unit,
    modifier: Modifier = Modifier,
    skyInset: Dp = 0.dp,
    /** "게임 소개" 단추를 눌렀을 때. null 이면 단추가 없다. */
    onOpenIntro: (() -> Unit)? = null,
    /** 돌아왔을 때 한 번 도는 등불 빛. 없으면 아무것도 돌지 않는다. */
    flare: LanternFlare? = null,
    /** 나무 이름 단추를 눌렀을 때(정원 지도 열기). null 이거나 나무가 한 그루뿐이면 제목만 적는다. */
    onOpenTrees: (() -> Unit)? = null,
    /** 제한 모드가 켜져 있는지. null 이면 스위치를 보이지 않는다(덧셈 보스 전). */
    restricted: Boolean? = null,
    onToggleRestricted: (Boolean) -> Unit = {},
    onRestrictedHelp: () -> Unit = {},
) {
    val sky = Sky.at(hour)
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = picked?.takeIf { it in tree.summaries } ?: tree.focus
    val summary = selected?.let { tree.summaries[it] }

    // 시트는 아래에 붙이고, 그림은 지금까지 나온 가장 높은 시트만큼만 아래를 비운다. 월드를 바꿀 때마다
    // 시트 높이(잠긴 월드는 버튼이 없고, 설명이 두 줄이 되기도 한다)에 따라 나무가 줄었다 커졌다 하던 것을 막는다.
    // 시트를 먼저 재고 그림을 같은 프레임에 잰다. 시트 높이를 상태로 돌려받았을 때는 정원이 뜨는 첫 프레임에
    // 그림이 화면을 다 차지해 나무가 크게 그려졌다가 다음 프레임에 줄었다.
    val reserved = remember { intArrayOf(0) }
    val ground = rgb(sky.hills[2])
    // 낮고 넓은 창(눕힌 폰)에서는 시트를 그림 옆에 세운다. 아래에 붙이면 나무에 남는 높이가 150dp 쯤뿐이다.
    val side = isLowWideWindow()
    val sideWidth = sideSheetWidth()
    Layout(
        modifier = modifier.fillMaxSize().background(ground),
        content = {
        Box {
            WorldTreeCanvas(
                tree = tree,
                sky = sky,
                seconds = seconds,
                selected = selected,
                onSelectWorld = { picked = it },
                onOpenGreenhouse = onOpenGreenhouse,
                modifier = Modifier.fillMaxSize(),
                // 제한 모드의 스위치는 위쪽 막대 아래 한 줄에 따로 둔다. 막대에는 칩이 이미 넷이라 자리가 없다.
                topInset = TopBarHeight + skyInset + if (restricted != null) SwitchRowHeight else 0.dp,
                flare = flare,
            )
            // 나무가 창보다 높으면(눕힌 폰, 가로 태블릿) 밀 때 등불과 이름표가 위쪽 칩 줄 밑으로 지나간다.
            // 칩이 읽히게 하늘 색으로 덮고 아래쪽만 흐리게 푼다(월드 지도의 머리글과 같은 방법).
            if (isShortWindow() || isWideWindow()) {
                val top = rgb(sky.gradient[0])
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .height(TopBarHeight + skyInset + (if (restricted != null) SwitchRowHeight else 0.dp) + 16.dp)
                        .background(Brush.verticalGradient(0f to top, 0.8f to top, 1f to top.copy(alpha = 0f))),
                )
            }
            if (restricted != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = skyInset + TopBarHeight - 6.dp).padding(end = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    RestrictedSwitch(restricted, onToggleRestricted, onHelp = onRestrictedHelp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = skyInset).height(TopBarHeight).padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val here = tree.trees.firstOrNull { it.id == tree.tree }
                if (onOpenTrees != null && tree.trees.size > 1 && here != null) {
                    // 나무가 여러 그루면 제목 자리에 지금 나무의 이름을 적고, 누르면 정원 지도가 열린다.
                    val name = treeTitle(here.name)
                    Box(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .height(GardenDimens.MinTouch)
                                .clip(RoundedCornerShape(50))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(Res.string.garden_map_title),
                                    onClick = onOpenTrees,
                                )
                                .testTag("garden:trees"),
                            contentAlignment = Alignment.Center,
                        ) {
                            SkyChip(name, trailing = "▾")
                        }
                    }
                } else {
                    Text(
                        stringResource(Res.string.garden_title),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                }
                SkyChip("★ ${tree.totalStars}", Modifier.testTag("garden:stars"))
                SkyChip(stringResource(Res.string.garden_cards, tree.cardCount), Modifier.testTag("garden:cards"))
                if (onOpenIntro != null) {
                    // 누르는 자리는 44dp, 보이는 칩은 옆의 것과 같은 높이다. 눌림 표시도 칩처럼 둥글다.
                    Box(
                        modifier = Modifier
                            .height(GardenDimens.MinTouch)
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button, onClick = onOpenIntro)
                            .testTag("garden:intro"),
                        contentAlignment = Alignment.Center,
                    ) {
                        SkyChip(stringResource(Res.string.garden_intro))
                    }
                }
            }
        }
        GardenSheet(
            behind = ground,
            modifier = Modifier.testTag("garden:sheet"),
            side = side,
            topInset = skyInset,
        ) {
            if (summary == null) {
                // 잠긴 나무에는 고를 월드가 없다. 월드가 없는 것이 아니므로 여는 조건을 적는다.
                val locked = tree.trees.firstOrNull { it.id == tree.tree }?.takeIf { !it.open }?.lockedReason.orEmpty()
                Text(
                    locked.ifBlank { stringResource(Res.string.garden_no_worlds) },
                    color = GardenPalette.Mute,
                    fontSize = GardenDimens.MinText,
                    modifier = Modifier.testTag("garden:sheet_empty"),
                )
            } else {
                WorldSheet(summary, onPlay, onOpenMap)
            }
        }
        },
    ) { measurables, constraints ->
        if (side) {
            val width = sideWidth.roundToPx().coerceAtMost(constraints.maxWidth / 2)
            val panel = measurables[1].measure(Constraints.fixed(width, constraints.maxHeight))
            val scene = measurables[0].measure(Constraints.fixed(constraints.maxWidth - width, constraints.maxHeight))
            return@Layout layout(constraints.maxWidth, constraints.maxHeight) {
                scene.place(0, 0)
                panel.place(constraints.maxWidth - width, 0)
            }
        }
        val sheet = measurables[1].measure(constraints.copy(minHeight = 0))
        // 8dp 단위로 올려 잡는다. 글꼴 차이로 몇 px 높은 시트가 와도 나무 자리는 그대로다.
        val step = 8.dp.roundToPx()
        reserved[0] = maxOf(reserved[0], (sheet.height + step - 1) / step * step)
        val picture = measurables[0].measure(
            Constraints.fixed(constraints.maxWidth, (constraints.maxHeight - reserved[0]).coerceAtLeast(0)),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            picture.place(0, 0)
            sheet.place(0, constraints.maxHeight - sheet.height)
        }
    }
}

@Composable
private fun WorldSheet(summary: WorldSummary, onPlay: (Stage) -> Unit, onOpenMap: (WorldId) -> Unit) {
    val progress = when (summary.state) {
        LanternState.LOCKED -> stringResource(Res.string.garden_locked)
        LanternState.DONE -> "★ ${summary.stars}"
        else -> "${summary.cleared} / ${summary.total}"
    }
    Text(
        stringResource(Res.string.garden_sheet_title, summary.name, progress),
        color = GardenPalette.Ink,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        // 줄 높이를 못 박는다. 끝난 월드의 ★ 처럼 다른 글꼴로 그려지는 글자가 있으면 기기에 따라(삼성) 줄이 2px 높아져
        // 시트 높이가 월드마다 달라졌다.
        lineHeight = 24.sp,
        modifier = Modifier.testTag("garden:sheet:title").semantics { heading() },
    )
    val facts = buildList {
        when (summary.state) {
            LanternState.LOCKED -> add(summary.lockedReason)
            LanternState.DONE -> {
                add(pluralStringResource(Res.plurals.garden_all_cleared, summary.total, summary.total))
                // 본편을 끝내도 도전 판이 남아 있으면 알린다. 아래의 "지도 열기"로 들어가면 보인다.
                if (summary.challengesLeft > 0) add(pluralStringResource(Res.plurals.garden_challenges_left, summary.challengesLeft, summary.challengesLeft))
            }
            else -> {
                // 끝냈던 월드에 업데이트로 새 판이 생기면 "10 / 13"으로 돌아간다. 까닭을 먼저 알린다.
                if (summary.newStages > 0) add(pluralStringResource(Res.plurals.garden_new_stages, summary.newStages, summary.newStages))
                // 보스를 깼으니 도전 판도 열려 있다. 남은 것이 있으면 새 판과 함께 알린다.
                if (summary.challengesLeft > 0) add(pluralStringResource(Res.plurals.garden_challenges_left, summary.challengesLeft, summary.challengesLeft))
                summary.next?.let { add(stringResource(Res.string.garden_next, shortStageName(it.name))) }
            }
        }
    }.filter { it.isNotBlank() }
    Text(
        facts.joinToString("   "),
        color = GardenPalette.Mute,
        fontSize = GardenDimens.MinText,
        lineHeight = 20.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp).testTag("garden:sheet:facts"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val next = summary.next
        if (summary.state == LanternState.LOCKED) {
            // 잠긴 월드도 같은 자리에 꺼진 버튼을 둔다. 시트 높이가 월드마다 같아야 위의 나무가 흔들리지 않는다.
            // 지도는 잠겨 있어도 볼 수 있다. 어떤 판이 기다리는지 보이면 앞 월드를 끝낼 까닭이 된다. 시작만 막는다.
            if (summary.total > 0) GhostButton(stringResource(Res.string.garden_map), onClick = { onOpenMap(summary.id) }, modifier = Modifier.testTag("garden:map"))
            SunButton(stringResource(Res.string.garden_locked), onClick = {}, enabled = false, modifier = Modifier.weight(1f).testTag("garden:locked"))
        } else if (next == null) {
            SunButton(stringResource(Res.string.garden_open_map), onClick = { onOpenMap(summary.id) }, modifier = Modifier.weight(1f).testTag("garden:map"))
        } else {
            GhostButton(stringResource(Res.string.garden_map), onClick = { onOpenMap(summary.id) }, modifier = Modifier.testTag("garden:map"))
            SunButton(
                stringResource(if (summary.cleared == 0) Res.string.garden_start else Res.string.garden_continue),
                onClick = { onPlay(next) },
                modifier = Modifier.weight(1f).testTag("garden:play"),
            )
        }
    }
}

internal fun shortStageName(name: String) = org.comseung.mylean.core.game.garden.WorldMap.shortName(name)

/** 위쪽 막대 아래, 제한 모드의 스위치가 놓이는 줄의 높이. 나무는 이만큼 내려 그린다. */
private val SwitchRowHeight = 42.dp
