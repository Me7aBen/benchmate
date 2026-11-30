import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

// Firebase settings come from environment variables or the untracked local.properties, never from the repo.
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }

fun firebaseSetting(name: String): String = System.getenv(name) ?: localProperties.getProperty(name) ?: ""

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
        vendor.set(JvmVendorSpec.JETBRAINS)
    }
}

android {
    namespace = "io.github.me7aben.knack.android"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "io.github.me7aben.knack"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "FIREBASE_APP_ID", "\"${firebaseSetting("KNACK_FIREBASE_APP_ID")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${firebaseSetting("KNACK_FIREBASE_API_KEY")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebaseSetting("KNACK_FIREBASE_PROJECT_ID")}\"")
        val cloudModel = firebaseSetting("KNACK_CLOUD_MODEL").ifBlank { "gemini-3.5-flash-lite" }
        buildConfigField("String", "CLOUD_MODEL", "\"$cloudModel\"")
        val authoringModel = firebaseSetting("KNACK_AUTHORING_MODEL").ifBlank { "gemini-3.5-flash" }
        buildConfigField("String", "AUTHORING_MODEL", "\"$authoringModel\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.xr.compose)
    implementation(libs.androidx.xr.scenecore)
    implementation(libs.androidx.xr.runtime)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.ai.ondevice)
    debugImplementation(libs.firebase.appcheck.debug)
    debugImplementation(libs.compose.ui.tooling)
}
