---
type: Migration Phase
title: KMP phase 1 — Extract language identity and qualify test routing
description: Moves the portable language model with its serialized identity and makes candidate test execution visible on both platforms.
tags: [migration, kotlin-multiplatform, gradle, model]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../settings.gradle.kts
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt
  - resource: ../../scripts/agent/run_test.ps1
  - resource: ../../scripts/agent/common.ps1
  - resource: ../../scripts/agent/verify_docs.ps1
  - resource: ../../.github/workflows/android_ci.yml
status: draft
---

# Phase 1 — Extract language identity and qualify test routing

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-00-qualification.md) · [Next phase](kmp-migration-phase-02-localization.md)

## Goal and archive guidance

Make one production model available to common Kotlin while Android continues to read and write its current record. Establish stock source-set and test routing before later moves. `common/multiplatform-discover-project` lines 105–151 and 304–324 explains production and test sets. `common/multiplatform-hierarchy` lines 22–116 describes the Apple intermediate sets. `android/multiplatform-android-layout` lines 19–61 and 88–108 explains the older test names and variant timing. `common/multiplatform-run-tests` lines 242–289 and `common/multiplatform-publish-lib-setup` lines 185–218 ground the current Android host test layout. [Google Android-KMP migration guide](https://developer.android.com/kotlin/multiplatform/plugin#migrate) · [Gradle dependency variants](https://docs.gradle.org/current/userguide/variant_aware_resolution.html)

## Preconditions

Phase 0 selected a qualified tuple and recorded a passing candidate. Verify the exact Gradle task option and report metadata for both the Android host and Native simulator tasks. Identify persisted language fixtures before moving a declaration. Android `UserSettings`, its factory default, serializer, and all other fields remain its existing Android types.

## Work order and files

Proposed home for the extracted declaration.

```text
core/preferences-model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/AppLanguage.kt
```

1. Add the two approved catalog aliases in `gradle/libs.versions.toml` and matching `apply false` declarations in root `build.gradle.kts`. Add `include(":core:preferences-model")` to `settings.gradle.kts` and register that module in `llms.txt`. Use explicit module build scripts during the pilot so that each graph can be inspected independently.
2. Create the build script and move only the `AppLanguage` enum from `core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt` to the proposed path above. Retain the package, enum order and values, language codes, `@Serializable`, legacy `@JsonNames("ENGLISH")`, and `fromCode` behavior. Update imports in the existing file only as required. Add `api(project(":core:preferences-model"))` in `core/model/build.gradle.kts` because callers obtain the enum through a public model.
3. Under the new module's `src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/model/`, add `AppearancePreferences.kt` and `AppearanceTheme.kt`. The previewable snapshot contains `AppearanceTheme` and `AppLanguage`. Portable theme actions use a closed system/light/dark choice. The projection has a distinct display-only `PlatformSpecific` case for an Android theme outside those choices. Its presence must not trigger a write. The repository owns persistence encoding separately from these model names.
4. Add `AppLanguageContractTest.kt` under the new module's `src/commonTest/kotlin/com/eli/ballisticspec/core/model/`. Assert the captured enum wire name and alias, `SYSTEM`, script and region distinctions, former platform language aliases, and supported language round trips. Add a scenario to the existing Android persistence test suite for a full old record with its prior language token. Test decoding and re-encoding through the Android serializer and verify adjacent unknown/default handling through the existing contract. Keep the existing FQCN of `AppLanguageModelTest`.
5. Change the runner and docs tooling in the same candidate. `scripts/agent/common.ps1` currently indexes `app`, `core`, and `feature`, indexes only conventional Android test folders, and selects legacy Gradle tasks even with `-Module`. Add discovery for `src/commonTest/kotlin`, `src/androidHostTest/kotlin`, and `src/androidDeviceTest/kotlin` in declared KMP modules. Resolve package and class and identify module/plugin instead of inferring from a common class name. When the same class name has several module owners, require an exact module/FQCN instead of widening the selector. Extend `scripts/agent/run_test.ps1` execution verification to match the resolved module/task's fresh report and require a nonempty executed set. Keep its `-Plan` and `-Classes ... -Plan` behavior.
6. Update `scripts/agent/verify_docs.ps1` and its shared test-file resolver for the new test roots and exact Gradle module strings. The current `llms.txt` comparison regex truncates a hyphenated `:core:` module and recognizes neither `:feature:settings:presentation` nor `:shared`. Test exact positive and negative cases. Update every affected resolver consumed by HTML selector parity, and add fixtures to `scripts/agent/test_agent_tools.ps1` or the appropriate existing helper test. Keep existing names and equivalent test report behavior for conventional modules.
7. Review `.github/workflows/android_ci.yml`, `.github/workflows/release_nightly.yml`, `scripts/okf/check_change_selection.py`, and `scripts/okf/doc_drift_prefilter.py` against the new module/path inventory. Existing `core/` path filters already cover this module. Add explicit KMP host test task/report collection. Expand the source-set and module classification where it really assumes `src/main`, conventional tests, or only `app/core/feature`. Document or test the `shared/` trigger with Phase 7. Preserve the Android quarantine list and avoid classifying Native test execution as JVM `Test`.

## Build and source-set contract

The plugin aliases in the example match the selected catalog names. Apply the serialization plugin here because this module owns the persisted language enum. The qualified compiler setting must yield JVM 21 bytecode for the Android target.

```kotlin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.eli.ballisticspec.core.preferences.model"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }

        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
```

Use `androidHostTest` for JVM-specific tests, `androidDeviceTest` for instrumented tests, and `commonTest` for portable source. `withHostTest` and `withDeviceTest` are opt-ins. Set `isIncludeAndroidResources = true` only on a host suite that requires Android resources. If a device suite deliberately reuses common tests, confirm its `sourceSetTreeName = "test"` and report that coverage separately. Android-KMP reads `src/androidMain/AndroidManifest.xml` when a module has a manifest. Existing Android modules keep `src/main`, `src/test`, `src/androidTest`, and `src/debug`. Keep the original variant-aware preview owners. [Android-KMP test setup](https://developer.android.com/kotlin/multiplatform/plugin#configure-host-and-device-tests) · [KMP Android test layout](https://kotlinlang.org/docs/multiplatform/multiplatform-run-tests.html)

## Parity, verification, and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), resolved module boundaries, the helper suite, and the following. A moved class must be selected by its exact package and test category. Confirm debug and release select the Android variant and actual `testAndroidHostTest` reports exist. Record configuration selection and unresolved component IDs if either variant fails.

```powershell
& .\gradlew.bat :core:preferences-model:tasks --all --console=plain
& .\gradlew.bat :core:preferences-model:outgoingVariants --console=plain
& .\scripts\agent\run_test.ps1 -Module :core:model -Class 'com.eli.ballisticspec.core.model.AppLanguageModelTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:data -Class 'com.eli.ballisticspec.data.repository.OfflineFirstUserSettingsPersistenceTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:preferences-model -Class 'com.eli.ballisticspec.core.model.AppLanguageContractTest' -q
& .\scripts\agent\test_agent_tools.ps1
```

```bash
./gradlew :core:preferences-model:compileKotlinIosArm64 :core:preferences-model:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :core:preferences-model:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.core.model.AppLanguageContractTest' --console=plain
```

Retain the first plugin resolution, cache, variant, or test failure. Verify an empty result and the wrong test category fail the evidence check, and that `-Plan` only emits the task and exact arguments. Exit after all phase evidence passes. Roll back the declaration move, exposure edge, and module include together. Keep separately tested helper improvements only if they still pass against the resulting project paths.
