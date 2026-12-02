---
type: Architecture Decision
title: 'ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer'
description: Mandates immutable observable UI state, explicit action boundaries, and domain use cases while permitting local continuous gesture state.
tags: [architecture, decision]
sources:
  - id: mvi-result
    resource: ../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/Result.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt
status: stable
---

# ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer

- **Status:** Accepted (2026-08-25); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Use immutable observable state, explicit actions, and domain use cases returning `Result<D, E>` for discrete feature behavior while allowing composed state holders and local continuous gesture state.[^mvi-result]
- **Tradeoffs & Boundaries:** Traceable state transitions and responsive gestures trade off against mapping/coordination code; domain use cases keep repository coordination and business rules out of rendering, while composed state holders and local gesture state avoid forcing frame-by-frame interactions through the business-action loop. Existing features differ in `StateFlow` exposure (do not claim a uniform backing-field implementation or single-function effect routing without source evidence). Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](mvi-architecture.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "TargetAnalysisViewModelTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "BallisticTableViewModelTest" -q`.

[^mvi-result]: [Result.kt](../../core/units/src/commonMain/kotlin/com/eli/ballisticspec/core/model/Result.kt).
