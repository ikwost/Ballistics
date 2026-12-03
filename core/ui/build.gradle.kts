plugins {
    id("bspec.android.library")
    id("bspec.android.compose")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
}
android {
    namespace = "com.eli.ballisticspec.core.ui"
}

dependencies {

    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    debugImplementation(libs.androidx.compose.ui.tooling)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
    api(libs.kotlinx.collections.immutable)
    api(libs.kotlinx.serialization.json)
    api(libs.androidx.lifecycle.viewmodel.compose)
    
    // Domain Models & Architecture
    api(project(":core:common"))
    api(project(":core:model"))
    api(project(":core:hardware-ports"))
    implementation(project(":core:domain"))
    // Atomic UI Layer
    api(project(":core:designsystem"))
    api(libs.coil.compose)
    implementation(libs.zxing.core)


    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
}

