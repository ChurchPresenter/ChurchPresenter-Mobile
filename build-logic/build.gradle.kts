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

// The vulnerable build libraries held at patched versions; the root build says why.
configurations.configureEach {
    if (isCanBeResolved) {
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
