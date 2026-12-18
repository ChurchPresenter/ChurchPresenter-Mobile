// The app's icons, as vector drawable XML.
//
// src/commonMain/composeResources/drawable — every Material icon the app draws,
//   and only those. Read them with `vectorResource(IconsRes.drawable.ic_settings)`.
//   Each file carries the path data of the matching icon from Jetpack Compose's
//   material-icons 1.7.3 (Apache 2.0); outlined icons end in `_outlined`. To add
//   one, drop its vector XML here (Android Studio: New → Vector Asset, or a
//   Material Symbols download).
//
// src/androidMain/res/drawable — the icons Android itself reads: home-screen
//   shortcuts (shortcuts.xml) and the splash/notification cross. Resource merging
//   resolves the app's `@drawable/...` references; Kotlin refers to them as
//   com.church.presenter.churchpresentermobile.icons.R.
//
// The launcher icon and TV banner stay in :composeApp with the app's identity.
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
            // api: callers use DrawableResource and vectorResource() directly.
            api(libs.compose.components.resources)
            implementation(libs.compose.runtime)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.church.presenter.churchpresentermobile.icons"
    // Not `Res`: :composeApp has its own, and both are imported side by side.
    nameOfResClass = "IconsRes"
    generateResClass = always
}

android {
    namespace = "com.church.presenter.churchpresentermobile.icons"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
