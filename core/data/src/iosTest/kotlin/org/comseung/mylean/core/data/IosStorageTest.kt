package org.comseung.mylean.core.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.coroutines.runBlocking
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.StageRecord
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.posix.getenv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** iOS 시뮬레이터에서 Room 저장소와 콘텐츠 읽기를 본다. 안드로이드의 `RoomProgressStoreTest` 와 같은 약속이다. */
@OptIn(ExperimentalForeignApi::class)
class IosStorageTest {

    @Test
    fun aDraftComesBackWithItsLinesInOrder() = runBlocking {
        val db = GardenDatabase.inMemory()
        val store = RoomProgressStore(db)
        val draft = Draft("seed.4", listOf("rw [add_zero]", "rw [\"quoted\"]", "rfl"), hintUsed = true, updatedAt = 7)
        store.saveDraft(draft)
        assertEquals(draft, store.draft("seed.4"))
        store.saveDraft(draft.copy(lines = listOf("rfl"), updatedAt = 9))
        assertEquals(listOf("rfl"), store.draft("seed.4")?.lines)
        assertEquals(1, store.drafts().size)
        store.clearDraft("seed.4")
        assertNull(store.draft("seed.4"))
        db.close()
    }

    @Test
    fun aSecondClearKeepsTheBestOfBoth() = runBlocking {
        val db = GardenDatabase.inMemory()
        val store = RoomProgressStore(db)
        store.recordClear(StageRecord("seed.1", moves = 5, hintUsed = true, script = listOf("a", "b"), contentVersion = "v1", clearedAt = 10))
        val merged = store.recordClear(StageRecord("seed.1", moves = 1, hintUsed = false, script = listOf("rfl"), contentVersion = "v1", clearedAt = 20))
        assertEquals(false, merged.hintUsed)
        assertEquals(1, merged.moves)
        assertEquals(listOf("rfl"), merged.script)
        assertEquals(10, merged.clearedAt)
        assertEquals(listOf(merged), store.records())
        db.close()
    }

    /** 파일에 쓴 기록은 닫았다 다시 열어도 남는다(앱을 다시 켠 것과 같다). 장착 목록은 통째로 바뀐다. */
    @Test
    fun recordsSurviveReopeningTheFile() = runBlocking {
        val path = NSTemporaryDirectory() + "garden-storage-test.db"
        for (suffix in listOf("", "-wal", "-shm")) NSFileManager.defaultManager.removeItemAtPath(path + suffix, null)
        var db = GardenDatabase.create(path)
        var store = RoomProgressStore(db)
        store.recordClear(StageRecord("seed.1", moves = 2, hintUsed = false, script = listOf("rfl"), contentVersion = "v", clearedAt = 5))
        store.putSetting("inputMode", "cards")
        store.setLoadout(listOf("a", "b", "c"))
        store.setLoadout(listOf("c", "a"))
        db.close()
        db = GardenDatabase.create(path)
        store = RoomProgressStore(db)
        assertEquals(listOf("seed.1"), store.records().map { it.stageId })
        assertEquals("cards", store.setting("inputMode"))
        assertEquals(listOf("c", "a"), store.loadout())
        store.putSetting("inputMode", null)
        assertNull(store.setting("inputMode"))
        db.close()
    }

    /** `worlds.json` 과 번역을 폴더에서 읽는다. 번역이 있는 언어는 문구가 바뀌고, 판의 수와 id 는 그대로다. */
    @Test
    fun worldsLoadWithAndWithoutATranslation() = runBlocking {
        val dir = getenv("GARDEN_CONTENT")?.toKString() ?: error("GARDEN_CONTENT 가 설정되지 않음(build.gradle.kts 참고)")
        val korean = WorldsRepository(dir).load("ko") ?: error("worlds.json 이 없음: $dir")
        val english = WorldsRepository(dir).load("en")!!
        assertTrue(korean.stages.size > 500, "판 수 ${korean.stages.size}")
        assertEquals(korean.stages.map { it.id }, english.stages.map { it.id })
        assertNotEquals(korean.worlds.map { it.name }, english.worlds.map { it.name })
        assertNull(WorldsRepository(dir + "/none").load("ko"))
    }
}
