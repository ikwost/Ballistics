---
type: Architecture Decision
title: 'ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics'
description: Records the ADR-010 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
status: stable
---

# ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics

## Status

Accepted (2026-09-07). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Keep the richer sniper solver and uncertainty estimate separate from HUD presentation and the simple trajectory table.

## Consequences and alternatives

This adds environmental/uncertainty inputs and lifecycle complexity. Atmospheric humidity outputs, moist-air density in live RK4 trajectory integration, and Wilson confidence reporting exist; WEZ adaptive convergence and empirical calibration remain gaps (APP-07); deterministic sampling is not proof of model accuracy.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current implementation annotation (2026-10-26)

Moist atmosphere outputs, live moist-density trajectory integration in `SniperBallisticsSolver`, and Wilson interval reporting are present. These code
observations do not certify real-world accuracy or adaptive WEZ convergence. The accepted solver/HUD separation remains unchanged.

## Current contract

- [OKF contract](../features/sniper-mode.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "SniperBallisticsSolverTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "SniperViewModelTest" -q`

## Rationale

A separate solver, environmental inputs and reticle presentation support a richer
workflow than the simple trajectory table. Uncertainty estimates communicate the
effect of the simulator's inputs but do not establish calibrated real-world accuracy.

Current atmospheric outputs and live `SniperBallisticsSolver` trajectory integration use moist-air density for represented pressure, temperature and humidity. WEZ retains fixed sampling and a deterministic seed, and now
returns a Wilson 95% interval; adaptive convergence remains absent.
Keep implemented behavior distinct from desired modeling extensions; see the
[current contract](../features/sniper-mode.md) and APP-07 in
[implementation status](implementation-status.md).
