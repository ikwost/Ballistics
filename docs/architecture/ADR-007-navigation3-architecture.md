---
type: Architecture Decision
title: 'ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts'
description: Records the ADR-007 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
status: stable
---

# ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts

## Status

Accepted (2026-08-27). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Use serializable Navigation3 keys with app-owned assembly and explicit external-intent resolution.

## Consequences and alternatives

Saved back stacks and feature isolation require route serialization and entry lifecycle checks. Hit Factor currently carries transient values and an optional ID; an ID-only redesign must handle unsaved results (APP-11).

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current contract

- [OKF contract](ui-navigation.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "MainActivityViewModelTest" -q`

## Rationale

Serializable Navigation3 keys and app-owned assembly support saved back stacks and
feature isolation. Intent resolution provides direct entry points and a fallback
destination; device delivery and back gestures still require runtime verification.

The existing Hit Factor route carries transient timer values and an optional ID so
unsaved results can be scored. Replacing it with ID-only loading requires a decision
about saving, missing records and restore behavior. See the [current contract](ui-navigation.md).
