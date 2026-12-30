package org.comseung.mylean.ui.garden

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.window.Dialog
import org.comseung.mylean.res.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/*
 * 정원과 월드 지도가 함께 쓰는 틀: 하늘 위에 뜨는 위쪽 막대의 칩, 아래의 흰 시트, 버튼.
 * 시트는 화면 설계대로 다크 테마에서도 밝은 종이색을 쓴다.
 */

/** 위쪽 막대의 높이. 그림은 이 아래로 등불을 숨기지 않는다. */
internal val TopBarHeight = 56.dp

/** 하늘 위에 뜨는 반투명 칩: `★ 49`, `카드 22`. */
@Composable
internal fun SkyChip(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .height(32.dp)
            .clip(shape)
            .background(Color(0x24FFFFFF))
            .border(1.dp, Color(0x4DFFFFFF), shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        // 긴 글은 줄을 바꾸지 않고 끝을 줄인다. 줄을 바꾸게 두면 첫 낱말만 남았다("Natural").
        Text(
            text, color = Color.White, fontSize = GardenDimens.MinText, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
        )
        // 뒤에 붙는 표시(▾)는 글이 줄어도 남는다.
        if (trailing != null) Text(" $trailing", color = Color.White, fontSize = GardenDimens.MinText, maxLines = 1, softWrap = false)
    }
}

/**
 * 그림 아래의 흰 시트. 윗모서리가 둥글고, 모서리 뒤로는 [behind](그림의 땅 색)이 비친다.
 */
@Composable
internal fun GardenSheet(
    behind: Color,
    modifier: Modifier = Modifier,
    /** 그림 아래가 아니라 옆에 세우는가(낮고 넓은 창). 창의 높이를 다 쓰고 내용은 세로 가운데에 둔다. 폭은 [modifier] 가 정한다. */
    side: Boolean = false,
    /** 옆에 세울 때 위에서 비울 높이(상태 표시줄). */
    topInset: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (side) {
        Box(modifier = modifier.fillMaxHeight().background(behind)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                    .background(GardenPalette.Panel)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp + topInset, bottom = 14.dp),
                verticalArrangement = Arrangement.Center,
                content = content,
            )
        }
        return
    }
    Box(modifier = modifier.fillMaxWidth().background(behind)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(GardenPalette.Panel)
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            content = content,
        )
    }
}

/** 시트의 큰 버튼. 해 노랑이 주 버튼이다. */
@Composable
internal fun SunButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GardenPalette.Sun,
            contentColor = GardenPalette.OnSun,
            disabledContainerColor = GardenPalette.Locked,
            disabledContentColor = GardenPalette.OnLocked,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** 시트의 보조 버튼. */
@Composable
internal fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.5.dp, GardenPalette.Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = GardenPalette.Panel, contentColor = GardenPalette.Ink),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * 제한 모드의 스위치: 하늘 위의 알약. 꺼져 있으면 테두리만, 켜져 있으면 금빛으로 채운다. 숫자는 적지 않는다.
 * 정원의 위쪽과 월드 지도의 위쪽 막대에 같은 값으로 있다(`docs/RESTRICTED-MODE-DESIGN.md`).
 * 알약 옆의 `?` 는 처음 켤 때 본 설명을 다시 띄운다([onHelp]). 모드가 꺼져 있어도 볼 수 있다.
 */
@Composable
internal fun RestrictedSwitch(on: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier, onHelp: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        // 누르는 자리는 44dp, 보이는 알약은 옆의 칩과 같은 높이다.
        Box(
            modifier = Modifier
                .height(GardenDimens.MinTouch)
                .clip(shape)
                .toggleable(value = on, role = Role.Switch, onValueChange = onToggle)
                .testTag("restricted:switch"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(shape)
                    .background(if (on) GardenPalette.Sun else Color(0x24FFFFFF))
                    .border(1.dp, if (on) GardenPalette.Sun else Color(0x4DFFFFFF), shape)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    (if (on) "◆ " else "◇ ") + stringResource(Res.string.restricted_mode_short),
                    color = if (on) GardenPalette.OnSun else Color.White,
                    fontSize = GardenDimens.MinText, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1, softWrap = false,
                )
            }
        }
        if (onHelp != null) {
            val help = stringResource(Res.string.restricted_help)
            // 위쪽 막대가 좁아 폭은 줄이고(제목이 밀린다) 높이로 누르는 자리를 챙긴다.
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = GardenDimens.MinTouch)
                    .clip(shape)
                    .clickable(role = Role.Button, onClickLabel = help, onClick = onHelp)
                    .testTag("restricted:help")
                    .clearAndSetSemantics { contentDescription = help },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(shape)
                        .background(Color(0x24FFFFFF))
                        .border(1.dp, Color(0x4DFFFFFF), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("?", color = Color.White, fontSize = GardenDimens.MinText, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/** 제한 모드를 처음 켤 때 한 번 뜨는 설명. 스위치 옆의 `?` 로 다시 볼 수 있다. */
@Composable
internal fun RestrictedIntroDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GardenPalette.Ground)
                .padding(18.dp)
                .testTag("restricted:intro"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(Res.string.restricted_mode), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(stringResource(Res.string.restricted_intro_rules), color = GardenPalette.Ink, fontSize = 15.sp, lineHeight = 22.sp)
            Text(stringResource(Res.string.restricted_intro_marks), color = GardenPalette.Ink, fontSize = 15.sp, lineHeight = 22.sp)
            Text(stringResource(Res.string.restricted_intro_off), color = GardenPalette.Mute, fontSize = GardenDimens.MinText)
            SunButton(stringResource(Res.string.restricted_intro_ok), onClick = onDismiss, modifier = Modifier.fillMaxWidth().testTag("restricted:intro:ok"))
        }
    }
}
