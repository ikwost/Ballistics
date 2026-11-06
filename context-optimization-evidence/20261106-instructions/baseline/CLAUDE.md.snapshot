# BallisticSpec agent adapter

Read [AGENTS.md](./AGENTS.md), [llms.txt](./llms.txt), [agent workflows](./docs/agent-workflows.md), [OKF bundle](./docs/index.md), and [project profile](./docs/okf-profile.md) before working. Feature skills are operational entry points.

- **Delegation & Permissions:** Role files are portable instructions, not native registrations. Use host delegation tools/models or adopt the role locally. Runtime permissions remain authoritative.
- **Execution & Safety:** Invoke scripts directly in PowerShell (`pwsh -NoProfile -File` from Bash). Keep application source read-only during doc tasks. Preserve user edits, report actual gate outcomes, and never run ARTEMIS or `git commit` without explicit user instruction.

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

1. **Two-Phase Symbolic Retrieval (`.kt`, `.java`, `.cpp`, `.kts`):** Never read entire source files blindly.
   - **Phase 1 (Signatures, `include_body=false`):** Use `jet_brains_get_symbols_overview` for file/package structure; `jet_brains_find_symbol` (`include_body=false`, `depth=1`, `max_answer_chars=30000`) for classes, functions, properties, or `@Composable` declarations; `jet_brains_type_hierarchy` for interfaces, sealed classes, ViewModels, or MVI State/Intent hierarchies.
   - **Phase 2 (Bodies, `include_body=true`):** Call `jet_brains_find_symbol` (`include_body=true`) ONLY on the exact symbol being modified.
2. **Zero-Grep Reference Tracing:** DO NOT use `grep`, `rg`, or shell `find` for Kotlin/Java symbols, DI bindings (Koin / Metro / Hilt), or interface implementations. Always use `jet_brains_find_referencing_symbols` (Android Studio PSI index).
3. **Non-Code Carve-Out:** Use native `Read` / `Grep` directly for non-symbolic files (`AndroidManifest.xml`, `res/layout/`, `res/values/`, `gradle/libs.versions.toml`, `gradle.properties`, `.json`, `.md`).
4. **Headroom Reversible Compression (`CCR`):** Verbose `./gradlew`, `adb logcat`, and JSON payloads are compressed in transit. DO NOT re-run commands or re-read files when output is summarized/truncated; call `headroom_retrieve` with the `CCR` hash/key ONLY if omitted lines are strictly needed.
5. **Single-Source Memory:** DO NOT call `write_memory`, `edit_memory`, or `delete_memory`. Manage persistent rules via `CLAUDE.local.md`, `AGENTS.md`, `GEMINI.md`, and `headroom learn`.
# <<< SERENA-HEADROOM-PROTOCOL <<<
