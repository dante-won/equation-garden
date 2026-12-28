package org.comseung.mylean.ui.garden

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.SampleGarden
import org.comseung.mylean.core.game.garden.WorldMap
import org.comseung.mylean.core.ui.GardenTheme

/*
 * 시각을 바꾼 미리보기 네 장씩. 화면 설계의 슬라이더를 6시, 12시, 18시 30분, 23시에 둔 그림과 같아야 한다.
 * 데이터는 설계에 그려진 가짜 진행(SampleGarden)이고, 미리보기는 멈춘 그림이다.
 */

private const val PHONE = "spec:width=360dp,height=688dp"

@Composable
private fun TreeAt(hour: Float) {
    val tree = remember { GardenTree.of(SampleGarden.worlds, SampleGarden.progress) }
    val still = remember { mutableStateOf<Float?>(null) }
    GardenTheme { GardenScreen(tree, hour, still, onPlay = {}, onOpenMap = {}, onOpenGreenhouse = {}) }
}

@Composable
private fun MapAt(hour: Float) {
    val map = remember { WorldMap.of(SampleGarden.worlds, SampleGarden.progress, "mul")!! }
    val still = remember { mutableStateOf<Float?>(null) }
    GardenTheme { WorldMapScreen(map, SampleGarden.worlds, hour, still, onBack = {}, onPlay = {}) }
}

@Preview(name = "월드 트리 · 새벽 6:00", group = "월드 트리", device = PHONE)
@Composable
private fun TreeDawn() = TreeAt(6f)

@Preview(name = "월드 트리 · 낮 12:00", group = "월드 트리", device = PHONE)
@Composable
private fun TreeDay() = TreeAt(12f)

@Preview(name = "월드 트리 · 노을 18:30", group = "월드 트리", device = PHONE)
@Composable
private fun TreeSunset() = TreeAt(18.5f)

@Preview(name = "월드 트리 · 밤 23:00", group = "월드 트리", device = PHONE)
@Composable
private fun TreeNight() = TreeAt(23f)

@Preview(name = "월드 지도 · 새벽 6:00", group = "월드 지도", device = PHONE)
@Composable
private fun MapDawn() = MapAt(6f)

@Preview(name = "월드 지도 · 낮 12:00", group = "월드 지도", device = PHONE)
@Composable
private fun MapDay() = MapAt(12f)

@Preview(name = "월드 지도 · 노을 18:30", group = "월드 지도", device = PHONE)
@Composable
private fun MapSunset() = MapAt(18.5f)

@Preview(name = "월드 지도 · 밤 23:00", group = "월드 지도", device = PHONE)
@Composable
private fun MapNight() = MapAt(23f)
