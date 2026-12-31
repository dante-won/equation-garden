package org.comseung.mylean.ui.greenhouse

import org.comseung.mylean.core.game.currentTimeMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.Greenhouse
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.ui.GardenCard
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.StatementCheck
import org.comseung.mylean.ui.GardenContainer
import org.comseung.mylean.ui.proof.mathText

/** 엔진에 물어본 결과. 묻는 중이거나 식이 비어 있으면 null 이다. */
private sealed interface Checked {
    data class Answer(val check: StatementCheck) : Checked

    /** 엔진과 말이 통하지 않았다(아직 뜨는 중이거나 죽었다). */
    data object NoEngine : Checked
}

/**
 * 새 정리를 적는 화면. 이름 한 칸, 식 한 칸, 그리고 식에 붙이는 칩 세 줄(재료, 연산, 관계)이다.
 *
 * 식은 글자열 하나다. 칩은 끝에 조각을 붙이고 ⌫ 는 마지막 조각을 뗀다([Greenhouse.append], [Greenhouse.backspace]).
 * "직접 입력"을 켜면 같은 칸을 키보드로 고친다. 칸이 바뀔 때마다 엔진에 묻고([org.comseung.mylean.engine.api.ProofEngine.checkStatement]),
 * 받아들여지면 그 식이 만들 카드를 미리 보여 준다. 앱은 식을 스스로 읽지 않는다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatementEditor(
    container: GardenContainer,
    onClose: () -> Unit,
    /** 추측으로 저장했다. 받는 쪽이 증명 화면을 연다. */
    onSaved: (CustomTheorem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theorems = container.saved.customTheorems
    var rawName by rememberSaveable { mutableStateOf("") }
    var statement by rememberSaveable { mutableStateOf("") }
    var typing by rememberSaveable { mutableStateOf(false) }
    var checked by remember { mutableStateOf<Checked?>(null) }
    // 다시 묻는 동안에도 앞의 미리보기를 흐리게 남겨 둔다. 비우면 화면이 짧아져 스크롤이 위로 튄다
    // (글자의 종류를 바꿀 때마다 미리보기가 사라졌다가 나타나 다시 내려야 했다, 1.15).
    var lastAccepted by remember { mutableStateOf<StatementCheck.Accepted?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val statementFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // 이름 칸을 비워 두면 `정리1`, `정리2` … 가운데 아직 없는 것을 쓴다.
    // 엔진이 이미 있다고 한 이름은 건너뛴다(지운 정리의 이름이 Lean 안에 남아 있을 때).
    var refused by remember { mutableStateOf(emptySet<String>()) }
    val suggested = remember(theorems, refused, GameText.language) { Greenhouse.suggestName(GameText["greenhouse.default_name"], theorems, refused) }
    val name = rawName.ifEmpty { suggested }
    // 추측은 아직 Lean 안에 없어서 엔진이 이름이 겹치는 것을 모른다. 그것은 여기서 본다.
    val nameClash = remember(name, theorems) { theorems.any { Greenhouse.bare(it.name) == name } }
    val chips = remember(container.progress, container.worlds) { Greenhouse.chips(container.progress, container.worlds) }
    // 잠긴 칩을 눌렀을 때의 안내. 다른 칩을 누르거나 식을 고치면 사라진다.
    var lockedNote by remember { mutableStateOf<String?>(null) }

    // 글자마다의 종류(1.15). 처음은 자연수이고(칩 줄의 P, A, x 는 그 종류로), 플레이어가 바꾼 것만 적어 둔다.
    // 저장하기 쉽게 "a=group;b=nat" 글자열로 둔다.
    var chosenSorts by rememberSaveable { mutableStateOf("") }
    val openSorts = remember(container.progress) { Greenhouse.sorts(container.progress) }
    val letters = remember(statement) { Greenhouse.letters(statement) }
    val chosen = remember(chosenSorts) {
        chosenSorts.split(';').mapNotNull { e ->
            val (l, k) = e.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
            Greenhouse.Sort.entries.firstOrNull { it.key == k }?.let { l to it }
        }.toMap()
    }
    val sorts = letters.associateWith { l -> chosen[l]?.takeIf { it in openSorts } ?: Greenhouse.defaultSort(l, openSorts) }
    // Lean 에 보내고 저장하는 식: 자연수가 아닌 글자를 앞에 묶는다.
    val leanText = Greenhouse.leanStatement(statement, sorts)

    LaunchedEffect(leanText, name, container.engineKind) {
        checked = null
        if (statement.isBlank()) return@LaunchedEffect
        // 글자를 치는 동안에는 묻지 않는다.
        delay(300)
        val answer = try {
            Checked.Answer(container.engine.checkStatement(leanText, name))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Checked.NoEngine
        }
        val nameTaken = ((answer as? Checked.Answer)?.check as? StatementCheck.Accepted)?.nameProblem?.kind == ErrorKind.NAME_TAKEN
        // 권한 이름이 이미 있으면 다음 번호로 다시 묻는다. 직접 적은 이름이면 그대로 알린다.
        if (nameTaken && rawName.isEmpty() && refused.size < 20) {
            refused = refused + name
        } else {
            checked = answer
            lastAccepted = (answer as? Checked.Answer)?.check as? StatementCheck.Accepted
        }
    }

    val accepted = ((checked as? Checked.Answer)?.check as? StatementCheck.Accepted)
    val ready = accepted?.takeIf { it.name != null && !nameClash && theorems.size < Greenhouse.MAX_THEOREMS }

    // 화면은 둘로 나뉜다: 위는 스크롤되는 입력(이름, 식, 칩, 미리보기), 아래는 늘 보이는 "증명하러 가기".
    // 1.12 까지는 단추가 스크롤 맨 끝에 있어서 내려 봐야 다음에 할 일이 있다는 것을 알았다(SeungJu 건의).
    // 단추를 위로 올리면 식을 다 적기 전에 누르게 되고, 스크롤 표시만 더하면 여전히 한 번 더 내려야 해서 아래에 고정했다.
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GardenPalette.Ground)
            // 아래에 깔린 목록이 눌리지 않게 막는다. clickable 로 막으면 제목과 안내 글이 "누를 수 있는 것" 하나로 합쳐져 읽힌다.
            .pointerInput(Unit) { detectTapGestures { } }
            // 키보드가 뜨면 그만큼 줄어든다. 고정한 단추가 키보드 바로 위로 따라 올라온다.
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.greenhouse_new_title), modifier = Modifier.weight(1f), color = GardenPalette.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                TextButton(stringResource(Res.string.action_close), onClick = onClose)
            }
            OutlinedTextField(
                value = rawName,
                onValueChange = { rawName = Greenhouse.cleanName(it) },
                modifier = Modifier.fillMaxWidth().testTag(GreenhouseTags.NAME),
                label = { Text(stringResource(Res.string.greenhouse_name_label)) },
                placeholder = { Text(suggested) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            )
            OutlinedTextField(
                value = statement,
                onValueChange = { statement = it.replace('\n', ' ').take(Greenhouse.MAX_STATEMENT) },
                modifier = Modifier.fillMaxWidth().focusRequester(statementFocus).testTag(GreenhouseTags.STATEMENT),
                // 칩으로 적는 동안에는 키보드가 뜨지 않는다.
                readOnly = !typing,
                label = { Text(stringResource(Res.string.greenhouse_statement_label)) },
                placeholder = { Text(stringResource(Res.string.greenhouse_statement_hint)) },
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 17.sp, color = GardenPalette.Ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                minLines = 2,
            )
            // 화살표를 적으면 그 앞이 모두 가정으로 들어간다. 결론이 화살표인 정리(¬P → (P → Q))를 만들려면
            // 그 화살표를 괄호로 묶어야 하는데, 적어 보기 전에는 알 길이 없다(SeungJu 건의, 2026-12-28).
            // 식 칸 바로 아래에 둔다. 칩 줄 밑에 두었더니 아래로 밀어야 보였다(에뮬레이터 확인, 2026-12-28).
            if ('→' in statement) {
                Text(stringResource(Res.string.greenhouse_arrow_tip), modifier = Modifier.testTag(GreenhouseTags.ARROW_TIP), color = GardenPalette.Mute, fontSize = 13.sp, lineHeight = 19.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    stringResource(if (typing) Res.string.greenhouse_chips else Res.string.greenhouse_keyboard),
                    onClick = {
                        typing = !typing
                        // "직접 입력"은 바로 키보드를 띄우고, "칩으로 입력"은 내린다.
                        if (typing) {
                            statementFocus.requestFocus()
                            keyboard?.show()
                        } else {
                            keyboard?.hide()
                        }
                    },
                    modifier = Modifier.testTag(GreenhouseTags.KEYBOARD),
                )
                Box(Modifier.weight(1f))
                val backspace = stringResource(Res.string.greenhouse_backspace)
                ChipButton(
                    "⌫",
                    onClick = { statement = Greenhouse.backspace(statement) },
                    modifier = Modifier.testTag(GreenhouseTags.BACKSPACE).semantics { contentDescription = backspace },
                    color = GardenPalette.Deep,
                    textColor = Color.White,
                )
            }
            // 직접 입력하는 동안에는 키보드에 없는 기호만 남긴다. 세 줄을 다 두면 키보드 위에 식 칸이 보일 자리가 없다.
            val rows = if (typing) listOf(null to (chips.ops + chips.relations).filter { it.text.any { c -> c.code > 127 } || it.text == "succ" })
            else listOf(Res.string.greenhouse_row_atoms to chips.atoms, Res.string.greenhouse_row_ops to chips.ops, Res.string.greenhouse_row_relations to chips.relations)
            for ((label, row) in rows.filter { it.second.isNotEmpty() }) {
                if (label != null) Text(stringResource(label), color = GardenPalette.Mute, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (chip in row) {
                        ChipButton(
                            chip.text,
                            onClick = {
                                if (chip.locked) {
                                    lockedNote = chip.opensAt
                                } else {
                                    lockedNote = null
                                    statement = Greenhouse.append(statement, chip.text)
                                }
                            },
                            modifier = Modifier.testTag(GreenhouseTags.chip(chip.text)),
                            color = if (chip.locked) GardenPalette.Locked else GardenPalette.Panel,
                            textColor = if (chip.locked) GardenPalette.OnLocked else GardenPalette.Ink,
                        )
                    }
                }
            }
            lockedNote?.let { note ->
                Text(note, modifier = Modifier.testTag(GreenhouseTags.LOCKED_NOTE), color = GardenPalette.Mute, fontSize = 13.sp, lineHeight = 19.sp)
            }
            // 글자의 종류. 자연수 말고 고를 것이 생긴 뒤에만(군이나 명제의 월드를 깬 뒤) 보인다.
            // 칩 줄 밑에 둔다. 위에 두면 첫 글자를 넣는 순간 줄이 생기며 칩이 밀려 내려가, 다음 칩을 누르려 다시 내려야 했다.
            if (openSorts.size > 1 && letters.isNotEmpty()) {
                Text(stringResource(Res.string.greenhouse_row_sorts), color = GardenPalette.Mute, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (letter in letters) {
                        SortPicker(
                            letter = letter,
                            sort = sorts.getValue(letter),
                            options = openSorts,
                            onPick = { picked ->
                                chosenSorts = (chosen + (letter to picked)).entries.joinToString(";") { "${it.key}=${it.value.key}" }
                            },
                        )
                    }
                }
            }

            // 엔진의 답: 왜 안 되는지, 또는 이 식이 만들 카드.
            val problem: String? = when (val now = checked) {
                null -> null
                Checked.NoEngine -> stringResource(Res.string.greenhouse_no_engine)
                is Checked.Answer -> when (val check = now.check) {
                    is StatementCheck.Rejected -> stringResource(Res.string.greenhouse_statement_bad)
                    is StatementCheck.Accepted -> when {
                        nameClash || check.nameProblem?.kind == ErrorKind.NAME_TAKEN -> stringResource(Res.string.greenhouse_name_taken)
                        check.nameProblem != null || check.name == null -> stringResource(Res.string.greenhouse_name_invalid)
                        else -> null
                    }
                }
            }
            if (problem != null) {
                Text(problem, modifier = Modifier.testTag(GreenhouseTags.PROBLEM), color = GardenPalette.ErrorInk, fontSize = 14.sp, lineHeight = 21.sp)
                // Lean 이 한 말도 작게 붙인다. 직접 입력으로 적는 사람에게는 어디가 틀렸는지 알려 주는 유일한 단서다.
                val detail = ((checked as? Checked.Answer)?.check as? StatementCheck.Rejected)?.error?.message
                if (!detail.isNullOrBlank()) {
                    Text(detail, color = GardenPalette.Mute, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 4)
                }
            }
            // 지금 식의 답이 아직 없으면 앞의 미리보기를 흐리게 둔다. 단추(ready)는 지금 식의 답으로만 켠다.
            val stale = accepted == null && checked == null && statement.isNotBlank()
            val shown = accepted ?: lastAccepted?.takeIf { stale }
            if (shown != null) {
                // 미리보기는 연보라 판 위에 놓는다. 이 식이 카드가 된다는 것이 한눈에 보인다.
                Column(
                    modifier = Modifier.fillMaxWidth().alpha(if (stale) 0.5f else 1f).clip(RoundedCornerShape(16.dp)).background(GreenhouseInk.Wash).padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(stringResource(Res.string.greenhouse_preview), color = GardenPalette.CustomInk, fontWeight = FontWeight.Bold, fontSize = GardenDimens.MinText)
                    GardenCard(
                        kind = stringResource(Res.string.card_kind_custom),
                        origin = Greenhouse.origin(leanText),
                        name = shown.name?.written ?: name,
                        statement = mathText(shown.card?.statement ?: shown.statement),
                        color = GardenPalette.CustomInk,
                        modifier = Modifier.testTag(if (stale) GreenhouseTags.PREVIEW_STALE else GreenhouseTags.PREVIEW),
                        width = 220.dp,
                        nameSize = 16.sp,
                        statementSize = 15.sp,
                    )
                }
            }
        }
        // 식이 아직 맞지 않으면 단추는 흐린 회색이고 눌리지 않는다.
        val enabled = ready != null && !saving
        // 스크롤되는 입력과 단추 사이에 옅은 선을 둔다. 위의 내용이 단추 밑으로 지나간다는 것이 보인다.
        Box(Modifier.fillMaxWidth().height(1.dp).background(GardenPalette.Locked))
        Box(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (enabled) GardenPalette.Sun else GardenPalette.Locked)
                .clickable(enabled = enabled, role = Role.Button) {
                    val check = ready ?: return@clickable
                    val names = check.name ?: return@clickable
                    saving = true
                    scope.launch {
                        // 추측으로 적어 둔다. 증명을 끝내면 카드가 되고, 그만두면 목록에 추측으로 남는다.
                        val saved = container.store.saveCustomTheorem(
                            CustomTheorem(
                                id = 0,
                                name = names.written,
                                leanName = names.lean,
                                statement = leanText,
                                script = emptyList(),
                                status = CustomStatus.CONJECTURE,
                                createdAt = currentTimeMillis(),
                                card = check.card ?: CardFace(check.statement),
                            ),
                        )
                        onSaved(saved)
                    }
                }
                .testTag(GreenhouseTags.PROVE),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.greenhouse_prove),
                color = if (enabled) GardenPalette.OnSun else GardenPalette.OnLocked, fontWeight = FontWeight.Bold, fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun ChipButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = GardenPalette.Panel,
    textColor: Color = GardenPalette.Ink,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
            .clip(shape)
            .background(color)
            .border(1.dp, GardenPalette.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
    }
}

@Composable
private fun TextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = GardenDimens.MinTouch)
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = GardenPalette.Ink, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

/** 글자 하나와 그 종류("a · 자연수 ▾"). 누르면 고를 수 있는 종류가 펼쳐진다. */
@Composable
private fun SortPicker(letter: String, sort: Greenhouse.Sort, options: List<Greenhouse.Sort>, onPick: (Greenhouse.Sort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Box {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = GardenDimens.MinTouch)
                .clip(shape)
                .background(if (sort == Greenhouse.Sort.NAT) GardenPalette.Panel else GreenhouseInk.Wash)
                .border(1.dp, if (sort == Greenhouse.Sort.NAT) GardenPalette.Line else GardenPalette.CustomInk, shape)
                .clickable(role = Role.Button) { open = true }
                .padding(horizontal = 12.dp)
                .testTag(GreenhouseTags.sort(letter)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(letter, color = GardenPalette.Ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(sort.label, color = if (sort == Greenhouse.Sort.NAT) GardenPalette.Mute else GardenPalette.CustomInk, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text("▾", color = GardenPalette.Mute, fontSize = 12.sp)
        }
        // 어두운 테마에서는 목록의 바탕이 화면 바탕과 거의 같아서, 테두리로 가장자리를 보여 준다.
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = GardenPalette.Panel,
            border = BorderStroke(1.dp, GardenPalette.Line),
        ) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(option.label + (option.hint?.let { " · $it" } ?: ""), color = GardenPalette.Ink) },
                    onClick = {
                        open = false
                        onPick(option)
                    },
                    modifier = Modifier.testTag(GreenhouseTags.sortOption(letter, option.key)),
                )
            }
        }
    }
}

/** 종류를 고르는 목록에서 이름 옆에 붙이는 예. */
private val Greenhouse.Sort.hint: String?
    get() = when (this) {
        Greenhouse.Sort.NAT -> "0, 1, succ"
        Greenhouse.Sort.GROUP -> "*, ⁻¹, 1"
        Greenhouse.Sort.RING -> "+, -, *"
        Greenhouse.Sort.PROP -> "∧, ∨, →"
        Greenhouse.Sort.SET -> "∩, ∪, ⊆"
        Greenhouse.Sort.ELEM -> "x ∈ A"
    }
