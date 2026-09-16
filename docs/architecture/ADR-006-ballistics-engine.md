---
type: Architecture Decision
title: 'ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry'
description: Records the ADR-006 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../.agents/skills/ballistic-table/SKILL.md
status: stable
---

# ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry

## Status

Accepted (2026-08-27). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Keep trajectory-table computation behind domain use cases with explicit input units and optical geometry.

## Consequences and alternatives

The shipped table uses Float/Euler-style G1-scaled approximation. More advanced integration/drag models and accuracy guarantees require benchmark evidence (APP-06); the listed tests do not certify a universal tolerance.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current specification and rationale

- [Feature contract](../../.agents/skills/ballistic-table/SKILL.md)
- [Rationale](../../.agents/skills/ballistic-table/references/adr-006-rationale.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest" -q`
