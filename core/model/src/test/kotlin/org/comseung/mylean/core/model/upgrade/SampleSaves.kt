package org.comseung.mylean.core.model.upgrade

import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.progress.StringListCodec
import org.comseung.mylean.core.model.stageVersion

/** 폰에 저장돼 있을 진행 기록 한 벌: 깬 판, 풀던 판, 정돈에 끼운 카드. */
class SampleSave(
    val name: String,
    /** 이 세이브로 보려는 것. */
    val about: String,
    val records: List<StageRecord>,
    val drafts: List<Draft> = emptyList(),
    /** 정돈 칸에 끼운 카드, 칸 순서대로. */
    val loadout: List<CardId> = emptyList(),
) {
    /**
     * 에뮬레이터의 앱 데이터베이스에 넣을 SQL. 표와 열은 Room 버전 2의 것이다(`core/data` 의 GardenDatabase).
     * 설정 표는 건드리지 않는다(게임 소개를 봤는지 같은 것은 `tools/windows/seed.py` 처럼 따로 넣는다).
     */
    fun toSql(): String = buildString {
        fun q(text: String) = "'" + text.replace("'", "''") + "'"
        appendLine("DELETE FROM stage_record;")
        appendLine("DELETE FROM draft;")
        appendLine("DELETE FROM loadout;")
        for (r in records) {
            appendLine(
                "INSERT OR REPLACE INTO stage_record(stageId,stars,moves,hintUsed,script,contentVersion,clearedAt) VALUES(" +
                    "${q(r.stageId)},${if (r.hintUsed) 0 else 1},${r.moves},${if (r.hintUsed) 1 else 0}," +
                    "${q(StringListCodec.encode(r.script))},${q(r.contentVersion)},${r.clearedAt});",
            )
        }
        for (d in drafts) {
            appendLine(
                "INSERT OR REPLACE INTO draft(stageId,lines,hintUsed,updatedAt) VALUES(" +
                    "${q(d.stageId)},${q(StringListCodec.encode(d.lines))},${if (d.hintUsed) 1 else 0},${d.updatedAt});",
            )
        }
        loadout.forEachIndexed { slot, card -> appendLine("INSERT OR REPLACE INTO loadout(slot,cardId) VALUES($slot,${q(card)});") }
    }
}

/**
 * 출시한 버전의 콘텐츠([old])로 만든 본보기 세이브. 그 버전의 앱으로 그만큼 풀었을 때 폰에 남는 것과 같게 만든다:
 * 증명은 모범 풀이이고, 기록의 버전은 그 콘텐츠에서의 판 버전이다.
 */
object SampleSaves {

    fun all(old: Worlds): List<SampleSave> {
        val stages = old.stages.associateBy { it.id }
        fun world(id: String): List<Stage> = old.worlds.first { it.id == id }.stages.map(stages::getValue)
        fun main(id: String): List<Stage> = world(id).filter { it.kind != StageKind.CHALLENGE }
        fun records(cleared: List<Stage>, hintUsed: Boolean = false) = cleared.mapIndexed { i, stage ->
            StageRecord(
                stageId = stage.id,
                moves = stage.solution.size,
                hintUsed = hintUsed,
                script = stage.solution,
                contentVersion = old.stageVersion(stage),
                clearedAt = CLEARED_AT + i * 1000L,
            )
        }
        val everything = old.worlds.flatMap { world(it.id) }

        val addMidway = main("intro") + main("seed") + main("add").take(4)
        val resumed = main("add")[4]
        val addBoss = main("intro") + main("seed") + main("add")
        val slots = Progress.compute(old, records(addBoss))
        val pow12 = main("intro") + main("seed") + main("add") + main("mul") + main("pow").take(12)

        return listOf(
            SampleSave("intro-only", "입문만 끝냄. 처음 사용자에 가까운 상태", records(main("intro"))),
            SampleSave(
                "add-midway", "덧셈 도중이고 풀던 판이 있음. 풀던 판(둔 수 목록)이 되살아나는지",
                records(addMidway),
                drafts = listOf(Draft(resumed.id, resumed.solution.take(1), hintUsed = false, updatedAt = CLEARED_AT + 999_000L)),
            ),
            SampleSave(
                "add-boss", "덧셈 보스까지. 정돈 칸과 끼워 둔 카드가 남는지",
                records(addBoss),
                // 등식 카드를 얻은 순서대로 칸 수만큼 끼운다.
                loadout = slots.cards.filter { it.card.playable && '=' in it.card.statement }.take(slots.tidySlots).map { it.card.id },
            ),
            SampleSave("pow-12", "거듭제곱 12번까지. 판을 다른 월드로 옮길 때 걸리는 경우", records(pow12)),
            SampleSave("all-stars", "모두 깸, 별 모두. 끝낸 월드에 새 판이 생겼을 때의 모습", records(everything)),
            SampleSave("all-hints", "모두 깸, 힌트로만. 별이 잘못 생기거나 사라지지 않는지", records(everything, hintUsed = true)),
        )
    }

    private const val CLEARED_AT = 1_700_000_000_000L
}
