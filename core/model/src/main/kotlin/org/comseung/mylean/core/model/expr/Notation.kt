package org.comseung.mylean.core.model.expr

/** 올려 적을 글자들([start] 부터 [end] 앞까지). [level] 은 지수가 1, 지수의 지수가 2 다. 서로 겹치지 않는다. */
data class Raised(val start: Int, val end: Int, val level: Int)

/**
 * 화면에 적은 식 한 줄. 같은 식을 두 표기로 적을 수 있고, 표기마다 글자 수가 다르다.
 * 그래서 식 안의 자리는 글자 범위가 아니라 [ExprPath] 로 들고 다니고, 범위는 적은 쪽에서 [range] 로 찾는다.
 */
data class Written(
    val text: String,
    /** 하위 식마다 [text] 안의 자리(괄호는 빼고). */
    val spans: List<ExprSpan>,
    /** 올려 적을 곳. 지금 표기에는 없다. */
    val raised: List<Raised> = emptyList(),
    /** 생략된 괄호를 다 적었을 때, 새로 적어 넣은 괄호 글자의 자리. */
    val added: List<Int> = emptyList(),
) {
    fun range(path: ExprPath): IntRange? = spans.firstOrNull { it.path == path }?.let { it.start until it.end }
}

/**
 * 식을 화면에 적는다. [pretty] 가 아니면 Lean 이 보여 주는 모양 그대로다([printWithSpans]).
 *
 * 예쁜 표기는 눈에 보이는 것만 바꾼다. 지수는 올려 적고(`a ^ (m + n)` 은 a 위에 m + n), 문자 사이의 곱은 붙여 적는다(`a * b` 는 ab).
 * - 곱의 양쪽이 글자 하나나 괄호 묶음(또는 그 거듭제곱)이면 붙인다. 숫자는 곱의 맨 앞에 올 때만 붙인다(`2 * a` 는 2a).
 * - 왼쪽이 거듭제곱으로 끝나면 붙이지 않고 가운뎃점을 둔다(`a ^ m * a ^ n` 은 aᵐ·aⁿ, `a ^ m * b` 는 aᵐ·b). 오른쪽만 거듭제곱이면 붙인다(`a * b ^ n` 은 abⁿ).
 * - 숫자끼리 만나거나 숫자가 뒤에 오면 가운뎃점을 둔다(`2 * 3` 은 2·3, `a * 2` 는 a·2, `2 * 2 ^ n` 은 2·2ⁿ).
 * - 붙이면 다르게 읽히는 곱에도 가운뎃점을 둔다(`succ a * b` 는 succ a · b).
 * - 밑이 글자나 숫자 하나가 아니면 괄호로 감싼다(`(a * b) ^ n`, `(succ a) ^ n`). 올린 지수에는 괄호를 적지 않는다.
 * - 반대수 `-a` 는 Lean 이 적는 그대로 앞에 붙인다. 곱에서는 붙이지 않고 가운뎃점을 둔다(`a * -b` 는 a · -b).
 * - 이름이 글자 하나인 함수는 넣는 것을 괄호로 감싸 붙여 적는다(`f (a * b)` 는 f(ab), `f 1` 은 f(1), `f a * f b` 는 f(a)f(b)).
 *   `succ a` 처럼 이름이 낱말인 함수는 Lean 이 적는 그대로 둔다.
 * - 역원 `⁻¹` 는 Lean 이 적는 그대로 뒤에 붙이고, 곱에서는 제 밑처럼 붙는다(`a * b⁻¹` 는 ab⁻¹, `b⁻¹ * a⁻¹` 는 b⁻¹a⁻¹, `(a * b)⁻¹` 는 (ab)⁻¹).
 *
 * [dots] 의 곱은 붙이지 않고 가운뎃점으로 적는다. 붙여 적은 곱에는 곱 전체를 누를 글자가 없어서,
 * 곱과 그 안의 수가 함께 고를 자리일 때 화면이 그 곱을 여기에 넣는다.
 * [explicit] 이면 생략된 괄호도 다 적는다([printBracketed] 와 같은 규칙이고, 올려 적은 것은 그 자체가 묶음이라 감싸지 않는다).
 * [kinds] 이면 묶는 말 안의 종류 이름을 화면의 말로 적는다(`∀ (v : V),` 는 `∀ (v : 벡터),`). 화면에 그릴 때만 켠다.
 */
fun Expr.write(pretty: Boolean, dots: Set<ExprPath> = emptySet(), explicit: Boolean = false, kinds: Boolean = false): Written {
    if (!pretty) {
        if (explicit) {
            val full = printBracketed(kinds)
            return Written(full.text, emptyList(), added = full.added)
        }
        val (text, spans) = printWithSpans(kinds)
        return Written(text, spans)
    }
    return PrettyWriter(dots, explicit, kinds).run(this)
}

/** `∀ (a b : MyNat),`: 글자가 모두 자연수인 묶는 말. */
private val NAT_BINDER = Regex("""([∀∃]) \(([^:()]+) : MyNat\),""")

/** 곱에서 이웃한 것과 맞닿는 끝의 모양. [INNER_NUMBER] 는 곱의 맨 앞이 아닌 숫자, [OTHER] 는 `succ a` 처럼 빈칸이 든 것. */
private enum class Edge { LETTER, GROUP, NUMBER, INNER_NUMBER, RAISED, OTHER }

private class PrettyWriter(private val dots: Set<ExprPath>, private val explicit: Boolean, private val kinds: Boolean = false) {
    private val out = StringBuilder()
    private val levels = ArrayList<Int>()
    private val spans = ArrayList<ExprSpan>()
    private val added = ArrayList<Int>()
    private var level = 0

    fun run(root: Expr): Written {
        write(root, emptyList(), 0, inside = false)
        val raised = ArrayList<Raised>()
        var i = 0
        while (i < levels.size) {
            val at = levels[i]
            var j = i
            while (j < levels.size && levels[j] == at) j++
            if (at > 0) raised.add(Raised(i, j, at))
            i = j
        }
        return Written(out.toString(), spans, raised, added)
    }

    private fun emit(s: String) {
        out.append(s)
        repeat(s.length) { levels.add(level) }
    }

    private fun own(e: Expr): Int = when (e) {
        is Expr.Var, is Expr.Lit -> Int.MAX_VALUE
        is Expr.App -> when {
            e.args.isEmpty() -> Int.MAX_VALUE
            call(e) || bars(e) -> Int.MAX_VALUE
            e.isPostfix() -> POSTFIX_PRECEDENCE
            e.isNeg() -> NEG_PRECEDENCE
            e.isBinder() -> BINDER_PRECEDENCE
            else -> precedence(e.op)?.takeIf { e.args.size == 2 } ?: APP
        }
    }

    private fun atomic(e: Expr) = own(e) == Int.MAX_VALUE

    private fun letter(e: Expr) = e is Expr.Var && e.name.length == 1 && e.name[0].isLetter()

    /** `f a` 처럼 이름이 글자 하나인 함수에 하나를 넣은 것. f(a) 로 적고, 괄호까지가 한 덩어리다. */
    // 뒤에 붙는 `ᶜ` 도 글자로 세어지므로(U+1D9C) 따로 뺀다. 빼지 않으면 `Aᶜ` 가 `ᶜ(A)` 로 적힌다.
    private fun call(e: Expr) = e is Expr.App && e.args.size == 1 && e.op.length == 1 && e.op[0].isLetter() && !e.isPostfix()

    /** 절댓값 `abs a`. 세로줄 둘로 감싸 |a| 로 적고, 줄까지가 한 덩어리다. */
    private fun bars(e: Expr) = e is Expr.App && e.op == "abs" && e.args.size == 1

    private fun product(e: Expr) = e is Expr.App && e.op == "*" && e.args.size == 2

    private fun power(e: Expr) = e is Expr.App && e.op == "^" && e.args.size == 2

    private fun arithmetic(e: Expr) = e is Expr.App && e.args.size == 2 && e.op in ARITHMETIC_OPS

    /** [e] 를 [min] 자리에 적을 때 괄호가 붙는지. 올려 적는 거듭제곱은 생략된 괄호를 다 적을 때도 감싸지 않는다. */
    private fun wrapped(e: Expr, min: Int, inside: Boolean) = own(e) < min || (explicit && inside && arithmetic(e) && !power(e))

    private fun leftEdge(e: Expr, parens: Boolean): Edge = when {
        parens -> Edge.GROUP
        letter(e) || call(e) -> Edge.LETTER
        e is Expr.Lit -> Edge.NUMBER
        // 역원은 제 밑과 한 덩어리다: `a⁻¹` 는 글자, `(a * b)⁻¹` 는 묶음처럼 붙는다.
        e.isPostfix() -> (e as Expr.App).args[0].let { leftEdge(it, own(it) < POSTFIX_PRECEDENCE) }
        power(e) -> (e as Expr.App).args[0].let { leftEdge(it, !atomic(it)) }
        product(e) -> (e as Expr.App).args[0].let { leftEdge(it, wrapped(it, TIMES, inside = true)) }
        else -> Edge.OTHER
    }

    private fun rightEdge(e: Expr, parens: Boolean): Edge = when {
        parens -> Edge.GROUP
        letter(e) -> Edge.LETTER
        call(e) -> Edge.GROUP
        e is Expr.Lit -> Edge.NUMBER
        // `⁻¹` 는 늘 같은 꼬리라서 뒤에 글자가 붙어도 헷갈리지 않는다(`a⁻¹b`). 올려 적은 지수와는 다르다.
        e.isPostfix() -> (e as Expr.App).args[0].let { rightEdge(it, own(it) < POSTFIX_PRECEDENCE) }
        power(e) -> Edge.RAISED
        // 곱 안의 숫자는 맨 앞의 것이 아니다. 그 뒤에는 붙이지 않는다(`a * 2 * b` 는 a·2·b).
        product(e) -> (e as Expr.App).args[1].let { rightEdge(it, wrapped(it, TIMES + 1, inside = true)) }
            .let { if (it == Edge.NUMBER) Edge.INNER_NUMBER else it }
        else -> Edge.OTHER
    }

    /** [min] 보다 약하게 묶이는 식은 괄호로 감싼다. [inside] 는 셈의 한쪽에 놓였는지([explicit] 에서만 쓴다). */
    private fun write(e: Expr, path: ExprPath, min: Int, inside: Boolean) {
        val own = own(e)
        val needed = own < min
        val parens = wrapped(e, min, inside)
        if (parens) {
            if (!needed) added.add(out.length)
            emit("(")
        }
        val start = out.length
        when (e) {
            // 실수 나무의 반 `half` 는 ½ 로 적는다.
            is Expr.Var -> emit(if (e.name == "half") "½" else e.name)
            is Expr.Lit -> emit(e.value)
            is Expr.App -> when {
                bars(e) -> {
                    emit("|")
                    write(e.args[0], path + 0, 0, inside = false)
                    emit("|")
                }
                call(e) -> {
                    emit(e.op + "(")
                    write(e.args[0], path + 0, 0, inside = false)
                    emit(")")
                }
                own == Int.MAX_VALUE -> emit(e.op)
                own == POSTFIX_PRECEDENCE -> {
                    write(e.args[0], path + 0, POSTFIX_PRECEDENCE, inside = false)
                    emit(e.op)
                }
                e.isNot() -> {
                    emit(e.op)
                    write(e.args[0], path + 0, NOT_ARG_PRECEDENCE, inside = false)
                }
                e.isNeg() -> {
                    emit(if (e.args[0].isNeg()) "- " else "-")
                    write(e.args[0], path + 0, NEG_PRECEDENCE, inside = false)
                }
                e.isBinder() -> {
                    // 자연수를 묶는 말은 종류를 떼고 적는다: `∀ (a b : MyNat),` 는 `∀ a b,`. 다른 종류(`G`)는 그대로 둔다.
                    emit((NAT_BINDER.matchEntire(e.op)?.let { "${it.groupValues[1]} ${it.groupValues[2]}," } ?: if (kinds) Kinds.shown(e.op) else e.op) + " ")
                    write(e.args[0], path + 0, BINDER_PRECEDENCE, inside = false)
                }
                own == APP -> {
                    emit(e.op)
                    e.args.forEachIndexed { i, arg ->
                        emit(" ")
                        write(arg, path + i, APP + 1, inside = false)
                    }
                }
                power(e) -> {
                    val base = e.args[0]
                    // 밑이 한 덩어리가 아니면 감싼다. `succ a` 도 감싼다: 올린 지수가 a 에만 붙어 보이면 안 된다.
                    write(base, path + 0, if (atomic(base)) 0 else Int.MAX_VALUE, inside = false)
                    level++
                    write(e.args[1], path + 1, 0, inside = false)
                    level--
                }
                product(e) -> {
                    val (l, r) = e.args
                    val lp = wrapped(l, TIMES, inside = true)
                    val rp = wrapped(r, TIMES + 1, inside = true)
                    val le = rightEdge(l, lp)
                    val re = leftEdge(r, rp)
                    // 올려 적은 지수 바로 뒤에 글자를 붙이면 지수에 딸린 것처럼 보인다. 왼쪽이 거듭제곱으로 끝나면 가운뎃점을 둔다(`a ^ m * a ^ n` 은 aᵐ·aⁿ).
                    val joined = path !in dots && le != Edge.OTHER && le != Edge.INNER_NUMBER && le != Edge.RAISED &&
                        (re == Edge.LETTER || re == Edge.GROUP)
                    write(l, path + 0, TIMES, inside = true)
                    if (!joined) emit(if (le == Edge.OTHER || re == Edge.OTHER) " $DOT " else DOT.toString())
                    write(r, path + 1, TIMES + 1, inside = true)
                }
                else -> {
                    val (left, right) = when (e.op) {
                        "^", "→", "∨", "∧" -> own + 1 to own
                        "=", "≠", "≤", "<", "∣", "↔", "∈", "⊆" -> own + 1 to own + 1
                        else -> own to own + 1
                    }
                    write(e.args[0], path + 0, left, inside = arithmetic(e))
                    emit(" ${e.op} ")
                    write(e.args[1], path + 1, right, inside = arithmetic(e))
                }
            }
        }
        spans.add(ExprSpan(path, start, out.length))
        if (parens) {
            if (!needed) added.add(out.length)
            emit(")")
        }
    }

    private companion object {
        const val APP = 1024
        const val TIMES = 70
        val ARITHMETIC_OPS = setOf("+", "-", "*", "^")
    }
}

/** 예쁜 표기에서 붙여 적지 않는 곱의 기호(가운뎃점, U+00B7). */
const val DOT = '·'
