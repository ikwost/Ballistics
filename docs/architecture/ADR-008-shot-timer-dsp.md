---
type: Architecture Decision
title: 'ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline'
description: Isolates microphone capture and live/dry-fire acoustic DSP from UI state behind foreground-service permission and lifecycle controls.
tags: [architecture, decision]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - id: audio-pcm-fallback
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - resource: ../../feature/shottimer/domain/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt
status: stable
---

# ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 and hardened on 2026-11-26 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Separate acoustic acquisition/detection from UI state and support distinct live/dry detection paths.
- **Tradeoffs & Boundaries:** A dedicated single-thread `AudioRecord` path (probing `UNPROCESSED -> VOICE_RECOGNITION -> MIC -> DEFAULT` with `AudioEffect` AGC/NS/AEC suppression on fallbacks, Float PCM with 16-bit fallback, `AudioRecordingCallback.isClientSilenced` interruption reporting, and BT SCO/BLE exclusion without blocking wired/USB mics) pairs with `ShotDetector` (sample-rate-invariant IIR/lookback, split amplitude/TKEO ambient floors, sustained `DECAYING` envelope settling, and blanking-period floor freeze) and `BuzzerPlayer` (`TYPE_BUILTIN_SPEAKER` routing, `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE` during active stages, and output-latency-compensated `startBeepNanoTime`) to isolate capture timing, detection, and UI updates at the cost of service/permission lifecycle complexity and device variability.[^audio-pcm-fallback] Real device permission combinations, manual-only fallback, empirical noise/timing accuracy, and hardware fault injection remain `APP-10` (hardware/timestamp hints do not prove physical sub-millisecond accuracy). Broader replacement requires a new proposed ADR.
- **Contracts:** [OKF contract](../features/shot-timer.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "ShotDetectorTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "ShotTimerViewModelTest" -q`.

[^audio-pcm-fallback]: [AudioCaptureManager.kt](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt).
