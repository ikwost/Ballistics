---
name: settings-prefs
description: Use when changing Settings, global physical unit preferences, appearance, language, or unit synchronization.
---

# settings-prefs

- **Modules & Package:** `:feature:settings:api`, `:feature:settings:impl` (`com.eli.ballisticspec.ui.settings`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/settings-prefs.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Action Constraints:** Keep granular dimensions independent and table overrides transient; read unit ordering before changing global writes or reset (original four fields synchronize repositories sequentially; added granular units update settings directly).
- **Verification:** Review `APP-02`–`APP-04`; test partial write failures, profile selection, first install vs. reset, and value/unit pairing.
- **Optional Supplements:** `android-localization`, `android-data-layer` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
