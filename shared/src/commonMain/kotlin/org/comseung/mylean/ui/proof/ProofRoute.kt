package org.comseung.mylean.ui.proof

import org.comseung.mylean.platform.BackHandler
import kotlinx.coroutines.launch
import org.comseung.mylean.review.ReviewPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Modifier
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.inventory.TidyLoadoutScreen
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import org.comseung.mylean.platform.isImeVisible
import org.comseung.mylean.platform.LocalPlatformContext
import org.comseung.mylean.audio.GardenAudio
import org.comseung.mylean.audio.Sfx
import org.comseung.mylean.core.game.ProofMessage
import org.comseung.mylean.core.game.ProofUiState
import org.comseung.mylean.core.game.TacticDraft
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.Greenhouse
import org.comseung.mylean.core.game.Hand
import org.comseung.mylean.core.game.Tidy
import org.comseung.mylean.core.game.TidyKit
import org.comseung.mylean.core.game.Tips
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.ui.GardenContainer
import org.comseung.mylean.ui.PlaceholderScreen

/** 증명 화면의 길목: 스테이지를 찾아 ViewModel 을 만들고 [ProofScreen] 에 잇는다. */
@Composable
fun ProofRoute(
    container: GardenContainer,
    stageId: String?,
    onBack: () -> Unit,
    onNext: (Stage) -> Unit,
    onGarden: () -> Unit = onBack,
    /** 클리어 화면의 "도전 판 보기": 그 월드의 지도를 연다. null 이면 단추가 없다. */
    onChallenges: ((worldId: String) -> Unit)? = null,
    /** 보스 판을 처음 깨고 나갈 때 Play 의 리뷰 창을 청할지([ReviewPrompt]). 개발자 메뉴의 화면에서는 끈다. */
    askReview: Boolean = false,
) {
    val stage = container.worlds.stages.firstOrNull { it.id == stageId }
    if (stage == null) {
        PlaceholderScreen(stringResource(Res.string.route_stage_missing), stringResource(Res.string.route_stage_missing_body, stageId.orEmpty()))
        return
    }
    // 「정돈」 장착은 들어올 때의 것으로 정한다. 장착은 인벤토리 탭에서 바꾸고, 바꾸면 스테이지를 새로 연다.
    // 연습 판(add.tidy)의 안내는 이 화면 위에 장착 화면을 연다. 열려 있는 동안에는 열 때의 장착을 붙들어 둔다:
    // 묶음을 누를 때마다 판을 새로 열지 않고, 장착 화면을 닫을 때 한 번만 새 장착으로 연다. 붙든 것은 카드 id 를 쉼표로 이은 글이다.
    var heldLoadout by rememberSaveable(stage.id) { mutableStateOf<String?>(null) }
    val loadout = heldLoadout?.split(',')?.filter { it.isNotEmpty() } ?: container.saved.loadout
    // 엔진을 바꾸면 같은 스테이지라도 새로 연다. 앱 언어를 바꿨을 때도 그렇다: 판 이름, 힌트, 카드 설명과
    // 이미 만든 안내 문장이 세션에 들어 있어서, 새로 열어야 새 언어로 나온다. 두던 수는 저장되어 있어 그대로 이어진다.
    // 제한 모드는 들어올 때의 스위치로 정한다. 판 안에는 스위치가 없어서 푸는 동안 바뀌지 않는다.
    val restricted = rememberSaveable(stage.id) { container.restrictedOn }
    val viewModel: ProofViewModel = viewModel(
        key = "proof/${container.name}/${stage.id}/${container.engineKind}/${loadout.joinToString(",")}/${GameText.language}/$restricted",
        factory = viewModelFactory {
            initializer {
                // 손패와 택틱은 들어올 때의 인벤토리로 정한다. 가진 것은 어느 월드의 판에서든 쓴다(이 판의 정리 자신만 빼고).
                // 제한 모드에서는 그 판의 원래 카드와 택틱만 쓰고, 「정돈」과 내 정리는 없다.
                val cards = if (restricted) container.progress.restrictedHandFor(stage).map(Hand::fromOwned) else Hand.cardsFor(stage, container.progress)
                ProofViewModel(
                    engine = container.engine,
                    worlds = container.worlds,
                    stage = stage,
                    cards = cards,
                    store = container.store,
                    appScope = container.appScope,
                    tidy = if (restricted) TidyKit.NONE else Tidy.forStage(stage, cards, container.progress, loadout),
                    tactics = if (restricted) container.progress.restrictedTacticsFor(stage) else container.progress.tacticsFor(stage),
                    restricted = restricted,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    // 펼친 서랍은 뒤로 가기로 접는다. 클리어 기록과 풀던 수는 세션이 저장소에 직접 적는다.
    BackHandler(enabled = state.drawer != null) { viewModel.actions.closeDrawer() }
    // 짚어 주는 안내는 그 판을 아직 깨지 않았을 때만(입문 월드는 깬 뒤에도). 들어올 때 정하고, 깨는 순간 사라지지 않게 기억해 둔다.
    // 손으로 쓴 안내(입문 1~4)가 없는 판에서는 만들어 낸 걸음 하나만 쓴다: 처음 생긴 택틱 단추, 괄호 보기(덧셈 6), 처음 쓰는 「정돈」 단추.
    // 이 판에서 쓸 카드가 끼워져 있을 때만 밝힌다. 빈 채로는, 또 끼워 둔 카드가 이 판의 손패에 없으면(이 판이 증명하려는 정리만 끼워 둔 때)
    // 단추를 눌러도 조립대에 오르지 않아 안내가 끝나지 않는다. 그때는 봤다고 적지도 않아서, 「정돈」이 되는 판에서 다시 밝힌다.
    val tidyPoint = state.tidy.usable && !container.saved.tidyPointed
    val coach = remember(stage.id, GameText.language, tidyPoint) {
        val note = Tips.newTactic(container.worlds, stage)
        // 연습 판의 안내는 덧셈 묶음을 끼우게 한다. 묶음이 없으면(개발자 메뉴로 다 열어 둔 때) 안내도 없다.
        val written = Coach.stepsFor(stage.id)
            .takeIf { stage.id != Coach.TIDY_PRACTICE || Tidy.bundleAvailable(container.progress, Tidy.ADD_BUNDLE) }.orEmpty()
        when {
            // 입문 월드의 손으로 쓴 안내는 이미 깬 판을 다시 풀 때도 뜬다. 입문을 다시 여는 사람은 누르는 법을 다시 보려는 사람이다.
            stage.id in container.progress.cleared && !(stage.world == Coach.ALWAYS_WORLD && written.isNotEmpty()) -> emptyList()
            written.isNotEmpty() -> written
            note != null -> listOf(Coach.newTactic(note.button, note.text, note.also))
            stage.id == BRACKETS_STAGE && !container.saved.bracketsSeen -> listOf(Coach.brackets())
            tidyPoint -> listOf(Coach.tidy())
            else -> emptyList()
        }
    }
    // 한 번만 알리는 것은 판을 떠날 때 봤다고 적는다. 들어오자마자 적으면 위의 목록이 다시 만들어져 안내가 사라진다.
    val pointsTidy by rememberUpdatedState(coach.singleOrNull()?.target == Coach.tactic(Tidy.ID))
    DisposableEffect(stage.id) {
        onDispose {
            if (stage.id == BRACKETS_STAGE) container.setBracketsSeen()
            if (pointsTidy) container.setTidyPointed()
        }
    }
    ProofSounds(state)
    // 들어올 때 이미 깬 판이었는지. 리뷰는 처음 깬 보스 판에서만 청한다.
    val firstClear = remember(stage.id) { stage.id !in container.progress.cleared }
    val reviewContext = LocalPlatformContext.current
    // 클리어 화면에서 나가는 길(다음 판, 정원으로, 도전 판 보기)에서 청한다. 화면을 먼저 옮기고 그 위에 창이 뜬다.
    val leaveCleared = {
        if (askReview && state.clear != null) {
            val cleared = (container.progress.cleared + stage.id).size
            container.appScope.launch { ReviewPrompt.askIfDue(reviewContext, container.store, stage, firstClear, cleared) }
        }
    }
    val handView = remember(container.saved.handCompact) {
        HandView(compact = container.saved.handCompact, onToggle = { container.setHandCompact(!container.saved.handCompact) })
    }
    val mathView = remember(container.saved.mathPretty) {
        MathView(pretty = container.saved.mathPretty, onToggle = { container.setMathPretty(!container.saved.mathPretty) })
    }
    CompositionLocalProvider(LocalHandView provides handView, LocalMathView provides mathView, LocalTacticNotes provides container.tacticNotesShown) {
        Box(Modifier.fillMaxSize()) {
            ProofScreen(
                state = state,
                actions = viewModel.actions,
                onBack = onBack,
                onNext = { onNext(it); leaveCleared() },
                worlds = container.worlds,
                coach = coach,
                onGarden = { onGarden(); leaveCleared() },
                onChallenges = onChallenges?.let { open -> { open(stage.world); leaveCleared() } },
                onCoachAction = { if (it == Coach.OPEN_TIDY) heldLoadout = container.saved.loadout.joinToString(",") },
            )
            if (heldLoadout != null) {
                TidyLoadoutScreen(
                    worlds = container.worlds,
                    progress = container.progress,
                    loadout = container.saved.loadout,
                    onSetLoadout = container::setLoadout,
                    onClose = { heldLoadout = null },
                    modifier = Modifier.background(GardenPalette.Ground).windowInsetsPadding(WindowInsets.safeDrawing),
                    coachBundle = Tidy.ADD_BUNDLE,
                )
            }
        }
    }
}

/**
 * 온실의 증명 화면: 내 정리 하나를 판의 모습으로 싸서([Greenhouse.stageFor]) 같은 [ProofScreen] 에 잇는다.
 * 손패는 가진 카드 전부와 증명된 다른 내 정리이고, 택틱은 배운 것 전부, 「정돈」은 지금 장착한 그대로다.
 * 다 풀면 세션이 엔진에 등록하고 카드로 저장한다. 안내, 별, 리뷰 창은 없다.
 */
@Composable
fun GreenhouseProofRoute(
    container: GardenContainer,
    theoremId: Long?,
    onBack: () -> Unit,
) {
    // 들어올 때의 정리와 장착을 붙들어 둔다. 증명이 끝나면 저장된 정리가 카드로 바뀌는데, 그때 화면을 새로 열면 안 된다.
    val theorem = remember(theoremId) { container.saved.customTheorems.firstOrNull { it.id == theoremId } }
    if (theorem == null) {
        PlaceholderScreen(stringResource(Res.string.tab_greenhouse), stringResource(Res.string.greenhouse_theorem_missing))
        return
    }
    val loadout = remember(theoremId) { container.saved.loadout }
    val viewModel: ProofViewModel = viewModel(
        key = "greenhouse/${container.name}/${theorem.id}/${container.engineKind}/${GameText.language}",
        factory = viewModelFactory {
            initializer {
                val stage = Greenhouse.stageFor(theorem, container.progress)
                val cards = Greenhouse.hand(theorem, container.progress)
                ProofViewModel(
                    engine = container.engine,
                    worlds = container.worlds,
                    stage = stage,
                    cards = cards,
                    store = container.store,
                    appScope = container.appScope,
                    tidy = Tidy.forStage(stage, cards, container.progress, loadout),
                    custom = theorem,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.drawer != null) { viewModel.actions.closeDrawer() }
    ProofSounds(state)
    val handView = remember(container.saved.handCompact) {
        HandView(compact = container.saved.handCompact, onToggle = { container.setHandCompact(!container.saved.handCompact) })
    }
    val mathView = remember(container.saved.mathPretty) {
        MathView(pretty = container.saved.mathPretty, onToggle = { container.setMathPretty(!container.saved.mathPretty) })
    }
    CompositionLocalProvider(LocalHandView provides handView, LocalMathView provides mathView, LocalTacticNotes provides container.tacticNotesShown) {
        ProofScreen(
            state = state,
            actions = viewModel.actions,
            onBack = onBack,
            onNext = {},
            worlds = container.worlds,
        )
    }
}

/** 괄호 보기를 알리는 판: 덧셈 6(add_assoc). 생략된 괄호를 처음 옮기는 판이다. */
private const val BRACKETS_STAGE = "add.6"

/**
 * 증명 화면의 효과음. 화면이 그리는 상태가 바뀐 것을 보고 낸다: 판을 깸, 수가 통함, 수가 통하지 않음, 조립대에 올림.
 * 판을 열 때(풀던 수를 이어 받을 때)는 내지 않고, 되돌리기처럼 둔 수가 줄어드는 것에도 내지 않는다.
 *
 * 입력줄에 글자를 치는 동안에도 조립대가 따라 바뀌지만, 그때는 글자마다 소리가 나지 않게 키보드가 떠 있으면 올리는 소리를 내지 않는다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProofSounds(state: ProofUiState) {
    val typing = WindowInsets.isImeVisible
    val context = LocalPlatformContext.current
    val audio = remember { GardenAudio.get(context) }
    val seen = remember(state.stage.id) { SeenProof() }
    SideEffect {
        if (state.loading) return@SideEffect
        if (seen.ready) {
            val message = state.message
            when {
                state.clear != null && !seen.cleared -> audio.play(Sfx.CLEAR)
                state.log.size > seen.moves -> audio.play(Sfx.OK)
                message != null && message.bad && message !== seen.message -> audio.play(Sfx.BAD)
                !typing && state.draft != seen.draft && !state.draft.isEmpty -> audio.play(Sfx.CARD)
            }
        }
        seen.ready = true
        seen.cleared = state.clear != null
        seen.moves = state.log.size
        seen.message = state.message
        seen.draft = state.draft
    }
}

/** [ProofSounds] 가 지난번에 본 것. */
private class SeenProof {
    var ready = false
    var cleared = false
    var moves = 0
    var message: ProofMessage? = null
    var draft: TacticDraft = TacticDraft.EMPTY
}
