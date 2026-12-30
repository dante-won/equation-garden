package org.comseung.mylean.core.model.expr

/**
 * 게임에 나오는 식(`a + succ b = succ (a + b)`)의 작은 트리.
 *
 * Lean 을 대신하지 않는다. 쓰이는 곳은 둘이다. 화면이 카드의 모양(`□ + 0`)과 바뀔 자리를 미리 보여 줄 때,
 * 그리고 Lean 없이 화면을 만들 때 쓰는 가짜 엔진. 판정은 언제나 Lean 이 한다.
 */
sealed interface Expr {
    data class Var(val name: String) : Expr
    data class Lit(val value: String) : Expr

    /** 연산자(`=`, `+`, `*`, `^`)나 함수(`succ`)에 인자를 준 것. */
    data class App(val op: String, val args: List<Expr>) : Expr

    companion object {
        /** 식을 읽는다. 읽지 못하면 null. */
        fun parse(text: String): Expr? = try {
            ExprParser(text).parseAll()
        } catch (_: ExprSyntaxException) {
            null
        }
    }
}

/** 뿌리에서 내려오는 인자 번호. 프로토콜의 `path` 와 같다. */
typealias ExprPath = List<Int>

/** [print] 가 쓴 문자열에서 하위 식 하나가 차지하는 자리(괄호는 빼고). */
data class ExprSpan(val path: ExprPath, val start: Int, val end: Int)

/**
 * 등식 하나. [patternVars] 는 무엇으로든 채울 수 있는 자리(카드의 `a`, `b`). 가정은 비어 있다.
 * [iff] 이면 등식이 아니라 `P ↔ Q` 다. `rw` 는 그것도 등식처럼 써서, 식 안의 명제 `P` 를 `Q` 로 바꾼다.
 */
data class Equation(val lhs: Expr, val rhs: Expr, val patternVars: List<String>, val iff: Boolean = false) {

    fun reversed(): Equation = Equation(rhs, lhs, patternVars, iff)

    /**
     * 찾을 모양([lhs])에는 없고 바꿔 넣을 식([rhs])에만 있는 빈칸. 거꾸로 쓴 `mul_zero`(`0` → `□ * 0`)의 `□` 가 그렇다.
     * 맞는 곳을 찾아도 이 빈칸은 정해지지 않으므로, 카드에 수를 적어 줘야 한다(`rw [← mul_zero a]`).
     */
    val freeVars: List<String>
        get() {
            val found = lhs.variables().toSet()
            return rhs.variables().filter { it in patternVars && it !in found }.distinct()
        }

    /** 앞에서부터 [args] 로 자리를 채운다. `add_comm b c` 의 `b`, `c`. */
    fun applyArgs(args: List<Expr>): Equation? {
        if (args.size > patternVars.size) return null
        val binding = patternVars.zip(args).toMap()
        return Equation(lhs.instantiate(binding), rhs.instantiate(binding), patternVars.drop(args.size), iff)
    }

    companion object {
        /** 카드에 적힌 식. 나오는 변수는 모두 채울 수 있는 자리이고, 순서는 처음 나온 순서다. */
        fun ofCard(statement: String): Equation? {
            val e = Expr.parse(statement) as? Expr.App ?: return null
            if (!e.isRewriting()) return null
            val (l, r) = e.args
            return Equation(l, r, (l.variables() + r.variables()).distinct().filter { it !in CONSTANTS }, iff = e.op == "↔")
        }

        /**
         * 글자처럼 읽히지만 채울 자리가 아닌 이름: 일어날 수 없는 사건 `∅` 와 반드시 일어나는 사건 `Ω`.
         * 자리로 치면 거꾸로 쓴 `inter_compl`(`∅` → `A ∩ Aᶜ`)이 "빈칸 하나뿐인 카드"로 읽혀 넣을 사건을 고를 수 없다.
         */
        private val CONSTANTS = setOf("∅", "Ω")

        /**
         * 가정의 식. 변수는 그 이름 그대로만 맞는다.
         * "모든 수에 대해"로 시작하는 등식(`∀ (x : G), f (f x) = f x`)은 묶인 글자(`x`)만 채울 수 있는 자리다.
         * 카드처럼 `rw [hf]` 로 쓰고, 맞는 곳이 여럿이면 수를 적어 준다(`rw [hb c]`).
         */
        fun ofHyp(type: String): Equation? {
            var e = Expr.parse(type) ?: return null
            val bound = ArrayList<String>()
            while (e is Expr.App && e.isBinder() && e.op.startsWith("∀ ")) {
                val names = e.op.removePrefix("∀ ").removeSuffix(",")
                val groups = BOUND_GROUP.findAll(names).map { it.groupValues[1] }.toList().ifEmpty { listOf(names) }
                bound += groups.flatMap { it.trim().split(' ') }.filter { it.isNotEmpty() }
                e = e.args[0]
            }
            return if (e is Expr.App && e.isRewriting()) Equation(e.args[0], e.args[1], bound, iff = e.op == "↔") else null
        }

        /** `(x y : G)` 의 `x y`. */
        private val BOUND_GROUP = Regex("""\(([^:()]+) : [^()]*\)""")

        /** `rw` 에 쓸 수 있는 모양: 등식, 또는 ↔. */
        private fun Expr.App.isRewriting(): Boolean = (op == "=" || op == "↔") && args.size == 2
    }
}

/** 나오는 변수 이름, 왼쪽부터. 겹칠 수 있다. */
fun Expr.variables(): List<String> = when (this) {
    is Expr.Var -> listOf(name)
    is Expr.Lit -> emptyList()
    is Expr.App -> args.flatMap { it.variables() }
}

/** 변수를 한꺼번에 바꿔 넣는다. */
fun Expr.instantiate(binding: Map<String, Expr>): Expr = when (this) {
    is Expr.Var -> binding[name] ?: this
    is Expr.Lit -> this
    is Expr.App -> Expr.App(op, args.map { it.instantiate(binding) })
}

/** [pattern] 이 이 식 전체와 맞는지. 맞으면 [binding] 에 채운 자리가 쌓인다. */
private fun Expr.matches(pattern: Expr, patternVars: Collection<String>, binding: MutableMap<String, Expr>): Boolean =
    when (pattern) {
        is Expr.Var ->
            if (pattern.name in patternVars) {
                val bound = binding[pattern.name]
                if (bound == null) { binding[pattern.name] = this; true } else bound == this
            } else {
                this == pattern
            }
        is Expr.Lit -> this == pattern
        is Expr.App -> this is Expr.App && op == pattern.op && args.size == pattern.args.size &&
            args.indices.all { args[it].matches(pattern.args[it], patternVars, binding) }
    }

/** 처음 맞는 자리와 그때 채워진 자리. */
data class Match(val path: ExprPath, val binding: Map<String, Expr>)

/**
 * [pattern] 이 처음 맞는 하위 식을 찾는다. Lean 의 `rw` 처럼 바깥에서 안으로, 왼쪽에서 오른쪽으로 본다.
 * 변수 하나뿐인 패턴은 아무 데나 맞으므로 받지 않는다(Lean 도 거절한다).
 */
fun Expr.findFirst(pattern: Expr, patternVars: Collection<String>): Match? {
    if (pattern is Expr.Var && pattern.name in patternVars) return null
    fun visit(e: Expr, path: ExprPath): Match? {
        val binding = HashMap<String, Expr>()
        if (e.matches(pattern, patternVars, binding)) return Match(path, binding)
        if (e is Expr.App) {
            e.args.forEachIndexed { i, arg -> visit(arg, path + i)?.let { return it } }
        }
        return null
    }
    return visit(this, emptyList())
}

/**
 * [pattern] 이 맞는 하위 식 전부와 그때마다 채워진 자리, [findFirst] 와 같은 순서(바깥에서 안으로, 왼쪽에서 오른쪽)로.
 * 맞은 식의 안쪽도 계속 본다. `a + (b + c)` 에서 `□ + □` 는 바깥 식과 `b + c` 두 곳에 맞는다.
 */
fun Expr.findAll(pattern: Expr, patternVars: Collection<String>): List<Match> {
    if (pattern is Expr.Var && pattern.name in patternVars) return emptyList()
    val out = ArrayList<Match>()
    fun visit(e: Expr, path: ExprPath) {
        val binding = HashMap<String, Expr>()
        if (e.matches(pattern, patternVars, binding)) out.add(Match(path, binding))
        if (e is Expr.App) e.args.forEachIndexed { i, arg -> visit(arg, path + i) }
    }
    visit(this, emptyList())
    return out
}

/** [target] 과 같은 하위 식의 자리들, 바깥에서 안으로 왼쪽에서 오른쪽으로. */
fun Expr.occurrences(target: Expr): List<ExprPath> {
    val out = ArrayList<ExprPath>()
    fun visit(e: Expr, path: ExprPath) {
        if (e == target) { out.add(path); return }
        if (e is Expr.App) e.args.forEachIndexed { i, arg -> visit(arg, path + i) }
    }
    visit(this, emptyList())
    return out
}

fun Expr.replaceAt(path: ExprPath, replacement: Expr): Expr {
    if (path.isEmpty()) return replacement
    val app = this as Expr.App
    return Expr.App(app.op, app.args.mapIndexed { i, a -> if (i == path[0]) a.replaceAt(path.drop(1), replacement) else a })
}

/** `rw` 한 번의 결과. */
sealed interface Rewrite {
    data class Done(val result: Expr) : Rewrite

    /** 맞는 자리가 없다. [pattern] 은 찾던 모양. */
    data class NoMatch(val pattern: Expr) : Rewrite

    /** 패턴이 변수 하나이거나, 바꿔 넣을 쪽에 채워지지 않은 자리가 남는다. 인자를 지정해야 한다. */
    data class Underdetermined(val pattern: Expr) : Rewrite

    /** [occurrence] 번째 자리가 없다. */
    data class NoSuchOccurrence(val found: Int) : Rewrite
}

/**
 * 등식의 왼쪽 모양을 찾아 오른쪽으로 바꾼다. 처음 맞는 자리에서 빈 자리가 정해지고,
 * 그와 같은 식은 모두 바뀐다([occurrence] 가 있으면 그 번째 하나만, 1부터).
 */
fun Expr.rewrite(equation: Equation, occurrence: Int? = null): Rewrite {
    val match = findFirst(equation.lhs, equation.patternVars)
        ?: return if (equation.lhs is Expr.Var && equation.lhs.name in equation.patternVars) {
            Rewrite.Underdetermined(equation.lhs)
        } else {
            Rewrite.NoMatch(equation.lhs)
        }
    val from = equation.lhs.instantiate(match.binding)
    val to = equation.rhs.instantiate(match.binding)
    if (to.variables().any { it in equation.patternVars && it !in match.binding }) {
        return Rewrite.Underdetermined(equation.lhs)
    }
    val places = occurrences(from)
    val chosen = if (occurrence == null) places else {
        listOf(places.getOrNull(occurrence - 1) ?: return Rewrite.NoSuchOccurrence(places.size))
    }
    return Rewrite.Done(chosen.fold(this) { e, path -> e.replaceAt(path, to) })
}

/** 카드의 모양을 빈칸으로 보여 준다: `a + 0` 은 `□ + 0`. */
fun Expr.shape(patternVars: Collection<String>): String =
    instantiate(patternVars.associateWith { Expr.Var("□") }).print()

// ───────────── 쓰기 ─────────────

internal fun precedence(op: String): Int? = when (op) {
    "↔" -> 20
    "→" -> 25
    "∨" -> 30
    "∧" -> 35
    "=", "≠", "≤", "<", "∣", "∈", "⊆" -> 50
    "+", "-", "∪" -> 65
    "*", "∩", "\\" -> 70
    "^" -> 75
    else -> null
}

private const val APP_PRECEDENCE = 1024

/** 뒤에 붙는 연산(`a⁻¹`)의 세기. 함수의 인자 자리(`succ a⁻¹`)에서도 괄호가 붙지 않는다. */
internal const val POSTFIX_PRECEDENCE = Int.MAX_VALUE - 1

/** 값 하나의 뒤에 붙여 적는 연산. 역원 `a⁻¹` 와 여집합 `Aᶜ` 다. */
internal val POSTFIX_OPS = setOf("⁻¹", "ᶜ")

/** `a⁻¹`, `(a * b)⁻¹` 처럼 뒤에 붙는 연산을 준 것인지. */
internal fun Expr.isPostfix(): Boolean = this is Expr.App && args.size == 1 && op in POSTFIX_OPS

/** 앞에 붙는 `-`(반대수 `-a`)의 세기. Lean 과 같다: `-a * b` 는 `(-a) * b`, 곱의 반대수는 `-(a * b)`. */
internal const val NEG_PRECEDENCE = 75

/** `-a`, `-(a * b)` 처럼 반대수를 적은 것인지. 빼기 `a - b` 와는 인자의 수로 가른다(서버 트리도 그렇게 보낸다). */
fun Expr.isNeg(): Boolean = this is Expr.App && args.size == 1 && op == "-"

/** `¬P`, `¬(P ∨ Q)` 처럼 "아니다"를 앞에 단 식인지. */
fun Expr.isNot(): Boolean = this is Expr.App && args.size == 1 && op == "¬"

/** `¬` 뒤에 오는 식의 세기. Lean 과 같다: `¬P ∧ Q` 는 `(¬P) ∧ Q`, `¬a = b` 는 `¬(a = b)`. */
internal const val NOT_ARG_PRECEDENCE = 40

/** "어떤 x 가 있어서", "모든 x 에 대해" 를 앞에 단 식의 세기. 가장 약해서 다른 식 안에 놓이면 늘 감싼다. */
internal const val BINDER_PRECEDENCE = 0

/**
 * `∃ x, a * x = b`, `∀ (x : G), x * x = 1` 처럼 앞에 묶는 말을 단 식인지.
 * 묶는 말(`∃ x,`)이 통째로 [Expr.App.op] 이고 그 뒤의 식이 인자 하나다. 그래서 서버 트리의 `path` 와 길이 같다.
 */
fun Expr.isBinder(): Boolean =
    this is Expr.App && args.size == 1 && op.endsWith(",") && (op.startsWith("∃ ") || op.startsWith("∀ "))

/** Lean 이 보여 주는 모양으로 쓴다: `a + b + c`, `a + (b + c)`, `succ (a + b)`, `succ a + b`. */
fun Expr.print(): String = printWithSpans().first

/** [kinds] 이면 묶는 말 안의 종류 이름을 화면의 말로 적는다([Kinds]). Lean 에 보내거나 견줄 글에는 쓰지 않는다. */

/** 문자열과, 하위 식마다 그 문자열 안의 자리. 화면에서 바뀔 부분을 칠하는 데 쓴다. */
fun Expr.printWithSpans(kinds: Boolean = false): Pair<String, List<ExprSpan>> {
    val out = StringBuilder()
    val spans = ArrayList<ExprSpan>()

    /**
     * [min] 보다 약하게 묶이는 식은 괄호로 감싼다. [last] 는 이 식이 전체(또는 감싼 괄호 안)의 맨 끝에 놓였다는 뜻이다.
     * 맨 끝의 묶는 말(`∀ x,`, `∃ x,`)은 Lean 처럼 괄호 없이 적는다: `P ∧ ∀ (y : U), ∃ x, f x = y`.
     */
    fun write(e: Expr, path: ExprPath, min: Int, last: Boolean) {
        val own = when (e) {
            is Expr.Var, is Expr.Lit -> Int.MAX_VALUE
            is Expr.App -> when {
                e.args.isEmpty() -> Int.MAX_VALUE
                e.isPostfix() -> POSTFIX_PRECEDENCE
                e.isNeg() -> NEG_PRECEDENCE
                e.isBinder() -> BINDER_PRECEDENCE
                else -> precedence(e.op)?.takeIf { e.args.size == 2 } ?: APP_PRECEDENCE
            }
        }
        val parens = own < min && !(last && e.isBinder())
        // 괄호로 감싼 안쪽은 다시 맨 끝이다.
        val last = last || parens
        if (parens) out.append('(')
        val start = out.length
        when (e) {
            is Expr.Var -> out.append(e.name)
            is Expr.Lit -> out.append(e.value)
            is Expr.App -> when {
                own == Int.MAX_VALUE -> out.append(e.op)
                own == POSTFIX_PRECEDENCE -> {
                    // 글자 하나나 또 다른 `⁻¹` 가 아니면 감싼다: `(a * b)⁻¹`, `a⁻¹⁻¹`.
                    write(e.args[0], path + 0, POSTFIX_PRECEDENCE, false)
                    out.append(e.op)
                }
                e.isNot() -> {
                    out.append(e.op)
                    write(e.args[0], path + 0, NOT_ARG_PRECEDENCE, last)
                }
                e.isNeg() -> {
                    // Lean 처럼 겹친 반대수는 띄어 적는다: `- -a`.
                    out.append(if (e.args[0].isNeg()) "- " else "-")
                    write(e.args[0], path + 0, NEG_PRECEDENCE, last)
                }
                e.isBinder() -> {
                    out.append(if (kinds) Kinds.shown(e.op) else e.op).append(' ')
                    write(e.args[0], path + 0, BINDER_PRECEDENCE, last)
                }
                own == APP_PRECEDENCE -> {
                    out.append(e.op)
                    e.args.forEachIndexed { i, arg ->
                        out.append(' ')
                        write(arg, path + i, APP_PRECEDENCE + 1, false)
                    }
                }
                else -> {
                    // `+`, `*` 는 왼쪽으로, `^`, `→`, `∨` 는 오른쪽으로 묶인다. `=`, `≠`, `≤` 는 양쪽 다 더 세게 묶여야 한다.
                    val (left, right) = when (e.op) {
                        "^", "→", "∨", "∧" -> own + 1 to own
                        "=", "≠", "≤", "<", "∣", "↔", "∈", "⊆" -> own + 1 to own + 1
                        else -> own to own + 1
                    }
                    write(e.args[0], path + 0, left, false)
                    out.append(' ').append(e.op).append(' ')
                    write(e.args[1], path + 1, right, last)
                }
            }
        }
        spans.add(ExprSpan(path, start, out.length))
        if (parens) out.append(')')
    }
    write(this, emptyList(), 0, true)
    return out.toString() to spans
}

/** 생략된 괄호를 다 적은 식([Expr.printBracketed]). [added] 는 [text] 안에서 새로 적어 넣은 괄호 글자의 자리다. */
data class Bracketed(val text: String, val added: List<Int>)

/**
 * 생략된 괄호를 다 적는다: `a + b + c` 는 `(a + b) + c`, `a * b + c` 는 `(a * b) + c`, `a ^ b ^ c` 는 `a ^ (b ^ c)`.
 * 셈(`+`, `*`, `^`)의 양쪽에 놓인 셈만 감싼다. 등호나 화살표의 양쪽, `succ` 의 인자처럼 헷갈릴 일이 없는 곳은 그대로 둔다.
 * 원래 있던 괄호는 [Bracketed.added] 에 들어가지 않는다. 화면이 새 괄호만 옅게 그릴 수 있다.
 */
fun Expr.printBracketed(kinds: Boolean = false): Bracketed {
    val out = StringBuilder()
    val added = ArrayList<Int>()
    fun arithmetic(e: Expr) = e is Expr.App && e.args.size == 2 && e.op in ARITHMETIC

    /** [min] 은 [printWithSpans] 와 같다. [inside] 는 셈의 한쪽에 놓였는지. */
    fun write(e: Expr, min: Int, inside: Boolean) {
        val own = when (e) {
            is Expr.Var, is Expr.Lit -> Int.MAX_VALUE
            is Expr.App -> when {
                e.args.isEmpty() -> Int.MAX_VALUE
                e.isPostfix() -> POSTFIX_PRECEDENCE
                e.isNeg() -> NEG_PRECEDENCE
                e.isBinder() -> BINDER_PRECEDENCE
                else -> precedence(e.op)?.takeIf { e.args.size == 2 } ?: APP_PRECEDENCE
            }
        }
        val needed = own < min
        val extra = !needed && inside && arithmetic(e)
        if (needed || extra) {
            if (extra) added.add(out.length)
            out.append('(')
        }
        when (e) {
            is Expr.Var -> out.append(e.name)
            is Expr.Lit -> out.append(e.value)
            is Expr.App -> when {
                own == Int.MAX_VALUE -> out.append(e.op)
                own == POSTFIX_PRECEDENCE -> {
                    write(e.args[0], POSTFIX_PRECEDENCE, inside = false)
                    out.append(e.op)
                }
                e.isNot() -> {
                    out.append(e.op)
                    write(e.args[0], NOT_ARG_PRECEDENCE, inside = false)
                }
                e.isNeg() -> {
                    out.append(if (e.args[0].isNeg()) "- " else "-")
                    write(e.args[0], NEG_PRECEDENCE, inside = false)
                }
                e.isBinder() -> {
                    out.append(if (kinds) Kinds.shown(e.op) else e.op).append(' ')
                    write(e.args[0], BINDER_PRECEDENCE, inside = false)
                }
                own == APP_PRECEDENCE -> {
                    out.append(e.op)
                    for (arg in e.args) {
                        out.append(' ')
                        write(arg, APP_PRECEDENCE + 1, inside = false)
                    }
                }
                else -> {
                    val (left, right) = when (e.op) {
                        "^", "→", "∨", "∧" -> own + 1 to own
                        "=", "≠", "≤", "<", "∣", "↔", "∈", "⊆" -> own + 1 to own + 1
                        else -> own to own + 1
                    }
                    write(e.args[0], left, inside = arithmetic(e))
                    out.append(' ').append(e.op).append(' ')
                    write(e.args[1], right, inside = arithmetic(e))
                }
            }
        }
        if (needed || extra) {
            if (extra) added.add(out.length)
            out.append(')')
        }
    }
    write(this, 0, inside = false)
    return Bracketed(out.toString(), added)
}

private val ARITHMETIC = setOf("+", "-", "*", "^")

// ───────────── 읽기 ─────────────

private class ExprSyntaxException(message: String) : Exception(message)

private class ExprParser(private val text: String) {
    private var pos = 0

    fun parseAll(): Expr {
        val e = expression()
        skipSpace()
        if (pos < text.length) fail("남은 글자")
        return e
    }

    /** 식 하나. `∃ x,` 나 `∀ (x : G),` 로 시작하면 그 뒤 전부가 묶인 식이다. */
    private fun expression(): Expr {
        skipSpace()
        if (!text.startsWith("∃ ", pos) && !text.startsWith("∀ ", pos)) return binary(0)
        var depth = 0
        var end = pos
        while (end < text.length && (text[end] != ',' || depth > 0)) {
            if (text[end] == '(') depth++ else if (text[end] == ')') depth--
            end++
        }
        if (end >= text.length || end == pos + 2) fail("묶는 말이 끝나지 않음")
        val binder = text.substring(pos, end + 1)
        pos = end + 1
        return Expr.App(binder, listOf(expression()))
    }

    /** 우선순위 오르기. [min] 이상으로 묶이는 연산자만 먹는다. */
    private fun binary(min: Int): Expr {
        var left = application()
        // `=`, `≠` 는 한 줄에 한 번만 온다(`a = b = c` 는 식이 아니다). 그 뒤에 `→` 는 올 수 있다.
        var compared = false
        while (true) {
            skipSpace()
            val op = text.getOrNull(pos)?.toString() ?: break
            val p = precedence(op) ?: break
            if (p < min) break
            val comparison = op == "=" || op == "≠" || op == "≤" || op == "<" || op == "∣" || op == "∈" || op == "⊆"
            if (comparison && compared) break
            pos++
            skipSpace()
            // 오른쪽 끝에 놓인 묶는 말은 Lean 이 괄호 없이 적는다: `P ∧ ∀ (y : U), ∃ x, f x = y`. 그 뒤 전부가 묶인 식이다.
            val right = when {
                text.startsWith("∃ ", pos) || text.startsWith("∀ ", pos) -> expression()
                op == "^" || op == "→" || op == "∨" || op == "∧" -> binary(p)
                else -> binary(p + 1)
            }
            left = Expr.App(op, listOf(left, right))
            compared = compared || comparison
        }
        return left
    }

    /** `succ a`, `succ (a + b)`. 이름 뒤에 덩어리가 이어지면 함수에 인자를 준 것이다. */
    private fun application(): Expr {
        skipSpace()
        // 덩어리가 올 자리의 `-` 는 반대수다: `-a`, `a + -b`, `-(a * b)`, `- -a`.
        if (text.getOrNull(pos) == '-') {
            pos++
            return Expr.App("-", listOf(binary(NEG_PRECEDENCE)))
        }
        // `¬` 도 덩어리 자리에 온다: `¬P`, `¬(P ∨ Q)`, `¬¬P`, `¬P ∧ Q`.
        if (text.getOrNull(pos) == '¬') {
            pos++
            return Expr.App("¬", listOf(binary(NOT_ARG_PRECEDENCE)))
        }
        val head = atom()
        if (head !is Expr.Var) return head
        val args = ArrayList<Expr>()
        while (true) {
            skipSpace()
            val c = text.getOrNull(pos) ?: break
            if (c != '(' && !isNameChar(c)) break
            args.add(atom())
        }
        return if (args.isEmpty()) head else Expr.App(head.name, args)
    }

    /** 덩어리 하나와 그 뒤에 붙은 `⁻¹` 들: `a⁻¹`, `(a * b)⁻¹`, `a⁻¹⁻¹`. */
    private fun atom(): Expr {
        var e = bare()
        while (true) {
            val op = POSTFIX_OPS.firstOrNull { text.startsWith(it, pos) } ?: break
            pos += op.length
            e = Expr.App(op, listOf(e))
        }
        return e
    }

    private fun bare(): Expr {
        skipSpace()
        val c = text.getOrNull(pos) ?: fail("식이 끝남")
        if (c == '(') {
            pos++
            val e = expression()
            skipSpace()
            if (text.getOrNull(pos) != ')') fail("닫는 괄호가 없음")
            pos++
            return e
        }
        if (!isNameChar(c)) fail("읽을 수 없는 글자 $c")
        val start = pos
        while (pos < text.length && isNameChar(text[pos])) pos++
        val word = text.substring(start, pos)
        return if (word.all { it.isDigit() }) Expr.Lit(word) else Expr.Var(word)
    }

    // `¹` 은 유니코드로는 숫자지만 이름의 글자가 아니다(`a⁻¹` 의 꼬리).
    private fun isNameChar(c: Char) = (c.isLetterOrDigit() && c != '¹' && c != 'ᶜ') || c == '_' || c == '\'' || c == '.' || c == '□' || c == '∅'

    private fun skipSpace() {
        while (pos < text.length && text[pos].isWhitespace()) pos++
    }

    private fun fail(message: String): Nothing = throw ExprSyntaxException("$message (위치 $pos)")
}
