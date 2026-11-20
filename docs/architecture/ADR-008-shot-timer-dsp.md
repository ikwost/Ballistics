---
type: Architecture Decision
title: 'ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline'
description: Isolates microphone capture and live/dry-fire acoustic DSP from UI state behind foreground-service permission and lifecycle controls.
tags: [architecture, decision]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - id: audio-pcm-fallback
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt
status: stable
---

# ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Separate acoustic acquisition/detection from UI state and support distinct live/dry detection paths.
- **Tradeoffs & Boundaries:** A dedicated recording/DSP path (Float PCM with 16-bit fallback) isolates capture timing, detection, and UI updates across live and dry-fire signal profiles at the cost of service/permission lifecycle complexity and device variability.[^audio-pcm-fallback] Per the `2026-11-20` annotation (`APP-10`), microphone permission is evaluated independently of notification results with localized startup/interruption error recovery (without an in-process capture fallback when foreground service startup fails), while device permission combinations, manual-only fallback, audio-focus policy, and empirical noise/timing accuracy remain `APP-10` (hardware/timestamp hints do not prove sub-millisecond accuracy). Broader replacement requires a new proposed ADR.
- **Contracts:** [OKF contract](../features/shot-timer.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "ShotDetectorTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "ShotTimerViewModelTest" -q`.

[^audio-pcm-fallback]: [AudioCaptureManager.kt](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt).
