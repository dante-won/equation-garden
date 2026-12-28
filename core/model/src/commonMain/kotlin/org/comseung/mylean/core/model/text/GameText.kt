package org.comseung.mylean.core.model.text

/**
 * core 모듈이 만드는 화면 문장. 문장은 `src/main/resources` 의 `game.properties`(한국어)와 `game_<언어>.properties` 에 있다.
 * 자리표시는 `%1$s`, `%2$d` 로 쓴다. 번역에 없는 키는 기본 파일에서 찾는다.
 *
 * 공통 코드가 쓰는 것만 여기에 있다. 언어를 못 박는 방법은 플랫폼마다 다르다
 * (JVM 과 안드로이드는 `GameText.locale`, iOS 는 `GameText.languageOverride`).
 */
expect object GameText {
    /** 지금 문장을 고르는 언어 코드(`ko`, `en`, …). 콘텐츠 문구(`worlds_text_<언어>.json`)도 이 값으로 고른다. */
    val language: String

    /** [key] 의 문장. 기본 파일에도 없으면 실수이므로 예외를 던진다. */
    operator fun get(key: String, vararg args: Any?): String

    /** [key] 가 기본 파일에 있는지. */
    fun has(key: String): Boolean
}
