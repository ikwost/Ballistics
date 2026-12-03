plugins {
    id("bspec.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.preferences.data"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:preferences-domain"))
            api(project(":core:model"))
            api(project(":core:domain"))
            api(libs.kotlinx.coroutines.core)
            implementation(project(":core:preferences-model"))
            implementation(libs.androidx.datastore.core)
            implementation(libs.androidx.datastore.core.okio)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.okio)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
