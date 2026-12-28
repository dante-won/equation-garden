package org.comseung.mylean

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import org.comseung.mylean.core.model.text.GameText

/**
 * 앱 언어. 설정 탭에서 고른 언어로 앱만 바꾼다(기기 언어는 그대로다).
 *
 * 문구마다 언어를 가르지 않는다. Activity 의 언어를 바꿀 뿐이고, 화면 문구(`composeResources/values-<언어>/strings.xml`)는
 * 프로세스의 기본 언어를 따라 골라지므로 Activity 가 만들어질 때 그 언어를 프로세스의 기본 언어로 맞춘다([settle]).
 * core 의 문장과 콘텐츠 문구는 그렇게 골라진 파일의 `text_language` 를 따라온다(`MainActivity.onCreate`).
 *
 * - 안드로이드 13 이상: 시스템의 "앱 언어"([LocaleManager])에 맡긴다. 기기 설정의 앱 언어 화면과 같은 값이라 어느 쪽에서
 *   바꿔도 서로 맞는다. 값도 시스템이 간직하고, 바꾸면 Activity 가 다시 만들어진다.
 * - 안드로이드 10~12: 앱 언어가 없다. 고른 값을 여기 적어 두고 [wrap] 으로 Activity 의 리소스에 그 언어를 입힌다.
 *   (AppCompat 을 쓰면 같은 일을 해 주지만, 화면이 전부 Compose 인 이 앱에 AppCompat 과 그 테마를 들일 만큼은 아니다.)
 */
actual object AppLanguage {
    actual val choices: List<Pair<String, String>> = appLanguageChoices

    private const val PREFS = "app_language"
    private const val KEY = "tag"

    /** 지금 고른 언어 코드. 따로 고르지 않아 기기 언어를 따르면 null. */
    actual fun current(context: Context): String? {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            // 인도네시아어는 안드로이드 14 까지 옛 코드 `in` 으로 나온다. 목록의 `id` 로 맞춘다.
            if (locales.isEmpty) null else GameText.code(locales[0])
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        }
        return tag?.takeIf { chosen -> choices.any { it.first == chosen } }
    }

    /** 언어를 바꾼다. [tag] 가 null 이면 기기 언어를 따른다. 화면은 다시 만들어져 새 언어로 뜬다. */
    actual fun set(context: Context, tag: String?) {
        // 12 이하에서는 Activity 를 다시 만들어야 새 언어가 입혀진다. 화면에서 부르므로 context 는 Activity(를 감싼 것)다.
        val activity = context.findActivity() ?: return
        if (tag == current(activity)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            // 다시 만들어지는 Activity 가 곧바로 읽으므로 commit 으로 적는다.
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
                if (tag == null) remove(KEY) else putString(KEY, tag)
            }.commit()
            activity.recreate()
        }
    }

    /** 안드로이드 12 이하에서 고른 언어를 [base] 에 입힌다. `Activity.attachBaseContext` 에서 부른다. 그 밖에는 [base] 그대로다. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = current(base) ?: return base
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList.forLanguageTags(tag))
        return base.createConfigurationContext(config)
    }

    /**
     * 화면 문구가 [activity] 의 언어로 나오게 프로세스의 기본 언어를 맞춘다. `Activity.onCreate` 에서 화면을 올리기 전에 부른다.
     *
     * 화면 문구(Compose Multiplatform 리소스)는 안드로이드의 리소스와 달리 Activity 가 아니라 프로세스의 기본 언어
     * (`LocaleList.getDefault()`)를 보고 `values-<언어>` 를 고른다. 13 이상에서는 시스템이 앱 언어를 기본 언어로도 넣어 주지만,
     * 12 이하에서 [wrap] 으로 입힌 언어는 Activity 에만 있으므로 여기서 옮겨 적는다.
     *
     * 중국어 번체(`zh-Hant`, 대만, 홍콩, 마카오)는 영어로 둔다. 번역은 간체(`values-zh`)뿐인데 Compose 리소스는 언어 코드만 보고
     * 간체를 고르기 때문이다. 안드로이드의 리소스였을 때에도 번체 기기는 영어로 나왔다.
     */
    fun settle(activity: Activity) {
        val locale = activity.resources.configuration.locales[0]
        val traditional = locale.language == "zh" &&
            (locale.script == "Hant" || locale.script.isEmpty() && locale.country in setOf("TW", "HK", "MO"))
        val want = if (traditional) Locale.ENGLISH else locale
        if (LocaleList.getDefault()[0] != want) {
            Locale.setDefault(want)
            LocaleList.setDefault(LocaleList(want))
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
