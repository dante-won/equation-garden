package org.comseung.mylean.ui.dev

import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.comseung.mylean.GardenExpActivity
import org.comseung.mylean.ui.EngineKind
import org.comseung.mylean.ui.GardenContainer

/** 설정 안의 개발자 메뉴. 실험 1·2 의 화면을 회귀 확인용으로 살려 둔다. */
@Composable
actual fun DevMenuScreen(
    container: GardenContainer?,
    onOpenLeanCheck: () -> Unit,
    onOpenScriptedEngine: () -> Unit,
    onOpenGardenDemo: () -> Unit,
    onOpenSampleInventory: () -> Unit,
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            "개발자 메뉴",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(24.dp),
        )
        ListItem(
            headlineContent = { Text("Lean 검사 (실험 1)") },
            supportingContent = { Text("Lean 파일 하나를 폰 안의 lean 실행 파일로 검사합니다") },
            modifier = Modifier.clickable(onClick = onOpenLeanCheck),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("상주 Lean 엔진 측정 (실험 2)") },
            supportingContent = { Text("garden-server 를 띄워 택틱 응답 시간을 잽니다") },
            modifier = Modifier.clickable {
                context.startActivity(Intent(context, GardenExpActivity::class.java))
            },
        )
        HorizontalDivider()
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
            // 누를 때마다 증명 화면이 쓰는 엔진이 바뀐다. 다음에 여는 스테이지부터 적용된다.
            ListItem(
                headlineContent = { Text("증명 화면 엔진: ${container.engineKind.label}") },
                supportingContent = {
                    val unavailable = EngineKind.entries.mapNotNull { kind ->
                        container.problemOf(kind)?.let { "\n${kind.label}을(를) 쓸 수 없습니다: $it" }
                    }
                    Text(container.engineKind.note + ". 눌러서 바꿉니다" + unavailable.joinToString(""))
                },
                modifier = Modifier.clickable {
                    // 쓸 수 없는 엔진(녹화본을 못 읽음, Lean 이 뜨지 않음)은 건너뛴다.
                    val kinds = EngineKind.entries
                    val next = (1..kinds.size)
                        .map { kinds[(container.engineKind.ordinal + it) % kinds.size] }
                        .first { container.problemOf(it) == null }
                    container.engineKind = next
                },
            )
            HorizontalDivider()
            // 진행 저장(8단계) 뒤로는 스테이지가 순서대로 열린다. 뒤 스테이지를 바로 열어 봐야 할 때 켠다.
            val unlockAll = container.saved.unlockAll
            ListItem(
                headlineContent = { Text("모든 스테이지 열기: ${if (unlockAll) "켜짐" else "꺼짐"}") },
                supportingContent = { Text("잠금만 풉니다. 가진 카드와 클리어 기록은 그대로입니다. 눌러서 바꿉니다") },
                modifier = Modifier.clickable { container.setUnlockAll(!unlockAll) },
            )
            HorizontalDivider()
            // 저장소를 못 열었으면 진행이 메모리에만 남는다. 조용히 넘어가지 않게 여기에 적는다.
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
