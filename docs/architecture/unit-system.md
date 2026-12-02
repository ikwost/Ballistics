---
type: Architecture Guide
title: Current unit-system contract
description: Defines shipped unit dimensions, synchronization order, and storage meanings.
tags: [architecture, units, persistence]
sources:
  - id: unit-preferences-model
    resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UserSettings.kt
  - id: unit-sync-order
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt
  - resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/ShootingProfile.kt
  - resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/BallisticsModels.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
  - id: unit-converter-util
    resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UnitConverterUtil.kt
  - resource: ../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/PhysicalUnits.kt
  - resource: ../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/PhysicalUnitConversions.kt
  - resource: ../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/PortableDecimalFormatter.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/UnitConverterUtil.kt
status: stable
---

# Current unit-system contract

Original four-dimension review: Git `7290a9d` (`2026-09-16`); added preferences reconciled in the `2026-10-01` source audit (no runtime verification implied). Canonical single owner of the 11-dimension consumer matrix; read with [Settings](../features/settings-prefs.md), [Favorites](../features/favorites-profiles.md), [Ballistic Table](../features/ballistic-table.md), [Sniper Mode](../features/sniper-mode.md), [Match Management](../features/match-management.md), [Shot Timer](../features/shot-timer.md), [Design system](design-system.md), [MVI](mvi-architecture.md), and [requirements register](implementation-status.md).

## Physical unit preferences

`UnitPreferences` defines 11 physical unit dimensions plus 4 reference/presentation preferences (wind reference, target designation, hold style, hold precision).[^unit-preferences-model] `APP-04` tracks compatibility and conversion acceptance across consumers.

`:core:units` owns the shared distance, measurement, velocity, temperature, pressure, wind-speed, and energy models. The Android `UnitConverterUtil` delegates basic physical conversions and fixed-point decimal formatting to the shared code. Existing Android callers keep their APIs and unit tags.[^unit-converter-util]

| Dimension / Field | Type & Options | Canonical Storage & Consumer Contract |
| :--- | :--- | :--- |
| Scale (`scaleUnit`) | `MeasurementUnit` (in / cm) | Original 4-field sync (`UpdateUnitPreferencesUseCase`); target reference scale. |
| Distance (`distanceUnit`) | `DistanceUnit` (yd / m) | Original 4-field sync; displayed distance (see storage table below for profile vs. session yards). |
| Turret (`turretIncrement`) | `TurretIncrement` (MOA / MIL) | Original 4-field sync; click increments. |
| Velocity (`velocityUnit`) | `VelocityUnit` (fps / m/s) | Original 4-field sync; MV-temperature row velocity readouts follow the form's actual velocity tag (`144` host PASS). |
| Bullet Weight (`bulletWeightUnit`) | Grains / Grams | Updates settings directly; `bulletGrain`/drafts/profiles/solver remain grains. Wired into Favorites weight input (`139` host PASS; represented unit/generation guards edits; invalid input commits before raw publication; display switches preserve canonical text) and timer/profile mass readouts (`144` host PASS). |
| Bullet Dimension (`bulletDimensionUnit`) | Inches / Millimeters | Updates settings directly; stores inches. Wired into Favorites twist & bullet length (`179` host PASS; exact `25.4` decimal conversion preserves endpoints; represented edits bypass legacy direct-action filters). |
| Temperature (`temperatureUnit`) | Celsius / Fahrenheit | Updates settings directly; stores Celsius (`MvTempNode` stays Celsius/FPS). Wired into HUD atmosphere sheet & DA (`66` host PASS), Favorites 4 zero-condition fields (`157` host PASS), and MV-temp node readouts. |
| Pressure (`pressureUnit`) | hPa / inHg | Updates settings directly; stores hPa. Wired into HUD atmosphere sheet (`66` host PASS) and Favorites zero-condition fields (`157` host PASS). |
| Altitude (`altitudeUnit`) | Meters / Feet | Updates settings directly; feet-to-metres DA submission remains canonical (HUD atmosphere/DA `66` host PASS; live preference toggles do not reset drafts or schedule solves). |
| Wind Speed (`windSpeedUnit`) | m/s / mph / knots / km/h | Updates settings directly; canonical m/s callbacks and stored gust. Wired into Sniper HUD wind readouts (`121` host PASS), Favorites zero wind (`157` host PASS), and Match Management wind inputs. |
| Energy (`energyUnit`) | Joules / Foot-pounds | Updates settings directly; outside trajectory parameters (toggling triggers no recalculation). Wired into Table, PNG & HUD energy (`78` host PASS; independent of distance/table overrides; CSV `ENERGY_J` stays canonical joules; historical table rounding and HUD truncation preserved). |

## Write ordering and precedence

Original 4-field global synchronization via `UpdateUnitPreferencesUseCase` writes active calibration -> active profile (if present) -> settings sequentially (not an atomic transaction; a profile write error returns early and leaves calibration mutated; DataStore-only reactive synchronization remains a proposed migration under `APP-02`).[^unit-sync-order]

- **Profile Selection (`SelectActiveProfileUseCase`):** Checks `saveShootingProfile` (`Result.Error`), while subsequent `setActiveShootingProfile`, `updateCalibration`, and `updateSettings` calls return `Unit` inside `try/catch` tracking `failedBoundary`; test alongside global unit toggles.
- **Nominal 100 yd ↔ 100 m Snapping (`UnitConverterUtil`):** `isDefaultHundredDistance`, `convertNominalDistanceYardsToMeters`, and `convertNominalDistanceMetersToYards` snap values within `0.05f` of `100.0f`, `91.44f`, or `109.36133f` to `100.0f` across unit switches so default 100 yd / 100 m setups avoid fractional drift.[^unit-converter-util]
- **Added Granular Units, Presets & Reset:** Added physical-unit actions update settings directly (presets also write them, while calibration/profile sync covers only the original 4 fields). Changing one granular dimension must not mutate others. First-install defaults are locale-dependent; `ResetUserSettingsUseCase` explicitly applies Imperial. Ballistic table unit overrides are transient/local.

## Storage units

| Existing field | Interpretation |
| :--- | :--- |
| `ShootingProfile.distanceYards`, `.zeroDistanceYards` | Legacy names: numeric values use `distanceUnitName` (yards or metres). Use unit-aware getters at physical consumers. |
| `TargetAnalysisEntity.distanceYards`, `.zeroDistanceYards` (target-session records) | Normalized yards derived from calibration's declared distance unit (distinct from saved shooting profiles). |
| `TargetCalibration.distanceValue`, `.zeroDistanceValue` | Numeric values in `distanceUnit`; `.distanceYards` and `.zeroDistanceYards` are derived yard getters. |
| `riserHeightInches` and other inch-suffixed geometry | Inches. |
| `bulletGrain` | Grains stored as text. |
| `velocityFps` | Legacy text; interpret via `velocityUnitName`. |
| `unitSymbol`, `distanceUnitName`, `velocityUnitName` | Metadata tags, not proof of SI storage. |

Use `ShootingProfile.zeroParameters` and `velocityMps`/`velocityInFps` accessors for normalized consumers. Internal solver normalization does not make public inputs/outputs SI-only. NEVER reinterpret old database values as SI or convert them twice; universal SI persistence requires a versioned schema/backfill plan (`APP-03`).

## Acceptance checks

Test initial locale defaults, explicit Imperial reset, independent granular changes, transient table overrides, saved profile selection, unit/value round trips, and each sequential write-failure point (`UnitSystemInvariantsIntegrationTest` covers current multi-repository flows, not cross-store atomicity). See [ADR-004](ADR-004-unit-system-ssot.md), [profiles](../features/favorites-profiles.md), [data lifetime](data-layer.md), and `APP-02`–`APP-04` in [implementation status](implementation-status.md).

[^unit-preferences-model]: [UserSettings.kt](../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UserSettings.kt).
[^unit-sync-order]: [UpdateUnitPreferencesUseCase.kt](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt).
[^unit-converter-util]: [UnitConverterUtil.kt](../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UnitConverterUtil.kt).
