package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardExample
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.text.GameText

/**
 * 카드는 아니지만 처음 한 번 설명 카드로 띄우는 것. 설명을 봤는지는 카드와 같은 저장 목록(INTRODUCED_CARDS)에 id 로 남는다.
 * id 는 `tip.` 으로 시작해서 콘텐츠의 카드 id 와 겹치지 않는다.
 */
/** [Tips.newTactic] 이 주는 것: 밝힐 택틱 단추와 그 옆에 띄울 글. */
data class TacticNote(val button: String, val text: String, /** 함께 생긴 둘째 단추(`left` 와 `right`). 없으면 null. */ val also: String? = null)

object Tips {
    const val PREFIX = "tip."
    const val REVERSE_ID = "tip.rw-reverse"
    const val EXISTS_ID = "tip.exists"
    const val GROUP_ID = "tip.group"

    /**
     * 낯선 개념을 알려 주는 설명 하나. 교과서에서 군까지 가는 일이 드물어서, 대수 나무에서는 새 말이 나오는 판마다 둔다.
     *
     * [world] 가 있으면 그 월드에 드는 설명이다. 월드의 첫 판에서는 입문 월드의 안내처럼 들어올 때마다 뜨고,
     * 그 월드의 다른 판에서는 아직 못 본 사람(이미 월드를 하던 사람)에게 한 번 뜬다.
     * [stages] 는 그 말이 나오는 판이다. 맨 앞에 적은 판(그 말이 처음 나오는 판)에서는 들어올 때마다 뜨고,
     * 나머지 판에서는 아직 못 본 사람(앞의 판을 건너뛴 사람)에게 한 번 뜬다.
     * 글은 `tip.<key>.name`, `tip.<key>.about` 에 있다. 개념만이 아니라 그 기호가 든 목표를 여는 택틱을 알려 줄 때도 쓴다(부분집합과 `intro`).
     */
    private data class Concept(
        val key: String,
        val world: String? = null,
        val stages: Set<String> = emptySet(),
        /** 설명 아래에 보여 줄 한 수의 본보기. 택틱을 어떻게 쓰는지까지 알려 줄 때 둔다. */
        val example: CardExample? = null,
    ) {
        val id: String get() = PREFIX + key
    }

    private val CONCEPT_LIST = listOf(
        Concept("group", world = "group"),
        Concept("conjugate", stages = setOf("group.13", "hom.5", "hom.8", "commute.7")),
        Concept("hom", world = "hom"),
        Concept("kernel", stages = setOf("hom.6")),
        Concept("image", stages = setOf("hom.14")),
        Concept("commutator", stages = setOf("commute.9", "commute.10")),
        Concept("ring", world = "plus"),
        Concept("field", world = "field"),
        // 부분집합 목표는 intro 가 원소를 먼저 받는다. 힌트를 열지 않으면 알 길이 없어서 그 목표가 처음 나오는 판에서 알려 준다.
        Concept("subset", stages = setOf("set.7"), example = CardExample(before = "A ⊆ B", tactic = "intro", after = "x ∈ A → x ∈ B")),
        // 정수론에는 새 택틱이 없어 짚어 주는 것이 없는데, ∣ 는 처음 보는 기호이고 그 안의 "어떤 수가 있다"는 화면에 보이지 않는다.
        // 뜻과, 그 수를 use 로 내놓는다는 것을 월드의 첫 판에서 알려 준다.
        Concept("dvd", world = "integer", example = CardExample(before = "a ∣ a * b", tactic = "use b", after = "a * b = a * b")),
        // 함수 월드: 새 글자 f, g 와 풀어 적은 "단사", "전사". 낱말은 화면의 식에 나오지 않아서 그 모양의 가정이 처음 나오는 판에서 알려 준다.
        Concept("function", world = "fn"),
        Concept("injective", stages = setOf("fn.3"), example = CardExample(hyp = "f a = f b", before = "a = b", tactic = "apply hf at h", after = "a = b", hypAfter = "a = b")),
        Concept("undo", stages = setOf("fn.6")),
        Concept("surjective", stages = setOf("fn.9")),
        Concept("setvalued", stages = setOf("fn.c4")),
        // 소수 나무: Prime p 는 문장 둘을 묶은 이름이라 화면의 글만으로는 뜻을 알 수 없다. 뜻과 가르는 법을 첫 월드에서 알려 준다.
        Concept("prime", world = "prime", example = CardExample(hyp = "Prime p", before = "2 ≤ p", tactic = "cases h", after = "2 ≤ p", hypAfter = "2 ≤ p")),
        Concept("factorial", world = "factor", example = CardExample(before = "fact (succ n) = a", tactic = "rw [fact_succ]", after = "succ n * fact n = a")),
        Concept("excluded", stages = setOf("factor.pc")),
        Concept("primefactor", stages = setOf("factor.10")),
        Concept("vector", world = "vec", example = CardExample(before = "(a + b) * v = u", tactic = "rw [add_smul]", after = "a * v + b * v = u")),
        Concept("linmap", world = "linmap", example = CardExample(before = "f (u + v) = w", tactic = "rw [f_add]", after = "f u + f v = w")),
        Concept("nullspace", stages = setOf("linmap.6")),
        Concept("eigen", stages = setOf("linmap.15")),
        Concept("event", world = "event", example = CardExample(before = "A ∩ Ω = B", tactic = "rw [inter_univ]", after = "A = B")),
        Concept("complement", stages = setOf("event.3", "chance.3")),
        Concept("probability", world = "chance", example = CardExample(before = "P Aᶜ = a", tactic = "rw [P_compl]", after = "1 - P A = a")),
        Concept("conditional", world = "cond", example = CardExample(before = "Pc A B * P B = a", tactic = "rw [mul_rule]", after = "P (A ∩ B) = a")),
        Concept("independent", stages = setOf("cond.9")),
        Concept("expectation", world = "expect", example = CardExample(before = "E (X + Y) = Z", tactic = "rw [E_add]", after = "E X + E Y = Z")),
        Concept("variance", stages = setOf("expect.10")),
        Concept("covariance", stages = setOf("expect.12")),
        // 실수 나무: 수에 순서가 생긴다. ≤ 는 줄임말이고, 절댓값은 정의 카드 둘로만 안다.
        Concept("less", world = "less", example = CardExample(hyp = "a < a", before = "b = c", tactic = "apply lt_irrefl at h", after = "b = c", hypAfter = "False")),
        Concept("lesseq", stages = setOf("less.4")),
        Concept("positive", world = "posit", example = CardExample(hyp = "a < b", before = "0 < b - a", tactic = "apply sub_pos at h", after = "0 < b - a", hypAfter = "0 < b - a")),
        Concept("half", stages = setOf("posit.14")),
        Concept("absolute", world = "abs", example = CardExample(hyp = "0 ≤ a", before = "abs a = a", tactic = "apply abs_of_nonneg at h", after = "abs a = a", hypAfter = "abs a = a")),
        // 극한: 정의 하나(lim_def)로만 안다. 보이는 길과 쓰는 길을 처음 가는 판에서 따로 알려 준다.
        Concept("limit", world = "limit"),
        Concept("limprove", stages = setOf("limit.2")),
        Concept("limuse", stages = setOf("limit.7")),
        Concept("limlaw", world = "limlaw"),
        // 곱의 극한과 연속. 합성 g (f x) 는 연속의 보스에서 처음 나온다.
        Concept("limmul", world = "limmul"),
        Concept("continuous", world = "cont"),
        Concept("compose", stages = setOf("cont.14")),
        Concept("derivative", world = "der"),
        Concept("dermul", stages = setOf("der.14")),
        // 미적분 나무: 정의를 풀지 않고 받은 미분 카드로 계산한다. 도함수와 "사인을 닮은 짝"은 가정으로만 적혀 있어서 읽는 법을 알려 준다.
        Concept("calc", world = "deriv"),
        Concept("dfun", stages = setOf("deriv.15")),
        Concept("second", stages = setOf("deriv.16")),
        Concept("trig", world = "wave"),
        Concept("expfn", stages = setOf("wave.8")),
        Concept("diffeq", stages = setOf("wave.11")),
        // 연쇄 법칙: 증명이 긴 보스가 있는 월드라서 길을 먼저 알려 준다. 역함수와 짝함수는 가정으로만 적혀 있다.
        Concept("chainrule", world = "chain"),
        Concept("inverse", stages = setOf("link.6")),
        Concept("even", stages = setOf("link.8")),
        // 삼각함수 묶음: 사인과 코사인이 "덧셈정리를 만족하는 함수"라는 가정으로만 나온다는 것과, 미분을 0 에서 옮겨 오는 길을 알려 준다.
        Concept("addition", world = "angle"),
        Concept("halfangle", stages = setOf("angle.5")),
        Concept("trigder", world = "trig"),
    )

    /**
     * 이름난 정리를 증명하는 판(표 월드의 가장 높은 난이도, ☠)에 들어갈 때의 안내: 어렵고 길 수 있으니 온실에서 보조 정리를 만들어 오라고 권한다.
     * 판마다 한 번 뜬다. 본 것은 `tip.grand:<판 id>` 로 남는다.
     */
    const val GRAND_PREFIX = "tip.grand:"

    fun isGrand(card: Card): Boolean = card.id.startsWith(GRAND_PREFIX)

    /** 이 판에서 띄울 [GRAND_PREFIX] 안내. 그런 판이 아니거나 이미 봤으면 null. */
    fun grand(stage: Stage, board: Boolean, introduced: Set<String>): Card? {
        val id = GRAND_PREFIX + stage.id
        if (!board || stage.difficulty < org.comseung.mylean.core.game.garden.GRAND_DIFFICULTY || id in introduced) return null
        return Card(id = id, name = GameText["tip.grand.name"], kind = CardKind.TACTIC, statement = "", rewritable = false, about = GameText["tip.grand.about"])
    }

    /** 단추나 기능이 아니라 개념을 알려 주는 설명의 id. 이것만 뜨면 창의 제목이 "새 개념"이 된다. */
    val CONCEPTS: Set<String> = CONCEPT_LIST.map { it.id }.toSet() + EXISTS_ID

    /**
     * 이 판에서 띄울 개념 설명. [introduced] 는 설명을 이미 본 것의 id 다. 규칙 카드보다 앞에 놓는다.
     */
    fun concepts(worlds: Worlds, stage: Stage, introduced: Set<String>): List<Card> {
        val firstOfWorld = worlds.worlds.firstOrNull { it.id == stage.world }?.stages?.firstOrNull() == stage.id
        return CONCEPT_LIST.filter { c ->
            when {
                c.world == stage.world -> firstOfWorld || c.id !in introduced
                else -> stage.id in c.stages && (stage.id == c.stages.first() || c.id !in introduced)
            }
        }.map { c ->
            Card(
                id = c.id,
                name = GameText["tip.${c.key}.name"],
                kind = CardKind.TACTIC,
                statement = "",
                rewritable = false,
                about = GameText["tip.${c.key}.about"],
                example = c.example ?: CardExample(),
            )
        }
    }

    /** 방향 토글(←). 입문 4 에서 처음 필요하다. */
    val reverse: Card get() = Card(
        id = REVERSE_ID,
        name = GameText["tip.reverse.name"],
        kind = CardKind.TACTIC,
        statement = "",
        rewritable = false,
        about = GameText["tip.reverse.about"],
        example = CardExample(hyp = "a = b", before = "b + c = d", tactic = "rw [← h]", after = "a + c = d"),
    )

    /** "있다"는 기호 ∃. 목표나 가정에 ∃ 가 보이는 판을 처음 열 때 한 번 띄운다(군 12, 본줄기를 건너뛰었으면 그보다 먼저 만난 판). */
    val exists: Card get() = Card(
        id = EXISTS_ID,
        name = GameText["tip.exists.name"],
        kind = CardKind.TACTIC,
        statement = "",
        rewritable = false,
        about = GameText["tip.exists.about"],
        example = CardExample(before = "∃ x, x + a = a", tactic = "use 0", after = "0 + a = a"),
    )

    /**
     * 이 판에서 ∃ 설명을 띄울지. ∃ 가 처음 보이는 판(월드가 놓인 순서로, 군 12)에서는 들어올 때마다 뜨고,
     * ∃ 가 보이는 다른 판에서는 아직 못 본 사람에게 한 번 뜬다.
     */
    fun explainsExists(worlds: Worlds, stage: Stage, introduced: Set<String>): Boolean {
        if (!showsExists(stage)) return false
        if (EXISTS_ID !in introduced) return true
        val byId = worlds.stages.associateBy { it.id }
        val first = worlds.worlds.asSequence().flatMap { it.stages }.mapNotNull { byId[it] }.firstOrNull(::showsExists)
        return first?.id == stage.id
    }

    /** 판을 열었을 때 목표나 가정에 ∃ 가 보이는지. */
    fun showsExists(stage: Stage): Boolean = '∃' in stage.goal.target || stage.goal.hyps.any { '∃' in it.type }

    fun isTip(card: Card): Boolean = card.id.startsWith(PREFIX)

    /**
     * 이 판에서 처음 생긴 택틱을 짚어 줄 한마디. 판마다 따로 쓴 글이 아니라 택틱 카드 설명의 첫 문장이다.
     * 새 택틱이 없거나 설명이 없으면 null.
     *
     * [TacticNote.button] 은 밝힐 단추다. 제 단추가 없는 것(`nth_rw`, `at`)은 `rw` 단추에서 쓰므로 그 단추를 밝힌다.
     */
    fun newTactic(worlds: Worlds, stage: Stage): TacticNote? {
        val fresh = newTacticsOf(worlds, stage)
        val cards = stage.tactics.filter { it in fresh }
            .mapNotNull { id -> worlds.cards.firstOrNull { it.id == id && it.about.isNotBlank() } }
        if (cards.isEmpty()) return null
        // 가정 가르기(`cases_or`, `cases_and`)는 제 단추가 아니라 `cases` 단추가 하는 일이라 그 단추를 밝힌다.
        val buttons = cards.map { it.id }.filter { it !in ON_RW }
            .map { if (it == TacticDraft.CASES_OR || it == TacticDraft.CASES_AND) TacticDraft.CASES else it }.distinct()
        val button = buttons.firstOrNull() ?: TacticDraft.RW
        val also = buttons.firstOrNull { it != button }
        return TacticNote(button, cards.joinToString("\n") { "${it.name}: ${firstSentence(it.about)}" }, also)
    }

    /** 글의 첫 문장. 마침표(한글·영문의 `.`, 한자권의 `。`) 뒤에서 끊는다. 마침표가 없으면 글 전체다. */
    fun firstSentence(text: String): String {
        val trimmed = text.trim()
        val end = SENTENCE_END.find(trimmed) ?: return trimmed
        return trimmed.substring(0, end.range.first + 1)
    }

    /** 제 단추 없이 `rw` 단추에 얹혀 쓰는 택틱 카드. */
    private val ON_RW = setOf("nth_rw", "at")

    private val SENTENCE_END = Regex("""[.!?](?=\s)|[。！？]""")
}
