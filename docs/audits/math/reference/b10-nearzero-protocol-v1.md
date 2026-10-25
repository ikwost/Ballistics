---
type: Reference
title: B10 near-zero frozen reference protocol
description: Freezes the two independent level-fire references and future engineering bounds before output generation.
tags: [ballistics, reference, near-zero]
sources:
  - resource: b10-nearzero-protocol-v1.json
  - resource: point_mass_fixture.json
  - resource: ../../../agent-workflows.md
status: draft
---

# B10 near-zero frozen reference protocol

The [machine-readable protocol](b10-nearzero-protocol-v1.json) freezes all inputs,
solver settings, event requirements, absolute convergence limits and future app
bounds before either reference output. NORMAL and STRICT solve their bore angles
independently. Any violation blocks the mathematical patch without retuning.

The independent generator uses the published JBM G1 Mach/Cd table, four-state
DOP853 integration and Brent zeroing. It imports neither app code nor historical
generators. Existing primary-source provenance is retained in the pinned packets.
This measures numerical model conformance for two fixtures, not empirical firing
accuracy. Future app bounds are fixture-specific engineering tolerances.

This preparation phase extracts only the existing endpoint-returning condition
into an internal primitive seam. Its previousX input is intentionally unused.
No interpolation, tolerance, integration or public-model change is made here.
Actual behavioral RED tests and the numerical patch require a later fresh review.
