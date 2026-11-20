---
type: Feature Contract
title: Favorites and profiles
description: Describes saved firearm profiles, active selection, and input limits.
tags: [profiles, favorites, persistence]
sources:
  - resource: ../../feature/favorites/api/src/main/java/com/eli/ballisticspec/feature/favorites/api/FavoritesRoute.kt
  - resource: ../../feature/favorites/api/src/main/java/com/eli/ballisticspec/feature/favorites/api/AddEditProfileRoute.kt
  - id: profile-save-validation
    resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt
  - id: active-profile-sync
    resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/PrepareProfileDraftUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileUseCase.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - id: draft-stability-mapper
    resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileFormMapper.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/MvTemperatureNodeDefaults.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MvTempInterpolator.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/StabilityCalculator.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt
status: stable
---

# Favorites and profiles

## Profile persistence, validation, and unit contracts

- **Persistence & normalized uniqueness:** Saves firearm/ammunition profiles and selects the active configuration via domain use cases; dirty forms require discard confirmation ([data lifetime](../architecture/data-layer.md), `APP-02`/`APP-03`/`APP-09` in [implementation status](../architecture/implementation-status.md), [MVI architecture](../architecture/mvi-architecture.md), and [UI navigation](../architecture/ui-navigation.md)).[^profile-save-validation] Profile names enforce the [normalized uniqueness contract](../reports/profile-name-uniqueness.md): save checks `<= 50` raw UTF-16 code units before trimming, recomputes an NFC/ROOT-lowercase/NFC key backed by a unique Room index (sessions use `NULL` keys), and rejects conflicting writes with `DuplicateTitle` without altering active selection. Notes cap at `300` characters; blank bullet-grain text is accepted at the form boundary (`168 gr` truing fallback).
- **Declared storage units & reactive editors:** Legacy `distanceYards`/`zeroDistanceYards` store yards or metres per `distanceUnitName`, geometry stores inches, bullet weight stores grains, and velocity text uses `velocityUnitName` ([unit system](../architecture/unit-system.md), [settings](settings-prefs.md), [design system](../architecture/design-system.md)). Selecting an active profile synchronizes profile, active calibration, and unit settings via `SelectActiveProfileUseCase` (which checks `saveShootingProfile`'s `Result.Error` while remaining store writes return `Unit` inside exception handling).[^active-profile-sync] Reactive editors and readouts follow independent unit preferences while preserving canonical storage and validation:
  - [Favorites weight editor](../reports/favorites-bullet-weight-units.md): `grains`/`grams` display and gram-edit conversion without rewriting untouched mass.
  - [Zero atmosphere & powder-temperature fields](../reports/favorites-environment-unit-preferences.md): Independent temperature, pressure, and wind preferences over canonical Celsius, hPa, and `m/s` storage.
  - [Twist & bullet length](../reports/favorites-bullet-dimension-units.md): Independent `in`/`mm` preferences over canonical inch storage and Miller stability operands.
  - [Read-only MV-temperature rows](../reports/remaining-unit-readouts.md): Follow selected temperature unit and form velocity tag over Celsius/FPS nodes.

## Bounded checkpoints and open caveats

- **Save validation & advanced zero initialization (`U06`, `2026-10-07`):** Validates raw tagged distances and advanced inputs (invalid values, out-of-range latitude, or negative riser reject via `DatabaseError` before write/activation), preserves `m/s` velocity tags, drag model, powder sensitivity, true-click ratio, default reticle, and uneditable zero latitude, and converts metric velocity to FPS on Add-node (`2800 FPS` unparseable fallback). Both initialization paths preserve all 10 advanced zero fields and validate 9 numeric strings against a private stored baseline ([U06 checkpoints](../audits/math/report.md#u06-profile-save-and-temperature-node-unit-checkpoint-2026-10-07--bounded-pass)).
- **Velocity string formatting (`U04`, `2026-10-09`):** Manual unit switches and `ToggleMetricSystem` require converted velocity values to be finite and within `Int` bounds before FPS nearest rounding or `m/s` near-ten (`< 2.5`) rounding, retaining raw velocity, source unit tag, and validation error on conversion failure ([U04 checkpoint](../audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09)).
- **Temperature-node validation & `zeroPowderTempCelsius` (`B13`, `2026-10-12`):** Guards require finite Celsius node temperatures (rejecting duplicates including `+0`/`-0`) and positive finite FPS velocities across Add, draft JSON persistence, and direct Save (`MvTempInterpolator` remains dormant for live velocity lookup). Live powder-sensitivity solving uses `ZeroConditions.zeroPowderTempCelsius` (`100–2000 m/s` clamp) while stored `MvTempNode` rows remain dormant without temperature-kind, calibration-ID, or reference-MV context ([B13 checkpoint](../audits/math/report.md#b13-dormant-temperature-interpolation-and-profile-guards-2026-10-12)).
- **Restored draft stability & async source leads:** `AddEditProfileFormMapper` prioritizes restored `savedDraft` twist/length over `editingProfile` when computing initial Miller stability (`StabilityCalculator` remains distinct from `SniperBallisticsSolver`).[^draft-stability-mapper] Two async source races remain open from source review: suspended initialization or save completion racing a newer/reset form ([Favorites/Settings review](../audits/math/report.md#favoritessettings-completed-source-review-registration-2026-10-13)).
- **Partial save, image retention & storage reopen (`2026-10-19/20`):** Sequential multi-store writes remain non-atomic with preflight validation and safe retry identity (cross-store atomicity and physical file deletion remain open; see [checkpoint register](../reports/checkpoint-register-2026-10.md)). [Favorites image retention repair](../reports/favorites-image-retention-repair.md) supersedes the cleanup-admission race by retaining form image URIs across Save, Discard, and Reset without destructive cleanup, and [file-backed storage reopen](../reports/persistence-reopen-verification.md) confirms native Room and DataStore close/reopen preserve tagged profiles, active selection, edits, deletion fallback, and settings.

[^profile-save-validation]: [SaveFavoriteProfileUseCase](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt).
[^active-profile-sync]: [SelectActiveProfileUseCase](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt).
[^draft-stability-mapper]: [AddEditProfileFormMapper](../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileFormMapper.kt).
