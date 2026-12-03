---
type: Feature Contract
title: Settings and preferences
description: Describes shipped preferences, unit synchronization, and reset behavior.
tags: [settings, units, appearance]
sources:
  - resource: ../../feature/settings/api/src/main/java/com/eli/ballisticspec/feature/settings/api/SettingsRoute.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsScreen.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureBindings.kt
  - resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UserSettings.kt
  - id: app-language
    resource: ../../core/preferences-model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/AppLanguage.kt
  - id: language-search
    resource: ../../core/preferences-model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/LanguageSearchMapper.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/LanguageSearchMapper.kt
  - id: appearance-string-keys
    resource: ../../core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/StringKey.kt
  - id: appearance-string-resolver
    resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/localization/AppearanceStringResolver.kt
  - id: appearance-action-handler
    resource: ../../feature/settings/presentation/src/commonMain/kotlin/com/eli/ballisticspec/feature/settings/presentation/AppearanceActionHandler.kt
  - id: unit-preference-write-order
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - id: settings-reset
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUserSettingsUseCase.kt
  - id: settings-json-store
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
status: stable
---

# Settings and preferences

- **Scope & defaults:** Organizes preferences into five sections (`Appearance & Language`, `Startup & Navigation`, `Measurement Unit System`, `Target Canvas & Visual Style`, and `System & Data`): theme (`ThemeMode` `SYSTEM`/`LIGHT`/`DARK`/`NIGHT_VISION`, plus a conditional 22-color spectrum `NightVisionColor` gradient slider without preset buttons shown only when `NIGHT_VISION` is active), language, foreground keep-screen-on (`keepScreenOn`, default `false`), main launch screen (`startScreen: AppStartScreen`, default `TARGET_ANALYSIS`, covering all seven main feature screens), top-bar customization (selected top-bar actions above 3 enter overflow), inline metric button visibility, 11 physical unit preferences (with secondary environmental/ballistic/HUD units grouped in a collapsible subgroup), Canvas interaction switches and collapsible marker styles/colors, and reset; see [design system](../architecture/design-system.md), [MVI architecture](../architecture/mvi-architecture.md), and [UI navigation](../architecture/ui-navigation.md). First-install unit defaults follow device locale; explicit reset writes typed JSON settings (`user_settings.json`, restoring `keepScreenOn = false` and `startScreen = TARGET_ANALYSIS`) and invokes Imperial unit synchronization.[^settings-reset][^settings-json-store] See [unit system](../architecture/unit-system.md) and [data lifetime](../architecture/data-layer.md).
- **Appearance message keys.** The Android resolver maps every portable settings text key to an existing centralized string resource and preserves `ERROR` severity for the load and save failure snackbars.
- **Language search.** The Android picker uses the shared search mapper for locale-independent case and accent matching. Search keeps the existing precedence of language codes, labels, and keyword aliases.[^language-search]
- **Android appearance actions.** `SettingsViewModel` observes the full `UserSettings` record and delegates language and system, light, and dark theme writes to the shared appearance handler. A rejected write queues a local `ERROR` snackbar. Language selection dismisses the picker immediately. Night vision, its color, and full reset keep their existing Android write paths.[^appearance-action-handler]
- **Foreground Keep-Screen-On (`keepScreenOn`):** When enabled, `MainActivity` applies `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON` only while resumed in the foreground (`ON_RESUME` sets, `ON_PAUSE` clears) and exposes `LocalKeepScreenOnEnabled` so `SniperHudRoute` preserves the window flag on disposal instead of clearing an active global keep-screen-on preference.
- **Synchronized 4-unit updates (`UpdateUnitPreferencesUseCase`):** Global scale, distance, turret, and velocity actions update active calibration first, then the active profile (if present), then DataStore settings. A profile write error returns before the settings write (non-atomic; tracked in `APP-02`).[^unit-preference-write-order] Profile selection has its own synchronization path in [Favorites](favorites-profiles.md), while local [trajectory-table overrides](ballistic-table.md) never write global settings.
- **Granular 7-unit updates & reactive consumers:** Bullet-weight, temperature, pressure, altitude, wind-speed, energy, and bullet-dimension actions update DataStore directly (and propagate on preset changes via `UpdateUnitPreferencesUseCase`) without mutating profile or calibration fields. Reactive consumers preserve canonical storage and solver/CSV contracts across the Favorites weight editor, Favorites bullet-dimension inputs, Favorites environment inputs, MV-temperature and saved-profile/timer mass readouts, Sniper HUD wind speed, Sniper HUD atmosphere, Match wind inputs, and table/HUD/PNG energy displays. DataStore-only authority for the original 4 units and SI-only persistence remain proposed (`APP-02`–`APP-04` in [implementation status](../architecture/implementation-status.md)).
- **Partial-save boundary (`2026-10-19`):** Sequential multi-store writes across Settings, Target, Shot Timer, and Favorites report partial completion with safe retry identity and velocity representability preflight before writes; cross-store atomicity and physical file deletion remain open.

[^unit-preference-write-order]: [UpdateUnitPreferencesUseCase.invoke](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt).
[^settings-reset]: [ResetUserSettingsUseCase](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt).
[^settings-json-store]: [OfflineFirstUserSettingsRepository](../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt).
[^appearance-action-handler]: [AppearanceActionHandler](../../feature/settings/presentation/src/commonMain/kotlin/com/eli/ballisticspec/feature/settings/presentation/AppearanceActionHandler.kt).
[^language-search]: [LanguageSearchMapper](../../core/preferences-model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/LanguageSearchMapper.kt).
