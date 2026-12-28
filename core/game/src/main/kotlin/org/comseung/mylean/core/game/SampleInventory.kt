package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.Given
import org.comseung.mylean.core.model.Reward
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageGoal
import org.comseung.mylean.core.model.StageHyp
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.World
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord

/**
 * 카드가 33장인 가짜 인벤토리. 화면 설계의 "카드 서랍" 장면(거듭제곱 6 「곱의 거듭제곱」)을 그대로 옮긴 것이다.
 *
 * 곱셈·거듭제곱 월드의 콘텐츠는 11단계에서야 생기므로, 카드가 많을 때의 검색과 묶음은 이 가짜로 확인한다.
 * 테스트와 개발자 메뉴의 "가짜 인벤토리 33장" 화면이 같이 쓴다. Lean 이 검사한 내용이 아니다.
 *
 * 숫자 셋을 섞지 않는다.
 * - 가진 카드 35장 = 거듭제곱 7 + 곱셈 11 + 덧셈 7 + 씨앗 5 + 내 정리 2 + 택틱 3. 인벤토리 탭에 나온다.
 * - [STAGE] 의 손패 32장 = 위에서 택틱을 뺀 것.
 * - 카드 서랍 33장 = 손패 32장 + 가정 `ih`.
 */
object SampleInventory {
    const val CONTENT_VERSION = "sample-33"

    /** 서랍을 열어 보는 스테이지: 거듭제곱 6 「곱의 거듭제곱」. */
    const val STAGE = "pow.6"

    private class Spec(val name: String, val statement: String, val seed: Boolean = false)

    private class WorldSpec(val id: String, val name: String, val cards: List<Spec>)

    private val specs = listOf(
        WorldSpec(
            "seed", "씨앗",
            listOf(
                Spec("one_eq_succ_zero", "1 = succ 0", seed = true),
                Spec("add_zero", "a + 0 = a", seed = true),
                Spec("add_succ", "a + succ b = succ (a + b)", seed = true),
                Spec("two_eq_succ_one", "2 = succ 1", seed = true),
                Spec("add_one", "a + 1 = succ a"),
            ),
        ),
        WorldSpec(
            "add", "덧셈",
            listOf(
                Spec("zero_add", "0 + n = n"),
                Spec("succ_add", "succ a + b = succ (a + b)"),
                Spec("one_add", "1 + a = succ a"),
                Spec("add_comm", "a + b = b + a"),
                Spec("add_assoc", "a + b + c = a + (b + c)"),
                Spec("add_right_comm", "a + b + c = a + c + b"),
                Spec("add_left_comm", "a + (b + c) = b + (a + c)"),
            ),
        ),
        WorldSpec(
            "mul", "곱셈",
            listOf(
                Spec("mul_zero", "a * 0 = 0", seed = true),
                Spec("mul_succ", "a * succ b = a * b + a", seed = true),
                Spec("mul_one", "a * 1 = a"),
                Spec("zero_mul", "0 * a = 0"),
                Spec("succ_mul", "succ a * b = a * b + b"),
                Spec("two_mul", "2 * a = a + a"),
                Spec("mul_comm", "a * b = b * a"),
                Spec("one_mul", "1 * a = a"),
                Spec("mul_add", "a * (b + c) = a * b + a * c"),
                Spec("add_mul", "(a + b) * c = a * c + b * c"),
                Spec("mul_assoc", "a * b * c = a * (b * c)"),
            ),
        ),
        WorldSpec(
            "pow", "거듭제곱",
            listOf(
                Spec("pow_zero", "a ^ 0 = 1", seed = true),
                Spec("pow_succ", "a ^ succ n = a ^ n * a", seed = true),
                Spec("zero_pow_zero", "0 ^ 0 = 1"),
                Spec("pow_one", "a ^ 1 = a"),
                Spec("one_pow", "1 ^ n = 1"),
                Spec("pow_two", "a ^ 2 = a * a"),
                Spec("pow_add", "a ^ (m + n) = a ^ m * a ^ n"),
            ),
        ),
    )

    private const val TACTIC_STAGE = "seed.1"
    private val tactics = listOf("rfl", "rw", "induction")

    /** 씨앗·덧셈·곱셈·거듭제곱 네 월드. 정리 하나가 스테이지 하나이고, 씨앗 카드는 월드의 첫 스테이지에서 받는다. */
    val worlds: Worlds by lazy {
        val cards = ArrayList<Card>()
        val stages = ArrayList<Stage>()
        val worldList = ArrayList<World>()
        for (tactic in tactics) cards.add(Card(tactic, tactic, CardKind.TACTIC, "", rewritable = false))
        var previousBoss: String? = null
        for (spec in specs) {
            val seeds = spec.cards.filter { it.seed }
            val theorems = spec.cards.filter { !it.seed }.toMutableList()
            // 지금 풀고 있는 스테이지의 정리. 아직 못 깼으므로 가진 카드가 아니다.
            if (spec.id == "pow") theorems.add(Spec("mul_pow", "(a * b) ^ n = a ^ n * b ^ n"))
            for (card in spec.cards) {
                cards.add(Card(id(card.name), card.name, if (card.seed) CardKind.SEED else CardKind.THEOREM, card.statement, rewritable = true, op = CardOp.ofStatement(card.statement).id))
            }
            val ids = ArrayList<String>()
            theorems.forEachIndexed { i, theorem ->
                val stageId = "${spec.id}.${i + 1}"
                ids.add(stageId)
                val last = i == theorems.lastIndex
                stages.add(
                    Stage(
                        id = stageId,
                        world = spec.id,
                        name = if (stageId == STAGE) "곱의 거듭제곱" else theorem.name,
                        kind = if (last) StageKind.BOSS else StageKind.THEOREM,
                        theorem = id(theorem.name),
                        statement = theorem.statement,
                        goal = StageGoal(
                            hyps = variablesOf(theorem.statement).map { StageHyp(it, "MyNat") },
                            target = theorem.statement,
                        ),
                        teaches = "",
                        par = if (stageId == STAGE) 8 else 4,
                        hints = if (stageId == STAGE) {
                            listOf("n 에 대한 귀납법으로 시작해 보세요.", "pow_succ 카드가 필요합니다.", "induction n")
                        } else {
                            emptyList()
                        },
                        tactics = tactics,
                        // 이 가짜에서는 손패를 Progress 가 계산하므로 참고용 목록은 비워 둔다.
                        cards = emptyList(),
                        tidyLocked = true,
                        solution = emptyList(),
                        given = Given(
                            cards = if (i == 0) seeds.map { id(it.name) } else emptyList(),
                            tactics = if (stageId == TACTIC_STAGE) tactics else emptyList(),
                        ),
                        reward = Reward(
                            cards = if (stageId == STAGE) emptyList() else listOf(id(theorem.name)),
                            tidySlots = 0,
                            worlds = emptyList(),
                        ),
                    ),
                )
            }
            worldList.add(World(spec.id, spec.name, requires = listOfNotNull(previousBoss), seedCards = seeds.map { id(it.name) }, stages = ids))
            previousBoss = ids.last().takeIf { it != STAGE } ?: ids[ids.lastIndex - 1]
        }
        Worlds(schema = Worlds.SCHEMA, contentVersion = CONTENT_VERSION, lean = "sample", worlds = worldList, stages = stages, cards = cards)
    }

    val stage: Stage get() = worlds.stages.first { it.id == STAGE }

    /** [STAGE] 앞의 스테이지를 모두 깬 기록(둘에 하나는 힌트를 썼다). */
    val records: List<StageRecord> by lazy {
        worlds.stages.filter { it.id != STAGE }.mapIndexed { i, s ->
            StageRecord(
                stageId = s.id, moves = s.par, hintUsed = i % 2 == 1,
                script = listOf("induction n", "rw [add_zero]", "rw [add_succ, ih]"),
                contentVersion = CONTENT_VERSION, clearedAt = 1_000L * i,
            )
        }
    }

    val customTheorems: List<CustomTheorem> = listOf(
        CustomTheorem(1, "내_덧셈_마법", "Garden.Custom.«내_덧셈_마법»", "a + b + 0 = b + a", listOf("rw [add_zero]", "rw [add_comm]"), CustomStatus.PROVED, 1),
        CustomTheorem(2, "두배_더하기", "Garden.Custom.«두배_더하기»", "a * 2 + a = a * 3", listOf("rw [mul_succ]"), CustomStatus.PROVED, 2),
        // 추측은 아직 증명하지 못한 것이라 카드가 아니다.
        CustomTheorem(3, "세배는_세번", "Garden.Custom.«세배는_세번»", "a * 3 = a + a + a", emptyList(), CustomStatus.CONJECTURE, 3),
    )

    val progress: Progress by lazy { Progress.compute(worlds, records, customTheorems) }

    /** [STAGE] 의 손패 32장(가정 `ih` 는 귀납 단계의 목표에서 온다). */
    val hand: List<HandCard> by lazy { Hand.cardsFor(stage, progress) }

    private fun id(name: String) = "MyNat.$name"

    /** 식에 나오는 한 글자 변수, 처음 나온 순서대로. */
    private fun variablesOf(statement: String): List<String> =
        Regex("\\b[a-z]\\b").findAll(statement).map { it.value }.distinct().toList()
}
