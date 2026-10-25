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

Model/domain calculations share scoring with the UI and timer. Raw points are
floored at zero; nonpositive stage time returns zero. The prior proposed
0.001-second cutoff is not implemented. UI time formatting is separate from
domain scoring. Tactical calculations guard zero divisions according to their
use cases. The [scoring decision](../architecture/ADR-009-hit-factor.md) records
the calculator boundary.

Score arithmetic uses Long intermediates before flooring the net result; the
existing public Int totals cap at `Int.MAX_VALUE` when a mathematical total
exceeds that representation. Hit factor, accuracy and point percentages use
the uncapped totals. The cap is a software display limit, not a scoring rule.

The calculator supports Major/Minor choices and selected penalties. It does not
adjudicate a complete match or model every target-specific round constraint.
Rule-dependent extensions need an explicit governing rule version and stage or
division scope.

[Shot Timer](shot-timer.md) can send unsaved time/count values with a null ID;
history may supply a session ID. `HitFactorViewModel.initialize` uses the supplied
values and does not load by ID. A finite positive incoming time is clamped to
the UI's 0.01–999.99 second range before two-decimal rounding; invalid or
nonpositive incoming time uses the existing 5.00-second default without an
initial timer value. Nonfinite direct time actions do not change score state;
a nonfinite typed draft can remain visible without changing scored seconds.
This UI range does not adjudicate official recorded match time. APP-11 in the
[requirements register](../architecture/implementation-status.md) covers the
saved-ID/transient-payload decision and near-zero time policy. UI automation
must use rendered content descriptions, not conceptual resource IDs.

The former full feature plan is preserved in Git at revision `7290a9d` under
.agents/skills/hit-factor/references/original-feature-plan.md; that working-tree
file has been removed. Its package names, tests, line anchors, and proposed steps
are obsolete;
this concept and current source govern present behavior.


## Independent share arithmetic and handoff limits, 2026-10-13

The [completed source registration](../audits/math/report.md#timer-and-scoring-completed-source-review-registration-2026-10-13) concretely corroborates the existing H01/U19 display/clipboard limitation. Actual generateHitFactorShareText independently repeats Int category/penalty products while the repaired model uses Long. A reachable count429496730 at2s yields mathematical A points2147483650 and uncapped HF1073741825.0, but share A*5 wraps-2147483646 by source. Separate Major/Minor categories and penalties have their own pinned thresholds; this is an existing OPEN presentation limit, not a new case or executed failure.

The [full lead/regression specification](../audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) requires actual share output for threshold-1/threshold in both power factors against independent Long references or an explicitly declared cap, including penalty signs. No share regression/runtime/device test ran. Protected Long arithmetic/saturated counters and bounded time guards remain. First-initialize Ready returns retain prior values under a reused ViewModel; APP-11/16 ID/re-entry ownership, H02 direct-domain nonfinite/near-zero policy and complete match-rule applicability remain separate OPEN. Source routing is not scientific/release approval.


## Final nondevice integration checkpoint, 2026-10-19

The [corrected H04 result supplement](../audits/math/reference/h04-fresh-owner-restore-v1/result-supplement-corrected.md)
records two named desktop PASS after Parcel/Bundle roundtrip and destruction of
the old Activity/store, followed by fresh controlled owners. Passive initial
assertions recover the original B/null-ID payload and default scoring state;
history subsequently opens original A without discarded edits. The original
preparation report and raw result typo remain frozen. This extends software
restoration evidence only: actual OS process death, external delivery, full app
DI and a general per-entry lifetime policy remain unproven. APP-11/APP-16 remain
qualified; no nonce/eviction feature was introduced.
