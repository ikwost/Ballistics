---
name: ballistic-table
description: >-
  Use when implementing, debugging, or modifying the Ballistic Trajectory Table,
  exterior ballistics simulation engine, distance drop table, ammo presets,
  or unit toggles.
---

# Ballistic Table

```yaml
metadata:
  modules: [":feature:ballistics:api", ":feature:ballistics:impl"]
  package: "com.eli.ballisticspec.feature.ballistics"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-006"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Integrate standard G1/G7 projectile drag equations using Runge-Kutta 4 (RK4) integration with explicit retardation tables and strict error tolerance."
  - "Execute all internal simulation math in standard SI units before formatting for presentation."
  - "Solve initial barrel launch angle to intersect optical Line of Sight at zero distance."
  - "Execute trajectory calculations exclusively on an injected CoroutineDispatcher token to guarantee hermetic testability."
  - "Dynamically assemble effective calculation parameters according to strict precedence rules (Overrides > Active Profile > Calibration > Presets)."
  - "Preserve meters per second directly; convert feet per second via UnitConverterUtil.fpsToMps based on calibration.velocityUnit."
  - "Define strict failure behaviors for zero-solve conditions (e.g., target beyond max projectile range or invalid velocity). Never silently fallback to presets if a firing solution is impossible."
NEVER:
  - "Execute trajectory integration on the UI main thread or hardcode Dispatchers.Default."
  - "Calculate scope turret zero adjustments without converting linear drop at range to angular scope clicks."
```

## STATE SHAPE
```yaml
states:
  STATE_BALLISTIC_TABLE:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(btn_column)"
        target: "MODAL_COLUMNS_BOTTOM_SHEET"
      - trigger: "tap(add_distance)"
        target: "DIALOG_ADD_CUSTOM_DISTANCE"

  MODAL_COLUMNS_BOTTOM_SHEET:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_BALLISTIC_TABLE"
      - trigger: "toggle(column_checkbox)"
        target: "STATE_BALLISTIC_TABLE"
        effect: "Adds or removes selected column from the data grid"

  DIALOG_ADD_CUSTOM_DISTANCE:
    transitions:
      - trigger: "tap(dismiss) | back_press"
        target: "STATE_BALLISTIC_TABLE"
      - trigger: "submit(custom_distance_value)"
        target: "STATE_BALLISTIC_TABLE"
        condition: "distance_value within valid range"
        effect: "Inserts custom range row into trajectory table"
```

## VIEW HIERARCHY
### Header & Actions (`BallisticTableHeader`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack to previous screen |
| `share_table` | `Share Table` | Generates formatted trajectory image/text share intent |

### Setup Card (`BallisticTableSetupCard`)
| Machine Identifier / Resource Key | Semantic Context | Input Mechanism / Backing Field | Format / Constraints | Error String Res |
| :--- | :--- | :--- | :--- | :--- |
| `unit_system` | `Unit System` | Segmented toggle (`state.params.unitSystem`) | `Imperial (yd, in, fps)` vs `Metric (m, cm, m/s)` | N/A |
| `zero_distance` | `Zero Distance` | Wheel/Dropdown picker (`state.params.zeroDistance`) | 10 to 3000 (yd or m) | `err_invalid_zero_distance_yards` / `err_invalid_zero_distance_meters` |
| `ammo_preset` | `Ammunition Preset` | Dropdown selector (`state.params.ammoPreset`) | 10+ standard trajectory presets | N/A |
| `riser_height` | `Scope Riser Height` | Dropdown selector (`state.params.riserHeightMeters`) | Mount height offset presets | N/A |
| `advanced_parameters` | `Advanced Parameters` | Collapsible section toggle | Velocity & G1 BC overrides | N/A |
| `muzzle_velocity` | `Muzzle Velocity` | `BaseTextField` (`state.params.muzzleVelocityMps`) | `Locale.US`, 0 decimals | `err_invalid_velocity_mps` |
| `ballistic_coefficient` | `Ballistic Coefficient` | `BallisticSpecTextField` (`state.params.ballisticCoefficientG1`) | `Locale.US`, 3 decimals | `err_invalid_bc` |

### Custom Distance Controls (`BallisticCustomDistanceSection`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `add_distance` | `Range` | Opens custom distance input dialog |
| `btn_column` | `Column` | Opens Add/Remove Columns bottom sheet |
| `cd_remove_custom_distance` | `Remove Custom Distance` | Deletes user-added range row |

### Data Grid Columns (`BallisticDataGrid`)
| Column Identifier | Header Label | Unit Options (Tap to Toggle) |
| :--- | :--- | :--- |
| `col_distance` | `RANGE` | `yd` / `m` |
| `col_elevation` | `DROP` | `in` / `cm` / `MOA` / `MIL` |
| `col_scope` | `SCOPE` | `1/4 MOA Clicks` / `0.1 MIL Clicks` |
| `col_velocity` | `VELOCITY` | `fps` / `m/s` |
| `col_energy` | `ENERGY` | `ft-lbs` / `Joules` |
| `col_time` | `TIME` | `ms` |

## VALIDATION SCHEMAS
```yaml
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
```

## PHYSICS & MATH
```yaml
equations:
  - id: "G1_G7_Drag"
    formula: "a_drag = -(k_drag / BC) * ||v|| * v, a_gravity = [0, -g]. Must use explicit G1 or G7 retardation tables."
  - id: "Bore_Angle"
    formula: "Solve theta_bore such that y=0 at x=zeroDistanceMeters"
  - id: "Sight_Height"
    formula: "h_sight = h_platform_base + h_riser_mount"
  - id: "Angular_Deviation"
    formula: "alpha = arctan(y/x)"
```

## PRECEDENCE ARCHITECTURE
```yaml
flow:
  - id: "ResolveBallisticTrajectoryParamsUseCase"
    precedence:
      1: "Manual User Overrides (ProfileOverride)"
      2: "Active Shooting Profile (ShootingProfile?)"
      3: "Target Analysis Calibration (TargetCalibration)"
      4: "Ammunition Trajectory Preset Defaults (AmmoTrajectoryPreset.default())"
```






## REFERENCES
- [ adr-006-rationale.md ](./references/adr-006-rationale.md)

