---
type: Feature Contract
title: Settings and preferences
description: Describes shipped preferences, unit synchronization, and reset behavior.
tags: [settings, units, appearance]
sources:
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt
  - id: unit-preference-write-order
    resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
status: stable
---

# Settings and preferences

- **Scope & defaults:** Exposes appearance, language, 11 physical unit preferences, Canvas styles, and top-bar customization (selected top-bar actions above 3 enter overflow). First-install unit defaults follow locale; explicit reset applies Imperial. See [unit system](../architecture/unit-system.md) and [data lifetime](../architecture/data-layer.md).
- **Synchronized 4-unit updates (`UpdateUnitPreferencesUseCase`):** Global scale, distance, turret, and velocity actions update active calibration first, then the active profile (if present), then DataStore settings. A profile write error returns before the settings write (non-atomic; tracked in `APP-02`).[^unit-preference-write-order] Profile selection has its own synchronization path in [Favorites](favorites-profiles.md), while local [trajectory-table overrides](ballistic-table.md) never write global settings.
- **Granular 7-unit updates & reactive consumers:** Bullet-weight, temperature, pressure, altitude, wind-speed, energy, and bullet-dimension actions update DataStore directly (and propagate on preset changes via `UpdateUnitPreferencesUseCase`) without mutating profile or calibration fields. Reactive consumers preserve canonical storage and solver/CSV contracts across the [Favorites weight editor](../reports/favorites-bullet-weight-units.md), [Favorites bullet-dimension inputs](../reports/favorites-bullet-dimension-units.md), [Favorites environment inputs](../reports/favorites-environment-unit-preferences.md), [MV-temperature and saved-profile/timer mass readouts](../reports/remaining-unit-readouts.md), [Sniper HUD wind speed](../reports/wind-speed-preference.md), [Sniper HUD atmosphere](../reports/atmosphere-unit-preferences.md), [Match wind inputs](../reports/match-wind-unit-preferences.md), and [table/HUD/PNG energy displays](../reports/energy-unit-preferences.md). DataStore-only authority for the original 4 units and SI-only persistence remain proposed (`APP-02`–`APP-04` in [implementation status](../architecture/implementation-status.md)).
- **Partial-save integration checkpoint (`2026-10-19`):** The [qualified partial-save checkpoint](../audits/math/reference/partial-save-green-v1/report.md) records sequential partial completion with reported failure, safe retry identity, owned-success consumption, and velocity representability preflight before writes across Settings, Target, Shot Timer, and Favorites (`45` unique cases / `52` runs PASS; `246/248` protection PASS with `full_green=false`; cross-store atomicity and physical file deletion remain open).

[^unit-preference-write-order]: [UpdateUnitPreferencesUseCase.invoke](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt).
