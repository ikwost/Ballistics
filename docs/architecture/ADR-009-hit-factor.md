---
type: Architecture Decision
title: 'ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine'
description: Records the ADR-009 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../.agents/skills/hit-factor/SKILL.md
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

## Current specification and rationale

- [Feature contract](../../.agents/skills/hit-factor/SKILL.md)
- [Rationale](../../.agents/skills/hit-factor/references/adr-009-rationale.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "HitFactorScoreTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "HitFactorViewModelTest" -q`
