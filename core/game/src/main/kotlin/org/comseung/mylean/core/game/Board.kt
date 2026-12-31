package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.ExprPath
import org.comseung.mylean.core.model.expr.Written
import org.comseung.mylean.core.model.expr.print
import org.comseung.mylean.core.model.expr.write
import org.comseung.mylean.engine.api.ExprNode

/**
 * 칠판에 적는 식의 트리. 바뀔 자리와 고를 자리([ProofUiState.highlights], [ProofUiState.places])를 정하는 쪽과
 * 그 자리를 칠하는 화면이 같은 트리를 보도록 한곳에서 만든다. 자리는 이 트리 안의 길(`path`)이다.
 *
 * 판정에는 쓰지 않는다. 판정은 언제나 Lean 이 한다.
 */
object Board {
    /**
     * [text] 는 Lean 이 보기 좋게 쓴 식이고 [tree] 는 서버가 함께 보낸 그 식의 트리다.
     * 트리가 있으면 그것을 그대로 옮기고(문자열을 다시 읽지 않는다), 없으면(트리를 내지 않는 가짜 엔진) 문자열을 읽는다.
     *
     * 우리가 다시 쓴 모양이 Lean 의 글과 다르면 null 이다. 그때는 자리를 믿을 수 없으니 화면은 글을 그대로 적고 칠하지 않는다.
     */
    fun expr(text: String, tree: ExprNode?): Expr? =
        (tree?.let(::fromTree) ?: Expr.parse(text))?.takeIf { it.print() == text }

    /** 서버 트리를 [Expr] 로 옮긴다. 인자 번호가 그대로라서 서버의 `path` 와 [Expr] 의 길이 같다. 모르는 마디가 있으면 null. */
    fun fromTree(node: ExprNode): Expr? {
        node.variable?.let { return Expr.Var(it) }
        node.lit?.let { return Expr.Lit(it) }
        val op = node.op ?: return null
        val args = node.args.orEmpty()
        // 인자가 없는 것은 이름 하나다(`False`). 서버가 읽지 못한 덩어리는 그 글이 통째로 `op` 에 온다. 그런 것은 모르는 마디다.
        if (args.isEmpty()) return if (op == "∅" || op.all { it.isLetterOrDigit() || it == '_' || it == '.' || it == '\'' }) Expr.Var(op) else null
        // `∃ x, 식`, `∀ (x : G), 식`: 묶는 말은 마디의 글에서 뒤의 식을 뗀 앞머리다([Expr.isBinder]).
        if ((op == "∃" || op == "∀") && args.size == 1) {
            val binder = node.str.removeSuffix(args[0].str).trimEnd().takeIf { it.endsWith(",") && it.length < node.str.length } ?: return null
            return Expr.App(binder, listOf(fromTree(args[0]) ?: return null))
        }
        return Expr.App(SYMBOLS[op] ?: op, args.map { fromTree(it) ?: return null })
    }

    /**
     * [expr] 을 [pretty] 표기로 적는다. [places] 는 지금 고를 수 있는 자리다.
     * 붙여 적은 곱(ab)에는 곱 전체를 누를 글자가 없다. 고를 자리인 곱의 글자를 그 안의 더 작은 자리들이 다 덮으면
     * 그 곱만 가운뎃점으로 적어(a·b), 어느 자리든 그 식에만 속한 글자가 하나는 있게 한다.
     */
    fun write(expr: Expr, pretty: Boolean, places: List<ExprPath> = emptyList()): Written {
        val joined = expr.write(pretty, kinds = true)
        if (!pretty) return joined
        val dots = places.filterTo(HashSet()) { p ->
            val inner = places.filter { it.size > p.size && it.subList(0, p.size) == p }.mapNotNull(joined::range)
            val own = joined.range(p)?.any { c -> joined.text[c] != ' ' && inner.none { c in it } } ?: true
            !own && at(expr, p).let { it is Expr.App && it.op == "*" && it.args.size == 2 }
        }
        // 가운뎃점은 그 곱의 글자라서, 넣어도 바깥 자리들이 가진 글자는 달라지지 않는다. 한 번이면 된다.
        return if (dots.isEmpty()) joined else expr.write(pretty = true, dots = dots, kinds = true)
    }

    /** [path] 가 가리키는 하위 식. 그런 자리가 없으면 null. */
    fun at(expr: Expr, path: ExprPath): Expr? {
        var e = expr
        for (i in path) e = (e as? Expr.App)?.args?.getOrNull(i) ?: return null
        return e
    }

    /** 서버가 이름으로 보내는 연산 가운데 화면에는 기호로 적히는 것. */
    private val SYMBOLS = mapOf("dvd" to "∣")
}
