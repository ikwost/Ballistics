---
name: target-analysis
description: >-
  Use when implementing, debugging, or modifying the Target Analysis
  screen, canvas calibration, shot marking, perspective crop, or group
  dispersion statistics.
---

# Target Analysis

```yaml
metadata:
  modules: [":feature:target:api", ":feature:target:impl"]
  package: "com.eli.ballisticspec.feature.target"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-005"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Store all domain coordinates (pure Kotlin `data class Point(val x: Float, val y: Float)`, calibrationPoint1, calibrationPoint2, aimPoint, TargetImpact.x/y) strictly in Normalized Image Coordinate Space ranging from (0.0, 0.0) to (1.0, 1.0)."
  - "Separate Transform Gestures (pan, pinch-zoom) from Action Gestures (tap-to-place, drag-to-reposition)."
  - "Hold Transform Gestures entirely locally within the Compose UI layer. They MUST completely bypass the ViewModel onAction MVI loop to maintain 60fps."
  - "Evaluate canvas bounds, zoom scale, and active analysis mode dynamically via lambda suppliers to prevent stale closure bugs."
  - "Use canvas-space Euclidean distance with a touch slop radius for Euclidean Hit-Testing."
  - "Crop transition must check isConvex && isOrdered && area > minArea && !matrix.isSingular() in the transition guard. Saving target session to Room DB must route through a use case. Hardware stateholders (ScannerManager) must be pure Kotlin and use an injected scanner/crop port with Android/ML Kit implementations outside the pure module. Validate strictly convex polygon via vector cross-products of all 4 consecutive edges before executing homography crop."
NEVER:
  - "Store touch coordinates in raw device pixels or Compose Dp."
  - "Allow perspective document scanning with non-convex quadrilaterals."
  - "Use Android framework classes (like android.graphics.PointF or RectF) inside the domain or core data models."
  - "Assume raw canvas coordinates match image coordinates without explicitly applying EXIF rotation, scale, crop, and homography normalization matrices."
  - "Calculate convex hulls without minimum-area constraints, ordered vertices, and singular-matrix thresholds."
```

## STATE SHAPE
```yaml
states:
  STATE_TARGET_ANALYSIS:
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

  STATE_CROP_OVERLAY:
    transitions:
      - trigger: "tap(cd_target_approve_scan)"
        target: "STATE_TARGET_ANALYSIS"
        condition: "quadrilateral.isConvex && isOrdered && area > minArea && !matrix.isSingular() == true"
      - trigger: "tap(cd_target_discard_scan) | back_press"
        target: "STATE_TARGET_ANALYSIS"

external_states:
  - id: "STATE_BALLISTIC_TABLE"
    owning_skill: "ballistic-table"
    deep_link: "app://ballistics"
  - id: "STATE_FAVORITES"
    owning_skill: "favorites-profiles"
    deep_link: "app://favorites"
  - id: "STATE_SETTINGS"
    owning_skill: "settings-prefs"
    deep_link: "app://settings"
  - id: "EXTERNAL_MLKIT_SCANNER"
    owning_skill: "N/A (Android System)"
    note: "Google ML Kit Document Scanner intent — external to app navigation graph"
```

## VIEW HIERARCHY
### Top App Bar (`TargetAnalysisTopBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `menu_navigation` | `Navigation` | Opens Navigation Drawer |
| `more_options` | `More Options` | Opens TopBar overflow dropdown menu |
| `target_photo_cd` | `Target photo options` | Shortcut 1 (default): Opens Photo selection sheet |
| `ballistic_table_title` | `Ballistic Trajectory Table` | Shortcut 2 (default): Navigates to Ballistic Table |
| `toggle_grid_cd` | `Toggle target grid overlay` | Shortcut 3 (default): Toggles grid display |
| `save_target_session` | `Save Target Session` | Saves analysis record to Room DB |

### Mode Segmented Row (`BallisticAnalysisModeSegmentedRow`)
| Machine Identifier / Resource Key | Semantic Context | Action / State Change |
| :--- | :--- | :--- |
| `mode_calibrate` | `1. Calibrate` | Enters Scale Calibration mode |
| `mode_aim_point` | `2. Aim Point` | Enters Point of Aim (POA) mode |
| `mode_mark_shots` | `3. Mark Shots` | Enters Bullet Hole Marking mode |

### Multi-Group Tab Bar (`MultiGroupTabBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `group_tab_{groupId}` | `Group {Name}` | Switches active shot group |
| `cd_target_add_group` | `Add Group` | Creates and activates a new shot group |

### Canvas Action Sidebar (`TargetCanvasActionSidebar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `cd_target_undo_back` | `Undo / Back` | Reverts last placed impact or calibration point |
| `cd_target_zoom_in` | `Zoom In` | Increases canvas zoom magnification |
| `cd_target_zoom_out` | `Zoom Out` | Decreases canvas zoom magnification |
| `cd_target_rotate_90` | `Rotate Photo 90°` |  Rotates target image 90 degrees clockwise |
| `cd_target_manual_crop` | `Manual Crop & Perspective` | Toggles perspective distortion quadrilateral editor |
| `cd_target_reset_zoom` | `Reset Zoom` | Resets zoom factor and pans back to center |
| `cd_target_toggle_info` | `Toggle Bottom Info View` | Toggles Group Statistics floating card visibility |

### Scanner Perspective Controls (`TargetCanvasScannerControls`)
| Machine Identifier / Resource Key | Semantic Context | Action / Preconditions |
| :--- | :--- | :--- |
| `cd_target_discard_scan` | `Discard Scan` | Cancels crop and restores previous image |
| `cd_target_approve_scan` | `Approve Scan & Crop` | Executes homography crop (Requires strictly convex quadrilateral) |

### Group Statistics Card (`TargetGroupStatsCard`)
Floating overlay displaying calculated dispersion metrics, digital coaching, and zeroing presets:
- **Dual Presentation Modes**:
  - **Collapsed (`CompactMiniHudRow`)**: Default non-intrusive bottom HUD pill with glanceable elevation/windage click pills and extreme spread MOA summary. Tapping expands to the full sheet.
  - **Expanded (`AnimatedVisibility`)**: Full tactical zeroing sheet constrained to `Modifier.heightIn(max = 390.dp).verticalScroll(rememberScrollState())` to prevent navigation bar clipping.
- **Interactive Turret Increment (`TurretIncrementBottomSheet`)**: Tapping the turret increment tag opens a bottom sheet to switch between 1/4 MOA, 1/2 MOA, 1/8 MOA, 0.1 MIL, etc.
- **Group Row Conditional Visibility**: Group color indicator and title are hidden when `showGroupRow == false` (if user has not toggled the multi-group row).
- **Decoupled MPI vs POA Offsets (`DiagnosticMpiOffsetRow`)**: Displays separate, bounded badges for Y (elevation) and X (windage) offsets to eliminate text collisions.
- **Dynamic Dial Adaptations (`TurretDialTile`)**: Adapts for scope turrets or AR-15 A2 iron sights with vector directional icons and clean rotational guidance.

## VALIDATION SCHEMAS
```yaml
calibration:
  reference_length:
    type: "float"
    min: 0.01
    max: 500.0
  points_required: 2
```

## FORBIDDEN PATTERNS
```yaml
traps:
  - id: "TRAP_007"
    trigger: "Non-Convex Quadrilateral Perspective Crop"
    symptom: "Approving perspective crop with crossing/concave handles causes matrix inversion singularity or distorted images."
    remedy: "Validate that quadrilateral.isConvex && isOrdered && area > minArea && !matrix.isSingular() == true before executing homography transformation."
```
## AUTOMATION & GESTURE INVARIANTS

### Stepper State Machine & Precondition Guards
Target Analysis enforces a strict sequential state progression. Direct tab navigation to downstream steps is rejected by the domain use case (`ValidateAnalysisModeTransitionUseCase`):

1. **Step 1: Calibration (`AnalysisMode.CALIBRATE_SCALE`)**:
   - Requires 2 distinct reference markers placed on the canvas (`referenceP1` and `referenceP2`).
   - Tapping "2. Aim Point" or "3. Mark Shots" before scale is calibrated triggers `AppSnackbar.Target.CalibrateScaleFirst` and is discarded.
   - Forward Transition: Tap `Next: Aim Point` (`dump_ui.ps1 -Filter "Next: Aim Point"`).

2. **Step 2: Aim Point (`AnalysisMode.SET_AIM_POINT`)**:
   - Requires placing 1 Point of Aim (`activeGroup.aimPoint`).
   - Tapping "3. Mark Shots" before POA is placed triggers `AppSnackbar.Target.SetAimPointFirst` and is discarded.
   - Forward Transition: Tap `Next: Mark Shots` (`dump_ui.ps1 -Filter "Next: Mark Shots"`).

3. **Step 3: Shot Marking (`AnalysisMode.MARK_IMPACTS`)**:
   - Requires placing >= 1 bullet hole (`POI`).
   - Group dispersion statistics and turret elevation/windage click hints activate on `shots.size >= 1`.

---

### Canvas Euclidean Hit-Testing & Pointer Deduplication
The canvas pointer detector in `TargetCanvasGestureHandler.kt` evaluates Euclidean distance against existing markers using `TargetZoomMetrics`:
- `handleHitRadius = (72f / zoomScale).coerceAtLeast(32f)` pixels.
- **Hit-Test Trapping**: Touching within `handleHitRadius` of any existing marker activates drag-repositioning (`dragImpactIndex = hitIdx`) and suppresses `onTap` event emission.
- **Placing Concentric / Zeroed Shots**: When simulating zeroed shot clusters via automated taps, subsequent POI taps must be offset by > `handleHitRadius + 5px` (~77px at 1.0x zoom) to register as distinct shots rather than selecting the first shot.

---

### System PhotoPicker Navigation (Pixel 10 Pro XL / 1344 x 2992)
When loading photos through the Android system PhotoPicker:
1. Tap `Add Target Photo` -> `Gallery` (`[160, 2220][640, 2330]`).
2. In PhotoPicker modal, tapping a thumbnail marks it as selected (`Preview` state).
3. To confirm selection, tap the bottom-right **`Done`** pill at `[1014, 2715][1270, 2820]` (center `x=1142, y=2767`). Do NOT tap below `x=900` as this toggles the non-confirming "Preview" button.

## REFERENCES
- [ adr-005-rationale.md ](./references/adr-005-rationale.md)

