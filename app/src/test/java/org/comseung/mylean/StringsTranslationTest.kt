package org.comseung.mylean

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * 화면 문구(`shared/src/commonMain/composeResources`)의 언어별 `values-<언어>/strings.xml` 이
 * 기본 문구(`values/strings.xml`, 영어)와 짝이 맞는지 본다.
 * `values-en` 은 기본 문구와 글자까지 같아야 한다(둘을 따로 두는 까닭은 `values/strings.xml` 머리에 있다).
 * 빠진 이름과 자리표시, 배열 길이, 남은 한글은 여기서만 잡힌다(Compose 리소스는 lint 가 보지 않는다).
 */
class StringsTranslationTest {

    /** 이름 → 문장들. 배열은 `이름[0]`, 복수형은 `이름#other` 로 편다. 번역하지 않는 것([UNTRANSLATED])은 뺀다. */
    private fun strings(file: File): Map<String, String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val out = LinkedHashMap<String, String>()
        val nodes = root.childNodes
        for (i in 0 until nodes.length) {
            val e = nodes.item(i) as? Element ?: continue
            val name = e.getAttribute("name")
            if (name in UNTRANSLATED) continue
            val items = e.getElementsByTagName("item")
            when (e.tagName) {
                "string" -> out[name] = e.textContent
                "string-array" -> for (k in 0 until items.length) out["$name[$k]"] = items.item(k).textContent
                "plurals" -> for (k in 0 until items.length) {
                    val item = items.item(k) as Element
                    out["$name#${item.getAttribute("quantity")}"] = item.textContent
                }
            }
        }
        return out
    }

    private fun placeholders(text: String): List<String> = PLACEHOLDER.findAll(text).map { it.value }.toSortedSet().toList()

    @Test
    fun translationsMatchTheSource() {
        val res = File("../shared/src/commonMain/composeResources")
        val base = strings(File(res, "values/strings.xml"))
        val translated = res.listFiles().orEmpty().filter { it.name.startsWith("values-") && File(it, "strings.xml").isFile }.sortedBy { it.name }
        assertTrue("번역 폴더를 찾지 못함: ${res.absolutePath}", translated.isNotEmpty())
        // 복수형은 언어마다 갈래(one, many, other)가 다르므로 other 만 맞춰 본다.
        val required = base.keys.filter { '#' !in it || it.endsWith("#other") }.toSet()
        assertEquals("en", base["text_language"])
        assertEquals("values-en 은 기본 문구와 같아야 한다", base, strings(File(res, "values-en/strings.xml")))
        for (dir in translated) {
            val text = strings(File(dir, "strings.xml"))
            // core 의 문장과 콘텐츠 문구가 이 값의 언어를 따른다. 폴더의 언어와 다르면 화면이 두 언어로 섞인다.
            val language = dir.name.removePrefix("values-")
            assertEquals("${dir.name}: text_language", language, text["text_language"])
            val names = text.keys.filter { '#' !in it || it.endsWith("#other") }.toSet()
            assertEquals("${dir.name}: 빠진 문구", emptyList<String>(), (required - names).sorted())
            assertEquals("${dir.name}: 원문에 없는 문구", emptyList<String>(), (names - required).sorted())
            val wrong = text.keys.filter { key ->
                val plural = '#' in key && !key.endsWith("#other")
                val source = (if (plural) base[key.substringBefore('#') + "#other"] else base[key]) ?: return@filter false
                // 복수형의 one 은 수를 글로 적어 자리표시가 없어도 된다("the only level").
                val mine = placeholders(text.getValue(key))
                if (plural) !placeholders(source).containsAll(mine) else mine != placeholders(source)
            }
            assertEquals("${dir.name}: 자리표시가 원문과 다른 문구", emptyList<String>(), wrong)
            if (dir.name == "values-ko") continue
            val korean = text.filterValues { value -> value.any { it in '가'..'힣' } }.keys
            assertEquals("${dir.name}: 한글이 남은 문구", emptyList<String>(), korean.toList())
        }
    }

    private companion object {
        /** 기본 문구에만 두는 이름. Compose 리소스에는 `translatable="false"` 가 없어 여기 적는다. */
        val UNTRANSLATED = setOf("about_license_names")
        val PLACEHOLDER = Regex("""%\d+\$[sd]""")
    }
}
