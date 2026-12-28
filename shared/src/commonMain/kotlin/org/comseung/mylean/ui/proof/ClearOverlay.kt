package org.comseung.mylean.ui.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import org.comseung.mylean.res.*
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.model.Card
import org.comseung.mylean.ui.garden.MOTION_MS
import org.comseung.mylean.ui.garden.rememberAppear
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import org.comseung.mylean.ui.garden.rememberReduceMotion
import org.comseung.mylean.ui.inventory.CardExampleBox
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.game.ClearResult
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.ui.GardenCard
import org.comseung.mylean.core.ui.GardenPalette

/**
 * 클리어 화면: 새로 받은 정리 카드, 별, 몇 수에 풀었는지.
 * 처음 깬 판에서 새 카드를 얻었으면([ClearResult.newCards]) 먼저 그 카드를 크게 뒤집어 보이며 소개한다([NewCardReveal]).
 * 한 번 탭하면 닫히고 아래의 "다음" 단추가 보인다.
 */
@Composable
fun ClearOverlay(
    stage: Stage,
    originLabel: String,
    clear: ClearResult,
    onNext: (Stage) -> Unit,
    onBack: () -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
    /** "도전 판 보기": 이 월드의 지도로 간다. 도전 판이 막 열렸을 때만 단추가 나온다. null 이면 단추가 없다. */
    onChallenges: (() -> Unit)? = null,
    /** 표 월드(자연수+)의 판을 깬 뒤의 "표로 돌아가기": 판을 고르던 표로 간다. 다음 판이 있으면 "다음" 아래에 따로 나온다. */
    onTable: () -> Unit = onBack,
) {
    var revealed by remember(clear) { mutableStateOf(clear.newCards.isEmpty()) }
    // 마지막 수를 두자마자 화면이 통째로 바뀌지 않게 짧게 스며든다.
    val appear by rememberAppear(clear)
    Box(modifier = modifier.fillMaxSize().graphicsLayer { alpha = appear }) {
        ClearSummary(stage, originLabel, clear, onNext, onBack, onAgain, shown = revealed, onChallenges = onChallenges, onTable = onTable)
        // 새 카드 소개는 탭하면 옅어지며 걷히고 아래의 요약이 드러난다.
        val card = clear.newCards.firstOrNull()
        if (card != null) {
            AnimatedVisibility(visible = !revealed, enter = EnterTransition.None, exit = fadeOut(tween(MOTION_MS))) {
                NewCardReveal(card, originLabel, onDismiss = { revealed = true })
            }
        }
    }
}

@Composable
private fun ClearSummary(
    stage: Stage,
    originLabel: String,
    clear: ClearResult,
    onNext: (Stage) -> Unit,
    onBack: () -> Unit,
    onAgain: () -> Unit,
    /** 요약이 보이는지. 새 카드 소개가 위를 덮고 있는 동안에는 false 다. */
    shown: Boolean = true,
    onChallenges: (() -> Unit)? = null,
    onTable: () -> Unit = onBack,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GardenPalette.Deep.copy(alpha = 0.93f))
            // 뒤에 깔린 증명 화면이 눌리지 않게 막는다.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            // 「정돈」 안내와 도전 판 단추가 함께 붙는 판(덧셈 보스)은 작은 폰에서 화면보다 길어질 수 있다.
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag(ProofTags.CLEAR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        val reward = clear.rewards.firstOrNull()
        // 월드의 본편을 처음 끝냈으면 맨 위에 크게 적는다. 판 하나를 깬 것과 월드를 끝낸 것이 같은 화면으로 보이면
        // 다음 월드로 넘어가는 것이 그냥 다음 판으로 가는 것처럼 느껴진다.
        if (clear.worldDone && clear.worldName.isNotBlank()) {
            Text(
                stringResource(Res.string.clear_world_done, clear.worldName),
                color = GardenPalette.Sun, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, textAlign = TextAlign.Center,
                modifier = Modifier.testTag("clear:world-done"),
            )
        }
        Text(
            // "새 정리 카드" 는 처음 깼을 때만. 다시 푼 판의 보상 카드는 이미 가진 것이다.
            if (clear.newCards.isNotEmpty()) stringResource(Res.string.clear_new_card) else stringResource(Res.string.clear_done, stage.name),
            color = Color(0xFFCFE3D3),
            fontSize = 15.sp,
            // 번역된 판 이름이 길어 두 줄이 되어도 가운데에 둔다.
            textAlign = TextAlign.Center,
        )
        if (reward != null) {
            GardenCard(
                kind = stringResource(if (reward.kind == CardKind.SEED) Res.string.card_kind_rule else Res.string.card_kind_theorem),
                origin = originLabel,
                name = reward.name,
                statement = mathText(reward.statement),
                color = if (reward.kind == CardKind.SEED) GardenPalette.Seed else GardenPalette.Leaf,
                modifier = Modifier.rotate(-3f),
                ruled = reward.kind == CardKind.SEED,
                width = 190.dp,
                nameSize = 18.sp,
                statementSize = 15.sp,
            )
        }
        // 별은 하나다. 힌트 없이 풀었으면 켜지고, 아니면 흐리게 남아 다시 풀 까닭이 된다.
        val starText = stringResource(if (clear.stars > 0) Res.string.clear_star_earned else Res.string.clear_star_missed)
        // 받은 별은 화면이 뜬 뒤 한 박자 늦게 커지며 켜진다. 못 받은 별은 가만히 있다.
        // 새 카드 소개가 덮고 있었으면 그것이 걷힌 뒤에 켜진다(덮인 채로 켜지면 아무도 보지 못한다).
        val pop by rememberAppear(clear to shown, millis = 360, delayMillis = 200)
        // 별이 켜지면 둘레로 작은 빛 여덟 줄기가 퍼지며 사라진다. 축하는 이만큼만 한다(색종이 같은 것은 판마다 보기에 과하다).
        // 동작 줄이기를 켰으면 값이 처음부터 1 이라 아무것도 그리지 않는다.
        val burst by rememberAppear(clear to shown, millis = 650, delayMillis = 380)
        Text(
            "★",
            modifier = Modifier
                .drawBehind {
                    // 별을 못 받았으면 값을 읽지도 않는다. 읽으면 그리는 것이 없어도 650ms 동안 프레임마다 화면을 다시 그린다.
                    val t = if (clear.stars > 0) burst else 1f
                    if (t > 0f && t < 1f) {
                        // 별 끝에서 조금 떨어져 시작하고 44dp 에서 끝난다. 똑바로 위아래로 가는 줄기는 두지 않는다
                        // (22.5도씩 비껴 놓았다). 위의 카드와 아래 글이 별 가운데에서 39dp 쯤에 있어서, 곧은 줄기는 거기에 닿는다.
                        val from = (21f + 14f * t).dp.toPx()
                        val to = (26f + 18f * t).dp.toPx()
                        for (i in 0 until 8) {
                            val angle = (i * 45f - 67.5f) * (PI.toFloat() / 180f)
                            val dir = Offset(cos(angle), sin(angle))
                            drawLine(
                                color = GardenPalette.Sun.copy(alpha = 1f - t),
                                start = center + dir * from,
                                end = center + dir * to,
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                .graphicsLayer {
                    if (clear.stars > 0) {
                        // 제 크기를 살짝 넘었다가 자리 잡는다.
                        val s = 0.4f + 0.6f * pop + 0.45f * sin(PI.toFloat() * pop)
                        scaleX = s
                        scaleY = s
                        alpha = (pop * 2f).coerceAtMost(1f)
                    }
                }
                .testTag("clear:star").semantics { contentDescription = starText },
            color = if (clear.stars > 0) GardenPalette.Sun else Color(0xFF5F8270),
            fontSize = 34.sp,
        )
        // 제한 모드: 받은 표시를 별 아래에 적는다. 기준 수를 맞췄으면 금빛 ◆, 아니면 ◇ 와 무엇이 모자랐는지 한 줄.
        clear.restrictedTitle?.let { title ->
            val par = clear.restricted == RestrictedMark.PAR
            Text(
                (if (par) "◆ " else "◇ ") + title,
                color = if (par) GardenPalette.Sun else Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center,
                modifier = Modifier.testTag("clear:restricted"),
            )
        }
        Text(clear.summary, color = Color(0xFFCFE3D3), fontSize = 14.sp, textAlign = TextAlign.Center)
        clear.restrictedNote?.let { note ->
            Text(note, color = Color(0xFFCFE3D3), fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.testTag("clear:restricted:note"))
        }
        // 보상 카드가 없는 판(입문 보스)은 무엇을 해냈는지 한 줄로 적어 준다.
        val noteKey = "clear.note.${stage.id}"
        if (GameText.has(noteKey)) {
            Text(
                GameText[noteKey],
                color = Color.White, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp).testTag("clear:note"),
            )
        }
        // 새로 열린 것을 한 줄로 알린다. 월드의 본편을 처음 끝냈으면 다음 판으로 바로 넘기지 않고 정원으로 돌려보내,
        // 나무에서 등불이 다 켜지고 새 월드가 열린 것을 보게 한다.
        val opened = listOfNotNull(
            when {
                !clear.opensWorld -> null
                clear.openedWorlds.isEmpty() -> stringResource(Res.string.clear_world_opened)
                else -> stringResource(Res.string.clear_world_opened_named, clear.openedWorlds.joinToString(", "))
            },
            stringResource(Res.string.clear_challenge_opened).takeIf { clear.opensChallenge },
        )
        if (opened.isNotEmpty()) {
            Text(
                opened.joinToString("\n"),
                color = GardenPalette.Sun, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center,
                modifier = Modifier.testTag("clear:opened"),
            )
        }
        // 「정돈」은 보상 카드처럼 눈에 보이는 것이 없어서 얻은 줄 모르고 지나가기 쉽다. 무엇이고 어디서 쓰는지 따로 적는다.
        if (clear.tidyGained) {
            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .background(GardenPalette.Tidy.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("clear:tidy"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(Res.string.clear_tidy_title), color = GardenPalette.Sun, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
                Text(stringResource(Res.string.clear_tidy_note), color = Color.White, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
            }
        }
        val next = clear.next?.takeIf { !clear.worldDone }
        Button(
            onClick = { if (next != null) onNext(next) else if (clear.board) onTable() else onBack() },
            modifier = Modifier.widthIn(min = 260.dp).defaultMinSize(minHeight = 46.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GardenPalette.Sun, contentColor = GardenPalette.OnSun),
        ) {
            // 다음 판이 다른 월드에 있으면(깬 월드의 마지막 판을 다시 풀었다) 판 이름 대신 월드 이름을 적어 월드가 바뀐다는 것을 알린다.
            val nextWorld = clear.nextWorld
            Text(
                when {
                    next == null && clear.board -> stringResource(Res.string.clear_to_board)
                    next == null -> stringResource(Res.string.clear_to_garden)
                    nextWorld != null -> stringResource(Res.string.clear_next_world, nextWorld)
                    else -> stringResource(Res.string.clear_next, next.name)
                },
                fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center,
                modifier = Modifier.testTag("clear:next"),
            )
        }
        // 표 월드에서는 "다음"이 표의 다음 판으로 간다. 다른 판을 고르고 싶을 때 표로 돌아가는 단추를 따로 둔다.
        if (next != null && clear.board) {
            OutlinedButton(
                onClick = onTable,
                modifier = Modifier.widthIn(min = 260.dp).defaultMinSize(minHeight = 46.dp).testTag("clear:table"),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.5.dp, GardenPalette.Sun),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent, contentColor = GardenPalette.Sun),
            ) {
                Text(stringResource(Res.string.clear_to_board), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        // 보스를 깨면 정원으로 돌아가므로 월드가 끝난 것처럼 보인다. 도전 판이 열렸으면 바로 보러 갈 수 있게 한다.
        if (clear.opensChallenge && onChallenges != null) {
            OutlinedButton(
                onClick = onChallenges,
                modifier = Modifier.widthIn(min = 260.dp).defaultMinSize(minHeight = 46.dp).testTag("clear:challenges"),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.5.dp, GardenPalette.Sun),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent, contentColor = GardenPalette.Sun),
            ) {
                Text(stringResource(Res.string.clear_see_challenges), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        OutlinedButton(
            onClick = onAgain,
            modifier = Modifier.widthIn(min = 260.dp).defaultMinSize(minHeight = 46.dp),
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.5.dp, GardenPalette.Line),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = GardenPalette.Panel, contentColor = GardenPalette.Ink),
        ) {
            Text(stringResource(Res.string.clear_again), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/**
 * 온실에서 내 정리를 다 증명했을 때의 화면. 방금 카드가 된 정리를 보라색 카드로 보여 주고, 어디서 쓸 수 있는지 한 줄로 알린다.
 * 별과 다음 판이 없으므로 단추는 "온실로" 하나다.
 */
@Composable
fun CustomClearOverlay(card: Card, originLabel: String, moves: Int, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val appear by rememberAppear(card)
    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = appear }
            .background(GardenPalette.Deep.copy(alpha = 0.93f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag(ProofTags.CUSTOM_CLEAR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(Res.string.greenhouse_cleared_title), color = GardenPalette.Sun, fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = TextAlign.Center)
        GardenCard(
            kind = stringResource(Res.string.card_kind_custom),
            origin = originLabel,
            name = card.name,
            statement = mathText(card.statement, small = false),
            color = GardenPalette.Custom,
            modifier = Modifier.rotate(-3f),
            width = 220.dp,
            nameSize = 20.sp,
            statementSize = 17.sp,
        )
        Text(stringResource(Res.string.greenhouse_cleared_moves, moves), color = Color(0xFFCFE3D3), fontSize = 14.sp, textAlign = TextAlign.Center)
        Text(
            stringResource(Res.string.greenhouse_cleared_note),
            color = Color.White, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
        Button(
            onClick = onBack,
            modifier = Modifier.widthIn(min = 260.dp).defaultMinSize(minHeight = 46.dp).testTag(ProofTags.CUSTOM_CLEAR_BACK),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GardenPalette.Sun, contentColor = GardenPalette.OnSun),
        ) {
            Text(stringResource(Res.string.greenhouse_to_greenhouse), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/**
 * 새로 얻은 카드 소개. 카드가 뒷면에서 앞면으로 뒤집히며 크게 뜨고, 아래에 카드 사전과 같은 쉬운 설명과 전후 예시가 붙는다.
 * 규칙 카드는 "새 규칙을 배웠어요", 직접 증명한 카드는 "내가 증명한 정리"다. 아무 데나 한 번 탭하면 닫힌다.
 * 동작 줄이기를 켰으면 뒤집지 않고 앞면으로 바로 보인다.
 */
@Composable
private fun NewCardReveal(card: Card, originLabel: String, onDismiss: () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    val flip = remember(card.id) { Animatable(if (reduceMotion) 0f else 180f) }
    LaunchedEffect(card.id) { flip.animateTo(0f, tween(durationMillis = 700, easing = FastOutSlowInEasing)) }
    val rule = card.kind == CardKind.SEED
    Column(
        modifier = Modifier
            .fillMaxSize()
            // 비치지 않게 다 덮는다. 조금이라도 비치면 아래에 깔린 요약(글, 카드, 별, 단추)이 소개 글 뒤로 흐릿하게 겹쳐 보인다.
            .background(GardenPalette.Deep)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag(ProofTags.NEW_CARD),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(if (rule) Res.string.reveal_rule else Res.string.reveal_theorem),
            color = GardenPalette.Sun,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
        Box(
            modifier = Modifier.graphicsLayer {
                rotationY = flip.value
                cameraDistance = 14f * density
            },
            contentAlignment = Alignment.Center,
        ) {
            // 앞면은 처음부터 자리를 잡고 있고(뒤집히기 전에는 보이지 않는다), 뒷면은 그 크기에 맞춰 덮는다.
            // 뒷면의 크기를 따로 정했을 때는 앞면과 키가 달라서, 카드가 넘어가는 순간 위아래 글이 함께 튀었다.
            GardenCard(
                kind = stringResource(if (rule) Res.string.card_kind_rule else Res.string.card_kind_theorem),
                origin = originLabel,
                name = card.name,
                statement = mathText(card.statement, small = false),
                color = if (rule) GardenPalette.Seed else GardenPalette.Leaf,
                modifier = Modifier.graphicsLayer { alpha = if (flip.value > 90f) 0f else 1f },
                ruled = rule,
                width = 220.dp,
                nameSize = 20.sp,
                statementSize = 17.sp,
            )
            if (flip.value > 90f) {
                // 뒷면: 아직 무엇인지 모르는 카드. 도감의 ??? 칸과 같은 모습.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(GardenPalette.DeepChip, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("???", color = GardenPalette.OnDeepMute, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                }
            }
        }
        if (card.about.isNotBlank()) {
            Text(card.about, color = GardenPalette.OnDeep, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
        if (card.example.before.isNotBlank()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .background(GardenPalette.Panel, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                CardExampleBox(card.example)
            }
        }
        Text(stringResource(Res.string.reveal_dismiss), color = Color(0xFFCFE3D3), fontSize = 13.sp)
    }
}
