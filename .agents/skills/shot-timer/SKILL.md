---
name: shot-timer
description: Use when changing acoustic shot detection, recording lifecycle, split timing, drills, or timer history.
---

# shot-timer

- **Modules & Package:** `:feature:shottimer:api`, `:feature:shottimer:domain` (`com.eli.ballisticspec.shottimer.audio`, `com.eli.ballisticspec.shottimer.domain`), `:feature:shottimer:impl` (`com.eli.ballisticspec.shottimer`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/shot-timer.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Entry Points:** Domain `feature/shottimer/domain/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/` (`audio/ShotDetector.kt`, `domain/ShotTimerConfig.kt`); UI `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/` (`ShotTimerScreen.kt`, `ShotTimerViewModel.kt`, `history/ShotTimerHistoryScreen.kt`, `history/ShotTimerHistoryViewModel.kt`); previews `feature/shottimer/impl/src/debug/java/com/eli/ballisticspec/shottimer/ui/` (`preview/`); model `core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/ShotTimerModels.kt`; tests `feature/shottimer/domain/src/commonTest/`, `feature/shottimer/impl/src/test/` (`.service`, `.audio`, `.ui`), `app/androidApp/src/test/.../ui/shottimer/`, `app/androidApp/src/test/.../shottimer/service/`, `app/androidApp/src/androidTest/.../ui/shottimer/`.
- **Action Constraints:** Preserve recording/service cleanup, monotonic timing, audio-format fallback, and timer-to-scoring payload handoff.
- **Verification:** Review `APP-10`/`APP-11`; test permission combinations, recording lifecycle, service dependency lookup (`ShotTimerServiceMetroDependenciesTest`, `ShotTimerServiceLifecycleAndFocusTest`), and unavailable audio formats; report device evidence separately. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale).
- **Optional Supplements:** `android-architecture`, `jetpack-compose-performance`, `android-viewmodel-state-manager` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
