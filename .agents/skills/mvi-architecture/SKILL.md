---
name: mvi-architecture
description: Use when creating or changing a ViewModel, UiState/UiAction contract, StateFlow exposure, one-off UI messages, domain use cases, Koin modules (AppModule, feature or data DI), or Gradle module dependency edges.
---

# mvi-architecture

Modules: :feature:*:impl (ViewModels, feature Koin modules), :core:domain (use cases, repository interfaces), :core:model (`Result<D,E>`), :core:ui (shared state helpers), :app (Koin assembly)
Implementation package: com.eli.ballisticspec. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/mvi-architecture.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Koin assembly: [AppModule.kt](../../../app/src/main/java/com/eli/ballisticspec/AppModule.kt) includes data, domain ([DomainModule.kt](../../../app/src/main/java/com/eli/ballisticspec/di/DomainModule.kt)) and seven feature modules (`feature/*/impl/.../di/*FeatureModule.kt`). Koin DSL plus the Koin compiler plugin.
- Compact reference ViewModel: [BallisticTableViewModel.kt](../../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt).
- Result type: [Result.kt](../../../core/model/src/main/java/com/eli/ballisticspec/core/model/Result.kt). Consumable UI messages: [UiMessageManager.kt](../../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/UiMessageManager.kt).

## Action constraints

Use existing feature action/state patterns and domain use cases; keep continuous gesture state local where appropriate. Review Gradle edges as well as Koin assembly.

- New code standard; do not refactor existing ViewModels only to match it:
  - Derived/observed state: `combine(...).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.
  - Locally edited state: a read-only `StateFlow` over a private `MutableStateFlow`; an explicit backing field (`field =`) matches existing feature code.
  - One-off messages: model them as consumable state (`UiMessageManager`/`AppSnackbarManager`). Do not add new `Channel` or event `SharedFlow` streams without a documented reason.
- Route discrete UI events through the feature's existing `onAction(UiAction)`; immutable UiState only.
- Do not add new `feature:*:impl` imports from `com.eli.ballisticspec.data`. Depend on `core:domain` interfaces; production features now exclude `core:data`. Explicit test-only data edges retain real implementation fixtures.
- Keep ViewModels below 450 lines by placing mapping and action logic in focused helpers or domain use cases. `AddEditProfileViewModel` delegates form/preset work to helpers in `AddEditProfileFormMapper.kt` and `AddEditProfilePresetHandlers.kt`; `SniperViewModel` delegates environment and stage/truing actions to `SniperEnvironmentActionHandler.kt` and `SniperStageTruingActionHandler.kt`. Extend those helpers or add a focused handler rather than growing the ViewModels.
- Parameterized routes: ViewModels are Activity-scoped today; see the [navigation contract](../../../docs/architecture/ui-navigation.md) before relying on per-entry lifetime.
- Long-running domain solvers and Monte Carlo loops must check `currentCoroutineContext().ensureActive()` cooperatively so cancelled jobs exit immediately.

## Checklist: new ViewModel or use case

1. Immutable UiState plus a sealed UiAction in the feature impl; use cases in `core/domain`, returning `Result<D,E>` with contract-specific errors.
2. Register with `viewModelOf(::X)` / `factoryOf(::UseCase)` in the owning Koin module.
3. Add `XViewModelTest` or `UseCaseTest` with fakes for repository interfaces.

## Verification

Review APP-01/APP-02 and APP-17 in the register. Use targeted state/use-case tests and inspect dependency edges separately from DI creation tests.

- `& ./scripts/agent/verify_module_boundaries.ps1` rejects production data references and forbidden resolved debug/release compile/runtime edges; `-SourceOnly` does not run Gradle. Negative source fixtures: `& ./scripts/agent/test_module_boundaries.ps1`.
- `& ./scripts/agent/run_test.ps1 -Class AppModuleRuntimeGraphTest -q` checks actual graph roots, repository binding lifetimes and simple-resolution inactivity with guarded external services.
- `& ./scripts/agent/run_test.ps1 -Class AppModuleKoinTest -q` checks ViewModel creation only, not Gradle edges or imports.
- `& ./scripts/agent/run_test.ps1 -Class BallisticTableViewModelTest -q` (substitute the changed feature's ViewModel test).

Optional supplements when installed (local OKF contracts take precedence): android-viewmodel-state-manager, android-architecture, testing-standards.
