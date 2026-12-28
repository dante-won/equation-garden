package org.comseung.mylean.core.game.garden

import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

/**
 * 월드 트리와 월드 지도의 배경에 흩어 놓는 것들의 자리.
 *
 * 화면 설계와 같은 난수(같은 씨앗, 같은 순서)로 만들기 때문에 별, 나뭇잎 뭉치, 꽃, 반딧불이
 * 설계 문서의 그림과 같은 자리에 온다. 자리는 그림 좌표다(트리 340 × 548, 지도 340 × 430).
 */
object Scenery {
    const val TREE_WIDTH = 340f
    const val TREE_HEIGHT = 548f
    const val MAP_WIDTH = 340f
    const val MAP_HEIGHT = 430f

    /** [alpha] 에 하늘의 별 밝기를 곱해 그린다. [delay] 는 깜빡임이 어긋나는 초. */
    data class Star(val x: Float, val y: Float, val radius: Float, val alpha: Float, val delay: Float, val twinkles: Boolean)

    /** 나뭇잎 뭉치 하나. [band] 는 높이에 따른 색 띠: 0 아래, 1 가운데, 2 위. */
    data class Leaf(val x: Float, val y: Float, val radius: Float, val band: Int)

    data class Spot(val x: Float, val y: Float)

    data class Firefly(val x: Float, val y: Float, val delay: Float)

    data class Bush(val x: Float, val y: Float, val radius: Float)

    class Tree(val stars: List<Star>, val leaves: List<Leaf>, val flowers: List<Spot>, val fireflies: List<Firefly>)

    class Map(val bushes: List<Bush>, val fireflies: List<Firefly>)

    /** 설계 그림에 있는 꽃 수. 이보다 많이 피면 따로 뽑은 자리에 이어서 핀다. */
    private const val DESIGN_FLOWERS = 18
    const val MAX_FLOWERS = 150
    private const val MAX_FIREFLIES = 14

    val tree: Tree by lazy {
        val rnd = Lcg(7)
        val stars = List(44) { i ->
            val x = rnd.next() * 340f
            val y = -30f + rnd.next() * 270f
            val r = 0.6f + rnd.next() * 1.1f
            val o = 0.45f + rnd.next() * 0.55f
            val d = rnd.next() * 3f
            Star(x, y, r, o, d, twinkles = i % 3 == 0)
        }
        val leaves = ArrayList<Leaf>()
        leaves += leaf(185f, 190f, 72f)
        repeat(30) {
            val a = rnd.next() * TAU
            val r = 30f + rnd.next() * 118f
            leaves += leaf(185f + cos(a) * r * 0.88f, 188f + sin(a) * r * 0.72f, 22f + rnd.next() * 24f)
        }
        // 우듬지 등불이 앉는 꼭대기의 잎 둘. 설계 그림에는 없던 것이라 난수를 쓰지 않고 자리를 정해 둔다(뒤의 꽃과 반딧불 자리가 그대로다).
        leaves += leaf(206f, 76f, 26f)
        leaves += leaf(236f, 68f, 22f)
        // 아래쪽 뭉치부터 그려야 위쪽 밝은 잎이 덮는다.
        leaves.sortByDescending { it.y }
        val flowers = ArrayList<Spot>()
        repeat(DESIGN_FLOWERS) { flowers += flower(rnd) }
        val fireflies = List(MAX_FIREFLIES) {
            Firefly(14f + rnd.next() * 312f, 278f + rnd.next() * 180f, rnd.next() * 3f)
        }
        val more = Lcg(29)
        repeat(MAX_FLOWERS - DESIGN_FLOWERS) { flowers += flower(more) }
        Tree(stars, leaves, flowers, fireflies)
    }

    val map: Map by lazy {
        val rnd = Lcg(11)
        val bushes = List(9) { Bush(rnd.next() * 340f, 40f + rnd.next() * 380f, 36f + rnd.next() * 34f) }
        val fireflies = List(MAX_FIREFLIES / 2 + 1) {
            Firefly(20f + rnd.next() * 300f, 30f + rnd.next() * 380f, rnd.next() * 3f)
        }
        Map(bushes, fireflies)
    }

    /** 지도에 띄울 반딧불 수. 낮에도 한 마리는 있다. */
    fun mapFireflies(sky: Sky): Int = (sky.fireflies * 0.5f).roundToInt() + 1

    private fun leaf(x: Float, y: Float, r: Float) = Leaf(x, y, r, band = if (y > 230f) 0 else if (y > 165f) 1 else 2)

    private fun flower(rnd: Lcg): Spot {
        val a = rnd.next() * TAU
        val r = 24f + rnd.next() * 104f
        return Spot(182f + cos(a) * r * 0.85f, 196f + sin(a) * r * 0.7f)
    }

    private const val TAU = 6.283f

    /** 화면 설계가 쓴 난수: `sd = sd * 16807 % 2147483647`. */
    private class Lcg(seed: Long) {
        private var state = seed
        fun next(): Float {
            state = state * 16807L % 2147483647L
            return (state.toDouble() / 2147483647.0).toFloat()
        }
    }
}
