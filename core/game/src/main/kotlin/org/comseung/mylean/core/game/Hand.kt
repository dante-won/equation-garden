package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.stageNumbers
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.CardSlots
import org.comseung.mylean.core.model.isDeclaredType
import org.comseung.mylean.core.model.isNumberType
import org.comseung.mylean.core.model.expr.Equation
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.print
import org.comseung.mylean.core.model.progress.OwnedCard
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.model.tactic.TermRef
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.engine.api.Goal

/** 손패 카드의 띠 색을 정하는 종류. [SEED] 는 규칙 카드(증명하지 않고 받는 정의)다. */
enum class HandCardKind { SEED, THEOREM, HYP, CUSTOM }

/** 손패에 보이는 카드 한 장: 정리 카드이거나 지금 목표의 가정. */
data class HandCard(
    /** 손패 안에서 겹치지 않는 열쇠. 카드는 Lean 전체 이름, 가정은 `hyp:<이름>`. */
    val key: String,
    val kind: HandCardKind,
    /** 카드에 적힌 Lean 이름. 택틱 텍스트에 쓰는 이름과 같다. */
    val name: String,
    val statement: String,
    /** 띠 오른쪽의 출신 표시: `규칙`, `씨앗 4`, `가정`, `귀납`. */
    val origin: String,
    /** 받은 곳: 월드 id 또는 [Hand.HYP]. "이 월드" 탭이 이것으로 그 월드의 카드를 모은다. */
    val group: String,
    /**
     * `rw` 에 넣을 수 있는 등식인지. 화살표 카드(`succ_inj`)와 ≠ 카드, 화살표 가정은 아니다.
     * 그런 카드를 탭하면 조립대는 `rw` 대신 `apply` 를 올린다.
     */
    val rewritable: Boolean = true,
    /** 다루는 연산([CardOp.id]). 연산별 탭이 이것으로 묶는다. 가정은 빈 문자열이고, 내 정리는 온실에서 정한 카테고리다. */
    val op: String = "",
    /** `have` 의 조립대에 올렸을 때 생기는 칸. 카드는 콘텐츠가 적어 준 것이고, 화살표 가정은 화살표 앞의 식들이다. */
    val slots: CardSlots = CardSlots(),
) {
    /** 조립대 슬롯에 들어갈 때의 모습. */
    val ref: TermRef get() = if (kind == HandCardKind.HYP) TermRef.Hyp(name) else TermRef.Card(name)

    /** 식이 `P ↔ Q` 인지(가정은 "모든 수에 대해"를 뗀 뒤). `rw` 에도 쓰고, `apply` 에는 한쪽 화살표만 쓴다. */
    val isIff: Boolean
        get() = (if (kind == HandCardKind.HYP) Equation.ofHyp(statement) else Equation.ofCard(statement))?.iff == true
}

/** 손패의 탭 하나. */
data class HandTab(val id: String, val label: String, val cards: List<HandCard>)

object Hand {

    /** 기본 탭: 지금 목표의 가정과 이 월드에서 쓰는 카드([usedIn]). */
    const val HERE = "here"

    /** 규칙 카드의 출신 표시. 증명해서 얻은 카드가 아니라는 뜻이다. */
    val RULE_ORIGIN: String get() = Progress.RULE_ORIGIN
    const val HYP = "hyp"
    const val ALL = "all"

    /** 길게 눌러 고정한 카드의 탭. */
    const val PINNED = "pin"

    /** 온실에서 만든 내 정리의 묶음. */
    const val CUSTOM = Progress.CUSTOM_GROUP

    fun hypKey(name: String) = "hyp:$name"

    /** 연산별 탭과 서랍 묶음의 id: `op:add`. */
    fun opTab(op: CardOp) = "op:${op.id}"

    /**
     * 연산별 묶음, 나중에 배우는 연산이 앞. 손패의 탭과 펼친 서랍이 같은 순서로 쓴다.
     * 빈 묶음도 들어 있다(부르는 쪽이 거른다).
     */
    fun byOp(cards: List<HandCard>): List<Pair<CardOp, List<HandCard>>> =
        CardOp.entries.reversed().map { op -> op to cards.filter { it.op == op.id } }

    /**
     * 이 스테이지에서 쓸 수 있는 정리 카드, 얻은 순서대로.
     *
     * 본줄기를 순서대로 깼다고 보고 `worlds.json` 의 `stage.cards` 를 그대로 쓴다.
     * 진행 기록이 없는 곳(테스트, 미리보기)에서 쓰고, 앱은 아래의 [Progress] 를 받는 쪽을 쓴다.
     */
    fun cardsFor(worlds: Worlds, stage: Stage): List<HandCard> {
        val cards = worlds.cards.associateBy { it.id }
        val origin = HashMap<CardId, Pair<String, String>>() // 카드 → (묶음, 출신 표시)
        val numbers = worlds.stageNumbers()
        for (world in worlds.worlds) {
            val stages = world.stages.mapNotNull { id -> worlds.stages.firstOrNull { it.id == id } }
            for (s in stages) {
                for (id in s.given.cards) origin.putIfAbsent(id, world.id to RULE_ORIGIN)
                for (id in s.reward.cards) origin.putIfAbsent(id, world.id to GameText["origin.stage", world.name, numbers[s.id] ?: s.id.substringAfter('.')])
            }
        }
        return stage.cards.mapNotNull { id ->
            val card = cards[id]?.takeIf { it.playable } ?: return@mapNotNull null
            val (group, label) = origin[id] ?: (stage.world to "")
            HandCard(
                key = id,
                kind = when (card.kind) {
                    CardKind.SEED -> HandCardKind.SEED
                    CardKind.CUSTOM -> HandCardKind.CUSTOM
                    else -> HandCardKind.THEOREM
                },
                name = card.name,
                statement = card.statement,
                origin = label,
                group = group,
                rewritable = card.rewritable,
                op = card.op,
                slots = card.slots,
            )
        }
    }

    /**
     * 이 스테이지의 손패: 클리어 기록에서 계산한 인벤토리 가운데 이 스테이지에서 쓸 수 있는 등식 카드.
     * 규칙은 [Progress.handFor] 에 있다.
     */
    fun cardsFor(stage: Stage, progress: Progress): List<HandCard> = progress.handFor(stage).map(::fromOwned)

    fun fromOwned(owned: OwnedCard): HandCard = HandCard(
        key = owned.card.id,
        kind = when (owned.card.kind) {
            CardKind.SEED -> HandCardKind.SEED
            CardKind.CUSTOM -> HandCardKind.CUSTOM
            else -> HandCardKind.THEOREM
        },
        name = owned.card.name,
        statement = owned.card.statement,
        origin = owned.origin,
        group = owned.group,
        rewritable = owned.card.rewritable,
        op = owned.card.op,
        slots = owned.card.slots,
    )

    /** 첫 목표의 가정 가운데 식인 것(`h : a = succ b`, `h1 : a = 0 → b = 0`). `a : MyNat` 같은 변수 선언은 카드가 아니다. */
    fun hypsOf(goal: Goal?): List<HandCard> = goal?.hyps.orEmpty().filter { !isDeclaredType(it.type, lettersOf(goal)) }.map {
        HandCard(
            hypKey(it.name), HandCardKind.HYP, it.name, it.type, GameText[if (it.name == "ih") "origin.induction" else "origin.hyp"], HYP,
            rewritable = Equation.ofHyp(it.type) != null,
            slots = hypSlots(it.type),
        )
    }

    /**
     * 가정을 `have` 의 카드로 올렸을 때의 칸. 화살표의 전제는 가정 칸이고, "모든 수에 대해"로 묶인 글자는 수 칸이다.
     * 전제에 나오는 글자는 넣은 가정이 정하므로 수 칸을 두지 않는다(서버도 그런 수는 적지 못하게 한다):
     * 귀납 가정 `∀ (a b : MyNat), a ≤ k → a * a = 2 * (b * b) → a = 0` 의 칸은 가정 둘뿐이다.
     */
    fun hypSlots(type: String): CardSlots {
        val premises = premisesOf(forallBody(type))
        val decided = premises.flatMap { NAME.findAll(it).map { m -> m.value } }.toSet()
        return CardSlots(hyps = premises, nums = forallNames(type).filter { it !in decided })
    }

    private val NAME = Regex("""[\p{L}_][\p{L}\p{Nd}\p{Nl}\p{No}_'₀-₉]*""")

    /**
     * "모든 수에 대해"로 시작하는 가정(`∀ (x : G), x * x = 1`)이 받는 수의 이름: `x`. 그런 가정이 아니면 빈 목록.
     * `have` 의 조립대가 수 칸을 그리는 데만 쓴다. 넣은 것이 맞는지는 서버가 본다.
     */
    fun forallNames(type: String): List<String> =
        FORALL.matchEntire(type)?.let { m -> m.groupValues[1].ifEmpty { m.groupValues[2] }.trim().split(Regex("\\s+")) }.orEmpty()

    /** "모든 수에 대해"를 뗀 나머지 식(`x * x = 1`). 그렇게 시작하지 않으면 식 그대로다. */
    fun forallBody(type: String): String = FORALL.matchEntire(type)?.groupValues?.get(3) ?: type

    /** `∀ (x y : G), 식` 또는 `∀ x y, 식`. */
    private val FORALL = Regex("""∀ (?:\(([^:()]+) : [^()]+\)|([^,()]+)), (.+)""")

    /**
     * 화살표 가정이 받는 것: `P → Q → R` 은 `P`, `Q`. `a ≠ b` 는 `a = b → False` 라서 `a = b` 하나다.
     * `have` 의 조립대가 가정 칸을 그리는 데만 쓴다. 넣은 것이 맞는지는 서버가 본다.
     */
    fun premisesOf(type: String): List<String> {
        val out = ArrayList<String>()
        var e = Expr.parse(type)
        while (e is Expr.App && e.op == "→" && e.args.size == 2) {
            out.add(e.args[0].print())
            e = e.args[1]
        }
        if (e is Expr.App && e.op == "≠" && e.args.size == 2) out.add(Expr.App("=", e.args).print())
        return out
    }

    /** 첫 목표의 "또는" 가정(`h : a = 0 ∨ a = 1`)의 이름. `cases h` 로 가를 수 있는 것들이다. */
    fun orHypsOf(goal: Goal?): List<String> = caseHypsOf(goal, or = true, and = false)

    /**
     * 첫 목표에서 `cases h` 로 가를 수 있는 가정의 이름, 화면의 차례대로.
     * [or] 이면 "또는" 가정(두 갈래로), [and] 이면 "그리고" 가정과 ↔ 가정(두 줄로).
     */
    fun caseHypsOf(goal: Goal?, or: Boolean, and: Boolean): List<String> = goal?.hyps.orEmpty().filter {
        val e = Expr.parse(it.type) as? Expr.App
        val op = e?.let { logicOp(it) }
        e != null && (e.args.size == 2 || e.op in STATEMENT_NAMES) && ((or && op == "∨") || (and && (op == "∧" || op == "↔")))
    }.map { it.name }

    /** 두 문장을 묶어 붙인 이름. `Prime p` 는 "2 ≤ p, 그리고 약수는 1과 p뿐"이라서 `cases` 가 두 줄로 가른다(서버의 `statementNames`). */
    private val STATEMENT_NAMES = setOf("Prime")

    /**
     * 가를 때 보는 논리 기호. 집합 명제는 정의 한 겹 아래의 명제로 읽는다(서버의 `setView?` 와 같다):
     * `x ∈ A ∩ B` 와 `x ∈ A \ B` 는 "그리고", `x ∈ A ∪ B` 는 "또는"이다.
     */
    private fun logicOp(e: Expr.App): String {
        if (e.op in STATEMENT_NAMES && e.args.size == 1) return "∧"
        if (e.op != "∈") return e.op
        val set = e.args.getOrNull(1) as? Expr.App ?: return e.op
        if (set.args.size != 2) return e.op
        return when (set.op) {
            "∩", "\\" -> "∧"
            "∪" -> "∨"
            else -> e.op
        }
    }

    /** 첫 목표의 변수(`a : MyNat`). `induction` 의 대상으로 고른다. */
    fun variablesOf(goal: Goal?): List<String> = goal?.hyps.orEmpty().filter { isNumberType(it.type, lettersOf(goal)) }.map { it.name }

    /** 목표에 적힌 이름 전부. 명제 문자와 글자가 같은 수의 종류(`R`)를 가려내는 데 쓴다. */
    fun lettersOf(goal: Goal?): Set<String> = goal?.hyps.orEmpty().mapTo(HashSet()) { it.name }

    /**
     * 탭: 이 월드, 가정, 고정, 연산별 묶음(나중에 배우는 연산이 앞), 내 정리, 전체.
     * 내 정리는 제 탭에도 있고, 온실에서 정한 카테고리의 연산 탭에도 콘텐츠의 카드와 함께 있다.
     * 빈 연산 묶음과 빈 고정·내 정리 탭은 만들지 않는다.
     *
     * [world] 를 주면 가정과 그 월드에서 쓰는 카드를 모은 "이 월드" 탭이 생기고, 이것이 기본 탭이다.
     * 그 월드에서 얻은 카드에 더해, 앞 월드에서 받았지만 이 월드의 풀이에 쓰이는 카드([usedIn])도 들어간다.
     * 덧셈 월드의 `add_zero`, `add_succ` 가 그렇다(씨앗 월드에서 받지만 덧셈 월드 내내 쓴다).
     *
     * 그 옆의 탭은 받은 월드가 아니라 연산으로 묶는다(`+`, `×`, `^`, `→ ≠`, `≤`, `∣`). 예전에는 월드별이라
     * `add_zero` 는 씨앗, `add_comm` 은 덧셈, `mul_left_comm` 은 거듭제곱 탭에 흩어져 있었다.
     * 연산 탭에는 이 월드의 카드도 들어 있다. 한 연산의 카드는 그 탭 하나에 다 있다.
     */
    /**
     * 연산 묶음의 이름표. 화살표 묶음은 자연수 나무에서 `succ`(`succ_inj`, `zero_ne_succ`)인데,
     * 논리 나무와 환 쪽 월드에는 `succ` 가 없다. 그 묶음에 `succ` 가 든 카드가 없으면 `logic` 으로 적는다.
     */
    fun opLabel(op: CardOp, cards: List<HandCard>): String =
        if (op == CardOp.LOGIC && cards.none { "succ" in it.statement }) "logic" else op.label

    fun tabs(
        worlds: Worlds,
        cards: List<HandCard>,
        hyps: List<HandCard>,
        /** 고정한 카드의 [HandCard.key]. 이 스테이지의 손패에 없는 것은 건너뛴다. */
        pinned: Set<String> = emptySet(),
        world: String? = null,
    ): List<HandTab> {
        val all = hyps + cards
        val opTabs = byOp(cards).mapNotNull { (op, inOp) ->
            if (inOp.isEmpty()) null else HandTab(opTab(op), opLabel(op, inOp), inOp)
        }
        val pinnedCards = cards.filter { it.key in pinned }
        val custom = cards.filter { it.group == CUSTOM }
        val here = world?.let { id ->
            val used = usedIn(worlds, id)
            HandTab(HERE, GameText["hand.tab.here"], hyps + cards.filter { it.group == id || it.name in used })
        }
        return listOfNotNull(
            here,
            HandTab(HYP, GameText["hand.tab.hyp"], hyps),
        ) + listOfNotNull(if (pinnedCards.isEmpty()) null else HandTab(PINNED, GameText["hand.tab.pinned"], pinnedCards)) +
            opTabs +
            listOfNotNull(if (custom.isEmpty()) null else HandTab(CUSTOM, GameText["hand.tab.custom"], custom)) +
            HandTab(ALL, GameText["hand.tab.all"], all)
    }

    /**
     * [world] 의 스테이지들이 모범 풀이에서 쓰는 카드 이름(`add_zero`).
     * "이 월드" 탭에 앞 월드의 카드 가운데 무엇을 함께 보일지 정한다. 월드 전체의 풀이를 모으므로
     * 지금 스테이지의 정답만 드러나지는 않는다.
     */
    fun usedIn(worlds: Worlds, world: String): Set<String> {
        val ids = worlds.worlds.firstOrNull { it.id == world }?.stages.orEmpty().toSet()
        val out = LinkedHashSet<String>()
        for (stage in worlds.stages) {
            if (stage.id !in ids && stage.world != world) continue
            for (line in stage.solution) {
                when (val command = TacticParser.parse(line)) {
                    is TacticCommand.Rw -> command.rules.forEach { out.add(it.term.name) }
                    is TacticCommand.Tidy -> out.addAll(command.equipped)
                    is TacticCommand.Exact -> out.add(command.term.name)
                    is TacticCommand.Apply -> out.add(command.term.name)
                    is TacticCommand.Have -> out.add(command.head)
                    else -> Unit
                }
            }
        }
        return out
    }

}
