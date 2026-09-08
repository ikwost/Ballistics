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
  package: "com.eli.testai.feature.favorites"
  scope: "UI | DATA"
  primary_adr: "ADR-003"
```

## HARD CONSTRAINTS
```yaml
DO:
  - "Divide data storage into three distinct tiers: Persistent User Preferences (Proto DataStore), Persistent Database Records (Room DB), and In-Memory Active Session (StateFlow Lifecycle)."
  - "Use ActiveSessionRepository to hold activeCalibration as a singleton in-memory source of truth for the current live session."
  - "Reset the active calibration state only when calling ResetActiveCalibrationUseCase or completing SaveTargetSessionUseCase."
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
NEVER:
  - "Prematurely write unfinalized sessions to disk during active range sessions."
  - "Couple domain use cases or ViewModels to Room, Proto DataStore, or Android framework APIs."
```

## STATE SHAPE
```yaml
states:
  STATE_FAVORITES:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
      - trigger: "tap(add_profile_title)"
        target: "STATE_ADD_PROFILE"
      - trigger: "tap(edit_profile_title)"
        target: "STATE_EDIT_PROFILE"
      - trigger: "tap(delete_profile_title)"
        target: "DIALOG_DELETE_CONFIRMATION"
      - trigger: "tap(profile_card)"
        target: "STATE_TARGET_ANALYSIS"
        effect: "Applies selected profile to active session"

  STATE_ADD_PROFILE:
    transitions:
      - trigger: "tap(btn_save_profile)"
        target: "STATE_FAVORITES"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "STATE_FAVORITES"
        condition: "has_unsaved_changes == false"
      - trigger: "tap(back) | back_press"
        target: "DIALOG_DISCARD_CHANGES"
        condition: "has_unsaved_changes == true"

  STATE_EDIT_PROFILE:
    transitions:
      - trigger: "tap(btn_save_changes)"
        target: "STATE_FAVORITES"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "STATE_FAVORITES"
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
```yaml
profile:
  profile_name:
    type: "string"
    required: true
    min_length: 1
    max_length: 50
    unique: true
  bullet_grain:
    type: "float"
    min: 1.0
    max: 1000.0
    unit: "gr"
  ballistic_coefficient_g1:
    type: "float"
    min: 0.001
    max: 1.500
  muzzle_velocity_fps:
    type: "float"
    min: 100.0
    max: 5000.0
  muzzle_velocity_mps:
    type: "float"
    min: 30.0
    max: 1524.0
  zero_distance_yards:
    type: "int"
    min: 1
    max: 3000
  zero_distance_meters:
    type: "int"
    min: 1
    max: 2743
  notes:
    type: "string"
    max_length: 300
```
