package org.comseung.mylean.core.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * JSON 의 기준형: 객체의 키를 사전순으로 놓고 공백 없이 쓴다.
 *
 * Lean 의 `Json.compress` 가 내는 모양과 같다. golden 파일과 `worlds.json` 이 이 모양이라서,
 * DTO 로 읽은 뒤 다시 쓰면 같은 문자열이 나와야 한다.
 */
object CanonicalJson {

    fun write(element: JsonElement): String = StringBuilder().also { write(element, it) }.toString()

    private fun write(element: JsonElement, out: StringBuilder) {
        when (element) {
            is JsonObject -> {
                out.append('{')
                var first = true
                for (key in element.keys.sorted()) {
                    if (!first) out.append(',')
                    first = false
                    out.append(JsonPrimitive(key).toString())
                    out.append(':')
                    write(element.getValue(key), out)
                }
                out.append('}')
            }
            is JsonArray -> {
                out.append('[')
                element.forEachIndexed { i, item ->
                    if (i > 0) out.append(',')
                    write(item, out)
                }
                out.append(']')
            }
            // JsonPrimitive 와 JsonNull. 문자열은 따옴표와 이스케이프가 붙어 나온다.
            else -> out.append(element.toString())
        }
    }
}
