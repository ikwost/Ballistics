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

## Lifecycle and authority

Proposed records name the problem, considered alternatives, decision owner, migration
costs and acceptance evidence. Accepted records preserve the decision, consequences
and date; status is not a claim that every desired guarantee is implemented.
Superseding a decision requires a new ADR and reciprocal supersedes/superseded-by links.
Do not silently rewrite an accepted decision into a different architecture.

The [OKF architecture concepts](index.md), including
[data lifetime](data-layer.md), [unit ownership](unit-system.md),
[navigation](ui-navigation.md), [design system](design-system.md), and
[MVI boundaries](mvi-architecture.md), describe current behavior from source.
Skills remain operational entry points. The
[implementation-status register](implementation-status.md) separates unmet requirements
from shipped behavior. Test references name relevant checks; file existence and a
passing documentation gate do not prove that those checks pass or cover every claim.
The 2026-09-16 reconciliation preserves prior text in Git at 7290a9d.
