plugins {
    id("bspec.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.model"
        withHostTest {}
    }

    sourceSets {
        commonMain {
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
