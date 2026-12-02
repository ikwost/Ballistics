import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.ballistics.math"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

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
