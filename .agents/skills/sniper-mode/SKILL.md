---
name: sniper-mode
description: >-
  Use when implementing, debugging, or modifying the Sniper Mode tactical HUD,
  3DOF ballistic solver, vector reticle rendering, environmental sensors, WEZ Monte
  Carlo simulation, or trajectory truing.
---

# Sniper Mode

```yaml
metadata:
  modules: [":feature:sniper:api", ":feature:sniper:impl"]
  package: "com.eli.ballisticspec.feature.sniper"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-010"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Implement 3-degree-of-freedom point-mass numerical integration using piecewise linear interpolation. Enforce strict G1-vs-G7 selection based on the active profile."
  - "Calculate ambient moist air density using dry air pressure and saturation water vapor pressure."
  - "Dynamically compensate muzzle velocity for propellant temperature coefficients."
  - "Correct for rifle cant error, translating axial tilt into coupled elevation drop and lateral windage deflection."
  - "Identify transonic state (Supersonic, Transonic, Subsonic) and issue UI warnings when velocity enters the destabilization corridor (Mach 0.9 - 1.2)."
  - "Execute Weapon Employment Zone (WEZ) Monte Carlo with N=1000 iterations to evaluate hit probability."
  - "Offload intensive 3DOF and Monte Carlo calculations strictly to an injected CoroutineDispatcher token. Never hardcode Dispatchers.Default."
  - "Model uncertainty with defined Normal distributions (mean=0, stdDev=0.1 MIL for wind/15 fps for velocity), bounds/correlation, simulation runs minimum 100 samples up to 1000, converging early only if delta < 0.1%, and confidence-interval interpretation. Set explicit convergence criteria for Monte Carlo. Require deterministic pseudorandom seeds for all Monte Carlo weapon employment zone (WEZ) simulations to ensure testability."
NEVER:
  - "Run Monte Carlo simulations or 3DOF numerical integration on the main UI thread."
  - "Assume standard atmosphere without accounting for station pressure, temperature, and relative humidity."
```

## STATE SHAPE
```yaml
states:
  STATE_SNIPER_HUD:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(open_sensors)"
        target: "SHEET_ATMOSPHERIC_SENSORS"
      - trigger: "tap(tactical_tools)"
        target: "SHEET_TACTICAL_TOOLS"
      - trigger: "tap(engagement_range_card)"
        target: "SHEET_RANGE_INPUT"

  SHEET_ATMOSPHERIC_SENSORS:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"

  SHEET_TACTICAL_TOOLS:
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

  SHEET_WEZ_SIMULATION:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"

  SHEET_RANGE_INPUT:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"
      - trigger: "submit(range_value)"
        target: "STATE_SNIPER_HUD"

  DIALOG_TARGET_MILLING:
    transitions:
      - trigger: "tap(dismiss) | back_press"
        target: "SHEET_TACTICAL_TOOLS"
      - trigger: "submit(milling_result)"
        target: "STATE_SNIPER_HUD"

  DIALOG_TRAJECTORY_TRUING:
    transitions:
      - trigger: "tap(dismiss) | back_press"
        target: "SHEET_TACTICAL_TOOLS"
      - trigger: "submit(truing_result)"
        target: "STATE_SNIPER_HUD"

  DIALOG_MIRAGE_GUIDE:
    transitions:
      - trigger: "tap(dismiss) | back_press"
        target: "SHEET_TACTICAL_TOOLS"

  DIALOG_RETICLE_CHOOSER:
    transitions:
      - trigger: "tap(dismiss) | back_press"
        target: "SHEET_TACTICAL_TOOLS"
      - trigger: "select(reticle)"
        target: "STATE_SNIPER_HUD"
```

## VIEW HIERARCHY
### Top App Bar (`SniperHudTopAppBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `menu_navigation` | `Navigation Menu` / `Back` | Opens Navigation Drawer or pops backstack |
| `toggle_night_vision` | `Toggle Night Vision Mode` | Toggles red-monochrome night vision palette |
| `open_sensors` | `Sensors & Weather` | Opens AtmosphericSensorSheet |
| `tactical_tools` | `Tactical Mission Tools` | Opens TacticalToolsBottomSheet |

### Sticky Tactical Header (`StickyTacticalHudHeader`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `stage_timer_toggle` | `Start Stage Timer` / `Pause Stage Timer` | Starts or pauses PRS match countdown timer |
| `stage_timer_reset` | `Reset Stage Timer` | Resets stage countdown timer to default (90s) |
| `stage_target_chip_{id}` | `{Target Name}` | Switches active stage target card |

### Tactical HUD Controls & Dials
| Component / Identifier | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `mode_scope_reticle` | `Scope Reticle` | Switches main view to vector reticle canvas |
| `mode_range_card` | `Range Card` | Switches main view to multi-target range card |
| `engagement_range_card` | `Engagement Distance` | Slider and micro-steppers. Tap opens `RangeInputBottomSheet` |
| `wind_rose_dial` | `Wind Direction & Velocity` | Touch dial for wind direction and speed slider |
| `turret_elevation_readout` | `Elevation Correction` | Scope adjustment in MIL/MOA and turret clicks |
| `turret_windage_readout` | `Windage Correction` | Scope adjustment in MIL/MOA and turret clicks |
| `reticle_canvas_view` | `Scope Reticle Canvas` | Interactive vector reticle with dynamic POA holdover dot and cant indicator |

## VALIDATION SCHEMAS
```yaml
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
```

## PHYSICS & MATH
```yaml
equations:
  - id: "Aerodynamic_Drag"
    formula: "a_d = -0.5 * rho * ((v^2 * pi * d^2) / (4 * m)) * (Cd / i_d)"
  - id: "Moist_Air_Density"
    formula: "rho = (Pd * Md + Pv * Mv) / (R * Tk)"
  - id: "Powder_Temp_Sensitivity"
    formula: "V(T) = V_zero + alpha_T * (T_ambient - T_zero)"
  - id: "Cant_Correction"
    formula: "Delta Elev = Elev_true * (1 - cos(theta_cant)), Delta Wind = Elev_true * sin(theta_cant)"
  - id: "Target_Milling"
    formula: "Distance = (Target Dimension * 10) / Milled Angle (MIL)"
```











## REFERENCES
- [ adr-010-rationale.md ](./references/adr-010-rationale.md)

