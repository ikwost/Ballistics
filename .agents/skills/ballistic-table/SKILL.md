---
name: ballistic-table
description: Use when changing the Ballistic Trajectory Table, exterior trajectory calculations, ammo presets, or local table unit overrides.
---

# ballistic-table

- **Modules & Package:** `:feature:ballistics:api`, `:feature:ballistics:impl`, `:core:domain` (`com.eli.ballisticspec.ui.ballistics`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/ballistic-table.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Action Constraints:** Keep table overrides local; normalize velocity by declared unit; read parameter validation before changing bounds; do not imply a sniper-solver contract.
- **Verification:** Review `APP-06`; numerical changes require pinned benchmark inputs, units, and tolerances with `ballistics-math-auditor` review.
- **Optional Supplements:** `compose-performance`, `android-viewmodel-state-manager` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
