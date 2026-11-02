---
type: Feature Contract
title: Hit Factor scoring
description: Describes the shipped practical scoring calculator and timer handoff.
tags: [scoring, timer, hit-factor]
sources:
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt
  - resource: ../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt
status: stable
---

# Hit Factor scoring

- **Scoring math & bounds:** Domain/model scoring is shared across the UI and timer ([ADR-009](../architecture/ADR-009-hit-factor.md)). Raw points floor at `0`, nonpositive stage time returns `0` (the proposed `0.001 s` cutoff is not implemented), UI time formatting is separate from domain scoring, and tactical calculations guard zero divisions per their use cases. Score arithmetic uses `Long` intermediates before flooring; public `Int` totals cap at `Int.MAX_VALUE` as a display limit while hit factor, accuracy, and point percentages use uncapped totals. Supports Major/Minor power factors and selected penalties without adjudicating a complete match or modeling target-specific round constraints; rule-dependent extensions require an explicit governing rule version and stage or division scope.
- **Timer & history handoff:** [Shot Timer](shot-timer.md) passes unsaved time/shot count with `sessionId = null`; history may pass an ID, but `HitFactorViewModel.initialize` consumes the route payload without loading by ID (`APP-11` / `APP-16` in [implementation status](../architecture/implementation-status.md)). Finite positive incoming time clamps to `0.01–999.99 s` before two-decimal rounding; invalid or nonpositive incoming time defaults to `5.00 s` without an initial timer value. Nonfinite direct time edits leave scored state unchanged while keeping the typed draft visible. UI automation must target rendered content descriptions rather than conceptual resource IDs. The obsolete plan at revision `7290a9d` (.agents/skills/hit-factor/references/original-feature-plan.md) was removed from the working tree.
- **Share arithmetic & handoff checkpoints (`2026-10-13` & `2026-10-19`):**
  - **Share text `Int` wrap (`H01`/`U19`, `2026-10-13`):** The [completed source registration](../audits/math/report.md#timer-and-scoring-completed-source-review-registration-2026-10-13) and [open source leads](../audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) document that `generateHitFactorShareText` repeats `Int` category/penalty products (`429496730` A-hits at `2 s` yields `Long` points `2147483650` and HF `1073741825.0`, while share `A*5` wraps to `-2147483646`); `H02` direct-domain nonfinite/near-zero policy and reuse of an initialized ViewModel remain open.
  - **Fresh-owner restoration (`H04`, `2026-10-19`):** The [corrected H04 result supplement](../audits/math/reference/h04-fresh-owner-restore-v1/result-supplement-corrected.md) records `2/2` desktop PASS after Parcel/Bundle round-trip and old Activity/store destruction (recovering original B/null-ID payload and default scoring state, then opening history A without discarded edits; OS process death and per-entry nonce/eviction remain unproven).
