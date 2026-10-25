---
name: settings-prefs
description: Use when changing Settings, global physical unit preferences, appearance, language, or unit synchronization.
---

# settings-prefs

Modules: :feature:settings:api, :feature:settings:impl
Implementation package: com.eli.ballisticspec.ui.settings. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/settings-prefs.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Keep granular dimensions independent and table overrides transient. Read unit ordering before changing global writes or reset; the original four
fields synchronize repositories, while added granular units update settings directly.

## Verification

Review APP-02 through APP-04; test partial write failures, profile selection, first install versus reset, and value/unit pairing.

Optional supplements when installed (local OKF contracts take precedence): android-localization, android-data-layer.
