// The app's own UI helpers that several screens share and that depend on nothing in :composeApp:
// the screen header, empty state, toast host, scrollbar, adaptive layout, back handling, the photo
// and document pickers, the "new" badges and the test tags. Named after the desktop's :shared-ui.
//
// A foundation module, like the desktop's. The package stays `...churchpresentermobile.ui`, so
// moving the files here changed no call site. See AGENT.md here.
plugins {
    id("cp.kmp-module")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Targets, Android settings, detekt and coverage: cp.kmp-module (build-logic).
kotlin {
    sourceSets {
        commonMain.dependencies {
            // api, as on the desktop: callers see the same Res and the same components.
            api(project(":composables"))
            api(project(":icons"))
            api(project(":settings"))
            api(project(":strings"))
            implementation(project(":diagnostics"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
        // The tests that compose need a Skia surface, which the desktop JVM has and the js Karma
        // runtime does not, so they live here (as in :theme and :composables).
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
        jvmTest {
            languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi")
        }
        // MockK for what no seam reaches: the stub android.jar's ContentResolver, Cursor and Uri.
        androidUnitTest.dependencies {
            implementation(libs.mockk)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// Draws :icons' glyphs and :strings' text and has no resources of its own.
compose.resources {
    generateResClass = never
}
