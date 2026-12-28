package org.comseung.mylean.core.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.progress.CardFaceCodec
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.progress.StringListCodec

/**
 * 진행 기록을 Room 에 둔다. 규칙(기록 합치기, 인벤토리 계산)은 모두 :core:model 에 있고,
 * 여기서는 테이블의 줄과 모델을 서로 옮기기만 한다.
 */
class RoomProgressStore(private val db: GardenDatabase) : ProgressStore {

    /** 읽고 합쳐서 쓰는 동안 다른 기록이 끼어들지 않게 한다. 쓰는 곳은 이 앱 프로세스 하나뿐이다. */
    private val recordLock = Mutex()

    override suspend fun records(): List<StageRecord> = db.stageRecords().all().map { it.toModel() }

    override suspend fun recordClear(run: StageRecord): StageRecord = recordLock.withLock {
        val dao = db.stageRecords()
        val merged = dao.get(run.stageId)?.toModel()?.mergedWith(run) ?: run
        dao.put(merged.toEntity())
        merged
    }

    override suspend fun draft(stageId: StageId): Draft? = db.drafts().get(stageId)?.toModel()

    override suspend fun drafts(): List<Draft> = db.drafts().all().map { it.toModel() }

    override suspend fun saveDraft(draft: Draft) =
        db.drafts().put(DraftEntity(draft.stageId, StringListCodec.encode(draft.lines), draft.hintUsed, draft.updatedAt))

    override suspend fun clearDraft(stageId: StageId) = db.drafts().delete(stageId)

    override suspend fun customTheorems(): List<CustomTheorem> = db.customTheorems().all().map { it.toModel() }

    override suspend fun saveCustomTheorem(theorem: CustomTheorem): CustomTheorem {
        val entity = CustomTheoremEntity(
            id = theorem.id,
            name = theorem.name,
            leanName = theorem.leanName,
            statement = theorem.statement,
            script = StringListCodec.encode(theorem.script),
            status = theorem.status.name,
            createdAt = theorem.createdAt,
            card = CardFaceCodec.encode(theorem.card),
            uses = StringListCodec.encode(theorem.uses),
            provedAt = theorem.provedAt,
        )
        return if (theorem.id == 0L) {
            theorem.copy(id = db.customTheorems().insert(entity))
        } else {
            db.customTheorems().put(entity)
            theorem
        }
    }

    override suspend fun deleteCustomTheorem(id: Long) = db.customTheorems().delete(id)

    override suspend fun loadout(): List<CardId> = db.loadout().all().map { it.cardId }

    override suspend fun setLoadout(cards: List<CardId>) =
        db.loadout().replace(cards.mapIndexed { slot, card -> LoadoutEntity(slot, card) })

    override suspend fun setting(name: String): String? = db.settings().get(name)

    override suspend fun putSetting(name: String, value: String?) {
        if (value == null) db.settings().delete(name) else db.settings().put(SettingEntity(name, value))
    }
}

private fun StageRecordEntity.toModel() = StageRecord(
    stageId = stageId,
    moves = moves,
    hintUsed = hintUsed,
    script = StringListCodec.decode(script),
    contentVersion = contentVersion,
    clearedAt = clearedAt,
)

private fun StageRecord.toEntity() = StageRecordEntity(
    stageId = stageId,
    stars = if (hintUsed) 0 else 1,
    moves = moves,
    hintUsed = hintUsed,
    script = StringListCodec.encode(script),
    contentVersion = contentVersion,
    clearedAt = clearedAt,
)

private fun DraftEntity.toModel() = Draft(stageId, StringListCodec.decode(lines), hintUsed, updatedAt)

private fun CustomTheoremEntity.toModel() = CustomTheorem(
    id = id,
    name = name,
    leanName = leanName,
    statement = statement,
    script = StringListCodec.decode(script),
    // 모르는 값(나중 버전이 쓴 것)은 손패에 나오지 않는 쪽으로 읽는다.
    status = CustomStatus.entries.firstOrNull { it.name == status } ?: CustomStatus.CONJECTURE,
    createdAt = createdAt,
    // 버전 2 에서 올라온 줄은 카드 칸이 비어 있다. 그때는 식만으로 만든 기본 모습을 쓴다.
    card = CardFaceCodec.decode(card) ?: CardFace(statement),
    uses = StringListCodec.decode(uses),
    provedAt = provedAt,
)
