package org.comseung.mylean.core.model.progress

import platform.Foundation.NSRecursiveLock

/** iOS 에는 객체마다의 잠금이 없다. 메모리 저장소는 테스트와 개발용이라 잠금 하나를 같이 쓴다. */
@PublishedApi
internal val storeLock = NSRecursiveLock()

internal actual inline fun <T> synchronized(lock: Any, block: () -> T): T {
    storeLock.lock()
    try {
        return block()
    } finally {
        storeLock.unlock()
    }
}
