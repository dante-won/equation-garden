import org.gradle.kotlin.dsl.support.serviceOf

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// iOS 앱. 화면은 :shared 의 것(GardenApp)을 그대로 띄운다. 여기에는 앱의 시작점(src/iosMain/kotlin/Main.kt)과
// 앱을 처음부터 눌러 보는 테스트(src/iosTest), 앱 묶음을 만드는 작업만 있다.
val gardenBuild: String = providers.gradleProperty("garden.ios.build").orNull
    ?: "${System.getProperty("user.home")}/mylean-ios-build"

kotlin {
    listOf(iosArm64() to "ios", iosSimulatorArm64() to "sim").forEach { (target, slice) ->
        val server = file("$gardenBuild/$slice/out/libgardenserver.a")
        target.binaries.executable {
            entryPoint = "org.comseung.mylean.ios.main"
        }
        // 앱과 테스트 모두 Lean 서버를 같이 링크한다. -export_dynamic: 서버가 컴파일된 선언을 이름으로 찾는다.
        target.binaries.all {
            if (server.exists()) linkerOpts(server.absolutePath, "-lc++", "-export_dynamic")
        }
    }

    sourceSets {
        iosMain {
            dependencies {
                // 화면과 그 아래의 모델, 게임 규칙, 저장, Compose 가 함께 온다.
                implementation(project(":shared"))
                // 앱 안의 Lean. :shared 는 이것에 기대지 않고, 앱이 켜질 때 엔진 만드는 법을 넣어 준다(Main.kt 의 installIosEngine).
                implementation(project(":engine:ios"))
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        iosTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.cmp.ui.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 시뮬레이터용 앱 묶음(EquationGarden.app)을 만든다. Xcode 프로젝트 없이 실행 파일과 자원을 모아 서명만 한다.
//   ./gradlew :iosApp:simulatorApp        → iosApp/build/simulator/EquationGarden.app
//   xcrun simctl install booted iosApp/build/simulator/EquationGarden.app && xcrun simctl launch booted org.comseung.mylean
// 묶음 안: 실행 파일, Info.plist, gardendata(Lean 데이터 묶음), worlds.json 과 text(콘텐츠), audio(.m4a 로 바꾼 소리),
// compose-resources(화면 문구와 그림).
// ---------------------------------------------------------------------------------------------

// 화면 문구와 그림. :shared 의 composeResources 를 Compose 가 읽는 모양으로 모은 것이다(문구는 .cvr 로 바뀌어 있다).
// Compose 는 실행 파일이 있는 폴더의 compose-resources 아래에서 읽는다. Xcode 로 프레임워크를 만들 때는 Compose 의 Gradle 플러그인이
// 넣어 주지만, 여기서는 Gradle 이 실행 파일을 바로 링크하므로 앱 묶음과 테스트 실행 파일 옆에 손수 넣는다.
val sharedResourcesTask = ":shared:assembleIosSimulatorArm64MainResources"
// 주의: 앱 묶음을 만드는 Sync 에서는 이 값을 쓰지 않고 경로를 바로 적는다. 이 값을 from() 에 넘기면 아무것도 복사되지 않았다(까닭은 찾지 못했다).
val sharedResources = project(":shared").layout.buildDirectory.dir("generated/compose/resourceGenerator/assembledResources/iosSimulatorArm64Main")

// iOS 는 .ogg 를 틀지 못한다. 안드로이드의 소리 파일을 AAC(.m4a)로 바꾼다. ffmpeg 가 있어야 한다(brew install ffmpeg).
val iosAudio = tasks.register("iosAudio") {
    val raw = rootProject.file("shared/src/androidMain/res/raw")
    val out = layout.buildDirectory.dir("iosAudio")
    inputs.dir(raw)
    outputs.dir(out)
    val exec = serviceOf<ExecOperations>()
    doLast {
        val dir = out.get().asFile
        dir.mkdirs()
        val wanted = raw.listFiles { f -> f.extension == "ogg" }!!.associateBy { it.nameWithoutExtension + ".m4a" }
        dir.listFiles()!!.filter { it.name !in wanted }.forEach { it.delete() }
        for ((name, source) in wanted) {
            val target = dir.resolve(name)
            if (target.exists() && target.lastModified() >= source.lastModified()) continue
            exec.exec {
                commandLine("ffmpeg", "-y", "-loglevel", "error", "-i", source.absolutePath, "-c:a", "aac", "-b:a", "128k", target.absolutePath)
            }
        }
    }
}

// 앱 아이콘. 스토어용 그림(store/icon-512.png)을 1024 로 키워 아이콘 묶음(Assets.car)으로 만든다.
// 스토어에 낼 때는 1024 로 새로 그린 것으로 바꾼다.
val iosIcon = tasks.register("iosIcon") {
    val source = rootProject.file("store/icon-512.png")
    val work = layout.buildDirectory.dir("iosIcon")
    inputs.file(source)
    outputs.dir(work)
    val exec = serviceOf<ExecOperations>()
    doLast {
        val dir = work.get().asFile
        dir.deleteRecursively()
        val set = dir.resolve("Assets.xcassets/AppIcon.appiconset").apply { mkdirs() }
        exec.exec { commandLine("sips", "-z", "1024", "1024", source.absolutePath, "--out", set.resolve("icon-1024.png").absolutePath) }
        set.resolve("Contents.json").writeText(
            """{"images":[{"filename":"icon-1024.png","idiom":"universal","platform":"ios","size":"1024x1024"}],"info":{"author":"xcode","version":1}}""",
        )
        dir.resolve("Assets.xcassets/Contents.json").writeText("""{"info":{"author":"xcode","version":1}}""")
        val out = dir.resolve("out").apply { mkdirs() }
        exec.exec {
            commandLine(
                "xcrun", "actool", dir.resolve("Assets.xcassets").absolutePath, "--compile", out.absolutePath,
                "--platform", "iphonesimulator", "--minimum-deployment-target", "16.0", "--app-icon", "AppIcon",
                "--output-partial-info-plist", dir.resolve("partial.plist").absolutePath,
            )
        }
    }
}

val iosIconDevice = tasks.register("iosIconDevice") {
    val source = rootProject.file("store/icon-512.png")
    val work = layout.buildDirectory.dir("iosIconDevice")
    inputs.file(source)
    outputs.dir(work)
    val exec = serviceOf<ExecOperations>()
    doLast {
        val dir = work.get().asFile
        dir.deleteRecursively()
        val set = dir.resolve("Assets.xcassets/AppIcon.appiconset").apply { mkdirs() }
        exec.exec { commandLine("sips", "-z", "1024", "1024", source.absolutePath, "--out", set.resolve("icon-1024.png").absolutePath) }
        set.resolve("Contents.json").writeText(
            """{"images":[{"filename":"icon-1024.png","idiom":"universal","platform":"ios","size":"1024x1024"}],"info":{"author":"xcode","version":1}}""",
        )
        dir.resolve("Assets.xcassets/Contents.json").writeText("""{"info":{"author":"xcode","version":1}}""")
        val out = dir.resolve("out").apply { mkdirs() }
        exec.exec {
            commandLine(
                "xcrun", "actool", dir.resolve("Assets.xcassets").absolutePath, "--compile", out.absolutePath,
                "--platform", "iphoneos", "--minimum-deployment-target", "16.0", "--app-icon", "AppIcon",
                "--output-partial-info-plist", dir.resolve("partial.plist").absolutePath,
            )
        }
    }
}

val appVersionName = Regex("""versionName = "([^"]+)"""").find(rootProject.file("app/build.gradle.kts").readText())!!.groupValues[1]
// App Store 에 올리는 빌드 번호(CFBundleVersion). 같은 버전으로 다시 올릴 때마다 1 씩 올린다. 안드로이드의 versionCode 와는 따로 간다
// (첫 빌드만 그 값 22 를 썼다). 한 번만 바꿔 보려면 -Pgarden.ios.buildNumber=NN.
val appVersionCode = providers.gradleProperty("garden.ios.buildNumber").orNull ?: "24"

val simulatorApp = tasks.register<Sync>("simulatorApp") {
    val link = tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink>("linkDebugExecutableIosSimulatorArm64")
    dependsOn(link, iosAudio, iosIcon, ":core:data:iosContent", sharedResourcesTask)
    val app = layout.buildDirectory.dir("simulator/EquationGarden.app")
    into(app)
    from(link.flatMap { it.outputFile }) { rename { "EquationGarden" } }
    from(rootProject.file("lean-exp2/garden/build/gardendata")) { into("gardendata") }
    from(project(":core:data").layout.buildDirectory.dir("iosContent"))
    from(iosAudio) { into("audio") }
    from(project(":shared").layout.buildDirectory.dir("generated/compose/resourceGenerator/assembledResources/iosSimulatorArm64Main")) { into("compose-resources") }
    from(layout.buildDirectory.dir("iosIcon/out"))
    from(layout.projectDirectory.file("Info.plist")) {
        filter(org.apache.tools.ant.filters.ReplaceTokens::class, "tokens" to mapOf("VERSION_NAME" to appVersionName, "VERSION_CODE" to appVersionCode, "PLATFORM" to "iPhoneSimulator"))
    }
    val exec = serviceOf<ExecOperations>()
    doLast {
        // 화면 문구와 그림이 빠진 묶음은 켜자마자 죽는다(MissingResourceException). 테스트는 다른 길로 읽어서 이것을 잡지 못한다.
        check(app.get().asFile.resolve("compose-resources/composeResources").isDirectory) { "앱 묶음에 compose-resources 가 없음" }
        check(app.get().asFile.resolve("gardendata/MANIFEST.json").isFile) { "앱 묶음에 gardendata 가 없음. lean-exp2/garden/tools/make_data.py 로 build/gardendata 를 만든다(iosApp/README.md)" }
        exec.exec { commandLine("codesign", "-s", "-", "--force", app.get().asFile.absolutePath) }
    }
}

// 테스트 실행 파일은 앱 묶음 없이 돈다. 화면 문구와 그림을 그 실행 파일 옆에 둔다.
val testComposeResources = tasks.register<Copy>("testComposeResources") {
    dependsOn(sharedResourcesTask)
    from(sharedResources)
    into(kotlin.iosSimulatorArm64().binaries.getTest(org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType.DEBUG).outputDirectory.resolve("compose-resources"))
}

// 실기기용 출시 묶음. 서명하지 않은 채로 둔다. 서명과 .ipa 묶기는 iosApp/package-ipa.sh 가 한다(iosApp/README.md 의 "스토어에 올리기").
//   ./gradlew :iosApp:deviceApp           → iosApp/build/device/EquationGarden.app
val deviceApp = tasks.register<Sync>("deviceApp") {
    val link = tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink>("linkReleaseExecutableIosArm64")
    dependsOn(link, iosAudio, iosIconDevice, ":core:data:iosContent", ":shared:assembleIosArm64MainResources")
    val app = layout.buildDirectory.dir("device/EquationGarden.app")
    into(app)
    from(link.flatMap { it.outputFile }) { rename { "EquationGarden" } }
    from(rootProject.file("lean-exp2/garden/build/gardendata")) { into("gardendata") }
    from(project(":core:data").layout.buildDirectory.dir("iosContent"))
    from(iosAudio) { into("audio") }
    // 화면 문구와 그림(:shared 의 Compose 리소스). 시뮬레이터 묶음과 같은 자리에 둔다.
    from(project(":shared").layout.buildDirectory.dir("generated/compose/resourceGenerator/assembledResources/iosArm64Main")) { into("compose-resources") }
    from(layout.buildDirectory.dir("iosIconDevice/out"))
    from(layout.projectDirectory.file("PrivacyInfo.xcprivacy"))
    from(layout.projectDirectory.file("Info.plist")) {
        filter(org.apache.tools.ant.filters.ReplaceTokens::class, "tokens" to mapOf("VERSION_NAME" to appVersionName, "VERSION_CODE" to appVersionCode, "PLATFORM" to "iPhoneOS"))
    }
    val exec = serviceOf<ExecOperations>()
    val tool = providers
    fun read(vararg command: String): String = tool.exec { commandLine(*command) }.standardOutput.asText.get().trim()
    doLast {
        check(app.get().asFile.resolve("compose-resources/composeResources").isDirectory) { "앱 묶음에 compose-resources 가 없음" }
        check(app.get().asFile.resolve("gardendata/MANIFEST.json").isFile) { "앱 묶음에 gardendata 가 없음. lean-exp2/garden/tools/make_data.py 로 build/gardendata 를 만든다(iosApp/README.md)" }
        // App Store 가 묶음에서 찾는 값들(Xcode 가 빌드할 때 적어 넣는 것). 이 Mac 의 Xcode 와 SDK 에서 읽는다.
        val sdkVersion = read("xcrun", "--sdk", "iphoneos", "--show-sdk-version")
        val sdkBuild = read("xcrun", "--sdk", "iphoneos", "--show-sdk-build-version")
        val xcode = read("xcodebuild", "-version").lines()
        val xcodeVersion = xcode[0].removePrefix("Xcode ").split(".").let { p -> p[0].padStart(2, '0') + (p.getOrElse(1) { "0" }) + (p.getOrElse(2) { "0" }) }
        val xcodeBuild = xcode[1].removePrefix("Build version ")
        val plist = app.get().asFile.resolve("Info.plist").absolutePath
        val adds = listOf(
            "Add :DTPlatformName string iphoneos", "Add :DTPlatformVersion string $sdkVersion", "Add :DTPlatformBuild string $sdkBuild",
            "Add :DTSDKName string iphoneos$sdkVersion", "Add :DTSDKBuild string $sdkBuild",
            "Add :DTXcode string $xcodeVersion", "Add :DTXcodeBuild string $xcodeBuild", "Add :DTCompiler string com.apple.compilers.llvm.clang.1_0",
            "Add :BuildMachineOSBuild string ${read("sw_vers", "-buildVersion")}",
            "Add :UIRequiredDeviceCapabilities array", "Add :UIRequiredDeviceCapabilities:0 string arm64",
        )
        for (add in adds) exec.exec { commandLine("/usr/libexec/PlistBuddy", "-c", add, plist) }
    }
}

// 시뮬레이터에서 앱을 처음부터 눌러 보는 테스트(src/iosTest). 진짜 Lean 과 진짜 화면으로 돈다.
// 자원은 위에서 만든 앱 묶음에서 읽고, 화면마다 찍은 그림을 build/shots 에 남긴다.
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    dependsOn(simulatorApp, testComposeResources)
    environment("SIMCTL_CHILD_GARDEN_RESOURCES", layout.buildDirectory.dir("simulator/EquationGarden.app").get().asFile.absolutePath)
    environment("SIMCTL_CHILD_GARDEN_SHOTS", layout.buildDirectory.dir("shots").get().asFile.absolutePath)
    providers.gradleProperty("garden.ios.language").orNull?.let { environment("SIMCTL_CHILD_GARDEN_LANGUAGE", it) }
    // 스토어용 화면 그림을 찍는다(AppWalkTest.storeScreenshots). --tests '*storeScreenshots*' 와 함께 쓴다.
    providers.gradleProperty("garden.ios.store").orNull?.let { environment("SIMCTL_CHILD_GARDEN_STORE", it) }
    // 입문 월드 다음에 입력줄로 풀 판 수(기본 5. all 이면 정원이 권하는 판을 끝까지).
    providers.gradleProperty("garden.ios.play").orNull?.let { environment("SIMCTL_CHILD_GARDEN_PLAY", it) }
}
