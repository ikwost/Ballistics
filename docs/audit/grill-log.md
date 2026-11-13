---
type: Report
title: 'Stage 3 adversarial plan grill log'
description: Captures the three sequential adversarial review iterations applied to the remediation plan before execution.
tags: [audit, grill]
sources:
  - resource: ../../AGENTS.md
  - resource: remediation-plan.md
  - resource: DECISIONS.md
status: stable
---

# Adversarial Plan Grill Log (Stage 3)

## Grill Iteration 1 — Completeness, False Positives & Reflection/DI Safety
- **Scope:** Audited all Wave 1 dead-code candidates against Reflection (`Class.forName` in `BallisticSpecApplication`), `@Serializable` (`OpenMeteoWeatherResponse`, `UserSettings`), Room entities/DAOs, Compose `@Preview`, `AndroidManifest.xml`, and Koin DI (`AppModule`, `DataModule`, `DomainModule`, feature modules).
- **Critiques & Resolutions:**
  1. *False Positive (`DEC-001`):* `CalculateSightScaleFactorUseCase` (`W02`), `SniperBallisticsSolver.calculateDragAcceleration`/`solveBoreAngle` (`B20`), and `ReticleCanvasGeometry.targetSizePx` (`W21`) have no live UI callers, but are documented contracts in `implementation-status.md` with dedicated passing unit tests. Excluded from Wave 1 deletion.
  2. *False Positive:* `ShotTimerService.LocalBinder.getService()` is part of the standard Android bound-service contract and was retained.
  3. *False Positive (`DEC-002`):* `AndroidBlePeripheralDataSource.externalScope` is passed by named argument in `DataModule.kt` (`externalScope = get(named("ApplicationScope"))`). Kept the constructor parameter and removed only the unused backing property (`private val`).
  4. *R8 / Serialization Safety:* Confirmed `app/proguard-rules.pro` referenced moved package `com.eli.ballisticspec.data.remote.*` instead of `com.eli.ballisticspec.data.weather.*` for `@Serializable` Open-Meteo DTOs. Fixed in `W1-T1`.

## Grill Iteration 2 — Architectural Soundness & Regression Risk
- **Scope:** Challenged Wave 2, Wave 3, and Wave 4 refactors for subtle behavioral regressions, threading/dispatcher hazards, lifecycle leaks, and test breakage.
- **Critiques & Resolutions:**
  1. *Oversized Task Split:* Split Wave 1 tasks so every task touches at most 5 files (`W1-T1`: 4 files, `W1-T2`: 2 files, `W1-T3`: 4 files, `W1-T4`: 5 files).
  2. *Material 3 TabRow Regression Risk:* In `MatchManagementScreen.kt` (`W2-T1`), replacing `ScrollableTabRow` with `SecondaryScrollableTabRow` preserves `selectedTabIndex = safeIndex`, `edgePadding = 16.dp`, `containerColor = MaterialTheme.colorScheme.surfaceContainerLow`, and identical `Tab` children so `MatchManagementContentTest` semantics remain unchanged.
  3. *Target Canvas Gesture Timing:* In `TargetCanvasOverlay.kt` (`W1-T2`), restricted removal to unused `currentCalibration` and `bulletRadiusPixels` without altering loupe/gesture `LaunchedEffect` timing.

## Grill Iteration 3 — Execution Determinism & Quota Protection
- **Scope:** Verified deterministic Gradle verification commands, hydrogen-xhigh execution assignment, and quota protection.
- **Critiques & Resolutions:**
  1. Confirmed every task in Waves 1–5 specifies exact `Files Touched`, `Exact Change Specification`, `Worker Model: gemini-4-hydrogen (xhigh)`, and a deterministic Gradle/verification command.
  2. Marked `remediation-plan.md` as `STATUS: APPROVED_FOR_EXECUTION`.
  3. Executed clean failover from `gemini-4-argon (high)` (at 6% remaining quota) to `gemini-4-hydrogen (xhigh)` for uninterrupted Stage 4–5 completion.
