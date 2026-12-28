package org.comseung.mylean.core.model.text

import java.util.Locale
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap

/**
 * core 모듈(순수 Kotlin)이 만드는 화면 문장. 앱의 `strings.xml` 과 같은 구실을 한다.
 * core 는 안드로이드 리소스를 쓸 수 없어서, 문장을 같은 패키지의 `game.properties` 에 둔다.
 *
 * - `game.properties` 가 기본(한국어)이고, 번역은 `game_en.properties` 처럼 언어 코드를 붙여 같은 키로 넣는다.
 *   번역에 없는 키는 기본 파일에서 찾는다.
 * - 언어는 [locale] 이 정한다. null 이면 그때그때 `Locale.getDefault()` 를 따른다(안드로이드는 앱 언어를 바꾸면 이 값도 바뀐다).
 * - 자리표시는 `strings.xml` 과 같이 `%1$s`, `%2$d` 로 쓴다. 값이 없는 문장은 서식을 거치지 않으니 `%` 를 그대로 써도 된다.
 * - 파일은 UTF-8 이다.
 */
actual object GameText {
    /** 테스트나 설정 화면에서 언어를 못 박을 때. null 이면 시스템 언어. */
    @Volatile
    var locale: Locale? = null

    /**
     * 지금 문장을 고르는 언어 코드(`ko`, `en`, …). 콘텐츠 문구(`worlds_text_<언어>.json`)도 이 값으로 고른다.
     * 그래야 [locale] 을 못 박았을 때 core 의 문장과 콘텐츠 문구가 같은 언어로 나온다.
     */
    actual val language: String get() = code(locale ?: Locale.getDefault())

    /**
     * [loc] 의 언어 코드. 인도네시아어는 실행 환경에 따라 `in`(옛 코드: 안드로이드 14 까지와 옛 JDK)이나 `id` 로 나오므로
     * 번역 파일 이름에 쓰는 `id` 로 맞춘다.
     */
    fun code(loc: Locale): String = if (loc.language == "in") "id" else loc.language

    private const val BASE = "game"
    private val cache = ConcurrentHashMap<String, Properties>()

    /** [key] 의 문장. 기본 파일에도 없으면 실수이므로 예외를 던진다. */
    actual operator fun get(key: String, vararg args: Any?): String {
        val loc = locale ?: Locale.getDefault()
        val raw = candidates(loc).firstNotNullOfOrNull { load(it).getProperty(key) }
            ?: error("GameText: '$key' 가 $BASE.properties 에 없습니다")
        return if (args.isEmpty()) raw else String.format(loc, raw, *args)
    }

    /** [key] 가 기본 파일에 있는지. 테스트가 쓴다. */
    actual fun has(key: String): Boolean = load(BASE).getProperty(key) != null

    /** 기본 파일의 모든 키. 테스트가 번역 파일과 맞춰 볼 때 쓴다. */
    fun keys(name: String = BASE): Set<String> = load(name).stringPropertyNames()

    private fun candidates(loc: Locale): List<String> = listOfNotNull(
        if (loc.language.isNotEmpty() && loc.country.isNotEmpty()) "${BASE}_${code(loc)}_${loc.country}" else null,
        if (loc.language.isNotEmpty()) "${BASE}_${code(loc)}" else null,
        BASE,
    )

    private fun load(name: String): Properties = cache.getOrPut(name) {
        Properties().apply {
            GameText::class.java.getResourceAsStream("/org/comseung/mylean/core/model/text/$name.properties")?.reader(Charsets.UTF_8)?.use { load(it) }
        }
    }
}
