package org.comseung.mylean.platform

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import org.comseung.mylean.core.data.GardenDatabase
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.engine.api.ProofEngine

/*
 * 화면 코드가 플랫폼에 묻는 것. 화면 코드(commonMain)는 안드로이드나 iOS 의 API 를 직접 부르지 못하므로 여기 적힌 이름으로 부르고,
 * 실제 일은 src/androidMain 과 src/iosMain 의 같은 이름(actual)이 한다. 플랫폼에 새로 물을 것이 생기면 여기에 더한다.
 *
 * 소리(`audio/GardenAudio`), 앱 언어(`AppLanguage`), 리뷰 창(`review/ReviewPrompt`), 정원 화면이 기기에 묻는 것(`ui/garden/GardenSystem`),
 * 개발자 메뉴(`ui/dev/DevScreens`)는 제 폴더에 같은 방식으로 있다.
 */

/**
 * 플랫폼의 것을 열 때 넘기는 값. 안드로이드에서는 `android.content.Context` 그 자체이고, iOS 에서는 뜻 없이 하나뿐인 값이다.
 * 화면 코드는 [LocalPlatformContext] 에서 받아 아래 함수들에 넘기기만 한다.
 */
expect abstract class PlatformContext

/** 지금 화면의 [PlatformContext]. 안드로이드에서는 `LocalContext` 다. */
expect val LocalPlatformContext: ProvidableCompositionLocal<PlatformContext>

/** 앱의 버전 이름(`1.25`). 읽지 못하면 빈 글. */
expect fun PlatformContext.appVersionName(): String

/** 디버그로 빌드한 앱인지. 개발자 메뉴와 가짜 엔진으로 물러서기는 디버그 빌드에서만 한다. */
expect fun PlatformContext.isDebuggable(): Boolean

/** 앱에 들어 있는 콘텐츠(`worlds.json`)를 [language] 의 문구로 읽는다. 파일이 없으면 null. */
expect suspend fun loadWorlds(context: PlatformContext, language: String): Worlds?

/** 진행 기록을 두는 데이터베이스를 연다. */
expect fun openGardenDatabase(context: PlatformContext): GardenDatabase

/** 앱 안의 Lean 엔진. 안드로이드는 `:lean` 프로세스, iOS 는 앱 안의 스레드다. */
expect fun createNativeEngine(context: PlatformContext): ProofEngine

/** 기기가 켜진 뒤로 흐른 시간(밀리초). 시각이 아니라 간격을 재는 데 쓴다. */
expect fun uptimeMillis(): Long

/** 시스템의 "뒤로"(안드로이드의 뒤로 단추와 동작, iOS 의 화면 왼쪽 가장자리에서 밀기)를 받는다. */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** 키보드가 올라와 있는지. */
expect val WindowInsets.Companion.isImeVisible: Boolean
    @Composable get

/** 키보드가 움직임을 마쳤을 때의 자리. */
expect val WindowInsets.Companion.imeAnimationTarget: WindowInsets
    @Composable get

/**
 * JVM 의 `String.format` 가운데 화면 코드가 쓰는 서식만 채운다: `%s`, `%d`, `%02d`(자릿수 채우기), `%1$s`, `%%`.
 * 번호가 없는 자리는 앞에서부터 차례로 받는다. 화면 문구(`Res.string`)의 서식은 `stringResource` 가 채우므로 이것을 쓰지 않는다.
 */
fun formatText(pattern: String, vararg args: Any?): String {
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
        var digits = j
        while (j < pattern.length && pattern[j].isDigit()) j++
        var index = -1
        if (j > digits && j < pattern.length && pattern[j] == '$') {
            index = pattern.substring(digits, j).toInt() - 1
            j++
            digits = j
            while (j < pattern.length && pattern[j].isDigit()) j++
        }
        val width = pattern.substring(digits, j)
        if (j < pattern.length && (pattern[j] == 's' || pattern[j] == 'd')) {
            if (index < 0) index = next++
            val text = args.getOrNull(index).toString()
            val size = width.toIntOrNull() ?: 0
            out.append(if (width.startsWith("0")) text.padStart(size, '0') else text.padStart(size))
            i = j + 1
        } else {
            out.append(c)
            i++
        }
    }
    return out.toString()
}
