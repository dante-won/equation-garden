package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.expr.Bracketed
import org.comseung.mylean.core.model.expr.DOT
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.Written
import org.comseung.mylean.core.model.expr.write

/**
 * 식을 화면에 적을 때의 줄바꿈 자리. 긴 식은 화면 폭에서 빈칸마다 줄이 바뀔 수 있는데, 그러면 `a *` 에서 끊기고
 * 다음 줄이 `d + …` 로 시작해 곱이 갈라져 보인다. 곱셈 기호 양옆과 `succ` 뒤의 빈칸을 줄바꿈하지 않는 빈칸(U+00A0)으로 바꿔
 * 곱과 `succ k` 는 한 덩어리로 두고, 줄은 `+` 와 `=` 옆에서만 바뀌게 한다.
 * 거듭제곱이 든 식은 `a ^ m` 을 한 덩어리로 두고, 곱셈 기호는 앞의 항에만 붙인다. 곱까지 다 붙이면
 * `a ^ m * b ^ m * (a ^ n * b ^ n)` 이 한 줄보다 긴 덩어리가 되어 글자 사이에서 잘리기 때문이다. 이때 줄은 `*`, `+`, `=` 뒤에서 바뀐다.
 * 목표, 가정, 카드의 식, 지도 미리보기처럼 식을 적는 곳은 모두 [forDisplay] 를 거친다.
 *
 * 글자 수와 자리는 그대로다. 그래서 적은 글 안의 자리(바뀔 곳, 고를 수 있는 곳)의 범위와 탭한 글자의 위치를 그대로 쓸 수 있다.
 * 예쁜 표기로 적은 글([org.comseung.mylean.core.model.expr.write])도 여기를 거친다.
 * 화면에 그릴 때만 쓰고, Lean 에 보내는 문자열이나 비교에는 쓰지 않는다.
 */
object ExprText {
    const val NO_BREAK_SPACE = ' '

    /** 화면에 적을 식: 곱도 `succ k` 도 줄 사이에서 갈라지지 않는다. */
    fun forDisplay(expr: String): String =
        (if ('^' in expr) keepSuccTogether(keepPowersTogether(expr)) else keepSuccTogether(keepProductsTogether(expr)))
            .replace(DIVIDES, DIVIDES_SHOWN)

    /**
     * 생략된 괄호를 다 적은 식. 칠판을 누르고 있는 동안 보여 준다. `a + b + c` 가 `(a + b) + c` 라는 것은
     * 적혀 있지 않아서 add_assoc 를 처음 쓸 때 가장 많이 헷갈린다.
     *
     * 더 적을 괄호가 없거나, 식을 읽지 못하거나, 다시 쓴 모양이 Lean 이 준 글과 다르면 null 이다
     * (읽은 트리가 화면의 식과 같다고 믿을 수 있을 때만 보여 준다). 글은 [forDisplay] 를 거친 것이다.
     */
    fun bracketed(expr: String): Bracketed? =
        bracketed(Board.expr(expr, null), pretty = false)?.let { Bracketed(forDisplay(it.text), it.added) }

    /**
     * 칠판의 식 [expr]([Board.expr])을 [pretty] 표기로, 생략된 괄호를 다 적어서 쓴 것. 더 적을 괄호가 없으면 null.
     * 예쁜 표기에서는 올려 적은 지수가 그 자체로 묶음이라 감싸지 않는다. 글은 아직 [forDisplay] 를 거치지 않았다.
     */
    fun bracketed(expr: Expr?, pretty: Boolean): Written? =
        expr?.write(pretty, explicit = true, kinds = true)?.takeIf { it.added.isNotEmpty() }

    /**
     * Lean 의 나누어떨어짐 기호(U+2223)는 고정폭 글꼴에 없어 다른 글꼴의 짧은 막대로 그려지고, 소문자 l 처럼 보인다.
     * 화면에서만 키가 크고 기준선 아래로 내려가는 세로줄 `|` 로 바꿔 적는다. 글자 수가 같아서 자리 계산은 그대로다.
     * Lean 에 보내는 글은 바꾸지 않는다.
     */
    const val DIVIDES = '\u2223'
    const val DIVIDES_SHOWN = '|'

    /** `^` 양옆은 붙이고, `*` 는 앞의 항에만 붙인다. 줄이 `^` 나 `*` 로 시작하지 않는다. */
    fun keepPowersTogether(expr: String): String {
        val out = expr.toCharArray()
        for (i in out.indices) {
            if (out[i] != '^' && out[i] != '*') continue
            if (i > 0 && out[i - 1] == ' ') out[i - 1] = NO_BREAK_SPACE
            if (out[i] == '^' && i + 1 < out.size && out[i + 1] == ' ') out[i + 1] = NO_BREAK_SPACE
        }
        return out.concatToString()
    }

    /**
     * `succ` 와 그 뒤의 수 사이. `succ_add` 같은 이름 속의 succ 는 건드리지 않는다.
     * 닮은 꼴 월드의 `f` 도 같다(`f a`, `f (a * b)`). 뒤에 수나 괄호가 이어질 때만 붙인다.
     */
    fun keepSuccTogether(expr: String): String {
        var out: CharArray? = null
        for (name in FUNCTIONS) {
            var at = expr.indexOf(name)
            while (at >= 0) {
                val wordStart = at == 0 || !(expr[at - 1].isLetterOrDigit() || expr[at - 1] == '_' || expr[at - 1] == '.')
                val next = expr.getOrNull(at + name.length)
                if (wordStart && next != null && (next.isLetterOrDigit() || next == '(')) {
                    val chars = out ?: expr.toCharArray().also { out = it }
                    chars[at + name.length - 1] = NO_BREAK_SPACE
                }
                at = expr.indexOf(name, at + 1)
            }
        }
        return out?.concatToString() ?: expr
    }

    /** 수 앞에 적는 함수 이름과 그 뒤의 빈칸. */
    private val FUNCTIONS = listOf("succ ", "fact ", "f ", "g ", "D ", "P ", "Pc ", "E ", "Var ", "Cov ")

    /** 곱셈 기호 양옆. 예쁜 표기의 가운뎃점(`succ a · b`)도 곱셈 기호다. */
    fun keepProductsTogether(expr: String): String {
        if ('*' !in expr && DOT !in expr) return expr
        val out = expr.toCharArray()
        for (i in out.indices) {
            if (out[i] != '*' && out[i] != DOT) continue
            if (i > 0 && out[i - 1] == ' ') out[i - 1] = NO_BREAK_SPACE
            if (i + 1 < out.size && out[i + 1] == ' ') out[i + 1] = NO_BREAK_SPACE
        }
        return out.concatToString()
    }
}
