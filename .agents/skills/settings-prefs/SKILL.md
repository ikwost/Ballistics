---
name: settings-prefs
description: Use when changing Settings, global physical unit preferences, appearance, language, or unit synchronization.
---

# settings-prefs

- **Modules & Package:** `:feature:settings:api`, `:feature:settings:impl` (`com.eli.ballisticspec.ui.settings`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/settings-prefs.md), [unit-system contract](../../../docs/architecture/unit-system.md), and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Entry Points:** UI `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/` (`SettingsScreen.kt`, `SettingsViewModel.kt`); previews `feature/settings/impl/src/debug/java/com/eli/ballisticspec/ui/settings/preview/`; Android record `core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/UserSettings.kt`; portable language `core/preferences-model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/AppLanguage.kt`; tests `feature/settings/impl/src/test/`, `app/androidApp/src/androidTest/.../ui/settings/`.
- **Action Constraints:** Keep granular dimensions independent and table overrides transient; read unit ordering before changing global writes or reset (original four fields synchronize repositories sequentially; added granular units update settings directly).
- **Language search:** Keep labels, keyword aliases, and relevance scoring in `:core:preferences-model`. The Android picker uses the existing `:core:ui` forwarding functions.
- **Verification:** Review `APP-02`–`APP-04`; test partial write failures, profile selection, first install vs. reset, and value/unit pairing. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale).
- **Optional Supplements:** `android-localization`, `android-data-layer` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
