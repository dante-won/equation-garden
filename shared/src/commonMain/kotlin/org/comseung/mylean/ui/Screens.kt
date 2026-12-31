package org.comseung.mylean.ui

import org.comseung.mylean.platform.isDebuggable
import org.comseung.mylean.platform.appVersionName
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.comseung.mylean.AppLanguage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import org.comseung.mylean.platform.LocalPlatformContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.ui.ThemeChoice
import org.comseung.mylean.ui.garden.LightIconsOnSky
import org.comseung.mylean.audio.MusicChoice
import org.comseung.mylean.audio.Track
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import org.comseung.mylean.core.model.stageNumber
import org.comseung.mylean.core.model.StageId

/** 아직 만들지 않은 탭의 자리. */
@Composable
fun PlaceholderScreen(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * 정원 탭. 월드 트리는 9단계에서 그리고, 지금은 앱에 들어 있는 스테이지를 목록으로 보여 준다.
 * 잠금과 진행 저장은 8단계에서 붙이므로 모든 스테이지가 열려 있다.
 */
@Composable
fun GardenHomeScreen(content: ContentStatus, onOpenStage: (StageId) -> Unit) {
    val body = when (content) {
        ContentStatus.Loading -> stringResource(Res.string.content_loading)
        ContentStatus.Missing -> stringResource(Res.string.content_missing)
        is ContentStatus.Broken -> stringResource(Res.string.content_broken, content.reason)
        is ContentStatus.Loaded -> content.container.worlds.let { w ->
            "월드 ${w.worlds.size}개, 스테이지 ${w.stages.size}판, 카드 ${w.cards.size}장 " +
                "(콘텐츠 ${w.contentVersion}). 월드 트리는 9단계에서 만듭니다."
        }
    }
    val container = (content as? ContentStatus.Loaded)?.container
    if (container == null) {
        PlaceholderScreen(stringResource(Res.string.app_name), body)
        return
    }
    val stages = container.worlds.stages.associateBy { it.id }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.headlineMedium)
                Text(body, style = MaterialTheme.typography.bodyLarge)
            }
        }
        for (world in container.worlds.worlds) {
            item(key = "world-${world.id}") {
                Text(
                    "${world.name} 월드",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp),
                )
            }
            items(world.stages.mapNotNull { stages[it] }, key = { it.id }) { stage ->
                val earned = container.stars[stage.id] ?: 0
                ListItem(
                    headlineContent = { Text("${container.worlds.stageNumber(stage.id)} · ${stage.name}") },
                    supportingContent = { Text("${stage.goal.target}  ·  ${stage.par}수로 풀 수 있음") },
                    trailingContent = { if (earned > 0) Text("★".repeat(earned), style = MaterialTheme.typography.titleMedium) },
                    modifier = Modifier.clickable { onOpenStage(stage.id) },
                )
                HorizontalDivider()
            }
        }
    }
}

/**
 * 콘텐츠를 읽는 동안의 화면. 스플래시처럼 남보라 바탕에 아이콘 그림(잎 = 잎)과 앱 이름만 둔다.
 * 창 바탕과 시스템 스플래시도 같은 색이라(themes.xml) 앱을 누른 순간부터 정원이 뜰 때까지 끊기지 않는다.
 *
 * 창 전체(상태 표시줄과 아래 시스템 막대 뒤까지)를 덮는 자리에 둔다([GardenApp]). 그림은 시스템 스플래시가 그리는
 * 자리와 크기(창 한가운데, 288dp)에 맞춰서, 스플래시가 걷힐 때 그림은 그대로 있고 그 아래에 글만 나타난다.
 * 시스템 스플래시가 아이콘의 바탕 원 없이 앞 그림만 그리게 하는 것은 values-v31/themes.xml 에서 정한다.
 */
@Composable
fun LoadingScreen() {
    // 바탕이 남보라 밤이라 상태 표시줄의 아이콘은 테마와 상관없이 밝은 색이다(정원의 하늘과 같다).
    LightIconsOnSky()
    Box(modifier = Modifier.fillMaxSize().background(GardenPalette.Night).testTag("loading")) {
        Image(
            painterResource(Res.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center).size(SplashIconSize),
        )
        Column(
            // 글은 그림 아래에 둔다. 가운데 맞춤 Column 에 함께 넣으면 그림이 글의 높이만큼 위로 밀린다.
            modifier = Modifier.align(Alignment.TopCenter).layout { measurable, constraints ->
                val text = measurable.measure(constraints.copy(minHeight = 0))
                layout(text.width, constraints.maxHeight) { text.place(0, constraints.maxHeight / 2 + LanternToTitle.roundToPx()) }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(Res.string.app_name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            Text(
                stringResource(Res.string.content_loading),
                color = GardenPalette.OnNightMute,
                fontSize = GardenDimens.MinText,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** 시스템 스플래시(Android 12 부터)가 바탕 없는 그림을 그리는 크기. 보이는 것은 가운데 192dp 원 안이다. */
private val SplashIconSize = 288.dp

/** 창 한가운데에서 앱 이름의 위 끝까지. 288dp 로 그린 그림(잎 = 잎)의 등호는 가운데에서 24dp 아래까지 온다. */
private val LanternToTitle = 56.dp

/** 개인정보처리방침. Play Console 에 적은 주소와 같아야 한다. */
private const val PrivacyPolicyUrl = "https://sites.google.com/view/equation-garden-privacy-policy"

/** 공개 저장소의 첫 화면. 설정의 "소스 코드" 줄이 연다. */
private const val SourceCodeUrl = "https://github.com/dante-won/equation-garden"

/** 확인 창에 보일 주소의 이름("github.com"): 어디로 나가는지 알 수 있을 만큼만 적는다. */
private fun hostOf(url: String): String = url.substringAfter("://").substringBefore('/')

/** 설정 탭의 소리 설정: 지금 값과 바꾸는 길. */
class SoundSettings(
    val musicOn: Boolean,
    val soundOn: Boolean,
    val choice: MusicChoice,
    val onMusic: (Boolean) -> Unit,
    val onSound: (Boolean) -> Unit,
    val onChoice: (MusicChoice) -> Unit,
    /** 곡 고르는 창에서 미리 들어 볼 곡. null 이면 미리 듣기를 끝낸다. */
    val onPreview: (Track?) -> Unit = {},
)

/** 설정 탭의 화면 테마 설정. */
class ThemeSetting(
    val choice: ThemeChoice,
    val onChoice: (ThemeChoice) -> Unit,
)

/** 설정 탭의 수식 표기 설정. 칠판과 인벤토리의 `x²` 단추와 같은 값이다. */
class MathSetting(
    val pretty: Boolean,
    val onPretty: (Boolean) -> Unit,
)

/** 설정 탭의 택틱 풀이 보기. [shown] 은 지금 보이는지(저절로 둔 때는 진행에 따른 값)다. */
class TacticNotesSetting(
    val shown: Boolean,
    val onChange: (Boolean) -> Unit,
)

/**
 * "설정" 탭: 위에는 고를 것(소리, 수식 표기)을, 아래에는 앱 정보(이름과 버전, 한 줄 소개, 개인정보처리방침, 소스 코드, 오픈소스 라이선스)를 둔다.
 * 1.12 까지는 "정보" 탭이었고 소리 설정이 앱 정보 아래에 있었다. 수식 표기 전환이 칠판 밖에도 있어야 해서(SeungJu 건의)
 * 고를 것이 둘이 되었고, 이름도 "설정"으로 바꿨다.
 * 개발자 메뉴는 디버그 빌드에서만 보인다. 콘텐츠를 읽지 못했으면 [sound] 와 [math] 가 없고 고를 것도 보이지 않는다.
 */
@Composable
fun AboutScreen(
    onOpenDevMenu: () -> Unit,
    sound: SoundSettings? = null,
    math: MathSetting? = null,
    tacticNotes: TacticNotesSetting? = null,
    theme: ThemeSetting? = null,
) {
    val context = LocalPlatformContext.current
    val version = remember {
        context.appVersionName()
    }
    val debuggable = context.isDebuggable()
    val uriHandler = LocalUriHandler.current
    // 바깥 링크는 바로 열지 않고 "앱을 나갈까요?" 를 먼저 묻는다: 어린 사용자가 모르고 앱 밖으로 나가지 않게 한다.
    var leaveTo by rememberSaveable { mutableStateOf<String?>(null) }
    leaveTo?.let { url ->
        AlertDialog(
            onDismissRequest = { leaveTo = null },
            title = { Text(stringResource(Res.string.leave_app_title)) },
            text = { Text(stringResource(Res.string.leave_app_body, hostOf(url))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        leaveTo = null
                        runCatching { uriHandler.openUri(url) }
                    },
                    modifier = Modifier.testTag("about:leave:open"),
                ) { Text(stringResource(Res.string.leave_app_open)) }
            },
            dismissButton = {
                TextButton(onClick = { leaveTo = null }, modifier = Modifier.testTag("about:leave:cancel")) {
                    Text(stringResource(Res.string.common_cancel))
                }
            },
        )
    }
    val names = stringArrayResource(Res.array.about_license_names)
    val notes = stringArrayResource(Res.array.about_license_notes)
    LazyColumn(modifier = Modifier.fillMaxSize().testTag("about")) {
        item {
            Text(
                stringResource(Res.string.tab_settings),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 4.dp),
            )
            LanguageRow()
            if (theme != null) ThemeRow(theme.choice, theme.onChoice)
            if (sound != null) {
                Text(
                    stringResource(Res.string.settings_sound),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 4.dp),
                )
                SwitchRow(
                    title = stringResource(Res.string.settings_music),
                    note = stringResource(Res.string.settings_music_note),
                    checked = sound.musicOn,
                    onChange = sound.onMusic,
                    tag = "about:music",
                )
                if (sound.musicOn) MusicChoiceRow(sound.choice, sound.onChoice, sound.onPreview)
                SwitchRow(
                    title = stringResource(Res.string.settings_sfx),
                    note = stringResource(Res.string.settings_sfx_note),
                    checked = sound.soundOn,
                    onChange = sound.onSound,
                    tag = "about:sfx",
                )
            }
            if (math != null) {
                Text(
                    stringResource(Res.string.settings_math),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 4.dp),
                )
                SwitchRow(
                    title = stringResource(Res.string.math_view_pretty),
                    note = stringResource(Res.string.settings_math_note),
                    checked = math.pretty,
                    onChange = math.onPretty,
                    tag = "about:math",
                )
            }
            if (tacticNotes != null) {
                Text(
                    stringResource(Res.string.settings_help),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 4.dp),
                )
                SwitchRow(
                    title = stringResource(Res.string.settings_tactic_notes),
                    note = stringResource(Res.string.settings_tactic_notes_note),
                    checked = tacticNotes.shown,
                    onChange = tacticNotes.onChange,
                    tag = "about:tactic-notes",
                )
            }
            if (sound != null || math != null || tacticNotes != null) HorizontalDivider(Modifier.padding(top = 8.dp))
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.about_tagline), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.about_version, version),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("about:version"),
                )
                Text(stringResource(Res.string.about_body), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 10.dp))
            }
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(stringResource(Res.string.about_privacy)) },
                supportingContent = { Text(stringResource(Res.string.about_privacy_note)) },
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .clickable(role = Role.Button) { leaveTo = PrivacyPolicyUrl }
                    .testTag("about:privacy"),
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(stringResource(Res.string.about_source)) },
                supportingContent = { Text(stringResource(Res.string.about_source_note)) },
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .clickable(role = Role.Button) { leaveTo = SourceCodeUrl }
                    .testTag("about:source"),
            )
            HorizontalDivider()
            Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 4.dp)) {
                Text(stringResource(Res.string.about_licenses), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.about_licenses_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(names.indices.toList()) { i ->
            ListItem(
                headlineContent = { Text(names[i]) },
                supportingContent = { Text(notes.getOrElse(i) { "" }) },
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        if (debuggable) {
            item {
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.settings_dev_menu)) },
                    supportingContent = { Text(stringResource(Res.string.settings_dev_menu_note)) },
                    modifier = Modifier.padding(horizontal = 8.dp).clickable(onClick = onOpenDevMenu).testTag("about:dev"),
                )
            }
        }
    }
}

/**
 * 앱 언어를 고르는 줄. 설정의 맨 위에 둔다: 지금 언어를 못 읽는 사람이 찾는 것이라서다.
 * 같은 까닭으로 제목 옆에 "Language" 를 함께 적고, 고를 언어의 이름은 그 언어로 적는다([AppLanguage.choices]).
 * 누르면 고르는 창이 뜬다. "시스템 기본값"은 기기 언어를 따른다.
 */
@Composable
private fun LanguageRow() {
    val context = LocalPlatformContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    val current = AppLanguage.current(context)
    val system = stringResource(Res.string.settings_language_system)
    val title = stringResource(Res.string.settings_language).let { if (it == "Language") it else "$it · Language" }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(AppLanguage.choices.firstOrNull { it.first == current }?.second ?: system) },
        modifier = Modifier
            .padding(start = 8.dp, end = 8.dp, top = 8.dp)
            .clickable(role = Role.Button) { open = true }
            .testTag("about:language"),
    )
    if (open) {
        val options = listOf<Pair<String?, String>>(null to system) + AppLanguage.choices
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                    for ((tag, name) in options) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = tag == current, role = Role.RadioButton) {
                                    open = false
                                    AppLanguage.set(context, tag)
                                }
                                .padding(vertical = 12.dp)
                                .testTag("about:language:${tag ?: "system"}"),
                        ) {
                            RadioButton(selected = tag == current, onClick = null)
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun ThemeChoice.label(): String = when (this) {
    ThemeChoice.SYSTEM -> stringResource(Res.string.settings_language_system)
    ThemeChoice.LIGHT -> stringResource(Res.string.settings_theme_light)
    ThemeChoice.DARK -> stringResource(Res.string.settings_theme_dark)
}

/**
 * 화면 테마를 고르는 줄: 시스템 기본값(기기의 다크 모드를 따름), 밝게, 어둡게. 누르면 고르는 창이 뜨고, 고르면 바로 바뀐다.
 * 정원과 지도의 밤하늘은 어느 테마에서든 같다. 바뀌는 것은 증명 화면, 인벤토리, 온실, 설정과 그 위의 시트와 창이다.
 */
@Composable
private fun ThemeRow(current: ThemeChoice, onChoice: (ThemeChoice) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(Res.string.settings_theme)
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(current.label()) },
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clickable(role = Role.Button) { open = true }
            .testTag("about:theme"),
    )
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column(Modifier.selectableGroup()) {
                    for (choice in ThemeChoice.entries) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = choice == current, role = Role.RadioButton) {
                                    open = false
                                    if (choice != current) onChoice(choice)
                                }
                                .padding(vertical = 12.dp)
                                .testTag("about:theme:${choice.key ?: "system"}"),
                        ) {
                            RadioButton(selected = choice == current, onClick = null)
                            Text(choice.label(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

/** 고른 곡의 이름: 곡이면 곡 이름 그대로, 아니면 그 언어의 설명. */
@Composable
private fun MusicChoice.label(): String = when (this) {
    MusicChoice.Auto -> stringResource(Res.string.settings_tracks_auto)
    MusicChoice.Calm -> stringResource(Res.string.settings_tracks_calm)
    is MusicChoice.Only -> track.title
}

/**
 * 증명 화면에서 틀 곡을 고르는 줄. 배경음악이 켜져 있을 때만 보인다. 누르면 고르는 창이 뜬다.
 * 곡 이름만으로는 어떤 곡인지 알 수 없어서, 창에서 곡을 누르면 그 곡이 바로 들린다(미리 듣기). 고른 것은 "확인"을 눌러야 바뀌고,
 * "취소"나 창 밖을 누르면 그대로다. 창이 닫히면 미리 듣기가 끝나고 정원 곡이 이어진다.
 */
@Composable
private fun MusicChoiceRow(current: MusicChoice, onChoice: (MusicChoice) -> Unit, onPreview: (Track?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(Res.string.settings_tracks)
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(current.label()) },
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clickable(role = Role.Button) { open = true }
            .testTag("about:tracks"),
    )
    if (open) {
        // 창 안에서 고른 것. 저장된 값은 "확인"을 누를 때까지 바뀌지 않는다.
        var pickedKey by rememberSaveable { mutableStateOf(current.key) }
        val picked = MusicChoice.of(pickedKey)
        // 창이 어떻게 닫히든(확인, 취소, 다른 화면으로 가기) 미리 듣기는 끝낸다.
        DisposableEffect(Unit) { onDispose { onPreview(null) } }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column {
                    Text(
                        stringResource(Res.string.settings_tracks_note),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                        for (choice in MusicChoice.all) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(selected = choice == picked, role = Role.RadioButton) {
                                        pickedKey = choice.key
                                        // 곡이 아닌 것(자동, 차분한 곡만)을 누르면 들려줄 한 곡이 없으니 미리 듣기를 끝낸다.
                                        onPreview((choice as? MusicChoice.Only)?.track)
                                    }
                                    .padding(vertical = 12.dp)
                                    .testTag("about:tracks:${choice.key ?: "auto"}"),
                            ) {
                                RadioButton(selected = choice == picked, onClick = null)
                                Text(choice.label(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        open = false
                        if (picked != current) onChoice(picked)
                    },
                    modifier = Modifier.testTag("about:tracks:ok"),
                ) { Text(stringResource(Res.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }, modifier = Modifier.testTag("about:tracks:cancel")) {
                    Text(stringResource(Res.string.common_cancel))
                }
            },
        )
    }
}

/** 켜고 끄는 설정 한 줄. 줄 전체가 스위치 하나로 읽히고 눌린다. */
@Composable
private fun SwitchRow(title: String, note: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(note) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .testTag(tag),
    )
}
