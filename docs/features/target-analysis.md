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
and accepts either winding. The crop execution path now checks finite, ordered,
strictly convex corners before and after clipping and rejects a failed
`setPolyToPoly` transform. A positive subpixel quad remains valid under the existing
100–2048 px output policy; no minimum-area policy has been established. Utility-local
bitmap and file cleanup and ordinary failure UI passed the bounded
[T14 review](../audits/math/report.md). The scanner adapter and use case now return
without extra dispatcher switches after the utility publishes the JPEG; queued
late-cancellation regressions passed. One Android emulator cyclic-color crop passed.
APP-08 still tracks fault injection, wider device rendering, and performance evidence.
Keep calibration, aim, and impact editing modes distinct, and treat physical
image coordinates independently of RTL layout.


## Physical target controls and RTL, 2026-10-10

[T17/T04 checkpoint](../audits/math/report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) records the bounded physical-glyph repair. Full turret LEFT/RIGHT prescriptions, compact wind arrows, CW/CCW turret guidance and photo clockwise rotation use Filled icons independent of ambient RTL. CCW still explicitly flips RotateRight; navigation Undo remains AutoMirrored. Up/down, confirmation state/callbacks, image coordinates, layout and all existing numerical calculations are preserved. The +/-7 fixtures are displayed prescriptions; tapping a turret confirms rather than adjusting a signed count.

Actual controlled SDK34 desktop native 12 regressions and existing rotation 3/normalized transform 4 tests pass. This includes baseline-PASS confirmation callbacks and photo callback 90/180 with positive canvas bounds; it does not repair or redefine zero-canvas rotation/reinitialization. Only output capture prefixes differ between adequate RED/GREEN assertions. No resources, public API, schema, quantization or calibration math change occurs. Physical device/touch/full-language integration and UI timing/allocation remain NOT_RUN; broader APP-01/APP-08 and numerical audit policies remain open.


## Nearest calibration pin in image space, 2026-10-10

In CALIBRATE_SCALE, CanvasTap passes the captured image width/height aspect to the explicit image-aware PlaceCalibrationPointUseCase overload. For supported finite normalized points and positive finite aspect, x differences are scaled by aspect before squared-distance comparison; both operands are promoted before subtraction. Ties select P1 and first/second pin placement is unchanged. Positive .005 aspect is supported without the setter's .01 floor being imposed on this helper. The existing two-argument overload preserves its original normalized Euclidean behavior and signature.

[T05 checkpoint](../audits/math/report.md#t05-image-space-calibration-pin-checkpoint-2026-10-10) records actual landscape/portrait failures, unchanged VM 27 PASS and core 11 PASS including seven new references. This repair does not change the 5 px reference-separation threshold, coordinate transforms, invalid-point/aspect, rotation or reinitialization policy. Desktop unit/state evidence does not certify physical calibration accuracy or physical-device interaction; those checks remain NOT_RUN.


## Reflected EXIF bitmap orientation, 2026-10-11

BitmapFactory display decoding on SDK 26-27 and newer fallback, and the all-SDK perspective-warp decoder, now preserve reflected EXIF 2/4/5/7. They flip horizontally first, then apply clockwise base angles 0/180/270/90 respectively and existing manual rotation. EXIF 3/6/8 behavior is retained. The modern ImageDecoder branch, 2048 sampling, bitmap lifetime, crop geometry, JPEG/output EXIF and public contracts are unchanged.

[T13 evidence](../audits/math/report.md#t13-reflected-exif-decode-checkpoint-2026-10-11) establishes actual desktop SDK 27 and SDK 34 asymmetric encoded-image tests: 20 new fixture cases and 15 existing compatibility cases pass. It does not certify physical API 26-27 codec/provider/camera parity or modern ImageDecoder integration. Those device checks remain TODO after remaining software tasks; no emulator/device ran in this checkpoint. Normal-path performance observations do not measure reflection-specific cost or native allocation.


## Synchronized viewport pan bounds, 2026-10-11

TargetCanvasOverlay keeps its remembered zoom, pan and viewport size synchronized: sidebar/gesture zoom changes clamp the current pan immediately, and viewport size changes clamp against the new dimensions. Both existing gesture clamp sites use the same internal physical-pixel bounds helper. For the existing zoom range, centered bounds are width/height times `(zoom - 1) / 2`; zoom 1 clears pan. Factor 2 gesture motion, physical local pointer coordinates, zoom limits, reference handles and image/scanner/reset policies are preserved.

[T02 evidence](../audits/math/report.md#t02-synchronized-pan-bounds-checkpoint-2026-10-11) records actual desktop sidebar/resize failures and unchanged nine native PASS, with helper six FIRST references and coordinate/metrics 4/8 compatibility. The internal read-only semantics seam is observation metadata, not a user action or public API. Actual single-pointer gesture controls pass; multi-pointer pinch is source-reviewed only. Physical-device parity, timing/allocation and unsupported invalid viewport/zoom policy remain unverified; no inverse-zoom coordinate patch or new validity rule is introduced.


## Centered loupe padding at bitmap edges, 2026-10-11

The loupe keeps its logical crop centered on the already-local touched bitmap point even near an edge. It draws the original bitmap with scoped translation and scaling, leaving the existing lens background in out-of-bitmap areas. The fixed crosshair remains centered over the touched source position. The unscaled loupe Canvas, centered-X/top-aligned image fit, existing 3 x zoom policy, circular clipping, reticle/title and source bitmap ownership are unchanged; no additional inverse zoom or per-frame source bitmap copy is added.

[T03 evidence](../audits/math/report.md#t03-centered-edge-loupe-checkpoint-2026-10-11) records actual desktop edge-padding and marker-centering failures, then 19 rendering PASS plus four coordinate compatibility PASS. The fixture uses the actual drawer with fixed raster probes; it does not exercise the full Overlay gesture lifecycle or every visual mode/style. Physical-device parity remains TODO after remaining software work; runtime allocation, latency, DI and arbitrary-pixel accuracy remain unverified.


## One-unit physical grid and screen visibility, 2026-10-11

The physical target grid uses the projected reference separation divided by the selected-unit reference length, retaining one cm or inch per period. It requires a bitmap, finite positive canvas dimensions/reference length, finite reference points and finite positive projected spacing. Drawing is suppressed when spacing times zoom is strictly below 10 screen pixels; exact equality is visible. The former local 10-pixel spacing floor and 100-pixel fallback are removed. Existing Float projection, public/default zoom, Overlay integration, strokes/colors/every-fifth major pattern, loops and bitmap ownership are preserved.

[T15 evidence](../audits/math/report.md#t15-physical-grid-spacing-checkpoint-2026-10-11) records actual desktop 15/11 first-assertion RED, then unchanged 15 PASS plus coordinate 4/metrics 8. Stored-Float near-equality remains hidden, distinct from binary-exact equality. Corresponding cm/inch calibrations yield 8/20.32 local periods, proportional by 2.54. Drawing count can increase when zoom permits finer local periods; timing/allocation are unmeasured. Physical-device grid/zoom parity is TODO after software tasks, and full Overlay lifecycle, DI and physical calibration accuracy remain unverified; no emulator/device ran in this checkpoint.


## Stringing diagnostic and asynchronous image source leads, 2026-10-13

The completed fresh HIGH target/table review registers T19 from DigitalCoachBanner and its TargetGroupStatsCard caller. The banner hides for fewer than3 shots or both bounding extents<=.01 inches, otherwise selects vertical when vertical>1.6*max(horizontal,.01), horizontal when horizontal>1.6*max(vertical,.01), and balanced otherwise. Equality is balanced; the floor remains inches and cm output multiplies by2.54. The [full initial audit](../audits/math/reference/target-table-record-v1/t19-initial-high-audit.json) records bounded finite/nonnegative source composition PASS, diagnostic calibration/causal advice scientifically UNVERIFIED, and invalid-input POLICY_OPEN. Source examples are not executed fixtures; focused T19 tests and measured runtime/device behavior remain NOT_RUN.

The [completed routing registration](../audits/math/report.md#targettable-whole-file-registration-and-t19-initial-audit-2026-10-13) is53 files/41 mathematical routes/12 exclusions with309 anchors; whole-file MAPPED is routing evidence, never scientific PASS. Gallery/cache publication after a newer selection/clear and crop success/error after Discard/clear/replacement remain [two OPEN unexecuted source leads](../audits/math/reference/target-table-record-v1/open-source-leads.json). Utility cancellation evidence does not establish ViewModel/launcher supersession safety. Deferred native regressions are required before promoting defects or authorizing repairs. No application source, test or locale changed; wider APP-01/APP-08, resource presentation and device parity remain unfinished.
