---
type: Report
title: 'Autonomous refactor audit and decisions (2026-11-14)'
description: Consolidates the five-stage autonomous codebase audit, Waves 1–4 dead-code/modernization/UDF remediation, and enduring architectural decisions.
tags: [documentation, audit]
sources:
  - id: repo-policy
    resource: ../../AGENTS.md
  - id: status-ledger
    resource: ../architecture/implementation-status.md
  - id: mvi-guide
    resource: ../architecture/mvi-architecture.md
  - id: design-guide
    resource: ../architecture/design-system.md
status: stable
---

# Autonomous refactor audit and decisions (`2026-11-14`)

Consolidates the completed five-stage autonomous codebase audit and multiphase remediation pipeline on `refactor/autonomous-audit` (started after `405d2769`; `37` files changed, `+445/-275` lines across Waves 1–4; zero skipped or reverted remediation tasks; application verification recorded at Wave 5 alongside documented baseline limits).[^repo-policy] This single consolidated report replaces the temporary multi-file scratch directory previously stored under `docs/audit/`.

## 1. Remediation Outcomes (Waves 1–4)

### Wave 1 — Dead Code & Obsolete R8 Rule Purge (`1d7e386c`)

- **Core, Data & App (`W1-T1`):** Deleted unused `Companion` object in `TargetImageFileHelper.kt`; deleted unused private `G1_DRAG_TABLE`, `G7_DRAG_TABLE`, unused `cosLook`/`sinLook` locals, and redundant qualifier in `SniperBallisticsSolver.kt`; deleted unreferenced `integrateTrajectoryToDistance` in `BallisticTrajectoryMath.kt`; updated `app/proguard-rules.pro` `-keep` rules from `com.eli.ballisticspec.data.remote.*` to `com.eli.ballisticspec.data.weather.*` for `@Serializable` Open-Meteo DTOs.
- **Target Feature (`W1-T2`):** Deleted unreferenced `nextSessionEpoch`, `setTargetImageUriIfCurrent`, `clearAimPoint`, and `updateActiveGroup` in `TargetDomainStateHolder.kt`; deleted unused `currentCalibration` and `bulletRadiusPixels` in `TargetCanvasOverlay.kt`.
- **Unused Import Purge (`W1-T3`, `W1-T4`):** Removed unused imports in `BallisticDataGrid.kt`, `ValidateTrajectoryTruingUseCase.kt`, `VectorBallisticsEngine.kt`, `AppScreenNavigation.kt`, `MatchManagementViewModel.kt`, `SniperHudScreen.kt`, `SniperViewModel.kt`, `TargetAnalysisViewModel.kt`, and `ShotTimerService.kt`.

### Wave 2 — Contained Legacy Modernization (`7d073603`)

- **UI & Haptics (`W2-T1`):** Replaced deprecated Material 3 `ScrollableTabRow` + `Modifier.tabIndicatorOffset` in `MatchManagementScreen.kt` with `SecondaryScrollableTabRow` preserving tab index, padding, and surface tokens; removed unreachable pre-API-26 `vib.vibrate(durationMs)` compatibility branch in `BuzzerPlayer.kt` (`minSdk = 26`).
- **Kotlin / KTX & Exception Hygiene (`W2-T2`):** Migrated `Uri.parse(...)` to `.toUri()`, removed redundant `.toString()` and raw `e.printStackTrace()` in `ProfileImageLaunchers.kt`; cleaned single-expression string templates in `HitFactorScreen.kt`; replaced unused catch bindings with `_` in `OfflineFirstUserSettingsRepository.kt` and `AddEditProfileViewModel.kt`; removed redundant Elvis `?:` in `ValidateTrajectoryTruingUseCase.kt`; simplified `intent?.let` in `ShotTimerService.kt`.

### Wave 3 — Architectural, Dispatcher & Scope Remediation (`135b7307`)

- **Dispatcher Injection (`W3-T1`, `W3-T3`):** Removed unused `defaultLatitude`/`defaultLongitude` from `OpenMeteoWeatherDataSource.kt` and injected `ioDispatcher` (`named("IoDispatcher")`) via `DataModule.kt`; added default-valued `CoroutineDispatcher` parameters (`ioDispatcher`, `defaultDispatcher`, `mainDispatcher`) to suspend helpers in `PerspectiveWarpUtil.kt` and `BallisticTableExporter.kt`; removed raw `e.printStackTrace()` in `BallisticTableExporter.kt`.
- **Application Warmup Scope (`W3-T2`):** Updated `BallisticSpecApplication.warmUpAppAsync` to use `SupervisorJob()` with Koin `named("DefaultDispatcher")` (`DEC-007` preserves `AndroidBlePeripheralDataSource.externalScope`).

### Wave 4 — UDF/MVI & Compose State Hardening (`0b13386f`)

- **Explicit `Locale.US` & Hoisted Resources (`W4-T1`):** Passed explicit `Locale.US` to all four `"%.1f".format(...)` calls in `TrajectoryInspectorCard` (`BallisticTrajectoryChart.kt`); hoisted `stringResource(...)` reads (`match_qr_clipboard_label`, `shot_timer_hf_share_btn`, `camera_permission_required`) into Composable scope in `MatchManagementScreen.kt`, `HitFactorScreen.kt`, and `ProfileImageLaunchers.kt`.[^design-guide]
- **ViewModel/StateHolder Hardening & UDF Race Fix (`W4-T2`):** Removed `private val` from init-only constructor parameters without changing constructor arity/order/defaults across `SniperViewModel.kt`, `TargetAnalysisViewModel.kt`, `TargetDomainStateHolder.kt` (also removing unused `kotlin.math.hypot`), and `SettingsViewModel.kt`, and resolved the pre-existing `TargetDomainStateHolder` `combine` race (`DEC-008`).[^mvi-guide]

## 2. Enduring Architectural Decisions

- **`DEC-001` — Retain Documented Dormant Math Helpers:** Retained `CalculateSightScaleFactorUseCase` (`W02`), `SniperBallisticsSolver.calculateDragAcceleration`/`solveBoreAngle` (`B20`), and `ReticleCanvasGeometry.targetSizePx` (`W21`) because they correspond to documented contracts in [implementation status](../architecture/implementation-status.md) with passing unit suites; deleted only genuinely unreferenced private dead code.[^status-ledger]
- **`DEC-002` — Preserve Constructor Signatures for Koin DI & Fixtures:** Removed unused `private val` backing-field declarations while keeping constructor parameter arity, order, and defaults intact (except removing unreferenced `defaultLatitude`/`defaultLongitude` from `OpenMeteoWeatherDataSource`).
- **`DEC-003` — Default-Valued `CoroutineDispatcher` Parameters on Singletons:** Preserved `object` singletons (`PerspectiveWarpUtil`, `BallisticTableExporter`) with default-valued `CoroutineDispatcher` parameters on `suspend` functions while injecting `ioDispatcher` into `OpenMeteoWeatherDataSource` via `DataModule`.
- **`DEC-004` — Leave `TargetImageLaunchers.kt` Catch Blocks Unmodified:** Left `TargetImageLaunchers.kt` untouched due to concurrent `TargetImageOperationOwnership` and async-repair checkpoints; scoped `printStackTrace` cleanup to `BallisticTableExporter.kt` and `ProfileImageLaunchers.kt`.
- **`DEC-005` — OKF v0.3 Bundle Conformance & Index Hygiene:** Maintain valid OKF v0.3 frontmatter (`type`, `title`, `description`, `tags`, `sources`, `status`) on curated documentation concepts and regenerate deterministic indexes via `okf.py indexes --bundle docs` before delivery.
- **`DEC-007` — Retain Reflection-Inspected Fields in Koin Runtime Graph Tests:** Retained `private val` on `AndroidBlePeripheralDataSource.externalScope` (asserted against `ApplicationScope`) and `SniperViewModel.stageCountdownClock` (asserted against singleton `StageCountdownClock`) because `AppModuleRuntimeGraphTest` inspects them via `getDeclaredField`.[^mvi-guide]
- **`DEC-008` — `TargetDomainStateHolder` `combine` Profile-Unit Race Fix:** Removed `syncedActiveProfileFlow = activeProfileFlow.onEach { ... lastAppliedProfile = activeProfile }`, which previously mutated `lastAppliedProfile` before `combine(...)` and rendered `if (activeProfile != lastAppliedProfile)` unreachable. Updating `lastAppliedProfile` inside the `combine` branch (and omitting `unitSettings.turretIncrement` in the active-profile `else` branch) preserved rifle-specific turret clicks and restored `TargetAnalysisViewModelTest` (`27/27`) and `TargetDomainStateHolderTest`.[^status-ledger]
- **`DEC-009` — Preserve `Locale.Category.FORMAT` Cache Key & Separate Pre-Existing `lintDebug` Errors:** Retained `java.util.Locale.getDefault(java.util.Locale.Category.FORMAT)` in `BallisticTrajectoryChart.kt` `remember(...)` key (`labelLayoutCache`) because replacing it with `LocalLocale.current.platformLocale` broke `BallisticTrajectoryChartCacheRetentionTest > textAndNumericLocalesIndependentlyInvalidateSameResultAndResources`. Left pre-existing baseline lint errors (`:app`-manifest `VIBRATE` permission scope on `BuzzerPlayer.kt` and untouched baseline lint items across 6 modules) separate from Waves 1–4 zero-regression status.[^design-guide]

## 3. Historical Wave 5 Verification Summary (`2026-11-14`)

Recorded at Wave 5 closure (`NOT_RUN` items remain unexecuted unless separately re-verified):
- **Kotlin Compilation:** `./gradlew compileDebugKotlin` `PASS` (`198` actionable tasks).
- **Targeted Host Suites:** `28` unique test classes (`336` tests, `0` failures/errors/skipped across the multi-module sweep and post-revert `:core:ui`/`:app` chart cache retention sweep). Unfiltered Gradle tests and instrumentation tests were `NOT_RUN`.
- **Android Lint (`./gradlew lintDebug --continue`):** `16/22` modules passed cleanly (`:core:domain`, `:core:common`, `:core:model`, `:core:navigation`, `:core:data`, `:feature:hitfactor:{api,impl}`, `:feature:ballistics:{api,impl}`, `:feature:settings:{api,impl}`, `:feature:favorites:{api,impl}`, `:feature:shottimer:api`, `:feature:sniper:{api,impl}`, `:feature:target:api`); `6` modules reported `20` pre-existing/intentional baseline items (`:core:designsystem`, `:core:ui` `BallisticTrajectoryChart.kt` `NonObservableLocale` per `DEC-009`, `:feature:favorites:impl`, `:feature:shottimer:impl`, `:feature:target:impl`, `:app`).
- **Boundaries, Strings & Docs:** `verify_module_boundaries.ps1 -SourceOnly` (`201` files), `verify_strings.ps1` (`75` locales, `1,210` keys), and `verify_docs.ps1` (`3,063` docs, `158` OKF concepts) passed at Wave 5; resolved variant graphs and live device checks remained separate.

[^repo-policy]: [AGENTS.md](../../AGENTS.md).
[^status-ledger]: [Implementation status](../architecture/implementation-status.md).
[^mvi-guide]: [MVI and module boundaries](../architecture/mvi-architecture.md).
[^design-guide]: [Design system and numeric fields](../architecture/design-system.md).
