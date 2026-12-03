plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "bspec.kmp.library"
            implementationClass = "bspec.buildlogic.KmpLibraryConventionPlugin"
        }
    }
}
