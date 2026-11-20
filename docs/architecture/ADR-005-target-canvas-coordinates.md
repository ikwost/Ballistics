---
type: Architecture Decision
title: 'ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline'
description: Stores target marks in normalized image coordinates and separates display transforms from perspective crop homography validation.
tags: [architecture, decision]
sources:
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt
  - id: warp-homography-guard
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt
status: stable
---

# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Represent calibration and impact positions in normalized image space and explicitly transform to displayed coordinates for rendering and gestures.
- **Tradeoffs & Boundaries:** Image-normalized positions decouple stored marks from device pixel dimensions at the cost of explicit aspect-fit/pan/zoom transform pipelines and gesture-state management. Perspective crop quads use a distinct display-coordinate boundary (normalized impacts do not imply normalized crop inputs), and corner-editing convexity checks alone are not a complete crop-execution guard (`APP-08`). Per the `2026-11-20` annotation (`T14` / `APP-08`), `PerspectiveWarpUtil` now also rejects nonfinite/degenerate ordered corners before and after clipping and checks `setPolyToPoly` failure, while fault-injection cleanup and minimum-area policies remain open.[^warp-homography-guard] Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](../features/target-analysis.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "TargetImageCoordinateUtilTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "PerspectiveWarpUtilTest" -q`.

[^warp-homography-guard]: [PerspectiveWarpUtil.kt](../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt).
