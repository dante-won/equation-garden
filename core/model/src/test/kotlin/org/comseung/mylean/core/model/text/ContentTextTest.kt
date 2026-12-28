package org.comseung.mylean.core.model.text

import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.stageVersion
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ContentTextTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    @Test
    fun translationReplacesTextOnly() {
        val text = ContentText(
            worlds = mapOf("add" to ContentText.WorldText("Addition")),
            stages = mapOf("add.5" to ContentText.StageText(name = "Swap the order", hints = listOf("one", "two", "three"))),
            cards = mapOf("MyNat.add_comm" to ContentText.CardText("Order does not matter.")),
        )
        val en = worlds.withText(text)
        assertEquals("Addition", en.worlds.first { it.id == "add" }.name)
        val stage = en.stages.first { it.id == "add.5" }
        assertEquals("Swap the order", stage.name)
        assertEquals(listOf("one", "two", "three"), stage.hints)
        assertEquals(worlds.stages.first { it.id == "add.5" }.teaches, stage.teaches)
        assertEquals("Order does not matter.", en.cards.first { it.id == "MyNat.add_comm" }.about)
        // 증명에 영향을 주는 것은 그대로다.
        assertEquals(worlds.contentVersion, en.contentVersion)
        for (s in worlds.stages) assertEquals(worlds.stageVersion(s), en.stageVersion(en.stages.first { it.id == s.id }))
    }

    @Test
    fun hintsWithADifferentCountAreIgnored() {
        val en = worlds.withText(ContentText(stages = mapOf("add.5" to ContentText.StageText(hints = listOf("only one")))))
        assertEquals(worlds.stages.first { it.id == "add.5" }.hints, en.stages.first { it.id == "add.5" }.hints)
    }

    @Test
    fun templateRoundTripsToTheSameContent() {
        val template = ContentText.decode(ContentText.encode(ContentText.of(worlds)))
        assertEquals(worlds, worlds.withText(template))
        assertEquals(emptyList<String>(), template.unknownIds(worlds))
    }

    /** 저장소의 번역 파일은 모두 지금 콘텐츠의 id 만 쓴다. */
    @Test
    fun bundledTranslationsUseKnownIds() {
        val dir = File("../../content/text")
        for (file in dir.listFiles().orEmpty().filter { it.name.startsWith("worlds_text_") && it.extension == "json" }) {
            assertEquals(file.name, emptyList<String>(), ContentText.decode(file.readText()).unknownIds(worlds))
        }
    }

    /**
     * 저장소의 번역 파일을 덮어쓰면 한글 문구가 남지 않는다.
     * 빠진 항목, 단계 수가 달라 버려진 힌트, 번역하지 않은 「정돈」 카드 이름이 여기서 걸린다.
     */
    @Test
    fun bundledTranslationsLeaveNoKorean() {
        fun korean(text: String) = text.any { it in '가'..'힣' }
        val dir = File("../../content/text")
        for (file in dir.listFiles().orEmpty().filter { it.name.startsWith("worlds_text_") && it.extension == "json" }) {
            val out = worlds.withText(ContentText.decode(file.readText()))
            val left = out.trees.filter { korean(it.name) }.map { "tree ${it.id}" } +
                out.worlds.filter { korean(it.name) }.map { "world ${it.id}" } +
                out.stages.filter { korean(it.name) || korean(it.teaches) || it.hints.any(::korean) }.map { "stage ${it.id}" } +
                out.cards.filter { korean(it.name) || korean(it.about) }.map { "card ${it.id}" }
            assertEquals(file.name, emptyList<String>(), left)
        }
    }
}
