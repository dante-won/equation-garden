package org.comseung.mylean.core.model.text

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.TreeId
import org.comseung.mylean.core.model.WorldId
import org.comseung.mylean.core.model.Worlds

/**
 * 콘텐츠 문구의 번역 한 벌. `worlds.json` 의 한국어 문구(Lean 원본) 위에 id 별로 덮어쓴다.
 * 파일은 `content/text/worlds_text_<언어>.json` 이고 앱 에셋 `text/` 로 들어간다(docs/CONTENT.md).
 *
 * 문구만 담는다: 나무와 월드 이름, 스테이지 이름·배우는 것·힌트, 카드 설명. 식, 정리 이름, 택틱, 모범 풀이,
 * 카드 예시는 Lean 이 검사한 것이라 번역하지 않는다. 그래서 덮어써도 [Worlds.contentVersion] 과
 * 스테이지별 검사 버전은 그대로이고, 저장된 증명도 낡은 것으로 바뀌지 않는다.
 *
 * 빠진 항목이나 빈 값은 한국어 원문을 그대로 쓴다.
 */
@Serializable
data class ContentText(
    val trees: Map<TreeId, WorldText> = emptyMap(),
    val worlds: Map<WorldId, WorldText> = emptyMap(),
    val stages: Map<StageId, StageText> = emptyMap(),
    val cards: Map<CardId, CardText> = emptyMap(),
) {
    @Serializable
    data class WorldText(val name: String? = null)

    @Serializable
    data class StageText(val name: String? = null, val teaches: String? = null, val hints: List<String>? = null)

    @Serializable
    /** [name] 은 Lean 이름이 아닌 카드(「정돈」)에만 쓴다. 정리 카드의 이름은 Lean 이름이라 번역하지 않는다. */
    data class CardText(val about: String? = null, val name: String? = null)

    /** 콘텐츠에 없는 id. 번역 파일을 만든 뒤 스테이지를 지우거나 id 를 잘못 적었을 때 생긴다. */
    fun unknownIds(worlds: Worlds): List<String> {
        val t = worlds.trees.map { it.id }.toSet()
        val w = worlds.worlds.map { it.id }.toSet()
        val s = worlds.stages.map { it.id }.toSet()
        val c = worlds.cards.map { it.id }.toSet()
        return trees.keys.filter { it !in t }.map { "tree $it" } +
            this.worlds.keys.filter { it !in w }.map { "world $it" } +
            stages.keys.filter { it !in s }.map { "stage $it" } +
            cards.keys.filter { it !in c }.map { "card $it" }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

        fun decode(text: String): ContentText = json.decodeFromString(serializer(), text)

        fun encode(text: ContentText): String = json.encodeToString(serializer(), text)

        /** 지금 콘텐츠의 문구 전부. 번역 파일의 틀로 쓴다. */
        fun of(worlds: Worlds) = ContentText(
            trees = worlds.trees.filter { it.name.isNotBlank() }.associate { it.id to WorldText(it.name) },
            worlds = worlds.worlds.associate { it.id to WorldText(it.name) },
            stages = worlds.stages.associate { it.id to StageText(it.name, it.teaches, it.hints) },
            cards = worlds.cards.filter { it.about.isNotBlank() }.associate { it.id to CardText(it.about) },
        )

        /** 에셋 안 번역 파일 이름. 한국어는 원문이라 파일이 없다. */
        fun assetName(language: String) = "text/worlds_text_$language.json"
    }
}

/** [text] 의 번역을 덮어쓴 콘텐츠. 문구 말고는 아무것도 바꾸지 않는다. */
fun Worlds.withText(text: ContentText): Worlds = copy(
    trees = trees.map { t -> text.trees[t.id]?.name?.takeIf { it.isNotBlank() }?.let { t.copy(name = it) } ?: t },
    worlds = worlds.map { w -> text.worlds[w.id]?.name?.takeIf { it.isNotBlank() }?.let { w.copy(name = it) } ?: w },
    stages = stages.map { s ->
        val t = text.stages[s.id] ?: return@map s
        s.copy(
            name = t.name?.takeIf { it.isNotBlank() } ?: s.name,
            teaches = t.teaches?.takeIf { it.isNotBlank() } ?: s.teaches,
            // 힌트는 단계 수가 같을 때만 바꾼다. 수가 다르면 힌트 단계 표시(1/3)가 어긋난다.
            hints = t.hints?.takeIf { it.size == s.hints.size && it.none(String::isBlank) } ?: s.hints,
        )
    },
    cards = cards.map { c ->
        val t = text.cards[c.id] ?: return@map c
        c.copy(about = t.about?.takeIf { it.isNotBlank() } ?: c.about, name = t.name?.takeIf { it.isNotBlank() } ?: c.name)
    },
)
