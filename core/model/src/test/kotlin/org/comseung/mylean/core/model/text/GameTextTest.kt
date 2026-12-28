package org.comseung.mylean.core.model.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale
import java.util.Properties

class GameTextTest {

    /** 코드에서 쓰는 `GameText["…"]` 의 키가 모두 기본 파일에 있다. 오타는 실행 중에야 드러나므로 여기서 잡는다. */
    @Test
    fun everyKeyUsedInCodeExists() {
        val root = File("../..").canonicalFile
        val dirs = listOf("core/model/src/main", "core/game/src/main", "app/src/main/java").map { File(root, it) }.filter { it.isDirectory }
        assertTrue("소스 폴더를 찾지 못함: $root", dirs.isNotEmpty())
        val used = dirs.flatMap { dir -> dir.walk().filter { it.extension == "kt" }.toList() }
            .flatMap { file ->
                file.readLines().filter { "GameText[" in it }.flatMap { line -> KEY.findAll(line).map { it.groupValues[1] to file.name } }
            }
        assertTrue(used.isNotEmpty())
        val missing = used.filter { (key, _) -> !GameText.has(key) }
        assertEquals("game.properties 에 없는 키", emptyList<Pair<String, String>>(), missing)
    }

    /** 번역 파일에는 기본 파일에 없는 키가 없어야 한다(오타로 번역이 안 쓰이는 것을 막는다). */
    @Test
    fun translationsOnlyUseKnownKeys() {
        val dir = File("src/main/resources/org/comseung/mylean/core/model/text")
        val base = GameText.keys()
        for (file in dir.listFiles().orEmpty().filter { it.name.startsWith("game_") && it.extension == "properties" }) {
            val extra = GameText.keys(file.nameWithoutExtension) - base
            assertEquals("${file.name} 에만 있는 키", emptySet<String>(), extra)
        }
    }

    /**
     * 번역 문장은 원문에 있는 자리표시(`%1$s`, `%2$d`)만 쓰고, 한글이 남아 있지 않고, 빠진 키가 없다.
     * 원문에 없는 번호를 쓰면 그 문장을 만들 때 죽는다. 원문의 자리표시를 덜 쓰는 것은 된다.
     */
    @Test
    fun translationsKeepThePlaceholdersAndLeaveNoKorean() {
        val base = properties(File(DIR, "game.properties"))
        for (file in translationFiles()) {
            val text = properties(file)
            val wrong = text.stringPropertyNames().sorted().filter { key ->
                val given = placeholders(base.getProperty(key).orEmpty()) + UNUSED_IN_KOREAN[key].orEmpty()
                !given.containsAll(placeholders(text.getProperty(key)))
            }
            assertEquals("${file.name}: 원문에 없는 자리표시를 쓴 키", emptyList<String>(), wrong)
            val korean = text.stringPropertyNames().sorted().filter { key -> text.getProperty(key).any { it in '가'..'힣' } }
            assertEquals("${file.name}: 한글이 남은 키", emptyList<String>(), korean)
            assertEquals("${file.name}: 빠진 키", emptyList<String>(), (base.stringPropertyNames() - text.stringPropertyNames()).sorted())
        }
    }

    /**
     * 지도가 글자로 가려내는 두 가지가 언어마다 맞는다.
     * - 보상 줄: `map.fact.reward` 는 `map.fact.reward_prefix` 로 시작해야 카드 이름이 굵게 나온다.
     *   「정돈」 보상 줄(`map.fact.reward_tidy`)은 그 앞머리로 시작하지 않거나 낫표(「)가 있어야 카드 이름으로 잘못 굵어지지 않는다.
     * - 판 이름의 종류 표시: `map.name_prefixes` 는 셋(보스, 연습, 도전)이고 빈 것이 없다.
     */
    @Test
    fun mapMarkersWorkInEveryLanguage() {
        for (file in listOf(File(DIR, "game.properties")) + translationFiles()) {
            val text = properties(file)
            val prefix = text.getProperty("map.fact.reward_prefix")
            assertTrue("${file.name}: map.fact.reward", text.getProperty("map.fact.reward").startsWith(prefix))
            val tidy = text.getProperty("map.fact.reward_tidy")
            assertTrue("${file.name}: map.fact.reward_tidy", !tidy.startsWith(prefix) || "「" in tidy)
            val kinds = text.getProperty("map.name_prefixes").split('|')
            assertEquals("${file.name}: map.name_prefixes", 3, kinds.size)
            assertTrue("${file.name}: map.name_prefixes", kinds.none(String::isBlank))
        }
    }

    @Test
    fun formatsLikeStringsXml() {
        val before = GameText.locale
        try {
            GameText.locale = Locale.KOREAN
            assertEquals("덧셈 4", GameText["origin.stage", "덧셈", "4"])
            assertEquals("힌트 2/3 · 다음은 rfl", GameText["msg.hint", 2, 3, "다음은 rfl"])
            assertEquals("보상 ", GameText["map.fact.reward_prefix"])
            assertEquals(listOf("보스: ", "연습: ", "도전: "), GameText["map.name_prefixes"].split('|'))
            // 번역이 없는 언어는 기본(한국어)으로 돌아간다.
            GameText.locale = Locale.forLanguageTag("xx")
            assertEquals("목표", GameText["error.where.goal"])
        } finally {
            GameText.locale = before
        }
    }

    /** 인도네시아어는 실행 환경에 따라 언어 코드가 `in` 이나 `id` 로 나온다. 어느 쪽이든 `game_id.properties` 를 읽는다. */
    @Test
    fun indonesianIsFoundUnderEitherCode() {
        val before = GameText.locale
        try {
            for (tag in listOf("id", "in")) {
                GameText.locale = Locale.forLanguageTag(tag)
                assertEquals(tag, "id", GameText.language)
                assertEquals(tag, "Bos", GameText["map.boss"])
            }
        } finally {
            GameText.locale = before
        }
    }

    private fun translationFiles(): List<File> =
        DIR.listFiles().orEmpty().filter { it.name.startsWith("game_") && it.extension == "properties" }.sortedBy { it.name }
            .also { assertTrue("번역 파일을 찾지 못함: $DIR", it.isNotEmpty()) }

    private fun properties(file: File) = Properties().apply { file.reader(Charsets.UTF_8).use { load(it) } }

    private fun placeholders(text: String): List<String> = PLACEHOLDER.findAll(text).map { it.value }.toSortedSet().toList()

    private companion object {
        val DIR = File("src/main/resources/org/comseung/mylean/core/model/text")
        val PLACEHOLDER = Regex("""%\d+\$[sd]""")
        /** 코드가 넘기지만 한국어 문장은 쓰지 않는 값. `tree.after.many` 는 한국어가 이름("곱셈+부등식")을, 이름이 긴 언어가 개수("After 2 worlds")를 쓴다. */
        val UNUSED_IN_KOREAN = mapOf("tree.after.many" to listOf("%2\$d"))
        /** `GameText[` 이 있는 줄의 키. `GameText[if (x) "back.page.ih" else "back.page.hyp"]` 처럼 둘인 것도 잡는다. */
        val KEY = Regex(""""([a-z]+\.[a-z_.]+)"""")
    }
}
