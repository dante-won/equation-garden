package org.comseung.mylean.ui.dev

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.TacticResult
import org.comseung.mylean.engine.fake.ScriptedEngine

/**
 * 앱 안에서 [ProofEngine] 이 끝에서 끝까지 도는지 보는 화면.
 * 녹화된 응답으로 `zero_add` 를 풀고, 틀린 수 하나와 되돌리기를 확인한다. Lean 은 쓰지 않는다.
 */
@Composable
fun ScriptedEngineScreen() {
    val log by produceState("가짜 엔진을 돌리는 중...") {
        value = withContext(Dispatchers.Default) {
            try {
                playZeroAdd(ScriptedEngine.create())
            } catch (e: Exception) {
                "실패: $e"
            }
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text(log, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

private suspend fun playZeroAdd(engine: ProofEngine): String = buildString {
    fun show(label: String, result: TacticResult) {
        appendLine("> $label")
        when (result) {
            is TacticResult.Failure -> appendLine("  오류 ${result.error.kind.wire}: ${result.error.message}")
            is TacticResult.Success -> {
                for (goal in result.state.goals) {
                    val hyps = goal.hyps.joinToString(", ") { "${it.name} : ${it.type}" }
                    appendLine("  ${goal.case.ifEmpty { "-" }}: $hyps ⊢ ${goal.target}")
                }
                if (result.state.done) appendLine("  끝. 커널 통과: ${result.state.proofOk}")
            }
        }
    }

    val info = engine.start("scripted")
    appendLine("Lean ${info.lean}, 프로토콜 v${info.protocol}")
    var result = engine.openLevel(OpenLevel(theorem = "MyNat.zero_add"))
    show("openLevel MyNat.zero_add", result)
    var solved = false
    for (tactic in listOf(
        "induction n with | zero => ?_ | succ d ih => ?_",
        "rw [add_comm]", // 녹화본에 없는 수. 오류가 오고 상태는 그대로여야 한다.
        "rw [add_zero]",
        "rfl",
        "rw [add_succ]",
        "rw [ih]",
        "rfl",
    )) {
        val state = (result as? TacticResult.Success)?.state ?: break
        val next = engine.runTactic(state.id, tactic)
        show(tactic, next)
        if (next is TacticResult.Success) {
            result = next
            solved = next.state.solved
        }
    }
    engine.release()
    engine.close()
    appendLine(if (solved) "\nSCRIPTED_ENGINE_OK" else "\nSCRIPTED_ENGINE_FAILED")
}
