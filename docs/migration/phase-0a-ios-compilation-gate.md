---
type: Migration Plan
title: 'Phase 0a: iOS Room KSP and Cross-Compilation CI Gate'
description: Enables unconditional Room KSP code generation for iOS targets and enforces iOS klib cross-compilation in Android CI without requiring a macOS host.
tags: [migration, kmp, phase-0a, room, ksp, ci]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: db-gradle
    resource: ../../core/database/build.gradle.kts
  - id: ci-yml
    resource: ../../.github/workflows/android_ci.yml
  - resource: ../../gradle.properties
status: stable
---

# Phase 0a: iOS Room KSP and Cross-Compilation CI Gate

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Host Requirement:** Windows / Linux (`ubuntu-latest` CI; no macOS required)
- **Target PR:** 1 PR (`chore/kmp-ios-foundations`)
- **Progress:** Merged to `master` in [PR #17](https://github.com/ikwost/Ballistics/pull/17).

## 1. Objective

Verify that all 14 existing KMP modules compile cleanly for `iosArm64` and `iosSimulatorArm64` `.klib` targets on Windows and Linux CI, fixing the Room KSP `isMacOs` exclusion and locking the Shared KMP Core + Native UI (Compose + iOS TCA) + Metro DI direction in [ADR-011](../architecture/ADR-011-kmp-shared-logic-native-ui.md).[^adr-011]

## 2. Work Items

1. **Remove macOS-only KSP guard (`core/database/build.gradle.kts`):**[^db-gradle]
   - Register `kspAndroid`, `kspIosArm64`, and `kspIosSimulatorArm64` unconditionally with `libs.androidx.room.compiler` so `TargetDatabaseConstructor` actuals generate on Windows and Linux hosts.
2. **Enforce iOS `.klib` cross-compilation in CI (`.github/workflows/android_ci.yml`):**[^ci-yml]
   - Add step `Cross-compile iOS klibs (no macOS link)` inside `android-gate` (guarded by `steps.scope.outputs.run_android == 'true'`) running:
     `./gradlew compileKotlinIosArm64 compileKotlinIosSimulatorArm64 compileTestKotlinIosSimulatorArm64 --console=plain`
   - Raise `android-gate` `timeout-minutes` from `25` to `35` to accommodate Kotlin/Native distribution download.
3. **Architecture & OKF Registration:**
   - Record [ADR-011](../architecture/ADR-011-kmp-shared-logic-native-ui.md) and register it in [Architecture README](../architecture/README.md) and [Architecture Index](../architecture/index.md).

## 3. Windows Verification Matrix

| Check | Command / Scope | Recorded Result |
| :--- | :--- | :--- |
| iOS main `.klib` compile | `.\gradlew compileKotlinIosArm64 compileKotlinIosSimulatorArm64 compileTestKotlinIosSimulatorArm64 --console=plain -q` | **PASS** (14 modules for each main target) |
| iOS test `.klib` compile | Same Gradle invocation and simulator test task outcomes | **PASS** (12 modules; `:core:model` and `:core:database` reported `NO-SOURCE`) |
| Room exported schemas | Compare raw hashes for `9.json`–`14.json` against `origin/master` | **PASS** (all six byte-identical) |
| Android compile regression | `.\gradlew :core:database:compileAndroidMain :app:androidApp:compileDebugKotlin --console=plain -q` | **PASS** (exit `0`) |
| Database host tests | `& ./scripts/agent/run_test.ps1 -Module :core:database -Class TargetDatabaseMigrationTest -q` (6 cases) and `TargetDatabaseDriverModeTest` (2 cases) | **PASS** |
| Production module boundaries | `& ./scripts/agent/verify_module_boundaries.ps1` | **PASS** (source check and 28 resolved Android production classpaths) |
| Agent helpers | `& ./scripts/agent/test_agent_tools.ps1` | **PASS** (rerun with access to installed Node) |
| OKF & docs gate | `& ./scripts/agent/verify_docs.ps1` | **PASS** (exit `0`) |
| Doc-drift audit | Stage A + `doc-drift-auditor` on `core/database/build.gradle.kts` & `android_ci.yml` | **PASS** (`NO_UPDATE_NEEDED`) |
| Change selection | `check_change_selection.py` against `origin/master` | **PASS** (exit `0`) |
| iOS link / SKIE / Xcode / simulator | Framework linking, Swift export, SwiftUI/TCA build, runtime | **NOT_RUN** (no macOS host) |

## 4. Exit Criteria to Enter Phase 0b

- P0a changes are reviewed, committed on `chore/kmp-ios-foundations`, pushed, and merged to `master` (or explicitly carried forward as the active base).

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^db-gradle]: [core/database/build.gradle.kts](../../core/database/build.gradle.kts).
[^ci-yml]: [.github/workflows/android_ci.yml](../../.github/workflows/android_ci.yml).
