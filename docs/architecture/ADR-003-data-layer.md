---
type: Architecture Decision
title: 'ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle'
description: Records the ADR-003 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt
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

## Current contract

- [OKF contract](data-layer.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "TargetDomainStateHolderTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "DefaultActiveSessionRepositoryTest" -q`

## Rationale

Room and typed JSON DataStore keep saved records and settings available locally.
An active range session also needs temporary state that survives ordinary navigation
without saving an unfinished target summary. The current design splits process-local
calibration from ViewModel-owned target state; it does not guarantee full process-death
recovery. See the [current contract](data-layer.md) and APP-01/APP-02 in
[implementation status](implementation-status.md).

Tradeoff: retaining drafts in memory avoids unintended saves but limits recovery.
Any draft-persistence redesign must define ownership, restore/reset behavior and
failure handling. ML Kit's initial component download is a separate offline prerequisite.
