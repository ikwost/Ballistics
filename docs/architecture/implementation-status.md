---
type: Requirements Register
title: 'Implemented contracts and open application requirements'
description: Tracks implemented contracts and open application requirements.
tags: [documentation]
sources:
  - resource: ../../AGENTS.md
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/DefaultActiveSessionRepository.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - resource: ../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
status: stable
---

# Implemented contracts and open application requirements

Reviewed against `6df38e4` on 2026-09-17. Documentation repair does not implement
the architectural migrations below. These are explicit product/code follow-ups,
not guarantees satisfied by a passing documentation gate. Owners refer to the
[role workflow](../agent-workflows.md); the parent schedules one writer at a time.

| ID | Implemented behavior and evidence | Open requirement and acceptance evidence |
| :--- | :--- | :--- |
| APP-01 | Process-local calibration in [DefaultActiveSessionRepository](../../core/data/src/main/java/com/eli/ballisticspec/data/repository/DefaultActiveSessionRepository.kt); groups/image state in [TargetDomainStateHolder](../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt). Saving a summary does not imply resetting the session. | Define draft ownership and navigation/process-death recovery before changing storage. Test retained/recreated ViewModels, process recreation, save and explicit reset. Owners: data/MVI implementation plus test-engineer. |
| APP-02 | [UpdateUnitPreferencesUseCase](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt) changes calibration, saves an active profile, then settings. A profile error returns before settings; profile selection has another write path. | Define error reporting and consistency/recovery across repositories. Check every failure point, profile selection and velocity value/unit pairing. A DataStore-only reactive design is a proposed migration, not current behavior. |
| APP-03 | [TargetAnalysisEntity](../../core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt) preserves yards/inches/grains and a legacy velocity string with unit metadata. Solver boundaries/results also contain mixed units. | SI-only persistence requires a versioned schema/backfill design, old-record compatibility and numerical comparison. Never reinterpret existing values as SI or convert them twice. |
| APP-04 | [UnitPreferences](../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt) contains four dimensions. Bullet weight is grains. | WeightUnit and a global grains/grams setting are unimplemented. Define serialization defaults, UI conversion and compatibility before adding a fifth dimension. |
| APP-05 | [BallisticUnitTextField](../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt) wraps a String/value/onValueChange component. Validation displays errors; a finite parsed value can still emit. | A TextFieldState migration needs typing/cursor, incomplete-decimal, locale, external-reset and unit-toggle checks. Do not claim the migration or perfect selection behavior is already shipped. |
| APP-06 | [BallisticTrajectoryMath](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt) uses Float state, a G1-scaled fixed drag coefficient and Euler-style integration. Zero search has no explicit impossible-solution result. | RK4/table-based G1/G7/Double conversion, explicit failure handling and accuracy claims require a separate benchmarked implementation task. Pin reference provenance, inputs, units and absolute/relative tolerances first. Owner: ballistics-math-auditor with test-engineer. |
| APP-07 | [SniperBallisticsSolver](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt) stores humidity but density calculations use pressure/temperature. [MonteCarloWezSimulator](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt) uses 1,000 samples and configurable deterministic seed, default 42. | Moist-air effects and adaptive convergence/confidence reporting are unimplemented. Define intended supported behavior and evidence before changing numerical code. |
| APP-08 | [TargetScannerQuadUtil](../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt) checks convexity when editing corners; [PerspectiveWarpUtil](../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt) does not inspect setPolyToPoly's boolean result. | Define ordered corners, area units/threshold, degenerate/singular rejection and failure UX at crop execution. Test tiny, collinear, crossing and reordered quadrilaterals; editing-time convexity alone is insufficient. |
| APP-09 | [SaveFavoriteProfileUseCase](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt) performs case-insensitive read/check before a separate write. UI limits title input to 50 characters; the domain validator only rejects blank titles. | Database-enforced normalized uniqueness requires an index/migration and existing-duplicate policy. Test whitespace/case, concurrent writes and direct domain calls exceeding the UI limit. |
| APP-10 | [ShotTimerScreen](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt) requests microphone/notification permissions and shows a denial snackbar. A notification-only result can be mistaken for microphone denial. | Resolve current permission state independently of the result map. Rationale/permanent-denial Settings action/manual-only fallback and audio-focus policy require explicit implementation. Test first denial, permanent denial, notification-only request, Settings return and recording lifecycle. |
| APP-11 | [HitFactor route](../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt) carries time/count/optional session ID; unsaved timer results have no ID. [HitFactorViewModel](../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt) consumes the values without loading by ID. Domain score guards nonpositive time only. | Decide saved-ID versus transient-payload contracts, missing/deleted-session behavior and the intended near-zero threshold. Test both handoffs and domain boundary values. The calculator does not model a complete match's target/round constraints. |

## Operational limitations

- Settings use typed DataStore with a kotlinx.serialization JSON serializer and
  `user_settings.json`, not a Protocol Buffers schema. See
  [OfflineFirstUserSettingsRepository](../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt).
- First-run unit defaults are locale-dependent. ResetUserSettingsUseCase explicitly
  selects Imperial; reset is not equivalent to rerunning first-install defaults.
- ML Kit scanner components download through Google Play services on first use.
  Prepare scanning online before a range session; camera/gallery/manual crop provide
  separate workflows. Verify both fresh-install and prepared offline behavior.
  See [Google's scanner requirements](https://developers.google.com/ml-kit/vision/doc-scanner/android).
- Live device, Linux, Android compilation and numerical benchmarks must be reported
  separately from local PowerShell/static checks. No device run is implied here.

## Localized format correction

The stronger parity gate found label_group_name_format using an integer conversion
in values-fil and values-tl while the base expects a string. Both entries were
changed to the string conversion. This limited resource repair is distinct from
the unimplemented application requirements above.

## Evidence ledger

Test file existence is not a test result. The evidence status column records the
last actual outcome where available; `NOT RUN` means the test exists but was not
executed as part of this documentation review. Targeted JVM results below are from
`6df38e4` on Windows/PowerShell with the project Gradle wrapper.

| APP | Existing test classes | Evidence status | Missing acceptance case |
| :--- | :--- | :--- | :--- |
| APP-01 | `DefaultActiveSessionRepositoryTest`, `TargetDomainStateHolderTest`, `TargetAnalysisViewModelTest`, `SaveTargetSessionUseCaseTest` | `NOT RUN` | Process death, retained/recreated ViewModel, save/navigation/reset as one workflow. Requires device or emulator. |
| APP-02 | `MainActivityViewModelTest` (resolver logic only) | `PASS` (JVM, `6df38e4`, 2026-09-17) | Real Android Activity intent delivery for all 7 deep links, manifest `<intent-filter>` matching, cold/warm launch. `MainActivityViewModelTest` tests the resolver, not OS intent delivery. Requires instrumentation. |
| APP-03 | `TargetImageFileHelperTest` (mocks `FileProvider.getUriForFile` via MockK) | `NOT RUN` | Real FileProvider URI creation, `FLAG_GRANT_READ_URI_PERMISSION`, external camera return, PhotoPicker return. The existing test bypasses the actual provider. Requires device. |
| APP-04 | `OfflineFirstUserSettingsRepositoryTest`, `SettingsViewModelTest`, `ObserveUserSettingsUseCaseTest`, `UpdateUserSettingsUseCaseTest`, `ResetUserSettingsUseCaseTest`, `ChangeTargetDistanceUnitUseCaseTest`, `ChangeTargetMeasurementUnitUseCaseTest`, `ChangeTargetTurretIncrementUseCaseTest`, `UnitSystemInvariantsIntegrationTest` | `NOT RUN` | `WeightUnit` is unimplemented; no test exists because the feature does not exist. |
| APP-05 | `BallisticSpecTextFieldTest` (androidTest only) | `NOT RUN` | `TextFieldState` migration: typing/cursor, incomplete-decimal, non-US locale, external-reset, unit-toggle. Requires instrumentation. |
| APP-06 | `BallisticTrajectoryMathTest`, `CalculateBallisticTrajectoryUseCaseTest`, `ResolveBallisticTrajectoryParamsUseCaseTest` | `BallisticTrajectoryMathTest`: `PASS` (JVM, `6df38e4`, 2026-09-17); others: `NOT RUN` | Pinned external reference cases with declared provenance, impossible-zero boundary, supported-range limits. Requires ballistics-math-auditor. |
| APP-07 | `SniperBallisticsSolverTest`, `MonteCarloWezSimulatorTest` | `SniperBallisticsSolverTest`: `PASS` (JVM, `6df38e4`, 2026-09-17); `MonteCarloWezSimulatorTest`: `NOT RUN` | Reference-backed accuracy cases, humidity differential on density, adaptive convergence/confidence. Requires ballistics-math-auditor. |
| APP-08 | `TargetScannerManagerTest`, `PerspectiveWarpUtilTest`, `CropTargetDocumentUseCaseTest` | `PerspectiveWarpUtilTest`: `PASS` (JVM, `6df38e4`, 2026-09-17); others: `NOT RUN` | Tiny, collinear, crossing, reordered, and singular quads at crop execution; failure UI. Requires targeted test-engineer work. |
| APP-09 | `SaveFavoriteProfileUseCaseTest`, `ValidateProfileInputUseCaseTest`, `AddEditProfileViewModelTest`, `FavoritesViewModelTest`, + profile CRUD use case tests | `NOT RUN` | Database-enforced normalized uniqueness (index/migration), whitespace/case collisions, concurrent writes, domain calls exceeding UI 50-char limit. |
| APP-10 | `ShotTimerViewModelTest`, `ShotDetectorTest`, `ShotTimerConfigManagerTest` | `NOT RUN` | Permission combinations (first denial, permanent denial, notification-only), Settings return, recording lifecycle, screen-off behavior. Requires device. |
| APP-11 | `HitFactorScoreTest`, `HitFactorViewModelTest`, `MainActivityViewModelTest` | `MainActivityViewModelTest`: `PASS` (JVM, `6df38e4`, 2026-09-17); others: `NOT RUN` | Saved-ID vs transient-payload handoff, missing/deleted session ID, near-zero time boundary. |

## Separately scoped test-engineering follow-ups

These cases require device, emulator, or external reference data beyond the scope
of this documentation review. They are recorded here as explicit follow-up tasks,
not as gaps hidden by a passing documentation gate.

1. **Deep link Activity delivery**: Android Activity delivery of all seven
   documented deep links (`app://ballistics`, `app://target`, `app://timer`,
   `app://hitfactor`, `app://sniper`, `app://favorites`, `app://settings`),
   including manifest `<intent-filter>` matching and cold/warm launch behavior.
   Requires instrumentation tests with `-Kind instrumentation`.
2. **FileProvider and camera**: Real `FileProvider` URI creation, URI permission
   grants, external-camera-app return, and system PhotoPicker return. The existing
   `TargetImageFileHelperTest` mocks `FileProvider.getUriForFile` statically.
3. **Timer permissions and lifecycle**: Microphone/notification permission
   combinations, permanent denial, Settings return, recording lifecycle, and
   screen-off behavior on a dedicated device or emulator. Do not clear user data.
4. **Process recreation (APP-01)**: Retained/recreated ViewModel and process-death
   recovery for the target analysis session.
5. **Invalid crop and failure UI (APP-08)**: Degenerate quadrilateral handling at
   crop execution with failure UX coverage.
6. **Numerical benchmarks (APP-06/07)**: Trajectory and solver accuracy cases
   built from traceable external reference data, with pinned inputs, declared units,
   tolerances selected before comparison, and seed handling where applicable.
   Owner: ballistics-math-auditor with test-engineer.
