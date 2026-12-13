// The app's own icon assets: the home-screen shortcut icons and the
// splash/notification cross. The launcher icon and the TV banner (drawn from the
// launcher foreground) stay in :composeApp with the app's identity.
//
// They are Android resources, read by the system (shortcuts.xml, notifications),
// so this is a plain Android library that :composeApp's Android target depends
// on. Resource merging resolves the app's `@drawable/...` references as before;
// Kotlin refers to them as com.church.presenter.churchpresentermobile.icons.R.
//
// The Material icons drawn in Compose are not here — they come from
// androidx.compose.material.icons.
plugins {
    alias(libs.plugins.androidLibrary)
}

android {
    namespace = "com.church.presenter.churchpresentermobile.icons"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
}
