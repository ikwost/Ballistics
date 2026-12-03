---
name: mvi-architecture
description: Use when creating or changing a ViewModel, UiState/UiAction contract, StateFlow exposure, one-off UI messages, domain use cases, Koin modules (AppModule, feature or data DI), or Gradle module dependency edges.
---

# mvi-architecture

Modules: :feature:*:impl (ViewModels, feature Koin modules, and Metro `1.6.1` `*UseCases` / `@ViewModelKey` / `@AssistedInject` / `*FeatureBindings` contributions), :core:domain (Metro 1.6.1 `@Inject` use cases, `CoroutinesQualifiers.kt`, `CoroutinesBindings.kt`, repository interfaces, contributed `DefaultActiveSessionRepository`), :core:database (`DatabaseBindings`), :core:network (`NetworkBindings`), :core:data (Koin `DataModule` + Metro `AndroidDataBindings`), :core:hardware-ports (BLE/sensor/scanner/image/timer ports), :core:model (KMP models), :core:units (`Result<D,E>`), :core:ui (shared state helpers, `@SingleIn(AppScope::class)` `AppSnackbarManager`), :app:androidApp (Koin assembly + Metro `AndroidAppGraph` / `BallisticMetroViewModelFactory`), :app:shared (Metro 1.6.1 `SharedAppearanceEntryPoint`/`IosAppearanceSettings` and `SharedAppGraph`/`IosAppGraph` assembly)
Implementation package: com.eli.ballisticspec. API package names may differ; module ownership defines boundaries.

Portable appearance commands, results and the repository port belong to `:core:preferences-domain`. Android owns Koin registration when it consumes those contracts, while `:app:shared` assembles `SharedAppearanceEntryPoint`, `IosAppearanceSettings`, `SharedAppGraph`, and `IosAppGraph` with Metro (`module_boundaries.init.gradle` enforces `:app:shared` KMP edges and exports public contracts while encapsulating `:core:database`, `:core:network`, and `:core:preferences-data`).

Read the [OKF contract](../../../docs/architecture/mvi-architecture.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Koin assembly: [AppModule.kt](../../../app/androidApp/src/main/java/com/eli/ballisticspec/AppModule.kt) includes data, domain ([DomainModule.kt](../../../app/androidApp/src/main/java/com/eli/ballisticspec/di/DomainModule.kt)), and seven feature modules (`feature/*/impl/.../di/*FeatureModule.kt`). Koin DSL plus Koin compiler plugin. Dual-binding Metro assembly: [AndroidAppGraph.kt](../../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt) (`BallisticMetroViewModelFactory`, `SettingsFeatureBindings`, `SniperFeatureBindings`, and `ShotTimerServiceDependenciesProvider`).
- Compact reference ViewModel: [BallisticTableViewModel.kt](../../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt).
- Result type: [Result.kt](../../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/Result.kt). Consumable UI messages: [UiMessageManager.kt](../../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/UiMessageManager.kt).

## Action constraints

- Use existing feature action/state patterns and domain use cases; keep continuous gesture state local where appropriate.
- Route discrete UI events through feature's existing `onAction(UiAction)`; immutable `UiState` only.
- State standard for new code (do not refactor existing ViewModels solely to conform):
  - Derived/observed state: `combine(...).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.
  - Locally edited state: read-only `StateFlow` over private `MutableStateFlow` with explicit backing field (`field =`).
  - One-off messages: model as consumable state (`UiMessageManager`/`AppSnackbarManager`); do not add new `Channel` or event `SharedFlow` streams without documented reasons.
- Do not add new `feature:*:impl` imports from `com.eli.ballisticspec.data`; depend on `core:domain` interfaces (production features exclude `core:data`; explicit test-only data edges retain real implementation fixtures).
- Keep ViewModels below 450 lines by delegating mapping and action logic to focused helpers or domain use cases (`AddEditProfileViewModel` delegates form/preset work to `AddEditProfileFormMapper.kt` and `AddEditProfilePresetHandlers.kt`; `SniperViewModel` delegates environment and stage/truing actions to `SniperEnvironmentActionHandler.kt` and `SniperStageTruingActionHandler.kt`). Extend helpers or add focused handlers rather than expanding ViewModels.
- Parameterized routes: ViewModels are Activity-scoped today (`NavDisplay` wires `rememberSaveableStateHolderNavEntryDecorator()` plus a local pass-through `rememberViewModelStoreNavEntryDecorator()` shim re-providing Activity `LocalViewModelStoreOwner` until APP-16 is decided); consult [navigation contract](../../../docs/architecture/ui-navigation.md) before relying on per-entry lifetime.
- Long-running domain solvers and Monte Carlo loops must check `currentCoroutineContext().ensureActive()` cooperatively for immediate cancellation.

## Checklist: new ViewModel or use case

1. Immutable UiState plus sealed UiAction in feature impl; use cases in `core/domain` returning `Result<D,E>` with contract-specific errors.
2. Annotate new `:core:domain` use cases with `@Inject` (and `@IoDispatcher` / `@DefaultDispatcher` on injected dispatchers), new feature `*UseCases` aggregators with `@SingleIn(AppScope::class) @Inject`, and new ViewModels with `@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)` (or `@AssistedInject` + `@AssistedFactory @ViewModelAssistedFactoryKey(...) @ContributesIntoMap(AppScope::class)` when `SavedStateHandle` is needed, or `@Provides @IntoMap @ViewModelKey(...)` if optional constructor parameters exist) alongside Koin `viewModelOf(::X)` / `factoryOf(::UseCase)` / `singleOf(::UseCase)` registration in `DomainModule` or `*FeatureModule` until Phase 2.4 cutover.
3. Add `XViewModelTest` or `UseCaseTest` with fakes for repository interfaces.

## Verification

Review APP-01/APP-02 and APP-17 in register; inspect dependency edges separately from DI creation tests:
- `& ./scripts/agent/verify_module_boundaries.ps1` (rejects production data references and forbidden debug/release compile/runtime edges; `-SourceOnly` avoids Gradle; negative source fixtures: `& ./scripts/agent/test_module_boundaries.ps1`).
- `& ./scripts/agent/run_test.ps1 -Class AppModuleRuntimeGraphTest -q` (checks actual graph roots, repository lifetimes, and inactive external services).
- `& ./scripts/agent/run_test.ps1 -Class AppModuleKoinTest -q` (verifies ViewModel creation only, not Gradle edges or imports).
- `& ./scripts/agent/run_test.ps1 -Module :core:domain -Class com.eli.ballisticspec.domain.di.DomainMetroGraphTest` and `.\gradlew :core:domain:checkAndroidMainMetroHiddenDependencies :core:domain:checkAndroidHostTestMetroHiddenDependencies` (verify Metro domain graph and hidden-dependency boundaries).
- `& ./scripts/agent/run_test.ps1 -Module :core:database -Class com.eli.ballisticspec.data.di.DatabaseBindingsMetroTest`, `:core:network -Class com.eli.ballisticspec.data.di.NetworkBindingsMetroTest`, `:core:data -Class com.eli.ballisticspec.data.di.AndroidDataMetroGraphTest`, `:app:shared -Class com.eli.ballisticspec.shared.SharedAppGraphContractTest`, `:feature:shottimer:impl -Class com.eli.ballisticspec.shottimer.service.ShotTimerServiceMetroDependenciesTest`, and `:app:androidApp -Class com.eli.ballisticspec.di.AndroidAppMetroGraphTest` (plus corresponding `check*MetroHiddenDependencies` tasks).
- `& ./scripts/agent/run_test.ps1 -Class BallisticTableViewModelTest -q` (substitute changed feature ViewModel test).

Optional supplements when installed (local OKF contracts take precedence): android-viewmodel-state-manager, android-architecture, testing-standards.

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
