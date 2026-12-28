package org.comseung.mylean.engine.api

import java.io.File

/** golden 파일 하나: 서버의 시작 줄, 그리고 요청과 응답이 번갈아 나온다. */
class GoldenSession(val name: String, val event: String, val exchanges: List<Pair<String, String>>) {

    companion object {
        private val root = File(System.getProperty("garden.golden") ?: error("garden.golden 이 설정되지 않음"))

        fun all(): List<GoldenSession> =
            root.walkTopDown().filter { it.isFile && it.extension == "jsonl" }.sortedBy { it.path }
                .map { read(it) }.toList()

        fun named(name: String): GoldenSession = all().first { it.name == name }

        private fun read(file: File): GoldenSession {
            val lines = file.readLines().filter { it.isNotBlank() }
            check(lines.size % 2 == 1) { "${file.name}: 시작 줄 하나와 요청·응답 쌍이어야 함" }
            val pairs = lines.drop(1).chunked(2).map { it[0] to it[1] }
            return GoldenSession(file.nameWithoutExtension, lines.first(), pairs)
        }
    }
}
