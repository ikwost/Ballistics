plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.koin.compiler)
}

android {
    namespace = "com.eli.ballisticspec.core.data"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

val migrationFixtureDir = providers.environmentVariable("KMP_MIGRATION_FIXTURE_DIR")
    .orElse(providers.systemProperty("kmp.migration.fixtureDir"))
tasks.withType<Test>().configureEach {
    val fixtureDir = migrationFixtureDir.orNull
    if (fixtureDir.isNullOrBlank()) {
        // The process-global production DataStore delegate requires a fresh, explicitly selected worker.
        exclude("**/ProductionSettingsMigration*Test.class")
    } else {
        systemProperty("kmp.migration.fixtureDir", fixtureDir)
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:preferences-model"))
    implementation(project(":core:preferences-domain"))
    implementation(project(":core:preferences-data"))
    implementation(project(":core:common"))
    implementation(project(":core:domain"))

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.play.services.mlkit.document.scanner)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
}
