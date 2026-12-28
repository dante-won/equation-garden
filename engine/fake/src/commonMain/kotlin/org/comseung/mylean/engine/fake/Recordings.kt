package org.comseung.mylean.engine.fake

/**
 * 앱에 실린 녹화본 하나의 글. [path] 는 `golden/recorded/01-rfl.jsonl`, `recordings/stages/<id>.jsonl` 꼴이다. 없으면 null.
 * JVM 과 안드로이드는 클래스패스 리소스에서, iOS 는 앱 번들에서 읽는다.
 */
internal expect fun readRecording(path: String): String?
