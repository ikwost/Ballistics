# AGENTS.md: Machine-Readable Operational Manual for BallisticSpec

```yaml
schema_version: "1.0.0"
app_name: "BallisticSpec"
package_name: "com.eli.ballisticspec"
main_activity: "com.eli.ballisticspec.MainActivity"
file_provider_authority: "com.eli.ballisticspec.fileprovider"
default_locale: "en"
ui_toolkit: "Jetpack Compose (Material3 + Navigation3)"
```

For project architecture, API boundaries, and documentation links, please consult @llms.txt.

---

## 1. Application Metadata & ADB Execution Harness

```yaml
adb_commands:
  launch_app: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity"
  stop_app: "adb shell am force-stop com.eli.ballisticspec"
  clear_storage: "adb shell pm clear com.eli.ballisticspec"
  grant_camera_permission: "adb shell pm grant com.eli.ballisticspec android.permission.CAMERA"
  dismiss_ime: "adb shell input keyevent 111"
  send_system_back: "adb shell input keyevent 4"
  dump_ui_hierarchy: "& .\\scripts\\agent\\dump_ui.ps1"
  dump_ui_filtered: "& .\\scripts\\agent\\dump_ui.ps1 -Filter '%s'"
  tap_and_capture: "& .\\scripts\\agent\\tap_and_capture.ps1 -Filter '%s' -Output '%s'"
  tap_and_capture_xy: "& .\\scripts\\agent\\tap_and_capture.ps1 -X %d -Y %d -Output '%s'"
  capture_screenshot: "& .\\scripts\\agent\\tap_and_capture.ps1 -Output '%s'"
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
    component: "com.eli.ballisticspec/.MainActivity"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_ballistics"
    description: "Deep link directly bypassing GUI to open Ballistic Trajectory Table."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://ballistics"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://ballistics'"
    target_route: "AppDestinations.BallisticTable"

  - id: "intent_deeplink_target"
    description: "Deep link directly to Target Analysis screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://target"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://target'"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_shottimer"
    description: "Deep link directly to Shot Timer screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://timer"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://timer'"
    target_route: "AppDestinations.ShotTimer"

  - id: "intent_deeplink_hitfactor"
    description: "Deep link directly to Hit Factor practical scoring screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://hitfactor"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://hitfactor'"
    target_route: "AppDestinations.HitFactor"

  - id: "intent_deeplink_sniper"
    description: "Deep link directly to Sniper Mode tactical HUD."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://sniper"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://sniper'"
    target_route: "AppDestinations.SniperMode"

  - id: "intent_deeplink_favorites"
    description: "Deep link directly to Favorites / Profiles screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://favorites"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://favorites'"
    target_route: "AppDestinations.Favorites"

  - id: "intent_deeplink_settings"
    description: "Deep link directly to Settings screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://settings"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://settings'"
    target_route: "AppDestinations.Settings"


file_provider_spec:
  authority: "com.eli.ballisticspec.fileprovider"
  paths:
    - path_name: "temp_images"
      relative_dir: "cache/temp_images/"
      purpose: "Temporary target photo storage for CameraX / external camera captures"
```

---

## 3. Subsystem References (Migrated)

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


## 4. Agent Operational Best Practices & Token Efficiency

To prevent token waste and context pollution, agents MUST adhere to:
1. **Targeted Gradle Testing**: Use `powershell.exe -ExecutionPolicy Bypass -File .\scripts\agent\run_test.ps1 -Class <ClassName> -q`. Never run unfiltered `.\gradlew test` (burns ~10k tokens).
2. **Compact UI Inspection (Dual-Engine)**: Use `powershell.exe -ExecutionPolicy Bypass -File .\scripts\agent\dump_ui.ps1 -Filter "<Keyword>"`. Automatically prefers fast JSON via `android layout --flat` with ADB XML fallback. Never run raw `uiautomator dump` (burns ~11k tokens).
3. **Official Android Knowledge Base & Artifacts**: Use `android docs search '<query>'` for authoritative Google Jetpack/MAD standards. Use `android studio version-lookup <libs...>` for instant Google Maven dependency checks.
4. **On-Demand Mobile Automation (ARTEMIS)**: Use `powershell.exe -ExecutionPolicy Bypass -File .\scripts\agent\run_artemis.ps1 -Task "<Goal>"`. Strictly ON-DEMAND ONLY; never invoke automatically without explicit user prompt.
5. **File Slicing**: Run `grep_search(MatchPerLine=true)` to locate symbols, then call `view_file` with explicit 60-line windows.
6. **Subagent Research Gates**: Use `invoke_subagent` to explore unfamiliar architectural subsystems spanning >3 packages.

### Defensive Anti-Patterns (What NOT to Do)

| Anti-Pattern | Operational Risk | Mandatory Countermeasure |
| :--- | :--- | :--- |
| **Running unfiltered `./gradlew test`** | Inundates context with 10k+ tokens of Gradle task stdout. | Always pass `-Class <Name> -q` to `run_test.ps1`. |
| **Running raw `uiautomator dump`** | Burns ~11,000 tokens of raw XML dump per call. | Always pass `-Filter '<Keyword>'` to `dump_ui.ps1` or use `android layout --flat`. |
| **Running `android describe` on routine turns** | Incurs ~26 seconds of Gradle daemon initialization. | Strictly on-demand only for architectural module boundary audits. |
| **Invoking ARTEMIS autonomously** | Burns token context and device runtime without user consent. | Strictly ON-DEMAND ONLY: Only invoke `run_artemis.ps1` when user explicitly commands it. |
| **Guessing fixes without reproduction** | Masks root causes and creates regression loops. | Always isolate the failure and write a reproducing test first. |
| **Using `>` or `Set-Content` in PowerShell** | PowerShell 5.1 injects UTF-8 BOM or ANSI mojibake. | Use .NET `[System.IO.File]::WriteAllText` with UTF-8 without BOM. |
| **Omitting `Locale.US` in float formatters** | Causes fatal `NumberFormatException` in European locales. | Always format with `Locale.US` (`String.format(Locale.US, "%.2f", it)`). |
| **Touching `.kt` during docs tasks** | Collateral mutation of production logic during audits. | Strictly enforce read-only mode on application source code. |
| **Searching feature `res/` for strings** | Wastes tool turns on non-existent directories; all user strings live in `:core:common`. | Query `core/common/src/main/res/values/strings.xml` directly. |
| **Invoking nested `powershell.exe` in runner** | Fails with Win32 path resolution error in Windows terminal runner. | Execute cmdlets natively (`Get-ChildItem`, `Select-String`, `& .\scripts\...`). |
| **Committing without user consent** | Strips human-in-the-loop control over git history. | NEVER run `git commit` automatically. Always present diff and explicitly request user permission before committing. |
| **Guessing UI tap coordinates visually** | Misplaces taps by 50-200px, requiring 3-5 trial turns. | Always query `dump_ui.ps1 -Filter '<Keyword>'` before issuing `adb shell input tap`. |
| **Piping screencap stdout in PowerShell** | Corrupts PNG binary header with UTF-16 BOM. | Always use `adb shell screencap -p /sdcard/s.png; adb pull /sdcard/s.png s.png`. |
| **Disregarding Canvas hit-test radius** | Drops concentric POI taps into drag mode. | Keep automated POI taps separated by > 77px (at 1.0x zoom) or inject test fixture. |

---
## 5. Global Hard Constraints

```yaml
DO:
  - "Enforce Locale.US in all editable numerical formatters: String.format(Locale.US, '%.0f', it) to prevent parsing crashes."
  - "Enforce strict read-only mode on application source code during documentation/audit tasks."
  - "Always ask for explicit user confirmation before running git commit, presenting a summary of staged changes."
NEVER:
  - "Modify .kt files during documentation auditing."
  - "Invoke ARTEMIS mobile agent automatically without explicit user command."
  - "Run git commit automatically without explicit user agreement."
  - "Create strings.xml in feature modules; 100% of user-visible strings must reside in :core:common."
```

---

## 6. Specialized Subagent Registry & Delegation Protocols

To prevent context window degradation and token exhaustion, heavy or domain-isolated workflows MUST be delegated to specialized subagents.

### Available Subagents & Declarative Specifications

| Subagent Name | Risk Tier | Model Tier | The Iron Law | Spec Location | Mandatory Exit Gate |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`doc-maintainer`** | `low` | `flash` (High) | *Never mutate code or skip encoding checks.* | @.agents/subagents/doc-maintainer.md | `& scripts/agent/verify_docs.ps1` == 0 |
| **`test-engineer`** | `medium` | `pro` (High) | *No code fixes without a reproducing hermetic test.* | @.agents/subagents/test-engineer.md | `& scripts/agent/run_test.ps1 -Class <Name> -q` == 0 |
| **`qa-inspector`** | `low` | `flash` (High) | *Strictly read-only; never mutate repo files.* | @.agents/subagents/qa-inspector.md | `& scripts/agent/dump_ui.ps1 -Filter <Key>` |
| **`ballistics-math-auditor`** | `high` | `pro` (High) | *Never alter trajectory math without benchmark proof.* | @.agents/subagents/ballistics-math-auditor.md | Numerical benchmark test == 0 |
| **`localization-specialist`** | `medium` | `flash` (High) | *Never add hardcoded strings or mutate strings.xml without verifying parity.* | @.agents/subagents/localization-specialist.md | `& scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q` == 0 |
| **`artemis-runner`** | `medium` | `flash` (High) | *Strictly on-demand only; never execute unless explicitly commanded by user.* | @.agents/subagents/artemis-runner.md | `& scripts/agent/run_artemis.ps1 -Task '<Task>'` == 0 |
| **`android-ui-designer`** | `medium` | `pro` (High) | *Enforce M3 tokens & a11y; never touch domain math or commit without consent.* | @.agents/subagents/android-ui-designer.md | `& scripts/agent/verify_docs.ps1` == 0 |

### Subagent Bootstrap & Delegation Protocol
1. **On-Demand Registration**: If the required subagent type is not yet registered in the active session, the orchestrator calls `define_subagent` using the system prompt and configuration from `.agents/subagents/<name>.md`.
2. **Single-Writer Concurrency**: Only one subagent with write permissions executes at any given time to avoid Windows file locks or Gradle daemon contention.
3. **Workspace Standard**: Subagents execute with `Workspace: 'inherit'` by default to leverage warm Gradle compilation caches.
4. **Retry Circuit Breaker**: Subagents are capped at a maximum of **3 attempts** to pass their verification gate. On attempt 3 failure, they must execute `git restore <touched_files>` and report failure diagnostics.
5. **Empirical Delegation Threshold**: Delegate tasks to specialized subagents ONLY when at least one condition holds:
   - Task spans $>2$ component files across module boundaries.
   - Requires redesigning a multi-element layout hierarchy or iterative `dump_ui.ps1` visual inspection loops.
   - Requires specialized domain verification (trajectory solvers, 46-language parity audit).
   For surgical single-file tweaks ($<2$ files, padding/color adjustments), execute inline to avoid the fixed subagent spawn overhead (~12,000 tokens).
6. **Token Shield Handshake**: Every subagent MUST terminate its execution by returning the standardized `< 200 token` completion block:

```markdown
### [AGENT_HANDSHAKE_RESPONSE]
- **Agent**: {TypeName}
- **Status**: SUCCESS | FAILED
- **Attempts**: {1|2|3} of 3
- **Files Touched**:
  - `{relative_path}`
- **Verification Gate**: `{command}`
- **Gate Result**: 0 (Clean)
- **Summary**: {Max 2 sentences describing what was accomplished}
```