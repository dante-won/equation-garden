package org.comseung.mylean.core.model.expr

import org.comseung.mylean.core.model.SET_TYPE
import org.comseung.mylean.core.model.text.GameText

/**
 * 식 안의 묶는 말에 적힌 종류 이름을 화면의 말로 바꾼다: `∀ (d : MyNat),` 는 `∀ (d : 자연수),`.
 * 칠판 아래의 `a b : 자연수` 줄과 같은 말을 쓴다. 화면에 그릴 때만 쓰고, Lean 에 보내는 글은 바꾸지 않는다.
 */
object Kinds {
    private val KEYS = mapOf(
        "MyNat" to "kind.nat", "G" to "kind.group", "R" to "kind.ring", "Prop" to "kind.prop",
        "U" to "kind.element", "V" to "kind.vector", "Ev" to "kind.event", SET_TYPE to "kind.set",
        "R → R" to "kind.fn",
    )
    private val GROUP = Regex("""\(([^:()]+) : ([^()]+)\)""")
    private val BINDER = Regex("""[∀∃] (?:\([^:()]+ : [^()]+\) ?)+,""")

    /** 묶는 말 하나(`∀ (v : V),`)의 종류 이름을 바꾼 것. 모르는 종류는 그대로 둔다. */
    fun shown(op: String): String = GROUP.replace(op) { m ->
        KEYS[m.groupValues[2]]?.let { "(${m.groupValues[1]} : ${GameText[it]})" } ?: m.value
    }

    /** 트리 없이 글로만 있는 식 [text] 안의 묶는 말을 모두 바꾼 것. */
    fun inText(text: String): String = if ('∀' !in text && '∃' !in text) text else BINDER.replace(text) { shown(it.value) }
}
