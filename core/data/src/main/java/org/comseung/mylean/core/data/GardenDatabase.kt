package org.comseung.mylean.core.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/*
 * 진행 기록을 두는 Room 데이터베이스. 테이블은 다섯 개다(아키텍처 설계의 "진행 기록"):
 * stage_record, draft, custom_theorem, loadout, settings.
 *
 * 인벤토리, 해금된 택틱, 「정돈」 슬롯 수, 열린 월드는 여기에 없다.
 * stage_record 와 custom_theorem 에서 매번 계산한다(:core:model 의 Progress).
 * 문자열 목록(증명 스크립트, 풀던 수)은 JSON 배열 한 칸으로 둔다(StringListCodec).
 */

/** 클리어한 스테이지의 최고 기록. 줄이 있으면 클리어한 것이다. 잠김·열림은 저장하지 않고 계산한다. */
@Entity(tableName = "stage_record")
data class StageRecordEntity(
    @PrimaryKey val stageId: String,
    /**
     * 더는 읽지 않는다. 별은 [hintUsed] 에서 계산한다(:core:model 의 Progress.starred).
     * 수로 별을 주던 때의 열이고(1~3), 표를 바꾸지 않으려고 남겨 두었다. 새로 적을 때는 힌트 없이 깼으면 1, 아니면 0.
     */
    val stars: Int,
    /** 가장 적게 둔 수. */
    val moves: Int,
    /** 힌트 없이 깬 적이 한 번도 없는지. */
    val hintUsed: Boolean,
    /** 최고 기록 증명. 택틱 문자열의 JSON 배열. */
    val script: String,
    val contentVersion: String,
    val clearedAt: Long,
)

/** 풀던 스테이지의 지금까지 둔 수(이어하기용). 스테이지마다 하나. */
@Entity(tableName = "draft")
data class DraftEntity(
    @PrimaryKey val stageId: String,
    /** 적용한 택틱 문자열의 JSON 배열. */
    val lines: String,
    val hintUsed: Boolean,
    val updatedAt: Long,
)

/**
 * 온실에서 만든 정리. 버전 2 까지는 화면이 없어 비어 있던 표이고, 버전 3(앱 1.6)에서 뒤의 세 열을 더했다.
 */
@Entity(tableName = "custom_theorem", indices = [Index(value = ["leanName"], unique = true)])
data class CustomTheoremEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val leanName: String,
    val statement: String,
    /** 증명 스크립트. 택틱 문자열의 JSON 배열. */
    val script: String,
    /** CustomStatus 의 이름: CONJECTURE, PROVED, RECHECK_FAILED. */
    val status: String,
    val createdAt: Long,
    /** 카드의 모습(CardFace 의 JSON). 비어 있으면 식만으로 만든 기본 모습을 쓴다. */
    @ColumnInfo(defaultValue = "") val card: String = "",
    /** 증명에 쓴 카드 id 의 JSON 배열. */
    @ColumnInfo(defaultValue = "[]") val uses: String = "[]",
    /** 증명된 때. 추측이면 0. */
    @ColumnInfo(defaultValue = "0") val provedAt: Long = 0,
)

/** 「정돈」 장착 슬롯 하나. 화면은 10단계에서 붙인다. */
@Entity(tableName = "loadout")
data class LoadoutEntity(
    @PrimaryKey val slot: Int,
    val cardId: String,
)

/** 설정 한 줄. 입력 모드, 기호 키보드, 서랍에 고정한 카드 같은 값을 이름으로 찾는다. */
@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val name: String,
    val value: String,
)

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE name = :name")
    suspend fun get(name: String): String?

    @Query("SELECT * FROM settings")
    fun observeAll(): Flow<List<SettingEntity>>

    @Upsert
    suspend fun put(setting: SettingEntity)

    @Query("DELETE FROM settings WHERE name = :name")
    suspend fun delete(name: String)
}

@Dao
interface StageRecordDao {
    @Query("SELECT * FROM stage_record ORDER BY clearedAt, stageId")
    suspend fun all(): List<StageRecordEntity>

    @Query("SELECT * FROM stage_record WHERE stageId = :stageId")
    suspend fun get(stageId: String): StageRecordEntity?

    @Upsert
    suspend fun put(record: StageRecordEntity)
}

@Dao
interface DraftDao {
    @Query("SELECT * FROM draft WHERE stageId = :stageId")
    suspend fun get(stageId: String): DraftEntity?

    @Query("SELECT * FROM draft ORDER BY updatedAt DESC")
    suspend fun all(): List<DraftEntity>

    @Upsert
    suspend fun put(draft: DraftEntity)

    @Query("DELETE FROM draft WHERE stageId = :stageId")
    suspend fun delete(stageId: String)
}

@Dao
interface CustomTheoremDao {
    /** 만든 순서대로. 앱을 켤 때 이 순서로 Lean 에 다시 등록한다. */
    @Query("SELECT * FROM custom_theorem ORDER BY createdAt, id")
    suspend fun all(): List<CustomTheoremEntity>

    /** 새 줄의 id 를 돌려준다. */
    @Insert
    suspend fun insert(theorem: CustomTheoremEntity): Long

    @Upsert
    suspend fun put(theorem: CustomTheoremEntity)

    @Query("DELETE FROM custom_theorem WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
abstract class LoadoutDao {
    @Query("SELECT * FROM loadout ORDER BY slot")
    abstract suspend fun all(): List<LoadoutEntity>

    @Query("DELETE FROM loadout")
    abstract suspend fun clear()

    @Insert
    abstract suspend fun insert(slots: List<LoadoutEntity>)

    /** 장착 목록을 통째로 바꾼다. */
    @Transaction
    open suspend fun replace(slots: List<LoadoutEntity>) {
        clear()
        insert(slots)
    }
}

@Database(
    entities = [
        StageRecordEntity::class,
        DraftEntity::class,
        CustomTheoremEntity::class,
        LoadoutEntity::class,
        SettingEntity::class,
    ],
    version = 3,
    exportSchema = true,
    // 2 → 3: custom_theorem 에 열 셋(card, uses, provedAt)을 더한다. 기본값이 있는 열을 더하기만 해서 Room 이 만들어 준다.
    autoMigrations = [AutoMigration(from = 2, to = 3)],
)
@ConstructedBy(GardenDatabaseConstructor::class)
abstract class GardenDatabase : RoomDatabase() {

    abstract fun settings(): SettingsDao
    abstract fun stageRecords(): StageRecordDao
    abstract fun drafts(): DraftDao
    abstract fun customTheorems(): CustomTheoremDao
    abstract fun loadout(): LoadoutDao

    /** 여는 함수(`create`, `inMemory`)는 플랫폼마다 있다: `GardenDatabase.android.kt`, `GardenDatabase.ios.kt`. */
    companion object {
        const val FILE = "garden.db"
    }
}

/** Room 이 만들어 채운다(KMP 에서 데이터베이스 구현을 찾는 길). */
@Suppress("NO_ACTUAL_FOR_EXPECT", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING", "KotlinNoActualForExpect")
expect object GardenDatabaseConstructor : RoomDatabaseConstructor<GardenDatabase> {
    override fun initialize(): GardenDatabase
}
