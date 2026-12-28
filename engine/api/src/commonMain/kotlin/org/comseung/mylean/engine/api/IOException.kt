package org.comseung.mylean.engine.api

/**
 * 서버와 이어진 길이 끊겼을 때의 예외. JVM 과 안드로이드에서는 `java.io.IOException` 그것이라
 * 프로세스나 Binder 가 던지는 예외도 같은 `catch` 로 잡힌다.
 */
expect open class IOException : Exception {
    constructor(message: String?)
    constructor(message: String?, cause: Throwable?)
}
