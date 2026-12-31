package org.comseung.mylean.ui.cards

import org.comseung.mylean.platform.formatText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.res.*
import org.comseung.mylean.core.game.CardSearch
import org.comseung.mylean.core.ui.GardenDimens
import org.comseung.mylean.core.ui.GardenPalette

/**
 * 카드 찾기 입력줄. 이름(`comm`)과 모양(`□ * □`) 둘 다 받는다.
 * 빈칸 `□` 는 글자판에 없으므로 아래 한 줄의 키로 넣는다. 카드 서랍과 인벤토리 탭이 같이 쓴다.
 */
@Composable
fun CardSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "card-search",
    /**
     * 빈칸과 연산자 키 줄을 입력줄을 눌렀거나 글자가 있을 때만 편다.
     * 인벤토리는 입력줄을 늘 펴 두므로, 찾지 않을 때까지 키 줄이 카드 자리를 차지하지 않게 한다.
     */
    keysOnDemand: Boolean = false,
) {
    // 커서가 튀지 않게 화면 쪽에 값을 하나 두고, 밖에서 글자를 바꿨을 때만 맞춘다.
    var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    LaunchedEffect(query) {
        if (query != field.text) field = TextFieldValue(query, TextRange(query.length))
    }
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    fun set(text: String) {
        field = TextFieldValue(text, TextRange(text.length))
        onQueryChange(text)
    }
    val searchLabel = stringResource(Res.string.search_field)
    val clearLabel = stringResource(Res.string.search_clear)
    val blankLabel = stringResource(Res.string.search_insert_blank)
    val insertLabel = stringResource(Res.string.search_insert)
    Column(modifier = modifier.fillMaxWidth()) {
        val shape = RoundedCornerShape(12.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(GardenPalette.Field, shape)
                .border(BorderStroke(1.5.dp, GardenPalette.FieldLine), shape)
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 돋보기. 글자판 아이콘 묶음을 들이지 않으려고 직접 그린다. 이것이 찾는 칸이라는 것이 한눈에 보인다.
            Canvas(Modifier.padding(end = 8.dp).size(18.dp)) {
                val w = size.minDimension
                val stroke = w * 0.13f
                val r = w * 0.32f
                val c = Offset(w * 0.42f, w * 0.42f)
                drawCircle(MagnifierInk, radius = r, center = c, style = Stroke(width = stroke))
                val d = r * 0.7071f
                drawLine(MagnifierInk, Offset(c.x + d, c.y + d), Offset(w * 0.92f, w * 0.92f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            BasicTextField(
                value = field,
                onValueChange = {
                    val changed = it.text != field.text
                    field = it
                    if (changed) onQueryChange(it.text)
                },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = searchLabel }
                    .testTag(tag),
                singleLine = true,
                textStyle = TextStyle(
                    color = GardenPalette.Ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                ),
                cursorBrush = SolidColor(GardenPalette.TacticInk),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (field.text.isEmpty()) {
                            Text(stringResource(Res.string.search_placeholder), color = GardenPalette.Hint, fontSize = 14.sp, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
            if (field.text.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(shape)
                        .clickable(role = Role.Button) { set("") }
                        .semantics { contentDescription = clearLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", color = GardenPalette.Mute, fontSize = 16.sp)
                }
            }
        }
        if (!keysOnDemand || focused || field.text.isNotEmpty()) Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            for (key in SHAPE_KEYS) {
                val keyShape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .clip(keyShape)
                        .background(GardenPalette.Ground)
                        .border(BorderStroke(1.dp, GardenPalette.Edge), keyShape)
                        .defaultMinSize(minWidth = GardenDimens.MinTouch, minHeight = GardenDimens.MinTouch)
                        .clickable(role = Role.Button) { set(field.text + key) }
                        .semantics { contentDescription = if (key.trim() == CardSearch.BLANK) blankLabel else formatText(insertLabel, key.trim()) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(key.trim(), color = GardenPalette.Ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                }
            }
        }
    }
}

private val MagnifierInk: Color get() = GardenPalette.Hint

/** 모양을 칠 때 쓰는 키. 빈칸과 연산자는 앞뒤를 띄워 넣어 읽기 쉽게 한다. */
private val SHAPE_KEYS = listOf(CardSearch.BLANK, " + ", " * ", " ^ ", " = ", "succ ", "(", ")", "0", "1")
