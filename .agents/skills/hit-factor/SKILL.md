---
name: hit-factor
description: Use when changing Hit Factor calculation, Major/Minor scoring, tactical insights, or transfer from timer/history.
---

# hit-factor

- **Modules & Package:** `:feature:hitfactor:api`, `:feature:hitfactor:impl`, `:core:model`, `:core:domain` (`com.eli.ballisticspec.feature.hitfactor`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/hit-factor.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Action Constraints:** Keep scoring in model/domain layers and guard tactical divisions; use rendered accessibility descriptions, not conceptual identifiers.
- **Verification:** Review `APP-11`; test score time boundaries and both unsaved and history handoffs.
- **Optional Supplements:** `android-viewmodel-state-manager`, `compose-performance` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
