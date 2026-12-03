---
name: sniper-mode
description: Use when changing the Sniper Mode HUD, solver interfaces, reticle presentation, environmental inputs, WEZ, truing, or sector/stage match workflows.
---

# sniper-mode

- **Modules & Package:** `:feature:sniper:api`, `:feature:sniper:impl`, `:core:domain`, `:core:network` (Ktor `OpenMeteoWeatherDataSource`), `:core:hardware-ports` (`DeviceSensorRepository`, `BlePeripheralRepository`) (`com.eli.ballisticspec.feature.sniper`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/sniper-mode.md), [Match Management](../../../docs/features/match-management.md) (for sector/stage, DOPE-card, target-entry, import/export, and shipped Match -> Sniper HUD handoff), and [agent workflow](../../../docs/agent-workflows.md) before editing.
- **Entry Points:** Domain `core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/` (`geometry/WezEllipseGeometry.kt`, `sniper/DensityAltitudeResolution.kt`, `sniper/StageCountdownState.kt`, `match/MatchWindDraftState.kt`); UI `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/` (`SniperHudScreen.kt`, `SniperViewModel.kt`, `components/TacticalOpticContainer.kt`, `components/SniperHudLayouts.kt`, `match/MatchManagementScreen.kt`, `match/MatchManagementViewModel.kt`); previews `feature/sniper/impl/src/debug/java/com/eli/ballisticspec/feature/sniper/ui/preview/` & `match/preview/`; models `core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/` (`SniperModels.kt`, `WezModels.kt`, `SectorModels.kt`); tests `core/domain/src/commonTest/`, `feature/sniper/impl/src/test/`, `app/androidApp/src/test/.../ui/sniper/`, `app/androidApp/src/test/.../feature/sniper/ui/`, `app/androidApp/src/androidTest/.../ui/sniper/`.
- **Action Constraints:** Keep solver units explicit and reticle physical under RTL; follow current dialog return routes and platform lifecycle; keep explicit `android.permission.INTERNET` in the app manifest for online weather (never rely on transitive library permissions).
- **Verification:** Review `APP-07`; use deterministic seeds for repeatability and benchmark provenance for any accuracy claim. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale) and keep transient sensor/trigger button state stable across recompositions.
- **Optional Supplements:** `compose-canvas-gestures`, `jetpack-compose-performance`, `android-viewmodel-state-manager` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
