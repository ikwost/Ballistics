---
name: ballistic-table
description: Use when changing the Ballistic Trajectory Table, exterior trajectory calculations, ammo presets, or local table unit overrides.
---

# ballistic-table

- **Modules & Package:** `:feature:ballistics:api`, `:feature:ballistics:impl`, `:core:domain` (`com.eli.ballisticspec.ui.ballistics`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/ballistic-table.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Entry Points:** UI `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/` (`BallisticTableScreen.kt`, `BallisticTableViewModel.kt`, `BallisticTableExporter.kt`); previews `feature/ballistics/impl/src/debug/java/com/eli/ballisticspec/ui/ballistics/preview/`; models `core/model/src/main/java/com/eli/ballisticspec/core/model/` (`BallisticTrajectoryModels.kt`, `BallisticsModels.kt`); tests `feature/ballistics/impl/src/test/`, `app/src/test/.../ui/ballistics/`, `app/src/androidTest/.../ui/ballistics/`.
- **Action Constraints:** Keep table overrides local; normalize velocity by declared unit; read parameter validation before changing bounds; do not imply a sniper-solver contract.
- **Verification:** Review `APP-06`; numerical changes require pinned benchmark inputs, units, and tolerances with `ballistics-math-auditor` review. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale) and keep transient sensor/trigger button state stable across recompositions.
- **Optional Supplements:** `compose-performance`, `android-viewmodel-state-manager` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
