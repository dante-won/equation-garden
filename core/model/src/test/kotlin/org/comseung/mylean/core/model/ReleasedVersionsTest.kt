package org.comseung.mylean.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * [ReleasedVersions] 의 표가 `protocol/releases/` 의 고정본과 지금 콘텐츠에서 계산한 것과 같은지 본다.
 * 판을 더하거나 옮겨 손패가 바뀌면 이 테스트가 실패하면서 붙여 넣을 표를 보여 준다.
 */
class ReleasedVersionsTest {

    private val now: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private val releases: List<Pair<String, Worlds>> =
        File(System.getProperty("garden.releases") ?: error("garden.releases 가 설정되지 않음"))
            .listFiles { f -> f.isDirectory && File(f, "worlds.json").isFile }.orEmpty()
            .sortedBy { it.name }
            .map { it.name to Worlds.decode(File(it, "worlds.json").readText()) }

    /** 손패 말고는 그대로인지: 문제와 규칙이 같고, 지금도 손에 있는 카드의 식이 그때와 같다. */
    private fun sameButTheHand(old: Worlds, was: Stage, now: Worlds, stage: Stage): Boolean {
        val oldCards = old.cards.associate { it.id to it.statement }
        val nowCards = now.cards.associate { it.id to it.statement }
        return old.lean == now.lean &&
            was.theorem == stage.theorem && was.statement == stage.statement &&
            was.tidyLocked == stage.tidyLocked &&
            stage.tactics.containsAll(was.tactics) &&
            was.cards.all { it !in stage.cards || oldCards[it] == nowCards[it] }
    }

    /** 그때는 손에 있었고 지금은 없는 카드의 이름. */
    private fun lost(old: Worlds, was: Stage, stage: Stage): Set<String> {
        val names = old.cards.associate { it.id to it.name }
        return was.cards.filter { it !in stage.cards }.map { names.getValue(it) }.toSortedSet()
    }

    /** 출시 때의 증명이 무엇이든 지금도 통하는지: 문제와 규칙이 같고, 쓸 수 있던 것이 지금도 모두 있다. */
    private fun stillValid(old: Worlds, was: Stage, now: Worlds, stage: Stage): Boolean =
        sameButTheHand(old, was, now, stage) && lost(old, was, stage).isEmpty()

    private fun expected(now: Worlds): Map<StageId, Set<String>> {
        val stages = now.stages.associateBy { it.id }
        val out = sortedMapOf<StageId, MutableSet<String>>()
        for ((_, old) in releases) for (was in old.stages) {
            val stage = stages[was.id] ?: continue
            val then = old.stageVersion(was)
            if (then != now.stageVersion(stage) && stillValid(old, was, now, stage)) out.getOrPut(was.id) { sortedSetOf() } += then
        }
        return out
    }

    /** 손패에서 카드가 빠진 판: 출시 때의 값마다 빠진 카드의 이름. */
    private fun expectedShrunk(now: Worlds): Map<StageId, Map<String, Set<String>>> {
        val stages = now.stages.associateBy { it.id }
        val out = sortedMapOf<StageId, MutableMap<String, Set<String>>>()
        for ((_, old) in releases) for (was in old.stages) {
            val stage = stages[was.id] ?: continue
            val gone = lost(old, was, stage)
            if (gone.isNotEmpty() && sameButTheHand(old, was, now, stage)) out.getOrPut(was.id) { sortedMapOf() }[old.stageVersion(was)] = gone
        }
        return out
    }

    @Test
    fun theTableIsWhatTheReleasesSay() {
        val want = expected(now)
        val order = now.stages.map { it.id }
        val text = want.entries.sortedBy { order.indexOf(it.key) }.joinToString("\n") { (id, versions) ->
            "        \"$id\" to setOf(${versions.joinToString(", ") { "\"$it\"" }}),"
        }
        assertEquals(
            "ReleasedVersions 의 표가 고정본과 다르다. `older` 의 내용을 아래로 바꾼다:\n$text\n",
            want.mapValues { it.value.toSet() }, ReleasedVersions.table,
        )
    }

    @Test
    fun theShrunkTableIsWhatTheReleasesSay() {
        val want = expectedShrunk(now)
        val order = now.stages.map { it.id }
        val text = want.entries.sortedBy { order.indexOf(it.key) }.joinToString("\n") { (id, versions) ->
            "        \"$id\" to mapOf(\n" + versions.entries.joinToString("\n") { (version, gone) ->
                "            \"$version\" to setOf(${gone.joinToString(", ") { "\"$it\"" }}),"
            } + "\n        ),"
        }
        assertEquals(
            "ReleasedVersions 의 표가 고정본과 다르다. `shrunk` 의 내용을 아래로 바꾼다:\n$text\n",
            want.mapValues { it.value.toMap() }, ReleasedVersions.shrunkTable.mapValues { it.value.mapValues { e -> e.value.toSortedSet() as Set<String> } },
        )
    }

    /** 출시 때 깬 기록은 그 판이 그대로면 최신이고, 문제가 바뀐 판이면 낡은 것이다. 손패가 줄어든 판은 증명이 빠진 카드를 썼는지에 달렸다. */
    @Test
    fun aRecordFromAReleaseIsCurrentUnlessTheStageReallyChanged() {
        for ((version, old) in releases) for (was in old.stages) {
            val stage = now.stages.firstOrNull { it.id == was.id } ?: continue
            val then = old.stageVersion(was)
            assertEquals("$version ${was.id}", stillValid(old, was, now, stage), now.isCurrent(stage, then))
            val gone = lost(old, was, stage)
            if (gone.isEmpty() || !sameButTheHand(old, was, now, stage)) continue
            // 모범 풀이가 빠진 카드를 쓰지 않으면(옮긴 판은 그래야 한다) 그 풀이로 남긴 기록은 최신이다.
            assertTrue("$version ${was.id}: 모범 풀이가 빠진 카드 $gone 를 씀", now.isCurrent(stage, then, stage.solution))
            assertFalse("$version ${was.id}", now.isCurrent(stage, then, listOf("rw [${gone.first()}]")))
            assertFalse("$version ${was.id}", now.isCurrent(stage, then, listOf("rw [← MyNat.${gone.first()} a b]")))
        }
    }

    /** 손패가 늘기만 한 것은 통하고, 카드가 빠지거나 그 식이 바뀐 것은 통하지 않는다고 계산한다. */
    @Test
    fun onlyAGrownHandKeepsAProofValid() {
        val (_, old) = releases.last()
        val was = old.stages.first { it.id == "add.9" }
        val same = now.stages.first { it.id == "add.9" }
        val extra = now.cards.first { it.playable && it.id !in was.cards }
        assertTrue(stillValid(old, was, now, same.copy(cards = same.cards + extra.id)))
        assertFalse(stillValid(old, was, now, same.copy(cards = same.cards.drop(1))))
        assertFalse(stillValid(old, was, now, same.copy(tactics = same.tactics.drop(1))))
        assertFalse(stillValid(old, was, now, same.copy(statement = same.statement + " ")))
        assertFalse(stillValid(old, was, now, same.copy(tidyLocked = !same.tidyLocked)))
        val reworded = now.copy(cards = now.cards.map { if (it.id == was.cards.first()) it.copy(statement = it.statement + " ") else it })
        assertFalse(stillValid(old, was, reworded, same))
        // 모르는 값은 통하지 않는다.
        assertFalse(ReleasedVersions.stillValid("add.9", "0000000000000000"))
    }
}
