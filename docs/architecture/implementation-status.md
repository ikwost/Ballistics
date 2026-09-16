---
type: Requirements Register
title: 'Implemented contracts and open application requirements'
description: Tracks implemented contracts and open application requirements.
tags: [documentation]
sources:
  - resource: ../../AGENTS.md
status: stable
---

# Implemented contracts and open application requirements

Reviewed against `7290a9d` on 2026-09-16. Documentation repair does not implement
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
