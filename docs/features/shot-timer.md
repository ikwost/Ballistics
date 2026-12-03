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
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerServiceDependencies.kt
  - id: audio-capture-manager
    resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - id: shot-detector
    resource: ../../feature/shottimer/domain/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt
  - id: shot-timer-config
    resource: ../../feature/shottimer/domain/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/domain/ShotTimerConfig.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/DrillTimingDialog.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/state/ShotTimerConfigManager.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/state/ShotTimerServiceCoordinator.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/ShotTimerUseCases.kt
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

- **Capture & service lifecycle (`2026-11-26`):** Recording uses `Float` PCM with a 16-bit fallback inside the foreground service ([ADR-008](../architecture/ADR-008-shot-timer-dsp.md)); there is no in-process audio-capture fallback if foreground-service start fails.[^audio-capture-manager] `ShotTimerService` resolves `snackbarManager`, `shotTimerRepository`, and `calculateShotSplits` via test override providers first, and otherwise via `ShotTimerServiceDependenciesProvider` on `application`. It runs `START_NOT_STICKY`, calls `stopSelf()` on stage stop/reset and `onTaskRemoved()` when idle, warms up/releases `BuzzerPlayer` on `serviceScope`, acquires `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE` during active stages, routes `BuzzerPlayer` to `TYPE_BUILTIN_SPEAKER` (API 28+) with output-latency-compensated `startBeepNanoTime` and non-blocking `AlarmVolumeWarning`/`SpeakerRoutingFallback` snackbars, holds a non-reference-counted 30-min WakeLock lease, and throttles notification updates at `350 ms`. `TimerState.Interrupted` is removed: mid-stage capture failures or OS audio silence (`AudioRecordingCallback.isClientSilenced`) stop via `stopTimerStage()`, preserving recorded shots/draft and showing localized feedback. Start and Sensitivity share a route-local permission flow that rechecks microphone access independently of notification results (notification denial never blocks mic; Sensitivity skips notification prompts; returning from system Settings refreshes access without auto-starting; see `APP-10` in [implementation status](../architecture/implementation-status.md)). Pending starts wait for foreground-service binding and recheck mic/visibility.[^shot-timer-vm]
- **Manual drill timing, recomposition isolation & persistence (`2026-11-26`):** Every `DrillPreset` exposes manual `parTimeMillis` (goal beep) and manual auto-stop `stageTimeLimitMillis` via the unified `DrillTimingDialog` (Built-in vs. Custom), keeping par overtime rules (`300 ms` grace / `301 ms` overtime) separated from the hard stage cap and displaying an inline conflict warning with 1-tap `Set Limit to Par + 1.0s` fix when `stageTimeLimitMillis <= parTimeMillis + 300 ms`; `STEEL_CHALLENGE` removes its forced 5-shot cutoff (`targetShots = null`) and defaults `defaultStageTimeLimitMs = 30_000L` ms. `ShotTimerViewModel` isolates 25 Hz elapsed ticks in `elapsedMillisFlow` while `structuralServiceStateFlow` normalizes `Recording.elapsedMillis = 0L`; `ShotTimerServiceCoordinator` preserves restored Room drafts across fresh service `Idle` bind/rotation; `TimerState.Stopped` snapshots immutable stage metadata (`parTimeMillis`, `stageTimeLimitMillis`, `drillPreset`, `operatingMode`, `rangeEnvironment`, `sensitivityThreshold`, `echoLockoutMs`); `ObserveLatestShotTimerDraftUseCase` filters empty drafts; Room schema `14` (`MIGRATION_13_14` in [data lifetime](../architecture/data-layer.md)) persists `stageTimeLimitMillis`.
- **Scoring handoff, setup bar & history:** Unsaved results open [Hit Factor](hit-factor.md) with elapsed time, shot count, and `sessionId = null`; saved history may supply an ID (`APP-11`, [UI navigation](../architecture/ui-navigation.md)). History and share localization preserves stored aggregates and precision, while saved-profile mass follows `grains`/`grams` settings ([data lifetime](../architecture/data-layer.md)). The horizontal setup bar displays an RTL-aware directional overflow chevron when chips overflow and wraps rifle/caliber (`body-medium`, see [design system](../architecture/design-system.md)). Saved history cards persist localized View Details/Hide expansion by session ID.
- **Stopped results review (`2026-10-29`):** Collapses the stopped summary to total time, shot count, and par status with Material3 exit-until-collapsed scrolling (using two panes in wide landscape, or starting compact when expanded summary leaves `< 48 dp` review viewport or single-pane landscape height is `< 480 dp`, placing cadence/shots before supplemental metrics when pinned). Shared split headings and rows switch from aligned columns to inline localized label/value pairs below `280 dp` row width or above `1.3` font scale. Live ADB display inspection on `emulator-5554` accepted the collapsed sticky summary, fixed controls, final-row reachability, compact RTL/200% text layout, and live stopped screen (physical rotation, system locale switching, TalkBack, acoustic timing, and persistence remain outside that visual check).

## Bounded checkpoints and open caveats

- **Service draft split aggregation (`A07`, `2026-10-06`):** Uses the live split calculator for stopped stage drafts (first-shot draw time is not an intershot split: a 1-shot draft has `0` average/best/worst splits, and a 0-shot stop retains elapsed time without saving a draft).
- **Configuration, echo lockout & decimal par (`A08`, `2026-10-06`, `2026-10-12`, `2026-11-26` & `2026-12-03`):** `ShotTimerConfig` and `DrillTimingMode` in `:feature:shottimer:domain` (`commonMain`) own the pure config/timing validation, rifle preset mapping (`CaliberPreset.canonicalDisplayName`), grace-period conflict checks, and normalization rules delegated by `ShotTimerConfigManager` (Android `SavedStateHandle`/`StateFlow` shell). It ignores nonfinite sensitivity; normalizes `parTimeMs <= 0L` and `stageTimeLimitMs <= 0L` to `null` (disabled) consistently across `ShotTimerConfig`, `ShotTimerConfigManager`, `ShotTimerService`, and `ACTION_START_STAGE` intent parsing (rejecting negative `< 0L` intent extras without mutating state); coerces negative JSON lockout to `100 ms`; uses `Long` lockout sample counts with dry-fire half-window, `300 ms` grace / `301 ms` overtime, `> 180 s` inactivity, and exact millisecond par/limit editing in `[1, Long.MAX_VALUE]` ms (`1501 -> 1.501`, `Long.MAX_VALUE -> 9223372036854775.807 s` with `[0.001, BigDecimal.valueOf(Long.MAX_VALUE, 3)]` s precheck before `movePointRight(3)` scaling).
- **Source reconciliation & delivered PCM continuity (`A04`/`A06`, `2026-10-13` & `2026-10-20`):** Wrapped deadline subtraction uses modular arithmetic while RMS display vs CFAR/TKEO detector classification remains distinct. Delivered PCM continuity supplies capture epoch identity and delivered-frame positions to reset narrow DSP signal history on gaps, overlaps, rate changes, and restarts while preserving echo suppression and calibration.[^shot-detector] Real OS permission combinations, FGS/screen-off lifetime, and hardware fault injection remain unverified on device (`APP-10`).

[^audio-capture-manager]: [AudioCaptureManager](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt).
[^shot-timer-vm]: [ShotTimerViewModel](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt).
[^shot-detector]: [ShotDetector](../../feature/shottimer/domain/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt).
