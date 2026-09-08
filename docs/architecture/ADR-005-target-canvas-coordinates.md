# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/target-analysis/references/adr-005-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/target-analysis/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Store all domain coordinates (PointF, calibrationPoint1, calibrationPoint2, aimPoint, TargetImpact.x/y) strictly in Normalized Image Coordinate Space ranging from (0.0, 0.0) to (1.0, 1.0)."
  - "Separate Transform Gestures (pan, pinch-zoom) from Action Gestures (tap-to-place, drag-to-reposition)."
  - "Evaluate canvas bounds, zoom scale, and active analysis mode dynamically via lambda suppliers to prevent stale closure bugs."
  - "Use canvas-space Euclidean distance with a touch slop radius for Euclidean Hit-Testing."
  - "Validate strictly convex polygon via vector cross-products of all 4 consecutive edges before executing homography crop."
NEVER:
  - "Store touch coordinates in raw device pixels or Compose Dp."
  - "Allow perspective document scanning with non-convex quadrilaterals."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "TargetImageCoordinateUtilTest"`
`& .\scripts\agent\run_test.ps1 -Class "TargetScannerQuadUtilTest"`
