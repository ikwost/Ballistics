---
type: Architecture Decision
title: 'ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline'
description: Records the ADR-005 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt
status: stable
---

# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Represent calibration and impact positions in normalized image space and explicitly transform to displayed coordinates for rendering and gestures.
- **Tradeoffs & Boundaries:** Image-normalized positions decouple stored marks from device pixel dimensions at the cost of explicit aspect-fit/pan/zoom transform pipelines and gesture-state management. Perspective crop quads use a distinct display-coordinate boundary (normalized impacts do not imply normalized crop inputs), and corner-editing convexity checks are not a complete crop-execution guard (`APP-08`). Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](../features/target-analysis.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "TargetImageCoordinateUtilTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "PerspectiveWarpUtilTest" -q`.
