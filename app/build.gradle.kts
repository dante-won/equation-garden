import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 출시판 서명. 열쇠 파일과 비밀번호는 저장소에 두지 않는다.
// PC 의 local.properties(git 에 없다)나 환경 변수에서 읽고, 없으면 출시판은 서명 없이 만들어진다.
//   garden.release.storeFile=C:/Users/.../garden-release.jks   (환경 변수는 GARDEN_RELEASE_STORE_FILE)
//   garden.release.storePassword=...                            (GARDEN_RELEASE_STORE_PASSWORD)
//   garden.release.keyAlias=...                                 (GARDEN_RELEASE_KEY_ALIAS)
//   garden.release.keyPassword=...                              (GARDEN_RELEASE_KEY_PASSWORD)
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
fun releaseSecret(name: String): String? =
    localProps.getProperty("garden.release.$name")
        ?: providers.environmentVariable("GARDEN_RELEASE_" + name.replace(Regex("[A-Z]")) { "_" + it.value }.uppercase()).orNull
val releaseStoreFile = releaseSecret("storeFile")

// 폰에 Play 판 옆에 따로 깔 디버그판: `-Pgarden.side=true`. 패키지 이름 뒤에 `.dev` 가 붙고 앱 이름이 "등식 정원 dev" 가 된다.
// Play 판과 서명이 달라 그 위에는 깔리지 않고, 지우고 깔면 진행 기록이 사라지기 때문이다.
// 보통의 디버그판은 그대로다. 에뮬레이터 확인, 계측 테스트, 덮어 깔기 검사는 원래 패키지 이름을 쓴다.
val sideBySide = providers.gradleProperty("garden.side").orNull == "true"

android {
    namespace = "org.comseung.mylean"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "org.comseung.mylean"
        minSdk = 29
        targetSdk = 37
        versionCode = 22
        versionName = "1.25"

        // 계측 테스트는 한국어 문구로 기대값을 적었다. 이 러너가 기기 언어와 상관없이 한국어로 돌게 한다.
        testInstrumentationRunner = "org.comseung.mylean.KoreanTestRunner"

        manifestPlaceholders["appLabel"] = "@string/app_name"

        // Lean 실험: 현재는 arm64 실행 파일만 빌드되어 있음
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    buildFeatures {
        compose = true
    }

    // Lean 실행 파일(liblean.so)을 설치 시 nativeLibraryDir 에 풀어 두어야 exec 할 수 있음
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    // 설정 탭에서 앱 언어를 고를 수 있다. Play 는 보통 기기 언어의 문구만 내려 주는데(언어별 분할),
    // 그러면 영어 기기에서 일본어를 골라도 일본어 문구가 폰에 없다. 문구는 작으니 모든 언어를 함께 싣는다.
    bundle {
        language {
            enableSplit = false
        }
    }

    // leandata.zip 은 이미 압축되어 있으므로 APK 안에서 다시 압축하지 않음
    androidResources {
        noCompress += "zip"
    }

    // 기기 테스트(NativeEngineDeviceTest)가 PC 에서 녹화한 세션을 폰 안 Lean 에 다시 보내 본다.
    sourceSets {
        // Lean 의 export-content 가 만든 worlds.json 과 콘텐츠 문구의 번역(text/worlds_text_<언어>.json. docs/CONTENT.md).
        // :core:data 가 KMP 모듈이 되면서 그쪽에 있던 것을 여기로 옮겼다. 읽는 쪽은 그대로 :core:data 의 WorldsRepository 다.
        getByName("main") {
            assets.srcDir(rootProject.file("lean-exp2/garden/export"))
            assets.srcDir(rootProject.file("content"))
        }
        getByName("androidTest") {
            assets.srcDir(rootProject.file("protocol/golden"))
            assets.srcDir(rootProject.file("protocol/recordings"))
            // 저장 틀을 옮기는 테스트(RoomProgressStoreTest)가 옛 버전의 틀로 파일을 만들어 본다.
            assets.srcDir(rootProject.file("core/data/schemas"))
        }
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseSecret("storePassword")
                keyAlias = releaseSecret("keyAlias")
                keyPassword = releaseSecret("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            if (sideBySide) {
                applicationIdSuffix = ".dev"
                manifestPlaceholders["appLabel"] = "등식 정원 dev"
            }
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // 화면 전부(GardenApp)와 그 아래의 모델, 게임 규칙, 저장, 엔진. 화면 코드는 :shared 의 commonMain 에 있고 iOS 앱과 같이 쓴다.
    implementation(project(":shared"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    // 리뷰 라이브러리(와 play-services-basement)가 androidx.fragment 1.1.0 을 끌고 온다. 앱은 Fragment 를 쓰지 않지만
    // Play Console 이 "오래된 SDK"로 알리므로 지금 버전으로 올려 둔다. 여기 적은 버전이 더 높아서 이것이 쓰인다.
    implementation(libs.androidx.fragment)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    // RoomProgressStoreTest 가 GardenDatabase 를 직접 닫는다(db.close()). 그 함수는 부모인 RoomDatabase 의 것인데,
    // :core:data 는 Room 을 implementation 으로만 가져와서 여기서는 따로 보여 줘야 컴파일된다.
    androidTestImplementation(libs.androidx.room.runtime)
    // 증명 화면을 실제로 눌러 보는 테스트(ProofScreenTest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    // Android Studio 에서 정원 미리보기(GardenPreviews.kt)를 그리는 데 쓴다.
    debugImplementation(libs.androidx.compose.ui.tooling)
}
