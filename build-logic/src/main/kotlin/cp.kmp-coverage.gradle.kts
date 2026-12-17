// The floor for a Kotlin Multiplatform module. JaCoCo has no conventional test/main pair to attach
// to here, so the module registers its own `jacocoTestReport` (which runs and which class trees it
// reads differ per module); this holds that report's data to cp.coverage-floors.
plugins {
    id("cp.coverage-floors")
}

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    description = "Fails the build when coverage drops below the floors."
    dependsOn("jacocoTestReport")
    val report = tasks.named<JacocoReport>("jacocoTestReport")
    executionData.setFrom(report.map { it.executionData })
    classDirectories.setFrom(report.map { it.classDirectories })
    sourceDirectories.setFrom(report.map { it.sourceDirectories })
}
