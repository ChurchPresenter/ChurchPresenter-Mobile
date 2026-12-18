import com.android.build.api.dsl.LibraryExtension
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

// A Kotlin Multiplatform library module: the app's five targets (Android, iOS, JVM, JS and wasmJs),
// the Android library settings, detekt, and JaCoCo held to the 85% floor -- what :theme's build file
// spelled out by hand. A module adds only its own dependencies, and `android { namespace }` is
// derived from its name.
//
// Coverage: commonMain compiles for both the JVM and Android; JaCoCo refuses two different classes
// of one name, so the JVM tree claims shared code and Android adds only its own. Both runs
// (`jvmTest`, `testDebugUnitTest`) are measured.
apply(plugin = "org.jetbrains.kotlin.multiplatform")
apply(plugin = "com.android.library")
apply(plugin = "cp.detekt")
apply(plugin = "cp.kmp-coverage")

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

extensions.configure<KotlinMultiplatformExtension> {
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

    sourceSets.getByName("commonTest").dependencies {
        implementation(catalog.findLibrary("kotlin-test").get())
    }
}

extensions.configure<LibraryExtension> {
    namespace = "com.church.presenter.churchpresentermobile." + project.name.replace("-", "")
    compileSdk = catalog.findVersion("android-compileSdk").get().requiredVersion.toInt()
    compileSdkMinor = catalog.findVersion("android-compileSdkMinor").get().requiredVersion.toInt()
    defaultConfig {
        minSdk = catalog.findVersion("android-minSdk").get().requiredVersion.toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildTypes {
        getByName("debug") {
            // Runs the Android unit tests under the JaCoCo agent.
            enableUnitTestCoverage = true
        }
    }
    testOptions {
        // Unmocked android.jar methods return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
}

val jacocoGeneratedExcludes = listOf("**/ComposableSingletons*")
val jacocoClassesDir = layout.buildDirectory.dir("tmp/jacocoClasses")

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
    description = "Coverage from the JVM and Android unit-test runs."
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
    sourceDirectories.setFrom(files("src/commonMain/kotlin", "src/androidMain/kotlin", "src/jvmMain/kotlin"))
    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
    }
}
