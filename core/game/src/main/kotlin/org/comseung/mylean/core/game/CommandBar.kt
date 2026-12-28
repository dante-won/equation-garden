package org.comseung.mylean.core.game

/** 입력창 위 한 줄의 키 하나. 누르면 [insert] 가 입력 끝에 붙는다. */
data class BarKey(val label: String, val insert: String, val suggestion: Boolean = false)

/** 입력창 위 한 줄: 평소에는 기호 키, 이름을 치기 시작하면 손패 이름의 자동완성 후보. */
object CommandBar {

    val symbols: List<BarKey> = listOf("←", "→", "[", "]", "∀", "≠", "≤", "∨", "at", "rw ")
        .map { BarKey(it.trim(), it) }

    fun keys(input: String, names: List<String>): List<BarKey> {
        val word = LAST_WORD.find(input)?.value.orEmpty()
        val suggestions = if (word.length >= 2 && KEYWORD_PREFIXES.none { word.startsWith(it) }) {
            names.distinct().filter { it.startsWith(word) && it != word }
        } else {
            emptyList()
        }
        return if (suggestions.isEmpty()) symbols else suggestions.map { BarKey(it, it.substring(word.length), suggestion = true) }
    }

    private val LAST_WORD = Regex("[\\p{L}\\p{Nd}\\p{Nl}\\p{No}_.']+$")

    /** `rw`, `at`, `rfl`, `induction` 을 치는 중에는 후보를 띄우지 않는다. */
    private val KEYWORD_PREFIXES = listOf("rw", "at", "rf", "in")
}
