---
name: settings-prefs
description: >-
  Use when implementing, debugging, or modifying the Settings screen, global unit
  system preferences (Imperial vs Metric), single source of truth (SSOT) unit
  synchronization, or user appearance/language settings.
---

# Settings & Preferences

```yaml
metadata:
  modules: [":feature:settings:api", ":feature:settings:impl"]
  package: "com.eli.ballisticspec.feature.settings"
  scope: "UI | DOMAIN | DATA"
  primary_adr: "ADR-004"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Define explicit unit precedence: effectiveUnits = transient override > granular preference > system default. Route all global unit mutations exclusively through UpdateUnitPreferencesUseCase."
  - "Strictly persist user preferences into Proto DataStore as the sole SSOT. Eliminate triple-writes to in-memory caches."
  - "Propagate exact UnitPreferences reactively via Flow emissions instead of imperative dual-writes."
  - "Keep Ballistics Table unit overrides strictly transient (BallisticTransientState)."
  - "Enforce strict SI Unit Normalization (Meters, Radians, m/s) at the persistence (Room) and core physics domain boundaries. Convert to Imperial/Metric strictly at the UI layer."
NEVER:
  - "Update unit state in isolation within a ViewModel or Repository without routing through UpdateUnitPreferencesUseCase."
  - "Create two-way side effects between unit dimensions (e.g. mutating distanceUnit must not touch scaleUnit)."
  - "Call UpdateUnitPreferencesUseCase from BallisticTableViewModel."
```

## STATE SHAPE
```yaml
states:
  STATE_SETTINGS:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(language_label)"
        target: "MODAL_LANGUAGE_PICKER_SHEET"
      - trigger: "tap(customize_top_bar_label)"
        target: "DIALOG_CUSTOMIZE_TOP_BAR"
      - trigger: "tap(btn_reset_defaults)"
        target: "DIALOG_RESET_DEFAULTS"
```

## VIEW HIERARCHY
### Screen: Settings (`SettingsRoute`)
| Category / Component | Machine Identifier / Resource Key | Semantic Context | Options / Behaviors |
| :--- | :--- | :--- | :--- |
| **Appearance** | `theme_mode_label` | `Theme Mode` | `System`, `Light`, `Dark` |
| **Language** | `language_label` | `Language` | Opens `LanguagePickerBottomSheet` (en, es, etc.) |
| **Units** | `unit_system_global_label` | `Global Unit System` | `Imperial (yd, in, MOA)` vs `Metric (m, cm, MIL)` |
| **Granular Overrides** | `scale_unit_override_label` | `Target Scale Unit` | `Inches (in)` vs `Centimeters (cm)` |
| | `distance_unit_override_label` | `Target Range Unit` | `Yards (yd)` vs `Meters (m)` |
| | `turret_unit_override_label` | `Scope Click Unit` | `1/4 MOA` vs `0.1 MIL` |
| | `velocity_unit_override_label` | `Velocity / Speed Unit` | `Feet/sec (fps)` vs `Meters/sec (m/s)` |
| | `hide_inline_metric_buttons_label` | `Hide Main Screen Metric Buttons` | Switch toggle (Cleaner UI) |
| | `weight_unit_override_label` | `Bullet Weight Unit` | `Grains (gr)` vs `Grams (g)` |
| **Top Bar Customization** | `customize_top_bar_label` | `Customize Top Bar Shortcuts` | Opens `CustomizeTopBarDialog` (Reorder / Select top 3) |
| **Canvas Visual Style** | `calibration_dot_style_title` | `Calibration Dot Style` | Dot shape picker |
| | `calibration_dot_color_title` | `Calibration Dot Color` | Primary color palette picker |
| | `aim_dot_style_title` | `Aim Point Style (POA)` | Dot shape picker |
| | `aim_dot_color_title` | `Aim Point Color` | Primary color palette picker |
| | `shot_dot_style_title` | `Shot Impact Style` | Dot shape picker |
| | `shot_dot_color_title` | `Shot Impact Color` | Primary color palette picker |
| | `moa_dot_style_title` | `MOA Center Style (MPI)` | Dot shape picker |
| | `moa_dot_color_title` | `MOA Center Color` | Primary color palette picker |
| | `show_impact_numbers_label` | `Dot Text & Number Labels` | Switch toggle |
| | `haptic_feedback_label` | `Haptic Vibration Touch Feedback`| Switch toggle |
| | `auto_magnifier_label` | `Auto-Magnifier Loupe on Drag` | Switch toggle |
| **System & Data** | `btn_reset_defaults` | `Reset All Settings to Defaults` | Triggers confirmation dialog to wipe preferences |







## REFERENCES
- [ adr-004-rationale.md ](./references/adr-004-rationale.md)
- [ unit-system-full-spec.md ](./references/unit-system-full-spec.md)

