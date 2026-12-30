package org.comseung.mylean.ui.proof

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.systemBars
import org.comseung.mylean.platform.imeAnimationTarget
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import org.jetbrains.compose.resources.stringResource
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.DrawerView
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import org.comseung.mylean.platform.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.ime
import org.comseung.mylean.platform.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.HandCard
import org.comseung.mylean.core.game.HandCardKind
import org.comseung.mylean.core.game.Inventory
import org.comseung.mylean.core.game.ProofMessage
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.game.Tips
import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.ui.garden.rememberReduceMotion
import org.comseung.mylean.ui.garden.shortStageName
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.delay
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.ui.garden.rememberAppear
import androidx.compose.animation.animateContentSize
import org.comseung.mylean.ui.inventory.CardBackSheet
import org.comseung.mylean.ui.inventory.CardExampleBox
import org.comseung.mylean.ui.inventory.SheetAction
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import kotlin.math.roundToInt

/**
 * 증명 화면. 위에서부터 목표 패널, 지금까지 둔 수(여기까지 스크롤), 조립대, 한 줄 메시지, 택틱 줄, 손패, 입력줄.
 * 그릴 것은 전부 [state] 에 있고, 누른 것은 전부 [actions] 로 나간다.
 *
 * 카드나 택틱 버튼을 길게 누르면 카드 사전 시트가 열린다(설명과 예시는 [worlds] 의 콘텐츠에서 온다).
 * 처음 받는 규칙 카드·택틱 카드가 있으면 들어오자마자 설명 카드를 한 번 띄운다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProofScreen(
    state: ProofUiState,
    actions: ProofActions,
    onBack: () -> Unit,
    onNext: (Stage) -> Unit,
    modifier: Modifier = Modifier,
    /** 카드 사전의 설명과 예시를 찾는 곳. null 이면 길게 눌러도 사전이 열리지 않는다. */
    worlds: Worlds? = null,
    /** 짚어 주는 안내의 걸음들([Coach.stepsFor]). 비어 있으면 안내가 없다. 입문 1~4판을 처음 풀 때만 넘어온다. */
    coach: List<CoachStep> = emptyList(),
    /** 클리어 화면의 "정원으로". 지도에서 시작한 판이라도 지도가 아니라 정원까지 돌아간다. 주지 않으면 [onBack] 과 같다. */
    onGarden: () -> Unit = onBack,
    /** 클리어 화면의 "도전 판 보기". null 이면 그 단추가 없다. */
    onChallenges: (() -> Unit)? = null,
    /** 안내의 말풍선에 달린 단추를 눌렀다([CoachAction.id]). */
    onCoachAction: (String) -> Unit = {},
    /** 칠판을 왼쪽에, 조립대와 손패를 오른쪽에 나눠 두는가. 주지 않으면 창의 폭과 높이를 보고 정한다([isWideWindow]). */
    wide: Boolean = isWideWindow(),
) {
    val coachTargets = remember { mutableStateMapOf<String, Rect>() }
    // 안내가 어디까지 왔는지는 막 바깥에 둔다. 서랍, 사전, 입력줄이 떠서 막이 비켜 있다 돌아와도 처음으로 돌아가지 않는다.
    var coachIndex by rememberSaveable(state.stage.id) { mutableIntStateOf(0) }
    // 판을 깨면 안내는 끝난 것이다. "다시 하기"로 같은 판을 다시 풀어도 나오지 않는다.
    LaunchedEffect(state.clear != null) {
        if (state.clear != null) coachIndex = coach.size
    }
    val drag = remember { CardDrag() }
    var pageCard by remember { mutableStateOf<HandCard?>(null) }
    var pageTactic by remember { mutableStateOf<String?>(null) }
    var tacticList by remember { mutableStateOf(false) }
    if (tacticList) {
        TacticListDialog(
            tactics = state.tactics,
            selected = state.draft.tactic,
            onSelect = actions::selectTactic,
            onInfo = { name -> if (worlds != null) pageTactic = name },
            onDismiss = { tacticList = false },
        )
    }
    BackHandler(enabled = pageCard != null || pageTactic != null) {
        pageCard = null
        pageTactic = null
    }
    // 입력줄(기호 키 + 글자 칸)은 기본으로 접어 둔다. 카드만으로 풀 때 칠판과 손패가 함께 보이게 하려는 것이다.
    // "택틱" 줄 오른쪽의 ⌨ 버튼으로 펴고 접는다. 펴면 글자 칸에 바로 커서가 간다.
    var typingOpen by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    // 접을 때는 키보드도 바로 내린다. 입력줄이 접히는 것과 키보드가 내려가는 것이 같은 방향으로 함께 움직인다.
    val closeTyping: () -> Unit = {
        typingOpen = false
        focus.clearFocus()
        keyboard?.hide()
    }
    BackHandler(enabled = typingOpen && state.drawer == null && pageCard == null && pageTactic == null) {
        closeTyping()
    }
    // 입력줄은 키보드와 함께만 보인다. 키보드만 내려가면(뒤로 키, 키보드의 ▼) 입력줄도 접는다.
    // 접지 않으면 조립대와 손패가 다 펴진 위에 입력줄까지 남아서 칠판이 띠만큼 줄어든다(폭 360dp 폰에서는 가정이 잘린다).
    // 키보드가 얼마 동안 떠 있었던 뒤에만 그렇게 한다. 접자마자 다시 펴면 앞의 키보드가 내려갔다 올라오는 사이에
    // "보이지 않음"이 잠깐 지나가는데, 그때 접으면 막 편 입력줄이 닫힌다. 화면 키보드가 없는 기기에서는 접지 않는다.
    val imeVisible = WindowInsets.isImeVisible
    var typingKeyboardSeen by remember { mutableStateOf(false) }
    LaunchedEffect(typingOpen, imeVisible) {
        if (!typingOpen) {
            typingKeyboardSeen = false
        } else if (imeVisible) {
            if (!typingKeyboardSeen) {
                delay(KEYBOARD_SEEN_MS)
                typingKeyboardSeen = true
            }
        } else if (typingKeyboardSeen) {
            closeTyping()
        }
    }
    // `use` 카드는 값을 칩으로 고른다. 입력줄이 펴져 있으면 키보드가 조립대(값 슬롯과 칩 두 줄)를 접어 버리므로,
    // `use` 를 고르는 순간 입력줄을 접고 키보드를 내린다. 입력줄에 직접 친 `use …` 는 조립대를 열지 않으니 그대로다.
    LaunchedEffect(state.using) {
        if (state.using && typingOpen) closeTyping()
    }
    var trayBounds by remember { mutableStateOf(Rect.Zero) }
    var rootOffset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val overTray = drag.card != null && trayBounds.contains(drag.position)

    CompositionLocalProvider(LocalCoachTargets provides if (coach.isEmpty()) null else coachTargets) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GardenPalette.Ground)
            .onGloballyPositioned { rootOffset = it.positionInRoot() },
    ) {
        // 조각들. 세로로 긴 창에서는 위에서 아래로 한 줄로 쌓고, 가로로 넓은 창에서는 칠판을 왼쪽에, 나머지를 오른쪽에 둔다.
        // 키보드가 올라오는 만큼 조립대와 손패를 접는다(0 = 다 보임, 1 = 다 접힘). 키보드의 움직임을 그대로 따라가므로
        // 가운데의 택틱 줄은 입력을 열 때는 위로만, 닫을 때는 아래로만 움직인다. 전에는 손패가 먼저 접히고(아래로)
        // 키보드가 나중에 올라와서(위로) 택틱 줄이 중간에 반대로 움직였다.
        // 값은 배치 단계에서만 읽는다. 키보드가 움직이는 동안 화면을 다시 구성하지 않는다.
        val density = LocalDensity.current
        val ime = WindowInsets.ime
        val imeTarget = WindowInsets.imeAnimationTarget
        val imeFull = remember { intArrayOf(0) }
        // 키보드 높이에는 아래 시스템 막대(내비게이션 바)가 들어 있다. 화면 아래 여백은 키보드가 그 막대보다 높아진 뒤에야
        // 늘기 시작하므로, 접는 비율도 막대 높이를 뺀 구간에서 센다. 빼지 않으면 닫을 때 손패가 다 펴지기 전에 여백이
        // 먼저 멈춰서 택틱 줄이 제자리를 지나쳤다 돌아온다(삼성 56px, Pixel 24px).
        val bars = WindowInsets.systemBars
        val typingFold: () -> Float = remember(ime, imeTarget, bars, density) {
            {
                val base = bars.getBottom(density)
                val now = ime.getBottom(density)
                val target = imeTarget.getBottom(density)
                if (target > 0) imeFull[0] = target else if (now > imeFull[0]) imeFull[0] = now
                val span = imeFull[0] - base
                if (span <= 0) 0f else ((now - base).toFloat() / span).coerceIn(0f, 1f)
            }
        }


        // 가로로 넓은 창에서는 칠판이 옆에 따로 있어 키보드가 올라와도 조립대와 손패를 접지 않는다. 오른쪽 칸이 대신 스크롤된다.
        val fold: () -> Float = if (wide) NoFold else typingFold
        // 칠판(목표 + 둔 수)은 조립대 위에 남는 자리를 다 채운다. 내용이 짧아도 초록 판이 조립대 바로 위까지 내려와서
        // 칠판과 조립대 사이에 빈 바닥이 보이지 않는다. 둔 수는 칠판 안, 목표 아래에 분필 글씨로 적힌다.
        // 가정이 많은 판(입문 5)이나 글자가 큰 폰에서 내용이 칸보다 길면 칠판만 스크롤한다. 조립대(적용 단추), 메시지,
        // 택틱 줄, 손패는 아래에 붙어 있어 화면 밖으로 밀려나지 않는다.
        // 스크롤할 것이 없어도 위아래로 끌면 칠판이 살짝 따라왔다 돌아간다(고무줄 끌림).
        // 칸 높이는 재지 않는다. weight(1f) 가 주는 "딱 이 높이" 제약의 최소 높이가 verticalScroll 을 지나 그대로 내려가므로,
        // 칠판(GoalPanel 의 BoardLayout)이 스스로 칸만큼 커지고, 둔 수 목록은 그 안에 남은 높이만 쓴다. 키보드가 움직이는 동안에도 다시 구성하지 않고 배치만 다시 한다.
        // (BoxWithConstraints 로 쟀을 때는 키보드가 움직이는 프레임마다 칠판을 다시 구성해서 한 수의 화면 갱신이 600~800ms 로 늘었다.)
        val board: @Composable (Modifier) -> Unit = { place ->
            GoalPanel(
                state,
                modifier = place
                    .clipToBounds()
                    .rubberBand()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = if (wide) 4.dp else 12.dp)
                    // 옆 여백 안쪽, 초록 판에 맞춘다. 바깥에 붙이면 밝힌 테두리가 화면 양옆으로 나간다.
                    .coachMark(Coach.BOARD),
                onPickPlace = actions::pickPlace,
                onPickSet = actions::pickSet,
                onSetMore = actions::toggleSetMore,
                // 칠판의 가정을 누르면 손패에서 그 가정 카드를 누른 것과 같다.
                onTapHyp = { name -> Hand.hypsOf(state.goals.firstOrNull()).firstOrNull { it.name == name }?.let(actions::putCard) },
                log = state.log,
                onClearLog = actions::undoAll,
            )
        }
        val tray: @Composable () -> Unit = {
            Box(modifier = Modifier.foldBy(fold)) {
                AssemblyTray(
                    state = state,
                    actions = actions,
                    dragOver = overTray,
                    modifier = Modifier
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                        .onGloballyPositioned { trayBounds = it.boundsInRoot() },
                )
            }
        }
        // 펼친 Lean 원문이 길어도 아래를 밀어내지 않게 높이를 묶고 그 안에서 스크롤한다.
        val message: @Composable () -> Unit = {
            // 나란히 둔 높은 창(가로 태블릿)에서는 칠판 밑이 넉넉하니 더 길게 보여 준다.
            val most = if (wide && !isShortWindow()) 280.dp else 120.dp
            MessageLine(state.message, modifier = Modifier.heightIn(max = most).verticalScroll(rememberScrollState()))
        }
        // 택틱 줄 머리의 단추들: 손패 작게 보기, 택틱 목록, 입력줄 펴기.
        // 낮고 넓은 창(눕힌 폰)에서는 "택틱" 머리 줄을 두지 않고 그 단추들을 택틱 줄 끝에 붙인다. 머리 줄 한 줄(44dp)이면
        // 손패 카드의 아랫줄이 화면 밖으로 나간다. 택틱 단추에 폭을 남기려고 그 단추들은 글 없이 그림만 둔다.
        val oneLineTactics = wide && isShortWindow()
        val toggles: @Composable () -> Unit = {
            CompactToggle(iconOnly = oneLineTactics)
            // 택틱이 다섯 개를 넘으면 줄이 화면 밖으로 넘친다. 그때 목록 단추로 모두 펼쳐 고른다.
            // 한 줄로 붙인 줄은 더 좁아서 셋부터 넘친다.
            if (state.tactics.size > (if (oneLineTactics) ONE_LINE_TACTIC_LIST_FROM else TACTIC_LIST_FROM)) TacticListButton(onClick = { tacticList = true })
            TypeToggle(open = typingOpen, iconOnly = oneLineTactics, onClick = {
                if (typingOpen) {
                    closeTyping()
                } else {
                    typingOpen = true
                }
            })
        }
        val tacticRow: @Composable (Modifier) -> Unit = { place ->
            TacticRow(
                state.tactics,
                modifier = place,
                selected = state.draft.tactic,
                onSelect = actions::selectTactic,
                onInfo = { name -> if (worlds != null) pageTactic = name },
                // 안내가 짚는 단추도 줄 앞으로 꺼낸다. 뒤 월드의 택틱을 들고 앞 판에 오면 줄이 길어져서,
                // 줄 끝의 단추(연습 판의 「정돈」)가 화면 밖에 있을 수 있다. 앞의 세 단추는 늘 보이므로 그대로 둔다.
                reveal = state.newTactics + listOfNotNull(
                    coach.getOrNull(coachIndex)?.target?.takeIf { it.startsWith(COACH_TACTIC_PREFIX) }?.removePrefix(COACH_TACTIC_PREFIX)
                        ?.takeIf { name -> state.tactics.indexOfFirst { it.name == name } >= ALWAYS_VISIBLE_TACTICS },
                ),
            )
        }
        val lower: @Composable ColumnScope.() -> Unit = {
            if (oneLineTactics) {
                Row(modifier = Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    tacticRow(Modifier.weight(1f))
                    toggles()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(Res.string.proof_tactics),
                        modifier = Modifier.weight(1f),
                        color = GardenPalette.Mute,
                        fontSize = GardenDimens.MinText,
                    )
                    toggles()
                }
                tacticRow(Modifier)
            }
            Column(modifier = Modifier.foldBy(fold)) {
                SlowLongPress {
                HandPanel(
                    state = state,
                    actions = actions,
                    drag = drag,
                    onDrop = { card -> if (trayBounds.contains(drag.position)) actions.putCard(card) },
                    onPage = { card -> if (worlds != null) pageCard = card },
                    modifier = Modifier.padding(top = 5.dp),
                    // 나란히 둔 배치에서는 손잡이 줄을 두지 않고 탭 줄 앞의 단추로 서랍을 연다. 오른쪽 칸의 높이를 아끼고,
                    // 칸을 미는 손짓이 서랍을 여는 손짓과 겹치지 않는다.
                    handle = !wide,
                )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime)),
        ) {
            val typing: @Composable ColumnScope.() -> Unit = {
                AnimatedVisibility(
                    visible = typingOpen,
                    enter = expandVertically(tween(TYPE_MS), expandFrom = Alignment.Top) + fadeIn(tween(TYPE_MS)),
                    exit = shrinkVertically(tween(TYPE_MS), shrinkTowards = Alignment.Top) + fadeOut(tween(TYPE_MS)),
                ) {
                    // 실행하면 입력줄을 접는다. 전에는 키보드만 내려가고 입력줄이 남아서, 둔 수의 결과를 줄어든 칠판으로 봐야 했다.
                    CommandLine(state.input, state.bar, actions, autoFocus = true, canUndo = state.canUndo && !state.busy, onSubmitted = closeTyping)
                }
            }
            if (wide) {
                // 왼쪽: 제목 줄, 힌트, 칠판, 메시지. 칠판이 남는 높이를 다 쓴다.
                // 오른쪽: 조립대, 택틱 줄, 손패, 그리고 펼쳤을 때의 입력줄. 눕힌 폰의 높이(390dp 안팎)에 스크롤 없이 들어가게
                // 메시지는 칠판 밑으로 보내고 서랍 손잡이 줄은 뺐다. 그래도 모자라면(더 낮은 창, 큰 글꼴) 칸 안에서 스크롤한다.
                // 높이가 남는 화면(태블릿)에서는 조립대가 위에, 손패가 아래에 붙는다.
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(modifier = Modifier.weight(WIDE_BOARD_WEIGHT).fillMaxHeight()) {
                        // 낮은 창에서 키보드가 올라오면 제목 줄과 메시지를 접어 칠판에 높이를 준다. 접지 않으면 목표를 못 보고 쳐야 한다.
                        val leftFold = if (isShortWindow()) typingFold else NoFold
                        Box(modifier = Modifier.foldBy(leftFold)) {
                            TopBar(state, onBack = onBack, onHint = actions::hint, onReview = actions::reviewIntro)
                        }
                        HintStrip(state, onClose = actions::closeHint)
                        board(Modifier.weight(1f).fillMaxWidth())
                        Box(modifier = Modifier.foldBy(leftFold)) { message() }
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .testTag(ProofTags.SIDE),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            tray()
                            Column(content = lower)
                        }
                        typing()
                    }
                }
            } else {
                TopBar(state, onBack = onBack, onHint = actions::hint, onReview = actions::reviewIntro)
                HintStrip(state, onClose = actions::closeHint)
                board(Modifier.weight(1f).fillMaxWidth())
                tray()
                message()
                lower()
                typing()
            }
        }

        // 끌고 있는 카드: 살짝 기울고 그림자가 진다.
        drag.card?.let { card ->
            val half = with(LocalDensity.current) { (GardenDimens.HandCardWidth / 2).toPx() }
            HandCardView(
                card = card,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (drag.position.x - rootOffset.x - half).roundToInt(),
                            (drag.position.y - rootOffset.y - half).roundToInt(),
                        )
                    }
                    .rotate(-4f)
                    .shadow(12.dp, RoundedCornerShape(12.dp)),
            )
        }

        // 펼친 카드 서랍은 화면 위를 덮는다. 목표 식은 위쪽에 그대로 보인다.
        // 열고 닫을 때 어두운 바깥은 옅어지고 시트는 아래에서 올라오고 아래로 내려간다(백키·바깥 탭·끌어 내리기 모두).
        // 닫히는 동안에도 그릴 것이 있어야 하므로 마지막으로 본 서랍을 들고 있는다.
        val lastDrawer = remember { arrayOfNulls<DrawerView>(1) }
        state.drawer?.let { lastDrawer[0] = it }
        AnimatedVisibility(
            visible = state.drawer != null,
            enter = fadeIn(tween(SHEET_MS)),
            exit = fadeOut(tween(SHEET_MS)),
        ) {
            val drawer = state.drawer ?: lastDrawer[0]
            if (drawer != null) {
                SlowLongPress {
                CardDrawerSheet(
                    view = drawer,
                    // 나란히 둔 배치에서는 서랍이 오른쪽 칸만 덮는다. 카드를 찾는 동안에도 칠판이 보인다.
                    widthFraction = if (wide) 1f / (1f + WIDE_BOARD_WEIGHT) else 1f,
                    pinned = state.pinned,
                    actions = actions,
                    onPage = { card -> if (worlds != null) pageCard = card },
                    sheetModifier = Modifier.animateEnterExit(
                        enter = slideInVertically(tween(SHEET_MS)) { it },
                        exit = slideOutVertically(tween(SHEET_MS)) { it },
                    ),
                )
                }
            }
        }

        // 카드 사전: 길게 누른 카드의 식, 설명, 예시. 가정이 아니면 고정 단추가 아래에 붙는다.
        val content = worlds
        val card = pageCard
        if (content != null && card != null) {
            val pinned = card.key in state.pinned
            CardBackSheet(
                back = remember(card, content) { Inventory.page(card, content) },
                onClose = { pageCard = null },
                action = if (card.kind == HandCardKind.HYP) null else SheetAction(stringResource(if (pinned) Res.string.pin_off else Res.string.pin_on)) {
                    actions.togglePin(card)
                    pageCard = null
                },
                modifier = Modifier.testTag(ProofTags.CARD_PAGE),
            )
        }
        val tactic = pageTactic
        val tacticPage = if (content != null && tactic != null) remember(tactic, content) { Inventory.tacticPage(tactic, content, state.stage, state.allowed) } else null
        if (tacticPage != null) {
            CardBackSheet(back = tacticPage, onClose = { pageTactic = null }, modifier = Modifier.testTag(ProofTags.CARD_PAGE))
        }

        // 처음 받는 규칙 카드와 택틱 카드의 설명. 닫으면 다시 나오지 않는다.
        if (state.intro.isNotEmpty() && !state.loading && state.clear == null) {
            IntroSheet(state.intro, review = state.introReview, onDismiss = actions::dismissIntro)
        }

        // 보스 판에 들어오면 이름표가 잠깐 떴다 사라진다. 설명 카드가 떠 있으면 그것이 닫힌 뒤에 뜬다.
        if (state.stage.kind == StageKind.BOSS && !state.loading && state.intro.isEmpty() && state.clear == null) {
            EntryBanner(state.stage.id, stringResource(Res.string.map_kind_boss), shortStageName(state.stage.name), ProofTags.BOSS_BANNER)
        }
        // 새 월드의 첫 판에 들어오면 월드 이름표가 같은 모양으로 뜬다. 앞 월드의 클리어 화면에서 "다음"으로 바로 넘어와도 월드가 바뀐 것을 안다.
        // 짚어 주는 안내가 있는 판에서는 띄우지 않는다(말풍선과 겹친다). 처음 푸는 사람은 정원에서 새 월드를 골라 들어오므로 이미 안다.
        val worldEntry = state.worldEntry
        if (worldEntry != null && coach.isEmpty() && state.stage.kind != StageKind.BOSS && !state.loading && state.intro.isEmpty() && state.clear == null) {
            EntryBanner(state.stage.id, stringResource(Res.string.proof_world_banner), stringResource(Res.string.map_title, worldEntry), ProofTags.WORLD_BANNER)
        }

        // 짚어 주는 안내. 첫 설명 카드, 서랍, 사전, 입력줄이 떠 있는 동안에는 비켜 있는다.
        val coachUp = coach.isNotEmpty() && state.intro.isEmpty() && !state.loading &&
            state.drawer == null && pageCard == null && pageTactic == null && !typingOpen
        if (coachUp && state.clear == null) {
            CoachOverlay(
                coach, state, coachTargets, rootOffset,
                index = coachIndex,
                onIndex = { coachIndex = it },
                onAction = onCoachAction,
            )
        }
        // 안내가 떠 있는 채로 판을 깼으면 안내의 어두운 막만 클리어 화면 밑에 남긴다. 막이 먼저 걷히면
        // 클리어 화면이 스며드는 동안 밝은 화면이 한두 프레임 번쩍였다가 다시 어두워진다(입문 1~4판).
        val dimUnderClear = remember(state.clear != null) { state.clear != null && coachUp && coachIndex < coach.size }

        state.clear?.let { clear ->
            if (dimUnderClear) Box(Modifier.fillMaxSize().background(CoachScrim))
            // 온실에서는 별도 다음 판도 없다. 방금 만든 카드를 보여 주고 온실로 돌려보낸다.
            val made = clear.custom
            if (made != null) CustomClearOverlay(card = made, originLabel = state.originLabel, moves = clear.moves, onBack = onGarden)
            else ClearOverlay(
                stage = state.stage,
                originLabel = state.originLabel,
                clear = clear,
                onNext = onNext,
                onBack = onGarden,
                onAgain = actions::restart,
                onChallenges = onChallenges,
                // 표 월드의 판은 표에서 골라 들어왔다. 깬 뒤에는 정원이 아니라 그 표로 돌아간다.
                onTable = onBack,
            )
        }
    }
    }
}

/** 택틱 줄 끝에 단추들을 붙인 좁은 줄에서는 택틱이 이보다 많으면 목록 단추를 둔다. */
private const val ONE_LINE_TACTIC_LIST_FROM = 2

/** 가로로 넓은 창에서 칠판 칸이 오른쪽 칸보다 넓은 정도. */
private const val WIDE_BOARD_WEIGHT = 1.15f

/** 칠판과 오른쪽 칸을 나란히 두려면 창의 폭이 적어도 이만큼은 돼야 한다. 그보다 좁으면 두 칸 모두 폰 세로보다 좁아진다. */
private val SplitMinWidth = 560.dp

/** 창의 높이가 이보다 낮으면 한 줄로 쌓았을 때 칠판에 남는 높이가 거의 없다(조립대부터 손패까지가 500dp 안팎이다). */
private val StackMinHeight = 600.dp

/** 창의 폭이 이만큼 넓으면 높이가 넉넉해도 나란히 둔다. 한 줄로 쌓으면 칠판과 손패가 옆으로 늘어나기만 한다. */
private val SplitAlwaysWidth = 840.dp

private val NoFold: () -> Float = { 0f }

/**
 * 칠판을 옆에 따로 둘 만큼 넓은 창인가. 기기의 종류나 돌린 방향은 보지 않고 창의 폭과 높이만 본다.
 * 그래서 눕힌 폰, 태블릿, 펼친 폴더블, 화면을 나눠 쓰는 창이 모두 같은 규칙으로 정해진다.
 * 키보드가 올라와도 창 크기는 바뀌지 않으므로 그동안 배치가 뒤집히지 않는다.
 */
@Composable
internal fun isWideWindow(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { splitsBoard(size.width.toDp(), size.height.toDp()) }
}

/** 창의 높이가 한 줄로 쌓기에 모자란가(눕힌 폰). 이런 창에서는 높이를 아끼는 쪽으로 배치한다. */
@Composable
internal fun isShortWindow(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { size.height.toDp() } < StackMinHeight
}

/** 폭 [width], 높이 [height] 인 창에서 칠판을 옆에 따로 두는가. */
internal fun splitsBoard(width: Dp, height: Dp): Boolean =
    width >= SplitMinWidth && (height < StackMinHeight || width >= SplitAlwaysWidth)

/**
 * [fraction] 만큼 아래쪽부터 접는다(0 = 다 보임, 1 = 높이 0). 값은 배치와 그리기 단계에서만 읽으므로,
 * 프레임마다 바뀌어도 다시 구성하지 않는다. 접힌 부분은 잘려서 보이지도 눌리지도 않는다.
 */
private fun Modifier.foldBy(fraction: () -> Float): Modifier = this
    .clipToBounds()
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val height = (placeable.height * (1f - fraction())).roundToInt()
        layout(placeable.width, height) { placeable.place(0, 0) }
    }
    .graphicsLayer { alpha = 1f - fraction() }

/** "택틱" 줄 오른쪽의 작은 버튼. 접힌 입력줄을 펴고 접는다. */
@Composable
private fun TypeToggle(open: Boolean, onClick: () -> Unit, /** 글 없이 그림만 둔다(자리가 좁은 줄). */ iconOnly: Boolean = false) {
    val label = stringResource(if (open) Res.string.proof_type_close else Res.string.proof_type_open)
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = GardenDimens.MinTouch)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(ProofTags.TYPE_TOGGLE),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (iconOnly) "⌨" else "⌨ $label",
            modifier = Modifier
                .background(if (open) GardenPalette.Deep else GardenPalette.Panel, shape)
                .border(BorderStroke(1.dp, if (open) GardenPalette.Deep else Color(0xFFD3DDCC)), shape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (open) Color.White else GardenPalette.InkSoft,
            fontSize = GardenDimens.MinText,
        )
    }
}

@Composable
private fun TopBar(state: ProofUiState, onBack: () -> Unit, onHint: () -> Unit, onReview: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarButton(description = stringResource(Res.string.action_back), onClick = onBack) {
            LineIconView(LineIcon.BACK, GardenPalette.Ink)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(
                state.stage.name,
                color = GardenPalette.Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                // 번역된 판 이름은 길다("Rewrite with a hypothesis"). 한 줄에 안 들면 둘째 줄로 넘긴다. 한국어 이름은 모두 한 줄에 든다.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val count = state.restrictedCount
            if (count == null) {
                // 자리가 모자라면 끝을 줄인다. 줄을 바꾸게 두면 첫 낱말만 남았다("Dunia", "Mundo").
                Text(
                    state.subtitle, color = GardenPalette.Mute, fontSize = GardenDimens.MinText,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                )
            } else {
                // 제한 모드: 월드 이름 대신 이름표와 "3 / 8수" 를 적는다. 기준을 넘어도 색을 바꾸거나 막지 않는다.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "◆ " + stringResource(Res.string.restricted_mode),
                        color = GardenPalette.OnSun, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                        modifier = Modifier
                            .background(GardenPalette.Sun, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                            .testTag(ProofTags.RESTRICTED),
                    )
                    Text(
                        count, color = GardenPalette.Mute, fontSize = GardenDimens.MinText, maxLines = 1,
                        modifier = Modifier.testTag(ProofTags.RESTRICTED_COUNT),
                    )
                }
            }
        }
        // 입문 월드에서는 설명을 다시 여는 단추가 늘 보인다. 처음 뜬 설명을 놓쳐도 막히지 않게 한다.
        if (state.canReview) {
            BarButton(description = stringResource(Res.string.review), onClick = onReview, tag = ProofTags.REVIEW) {
                BarLabel(stringResource(Res.string.review))
            }
        }
        // 힌트는 글 세 단계다. 쓰기 시작하면 몇 단계째인지 보인다.
        // 되돌리기는 여기 없다. 조립대의 적용 단추 왼쪽에 있다.
        // 도전 판은 힌트를 주지 않는다. 단추는 흐리게 남고, 누르면 까닭을 한 줄로 알린다.
        // 온실의 내 정리에는 힌트가 없어 단추도 없다.
        if (state.hintLevels > 0) BarButton(description = stringResource(Res.string.hint), onClick = onHint, tag = ProofTags.HINT, dim = state.hintsClosed) {
            LineIconView(LineIcon.HINT, GardenPalette.Ink, size = 20.dp)
            BarLabel(
                if (state.hintLevel == 0) stringResource(Res.string.hint) else stringResource(Res.string.hint_level, state.hintLevel, state.hintLevels),
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun BarButton(description: String, onClick: () -> Unit, tag: String? = null, dim: Boolean = false, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .alpha(if (dim) 0.4f else 1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
private fun BarLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = GardenPalette.Ink, fontWeight = FontWeight.Medium, fontSize = 14.sp)
}

/**
 * 본 힌트. 위쪽 줄 바로 아래, 힌트 단추 밑에 있다. 메시지 줄과 따로라서 수를 두거나 틀린 수의 까닭이 떠도 남는다.
 * 누르면 한 줄로 접히고 다시 누르면 펴진다. 힌트 단추를 눌러 단계가 바뀌면 다시 펴진다.
 * 오른쪽 × 로 띠를 닫는다. 힌트 단추를 다시 누르면 같은 단계가 다시 열린다.
 */
/** 힌트 띠의 줄 높이(전부터 쓰던 기본 줄 높이와 같다). 펼치면 네 줄 반까지 보이고, 그보다 긴 힌트는 띠 안에서 스크롤한다. */
private val HINT_LINE = 24.sp

@Composable
private fun HintStrip(state: ProofUiState, onClose: () -> Unit) {
    val text = state.hintText ?: return
    var folded by rememberSaveable(state.stage.id, state.hintLevel) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
            .animateContentSize(tween(MESSAGE_MS))
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFFF6DA))
            .border(BorderStroke(1.dp, GardenPalette.Sun.copy(alpha = 0.6f)), RoundedCornerShape(12.dp))
            .clickable(role = Role.Button) { folded = !folded }
            .heightIn(min = GardenDimens.MinTouch)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(ProofTags.HINT_STRIP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.HINT, GardenPalette.OnSun, size = 18.dp)
        // 긴 힌트(열 줄이 넘는 것도 있다)가 칠판을 밀어내지 않게 높이를 네 줄 반으로 막고, 넘치면 띠 안에서 스크롤한다.
        // 반 줄을 걸쳐 두어 아래에 글이 더 있다는 것이 보인다.
        val scroll = rememberScrollState()
        LaunchedEffect(text) { scroll.scrollTo(0) }
        // 높이는 글과 같은 모양으로 다섯 줄을 재 보고 정한다. sp 를 dp 로 바꿔 셈하면 글자를 키운 폰에서 어긋난다
        // (Android 13 까지는 sp 를 dp 로 바꾸는 배율과 글을 그리는 배율이 다르다).
        val style = LocalTextStyle.current.merge(TextStyle(fontSize = GardenDimens.MinText, lineHeight = HINT_LINE))
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val maxHeight = remember(style, density) {
            val lines = measurer.measure("가\n가\n가\n가\n가", style)
            with(density) { ((lines.getLineBottom(3) + lines.getLineBottom(4)) / 2f).toDp() }
        }
        Text(
            text,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .then(if (folded) Modifier else Modifier.heightIn(max = maxHeight).verticalScroll(scroll))
                .testTag(ProofTags.HINT_TEXT),
            color = GardenPalette.OnSun,
            style = style,
            maxLines = if (folded) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
        )
        Text(if (folded) "▾" else "▴", color = GardenPalette.OnSun.copy(alpha = 0.7f), fontSize = GardenDimens.MinText)
        val closeLabel = stringResource(Res.string.proof_hint_close)
        Box(
            modifier = Modifier
                .padding(start = 4.dp)
                .size(GardenDimens.MinTouch)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = onClose)
                .semantics { contentDescription = closeLabel }
                .testTag(ProofTags.HINT_CLOSE),
            contentAlignment = Alignment.Center,
        ) {
            Text("×", color = GardenPalette.OnSun.copy(alpha = 0.8f), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

/**
 * 보스 판이나 새 월드의 첫 판에 들어올 때의 이름표: "보스"와 판 이름(또는 "새 월드"와 월드 이름)이 1초쯤 떴다 사라진다. 경고 화면처럼 요란하게 하지 않는다.
 * 누르는 것을 막지 않는다(떠 있는 동안에도 아래의 화면을 그대로 누를 수 있다). 같은 판에서는 한 번만 뜬다.
 */
@Composable
private fun EntryBanner(stageId: String, kind: String, name: String, tag: String) {
    var shown by rememberSaveable(stageId) { mutableStateOf(false) }
    if (shown) return
    val reduceMotion = rememberReduceMotion()
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(stageId) {
        if (!reduceMotion) alpha.animateTo(1f, tween(BOSS_FADE_MS))
        delay(BOSS_HOLD_MS)
        if (!reduceMotion) alpha.animateTo(0f, tween(BOSS_FADE_MS))
        shown = true
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    this.alpha = alpha.value
                    val s = 0.96f + 0.04f * alpha.value
                    scaleX = s
                    scaleY = s
                }
                .padding(horizontal = 32.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp))
                .background(GardenPalette.Deep, RoundedCornerShape(18.dp))
                .border(2.dp, GardenPalette.Sun, RoundedCornerShape(18.dp))
                .padding(horizontal = 28.dp, vertical = 16.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .testTag(tag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(kind, color = GardenPalette.Sun, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(name, color = GardenPalette.OnDeep, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}

/** 조립대 아래 한 줄. 틀린 수의 이유는 빨갛게 나오고, 누르면 Lean 원문이 펼쳐진다. */
@Composable
private fun MessageLine(message: ProofMessage?, modifier: Modifier = Modifier) {
    var expanded by remember(message) { mutableStateOf(false) }
    val detail = message?.detail?.takeIf { it.isNotBlank() }
    Column(
        modifier = modifier
            // 한 줄이던 메시지가 두 줄이 되거나 Lean 원문을 펼치면 위의 칠판과 조립대가 밀린다. 툭 밀리지 않고 따라 움직이게 한다.
            .animateContentSize(tween(MESSAGE_MS))
            .fillMaxWidth()
            .heightIn(min = if (detail != null) GardenDimens.MinTouch else 36.dp)
            .then(if (detail != null) Modifier.clickable { expanded = !expanded } else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(ProofTags.MESSAGE),
    ) {
        if (message != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    message.text,
                    modifier = Modifier.weight(1f, fill = false),
                    color = if (message.bad) GardenPalette.Error else GardenPalette.InkSoft,
                    fontSize = GardenDimens.MinText,
                )
                // Lean 원문이 있으면 눌러서 펼칠 수 있다는 것을 글로도 적는다. 꺽쇠만으로는 눈에 띄지 않았다.
                if (detail != null) {
                    Text(
                        stringResource(if (expanded) Res.string.message_less else Res.string.message_more),
                        modifier = Modifier.padding(start = 8.dp).testTag("proof-message-more"),
                        color = GardenPalette.Mute,
                        fontWeight = FontWeight.Medium,
                        fontSize = GardenDimens.MinText,
                    )
                }
            }
            if (expanded && detail != null) {
                Text(
                    detail,
                    modifier = Modifier.padding(top = 4.dp),
                    color = GardenPalette.Mute,
                    fontFamily = FontFamily.Monospace,
                    fontSize = GardenDimens.MinText,
                )
            }
        }
    }
}

/**
 * 처음 받는 카드의 설명 카드. 규칙 카드는 "증명하지 않고 받는 정의"라는 것을, 택틱 카드는 무엇을 하는지를
 * 예시와 함께 한 번 보여 준다. 다시 보고 싶으면 카드를 길게 누르면 된다.
 */
@Composable
private fun IntroSheet(cards: List<Card>, review: Boolean, onDismiss: () -> Unit) {
    // 게임 소개 창과 같은 움직임: 어두운 바깥이 스며들고 창은 살짝 작았다가 제 크기로 뜬다.
    val appear by rememberAppear()
    Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = appear }.background(Color(0x99000000)).clickable(enabled = false) {}) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(20.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = 0.94f + 0.06f * appear
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(20.dp))
                .background(GardenPalette.Panel)
                .padding(16.dp)
                .testTag(ProofTags.INTRO),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val rules = cards.any { it.kind == CardKind.SEED }
            Text(
                when {
                    review -> stringResource(Res.string.intro_review)
                    rules -> stringResource(Res.string.intro_new_rules)
                    cards.all(Tips::isGrand) -> stringResource(Res.string.intro_grand)
                    cards.all { it.id == Tips.EXISTS_ID } -> stringResource(Res.string.intro_new_symbol)
                    cards.all { it.id in Tips.CONCEPTS } -> stringResource(Res.string.intro_new_concept)
                    cards.all(Tips::isTip) -> stringResource(Res.string.intro_new_feature)
                    else -> stringResource(Res.string.intro_new_tactic)
                },
                color = GardenPalette.Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            if (rules) {
                Text(
                    stringResource(Res.string.intro_rules_note),
                    color = GardenPalette.InkSoft,
                    fontSize = GardenDimens.MinText,
                )
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (card in cards) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            card.name,
                            color = if (card.kind == CardKind.SEED) GardenPalette.Seed else GardenPalette.Tactic,
                            // 카드 이름은 Lean 의 이름이라 고정폭으로 적는다. 개념 설명의 이름은 말이라서 본문 글꼴로 적는다.
                            fontFamily = if (Tips.isTip(card)) FontFamily.Default else FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        if (card.statement.isNotBlank()) {
                            Text(mathText(card.statement), color = GardenPalette.Ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Text(card.about, color = GardenPalette.InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
                        if (!card.example.isEmpty) CardExampleBox(card.example)
                    }
                }
            }
            // 길게 눌러 다시 볼 수 있는 것은 카드와 택틱 단추뿐이다. 개념 설명만 뜬 창에서는 이 말을 뺀다.
            if (!cards.all { it.id in Tips.CONCEPTS || Tips.isGrand(it) }) {
                Text(
                    stringResource(Res.string.intro_long_press),
                    color = GardenPalette.InkSoft,
                    fontSize = GardenDimens.MinText,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(GardenPalette.Sun)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .testTag(ProofTags.INTRO_OK),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.intro_ok), color = GardenPalette.OnSun, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * 카드의 길게 누르기(카드 사전)를 기본(400ms)보다 늦게 잡는다. 천천히 넘기거나 끌려고 손가락을 대고 있다가
 * 시트가 뜨는 일을 줄인다. 손가락이 움직이면(스크롤·끌기) 길게 누르기는 원래대로 취소된다.
 */
@Composable
private fun SlowLongPress(content: @Composable () -> Unit) {
    val base = LocalViewConfiguration.current
    val slow = remember(base) {
        object : ViewConfiguration by base {
            override val longPressTimeoutMillis: Long get() = CARD_LONG_PRESS_MS
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides slow, content = content)
}

private const val CARD_LONG_PRESS_MS = 650L

/** 메시지 줄의 높이가 바뀌는 시간. 글은 바로 바뀌고 자리만 따라간다. */
private const val MESSAGE_MS = 160

/** 보스 이름표가 스며들고 사라지는 시간, 그 사이에 머무는 시간. 합쳐서 1초 남짓이다. */
private const val BOSS_FADE_MS = 180
private const val BOSS_HOLD_MS = 900L

/** 키보드가 이만큼 떠 있은 뒤부터, 키보드가 내려가면 입력줄도 접는다. */
private const val KEYBOARD_SEEN_MS = 400L

/** 직접 입력을 펴고 접을 때 입력줄이 움직이는 시간. */
private const val TYPE_MS = 220

/** 카드 서랍이 올라오고 내려가는 시간. */
private const val SHEET_MS = 240

/** 택틱 줄 머리에 목록 단추가 생기는 단추 수(이보다 많을 때). 폭 360dp 폰에서 다섯 개까지는 한 화면에 들어간다. */
private const val TACTIC_LIST_FROM = 5

/** [Coach.tactic] 이 만드는 이름의 앞부분. */
private const val COACH_TACTIC_PREFIX = "tactic:"

/** 택틱 줄에서 좁은 화면에도 늘 보이는 앞쪽 단추의 수(rfl, rw, induction). */
private const val ALWAYS_VISIBLE_TACTICS = 3
