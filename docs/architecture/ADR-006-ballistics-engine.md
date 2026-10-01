---
type: Architecture Decision
title: 'ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry'
description: Records the ADR-006 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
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

The main table loop uses Float/Euler integration with G1 drag-table lookup, while bore zeroing uses the shared Double/RK4 engine. More advanced integration/drag models and accuracy guarantees require benchmark evidence (APP-06); the listed tests do not certify a universal tolerance.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current implementation annotation (2026-10-01)

`BallisticTrajectoryMath` now delegates G1 drag lookup and bore zeroing to
`VectorBallisticsEngine`; its principal trajectory loop remains Float/Euler.
This records current implementation without replacing the accepted decision.

## Current contract

- [OKF contract](../features/ballistic-table.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest" -q`

## Rationale

The table needs to express optical offset, drop, velocity and flight time while
preserving clear unit boundaries and responsive rendering. The current lightweight
Euler-style, G1-scaled implementation is distinct from the sniper solver.

A numerical approximation has model/range limitations. The current hybrid lookup/zeroing changes do not establish full main-loop RK4/Double
migration, G7 selection, impossible-solution detection or a percentage accuracy
bound. Those require separate implementation and reference evidence. See the
[current contract](../features/ballistic-table.md) and APP-06 in
[implementation status](implementation-status.md).
