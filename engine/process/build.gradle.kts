plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

dependencies {
    api(project(":engine:api"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.test {
    // 진짜 Lean 서버로 도는 테스트(RealServerTest)는 서버 경로를 줄 때만 돈다:
    //   ./gradlew :engine:process:test -Pgarden.server=$PWD/lean-exp2/garden/.lake/build/bin/garden-repl
    val server = providers.gradleProperty("garden.server").orNull
    if (server != null) systemProperty("garden.server", server)
    inputs.property("garden.server", server ?: "")
    val protocol = rootProject.file("protocol")
    inputs.dir(protocol)
    systemProperty("garden.protocol", protocol.absolutePath)
    val exported = rootProject.file("lean-exp2/garden/export/worlds.json")
    inputs.files(exported)
    systemProperty("garden.worlds", exported.absolutePath)
}
