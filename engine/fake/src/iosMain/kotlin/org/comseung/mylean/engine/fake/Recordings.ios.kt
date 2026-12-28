package org.comseung.mylean.engine.fake

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

@OptIn(ExperimentalForeignApi::class)
internal actual fun readRecording(path: String): String? {
    val root = NSBundle.mainBundle.resourcePath ?: return null
    return NSString.stringWithContentsOfFile("$root/$path", NSUTF8StringEncoding, null)
}
