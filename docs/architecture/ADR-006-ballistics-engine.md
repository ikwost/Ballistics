# ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/ballistic-table/references/adr-006-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/ballistic-table/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Integrate standard G1 projectile drag equations using a discrete numerical step size of 0.5 ms."
  - "Execute all internal simulation math in standard SI units before formatting for presentation."
  - "Solve initial barrel launch angle to intersect optical Line of Sight at zero distance."
  - "Execute trajectory calculations encapsulated in CalculateBallisticTrajectoryUseCase on Dispatchers.Default."
  - "Dynamically assemble effective calculation parameters according to strict precedence rules (Overrides > Active Profile > Calibration > Presets)."
  - "Preserve meters per second directly; convert feet per second via UnitConverterUtil.fpsToMps based on calibration.velocityUnit."
  - "Safely fallback to preset default if resolved muzzle velocity is outside bounds [30.0, 1524.0] m/s or [100, 5000] fps."
NEVER:
  - "Execute trajectory integration on the UI main thread."
  - "Calculate scope turret zero adjustments without converting linear drop at range to angular scope clicks."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest"`
`& .\scripts\agent\run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest"`
