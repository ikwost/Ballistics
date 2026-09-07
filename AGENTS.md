# AGENTS.md: Machine-Readable Operational Manual for BallisticSpec

```yaml
schema_version: "1.0.0"
app_name: "BallisticSpec"
package_name: "com.eli.testai"
main_activity: "com.eli.testai.MainActivity"
file_provider_authority: "com.eli.testai.fileprovider"
default_locale: "en"
ui_toolkit: "Jetpack Compose (Material3 + Navigation3)"
```

For project architecture, API boundaries, and documentation links, please consult @llms.txt.

---

## 1. Application Metadata & ADB Execution Harness

```yaml
adb_commands:
  launch_app: "adb shell am start -S -n com.eli.testai/.MainActivity"
  stop_app: "adb shell am force-stop com.eli.testai"
  clear_storage: "adb shell pm clear com.eli.testai"
  grant_camera_permission: "adb shell pm grant com.eli.testai android.permission.CAMERA"
  dismiss_ime: "adb shell input keyevent 111"
  send_system_back: "adb shell input keyevent 4"
  dump_ui_hierarchy: "& .\\scripts\\agent\\dump_ui.ps1"
  dump_ui_filtered: "& .\\scripts\\agent\\dump_ui.ps1 -Filter '%s'"
  capture_screenshot: "adb exec-out screencap -p > screenshot.png"
  input_text: "adb shell input text '%s'"
  tap_coordinates: "adb shell input tap %d %d"
  drag_coordinates: "adb shell input draganddrop %d %d %d %d %d"
  query_db: "& .\\scripts\\agent\\query_db.ps1 -Query '%s'"
  run_test: "& .\\scripts\\agent\\run_test.ps1 -Class '%s'"
  verify_docs: "& .\\scripts\\agent\\verify_docs.ps1"
```

---

## 2. Capability & Intent Registry

```yaml
intents:
  - id: "intent_main_launch"
    description: "Launches default main entry route (Target Analysis)."
    action: "android.intent.action.MAIN"
    category: "android.intent.category.LAUNCHER"
    component: "com.eli.testai/.MainActivity"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_ballistics"
    description: "Deep link directly bypassing GUI to open Ballistic Trajectory Table."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://ballistics"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://ballistics'"
    target_route: "AppDestinations.BallisticTable"

  - id: "intent_deeplink_target"
    description: "Deep link directly to Target Analysis screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://target"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://target'"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_shottimer"
    description: "Deep link directly to Shot Timer screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://timer"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://timer'"
    target_route: "AppDestinations.ShotTimer"

  - id: "intent_deeplink_hitfactor"
    description: "Deep link directly to Hit Factor practical scoring screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://hitfactor"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://hitfactor'"
    target_route: "AppDestinations.HitFactor"

  - id: "intent_deeplink_sniper"
    description: "Deep link directly to Sniper Mode tactical HUD."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://sniper"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://sniper'"
    target_route: "AppDestinations.SniperMode"

  - id: "intent_deeplink_favorites"
    description: "Deep link directly to Favorites / Profiles screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://favorites"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://favorites'"
    target_route: "AppDestinations.Favorites"

  - id: "intent_deeplink_settings"
    description: "Deep link directly to Settings screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.testai/.MainActivity"
    data_uri: "app://settings"
    adb_command: "adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://settings'"
    target_route: "AppDestinations.Settings"


file_provider_spec:
  authority: "com.eli.testai.fileprovider"
  paths:
    - path_name: "temp_images"
      relative_dir: "cache/temp_images/"
      purpose: "Temporary target photo storage for CameraX / external camera captures"
```

---

## 3. View Hierarchy & Accessibility Schema

### 3.1 Navigation Drawer (`AppNavigationDrawer`)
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

---

### 3.2 Screen: Target Analysis (`TargetAnalysisRoute`)
Root destination for photo-based bullet impact analysis and scale calibration.

#### Top App Bar (`TargetAnalysisTopBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `menu_navigation` | `Navigation` | Opens Navigation Drawer |
| `more_options` | `More Options` | Opens TopBar overflow dropdown menu |
| `target_photo_cd` | `Target photo options` | Shortcut 1 (default): Opens Photo selection sheet |
| `ballistic_table_title` | `Ballistic Trajectory Table` | Shortcut 2 (default): Navigates to Ballistic Table |
| `toggle_grid_cd` | `Toggle target grid overlay` | Shortcut 3 (default): Toggles grid display |
| `save_target_session` | `Save Target Session` | Saves analysis record to Room DB |

#### Mode Segmented Row (`BallisticAnalysisModeSegmentedRow`)
| Machine Identifier / Resource Key | Semantic Context | Action / State Change |
| :--- | :--- | :--- |
| `mode_calibrate` | `1. Calibrate` | Enters Scale Calibration mode |
| `mode_aim_point` | `2. Aim Point` | Enters Point of Aim (POA) mode |
| `mode_mark_shots` | `3. Mark Shots` | Enters Bullet Hole Marking mode |

#### Multi-Group Tab Bar (`MultiGroupTabBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `group_tab_{groupId}` | `Group {Name}` | Switches active shot group |
| `cd_target_add_group` | `Add Group` | Creates and activates a new shot group |

#### Parameter Filter Chips (`BallisticParametersRow`)
* **Mode: Calibrate**
  - Gun Type: `label_gun` (`AR-15`, `Handgun`, `Bolt-Action`, etc.)
  - Scale Unit Toggle: `unit_in` (`in`) vs `unit_cm` (`cm`)
  - Reference Length: `label_length_format` (`1.0"`, `2.5 cm`, etc.)
  - Riser Height: `label_riser` (`Absent`, `Lower 1/3`, `1.93"`, `Unity FAST`)
* **Mode: Aim Point**
  - Target Range: `label_target` (`100 yd`, `50 m`, etc.)
  - Zero Distance: `label_zero` (`50 yd`, `100 yd`, `200 yd`, etc.)
  - Range Unit: `unit_symbol_yds` (`yd`) vs `unit_symbol_m` (`m`)
* **Mode: Mark Shots**
  - Bullet Caliber: `label_caliber` (`5.56 NATO`, `9mm Luger`, `.308 Win`, etc.)
  - Turret Clicks: `label_clicks` (`1/4 MOA`, `1/2 MOA`, `0.1 MIL`, etc.)

#### Instruction Banner (`ModeInstructionBanner`)
| Machine Identifier / Resource Key | Semantic Context | Condition & Action |
| :--- | :--- | :--- |
| `btn_next_aim_point` | `Next: Aim Point` | Visible when 2 calibration points are set; switches to Aim Point mode |
| `btn_next_mark_shots` | `Next: Mark Shots` | Visible when POA is set; switches to Mark Shots mode |

#### Canvas Action Sidebar (`TargetCanvasActionSidebar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `cd_target_undo_back` | `Undo / Back` | Reverts last placed impact or calibration point |
| `cd_target_zoom_in` | `Zoom In` | Increases canvas zoom magnification |
| `cd_target_zoom_out` | `Zoom Out` | Decreases canvas zoom magnification |
| `cd_target_rotate_90` | `Rotate Photo 90°` | Rotates target image 90 degrees clockwise |
| `cd_target_manual_crop` | `Manual Crop & Perspective` | Toggles perspective distortion quadrilateral editor |
| `cd_target_reset_zoom` | `Reset Zoom` | Resets zoom factor and pans back to center |
| `cd_target_toggle_info` | `Toggle Bottom Info View` | Toggles Group Statistics floating card visibility |

#### Scanner Perspective Controls (`TargetCanvasScannerControls`)
*Displayed when manual crop mode is active.*
| Machine Identifier / Resource Key | Semantic Context | Action / Preconditions |
| :--- | :--- | :--- |
| `cd_target_discard_scan` | `Discard Scan` | Cancels crop and restores previous image |
| `cd_target_approve_scan` | `Approve Scan & Crop` | Executes homography crop (Requires strictly convex quadrilateral) |

#### Group Statistics Card (`TargetGroupStatsCard`)
Floating overlay displaying calculated dispersion metrics:
- Extreme Spread (`label_group_size`): MOA / in / mm
- Mean Radius & Radial Standard Deviation
- Center of Impact (MPI) vs Point of Aim (POA) offset
- Scope Turret Adjustment Clicks: Direction (UP/DOWN/LEFT/RIGHT) and click count

---

### 3.3 Screen: Ballistic Trajectory Table (`BallisticTableRoute`)
Full exterior ballistics simulation engine and distance drop table.

#### Header & Actions (`BallisticTableHeader`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack to previous screen |
| `share_table` | `Share Table` | Generates formatted trajectory image/text share intent |

#### Setup Card (`BallisticTableSetupCard`)
| Machine Identifier / Resource Key | Semantic Context | Input Mechanism / Backing Field | Format / Constraints | Error String Res |
| :--- | :--- | :--- | :--- | :--- |
| `unit_system` | `Unit System` | Segmented toggle (`state.params.unitSystem`) | `Imperial (yd, in, fps)` vs `Metric (m, cm, m/s)` | N/A |
| `zero_distance` | `Zero Distance` | Wheel/Dropdown picker (`state.params.zeroDistance`) | 10 to 3000 (yd or m) | `err_invalid_zero_distance_yards` / `err_invalid_zero_distance_meters` |
| `ammo_preset` | `Ammunition Preset` | Dropdown selector (`state.params.ammoPreset`) | 10+ standard trajectory presets | N/A |
| `riser_height` | `Scope Riser Height` | Dropdown selector (`state.params.riserHeightInches`) | Mount height offset presets | N/A |
| `advanced_parameters` | `Advanced Parameters` | Collapsible section toggle | Velocity & G1 BC overrides | N/A |
| `muzzle_velocity` | `Muzzle Velocity` | `BallisticUnitTextField` (`state.params.muzzleVelocityMps`) | `Locale.US`, 0 decimals<br>Metric: 30–1524 m/s<br>Imperial: 100–5000 fps | `err_invalid_velocity_mps`<br>`err_invalid_velocity` |
| `ballistic_coefficient` | `Ballistic Coefficient` | `BallisticSpecTextField` (`state.params.ballisticCoefficientG1`) | `Locale.US`, 3 decimals<br>Range: 0.001–1.500 G1 | `err_invalid_bc` |

#### Custom Distance Controls (`BallisticCustomDistanceSection`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `add_distance` | `Range` | Opens custom distance input dialog |
| `btn_column` | `Column` | Opens Add/Remove Columns bottom sheet |
| `cd_remove_custom_distance` | `Remove Custom Distance` | Deletes user-added range row |

#### Data Grid Columns (`BallisticDataGrid`)
| Column Identifier | Header Label | Unit Options (Tap to Toggle) |
| :--- | :--- | :--- |
| `col_distance` | `RANGE` | `yd` / `m` |
| `col_elevation` | `DROP` | `in` / `cm` / `MOA` / `MIL` |
| `col_scope` | `SCOPE` | `1/4 MOA Clicks` / `0.1 MIL Clicks` |
| `col_velocity` | `VELOCITY` | `fps` / `m/s` |
| `col_energy` | `ENERGY` | `ft-lbs` / `Joules` |
| `col_time` | `TIME` | `ms` |

---

### 3.4 Screen: Favorites / Profiles (`FavoritesRoute`)
List of saved firearm, ammunition, and optic configurations.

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

---

### 3.5 Screen: Add / Edit Profile (`AddProfileScreen`)
Form for authoring and modifying firearm and ammunition profiles.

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

---

### 3.6 Screen: Settings (`SettingsRoute`)
Global preferences, styling, and customization engine.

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

---

### 3.7 Screen: Shot Timer (`ShotTimerRoute`)
Real-time acoustic gunshot detection, split timing, and drill analytics.

| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `history_button` | `Drill History` | Navigates to `ShotTimerHistory` |
| `start_button` | `START` | Initiates countdown delay and arms acoustic detection |
| `stop_button` | `STOP DRILL` | Halts active drill and stops audio capture |
| `reset_button` | `Reset` | Clears active splits and resets to Idle |
| `share_button` | `Share` | Opens Android share intent with formatted drill report |
| `save_button` | `Save` | Opens `SaveSessionDialog` |
| `drill_preset_chip` | `Drill: {Preset}` | Opens `DrillPresetsDialog` (Bill Drill, El Presidente, etc.) |
| `mode_chip` | `Live Fire` / `Dry Fire` | Opens `OperatingModeDialog` |
| `delay_chip` | `Delay: {Mode}` | Opens `DelayModeDialog` |
| `env_chip` | `Env: {Environment}` | Opens `RangeEnvDialog` |
| `sensitivity_chip` | `Sens: {Threshold}` | Opens `SensitivityDialog` with Live VU meter |
| `lockout_chip` | `Lockout: {ms}` | Opens `LockoutDialog` |
| `par_chip` | `Par: {Time}` | Opens `ParTimeDialog` |

---

### 3.8 Screen: Shot Timer History (`ShotTimerHistoryRoute`)
Saved drill records, split tables, and stage history.

| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack to Shot Timer |
| `session_card_{id}` | `{Drill Name}` | Expands detailed shot splits |
| `delete_session` | `Delete Session` | Opens confirmation dialog and deletes session record |

---

### 3.9 Screen: Hit Factor Scoring (`HitFactorRoute`)
Practical shooting scoring (IPSC/USPSA), tactical break-even analysis, and stage calculations.

| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `share` | `Share` | Opens Android share intent with formatted score report |
| `hf_power_factor_minor` | `Minor (5/3/1)` | Selects Minor power factor scoring |
| `hf_power_factor_major` | `Major (5/4/2)` | Selects Major power factor scoring |
| `hf_btn_inc_alpha` | `Add Alpha hit` | Increments A count (+5 pts) |
| `hf_btn_dec_alpha` | `Remove Alpha hit` | Decrements A count |
| `hf_btn_inc_charlie` | `Add Charlie hit` | Increments C count (+3 / +4 pts) |
| `hf_btn_dec_charlie` | `Remove Charlie hit` | Decrements C count |
| `hf_btn_inc_delta` | `Add Delta hit` | Increments D count (+1 / +2 pts) |
| `hf_btn_dec_delta` | `Remove Delta hit` | Decrements D count |
| `hf_btn_inc_miss` | `Add Miss penalty` | Increments Miss penalty (-10 pts) |
| `hf_btn_dec_miss` | `Remove Miss penalty` | Decrements Miss penalty |
| `hf_btn_inc_noshoot` | `Add No-Shoot penalty` | Increments No-Shoot penalty (-10 pts) |
| `hf_btn_dec_noshoot` | `Remove No-Shoot penalty` | Decrements No-Shoot penalty |
| `hf_btn_inc_procedural` | `Add Procedural penalty` | Increments Procedural penalty (-10 pts) |
| `hf_btn_dec_procedural` | `Remove Procedural penalty` | Decrements Procedural penalty |
| `hf_btn_reset` | `Reset Hits` | Clears all hits and penalties to 0 |

---

### 3.10 Screen: Sniper Mode Tactical HUD (`SniperHudRoute`)
Real-time 3DOF tactical ballistics HUD, dynamic vector reticle rendering, environmental sensors, WEZ Monte Carlo simulation, and trajectory truing.

#### Top App Bar (`SniperHudTopAppBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `menu_navigation` | `Navigation Menu` / `Back` | Opens Navigation Drawer or pops backstack |
| `toggle_night_vision` | `Toggle Night Vision Mode` | Toggles red-monochrome night vision palette |
| `open_sensors` | `Sensors & Weather` | Opens AtmosphericSensorSheet (shows sensor lock dot) |
| `tactical_tools` | `Tactical Mission Tools` | Opens TacticalToolsBottomSheet |

#### Sticky Tactical Header (`StickyTacticalHudHeader`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `stage_timer_toggle` | `Start Stage Timer` / `Pause Stage Timer` | Starts or pauses PRS match countdown timer |
| `stage_timer_reset` | `Reset Stage Timer` | Resets stage countdown timer to default (90s) |
| `stage_target_chip_{id}` | `{Target Name}` | Switches active stage target card |

#### Tactical HUD Controls & Dials
| Component / Identifier | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `mode_scope_reticle` | `Scope Reticle` | Switches main view to vector reticle canvas |
| `mode_range_card` | `Range Card` | Switches main view to multi-target range card |
| `engagement_range_card` | `Engagement Distance` | Slider (25–2000m) and micro-steppers `[-10, -1, +1, +10]`. Tap opens `RangeInputBottomSheet` |
| `wind_rose_dial` | `Wind Direction & Velocity` | Touch dial for wind direction (0–359°) and speed slider (0–20 m/s) |
| `turret_elevation_readout` | `Elevation Correction` | Scope adjustment in MIL/MOA and turret clicks |
| `turret_windage_readout` | `Windage Correction` | Scope adjustment in MIL/MOA and turret clicks |
| `reticle_canvas_view` | `Scope Reticle Canvas` | Interactive vector reticle with dynamic POA holdover dot and cant indicator |

#### Bottom Sheets & Tactical Dialogs
| Identifier | Description | Key Controls / Actions |
| :--- | :--- | :--- |
| `AtmosphericSensorSheet` | Environmental & sensor overrides | Sensor lock toggle, barometric pressure slider, temperature, humidity, and "Fetch Online Weather" |
| `TacticalToolsBottomSheet` | Mission utility selector | Launch WEZ sheet, Milling dialog, Truing dialog, Mirage guide, Reticle chooser, Cycle illumination, and Shot TOF simulation |
| `WezSimulationSheet` | Weapon Employment Zone Monte Carlo | Target silhouette chooser, dispersion standard deviations, "Run 1,000 Sim Runs", hit probability % |
| `TrajectoryTruingDialog` | Empirical muzzle velocity / BC calibration | Transonic range input, observed drop deviation, "Calibrate Trajectory" |
| `TargetMillingDialog` | Stadiametric target distance calculation | Subtended MIL measurement, target height/width, "Apply Distance" |
| `MirageWindGuideDialog` | Visual mirage wind speed estimator | Mirage angle diagrams (0–3 mph, 3–5 mph, 5–8 mph, 8–12 mph) |
| `RangeInputBottomSheet` | Direct keypad distance entry | Numeric keypad, steppers `[-50, -10, -1, +1, +10, +50]`, "Apply Distance" (validates 10–3000m/yd) |

---

## 4. Canvas Coordinate & Gesture Protocol

The Target Canvas renders raw graphics via Jetpack Compose `Canvas`. LLM agents interact using normalized touch coordinate mapping.

```
Coordinate Space: (0.0, 0.0) [Top-Left] to (1.0, 1.0) [Bottom-Right]
```

### 4.1 Coordinate Transformation Formula
Given Canvas bounding box $(X_{min}, Y_{min}, X_{max}, Y_{max})$ obtained from UIAutomator hierarchy:
$$X_{screen} = X_{min} + u \cdot (X_{max} - X_{min})$$
$$Y_{screen} = Y_{min} + v \cdot (Y_{max} - Y_{min})$$

### 4.2 Interaction Workflow & Gesture Scripts
1. **Scale Calibration Mode (`mode_calibrate`):**
   - Tap Point 1: `adb shell input tap $X1 $Y1`
   - Tap Point 2: `adb shell input tap $X2 $Y2`
   - Drag adjustment: `adb shell input draganddrop $X_start $Y_start $X_end $Y_end 250`
2. **Point of Aim Mode (`mode_aim_point`):**
   - Tap Bullseye Center: `adb shell input tap $X_poa $Y_poa`
3. **Mark Shots Mode (`mode_mark_shots`):**
   - Tap each bullet impact: `adb shell input tap $X_shot $Y_shot`
4. **Perspective Crop Mode (`cd_target_manual_crop`):**
   - Drag Top-Left handle: `adb shell input draganddrop $X_tl $Y_tl $X_target $Y_target 300`
   - Drag Top-Right handle: `adb shell input draganddrop $X_tr $Y_tr $X_target $Y_target 300`
   - Drag Bottom-Right handle: `adb shell input draganddrop $X_br $Y_br $X_target $Y_target 300`
   - Drag Bottom-Left handle: `adb shell input draganddrop $X_bl $Y_bl $X_target $Y_target 300`
   - Confirm Crop: Tap `cd_target_approve_scan` (Requires convex quadrilateral).

---

## 5. Form Validation & Value Range Preconditions

```yaml
validation_schemas:
  profile:
    profile_name:
      type: "string"
      required: true
      min_length: 1
      max_length: 50
      unique: true
      error_message_res: "err_profile_name_empty"
    bullet_grain:
      type: "float"
      required: false
      min: 1.0
      max: 1000.0
      unit: "gr"
      error_message_res: "err_invalid_grain"
    ballistic_coefficient_g1:
      type: "float"
      required: false
      min: 0.001
      max: 1.500
      error_message_res: "err_invalid_bc"
    muzzle_velocity_fps:
      type: "float"
      required: false
      min: 100.0
      max: 5000.0
      unit: "fps"
      error_message_res: "err_invalid_velocity"
    muzzle_velocity_mps:
      type: "float"
      required: false
      min: 30.0
      max: 1524.0
      unit: "m/s"
      error_message_res: "err_invalid_velocity_mps"
    zero_distance_yards:
      type: "int"
      required: false
      min: 1
      max: 3000
      unit: "yd"
      error_message_res: "err_invalid_zero_distance_yards"
    zero_distance_meters:
      type: "int"
      required: false
      min: 1
      max: 2743
      unit: "m"
      error_message_res: "err_invalid_zero_distance_meters"
    notes:
      type: "string"
      required: false
      max_length: 300
      error_message_res: "err_notes_too_long"

  calibration:
    reference_length:
      type: "float"
      min: 0.01
      max: 500.0
    points_required: 2

  custom_distance:
    range_value:
      type: "int"
      min: 1
      max: 2000
      error_message_res: "invalid_distance_error"

  ballistic_table:
    muzzle_velocity_mps:
      type: "float"
      required: true
      min: 30.0
      max: 1524.0
      unit: "m/s"
      error_message_res: "err_invalid_velocity_mps"
    muzzle_velocity_fps:
      type: "float"
      required: true
      min: 100.0
      max: 5000.0
      unit: "fps"
      error_message_res: "err_invalid_velocity"
    ballistic_coefficient_g1:
      type: "float"
      required: true
      min: 0.001
      max: 1.500
      unit: "G1"
      error_message_res: "err_invalid_bc"

  shot_timer:
    sensitivity:
      type: "float"
      min: 0.20
      max: 0.99
      default: 0.80
    lockout_ms:
      type: "int"
      allowed_values: [50, 80, 100, 120, 150, 200]
      unit: "ms"
      default: 100
    par_time_seconds:
      type: "float"
      min: 0.1
      max: 99.9
      unit: "s"

  hit_factor:
    stage_time_seconds:
      type: "float"
      required: true
      min: 0.01
      max: 999.99
      unit: "s"
    hit_counts:
      type: "int"
      min: 0
      fields: ["alphas", "charlies", "deltas", "misses", "no_shoots", "procedurals"]

  sniper_hud:
    target_range_meters:
      type: "float"
      min: 10.0
      max: 3000.0
      unit: "m"
    target_range_yards:
      type: "float"
      min: 10.0
      max: 3280.0
      unit: "yd"
    wind_speed:
      type: "float"
      min: 0.0
      max: 20.0
      unit: "m/s"
    wind_angle_degrees:
      type: "int"
      min: 0
      max: 359
      unit: "deg"
    temperature_celsius:
      type: "float"
      min: -40.0
      max: 60.0
      unit: "°C"
    pressure_hpa:
      type: "float"
      min: 500.0
      max: 1100.0
      unit: "hPa"
    humidity_percent:
      type: "float"
      min: 0.0
      max: 100.0
      unit: "%"
    cant_angle_degrees:
      type: "float"
      min: -45.0
      max: 45.0
      unit: "deg"
```

---

## 6. Window Transition Graph (WTG) & State Machine

```yaml
states:
  - id: "STATE_TARGET_ANALYSIS"
    nav_key: "AppDestinations.TargetAnalysis"
    is_root: true
    transitions:
      - trigger: "tap(target_topbar.ballistic_table_title) | drawer.ballistic_table_title"
        target: "STATE_BALLISTIC_TABLE"
      - trigger: "tap(active_profile_card) | drawer.favorites_title"
        target: "STATE_FAVORITES"
      - trigger: "drawer.settings_title"
        target: "STATE_SETTINGS"
      - trigger: "tap(cd_target_manual_crop)"
        target: "STATE_CROP_OVERLAY"
      - trigger: "tap(scan_target_mlkit)"
        target: "EXTERNAL_MLKIT_SCANNER"

  - id: "STATE_CROP_OVERLAY"
    nav_key: "TargetAnalysis (Mode: PerspectiveCrop)"
    parent: "STATE_TARGET_ANALYSIS"
    transitions:
      - trigger: "tap(cd_target_approve_scan)"
        target: "STATE_TARGET_ANALYSIS"
        condition: "quadrilateral.isConvex == true"
      - trigger: "tap(cd_target_discard_scan) | back_press"
        target: "STATE_TARGET_ANALYSIS"

  - id: "STATE_BALLISTIC_TABLE"
    nav_key: "AppDestinations.BallisticTable"
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
      - trigger: "tap(btn_column)"
        target: "MODAL_COLUMNS_BOTTOM_SHEET"
      - trigger: "tap(add_distance)"
        target: "DIALOG_ADD_CUSTOM_DISTANCE"

  - id: "STATE_FAVORITES"
    nav_key: "AppDestinations.Favorites"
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

  - id: "STATE_ADD_PROFILE"
    nav_key: "AppDestinations.AddProfile(profileId = null)"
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

  - id: "STATE_EDIT_PROFILE"
    nav_key: "AppDestinations.AddProfile(profileId = id)"
    transitions:
      - trigger: "tap(btn_save_changes)"
        target: "STATE_FAVORITES"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "STATE_FAVORITES"

  - id: "STATE_SETTINGS"
    nav_key: "AppDestinations.Settings"
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
      - trigger: "tap(language_label)"
        target: "MODAL_LANGUAGE_PICKER_SHEET"
      - trigger: "tap(customize_top_bar_label)"
        target: "DIALOG_CUSTOMIZE_TOP_BAR"
      - trigger: "tap(btn_reset_defaults)"
        target: "DIALOG_RESET_DEFAULTS"

  - id: "STATE_SHOT_TIMER"
    nav_key: "AppDestinations.ShotTimer"
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
      - trigger: "tap(history_button)"
        target: "STATE_SHOT_TIMER_HISTORY"

  - id: "STATE_SHOT_TIMER_HISTORY"
    nav_key: "AppDestinations.ShotTimerHistory"
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_SHOT_TIMER"

  - id: "STATE_HIT_FACTOR"
    nav_key: "AppDestinations.HitFactor"
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"

  - id: "STATE_SNIPER_HUD"
    nav_key: "AppDestinations.SniperMode"
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
      - trigger: "tap(open_sensors)"
        target: "SHEET_ATMOSPHERIC_SENSORS"
      - trigger: "tap(tactical_tools)"
        target: "SHEET_TACTICAL_TOOLS"
      - trigger: "tap(engagement_range_card)"
        target: "SHEET_RANGE_INPUT"

  - id: "SHEET_ATMOSPHERIC_SENSORS"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"

  - id: "SHEET_TACTICAL_TOOLS"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"
      - trigger: "tap(open_wez)"
        target: "SHEET_WEZ_SIMULATION"
      - trigger: "tap(open_milling)"
        target: "DIALOG_TARGET_MILLING"
      - trigger: "tap(open_truing)"
        target: "DIALOG_TRAJECTORY_TRUING"
      - trigger: "tap(open_mirage)"
        target: "DIALOG_MIRAGE_GUIDE"
      - trigger: "tap(open_reticle_picker)"
        target: "DIALOG_RETICLE_CHOOSER"

  - id: "SHEET_WEZ_SIMULATION"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"

  - id: "SHEET_RANGE_INPUT"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(btn_apply_distance) | tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"

  - id: "DIALOG_RETICLE_CHOOSER"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(reticle_item) | back_press"
        target: "STATE_SNIPER_HUD"

  - id: "DIALOG_TARGET_MILLING"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(btn_apply_distance) | back_press"
        target: "STATE_SNIPER_HUD"

  - id: "DIALOG_TRAJECTORY_TRUING"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(btn_apply_calibration) | back_press"
        target: "STATE_SNIPER_HUD"

  - id: "DIALOG_MIRAGE_GUIDE"
    parent: "STATE_SNIPER_HUD"
    transitions:
      - trigger: "tap(btn_dismiss) | back_press"
        target: "STATE_SNIPER_HUD"

```

---

## 7. Exterior Ballistics Data Flow & Parameter Precedence Architecture

The Ballistic Trajectory Table resolves its effective calculation parameters (`BallisticTrajectoryParams`) via [`ResolveBallisticTrajectoryParamsUseCase`](core/domain/src/main/java/com/eli/testai/domain/usecase/ResolveBallisticTrajectoryParamsUseCase.kt) coordinated by [`BallisticTrajectoryCoordinator`](feature/ballistics/impl/src/main/java/com/eli/testai/ui/ballistics/BallisticTrajectoryCoordinator.kt).

### 7.1 Parameter Source Precedence Order
When assembling effective parameters, the following strict hierarchy MUST be preserved:
1. **Manual User Overrides (`overrides: Set<ProfileOverride>`)**:
   - Any manual user interaction on the screen (preset selection, zero slider, velocity text edit, BC text edit, sight height, unit toggle) registers an explicit `ProfileOverride`. Overridden values ALWAYS take precedence over lower layers.
2. **Active Shooting Profile (`activeProfile: ShootingProfile?`)**:
   - If an active profile is selected and an attribute is NOT overridden, profile values take precedence.
   - Profile velocity conversion: `profile.velocityMps` respects `profile.velocityUnit` (direct m/s if `METERS_PER_SECOND`, converted via `UnitConverterUtil.fpsToMps` if `FEET_PER_SECOND`). If missing, <= 0, or outside `30..1524 m/s`, safely falls back to the matched preset default.
3. **Target Analysis Calibration (`calibration: TargetCalibration`)**:
   - When navigating from Target Analysis without an active profile, calibration data provides zero distance, caliber, riser height, and optic sight height.
   - Calibration velocity conversion: `calibration.metadata.velocityFps` MUST be interpreted according to `calibration.velocityUnit`. If `METERS_PER_SECOND`, value is in m/s directly; if `FEET_PER_SECOND`, convert via `UnitConverterUtil.fpsToMps`. If missing or outside `30..1524 m/s`, safely falls back to the matched preset default.
4. **Ammunition Trajectory Preset Defaults (`AmmoTrajectoryPreset.default()`)**:
   - Fallback baseline for all unconfigured or corrupted parameters.

---

## 8. Jetpack Compose Design System & Locale Invariants

### 8.1 Bidirectional State Synchronization (`BallisticUnitTextField`)
[`BallisticUnitTextField`](core/designsystem/src/main/java/com/eli/testai/core/designsystem/ui/components/BallisticUnitTextField.kt) manages bidirectional synchronization between an external canonical float (`canonicalValue`, typically SI/metric) and internal display text (`textInput`).
- **Initialization Invariant**: `textInput`, `lastEmittedCanonical`, and `lastIsMetric` MUST be initialized directly with the formatted value during initial composition:
  `var textInput by remember(externalResetKey) { mutableStateOf(formatDisplay(initialDisplayVal)) }`
  **NEVER** initialize with `""` and mutate state inside a `remember` block, as this triggers snapshot race conditions and renders error states on first frame.
- **External State Reconciliation**: Prop changes (`isMetric != lastIsMetric` or `canonicalValue != lastEmittedCanonical`) are reconciled synchronously in the composable body, avoiding asynchronous 1-frame flickers.
- **User Typing Protection**: When the user types into the field, `lastEmittedCanonical` stores the emitted canonical float. ViewModel echo updates (`canonicalValue == lastEmittedCanonical`) MUST NOT overwrite the user's active cursor or trailing decimal point.

### 8.2 Locale.US Enforcement for Numeric Inputs
- **Invariant**: All formatters for editable numerical inputs (`formatDisplay`, `bcInput`, velocity fields, grain fields) MUST explicitly specify `Locale.US` (`String.format(Locale.US, "%.0f", it)`).
- **Prohibition**: NEVER use `%.0f.format(it)` or `String.format("%.0f", it)` with default device locale. In locales with non-Latin numerals (e.g., Arabic `ar`, Persian `fa`), default formatting emits Eastern Arabic digits (`٣٠٥١`), which causes Kotlin's standard `toFloatOrNull()` to fail with `null` and immediately marks fields as invalid on start.

---

## 9. Agent Operational Best Practices & Token Efficiency Invariants

To prevent token waste, context window pollution, and compaction amnesia, all agents executing tasks in this codebase MUST strictly adhere to the following operational invariants:

### 9.1 Gradle Command Silencing & Targeted Execution
- **Quiet Mode**: When executing routine build or test tasks, agents MUST append `-q` (`--quiet`):
  `.\gradlew.bat <task> -q`
- **Targeted Test Classes**: Agents MUST NOT run entire test tasks across all modules when verifying a targeted change. Always specify the exact test class:
  `.\gradlew.bat :feature:ballistics:impl:testDebugUnitTest --tests "com.eli.testai.ui.ballistics.BallisticTableScreenTest" -q`
- **Test Failure Logging**: Root `build.gradle.kts` is pre-configured with `testLogging { events("failed", "standard_error"); exceptionFormat = FULL }`. When a test fails, the exact class, line, and assertion message are printed to console even with `-q`. Agents MUST NOT search for or read HTML test reports from disk.

### 9.2 Compact ADB UI Hierarchy Inspection
- **Prohibition**: Agents MUST NOT execute `adb exec-out uiautomator dump /dev/tty` or read raw UIAutomator XML files directly into context. Raw dumps contain 35–45 KB of layout wrappers and consume ~11,000 tokens per dump.
- **Enforced Helper**: Agents MUST execute the compact extraction script:
  `& .\scripts\agent\dump_ui.ps1`
  Or filter by pattern to consume < 30 tokens:
  `& .\scripts\agent\dump_ui.ps1 -Filter "Velocity"`

### 9.3 File Slicing Rule
- **Rule**: When inspecting code, agents MUST NOT view entire source files (>80 lines) into context if line numbers can be localized.
- **Workflow**: Run `grep_search(MatchPerLine=true)` to locate symbols, then call `view_file` with explicit `StartLine` and `EndLine` windows (<= 60 lines).

### 9.4 Subagent Research Isolation Gate
- **Rule**: When exploring unfamiliar architectural subsystems spanning >3 packages or >5 files, agents MUST invoke a `research` subagent via `invoke_subagent`.
- **Rationale**: The research subagent's temporary context absorbs the exploratory reading of dozens of files and returns a high-density 10-line architectural summary, preventing context compactions and preserving the primary conversation's token budget.

---

## 10. Task-to-Component Architecture Code Map

Direct reference for agents to immediately locate authoritative files without broad codebase search:

| Subsystem / Feature | Module Boundaries | Primary UI / ViewModel | Domain Use Cases & Utilities | Data & Persistence Entities |
| :--- | :--- | :--- | :--- | :--- |
| **Target Analysis & Photo Calibration** | `:feature:target:api`<br>`:feature:target:impl` | `TargetAnalysisScreen.kt`<br>`TargetCanvasOverlay.kt`<br>`TargetPerspectiveCropView.kt`<br>`TargetViewModel.kt` | `CalculateGroupDispersionUseCase.kt`<br>`ComputePerspectiveTransformUseCase.kt`<br>`CalculateOpticAdjustmentsUseCase.kt` | `TargetRepository.kt`<br>`TargetAnalysisEntity.kt`<br>`TargetGroupEntity.kt` |
| **Ballistic Trajectory Table** | `:feature:ballistics:api`<br>`:feature:ballistics:impl` | `BallisticTableScreen.kt`<br>`BallisticDataGrid.kt`<br>`BallisticTableViewModel.kt` | `CalculateBallisticTrajectoryUseCase.kt`<br>`ResolveBallisticTrajectoryParamsUseCase.kt` | `ActiveSessionRepository.kt`<br>`AmmoPresetRepository.kt` |
| **Profiles & Firearms (Favorites)** | `:feature:favorites:api`<br>`:feature:favorites:impl` | `FavoritesScreen.kt`<br>`AddProfileScreen.kt`<br>`FavoritesViewModel.kt` | `ObserveActiveProfileUseCase.kt`<br>`SaveShootingProfileUseCase.kt`<br>`DeleteShootingProfileUseCase.kt` | `ProfileRepository.kt`<br>`ShootingProfileEntity.kt` |
| **Shot Timer & Acoustic DSP** | `:feature:shottimer:api`<br>`:feature:shottimer:impl` | `ShotTimerScreen.kt`<br>`ShotTimerHistoryScreen.kt`<br>`ShotTimerViewModel.kt` | `StartAcousticDetectionUseCase.kt`<br>`ProcessAcousticBufferUseCase.kt`<br>`AcousticShotDetector.kt` | `ShotTimerRepository.kt`<br>`ShotTimerSessionEntity.kt`<br>`ShotRecordEntity.kt` |
| **Hit Factor Scoring** | `:feature:hitfactor:api`<br>`:feature:hitfactor:impl` | `HitFactorScreen.kt`<br>`HitFactorBreakEvenCard.kt`<br>`HitFactorViewModel.kt` | `CalculateHitFactorUseCase.kt`<br>`AnalyzeTacticalBreakEvenUseCase.kt` | In-memory session state |
| **Sniper Mode Tactical HUD** | `:feature:sniper:api`<br>`:feature:sniper:impl` | `SniperHudScreen.kt`<br>`ReticleCanvasView.kt`<br>`SniperHudLayouts.kt`<br>`SniperViewModel.kt` | `SniperBallisticsSolver.kt`<br>`SimulateWezHitProbabilityUseCase.kt`<br>`ValidateTrajectoryTruingUseCase.kt`<br>`CalculateSniperSolutionUseCase.kt` | `DeviceSensorRepository.kt`<br>`ActiveSessionRepository.kt` |
| **Settings & Global Preferences** | `:feature:settings:api`<br>`:feature:settings:impl` | `SettingsScreen.kt`<br>`SettingsViewModel.kt` | `UpdateUnitPreferencesUseCase.kt`<br>`GetUnitPreferencesUseCase.kt` | `UserSettingsRepository.kt`<br>Proto DataStore (`user_preferences.pb`) |
| **Core Shared Foundations** | `:core:common`<br>`:core:model`<br>`:core:domain`<br>`:core:data`<br>`:core:designsystem`<br>`:core:ui`<br>`:core:navigation` | Design system tokens, `BallisticUnitTextField.kt`, `BallisticSpecDialog.kt`, canvas math | 3DOF physics math, use cases, Result monads, repository interfaces | Room Database v9 (`target_analysis_database`), Proto DataStore, entity DAOs |
| **Application Host & DI Root** | `:app` | `MainActivity.kt`, `AppScreenNavigation.kt`, `AppNavigationDrawer.kt` | Top-level Koin DI assembly (`AppModule.kt`), intent deep link resolution | Navigation3 backstack scenes, Window insets, edge-to-edge |


---

## 11. Anti-Pattern & Trap Registry

Authoritative catalog of known environment, runtime, and architecture traps identified during operational audits:

| # | Trap / Anti-Pattern Name | Failure Mode & Symptoms | Correct Pattern / Operational Remedy |
| :-: | :--- | :--- | :--- |
| **1** | **PowerShell Binary Redirection Corruption** | `adb exec-out ... > temp.db` pipes standard output as text (UTF-16/UTF-8), corrupting binary SQLite file headers (`Error: file is not a database`). | Execute `& .\scripts\agent\query_db.ps1 -Query "..."` which uses `.NET ProcessStartInfo` and `BaseStream.CopyTo` to preserve raw binary stream integrity. |
| **2** | **Target Device SQLite3 Binary Absence** | `adb shell sqlite3` fails with `sqlite3: inaccessible or not found` on Google Play / production Android images. | Never call `sqlite3` inside the device shell. `query_db.ps1` pulls the database to a host scratch directory and queries it via host `platform-tools\sqlite3.exe`. |
| **3** | **Unfiltered Gradle Build/Test Flooding** | Running `.\gradlew test` emits thousands of build log lines, polluting context window (~10k tokens) and causing compaction amnesia. | Always use `& .\scripts\agent\run_test.ps1 -Class <ClassName> -q`. Test failures still print exact failed assertions. |
| **4** | **Unfiltered UIAutomator Dumps** | Running `adb exec-out uiautomator dump` or reading raw XML into context burns 11,000+ tokens per dump. | Always use `& .\scripts\agent\dump_ui.ps1 -Filter "<Keyword>"`. |
| **5** | **Direct Source Code Modification During Docs Phase** | Modifying `.kt` files during documentation auditing risks compilation regressions and violates task boundaries. | Enforce strict read-only mode on application source code during documentation/audit tasks. Only modify documentation and agent tooling scripts. |
| **6** | **Non-US Locale Numeric Formatting Crash** | `String.format("%.0f", x)` without `Locale.US` outputs Eastern Arabic digits (`٣٠٥١`) or commas in non-Latin locales, causing `toFloatOrNull()` to crash or return `null`. | Always enforce `Locale.US` in all editable numerical formatters: `String.format(Locale.US, "%.0f", it)`. |
| **7** | **Non-Convex Quadrilateral Perspective Crop** | Approving perspective crop with crossing/concave handles causes matrix inversion singularity or distorted images. | Validate that `quadrilateral.isConvex == true` before executing homography transformation. |
| **8** | **Bidirectional TextField Mutex Violation** | Mutating internal text inside `remember` blocks causes infinite composition loops or cursor jump bugs. | Initialize text input synchronously in `remember(key)` directly with canonical value; reconcile external changes without resetting cursor. |

