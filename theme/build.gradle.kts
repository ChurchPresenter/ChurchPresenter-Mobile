// The app's design tokens and the theme that provides them.
//
// Colors (light and dark), corner radii, typography, spacing, component sizes
// and elevation, from the "ChurchPresenter Mobile Components" design. A
// composable reads every one of them through the `AppTheme` object; see the
// "Design tokens" rule in AGENT.md.
//
// The package stays com.church.presenter.churchpresentermobile.ui.theme, so
// moving the files here changed no call site.
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    id("cp.detekt")
    id("cp.kmp-coverage")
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
            implementation(libs.compose.foundation)
            // api: callers use Color, Shape, Dp and TextStyle from the tokens directly,
            // and AppTheme sets up Material's own theme.
            api(libs.compose.ui)
            api(libs.compose.material3)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        // The two tests that compose AppTheme need a Skia surface, which the
        // desktop JVM has and the js Karma runtime does not, so they live here.
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
        androidUnitTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

android {
    namespace = "com.church.presenter.churchpresentermobile.theme"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildTypes {
        getByName("debug") {
            // Runs the Android unit tests under the JaCoCo agent (see jacocoTestReport below).
            enableUnitTestCoverage = true
        }
    }
    testOptions {
        // Unmocked android.jar methods return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
}

// detekt: cp.detekt (build-logic), the same config, baseline and plugins as every module.

// ---------------------------------------------------------------------------
// Coverage (JaCoCo), set up as in :composeApp (see its build file for the why).
//
// Run:  ./gradlew :theme:jacocoTestReport :theme:jacocoTestCoverageVerification
// HTML: theme/build/reports/jacoco/jacocoTestReport/html/index.html
//
// Both runs are measured: jvmTest (every commonTest, plus the tests that compose
// AppTheme) and the Android unit tests (system light/dark detection). Nothing is
// excluded but generated code. Never lower a floor or add an exclusion to make
// this green: add tests (AGENT.md).
// ---------------------------------------------------------------------------
val jacocoGeneratedExcludes = listOf("**/ComposableSingletons*")
val jacocoClassesDir = layout.buildDirectory.dir("tmp/jacocoClasses")

// commonMain is compiled for both JVMs; JaCoCo refuses two different classes of one
// name, so the JVM tree claims shared code and Android adds only its own.
val jacocoClasses = tasks.register<Sync>("jacocoClasses") {
    group = "verification"
    description = "Merges the JVM and Android class trees into one set for JaCoCo to analyse."
    dependsOn("compileKotlinJvm", "compileDebugKotlinAndroid")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(layout.buildDirectory.dir("classes/kotlin/jvm/main")) {
        jacocoGeneratedExcludes.forEach { exclude(it) }
    }
    from(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
        jacocoGeneratedExcludes.forEach { exclude(it) }
    }
    into(jacocoClassesDir)
}

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Coverage for the theme, from the JVM and Android unit-test runs."
    dependsOn("testDebugUnitTest", "jvmTest", jacocoClasses)
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
                "jacoco/jvmTest.exec",
            )
        }
    )
    classDirectories.setFrom(fileTree(jacocoClassesDir))
    sourceDirectories.setFrom(files("src/commonMain/kotlin"))
    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
    }
}

// The floor is cp.kmp-coverage: 85% on all six counters.
