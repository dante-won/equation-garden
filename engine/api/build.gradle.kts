plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

// KMP 모듈. 자리는 :core:model 과 같다: src/main/kotlin 이 공통 코드, src/test/kotlin 이 JVM 테스트.
kotlin {
    jvm {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir("src/main/kotlin")
            dependencies {
                api(project(":core:model"))
                api(libs.kotlinx.serialization.json)
                api(libs.kotlinx.coroutines.core)
            }
        }
        jvmTest {
            kotlin.srcDir("src/test/kotlin")
            dependencies {
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

// 예전 이름으로도 돈다: ./gradlew :engine:api:test
tasks.register("test") { dependsOn("jvmTest") }

tasks.named<Test>("jvmTest") {
    // golden 파일은 Lean 쪽과 같이 쓰므로 모듈 밖 protocol/ 에 둔다.
    val golden = rootProject.file("protocol/golden")
    inputs.dir(golden)
    systemProperty("garden.golden", golden.absolutePath)
}
