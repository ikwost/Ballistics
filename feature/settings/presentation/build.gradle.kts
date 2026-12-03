plugins {
    id("bspec.kmp.library")
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.feature.settings.presentation"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:preferences-model"))
            api(project(":core:preferences-domain"))
            api(project(":core:localization"))
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
