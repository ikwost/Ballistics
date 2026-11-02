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

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Keep trajectory-table computation behind domain use cases with explicit input units and optical sight height geometry.
- **Tradeoffs & Boundaries:** Expressing optical offset, drop, velocity, and flight time behind domain use cases preserves clear unit boundaries and responsive rendering distinct from the sniper solver. Per the `2026-10-01` annotation, `BallisticTrajectoryMath` delegates G1 drag-table lookup and Double/RK4 bore zeroing to `VectorBallisticsEngine` while its main trajectory loop remains Float/Euler; this hybrid path does not establish main-loop RK4/Double migration, G7 selection, impossible-solution detection, or universal percentage accuracy bounds (`APP-06`). Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](../features/ballistic-table.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest" -q`.
