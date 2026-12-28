package org.comseung.mylean.core.game.garden

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 하루를 나누는 네 가지 하늘. */
enum class SkyPhase(val label: String) {
    NIGHT("밤"),
    DAWN("새벽"),
    DAY("낮"),
    SUNSET("노을"),
}

/** 해나 달. 자리는 월드 트리의 그림 좌표(340 × 548)다. */
data class Orb(val x: Float, val y: Float, val radius: Float, val color: Int)

/**
 * 어느 시각의 하늘. 색은 `0xRRGGBB` 이다.
 *
 * 화면 설계의 `skyAt` 을 그대로 옮긴 것이라, 같은 시각이면 설계 문서의 그림과 같은 값이 나온다.
 */
data class Sky(
    /** 0 이상 24 미만의 시각. 6.5 는 6시 30분. */
    val hour: Float,
    /** 더 가까운 쪽 하늘의 이름. */
    val phase: SkyPhase,
    /** 하늘 그라데이션의 네 색, 위에서 아래로. 자리는 [GRADIENT_STOPS]. */
    val gradient: List<Int>,
    /** 언덕 세 겹의 색: 먼 언덕, 가까운 언덕, 땅. */
    val hills: List<Int>,
    /** 별의 밝기, 0(안 보임)에서 1. */
    val stars: Float,
    /** 반딧불 수. */
    val fireflies: Int,
    /** 낮의 밝기, 0(밤)에서 1(한낮). 나뭇잎 색을 밝히는 데 쓴다. */
    val daylight: Float,
    val sun: Orb?,
    val moon: Orb?,
) {
    companion object {
        val GRADIENT_STOPS = listOf(0f, 0.4f, 0.78f, 1f)

        /** 하늘 한 가지의 기준값. */
        private class Look(
            val phase: SkyPhase,
            val gradient: List<Int>,
            val hills: List<Int>,
            val stars: Float,
            val fireflies: Int,
            val daylight: Float,
        )

        private val NIGHT = Look(
            SkyPhase.NIGHT,
            listOf(0x0c1230, 0x182250, 0x27356b, 0x3d4d85), listOf(0x1c2450, 0x161d44, 0x10272f), 1f, 14, 0f,
        )
        private val DAWN = Look(
            SkyPhase.DAWN,
            listOf(0x3b3f7a, 0x8a6aa6, 0xf2a7a0, 0xfde2b3), listOf(0x6a5a92, 0x4d4a7c, 0x27484d), 0.3f, 4, 0.4f,
        )
        private val DAY = Look(
            SkyPhase.DAY,
            listOf(0x2f6bb5, 0x5e9bd6, 0xa9d3ee, 0xeef3d6), listOf(0x7fb193, 0x5a9478, 0x2f6a4c), 0f, 0, 1f,
        )
        private val SUNSET = Look(
            SkyPhase.SUNSET,
            listOf(0x2a2757, 0x6b4a86, 0xe98f6e, 0xf9c98a), listOf(0x59407a, 0x3f3768, 0x1f3d42), 0.7f, 8, 0.3f,
        )

        /**
         * 시각별 기준 하늘. 사이 시각에서는 앞뒤 두 하늘이 고르게 섞인다.
         *
         * 새벽 4시 반~8시, 낮 8~16시, 노을 16~20시 반, 그 뒤가 밤이다. **임시값**이라 이 표만 고치면 된다.
         */
        private val KEYS: List<Pair<Float, Look>> = listOf(
            0f to NIGHT, 4.5f to NIGHT, 6f to DAWN, 8f to DAY, 16f to DAY, 18.5f to SUNSET, 20.5f to NIGHT, 24f to NIGHT,
        )

        /** 해가 떠 있는 시간. 이 사이에 하늘을 왼쪽에서 오른쪽으로 건넌다. */
        const val SUNRISE = 5.5f
        const val SUNSET_END = 19.5f
        /** 달이 뜨는 시각. 다음 날 [SUNRISE] 에 진다. */
        const val MOONRISE = 19f

        private val SUN_LOW = 0xffb46a
        private val SUN_HIGH = 0xfff6cf
        private val MOON = 0xfdf1cf

        fun at(hour: Float): Sky {
            val h = ((hour % 24f) + 24f) % 24f
            var i = 0
            while (i < KEYS.size - 2 && h >= KEYS[i + 1].first) i++
            val (h0, a) = KEYS[i]
            val (h1, b) = KEYS[i + 1]
            val t = ((h - h0) / (h1 - h0)).coerceIn(0f, 1f)
            val daylight = lerp(a.daylight, b.daylight, t)
            return Sky(
                hour = h,
                phase = if (t < 0.5f) a.phase else b.phase,
                gradient = a.gradient.indices.map { mix(a.gradient[it], b.gradient[it], t) },
                hills = a.hills.indices.map { mix(a.hills[it], b.hills[it], t) },
                stars = lerp(a.stars, b.stars, t),
                fireflies = lerp(a.fireflies.toFloat(), b.fireflies.toFloat(), t).roundToInt(),
                daylight = daylight,
                sun = if (h > SUNRISE && h < SUNSET_END) {
                    orb((h - SUNRISE) / (SUNSET_END - SUNRISE), 21f, mix(SUN_LOW, SUN_HIGH, (daylight * 1.4f).coerceAtMost(1f)))
                } else null,
                moon = if (h >= MOONRISE || h <= SUNRISE) {
                    orb(((h + 24f - MOONRISE) % 24f) / (24f - MOONRISE + SUNRISE), 18f, MOON)
                } else null,
            )
        }

        /** 하늘을 건너는 길: 왼쪽 아래에서 떠서 가운데에서 가장 높고 오른쪽 아래로 진다. */
        private fun orb(u: Float, radius: Float, color: Int) =
            Orb(x = 24f + u * 292f, y = 300f - sin(PI * u).toFloat() * 248f, radius = radius, color = color)

        private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

        /** `0xRRGGBB` 두 색을 섞는다. */
        fun mix(a: Int, b: Int, t: Float): Int {
            fun channel(shift: Int): Int {
                val x = (a shr shift) and 0xff
                val y = (b shr shift) and 0xff
                return (x + (y - x) * t).roundToInt().coerceIn(0, 255)
            }
            return (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
        }
    }
}
