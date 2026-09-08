The Target Analysis Canvas is the visual and mathematical centerpiece of BallisticSpec. It must support high-precision mark placement, multi-group impact editing, calibration pin positioning, perspective document scanning, and pinch-zoom-pan manipulation across diverse device screen aspect ratios and physical densities.

Prior issues addressed by this design:
1. **Screen Resolution Coupling**: Storing touch coordinates in raw device pixels or Compose `Dp` caused coordinate drift and scaling bugs across screen rotations or different screen densities.
2. **Gesture Stale Closure Traps**: Coroutine-based pointer input loops in Compose often capture stale view state if mutable state isn't retrieved dynamically via lambdas during multi-pointer gestures.
3. **Perspective Distortion & Non-Convex Homography Crashing**: Cropping skewed target photos requires perspective quadrilateral transformation; non-convex quadrilaterals (bow-tie or self-intersecting shapes) cause mathematical singularity or matrix inversion crashes.
