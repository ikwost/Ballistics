---
type: Feature Contract
title: Target analysis
description: Describes target-photo calibration, impact marking, and perspective crop behavior.
tags: [target, calibration, photo]
sources:
  - resource: ../../feature/target/api/src/main/java/com/eli/ballisticspec/feature/target/api/TargetAnalysisRoute.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModel.kt
  - id: target-state-holder
    resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/geometry/TargetImageCoordinateMath.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/geometry/PerspectiveQuadMath.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/target/TargetSessionState.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/target/GroupStringingDiagnostic.kt
  - resource: ../../core/ballistics-math/src/commonMain/kotlin/com/eli/ballisticspec/domain/scanner/PerspectiveQuad.kt
  - id: target-active-session
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/DefaultActiveSessionRepository.kt
  - id: perspective-warp
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/util/BallisticMath.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/PlaceCalibrationPointUseCase.kt
  - resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/BallisticsModels.kt
status: stable
---

# Target analysis

## Coordinate, session, and scanner contracts

- **Photo geometry ownership.** The shared `:core:domain` source set owns aspect-fit photo transforms and crop corner validation. Android retains the Compose coordinate adapters, crop orchestration, and bitmap warp.

- **Coordinate boundaries:** Calibration, aim point, and impacts use normalized image coordinates converted via aspect fit, pan, and zoom; perspective-crop corners cross a separate display-coordinate boundary ([ADR-005](../architecture/ADR-005-target-canvas-coordinates.md)). Keep calibration, aim, and impact editing modes distinct, treat physical image coordinates independently of ambient RTL layout, and apply centralized canvas/typography styling from [design system](../architecture/design-system.md).
- **State & file paths:** `TargetDomainStateHolder` owns reactive group and image state beneath `TargetAnalysisViewModel` ([MVI architecture](../architecture/mvi-architecture.md)), delegating pure photo/aspect/calibration/group reset transitions to shared `TargetSessionState` (`:core:domain` `commonMain`), while `TargetDomainStateHolder.recalculateAllGroups` runs with generation guards.[^target-state-holder] `DefaultActiveSessionRepository` holds calibration (`TargetCalibration`) in process-local state, and saving a target summary does not reset the session ([data lifetime](../architecture/data-layer.md), [unit system](../architecture/unit-system.md), [UI navigation](../architecture/ui-navigation.md), `APP-01` in [implementation status](../architecture/implementation-status.md)).[^target-active-session] Camera temp images use the FileProvider cache root; ML Kit document scanner requires a first-use Google Play services download (`APP-08`).
- **Perspective crop (`T14`):** Corner editing checks convexity with consistently signed nonzero cross products (either winding). Crop execution in `PerspectiveWarpUtil` validates finite, ordered, strictly convex corners before/after clipping, rejects failed `setPolyToPoly` transforms, and permits positive subpixel quads under the `100–2048 px` output policy (`T14` utility cleanup, late-cancellation regressions, and 1 emulator cyclic-color crop passed, while fault-injection cleanup, broader device EXIF/geometry, and performance measurement remain open).[^perspective-warp]

## Bounded checkpoints and open caveats

- **Physical direction glyphs & RTL (`T17`/`T04`, `2026-10-10`):** Uses `Filled` icons independent of RTL for turret `LEFT`/`RIGHT` prescriptions, compact wind arrows, `CW`/`CCW` guidance (`CCW` flips `RotateRight`), and photo clockwise rotation (`Undo` remains `AutoMirrored`; `+/-7` fixtures are prescriptions where tapping confirms; includes `90/180` positive canvas bounds).
- **Nearest calibration pin in image space (`T05`, `2026-10-10`):** Passes captured image `width/height` aspect from `CanvasTap` in `CALIBRATE_SCALE` to the image-aware `PlaceCalibrationPointUseCase` overload (scaling `x` differences by aspect in `Double` before squared-distance comparison; ties select `P1`; supports `0.005` aspect without the setter's `0.01` floor; 2-arg overload and `5 px` separation threshold unchanged).
- **Reflected EXIF bitmap orientation (`T13`, `2026-10-11`):** Flips horizontally first and then applies clockwise base angles `0/180/270/90` for reflected EXIF `2/4/5/7` in `BitmapFactory` (SDK `26–27` and fallback) and the all-SDK perspective-warp decoder, preserving EXIF `3/6/8`, modern `ImageDecoder`, and `2048` sampling.
- **Synchronized viewport pan bounds (`T02`, `2026-10-11`):** Clamps `TargetCanvasOverlay` pan immediately on sidebar/gesture zoom or viewport resize via a shared physical-pixel bounds helper (`width/height * (zoom - 1) / 2`, `zoom = 1` clears pan, factor `2` gesture motion).
- **Centered loupe padding at bitmap edges (`T03`, `2026-10-11`):** Keeps the `3x` circular loupe logical crop and fixed crosshair centered on the local touched bitmap point near edges via scoped translation/scaling over the lens background without per-frame bitmap copies.
- **One-unit physical grid & visibility (`T15`, `2026-10-11`):** Computes physical grid period as projected reference separation divided by selected-unit reference length (`1 cm` or `1 in`, `8` vs `20.32` local periods proportional by `2.54`, every-fifth major line), suppressing draw when `spacing * zoom < 10 px` (exact `10 px` visible; legacy `10 px` floor and `100 px` fallback removed).
- **Stringing diagnostic & open async image leads (`T19`, `2026-10-13` & `2026-12-03`):** Shared `GroupStringingClassifier` (`:core:domain` `commonMain`) defines the pure classification rules (`DigitalCoachBanner` / `TargetGroupStatsCard` hide below `3` shots or when both extents are `<= 0.01 in`, and classify vertical/horizontal above `1.6 * max(other, 0.01)` else balanced; `cm` multiplies by `2.54`; empirical thresholds and invalid-input policies stay open). Two async image race leads remain open: late gallery/cache import or perspective-crop completion racing clear, discard, or image replacement.

[^target-state-holder]: [TargetDomainStateHolder](../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt).
[^target-active-session]: [DefaultActiveSessionRepository](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/DefaultActiveSessionRepository.kt).
[^perspective-warp]: [PerspectiveWarpUtil](../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt).
