# Unit System Specification & Operational Guide

`yaml
schema_version: "1.0.0"
document_type: "System Specification & Architecture Reference"
subsystem: "Unit System, Preferences, and Multi-Dimension Conversions"
status: "Active / SSOT Canonical"
last_updated: "2026-08-28"
`

---

## 1. Overview & Core Philosophy

BallisticSpec uses a **4-Dimensional Orthogonal Unit System** with a **Single Source of Truth (Proto DataStore)**.

Unlike legacy architectures that treat units as a monolithic isMetric: Boolean flag, BallisticSpec decouples measurement units into four independent physical dimensions. This allows shooters to configure hybrid setups (e.g., Metric distance with Imperial scope clicks or Imperial bullet diameters) without unexpected side effects.

`	ext
                      â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
                      â”‚      UnitPreferences (Domain Model)     â”‚
                      â”œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¤
                      â”‚ â€¢ scaleUnit:       INCHES | CENTIMETERS â”‚
                      â”‚ â€¢ distanceUnit:    YARDS | METERS       â”‚
                      â”‚ â€¢ turretIncrement: MOA (1/4, 1/2) | MIL â”‚
                      â”‚ â€¢ velocityUnit:    FPS | M/S            â”‚
                      â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
`

---

## 2. Proto DataStore SSOT & Reactive Synchronization

Whenever a global unit change occurs, the UserSettingsRepository (Proto DataStore) MUST be updated as the sole SSOT. Active session states update reactively via Flow emissions, eliminating triple-writes.

`	ext
                             â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
                             â”‚ UpdateUnitPreferencesUseCase  â”‚
                             â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
                                             â”‚
                                             â–¼
                                   â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
                                   â”‚ UserSettingsRepo â”‚
                                   â”‚ (Proto DataStore)â”‚
                                   â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
`

### The Single SSOT
1. **UserSettingsRepository (Proto DataStore):** Global user preferences on disk.

> [!IMPORTANT]
> **No ViewModel or Repository is permitted to mutate unit preferences in isolation or use in-memory caches.**
> Always route unit updates through UpdateUnitPreferencesUseCase which writes directly to Proto DataStore.

---

## 3. Four Orthogonal Dimensions

| Dimension | Domain Enum | Values | Affected UI Components & Calculations |
| :--- | :--- | :--- | :--- |
| **Scale Unit** | MeasurementUnit | INCHES ("in"), CENTIMETERS ("cm") | â€¢ Reference scale length selector (PresetScaleLengthsInches vs PresetScaleLengthsCm)<br>â€¢ Scale length formatting (1.0", 2.5 cm)<br>â€¢ Canvas physical grid spacing (drawPhysicalTargetGrid)<br>â€¢ Instruction banner (ModeInstructionBanner)<br>â€¢ Group dispersion linear spread (ShotGroupResult.extremeSpreadInches / extremeSpreadCm) |
| **Distance Unit** | DistanceUnit | YARDS ("yd"), METERS ("m") | â€¢ Target distance parameter chip (label_target_distance)<br>â€¢ Zero distance parameter chip (optic_zero_distance)<br>â€¢ Range labels in dropdown presets (100 yd, 50 m)<br>â€¢ Ballistics Trajectory step ranges |
| **Turret Increment** | TurretIncrement | MOA_QUARTER (0.25 MOA),<br>MOA_HALF (0.5 MOA),<br>MOA_EIGHTH (0.125 MOA),<br>MIL_TENTH (0.1 MIL),<br>MIL_HALF_TENTH (0.05 MIL) | â€¢ Turret clicks dropdown in Target Analysis (label_turret_clicks)<br>â€¢ Group Statistics Card turret correction (UP/DOWN/LEFT/RIGHT clicks calculation)<br>â€¢ Ballistics Drop Table scope click column |
| **Velocity Unit** | VelocityUnit | FEET_PER_SECOND ("fps"),<br>METERS_PER_SECOND ("m/s") | â€¢ Profile muzzle velocity input field<br>â€¢ Trajectory simulation velocity column<br>â€¢ Energy calculation basis |

---

## 4. Complete Application Use Cases & Behaviors

`mermaid
flowchart TD
    subgraph S1["Settings Screen"]
        U1["Apply Global Unit Preset (Imperial / Metric)"]
        U2["Change Target Scale Unit (in / cm)"]
        U3["Change Target Range Unit (yd / m)"]
        U4["Change Turret Unit (MOA / MIL)"]
        U5["Change Velocity Unit (fps / m/s)"]
        U6["Reset Settings to Defaults"]
    end

    subgraph S2["Target Screen"]
        T1["Toggle Unit Button (IN / CM)"]
        T2["Toggle Distance Unit (YD / M)"]
        T3["Change Turret Increment (1/4 MOA / 0.1 MIL)"]
        T4["Set Reference Length (0.5, 1.0, 2.5, ...)"]
        T5["Canvas Placement & Group Calculations"]
    end

    subgraph S3["Favorites / Profiles"]
        F1["Select Active Profile"]
        F2["Create / Edit Profile"]
    end

    subgraph S4["Ballistics Table"]
        B1["Local Unit Toggle (Isolated)"]
    end

    subgraph S5["Sniper Mode Tactical HUD"]
        SN1["Passive Unit Observation (isMetricDistance, TurretIncrement)"]
    end

    U1 & U2 & U3 & U4 & U5 & U6 --> UUP["UpdateUnitPreferencesUseCase"]
    T1 & T2 & T3 --> UUP
    F1 --> SAP["SelectActiveProfileUseCase"]
    UUP --> SSOT["UserSettingsRepository SSOT Synchronized"]
    SSOT --> TDSH["TargetDomainStateHolder (Reactive Stream)"]
    SSOT --> SN1
    TDSH --> T5
    B1 -.->|"Isolated Override (No Global Side Effects)"| BTO["BallisticTransientState"]
`

### Case 1: Changing Units from Settings Screen
1. **User Action:**
   - User goes to **Settings** â†’ changes **Target Scale Unit** (Inches â†” Centimeters) or selects a **Global Unit System Preset** (Imperial â†” Metric).
2. **Execution Flow:**
   - SettingsViewModel invokes ChangeTargetMeasurementUnitUseCase or ApplyUnitSystemPresetUseCase.
   - UpdateUnitPreferencesUseCase updates UserSettingsRepository.
3. **Target Screen Reactivity:**
   - TargetDomainStateHolder receives updated unitSettingsFlow and ctiveProfileFlow.
   - aseCalibration updates unit, distanceUnit, and elocityUnit.
   - In BallisticParametersRow:
     - The Length chip displays the new unit (e.g., 1.0 cm instead of 1.0").
     - The Dropdown options switch between PresetScaleLengthsInches and PresetScaleLengthsCm.
   - In ModeInstructionBanner:
     - Calibration length banner formats with cm or in.
   - In TargetGridDrawer:
     - Grid lines dynamically adapt to the physical scale of the selected unit.

---

### Case 2: Changing Units Directly on Target Screen
1. **User Action:**
   - User taps the IN / CM button in CALIBRATE_SCALE mode or the YD / M button in SET_AIM_POINT mode.
2. **Execution Flow:**
   - TargetAnalysisScreen dispatches TargetAnalysisUiAction.SelectUnit or SelectDistanceUnit.
   - TargetAnalysisViewModel invokes the domain use case, updating the SSOT via UpdateUnitPreferencesUseCase.
   - All subscribed flows update reactively.

---

### Case 3: Selecting or Switching an Active Profile
1. **User Action:**
   - User navigates to **Favorites** and taps a saved profile card (or changes active profile).
2. **Execution Flow:**
   - SelectActiveProfileUseCase is invoked with the selected profile.
   - The profile's exact unitPreferences (scaleUnit, distanceUnit, 	urretIncrement, elocityUnit) are synchronized to UserSettingsRepository.
   - TargetDomainStateHolder detects the new profile instance (ctiveProfile != lastAppliedProfile), applies firearm-specific geometry (gun type, caliber, distance, riser height, sight-to-bore offset) to calibration, and synchronizes units.

---

### Case 4: Ballistics Trajectory Table Local Isolation Rule
1. **User Action:**
   - User navigates to **Ballistic Trajectory Table** and toggles between Imperial and Metric in the setup card, or taps individual column headers (e.g., DROP: in -> cm -> MOA -> MIL).
2. **Isolation Guarantee:**
   - **Local Only:** Changes in BallisticTableViewModel are stored in BallisticTransientState and tracked via ProfileOverride.UNIT_SYSTEM.
   - **Zero Side Effects:** The Ballistics Table **MUST NEVER** call UpdateUnitPreferencesUseCase or UserSettingsRepository.updateSettings.
   - Navigating back to the Target screen or Settings screen leaves global units completely unchanged.

---

### Case 5: Observing Units in Sniper Mode Tactical HUD
1. **User Action:**
   - User navigates to **Sniper Mode**.
2. **Execution Flow:**
   - SniperViewModel observes UserSettingsRepository.userSettings directly:
     _uiState.update { it.copy(isMetric = settings.unitPreferences.isMetricDistance) }
   - Simultaneously observes observeActiveProfileUseCase() to extract 	urretIncrement (1/4 MOA,  .1 MIL), zero distance (converting yards to meters when needed), and velocity.
3. **Sniper HUD Reactivity:**
   - Distance readouts, slider bounds, and quick steppers dynamically render in meters (m) or yards (yd).
   - Turret click indicators reflect active profile's TurretIncrement.
   - Atmospheric temperature and barometric pressure adapt to selected metric/imperial scale (Â°C vs Â°F, hPa vs inHg).
   - Sniper Mode acts as a pure passive consumerâ€”it **NEVER** dispatches mutations to the global unit system, ensuring zero unintended side effects.

---

## 5. Preset Values & Conversion Math Reference

### Scale Length Presets
`kotlin
private val PresetScaleLengthsInches = persistentListOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f)
private val PresetScaleLengthsCm     = persistentListOf(1.0f, 2.0f, 2.5f, 5.0f, 10.0f)
`

### Distance Presets
`kotlin
private val PresetDistances     = persistentListOf(10f, 25f, 50f, 100f, 200f, 300f, 500f)
private val PresetZeroDistances = persistentListOf(25f, 50f, 100f, 200f, 300f, 500f)
`

### Physical Conversion Factors
- 1 in = 2.54 cm = 25.4 mm
- 1 yd = 0.9144 m
- 1 m = 1.09361 yd
- 1 MOA = tan(1/60 deg) * 100 yd * 36 â‰ˆ 1.04719755 in at 100 yd
- 1 MIL = 0.001 rad â‰ˆ 3.43775 MOA = 10 cm at 100 m

---

## 6. Rules & Checklists for AI Agents and Contributors

1. **Always route unit updates through UpdateUnitPreferencesUseCase:**
   `kotlin
   // CORRECT:
   useCases.changeTargetMeasurementUnit(action.unit)
   
   // INCORRECT: Never mutate userSettings directly for unit changes
   userSettingsRepository.updateSettings { it.copy(scaleUnit = action.unit) }
   `

2. **Never break dimension orthogonality:**
   - Changing elocityUnit must not modify scaleUnit, distanceUnit, or 	urretIncrement.
   - Changing scaleUnit must not modify distanceUnit.

3. **In State Holders & ViewModels, observe reactive flows:**
   - In TargetDomainStateHolder, combine domainState, ctiveProfileFlow, and unitSettingsFlow.
   - Do not rely on static one-time snapshots for unit formatting.

4. **Verify changes with the Invariant Contract Test Suite:**
   - Always run ./gradlew test to execute UnitSystemInvariantsIntegrationTest.kt before finalizing any changes.
## 6. SI Unit Normalization Invariant
**CRITICAL:** All :core:data (Room DB entities) and :core:domain (physics solvers, 3DOF RK4) MUST store and compute values strictly in standard SI base units (Meters, Radians, Kilograms, m/s). The Orthogonal Unit System (Yards, MOA, Inches) is strictly a Presentation Layer (UI) projection. Mixed-unit storage in the database is strictly prohibited to prevent physics engine math explosions.

## 6. SI Unit Normalization Invariant
**CRITICAL:** All :core:data (Room DB entities) and :core:domain (physics solvers, 3DOF RK4) MUST store and compute values strictly in standard SI base units (Meters, Radians, Kilograms, m/s). The Orthogonal Unit System (Yards, MOA, Inches) is strictly a Presentation Layer (UI) projection. Mixed-unit storage in the database is strictly prohibited to prevent physics engine math explosions.
