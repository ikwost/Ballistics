# BallisticSpec agent adapter

Read [AGENTS.md](./AGENTS.md), [llms.txt](./llms.txt) and
[agent workflows](./docs/agent-workflows.md) before working.
The [OKF bundle](./docs/index.md) holds curated feature and architecture
contracts; the [project profile](./docs/okf-profile.md) explains validation.
Feature skills remain operational entry points.

These files provide portable role instructions, not native agent registration.
Use the host's actual delegation tools and model; when unavailable, adopt the
selected role locally. Runtime permissions remain authoritative. Use direct script
invocation inside PowerShell; from Bash use pwsh -NoProfile -File. Application
source stays read-only during documentation tasks. ARTEMIS and commits require
explicit user instructions. Preserve user edits and report actual gate results.

## Roles

- [doc-maintainer](./.agents/subagents/doc-maintainer.md)
- [test-engineer](./.agents/subagents/test-engineer.md)
- [qa-inspector](./.agents/subagents/qa-inspector.md)
- [ballistics-math-auditor](./.agents/subagents/ballistics-math-auditor.md)
- [localization-specialist](./.agents/subagents/localization-specialist.md)
- [artemis-runner](./.agents/subagents/artemis-runner.md)
- [android-ui-designer](./.agents/subagents/android-ui-designer.md)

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
