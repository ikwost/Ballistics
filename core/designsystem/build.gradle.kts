plugins {
    id("bspec.android.library")
    id("bspec.android.compose")
}

android {
    namespace = "com.eli.ballisticspec.core.designsystem"
}


dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    debugImplementation(libs.androidx.compose.ui.tooling)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
    api(libs.kotlinx.collections.immutable)
    implementation(project(":core:common"))
}

