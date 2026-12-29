// AGP brings vulnerable versions onto the build classpath, and into every module through its lint
// tool: Bouncy Castle 1.80.2 (GHSA-9pwp-9qqc-pr26, GHSA-qp49-qgx5-5m26), Guava 33.4.0
// (GHSA-xxph-c9ww-hj94), jose4j 0.9.5 (GHSA-3677-xxcr-wjqv) and jdom2 2.0.6 (GHSA-2363-cqg2-863c).
// Its analytics bring httpclient 4.5.6 (CVE-2020-13956) and commons-compress brings commons-lang3
// 3.16.0 (CVE-2025-48924); Kotlin's Swift export brings opentelemetry-api 1.41.0 (CVE-2026-45292).
// All are held at the catalog's patched versions here, in every module below, and in build-logic;
// Guava keeps the flavor (-jre or -android) that was asked for.
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnRootExtension

buildscript {
    configurations.classpath {
        resolutionStrategy.eachDependency {
            when (requested.group) {
                "org.bouncycastle" -> useVersion(libs.versions.bouncycastle.get())
                "org.bitbucket.b_c" -> useVersion(libs.versions.jose4j.get())
                "org.jdom" -> if (requested.name == "jdom2") useVersion(libs.versions.jdom2.get())
                "org.apache.commons" -> if (requested.name == "commons-lang3") useVersion(libs.versions.commons.lang3.get())
                "org.apache.httpcomponents" -> if (requested.name == "httpclient") useVersion(libs.versions.httpclient.get())
                "io.opentelemetry" -> if (requested.name == "opentelemetry-api") useVersion(libs.versions.opentelemetry.get())
                "com.google.guava" -> if (requested.name == "guava") {
                    val flavor = if (requested.version.orEmpty().endsWith("-android")) "android" else "jre"
                    useVersion(libs.versions.guava.get().substringBefore('-') + "-" + flavor)
                }
            }
        }
    }
}

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.googleServices) apply false
    alias(libs.plugins.firebaseCrashlytics) apply false
    alias(libs.plugins.detekt) apply false
}

subprojects {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            when (requested.group) {
                "org.bouncycastle" -> useVersion(libs.versions.bouncycastle.get())
                "org.bitbucket.b_c" -> useVersion(libs.versions.jose4j.get())
                "org.jdom" -> if (requested.name == "jdom2") useVersion(libs.versions.jdom2.get())
                "org.apache.commons" -> if (requested.name == "commons-lang3") useVersion(libs.versions.commons.lang3.get())
                "org.apache.httpcomponents" -> if (requested.name == "httpclient") useVersion(libs.versions.httpclient.get())
                "io.opentelemetry" -> if (requested.name == "opentelemetry-api") useVersion(libs.versions.opentelemetry.get())
                "com.google.guava" -> if (requested.name == "guava") {
                    val flavor = if (requested.version.orEmpty().endsWith("-android")) "android" else "jre"
                    useVersion(libs.versions.guava.get().substringBefore('-') + "-" + flavor)
                }
            }
        }
    }
}

// Ktor's web client names ws 8.18.0, which has known denial-of-service holes. After changing the
// version, run `./gradlew kotlinWasmUpgradeYarnLock` and commit kotlin-js-store/wasm/yarn.lock.
plugins.withType<YarnPlugin> { the<YarnRootExtension>().resolution("ws", libs.versions.ws.get()) }
plugins.withType<WasmYarnPlugin> { the<WasmYarnRootExtension>().resolution("ws", libs.versions.ws.get()) }

// What every module used to repeat -- detekt and its plugins, the JaCoCo floor, the test
// conventions -- lives in build-logic/ as convention plugins (`cp.*`), applied by each module's own
// `plugins { }` block, as in the desktop app. See AGENT.md.

// The configured floor of every module, read off the verification tasks themselves so the number
// reported is the number enforced. CSV: FLOOR,<module>,<counter>,<minimum>
tasks.register("coverageFloors") {
    // Reads every module's tasks and dependencies, so it cannot be stored in the configuration cache.
    notCompatibleWithConfigurationCache("reads other projects' model")
    group = "verification"
    description = "Prints each module's configured JaCoCo floors."
    doLast {
        allprojects.forEach { project ->
            project.tasks.withType(JacocoCoverageVerification::class.java).forEach { task ->
                task.violationRules.rules.forEach { rule ->
                    rule.limits.forEach { limit ->
                        println("FLOOR,${project.name},${limit.counter},${limit.minimum}")
                    }
                }
            }
        }
    }
}

// Every module's project dependencies, one module per line: `MODULE <path> <dependency path>...`.
// CI's change detection (.github/ci/affected_modules.py) reads this to decide which suites a change
// can affect, so the graph is the build's own, not a copy. detekt's plugins are left out: :detekt-rules
// lints every module, but no module's code or tests run it.
tasks.register("moduleGraph") {
    group = "help"
    description = "Prints each module's project dependencies, for CI's change detection."
    notCompatibleWithConfigurationCache("reads other projects' model")
    val graph = subprojects.sortedBy { it.path }.map { project ->
        val dependencies = project.configurations
            .filter { it.name != "detektPlugins" }
            .flatMap { configuration -> configuration.dependencies.withType(ProjectDependency::class.java) }
            .map { it.path }
            .filter { it != project.path }
            .toSortedSet()
        "MODULE ${project.path} ${dependencies.joinToString(" ")}".trimEnd()
    }
    doLast { graph.forEach(::println) }
}

// ── Layers ────────────────────────────────────────────────────────────────────
// Which modules may depend on which, by layer (config/architecture/layers.properties), over the
// edges main code and test fixtures declare -- a test's own classpath is not checked. An edge the
// rules forbid fails the build unless config/architecture/allowed-edges.txt names it, and an entry
// there that is no longer a forbidden edge fails it too, so that list can only shrink. Nothing
// writes that file: an edge goes on it by hand, with its reason, and only when asked. AGENT.md,
// "Layers", has the table.
val layerRules = mapOf(
    "foundation" to setOf("foundation"),
    "engine" to setOf("foundation", "engine"),
    "feature" to setOf("foundation", "engine"),
    "output" to setOf("foundation", "engine"),
    "integration" to setOf("foundation", "engine", "feature", "output", "integration"),
    "app" to setOf("foundation", "engine", "feature", "output", "integration", "app"),
)
// Main code's dependency configurations in every source set: `implementation`, `commonMainApi`,
// `androidMainImplementation`... A test's own classpath is not checked.
fun isLayerChecked(configuration: String): Boolean =
    !configuration.contains("test", ignoreCase = true) &&
        Regex("(?i)(api|implementation|compileOnly|compileOnlyApi|runtimeOnly)$").containsMatchIn(configuration)

tasks.register("checkModuleLayers") {
    // Reads every module's tasks and dependencies, so it cannot be stored in the configuration cache.
    notCompatibleWithConfigurationCache("reads other projects' model")
    group = "verification"
    description = "Fails on a dependency between modules that their layers do not allow."
    val layersFile = layout.projectDirectory.file("config/architecture/layers.properties").asFile
    val allowedFile = layout.projectDirectory.file("config/architecture/allowed-edges.txt").asFile
    inputs.files(layersFile, allowedFile)
    val modules = subprojects.map { it.path }.sorted()
    val edges = subprojects.flatMap { project ->
        project.configurations
            .filter { isLayerChecked(it.name) }
            .flatMap { configuration -> configuration.dependencies.withType(ProjectDependency::class.java) }
            .map { project.path to it.path }
            .filter { (from, to) -> from != to }
    }.toSortedSet(compareBy({ it.first }, { it.second }))
    doLast {
        val layers = java.util.Properties().apply { layersFile.inputStream().use { load(it) } }
            .entries.associate { (k, v) -> ":$k" to v.toString().trim() }
        val problems = mutableListOf<String>()
        modules.filter { it !in layers }.forEach { problems += "$it has no layer in ${layersFile.name}" }
        layers.filter { (_, layer) -> layer !in layerRules }
            .forEach { (module, layer) -> problems += "$module is in an unknown layer '$layer'" }
        val forbidden = edges.filter { (from, to) ->
            val fromLayer = layers[from] ?: return@filter false
            val toLayer = layers[to] ?: return@filter false
            toLayer !in layerRules.getValue(fromLayer)
        }.map { (from, to) -> "$from -> $to" }.toSet()
        val allowed = if (allowedFile.exists()) {
            allowedFile.readLines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }
                .map { it.replace(Regex("\\s+"), " ") }
        } else emptyList()
        (forbidden - allowed.toSet()).sorted().forEach { edge ->
            val (from, to) = edge.split(" -> ")
            fun an(layer: String?) = if (layer.orEmpty().first() in "aeiou") "an $layer" else "a $layer"
            problems += "$edge: ${an(layers[from])} module may not depend on ${an(layers[to])} one"
        }
        (allowed.toSet() - forbidden).sorted()
            .forEach { problems += "$it is on ${allowedFile.name} but is no longer a forbidden edge: delete the line" }
        if (problems.isNotEmpty()) {
            throw GradleException("Module layers:\n" + problems.joinToString("\n") { "  $it" })
        }
        logger.lifecycle("Module layers: ${edges.size} edges checked, ${allowed.size} allowed by exception.")
    }
}
