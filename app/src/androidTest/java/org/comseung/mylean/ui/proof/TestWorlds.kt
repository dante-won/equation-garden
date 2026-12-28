package org.comseung.mylean.ui.proof

import androidx.test.platform.app.InstrumentationRegistry
import org.comseung.mylean.core.data.WorldsRepository
import org.comseung.mylean.core.model.Worlds

/** 앱에 들어 있는 실제 worlds.json(에셋)을 읽는다. */
fun loadTestWorlds(): Worlds =
    InstrumentationRegistry.getInstrumentation().targetContext.assets
        .open(WorldsRepository.ASSET).bufferedReader(Charsets.UTF_8).use { Worlds.decode(it.readText()) }
