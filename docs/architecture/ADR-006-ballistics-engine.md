---
type: Architecture Decision
title: 'ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry'
description: Isolates table trajectory computation and optical sight-height geometry behind domain use cases using G1 drag lookup and RK4 bore zeroing.
tags: [architecture, decision]
sources:
  - id: table-euler-math
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
status: stable
---

# ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Keep trajectory-table computation behind domain use cases with explicit input units and optical sight height geometry.
- **Tradeoffs & Boundaries:** Expressing optical offset, drop, velocity, and flight time behind domain use cases preserves clear unit boundaries and responsive rendering distinct from the sniper solver. Per the `2026-10-01` and `2026-11-20` annotations (`APP-06`), `BallisticTrajectoryMath` delegates G1 drag-table lookup and Double/RK4 bore zeroing to `VectorBallisticsEngine` with bounded zero/progress/bracket/residual guards and unvisited-distance `CalculationFailed` rejection while its main trajectory loop remains Float/Euler; this hybrid path does not establish main-loop RK4/Double migration, G7 selection, or universal percentage accuracy bounds.[^table-euler-math] Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](../features/ballistic-table.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest" -q`.

[^table-euler-math]: [BallisticTrajectoryMath.kt](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt).
