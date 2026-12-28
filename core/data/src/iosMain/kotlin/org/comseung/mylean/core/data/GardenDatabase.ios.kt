package org.comseung.mylean.core.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * [path] 는 데이터베이스 파일의 전체 경로다. 앱은 Application Support 아래의 `garden.db` 를 쓴다([defaultPath]).
 * iOS 판은 버전 3 에서 시작하므로 옛 버전에서 옮겨 올 것이 없다.
 */
fun GardenDatabase.Companion.create(path: String = defaultPath()): GardenDatabase =
    Room.databaseBuilder<GardenDatabase>(name = path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/** 테스트용: 메모리에만 두는 데이터베이스. */
fun GardenDatabase.Companion.inMemory(): GardenDatabase =
    Room.inMemoryDatabaseBuilder<GardenDatabase>()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/** 앱의 Application Support 폴더(없으면 만든다) 아래의 `garden.db`. 이 폴더는 iCloud 백업에 들어간다. */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
fun GardenDatabase.Companion.defaultPath(): String {
    val dir = platform.Foundation.NSFileManager.defaultManager.URLForDirectory(
        directory = platform.Foundation.NSApplicationSupportDirectory,
        inDomain = platform.Foundation.NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    ) ?: error("Application Support 폴더를 찾지 못함")
    return dir.path + "/" + FILE
}
