---
type: Architecture Decision
title: 'ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline'
description: Records the ADR-008 architecture decision and its implementation context.
tags: [architecture, decision]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
status: stable
---

# ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline

## Status

Accepted (2026-08-27). Documentation reconciled with implementation on 2026-09-16.
The prior record is available in Git at 7290a9d. This clarification does not claim
that proposed migrations were implemented.

## Context and decision

Separate acoustic acquisition/detection from UI state and support distinct live/dry detection paths.

## Consequences and alternatives

This introduces permission/service lifecycle and device variability. Hardware hints do not establish measured accuracy. Microphone permission is evaluated independently of notification results with in-process capture fallback and localized startup/interruption error recovery, while device permission combinations, manual-only fallback and audio-focus policy remain APP-10.

A broader replacement requires a new proposed ADR with migration/compatibility costs
and acceptance evidence, rather than silently changing an accepted contract.

## Current contract

- [OKF contract](../features/shot-timer.md)
- [Open implementation requirements](implementation-status.md)

## Verification

These are targeted existing tests, not evidence that they were run during this edit.
Their assertions cover particular cases; the documentation gate checks file existence.

`& ./scripts/agent/run_test.ps1 -Class "ShotDetectorTest" -q`

`& ./scripts/agent/run_test.ps1 -Class "ShotTimerViewModelTest" -q`

## Rationale

Live and dry-fire detection have different signal characteristics. A dedicated
recording/DSP path separates capture timing, detection and UI updates. Device audio
processing, buffer delivery, timestamps and hardware hints vary; Float PCM has a
16-bit fallback. Timestamp precision is not measured detection accuracy.

This trades lifecycle and permission complexity for reusable capture/detection logic.
The current denial flow and notification-only edge case are documented in the
[current contract](../features/shot-timer.md). Strong claims about noise rejection, raw capture
availability or sub-millisecond accuracy require device/reference measurements.
