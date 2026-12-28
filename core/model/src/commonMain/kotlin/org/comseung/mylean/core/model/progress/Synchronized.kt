package org.comseung.mylean.core.model.progress

/**
 * 공통 코드에는 `synchronized` 가 없어서(JVM 전용) 같은 이름으로 둔다.
 * 같은 패키지의 선언이 먼저 잡히므로 [InMemoryProgressStore] 의 코드는 그대로다.
 */
internal expect inline fun <T> synchronized(lock: Any, block: () -> T): T
