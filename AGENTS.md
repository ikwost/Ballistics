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
## 3-8. Subsystem References (Migrated)
The detailed state machines, physics equations, view hierarchies, and constraints for all subsystems have been modularized to conserve token context.
Agent MUST read the corresponding SKILL.md when interacting with these features:
- Target Analysis: @.agents/skills/target-analysis/SKILL.md
- Ballistic Table: @.agents/skills/ballistic-table/SKILL.md
- Shot Timer: @.agents/skills/shot-timer/SKILL.md
- Hit Factor: @.agents/skills/hit-factor/SKILL.md
- Sniper Mode: @.agents/skills/sniper-mode/SKILL.md
- Favorites & Profiles: @.agents/skills/favorites-profiles/SKILL.md
- Settings & Preferences: @.agents/skills/settings-prefs/SKILL.md
- UI Navigation: @.agents/skills/ui-navigation/SKILL.md
- Design System: @.agents/skills/design-system/SKILL.md
- Data Layer: @.agents/skills/data-layer/SKILL.md
- MVI Architecture: @.agents/skills/mvi-architecture/SKILL.md
## 9. Agent Operational Best Practices & Token Efficiency Invariants

To prevent token waste, context window pollution, and compaction amnesia, all agents executing tasks in this codebase MUST strictly adhere to the following operational invariants:

### 9.1 Gradle Command Silencing & Targeted Execution
- **Quiet Mode**: When executing routine build or test tasks, agents MUST append `-q` (`--quiet`):
  `.\gradlew.bat <task> -q`
- **Targeted Test Classes**: Agents MUST NOT run entire test tasks across all modules when verifying a targeted change. Always specify the exact test class:
  `.\gradlew.bat :feature:ballistics:impl:testDebugUnitTest --tests "com.eli.testai.ui.ballistics.BallisticTableScreenTest" -q`
- **Test Failure Logging**: Root `build.gradle.kts` is pre-configured with `testLogging { events("failed", "standard_error"); exceptionFormat = FULL }`. When a test fails, the exact class, line, and assertion message are printed to console even with `-q`. Agents MUST NOT search for or read HTML test reports from disk.

### 9.2 Compact ADB UI Hierarchy Inspection
- **Prohibition**: Agents MUST NOT execute `adb exec-out uiautomator dump /dev/tty` or read raw UIAutomator XML files directly into context. Raw dumps contain 35â€“45 KB of layout wrappers and consume ~11,000 tokens per dump.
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
| **6** | **Non-US Locale Numeric Formatting Crash** | `String.format("%.0f", x)` without `Locale.US` outputs Eastern Arabic digits (`Ù£Ù Ù¥Ù¡`) or commas in non-Latin locales, causing `toFloatOrNull()` to crash or return `null`. | Always enforce `Locale.US` in all editable numerical formatters: `String.format(Locale.US, "%.0f", it)`. |
| **7** | **Non-Convex Quadrilateral Perspective Crop** | Approving perspective crop with crossing/concave handles causes matrix inversion singularity or distorted images. | Validate that `quadrilateral.isConvex == true` before executing homography transformation. |
| **8** | **Bidirectional TextField Mutex Violation** | Mutating internal text inside `remember` blocks causes infinite composition loops or cursor jump bugs. | Initialize text input synchronously in `remember(key)` directly with canonical value; reconcile external changes without resetting cursor. |

