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
ownership and verification. Use `rg --files` (or `git ls-files` when `rg` is
unavailable on PATH) for filename discovery and `rg` or
`Select-String` for non-source text, excluding build outputs. Follow the Serena
protocol below for source symbols and references. If required symbolic tooling
is unavailable, report the affected source check as NOT_RUN and continue
independent work. This does not authorize configuration or hook changes.

- Within PowerShell use `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q`.
  Never run unfiltered Gradle tests. Instrumentation requires `-Kind instrumentation`.
- Inspect UI with `& ./scripts/agent/dump_ui.ps1 -Filter '<visible text>' -Device <serial>`.
  Do not paste raw unfiltered hierarchy dumps or guess tap coordinates.
- Documentation: `& ./scripts/agent/verify_docs.ps1`; helper regressions:
  `& ./scripts/agent/test_agent_tools.ps1`.
- Production dependency source checks: `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly`
  (resolved Gradle graphs remain NOT_RUN).
- Preview discovery heuristic: `& ./scripts/agent/verify_preview_coverage.ps1`;
  render/gallery helper: `& ./scripts/agent/render_all_previews.ps1`.
  Both require the installed Android CLI and build prerequisites. Coverage uses
  name matching, not a proof of visual outcomes; inspect the rendered PNGs.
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

### Compose UI preview verification

When developing or fixing Compose UI, agents MUST use Android CLI's
`android preview` to visually verify the affected screens or components before
reporting completion. Read the available `android-cli` skill first.

- Resolve `android` from PATH. On this Windows host, Android Studio also bundles
  it at `C:\Program Files\Android\Android Studio\plugins\android\resources\android-cli\bin\android.exe`;
  invoke that executable directly with PowerShell's `&` when PATH lacks it.
  Check `preview --help` and subcommand help for the installed version. Normal
  sandbox and approval requirements still apply.
- Use `android preview list <target>` to discover previews in the affected
  module, then `android preview render <target> --fqn=<discovered-name>
  --output=<evidence-directory>` to render the relevant previews. Use the actual
  module/build reference and discovered fully qualified names; do not guess them.
- Visually inspect the generated PNGs. Cover the states and configurations
  relevant to the change, such as compact/expanded widths, light/dark themes,
  font scaling, or long localized text. Export `--component-tree` when bounds
  or semantics help diagnose the issue. A successful command alone does not
  establish that the UI is correct.
- In UI implementation tasks, add or adapt focused previews with representative
  state when relevant coverage is missing. Documentation-only tasks must keep
  application source read-only. If rendering is unavailable or fails, report
  preview verification as NOT_RUN or FAIL with the reason; preserve diagnostics
  and continue independent checks. Do not claim visual verification passed.
- Preview rendering complements the existing checks. Use device/emulator checks
  and targeted tests for interactions, navigation, keyboard/insets, permissions,
  hardware, and runtime behavior that static previews cannot establish.
- Report the target, preview names, inspected configurations, evidence paths,
  and actual PASS/FAIL/NOT_RUN outcome in the task's verification summary.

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

# >>> SERENA-HEADROOM-PROTOCOL >>>
## Code Navigation & Token Efficiency Protocol (Serena JetBrains + Headroom)

### 1. Two-Phase Symbolic Retrieval (Kotlin / Java / C++ Source Files)
Never read entire `.kt`, `.java`, or `.cpp` source files blindly into context. Always use Serena's Android Studio (`jet_brains_*`) symbol tools in two phases:
- **Phase 1 — Signature & Hierarchy Discovery (`include_body=false`):**
  - Use `jet_brains_get_symbols_overview` to inspect the structure of a file or package.
  - Use `jet_brains_find_symbol` with `include_body=false`, `depth=1`, and `max_answer_chars=30000` to locate classes, functions, properties, or Compose `@Composable` declarations without loading implementation bodies.
  - Use `jet_brains_type_hierarchy` to inspect interfaces, sealed classes, ViewModels, or MVI State/Intent hierarchies.
- **Phase 2 — Surgical Body Read (`include_body=true`):**
  - Call `jet_brains_find_symbol` with `include_body=true` ONLY on the exact method, function, or small class you are actively modifying.

### 2. Zero-Grep Dependency & Reference Tracing
- Do NOT use `grep`, `rg`, or shell `find` to trace usages of Kotlin/Java symbols, DI bindings (Koin / Metro / Hilt), or interface implementations.
- Always use `jet_brains_find_referencing_symbols` to get 100% compiler-accurate references directly from the running Android Studio PSI index.

### 3. Non-Code / Android Config Carve-Out (When to Use Native Read/Grep)
- Serena's symbolic tools ONLY apply to source code (`.kt`, `.java`, `.kts` class logic, `.cpp`).
- For non-symbolic files—such as `AndroidManifest.xml`, resource XMLs (`res/layout/`, `res/values/`), `gradle/libs.versions.toml`, `gradle.properties`, `.json`, or `.md` files—use your native `Read` / `Grep` tools directly.

### 4. Headroom Reversible Compression (`CCR`)
- Tool outputs, large JSON payloads, and verbose `./gradlew` or `adb logcat` outputs are automatically compressed in transit by Headroom.
- Do NOT re-run a bash command or re-read a file if output appears summarized or truncated by Headroom. Instead, call the `headroom_retrieve` MCP tool using the provided CCR hash/key ONLY if the omitted lines are strictly needed to solve the task.

### 5. Single-Source Memory Discipline
- Do NOT invoke Serena's memory tools (`write_memory`, `edit_memory`, `delete_memory`).
- All persistent workflow rules and session learnings are managed through `CLAUDE.local.md`, `AGENTS.md`, `GEMINI.md`, and `headroom learn`.
# <<< SERENA-HEADROOM-PROTOCOL <<<
