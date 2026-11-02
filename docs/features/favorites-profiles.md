---
type: Feature Contract
title: Favorites and profiles
description: Describes saved firearm profiles, active selection, and input limits.
tags: [profiles, favorites, persistence]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/MvTemperatureNodeDefaults.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt
status: stable
---

# Favorites and profiles

## Profile persistence, validation, and unit contracts

- **Persistence & normalized uniqueness:** Saves firearm/ammunition profiles and selects the active configuration via domain use cases; dirty forms require discard confirmation ([data lifetime](../architecture/data-layer.md), `APP-02`/`APP-03`/`APP-09` in [implementation status](../architecture/implementation-status.md)). Profile names enforce the [normalized uniqueness contract](../reports/profile-name-uniqueness.md): save checks `<= 50` raw UTF-16 code units before trimming, recomputes an NFC/ROOT-lowercase/NFC key backed by a unique Room index (sessions use `NULL` keys), and rejects conflicting writes with `DuplicateTitle` without altering active selection. Notes cap at `300` characters; blank bullet-grain text is accepted at the form boundary (`168 gr` truing fallback).
- **Declared storage units & reactive editors:** Legacy `distanceYards`/`zeroDistanceYards` store yards or metres per `distanceUnitName`, geometry stores inches, bullet weight stores grains, and velocity text uses `velocityUnitName` ([unit system](../architecture/unit-system.md), [settings](settings-prefs.md)). Reactive editors and readouts follow independent unit preferences while preserving canonical storage and validation:
  - [Favorites weight editor](../reports/favorites-bullet-weight-units.md): `grains`/`grams` display and gram-edit conversion without rewriting untouched mass (`139` host PASS; `2026-10-20`).
  - [Zero atmosphere & powder-temperature fields](../reports/favorites-environment-unit-preferences.md): Independent temperature, pressure, and wind preferences over canonical Celsius, hPa, and `m/s` storage (`157` host PASS; `2026-10-20`).
  - [Twist & bullet length](../reports/favorites-bullet-dimension-units.md): Independent `in`/`mm` preferences over canonical inch storage and Miller stability operands (`179` host PASS; `2026-10-21`).
  - [Read-only MV-temperature rows](../reports/remaining-unit-readouts.md): Follow selected temperature unit and form velocity tag over Celsius/FPS nodes (`144` host PASS = `126` current + `18` cached; `2026-10-21`).

## Bounded checkpoints and audit register

- **Save validation & advanced zero initialization (`U06`, `2026-10-07`):** The [U06 save foundation](../audits/math/report.md#u06-profile-save-and-temperature-node-unit-checkpoint-2026-10-07--bounded-pass) validates raw tagged distances and advanced inputs (invalid values, out-of-range latitude, or negative riser reject via `DatabaseError` before write/activation), preserves `m/s` velocity tags, drag model, powder sensitivity, true-click ratio, default reticle, and uneditable zero latitude, and converts metric velocity to FPS on Add-node (`2800 FPS` unparseable fallback). The [corrective zero-init repair](../audits/math/report.md#u06-advanced-zero-initialization-checkpoint-2026-10-07---bounded-pass) preserves all 10 advanced zero fields across both init paths and validates 9 numeric strings against a private stored baseline.
- **Velocity string formatting (`U04`, `2026-10-09`):** The [U04 checkpoint](../audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) requires converted velocity values in manual unit switches and `ToggleMetricSystem` to be finite and within `Int` bounds before FPS nearest rounding or `m/s` near-ten (`< 2.5`) rounding, retaining raw velocity, source unit tag, and validation error on conversion failure.
- **Temperature-node validation & dormant interpolator (`B13`, `2026-10-12`):** The [B13 checkpoint](../audits/math/report.md#b13-dormant-temperature-interpolation-and-profile-guards-2026-10-12) supersedes the earlier open node-validation note: guards require finite Celsius node temperatures (rejecting duplicates including `+0`/`-0`) and positive finite FPS velocities across Add, draft JSON persistence, and direct Save (`81/81` VM + `78` prior = `159` selected PASS, superseding historical `81/2` fixture counter error; `W20` source `38` / doc `66` pins preserved). The dormant interpolator uses `Double` affine arithmetic (`15 °C` empty baseline); the live solver still applies the ambient-temperature shift (`100–2000 m/s` clamp) to manual MV without transporting `zeroPowderTempCelsius` through `ZeroConditions`.
- **Restored draft stability & async source leads (`2026-10-13`):** The [HIGH source review](../audits/math/report.md#favoritessettings-completed-source-review-registration-2026-10-13) and [retained scheduling leads](../audits/math/reference/favorites-settings-record-v1/open-source-leads.json) document initial stability incoherence on restored existing-profile drafts (UI displays draft twist/length while initial Miller calculation uses persisted geometry until edited) and two unverified async races (suspended initialization or save completion racing a newer/reset form).
- **Partial save, image retention & storage reopen (`2026-10-19/20`):**
  - [Qualified partial-save checkpoint](../audits/math/reference/partial-save-green-v1/report.md) (`2026-10-19`): Sequential partial completion with reported failure, safe retry identity, owned-success consumption, and velocity representability preflight (`45` unique cases / `52` runs PASS; `246/248` protection PASS, `full_green=false`).
  - [Favorites image retention repair](../reports/favorites-image-retention-repair.md) (`2026-10-20`): Supersedes the open cleanup-admission race—Save, Discard, and Reset retain form image URIs without submitting destructive cleanup (`121` tests across 7 suites PASS).
  - [File-backed storage reopen](../reports/persistence-reopen-verification.md) (`2026-10-20`): Native Room and typed JSON DataStore close/reopen preserve tagged profiles, active selection, edits, deletion fallback, and settings (`8` real-file cases; `17` unique tests across 4 suites PASS).
