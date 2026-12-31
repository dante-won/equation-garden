package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.Given
import org.comseung.mylean.core.model.Reward
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageGoal
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.stageNumber
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.greenhouseOrigin
import org.comseung.mylean.core.model.progress.namespaceOfStatement
import org.comseung.mylean.core.model.text.GameText

/**
 * 온실: 내 정리를 만드는 곳의 규칙. 화면이 아닌 것은 여기에 모은다(설계는 `docs/GREENHOUSE-DESIGN.md`).
 *
 * 식이 말이 되는지, 이름을 쓸 수 있는지, 증명이 맞는지는 모두 엔진이 답한다.
 * 여기 있는 것은 엔진에 묻기 전에 앱이 정하는 것들이다: 이름을 다듬는 법, 칩의 목록, 증명 화면에 넘길 판의 모습, 지워도 되는지.
 */
object Greenhouse {
    /**
     * 내 정리의 한도(추측 포함). 앱을 켤 때마다 다시 증명하는 시간을 생각한 값이다. 저장이나 서버에는 한도가 없다.
     * 1.25 까지 30 이었다. PC 에서 100개를 되살리는 데 0.45초라 100 으로 올렸다(`docs/GREENHOUSE-DESIGN.md` 의 "한도를 백 개로").
     */
    const val MAX_THEOREMS = 100

    /** 이름의 길이 한도. */
    const val MAX_NAME = 20

    /** 식의 길이 한도(글자 수). 카드 한 장에 적을 수 있는 만큼이다. */
    const val MAX_STATEMENT = 80

    const val WORLD = Progress.CUSTOM_GROUP

    /** 온실의 증명 화면이 쓰는 판의 id 인지. 풀던 수도 이 id 로 적는다. */
    fun isDraftId(id: String): Boolean = id.startsWith("custom:")

    /**
     * 이름 칸에 친 글자를 다듬는다: 빈칸은 `_` 로, 글자·숫자·`_` 가 아닌 것은 버리고, [MAX_NAME] 자에서 자른다.
     * 다듬은 이름을 쓸 수 있는지(겹치지 않는지, 너무 짧지 않은지)는 서버가 답한다.
     */
    fun cleanName(raw: String): String =
        raw.map { if (it.isWhitespace()) '_' else it }.filter { it.isLetterOrDigit() || it == '_' }
            .joinToString("").take(MAX_NAME)

    /**
     * 이름 칸을 비워 뒀을 때의 이름: `정리1`, `정리2` … 가운데 아직 없는 첫 번째. [base] 는 언어마다 다른 앞부분이다.
     * [refused] 는 엔진이 이미 있다고 한 이름이다(지운 정리의 이름은 앱을 다시 켤 때까지 Lean 안에 남는다).
     */
    fun suggestName(base: String, theorems: List<CustomTheorem>, refused: Set<String> = emptySet()): String {
        val taken = theorems.map { bare(it.name) }.toSet() + refused
        return generateSequence(1) { it + 1 }.map { "$base$it" }.first { it !in taken }
    }

    /** 택틱 줄에 쓰는 이름(`«내_정리»`)에서 꺾쇠를 뗀 것. 이름 칸과 견줄 때 쓴다. */
    fun bare(written: String): String = written.removePrefix("«").removeSuffix("»")

    // ───────────── 글자의 종류 (1.15) ─────────────

    /**
     * 식에 적은 글자 하나가 무엇인지. 처음 정해진 것은 게임의 자연수이고, 글자마다 따로 바꿀 수 있다.
     * 자연수가 아닌 글자는 식 앞에 묶음(`∀ (g : Grp.G), `)으로 적어 서버에 보낸다. 서버는 그 묶음을 그대로 읽고,
     * 묶이지 않은 글자를 자연수로 묶는다(`docs/GREENHOUSE-TYPES-DESIGN.md`).
     *
     * [ns] 는 그 종류의 카드가 적힌 이름공간이다. 이것으로 내 정리가 어느 판의 손패에 드는지 정한다.
     * [opensAt] 은 이 종류가 열리는 판: 그 판을 깨야 고를 수 있다.
     */
    enum class Sort(val key: String, val lean: String?, val ns: String, val opensAt: String?) {
        NAT("nat", null, "MyNat", null),
        GROUP("group", "Grp.G", "Grp", "group.1"),
        RING("ring", "Rng.R", "Rng", "plus.1"),
        PROP("prop", "Prop", "Logic", "and.1"),
        SET("set", "Sets.Set Sets.U", "Sets", "set.1"),
        ELEM("elem", "Sets.U", "Sets", "set.1"),
        ;

        val label: String get() = GameText["greenhouse.sort.$key"]

        companion object {
            fun ofLean(type: String): Sort? = entries.firstOrNull { it.lean == type.trim() } ?: if (type.trim() == "MyNat") NAT else null
        }
    }

    /** 고를 수 있는 종류: 자연수와, 처음 만나는 판을 깬 종류. */
    fun sorts(progress: Progress): List<Sort> =
        Sort.entries.filter { it.opensAt == null || it.opensAt in progress.cleared || progress.unlockAll }

    /** 식의 글자(자유 변수로 읽힐 이름), 처음 나온 순서대로. 서버처럼 한 글자에 숫자나 `'` 가 붙은 것만 글자다. */
    fun letters(body: String): List<String> =
        LETTER.findAll(body).map { it.value }.distinct().toList()

    // 집합의 여집합 `Aᶜ` 의 ᶜ 는 글자(Lm)이지만 기호로 친다.
    private val LETTER = Regex("(?<![\\p{L}\\p{Nd}\\p{Nl}\\p{No}_.'&&[^ᶜ]])[\\p{L}&&[^ᶜ]][0-9']*(?![\\p{L}\\p{Nd}\\p{Nl}\\p{No}_&&[^ᶜ]])")

    /**
     * 글자를 처음 쓸 때의 종류. 기본은 자연수이고, 칩 줄에 그 종류로 둔 글자는 그 종류로 시작한다
     * (명제의 `P Q R`, 집합의 `A B`, 원소의 `x`). 그 종류가 아직 열리지 않았으면 자연수다.
     */
    fun defaultSort(letter: String, open: List<Sort>): Sort {
        val guess = when (letter.first()) {
            'P', 'Q', 'R' -> Sort.PROP
            'A', 'B', 'C' -> Sort.SET
            'x', 'y' -> Sort.ELEM
            else -> Sort.NAT
        }
        return if (guess in open) guess else Sort.NAT
    }

    /**
     * Lean 에 보낼 식: 자연수가 아닌 글자를 앞에 묶는다. `x ∈ A` 에 원소 x, 집합 A 면 `∀ (x : Sets.U) (A : Sets.Set Sets.U), x ∈ A`.
     * 자연수뿐이면 [body] 그대로다(1.14 까지의 저장 꼴과 같다).
     */
    fun leanStatement(body: String, sorts: Map<String, Sort>): String {
        val typed = letters(body).mapNotNull { l -> sorts[l]?.takeIf { it != Sort.NAT }?.let { l to it } }
        if (typed.isEmpty()) return body.trim()
        val groups = ArrayList<Pair<Sort, MutableList<String>>>()
        for ((l, sort) in typed) {
            val last = groups.lastOrNull()
            if (last != null && last.first == sort) last.second.add(l) else groups.add(sort to mutableListOf(l))
        }
        return "∀ " + groups.joinToString(" ") { (sort, ls) -> "(${ls.joinToString(" ")} : ${sort.lean})" } + ", " + body.trim()
    }

    /** [leanStatement] 을 되돌린다: 글자의 종류와 플레이어가 적은 식. 묶음이 없으면 모두 자연수다. */
    fun splitStatement(statement: String): Pair<Map<String, Sort>, String> {
        val m = PREFIX.matchEntire(statement.trim()) ?: return emptyMap<String, Sort>() to statement.trim()
        val sorts = LinkedHashMap<String, Sort>()
        for (b in BINDER.findAll(m.groupValues[1])) {
            val sort = Sort.ofLean(b.groupValues[2]) ?: return emptyMap<String, Sort>() to statement.trim()
            for (l in b.groupValues[1].trim().split(' ').filter { it.isNotEmpty() }) sorts[l] = sort
        }
        return sorts to m.groupValues[2]
    }

    private val PREFIX = Regex("∀ ((?:\\([^()]*\\) ?)+), (.*)")
    private val BINDER = Regex("\\(([^():]*) : ([^()]*)\\)")

    /**
     * 내 정리가 어느 이름공간의 카드와 함께 쓰이는지: 서버의 `statementNamespace` 와 같은 순서로 정한다
     * (군, 환, 집합, 명제, 그 밖은 자연수). 판의 손패와 증명 화면의 손패가 이것을 따른다.
     */
    fun namespaceOf(statement: String): String = namespaceOfStatement(statement)

    /** 카드 띠의 출신: 자연수 정리는 "온실", 다른 종류는 "온실 · 군". */
    fun origin(statement: String): String = greenhouseOrigin(namespaceOf(statement))

    // ───────────── 식 적기 ─────────────

    /**
     * 식 칸에 붙일 수 있는 칩 한 개. [text] 가 그대로 식에 들어간다. [opensAt] 이 있으면 아직 잠긴 칩이다: 흐리게 보이고, 누르면 식에 붙이는 대신 이 글(어디서 열리는지)을 보여 준다.
     */
    data class Chip(val text: String, val opensAt: String? = null) {
        val locked: Boolean get() = opensAt != null
    }

    /** 칩 세 줄: 재료(수의 이름과 숫자), 연산, 관계. */
    data class Chips(val atoms: List<Chip>, val ops: List<Chip>, val relations: List<Chip>)

    private val VARIABLES = listOf("a", "b", "c", "d", "n", "m")
    private val NUMBERS = listOf("0", "1", "2")

    /**
     * 연산 칩의 후보와 그것이 열리는 기호. `succ` 와 괄호는 언제나 있다.
     * 1.15 에서 군의 `⁻¹`, 집합의 `∩ ∪ \ ᶜ`, 명제의 `¬` 를 더했다. 모두 그 기호가 적힌 카드를 얻으면 생긴다.
     */
    private val OPS = listOf(
        "+" to "+", "*" to "*", "^" to "^", "-" to " - ", "⁻¹" to "⁻¹",
        "¬" to "¬", "∩" to "∩", "∪" to "∪", "\\" to " \\ ", "ᶜ" to "ᶜ",
    )

    /** 앞의 것에 붙여 적는 칩(`a⁻¹`, `Aᶜ`). */
    private val POSTFIX = setOf("⁻¹", "ᶜ")

    /** 종류마다 칩 줄에 더하는 글자. 그 종류가 열리면 생기고, 처음 쓸 때 그 종류로 시작한다([defaultSort]). */
    private val SORT_LETTERS = listOf(Sort.PROP to listOf("P", "Q", "R"), Sort.SET to listOf("A", "B"), Sort.ELEM to listOf("x"))

    /** 관계 칩의 후보. `=` 는 언제나 있다. */
    private val RELATIONS = listOf(
        "≠" to "≠", "≤" to "≤", "∣" to "∣", "→" to "→", "∧" to "∧", "∨" to "∨", "↔" to "↔", "∈" to "∈", "⊆" to "⊆",
    )

    /**
     * ↔ 를 처음 배우는 판(월드 "그리고"의 13번). 이 판을 깼으면 ↔ 칩을 낸다. 카드에 적힌 ↔ 는 따지지 않는다:
     * 실수 나무의 정의 카드 `le_def` 에 ↔ 가 적혀 있지만, 그 카드를 받았다고 ↔ 를 배운 것은 아니다.
     * ↔ 로 만든 내 정리는 판에서 `rw` 에도, 한쪽 화살표만 `apply` 에도 쓸 수 있다.
     */
    private const val IFF_STAGE = "and.13"

    /**
     * 식 칸의 칩. 연산과 관계는 가진 카드의 식에 한 번이라도 나온 기호만 나온다:
     * 온실이 막 열린 사람(덧셈 보스를 깨서 곱셈과 뺄셈의 규칙 카드를 받은 사람)에게는 `+ * - succ =` 가 보이고,
     * 부등식 카드를 얻으면 `≤` 가 생긴다.
     * 증명할 수단이 없는 식을 적게 되는 일을 줄이려는 것이다. 직접 입력은 막지 않는다.
     *
     * ↔ 만은 [worlds] 를 주면 열리기 전에도 잠긴 칩으로 보인다(1.15). 1.14 에서 ↔ 칩을 더했지만 그리고 13번을 깨기 전에는
     * 칩이 아예 없어서, 더했다는 단추가 없다는 건의가 왔다. 잠긴 칩을 누르면 어느 판에서 열리는지 알려 준다.
     *
     * `∈` 와 집합의 차 `\` 는 원소 종류가 열리면 낸다. 집합 월드의 카드는 `⊆` 로만 적혀 `∈` 가 적힌 카드가 없는데, 원소 글자는 `∈` 없이 쓸 데가 없다.
     */
    fun chips(progress: Progress, worlds: Worlds? = null): Chips {
        val iffOpen = IFF_STAGE in progress.cleared
        val seen = progress.cards.filter { it.source != null }.joinToString("\n") { it.card.statement }.replace("↔", " ") +
            (if (iffOpen) "\n↔" else "") + (if (Sort.ELEM in sorts(progress)) "\n∈ \\ " else "")
        val iffLocked = if (iffOpen || worlds == null) null else iffOpensAt(worlds)?.let { Chip("↔", it) }
        return Chips(
            atoms = (VARIABLES + SORT_LETTERS.filter { it.first in sorts(progress) }.flatMap { it.second } + NUMBERS).map { Chip(it) },
            ops = OPS.filter { (_, sign) -> sign in seen }.map { Chip(it.first) } + listOf("succ", "(", ")").map { Chip(it) },
            relations = listOf(Chip("=")) + RELATIONS.filter { (_, sign) -> sign in seen }.map { Chip(it.first) } + listOfNotNull(iffLocked),
        )
    }

    /** 잠긴 ↔ 칩의 안내. ↔ 를 배우는 판이 콘텐츠에 없으면 null 이고, 그때는 칩도 내지 않는다. */
    private fun iffOpensAt(worlds: Worlds): String? {
        val stage = worlds.stages.firstOrNull { it.id == IFF_STAGE } ?: return null
        val world = worlds.worlds.firstOrNull { it.id == stage.world }?.name ?: stage.world
        return GameText["greenhouse.chip_opens_at", "↔", world, worlds.stageNumber(stage.id)]
    }

    /**
     * 칩 하나를 식의 끝에 붙인다. 토큰 사이에는 빈칸 하나를 두되, 여는 괄호 뒤와 닫는 괄호 앞에는 두지 않는다.
     * 그래서 칩으로 적은 식은 Lean 이 보기 좋게 쓴 식과 같은 모양이다(`a + (b + c)`).
     */
    fun append(statement: String, chip: String): String {
        val base = statement.trimEnd()
        val glued = base.isEmpty() || base.endsWith("(") || chip == ")" || chip in POSTFIX
        return (if (glued) base + chip else "$base $chip").take(MAX_STATEMENT)
    }

    /** ⌫ : 마지막 토큰을 지운다. 괄호는 한 글자가 한 토큰이다. 직접 입력으로 붙여 쓴 것은 빈칸까지 한 덩어리로 지운다. */
    fun backspace(statement: String): String {
        val base = statement.trimEnd()
        if (base.isEmpty()) return ""
        if (base.last() == '(' || base.last() == ')') return base.dropLast(1).trimEnd()
        POSTFIX.firstOrNull { base.endsWith(it) }?.let { return base.dropLast(it.length).trimEnd() }
        val cut = base.indexOfLast { it == ' ' || it == '(' }
        return base.substring(0, cut + 1).trimEnd()
    }

    // ───────────── 증명 ─────────────

    /**
     * 증명 화면에 넘길 판. 증명 화면은 판 하나를 여는 것으로 만들어져 있어서, 내 정리를 판의 모습으로 싼다.
     * 택틱은 지금까지 배운 것 전부이고, 힌트와 기준 수, 보상은 없다. 손패는 [hand] 가 따로 준다.
     */
    fun stageFor(theorem: CustomTheorem, progress: Progress): Stage = Stage(
        id = theorem.draftId,
        world = WORLD,
        name = bare(theorem.name),
        kind = StageKind.THEOREM,
        theorem = "",
        statement = theorem.statement,
        goal = StageGoal(emptyList(), theorem.card.statement),
        teaches = "",
        par = 0,
        hints = emptyList(),
        tactics = progress.tactics,
        cards = emptyList(),
        tidyLocked = false,
        solution = emptyList(),
        given = Given(emptyList(), emptyList()),
        reward = Reward(emptyList(), 0, emptyList()),
    )

    /**
     * 증명 화면의 손패: 그 정리의 글자 종류와 같은 이름공간에서 가진 카드 전부와 증명된 내 정리.
     * 군에 대한 정리는 군의 카드로 증명한다(서버도 그 이름공간을 열어 둔다). 지금 증명하려는 정리 자신은 뺀다.
     */
    fun hand(theorem: CustomTheorem, progress: Progress): List<HandCard> =
        progress.greenhouseHand(except = theorem.leanName, ns = theorem.namespace).map(Hand::fromOwned)

    /**
     * 서버가 준 "증명에 들어간 상수"에서 카드인 것만 남긴다: 콘텐츠의 카드와 다른 내 정리.
     * 택틱이 남긴 것(`MyNat.induction`)은 카드가 아니라 버린다. 이것이 [CustomTheorem.uses] 가 된다.
     */
    fun usedCards(uses: List<String>, worlds: Worlds, theorems: List<CustomTheorem>): List<CardId> {
        val known = worlds.cards.filter { it.playable }.map { it.id }.toSet() + theorems.map { it.leanName }
        return uses.filter { it in known }.distinct()
    }

    // ───────────── 카테고리 ─────────────

    /**
     * 내 정리에 고를 수 있는 카테고리: 그 정리와 같은 이름공간에서 가진 카드에 한 번이라도 나온 연산과 지금의 카테고리.
     * 손패의 연산 탭과 같은 것이라, 아직 배우지 않은 연산이나 그 분야에 없는 연산(군의 add)은 나오지 않는다.
     * 순서는 배우는 순서([CardOp])다.
     */
    fun categories(theorem: CustomTheorem, progress: Progress): List<CardOp> {
        val seen = progress.greenhouseHand(ns = theorem.namespace).filter { it.source != null }.mapNotNull { CardOp.of(it.card.op) }.toSet()
        return CardOp.entries.filter { it in seen || it == theorem.category }
    }

    /**
     * 카테고리 칩에 적는 이름. 손패의 탭과 같다([Hand.opLabel]): 화살표 묶음은 자연수에서는 `succ`, 다른 분야에서는 `logic` 이다.
     */
    fun categoryLabel(op: CardOp, theorem: CustomTheorem): String =
        if (op == CardOp.LOGIC && theorem.namespace != "MyNat") "logic" else op.label

    // ───────────── 목록 ─────────────

    /** [theorem] 을 증명에 쓴 다른 내 정리. 하나라도 있으면 [theorem] 은 지울 수 없다(쓰는 쪽을 먼저 지운다). */
    fun dependents(theorem: CustomTheorem, theorems: List<CustomTheorem>): List<CustomTheorem> =
        theorems.filter { it.id != theorem.id && theorem.leanName in it.uses && it.status != CustomStatus.CONJECTURE }

    /** 앱을 켤 때 다시 등록할 정리, 증명한 순서대로. 나중에 증명한 정리가 먼저 증명한 정리를 쓸 수 있다. */
    fun replayOrder(theorems: List<CustomTheorem>): List<CustomTheorem> =
        theorems.filter { it.status != CustomStatus.CONJECTURE && it.script.isNotEmpty() }.sortedWith(compareBy({ it.provedAt }, { it.id }))

    /** 목록에 그릴 순서: 아직 증명하지 않은 것이 앞, 그 뒤로 증명한 순서. */
    fun listOrder(theorems: List<CustomTheorem>): List<CustomTheorem> =
        theorems.sortedWith(compareBy({ it.proved }, { if (it.proved) it.provedAt else it.createdAt }, { it.id }))

    /** "증명에 쓴 카드: add_comm, «가운데_바꾸기»". 쓴 카드가 없으면(`rfl` 만으로 끝난 증명) null. */
    fun usesNote(theorem: CustomTheorem, worlds: Worlds, theorems: List<CustomTheorem>): String? {
        val names = theorem.uses.mapNotNull { id ->
            worlds.cards.firstOrNull { it.id == id }?.name ?: theorems.firstOrNull { it.leanName == id }?.name
        }
        return if (names.isEmpty()) null else GameText["greenhouse.back.uses", names.joinToString(", ")]
    }

    /**
     * 온실 목록에서 정리를 눌렀을 때 올라오는 뒷면. 증명한 정리는 둔 수와 쓴 카드를 보여 주고,
     * 다른 정리가 쓰고 있으면 왜 지울 수 없는지 적는다. 추측에는 증명이 없다.
     */
    fun back(theorem: CustomTheorem, theorems: List<CustomTheorem>, worlds: Worlds): CardBack {
        val card = InventoryCard(theorem.leanName, CardKind.CUSTOM, theorem.name, theorem.card.statement, greenhouseOrigin(theorem.namespace), source = null)
        val neededBy = dependents(theorem, theorems).map { it.name }
        val note = when (theorem.status) {
            CustomStatus.CONJECTURE -> GameText["greenhouse.back.conjecture"]
            CustomStatus.RECHECK_FAILED -> GameText["greenhouse.back.failed"]
            CustomStatus.PROVED -> listOfNotNull(
                usesNote(theorem, worlds, theorems),
                if (neededBy.isEmpty()) null else GameText["greenhouse.back.needed_by", neededBy.joinToString(", ")],
            ).joinToString("\n").ifEmpty { null }
        }
        val shown = theorem.script.isNotEmpty() && theorem.status != CustomStatus.CONJECTURE
        return CardBack(
            card = card,
            subtitle = GameText["back.custom"],
            proofTitle = if (shown) GameText["back.proof_title", theorem.script.sumOf(ProofUiState::movesOf)] else null,
            script = if (shown) theorem.script else emptyList(),
            note = note,
            replay = null,
            stale = theorem.status == CustomStatus.RECHECK_FAILED,
        )
    }
}
