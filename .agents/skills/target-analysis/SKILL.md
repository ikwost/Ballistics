---
name: target-analysis
description: Use when changing target-photo workflows, calibration, impact marking, perspective crop, or dispersion statistics.
---

# target-analysis

Modules: :feature:target:api, :feature:target:impl

Implementation package: com.eli.ballisticspec.ui.target. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Coordinate and state contract

Calibration, aim point and target impacts use normalized image coordinates where
defined by their models. Convert explicitly between bitmap/image space and displayed
Canvas pixels. Perspective crop quads cross a different boundary using displayed
coordinates; do not assume every point-shaped crop value is already normalized.
Preserve aspect-fit offsets, scale and pan in hit testing and drawing.

TargetDomainStateHolder owns groups/image state under the ViewModel; the singleton
active repository holds calibration. Only a transient UI subset uses SavedStateHandle.
Do not promise complete process-death restoration or reset on saving a summary.

## Photo and crop behavior

Camera temp files are created directly in cache and exposed by the FileProvider
cache_images alias. Google ML Kit scanner components require Google Play services
and a first-use download; prepare online or use camera/gallery/manual-crop workflows.
System PhotoPicker UI varies by device/version: inspect current controls and bounds.

Corner editing checks convexity using consistent nonzero cross-product signs and
accepts either winding. The crop transition does not provide the formerly promised
ordered/minimum-area/singular-transform guard. PerspectiveWarpUtil currently ignores
setPolyToPoly's boolean result. Do not advertise degenerate-input rejection as complete.

## Editing and automation

Preserve distinct calibration, aim and impact modes and existing dirty-state behavior.
Use current runtime semantics for actions. Keep physical coordinates independent of
RTL. Query bounds before tapping; for concentric impacts a tap may select an existing
handle. Prefer a fixture for overlapping impacts, or derive an offset from the actual
hit radius and zoom. A fixed 77px or device-specific PhotoPicker coordinate is not a
portable instruction or product spacing requirement.

## Open requirements and references

APP-01/APP-08 in [implementation status](../../../docs/architecture/implementation-status.md)
track lifetime and crop validation. Define minimum-area units, ordering and failure UX
before implementing new guards; test tiny, collinear, crossing and reordered quads.

- [Coordinates rationale](references/adr-005-rationale.md)
- [Quad editing](../../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt)
- [Warp implementation](../../../core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt)
