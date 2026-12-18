plugins {
    `kotlin-dsl`
}

repositories {
    google()
    mavenCentral()
}

// The plugins these conventions apply are compile-only here: the root build puts each on the
// classpath once (`apply false`), and a convention applies it by id. A second copy loaded from this
// build would be a second plugin in another classloader.
dependencies {
    compileOnly("com.android.tools.build:gradle:${libs.versions.agp.get()}")
    compileOnly("io.gitlab.arturbosch.detekt:detekt-gradle-plugin:${libs.versions.detekt.get()}")
    compileOnly("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
}

// AGP brings Bouncy Castle 1.80.2 (GHSA-9pwp-9qqc-pr26, GHSA-qp49-qgx5-5m26); the root build holds
// its own classpath the same way.
configurations.configureEach {
    if (isCanBeResolved) {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.bouncycastle") useVersion(libs.versions.bouncycastle.get())
        }
    }
}
