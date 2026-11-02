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

## Coordinate, session, and scanner contracts

- **Coordinate boundaries:** Calibration, aim point, and impacts use normalized image coordinates converted via aspect fit, pan, and zoom; perspective-crop corners cross a separate display-coordinate boundary ([ADR-005](../architecture/ADR-005-target-canvas-coordinates.md)). Keep calibration, aim, and impact editing modes distinct, and treat physical image coordinates independently of ambient RTL layout.
- **State & file paths:** `TargetDomainStateHolder` owns groups and image state beneath the ViewModel; the active-session repository holds calibration in process-local state, and saving a target summary does not reset the session ([data lifetime](../architecture/data-layer.md), `APP-01` in [implementation status](../architecture/implementation-status.md)). Camera temp images use the FileProvider cache root; ML Kit document scanner requires a first-use Google Play services download (`APP-08`).
- **Perspective crop (`T14`):** Corner editing checks convexity with consistently signed nonzero cross products (either winding). Crop execution validates finite, ordered, strictly convex corners before/after clipping, rejects failed `setPolyToPoly` transforms, and permits positive subpixel quads under the `100–2048 px` output policy ([T14 review](../audits/math/report.md); utility cleanup, late-cancellation regressions, and 1 emulator cyclic-color crop PASS).

## Bounded checkpoints and audit register

- **Physical direction glyphs & RTL (`T17`/`T04`, `2026-10-10`):** The [T17/T04 checkpoint](../audits/math/report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) uses `Filled` icons independent of RTL for turret `LEFT`/`RIGHT` prescriptions, compact wind arrows, `CW`/`CCW` guidance (`CCW` flips `RotateRight`), and photo clockwise rotation (`Undo` remains `AutoMirrored`; `+/-7` fixtures are prescriptions where tapping confirms; `12` SDK 34 native + `3` rotation + `4` transform PASS, including `90/180` positive canvas bounds).
- **Nearest calibration pin in image space (`T05`, `2026-10-10`):** The [T05 checkpoint](../audits/math/report.md#t05-image-space-calibration-pin-checkpoint-2026-10-10) passes captured image `width/height` aspect from `CanvasTap` in `CALIBRATE_SCALE` to the image-aware `PlaceCalibrationPointUseCase` overload (scaling `x` differences by aspect in `Double` before squared-distance comparison; ties select `P1`; supports `0.005` aspect without the setter's `0.01` floor; 2-arg overload and `5 px` separation threshold unchanged; `27` VM + `11` core PASS).
- **Reflected EXIF bitmap orientation (`T13`, `2026-10-11`):** [T13 evidence](../audits/math/report.md#t13-reflected-exif-decode-checkpoint-2026-10-11) flips horizontally first and then applies clockwise base angles `0/180/270/90` for reflected EXIF `2/4/5/7` in `BitmapFactory` (SDK `26–27` and fallback) and the all-SDK perspective-warp decoder, preserving EXIF `3/6/8`, modern `ImageDecoder`, and `2048` sampling (`20` new + `15` compatibility PASS across SDK 27 and SDK 34).
- **Synchronized viewport pan bounds (`T02`, `2026-10-11`):** [T02 evidence](../audits/math/report.md#t02-synchronized-pan-bounds-checkpoint-2026-10-11) clamps `TargetCanvasOverlay` pan immediately on sidebar/gesture zoom or viewport resize via a shared physical-pixel bounds helper (`width/height * (zoom - 1) / 2`, `zoom = 1` clears pan, factor `2` gesture motion; `9` native + `6` helper + `4/8` coordinate/metrics PASS).
- **Centered loupe padding at bitmap edges (`T03`, `2026-10-11`):** [T03 evidence](../audits/math/report.md#t03-centered-edge-loupe-checkpoint-2026-10-11) keeps the `3x` circular loupe logical crop and fixed crosshair centered on the local touched bitmap point near edges via scoped translation/scaling over the lens background without per-frame bitmap copies (`19` rendering + `4` coordinate PASS).
- **One-unit physical grid & visibility (`T15`, `2026-10-11`):** [T15 evidence](../audits/math/report.md#t15-physical-grid-spacing-checkpoint-2026-10-11) computes physical grid period as projected reference separation divided by selected-unit reference length (`1 cm` or `1 in`, `8` vs `20.32` local periods proportional by `2.54`, every-fifth major line), suppressing draw when `spacing * zoom < 10 px` (exact `10 px` visible; legacy `10 px` floor and `100 px` fallback removed; `15/11` RED -> `15` PASS + `4/8` compatibility).
- **Stringing diagnostic & async image leads (`T19`, `2026-10-13`):** The [T19 initial audit](../audits/math/reference/target-table-record-v1/t19-initial-high-audit.json) and [53-file routing registration](../audits/math/report.md#targettable-whole-file-registration-and-t19-initial-audit-2026-10-13) (`41` math routes, `12` exclusions, `309` anchors) document `DigitalCoachBanner` / `TargetGroupStatsCard` (`< 3` shots or both extents `<= 0.01 in` hides; `> 1.6 * max(other, 0.01)` selects vertical/horizontal, else balanced; `cm` multiplies by `2.54`; composition PASS, science `UNVERIFIED`, invalid-input `POLICY_OPEN`) and [two OPEN async image leads](../audits/math/reference/target-table-record-v1/open-source-leads.json) (late gallery/cache or crop completion after clear/discard/replacement).
