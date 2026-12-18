plugins {
    id("cp.kmp-module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.diagnostics)
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
        }
    }
}
