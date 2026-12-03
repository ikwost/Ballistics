plugins {
    id("bspec.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.eli.ballisticspec.feature.shottimer.api"

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(project(":core:navigation"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.navigation3.runtime)
}

