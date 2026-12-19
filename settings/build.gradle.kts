// The app's settings: what the operator chose and where it is kept. `AppSettings` over a
// `SettingsStorage` (SharedPreferences on Android, NSUserDefaults on iOS, localStorage on the web,
// memory on the JVM test host), plus what is saved through it -- the app mode, the desktop's
// address. Named after the desktop's :settings.
//
// A foundation module: it depends on :core-models (the types it stores, ThemeMode among them) and
// :diagnostics (logging and the Android Context). The packages stay where they were in :composeApp, so
// moving the files here changed no call site. See AGENT.md here.
plugins {
    id("cp.kmp-module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(project(":core-models"))
            implementation(libs.kotlinx.serialization)
            implementation(project(":diagnostics"))
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
            implementation(project(":diagnostics"))
        }
    }
}
