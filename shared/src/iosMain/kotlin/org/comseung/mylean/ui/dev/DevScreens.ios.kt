package org.comseung.mylean.ui.dev

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.comseung.mylean.ui.EngineKind
import org.comseung.mylean.ui.GardenContainer

/**
 * 개발자 메뉴의 iOS 쪽. 안드로이드의 것에서 폰 안 lean 실행 파일을 직접 돌리는 실험 둘(실험 1, 2)을 뺀 나머지다.
 * 디버그 빌드에서만 들어올 수 있고 문구는 번역하지 않는다.
 */
@Composable
actual fun DevMenuScreen(
    container: GardenContainer?,
    onOpenLeanCheck: () -> Unit,
    onOpenScriptedEngine: () -> Unit,
    onOpenGardenDemo: () -> Unit,
    onOpenSampleInventory: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("개발자 메뉴", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(24.dp))
        ListItem(
            headlineContent = { Text("가짜 엔진 재생") },
            supportingContent = { Text("녹화된 응답으로 ProofEngine 을 돌려 zero_add 를 풉니다") },
            modifier = Modifier.clickable(onClick = onOpenScriptedEngine),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("정원 미리보기 (9단계)") },
            supportingContent = { Text("가짜 진행으로 여덟 월드의 나무와 지도를 띄우고 시각을 돌려 봅니다") },
            modifier = Modifier.clickable(onClick = onOpenGardenDemo),
        )
        HorizontalDivider()
        if (container != null) {
            ListItem(
                headlineContent = { Text("증명 화면 엔진: ${container.engineKind.label}") },
                supportingContent = {
                    val unavailable = EngineKind.entries.mapNotNull { kind ->
                        container.problemOf(kind)?.let { "\n${kind.label}을(를) 쓸 수 없습니다: $it" }
                    }
                    Text(container.engineKind.note + ". 눌러서 바꿉니다" + unavailable.joinToString(""))
                },
                modifier = Modifier.clickable {
                    val kinds = EngineKind.entries
                    val next = (1..kinds.size)
                        .map { kinds[(container.engineKind.ordinal + it) % kinds.size] }
                        .first { container.problemOf(it) == null }
                    container.engineKind = next
                },
            )
            HorizontalDivider()
            val unlockAll = container.saved.unlockAll
            ListItem(
                headlineContent = { Text("모든 스테이지 열기: ${if (unlockAll) "켜짐" else "꺼짐"}") },
                supportingContent = { Text("잠금만 풉니다. 가진 카드와 클리어 기록은 그대로입니다. 눌러서 바꿉니다") },
                modifier = Modifier.clickable { container.setUnlockAll(!unlockAll) },
            )
            HorizontalDivider()
            container.storeProblem?.let { problem ->
                ListItem(
                    headlineContent = { Text("진행 저장이 꺼져 있습니다") },
                    supportingContent = { Text("저장소를 열지 못해 앱을 끄면 진행이 사라집니다: $problem") },
                )
                HorizontalDivider()
            }
        }
        ListItem(
            headlineContent = { Text("가짜 인벤토리 33장") },
            supportingContent = { Text("곱셈·거듭제곱까지 깬 것처럼 꾸민 인벤토리와 카드 서랍을 봅니다. 진짜 진행 기록은 건드리지 않습니다") },
            modifier = Modifier.clickable(onClick = onOpenSampleInventory),
        )
        HorizontalDivider()
    }
}

/** 안드로이드에서는 lean 실행 파일을 따로 돌려 보는 화면이다. iOS 에는 그런 실행 파일이 없다. */
@Composable
actual fun LeanCheckScreen() {
    Text("iOS 에는 이 실험이 없습니다.", modifier = Modifier.padding(24.dp))
}
