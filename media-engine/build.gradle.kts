import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("cp.kmp-module")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    // The app's own groups: `web` for both browser targets, `mobile` for Android and iOS.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("web") {
                withJs()
                withWasmJs()
            }
            group("mobile") {
                withAndroidTarget()
                withIos()
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.ui)
            api(libs.ktor.client.core)
            api(project(":core-models"))
            api(project(":file-store"))
            implementation(libs.compose.components.resources)
            implementation(libs.compose.runtime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization)
            implementation(project(":diagnostics"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.media3.common)
            implementation(libs.androidx.media3.effect)
            implementation(libs.androidx.media3.transformer)
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
        }
        matching { "Test" in it.name }.configureEach {
            languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
    }
}

compose.resources {
    generateResClass = never
}

tasks.named<JacocoReport>("jacocoTestReport") {
    sourceDirectories.from("src/mobileMain/kotlin")
}
