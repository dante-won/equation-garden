package org.comseung.mylean.core.game.garden

import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Given
import org.comseung.mylean.core.model.Reward
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageGoal
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.World
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.model.Worlds

/**
 * 화면 설계에 그려진 시점의 가짜 정원: 덧셈 보스를 깨고 곱셈 월드를 4 / 10 까지 온 상태.
 *
 * 미리보기와 화면 테스트가 쓴다. 실제 `worlds.json` 에는 아직 씨앗과 덧셈 월드만 있어서,
 * 여덟 월드가 모두 걸린 나무는 이 데이터로만 볼 수 있다. 증명할 수 있는 콘텐츠가 아니다.
 */
object SampleGarden {
    val worlds: Worlds
    val stars: Map<StageId, Int>
    val progress: GardenProgress

    init {
        val stages = ArrayList<Stage>()
        val list = ArrayList<World>()
        val cards = ArrayList<Card>()

        fun world(id: WorldId, name: String, requires: List<StageId>, build: WorldBuilder.() -> Unit) {
            val b = WorldBuilder(id).apply(build)
            list += World(id, name, requires = requires, seedCards = emptyList(), stages = b.stages.map { it.id })
            stages += b.stages
            cards += b.cards
        }

        world("seed", "씨앗", emptyList()) {
            stage("같은 건 같다", "a + b = a + b", 1)
            stage("바꿔 쓰기", "succ a = succ (succ b)", 1)
            stage("거꾸로 바꿔 쓰기", "succ (succ 0) = succ 1", 1)
            stage("0을 더하면", "a + 0 + 0 = a", 2)
            stage("다음 수를 더하면", "a + 1 = succ a", 3, card = "add_one")
            boss("1 + 1 = 2", "1 + 1 = 2", 2)
        }
        world("add", "덧셈", listOf("seed.6")) {
            stage("0이 앞에 와도", "0 + n = n", 4, card = "zero_add")
            stage("앞에 있는 다음 수", "succ a + b = succ (a + b)", 6, card = "succ_add")
            practice("1이 앞에 와도", "1 + a = succ a", 3, card = "one_add")
            stage("순서 바꾸기", "a + b = b + a", 6, card = "add_comm")
            stage("괄호 옮기기", "a + b + c = a + (b + c)", 7, card = "add_assoc")
            practice("뒤의 둘 바꾸기", "a + b + c = a + c + b", 3, card = "add_right_comm")
            practice("앞의 둘 바꾸기", "a + (b + c) = b + (a + c)", 3, card = "add_left_comm")
            boss("뒤엉킨 덩굴", "a + b + (c + d) = d + b + (c + a)", 5, tidySlots = 3, opens = listOf("mul", "implication", "custom"))
            challenge("2 + 2 = 4", "2 + 2 = 4", 5)
        }
        world("mul", "곱셈", listOf("add.8")) {
            stage("1을 곱하면", "a * 1 = a", 3, card = "mul_one")
            stage("0이 앞에", "0 * a = 0", 4, card = "zero_mul")
            stage("앞의 다음 수", "succ a * b = a * b + b", 7, card = "succ_mul")
            practice("두 배", "a * 2 = a + a", 4, card = "mul_two")
            stage("순서 바꾸기", "a * b = b * a", 6, card = "mul_comm")
            practice("1이 앞에", "1 * a = a", 2, card = "one_mul")
            practice("펼치기", "a * (b + c) = a * b + a * c", 6, card = "mul_add")
            stage("반대쪽 펼치기", "(a + b) * c = a * c + b * c", 4, card = "add_mul")
            stage("괄호 옮기기", "a * b * c = a * (b * c)", 6, card = "mul_assoc")
            boss("완전제곱", "(a + b) * (a + b) = a * a + 2 * a * b + b * b", 8, tidySlots = 5, opens = listOf("pow"))
        }
        world("pow", "거듭제곱", listOf("mul.10")) { repeat(8) { stage("거듭제곱 ${it + 1}", "a ^ 1 = a", 3) }; boss("거듭제곱 보스", "a ^ 2 = a * a", 5) }
        world("implication", "함의 숲", listOf("add.8")) { repeat(5) { stage("함의 ${it + 1}", "a = b", 2) }; boss("함의 보스", "a = c", 4) }
        world("cancel", "소거", listOf("implication.6")) { repeat(4) { stage("소거 ${it + 1}", "a = b", 3) }; boss("소거 보스", "a = b", 5) }
        world("inequality", "부등식", listOf("cancel.5")) { repeat(7) { stage("부등식 ${it + 1}", "a ≤ b", 3) }; boss("부등식 보스", "a ≤ c", 6) }
        world("integer", "정수", listOf("mul.10", "cancel.5")) { repeat(5) { stage("정수 ${it + 1}", "a = b", 3) }; boss("정수 보스", "a = b", 5) }

        worlds = Worlds(Worlds.SCHEMA, "sample-garden", "sample", worlds = list, stages = stages, cards = cards)

        // 별은 힌트 없이 푼 판에 하나씩: 씨앗 ★5, 덧셈 ★5, 곱셈은 네 판에 ★3. 모두 18판이라 꽃도 18송이다.
        val earned = LinkedHashMap<StageId, Int>()
        listOf(1, 1, 1, 1, 1, 0).forEachIndexed { i, s -> earned["seed.${i + 1}"] = s }
        listOf(1, 1, 0, 1, 1, 0, 1, 0).forEachIndexed { i, s -> earned["add.${i + 1}"] = s }
        listOf(1, 0, 1, 1).forEachIndexed { i, s -> earned["mul.${i + 1}"] = s }
        stars = earned
        progress = GardenProgress.provisional(worlds, earned)
    }

    private class WorldBuilder(val world: WorldId) {
        val stages = ArrayList<Stage>()
        val cards = ArrayList<Card>()
        private var challenges = 0

        fun stage(name: String, target: String, par: Int, card: String? = null) = add(StageKind.THEOREM, name, target, par, card)
        fun practice(name: String, target: String, par: Int, card: String? = null) = add(StageKind.PRACTICE, "연습: $name", target, par, card)
        fun boss(name: String, target: String, par: Int, tidySlots: Int = 0, opens: List<WorldId> = emptyList()) =
            add(StageKind.BOSS, "보스: $name", target, par, null, tidySlots, opens)
        fun challenge(name: String, target: String, par: Int) = add(StageKind.CHALLENGE, "도전: $name", target, par, null)

        private fun add(
            kind: StageKind, name: String, target: String, par: Int, card: String?,
            tidySlots: Int = 0, opens: List<WorldId> = emptyList(),
        ) {
            val id = if (kind == StageKind.CHALLENGE) "$world.c${++challenges}" else "$world.${stages.size + 1}"
            val reward = listOfNotNull(card).map { "MyNat.$it" }
            if (card != null) cards += Card("MyNat.$card", card, CardKind.THEOREM, target, rewritable = true)
            stages += Stage(
                id = id, world = world, name = name, kind = kind,
                theorem = "MyNat.sample_" + id.replace('.', '_'),
                statement = target,
                goal = StageGoal(emptyList(), target),
                teaches = "", par = par, hints = listOf("", "", ""), tactics = listOf("rfl", "rw"),
                cards = emptyList(), tidyLocked = false, solution = emptyList(),
                given = Given(emptyList(), emptyList()),
                reward = Reward(reward, tidySlots, opens),
            )
        }
    }
}
