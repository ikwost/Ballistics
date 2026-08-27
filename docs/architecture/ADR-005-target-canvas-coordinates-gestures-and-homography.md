# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

## Status
**ACCEPTED** (2026-08-27)

---

## Context & Problem Statement
The Target Analysis Canvas is the visual and mathematical centerpiece of BallisticSpec. It must support high-precision mark placement, multi-group impact editing, calibration pin positioning, perspective document scanning, and pinch-zoom-pan manipulation across diverse device screen aspect ratios and physical densities.

Prior issues addressed by this design:
1. **Screen Resolution Coupling**: Storing touch coordinates in raw device pixels or Compose `Dp` caused coordinate drift and scaling bugs across screen rotations or different screen densities.
2. **Gesture Stale Closure Traps**: Coroutine-based pointer input loops in Compose often capture stale view state if mutable state isn't retrieved dynamically via lambdas during multi-pointer gestures.
3. **Perspective Distortion & Non-Convex Homography Crashing**: Cropping skewed target photos requires perspective quadrilateral transformation; non-convex quadrilaterals (bow-tie or self-intersecting shapes) cause mathematical singularity or matrix inversion crashes.

---

## Architectural Decisions & Invariants

### 1. Normalized Image Coordinate Space `[0.0, 1.0]`
- All domain coordinates ([`PointF`](../../core/model/src/main/java/com/eli/testai/core/model/PointF.kt), `calibrationPoint1`, `calibrationPoint2`, `aimPoint`, `TargetImpact.x/y`) MUST be stored strictly in **Normalized Image Coordinate Space** ranging from `(0.0, 0.0)` (top-left of the target photo) to `(1.0, 1.0)` (bottom-right of the target photo).
- Screen-space conversions are strictly isolated inside [`TargetImageCoordinateUtil`](../../feature/target/impl/src/main/java/com/eli/testai/ui/target/util/TargetImageCoordinateUtil.kt):
  $$X_{norm} = \frac{X_{canvas} - \text{Bounds}_{left}}{\text{Bounds}_{width}}, \quad Y_{norm} = \frac{Y_{canvas} - \text{Bounds}_{top}}{\text{Bounds}_{height}}$$
- Database entities and Domain Use Cases are completely decoupled from device pixels, canvas aspect ratios, and density metrics.

### 2. Multi-Tier Pointer Gesture Architecture
- Canvas gesture detection ([`TargetCanvasGestureHandler`](../../feature/target/impl/src/main/java/com/eli/testai/ui/target/components/canvas/TargetCanvasGestureHandler.kt)) separates **Transform Gestures** (multi-pointer pan and pinch-zoom) from **Action Gestures** (tap-to-place and drag-to-reposition).
- **Dynamic State Getter Lambdas**: Coroutine gesture detectors must evaluate canvas bounds, zoom scale, and active analysis mode dynamically via lambda suppliers to prevent stale closure bugs during drag-and-drop operations.
- **Euclidean Hit-Testing**: Drag selection determines the nearest dot using canvas-space Euclidean distance with a touch slop radius (minimum 48dp touch target):
  $$d = \sqrt{(X_{touch} - X_{dot})^2 + (Y_{touch} - Y_{dot})^2} \le R_{threshold}$$

### 3. Dynamic Auto-Magnifier Loupe
- When dragging a calibration pin, aim point, or shot impact, an auto-magnifier loupe overlay ([`TargetTouchPreviewLoupeDrawer`](../../feature/target/impl/src/main/java/com/eli/testai/ui/target/components/canvas/TargetTouchPreviewLoupeDrawer.kt)) dynamically renders a magnified lens offset above the user's finger.
- Enabled by default and toggleable via `UserSettings.autoMagnifierOnDrag`.

### 4. Perspective Scanning & Strictly Convex Homography
- Manual quadrilateral distortion correction ([`TargetScannerQuadUtil`](../../feature/target/impl/src/main/java/com/eli/testai/ui/target/util/TargetScannerQuadUtil.kt)) requires that the 4 corner handles form a **strictly convex polygon**.
- Convexity is validated via vector cross-products of all 4 consecutive edges:
  $$(p_1 - p_0) \times (p_2 - p_0), \quad (p_2 - p_1) \times (p_3 - p_1), \quad (p_3 - p_2) \times (p_0 - p_2), \quad (p_0 - p_3) \times (p_1 - p_3)$$
  All cross-products must share the identical sign ($\text{all} > 0$ or $\text{all} < 0$).
- Cropping is prevented and the approve button (`cd_target_approve_scan`) is disabled if the quadrilateral is concave or self-intersecting.

---

## Consequences & Verification

- **Device Independence**: Target sessions and bullet groupings saved on one device render with 100% precision on any other screen size or orientation.
- **Deterministic Math**: Homography perspective transforms cannot crash due to degenerate polygon matrices.
- **Automated Testing**: Validated via unit test suites covering coordinate projections and convexity validation.
