package bspec.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        project.extensions.getByType(CommonExtension::class.java).buildFeatures.compose = true
        project.extensions.getByType(ComposeCompilerGradlePluginExtension::class.java)
            .stabilityConfigurationFiles.add(
                project.rootProject.layout.projectDirectory.file("core/designsystem/compose_stability.conf")
            )
        project.dependencies.add(
            "implementation",
            project.catalog.findLibrary("androidx-compose-ui-tooling-preview").get(),
        )
    }
}
