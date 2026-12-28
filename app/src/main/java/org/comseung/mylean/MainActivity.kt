package org.comseung.mylean

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.audio.GardenAudio
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.ui.GardenTheme
import org.comseung.mylean.res.Res
import org.comseung.mylean.res.text_language
import org.comseung.mylean.ui.GardenApp
import org.comseung.mylean.ui.garden.enableGardenEdgeToEdge
import org.jetbrains.compose.resources.getString

/** 앱의 하나뿐인 Activity. 화면은 전부 Compose 이고 이동은 Navigation Compose 가 맡는다. */
class MainActivity : ComponentActivity() {

    // 안드로이드 12 이하에서는 설정 탭에서 고른 언어를 여기서 입힌다(13 이상은 시스템이 한다).
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 화면 문구(:shared 의 composeResources)는 프로세스의 기본 언어를 보고 골라진다. 먼저 그 언어를 이 Activity 의 언어로 맞춘다.
        AppLanguage.settle(this)
        // core 가 만드는 문장과 콘텐츠 문구도 화면 문구와 같은 언어를 따르게 한다. 골라진 문구 파일에 적힌 언어 코드(text_language)를 읽는다.
        // 따로 `Locale.getDefault()` 를 읽으면 둘이 어긋날 수 있다: 번역이 없는 언어의 기기는 화면 문구가 기본(영어)인데 언어 코드는 제 것이다.
        // 언어가 바뀌면 Activity 가 다시 만들어지므로 여기서 한 번 정하면 된다. 작은 파일 하나를 읽는 일이라 기다린다.
        GameText.locale = Locale.forLanguageTag(runBlocking { getString(Res.string.text_language) })
        enableGardenEdgeToEdge()
        setContent {
            GardenTheme {
                GardenApp()
            }
        }
    }

    // 소리는 화면이 보이는 동안만 낸다. 홈으로 나가거나 화면을 끄면 배경음악이 멈추고, 돌아오면 그 자리에서 이어진다.
    override fun onStart() {
        super.onStart()
        GardenAudio.get(this).setForeground(true)
    }

    override fun onStop() {
        GardenAudio.get(this).setForeground(false)
        super.onStop()
    }
}
