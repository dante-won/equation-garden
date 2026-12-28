package org.comseung.mylean.core.data

import android.content.Context
import androidx.room.Room

/** [name] 은 파일 이름이다. 테스트가 옛 버전의 파일을 만들어 두고 여는 데에만 다른 이름을 쓴다. */
fun GardenDatabase.Companion.create(context: Context, name: String = FILE): GardenDatabase =
    Room.databaseBuilder(context.applicationContext, GardenDatabase::class.java, name)
        // 버전 1 에는 아무도 쓰지 않던 settings 테이블뿐이었다. 옮길 것이 없으니 지우고 새로 만든다.
        // 버전 2 부터는 플레이어의 기록이 들어 있으므로, 다음에 바꿀 때는 Migration 을 써야 한다.
        .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1)
        .build()

/** 테스트용: 메모리에만 두는 데이터베이스. */
fun GardenDatabase.Companion.inMemory(context: Context): GardenDatabase =
    Room.inMemoryDatabaseBuilder(context.applicationContext, GardenDatabase::class.java).build()
