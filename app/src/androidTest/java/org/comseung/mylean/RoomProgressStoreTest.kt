package org.comseung.mylean

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.data.GardenDatabase
import org.comseung.mylean.core.data.create
import org.comseung.mylean.core.data.inMemory
import org.comseung.mylean.core.data.RoomProgressStore
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardSlots
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.SettingKeys
import org.comseung.mylean.core.model.progress.StageRecord
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Room 저장소가 메모리 저장소(순수 테스트가 쓰는 것)와 같은 약속을 지키는지 본다. */
@RunWith(AndroidJUnit4::class)
class RoomProgressStoreTest {

    private lateinit var db: GardenDatabase
    private lateinit var store: RoomProgressStore

    @Before
    fun open() {
        db = GardenDatabase.inMemory(InstrumentationRegistry.getInstrumentation().targetContext)
        store = RoomProgressStore(db)
    }

    @After
    fun close() {
        db.close()
    }

    @Test
    fun aDraftComesBackWithItsLinesInOrder() = runBlocking {
        val draft = Draft("seed.4", listOf("rw [add_zero]", "rw [\"quoted\"]", "rfl"), hintUsed = true, updatedAt = 7)
        store.saveDraft(draft)
        assertEquals(draft, store.draft("seed.4"))
        store.saveDraft(draft.copy(lines = listOf("rfl"), updatedAt = 9))
        assertEquals(listOf("rfl"), store.draft("seed.4")?.lines)
        assertEquals(1, store.drafts().size)
        store.clearDraft("seed.4")
        assertNull(store.draft("seed.4"))
    }

    @Test
    fun aSecondClearKeepsTheBestOfBoth() = runBlocking {
        store.recordClear(StageRecord("seed.1", moves = 5, hintUsed = true, script = listOf("a", "b"), contentVersion = "v1", clearedAt = 10))
        val merged = store.recordClear(StageRecord("seed.1", moves = 1, hintUsed = false, script = listOf("rfl"), contentVersion = "v1", clearedAt = 20))
        assertEquals(false, merged.hintUsed)
        assertEquals(1, merged.moves)
        assertEquals(listOf("rfl"), merged.script)
        assertEquals(10, merged.clearedAt)
        assertEquals(listOf(merged), store.records())
    }

    /**
     * 버전 2(1.5 까지)의 파일을 버전 3(온실)으로 연다. 클리어 기록은 그대로이고,
     * 내 정리의 새 칸(카드의 모습, 증명에 쓴 카드, 증명한 때)은 기본값으로 채워진다.
     */
    @Test
    fun aVersion2FileOpensAsVersion3WithItsRecords() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val schema = JSONObject(
            InstrumentationRegistry.getInstrumentation().context.assets
                .open("org.comseung.mylean.core.data.GardenDatabase/2.json").bufferedReader().use { it.readText() },
        ).getJSONObject("database")
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { old ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices")
                for (j in 0 until (indices?.length() ?: 0)) {
                    old.execSQL(indices!!.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            old.execSQL("INSERT INTO stage_record (stageId, stars, moves, hintUsed, script, contentVersion, clearedAt) VALUES ('seed.1', 1, 2, 0, '[\"rfl\"]', 'v', 5)")
            old.execSQL(
                "INSERT INTO custom_theorem (name, leanName, statement, script, status, createdAt) " +
                    "VALUES ('old', 'Garden.Custom.old', 'a + 0 = a', '[\"rfl\"]', 'PROVED', 3)",
            )
            old.version = 2
        }
        val migrated = GardenDatabase.create(context, name)
        try {
            val moved = RoomProgressStore(migrated)
            assertEquals(listOf("seed.1"), moved.records().map { it.stageId })
            val theorem = moved.customTheorems().single()
            assertEquals("Garden.Custom.old", theorem.leanName)
            assertEquals(CardFace("a + 0 = a"), theorem.card)
            assertTrue(theorem.uses.isEmpty())
            assertEquals(0L, theorem.provedAt)
            // 새 칸에 적고 다시 읽는다.
            val face = CardFace("a + 0 = a", rewritable = true, op = "add", slots = CardSlots(nums = listOf("a")))
            moved.saveCustomTheorem(theorem.copy(card = face, uses = listOf("MyNat.add_zero"), provedAt = 9))
            assertEquals(theorem.copy(card = face, uses = listOf("MyNat.add_zero"), provedAt = 9), moved.customTheorems().single())
        } finally {
            migrated.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun customTheoremsLoadoutAndSettingsRoundTrip() = runBlocking {
        val saved = store.saveCustomTheorem(
            CustomTheorem(0, "내 정리", "my_thm", "a + 0 = a", listOf("rw [add_zero]", "rfl"), CustomStatus.PROVED, createdAt = 3, uses = listOf("MyNat.add_zero"), provedAt = 4),
        )
        assertTrue(saved.id > 0)
        assertEquals(listOf(saved), store.customTheorems())
        store.saveCustomTheorem(saved.copy(status = CustomStatus.RECHECK_FAILED))
        assertEquals(CustomStatus.RECHECK_FAILED, store.customTheorems().single().status)
        store.deleteCustomTheorem(saved.id)
        assertTrue(store.customTheorems().isEmpty())

        store.setLoadout(listOf("add_comm", "add_assoc", "mul_comm"))
        store.setLoadout(listOf("mul_comm", "add_comm"))
        assertEquals(listOf("mul_comm", "add_comm"), store.loadout())

        store.putSetting(SettingKeys.PINNED_CARDS, "[\"add_comm\"]")
        assertEquals("[\"add_comm\"]", store.setting(SettingKeys.PINNED_CARDS))
        store.putSetting(SettingKeys.PINNED_CARDS, null)
        assertNull(store.setting(SettingKeys.PINNED_CARDS))
    }
}
