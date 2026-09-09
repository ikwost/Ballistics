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
1. **Targeted Gradle Testing**: Use & .\scripts\agent\run_test.ps1 -Class <ClassName> -q. Never run unfiltered .\gradlew test (burns ~10k tokens).
2. **Compact UI Inspection**: Use & .\scripts\agent\dump_ui.ps1 -Filter "<Keyword>". Never run raw uiautomator dump (burns ~11k tokens).
3. **File Slicing**: Run grep_search(MatchPerLine=true) to locate symbols, then call view_file with explicit 60-line windows.
4. **Subagent Research Gates**: Use invoke_subagent to explore unfamiliar architectural subsystems spanning >3 packages.

---
## 5. Global Hard Constraints

```yaml
DO:
  - "Enforce Locale.US in all editable numerical formatters: String.format(Locale.US, '%.0f', it) to prevent parsing crashes."
  - "Enforce strict read-only mode on application source code during documentation/audit tasks."
NEVER:
  - "Modify .kt files during documentation auditing."
```