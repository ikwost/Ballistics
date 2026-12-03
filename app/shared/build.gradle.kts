import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    id("bspec.kmp.library")
    id("bspec.metro")
    alias(libs.plugins.skie)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.shared"
        withHostTest {}
    }

    val xcf = XCFramework("Shared")

    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
            xcf.add(this)
            export(project(":core:localization"))
            export(project(":core:preferences-domain"))
            export(project(":core:preferences-model"))
            export(project(":core:units"))
            export(project(":core:ballistics-math"))
            export(project(":core:model"))
            export(project(":core:hardware-ports"))
            export(project(":core:domain"))
            export(project(":feature:hitfactor:domain"))
            export(project(":feature:shottimer:domain"))
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:localization"))
            api(project(":core:preferences-domain"))
            api(project(":core:preferences-model"))
            api(project(":core:units"))
            api(project(":core:ballistics-math"))
            api(project(":core:model"))
            api(project(":core:hardware-ports"))
            api(project(":core:domain"))
            api(project(":feature:hitfactor:domain"))
            api(project(":feature:shottimer:domain"))
            implementation(project(":core:database"))
            implementation(project(":core:network"))
            implementation(project(":core:preferences-data"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

skie {
    build {
        produceDistributableFramework()
    }
}
