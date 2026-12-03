plugins {
    id("bspec.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.eli.ballisticspec.feature.sniper.api"

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(project(":core:navigation"))
}
