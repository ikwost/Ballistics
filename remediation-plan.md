# Token-Efficient Multi-Agent Remediation Plan (`BallisticSpec`)

## 1. Worker Subagent Execution Protocol (Mandatory Across All Waves)

Every worker subagent spawned under this remediation plan MUST obey the following execution contract:

1. **Surgical Reads & Edits Only (`0` Full-File Reads)**:
   - Workers receive exact `AUDIT-*` IDs, `[File:Lines]` citations, and target symbol names.
   - Read **only $\pm 30$ lines** around the target symbol using `read_file` (`StartLine`/`EndLine`) or `call_mcp_tool` (`serena`: `jet_brains_find_symbol` with `include_body=true` on the specific method/property path). **Never read a full `.kt` or `.md` file.**
   - Apply edits strictly via `edit_file` or `call_mcp_tool` (`serena`: `replace_symbol_body`). Preserve UTF-8 without BOM and all unrelated comments/docstrings.
2. **Disjoint File Ownership & Single-Writer Safety**:
   - Every shard within a wave owns a **strictly disjoint set of files** (verified in Section 1.1 below).
   - No worker may create, edit, or format any file outside its `Owned Files` manifest.
   - Never run `git checkout`, `git restore`, `git reset`, or `git commit`. Stop after 3 failed edit/hypothesis attempts on any item and report `BLOCKED`.
3. **No Per-Worker Builds or Gradle Invocations**:
   - Workers **MUST NOT** run Gradle tasks, `run_test.ps1`, `verify_docs.ps1`, or `verify_okf.ps1`.
   - All compilation, unit test, and OKF verification runs execute **once per wave** at the Orchestrator Wave Gate.
4. **Hard Tool & Output Token Caps**:
   - **Tool-Call Cap**: Maximum **10 tool calls** per worker subagent. Batch reads and edits in single turns.
   - **Output Cap**: Maximum **$\le 250$ output tokens** per worker. Return **ONLY** the following Markdown table with zero introductory or closing prose:

```markdown
| AUDIT-ID | File:Lines | Symbol Modified | Status (`DONE` / `BLOCKED`) |
| :--- | :--- | :--- | :--- |
| `AUDIT-XXX-NN` | `path/to/File.kt:L1-L2` | `ClassName.methodName` | `DONE` |
```

### 1.1 Cross-Wave Disjoint File Ownership Matrix

| Wave / Shard | Worker Role | Owned Files (Exclusive Write Lock Within Wave) | Assigned `AUDIT-*` IDs |
| :--- | :--- | :--- | :--- |
| **Wave 1** (Sequential Foundation) | `WAVE1-CORE-P0` | [`SniperBallisticsSolver.kt`](core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt), [`BallisticTrajectoryMath.kt`](core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt), [`UpdateUnitPreferencesUseCase.kt`](core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt), [`HitFactorModels.kt`](core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt), [`AddEditProfileViewModel.kt`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt), [core/ui/build.gradle.kts](core/ui/build.gradle.kts) | `AUDIT-PHYS-01`, `AUDIT-ARCH-01`, `AUDIT-ARCH-02`, `AUDIT-PHYS-02`, `AUDIT-DSP-02`, `AUDIT-DSP-03` (model half), `AUDIT-ARCH-05` |
| **Wave 2 — Shard A** | `FIX-ARCH-DATA` | [`AppNavigator.kt`](core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt), [`AppScreenNavigation.kt`](app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt), [`TargetDatabase.kt`](core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt), [`TargetAnalysisEntity.kt`](core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt), [`SettingsViewModel.kt`](feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt) | `AUDIT-ARCH-03`, `AUDIT-ARCH-04`, `AUDIT-ARCH-07`, `AUDIT-ARCH-01` (VM half) |
| **Wave 2 — Shard B** | `FIX-PHYSICS-HUD` | [`TargetDomainStateHolder.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt), [`PerspectiveWarpUtil.kt`](core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt), [`SniperUiState.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt), [`SniperStageTruingActionHandler.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageTruingActionHandler.kt), [`SniperViewModel.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt), [`OpenMeteoWeatherDataSource.kt`](core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt), [`AndroidBlePeripheralDataSource.kt`](core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt) | `AUDIT-PHYS-03`, `AUDIT-PHYS-04`, `AUDIT-EFF-02`, `AUDIT-PHYS-05` |
| **Wave 2 — Shard C** | `FIX-DSP-UI` | [`ShotTimerViewModel.kt`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt), [`ShotTimerService.kt`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt), [`HitFactorViewModel.kt`](feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt), [`BallisticTrajectoryChart.kt`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt), `:core:designsystem` token files, [`TargetDispersionMetricsGrid.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetDispersionMetricsGrid.kt), [`BallisticArcBanner.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticArcBanner.kt), [`TargetCustomDotDrawers.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCustomDotDrawers.kt) | `AUDIT-DSP-01`, `AUDIT-DSP-03` (VM half), `AUDIT-EFF-01`, `AUDIT-EFF-03`, `AUDIT-EFF-05` |
| **Wave 3 — Shard D** | `SYNC-DOCS-OKF` | [AGENTS.md](AGENTS.md), [GEMINI.md](GEMINI.md), [llms.txt](llms.txt), [docs/index.md](docs/index.md), [docs/okf-profile.md](docs/okf-profile.md), [ADR-008-shot-timer-dsp.md](docs/architecture/ADR-008-shot-timer-dsp.md), [implementation-status.md](docs/architecture/implementation-status.md), [ui-navigation.md](docs/architecture/ui-navigation.md), `docs/features/*.md` | `AUDIT-ARCH-06`, `AUDIT-DSP-04`, `AUDIT-EFF-04` + `APP-01`..`APP-20` status sync |

---

## 2. Wave 1: `P0` Blockers & Core/Model/Domain Contracts (Sequential Foundation)

**Objective**: Stabilize shared `:core:model`, `:core:domain`, `:core:ui` build boundaries, Unit SSOT (`ADR-004`), and `P0`/`P1` math/NaN/overflow guards before running parallel feature shards.

### Wave 1 Task Manifest (`WAVE1-CORE-P0`)

| AUDIT-ID | Sev | Tag | Target File & Line Range | Target Symbol | Surgical Remediation Specification |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`AUDIT-PHYS-01`** | `P0` | `[FIX_CODE_TO_SPEC]` | [`SniperBallisticsSolver.kt:193-240`](core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt#L193-L240) | `SniperBallisticsSolver.solveCancellable` | Hoist `require(targetInput.distanceMeters.isFinite() && targetInput.distanceMeters > 0f)` from `line 235` to `line 194` (before `solveBoreVectorAtDryZeroAtmosphereCancellable` at `line 220`) and reuse a preallocated `Rk4TrajectoryBuffer` (`4B`). |
| **`AUDIT-ARCH-01`** | `P0` | `[FIX_CODE_TO_SPEC]` | [`UpdateUnitPreferencesUseCase.kt:1-60`](core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt) | `UpdateUnitPreferencesUseCase.invoke` | Snapshot `DefaultActiveSessionRepository` calibration state prior to sequential mutation (`calibration -> active profile -> settings`); roll back in-memory calibration if the Room profile or DataStore write returns an error (`APP-02`). |
| **`AUDIT-ARCH-02`** | `P0` | `[FIX_CODE_TO_SPEC]` | [`AddEditProfileViewModel.kt:1-150`](feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt#L1-L150) | `AddEditProfileViewModel` / `ZeroConditions` | Compute initial Miller stability from restored draft `barrelTwist`/`bulletLength` operands rather than persisted profile fields, and propagate `zeroPowderTempCelsius` through `ZeroConditions` into solver MV compensation. |
| **`AUDIT-PHYS-02`** | `P1` | `[FIX_CODE_TO_SPEC]` | [`BallisticTrajectoryMath.kt:101-150`](core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt#L101-L150) | `BallisticTrajectoryMath.calculateTrajectory` | Initialize `maxDevMeters = -sightHeightMeters` at `apexDistMeters = 0f` before the `while` loop (`line 101`, `B10` lead), seed `v = v0Mps` before the loop, and reuse `currV` (`line 145`) as the next iteration's `v` (`line 123`) to eliminate `48,000` redundant `hypot` calls per solve (`4B`). |
| **`AUDIT-DSP-02`** | `P1` | `[FIX_CODE_TO_SPEC]` | [`HitFactorModels.kt:32-55`](core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt#L32-L55) | `HitFactorScore` / `generateHitFactorShareText` | Expose `Long`-arithmetic category and penalty subtotal properties on `HitFactorScore` (or cast operands `.toLong()` in `generateHitFactorShareText`) so share-text formatting cannot overflow 32-bit `Int` multiplication (`aHits * 5`, `H01`/`U19`). |
| **`AUDIT-DSP-03`** | `P1` | `[FIX_CODE_TO_SPEC]` | [`HitFactorModels.kt:56-87`](core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt#L56-L87) | `HitFactorScore.hitFactor` | Guard `HitFactorScore.hitFactor` (`lines 64-65`) with `stageTimeSeconds.isFinite() && stageTimeSeconds >= 0.01` and coerce negative hit/penalty inputs to `0L` in `HitFactorScore` (`H02`). |
| **`AUDIT-ARCH-05`** | `P1` | `[FIX_CODE_TO_SPEC]` | [core/ui/build.gradle.kts:42-46](core/ui/build.gradle.kts#L42-L46) | `dependencies` (`:core:ui`) | Change `api(project(":core:domain"))` (`line 44`) to `implementation(project(":core:domain"))` so domain use-case/solver types do not leak transitively through `:core:ui`. |

### Gate 1 (Orchestrator Verification After Wave 1)
```powershell
& .\scripts\agent\verify_module_boundaries.ps1 -SourceOnly
& .\scripts\agent\run_test.ps1 -Class SniperBallisticsSolverTest -q
& .\scripts\agent\run_test.ps1 -Class BallisticTrajectoryMathTest -q
& .\scripts\agent\run_test.ps1 -Class HitFactorScoreTest -q
& .\scripts\agent\run_test.ps1 -Class UnitSystemInvariantsIntegrationTest -q
& .\scripts\agent\run_test.ps1 -Class AddEditProfileViewModelTest -q
```

---

## 3. Wave 2: `P1`/`P2` Code Conformance & Resource Optimizations (Parallel Subagent Shards)

> **Concurrency Note**: To respect `AGENTS.md` single-writer workspace rules while running parallel subagents, either spawn Shards A, B, and C with `Workspace: "share"` (merging their disjoint file diffs at Gate 2) or dispatch their surgical edit batches sequentially with zero overlapping file paths.

### 3.1 Shard A (`FIX-ARCH-DATA`): MVI Encapsulation, Room/DataStore & Navigation 3
- **Owned Files**:
  - [`core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt`](core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt)
  - [`app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt`](app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt)
  - [`core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt`](core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt)
  - [`core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt`](core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt)
  - [`feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt`](feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt)
- **Assigned Tasks**:
  1. **`AUDIT-ARCH-03` (`P1`, `[FIX_CODE_TO_SPEC]` + `4A` ViewModel Retention Leak)**:
     - In [`AppNavigator.kt:5-8`](core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt#L5-L8) and [`AppScreenNavigation.kt:51-148`](app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt#L51-L148): move `@Serializable NavKey` route definitions (`AppDestinations`) into `:core:navigation`, tighten `AppNavigator.goTo(destination: NavKey)`, wire `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()` into `NavDisplay.entryDecorators` (`lines 102-111`, `APP-16`), and move `TargetAnalysisViewModel` / `BallisticTableViewModel` resolution (`lines 106-148`) inside their respective `entryProvider` destination lambdas.
  2. **`AUDIT-ARCH-04` (`P1`, `[FIX_CODE_TO_SPEC]` + `4B` SQLite Migration I/O)**:
     - In [`TargetAnalysisEntity.kt:1-100`](core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt#L1-L85): add explicit unit-aware domain conversion helpers guarding `isSession = 1` (normalized yards) vs. `isSession = 0` (tagged `distanceUnitName` / `velocityUnitName`, `APP-03`).
     - In [`TargetDatabase.kt:45-64`](core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt#L45-L64): replace per-row `db.execSQL("UPDATE ...", arrayOf(key, id))` inside `MIGRATION_12_13` with a single compiled `SupportSQLiteStatement` (`db.compileStatement(...)`) reused across the loop.
  3. **`AUDIT-ARCH-07` & `AUDIT-ARCH-01` VM Half (`P2`/`P0`, `[FIX_CODE_TO_SPEC]`)**:
     - In [`SettingsViewModel.kt:28-35,78-92`](feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt#L28-L92): change `val messageManager` and `var dialogState` visibility to `private` (`lines 28-35`) and ensure `synchronizeUnits` (`lines 78-92`) surfaces rollback state cleanly on failure.

### 3.2 Shard B (`FIX-PHYSICS-HUD`): Target Homography, Sniper HUD Drift & 20 Hz State Stability
- **Owned Files**:
  - [`feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt)
  - [`core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt`](core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt)
  - [`feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt)
  - [`feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageTruingActionHandler.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageTruingActionHandler.kt)
  - [`feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt)
  - [`core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt`](core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt)
  - [`core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt`](core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt)
- **Assigned Tasks**:
  1. **`AUDIT-PHYS-03` (`P1`, `[FIX_CODE_TO_SPEC]` + `4C` Combine Side-Effect)**:
     - In [`TargetDomainStateHolder.kt:89-150`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt#L89-L150): move `domainState.update` (`lines 100-104`) out of the `domainCalculationsFlow` `combine` transform into a dedicated collector; forward `unitSettings.turretIncrement` in `withDisplayUnits` when `activeProfile == lastAppliedProfile` (`lines 106-110`); lower `setImageAspectRatio` validation (`line 144`) from `> 0.01f` to `>= 0.005f` (`T05`); and gate async gallery/crop completion callbacks on a monotonically increasing session epoch counter (`T19`).
  2. **`AUDIT-PHYS-04` & `AUDIT-PHYS-01` HUD Half (`P0`/`P1`, `[FIX_CODE_TO_SPEC]`)**:
     - In `:feature:sniper:impl` ([`SniperViewModel.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt) / [`SniperStageTruingActionHandler.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageTruingActionHandler.kt)): guard Add-target distance inputs with `.isFinite()` before `roundToInt()` (`sniper-mode.md:57`); change metric wind footer gust multiplier from `1.5` to `1.4f` (`W23`); compare portrait range-card active highlight against `card.id` rather than `stageId`; wire `stage.timeLimit` into stage countdown initialization; and wire BLE atmospheric readings in [`AndroidBlePeripheralDataSource.kt`](core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt) (`APP-14`) and configurable coordinates in [`OpenMeteoWeatherDataSource.kt`](core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt) (`APP-15`).
  3. **`AUDIT-EFF-02` (`P1`, `[OPTIMIZE_RESOURCE]`)**:
     - In [`SniperUiState.kt:45-109`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt#L45-L109) and [`SniperStageTruingActionHandler.kt:290-291`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageTruingActionHandler.kt#L290-L291): replace `List<ReticleDefinition>` (`line 45`), `List<RangeCardTarget>` (`line 55`), and `List<StageTarget>` (`line 75`) with `ImmutableList<T>`, add `.distinctUntilChanged()` to combined flows, and isolate `20 Hz` `stopwatchElapsedSeconds` (`delay(50)`) from root HUD recomposition.
  4. **`AUDIT-PHYS-05` (`P2`, `[OPTIMIZE_RESOURCE]`)**:
     - In [`PerspectiveWarpUtil.kt:35-51`](core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt#L35-L51) (`requireOrderedConvexQuad`): replace `listOf` and `.indices.map` collection allocations with primitive `Double` 4-corner cross-product sign checks.

### 3.3 Shard C (`FIX-DSP-UI`): Shot Timer 25 Hz Flow Isolation, Hit Factor Re-Entry & Design Tokens
- **Owned Files**:
  - [`feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt)
  - [`feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt)
  - [`feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt`](feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt)
  - [`core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt)
  - `:core:designsystem` (`Color.kt` / `Type.kt` / `Theme.kt`)
  - [`feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetDispersionMetricsGrid.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetDispersionMetricsGrid.kt)
  - [`feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticArcBanner.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticArcBanner.kt)
  - [`feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCustomDotDrawers.kt`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCustomDotDrawers.kt)
- **Assigned Tasks**:
  1. **`AUDIT-DSP-01` & `AUDIT-DSP-03` VM Half (`P1`, `[FIX_CODE_TO_SPEC]` + `4A` Keystroke Allocation)**:
     - In [`HitFactorViewModel.kt:18-70`](feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt#L18-L70): update `initialize(initialTimeSeconds, initialShotsCount, sessionId)` (`lines 18-45`) so distinct incoming payloads re-initialize state even when `_uiState.value is HitFactorUiState.Ready` and hydrate stored session details when `sessionId != null` (`APP-11`); align `SetRawTimeString` (`line 61`) clamping to `0.01..999.99` to match `initialize` (`line 26`) and `SetStageTime` (`line 49`); and reuse `val recalculated = recalculateScore(...)` in `SetStageTime`/`SetRawTimeString` (`lines 51-56, 65-70`) instead of allocating duplicate `HitFactorScore.copy(...)` instances.
  2. **`AUDIT-EFF-01` (`P1`, `[OPTIMIZE_RESOURCE]`)**:
     - In [`ShotTimerViewModel.kt:101-170`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt#L101-L170) and [`ShotTimerService.kt:239-240`](feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt#L239-L240): convert `splits` to `ImmutableList` inside `splitsMetricsFlow` (`lines 114-117`) instead of inside the `25 Hz` (`40 ms`) `uiState` combiner (`line 167`), add `.distinctUntilChanged()` to `profilesFlow` and `settingsProfilesFlow`, and expose `25 Hz` `elapsedMillis` on a dedicated `StateFlow<Long>`.
  3. **`AUDIT-EFF-03` (`P1`, `[FIX_CODE_TO_SPEC]`)**:
     - In [`BallisticTrajectoryChart.kt:171`](core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt#L171): replace uncapped `mutableMapOf<String, TextLayoutResult>()` in `labelLayoutCache` with `android.util.LruCache<String, TextLayoutResult>(64)` (`W15`).
  4. **`AUDIT-EFF-05` (`P2`, `[OPTIMIZE_RESOURCE]` / `4D` Design Tokens)**:
     - Add semantic status/banner colors and compact HUD/canvas `TextStyle` tokens in `:core:designsystem` and replace hardcoded `Color(0x...)` and per-frame `TextStyle(...)` allocations in [`TargetDispersionMetricsGrid.kt:43-100`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetDispersionMetricsGrid.kt#L43-L100), [`BallisticArcBanner.kt:50-100`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticArcBanner.kt#L50-L100), and [`TargetCustomDotDrawers.kt:431-432`](feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCustomDotDrawers.kt#L431-L432).

### Gate 2 (Orchestrator Single Batched Test Execution After Wave 2)
```powershell
& .\scripts\agent\run_test.ps1 -Class MainActivityViewModelTest -q
& .\scripts\agent\run_test.ps1 -Class SettingsViewModelTest -q
& .\scripts\agent\run_test.ps1 -Class TargetDatabaseMigrationTest -q
& .\scripts\agent\run_test.ps1 -Class TargetDomainStateHolderTest -q
& .\scripts\agent\run_test.ps1 -Class PerspectiveWarpUtilTest -q
& .\scripts\agent\run_test.ps1 -Class SniperViewModelTest -q
& .\scripts\agent\run_test.ps1 -Class HitFactorViewModelTest -q
& .\scripts\agent\run_test.ps1 -Class HitFactorTimeBoundaryTest -q
& .\scripts\agent\run_test.ps1 -Class HitFactorShareTextBoundaryTest -q
& .\scripts\agent\run_test.ps1 -Class ShotTimerViewModelTest -q
& .\scripts\agent\run_test.ps1 -Class BallisticTrajectoryChartCacheRetentionTest -q
```

---

## 4. Wave 3: `P1`/`P2` SDD, OKF & Requirements Register Reconciliation (Doc Subagent)

### Shard D (`SYNC-DOCS-OKF`): Spec-to-Code Sync, Frontmatter & Prompt Context Compression
- **Role Contract**: Adopt [.agents/subagents/doc-maintainer.md](.agents/subagents/doc-maintainer.md); keep all application Kotlin, XML, Gradle, and Room schema files strictly **read-only**.
- **Owned Files**:
  - [AGENTS.md](AGENTS.md)
  - [GEMINI.md](GEMINI.md)
  - [llms.txt](llms.txt)
  - [docs/index.md](docs/index.md)
  - [docs/okf-profile.md](docs/okf-profile.md)
  - [docs/architecture/ADR-008-shot-timer-dsp.md](docs/architecture/ADR-008-shot-timer-dsp.md)
  - [docs/architecture/implementation-status.md](docs/architecture/implementation-status.md)
  - [docs/architecture/ui-navigation.md](docs/architecture/ui-navigation.md)
  - [docs/architecture/design-system.md](docs/architecture/design-system.md), [docs/features/sniper-mode.md](docs/features/sniper-mode.md), [docs/features/target-analysis.md](docs/features/target-analysis.md), [docs/features/ballistic-table.md](docs/features/ballistic-table.md), [docs/features/favorites-profiles.md](docs/features/favorites-profiles.md), [docs/features/hit-factor.md](docs/features/hit-factor.md)
- **Assigned Tasks**:
  1. **`AUDIT-ARCH-06` (`P2`, `[UPDATE_SPEC_TO_CODE]`)**:
     - In [AGENTS.md:88-137](AGENTS.md#L88-L137) and [docs/architecture/ui-navigation.md:15-20](docs/architecture/ui-navigation.md#L15-L20): add `intent_deeplink_match` (`app://match` $\rightarrow$ `AppDestinations.MatchManagement`) to Section 2 (`Capability & Intent Registry`) and update `NavKey` ownership prose to match `:core:navigation`.
  2. **`AUDIT-DSP-04` (`P2`, `[UPDATE_SPEC_TO_CODE]`)**:
     - In [docs/architecture/ADR-008-shot-timer-dsp.md:6-8](docs/architecture/ADR-008-shot-timer-dsp.md#L6-L8): add `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt` and `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt` to the YAML `sources:` frontmatter list.
  3. **`AUDIT-EFF-04` (`P2`, `[OPTIMIZE_RESOURCE]` / `4A` Prompt Context Compression)**:
     - In [docs/architecture/implementation-status.md:39-147](docs/architecture/implementation-status.md#L39-L147) and [docs/okf-profile.md:51-66](docs/okf-profile.md#L51-L66): update `APP-01`..`APP-20` status and evidence cells for all Wave 1 & Wave 2 remediations (`APP-02`, `APP-03`, `APP-06`, `APP-07`, `APP-09`, `APP-10`, `APP-11`, `APP-14`, `APP-15`, `APP-16`, `APP-17`, `APP-20`); move historical checkpoint narratives (`lines 106-147`) and archival SHA256 pin tables to `docs/audits/` archive files while preserving valid OKF cross-links; add a direct link to [implementation-status.md](docs/architecture/implementation-status.md) in [docs/index.md:1-20](docs/index.md#L1-L20); deduplicate role tables in [GEMINI.md:11-21](GEMINI.md#roles) via links to [AGENTS.md](AGENTS.md); and update `last-updated` in [llms.txt:8](llms.txt#L8).

### Gate 3 (Orchestrator Documentation & OKF Gate After Wave 3)
```powershell
& .\scripts\agent\verify_okf.ps1
& .\scripts\agent\verify_docs.ps1
```

---

## 5. Orchestrator Wave-1 Launch Command

> **ORCHESTRATOR WAVE-1 LAUNCH COMMAND (Copy/Paste or Invoke Directly):**
>
> Proceed immediately with executing `remediation-plan.md` starting at **Wave 1 (`WAVE1-CORE-P0`)**:
> 1. **Spawn `WAVE1-CORE-P0` Subagent**: Dispatch a single write-enabled subagent under the **Worker Subagent Execution Protocol** ($\le 10$ tool calls, surgical $\pm 30$-line reads/edits only via `jet_brains_find_symbol` / `replace_symbol_body` / `edit_file`, zero Gradle builds inside the worker, $\le 250$-token return table) to remediate `AUDIT-PHYS-01`, `AUDIT-ARCH-01`, `AUDIT-ARCH-02`, `AUDIT-PHYS-02`, `AUDIT-DSP-02`, `AUDIT-DSP-03` (model half), and `AUDIT-ARCH-05` across their exact owned files (`SniperBallisticsSolver.kt:193-240`, `UpdateUnitPreferencesUseCase.kt:1-60`, `AddEditProfileViewModel.kt:1-150`, `BallisticTrajectoryMath.kt:101-150`, `HitFactorModels.kt:32-87`, and `core/ui/build.gradle.kts:42-46`).
> 2. **Execute Gate 1**: Once `WAVE1-CORE-P0` returns its completion table, run `verify_module_boundaries.ps1 -SourceOnly` and the 5 targeted `run_test.ps1` selectors (`SniperBallisticsSolverTest`, `BallisticTrajectoryMathTest`, `HitFactorScoreTest`, `UnitSystemInvariantsIntegrationTest`, `AddEditProfileViewModelTest`) in a single batched turn.
> 3. **Advance to Wave 2 & Wave 3**: Upon Gate 1 `PASS`, dispatch Wave 2 (`FIX-ARCH-DATA`, `FIX-PHYSICS-HUD`, `FIX-DSP-UI`) with disjoint file ownership, run Gate 2, and conclude with Wave 3 (`SYNC-DOCS-OKF`) and Gate 3 (`verify_okf.ps1` + `verify_docs.ps1`). Begin Wave 1 now.
