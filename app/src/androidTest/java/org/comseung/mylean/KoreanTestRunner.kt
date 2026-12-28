package org.comseung.mylean

import android.app.LocaleManager
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import androidx.test.runner.AndroidJUnitRunner
import java.util.Locale
import org.comseung.mylean.core.model.text.GameText

/**
 * 계측 테스트의 러너. 테스트는 한국어 문구(원문)로 기대값을 적었으므로, 기기 언어가 무엇이든 한국어로 돌게 한다.
 *
 * - core 가 만드는 문장([GameText])과 콘텐츠 문구는 여기서 한국어로 못 박는다.
 *   안드로이드는 Activity 가 하나도 없는 동안 프로세스의 기본 언어를 기기 언어로 되돌린다(앱 언어를 따로 정해 두어도 그렇다).
 *   그래서 테스트 클래스의 필드처럼 화면이 뜨기 전에 만드는 문장은 못 박아 두지 않으면 기기 언어로 나온다.
 * - 앱 화면 문구(`strings.xml`)는 앱 언어를 한국어로 바꿔서 맞춘다(안드로이드 13 부터 있는 "앱 언어".
 *   `adb shell cmd locale set-app-locales org.comseung.mylean --locales ko` 와 같은 일이다). 끝나면 원래 값으로 되돌린다.
 *   안드로이드 12 이하에는 앱 언어가 없으니 기기 언어를 한국어로 두고 돌린다.
 */
class KoreanTestRunner : AndroidJUnitRunner() {
    private var before: LocaleList? = null

    override fun onCreate(arguments: Bundle?) {
        GameText.locale = Locale.KOREAN
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = targetContext.getSystemService(LocaleManager::class.java)
            val korean = LocaleList.forLanguageTags("ko")
            val current = manager.applicationLocales
            if (current != korean) {
                before = current
                manager.applicationLocales = korean
            }
        }
        super.onCreate(arguments)
    }

    override fun onStart() {
        // 바뀐 앱 언어가 앱 컨텍스트에 닿은 뒤에 첫 테스트를 시작한다.
        waitForIdleSync()
        super.onStart()
    }

    override fun finish(resultCode: Int, results: Bundle?) {
        val restore = before
        if (restore != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            targetContext.getSystemService(LocaleManager::class.java).applicationLocales = restore
        }
        super.finish(resultCode, results)
    }
}
