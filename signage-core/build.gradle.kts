// The signage players' wire types and the decision of what a screen shows.
//
// A copy of ChurchPresenter-Signage's :core, kept to its commit by hand, as the
// desktop keeps its own (see README.md here). Change it there first.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    kotlin("plugin.serialization") version "2.3.0"
    id("cp.detekt")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
}

dependencies {
    implementation(libs.kotlinx.serialization)

    // The desktop copy's tests that describe this older copy of the protocol.
    testImplementation(kotlin("test"))
}

// No coverage floor yet: this copy is older than the Signage repo's, and only half of the desktop
// copy's tests fit it (52% of instructions covered). Re-syncing from Signage brings its tests, and
// cp.test with them -- a separate change. Until then the suite runs, ungated.
tasks.test {
    useJUnitPlatform()
}
