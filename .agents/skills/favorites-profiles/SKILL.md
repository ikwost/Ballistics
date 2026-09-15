---
name: favorites-profiles
description: >-
  Use when implementing, debugging, or modifying the Favorites / Profiles screen,
  saved firearm/ammunition configurations, active profile state, or active session
  lifecycle.
---

# Favorites & Profiles

```yaml
metadata:
  modules: [":feature:favorites:api", ":feature:favorites:impl"]
  package: "com.eli.ballisticspec.feature.favorites"
  scope: "UI | DATA"
```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Favorites uniqueness needs a normalized, case/collation-aware database unique index, not merely UI validation. Commits to Room DB MUST dispatch a use case. Require unique profile names and enforce required-field validation before saving."
  - "Prompt user with a discard-unsaved-changes dialog when navigating away with dirty state."
  - "Apply selected profile to active session when a profile card is tapped."
NEVER:
  - "Navigate back without prompting if there are unsaved changes in the profile form."
```

## STATE SHAPE
```yaml
states:
  STATE_FAVORITES:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(add_profile_title)"
        target: "STATE_ADD_PROFILE"
      - trigger: "tap(edit_profile_title)"
        target: "STATE_EDIT_PROFILE"
      - trigger: "tap(delete_profile_title)"
        target: "DIALOG_DELETE_CONFIRMATION"
      - trigger: "tap(profile_card)"
        target: "popBackStack()"
        effect: "Applies selected profile to active session"

  STATE_ADD_PROFILE:
    transitions:
      - trigger: "tap(btn_save_profile)"
        target: "popBackStack()"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
        condition: "has_unsaved_changes == false"
      - trigger: "tap(back) | back_press"
        target: "DIALOG_DISCARD_CHANGES"
        condition: "has_unsaved_changes == true"

  STATE_EDIT_PROFILE:
    transitions:
      - trigger: "tap(btn_save_changes)"
        target: "popBackStack()"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
        condition: "has_unsaved_changes == false"
      - trigger: "tap(back) | back_press"
        target: "DIALOG_DISCARD_CHANGES"
        condition: "has_unsaved_changes == true"
```

## VIEW HIERARCHY
### Screen: Favorites / Profiles (`FavoritesRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Navigation Target |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `add_profile_title` | `Add Profile` (FAB) | Navigates to `AddProfile(profileId = null)` |
| `profile_card_{id}` | `{Profile Name}` | Tapping card applies profile to active session |
| `active_profile_badge` | `Active Profile` | Semantic indicator of currently selected profile |
| `edit_profile_title` | `Edit Profile` | Navigates to `AddProfile(profileId = id)` |
| `delete_profile_title` | `Delete Profile?` | Opens deletion confirmation dialog |
| `delete` (in Dialog) | `Delete` | Permanently deletes profile record |
| `cancel` (in Dialog) | `Cancel` | Dismisses deletion dialog |

### Screen: Add / Edit Profile (`AddProfileScreen`)
| Machine Identifier / Resource Key | Semantic Context | Input Type / Constraints |
| :--- | :--- | :--- |
| `profile_name_label` | `Profile / Rifle Name` | Text field (Mandatory, unique) |
| `attach_photo_desc` | `Add Picture` / `Change` | Launches photo picker for profile thumbnail |
| `firearm_platform_label` | `Firearm Platform` | Dropdown picker (Gun types) |
| `label_caliber` | `Caliber` | Dropdown picker |
| `label_turret_clicks` | `Turret Increment` | Dropdown picker (1/4 MOA, 0.1 MIL) |
| `riser_mount_label` | `Riser Mount Height` | Dropdown picker |
| `label_target_distance` | `Target Distance` | Numeric picker / text |
| `optic_zero_distance` | `Optic Zero Distance` | Numeric picker / text |
| `quick_ammo_preset_label` | `Quick Ammo Preset` | Preset selector (Autofills Grain, BC, Velocity) |
| `label_bullet_grain` | `Bullet Weight` | Numeric field (1 - 1000 gr) |
| `ballistic_coefficient` | `Ballistic Coefficient` | Decimal field (0.001 - 1.500 G1) |
| `muzzle_velocity` | `Muzzle Velocity` | Numeric field (FPS / m/s) |
| `label_notes` | `Notes` | Multi-line text field (Max 300 chars) |
| `btn_save_profile` / `btn_save_changes` | `Save Profile` / `Save Changes` | Validates and commits profile to Room DB |
| `discard_changes_title` | `Discard Unsaved Changes?` | Dialog on back press with unsaved changes |

## VALIDATION SCHEMAS
> [!IMPORTANT]
> Per the **SI Unit Normalization Invariant** (see `settings-prefs/references/unit-system-full-spec.md` §7),
> all Room DB entities store values strictly in SI base units (m/s, meters, kilograms).
> The bounds below define **UI-layer input validation** ranges for both Imperial and Metric presentations.
> Conversion to SI occurs at the `:feature` → `:core:data` boundary before persistence.

```yaml
profile:
  profile_name:
    type: "string"
    required: true
    min_length: 1
    max_length: 50
    unique: true
  bullet_weight_grams:
    type: "float"
    min: 0.065        # ~1 grain
    max: 64.8          # ~1000 grains
    unit: "g (SI)"
    ui_input_bounds:
      imperial: { min: 1.0, max: 1000.0, unit: "gr" }
      metric:   { min: 0.065, max: 64.8, unit: "g" }
  ballistic_coefficient_g1:
    type: "float"
    min: 0.001
    max: 1.500
  muzzle_velocity_ms:
    type: "float"
    min: 30.0
    max: 1524.0
    unit: "m/s (SI)"
    ui_input_bounds:
      imperial: { min: 100.0, max: 5000.0, unit: "fps" }
      metric:   { min: 30.0, max: 1524.0, unit: "m/s" }
  zero_distance_m:
    type: "float"
    min: 0.9144        # ~1 yard
    max: 2743.2
    unit: "m (SI)"
    ui_input_bounds:
      imperial: { min: 1, max: 3000, unit: "yd" }
      metric:   { min: 1, max: 2743, unit: "m" }
  notes:
    type: "string"
    max_length: 300
```






