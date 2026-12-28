package org.comseung.mylean.core.ui

/**
 * 한글 낱말 가운데에서 줄이 바뀌지 않게 한 글을 돌려준다.
 *
 * 안드로이드는 한글을 글자마다 끊을 수 있다고 보아서, 좁은 말풍선에서는 "볼게 / 요." 처럼 한 글자만 다음 줄로 넘어간다.
 * 빈칸이 아닌 두 글자가 붙어 있고 둘 중 하나가 한글이면 그 사이에 폭 없는 이음 글자(U+200D)를 끼운다. 그 앞뒤에서는 줄이 바뀌지 않아 줄은 빈칸에서만 바뀐다.
 * 낱말 잇기(U+2060, U+FEFF)는 쓰지 않는다. 에뮬레이터(API 33)에서 끼운 자리마다 1px 쯤 자간이 벌어졌다. U+200D 는 글의 너비가 그대로다.
 *
 * 화면에 그릴 글에만 쓴다. 읽어 주는 글과 테스트가 보는 글은 원문을 semantics 로 따로 준다.
 */
fun String.keepWords(): String = buildString(length * 2) {
    var prev = ' '
    for (c in this@keepWords) {
        if (!prev.isWhitespace() && !c.isWhitespace() && (prev.isHangul() || c.isHangul())) append('\u200D')
        append(c)
        prev = c
    }
}

private fun Char.isHangul() = this in '\uAC00'..'\uD7A3'

/**
 * Lean 이름(`add_right_comm`)이 좁은 카드에서 밑줄 뒤에서 줄이 바뀌게 한 글을 돌려준다.
 *
 * 이름에는 줄을 바꿀 자리가 없어서, 카드보다 길면 안드로이드가 아무 글자에서나 끊는다("one_eq_su / cc_zero", "add_right / _comm").
 * 밑줄마다 뒤에 폭 없는 빈칸(U+200B)을 끼우면 그 자리에서 먼저 끊긴다("one_eq_ / succ_zero").
 *
 * 화면에 그릴 글에만 쓴다. 읽어 주는 글과 테스트가 보는 글은 원문을 semantics 로 따로 준다.
 */
fun String.breakAfterUnderscores(): String = if ('_' !in this) this else replace("_", "_$ZERO_WIDTH_SPACE")

// 소스에 보이지 않는 글자를 적지 않으려고 숫자로 만든다.
private val ZERO_WIDTH_SPACE = Char(0x200B)
