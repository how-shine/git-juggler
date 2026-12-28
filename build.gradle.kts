plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

val ktlintCli =
    configurations.create("ktlintCli") {
        attributes {
            attribute(
                org.gradle.api.attributes.Attribute
                    .of("org.gradle.dependency.bundling", String::class.java),
                "shadowed",
            )
        }
    }

dependencies {
    ktlintCli("com.pinterest.ktlint:ktlint-cli:1.8.0")
}

val ktlintSources =
    listOf(
        "shared/src",
        "desktopApp/src",
        "build.gradle.kts",
        "settings.gradle.kts",
        "shared/build.gradle.kts",
        "desktopApp/build.gradle.kts",
    )

tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Check Kotlin code style with ktlint."
    classpath = ktlintCli
    mainClass.set("com.pinterest.ktlint.Main")
    args(ktlintSources)
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "verification"
    description = "Format Kotlin code style with ktlint."
    classpath = ktlintCli
    mainClass.set("com.pinterest.ktlint.Main")
    args(listOf("-F") + ktlintSources)
}
