---
type: Feature Contract
title: Ballistic trajectory table
description: Describes the shipped G1-scaled trajectory table and its unit boundaries.
tags: [ballistics, trajectory, units]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt
status: stable
---

# Ballistic trajectory table

The table computes optical offset, drop, velocity, and flight time with `Float`
state, Euler-style integration, and a fixed coefficient scaled by G1 BC. It is
distinct from [Sniper Mode's solver](sniper-mode.md). The
[trajectory decision](../architecture/ADR-006-ballistics-engine.md) records the
model tradeoff.

Inputs are normalized according to declared units: m/s enters directly, while
fps is converted through `UnitConverterUtil`. Domain and saved-profile boundaries
still contain named non-SI units. Local table distance/unit overrides do not write
global [settings](settings-prefs.md). Numeric validation and fallback behavior
come from the actual use cases and input components, not a documentation schema.

Zero search has no explicit impossible-solution result; later distances can use
terminal integration state. RK4, table-based G1/G7 selection, Double conversion,
and universal accuracy claims are not shipped. APP-06 in the
[requirements register](../architecture/implementation-status.md) requires
benchmark provenance, input units, and tolerances before numerical claims.
