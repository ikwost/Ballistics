# ADR-004: Unit System Single Source of Truth (SSOT), Granular Dimension Toggles, and Local Isolation

## Status
**ACCEPTED** (2026-08-25)

---

## Context & Problem Statement
In previous iterations, the unit system was fragile and prone to regression across pull requests:
1. **Implicit Cross-Coupling**: Changing distance unit (e.g. `yd` to `m`) implicitly mutated scale unit (e.g. `in` to `cm`) and vice versa, preventing legitimate shooter configurations (e.g. Metric ranges with Imperial velocity or MOA turrets).
2. **Split Brain / Multiple Sources of Truth**: `UserSettingsRepository` (Proto DataStore), `ActiveSessionRepository` (in-memory state), and `TargetRepository` (active profile) were updated independently by different ViewModels, leading to state desynchronization.
3. **Leaky Ballistics Table Overrides**: Toggling unit systems in the Ballistics Table mutated global `UserSettings`, causing unwanted side effects when navigating to other screens.

---

## Architectural Decisions & Invariants

### 1. Granular Domain Value Object (`UnitPreferences`)
Instead of treating `MeasurementUnitSystem` as a monolithic boolean flag, the system defines 4 independent orthogonal dimensions encapsulated in `UnitPreferences`:
- `scaleUnit: MeasurementUnit` (`INCHES`, `CENTIMETERS`, `MILLIMETERS`)
- `distanceUnit: DistanceUnit` (`YARDS`, `METERS`)
- `turretIncrement: TurretIncrement` (`MOA_QUARTER`, `MOA_HALF`, `MIL_TENTH`)
- `velocityUnit: VelocityUnit` (`FEET_PER_SECOND`, `METERS_PER_SECOND`)

Presets (`IMPERIAL`, `METRIC`) exist only as convenience macro initializers, never as rigid constraints.

### 2. Single Source of Truth (SSOT) Triad & Atomic Dispatch
All global unit mutations MUST route exclusively through `UpdateUnitPreferencesUseCase`. No ViewModel or Repository is permitted to update unit state in isolation.

The SSOT coordinator keeps the following triad strictly in lockstep:
```
                     ┌───────────────────────────────┐
                     │ UpdateUnitPreferencesUseCase  │
                     └───────────────┬───────────────┘
                                     │
         ┌───────────────────────────┼───────────────────────────┐
         ▼                           ▼                           ▼
┌──────────────────┐       ┌──────────────────┐       ┌────────────────────┐
│ UserSettingsRepo │       │ ActiveSessionRepo│       │ TargetRepo (Active │
│ (Proto DataStore)│       │ (In-Memory State)│       │ Profile Room DB)   │
└──────────────────┘       └──────────────────┘       └────────────────────┘
```

### 3. Ballistics Table Local Isolation Rule
The Ballistics Table allows quick on-the-fly unit conversions without affecting the rest of the application.
- All unit changes within `BallisticTableViewModel` are stored in `BallisticTransientState` and tracked via `ProfileOverride.UNIT_SYSTEM`.
- `BallisticTableViewModel` MUST NEVER call `UpdateUnitPreferencesUseCase`, `UserSettingsRepository.updateSettings`, or `ActiveSessionRepository`.

### 4. Active Profile Synchronization Rule
Selecting an active profile (`SelectActiveProfileUseCase`) propagates that profile's exact `UnitPreferences` to both `UserSettingsRepository` and `ActiveSessionRepository` simultaneously.

---

## Guaranteed Invariant Contract Tests
To ensure zero regressions in the future, the test suite includes [`UnitSystemInvariantsIntegrationTest.kt`](../../app/src/test/java/com/eli/testai/domain/usecase/UnitSystemInvariantsIntegrationTest.kt):
- `invariant_1_ssot_triad_always_in_sync_when_updating_preferences`: Asserts all 3 repositories reflect identical unit preferences.
- `invariant_2_changing_velocity_unit_never_alters_scale_distance_or_turret_units`: Asserts orthogonality of single-dimension toggles.
- `invariant_3_applying_metric_preset_sets_all_four_dimensions_to_metric`: Asserts preset macro atomicity.
- `invariant_4_ballistics_table_unit_toggle_is_strictly_isolated_from_global_state`: Asserts zero leakage from Ballistics Table to global state.
- `invariant_5_selecting_profile_synchronizes_exact_hybrid_preferences_to_all_repos`: Asserts profile activation synchronization.

---

## Rules for Future Contributors and AI Pair Programmers
1. **Never create two-way side effects between unit dimensions.** Mutating `distanceUnit` must not touch `scaleUnit`, `turretIncrement`, or `velocityUnit`.
2. **Always route global unit updates through `UpdateUnitPreferencesUseCase`.** Do not call `userSettingsRepository.updateSettings` directly from ViewModels for unit changes.
3. **Keep Ballistics Table overrides transient.**
4. **Consult [Unit System Specification](unit-system-specification.md)** for exhaustive screen behavior matrices, flow diagrams, and formulas.
5. **Always run `./gradlew test` before creating a pull request.**
