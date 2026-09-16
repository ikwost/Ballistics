---
type: Architecture Decision
title: 'ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle'
description: Records the ADR-003 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../.agents/skills/data-layer/SKILL.md
status: stable
---

# ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle

## Status

Accepted (2026-08-25). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Persist saved records in Room and preferences in typed JSON DataStore. Keep unfinished target state distinct from saved summaries.

## Consequences and alternatives

Current active calibration is process-local and target state is ViewModel-owned. Full process-death recovery is not guaranteed. Changing draft ownership or migration behavior requires separate implementation evidence (APP-01).

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current specification and rationale

- [Feature contract](../../.agents/skills/data-layer/SKILL.md)
- [Rationale](../../.agents/skills/data-layer/references/adr-003-rationale.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "TargetDomainStateHolderTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "DefaultActiveSessionRepositoryTest" -q`
