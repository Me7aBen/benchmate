plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "dev.detekt")

    // Compose Resources generates code under build/; lint only what we write.
    val buildDirPath = layout.buildDirectory.get().asFile.absolutePath
    tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
        exclude { it.file.absolutePath.startsWith(buildDirPath) }
    }
    tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
        exclude { it.file.absolutePath.startsWith(buildDirPath) }
    }

    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    }

    // In KMP modules the plain `detekt` task has no sources; run the per-source-set tasks from `check`.
    plugins.withType<LifecycleBasePlugin> {
        tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) {
            dependsOn(
                tasks.withType<dev.detekt.gradle.Detekt>().matching { it.name.endsWith("SourceSet") },
            )
        }
    }
}
