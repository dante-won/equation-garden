// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}

// JVM 테스트는 한국어 문구(원문)로 기대값을 적었다. 번역 파일(game_en.properties)이 생긴 뒤로는
// 빌드하는 PC 의 언어가 영어이면 문구가 영어로 나오므로, 테스트는 언어를 한국어로 못 박는다.
subprojects {
    tasks.withType<Test>().configureEach {
        systemProperty("user.language", "ko")
        systemProperty("user.country", "KR")
    }
}
