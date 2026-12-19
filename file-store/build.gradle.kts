plugins {
    id("cp.kmp-module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":diagnostics"))
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
        }
    }
}
