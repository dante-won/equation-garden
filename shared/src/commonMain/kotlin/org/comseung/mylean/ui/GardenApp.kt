package org.comseung.mylean.ui

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRail
import androidx.savedstate.read
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItemDefaults
import org.jetbrains.compose.resources.painterResource
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.core.ui.ThemeChoice
import org.comseung.mylean.ui.garden.SystemBarIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import org.comseung.mylean.ui.garden.MOTION_MS
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavBackStackEntry
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.State
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import org.comseung.mylean.platform.LocalPlatformContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.runtime.CompositionLocalProvider
import org.comseung.mylean.ui.proof.LocalMathView
import org.comseung.mylean.ui.proof.MathView
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import org.comseung.mylean.res.*
import org.comseung.mylean.audio.GardenAudio
import org.comseung.mylean.audio.MusicChoice
import org.comseung.mylean.audio.Scene
import org.comseung.mylean.core.model.StageKind
import androidx.compose.runtime.LaunchedEffect
import org.comseung.mylean.ui.dev.DevMenuScreen
import org.comseung.mylean.ui.dev.SampleInventoryScreen
import org.comseung.mylean.ui.inventory.InventoryScreen
import org.comseung.mylean.ui.dev.LeanCheckScreen
import org.comseung.mylean.ui.dev.ScriptedEngineScreen
import org.comseung.mylean.ui.garden.GardenDemoScreen
import org.comseung.mylean.ui.garden.GardenRoute
import org.comseung.mylean.ui.garden.WorldMapRoute
import org.comseung.mylean.ui.garden.rememberReduceMotion
import org.comseung.mylean.ui.proof.GreenhouseProofRoute
import org.comseung.mylean.ui.proof.ProofRoute
import org.comseung.mylean.ui.greenhouse.GreenhouseScreen

/**
 * 아래 탭. 온실 탭은 온실이 열린 뒤에만 탭 줄에 나온다([Tab.shown]). 그 전에 나무의 온실을 누르면 언제 열리는지 알려 주는 화면으로 간다.
 * 설정 탭에는 소리와 수식 표기 설정, 그 아래에 앱 정보(버전과 라이선스)가 있다. 1.12 까지는 "정보" 탭이었다.
 */
private enum class Tab(val route: String, val label: StringResource, val icon: DrawableResource) {
    GARDEN("garden", Res.string.tab_garden, Res.drawable.ic_tab_garden),
    INVENTORY("inventory", Res.string.tab_inventory, Res.drawable.ic_tab_cards),
    GREENHOUSE("greenhouse", Res.string.tab_greenhouse, Res.drawable.ic_tab_greenhouse),
    SETTINGS("settings", Res.string.tab_settings, Res.drawable.ic_tab_settings),
    ;

    companion object {
        fun shown(greenhouse: Boolean) = if (greenhouse) entries else listOf(GARDEN, INVENTORY, SETTINGS)
    }
}

/** 이동 경로의 인자(`stageId` 같은 것). 없으면 null. */
private fun NavBackStackEntry.argument(key: String): String? =
    arguments?.read { if (contains(key)) getStringOrNull(key) else null }

private object Routes {
    const val SETTINGS_HOME = "settings/home"
    const val DEV = "settings/dev"
    const val DEV_LEAN_CHECK = "settings/dev/lean-check"
    const val DEV_SCRIPTED_ENGINE = "settings/dev/scripted-engine"
    const val DEV_GARDEN_DEMO = "settings/dev/garden-demo"
    const val DEV_SAMPLE_INVENTORY = "settings/dev/sample-inventory"
    const val DEV_SAMPLE_PROOF = "settings/dev/sample-proof/{stageId}"
    fun sampleProof(stageId: String) = "settings/dev/sample-proof/$stageId"
    const val PROOF = "proof/{stageId}"
    fun proof(stageId: String) = "proof/$stageId"
    const val GREENHOUSE_PROOF = "greenhouse-proof/{theoremId}"
    fun greenhouseProof(theoremId: Long) = "greenhouse-proof/$theoremId"
    const val WORLD_MAP = "garden/world/{worldId}"
    fun worldMap(worldId: String) = "garden/world/$worldId"

    /** 화면을 다 쓰는 곳. 아래 탭을 숨긴다. */
    val FULL_SCREEN = setOf(PROOF, GREENHOUSE_PROOF, WORLD_MAP, DEV_SAMPLE_PROOF)

    /** 증명 화면. 퍼즐 곡을 튼다. */
    val PROOFS = setOf(PROOF, GREENHOUSE_PROOF, DEV_SAMPLE_PROOF)
}

@Composable
fun GardenApp() {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    // 콘텐츠와 엔진은 앱이 떠 있는 동안 하나만 둔다.
    val context = LocalPlatformContext.current
    val content by produceState<ContentStatus>(ContentStatus.Loading) {
        value = loadContent(context)
    }

    // 배경음악은 화면을 따라간다: 증명 화면에서는 퍼즐 곡을(보스 판이면 보스 곡을) 돌려 틀고, 나머지 화면에서는 정원 곡을 튼다.
    // 콘텐츠를 읽는 동안(로딩 화면)에는 틀지 않는다. 소리 설정은 진행 기록과 같은 곳에 저장되어 있다.
    val audio = remember { GardenAudio.get(context) }
    val loadedContainer = (content as? ContentStatus.Loaded)?.container
    val musicOn = loadedContainer?.saved?.musicOn
    val soundOn = loadedContainer?.saved?.soundOn
    val musicChoice = loadedContainer?.saved?.musicChoice
    val route = destination?.route
    val proofStageId = if (route == Routes.PROOF || route == Routes.DEV_SAMPLE_PROOF) backStackEntry?.argument("stageId") else null
    val boss = remember(loadedContainer, proofStageId) {
        proofStageId != null && loadedContainer?.worlds?.stages?.any { it.id == proofStageId && it.kind == StageKind.BOSS } == true
    }
    // 콘텐츠를 읽는 동안과 첫 화면이 정해지기 전(route 가 null)에는 소리 쪽을 건드리지 않는다. 앱을 처음 켤 때는 화면이 아직
    // 없어서(null) 아무것도 나오지 않는다. 화면을 돌리면 Activity 가 다시 만들어져 이 둘을 잠깐 다시 거치는데, 그때 화면을
    // 비웠다가(null) 다시 알리면 틀던 증명 곡을 내리고 다음 곡으로 넘어가 버린다. 그대로 두면 틀던 곡이 멈춘 자리에서 이어진다.
    LaunchedEffect(audio, loadedContainer == null, musicOn, soundOn, musicChoice, route, boss) {
        if (musicOn != null && soundOn != null && route != null) {
            audio.soundOn = soundOn
            audio.musicOn = musicOn
            audio.choice = MusicChoice.of(musicChoice)
            audio.setScene(
                when {
                    boss -> Scene.BOSS
                    route in Routes.PROOFS -> Scene.PUZZLE
                    else -> Scene.GARDEN
                },
            )
        }
    }

    // 화면 테마: 저장된 선택을 [GardenTheme] 이 보는 곳에 넣는다. 콘텐츠를 읽기 전(로딩 화면)에는 기기의 다크 모드를 따른다.
    val theme = loadedContainer?.saved?.theme
    LaunchedEffect(loadedContainer == null, theme) {
        if (loadedContainer != null) ThemeChoice.current = ThemeChoice.of(theme)
    }
    // 상태 표시줄의 아이콘은 바탕과 반대로: 어두운 테마에서는 밝게. 하늘이 보이는 화면은 테마와 상관없이 밝다([LightIconsOnSky]).
    SystemBarIcons(darkTheme = GardenPalette.isDark)

    // 콘텐츠를 읽는 동안에는 로딩 화면이 창 전체를 덮는다. Scaffold 안에 두면 아래 시스템 막대 뒤(와 정원이 아닌 화면에서는
    // 상태 표시줄 뒤)에 밝은 바탕이 띠로 남고, 그림이 시스템 스플래시의 그림과 다른 자리에 온다.
    // 식을 어떤 표기로 적을지는 증명 화면 밖(인벤토리의 카드, 지도 미리보기)에서도 같다. 전환 단추는 칠판, 인벤토리, 설정 탭의
    // 세 곳에 있고 모두 이 값 하나를 바꾼다. 칠판의 것은 [ProofRoute] 가 따로 내려 준다.
    val mathPretty = loadedContainer?.saved?.mathPretty == true
    val mathView = remember(loadedContainer, mathPretty) {
        MathView(pretty = mathPretty, onToggle = loadedContainer?.let { c -> { c.setMathPretty(!mathPretty) } })
    }
    Box {
    // 큰 화면에서는 화면 전체를 키운다. 로딩 화면은 시스템 스플래시와 그림 자리를 맞춰 두었으므로 키우지 않는다.
    ScaledToWindow {
    CompositionLocalProvider(LocalMathView provides mathView) {
    // 탭: 보통은 아래의 줄, 낮고 넓은 창(눕힌 폰)에서는 왼쪽에 세운 줄. 아래에 두면 창 높이의 1/4 을 쓴다.
    val tabRail = isLowWideWindow()
    val tabsShown = destination?.route !in Routes.FULL_SCREEN && content !is ContentStatus.Loading
    val tabs = Tab.shown(loadedContainer?.progress?.greenhouseOpen == true)
    val tabSelected: (Tab) -> Boolean = { tab -> destination?.hierarchy?.any { it.route == tab.route } == true }
    val tabClick: (Tab) -> Unit = { tab ->
        nav.navigate(tab.route) {
            // 탭을 오가도 뒤로 가기가 쌓이지 않게 하고, 탭마다 보던 화면을 기억한다.
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val tabIcon: @Composable (Tab) -> Unit = { tab ->
        // 「정돈」을 얻고 아직 열어 보지 않았으면 인벤토리 탭에 점을 찍는다.
        // 온실이 열리고 아직 들어가 보지 않았을 때도 그 탭에 찍는다.
        val dot = when (tab) {
            Tab.INVENTORY -> loadedContainer?.tidyNew == true
            Tab.GREENHOUSE -> loadedContainer?.greenhouseNew == true
            else -> false
        }
        if (dot) {
            BadgedBox(badge = { Badge(containerColor = GardenPalette.Sun, modifier = Modifier.testTag("tab-${tab.route}-dot")) }) {
                Icon(painterResource(tab.icon), contentDescription = null)
            }
        } else {
            Icon(painterResource(tab.icon), contentDescription = null)
        }
    }
    Scaffold(
        bottomBar = {
            // 증명 화면은 화면을 다 쓰고, 아래에는 입력줄이 온다. 월드 지도도 아래에 미리보기 시트가 온다.
            // 콘텐츠를 읽는 동안에는 로딩 화면이 화면을 다 쓴다.
            // 탭 줄은 화면 전환과 같은 길이로 스며들고 빠진다. 빠지는 동안에도 제 자리를 차지하고 있어서,
            // 나가는 화면(정원)이 그 사이에 탭 줄만큼 커졌다가 사라지지 않는다.
            AnimatedVisibility(
                visible = tabsShown && !tabRail,
                enter = fadeIn(tween(MOTION_MS)),
                exit = fadeOut(tween(MOTION_MS)),
            ) {
            // 탭 줄은 아이콘과 같은 남보라 밤 색이다. 고른 탭만 민트로 밝히고 알약 모양으로 받친다.
            NavigationBar(containerColor = GardenPalette.Night, tonalElevation = 0.dp) {
                for (tab in tabs) {
                    NavigationBarItem(
                        selected = tabSelected(tab),
                        onClick = { tabClick(tab) },
                        icon = { tabIcon(tab) },
                        label = { Text(stringResource(tab.label)) },
                        modifier = Modifier.testTag("tab-${tab.route}"),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GardenPalette.Mint,
                            selectedTextColor = Color.White,
                            indicatorColor = GardenPalette.NightChip,
                            unselectedIconColor = GardenPalette.OnNightMute,
                            unselectedTextColor = GardenPalette.OnNightMute,
                        ),
                    )
                }
            }
            }
        },
    ) { innerPadding ->
        val direction = LocalLayoutDirection.current
        val sides = PaddingValues(
            // 왼쪽에 세운 탭 줄은 왼쪽 가장자리(카메라 구멍)를 스스로 비킨다.
            start = if (tabRail && tabsShown) 0.dp else innerPadding.calculateStartPadding(direction),
            end = innerPadding.calculateEndPadding(direction),
        )
        // 아래 여백은 화면마다 따로 준다. 탭이 있는 화면은 탭 줄 위에서 끝나고, 화면을 다 쓰는 곳은 아래 시스템 막대만 비킨다.
        // NavHost 전체에 주면 탭 줄이 생기고 없어질 때 나가는 화면까지 함께 줄었다 커진다
        // (증명에서 정원으로 돌아올 때 칠판이 눌렸다가 사라졌고, 정원에서 나갈 때는 나무가 커졌다가 사라졌다).
        val bottom = Bottoms(
            tabs = remember(innerPadding) { BottomOf(innerPadding) },
            full = WindowInsets.systemBars.only(WindowInsetsSides.Bottom),
            behind = MaterialTheme.colorScheme.background,
        )
        // 그래프는 한 번만 만들어지므로, 화면을 돌려 여백이 바뀌어도 따라가게 상태로 넘긴다.
        val top = rememberUpdatedState(innerPadding.calculateTopPadding())
        // 화면 전환은 짧게 스며든다(기본값 700ms 는 판을 넘길 때마다 굼떠 보였다). 동작 줄이기를 켰으면 바로 바뀐다.
        // 한 번에 한 화면만 옅어진다. 앞으로 갈 때는 새 화면이 옛 화면 위에서 짙어지고(옛 화면은 그동안 그대로 있다),
        // 뒤로 갈 때는 위에 있던 화면이 옅어지며 아래의 화면이 드러난다. 둘을 함께 옅게 하면 중간에 뒤의 밝은 바탕이 비쳐
        // 화면이 허옇게 떴다. 그래서 화면마다 바탕을 빈틈없이 칠해 둔다([screen]).
        val reduceMotion = rememberReduceMotion()
        Row(modifier = Modifier.fillMaxSize()) {
        // 세운 탭 줄도 아래의 줄처럼 스며들고 빠지며, 빠지는 동안 제 자리를 차지한다.
        AnimatedVisibility(
            visible = tabsShown && tabRail,
            enter = fadeIn(tween(MOTION_MS)),
            exit = fadeOut(tween(MOTION_MS)),
        ) {
            NavigationRail(containerColor = GardenPalette.Night, modifier = Modifier.fillMaxHeight()) {
                Spacer(Modifier.weight(1f))
                for (tab in tabs) {
                    NavigationRailItem(
                        selected = tabSelected(tab),
                        onClick = { tabClick(tab) },
                        icon = { tabIcon(tab) },
                        label = { Text(stringResource(tab.label)) },
                        modifier = Modifier.testTag("tab-${tab.route}"),
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = GardenPalette.Mint,
                            selectedTextColor = Color.White,
                            indicatorColor = GardenPalette.NightChip,
                            unselectedIconColor = GardenPalette.OnNightMute,
                            unselectedTextColor = GardenPalette.OnNightMute,
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
        NavHost(
            navController = nav,
            startDestination = Tab.GARDEN.route,
            enterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(tween(MOTION_MS)) },
            exitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(snap(delayMillis = MOTION_MS)) },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(tween(MOTION_MS)) },
            // 옆 여백만 여기서 준다. 위 여백(상태 표시줄)은 화면마다 다르다: 정원과 월드 지도는
            // 하늘을 화면 맨 위까지 그리고, 나머지 화면은 padded 가 상태 표시줄만큼 내려 준다. 아래 여백도 화면마다 다르다(위의 bottom).
            // 정원의 언덕은 끌면 제 자리 밖에도 그려진다. 옆에 세운 탭 줄을 덮지 않게 자른다.
            modifier = Modifier.weight(1f).clipToBounds().padding(sides).consumeWindowInsets(sides),
        ) {
            composable(Tab.GARDEN.route) {
                Box(Modifier.screen(bottom, tabs = true)) {
                val container = (content as? ContentStatus.Loaded)?.container
                if (container == null) {
                    Box(Modifier.padding(top = top.value)) { NoContent(content) }
                } else {
                    GardenRoute(
                        container = container,
                        onPlay = { nav.navigate(Routes.proof(it)) },
                        onOpenMap = { nav.navigate(Routes.worldMap(it)) },
                        onOpenGreenhouse = {
                            nav.navigate(Tab.GREENHOUSE.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        skyInset = top.value,
                    )
                }
                }
            }
            composable(Routes.WORLD_MAP) { entry ->
                Box(Modifier.screen(bottom, tabs = false)) {
                val container = (content as? ContentStatus.Loaded)?.container
                if (container == null) {
                    Box(Modifier.padding(top = top.value)) { NoContent(content) }
                } else {
                    WorldMapRoute(
                        container = container,
                        worldId = entry.argument("worldId"),
                        onBack = { nav.popBackStack() },
                        onPlay = { nav.navigate(Routes.proof(it)) },
                        skyInset = top.value,
                    )
                }
                }
            }
            padded(Routes.PROOF, top, bottom) { entry ->
                val container = (content as? ContentStatus.Loaded)?.container
                if (container == null) {
                    NoContent(content)
                } else {
                    ProofRoute(
                        container = container,
                        stageId = entry.argument("stageId"),
                        onBack = { nav.popBackStack() },
                        // "정원으로"는 단추 이름대로 정원까지 간다. 지도나 인벤토리에서 시작한 판이면 뒤로 가기와 닿는 곳이 다르다.
                        onGarden = { nav.popBackStack(Tab.GARDEN.route, inclusive = false) },
                        // 다음 스테이지는 지금 화면을 갈아 끼운다. 뒤로 가면 정원이다.
                        onNext = { next ->
                            nav.navigate(Routes.proof(next.id)) { popUpTo(Routes.PROOF) { inclusive = true } }
                        },
                        // "도전 판 보기"는 정원을 거쳐 그 월드의 지도로 간다. 지도에서 뒤로 가면 정원이다.
                        onChallenges = { worldId ->
                            nav.navigate(Routes.worldMap(worldId)) { popUpTo(Tab.GARDEN.route) }
                        },
                        askReview = true,
                    )
                }
            }
            padded(Tab.INVENTORY.route, top, bottom) {
                val container = (content as? ContentStatus.Loaded)?.container
                if (container == null) {
                    NoContent(content)
                } else {
                    InventoryScreen(
                        worlds = container.worlds,
                        progress = container.progress,
                        customTheorems = container.saved.customTheorems,
                        onReplay = { nav.navigate(Routes.proof(it)) },
                        loadout = container.saved.loadout,
                        onSetLoadout = container::setLoadout,
                        tidyNew = container.tidyNew,
                        onTidySeen = container::setTidySeen,
                    )
                }
            }
            padded(Tab.GREENHOUSE.route, top, bottom) {
                val container = (content as? ContentStatus.Loaded)?.container
                if (container == null) {
                    NoContent(content)
                } else {
                    GreenhouseScreen(container = container, onProve = { nav.navigate(Routes.greenhouseProof(it)) })
                }
            }
            padded(Routes.GREENHOUSE_PROOF, top, bottom) { entry ->
                val container = (content as? ContentStatus.Loaded)?.container
                if (container == null) {
                    NoContent(content)
                } else {
                    GreenhouseProofRoute(
                        container = container,
                        theoremId = entry.argument("theoremId")?.toLongOrNull(),
                        onBack = { nav.popBackStack() },
                    )
                }
            }
            navigation(startDestination = Routes.SETTINGS_HOME, route = Tab.SETTINGS.route) {
                padded(Routes.SETTINGS_HOME, top, bottom) {
                    val container = (content as? ContentStatus.Loaded)?.container
                    AboutScreen(
                        onOpenDevMenu = { nav.navigate(Routes.DEV) },
                        sound = container?.let {
                            SoundSettings(
                                musicOn = it.saved.musicOn,
                                soundOn = it.saved.soundOn,
                                choice = MusicChoice.of(it.saved.musicChoice),
                                onMusic = it::setMusicOn,
                                onSound = it::setSoundOn,
                                onChoice = { choice -> it.setMusicChoice(choice.key) },
                                onPreview = audio::preview,
                            )
                        },
                        math = container?.let { MathSetting(it.saved.mathPretty, it::setMathPretty) },
                        tacticNotes = container?.let { TacticNotesSetting(it.tacticNotesShown, it::setTacticNotes) },
                        theme = container?.let { ThemeSetting(ThemeChoice.of(it.saved.theme)) { choice -> it.setTheme(choice.key) } },
                    )
                }
                padded(Routes.DEV, top, bottom) {
                    DevMenuScreen(
                        container = (content as? ContentStatus.Loaded)?.container,
                        onOpenLeanCheck = { nav.navigate(Routes.DEV_LEAN_CHECK) },
                        onOpenScriptedEngine = { nav.navigate(Routes.DEV_SCRIPTED_ENGINE) },
                        onOpenGardenDemo = { nav.navigate(Routes.DEV_GARDEN_DEMO) },
                        onOpenSampleInventory = { nav.navigate(Routes.DEV_SAMPLE_INVENTORY) },
                    )
                }
                padded(Routes.DEV_GARDEN_DEMO, top, bottom) { GardenDemoScreen(systemReduceMotion = rememberReduceMotion()) }
                padded(Routes.DEV_SAMPLE_INVENTORY, top, bottom) {
                    SampleInventoryScreen(onOpenStage = { nav.navigate(Routes.sampleProof(it)) })
                }
                padded(Routes.DEV_SAMPLE_PROOF, top, bottom) { entry ->
                    val sample by produceState<GardenContainer?>(null) { value = sampleContainer() }
                    sample?.let { container ->
                        ProofRoute(
                            container = container,
                            stageId = entry.argument("stageId"),
                            onBack = { nav.popBackStack() },
                            onNext = { nav.popBackStack() },
                        )
                    }
                }
                padded(Routes.DEV_LEAN_CHECK, top, bottom) { LeanCheckScreen() }
                padded(Routes.DEV_SCRIPTED_ENGINE, top, bottom) { ScriptedEngineScreen() }
            }
        }
        }
    }
    }
    }
    // 다 읽으면 로딩 화면이 옅어지며 정원이 드러난다.
    AnimatedVisibility(
        visible = content is ContentStatus.Loading,
        enter = EnterTransition.None,
        exit = fadeOut(tween(MOTION_MS)),
    ) {
        LoadingScreen()
    }
    }
}

/**
 * 콘텐츠가 없을 때 화면의 자리. 읽는 동안에는 [LoadingScreen] 이 창 전체를 덮으므로 아무것도 그리지 않고,
 * 읽지 못했으면 까닭을 적는다.
 */
@Composable
private fun NoContent(content: ContentStatus) {
    if (content !is ContentStatus.Loading) GardenHomeScreen(content, onOpenStage = {})
}

/**
 * 상태 표시줄 아래에서 시작하는 보통 화면. 정원과 월드 지도만 이것을 쓰지 않고 하늘을 화면 맨 위까지 그린다.
 */
private fun NavGraphBuilder.padded(
    route: String,
    top: State<Dp>,
    bottom: Bottoms,
    content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable(route) { entry ->
        Box(
            Modifier
                .screen(bottom, tabs = route !in Routes.FULL_SCREEN)
                .padding(top = top.value)
                .consumeWindowInsets(PaddingValues(top = top.value)),
        ) { content(entry) }
    }
}

/** 화면 아래를 얼마나 비울지 정하는 데 쓰는 값들. [GardenApp] 이 한 번 만들어 화면마다 넘긴다. */
private class Bottoms(
    /** 탭 줄의 높이(아래 시스템 막대까지 든 값). 탭이 있는 화면이 비운다. */
    val tabs: PaddingValues,
    /** 아래 시스템 막대. 화면을 다 쓰는 곳이 비운다. */
    val full: WindowInsets,
    /** 화면 뒤의 바탕색. Scaffold 의 바탕과 같다. */
    val behind: Color,
)

/**
 * 화면 하나의 자리. 창 전체에 바탕을 칠하고(상태 표시줄 뒤와 아래 막대 뒤까지) 아래를 비운다.
 * 바탕을 빈틈없이 칠해야 화면이 바뀌는 동안 비운 자리로 앞 화면이 비치다가 끝에 툭 바뀌는 일이 없다.
 */
private fun Modifier.screen(bottom: Bottoms, tabs: Boolean): Modifier = this
    .fillMaxSize()
    .background(bottom.behind)
    .then(
        if (tabs) Modifier.padding(bottom.tabs).consumeWindowInsets(bottom.tabs)
        else Modifier.windowInsetsPadding(bottom.full),
    )

/**
 * Scaffold 가 준 여백 가운데 아래쪽만. 값을 배치할 때 읽는다. Scaffold 는 탭 줄을 재면서 이 값을 고치는데,
 * 구성할 때 읽어 두면 한 프레임 늦게 따라가서 탭 줄이 생기는 프레임에 화면이 탭 줄 밑으로 깔린다.
 */
private class BottomOf(private val inner: PaddingValues) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateTopPadding(): Dp = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateBottomPadding(): Dp = inner.calculateBottomPadding()
}
