plugins {
    id("cp.kmp-module")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.coreModels)
            api(projects.localContent)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
            implementation(projects.composables)
            implementation(projects.diagnostics)
            implementation(projects.icons)
            implementation(projects.sharedUi)
            implementation(projects.strings)
            implementation(projects.theme)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
        }
        jvmTest {
            languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi")
        }
    }
}

compose.resources {
    generateResClass = never
}
