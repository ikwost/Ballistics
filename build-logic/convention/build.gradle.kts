plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "bspec.kmp.library"
            implementationClass = "bspec.buildlogic.KmpLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "bspec.android.library"
            implementationClass = "bspec.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "bspec.android.compose"
            implementationClass = "bspec.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidFeatureImpl") {
            id = "bspec.android.feature.impl"
            implementationClass = "bspec.buildlogic.AndroidFeatureImplConventionPlugin"
        }
        register("androidApplication") {
            id = "bspec.android.application"
            implementationClass = "bspec.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("metro") {
            id = "bspec.metro"
            implementationClass = "bspec.buildlogic.MetroConventionPlugin"
        }
    }
}
