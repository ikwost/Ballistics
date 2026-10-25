---
name: shot-timer
description: Use when changing acoustic shot detection, recording lifecycle, split timing, drills, or timer history.
---

# shot-timer

Modules: :feature:shottimer:api, :feature:shottimer:impl
Implementation package: com.eli.ballisticspec.shottimer. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/shot-timer.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Preserve recording/service cleanup, monotonic timing, audio-format fallback, and timer-to-scoring payload.

## Verification

Review APP-10/APP-11; test permission combinations, recording lifecycle, and unavailable formats. Report device evidence separately.

Optional supplements when installed (local OKF contracts take precedence): android-architecture, compose-performance, android-viewmodel-state-manager.
