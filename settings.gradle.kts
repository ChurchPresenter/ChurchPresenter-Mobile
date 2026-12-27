rootProject.name = "churchpresentermobile"

pluginManagement {
    // The convention plugins (`cp.*`): see build-logic/.
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":announcements")
include(":bible")
include(":bible-formats")
include(":bible-library")
include(":calendar")
include(":calendar-core")
include(":canvas")
include(":composables")
include(":contact")
include(":composeApp")
include(":core-models")
include(":desktop-link")
include(":desktop-media")
include(":detekt-rules")
include(":diagnostics")
include(":dictionary")
include(":file-store")
include(":http-client")
include(":icons")
include(":live-controls")
include(":live-output")
include(":local-content")
include(":local-media")
include(":media-engine")
include(":navigation")
include(":presentation-service")
include(":qa")
include(":qr-scanner")
include(":schedule")
include(":screenshot-fonts")
include(":settings")
include(":settings-pages")
include(":setup")
include(":shared-ui")
include(":signage-core")
include(":slides")
include(":song-chords")
include(":song-library")
include(":songs")
include(":standalone-engine")
include(":statistics")
include(":strings")
include(":telemetry")
include(":theme")
include(":tv")
include(":web")
