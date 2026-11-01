---
name: sniper-mode
description: Use when changing the Sniper Mode HUD, solver interfaces, reticle presentation, environmental inputs, WEZ, truing, or sector/stage match workflows.
---

# sniper-mode

Modules: :feature:sniper:api, :feature:sniper:impl, :core:domain
Implementation package: com.eli.ballisticspec.feature.sniper. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/sniper-mode.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

Read [Match Management](../../../docs/features/match-management.md) for sector/stage,
DOPE-card, target-entry and import/export work; inspect the incomplete HUD handoff
before changing payloads.

## Action constraints

Keep solver units explicit and reticle physical under RTL. Follow current dialog return routes and platform lifecycle.

- Keep the explicit `android.permission.INTERNET` declaration in the app manifest for online weather; the adapter must not depend on a transitive library permission.

## Verification

Review APP-07; use deterministic seeds for repeatability and benchmark provenance for any accuracy claim.

Optional supplements when installed (local OKF contracts take precedence): compose-canvas-gestures, compose-performance, android-viewmodel-state-manager.
