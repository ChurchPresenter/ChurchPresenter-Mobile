plugins {
    `kotlin-dsl`
}

// The plugins these conventions apply are compile-only here: the root build puts each on the
// classpath once (`apply false`), and a convention applies it by id. A second copy loaded from this
// build would be a second plugin in another classloader.
dependencies {
    compileOnly("io.gitlab.arturbosch.detekt:detekt-gradle-plugin:${libs.versions.detekt.get()}")
}
