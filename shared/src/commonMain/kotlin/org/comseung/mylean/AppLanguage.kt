package org.comseung.mylean

import org.comseung.mylean.platform.PlatformContext

/**
 * 앱 언어. 설정 탭에서 고른 언어로 앱만 바꾼다(기기 언어는 그대로다).
 * 고른 값을 어디에 두고 어떻게 입히는지는 플랫폼마다 다르다(`AppLanguage.android.kt`, `AppLanguage.ios.kt`).
 */
expect object AppLanguage {
    /** 고를 수 있는 언어와 그 언어로 적은 이름([appLanguageChoices]). */
    val choices: List<Pair<String, String>>

    /** 지금 고른 언어 코드. 따로 고르지 않아 기기 언어를 따르면 null. */
    fun current(context: PlatformContext): String?

    /** 언어를 바꾼다. [tag] 가 null 이면 기기 언어를 따른다. 화면은 다시 만들어져 새 언어로 뜬다. */
    fun set(context: PlatformContext, tag: String?)
}

/**
 * 고를 수 있는 언어와 그 언어로 적은 이름. 이름은 번역하지 않는다. 화면 문구의 번역(`composeResources/values-<언어>`)이 있는 언어와 같아야 하고,
 * 언어를 더하면 안드로이드의 `app/src/main/res/xml/locales_config.xml` 과 iOS 의 `Info.plist`(`CFBundleLocalizations`)에도 더한다.
 */
val appLanguageChoices: List<Pair<String, String>> = listOf(
    "en" to "English",
    "ko" to "한국어",
    "es" to "Español",
    "ja" to "日本語",
    "zh" to "中文（简体）",
    "de" to "Deutsch",
    "fr" to "Français",
    "pt" to "Português (Brasil)",
    "ru" to "Русский",
    "id" to "Bahasa Indonesia",
)
