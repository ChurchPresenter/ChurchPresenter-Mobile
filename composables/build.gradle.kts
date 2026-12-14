// The app's shared components, from the "ChurchPresenter Mobile Components" design:
// buttons, fields, navigation, messages, dialogs, live status and progress, drawn
// from :theme's tokens and named as the desktop's :composables module names them.
//
// A component here knows nothing about the app: no models, view models or services,
// only what it is handed, and no text of its own (the caller passes every label).
// See composables/AGENT.md.
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.detekt)
    jacoco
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
            // api: every component is drawn from it, and callers theme their screens with it.
            api(project(":theme"))
            // The glyphs the components draw themselves: error, warning, back, menu.
            implementation(project(":icons"))
            implementation(libs.compose.components.resources)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        // Composing needs a Skia surface, which the desktop JVM has and the js Karma
        // runtime does not, so the component tests live here.
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}

// The module draws :icons' glyphs and carries no resources of its own, so it needs no
// generated Res class (which would otherwise be compiled, and counted, for nothing).
compose.resources {
    generateResClass = never
}

android {
    namespace = "com.church.presenter.churchpresentermobile.composables"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// The same detekt ruleset and baseline as :composeApp (see its build file).
detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    baseline = rootProject.file("config/detekt/baseline.xml")
    source.setFrom("src")
    parallel = true
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "11"
}

// ---------------------------------------------------------------------------
// Coverage (JaCoCo), over the jvmTest run, where every component test composes.
//
// Run:  ./gradlew :composables:jacocoTestReport :composables:jacocoTestCoverageVerification
// HTML: composables/build/reports/jacoco/jacocoTestReport/html/index.html
//
// Nothing is excluded but generated code. Never lower a floor or add an exclusion
// to make this green: add tests (AGENT.md).
// ---------------------------------------------------------------------------
jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Coverage for the components, from the JVM test run."
    dependsOn("jvmTest")
    executionData.setFrom(fileTree(layout.buildDirectory) { include("jacoco/jvmTest.exec") })
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("classes/kotlin/jvm/main")) { exclude("**/ComposableSingletons*") },
    )
    sourceDirectories.setFrom(files("src/commonMain/kotlin"))
    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
    }
}

// 85% on every counter, as for :theme.
val coverageFloors = mapOf(
    "INSTRUCTION" to "0.85",
    "BRANCH" to "0.85",
    "LINE" to "0.85",
    "COMPLEXITY" to "0.85",
    "METHOD" to "0.85",
    "CLASS" to "0.85",
)

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    group = "verification"
    description = "Fails the build when the components' coverage drops below the floors."
    dependsOn("jacocoTestReport")
    executionData.setFrom(tasks.named<JacocoReport>("jacocoTestReport").map { it.executionData })
    classDirectories.setFrom(tasks.named<JacocoReport>("jacocoTestReport").map { it.classDirectories })
    sourceDirectories.setFrom(tasks.named<JacocoReport>("jacocoTestReport").map { it.sourceDirectories })
    violationRules {
        rule {
            coverageFloors.forEach { (counterName, floor) ->
                limit {
                    counter = counterName
                    value = "COVEREDRATIO"
                    minimum = floor.toBigDecimal()
                }
            }
        }
    }
}
