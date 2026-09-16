---
name: ballistic-table
description: Use when changing the Ballistic Trajectory Table, exterior trajectory calculations, ammo presets, or local table unit overrides.
---

# ballistic-table

Modules: :feature:ballistics:api, :feature:ballistics:impl, :core:domain

Implementation package: com.eli.ballisticspec.ui.ballistics. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Shipped model and UI boundary

BallisticTrajectoryMath implements the table calculation with Float state,
Euler-style integration and a fixed coefficient scaled by G1 BC. The table has no
implemented G1/G7 retardation-table selection or RK4 guarantee. The sniper solver
is a different implementation; do not transfer its features to the table docs.

Normalize integration inputs using their declared units. Preserve m/s input directly;
convert fps via UnitConverterUtil according to velocityUnit. Domain/profile boundaries
still include mixed units. Keep table overrides local and do not mutate global unit
preferences from BallisticTableViewModel.

Use existing ammo presets, numeric validation and BallisticUnitTextField/
BallisticSpecTextField APIs. Source validation and parameter resolution are the
authority for bounds and fallback behavior; do not treat documentation pseudocode
as an executable input schema.

## Limits and evidence

Current zero search does not expose an explicit impossible-solution result.
Later ranges can use terminal integration state. Do not represent those outputs as
a validated supported-range guarantee. RK4, explicit G1/G7 tables, Double conversion
and stronger failure handling remain APP-06 in
[implementation status](../../../docs/architecture/implementation-status.md).

Numerical changes require the math-auditor's documented benchmark provenance,
inputs, units and absolute/relative tolerances. Existing tests establish only their
named cases; no universal percentage-accuracy claim is supplied here.

## References

- [Model rationale](references/adr-006-rationale.md)
- [Table implementation](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt)
