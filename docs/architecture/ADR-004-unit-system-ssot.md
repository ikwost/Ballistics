---
type: Architecture Decision
title: 'ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture'
description: Governs sequential four-field unit synchronization across calibration, profile, and settings alongside direct granular unit preferences.
tags: [architecture, decision]
sources:
  - id: unit-sync-usecase
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
  - resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UserSettings.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
status: stable
---

# ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture

- **Status:** Accepted (2026-08-25); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Provide four independent unit dimensions (scale, distance, turret, velocity) and a macro unit-system action with explicit profile/session synchronization.[^unit-sync-usecase]
- **Tradeoffs & Boundaries:** Independent preferences support mixed display choices and macro presets, but cross-repository writes are sequential rather than atomic (exposing partial-failure states) and profile selection is a separate write path; DataStore-only reactive synchronization and SI-only persistence remain proposed migrations. Per the `2026-10-01` annotation (`APP-04`), the source now exposes eleven physical unit preferences (including grains/grams) plus reference/presentation preferences that update settings directly while sequential synchronization retains its original four-field scope. Read the [unit contract](unit-system.md) before changing write ordering, profile selection, persisted units, or reset defaults; broader replacement requires a new proposed ADR.
- **Contracts:** [OKF contract](unit-system.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "UnitSystemInvariantsIntegrationTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "UpdateUserSettingsUseCaseTest" -q`.

[^unit-sync-usecase]: [UpdateUnitPreferencesUseCase.kt](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt).
