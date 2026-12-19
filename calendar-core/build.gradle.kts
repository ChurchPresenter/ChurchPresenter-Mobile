plugins {
    id("cp.kmp-module")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.client.core)
            api(project(":core-models"))
            implementation(libs.cryptography.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.serialization.json)
            implementation(project(":diagnostics"))
            implementation(project(":file-store"))
            implementation(project(":http-client"))
            implementation(project(":settings"))
            implementation(project(":telemetry"))
        }
        androidUnitTest.dependencies {
            implementation(libs.cryptography.provider.jdk)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        jvmTest.dependencies {
            implementation(libs.cryptography.provider.jdk)
        }
    }
}
