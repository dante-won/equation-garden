package org.comseung.mylean.ui.dev

import android.util.Log
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.comseung.mylean.LeanRunner

private const val TAG = "LeanExp"

private val samples = listOf(
    "0 + 0 = 0" to "example : 0 + 0 = 0 := rfl\n",
    "틀린 증명" to "example : 0 + 0 = 1 := rfl\n",
    "n + 0 = n" to "theorem add_zero' (n : Nat) : n + 0 = n := by\n  simp\n",
    "귀납법" to "theorem zero_add' (n : Nat) : 0 + n = n := by\n  induction n with\n  | zero => rfl\n  | succ k ih => rw [Nat.add_succ, ih]\n",
)

/**
 * 실험 1 의 화면을 Compose 로 옮긴 것: Lean 파일 하나를 폰 안의 `lean` 으로 검사한다.
 * 게임은 이 길을 쓰지 않는다. 실험 1 이 계속 도는지 확인하려고 남겨 둔다.
 */
@Composable
actual fun LeanCheckScreen() {
    val context = LocalContext.current
    val lean = remember { LeanRunner(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf(samples.first().second) }
    var log by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(true) }

    // 화면이 열리면 데이터를 준비하고 버전을 확인한다.
    LaunchedEffect(Unit) {
        log += "Lean 데이터 준비 중...\n"
        val message = withContext(Dispatchers.IO) {
            try {
                val ms = lean.prepare()
                val version = lean.version()
                (if (ms > 0) "데이터 풀기: $ms ms\n" else "데이터: 이미 준비됨\n") + version
            } catch (e: Exception) {
                Log.e(TAG, "prepare failed", e)
                "준비 실패: $e"
            }
        }
        log += message + "\n"
        busy = false
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((label, source) in samples) {
                AssistChip(onClick = { code = source }, label = { Text(label) })
            }
        }
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
            minLines = 5,
        )
        Button(
            enabled = !busy,
            onClick = {
                val source = code
                busy = true
                log += "\n--- 검사 중 ---\n"
                scope.launch {
                    val message = withContext(Dispatchers.IO) {
                        try {
                            val r = lean.check(source)
                            Log.i(TAG, "lean exit=${r.exitCode} time=${r.elapsedMs}ms\n${r.output}")
                            buildString {
                                append(if (r.ok) "✅ 통과" else "❌ 실패 (exit ${r.exitCode})")
                                append("  (${r.elapsedMs} ms)\n")
                                if (r.output.isNotEmpty()) append(r.output)
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "check failed", e)
                            "실행 오류: $e"
                        }
                    }
                    log += message + "\n"
                    busy = false
                }
            },
        ) {
            Text("Lean 으로 검사")
        }
        SelectionContainer(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(log, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
    }
}
