---
type: Feature Contract
title: Settings and preferences
description: Describes shipped preferences, unit synchronization, and reset behavior.
tags: [settings, units, appearance]
sources:
  - resource: ../../feature/settings/api/src/main/java/com/eli/ballisticspec/feature/settings/api/SettingsRoute.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsScreen.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt
  - id: unit-preference-write-order
    resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - id: settings-reset
    resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUserSettingsUseCase.kt
  - id: settings-json-store
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
status: stable
---

# Settings and preferences

- **Scope & defaults:** Exposes appearance (`ThemeMode` `SYSTEM`/`LIGHT`/`DARK`/`NIGHT_VISION`, plus a conditional 22-color spectrum `NightVisionColor` gradient slider without preset buttons shown only when `NIGHT_VISION` is active), language, 11 physical unit preferences, Canvas styles, and top-bar customization (selected top-bar actions above 3 enter overflow; see [design system](../architecture/design-system.md), [MVI architecture](../architecture/mvi-architecture.md), and [UI navigation](../architecture/ui-navigation.md)). First-install unit defaults follow device locale; explicit reset writes typed JSON settings (`user_settings.json`) and invokes Imperial unit synchronization.[^settings-reset][^settings-json-store] See [unit system](../architecture/unit-system.md) and [data lifetime](../architecture/data-layer.md).
- **Synchronized 4-unit updates (`UpdateUnitPreferencesUseCase`):** Global scale, distance, turret, and velocity actions update active calibration first, then the active profile (if present), then DataStore settings. A profile write error returns before the settings write (non-atomic; tracked in `APP-02`).[^unit-preference-write-order] Profile selection has its own synchronization path in [Favorites](favorites-profiles.md), while local [trajectory-table overrides](ballistic-table.md) never write global settings.
- **Granular 7-unit updates & reactive consumers:** Bullet-weight, temperature, pressure, altitude, wind-speed, energy, and bullet-dimension actions update DataStore directly (and propagate on preset changes via `UpdateUnitPreferencesUseCase`) without mutating profile or calibration fields. Reactive consumers preserve canonical storage and solver/CSV contracts across the Favorites weight editor, Favorites bullet-dimension inputs, Favorites environment inputs, MV-temperature and saved-profile/timer mass readouts, Sniper HUD wind speed, Sniper HUD atmosphere, Match wind inputs, and table/HUD/PNG energy displays. DataStore-only authority for the original 4 units and SI-only persistence remain proposed (`APP-02`–`APP-04` in [implementation status](../architecture/implementation-status.md)).
- **Partial-save boundary (`2026-10-19`):** Sequential multi-store writes across Settings, Target, Shot Timer, and Favorites report partial completion with safe retry identity and velocity representability preflight before writes; cross-store atomicity and physical file deletion remain open.

[^unit-preference-write-order]: [UpdateUnitPreferencesUseCase.invoke](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt).
[^settings-reset]: [ResetUserSettingsUseCase](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt).
[^settings-json-store]: [OfflineFirstUserSettingsRepository](../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt).
