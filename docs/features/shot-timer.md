---
type: Feature Contract
title: Shot timer
description: Describes acoustic capture, timer lifecycle, permissions, and scoring handoff.
tags: [timer, audio, recording]
sources:
  - resource: ../../feature/shottimer/api/src/main/java/com/eli/ballisticspec/feature/shottimer/api/ShotTimerRoute.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - id: shot-timer-vm
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt
  - id: shot-timer-service
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt
  - id: audio-capture-manager
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - id: shot-detector
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ShotTimerUseCases.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerStoppedReview.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerActiveContent.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotSplitTable.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerSetupBar.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerRifleCard.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryCards.kt
status: stable
---

# Shot timer

## Audio capture, permissions, and UI contracts

- **Capture & service lifecycle:** Recording uses `Float` PCM with a 16-bit fallback inside the foreground service ([ADR-008](../architecture/ADR-008-shot-timer-dsp.md)); there is no in-process audio-capture fallback if foreground-service start fails.[^audio-capture-manager] Start and Sensitivity share a route-local permission flow that rechecks microphone access independently of notification results (notification denial never blocks mic; Sensitivity skips notification prompts; returning from system Settings refreshes access without auto-starting; see `APP-10` in [implementation status](../architecture/implementation-status.md) and [permission repair report](../reports/shot-timer-permission-plan.md)). Pending starts wait for foreground-service binding and recheck mic/visibility; the [capture-error repair](../reports/shot-timer-capture-error-repair.md) cleans up owned async startup/read failures with consumable localized feedback while active recording continues across Home and unbinding ([MVI architecture](../architecture/mvi-architecture.md)).[^shot-timer-vm]
- **Scoring handoff, setup bar & history:** Unsaved results open [Hit Factor](hit-factor.md) with elapsed time, shot count, and `sessionId = null`; saved history may supply an ID (`APP-11`, [UI navigation](../architecture/ui-navigation.md)). [History and share localization](../reports/shot-timer-history-localization.md) preserves stored aggregates and precision, while [saved-profile mass](../reports/remaining-unit-readouts.md) follows `grains`/`grams` settings ([data lifetime](../architecture/data-layer.md)). The horizontal setup bar displays an RTL-aware directional overflow chevron when chips overflow and wraps rifle/caliber (`body-medium`, see [design system](../architecture/design-system.md)). Saved history cards persist localized View Details/Hide expansion by session ID.
- **Stopped results review (`2026-10-29`):** Collapses the stopped summary to total time, shot count, and par status with Material3 exit-until-collapsed scrolling (using two panes in wide landscape, or starting compact when expanded summary leaves `< 48 dp` review viewport or single-pane landscape height is `< 480 dp`, placing cadence/shots before supplemental metrics when pinned). Shared split headings and rows switch from aligned columns to inline localized label/value pairs below `280 dp` row width or above `1.3` font scale. Live ADB display inspection on `emulator-5554` accepted the collapsed sticky summary, fixed controls, final-row reachability, compact RTL/200% text layout, and live stopped screen (physical rotation, system locale switching, TalkBack, acoustic timing, and persistence remain outside that visual check).

## Bounded checkpoints and open caveats

- **Service draft split aggregation (`A07`, `2026-10-06`):** Uses the live split calculator for stopped stage drafts (first-shot draw time is not an intershot split: a 1-shot draft has `0` average/best/worst splits, and a 0-shot stop retains elapsed time without saving a draft; [A07 checkpoint](../audits/math/report.md#a07-service-draft-split-aggregation-checkpoint-2026-10-06)).
- **Configuration, echo lockout & decimal par (`A08`, `2026-10-06` & `2026-10-12`):** Ignores nonfinite sensitivity and negative lockout/par (`-lockout` -> `100 ms` in restored JSON, `-par` -> no par, `Long` lockout sample counts with dry-fire half-window, `300 ms` grace / `301 ms` overtime, `> 180 s` inactivity, and exact millisecond par editing in `[1, Long.MAX_VALUE]` ms where `1501 -> 1.501` and `Long.MAX_VALUE -> 9223372036854775.807 s` with `[0.001, BigDecimal.valueOf(Long.MAX_VALUE, 3)]` s precheck before `movePointRight(3)` scaling; see [A08 checkpoint](../audits/math/report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12)).
- **Source reconciliation & delivered PCM continuity (`A04`/`A06`, `2026-10-13` & `2026-10-20`):** Wrapped deadline subtraction uses modular arithmetic while RMS display vs CFAR/TKEO detector classification remains distinct ([timer/scoring review](../audits/math/report.md#timer-and-scoring-completed-source-review-registration-2026-10-13)). The [delivered PCM continuity repair](../reports/shot-detector-continuity-repair.md) supplies capture epoch identity and delivered-frame positions to reset narrow DSP signal history on gaps, overlaps, rate changes, and restarts while preserving echo suppression and calibration.[^shot-detector] Real OS permission combinations, FGS/screen-off lifetime, and hardware fault injection remain unverified on device (`APP-10`).

[^audio-capture-manager]: [AudioCaptureManager](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt).
[^shot-timer-vm]: [ShotTimerViewModel](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt).
[^shot-detector]: [ShotDetector](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt).
