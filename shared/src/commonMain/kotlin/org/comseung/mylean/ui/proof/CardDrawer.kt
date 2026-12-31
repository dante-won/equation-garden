package org.comseung.mylean.ui.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import org.comseung.mylean.ui.isShortWindow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.DrawerGroup
import org.comseung.mylean.core.game.DrawerView
import org.comseung.mylean.core.game.HandCard
import org.comseung.mylean.core.game.HandCardKind
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.cards.CardSearchField

/**
 * 펼친 카드 서랍. 카드가 서른 장을 넘어도 찾을 수 있게 이름과 식만 있는 작은 카드를 월드별 묶음으로 보여 준다.
 * 묶음은 접었다 펼 수 있고, 제목에 "맞는 카드 1" 처럼 개수가 나온다. 맞는 카드는 노란 테두리다.
 * 카드를 누르면 조립대에 들어가고 서랍이 접힌다. 길게 누르면 카드 사전이 열리고, 고정은 거기서 한다.
 *
 * 그릴 것은 전부 [view] 에 있다(검색과 묶음은 :core:game 의 Drawer 가 계산한다).
 */
@Composable
fun CardDrawerSheet(
    view: DrawerView,
    pinned: Set<String>,
    actions: ProofActions,
    modifier: Modifier = Modifier,
    /** 카드를 길게 눌렀다: 카드 사전을 연다. 고정은 그 시트에서 한다. */
    onPage: (HandCard) -> Unit = {},
    /** 시트(흰 판)에만 붙는 수식어. 증명 화면은 여기에 올라오고 내려가는 움직임을 단다. */
    sheetModifier: Modifier = Modifier,
    /** 시트가 화면 폭에서 차지하는 몫. 1 보다 작으면 오른쪽에 붙어 선다(칠판을 옆에 따로 둔 배치). */
    widthFraction: Float = 1f,
) {
    // 아래로 끌면 닫힌다(카드 사전 시트와 같은 손짓). 손잡이를 끌거나, 목록이 맨 위일 때 목록을 아래로 끌면
    // 시트가 따라 내려가고, 놓을 때 충분히(96dp) 내려갔으면 닫고 아니면 제자리로 돌아간다.
    val density = LocalDensity.current
    val closeAt = with(density) { 96.dp.toPx() }
    var pulled by remember { mutableFloatStateOf(0f) }
    val currentOnClose by rememberUpdatedState(actions::closeDrawer)
    fun release() {
        if (pulled > closeAt) currentOnClose() else pulled = 0f
    }
    val pullToClose = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pulled > 0f && available.y < 0f) {
                    val used = maxOf(available.y, -pulled)
                    pulled += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    pulled += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pulled > 0f) {
                    release()
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    val closeLabel = stringResource(Res.string.drawer_close)
    // 낮은 창(눕힌 폰)에서는 시트가 높이를 다 쓴다. 78% 로는 검색 칸과 탭 줄을 빼면 목록이 한 줄 반뿐이다.
    val heightFraction = if (isShortWindow()) 1f else 0.78f
    // 키보드는 바깥에서 비킨다. 시트의 높이를 키보드 위에 남은 자리에서 재야 검색 칸이 키보드에 가려지지 않는다.
    Box(modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime)) {
        // 바깥을 누르면 접힌다.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = actions::closeDrawer),
        )
        val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(sheetModifier)
                .offset { IntOffset(0, pulled.roundToInt()) }
                .nestedScroll(pullToClose)
                .fillMaxWidth(widthFraction)
                .fillMaxHeight(heightFraction)
                .clip(shape)
                .background(GardenPalette.Panel)
                // 아무 데나 눌러도 바깥으로 새지 않게 한다.
                .clickable(enabled = false) {}
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag(ProofTags.DRAWER),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = GardenDimens.MinTouch)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta -> pulled = (pulled + delta).coerceAtLeast(0f) },
                        onDragStopped = { release() },
                    )
                    .clickable(role = Role.Button, onClick = actions::closeDrawer)
                    .semantics { contentDescription = closeLabel }
                    .testTag(ProofTags.DRAWER_GRIP),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(GardenPalette.Grip))
            }
            CardSearchField(
                query = view.query,
                onQueryChange = actions::setDrawerQuery,
                modifier = Modifier.padding(horizontal = 14.dp),
                tag = ProofTags.DRAWER_SEARCH,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (filter in view.filters) {
                    FilterChip(
                        label = "${filter.label} ${filter.count}",
                        on = filter.id == view.filter,
                        onClick = { actions.setDrawerFilter(filter.id) },
                        modifier = Modifier.testTag(ProofTags.drawerFilter(filter.id)),
                    )
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                view.emptyMessage?.let { message ->
                    item(key = "empty") {
                        Text(message, modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp), color = GardenPalette.Mute, fontSize = 14.sp)
                    }
                }
                for (group in view.groups) {
                    item(key = "group-${group.id}") {
                        GroupHeader(group, onToggle = { actions.toggleDrawerGroup(group.id) })
                    }
                    if (group.expanded) {
                        // 두 줄로 세운다. 줄마다 항목 하나라서 묶음이 길어도 보이는 줄만 그린다.
                        val rows = group.cards.chunked(2)
                        items(rows.size, key = { "cards-${group.id}-$it" }) { index ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (card in rows[index]) {
                                    CompactCard(
                                        card = card,
                                        pinned = card.key in pinned,
                                        onTap = { actions.putCard(card) },
                                        onLongPress = { onPage(card) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                item(key = "foot") {
                    Text(
                        if (view.shown == view.total) stringResource(Res.string.drawer_foot_all, view.total) else stringResource(Res.string.drawer_foot_some, view.total, view.shown),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        color = GardenPalette.Mute,
                        fontSize = GardenDimens.MinText,
                    )
                }
            }
        }
    }
}

/** 거르개나 묶음을 고르는 둥근 칩. 인벤토리 탭도 같이 쓴다. */
@Composable
fun FilterChip(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (on) GardenPalette.Deep else GardenPalette.Panel)
            .border(BorderStroke(1.dp, if (on) GardenPalette.Deep else GardenPalette.Edge), shape)
            .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (on) Color.White else GardenPalette.Ink, fontSize = GardenDimens.MinText, maxLines = 1)
    }
}

@Composable
private fun GroupHeader(group: DrawerGroup, onToggle: () -> Unit) {
    val expandedState = stringResource(if (group.expanded) Res.string.state_expanded else Res.string.state_collapsed)
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(GardenPalette.Rule))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GardenDimens.MinTouch)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = expandedState }
                .padding(horizontal = 14.dp)
                .testTag(ProofTags.drawerGroup(group.id)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(group.label, color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = GardenDimens.MinText)
            Text(
                group.summary + if (group.expanded) " ⌃" else " ⌄",
                color = GardenPalette.Mute,
                fontSize = GardenDimens.MinText,
            )
        }
    }
}

/** 이름과 식만 있는 작은 카드. 왼쪽 띠의 색이 종류다. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactCard(
    card: HandCard,
    pinned: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val band = card.kind.color()
    val pageLabel = stringResource(Res.string.card_show_page)
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(GardenPalette.Ground)
            .combinedClickable(
                role = Role.Button,
                onClick = onTap,
                onLongClickLabel = pageLabel,
                onLongClick = onLongPress,
            )
            // 왼쪽 띠: 색 하나가 종류 하나다.
            .drawBehind { drawRect(band, size = Size(5.dp.toPx(), size.height)) }
            .testTag(ProofTags.drawerCard(card.key)),
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = 13.dp, end = 8.dp, top = 5.dp, bottom = 5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    card.name,
                    modifier = Modifier.weight(1f, fill = false),
                    color = GardenPalette.Ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = GardenDimens.MinText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (card.kind == HandCardKind.SEED) Text(stringResource(Res.string.card_kind_rule), color = GardenPalette.SeedInk, fontSize = GardenDimens.MinText, maxLines = 1)
                if (pinned) Text(stringResource(Res.string.drawer_pinned), color = GardenPalette.TidyInk, fontSize = GardenDimens.MinText, maxLines = 1)
            }
            Text(
                mathText(card.statement),
                color = GardenPalette.InkSoft,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = GardenDimens.MinText,
                lineHeight = 17.sp,
            )
        }
    }
}
