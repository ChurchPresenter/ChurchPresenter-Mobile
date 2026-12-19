// Bible file formats: reading Zefania, Beblia, USFX and other XML Bibles (zipped or not) and writing
// and reading the app's own .spb. Named after the desktop's :bible-formats.
//
// An engine module: pure parsing, no UI, no network, no storage. The packages stay
// `...churchpresentermobile.bibleimport` and `...library` (StoredZip, SpbParser), so moving the
// files here changed no call site. See AGENT.md here.
plugins {
    id("cp.kmp-module")
}

// Targets, Android settings, detekt and coverage: cp.kmp-module (build-logic).
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core-models"))
        }
    }
}
