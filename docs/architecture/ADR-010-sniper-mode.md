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

This adds environmental/uncertainty inputs and lifecycle complexity. Atmospheric humidity outputs and Wilson confidence reporting exist; live dry-density drag and adaptive convergence remain gaps (APP-07); deterministic sampling is not proof of model accuracy.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current implementation annotation (2026-10-01)

Moist atmosphere outputs and Wilson interval reporting are present. These code
observations do not certify real-world accuracy or complete moist-density use in
the live firing solution. The accepted solver/HUD separation remains unchanged.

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

Current atmospheric outputs use humidity, but live trajectory integration still
passes dry density. WEZ retains fixed sampling and a deterministic seed, and now
returns a Wilson 95% interval; adaptive convergence remains absent.
Keep implemented behavior distinct from desired modeling extensions; see the
[current contract](../features/sniper-mode.md) and APP-07 in
[implementation status](implementation-status.md).
