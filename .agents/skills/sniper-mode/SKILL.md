---
name: sniper-mode
description: Use when changing the Sniper Mode HUD, solver interfaces, reticle presentation, environmental inputs, WEZ, truing, or sector/stage match workflows.
---

# sniper-mode

- **Modules & Package:** `:feature:sniper:api`, `:feature:sniper:impl`, `:core:domain` (`com.eli.ballisticspec.feature.sniper`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/sniper-mode.md), [Match Management](../../../docs/features/match-management.md) (for sector/stage, DOPE-card, target-entry, import/export, and incomplete HUD handoff), and [agent workflow](../../../docs/agent-workflows.md) before editing.
- **Action Constraints:** Keep solver units explicit and reticle physical under RTL; follow current dialog return routes and platform lifecycle; keep explicit `android.permission.INTERNET` in the app manifest for online weather (never rely on transitive library permissions).
- **Verification:** Review `APP-07`; use deterministic seeds for repeatability and benchmark provenance for any accuracy claim.
- **Optional Supplements:** `compose-canvas-gestures`, `compose-performance`, `android-viewmodel-state-manager` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
