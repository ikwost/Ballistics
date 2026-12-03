---
type: Architecture Guide
title: MVI and module boundaries
description: Describes observable UI state, use-case orchestration, and module ownership.
tags: [architecture, mvi, modules]
sources:
  - resource: ../../settings.gradle.kts
  - resource: ../../core/model/build.gradle.kts
  - resource: ../../core/domain/build.gradle.kts
  - resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UnitSynchronizationError.kt
  - id: core-ui-domain-edge
    resource: ../../core/ui/build.gradle.kts
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/ImageAcquisitionDependencies.kt
  - resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt
  - resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/MainActivityViewModel.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureBindings.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/di/SniperFeatureBindings.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerServiceDependencies.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt
  - resource: ../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/Result.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageAcquisitionRepository.kt
  - resource: ../../core/preferences-domain/build.gradle.kts
  - resource: ../../core/preferences-domain/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/domain/AppearancePreferencesRepository.kt
  - resource: ../../core/preferences-domain/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/domain/SetAppearancePreferenceUseCase.kt
  - resource: ../../feature/settings/presentation/src/commonMain/kotlin/com/eli/ballisticspec/feature/settings/presentation/AppearanceActionHandler.kt
  - resource: ../../feature/settings/presentation/src/commonMain/kotlin/com/eli/ballisticspec/feature/settings/presentation/AppearanceSettingsPresenter.kt
  - resource: ../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppearanceGraph.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppearanceSettings.kt
  - resource: ../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppGraph.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppGraph.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosHostBridge.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesQualifiers.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesBindings.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/di/DatabaseBindings.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/di/NetworkBindings.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidImageAcquisitionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidAppearancePreferencesRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/UiMessageManager.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticPreviewEnvironment.kt
  - id: boundary-verifier
    resource: ../../scripts/agent/verify_module_boundaries.ps1
  - resource: ../../scripts/agent/module_boundaries.init.gradle
  - resource: ../../scripts/agent/test_module_boundaries.ps1
status: stable
---

# MVI and module boundaries

- **Observable State & Action Boundaries ([ADR-001](ADR-001-mvi-architecture.md)):**
  - Features expose immutable observable state and route discrete actions through feature action/use-case boundaries, while continuous Canvas pan/zoom can remain local UI state.
  - ViewModels expose state via `combine`/`stateIn` (`WhileSubscribed`), `MutableStateFlow`/`asStateFlow`, or explicit backing fields (`field =`). `MainActivityViewModel.deepLinkEvents` uses `SharedFlow<NavKey>` for navigation events; app-wide transient messages use state-based `UiMessageManager`/`AppSnackbarManager`.
  - Android domain use cases use `core.model.Result<D,E>` with contract-specific errors where applicable. Global unit changes coordinate repositories sequentially ([settings](../features/settings-prefs.md), [unit contract](unit-system.md), `APP-01`/`APP-02` in [implementation status](implementation-status.md)).
- **Module Architecture & Boundary Enforcement ([ADR-002](ADR-002-multi-module.md), [settings.gradle.kts](../../settings.gradle.kts)):**
  - Separates `:app:androidApp` Metro `1.6.1` `AndroidAppGraph` (`BallisticMetroViewModelFactory`, `LocalMetroViewModelFactory`, `LocalAppSnackbarManager`, `ImageAcquisitionDependenciesProvider`), `:app:shared` Metro `1.6.1` + Touchlab SKIE `0.10.16` `XCFramework("Shared")` KMP assembly (`SharedAppearanceEntryPoint` / `IosAppearanceSettings`, `SharedAppGraph` / `IosAppGraph` / `IosAppGraphFactory`, and `IosHostBootstrap` / `IosSettingsBridge` / `IosTrajectoryBridge` / `IosFavoritesBridge` / `IosMatchBridge` / `IosSniperBridge` exporting the 10 public KMP contracts while encapsulating `:core:database`, `:core:network`, and `:core:preferences-data`), core modules (`:core:domain` applies Metro `1.6.1`, defines `@IoDispatcher`/`@DefaultDispatcher`/`@ApplicationScope` in `CoroutinesQualifiers.kt` plus `CoroutinesBindings`, owns shared repository interfaces, contributed `@SingleIn(AppScope::class)` `DefaultActiveSessionRepository`, and 57 `@Inject` domain use cases; `:core:database` owns Room KMP v14 persistence and Metro `DatabaseBindings`; `:core:network` owns Ktor weather, text envelopes, and Metro `NetworkBindings`; `:core:hardware-ports` owns BLE/sensor/scanner/image/timer hardware contracts; `:core:data` owns Android hardware/DataStore implementations and Metro `AndroidDataBindings`; `:core:ui` exposes `AppSnackbarManager`/`LocalAppSnackbarManager` and `ImageAcquisitionDependenciesProvider`/`LocalImageAcquisitionRepository`), and seven feature API/implementation pairs (with Metro `*UseCases`, contributed ViewModels / `@AssistedInject` `SavedStateHandle` ViewModels, `SettingsFeatureBindings`, `SniperFeatureBindings`, and `ShotTimerServiceDependenciesProvider`). Gradle modules define ownership. Feature implementations depend on feature APIs for cross-feature calls. See [UI navigation](ui-navigation.md) and [Data layer](data-layer.md).
  - `:core:model` and `:core:domain` declare Android and iOS targets with `commonMain` and `commonTest` alongside `androidMain` and `androidHostTest` (`core/domain/src/test/java` and `core/domain/src/test/resources`). `:core:model` `commonMain` owns all 19 model sources (including `UnitSynchronizationError`), `:core:ballistics-math` owns `JavaCompatibleRandom`, `PointF`, `PerspectiveQuad`, and `DensityAltitudeResolver`, `:core:hardware-ports` owns the 6 shared hardware/media contracts (`BlePeripheralRepository`, `DeviceSensorRepository`, `DocumentScannerEngine`, `ImageAcquisitionRepository`, `ImageFileRepository`, `ShotTimerController`), and `:core:domain` `commonMain` owns all 87 remaining production domain sources (shared repository interfaces, `CoroutinesQualifiers.kt`, `CoroutinesBindings.kt`, `DefaultActiveSessionRepository`, all domain use cases, `BallisticTrajectoryDraft`, `ProfileFormCalculator`, `TargetSessionState`, `GroupStringingClassifier`, `WezEllipseGeometry`, `DensityAltitudeResolution`, `StageCountdownState`, `MatchWindDraftState`, ballistic/WEZ/target-math engines, `MatchExchangeManager`, CSV/photo/wind/reticle geometry helpers, and expect concurrency/GZIP contracts, with `androidMain`/`iosMain` actuals and zero files remaining in `core/domain/src/main/java`).
  - The shared settings modules own language and appearance models (`:core:preferences-model`), stable message identities (`:core:localization`), and single-field appearance updates (`:core:preferences-domain`). The preferences repository contract exposes a flow of committed values and applies each change to the current record in one store transaction. The portable use case reports applied or failed writes and propagates cancellation. The passive Android appearance binding delegates to the existing full-record writer. Android reset keeps its existing repository and use cases.
  - `:feature:settings:presentation` supplies the shared appearance action handler consumed by the existing Android `SettingsViewModel`. The portable presenter has a screen-owned scope, observes committed values, and serializes writes. Closing a session cancels its work, and read retry restarts observation. The native iOS SwiftUI/TCA host (`app/iosApp` / `BallisticSpecIOS`) drives Settings via `IosSettingsBridge`, Ballistics via `IosTrajectoryBridge`, Favorites via `IosFavoritesBridge`, Match Management via `IosMatchBridge`, and Sniper Mode / CoreMotion / CoreBluetooth via `IosSniperBridge` (`UserSettings` / domain use cases) rather than hosting `AppearanceSettingsPresenter` directly.
  - All seven production `:feature:*:impl` modules exclude `:core:data`, `:core:database`, `:core:network`, and `:core:preferences-data` (`APP-17`). Target and Favorites acquire images via the shared `ImageAcquisitionRepository` contract. Android owns the adapter and the lazy singleton sensor, weather, and BLE bindings. Only Ballistics, Target, and Favorites retain `testImplementation(project(":core:data"))` for real implementation fixtures.

`:core:ui` encapsulates `:core:domain` with `implementation(project(":core:domain"))` rather than leaking domain types via `api(...)`.[^core-ui-domain-edge]

The [source verifier](../../scripts/agent/verify_module_boundaries.ps1) checks production references to the Android `:core:data` package. The [Gradle verifier](../../scripts/agent/module_boundaries.init.gradle) checks all four data-module edges on resolved debug and release classpaths and verifies KMP Android consumer/library edges including `:app:shared`. `-SourceOnly` leaves Gradle graphs `NOT_RUN`. See the [fixture suite](../../scripts/agent/test_module_boundaries.ps1).[^boundary-verifier] `AppModuleRuntimeGraphTest` verifies repository factory/singleton lifetimes, qualified `@IoDispatcher`/`@DefaultDispatcher`/`@ApplicationScope` bindings, BLE `ApplicationScope` identity, 11 ViewModel roots, and inactive sensor/BLE/network bindings on simple resolution (distinct from `AndroidAppMetroGraphTest` graph creation checks and hardware integration), and uses Java reflection (`getDeclaredField`) on 8 `private val` backing fields across 7 classes (`AndroidBlePeripheralDataSource.externalScope`, `AndroidImageAcquisitionRepository.imageFileHelper`, `TargetImageFileHelper.ioDispatcher`, `SniperViewModel.stageCountdownClock`, `SniperViewModel.appSnackbarManager`, and `defaultDispatcher` on `CalculateSniperSolutionUseCase`, `SimulateWezHitProbabilityUseCase`, and `ValidateTrajectoryTruingUseCase`)—retain all 8 backing properties.

- **Runtime `*Route` vs. Preview `*Screen`/`*Content` Split:**
  - `*Route` composables bind Metro ViewModels (`metroViewModel()`), collect lifecycle-aware state, and own platform side effects (clipboard/share, permissions, image launchers via `rememberImageAcquisitionRepository()`, and `SniperHudRoute`'s local `FLAG_KEEP_SCREEN_ON` window flag coordinated with `LocalKeepScreenOnEnabled` plus haptics, while `MainActivity` provides `LocalMetroViewModelFactory`/`LocalAppSnackbarManager` and owns the app-wide foreground `FLAG_KEEP_SCREEN_ON` lifecycle effect).
  - Visual `*Screen`/`*Content` composables accept state and callbacks (plus optional focused dependencies like Sniper's truing validator) so debug previews can render deterministic fixtures inside `BallisticPreviewEnvironment` ([Design system](design-system.md)).
- **Nondevice Integration Checkpoints (`2026-10-19`):**
  - **Cooperative Cancellation:** Bounded software verification for captured-context cooperative checks inside active solver loops (synchronous APIs retain no-op checkers; job cancellation alone is not substituted for active-work assertions).
  - **Monotonic HUD Countdown:** Verified bounded state holder using an action-time monotonic deadline.
  - **Sequential Partial-Save:** See canonical persistence closure rules in [Data layer](data-layer.md).

[^core-ui-domain-edge]: [core/ui/build.gradle.kts](../../core/ui/build.gradle.kts).
[^boundary-verifier]: [verify_module_boundaries.ps1](../../scripts/agent/verify_module_boundaries.ps1).
