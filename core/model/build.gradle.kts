import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.model"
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
        androidMain {
            kotlin.srcDir("src/main/java")
            dependencies {
                api(project(":core:preferences-model"))
                api(project(":core:units"))
                api(project(":core:ballistics-math"))
                api(project(":feature:hitfactor:domain"))
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.collections.immutable)
            }
        }
        getByName("androidHostTest") {
            kotlin.srcDir("src/test/java")
            dependencies { implementation(libs.junit) }
        }
    }
}
