package org.comseung.mylean.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WorldsGoldenTest {

    private val golden = File(System.getProperty("garden.golden") ?: error("garden.golden 이 설정되지 않음"))

    /** worlds sample 은 DTO 로 읽은 뒤 같은 문자열로 다시 써진다 */
    @Test
    fun worldsSampleRoundTrips() {
        val text = File(golden, "worlds.sample.json").readText().trim()
        val worlds = Worlds.decode(text)
        assertEquals(text, Worlds.encode(worlds))
    }

    /** worlds sample 안의 참조가 서로 맞는다 */
    @Test
    fun worldsSampleReferencesAreConsistent() {
        val worlds = Worlds.decode(File(golden, "worlds.sample.json").readText())
        assertEquals(Worlds.SCHEMA, worlds.schema)
        val stageIds = worlds.stages.map { it.id }.toSet()
        val worldIds = worlds.worlds.map { it.id }.toSet()
        val cardIds = worlds.cards.map { it.id }.toSet()
        for (world in worlds.worlds) {
            assertTrue(world.id, stageIds.containsAll(world.stages))
            assertTrue(world.id, stageIds.containsAll(world.requires))
            assertTrue(world.id, cardIds.containsAll(world.seedCards))
        }
        for (stage in worlds.stages) {
            assertTrue(stage.id, stage.world in worldIds)
            assertEquals(stage.id, stage.par, stage.solution.size)
            assertEquals(stage.id, 3, stage.hints.size)
            assertTrue(stage.id, cardIds.containsAll(stage.given.cards + stage.reward.cards + stage.cards))
            assertTrue(stage.id, cardIds.containsAll(stage.given.tactics + stage.tactics))
            assertTrue(stage.id, worldIds.containsAll(stage.reward.worlds))
        }
    }

    /** Lean 이 만든 실제 worlds.json 도 DTO 로 읽은 뒤 같은 문자열로 다시 써진다 (파일이 없으면 건너뛴다) */
    @Test
    fun exportedWorldsRoundTrips() {
        val file = File(System.getProperty("garden.worlds") ?: "")
        org.junit.Assume.assumeTrue("export/worlds.json 이 아직 없음", file.isFile)
        val text = file.readText().trim()
        val worlds = Worlds.decode(text)
        assertEquals(text, Worlds.encode(worlds))
        assertEquals(Worlds.SCHEMA, worlds.schema)
        val stageIds = worlds.stages.map { it.id }.toSet()
        for (world in worlds.worlds) assertTrue(world.id, stageIds.containsAll(world.stages))
        for (stage in worlds.stages) assertEquals(stage.id, stage.par, stage.solution.size)
    }

    /** 기준형은 키를 사전순으로 놓고 공백을 쓰지 않는다 */
    @Test
    fun canonicalFormSortsKeysAndHasNoSpaces() {
        val element = kotlinx.serialization.json.Json.parseToJsonElement("""{ "b": [1, {"z": null, "a": "가\n"}], "a": true }""")
        assertEquals("""{"a":true,"b":[1,{"a":"가\n","z":null}]}""", CanonicalJson.write(element))
    }
}
