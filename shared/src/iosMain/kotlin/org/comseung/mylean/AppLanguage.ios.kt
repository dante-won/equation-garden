package org.comseung.mylean

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.platform.PlatformContext
import platform.Foundation.NSLocale
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

/**
 * 앱 언어의 iOS 쪽. 고른 언어는 NSUserDefaults 에 적어 두고, 바꾸면 화면이 그 자리에서 새 언어로 다시 그려진다([language]).
 *
 * 화면 문구(Compose Multiplatform 리소스)는 iOS 가 주는 언어 목록(`NSLocale.preferredLanguages`)의 첫 언어를 보고
 * `values-<언어>` 를 고른다. 그 목록은 이 앱의 `AppleLanguages` 설정으로 덮을 수 있어서, 앱이 쓸 언어를 거기에 적는다([apply]).
 */
actual object AppLanguage {
    actual val choices: List<Pair<String, String>> = appLanguageChoices

    private const val KEY = "app_language"

    /** iOS 가 앱의 언어 목록을 읽는 설정. 여기 적은 것이 기기의 언어 목록을 덮는다. */
    private const val APPLE_LANGUAGES = "AppleLanguages"

    /**
     * 화면 문구의 언어 코드(`en`, `ko` …). 상태라서 바꾸면 이것을 읽는 화면(`IosRoot` 의 `key`)이 처음부터 다시 만들어진다.
     * [apply] 가 정한다.
     */
    var language: String by mutableStateOf("en")
        private set

    /** 지금 고른 언어 코드. 따로 고르지 않아 기기 언어를 따르면 null. */
    actual fun current(context: PlatformContext): String? = chosen()

    /** 언어를 바꾼다. [tag] 가 null 이면 기기 언어를 따른다. */
    actual fun set(context: PlatformContext, tag: String?) {
        if (tag == chosen()) return
        val defaults = NSUserDefaults.standardUserDefaults
        if (tag == null) defaults.removeObjectForKey(KEY) else defaults.setObject(tag, KEY)
        apply()
    }

    /** 지난번에 이 앱이 `AppleLanguages` 에 적은 언어. 지금 값이 이것과 다르면 iOS 설정에서 앱 언어를 바꾼 것이다. */
    private const val APPLIED = "app_language_applied"

    /**
     * 고른 언어(없으면 기기 언어)를 화면 문구와 core 의 문장에 입힌다. 앱을 켤 때와 언어를 바꿀 때 부른다.
     *
     * 이 앱의 `AppleLanguages` 는 두 곳에서 적는다: 이 함수, 그리고 iOS 설정의 "앱 언어". 지난번에 적은 값([APPLIED])과 견주어
     * 누가 적었는지 가린다.
     * - 지금 값이 지난번에 적은 것과 다르면 설정에서 바꾼 것이다. 그 언어를 앱 안에서 고른 언어로 삼는다(나중에 고른 쪽이 이긴다).
     * - 같으면 우리가 적은 것이라 기기 언어로 치지 않는다. 기기의 언어 목록을 따로 읽는다.
     */
    fun apply() {
        val defaults = NSUserDefaults.standardUserDefaults
        val applied = defaults.stringForKey(APPLIED)
        val own = ownLanguages()
        // 적은 기록이 없으면(이 기록을 두기 전의 판에서 올라온 경우) 지금 값은 우리가 적은 것으로 본다.
        val fromSettings = own?.takeIf { applied != null && it.isNotEmpty() && it != listOf(applied) }
        // 설정에서 고른 언어는 앱 안에서 고른 것으로 적어 둔다. 아래에서 `AppleLanguages` 를 우리 값으로 덮어도 다음에 켤 때 남는다.
        if (fromSettings != null) defaults.setObject(firstSupported(fromSettings), KEY)
        // 우리가 적어 둔 값은 지운다. 그래야 아래에서 기기의 언어 목록이 보인다.
        else defaults.removeObjectForKey(APPLE_LANGUAGES)
        val next = chosen() ?: firstSupported(deviceLanguages())
        defaults.setObject(listOf(next), APPLE_LANGUAGES)
        defaults.setObject(next, APPLIED)
        GameText.languageOverride = next
        language = next
    }

    /** 이 앱의 설정에만 적힌 `AppleLanguages`. 없으면 null. 테스트 실행 파일처럼 앱 묶음이 없으면 지금 보이는 값을 준다. */
    private fun ownLanguages(): List<String>? {
        val defaults = NSUserDefaults.standardUserDefaults
        val id = NSBundle.mainBundle.bundleIdentifier
        val value = if (id == null) defaults.objectForKey(APPLE_LANGUAGES) else defaults.persistentDomainForName(id)?.get(APPLE_LANGUAGES)
        return (value as? List<*>)?.filterIsInstance<String>()
    }

    /**
     * 기기의 언어 목록(설정 > 일반 > 언어). 이 앱의 `AppleLanguages` 를 지운 뒤에 불러야 한다:
     * 앱의 값이 없으면 같은 이름의 기기 전체 설정이 읽힌다. `NSLocale.preferredLanguages` 는 앱이 켜질 때의 값을 쥐고 있어서 쓰지 않는다.
     */
    private fun deviceLanguages(): List<String> {
        val list = (NSUserDefaults.standardUserDefaults.objectForKey(APPLE_LANGUAGES) as? List<*>)?.filterIsInstance<String>().orEmpty()
        return list.ifEmpty { NSLocale.preferredLanguages.filterIsInstance<String>() }
    }

    private fun chosen(): String? =
        NSUserDefaults.standardUserDefaults.stringForKey(KEY)?.takeIf { tag -> choices.any { it.first == tag } }


    /**
     * 언어 목록에서 번역이 있는 첫 언어. 없으면 영어.
     * 중국어 번체(`zh-Hant`)는 안드로이드에서와 같이 간체 번역을 쓰지 않고 영어로 간다.
     */
    private fun firstSupported(tags: List<String>): String {
        val supported = choices.map { it.first }.toSet()
        for (text in tags) {
            val code = text.substringBefore('-').let { if (it == "in") "id" else it }
            if (code == "zh" && (text.contains("Hant") || text.endsWith("-TW") || text.endsWith("-HK"))) return "en"
            if (code in supported) return code
        }
        return "en"
    }
}
