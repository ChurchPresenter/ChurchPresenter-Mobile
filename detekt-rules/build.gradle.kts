// The build's own detekt rules, copied from the ChurchPresenter desktop app's :detekt-rules so
// both repos fail on the same things: ThemeTokensOnly (`theme-tokens`), HardcodedUserText
// (`user-text`) and BlockingCallOnEventThread (`live-safe`). On no classpath of the app: each
// module's detekt loads the jar as a plugin. See AGENT.md here.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    kotlin("jvm")
    id("cp.detekt")
    id("cp.test")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// detekt runs this jar beside its own Kotlin standard library, which is older than the build's, so
// the rules are compiled against the oldest API the build's compiler still accepts.
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        apiVersion.set(KotlinVersion.KOTLIN_2_2)
        languageVersion.set(KotlinVersion.KOTLIN_2_2)
    }
}

dependencies {
    compileOnly(libs.detekt.api)

    testImplementation(kotlin("test"))
    testImplementation(libs.detekt.api)
    testImplementation(libs.detekt.test)
}
