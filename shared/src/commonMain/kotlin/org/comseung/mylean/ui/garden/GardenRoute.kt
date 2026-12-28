package org.comseung.mylean.ui.garden

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import org.comseung.mylean.core.model.progress.Restricted
import org.comseung.mylean.core.model.progress.SettingKeys
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.garden.GardenProgress
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.ui.GardenContainer
import org.comseung.mylean.ui.inventory.CardBackSheet
import org.comseung.mylean.core.game.Inventory
import androidx.compose.ui.platform.testTag
import org.comseung.mylean.ui.PlaceholderScreen

/*
 * 정원과 월드 지도의 길목. Android 에 닿는 것(진행 상태 읽기, 동작 줄이기 설정, 상태 표시줄)은
 * 모두 이 파일에 있고, 화면 자체(GardenScreen, WorldMapScreen)는 넘겨받은 값만 그린다.
 */

/**
 * 지금의 진행 상태. 클리어 기록에서 계산한 [GardenContainer.progress](열린 월드, 인벤토리, 「정돈」 슬롯)를
 * 정원이 쓰는 모양으로 옮긴다. 스테이지를 깨면 기록이 바뀌고, 여기서 다시 계산된다.
 */
@Composable
private fun rememberProgress(container: GardenContainer): GardenProgress {
    val progress = container.progress
    return remember(container.worlds, progress) { GardenProgress.of(container.worlds, progress) }
}

@Composable
fun GardenRoute(
    container: GardenContainer,
    onPlay: (StageId) -> Unit,
    onOpenMap: (WorldId) -> Unit,
    onOpenGreenhouse: () -> Unit,
    /** 상태 표시줄의 높이. 하늘은 그 아래까지 그리고, 위쪽 막대만 이만큼 내린다. */
    skyInset: Dp = 0.dp,
) {
    val progress = rememberProgress(container)
    // 지금 보고 있는 나무. 고른 나무는 settings 표에 적어 두고, 앱을 다시 켜도 그 나무가 뜬다.
    var treeId by rememberSaveable { mutableStateOf<String?>(null) }
    val tree = remember(container.worlds, progress, treeId) {
        val known = container.worlds.trees.map { it.id }
        GardenTree.of(container.worlds, progress, treeId?.takeIf { it in known } ?: Tree.NAT)
    }
    // 정원 지도(나무 고르기). 새 나무가 처음 열렸을 때는 한 번 저절로 뜬다. 소거 보스를 깨 둔 채 업데이트한 사람도 그렇다.
    var mapOpen by rememberSaveable { mutableStateOf(false) }
    var freshTrees by rememberSaveable { mutableStateOf(emptyList<String>()) }
    // 표 월드(자연수+)도 나무처럼 처음 열렸을 때 지도가 한 번 뜬다. 본 것은 나무와 같은 곳에 월드 id 로 적는다.
    val openTrees = tree.trees.filter { it.open }.map { it.id } + tree.boards.filter { it.open }.map { it.id }
    LaunchedEffect(container, openTrees) {
        if (treeId == null) treeId = container.store.setting(SettingKeys.GARDEN_TREE) ?: Tree.NAT
        val seen = container.store.setting(SettingKeys.GARDEN_TREES_SEEN)?.split(',')?.filter { it.isNotEmpty() } ?: listOf(Tree.NAT)
        val unseen = openTrees - seen.toSet()
        if (unseen.isNotEmpty()) {
            freshTrees = unseen
            mapOpen = true
            container.store.putSetting(SettingKeys.GARDEN_TREES_SEEN, (seen + unseen).distinct().joinToString(","))
        }
    }
    val hour by rememberGardenHour()
    val seconds = rememberTwinkleSeconds(enabled = !rememberReduceMotion())
    // 판을 깨고 돌아왔을 때 새로 켜진 등불과 새로 열린 월드를 한 번 밝힌다.
    // 앱을 새로 켠 때에도(업데이트 뒤 포함) 그 사이에 열린 월드의 가지는 한 번 자란다. 보여 준 월드는 settings 표에 적는다.
    // 기록은 정원 전체의 것이다. 한 나무를 보여 줄 때는 그 나무의 등불 몫만 바꿔 적고 다른 나무의 것은 둔다.
    val flare = key(tree.tree) {
        rememberLanternFlare(
            tree,
            shown = { container.store.setting(SettingKeys.GARDEN_OPENED)?.split(',')?.filterTo(HashSet()) { it.isNotEmpty() } },
            onShown = { open ->
                val here = tree.lanterns.mapTo(HashSet()) { it.id }
                val others = container.store.setting(SettingKeys.GARDEN_OPENED)?.split(',').orEmpty().filter { it.isNotEmpty() && it !in here }
                // 처음 적을 때: 다른 나무의 열린 월드는 아직 보여 주지 않은 것이라 적지 않는다.
                val text = (others + open).distinct().sorted().joinToString(",")
                if (container.store.setting(SettingKeys.GARDEN_OPENED) != text) container.store.putSetting(SettingKeys.GARDEN_OPENED, text)
            },
        )
    }
    LightIconsOnSky()
    // 게임 소개는 처음 켰을 때 한 번 뜬다. 봤다는 것은 settings 표에 적고, 정원의 단추로 언제든 다시 연다.
    var introOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(container) {
        if (container.store.setting(SettingKeys.GAME_INTRO_SEEN) != "true") introOpen = true
    }
    val restricted = rememberRestrictedToggle(container)
    Box(modifier = Modifier.fillMaxSize()) {
        GardenScreen(
            tree = tree,
            hour = hour,
            seconds = seconds,
            onPlay = { onPlay(it.id) },
            onOpenMap = onOpenMap,
            onOpenGreenhouse = onOpenGreenhouse,
            skyInset = skyInset,
            onOpenIntro = { introOpen = true },
            flare = flare,
            onOpenTrees = { mapOpen = true },
            restricted = restricted.shown,
            onToggleRestricted = restricted.toggle,
            onRestrictedHelp = restricted.openIntro,
        )
        if (mapOpen && !introOpen && tree.trees.size + tree.boards.size > 1) {
            GardenMap(
                trees = tree.trees,
                current = tree.tree,
                sky = Sky.at(hour),
                onPick = { picked ->
                    treeId = picked
                    mapOpen = false
                    freshTrees = emptyList()
                    container.appScope.launch { container.store.putSetting(SettingKeys.GARDEN_TREE, picked) }
                },
                onClose = {
                    mapOpen = false
                    freshTrees = emptyList()
                },
                skyInset = skyInset,
                fresh = freshTrees.toSet(),
                boards = tree.boards,
                onPickBoard = { board ->
                    // 표는 나무가 아니다. 보던 나무는 그대로 두고 표의 화면으로 간다. 뒤로 가면 정원이다.
                    mapOpen = false
                    freshTrees = emptyList()
                    onOpenMap(board)
                },
            )
        }
        if (restricted.introOpen && !introOpen) RestrictedIntroDialog(onDismiss = restricted.closeIntro)
        if (introOpen) {
            GameIntro(onDone = {
                introOpen = false
                container.appScope.launch { container.store.putSetting(SettingKeys.GAME_INTRO_SEEN, "true") }
            })
        }
    }
}

@Composable
fun WorldMapRoute(
    container: GardenContainer,
    worldId: WorldId?,
    onBack: () -> Unit,
    onPlay: (StageId) -> Unit,
    skyInset: Dp = 0.dp,
) {
    val progress = rememberProgress(container)
    // 제한 모드가 켜져 있으면 시트가 기준 수와 제한 기록을 적고, 풀던 수도 제한 모드의 것을 본다.
    val restrictedOn = container.restrictedOn
    val map = remember(container.worlds, progress, worldId, restrictedOn) {
        worldId?.let { WorldMap.of(container.worlds, progress, it, restrictedMode = restrictedOn) }
    }
    if (map == null) {
        PlaceholderScreen(stringResource(Res.string.route_world_missing), stringResource(Res.string.route_world_missing_body, worldId.orEmpty()))
        return
    }
    val hour by rememberGardenHour()
    val seconds = rememberTwinkleSeconds(enabled = !rememberReduceMotion())
    LightIconsOnSky()
    val scope = rememberCoroutineScope()
    val drafts = container.saved.drafts
    val resumable = remember(drafts, restrictedOn) {
        drafts.filter { it.lines.isNotEmpty() }.mapNotNull { if (restrictedOn) Restricted.stageOf(it.stageId) else it.stageId }.toSet()
    }
    val restricted = rememberRestrictedToggle(container)
    val restart: (org.comseung.mylean.core.model.Stage) -> Unit = { stage ->
        // 풀던 수를 먼저 지우고 연다. 증명 화면은 저장된 수가 없으니 처음 상태로 열린다.
        scope.launch {
            container.store.clearDraft(if (restrictedOn) Restricted.key(stage.id) else stage.id)
            container.store.putSetting(SettingKeys.REPLAY_IN_FLIGHT, "")
            onPlay(stage.id)
        }
    }
    // 내 증명: 깬 판의 시트에서 그 판의 증명을 카드 뒷면과 같은 시트로 연다(인벤토리에서만 보이던 것).
    val records = container.progress
    val proofs = remember(records, map.id) {
        map.lanterns.map { it.stage.id }.filterTo(HashSet()) { records.recordOf(it) != null || records.restricted[it]?.script?.isNotEmpty() == true }
    }
    var proofOf by rememberSaveable(map.id) { mutableStateOf<String?>(null) }
    val showProof: (org.comseung.mylean.core.model.Stage) -> Unit = { proofOf = it.id }
    val proofSheet: @Composable () -> Unit = {
        val back = remember(proofOf, container.worlds, records, restrictedOn) {
            map.lantern(proofOf)?.stage?.let { Inventory.stageBack(it, container.worlds, records, restrictedMode = restrictedOn) }
        }
        if (back != null) CardBackSheet(back = back, onClose = { proofOf = null }, modifier = Modifier.testTag("map:proof:sheet"))
    }
    if (map.board) {
        // 표 월드(자연수+): 덩굴 길 대신 판의 표를 그린다.
        val summary = remember(container.worlds, progress, map.id) { GardenTree.boards(container.worlds, progress).firstOrNull { it.id == map.id } }
        BoardScreen(
            map = map,
            worlds = container.worlds,
            hour = hour,
            onBack = onBack,
            onPlay = { onPlay(it.id) },
            skyInset = skyInset,
            resumable = resumable,
            onRestart = restart,
            restricted = restricted.shown,
            onToggleRestricted = restricted.toggle,
            onRestrictedHelp = restricted.openIntro,
            lockedNote = summary?.takeIf { !it.open }?.let {
                stringResource(Res.string.board_locked_note, it.gatesDone, it.gates, it.worldsLeft.joinToString(org.comseung.mylean.core.model.text.GameText["tree.list_separator"]))
            },
            proofs = proofs,
            onShowProof = showProof,
        )
        proofSheet()
        if (restricted.introOpen) RestrictedIntroDialog(onDismiss = restricted.closeIntro)
        return
    }
    WorldMapScreen(
        map = map,
        worlds = container.worlds,
        hour = hour,
        seconds = seconds,
        onBack = onBack,
        onPlay = { onPlay(it.id) },
        skyInset = skyInset,
        resumable = resumable,
        onRestart = restart,
        restricted = restricted.shown,
        onToggleRestricted = restricted.toggle,
        proofs = proofs,
        onShowProof = showProof,
        onRestrictedHelp = restricted.openIntro,
    )
    proofSheet()
    if (restricted.introOpen) RestrictedIntroDialog(onDismiss = restricted.closeIntro)
}

/** 제한 모드의 스위치가 화면에 주는 것. [shown] 이 null 이면 스위치를 보이지 않는다(덧셈 보스 전). */
internal class RestrictedToggle(
    val shown: Boolean?,
    val toggle: (Boolean) -> Unit,
    val introOpen: Boolean,
    val closeIntro: () -> Unit,
    /** 스위치 옆의 `?`: 설명을 다시 띄운다. */
    val openIntro: () -> Unit,
)

/**
 * 제한 모드의 스위치(`docs/RESTRICTED-MODE-DESIGN.md`). 값은 settings 표에 두어 앱을 다시 켜도 남는다.
 * 처음 켤 때 한 번 설명을 띄운다. 그 뒤로는 스위치 옆의 `?` 로 다시 본다. 정원과 월드 지도가 같은 것을 쓴다.
 */
@Composable
internal fun rememberRestrictedToggle(container: GardenContainer): RestrictedToggle {
    var introOpen by rememberSaveable { mutableStateOf(false) }
    val available = container.progress.restrictedAvailable
    val on = container.saved.restricted
    val seen = container.saved.restrictedIntroSeen
    return RestrictedToggle(
        shown = if (available) on else null,
        toggle = { value ->
            container.setRestricted(value)
            if (value && !seen) introOpen = true
        },
        introOpen = introOpen,
        closeIntro = {
            introOpen = false
            container.setRestrictedIntroSeen()
        },
        openIntro = { introOpen = true },
    )
}
