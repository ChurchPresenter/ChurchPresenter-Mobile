// A JVM module's own suite: JUnit Platform, a hard timeout, and JaCoCo held to cp.coverage-floors.
// The Kotlin Multiplatform modules use cp.kmp-coverage instead.
plugins {
    id("cp.coverage-floors")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    finalizedBy("jacocoTestReport")
    // A watchdog on the harness: a hung suite ends as a failure with its log, not at the CI timeout.
    timeout.set(java.time.Duration.ofMinutes(10))
}

tasks.withType<JacocoReport>().configureEach {
    dependsOn("test")
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.withType<JacocoCoverageVerification>().configureEach {
    dependsOn("test")
}
