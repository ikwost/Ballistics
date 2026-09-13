# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/target-analysis/references/adr-005-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/target-analysis/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "TargetImageCoordinateUtilTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "PerspectiveWarpUtilTest" -q`
