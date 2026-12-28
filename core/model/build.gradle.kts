import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

// KMP 모듈. 파일을 옮기지 않으려고 예전 자리(src/main/kotlin, src/test/kotlin)를 그대로 쓴다:
// src/main/kotlin 이 공통 코드, src/test/kotlin 이 JVM 테스트다. 플랫폼마다 다른 코드만 src/jvmMain, src/iosMain 에 둔다.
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
                api(libs.kotlinx.serialization.json)
            }
        }
        jvmMain {
            resources.srcDir("src/main/resources")
        }
        iosMain {
            // game*.properties 를 Kotlin 코드로 옮긴 것(아래 generateGameTextData).
            kotlin.srcDir(layout.buildDirectory.dir("generated/gameText/kotlin"))
        }
        iosTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        jvmTest {
            kotlin.srcDir("src/test/kotlin")
            dependencies {
                implementation(libs.junit)
            }
        }
    }
}

// iOS 에는 클래스패스 리소스가 없다. 문장 파일(game*.properties)을 Kotlin 의 Map 으로 만들어 iOS 코드에 넣는다.
val generateGameTextData = tasks.register("generateGameTextData") {
    val source = layout.projectDirectory.dir("src/main/resources/org/comseung/mylean/core/model/text")
    val out = layout.buildDirectory.dir("generated/gameText/kotlin")
    inputs.dir(source)
    outputs.dir(out)
    doLast {
        fun quote(text: String) = buildString {
            append('"')
            for (c in text) when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '$' -> append("\\$")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
            append('"')
        }
        val code = StringBuilder("package org.comseung.mylean.core.model.text\n\n")
        code.append("// generateGameTextData 가 game*.properties 에서 만든 파일. 고치지 않는다.\n")
        code.append("internal val gameTextData: Map<String, Map<String, String>> = mapOf(\n")
        source.asFile.listFiles { f -> f.extension == "properties" }!!.sortedBy { it.name }.forEach { file ->
            val props = Properties()
            file.reader(Charsets.UTF_8).use { props.load(it) }
            code.append("    ").append(quote(file.nameWithoutExtension)).append(" to mapOf(\n")
            props.stringPropertyNames().sorted().forEach { key ->
                code.append("        ").append(quote(key)).append(" to ").append(quote(props.getProperty(key))).append(",\n")
            }
            code.append("    ),\n")
        }
        code.append(")\n")
        val dir = out.get().asFile
        dir.mkdirs()
        dir.resolve("GameTextData.kt").writeText(code.toString())
    }
}
tasks.matching { it.name.startsWith("compileKotlinIos") || it.name.startsWith("compileIos") || it.name.contains("ourcesJar") }.configureEach { dependsOn(generateGameTextData) }

// 예전 이름으로도 돈다: ./gradlew :core:model:test
tasks.register("test") { dependsOn("jvmTest") }

tasks.named<Test>("jvmTest") {
    // golden 파일은 Lean 쪽과 같이 쓰므로 모듈 밖 protocol/ 에 둔다.
    val golden = rootProject.file("protocol/golden")
    inputs.dir(golden)
    systemProperty("garden.golden", golden.absolutePath)
    // Lean 의 export-content 가 만든 실제 worlds.json. 있으면 같은 왕복 검사를 한다.
    val exported = rootProject.file("lean-exp2/garden/export/worlds.json")
    inputs.files(exported).optional()
    systemProperty("garden.worlds", exported.absolutePath)
    // 출시한 버전마다의 worlds.json 고정본. 업데이트 뒤에도 예전 진행 기록이 괜찮은지 본다(UpgradeTest).
    val releases = rootProject.file("protocol/releases")
    inputs.dir(releases)
    systemProperty("garden.releases", releases.absolutePath)
    // 에뮬레이터에서 덮어 깔아 볼 때 쓸 세이브(SQL)를 이 폴더에 쓴다. 주지 않으면 쓰지 않는다.
    (findProperty("garden.saves.out") as String?)?.let {
        systemProperty("garden.saves.out", it)
        outputs.upToDateWhen { false }
    }
}
