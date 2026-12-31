package org.comseung.mylean.core.model.progress

import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.Worlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 인벤토리 계산을 고정한다(8단계의 끝난 기준). 실제 `worlds.json` 의 입문·씨앗·덧셈·곱셈·거듭제곱 월드로 확인한다.
 * 클리어 기록만 주면 가진 카드, 풀린 택틱, 열린 월드, 손패가 정해진다.
 */
class ProgressTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun stage(id: String): Stage = worlds.stages.first { it.id == id }

    private val cardWorld: Map<String, String> = Progress.allCards(worlds).associate { it.card.id to it.group }

    /**
     * [stage] 의 `cards` 가운데 그 판의 손패에 드는 것([Worlds.handSees]). Lean 은 손패를 함께 쓰는 나무들의 카드를 목록 순서로
     * 다 쌓아 두지만(확률 판의 `cards` 에 벡터의 카드도 있다), 앱은 그 판에 없는 종류의 글자에 대한 나무의 카드를 뺀다.
     */
    private fun seen(stage: Stage): List<String> =
        stage.cards.filter { worlds.handSees(worlds.treeOf(stage), worlds.treeOf(cardWorld.getValue(it))) }

    private fun record(id: String, hintUsed: Boolean = false, moves: Int = stage(id).par, script: List<String> = stage(id).solution) =
        StageRecord(id, moves, hintUsed = hintUsed, script = script, contentVersion = worlds.contentVersion, clearedAt = 1_000)

    private fun after(vararg ids: String, unlockAll: Boolean = false): Progress =
        Progress.compute(worlds, ids.map { record(it) }, unlockAll = unlockAll)

    private val intro = arrayOf("intro.1", "intro.2", "intro.3", "intro.4", "intro.5")
    private val seed = intro + arrayOf("seed.1", "seed.2", "seed.3", "seed.4", "seed.5")
    private val add = arrayOf("add.1", "add.2", "add.3", "add.4", "add.three_add_one", "add.5", "add.6", "add.7", "add.8", "add.9")
    private val sub = arrayOf("sub.1", "sub.2", "sub.3", "sub.4", "sub.5", "sub.6", "sub.7", "sub.8", "sub.9", "sub.10", "sub.11", "sub.12")
    private val order = arrayOf("order.1", "order.2", "order.3", "order.4", "order.5", "order.6", "order.7", "order.8", "order.9", "order.10", "order.11", "order.12", "order.13")
    private val parity = arrayOf("parity.1", "parity.2", "parity.3", "parity.4", "parity.5", "parity.6", "parity.7", "parity.8", "parity.9", "parity.10", "parity.11", "parity.12")
    private val group = (1..15).map { "group.$it" }.toTypedArray() + arrayOf("group.c1", "group.c2")
    /** 대수 나무에서 군 다음에 오는 월드들의 판 전부(월드와 판 순서대로). */
    private val afterGroup = worlds.stages.filter { it.world in setOf("hom", "commute", "plus", "ring", "expand", "field", "and", "or", "not", "set", "em", "fn", "prime", "factor", "vec", "linmap", "deriv", "wave", "event", "chance", "cond", "expect", "less", "posit", "abs", "limit", "limlaw", "limmul", "cont", "der", "chain", "link", "angle", "trig") }.map { it.id }.toTypedArray()
    private val suborder = arrayOf("suborder.1", "suborder.2", "suborder.3", "suborder.4", "suborder.5", "suborder.6", "suborder.7", "suborder.8", "suborder.9", "suborder.10")
    private val mul = arrayOf(
        "mul.1", "mul.2", "mul.3", "mul.4", "mul.5", "mul.6", "mul.7", "mul.8", "mul.9", "pow.10", "pow.11", "mul.vine", "mul.10",
    )
    private val pow = arrayOf(
        "pow.1", "pow.2", "pow.3", "pow.4", "pow.5", "pow.two_pow_succ", "pow.6", "pow.7", "pow.sq_tower", "pow.8", "pow.9",
        "pow.two_roads", "pow.12", "pow.13", "pow.14",
    )

    private val forest = arrayOf(
        "implication.1", "implication.2", "implication.chain", "implication.3", "implication.4", "implication.sub_one",
        "implication.5", "implication.6", "implication.7", "implication.8", "implication.9",
    )

    private val cancel = arrayOf(
        "cancel.1", "cancel.add_one", "cancel.2", "cancel.3", "cancel.4", "cancel.5", "cancel.6", "cancel.7",
    )

    private val inequality = arrayOf(
        "inequality.1", "inequality.2", "inequality.3", "inequality.shape", "inequality.4", "inequality.5",
        "inequality.6", "inequality.add_right", "inequality.7", "inequality.8", "inequality.9",
    )

    private val integer = arrayOf(
        "integer.1", "integer.2", "integer.3", "integer.4", "integer.5", "integer.6", "integer.7", "integer.8",
        "integer.textbook", "integer.9",
    )
    private val canopy = arrayOf(
        "canopy.1", "canopy.2", "canopy.3", "canopy.4", "canopy.5", "canopy.6", "canopy.7", "canopy.8", "canopy.9",
    )

    private fun Progress.names(kind: CardKind? = null): List<String> =
        cards.filter { kind == null || it.card.kind == kind }.map { it.card.name }

    @Test
    fun aNewGameHasOnlyTheFirstStage() {
        val p = after()
        assertEquals(StageStatus.OPEN, p.statusOf("intro.1"))
        assertEquals(StageStatus.LOCKED, p.statusOf("intro.2"))
        assertEquals(StageStatus.LOCKED, p.statusOf("seed.1"))
        assertEquals(WorldStatus.OPEN, p.statusOf(worlds.worlds.first { it.id == "intro" }))
        assertEquals(WorldStatus.LOCKED, p.statusOf(worlds.worlds.first { it.id == "seed" }))
        // 첫 스테이지에 들어갈 때 받는 rfl 뿐이다.
        assertEquals(listOf("rfl"), p.names())
        assertEquals(listOf("rfl"), p.tactics)
        assertEquals(0, p.tidySlots)
        assertEquals(0, p.stars)
        assertEquals("intro.1", p.nextStage?.id)
        assertFalse(p.greenhouseOpen)
    }

    @Test
    fun clearingAStageOpensTheNextAndGivesItsCards() {
        val p = after(*intro, "seed.1")
        assertEquals(StageStatus.CLEARED, p.statusOf("seed.1"))
        assertEquals(StageStatus.OPEN, p.statusOf("seed.2"))
        assertEquals(StageStatus.LOCKED, p.statusOf("seed.3"))
        // seed.2 가 열렸으므로 거기서 미리 받는 규칙 카드 add_zero 가 생긴다.
        assertEquals(listOf("rfl", "rw", "one_eq_succ_zero", "two_eq_succ_one", "add_zero"), p.names())
        assertEquals(listOf("rfl", "rw"), p.tactics)
        val addZero = p.cards.first { it.card.name == "add_zero" }
        assertEquals("규칙", addZero.origin)
        assertTrue(addZero.given)
        assertEquals(WorldStatus.IN_PROGRESS, p.statusOf(worlds.worlds.first { it.id == "seed" }))
        assertEquals(1 to 5, p.mainLine(worlds.worlds.first { it.id == "seed" }))
        // 별은 판마다 하나다: 입문 5판과 seed.1.
        assertEquals(6, p.stars)
    }

    @Test
    fun aRewardCardArrivesOnlyWhenItsStageIsCleared() {
        assertFalse(after(*intro, "seed.1", "seed.2", "seed.3").owns("MyNat.add_one"))
        val p = after(*intro, "seed.1", "seed.2", "seed.3", "seed.4")
        assertTrue(p.owns("MyNat.add_one"))
        val addOne = p.cards.first { it.card.id == "MyNat.add_one" }
        assertEquals("seed.4", addOne.source)
        assertEquals("씨앗 4", addOne.origin)
        assertEquals("seed", addOne.group)
        assertFalse(addOne.given)
    }

    @Test
    fun theBossOpensTheNextWorldAndItsTactic() {
        val p = after(*seed)
        assertEquals(WorldStatus.DONE, p.statusOf(worlds.worlds.first { it.id == "seed" }))
        assertEquals(WorldStatus.OPEN, p.statusOf(worlds.worlds.first { it.id == "add" }))
        assertEquals(StageStatus.OPEN, p.statusOf("add.1"))
        assertEquals(listOf("rfl", "rw", "induction"), p.tactics)
        assertTrue("add" in p.unlockedWorlds)
        assertEquals("add.1", p.nextStage?.id)
    }

    @Test
    fun theAdditionBossGivesTidySlotsAndTheGreenhouse() {
        val before = after(*seed, *add.dropLast(1).toTypedArray())
        assertEquals(0, before.tidySlots)
        assertFalse(before.greenhouseOpen)
        assertTrue(before.names(CardKind.TIDY).isEmpty())

        val p = after(*seed, *add)
        assertEquals(3, p.tidySlots)
        assertTrue(p.greenhouseOpen)
        // 아직 콘텐츠에 없는 월드도 열린 것으로 기록된다. 9단계의 월드 트리가 이것을 본다.
        assertTrue(p.unlockedWorlds.containsAll(listOf("seed", "add", "mul", "implication", "custom")))
        assertEquals(listOf("정돈"), p.names(CardKind.TIDY))
        // 덧셈 보스가 곱셈 월드를 열지만, 다음 판은 보스 뒤의 「정돈」 연습 판이다. 그것을 깨면 곱셈 1 이다.
        assertEquals("add.tidy", p.nextStage?.id)
        assertEquals("mul.1", after(*seed, *add, "add.tidy").nextStage?.id)
        // 연습 판은 카드도 슬롯도 주지 않는다.
        assertEquals(p.cards.map { it.card.id }, after(*seed, *add, "add.tidy").cards.map { it.card.id })
        assertEquals(3, after(*seed, *add, "add.tidy").tidySlots)
        assertEquals(20, p.clearedCount)
        // 자리 고르기는 덧셈 4 에서 배운다. 덧셈 보스가 함의 숲과 값 제시 시험장도 열어, 그 첫 판에서 받는 exact 와 use 가 함께 생긴다.
        assertEquals(listOf("rfl", "rw", "induction", "nth_rw", "exact"), p.tactics)
    }

    @Test
    fun theMultiplicationWorldOpensAfterTheAdditionBoss() {
        val mulWorld = worlds.worlds.first { it.id == "mul" }
        assertEquals(WorldStatus.LOCKED, after(*seed, *add.dropLast(1).toTypedArray()).statusOf(mulWorld))
        val opened = after(*seed, *add)
        assertEquals(WorldStatus.OPEN, opened.statusOf(mulWorld))
        assertEquals(StageStatus.OPEN, opened.statusOf("mul.1"))
        // 곱셈 1 에 들어갈 때 곱셈의 규칙 카드 두 장을 받는다.
        assertTrue(opened.owns("MyNat.mul_zero"))
        assertTrue(opened.owns("MyNat.mul_succ"))
        assertFalse(opened.owns("MyNat.mul_one"))

        val p = after(*seed, *add, "add.tidy", *mul)
        assertEquals(WorldStatus.DONE, p.statusOf(mulWorld))
        // 곱셈 보스가 거듭제곱 월드를 열어, 다음 판은 거듭제곱 1 이다.
        assertEquals("pow.1", p.nextStage?.id)
        assertEquals(34, p.clearedCount)
        assertTrue(p.unlockedWorlds.containsAll(listOf("mul", "pow")))
        // 정수론은 여는 판이 둘이다. 곱셈 보스만으로는 열리지 않는다.
        assertFalse("integer" in p.unlockedWorlds)
        // 보스(네 조각 밭)는 카드를 주지 않는다. 정리 10장과 규칙 2장. 정리 가운데 mul_left_comm 은 거듭제곱 월드에서 옮겨 온 판(pow.10)이 준다.
        assertEquals(12, p.cards.count { it.card.name.contains("mul") })
        // 곱셈 월드는 새 택틱을 주지 않는다. exact 와 use 는 덧셈 보스가 연 함의 숲과 값 제시 시험장의 것이다.
        assertEquals(listOf("rfl", "rw", "induction", "nth_rw", "exact"), p.tactics)
    }

    @Test
    fun thePowerWorldOpensAfterTheMultiplicationBoss() {
        val powWorld = worlds.worlds.first { it.id == "pow" }
        assertEquals(pow.toList(), powWorld.stages.dropLast(5))
        assertEquals(WorldStatus.LOCKED, after(*seed, *add, *mul.dropLast(1).toTypedArray()).statusOf(powWorld))
        val opened = after(*seed, *add, *mul)
        assertEquals(WorldStatus.OPEN, opened.statusOf(powWorld))
        assertEquals(StageStatus.OPEN, opened.statusOf("pow.1"))
        // 규칙 카드는 한 장씩 받는다. pow_zero 는 거듭제곱 1 에, pow_succ 는 거듭제곱 2 에 들어갈 때.
        assertTrue(opened.owns("MyNat.pow_zero"))
        assertFalse(opened.owns("MyNat.pow_succ"))
        assertTrue(after(*seed, *add, *mul, "pow.1").owns("MyNat.pow_succ"))

        val p = after(*seed, *add, "add.tidy", *mul, *pow)
        assertEquals(WorldStatus.DONE, p.statusOf(powWorld))
        // 거듭제곱까지 마치면 다음은 덧셈 보스가 열어 둔 함의 숲의 첫 판이다.
        assertEquals("implication.1", p.nextStage?.id)
        assertEquals(49, p.clearedCount)
        assertEquals(StageStatus.OPEN, p.statusOf("pow.c1"))
        assertEquals(StageStatus.LOCKED, after(*seed, *add, *mul, *pow.dropLast(1).toTypedArray()).statusOf("pow.c1"))
        // 규칙 2장과 정리 7장. 카드를 주지 않는 판이 여덟이다. mul_left_comm 은 이제 곱셈 월드에서 받는다.
        assertEquals(
            listOf("pow_zero", "pow_succ", "pow_one", "pow_two", "one_pow", "zero_pow_succ", "pow_add", "pow_mul", "mul_pow"),
            p.cards.filter { it.group == "pow" }.map { it.card.name },
        )
        // 거듭제곱 월드는 새 택틱도 「정돈」 슬롯도 주지 않는다. use 는 값 제시 시험장의 것이다.
        assertEquals(listOf("rfl", "rw", "induction", "nth_rw", "exact"), p.tactics)
        assertEquals(after(*seed, *add, *mul).tidySlots, p.tidySlots)
    }

    @Test
    fun challengeStagesWaitForTheMainLine() {
        assertEquals(StageStatus.LOCKED, after(*seed, *add.dropLast(1).toTypedArray()).statusOf("add.c1"))
        val p = after(*seed, *add)
        assertEquals(StageStatus.OPEN, p.statusOf("add.c1"))
        // 도전 스테이지가 열리면 거기서 받는 규칙 카드도 생긴다.
        assertFalse(after(*seed, *add.dropLast(1).toTypedArray()).owns("MyNat.five_eq_succ_four"))
        assertTrue(p.owns("MyNat.five_eq_succ_four"))
        // 도전 판은 보스가 연다. 보스 뒤의 본줄기 판(「정돈」 연습 판)을 아직 안 깼어도 열려 있다.
        assertEquals(StageStatus.OPEN, p.statusOf("add.tidy"))
        assertEquals(WorldStatus.IN_PROGRESS, p.statusOf(worlds.worlds.first { it.id == "add" }))
        // 도전 스테이지는 본줄기가 아니어서, 연습 판까지 깨면 월드는 끝난 것이다.
        val done = after(*seed, *add, "add.tidy")
        assertEquals(StageStatus.OPEN, done.statusOf("add.c1"))
        assertEquals(WorldStatus.DONE, done.statusOf(worlds.worlds.first { it.id == "add" }))
        // 연습 판은 보스를 깨야 열린다.
        assertEquals(StageStatus.LOCKED, after(*seed, *add.dropLast(1).toTypedArray()).statusOf("add.tidy"))
        // "다 열기"로 연 것만으로는 도전 판이 주는 카드가 생기지 않는다. 보스를 깼으면 연습 판 없이도 생긴다.
        assertFalse(after(*seed, *add.dropLast(1).toTypedArray(), unlockAll = true).owns("MyNat.five_eq_succ_four"))
        assertTrue(after(*seed, *add, unlockAll = true).owns("MyNat.five_eq_succ_four"))
    }

    /**
     * 표 월드(자연수+): 자연수 나무의 보스 열넷을 모두 깨면 열리고, 열리면 모든 판을 고를 수 있다.
     * 판은 아무것도 주지 않고, 손패에는 자연수 나무에서 가진 카드가 다 든다. 다 깨야 끝난 월드다.
     */
    @Test
    fun theBoardOpensAfterEveryNaturalBossAndHasNoOrder() {
        val board = worlds.worlds.single { it.board }
        assertEquals("np1", board.id)
        assertEquals(14, board.requires.size)
        val nat = worlds.worlds.filter { it.tree == "nat" && !it.board }
        // 여는 판은 자연수 나무의 월드마다 하나, 그 월드의 보스다.
        assertEquals(nat.map { it.id }.toSet(), board.requires.map { stage(it).world }.toSet())
        assertTrue(board.requires.all { stage(it).kind == StageKind.BOSS })
        val main = nat.flatMap { w -> w.stages.filter { stage(it).kind != StageKind.CHALLENGE } }.toTypedArray()
        val first = board.stages.first()
        val last = board.stages.last()

        // 보스 하나가 남았으면 잠겨 있다.
        val almost = after(*main.filter { it != board.requires.last() }.toTypedArray())
        assertEquals(WorldStatus.LOCKED, almost.statusOf(board))
        assertEquals(StageStatus.LOCKED, almost.statusOf(first))

        val open = after(*main)
        assertEquals(WorldStatus.OPEN, open.statusOf(board))
        assertTrue(board.stages.all { open.statusOf(it) == StageStatus.OPEN })
        // "다음에 풀 판"은 표의 판을 권하지 않는다. 고르는 곳이다.
        assertTrue(open.nextStage?.world != board.id)

        // 표의 판은 손패가 같다: 본줄기를 다 깬 손패. 모범 풀이를 검사한 `cards` 가 모두 들어 있다.
        for (id in listOf(first, last)) {
            val hand = open.handFor(stage(id)).map { it.card.id }
            assertTrue(id, hand.containsAll(stage(id).cards.filter { c -> worlds.cards.first { it.id == c }.playable }))
            assertEquals(id, stage(first).cards, stage(id).cards)
        }

        // 어려운 판부터 깨도 된다. 깨도 카드도 택틱도 생기지 않는다.
        val some = after(*main, last)
        assertEquals(StageStatus.CLEARED, some.statusOf(last))
        assertEquals(StageStatus.OPEN, some.statusOf(first))
        assertEquals(WorldStatus.IN_PROGRESS, some.statusOf(board))
        assertEquals(open.cards.map { it.card.id }, some.cards.map { it.card.id })
        assertEquals(open.tactics, some.tactics)
        assertEquals(open.stars + 1, some.stars)

        assertEquals(WorldStatus.DONE, after(*main, *board.stages.toTypedArray()).statusOf(board))
        // 난이도는 1에서 5. 넷과 다섯(☠, 이름난 정리)은 표 월드에만 있다.
        assertEquals(setOf(1, 2, 3, 4, 5), board.stages.map { stage(it).difficulty }.toSet())
        assertTrue(worlds.stages.filter { it.world != board.id }.all { it.difficulty <= 3 })
    }

    /**
     * 판을 검사하는 기준: 본줄기를 순서대로 깨고 온 사람의 손패에는 Lean 이 검사에 쓴 `stage.cards` 가 모두, 그 순서로 들어 있다.
     * 택틱도 `stage.tactics` 가 모두 있다. 손패에는 그 밖의 가진 카드(열린 다른 월드가 주는 규칙 카드)도 들지만, 그 판의 정리 자신은 없다.
     */
    @Test
    fun handsMatchTheExportedCardsWhenPlayedInOrder() {
        val order = Progress.stageOrder(worlds)
        for (stage in worlds.stages) {
            val before = worlds.stages.filter { other ->
                other.kind != StageKind.CHALLENGE && when {
                    stage.kind == StageKind.CHALLENGE && other.world == stage.world -> true
                    else -> order.getValue(other.id) < order.getValue(stage.id)
                }
            }
            val p = Progress.compute(worlds, before.map { record(it.id) })
            assertEquals("${stage.id} 가 열려 있어야 함", StageStatus.OPEN, p.statusOf(stage.id))
            val hand = p.handFor(stage).map { it.card.id }
            assertEquals(stage.id, seen(stage), hand.filter { it in stage.cards })
            assertFalse(stage.id, stage.theorem in hand)
            assertTrue(stage.id, p.tacticsFor(stage).containsAll(stage.tactics))
            assertTrue(stage.world in p.unlockedWorlds)
        }
    }

    /**
     * 손패를 함께 쓰는 나무들 사이에서, 그 판에 없는 종류의 글자에 대한 나무의 카드는 들지 않는다.
     * 체의 판에는 벡터의 규칙도 사건의 카드도 없다. 빌려 온 환의 카드는 벡터와 사건의 판에 그대로 든다.
     * 소수의 카드는 자연수 판에, 미적분의 카드는 실수 판에 든다(글자의 종류가 같다). 어느 판이든 모범 풀이가 쓰는 카드는 손에 있다.
     */
    @Test
    fun sharedHandsLeaveOutCardsAboutOtherKindsOfThings() {
        val p = Progress.compute(worlds, worlds.stages.map { record(it.id) })
        fun trees(id: String) = p.handFor(stage(id)).map { worlds.treeOf(it.group) }.toSet()
        assertEquals(setOf("algebra"), trees("field.3"))
        assertFalse(p.handFor(stage("field.3")).any { it.card.name == "smul_zero" || it.card.name == "inter_union" })
        assertEquals(setOf("algebra", "linear"), trees("vec.5"))
        assertEquals(setOf("algebra", "prob"), trees("event.5"))
        assertEquals(setOf("algebra", "real", "calculus"), trees("less.5"))
        assertEquals(setOf("algebra", "real", "calculus"), trees("deriv.5"))
        assertEquals(setOf(Tree.NAT, "prime"), trees("add.5"))
        assertEquals(setOf(Tree.NAT, "prime"), trees("prime.5"))

        val names = worlds.cards.filter { it.playable }.map { it.name }.toSet()
        for (stage in worlds.stages) {
            val hand = p.handFor(stage).map { it.card.name }.toSet()
            val restricted = p.restrictedHandFor(stage).map { it.card.name }.toSet()
            val used = stage.solution.flatMap { line -> Regex("[A-Za-z_][A-Za-z_0-9']*").findAll(line).map { it.value } }.filter { it in names }
            assertTrue(stage.id, restricted.containsAll(used) && hand.containsAll(used))
        }
    }

    /** 정수론은 곱셈 보스와 부등식 6번을 둘 다 깨야 열린다. 부등식 보스는 필요 없다 */
    @Test
    fun theNumberTheoryWorldNeedsBothOfItsGates() {
        val upToSix = inequality.takeWhile { it != "inequality.add_right" }.toTypedArray()
        val onlyInequality = after(*seed, *add, *forest, *cancel, *upToSix)
        assertFalse("integer" in onlyInequality.unlockedWorlds)
        assertEquals(StageStatus.LOCKED, onlyInequality.statusOf("integer.1"))
        val both = after(*seed, *add, *mul, *forest, *cancel, *upToSix)
        assertTrue("integer" in both.unlockedWorlds)
        assertEquals(StageStatus.OPEN, both.statusOf("integer.1"))
    }

    /** 다 깬 뒤에 앞 스테이지를 다시 풀 때, 그 스테이지의 보상(증명하려는 정리)은 손패에 없다. 그 뒤에 얻은 카드는 있다. */
    @Test
    fun replayingAStageDoesNotOfferItsOwnReward() {
        val p = after(*seed, *add, *sub, *mul, *pow, *forest, *cancel, *inequality, *integer, *canopy, *order, *parity, *suborder, *group, *afterGroup)
        for (stage in worlds.stages) {
            val hand = p.handFor(stage).map { it.card.id }
            assertEquals(stage.id, seen(stage), hand.filter { it in stage.cards })
            assertFalse(stage.id, stage.theorem in hand)
        }
        assertFalse(p.handFor(stage("add.5")).any { it.card.name == "add_comm" })
        assertTrue(p.handFor(stage("add.6")).any { it.card.name == "add_comm" })
    }

    /** 가진 카드와 풀린 택틱은 앞 월드의 판에서도 쓴다. 깬 판이든 안 깬 판이든 같다. */
    @Test
    fun laterCardsAndTacticsWorkInEarlierWorlds() {
        val p = after(*seed, *add, *sub, *mul, *pow, *forest, *cancel, *inequality, *integer, *canopy, *order, *parity, *suborder, *group, *afterGroup)
        // 씨앗 월드의 판에 덧셈과 곱셈 카드가 든다. 얻은 순서는 그대로다.
        val early = p.handFor(stage("seed.2")).map { it.card.name }
        assertTrue("add_comm" in early && "mul_comm" in early)
        assertTrue(early.indexOf("add_zero") < early.indexOf("add_comm") && early.indexOf("add_comm") < early.indexOf("mul_comm"))
        // 함의 숲에서 배운 택틱이 씨앗 월드의 판에서 풀려 있다. 판이 허용하는 것이 앞에 온다.
        val seed2 = stage("seed.2")
        assertFalse("exact" in seed2.tactics)
        val tactics = p.tacticsFor(seed2)
        assertEquals(seed2.tactics, tactics.take(seed2.tactics.size))
        assertTrue("exact" in tactics && "apply" in tactics && "induction" in tactics)
        // 아직 배우지 않은 택틱은 풀리지 않는다.
        assertEquals(seed2.tactics, after("intro.1").tacticsFor(seed2))
        // 안 깬 판도 같다: 덧셈 보스까지만 깨고 뺄셈으로 갔을 때, 곱셈 1번이 열리며 받은 규칙 카드가 뺄셈 판에 든다.
        val branch = after(*seed, *add)
        val given = stage("mul.1").given.cards
        assertTrue(given.isNotEmpty() && p.handFor(stage("sub.1")).map { it.card.id }.containsAll(given))
        assertTrue(branch.handFor(stage("sub.1")).map { it.card.id }.containsAll(given))
        // 자연수 밖의 나무에는 귀납이 따라가지 않는다. 다른 택틱은 건너간다.
        assertFalse("induction" in p.tacticsFor(stage("group.1")))
        assertTrue("left" in p.tacticsFor(stage("group.1")) == ("left" in p.tactics))
    }

    @Test
    fun onlyProvedCustomTheoremsBecomeCards() {
        val customs = listOf(
            CustomTheorem(1, "내_덧셈_마법", "Garden.Custom.«내_덧셈_마법»", "a + b + 0 = b + a", listOf("rw [add_zero]", "rw [add_comm]"), CustomStatus.PROVED, 10),
            CustomTheorem(2, "세배는_세번", "Garden.Custom.«세배는_세번»", "a * 3 = a + a + a", emptyList(), CustomStatus.CONJECTURE, 20),
            CustomTheorem(3, "옛_정리", "Garden.Custom.«옛_정리»", "a + 0 = a", listOf("rw [add_zero]"), CustomStatus.RECHECK_FAILED, 30),
        )
        val p = Progress.compute(worlds, (seed + add).map { record(it) }, customs)
        assertEquals(listOf("내_덧셈_마법"), p.names(CardKind.CUSTOM))
        val mine = p.cards.last()
        assertEquals(Progress.CUSTOM_GROUP, mine.group)
        assertEquals("온실", mine.origin)
        // 내 정리는 메인 월드의 어느 스테이지에서든 손패에 나온다.
        assertEquals("Garden.Custom.«내_덧셈_마법»", p.handFor(stage("seed.4")).last().card.id)
        val hand = p.handFor(stage("add.2")).map { it.card.id }
        assertTrue(hand.containsAll(stage("add.2").cards))
        assertEquals("Garden.Custom.«내_덧셈_마법»", hand.last())
    }

    @Test
    fun recordsForUnknownStagesAreIgnored() {
        val p = Progress.compute(worlds, listOf(record("intro.1"), StageRecord("seed.6", 1, false, listOf("rfl"), "old", 5)))
        assertEquals(setOf("intro.1"), p.cleared)
        assertEquals(1, p.stars)
    }

    @Test
    fun aStageInsertedBehindThePlayerDoesNotBlockTheWay() {
        // seed.3 을 건너뛴 기록(콘텐츠가 바뀌어 스테이지가 끼어든 경우): 깬 것은 깬 것이고, 가던 길도 그대로 열려 있다.
        // 끼어든 판은 열린 채로 남아 "다음에 풀 판"이 된다.
        val p = after(*intro, "seed.1", "seed.2", "seed.4")
        assertEquals(StageStatus.OPEN, p.statusOf("seed.3"))
        assertEquals(StageStatus.CLEARED, p.statusOf("seed.4"))
        assertEquals(StageStatus.OPEN, p.statusOf("seed.5"))
        assertEquals("seed.3", p.nextStage?.id)
        // 월드는 끝난 것이 아니다. 보스까지 깨도 끼어든 판이 남아 있으면 진행 중이고, 도전 판은 보스를 깼으니 열린다.
        val boss = after(*seed, "add.1", "add.2", "add.3", "add.4", "add.three_add_one", "add.6", "add.7", "add.8", "add.9")
        assertEquals(WorldStatus.IN_PROGRESS, boss.statusOf(worlds.worlds.first { it.id == "add" }))
        assertEquals(StageStatus.OPEN, boss.statusOf("add.5"))
        assertEquals(StageStatus.OPEN, boss.statusOf("add.c1"))
        assertEquals("add.5", boss.nextStage?.id)
        // 아직 가지 않은 길은 그대로 잠겨 있다: 바로 앞 판을 깨야 열린다.
        val early = after(*intro, "seed.1")
        assertEquals(StageStatus.OPEN, early.statusOf("seed.2"))
        assertEquals(StageStatus.LOCKED, early.statusOf("seed.3"))
        // 새 판이 여럿 이어서 끼어들었으면 앞의 것부터 차례로 열린다(앞 판이 주는 카드를 뒤 판이 쓴다).
        // 곱셈 보스까지 깬 사람에게 pow.10, pow.11, mul.vine 이 새로 생긴 경우다.
        val moved = mul.filter { it !in setOf("pow.10", "pow.11", "mul.vine") }.toTypedArray()
        val three = after(*seed, *add, "add.tidy", *moved)
        assertEquals(StageStatus.OPEN, three.statusOf("pow.10"))
        assertEquals(StageStatus.LOCKED, three.statusOf("pow.11"))
        assertEquals(StageStatus.LOCKED, three.statusOf("mul.vine"))
        assertEquals(StageStatus.CLEARED, three.statusOf("mul.10"))
        assertEquals(StageStatus.OPEN, three.statusOf("pow.1"))
        assertEquals(StageStatus.OPEN, three.statusOf("mul.c1"))
        assertEquals("pow.10", three.nextStage?.id)
        val two = after(*seed, *add, *moved, "pow.10")
        assertEquals(StageStatus.OPEN, two.statusOf("pow.11"))
        assertEquals(StageStatus.LOCKED, two.statusOf("mul.vine"))
    }

    @Test
    fun aStageWithADraftStaysOpen() {
        // 풀던 판 바로 앞에 새 판이 끼어든 경우: seed.2 까지 깨고 seed.4 를 풀던 중인데 seed.3 이 새로 생겼다.
        val records = (intro.toList() + listOf("seed.1", "seed.2")).map { record(it) }
        val p = Progress.compute(worlds, records, drafts = listOf("seed.4"))
        assertEquals(StageStatus.OPEN, p.statusOf("seed.3"))
        assertEquals(StageStatus.OPEN, p.statusOf("seed.4"))
        assertEquals(StageStatus.LOCKED, p.statusOf("seed.5"))
        // 닫힌 월드의 판은 풀던 것이 남아 있어도 열리지 않는다.
        assertEquals(StageStatus.LOCKED, Progress.compute(worlds, emptyList(), drafts = listOf("add.1")).statusOf("add.1"))
    }

    @Test
    fun unlockAllOpensEveryStageButGivesNoCards() {
        val p = after(unlockAll = true)
        for (stage in worlds.stages) assertEquals(stage.id, StageStatus.OPEN, p.statusOf(stage.id))
        assertEquals(listOf("rfl"), p.names())
        // 그래도 풀 수는 있어야 하므로 손패는 본줄기 기준 카드로 채운다.
        for (stage in worlds.stages) assertEquals(stage.id, seen(stage), p.handFor(stage).map { it.card.id })
    }

    @Test
    fun theStarIsForSolvingWithoutHintsNotForMoveCount() {
        // 기준보다 한참 많은 수로 풀어도 힌트를 안 썼으면 별이다. 힌트를 썼으면 기준 수 안이어도 별이 없다.
        val slow = record("seed.1", moves = stage("seed.1").par + 20)
        val hinted = record("seed.2", hintUsed = true)
        // 입문 월드는 힌트를 봐도 별을 받는다. 수로 별을 주던 때의 기록(힌트 사용)도 그렇게 읽는다.
        val introHinted = record("intro.1", hintUsed = true)
        val p = Progress.compute(worlds, listOf(introHinted, slow, hinted))
        assertTrue(p.starred("intro.1"))
        assertTrue(p.starred("seed.1"))
        assertFalse(p.starred("seed.2"))
        assertFalse(p.starred("seed.3"))
        assertEquals(2, p.stars)
    }

    @Test
    fun aBetterRunKeepsTheStarAndTheShortestProof() {
        val first = StageRecord("add.1", moves = 6, hintUsed = true, script = List(6) { "a$it" }, contentVersion = "v1", clearedAt = 100)
        val slowNoHint = StageRecord("add.1", moves = 7, hintUsed = false, script = List(7) { "b$it" }, contentVersion = "v2", clearedAt = 200)
        val best = StageRecord("add.1", moves = 4, hintUsed = false, script = List(4) { "c$it" }, contentVersion = "v2", clearedAt = 300)

        // 수가 더 많아도 힌트 없이 풀었으면 별을 받는다. 증명은 짧은 쪽이 남는다.
        assertEquals(first.copy(hintUsed = false), first.mergedWith(slowNoHint))

        val merged = first.mergedWith(best)
        assertEquals(4, merged.moves)
        assertFalse(merged.hintUsed)
        assertEquals(best.script, merged.script)
        assertEquals("v2", merged.contentVersion)
        assertEquals(100, merged.clearedAt)

        // 수는 더 적지만 힌트를 쓴 판: 별은 그대로, 증명만 짧은 것으로 바뀐다.
        val shortWithHint = StageRecord("add.1", moves = 3, hintUsed = true, script = List(3) { "d$it" }, contentVersion = "v3", clearedAt = 400)
        val kept = merged.mergedWith(shortWithHint)
        assertFalse(kept.hintUsed)
        assertEquals(3, kept.moves)
        assertEquals(shortWithHint.script, kept.script)
    }

    @Test
    fun stringListsSurviveStorage() {
        val script = listOf("rw [← one_eq_succ_zero]", "rw [add_comm b c]", "따옴표 \" 와 역슬래시 \\")
        assertEquals(script, StringListCodec.decode(StringListCodec.encode(script)))
        assertEquals(emptyList<String>(), StringListCodec.decode(null))
        assertEquals(emptyList<String>(), StringListCodec.decode("깨진 값"))
    }

    /** 손패는 나무 안에서만 쌓인다. 군의 판에는 자연수 카드가, 자연수의 판에는 군 카드가 들지 않는다. 택틱은 건너간다 */
    @Test
    fun handsStayInsideTheirTree() {
        val all = worlds.stages.map { it.id }.toTypedArray()
        val p = after(*all)
        val group = p.handFor(stage("group.5")).map { it.card.id }
        assertTrue(group.isNotEmpty() && group.all { it.startsWith("Grp.") })
        assertTrue("Grp.mul_one" in group && "MyNat.mul_one" !in group)
        val nat = p.handFor(stage("suborder.1")).map { it.card.id }
        assertTrue(nat.none { it.startsWith("Grp.") })
        assertEquals(Tree.NAT, worlds.treeOf(stage("cancel.7")))
        assertEquals("algebra", worlds.treeOf(stage("group.1")))
        assertEquals(listOf("group", "hom", "commute", "plus", "ring", "expand", "field"), worlds.worldsOf("algebra").map { it.id })
        // 환 쪽 월드는 같은 나무에 있어도 수가 다르다. 군의 카드는 들지 않고, 이름이 같은 mul_one 도 제 것만 든다.
        val ring = p.handFor(stage("expand.5")).map { it.card.id }
        assertTrue(ring.isNotEmpty() && ring.all { it.startsWith("Rng.") })
        assertTrue(group.none { it.startsWith("Rng.") })
        // 군 월드는 소거 보스까지 배운 택틱으로 시작한다. 자연수에만 뜻이 있는 induction 은 빠지고, 「정돈」은 잠겨 있다.
        val first = stage("group.1")
        assertTrue("apply" in first.tactics && "at" in first.tactics && "induction" !in first.tactics)
        assertTrue(worlds.stages.filter { it.world == "group" }.all { it.tidyLocked })
        // 온실에서는 자연수 나무의 카드만 쓴다.
        assertTrue(p.greenhouseHand().none { it.card.id.startsWith("Grp.") })
    }

    /**
     * 제한 모드의 손패와 택틱은 그 판의 `cards`, `tactics` 그대로다. 다 깬 사람이 온실의 정리를 갖고 있어도 그렇다.
     * `export-content` 가 모범 풀이를 검사한 조건과 같다.
     */
    @Test
    fun theRestrictedHandIsTheStagesOwnCards() {
        val everything = Progress.compute(
            worlds, worlds.stages.map { record(it.id) },
            listOf(
                CustomTheorem(
                    id = 1, name = "mine", leanName = "Garden.Custom.mine", statement = "∀ (a : MyNat), a + 0 = a",
                    script = listOf("rw [add_zero]", "rfl"), status = CustomStatus.PROVED, createdAt = 1, provedAt = 1,
                ),
            ),
        )
        val playable = worlds.cards.filter { it.playable }.map { it.id }.toSet()
        for (stage in worlds.stages) {
            assertEquals(stage.id, seen(stage).filter { it in playable }, everything.restrictedHandFor(stage).map { it.card.id })
            assertEquals(stage.id, stage.tactics, everything.restrictedTacticsFor(stage))
        }
        // 보통 모드에서는 뒤에서 얻은 카드와 내 정리가 든다. 제한 모드가 실제로 줄인다는 것을 한 판에서 본다.
        val early = stage("add.1")
        assertTrue(everything.handFor(early).size > everything.restrictedHandFor(early).size)
        assertTrue(everything.handFor(early).any { it.card.id == "Garden.Custom.mine" })
        assertTrue(everything.tacticsFor(early).size > early.tactics.size)
    }

    /** 제한 모드의 기록은 표시만 준다. 열린 판, 카드, 별, 깬 판 수는 그 기록이 없을 때와 같다 */
    @Test
    fun restrictedRecordsChangeNothingButTheMark() {
        val plain = after(*seed, *add)
        val par = stage("add.1").par
        val records = (seed + add).map { record(it) } + listOf(
            Restricted.record("add.1", par, moves = par, hintUsed = false, script = stage("add.1").solution, contentVersion = "v", clearedAt = 5),
            Restricted.record("add.2", stage("add.2").par, moves = 40, hintUsed = false, script = listOf("rfl"), contentVersion = "v", clearedAt = 6),
            // 깨지 않은 판과 콘텐츠에 없는 판의 제한 기록은 세지 않는다.
            Restricted.record("nowhere.1", 3, moves = 3, hintUsed = false, script = emptyList(), contentVersion = "v", clearedAt = 7),
        )
        val p = Progress.compute(worlds, records)
        assertEquals(plain.cleared, p.cleared)
        assertEquals(plain.stars, p.stars)
        assertEquals(plain.cards.map { it.card.id }, p.cards.map { it.card.id })
        assertEquals(plain.tactics, p.tactics)
        assertEquals(plain.unlockedWorlds, p.unlockedWorlds)
        for (stage in worlds.stages) assertEquals(stage.id, plain.statusOf(stage.id), p.statusOf(stage.id))
        assertEquals(RestrictedMark.PAR, p.restrictedMark("add.1"))
        assertEquals(RestrictedMark.CLEARED, p.restrictedMark("add.2"))
        assertEquals(40, p.restricted.getValue("add.2").moves)
        assertEquals(RestrictedMark.NONE, p.restrictedMark("add.3"))
        assertEquals(setOf("add.1", "add.2"), p.restricted.keys)
    }

    /** ◆ 는 힌트 없이 기준 수 이하로 깬 판에서만 받고, 한 번 받으면 더 긴 풀이나 힌트 쓴 풀이로 다시 깨도 남는다 */
    @Test
    fun theParMarkIsEarnedInOneRunAndStays() {
        fun run(moves: Int, hint: Boolean) = Restricted.record("add.1", par = 6, moves = moves, hintUsed = hint, script = listOf("m$moves"), contentVersion = "v", clearedAt = 1)
        // 힌트 없이 길게 한 번, 힌트를 쓰고 짧게 한 번: 둘을 합쳐도 ◆ 가 아니다.
        val apart = run(9, hint = false).mergedWith(run(6, hint = true))
        assertEquals(RestrictedMark.CLEARED, Restricted.runOf(apart).mark)
        assertEquals(6, apart.moves)
        // 한 판에서 둘 다 해내면 ◆, 그 뒤의 어떤 판도 이것을 지우지 못한다.
        val earned = apart.mergedWith(run(6, hint = false))
        assertEquals(RestrictedMark.PAR, Restricted.runOf(earned).mark)
        assertEquals(RestrictedMark.PAR, Restricted.runOf(earned.mergedWith(run(12, hint = true))).mark)
        // 기준보다 짧아도 ◆.
        assertEquals(RestrictedMark.PAR, Restricted.runOf(run(4, hint = false)).mark)
        assertEquals("add.1", Restricted.stageOf(earned.stageId))
        assertEquals(null, Restricted.stageOf("add.1"))
    }

    /** 제한 모드의 스위치는 「정돈」과 온실을 받은 뒤(덧셈 보스)에 나온다 */
    @Test
    fun theRestrictedSwitchAppearsAfterTheAddBoss() {
        assertFalse(after(*seed).restrictedAvailable)
        assertFalse(after(*seed, *add.dropLast(1).toTypedArray()).restrictedAvailable)
        assertTrue(after(*seed, *add).restrictedAvailable)
    }
}
