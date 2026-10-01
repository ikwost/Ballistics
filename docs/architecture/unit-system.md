---
type: Architecture Guide
title: Current unit-system contract
description: Defines shipped unit dimensions, synchronization order, and storage meanings.
tags: [architecture, units, persistence]
sources:
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
status: stable
---

# Current unit-system contract

The original four-dimension review used 7290a9d on 2026-09-16. The 2026-10-01
source audit reconciles added preferences; no current runtime verification is implied. Read with
[Settings](../features/settings-prefs.md) and the
[requirements register](implementation-status.md).

## Physical unit preferences

| Dimension | Type | Meaning |
| :--- | :--- | :--- |
| Scale | MeasurementUnit | Inches/centimeters for target scale |
| Distance | DistanceUnit | Yards/meters for displayed distance |
| Turret | TurretIncrement | Existing MOA/MIL click increments |
| Velocity | VelocityUnit | Feet per second/meters per second |

`UnitPreferences` also contains `bulletWeightUnit` (grains/grams),
`temperatureUnit`, `pressureUnit`, `altitudeUnit`, `windSpeedUnit`, `energyUnit`
and `bulletDimensionUnit`: eleven physical unit preferences in total. Wind
reference, target designation, hold style and hold precision are additional
reference/presentation preferences. Serialized defaults and settings controls
exist; stored bullet weight remains grains. APP-04 retains compatibility and
conversion acceptance work rather than proposing an absent fifth dimension.

## Write ordering and precedence

The original four target/settings global actions use UpdateUnitPreferencesUseCase. The actual order
is active calibration, active profile if present, then settings. A profile error
returns before settings and can leave calibration changed. This is sequential
cross-repository synchronization, not an atomic transaction.

SelectActiveProfileUseCase is a separate synchronization path and currently does not
handle every write result. Test profile selection alongside global unit toggles.
Ballistics table overrides are transient/local, not global preference mutations.

First-install defaults are locale-dependent; ResetUserSettingsUseCase explicitly
applies Imperial. One granular dimension should not implicitly change another.
Added granular physical-unit actions update settings directly. Presets also write
these added preferences, but calibration/profile synchronization concerns the
original four fields. A DataStore-only reactive implementation for those original
fields remains an explicit migration requirement.

## Storage units

| Existing field | Interpretation |
| :--- | :--- |
| distanceYards, zeroDistanceYards | Yards |
| riserHeightInches and other inch-suffixed geometry | Inches |
| bulletGrain | Grains represented as text |
| velocityFps | Legacy text; interpret using velocityUnitName |
| unitSymbol, distanceUnitName, velocityUnitName | Metadata, not proof of SI storage |

Use ShootingProfile.velocityMps/velocityInFps accessors for normalized consumers.
Integration normalizes appropriate quantities internally; its public inputs and
results can still carry named non-SI units. Never reinterpret old database values or
convert them twice. Universal SI persistence needs a versioned schema/backfill plan.

## Acceptance checks

Cover initial locale defaults, explicit reset, independent granular changes,
transient table overrides, saved profile selection, unit/value round trips, and
each write-failure point. Existing UnitSystemInvariantsIntegrationTest covers the
current multi-repository design and must evolve with a migration; it does not prove
cross-store atomicity.

See the [unit decision](ADR-004-unit-system-ssot.md),
[profiles](../features/favorites-profiles.md), and
[data lifetime](data-layer.md) for related boundaries. APP-02 through APP-04
remain centralized in the [requirements register](implementation-status.md).
