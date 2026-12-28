plugins {
    alias(libs.plugins.kotlin.multiplatform)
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
                api(project(":engine:api"))
            }
        }
        iosTest {
            dependencies {
                implementation(kotlin("test"))
            }
        }
        jvmTest {
            kotlin.srcDir("src/test/kotlin")
            dependencies {
                implementation(project(":engine:fake"))
                implementation(project(":engine:process"))
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

// 예전 이름으로도 돈다: ./gradlew :core:game:test
tasks.register("test") { dependsOn("jvmTest") }

tasks.named<Test>("jvmTest") {
    // Lean 의 export-content 가 만든 실제 worlds.json 으로 스테이지를 끝까지 풀어 본다.
    val exported = rootProject.file("lean-exp2/garden/export/worlds.json")
    inputs.files(exported)
    systemProperty("garden.worlds", exported.absolutePath)
    // 온실의 흐름을 진짜 Lean 서버로 끝까지 돌리는 테스트(GreenhouseTest)는 서버 경로를 줄 때만 돈다(:engine:process 와 같은 속성).
    val server = providers.gradleProperty("garden.server").orNull
    if (server != null) systemProperty("garden.server", server)
    inputs.property("garden.server", server ?: "")
}
