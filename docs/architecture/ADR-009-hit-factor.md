---
type: Architecture Decision
title: 'ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine'
description: Places Major/Minor Hit Factor scoring and break-even calculations in shared model and domain contracts decoupled from UI entry.
tags: [architecture, decision]
sources:
  - id: hf-score-model
    resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorModels.kt
  - resource: ../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/HitFactorUseCases.kt
status: stable
---

# ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine

- **Status:** Accepted (2026-09-07); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Share Hit Factor and tactical calculations through model/domain contracts, including timer/history entry.[^hf-score-model]
- **Tradeoffs & Boundaries:** Model/domain calculations keep scoring and tactical analytics testable across UI, timer, and history (raw points floor at zero). Per the `2026-11-20` annotation (`APP-11`), `HitFactorScore` guards `stageTimeSeconds.isFinite() && stageTimeSeconds >= 0.01` with `Long` point subtotals and `generateHitFactorShareText` uses `Long` arithmetic, while UI time rounding stays a separate boundary. The calculator is not a full stage/match adjudicator; rule-dependent division/stage extensions, saved vs. unsaved timer handoffs, and near-zero time UX policies require explicit follow-up decisions (`APP-11`). Broader replacement requires a new proposed ADR.
- **Contracts:** [OKF contract](../features/hit-factor.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "HitFactorScoreTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "HitFactorViewModelTest" -q`.

[^hf-score-model]: [HitFactorModels.kt](../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorModels.kt).
