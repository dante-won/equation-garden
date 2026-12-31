package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.expr.Equation
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.findFirst
import org.comseung.mylean.core.model.expr.shape
import org.comseung.mylean.core.model.expr.variables
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.text.GameText

/**
 * 카드 찾기. 이름(`comm`)과 모양(`□ * □`) 둘 다 받는다. 카드 서랍과 인벤토리 탭이 같이 쓴다.
 *
 * 연산자나 빈칸이 들어 있으면 모양으로 보고, 아니면 이름으로 본다.
 * - 이름: 띄어 쓴 낱말이 모두 카드 이름에 들어 있으면 맞는다. 대소문자는 가리지 않는다.
 * - 모양: 카드의 식 어딘가에 그 모양이 있으면 맞는다. `□` 는 무엇이든 되는 빈칸이고(`?` 로 써도 된다),
 *   글자(`a`, `b`)도 빈칸이지만 같은 글자는 같은 것이어야 한다. `0`, `1`, `succ`, 닮은 꼴의 `f` 는 그대로 맞아야 한다.
 */
object CardSearch {
    const val BLANK = "□"

    fun isShape(query: String): Boolean = query.any { it in SHAPE_CHARS }

    fun matches(name: String, statement: String, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return if (isShape(q)) matchesShape(statement, q) else matchesName(name, q)
    }

    fun matches(card: HandCard, query: String): Boolean = matches(card.name, card.statement, query)

    private fun matchesName(name: String, query: String): Boolean {
        val lower = name.lowercase()
        return query.lowercase().split(' ', '\t').filter { it.isNotEmpty() }.all { it in lower }
    }

    private fun matchesShape(statement: String, query: String): Boolean {
        val normalized = BLANK_ALIASES.fold(query) { q, alias -> q.replace(alias, BLANK) }
        val target = Expr.parse(statement)
        val pattern = Expr.parse(normalized)?.let(::numberBlanks)
        if (target != null && pattern != null) {
            // 빈칸 하나뿐인 모양은 모든 카드에 맞는다.
            if (pattern is Expr.Var) return true
            return target.findFirst(pattern, pattern.variables().filter { it !in FUNCTIONS }.distinct()) != null
        }
        // 아직 치는 중이라 식으로 읽히지 않는 모양(`□ +`)은 글자로 견준다.
        val shape = (target?.let { e -> e.shape(e.variables()) } ?: statement).filterNot { it.isWhitespace() }
        val typed = normalized.filterNot { it.isWhitespace() }.map { if (it.isLetter()) BLANK[0] else it }.joinToString("")
        return typed in shape || normalized.filterNot { it.isWhitespace() } in statement.filterNot { it.isWhitespace() }
    }

    /** 빈칸마다 다른 이름을 붙여 서로 다른 것이 들어갈 수 있게 한다. */
    private fun numberBlanks(e: Expr): Expr {
        var n = 0
        fun walk(x: Expr): Expr = when (x) {
            is Expr.Var -> if (x.name == BLANK) Expr.Var("$BLANK${n++}") else x
            is Expr.Lit -> x
            is Expr.App -> Expr.App(x.op, x.args.map(::walk))
        }
        return walk(e)
    }

    private const val SHAPE_CHARS = "□+*^=()?"
    private val BLANK_ALIASES = listOf("?", "ㅁ", "▢", "☐")
    private val FUNCTIONS = setOf("succ", "fact", "f", "g", "D", "Pc", "E", "Var", "Cov", "abs", "s", "Lim", "u", "Cont", "Der")
}

/** 펼친 서랍의 위쪽 거르개 하나: 전체, 가정, 고정, 최근. */
data class DrawerFilter(val id: String, val label: String, val count: Int)

/** 펼친 서랍의 묶음 하나. 접혀 있어도 [cards] 는 들어 있고, 화면이 [expanded] 를 보고 그린다. */
data class DrawerGroup(
    val id: String,
    val label: String,
    val cards: List<HandCard>,
    val expanded: Boolean,
) {
    /** "7장" */
    val summary: String get() = GameText["drawer.group.summary", cards.size]
}

/** 펼친 서랍이 그리는 것 전부. */
data class DrawerView(
    val query: String,
    val filter: String,
    val filters: List<DrawerFilter>,
    val groups: List<DrawerGroup>,
    /** 거르기 전의 전체 장수(가정 포함). */
    val total: Int,
    /** 거른 뒤 남은 장수. */
    val shown: Int,
) {
    /** 남은 카드가 없을 때의 한 줄. */
    val emptyMessage: String?
        get() = when {
            shown > 0 -> null
            query.isNotBlank() -> GameText["drawer.empty.query", query.trim()]
            filter == Drawer.PINNED -> GameText["drawer.empty.pinned"]
            filter == Drawer.RECENT -> GameText["drawer.empty.recent"]
            filter == Drawer.HYP -> GameText["drawer.empty.hyp"]
            else -> GameText["drawer.empty"]
        }
}

/** 서랍을 펼친 동안의 상태: 찾는 글자, 고른 거르개, 손으로 접거나 편 묶음. */
data class DrawerState(
    val query: String = "",
    val filter: String = Drawer.ALL,
    /** 기본 모습에서 뒤집은 묶음의 id. 기본은 맨 위 묶음만 펴는 것이다. */
    val toggled: Set<String> = emptySet(),
)

/**
 * 펼친 카드 서랍. 카드가 서른 장을 넘어도 찾을 수 있게 연산별로 묶고, 거르고, 찾는다.
 * 순수 계산이라 가짜 인벤토리로 테스트한다.
 */
object Drawer {
    const val ALL = Hand.ALL
    const val HYP = Hand.HYP
    const val PINNED = Hand.PINNED
    const val RECENT = "recent"

    /** 연산이 적히지 않은 카드의 묶음. 콘텐츠의 카드에는 모두 연산이 있어서 보통은 비어 있다. */
    const val OTHER = "other"

    fun view(
        worlds: Worlds,
        cards: List<HandCard>,
        hyps: List<HandCard>,
        pinned: Set<String>,
        /** 이 스테이지에서 쓴 카드의 key, 최근 것이 앞. */
        recent: List<String>,
        state: DrawerState = DrawerState(),
    ): DrawerView {
        val all = hyps + cards
        val owned = all.map { it.key }.toSet()
        val pinnedHere = pinned.filter { it in owned }.toSet()
        val recentHere = recent.filter { it in owned }

        val filters = listOfNotNull(
            DrawerFilter(ALL, GameText["hand.tab.all"], all.size),
            DrawerFilter(HYP, GameText["hand.tab.hyp"], hyps.size),
            DrawerFilter(PINNED, GameText["hand.tab.pinned"], pinnedHere.size),
            DrawerFilter(RECENT, GameText["drawer.filter.recent"], recentHere.size),
        )
        val filter = if (filters.any { it.id == state.filter }) state.filter else ALL

        fun keep(card: HandCard): Boolean = CardSearch.matches(card, state.query) && when (filter) {
            HYP -> card.kind == HandCardKind.HYP
            PINNED -> card.key in pinnedHere
            RECENT -> card.key in recentHere
            else -> true
        }

        // 묶음은 손패의 탭과 같은 순서: 가정, 나중에 배우는 연산부터 연산별, 내 정리.
        val raw = ArrayList<Triple<String, String, List<HandCard>>>()
        raw.add(Triple(HYP, GameText["hand.tab.hyp"], hyps))
        for ((op, inOp) in Hand.byOp(cards)) raw.add(Triple(Hand.opTab(op), Hand.opLabel(op, inOp), inOp))
        // 내 정리는 카테고리의 연산 묶음에 이미 들어 있다. 서랍은 카드를 한 번씩만 놓으므로, 연산이 없는 것만 따로 묶는다.
        val custom = cards.filter { it.group == Hand.CUSTOM && CardOp.of(it.op) == null }
        raw.add(Triple(Hand.CUSTOM, GameText["hand.tab.custom"], custom))
        // 연산이 적히지 않은 카드(있을 리 없지만)도 사라지지는 않게 한다.
        val grouped = raw.flatMap { it.third }.map { it.key }.toSet()
        val rest = cards.filter { it.key !in grouped }
        if (rest.isNotEmpty()) raw.add(Triple(OTHER, GameText["drawer.group.other"], rest))

        val kept = raw.map { (id, label, inGroup) -> Triple(id, label, inGroup.filter(::keep)) }.filter { it.third.isNotEmpty() }
        // 찾거나 거르는 중에는 결과가 바로 보이게 다 펴고, 아니면 가정과 맨 위 월드만 편다.
        val narrowed = state.query.isNotBlank() || filter != ALL
        val firstWorld = kept.firstOrNull { it.first != HYP }?.first
        val groups = kept.map { (id, label, inGroup) ->
            val byDefault = narrowed || id == HYP || id == firstWorld
            DrawerGroup(id, label, inGroup, expanded = byDefault != (id in state.toggled))
        }
        return DrawerView(
            query = state.query,
            filter = filter,
            filters = filters,
            groups = groups,
            total = all.size,
            shown = groups.sumOf { it.cards.size },
        )
    }

    /** 지금까지 둔 수에서 쓴 카드의 key, 최근 것이 앞. */
    fun recentKeys(log: List<String>, cards: List<HandCard>): List<String> {
        val byName = cards.associateBy { it.name }
        val out = LinkedHashSet<String>()
        for (line in log.asReversed()) {
            // 가정 이름을 알아야 `exact h` 의 h 를 가정으로 읽지만, 여기서는 이름만 쓰므로 카드로 읽혀도 같다.
            val names = when (val command = TacticParser.parse(line)) {
                is TacticCommand.Rw -> command.rules.asReversed().map { it.term.name }
                is TacticCommand.Exact -> listOf(command.term.name)
                is TacticCommand.Apply -> listOf(command.term.name)
                is TacticCommand.Have -> listOf(command.head)
                else -> continue
            }
            for (name in names) byName[name]?.let { out.add(it.key) }
        }
        return out.toList()
    }

    /** 카드의 왼쪽 모양: `a + 0 = a` 는 `□ + 0`. 등식이 아니면 null. */
    fun shapeOf(card: HandCard): String? {
        val eq = if (card.kind == HandCardKind.HYP) Equation.ofHyp(card.statement) else Equation.ofCard(card.statement)
        return eq?.lhs?.shape(eq.patternVars)
    }
}
