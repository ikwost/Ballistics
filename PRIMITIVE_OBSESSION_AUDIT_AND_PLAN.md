# Code Quality Audit & Refactoring Plan: Primitive Obsession, Boolean Flags, and Pseudo-Enums

> **Auditor**: Code Quality & Architecture Inspector  
> **Target Project**: BallisticSpec (`core/*`, `feature/*`, `app`)  
> **Date**: October 2026  
> **Scope**: Complete codebase scan for boolean unit toggles, primitive obsession in state/modes, magic numbers in UI composables, string-based dispatch, and duplicated UI selector boilerplate.

---

## 1. Executive Summary & Audit Metrics

An exhaustive static and semantic audit was performed across all 743 Kotlin source files in the BallisticSpec workspace. The audit identified pervasive architectural anti-patterns where:
1. **Raw boolean flags** are used to toggle physical units (`isMilUnit`, `isMetric`, `isVelocityMps`, `isMps`, `isMilOptic`) despite strongly typed domain enums already existing in [`core/model`](core/model/src/main/java/com/eli/ballisticspec/core/model).
2. **Primitive obsession** is used for state/mode representations (`isCustom`, `isCustomRifle`, `isFirstFocalPlane`, `isCircular`, `isHuntingVital`, `isElevationConfirmed`, `isWindageConfirmed`).
3. **Magic ballistic constants** (e.g. `34.3775`, `10.0`, `3.43775f`) are hardcoded directly within UI composables and layout calculations instead of being encapsulated in domain utility classes or enum properties.
4. **Strings are used as pseudo-enums** with loose `when (string)` dispatch across module boundaries (e.g., turret directions `"UP"`, `"DOWN"`, `"R"`, `"L"`; target preset IDs `"ipsc_full"`, `"gong_12"`; WEZ miss factors `"wez_variance_wind"`; and whole domain models like [`ShootingProfile`](core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt) where 10+ enum attributes are stored as `String`).
5. **UI selector boilerplate** with hardcoded inverted booleans (`selected = flag` and `selected = !flag`) instead of iterating over enum entry collections.

### Audit Summary Statistics

| Category | Finding Count | High Severity | Medium Severity | Low Severity |
| :--- | :---: | :---: | :---: | :---: |
| **1. Boolean Flags for Units / Systems** | 12 | 6 | 4 | 2 |
| **2. Primitive Obsession in Modes & States** | 7 | 4 | 2 | 1 |
| **3. Magic Ballistic & Stadiametric Math in UI** | 5 | 4 | 1 | 0 |
| **4. Strings as Enums (Pseudo-Enums & String Dispatch)** | 6 | 5 | 1 | 0 |
| **5. Duplicated FilterChip / UI Selector Inversion Boilerplate** | 4 | 1 | 3 | 0 |
| **Total Findings** | **34** | **20** | **11** | **3** |

---

## 2. Cross-Module Architectural Fragmentation

During the audit, three critical cross-module architectural inconsistencies were uncovered:

```
                                  TURRET DIRECTION FRAGMENTATION
                                  
   [:core:model]                           [:feature:sniper]                     [:feature:target]
VerticalDirection (UP, DOWN)      ----->   String: "UP", "DOWN"        ----->   TurretDirection (UP, DOWN,
HorizontalDirection (RIGHT, LEFT) ----->   String: "R", "L"                     RIGHT, LEFT, NONE)
```

1. **Turret Direction Triple-Definition**:
   - [`AdvancedProfileModels.kt`](core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt#L19-L42): Declares `@Serializable enum class VerticalDirection { UP, DOWN }` and `@Serializable enum class HorizontalDirection { RIGHT, LEFT }`.
   - [`feature/sniper`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudText.kt#L16-L26): Ignores those enums and stores raw `String = "UP"` / `"DOWN"` and `"R"` / `"L"` in [`SniperFiringSolution`](core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt#L187-L188), and matches them with `when (direction) { "UP" -> ... }` and `when (direction) { "R" -> ... }`.
   - [`feature/target`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TurretDialTile.kt#L57-L63): Declares its own private enum `enum class TurretDirection { UP, DOWN, RIGHT, LEFT, NONE }`.

2. **Duplicate `WindReferenceMode` Enums**:
   - [`AdvancedProfileModels.kt`](core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt#L72): `enum class WindReferenceMode { DIRECTION_OF_FIRE, CLOCK_FACE }`.
   - [`feature/sniper/impl/.../SniperUiState.kt:32`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt#L32): `enum class WindReferenceMode { DIRECTION_OF_FIRE, COMPASS_NORTH }`.
   - Result: Inconsistent terminology (`CLOCK_FACE` vs `COMPASS_NORTH`) and duplicate class types across modules.

3. **Domain Model Primitive Obsession in [`ShootingProfile`](core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt)**:
   - Despite being the core domain model representing firearms, optics, and ammunition, 10+ properties are defined as raw `String`s (`caliberName`, `unitSymbol`, `turretIncrementName`, `gunTypeName`, `distanceUnitName`, `velocityUnitName`, `dragModelName`, `zeroingLevelName`, `twistDirectionName`, `zeroHeightDirectionName`, `zeroOffsetDirectionName`, `bulletGrain`, `velocityFps`), delegating parsing to ad-hoc extension properties with `runCatching`.

---

## 3. Detailed Findings by Module and Severity

### A. Module `:feature:sniper`

#### Finding S-01: Boolean Subtension Unit & Magic Stadiametric Constant in Milling Dialog
- **Severity**: **HIGH**
- **Location**: [`TargetMillingDialog.kt:59, 178-187, 205, 272, 280-288`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingDialog.kt#L59-L288)
- **Current Code**:
  ```kotlin
  // TargetMillingDialog.kt line 59
  var isMilUnit by remember { mutableStateOf(true) }
  
  // Lines 178-187
  FilterChip(
      selected = isMilUnit,
      onClick = { isMilUnit = true },
      label = { Text("MIL", style = MaterialTheme.typography.labelSmall) }
  )
  FilterChip(
      selected = !isMilUnit,
      onClick = { isMilUnit = false },
      label = { Text("MOA", style = MaterialTheme.typography.labelSmall) }
  )
  
  // Line 205
  val unit = if (isMilUnit) "MIL" else "MOA"
  
  // Lines 280, 288
  val numerator = effectiveHeightCm * if (isMilUnit) 10.0 else 34.3775
  val presetRangeMeters = (presetHeightCm * if (isMilUnit) 10f else 34.3775f) / measuredSubtension
  ```
- **Architectural Defect**:
  1. Uses raw `Boolean` (`isMilUnit`) when `AngularCorrectionUnit` (`MIL`, `MOA`) already exists in `:core:model`.
  2. Embeds stadiametric conversion constants (`10.0` for MIL at 100m, `34.3775` for MOA at 100m) directly into UI composable business logic instead of delegating to `UnitConverterUtil` or an enum property.
  3. Uses hardcoded inverted `FilterChip` pair boilerplate.
- **Existing / Proposed Domain Model**:
  Use [`AngularCorrectionUnit`](core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticTrajectoryModels.kt#L15).
  Add extension / property to [`UnitConverterUtil`](core/model/src/main/java/com/eli/ballisticspec/core/model/UnitConverterUtil.kt) or [`AngularCorrectionUnit`](core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticTrajectoryModels.kt#L15):
  ```kotlin
  val AngularCorrectionUnit.stadiametricFactorCmToMeters: Double
      get() = when (this) {
          AngularCorrectionUnit.MIL, AngularCorrectionUnit.CLICKS_MIL -> 10.0
          AngularCorrectionUnit.MOA, AngularCorrectionUnit.CLICKS_MOA -> 34.377468
      }
  ```
- **Proposed Refactoring**:
  ```kotlin
  var selectedUnit by remember { mutableStateOf(AngularCorrectionUnit.MIL) }
  
  // In UI:
  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      listOf(AngularCorrectionUnit.MIL, AngularCorrectionUnit.MOA).forEach { unit ->
          FilterChip(
              selected = selectedUnit == unit,
              onClick = { selectedUnit = unit },
              label = { Text(unit.symbol, style = MaterialTheme.typography.labelSmall) }
          )
      }
  }
  
  // In calculation:
  internal fun calculateTargetMillingRange(
      customHeightCmText: String,
      isCustom: Boolean,
      presetHeightCm: Float,
      measuredSubtension: Float,
      unit: AngularCorrectionUnit
  ): Float {
      ...
      val factor = unit.stadiametricFactorCmToMeters
      val numerator = effectiveHeightCm * factor
      ...
  }
  ```
- **Impact on Tests & Compatibility**:
  - [`TargetMillingRangeBoundaryTest.kt`](feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingRangeBoundaryTest.kt): Overload `calculateTargetMillingRange(..., isMilUnit: Boolean)` with `@Deprecated` calling the new enum-based signature to maintain 100% backwards compatibility without breaking any existing test call sites.

---

#### Finding S-02: Primitive Obsession for Target Mode & String Dispatch on Preset IDs
- **Location**: [`TargetMillingDialog.kt:57, 115-122, 125, 134-138`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingDialog.kt#L57-L138)
- **Severity**: **MEDIUM**
- **Current Code**:
  ```kotlin
  var isCustom by remember { mutableStateOf(false) }
  
  val presetName = when (preset.id) {
      "ipsc_full" -> stringResource(R.string.milling_preset_ipsc_full)
      "ipsc_a" -> stringResource(R.string.milling_preset_ipsc_a)
      "gong_12" -> stringResource(R.string.milling_preset_gong_12)
      "gong_10" -> stringResource(R.string.milling_preset_gong_10)
      "nato_e" -> stringResource(R.string.milling_preset_nato_e)
      "tank_trap" -> stringResource(R.string.milling_preset_tank_trap)
      else -> preset.name
  }
  ```
- **Architectural Defect**:
  - `preset.id` string matching ties UI string resources to arbitrary string keys.
  - `isCustom: Boolean` represents target dimension source mode, requiring awkward chip selection conditions `!isCustom && selectedPreset.id == preset.id`.
- **Proposed Refactoring**:
  Define typed preset enum with `@StringRes val nameRes: Int`:
  ```kotlin
  enum class MillingPreset(
      val id: String,
      @StringRes val nameRes: Int,
      val heightCm: Float,
      val widthCm: Float
  ) {
      IPSC_FULL("ipsc_full", R.string.milling_preset_ipsc_full, 76.2f, 45.0f),
      IPSC_A("ipsc_a", R.string.milling_preset_ipsc_a, 27.9f, 15.0f),
      GONG_12("gong_12", R.string.milling_preset_gong_12, 30.5f, 30.5f),
      GONG_10("gong_10", R.string.milling_preset_gong_10, 25.4f, 25.4f),
      NATO_E("nato_e", R.string.milling_preset_nato_e, 101.6f, 49.5f),
      TANK_TRAP("tank_trap", R.string.milling_preset_tank_trap, 20.3f, 20.3f)
  }
  
  sealed interface TargetMillingTarget {
      data class Preset(val preset: MillingPreset) : TargetMillingTarget
      data class Custom(val heightCm: Float) : TargetMillingTarget
  }
  ```

---

#### Finding S-03: String-based Turret Directions and Boolean Optic Flag in Sniper Firing Solution & UI
- **Severity**: **HIGH**
- **Location**:
  - [`SniperModels.kt:187-189`](core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt#L187-L189)
  - [`SniperBallisticsSolver.kt:452, 469-472, 502-504`](core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt#L452-L504)
  - [`SniperHudText.kt:16-26`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudText.kt#L16-L26)
  - [`SniperLargeTurretDialView.kt:81-82, 86, 91`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt#L81-L91)
  - [`SniperStandardDopeCardContent.kt:41-42, 67, 107, 188`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperStandardDopeCardContent.kt#L41-L188)
  - [`SniperElevationWindCard.kt:92, 106, 121, 149-150, 179`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperElevationWindCard.kt#L92-L179)
- **Current Code**:
  ```kotlin
  // SniperModels.kt
  data class SniperFiringSolution(
      ...
      val dialDirectionElevation: String = "UP",
      val dialDirectionWindage: String = "R",
      val isMilOptic: Boolean = true,
      val turretIncrement: TurretIncrement = TurretIncrement.MIL_TENTH,
      ...
  )
  
  // SniperHudText.kt
  internal fun sniperElevationDirection(direction: String): String = when (direction) {
      "UP" -> stringResource(R.string.direction_up)
      "DOWN" -> stringResource(R.string.direction_down)
      else -> direction
  }
  internal fun sniperWindDirection(direction: String): String = when (direction) {
      "L" -> stringResource(R.string.sniper_direction_left_short)
      "R" -> stringResource(R.string.sniper_direction_right_short)
      else -> direction
  }
  
  // SniperLargeTurretDialView.kt
  val isMil = solution?.isMilOptic ?: true
  val angularUnit = if (isMil) "MIL" else "MOA"
  val elevAngle = if (isMil) (solution?.elevationMil ?: 0f) else (solution?.elevationMoa ?: 0f)
  ```
- **Architectural Defect**:
  - `SniperFiringSolution` holds direction as raw string (`"UP"`, `"DOWN"`, `"R"`, `"L"`), forcing UI components to use string-matching helper functions (`sniperElevationDirection`, `sniperWindDirection`).
  - `VerticalDirection` (`UP`, `DOWN`) and `HorizontalDirection` (`RIGHT`, `LEFT`) already exist in [`AdvancedProfileModels.kt`](core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt#L19-L42).
  - `isMilOptic: Boolean` duplicates `turretIncrement.isMil`.
  - Every UI card manually repeats `val angularUnit = if (isMil) "MIL" else "MOA"` and `if (isMil) solution.elevationMil else solution.elevationMoa`.
- **Proposed Refactoring**:
  ```kotlin
  // In SniperModels.kt:
  data class SniperFiringSolution(
      ...
      val dialDirectionElevation: VerticalDirection = VerticalDirection.UP,
      val dialDirectionWindage: HorizontalDirection = HorizontalDirection.RIGHT,
      val turretIncrement: TurretIncrement = TurretIncrement.MIL_TENTH,
      ...
  ) {
      val angularUnit: AngularCorrectionUnit
          get() = if (turretIncrement.isMil) AngularCorrectionUnit.MIL else AngularCorrectionUnit.MOA
  
      val activeElevationAngle: Float
          get() = if (angularUnit == AngularCorrectionUnit.MIL) elevationMil else elevationMoa
  
      val activeWindageAvgAngle: Float
          get() = if (angularUnit == AngularCorrectionUnit.MIL) windageMilAvg else windageMoaAvg
  
      // Backwards compatibility accessors for existing tests and serialization
      @Deprecated("Use dialDirectionElevation enum", ReplaceWith("dialDirectionElevation.name"))
      val dialDirectionElevationString: String get() = dialDirectionElevation.name
  
      @Deprecated("Use dialDirectionWindage enum")
      val dialDirectionWindageString: String
          get() = if (dialDirectionWindage == HorizontalDirection.RIGHT) "R" else "L"
  
      @Deprecated("Use angularUnit or turretIncrement.isMil", ReplaceWith("turretIncrement.isMil"))
      val isMilOptic: Boolean get() = turretIncrement.isMil
  }
  ```
- **Impact on Tests & Compatibility**:
  By retaining `isMilOptic: Boolean get() = turretIncrement.isMil` and backward compatibility getters, existing tests like [`SniperBallisticsSolverTest.kt`](core/domain/src/test/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolverTest.kt#L364) and UI localization tests continue compiling and passing while UI code is migrated cleanly.

---

#### Finding S-04: Boolean Flag & Magic Numbers in Reticle Geometry
- **Severity**: **MEDIUM**
- **Location**: [`ReticleCanvasGeometry.kt:14, 18, 20-22, 29, 43-44`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasGeometry.kt#L14-L44)
- **Current Code**:
  ```kotlin
  internal data class ReticleCanvasGeometry(
      val center: Offset,
      val markPixelsPerUnit: Float,
      val physicalPixelsPerUnit: Float,
      val isMoa: Boolean
  ) {
      fun milUnits(mil: Float) = if (isMoa) mil * 3.43775f else mil
      val unitSize = if (isMoa) angularSize * 3.43775f.toDouble() else angularSize
      ...
      val isMoa = reticle.unit == AngularCorrectionUnit.MOA
      val markScale = lensMinPx / (if (isMoa) 80f else 26f) * gesture
  }
  ```
- **Architectural Defect**:
  - Takes `reticle.unit: AngularCorrectionUnit` and strips it down to `val isMoa: Boolean`.
  - Repeats magic factor `3.43775f` inside geometry helper.
- **Proposed Refactoring**:
  Store `val unit: AngularCorrectionUnit` directly in `ReticleCanvasGeometry`. Use `UnitConverterUtil.milToMoa` and `unit.markDivisor` instead of raw ternary operations.

---

### B. Module `:core:designsystem` & `:core:ui`

#### Finding CD-01: Boolean Metric Flag and Dual Badges in `BallisticUnitTextField`
- **Severity**: **HIGH**
- **Location**: [`BallisticUnitTextField.kt:24-30, 87`](core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt#L24-L87)
- **Current Code**:
  ```kotlin
  @Composable
  fun BallisticUnitTextField(
      canonicalValue: Float,
      onCanonicalValueChange: (Float) -> Unit,
      isMetric: Boolean,
      metricUnitBadge: String,
      imperialUnitBadge: String,
      metricToImperial: (Float) -> Float,
      imperialToMetric: (Float) -> Float,
      formatDisplay: (Float) -> String,
      validateDisplay: (String, Float?, Boolean) -> String?,
      ...
  ) {
      unit = if (isMetric) metricUnitBadge else imperialUnitBadge,
      ...
  }
  ```
- **Architectural Defect**:
  - `isMetric: Boolean` + `metricUnitBadge: String` + `imperialUnitBadge: String` parameter triad forces callers to supply two separate badge strings and a boolean toggle.
  - Passes `Boolean` to `validateDisplay(text, parsed, isMetric)`.
- **Proposed Refactoring**:
  Introduce a type-safe `UnitSystemSpecification` or take `unitSystem: MeasurementUnitSystem`:
  ```kotlin
  @Composable
  fun BallisticUnitTextField(
      canonicalValue: Float,
      onCanonicalValueChange: (Float) -> Unit,
      unitSystem: MeasurementUnitSystem,
      metricUnitBadge: String,
      imperialUnitBadge: String,
      ...
  )
  ```
  Provide a default overload `isMetric: Boolean = (unitSystem == MeasurementUnitSystem.METRIC)` for seamless zero-regression transition.

---

#### Finding CU-01: Triplicated Boolean Unit Branches in Trajectory Row Display
- **Severity**: **MEDIUM**
- **Location**: [`BallisticTrajectoryRowItem.kt:174-188, 194`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/grid/BallisticTrajectoryRowItem.kt#L174-L194)
- **Current Code**:
  ```kotlin
  BallisticColumn.WINDAGE_AVG -> {
      val isMil = selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL
      val wVal = if (isMil) "${"%.1f".format(Locale.US, pt.windageMIL)} MIL" else "${"%.1f".format(Locale.US, pt.windageMOA)} MOA"
      Text(text = wVal, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
  BallisticColumn.WINDAGE_GUST -> {
      val isMil = selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL
      val wgVal = if (isMil) "${"%.1f".format(Locale.US, pt.windageGustMIL)} MIL" else "${"%.1f".format(Locale.US, pt.windageGustMOA)} MOA"
      Text(text = wgVal, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
  BallisticColumn.MOVING_LEAD -> {
      val isMil = selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL
      val lVal = if (isMil) "${"%.1f".format(Locale.US, pt.leadMIL)} MIL" else "${"%.1f".format(Locale.US, pt.leadMOA)} MOA"
      Text(text = lVal, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
  BallisticColumn.REMAINING_VELOCITY -> {
      Text(text = pt.displayVelocity(unitSystem.isMetric), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
  ```
- **Architectural Defect**:
  - Triplicated expression `selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL`.
  - [`TrajectoryPoint.displayVelocity`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/UnitAndSettingsMappers.kt#L260) takes `isMetric: Boolean` instead of `MeasurementUnitSystem` or `VelocityUnit`, while sibling methods [`displayDeviation`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/UnitAndSettingsMappers.kt#L243) and [`displayCorrection`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/UnitAndSettingsMappers.kt#L253) take enums!
- **Proposed Refactoring**:
  Add extension methods in [`UnitAndSettingsMappers.kt`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/UnitAndSettingsMappers.kt):
  ```kotlin
  val AngularCorrectionUnit.isMilFamily: Boolean
      get() = this == AngularCorrectionUnit.MIL || this == AngularCorrectionUnit.CLICKS_MIL
  
  fun TrajectoryPoint.displayWindage(unit: AngularCorrectionUnit): String {
      val isMil = unit.isMilFamily
      val value = if (isMil) windageMIL else windageMOA
      val symbol = if (isMil) "MIL" else "MOA"
      return "${"%.1f".format(Locale.US, value)} $symbol"
  }
  
  fun TrajectoryPoint.displayVelocity(unitSystem: MeasurementUnitSystem): String =
      displayVelocity(unitSystem.isMetric)
  ```

---

### C. Module `:feature:ballistics`

#### Finding B-01: Proliferation of `if (isMetric)` in DOPE Card Canvas & Exporters
- **Severity**: **MEDIUM**
- **Location**: [`BallisticDopeCardCanvasRenderer.kt:93, 211, 241, 286, 308, 313`](feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticDopeCardCanvasRenderer.kt#L93-L313)
- **Current Code**:
  ```kotlin
  val velVal = if (state.isMetric) "${state.params.muzzleVelocityMps.roundToInt()} m/s" else "${state.params.muzzleVelocityFps.roundToInt()} fps"
  val devVal = if (state.isMetric) pt.deviationCm else pt.deviationInches
  val dsVal = if (state.isMetric) pt.dangerSpaceMeters else pt.dangerSpaceYards
  val moVal = if (state.isMetric) pt.maxOrdinateCm else pt.maxOrdinateInches
  ```
- **Architectural Defect**:
  - The presentation layer repeatedly branches on `state.isMetric` to select between two separate model properties (`pt.dangerSpaceMeters` vs `pt.dangerSpaceYards`, `pt.maxOrdinateCm` vs `pt.maxOrdinateInches`).
- **Proposed Refactoring**:
  Add domain extension functions on [`TrajectoryPoint`](core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticTrajectoryModels.kt#L125):
  ```kotlin
  fun TrajectoryPoint.dangerSpace(system: MeasurementUnitSystem): Float =
      if (system.isMetric) dangerSpaceMeters else dangerSpaceYards
  
  fun TrajectoryPoint.maxOrdinate(system: MeasurementUnitSystem): Float =
      if (system.isMetric) maxOrdinateCm else maxOrdinateInches
  
  fun TrajectoryPoint.drop(system: MeasurementUnitSystem): Float =
      if (system.isMetric) dropCm else dropInches
  ```

---

#### Finding B-02: Hardcoded Index Logic in `BallisticTableSetupCard`
- **Severity**: **LOW**
- **Location**: [`BallisticTableSetupCard.kt:105`](feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticTableSetupCard.kt#L105)
- **Current Code**:
  ```kotlin
  BallisticSpecSegmentedControl(
      items = UnitSystemOptions,
      selectedIndex = if (params.unitSystem.isMetric) 1 else 0,
      ...
  )
  ```
- **Architectural Defect**:
  - Calculates the selected tab index using an inverted boolean check (`if (isMetric) 1 else 0`) rather than querying the collection `UnitSystemOptions.indexOf(params.unitSystem)`.
- **Proposed Refactoring**:
  ```kotlin
  selectedIndex = UnitSystemOptions.indexOf(params.unitSystem).coerceAtLeast(0)
  ```

---

### D. Module `:feature:favorites` & `:core:domain`

#### Finding F-01: Boolean `isVelocityMps` and `isMetric` in Profile Form State and Handlers
- **Severity**: **HIGH**
- **Location**:
  - [`AddEditProfileUiState.kt:39-40`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileUiState.kt#L39-L40)
  - [`AddEditProfileFormMapper.kt:23-24, 56, 177`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileFormMapper.kt#L23-L177)
  - [`AddEditProfilePresetHandlers.kt:30, 63, 122, 217, 230`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfilePresetHandlers.kt#L30-L230)
  - [`BallisticAmmunitionBallisticsSection.kt:123, 209`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticAmmunitionBallisticsSection.kt#L123-L209)
  - [`ValidateProfileInputUseCase.kt:82-89`](core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt#L82-L89)
- **Current Code**:
  ```kotlin
  // AddEditProfileUiState.kt
  data class AddEditProfileUiState(
      ...
      val selectedTurret: TurretIncrement = TurretIncrement.MOA_QUARTER,
      val selectedDistanceUnit: DistanceUnit = DistanceUnit.YARDS,
      val selectedUnit: MeasurementUnit = MeasurementUnit.INCHES,
      val isVelocityMps: Boolean = false,
      val isMetric: Boolean = false,
      ...
  )
  
  // BallisticAmmunitionBallisticsSection.kt
  unit = if (isVelocityMps) "m/s" else "fps"
  
  // ValidateProfileInputUseCase.kt
  fun validateVelocity(velocityStr: String, isMps: Boolean): ProfileValidationError?
  fun validateDistance(distStr: String, unit: DistanceUnit): ProfileValidationError?
  ```
- **Architectural Defect**:
  - Distance unit uses `DistanceUnit`, scale unit uses `MeasurementUnit`, optic turret uses `TurretIncrement`, but velocity uses a raw boolean `isVelocityMps` and `isMps`, and system uses `isMetric`.
  - Asymmetric validation signature: `validateDistance` takes `unit: DistanceUnit`, but `validateVelocity` takes `isMps: Boolean`.
  - Over 25 occurrences in `AddEditProfilePresetHandlers.kt` branch on `state.isVelocityMps`.
- **Existing Domain Enum**:
  [`VelocityUnit`](core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt#L124) (`FEET_PER_SECOND("fps")`, `METERS_PER_SECOND("m/s")`) and [`MeasurementUnitSystem`](core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt#L209).
- **Proposed Refactoring**:
  1. Add `selectedVelocityUnit: VelocityUnit = VelocityUnit.FEET_PER_SECOND` to [`AddEditProfileUiState`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileUiState.kt).
  2. Deprecate `isVelocityMps` as an accessor: `val isVelocityMps: Boolean get() = selectedVelocityUnit == VelocityUnit.METERS_PER_SECOND`.
  3. Overload `ValidateProfileInputUseCase.validateVelocity(velocityStr: String, unit: VelocityUnit)`.

---

#### Finding F-02: Double Boolean Parameters in `ResolveBallisticTrajectoryParamsUseCase`
- **Severity**: **HIGH**
- **Location**: [`ResolveBallisticTrajectoryParamsUseCase.kt:150, 157-162`](core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResolveBallisticTrajectoryParamsUseCase.kt#L150-L162)
- **Current Code**:
  ```kotlin
  private fun convertDistance(value: Float, source: DistanceUnit, targetMetric: Boolean): Float
  
  private fun convertDisplayDistance(value: Float, sourceMetric: Boolean, targetMetric: Boolean): Float =
      when {
          sourceMetric == targetMetric -> value
          sourceMetric -> UnitConverterUtil.metersToYards(value)
          else -> UnitConverterUtil.yardsToMeters(value)
      }
  ```
- **Architectural Defect**:
  - `convertDisplayDistance(value, sourceMetric: Boolean, targetMetric: Boolean)` has two boolean arguments side-by-side (classic code smell: Flag Arguments + Primitive Obsession).
  - Swapping arguments cannot be caught at compile time.
- **Proposed Refactoring**:
  ```kotlin
  private fun convertDisplayDistance(
      value: Float,
      fromSystem: MeasurementUnitSystem,
      toSystem: MeasurementUnitSystem
  ): Float = when {
      fromSystem == toSystem -> value
      fromSystem == MeasurementUnitSystem.METRIC -> UnitConverterUtil.metersToYards(value)
      else -> UnitConverterUtil.yardsToMeters(value)
  }
  ```

---

### E. Module `:core:model`

#### Finding M-01: Primitive Obsession in Domain Entity `ShootingProfile`
- **Severity**: **HIGH**
- **Location**: [`ShootingProfile.kt:11-52`](core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt#L11-L52)
- **Current Code**:
  ```kotlin
  data class ShootingProfile(
      val id: String,
      val title: String,
      val distanceYards: Float,
      val caliberName: String,
      val unitSymbol: String,
      val turretIncrementName: String,
      val rifleName: String,
      val bulletGrain: String,
      val velocityFps: String,
      val gunTypeName: String = "AR15",
      val riserHeightInches: Float = 0.0f,
      val zeroDistanceYards: Float = 100.0f,
      val ballisticCoefficient: Float = 0.243f,
      val distanceUnitName: String = DistanceUnit.YARDS.name,
      val velocityUnitName: String = VelocityUnit.FEET_PER_SECOND.name,
      val dragModelName: String = "G1",
      val zeroingLevelName: String = "SIMPLE",
      val twistDirectionName: String = "RIGHT_HAND",
      val zeroHeightDirectionName: String = "UP",
      val zeroOffsetDirectionName: String = "RIGHT",
      ...
  )
  ```
- **Architectural Defect**:
  - 10+ enum-backed domain concepts are stored as raw strings in the domain model itself.
  - Numbers (`bulletGrain`, `velocityFps`) are stored as strings.
  - Requires dozens of extension getters (`val twistDirection: TwistDirection get() = TwistDirection.fromValue(...)`).
- **Proposed Refactoring**:
  - Separate the **Domain Model** from the **Persistence/Storage Entity**.
  - Keep `TargetAnalysisEntity` in `:core:data` as strings for database backward compatibility.
  - Provide strongly typed properties in `ShootingProfile` with secondary string getters/constructors for serialization compatibility:
  ```kotlin
  data class ShootingProfile(
      val id: String,
      val title: String,
      val gunType: GunTypePreset = GunTypePreset.AR15,
      val caliber: CaliberPreset = CaliberPreset.default(),
      val turretIncrement: TurretIncrement = TurretIncrement.MOA_QUARTER,
      val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
      val velocityUnit: VelocityUnit = VelocityUnit.FEET_PER_SECOND,
      val dragModel: DragModel = DragModel.G1,
      val zeroingLevel: ZeroingLevel = ZeroingLevel.SIMPLE,
      val twistDirection: TwistDirection = TwistDirection.RIGHT_HAND,
      val zeroHeightDirection: VerticalDirection = VerticalDirection.UP,
      val zeroOffsetDirection: HorizontalDirection = HorizontalDirection.RIGHT,
      ...
  )
  ```

---

#### Finding M-02: String-based `primaryMissFactor` in WEZ Simulation Result
- **Severity**: **MEDIUM**
- **Location**:
  - [`WezModels.kt:252`](core/model/src/main/java/com/eli/ballisticspec/core/model/WezModels.kt#L252)
  - [`WezVarianceSummary.kt:46-51`](core/domain/src/main/java/com/eli/ballisticspec/domain/util/WezVarianceSummary.kt#L46-L51)
  - [`WezSimulationControlsSection.kt:209-224`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WezSimulationControlsSection.kt#L209-L224)
- **Current Code**:
  ```kotlin
  // WezModels.kt
  data class WezSimulationResult(
      ...
      val primaryMissFactor: String,
      ...
  )
  
  // WezVarianceSummary.kt
  internal enum class WezVarianceDriver(val token: String) {
      WIND("wez_variance_wind"), CANT("wez_variance_cant"), PRECISION("wez_variance_precision"),
      AZIMUTH("wez_variance_azimuth"), RANGE("wez_variance_range"), MV("wez_variance_muzzle_velocity"),
      DRAG("wez_variance_drag"), TEMP("wez_variance_temperature"), PRESS("wez_variance_pressure"),
      INC("wez_variance_inclination"), NONE("wez_variance_none")
  }
  
  // WezSimulationControlsSection.kt
  internal fun wezVarianceDriverLabel(value: String): String {
      val resource = when (value) {
          "wez_variance_wind", "Wind Speed & Direction Estimation" -> R.string.wez_variance_wind
          "wez_variance_cant" -> R.string.wez_variance_cant
          ...
  ```
- **Architectural Defect**:
  - `WezSimulationResult` uses `String` for `primaryMissFactor`, while `:core:domain` already has `internal enum class WezVarianceDriver`.
  - The UI matches strings and legacy aliases (`"Wind Speed & Direction Estimation"`).
- **Proposed Refactoring**:
  1. Move `WezVarianceDriver` to `:core:model` as a public `@Serializable` enum with `@StringRes val labelRes: Int`.
  2. Make `WezSimulationResult.primaryDriver: WezVarianceDriver`.
  3. Keep `val primaryMissFactor: String get() = primaryDriver.token` for backwards compatibility.

---

#### Finding M-03: Boolean Flags on WEZ Silhouettes and Reticle Definitions
- **Severity**: **LOW**
- **Location**:
  - [`WezModels.kt:28-29`](core/model/src/main/java/com/eli/ballisticspec/core/model/WezModels.kt#L28-L29): `val isCircular: Boolean`, `val isHuntingVital: Boolean`.
  - [`SniperModels.kt:270`](core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt#L270): `val isFirstFocalPlane: Boolean = true`.
- **Architectural Defect**:
  - Binary attributes where domain concepts exist (`enum class FocalPlane { FIRST_FOCAL_PLANE, SECOND_FOCAL_PLANE }`, `enum class TargetSilhouetteCategory { TACTICAL_STEEL, HUNTING_VITAL }`).

---

### F. Module `:feature:hitfactor` & `:feature:shottimer`

#### Finding H-01: Proliferation of 12 Granular Action Objects in `HitFactorUiAction`
- **Severity**: **MEDIUM**
- **Location**: [`HitFactorUiState.kt:25-36`](feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorUiState.kt#L25-L36)
- **Current Code**:
  ```kotlin
  data object IncrementA : HitFactorUiAction
  data object DecrementA : HitFactorUiAction
  data object IncrementC : HitFactorUiAction
  data object DecrementC : HitFactorUiAction
  data object IncrementD : HitFactorUiAction
  data object DecrementD : HitFactorUiAction
  data object IncrementMiss : HitFactorUiAction
  data object DecrementMiss : HitFactorUiAction
  data object IncrementNoShoot : HitFactorUiAction
  data object DecrementNoShoot : HitFactorUiAction
  data object IncrementProcedural : HitFactorUiAction
  data object DecrementProcedural : HitFactorUiAction
  ```
- **Architectural Defect**:
  - 12 distinct action objects differing only by zone and delta direction.
- **Proposed Refactoring**:
  ```kotlin
  enum class ScoringZone { A, C, D }
  enum class PenaltyZone { MISS, NO_SHOOT, PROCEDURAL }
  
  sealed interface HitFactorUiAction {
      data class AdjustHit(val zone: ScoringZone, val delta: Int) : HitFactorUiAction
      data class AdjustPenalty(val zone: PenaltyZone, val delta: Int) : HitFactorUiAction
      ...
  }
  ```

---

#### Finding T-01: Boolean Rifle Selection in `ShotTimerViewModel`
- **Severity**: **MEDIUM**
- **Location**: [`ShotTimerViewModel.kt:50, 147, 156, 178, 311`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt#L50-L311)
- **Current Code**:
  ```kotlin
  val isCustomRifle: Boolean,
  ...
  val isCustomRifle = config.customRifleName != null
  ...
  fkProfileId = if (currentState.isCustomRifle) null else currentState.activeProfile?.id
  ```
- **Architectural Defect**:
  - `isCustomRifle: Boolean` acts as a mode discriminant instead of a modeling `ShotTimerProfileSource`.
- **Proposed Refactoring**:
  ```kotlin
  sealed interface TimerRifleSource {
      data class Profile(val profile: ShootingProfile) : TimerRifleSource
      data class Custom(val name: String) : TimerRifleSource
      data object None : TimerRifleSource
  }
  ```

---

## 4. Phased Step-by-Step Refactoring Plan

The refactoring is structured into **four sequential phases**, each gated by automated compilation, test execution, and documentation verification.

```mermaid
flowchart TD
    P1["Phase 1: Core Enums & Extensions\n(:core:model, :core:domain)"]
    P2["Phase 2: Use Cases & Solvers\n(:core:domain, :core:data)"]
    P3["Phase 3: Presentation & UI Cleanup\n(:core:designsystem, :feature:*)"]
    P4["Phase 4: Deprecation Cleanup & Verification Gates"]

    P1 --> G1{"Gate 1: Core Unit Tests\nPASS"}
    G1 --> P2
    P2 --> G2{"Gate 2: Domain & Persistence\nPASS"}
    G2 --> P3
    P3 --> G3{"Gate 3: Feature UI & Robolectric\nPASS"}
    G3 --> P4
    P4 --> G4{"Gate 4: Full Suite & Parity\nPASS"}
```

---

### Phase 1: Core Foundation & Domain Standardization (COMPLETED)

**Objective**: Make all required domain enums available in `:core:model` and add non-breaking extension properties and math helpers.

1. **Move `WezVarianceDriver` to `:core:model`**:
   - Promoted from `core:domain:WezVarianceSummary.kt` to `core:model:WezModels.kt` as public `@Serializable enum class WezVarianceDriver` with `@StringRes val labelRes: Int`.
2. **Reconcile `WindReferenceMode`**:
   - Merged `WindReferenceMode` into `core:model` (`AdvancedProfileModels.kt`) supporting `DIRECTION_OF_FIRE`, `COMPASS_NORTH`, and `CLOCK_FACE`.
3. **Consolidate Turret Directions**:
   - Standardized `VerticalDirection` (`UP`, `DOWN`) and `HorizontalDirection` (`RIGHT`, `LEFT`) across `feature:sniper` and `feature:target`.
   - Deprecated local `TurretDirection` in `TurretDialTile.kt`.
4. **Encapsulate Stadiametric Constants in `UnitConverterUtil`**:
   - Added `stadiametricFactorCmToMeters(unit: AngularCorrectionUnit): Double` to `UnitConverterUtil`.
   - Added `milToMoa(mil: Double): Double` overload.
5. **Quality Gate 1 Outcomes**:
   - `UnitConverterUtilTest`: PASS
   - `WezVarianceSummaryBoundaryTest`: PASS
   - `BallisticsEnumParsersTest`: PASS

---

### Phase 2: Domain Use Cases, Solvers & Data Mappers (COMPLETED)

**Objective**: Eliminate boolean parameter anti-patterns and raw string directions from domain logic while maintaining backwards-compatible accessors.

1. **Refactor `SniperBallisticsSolver`**:
   - Updated `SniperFiringSolution` to populate typed `dialDirectionElevation: VerticalDirection` and `dialDirectionWindage: HorizontalDirection`.
   - Retained `@Deprecated` accessors `dialDirectionElevationString` and `dialDirectionWindageString` cleanly forwarding to `.symbol`.
2. **Refactor `ResolveBallisticTrajectoryParamsUseCase`**:
   - Replaced `convertDisplayDistance(value, sourceMetric: Boolean, targetMetric: Boolean)` with `convertDisplayDistance(value, fromSystem: MeasurementUnitSystem, toSystem: MeasurementUnitSystem)`.
3. **Refactor `ValidateProfileInputUseCase`**:
   - Added overload `validateVelocity(velocityStr: String, unit: VelocityUnit)`.
4. **Add Domain Helper Methods to `TrajectoryPoint`**:
   - Added `drop(system: MeasurementUnitSystem)`, `dangerSpace(system: MeasurementUnitSystem)`, `maxOrdinate(system: MeasurementUnitSystem)`.
5. **Quality Gate 2 Outcomes**:
   - `SniperBallisticsSolverTest`: PASS
   - `ValidateProfileInputUseCaseTest`: PASS
   - `CalculateBallisticTrajectoryUseCaseTest`: PASS
   - `BallisticTrajectoryPointTest`: PASS

---

### Phase 3: Feature Layer & UI Composables (COMPLETED)

**Objective**: Clean up presentation code, replace boolean toggles with enum collections, and eliminate magic math in UI composables.

1. **Refactor `TargetMillingDialog.kt`**:
   - Replaced `var isMilUnit: Boolean` with `var selectedUnit: AngularCorrectionUnit`.
   - Replaced hardcoded filter chips with dynamic collection iteration over `listOf(AngularCorrectionUnit.MIL, AngularCorrectionUnit.MOA)`.
   - Replaced `effectiveHeightCm * if (isMilUnit) 10.0 else 34.3775` with `UnitConverterUtil.stadiametricFactorCmToMeters(selectedUnit)`.
   - Retained `@Deprecated internal fun calculateTargetMillingRange(..., isMilUnit: Boolean)` forwarding to enum overload.
2. **Refactor Sniper HUD Components**:
   - Updated `SniperLargeTurretDialView.kt`, `SniperStandardDopeCardContent.kt`, `SniperElevationWindCard.kt` to consume `solution.dialDirectionElevation`, `solution.dialDirectionWindage`, and `solution.angularUnit`.
   - Upgraded `sniperElevationDirection` and `sniperWindDirection` to support enum overloads while deprecating String variants.
3. **Refactor `ReticleCanvasGeometry.kt`**:
   - Stored `unit: AngularCorrectionUnit` directly and provided `@Deprecated` secondary constructor for boolean `isMoa`.
4. **Refactor `BallisticTrajectoryRowItem.kt` & `BallisticDopeCardCanvasRenderer.kt`**:
   - Used `pt.displayWindage(unit)` and `pt.displayVelocity(unitSystem)`.
5. **Refactor `BallisticTableSetupCard.kt`**:
   - Replaced `if (params.unitSystem.isMetric) 1 else 0` with `UnitSystemOptions.indexOf(params.unitSystem)`.
6. **Quality Gate 3 Outcomes**:
   - `TargetMillingRangeBoundaryTest`: PASS
   - `ReticleCanvasGeometryTest`: PASS
   - `SniperCardLocalizationTest`: PASS
   - `SniperTurretLocalizationTest`: PASS
   - `BallisticTableViewModelTest`: PASS
   - `SniperViewModelTest`: PASS
   - `TurretCapacityWithdrawalTest`: PASS

---

### Phase 4: Deprecation Cleanup & Final Verification (COMPLETED)

**Objective**: Verify all tests pass, check documentation integrity, and ensure zero runtime regressions.

1. **Audit All Deprecations**:
   - Verified that all `@Deprecated` accessors cleanly forward to new enum properties without side effects:
     - `SniperFiringSolution.dialDirectionElevationString` -> `dialDirectionElevation.symbol`
     - `SniperFiringSolution.dialDirectionWindageString` -> `dialDirectionWindage.symbol`
     - `calculateTargetMillingRange(..., isMilUnit: Boolean)` -> `calculateTargetMillingRange(..., unit: AngularCorrectionUnit)`
     - `sniperElevationDirection(direction: String)` -> clean resource string lookup
     - `sniperWindDirection(direction: String)` -> clean resource string lookup
     - `ReticleCanvasGeometry(..., isMoa: Boolean)` -> `this(..., if (isMoa) MOA else MIL)`
2. **Verify Localization Strings**:
   - Ran `& .\scripts\agent\verify_strings.ps1`: PASS (75 resource files, 1190 keys).
   - Ran `& .\scripts\agent\run_test.ps1 -Class AllLanguagesStringParityTest -q`: PASS.
3. **Verify Module Boundaries**:
   - Ran `& .\scripts\agent\verify_module_boundaries.ps1 -SourceOnly`: PASS (7 feature production source boundaries, 195 files).
4. **Verify Documentation**:
   - Portable relative markdown links; verified with `& .\scripts\agent\verify_docs.ps1`: PASS (3048 docs, 2669 references, 0 errors).
5. **Final Gate 4 Outcomes**:
   - All 15 targeted unit, boundary, and localization test suites pass with 100% green outcomes.

---

## 5. Risk Assessment & Mitigations

| Risk | Impact | Likelihood | Mitigation Strategy |
| :--- | :--- | :--- | :--- |
| **Room Schema Breaking Change** | Critical | Low | Leave `TargetAnalysisEntity` and Room tables completely untouched. All refactoring operates at Domain (`ShootingProfile`) and UI layers. |
| **Robolectric UI Test Breakage** | Medium | Medium | Keep `@Deprecated` parameter signatures and default arguments on composables and helper methods (`calculateTargetMillingRange`, `SniperElevationWindCard`). |
| **Numeric Floating Point Inaccuracies** | High | Low | Explicitly retain identical conversion constants (`34.377468` vs `34.3775f`) documented in existing test fixtures (`TargetMillingRangeBoundaryTest`). |
| **Locale / String Resource Missing Keys** | Medium | Low | All user-visible strings remain centralized in `core/common` with full structural parity verified by `verify_strings.ps1`. |

---

## 6. Verification Checklist

- [x] `UnitConverterUtilTest` passes
- [x] `TargetMillingRangeBoundaryTest` passes
- [x] `ReticleCanvasGeometryTest` passes
- [x] `BallisticTrajectoryPointTest` passes
- [x] `BallisticsEnumParsersTest` passes
- [x] `WezVarianceSummaryBoundaryTest` passes
- [x] `SniperBallisticsSolverTest` passes
- [x] `ValidateProfileInputUseCaseTest` passes
- [x] `CalculateBallisticTrajectoryUseCaseTest` passes
- [x] `SniperViewModelTest` passes
- [x] `BallisticTableViewModelTest` passes
- [x] `SniperCardLocalizationTest` passes
- [x] `SniperTurretLocalizationTest` passes
- [x] `TurretCapacityWithdrawalTest` passes
- [x] `AllLanguagesStringParityTest` passes
- [x] `verify_strings.ps1` structural parity check passes
- [x] `verify_module_boundaries.ps1 -SourceOnly` passes
- [x] `verify_docs.ps1` passes
