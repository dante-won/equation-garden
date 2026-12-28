package org.comseung.mylean.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.comseung.mylean.res.*
import org.comseung.mylean.engine.ios.IosLeanEngine

/**
 * [content] 위에, Lean 이 답하지 않게 되면 "앱을 다시 열어 주세요" 안내를 덮는다.
 *
 * 안드로이드는 멈춘 Lean 을 프로세스째 죽이고 다시 띄우지만, iOS 는 Lean 이 앱 안의 스레드라 그럴 수 없다
 * (`docs/IOS-PORT-PLAN.md` 의 "3단계에서 한 것"). 그 뒤로는 어떤 수도 검사할 수 없으므로 화면 전체를 막고 알린다.
 * 닫는 단추는 없다. 앱을 다시 열어야만 풀린다. 풀던 수는 수마다 저장되어 있어서 다시 열면 이어진다.
 */
@Composable
fun EngineStuckGuard(content: @Composable () -> Unit) {
    val stuck by IosLeanEngine.stuck.collectAsState()
    Box(Modifier.fillMaxSize()) {
        content()
        if (stuck) EngineStuckNotice()
    }
}

@Composable
private fun EngineStuckNotice() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0B1F16))
            // 아래 화면이 눌리지 않게 모든 터치를 여기서 받는다.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag(EngineStuck.TAG),
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.widthIn(max = 420.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                Text(
                    stringResource(Res.string.engine_stuck_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }.testTag(EngineStuck.TITLE),
                )
                Text(
                    stringResource(Res.string.engine_stuck_body),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 12.dp).testTag(EngineStuck.BODY),
                )
            }
        }
    }
}

object EngineStuck {
    const val TAG = "engine-stuck"
    const val TITLE = "engine-stuck-title"
    const val BODY = "engine-stuck-body"
}
