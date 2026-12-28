plugins {
    id("cp.kmp-module")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.client.core)
            api(project(":core-models"))
            api(project(":settings"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.coil.compose)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization)
            implementation(libs.ktor.client.websockets)
            implementation(project(":composables"))
            implementation(project(":diagnostics"))
            implementation(project(":http-client"))
            implementation(project(":icons"))
            implementation(project(":shared-ui"))
            implementation(project(":strings"))
            implementation(project(":telemetry"))
            implementation(project(":theme"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.client.okhttp)
            implementation(project(":signage-core"))
        }
        androidUnitTest.dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.server.websockets)
            implementation(libs.ktor.server.netty)
            implementation(libs.ktor.network.tls.certificates)
            implementation(libs.mockk)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.websockets)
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
