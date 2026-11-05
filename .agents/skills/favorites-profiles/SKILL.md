---
name: favorites-profiles
description: Use when changing saved firearm/ammunition profiles, Favorites forms, active-profile selection, or saved-session integration.
---

# favorites-profiles

- **Modules & Package:** `:feature:favorites:api`, `:feature:favorites:impl` (`com.eli.ballisticspec.ui.favorites`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/favorites-profiles.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Action Constraints:** Route saves and selection through current domain use cases; preserve dirty-form confirmation, stored field units, and `Locale.US` numeric parsing.
- **Verification:** Review `APP-02`/`APP-03`/`APP-09`; test concurrent title writes, direct domain calls, and profile selection failures.
- **Optional Supplements:** `android-viewmodel-state-manager`, `android-data-layer` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
