---
name: favorites-profiles
description: Use when changing saved firearm/ammunition profiles, Favorites forms, active-profile selection, or saved-session integration.
---

# favorites-profiles

Modules: :feature:favorites:api, :feature:favorites:impl
Implementation package: com.eli.ballisticspec.ui.favorites. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/favorites-profiles.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Route saves and selection through current use cases; preserve dirty-form confirmation, stored field units, and Locale.US numeric parsing.

## Verification

Review APP-02/APP-03/APP-09; test concurrent title writes, direct domain calls, and profile selection failures.

Optional supplements when installed (local OKF contracts take precedence): android-viewmodel-state-manager, android-data-layer.
