---
name: ui-navigation
description: Use when changing the app drawer, deep links, Navigation3 destinations/transitions, or back behavior.
---

# ui-navigation

Modules: :app, :core:navigation, :core:designsystem
Implementation package: com.eli.ballisticspec.ui.navigation. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/ui-navigation.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Keep app-owned Navigation3 assembly, canonical deep links, and transient timer-to-scoring handoff. Inspect current back/modal state.

## Verification

Review APP-11; run targeted route tests and obtain fresh device evidence for picker, deep-link delivery, or predictive-back claims.
