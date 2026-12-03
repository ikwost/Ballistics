---
type: Migration Plan
title: 'Phase 1: KMP Domain Completion and App Shell Split'
description: Completes KMP extraction of remaining feature domain logic and user settings persistence, and splits :app into :app:androidApp and the umbrella KMP :app:shared module.
tags: [migration, kmp, phase-1, domain, shared, settings]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: data-layer
    resource: ../architecture/data-layer.md
  - id: settings-gradle
    resource: ../../settings.gradle.kts
  - id: app-graph
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt
  - id: boundaries
    resource: ../../scripts/agent/verify_module_boundaries.ps1
  - id: verify-docs
    resource: ../../scripts/agent/verify_docs.ps1
status: stable
---

# Phase 1: KMP Domain Completion & App Shell Split (`:app:androidApp` + `:app:shared`)

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 0b](phase-0b-build-logic-conventions.md)
- **Host Requirement:** Windows / Linux (iOS verified via `.klib` cross-compilation; framework linking verified in Phase 3)
- **Estimated Scope:** 3–4 PRs
- **Progress:** Complete on Windows/Linux: Settings storage ([PR #20](https://github.com/ikwost/Ballistics/pull/20)), Android app relocation ([PR #21](https://github.com/ikwost/Ballistics/pull/21)), shared appearance foundation ([PR #22](https://github.com/ikwost/Ballistics/pull/22)), Shot Timer & Ballistics TCA-ready domain extraction ([PR #28](https://github.com/ikwost/Ballistics/pull/28)), Sniper & Match TCA-ready domain extraction ([PR #29](https://github.com/ikwost/Ballistics/pull/29)), and Favorites & Target TCA-ready domain extraction ([PR #30](https://github.com/ikwost/Ballistics/pull/30)) merged. `:app:shared` now uses Metro for the appearance entry point and is enforced in `module_boundaries.init.gradle`. Pure TCA-ready `ShotTimerConfig`/`DrillTimingMode` (`:feature:shottimer:domain`) and `BallisticTrajectoryDraft`, `WezEllipseGeometry`, `DensityAltitudeResolution`, `StageCountdownState`, `MatchWindDraftState`, `ProfileFormCalculator`, `TargetSessionState`, and `GroupStringingClassifier` (`:core:domain`) are extracted into `commonMain`.

## 1. Objectives

1. Ensure **all** non-UI business logic, coordinators, and user settings persistence live in KMP `commonMain` modules so SwiftUI/TCA features in Phase 4 consume clean Kotlin use cases and repositories rather than duplicating rules in Swift.
2. Split `:app` into `:app:androidApp` (Android entry point, Navigation3 UI host, foreground service) and `:app:shared` (KMP umbrella module exporting shared logic and iOS framework binaries).
3. Update repository agent scripts, CI workflows, and OKF registries in lockstep so zero tooling breaks on the `:app` rename.

## 2. Workstream 1A — Complete KMP Domain & Settings Portability

### Feature Logic Audit (Moving Pure Logic Out of `:feature:*:impl`)

| Feature | Already in KMP | Move to KMP `:feature:<name>:domain` or `:core:domain` | Keep in Android `:impl` |
| :--- | :--- | :--- | :--- |
| `hitfactor` | `:feature:hitfactor:domain`, `HitFactorUseCases` in `:core:domain` | Nothing needed (verify `HitFactorUseCases` wraps everything cleanly) | `HitFactorViewModel`, Compose UI |
| `shottimer` | `:feature:shottimer:domain` (`ShotDetector`, `DspLock`, `ShotTimerConfig`, `DrillTimingMode`), repository/use cases in `:core:domain` | Pure TCA-ready config/preset transitions extracted (`CaliberPreset.canonicalDisplayName` in `:core:model`); keep `SavedStateHandle` wrapper in `ShotTimerConfigManager` | `ShotTimerService`, `AudioCaptureManager`, `ShotTimerViewModel`, Compose UI |
| `ballistics` | `CalculateBallisticTrajectoryUseCase`, `BallisticTrajectoryDraft`, `BallisticCsvEncoder` in `:core:domain` | Pure override/unit-conversion/custom-distance draft extracted cleanly into `BallisticTrajectoryDraft`; `BallisticTrajectoryCoordinator` keeps reactive `Flow` shell | `BallisticTableExporter` (Bitmap/PDF), `BallisticTableViewModel`, Compose UI |
| `favorites` | Profile validation, save/delete use cases & `ProfileFormCalculator` in `:core:domain` | Pure preset defaults, Miller stability, `MvTempNode` defaults, `U04` velocity unit guards, and default-100 normalization extracted into `ProfileFormCalculator` (`:core:domain`); keep Android `BigDecimal` editors and `ProfileFormSnapshotMapper` | `ProfileImageLaunchers`, `FavoritesViewModel`, `AddEditProfileViewModel`, Compose UI |
| `sniper` | `SniperBallisticsSolver`, `MonteCarloWezSimulator`, `DensityAltitudeResolver`, `ReticleGeometryMath`, `WindClockMath`, `WezEllipseGeometry`, `DensityAltitudeResolution`, `StageCountdownState`, `MatchWindDraftState` | Pure WEZ geometry, DA inversion outcomes, 90s stage countdown state machine, and match wind parsing/formatting extracted cleanly into `:core:domain`; Android retains `MutableStateFlow`/coroutine/Compose token wrappers | `SniperViewModel`, `MatchManagementViewModel`, `ReticleCanvasView` Compose UI |
| `target` | `CalculateShotGroupUseCase`, `TargetImageCoordinateMath`, `PerspectiveQuadMath`, `ShotGroupDomainFactory`, `TargetSessionState`, `GroupStringingClassifier` | Pure calibration/group reset & aspect transitions (`TargetSessionState`) and `T19` dispersion stringing rules (`GroupStringingClassifier`) extracted into `:core:domain` | `TargetScannerManager`, `TargetImageLaunchers`, `TargetAnalysisViewModel`, `TargetDomainStateHolder`, Canvas UI |
| `settings` | `:core:preferences-*`, `:core:localization`, `:feature:settings:presentation` | See User Settings unification below; re-evaluate `:feature:settings:presentation` (keep `AppearanceActionHandler` if lightweight, avoid forcing iOS TCA reducers through a KMP presenter state machine) | `SettingsViewModel`, `SettingsScreen`, `LanguagePickerBottomSheet` |

### Full `UserSettings` KMP Persistence (`:core:preferences-data`)

The shared `:core:preferences-data` module already provided the full `UserSettings` JSON codec, Okio serializer, and portable repository. This slice wires the Android writer to that repository and supplies the iOS storage location.[^data-layer]
- Android keeps its existing DataStore delegate, file location, corruption replacement, and legacy SharedPreferences migration. The shared repository handles reads, writes, and reset, using the existing JSON codec and defaults.
- The `:core:preferences-data` iOS factory opens `user_settings.json` in the app's Application Support directory and uses a caller-owned scope. The iOS host will supply that scope in a later slice.
- Verify the existing JSON encoding with `UserSettingsSerializerByteParityTest` and `UserSettingsPortableParityTest`. Exercise the Android production delegate migration and file reopen cases before delivery.

## 3. Workstream 1B — Split `:app` into `:app:androidApp` and `:app:shared`

### `:app:shared` (KMP Entry Module)
- The initial module exposes localization and appearance preferences. The iOS entry point owns the settings scope and releases the file when the host calls `close()`. Windows verifies Kotlin library compilation. Framework link and runtime verification require macOS.
- Applies `bspec.kmp.library` (Android + `iosArm64` + `iosSimulatorArm64`).
- Planned broader `commonMain` dependency scope for the umbrella framework:
  - `:core:model`, `:core:units`, `:core:ballistics-math`, `:core:preferences-model`, `:core:preferences-domain`, `:core:preferences-data`, `:core:localization`, `:core:hardware-ports`, `:core:domain`, `:core:database`, `:core:network`, `:feature:hitfactor:domain`, `:feature:shottimer:domain`.
- Planned `iosMain` additions:
  - `IosDatabaseFactory` constructing `TargetDatabase` via `Room.databaseBuilder<TargetDatabase>(name = dbPath)` + `BundledSQLiteDriver` + `MIGRATION_12_13` + `MIGRATION_13_14` + `fallbackToDestructiveMigrationFrom(true, 1..11)`.
  - `IosSharedEntry` facade exposing initialized repositories and use cases to Swift (temporarily backed by Koin `commonMain` until Phase 2 switches to Metro).
  - Static iOS framework block (`baseName = "Shared"`, `isStatic = true`, `export(...)` for public KMP modules).

### `:app:androidApp` (Relocated from `:app`)
- The Android relocation slice moves the sources, build script, ProGuard rules, and lint baseline into `app/androidApp/` and updates the CI and repository tools in the same PR.
- Replace direct `:core:domain` / `:core:model` duplication where appropriate by depending on `:app:shared` alongside `:core:data`, `:core:navigation`, `:core:common`, `:core:designsystem`, `:core:ui`, and `:feature:*:{api,impl}`.
- Retain `MainActivity`, `BallisticSpecApplication`, `AndroidManifest.xml`, `AppScreenNavigation.kt`, Android instrumentation tests, and Robolectric/Compose unit tests.

## 4. Workstream 1C — Synchronized Tooling & CI Updates (Same PR as `:app` Split)

Update active Gradle paths and file references atomically with the Android relocation:
- [settings.gradle.kts](../../settings.gradle.kts): replace `include(":app")` with `include(":app:androidApp")` and `include(":app:shared")`.
- [build.gradle.kts](../../build.gradle.kts): update `project.path == ":app"` heap/fork settings to `project.path == ":app:androidApp"`.
- [scripts/agent/verify_docs.ps1](../../scripts/agent/verify_docs.ps1): update the module regex (`:(?:app(?::(?:androidApp|shared))?|...)`), the Android app build-file check, the manifest path, and the `AppScreenNavigation` path to target the `app/androidApp` directory.[^verify-docs]
- `scripts/agent/common.ps1`, `scripts/agent/test_agent_tools.ps1`, `scripts/agent/render_all_previews.ps1`, `scripts/agent/verify_module_boundaries.ps1`, `scripts/agent/module_boundaries.init.gradle`: update `:app` expectations to `:app:androidApp` (and ensure `:app:shared` is explicitly allowed as the umbrella KMP module, while production `:feature:*:impl` modules remain isolated from `:core:data`, `:core:database`, `:core:network`, `:core:preferences-data`).[^boundaries]
- `.github/workflows/android_ci.yml` and `.github/workflows/release_nightly.yml`: use the `:app:androidApp` compile, test, lint, and release tasks and the relocated artifact paths. Add the shared module compile tasks when the shared module is introduced.
- `AGENTS.md`, `llms.txt`, and `docs/agent-workflows.md`: update module registry and ADB/test command module names.

## 5. Verification Gates

- `& ./scripts/agent/test_agent_tools.ps1` (must pass after script updates).
- `& ./scripts/agent/verify_module_boundaries.ps1` (source + resolved Android variant graphs).
- `.\gradlew :app:androidApp:assembleDebug :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 --console=plain -q`.
- `& ./scripts/agent/run_test.ps1 -Module :app:androidApp -Class AppModuleRuntimeGraphTest -q` and `UserSettingsSerializerByteParityTest`, `TargetDatabaseMigrationTest`, `AllLanguagesStringParityTest`.
- `& ./scripts/agent/verify_docs.ps1`, `doc-drift-audit`, and `check_change_selection.py`.

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^data-layer]: [data-layer.md](../architecture/data-layer.md).
[^settings-gradle]: [settings.gradle.kts](../../settings.gradle.kts).
[^app-graph]: [AndroidAppGraph.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt).
[^boundaries]: [verify_module_boundaries.ps1](../../scripts/agent/verify_module_boundaries.ps1).
[^verify-docs]: [verify_docs.ps1](../../scripts/agent/verify_docs.ps1).
