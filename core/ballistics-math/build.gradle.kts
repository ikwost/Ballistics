import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest

plugins {
    id("bspec.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.ballistics.math"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:units"))
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        iosTest.dependencies {
            implementation(libs.okio)
        }
    }
}

val commonTestResourcesDir = layout.projectDirectory.dir("src/commonTest/resources").asFile.absolutePath

tasks.withType<KotlinNativeTest>().configureEach {
    environment("TEST_RESOURCES_DIR", commonTestResourcesDir)
    environment("SIMCTL_CHILD_TEST_RESOURCES_DIR", commonTestResourcesDir)
}
