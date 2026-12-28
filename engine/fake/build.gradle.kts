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
                api(project(":engine:api"))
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

// 예전 이름으로도 돈다: ./gradlew :engine:fake:test
tasks.register("test") { dependsOn("jvmTest") }

// 녹화된 세션(protocol/golden)을 리소스 golden/ 아래에 넣어 ScriptedEngine 이 읽는다.
tasks.named<ProcessResources>("jvmProcessResources") {
    from(rootProject.file("protocol/golden")) {
        into("golden")
        include("**/*.jsonl")
    }
    // 스테이지마다 실제 서버와 주고받은 한 판. 증명 화면을 진짜 Lean 응답으로 돌려 볼 때 쓴다.
    from(rootProject.file("protocol/recordings/stages")) {
        into("recordings/stages")
        include("*.jsonl")
    }
}

tasks.named<Test>("jvmTest") {
    val golden = rootProject.file("protocol/golden")
    inputs.dir(golden)
    systemProperty("garden.golden", golden.absolutePath)
    // 손으로 쓴 가짜 엔진(RewritingEngine)은 실제 worlds.json 의 모범 풀이로 확인한다.
    val exported = rootProject.file("lean-exp2/garden/export/worlds.json")
    inputs.files(exported)
    systemProperty("garden.worlds", exported.absolutePath)
}
