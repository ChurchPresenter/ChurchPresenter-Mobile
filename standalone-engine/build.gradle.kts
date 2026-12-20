plugins {
    id("cp.kmp-module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core-models"))
            api(project(":desktop-link"))
            api(project(":local-content"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(project(":diagnostics"))
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
