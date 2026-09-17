---
type: Architecture Decision
title: 'ADR-002: Multi-Module Architecture and Dependency Boundaries'
description: Records the ADR-002 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../settings.gradle.kts
status: stable
---

# ADR-002: Multi-Module Architecture and Dependency Boundaries

## Status

Accepted (2026-08-25). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Keep app-owned assembly, seven core modules and feature API/implementation pairs. Avoid cross-feature implementation dependencies.

## Consequences and alternatives

The split makes ownership explicit but requires dependency/DI maintenance. Package names are not Gradle boundaries. Some feature implementations depend on core/data; AppModuleKoinTest checks DI creation, not all import/dependency constraints.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current contract

- [OKF contract](mvi-architecture.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "AppModuleKoinTest" -q`

## Rationale

The 22-module layout separates the app assembly, seven shared core modules and seven
feature API/implementation pairs. Public contracts allow the app to compose features
without introducing direct cross-feature implementation dependencies.

More modules require explicit dependency and DI maintenance. Package names are not
module boundaries: some implementations use ui.<feature> rather than .impl packages.
Current feature implementation dependencies on core/data must not be mistaken for
a fully enforced domain-only dependency graph. AppModuleKoinTest verifies DI creation;
review Gradle edges/imports separately. See [llms.txt](../../llms.txt).
