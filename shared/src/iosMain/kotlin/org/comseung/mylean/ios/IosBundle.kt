package org.comseung.mylean.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Foundation.NSBundle
import platform.posix.getenv

/** 앱 묶음에서 자원(콘텐츠, Lean 데이터, 소리)이 있는 폴더. */
object IosBundle {
    /**
     * 보통은 앱 묶음이다. 시뮬레이터 테스트는 앱 묶음 없이 도는 실행 파일이라, 환경 변수 `GARDEN_RESOURCES` 로
     * 만들어 둔 앱 묶음의 자리를 알려 준다(iosApp/build.gradle.kts).
     */
    @OptIn(ExperimentalForeignApi::class)
    val resources: String by lazy { getenv("GARDEN_RESOURCES")?.toKString() ?: NSBundle.mainBundle.resourcePath ?: "." }
}
