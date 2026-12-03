---
name: favorites-profiles
description: Use when changing saved firearm/ammunition profiles, Favorites forms, active-profile selection, or saved-session integration.
---

# favorites-profiles

- **Modules & Package:** `:feature:favorites:api`, `:feature:favorites:impl` (`com.eli.ballisticspec.ui.favorites`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/favorites-profiles.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Entry Points:** Domain `core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/favorites/ProfileFormCalculator.kt`; UI `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/` (`FavoritesScreen.kt`, `FavoritesViewModel.kt`, `AddProfileScreen.kt`, `AddEditProfileViewModel.kt`); previews `feature/favorites/impl/src/debug/java/com/eli/ballisticspec/ui/favorites/preview/`; models `core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/` (`ShootingProfile.kt`, `ProfileInput.kt`, `AdvancedProfileModels.kt`); tests `core/domain/src/commonTest/`, `feature/favorites/impl/src/test/`, `app/androidApp/src/test/.../ui/favorites/`, `app/androidApp/src/androidTest/.../ui/favorites/`.
- **Action Constraints:** Route saves and selection through current domain use cases; preserve dirty-form confirmation, stored field units, and `Locale.US` numeric parsing.
- **Verification:** Review `APP-02`/`APP-03`/`APP-09`; test concurrent title writes, direct domain calls, and profile selection failures. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale).
- **Optional Supplements:** `android-viewmodel-state-manager`, `android-data-layer` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
