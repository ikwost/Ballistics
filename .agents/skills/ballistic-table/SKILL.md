---
name: ballistic-table
description: Use when changing the Ballistic Trajectory Table, exterior trajectory calculations, ammo presets, or local table unit overrides.
---

# ballistic-table

Modules: :feature:ballistics:api, :feature:ballistics:impl, :core:domain
Implementation package: com.eli.ballisticspec.ui.ballistics. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/ballistic-table.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Keep table overrides local and normalize velocity by declared unit. Read parameter validation before changing bounds; do not imply a sniper-solver contract.

## Verification

Review APP-06; numerical changes require pinned benchmark inputs, units, and tolerances with math-auditor review.

Optional supplements when installed (local OKF contracts take precedence): compose-performance, android-viewmodel-state-manager.
