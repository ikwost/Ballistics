# Target coordinate rationale

Image-normalized calibration and impact positions avoid tying stored marks to one
device's pixel dimensions. Rendering/hit testing must convert through aspect-fit,
pan and zoom transforms. Perspective crop quads use their own display-coordinate
boundary; normalized impact coordinates do not imply normalized crop inputs.

The tradeoff is explicit transforms and gesture-state management. Convexity checks
during corner editing are not a complete crop-execution guard. See the
[current skill](../SKILL.md) and APP-08 in
[implementation status](../../../../docs/architecture/implementation-status.md).
