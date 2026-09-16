---
name: hit-factor
description: Use when changing Hit Factor calculation, Major/Minor scoring, tactical insights, or transfer from timer/history.
---

# hit-factor

Modules: :feature:hitfactor:api, :feature:hitfactor:impl, :core:model, :core:domain

Implementation package: com.eli.ballisticspec.feature.hitfactor. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Implemented scoring and handoff

Keep score calculations in model/domain use cases. HitFactorScore floors raw points
at zero and returns zero for nonpositive stage time; it does not implement the
previously documented 0.001-second cutoff. The UI formats/rounds time separately.
Guard tactical divisions against zero according to their use-case contracts.

This is a calculator with Major/Minor choices and selected penalties, not a complete
match adjudicator. Target-specific round limits and full rulebook/division validation
are not modeled. Any rule-dependent extension must name its governing rule/version
and supported stage/division rather than claiming unspecified IPSC/USPSA compliance.

Timer navigation currently carries initialTimeSeconds, initialShotsCount and optional
sessionId. Unsaved timer results use a null ID. HitFactorViewModel.initialize consumes
the supplied values; an ID is retained without a load-by-ID step.

## UI and validation

Use actual content descriptions or exposed IDs from runtime inspection. Former
hf_btn_inc_alpha-style identifiers were conceptual, not installed resource keys.
The scoring-card increment control builds its description with
resource_ref: shot_timer_hf_inc_cd
and a label argument. Resolve the rendered description before automation.

## Open requirements and verification

APP-11 in [implementation status](../../../docs/architecture/implementation-status.md)
tracks saved-ID/transient-result policy and the near-zero cutoff decision. Test
unsaved and history entry, missing/deleted records if ID loading is added, direct
domain boundary times, nonnegative score and zero-safe tactical calculations.

## References

- [Scoring rationale](references/adr-009-rationale.md)
- [Historical feature plan](references/original-feature-plan.md) (historical only)
- [Score model](../../../core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt)
- [ViewModel](../../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt)
