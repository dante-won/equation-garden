package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.tactic.TacticParser
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * iOS(Kotlin/Native)의 정규식 엔진은 JVM 의 것과 다르다. 예를 들어 `\p{N}` 을 모른다(`\p{Nd}\p{Nl}\p{No}` 로 적는다).
 * 모르는 식은 그 객체를 처음 쓸 때 예외가 되므로, 정규식을 든 객체를 하나씩 건드려 본다.
 */
class IosRegexTest {
    @Test
    fun objectsWithRegexesInitialize() {
        for (holder in listOf(Hand, CommandBar, Tips, Messages, Greenhouse, TacticParser)) holder.toString()
    }

    @Test
    fun numberClassesMatchAsOnTheJvm() {
        val found = Regex("""[\p{L}_][\p{L}\p{Nd}\p{Nl}\p{No}_'₀-₉]*""").findAll("a₁ + xᶜ b' = 12. 가 x₂").map { it.value }.toList()
        assertEquals(listOf("a₁", "xᶜ", "b'", "가", "x₂"), found)
    }
}
