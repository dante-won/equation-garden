package org.comseung.mylean.ui.garden

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.comseung.mylean.core.game.garden.GardenTree
import org.comseung.mylean.core.game.garden.LanternState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

/**
 * 정원의 시각. [fixed] 가 있으면(미리보기, 개발자용 시각 돌리기) 그 값이고,
 * 없으면 폰의 시각을 따라가며 30초마다 다시 읽는다. 하늘은 몇 시간에 걸쳐 섞이므로 그보다 잦을 까닭이 없다.
 */
@Composable
fun rememberGardenHour(fixed: Float? = null, clock: () -> Float = ::deviceHour): State<Float> =
    produceState(initialValue = fixed ?: clock(), fixed) {
        if (fixed != null) {
            value = fixed
        } else {
            while (true) {
                value = clock()
                delay(30_000)
            }
        }
    }

/**
 * 깜빡임에 쓰는 흐르는 시간(초). [enabled] 가 꺼져 있으면 null 에 머물러서
 * 별, 반딧불, 등불 고리가 모두 멈춘다. 값은 그리는 단계에서만 읽으므로 화면을 다시 짜지 않는다.
 */
@Composable
fun rememberTwinkleSeconds(enabled: Boolean): State<Float?> {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { seconds.floatValue = (it - start) / 1_000_000_000f }
        }
    }
    return remember(enabled) { derivedStateOf { if (enabled) seconds.floatValue else null } }
}

/** 화면이 바뀌거나 창이 뜰 때의 길이(ms). 움직임은 모두 이 근처의 짧은 값으로 맞춘다. */
const val MOTION_MS = 220

/**
 * 나타날 때 한 번 0 에서 1 로 가는 값. 뜨는 창, 클리어 화면, 별처럼 "나타나는 것"에 쓴다.
 * 값은 그리는 단계(graphicsLayer)에서 읽는다. 동작 줄이기를 켰으면 처음부터 1 이다.
 */
@Composable
fun rememberAppear(key: Any? = Unit, millis: Int = MOTION_MS, delayMillis: Int = 0): State<Float> {
    val reduceMotion = rememberReduceMotion()
    val value = remember(key) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(key) { value.animateTo(1f, tween(millis, delayMillis, FastOutSlowInEasing)) }
    return value.asState()
}

/**
 * 정원으로 돌아왔을 때 한 번 도는 등불 빛. [order] 는 빛이 번질 월드와 차례(0 = 방금 본편을 끝낸 월드, 1 = 새로 열린 월드),
 * [progress] 는 0 에서 1 로 가는 값이다. 끝낸 등불이 먼저 환해지고 이어서 새로 열린 등불이 밝아진다.
 * 끝낸 등불이 없으면 새로 열린 등불이 차례 0 으로 바로 돈다.
 * [opened] 는 그 가운데 새로 열린 월드다. 그 월드로 가는 가지가 빛보다 조금 먼저 줄기 쪽에서부터 자란다.
 */
class LanternFlare(val order: Map<String, Int>, val opened: Set<String>, val progress: State<Float>) {
    /** [world] 의 빛이 지금 얼마나 번졌는지(0~1). 차례가 아니거나 끝났으면 null. */
    fun at(world: String): Float? {
        val start = when (order[world]) {
            0 -> 0f
            1 -> 0.4f
            else -> return null
        }
        val q = (progress.value - start) / 0.6f
        return q.takeIf { it > 0f && it < 1f }
    }

    /**
     * 새로 열린 [world] 로 가는 가지가 얼마나 자랐는지(0~1). 새로 열린 월드가 아니면 null 이다.
     * 빛이 번지는 시간의 앞쪽 60% 동안 자라서, 가지가 등불에 닿을 즈음 빛의 고리가 퍼진다.
     */
    fun grown(world: String): Float? {
        if (world !in opened) return null
        val start = if (order[world] == 1) 0.4f else 0f
        return ((progress.value - start) / 0.36f).coerceIn(0f, 1f)
    }
}

/**
 * 지난번에 본 등불의 상태를 기억했다가, 돌아왔을 때 달라진 등불만 골라 [LanternFlare] 를 한 번 돌린다.
 * 기억은 화면을 떠났다 와도 남는다(rememberSaveable). 동작 줄이기를 켰으면 돌지 않는다.
 *
 * 앱을 새로 켠 때는 견줄 등불 상태가 없다. 그때는 [shown](지난번까지 열린 모습을 보여 준 월드, 저장된 것)과 견주어
 * 그 사이에 열린 월드의 가지만 자라게 한다: 업데이트로 우듬지가 바로 열린 사람도 가지가 자라는 것을 한 번 본다.
 * 보여 준 월드는 [onShown] 으로 다시 저장한다. 둘을 주지 않으면(미리 보기, 테스트) 새로 켠 때에는 아무것도 돌지 않는다.
 */
@Composable
fun rememberLanternFlare(
    tree: GardenTree,
    shown: (suspend () -> Set<String>?)? = null,
    onShown: (suspend (Set<String>) -> Unit)? = null,
): LanternFlare? {
    val reduceMotion = rememberReduceMotion()
    val now = tree.lanterns.joinToString(";") { "${it.id}=${it.state.name}" }
    var seen by rememberSaveable { mutableStateOf<String?>(null) }
    var order by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var opened by remember { mutableStateOf<Set<String>>(emptySet()) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(now) {
        val before = seen?.split(";")?.associate { it.substringBefore("=") to it.substringAfter("=") }
            ?: shown?.let { load ->
                val unseen = tree.unseenOpen(load())
                tree.lanterns.associate { it.id to if (it.id in unseen) LanternState.LOCKED.name else it.state.name }
            }
        seen = now
        onShown?.invoke(tree.openWorlds)
        if (before == null || reduceMotion) return@LaunchedEffect
        val changed = buildMap {
            for (lantern in tree.lanterns) {
                val was = before[lantern.id] ?: continue
                if (was == lantern.state.name) continue
                when {
                    lantern.state == LanternState.DONE -> put(lantern.id, 0)
                    was == LanternState.LOCKED.name -> put(lantern.id, 1)
                }
            }
        }
        if (changed.isEmpty()) return@LaunchedEffect
        // 빛과 가지가 같은 값을 읽으므로 값을 먼저 0 으로 돌려놓고 차례를 바꾼다(다 자란 가지가 한 프레임 비치지 않게).
        progress.snapTo(0f)
        opened = changed.filterValues { it == 1 }.keys
        // 끝낸 등불 없이 새 월드만 열렸으면(부등식 6판이 정수론을 연다) 앞 차례를 비워 두고 기다리지 않는다.
        order = if (0 in changed.values) changed else changed.mapValues { 0 }
        // 화면이 스며들며 뜨는 동안은 기다렸다가 시작한다.
        progress.animateTo(1f, tween(durationMillis = 1700, delayMillis = MOTION_MS + 180, easing = LinearEasing))
    }
    return if (order.isEmpty()) null else remember(order, opened) { LanternFlare(order, opened, progress.asState()) }
}
