// What every module may need to say what happened: the logger, crash reporting (Crashlytics and
// Sentry on Android, the Swift Crashlytics bridge on iOS, console stubs elsewhere), which failures
// it leaves out as ordinary connectivity, the platform basics (device name, UUIDs, opening a URL)
// and, on Android, the application Context those reach for. Named after the desktop's :diagnostics.
//
// A foundation module: it depends on nothing in this build. The packages stay where they were in
// :composeApp (`...churchpresentermobile` and `...churchpresentermobile.util`), so moving the files
// here changed no call site. The build's own facts (version, provenance) stay in the app, which
// generates them. See AGENT.md here.
plugins {
    id("cp.kmp-module")
}

kotlin {
    sourceSets {
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.crashlytics)
            implementation(libs.sentry.android)
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
        }
    }
}
