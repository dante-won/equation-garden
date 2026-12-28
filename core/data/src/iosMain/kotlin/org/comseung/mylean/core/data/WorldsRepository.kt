package org.comseung.mylean.core.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.text.ContentText
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.model.text.withText
import platform.Foundation.NSBundle
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

/**
 * 앱에 들어 있는 콘텐츠(`worlds.json`)를 읽는다. 안드로이드의 것과 같은 일을 하고, 에셋 대신 [dir] 폴더에서 읽는다.
 * 앱에서는 번들의 리소스 폴더다. 그 아래에 `worlds.json` 과 `text/worlds_text_<언어>.json` 이 있다.
 */
@OptIn(ExperimentalForeignApi::class)
class WorldsRepository(private val dir: String = NSBundle.mainBundle.resourcePath ?: ".") {

    /** `worlds.json` 이 없으면 null. 지금 언어의 번역 파일이 있으면 문구를 덮어쓴다. 없으면 한국어 원문이다. */
    suspend fun load(language: String = GameText.language): Worlds? = withContext(Dispatchers.IO) {
        val worlds = read(ASSET)?.let { Worlds.decode(it) } ?: return@withContext null
        val text = read(ContentText.assetName(language))?.let { ContentText.decode(it) }
        if (text == null) worlds else worlds.withText(text)
    }

    private fun read(name: String): String? = NSString.stringWithContentsOfFile("$dir/$name", NSUTF8StringEncoding, null)

    companion object {
        const val ASSET = "worlds.json"
    }
}
