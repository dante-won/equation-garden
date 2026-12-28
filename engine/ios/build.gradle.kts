plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// iOS 앱 안의 Lean 서버와 말하는 쪽. 안드로이드의 :engine:native 와 같은 자리다.
//
// 서버는 libgardenserver.a 에 들어 있다(native/ios/build-garden.sh 가 만든다. 저장소 밖 ~/mylean-ios-build).
// 이 모듈의 테스트와 앱은 링크할 때 그 파일이 있어야 한다. 다른 곳에 만들었으면 -Pgarden.ios.build=<폴더> 로 알린다.
val gardenBuild: String = providers.gradleProperty("garden.ios.build").orNull
    ?: "${System.getProperty("user.home")}/mylean-ios-build"

kotlin {
    listOf(iosArm64() to "ios", iosSimulatorArm64() to "sim").forEach { (target, slice) ->
        target.compilations.getByName("main").cinterops.create("gardenhost") {
            definitionFile.set(project.file("src/nativeInterop/cinterop/gardenhost.def"))
        }
        val server = file("$gardenBuild/$slice/out/libgardenserver.a")
        target.binaries.all {
            // -export_dynamic: 서버가 컴파일된 선언을 이름으로 찾는다(native/ios/README.md 의 "지킬 것").
            if (server.exists()) linkerOpts(server.absolutePath, "-lc++", "-export_dynamic")
        }
    }

    sourceSets {
        iosMain {
            dependencies {
                api(project(":engine:api"))
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        iosTest {
            dependencies {
                implementation(project(":core:game"))
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

// 시뮬레이터 테스트가 읽는 파일의 자리. 시뮬레이터 안의 프로그램도 Mac 의 파일을 그대로 읽는다.
//   GARDEN_DATA      데이터 묶음을 푼 폴더(lean-exp2/garden/build/gardendata. tools/make_data.py 가 만든다)
//   GARDEN_PROTOCOL  protocol/ (golden 과 판 녹화)
//   GARDEN_WORLDS    export/worlds.json
//   GARDEN_STAGES    녹화를 다시 보내 볼 판 수(기본 40. all 이면 전부)
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    val garden = rootProject.file("lean-exp2/garden")
    environment("SIMCTL_CHILD_GARDEN_DATA", garden.resolve("build/gardendata").absolutePath)
    environment("SIMCTL_CHILD_GARDEN_PROTOCOL", rootProject.file("protocol").absolutePath)
    environment("SIMCTL_CHILD_GARDEN_WORLDS", garden.resolve("export/worlds.json").absolutePath)
    environment("SIMCTL_CHILD_GARDEN_STAGES", providers.gradleProperty("garden.ios.stages").orNull ?: "40")
    inputs.dir(rootProject.file("protocol"))
    inputs.files(garden.resolve("export/worlds.json"))
}
