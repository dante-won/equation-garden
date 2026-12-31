package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.Restricted
import org.comseung.mylean.core.model.progress.StageRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 인벤토리 탭과 카드 뒷면. 가진 카드는 클리어 기록에서 계산한 것이다. */
class InventoryTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun record(id: String, hintUsed: Boolean = false, version: String = worlds.contentVersion): StageRecord {
        val stage = worlds.stages.first { it.id == id }
        return StageRecord(id, stage.par, hintUsed, stage.solution, version, 10)
    }

    private val mainLine = worlds.stages.filter { it.kind != StageKind.CHALLENGE }.map { it.id }

    @Test
    fun aNewGameHasOneTacticCard() {
        val groups = Inventory.groups(worlds, Progress.compute(worlds, emptyList()))
        assertEquals(listOf("택틱 1"), groups.map { it.chip })
        assertEquals("rfl", groups.single().cards.single().name)
    }

    @Test
    fun groupsFollowTheWorldsNewestFirst() {
        val progress = Progress.compute(worlds, mainLine.map { record(it) })
        val groups = Inventory.groups(worlds, progress)
        fun group(label: String) = groups.first { it.chip.substringBeforeLast(' ') == label }
        // 덧셈: 정리 7장, 덧셈 4 에서 받는 규칙 카드 2장, 열린 도전 스테이지가 주는 규칙 카드 1장. 씨앗: 규칙 4장과 add_one.
        // 택틱: rfl, rw, induction, nth_rw, 「정돈」, use(덧셈 보스가 여는 값 제시 시험장). 입문 월드는 카드를 주지 않아 묶음이 없다.
        // 곱셈: 규칙 카드 2장과 정리 10장(보스는 카드를 주지 않는다. mul_left_comm 은 옮겨 온 pow.10 이 준다).
        // 거듭제곱: 규칙 카드 2장과 정리 7장.
        // 함의 숲: 규칙 카드 2장(succ_inj, zero_ne_succ)과 정리 2장. 택틱에는 exact, rw … at, intro, apply 가 더해진다.
        assertEquals(listOf("삼각함수의 미분 2", "사슬 잇기 1", "연쇄 법칙 4", "미분 계산 11", "미분의 정의 19", "연속 14", "곱의 극한 12", "극한의 법칙 12", "극한 11", "절댓값 14", "양수와 곱 20", "크기 비교 23", "기댓값 14", "조건부 확률 5", "확률의 덧셈 10", "사건 22", "선형사상 9", "벡터 26", "소인수와 계승 12", "약수와 소수 12", "참 아니면 거짓 4", "집합 8", "아니다 3", "또는 3", "그리고 5", "체 10", "펴고 묶기 6", "환 13", "더하기와 빼기 22", "자리바꿈 8", "닮은 꼴 7", "군 16", "뺄셈과 순서 7", "짝과 홀 10", "순서 9", "우듬지 6", "정수론 8", "부등식 9", "소거 5", "함의 숲 4", "거듭제곱 9", "곱셈 12", "뺄셈 12", "덧셈 10", "씨앗 5", "택틱 20"), groups.map { it.chip })
        // 우듬지: 정리 6장(연습 둘과 보스는 카드를 주지 않는다). 새 택틱은 없다.
        assertEquals(
            listOf("dvd_pow_succ", "pow_dvd_pow", "mul_le_mul_right", "mul_le_mul_left", "le_mul_of_one_le", "one_le_two_pow"),
            group("우듬지").cards.map { it.name },
        )
        // 정수론: 정리 8장(약수의 약수는 1.5 부터 dvd_trans 를 주고, 도전의 le_of_dvd_succ 는 본줄기에 없다). 새 택틱은 없다.
        assertEquals(
            listOf("dvd_mul_right", "dvd_zero", "even_add_self", "dvd_trans", "dvd_mul_of_dvd_left", "dvd_mul_of_dvd_right", "dvd_add", "even_mul_succ"),
            group("정수론").cards.map { it.name },
        )
        // 부등식: 정리 9장(이어 붙이기는 1.5 부터 le_trans 를 준다). 택틱에는 use, obtain, left, right 가 더해진다.
        assertEquals(
            listOf("le_add_right", "le_refl", "zero_le", "le_succ_of_le", "le_trans", "add_le_add_right", "eq_zero_or_one_le", "le_zero", "le_antisymm"),
            group("부등식").cards.map { it.name },
        )
        // 소거: 규칙 카드 succ_ne_zero 와 정리 4장. 택틱에는 contradiction, cases 가 더해진다.
        assertEquals(
            listOf("succ_ne_zero", "eq_zero_of_add_eq_zero", "add_right_cancel", "add_left_cancel", "add_right_eq_self"),
            group("소거").cards.map { it.name },
        )
        assertEquals(listOf("succ_inj", "zero_ne_succ", "zero_ne_one", "ne_succ_self"), group("함의 숲").cards.map { it.name })
        assertEquals(
            listOf("pow_zero", "pow_succ", "pow_one", "pow_two", "one_pow", "zero_pow_succ", "pow_add", "pow_mul", "mul_pow"),
            group("거듭제곱").cards.map { it.name },
        )
        assertEquals(
            listOf("mul_zero", "mul_succ", "mul_one", "zero_mul", "succ_mul", "mul_two", "mul_comm", "one_mul", "mul_add", "add_mul", "mul_assoc", "mul_left_comm"),
            group("곱셈").cards.map { it.name },
        )
        assertEquals(
            listOf("zero_add", "succ_add", "one_add", "three_eq_succ_two", "four_eq_succ_three", "add_comm", "add_assoc", "add_right_comm", "add_left_comm", "five_eq_succ_four"),
            group("덧셈").cards.map { it.name },
        )
        assertEquals(listOf("rfl", "rw", "induction", "nth_rw", "정돈", "exact", "rw … at", "intro", "apply", "contradiction", "cases", "set", "use", "left", "right", "obtain", "have", "cases h", "cases h ∧", "constructor"), group("택틱").cards.map { it.name })
        assertEquals("덧셈 6", group("덧셈").cards.first { it.id == "MyNat.add_comm" }.origin)
        assertEquals("곱셈 5", group("곱셈").cards.first { it.name == "mul_comm" }.origin)
        // 화면 번호는 자리에서 센다. 지수 더하기(pow.6)는 선택 판 하나 뒤라 일곱째다.
        assertEquals("거듭제곱 7", group("거듭제곱").cards.first { it.name == "pow_add" }.origin)
        assertEquals(Hand.RULE_ORIGIN, group("거듭제곱").cards.first { it.name == "pow_succ" }.origin)
        assertEquals(Hand.RULE_ORIGIN, group("곱셈").cards.first { it.name == "mul_succ" }.origin)
        assertEquals(Hand.RULE_ORIGIN, group("덧셈").cards.first { it.name == "three_eq_succ_two" }.origin)
    }

    @Test
    fun theSampleInventoryMatchesTheDesign() {
        val groups = Inventory.groups(SampleInventory.worlds, SampleInventory.progress)
        assertEquals(listOf("거듭제곱 7", "곱셈 11", "덧셈 7", "씨앗 5", "택틱 3", "온실 2"), groups.map { it.chip })
        // 인벤토리 탭의 검색도 서랍과 같은 규칙이다.
        val found = Inventory.groups(SampleInventory.worlds, SampleInventory.progress, "□ * □")
        assertEquals(listOf("거듭제곱 3", "곱셈 11", "온실 1"), found.map { it.chip })
        assertEquals(listOf("곱셈 1", "덧셈 3"), Inventory.groups(SampleInventory.worlds, SampleInventory.progress, "comm").map { it.chip })
        assertTrue(Inventory.groups(SampleInventory.worlds, SampleInventory.progress, "없는카드").isEmpty())
    }

    @Test
    fun theBackOfATheoremCardIsMyProof() {
        val progress = Progress.compute(worlds, mainLine.map { record(it) })
        val card = Inventory.groups(worlds, progress).flatMap { it.cards }.first { it.id == "MyNat.add_comm" }
        val back = Inventory.back(card, worlds, progress)
        val stage = worlds.stages.first { it.id == "add.5" }
        assertEquals("덧셈 6 · ${stage.name} · ★", back.subtitle)
        assertEquals("뒷면 · 내가 쓴 증명 ${stage.par}수", back.proofTitle)
        assertEquals(stage.solution, back.script)
        assertEquals("add.5", back.replay)
        assertFalse(back.stale)
        assertNull(back.note)
    }

    @Test
    fun aClearedStageShowsMyProofOnTheMap() {
        val progress = Progress.compute(worlds, mainLine.map { record(it) })
        // 정리 카드를 주는 판: 카드의 이름과 식이 머리에 온다. 지도에 "다시 하기"가 있으므로 시트에는 "다시 풀기"가 없다.
        val stage = worlds.stages.first { it.id == "add.5" }
        val back = Inventory.stageBack(stage, worlds, progress)!!
        assertEquals("add_comm", back.card.name)
        assertEquals("덧셈 6 · ${stage.name} · ★", back.subtitle)
        assertEquals("내가 쓴 증명 ${stage.par}수", back.proofTitle)
        assertEquals(stage.solution, back.script)
        assertNull(back.replay)
        assertNull(back.note)
        // 카드를 주지 않는 판(보스)은 인벤토리에 뒷면이 없다. 지도에서는 판의 이름과 목표 식으로 보인다.
        val boss = worlds.stages.first { it.id == "seed.5" }
        val bossBack = Inventory.stageBack(boss, worlds, progress)!!
        assertEquals(boss.name, bossBack.card.name)
        assertEquals(boss.goal.target, bossBack.card.statement)
        assertEquals(boss.solution, bossBack.script)
        // 깨지 않은 판에는 증명이 없다.
        assertNull(Inventory.stageBack(stage, worlds, Progress.compute(worlds, emptyList())))
    }

    @Test
    fun restrictedModeShowsTheRestrictedProofFirst() {
        val stage = worlds.stages.first { it.id == "add.5" }
        val short = stage.solution.take(1)
        val run = Restricted.record(stage.id, stage.par, stage.par + 2, hintUsed = false, script = short, contentVersion = worlds.contentVersion, clearedAt = 20)
        val progress = Progress.compute(worlds, mainLine.map { record(it) } + run)
        val back = Inventory.stageBack(stage, worlds, progress, restrictedMode = true)!!
        assertEquals("제한 모드로 쓴 증명 ${stage.par + 2}수 ◇", back.proofTitle)
        assertEquals(short, back.script)
        // 제한 모드가 꺼져 있거나, 그 판을 제한 모드로 깬 적이 없으면 보통의 증명이다.
        assertEquals(stage.solution, Inventory.stageBack(stage, worlds, progress)!!.script)
        val other = worlds.stages.first { it.id == "add.1" }
        assertEquals("내가 쓴 증명 ${other.par}수", Inventory.stageBack(other, worlds, progress, restrictedMode = true)!!.proofTitle)
    }

    @Test
    fun aProofCheckedByOlderContentAsksForAReplay() {
        val records = mainLine.map { record(it, version = if (it == "add.5") "old-version" else worlds.contentVersion) }
        val progress = Progress.compute(worlds, records)
        val card = Inventory.groups(worlds, progress).flatMap { it.cards }.first { it.id == "MyNat.add_comm" }
        val back = Inventory.back(card, worlds, progress)
        assertTrue(back.stale)
        assertTrue(back.note!!.contains("다시 풀어"))
        // 클리어는 그대로다.
        assertTrue(progress.owns("MyNat.add_comm"))
    }

    @Test
    fun otherKindsOfCardsHaveNoProof() {
        val progress = Progress.compute(worlds, mainLine.map { record(it) })
        val cards = Inventory.groups(worlds, progress).flatMap { it.cards }
        val seed = Inventory.back(cards.first { it.id == "MyNat.add_zero" }, worlds, progress)
        assertTrue(seed.subtitle, seed.subtitle.startsWith("규칙 카드 · 씨앗 2"))
        assertTrue(seed.note!!.contains("정의"))
        assertTrue(seed.about.isNotBlank())
        assertFalse(seed.example.isEmpty)
        assertNull(seed.proofTitle)
        assertNull(seed.replay)
        val tactic = Inventory.back(cards.first { it.name == "induction" }, worlds, progress)
        assertTrue(tactic.subtitle.startsWith("택틱 · 덧셈 1"))
        val tidy = Inventory.back(cards.first { it.kind == CardKind.TIDY }, worlds, progress)
        assertEquals("정돈 · 슬롯 3칸", tidy.subtitle)

        val custom = Inventory.groups(SampleInventory.worlds, SampleInventory.progress).last().cards.first()
        val back = Inventory.back(custom, SampleInventory.worlds, SampleInventory.progress, SampleInventory.customTheorems)
        assertEquals("내 정리 · 온실", back.subtitle)
        assertEquals("뒷면 · 내가 쓴 증명 2수", back.proofTitle)
        assertEquals(listOf("rw [add_zero]", "rw [add_comm]"), back.script)
    }

    /** 도감: 게임의 카드 전부를 월드 순서로. 못 얻은 카드는 이름 대신 ??? 이고, 누르면 어디서 얻는지만 알려 준다 */
    @Test
    fun theDexShowsUnearnedCardsAsSilhouettes() {
        val fresh = Inventory.dex(worlds, Progress.compute(worlds, emptyList()))
        assertEquals(listOf("씨앗 0 / 5", "덧셈 0 / 10", "뺄셈 0 / 12", "곱셈 0 / 12", "거듭제곱 0 / 9", "함의 숲 0 / 4", "소거 0 / 5", "부등식 0 / 9", "정수론 0 / 9", "우듬지 0 / 6", "순서 0 / 9", "짝과 홀 0 / 10", "뺄셈과 순서 0 / 7", "군 0 / 16", "닮은 꼴 0 / 7", "자리바꿈 0 / 8", "더하기와 빼기 0 / 22", "환 0 / 13", "펴고 묶기 0 / 6", "체 0 / 10", "그리고 0 / 5", "또는 0 / 3", "아니다 0 / 3", "집합 0 / 8", "참 아니면 거짓 0 / 4", "약수와 소수 0 / 12", "소인수와 계승 0 / 12", "벡터 0 / 26", "선형사상 0 / 9", "사건 0 / 22", "확률의 덧셈 0 / 10", "조건부 확률 0 / 5", "기댓값 0 / 14", "크기 비교 0 / 26", "양수와 곱 0 / 22", "절댓값 0 / 17", "극한 0 / 11", "극한의 법칙 0 / 13", "곱의 극한 0 / 13", "연속 0 / 15", "미분의 정의 0 / 19", "미분 계산 0 / 11", "연쇄 법칙 0 / 4", "사슬 잇기 0 / 1", "삼각함수의 미분 0 / 2", "택틱 1 / 20"), fresh.map { it.chip })
        val addOne = fresh.first { it.id == "seed" }.entries.first { it.card.name == "add_one" }
        assertFalse(addOne.owned)
        assertEquals("???", addOne.shownName)
        val locked = Inventory.dexBack(addOne, worlds, Progress.compute(worlds, emptyList()))
        assertTrue(locked.locked)
        assertEquals("「1을 더하면」(씨앗 4)에서 얻습니다.", locked.note)
        assertEquals("", locked.card.statement)

        val progress = Progress.compute(worlds, mainLine.map { record(it) })
        val all = Inventory.dex(worlds, progress)
        // 본줄기를 다 깨면 도감이 찬다. 도전 스테이지의 규칙 카드는 그 스테이지가 열릴 때 받는다.
        assertEquals(listOf("씨앗 5 / 5", "덧셈 10 / 10", "뺄셈 12 / 12", "곱셈 12 / 12", "거듭제곱 9 / 9", "함의 숲 4 / 4", "소거 5 / 5", "부등식 9 / 9", "정수론 8 / 9", "우듬지 6 / 6", "순서 9 / 9", "짝과 홀 10 / 10", "뺄셈과 순서 7 / 7", "군 16 / 16", "닮은 꼴 7 / 7", "자리바꿈 8 / 8", "더하기와 빼기 22 / 22", "환 13 / 13", "펴고 묶기 6 / 6", "체 10 / 10", "그리고 5 / 5", "또는 3 / 3", "아니다 3 / 3", "집합 8 / 8", "참 아니면 거짓 4 / 4", "약수와 소수 12 / 12", "소인수와 계승 12 / 12", "벡터 26 / 26", "선형사상 9 / 9", "사건 22 / 22", "확률의 덧셈 10 / 10", "조건부 확률 5 / 5", "기댓값 14 / 14", "크기 비교 23 / 26", "양수와 곱 20 / 22", "절댓값 14 / 17", "극한 11 / 11", "극한의 법칙 12 / 13", "곱의 극한 12 / 13", "연속 14 / 15", "미분의 정의 19 / 19", "미분 계산 11 / 11", "연쇄 법칙 4 / 4", "사슬 잇기 1 / 1", "삼각함수의 미분 2 / 2", "택틱 20 / 20"), all.map { it.chip })
        // 도전 판을 깨야 받는 정리 카드만 비어 있다: 정수론 도전의 le_of_dvd_succ 와 실수 나무의 도전 여덟.
        assertEquals(listOf("le_of_dvd_succ", "not_lt_of_le", "lt_or_gt_of_ne", "lt_of_double_lt", "exists_between", "inv_lt_inv", "abs_abs", "abs_sub_comm", "eq_zero_of_abs_eq_zero", "lim_squeeze", "lim_zero_mul_near", "lim_comp"), all.flatMap { it.entries }.filter { !it.owned }.map { it.card.name })
        val owned = all.flatMap { it.entries }.first { it.card.name == "add_comm" }
        assertEquals("add.5", Inventory.dexBack(owned, worlds, progress).replay)
    }

    /** 증명 화면에서 카드나 택틱 버튼을 길게 누르면 같은 시트가 카드 사전으로 열린다 */
    @Test
    fun longPressOpensTheCardPage() {
        val hand = Hand.cardsFor(worlds, worlds.stages.first { it.id == "seed.5" })
        val rule = Inventory.page(hand.first { it.name == "add_zero" }, worlds)
        assertEquals("규칙 카드 · 증명하지 않고 받는 정의", rule.subtitle)
        assertTrue(rule.about.isNotBlank())
        assertFalse(rule.example.isEmpty)
        assertEquals("rw [add_zero]", rule.example.tactic)
        val theorem = Inventory.page(hand.first { it.name == "add_one" }, worlds)
        assertEquals("정리 · 씨앗 4 에서 증명", theorem.subtitle)

        val ih = Inventory.page(Hand.hypsOf(org.comseung.mylean.engine.api.Goal(
            case = "succ",
            hyps = listOf(org.comseung.mylean.engine.api.Hyp("ih", "0 + n = n")), target = "0 + succ n = succ n",
        )).single(), worlds)
        assertEquals("귀납 가정 · 이 목표에서만 쓸 수 있습니다", ih.subtitle)
        assertEquals("", ih.about)

        val nth = Inventory.tacticPage("nth_rw", worlds)!!
        assertEquals("택틱 카드", nth.subtitle)
        assertTrue(nth.example.tactic.startsWith("nth_rw 2"))
        assertNull(Inventory.tacticPage("decide", worlds))
    }

    /**
     * rw 의 설명에는 함께 쓰는 것(←, nth_rw, at)이 가진 것만 붙는다. 셋 다 rw 단추에 얹혀 있어서
     * rw 의 설명만 읽으면 있는 줄 모른다(함의 숲 2에서 열리는 `rw … at` 이 그랬다).
     */
    @Test
    fun theRwPageListsWhatGoesWithIt() {
        fun with(tactic: String, stageId: String) =
            Inventory.tacticPage(tactic, worlds, worlds.stages.first { it.id == stageId })!!.companions.map { it.name }
        // 판을 주지 않으면(예전 부르는 법) 붙지 않는다.
        assertEquals(emptyList<Companion>(), Inventory.tacticPage("rw", worlds)!!.companions)
        assertEquals(emptyList<String>(), with("rw", "intro.2"))
        // ← 는 모범 풀이에 처음 나오는 판(입문 4)부터.
        assertEquals(listOf("←"), with("rw", "intro.4"))
        assertEquals(listOf("←"), with("rw", "add.1"))
        assertEquals(listOf("←", "nth_rw"), with("rw", "add.4"))
        assertEquals(listOf("←", "nth_rw"), with("rw", "implication.1"))
        assertEquals(listOf("←", "nth_rw", "rw … at"), with("rw", "implication.2"))
        assertEquals(listOf("←", "nth_rw", "rw … at"), with("rw", "integer.1"))
        assertTrue(Inventory.tacticPage("rw", worlds, worlds.stages.first { it.id == "implication.2" })!!.companions.all { it.about.isNotBlank() })
        // 다른 택틱에는 없다.
        assertEquals(emptyList<String>(), with("rfl", "implication.2"))
        assertEquals(emptyList<String>(), with("apply", "integer.1"))

        // 인벤토리 탭의 rw 카드 뒷면도 같다. 가진 택틱 카드에서 계산한다.
        fun back(cleared: List<String>): List<String> {
            val progress = Progress.compute(worlds, cleared.map(::record))
            val rw = Inventory.groups(worlds, progress).flatMap { it.cards }.first { it.id == "rw" }
            return Inventory.back(rw, worlds, progress).companions.map { it.name }
        }
        assertEquals(emptyList<String>(), back(listOf("intro.1")))
        assertEquals(listOf("←", "nth_rw", "rw … at"), back(mainLine))
    }

    /** 처음 생긴 택틱을 짚는 한마디는 택틱 카드 설명의 첫 문장이고, 제 단추가 없는 것은 rw 단추를 밝힌다. */
    @Test
    fun aNewTacticIsPointedOutWithTheFirstSentenceOfItsCard() {
        fun note(stageId: String) = Tips.newTactic(worlds, worlds.stages.first { it.id == stageId })
        val use = note("inequality.1")!!
        assertEquals("use", use.button)
        assertEquals("use: " + Tips.firstSentence(worlds.cards.first { it.id == "use" }.about), use.text)
        assertEquals(1, use.text.lines().size)
        // nth_rw 와 at 은 rw 단추에서 쓴다.
        assertEquals("rw", note("add.4")!!.button)
        assertEquals("rw", note("implication.2")!!.button)
        // 둘이 함께 생기면(left, right) 한 줄씩.
        assertEquals(2, note("inequality.4")!!.text.lines().size)
        assertEquals("left" to "right", note("inequality.4")!!.let { it.button to it.also })
        assertEquals(null, use.also)
        // 가정 가르기는 cases 단추가 하는 일이라 그 단추를 밝힌다(논리 나무의 "그리고" 1번, "또는"과 순서의 가르기).
        assertEquals("cases", note("and.1")!!.button)
        for (stage in worlds.stages) note(stage.id)?.let { assertTrue(stage.id, it.button != "cases_and" && it.button != "cases_or") }
        // 새 택틱이 없는 판.
        assertEquals(null, note("add.6"))
        assertEquals("첫 문장.", Tips.firstSentence("첫 문장. 둘째 문장."))
        assertEquals("a ≤ b 는 뜻이라, 등식이 남습니다.", Tips.firstSentence("a ≤ b 는 뜻이라, 등식이 남습니다. 다음."))
        assertEquals("最初の文。", Tips.firstSentence("最初の文。次の文。"))
        assertEquals("마침표 없음", Tips.firstSentence("마침표 없음"))
    }
}
