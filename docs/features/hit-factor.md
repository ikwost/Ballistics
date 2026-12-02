---
type: Feature Contract
title: Hit Factor scoring
description: Describes the shipped practical scoring calculator and timer handoff.
tags: [scoring, timer, hit-factor]
sources:
  - resource: ../../feature/hitfactor/api/src/main/java/com/eli/ballisticspec/feature/hitfactor/api/HitFactorRoute.kt
  - id: hitfactor-models
    resource: ../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorModels.kt
  - id: hitfactor-totals
    resource: ../../feature/hitfactor/domain/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorTotals.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/usecase/HitFactorUseCases.kt
  - id: hitfactor-vm
    resource: ../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt
  - id: hitfactor-share
    resource: ../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt
status: stable
---

# Hit Factor scoring

`:feature:hitfactor:domain` owns `HitFactorTotals`, which calculates totals and rates from recorded results and elapsed stage time. The Android `HitFactorScore` keeps the existing public and serialized model while delegating recorded-result calculations to the shared totals.[^hitfactor-totals]

- **Scoring math & bounds:** Domain/model scoring is shared across the UI and timer ([ADR-009](../architecture/ADR-009-hit-factor.md), [MVI architecture](../architecture/mvi-architecture.md)).[^hitfactor-models] Raw points floor at `0`, `HitFactorScore` enforces `stageTimeSeconds >= 0.01` (`0f` hit factor below `0.01 s` or on nonfinite/nonpositive time; UI time formatting is separate from domain scoring), and tactical calculations guard zero divisions per their use cases. Both `HitFactorScore` and `generateHitFactorShareText` use `Long` intermediates before flooring; public `Int` totals cap at `Int.MAX_VALUE` as a display limit while hit factor, accuracy, and point percentages use uncapped `Long`/`Double` totals.[^hitfactor-share] Supports Major/Minor power factors and selected penalties without adjudicating a complete match or modeling target-specific round constraints; rule-dependent extensions require an explicit governing rule version and stage or division scope.
- **Timer & history handoff:** [Shot Timer](shot-timer.md) passes unsaved time/shot count with `sessionId = null`; history may pass an ID, and `HitFactorViewModel.initialize` updates on distinct incoming route payloads while preserving same-payload idempotency without loading saved sessions by `sessionId` (`APP-11` / `APP-16` in [implementation status](../architecture/implementation-status.md); see [UI navigation](../architecture/ui-navigation.md)).[^hitfactor-vm] Finite positive incoming time clamps to `0.01–999.99 s` before two-decimal rounding; invalid or nonpositive incoming time defaults to `5.00 s` without an initial timer value. Nonfinite direct time edits leave scored state unchanged while keeping the typed draft visible (see [design system](../architecture/design-system.md)). UI automation targets rendered content descriptions rather than conceptual resource IDs.
- **Open `APP-11` & handoff checkpoints:** Saved-ID vs. transient-payload contracts, missing/deleted-session behavior, `H02` direct-domain nonfinite/near-zero policy, and ViewModel reuse semantics remain open in `APP-11` (`H01` scoring and `H04` time-boundary audits). Fresh-owner route restoration passed Parcel/Bundle round-trip tests (`B/null-ID` recovery and history `A` handoff without discarded edits), while OS process death and per-entry nonce/eviction remain unproven (`H04`).

[^hitfactor-models]: [HitFactorScore](../../core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorModels.kt).
[^hitfactor-totals]: [HitFactorTotals](../../feature/hitfactor/domain/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorTotals.kt).
[^hitfactor-vm]: [HitFactorViewModel](../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt).
[^hitfactor-share]: [generateHitFactorShareText](../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt).
