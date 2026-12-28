plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// 두 플랫폼이 함께 쓰는 화면(KMP 모듈: 안드로이드, iOS). 화면 코드와 테마, 문구와 그림이 여기 있다.
//   src/commonMain/kotlin            화면 코드. 안드로이드나 iOS 에만 있는 API 는 쓸 수 없다(쓰면 어느 PC 에서든 컴파일이 멈춘다)
//   src/commonMain/composeResources  문구(values*/strings.xml)와 그림(drawable). 코드에서는 Res.string.이름 으로 읽는다
//   src/androidMain, src/iosMain     플랫폼마다 다른 것(소리, 앱 언어, 리뷰 창, Lean 엔진 만들기, 개발자 메뉴)의 actual
// 앱은 :app(안드로이드)과 :iosApp(iOS)이고, 둘 다 이 모듈의 GardenApp() 을 띄운다.
kotlin {
    androidLibrary {
        namespace = "org.comseung.mylean.shared"
        compileSdk = 37
        minSdk = 29
        // 문구와 그림(composeResources)이 에셋으로 들어가고, 소리 파일(src/androidMain/res/raw)을 R.raw 로 읽는다.
        androidResources {
            enable = true
        }
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            dependencies {
                api(project(":core:model"))
                api(project(":core:game"))
                api(project(":core:data"))
                api(project(":engine:api"))
                api(project(":engine:fake"))
                api(libs.cmp.runtime)
                api(libs.cmp.foundation)
                api(libs.cmp.ui)
                api(libs.cmp.material3)
                api(libs.cmp.navigation)
                api(libs.cmp.lifecycle.viewmodel)
                api(libs.cmp.lifecycle.runtime)
                api(libs.cmp.resources)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        androidMain {
            dependencies {
                // 폰 안 Lean.
                api(project(":engine:native"))
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.activity.compose)
                implementation(libs.kotlinx.coroutines.android)
                // Play 의 리뷰 창(ReviewPrompt.android.kt). 권한을 더하지 않고, 앱이 네트워크를 쓰지도 않는다. 창은 Play 스토어 앱이 띄운다.
                implementation(libs.google.play.review)
                // Android Studio 에서 정원 미리보기(GardenPreviews.kt)를 그리는 데 쓴다.
                implementation(libs.cmp.ui.tooling.preview)
            }
        }
        // iOS 의 Lean 엔진(:engine:ios)에는 기대지 않는다. 그 모듈은 Mac 에서만 컴파일되는데(C 로 된 Lean 서버와 잇는 cinterop),
        // 여기에 넣으면 이 모듈의 iOS 쪽 코드도 Mac 에서만 컴파일된다. 엔진은 iOS 앱이 켜질 때 넣어 준다(Platform.ios.kt 의 iosEngineFactory).
    }
}

// 문구와 그림은 src/commonMain/composeResources 에 있다. 빌드할 때 한 가지만 손본다: 인도네시아어 문구(values-id)를 values-in 으로도 넣는다.
// 안드로이드 14 까지는 인도네시아어의 언어 코드가 옛 것(`in`)으로 나와서 values-id 를 찾지 못한다. iOS 와 새 안드로이드는 `id` 다.
val gardenResources = tasks.register<Sync>("gardenResources") {
    from(layout.projectDirectory.dir("src/commonMain/composeResources"))
    from(layout.projectDirectory.dir("src/commonMain/composeResources/values-id")) { into("values-in") }
    into(layout.buildDirectory.dir("gardenResources"))
}

compose.resources {
    // 앱 모듈(:app, :iosApp)과 테스트도 Res 를 읽는다.
    publicResClass = true
    packageOfResClass = "org.comseung.mylean.res"
    generateResClass = always
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = gardenResources.map { layout.buildDirectory.dir("gardenResources").get() },
    )
}
