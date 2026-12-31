package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.print
import org.comseung.mylean.core.model.tactic.IffSide
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.RwRule
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TermRef
import org.comseung.mylean.core.model.tactic.render
import org.comseung.mylean.core.model.tactic.suffix

/**
 * 조립대에 올라와 있는, 아직 적용하지 않은 한 수.
 *
 * 조립대는 이 값을 그리고 입력창은 [toLean] 을 보여 준다. 입력창을 고치면 파서가 이 값을 다시 만든다.
 * 둘은 같은 한 줄을 다르게 보여 줄 뿐이다.
 */
data class TacticDraft(
    /** 고른 택틱 카드(`rw`, `rfl`, `induction`, `tidy`, `exact`, `intro`, `apply`, `contradiction`, `cases`, `use`, `obtain`, `left`, `right`). 아직 고르지 않았으면 null. */
    val tactic: String? = null,
    /** `rw` 의 슬롯에 넣은 카드들. 비어 있으면 빈 슬롯이다. */
    val rules: List<RwRule> = emptyList(),
    /** `rw` 와 `apply` 를 어디에 대는지: 목표 또는 가정 하나. */
    val at: Location = Location.Goal,
    /** 몇 번째 자리만 바꿀지(`nth_rw`). 목표나 가정의 자리를 골라 정한다. */
    val occurrence: Int? = null,
    /** `induction` 과 `cases` 의 변수. */
    val variable: String? = null,
    /** 「정돈」에 넣은 카드 이름, `simp only [...]` 안의 순서대로. */
    val equipped: List<String> = emptyList(),
    /**
     * `use` 의 값 슬롯. `use` 카드를 눌러 칩으로 조립할 때만 있다.
     * 입력줄에 친 `use …` 는 여기로 오지 않고 [raw](직접 입력)가 된다. 앱은 값 문자열을 다시 읽지 않는다.
     */
    val value: UseValue? = null,
    /** 카드로 복원하지 못한 줄. 조립대에는 "직접 입력"으로 보이고 그대로 Lean 에 간다. */
    val raw: String? = null,
    /** `exact`, `apply` 의 슬롯에 넣은 가정이나 카드 한 장, `obtain` 의 슬롯에 넣은 가정. 비어 있으면 null. */
    val term: TermRef? = null,
    /** `have` 의 칸. `have` 카드를 눌러 조립할 때만 있다. 카드나 화살표 가정은 [term] 에 오른다. */
    val have: HaveSlots? = null,
    /**
     * `apply` 의 슬롯에 ↔ 카드나 가정을 넣었을 때 쓰는 화살표. 방향 토글이 정한다: → 는 `.mp`, ← 는 `.mpr`.
     * ↔ 가 아닌 것을 넣었으면 null 이다.
     */
    val side: IffSide? = null,
    /** `set` 으로 이름을 붙이려고 고른 식. `set` 단추를 누르고 칠판의 버블에서 고른다. 고르기 전에는 null. */
    val named: SetPick? = null,
) {
    val isEmpty: Boolean get() = tactic == null && raw == null

    /** 방향 토글이 가리키는 값: `rw` 는 마지막 규칙의 방향, `apply` 는 ↔ 의 어느 쪽 화살표인지. */
    val reverse: Boolean get() = if (tactic == APPLY) side == IffSide.MPR else rules.lastOrNull()?.reverse ?: false

    /** 적용할 수 있는 한 수. 슬롯이 비었거나 변수를 고르지 않았으면 null. */
    fun toCommand(): TacticCommand? = when {
        raw != null -> TacticCommand.Raw(raw)
        tactic == RFL -> TacticCommand.Rfl
        tactic == RW -> if (rules.isEmpty()) null else TacticCommand.Rw(rules, at, occurrence)
        tactic == INDUCTION -> variable?.let { TacticCommand.Induction(it) }
        tactic == CASES -> variable?.let { TacticCommand.Cases(it) }
        tactic == CONTRADICTION -> TacticCommand.Contradiction
        tactic == TIDY -> if (equipped.isEmpty()) null else TacticCommand.Tidy(equipped)
        tactic == EXACT -> term?.let { TacticCommand.Exact(it) }
        tactic == APPLY -> term?.let { TacticCommand.Apply(it, at, side) }
        tactic == INTRO -> TacticCommand.Intro()
        tactic == OBTAIN -> (term as? TermRef.Hyp)?.let { TacticCommand.Obtain(emptyList(), it.name) }
        tactic == LEFT -> TacticCommand.Left
        tactic == CONSTRUCTOR -> TacticCommand.Constructor
        tactic == RIGHT -> TacticCommand.Right
        tactic == HAVE -> term?.let { head -> have?.takeIf { it.complete }?.let { TacticCommand.Have(it.name, head.name, it.args()) } }
        tactic == USE -> value?.takeIf { it.complete }?.let { TacticCommand.Use(it.print()) }
        tactic == SET -> named?.let { TacticCommand.Set(it.name, it.expr) }
        else -> null
    }

    /** 입력창에 찍히는 줄. 빈 슬롯은 ☐ 로 보인다. */
    fun toLean(): String = toCommand()?.render() ?: when (tactic) {
        RW -> (if (occurrence != null) "nth_rw $occurrence " else "rw ") + "[$SLOT]" + at.suffix()
        INDUCTION -> "induction $SLOT"
        CASES -> "cases $SLOT"
        TIDY -> "simp only [$SLOT]"
        EXACT -> "exact $SLOT"
        OBTAIN -> "obtain $SLOT"
        APPLY -> "apply $SLOT" + at.suffix()
        USE -> "use " + (value ?: UseValue()).print(SLOT)
        SET -> "set $SLOT"
        HAVE -> "have " + (have?.name ?: "h") + " := " + (listOf(term?.name ?: SLOT) + have?.args(SLOT).orEmpty().map { if (' ' in it) "($it)" else it }).joinToString(" ")
        else -> ""
    }

    companion object {
        const val RFL = "rfl"
        const val RW = "rw"
        const val INDUCTION = "induction"

        /** 함의 숲의 수. 슬롯에는 가정이나 카드의 이름 하나만 들어간다(서버 규칙과 같다). */
        const val EXACT = "exact"
        const val INTRO = "intro"
        const val APPLY = "apply"

        /** 소거의 수. `contradiction` 은 슬롯 없이 바로 적용하고, `cases` 는 `induction` 처럼 수 하나를 고른다. */
        const val CONTRADICTION = "contradiction"
        const val CASES = "cases"

        /** 부등식의 수. `obtain` 은 슬롯에 가정 하나를 받고, `left` 와 `right` 는 슬롯 없이 바로 적용한다. */
        const val OBTAIN = "obtain"
        const val LEFT = "left"
        const val RIGHT = "right"

        /** 가정을 바꿔 쓰는 `rw … at h` 를 여는 택틱 카드의 id. 택틱 줄의 단추는 아니고 `rw` 의 대상 토글을 연다. */
        const val AT = "at"

        /** 값 제시. "어떤 수가 있다"는 목표에 그 수를 내놓는다. */
        const val USE = "use"

        /** 카드에 가정과 수를 넣어 새 가정을 만든다. 칸은 카드가 정하고([HaveSlots]), 새 가정의 이름은 앱이 붙인다. */
        const val HAVE = "have"

        /** 치환: 칠판의 긴 식에 이름을 붙인다. 새 글자와 가정 `hc : 식 = c` 가 생긴다. 고를 식과 이름은 엔진이 목표에 붙여 준다. */
        const val SET = "set"

        /** "또는" 가정을 가르는 `cases h` 를 여는 택틱 카드의 id. 택틱 줄의 단추는 아니고 `cases` 의 선택지에 가정을 더한다. */
        const val CASES_OR = "cases_or"

        /** "그리고" 가정과 ↔ 가정을 두 줄로 가르는 `cases h` 를 여는 택틱 카드의 id. [CASES_OR] 처럼 단추가 아니다. */
        const val CASES_AND = "cases_and"

        /** "그리고" 목표와 ↔ 목표를 둘로 나눈다. 슬롯 없이 바로 적용한다. */
        const val CONSTRUCTOR = "constructor"

        /** 「정돈」. Lean 에 가는 줄은 `simp only [...]` 이고, 이 이름은 택틱 줄의 단추와 콘텐츠의 카드 id 다. */
        const val TIDY = "tidy"
        const val SLOT = "☐"

        val EMPTY = TacticDraft()

        /** 친 줄을 읽은 결과로 조립대를 다시 만든다. 조립대가 그릴 줄 모르는 택틱은 "직접 입력"이 된다. */
        fun from(command: TacticCommand): TacticDraft = when (command) {
            TacticCommand.Rfl -> TacticDraft(tactic = RFL)
            is TacticCommand.Rw -> TacticDraft(RW, command.rules, command.at, command.occurrence)
            is TacticCommand.Induction -> TacticDraft(INDUCTION, variable = command.variable)
            is TacticCommand.Tidy -> TacticDraft(TIDY, equipped = command.equipped)
            is TacticCommand.Exact -> if (command.term.isBare()) TacticDraft(EXACT, term = command.term) else raw(command)
            is TacticCommand.Apply -> if (command.term.isBare()) TacticDraft(APPLY, at = command.at, term = command.term, side = command.side) else raw(command)
            is TacticCommand.Intro -> if (command.names.isEmpty()) TacticDraft(INTRO) else raw(command)
            is TacticCommand.Cases -> TacticDraft(CASES, variable = command.variable)
            TacticCommand.Contradiction -> TacticDraft(CONTRADICTION)
            is TacticCommand.Obtain -> if (command.pattern.isEmpty()) TacticDraft(OBTAIN, term = TermRef.Hyp(command.from)) else raw(command)
            is TacticCommand.Set -> TacticDraft(SET, named = SetPick(command.name, command.expr))
            TacticCommand.Left -> TacticDraft(LEFT)
            TacticCommand.Constructor -> TacticDraft(CONSTRUCTOR)
            TacticCommand.Right -> TacticDraft(RIGHT)
            else -> raw(command)
        }

        /** 인자를 붙이지 않은 이름 하나인지. `exact add_zero a` 처럼 인자를 붙인 줄은 조립대가 그리지 않는다. */
        private fun TermRef.isBare(): Boolean = this !is TermRef.Card || args.isEmpty()

        private fun raw(command: TacticCommand): TacticDraft =
            command.render().let { if (it.isEmpty()) EMPTY else TacticDraft(raw = it) }
    }
}

/** `set` 으로 이름을 붙이려고 고른 식 [expr] 과 새 글자의 이름 [name]. 새 가정의 이름은 [hyp] 다(`c` 면 `hc`). */
data class SetPick(val name: String, val expr: String, val hyp: String = "h$name")

/**
 * `have` 의 조립대에 카드를 올렸을 때의 칸과 그 안에 든 것.
 *
 * 칸의 수와 모양은 카드가 정한다(`worlds.json` 의 `slots`, 화살표 가정은 화살표 앞의 식들).
 * 여기서 만든 줄이 맞는지, 적용하면 무엇이 생기는지는 엔진이 답한다.
 */
data class HaveSlots(
    /** 새 가정의 이름. 조립을 시작할 때 화면의 가정 이름을 보고 정한다([nextName]). */
    val name: String,
    /** 가정 칸마다 그 칸이 받는 모양(`a ≤ b`). */
    val shapes: List<String> = emptyList(),
    /** 가정 칸에 넣은 가정의 이름. 빈 칸은 null. [shapes] 와 길이가 같다. */
    val hyps: List<String?> = shapes.map { null },
    /** 수 칸의 이름(카드에 적힌 글자, `c`). */
    val labels: List<String> = emptyList(),
    /** 수 칸의 값. [labels] 와 길이가 같다. */
    val nums: List<UseValue> = labels.map { UseValue() },
    /** 수 칸을 만진 순서(칸 번호). ⌫ 가 마지막 것부터 되돌리고, 연산 칩은 마지막 칸에 붙는다. */
    val trail: List<Int> = emptyList(),
    /** 카드에 적힌 문장. [template] 이 만들어질 가정의 모양을 보여 주는 데만 쓴다. */
    val statement: String = "",
) {
    /** 수 칸의 번호표(①, ②). 카드의 글자(`a`)는 칠판의 수와 헷갈려서 화면에 적지 않는다. */
    fun mark(index: Int): String = MARKS.getOrElse(index) { "#${index + 1}" }

    /**
     * 만들어질 가정의 모양: 카드의 문장에서 수 칸의 글자를 번호표나 넣은 값으로 바꾼 것(`① ≤ ① + ②`, `c ≤ c + ②`).
     * 수 칸이 없거나 문장을 읽지 못하면 null. 보여 주기만 하고, 실제로 생길 가정은 엔진이 답한다.
     */
    fun template(): String? {
        if (labels.isEmpty()) return null
        val e = Expr.parse(statement) ?: return null
        val filled = labels.indices.associate { i ->
            labels[i] to ((if (nums[i].complete) Expr.parse(nums[i].print()) else null) ?: Expr.Var(mark(i)))
        }
        fun go(x: Expr): Expr = when (x) {
            is Expr.Var -> filled[x.name] ?: x
            is Expr.App -> Expr.App(x.op, x.args.map(::go))
            else -> x
        }
        return go(e).print()
    }

    /** 칸이 다 찼는지. 그래야 적용할 수 있다. */
    val complete: Boolean get() = hyps.none { it == null } && nums.all { it.complete }

    /** 연산 칩이 붙을 수 칸: 마지막으로 만진 칸, 아직 만지지 않았으면 첫 칸. 수 칸이 없으면 null. */
    val focus: Int? get() = if (nums.isEmpty()) null else trail.lastOrNull() ?: 0

    /** 재료 칩이 들어갈 칸: 만지던 칸에 빈칸이 있으면 거기, 아니면 빈칸이 있는 첫 칸. */
    private val atomSlot: Int?
        get() = focus?.takeIf { nums[it].canAtom } ?: nums.indexOfFirst { it.canAtom }.takeIf { it >= 0 }

    val canAtom: Boolean get() = atomSlot != null
    val canInfix: Boolean get() = focus?.let { nums[it].canInfix } == true
    val canPrefix: Boolean get() = focus?.let { nums[it].canPrefix } == true
    val canSign: Boolean get() = focus?.let { nums[it].canSign } == true
    val canBack: Boolean get() = trail.isNotEmpty()

    /** 가정을 빈 칸에 앞에서부터 넣는다. 빈 칸이 없으면 그대로다. */
    fun putHyp(hyp: String): HaveSlots {
        val i = hyps.indexOf(null)
        return if (i < 0) this else copy(hyps = hyps.toMutableList().also { it[i] = hyp })
    }

    /** 찬 가정 칸을 눌러 비운다. */
    fun clearHyp(index: Int): HaveSlots =
        if (index !in hyps.indices) this else copy(hyps = hyps.toMutableList().also { it[index] = null })

    fun atom(text: String): HaveSlots = atomSlot?.let { edit(it) { v -> v.atom(text) } } ?: this

    fun infix(op: String): HaveSlots = focus?.let { edit(it) { v -> v.infix(op) } } ?: this

    fun prefix(op: String): HaveSlots = focus?.let { edit(it) { v -> v.prefix(op) } } ?: this

    fun sign(op: String): HaveSlots = focus?.let { edit(it) { v -> v.sign(op) } } ?: this

    fun postfix(op: String): HaveSlots = focus?.let { edit(it) { v -> v.postfix(op) } } ?: this

    /** ⌫ : 수 칸에 한 마지막 동작을 되돌린다. */
    fun back(): HaveSlots {
        val i = trail.lastOrNull() ?: return this
        return copy(nums = nums.toMutableList().also { it[i] = it[i].back() }, trail = trail.dropLast(1))
    }

    /** 수 칸을 눌러 그 칸을 만지던 칸으로 삼는다. 값은 그대로다. */
    fun focusOn(index: Int): HaveSlots = if (index !in nums.indices || focus == index) this else copy(trail = trail + index, nums = nums.toMutableList().also { it[index] = it[index].touched() })

    /** 카드 뒤에 차례로 붙는 것: 넣은 가정, 그 뒤에 수. 빈 칸은 [hole] 로 나온다. */
    fun args(hole: String? = null): List<String> =
        hyps.map { it ?: hole ?: "" } + nums.map { it.print(hole ?: TacticDraft.SLOT) }

    private fun edit(index: Int, change: (UseValue) -> UseValue): HaveSlots {
        val next = change(nums[index])
        return if (next == nums[index]) this else copy(nums = nums.toMutableList().also { it[index] = next }, trail = trail + index)
    }

    companion object {
        private val MARKS = listOf("①", "②", "③", "④", "⑤", "⑥")

        /**
         * 새 가정의 이름: 화면의 `h`, `h2`, `h3`, … 가운데 가장 큰 번호의 다음(`h` 는 1번). 하나도 없으면 `h`.
         * 서버는 이미 있는 이름을 받지 않는다.
         */
        fun nextName(taken: Collection<String>): String {
            val top = taken.mapNotNull { name ->
                when {
                    name == "h" -> 1
                    name.startsWith("h") -> name.drop(1).toIntOrNull()?.takeIf { it >= 1 && name == "h$it" }
                    else -> null
                }
            }.maxOrNull() ?: return "h"
            return "h${top + 1}"
        }
    }
}
