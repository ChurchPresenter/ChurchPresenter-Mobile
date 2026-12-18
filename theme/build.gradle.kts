// The app's design tokens and the theme that provides them.
//
// Colors (light and dark), corner radii, typography, spacing, component sizes
// and elevation, from the "ChurchPresenter Mobile Components" design. A
// composable reads every one of them through the `AppTheme` object; see the
// "Design tokens" rule in AGENT.md.
//
// The package stays com.church.presenter.churchpresentermobile.ui.theme, so
// moving the files here changed no call site.
plugins {
    id("cp.kmp-module")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Targets, Android settings, detekt and coverage: cp.kmp-module (build-logic).
kotlin {
    sourceSets {
        commonMain.dependencies {
            // ThemeMode, which AppTheme takes, is plain data and lives in :core-models.
            api(project(":core-models"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            // api: callers use Color, Shape, Dp and TextStyle from the tokens directly,
            // and AppTheme sets up Material's own theme.
            api(libs.compose.ui)
            api(libs.compose.material3)
        }
        // The two tests that compose AppTheme need a Skia surface, which the
        // desktop JVM has and the js Karma runtime does not, so they live here.
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
        androidUnitTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
