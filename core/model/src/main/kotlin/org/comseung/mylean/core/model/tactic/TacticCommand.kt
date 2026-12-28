package org.comseung.mylean.core.model.tactic

/**
 * 택틱 한 줄의 작은 문법 트리. 카드 조립은 이 트리를 채워 가는 일이고,
 * Lean 에 가는 것은 언제나 [render] 가 만든 문자열이다.
 *
 * 텍스트가 기준이고 트리는 화면용이다. 저장·재생·카드 뒷면은 모두 문자열을 쓴다.
 */
sealed interface TacticCommand {
    data object Rfl : TacticCommand

    /** `rw [규칙, …]`. [occurrence] 가 있으면 그 번째 자리만 바꾸는 `nth_rw` 가 된다. */
    data class Rw(
        val rules: List<RwRule>,
        val at: Location = Location.Goal,
        val occurrence: Int? = null,
    ) : TacticCommand

    data class Induction(val variable: String) : TacticCommand
    data class Exact(val term: TermRef) : TacticCommand

    /**
     * `apply c` 는 목표를 c 의 입구로 바꾸고, `apply c at h` 는 가정 h 를 c 의 출구로 바꾼다.
     * c 가 ↔ 카드나 가정이면 [side] 가 그 가운데 한쪽 화살표를 고른다: `apply c.mp`(→), `apply c.mpr`(←).
     */
    data class Apply(val term: TermRef, val at: Location = Location.Goal, val side: IffSide? = null) : TacticCommand

    /** 이름을 쓰지 않은 `intro` 는 게임이 새 가정을 `h` 라고 부른다. */
    data class Intro(val names: List<String> = emptyList()) : TacticCommand
    data class Cases(val variable: String) : TacticCommand
    data class Use(val expr: String) : TacticCommand
    /**
     * 가정 [from] 에서 수를 꺼낸다. 게임의 수는 `obtain h` 이고([pattern] 이 비어 있다), 꺼낸 수와 식의 이름은 서버가 붙인다.
     * [pattern] 이 있으면 Lean 의 `obtain ⟨c, hc⟩ := h` 로, 입력줄에 친 것을 읽었을 때만 생긴다.
     */
    data class Obtain(val pattern: List<String>, val from: String) : TacticCommand

    /**
     * `have h4 := le_trans h1 h2`: 카드나 화살표 가정 [head] 에 가정과 수([args])를 넣어 새 가정 [name] 을 만든다.
     * [args] 는 가정의 이름이거나 수의 식이다. 어느 칸에 무엇이 들어가는지는 서버가 정한다.
     */
    data class Have(val name: String, val head: String, val args: List<String> = emptyList()) : TacticCommand

    /**
     * `set c := m + n + m`: 칠판에 보이는 식 [expr] 에 이름 [name] 을 붙인다(치환). 새 글자와 가정 `hc : 식 = c` 가 생기고
     * 칠판은 그대로다. 어떤 식에 붙일 수 있는지와 이름은 서버가 정해 목표에 붙여 준다.
     */
    data class Set(val name: String, val expr: String) : TacticCommand
    data object Left : TacticCommand
    data object Right : TacticCommand
    data object Contradiction : TacticCommand

    /** "그리고" 목표와 ↔ 목표를 둘로 나눈다. */
    data object Constructor : TacticCommand

    /** 「정돈」. 장착한 카드로 `simp only [...]` 를 만든다. */
    data class Tidy(val equipped: List<String>) : TacticCommand

    /** 커맨드 라인에서 직접 쓴 줄 가운데 트리로 복원하지 못한 것. 그대로 Lean 에 보낸다. */
    data class Raw(val text: String) : TacticCommand
}

/** ↔ 의 두 화살표. [MP] 는 왼쪽에서 오른쪽(→), [MPR] 은 오른쪽에서 왼쪽(←). Lean 에서는 `c.mp`, `c.mpr` 이다. */
enum class IffSide(val field: String) {
    MP("mp"),
    MPR("mpr"),
}

/** 택틱을 어디에 적용하는지: 목표 또는 가정 하나. */
sealed interface Location {
    data object Goal : Location
    data class Hyp(val name: String) : Location
}

data class RwRule(val term: TermRef, val reverse: Boolean = false)

/**
 * 택틱 안에서 이름으로 가리키는 것: 카드(+인자) 또는 가정.
 * [name] 은 Lean 텍스트에 쓰는 이름이다(카드는 `worlds.json` 의 `name`, 예: `add_succ`).
 */
sealed interface TermRef {
    val name: String

    data class Card(override val name: String, val args: List<String> = emptyList()) : TermRef
    data class Hyp(override val name: String) : TermRef
}

/** 트리를 Lean 택틱 문자열 한 줄로 바꾼다. 조립대와 입력창이 같은 줄을 내는지는 이 함수 하나에 달려 있다. */
fun TacticCommand.render(): String = when (this) {
    TacticCommand.Rfl -> "rfl"
    is TacticCommand.Rw -> buildString {
        if (occurrence != null) append("nth_rw ").append(occurrence).append(' ') else append("rw ")
        append(rules.joinToString(", ", "[", "]") { it.render() })
        append(at.suffix())
    }
    is TacticCommand.Induction -> "induction $variable"
    is TacticCommand.Exact -> "exact ${term.render()}"
    is TacticCommand.Apply -> "apply ${term.render(side)}${at.suffix()}"
    is TacticCommand.Intro -> (listOf("intro") + names).joinToString(" ")
    is TacticCommand.Cases -> "cases $variable"
    is TacticCommand.Use -> "use $expr"
    is TacticCommand.Obtain -> if (pattern.isEmpty()) "obtain $from" else "obtain ⟨${pattern.joinToString(", ")}⟩ := $from"
    is TacticCommand.Have -> "have $name := " + (listOf(head) + args.map(::renderArg)).joinToString(" ")
    is TacticCommand.Set -> "set $name := $expr"
    TacticCommand.Left -> "left"
    TacticCommand.Right -> "right"
    TacticCommand.Contradiction -> "contradiction"
    TacticCommand.Constructor -> "constructor"
    is TacticCommand.Tidy -> "simp only ${equipped.joinToString(", ", "[", "]")}"
    is TacticCommand.Raw -> text.trim()
}

fun RwRule.render(): String = (if (reverse) "← " else "") + term.render()

fun TermRef.render(): String = when (this) {
    is TermRef.Hyp -> name
    is TermRef.Card -> (listOf(name) + args.map(::renderArg)).joinToString(" ")
}

/** ↔ 의 한쪽 화살표: `c.mp`, 인자가 있으면 `(c a b).mp`. [side] 가 없으면 [render] 와 같다. */
fun TermRef.render(side: IffSide?): String = when {
    side == null -> render()
    this is TermRef.Card && args.isNotEmpty() -> "(${render()}).${side.field}"
    else -> "$name.${side.field}"
}

/** `at h` 꼬리. 목표면 빈 문자열. */
fun Location.suffix(): String = when (this) {
    Location.Goal -> ""
    is Location.Hyp -> " at $name"
}

/** 인자가 한 덩어리가 아니면 괄호로 감싼다: `b + c` 는 `(b + c)`. 반대수 `-a` 도 감싼다: 그냥 두면 Lean 이 빼기로 읽는다. */
private fun renderArg(arg: String): String {
    val a = arg.trim()
    return if ((a.any { it.isWhitespace() } || a.startsWith("-")) && !isParenthesized(a)) "($a)" else a
}

/** 맨 앞 `(` 가 맨 끝 `)` 와 짝인지. `(a) + (b)` 는 아니다. */
internal fun isParenthesized(s: String): Boolean {
    if (s.length < 2 || s.first() != '(' || s.last() != ')') return false
    var depth = 0
    for ((i, c) in s.withIndex()) {
        if (c == '(') depth++
        if (c == ')') depth--
        if (depth == 0 && i < s.length - 1) return false
    }
    return depth == 0
}
