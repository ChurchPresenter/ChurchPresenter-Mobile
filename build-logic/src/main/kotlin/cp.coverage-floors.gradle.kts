// Every module's JaCoCo floor: 85% on all six counters, the desktop app's default. A module that
// cannot meet one yet names only that counter in `extra["coverageFloors"]`, merged over these.
//
// Raising a floor is the intended direction. Lowering one, or narrowing what a report measures to
// make a build green, needs the owner's say-so: AGENT.md, "Coverage: NEVER lower the bar".
plugins {
    jacoco
}

val defaultCoverageFloors = mapOf(
    "INSTRUCTION" to "0.85",
    "BRANCH" to "0.85",
    "LINE" to "0.85",
    "COMPLEXITY" to "0.85",
    "METHOD" to "0.85",
    "CLASS" to "0.85",
)

// Read when the verification task is configured, not now: the module sets it in its own script,
// after this has applied.
fun floors(): Map<String, String> =
    defaultCoverageFloors + (findProperty("coverageFloors") as? Map<*, *>)
        ?.entries?.associate { (counter, floor) -> counter.toString() to floor.toString() }
        .orEmpty()

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
extensions.configure<JacocoPluginExtension> {
    toolVersion = catalog.findVersion("jacoco").get().requiredVersion
}

tasks.withType<JacocoCoverageVerification>().configureEach {
    group = "verification"
    violationRules {
        rule {
            floors().forEach { (counterName, floor) ->
                limit {
                    counter = counterName
                    value = "COVEREDRATIO"
                    minimum = floor.toBigDecimal()
                }
            }
        }
    }
}
