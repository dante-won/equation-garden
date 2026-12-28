package org.comseung.mylean.ui.dev

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.comseung.mylean.core.game.SampleInventory
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.ui.GardenPalette
import org.comseung.mylean.ui.GardenContainer
import org.comseung.mylean.ui.inventory.InventoryScreen
import org.comseung.mylean.ui.sampleContainer

const val SAMPLE_OPEN_DRAWER_TAG = "sample-open-proof"

/**
 * 개발자 메뉴: 가짜 인벤토리 33장. 화면 설계의 "카드 서랍" 장면(거듭제곱 6 「곱의 거듭제곱」)이다.
 * 위쪽 버튼은 그 스테이지의 증명 화면을 가짜 엔진으로 연다. 서랍 손잡이를 눌러 펼친 목록, 검색, 고정을 볼 수 있다.
 * 아래는 같은 인벤토리의 인벤토리 탭이다.
 */
@Composable
fun SampleInventoryScreen(onOpenStage: (StageId) -> Unit) {
    val container by produceState<GardenContainer?>(null) { value = sampleContainer() }
    val loaded = container ?: return
    Column(modifier = Modifier.fillMaxSize().background(GardenPalette.Ground)) {
        Box(
            modifier = Modifier
                .padding(start = 14.dp, end = 14.dp, top = 12.dp)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(GardenPalette.Sun)
                .clickable(role = Role.Button) { onOpenStage(SampleInventory.STAGE) }
                .testTag(SAMPLE_OPEN_DRAWER_TAG),
            contentAlignment = Alignment.Center,
        ) {
            Text("거듭제곱 6 「곱의 거듭제곱」 증명 화면 열기", color = GardenPalette.OnSun, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        InventoryScreen(
            worlds = loaded.worlds,
            progress = loaded.progress,
            customTheorems = loaded.saved.customTheorems,
            // 가짜 월드의 스테이지는 가짜 엔진으로 연다.
            onReplay = onOpenStage,
            modifier = Modifier.weight(1f),
            loadout = loaded.saved.loadout,
            onSetLoadout = loaded::setLoadout,
        )
    }
}
