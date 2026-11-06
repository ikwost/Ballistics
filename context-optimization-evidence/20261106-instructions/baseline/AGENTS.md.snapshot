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

Consult @llms.txt for module boundaries, [OKF documentation bundle](docs/index.md) for curated feature/architecture contracts, and [project profile](docs/okf-profile.md) for validation rules.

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
    action: "android.intent.action.MAIN"
    category: "android.intent.category.LAUNCHER"
    component: "com.eli.ballisticspec/.MainActivity"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_ballistics"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://ballistics"
    target_route: "AppDestinations.BallisticTable"

  - id: "intent_deeplink_target"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://target"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_shottimer"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://timer"
    target_route: "AppDestinations.ShotTimer"

  - id: "intent_deeplink_hitfactor"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://hitfactor"
    target_route: "AppDestinations.HitFactor"

  - id: "intent_deeplink_sniper"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://sniper"
    target_route: "AppDestinations.SniperMode"

  - id: "intent_deeplink_favorites"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://favorites"
    target_route: "AppDestinations.Favorites"

  - id: "intent_deeplink_settings"
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://settings"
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

# >>> SERENA-HEADROOM-PROTOCOL >>>
## Code Navigation & Token Efficiency Protocol (Serena JetBrains + Headroom)

1. **Two-Phase Symbolic Retrieval (`.kt`, `.java`, `.cpp`, `.kts`):** Never read entire source files blindly.
   - **Phase 1 (Signatures, `include_body=false`):** Use `jet_brains_get_symbols_overview` for file/package structure; `jet_brains_find_symbol` (`include_body=false`, `depth=1`, `max_answer_chars=30000`) for classes, functions, properties, or `@Composable` declarations; `jet_brains_type_hierarchy` for interfaces, sealed classes, ViewModels, or MVI State/Intent hierarchies.
   - **Phase 2 (Bodies, `include_body=true`):** Call `jet_brains_find_symbol` (`include_body=true`) ONLY on the exact symbol being modified.
2. **Zero-Grep Reference Tracing:** DO NOT use `grep`, `rg`, or shell `find` for Kotlin/Java symbols, DI bindings (Koin / Metro / Hilt), or interface implementations. Always use `jet_brains_find_referencing_symbols` (Android Studio PSI index).
3. **Non-Code Carve-Out:** Use native `Read` / `Grep` directly for non-symbolic files (`AndroidManifest.xml`, `res/layout/`, `res/values/`, `gradle/libs.versions.toml`, `gradle.properties`, `.json`, `.md`).
4. **Headroom Reversible Compression (`CCR`):** Verbose `./gradlew`, `adb logcat`, and JSON payloads are compressed in transit. DO NOT re-run commands or re-read files when output is summarized/truncated; call `headroom_retrieve` with the `CCR` hash/key ONLY if omitted lines are strictly needed.
5. **Single-Source Memory:** DO NOT call `write_memory`, `edit_memory`, or `delete_memory`. Manage persistent rules via `CLAUDE.local.md`, `AGENTS.md`, `GEMINI.md`, and `headroom learn`.
# <<< SERENA-HEADROOM-PROTOCOL <<<

---

## 3. Subsystem References (Migrated)

Curated subsystem behavior lives in OKF [feature](docs/features/index.md) and [architecture](docs/architecture/index.md) concepts. Agents MUST read the matching `SKILL.md` operational entry point before modifying a subsystem:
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

## 4. Specialized roles

Delegate broad cross-module work, specialized verification, or iterative UI inspection via the host's agent tool with a bounded assignment (or apply locally and report if delegation is unavailable). Keep small edits local. Run only one writer (including parent) at a time; read-only reviewers may run in parallel. Record the baseline diff, preserve user edits, stop after 3 failed attempts on one hypothesis, and NEVER restore whole files or reset the worktree as automatic recovery.

| Role | Specification | Applicable gate |
| :--- | :--- | :--- |
| doc-maintainer | [.agents/subagents/doc-maintainer.md](.agents/subagents/doc-maintainer.md) | verify_docs.ps1; test_agent_tools.ps1 for helper changes |
| test-engineer | [.agents/subagents/test-engineer.md](.agents/subagents/test-engineer.md) | run_test.ps1 with actual class and kind |
| qa-inspector | [.agents/subagents/qa-inspector.md](.agents/subagents/qa-inspector.md) | matched fresh UI evidence; DB evidence when relevant |
| ballistics-math-auditor | [.agents/subagents/ballistics-math-auditor.md](.agents/subagents/ballistics-math-auditor.md) | specified numerical benchmark, or NOT_RUN |
| localization-specialist | [.agents/subagents/localization-specialist.md](.agents/subagents/localization-specialist.md) | verify_strings.ps1 and targeted parity test |
| artemis-runner | [.agents/subagents/artemis-runner.md](.agents/subagents/artemis-runner.md) | native exit code plus task-outcome evidence |
| android-ui-designer | [.agents/subagents/android-ui-designer.md](.agents/subagents/android-ui-designer.md) | applicable screen, resource and docs gates separately |

Parent owns documentation/localization handoffs. Return the completion block with actual `PASS`/`FAIL`/`NOT_RUN` outcomes (audits may report failing baseline gates). Role metadata never grants runtime permissions.

## 5. Operations and delegation

Read [agent workflows](docs/agent-workflows.md) for host prerequisites, ownership, and verification.
- **Discovery & Symbolic Tooling:** Use `rg --files` (or `git ls-files`) for filenames and `rg` / `Select-String` for non-source text (excluding build outputs). Follow the Serena protocol above for source symbols. If symbolic tooling is unavailable, report affected source checks as `NOT_RUN` and continue independent work without changing config or hooks.
- **Testing:** Run `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q` (`-Kind instrumentation` for device tests). NEVER run unfiltered Gradle tests.
- **UI Inspection:** Run `& ./scripts/agent/dump_ui.ps1 -Filter '<visible text>' -Device <serial>`. DO NOT paste raw unfiltered dumps or guess tap coordinates.
- **Verification Gates:**
  - Docs & helpers: `& ./scripts/agent/verify_docs.ps1`; `& ./scripts/agent/test_agent_tools.ps1`.
  - Module boundaries: `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly` (resolved Gradle graphs remain `NOT_RUN`).
  - Previews (requires Android CLI & build prerequisites; inspect PNGs as name-matching is not visual proof): `& ./scripts/agent/verify_preview_coverage.ps1`; `& ./scripts/agent/render_all_previews.ps1`.
  - OKF validation (requires `.venv-docs` or `-Python`; helpers never install dependencies): `& ./scripts/agent/verify_okf.ps1`.
- **Invariants & Guardrails:**
  - Use official Android doc tools for API questions; run `android describe` only for architecture/build-artifact audits.
  - Keep editable numerical formatting compatible with `Locale.US` parsing.
  - Keep application Kotlin, XML, Gradle config, and schemas read-only during doc tasks (helper scripts are in doc-tooling scope).
  - Write files as UTF-8 without BOM with explicit script encoding.
  - Centralize user-visible strings in `core/common`, discover locale files dynamically (never hardcode locale counts), and run `verify_strings.ps1`.
  - Never launch ARTEMIS (including Doctor/UI modes) or run `git commit` without explicit user agreement.

### Compose UI preview verification
> Scope: Read when developing or fixing Compose UI; skip for non-UI or documentation-only tasks.

1. **Resolve CLI:** Read the `android-cli` skill. Resolve `android` from `PATH` or invoke `& 'C:\Program Files\Android\Android Studio\plugins\android\resources\android-cli\bin\android.exe'`. Check `preview --help` for installed flags.
2. **Discover & Render:** Run `android preview list <target>`, then `android preview render <target> --fqn=<discovered-name> --output=<evidence-directory>` using actual module/build references and discovered FQNs (never guess).
3. **Inspect & Cover:** Visually inspect rendered PNGs across relevant states (compact/expanded widths, light/dark themes, font scaling, long localized text); pass `--component-tree` to diagnose bounds/semantics. Add or adapt focused previews when coverage is missing (keep app source read-only in doc tasks).
4. **Report & Complement:** Combine static previews with device/emulator checks and tests for runtime behavior (interactions, navigation, IME/insets, permissions, hardware). Report target, preview FQNs, configurations, evidence paths, and `PASS`/`FAIL`/`NOT_RUN` (with failure diagnostics; never claim visual pass on command exit alone).
