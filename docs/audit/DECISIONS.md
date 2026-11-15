---
type: Report
title: 'Autonomous audit architectural decisions'
description: Records design trade-offs and recommended architectural decisions made autonomously during the audit and adversarial grill.
tags: [audit, decisions]
sources:
  - resource: ../../AGENTS.md
  - resource: ../architecture/implementation-status.md
status: stable
---

# Autonomous Audit Decisions (`DECISIONS.md`)

## DEC-001: Dormant Math Helpers with Dedicated Unit Test Suites
- **Context:** `docs/architecture/implementation-status.md` and JetBrains static inspections note that `CalculateSightScaleFactorUseCase` (`W02`), `SniperBallisticsSolver.calculateDragAcceleration` / `solveBoreAngle` (`B20`), and `ReticleCanvasGeometry.targetSizePx` (`W21`) have no live UI callers.
- **Options Considered:**
  - *Option A:* Delete them and their unit test suites as dead code.
  - *Option B:* Retain them because they are documented contracts in `implementation-status.md` (`W02`, `B20`, `W21`) with dedicated passing unit tests (`CalculateSightScaleFactorUseCaseTest`, `SniperBallisticsSolverTest`, `ReticleCanvasGeometryTest`), and purge only truly unreferenced private dead code (`G1_DRAG_TABLE`, `G7_DRAG_TABLE`, `integrateTrajectoryToDistance`).
- **Recommended Answer:** **Option B**. Preserves documented contracts and test suites while eliminating genuine unreferenced private dead code.

## DEC-002: Constructor Signature Preservation for Koin & Tests
- **Context:** Static inspections flagged `private val` constructor parameters that are unused as class properties in `AndroidBlePeripheralDataSource` (`externalScope`), `TargetAnalysisViewModel` (`defaultDispatcher`), `TargetDomainStateHolder`, `SniperViewModel`, and `SettingsViewModel`.
- **Options Considered:**
  - *Option A:* Remove those parameters from constructor signatures and refactor all Koin DI bindings and test instantiations.
  - *Option B:* Remove only the `private val` property declaration (keeping constructor parameter arity, order, and default values intact) so Koin DI modules and unit test fixtures remain 100% compatible without retaining unused backing fields. (Exception: `OpenMeteoWeatherDataSource.defaultLatitude`/`defaultLongitude` have zero callers in `DataModule` or tests and are replaced cleanly by `ioDispatcher` injection.)
- **Recommended Answer:** **Option B**. Eliminates retained instance fields with zero Koin/test signature breakage.

## DEC-003: Injectable Dispatchers on Object/Utility Methods
- **Context:** `PerspectiveWarpUtil` and `BallisticTableExporter` are Kotlin `object` singletons with `suspend` functions using hardcoded `Dispatchers.IO`, `Dispatchers.Default`, and `Dispatchers.Main`.
- **Options Considered:**
  - *Option A:* Convert `PerspectiveWarpUtil` and `BallisticTableExporter` from `object` singletons to Koin-managed classes.
  - *Option B:* Add default-valued `CoroutineDispatcher` parameters (`ioDispatcher: CoroutineDispatcher = Dispatchers.IO`, `defaultDispatcher: CoroutineDispatcher = Dispatchers.Default`, `mainDispatcher: CoroutineDispatcher = Dispatchers.Main`) to their `suspend` methods while injecting `ioDispatcher: CoroutineDispatcher = Dispatchers.IO` into `OpenMeteoWeatherDataSource` via `DataModule`.
- **Recommended Answer:** **Option B**. Enables deterministic `StandardTestDispatcher` injection in unit tests without breaking existing call sites or `implementation-status.md` source references.

## DEC-004: `TargetImageLaunchers.kt` Exception Handling Preservation
- **Context:** `TargetImageLaunchers.kt` contains `e.printStackTrace()` calls inside camera/scanner fallback blocks.
- **Options Considered:**
  - *Option A:* Refactor `TargetImageLaunchers.kt` catch blocks.
  - *Option B:* Leave `TargetImageLaunchers.kt` untouched because it is governed by `TargetImageOperationOwnership` and recent async-repair checkpoints, and limit `printStackTrace` cleanup to `BallisticTableExporter.kt` and `ProfileImageLaunchers.kt`.
- **Recommended Answer:** **Option B**. Avoids unnecessary churn in the ownership-guarded target image launcher flow.

## DEC-005: OKF Bundle Conformance for `docs/audit/*.md`
- **Context:** `verify_docs.ps1` validates OKF v0.2 frontmatter and deterministic index freshness across `docs/`.
- **Options Considered:**
  - *Option A:* Write plain Markdown files without OKF frontmatter.
  - *Option B:* Add valid OKF YAML frontmatter (`type: Report`, `title`, `description`, `tags`, `sources`, `status: stable`) to every `docs/audit/*.md` file and regenerate `docs/index.md` / `docs/audit/index.md` via `python -B scripts/okf/okf.py indexes --bundle docs` in Wave 5.
- **Recommended Answer:** **Option B**. Satisfies both the audit deliverable structure and repository documentation gates (`verify_docs.ps1`, `verify_okf.ps1`).

## DEC-006: Minimal Frontmatter Repair on Untracked `session-improvement-plan.md` (in `docs/audit/`)
- **Context:** Concurrent session `6d218863-0e71-492d-af0c-f6cc9e9bef5e` left untracked `session-improvement-plan.md` (in `docs/audit/`) on disk with `sources:` entries formatted as quoted strings (`- "resource: ..."`) rather than YAML mappings (`- resource: ...`), causing `verify_okf.ps1` in `.git/hooks/pre-commit` to fail with 7 failures.
- **Options Considered:**
  - *Option A:* Delete or bypass pre-commit verification (violates `AGENTS.md`).
  - *Option B:* Repair only lines 12–18 of `session-improvement-plan.md` (in `docs/audit/`) from `- "resource: <path>"` to `- resource: <path>`, regenerate OKF indexes (`docs/audit/index.md`), and keep `session-improvement-plan.md` untracked (`??`).
- **Recommended Answer:** **Option B**. Preserves the external document's full body and metadata while unblocking `verify_docs.ps1` / `verify_okf.ps1`.

## DEC-007: Retention of Reflection-Inspected Fields in Koin Runtime Graph Tests
- **Context:** Running `AppModuleRuntimeGraphTest` (`W3` / `W4` verification) revealed that `application_graph_resolves_roots_with_real_owner_saved_state_and_binding_lifetimes` uses Java reflection (`getDeclaredField`) to verify runtime DI wiring on:
  - `AndroidBlePeripheralDataSource.externalScope` (asserted same as `ApplicationScope`), and
  - `SniperViewModel.stageCountdownClock` (asserted same as singleton `StageCountdownClock`).
- **Options Considered:**
  - *Option A:* Remove `private val` on those two parameters and rewrite `AppModuleRuntimeGraphTest`.
  - *Option B:* Retain `private val` on `AndroidBlePeripheralDataSource.externalScope` and `SniperViewModel.stageCountdownClock` so reflection-based DI lifetime verification remains intact, while removing unused `private val` backing fields from all non-reflected constructor parameters (`userSettingsRepository`, `blePeripheralRepository`, `TargetAnalysisViewModel.defaultDispatcher`, `TargetDomainStateHolder.defaultDispatcher`, `SettingsViewModel.savedStateHandle`).
- **Recommended Answer:** **Option B**. Honors Grill Iteration 1's reflection-safety rule and preserves `AppModuleRuntimeGraphTest` without altering production DI contracts.

## DEC-008: Remediation of Pre-Existing `TargetDomainStateHolder` Unreachable Branch / Profile-Unit Race
- **Context:** Wave 4 testing exposed a pre-existing baseline regression (introduced in commit `49621e6e`) in `TargetDomainStateHolder.kt` where `syncedActiveProfileFlow = activeProfileFlow.onEach { ... lastAppliedProfile = activeProfile }` mutated `lastAppliedProfile` prior to `combine(...)`, rendering `if (activeProfile != lastAppliedProfile)` inside `domainCalculationsFlow` unreachable dead code and causing new active profile units (`cm`, `METERS`) to be immediately overwritten by `unitSettings`, failing 2 tests in `TargetAnalysisViewModelTest`.
- **Options Considered:**
  - *Option A:* Ignore the failures or document them without fixing `TargetDomainStateHolder.kt`.
  - *Option B:* Remove `syncedActiveProfileFlow` and unused `onEach` import, pass `activeProfileFlow` directly into `combine`, perform `domainState.update` and `lastAppliedProfile = activeProfile` inside `if (activeProfile != lastAppliedProfile)`, and omit `unitSettings.turretIncrement` in the active-profile `else` branch to preserve rifle-specific turret clicks per `TargetCalibrationMappers.kt`.
- **Recommended Answer:** **Option B**. Eliminates an unreachable branch/state race in UDF flow combination and restores 100% pass rate on `TargetAnalysisViewModelTest` and `TargetDomainStateHolderTest`.

## DEC-009: Project-Wide `lintDebug` Verification & Pre-Existing / Intentional Baseline Errors
- **Context:** Running `./gradlew lintDebug --continue` across all 22 Android/JVM modules reported **16 passing** `:...:lintDebug` tasks and **6 failing** modules containing 20 pre-existing lint errors across 11 files (`:core:designsystem`, `:core:ui`, `:feature:favorites:impl`, `:feature:shottimer:impl`, `:feature:target:impl`, `:app`). Specifically, `:core:ui`'s sole error (`BallisticTrajectoryChart.kt:172` `NonObservableLocale`) keys `labelLayoutCache`'s `remember(...)` intentionally on `java.util.Locale.getDefault(java.util.Locale.Category.FORMAT)` — replacing it with `LocalLocale.current.platformLocale` broke `BallisticTrajectoryChartCacheRetentionTest > textAndNumericLocalesIndependentlyInvalidateSameResultAndResources` and was immediately reverted. Similarly, `BuzzerPlayer.kt:268` (`MissingPermission` for `VIBRATE`) is pre-existing from `:app`-scoped manifest permission placement (where `W2-T1` had reduced two unannotated `vibrate(...)` calls to one).
- **Options Considered:**
  - *Option A:* Refactor all 11 files (including untouched UI dialogs, debug previews, unit tests, library manifests, and `BallisticTrajectoryChart` `Category.FORMAT` caching) or add `@SuppressLint` annotations across baseline files in Wave 5.
  - *Option B:* Retain the tested `Locale.getDefault(Locale.Category.FORMAT)` key in `BallisticTrajectoryChart.kt:172`, verify zero new lint errors were introduced across Waves 1–4, leave untouched baseline errors unmodified, and document the exact 16 passing vs. 6 pre-existing/intentional failing modules in `FINAL_REPORT.md`.
- **Recommended Answer:** **Option B**. Preserves the `Category.FORMAT` cache-invalidation contract enforced by `BallisticTrajectoryChartCacheRetentionTest`, avoids scope creep into untouched modules and manifests, and accurately distinguishes Waves 1–4 cleanliness from baseline lint issues.
