package org.comseung.mylean.core.game.garden

import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.Worlds
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldMapTest {

    private val worlds = SampleGarden.worlds
    private val mul = WorldMap.of(worlds, SampleGarden.progress, "mul")!!

    @Test
    fun multiplicationMapMatchesTheScreenDesign() {
        assertEquals("곱셈", mul.name)
        assertEquals(10, mul.lanterns.size)
        assertEquals(4 to 3, mul.cleared to mul.stars)
        // 아래에서 위로, 좌우로 오가며 38.5 씩 오른다.
        assertEquals(104f to 398f, mul.lanterns[0].x to mul.lanterns[0].y)
        assertEquals(236f to 359.5f, mul.lanterns[1].x to mul.lanterns[1].y)
        assertEquals(236f to 51.5f, mul.lanterns[9].x to mul.lanterns[9].y)
        assertEquals(
            List(4) { LanternState.DONE } + LanternState.NOW + List(5) { LanternState.LOCKED },
            mul.lanterns.map { it.state },
        )
        // 연습은 작은 등불, 보스는 큰 등불.
        assertEquals(listOf(16f, 16f, 16f, 13f, 16f, 13f, 13f, 16f, 16f, 21f), mul.lanterns.map { it.radius })
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "보스"), mul.lanterns.map { it.glyph })
        assertEquals("완전제곱", mul.lanterns.last().label)
        assertEquals(listOf(1, 0, 1, 1), mul.lanterns.take(4).map { it.stars })
        assertEquals("mul.5", mul.focus)
    }

    @Test
    fun previewTellsWhatClearingTheStageGives() {
        val preview = mul.preview(worlds, "mul.5")!!
        assertEquals("5 · 순서 바꾸기", preview.title)
        assertEquals("a * b = b * a", preview.target)
        assertEquals(listOf("6수로 풀 수 있습니다", "보상 mul_comm"), preview.facts)
        assertEquals("시작", preview.action)
        assertTrue(preview.canStart)

        val cleared = mul.preview(worlds, "mul.1")!!
        assertEquals("다시 하기", cleared.action)
        assertTrue(cleared.canStart)

        val boss = mul.preview(worlds, "mul.10")!!
        assertEquals("보스 · 완전제곱", boss.title)
        assertEquals(listOf("8수로 풀 수 있습니다", "보상 「정돈」 5칸", "열림 거듭제곱"), boss.facts)
        assertFalse(boss.canStart)
        assertEquals("앞 스테이지를 먼저 깨세요", boss.action)

        assertNull(mul.preview(worlds, "nope"))
    }

    @Test
    fun challengeStageWaitsAboveTheBoss() {
        val add = WorldMap.of(worlds, SampleGarden.progress, "add")!!
        assertEquals(9, add.lanterns.size)
        assertEquals(8, add.mainCount)
        val challenge = add.lanterns.last()
        assertEquals("✦", challenge.glyph)
        assertEquals("2 + 2 = 4", challenge.label)
        // 보스를 깼으니 열려 있다.
        assertEquals(LanternState.OPEN, challenge.state)
        assertTrue(challenge.y < add.lanterns[7].y)
        assertEquals("도전 ✦ · 2 + 2 = 4", add.preview(worlds, challenge.stage.id)!!.title)
        // 다 깬 월드는 보스를 띄운다.
        assertEquals("add.8", add.focus)

        val early = WorldMap.of(worlds, GardenProgress.provisional(worlds, mapOf("seed.6" to 1, "add.1" to 3)), "add")!!
        assertEquals(LanternState.LOCKED, early.lanterns.last().state)
        assertEquals("보스를 먼저 깨세요", early.preview(worlds, "add.c1")!!.action)
        assertEquals(LanternState.NOW, early.lanterns[1].state)
    }

    /** 머리글의 "깬 판 / 전체"는 별과 같은 범위(도전 판 포함)로 센다. 본줄기만 세면 "9 / 9 · 별 10"이 됐다 */
    @Test
    fun headerCountsTheChallengeStageLikeTheStarsDo() {
        val all = worlds.stages.filter { it.world == "add" }.associate { it.id to 1 }
        val add = WorldMap.of(worlds, GardenProgress.provisional(worlds, mapOf("seed.6" to 1) + all), "add")!!
        assertEquals(9, add.lanterns.size)
        assertEquals(9 to 9, add.cleared to add.stars)
    }

    @Test
    fun shortWorldsAreCentredAndLockedWorldsStayDark() {
        val seed = WorldMap.of(worlds, SampleGarden.progress, "seed")!!
        assertEquals(6, seed.lanterns.size)
        val top = seed.lanterns.last().y
        val bottom = seed.lanterns.first().y
        assertEquals(58f, (bottom - top) / 5, 1e-3f)
        assertEquals((398f + 51.5f) / 2, (top + bottom) / 2, 1e-3f)

        val pow = WorldMap.of(worlds, SampleGarden.progress, "pow")!!
        assertTrue(pow.lanterns.all { it.state == LanternState.LOCKED })
        assertFalse(pow.preview(worlds, pow.focus)!!.canStart)
        // 잠긴 월드도 지도는 열린다. 첫 판부터 보이고, 시작 단추는 까닭을 적은 채 꺼져 있다.
        assertTrue(pow.worldLocked)
        assertEquals(pow.lanterns.first().stage.id, pow.focus)
        assertTrue(pow.lanterns.all { pow.preview(worlds, it.stage.id)!!.let { p -> !p.canStart && p.action == "아직 잠긴 월드입니다" } })
        assertFalse(mul.worldLocked)
        assertFalse(seed.worldLocked)

        assertNull(WorldMap.of(worlds, SampleGarden.progress, "nowhere"))
    }

    @Test
    fun namesLoseTheirKindPrefix() {
        assertEquals("뒤엉킨 덩굴", WorldMap.shortName("보스: 뒤엉킨 덩굴"))
        assertEquals("1이 앞에 와도", WorldMap.shortName("연습: 1이 앞에 와도"))
        assertEquals("순서 바꾸기", WorldMap.shortName("순서 바꾸기"))
    }

    /** 회귀: "모든 스테이지 열기"를 켠 새 게임에서 지도의 4번을 실제로 시작할 수 있어야 한다. */
    @Test
    fun unlockAllOpensEveryStageOnTheMap() {
        val seed = worlds.worlds.first()
        val fourth = seed.stages[3]

        val fresh = GardenProgress.of(worlds, Progress.compute(worlds, emptyList()))
        val locked = WorldMap.of(worlds, fresh, seed.id)!!
        assertEquals(LanternState.NOW, locked.lanterns[0].state)
        assertEquals(LanternState.LOCKED, locked.lanterns[3].state)
        assertFalse(locked.preview(worlds, fourth)!!.canStart)

        val unlocked = GardenProgress.of(worlds, Progress.compute(worlds, emptyList(), unlockAll = true))
        val open = WorldMap.of(worlds, unlocked, seed.id)!!
        assertEquals(LanternState.NOW, open.lanterns[0].state)
        assertTrue(open.lanterns.drop(1).all { it.state == LanternState.OPEN })
        val preview = open.preview(worlds, fourth)!!
        assertTrue(preview.canStart)
        assertEquals("시작", preview.action)
        // 잠금만 푼다. 별과 카드는 그대로다.
        assertEquals(0, open.stars)
        assertEquals(fresh.cardCount, unlocked.cardCount)
        // 다른 월드도 지도에서 바로 시작할 수 있다.
        for (world in worlds.worlds) {
            val map = WorldMap.of(worlds, unlocked, world.id)!!
            assertTrue(world.id, map.lanterns.all { map.preview(worlds, it.stage.id)!!.canStart })
        }
    }

    /** 판이 많은 월드는 간격을 좁히지 않고 그림을 늘린다. 열 판 월드는 그대로다 */
    @Test
    fun longWorldsGrowTheMapInsteadOfCrowdingTheLanterns() {
        assertEquals(Scenery.MAP_HEIGHT, mul.height)
        val real = Worlds.decode(File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText())
        for (world in real.worlds) {
            val map = WorldMap.of(real, GardenProgress.provisional(real, emptyMap()), world.id)!!
            val ys = map.lanterns.map { it.y }
            for (i in 1 until ys.size) assertTrue(world.id, ys[i - 1] - ys[i] >= WorldMap.MIN_STEP - 1e-3f)
            // 맨 위 등불은 늘 같은 자리 아래에 있고, 맨 아래 등불은 그림 안에 있다.
            assertTrue(world.id, ys.last() >= 51.5f - 1e-3f)
            assertTrue(world.id, ys.first() <= map.height - 32f + 1e-3f)
            assertTrue(world.id, map.height >= Scenery.MAP_HEIGHT)
        }
        // 가장 긴 월드는 곱셈이다(본줄기 13판과 도전 5판).
        val long = WorldMap.of(real, GardenProgress.provisional(real, emptyMap()), "mul")!!
        assertEquals(18, long.lanterns.size)
        assertEquals(Scenery.MAP_HEIGHT + (17 * WorldMap.MIN_STEP - (398f - 51.5f)), long.height, 1e-3f)
        assertEquals(51.5f, long.lanterns.last().y, 1e-3f)
    }

    /** 진행 기록에서 온 열림 상태는 별만 보고 어림한 것과 평소에는 같다. */
    @Test
    fun recordedProgressAgreesWithTheProvisionalGuess() {
        val guessed = WorldMap.of(worlds, SampleGarden.progress, "mul")!!
        val records = SampleGarden.progress.stars.map { (id, stars) ->
            StageRecord(id, moves = 1, hintUsed = stars == 0, script = emptyList(), contentVersion = worlds.contentVersion, clearedAt = 0)
        }
        val computed = WorldMap.of(worlds, GardenProgress.of(worlds, Progress.compute(worlds, records)), "mul")!!
        assertEquals(guessed.lanterns.map { it.state }, computed.lanterns.map { it.state })
    }

    /** 같은 회귀를 앱에 실제로 들어가는 `worlds.json` 의 씨앗 월드 4번으로. */
    @Test
    fun unlockAllStartsSeedFourInTheRealContent() {
        val real = Worlds.decode(File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText())
        val seed = real.worlds.first { it.id == "seed" }
        val four = seed.stages[3]
        fun preview(unlockAll: Boolean) =
            WorldMap.of(real, GardenProgress.of(real, Progress.compute(real, emptyList(), unlockAll = unlockAll)), "seed")!!.preview(real, four)!!
        assertFalse(preview(unlockAll = false).canStart)
        assertTrue(preview(unlockAll = true).canStart)
        assertEquals("시작", preview(unlockAll = true).action)
    }

    /**
     * 제한 모드의 표시는 판 등불에 달리고, 스위치가 꺼져 있어도 남는다. 머리 줄의 숫자(깬 판, 별)는 바뀌지 않는다.
     * 스위치를 켠 지도의 시트는 기준 수, 내 제한 기록, 쓸 수 있는 카드의 수를 적는다.
     */
    @Test
    fun restrictedMarksHangOnTheStageLanterns() {
        val marks = mapOf(
            "mul.1" to org.comseung.mylean.core.model.progress.RestrictedRun(4, org.comseung.mylean.core.model.progress.RestrictedMark.PAR),
            "mul.2" to org.comseung.mylean.core.model.progress.RestrictedRun(9, org.comseung.mylean.core.model.progress.RestrictedMark.CLEARED),
        )
        val progress = SampleGarden.progress.copy(restricted = marks)
        val off = WorldMap.of(worlds, progress, "mul")!!
        assertEquals(
            listOf(org.comseung.mylean.core.model.progress.RestrictedMark.PAR, org.comseung.mylean.core.model.progress.RestrictedMark.CLEARED, org.comseung.mylean.core.model.progress.RestrictedMark.NONE),
            off.lanterns.take(3).map { it.mark },
        )
        assertEquals(mul.cleared to mul.stars, off.cleared to off.stars)
        assertEquals(mul.lanterns.map { it.state }, off.lanterns.map { it.state })
        // 꺼져 있으면 시트는 그대로다.
        assertEquals(mul.preview(worlds, "mul.1"), off.preview(worlds, "mul.1"))

        val on = WorldMap.of(worlds, progress, "mul", restrictedMode = true)!!
        val stage = worlds.stages.first { it.id == "mul.2" }
        val kit = "카드 ${stage.cards.size}장"
        assertEquals(listOf("기준 ${stage.par}수", "내 기록 9수 ◇", kit), on.preview(worlds, "mul.2")!!.facts)
        assertEquals("제한 모드로 풀기", on.preview(worlds, "mul.2")!!.action)
        assertEquals("내 기록 4수 ◆", on.preview(worlds, "mul.1")!!.facts[1])
        // 아직 깨지 않은 판: 제한 기록 줄이 없고 보상은 그대로 적는다. 잠긴 판은 까닭을 그대로 적는다.
        val next = on.preview(worlds, "mul.5")!!
        assertEquals("기준 6수", next.facts.first())
        assertEquals("보상 mul_comm", next.facts.last())
        assertEquals("제한 모드로 풀기", next.action)
        assertEquals("앞 스테이지를 먼저 깨세요", on.preview(worlds, "mul.6")!!.action)
        assertFalse(on.preview(worlds, "mul.6")!!.canStart)
    }
}
