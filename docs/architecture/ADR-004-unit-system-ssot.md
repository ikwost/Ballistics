---
type: Architecture Decision
title: 'ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture'
description: Records the ADR-004 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt
status: stable
---

# ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture

## Status

Accepted (2026-08-25). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Provide four independent unit dimensions and a global unit-system action with explicit profile/session synchronization.

## Consequences and alternatives

Current writes are sequential, not atomic. Profile selection is another write path; DataStore-only synchronization, SI-only persistence and a fifth dimension are proposed migrations (APP-02 through APP-04).

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current contract

- [OKF contract](unit-system.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "UnitSystemInvariantsIntegrationTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "UpdateUserSettingsUseCaseTest" -q`

## Rationale

Independent scale, distance, turret and velocity preferences support mixed display
choices. A macro unit-system switch applies a coherent set of these four values.
The current implementation synchronizes several repositories sequentially; it is
not a transaction and does not provide the proposed DataStore-only reactive design.

The tradeoff is explicit coordination and partial-failure exposure. See the
[unit contract](unit-system.md) before changing write ordering,
profile selection, persisted units or reset defaults.
