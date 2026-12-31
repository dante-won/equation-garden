package org.comseung.mylean.ui.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.BarKey
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/**
 * 입력줄. 위 한 줄은 평소에 기호 키이고, 이름을 치기 시작하면 손패 이름 후보로 바뀐다.
 * 조립대에서 만든 한 수가 여기에 Lean 문법으로 찍히고, 여기에 치면 조립대가 따라 바뀐다.
 */
@Composable
fun CommandLine(
    input: String,
    bar: List<BarKey>,
    actions: ProofActions,
    modifier: Modifier = Modifier,
    /** 처음 그려질 때 글자 칸에 커서를 넣는다(⌨ 버튼으로 편 경우). */
    autoFocus: Boolean = false,
    /** 무를 수가 있는지. 입력줄이 펴진 동안에는 조립대가 접혀 있어서, 되돌리기 단추를 실행 단추 옆에 둔다. */
    canUndo: Boolean = false,
    /** 한 줄을 실행으로 넘긴 뒤에 부른다(빈 줄이면 부르지 않는다). 증명 화면은 여기서 입력줄을 접는다. */
    onSubmitted: () -> Unit = {},
) {
    val focusRequester = remember { FocusRequester() }
    if (autoFocus) {
        LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    }
    // 글자판의 커서가 튀지 않게 화면 쪽에 값을 하나 두고, 조립대가 줄을 바꿨을 때만 맞춘다.
    var field by remember { mutableStateOf(TextFieldValue(input, TextRange(input.length))) }
    LaunchedEffect(input) {
        if (input != field.text) field = TextFieldValue(input, TextRange(input.length))
    }
    val focus = LocalFocusManager.current
    val submit = {
        if (field.text.isNotBlank()) {
            focus.clearFocus()
            actions.submit(field.text)
            onSubmitted()
        }
    }
    Column(modifier = modifier.fillMaxWidth().background(GardenPalette.Panel)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(GardenPalette.Edge))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            for (key in bar) {
                val shape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (key.suggestion) GardenPalette.LeafSoft else GardenPalette.Ground)
                        .border(BorderStroke(1.dp, if (key.suggestion) GardenPalette.LeafInk else GardenPalette.Edge), shape)
                        .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
                        .clickable(role = Role.Button) { actions.insert(key) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        key.label,
                        color = if (key.suggestion) GardenPalette.DeepInk else GardenPalette.Ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = RoundedCornerShape(12.dp)
            val inputLabel = stringResource(Res.string.command_input)
            val runLabel = stringResource(Res.string.command_run)
            BasicTextField(
                value = field,
                onValueChange = {
                    val changed = it.text != field.text
                    field = it
                    if (changed) actions.onInputChanged(it.text)
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .height(48.dp)
                    .background(GardenPalette.Field, shape)
                    .border(BorderStroke(1.5.dp, GardenPalette.FieldLine), shape)
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = inputLabel }
                    .testTag(ProofTags.INPUT),
                singleLine = true,
                textStyle = TextStyle(
                    color = GardenPalette.Ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                ),
                cursorBrush = SolidColor(GardenPalette.TacticInk),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { submit() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (field.text.isEmpty()) {
                            // 판마다 같은 중립 안내만 둔다. 예시 줄(rw [add_succ])은 정답을 미리 보여 주는 것처럼 읽혔다.
                            Text(stringResource(Res.string.command_placeholder), color = GardenPalette.Faint, fontSize = 16.sp)
                        }
                        inner()
                    }
                },
            )
            UndoButton(enabled = canUndo, onClick = actions::undo)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(shape)
                    .background(GardenPalette.Deep)
                    .clickable(role = Role.Button) { submit() }
                    .semantics { contentDescription = runLabel }
                    .testTag(ProofTags.RUN),
                contentAlignment = Alignment.Center,
            ) {
                Text("⏎", color = Color.White, fontSize = 18.sp)
            }
        }
    }
}
