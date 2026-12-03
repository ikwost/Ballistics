---
type: Migration Plan
title: 'Phase 0b: build-logic Convention Plugins and Catalog SDK Alignment'
description: Centralizes duplicated Android SDK versions, JVM toolchains, KMP target declarations, and Compose compiler settings across all modules via a build-logic composite build.
tags: [migration, kmp, phase-0b, gradle, build-logic]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: settings-gradle
    resource: ../../settings.gradle.kts
  - id: root-build
    resource: ../../build.gradle.kts
  - id: libs-catalog
    resource: ../../gradle/libs.versions.toml
  - id: app-build
    resource: ../../app/androidApp/build.gradle.kts
  - id: kmp-convention
    resource: ../../build-logic/convention/src/main/kotlin/bspec/buildlogic/KmpLibraryConventionPlugin.kt
  - resource: ../../build-logic/convention/src/main/kotlin/bspec/buildlogic/MetroConventionPlugin.kt
  - id: convention-build
    resource: ../../build-logic/convention/build.gradle.kts
status: stable
---

# Phase 0b: `build-logic` Convention Plugins & Catalog SDK Alignment

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 0a](phase-0a-ios-compilation-gate.md)
- **Host Requirement:** Windows / Linux (no macOS required)
- **Estimated Scope:** 2 PRs (`chore/build-logic-kmp`, `chore/build-logic-android`)
- **Progress:** The KMP convention merged in [PR #18](https://github.com/ikwost/Ballistics/pull/18), the Android conventions merged in [PR #19](https://github.com/ikwost/Ballistics/pull/19), and the centralized `bspec.metro` convention plugin completes the convention suite.

## 1. Problem & Objective

The 14 multiplatform libraries shared Android SDK 37.1, minimum SDK 26, Android JVM target 21, and the same two iOS targets. PR 1 centralizes these settings in the included `build-logic` build.[^settings-gradle][^kmp-convention] PR 2 covers the SDK, Java, and Compose settings that Android-only modules share.[^app-build]

## 2. Version Catalog Additions

Extend `[versions]` in [libs.versions.toml](../../gradle/libs.versions.toml) so SDK and toolchain constants live in one place:[^libs-catalog]

```toml
[versions]
androidCompileSdk = "37"
androidCompileSdkMinor = "1"
androidMinSdk = "26"
androidTargetSdk = "37"
javaToolchain = "21"
```

The included build imports the root version catalog. Its conventions compile against the Android, Kotlin, and Compose Gradle plugins on the root plugin classpath.[^convention-build]

## 3. Target `build-logic/` Convention Plugins

Wire `includeBuild("build-logic")` inside `pluginManagement` in [settings.gradle.kts](../../settings.gradle.kts). Create:

| Plugin ID | Class | Configures | Applied To |
| :--- | :--- | :--- | :--- |
| `bspec.kmp.library` | `KmpLibraryConventionPlugin` | `org.jetbrains.kotlin.multiplatform`, `com.android.kotlin.multiplatform.library`, compile SDK and minor level, minimum SDK and Android JVM target from `libs`, `iosArm64()`, `iosSimulatorArm64()` | 14 existing KMP modules + future `:app:shared` and KMP domain modules |
| `bspec.android.library` | `AndroidLibraryConventionPlugin` | `com.android.library`, compile SDK and minor level, minimum SDK, and Java/Kotlin JVM target from `libs` | Android-only libraries |
| `bspec.android.compose` | `AndroidComposeConventionPlugin` | `org.jetbrains.kotlin.plugin.compose`, `buildFeatures.compose = true`, `composeCompiler.stabilityConfigurationFiles` pointing to `core/designsystem/compose_stability.conf`, tooling preview | `:core:designsystem`, `:core:ui`, `:feature:*:impl`, `:app` |
| `bspec.android.feature.impl` | `AndroidFeatureImplConventionPlugin` | Composes `bspec.android.library` + `bspec.android.compose` + `bspec.metro` + common feature Metro ViewModel (`metrox-viewmodel`, `metrox-viewmodel-compose`) and test dependencies (`junit`, `coroutines-test`, `turbine`, `mockk`) | All 7 `:feature:*:impl` modules |
| `bspec.android.application` | `AndroidApplicationConventionPlugin` | `com.android.application`, shared SDK and Java/Kotlin JVM settings, target SDK from `libs`, and the app lint baseline settings | `:app` (and `:app:androidApp` in Phase 1) |
| `bspec.metro` | `MetroConventionPlugin` | Applies `dev.zacsweers.metro` across KMP and Android DI graph/binding modules cleanly | `:app:androidApp`, `:app:shared`, `:core:{data,database,domain,network,ui}`, and via `bspec.android.feature.impl` |

Modules declare the Compose BOM locally to preserve where it is exported through `api`, where it is an implementation dependency, and where the app uses it for tests. Android unit-test resource opt-ins also stay in the modules that use them.

## 4. Optional `jvm()` Target Evaluation

A separate `jvm()` target could run some pure Kotlin tests independently of AGP, but it would add a published variant and require its own dependency and test selection. PR 1 keeps the Android and iOS target set and uses the existing Android host tests.

## 5. Sub-PR Rollout Sequence

- **PR 1 (`chore/build-logic-kmp`):**
  1. Create `build-logic/settings.gradle.kts`, `build-logic/gradle.properties`, `build-logic/convention/build.gradle.kts`, and `KmpLibraryConventionPlugin`.
  2. Update `.github/workflows/android_ci.yml` path filter `PATTERN` to include `^build-logic/` so convention plugin changes always trigger CI.
  3. Adopt `bspec.kmp.library` across the 14 existing KMP modules (preserving module-specific `withHostTest {}`, `namespace`, Room KSP, and `kotlin.test` config).
  4. Teach the test runner and nightly report discovery to recognize the convention for Android host and iOS simulator test routing.
  5. Register module-boundary checks in the root app build so Gradle's included convention build can load the same init script.
- **PR 2 (`chore/build-logic-android`):**
  1. Add `bspec.android.library`, `bspec.android.compose`, `bspec.android.feature.impl`, and `bspec.android.application`.
  2. Adopt them across the 20 Android-only modules, keeping [build.gradle.kts](../../build.gradle.kts) `subprojects { tasks.withType<Test>() ... }` intact (including `ciExcludeQuarantined` exclusions).[^root-build]
  3. Read the app target SDK from the catalog when generating the audit dossier for a convention-based build.

## 6. Verification Gates

- `& ./scripts/agent/verify_module_boundaries.ps1` (must pass both source and resolved variant graph checks).
- `.\gradlew :app:androidApp:compileDebugKotlin :app:androidApp:compileDebugUnitTestKotlin compileKotlinIosArm64 compileKotlinIosSimulatorArm64 compileTestKotlinIosSimulatorArm64 --console=plain -q`.
- Configuration cache smoke run: run the compile command twice to verify Gradle `9.9.2` configuration-cache compatibility for `build-logic/` plugins (avoid capturing `Project` references inside task `doLast` or `tasks.configureEach` closures).
- Targeted `run_test.ps1` runs for `:core:database` (`TargetDatabaseMigrationTest`, `TargetDatabaseDriverModeTest`), `:core:domain` (`PerspectiveQuadMathTest`, `DefaultActiveSessionRepositoryTest`), and `:app` (`AppModuleRuntimeGraphTest`).
- Run the helper suite for test routing, plus `verify_docs.ps1`, `doc-drift-audit`, and `check_change_selection.py`.

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^settings-gradle]: [settings.gradle.kts](../../settings.gradle.kts).
[^root-build]: [build.gradle.kts](../../build.gradle.kts).
[^libs-catalog]: [gradle/libs.versions.toml](../../gradle/libs.versions.toml).
[^app-build]: [app/androidApp/build.gradle.kts](../../app/androidApp/build.gradle.kts).
[^kmp-convention]: [KmpLibraryConventionPlugin](../../build-logic/convention/src/main/kotlin/bspec/buildlogic/KmpLibraryConventionPlugin.kt).
[^convention-build]: [Convention build](../../build-logic/convention/build.gradle.kts).
