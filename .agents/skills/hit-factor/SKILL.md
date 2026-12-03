---
name: hit-factor
description: Use when changing Hit Factor calculation, Major/Minor scoring, tactical insights, or transfer from timer/history.
---

# hit-factor

- **Modules & Package:** `:feature:hitfactor:api`, `:feature:hitfactor:impl`, `:feature:hitfactor:domain`, `:core:model`, `:core:domain` (`com.eli.ballisticspec.feature.hitfactor`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/hit-factor.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Entry Points:** UI `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/` (`HitFactorScreen.kt`, `HitFactorViewModel.kt`); previews `feature/hitfactor/impl/src/debug/java/com/eli/ballisticspec/feature/hitfactor/ui/preview/`; model `core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorModels.kt`; tests `feature/hitfactor/impl/src/test/`, `app/androidApp/src/test/.../ui/hitfactor/`.
- **Action Constraints:** Keep scoring in model/domain layers and guard tactical divisions; use rendered accessibility descriptions, not conceptual identifiers.
- **Recorded totals:** `feature/hitfactor/domain/src/commonMain/kotlin/com/eli/ballisticspec/core/model/HitFactorTotals.kt` owns portable totals and rates. Existing Android callers use `HitFactorScore`.
- **Verification:** Review `APP-11`; test score time boundaries and both unsaved and history handoffs. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale).
- **Optional Supplements:** `android-viewmodel-state-manager`, `jetpack-compose-performance` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
