# ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/ballistic-table/references/adr-006-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/ballistic-table/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest" -q`
