---
type: Feature Contract
title: Ballistic trajectory table
description: Describes the shipped G1-scaled trajectory table and its unit boundaries.
tags: [ballistics, trajectory, units]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
status: stable
---

# Ballistic trajectory table

The table computes optical offset, drop, velocity, and flight time with `Float`
state and Euler-style trajectory integration with Mach-dependent G1 drag-table
lookup from `VectorBallisticsEngine`. Bore zeroing delegates to that engine's
Double/RK4 search. It is
distinct from [Sniper Mode's solver](sniper-mode.md). The
[trajectory decision](../architecture/ADR-006-ballistics-engine.md) records the
model tradeoff.

Inputs are normalized according to declared units: m/s enters directly, while
fps is converted through `UnitConverterUtil`. Domain and saved-profile boundaries
still contain named non-SI units. Local table distance/unit overrides do not write
global [settings](settings-prefs.md). Numeric validation and fallback behavior
come from the actual use cases and input components, not a documentation schema.

Zero search has no explicit impossible-solution result; later distances can use
terminal integration state. The main trajectory loop has not migrated to RK4/Double and does not expose G7
selection. Universal accuracy claims are not established. APP-06 in the
[requirements register](../architecture/implementation-status.md) requires
benchmark provenance, input units, and tolerances before numerical claims.
