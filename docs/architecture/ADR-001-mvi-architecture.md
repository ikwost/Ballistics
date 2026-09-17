---
type: Architecture Decision
title: 'ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer'
description: Records the ADR-001 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/Result.kt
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

## Current contract

- [OKF contract](mvi-architecture.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "TargetAnalysisViewModelTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "BallisticTableViewModelTest" -q`

## Rationale

Immutable observable state and explicit actions make discrete feature behavior easier
to trace and test. Domain use cases keep repository coordination and business rules
out of rendering code. Composed state holders and local continuous gesture state
avoid forcing unrelated frame-by-frame interactions through the business-action loop.

This trades explicit contracts and mapping code for clearer ownership. It does not
mean every feature has an identical backing-field implementation or all effects are
already routed through one function. Read the [current contract](mvi-architecture.md).
