---
type: Architecture Decision
title: 'ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics'
description: Keeps the 3DOF moist-air RK4 sniper solver and Monte Carlo WEZ simulator separate from HUD presentation and the simple trajectory table.
tags: [architecture, decision]
sources:
  - id: sniper-rk4-solver
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt
status: stable
---

# ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics

- **Status:** Accepted (2026-09-07); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Keep the richer sniper solver and uncertainty estimate separate from HUD presentation and the simple trajectory table.
- **Tradeoffs & Boundaries:** A dedicated solver, environmental inputs, and reticle presentation support long-range workflows beyond the trajectory table at the cost of environmental/uncertainty and lifecycle complexity. Per the `2026-10-26` annotation, moist atmosphere outputs, live moist-density RK4 trajectory integration in `SniperBallisticsSolver`, and fixed-sample/deterministic-seed WEZ Wilson 95% interval reporting are present, but deterministic sampling does not certify real-world accuracy; WEZ adaptive convergence and empirical calibration remain open (`APP-07`).[^sniper-rk4-solver] Broader replacement requires a new proposed ADR.
- **Contracts:** [OKF contract](../features/sniper-mode.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "SniperBallisticsSolverTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "SniperViewModelTest" -q`.

[^sniper-rk4-solver]: [SniperBallisticsSolver.kt](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt).
