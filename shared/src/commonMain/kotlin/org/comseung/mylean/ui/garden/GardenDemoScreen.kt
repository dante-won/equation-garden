package org.comseung.mylean.ui.garden

import org.comseung.mylean.platform.formatText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.SampleGarden
import org.comseung.mylean.core.game.garden.Sky
import org.comseung.mylean.core.game.garden.WorldMap

/**
 * 개발자 메뉴의 정원 미리보기. 화면 설계에 그려진 가짜 진행(여덟 월드, 곱셈 4 / 10)으로
 * 나무와 지도를 띄우고, 시각을 손으로 돌려 네 가지 하늘을 확인한다.
 * 여기서 누른 스테이지는 실제 콘텐츠가 아니라서 열리지 않는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GardenDemoScreen(systemReduceMotion: Boolean, modifier: Modifier = Modifier) {
    var hour by rememberSaveable { mutableFloatStateOf(12f) }
    var still by rememberSaveable { mutableStateOf(systemReduceMotion) }
    var world by rememberSaveable { mutableStateOf<String?>(null) }
    val seconds = rememberTwinkleSeconds(enabled = !still)
    val tree = remember { GardenTree.of(SampleGarden.worlds, SampleGarden.progress) }
    val map = world?.let { WorldMap.of(SampleGarden.worlds, SampleGarden.progress, it) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val h = hour.toInt() % 24
                val m = ((hour - hour.toInt()) * 60).toInt()
                Text(
                    formatText("%d:%02d · %s", h, m, Sky.at(hour).phase.label),
                    modifier = Modifier.weight(1f).testTag("demo:time"),
                )
                for ((label, at) in listOf("새벽" to 6f, "낮" to 12f, "노을" to 18.5f, "밤" to 23f)) {
                    FilterChip(selected = hour == at, onClick = { hour = at }, label = { Text(label) })
                }
            }
            Slider(value = hour, onValueChange = { hour = it }, valueRange = 0f..24f, modifier = Modifier.testTag("demo:hour"))
            FilterChip(
                selected = still,
                onClick = { still = !still },
                label = { Text(if (still) "동작 줄이기: 켬 (멈춤)" else "동작 줄이기: 끔 (깜빡임)") },
                modifier = Modifier.testTag("demo:still"),
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (map == null) {
                GardenScreen(tree, hour, seconds, onPlay = {}, onOpenMap = { world = it }, onOpenGreenhouse = {})
            } else {
                WorldMapScreen(map, SampleGarden.worlds, hour, seconds, onBack = { world = null }, onPlay = {})
            }
        }
    }
}
