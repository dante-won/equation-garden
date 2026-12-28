package org.comseung.mylean.core.model.progress

/**
 * `java.util.Map.putIfAbsent` 와 같은 일. 공통 코드에는 그 함수가 없어서 둔다.
 * JVM 에서는 멤버 함수가 먼저 잡히므로 이 확장은 iOS 에서만 쓰인다.
 */
internal fun <K, V> MutableMap<K, V>.putIfAbsent(key: K, value: V): V? {
    val old = this[key]
    if (old == null) this[key] = value
    return old
}
