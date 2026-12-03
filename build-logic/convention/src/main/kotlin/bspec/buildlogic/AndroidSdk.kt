package bspec.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

internal val Project.catalog: VersionCatalog
    get() = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")

internal fun VersionCatalog.intVersion(alias: String): Int = findVersion(alias).get().requiredVersion.toInt()

internal fun Project.configureAndroidSdk(android: CommonExtension) {
    val versions = catalog
    val apiLevel = versions.intVersion("androidCompileSdk")
    val minorLevel = versions.intVersion("androidCompileSdkMinor")
    android.compileSdk {
        version = release(apiLevel) { minorApiLevel = minorLevel }
    }
    android.defaultConfig.minSdk = versions.intVersion("androidMinSdk")

    val javaTarget = versions.findVersion("javaToolchain").get().requiredVersion
    val javaVersion = JavaVersion.toVersion(javaTarget)
    android.compileOptions.sourceCompatibility = javaVersion
    android.compileOptions.targetCompatibility = javaVersion
    extensions.getByType(KotlinAndroidProjectExtension::class.java)
        .compilerOptions.jvmTarget.set(JvmTarget.fromTarget(javaTarget))
}
