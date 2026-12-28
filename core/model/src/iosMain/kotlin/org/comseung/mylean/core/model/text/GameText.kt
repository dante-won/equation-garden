package org.comseung.mylean.core.model.text

import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

/**
 * iOS 의 [GameText]. 문장은 빌드할 때 `game*.properties` 에서 만든 [gameTextData] 에 들어 있다
 * (iOS 에는 클래스패스 리소스가 없다). 고르는 순서와 서식은 JVM 쪽과 같다.
 */
actual object GameText {
    /** 설정 화면이나 테스트에서 언어를 못 박을 때(`ko`, `en`, `pt-BR` …). null 이면 시스템 언어. */
    var languageOverride: String? = null

    private const val BASE = "game"

    private fun languageAndCountry(): Pair<String, String> {
        val fixed = languageOverride
        if (fixed != null) {
            val parts = fixed.split('-', '_')
            return code(parts[0]) to parts.getOrElse(1) { "" }
        }
        val loc = NSLocale.currentLocale
        return code(loc.languageCode) to (loc.countryCode ?: "")
    }

    /** 인도네시아어의 옛 코드 `in` 을 번역 파일 이름에 쓰는 `id` 로 맞춘다. */
    private fun code(language: String): String = if (language == "in") "id" else language

    actual val language: String get() = languageAndCountry().first

    actual operator fun get(key: String, vararg args: Any?): String {
        val (language, country) = languageAndCountry()
        val names = listOfNotNull(
            if (language.isNotEmpty() && country.isNotEmpty()) "${BASE}_${language}_$country" else null,
            if (language.isNotEmpty()) "${BASE}_$language" else null,
            BASE,
        )
        val raw = names.firstNotNullOfOrNull { gameTextData[it]?.get(key) }
            ?: error("GameText: '$key' 가 $BASE.properties 에 없습니다")
        return if (args.isEmpty()) raw else format(raw, args)
    }

    actual fun has(key: String): Boolean = gameTextData[BASE]?.containsKey(key) == true

    /**
     * 문장 파일이 쓰는 서식만 다룬다: `%s`, `%d`, `%1$s`, `%2$d`, `%%`.
     * 번호가 없는 자리는 앞에서부터 차례로 값을 받는다.
     */
    internal fun format(pattern: String, args: Array<out Any?>): String {
        val out = StringBuilder()
        var next = 0
        var i = 0
        while (i < pattern.length) {
            val c = pattern[i]
            if (c != '%' || i + 1 >= pattern.length) {
                out.append(c)
                i++
                continue
            }
            var j = i + 1
            if (pattern[j] == '%') {
                out.append('%')
                i = j + 1
                continue
            }
            val digits = j
            while (j < pattern.length && pattern[j].isDigit()) j++
            var index = -1
            if (j > digits && j < pattern.length && pattern[j] == '$') {
                index = pattern.substring(digits, j).toInt() - 1
                j++
            } else {
                j = digits
            }
            if (j < pattern.length && (pattern[j] == 's' || pattern[j] == 'd')) {
                if (index < 0) index = next++
                out.append(args.getOrNull(index).toString())
                i = j + 1
            } else {
                // 모르는 서식은 글자 그대로 둔다.
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
}
