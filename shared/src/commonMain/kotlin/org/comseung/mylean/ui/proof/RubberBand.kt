package org.comseung.mylean.ui.proof

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * 고무줄 끌림. 안쪽 세로 스크롤이 더 갈 곳이 없을 때(내용이 짧아 아예 스크롤이 안 될 때도) 손가락을 따라 내용이 조금
 * 끌려 오고, 놓으면 튕기듯 제자리로 돌아간다. 멀리 끌수록 덜 따라온다([LIMIT] 에서 멈춘다).
 *
 * 쓰는 쪽은 스크롤하는 수식어보다 **앞(바깥)** 에 붙이고, 그 앞에 `clipToBounds()` 를 둬서 끌린 내용이 옆 칸을 덮지 않게 한다.
 */
@Composable
fun Modifier.rubberBand(): Modifier {
    val limit = with(LocalDensity.current) { LIMIT.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val connection = remember(limit) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 끌려 나온 상태에서 반대로 밀면 내용보다 먼저 제자리로 돌린다.
                if (pull == 0f || source != NestedScrollSource.UserInput || available.y == 0f || sign(available.y) == sign(pull)) {
                    return Offset.Zero
                }
                val before = pull
                pull = if (before > 0f) maxOf(0f, before + available.y) else minOf(0f, before + available.y)
                return Offset(0f, pull - before)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                val resistance = RESISTANCE * (1f - minOf(abs(pull) / limit, 1f))
                pull = (pull + available.y * resistance).coerceIn(-limit, limit)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull == 0f) return Velocity.Zero
                settle()
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pull != 0f) settle()
                return Velocity.Zero
            }

            private suspend fun settle() {
                animate(pull, 0f, animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) { value, _ ->
                    pull = value
                }
            }
        }
    }
    return this.nestedScroll(connection).offset { IntOffset(0, pull.roundToInt()) }
}

/** 가장 멀리 끌리는 거리. */
private val LIMIT = 72.dp

/** 처음 끌 때 손가락을 따라오는 비율. */
private const val RESISTANCE = 0.5f
