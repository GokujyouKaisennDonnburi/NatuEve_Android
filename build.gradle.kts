import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.lint) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.openapi.generator) apply false
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

val ktlintVersion = libs.versions.ktlint.get()
val composeRulesKtlint = libs.compose.rules.ktlint

allprojects {
    val buildDirectory = layout.buildDirectory.get().asFile.toPath().toAbsolutePath().normalize()
    plugins.withId("org.jlleitschuh.gradle.ktlint") {
        extensions.configure<KtlintExtension> {
            version.set(ktlintVersion)
            outputToConsole.set(true)
            ignoreFailures.set(false)
            filter {
                exclude { element ->
                    element.file.toPath().toAbsolutePath().normalize().startsWith(buildDirectory)
                }
            }
        }
        dependencies.add("ktlintRuleset", composeRulesKtlint)

        plugins.withId("com.android.application") {
            extensions.configure<KtlintExtension> {
                android.set(true)
            }
        }
        plugins.withId("com.android.library") {
            extensions.configure<KtlintExtension> {
                android.set(true)
            }
        }
    }
}

detekt {
    toolVersion = libs.versions.detekt.get()
    buildUponDefaultConfig = true
    allRules = false
    basePath = rootDir.absolutePath
    config.setFrom(files("config/detekt/detekt.yml"))
    source.setFrom(
        fileTree(rootDir) {
            include("*/src/**/*.kt")
            exclude("**/build/**")
        },
    )
}

tasks.named("check") {
    dependsOn(tasks.named("ktlintCheck"), tasks.named("detekt"))
}
