package bspec.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("com.android.application")
        val android = project.extensions.getByType(ApplicationExtension::class.java)
        project.configureAndroidSdk(android)
        android.defaultConfig.targetSdk = project.catalog.intVersion("androidTargetSdk")
        android.lint {
            baseline = project.file("lint-baseline.xml")
            checkDependencies = true
            abortOnError = true
        }
    }
}
