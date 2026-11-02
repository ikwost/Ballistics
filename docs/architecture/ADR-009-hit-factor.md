---
type: Architecture Decision
title: 'ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine'
description: Records the ADR-009 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt
status: stable
---

# ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine

- **Status:** Accepted (2026-09-07); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Share Hit Factor and tactical calculations through model/domain contracts, including timer/history entry.
- **Tradeoffs & Boundaries:** Model/domain calculations keep scoring and tactical analytics testable across UI, timer, and history (raw points floor at zero and domain scoring guards nonpositive time, while UI time rounding is a separate boundary). The calculator is not a full stage/match adjudicator; rule-dependent division/stage extensions, route loading, saved vs. unsaved timer handoffs, and near-zero time thresholds require explicit follow-up decisions (`APP-11`). Broader replacement requires a new proposed ADR.
- **Contracts:** [OKF contract](../features/hit-factor.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "HitFactorScoreTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "HitFactorViewModelTest" -q`.
