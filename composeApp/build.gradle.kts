import java.io.File
import java.util.Properties
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    kotlin("plugin.serialization") version "2.3.0"
    alias(libs.plugins.googleServices)
    alias(libs.plugins.firebaseCrashlytics)
    jacoco
    alias(libs.plugins.detekt)
}

// ---------------------------------------------------------------------------
// Firebase placeholder for developers without the signing repo.
//
// The Google Services plugin fails the Android build outright when
// google-services.json is absent, so a fresh clone could not build at all
// without credentials most contributors have no reason to hold. This writes a
// stand-in when the file is missing, and leaves a real one (setup_signing.sh
// symlinks it from the signing repo) untouched.
//
// The shape matters as much as the presence: FirebaseInitProvider runs on every
// launch regardless of build type, and rejects a malformed key with "Please set
// a valid API key" *before any of our code runs* — an app that compiles and then
// dies on the splash screen. So the key here is the real 39-character format.
// Firebase then initialises against a project that does not exist and its calls
// fail quietly, which is what a developer build wants.
// ---------------------------------------------------------------------------
run {
    val googleServices = layout.projectDirectory.file("google-services.json").asFile
    if (!googleServices.exists()) {
        googleServices.writeText(
            """
            {
              "project_info": {
                "project_number": "000000000000",
                "project_id": "churchpresenter-placeholder",
                "storage_bucket": "churchpresenter-placeholder.appspot.com"
              },
              "client": [
                {
                  "client_info": {
                    "mobilesdk_app_id": "1:000000000000:android:0000000000000000000000",
                    "android_client_info": { "package_name": "com.church.presenter.churchpresentermobile" }
                  },
                  "oauth_client": [],
                  "api_key": [ { "current_key": "AIzaSy${"A".repeat(33)}" } ],
                  "services": { "appinvite_service": { "other_platform_oauth_client": [] } }
                }
              ],
              "configuration_version": "1"
            }
            """.trimIndent()
        )
        logger.warn(
            "[ChurchPresenter] No google-services.json — wrote a placeholder so the build can " +
            "run. Analytics, Crashlytics and push are inert. Run scripts/setup_signing.sh for the real one."
        )
    }
}

// ---------------------------------------------------------------------------
// Build provenance — mirrors the desktop app's helpers in ChurchPresenter's
// composeApp/build.gradle.kts.
//
// The app is open-source and hardcodes the live-map ping URL, so a fork built
// from source pings churchpresenter.org with a payload identical to an official
// install. Stamping the build's git origin and state lets the server tell them
// apart (see the build_channel column and api/ping.ts in the website repo).
// Attribution for honest forks, not authentication — anyone can patch these
// constants out. Every helper falls back rather than failing the build.
// ---------------------------------------------------------------------------

/**
 * Runs a git command, returning null when git is missing or exits non-zero.
 *
 * Uses providers.exec rather than ProcessBuilder: this project has the
 * configuration cache enabled, which forbids starting external processes at
 * configuration time. providers.exec is the supported route — Gradle tracks the
 * result as a configuration-cache input instead of rejecting it.
 *
 * stderr is captured separately and discarded, so git's "fatal: not a git
 * repository" never comes back looking like a real value.
 */
fun gitOutput(vararg args: String): String? {
    return try {
        val result = providers.exec {
            commandLine("git", *args)
            workingDir = rootProject.projectDir
            isIgnoreExitValue = true
        }
        if (result.result.get().exitValue != 0) null
        else result.standardOutput.asText.get().trim()
    } catch (_: Exception) { null }
}

// Matches the server's REPO_RE — anything else is stored as 'unknown' there, so
// there's no point sending it.
val repoSlugRegex = Regex("^[a-z0-9][a-z0-9._-]{0,38}/[a-z0-9][a-z0-9._-]{0,99}$")

/**
 * Parses a git remote URL down to a lowercase "owner/name" slug.
 *
 * Only the slug is ever sent — never the raw URL, which can embed credentials
 * (https://user:token@github.com/...). Handles https://, ssh:// and scp-style
 * (git@host:owner/name) remotes; anything else yields "unknown".
 */
fun parseRepoSlug(remoteUrl: String): String {
    val trimmed = remoteUrl.trim().removeSuffix(".git").trimEnd('/')
    if (trimmed.isEmpty()) return "unknown"
    val path = when {
        trimmed.contains("://") -> trimmed.substringAfter("://").substringAfter('/', "")
        trimmed.contains(':') -> trimmed.substringAfter(':')
        // A bare filesystem path is a local clone, not an identifiable remote.
        else -> return "unknown"
    }
    val parts = path.split('/').filter { it.isNotEmpty() }
    if (parts.size < 2) return "unknown"
    val slug = "${parts[parts.size - 2]}/${parts[parts.size - 1]}".lowercase()
    return if (repoSlugRegex.matches(slug)) slug else "unknown"
}

// Provenance is a property of the build, not of the target, so unlike
// isDebugBuild this needs no expect/actual — one generated file in commonMain
// serves Android, iOS and web alike.
//
// Only the two raw git facts are baked in here. Whether the build is a "release"
// is decided at runtime in BuildUtils.kt from the per-target isDebugBuild, which
// is far more reliable than guessing from Gradle task names across three
// different toolchains.
val generateProvenanceConfig by tasks.registering {
    val repoSlug = parseRepoSlug(gitOutput("remote", "get-url", "origin") ?: "")
    val commitHash = gitOutput("rev-parse", "--short=12", "HEAD") ?: "unknown"
    val hasGit = gitOutput("rev-parse", "--git-dir") != null
    val isDirty = !gitOutput("status", "--porcelain").isNullOrEmpty()
    val outputDir = layout.buildDirectory.dir("generated/provenance")

    // Git state can change with no file edit Gradle can see, so never cache.
    outputs.upToDateWhen { false }
    outputs.dir(outputDir)

    doLast {
        val dir = outputDir.get().asFile
            .resolve("com/church/presenter/churchpresentermobile/util")
        dir.mkdirs()
        dir.resolve("BuildProvenance.kt").writeText(
            """
            |package com.church.presenter.churchpresentermobile.util
            |
            |// Generated by the generateProvenanceConfig task — do not edit.
            |internal object BuildProvenance {
            |    const val REPO_SLUG = "$repoSlug"
            |    const val COMMIT_HASH = "$commitHash"
            |    const val HAS_GIT = $hasGit
            |    const val IS_DIRTY = $isDirty
            |}
            """.trimMargin()
        )
    }
}

// The website route the calendar relay's client key is fetched from, as the
// desktop app takes it (cp.app-provenance in the ChurchPresenter repo): kept out
// of the repository, from the CALENDAR_RELAY_CONFIG_URL GitHub Secret in CI, and
// locally from the environment or ~/.gradle/gradle.properties. Empty without it,
// and Remote Config's relay_config_url is then the only source. Only characters
// a URL needs survive, so nothing can break the generated source.
val generateRelayConfig by tasks.registering {
    val relayConfigUrl = (
        providers.environmentVariable("CALENDAR_RELAY_CONFIG_URL").orNull
            ?: providers.gradleProperty("CALENDAR_RELAY_CONFIG_URL").orNull
            ?: ""
        ).filter { it.isLetterOrDigit() || it in ":/.-_~?=&%" }
    val outputDir = layout.buildDirectory.dir("generated/relayconfig")
    inputs.property("relayConfigUrl", relayConfigUrl)
    outputs.dir(outputDir)

    doLast {
        val dir = outputDir.get().asFile
            .resolve("com/church/presenter/churchpresentermobile/util")
        dir.mkdirs()
        dir.resolve("BuildRelay.kt").writeText(
            """
            |package com.church.presenter.churchpresentermobile.util
            |
            |// Generated by the generateRelayConfig task — do not edit.
            |internal object BuildRelay {
            |    const val CALENDAR_RELAY_CONFIG_URL = "$relayConfigUrl"
            |}
            """.trimMargin()
        )
    }
}

// ---------------------------------------------------------------------------
// Static analysis (detekt) — same ruleset as the ChurchPresenter desktop app,
// whose config/detekt/detekt.yml this file mirrors verbatim. Keeping the two in
// step matters because the same people move between the repos: a rule that fails
// here and passes there (or the reverse) turns the gate into noise.
//
// Two of those rules are this project's own house rules from CODING_STANDARDS.md,
// now enforced rather than remembered: WildcardImport, and ForbiddenImport on
// `androidx.compose.material.*` (Material 2). The rule still exempts the icons
// package, to match the desktop config; the app's icons now come from :icons.
//
// Unlike the desktop's single jvmMain source set, `src` here covers every KMP
// source set at once — common, android, ios, js, wasmJs, mobile, web and the
// tests — so adding a target does not silently fall out of the analysis.
//
// Pre-existing findings are baselined in config/detekt/baseline.xml, so the gate
// fails only on NEW findings. Regenerate with `./gradlew :composeApp:detektBaseline`
// — but prefer fixing over re-baselining; the file exists to stop day one from
// being a 900-issue refactor, not to absorb new debt.
// ---------------------------------------------------------------------------
detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    baseline = rootProject.file("config/detekt/baseline.xml")
    source.setFrom("src")
    parallel = true
}

// JVM_11 here, against the desktop's 21 — this module compiles to Android's
// Java 11 target (see `compileOptions` below) and detekt has to agree with it.
tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "11"
    reports {
        html.required.set(true)
        xml.required.set(false)
        sarif.required.set(false)
        txt.required.set(false)
        md.required.set(false)
    }
}
tasks.withType<io.gitlab.arturbosch.detekt.DetektCreateBaselineTask>().configureEach {
    jvmTarget = "11"
}

// ---------------------------------------------------------------------------
// Code coverage (JaCoCo) — measured on the Android unit-test JVM, where the
// commonTest suite runs.
//
// Run:  ./gradlew :composeApp:jacocoTestReport
// HTML: composeApp/build/reports/jacoco/jacocoTestReport/html/index.html
//
// This is a Kotlin Multiplatform build, so there is no conventional test/main
// pair for the plugin's default report to attach to — hence an explicit task
// pointing at the Android debug compilation's own output.
// ---------------------------------------------------------------------------
jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Generated code only — there is no source behind it to cover. Nothing else is
// excluded: not the ui/viewmodel/util packages, not the platform expect/actual
// leaves, not @Composable functions. The figure this produces is coverage of the
// whole module, so it is low; that is the point. Raise it by adding tests, never
// by adding an exclusion.
val jacocoGeneratedExcludes = listOf(
    "**/ComposableSingletons*",
    "**/churchpresentermobile/composeapp/generated/resources/**",
)

val jacocoClassesDir = layout.buildDirectory.dir("tmp/jacocoClasses")

// Every class must come from exactly ONE tree. commonMain is compiled twice — once
// for Android, once for the JVM — and the two produce different bytecode under the
// same class name, which JaCoCo refuses to merge, failing the report outright with
// "Can't add different class with same name".
//
// Shared code is attributed to the JVM tree, because the JVM run is the one that
// executes the Compose UI tests as well as every commonTest. The Android tree
// contributes only what is genuinely Android-only — androidMain's pickers, Firebase
// wrappers and platform actuals — which the Android unit tests are the only run to
// touch. `DuplicatesStrategy.EXCLUDE` does exactly that: the first spec to claim a
// path keeps it, so listing the JVM tree first drops the Android copy of anything
// shared. Nothing is excluded from the measurement — every class still appears
// once.
//
// Why a staging COPY rather than a filtered file tree: the exclusion has to be
// computed from what the JVM compilation actually produced, and a `Provider.map`
// that walks that directory is evaluated before the compile task has run on a clean
// build (it stores into the configuration cache entry). The list then came out
// EMPTY, nothing was excluded from the Android tree, and every shared class was
// added twice — green on a warm build directory, and a hard failure on CI, which is
// always cold. A task cannot run before its dependencies, so the merge below is
// correct whatever state the build directory starts in.
val jacocoClasses = tasks.register<Sync>("jacocoClasses") {
    group = "verification"
    description = "Merges the JVM and Android class trees into one set for JaCoCo to analyse."
    dependsOn("compileKotlinJvm", "compileDebugKotlinAndroid")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(layout.buildDirectory.dir("classes/kotlin/jvm/main")) {
        jacocoGeneratedExcludes.forEach { exclude(it) }
    }
    from(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
        jacocoGeneratedExcludes.forEach { exclude(it) }
    }
    into(jacocoClassesDir)
}

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Coverage for the app's own code, from the Android unit-test run."
    dependsOn("testDebugUnitTest", "jvmTest", jacocoClasses)

    // Both JVM test runs: the Android unit tests, and the desktop-JVM Compose UI
    // tests. Adding the second WIDENS what is measured — it is the opposite of an
    // exclusion, and the rule in AGENT.md about never narrowing the figure stands.
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
                "jacoco/jvmTest.exec",
            )
        }
    )

    // The ONE exclusion, added on the owner's explicit instruction (2026-09-07)
    // and scoped as narrowly as it can be.
    //
    // MainActivity is `registerForActivityResult`, `enableEdgeToEdge`,
    // `super.onCreate`, `setContent`, `checkSelfPermission` — framework calls
    // that need a real Activity, which means an emulator, which AGENT.md rules
    // out. Nothing about it can be asserted from a unit test.
    //
    // What it DECIDED was pulled out first rather than excluded along with it:
    // `deepLinkToHandle` and `shortcutTab` live in MainActivityKt, are covered
    // by MainActivityIntentsTest, and are deliberately NOT matched here — the
    // pattern names the class and its inner classes only. If logic ever moves
    // back into the Activity, it disappears from the figure silently, so keep
    // extracting rather than widening this.
    classDirectories.setFrom(
        fileTree(jacocoClassesDir) {
            exclude("**/MainActivity.class", "**/MainActivity\$*.class")
        }
    )
    sourceDirectories.setFrom(
        files(
            "src/commonMain/kotlin",
            "src/androidMain/kotlin",
            "src/mobileMain/kotlin",
            "src/jvmMain/kotlin",
        ),
    )

    // A filtered run measures only what it ran, so the number would be nonsense.
    // Resolved at configuration time: reading `gradle` from inside onlyIf captures
    // the Project, which the configuration cache refuses to serialize.
    val isFilteredRun = gradle.startParameter.taskRequests.any { request ->
        request.args.any { it == "--tests" }
    }
    onlyIf { !isFilteredRun }

    reports {
        html.required.set(true)
        xml.required.set(true)   // for CI / coverage services
        csv.required.set(false)
    }

    // JaCoCo writes the files it reports on and never removes the ones it doesn't, so
    // a page for a class since renamed or excluded stays on disk at 0% for anyone who
    // opens it directly. The XML is one file and is overwritten in place; only the
    // HTML tree needs clearing.
    // deleteRecursively() on the resolved File rather than Project.delete(): the
    // latter is a Gradle script object reference, which the configuration cache
    // cannot serialize.
    val htmlReportDir = layout.buildDirectory.dir("reports/jacoco/jacocoTestReport/html")
    doFirst { htmlReportDir.get().asFile.deleteRecursively() }

    finalizedBy("printCoverageLink")
}

// The project's coverage floors, one per counter.
//
// Set at the measured figure minus two points, capped at 0.85 — a ratchet, not a
// target: it stops a change quietly undoing coverage that already exists, while
// leaving room for an honest refactor that moves a few lines around.
//
// Raising these as coverage rises is the intended direction. Lowering one, or
// widening the report's class directories to make a build green, is the thing
// AGENT.md forbids without the owner saying so.
//
// Declared here rather than inline in the rule so `coverageFloors` below can print
// the same numbers the verification task enforces: the pull-request comment quotes
// this map, so a cap shown there is a cap that is actually gating.
// Whole percentages, set by one rule: 85 where the measured figure has reached
// it, and otherwise the measured figure rounded down to the next whole percent
// below itself. 85 is the ceiling on the FLOOR, not on the ambition — coverage
// above it is welcome, it simply does not ratchet the gate any higher.
//
// Measured when set (2026-09-07): instruction 90.4, branch 80.0, line 93.1,
// complexity 78.2, method 85.2, class 91.5.
val coverageFloors = mapOf(
    "INSTRUCTION" to "0.85",
    "BRANCH" to "0.80",
    "LINE" to "0.85",
    "COMPLEXITY" to "0.79",
    "METHOD" to "0.85",
    "CLASS" to "0.85",
)

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    group = "verification"
    description = "Fails the build when coverage drops below the floors."
    dependsOn("jacocoTestReport")
    executionData.setFrom(tasks.named<JacocoReport>("jacocoTestReport").map { it.executionData })
    classDirectories.setFrom(tasks.named<JacocoReport>("jacocoTestReport").map { it.classDirectories })
    sourceDirectories.setFrom(tasks.named<JacocoReport>("jacocoTestReport").map { it.sourceDirectories })

    violationRules {
        rule {
            coverageFloors.forEach { (counterName, floor) ->
                limit {
                    counter = counterName
                    value = "COVEREDRATIO"
                    minimum = floor.toBigDecimal()
                }
            }
        }
    }
}

// The configured floors as CSV — FLOOR,<module>,<counter>,<minimum> — which is the
// shape the coverage comment in .github/workflows/tests.yml reads, and the same one
// the desktop app's `coverageFloors` prints.
tasks.register("coverageFloors") {
    group = "verification"
    description = "Prints the configured JaCoCo floors as CSV."
    val moduleName = project.name
    val floors = coverageFloors
    doLast {
        floors.forEach { (counterName, floor) ->
            println("FLOOR,$moduleName,$counterName,$floor")
        }
    }
}

// Prints the headline numbers and a clickable file:// link so the report doesn't have to be hunted
// for under build/. Ported from the desktop app's `printCoverageLink`, and reads the same
// JaCoCo XML schema.
//
// Deliberately a SEPARATE task rather than a doLast on jacocoTestReport: a doLast is skipped when the
// report is UP-TO-DATE, so re-running `check` would silently print nothing. This task declares no
// outputs, so it never goes up-to-date and always prints.
tasks.register("printCoverageLink") {
    val reportDir = layout.buildDirectory.dir("reports/jacoco/jacocoTestReport")
    // The Android unit-test run is the one JaCoCo measures, so it is the run whose test counts
    // belong next to the coverage figure. The jsBrowserTest and wasmJsBrowserTest suites cover
    // the same code but produce no coverage data — quoting their totals here would credit the
    // percentage to tests that did not produce it.
    val testResultsDir = layout.buildDirectory.dir("test-results/testDebugUnitTest")
    // Where to append the run's summary block, resolved at CONFIGURATION time from a property the
    // CI client passes in — not from this process's environment. `System.getenv` here reads the
    // Gradle DAEMON's environment, which is frozen when the daemon starts, while GITHUB_STEP_SUMMARY
    // is a fresh temp file PER STEP that the runner reads and discards when that step ends. A daemon
    // started by an earlier step would therefore append to a file belonging to a step that had
    // already finished — written successfully, read by nobody. (This bit the desktop app on a real
    // run; the fix is ported here before it can happen rather than after.)
    //
    // A `-P` property travels with each individual invocation, so it is the live path every time.
    // The environment stays as the fallback for anyone running the task by hand.
    val stepSummaryPath = providers.gradleProperty("stepSummary")
        .orElse(providers.environmentVariable("GITHUB_STEP_SUMMARY"))
        .orNull
    doLast {
        val dir = reportDir.get().asFile
        val htmlIndex = dir.resolve("html/index.html")
        if (!htmlIndex.exists()) return@doLast

        // Each per-suite TEST-*.xml carries its own totals on the root <testsuite> tag; sum them
        // for the whole-run figure, since Gradle writes no combined summary of its own.
        val testSummary = runCatching {
            val suiteAttrs = Regex("""tests="(\d+)" skipped="(\d+)" failures="(\d+)" errors="(\d+)"""")
            val files = testResultsDir.get().asFile.listFiles { f -> f.name.endsWith(".xml") }
            if (files.isNullOrEmpty()) return@runCatching null
            var tests = 0; var skipped = 0; var failures = 0; var errors = 0
            files.forEach { file ->
                val match = suiteAttrs.find(file.readText().lineSequence().take(2).joinToString("\n"))
                    ?: return@forEach
                tests += match.groupValues[1].toInt()
                skipped += match.groupValues[2].toInt()
                failures += match.groupValues[3].toInt()
                errors += match.groupValues[4].toInt()
            }
            "$tests run, ${failures + errors} failed, $skipped skipped"
        }.getOrNull()

        // Regex rather than a DOM parse: the JaCoCo XML declares an external DTD, which a
        // DocumentBuilder tries to resolve over the network. The report-wide totals are the LAST
        // <counter> of each type in the document (they appear per-package/-class first, then once
        // more on the closing </report> element), so the final match per type is the overall figure.
        val lines = runCatching {
            val xml = dir.resolve("jacocoTestReport.xml")
            if (!xml.exists()) return@runCatching null
            val text = xml.readText()
            // Order matches the JaCoCo HTML overview table's own column order.
            val labels = listOf(
                "INSTRUCTION" to "instructions",
                "BRANCH" to "branches",
                "LINE" to "lines",
                "COMPLEXITY" to "complexity",
                "METHOD" to "methods",
                "CLASS" to "classes",
            )
            labels.mapNotNull { (type, label) ->
                val last = Regex("""<counter type="$type" missed="(\d+)" covered="(\d+)"/>""")
                    .findAll(text).lastOrNull() ?: return@mapNotNull null
                val missed = last.groupValues[1].toInt()
                val covered = last.groupValues[2].toInt()
                val total = covered + missed
                if (total == 0) null
                else "%.1f%% of %s (%d/%d)".format(100.0 * covered / total, label, covered, total)
            }
        }.getOrNull()

        val summaryLines = buildList {
            if (testSummary != null) add("Tests:    $testSummary")
            if (lines != null) {
                add("Coverage:")
                lines.forEach { add("  $it") }
            }
        }

        logger.lifecycle("")
        summaryLines.forEach { logger.lifecycle(it) }
        // The HTML tree only exists on the machine that produced it. On a CI runner it is deleted
        // with the workspace when the job ends, so the line is noise there — a `file://` path
        // pointing at a directory the reader has no way to open. Printed locally, skipped in CI.
        //
        // Three slashes: File.toURI() yields "file:/path", which many terminals refuse to linkify.
        if (System.getenv("GITHUB_ACTIONS") != "true") {
            logger.lifecycle("Report:   file://${htmlIndex.absolutePath}")
        }

        // Also put it on the run's summary page. The numbers otherwise land in the middle of the
        // job log; the step summary is the page a reviewer actually opens from a pull request.
        // Best-effort — a coverage print must never fail a build.
        stepSummaryPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching {
                File(path).appendText(
                    buildString {
                        appendLine("### Unit test coverage")
                        appendLine()
                        appendLine("```")
                        summaryLines.forEach { appendLine(it) }
                        appendLine("```")
                        appendLine()
                    }
                )
            }
        }
    }
}

// Every test runs on the Android unit-test JVM: kotlinx's Dispatchers.setMain()
// supplies the main dispatcher Android itself does not. No test is filtered out.
//
// Three classes used to be, because they created a ViewModel inside runVmTest and
// never cancelled its viewModelScope — a coroutine could then resume after
// resetMain() and fail an unrelated later test with "Dispatchers.Main was accessed
// when the platform dispatcher was absent". They now tearDown(vm) in a finally,
// which is what any new ViewModel test should do (see testutil/CoroutineTest.kt).
tasks.withType<Test>().configureEach {
    filter {
        isFailOnNoMatchingTests = false
    }
    // A failure prints its message and stack, not just "AssertionError at Assert.java:89":
    // CI keeps no test results, so the log is the only place a failure can be read, and the
    // short form named only the line a test starts on — which sent a fix after the wrong
    // assertion in CanvasSelectingGesturesTest.
    testLogging {
        exceptionFormat = TestExceptionFormat.FULL
        showCauses = true
        showStackTraces = true
    }
}

// The Compose UI tests in the ui package need a Skia surface, and two of the
// runtimes commonTest compiles for cannot provide one — the Android unit-test JVM
// has no Activity to host a composition, and the legacy js Karma runtime ships no
// skiko. Excluding them from those two runs is NOT a coverage exclusion: they run
// in full on jvmTest, which is a run JaCoCo measures, and again on
// wasmJsBrowserTest.
val composeUiTestPackage = "com.church.presenter.churchpresentermobile.ui.*"

// UI tests that drive a real ViewModel through a mocked HTTP round-trip. On a JVM
// the request completes on real threads; the wasm runtime is single-threaded, so
// the coroutine cannot finish inside the Compose test clock's virtual time and
// every await times out. They run in full on jvmTest — the run JaCoCo measures —
// so this costs no coverage and no assertion, only a duplicate run.
val viewModelBackedUiTests = listOf(
    "com.church.presenter.churchpresentermobile.ui.LearnSectionTest",
    "com.church.presenter.churchpresentermobile.ui.ScheduleDrawerTest",
    "com.church.presenter.churchpresentermobile.ui.ScheduleDrawerRowTest",
    "com.church.presenter.churchpresentermobile.ui.StatusScreenTest",
    "com.church.presenter.churchpresentermobile.ui.SongsTableTest",
    "com.church.presenter.churchpresentermobile.ui.DictionaryListTest",
    "com.church.presenter.churchpresentermobile.ui.DictionaryReferenceFilterTest",
    "com.church.presenter.churchpresentermobile.ui.PicturesGridTest",
    "com.church.presenter.churchpresentermobile.ui.PicturesActionsTest",
    "com.church.presenter.churchpresentermobile.ui.PresentationListTest",
    "com.church.presenter.churchpresentermobile.ui.PresentationActionsTest",
    "com.church.presenter.churchpresentermobile.ui.QAAdminScreenTest",
    "com.church.presenter.churchpresentermobile.ui.SettingsStatusDialogTest",
    "com.church.presenter.churchpresentermobile.ui.BibleTabTest",
    "com.church.presenter.churchpresentermobile.ui.bibles.BiblesScreenTest",
    "com.church.presenter.churchpresentermobile.ui.bibles.BibleTabEntryTest",
    // The shell test composes the WHOLE app, which starts a real status check
    // and waits for it. On the single-threaded wasm runtime that request cannot
    // complete inside the Compose test clock, so the wait can only expire.
    "com.church.presenter.churchpresentermobile.ui.AppShellTest",
    "com.church.presenter.churchpresentermobile.ui.standalone.LocalMediaScreenTest",
    // Go Live encodes the canvas frame on a worker thread and waits for the engine
    // to show it — work the single-threaded wasm runtime cannot finish in the test clock.
    "com.church.presenter.churchpresentermobile.ui.canvas.CanvasGoLiveTest",
)

// configureEach on the supertype rather than tasks.named: the Android unit-test
// tasks are not registered yet at this point in configuration, so naming
// testDebugUnitTest directly fails with "Task with name ... not found".
// Screenshot tests are a JVM-only affair (they need Skia and a golden file on
// disk), and they are slow and assert nothing about behaviour, so no ordinary
// test run should pay for them — including jvmTest, the run JaCoCo measures.
// `screenshotTest` below is the only task that runs them.
val screenshotTestPackage = "com.church.presenter.churchpresentermobile.screenshot.*"

// The store/website images are produced by the same machinery but are NOT a
// test: nothing diffs them, and they are meant to change whenever the app
// looks better. Kept out of every run including screenshotTest, and produced
// on demand by `marketingScreenshots` below. A pattern, not a class: the phone
// set and the tablet set are two classes, and a third device would be a third.
val marketingTestClass = "com.church.presenter.churchpresentermobile.screenshot.*MarketingScreenshotTest"

// configureEach on the supertype rather than tasks.named: the Android unit-test
// tasks are not registered yet at this point in configuration, so naming
// testDebugUnitTest directly fails with "Task with name ... not found".
tasks.withType<AbstractTestTask>().configureEach {
    if (name == "testDebugUnitTest" || name == "jsBrowserTest") {
        filter.excludeTestsMatching(composeUiTestPackage)
    }
    if (name == "wasmJsBrowserTest") {
        viewModelBackedUiTests.forEach { filter.excludeTestsMatching(it) }
    }
    // The screenshot package is off-limits to every ordinary run. Note that
    // `marketingScreenshots` lives in that same package, so it has to be spared
    // this too — excluding the package there left the task matching nothing and
    // "succeeding" in silence, having written not one image.
    if (name != "screenshotTest" && name != "marketingScreenshots") {
        filter.excludeTestsMatching(screenshotTestPackage)
    }
    // …and the marketing class is off-limits to everything except its own task,
    // screenshotTest included: it is not a golden and must never be verified.
    if (name != "marketingScreenshots") {
        filter.excludeTestsMatching(marketingTestClass)
    }
}

// ---------------------------------------------------------------------------
// Screenshot tests (Roborazzi, on the JVM target)
//
//   ./gradlew :composeApp:screenshotTest -Precord   → (re)write the goldens
//   ./gradlew :composeApp:screenshotTest            → verify against them
//
// A second Test task over the SAME jvm test compilation, rather than a source
// set or module of its own: the screenshot tests build their subjects out of the
// harnesses the behavioural UI tests already use, and a split would either
// duplicate those or export them.
//
// Roborazzi decides what to do from system properties read inside the test JVM —
// passing -Droborazzi.test.record on the command line sets it on the Gradle
// daemon, where the test runner never sees it, and every capture then silently
// does nothing. They are forwarded explicitly here.
//
// Goldens live in composeApp/screenshots and are committed: a screenshot test is
// a diff against a reviewed image, so the image has to be in the review.
// ---------------------------------------------------------------------------
val recordScreenshots = providers.gradleProperty("record").isPresent

tasks.register<Test>("screenshotTest") {
    group = "verification"
    description = "Renders every composable in the screenshot suite and diffs it against the committed golden."

    val jvmTestCompilation = kotlin.targets.getByName("jvm").compilations.getByName("test")
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = jvmTestCompilation.output.allOutputs + (jvmTestCompilation.runtimeDependencyFiles ?: files())

    filter.includeTestsMatching(screenshotTestPackage)

    systemProperty("roborazzi.test.record", recordScreenshots.toString())
    systemProperty("roborazzi.test.verify", (!recordScreenshots).toString())
    // compare alongside verify: verify is what fails the build, compare is what
    // writes the side-by-side image that shows a reviewer WHAT moved.
    systemProperty("roborazzi.test.compare", (!recordScreenshots).toString())
    // Where a failed comparison writes its actual/diff images. The goldens
    // themselves are addressed by the test, not by this.
    systemProperty("roborazzi.output.dir", layout.buildDirectory.dir("outputs/roborazzi").get().asFile.path)

    // The goldens are this task's real input in verify mode, and nothing else
    // tells Gradle so: the class files are unchanged when someone edits or
    // deletes a PNG, so without this the task goes UP-TO-DATE and the run that
    // was supposed to catch the difference does not happen at all. (Observed:
    // a golden swapped for a completely different image still "passed", in
    // 442ms, because the task never started.)
    //
    // In record mode they are the OUTPUT instead, and re-recording is always
    // what was asked for, so the check is simply switched off.
    if (recordScreenshots) {
        outputs.upToDateWhen { false }
    } else {
        inputs.dir(layout.projectDirectory.dir("screenshots"))
            .withPropertyName("goldens")
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }

    // Rendering is single-threaded per test and the images are compared in
    // memory; forking further JVMs costs more than it saves.
    maxParallelForks = 1
}

// ---------------------------------------------------------------------------
// Store and website images
//
//   ./gradlew :composeApp:marketingScreenshots
//
// Writes composeApp/marketing/<device>/<screen>__light.png and __dark.png —
// one image per screen per device, at the device's own resolution:
//
//   phone/   1080x2340  the iPhone and Play phone slots
//   tablet/  2560x1600  Play's 7" and 10" tablet slots (landscape)
//   ipad/    2732x2048  App Store Connect's 13" iPad slot (landscape)
//
// Always records and never verifies: these are pictures of the app, not
// golden files. Nothing compares them, so a redesign simply produces better
// ones, and re-running is always what was meant — hence no up-to-date check.
// ---------------------------------------------------------------------------
tasks.register<Test>("marketingScreenshots") {
    group = "documentation"
    description = "Renders one store/website image per screen and device into composeApp/marketing/."

    val jvmTestCompilation = kotlin.targets.getByName("jvm").compilations.getByName("test")
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = jvmTestCompilation.output.allOutputs + (jvmTestCompilation.runtimeDependencyFiles ?: files())

    filter.includeTestsMatching(marketingTestClass)

    systemProperty("roborazzi.test.record", "true")
    systemProperty("roborazzi.test.verify", "false")
    systemProperty("roborazzi.test.compare", "false")

    outputs.upToDateWhen { false }
    maxParallelForks = 1

    // Resolved at CONFIGURATION time: reading `layout` from inside doLast
    // captures the Project, which the configuration cache refuses to serialize
    // — the same trap the JaCoCo report task documents above.
    val marketingDir = layout.projectDirectory.dir("marketing").asFile.path
    doLast {
        logger.lifecycle("")
        logger.lifecycle("Store images: file://$marketingDir")
    }
}

// ---------------------------------------------------------------------------
// Generates the actual isDebugBuild for the JS/WasmJs targets (webMain), since
// neither has a runtime debug flag analogous to Android's BuildConfig.DEBUG.
// Mirrors the desktop app's generateBuildConfig task: dev-vs-prod is inferred
// from which Gradle task was requested. Every relevant JS/Wasm compile task
// literally contains "Development" or "Production" (e.g.
// compileDevelopmentExecutableKotlinJs vs compileProductionExecutableKotlinJs),
// except the CI distribution tasks (jsBrowserDistribution/wasmJsBrowserDistribution,
// used by .github/workflows/web-deploy.yml) which build the production executable
// under the hood without saying "production" in the task name itself — hence the
// extra "distribution" check.
// ---------------------------------------------------------------------------
val generateWebBuildConfig by tasks.registering {
    val isRelease = gradle.startParameter.taskNames.any { task ->
        val t = task.lowercase()
        t.contains("production") || t.contains("distribution")
    }
    val outputDir = layout.buildDirectory.dir("generated/webbuildconfig")
    // isRelease depends on the requested task names, not on any tracked file input,
    // so Gradle's normal up-to-date check can't detect when it needs to rerun —
    // always re-run (same as desktop's generateBuildConfig task).
    outputs.upToDateWhen { false }
    outputs.dir(outputDir)

    doLast {
        val dir = outputDir.get().asFile
            .resolve("com/church/presenter/churchpresentermobile/util")
        dir.mkdirs()
        dir.resolve("WebBuildUtils.kt").writeText(
            """
            |package com.church.presenter.churchpresentermobile.util
            |
            |actual val isDebugBuild: Boolean = ${!isRelease}
            """.trimMargin()
        )
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    // Extend the default hierarchy with a "web" intermediate source set shared
    // by JS and WasmJS targets.  Using the hierarchy-template API (instead of
    // manual dependsOn calls on jsMain / wasmJsMain) is required in Kotlin 2.x:
    // explicit dependsOn edges on those source sets suppress the default
    // hierarchy template entirely, which disconnects iosMain from all iOS
    // compilations and causes "no actual declaration for Native" errors.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("web") {
                withJs()
                withWasmJs()
            }
            // Android + iOS share everything that needs real device APIs the
            // browser has no analogue for — chiefly the standalone presenter's
            // embedded HTTP/WebSocket server. One Ktor CIO implementation
            // serves both (JVM artifact on Android, Kotlin/Native on iOS).
            group("mobile") {
                withAndroidTarget()
                withIos()
            }
        }
    }

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            freeCompilerArgs += listOf("-Xbinary=bundleId=com.church.presenter.churchpresentermobile")
        }
    }

    // A desktop JVM target that ships no app.
    //
    // It exists so the Compose UI tests can run on a JVM that JaCoCo can see.
    // The wasmJs suite proves the same behaviour but compiles to WebAssembly and
    // runs in headless Chrome, so it produces no coverage data at all — the ui
    // package read 0% across 2,107 lines while 300+ UI tests passed against it.
    // Its actuals in jvmMain are the same deliberate stubs the web target
    // carries; nothing here is reachable by a user.
    jvm()

    js {
        browser {
            // Headless Chrome so `jsBrowserTest` runs the commonTest suite on CI
            // (and locally) without a visible browser window.
            testTask {
                useKarma { useChromeHeadless() }
            }
        }
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            // Same headless Chrome as the js target above. Without it this target
            // opens a real browser window on the developer's desktop whenever a
            // task reaches its tests — `check` and `allTests` both do.
            testTask {
                useKarma { useChromeHeadless() }
            }
        }
        binaries.executable()
    }

    sourceSets {
        // NOTE: webMain is created automatically by the applyDefaultHierarchyTemplate
        // call above — do NOT add dependsOn(webMain) to jsMain or wasmJsMain here.

        // Provides the actual isDebugBuild for both JS and WasmJs from one generated
        // file (see generateWebBuildConfig above) — an actual declared on this shared
        // intermediate source set satisfies the expect for both leaf targets. "web" is
        // a custom hierarchy-template group (not a built-in name like jsMain/androidMain),
        // so it has no typesafe accessor — look it up by name instead.
        getByName("webMain") {
            kotlin.srcDir(generateWebBuildConfig.map { layout.buildDirectory.dir("generated/webbuildconfig") })
            dependencies { implementation(libs.cryptography.provider.webcrypto) }
        }

        // Build provenance for the live-map ping (see generateProvenanceConfig
        // above). Unlike isDebugBuild this is target-independent, so it lives in
        // commonMain and every target compiles the same generated file.
        commonMain {
            kotlin.srcDir(generateProvenanceConfig.map { layout.buildDirectory.dir("generated/provenance") })
            // The calendar relay's key route, from the build's secrets (see generateRelayConfig).
            kotlin.srcDir(generateRelayConfig.map { layout.buildDirectory.dir("generated/relayconfig") })
        }

        getByName("mobileMain").dependencies {
            // Embedded presentation server — standalone mode only.
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.websockets)
        }

        jsMain.dependencies {
            implementation(libs.ktor.client.js)
        }


        androidMain.dependencies {
            implementation(project(":signage-core"))
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.cryptography.provider.jdk)
            implementation(libs.androidx.core.splashscreen)
            // Animates a GIF backdrop; without it Coil draws only the first frame.
            implementation(libs.coil.gif)
            // Firebase — BOM version is enforced via the top-level dependencies block
            implementation(libs.firebase.crashlytics)
            implementation(libs.firebase.messaging)
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.config)
            implementation(libs.firebase.inappmessaging)
            implementation(libs.sentry.android)
            implementation(libs.play.review)
            implementation(libs.play.app.update)
            // QR code scanner — built into the app, no Play Services: CameraX for the camera,
            // ZXing to decode
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.zxing.core)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.ios)
            implementation(libs.cryptography.provider.apple)
            // CommonCrypto (the provider above) has no AES-GCM, which the calendar relay seals with:
            // without CryptoKit an enrolled iPhone could not open its key and crashed on its first
            // sync (CHURCH-PRESENTER-MOBILE-28). Both register, and the default provider asks
            // CryptoKit first, then CommonCrypto for what CryptoKit lacks.
            implementation(libs.cryptography.provider.cryptokit)
        }
        commonMain.dependencies {
            // Every user-facing string, in every locale (see strings/build.gradle.kts).
            implementation(project(":strings"))
            implementation(libs.cryptography.core)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            // The app's icons as vector XML (see icons/build.gradle.kts).
            implementation(project(":icons"))
            // Design tokens and AppTheme (see theme/build.gradle.kts).
            implementation(project(":theme"))
            // The shared components, restyled Material3 (see composables/AGENT.md).
            implementation(project(":composables"))
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.websockets)
            // QR generation for the standalone display URL (QrScanButton only scans).
            implementation(libs.qrose)
            implementation(libs.kotlinx.serialization)
            // Calendar maths for the CCLI report: local-date ranges, month buckets, labels.
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.compose.ui.test)
        }
        // MockK, on the Android unit-test JVM only.
        //
        // Unit tests compile against the stub android.jar, where every method is
        // replaced by one returning a default. That leaves the framework classes
        // this app actually depends on — PowerManager, WifiManager, RemoteMessage
        // — inert *and* final, so they cannot be faked by hand. MockK's inline
        // mock maker can, which is what makes the wake-lock and push paths
        // testable without an emulator.
        //
        // Unlike Robolectric (see AGENT.md — never add it) MockK instruments only
        // the classes it is asked to mock, so the code under test is still seen by
        // JaCoCo and still reports its real coverage.
        androidUnitTest.dependencies {
            implementation(libs.mockk)
        }
        // Compose UI tests, on the wasmJs browser target only.
        //
        // They need a Skia surface. The js (legacy) Karma runtime does not load
        // skiko, so running them there fails with
        // "org_jetbrains_skia_Surface__1nMakeRasterN32Premul is not defined";
        // the wasmJs target ships skiko with the test bundle and runs them as-is.
        // Kept out of commonTest for exactly that reason — jsBrowserTest, the main
        // gate, must not pick them up. Run with :composeApp:wasmJsBrowserTest.
        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            // The calendar relay's AES-GCM: one API in commonMain, the platform's own crypto behind it.
            implementation(libs.cryptography.provider.jdk)
        }
        // Compose UI tests live in commonTest with the rest of the suite, and need
        // a Skia surface to run on.
        //
        // Two of the runtimes commonTest compiles for cannot give them one, and are
        // filtered out below rather than left to fail:
        //   - the legacy js Karma runtime loads no skiko, and fails with
        //     "org_jetbrains_skia_Surface__1nMakeRasterN32Premul is not defined";
        //   - the Android unit-test JVM has no Activity to host a composition.
        // They run in full on jvmTest — the run JaCoCo measures — and on
        // wasmJsBrowserTest, which ships skiko with its test bundle.
        // The screenshot harness takes a `ComposeUiTest.() -> Boolean` so a
        // capture can wait for a ViewModel-fed screen to fill. That puts an
        // experimental type in its signature, which would otherwise oblige every
        // screenshot test to repeat @OptIn — the suite is built on the Compose
        // test API by definition, so it is declared once here instead.
        jvmTest {
            languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi")
        }
        // Every test source set drives coroutines through kotlinx-coroutines-test —
        // runTest, StandardTestDispatcher, advanceUntilIdle, setMain — all of it marked
        // experimental. Declared once here rather than repeated on hundreds of tests,
        // where it was missing on enough of them to put 370 warnings in every CI log.
        // "Test" anywhere: the Android unit-test compilation is androidUnitTestDebug.
        matching { "Test" in it.name }.configureEach {
            languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            // Screenshot testing. Roborazzi's compose-desktop artifact captures the
            // Skia surface a runComposeUiTest already renders on, so the golden
            // images come from the same runtime — and the same composables — as the
            // behavioural UI tests next to them. No Robolectric: see AGENT.md.
            implementation(libs.roborazzi.composeDesktop)
            // The fake desktop ServerEventServiceLiveTest talks to. That test lives here, not in
            // androidUnitTest, because shared code is measured against the JVM class tree: run
            // on Android, none of its thirty-odd tests counted towards ServerEventService.
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.websockets)
        }
    }
}

// ---------------------------------------------------------------------------
// Signing configuration — loaded from the private signing repo.
// Resolution order (first found wins):
//   1. Individual Gradle project properties  (-Pandroid.signing.*)
//   2. signing.properties file in the repo pointed to by signing.repo.path
//      (set in local.properties or via SIGNING_REPO_PATH env variable)
// ---------------------------------------------------------------------------
val signingRepoPath: String? =
    findProperty("signing.repo.path")?.toString()
        ?: System.getenv("SIGNING_REPO_PATH")
        ?: run {
            val localProps = Properties()
            val localPropsFile = rootProject.file("local.properties")
            if (localPropsFile.exists()) localProps.load(localPropsFile.inputStream())
            localProps.getProperty("signing.repo.path")
        }

val signingProps = Properties()
val signingPropsFile = signingRepoPath?.let { file("$it/signing.properties") }
if (signingPropsFile?.exists() == true) {
    signingProps.load(signingPropsFile.inputStream())
}

fun signingProp(key: String, gradleKey: String = "android.signing.$key"): String? =
    findProperty(gradleKey)?.toString() ?: signingProps.getProperty(key)

android {
    namespace = "com.church.presenter.churchpresentermobile"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.church.presenter.churchpresentermobile"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 21
        versionName = "1.0.21"
    }
    testOptions {
        // Let commonTest run on the Android unit-test JVM (used by the best-effort
        // JaCoCo coverage job): unmocked android.jar methods return defaults (e.g.
        // Log.* no-ops) instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // Register release signing config only when credentials are available.
    val storeFileProp  = signingProp("storeFile")
    val storePassProp  = signingProp("storePassword")
    val keyAliasProp   = signingProp("keyAlias")
    val keyPassProp    = signingProp("keyPassword")

    if (storeFileProp != null && storePassProp != null && keyAliasProp != null && keyPassProp != null) {
        signingConfigs {
            create("release") {
                // storeFile may be relative (resolved against signing repo) or absolute.
                // Use java.io.File to check absoluteness of the raw string before
                // letting Gradle's file() resolve it (Gradle always resolves relative
                // paths against the project dir, which would be wrong here).
                val ksFile = if (File(storeFileProp).isAbsolute) {
                    file(storeFileProp)
                } else {
                    file("$signingRepoPath/$storeFileProp")
                }
                storeFile     = ksFile
                storePassword = storePassProp
                keyAlias      = keyAliasProp
                keyPassword   = keyPassProp
            }
        }
    } else {
        logger.warn(
            "[ChurchPresenter] Release signing config not found. " +
            "Set signing.repo.path in local.properties or SIGNING_REPO_PATH env variable."
        )
    }

    buildTypes {
        getByName("debug") {
            // Makes AGP run the unit tests under the JaCoCo agent, which is what
            // writes the .exec file jacocoTestReport reads.
            enableUnitTestCoverage = true
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // minSdk is 24 and java.time only ships from API 26: kotlinx-datetime's time zones are
        // java.time underneath, so without this every clock crashes on Android 7.
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    // Firebase BOM — constrains all firebase-* library versions for the Android target
    add("androidMainImplementation", platform(libs.firebase.bom))
}

// ---------------------------------------------------------------------------
// NOTE on Sentry source-context upload: the io.sentry.android.gradle plugin
// (which provides that feature) isn't Kotlin-Multiplatform-aware — applying it
// to this module leaks Android-only companion artifacts (sentry-compose-android,
// sentry-kotlin-extensions) into the JS/WasmJs dependency graph and breaks
// resolution there, regardless of its autoInstallation/tracingInstrumentation
// toggles. So it's deliberately not applied here; Sentry itself works fully via
// the plain io.sentry:sentry-android dependency in androidMain below.
// The plugin's other job, uploading R8's mapping.txt so Sentry can de-obfuscate
// Android stack traces, is done instead by android-release.yml: it embeds a
// ProGuard UUID in assets/sentry-debug-meta.properties before the build and
// uploads the mapping under that UUID afterwards. Only source context is lost.
// ---------------------------------------------------------------------------

// ---------------------------------------------------------------------------
// Disable ART startup-profile compilation tasks to prevent
// INSTALL_BASELINE_PROFILE_FAILED when installing the APK on devices /
// emulators that cannot compile the embedded binary profile.
// The gradle.properties flag `android.experimental.art.profile.default.warp`
// handles this on newer AGP versions; the configureEach block below is a
// belt-and-suspenders guard for all AGP versions.
// ---------------------------------------------------------------------------
tasks.configureEach {
    if (name.contains("ArtProfile", ignoreCase = true)) {
        enabled = false
    }
}

