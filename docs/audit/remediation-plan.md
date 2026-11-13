---
type: Report
title: 'Stage 2 multiphase remediation plan'
description: Dependency-ordered five-wave remediation plan approved for autonomous execution across all BallisticSpec modules.
tags: [audit, plan]
sources:
  - resource: ../../AGENTS.md
  - resource: findings.md
  - resource: DECISIONS.md
status: stable
---

# Multiphase Remediation Plan (`STATUS: APPROVED_FOR_EXECUTION`)

## Wave 1 — Safe Dead Code & Unused Resource/Import Purge

- **Task `W1-T1`**: Core & App Dead Code & Obsolete R8 Rules Purge (4 files)
  - **Files Touched**:
    1. `core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt`
    2. `core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt`
    3. `core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt`
    4. `app/proguard-rules.pro`
  - **Exact Change Specification**: Delete unused `Companion` object in `TargetImageFileHelper.kt`; delete unused `G1_DRAG_TABLE`, `G7_DRAG_TABLE`, `cosLook`/`sinLook` locals, and redundant qualifier in `SniperBallisticsSolver.kt`; delete unused `integrateTrajectoryToDistance` in `BallisticTrajectoryMath.kt`; update obsolete `com.eli.ballisticspec.data.remote.*` keep rules to `com.eli.ballisticspec.data.weather.*` in `app/proguard-rules.pro`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:data:compileDebugKotlin :core:domain:compileDebugKotlin :core:domain:testDebugUnitTest --tests "com.eli.ballisticspec.domain.util.BallisticTrajectoryMathTest" --tests "com.eli.ballisticspec.domain.util.SniperBallisticsSolverTest"`

- **Task `W1-T2`**: Feature Target Dead Code Purge (2 files)
  - **Files Touched**:
    1. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt`
    2. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt`
  - **Exact Change Specification**: Delete unreferenced `nextSessionEpoch`, `setTargetImageUriIfCurrent`, `clearAimPoint`, and `updateActiveGroup` in `TargetDomainStateHolder.kt`; delete unused `currentCalibration` and `bulletRadiusPixels` in `TargetCanvasOverlay.kt`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :feature:target:impl:compileDebugKotlin :feature:target:impl:testDebugUnitTest --tests "com.eli.ballisticspec.ui.target.TargetDomainStateHolderTest"`

- **Task `W1-T3`**: Core & App Unused Import Purge (4 files)
  - **Files Touched**:
    1. `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/grid/BallisticDataGrid.kt`
    2. `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ValidateTrajectoryTruingUseCase.kt`
    3. `core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt`
    4. `app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt`
  - **Exact Change Specification**: Remove all unused import directives in those 4 files.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:ui:compileDebugKotlin :core:domain:compileDebugKotlin :app:compileDebugKotlin`

- **Task `W1-T4`**: Feature Modules Unused Import Purge (5 files)
  - **Files Touched**:
    1. `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementViewModel.kt`
    2. `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt`
    3. `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt`
    4. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModel.kt`
    5. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt`
  - **Exact Change Specification**: Remove all unused import directives in those 5 files.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :feature:sniper:impl:compileDebugKotlin :feature:target:impl:compileDebugKotlin :feature:shottimer:impl:compileDebugKotlin`

## Wave 2 — Contained Legacy Modernization

- **Task `W2-T1`**: Material 3 TabRow Modernization & Pre-API-26 Vibration Cleanup (2 files)
  - **Files Touched**:
    1. `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt`
    2. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt`
  - **Exact Change Specification**: Replace deprecated `ScrollableTabRow` + `Modifier.tabIndicatorOffset` with `SecondaryScrollableTabRow` in `MatchManagementScreen.kt`; remove dead pre-API-26 `vib.vibrate(durationMs)` branch in `BuzzerPlayer.kt`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :feature:sniper:impl:compileDebugKotlin :feature:sniper:impl:testDebugUnitTest --tests "com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementContentTest" :feature:shottimer:impl:compileDebugKotlin`

- **Task `W2-T2`**: Idiomatic Kotlin, KTX `toUri()`, & Exception Cleanup (5 files)
  - **Files Touched**:
    1. `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileImageLaunchers.kt`
    2. `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt`
    3. `core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt`
    4. `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ValidateTrajectoryTruingUseCase.kt`
    5. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt`
  - **Exact Change Specification**: Use `.toUri()`, remove redundant `.toString()` and `e.printStackTrace()` in `ProfileImageLaunchers.kt`; simplify single-expression string templates in `HitFactorScreen.kt`; replace unused catch `e` with `_` in `OfflineFirstUserSettingsRepository.kt`; remove redundant Elvis `?:` in `ValidateTrajectoryTruingUseCase.kt`; simplify `intent?.let` in `ShotTimerService.kt`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:data:compileDebugKotlin :core:domain:compileDebugKotlin :feature:favorites:impl:compileDebugKotlin :feature:hitfactor:impl:compileDebugKotlin :feature:shottimer:impl:compileDebugKotlin`

## Wave 3 — Architectural & Boundary Remediation

- **Task `W3-T1`**: `OpenMeteoWeatherDataSource` & `DataModule` Dispatcher Injection (2 files)
  - **Files Touched**:
    1. `core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt`
    2. `core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt`
  - **Exact Change Specification**: Remove unused `defaultLatitude`/`defaultLongitude`, inject `ioDispatcher: CoroutineDispatcher = Dispatchers.IO`, wire `named("IoDispatcher")` in `DataModule.kt`, and clean unused catch `e` parameters.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:data:compileDebugKotlin :core:data:testDebugUnitTest --tests "com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSourceTest" :app:testDebugUnitTest --tests "com.eli.ballisticspec.AppModuleKoinTest"`

- **Task `W3-T2`**: `BallisticSpecApplication` Structured Scope & `AndroidBlePeripheralDataSource` Cleanup (2 files)
  - **Files Touched**:
    1. `app/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt`
    2. `core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt`
  - **Exact Change Specification**: Use `SupervisorJob()` + Koin `named("DefaultDispatcher")` in `BallisticSpecApplication.warmUpAppAsync`; remove `private val` from unused `externalScope` parameter in `AndroidBlePeripheralDataSource.kt`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:data:compileDebugKotlin :app:compileDebugKotlin :app:testDebugUnitTest --tests "com.eli.ballisticspec.AppModuleRuntimeGraphTest"`

- **Task `W3-T3`**: `PerspectiveWarpUtil` & `BallisticTableExporter` Injectable Dispatchers (2 files)
  - **Files Touched**:
    1. `core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt`
    2. `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt`
  - **Exact Change Specification**: Add default-valued `CoroutineDispatcher` parameters to `PerspectiveWarpUtil` and `BallisticTableExporter` suspend methods and remove raw `e.printStackTrace()` in `BallisticTableExporter.kt`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:data:compileDebugKotlin :core:data:testDebugUnitTest --tests "com.eli.ballisticspec.data.scanner.PerspectiveWarpUtilTest" :feature:ballistics:impl:compileDebugKotlin :feature:ballistics:impl:testDebugUnitTest --tests "com.eli.ballisticspec.ui.ballistics.BallisticTableExporterTest"`

## Wave 4 — UDF/MVI & Compose State Hardening

- **Task `W4-T1`**: Compose Observable Locale & Configuration-Aware Resource Reads (4 files)
  - **Files Touched**:
    1. `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt`
    2. `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt`
    3. `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt`
    4. `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileImageLaunchers.kt`
  - **Exact Change Specification**: Pass explicit `Locale.US` in `TrajectoryInspectorCard` formatting; hoist `stringResource(...)` into composable scopes for `MatchManagementScreen`, `HitFactorScreen`, and `ProfileImageLaunchers`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :core:ui:compileDebugKotlin :feature:sniper:impl:compileDebugKotlin :feature:hitfactor:impl:compileDebugKotlin :feature:favorites:impl:compileDebugKotlin`

- **Task `W4-T2`**: ViewModel & StateHolder Retained-Field Encapsulation (4 files)
  - **Files Touched**:
    1. `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt`
    2. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModel.kt`
    3. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt`
    4. `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt`
  - **Exact Change Specification**: Remove `private val` from init-only constructor parameters in those 4 classes while preserving constructor signatures; convert `delay(50L)` in `SniperViewModel.kt` to `delay(50.milliseconds)`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew :feature:sniper:impl:testDebugUnitTest --tests "com.eli.ballisticspec.feature.sniper.ui.SniperViewModelTest" :feature:target:impl:testDebugUnitTest --tests "com.eli.ballisticspec.ui.target.TargetAnalysisViewModelTest" :feature:settings:impl:testDebugUnitTest --tests "com.eli.ballisticspec.ui.settings.SettingsViewModelTest"`

## Wave 5 — Final Verification, Documentation Gate, & Hygiene Sweep

- **Task `W5-T1`**: Full Module Compilation, Targeted Unit Test Suite, & Boundary Gates
  - **Exact Change Specification**: Execute `./gradlew compileDebugKotlin`, targeted unit test suites across all modified modules, `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly`, and `& ./scripts/agent/verify_strings.ps1`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `./gradlew compileDebugKotlin` and `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly`

- **Task `W5-T2`**: Stage 5 Final Report & Docs/OKF Gate
  - **Exact Change Specification**: Generate `docs/audit/FINAL_REPORT.md`, refresh OKF indexes (`python -B scripts/okf/okf.py indexes --bundle docs`), verify `& ./scripts/agent/verify_docs.ps1`, commit final audit artifacts on `refactor/autonomous-audit`, and update `docs/audit/STATE.md` to `STAGE 5: COMPLETED`.
  - **Worker Model**: `gemini-4-hydrogen (xhigh)`
  - **Verification Command**: `& ./scripts/agent/verify_docs.ps1`
