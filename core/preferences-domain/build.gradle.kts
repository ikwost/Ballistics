plugins {
    id("bspec.kmp.library")
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.preferences.domain"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:preferences-model"))
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
