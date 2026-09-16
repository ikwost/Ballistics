---
type: Architecture Decision
title: 'ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics'
description: Records the ADR-010 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../.agents/skills/sniper-mode/SKILL.md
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

This adds environmental/uncertainty inputs and lifecycle complexity. Humidity effects and adaptive convergence/confidence reporting are not implemented (APP-07); deterministic sampling is not proof of model accuracy.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current specification and rationale

- [Feature contract](../../.agents/skills/sniper-mode/SKILL.md)
- [Rationale](../../.agents/skills/sniper-mode/references/adr-010-rationale.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "SniperBallisticsSolverTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "SniperViewModelTest" -q`
