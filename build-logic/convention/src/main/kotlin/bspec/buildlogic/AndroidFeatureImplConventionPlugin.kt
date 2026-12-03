package bspec.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidFeatureImplConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("bspec.android.library")
        project.pluginManager.apply("bspec.android.compose")

        val catalog = project.catalog
        for (library in listOf("junit", "kotlinx-coroutines-test", "turbine", "mockk")) {
            project.dependencies.add("testImplementation", catalog.findLibrary(library).get())
        }
    }
}
