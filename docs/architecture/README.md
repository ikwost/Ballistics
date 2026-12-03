---
type: Architecture Guide
title: 'Architecture Decision Records (ADR) Index'
description: Summarizes architecture decisions and their lifecycle.
tags: [documentation]
sources:
  - resource: ../../AGENTS.md
status: stable
---

# Architecture Decision Records (ADR) Index

| ADR | Title |
| :--- | :--- |
| [ADR-001](ADR-001-mvi-architecture.md) | MVI Architecture & UDF |
| [ADR-002](ADR-002-multi-module.md) | Multi-Module Dependencies |
| [ADR-003](ADR-003-data-layer.md) | Data Layer & Sessions |
| [ADR-004](ADR-004-unit-system-ssot.md) | Unit System & SSOT |
| [ADR-005](ADR-005-target-canvas-coordinates.md) | Target Canvas |
| [ADR-006](ADR-006-ballistics-engine.md) | Ballistics Engine |
| [ADR-007](ADR-007-navigation3-architecture.md) | UI Navigation |
| [ADR-008](ADR-008-shot-timer-dsp.md) | Shot Timer DSP |
| [ADR-009](ADR-009-hit-factor.md) | Hit Factor Scoring |
| [ADR-010](ADR-010-sniper-mode.md) | Sniper Mode Physics |
| [ADR-011](ADR-011-kmp-shared-logic-native-ui.md) | Shared KMP Core, Native UI (Compose + iOS TCA) & Metro DI |

## Lifecycle and authority

- **ADR Lifecycle:** Proposed ADRs define the problem, alternatives, owner, migration cost, and acceptance evidence. Accepted ADRs preserve the decision, consequences, and date (acceptance does not imply every proposed guarantee is shipped; the `2026-09-16` source reconciliation preserves prior records at Git `7290a9d`). Superseding an accepted ADR requires a new ADR with reciprocal `supersedes`/`superseded-by` links—never silently rewrite an accepted architecture.
- **Contracts & Verification:** Curated [OKF architecture concepts](index.md) ([data-layer](data-layer.md), [unit-system](unit-system.md), [ui-navigation](ui-navigation.md), [design-system](design-system.md), [mvi-architecture](mvi-architecture.md)) document current shipped behavior; [implementation status](implementation-status.md) tracks open `APP-*` gaps; skills are operational entry points. Quoted `-Class` test references verify file existence during doc checks, not test execution or full requirement coverage.
