---
name: hit-factor
description: Use when changing Hit Factor calculation, Major/Minor scoring, tactical insights, or transfer from timer/history.
---

# hit-factor

Modules: :feature:hitfactor:api, :feature:hitfactor:impl, :core:model, :core:domain
Implementation package: com.eli.ballisticspec.feature.hitfactor. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/hit-factor.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Keep scoring in model/domain and guard tactical divisions. Use rendered accessibility descriptions, not conceptual identifiers.

## Verification

Review APP-11; test score time boundaries and both unsaved and history handoffs.

Optional supplements when installed (local OKF contracts take precedence): android-viewmodel-state-manager, compose-performance.
