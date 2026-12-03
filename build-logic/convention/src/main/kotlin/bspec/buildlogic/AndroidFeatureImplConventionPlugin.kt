package bspec.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidFeatureImplConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("bspec.android.library")
        project.pluginManager.apply("bspec.android.compose")
        project.pluginManager.apply("bspec.metro")

        val catalog = project.catalog
        project.dependencies.add("api", catalog.findLibrary("metrox-viewmodel").get())
        project.dependencies.add("implementation", catalog.findLibrary("metrox-viewmodel-compose").get())
        for (library in listOf("junit", "kotlinx-coroutines-test", "turbine", "mockk")) {
            project.dependencies.add("testImplementation", catalog.findLibrary(library).get())
        }
    }
}
