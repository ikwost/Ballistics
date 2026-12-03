plugins {
    id("bspec.kmp.library")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.domain"
        withHostTest {}
    }

    sourceSets {
        commonMain {
            dependencies {
                api(project(":core:model"))
                api(project(":core:ballistics-math"))
                api(project(":core:hardware-ports"))
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.collections.immutable)
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidHostTest") {
            kotlin.srcDir("src/test/java")
            resources.srcDir("src/test/resources")
            dependencies {
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
                implementation(libs.mockk)
            }
        }
    }
}
