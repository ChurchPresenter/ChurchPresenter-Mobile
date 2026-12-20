import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("cp.kmp-module")
}

kotlin {
    // The app's own `web` group, for both browser targets.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("web") {
                withJs()
                withWasmJs()
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":standalone-engine"))
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(project(":core-models"))
            implementation(project(":diagnostics"))
            implementation(project(":shared-ui"))
            implementation(project(":strings"))
        }
        androidUnitTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.mockk)
        }
        matching { "Test" in it.name }.configureEach {
            languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
    }
}
