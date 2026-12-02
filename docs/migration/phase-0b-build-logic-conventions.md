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
    resource: ../../app/build.gradle.kts
status: draft
---

# Phase 0b: `build-logic` Convention Plugins & Catalog SDK Alignment

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 0a](phase-0a-ios-compilation-gate.md)
- **Host Requirement:** Windows / Linux (no macOS required)
- **Estimated Scope:** 2 PRs (`chore/build-logic-kmp`, `chore/build-logic-android`)

## 1. Problem & Objective

Every one of the 34 modules in [settings.gradle.kts](../../settings.gradle.kts) currently duplicates `compileSdk = 37 (minorApiLevel = 1)`, `minSdk = 26`, `JvmTarget.JVM_21`, iOS target declarations (`iosArm64()`, `iosSimulatorArm64()`), and Compose stability configuration.[^settings-gradle][^app-build] Centralizing these in a `build-logic/` composite build makes upcoming Phase 1–2 refactors (`:app:shared`, Metro compiler plugin, KMP domain modules) single-line plugin applications instead of 34-file edits.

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

Add `android-gradle-plugin`, `kotlin-gradle-plugin`, and `compose-compiler-gradle-plugin` (or `compileOnly` dependencies) inside `build-logic/convention/build.gradle.kts` referencing the root `gradle/libs.versions.toml` via `versionCatalogs.named("libs")`.

## 3. Target `build-logic/` Convention Plugins

Wire `includeBuild("build-logic")` inside `pluginManagement` in [settings.gradle.kts](../../settings.gradle.kts). Create:

| Plugin ID | Class | Configures | Applied To |
| :--- | :--- | :--- | :--- |
| `bspec.kmp.library` | `KmpLibraryConventionPlugin` | `org.jetbrains.kotlin.multiplatform`, `com.android.kotlin.multiplatform.library`, `compileSdk`/`minSdk` from `libs`, `JvmTarget.JVM_21`, `iosArm64()`, `iosSimulatorArm64()`, `-Xexpect-actual-classes` (optional cleanup), `commonTest` baseline | 14 existing KMP modules + future `:app:shared` and KMP domain modules |
| `bspec.android.library` | `AndroidLibraryConventionPlugin` | `com.android.library`, `compileSdk`/`minSdk` from `libs`, `JavaVersion.VERSION_21`, `JvmTarget.JVM_21`, `unitTests.isIncludeAndroidResources` option | `:core:common`, `:core:data`, `:core:navigation`, `:feature:*:api` |
| `bspec.android.compose` | `AndroidComposeConventionPlugin` | `org.jetbrains.kotlin.plugin.compose`, `buildFeatures.compose = true`, `composeCompiler.stabilityConfigurationFiles` pointing to `core/designsystem/compose_stability.conf`, Compose BOM + tooling preview | `:core:designsystem`, `:core:ui`, `:feature:*:impl`, `:app` |
| `bspec.android.feature.impl` | `AndroidFeatureImplConventionPlugin` | Composes `bspec.android.library` + `bspec.android.compose` + common feature test dependencies (`junit`, `coroutines-test`, `turbine`, `mockk`) | All 7 `:feature:*:impl` modules |
| `bspec.android.application` | `AndroidApplicationConventionPlugin` | `com.android.application`, `compileSdk`/`minSdk`/`targetSdk` from `libs`, `JavaVersion.VERSION_21`, `lint` baseline settings | `:app` (and `:app:androidApp` in Phase 1) |

## 4. Optional `jvm()` Target Evaluation

During PR 1, evaluate adding `jvm()` to the pure Kotlin KMP modules (`:core:model`, `:core:units`, `:core:ballistics-math`, `:core:preferences-model`, `:core:localization`, `:feature:hitfactor:domain`). Adding `jvm()` enables fast `jvmTest` runs without Android Gradle variant overhead and guarantees zero accidental Android SDK leakage. Defer `jvm()` on `:core:database` and `:core:preferences-data` if SQLite/DataStore JVM drivers require extra test wiring.

## 5. Sub-PR Rollout Sequence

- **PR 1 (`chore/build-logic-kmp`):**
  1. Create `build-logic/settings.gradle.kts`, `build-logic/gradle.properties`, `build-logic/convention/build.gradle.kts`, and `KmpLibraryConventionPlugin`.
  2. Update `.github/workflows/android_ci.yml` path filter `PATTERN` to include `^build-logic/` so convention plugin changes always trigger CI.
  3. Adopt `bspec.kmp.library` across the 14 existing KMP modules (preserving module-specific `withHostTest {}`, `namespace`, Room KSP, and `kotlin.test` config).
- **PR 2 (`chore/build-logic-android`):**
  1. Add `bspec.android.library`, `bspec.android.compose`, `bspec.android.feature.impl`, and `bspec.android.application`.
  2. Adopt them across the 20 Android-only modules, keeping [build.gradle.kts](../../build.gradle.kts) `subprojects { tasks.withType<Test>() ... }` intact (including `ciExcludeQuarantined` exclusions).[^root-build]

## 6. Verification Gates

- `& ./scripts/agent/verify_module_boundaries.ps1` (must pass both source and resolved variant graph checks).
- `.\gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin compileKotlinIosArm64 compileKotlinIosSimulatorArm64 compileTestKotlinIosSimulatorArm64 --console=plain -q`.
- Configuration cache smoke run: run the compile command twice to verify Gradle `9.9.2` configuration-cache compatibility for `build-logic/` plugins (avoid capturing `Project` references inside task `doLast` or `tasks.configureEach` closures).
- Targeted `run_test.ps1` runs for `:core:database`, `:core:domain`, and `:app` (`AppModuleRuntimeGraphTest`), plus `verify_docs.ps1`, `doc-drift-audit`, and `check_change_selection.py`.

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^settings-gradle]: [settings.gradle.kts](../../settings.gradle.kts).
[^root-build]: [build.gradle.kts](../../build.gradle.kts).
[^libs-catalog]: [gradle/libs.versions.toml](../../gradle/libs.versions.toml).
[^app-build]: [app/build.gradle.kts](../../app/build.gradle.kts).
