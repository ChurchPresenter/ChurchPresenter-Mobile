import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("cp.kmp-module")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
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
            api(project(":core-models"))
            api(project(":media-engine"))
            api(project(":settings"))
            api(project(":standalone-engine"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.coil.compose)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
            implementation(project(":composables"))
            implementation(project(":desktop-media"))
            implementation(project(":diagnostics"))
            implementation(project(":file-store"))
            implementation(project(":icons"))
            implementation(project(":live-output"))
            implementation(project(":shared-ui"))
            implementation(project(":strings"))
            implementation(project(":theme"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.core)
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.serialization)
            implementation(libs.roborazzi.composeDesktop)
            implementation(project(":screenshot-fonts"))
        }
        matching { "Test" in it.name }.configureEach {
            languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
        jvmTest {
            languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi")
        }
    }
}

compose.resources {
    generateResClass = never
}

// The goldens are recorded on a Mac (AGENT.md). They assert nothing about behaviour, so every other run leaves them out.
val screenshotTestPackage = "com.church.presenter.churchpresentermobile.screenshot.*"

tasks.withType<AbstractTestTask>().configureEach {
    if (name != "screenshotTest") filter.excludeTestsMatching(screenshotTestPackage)
}

val recordScreenshots = providers.gradleProperty("record").isPresent
val compareScreenshots = providers.gradleProperty("compare").isPresent

tasks.register<Test>("screenshotTest") {
    group = "verification"
    description = "Renders the phone's own Media and Photos screens in every state and diffs them against the committed goldens."

    val jvmTestCompilation = kotlin.targets.getByName("jvm").compilations.getByName("test")
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = jvmTestCompilation.output.allOutputs + (jvmTestCompilation.runtimeDependencyFiles ?: files())
    filter.includeTestsMatching(screenshotTestPackage)

    // Read inside the test JVM: set on the command line they would reach only the daemon.
    systemProperty("roborazzi.test.record", recordScreenshots.toString())
    systemProperty("roborazzi.test.verify", (!recordScreenshots && !compareScreenshots).toString())
    systemProperty("roborazzi.test.compare", (!recordScreenshots).toString())
    systemProperty("roborazzi.output.dir", layout.buildDirectory.dir("outputs/roborazzi").get().asFile.path)

    // The goldens are the input when verifying, so an edited PNG re-runs the task.
    if (recordScreenshots) {
        outputs.upToDateWhen { false }
    } else {
        inputs.dir(layout.projectDirectory.dir("screenshots"))
            .withPropertyName("goldens")
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }
    maxParallelForks = 1
}
