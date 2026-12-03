plugins {
    id("bspec.kmp.library")
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.localization"
        withHostTest {}
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
