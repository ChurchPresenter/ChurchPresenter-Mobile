plugins {
    id("cp.kmp-module")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization)
            implementation(libs.ktor.client.websockets)
            implementation(projects.coreModels)
            implementation(projects.diagnostics)
            implementation(projects.httpClient)
            implementation(projects.settings)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.websockets)
        }
    }
}

// Below cp.coverage-floors' 85% default only because Kotlin 2.5 (#132) puts throwOnFailure ahead
// of each suspend lambda's state switch, which JaCoCo (0.8.16 included) no longer filters as
// compiler-made. Same suite, same lines covered. Re-based with the owner's OK (2026-12-18), at the
// measured figure rounded down; remove when JaCoCo filters it.
// Measured: complexity 80.9 (85 or more on Kotlin 2.4).
extra["coverageFloors"] = mapOf(
    "COMPLEXITY" to "0.80",
)
