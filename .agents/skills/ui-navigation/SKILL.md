---
name: ui-navigation
description: >-
  Use when implementing, debugging, or modifying the AppNavigationDrawer, deep
  links, predictive back gesture handling, or Jetpack Navigation 3 transitions.
---

# UI Navigation

```yaml
metadata:
  modules: [":app", ":core:designsystem", ":core:navigation"]
  package: "com.eli.ballisticspec.ui.navigation"
  scope: "UI"
  primary_adr: "ADR-007"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When working with UI routing and navigation, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`navigation-3`** (Built-in global Antigravity skill for Jetpack Navigation 3)

## HARD CONSTRAINTS
```yaml
DO:
  - "Orchestrate navigation via androidx.navigation3 (NavDisplay, entryProvider, rememberNavBackStack) inside AppScreenNavigation.kt."
  - "Implement NavKey and annotate with @Serializable for all navigation keys inside AppDestinations (located in :app at app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt)."
  - "Expose top-level destinations and screen routes via :feature:<name>:api modules."
  - "Resolve external deep links (app://ballistics, app://target) before Composable composition via AppDestinations.fromIntent(intent)."
  - "Use centralized motion specs from BallisticMotion for screen transitions (e.g. slideForward/slideBack, slideUpOverlay)."
```

## VIEW HIERARCHY
### Navigation Drawer (`AppNavigationDrawer`)
Modal drawer accessible from TopBar menu button or edge swipe on root destinations.

| Machine Identifier / Resource Key | Semantic Context (`contentDescription` / Text) | Action / Navigation Target |
| :--- | :--- | :--- |
| `active_profile_card` | `Active Profile: {ProfileName}` | Navigates to `Favorites` |
| `menu_target_analysis` | `Target Analysis` | Navigates to `TargetAnalysis` |
| `ballistic_table_title` | `Ballistic Trajectory Table` | Navigates to `BallisticTable` |
| `menu_sniper_mode` | `Sniper Mode` (literal label) | Navigates to `SniperMode` |
| `favorites_title` | `Favorites` | Navigates to `Favorites` |
| `menu_shot_timer` | `Shot Timer` | Navigates to `ShotTimer` |
| `menu_hit_factor` | `Hit Factor Scoring` | Navigates to `HitFactor` |
| `toggle_group_row_cd` | `Toggle shot group bar` | Toggles group tab bar visibility |
| `toggle_grid_cd` | `Toggle target grid overlay` | Toggles canvas grid lines |
| `menu_add_target_photo` | `Add target picture` | Expands nested photo options |
| `scan_target_mlkit` | `Scan Target (Google ML Kit)` | Launches ML Kit Document Scanner |
| `take_photo_camera` | `Camera` | Launches device camera capture |
| `pick_photo_gallery` | `Gallery` | Launches system photo picker |
| `remove_target_photo` | `Remove Photo` | Clears current target image |
| `reset_calibration` | `Reset Scale Calibration` | Resets calibration pin state |
| `settings_title` | `Settings` | Navigates to `Settings` |




## REFERENCES
- [ adr-007-rationale.md ](./references/adr-007-rationale.md)

