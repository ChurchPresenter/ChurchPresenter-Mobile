import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.DetektCreateBaselineTask
import io.gitlab.arturbosch.detekt.extensions.DetektExtension

// detekt on the build's one shared config, as the desktop app runs it: the same detekt.yml, detekt's
// ktlint wrapper (`formatting:`) and the build's own rules from :detekt-rules. `src` covers every
// source set of a module at once -- each KMP target and the tests -- so adding a target cannot
// silently fall out of the analysis.
//
// The shared baseline holds findings that predate the gate. It only shrinks: AGENT.md, "NEVER add
// a detekt baseline entry". The desktop app has none; this one is on its way there.
apply(plugin = "io.gitlab.arturbosch.detekt")

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
dependencies.add("detektPlugins", catalog.findLibrary("detekt-formatting").get())

// Not transitive: detekt brings its own Kotlin standard library, and the build's newer one must not
// replace it on detekt's class path. The rules module lints itself with its own jar.
if (path != ":detekt-rules") {
    val rules = dependencies.add("detektPlugins", dependencies.project(mapOf("path" to ":detekt-rules")))
    (rules as ModuleDependency).isTransitive = false
} else {
    pluginManager.withPlugin("java") { dependencies.add("detektPlugins", files(tasks.named("jar"))) }
}

extensions.configure<DetektExtension> {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    baseline = rootProject.file("config/detekt/baseline.xml")
    source.setFrom("src")
    parallel = true
}

// JVM 11: the Android modules compile to Java 11, and detekt has to agree with them.
tasks.withType<Detekt>().configureEach {
    jvmTarget = "11"
    reports {
        html.required.set(true)
        // Read by .github/ci/test_table.py, which lists the findings on the pull request.
        xml.required.set(true)
        sarif.required.set(false)
        txt.required.set(false)
        md.required.set(false)
    }
}
tasks.withType<DetektCreateBaselineTask>().configureEach {
    jvmTarget = "11"
}
