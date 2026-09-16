---
type: Architecture Decision
title: 'ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer'
description: Records the ADR-001 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../.agents/skills/mvi-architecture/SKILL.md
status: stable
---

# ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer

## Status

Accepted (2026-08-25). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Use immutable observable state, explicit actions and domain use cases for discrete feature behavior. Allow composed state holders and local continuous gesture state.

## Consequences and alternatives

This makes state transitions traceable while retaining responsive gestures. It adds mapping/coordination code. Existing features differ in StateFlow exposure; do not claim a uniform implementation or complete routing without source evidence.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current specification and rationale

- [Feature contract](../../.agents/skills/mvi-architecture/SKILL.md)
- [Rationale](../../.agents/skills/mvi-architecture/references/adr-001-rationale-mvi.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "TargetAnalysisViewModelTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "BallisticTableViewModelTest" -q`
