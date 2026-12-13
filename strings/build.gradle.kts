// Every user-facing string the app shows, in every language it ships.
//
// The Compose strings (src/commonMain/composeResources/values*/strings.xml) are
// read through the generated `Res` in package
// com.church.presenter.churchpresentermobile.strings. The few strings Android
// itself must read — the launcher label, app shortcuts, notification channels —
// stay Android resources (src/androidMain/res) and reach the app through
// resource merging; Kotlin refers to them as
// com.church.presenter.churchpresentermobile.strings.R.
//
// Non-string resources (the display page under files/, drawables) stay in
// :composeApp, which keeps its own Res for them.
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    iosArm64()
    iosSimulatorArm64()
    jvm()
    js { browser() }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            // api: callers use StringResource and stringResource() directly.
            api(libs.compose.components.resources)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.church.presenter.churchpresentermobile.strings"
    generateResClass = always
}

android {
    namespace = "com.church.presenter.churchpresentermobile.strings"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
