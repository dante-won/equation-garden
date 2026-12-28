package org.comseung.mylean.engine.fake

internal actual fun readRecording(path: String): String? =
    ScriptedEngine::class.java.getResourceAsStream("/$path")?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
