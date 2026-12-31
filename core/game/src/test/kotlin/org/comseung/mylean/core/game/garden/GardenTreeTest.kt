package org.comseung.mylean.core.game.garden

import java.io.File
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.Tree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class GardenTreeTest {

    private val sample = GardenTree.of(SampleGarden.worlds, SampleGarden.progress)

    private fun GardenTree.state(id: String) = lanterns.first { it.id == id }.state
    private fun GardenTree.caption(id: String) = lanterns.first { it.id == id }.caption

    @Test
    fun sampleGardenMatchesTheScreenDesign() {
        // 화면 설계의 그림: 씨앗 ★5, 덧셈 ★5, 곱셈 4 / 10, 함의 숲 0 / 6, 나머지는 잠김.
        // 설계보다 뒤에 생긴 우듬지, 뺄셈, 순서, 짝과 홀, 뺄셈과 순서는 이 정원에 없는 월드라 "준비 중" 자리로 걸린다. 앞 월드가 셋이면 개수만 적는다.
        assertEquals(
            listOf(
                "씨앗" to "★ 5", "덧셈" to "★ 5", "곱셈" to "4 / 10", "거듭제곱" to "곱셈 후",
                "함의 숲" to "0 / 6", "소거" to "함의 숲 후", "부등식" to "소거 후", "정수" to "곱셈+소거",
                "우듬지" to "월드 3곳 후", "뺄셈" to "준비 중", "순서" to "부등식+거듭제곱",
                "짝과 홀" to "정수+순서", "뺄셈과 순서" to "뺄셈+순서",
            ),
            sample.lanterns.map { it.name to it.caption },
        )
        assertEquals(
            listOf(
                LanternState.DONE, LanternState.DONE, LanternState.NOW, LanternState.LOCKED,
                LanternState.OPEN, LanternState.LOCKED, LanternState.LOCKED, LanternState.LOCKED,
                LanternState.LOCKED, LanternState.LOCKED, LanternState.LOCKED, LanternState.LOCKED, LanternState.LOCKED,
            ),
            sample.lanterns.map { it.state },
        )
        assertEquals(18, sample.flowers)
        assertEquals(13, sample.totalStars)
        assertEquals(3, sample.tidySlots)
        assertTrue(sample.greenhouseOpen)
        assertEquals("mul", sample.focus)
        val mul = sample.summaries.getValue("mul")
        assertEquals("순서 바꾸기", mul.next?.name)
        assertEquals(4 to 10, mul.cleared to mul.total)
    }

    @Test
    fun lanternsHangWhereTheDesignDrewThem() {
        assertEquals(
            listOf(
                170f to 452f, 170f to 352f, 140f to 238f, 160f to 96f, 262f to 300f, 290f to 206f, 286f to 110f, 220f to 168f,
                222f to 44f, 76f to 300f, 318f to 28f, 60f to 92f, 56f to 200f,
            ),
            sample.lanterns.map { it.x to it.y },
        )
    }

    @Test
    fun aFreshGardenLightsOnlyTheSeedWorld() {
        val tree = GardenTree.of(SampleGarden.worlds, GardenProgress.provisional(SampleGarden.worlds, emptyMap()))
        assertEquals(LanternState.NOW, tree.state("seed"))
        assertEquals("0 / 6", tree.caption("seed"))
        assertTrue(tree.lanterns.drop(1).all { it.state == LanternState.LOCKED })
        assertEquals("씨앗 후", tree.caption("add"))
        assertEquals(0, tree.flowers)
        assertFalse(tree.greenhouseOpen)
        assertEquals("seed", tree.focus)
        assertEquals("씨앗 월드를 끝내면 열립니다.", tree.summaries.getValue("add").lockedReason)
        assertNull(tree.summaries.getValue("add").next)
        assertEquals("seed.1", tree.summaries.getValue("seed").next?.id)
    }

    @Test
    fun aWorldOpensOnlyWhenEveryRequiredBossIsCleared() {
        val worlds = SampleGarden.worlds
        val all = worlds.stages.filter { it.world in setOf("seed", "add", "mul", "implication") }.associate { it.id to 1 }
        // 곱셈과 함의 숲을 끝내도 소거 보스가 남았으면 정수 월드는 잠겨 있다.
        val before = GardenTree.of(worlds, GardenProgress.provisional(worlds, all))
        assertEquals(LanternState.LOCKED, before.state("integer"))
        assertEquals(LanternState.NOW, before.state("pow"))
        assertEquals(LanternState.OPEN, before.state("cancel"))
        val cancel = worlds.stages.filter { it.world == "cancel" }.associate { it.id to 1 }
        val after = GardenTree.of(worlds, GardenProgress.provisional(worlds, all + cancel))
        assertEquals(LanternState.DONE, after.state("cancel"))
        assertTrue(after.state("integer") != LanternState.LOCKED)
    }

    @Test
    fun openWorldsComeFromTheProgressNotFromTheTree() {
        // 8단계의 계산이 무엇을 열었다고 하든 그대로 따른다.
        val forced = SampleGarden.progress.copy(openWorlds = setOf("seed"))
        val tree = GardenTree.of(SampleGarden.worlds, forced)
        assertEquals(LanternState.LOCKED, tree.state("mul"))
        assertEquals(LanternState.DONE, tree.state("seed"))
        assertFalse(tree.greenhouseOpen)
    }

    @Test
    fun realContentHangsItsWorldsAndKeepsTheRestAsPlanned() {
        val real = realWorlds()
        val fresh = GardenTree.of(real, GardenProgress.provisional(real, emptyMap()))
        // 입문(뿌리) + 설계의 여덟 자리 + 나무 꼭대기의 우듬지 + 1.5 의 뺄셈과 순서 + 1.7 의 짝과 홀, 뺄셈과 순서.
        assertEquals(14, fresh.lanterns.size)
        assertEquals(
            listOf("intro", "seed", "add", "mul", "pow", "implication", "cancel", "inequality", "integer", "canopy", "sub", "order", "parity", "suborder"),
            fresh.lanterns.filter { it.playable }.map { it.id },
        )
        // 우듬지는 거듭제곱, 부등식, 정수론의 보스를 모두 깨야 열린다. 등불 밑에는 개수만, 시트에는 이름을 다 적는다.
        assertEquals("월드 3곳 후", fresh.caption("canopy"))
        assertEquals("거듭제곱, 부등식, 정수론 월드를 모두 끝내면 열립니다.", fresh.summaries.getValue("canopy").lockedReason)
        // 등불 밑의 글은 남은 월드만 센다. 까닭 글은 여는 조건을 그대로 다 적는다.
        fun after(vararg worlds: String): GardenTree {
            val records = real.worlds.filter { it.id in worlds }.flatMap { it.stages }.map { id ->
                StageRecord(id, moves = 1, hintUsed = false, script = emptyList(), contentVersion = real.contentVersion, clearedAt = 0)
            }
            return GardenTree.of(real, GardenProgress.of(real, Progress.compute(real, records)))
        }
        val one = after("intro", "seed", "add", "mul", "pow")
        assertEquals("부등식 후", one.caption("integer"))
        assertEquals("부등식+정수론", one.caption("canopy"))
        val two = after("intro", "seed", "add", "mul", "pow", "implication", "cancel", "inequality")
        assertEquals("0 / 12", two.caption("integer"))
        assertEquals("정수론 후", two.caption("canopy"))
        assertEquals("거듭제곱, 부등식, 정수론 월드를 모두 끝내면 열립니다.", two.summaries.getValue("canopy").lockedReason)
        // 앱을 새로 켰을 때 가지가 자랄 월드. 기록이 없던 진행(1.3 까지)은 한 판이라도 깬 월드를 본 것으로 친다.
        assertEquals(emptySet<String>(), fresh.unseenOpen(null))
        assertEquals(setOf("implication", "sub"), one.unseenOpen(null))
        val all = after(*real.worlds.map { it.id }.filter { it != "canopy" }.toTypedArray())
        assertEquals(setOf("canopy"), all.unseenOpen(null))
        assertEquals(emptySet<String>(), all.unseenOpen(all.openWorlds))
        assertEquals(setOf("canopy", "integer"), all.unseenOpen(all.openWorlds - "canopy" - "integer"))
        assertEquals(262f to 472f, fresh.lanterns.first().let { it.x to it.y })
        assertEquals(LanternState.NOW, fresh.state("intro"))
        assertEquals("0 / 5", fresh.caption("intro"))
        assertEquals("입문 후", fresh.caption("seed"))
        assertEquals("intro", fresh.focus)
        assertEquals("덧셈 후", fresh.caption("mul"))
        assertEquals("곱셈+부등식", fresh.caption("integer"))

        // 입문 보스를 깨면 씨앗이, 씨앗 보스를 깨면 덧셈이 열리고, 덧셈 보스를 깨면 온실에 불이 들어온다.
        val introDone = real.stages.filter { it.world == "intro" }.associate { it.id to 1 }
        assertEquals(LanternState.NOW, GardenTree.of(real, GardenProgress.provisional(real, introDone)).state("seed"))
        val seedDone = introDone + real.stages.filter { it.world == "seed" }.associate { it.id to 1 }
        val second = GardenTree.of(real, GardenProgress.provisional(real, seedDone))
        assertEquals(LanternState.DONE, second.state("seed"))
        assertEquals(LanternState.NOW, second.state("add"))
        assertEquals("0 / 11", second.caption("add"))
        assertEquals(10, second.flowers)
        assertFalse(second.greenhouseOpen)

        val everything = real.stages.associate { it.id to 1 }
        val done = GardenProgress.provisional(real, everything)
        val last = GardenTree.of(real, done)
        assertEquals(LanternState.DONE, last.state("add"))
        assertEquals("★ 16", last.caption("add"))
        assertTrue(last.greenhouseOpen)
        assertEquals(3, last.tidySlots)
        // 꽃은 그 나무에서 깬 판마다 하나다. 대수 나무의 판은 대수 나무에 핀다.
        val algebraStages = real.stages.count { real.treeOf(it) == TreeLayout.ALGEBRA }
        val logicStages = real.stages.count { real.treeOf(it) == TreeLayout.LOGIC }
        // 표 월드(자연수+)의 판은 자연수 나무에 피지 않는다. 표는 정원 지도에 따로 선다.
        val boardStages = real.worlds.filter { it.board }.sumOf { it.stages.size }
        assertEquals(133, boardStages)
        val primeStages = real.stages.count { real.treeOf(it) == TreeLayout.PRIME }
        assertEquals(40, primeStages)
        val linearStages = real.stages.count { real.treeOf(it) == TreeLayout.LINEAR }
        assertEquals(50, linearStages)
        val calculusStages = real.stages.count { real.treeOf(it) == TreeLayout.CALCULUS }
        assertEquals(42, calculusStages)
        val probStages = real.stages.count { real.treeOf(it) == TreeLayout.PROB }
        assertEquals(71, probStages)
        val realStages = real.stages.count { real.treeOf(it) == TreeLayout.REAL }
        assertEquals(139, realStages)
        assertEquals(real.stages.size - algebraStages - logicStages - primeStages - linearStages - calculusStages - probStages - realStages - boardStages, last.flowers)
        assertEquals(realStages, GardenTree.of(real, done, TreeLayout.REAL).flowers)
        assertEquals(probStages, GardenTree.of(real, done, TreeLayout.PROB).flowers)
        assertEquals(calculusStages, GardenTree.of(real, done, TreeLayout.CALCULUS).flowers)
        assertEquals(linearStages, GardenTree.of(real, done, TreeLayout.LINEAR).flowers)
        assertEquals(primeStages, GardenTree.of(real, done, TreeLayout.PRIME).flowers)
        assertEquals(null, last.lanterns.firstOrNull { it.id == "np1" })
        val board = last.boards.single()
        assertEquals(listOf("np1", "자연수+", true, 133, 133, 133, 14, 14), listOf(board.id, board.name, board.open, board.cleared, board.total, board.stars, board.gatesDone, board.gates))
        assertEquals(algebraStages, GardenTree.of(real, done, TreeLayout.ALGEBRA).flowers)
        assertEquals(100, logicStages)
        assertEquals(logicStages, GardenTree.of(real, done, TreeLayout.LOGIC).flowers)
        assertEquals(LanternState.DONE, last.state("canopy"))
        assertEquals("★ 12", last.caption("canopy"))
        assertEquals(LanternState.DONE, last.state("cancel"))
        assertEquals(LanternState.DONE, last.state("mul"))
        assertEquals(LanternState.DONE, last.state("implication"))
        assertEquals("★ 18", last.caption("mul"))
        assertEquals(LanternState.DONE, last.state("pow"))
        assertEquals("★ 20", last.caption("pow"))
        // 정수론도 콘텐츠가 있다. 다 깼으니 나무에서도 끝난 등불이다.
        assertTrue("integer" in done.openWorlds)
        assertEquals(LanternState.DONE, last.state("integer"))
        assertTrue(last.lanterns.first { it.id == "integer" }.playable)

        // 다 깬 나무에는 남은 도전 판이 없다.
        assertTrue(last.lanterns.all { it.challengeCaption.isEmpty() })
        assertEquals(0, last.summaries.getValue("add").challengesLeft)

        // 덧셈 보스까지만 깨면 곱셈 등불이 지금 할 곳이 된다.
        val addDone = seedDone + real.stages.filter { it.world == "add" && it.kind != org.comseung.mylean.core.model.StageKind.CHALLENGE }.associate { it.id to 1 }
        val third = GardenTree.of(real, GardenProgress.provisional(real, addDone))
        // 덧셈 등불은 다 켜졌지만 도전 판 다섯이 남았다. 등불 아래와 시트가 그것을 알린다.
        assertEquals(LanternState.DONE, third.state("add"))
        assertEquals("★ 11", third.caption("add"))
        assertEquals("✦ 5 남음", third.lanterns.first { it.id == "add" }.challengeCaption)
        assertEquals(5, third.summaries.getValue("add").challengesLeft)
        // 본편이 남은 월드와 잠긴 월드에는 적지 않는다(도전 판은 본편 뒤에 열린다).
        assertEquals("", third.lanterns.first { it.id == "mul" }.challengeCaption)
        assertEquals(0, third.summaries.getValue("mul").challengesLeft)
        assertEquals("", second.lanterns.first { it.id == "add" }.challengeCaption)
        // 보스까지 깬 월드에 새 판이 끼어들면(덧셈 5를 안 깬 것으로 흉내 낸다) 수가 줄어 보이는 까닭을 등불 아래와 시트가 알린다.
        val grown = GardenTree.of(real, GardenProgress.provisional(real, addDone - "add.5"))
        assertEquals("10 / 11", grown.caption("add"))
        assertEquals("새 판 1", grown.lanterns.first { it.id == "add" }.newCaption)
        assertEquals(1, grown.summaries.getValue("add").newStages)
        // 보스를 깼으니 도전 판 다섯도 열려 있다. 수가 줄어든 월드에서도 세고, 등불 아래 한 줄에 새 판과 함께 적는다.
        assertEquals(5, grown.summaries.getValue("add").challengesLeft)
        assertEquals("✦ 5 남음", grown.lanterns.first { it.id == "add" }.challengeCaption)
        assertEquals("새 판 1 · ✦ 5", grown.lanterns.first { it.id == "add" }.extraCaption)
        // 지도 안에서 열려 있는 도전 판 수와 같다.
        val grownMap = WorldMap.of(real, GardenProgress.provisional(real, addDone - "add.5"), "add")!!
        assertEquals(5, grownMap.lanterns.count { it.stage.kind == org.comseung.mylean.core.model.StageKind.CHALLENGE && it.state == LanternState.OPEN })
        // 도전 판을 깨면 그만큼 준다. 다 깨면 새 판만 남는다.
        val oneDown = GardenTree.of(real, GardenProgress.provisional(real, addDone - "add.5" + ("add.c1" to 1)))
        assertEquals("새 판 1 · ✦ 4", oneDown.lanterns.first { it.id == "add" }.extraCaption)
        assertEquals(4, oneDown.summaries.getValue("add").challengesLeft)
        val noneLeft = GardenTree.of(real, GardenProgress.provisional(real, everything - "add.5"))
        assertEquals("새 판 1", noneLeft.lanterns.first { it.id == "add" }.extraCaption)
        assertEquals(0, noneLeft.summaries.getValue("add").challengesLeft)
        // 하나만 있을 때는 그것만 적는다.
        assertEquals("✦ 5 남음", third.lanterns.first { it.id == "add" }.extraCaption)
        assertEquals("", third.lanterns.first { it.id == "mul" }.extraCaption)
        assertEquals("add.5", grown.summaries.getValue("add").next?.id)
        // 보스 뒤에 끼운 판(「정돈」 연습 판)도 같다: 보스를 깬 사람에게 "새 판 1"로 뜨고, 도전 판은 열린 채로 남는다.
        val practice = GardenTree.of(real, GardenProgress.provisional(real, addDone - "add.tidy"))
        assertEquals("10 / 11", practice.caption("add"))
        assertEquals("새 판 1", practice.lanterns.first { it.id == "add" }.newCaption)
        assertEquals("새 판 1 · ✦ 5", practice.lanterns.first { it.id == "add" }.extraCaption)
        assertEquals("add.tidy", practice.summaries.getValue("add").next?.id)
        assertEquals(LanternState.NOW, practice.state("mul"))
        val practiceMap = WorldMap.of(real, GardenProgress.provisional(real, addDone - "add.tidy"), "add")!!
        assertEquals(LanternState.NOW, practiceMap.lanterns.first { it.stage.id == "add.tidy" }.state)
        assertEquals(LanternState.OPEN, practiceMap.lanterns.first { it.stage.id == "add.c1" }.state)
        // 새 판이 생긴 월드도 밝히지만, 처음 띄우는 것은 하던 월드다(여기서는 아직 시작하지 않은 곱셈).
        assertEquals(LanternState.NOW, grown.state("add"))
        assertEquals(LanternState.NOW, grown.state("mul"))
        assertEquals("mul", grown.focus)
        // 다 깬 사람에게는 새 판이 생긴 월드를 띄운다.
        val allButOne = GardenTree.of(real, GardenProgress.provisional(real, everything - "add.5"))
        assertEquals("add", allButOne.focus)
        assertEquals("add.5", allButOne.summaries.getValue("add").next?.id)
        // 보스를 아직 못 깬 월드와 다 깬 월드에는 적지 않는다.
        assertTrue(third.lanterns.all { it.newCaption.isEmpty() })
        assertEquals(0, second.summaries.getValue("add").newStages)
        assertEquals(LanternState.NOW, third.state("mul"))
        assertEquals("0 / 13", third.caption("mul"))
        assertEquals("mul", third.focus)
        assertEquals("곱셈 후", third.caption("pow"))

        // 곱셈 보스까지 깨면 거듭제곱 등불이 지금 할 곳이 된다. 도전 판은 세지 않아 열다섯 판이다.
        val mulDone = addDone + real.stages.filter { it.world == "mul" }.associate { it.id to 1 }
        val fourth = GardenTree.of(real, GardenProgress.provisional(real, mulDone))
        assertEquals(LanternState.NOW, fourth.state("pow"))
        assertEquals("0 / 15", fourth.caption("pow"))
        assertEquals("pow", fourth.focus)
    }

    @Test
    fun cardCountGrowsAsStagesAreCleared() {
        val real = realWorlds()
        val none = GardenProgress.provisional(real, emptyMap()).cardCount
        val some = GardenProgress.provisional(real, real.stages.take(5).associate { it.id to 2 }).cardCount
        val all = GardenProgress.provisional(real, real.stages.associate { it.id to 2 }).cardCount
        assertTrue(none in 1 until some)
        assertTrue(some < all)
        assertTrue(all <= real.cards.size)
    }

    @Test
    fun aWorldWithAnUnknownIdStillGetsALantern() {
        val worlds = SampleGarden.worlds
        val odd = worlds.copy(worlds = worlds.worlds + worlds.worlds.first().copy(id = "mystery", name = "수수께끼", stages = emptyList()))
        val tree = GardenTree.of(odd, GardenProgress.provisional(odd, emptyMap()))
        assertNotNull(tree.lanterns.firstOrNull { it.id == "mystery" })
        assertEquals(14, tree.lanterns.map { it.x to it.y }.distinct().size)
    }

    private fun realWorlds(): Worlds {
        val file = System.getProperty("garden.worlds")?.let(::File)
        assumeTrue("worlds.json 이 없습니다", file != null && file.isFile)
        return Worlds.decode(file!!.readText())
    }

    /** 대수 나무(1.8)는 소거 보스가 연다. 군은 줄기 밑동에 걸리고, 줄기 맨 위의 체까지 일곱 월드가 걸려 있다 */
    @Test
    fun theAlgebraTreeOpensAfterTheCancelBoss() {
        val real = realWorlds()
        fun cleared(vararg worlds: String) = GardenProgress.provisional(
            real, real.worlds.filter { it.id in worlds }.flatMap { it.stages }.associateWith { 1 },
        )
        val before = cleared("intro", "seed", "add")
        val locked = GardenTree.of(real, before, TreeLayout.ALGEBRA)
        assertEquals(listOf("group", "hom", "commute", "plus", "ring", "expand", "field"), locked.lanterns.map { it.id })
        assertEquals(listOf(true, true, true, true, true, true, true), locked.lanterns.map { it.playable })
        assertEquals(LanternState.LOCKED, locked.state("group"))
        assertEquals("소거 후", locked.caption("group"))
        assertEquals("소거 월드를 끝내면 열립니다.", locked.summaries.getValue("group").lockedReason)
        // 자연수 나무에는 군이 걸리지 않고, 온실과 별은 그대로다.
        val nat = GardenTree.of(real, before)
        assertTrue(nat.lanterns.none { it.id == "group" })
        assertEquals(Tree.NAT, nat.tree)
        assertEquals(listOf("nat", "algebra", "logic", "prime", "linear", "calculus", "prob", "real"), nat.trees.map { it.id })
        assertEquals(listOf("자연수", "대수", "논리", "소수", "선형대수", "미적분", "확률", "실수"), nat.trees.map { it.name })
        assertEquals(listOf(true, false, false, false, false, false, false, false), nat.trees.map { it.open })
        assertEquals("소거 월드를 끝내면 열립니다.", nat.trees[1].lockedReason)
        assertEquals(List(7) { LanternState.LOCKED }, nat.trees[1].lanterns)

        val after = cleared("intro", "seed", "add", "implication", "cancel")
        val open = GardenTree.of(real, after, TreeLayout.ALGEBRA)
        assertEquals(LanternState.NOW, open.state("group"))
        assertEquals("0 / 15", open.caption("group"))
        assertEquals("group", open.focus)
        assertEquals("group.1", open.summaries.getValue("group").next?.id)
        assertEquals("군 후", open.caption("hom"))
        assertEquals(0, open.flowers)
        assertTrue(open.trees[1].open)
        assertEquals(LanternState.OPEN, open.trees[1].lanterns.first())
        // 군을 끝내면 대수 나무에 꽃이 피고, 지도의 작은 나무에 불이 하나 켜진다.
        val done = GardenTree.of(real, cleared("intro", "seed", "add", "implication", "cancel", "group"), TreeLayout.ALGEBRA)
        assertEquals(LanternState.DONE, done.state("group"))
        assertEquals(17, done.flowers)
        assertEquals(1, done.trees[1].worldsDone)
        assertEquals(17, done.trees[1].stars)
    }

    /** 논리 나무(1.11)는 함의 숲 보스가 연다. 월드 다섯이 줄기를 따라 걸리고 집합(1.12)은 또는 보스가 연다 */
    @Test
    fun theLogicTreeOpensAfterTheForestBoss() {
        val real = realWorlds()
        fun cleared(vararg worlds: String) = GardenProgress.provisional(
            real, real.worlds.filter { it.id in worlds }.flatMap { it.stages }.associateWith { 1 },
        )
        val locked = GardenTree.of(real, cleared("intro", "seed", "add"), TreeLayout.LOGIC)
        assertEquals(listOf("and", "or", "not", "set", "em", "fn"), locked.lanterns.map { it.id })
        assertEquals(listOf(true, true, true, true, true, true), locked.lanterns.map { it.playable })
        assertEquals(LanternState.LOCKED, locked.state("and"))
        assertFalse(locked.trees[2].open)

        val open = GardenTree.of(real, cleared("intro", "seed", "add", "implication"), TreeLayout.LOGIC)
        assertEquals(LanternState.NOW, open.state("and"))
        assertEquals("0 / 15", open.caption("and"))
        assertEquals("and.1", open.summaries.getValue("and").next?.id)
        assertTrue(open.trees[2].open)
        assertEquals(0, open.flowers)

        val done = GardenTree.of(real, cleared("intro", "seed", "add", "implication", "and"), TreeLayout.LOGIC)
        assertEquals(LanternState.DONE, done.state("and"))
        assertEquals(LanternState.NOW, done.state("or"))
        assertEquals(17, done.flowers)
        // 집합은 또는 보스가 연다(1.12).
        assertEquals(LanternState.LOCKED, done.state("set"))
        assertEquals("또는 후", done.caption("set"))
        val afterOr = GardenTree.of(real, cleared("intro", "seed", "add", "implication", "and", "or"), TreeLayout.LOGIC)
        assertEquals(LanternState.OPEN, afterOr.state("set"))
        assertEquals("0 / 16", afterOr.caption("set"))
        assertEquals("set.1", afterOr.summaries.getValue("set").next?.id)
    }
}
