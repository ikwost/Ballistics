---
type: Architecture Guide
title: MVI and module boundaries
description: Describes observable UI state, use-case orchestration, and module ownership.
tags: [architecture, mvi, modules]
sources:
  - resource: ../../settings.gradle.kts
  - resource: ../../app/src/main/java/com/eli/ballisticspec/AppModule.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/MainActivityViewModel.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/Result.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/repository/ImageAcquisitionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidImageAcquisitionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt
status: stable
---

# MVI and module boundaries

Features expose immutable observable state and route discrete actions through
their own action/use-case boundaries. Actual implementations differ in StateFlow
exposure and may compose state holders. Continuous Canvas pan/zoom can remain
local UI state. Domain use cases keep business coordination out of rendering;
this does not mean every feature has identical backing fields or all effects go
through a single `onAction` function. The [MVI decision](ADR-001-mvi-architecture.md)
records the tradeoff between explicit contracts and mapping code.

The layout has app assembly, shared core modules, and feature
API/implementation pairs. [settings.gradle.kts](../../settings.gradle.kts)
lists the current modules. Repository interfaces belong to `core/domain`,
implementations to `core/data`; feature API modules expose contracts. Avoid direct
feature-implementation dependencies. Kotlin package names do not define Gradle
boundaries. All seven production feature implementations depend on domain
interfaces rather than `core:data`. Target and Favorites acquire images through
`ImageAcquisitionRepository`; its Android adapter delegates the existing helper
policy. Sensor, weather and BLE interfaces retain lazy singleton data bindings.
Ballistics, Target and Favorites retain explicit test-only data dependencies for
real implementation fixtures. The
[module decision](ADR-002-multi-module.md) records this current limit.

ViewModels expose state in three ways: `combine`/`stateIn` with
`WhileSubscribed`, `MutableStateFlow` with `asStateFlow`, and one explicit backing
field. `MainActivityViewModel.deepLinkEvents` uses `SharedFlow<NavKey>` for
navigation events; app-wide messages use the
state-based `UiMessageManager`/`AppSnackbarManager`. The executable
[module boundary gate](../../scripts/agent/verify_module_boundaries.ps1) rejects
production data imports and fully qualified references, then resolves debug and
release compile/runtime graphs for all seven features. Its
[Gradle check](../../scripts/agent/module_boundaries.init.gradle) fails when data
appears on any production classpath or disappears from the three real-data host
test fixtures. Source-only mode explicitly leaves graph verification NOT_RUN.
[Negative fixtures](../../scripts/agent/test_module_boundaries.ps1) check forbidden
imports and fully qualified references while allowing test-only data imports.

The app assembles feature Koin modules in `AppModule.kt`. The shared result type
is `core.model.Result<D,E>` with contract-specific errors; `AppResult`/`AppError`
are not these repository APIs. A DI creation test does not verify all dependency
edges or imports. `AppModuleRuntimeGraphTest` separately checks actual repository
factory/singleton lifetimes, named dispatchers, BLE ApplicationScope identity,
11 ViewModel roots and absence of sensor/BLE/network activation during simple
repository resolution. Guarded Android services in the latter test are host
fixtures, not hardware integration. Global unit changes coordinate multiple repositories
sequentially; see [settings](../features/settings-prefs.md),
[unit ownership](unit-system.md), and APP-01/APP-02 in the
[requirements register](implementation-status.md).


## Runtime routes and preview content

Feature `*Route` composables bind Koin ViewModels, collect lifecycle-aware state
and own platform adapters such as clipboard/share actions, permission and image
launchers. For example, `SniperHudRoute` owns the Activity window's
`FLAG_KEEP_SCREEN_ON` lifetime and haptic effects. Visual `*Screen`/`*Content`
composables receive state and actions/callbacks so debug previews can supply
deterministic fixtures inside `BallisticPreviewEnvironment`. Some content also
accepts a focused dependency, such as Sniper's trajectory-truing validation use
case; the seam does not imply identical signatures or preview safety by naming
alone. See the [preview implementation record](../reports/android-preview-readiness-plan.md).

## Final nondevice integration checkpoint, 2026-10-19

The [cancellation packet](../audits/math/reference/cooperative-cancellation-green-v1/report.md)
records162 bounded software PASS for captured-context cooperative checks within
active solver work. Publication guards and cancellation of a Job alone are not
substituted for actual-work assertions. Synchronous APIs retain no-op checkers.
The [elapsed countdown](../audits/math/reference/countdown-elapsed-v1/report.md)
uses a bounded state holder and action-time monotonic deadline, with56 PASS.
The [partial-save packet](../audits/math/reference/partial-save-green-v1/report.md)
retains explicit failed-result/retry handling and source-version qualifications;
its protection suite is not full GREEN. Process-local retry ownership does not
establish durable recovery, atomicity, global concurrent ownership or complete DI.
