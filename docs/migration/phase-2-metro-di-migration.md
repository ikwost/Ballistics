---
type: Migration Plan
title: 'Phase 2: Koin to Metro Compile-Time DI Migration'
description: Replaces Koin 4.2.2 across shared KMP and Android modules with Metro compile-time dependency injection graphs for AndroidAppGraph and IosAppGraph.
tags: [migration, kmp, phase-2, metro, di, koin]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: libs-catalog
    resource: ../../gradle/libs.versions.toml
  - id: app-module
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/AppModule.kt
  - id: domain-module
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/di/DomainModule.kt
  - id: data-module
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt
  - id: app-class
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt
  - id: shared-appearance-graph
    resource: ../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppearanceGraph.kt
  - id: ios-appearance-settings
    resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppearanceSettings.kt
  - id: domain-qualifiers
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesQualifiers.kt
  - id: coroutines-bindings
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesBindings.kt
  - id: database-bindings
    resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/di/DatabaseBindings.kt
  - id: network-bindings
    resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/di/NetworkBindings.kt
  - id: android-data-bindings
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt
  - id: shared-app-graph
    resource: ../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppGraph.kt
  - id: ios-app-graph
    resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppGraph.kt
  - id: android-app-graph
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt
  - id: settings-feature-bindings
    resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureBindings.kt
  - id: sniper-feature-bindings
    resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/di/SniperFeatureBindings.kt
  - id: shot-timer-service-deps
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerServiceDependencies.kt
status: draft
---

# Phase 2: Koin → Metro Compile-Time DI Migration

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 1](phase-1-kmp-domain-and-app-split.md)
- **Host Requirement:** Windows / Linux (iOS graph verified via `.klib` cross-compilation; iOS framework link verified in Phase 3)
- **Estimated Scope:** 4 PRs

## 1. Objective

Replace Koin `4.2.2` (`koin-compiler`, runtime reflection/service-locator modules) with **Metro** (`dev.zacsweers.metro`) compile-time DI across `:app:shared`, `:app:androidApp`, `:core:*`, and `:feature:*:impl`, following the pattern in `JetBrains/kotlinconf-app` (`AppGraph` + platform `@DependencyGraph` + `metrox-viewmodel-compose`) while preserving all 11 ViewModels, Navigation3 entry scoping, `SavedStateHandle` support, and `ShotTimerService`.

## 2. Current Koin Inventory (39 Source/Test Sites)

1. **Graph & Module Definitions (10 files):**
   - Root & domain: `AppModule.kt`, `DomainModule.kt`, `DataModule.kt`, `BallisticSpecApplication.kt`.[^app-module][^domain-module][^data-module][^app-class]
   - Feature modules (7): `BallisticsFeatureModule`, `FavoritesFeatureModule`, `HitFactorFeatureModule`, `SettingsFeatureModule`, `ShotTimerFeatureModule`, `SniperFeatureModule`, `TargetFeatureModule`.
2. **UI & Service Consumers (14 files):**
   - `koinViewModel`: `MainActivity`, `AppScreenNavigation`, `BallisticTableScreen`, `FavoritesScreen`, `AddProfileScreen`, `HitFactorScreen`, `SettingsScreen`, `ShotTimerScreen`, `ShotTimerHistoryScreen`, `SniperHudScreen`, `MatchManagementScreen`, `TargetAnalysisScreen` (covering all 11 ViewModels).
   - `koinInject`: `ProfileImageLaunchers.kt`, `TargetImageLaunchers.kt`.
   - `KoinComponent`: `ShotTimerService.kt`.
3. **Tests & Fixtures (13 files):**
   - DI graph tests: `AppModuleKoinTest`, `AppModuleRuntimeGraphTest`, `SettingsKoinWiringTest`, `MainActivityLaunchRoutingTest`.
   - `startKoin` / `Koin` fixtures: `AddProfileContentTest`, `HitFactorLifetimeBoundaryFixture`, `HitFactorRouteReentryFixture`, `ShotTimerCaptureFailureTest`, `ShotTimerDraftOwnershipFixture`, `ShotTimerDraftOwnershipRoomIntegrationFixture`, `ShotTimerDraftOwnershipWaitAwareFixture`, `ShotTimerDraftOwnershipWaitAwareV2Fixture`, `ShotTimerServiceInputBoundaryTest`, `ShotTimerServiceLifecycleAndFocusTest`.

## 3. Target Metro Graph Architecture

### Toolchain & Dependencies ([libs.versions.toml](../../gradle/libs.versions.toml))[^libs-catalog]
- Pinned `metro = "1.6.1"` (`dev.zacsweers.metro`) in `libs.versions.toml` and verified compatibility with Kotlin `2.4.21` (Android JVM, iOS `.klib` targets, and Gradle `9.9.2` configuration cache) on `:app:shared`.
- `:app:shared` wires `SharedAppearanceEntryPoint`, `SharedAppearanceBindings`, `SharedAppearanceGraph` (`commonMain`), `IosAppearanceBindings`, `IosAppearanceGraph`, and `IosAppearanceSettings` (`iosMain`) via Metro (merged in PR #23, `26c5730d`).[^shared-appearance-graph][^ios-appearance-settings]
- P2.1 (merged in PR #24, `d3da8a1f`) wired `:core:domain`: `CoroutinesQualifiers.kt` defines `@IoDispatcher`, `@DefaultDispatcher`, and `@ApplicationScope`; `DefaultActiveSessionRepository` is `@SingleIn(AppScope::class) @ContributesBinding(AppScope::class) @Inject`; all 57 injectable domain use cases carry `@Inject` and qualified dispatcher bindings (`DomainMetroGraphTest` verifies graph resolution and routing).[^domain-qualifiers]
- P2.2 (merged in PR #25, `f2f35899`) wired `:core:domain` (`CoroutinesBindings`), `:core:database` (`DatabaseBindings`), `:core:network` (`NetworkBindings`), `:core:data` (`AndroidDataBindings`), and `:app:shared` (`SharedAppGraph` / `IosAppGraph` / `IosAppGraphFactory`).[^coroutines-bindings][^database-bindings][^network-bindings][^android-data-bindings][^shared-app-graph][^ios-app-graph]
- P2.3 is implemented via dual-binding Metro coexistence across `:core:ui`, all 7 `:feature:*:impl` modules, and `:app:androidApp` (`metrox-viewmodel` + `metrox-viewmodel-compose` `1.6.1`, `BallisticMetroViewModelFactory`, `AndroidAppGraph`, `SettingsFeatureBindings`, `SniperFeatureBindings`, and `ShotTimerServiceDependenciesProvider`), while Compose screens, `BallisticSpecApplication`, `MainActivity`, and the 13 Koin test fixtures retain Koin `4.2.2` until P2.4 runtime cutover.[^android-app-graph][^settings-feature-bindings][^sniper-feature-bindings][^shot-timer-service-deps]
- Note: Future convention cleanup (`bspec.metro` toggle inside `build-logic/`) may be folded into P2.4 once Koin is removed.

### Scopes & Typed Qualifiers (`:core:domain` or `:core:common`)
Replace stringly-typed `named("IoDispatcher")`, `named("DefaultDispatcher")`, `named("ApplicationScope")` and the legacy unqualified `CoroutineDispatcher` binding with compile-time `@Qualifier` annotations:
- `@Qualifier annotation class IoDispatcher`
- `@Qualifier annotation class DefaultDispatcher`
- `@Qualifier annotation class ApplicationScope`

### Graphs & Binding Containers
- **`SharedAppGraph` (`:app:shared`, `commonMain`):**
  - Public entry-point interface exposing all 7 domain/preferences repositories, all 6 `:core:hardware-ports` interfaces, and all 58 domain/preferences use cases (`SetAppearancePreferenceUseCase` plus 57 `@Inject` `:core:domain` use cases), assembled on each platform from `@BindingContainer` providers (`CoroutinesBindings`, `DatabaseBindings`, `NetworkBindings`, `SharedAppearanceBindings`, plus `AndroidDataBindings` or `IosDataBindings`).
- **`AndroidAppGraph` (`:app:androidApp`):**
  - `@DependencyGraph(AppScope::class)` created via `@DependencyGraph.Factory fun create(@Provides applicationContext: Context): AndroidAppGraph` inside `BallisticSpecApplication`.
  - Includes `:core:data` Android hardware `@BindingContainer` (`AndroidBlePeripheralDataSource`, `AndroidDeviceSensorDataSource`, `AndroidDocumentScannerEngine`, `AndroidImageFileRepository`, `AndroidImageAcquisitionRepository`, `TargetImageFileHelper`) and feature `ViewModel` bindings.
  - Exposes `val metroViewModelFactory: MetroViewModelFactory` (from `metrox-viewmodel-compose`) and service dependencies for `ShotTimerService`.
- **`IosAppGraph` (`:app:shared`, `iosMain`):**
  - Public entry-point interface extending `SharedAppGraph` with `suspend fun close()`, backed by internal `@DependencyGraph(AppScope::class)` (`MetroIosAppGraph`) and `IosAppGraphFactory.create(...)` accepting Swift/iOS implementations of `:core:hardware-ports` (`BlePeripheralRepository`, `DeviceSensorRepository`, `DocumentScannerEngine`, `ImageAcquisitionRepository`, `ImageFileRepository`, `ShotTimerController`).
  - Exposes typed properties for all 7 repositories, 6 hardware ports, and 58 use cases consumed by Swift TCA `@Dependency` clients in Phase 3.

### ViewModels, `SavedStateHandle`, and `ShotTimerService`
- Register ViewModels using `@ContributesIntoMap(AppScope::class)` + `@ViewModelKey(...)` (or `@AssistedInject` / `CreationExtras` factory where `TargetAnalysisViewModel` or route-parameter ViewModels require `SavedStateHandle`).
- Provide `LocalMetroViewModelFactory` at the Compose root in `MainActivity.kt` / `AppScreenNavigation.kt`, replacing `koinViewModel()` with `metroViewModel()` and `koinInject()` with explicit parameters or `Local*` composition locals in `ProfileImageLaunchers` / `TargetImageLaunchers`.
- Replace `KoinComponent` in `ShotTimerService.kt` with a typed service dependency interface fetched from `application as ShotTimerServiceDependenciesProvider` (or injected via `metrox-android` `AppComponentFactory`/service members injection), keeping `ShotTimerServiceLifecycleAndFocusTest` hermetic with test fakes.

## 4. 4-PR Execution Sequence

1. **P2.1 — Metro Setup, Qualifiers & Domain Bindings (Merged in PR #24):**
   - Pinned Metro `1.6.1` in `libs.versions.toml` and verified Kotlin `2.4.21` compiler plugin compatibility on `:app:shared` and `:core:domain`.
   - Added `@IoDispatcher`, `@DefaultDispatcher`, `@ApplicationScope` qualifiers (`CoroutinesQualifiers.kt`), `@SingleIn(AppScope::class) @ContributesBinding(AppScope::class) @Inject` on `DefaultActiveSessionRepository`, and `@Inject` constructors on all 57 domain use cases (keeping Koin working in parallel via dual bindings), verified by `DomainMetroGraphTest`.
2. **P2.2 — `:core:data` & `:app:shared` Metro Containers + `IosAppGraph` (Merged in PR #25):**
   - Added `CoroutinesBindings`, `DatabaseBindings`, `NetworkBindings`, `AndroidDataBindings`, `SharedAppGraph`, and `IosAppGraph` / `IosAppGraphFactory` (`iosMain`) while preserving Koin `DataModule.kt` in parallel, verified by `DatabaseBindingsMetroTest`, `NetworkBindingsMetroTest`, `AndroidDataMetroGraphTest`, `SharedAppGraphContractTest`, and iOS `.klib` cross-compilation (`compileKotlinIosArm64`, `compileKotlinIosSimulatorArm64`, `compileTestKotlinIosSimulatorArm64`).
3. **P2.3 — Feature ViewModels, `AndroidAppGraph` & `ShotTimerService` Provider (Implemented — Dual-Binding):**
   - Converted all feature `*UseCases` / 11 ViewModels (3 `@Inject`/`@ViewModelKey` + 2 `SniperFeatureBindings` `@Provides @IntoMap @ViewModelKey` + 6 `@AssistedInject` `SavedStateHandle` factories), `SettingsFeatureBindings`, `AppSnackbarManager`, `ShotTimerServiceDependenciesProvider`, and `AndroidAppGraph` (`BallisticMetroViewModelFactory`) in parallel with Koin `*FeatureModule.kt`, verified by `AndroidAppMetroGraphTest` and `ShotTimerServiceMetroDependenciesTest`.
4. **P2.4 — Cutover, Compose UI Switch, Test Migration & Koin Removal:**
   - Wire `AndroidAppGraph` and `ShotTimerServiceDependenciesProvider` in `BallisticSpecApplication`; provide `LocalMetroViewModelFactory` in `MainActivity` and switch Compose screens/launchers from `koinViewModel()`/`koinInject()` to `metroViewModel()` / `assistedMetroViewModel()`.
   - Migrate all 13 Koin tests/fixtures (`AppModuleKoinTest` → `AndroidAppGraphTest`, `AppModuleRuntimeGraphTest`, `SettingsKoinWiringTest`, `ShotTimerService*Test`, `HitFactor*Fixture`).
   - Delete `*FeatureModule.kt`, `AppModule.kt`, `DomainModule.kt`, `DataModule.kt`, remove `KoinComponent` fallback in `ShotTimerService`, and remove Koin entries from `libs.versions.toml` and all `build.gradle.kts` files.

## 5. Verification Gates

- Compile-time graph validation on `:app:androidApp:compileDebugKotlin` and `:app:shared:compileKotlinIosArm64 compileKotlinIosSimulatorArm64`.
- Run all migrated DI & lifecycle tests via `run_test.ps1`: `AppModuleRuntimeGraphTest` replacement, `SettingsKoinWiringTest` replacement, `MainActivityLaunchRoutingTest`, `TargetAnalysisViewModelTest`, `ShotTimerServiceLifecycleAndFocusTest`, `ShotTimerServiceInputBoundaryTest`, `HitFactorLifetimeBoundaryFixture` / `HitFactorRouteReentryFixture`.
- Run `verify_module_boundaries.ps1`, `verify_docs.ps1`, `doc-drift-audit`, and `check_change_selection.py`.

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^libs-catalog]: [gradle/libs.versions.toml](../../gradle/libs.versions.toml).
[^app-module]: [AppModule.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/AppModule.kt).
[^domain-module]: [DomainModule.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/di/DomainModule.kt).
[^data-module]: [DataModule.kt](../../core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt).
[^app-class]: [BallisticSpecApplication.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt).
[^shared-appearance-graph]: [SharedAppearanceGraph.kt](../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppearanceGraph.kt).
[^ios-appearance-settings]: [IosAppearanceSettings.kt](../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppearanceSettings.kt).
[^domain-qualifiers]: [CoroutinesQualifiers.kt](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesQualifiers.kt).
[^coroutines-bindings]: [CoroutinesBindings.kt](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesBindings.kt).
[^database-bindings]: [DatabaseBindings.kt](../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/di/DatabaseBindings.kt).
[^network-bindings]: [NetworkBindings.kt](../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/di/NetworkBindings.kt).
[^android-data-bindings]: [AndroidDataBindings.kt](../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt).
[^shared-app-graph]: [SharedAppGraph.kt](../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppGraph.kt).
[^ios-app-graph]: [IosAppGraph.kt](../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppGraph.kt).
[^android-app-graph]: [AndroidAppGraph.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt).
[^settings-feature-bindings]: [SettingsFeatureBindings.kt](../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureBindings.kt).
[^sniper-feature-bindings]: [SniperFeatureBindings.kt](../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/di/SniperFeatureBindings.kt).
[^shot-timer-service-deps]: [ShotTimerServiceDependencies.kt](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerServiceDependencies.kt).
