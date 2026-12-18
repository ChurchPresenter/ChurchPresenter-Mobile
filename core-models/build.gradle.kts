// The app's plain data: what a song, a Bible verse, a schedule item, a slide, a canvas, a
// calendar entry or a report *is*, how each is written on the wire to the desktop, and the pure
// logic over them (splitting verses, breaking slides, placing canvas elements, CCLI dates).
// Named after the desktop's :core-models.
//
// A foundation module: it depends only on :song-chords and libraries. What touches storage,
// the network or a screen stays out -- AppSettings and what is saved through it are :settings'
// (still in :composeApp for now). The package stays `...churchpresentermobile.model`, so moving
// the files here changed no call site. See AGENT.md here.
plugins {
    id("cp.kmp-module")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":song-chords"))
            api(libs.kotlinx.serialization)
            api(libs.kotlinx.datetime)
        }
    }
}
