pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MyLean"
// 안드로이드 앱.
include(":app")
// KMP 모듈(JVM, iOS)
include(":core:model")
include(":engine:api")
include(":engine:fake")
include(":core:game")
// 순수 Kotlin(JVM) 모듈: Lean 서버를 자식 프로세스로 다루는 쪽
include(":engine:process")
// KMP 모듈(안드로이드, iOS): 저장
include(":core:data")
// KMP 모듈(안드로이드, iOS): 두 플랫폼이 함께 쓰는 화면과 문구(shared/build.gradle.kts)
include(":shared")
// 안드로이드 라이브러리 모듈: 폰 안 Lean
include(":engine:native")
// iOS 의 Lean 엔진(KMP, iOS 대상만). Mac 이 아닌 곳에서는 Kotlin 이 iOS 대상을 건너뛴다.
include(":engine:ios")
// iOS 앱. 화면은 :shared 의 것을 띄운다(iosApp/build.gradle.kts).
include(":iosApp")
