import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("bspec.kmp.library")
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.shared"
        withHostTest {}
    }

    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(project(":core:localization"))
            export(project(":core:preferences-domain"))
            export(project(":core:preferences-model"))
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:localization"))
            api(project(":core:preferences-domain"))
            api(project(":core:preferences-model"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        iosMain.dependencies {
            implementation(project(":core:preferences-data"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
