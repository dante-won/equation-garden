package org.comseung.mylean.core.game.garden

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyTest {

    @Test
    fun theFourReferenceTimesShowTheFourSkies() {
        // 미리보기 네 장의 시각. 각 하늘의 기준 색이 섞이지 않고 그대로 나와야 한다.
        assertEquals(listOf(0x3b3f7a, 0x8a6aa6, 0xf2a7a0, 0xfde2b3), Sky.at(6f).gradient)
        assertEquals(listOf(0x2f6bb5, 0x5e9bd6, 0xa9d3ee, 0xeef3d6), Sky.at(12f).gradient)
        assertEquals(listOf(0x2a2757, 0x6b4a86, 0xe98f6e, 0xf9c98a), Sky.at(18.5f).gradient)
        assertEquals(listOf(0x0c1230, 0x182250, 0x27356b, 0x3d4d85), Sky.at(23f).gradient)
        assertEquals(
            listOf(SkyPhase.DAWN, SkyPhase.DAY, SkyPhase.SUNSET, SkyPhase.NIGHT),
            listOf(6f, 12f, 18.5f, 23f).map { Sky.at(it).phase },
        )
    }

    @Test
    fun boundariesFollowTheTemporaryTable() {
        // 새벽 4시 반~8시, 낮 8~16시, 노을 16~20시 반, 그 뒤가 밤.
        assertEquals(Sky.at(0f).gradient, Sky.at(4.5f).gradient)
        assertTrue(Sky.at(4.6f).gradient != Sky.at(4.5f).gradient)
        assertEquals(Sky.at(8f).gradient, Sky.at(16f).gradient)
        assertTrue(Sky.at(16.1f).gradient != Sky.at(16f).gradient)
        assertEquals(Sky.at(20.5f).gradient, Sky.at(23.9f).gradient)
        assertTrue(Sky.at(20.4f).gradient != Sky.at(20.5f).gradient)
    }

    @Test
    fun coloursBlendHalfwayBetweenTwoSkies() {
        // 7시는 새벽(6시)과 낮(8시)의 한가운데다.
        val sky = Sky.at(7f)
        assertEquals(Sky.mix(0x3b3f7a, 0x2f6bb5, 0.5f), sky.gradient[0])
        assertEquals(0.7f, sky.daylight, 1e-4f)
        assertEquals(0.15f, sky.stars, 1e-4f)
        assertEquals(2, sky.fireflies)
    }

    @Test
    fun starsAndFirefliesGrowWithDarkness() {
        val hours = listOf(12f, 17f, 18.5f, 19.5f, 20.5f)
        val stars = hours.map { Sky.at(it).stars }
        val flies = hours.map { Sky.at(it).fireflies }
        assertEquals(stars.sorted(), stars)
        assertEquals(flies.sorted(), flies)
        assertEquals(0f, stars.first(), 0f)
        assertEquals(1f, stars.last(), 0f)
        assertEquals(0, flies.first())
        assertEquals(14, flies.last())
    }

    @Test
    fun sunCrossesByDayAndMoonByNight() {
        assertNotNull(Sky.at(12f).sun)
        assertNull(Sky.at(12f).moon)
        assertNull(Sky.at(23f).sun)
        assertNotNull(Sky.at(23f).moon)
        // 해는 왼쪽에서 오른쪽으로, 한낮 무렵에 가장 높다(y 가 작을수록 위).
        val morning = Sky.at(7f).sun!!
        val noon = Sky.at(12.5f).sun!!
        val evening = Sky.at(18f).sun!!
        assertTrue(morning.x < noon.x && noon.x < evening.x)
        assertTrue(noon.y < morning.y && noon.y < evening.y)
        assertEquals(52f, noon.y, 0.5f)
        // 달은 자정을 넘어가며 계속 오른쪽으로 간다.
        val before = Sky.at(23f).moon!!
        val after = Sky.at(2f).moon!!
        assertTrue(before.x < after.x)
        // 해 질 녘에는 해와 달이 잠깐 함께 떠 있다.
        assertNotNull(Sky.at(19.25f).sun)
        assertNotNull(Sky.at(19.25f).moon)
    }

    @Test
    fun hoursWrapAroundTheDay() {
        assertEquals(Sky.at(1f), Sky.at(25f))
        assertEquals(Sky.at(23f), Sky.at(-1f))
    }

    @Test
    fun sceneryIsTheSameEveryTime() {
        // 화면 설계와 같은 난수라서 첫 별의 자리가 정해져 있다: 7 * 16807 / 2147483647 * 340.
        val first = Scenery.tree.stars.first()
        assertEquals(7.0 * 16807.0 / 2147483647.0 * 340.0, first.x.toDouble(), 1e-3)
        assertEquals(44, Scenery.tree.stars.size)
        assertEquals(33, Scenery.tree.leaves.size)
        assertEquals(Scenery.MAX_FLOWERS, Scenery.tree.flowers.size)
        assertEquals(14, Scenery.tree.fireflies.size)
        assertEquals(Scenery.tree.leaves.sortedByDescending { it.y }, Scenery.tree.leaves)
        assertEquals(1, Scenery.mapFireflies(Sky.at(12f)))
        assertEquals(8, Scenery.mapFireflies(Sky.at(23f)))
    }
}
