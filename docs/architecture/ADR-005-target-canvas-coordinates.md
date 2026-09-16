---
type: Architecture Decision
title: 'ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline'
description: Records the ADR-005 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../.agents/skills/target-analysis/SKILL.md
status: stable
---

# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

## Status

Accepted (2026-08-27). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Represent calibration/impact positions in image space and explicitly transform to displayed coordinates for rendering and gestures.

## Consequences and alternatives

This reduces device-pixel coupling at the cost of transform complexity. Perspective crop values have a distinct coordinate boundary, and complete crop validation remains APP-08.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current specification and rationale

- [Feature contract](../../.agents/skills/target-analysis/SKILL.md)
- [Rationale](../../.agents/skills/target-analysis/references/adr-005-rationale.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "TargetImageCoordinateUtilTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "PerspectiveWarpUtilTest" -q`
