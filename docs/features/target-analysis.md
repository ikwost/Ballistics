---
type: Feature Contract
title: Target analysis
description: Describes target-photo calibration, impact marking, and perspective crop behavior.
tags: [target, calibration, photo]
sources:
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt
status: stable
---

# Target analysis

Calibration, aim point, and impacts use normalized image coordinates where their
models define them. Rendering and hit testing convert through aspect fit, pan, and
zoom. Perspective-crop corners cross a separate display-coordinate boundary. The
[coordinate decision](../architecture/ADR-005-target-canvas-coordinates.md) explains
why those transforms are explicit.

`TargetDomainStateHolder` owns groups and image state beneath the ViewModel; the
active-session repository holds calibration in process-local state. Saving a target
summary does not itself reset the session. See [data lifetime](../architecture/data-layer.md)
and APP-01 in the [requirements register](../architecture/implementation-status.md).

Camera temporary images use the FileProvider cache root. ML Kit document scanner
components require a first-use Google Play services download; camera, gallery, and
manual crop remain separate paths. System PhotoPicker controls vary by device.

Corner editing checks convexity with consistently signed nonzero cross products
and accepts either winding. The crop execution path does not yet establish ordered
corners, minimum area, or singular-transform rejection; `PerspectiveWarpUtil`
ignores the `setPolyToPoly` boolean result. APP-08 tracks that missing guard.
Keep calibration, aim, and impact editing modes distinct, and treat physical
image coordinates independently of RTL layout.
