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
| `ShootingProfile.distanceYards`, `.zeroDistanceYards` | Legacy names: numeric values are in `distanceUnitName` (yards or metres). Use its unit-aware getters at physical consumers. |
| `TargetAnalysisEntity.distanceYards`, `.zeroDistanceYards` for target-session records | Normalized yards, produced from calibration's declared distance unit. These records are distinct from saved shooting profiles. |
| `TargetCalibration.distanceValue`, `.zeroDistanceValue` | Numeric values in `distanceUnit`; `.distanceYards` and `.zeroDistanceYards` are derived yard getters. |
| riserHeightInches and other inch-suffixed geometry | Inches |
| bulletGrain | Grains represented as text |
| velocityFps | Legacy text; interpret using velocityUnitName |
| unitSymbol, distanceUnitName, velocityUnitName | Metadata, not proof of SI storage |

Use ShootingProfile.zeroParameters and velocityMps/velocityInFps accessors for normalized consumers.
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


## Favorites weight consumer checkpoint, 2026-10-20

The [first added-unit consumer repair](../reports/favorites-bullet-weight-units.md) wires
the independent bulletWeightUnit into Favorites input. Presentation follows
settings; bulletGrain/drafts/profiles/solver values remain grains. A represented
unit/generation protects edits, invalid input is committed before raw publication,
and display-only changes preserve exact canonical text. No SI storage or shared
Settings write policy changed. All139 selected host cases pass. Temperature,
pressure, altitude, wind, energy, bullet dimensions and other display/export
consumers remain separately scoped rather than inferred from control existence.


## Independent HUD wind checkpoint, 2026-10-20

[Sniper HUD wind readouts](../reports/wind-speed-preference.md) consume windSpeedUnit
independently of distance, using existing conversion utilities and canonical m/s
callbacks. Both average/gust labels use stored gust. Fresh121 selected host cases
pass with HIGH review. Other explicit m/s surfaces and added dimensions remain
in the [remaining queue](../reports/remaining-implementation-execution.md).

## Independent HUD atmosphere checkpoint, 2026-10-20

[Atmosphere sheet and DA readouts](../reports/atmosphere-unit-preferences.md) consume
temperatureUnit, pressureUnit and altitudeUnit independently. Existing hPa/Celsius
controls and feet-to-metres DA submission remain canonical; live preferences do
not reset drafts or schedule solves. Fresh66 selected host cases, assembly and
HIGH review pass. Favorites environmental fields and remaining outputs follow.

## Favorites environment input checkpoint, 2026-10-20

[Four zero-condition fields](../reports/favorites-environment-unit-preferences.md) now
follow independent temperature, pressure and wind preferences while retaining
canonical Celsius/hPa/m/s strings. Display echoes and preference changes preserve
stored values; converted invalid edits block Save before raw publication. Fresh157
selected host cases, assembly and HIGH review pass. Node tables, dimensions and
remaining display/export consumers follow in separate batches.

## Favorites dimension input checkpoint, 2026-10-21

[Twist and bullet length](../reports/favorites-bullet-dimension-units.md) consume the
independent bulletDimensionUnit preference while storing inches. Exact decimal
25.4 conversion preserves supported endpoints; represented edits bypass legacy
direct-action filters without changing validators. The179 selected host cases,
assembly and fresh HIGH review pass. Other geometric fields retain their units.

## Remaining readout checkpoint, 2026-10-21

[MV-temperature rows and timer profile mass](../reports/remaining-unit-readouts.md) now
consume independent display preferences. The form's actual velocity tag chooses
node velocity readouts; stored Celsius/FPS nodes and grain profile values remain.
The144 selected host PASS have explicit current-versus-retained qualifications;
resource gates, assembly and HIGH review pass. Energy and Match wind follow.

## Independent energy checkpoint, 2026-10-21

[Table, PNG and HUD energy](../reports/energy-unit-preferences.md) follow the global
energyUnit independently of distance and local table overrides. Energy stays
outside trajectory parameters; changing it triggers no extra calculation. CSV
ENERGY_J remains canonical joules. Historical table rounding and HUD truncation
remain; 78 selected host cases, assembly and HIGH review pass. Match wind follows.
