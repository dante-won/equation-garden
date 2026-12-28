package org.comseung.mylean.core.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comseung.mylean.core.model.Worlds
import java.io.FileNotFoundException
import org.comseung.mylean.core.model.text.ContentText
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.model.text.withText

/** 앱에 들어 있는 콘텐츠(`worlds.json`)를 읽는다. 파일은 Lean 의 `export-content` 가 만든다. */
class WorldsRepository(context: Context) {

    private val assets = context.applicationContext.assets

    /**
     * 에셋의 `worlds.json`. 아직 에셋에 없으면(3단계 산출물이 들어오기 전) null.
     * 지금 언어([GameText.language])의 번역 파일(`text/worlds_text_<언어>.json`)이 있으면 문구를 덮어쓴다. 없으면 한국어 원문이다.
     */
    suspend fun load(language: String = GameText.language): Worlds? = withContext(Dispatchers.IO) {
        val worlds = try {
            assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { Worlds.decode(it.readText()) }
        } catch (_: FileNotFoundException) {
            return@withContext null
        }
        val text = try {
            assets.open(ContentText.assetName(language)).bufferedReader(Charsets.UTF_8).use { ContentText.decode(it.readText()) }
        } catch (_: FileNotFoundException) {
            null
        }
        if (text == null) worlds else worlds.withText(text)
    }

    companion object {
        const val ASSET = "worlds.json"
    }
}
