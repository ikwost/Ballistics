# Sniper HUD and uncertainty rationale

A separate solver, environmental inputs and reticle presentation support a richer
workflow than the simple trajectory table. Uncertainty estimates communicate the
effect of the simulator's inputs but do not establish calibrated real-world accuracy.

The current density calculation omits humidity effects; WEZ uses a fixed sample count
and deterministic seed rather than adaptive convergence/confidence reporting.
Keep implemented behavior distinct from desired modeling extensions; see the
[current skill](../SKILL.md) and APP-07 in
[implementation status](../../../../docs/architecture/implementation-status.md).
