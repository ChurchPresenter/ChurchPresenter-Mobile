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
            api(project(":core-models"))
            api(project(":media-engine"))
            api(project(":standalone-engine"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.coil.compose)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization)
            implementation(project(":diagnostics"))
            implementation(project(":icons"))
            implementation(project(":shared-ui"))
            implementation(project(":song-chords"))
            implementation(project(":theme"))
        }
        getByName("mobileMain").dependencies {
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.websockets)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.appcompat)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.androidx.mediarouter)
            implementation(libs.play.cast.framework)
        }
        androidUnitTest.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.client.websockets)
            implementation(libs.mockk)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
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

// The web page's own files: src/commonMain/composeResources/files/present.
compose.resources {
    packageOfResClass = "com.church.presenter.churchpresentermobile.liveoutput"
    generateResClass = always
}

tasks.named<JacocoReport>("jacocoTestReport") {
    sourceDirectories.from("src/mobileMain/kotlin")
}

// The goldens are recorded on a Mac (AGENT.md). They assert nothing about behaviour, so every other run leaves them out.
val screenshotTestPackage = "com.church.presenter.churchpresentermobile.screenshot.*"

tasks.withType<AbstractTestTask>().configureEach {
    if (name != "screenshotTest") filter.excludeTestsMatching(screenshotTestPackage)
}

val recordScreenshots = providers.gradleProperty("record").isPresent

tasks.register<Test>("screenshotTest") {
    group = "verification"
    description = "Renders the screen in the room in every state and diffs it against the committed golden."

    val jvmTestCompilation = kotlin.targets.getByName("jvm").compilations.getByName("test")
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = jvmTestCompilation.output.allOutputs + (jvmTestCompilation.runtimeDependencyFiles ?: files())
    filter.includeTestsMatching(screenshotTestPackage)

    // Read inside the test JVM: set on the command line they would reach only the daemon.
    systemProperty("roborazzi.test.record", recordScreenshots.toString())
    systemProperty("roborazzi.test.verify", (!recordScreenshots).toString())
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
