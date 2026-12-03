package bspec.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class MetroConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("dev.zacsweers.metro")
    }
}
