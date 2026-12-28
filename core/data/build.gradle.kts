plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.ksp)
}

// KMP 모듈(안드로이드, iOS). 파일을 옮기지 않으려고 예전 자리(src/main/java)를 공통 코드로 쓴다.
// 플랫폼마다 다른 코드(데이터베이스 파일을 여는 곳, worlds.json 을 읽는 곳)만 src/androidMain, src/iosMain 에 둔다.
kotlin {
    androidLibrary {
        namespace = "org.comseung.mylean.core.data"
        compileSdk = 37
        minSdk = 29
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir("src/main/java")
            dependencies {
                api(project(":core:model"))
                api(libs.kotlinx.coroutines.core)
                implementation(libs.androidx.room.runtime)
            }
        }
        androidMain {
            dependencies {
                api(libs.kotlinx.coroutines.android)
            }
        }
        iosMain {
            dependencies {
                // iOS 에서는 앱에 같이 넣은 SQLite 를 쓴다. 안드로이드는 전과 같이 폰의 SQLite 다.
                implementation(libs.androidx.sqlite.bundled)
            }
        }
        iosTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

// 저장 틀(Room 스키마)을 버전마다 JSON 으로 남긴다. 테이블을 바꿀 때 무엇이 달라졌는지 diff 로 보인다.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

// iOS 앱과 시뮬레이터 테스트가 읽는 콘텐츠 폴더: worlds.json 과 text/worlds_text_<언어>.json 을 한곳에 모은다.
// (안드로이드에서는 :app 이 같은 두 곳을 에셋으로 넣는다.)
val iosContent = tasks.register<Sync>("iosContent") {
    from(rootProject.file("lean-exp2/garden/export")) { include("worlds.json") }
    from(rootProject.file("content"))
    into(layout.buildDirectory.dir("iosContent"))
}

tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    dependsOn(iosContent)
    environment("SIMCTL_CHILD_GARDEN_CONTENT", layout.buildDirectory.dir("iosContent").get().asFile.absolutePath)
}
