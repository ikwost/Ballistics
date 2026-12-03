plugins {
    id("bspec.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.eli.ballisticspec.feature.settings.api"

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
}

