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

The calculator supports Major/Minor choices and selected penalties. It does not
adjudicate a complete match or model every target-specific round constraint.
Rule-dependent extensions need an explicit governing rule version and stage or
division scope.

[Shot Timer](shot-timer.md) can send unsaved time/count values with a null ID;
history may supply a session ID. `HitFactorViewModel.initialize` uses the supplied
values and does not load by ID. APP-11 in the
[requirements register](../architecture/implementation-status.md) covers the
saved-ID/transient-payload decision and near-zero time threshold. UI automation
must use rendered content descriptions, not conceptual resource IDs.

The former full feature plan is preserved in Git at revision `7290a9d` under
.agents/skills/hit-factor/references/original-feature-plan.md; that working-tree
file has been removed. Its package names, tests, line anchors, and proposed steps
are obsolete;
this concept and current source govern present behavior.
