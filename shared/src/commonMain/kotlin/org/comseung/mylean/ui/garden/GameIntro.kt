package org.comseung.mylean.ui.garden

import androidx.compose.foundation.layout.Arrangement
import org.comseung.mylean.ui.isShortWindow
import org.comseung.mylean.platform.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import org.comseung.mylean.res.*
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.core.ui.keepWords

/**
 * 게임 소개: 정원 위에 뜨는 작은 창 두 쪽. 반갑게 맞고, Lean 이 무엇인지만 짧게 말한다.
 * 처음 켰을 때 한 번 뜨고, 정원의 "게임 소개" 단추로 다시 연다. 뒤의 정원은 어둡게 비친다.
 * 화면 전체를 덮지 않는다. 켜자마자 글로 가득 찬 화면이 나오면 부담스럽다. 누르는 법은 입문 월드의 짚어 주는 안내가 직접 알려 준다.
 */
@Composable
fun GameIntro(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val titles = stringArrayResource(Res.array.game_intro_titles)
    val bodies = stringArrayResource(Res.array.game_intro_bodies)
    var page by rememberSaveable { mutableIntStateOf(0) }
    val last = page >= titles.lastIndex
    BackHandler { if (page > 0) page -= 1 else onDone() }
    val appear by rememberAppear()
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = appear }
            .background(Color.Black.copy(alpha = 0.5f))
            // 뒤의 정원이 눌리지 않게 막는다. 바깥을 눌러도 닫히지 않는다(무심코 닫지 않게).
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("intro"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                // 낮은 창(눕힌 폰)에서는 창을 넓혀 글의 줄 수를 줄인다.
                .widthIn(max = if (isShortWindow()) 560.dp else 340.dp)
                // 창은 살짝 작았다가 제 크기로 뜬다.
                .graphicsLayer {
                    val s = 0.94f + 0.06f * appear
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(22.dp))
                .background(GardenPalette.Panel)
                // 쪽마다 글 길이가 달라 창 높이가 다르다. 넘길 때 툭 바뀌지 않고 따라 늘고 준다.
                .animateContentSize(tween(MOTION_MS))
                .padding(start = 22.dp, end = 22.dp, top = if (isShortWindow()) 14.dp else 24.dp, bottom = if (isShortWindow()) 8.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 창이 낮아 다 들어가지 않으면 글만 밀린다. 쪽 수와 단추는 늘 보인다(전에는 단추가 창 아래로 잘렸다).
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            // 낮은 창에서는 그림을 제목 옆에 작게 둔다. 위에 따로 두면 본문이 한 줄 반만 보인다.
            val icon = if (page == 0) "🌱" else "🔎"
            if (isShortWindow()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(icon, fontSize = 24.sp)
                    Text(
                        titles[page],
                        color = GardenPalette.Ink, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("intro:title").semantics { heading() },
                    )
                }
            } else {
                Text(icon, fontSize = 40.sp)
                Text(
                    titles[page],
                    color = GardenPalette.Ink, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp).testTag("intro:title").semantics { heading() },
                )
            }
            // 낱말 가운데에서 줄이 바뀌지 않게 그린다. 읽어 주는 글은 원문이다.
            val body = bodies[page]
            Text(
                body.keepWords(),
                color = GardenPalette.InkSoft, fontSize = 15.sp, lineHeight = 24.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clearAndSetSemantics { text = AnnotatedString(body) },
            )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.game_intro_page, page + 1, titles.size),
                    color = GardenPalette.Mute, fontSize = GardenDimens.MinText,
                )
                Spacer(Modifier.weight(1f))
                SunButton(
                    stringResource(if (last) Res.string.game_intro_start else Res.string.game_intro_next),
                    onClick = { if (last) onDone() else page += 1 },
                    modifier = Modifier.widthIn(min = 120.dp).testTag("intro:next"),
                )
            }
        }
    }
}
