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

## Status

Accepted (2026-09-07). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Share Hit Factor and tactical calculations through model/domain contracts, including timer/history entry.

## Consequences and alternatives

This keeps calculation behavior testable. The current calculator is not a complete stage/match adjudicator; route loading and the near-zero time threshold need an explicit follow-up decision (APP-11).

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current contract

- [OKF contract](../features/hit-factor.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "HitFactorScoreTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "HitFactorViewModelTest" -q`

## Rationale

Model/domain calculations let the UI, timer and history share score and tactical
calculations. Raw points are floored at zero; the current score guards nonpositive
time, while UI time rounding is a separate boundary.

The feature is a calculator, not a complete match adjudicator. Rule-dependent
extensions need an explicit version/division/stage scope. Saved and unsaved timer
handoffs differ; see the [current contract](../features/hit-factor.md) rather than the historical plan.
