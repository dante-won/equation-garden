plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "org.comseung.mylean.engine.lean"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(project(":engine:api"))
    // 자식 프로세스 다루기(전용 스레드, 시간 제한). 순수 Kotlin 이라 PC 에서 진짜 서버로 테스트한다.
    implementation(project(":engine:process"))
    implementation(libs.kotlinx.coroutines.android)
}
