---
type: Feature Contract
title: Settings and preferences
description: Describes shipped preferences, unit synchronization, and reset behavior.
tags: [settings, units, appearance]
sources:
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
status: stable
---

# Settings and preferences

Settings exposes appearance, language, eleven physical unit preferences, Canvas
styles, and top-bar customization. Selected top-bar actions can exceed three;
later actions enter overflow. The [unit contract](../architecture/unit-system.md)
defines storage meanings and write ordering. First-install unit defaults depend
on locale; explicit reset applies Imperial.

The original scale/distance/turret/velocity global actions use
`UpdateUnitPreferencesUseCase`: calibration is changed first, then an active profile if present, then settings. A profile error
returns before the settings write, so this is not atomic. Profile selection has a
separate synchronization path. [Favorites](favorites-profiles.md) and
[data lifetime](../architecture/data-layer.md) show the other state owners.
Local [trajectory-table overrides](ballistic-table.md) do not change global
preferences.

Added granular bullet-weight, temperature, pressure, altitude, wind-speed, energy
and bullet-dimension actions update settings directly. Preset changes propagate
these values through `UpdateUnitPreferencesUseCase`; they are not profile or
calibration fields. One granular change should preserve other preferences.
The [Favorites weight editor](../reports/favorites-bullet-weight-units.md),
[Favorites bullet-dimension inputs](../reports/favorites-bullet-dimension-units.md),
[Favorites environment inputs](../reports/favorites-environment-unit-preferences.md),
[MV-temperature and saved-profile/timer mass readouts](../reports/remaining-unit-readouts.md),
[Sniper HUD wind speed](../reports/wind-speed-preference.md),
[Sniper HUD atmosphere](../reports/atmosphere-unit-preferences.md),
[Match wind inputs](../reports/match-wind-unit-preferences.md), and
[table/HUD/PNG energy displays](../reports/energy-unit-preferences.md) now consume
these preferences reactively while preserving canonical storage and solver/CSV contracts
(see the [unit contract](../architecture/unit-system.md)). DataStore-only authority for the original four
dimensions and SI-only persistence remain proposed. APP-02 through APP-04 in the
[requirements register](../architecture/implementation-status.md) track
consistency, storage migration, and compatibility/round-trip evidence for added units.


## Final nondevice integration checkpoint, 2026-10-19

The [qualified partial-save checkpoint](../audits/math/reference/partial-save-green-v1/report.md)
records accepted sequential partial completion with reported failure and safe
retry through existing stores. Relevant Settings, Target, Shot Timer and
Favorites callers handle results, including nested Save/Delete paths. Global
velocity conversion preflights representability before writes and preserves
stored velocity tags and existing valid Float formatting. This does not make
cross-store updates atomic or restore completed earlier writes.

Focused evidence is45 unique passing cases across source versions,52 successful
executions; protection is248 cases with246 PASS and2 raw FAIL, full_green=false.
Stable retry identity, owned-success consumption and observed active-identity
snapshots have bounded desktop coverage. The withdrawn before-Init oracle is
separate from the OPEN already-started image-delete API limitation. Same-ID
reselection, wider races, durable recovery and physical deletion are not proven.
