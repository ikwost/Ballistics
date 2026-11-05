---
name: shot-timer
description: Use when changing acoustic shot detection, recording lifecycle, split timing, drills, or timer history.
---

# shot-timer

- **Modules & Package:** `:feature:shottimer:api`, `:feature:shottimer:impl` (`com.eli.ballisticspec.shottimer`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/shot-timer.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Action Constraints:** Preserve recording/service cleanup, monotonic timing, audio-format fallback, and timer-to-scoring payload handoff.
- **Verification:** Review `APP-10`/`APP-11`; test permission combinations, recording lifecycle, and unavailable audio formats; report device evidence separately.
- **Optional Supplements:** `android-architecture`, `compose-performance`, `android-viewmodel-state-manager` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
