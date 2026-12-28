package org.comseung.mylean.core.model.upgrade

import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.isCurrent
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageStatus
import org.comseung.mylean.core.model.progress.WorldStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 출시한 버전에서 올라온 진행 기록이 지금 콘텐츠에서도 괜찮은지 본다.
 *
 * 출시한 버전마다 그때의 `worlds.json` 이 `protocol/releases/<버전>/` 에 있다. 버전마다 본보기 세이브([SampleSaves])를 만들고,
 * 옛 콘텐츠로 계산한 진행과 지금 콘텐츠로 계산한 진행을 견준다. 지켜야 할 것은 `protocol/releases/README.md` 의 일곱 줄이고,
 * 아래 테스트가 그 순서대로 하나씩이다. 판을 고치거나 더한 뒤 `export-content` 를 돌렸으면 이 테스트도 함께 돌린다.
 */
class UpgradeTest {

    private val now: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private class Release(val version: String, val worlds: Worlds)

    private val releases: List<Release> =
        File(System.getProperty("garden.releases") ?: error("garden.releases 가 설정되지 않음"))
            .listFiles { f -> f.isDirectory && File(f, "worlds.json").isFile }.orEmpty()
            .sortedBy { it.name }
            .map { Release(it.name, Worlds.decode(File(it, "worlds.json").readText())) }

    /** 고정본 하나의 세이브 하나: 옛 콘텐츠로 본 진행과 지금 콘텐츠로 본 진행. */
    private class Case(val where: String, val old: Worlds, val save: SampleSave, val before: Progress, val after: Progress)

    private fun casesFor(now: Worlds): List<Case> = releases.flatMap { release ->
        SampleSaves.all(release.worlds).map { save ->
            Case(
                "${release.version}/${save.name}", release.worlds, save,
                before = Progress.compute(release.worlds, save.records, drafts = save.drafts.map { it.stageId }),
                after = Progress.compute(now, save.records, drafts = save.drafts.map { it.stageId }),
            )
        }
    }

    private val cases: List<Case> by lazy { casesFor(now) }

    private fun accepted(case: Case, what: String) = "${case.where}: $what" in ACCEPTED

    /** 걸린 것 가운데 받아들이기로 한 것을 빼고, 남은 것이 있으면 모두 보여 주며 실패한다. */
    private fun check(problems: List<Pair<Case, String>>) {
        val left = problems.filterNot { (case, what) -> accepted(case, what) }.map { (case, what) -> "${case.where}: $what" }
        assertTrue("업데이트 뒤에 손해가 되는 것:\n" + left.joinToString("\n"), left.isEmpty())
    }

    @Test
    fun thereIsAReleaseToCheck() {
        assertTrue("protocol/releases 에 고정본이 없음", releases.isNotEmpty())
        assertTrue("1.1" in releases.map { it.version })
        // 세이브는 여섯이고 이름이 겹치지 않는다. 에뮬레이터 확인 스크립트가 이 이름으로 고른다.
        val names = SampleSaves.all(releases.first().worlds).map { it.name }
        assertEquals(listOf("intro-only", "add-midway", "add-boss", "pow-12", "all-stars", "all-hints"), names)
    }

    /** 세이브가 그 버전에서 말이 되는지: 깬 판이 모두 그때 들어갈 수 있던 판이다. 틀린 세이브로 아래를 검사하지 않게 한다. */
    @Test
    fun theSavesMakeSenseInTheirOwnRelease() {
        for (case in cases) {
            assertEquals(case.where, case.save.records.map { it.stageId }.toSet(), case.before.cleared)
            for (draft in case.save.drafts) assertEquals(case.where, StageStatus.OPEN, case.before.statusOf(draft.stageId))
            assertTrue("${case.where}: 정돈 칸보다 많이 끼움", case.save.loadout.size <= case.before.tidySlots)
            assertTrue("${case.where}: 갖지 않은 카드를 끼움", case.save.loadout.all(case.before::owns))
        }
        val byName = cases.filter { it.where.startsWith("1.1/") }.associateBy { it.save.name }
        assertTrue(byName.getValue("add-boss").save.loadout.isNotEmpty())
        assertEquals(0, byName.getValue("all-hints").before.stars - byName.getValue("intro-only").before.stars)
        assertEquals(byName.getValue("all-stars").save.records.size, byName.getValue("all-stars").before.stars)
    }

    /** 1. 고정본에 있던 판의 id 가 모두 지금 콘텐츠에 있다 */
    @Test
    fun everyReleasedStageIsStillThere() {
        val ids = now.stages.map { it.id }.toSet()
        for (release in releases) {
            val gone = release.worlds.stages.map { it.id }.filter { it !in ids }
            assertTrue("${release.version}: 없어진 판 $gone", gone.isEmpty())
        }
    }

    /** 2. 깬 판은 여전히 깬 판이고, 별이 줄지 않는다 */
    @Test
    fun clearedStagesAndStarsAreKept() = check(clearedStagesAndStarsAreKept(cases, now))

    private fun clearedStagesAndStarsAreKept(cases: List<Case>, now: Worlds): List<Pair<Case, String>> =
        cases.flatMap { case ->
            case.before.cleared.filter { it !in case.after.cleared }.map { case to "깬 판이 아니게 됨 $it" } +
                case.before.cleared.filter { case.before.starred(it) && !case.after.starred(it) }.map { case to "별이 사라짐 $it" } +
                listOfNotNull((case to "별 ${case.before.stars} → ${case.after.stars}").takeIf { case.after.stars < case.before.stars })
        }

    /** 3. 열려 있던 월드는 여전히 열려 있다 */
    @Test
    fun openWorldsStayOpen() = check(openWorldsStayOpen(cases, now))

    private fun openWorldsStayOpen(cases: List<Case>, now: Worlds): List<Pair<Case, String>> =
        cases.flatMap { case ->
            val open = case.old.worlds.filter { case.before.statusOf(it) != WorldStatus.LOCKED }.map { it.id }
            val after = now.worlds.associateBy { it.id }
            open.filter { id -> after[id]?.let { case.after.statusOf(it) != WorldStatus.LOCKED } != true }.map { case to "월드가 닫힘 $it" } +
                case.before.unlockedWorlds.filter { it !in case.after.unlockedWorlds }.map { case to "열린 곳이 닫힘 $it" }
        }

    /** 4. 가졌던 카드, 택틱, 정돈 칸이 줄지 않는다. 정돈에 끼워 둔 카드도 여전히 가진 카드다 */
    @Test
    fun cardsTacticsAndTidySlotsAreKept() = check(cardsTacticsAndTidySlotsAreKept(cases, now))

    private fun cardsTacticsAndTidySlotsAreKept(cases: List<Case>, now: Worlds): List<Pair<Case, String>> =
        cases.flatMap { case ->
            case.before.cards.map { it.card.id }.filterNot(case.after::owns).map { case to "카드가 사라짐 $it" } +
                case.before.tactics.filter { it !in case.after.tactics }.map { case to "택틱이 사라짐 $it" } +
                listOfNotNull((case to "정돈 칸 ${case.before.tidySlots} → ${case.after.tidySlots}").takeIf { case.after.tidySlots < case.before.tidySlots }) +
                case.save.loadout.filterNot(case.after::owns).map { case to "끼워 둔 카드가 사라짐 $it" }
        }

    /** 5. 들어갈 수 있는 모든 판이, 그때 가진 카드로 모범 풀이를 둘 수 있다 */
    @Test
    fun everyReachableStageCanPlayItsSolution() = check(everyReachableStageCanPlayItsSolution(cases, now))

    private fun everyReachableStageCanPlayItsSolution(cases: List<Case>, now: Worlds): List<Pair<Case, String>> =
        cases.flatMap { case ->
            val cardNames = now.cards.filter { it.playable }.map { it.name }.toSet()
            now.stages.filter { case.after.statusOf(it.id) != StageStatus.LOCKED }.flatMap { stage ->
                val hand = case.after.handFor(stage).map { it.card.name }.toSet()
                val used = stage.solution.flatMap { NAME.findAll(it).map { m -> m.value } }.filter { it in cardNames }.toSet()
                (used - hand).map { case to "${stage.id} 의 모범 풀이가 쓰는 카드가 손에 없음: $it" }
            }
        }

    /** 6. 예전 증명이 "다시 확인하지 못했다"로 바뀌지 않는다 */
    @Test
    fun oldProofsAreNotMarkedStale() = check(oldProofsAreNotMarkedStale(cases, now))

    private fun oldProofsAreNotMarkedStale(cases: List<Case>, now: Worlds): List<Pair<Case, String>> =
        cases.flatMap { case ->
            val stages = now.stages.associateBy { it.id }
            case.save.records.filter { r -> stages[r.stageId]?.let { !now.isCurrent(it, r.contentVersion, r.script) } == true }
                .map { case to "증명을 다시 확인해야 함 ${it.stageId}" }
        }

    /** 7. 풀던 판에 여전히 들어갈 수 있다 */
    @Test
    fun draftsCanStillBeResumed() = check(draftsCanStillBeResumed(cases, now))

    private fun draftsCanStillBeResumed(cases: List<Case>, now: Worlds): List<Pair<Case, String>> =
        cases.flatMap { case ->
            case.save.drafts.filter { case.after.statusOf(it.stageId) == StageStatus.LOCKED }.map { case to "풀던 판에 들어갈 수 없음 ${it.stageId}" }
        }

    /** 이 검사가 정말로 잡는지: 판을 빼거나, 보상 카드를 빼거나, 여는 조건을 더하거나, 문제를 바꾼 콘텐츠에서는 걸린다 */
    @Test
    fun aHarmfulUpdateIsCaught() {
        fun found(changed: Worlds, check: (List<Case>, Worlds) -> List<Pair<Case, String>>) =
            check(casesFor(changed), changed).map { (case, what) -> "${case.where}: $what" }

        // 덧셈 5(add_comm 을 주는 판)의 보상을 뺀다: 가졌던 카드가 사라지고, 그 카드를 쓰는 뒤 판의 모범 풀이를 둘 수 없다.
        val comm = "MyNat.add_comm"
        val giver = now.stages.first { comm in it.reward.cards }
        val noReward = now.copy(stages = now.stages.map { if (it.id == giver.id) it.copy(reward = it.reward.copy(cards = it.reward.cards - comm)) else it })
        assertTrue(found(noReward, ::cardsTacticsAndTidySlotsAreKept).any { it.endsWith("카드가 사라짐 $comm") })
        assertTrue(found(noReward, ::everyReachableStageCanPlayItsSolution).any { it.endsWith("손에 없음: add_comm") })

        // 곱셈 월드를 여는 조건에 아직 아무도 깨지 못한 판을 더한다: 열려 있던 월드가 닫힌다.
        val gated = now.copy(worlds = now.worlds.map { if (it.id == "mul") it.copy(requires = it.requires + "integer.c2") else it })
        assertTrue(found(gated, ::openWorldsStayOpen).any { it.startsWith("1.1/pow-12: 월드가 닫힘 mul") })

        // 판의 문제를 바꾼다: 예전 증명을 다시 확인해야 한다.
        val reworded = now.copy(stages = now.stages.map { if (it.id == "add.1") it.copy(statement = it.statement + " ") else it })
        assertTrue(found(reworded, ::oldProofsAreNotMarkedStale).any { it.endsWith("증명을 다시 확인해야 함 add.1") })

        // 풀던 판 앞에 새 판을 끼우는 것은 괜찮다: 풀던 판은 열린 채로 남는다(끝낸 판 수가 줄어 보일 뿐이다).
        val draft = "add.5"
        val extra = now.stages.first { it.id == "add.4" }.copy(id = "add.extra", reward = now.stages.first { it.id == "add.4" }.reward.copy(cards = emptyList()))
        val inserted = now.copy(
            worlds = now.worlds.map { w -> if (w.id != "add") w else w.copy(stages = w.stages.flatMap { if (it == draft) listOf(extra.id, it) else listOf(it) }) },
            stages = now.stages.flatMap { if (it.id == draft) listOf(extra, it) else listOf(it) },
        )
        assertTrue(found(inserted, ::draftsCanStillBeResumed).none { it.endsWith("풀던 판에 들어갈 수 없음 $draft") })
        // 풀던 판이 있는 월드를 닫으면 걸린다: 덧셈 월드를 여는 조건에 아직 깨지 못한 판을 더한다.
        val closed = now.copy(worlds = now.worlds.map { if (it.id == "add") it.copy(requires = it.requires + "integer.c2") else it })
        assertTrue(found(closed, ::draftsCanStillBeResumed).any { it.endsWith("풀던 판에 들어갈 수 없음 $draft") })
    }

    /**
     * 판을 끼워도 길이 막히지 않는다: 본줄기의 어디에 새 판이 끼든, 그때 들어갈 수 있던 판에는 지금도 들어갈 수 있다.
     * 진행은 "가장 멀리 깬 판의 다음까지"로 정해지고(`Progress.compute`), 풀던 판은 따로 열어 둔다.
     * 하나만 다르다: 다음에 풀 차례였고 아직 손대지 않은 판의 바로 앞에 새 판이 끼면, 새 판이 그 차례를 받는다.
     */
    @Test
    fun anInsertedStageNeverLocksWhatWasOpen() {
        for (case in cases) {
            val wasOpen = case.old.stages.filter { case.before.statusOf(it.id) != StageStatus.LOCKED }.map { it.id }
            val untouched = wasOpen.filter { it !in case.before.cleared && case.save.drafts.none { d -> d.stageId == it } }
            for (world in now.worlds) for (at in 0 until world.stages.count { id -> now.stages.first { it.id == id }.kind != org.comseung.mylean.core.model.StageKind.CHALLENGE }) {
                val model = now.stages.first { it.id == world.stages.first() }
                val extra = model.copy(id = "${world.id}.inserted", given = model.given.copy(cards = emptyList(), tactics = emptyList()), reward = model.reward.copy(cards = emptyList(), tidySlots = 0, worlds = emptyList()))
                val grown = now.copy(
                    worlds = now.worlds.map { w -> if (w.id != world.id) w else w.copy(stages = w.stages.take(at) + extra.id + w.stages.drop(at)) },
                    stages = now.stages + extra,
                )
                val after = Progress.compute(grown, case.save.records, drafts = case.save.drafts.map { it.stageId })
                val locked = wasOpen.filter { after.statusOf(it) == StageStatus.LOCKED }
                val next = locked.filter { it == world.stages[at] && it in untouched }
                assertTrue("${case.where}: ${world.id} 의 $at 번째에 판을 끼우면 잠기는 판 ${locked - next.toSet()}", locked.size == next.size)
                if (next.isNotEmpty()) assertEquals(StageStatus.OPEN, after.statusOf(extra.id))
            }
        }
    }

    /**
     * 에뮬레이터에서 덮어 깔아 볼 때 쓰는 세이브 파일을 쓴다(`tools/windows/upgrade-check.sh`).
     * `-Pgarden.saves.out=<폴더>` 를 줬을 때만 `<버전>/<이름>.sql` 을 만든다. 주지 않으면 아무것도 쓰지 않는다.
     */
    @Test
    fun writeTheSavesWhenAsked() {
        val out = System.getProperty("garden.saves.out")?.takeIf { it.isNotBlank() } ?: return
        for (case in cases) {
            val file = File(out, "${case.where}.sql")
            file.parentFile.mkdirs()
            file.writeText(case.save.toSql())
        }
    }

    private companion object {
        val NAME = Regex("[\\p{L}_][\\p{L}\\p{N}_']*")

        /**
         * 받아들이기로 한 예외. "<버전>/<세이브>: <걸린 것>" 을 그대로 적고, 옆에 까닭과 정한 날을 적는다.
         *
         * `pow-12` 의 5번: 1.4 에서 거듭제곱 13·14(`pow.10`, `pow.11`)를 곱셈 월드로 옮겼다. 거듭제곱을 12번까지만 깬 사람은
         * 다음 판 `pow.12` 의 모범 풀이가 쓰는 `mul_left_comm` 을 아직 받지 못했다(그 카드를 주는 `pow.10` 이 곱셈 월드의 새 판이 되었다).
         * 그 카드 없이도 `mul_assoc` 와 `mul_comm` 으로 두 수 더 두면 풀리고, 힌트가 어디서 받는 카드인지 알려 준다.
         * 따로 처리하지 않기로 했다(2026-11-28, `docs/ROADMAP-HISTORY.md` 의 1.4).
         */
        val ACCEPTED: Set<String> = setOf(
            "1.1/pow-12: pow.12 의 모범 풀이가 쓰는 카드가 손에 없음: mul_left_comm",
            "1.3/pow-12: pow.12 의 모범 풀이가 쓰는 카드가 손에 없음: mul_left_comm",
        )
    }
}
