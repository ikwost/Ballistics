package bspec.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        project.pluginManager.apply("com.android.kotlin.multiplatform.library")

        val versions = project.extensions.getByType(VersionCatalogsExtension::class.java).named("libs")
        val compileSdk = versions.findVersion("androidCompileSdk").get().requiredVersion.toInt()
        val compileSdkMinor = versions.findVersion("androidCompileSdkMinor").get().requiredVersion.toInt()
        val minSdk = versions.findVersion("androidMinSdk").get().requiredVersion.toInt()
        val jvmTarget = JvmTarget.fromTarget(versions.findVersion("javaToolchain").get().requiredVersion)
        val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)

        kotlin.targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach {
            compileSdk {
                version = release(compileSdk) { minorApiLevel = compileSdkMinor }
            }
            this.minSdk = minSdk
            compilerOptions.jvmTarget.set(jvmTarget)
        }
        kotlin.iosArm64()
        kotlin.iosSimulatorArm64()
    }
}
