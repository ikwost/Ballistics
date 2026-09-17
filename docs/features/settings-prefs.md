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

Settings exposes appearance, language, four granular unit dimensions, Canvas
styles, and top-bar customization. Selected top-bar actions can exceed three;
later actions enter overflow. The [unit contract](../architecture/unit-system.md)
defines storage meanings and write ordering. First-install unit defaults depend
on locale; explicit reset applies Imperial.

Global target/settings unit actions use `UpdateUnitPreferencesUseCase`: calibration
is changed first, then an active profile if present, then settings. A profile error
returns before the settings write, so this is not atomic. Profile selection has a
separate synchronization path. [Favorites](favorites-profiles.md) and
[data lifetime](../architecture/data-layer.md) show the other state owners.
Local [trajectory-table overrides](ballistic-table.md) do not change global
preferences.

One granular change should preserve the other dimensions. There is no global
weight unit; bullet weight remains grains. DataStore-only authority and SI-only
persistence are proposed, not shipped. APP-02 through APP-04 in the
[requirements register](../architecture/implementation-status.md) track
consistency, migration, and the fifth dimension.
