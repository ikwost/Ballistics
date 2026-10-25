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

The [OKF documentation bundle](docs/index.md) and
[project profile](docs/okf-profile.md) hold curated feature and architecture
contracts. Feature skills below remain at their existing trigger paths as concise
operational entry points; each links to the corresponding OKF concept.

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
    - path_name: "cache_images"
      relative_dir: "cache/"
      purpose: "Camera target images created directly in cache; see core/common/src/main/res/xml/file_paths.xml"
    - path_name: "external_images"
      relative_dir: "external-files/"
      purpose: "App external-files provider root; not a temp_images subdirectory"
```

---

## 3. Subsystem References (Migrated)

Curated subsystem behavior belongs in the OKF [feature](docs/features/index.md)
and [architecture](docs/architecture/index.md) concepts. Agent MUST still read
the corresponding SKILL.md for operational constraints when interacting with these features:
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


## 4. Operations and delegation

Read [agent workflows](docs/agent-workflows.md) for supported hosts, prerequisites,
command syntax, ownership and truthful verification. Use rg to locate symbols;
when rg is not on PATH, use `Select-String` over `src` paths and exclude `build/`
outputs, whose long paths break recursive scans. Then read small relevant file
windows with tools available in the session.

- Within PowerShell use `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q`.
  Never run unfiltered Gradle tests. Instrumentation requires `-Kind instrumentation`.
- Inspect UI with `& ./scripts/agent/dump_ui.ps1 -Filter '<visible text>' -Device <serial>`.
  Do not paste raw unfiltered hierarchy dumps or guess tap coordinates.
- Documentation: `& ./scripts/agent/verify_docs.ps1`; helper regressions:
  `& ./scripts/agent/test_agent_tools.ps1`.
- OKF validation: `& ./scripts/agent/verify_okf.ps1` with a prepared
  `.venv-docs` or explicit `-Python`; no helper installs dependencies.
- Use available official Android documentation tools for API questions. Run
  `android describe` only when an architecture/build-artifact audit needs it.
- Keep editable numerical formatting compatible with parsing via Locale.US.
- Application Kotlin, XML, Gradle configuration and schemas are read-only during
  documentation tasks. Agent helper scripts are within documentation tooling scope.
- Write text as UTF-8 without BOM; use an explicit encoding with script writes.
- All user-visible string resources belong in core/common. Discover locale files;
  do not hardcode a locale count. Run verify_strings.ps1 for structural parity.
- ARTEMIS is strictly on demand, including its Doctor and UI modes. Do not launch
  it automatically. Never commit without explicit user agreement.

## 5. Specialized roles

Delegate broad independent work when it spans module boundaries, needs specialized
verification or iterative UI inspection. Use the session's available agent tool,
load the role below and pass a bounded assignment. If delegation is unavailable,
apply the role locally and report the limitation. Ordinary small edits stay local.
Only one writer, including the parent, runs at a time; read-only reviewers may run
in parallel. Record the baseline diff and preserve user edits. After three failed
attempts on one hypothesis, stop that hypothesis and report the diff/diagnostics.
Never restore whole files or reset the worktree as automatic recovery.

| Role | Specification | Applicable gate |
| :--- | :--- | :--- |
| doc-maintainer | [.agents/subagents/doc-maintainer.md](.agents/subagents/doc-maintainer.md) | verify_docs.ps1; test_agent_tools.ps1 for helper changes |
| test-engineer | [.agents/subagents/test-engineer.md](.agents/subagents/test-engineer.md) | run_test.ps1 with actual class and kind |
| qa-inspector | [.agents/subagents/qa-inspector.md](.agents/subagents/qa-inspector.md) | matched fresh UI evidence; DB evidence when relevant |
| ballistics-math-auditor | [.agents/subagents/ballistics-math-auditor.md](.agents/subagents/ballistics-math-auditor.md) | specified numerical benchmark, or NOT_RUN |
| localization-specialist | [.agents/subagents/localization-specialist.md](.agents/subagents/localization-specialist.md) | verify_strings.ps1 and targeted parity test |
| artemis-runner | [.agents/subagents/artemis-runner.md](.agents/subagents/artemis-runner.md) | native exit code plus task-outcome evidence |
| android-ui-designer | [.agents/subagents/android-ui-designer.md](.agents/subagents/android-ui-designer.md) | applicable screen, resource and docs gates separately |

The shared workflow specifies parent-owned documentation/localization handoffs.
Return its completion block with actual PASS/FAIL/NOT_RUN outcomes; a completed
audit may report failing baseline gates. No role metadata grants runtime permissions.
