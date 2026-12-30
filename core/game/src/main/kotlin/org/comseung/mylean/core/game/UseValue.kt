package org.comseung.mylean.core.game

/**
 * `use` 카드의 값 슬롯에 칩으로 쌓아 가는 식. 계산기처럼 누른 순서대로 자란다.
 *
 * 값은 늘 올바른 식이거나, 올바른 식에 빈칸 하나가 남은 모양이다. 그래서 괄호 짝이나
 * 연산자로 끝난 식 같은 문법 오류가 생기지 않고, 커서도 필요 없다.
 *
 * 이 클래스가 `use` 조작에서 앱이 가진 유일한 식 로직이다. 여기서 만든 문자열이 맞는 값인지,
 * 넣으면 목표가 어떻게 되는지는 모두 엔진이 답한다. 앱은 이 문자열을 다시 읽지 않는다.
 */
data class UseValue(
    /** 지금 값. 아무것도 누르지 않았으면 null(빈칸 하나). */
    val root: Node? = null,
    /** ⌫ 로 돌아갈 예전 값들, 오래된 것부터. */
    private val past: List<Node?> = emptyList(),
) {
    /** 값의 마디. 자식이 null 이면 그 자리가 빈칸이다. */
    sealed interface Node {
        /** 재료 칩 하나: 변수나 숫자. */
        data class Atom(val text: String) : Node

        /** 두 값 사이에 놓는 연산: `l + r`. */
        data class Infix(val op: String, val left: Node?, val right: Node?) : Node

        /** 값 앞에 붙이는 연산: `succ x`. */
        data class Prefix(val op: String, val arg: Node?) : Node

        /** 값 뒤에 붙이는 연산: `x⁻¹`. */
        data class Postfix(val op: String, val arg: Node?) : Node
    }

    /** 빈칸이 없는지. 그래야 적용할 수 있다. */
    val complete: Boolean get() = !hasHole(root)

    /** 쓴 연산의 수. [MAX_OPS] 까지만 받는다. */
    val ops: Int get() = opCount(root)

    /** 재료 칩을 누를 수 있는지: 채울 빈칸이 있어야 한다. */
    val canAtom: Boolean get() = !complete

    /** 사이에 놓는 연산 칩을 누를 수 있는지: 값이 완성돼 있어야 그 뒤에 이어 붙인다. */
    val canInfix: Boolean get() = complete && ops < MAX_OPS

    /** 앞에 붙이는 연산 칩을 누를 수 있는지. 완성된 값은 통째로 감싸고, 아니면 빈칸에 들어간다. */
    val canPrefix: Boolean get() = ops < MAX_OPS

    /** 부호도 되는 `-` 칩을 누를 수 있는지: 빈칸이 있으면 부호로, 값이 완성돼 있으면 뺄셈으로 들어간다. */
    val canSign: Boolean get() = ops < MAX_OPS

    val canBack: Boolean get() = past.isNotEmpty()

    /** 재료 칩: 빈칸에 들어간다. */
    fun atom(text: String): UseValue = if (canAtom) push(fill(root) { Node.Atom(text) }) else this

    /** 사이에 놓는 연산 칩: 지금 값 뒤에 붙고 새 빈칸이 생긴다(`d` 다음 `+` 는 `d + ☐`). */
    fun infix(op: String): UseValue = if (canInfix) push(Node.Infix(op, root, null)) else this

    /** 앞에 붙이는 연산 칩: 완성된 값은 통째로 감싸고(`succ (d + e)`), 빈칸이 있으면 그 자리에 `succ ☐` 가 들어간다. */
    fun prefix(op: String): UseValue = when {
        !canPrefix -> this
        complete -> push(Node.Prefix(op, root))
        else -> push(fill(root) { Node.Prefix(op, null) })
    }

    /**
     * 뒤에 붙이는 연산 칩(`⁻¹`). 앞에 붙이는 칩과 같은 규칙이다: 완성된 값은 통째로 감싸고(`(a * b)⁻¹`),
     * 빈칸이 있으면 그 자리에 `☐⁻¹` 가 들어간다. 그래서 `a⁻¹ * b` 는 a, ⁻¹, *, b 로, `a * b⁻¹` 는 a, *, ⁻¹, b 로 만든다.
     */
    fun postfix(op: String): UseValue = when {
        !canPrefix -> this
        complete -> push(Node.Postfix(op, root))
        else -> push(fill(root) { Node.Postfix(op, null) })
    }

    /**
     * 부호도 되는 `-` 칩(실수 나무). 계산기처럼 빈칸에서 누르면 부호가 되고(`-☐`), 완성된 값 뒤에서 누르면
     * 뺄셈이 된다(`a - ☐`). 그래서 `-a + -b` 는 -, a, +, -, b 로 만든다.
     */
    fun sign(op: String): UseValue = when {
        !canSign -> this
        complete -> push(Node.Infix(op, root, null))
        else -> push(fill(root) { Node.Prefix(op, null) })
    }

    /** ⌫ : 한 동작을 되돌린다. */
    fun back(): UseValue = if (canBack) UseValue(past.last(), past.dropLast(1)) else this

    /**
     * 값을 Lean 문자열로 쓴다. 빈칸은 [hole] 로 나온다.
     * 연산자 우선순위는 따지지 않는다. 연산으로 묶인 값을 다시 감쌀 때는 언제나 괄호를 붙인다.
     * 군더더기 괄호는 엔진이 돌려주는 미리보기에서 Lean 이 정리한 모습으로 보인다.
     */
    fun print(hole: String = TacticDraft.SLOT): String = print(root, hole)

    /** 값은 그대로 두고 ⌫ 가 돌아올 자리 하나를 쌓는다. `have` 의 수 칸을 눌러 고른 것도 되돌릴 수 있는 한 동작이다. */
    fun touched(): UseValue = push(root)

    private fun push(next: Node?) = UseValue(next, past + listOf(root))

    companion object {
        /** 한 값에 쓸 수 있는 연산의 수. 그보다 긴 값이 필요한 판은 드물고, 슬롯이 한 줄에 들어간다. */
        const val MAX_OPS = 3

        private const val MINUS = "-"

        private fun hasHole(n: Node?): Boolean = when (n) {
            null -> true
            is Node.Atom -> false
            is Node.Prefix -> hasHole(n.arg)
            is Node.Postfix -> hasHole(n.arg)
            is Node.Infix -> hasHole(n.left) || hasHole(n.right)
        }

        private fun opCount(n: Node?): Int = when (n) {
            null, is Node.Atom -> 0
            is Node.Prefix -> 1 + opCount(n.arg)
            is Node.Postfix -> 1 + opCount(n.arg)
            is Node.Infix -> 1 + opCount(n.left) + opCount(n.right)
        }

        /** 첫 빈칸을 [make] 가 만든 것으로 바꾼 새 트리. */
        private fun fill(n: Node?, make: () -> Node): Node? = when (n) {
            null -> make()
            is Node.Atom -> n
            is Node.Prefix -> n.copy(arg = fill(n.arg, make))
            is Node.Postfix -> n.copy(arg = fill(n.arg, make))
            is Node.Infix -> if (hasHole(n.left)) n.copy(left = fill(n.left, make)) else n.copy(right = fill(n.right, make))
        }

        private fun print(n: Node?, hole: String): String = when (n) {
            null -> hole
            is Node.Atom -> n.text
            // 부호는 값에 붙여 쓴다(`-a`, `-(a + b)`). 부호가 겹치면 띄운다(`- -a`). `--` 는 Lean 의 주석이다.
            is Node.Prefix if n.op == MINUS -> when (val arg = n.arg) {
                null, is Node.Atom, is Node.Postfix -> MINUS + print(arg, hole)
                is Node.Prefix -> if (arg.op == MINUS) MINUS + " " + print(arg, hole) else MINUS + "(" + print(arg, hole) + ")"
                is Node.Infix -> MINUS + "(" + print(arg, hole) + ")"
            }
            is Node.Prefix -> n.op + " " + (if (n.arg == null || n.arg is Node.Atom) print(n.arg, hole) else "(" + print(n.arg, hole) + ")")
            // 글자 하나와 또 다른 `⁻¹` 뒤에는 그대로 붙고(`a⁻¹`, `a⁻¹⁻¹`), 나머지는 감싼다(`(a * b)⁻¹`).
            is Node.Postfix -> (if (n.arg == null || n.arg is Node.Atom || n.arg is Node.Postfix) print(n.arg, hole) else "(" + print(n.arg, hole) + ")") + n.op
            is Node.Infix -> operand(n.left, hole) + " " + n.op + " " + operand(n.right, hole)
        }

        private fun operand(n: Node?, hole: String): String =
            if (n is Node.Infix) "(" + print(n, hole) + ")" else print(n, hole)
    }
}
