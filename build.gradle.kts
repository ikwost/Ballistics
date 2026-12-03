// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.koin.compiler) apply false
    alias(libs.plugins.metro) apply false
}

subprojects {
    tasks.withType<Test>().configureEach {
        maxHeapSize = if (project.path == ":app:androidApp") "2048m" else "1024m"
        if (project.path == ":app:androidApp") {
            forkEvery = 20L
        }
        testLogging {
            events("failed", "standard_error")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showExceptions = true
            showCauses = true
            showStackTraces = true
        }
        if (providers.gradleProperty("ciExcludeQuarantined").map(String::toBoolean).getOrElse(false)) {
            exclude(
                "**/BryanLitzWezBenchmarkTest.class",
                "**/W04HistoricalWezDiagnosticTest.class",
                "**/BallisticTrajectoryNearZeroCompatibilityTest.class",
                "**/*PerformanceProbeTest.class",
                "**/OfflineFirstShotTimerDraftOrderingTest.class",
                "**/OfflineFirstShotTimerDraftOrderingWaitAwareTest.class",
                "**/OfflineFirstShotTimerDraftRoomTest.class",
                "**/ShotTimerDraftOwnershipTest.class",
            )
            if (project.path == ":core:domain") {
                filter {
                    excludeTestsMatching(
                        "com.eli.ballisticspec.domain.util.SniperCooperativeCancellationTest.uncancelledSniperAndTruingMatchFrozenRawFields"
                    )
                    excludeTestsMatching(
                        "com.eli.ballisticspec.domain.util.WezCooperativeCancellationTest.uncancelledNormalAndTerrainMatchEveryFrozenImpactAndSummary"
                    )
                }
            }
        }
    }
}

