---
name: settings-prefs
description: Use when changing Settings, global scale/distance/turret/velocity preferences, appearance, language, or unit synchronization.
---

# settings-prefs

Modules: :feature:settings:api, :feature:settings:impl

Implementation package: com.eli.ballisticspec.ui.settings. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Current unit contract

UnitPreferences has four independent dimensions: scaleUnit, distanceUnit,
turretIncrement and velocityUnit. Bullet weight remains grains; there is no
WeightUnit or global weight-unit control.

Target/settings global unit actions route through UpdateUnitPreferencesUseCase.
It updates active calibration, saves the active profile if present, then writes
settings. This is not atomic: a profile save error returns before the last write.
Profile selection separately updates profile/selection, calibration and settings.
Ballistic-table overrides stay local. Do not claim exclusive routing already covers
profile selection or that state is only a reactive DataStore projection.

First-use defaults depend on locale; ResetUserSettingsUseCase explicitly applies
Imperial. Changing one granular dimension should not change unrelated dimensions.
Preserve existing storage field units and metadata; SI-only persistence is proposed.

## Settings UI

Appearance, language, granular units, Canvas styles and top-bar customization are
implemented. TopBarCustomizationBottomSheet supports ordering selected actions;
entries beyond the first three go into overflow, rather than limiting selection
to three. Use runtime semantics, not assumed string-key selectors, for QA.

## Verification and open requirements

See APP-02 through APP-04 in
[implementation status](../../../docs/architecture/implementation-status.md).
Test partial write failures, profile selection, first-run/reset distinction,
velocity value/unit pairing, orthogonal toggles and transient table overrides.
Current invariant tests cover the existing multi-repository design; migrating its
authority requires changing implementation and acceptance evidence together.

## References

- [Unit contract](references/unit-system-full-spec.md)
- [Decision rationale](references/adr-004-rationale.md)
- [Preferences model](../../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt)
- [Update use case](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt)
